package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVdjPalette
import kotlin.math.roundToInt

/**
 * Sleek horizontal hardware crossfader with center detent marker, glowing rails,
 * and double-tap to center.
 */
@Composable
fun HardwareCrossfader(
    value: Float, // 0f..1f
    onValueChange: (Float) -> Unit,
    leftColor: Color,
    rightColor: Color,
    tag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    var widthPx by remember { mutableIntStateOf(1) }
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .testTag(tag)
            .semantics {
                contentDescription = "Crossfader position ${(value * 100).toInt()} percent"
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onValueChange(0.5f) },
                    onTap = { offset ->
                        val frac = (offset.x / widthPx.toFloat()).coerceIn(0f, 1f)
                        onValueChange(frac)
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / widthPx.toFloat()).coerceIn(0f, 1f)
                    onValueChange(frac)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val midY = size.height / 2f
            val padX = 12.dp.toPx()
            val trackW = (size.width - padX * 2f).coerceAtLeast(1f)

            // Calibration tick marks
            for (i in 0..8) {
                val tx = padX + trackW * (i / 8f)
                val tickH = if (i == 4) 10.dp.toPx() else 5.dp.toPx()
                drawLine(
                    color = if (i == 4) palette.textPrimary.copy(alpha = 0.7f) else palette.border,
                    start = Offset(tx, midY - tickH),
                    end = Offset(tx, midY + tickH),
                    strokeWidth = if (i == 4) 1.8.dp.toPx() else 1.dp.toPx()
                )
            }

            // Left rail glow
            drawLine(
                color = leftColor.copy(alpha = 0.55f),
                start = Offset(padX, midY),
                end = Offset(size.width / 2f, midY),
                strokeWidth = 4.dp.toPx()
            )
            // Right rail glow
            drawLine(
                color = rightColor.copy(alpha = 0.55f),
                start = Offset(size.width / 2f, midY),
                end = Offset(size.width - padX, midY),
                strokeWidth = 4.dp.toPx()
            )
        }

        val thumbW = 24.dp
        val usablePx = (widthPx - with(density) { 28.dp.toPx() }).coerceAtLeast(1f)
        val offsetX = ((value.coerceIn(0f, 1f) - 0.5f) * usablePx).roundToInt()

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX, 0) }
                .width(thumbW)
                .height(22.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(palette.surfaceElevated)
                .border(2.dp, palette.textPrimary, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(14.dp)
                    .background(palette.textPrimary)
            )
        }
    }
}
