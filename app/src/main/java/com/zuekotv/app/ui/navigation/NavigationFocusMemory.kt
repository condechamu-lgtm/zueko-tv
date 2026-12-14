package com.zuekotv.app.ui.navigation

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zuekotv.app.data.model.CineProSubTab
import com.zuekotv.app.data.model.M3uExclusiveSubFilter
import com.zuekotv.app.ui.screens.M3uFolderGroupingEngine
import com.zuekotv.app.ui.viewmodel.AppDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Exact scroll offset snapshot `(firstVisibleItemIndex, firstVisibleItemScrollOffset)`
 * preserved across fullscreen video playback unmounts, detail modals, and M3U series sub-views.
 */
data class ScrollPositionSnapshot(
    val firstVisibleItemIndex: Int = 0,
    val firstVisibleItemScrollOffset: Int = 0
)

/**
 * Exact D-Pad focus target recorded before opening any movie, series, episode, or live channel.
 */
data class FocusTargetRecord(
    val screenKey: String,
    val rowKey: String,
    val itemId: String,
    val itemIndex: Int = -1,
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * Canonical screen keys for D-Pad focus & scroll restoration across Inicio, Stremio, and Listas M3U.
 */
object NavigationScreenKeys {
    const val HOME = "screen_home"
    const val MOVIES_CLEAN = "screen_movies_clean"
    const val M3U_MULTIBLOCK_HUB = "screen_m3u_multiblock_hub"
    const val M3U_COLOMBIA_LEGACY = "screen_m3u_colombia_legacy"

    fun cinePro(subTab: CineProSubTab): String = "screen_cine_pro_${subTab.name}"

    fun m3uAddedList(subFilter: M3uExclusiveSubFilter, inDeadFolder: Boolean = false): String {
        return if (inDeadFolder && subFilter == M3uExclusiveSubFilter.LIVE_TV) {
            "screen_m3u_added_LIVE_TV_DEAD"
        } else {
            "screen_m3u_added_${subFilter.name}"
        }
    }

    fun m3uSeriesEpisodes(seriesName: String): String =
        "screen_m3u_series_episodes_${seriesName.trim().lowercase()}"

    fun addonHub(addonId: Long): String = "screen_addon_hub_$addonId"

    fun resolveActiveBaseScreenKey(
        destination: AppDestination,
        cineProSubTab: CineProSubTab,
        m3uSubFilter: M3uExclusiveSubFilter,
        viewingDeadFolder: Boolean,
        hideDefaultPublicIptvRows: Boolean,
        activeM3uSeriesName: String? = null,
        activeHubAddonId: Long? = null
    ): String {
        if (activeHubAddonId != null) {
            return addonHub(activeHubAddonId)
        }
        return when (destination) {
            AppDestination.HOME -> HOME
            AppDestination.MOVIES -> MOVIES_CLEAN
            AppDestination.SERIES -> cinePro(CineProSubTab.SERIES_CATALOG)
            AppDestination.CINE_PRO,
            AppDestination.EXPLORE -> cinePro(cineProSubTab)
            AppDestination.LIVE_TV -> {
                if (m3uSubFilter == M3uExclusiveSubFilter.SERIES_M3U && !activeM3uSeriesName.isNullOrBlank()) {
                    m3uSeriesEpisodes(activeM3uSeriesName)
                } else if (m3uSubFilter == M3uExclusiveSubFilter.TV_COLOMBIA) {
                    M3U_MULTIBLOCK_HUB
                } else if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !hideDefaultPublicIptvRows) {
                    M3U_MULTIBLOCK_HUB
                } else {
                    m3uAddedList(m3uSubFilter, viewingDeadFolder)
                }
            }
            else -> "screen_${destination.name}"
        }
    }
}

/**
 * ViewModel-scoped navigation, scroll, folder, and D-Pad focus memory store.
 *
 * Design guarantees for Android TV (60 FPS, zero jitter):
 * 1. Recording focus or scroll updates plain ConcurrentHashMaps in O(1) with ZERO StateFlow
 *    emissions while the user navigates with D-Pad (preventing global recompositions).
 * 2. Only when returning Back ("Atrás") from the fullscreen player, VOD detail modal, M3U detail
 *    modal, Add-on Hub, or M3U Series Episodes view does [requestReturnFocusRestore] emit a single
 *    monotonically increasing ticket so the active screen restores D-Pad focus to the exact item.
 */
class NavigationFocusMemoryStore {

