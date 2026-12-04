package com.zuekotv.app.ui.splash

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.zuekotv.app.R
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.ui.components.CosmicBackgroundLayer
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.ui.theme.isRunningOnTv
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Immersive Media3 ExoPlayer Intro Video Splash Screen over pure black (#000000):
 * - Fullscreen in horizontal / Google TV; RESIZE_MODE_FIT centered in mobile portrait so Saturn is never cropped.
 * - Active original audio.
 * - In the final 1.5 seconds of the video, smoothly reveals (fade-in + subtle zoom) the transparent ZUEKO TV logo
 *   over the video before fading out to the next screen.
 * - Instantly skippable via touch tap or Google TV remote OK / Enter / Back, and releases ExoPlayer on exit.
 */
@OptIn(UnstableApi::class)
@Composable
fun CometSplashScreen(
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val config = LocalConfiguration.current
    val isTv = LocalIsTvDevice.current
    val isLandscape = config.screenWidthDp >= config.screenHeightDp

    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    var showLogoOverlay by remember { mutableStateOf(false) }
    var isExiting by remember { mutableStateOf(false) }
    var quickSkip by remember { mutableStateOf(false) }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            val videoUri = Uri.parse("android.resource://${context.packageName}/${R.raw.zueko_intro}")
            setMediaItem(MediaItem.fromUri(videoUri))
            repeatMode = Player.REPEAT_MODE_OFF
            volume = 1f
            playWhenReady = true
            prepare()
        }
    }

    fun finishCleanly(immediate: Boolean) {
        if (isExiting) return
        isExiting = true
        quickSkip = immediate
        if (immediate) {
            runCatching {
                exoPlayer.volume = 0f
                exoPlayer.pause()
            }
        }
        scope.launch {
            delay(if (immediate) 170L else 360L)
            onFinished()
        }
    }

    // Immersive fullscreen bars during intro video
    DisposableEffect(activity, view) {
        val win = activity?.window
        val controller = if (win != null) WindowCompat.getInsetsController(win, view) else null
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Player lifecycle + guaranteed decoder & memory release on finish/skip
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    showLogoOverlay = true
                    finishCleanly(immediate = false)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                showLogoOverlay = true
                finishCleanly(immediate = false)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            runCatching {
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                exoPlayer.release()
            }
        }
    }

    // Poll playback position to reveal the transparent ZUEKO TV logo in the final 1.5 seconds
    LaunchedEffect(exoPlayer) {
        runCatching { focusRequester.requestFocus() }
        var elapsedMs = 0L
        while (!isExiting) {
            val dur = exoPlayer.duration
            val pos = exoPlayer.currentPosition
            if (dur > 0L && (dur - pos) <= 1_500L) {
                showLogoOverlay = true
            }
            // Safety fallback if hardware video decoder stalls on an emulator
            if (elapsedMs >= 8_500L) {
                finishCleanly(immediate = false)
                break
            }
            delay(32L)
            elapsedMs += 32L
        }
    }

    BackHandler {
        finishCleanly(immediate = true)
    }

    val logoAlpha by animateFloatAsState(
        targetValue = if (showLogoOverlay) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "intro_logo_alpha"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (showLogoOverlay) 1.04f else 0.86f,
        animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
        label = "intro_logo_scale"
    )
    val screenAlpha by animateFloatAsState(
        targetValue = if (isExiting) 0f else 1f,
        animationSpec = tween(
            durationMillis = if (quickSkip) 160 else 350,
            easing = FastOutSlowInEasing
        ),
        label = "intro_exit_alpha"
    )

    val useFullscreenVideo = isLandscape || isTv

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .alpha(screenAlpha)
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { ev ->
                val skippableKey = ev.key == Key.DirectionCenter ||
                    ev.key == Key.Enter ||
                    ev.key == Key.NumPadEnter ||
                    ev.key == Key.Back ||
                    ev.key == Key.Escape ||
                    ev.key == Key.Spacebar
                if (skippableKey) {
                    if (ev.type == KeyEventType.KeyUp) {
                        finishCleanly(immediate = true)
                    }
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { finishCleanly(immediate = true) }
            ),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    keepScreenOn = true
                    isFocusable = false
                    isFocusableInTouchMode = false
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    setBackgroundColor(android.graphics.Color.BLACK)
                    resizeMode = if (useFullscreenVideo) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    player = exoPlayer
                }
            },
            update = { pv ->
                pv.resizeMode = if (useFullscreenVideo) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
                pv.player = exoPlayer
            },
            modifier = Modifier.fillMaxSize()
        )

        // Transparent ZUEKO TV Logo fade-in + subtle zoom during the final 1.5s of the video
        if (logoAlpha > 0.005f) {
            Image(
                painter = painterResource(id = R.drawable.zueko_logo),
                contentDescription = "ZUEKO TV",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(if (useFullscreenVideo) 0.46f else 0.78f)
                    .widthIn(max = 460.dp)
                    .alpha(logoAlpha)
                    .scale(logoScale)
            )
        }

        // Very discrete skip hint in bottom-right corner
        Text(
            text = if (isTv) "OK / Atrás para omitir" else "Toca para omitir",
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.38f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        )
    }
}

