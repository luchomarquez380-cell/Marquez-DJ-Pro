package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.model.PadMode
import com.example.ui.components.DjActionButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import com.example.ui.theme.SpaceGroteskFontFamily

enum class DeckToolsTab(val label: String) {
    PADS("8-PAD STUDIO"),
    LOOP_TOOLS("LOOP, KEY & TOOLS")
}

@Composable
fun DeckToolsSheet(
    deck: DeckState,
    initialTab: DeckToolsTab,
    onSelectPadMode: (PadMode) -> Unit,
    onTriggerPad: (Int) -> Unit,
    onLoopIn: () -> Unit,
    onLoopOut: () -> Unit,
    onLoopToggle: () -> Unit,
    onLoopSelectSize: (Float) -> Unit,
    onHalveLoop: () -> Unit,
    onDoubleLoop: () -> Unit,
    onBeatJump: (Float) -> Unit,
    onToggleKeyLock: () -> Unit,
    onShiftKey: (Int) -> Unit,
    onToggleSlipMode: () -> Unit,
    onNudge: (Float) -> Unit,
    onInstantDouble: () -> Unit,
    onOpenStemsForDeck: () -> Unit,
    onPickMp4Video: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalVdjPalette.current
    val accent = if (deck.deckId == DeckId.A) palette.deckA else palette.deckB
    val deckTag = deck.deckId.label.lowercase()
    var activeTab by rememberSaveable(deck.deckId, initialTab) { mutableStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 240.dp, max = 330.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceElevated, palette.surface)
                )
            )
            .padding(10.dp)
            .testTag("deck_tools_sheet_${deckTag}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header Row: Deck Name + Tabs + Stems Jump + Exit
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DECK ${deck.deckId.label} PERFORMANCE STUDIO",
                    color = accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = SpaceGroteskFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = deck.title.ifBlank { "All extra Deck ${deck.deckId.label} pads, loops, key shift & pro tools" },
                    color = palette.textSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeckToolsTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .sizeIn(minHeight = 36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) accent else palette.background)
                            .border(1.dp, if (selected) accent else palette.border, RoundedCornerShape(6.dp))
                            .clickable { activeTab = tab }
                            .padding(horizontal = 10.dp)
                            .testTag("deck_tools_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) palette.background else palette.textPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }

                Button(
                    onClick = onOpenStemsForDeck,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.fxPurple,
                        contentColor = palette.background
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.sizeIn(minHeight = 36.dp)
                ) {
                    Text("STEMS", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }

                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.cueRed,
                        contentColor = palette.background
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .sizeIn(minHeight = 36.dp)
                        .testTag("deck_tools_close_btn")
                ) {
                    Text("EXIT", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        when (activeTab) {
            DeckToolsTab.PADS -> {
                // Pad Mode Selector (HOT CUE | LOOP | BEAT ROLL — no built-in SFX sampler clutter)
                val padModes = listOf(PadMode.HOT_CUE, PadMode.LOOP, PadMode.BEAT_ROLL)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    padModes.forEach { mode ->
                        val selected = deck.padMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (selected) accent.copy(alpha = 0.25f) else palette.background)
                                .border(1.dp, if (selected) accent else palette.border, RoundedCornerShape(7.dp))
                                .clickable { onSelectPadMode(mode) }
                                .testTag("tools_pad_mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) accent else palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                }

                // Spacious 4 x 2 RGB Performance Pad Grid
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val activePadMode = deck.padMode
                    for (rowIdx in 0..1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (colIdx in 0..3) {
                                val padNum = rowIdx * 4 + colIdx + 1
                                val padColor = when (activePadMode) {
                                    PadMode.HOT_CUE -> if (deck.hotCues.getOrNull(padNum - 1)?.isSet == true) accent else palette.textSecondary
                                    PadMode.LOOP -> palette.playGreen
                                    PadMode.BEAT_ROLL -> palette.warningAmber
                                }
                                val padLabel = when (activePadMode) {
                                    PadMode.HOT_CUE -> "HOT CUE $padNum"
                                    PadMode.LOOP -> listOf("1/2 BEAT", "1 BEAT", "2 BEATS", "4 BEATS", "8 BEATS", "16 BEATS", "1/4 BEAT", "32 BEATS")[padNum - 1]
                                    PadMode.BEAT_ROLL -> listOf("ROLL 1", "ROLL 1/2", "ROLL 1/4", "ROLL 1/8", "ROLL 2", "ROLL 3/4", "ROLL 1/3", "ROLL 1/16")[padNum - 1]
                                }
                                val isLit = activePadMode == PadMode.HOT_CUE && deck.hotCues.getOrNull(padNum - 1)?.isSet == true

                                DjActionButton(
                                    label = padLabel,
                                    active = isLit,
                                    accentColor = padColor,
                                    tag = "tools_deck_${deckTag}_pad_$padNum",
                                    accessibilityLabel = "Deck ${deck.deckId.label} $padLabel",
                                    onClick = { onTriggerPad(padNum) },
                                    fontSizeSp = 10,
                                    minHeight = 48.dp,
                                    showLedStrip = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            DeckToolsTab.LOOP_TOOLS -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Row 1: Loop In / Loop Out / Active Loop / Half / Double
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        DjActionButton("LOOP IN", deck.loopInSet, palette.playGreen, "tools_loop_in", "Loop In", onLoopIn, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(1f).fillMaxHeight())
                        DjActionButton("LOOP OUT", deck.loopOutSet, palette.playGreen, "tools_loop_out", "Loop Out", onLoopOut, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(1f).fillMaxHeight())
                        DjActionButton(if (deck.loopActive) "LOOP ON" else "AUTO LOOP", deck.loopActive, palette.playGreen, "tools_loop_toggle", "Loop Toggle", onLoopToggle, fontSizeSp = 10, minHeight = 44.dp, showLedStrip = true, modifier = Modifier.weight(1.2f).fillMaxHeight())
                        DjActionButton("1/2x", false, accent, "tools_loop_half", "Halve loop", onHalveLoop, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(0.8f).fillMaxHeight())
                        DjActionButton("2x", false, accent, "tools_loop_double", "Double loop", onDoubleLoop, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(0.8f).fillMaxHeight())
                    }

                    // Row 2: Auto-Loop Beat Sizes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(0.5f to "1/2B", 1f to "1B", 2f to "2B", 4f to "4B", 8f to "8B", 16f to "16B").forEach { (beats, label) ->
                            val selected = deck.loopSizeBeats == beats && deck.loopActive
                            DjActionButton(
                                label = label,
                                active = selected,
                                accentColor = accent,
                                tag = "tools_loop_size_${label.lowercase()}",
                                accessibilityLabel = "$label loop",
                                onClick = { onLoopSelectSize(beats) },
                                fontSizeSp = 10,
                                minHeight = 44.dp,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }

                    // Row 3: Beat Jump + Key Lock + Key Shift
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        DjActionButton("<< 8B", false, accent, "tools_jump_m8", "Beat jump back 8", { onBeatJump(-8f) }, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(1f).fillMaxHeight())
                        DjActionButton("<< 4B", false, accent, "tools_jump_m4", "Beat jump back 4", { onBeatJump(-4f) }, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(1f).fillMaxHeight())
                        DjActionButton("4B >>", false, accent, "tools_jump_p4", "Beat jump forward 4", { onBeatJump(4f) }, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(1f).fillMaxHeight())
                        DjActionButton("8B >>", false, accent, "tools_jump_p8", "Beat jump forward 8", { onBeatJump(8f) }, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(1f).fillMaxHeight())
                        DjActionButton("KEY LOCK", deck.isKeyLockEnabled, accent, "tools_key_lock", "Key lock", onToggleKeyLock, fontSizeSp = 9, minHeight = 44.dp, showLedStrip = true, modifier = Modifier.weight(1.1f).fillMaxHeight())
                        DjActionButton("KEY -", false, palette.warningAmber, "tools_key_down", "Shift key down", { onShiftKey(-1) }, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(0.9f).fillMaxHeight())
                        DjActionButton("KEY +", false, palette.warningAmber, "tools_key_up", "Shift key up", { onShiftKey(1) }, fontSizeSp = 10, minHeight = 44.dp, modifier = Modifier.weight(0.9f).fillMaxHeight())
                    }

                    // Row 4: Slip Mode + Nudge + Instant Double + MP4 Load
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        DjActionButton("SLIP MODE", deck.isSlipModeEnabled, palette.cueRed, "tools_slip_mode", "Slip mode", onToggleSlipMode, fontSizeSp = 9, minHeight = 44.dp, showLedStrip = true, modifier = Modifier.weight(1.1f).fillMaxHeight())
                        DjActionButton("NUDGE -", false, accent, "tools_nudge_minus", "Nudge slower", { onNudge(-0.25f) }, fontSizeSp = 9, minHeight = 44.dp, modifier = Modifier.weight(1f).fillMaxHeight())
                        DjActionButton("NUDGE +", false, accent, "tools_nudge_plus", "Nudge faster", { onNudge(0.25f) }, fontSizeSp = 9, minHeight = 44.dp, modifier = Modifier.weight(1f).fillMaxHeight())
                        DjActionButton("INSTANT DBL", false, accent, "tools_instant_double", "Clone from opposite deck", onInstantDouble, fontSizeSp = 9, minHeight = 44.dp, modifier = Modifier.weight(1.15f).fillMaxHeight())
                        DjActionButton("LOAD MP4/TRK", deck.isVideo, palette.fxPurple, "tools_load_mp4", "Pick MP4 or track", onPickMp4Video, fontSizeSp = 9, minHeight = 44.dp, modifier = Modifier.weight(1.25f).fillMaxHeight())
                    }
                }
            }
        }
    }
}
