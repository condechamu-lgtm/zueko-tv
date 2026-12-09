package com.zuekotv.app.data.stremio

import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.RemakeSpotlightItem
import com.zuekotv.app.data.model.UpcomingReleaseItem
import com.zuekotv.app.data.model.UserTasteSnapshot
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.util.ZuekoTasteEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Calendar
import java.util.Locale

/**
 * Curates Semana Zueko (Weekly Updated Lists) and Centro Cinematográfico PRO:
 * - Semana Zueko: Estrenos de la Semana, Selección Semanal Para Ti (DNA-personalized), Maratón de Fin de Semana.
 * - Top Mejores Películas del Año & Top Mejores Películas del Mes (#1, #2, #3... medals).
 * - Ranking Detallado Interactivo (filters by score, genre, year, language).
 * - Casilla Especial "Los Mejores Remakes" (Original Year vs. Remake Year + Spanish AI analysis, linked to IMDb IDs for direct Add-on playback).
 * - Estrenos Recientes & Películas por Estrenar (Upcoming Releases with live countdown & YouTube Trailer IDs).
 */
object CineCatalogCurator {

    fun currentIsoWeekTag(): String {
        return runCatching {
            val today = LocalDate.now()
            val wf = WeekFields.of(Locale.getDefault())
            val week = today.get(wf.weekOfWeekBasedYear())
            "Semana $week • ${today.year}"
        }.getOrElse {
            val cal = Calendar.getInstance()
            "Semana ${cal.get(Calendar.WEEK_OF_YEAR)} • ${cal.get(Calendar.YEAR)}"
        }
    }

    fun buildSemanaZuekoRows(
        moviesPool: List<VodCatalogCardItem>,
        seriesPool: List<VodCatalogCardItem>,
        tasteSnapshot: UserTasteSnapshot
    ): List<VodCatalogRow> {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val combined = (moviesPool + seriesPool).distinctBy { it.effectiveId }
        if (combined.isEmpty()) return emptyList()

        val weekTag = currentIsoWeekTag()
        val topGenres = tasteSnapshot.topGenres.map { it.genre }.toSet()

        // 1. Estrenos de la Semana
        val weeklyPremieres = combined
            .sortedWith(
                compareByDescending<VodCatalogCardItem> {
                    val y = it.year.take(4).toIntOrNull() ?: 0
                    if (y >= currentYear - 1) y else 0
                }.thenByDescending { it.rating.toDoubleOrNull() ?: 0.0 }
            )
            .take(18)

        // 2. Selección Semanal Para Ti (DNA-personalized)
        val forYouWeekly = combined
            .filter { it.effectiveId.lowercase() !in tasteSnapshot.excludedKeys }
            .sortedByDescending { item ->
                val itemGenres = ZuekoTasteEngine.splitNormalizedGenres(item.genre)
                val matchCount = itemGenres.count { it in topGenres }
                val rating = item.rating.toDoubleOrNull() ?: 7.2
                matchCount * 25.0 + rating
            }
            .take(18)

        // 3. Maratón de Fin de Semana (Top Series & Epics)
        val weekendMarathon = (seriesPool.ifEmpty { combined })
            .sortedByDescending { it.rating.toDoubleOrNull() ?: 7.4 }
            .take(18)

        val rows = ArrayList<VodCatalogRow>(3)
        if (weeklyPremieres.isNotEmpty()) {
            rows.add(
                VodCatalogRow(
                    rowId = "semana_estrenos",
                    title = "🔥 Estrenos de la Semana ($weekTag)",
                    items = weeklyPremieres
                )
            )
        }
        if (forYouWeekly.isNotEmpty()) {
            rows.add(
                VodCatalogRow(
                    rowId = "semana_para_ti",
                    title = "🧬 Selección Semanal Para Ti (ADN Cinéfilo)",
                    items = forYouWeekly
                )
            )
        }
        if (weekendMarathon.isNotEmpty()) {
            rows.add(
                VodCatalogRow(
                    rowId = "semana_maraton",
                    title = "🍿 Maratón de Fin de Semana",
                    items = weekendMarathon
                )
            )
        }
        return rows
    }

