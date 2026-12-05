package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.model.PadMode
import com.example.model.StemType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import java.util.Locale

@Composable
fun DeckPanel(
    deck: DeckState,
    pitchRangePercent: Float,
    onTogglePlayPause: () -> Unit,
    onCue: () -> Unit,
    onToggleSync: () -> Unit,
    onToggleKeyLock: () -> Unit,
    onShiftKey: (Int) -> Unit,
    onToggleSlipMode: () -> Unit,
    onInstantDouble: () -> Unit,
    onPitchChange: (Float) -> Unit,
    onNudge: (Float) -> Unit,
    onToggleJogMode: () -> Unit,
    onJogTouch: (Boolean) -> Unit,
    onJogDelta: (Float) -> Unit,
    onLoopIn: () -> Unit,
    onLoopOut: () -> Unit,
    onLoopToggle: () -> Unit,
    onLoopSelectSize: (Float) -> Unit,
    onBeatJump: (Float) -> Unit,
    onSelectPadMode: (PadMode) -> Unit,
    onTriggerPad: (Int) -> Unit,
    onToggleStemMute: (StemType) -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val accent: Color = if (deck.deckId == DeckId.A) palette.deckA else palette.deckB
    val deckTag = deck.deckId.label.lowercase()

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(if (palette.isHighContrast) 1.5.dp else 1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // 1. Now-Playing Telemetry Header + Key Shift + Slip / Instant Double
        NowPlayingHeader(
            deck = deck,
            accent = accent,
            onShiftKey = onShiftKey,
            onToggleSlipMode = onToggleSlipMode,
            onInstantDouble = onInstantDouble,
            onOpenLibrary = onOpenLibrary
        )

        // 2. Overview Waveform + Quick 4-Stem Isolation Bar
        WaveformStrip(
            deckId = deck.deckId,
            peaks = deck.waveformPeaks,
            progressFraction = deck.progressFraction,
            loopActive = deck.loopActive,
            hotCues = deck.hotCues,
            totalSeconds = deck.totalSeconds,
            stems = deck.stems,
            accentColor = accent
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StemType.entries.forEach { stem ->
                val active = !deck.stems.isMuted(stem)
                val stemColor = when (stem) {
                    StemType.VOCAL -> palette.fxPurple
                    StemType.INSTRUMENTS -> accent
                    StemType.BASS -> palette.playGreen
                    StemType.DRUMS -> palette.warningAmber
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) stemColor.copy(alpha = 0.22f) else palette.background)
                        .border(1.dp, if (active) stemColor else palette.border, RoundedCornerShape(6.dp))
                        .clickable { onToggleStemMute(stem) }
                        .testTag("deck_${deckTag}_stem_${stem.name.lowercase()}")
                        .semantics {
                            contentDescription = "Deck ${deck.deckId.label} ${stem.label} stem ${if (active) "active" else "muted"}"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (active) stem.shortLabel else "${stem.shortLabel} X",
                        color = if (active) stemColor else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }
        }

        // 3. Platter, Loop/Jump Strip, and Pitch Fader
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                onToggleMode = onToggleJogMode,
                onJogTouch = onJogTouch,
                onJogDelta = onJogDelta,
                modifier = Modifier
                    .weight(0.95f)
                    .sizeIn(maxWidth = 128.dp, maxHeight = 128.dp)
            )

            Column(
                modifier = Modifier.weight(1.1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    DjActionButton(
                        label = "IN",
                        active = deck.loopInSet,
                        accentColor = palette.playGreen,
                        tag = "deck_${deckTag}_loop_in",
                        accessibilityLabel = "Deck ${deck.deckId.label} Loop In",
                        onClick = onLoopIn,
                        modifier = Modifier.weight(1f)
                    )
                    DjActionButton(
                        label = "OUT",
                        active = deck.loopOutSet,
                        accentColor = palette.playGreen,
                        tag = "deck_${deckTag}_loop_out",
                        accessibilityLabel = "Deck ${deck.deckId.label} Loop Out",
                        onClick = onLoopOut,
                        modifier = Modifier.weight(1f)
                    )
                    DjActionButton(
                        label = if (deck.loopActive) "LP ON" else "LOOP",
                        active = deck.loopActive,
                        accentColor = palette.playGreen,
                        tag = "deck_${deckTag}_loop_toggle",
                        accessibilityLabel = "Deck ${deck.deckId.label} Loop Toggle",
                        onClick = onLoopToggle,
                        modifier = Modifier.weight(1.15f)
                    )
                }

                // Loop size selector (1 / 2 / 4 / 8 / 16 beats)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(1f, 2f, 4f, 8f, 16f).forEach { beats ->
                        val selected = deck.loopSizeBeats == beats
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) accent.copy(alpha = 0.25f) else palette.surfaceElevated)
                                .border(1.dp, if (selected) accent else palette.border, RoundedCornerShape(6.dp))
                                .clickable { onLoopSelectSize(beats) }
                                .testTag("deck_${deckTag}_loop_${beats.toInt()}")
                                .semantics {
                                    contentDescription = "Deck ${deck.deckId.label} ${beats.toInt()} beat loop"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${beats.toInt()}",
                                color = if (selected) accent else palette.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    DjActionButton(
                        label = "<< 4",
                        active = false,
                        accentColor = accent,
                        tag = "deck_${deckTag}_jump_back",
                        accessibilityLabel = "Deck ${deck.deckId.label} Beat Jump back 4 beats",
                        onClick = { onBeatJump(-4f) },
                        modifier = Modifier.weight(1f)
                    )
                    DjActionButton(
                        label = "4 >>",
                        active = false,
                        accentColor = accent,
                        tag = "deck_${deckTag}_jump_fwd",
                        accessibilityLabel = "Deck ${deck.deckId.label} Beat Jump forward 4 beats",
                        onClick = { onBeatJump(4f) },
                        modifier = Modifier.weight(1f)
                    )
                    DjActionButton(
                        label = "KEY",
                        active = deck.isKeyLockEnabled,
                        accentColor = accent,
                        tag = "deck_${deckTag}_key_lock",
                        accessibilityLabel = "Deck ${deck.deckId.label} Key Lock",
                        onClick = onToggleKeyLock,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    DjActionButton(
                        label = "NUDGE -",
                        active = false,
                        accentColor = accent,
                        tag = "deck_${deckTag}_nudge_minus",
                        accessibilityLabel = "Deck ${deck.deckId.label} Nudge slower",
                        onClick = { onNudge(-0.25f) },
                        modifier = Modifier.weight(1f)
                    )
                    DjActionButton(
                        label = "NUDGE +",
                        active = false,
                        accentColor = accent,
                        tag = "deck_${deckTag}_nudge_plus",
                        accessibilityLabel = "Deck ${deck.deckId.label} Nudge faster",
                        onClick = { onNudge(0.25f) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Vertical Tempo / Pitch Fader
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
                modifier = Modifier.height(136.dp)
            )
        }

        // 4. 5-Mode Performance Pads (STEMS, HOT CUE, LOOP, SAMPLER, BEAT ROLL)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                PadMode.entries.forEach { mode ->
                    val selected = deck.padMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) accent.copy(alpha = 0.22f) else palette.background)
                            .border(1.dp, if (selected) accent else palette.border, RoundedCornerShape(6.dp))
                            .clickable { onSelectPadMode(mode) }
                            .testTag("deck_${deckTag}_pad_mode_${mode.name.lowercase()}")
                            .semantics {
                                contentDescription = "Deck ${deck.deckId.label} ${mode.label} pad mode"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) accent else palette.textSecondary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            for (rowIdx in 0..1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (colIdx in 0..3) {
                        val padNum = rowIdx * 4 + colIdx + 1
                        val padColor = when (deck.padMode) {
                            PadMode.STEMS -> when (padNum) {
                                1, 5, 7 -> palette.fxPurple
                                2, 6 -> accent
                                3 -> palette.playGreen
                                4 -> palette.warningAmber
                                else -> palette.textPrimary
                            }
                            PadMode.HOT_CUE -> if (deck.hotCues.getOrNull(padNum - 1)?.isSet == true) accent else palette.textSecondary
                            PadMode.LOOP -> palette.playGreen
                            PadMode.SAMPLER -> palette.fxPurple
                            PadMode.BEAT_ROLL -> palette.warningAmber
                        }
                        val padLabel = when (deck.padMode) {
                            PadMode.STEMS -> listOf(
                                "VOX MUTE", "INST MUTE", "BASS MUTE", "DRUM MUTE",
                                "ACAPELLA", "INST ONLY", "VOX ECHO", "RESET"
                            )[padNum - 1]
                            PadMode.HOT_CUE -> "CUE $padNum"
                            PadMode.LOOP -> listOf("1/2", "1B", "2B", "4B", "8B", "16B", "1/4", "32B")[padNum - 1]
                            PadMode.SAMPLER -> "SMP $padNum"
                            PadMode.BEAT_ROLL -> listOf("1", "1/2", "1/4", "1/8", "2", "3/4", "1/3", "1/16")[padNum - 1]
                        }
                        val isLit = when (deck.padMode) {
                            PadMode.STEMS -> when (padNum) {
                                1 -> deck.stems.vocalMuted
                                2 -> deck.stems.instrumentsMuted
                                3 -> deck.stems.bassMuted
                                4 -> deck.stems.drumsMuted
                                5 -> deck.stems.isAcapella
                                6 -> deck.stems.isInstrumental
                                else -> false
                            }
                            PadMode.HOT_CUE -> deck.hotCues.getOrNull(padNum - 1)?.isSet == true
                            else -> false
                        }

                        DjActionButton(
                            label = padLabel,
                            active = isLit,
                            accentColor = padColor,
                            tag = "deck_${deckTag}_pad_$padNum",
                            accessibilityLabel = "Deck ${deck.deckId.label} ${deck.padMode.label} pad $padLabel",
                            onClick = { onTriggerPad(padNum) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. Primary Transport Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            DjActionButton(
                label = if (deck.isPlaying) "PAUSE" else "PLAY",
                active = deck.isPlaying,
                accentColor = palette.playGreen,
                tag = "deck_${deckTag}_play_btn",
                accessibilityLabel = "Deck ${deck.deckId.label} ${if (deck.isPlaying) "Pause" else "Play"}",
                onClick = onTogglePlayPause,
                minHeight = 50.dp,
                modifier = Modifier.weight(1.35f)
            )
            DjActionButton(
                label = "CUE",
                active = deck.isCueing,
                accentColor = palette.cueRed,
                tag = "deck_${deckTag}_cue_btn",
                accessibilityLabel = "Deck ${deck.deckId.label} Cue",
                onClick = onCue,
                minHeight = 50.dp,
                modifier = Modifier.weight(1f)
            )
            DjActionButton(
                label = "SYNC",
                active = deck.isSyncEnabled,
                accentColor = accent,
                tag = "deck_${deckTag}_sync_btn",
                accessibilityLabel = "Deck ${deck.deckId.label} Auto Sync",
                onClick = onToggleSync,
                minHeight = 50.dp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NowPlayingHeader(
    deck: DeckState,
    accent: Color,
    onShiftKey: (Int) -> Unit,
    onToggleSlipMode: () -> Unit,
    onInstantDouble: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    val palette = LocalVdjPalette.current
    val deckTag = deck.deckId.label.lowercase()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.background)
            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenLibrary),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = deck.deckId.label,
                            color = palette.background,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                    Text(
                        text = deck.title.ifBlank { "Tap to load track" },
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = deck.artist.ifBlank { "Stems 2.0 Ready" },
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = if (deck.effectiveBpm > 0.0) String.format(Locale.US, "%.1f BPM", deck.effectiveBpm) else "--.- BPM",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                    Text(
                        text = if (deck.keyShiftSemitones != 0) "${deck.musicalKey}(${if (deck.keyShiftSemitones > 0) "+" else ""}${deck.keyShiftSemitones})" else deck.musicalKey,
                        color = palette.warningAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
                Text(
                    text = "${formatSeconds(deck.elapsedSeconds)} / -${formatSeconds(deck.remainingSeconds)}",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }
        }

        // Pro Deck Tools Row: Key Shift -, Key Shift +, Slip Mode, Instant Double
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DjActionButton(
                label = "KEY -",
                active = false,
                accentColor = palette.warningAmber,
                tag = "deck_${deckTag}_key_down",
                accessibilityLabel = "Deck ${deck.deckId.label} shift key down 1 semitone",
                onClick = { onShiftKey(-1) },
                modifier = Modifier.weight(1f)
            )
            DjActionButton(
                label = "KEY +",
                active = false,
                accentColor = palette.warningAmber,
                tag = "deck_${deckTag}_key_up",
                accessibilityLabel = "Deck ${deck.deckId.label} shift key up 1 semitone",
                onClick = { onShiftKey(1) },
                modifier = Modifier.weight(1f)
            )
            DjActionButton(
                label = "SLIP",
                active = deck.isSlipModeEnabled,
                accentColor = palette.cueRed,
                tag = "deck_${deckTag}_slip_btn",
                accessibilityLabel = "Deck ${deck.deckId.label} Slip Mode",
                onClick = onToggleSlipMode,
                modifier = Modifier.weight(1f)
            )
            DjActionButton(
                label = "DBL",
                active = false,
                accentColor = accent,
                tag = "deck_${deckTag}_double_btn",
                accessibilityLabel = "Deck ${deck.deckId.label} Instant Double from opposite deck",
                onClick = onInstantDouble,
                modifier = Modifier.weight(1f)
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
