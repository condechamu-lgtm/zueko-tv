package com.zuekotv.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * v1.4.0 PRO — GPU-rendered Saturn orbital spinner (`Canvas` + `graphicsLayer`, zero blur, 60 FPS).
 * Replaces generic Material CircularProgressIndicator across ZUEKO TV.
 */
@Composable
fun SaturnOrbitLoader(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    primaryColor: Color = ZuekoCyan,
    secondaryColor: Color = ZuekoViolet,
    sparkleColor: Color = ZuekoAmber
) {
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    val transition = rememberInfiniteTransition(label = "saturn_orbit_loader")
    val orbitDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "saturn_orbit_deg"
    )
    val pulse = if (isTv) {
        1.0f
    } else {
        val animPulse by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "saturn_pulse"
        )
        animPulse
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (isTv) Modifier
                else Modifier.graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
            )
    ) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val minDim = minOf(this.size.width, this.size.height)
        val planetR = minDim * 0.23f
        val ringRx = minDim * 0.46f
        val ringRy = minDim * 0.17f

        // Subtle outer halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = 0.34f), secondaryColor.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(cx, cy),
                radius = minDim * 0.5f
            ),
            radius = minDim * 0.5f,
            center = Offset(cx, cy)
        )

        // Planet sphere
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(primaryColor, secondaryColor, Color(0xFF161032)),
                start = Offset(cx - planetR, cy - planetR),
                end = Offset(cx + planetR, cy + planetR)
            ),
            radius = planetR,
            center = Offset(cx, cy)
        )

        // Tilted luminous Saturn ring + orbiting golden moon
        rotate(degrees = -22f, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.95f),
                        sparkleColor.copy(alpha = 0.85f),
                        secondaryColor.copy(alpha = 0.9f),
                        primaryColor.copy(alpha = 0.25f),
                        primaryColor.copy(alpha = 0.95f)
                    ),
                    center = Offset(cx, cy)
                ),
                topLeft = Offset(cx - ringRx, cy - ringRy),
                size = Size(ringRx * 2f, ringRy * 2f),
                style = Stroke(width = (minDim * 0.068f).coerceAtLeast(1.8f))
            )

            val rad = (orbitDeg * PI / 180.0)
            val mx = cx + (ringRx * cos(rad)).toFloat()
            val my = cy + (ringRy * sin(rad)).toFloat()
            drawCircle(
                color = sparkleColor,
                radius = (minDim * 0.085f).coerceAtLeast(2.2f),
                center = Offset(mx, my)
            )
            drawCircle(
                color = Color.White,
                radius = (minDim * 0.042f).coerceAtLeast(1.1f),
                center = Offset(mx, my)
            )
        }
    }
}

/**
 * v1.4.0 PRO — Pure OLED Black Audio-Only / Saturn Screensaver Overlay for TV & Mobile.
 * Prevents OLED burn-in while listening to live TV, concerts, podcasts or movies in audio-only mode.
 * Any D-Pad key or screen tap exits back to normal video view.
 */
@Composable
fun SaturnOledScreensaverOverlay(
    title: String,
    subtitle: String = "",
    isTv: Boolean,
    onExitAudioOnly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val driftTransition = rememberInfiniteTransition(label = "oled_saturn_drift")
    val phaseX by driftTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 19_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "oled_drift_x"
    )
    val phaseY by driftTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13_500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "oled_drift_y"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp) {
                    onExitAudioOnly()
                }
                true
            }
            .focusable()
            .clickable(interactionSource = interactionSource, indication = null) {
                onExitAudioOnly()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(32.dp)
                .graphicsLayer {
                    translationX = phaseX * 140f
                    translationY = phaseY * 85f
                }
        ) {
            SaturnOrbitLoader(
                size = 84.dp,
                primaryColor = ZuekoSky.copy(alpha = 0.78f),
                secondaryColor = ZuekoViolet.copy(alpha = 0.72f),
                sparkleColor = ZuekoAmber.copy(alpha = 0.80f)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "🪐 Modo Solo Audio • Salvapantallas OLED",
                color = ZuekoCyan.copy(alpha = 0.72f),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.65f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = ZuekoTextSecondary.copy(alpha = 0.55f),
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (isTv) {
                    "Pulsa cualquier botón del control para volver al video"
                } else {
                    "Audio activo en 2° plano • Toca la pantalla para volver al video"
                },
                color = ZuekoTextSecondary.copy(alpha = 0.45f),
                fontSize = 11.sp
            )
        }
    }
}
