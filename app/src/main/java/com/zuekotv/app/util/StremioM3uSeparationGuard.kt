package com.zuekotv.app.util

import com.zuekotv.app.data.model.HeroShowcaseItem
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.TodayForYouPick
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow

/**
 * Strict Source Separation Guard (v1.2.3):
 * Enforces at both Repository and ViewModel levels that NO M3U/M3U8 playlist channels, VOD movies,
 * or M3U series ever leak into Stremio / cinematic screens (Películas PRO, Series, Rankings, Remakes,
 * Estrenos, Por Estrenar, Semana Zueko, "¿Qué ver hoy? (IA)", or Inicio Stremio rows).
 */
object StremioM3uSeparationGuard {

    fun isM3uContaminatedCard(card: VodCatalogCardItem): Boolean {
        val idLower = card.id.trim().lowercase()
        val rawTypeLower = card.rawCatalogType.trim().lowercase()
        val addonLower = card.sourceAddonName.trim().lowercase()
        return card.mediaType == MediaType.LIVE ||
            idLower.startsWith("m3u_") ||
            idLower.startsWith("m3u:") ||
            idLower.startsWith("co_tv_") ||
            idLower.startsWith("latam_tv_") ||
            idLower.startsWith("prem_tv_") ||
            idLower.endsWith(".m3u") ||
            idLower.endsWith(".m3u8") ||
            rawTypeLower.startsWith("m3u") ||
            rawTypeLower.startsWith("iptv") ||
            addonLower == "m3u" ||
            addonLower.contains("tv colombia") ||
            addonLower.contains("tv latina") ||
            addonLower.contains("tv premium") ||
            addonLower.endsWith(".m3u") ||
            addonLower.endsWith(".m3u8") ||
            addonLower.startsWith("lista m3u")
    }

    fun enforcePureStremioCards(cards: List<VodCatalogCardItem>): List<VodCatalogCardItem> {
        if (cards.isEmpty()) return emptyList()
        return cards.filterNot { isM3uContaminatedCard(it) }
    }

    fun enforcePureStremioRows(rows: List<VodCatalogRow>): List<VodCatalogRow> {
        if (rows.isEmpty()) return emptyList()
        return rows.mapNotNull { row ->
            val pureItems = enforcePureStremioCards(row.items)
            if (pureItems.isEmpty()) null else row.copy(items = pureItems)
        }
    }

    fun enforcePureStremioHeroItems(items: List<HeroShowcaseItem>): List<HeroShowcaseItem> {
        if (items.isEmpty()) return emptyList()
        return items.filter { item ->
            item.m3uStreamKey.isBlank() &&
                item.mediaType != MediaType.LIVE &&
                (item.vodCard == null || !isM3uContaminatedCard(item.vodCard))
        }
    }

    fun enforcePureStremioTodayPicks(picks: List<TodayForYouPick>): List<TodayForYouPick> {
        if (picks.isEmpty()) return emptyList()
        return picks.filter { pick ->
            pick.m3uStreamKey.isBlank() &&
                pick.mediaType != MediaType.LIVE &&
                (pick.vodCard == null || !isM3uContaminatedCard(pick.vodCard))
        }
    }
}
