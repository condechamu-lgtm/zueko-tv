package com.zuekotv.app

import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SourceType
import com.zuekotv.app.data.parser.M3uStreamingParser
import com.zuekotv.app.data.prefs.AppSettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class ZuekoEngineUnitTest {

    @Test
    fun m3uParser_autoClassifiesLiveVodSeries_andExtractsEpgAndUserAgent() = runBlocking {
        val sampleM3u = """
            #EXTM3U url-tvg="http://epg.example.com/guide.xml.gz"
            #EXTINF:-1 tvg-id="espn.hd" tvg-logo="http://img/espn.png" group-title="Deportes",ESPN HD
            #EXTVLCOPT:http-user-agent=VLC/3.0.20 LibVLC/3.0.20
            http://live.server.com/live/user/pass/101.ts
            #EXTINF:-1 group-title="Películas Estreno",Dune Parte Dos (2024) [4K]
            http://vod.server.com/movie/user/pass/5021.mkv
            #EXTINF:-1 group-title="Series Sci-Fi",El Eternauta S01 E02 [1080p]
            http://vod.server.com/series/user/pass/9002.mp4
            #EXTINF:-1 group-title="Series Drama",Los Simuladores T2 E05
            http://vod.server.com/series/user/pass/9003.mp4
            #EXTINF:-1 group-title="Series Clásicas",Dark 3x08
            http://vod.server.com/series/user/pass/9004.mp4
        """.trimIndent()

        val collected = ArrayList<MediaItemEntity>()
        val summary = M3uStreamingParser.parseStreamInBatches(
            inputStream = ByteArrayInputStream(sampleM3u.toByteArray(Charsets.UTF_8)),
            sourceId = 1L,
            defaultUserAgent = "DefaultUA",
            existingFavorites = emptySet(),
            existingDeadKeys = emptySet(),
            batchSize = 2
        ) { batch ->
            collected.addAll(batch)
        }

        assertEquals("http://epg.example.com/guide.xml.gz", summary.discoveredEpgUrl)
        assertEquals(5, summary.totalInserted)
        assertEquals(5, collected.size)

        // 1. Live Channel + custom VLC User-Agent
        assertEquals(MediaType.LIVE, collected[0].mediaType)
        assertEquals("VLC/3.0.20 LibVLC/3.0.20", collected[0].userAgent)

        // 2. Movie VOD + extracted year
        assertEquals(MediaType.MOVIE, collected[1].mediaType)
        assertEquals("2024", collected[1].year)

        // 3. Series S01 E02
        assertEquals(MediaType.SERIES, collected[2].mediaType)
        assertEquals("El Eternauta", collected[2].seriesName)
        assertEquals(1, collected[2].seasonNumber)
        assertEquals(2, collected[2].episodeNumber)

        // 4. Series T2 E05
        assertEquals(MediaType.SERIES, collected[3].mediaType)
        assertEquals("Los Simuladores", collected[3].seriesName)
        assertEquals(2, collected[3].seasonNumber)
        assertEquals(5, collected[3].episodeNumber)

        // 5. Series 3x08
        assertEquals(MediaType.SERIES, collected[4].mediaType)
        assertEquals("Dark", collected[4].seriesName)
        assertEquals(3, collected[4].seasonNumber)
        assertEquals(8, collected[4].episodeNumber)
    }

    @Test
    fun m3uParser_handles32000EntriesFastInStreamingBatches() = runBlocking {
        val sb = StringBuilder(2_800_000)
        sb.append("#EXTM3U\n")
        for (i in 1..32_000) {
            sb.append("#EXTINF:-1 group-title=\"Grupo ${i % 20}\",Canal $i\n")
            sb.append("http://stream.example.com/live/$i.m3u8\n")
        }

        var batches = 0
        var total = 0
        val summary = M3uStreamingParser.parseStreamInBatches(
            inputStream = ByteArrayInputStream(sb.toString().toByteArray(Charsets.UTF_8)),
            sourceId = 7L,
            defaultUserAgent = "ZuekoTV/1.0",
            existingFavorites = emptySet(),
            existingDeadKeys = emptySet(),
            batchSize = 1000
        ) { batch ->
            batches++
            total += batch.size
        }

        assertEquals(32_000, summary.totalInserted)
        assertEquals(32_000, total)
        assertEquals(32, batches)
    }

    @Test
    fun m3uFocusAndBundledWallpapers_verifyPureM3uSourcesAnd30IncludedWallpapers() {
        assertEquals(listOf(SourceType.M3U_URL, SourceType.M3U_FILE), SourceType.entries)
        assertEquals(30, BundledWallpaper.entries.size)
    }

    @Test
    fun parentalPinHash_isDeterministicAndSalted() {
        val h1 = AppSettingsRepository.hashPin("1234")
        val h2 = AppSettingsRepository.hashPin("1234")
        val h3 = AppSettingsRepository.hashPin("9999")
        assertEquals(h1, h2)
        assertTrue(h1 != h3)
        assertEquals(64, h1.length)
    }

    @Test
    fun streamPlayerHttp_extractsEmbeddedKodiHeadersAndUpgradesDefaultUserAgent() {
        val spec = com.zuekotv.app.util.StreamPlayerHttp.parseStreamSpec(
            rawUrl = "http://iptv.example.com:8080/live/u/p/405.ts|User-Agent=Lavf/60.3.100&Referer=https://portal.example.com/",
            configuredUserAgent = "ZuekoTV/1.0 (Linux; Android; ExoPlayer)"
        )
        assertEquals("http://iptv.example.com:8080/live/u/p/405.ts", spec.cleanUrl)
        assertEquals("Lavf/60.3.100", spec.userAgent)
        assertEquals("Lavf/60.3.100", spec.headers["User-Agent"])
        assertEquals("https://portal.example.com/", spec.headers["Referer"])

        val fallbackSpec = com.zuekotv.app.util.StreamPlayerHttp.parseStreamSpec(
            rawUrl = "http://iptv.example.com/movie/1001.mp4",
            configuredUserAgent = "ZuekoTV/1.0 (Linux; Android; ExoPlayer)"
        )
        assertEquals("IPTVSmartersPro", fallbackSpec.userAgent)
    }

    @Test
    fun weatherService_mapsWmoCodesDayNightAndEnforces30MinuteCacheTtl() {
        assertEquals(
            com.zuekotv.app.data.model.WeatherConditionKind.SUN,
            com.zuekotv.app.data.weather.WeatherService.mapWeatherCondition(0, isDay = true)
        )
        assertEquals(
            com.zuekotv.app.data.model.WeatherConditionKind.NIGHT,
            com.zuekotv.app.data.weather.WeatherService.mapWeatherCondition(0, isDay = false)
        )
        assertEquals(
            com.zuekotv.app.data.model.WeatherConditionKind.CLOUD,
            com.zuekotv.app.data.weather.WeatherService.mapWeatherCondition(3, isDay = true)
        )
        assertEquals(
            com.zuekotv.app.data.model.WeatherConditionKind.RAIN,
            com.zuekotv.app.data.weather.WeatherService.mapWeatherCondition(61, isDay = true)
        )
        assertEquals(
            com.zuekotv.app.data.model.WeatherConditionKind.SNOW,
            com.zuekotv.app.data.weather.WeatherService.mapWeatherCondition(73, isDay = false)
        )

        val t0 = 1_700_000_000_000L
        assertTrue(com.zuekotv.app.data.weather.WeatherService.isCacheFresh(t0, t0 + 15 * 60_000L))
        assertTrue(!com.zuekotv.app.data.weather.WeatherService.isCacheFresh(t0, t0 + 31 * 60_000L))
        assertEquals(
            listOf(
                com.zuekotv.app.data.model.DeviceUiMode.UNSET,
                com.zuekotv.app.data.model.DeviceUiMode.MOBILE,
                com.zuekotv.app.data.model.DeviceUiMode.TV
            ),
            com.zuekotv.app.data.model.DeviceUiMode.entries
        )
    }

    @Test
    fun vodCatalogAddonEngine_normalizesStremioManifestUrls_andPreservesConfigSegments() {
        val engine = com.zuekotv.app.data.stremio.VodCatalogAddonEngine
        assertEquals(
            "https://v3-cinemeta.strem.io/manifest.json",
            engine.normalizeManifestUrl("stremio://v3-cinemeta.strem.io/manifest.json")
        )
        assertEquals(
            "https://addon.example.org/cfg123/manifest.json",
            engine.normalizeManifestUrl("stremio://addon.example.org/cfg123/")
        )
        assertEquals(
            "http://192.168.1.50:7000/manifest.json",
            engine.normalizeManifestUrl("stremio://192.168.1.50:7000")
        )
        assertEquals(
            "https://addon.example.org/eyJxhbmciOiJlcy1NWCJ9/subcfg",
            engine.extractAddonBaseUrl("https://addon.example.org/eyJxhbmciOiJlcy1NWCJ9/subcfg/manifest.json")
        )
        assertEquals(
            java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
            engine.currentDeviceYear()
        )
        assertEquals(6L * 3600_000L, engine.CATALOG_CACHE_TTL_MS)

        assertEquals("4K", engine.detectQualityBadge("Pelicula [2160p UHD HDR]"))
        assertEquals("1080p", engine.detectQualityBadge("WEB-DL 1080p x264"))
        assertEquals("720p", engine.detectQualityBadge("HDTV 720p"))
        assertEquals("Latino", engine.detectLanguageBadge("Audio Español Latino 🇲🇽"))
        assertEquals("Dual / Multi", engine.detectLanguageBadge("Dual Lat/Eng"))
    }

    @Test
    fun smartSortStreams_torrentMagnetResume_dedupImdb_andAspectRatioCycle() {
        val engine = com.zuekotv.app.data.stremio.VodCatalogAddonEngine

        val giantEnglishRemux = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "TorrentAddon",
            title = "Movie 2160p REMUX BluRay",
            qualityBadge = "4K",
            languageBadge = "Inglés",
            isTorrent = true,
            infoHash = "0123456789abcdef0123456789abcdef01234567",
            sizeGb = 38.5,
            seeders = 45
        )
        val latinoTvFriendly = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "TorrentAddon",
            title = "Movie 1080p WEB-DL Español Latino",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            isTorrent = true,
            infoHash = "abcdef0123456789abcdef0123456789abcdef01",
            sizeGb = 2.6,
            seeders = 60
        )

        val sorted = engine.smartSortAndTagStreams(listOf(giantEnglishRemux, latinoTvFriendly))
        assertEquals("Latino", sorted.first().languageBadge)
        assertTrue(sorted.first().isRecommendedForTv)

        val magnet = com.zuekotv.app.data.torrent.TorrentStreamEngine.buildEnrichedMagnetUri(
            magnetOrInfoHash = "abcdef0123456789abcdef0123456789abcdef01",
            extraTrackers = listOf("tracker:udp://tracker.example.org:1337/announce"),
            embedFileIdx = 4
        )
        assertTrue(magnet.startsWith("magnet:?xt=urn:btih:abcdef0123456789abcdef0123456789abcdef01"))
        assertEquals(4, com.zuekotv.app.data.torrent.TorrentStreamEngine.extractEmbeddedFileIdx(magnet))

        val dupCards = listOf(
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt15239678",
                imdbId = "tt15239678",
                mediaType = MediaType.MOVIE,
                title = "Dune: Parte Dos",
                posterUrl = "https://img/1.jpg"
            ),
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tmdb:693134",
                imdbId = "tt15239678",
                mediaType = MediaType.MOVIE,
                title = "Dune Part Two",
                posterUrl = "https://img/2.jpg"
            )
        )
        assertEquals(1, engine.deduplicateCatalogCards(dupCards).size)

        assertEquals(com.zuekotv.app.data.model.AspectRatioMode.ZOOM, com.zuekotv.app.data.model.AspectRatioMode.FIT.next())
        assertEquals(com.zuekotv.app.data.model.AspectRatioMode.FILL, com.zuekotv.app.data.model.AspectRatioMode.ZOOM.next())
        assertEquals(com.zuekotv.app.data.model.AspectRatioMode.FIT, com.zuekotv.app.data.model.AspectRatioMode.FILL.next())
    }

    @Test
    fun bufferProfilesAndWatchCompletion_matchExactGoogleTvSpecs() {
        val light = com.zuekotv.app.data.model.BufferProfile.LIGHT
        assertEquals(10_000, light.minBufferMs)
        assertEquals(25_000, light.maxBufferMs)
        assertEquals(1_500, light.bufferForPlaybackMs)
        assertEquals(3_000, light.bufferForPlaybackAfterRebufferMs)

        val balanced = com.zuekotv.app.data.model.BufferProfile.BALANCED
        assertEquals(15_000, balanced.minBufferMs)
        assertEquals(50_000, balanced.maxBufferMs)
        assertEquals(2_500, balanced.bufferForPlaybackMs)
        assertEquals(5_000, balanced.bufferForPlaybackAfterRebufferMs)

        val high = com.zuekotv.app.data.model.BufferProfile.HIGH
        assertEquals(30_000, high.minBufferMs)
        assertEquals(90_000, high.maxBufferMs)
        assertEquals(3_000, high.bufferForPlaybackMs)
        assertEquals(6_000, high.bufferForPlaybackAfterRebufferMs)

        // >= 90% auto-complete rule
        assertTrue(!com.zuekotv.app.ui.viewmodel.MainViewModel.shouldMarkAsCompleted(89_000L, 100_000L))
        assertTrue(com.zuekotv.app.ui.viewmodel.MainViewModel.shouldMarkAsCompleted(90_000L, 100_000L))
        assertTrue(com.zuekotv.app.ui.viewmodel.MainViewModel.shouldMarkAsCompleted(95_000L, 100_000L))
    }
}
