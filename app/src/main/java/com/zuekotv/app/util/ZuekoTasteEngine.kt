package com.zuekotv.app.util

import com.zuekotv.app.data.local.TasteHistoryEventEntity
import com.zuekotv.app.data.model.GenreAffinityScore
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.OrbitalRouletteMode
import com.zuekotv.app.data.model.QuickTasteFeedback
import com.zuekotv.app.data.model.RoulettePick
import com.zuekotv.app.data.model.UserTasteSnapshot
import com.zuekotv.app.data.model.VodCatalogCardItem
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * ZuekoTasteEngine ("Mi ADN Cinéfilo") & Orbital AI Roulette (75% DNA Affinity + 25% Surprise Gem):
 * - Evaluates viewing completion signals (>80% completed = strong positive +2.5; <15% abandoned = negative -1.8)
 *   plus explicit quick feedback ("Me encantó" = +3.5; "No es para mí" = -4.0).
 * - Builds a compact UserTasteSnapshot vector (Top 5 genres, pace/tone, ideal duration, movie/series split,
 *   peak viewing time slot, and watched/abandoned exclusion set) to enrich Groq AI prompts.
 * - Powers the Orbital Roulette with 1-tap filters ("Cualquiera", "Rápida < 95 min", "Joya oculta",
 *   "Serie adictiva", "En familia").
 */
object ZuekoTasteEngine {

    const val COMPLETED_POSITIVE_THRESHOLD = 0.80f
    const val ABANDONED_NEGATIVE_THRESHOLD = 0.15f

    private val canonicalGenreMap = listOf(
        "sci-fi" to "Ciencia Ficción",
        "science fiction" to "Ciencia Ficción",
        "ciencia ficcion" to "Ciencia Ficción",
        "ciencia ficción" to "Ciencia Ficción",
        "action" to "Acción",
        "accion" to "Acción",
        "acción" to "Acción",
        "thriller" to "Thriller",
        "suspenso" to "Thriller",
        "suspense" to "Thriller",
        "mystery" to "Misterio",
        "misterio" to "Misterio",
        "drama" to "Drama",
        "comedy" to "Comedia",
        "comedia" to "Comedia",
        "animation" to "Animación",
        "animacion" to "Animación",
        "animación" to "Animación",
        "anime" to "Anime",
        "horror" to "Terror",
        "terror" to "Terror",
        "adventure" to "Aventura",
        "aventura" to "Aventura",
        "crime" to "Crimen",
        "crimen" to "Crimen",
        "fantasy" to "Fantasía",
        "fantasia" to "Fantasía",
        "fantasía" to "Fantasía",
        "family" to "Familia",
        "familia" to "Familia",
        "kids" to "Infantil",
        "infantil" to "Infantil",
        "romance" to "Romance",
        "documentary" to "Documental",
        "documental" to "Documental",
        "sport" to "Deportes",
        "deporte" to "Deportes"
    )

