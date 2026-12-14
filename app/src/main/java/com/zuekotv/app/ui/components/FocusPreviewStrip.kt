package com.zuekotv.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.model.VodCatalogCardItem
import kotlinx.coroutines.delay

/**
 * v1.3.0 — "Franja de Vista Previa Instantánea": after the D-Pad focus rests [FocusPreviewHost.DEBOUNCE_MS] on a
 * poster, a thin strip shows title, year, rating, runtime and 1–2 lines of synopsis from cached metadata.
 *
 * Zero-cost during fast scrolling: cards only write a single snapshot state; the strip itself debounces with a
 * coroutine (`delay(1000)`) and recomposes once, so no heavy trailers / extra decoders are ever created.
 */
@Stable
class FocusPreviewHost {
    var focused: VodCatalogCardItem? by mutableStateOf(null)
        private set

    fun onFocus(item: VodCatalogCardItem) {
        focused = item
    }

    fun onBlur(item: VodCatalogCardItem) {
        if (focused?.effectiveId == item.effectiveId) focused = null
    }

    companion object {
        const val DEBOUNCE_MS = 1_000L
    }
}

/** Null on mobile / when the strip is disabled, so cards skip any work. */
val LocalFocusPreviewHost = staticCompositionLocalOf<FocusPreviewHost?> { null }

/** Called from inside a focusable card's content with its current focus state. */
@Composable
fun ReportFocusPreview(item: VodCatalogCardItem?, isFocused: Boolean) {
    val host = LocalFocusPreviewHost.current ?: return
    if (item == null) return
    DisposableEffect(isFocused, item.effectiveId) {
        if (isFocused) host.onFocus(item)
        onDispose { if (isFocused) host.onBlur(item) }
    }
}

@Composable
fun FocusPreviewStrip(host: FocusPreviewHost, modifier: Modifier = Modifier) {
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    val focused = host.focused
    var shown by remember { mutableStateOf<VodCatalogCardItem?>(null) }
    LaunchedEffect(focused?.effectiveId) {
        shown = null
        if (focused != null) {
            delay(FocusPreviewHost.DEBOUNCE_MS)
            shown = focused
        }
    }
    if (isTv) {
        val item = shown ?: return
        FocusPreviewStripCard(item = item, modifier = modifier)
    } else {
        AnimatedVisibility(
            visible = shown != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = modifier
        ) {
            val item = shown ?: return@AnimatedVisibility
            FocusPreviewStripCard(item = item)
        }
    }
}

@Composable
private fun FocusPreviewStripCard(item: VodCatalogCardItem, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xE6070B18), shape)
            .border(1.dp, Color(0x6638BDF8), shape)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = item.title,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            val meta = buildList {
                if (item.year.isNotBlank()) add(item.year)
                if (item.rating.isNotBlank()) add("★ ${item.rating}")
                if (item.runtime.isNotBlank()) add(item.runtime)
                if (item.genre.isNotBlank()) add(item.genre.split(',').take(2).joinToString(", ") { it.trim() })
            }.joinToString("  •  ")
            if (meta.isNotBlank()) {
                Text(text = meta, color = Color(0xFF38BDF8), fontSize = 11.sp, maxLines = 1, fontWeight = FontWeight.Bold)
            }
        }
        if (item.synopsis.isNotBlank()) {
            Text(
                text = item.synopsis,
                color = Color(0xFFCBD5E1),
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