    private val scrollPositions = ConcurrentHashMap<String, ScrollPositionSnapshot>()
    private val selectedM3uFolders = ConcurrentHashMap<String, String>()
    private val selectedSeriesSeasons = ConcurrentHashMap<String, Int>()
    private val orbitSteps = ConcurrentHashMap<String, Int>()
    private val savedStringStates = ConcurrentHashMap<String, String>()
    private val savedBooleanStates = ConcurrentHashMap<String, Boolean>()
    private val savedIntStates = ConcurrentHashMap<String, Int>()
    private val lastFocusByScreen = ConcurrentHashMap<String, FocusTargetRecord>()

    private val restoreTicketCounter = AtomicLong(0L)
    private val consumedTicketByScreen = ConcurrentHashMap<String, Long>()
    @Volatile
    private var pendingTargetScreenKey: String? = null

    private val _returnRestoreTicket = MutableStateFlow(0L)
    val returnRestoreTicket: StateFlow<Long> = _returnRestoreTicket.asStateFlow()

    // --- 1. Vertical & Horizontal Scroll Position Memory ---

    fun saveScrollPosition(
        listKey: String,
        firstVisibleItemIndex: Int,
        firstVisibleItemScrollOffset: Int
    ) {
        if (listKey.isBlank()) return
        scrollPositions[listKey] = ScrollPositionSnapshot(
            firstVisibleItemIndex = firstVisibleItemIndex.coerceAtLeast(0),
            firstVisibleItemScrollOffset = firstVisibleItemScrollOffset.coerceAtLeast(0)
        )
    }

    fun getScrollPosition(listKey: String): ScrollPositionSnapshot {
        return scrollPositions[listKey] ?: ScrollPositionSnapshot()
    }

    fun hasSavedScrollPosition(listKey: String): Boolean {
        return scrollPositions.containsKey(listKey)
    }

    fun resetScrollPosition(listKey: String) {
        scrollPositions.remove(listKey)
    }

    // --- 2. M3U `group-title` Folder & Series Season Memory ---

    fun setSelectedM3uFolder(tabKey: String, folderName: String) {
        if (tabKey.isBlank()) return
        selectedM3uFolders[tabKey] = folderName.ifBlank { M3uFolderGroupingEngine.ALL_FOLDERS_CHIP }
    }

    fun getSelectedM3uFolder(tabKey: String): String {
        return selectedM3uFolders[tabKey] ?: M3uFolderGroupingEngine.ALL_FOLDERS_CHIP
    }

    /**
     * Resolves the active `group-title` folder for [tabKey] against [availableChips].
     * Does NOT overwrite the stored selection if [availableChips] is momentarily empty while hydrating.
     */
    fun resolveActiveM3uFolder(
        tabKey: String,
        availableChips: List<Pair<String, Int>>
    ): String {
        val saved = getSelectedM3uFolder(tabKey)
        if (saved == M3uFolderGroupingEngine.ALL_FOLDERS_CHIP) {
            return M3uFolderGroupingEngine.ALL_FOLDERS_CHIP
        }
        if (availableChips.isEmpty()) {
            return saved
        }
        return if (availableChips.any { it.first == saved }) {
            saved
        } else {
            M3uFolderGroupingEngine.ALL_FOLDERS_CHIP
        }
    }

    fun setSelectedSeriesSeason(seriesKey: String, seasonNumber: Int) {
        if (seriesKey.isBlank()) return
        selectedSeriesSeasons[seriesKey] = seasonNumber.coerceAtLeast(1)
    }

    fun resolveSelectedSeriesSeason(seriesKey: String, availableSeasons: List<Int>): Int {
        val saved = selectedSeriesSeasons[seriesKey]
        if (saved != null && (availableSeasons.isEmpty() || saved in availableSeasons)) {
            return saved
        }
        return availableSeasons.firstOrNull() ?: (saved ?: 1)
    }

    // --- 3. Infinite Orbit Step & UI Filter/Mode State Memory ---

    fun setOrbitStep(orbitKey: String, rawStep: Int) {
        orbitSteps[orbitKey] = rawStep
    }

    fun getOrbitStep(orbitKey: String, defaultStep: Int = 0): Int {
        return orbitSteps[orbitKey] ?: defaultStep
    }

    fun setStringState(stateKey: String, value: String) {
        savedStringStates[stateKey] = value
    }

    fun getStringState(stateKey: String, defaultValue: String = ""): String {
        return savedStringStates[stateKey] ?: defaultValue
    }

