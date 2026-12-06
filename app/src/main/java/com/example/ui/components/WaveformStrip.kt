package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.DeckId
import com.example.model.HotCuePad
import com.example.model.StemsState
import com.example.ui.theme.LocalVdjPalette

@Composable
fun WaveformStrip(
    deckId: DeckId,
    peaks: List<Float>,
    progressFraction: Float,
    loopActive: Boolean,
    hotCues: List<HotCuePad>,
    totalSeconds: Double,
    stems: StemsState,
    accentColor: Color,
    onSeek: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val bars = if (peaks.isEmpty()) List(48) { 0.14f } else peaks

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(palette.background)
            .border(1.dp, palette.border, RoundedCornerShape(5.dp))
            .testTag("deck_${deckId.label.lowercase()}_overview_waveform")
            .semantics {
                contentDescription = "Deck ${deckId.label} overview waveform display. Tap or drag to seek."
            }
            .pointerInput(deckId) {
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
            .pointerInput(deckId) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeek((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val count = bars.size
        val step = w / count
        val barWidth = (step * 0.66f).coerceAtLeast(1.8f)
        val playheadX = (w * progressFraction.coerceIn(0f, 1f))

        if (loopActive) {
            val loopStart = (playheadX - w * 0.06f).coerceAtLeast(0f)
            val loopWidth = (w * 0.12f).coerceAtMost(w - loopStart)
            drawRect(
                color = palette.playGreen.copy(alpha = 0.24f),
                topLeft = Offset(loopStart, 0f),
                size = Size(loopWidth, h)
            )
        }

        val activeStemCount = listOf(
            !stems.vocalMuted,
            !stems.instrumentsMuted,
            !stems.bassMuted,
            !stems.drumsMuted
        ).count { it }
        val stemFactor = (0.25f + activeStemCount * 0.1875f).coerceIn(0.25f, 1f)

        bars.forEachIndexed { idx, amp ->
            val x = idx * step + (step - barWidth) / 2f
            val barH = (h * 0.84f * amp.coerceIn(0.1f, 1f) * stemFactor)
            val y = (h - barH) / 2f
            val played = x <= playheadX
            val color = when {
                peaks.isEmpty() -> palette.border.copy(alpha = 0.6f)
                played -> accentColor
                else -> accentColor.copy(alpha = 0.35f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
        }

        if (totalSeconds > 0.0) {
            hotCues.filter { it.isSet }.forEach { cue ->
                val cueFrac = (cue.positionSeconds / totalSeconds).toFloat().coerceIn(0f, 1f)
                val cx = w * cueFrac
                drawLine(
                    color = palette.cueRed,
                    start = Offset(cx, 0f),
                    end = Offset(cx, h),
                    strokeWidth = 1.8.dp.toPx()
                )
            }
        }

        drawLine(
            color = palette.textPrimary,
            start = Offset(playheadX, 0f),
            end = Offset(playheadX, h),
            strokeWidth = 2.dp.toPx()
        )
    }
}