    fun buildTopMoviesOfYear(
        moviesPool: List<VodCatalogCardItem>,
        targetYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): List<VodCatalogCardItem> {
        val unique = moviesPool.distinctBy { it.effectiveId }
        val currentAndRecent = unique.filter {
            val y = it.year.take(4).toIntOrNull() ?: 0
            y == targetYear || y == targetYear - 1
        }
        val base = if (currentAndRecent.size >= 8) currentAndRecent else unique
        return base
            .sortedWith(
                compareByDescending<VodCatalogCardItem> {
                    val y = it.year.take(4).toIntOrNull() ?: 0
                    if (y == targetYear) 1 else 0
                }.thenByDescending { it.rating.toDoubleOrNull() ?: 7.0 }
            )
            .take(15)
    }

    fun buildTopMoviesOfMonth(
        moviesPool: List<VodCatalogCardItem>
    ): List<VodCatalogCardItem> {
        // Trending / Popularity order from active catalogs combined with high score (>= 6.8)
        return moviesPool
            .distinctBy { it.effectiveId }
            .filter { (it.rating.toDoubleOrNull() ?: 7.3) >= 6.8 }
            .take(15)
    }

    fun filterInteractiveRanking(
        pool: List<VodCatalogCardItem>,
        minRating: Double,
        genreFilter: String,
        yearFilter: String,
        languageOrSourceFilter: String
    ): List<VodCatalogCardItem> {
        return pool
            .distinctBy { it.effectiveId }
            .filter { item ->
                val ratingOk = (item.rating.toDoubleOrNull() ?: 7.2) >= minRating
                val genreOk = genreFilter.isBlank() || genreFilter == "Todos" ||
                    ZuekoTasteEngine.splitNormalizedGenres(item.genre)
                        .any { it.equals(genreFilter, ignoreCase = true) } ||
                    item.genre.contains(genreFilter, ignoreCase = true)
                val yearOk = when (yearFilter) {
                    "", "Todos" -> true
                    "2025-2026" -> (item.year.take(4).toIntOrNull() ?: 0) >= 2025
                    "2020-2024" -> (item.year.take(4).toIntOrNull() ?: 0) in 2020..2024
                    "2010-2019" -> (item.year.take(4).toIntOrNull() ?: 0) in 2010..2019
                    "Clásicos (<2010)" -> {
                        val y = item.year.take(4).toIntOrNull() ?: 0
                        y in 1920..2009
                    }
                    else -> item.year.startsWith(yearFilter)
                }
                val langOk = when (languageOrSourceFilter) {
                    "", "Todos" -> true
                    "Películas" -> item.mediaType == MediaType.MOVIE
                    "Series" -> item.mediaType == MediaType.SERIES
                    "Add-ons" -> item.sourceAddonId > 0L
                    else -> true
                }
                ratingOk && genreOk && yearOk && langOk
            }
            .sortedByDescending { it.rating.toDoubleOrNull() ?: 7.0 }
            .take(60)
    }

