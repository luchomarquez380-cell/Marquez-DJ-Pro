package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import kotlin.math.roundToInt

@Composable
fun DjActionButton(
    label: String,
    active: Boolean,
    accentColor: Color,
    tag: String,
    accessibilityLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 28.dp,
    minWidth: Dp = 28.dp,
    fontSizeSp: Int = 10,
    subLabel: String? = null,
    showLedStrip: Boolean = false
) {
    val palette = LocalVdjPalette.current
    val bgBrush = if (active) {
        Brush.verticalGradient(
            colors = listOf(accentColor, accentColor.copy(alpha = 0.82f))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.surfaceElevated, palette.background.copy(alpha = 0.92f))
        )
    }
    val contentColor = if (active) palette.background else palette.textPrimary
    val borderColor = if (active) accentColor else palette.border

    Box(
        modifier = modifier
            .sizeIn(minWidth = minWidth, minHeight = minHeight)
            .clip(RoundedCornerShape(6.dp))
            .background(bgBrush)
            .border(
                width = if (palette.isHighContrast) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag(tag)
            .semantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.Center
    ) {
        if (showLedStrip) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.55f)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (active) palette.background.copy(alpha = 0.7f) else accentColor.copy(alpha = 0.65f))
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = contentColor,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    color = if (active) palette.background.copy(alpha = 0.85f) else palette.textSecondary,
                    fontSize = 8.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun VerticalFader(
    value: Float, // 0f (bottom) .. 1f (top)
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    label: String,
    valueText: String,
    tag: String,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
    inverted: Boolean = false,
    defaultValue: Float? = null,
    faderWidth: Dp = 42.dp
) {
    val palette = LocalVdjPalette.current
    var trackHeightPx by remember { mutableIntStateOf(1) }
    val density = LocalDensity.current

    Column(
        modifier = modifier.width(faderWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .sizeIn(minHeight = 18.dp)
                .onSizeChanged { trackHeightPx = it.height.coerceAtLeast(1) }
                .testTag(tag)
                .semantics { contentDescription = "$accessibilityLabel, $valueText" }
                .pointerInput(defaultValue) {
                    if (defaultValue != null) {
                        detectTapGestures(
                            onDoubleTap = { onValueChange(defaultValue) }
                        )
                    }
                }
                .pointerInput(inverted) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val h = trackHeightPx.toFloat().coerceAtLeast(1f)
                        val raw = 1f - (change.position.y / h).coerceIn(0f, 1f)
                        val mapped = if (inverted) 1f - raw else raw
                        onValueChange(mapped.coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Calibration tick scale + glowing recessed slot
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(vertical = 6.dp)
            ) {
                if (size.height <= 2f) return@Canvas
                val centerX = size.width / 2f
                val h = size.height
                val steps = 8
                for (i in 0..steps) {
                    val y = h * (i / steps.toFloat())
                    val isCenter = i == steps / 2
                    val tickW = if (isCenter) 10.dp.toPx() else 5.dp.toPx()
                    drawLine(
                        color = if (isCenter) accentColor.copy(alpha = 0.7f) else palette.border,
                        start = Offset(centerX - tickW, y),
                        end = Offset(centerX + tickW, y),
                        strokeWidth = if (isCenter) 1.5.dp.toPx() else 0.9.dp.toPx()
                    )
                }
                // Fader groove track
                drawLine(
                    color = palette.background,
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, h),
                    strokeWidth = 4.dp.toPx()
                )
                drawLine(
                    color = accentColor.copy(alpha = 0.35f),
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, h),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            // Brushed hardware fader cap
            val displayFrac = if (inverted) 1f - value else value
            val usablePx = (trackHeightPx - with(density) { 16.dp.toPx() }).coerceAtLeast(1f)
            val offsetY = ((0.5f - displayFrac) * usablePx).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(0, offsetY) }
                    .width(24.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.surfaceElevated, palette.background)
                        )
                    )
                    .border(1.5.dp, accentColor, RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(2.dp)
                        .background(palette.textPrimary)
                )
            }
        }
        Text(
            text = valueText,
            color = palette.textPrimary,
            fontSize = 8.sp,
            fontFamily = JetBrainsMonoFontFamily,
            maxLines = 1
        )
    }
}

@Composable
fun EqBandRow(
    bandLabel: String,
    value: Float,
    isKilled: Boolean,
    accentColor: Color,
    sliderTag: String,
    killTag: String,
    onValueChange: (Float) -> Unit,
    onToggleKill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 36.dp, minHeight = 28.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (isKilled) palette.cueRed else palette.surfaceElevated)
                .border(
                    1.dp,
                    if (isKilled) palette.cueRed else palette.border,
                    RoundedCornerShape(5.dp)
                )
                .clickable(onClick = onToggleKill)
                .testTag(killTag)
                .semantics {
                    contentDescription = "$bandLabel kill switch, ${if (isKilled) "active" else "off"}"
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isKilled) "KILL" else bandLabel,
                color = if (isKilled) palette.background else palette.textPrimary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily
            )
        }

        androidx.compose.material3.Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .testTag(sliderTag)
                .semantics { contentDescription = "$bandLabel level ${(value * 100).toInt()} percent" },
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = if (isKilled) palette.textSecondary else accentColor,
                activeTrackColor = if (isKilled) palette.textSecondary else accentColor,
                inactiveTrackColor = palette.border
            )
        )
    }
}
