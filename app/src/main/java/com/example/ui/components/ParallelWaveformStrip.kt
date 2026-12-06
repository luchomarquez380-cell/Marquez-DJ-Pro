package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import com.example.util.CamelotKeyHelper
import java.util.Locale
import kotlin.math.abs

/**
 * VirtualDJ-style stacked parallel dual-deck scrolling waveforms with live beat-phase
 * alignment bar, Camelot Harmonic Key Match indicator, stem-aware spectrum coloring,
 * and direct tap/drag playhead seeking on each lane.
 */
@Composable
fun ParallelWaveformStrip(
    deckA: DeckState,
    deckB: DeckState,
    leftHandedLayout: Boolean,
    onSeekDeck: (DeckId, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val topDeck = if (leftHandedLayout) deckB else deckA
    val bottomDeck = if (leftHandedLayout) deckA else deckB
    val topColor = if (leftHandedLayout) palette.deckB else palette.deckA
    val bottomColor = if (leftHandedLayout) palette.deckA else palette.deckB

    val keyMatch = CamelotKeyHelper.evaluateMatch(deckA.musicalKey, deckB.musicalKey)
    val bpmDiff = if (deckA.effectiveBpm > 0.0 && deckB.effectiveBpm > 0.0) {
        deckA.effectiveBpm - deckB.effectiveBpm
    } else null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceElevated.copy(alpha = 0.85f), palette.surface)
                )
            )
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("parallel_waveform_strip")
            .semantics {
                contentDescription = "Dual parallel scrolling waveforms for Deck A and Deck B. Tap or drag a lane to seek."
            },
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Phase & Harmonic Key Match Telemetry Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${topDeck.deckId.label}: ${topDeck.title.ifBlank { "Ready" }}",
                color = topColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (bpmDiff != null) {
                    val synced = abs(bpmDiff) < 0.15
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (synced) palette.playGreen.copy(alpha = 0.16f)
                                else palette.warningAmber.copy(alpha = 0.14f)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (synced) "● PHASE LOCK" else String.format(Locale.US, "Δ %+.1f BPM", bpmDiff),
                            color = if (synced) palette.playGreen else palette.warningAmber,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (keyMatch.isCompatible) palette.playGreen.copy(alpha = 0.18f)
                            else palette.background
                        )
                        .border(
                            1.dp,
                            if (keyMatch.isCompatible) palette.playGreen.copy(alpha = 0.8f) else palette.border,
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = keyMatch.label,
                        color = if (keyMatch.isCompatible) palette.playGreen else palette.textSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "${bottomDeck.deckId.label}: ${bottomDeck.title.ifBlank { "Ready" }}",
                    color = bottomColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Stacked Dual Interactive Scrolling Waveform Glass Bay
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.background)
                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                .pointerInput(topDeck.deckId, bottomDeck.deckId) {
                    detectTapGestures { offset ->
                        val targetDeck = if (offset.y < size.height / 2f) topDeck.deckId else bottomDeck.deckId
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeekDeck(targetDeck, frac)
                    }
                }
                .pointerInput(topDeck.deckId, bottomDeck.deckId) {
                    var activeDeck = topDeck.deckId
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            activeDeck = if (start.y < size.height / 2f) topDeck.deckId else bottomDeck.deckId
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeekDeck(activeDeck, frac)
                        }
                    )
                }
        ) {
            val w = size.width
            val h = size.height
            val midY = h / 2f
            val centerX = w / 2f

            // Subtle ambient glow behind center playhead
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.textPrimary.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startX = centerX - 28.dp.toPx(),
                    endX = centerX + 28.dp.toPx()
                ),
                topLeft = Offset(centerX - 28.dp.toPx(), 0f),
                size = Size(56.dp.toPx(), h)
            )

            // Draw beatgrid vertical ticks scrolling relative to progress
            val tickCount = 16
            val tickSpacing = w / tickCount
            val phaseOffset = ((topDeck.progressFraction * 64f) % 1f) * tickSpacing
            for (i in 0..tickCount) {
                val tx = i * tickSpacing - phaseOffset
                if (tx in 0f..w) {
                    val isDownbeat = i % 4 == 0
                    drawLine(
                        color = if (isDownbeat) palette.textSecondary.copy(alpha = 0.4f) else palette.border.copy(alpha = 0.35f),
                        start = Offset(tx, 0f),
                        end = Offset(tx, h),
                        strokeWidth = if (isDownbeat) 1.3.dp.toPx() else 0.8.dp.toPx()
                    )
                }
            }

            // Draw Top Deck Lane
            drawScrollingLane(
                deck = topDeck,
                laneTop = 2f,
                laneHeight = midY - 4f,
                baseColor = topColor,
                vocalColor = palette.fxPurple,
                drumColor = palette.warningAmber,
                mutedColor = palette.border.copy(alpha = 0.4f)
            )

            // Center divider
            drawLine(
                color = palette.border,
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.dp.toPx()
            )

            // Draw Bottom Deck Lane
            drawScrollingLane(
                deck = bottomDeck,
                laneTop = midY + 2f,
                laneHeight = midY - 4f,
                baseColor = bottomColor,
                vocalColor = palette.fxPurple,
                drumColor = palette.warningAmber,
                mutedColor = palette.border.copy(alpha = 0.4f)
            )

            // Glowing Center Playhead Needle across both stacked lanes
            drawLine(
                color = palette.textPrimary.copy(alpha = 0.25f),
                start = Offset(centerX, 0f),
                end = Offset(centerX, h),
                strokeWidth = 5.dp.toPx()
            )
            drawLine(
                color = palette.textPrimary,
                start = Offset(centerX, 0f),
                end = Offset(centerX, h),
                strokeWidth = 1.8.dp.toPx()
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawScrollingLane(
    deck: DeckState,
    laneTop: Float,
    laneHeight: Float,
    baseColor: Color,
    vocalColor: Color,
    drumColor: Color,
    mutedColor: Color
) {
    val peaks = if (deck.waveformPeaks.isEmpty()) List(64) { 0.14f } else deck.waveformPeaks
    val visibleBars = 52
    val step = size.width / visibleBars
    val barW = (step * 0.66f).coerceAtLeast(2f)
    val startIndex = (deck.progressFraction * peaks.size).toInt() - (visibleBars / 2)

    val stems = deck.stems
    val lowEnergyFactor = if (stems.bassMuted && stems.drumsMuted) 0.22f else 1f
    val highEnergyFactor = if (stems.vocalMuted && stems.instrumentsMuted) 0.25f else 1f

    for (i in 0 until visibleBars) {
        val sampleIdx = startIndex + i
        val amp = if (sampleIdx in peaks.indices) peaks[sampleIdx] else 0.1f
        val x = i * step + (step - barW) / 2f

        val stemScale = ((lowEnergyFactor + highEnergyFactor) * 0.5f).coerceIn(0.2f, 1f)
        val totalBarH = (laneHeight * 0.92f * amp * stemScale).coerceAtLeast(2f)
        val y = laneTop + (laneHeight - totalBarH) / 2f

        val barColor = when {
            deck.waveformPeaks.isEmpty() -> mutedColor
            !stems.vocalMuted && stems.drumsMuted && stems.bassMuted -> vocalColor
            stems.vocalMuted && (!stems.drumsMuted || !stems.bassMuted) -> drumColor
            else -> baseColor
        }

        drawRoundRect(
            color = if (i < visibleBars / 2) barColor.copy(alpha = 0.65f) else barColor,
            topLeft = Offset(x, y),
            size = Size(barW, totalBarH),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )
    }
}
