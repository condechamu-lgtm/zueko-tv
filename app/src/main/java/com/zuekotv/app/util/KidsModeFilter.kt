package com.zuekotv.app.util

import com.zuekotv.app.data.live.ColombiaChannel
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import java.security.MessageDigest
import java.util.Locale

/**
 * v1.3.0 — Ultra-light quick profiles: "Principal" and "Niños".
 *
 * Kids mode filters adult / horror content from catalogs and hides unsuitable channels (pure, O(n), no network).
 * The optional exit PIN is stored only as a salted SHA-256 hash.
 */
object KidsModeFilter {

    const val PROFILE_MAIN = "MAIN"
    const val PROFILE_KIDS = "KIDS"

    private val BLOCKED_GENRE_REGEX = Regex(
        """(?i)\b(horror|terror|adult|adultos|xxx|erotic\w*|erótic\w*|porn\w*|hentai|gore|slasher|sexo|sex)\b"""
    )
    private val BLOCKED_TITLE_REGEX = Regex(
        """(?i)(\bxxx\b|\+\s?18\b|\b18\s?\+|\bporn\w*|\bhentai\b|\berotic\w*|\beróti\w*|\bplayboy\b)"""
    )
    private val BLOCKED_CHANNEL_REGEX = Regex(
        """(?i)(\badult\w*|\bxxx\b|\+\s?18\b|\b18\s?\+|\bplayboy\b|\bvenus\b|\bhot\b|\berotic\w*|\beróti\w*|\bporn\w*|\bsex\w*|\bhustler\b|\bbrazzers\b|\bpenthouse\b)"""
    )

    fun isKids(profileId: String): Boolean = profileId == PROFILE_KIDS

    fun isVodAllowed(item: VodCatalogCardItem): Boolean =
        !BLOCKED_GENRE_REGEX.containsMatchIn(item.genre) &&
            !BLOCKED_TITLE_REGEX.containsMatchIn(item.title)

    fun isChannelAllowed(name: String, category: String): Boolean =
        !BLOCKED_CHANNEL_REGEX.containsMatchIn(name) && !BLOCKED_CHANNEL_REGEX.containsMatchIn(category)

    fun filterVod(items: List<VodCatalogCardItem>, kids: Boolean): List<VodCatalogCardItem> =
        if (!kids) items else items.filter { isVodAllowed(it) }

    fun filterRows(rows: List<VodCatalogRow>, kids: Boolean): List<VodCatalogRow> =
        if (!kids) rows else rows.map { row -> row.copy(items = row.items.filter { isVodAllowed(it) }) }
            .filter { it.items.isNotEmpty() }

    fun filterMediaItems(items: List<MediaItemEntity>, kids: Boolean): List<MediaItemEntity> =
        if (!kids) items else items.filter { isChannelAllowed(it.title, it.category) }

    fun filterColombia(channels: List<ColombiaChannel>, kids: Boolean): List<ColombiaChannel> =
        if (!kids) channels else channels.filter { isChannelAllowed(it.name, it.folder.label) }

    fun filterMultiBlock(
        channels: List<com.zuekotv.app.data.live.MultiBlockChannel>,
        kids: Boolean
    ): List<com.zuekotv.app.data.live.MultiBlockChannel> =
        if (!kids) channels else channels.filter { isChannelAllowed(it.name, it.groupTitle) }

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(("zueko-kids::" + pin.trim()).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(Locale.ROOT, it) }
    }

    /** No PIN configured → exit is free. Otherwise the typed PIN must match the stored hash. */
    fun verifyPin(input: String, storedHash: String): Boolean =
        storedHash.isBlank() || hashPin(input) == storedHash

    fun isValidPin(pin: String): Boolean = pin.length in 4..6 && pin.all { it.isDigit() }
}