/**
 * First-launch Liquid Glass selector screen allowing the user to pick between:
 * 1. Celular / Tablet
 * 2. Televisor (Google TV / TV Box)
 * Navigable via both Touch and Google TV D-Pad remote, saved permanently to DataStore.
 */
@Composable
fun DeviceModeSetupScreen(
    settings: AppSettingsState,
    onSelectMode: (DeviceUiMode) -> Unit
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val hardwareIsTv = remember(context) { isRunningOnTv(context) }
    val isWide = config.screenWidthDp >= 640

    val mobileFocusRequester = remember { FocusRequester() }
    val tvFocusRequester = remember { FocusRequester() }

    LaunchedEffect(hardwareIsTv) {
        delay(90L)
        runCatching {
            if (hardwareIsTv) tvFocusRequester.requestFocus() else mobileFocusRequester.requestFocus()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicBackgroundLayer(settings = settings)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.zueko_logo),
                contentDescription = "ZUEKO TV",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(if (isWide) 110.dp else 88.dp)
                    .widthIn(max = 360.dp)
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "¿En qué dispositivo estás usando ZUEKO TV?",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isWide) 24.sp else 20.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Optimizaremos la interfaz para tu pantalla. Podrás cambiarlo cuando quieras en Ajustes.",
                color = ZuekoTextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(26.dp))

            if (isWide) {
                Row(
                    modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DeviceModeChoiceCard(
                        title = "Celular / Tablet",
                        badge = if (!hardwareIsTv) "Recomendado aquí" else "Táctil",
                        description = "Interfaz táctil adaptable (vertical y horizontal), barra inferior en vertical y controles de giro, brillo/volumen y bloqueo en el reproductor.",
                        icon = ZuekoIcons.DeviceMobile,
                        accentColor = ZuekoSky,
                        onClick = { onSelectMode(DeviceUiMode.MOBILE) },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(mobileFocusRequester)
                    )

                    DeviceModeChoiceCard(
                        title = "Televisor (Google TV / TV Box)",
                        badge = if (hardwareIsTv) "Recomendado aquí" else "Control Remoto",
                        description = "Orientación horizontal fija, barra lateral permanente, tarjetas y textos optimizados a distancia y foco luminoso para control remoto D-Pad.",
                        icon = ZuekoIcons.LiveTv,
                        accentColor = ZuekoCyan,
                        onClick = { onSelectMode(DeviceUiMode.TV) },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(tvFocusRequester)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DeviceModeChoiceCard(
                        title = "Celular / Tablet",
                        badge = if (!hardwareIsTv) "Recomendado aquí" else "Táctil",
                        description = "Interfaz táctil adaptable (vertical y horizontal), barra inferior en vertical y controles de giro, brillo/volumen y bloqueo en el reproductor.",
                        icon = ZuekoIcons.DeviceMobile,
                        accentColor = ZuekoSky,
                        onClick = { onSelectMode(DeviceUiMode.MOBILE) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(mobileFocusRequester)
                    )

                    DeviceModeChoiceCard(
                        title = "Televisor (Google TV / TV Box)",
                        badge = if (hardwareIsTv) "Recomendado aquí" else "Control Remoto",
                        description = "Orientación horizontal fija, barra lateral permanente, tarjetas y textos optimizados a distancia y foco luminoso para control remoto D-Pad.",
                        icon = ZuekoIcons.LiveTv,
                        accentColor = ZuekoCyan,
                        onClick = { onSelectMode(DeviceUiMode.TV) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(tvFocusRequester)
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceModeChoiceCard(
    title: String,
    badge: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassFocusableCard(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        focusScale = 1.04f,
        modifier = modifier
    ) { isFocused ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isFocused) Color.White else accentColor,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isFocused) ZuekoCyan.copy(alpha = 0.28f)
                            else ZuekoViolet.copy(alpha = 0.22f)
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (isFocused) "Presiona OK / Toca" else badge,
                        color = if (isFocused) ZuekoCyan else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = description,
                color = if (isFocused) Color.White.copy(alpha = 0.92f) else ZuekoTextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Elegir este modo →",
                    color = if (isFocused) ZuekoCyan else ZuekoTextMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}
