package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun StartupIntroOverlay(
    onStartIntroFx: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val revealProgress = remember { Animatable(0f) }
    val pulseTransition = rememberInfiniteTransition(label = "intro_pulse")
    val beamSweep by pulseTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_sweep"
    )
    val spinDegrees by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "platter_spin"
    )

    LaunchedEffect(Unit) {
        onStartIntroFx()
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 780, easing = FastOutSlowInEasing)
        )
        delay(1500L)
        onFinished()
    }

    val titleScale = 0.88f + 0.12f * revealProgress.value
    val titleAlpha = revealProgress.value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.surfaceElevated,
                        palette.background,
                        palette.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("startup_intro_overlay")
            .semantics { contentDescription = "Marquez DJ Pro startup intro. Tap anywhere to enter booth." }
    ) {
        // Background Laser Cones + Bottom Spectrum Visualizer (confined safely below hero controls)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@Canvas
            val cx = w * 0.5f

            val leftBeamTip = Offset(cx + beamSweep * w * 0.34f, h * 0.04f)
            val rightBeamTip = Offset(cx - beamSweep * w * 0.34f, h * 0.04f)

            drawPath(
                path = Path().apply {
                    moveTo(w * 0.12f, h)
                    lineTo(leftBeamTip.x - w * 0.09f, leftBeamTip.y)
                    lineTo(leftBeamTip.x + w * 0.09f, leftBeamTip.y)
                    close()
                },
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.deckA.copy(alpha = 0.14f),
                        palette.deckA.copy(alpha = 0.01f)
                    )
                )
            )

            drawPath(
                path = Path().apply {
                    moveTo(w * 0.88f, h)
                    lineTo(rightBeamTip.x - w * 0.09f, rightBeamTip.y)
                    lineTo(rightBeamTip.x + w * 0.09f, rightBeamTip.y)
                    close()
                },
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.deckB.copy(alpha = 0.14f),
                        palette.deckB.copy(alpha = 0.01f)
                    )
                )
            )

            val barCount = 28
            val specWidth = w * 0.68f
            val startX = (w - specWidth) * 0.5f
            val slotW = specWidth / barCount
            val barW = (slotW * 0.62f).coerceAtLeast(1f)
            val baseY = h * 0.96f
            val maxBarH = h * 0.10f

            for (i in 0 until barCount) {
                val normPos = i.toFloat() / (barCount - 1)
                val envelope = 1f - abs(normPos - 0.5f) * 1.35f
                val wave = 0.35f + 0.65f * abs(sin((normPos * 8.5f + beamSweep * 2.8f).toDouble())).toFloat()
                val barH = (maxBarH * envelope.coerceAtLeast(0.22f) * wave * (0.4f + 0.6f * revealProgress.value))
                    .coerceAtLeast(3.dp.toPx())
                val barColor = when {
                    i < barCount / 3 -> palette.deckA
                    i < (barCount * 2) / 3 -> palette.fxPurple
                    else -> palette.deckB
                }
                drawRoundRect(
                    color = barColor.copy(alpha = 0.82f),
                    topLeft = Offset(startX + i * slotW, baseY - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }

        // Non-Overlapping Row: Left Cyan Platter | Center Hero Branding | Right Amber Platter
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IntroVinylDisc(
                accent = palette.deckA,
                spinDegrees = spinDegrees,
                modifier = Modifier.size(92.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .scale(titleScale)
                    .alpha(titleAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.fxPurple.copy(alpha = 0.2f))
                        .border(1.dp, palette.fxPurple.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "PRO PERFORMANCE CONSOLE",
                        color = palette.fxPurple,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = JetBrainsMonoFontFamily,
                        letterSpacing = 1.4.sp,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "MARQUEZ DJ PRO",
                    color = palette.textPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = JetBrainsMonoFontFamily,
                    letterSpacing = 1.8.sp,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IntroSpecBadge(label = "STEMS 2.0", accent = palette.fxPurple)
                    IntroSpecBadge(label = "MP4 VJ", accent = palette.playGreen)
                    IntroSpecBadge(label = "USB/BLE", accent = palette.deckA)
                    IntroSpecBadge(label = "AUTO-SAVE", accent = palette.deckB)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 140.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceElevated.copy(alpha = 0.92f))
                        .border(1.2.dp, palette.deckA.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onFinished)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .testTag("startup_intro_skip_btn")
                        .semantics { contentDescription = "Skip intro and enter Marquez DJ Pro booth" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ENTER BOOTH  ▸",
                        color = palette.deckA,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = JetBrainsMonoFontFamily,
                        letterSpacing = 1.sp,
                        maxLines = 1
                    )
                }
            }

            IntroVinylDisc(
                accent = palette.deckB,
                spinDegrees = -spinDegrees,
                modifier = Modifier.size(92.dp)
            )
        }
    }
}

@Composable
private fun IntroVinylDisc(
    accent: Color,
    spinDegrees: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    Canvas(modifier = modifier) {
        val radius = (size.minDimension / 2f).coerceAtLeast(1f)
        if (radius <= 2f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = accent.copy(alpha = 0.22f),
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = palette.surface,
            radius = (radius * 0.88f).coerceAtLeast(1f),
            center = center
        )
        drawCircle(
            color = accent.copy(alpha = 0.45f),
            radius = (radius * 0.64f).coerceAtLeast(1f),
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )
        rotate(degrees = spinDegrees, pivot = center) {
            drawLine(
                color = accent,
                start = center,
                end = Offset(center.x, center.y - radius * 0.78f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = palette.textPrimary.copy(alpha = 0.55f),
                start = Offset(center.x - radius * 0.42f, center.y),
                end = Offset(center.x + radius * 0.42f, center.y),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = accent,
            radius = (radius * 0.16f).coerceAtLeast(1f),
            center = center
        )
    }
}

@Composable
private fun IntroSpecBadge(
    label: String,
    accent: Color
) {
    val palette = LocalVdjPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(palette.surface.copy(alpha = 0.9f))
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily,
            maxLines = 1
        )
    }
}
