package com.zuekotv.app.ui.screens

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.model.AddonCatalogSpec
import com.zuekotv.app.data.model.AiSemanticTitleSuggestion
import com.zuekotv.app.data.model.AiWhatIsItAboutInfo
import com.zuekotv.app.data.model.LowStorageTorrentPrompt
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoSpaceDark
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import kotlinx.coroutines.delay

/**
 * Dedicated Stremio-style Add-on Hub screen:
 * Displays all browseable catalogs of an installed add-on, category/genre filter chips (`extra.options`),
 * and automatic infinite pagination (`skip`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddonHubScreenModal(
    addon: VodAddonEntity,
    catalogSpecs: List<AddonCatalogSpec>,
    selectedSpec: AddonCatalogSpec?,
    selectedFilterOption: String,
    items: List<VodCatalogCardItem>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    canLoadMore: Boolean,
    onSelectSpec: (AddonCatalogSpec) -> Unit,
    onSelectFilterOption: (String) -> Unit,
    onLoadMore: () -> Unit,
    onOpenItem: (VodCatalogCardItem) -> Unit,
    onConfigureAddon: (VodAddonEntity) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val isTv = LocalIsTvDevice.current
    val dynAccent = LocalDynamicAccentColor.current
    val gridState = rememberLazyGridState()
    val backFocusRequester = remember { FocusRequester() }

    LaunchedEffect(addon.id) {
        if (isTv) {
            delay(70L)
            runCatching { backFocusRequester.requestFocus() }
        }
    }

    val shouldTriggerPagination by remember {
        derivedStateOf {
            val layoutInfo = gridState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total >= 12 && lastVisible >= total - 6
        }
    }

    LaunchedEffect(shouldTriggerPagination, canLoadMore, isLoading, isLoadingMore) {
        if (shouldTriggerPagination && canLoadMore && !isLoading && !isLoadingMore) {
            onLoadMore()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZuekoSpaceDark.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar: Back + Add-on Brand + Configure Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassButton(
                        text = "Volver",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(backFocusRequester)
                    )
                    MediaArtwork(
                        imageUrl = addon.logoUrl,
                        title = addon.name,
                        maxWidthPx = 120,
                        maxHeightPx = 120,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = addon.name,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (addon.description.isNotBlank()) {
                            Text(
                                text = addon.description,
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                GlassButton(
                    text = "Configurar",
                    icon = ZuekoIcons.TuneConfig,
                    accent = addon.supportsConfigure || addon.configurationRequired,
                    onClick = { onConfigureAddon(addon) }
                )
            }

            // Catalog Switcher Chips
            if (catalogSpecs.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(catalogSpecs, key = { "${it.rawType}_${it.id}" }) { spec ->
                        val label = "${spec.name} (${spec.rawType})"
                        GlassFilterChip(
                            label = label,
                            selected = selectedSpec?.id == spec.id && selectedSpec.rawType == spec.rawType,
                            onClick = { onSelectSpec(spec) }
                        )
                    }
                }
            }

            // Extra Genre / Category / Sort Option Chips
            val filterOptions = selectedSpec?.filterOptions.orEmpty()
            if (filterOptions.isNotEmpty()) {
                val requiresValue = selectedSpec?.defaultExtraVal?.isNotBlank() == true
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    if (!requiresValue) {
                        item {
                            GlassFilterChip(
                                label = "Todo",
                                selected = selectedFilterOption.isBlank(),
                                onClick = { onSelectFilterOption("") }
                            )
                        }
                    }
                    items(filterOptions, key = { it }) { opt ->
                        val effectiveSelected = if (selectedFilterOption.isBlank() && requiresValue) {
                            selectedSpec?.defaultExtraVal == opt
                        } else {
                            selectedFilterOption == opt
                        }
                        GlassFilterChip(
                            label = opt,
                            selected = effectiveSelected,
                            onClick = { onSelectFilterOption(opt) }
                        )
                    }
                }
            }

            // Content Grid + Infinite Skip Loader
            when {
                isLoading && items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(26.dp))
                            Text("Cargando catálogo de ${addon.name}...", color = Color.White, fontSize = 14.sp)
                        }
                    }
                }

                items.isEmpty() -> {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (addon.configurationRequired) {
                                    "Este add-on requiere configuración inicial antes de mostrar títulos."
                                } else {
                                    "Este catálogo no devolvió elementos para el filtro seleccionado."
                                },
                                color = ZuekoTextSecondary,
                                fontSize = 14.sp
                            )
                            GlassButton(
                                text = "Configurar ${addon.name}",
                                icon = ZuekoIcons.TuneConfig,
                                accent = true,
                                onClick = { onConfigureAddon(addon) }
                            )
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = if (isTv) 158.dp else 140.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items, key = { "${it.rawCatalogType}_${it.primaryMetaId}" }) { item ->
                            AddonHubPosterCard(
                                item = item,
                                isTv = isTv,
                                onClick = { onOpenItem(item) }
                            )
                        }

                        if (canLoadMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLoadingMore) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = dynAccent,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text("Cargando más títulos...", color = ZuekoTextSecondary, fontSize = 13.sp)
                                        }
                                    } else {
                                        GlassButton(
                                            text = "Cargar más títulos",
                                            icon = Icons.Default.Refresh,
                                            onClick = onLoadMore
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddonHubPosterCard(
    item: VodCatalogCardItem,
    isTv: Boolean,
    onClick: () -> Unit
) {
    val badge = item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
        ?: item.year.takeIf { it.isNotBlank() }

    GlassFocusableCard(onClick = onClick) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTv) 218.dp else 198.dp)
            ) {
                MediaArtwork(
                    imageUrl = item.posterUrl,
                    title = item.title,
                    maxWidthPx = 300,
                    maxHeightPx = 450,
                    modifier = Modifier.fillMaxSize()
                )
                if (!badge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            color = ZuekoAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.genre.ifBlank { item.rawCatalogType.ifBlank { item.mediaType.label } },
                    color = ZuekoTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Add-on `/configure` Dialog:
 * - Mobile/Tablet: Embedded WebView auto-intercepting `stremio://...` and `.../manifest.json` links.
 * - Google TV: Liquid Glass QR Dialog to configure on phone and push straight to TV (plus local WebView option).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AddonConfigureDialog(
    addon: VodAddonEntity,
    configureUrl: String,
    tvBridgeUrl: String,
    tvQrBitmap: Bitmap?,
    onInterceptedManifest: (addonId: Long, newManifestUrl: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isTv = LocalIsTvDevice.current
    val dynAccent = LocalDynamicAccentColor.current
    var forceWebViewOnTv by remember { mutableStateOf(false) }
    var manualPasteUrl by remember { mutableStateOf("") }

    val showWebView = !isTv || forceWebViewOnTv

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = !showWebView)
    ) {
        if (!showWebView) {
            GlassPanel(
                extraOpacityBoost = 0.64f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Configurar ${addon.name}",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Escanea este QR con tu celular para abrir el configurador oficial del add-on y enviarlo actualizado directo a tu Google TV.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))

                    if (tvQrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(204.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = tvQrBitmap.asImageBitmap(),
                                contentDescription = "QR Configurar Add-on",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        CircularProgressIndicator(color = dynAccent)
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tvBridgeUrl.ifBlank { configureUrl },
                        color = dynAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Abrir WebView local en TV",
                            icon = ZuekoIcons.TuneConfig,
                            onClick = { forceWebViewOnTv = true }
                        )
                        GlassButton(
                            text = "Cerrar",
                            accent = true,
                            onClick = onDismiss
                        )
                    }
                }
            }
        } else {
            GlassPanel(
                extraOpacityBoost = 0.68f,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 18.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Configurar: ${addon.name}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Al pulsar 'Install / Instalar' se actualizará automáticamente en ZUEKO TV",
                                color = dynAccent,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        GlassIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            onClick = onDismiss
                        )
                    }

                    var webViewRef by remember { mutableStateOf<WebView?>(null) }
                    DisposableEffect(Unit) {
                        onDispose {
                            runCatching {
                                webViewRef?.stopLoading()
                                webViewRef?.destroy()
                            }
                        }
                    }

                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewRef = this
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadsImagesAutomatically = true
                                setBackgroundColor(android.graphics.Color.parseColor("#080D1E"))
                                webViewClient = object : WebViewClient() {
                                    private fun interceptCandidate(url: String): Boolean {
                                        val u = url.trim()
                                        val isStremioScheme = u.startsWith("stremio://", ignoreCase = true)
                                        val cleanNoQuery = u.substringBefore('?')
                                        val isManifestLink = cleanNoQuery.endsWith("/manifest.json", ignoreCase = true) &&
                                            !u.equals(addon.manifestUrl, ignoreCase = true)
                                        if (isStremioScheme || isManifestLink) {
                                            onInterceptedManifest(addon.id, u)
                                            return true
                                        }
                                        return false
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val target = request?.url?.toString().orEmpty()
                                        return interceptCandidate(target)
                                    }

                                    @Deprecated("Fallback for older WebView")
                                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                        return interceptCandidate(url.orEmpty())
                                    }
                                }
                                loadUrl(configureUrl)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    )

                    // Quick Paste / Clipboard Fallback Bar (for add-on pages that copy URL to clipboard)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = manualPasteUrl,
                            onValueChange = { manualPasteUrl = it },
                            placeholder = {
                                Text("¿Se copió el enlace? Pégalo o usa 'Pegar y aplicar'", color = ZuekoTextMuted, fontSize = 12.sp)
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = dynAccent,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        GlassButton(
                            text = if (manualPasteUrl.isNotBlank()) "Aplicar" else "Pegar y aplicar",
                            accent = true,
                            onClick = {
                                val candidate = manualPasteUrl.trim().ifBlank {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cb?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                                }
                                if (candidate.isNotBlank()) {
                                    onInterceptedManifest(addon.id, candidate)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact Liquid Glass Voice Dictation Overlay (Groq Whisper `whisper-large-v3-turbo`).
 */