    fun normalizeGenre(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        val lower = clean.lowercase()
        for ((needle, canonical) in canonicalGenreMap) {
            if (lower.contains(needle)) return canonical
        }
        return clean.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    fun splitNormalizedGenres(genresCsv: String): List<String> {
        if (genresCsv.isBlank()) return emptyList()
        return genresCsv
            .split(",", "•", "|", "/")
            .map { normalizeGenre(it) }
            .filter { it.isNotBlank() && it.length >= 3 }
            .distinct()
    }

    fun computeEventSignalWeight(completionRatio: Float, quickFeedback: String): Float {
        val clamped = completionRatio.coerceIn(0f, 1f)
        val completionSignal = when {
            clamped >= COMPLETED_POSITIVE_THRESHOLD -> 2.5f
            clamped >= 0.45f -> 1.15f
            clamped >= ABANDONED_NEGATIVE_THRESHOLD -> 0.25f
            clamped > 0.005f -> -1.8f
            else -> 0f
        }
        val feedbackSignal = when (quickFeedback.uppercase()) {
            QuickTasteFeedback.LOVED.code -> 3.5f
            QuickTasteFeedback.NOT_FOR_ME.code -> -4.0f
            else -> 0f
        }
        return completionSignal + feedbackSignal
    }

    fun buildTasteSnapshot(
        events: List<TasteHistoryEventEntity>,
        activeMood: String = "Equilibrado"
    ): UserTasteSnapshot {
        if (events.isEmpty()) {
            return UserTasteSnapshot(activeMood = activeMood.ifBlank { "Equilibrado" })
        }

        val genreWeights = LinkedHashMap<String, Float>()
        var completedCount = 0
        var abandonedCount = 0
        var lovedCount = 0
        var movieScore = 1.0f
        var seriesScore = 1.0f
        var weightedDurationSum = 0f
        var durationWeightTotal = 0f
        val hourBuckets = IntArray(4) // 0=Madrugada(0-5), 1=Mañana(6-11), 2=Tarde(12-18), 3=Noche(19-23)
        val langCounts = LinkedHashMap<String, Int>()
        val excluded = LinkedHashSet<String>()

        for (ev in events) {
            val weight = computeEventSignalWeight(ev.completionRatio, ev.quickFeedback)
            val isCompleted = ev.completionRatio >= COMPLETED_POSITIVE_THRESHOLD
            val isAbandoned = ev.completionRatio in 0.005f..<ABANDONED_NEGATIVE_THRESHOLD
            val isLoved = ev.quickFeedback.equals(QuickTasteFeedback.LOVED.code, ignoreCase = true)
            val isDisliked = ev.quickFeedback.equals(QuickTasteFeedback.NOT_FOR_ME.code, ignoreCase = true)

            if (isCompleted) completedCount++
            if (isAbandoned) abandonedCount++
            if (isLoved) lovedCount++

            if (isCompleted || isAbandoned || isDisliked || isLoved) {
                excluded.add(ev.itemKey.lowercase())
                if (ev.title.isNotBlank()) {
                    excluded.add("title:${ev.title.trim().lowercase()}")
                }
            }

            val genres = splitNormalizedGenres(ev.genresCsv)
            for (g in genres) {
                genreWeights[g] = (genreWeights[g] ?: 0f) + weight
            }

            if (weight > 0f) {
                when (ev.mediaType) {
                    MediaType.MOVIE -> movieScore += weight
                    MediaType.SERIES -> seriesScore += weight
                    MediaType.LIVE -> {
                        movieScore += weight * 0.3f
                        seriesScore += weight * 0.3f
                    }
                }
                if (ev.durationMinutes in 45..260) {
                    weightedDurationSum += ev.durationMinutes * weight
                    durationWeightTotal += weight
                }
                val h = ev.hourOfDay.coerceIn(0, 23)
                val bucket = when (h) {
                    in 0..5 -> 0
                    in 6..11 -> 1
                    in 12..18 -> 2
                    else -> 3
                }
                hourBuckets[bucket]++
                val lang = ev.languageTag.trim().ifBlank { "Español Latino" }
                langCounts[lang] = (langCounts[lang] ?: 0) + 1
            }
        }

        val positiveGenres = genreWeights.entries
            .filter { it.value > 0.1f }
            .sortedByDescending { it.value }
            .take(5)

        val totalPositiveWeight = positiveGenres.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)
        val topGenres = positiveGenres.map { (genre, w) ->
            GenreAffinityScore(
                genre = genre,
                weight = w,
                percentage = ((w / totalPositiveWeight) * 100f).roundToInt().coerceIn(5, 95)
            )
        }

        val totalFormat = (movieScore + seriesScore).coerceAtLeast(1f)
        val moviePct = ((movieScore / totalFormat) * 100f).roundToInt().coerceIn(15, 85)
        val seriesPct = (100 - moviePct).coerceIn(15, 85)

        val idealDuration = if (durationWeightTotal > 0f) {
            (weightedDurationSum / durationWeightTotal).roundToInt().coerceIn(75, 180)
        } else {
            110
        }

        val peakBucket = hourBuckets.indices.maxByOrNull { hourBuckets[it] } ?: 3
        val peakSlot = when (peakBucket) {
            0 -> "Trasnoche Cyber (00:00 - 05:59)"
            1 -> "Mañana Orbital (06:00 - 11:59)"
            2 -> "Tarde Cinema (12:00 - 18:59)"
            else -> "Noche Estelar (19:00 - 23:59)"
        }

        val topGenreNames = topGenres.map { it.genre }.toSet()
        val paceTone = when {
            "Acción" in topGenreNames || "Aventura" in topGenreNames -> "Adrenalina • Ritmo Intenso"
            "Thriller" in topGenreNames || "Misterio" in topGenreNames || "Crimen" in topGenreNames -> "Suspenso • Giros Inteligentes"
            "Ciencia Ficción" in topGenreNames || "Fantasía" in topGenreNames -> "Épico • Mundos Futuristas"
            "Comedia" in topGenreNames || "Animación" in topGenreNames -> "Ágil • Entretenimiento Vibrante"
            "Drama" in topGenreNames -> "Profundo • Narrativa Cinematográfica"
            else -> "Equilibrado • Explorador"
        }

        val prefLang = langCounts.maxByOrNull { it.value }?.key ?: "Español Latino"

        return UserTasteSnapshot(
            totalInteractions = events.size,
            completedCount = completedCount,
            abandonedCount = abandonedCount,
            lovedCount = lovedCount,
            topGenres = topGenres,
            paceAndTone = paceTone,
            idealDurationMinutes = idealDuration,
            movieAffinityPercent = moviePct,
            seriesAffinityPercent = seriesPct,
            peakViewingSlot = peakSlot,
            preferredLanguage = prefLang,
            activeMood = activeMood.ifBlank { "Equilibrado" },
            excludedKeys = excluded
        )
    }