    /**
     * Casilla Especial "Los Mejores Remakes":
     * Linked directly to real IMDb `tt...` IDs so selecting any card opens the full Cinematographic Sheet
     * and queries all active Stremio Add-ons for instant streaming.
     */
    fun getBestRemakesCatalog(): List<RemakeSpotlightItem> {
        data class RemakeSeed(
            val imdbId: String,
            val title: String,
            val origYear: String,
            val remakeYear: String,
            val rating: String,
            val genre: String,
            val director: String,
            val aiAnalysis: String
        )

        val seeds = listOf(
            RemakeSeed(
                imdbId = "tt1160419",
                title = "Dune",
                origYear = "1984",
                remakeYear = "2021",
                rating = "8.0",
                genre = "Ciencia Ficción, Aventura",
                director = "Denis Villeneuve",
                aiAnalysis = " IA: Villeneuve expande la escala visual IMAX, el diseño sonoro de Hans Zimmer y la fidelidad política de Arrakis frente a la versión condensada de 1984."
            ),
            RemakeSeed(
                imdbId = "tt0086250",
                title = "Scarface (Caracortada)",
                origYear = "1932",
                remakeYear = "1983",
                rating = "8.3",
                genre = "Crimen, Drama",
                director = "Brian De Palma",
                aiAnalysis = "IA: Traslada el clásico gánster de Chicago de 1932 al Miami neón de los 80 con una interpretación legendaria de Al Pacino y banda sonora synth de Giorgio Moroder."
            ),
            RemakeSeed(
                imdbId = "tt0084787",
                title = "The Thing (La Cosa)",
                origYear = "1951",
                remakeYear = "1982",
                rating = "8.2",
                genre = "Terror, Ciencia Ficción",
                director = "John Carpenter",
                aiAnalysis = "IA: Transforma la amenaza espacial de 1951 en una obra maestra de paranoia psicológica en la Antártida con efectos prácticos revolucionarios de Rob Bottin."
            ),
            RemakeSeed(
                imdbId = "tt5040012",
                title = "Nosferatu",
                origYear = "1922",
                remakeYear = "2024",
                rating = "7.5",
                genre = "Terror, Fantasía",
                director = "Robert Eggers",
                aiAnalysis = "IA: Honra el expresionismo mudo de Murnau (1922) elevando el terror gótico atmosférico, fotografía a luz de vela y folclore europeo auténtico."
            ),
            RemakeSeed(
                imdbId = "tt0407887",
                title = "Los Infiltrados (The Departed)",
                origYear = "2002",
                remakeYear = "2006",
                rating = "8.5",
                genre = "Thriller, Crimen",
                director = "Martin Scorsese",
                aiAnalysis = "IA: Adapta 'Infernal Affairs' (Hong Kong, 2002) al submundo irlandés de Boston con montaje eléctrico de Thelma Schoonmaker, ganando 4 premios Óscar."
            ),
            RemakeSeed(
                imdbId = "tt1016150",
                title = "Sin Novedad en el Frente",
                origYear = "1930",
                remakeYear = "2022",
                rating = "7.8",
                genre = "Drama, Acción",
                director = "Edward Berger",
                aiAnalysis = "IA: Primera adaptación hablada en alemán con inmersión visceral en las trincheras y sonido implacable que actualiza el clásico antibélico de 1930."
            ),
            RemakeSeed(
                imdbId = "tt1403865",
                title = "Temple de Acero (True Grit)",
                origYear = "1969",
                remakeYear = "2010",
                rating = "7.6",
                genre = "Aventura, Drama",
                director = "Joel & Ethan Coen",
                aiAnalysis = "IA: Los hermanos Coen recuperan el humor seco y la crudeza literaria de la novela original con fotografía magistral de Roger Deakins."
            ),
            RemakeSeed(
                imdbId = "tt0240772",
                title = "La Gran Estafa (Ocean's Eleven)",
                origYear = "1960",
                remakeYear = "2001",
                rating = "7.7",
                genre = "Crimen, Thriller",
                director = "Steven Soderbergh",
                aiAnalysis = "IA: Convierte el golpe del Rat Pack de 1960 en el estándar moderno del cine de atracos con ritmo de jazz, química coral y giro maestro."
            ),
            RemakeSeed(
                imdbId = "tt1396484",
                title = "IT (Eso)",
                origYear = "1990",
                remakeYear = "2017",
                rating = "7.3",
                genre = "Terror, Misterio",
                director = "Andy Muschietti",
                aiAnalysis = "IA: Lleva la miniserie de 1990 a los años 80 con escala cinematográfica, gran química del Club de los Perdedores y un Pennywise aterrador."
            ),
            RemakeSeed(
                imdbId = "tt1517451",
                title = "Nace una Estrella",
                origYear = "1937",
                remakeYear = "2018",
                rating = "7.6",
                genre = "Drama, Música, Romance",
                director = "Bradley Cooper",
                aiAnalysis = "IA: Conciertos grabados con sonido 100% en vivo e intimidad emocional que revitalizan la historia clásica de 1937/1954/1976 para una nueva generación."
            )
        )

        return seeds.map { seed ->
            val poster = "https://images.metahub.space/poster/medium/${seed.imdbId}/img"
            val backdrop = "https://images.metahub.space/background/medium/${seed.imdbId}/img"
            val card = VodCatalogCardItem(
                id = seed.imdbId,
                imdbId = seed.imdbId,
                rawCatalogType = "movie",
                mediaType = MediaType.MOVIE,
                title = seed.title,
                posterUrl = poster,
                backdropUrl = backdrop,
                year = seed.remakeYear,
                rating = seed.rating,
                genre = seed.genre,
                synopsis = seed.aiAnalysis.trim(),
                sourceAddonName = "Remakes PRO"
            )
            RemakeSpotlightItem(
                id = seed.imdbId,
                title = seed.title,
                originalYear = seed.origYear,
                remakeYear = seed.remakeYear,
                rating = seed.rating,
                genre = seed.genre,
                posterUrl = poster,
                backdropUrl = backdrop,
                director = seed.director,
                aiComparisonEs = seed.aiAnalysis.trim(),
                vodCard = card
            )
        }
    }