@Composable
fun VoiceDictationOverlayDialog(
    isTranscribing: Boolean,
    amplitude: Float,
    elapsedSeconds: Int,
    onStopAndSearch: () -> Unit,
    onCancel: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current
    val stopFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isTranscribing) {
        if (!isTranscribing) {
            delay(60L)
            runCatching { stopFocusRequester.requestFocus() }
        }
    }

    Dialog(onDismissRequest = { if (!isTranscribing) onCancel() }) {
        GlassPanel(
            extraOpacityBoost = 0.66f,
            modifier = Modifier.width(360.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(dynAccent.copy(alpha = 0.22f))
                        .border(2.dp, dynAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isTranscribing) {
                        CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(30.dp), strokeWidth = 2.6.dp)
                    } else {
                        Icon(
                            imageVector = ZuekoIcons.Microphone,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Text(
                    text = if (isTranscribing) "Transcribiendo con Groq Whisper..." else "Escuchando tu voz...",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )

                if (!isTranscribing) {
                    Text(
                        text = "Di un título o describe qué quieres ver (${elapsedSeconds}s / 15s)",
                        color = ZuekoTextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )

                    // Animated 5-bar live voice waveform
                    val factors = listOf(0.45f, 0.80f, 1.0f, 0.75f, 0.50f)
                    Row(
                        modifier = Modifier.height(38.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        factors.forEach { f ->
                            val animH by animateFloatAsState(
                                targetValue = (8f + 28f * (amplitude * f).coerceIn(0.08f, 1f)),
                                animationSpec = tween(110),
                                label = "wave_bar"
                            )
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(animH.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(dynAccent)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Detener y buscar",
                            icon = Icons.Default.Search,
                            accent = true,
                            modifier = Modifier.focusRequester(stopFocusRequester),
                            onClick = onStopAndSearch
                        )
                        GlassButton(
                            text = "Cancelar",
                            onClick = onCancel
                        )
                    }
                } else {
                    Text(
                        text = "Convirtiendo voz a búsqueda inteligente...",
                        color = dynAccent,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

/**
 * "¿De qué trata? (IA)" Spoiler-Free Premise + Tone Tags + 3 Clickable Similar Titles Dialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatIsItAboutAiDialog(
    info: AiWhatIsItAboutInfo?,
    isLoading: Boolean,
    errorText: String,
    onSelectSimilarTitle: (AiSemanticTitleSuggestion) -> Unit,
    onDismiss: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.65f, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(ZuekoIcons.Sparkles, contentDescription = null, tint = dynAccent, modifier = Modifier.size(20.dp))
                    Text(
                        text = "¿De qué trata? (Sin spoilers)",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                }

                when {
                    isLoading -> {
                        Row(
                            modifier = Modifier.padding(vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(24.dp))
                            Text("Analizando tono y premisa con Groq AI...", color = ZuekoTextSecondary, fontSize = 13.sp)
                        }
                    }

                    errorText.isNotBlank() -> {
                        Text(errorText, color = ZuekoAmber, fontSize = 13.sp)
                    }

                    info != null -> {
                        Text(
                            text = info.premise,
                            color = Color.White,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )

                        if (info.toneTags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                info.toneTags.forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(ZuekoViolet.copy(alpha = 0.26f))
                                            .border(1.dp, ZuekoViolet.copy(alpha = 0.65f), RoundedCornerShape(50))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(tag, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (info.similarTitles.isNotEmpty()) {
                            Text(
                                text = "Títulos similares recomendados (pulsa para abrir):",
                                color = dynAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                info.similarTitles.forEach { sim ->
                                    GlassFocusableCard(
                                        onClick = { onSelectSimilarTitle(sim) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${sim.title} ${if (sim.year.isNotBlank()) "(${sim.year})" else ""}".trim(),
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                if (sim.reason.isNotBlank()) {
                                                    Text(
                                                        text = sim.reason,
                                                        color = ZuekoTextSecondary,
                                                        fontSize = 11.sp,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = dynAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                GlassButton(
                    text = "Cerrar",
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

/**
 * Friendly AI Error Explainer Dialog ("Explicar con IA").
 */
@Composable
fun AiExplanationDialog(
    title: String,
    explanation: String,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.65f, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(ZuekoIcons.Sparkles, contentDescription = null, tint = dynAccent, modifier = Modifier.size(20.dp))
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                }
                if (isLoading) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(22.dp))
                        Text("Diagnosticando causa y solución...", color = ZuekoTextSecondary, fontSize = 13.sp)
                    }
                } else {
                    Text(
                        text = explanation,
                        color = Color.White,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
                GlassButton(
                    text = "Entendido",
                    accent = true,
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

/**
 * Storage Guard Warning Dialog before starting a Torrent when Google TV free disk space < 500 MB.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LowStorageTorrentWarningDialog(
    prompt: LowStorageTorrentPrompt,
    onSwitchToDirectHttp: () -> Unit,
    onProceedAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.65f, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "⚠ Poco espacio libre en tu dispositivo (${prompt.freeDiskMb} MB)",
                    color = ZuekoAmber,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    text = "ZUEKO TV limpió cachés antiguos automáticamente, pero quedan menos de 500 MB libres. Un stream Torrent P2P requiere espacio temporal en caché y podría detenerse si el almacenamiento llega a 0 MB.",
                    color = ZuekoTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (prompt.directAlternative != null) {
                        GlassButton(
                            text = "Usar fuente directa HTTP (0 MB disco)",
                            icon = Icons.Default.PlayArrow,
                            accent = true,
                            onClick = onSwitchToDirectHttp
                        )
                    }
                    GlassButton(
                        text = "Reproducir Torrent igualmente",
                        accent = prompt.directAlternative == null,
                        onClick = onProceedAnyway
                    )
                    GlassButton(
                        text = "Cancelar",
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}