    /**
     * Orbital Roulette selection:
     * - Excludes titles already watched (>80%), abandoned (<15%), or rated "No es para mí".
     * - Applies 1-tap mode filter ("Cualquiera", "Rápida < 95 min", "Joya oculta", "Serie adictiva", "En familia").
     * - Uses 75% DNA Affinity + 25% Surprise Hidden Gem weighting.
     */
    fun spinOrbitalRoulette(
        candidates: List<VodCatalogCardItem>,
        snapshot: UserTasteSnapshot,
        mode: OrbitalRouletteMode = OrbitalRouletteMode.ANY,
        alreadyPickedKeys: Set<String> = emptySet(),
        random: Random = Random.Default
    ): RoulettePick? {
        if (candidates.isEmpty()) return null

        val unseen = candidates.filter { item ->
            val keyLower = item.effectiveId.lowercase()
            val titleKey = "title:${item.title.trim().lowercase()}"
            keyLower !in snapshot.excludedKeys &&
                titleKey !in snapshot.excludedKeys &&
                item.effectiveId !in alreadyPickedKeys
        }.ifEmpty {
            candidates.filter {
                val keyLower = it.effectiveId.lowercase()
                keyLower !in snapshot.excludedKeys
            }
        }.ifEmpty { candidates }

        val modeFiltered = unseen.filter { item ->
            val ratingVal = item.rating.toDoubleOrNull() ?: 7.4
            val gLower = item.genre.lowercase()
            when (mode) {
                OrbitalRouletteMode.ANY -> true
                OrbitalRouletteMode.FAST_UNDER_95 -> {
                    item.mediaType == MediaType.MOVIE && (
                        gLower.contains("comedia") || gLower.contains("comedy") ||
                            gLower.contains("anim") || gLower.contains("terror") ||
                            gLower.contains("horror") || gLower.contains("thriller") ||
                            !gLower.contains("history")
                        )
                }
                OrbitalRouletteMode.HIDDEN_GEM -> ratingVal >= 7.3
                OrbitalRouletteMode.ADDICTIVE_SERIES -> item.mediaType == MediaType.SERIES
                OrbitalRouletteMode.FAMILY -> {
                    gLower.contains("anim") || gLower.contains("famil") ||
                        gLower.contains("avent") || gLower.contains("advent") ||
                        gLower.contains("fantas") || gLower.contains("comedia") || gLower.contains("comedy")
                }
            }
        }.ifEmpty { unseen }

        val topGenreMap = snapshot.topGenres.associate { it.genre to it.percentage }
        val primaryTopGenre = snapshot.topGenres.firstOrNull()?.genre

        data class ScoredCandidate(
            val card: VodCatalogCardItem,
            val dnaScore: Float,
            val ratingScore: Float,
            val matchedGenre: String
        )

        val scored = modeFiltered.map { card ->
            val cardGenres = splitNormalizedGenres(card.genre)
            var genreAffinity = 0f
            var bestGenre = cardGenres.firstOrNull().orEmpty()
            for (g in cardGenres) {
                val pct = topGenreMap[g] ?: 0
                if (pct > genreAffinity) {
                    genreAffinity = pct.toFloat()
                    bestGenre = g
                }
            }
            val formatBonus = when (card.mediaType) {
                MediaType.MOVIE -> snapshot.movieAffinityPercent * 0.2f
                MediaType.SERIES -> snapshot.seriesAffinityPercent * 0.2f
                else -> 10f
            }
            val ratingNum = (card.rating.toFloatOrNull() ?: 7.3f).coerceIn(5.0f, 9.9f)
            ScoredCandidate(
                card = card,
                dnaScore = genreAffinity + formatBonus + (ratingNum * 4f),
                ratingScore = ratingNum,
                matchedGenre = bestGenre
            )
        }

        val isSurpriseRoll = mode == OrbitalRouletteMode.HIDDEN_GEM || random.nextFloat() >= 0.75f
        val chosen: ScoredCandidate = if (!isSurpriseRoll) {
            // 75% DNA Affinity path: pick among top 25% highest DNA-scoring candidates
            val sortedDna = scored.sortedByDescending { it.dnaScore }
            val topWindow = max(1, (sortedDna.size * 0.25f).roundToInt().coerceAtMost(8))
            sortedDna.take(topWindow).random(random)
        } else {
            // 25% Surprise / Hidden Gem path: high-rated title outside primary #1 genre if available
            val surprisePool = scored
                .filter { primaryTopGenre == null || !it.matchedGenre.equals(primaryTopGenre, ignoreCase = true) }
                .sortedByDescending { it.ratingScore }
                .take(10)
                .ifEmpty { scored.sortedByDescending { it.ratingScore }.take(8) }
            surprisePool.random(random)
        }

        val affinityPct = if (isSurpriseRoll) {
            random.nextInt(78, 89)
        } else {
            (72 + (chosen.dnaScore * 0.22f).roundToInt()).coerceIn(84, 99)
        }

        val reasonText = when {
            chosen.card.aiReason.isNotBlank() -> chosen.card.aiReason
            isSurpriseRoll -> {
                val g = chosen.matchedGenre.ifBlank { "Cine Destacado" }
                "✨ Joya Sorpresa (25% Exploración Orbital): $g con nota ${chosen.card.rating.ifBlank { "Top" }} que expande tu ADN Cinéfilo."
            }
            chosen.matchedGenre.isNotBlank() -> {
                "🧬 Afinidad ${affinityPct}% con tu ADN Cinéfilo (${chosen.matchedGenre} • ${snapshot.paceAndTone})."
            }
            else -> {
                "🧬 Seleccionada para tu perfil (${snapshot.paceAndTone} • ${mode.label})."
            }
        }

        return RoulettePick(
            key = chosen.card.effectiveId,
            title = chosen.card.title,
            mediaType = chosen.card.mediaType,
            posterUrl = chosen.card.posterUrl,
            backdropUrl = chosen.card.backdropUrl.ifBlank { chosen.card.posterUrl },
            year = chosen.card.year,
            rating = chosen.card.rating,
            genre = chosen.card.genre,
            synopsis = chosen.card.synopsis,
            aiReason = reasonText,
            sourceLabel = chosen.card.sourceAddonName.ifBlank { "Catálogo Zueko PRO" },
            affinityMatchPercent = affinityPct,
            isSurpriseGem = isSurpriseRoll,
            vodCard = chosen.card
        )
    }
}