    private fun computeDaysUntil(isoDate: String): Int {
        return runCatching {
            val target = LocalDate.parse(isoDate, DateTimeFormatter.ISO_LOCAL_DATE)
            ChronoUnit.DAYS.between(LocalDate.now(), target).toInt()
        }.getOrDefault(30)
    }

    suspend fun fetchUpcomingReleases(
        client: OkHttpClient,
        tmdbApiKey: String
    ): List<UpcomingReleaseItem> = withContext(Dispatchers.IO) {
        val dynamicList = ArrayList<UpcomingReleaseItem>()

        if (tmdbApiKey.isNotBlank()) {
            runCatching {
                val url = "https://api.themoviedb.org/3/movie/upcoming?api_key=${tmdbApiKey.trim()}&language=es-MX&page=1"
                val req = Request.Builder().url(url).get().build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val root = JSONObject(resp.body?.string().orEmpty())
                        val results = root.optJSONArray("results")
                        if (results != null) {
                            for (i in 0 until minOf(results.length(), 12)) {
                                val obj = results.optJSONObject(i) ?: continue
                                val releaseIso = obj.optString("release_date")
                                if (releaseIso.isBlank()) continue
                                val days = computeDaysUntil(releaseIso)
                                if (days < -7) continue
                                val tmdbId = obj.optInt("id")
                                val title = obj.optString("title").ifBlank { obj.optString("original_title") }
                                val posterPath = obj.optString("poster_path")
                                val backdropPath = obj.optString("backdrop_path")
                                val poster = if (posterPath.isNotBlank()) "https://image.tmdb.org/t/p/w500$posterPath" else ""
                                val backdrop = if (backdropPath.isNotBlank()) "https://image.tmdb.org/t/p/w1280$backdropPath" else poster
                                val synopsis = obj.optString("overview").ifBlank { "Próximo gran estreno cinematográfico." }

                                dynamicList.add(
                                    UpcomingReleaseItem(
                                        id = "tmdb:$tmdbId",
                                        title = title,
                                        releaseDateIso = releaseIso,
                                        releaseDateDisplay = releaseIso,
                                        daysRemaining = days.coerceAtLeast(0),
                                        genre = "Próximo Estreno",
                                        synopsisEs = synopsis,
                                        posterUrl = poster,
                                        backdropUrl = backdrop,
                                        youtubeTrailerId = ""
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (dynamicList.isNotEmpty()) {
            return@withContext dynamicList.sortedBy { it.daysRemaining }
        }

        // Always-available curated Upcoming Blockbusters Slate with dynamic relative release dates & official YouTube trailers
        val baseDate = runCatching { LocalDate.now() }.getOrElse { LocalDate.of(2026, 12, 9) }
        data class UpcomingSeed(
            val imdbId: String,
            val title: String,
            val plusDays: Long,
            val genre: String,
            val synopsis: String,
            val ytTrailerId: String
        )

        val curated = listOf(
            UpcomingSeed(
                imdbId = "tt1757678",
                title = "Avatar: Fire and Ash",
                plusDays = 11,
                genre = "Ciencia Ficción • Aventura Épica",
                synopsis = "James Cameron expande Pandora presentando al Pueblo de la Ceniza en una batalla elemental sin precedentes.",
                ytTrailerId = "d9MyW72ELq0"
            ),
            UpcomingSeed(
                imdbId = "tt19847976",
                title = "Wicked: For Good",
                plusDays = 19,
                genre = "Fantasía • Musical",
                synopsis = "El desenlace épico en la Tierra de Oz donde los destinos de Elphaba y Glinda cambian para siempre.",
                ytTrailerId = "6COmYeLsz4c"
            ),
            UpcomingSeed(
                imdbId = "tt26443597",
                title = "Zootopia 2",
                plusDays = 26,
                genre = "Animación • Familia • Aventura",
                synopsis = "Judy Hopps y Nick Wilde regresan para resolver el misterio más peligroso en la metrópolis animal.",
                ytTrailerId = "jWM0ct-OLsM"
            ),
            UpcomingSeed(
                imdbId = "tt14205554",
                title = "The Batman: Parte II",
                plusDays = 48,
                genre = "Crimen • Thriller • Noir",
                synopsis = "Bruce Wayne se adentra en una conspiración aún más profunda en las sombras de Gotham City.",
                ytTrailerId = "mqqft2x_Aa4"
            ),
            UpcomingSeed(
                imdbId = "tt27995594",
                title = "Project Hail Mary",
                plusDays = 64,
                genre = "Ciencia Ficción • Espacio",
                synopsis = "Un astronauta despierta solo en una nave interestelar con la misión de salvar a la Tierra de la extinción solar.",
                ytTrailerId = "5b5H73yN0qA"
            ),
            UpcomingSeed(
                imdbId = "tt10676052",
                title = "The Fantastic Four: First Steps",
                plusDays = 82,
                genre = "Acción • Ciencia Ficción",
                synopsis = "La Primera Familia de Marvel enfrenta una amenaza cósmica a escala galáctica con estética retro-futurista.",
                ytTrailerId = "pAsmrKyMqaA"
            )
        )

        curated.map { seed ->
            val targetDate = baseDate.plusDays(seed.plusDays)
            val iso = targetDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val poster = "https://images.metahub.space/poster/medium/${seed.imdbId}/img"
            val backdrop = "https://images.metahub.space/background/medium/${seed.imdbId}/img"
            val card = VodCatalogCardItem(
                id = seed.imdbId,
                imdbId = seed.imdbId,
                rawCatalogType = "movie",
                mediaType = MediaType.MOVIE,
                title = seed.title,
                posterUrl = poster,
                backdropUrl = backdrop,
                year = targetDate.year.toString(),
                rating = "Próximo",
                genre = seed.genre,
                synopsis = seed.synopsis,
                sourceAddonName = "Próximo Estreno"
            )
            UpcomingReleaseItem(
                id = seed.imdbId,
                title = seed.title,
                releaseDateIso = iso,
                releaseDateDisplay = iso,
                daysRemaining = seed.plusDays.toInt(),
                genre = seed.genre,
                synopsisEs = seed.synopsis,
                posterUrl = poster,
                backdropUrl = backdrop,
                youtubeTrailerId = seed.ytTrailerId,
                vodCard = card
            )
        }
    }
}
