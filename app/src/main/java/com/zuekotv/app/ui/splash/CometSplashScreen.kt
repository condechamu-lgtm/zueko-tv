package com.zuekotv.app.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class StarPoint(
    val nx: Float,
    val ny: Float,
    val radius: Float,
    val phase: Float,
    val tintCyan: Boolean
)

private data class CometParticle(
    val lag: Float,
    val perpOffset: Float,
    val size: Float,
    val isViolet: Boolean
)

/**
 * Native ~2.1s Jetpack Compose Canvas Cosmic Comet Splash Screen.
 * Deep space + twinkling stars + diagonal high-speed comet with cyan/violet/white particle wake
 * + radial flash revealing the Liquid Glass ZUEKO TV logo + smooth fade/zoom exit.
 * Skippable anytime by touch tap or Android TV remote OK/Enter/Back.
 */
@Composable
fun CometSplashScreen(
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val focusRequester = remember { FocusRequester() }

    val stars = remember {
        val rng = Random(42)
        List(88) {
            StarPoint(
                nx = rng.nextFloat(),
                ny = rng.nextFloat(),
                radius = rng.nextFloat() * 2.1f + 0.7f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                tintCyan = rng.nextFloat() > 0.72f
            )
        }
    }

    val particles = remember {
        val rng = Random(108)
        List(34) {
            CometParticle(
                lag = rng.nextFloat() * 0.28f + 0.02f,
                perpOffset = (rng.nextFloat() - 0.5f) * 44f,
                size = rng.nextFloat() * 3.8f + 1.4f,
                isViolet = rng.nextBoolean()
            )
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2150, easing = LinearEasing)
        )
        delay(40)
        onFinished()
    }

    val t = progress.value

    // Exit fade/zoom in final 18% of timeline
    val exitFraction = ((t - 0.82f) / 0.18f).coerceIn(0f, 1f)
    val rootAlpha = 1f - FastOutSlowInEasing.transform(exitFraction)
    val rootScale = 1f + 0.09f * FastOutSlowInEasing.transform(exitFraction)

    // Logo reveal starts as comet crosses center (~t = 0.36)
    val logoReveal = ((t - 0.34f) / 0.30f).coerceIn(0f, 1f)
    val logoEased = FastOutSlowInEasing.transform(logoReveal)
    val flashIntensity = if (t in 0.30f..0.58f) {
        val local = (t - 0.30f) / 0.28f
        sin(local * PI.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(rootAlpha)
            .scale(rootScale)
            .focusRequester(focusRequester)
            .onKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp &&
                    (ev.key == Key.DirectionCenter ||
                        ev.key == Key.Enter ||
                        ev.key == Key.NumPadEnter ||
                        ev.key == Key.Spacebar ||
                        ev.key == Key.Back)
                ) {
                    onFinished()
                    true
                } else false
            }
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Deep Cosmic Space Background
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF02040D),
                        Color(0xFF080E26),
                        Color(0xFF120826)
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )

            // 2. Twinkling Stars
            stars.forEach { star ->
                val twinkle = 0.35f + 0.65f * ((sin(t * 14f + star.phase) + 1f) * 0.5f)
                val starColor = if (star.tintCyan) {
                    ZuekoCyan.copy(alpha = twinkle * 0.85f)
                } else {
                    Color.White.copy(alpha = twinkle * 0.80f)
                }
                drawCircle(
                    color = starColor,
                    radius = star.radius,
                    center = Offset(star.nx * w, star.ny * h)
                )
            }

            // 3. Diagonal High-Velocity Comet (active t = 0.04 .. 0.72)
            if (t in 0.02f..0.76f) {
                val cometT = ((t - 0.02f) / 0.62f).coerceIn(0f, 1.18f)
                val startX = -w * 0.15f
                val startY = h * 0.12f
                val endX = w * 1.18f
                val endY = h * 0.86f

                val headX = startX + (endX - startX) * cometT
                val headY = startY + (endY - startY) * cometT

                val tailFactor = (cometT - 0.30f).coerceAtLeast(0f)
                val tailX = startX + (endX - startX) * tailFactor
                val tailY = startY + (endY - startY) * tailFactor

                val cometAlpha = (1f - ((t - 0.56f) / 0.20f).coerceIn(0f, 1f))

                // Outer violet aura trail
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            ZuekoViolet.copy(alpha = 0.45f * cometAlpha),
                            ZuekoCyan.copy(alpha = 0.75f * cometAlpha)
                        ),
                        start = Offset(tailX, tailY),
                        end = Offset(headX, headY)
                    ),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY),
                    strokeWidth = 22f,
                    cap = StrokeCap.Round
                )

                // Bright cyan-white core trail
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            ZuekoViolet.copy(alpha = 0.70f * cometAlpha),
                            ZuekoCyan.copy(alpha = 0.95f * cometAlpha),
                            Color.White.copy(alpha = cometAlpha)
                        ),
                        start = Offset(tailX, tailY),
                        end = Offset(headX, headY)
                    ),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY),
                    strokeWidth = 6.5f,
                    cap = StrokeCap.Round
                )

                // Sparkling Wake Particles
                particles.forEach { p ->
                    val pt = cometT - p.lag
                    if (pt > 0f && pt < 1.1f) {
                        val px = startX + (endX - startX) * pt - p.perpOffset * 0.5f
                        val py = startY + (endY - startY) * pt + p.perpOffset
                        val pColor = if (p.isViolet) ZuekoViolet else ZuekoCyan
                        drawCircle(
                            color = pColor.copy(alpha = (0.75f * cometAlpha).coerceIn(0f, 1f)),
                            radius = p.size,
                            center = Offset(px, py)
                        )
                    }
                }

                // Glowing Comet Head
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = cometAlpha),
                            ZuekoCyan.copy(alpha = 0.65f * cometAlpha),
                            Color.Transparent
                        ),
                        center = Offset(headX, headY),
                        radius = 48f
                    ),
                    center = Offset(headX, headY),
                    radius = 48f
                )
            }

            // 4. Soft Radial Reveal Flash at Center
            if (flashIntensity > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.42f * flashIntensity),
                            ZuekoCyan.copy(alpha = 0.26f * flashIntensity),
                            ZuekoViolet.copy(alpha = 0.14f * flashIntensity),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.52f
                    ),
                    center = center,
                    radius = size.minDimension * 0.52f
                )
            }
        }

        // 5. Liquid Glass ZUEKO TV Logo Reveal
        if (logoEased > 0.01f) {
            val shape = RoundedCornerShape(28.dp)
            Column(
                modifier = Modifier
                    .alpha(logoEased)
                    .scale(0.88f + 0.12f * logoEased)
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.16f),
                                ZuekoCyan.copy(alpha = 0.10f),
                                ZuekoViolet.copy(alpha = 0.14f)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.65f),
                                ZuekoCyan.copy(alpha = 0.85f),
                                ZuekoViolet.copy(alpha = 0.75f)
                            )
                        ),
                        shape = shape
                    )
                    .padding(horizontal = 42.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "ZUEKO TV",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 5.sp,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "IPTV  •  VOD  •  SERIES  •  PLUGINS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.4.sp,
                    color = ZuekoCyan
                )
            }
        }

        // Skip hint at bottom
        Text(
            text = "Toca o presiona OK para omitir",
            fontSize = 12.sp,
            color = ZuekoTextSecondary.copy(alpha = 0.55f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
        )
    }
}
