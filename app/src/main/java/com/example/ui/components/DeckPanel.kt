package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.model.JogMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import java.util.Locale

@Composable
fun DeckPanel(
    deck: DeckState,
    artworkBitmap: Bitmap?,
    pitchRangePercent: Float,
    onTogglePlayPause: () -> Unit,
    onCue: () -> Unit,
    onToggleSync: () -> Unit,
    onPitchChange: (Float) -> Unit,
    onToggleJogMode: () -> Unit,
    onJogTouch: (Boolean) -> Unit,
    onJogDelta: (Float) -> Unit,
    onSeek: (Float) -> Unit,
    onLoopToggle: () -> Unit,
    onOpenStems: () -> Unit,
    onOpenPadsSheet: () -> Unit,
    onOpenToolsSheet: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val accent: Color = if (deck.deckId == DeckId.A) palette.deckA else palette.deckB
    val deckTag = deck.deckId.label.lowercase()

    val hasAnyStemModified = deck.stems.vocalMuted ||
        deck.stems.instrumentsMuted ||
        deck.stems.bassMuted ||
        deck.stems.drumsMuted ||
        deck.stems.vocalLevel < 0.99f ||
        deck.stems.instrumentsLevel < 0.99f ||
        deck.stems.bassLevel < 0.99f ||
        deck.stems.drumsLevel < 0.99f

    val pulseTransition = rememberInfiniteTransition(label = "deck_${deckTag}_pulse")
    val beatPulse by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 460, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "deck_beat_pulse"
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = if (deck.isPlaying) accent.copy(alpha = 0.65f) else palette.border,
        label = "deck_border"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceElevated.copy(alpha = 0.65f), palette.surface)
                )
            )
            .border(
                width = if (palette.isHighContrast) 1.5.dp else 1.dp,
                color = animatedBorderColor,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // 1. Clean Track LCD Header
        NowPlayingHeader(
            deck = deck,
            accent = accent,
            beatAlpha = if (deck.isPlaying) beatPulse else 1f,
            onOpenLibrary = onOpenLibrary
        )

        // 2. Interactive Overview Seek Waveform
        WaveformStrip(
            deckId = deck.deckId,
            peaks = deck.waveformPeaks,
            progressFraction = deck.progressFraction,
            loopActive = deck.loopActive,
            hotCues = deck.hotCues,
            totalSeconds = deck.totalSeconds,
            stems = deck.stems,
            accentColor = accent,
            onSeek = onSeek,
            modifier = Modifier.height(13.dp)
        )

        // 3. Hero Platter Row: BIG JogWheel (with Rotating Song Artwork/Music Logo) + Tempo Fader + Big Studio Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            JogWheel(
                deckId = deck.deckId,
                angleDegrees = deck.jogAngleDegrees,
                progressFraction = deck.progressFraction,
                isPlaying = deck.isPlaying,
                jogMode = deck.jogMode,
                accentColor = accent,
                artworkBitmap = artworkBitmap,
                trackTitle = deck.title,
                onJogTouch = onJogTouch,
                onJogDelta = onJogDelta,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            val pitchNorm = ((deck.pitchPercent + pitchRangePercent) / (2f * pitchRangePercent)).coerceIn(0f, 1f)
            VerticalFader(
                value = pitchNorm,
                onValueChange = { norm ->
                    val pct = (norm * 2f - 1f) * pitchRangePercent
                    onPitchChange(pct)
                },
                accentColor = accent,
                label = "TEMPO",
                valueText = String.format(Locale.US, "%+.1f%%", deck.pitchPercent),
                tag = "deck_${deckTag}_pitch_fader",
                accessibilityLabel = "Deck ${deck.deckId.label} tempo pitch fader",
                inverted = true,
                defaultValue = 0.5f,
                faderWidth = 38.dp,
                modifier = Modifier.fillMaxHeight()
            )

            // Play-Store DJ Style Dedicated Feature Launcher Buttons (Big, Clear & Readable)
            Column(
                modifier = Modifier
                    .width(66.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                DjActionButton(
                    label = "STEMS",
                    active = hasAnyStemModified,
                    accentColor = palette.fxPurple,
                    tag = "deck_${deckTag}_stems_btn",
                    accessibilityLabel = "Open Deck ${deck.deckId.label} real-time Stem Separation Studio",
                    onClick = onOpenStems,
                    fontSizeSp = 10,
                    minHeight = 32.dp,
                    minWidth = 56.dp,
                    showLedStrip = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                DjActionButton(
                    label = "PADS",
                    active = deck.hotCues.any { it.isSet },
                    accentColor = palette.warningAmber,
                    tag = "deck_${deckTag}_pads_btn",
                    accessibilityLabel = "Open Deck ${deck.deckId.label} 8-Pad Studio",
                    onClick = onOpenPadsSheet,
                    fontSizeSp = 10,
                    minHeight = 32.dp,
                    minWidth = 56.dp,
                    showLedStrip = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                DjActionButton(
                    label = "TOOLS",
                    active = deck.isSlipModeEnabled || deck.keyShiftSemitones != 0 || deck.isVideo,
                    accentColor = accent,
                    tag = "deck_${deckTag}_tools_btn",
                    accessibilityLabel = "Open Deck ${deck.deckId.label} Loop, Key Shift and Pro Tools",
                    onClick = onOpenToolsSheet,
                    fontSizeSp = 10,
                    minHeight = 32.dp,
                    minWidth = 56.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                DjActionButton(
                    label = deck.jogMode.label,
                    active = deck.jogMode == JogMode.SCRATCH,
                    accentColor = accent,
                    tag = "deck_${deckTag}_jog_mode_btn",
                    accessibilityLabel = "Toggle Deck ${deck.deckId.label} jog wheel mode, currently ${deck.jogMode.label}",
                    onClick = onToggleJogMode,
                    fontSizeSp = 9,
                    minHeight = 32.dp,
                    minWidth = 56.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }

        // 4. Big, Unmistakable Play-Store DJ Transport Bar (PLAY / CUE / SYNC / LOOP)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            DjActionButton(
                label = if (deck.isPlaying) "PAUSE" else "PLAY",
                active = deck.isPlaying,
                accentColor = palette.playGreen,
                tag = "deck_${deckTag}_play_btn",
                accessibilityLabel = "Deck ${deck.deckId.label} ${if (deck.isPlaying) "Pause" else "Play"}",
                onClick = onTogglePlayPause,
                minHeight = 40.dp,
                fontSizeSp = 12,
                showLedStrip = true,
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .alpha(if (deck.isPlaying) beatPulse else 1f)
            )
            DjActionButton(
                label = "CUE",
                active = deck.isCueing,
                accentColor = palette.cueRed,
                tag = "deck_${deckTag}_cue_btn",
                accessibilityLabel = "Deck ${deck.deckId.label} Cue",
                onClick = onCue,
                minHeight = 40.dp,
                fontSizeSp = 11,
                showLedStrip = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            DjActionButton(
                label = "SYNC",
                active = deck.isSyncEnabled,
                accentColor = accent,
                tag = "deck_${deckTag}_sync_btn",
                accessibilityLabel = "Deck ${deck.deckId.label} Auto Sync",
                onClick = onToggleSync,
                minHeight = 40.dp,
                fontSizeSp = 11,
                showLedStrip = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            DjActionButton(
                label = if (deck.loopActive) "LP ${deck.loopSizeBeats.toInt()}" else "LOOP",
                active = deck.loopActive,
                accentColor = palette.playGreen,
                tag = "deck_${deckTag}_loop_toggle",
                accessibilityLabel = "Deck ${deck.deckId.label} Loop Toggle",
                onClick = onLoopToggle,
                minHeight = 40.dp,
                fontSizeSp = 10,
                showLedStrip = true,
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun NowPlayingHeader(
    deck: DeckState,
    accent: Color,
    beatAlpha: Float,
    onOpenLibrary: () -> Unit
) {
    val palette = LocalVdjPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(palette.background)
            .border(1.dp, palette.border, RoundedCornerShape(7.dp))
            .clickable(onClick = onOpenLibrary)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(accent.copy(alpha = beatAlpha))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (deck.isVideo) "${deck.deckId.label} MP4" else deck.deckId.label,
                color = palette.background,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = JetBrainsMonoFontFamily,
                maxLines = 1
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = deck.title.ifBlank { "Tap to load track" },
                color = palette.textPrimary,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = deck.artist.ifBlank { "Crates • Stems 2.0 • Files" },
                color = palette.textSecondary,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (deck.effectiveBpm > 0.0) String.format(Locale.US, "%.1f", deck.effectiveBpm) else "--.-",
                    color = accent,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = JetBrainsMonoFontFamily,
                    maxLines = 1
                )
                Text(
                    text = if (deck.keyShiftSemitones != 0) "${deck.musicalKey}(${if (deck.keyShiftSemitones > 0) "+" else ""}${deck.keyShiftSemitones})" else deck.musicalKey,
                    color = palette.warningAmber,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily,
                    maxLines = 1
                )
            }
            Text(
                text = "${formatSeconds(deck.elapsedSeconds)} / -${formatSeconds(deck.remainingSeconds)}",
                color = palette.textSecondary,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontFamily = JetBrainsMonoFontFamily,
                maxLines = 1
            )
        }
    }
}

fun formatSeconds(sec: Double): String {
    val total = sec.toInt().coerceAtLeast(0)
    val mins = total / 60
    val rem = total % 60
    return String.format(Locale.US, "%02d:%02d", mins, rem)
}
