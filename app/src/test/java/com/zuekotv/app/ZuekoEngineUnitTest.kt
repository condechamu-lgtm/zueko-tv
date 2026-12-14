package com.zuekotv.app

import com.zuekotv.app.data.ai.GroqAiService
import com.zuekotv.app.data.live.ColombiaFolder
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SourceType
import com.zuekotv.app.data.parser.M3uStreamingParser
import com.zuekotv.app.data.prefs.AppSettingsRepository
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun m3uFocusAndBundledWallpapers_verifyPureM3uSourcesAnd45IncludedWallpapers() {
        assertEquals(listOf(SourceType.M3U_URL, SourceType.M3U_FILE), SourceType.entries)
        assertEquals(45, BundledWallpaper.entries.size)
        assertEquals(30, BundledWallpaper.entries.count { it.name.startsWith("WALLPAPER_") })
        assertEquals(15, BundledWallpaper.entries.count { it.name.startsWith("PACK_") })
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
        assertEquals("VLC/3.0.18 LibVLC/3.0.18", fallbackSpec.userAgent)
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
            "https://addon.example.org/eyJxhbmciOiJlcy1NWCJ9/subcfg/configure",
            engine.buildConfigureUrl("https://addon.example.org/eyJxhbmciOiJlcy1NWCJ9/subcfg/manifest.json")
        )
        // Verify %20 encoding (never +) and zero duplicate slashes //
        assertEquals(
            "https://addon.example.org/cfg123/catalog/Marvel/Release%20Order/genre=Sci%20Fi.json",
            engine.buildAddonCatalogUrl(
                baseUrl = "https://addon.example.org/cfg123/",
                rawCatalogType = "Marvel",
                catalogId = "Release Order",
                extraSegment = "genre=Sci%20Fi"
            )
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
    fun universalManifestParser_supportsCustomTypes_objectResources_requiredOptions_andYoutubeStreams() {
        val engine = com.zuekotv.app.data.stremio.VodCatalogAddonEngine
        val sampleManifest = """
            {
              "id": "org.community.universal",
              "name": "Marvel & Anime Universal",
              "description": "Custom types + kitsu + configurable",
              "behaviorHints": { "configurable": true, "configurationRequired": false },
              "types": ["Marvel", "anime", "classic"],
              "resources": [
                "catalog",
                { "name": "meta", "types": ["Marvel", "anime"], "idPrefixes": ["kitsu:", "tt"] },
                { "name": "stream", "types": ["Marvel", "anime"], "idPrefixes": ["kitsu:", "tt"] }
              ],
              "catalogs": [
                {
                  "type": "Marvel",
                  "id": "mcu_release",
                  "name": "MCU Release Order",
                  "extra": [
                    { "name": "genre", "isRequired": true, "options": ["Phase 1", "Phase 2"] },
                    { "name": "skip", "isRequired": false }
                  ]
                },
                {
                  "type": "anime",
                  "id": "kitsu_trending",
                  "name": "Anime Populares"
                },
                {
                  "type": "anime",
                  "id": "kitsu_search_only",
                  "name": "Buscar Anime",
                  "extra": [{ "name": "search", "isRequired": true }]
                }
              ]
            }
        """.trimIndent()

        val entity = engine.parseManifestJsonToEntity(
            "https://universal.example.org/userCfg/manifest.json",
            sampleManifest
        )
        assertTrue(entity.supportsCatalog)
        assertTrue(entity.supportsMeta)
        assertTrue(entity.supportsStream)
        assertTrue(entity.supportsConfigure)
        assertFalse(entity.configurationRequired)

        val specs = engine.parseCatalogSpecs(entity.catalogSpecsJson)
        val browseable = specs.filter { it.isBrowseable }
        assertEquals(2, browseable.size)

        // Required non-search extra with options auto-populates defaultExtraVal ("Phase 1") instead of discarding
        val mcuSpec = browseable.first { it.id == "mcu_release" }
        assertEquals("Marvel", mcuSpec.rawType)
        assertEquals("genre", mcuSpec.defaultExtraKey)
        assertEquals("Phase 1", mcuSpec.defaultExtraVal)
        assertEquals(listOf("Phase 1", "Phase 2"), mcuSpec.filterOptions)
        assertTrue(engine.specMatchesMediaType(mcuSpec, MediaType.MOVIE))

        // Anime catalog routes cleanly to Series and Movies
        val animeSpec = browseable.first { it.id == "kitsu_trending" }
        assertTrue(engine.specMatchesMediaType(animeSpec, MediaType.SERIES))

        // Search-only catalog is kept for search but excluded from automatic browseable rows
        val searchSpec = specs.first { it.id == "kitsu_search_only" }
        assertFalse(searchSpec.isBrowseable)
        assertTrue(searchSpec.supportsSearch)

        // Verify YouTube ytId stream support
        val ytStreamJson = """
            {
              "streams": [
                { "name": "Trailer Oficial", "title": "Avance 1080p Español Latino", "ytId": "dQw4w9WgXcQ" }
              ]
            }
        """.trimIndent()
        val parsedStreams = engine.parseAddonStreamsResponse("TrailerAddon", ytStreamJson)
        assertEquals(1, parsedStreams.size)
        assertTrue(parsedStreams.first().isYouTube)
        assertEquals("dQw4w9WgXcQ", parsedStreams.first().ytId)
    }

    @Test
    fun groqAiHelpers_parseVttAndSrtCues_detectEnglishSynopsis_andClassifyVoiceIntent() {
        val sampleVtt = """
            WEBVTT

            01:02.340 --> 01:05.800 align:start
            Hello there, traveler!

            2
            00:01:06,100 --> 00:01:09,500
            Welcome to the Citadel.
        """.trimIndent()

        val blocks = GroqAiService.parseSubtitleBlocks(sampleVtt)
        assertEquals(2, blocks.size)
        assertEquals("00:01:02,340 --> 00:01:05,800", blocks[0].timingLine)
        assertEquals("00:01:06,100 --> 00:01:09,500", blocks[1].timingLine)

        val srtOut = GroqAiService.reassembleSrt(
            blocks,
            mapOf(1 to "¡Hola, viajero!", 2 to "Bienvenido a la Ciudadela.")
        )
        assertTrue(srtOut.contains("1\n00:01:02,340 --> 00:01:05,800\n¡Hola, viajero!"))
        assertTrue(srtOut.contains("2\n00:01:06,100 --> 00:01:09,500\nBienvenido a la Ciudadela."))

        assertTrue(
            GroqAiService.looksLikeEnglishSynopsis(
                "When a young pilot discovers a hidden world after the war, they must fight to save their family and life."
            )
        )
        assertFalse(
            GroqAiService.looksLikeEnglishSynopsis(
                "Cuando un joven piloto descubre un mundo oculto después de la guerra, deberá luchar para salvar a su familia."
            )
        )

        assertTrue(GroqAiService.isDescriptiveVoiceOrSearchQuery("películas de viajes en el tiempo con buen final"))
        assertFalse(GroqAiService.isDescriptiveVoiceOrSearchQuery("Interstellar"))
    }

    @Test
    fun groqModelCatalog_andHttp404AutomaticFallback_selectsFirstActiveChatModelAndRetriesWithoutError() = runBlocking {
        assertEquals("openai/gpt-oss-120b", GroqAiService.MODEL_GPT_OSS_120B)
        assertEquals("openai/gpt-oss-20b", GroqAiService.MODEL_GPT_OSS_20B)
        assertEquals("whisper-large-v3-turbo", GroqAiService.WHISPER_MODEL)
        assertEquals("openai/gpt-oss-120b", com.zuekotv.app.data.prefs.AppSettingsState.DEFAULT_GROQ_MODEL)
        assertEquals(
            listOf("openai/gpt-oss-120b", "openai/gpt-oss-20b"),
            GroqAiService.AVAILABLE_CHAT_MODELS.map { it.first }
        )
        assertEquals(
            "openai/gpt-oss-120b",
            GroqAiService.normalizeConfiguredChatModel("llama-3.3-70b-versatile")
        )

        val attemptedChatModels = ArrayList<String>()
        var modelsEndpointQueried = 0

        val mockGroqClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                val jsonMedia = "application/json; charset=utf-8".toMediaType()

                when {
                    url == "https://api.groq.com/openai/v1/models" -> {
                        modelsEndpointQueried++
                        val body = """
                            {
                              "data": [
                                { "id": "whisper-large-v3-turbo", "active": true },
                                { "id": "openai/gpt-oss-safeguard-20b", "active": true },
                                { "id": "inactive-chat-model", "active": false },
                                { "id": "qwen/qwen3-32b", "active": true },
                                { "id": "openai/gpt-oss-20b", "active": true }
                              ]
                            }
                        """.trimIndent()
                        okhttp3.Response.Builder()
                            .request(req)
                            .protocol(okhttp3.Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(body.toResponseBody(jsonMedia))
                            .build()
                    }

                    url == "https://api.groq.com/openai/v1/chat/completions" -> {
                        val buf = okio.Buffer()
                        req.body?.writeTo(buf)
                        val sentJson = org.json.JSONObject(buf.readUtf8())
                        val requestedModel = sentJson.getString("model")
                        attemptedChatModels.add(requestedModel)

                        if (requestedModel == "openai/gpt-oss-120b") {
                            val errBody = """
                                {
                                  "error": {
                                    "message": "The model `openai/gpt-oss-120b` does not exist or you do not have access to it.",
                                    "code": "model_not_found"
                                  }
                                }
                            """.trimIndent()
                            okhttp3.Response.Builder()
                                .request(req)
                                .protocol(okhttp3.Protocol.HTTP_1_1)
                                .code(404)
                                .message("Not Found")
                                .body(errBody.toResponseBody(jsonMedia))
                                .build()
                        } else {
                            val okBody = """
                                {
                                  "choices": [
                                    { "message": { "role": "assistant", "content": "Sinopsis traducida sin errores." } }
                                  ]
                                }
                            """.trimIndent()
                            okhttp3.Response.Builder()
                                .request(req)
                                .protocol(okhttp3.Protocol.HTTP_1_1)
                                .code(200)
                                .message("OK")
                                .body(okBody.toResponseBody(jsonMedia))
                                .build()
                        }
                    }

                    else -> error("Unexpected URL: $url")
                }
            }
            .build()

        val service = GroqAiService(mockGroqClient)
        val pingRes = service.testConnection("gsk_test_dummy_key", "openai/gpt-oss-120b")
        assertTrue(pingRes.isSuccess)
        assertEquals(1, modelsEndpointQueried)
        // First tried openai/gpt-oss-120b (HTTP 404), then queried GET /models, skipped whisper/safeguard/inactive, and picked first active chat model qwen/qwen3-32b!
        assertEquals(listOf("openai/gpt-oss-120b", "qwen/qwen3-32b"), attemptedChatModels)
        assertEquals("qwen/qwen3-32b", service.lastResolvedChatModel)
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
        assertEquals(com.zuekotv.app.data.model.AspectRatioMode.SIXTEEN_NINE, com.zuekotv.app.data.model.AspectRatioMode.ZOOM.next())
        assertEquals(com.zuekotv.app.data.model.AspectRatioMode.FILL, com.zuekotv.app.data.model.AspectRatioMode.SIXTEEN_NINE.next())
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

    @Test
    fun smartFolderClassifier_cleansDirtyIptvChannelNames_andClassifiesSmartFolders() {
        val cls = com.zuekotv.app.util.SmartFolderClassifier

        assertEquals("ESPN 2", cls.cleanIptvChannelName("|ES| HD - ESPN 2 FHD [VIP]"))
        assertEquals("Cartoon Network", cls.cleanIptvChannelName("[LAT] Cartoon Network 1080p HEVC"))
        assertEquals("CNN en Español", cls.cleanIptvChannelName("MX: CNN en Español |HD| [60FPS]"))
        assertEquals("MTV Hits", cls.cleanIptvChannelName("★ FHD | MTV Hits (1080p)"))

        assertEquals(
            com.zuekotv.app.data.model.SmartFolderKind.SPORTS,
            cls.classifySmartFolder("ESPN 2", "Canales Premium")
        )
        assertEquals(
            com.zuekotv.app.data.model.SmartFolderKind.KIDS,
            cls.classifySmartFolder("Cartoon Network", "Entretenimiento")
        )
        assertEquals(
            com.zuekotv.app.data.model.SmartFolderKind.NEWS,
            cls.classifySmartFolder("DW Español", "Informativos 24h")
        )
        assertEquals(
            com.zuekotv.app.data.model.SmartFolderKind.MUSIC,
            cls.classifySmartFolder("MTV Hits", "Conciertos")
        )
        assertEquals(
            com.zuekotv.app.data.model.SmartFolderKind.MOVIES_SERIES,
            cls.classifySmartFolder("HBO Mundi", "Películas")
        )
        // AI-cached folder override tag
        assertEquals(
            com.zuekotv.app.data.model.SmartFolderKind.SPORTS,
            cls.classifySmartFolder("Canal Evento 1", "General", explicitGenreHint = "FOLDER:SPORTS")
        )
    }

    @Test
    fun directHttpStremioAddonFilter_removesPureInfoHashTorrents_andPrioritizesLatinoDirectHttp() {
        val engine = com.zuekotv.app.data.stremio.VodCatalogAddonEngine

        val pureInfoHashTorrent = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "PureTorrentAddon",
            title = "Pelicula 4K Torrent",
            qualityBadge = "4K",
            languageBadge = "Latino",
            isTorrent = true,
            infoHash = "0123456789abcdef0123456789abcdef01234567"
        )
        val magnetOnlyTorrent = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "MagnetAddon",
            title = "Pelicula Magnet",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            isTorrent = true,
            externalOrMagnetUri = "magnet:?xt=urn:btih:abcdef0123456789abcdef0123456789abcdef01"
        )
        val directEnglishMp4 = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "NoTorrent",
            title = "Direct Server 1080p English MP4",
            qualityBadge = "1080p",
            languageBadge = "Inglés",
            directUrl = "https://cdn.example.com/movies/film_en.mp4",
            isTorrent = false
        )
        val directLatinoHls = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "LAT-ADD",
            title = "Servidor Directo HLS 1080p Español Latino",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            directUrl = "https://cdn.example.com/hls/film_latino/master.m3u8",
            isTorrent = false
        )

        val filtered = engine.filterDirectHttpStreams(
            listOf(pureInfoHashTorrent, magnetOnlyTorrent, directEnglishMp4, directLatinoHls)
        )
        assertEquals(2, filtered.size)
        assertTrue(filtered.none { it.isTorrent || it.infoHash.isNotBlank() })
        assertEquals("LAT-ADD", filtered.first().addonName)
        assertEquals("Latino", filtered.first().languageBadge)
    }

    @Test
    fun cyberOrbitalNavigation_andTurboInstantBufferProfile_matchV121AntiRamSpecs() {
        val turbo = com.zuekotv.app.data.model.BufferProfile.TURBO_INSTANT
        assertEquals(15_000, turbo.minBufferMs)
        assertEquals(35_000, turbo.maxBufferMs)
        assertEquals(1_500, turbo.bufferForPlaybackMs)
        assertEquals(3_000, turbo.bufferForPlaybackAfterRebufferMs)
        assertEquals(24 * 1024 * 1024, turbo.targetBufferBytes)

        assertEquals(
            listOf(
                com.zuekotv.app.ui.viewmodel.AppDestination.HOME,
                com.zuekotv.app.ui.viewmodel.AppDestination.LIVE_TV,
                com.zuekotv.app.ui.viewmodel.AppDestination.MOVIES,
                com.zuekotv.app.ui.viewmodel.AppDestination.CINE_PRO,
                com.zuekotv.app.ui.viewmodel.AppDestination.PROFILE_AI,
                com.zuekotv.app.ui.viewmodel.AppDestination.SETTINGS
            ),
            com.zuekotv.app.ui.viewmodel.AppDestination.PRIMARY_DOCK_TABS
        )

        assertEquals(
            listOf(
                com.zuekotv.app.data.model.ChannelViewMode.GRID,
                com.zuekotv.app.data.model.ChannelViewMode.COMPACT_PRO,
                com.zuekotv.app.data.model.ChannelViewMode.ZAPPING_SPLIT
            ),
            com.zuekotv.app.data.model.ChannelViewMode.entries
        )

        assertEquals(8, com.zuekotv.app.data.model.SmartFolderKind.entries.size)
        assertEquals(1, com.zuekotv.app.data.model.RandomWallpaperInterval.EVERY_1_MIN.minutes)
        assertEquals(3, com.zuekotv.app.data.model.RandomWallpaperInterval.EVERY_3_MIN.minutes)
    }

    @Test
    fun backgroundAtmosphereEngine_nonRepeatingShuffleDeck_neverRepeatsWithinCycleOrAcrossBoundaries() {
        val customPhotos = listOf("/data/user/0/com.zuekotv.app/files/custom_backgrounds/user_1.webp")
        val excluded = setOf("bundled:WALLPAPER_01", "bundled:WALLPAPER_02")
        val catalog = com.zuekotv.app.util.BackgroundAtmosphereEngine.buildCatalog(customPhotos, excluded)
        assertEquals(46, catalog.size) // 45 bundled + 1 custom

        val activePool = com.zuekotv.app.util.BackgroundAtmosphereEngine.buildActiveRotationPool(customPhotos, excluded)
        assertEquals(44, activePool.size) // 46 - 2 excluded

        val deck = com.zuekotv.app.util.BackgroundAtmosphereEngine.NonRepeatingShuffleDeck(
            initialPool = activePool,
            keySelector = { it.key },
            random = kotlin.random.Random(42)
        )

        var previousKey: String? = null
        // Run across 8 full reshuffle cycles (44 * 8 = 352 transitions)
        for (cycle in 0 until 8) {
            val seenInThisCycle = HashSet<String>()
            for (step in activePool.indices) {
                val peeked = deck.peekNext()!!
                val emitted = deck.next()!!
                assertEquals(peeked.key, emitted.key)
                if (previousKey != null) {
                    // Never repeats back-to-back, even across reshuffle boundaries!
                    assertTrue("Back-to-back repeat detected: ${emitted.key}", emitted.key != previousKey)
                }
                assertTrue("Duplicate within single shuffle cycle: ${emitted.key}", seenInThisCycle.add(emitted.key))
                previousKey = emitted.key
            }
            assertEquals(activePool.size, seenInThisCycle.size)
        }
    }

    @Test
    fun zuekoTasteEngine_computesDnaSnapshot_andOrbitalRouletteExcludesWatchedAndAbandoned() {
        val events = listOf(
            // Completed >80% + LOVED -> strong positive for Sci-Fi & Thriller
            com.zuekotv.app.data.local.TasteHistoryEventEntity(
                itemKey = "tt0816692",
                title = "Interstellar",
                mediaType = MediaType.MOVIE,
                genresCsv = "Sci-Fi, Adventure",
                releaseYear = 2014,
                durationMinutes = 165,
                languageTag = "Español Latino",
                completionRatio = 0.96f,
                hourOfDay = 21,
                quickFeedback = "LOVED"
            ),
            com.zuekotv.app.data.local.TasteHistoryEventEntity(
                itemKey = "tt1375666",
                title = "Inception",
                mediaType = MediaType.MOVIE,
                genresCsv = "Ciencia Ficción, Thriller, Acción",
                releaseYear = 2010,
                durationMinutes = 148,
                languageTag = "Español Latino",
                completionRatio = 0.92f,
                hourOfDay = 22
            ),
            // Abandoned <15% + NOT_FOR_ME -> negative signal for Terror & added to excludedKeys
            com.zuekotv.app.data.local.TasteHistoryEventEntity(
                itemKey = "tt9990001",
                title = "Slasher Abandonada",
                mediaType = MediaType.MOVIE,
                genresCsv = "Horror",
                releaseYear = 2022,
                durationMinutes = 90,
                languageTag = "Subtitulado",
                completionRatio = 0.08f,
                hourOfDay = 23,
                quickFeedback = "NOT_FOR_ME"
            )
        )

        assertTrue(com.zuekotv.app.util.ZuekoTasteEngine.computeEventSignalWeight(0.90f, "") >= 2.5f)
        assertTrue(com.zuekotv.app.util.ZuekoTasteEngine.computeEventSignalWeight(0.08f, "") < 0f)

        val dna = com.zuekotv.app.util.ZuekoTasteEngine.buildTasteSnapshot(events, activeMood = "Épico")
        assertEquals(2, dna.completedCount)
        assertEquals(1, dna.abandonedCount)
        assertEquals(1, dna.lovedCount)
        assertTrue(dna.topGenres.any { it.genre == "Ciencia Ficción" })
        assertTrue(dna.topGenres.none { it.genre == "Terror" })
        assertTrue("tt0816692" in dna.excludedKeys)
        assertTrue("tt9990001" in dna.excludedKeys)
        assertTrue(dna.toCompactGroqPromptContext().contains("Ciencia Ficción"))

        val candidates = listOf(
            // Already watched -> must be excluded!
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt0816692",
                imdbId = "tt0816692",
                mediaType = MediaType.MOVIE,
                title = "Interstellar",
                posterUrl = "p1",
                genre = "Ciencia Ficción",
                rating = "8.7"
            ),
            // Abandoned -> must be excluded!
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt9990001",
                imdbId = "tt9990001",
                mediaType = MediaType.MOVIE,
                title = "Slasher Abandonada",
                posterUrl = "p2",
                genre = "Terror",
                rating = "5.0"
            ),
            // Unseen high-affinity Sci-Fi movie
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt2543164",
                imdbId = "tt2543164",
                mediaType = MediaType.MOVIE,
                title = "Arrival (La Llegada)",
                posterUrl = "p3",
                genre = "Ciencia Ficción, Misterio",
                rating = "7.9"
            ),
            // Unseen series for ADDICTIVE_SERIES filter
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt11280740",
                imdbId = "tt11280740",
                mediaType = MediaType.SERIES,
                title = "Severance",
                posterUrl = "p4",
                genre = "Ciencia Ficción, Thriller",
                rating = "8.7"
            )
        )

        for (spin in 1..25) {
            val pick = com.zuekotv.app.util.ZuekoTasteEngine.spinOrbitalRoulette(
                candidates = candidates,
                snapshot = dna,
                mode = com.zuekotv.app.data.model.OrbitalRouletteMode.ANY,
                random = kotlin.random.Random(spin)
            )!!
            assertTrue(pick.key != "tt0816692" && pick.key != "tt9990001")
        }

        val seriesPick = com.zuekotv.app.util.ZuekoTasteEngine.spinOrbitalRoulette(
            candidates = candidates,
            snapshot = dna,
            mode = com.zuekotv.app.data.model.OrbitalRouletteMode.ADDICTIVE_SERIES
        )!!
        assertEquals(MediaType.SERIES, seriesPick.mediaType)
        assertEquals("Severance", seriesPick.title)
    }

    @Test
    fun bestUrlSelectorEngine_prioritizesHealthyLatinoStreamsAndOptimalTvTorrents() {
        val deadHttpLatino = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "BrokenHTTP",
            title = "Servidor Caído 1080p Español Latino",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            directUrl = "https://dead.example.com/movie.mp4",
            isTorrent = false
        )
        val giantEnglishTorrent = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "RemuxP2P",
            title = "4K Remux 48GB English",
            qualityBadge = "4K",
            languageBadge = "Inglés",
            isTorrent = true,
            infoHash = "0123456789abcdef0123456789abcdef01234567",
            sizeGb = 48.0,
            seeders = 25
        )
        val fastDebridLatino = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "Torrentio [RD+]",
            title = "1080p WEB-DL Español Latino x264",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            directUrl = "https://rd.example.com/stream.mkv",
            isTorrent = false,
            isDebrid = true,
            sizeGb = 3.1
        )

        val probes = mapOf(
            0 to com.zuekotv.app.util.BestUrlSelectorEngine.HttpProbeTelemetry(httpCode = 503, latencyMs = 900L, isHealthy = false),
            2 to com.zuekotv.app.util.BestUrlSelectorEngine.HttpProbeTelemetry(httpCode = 206, latencyMs = 145L, isHealthy = true)
        )

        val result = com.zuekotv.app.util.BestUrlSelectorEngine.selectBestVodStreamForTv(
            streams = listOf(deadHttpLatino, giantEnglishTorrent, fastDebridLatino),
            isTvDevice = true,
            probes = probes
        )!!
        assertEquals(2, result.bestIndex)
        assertEquals(206, result.httpStatus)
        assertTrue(result.reasonEs.contains("#1 Mejor URL para TV"))
    }

    @Test
    fun torrentSequentialWindows_andHybridDebridTorrentDirectBadges_matchV120Specs() {
        val (headerWindow, tailMoovWindow) = com.zuekotv.app.data.torrent.TorrentStreamEngine
            .computeSequentialPriorityWindows(firstPiece = 0, lastPiece = 999)
        // 1000 pieces -> first 2% = 20 pieces (0..19), last 1% = 10 pieces (990..999)
        assertEquals(0..19, headerWindow)
        assertEquals(990..999, tailMoovWindow)

        val torrentStream = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "Torrentio",
            title = "1080p Latino",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            isTorrent = true,
            infoHash = "abcdef0123456789abcdef0123456789abcdef01"
        )
        val debridStream = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "Comet [RD+]",
            title = "1080p Latino",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            directUrl = "https://debrid.example.com/v.mkv",
            isTorrent = false,
            isDebrid = true
        )
        val directStream = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "NoTorrent",
            title = "1080p HLS",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            directUrl = "https://cdn.example.com/v.m3u8",
            isTorrent = false,
            isDebrid = false
        )

        assertEquals("TORRENT ⚡", torrentStream.sourceKindBadge)
        assertEquals("DEBRID ⚡", debridStream.sourceKindBadge)
        assertEquals("DIRECTO", directStream.sourceKindBadge)
        assertTrue(
            com.zuekotv.app.data.stremio.VodCatalogAddonEngine.detectIsDebridStream(
                "Torrentio [RD+]",
                "1080p",
                "https://real-debrid.example.com/d/abc/video.mkv"
            )
        )
        assertFalse(
            com.zuekotv.app.data.stremio.VodCatalogAddonEngine.detectIsDebridStream(
                "NoTorrent",
                "1080p Direct",
                "https://cdn.example.com/v.m3u8"
            )
        )
    }

    @Test
    fun semanaZueko_cinematographicRankings_remakes_andWeeklyPriorityTiers() {
        val curator = com.zuekotv.app.data.stremio.CineCatalogCurator
        val remakes = curator.getBestRemakesCatalog()
        assertTrue(remakes.size >= 10)
        assertTrue(remakes.all { it.id.startsWith("tt") && it.originalYear.isNotBlank() && it.remakeYear.isNotBlank() })

        val curYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()
        val sampleMovies = listOf(
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt15239678",
                imdbId = "tt15239678",
                mediaType = MediaType.MOVIE,
                title = "Dune: Parte Dos",
                posterUrl = "p1",
                year = curYear,
                rating = "8.6",
                genre = "Ciencia Ficción"
            ),
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt15398776",
                imdbId = "tt15398776",
                mediaType = MediaType.MOVIE,
                title = "Oppenheimer",
                posterUrl = "p2",
                year = "2023",
                rating = "8.4",
                genre = "Drama"
            )
        )
        val semanaRows = curator.buildSemanaZuekoRows(
            moviesPool = sampleMovies,
            seriesPool = emptyList(),
            tasteSnapshot = com.zuekotv.app.data.model.UserTasteSnapshot()
        )
        assertEquals(3, semanaRows.size)

        val topYear = curator.buildTopMoviesOfYear(sampleMovies, curYear.toInt())
        assertEquals("Dune: Parte Dos", topYear.first().title)

        val filtered = curator.filterInteractiveRanking(
            pool = sampleMovies,
            minRating = 8.5,
            genreFilter = "Ciencia Ficción",
            yearFilter = "Todos",
            languageOrSourceFilter = "Películas"
        )
        assertEquals(1, filtered.size)
        assertEquals("tt15239678", filtered.first().imdbId)

        val sortedPriorities = com.zuekotv.app.data.model.WeeklyPriorityTier.entries.sortedBy { it.sortRank }
        assertEquals(
            listOf(
                com.zuekotv.app.data.model.WeeklyPriorityTier.WATCH_TODAY,
                com.zuekotv.app.data.model.WeeklyPriorityTier.THIS_WEEK,
                com.zuekotv.app.data.model.WeeklyPriorityTier.BACKLOG
            ),
            sortedPriorities
        )
    }

    @Test
    fun antiRamBestUrlSelector_rejectsOversizedRemuxes_prioritizesFastDirectHttp_andComputesRunnerUpFailover() {
        val tvHealth = com.zuekotv.app.data.model.DeviceHealthTelemetry(
            availRamMb = 510L,
            totalRamMb = 2048L,
            freeDiskMb = 900L,
            torrentCacheMb = 12L,
            imageCacheMb = 18L,
            isTvOrLowRam = true
        )

        val giantRemux38Gb = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "Torrentio",
            title = "Pelicula 2160p UHD BDRemux Español Latino HEVC",
            qualityBadge = "4K",
            languageBadge = "Latino",
            isTorrent = true,
            infoHash = "1111111111111111111111111111111111111111",
            sizeGb = 38.4,
            seeders = 210
        )
        val optimalTvTorrent = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "Torrentio",
            title = "Pelicula 1080p WEB-DL x264 Español Latino",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            isTorrent = true,
            infoHash = "2222222222222222222222222222222222222222",
            sizeGb = 2.4,
            seeders = 185
        )
        val fastDirectLatino = com.zuekotv.app.data.model.VodAddonStream(
            addonName = "LAT-ADD",
            title = "Directo HLS 1080p Español Latino",
            qualityBadge = "1080p",
            languageBadge = "Latino",
            directUrl = "https://cdn.latadd.example.org/hls/movie/master.m3u8",
            isTorrent = false
        )

        assertTrue(com.zuekotv.app.util.BestUrlSelectorEngine.isTorrentOversizedForTv(giantRemux38Gb, tvHealth))
        assertFalse(com.zuekotv.app.util.BestUrlSelectorEngine.isTorrentOversizedForTv(optimalTvTorrent, tvHealth))

        // Case A: Healthy direct HTTP + optimal torrent + 38GB Remux -> #1 is fast direct HTTP, #2 runner-up is 2.4GB torrent
        val probes = mapOf(
            2 to com.zuekotv.app.util.BestUrlSelectorEngine.HttpProbeTelemetry(
                httpCode = 200,
                latencyMs = 130L,
                isHealthy = true
            )
        )
        val resDirectWins = com.zuekotv.app.util.BestUrlSelectorEngine.selectBestVodStreamForTv(
            streams = listOf(giantRemux38Gb, optimalTvTorrent, fastDirectLatino),
            isTvDevice = true,
            probes = probes,
            health = tvHealth
        )!!
        assertEquals(2, resDirectWins.bestIndex)
        assertEquals(1, resDirectWins.runnerUpIndex)
        assertTrue(resDirectWins.ramSafeBadge.contains("0 MB caché P2P"))
        assertTrue(resDirectWins.summaryLineEs.isNotBlank())

        // Case B: Torrents only -> rejects 38GB Remux despite 210 seeders and selects 2.4GB 1080p Latino x264
        val resTorrentOnly = com.zuekotv.app.util.BestUrlSelectorEngine.selectBestVodStreamForTv(
            streams = listOf(giantRemux38Gb, optimalTvTorrent),
            isTvDevice = true,
            health = tvHealth
        )!!
        assertEquals(1, resTorrentOnly.bestIndex)
        assertTrue(resTorrentOnly.ramSafeBadge.contains("≤200 MB"))
    }

    @Test
    fun torrentSlidingWindow200MbPlan_preservesHeaderAndMoovTail_andPrunesPlayedPieces() {
        // 4 GB video file split into 2,000 pieces of 2 MB each (total = 4,000 MB)
        val pieceBytes = 2L * 1024L * 1024L
        val plan = com.zuekotv.app.data.torrent.TorrentStreamEngine.computeSlidingWindowPiecePlan(
            firstPiece = 0,
            lastPiece = 1999,
            currentPlayPiece = 600,
            pieceLengthBytes = pieceBytes,
            maxWindowBytes = com.zuekotv.app.data.torrent.TorrentStreamEngine.SLIDING_WINDOW_MAX_BYTES // 200 MB = 100 pieces
        )

        // First 2% header (0..39 = 40 pieces) and last 1% moov tail (1980..1999 = 20 pieces) always preserved
        assertEquals(0..39, plan.headerRange)
        assertEquals(1980..1999, plan.tailMoovRange)
        assertEquals(100, plan.maxWindowPieces)

        // Active sliding window covers piece 600 with small lookback + forward sequential lookahead
        assertTrue(600 in plan.activeSlidingRange)
        val totalRetainedPieces =
            plan.headerRange.count() + plan.tailMoovRange.count() + plan.activeSlidingRange.count()
        assertTrue("Expected total retained pieces <= 100 (~200 MB), got $totalRetainedPieces", totalRetainedPieces <= 100)

        // Already-played pieces between header (40) and windowStart (plan.activeSlidingRange.first - 1) are marked for pruning!
        assertEquals(1, plan.prunedPlayedRanges.size)
        val pruned = plan.prunedPlayedRanges.first()
        assertEquals(40, pruned.first)
        assertEquals(plan.activeSlidingRange.first - 1, pruned.last)
        assertTrue(pruned.none { it in plan.headerRange || it in plan.tailMoovRange || it in plan.activeSlidingRange })
    }

    @Test
    fun progressiveLiveSubtitleTranslator_prioritizesCurrentPlaybackMinuteBatch_andPreserves100PercentTimestamps() = runBlocking {
        // Build an 80-cue English SRT spanning 00:00:30 to 00:40:00 (every 30 seconds)
        val sb = StringBuilder()
        for (idx in 1..80) {
            val totalSec = idx * 30
            val mm = totalSec / 60
            val ss = totalSec % 60
            val startTs = String.format(java.util.Locale.US, "00:%02d:%02d,250", mm, ss)
            val endTs = String.format(java.util.Locale.US, "00:%02d:%02d,900", mm, (ss + 4).coerceAtMost(59))
            sb.append(idx).append('\n')
            sb.append("$startTs --> $endTs\n")
            sb.append("Original English line number $idx\n\n")
        }
        val rawSrt = sb.toString()
        val parsedCues = GroqAiService.parseSubtitleBlocks(rawSrt)
        assertEquals(80, parsedCues.size)
        assertEquals(20L * 60_000L + 250L, GroqAiService.parseCueStartMs("00:20:00,250 --> 00:20:04,900"))

        // User is currently watching around minute 20:00 (cue #40 lives in batch #2: cues 26..50)
        val playbackPosMs = 20L * 60_000L
        val orderedBatches = GroqAiService.orderBatchesAroundPlaybackPosition(
            cues = parsedCues,
            currentPositionMs = playbackPosMs,
            batchSize = 25
        )
        assertEquals(4, orderedBatches.size)
        // Batch containing cue #40 (26..50) MUST be translated first!
        assertEquals(26, orderedBatches[0].first().index)
        assertEquals(50, orderedBatches[0].last().index)
        // Followed by forward batches (51..75, 76..80) and finally earlier batch (1..25)
        assertEquals(51, orderedBatches[1].first().index)
        assertEquals(76, orderedBatches[2].first().index)
        assertEquals(1, orderedBatches[3].first().index)

        // End-to-end progressive translation test with mock HTTP + Groq client & temp cache directory
        var groqBatchCalls = 0
        val mockClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                when {
                    url == "https://subs.example.org/movie_en.srt" -> {
                        okhttp3.Response.Builder()
                            .request(req)
                            .protocol(okhttp3.Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(rawSrt.toResponseBody("text/plain; charset=utf-8".toMediaType()))
                            .build()
                    }
                    url == "https://api.groq.com/openai/v1/chat/completions" -> {
                        groqBatchCalls++
                        val buf = okio.Buffer()
                        req.body?.writeTo(buf)
                        val bodyJson = org.json.JSONObject(buf.readUtf8())
                        val userContent = bodyJson.getJSONArray("messages")
                            .getJSONObject(1)
                            .getString("content")
                        val inArr = org.json.JSONArray(userContent)
                        val outItems = org.json.JSONArray()
                        for (i in 0 until inArr.length()) {
                            val item = inArr.getJSONObject(i)
                            val cueIdx = item.getInt("i")
                            outItems.put(
                                org.json.JSONObject()
                                    .put("i", cueIdx)
                                    .put("t", "Línea traducida al español #$cueIdx")
                            )
                        }
                        val replyPayload = org.json.JSONObject()
                            .put(
                                "choices",
                                org.json.JSONArray().put(
                                    org.json.JSONObject().put(
                                        "message",
                                        org.json.JSONObject()
                                            .put("role", "assistant")
                                            .put("content", org.json.JSONObject().put("items", outItems).toString())
                                    )
                                )
                            )
                        okhttp3.Response.Builder()
                            .request(req)
                            .protocol(okhttp3.Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(replyPayload.toString().toResponseBody("application/json; charset=utf-8".toMediaType()))
                            .build()
                    }
                    else -> error("Unexpected URL in subtitle test: $url")
                }
            }
            .build()

        val tempRoot = java.nio.file.Files.createTempDirectory("zueko_sub_test").toFile()
        val subsEsDir = java.io.File(tempRoot, "subs_es")
        try {
            val aiService = GroqAiService(mockClient)
            var firstWindowCallbacks = 0
            var firstSnapshotContainsCue40InSpanish = false

            val finalFile = aiService.translateSubtitleProgressivelyToSpanish(
                apiKey = "gsk_unit_test_key",
                subtitleUrl = "https://subs.example.org/movie_en.srt",
                cacheSubDir = subsEsDir,
                currentPositionMs = playbackPosMs,
                onFirstWindowReady = { partialFile ->
                    firstWindowCallbacks++
                    val partialText = partialFile.readText(Charsets.UTF_8)
                    firstSnapshotContainsCue40InSpanish = partialText.contains("Línea traducida al español #40")
                }
            ).getOrThrow()

            assertEquals(1, firstWindowCallbacks)
            assertTrue("First progressive window must already contain Spanish cue #40 at minute 20:00", firstSnapshotContainsCue40InSpanish)
            assertEquals(4, groqBatchCalls)

            // Verify 100% of original timestamps and indices are preserved intact in final SRT
            val translatedCues = GroqAiService.parseSubtitleBlocks(finalFile.readText(Charsets.UTF_8))
            assertEquals(parsedCues.size, translatedCues.size)
            for (i in parsedCues.indices) {
                assertEquals(parsedCues[i].index, translatedCues[i].index)
                assertEquals(parsedCues[i].timingLine, translatedCues[i].timingLine)
                assertEquals("Línea traducida al español #${i + 1}", translatedCues[i].textLines.joinToString("\n"))
            }

            // Second call (e.g. after pause/rewind) hits local temp cache with 0 extra Groq calls!
            aiService.translateSubtitleProgressivelyToSpanish(
                apiKey = "gsk_unit_test_key",
                subtitleUrl = "https://subs.example.org/movie_en.srt",
                cacheSubDir = subsEsDir,
                currentPositionMs = 5_000L
            ).getOrThrow()
            assertEquals(4, groqBatchCalls)

            // Cleanup removes 100% of cached translated subtitle files
            val freedBytes = GroqAiService.clearTranslatedSubtitlesCache(tempRoot)
            assertTrue(freedBytes > 0L)
            assertTrue(subsEsDir.listFiles().isNullOrEmpty())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun doctorZuekoAiDiagnostics_detectsDeadAddonsHighCacheModelDriftAndTurboTv_withOneTapFixes() {
        // 1. Optimal system -> GREEN & zero fixes needed
        val (greenLevel, greenFixes) = com.zuekotv.app.util.DoctorZuekoEngine.evaluateRulesLocally(
            turboTvEnabled = true,
            isTvOrLowRam = true,
            availRamMb = 920L,
            totalRamMb = 2048L,
            freeDiskMb = 3200L,
            totalCacheMb = 18L,
            addonChecks = listOf(
                com.zuekotv.app.util.DoctorZuekoEngine.AddonPingCheck(1L, "Cinemeta", true, 120L, 200),
                com.zuekotv.app.util.DoctorZuekoEngine.AddonPingCheck(2L, "LAT-ADD", true, 185L, 200)
            ),
            activeM3uCount = 2,
            brokenM3uNames = emptyList(),
            totalChannels = 420,
            netLatencyMs = 95L,
            groqConfigured = true,
            groqOk = true,
            configuredGroqModel = "openai/gpt-oss-120b",
            resolvedGroqModel = "openai/gpt-oss-120b"
        )
        assertEquals(com.zuekotv.app.data.model.DoctorHealthLevel.GREEN, greenLevel)
        assertTrue(greenFixes.isEmpty())

        // 2. Degraded TV state -> generates all 4 actionable 1-tap fixes
        val (alertLevel, fixes) = com.zuekotv.app.util.DoctorZuekoEngine.evaluateRulesLocally(
            turboTvEnabled = false,
            isTvOrLowRam = true,
            availRamMb = 310L,
            totalRamMb = 1536L,
            freeDiskMb = 410L,
            totalCacheMb = 115L,
            addonChecks = listOf(
                com.zuekotv.app.util.DoctorZuekoEngine.AddonPingCheck(10L, "AddonCaido", false, 4000L, 502),
                com.zuekotv.app.util.DoctorZuekoEngine.AddonPingCheck(11L, "NoTorrent", true, 160L, 200)
            ),
            activeM3uCount = 1,
            brokenM3uNames = emptyList(),
            totalChannels = 120,
            netLatencyMs = 140L,
            groqConfigured = true,
            groqOk = true,
            configuredGroqModel = "openai/gpt-oss-120b",
            resolvedGroqModel = "openai/gpt-oss-20b"
        )
        assertEquals(com.zuekotv.app.data.model.DoctorHealthLevel.RED, alertLevel)
        val kinds = fixes.map { it.kind }.toSet()
        assertTrue(com.zuekotv.app.data.model.DoctorActionKind.DISABLE_DEAD_ADDONS in kinds)
        assertTrue(com.zuekotv.app.data.model.DoctorActionKind.CLEAR_CACHE_AND_RAM in kinds)
        assertTrue(com.zuekotv.app.data.model.DoctorActionKind.RECOVER_GROQ_MODEL in kinds)
        assertTrue(com.zuekotv.app.data.model.DoctorActionKind.ENABLE_TURBO_TV in kinds)
        assertEquals(
            listOf(10L),
            fixes.first { it.kind == com.zuekotv.app.data.model.DoctorActionKind.DISABLE_DEAD_ADDONS }.targetAddonIds
        )
    }

    @Test
    fun whatToWatchTodayFivePicks_crossesTasteDnaTimeOfDayAndMoods_andPersistsLocalJsonCache() {
        val vodPool = (1..8).map { i ->
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt800000$i",
                imdbId = "tt800000$i",
                mediaType = if (i % 4 == 0) MediaType.SERIES else MediaType.MOVIE,
                title = "Película Destacada $i",
                posterUrl = "https://img.example.org/p$i.jpg",
                year = "2025",
                rating = "8.${i % 5}",
                genre = if (i % 2 == 0) "Thriller, Ciencia Ficción" else "Acción, Aventura",
                sourceAddonName = "Cinemeta"
            )
        }
        val m3uPool = listOf(
            MediaItemEntity(
                streamKey = "m3u_cine_1",
                sourceId = 1L,
                title = "HBO Estrenos HD",
                cleanTitle = "HBO Estrenos",
                streamUrl = "https://iptv.example.org/live/hbo.m3u8",
                logoUrl = "https://img.example.org/hbo.png",
                category = "Cine",
                mediaType = MediaType.LIVE
            )
        )
        val snapshot = com.zuekotv.app.data.model.UserTasteSnapshot(
            topGenres = listOf(com.zuekotv.app.data.model.GenreAffinityScore("Thriller", 5.0f, 92))
        )

        val nightPicks = com.zuekotv.app.util.ZuekoTasteEngine.buildLocalTodayFivePicks(
            vodCandidates = vodPool,
            m3uCandidates = m3uPool,
            snapshot = snapshot,
            mood = com.zuekotv.app.data.model.TodayForYouMood.SUSPENSE,
            hourOfDay = 22,
            isWeekend = true,
            lastFinishedTitle = "Dark",
            rotationOffset = 0
        )
        assertEquals(5, nightPicks.size)
        assertTrue(nightPicks.all { it.reasonTodayEs.contains("noche") })
        assertTrue(nightPicks.first().reasonTodayEs.contains("Dark"))
        assertTrue(nightPicks.any { it.m3uStreamKey == "m3u_cine_1" })

        // Verify "🔄 Dame otras opciones para hoy" rotates selection
        val rotatedPicks = com.zuekotv.app.util.ZuekoTasteEngine.buildLocalTodayFivePicks(
            vodCandidates = vodPool,
            m3uCandidates = emptyList(),
            snapshot = snapshot,
            mood = com.zuekotv.app.data.model.TodayForYouMood.AUTO,
            hourOfDay = 22,
            isWeekend = false,
            rotationOffset = 1
        )
        assertEquals(5, rotatedPicks.size)

        // Verify local DataStore JSON cache roundtrip preserves all 5 picks + VodCatalogCardItem metadata
        val json = com.zuekotv.app.util.ZuekoTasteEngine.serializeTodayPicksToJson(nightPicks)
        val restored = com.zuekotv.app.util.ZuekoTasteEngine.deserializeTodayPicksFromJson(json)
        assertEquals(5, restored.size)
        assertEquals(nightPicks.first().key, restored.first().key)
        assertEquals(nightPicks.first().title, restored.first().title)
        assertEquals(nightPicks.first().reasonTodayEs, restored.first().reasonTodayEs)
        assertEquals(nightPicks.first().vodCard?.effectiveId, restored.first().vodCard?.effectiveId)
    }

    @Test
    fun permanentFixedKeystore_andImmutableIdentity_verifiedForInPlaceUpdates() {
        assertEquals("com.zuekotv.app", BuildConfig.APPLICATION_ID)
        assertEquals(29, BuildConfig.VERSION_CODE)
        assertEquals("1.4.8", BuildConfig.VERSION_NAME)

        val ksFile = java.io.File("signing/zueko-fixed.jks").takeIf { it.exists() }
            ?: java.io.File("app/signing/zueko-fixed.jks")
        assertTrue("Permanent keystore zueko-fixed.jks must exist in repository", ksFile.exists())

        val ks = java.security.KeyStore.getInstance("JKS")
        ksFile.inputStream().use { ks.load(it, "ZuekoTvFixed2026!".toCharArray()) }
        assertTrue(ks.containsAlias("zueko_fixed_key"))
        val cert = ks.getCertificate("zueko_fixed_key") as java.security.cert.X509Certificate
        assertTrue(cert.subjectX500Principal.name.contains("CN=ZUEKO TV"))
    }

    @Test
    fun tvVisualDensitySpec_guaranteesAtLeastThreeCompleteRowsOn540dpAndroidTv() {
        val spec = com.zuekotv.app.ui.screens.TvVisualDensitySpec

        // 1. 1080p Android TV viewport (540 dp total - 52 dp TopStatusBar = 488 dp content area)
        assertEquals(540, spec.TV_VIEWPORT_HEIGHT_DP)
        assertEquals(52, spec.TOP_STATUS_BAR_HEIGHT_DP)
        assertEquals(488, spec.availableHeightBelowTopBarDp())

        // 2. Grid density: 7..8 columns on TV (7), 3 comfortable columns on mobile, 8 dp compact spacing
        assertTrue(spec.TV_GRID_COLUMNS in 7..8)
        assertEquals(3, spec.MOBILE_GRID_COLUMNS)
        assertEquals(8, spec.TV_GRID_SPACING_DP)

        // 3. Card dimensions: poster in 102..110 dp window (103 dp), 11.sp 1-line title (18 dp), total row height <= 138 dp (121 dp)
        assertTrue(spec.TV_POSTER_HEIGHT_DP in 102..110)
        assertTrue(spec.TV_CARD_TOTAL_HEIGHT_DP <= 138)
        assertEquals(34, spec.TV_FILTER_BAR_HEIGHT_DP)
        assertEquals(13, spec.TV_CATEGORY_TITLE_SP)
        assertEquals(1.0f, spec.TV_FOCUS_SCALE, 0.001f)

        // 4. 3 complete grid rows = 3 * 121 + 2 * 8 = 379 dp <= 410 dp
        assertEquals(379, spec.heightOfThreeCompleteGridRowsDp())
        assertTrue(spec.heightOfThreeCompleteGridRowsDp() <= 410)

        // Standalone screens (Películas PRO, Series, AddonHub, Smart Folders): >= 3 complete rows
        assertTrue(spec.visibleCompleteGridRowsOnTv(extraHeaderHeightDp = 0) >= 3)

        // Listas M3U Grid View (TV en Vivo, Películas M3U, Series M3U, Favoritos M3U) below single 34.dp bar: >= 3 complete rows
        assertTrue(spec.visibleCompleteM3uGridRowsOnTv() >= 3)

        // Nested Cine PRO sub-tabs (Movies, Series, Rankings, Remakes, Estrenos, Por Estrenar) below 38 dp sub-tab bar: >= 3 complete rows
        assertTrue(spec.visibleCompleteGridRowsOnTv(extraHeaderHeightDp = 38) >= 3)

        // Inicio (below single-line 34.dp mood/action bar = 42 dp chrome) & Semana Zueko / Por Add-on: >= 3 complete rows simultaneously
        assertEquals(430, spec.heightOfThreeCompleteCategoryCarouselRowsDp())
        assertTrue(spec.visibleCompleteHomeRowsOnTv() >= 3)
        assertTrue(spec.visibleCompleteCategoryCarouselRowsOnTv(extraHeaderHeightDp = 42) >= 3)
    }

    @Test
    fun turboTvV123_smartAccordionSideRail_tvStaticBackground_and180x270Thumbnails() {
        // 1. Smart Accordion Left Rail: expanding one drawer automatically collapses all other drawers
        var openDrawer: com.zuekotv.app.ui.viewmodel.AppDestination? = null
        openDrawer = SideRailAccordionController.toggleDrawer(openDrawer, com.zuekotv.app.ui.viewmodel.AppDestination.LIVE_TV)
        assertEquals(com.zuekotv.app.ui.viewmodel.AppDestination.LIVE_TV, openDrawer)
        assertTrue(SideRailAccordionController.subItemsFor(openDrawer!!).isNotEmpty())

        // Opening CINE_PRO collapses LIVE_TV automatically
        openDrawer = SideRailAccordionController.toggleDrawer(openDrawer, com.zuekotv.app.ui.viewmodel.AppDestination.CINE_PRO)
        assertEquals(com.zuekotv.app.ui.viewmodel.AppDestination.CINE_PRO, openDrawer)

        // Opening SETTINGS collapses CINE_PRO automatically
        openDrawer = SideRailAccordionController.toggleDrawer(openDrawer, com.zuekotv.app.ui.viewmodel.AppDestination.SETTINGS)
        assertEquals(com.zuekotv.app.ui.viewmodel.AppDestination.SETTINGS, openDrawer)

        // Toggling same drawer again or clicking HOME collapses open drawer
        assertEquals(null, SideRailAccordionController.toggleDrawer(openDrawer, com.zuekotv.app.ui.viewmodel.AppDestination.SETTINGS))
        assertEquals(null, SideRailAccordionController.toggleDrawer(openDrawer, com.zuekotv.app.ui.viewmodel.AppDestination.HOME))

        // 2. Ultralight static default background on Android TV (1-min random rotation OFF by default on TV, ON on Mobile)
        assertTrue(com.zuekotv.app.data.prefs.AppSettingsRepository.isEffectiveTvMode(com.zuekotv.app.data.model.DeviceUiMode.TV, false))
        assertTrue(com.zuekotv.app.data.prefs.AppSettingsRepository.isEffectiveTvMode(com.zuekotv.app.data.model.DeviceUiMode.UNSET, true))
        assertTrue(!com.zuekotv.app.data.prefs.AppSettingsRepository.isEffectiveTvMode(com.zuekotv.app.data.model.DeviceUiMode.MOBILE, true))

        assertEquals(
            com.zuekotv.app.data.model.PresetWallpaper.COSMIC_NEBULA,
            com.zuekotv.app.data.prefs.AppSettingsRepository.defaultWallpaperPresetForDevice(isTvDevice = true)
        )
        assertEquals(false, com.zuekotv.app.data.prefs.AppSettingsRepository.defaultRandomRotationForDevice(isTvDevice = true))

        assertEquals(
            com.zuekotv.app.data.model.PresetWallpaper.BUNDLED_IMAGE,
            com.zuekotv.app.data.prefs.AppSettingsRepository.defaultWallpaperPresetForDevice(isTvDevice = false)
        )
        assertEquals(true, com.zuekotv.app.data.prefs.AppSettingsRepository.defaultRandomRotationForDevice(isTvDevice = false))

        // 3. Ultra-fast TV thumbnail dimensions capped strictly at 180x270 px
        val (tvW, tvH) = com.zuekotv.app.ui.components.resolveOptimalArtworkDimensions(
            isTvDevice = true,
            requestedWidthPx = 300,
            requestedHeightPx = 450
        )
        assertEquals(180, tvW)
        assertEquals(270, tvH)

        val (mobW, mobH) = com.zuekotv.app.ui.components.resolveOptimalArtworkDimensions(
            isTvDevice = false,
            requestedWidthPx = 280,
            requestedHeightPx = 420
        )
        assertEquals(280, mobW)
        assertEquals(420, mobH)
    }

    @Test
    fun strictStremioVsM3uSeparation_blocksAllM3uLeakageAcrossStremioCatalogsHeroAndTodayAi() {
        val guard = com.zuekotv.app.util.StremioM3uSeparationGuard

        val pureStremioMovie = com.zuekotv.app.data.model.VodCatalogCardItem(
            id = "tt15239678",
            imdbId = "tt15239678",
            rawCatalogType = "movie",
            mediaType = MediaType.MOVIE,
            title = "Dune: Parte Dos",
            posterUrl = "https://img.example.org/dune2.jpg",
            sourceAddonName = "Cinemeta"
        )
        val pureAnimeAddonSeries = com.zuekotv.app.data.model.VodCatalogCardItem(
            id = "kitsu:43806",
            imdbId = "",
            rawCatalogType = "anime",
            mediaType = MediaType.SERIES,
            title = "Solo Leveling",
            posterUrl = "https://img.example.org/solo.jpg",
            sourceAddonId = 4L,
            sourceAddonName = "Kitsu Anime"
        )
        val leakedM3uVodMovie = com.zuekotv.app.data.model.VodCatalogCardItem(
            id = "m3u_stream_99",
            imdbId = "",
            rawCatalogType = "m3u_movie",
            mediaType = MediaType.MOVIE,
            title = "Película Filtrada M3U",
            posterUrl = "https://iptv.example.org/p.jpg",
            sourceAddonName = "M3U"
        )
        val leakedLiveChannelCard = com.zuekotv.app.data.model.VodCatalogCardItem(
            id = "iptv_ch_1",
            imdbId = "",
            rawCatalogType = "iptv",
            mediaType = MediaType.LIVE,
            title = "Canal Deportes Live",
            posterUrl = "https://iptv.example.org/ch1.png",
            sourceAddonName = "Lista IPTV.m3u8"
        )

        val cleanedCards = guard.enforcePureStremioCards(
            listOf(pureStremioMovie, leakedM3uVodMovie, pureAnimeAddonSeries, leakedLiveChannelCard)
        )
        assertEquals(listOf("tt15239678", "kitsu:43806"), cleanedCards.map { it.id })

        val mixedRows = listOf(
            com.zuekotv.app.data.model.VodCatalogRow(
                rowId = "stremio_top",
                title = "Tendencias Stremio",
                items = listOf(pureStremioMovie, leakedM3uVodMovie)
            ),
            com.zuekotv.app.data.model.VodCatalogRow(
                rowId = "m3u_leaked_row",
                title = "Mis M3U Películas",
                items = listOf(leakedM3uVodMovie)
            )
        )
        val pureRows = guard.enforcePureStremioRows(mixedRows)
        assertEquals(1, pureRows.size)
        assertEquals("stremio_top", pureRows.first().rowId)
        assertEquals(listOf("tt15239678"), pureRows.first().items.map { it.id })

        val mixedHero = listOf(
            com.zuekotv.app.data.model.HeroShowcaseItem(
                key = "hero_vod_tt15239678",
                title = "Dune: Parte Dos",
                synopsis = "Sci-Fi",
                backdropUrl = "b1",
                posterUrl = "p1",
                mediaType = MediaType.MOVIE,
                qualityBadge = "4K",
                languageBadge = "LATINO",
                vodCard = pureStremioMovie
            ),
            com.zuekotv.app.data.model.HeroShowcaseItem(
                key = "hero_live_espn",
                title = "ESPN En Vivo",
                synopsis = "Canal M3U",
                backdropUrl = "b2",
                posterUrl = "p2",
                mediaType = MediaType.LIVE,
                qualityBadge = "FHD",
                languageBadge = "EN VIVO",
                m3uStreamKey = "espn_stream_1"
            )
        )
        val pureHero = guard.enforcePureStremioHeroItems(mixedHero)
        assertEquals(1, pureHero.size)
        assertEquals("hero_vod_tt15239678", pureHero.first().key)

        // Pure Stremio Today 5 Picks + daily JSON cache roundtrip
        val stremioPool = (1..7).map { idx ->
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt910000$idx",
                imdbId = "tt910000$idx",
                mediaType = if (idx % 3 == 0) MediaType.SERIES else MediaType.MOVIE,
                title = "Estreno Stremio $idx",
                posterUrl = "https://img.example.org/s$idx.jpg",
                year = "2026",
                rating = "8.$idx",
                genre = "Acción, Ciencia Ficción",
                sourceAddonName = "Cinemeta"
            )
        }
        val pureFiveToday = guard.enforcePureStremioTodayPicks(
            com.zuekotv.app.util.ZuekoTasteEngine.buildLocalTodayFivePicks(
                vodCandidates = stremioPool,
                m3uCandidates = emptyList(),
                snapshot = com.zuekotv.app.data.model.UserTasteSnapshot(),
                mood = com.zuekotv.app.data.model.TodayForYouMood.ACTION,
                hourOfDay = 21,
                isWeekend = false
            )
        )
        assertEquals(5, pureFiveToday.size)
        assertTrue(pureFiveToday.all { it.m3uStreamKey.isBlank() && it.vodCard != null })
    }

    @Test
    fun portableBackupZuekoJson_exportsAndRestoresM3uEpgStremioAddonsFavoritesWeeklyPlanAndAutoPlayAi() {
        val originalSnapshot = com.zuekotv.app.data.backup.PortableBackupSnapshot(
            settings = com.zuekotv.app.data.prefs.AppSettingsState(
                deviceUiMode = com.zuekotv.app.data.model.DeviceUiMode.TV,
                autoPlayBestUrlAi = true,
                bufferProfile = com.zuekotv.app.data.model.BufferProfile.TURBO_INSTANT,
                randomWallpaperEnabled = false,
                groqEnabled = true,
                groqApiKey = "gsk_secret_portable_test",
                groqModel = "openai/gpt-oss-120b"
            ),
            includeGroqKey = false,
            sources = listOf(
                com.zuekotv.app.data.local.PlaylistSourceEntity(
                    id = 1L,
                    name = "TV Abierta & Deportes",
                    type = SourceType.M3U_URL,
                    url = "https://iptv.example.org/latam.m3u8",
                    epgUrl = "https://epg.example.org/guide.xml.gz",
                    isEnabled = true,
                    autoUpdateHours = 12
                )
            ),
            vodAddons = listOf(
                com.zuekotv.app.data.local.VodAddonEntity(
                    id = 2L,
                    addonId = "com.latadd.stremio",
                    name = "LAT-ADD Directo",
                    manifestUrl = "https://latadd.example.org/manifest.json",
                    baseUrl = "https://latadd.example.org",
                    isEnabled = true,
                    supportsCatalog = true,
                    supportsMeta = true,
                    supportsStream = true,
                    sortOrder = 0
                )
            ),
            vodWatchlist = listOf(
                com.zuekotv.app.data.local.VodWatchlistEntity(
                    imdbId = "tt15239678",
                    mediaType = MediaType.MOVIE,
                    title = "Dune: Parte Dos",
                    posterUrl = "https://img.example.org/dune2.jpg",
                    year = "2024",
                    rating = "8.6"
                )
            ),
            weeklyPlanItems = listOf(
                com.zuekotv.app.data.local.WeeklyPlanItemEntity(
                    itemKey = "tt11280740",
                    imdbId = "tt11280740",
                    title = "Severance",
                    mediaType = MediaType.SERIES,
                    posterUrl = "https://img.example.org/sev.jpg",
                    priorityTier = "WATCH_TODAY"
                )
            ),
            favoriteStreamKeys = listOf("m3u_fav_espn_hd", "m3u_fav_caracol_hd")
        )

        val backupJson = com.zuekotv.app.data.backup.BackupManager.encodePortableSnapshotJson(originalSnapshot)
        // Security check: includeGroqKey = false must NEVER leak groqApiKey into JSON
        assertFalse(backupJson.contains("gsk_secret_portable_test"))

        val restored = com.zuekotv.app.data.backup.BackupManager.parsePortableSnapshotJson(backupJson)
        assertTrue(restored.settings.autoPlayBestUrlAi)
        assertEquals(com.zuekotv.app.data.model.DeviceUiMode.TV, restored.settings.deviceUiMode)
        assertEquals(1, restored.sources.size)
        assertEquals("https://iptv.example.org/latam.m3u8", restored.sources.first().url)
        assertEquals("https://epg.example.org/guide.xml.gz", restored.sources.first().epgUrl)
        assertEquals(1, restored.vodAddons.size)
        assertEquals("https://latadd.example.org/manifest.json", restored.vodAddons.first().manifestUrl)
        assertEquals(listOf("tt15239678"), restored.vodWatchlist.map { it.imdbId })
        assertEquals(listOf("tt11280740"), restored.weeklyPlanItems.map { it.itemKey })
        assertEquals(listOf("m3u_fav_espn_hd", "m3u_fav_caracol_hd"), restored.favoriteStreamKeys)
    }

    @Test
    fun m3uTiviMateZappingAndConcurrentDeadChannelBatchCleaner_identifiesDeadStreamsWithoutBlocking() = runBlocking {
        val cleaner = com.zuekotv.app.util.M3uDeadChannelCleaner

        // 1. Circular TiviMate Up/Down Zapping index math
        assertEquals(4, cleaner.computeZappedIndex(currentIndex = 0, delta = -1, queueSize = 5))
        assertEquals(1, cleaner.computeZappedIndex(currentIndex = 0, delta = +1, queueSize = 5))
        assertEquals(0, cleaner.computeZappedIndex(currentIndex = 4, delta = +1, queueSize = 5))
        assertEquals(-1, cleaner.computeZappedIndex(currentIndex = 0, delta = +1, queueSize = 0))

        // 2. Concurrent Dead Channel Batch Cleaner (3s timeout, marks HTTP 404/503/unreachable as dead, keeps 200/206/403 alive)
        val mockIptvClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                val code = when {
                    url.contains("/alive_hls") -> 200
                    url.contains("/alive_partial") -> 206
                    url.contains("/head_blocked") -> if (req.method == "HEAD") 405 else 200
                    url.contains("/dead_404") -> 404
                    url.contains("/dead_502") -> 502
                    else -> throw java.net.SocketTimeoutException("Simulated 3s stream timeout")
                }
                okhttp3.Response.Builder()
                    .request(req)
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(code)
                    .message("Mock")
                    .body("#EXTM3U".toResponseBody("application/vnd.apple.mpegurl".toMediaType()))
                    .build()
            }
            .build()

        val testChannels = listOf(
            MediaItemEntity(streamKey = "ch_alive_1", sourceId = 1L, title = "ESPN", cleanTitle = "ESPN", mediaType = MediaType.LIVE, category = "Deportes", streamUrl = "http://iptv.test/alive_hls.m3u8"),
            MediaItemEntity(streamKey = "ch_alive_2", sourceId = 1L, title = "FOX", cleanTitle = "FOX", mediaType = MediaType.LIVE, category = "Cine", streamUrl = "http://iptv.test/alive_partial.ts"),
            MediaItemEntity(streamKey = "ch_alive_3", sourceId = 1L, title = "CNN", cleanTitle = "CNN", mediaType = MediaType.LIVE, category = "Noticias", streamUrl = "http://iptv.test/head_blocked.m3u8"),
            MediaItemEntity(streamKey = "ch_dead_1", sourceId = 1L, title = "Caído 404", cleanTitle = "Caído 404", mediaType = MediaType.LIVE, category = "Otros", streamUrl = "http://iptv.test/dead_404.m3u8"),
            MediaItemEntity(streamKey = "ch_dead_2", sourceId = 1L, title = "Caído 502", cleanTitle = "Caído 502", mediaType = MediaType.LIVE, category = "Otros", streamUrl = "http://iptv.test/dead_502.ts"),
            MediaItemEntity(streamKey = "ch_dead_timeout", sourceId = 1L, title = "Sin Respuesta", cleanTitle = "Sin Respuesta", mediaType = MediaType.LIVE, category = "Otros", streamUrl = "http://iptv.test/timeout.m3u8")
        )

        var lastProgressTotal = 0
        val summary = cleaner.scanDeadChannelsInBatches(
            client = mockIptvClient,
            channels = testChannels,
            maxConcurrency = 4,
            timeoutMs = 3_000L,
            onBatchProgress = { checked, total, _ ->
                if (checked == total) lastProgressTotal = total
            }
        )

        assertEquals(6, summary.totalChecked)
        assertEquals(6, lastProgressTotal)
        assertEquals(3, summary.aliveCount)
        assertEquals(setOf("ch_dead_1", "ch_dead_2", "ch_dead_timeout"), summary.deadStreamKeys.toSet())
    }

    // --- v1.2.4: ALL catalogs of ALL add-ons on Inicio + Stremio `skip` paginator + strict M3U separation ---

    private fun buildTestManifest(id: String, name: String, catalogsJson: List<String>): String = """
        {
          "id": "$id",
          "name": "$name",
          "resources": ["catalog", "meta", "stream"],
          "types": ["movie", "series"],
          "catalogs": [${catalogsJson.joinToString(",")}]
        }
    """.trimIndent()

    @Test
    fun homeCatalogSlots_mapAllNonSearchCatalogsOfAllAddons_withoutArtificialCap() {
        val engine = com.zuekotv.app.data.stremio.VodCatalogAddonEngine

        // Addon Latam: 2 browseable catalogs
        val latamCatalogs = listOf(
            """{ "type": "movie", "id": "latam_movies", "name": "Películas Latino" }""",
            """{ "type": "series", "id": "latam_series", "name": "Series Latino" }"""
        )
        // Streaming Catalogs: 18 browseable catalogs (9 services x movie/series, same names -> disambiguated)
        //                     + 1 catalog with mandatory search (must be skipped)
        val services = listOf("Netflix", "Disney+", "HBO Max", "Prime Video", "Apple TV+", "Paramount+", "Star+", "Crunchyroll", "Vix")
        val streamingCatalogs = services.flatMap { svc ->
            val sid = svc.lowercase().replace(Regex("[^a-z]"), "")
            listOf(
                """{ "type": "movie", "id": "${sid}_mov", "name": "$svc", "extra": [{ "name": "skip" }] }""",
                """{ "type": "series", "id": "${sid}_ser", "name": "$svc", "extra": [{ "name": "skip" }] }"""
            )
        } + """{ "type": "movie", "id": "stream_search", "name": "Buscar", "extra": [{ "name": "search", "isRequired": true }] }"""
        // NoTorrent: 7 browseable catalogs (one with optional search + one with required genre options) + search-only
        val noTorrentCatalogs = (1..5).map { n ->
            """{ "type": "movie", "id": "nt_movie_$n", "name": "NT Cine $n" }"""
        } + listOf(
            """{ "type": "series", "id": "nt_series_top", "name": "NT Series Top", "extra": [{ "name": "search", "isRequired": false }] }""",
            """{ "type": "movie", "id": "nt_genre", "name": "NT Géneros", "extra": [{ "name": "genre", "isRequired": true, "options": ["Acción", "Drama"] }] }""",
            """{ "type": "series", "id": "nt_search_only", "name": "NT Buscar", "extraRequired": ["search"], "extraSupported": ["search"] }"""
        )

        val latam = engine.parseManifestJsonToEntity(
            "https://latam.example.org/manifest.json",
            buildTestManifest("org.addon.latam", "Addon Latam", latamCatalogs)
        ).copy(id = 11L, sortOrder = 0, installedAt = 1L)
        val streaming = engine.parseManifestJsonToEntity(
            "https://streaming.example.org/cfg/manifest.json",
            buildTestManifest("org.streaming.catalogs", "Streaming Catalogs", streamingCatalogs)
        ).copy(id = 12L, sortOrder = 1, installedAt = 2L)
        val noTorrent = engine.parseManifestJsonToEntity(
            "https://notorrent.example.org/manifest.json",
            buildTestManifest("org.notorrent", "NoTorrent", noTorrentCatalogs)
        ).copy(id = 13L, sortOrder = 2, installedAt = 3L)
        val disabled = engine.parseManifestJsonToEntity(
            "https://disabled.example.org/manifest.json",
            buildTestManifest("org.disabled", "Disabled Addon", latamCatalogs)
        ).copy(id = 14L, sortOrder = 3, isEnabled = false)

        // Shuffled input order -> output must follow the user's add-on sortOrder
        val slots = engine.buildHomeCatalogSlots(listOf(noTorrent, disabled, streaming, latam))

        // 2 + 18 + 7 = 27 rows: 100% of the non-search catalogs, no .take(1) / .take(2) cap
        assertEquals(27, slots.size)
        assertEquals(2, slots.count { it.addonId == 11L })
        assertEquals(18, slots.count { it.addonId == 12L })
        assertEquals(7, slots.count { it.addonId == 13L })
        assertTrue(slots.none { it.addonId == 14L })

        // Mandatory-search catalogs are the ONLY ones omitted
        assertTrue(slots.none { it.spec.id == "stream_search" || it.spec.id == "nt_search_only" })
        assertTrue(slots.any { it.spec.id == "nt_series_top" }) // optional search is still a browseable row
        assertEquals("Acción", slots.first { it.spec.id == "nt_genre" }.spec.defaultExtraVal)

        // Order: Addon Latam -> Streaming Catalogs -> NoTorrent, manifest order preserved inside each add-on
        assertEquals(listOf("latam_movies", "latam_series"), slots.take(2).map { it.spec.id })
        assertEquals("netflix_mov", slots[2].spec.id)
        assertEquals("nt_movie_1", slots[20].spec.id)

        // Headers "[Add-on] · [Catálogo]" with type disambiguation for repeated catalog names
        assertEquals("Addon Latam · Películas Latino", slots[0].title)
        assertEquals("Streaming Catalogs · Netflix (Películas)", slots[2].title)
        assertEquals("Streaming Catalogs · Netflix (Series)", slots[3].title)
        assertEquals("NoTorrent · NT Cine 1", slots[20].title)

        // Stable, unique LazyColumn keys compatible with the legacy rowId scheme
        assertEquals(slots.size, slots.map { it.key }.toSet().size)
        assertEquals("addon_11_movie_latam_movies", slots[0].key)

        // A brand-new add-on added later appears automatically with ALL its catalogs
        val newAddon = engine.parseManifestJsonToEntity(
            "https://nuevo.example.org/manifest.json",
            buildTestManifest(
                "org.nuevo", "Addon Nuevo",
                (1..4).map { """{ "type": "movie", "id": "nuevo_$it", "name": "Nuevo $it" }""" }
            )
        ).copy(id = 15L, sortOrder = 4, installedAt = 4L)
        assertEquals(31, engine.buildHomeCatalogSlots(listOf(latam, streaming, noTorrent, newAddon)).size)

        // Lazy-load guard rails: semaphore of 3, 4s timeout, 20-min cache, bounded 1-row look-ahead
        assertEquals(3, engine.HOME_ROW_MAX_CONCURRENCY)
        assertEquals(4_000L, engine.HOME_ROW_TIMEOUT_MS)
        assertEquals(20L * 60_000L, engine.HOME_ROW_CACHE_TTL_MS)
        assertTrue(engine.HOME_ROW_PREFETCH_AHEAD in 1..2)
    }

    @Test
    fun stremioSkipPaginator_buildsStandardCatalogPageUrls() {
        val engine = com.zuekotv.app.data.stremio.VodCatalogAddonEngine
        val plainSpec = com.zuekotv.app.data.model.AddonCatalogSpec(rawType = "movie", id = "top", name = "Top")
        val base = "https://addon.example.org/cfg123/"

        // Page 0 -> no extra segment
        assertEquals(
            "https://addon.example.org/cfg123/catalog/movie/top.json",
            engine.buildAddonCatalogPageUrl(base, plainSpec, skip = 0)
        )
        // Standard Stremio pagination `/catalog/{type}/{id}/skip={N}.json`
        assertEquals(
            "https://addon.example.org/cfg123/catalog/movie/top/skip=20.json",
            engine.buildAddonCatalogPageUrl(base, plainSpec, skip = 20)
        )
        assertEquals(
            "https://addon.example.org/cfg123/catalog/movie/top/skip=100.json",
            engine.buildAddonCatalogPageUrl(base, plainSpec, skip = 100)
        )

        // Selected genre filter + skip (UTF-8, %20 for spaces, never +)
        val genreSpec = plainSpec.copy(id = "popular", filterExtraKey = "genre", filterOptions = listOf("Acción", "Ciencia Ficción"))
        assertEquals("genre=Acci%C3%B3n&skip=40", engine.buildPagedCatalogExtraSegment(genreSpec, "Acción", 40))
        assertEquals(
            "https://addon.example.org/cfg123/catalog/movie/popular/genre=Ciencia%20Ficci%C3%B3n&skip=60.json",
            engine.buildAddonCatalogPageUrl(base, genreSpec, "Ciencia Ficción", 60)
        )

        // Required extra default (e.g. MCU phase) is always sent, then skip
        val requiredSpec = com.zuekotv.app.data.model.AddonCatalogSpec(
            rawType = "Marvel", id = "mcu_release", name = "MCU",
            defaultExtraKey = "genre", defaultExtraVal = "Phase 1"
        )
        assertEquals(
            "https://addon.example.org/cfg123/catalog/Marvel/mcu_release/genre=Phase%201&skip=20.json",
            engine.buildAddonCatalogPageUrl(base, requiredSpec, skip = 20)
        )

        // Paging continues while the add-on returns NEW items; stops on empty or fully duplicated pages
        assertTrue(engine.shouldContinueStremioPaging(rawPageSize = 20, newUniqueItems = 20))
        assertTrue(engine.shouldContinueStremioPaging(rawPageSize = 7, newUniqueItems = 3))
        assertFalse(engine.shouldContinueStremioPaging(rawPageSize = 0, newUniqueItems = 0))
        assertFalse(engine.shouldContinueStremioPaging(rawPageSize = 20, newUniqueItems = 0))
    }

    @Test
    fun homeCatalogEngine_keepsStrictM3uVsStremioSeparation() {
        val engine = com.zuekotv.app.data.stremio.VodCatalogAddonEngine
        val guard = com.zuekotv.app.util.StremioM3uSeparationGuard

        // Only Stremio add-ons (VodAddonEntity with catalogs) can ever produce Inicio catalog rows
        val stremioAddon = engine.parseManifestJsonToEntity(
            "https://latam.example.org/manifest.json",
            buildTestManifest(
                "org.addon.latam", "Addon Latam",
                listOf("""{ "type": "movie", "id": "latam_movies", "name": "Películas Latino" }""")
            )
        ).copy(id = 21L)
        val streamOnlyAddon = stremioAddon.copy(id = 22L, name = "Solo Streams", supportsCatalog = false)
        val slots = engine.buildHomeCatalogSlots(listOf(stremioAddon, streamOnlyAddon))
        assertEquals(1, slots.size)
        assertTrue(slots.all { it.key.startsWith("addon_") && it.addonId == 21L })

        // A misbehaving add-on page leaking M3U / live IPTV items is purified before reaching Inicio
        val page = engine.parseStremioMetasJson(
            raw = """
                {
                  "metas": [
                    { "id": "tt15239678", "type": "movie", "name": "Dune: Parte Dos", "poster": "https://img.example.org/d.jpg" },
                    { "id": "m3u_stream_7", "type": "movie", "name": "Película M3U Filtrada", "poster": "https://iptv.example.org/p.jpg" },
                    { "id": "kitsu:43806", "type": "series", "name": "Solo Leveling", "poster": "https://img.example.org/s.jpg" },
                    { "id": "canal_1", "type": "iptv", "name": "Canal IPTV", "poster": "https://iptv.example.org/c.jpg" }
                  ]
                }
            """.trimIndent(),
            defaultMediaType = MediaType.MOVIE,
            rawCatalogType = "movie",
            sourceAddonId = 21L,
            sourceAddonName = "Addon Latam"
        )
        val pureItems = guard.enforcePureStremioCards(page)
        assertEquals(listOf("tt15239678", "kitsu:43806"), pureItems.map { it.id })

        val homeRows = guard.enforcePureStremioRows(
            listOf(
                com.zuekotv.app.data.model.VodCatalogRow(
                    rowId = slots.first().key,
                    title = slots.first().title,
                    items = page,
                    isAddonRow = true,
                    addonId = 21L,
                    addonName = "Addon Latam"
                )
            )
        )
        assertEquals(1, homeRows.size)
        assertTrue(homeRows.first().items.none { guard.isM3uContaminatedCard(it) })
        assertTrue(homeRows.first().items.none { it.mediaType == MediaType.LIVE })
    }

    // --- v1.3.0: TV Colombia (multi-signal + silent failover), M3U isolation, playback memory, kids mode ---

    private fun readBundledColombiaPlaylist(): String {
        val f = listOf("../playlists/colombia-default.m3u", "playlists/colombia-default.m3u")
            .map { java.io.File(it) }
            .first { it.exists() }
        return f.readText(Charsets.UTF_8)
    }

    @Test
    fun colombiaTv_groupsMultiSignalAndFailsOverSilently() {
        val engine = com.zuekotv.app.data.live.ColombiaTvEngine
        val bundledTag = com.zuekotv.app.data.live.ColombiaSourceTag.BUNDLED

        // 1) Bundled editable template (also the GitHub raw override) -> clean grouped cards
        val bundled = engine.groupChannels(listOf(engine.parseM3u(readBundledColombiaPlaylist(), bundledTag)))
        assertEquals(17, bundled.size)
        val radionica = bundled.first { it.key == "co_tv_radionica" }
        assertEquals(ColombiaFolder.MUSICA, radionica.folder)
        assertEquals(2, radionica.signals.size)
        assertEquals("FHD", radionica.signals.first().qualityLabel)
        val redMas = bundled.first { it.key == "co_tv_red_mas" }
        assertEquals(ColombiaFolder.NACIONALES, redMas.folder)
        assertTrue(redMas.signals.first().userAgent.contains("Mozilla"))
        assertEquals(ColombiaFolder.NOTICIAS, bundled.first { it.name.startsWith("Blu Radio") }.folder)
        val counts = engine.folderCounts(bundled)
        assertEquals(3, counts[ColombiaFolder.NACIONALES])
        assertEquals(4, counts[ColombiaFolder.NOTICIAS])
        assertEquals(5, counts[ColombiaFolder.REGIONALES])
        assertEquals(4, counts[ColombiaFolder.MUSICA])
        assertEquals(1, counts[ColombiaFolder.OTROS])
        assertEquals(null, counts[ColombiaFolder.DEPORTES])

        // 2) Same channel repeated across iptv-org + m3u.cl -> ONE card with Señal 1/2/3
        val iptvOrg = """
            #EXTM3U
            #EXTINF:-1 tvg-id="CaracolTV.co" tvg-logo="https://logo.example/caracol.png" group-title="General",Caracol TV (720p)
            https://a.example/caracol720.m3u8
            #EXTINF:-1 tvg-id="CaracolTV.co" group-title="General",Caracol Televisión (1080p) [Geo-blocked]
            https://a.example/caracol1080.m3u8
        """.trimIndent()
        val m3uCl = """
            #EXTM3U
            #EXTINF:-1 group-title="Colombia",Caracol | CO
            #EXTVLCOPT:http-referrer=https://ref.example/
            https://b.example/caracol.m3u8
            #EXTINF:-1 group-title="Chile",Canal 13 | CL
            https://b.example/canal13.m3u8
        """.trimIndent()
        val sources = listOf(
            engine.parseM3u(iptvOrg, com.zuekotv.app.data.live.ColombiaSourceTag.IPTV_ORG),
            engine.parseM3u(m3uCl, com.zuekotv.app.data.live.ColombiaSourceTag.M3U_CL)
        )
        assertTrue("Non-CO entries of m3u.cl must be dropped", sources[1].none { it.url.contains("canal13") })
        val grouped = engine.groupChannels(sources)
        assertEquals(1, grouped.size)
        val caracol = grouped.single()
        assertEquals("co_tv_caracol_tv", caracol.key)
        assertEquals(3, caracol.signals.size)
        assertEquals("https://a.example/caracol1080.m3u8", caracol.signals.first().url)

        // Dead signal (silent health filter) moves to the end and is flagged
        val deadKey = engine.signalUrlKey(caracol.signals.first())
        val withDead = engine.groupChannels(sources, setOf(deadKey)).single()
        assertEquals("https://a.example/caracol1080.m3u8", withDead.signals.last().url)
        assertTrue(withDead.signals.last().isDead)
        assertTrue(withDead.isAlive)

        // 3) Multi-signal playback request with browser UA + Referer per signal
        val req = engine.toPlaybackRequest(withDead, channelNumber = 1)!!
        assertEquals(3, req.streamQueue.size)
        assertTrue(req.isMultiSignalLive)
        assertEquals(5_000L, req.silentFailoverMs)
        assertTrue(req.streamQueue.all { it.requestHeaders["User-Agent"].orEmpty().contains("Mozilla") })
        assertEquals("https://ref.example/", req.streamQueue.first { it.directUrl.contains("b.example") }.requestHeaders["Referer"])

        // 4) Silent failover after 5 s without a first frame, until every signal is exhausted
        assertTrue(engine.shouldSilentlyFailover(req, 5_000L, hasRenderedFirstFrame = false))
        assertFalse(engine.shouldSilentlyFailover(req, 4_999L, hasRenderedFirstFrame = false))
        assertFalse(engine.shouldSilentlyFailover(req, 9_000L, hasRenderedFirstFrame = true))
        val second = engine.switchToNextSignal(req)!!
        assertEquals(1, second.activeStreamIndex)
        assertEquals(req.streamQueue[1].directUrl, second.streamUrl)
        assertTrue(second.subtitle.contains("Señal 2 de 3"))
        val third = engine.switchToNextSignal(second)!!
        assertEquals(2, third.activeStreamIndex)
        assertEquals(null, engine.switchToNextSignal(third))
        assertFalse(engine.shouldSilentlyFailover(third, 60_000L, hasRenderedFirstFrame = false))

        // 5) Parsed disk cache round-trip (instant open) + "Solo señales activas"
        val snapshot = com.zuekotv.app.data.live.ColombiaSnapshot(
            channels = bundled + withDead,
            savedAtMs = 1_700_000_000_000L,
            sourceCounts = mapOf("iptv-org" to 2, "m3u.cl" to 1),
            healthCheckedAtMs = 1_700_000_100_000L
        )
        assertEquals(snapshot, engine.decodeSnapshot(engine.encodeSnapshot(snapshot)))
        val allDead = engine.applyHealth(listOf(caracol), caracol.signals.map { engine.signalUrlKey(it) }.toSet())
        assertFalse(allDead.single().isAlive)
        assertTrue(engine.filterChannels(allDead + bundled, folder = null, onlyActive = true).none { it.key == caracol.key })
        assertEquals(caracol.key, engine.filterChannels(allDead + bundled, folder = null, onlyActive = false).last().key)
        assertEquals(4, engine.filterChannels(bundled, ColombiaFolder.MUSICA, onlyActive = false).size)
    }

    @Test
    fun colombiaTv_staysIsolatedInsideM3uLists_neverInStremio() {
        val engine = com.zuekotv.app.data.live.ColombiaTvEngine
        val addonEngine = com.zuekotv.app.data.stremio.VodCatalogAddonEngine

        assertEquals(
            com.zuekotv.app.data.model.M3uExclusiveSubFilter.TV_COLOMBIA,
            com.zuekotv.app.data.model.M3uExclusiveSubFilter.entries.first()
        )

        val channels = engine.groupChannels(
            listOf(engine.parseM3u(readBundledColombiaPlaylist(), com.zuekotv.app.data.live.ColombiaSourceTag.BUNDLED))
        )
        val queue = engine.buildLiveQueue(channels)
        assertEquals(channels.size, queue.size)
        queue.forEachIndexed { idx, r ->
            assertTrue(r.streamKey.startsWith(engine.STREAM_KEY_PREFIX))
            assertTrue(engine.isColombiaStreamKey(r.streamKey))
            assertEquals(MediaType.LIVE, r.mediaType)
            assertEquals("", r.imdbId)
            assertEquals(0L, r.sourceAddonId)
            assertEquals(engine.PLAYBACK_CATALOG_TYPE, r.rawCatalogType)
            assertEquals(idx + 1, r.channelNumber)
        }

        // Stremio Inicio rows never contain TV Colombia keys
        val addon = addonEngine.parseManifestJsonToEntity(
            "https://latam.example.org/manifest.json",
            buildTestManifest(
                "org.addon.latam", "Addon Latam",
                listOf("""{ "type": "movie", "id": "latam_movies", "name": "Películas Latino" }""")
            )
        ).copy(id = 31L)
        val slots = addonEngine.buildHomeCatalogSlots(listOf(addon))
        assertTrue(slots.none { it.key.startsWith(engine.STREAM_KEY_PREFIX) })
        assertTrue(slots.none { engine.isColombiaStreamKey(it.key) })
        assertFalse(engine.isColombiaStreamKey("addon_31_movie_latam_movies"))
    }

    @Test
    fun playbackMemory_resumesTracksAndPrefetchesNextEpisode() {
        val policy = com.zuekotv.app.util.PlaybackMemoryPolicy
        val entity = com.zuekotv.app.data.local.PlaybackMemoryEntity::class

        val seriesRecord = com.zuekotv.app.data.local.PlaybackMemoryEntity(
            contentKey = "ep_1", seriesKey = "vod:tt0903747",
            positionMs = 3_000_000L, durationMs = 3_100_000L,
            audioTrackLabel = "Español Latino", audioLang = "es",
            subtitleLabel = "Inglés", subtitleLang = "en", subtitleOffsetMs = -250L
        )
        // New episode without its own record -> tracks + offset carried over from the series, start at 0
        val fresh = policy.resolve(null, seriesRecord)!!
        assertEquals(0L, fresh.resumePositionMs)
        assertEquals("Español Latino", fresh.audioTrackLabel)
        assertEquals("en", fresh.subtitleLang)
        assertEquals(-250L, fresh.subtitleOffsetMs)
        assertTrue(fresh.hasTrackPreferences)

        // Resume guard: <10 s -> 0, near end -> 0, mid-content -> exact minute kept
        val early = com.zuekotv.app.data.local.PlaybackMemoryEntity(contentKey = "m", positionMs = 5_000L, durationMs = 3_600_000L)
        assertEquals(0L, policy.resolve(early, null)!!.resumePositionMs)
        val nearEnd = early.copy(positionMs = 3_570_000L)
        assertEquals(0L, policy.resolve(nearEnd, null)!!.resumePositionMs)
        val mid = early.copy(positionMs = 600_000L, audioTrackLabel = "Castellano")
        val resolvedMid = policy.resolve(mid, seriesRecord)!!
        assertEquals(600_000L, resolvedMid.resumePositionMs)
        assertEquals("Castellano", resolvedMid.audioTrackLabel)
        assertEquals(null, policy.resolve(null, null))

        // Smart pre-search at 2 min remaining; instant "Siguiente Episodio" window in the last 30 s
        assertTrue(policy.shouldPrefetchNext(2_400_000L, 2_500_000L))
        assertFalse(policy.shouldPrefetchNext(1_000_000L, 2_500_000L))
        assertFalse(policy.shouldPrefetchNext(150_000L, 200_000L))
        assertTrue(policy.isInstantNextWindow(2_475_000L, 2_500_000L))
        assertFalse(policy.isInstantNextWindow(2_460_000L, 2_500_000L))

        // Series key groups episodes; movies/live don't share track memory
        val episode = com.zuekotv.app.data.model.PlaybackRequest(
            streamKey = "vod_tt0903747:1:2", imdbId = "tt0903747:1:2",
            title = "Breaking Bad", streamUrl = "https://x.example/e.mkv", mediaType = MediaType.SERIES
        )
        assertEquals("vod:tt0903747", policy.seriesKeyOf(episode))
        assertEquals("", policy.seriesKeyOf(episode.copy(mediaType = MediaType.MOVIE)))
        val record = policy.buildRecord(episode, 1_234L, 2_500_000L, "Español", "es", "", "", 0L, nowMs = 42L)
        assertEquals("vod_tt0903747:1:2", record.contentKey)
        assertEquals("vod:tt0903747", record.seriesKey)
        assertEquals(42L, record.updatedAt)
        assertTrue(entity.simpleName == "PlaybackMemoryEntity")
    }

    @Test
    fun kidsProfile_filtersContentAndProtectsExitWithPin() {
        val kids = com.zuekotv.app.util.KidsModeFilter
        fun card(title: String, genre: String) = com.zuekotv.app.data.model.VodCatalogCardItem(
            id = title, mediaType = MediaType.MOVIE, title = title, posterUrl = "", genre = genre
        )
        assertFalse(kids.isVodAllowed(card("El Conjuro", "Horror")))
        assertFalse(kids.isVodAllowed(card("Viernes 13", "Terror, Suspenso")))
        assertTrue(kids.isVodAllowed(card("Coco", "Animación, Familia")))
        assertEquals(1, kids.filterVod(listOf(card("Coco", "Animación"), card("It", "Terror")), kids = true).size)
        assertEquals(2, kids.filterVod(listOf(card("Coco", "Animación"), card("It", "Terror")), kids = false).size)

        assertFalse(kids.isChannelAllowed("Venus Adult", "Otros"))
        assertTrue(kids.isChannelAllowed("Señal Colombia", "Nacionales"))

        val engine = com.zuekotv.app.data.live.ColombiaTvEngine
        val channels = engine.groupChannels(
            listOf(
                engine.parseM3u(readBundledColombiaPlaylist(), com.zuekotv.app.data.live.ColombiaSourceTag.BUNDLED),
                engine.parseM3u(
                    "#EXTM3U\n#EXTINF:-1 group-title=\"Otros\",Venus XXX\nhttps://c.example/venus.m3u8\n",
                    com.zuekotv.app.data.live.ColombiaSourceTag.IPTV_ORG
                )
            )
        )
        assertTrue(channels.any { it.name.startsWith("Venus") })
        assertTrue(kids.filterColombia(channels, kids = true).none { it.name.startsWith("Venus") })
        assertEquals(channels.size, kids.filterColombia(channels, kids = false).size)

        assertTrue(kids.isKids(kids.PROFILE_KIDS))
        assertFalse(kids.isKids(kids.PROFILE_MAIN))
        assertFalse(kids.isValidPin("123"))
        assertFalse(kids.isValidPin("12a4"))
        assertTrue(kids.isValidPin("1234"))
        assertTrue(kids.isValidPin("123456"))
        val stored = kids.hashPin("2580")
        assertTrue(kids.verifyPin("2580", stored))
        assertFalse(kids.verifyPin("0000", stored))
        assertTrue("No PIN configured -> free exit", kids.verifyPin("anything", ""))
    }

    @Test
    fun m3uParser_appliesExtVlcOptReferrerAsPipeHeader() = runBlocking {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="x" group-title="Noticias",Canal Con Referer
            #EXTVLCOPT:http-referrer=https://ref.example/
            https://live.example/stream.m3u8
        """.trimIndent()
        val collected = mutableListOf<MediaItemEntity>()
        M3uStreamingParser.parseStreamInBatches(
            inputStream = ByteArrayInputStream(m3u.toByteArray(Charsets.UTF_8)),
            sourceId = 9L,
            defaultUserAgent = "DefaultUA",
            existingFavorites = emptySet(),
            existingDeadKeys = emptySet(),
            batchSize = 10
        ) { batch -> collected.addAll(batch) }
        assertEquals(1, collected.size)
        assertTrue(collected.first().streamUrl.endsWith("|Referer=https://ref.example/"))
    }

    // --- v1.3.1 Critical Hotfix: HTTP header hardening, CrashDiagnosticsLogger & R8 shields ---

    @Test
    fun v131_streamPlayerHttp_sanitizesNullBlankAndNonAsciiHeadersForOkHttp() {
        val http = com.zuekotv.app.util.StreamPlayerHttp

        // Null / blank userAgent & referer never throw NPE or produce blank User-Agent / empty Referer
        val nullSpec = http.parseStreamSpec(
            rawUrl = null,
            configuredUserAgent = null,
            extraHeaders = mapOf("" to "ignored", "Referer" to "   ", "User-Agent" to "\r\n")
        )
        assertEquals(http.DEFAULT_IPTV_USER_AGENT, nullSpec.userAgent)
        assertFalse(nullSpec.headers.containsKey("Referer"))

        // Accented Spanish characters, spaces & CRLF in Referer / User-Agent are sanitized so OkHttp Headers.Builder never throws
        val wildSpec = http.parseStreamSpec(
            rawUrl = "https://stream.example.co/live/canal.m3u8\r\n|http-referrer=https://tv.example.co/señal en vivo&http-user-agent=Zueko Televisión/1.0\r\n",
            configuredUserAgent = "",
            extraHeaders = mapOf(" bad key : " to "val\u0000ue", "Origin" to "https://canal.co/Bogotá")
        )
        assertEquals("https://stream.example.co/live/canal.m3u8", wildSpec.cleanUrl)
        assertTrue(wildSpec.userAgent.isNotBlank())
        assertTrue(wildSpec.headers["Referer"].orEmpty().contains("%C3%B1"))
        assertFalse(wildSpec.headers["Referer"].orEmpty().contains(" "))

        // Prove every header passes OkHttp's strict RFC 7230 Headers.Builder checkName/checkValue without IllegalArgumentException
        val okHeadersBuilder = okhttp3.Headers.Builder()
        wildSpec.headers.forEach { (k, v) -> okHeadersBuilder.add(k, v) }
        val built = okHeadersBuilder.build()
        assertTrue(built.size >= 2)
    }

    @Test
    fun v131_crashDiagnosticsLogger_persistsReadsAndClearsLastCrashTxt_andProguardShieldsPresent() {
        val logger = com.zuekotv.app.util.CrashDiagnosticsLogger
        val tempDir = java.nio.file.Files.createTempDirectory("zueko_crash_test").toFile()
        try {
            assertEquals("", logger.readLastCrash(tempDir))

            val boom = IllegalStateException("Simulated PlayerView surface test error")
            val formatted = logger.formatCrashReport(
                threadName = "main",
                throwable = boom,
                versionName = "1.3.1",
                versionCode = 18,
                deviceSummary = "Android TV Test",
                timestampMs = 1_735_000_000_000L
            )
            assertTrue(formatted.contains("v1.3.1 (code 18)"))
            assertTrue(formatted.contains("IllegalStateException: Simulated PlayerView surface test error"))

            logger.writeLastCrash(tempDir, formatted)
            val crashFile = java.io.File(tempDir, logger.CRASH_FILE_NAME)
            assertTrue(crashFile.exists())
            assertTrue(logger.readLastCrash(tempDir).contains("Simulated PlayerView surface test error"))

            logger.clearLastCrash(tempDir)
            assertEquals("", logger.readLastCrash(tempDir))
        } finally {
            tempDir.listFiles()?.forEach { it.delete() }
            tempDir.delete()
        }

        val proguardFile = listOf("proguard-rules.pro", "app/proguard-rules.pro")
            .map { java.io.File(it) }
            .first { it.exists() }
        val rules = proguardFile.readText(Charsets.UTF_8)
        assertTrue(rules.contains("-keep class androidx.media3.** { *; }"))
        assertTrue(rules.contains("-dontwarn androidx.media3.**"))
        assertTrue(rules.contains("-keep class * extends androidx.room.RoomDatabase"))
        assertTrue(rules.contains("-keep @androidx.room.Entity class * { *; }"))
        assertTrue(rules.contains("-keep @androidx.room.Dao class * { *; }"))
        assertTrue(rules.contains("-keep interface kotlin.jvm.internal.FunctionBase { *; }"))
        assertTrue(rules.contains("-keep class com.frostwire.** { *; }"))
        assertTrue(rules.contains("-keep class org.libtorrent4j.** { *; }"))
        assertTrue(rules.contains("-keep class com.zuekotv.app.data.model.WallpaperTransformConfig { *; }"))
        assertTrue(rules.contains("-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations"))
    }

    // --- v1.4.0 PRO: Multi-Block IPTV, Strict Isolation, Player Handoff, Orbital Spin, Contextual Roulette & GPU Wallpaper Studio ---

    private fun readRepoPlaylist(fileName: String): String {
        val f = listOf("../playlists/$fileName", "playlists/$fileName")
            .map { java.io.File(it) }
            .first { it.exists() }
        return f.readText(Charsets.UTF_8)
    }

    @Test
    fun v140_multiBlockIptv_parsesRepoPlaylists_groupsSignals_filtersByCountryAndGenre_andExpiresDeadUrlCacheAt6h() {
        val engine = com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine
        val blockCo = com.zuekotv.app.data.live.IptvLiveBlock.COLOMBIA
        val blockLatam = com.zuekotv.app.data.live.IptvLiveBlock.LATAM
        val blockPrem = com.zuekotv.app.data.live.IptvLiveBlock.PREMIUM_CUSTOM

        // 1) Parse all 3 repository M3U playlists
        val coGrouped = engine.groupBlockChannels(
            blockCo,
            listOf(engine.parseM3uForBlock(readRepoPlaylist("colombia-default.m3u"), blockCo, "repo-co", 0))
        )
        val latamGrouped = engine.groupBlockChannels(
            blockLatam,
            listOf(engine.parseM3uForBlock(readRepoPlaylist("latam-default.m3u"), blockLatam, "repo-latam", 0))
        )
        val premRawText = readRepoPlaylist("premium-custom.m3u")
        val premGrouped = engine.groupBlockChannels(
            blockPrem,
            listOf(engine.parseM3uForBlock(premRawText, blockPrem, "repo-prem", 0))
        )

        assertTrue("TV Colombia repo playlist must parse clean channels", coGrouped.size >= 15)
        assertTrue("TV Latina repo playlist must parse multi-country channels", latamGrouped.size >= 8)
        assertTrue("TV Premium repo playlist must parse curated channels", premGrouped.size >= 4)
        assertTrue(premRawText.contains("Cine y Series"))
        assertTrue(premRawText.contains("Deportes"))
        assertTrue(premRawText.contains("Documentales / Ciencia"))
        assertTrue(premRawText.contains("Infantil"))

        // 2) Multi-signal grouping (Señal 1 / 2 / 3) + #EXTVLCOPT null-safe parsing + >5s failover PlaybackRequest
        val multiSrcA = """
            #EXTM3U
            #EXTINF:-1 tvg-id="Telefe.ar" group-title="Noticias",Telefe Noticias (1080p)
            #EXTVLCOPT:http-referrer=https://telefe.example.ar/
            #EXTVLCOPT:http-user-agent=
            https://cdn1.example.ar/telefe1080.m3u8
        """.trimIndent()
        val multiSrcB = """
            #EXTM3U
            #EXTINF:-1 tvg-id="Telefe.ar" group-title="Noticias",Telefe Noticias (720p)
            https://cdn2.example.ar/telefe720.m3u8
            #EXTINF:-1 tvg-id="Telefe.ar" group-title="Noticias",Telefe Noticias SD
            https://cdn3.example.ar/telefe480.m3u8
        """.trimIndent()
        val groupedMulti = engine.groupBlockChannels(
            blockLatam,
            listOf(
                engine.parseM3uForBlock(multiSrcA, blockLatam, "iptv-org", 1),
                engine.parseM3uForBlock(multiSrcB, blockLatam, "m3u.cl", 2)
            )
        )
        assertEquals(1, groupedMulti.size)
        val telefe = groupedMulti.single()
        assertEquals(3, telefe.signals.size)
        assertEquals("AR", telefe.countryCode)
        assertEquals(com.zuekotv.app.data.live.IptvGenreFilter.NOTICIAS, telefe.genre)
        assertEquals("https://telefe.example.ar/", telefe.signals.first().referrer)

        val playReq = engine.toPlaybackRequest(telefe, preferredSignalIndex = 0, channelNumber = 1)!!
        assertEquals(3, playReq.streamQueue.size)
        assertEquals(5_000L, playReq.silentFailoverMs)
        assertTrue(playReq.isMultiSignalLive)

        // 3) 1-Tap combinable Country + Genre filtering
        val mxNews = engine.filterChannels(
            channels = latamGrouped + telefe,
            country = com.zuekotv.app.data.live.IptvCountryFilter.AR,
            genre = com.zuekotv.app.data.live.IptvGenreFilter.NOTICIAS,
            onlyActive = true
        )
        assertTrue(mxNews.any { it.key == telefe.key })
        assertTrue(mxNews.all { it.countryCode == "AR" && it.genre == com.zuekotv.app.data.live.IptvGenreFilter.NOTICIAS })

        // 4) 6-Hour Dead-URL Cache TTL + Snapshot JSON persistence
        val t0 = 1_750_000_000_000L
        val deadUrl = "https://cdn1.example.ar/telefe1080.m3u8"
        val recorded = engine.recordDeadUrl(emptyMap(), deadUrl, nowMs = t0)
        assertEquals(1, engine.pruneExpiredDeadUrls(recorded, nowMs = t0 + 3L * 3600_000L).size)
        assertEquals(0, engine.pruneExpiredDeadUrls(recorded, nowMs = t0 + engine.DEAD_URL_CACHE_TTL_MS + 1_000L).size)

        val snap = com.zuekotv.app.data.live.MultiBlockIptvSnapshot(
            colombiaChannels = coGrouped.take(3),
            latamChannels = listOf(telefe),
            premiumChannels = premGrouped.take(2),
            deadUrlTimestamps = recorded,
            favoriteKeys = setOf(telefe.key),
            savedAtMs = t0
        )
        val restored = engine.decodeSnapshot(engine.encodeSnapshot(snap), nowMs = t0 + 60_000L)!!
        assertEquals(3, restored.colombiaChannels.size)
        assertEquals(1, restored.latamChannels.size)
        assertEquals(2, restored.premiumChannels.size)
        assertTrue(telefe.key in restored.favoriteKeys)
        assertEquals(1, restored.deadUrlTimestamps.size)
    }

    @Test
    fun v140_strictM3uVsStremioIsolation_blocksAllTripleIptvBlocksFromStremioRowsHeroAndTodayPicks() {
        val guard = com.zuekotv.app.util.StremioM3uSeparationGuard
        val pureMovie = com.zuekotv.app.data.model.VodCatalogCardItem(
            id = "tt15239678",
            imdbId = "tt15239678",
            rawCatalogType = "movie",
            mediaType = MediaType.MOVIE,
            title = "Dune: Parte Dos",
            posterUrl = "https://img/dune2.jpg"
        )
        val leakedCo = pureMovie.copy(id = "co_tv_caracol", imdbId = "", rawCatalogType = "colombia_live")
        val leakedLatam = pureMovie.copy(id = "latam_tv_telefe", imdbId = "", rawCatalogType = "iptv_latam")
        val leakedPrem = pureMovie.copy(id = "prem_tv_cine", imdbId = "", rawCatalogType = "iptv_premium")
        val leakedLive = pureMovie.copy(id = "live_m3u_1", imdbId = "", mediaType = MediaType.LIVE)

        val cleaned = guard.enforcePureStremioCards(listOf(pureMovie, leakedCo, leakedLatam, leakedPrem, leakedLive))
        assertEquals(listOf(pureMovie), cleaned)
    }

    @Test
    fun v140_playerViewHandoffCoordinator_guaranteesSingleSurfaceAttachment_andDetachesBeforeRelease() {
        val events = mutableListOf<String>()
        val coordinator = com.zuekotv.app.ui.player.PlayerViewHandoffCoordinator<String>(
            onDetach = { view -> events.add("detach:$view") }
        )

        val surfaceFullscreen = "PlayerView_Fullscreen"
        val surfaceMini = "PlayerView_Mini"

        // Attach fullscreen surface
        coordinator.bind(surfaceFullscreen) { view -> events.add("attach:$view") }
        assertEquals(1, coordinator.activeAttachmentCount)
        assertEquals(surfaceFullscreen, coordinator.currentView())

        // Handoff to Mini surface MUST detach Fullscreen BEFORE attaching Mini (never 2 surfaces attached!)
        coordinator.bind(surfaceMini) { view ->
            assertEquals("Old surface must be detached before new surface attaches", 0, coordinator.activeAttachmentCount)
            events.add("attach:$view")
        }
        assertEquals(1, coordinator.activeAttachmentCount)
        assertEquals(1, coordinator.handoffOperations)
        assertEquals(
            listOf("attach:PlayerView_Fullscreen", "detach:PlayerView_Fullscreen", "attach:PlayerView_Mini"),
            events
        )

        // Detach all before ExoPlayer.release()
        coordinator.detachAll()
        assertEquals(0, coordinator.activeAttachmentCount)
        assertEquals(null, coordinator.currentView())
        assertEquals("detach:PlayerView_Mini", events.last())
    }

    @Test
    fun v140_infiniteOrbitalCarouselMath_wrapsPositiveAndNegativeSteps_andProjectsFrontDepth() {
        val math = com.zuekotv.app.ui.components.OrbitalCarouselMath
        assertEquals(0, math.wrapIndex(0, 7))
        assertEquals(6, math.wrapIndex(-1, 7))
        assertEquals(6, math.wrapIndex(-8, 7))
        assertEquals(3, math.wrapIndex(17, 7))

        val front = math.computePlanetDepth(0f, visibleRingSlots = 7)
        val side = math.computePlanetDepth(1.5f, visibleRingSlots = 7)
        val back = math.computePlanetDepth(3.5f, visibleRingSlots = 7)

        assertTrue(front.isFront)
        assertFalse(side.isFront)
        assertTrue(front.scale > side.scale && side.scale > back.scale)
        assertTrue(front.alpha > side.alpha && side.alpha >= back.alpha)
        assertTrue(front.zIndex > side.zIndex && side.zIndex > back.zIndex)
    }

    @Test
    fun v140_contextualRouletteEngine_strictlyAdaptsPoolToHomeMoviesSeriesAndLiveM3uZapping() {
        val roulette = com.zuekotv.app.ui.components.ContextualRouletteEngine
        val ctxEnum = com.zuekotv.app.ui.components.RouletteScreenContext::class

        assertEquals(
            com.zuekotv.app.ui.components.RouletteScreenContext.HOME,
            roulette.resolveContextForDestination(com.zuekotv.app.ui.viewmodel.AppDestination.HOME)
        )
        assertEquals(
            com.zuekotv.app.ui.components.RouletteScreenContext.MOVIES,
            roulette.resolveContextForDestination(com.zuekotv.app.ui.viewmodel.AppDestination.MOVIES)
        )
        assertEquals(
            com.zuekotv.app.ui.components.RouletteScreenContext.SERIES,
            roulette.resolveContextForDestination(com.zuekotv.app.ui.viewmodel.AppDestination.SERIES)
        )
        assertEquals(
            com.zuekotv.app.ui.components.RouletteScreenContext.LIVE_M3U,
            roulette.resolveContextForDestination(com.zuekotv.app.ui.viewmodel.AppDestination.LIVE_TV)
        )

        val movie = com.zuekotv.app.data.model.VodCatalogCardItem(
            id = "tt0816692", imdbId = "tt0816692", rawCatalogType = "movie",
            mediaType = MediaType.MOVIE, title = "Interstellar", posterUrl = ""
        )
        val series = com.zuekotv.app.data.model.VodCatalogCardItem(
            id = "tt0903747", imdbId = "tt0903747", rawCatalogType = "series",
            mediaType = MediaType.SERIES, title = "Breaking Bad", posterUrl = ""
        )
        val activeChannel = com.zuekotv.app.data.live.MultiBlockChannel(
            key = "co_tv_caracol",
            block = com.zuekotv.app.data.live.IptvLiveBlock.COLOMBIA,
            name = "Caracol TV",
            logoUrl = "",
            groupTitle = "General",
            countryCode = "CO",
            genre = com.zuekotv.app.data.live.IptvGenreFilter.ENTRETENIMIENTO,
            signals = listOf(
                com.zuekotv.app.data.live.MultiBlockSignal(
                    url = "https://live.example.co/caracol.m3u8",
                    userAgent = "Mozilla/5.0",
                    referrer = "",
                    sourceLabel = "iptv-org",
                    sourcePriority = 1,
                    qualityRank = 1080,
                    qualityLabel = "FHD",
                    isDead = false
                )
            )
        )
        val deadChannel = activeChannel.copy(
            key = "co_tv_dead",
            name = "Canal Caído",
            signals = listOf(activeChannel.signals.first().copy(isDead = true))
        )

        val poolStremio = listOf(movie, series)
        val poolLive = listOf(activeChannel, deadChannel)

        val homeCands = roulette.buildContextualCandidates(com.zuekotv.app.ui.components.RouletteScreenContext.HOME, poolStremio, poolLive)
        assertEquals(2, homeCands.size)
        assertTrue(homeCands.none { it.isLiveChannel })

        val movieCands = roulette.buildContextualCandidates(com.zuekotv.app.ui.components.RouletteScreenContext.MOVIES, poolStremio, poolLive)
        assertEquals(1, movieCands.size)
        assertEquals("Interstellar", movieCands.single().title)

        val seriesCands = roulette.buildContextualCandidates(com.zuekotv.app.ui.components.RouletteScreenContext.SERIES, poolStremio, poolLive)
        assertEquals(1, seriesCands.size)
        assertEquals("Breaking Bad", seriesCands.single().title)

        val liveCands = roulette.buildContextualCandidates(com.zuekotv.app.ui.components.RouletteScreenContext.LIVE_M3U, poolStremio, poolLive)
        assertEquals(1, liveCands.size)
        assertTrue(liveCands.single().isLiveChannel)
        assertEquals("Caracol TV", liveCands.single().title)
        assertTrue(ctxEnum.simpleName == "RouletteScreenContext")
    }

    @Test
    fun v140_wallpaperTransformConfig_clampsGpuBounds_andPersistsPerStyleBindings() {
        val raw = com.zuekotv.app.data.model.WallpaperTransformConfig(
            zoom = 9.5f,
            offsetX = -999f,
            offsetY = 999f,
            flipHorizontal = true,
            flipVertical = false,
            rotationDegrees = -45f,
            fitMode = com.zuekotv.app.data.model.WallpaperFitMode.FIT,
            veilDarkness = -0.35f,
            sideVignette = true
        )
        val clamped = raw.clamped()
        assertEquals(3.0f, clamped.zoom, 0.001f)
        assertEquals(315f, clamped.rotationDegrees, 0.001f)
        assertEquals(0.0f, clamped.veilDarkness, 0.001f)
        assertTrue(clamped.flipHorizontal)
        assertEquals(com.zuekotv.app.data.model.WallpaperFitMode.FIT, clamped.fitMode)

        val lowZoomHighVeil = com.zuekotv.app.data.model.WallpaperTransformConfig(
            zoom = 0.1f,
            veilDarkness = 0.99f,
            rotationDegrees = 450f
        ).clamped()
        assertEquals(0.5f, lowZoomHighVeil.zoom, 0.001f)
        assertEquals(0.85f, lowZoomHighVeil.veilDarkness, 0.001f)
        assertEquals(90f, lowZoomHighVeil.rotationDegrees, 0.001f)

        // JSON map round-trip for transforms & per-style bindings (preserving custom image path)
        val mapJson = com.zuekotv.app.data.model.WallpaperTransformConfig.encodeMap(
            mapOf("FLUID_WAVES_SATURN_CUSTOM_IMAGE" to clamped)
        )
        val decodedMap = com.zuekotv.app.data.model.WallpaperTransformConfig.decodeMap(mapJson)
        assertEquals(clamped, decodedMap["FLUID_WAVES_SATURN_CUSTOM_IMAGE"])

        val bindingMap = mapOf(
            com.zuekotv.app.data.model.WallpaperVisualStyle.FLUID_WAVES_SATURN to
                com.zuekotv.app.data.model.StyleWallpaperBinding(
                    sourceKind = com.zuekotv.app.data.model.StyleWallpaperSourceKind.CUSTOM_IMAGE,
                    customImagePath = "/data/user/0/com.zuekotv.app/files/my_custom_saturn.webp"
                )
        )
        val restoredBindings = com.zuekotv.app.data.model.StyleWallpaperBinding.decodeMap(
            com.zuekotv.app.data.model.StyleWallpaperBinding.encodeMap(bindingMap)
        )
        assertEquals(
            "/data/user/0/com.zuekotv.app/files/my_custom_saturn.webp",
            restoredBindings[com.zuekotv.app.data.model.WallpaperVisualStyle.FLUID_WAVES_SATURN]?.customImagePath
        )
    }

    // --- v1.4.1 PRO: zueko-backup.json Full Roundtrip, Live Subtitle Sync / Series Automation & 4K EXIF Wallpaper Studio ---

    @Test
    fun v141_zuekoBackupJson_roundTripsCustomM3uStremioAddonsFavoritesAndWallpaperPreferences() {
        assertEquals("zueko-backup.json", com.zuekotv.app.data.backup.BackupManager.DEFAULT_BACKUP_FILENAME)
        assertEquals(7, com.zuekotv.app.data.backup.BackupManager.CURRENT_BACKUP_VERSION)

        val customTransforms = mapOf(
            "FLUID_WAVES_SATURN_CUSTOM_IMAGE" to com.zuekotv.app.data.model.WallpaperTransformConfig(
                zoom = 1.45f,
                offsetX = 0.24f,
                offsetY = -0.18f,
                flipHorizontal = true,
                flipVertical = false,
                rotationDegrees = 90f,
                fitMode = com.zuekotv.app.data.model.WallpaperFitMode.FIT,
                veilDarkness = 0.35f,
                sideVignette = false
            )
        )
        val customBindings = mapOf(
            com.zuekotv.app.data.model.WallpaperVisualStyle.FLUID_WAVES_SATURN to
                com.zuekotv.app.data.model.StyleWallpaperBinding(
                    sourceKind = com.zuekotv.app.data.model.StyleWallpaperSourceKind.CUSTOM_IMAGE,
                    customImagePath = "/data/user/0/com.zuekotv.app/files/custom_backgrounds/custom_bg_4k.jpg"
                ),
            com.zuekotv.app.data.model.WallpaperVisualStyle.M3U_NEON_SPHERES to
                com.zuekotv.app.data.model.StyleWallpaperBinding(
                    sourceKind = com.zuekotv.app.data.model.StyleWallpaperSourceKind.BUNDLED_WEBP,
                    bundledWallpaperName = BundledWallpaper.PACK_05.name
                )
        )

        val snapshot = com.zuekotv.app.data.backup.PortableBackupSnapshot(
            settings = com.zuekotv.app.data.prefs.AppSettingsState(
                deviceUiMode = com.zuekotv.app.data.model.DeviceUiMode.TV,
                subtitleSize = com.zuekotv.app.data.model.SubtitleSizeOption.LARGE,
                subtitleBg = com.zuekotv.app.data.model.SubtitleBgOption.TRANSLUCENT,
                homeVisualStyleMode = com.zuekotv.app.data.model.HomeVisualStyleMode.ORBIT_ONLY,
                useGlobalFixedWallpaper = false,
                perStyleWallpaperBindingsJson = com.zuekotv.app.data.model.StyleWallpaperBinding.encodeMap(customBindings),
                wallpaperTransformsJson = com.zuekotv.app.data.model.WallpaperTransformConfig.encodeMap(customTransforms),
                externalPremiumM3uUrls = listOf(
                    "https://iptv.example.co/premium1.m3u8",
                    "https://iptv.example.co/premium2.m3u"
                ),
                excludedWallpaperKeys = setOf("bundled:PACK_02"),
                torrentMaxCacheMb = 1024,
                autoPlayBestUrlAi = true
            ),
            includeGroqKey = false,
            sources = listOf(
                com.zuekotv.app.data.local.PlaylistSourceEntity(
                    id = 9L,
                    name = "Mi Lista M3U Colombia 4K",
                    type = SourceType.M3U_URL,
                    url = "https://iptv.example.co/colombia.m3u8",
                    epgUrl = "https://iptv.example.co/epg.xml",
                    isEnabled = true
                )
            ),
            vodAddons = listOf(
                com.zuekotv.app.data.local.VodAddonEntity(
                    id = 4L,
                    addonId = "org.zueko.cine4k",
                    name = "Cine 4K Addon",
                    manifestUrl = "https://cine4k.example.org/manifest.json",
                    baseUrl = "https://cine4k.example.org",
                    supportsCatalog = true,
                    supportsStream = true,
                    isEnabled = true
                )
            ),
            vodWatchlist = listOf(
                com.zuekotv.app.data.local.VodWatchlistEntity(
                    imdbId = "tt15239678",
                    mediaType = MediaType.MOVIE,
                    title = "Dune: Parte Dos",
                    posterUrl = "https://img.example.org/dune2.jpg"
                )
            ),
            favoriteStreamKeys = listOf("m3u_fav_rcn_hd"),
            multiBlockFavoriteKeys = setOf("COLOMBIA|caracol tv", "LATAM|dw espanol")
        )

        val encodedJson = com.zuekotv.app.data.backup.BackupManager.encodePortableSnapshotJson(snapshot)
        assertTrue(encodedJson.contains("\"backupName\": \"zueko-backup.json\""))

        val restored = com.zuekotv.app.data.backup.BackupManager.parsePortableSnapshotJson(encodedJson)
        assertEquals(com.zuekotv.app.data.model.HomeVisualStyleMode.ORBIT_ONLY, restored.settings.homeVisualStyleMode)
        assertFalse(restored.settings.useGlobalFixedWallpaper)
        assertEquals(com.zuekotv.app.data.model.SubtitleSizeOption.LARGE, restored.settings.subtitleSize)
        assertEquals(com.zuekotv.app.data.model.SubtitleBgOption.TRANSLUCENT, restored.settings.subtitleBg)
        assertEquals(1024, restored.settings.torrentMaxCacheMb)
        assertEquals(setOf("bundled:PACK_02"), restored.settings.excludedWallpaperKeys)
        assertTrue(restored.settings.externalPremiumM3uUrls.contains("https://iptv.example.co/premium1.m3u8"))

        val restoredTransform = restored.settings.resolveTransformForKey("FLUID_WAVES_SATURN_CUSTOM_IMAGE")
        assertEquals(1.45f, restoredTransform.zoom, 0.001f)
        assertEquals(0.24f, restoredTransform.offsetX, 0.001f)
        assertEquals(-0.18f, restoredTransform.offsetY, 0.001f)
        assertEquals(90f, restoredTransform.rotationDegrees, 0.001f)
        assertEquals(com.zuekotv.app.data.model.WallpaperFitMode.FIT, restoredTransform.fitMode)
        assertEquals(0.35f, restoredTransform.veilDarkness, 0.001f)
        assertFalse(restoredTransform.sideVignette)

        val restoredSaturnBinding = restored.settings.resolveBindingForStyle(
            com.zuekotv.app.data.model.WallpaperVisualStyle.FLUID_WAVES_SATURN
        )
        assertEquals(
            "/data/user/0/com.zuekotv.app/files/custom_backgrounds/custom_bg_4k.jpg",
            restoredSaturnBinding.customImagePath
        )
        assertEquals(1, restored.sources.size)
        assertEquals(1, restored.vodAddons.size)
        assertEquals(listOf("tt15239678"), restored.vodWatchlist.map { it.imdbId })
        assertEquals(listOf("m3u_fav_rcn_hd"), restored.favoriteStreamKeys)
        assertEquals(setOf("COLOMBIA|caracol tv", "LATAM|dw espanol"), restored.multiBlockFavoriteKeys)
    }

    @Test
    fun v141_liveSubtitleSynchronizer_skipIntro4Min_autoNext15s_andNetworkMonitorChip() {
        val sync = com.zuekotv.app.util.SubtitleSyncHelper

        var offset = 0L
        offset = sync.nudgeMinus250Ms(offset)
        assertEquals(-250L, offset)
        offset = sync.nudgeMinus250Ms(offset)
        assertEquals(-500L, offset)
        assertEquals(500_000L, sync.computeNegativeClipUs(offset))
        assertEquals(0L, sync.computePositiveDelayMs(offset))

        offset = sync.resetOffsetMs()
        assertEquals(0L, offset)

        offset = sync.nudgePlus250Ms(offset)
        assertEquals(250L, offset)
        assertEquals(0L, sync.computeNegativeClipUs(offset))
        assertEquals(250L, sync.computePositiveDelayMs(offset))
        assertTrue(sync.formatOffsetLabel(offset).startsWith("+250 ms"))

        // Clamping extreme offsets strictly to [-15_000ms, +15_000ms]
        assertEquals(-15_000L, sync.nudgeOffsetMs(-14_900L, -500L))
        assertEquals(15_000L, sync.nudgeOffsetMs(14_900L, +500L))

        // Series Skip Intro (+85s) visible during first 4 minutes (1..240_000ms) & Auto Next 15s countdown
        val auto = com.zuekotv.app.util.SeriesPlaybackAutomationHelper
        assertEquals(240_000L, auto.SKIP_INTRO_WINDOW_MS)
        assertEquals(85_000L, auto.SKIP_INTRO_JUMP_MS)
        assertEquals(15, auto.NEXT_EPISODE_COUNTDOWN_SEC)

        assertTrue(auto.shouldShowSkipIntro(isSeries = true, currentPositionMs = 210_000L, durationMs = 2_400_000L, dismissed = false))
        assertFalse(auto.shouldShowSkipIntro(isSeries = true, currentPositionMs = 245_000L, durationMs = 2_400_000L, dismissed = false))
        assertFalse(auto.shouldShowSkipIntro(isSeries = false, currentPositionMs = 30_000L, durationMs = 2_400_000L, dismissed = false))
        assertEquals(115_000L, auto.computeSkipIntroTargetMs(currentPositionMs = 30_000L, durationMs = 2_400_000L))

        assertTrue(
            auto.shouldStartAutoNextCountdown(
                hasNextEpisode = true,
                currentPositionMs = 2_388_000L,
                durationMs = 2_400_000L,
                cancelled = false,
                sleepStopAtEnd = false
            )
        )
        assertFalse(
            auto.shouldStartAutoNextCountdown(
                hasNextEpisode = true,
                currentPositionMs = 2_388_000L,
                durationMs = 2_400_000L,
                cancelled = true,
                sleepStopAtEnd = false
            )
        )

        // Live Network & Buffer Corner Chip formatting
        val chip = com.zuekotv.app.util.LiveNetworkBufferChipState(
            downloadBytesPerSec = 3L * 1024L * 1024L,
            videoWidth = 3840,
            videoHeight = 2160,
            bufferAheadMs = 12_500L,
            isBuffering = false
        )
        assertEquals("3.00 MB/s", chip.speedLabel)
        assertEquals("3840×2160 (4K)", chip.resolutionLabel)
        assertTrue(chip.bufferLabel.contains("Óptimo"))
    }

    @Test
    fun v141_wallpaperClampingFitVsCover_4kExifOrientation_and25MbQrLimit() {
        // 1. Clean toggle between Ajustar Completa (FIT) and Cubrir Pantalla (COVER) keeping Zoom, Offset, Rotation & Veil intact
        val baseTransform = com.zuekotv.app.data.model.WallpaperTransformConfig(
            zoom = 1.6f,
            offsetX = -0.35f,
            offsetY = 0.42f,
            flipHorizontal = true,
            flipVertical = true,
            rotationDegrees = 270f,
            fitMode = com.zuekotv.app.data.model.WallpaperFitMode.COVER,
            veilDarkness = 0.50f,
            sideVignette = true
        ).clamped()

        val fitTransform = baseTransform.copy(fitMode = com.zuekotv.app.data.model.WallpaperFitMode.FIT).clamped()
        assertEquals(com.zuekotv.app.data.model.WallpaperFitMode.FIT, fitTransform.fitMode)
        assertEquals("Ajustar Completa", fitTransform.fitMode.label)
        assertEquals("Cubrir Pantalla", com.zuekotv.app.data.model.WallpaperFitMode.COVER.label)
        assertEquals(baseTransform.zoom, fitTransform.zoom, 0.0001f)
        assertEquals(baseTransform.offsetX, fitTransform.offsetX, 0.0001f)
        assertEquals(baseTransform.offsetY, fitTransform.offsetY, 0.0001f)
        assertEquals(baseTransform.rotationDegrees, fitTransform.rotationDegrees, 0.0001f)
        assertEquals(baseTransform.veilDarkness, fitTransform.veilDarkness, 0.0001f)
        assertEquals(baseTransform.flipHorizontal, fitTransform.flipHorizontal)
        assertEquals(baseTransform.flipVertical, fitTransform.flipVertical)

        // 2. 4K (3840px) aspect-ratio-preserving dimension math & EXIF orientation correction
        val wm = com.zuekotv.app.util.WallpaperCacheManager
        assertEquals(3840, wm.MAX_4K_DIMENSION_PX)
        assertEquals(95, wm.PRO_ENCODE_QUALITY)
        assertEquals(25 * 1024 * 1024, com.zuekotv.app.data.qrserver.QrMagicServer.MAX_UPLOAD_BYTES)

        // <= 4K stays 100% untouched (no upscaling, no cropping)
        assertEquals(3840 to 2160, wm.compute4kTargetDimensions(3840, 2160))
        assertEquals(1920 to 1080, wm.compute4kTargetDimensions(1920, 1080))
        // > 4K downscales proportionally to 3840 longest edge without cropping
        assertEquals(3840 to 2160, wm.compute4kTargetDimensions(7680, 4320))
        assertEquals(2880 to 3840, wm.compute4kTargetDimensions(3000, 4000))

        // EXIF orientations (1=Normal, 6=Rotate 90 CW, 3=Rotate 180, 8=Rotate 270 CW)
        assertTrue(wm.computeExifTransform(android.media.ExifInterface.ORIENTATION_NORMAL).isIdentity)
        val rot90 = wm.computeExifTransform(android.media.ExifInterface.ORIENTATION_ROTATE_90)
        assertEquals(90f, rot90.rotationDegrees, 0.001f)
        assertTrue(rot90.swapsDimensions)
        val rot180 = wm.computeExifTransform(android.media.ExifInterface.ORIENTATION_ROTATE_180)
        assertEquals(180f, rot180.rotationDegrees, 0.001f)
        assertFalse(rot180.swapsDimensions)
        val rot270 = wm.computeExifTransform(android.media.ExifInterface.ORIENTATION_ROTATE_270)
        assertEquals(270f, rot270.rotationDegrees, 0.001f)
        assertTrue(rot270.swapsDimensions)
    }

    // --- v1.4.2 PRO: Real `group-title` M3U Folders + Neon Spheres Tab Separation, VLC/3.0.18 15s HTTP & TV Root Wallpaper Priority ---

    @Test
    fun v142_m3uRealGroupTitleFolders_neonSpheresGrouping_andStrictUserListTabSeparation() = runBlocking {
        val sampleUserM3u = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="http://img/wsp.png" group-title="Deportes Premium 2026",Win Sports + FHD
            http://panel.privado.tv:8080/live/juan/clave123/4401.ts
            #EXTINF:-1 group-title='Noticias, Internacional',CNN en Español, Señal Principal
            http://panel.privado.tv:8080/juan/clave123/4402
            #EXTINF:-1 group-title="Estrenos",Gladiador II (2025)
            http://panel.privado.tv:8080/movie/juan/clave123/8801.mkv
            #EXTINF:-1 group-title="Películas 2026",Avatar: Fuego y Ceniza (2026)
            http://panel.privado.tv:8080/movie/juan/clave123/8802.mp4
            #EXTINF:-1 group-title="Películas 2025",Misión: Imposible, Sentencia Final (2025)
            http://panel.privado.tv:8080/movie/juan/clave123/8803.mp4
            #EXTINF:-1 group-title="Series 2026",The Last of Us S02 E01
            http://panel.privado.tv:8080/series/juan/clave123/9901.mkv
        """.trimIndent()

        val parsed = ArrayList<MediaItemEntity>()
        M3uStreamingParser.parseStreamInBatches(
            inputStream = ByteArrayInputStream(sampleUserM3u.toByteArray(Charsets.UTF_8)),
            sourceId = 42L,
            defaultUserAgent = com.zuekotv.app.data.model.UserAgentPreset.DEFAULT.agentString,
            existingFavorites = emptySet(),
            existingDeadKeys = emptySet(),
            batchSize = 50
        ) { batch ->
            parsed.addAll(batch)
        }

        assertEquals(6, parsed.size)
        // Exact group-title strings preserved intact without overwriting with fixed genres
        assertEquals("Deportes Premium 2026", parsed[0].category)
        assertEquals("Noticias, Internacional", parsed[1].category)
        assertEquals("CNN en Español, Señal Principal", parsed[1].title)
        assertEquals("Estrenos", parsed[2].category)
        assertEquals("Películas 2026", parsed[3].category)
        assertEquals("Películas 2025", parsed[4].category)
        assertTrue(parsed[4].title.contains("Misión: Imposible, Sentencia Final"))
        assertEquals("Series 2026", parsed[5].category)

        // Dynamic folder chips ("Todas" + exact group-title folders in playlist order)
        val engine = com.zuekotv.app.ui.screens.M3uFolderGroupingEngine
        val movieEntries = engine.fromMediaItems(parsed.filter { it.mediaType == MediaType.MOVIE })
        val chips = engine.buildDynamicFolderChips(movieEntries)
        assertEquals(
            listOf(
                "Todas" to 3,
                "Estrenos" to 1,
                "Películas 2026" to 1,
                "Películas 2025" to 1
            ),
            chips
        )

        val allMovieRows = engine.buildFolderRows(movieEntries, selectedFolder = "Todas", searchQuery = "")
        assertEquals(listOf("Estrenos", "Películas 2026", "Películas 2025"), allMovieRows.map { it.folderName })

        val filtered2026 = engine.buildFolderRows(movieEntries, selectedFolder = "Películas 2026", searchQuery = "")
        assertEquals(1, filtered2026.size)
        assertEquals("Películas 2026", filtered2026.first().folderName)
        assertTrue(filtered2026.first().items.first().title.contains("Avatar"))

        // Strict tab separation: user-added LIVE_TV (e.g. 2162 channels), MOVIES_M3U, and SERIES_M3U hide default public rows
        assertTrue(
            engine.shouldHideDefaultPublicIptvRows(
                subFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.LIVE_TV,
                userM3uSourceCount = 1,
                userLiveChannelCount = 2162
            )
        )
        assertTrue(
            engine.shouldHideDefaultPublicIptvRows(
                subFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.MOVIES_M3U,
                userM3uSourceCount = 1,
                userLiveChannelCount = 0
            )
        )
        assertTrue(
            engine.shouldHideDefaultPublicIptvRows(
                subFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.SERIES_M3U,
                userM3uSourceCount = 1,
                userLiveChannelCount = 0
            )
        )
        assertFalse(
            engine.shouldHideDefaultPublicIptvRows(
                subFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.TV_COLOMBIA,
                userM3uSourceCount = 1,
                userLiveChannelCount = 2162
            )
        )
    }

    @Test
    fun v142_privateM3uPlayback_vlc3018DefaultUserAgent_15sTimeouts_andExactErrorCodes() {
        val http = com.zuekotv.app.util.StreamPlayerHttp
        assertEquals("VLC/3.0.18 LibVLC/3.0.18", http.DEFAULT_IPTV_USER_AGENT)
        assertEquals("VLC/3.0.18 LibVLC/3.0.18", com.zuekotv.app.data.model.UserAgentPreset.DEFAULT.agentString)
        assertEquals(15_000, http.DEFAULT_HTTP_TIMEOUT_MS)

        // When #EXTVLCOPT does not define a UA (or legacy IPTVSmartersPro was stored in Room), default to VLC/3.0.18 LibVLC/3.0.18
        val defaultSpec = http.parseStreamSpec(
            rawUrl = "http://iptv.private.net:8080/live/user/pass/2162.ts",
            configuredUserAgent = "IPTVSmartersPro"
        )
        assertEquals("http://iptv.private.net:8080/live/user/pass/2162.ts", defaultSpec.cleanUrl)
        assertEquals("VLC/3.0.18 LibVLC/3.0.18", defaultSpec.userAgent)
        assertEquals("VLC/3.0.18 LibVLC/3.0.18", defaultSpec.headers["User-Agent"])

        // When #EXTVLCOPT or inline pipe defines a custom UA & Referer, preserve it intact
        val customVlcOptHeaders = http.parseExtVlcOptHeaders(
            listOf(
                "#EXTVLCOPT:http-user-agent=CustomPanelPlayer/4.2",
                "#EXTVLCOPT:http-referrer=http://portal.private.net/"
            )
        )
        val customSpec = http.parseStreamSpec(
            rawUrl = "http://iptv.private.net:8080/user/pass/9910",
            configuredUserAgent = null,
            extraHeaders = customVlcOptHeaders
        )
        assertEquals("CustomPanelPlayer/4.2", customSpec.userAgent)
        assertEquals("http://portal.private.net/", customSpec.headers["Referer"])

        // Exact error code tags for on-screen display
        assertEquals(
            "HTTP 403 [ERROR_CODE_IO_BAD_HTTP_STATUS #2004]",
            http.formatExactErrorCodeTag("ERROR_CODE_IO_BAD_HTTP_STATUS", 2004, 403)
        )
        assertEquals(
            "[ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED #3003]",
            http.formatExactErrorCodeTag("ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED", 3003, null)
        )
    }

    @Test
    fun v142_androidTvRootWallpaperPriority_originalBytesInWallpapersDir_andFitMode() {
        val wm = com.zuekotv.app.util.WallpaperCacheManager
        assertEquals("wallpapers", wm.WALLPAPERS_DIR)

        // 1. Original bytes saved verbatim in wallpapers/ without recompressing or cropping
        val tempRoot = kotlin.io.path.createTempDirectory("zueko_v142_wallpapers_test").toFile()
        try {
            val wallpapersDir = java.io.File(tempRoot, wm.WALLPAPERS_DIR)
            // Construct synthetic PNG header + high-entropy payload bytes
            val originalBytes = byteArrayOf(
                0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(),
                0x0D, 0x0A, 0x1A, 0x0A, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x7F
            )
            val savedFile = wm.saveOriginalWallpaperBytesToDir(
                wallpapersDir = wallpapersDir,
                bytes = originalBytes,
                timestampMs = 1797200000123L
            )
            assertTrue(savedFile.exists())
            assertEquals("wallpapers", savedFile.parentFile?.name)
            assertEquals("wallpaper_1797200000123.png", savedFile.name)
            org.junit.Assert.assertArrayEquals(originalBytes, savedFile.readBytes())

            // 2. Android TV root wallpaper gives custom photo absolute priority even when useGlobalFixedWallpaper == false
            val tvSettings = com.zuekotv.app.data.prefs.AppSettingsState(
                deviceUiMode = com.zuekotv.app.data.model.DeviceUiMode.TV,
                presetWallpaper = com.zuekotv.app.data.model.PresetWallpaper.CUSTOM_IMAGE,
                customWallpaperPath = savedFile.absolutePath,
                wallpaperTimestamp = 1797200000123L,
                useGlobalFixedWallpaper = false,
                perStyleWallpaperBindingsJson = ""
            )

            for (style in com.zuekotv.app.data.model.WallpaperVisualStyle.entries) {
                val spec = com.zuekotv.app.ui.components.resolveEffectiveBackgroundVisualSpec(tvSettings, style)
                assertFalse("Custom wallpaper must override default cosmic canvas on TV for $style", spec.useStyleDefaultCanvas)
                assertEquals(com.zuekotv.app.data.model.PresetWallpaper.CUSTOM_IMAGE, spec.preset)
                assertEquals(savedFile.absolutePath, spec.customPath)
                assertEquals(1797200000123L, spec.customTimestamp)
                assertEquals(
                    "GLOBAL_CUSTOM_IMAGE",
                    com.zuekotv.app.ui.components.resolveTransformScopeKey(tvSettings, style)
                )
            }

            // 3. Modo: Ajustar (WallpaperFitMode.FIT) persists cleanly under GLOBAL_CUSTOM_IMAGE scope
            val fitTransform = com.zuekotv.app.data.model.WallpaperTransformConfig(
                fitMode = com.zuekotv.app.data.model.WallpaperFitMode.FIT,
                zoom = 1.0f,
                veilDarkness = 0.35f
            )
            val withFit = tvSettings.copy(
                wallpaperTransformsJson = com.zuekotv.app.data.model.WallpaperTransformConfig.encodeMap(
                    mapOf("GLOBAL_CUSTOM_IMAGE" to fitTransform)
                )
            )
            val resolvedCfg = withFit.resolveTransformForKey(
                com.zuekotv.app.ui.components.resolveTransformScopeKey(
                    withFit,
                    com.zuekotv.app.data.model.WallpaperVisualStyle.ORBIT_INFINITE
                )
            )
            assertEquals(com.zuekotv.app.data.model.WallpaperFitMode.FIT, resolvedCfg.fitMode)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    // --- v1.4.3 PRO: 0ms VOD Open + 4500ms Timeout + 10-Min Memory LRU, TV Bundled/Custom Screen Decode & 160+ Item Infinite Orbit ---

    @Test
    fun v143_instantMovieSeedMeta_4500msTimeout_10MinMemoryLruCache_andFastStartExoPlayerBuffer() {
        // 1. 0ms immediate seed metadata from cached catalog card
        val sampleCard = com.zuekotv.app.data.model.VodCatalogCardItem(
            id = "tt15239678",
            imdbId = "tt15239678",
            rawCatalogType = "movie",
            mediaType = MediaType.MOVIE,
            title = "Dune: Parte Dos",
            posterUrl = "https://img.example.org/dune2_poster.jpg",
            backdropUrl = "",
            year = "2024",
            rating = "8.6",
            genre = "Ciencia Ficción • Aventura",
            synopsis = "Paul Atreides se une a Chani y a los Fremen.",
            runtime = "166 min",
            sourceAddonId = 7L
        )
        val seedMeta = com.zuekotv.app.data.stremio.VodCatalogAddonEngine.buildInstantSeedMetaFromCard(sampleCard)
        assertEquals("tt15239678", seedMeta.imdbId)
        assertEquals("Dune: Parte Dos", seedMeta.title)
        assertEquals("https://img.example.org/dune2_poster.jpg", seedMeta.posterUrl)
        assertEquals("https://img.example.org/dune2_poster.jpg", seedMeta.backdropUrl)
        assertEquals("2024", seedMeta.year)
        assertEquals("8.6", seedMeta.rating)
        assertEquals("Ciencia Ficción • Aventura", seedMeta.genres)
        assertEquals("Paul Atreides se une a Chani y a los Fremen.", seedMeta.synopsis)
        assertEquals("166 min", seedMeta.runtime)

        // 2. Strict 4_500ms per-addon timeout & 10-minute (600_000ms) in-memory LRU cache
        assertEquals(4_500L, com.zuekotv.app.data.stremio.VodCatalogAddonEngine.ADDON_QUERY_TIMEOUT_MS)
        assertEquals(600_000L, com.zuekotv.app.data.stremio.VodCatalogAddonEngine.VOD_MEMORY_LRU_TTL_MS)

        val lru = com.zuekotv.app.data.stremio.VodTimedLruCache<String, String>(maxEntries = 3, ttlMs = 600_000L)
        lru.put("m1", "streams_1", nowMs = 1_000L)
        lru.put("m2", "streams_2", nowMs = 2_000L)
        lru.put("m3", "streams_3", nowMs = 3_000L)
        // Touch m1 so m2 becomes least-recently-used
        assertEquals("streams_1", lru.get("m1", nowMs = 10_000L))
        lru.put("m4", "streams_4", nowMs = 11_000L)
        assertEquals(3, lru.size(nowMs = 11_000L))
        assertEquals(null, lru.get("m2", nowMs = 11_000L))
        assertEquals("streams_1", lru.get("m1", nowMs = 600_500L))
        // Expired after >10 minutes (600_000ms) from initial save at 1_000ms
        assertEquals(null, lru.get("m1", nowMs = 601_002L))

        // 3. Fast ExoPlayer DefaultLoadControl buffer durations
        assertEquals(15_000, com.zuekotv.app.ui.player.MainPlayerController.FAST_START_MIN_BUFFER_MS)
        assertEquals(35_000, com.zuekotv.app.ui.player.MainPlayerController.FAST_START_MAX_BUFFER_MS)
        assertEquals(1_500, com.zuekotv.app.ui.player.MainPlayerController.FAST_START_BUFFER_FOR_PLAYBACK_MS)
        assertEquals(3_000, com.zuekotv.app.ui.player.MainPlayerController.FAST_START_BUFFER_AFTER_REBUFFER_MS)
    }

    @Test
    fun v143_androidTvBundledAndCustomWallpapers_screenResolutionDecode_andLighterDefaultVeil() {
        // 1. TV screen resolution decode bounds (1080p & 4K crisp without RAM overflow)
        assertEquals(1920 to 1080, com.zuekotv.app.ui.components.computeWallpaperScreenDecodePx(1920, 1080, isTv = true))
        assertEquals(3840 to 2160, com.zuekotv.app.ui.components.computeWallpaperScreenDecodePx(3840, 2160, isTv = true))
        assertEquals(1920 to 1080, com.zuekotv.app.ui.components.computeWallpaperScreenDecodePx(1080, 1920, isTv = true))

        // 2. Bright default veil (15%) & vignette off so wallpapers shine clearly on TV & Mobile
        assertEquals(0.15f, com.zuekotv.app.data.model.WallpaperTransformConfig().veilDarkness, 0.001f)
        assertFalse(com.zuekotv.app.data.model.WallpaperTransformConfig().sideVignette)
        assertEquals(0.15f, com.zuekotv.app.data.prefs.AppSettingsState().backgroundDim, 0.001f)

        // 3. Bundled WebP Gallery wallpapers (45 WebPs) activate cleanly on Android TV even when useGlobalFixedWallpaper == false
        assertTrue(BundledWallpaper.entries.size >= 45)
        val tvBundledSettings = com.zuekotv.app.data.prefs.AppSettingsState(
            deviceUiMode = com.zuekotv.app.data.model.DeviceUiMode.TV,
            presetWallpaper = com.zuekotv.app.data.model.PresetWallpaper.BUNDLED_IMAGE,
            bundledWallpaper = BundledWallpaper.WALLPAPER_07,
            wallpaperTimestamp = 1797300000999L,
            useGlobalFixedWallpaper = false,
            perStyleWallpaperBindingsJson = ""
        )
        for (style in com.zuekotv.app.data.model.WallpaperVisualStyle.entries) {
            val spec = com.zuekotv.app.ui.components.resolveEffectiveBackgroundVisualSpec(tvBundledSettings, style)
            assertFalse("Bundled WebP must render directly on TV for $style", spec.useStyleDefaultCanvas)
            assertEquals(com.zuekotv.app.data.model.PresetWallpaper.BUNDLED_IMAGE, spec.preset)
            assertEquals(BundledWallpaper.WALLPAPER_07, spec.bundled)
            assertEquals(1797300000999L, spec.customTimestamp)
            assertEquals("GLOBAL_BUNDLED_IMAGE", com.zuekotv.app.ui.components.resolveTransformScopeKey(tvBundledSettings, style))
        }

        // 4. Default TV Cosmic Nebula still renders the 60 FPS per-style cosmic/Saturn canvas
        val tvDefaultCosmic = tvBundledSettings.copy(presetWallpaper = com.zuekotv.app.data.model.PresetWallpaper.COSMIC_NEBULA)
        val defaultSpec = com.zuekotv.app.ui.components.resolveEffectiveBackgroundVisualSpec(
            tvDefaultCosmic,
            com.zuekotv.app.data.model.WallpaperVisualStyle.FLUID_WAVES_SATURN
        )
        assertTrue(defaultSpec.useStyleDefaultCanvas)
    }

    @Test
    fun v143_trueInfiniteOrbit_fullCatalog150PlusItems_modWrapForwardAndBackward() {
        val math = com.zuekotv.app.ui.components.OrbitalCarouselMath
        val listA = (1..90).map { i ->
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt1000$i",
                imdbId = "tt1000$i",
                rawCatalogType = "movie",
                mediaType = MediaType.MOVIE,
                title = "Película Orbital #$i",
                posterUrl = "https://img.example.org/p_$i.jpg"
            )
        }
        val listB = (91..165).map { i ->
            com.zuekotv.app.data.model.VodCatalogCardItem(
                id = "tt1000$i",
                imdbId = "tt1000$i",
                rawCatalogType = "series",
                mediaType = MediaType.SERIES,
                title = "Serie Orbital #$i",
                posterUrl = "https://img.example.org/s_$i.jpg"
            )
        }

        // Zero .take(7) or .take(14) truncation: all 165 titles remain in the orbit pool!
        val fullOrbitPool = math.buildFullCatalogOrbitPool(listA, listB)
        assertEquals(165, fullOrbitPool.size)
        assertEquals("Película Orbital #1", fullOrbitPool.first().title)
        assertEquals("Serie Orbital #165", fullOrbitPool.last().title)

        // Exact (centerIndex + delta).mod(allItems.size) infinite rotation forward and backward across all 165 items
        var idx = 0
        idx = math.advanceOrbitIndex(idx, -1, fullOrbitPool.size)
        assertEquals(164, idx)
        idx = math.advanceOrbitIndex(idx, +1, fullOrbitPool.size)
        assertEquals(0, idx)

        for (step in 1..165) {
            idx = math.advanceOrbitIndex(idx, +1, fullOrbitPool.size)
        }
        assertEquals(0, idx)
        assertEquals(25, math.advanceOrbitIndex(160, +30, fullOrbitPool.size))
        assertEquals(135, math.advanceOrbitIndex(5, -35, fullOrbitPool.size))
    }

    @Test
    fun v144_trueZeroPercentVeilFullOriginalBrightness_15PercentDefault_vignetteOff_andLegacyMigration() {
        // 1. Default Veil = 15% (0.15f), Vignette = false, MIN_VEIL = 0% (0.0f)
        val def = com.zuekotv.app.data.model.WallpaperTransformConfig()
        assertEquals(0.0f, com.zuekotv.app.data.model.WallpaperTransformConfig.MIN_VEIL, 0.0001f)
        assertEquals(0.15f, com.zuekotv.app.data.model.WallpaperTransformConfig.DEFAULT_VEIL, 0.0001f)
        assertEquals(0.15f, def.veilDarkness, 0.0001f)
        assertFalse(def.sideVignette)
        assertEquals(0.15f, com.zuekotv.app.data.prefs.AppSettingsState().backgroundDim, 0.0001f)

        // 2. True 0% Veil + Vignette No persists and round-trips through JSON at exact 0.0f (100% original brightness)
        val zeroVeil = def.copy(veilDarkness = 0.0f, sideVignette = false).clamped()
        assertEquals(0.0f, zeroVeil.veilDarkness, 0.0001f)
        assertFalse(zeroVeil.sideVignette)
        val roundTrippedZero = com.zuekotv.app.data.model.WallpaperTransformConfig.fromJson(zeroVeil.toJson())
        assertEquals(0.0f, roundTrippedZero.veilDarkness, 0.0001f)
        assertFalse(roundTrippedZero.sideVignette)

        // 3. Upgrade migration resets legacy 56%/45% veil & vig=true while keeping user zoom, offset, rotation & FIT mode intact
        val legacyJson = com.zuekotv.app.data.model.WallpaperTransformConfig.encodeMap(
            mapOf(
                "GLOBAL_CUSTOM_IMAGE" to com.zuekotv.app.data.model.WallpaperTransformConfig(
                    zoom = 1.35f,
                    offsetX = 0.20f,
                    offsetY = -0.15f,
                    rotationDegrees = 90f,
                    fitMode = com.zuekotv.app.data.model.WallpaperFitMode.FIT,
                    veilDarkness = 0.56f,
                    sideVignette = true
                )
            )
        )
        val migratedJson = com.zuekotv.app.data.model.WallpaperTransformConfig.migrateLegacyMapToV144BrightDefaults(legacyJson)
        val migratedCfg = com.zuekotv.app.data.model.WallpaperTransformConfig.decodeMap(migratedJson)["GLOBAL_CUSTOM_IMAGE"]!!
        assertEquals(1.35f, migratedCfg.zoom, 0.0001f)
        assertEquals(0.20f, migratedCfg.offsetX, 0.0001f)
        assertEquals(-0.15f, migratedCfg.offsetY, 0.0001f)
        assertEquals(90f, migratedCfg.rotationDegrees, 0.0001f)
        assertEquals(com.zuekotv.app.data.model.WallpaperFitMode.FIT, migratedCfg.fitMode)
        assertEquals(0.15f, migratedCfg.veilDarkness, 0.0001f)
        assertFalse(migratedCfg.sideVignette)
    }

    @Test
    fun v144_unifiedM3uClipboardSanitizer_andSettingsZeroJitterFocusSpec() {
        // 1. Unified AddM3uQuickDialog clipboard & Google TV virtual remote URL sanitizer
        val sanitize = com.zuekotv.app.ui.screens.M3uClipboardHelper::sanitizePastedUrl
        assertEquals("", sanitize(null))
        assertEquals("", sanitize("   \r\n\t  "))
        assertEquals(
            "https://iptv.servidor.co/lista/deportes.m3u8",
            sanitize("  \uFEFFhttps://iptv.servidor.co/lista/deportes.m3u8\r\n  ")
        )
        assertEquals(
            "http://panel.tv:8080/get.php?username=demo&password=123&type=m3u_plus&output=ts",
            sanitize("Lista M3U TV:\nhttp://panel.tv:8080/get.php?username=demo&password=123&type=m3u_plus&output=ts\nEnviado")
        )

        // 2. SettingsScreen zero-jitter focus & BringIntoView invariants (100% static 1.0f scale + 2.dp border)
        val spec = com.zuekotv.app.ui.screens.SettingsFocusSpec
        assertEquals(1.0f, spec.FOCUS_SCALE_GPU, 0.0001f)
        assertEquals(1.0f, spec.UNFOCUSED_SCALE_GPU, 0.0001f)
        assertEquals(24, spec.CONTENT_PADDING_DP)
        assertEquals(2, spec.borderWidthDpForState(isFocused = false))
        assertEquals(
            spec.borderWidthDpForState(isFocused = false),
            spec.borderWidthDpForState(isFocused = true)
        )

        // BringIntoViewRequester fires strictly on false -> true focus transition
        assertTrue(spec.shouldTriggerBringIntoView(wasFocused = false, isNowFocused = true))
        assertFalse(spec.shouldTriggerBringIntoView(wasFocused = true, isNowFocused = true))
        assertFalse(spec.shouldTriggerBringIntoView(wasFocused = false, isNowFocused = false))
        assertFalse(spec.shouldTriggerBringIntoView(wasFocused = true, isNowFocused = false))
    }

    @Test
    fun v145_zeroSubPixelVibration_isolatedCpuRamTelemetry_adjustPan_andIntegerBorders() {
        // 1. Static 1.0f firm cards in Settings across all modes (zero sub-pixel scale oscillation) + integer 2.dp borders
        val spec = com.zuekotv.app.ui.screens.SettingsFocusSpec
        assertEquals(2, spec.FIXED_BORDER_DP)
        assertEquals(1.0f, spec.targetFocusScale(isTv = true, isFocused = true), 0.0001f)
        assertEquals(1.0f, spec.targetFocusScale(isTv = true, isFocused = false), 0.0001f)
        assertEquals(1.0f, spec.targetFocusScale(isTv = false, isFocused = true), 0.0001f)

        // 2. Isolated CPU / RAM / Cache / Torrents telemetry sampler & compact formatting
        val sampler = com.zuekotv.app.ui.components.SystemLiveTelemetrySampler
        assertEquals(0, sampler.computeNormalizedCpuPercent(deltaCpuMs = 0L, deltaWallMs = 1000L, coreCount = 4))
        assertEquals(25, sampler.computeNormalizedCpuPercent(deltaCpuMs = 1000L, deltaWallMs = 1000L, coreCount = 4))
        assertEquals(100, sampler.computeNormalizedCpuPercent(deltaCpuMs = 9000L, deltaWallMs = 1000L, coreCount = 4))

        val snap = com.zuekotv.app.ui.components.IsolatedTelemetrySnapshot(
            availRamMb = 920L,
            totalRamMb = 2048L,
            freeDiskMb = 4120L,
            cpuUsagePercent = 12,
            coilCacheMbText = "14.2 MB",
            torrentBufferMbText = "0.0 MB"
        )
        assertEquals(
            "RAM libre: 920/2048 MB • CPU: 12% • Caché: 14.2 MB • Torrents: 0.0 MB",
            snap.formatCompactLine()
        )

        // 3. AndroidManifest.xml MainActivity must use adjustPan (never adjustResize) so TV keyboard never bounces layout
        val manifestFile = java.io.File("src/main/AndroidManifest.xml").takeIf { it.exists() }
            ?: java.io.File("app/src/main/AndroidManifest.xml")
        assertTrue(manifestFile.exists())
        val manifestXml = manifestFile.readText(Charsets.UTF_8)
        assertTrue(manifestXml.contains("android:windowSoftInputMode=\"adjustPan\""))
        assertFalse(manifestXml.contains("adjustResize"))
    }

    @Test
    fun v146_navigationFocusMemoryStore_preservesVerticalHorizontalScroll_m3uGroupTitleFolder_andSeriesSeasons() {
        val store = com.zuekotv.app.ui.navigation.NavigationFocusMemoryStore()

        // 1. Vertical and horizontal LazyList / LazyGrid scroll persistence across player unmounts
        store.saveScrollPosition("home_v_main", firstVisibleItemIndex = 7, firstVisibleItemScrollOffset = 148)
        store.saveScrollPosition("home_h_slot_cinemeta_top", firstVisibleItemIndex = 19, firstVisibleItemScrollOffset = 64)
        store.saveScrollPosition("movies_clean_grid_RECENT_RELEASES", firstVisibleItemIndex = 42, firstVisibleItemScrollOffset = 18)

        assertEquals(7, store.getScrollPosition("home_v_main").firstVisibleItemIndex)
        assertEquals(148, store.getScrollPosition("home_v_main").firstVisibleItemScrollOffset)
        assertEquals(19, store.getScrollPosition("home_h_slot_cinemeta_top").firstVisibleItemIndex)
        assertEquals(64, store.getScrollPosition("home_h_slot_cinemeta_top").firstVisibleItemScrollOffset)
        assertEquals(42, store.getScrollPosition("movies_clean_grid_RECENT_RELEASES").firstVisibleItemIndex)
        assertEquals(0, store.getScrollPosition("unvisited_list").firstVisibleItemIndex)

        // 2. M3U `group-title` folder selection never resets to "Todas" on player close or transient empty hydration
        val moviesM3uKey = com.zuekotv.app.ui.navigation.NavigationScreenKeys.m3uAddedList(
            com.zuekotv.app.data.model.M3uExclusiveSubFilter.MOVIES_M3U
        )
        val liveM3uKey = com.zuekotv.app.ui.navigation.NavigationScreenKeys.m3uAddedList(
            com.zuekotv.app.data.model.M3uExclusiveSubFilter.LIVE_TV
        )
        assertEquals(com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.ALL_FOLDERS_CHIP, store.getSelectedM3uFolder(moviesM3uKey))

        store.setSelectedM3uFolder(moviesM3uKey, "Películas 2026 4K")
        store.setSelectedM3uFolder(liveM3uKey, "Deportes Colombia")

        // Transient empty chips while Room flow hydrates must NOT wipe the saved folder
        assertEquals("Películas 2026 4K", store.resolveActiveM3uFolder(moviesM3uKey, emptyList()))

        val populatedChips = listOf(
            "Todas" to 520,
            "Estrenos 2025" to 210,
            "Películas 2026 4K" to 310
        )
        assertEquals("Películas 2026 4K", store.resolveActiveM3uFolder(moviesM3uKey, populatedChips))
        assertEquals("Deportes Colombia", store.getSelectedM3uFolder(liveM3uKey))

        // If a playlist was deleted and that folder no longer exists in populated chips, falls back cleanly to "Todas"
        val reducedChips = listOf("Todas" to 210, "Estrenos 2025" to 210)
        assertEquals("Todas", store.resolveActiveM3uFolder(moviesM3uKey, reducedChips))

        // 3. M3U Series season & Infinite Orbit step persistence
        val seriesEpKey = com.zuekotv.app.ui.navigation.NavigationScreenKeys.m3uSeriesEpisodes("Dark")
        store.setSelectedSeriesSeason(seriesEpKey, 3)
        assertEquals(3, store.resolveSelectedSeriesSeason(seriesEpKey, listOf(1, 2, 3)))

        store.setOrbitStep("home_orbit", -34)
        assertEquals(-34, store.getOrbitStep("home_orbit"))
    }

    @Test
    fun v146_dpadFocusRestorationTicket_restoresExactLastFocusedItemAndRow_acrossInicioStremioAndM3u() {
        val store = com.zuekotv.app.ui.navigation.NavigationFocusMemoryStore()
        val homeKey = com.zuekotv.app.ui.navigation.NavigationScreenKeys.HOME
        val seriesM3uKey = com.zuekotv.app.ui.navigation.NavigationScreenKeys.m3uAddedList(
            com.zuekotv.app.data.model.M3uExclusiveSubFilter.SERIES_M3U
        )
        val darkEpisodesKey = com.zuekotv.app.ui.navigation.NavigationScreenKeys.m3uSeriesEpisodes("Dark")

        // User focuses card #14 in an Inicio Stremio catalog row and opens VOD detail / player
        store.recordFocusedItem(
            screenKey = homeKey,
            rowKey = "home_row_1_movie_top",
            itemId = "tt15239678",
            itemIndex = 14
        )
        val ticket1 = store.requestReturnFocusRestore(targetScreenKey = homeKey)
        assertTrue(ticket1 > 0L)

        // Wrong screen cannot steal the pending ticket intended for Inicio
        assertEquals(null, store.consumePendingFocusRestore(seriesM3uKey, ticket1))

        // Inicio consumes the ticket once and gets the exact row + itemId + index
        val restoredHome = store.consumePendingFocusRestore(homeKey, ticket1)
        assertTrue(restoredHome != null)
        assertEquals("home_row_1_movie_top", restoredHome!!.rowKey)
        assertEquals("tt15239678", restoredHome.itemId)
        assertEquals(14, restoredHome.itemIndex)

        // Re-evaluating the same ticket on recomposition is a no-op (never steals D-Pad focus twice)
        assertEquals(null, store.consumePendingFocusRestore(homeKey, ticket1))

        // Two-level Back stack in Series M3U: ExoPlayer -> Episode T2E5 -> Folder "Netflix" Series "Dark"
        store.recordFocusedItem(seriesM3uKey, "m3u_sphere_folder_Netflix", "series_grp_dark", 8)
        store.recordFocusedItem(darkEpisodesKey, "m3u_ep_row_Temporada 2", "m3u_ep_dark_s2e5", 4)

        // Back #1: Closing ExoPlayer restores Episode T2E5 inside M3uSeriesEpisodesNeonSpheresView
        val activeDuringEp = com.zuekotv.app.ui.navigation.NavigationScreenKeys.resolveActiveBaseScreenKey(
            destination = com.zuekotv.app.ui.viewmodel.AppDestination.LIVE_TV,
            cineProSubTab = com.zuekotv.app.data.model.CineProSubTab.SEMANA_ZUEKO,
            m3uSubFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.SERIES_M3U,
            viewingDeadFolder = false,
            hideDefaultPublicIptvRows = true,
            activeM3uSeriesName = "Dark"
        )
        assertEquals(darkEpisodesKey, activeDuringEp)
        val ticketEp = store.requestReturnFocusRestore(activeDuringEp)
        val restoredEp = store.consumePendingFocusRestore(darkEpisodesKey, ticketEp)
        assertEquals("m3u_ep_dark_s2e5", restoredEp?.itemId)
        assertEquals(4, restoredEp?.itemIndex)

        // Back #2: Closing M3uSeriesEpisodesNeonSpheresView restores Series "Dark" in folder "Netflix"
        val ticketSeriesFolder = store.requestReturnFocusRestore(seriesM3uKey)
        val restoredSeries = store.consumePendingFocusRestore(seriesM3uKey, ticketSeriesFolder)
        assertEquals("m3u_sphere_folder_Netflix", restoredSeries?.rowKey)
        assertEquals("series_grp_dark", restoredSeries?.itemId)
        assertEquals(8, restoredSeries?.itemIndex)
    }

    @Test
    fun v146_deepAndroidTvGpuAntiVibrationPolicy_eliminatesBlurParticlesAndSubpixelScale_andLocks2dpSolidBorders() {
        val policy = com.zuekotv.app.ui.components.GpuTvRenderPolicy

        // 1. Real-time blur / RenderEffect is strictly disabled on Android TV even on Android 12+ (API 35)
        assertFalse(policy.shouldApplyRealtimeBlur(isTv = true, active = true, enableRealBlur = true, sdkInt = 35))
        assertTrue(policy.shouldApplyRealtimeBlur(isTv = false, active = true, enableRealBlur = true, sdkInt = 35))
        assertFalse(policy.shouldApplyRealtimeBlur(isTv = false, active = false, enableRealBlur = true, sdkInt = 35))

        // 2. Modal backdrop replacement on Android TV uses flat semi-transparent Color.Black.copy(alpha = 0.65f)
        val tvScrim = policy.resolveTvModalBackdropScrimColor(isTv = true, modalActive = true)
        assertEquals(0.65f, tvScrim.alpha, 0.001f)
        assertEquals(0.0f, policy.resolveTvModalBackdropScrimColor(isTv = true, modalActive = false).alpha, 0.001f)

        // Default 0% background blur adds 0% extra scrim (preserving 100% wallpaper brightness); >0% uses flat overlay up to 0.65f
        assertEquals(0.0f, policy.resolveTvBackgroundBlurReplacementScrimAlpha(isTv = true, blurFraction = 0.0f), 0.001f)
        assertEquals(0.65f, policy.resolveTvBackgroundBlurReplacementScrimAlpha(isTv = true, blurFraction = 1.0f), 0.001f)

        // 3. Background Canvas / particle loops never run on Android TV or behind a static wallpaper
        assertFalse(policy.shouldRunBackgroundAnimationOrParticles(isTv = true, hasStaticWallpaper = false))
        assertFalse(policy.shouldRunBackgroundAnimationOrParticles(isTv = true, hasStaticWallpaper = true))
        assertFalse(policy.shouldRunBackgroundAnimationOrParticles(isTv = false, hasStaticWallpaper = true))
        assertTrue(policy.shouldRunBackgroundAnimationOrParticles(isTv = false, hasStaticWallpaper = false))

        // 4. Focus scale on Android TV is strictly 1.0f (zero sub-pixel interpolation) + constant 2.dp integer border
        assertEquals(1.0f, policy.resolveFocusScale(isTv = true, isFocused = true, mobileFocusScale = 1.06f), 0.0001f)
        assertEquals(1.0f, policy.resolveFocusScale(isTv = true, isFocused = false, mobileFocusScale = 1.06f), 0.0001f)
        assertEquals(1.04f, policy.resolveFocusScale(isTv = false, isFocused = true, mobileFocusScale = 1.04f), 0.0001f)
        assertEquals(2, policy.resolveFocusBorderWidthDp(isTv = true, isFocused = false))
        assertEquals(2, policy.resolveFocusBorderWidthDp(isTv = true, isFocused = true))

        // 5. Verify MainActivity has zero dynamic display refresh-rate switching and Settings/M3U have zero animateItemPlacement
        fun resolveSrc(rel: String): java.io.File {
            return java.io.File("src/main/java/$rel").takeIf { it.exists() }
                ?: java.io.File("app/src/main/java/$rel")
        }
        val mainActivitySrc = resolveSrc("com/zuekotv/app/MainActivity.kt").readText(Charsets.UTF_8)
        val settingsSrc = resolveSrc("com/zuekotv/app/ui/screens/SettingsScreen.kt").readText(Charsets.UTF_8)
        val m3uSpheresSrc = resolveSrc("com/zuekotv/app/ui/screens/M3uNeonSpheresHub.kt").readText(Charsets.UTF_8)

        assertFalse(mainActivitySrc.contains("preferredDisplayModeId"))
        assertFalse(mainActivitySrc.contains("preferredRefreshRate"))
        assertFalse(settingsSrc.contains("animateItemPlacement"))
        assertFalse(settingsSrc.contains("animateItem("))
        assertFalse(m3uSpheresSrc.contains("animateItemPlacement"))
        assertFalse(m3uSpheresSrc.contains("animateItem("))
    }

    // --- v1.4.7: Total M3U Multi-Playlist Isolation by playlistId, Individual Switch Toggle, "Ver solo esta" & Active Chips ---

    @Test
    fun v147_m3uMultiPlaylistIsolation_neverMergesChannelsSeriesOrGroupTitleFoldersAcrossPlaylists() {
        val isolation = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine
        val grouping = com.zuekotv.app.ui.screens.M3uFolderGroupingEngine

        // Distinct custom names guaranteed for every saved playlist
        val name1 = isolation.resolveDistinctCustomPlaylistName("Mi IPTV Casa", "https://srv1.test/list.m3u", emptyList())
        val name2 = isolation.resolveDistinctCustomPlaylistName("Mi IPTV Casa", "https://srv2.test/list.m3u", listOf(name1))
        val name3 = isolation.resolveDistinctCustomPlaylistName("", "https://cinevip.example.com/vod/peliculas_2026.m3u8", listOf(name1, name2))
        assertEquals("Mi IPTV Casa", name1)
        assertEquals("Mi IPTV Casa (2)", name2)
        assertTrue(name3.isNotBlank() && name3 != name1 && name3 != name2)

        // Two separate M3U playlists containing overlapping URLs, identical folder names ("Deportes", "Estrenos") & same series ("Dark")
        val rawM3uA = """
            #EXTM3U
            #EXTINF:-1 group-title="Deportes",ESPN Colombia
            http://shared.iptv/live/espn.ts
            #EXTINF:-1 group-title="Estrenos",Dune Parte Dos (2024)
            http://srv-a.iptv/movie/dune2.mkv
            #EXTINF:-1 group-title="Series Sci-Fi",Dark S01E01
            http://srv-a.iptv/series/dark_s01e01.mp4
        """.trimIndent()

        val rawM3uB = """
            #EXTM3U
            #EXTINF:-1 group-title="Deportes",ESPN Sur HD
            http://shared.iptv/live/espn.ts
            #EXTINF:-1 group-title="Deportes",Win Sports+
            http://srv-b.iptv/live/winplus.m3u8
            #EXTINF:-1 group-title="Estrenos",Gladiador II (2024)
            http://srv-b.iptv/movie/gladiator2.mp4
            #EXTINF:-1 group-title="Series Sci-Fi",Dark S01E01
            http://srv-b.iptv/series/dark_s01e01_latino.mkv
        """.trimIndent()

        val parsedA = mutableListOf<MediaItemEntity>()
        val parsedB = mutableListOf<MediaItemEntity>()
        kotlinx.coroutines.runBlocking {
            com.zuekotv.app.data.parser.M3uStreamingParser.parseStreamInBatches(
                inputStream = rawM3uA.byteInputStream(Charsets.UTF_8),
                sourceId = 101L,
                defaultUserAgent = "",
                existingFavorites = emptySet(),
                existingDeadKeys = emptySet(),
                batchSize = 50
            ) { batch -> parsedA.addAll(batch) }

            com.zuekotv.app.data.parser.M3uStreamingParser.parseStreamInBatches(
                inputStream = rawM3uB.byteInputStream(Charsets.UTF_8),
                sourceId = 202L,
                defaultUserAgent = "",
                existingFavorites = emptySet(),
                existingDeadKeys = emptySet(),
                batchSize = 50
            ) { batch -> parsedB.addAll(batch) }
        }

        assertEquals(3, parsedA.size)
        assertEquals(4, parsedB.size)
        assertTrue(parsedA.all { it.playlistId == 101L })
        assertTrue(parsedB.all { it.playlistId == 202L })

        // Even with identical stream URL, streamKey is isolated by playlistId so Room never overwrites one list with another
        val allItems = parsedA + parsedB
        assertEquals(allItems.size, allItems.map { it.streamKey }.toSet().size)

        // Same `group-title="Deportes"` in Playlist 101 and Playlist 202 builds 2 separate isolated folder rows (never merged!)
        val namesMap = mapOf(101L to "Lista Deportes A", 202L to "Lista Cine B")
        val liveEntries = grouping.fromMediaItems(
            items = allItems.filter { it.mediaType == MediaType.LIVE },
            playlistNamesById = namesMap
        )
        val liveFolderRows = grouping.buildFolderRows(liveEntries, selectedFolder = grouping.ALL_FOLDERS_CHIP, searchQuery = "")
        assertEquals(2, liveFolderRows.size)
        assertEquals(setOf(101L, 202L), liveFolderRows.map { it.playlistId }.toSet())
        assertEquals(2, liveFolderRows.map { it.folderToken }.toSet().size)
        assertEquals(1, liveFolderRows.first { it.playlistId == 101L }.items.size)
        assertEquals(2, liveFolderRows.first { it.playlistId == 202L }.items.size)
    }

    @Test
    fun v147_disablingPlaylistOrClickingVerSoloEsta_removesChannelsMoviesSeriesAndFoldersImmediatelyWithoutAffectingOthers() {
        val isolation = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine
        val grouping = com.zuekotv.app.ui.screens.M3uFolderGroupingEngine

        val src1 = com.zuekotv.app.data.local.PlaylistSourceEntity(
            id = 11L,
            name = "Lista Colombia VIP",
            type = com.zuekotv.app.data.model.SourceType.M3U_URL,
            url = "http://pl11.test/a.m3u",
            isEnabled = true,
            itemCount = 4662
        )
        val src2 = com.zuekotv.app.data.local.PlaylistSourceEntity(
            id = 22L,
            name = "Lista Pelis 4K",
            type = com.zuekotv.app.data.model.SourceType.M3U_URL,
            url = "http://pl22.test/b.m3u",
            isEnabled = true,
            itemCount = 3
        )
        val src3 = com.zuekotv.app.data.local.PlaylistSourceEntity(
            id = 33L,
            name = "Lista Deportes Extra",
            type = com.zuekotv.app.data.model.SourceType.M3U_URL,
            url = "http://pl33.test/c.m3u",
            isEnabled = true,
            itemCount = 2
        )
        val initialSources = listOf(src1, src2, src3)
        val namesMap = initialSources.associate { it.id to it.name }

        val allItems = listOf(
            MediaItemEntity(streamKey = "m3u_11_ch1", sourceId = 11L, title = "Caracol HD", cleanTitle = "Caracol HD", mediaType = MediaType.LIVE, category = "Nacionales", streamUrl = "http://11/1.m3u8"),
            MediaItemEntity(streamKey = "m3u_11_ch2", sourceId = 11L, title = "RCN HD", cleanTitle = "RCN HD", mediaType = MediaType.LIVE, category = "Nacionales", streamUrl = "http://11/2.m3u8"),
            MediaItemEntity(streamKey = "m3u_11_mv1", sourceId = 11L, title = "Oppenheimer", cleanTitle = "Oppenheimer", mediaType = MediaType.MOVIE, category = "Cine VIP", streamUrl = "http://11/op.mp4"),
            MediaItemEntity(streamKey = "m3u_22_mv1", sourceId = 22L, title = "Interstellar", cleanTitle = "Interstellar", mediaType = MediaType.MOVIE, category = "Estrenos 4K", streamUrl = "http://22/in.mkv"),
            MediaItemEntity(streamKey = "m3u_22_ch1", sourceId = 22L, title = "Cine Canal", cleanTitle = "Cine Canal", mediaType = MediaType.LIVE, category = "Canales Cine", streamUrl = "http://22/cc.m3u8"),
            MediaItemEntity(streamKey = "m3u_33_ch1", sourceId = 33L, title = "ESPN 1", cleanTitle = "ESPN 1", mediaType = MediaType.LIVE, category = "Fútbol En Vivo", streamUrl = "http://33/e1.ts")
        )
        val allSeries = listOf(
            com.zuekotv.app.data.local.SeriesGroupSummary(
                sourceId = 11L,
                seriesName = "El Eternauta",
                posterUrl = "",
                category = "Series Latam",
                genre = "",
                rating = "8.5",
                synopsis = "",
                episodeCount = 6,
                representativeKey = "m3u_11_ser1"
            ),
            com.zuekotv.app.data.local.SeriesGroupSummary(
                sourceId = 22L,
                seriesName = "Severance",
                posterUrl = "",
                category = "Series Apple",
                genre = "",
                rating = "8.9",
                synopsis = "",
                episodeCount = 19,
                representativeKey = "m3u_22_ser1"
            )
        )

        // 1. Toggle OFF Playlist 11L (`Switch` Activar/Desactivar -> false)
        val afterDisable11 = isolation.applyTogglePlaylist(initialSources, targetPlaylistId = 11L, enabled = false)
        assertFalse(afterDisable11.first { it.id == 11L }.isEnabled)
        assertTrue(afterDisable11.first { it.id == 22L }.isEnabled)
        assertTrue(afterDisable11.first { it.id == 33L }.isEnabled)

        val visibleItemsAfterDisable11 = isolation.filterMediaItemsByActivePlaylists(allItems, afterDisable11)
        val visibleSeriesAfterDisable11 = isolation.filterSeriesGroupsByActivePlaylists(allSeries, afterDisable11)

        // 100% of Playlist 11L's channels, movies, series, and folders ("Nacionales", "Cine VIP", "Series Latam") disappear
        assertTrue(visibleItemsAfterDisable11.none { it.playlistId == 11L })
        assertTrue(visibleSeriesAfterDisable11.none { it.playlistId == 11L })
        // Playlists 22L and 33L remain 100% intact
        assertEquals(setOf(22L, 33L), visibleItemsAfterDisable11.map { it.playlistId }.toSet())
        assertEquals(listOf(22L), visibleSeriesAfterDisable11.map { it.playlistId })

        val folderChipsAfterDisable11 = grouping.buildDynamicFolderChips(
            grouping.fromMediaItems(visibleItemsAfterDisable11, playlistNamesById = namesMap)
        ).map { it.first }
        assertTrue(folderChipsAfterDisable11.none { it.contains("Nacionales") || it.contains("Cine VIP") || it.contains("Lista Colombia VIP") })
        assertTrue(folderChipsAfterDisable11.any { it.contains("Estrenos 4K") })
        assertTrue(folderChipsAfterDisable11.any { it.contains("Fútbol En Vivo") })

        // 2. Click "Ver solo esta" on Playlist 22L -> enables 22L and automatically turns OFF 11L and 33L
        val afterOnly22 = isolation.applyEnableOnly(afterDisable11, targetPlaylistId = 22L)
        assertEquals(listOf(22L), afterOnly22.filter { it.isEnabled }.map { it.id })

        val only22Items = isolation.filterMediaItemsByActivePlaylists(allItems, afterOnly22)
        assertEquals(2, only22Items.size)
        assertTrue(only22Items.all { it.playlistId == 22L })
        val only22LiveFolders = grouping.buildDynamicFolderChips(
            grouping.fromMediaItems(only22Items.filter { it.mediaType == MediaType.LIVE }, playlistNamesById = namesMap)
        ).map { it.first }
        // Single active playlist displays clean raw group-title folder names without prefix clutter
        assertEquals(listOf("Todas", "Canales Cine"), only22LiveFolders)

        // 3. Quick D-Pad chip bar scoping switches between active playlists without mutating DB enable flags
        val twoActive = isolation.applyTogglePlaylist(afterOnly22, targetPlaylistId = 33L, enabled = true)
        assertEquals(setOf(22L), isolation.resolveVisiblePlaylistIds(twoActive, requestedScopeId = 22L))
        assertEquals(setOf(33L), isolation.resolveVisiblePlaylistIds(twoActive, requestedScopeId = 33L))
        assertEquals(setOf(22L, 33L), isolation.resolveVisiblePlaylistIds(twoActive, requestedScopeId = isolation.ALL_ACTIVE_PLAYLISTS_SCOPE))
        // Requesting a disabled playlistId safely falls back to active playlists
        assertEquals(setOf(22L, 33L), isolation.resolveVisiblePlaylistIds(twoActive, requestedScopeId = 11L))

        // 4. Per-playlist breakdown counter formatting ("2162 canales · 2500 películas")
        val bigCounts = com.zuekotv.app.data.local.PlaylistSourceContentCounts(
            playlistId = 11L,
            liveCount = 2162,
            movieCount = 2500,
            seriesCount = 0,
            folderCount = 38
        )
        assertEquals("2162 canales · 2500 películas", bigCounts.formatCompactCounterEs())
        assertEquals("2162 TV · 2500 Pelis", bigCounts.formatShortChipSummary())
    }

    @Test
    fun v148_m3uOffThreadGrouping_35ItemTodasCapWithSeeAllSphere_coil180AndMaxSize18_andStaticSettingsFocus() {
        val grouping = com.zuekotv.app.ui.screens.M3uFolderGroupingEngine
        assertEquals(35, grouping.MAX_ROW_ITEMS_IN_ALL_VIEW)

        // Build 120 movies in "Estrenos 2026" (including an intentional duplicate streamKey) + 12 in "Acción"
        val bigFolderItems = (1..120).map { n ->
            MediaItemEntity(
                streamKey = if (n == 2) "m3u_55_dup" else if (n == 1) "m3u_55_dup" else "m3u_55_mov_$n",
                sourceId = 55L,
                title = "Película Estreno $n",
                cleanTitle = "Película Estreno $n",
                mediaType = MediaType.MOVIE,
                category = "Estrenos 2026",
                streamUrl = "http://srv55.test/mov/$n.mp4"
            )
        }
        val smallFolderItems = (1..12).map { n ->
            MediaItemEntity(
                streamKey = "m3u_55_acc_$n",
                sourceId = 55L,
                title = "Acción Total $n",
                cleanTitle = "Acción Total $n",
                mediaType = MediaType.MOVIE,
                category = "Acción",
                streamUrl = "http://srv55.test/acc/$n.mp4"
            )
        }

        // Execute pre-grouping on Dispatchers.Default just like MainViewModel.m3uPreGroupedSnapshot
        val snapshotTodas = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.Default) {
            val entries = grouping.fromMediaItems(bigFolderItems + smallFolderItems, playlistNamesById = mapOf(55L to "Cine VIP"))
            // Unique item.id guaranteed even with duplicate streamKey in raw M3U
            assertEquals(132, entries.map { it.id }.toSet().size)
            grouping.buildPreGroupedTabSnapshot(
                subFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.MOVIES_M3U,
                viewingDeadFolder = false,
                tabStorageKey = "screen_m3u_added_movies",
                folderMemoryScopeKey = "screen_m3u_added_movies_pl_55",
                entries = entries,
                requestedSelectedFolder = grouping.ALL_FOLDERS_CHIP,
                searchQuery = ""
            )
        }

        assertEquals(132, snapshotTodas.totalEntriesCount)
        assertEquals("Todas", snapshotTodas.selectedFolder)
        assertEquals(
            listOf("Todas" to 132, "Estrenos 2026" to 120, "Acción" to 12),
            snapshotTodas.folderChips
        )
        assertEquals(2, snapshotTodas.folderRows.size)
        assertEquals(2, snapshotTodas.folderRows.map { it.groupName }.toSet().size)

        // Row 0 ("Estrenos 2026") is capped to 35 items in "Todas" view and flags hasMoreItems = true (+85 for "Ver todos en esta carpeta")
        val estrenosRow = snapshotTodas.folderRows[0]
        assertEquals(35, estrenosRow.items.size)
        assertEquals(120, estrenosRow.totalItemCount)
        assertTrue(estrenosRow.hasMoreItems)
        assertEquals(85, estrenosRow.hiddenMoreCount)

        // Row 1 ("Acción") has 12 items (<= 35), so hasMoreItems = false
        val accionRow = snapshotTodas.folderRows[1]
        assertEquals(12, accionRow.items.size)
        assertEquals(12, accionRow.totalItemCount)
        assertFalse(accionRow.hasMoreItems)

        // Clicking "Ver todos en esta carpeta" selects "Estrenos 2026" and exposes all 120 items without cap
        val snapshotEstrenosFull = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.Default) {
            val entries = grouping.fromMediaItems(bigFolderItems + smallFolderItems, playlistNamesById = mapOf(55L to "Cine VIP"))
            grouping.buildPreGroupedTabSnapshot(
                subFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.MOVIES_M3U,
                viewingDeadFolder = false,
                tabStorageKey = "screen_m3u_added_movies",
                folderMemoryScopeKey = "screen_m3u_added_movies_pl_55",
                entries = entries,
                requestedSelectedFolder = "Estrenos 2026",
                searchQuery = ""
            )
        }
        assertEquals("Estrenos 2026", snapshotEstrenosFull.selectedFolder)
        assertEquals(1, snapshotEstrenosFull.folderRows.size)
        assertEquals(120, snapshotEstrenosFull.folderRows[0].items.size)
        assertFalse(snapshotEstrenosFull.folderRows[0].hasMoreItems)

        // Verify Coil RAM guardrails, contentTypes, Dispatchers.Default flowOn, and static SettingsScreen invariants
        fun resolveSrc(rel: String): java.io.File {
            return java.io.File("src/main/java/$rel").takeIf { it.exists() }
                ?: java.io.File("app/src/main/java/$rel")
        }
        val appSrc = resolveSrc("com/zuekotv/app/ZuekoApplication.kt").readText(Charsets.UTF_8)
        val spheresSrc = resolveSrc("com/zuekotv/app/ui/screens/M3uNeonSpheresHub.kt").readText(Charsets.UTF_8)
        val vmSrc = resolveSrc("com/zuekotv/app/ui/viewmodel/MainViewModel.kt").readText(Charsets.UTF_8)
        val settingsSrc = resolveSrc("com/zuekotv/app/ui/screens/SettingsScreen.kt").readText(Charsets.UTF_8)

        assertTrue(appSrc.contains(".maxSizePercent(0.18)"))
        assertTrue(spheresSrc.contains(".size(180, 180)"))
        assertTrue(spheresSrc.contains(".crossfade(false)"))
        assertTrue(spheresSrc.contains(".allowHardware(true)"))
        assertTrue(spheresSrc.contains(".diskCachePolicy(CachePolicy.ENABLED)"))
        assertTrue(spheresSrc.contains("contentType = { \"m3u_row\" }"))
        assertTrue(spheresSrc.contains("contentType = { _, _ -> \"m3u_sphere\" }"))
        assertTrue(spheresSrc.contains("Ver todos en esta carpeta"))
        assertTrue(vmSrc.contains(".flowOn(kotlinx.coroutines.Dispatchers.Default)"))
        assertFalse(settingsSrc.contains("animateContentSize"))
        assertFalse(settingsSrc.contains("animateItemPlacement"))
        assertFalse(settingsSrc.contains("imePadding"))
    }
}
