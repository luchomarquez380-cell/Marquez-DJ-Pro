package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import com.example.util.CamelotKeyHelper
import java.util.Locale
import kotlin.math.abs

/**
 * VirtualDJ-style stacked parallel dual-deck scrolling waveforms with live beat-phase
 * alignment bar and Camelot Harmonic Key Match indicator.
 */
@Composable
fun ParallelWaveformStrip(
    deckA: DeckState,
    deckB: DeckState,
    leftHandedLayout: Boolean,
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
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("parallel_waveform_strip")
            .semantics {
                contentDescription = "Dual parallel scrolling waveforms for Deck A and Deck B"
            },
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Phase & Harmonic Key Match Telemetry Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${topDeck.deckId.label}: ${topDeck.title.ifBlank { "Ready" }}",
                color = topColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (bpmDiff != null) {
                    val synced = abs(bpmDiff) < 0.15
                    Text(
                        text = if (synced) "BEAT LOCKED" else String.format(Locale.US, "Δ %+.1f BPM", bpmDiff),
                        color = if (synced) palette.playGreen else palette.warningAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (keyMatch.isCompatible) palette.playGreen.copy(alpha = 0.2f)
                            else palette.surfaceElevated
                        )
                        .border(
                            1.dp,
                            if (keyMatch.isCompatible) palette.playGreen else palette.border,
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
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Stacked Dual Scrolling Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.background)
                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
        ) {
            val w = size.width
            val h = size.height
            val midY = h / 2f
            val centerX = w / 2f

            // Draw beatgrid vertical ticks scrolling relative to progress
            val tickCount = 16
            val tickSpacing = w / tickCount
            val phaseOffset = ((topDeck.progressFraction * 64f) % 1f) * tickSpacing
            for (i in 0..tickCount) {
                val tx = i * tickSpacing - phaseOffset
                if (tx in 0f..w) {
                    drawLine(
                        color = palette.border.copy(alpha = 0.45f),
                        start = Offset(tx, 0f),
                        end = Offset(tx, h),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            // Draw Top Deck Lane (scrolling around center playhead)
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

            // Center Playhead Needle across both stacked lanes
            drawLine(
                color = palette.textPrimary,
                start = Offset(centerX, 0f),
                end = Offset(centerX, h),
                strokeWidth = 2.dp.toPx()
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
    val visibleBars = 48
    val step = size.width / visibleBars
    val barW = (step * 0.68f).coerceAtLeast(2f)
    val startIndex = (deck.progressFraction * peaks.size).toInt() - (visibleBars / 2)

    val stems = deck.stems
    val lowEnergyFactor = if (stems.bassMuted && stems.drumsMuted) 0.2f else 1f
    val highEnergyFactor = if (stems.vocalMuted && stems.instrumentsMuted) 0.25f else 1f

    for (i in 0 until visibleBars) {
        val sampleIdx = startIndex + i
        val amp = if (sampleIdx in peaks.indices) peaks[sampleIdx] else 0.1f
        val x = i * step + (step - barW) / 2f

        // Modulate height by active stems so real-time stem separation reflects on waveform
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
            color = barColor,
            topLeft = Offset(x, y),
            size = Size(barW, totalBarH),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )
    }
}
