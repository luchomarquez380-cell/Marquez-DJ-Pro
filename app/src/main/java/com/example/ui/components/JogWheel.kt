package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckId
import com.example.model.JogMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JogWheel(
    deckId: DeckId,
    angleDegrees: Float,
    progressFraction: Float,
    isPlaying: Boolean,
    jogMode: JogMode,
    accentColor: Color,
    onToggleMode: () -> Unit,
    onJogTouch: (Boolean) -> Unit,
    onJogDelta: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    var lastAngleRad by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 96.dp, minHeight = 96.dp)
                .aspectRatio(1f)
                .testTag("deck_${deckId.label.lowercase()}_jog_wheel")
                .semantics {
                    contentDescription = "Deck ${deckId.label} jog wheel in ${jogMode.label} mode"
                }
                .pointerInput(deckId, jogMode) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            lastAngleRad = atan2(offset.y - cy, offset.x - cx)
                            onJogTouch(true)
                        },
                        onDragEnd = { onJogTouch(false) },
                        onDragCancel = { onJogTouch(false) },
                        onDrag = { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val currentRad = atan2(change.position.y - cy, change.position.x - cx)
                            var diff = currentRad - lastAngleRad
                            if (diff > PI.toFloat()) diff -= (2f * PI.toFloat())
                            if (diff < -PI.toFloat()) diff += (2f * PI.toFloat())
                            lastAngleRad = currentRad
                            // Normalized delta: full rotation ~= 1.0f
                            val normalizedDelta = diff / (2f * PI.toFloat()) * 4f
                            onJogDelta(normalizedDelta)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Outer platter bezel
                drawCircle(
                    color = palette.surfaceElevated,
                    radius = radius - 2.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = palette.border,
                    radius = radius - 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Track progress ring
                val ringRadius = radius - 6.dp.toPx()
                drawArc(
                    color = accentColor.copy(alpha = 0.2f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = Size(ringRadius * 2, ringRadius * 2),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progressFraction.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = Size(ringRadius * 2, ringRadius * 2),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Vinyl grooves
                val grooveColor = palette.textSecondary.copy(alpha = 0.14f)
                for (factor in listOf(0.76f, 0.64f, 0.52f)) {
                    drawCircle(
                        color = grooveColor,
                        radius = radius * factor,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Rotating position marker needle
                val angleRad = Math.toRadians((angleDegrees - 90f).toDouble())
                val startR = radius * 0.25f
                val endR = radius * 0.78f
                val p1 = Offset(
                    center.x + (startR * cos(angleRad)).toFloat(),
                    center.y + (startR * sin(angleRad)).toFloat()
                )
                val p2 = Offset(
                    center.x + (endR * cos(angleRad)).toFloat(),
                    center.y + (endR * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = if (isPlaying) accentColor else palette.textPrimary,
                    start = p1,
                    end = p2,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Center spindle hub
                drawCircle(
                    color = palette.background,
                    radius = radius * 0.23f,
                    center = center
                )
                drawCircle(
                    color = accentColor,
                    radius = radius * 0.23f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            Text(
                text = deckId.label,
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily
            )
        }

        // Jog mode switch pill (Scratch vs Pitch-Bend/Nudge)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (jogMode == JogMode.SCRATCH) accentColor.copy(alpha = 0.18f) else palette.surfaceElevated)
                .border(
                    width = 1.dp,
                    color = if (jogMode == JogMode.SCRATCH) accentColor else palette.border,
                    shape = RoundedCornerShape(6.dp)
                )
                .clickable(onClick = onToggleMode)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("deck_${deckId.label.lowercase()}_jog_mode_btn")
                .semantics {
                    contentDescription = "Toggle Deck ${deckId.label} jog wheel mode, currently ${jogMode.label}"
                }
        ) {
            Text(
                text = jogMode.label,
                color = if (jogMode == JogMode.SCRATCH) accentColor else palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily
            )
        }
    }
}