    fun setBooleanState(stateKey: String, value: Boolean) {
        savedBooleanStates[stateKey] = value
    }

    fun getBooleanState(stateKey: String, defaultValue: Boolean): Boolean {
        return savedBooleanStates[stateKey] ?: defaultValue
    }

    fun setIntState(stateKey: String, value: Int) {
        savedIntStates[stateKey] = value
    }

    fun getIntState(stateKey: String, defaultValue: Int): Int {
        return savedIntStates[stateKey] ?: defaultValue
    }

    // --- 4. Last Focused Item / Row Memory & Return-Back Focus Ticket ---

    fun recordFocusedItem(
        screenKey: String,
        rowKey: String,
        itemId: String,
        itemIndex: Int = -1
    ) {
        if (screenKey.isBlank() || itemId.isBlank()) return
        lastFocusByScreen[screenKey] = FocusTargetRecord(
            screenKey = screenKey,
            rowKey = rowKey,
            itemId = itemId,
            itemIndex = itemIndex,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun getLastFocus(screenKey: String): FocusTargetRecord? {
        return lastFocusByScreen[screenKey]
    }

    fun clearFocus(screenKey: String) {
        lastFocusByScreen.remove(screenKey)
    }

    /**
     * Emits a new restoration ticket when the user returns Back from the player, detail modal,
     * Add-on Hub, or M3U Series Episodes view.
     */
    fun requestReturnFocusRestore(targetScreenKey: String? = null): Long {
        pendingTargetScreenKey = targetScreenKey
        val next = restoreTicketCounter.incrementAndGet()
        _returnRestoreTicket.value = next
        return next
    }

    /**
     * Checks if [screenKey] has an unconsumed Back-return focus restoration request for [ticket],
     * marks it consumed for [screenKey], and returns the saved [FocusTargetRecord] if present.
     */
    fun consumePendingFocusRestore(screenKey: String, ticket: Long): FocusTargetRecord? {
        if (ticket <= 0L) return null
        val target = pendingTargetScreenKey
        if (target != null && target != screenKey) return null
        val prev = consumedTicketByScreen[screenKey] ?: 0L
        if (prev >= ticket) return null
        val record = lastFocusByScreen[screenKey] ?: return null
        consumedTicketByScreen[screenKey] = ticket
        if (target == screenKey) {
            pendingTargetScreenKey = null
        }
        return record
    }
}

val LocalNavigationFocusMemory = staticCompositionLocalOf<NavigationFocusMemoryStore?> { null }

/**
 * Remembers a [LazyListState] backed by both `rememberSaveable` and [NavigationFocusMemoryStore],
 * so scroll position survives conditional subtree unmounts (such as fullscreen `ExoPlayer` playback).
 */
@Composable
fun rememberPersistedLazyListState(
    listKey: String,
    store: NavigationFocusMemoryStore? = LocalNavigationFocusMemory.current
): LazyListState {
    val state = rememberSaveable(listKey, saver = LazyListState.Saver) {
        val snap = store?.getScrollPosition(listKey) ?: ScrollPositionSnapshot()
        LazyListState(
            firstVisibleItemIndex = snap.firstVisibleItemIndex,
            firstVisibleItemScrollOffset = snap.firstVisibleItemScrollOffset
        )
    }
    LaunchedEffect(state, store, listKey) {
        if (store != null) {
            snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
                .distinctUntilChanged()
                .collect { (idx, offset) ->
                    store.saveScrollPosition(listKey, idx, offset)
                }
        }
    }
    return state
}

/**
 * Remembers a [LazyGridState] backed by both `rememberSaveable` and [NavigationFocusMemoryStore],
 * so grid scroll position survives fullscreen `ExoPlayer` unmounts and modal transitions.
 */
@Composable
fun rememberPersistedLazyGridState(
    gridKey: String,
    store: NavigationFocusMemoryStore? = LocalNavigationFocusMemory.current
): LazyGridState {
    val state = rememberSaveable(gridKey, saver = LazyGridState.Saver) {
        val snap = store?.getScrollPosition(gridKey) ?: ScrollPositionSnapshot()
        LazyGridState(
            firstVisibleItemIndex = snap.firstVisibleItemIndex,
            firstVisibleItemScrollOffset = snap.firstVisibleItemScrollOffset
        )
    }
    LaunchedEffect(state, store, gridKey) {
        if (store != null) {
            snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
                .distinctUntilChanged()
                .collect { (idx, offset) ->
                    store.saveScrollPosition(gridKey, idx, offset)
                }
        }
    }
    return state
}

/**
 * Applies Jetpack Compose [Modifier.focusRestorer] on primary `LazyColumn`, `LazyRow`, and `LazyVerticalGrid`
 * containers so D-Pad directional navigation also remembers the last focused child per container.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.zuekoFocusRestorer(fallback: FocusRequester? = null): Modifier {
    return if (fallback != null) {
        this.focusRestorer { fallback }
    } else {
        this.focusRestorer()
    }
}

/**
 * Brings [targetIndex] into view ONLY if it is not currently visible in [listState],
 * preserving exact pixel scroll offset when the item is already visible on screen.
 */
suspend fun ensureLazyListIndexVisible(
    listState: LazyListState,
    targetIndex: Int
) {
    if (targetIndex < 0) return
    withFrameNanos { }
    val visible = listState.layoutInfo.visibleItemsInfo
    if (visible.any { it.index == targetIndex }) return
    runCatching { listState.scrollToItem(targetIndex) }
    withFrameNanos { }
}

/**
 * Brings [targetIndex] into view ONLY if it is not currently visible in [gridState].
 */
suspend fun ensureLazyGridIndexVisible(
    gridState: LazyGridState,
    targetIndex: Int
) {
    if (targetIndex < 0) return
    withFrameNanos { }
    val visible = gridState.layoutInfo.visibleItemsInfo
    if (visible.any { it.index == targetIndex }) return
    runCatching { gridState.scrollToItem(targetIndex) }
    withFrameNanos { }
}

/**
 * Requests D-Pad focus on [requester] across post-layout frames so items remounting after
 * fullscreen player dismissal reliably acquire focus once attached to the Compose focus tree.
 */
suspend fun requestFocusReliably(
    requester: FocusRequester,
    maxAttempts: Int = 5
): Boolean {
    repeat(maxAttempts.coerceAtLeast(1)) { attempt ->
        withFrameNanos { }
        val ok = try {
            requester.requestFocus()
            true
        } catch (_: Exception) {
            false
        }
        if (ok) return true
        delay(24L * (attempt + 1))
    }
    return false
}

/**
 * Per-screen live registry of currently-composed item [FocusRequester]s and horizontal row [LazyListState]s.
 * Holds ONLY visible/composed items (unregistered automatically in `DisposableEffect.onDispose`),
 * guaranteeing O(visible) memory even on 10,000+ item M3U playlists and zero recompositions during D-Pad navigation.
 */
class ScreenFocusRegistry(val screenKey: String) {
    private val itemRequesters = ConcurrentHashMap<String, FocusRequester>()
    private val fallbackRowRequesters = ConcurrentHashMap<String, FocusRequester>()
    private val rowListStates = ConcurrentHashMap<String, LazyListState>()

    private fun compositeKey(rowKey: String, itemId: String): String = "$rowKey|$itemId"

    fun registerItem(rowKey: String, itemId: String, requester: FocusRequester) {
        if (itemId.isBlank()) return
        itemRequesters.putIfAbsent(compositeKey(rowKey, itemId), requester)
        if (rowKey.isNotBlank()) {
            fallbackRowRequesters.putIfAbsent(rowKey, requester)
        }
    }

    fun unregisterItem(rowKey: String, itemId: String, requester: FocusRequester) {
        if (itemId.isBlank()) return
        itemRequesters.remove(compositeKey(rowKey, itemId), requester)
        if (rowKey.isNotBlank()) {
            fallbackRowRequesters.remove(rowKey, requester)
        }
    }

    fun findItemRequester(rowKey: String, itemId: String): FocusRequester? {
        itemRequesters[compositeKey(rowKey, itemId)]?.let { return it }
        // Fallback if item moved across a dynamic row key with the same itemId
        val suffix = "|$itemId"
        return itemRequesters.entries.firstOrNull { it.key.endsWith(suffix) }?.value
            ?: (if (rowKey.isNotBlank()) fallbackRowRequesters[rowKey] else null)
    }

    fun registerRowListState(rowKey: String, state: LazyListState) {
        if (rowKey.isNotBlank()) {
            rowListStates[rowKey] = state
        }
    }

    fun unregisterRowListState(rowKey: String, state: LazyListState) {
        if (rowKey.isNotBlank()) {
            rowListStates.remove(rowKey, state)
        }
    }

    fun findRowListState(rowKey: String): LazyListState? {
        return if (rowKey.isNotBlank()) rowListStates[rowKey] else null
    }
}

val LocalScreenFocusRegistry = staticCompositionLocalOf<ScreenFocusRegistry?> { null }

@Composable
fun rememberScreenFocusRegistry(screenKey: String): ScreenFocusRegistry {
    return androidx.compose.runtime.remember(screenKey) { ScreenFocusRegistry(screenKey) }
}

@Composable
fun RegisterRowListState(
    registry: ScreenFocusRegistry?,
    rowKey: String,
    listState: LazyListState
) {
    if (registry == null || rowKey.isBlank()) return
    androidx.compose.runtime.DisposableEffect(registry, rowKey, listState) {
        registry.registerRowListState(rowKey, listState)
        onDispose {
            registry.unregisterRowListState(rowKey, listState)
        }
    }
}

/**
 * Attaches a tracked [FocusRequester] and records D-Pad focus into [NavigationFocusMemoryStore]
 * without adding extra focusable nodes or triggering recompositions.
 * Must be placed BEFORE `.clickable(...)` or `.focusable()` on the target modifier chain.
 */
@Composable
fun Modifier.bindFocusMemoryItem(
    registry: ScreenFocusRegistry?,
    store: NavigationFocusMemoryStore?,
    screenKey: String,
    rowKey: String,
    itemId: String,
    itemIndex: Int = -1
): Modifier {
    if (screenKey.isBlank() || itemId.isBlank()) return this
    val requester = remember(rowKey, itemId, itemIndex) { FocusRequester() }
    if (registry != null) {
        DisposableEffect(registry, rowKey, itemId, requester) {
            registry.registerItem(rowKey, itemId, requester)
            onDispose {
                registry.unregisterItem(rowKey, itemId, requester)
            }
        }
    }
    return this
        .focusRequester(requester)
        .onFocusChanged { st ->
            if (st.isFocused) {
                store?.recordFocusedItem(screenKey, rowKey, itemId, itemIndex)
            }
        }
}

/**
 * Listens for Back-navigation restoration tickets for [screenKey], ensures both the vertical container
 * ([verticalListState] or [verticalGridState]) and horizontal row `LazyRow` have the target item visible,
 * and restores D-Pad focus onto the exact card or sphere matching `lastFocusedItemId`.
 */
@Composable
fun LaunchScreenFocusRestoration(
    screenKey: String,
    registry: ScreenFocusRegistry,
    store: NavigationFocusMemoryStore? = LocalNavigationFocusMemory.current,
    verticalListState: LazyListState? = null,
    verticalRowIndexResolver: ((rowKey: String) -> Int)? = null,
    verticalGridState: LazyGridState? = null,
    gridItemIndexResolver: ((itemId: String, fallbackIndex: Int) -> Int)? = null
) {
    if (store == null) return
    val ticket by store.returnRestoreTicket.collectAsStateWithLifecycle()
    LaunchedEffect(screenKey, ticket) {
        val target = store.consumePendingFocusRestore(screenKey, ticket) ?: return@LaunchedEffect

        if (verticalGridState != null) {
            val gridIdx = gridItemIndexResolver?.invoke(target.itemId, target.itemIndex) ?: target.itemIndex
            if (gridIdx >= 0) {
                ensureLazyGridIndexVisible(verticalGridState, gridIdx)
            }
        } else if (verticalListState != null && verticalRowIndexResolver != null) {
            withFrameNanos { }
            val alreadyVisibleByKey = target.rowKey.isNotBlank() &&
                verticalListState.layoutInfo.visibleItemsInfo.any { it.key == target.rowKey }
            if (!alreadyVisibleByKey) {
                val vIdx = verticalRowIndexResolver(target.rowKey)
                if (vIdx >= 0) {
                    ensureLazyListIndexVisible(verticalListState, vIdx)
                }
            }
        }

        // Give lazy row a frame to mount and register its horizontal LazyListState if it was off-screen
        withFrameNanos { }
        val hState = registry.findRowListState(target.rowKey)
        if (hState != null && target.itemIndex >= 0) {
            ensureLazyListIndexVisible(hState, target.itemIndex)
        }

        // Request D-Pad focus across post-layout frames
        repeat(6) { attempt ->
            withFrameNanos { }
            val req = registry.findItemRequester(target.rowKey, target.itemId)
            if (req != null) {
                val focused = try {
                    req.requestFocus()
                    true
                } catch (_: Exception) {
                    false
                }
                if (focused) return@LaunchedEffect
            }
            delay(28L * (attempt + 1))
        }
    }
}

