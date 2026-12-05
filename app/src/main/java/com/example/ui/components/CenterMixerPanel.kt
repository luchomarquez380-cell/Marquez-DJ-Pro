package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CrossfaderCurve
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.model.EffectType
import com.example.model.MixerChannelMode
import com.example.model.MixerState
import com.example.model.StemFxTarget
import com.example.model.StemType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette

@Composable
fun CenterMixerPanel(
    deckA: DeckState,
    deckB: DeckState,
    mixer: MixerState,
    leftHandedLayout: Boolean,
    onSelectChannelMode: (MixerChannelMode) -> Unit,
    onStemLevel: (DeckId, StemType, Float) -> Unit,
    onToggleStemMute: (DeckId, StemType) -> Unit,
    onIsolateAcapella: (DeckId) -> Unit,
    onIsolateInstrumental: (DeckId) -> Unit,
    onEqHigh: (DeckId, Float) -> Unit,
    onEqMid: (DeckId, Float) -> Unit,
    onEqLow: (DeckId, Float) -> Unit,
    onToggleEqKill: (DeckId, String) -> Unit,
    onFilter: (DeckId, Float) -> Unit,
    onGain: (DeckId, Float) -> Unit,
    onVolume: (DeckId, Float) -> Unit,
    onCrossfader: (Float) -> Unit,
    onAutoFadeTo: (DeckId) -> Unit,
    onCrossfaderCurve: (CrossfaderCurve) -> Unit,
    onMasterVolume: (Float) -> Unit,
    onSelectEffect: (EffectType) -> Unit,
    onSelectEffectStemTarget: (StemFxTarget) -> Unit,
    onToggleEffect: () -> Unit,
    onEffectXy: (Float, Float, Boolean) -> Unit,
    onEffectWetDry: (Float) -> Unit,
    onEffectBeatSync: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val leftDeck = if (leftHandedLayout) deckB else deckA
    val rightDeck = if (leftHandedLayout) deckA else deckB
    val leftAccent = if (leftDeck.deckId == DeckId.A) palette.deckA else palette.deckB
    val rightAccent = if (rightDeck.deckId == DeckId.A) palette.deckA else palette.deckB

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(if (palette.isHighContrast) 1.5.dp else 1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(6.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Master Volume + EQ / STEMS 2.0 Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("MST", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Slider(
                value = mixer.masterVolume,
                onValueChange = onMasterVolume,
                modifier = Modifier
                    .weight(1f)
                    .testTag("mixer_master_volume")
                    .semantics { contentDescription = "Master output volume ${(mixer.masterVolume * 100).toInt()} percent" },
                colors = SliderDefaults.colors(
                    thumbColor = palette.textPrimary,
                    activeTrackColor = palette.textPrimary,
                    inactiveTrackColor = palette.border
                )
            )
            Text(
                text = "${(mixer.masterVolume * 100).toInt()}%",
                color = palette.textPrimary,
                fontSize = 10.sp,
                fontFamily = JetBrainsMonoFontFamily
            )
        }

        // Mixer Channel Mode Switch: STEMS 2.0 vs 3-BAND EQ
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MixerChannelMode.entries.forEach { mode ->
                val selected = mixer.channelMode == mode
                val color = if (mode == MixerChannelMode.STEMS) palette.fxPurple else palette.deckA
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) color else palette.background)
                        .border(1.dp, if (selected) color else palette.border, RoundedCornerShape(8.dp))
                        .clickable { onSelectChannelMode(mode) }
                        .testTag("mixer_mode_${mode.name.lowercase()}")
                        .semantics { contentDescription = "Mixer mode ${mode.label}" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) palette.background else palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Dual Channel Strips (Either Real-Time Stems 2.0 Separation OR Classic 3-Band EQ)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChannelStrip(
                deck = leftDeck,
                channelMode = mixer.channelMode,
                accent = leftAccent,
                onStemLevel = { stem, v -> onStemLevel(leftDeck.deckId, stem, v) },
                onToggleStemMute = { stem -> onToggleStemMute(leftDeck.deckId, stem) },
                onIsolateAcapella = { onIsolateAcapella(leftDeck.deckId) },
                onIsolateInstrumental = { onIsolateInstrumental(leftDeck.deckId) },
                onEqHigh = { onEqHigh(leftDeck.deckId, it) },
                onEqMid = { onEqMid(leftDeck.deckId, it) },
                onEqLow = { onEqLow(leftDeck.deckId, it) },
                onToggleKill = { onToggleEqKill(leftDeck.deckId, it) },
                onFilter = { onFilter(leftDeck.deckId, it) },
                onGain = { onGain(leftDeck.deckId, it) },
                onVolume = { onVolume(leftDeck.deckId, it) },
                modifier = Modifier.weight(1f)
            )
            ChannelStrip(
                deck = rightDeck,
                channelMode = mixer.channelMode,
                accent = rightAccent,
                onStemLevel = { stem, v -> onStemLevel(rightDeck.deckId, stem, v) },
                onToggleStemMute = { stem -> onToggleStemMute(rightDeck.deckId, stem) },
                onIsolateAcapella = { onIsolateAcapella(rightDeck.deckId) },
                onIsolateInstrumental = { onIsolateInstrumental(rightDeck.deckId) },
                onEqHigh = { onEqHigh(rightDeck.deckId, it) },
                onEqMid = { onEqMid(rightDeck.deckId, it) },
                onEqLow = { onEqLow(rightDeck.deckId, it) },
                onToggleKill = { onToggleEqKill(rightDeck.deckId, it) },
                onFilter = { onFilter(rightDeck.deckId, it) },
                onGain = { onGain(rightDeck.deckId, it) },
                onVolume = { onVolume(rightDeck.deckId, it) },
                modifier = Modifier.weight(1f)
            )
        }

        // Effects Panel + Interactive XY Touch FX Pad + Stem FX Routing
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(palette.background)
                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                EffectType.entries.forEach { fx ->
                    val selected = mixer.selectedEffect == fx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) palette.fxPurple.copy(alpha = 0.25f) else palette.surfaceElevated)
                            .border(1.dp, if (selected) palette.fxPurple else palette.border, RoundedCornerShape(6.dp))
                            .clickable { onSelectEffect(fx) }
                            .testTag("fx_select_${fx.name.lowercase()}")
                            .semantics { contentDescription = "Select ${fx.label} effect" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = fx.label.uppercase(),
                            color = if (selected) palette.fxPurple else palette.textSecondary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Stem FX Routing + FX On/Off + Beat Sync
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DjActionButton(
                    label = if (mixer.effectActive) "FX ON" else "FX OFF",
                    active = mixer.effectActive,
                    accentColor = palette.fxPurple,
                    tag = "fx_toggle_btn",
                    accessibilityLabel = "Toggle ${mixer.selectedEffect.label} effect",
                    onClick = onToggleEffect,
                    modifier = Modifier.weight(1.2f)
                )
                StemFxTarget.entries.forEach { target ->
                    val chosen = mixer.effectStemTarget == target
                    Box(
                        modifier = Modifier
                            .weight(0.8f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (chosen) palette.deckA.copy(alpha = 0.2f) else palette.surfaceElevated)
                            .border(1.dp, if (chosen) palette.deckA else palette.border, RoundedCornerShape(6.dp))
                            .clickable { onSelectEffectStemTarget(target) }
                            .testTag("fx_target_${target.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = target.label,
                            color = if (chosen) palette.deckA else palette.textSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Interactive XY Touch FX Pad
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surfaceElevated)
                    .border(
                        1.dp,
                        if (mixer.effectActive) palette.fxPurple else palette.border,
                        RoundedCornerShape(8.dp)
                    )
                    .testTag("fx_xy_pad")
                    .semantics {
                        contentDescription = "XY Touch FX Pad. Drag horizontally for rate, vertically for wet dry depth."
                    }
                    .pointerInput(mixer.selectedEffect) {
                        detectTapGestures(
                            onPress = { offset ->
                                val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                val ny = (1f - offset.y / size.height).coerceIn(0f, 1f)
                                onEffectXy(nx, ny, true)
                                tryAwaitRelease()
                            }
                        )
                    }
                    .pointerInput(mixer.selectedEffect) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                val ny = (1f - offset.y / size.height).coerceIn(0f, 1f)
                                onEffectXy(nx, ny, true)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                                val ny = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                                onEffectXy(nx, ny, true)
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val px = size.width * mixer.effectParamX
                    val py = size.height * (1f - mixer.effectWetDry)
                    drawLine(
                        color = palette.fxPurple.copy(alpha = 0.35f),
                        start = Offset(px, 0f),
                        end = Offset(px, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = palette.fxPurple.copy(alpha = 0.35f),
                        start = Offset(0f, py),
                        end = Offset(size.width, py),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawCircle(
                        color = if (mixer.effectActive) palette.fxPurple else palette.textSecondary,
                        radius = 8.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
                Text(
                    text = "XY FX PAD • ${mixer.selectedEffect.label.uppercase()} (${mixer.effectBeatSync})",
                    color = palette.textSecondary,
                    fontSize = 9.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Slider(
                    value = mixer.effectWetDry,
                    onValueChange = onEffectWetDry,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fx_wet_dry_slider")
                        .semantics { contentDescription = "Effect wet dry ${(mixer.effectWetDry * 100).toInt()} percent" },
                    colors = SliderDefaults.colors(
                        thumbColor = palette.fxPurple,
                        activeTrackColor = palette.fxPurple,
                        inactiveTrackColor = palette.border
                    )
                )
                listOf("1/4", "1/2", "1", "2").forEach { beat ->
                    val active = mixer.effectBeatSync == beat
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) palette.fxPurple.copy(alpha = 0.22f) else palette.surfaceElevated)
                            .border(1.dp, if (active) palette.fxPurple else palette.border, RoundedCornerShape(6.dp))
                            .clickable { onEffectBeatSync(beat) }
                            .testTag("fx_beat_$beat"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = beat,
                            color = if (active) palette.fxPurple else palette.textSecondary,
                            fontSize = 9.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Crossfader + Curve Selector + Smart Auto-Fade A<->B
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DjActionButton(
                    label = "FADE ${leftDeck.deckId.label}",
                    active = mixer.isAutoFading && mixer.crossfader < 0.5f,
                    accentColor = leftAccent,
                    tag = "mixer_autofade_left",
                    accessibilityLabel = "Auto fade crossfader to Deck ${leftDeck.deckId.label}",
                    onClick = { onAutoFadeTo(leftDeck.deckId) },
                    modifier = Modifier.weight(1f)
                )
                CrossfaderCurve.entries.forEach { curve ->
                    val selected = mixer.crossfaderCurve == curve
                    Box(
                        modifier = Modifier
                            .weight(0.85f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) palette.textPrimary else palette.surfaceElevated)
                            .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                            .clickable { onCrossfaderCurve(curve) }
                            .testTag("xfader_curve_${curve.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = curve.label.uppercase(),
                            color = if (selected) palette.background else palette.textSecondary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                DjActionButton(
                    label = "FADE ${rightDeck.deckId.label}",
                    active = mixer.isAutoFading && mixer.crossfader > 0.5f,
                    accentColor = rightAccent,
                    tag = "mixer_autofade_right",
                    accessibilityLabel = "Auto fade crossfader to Deck ${rightDeck.deckId.label}",
                    onClick = { onAutoFadeTo(rightDeck.deckId) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = leftDeck.deckId.label,
                    color = leftAccent,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp
                )
                Slider(
                    value = if (leftHandedLayout) 1f - mixer.crossfader else mixer.crossfader,
                    onValueChange = { uiVal ->
                        onCrossfader(if (leftHandedLayout) 1f - uiVal else uiVal)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mixer_crossfader")
                        .semantics { contentDescription = "Crossfader position ${(mixer.crossfader * 100).toInt()} percent" },
                    colors = SliderDefaults.colors(
                        thumbColor = palette.textPrimary,
                        activeTrackColor = palette.deckA,
                        inactiveTrackColor = palette.deckB
                    )
                )
                Text(
                    text = rightDeck.deckId.label,
                    color = rightAccent,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ChannelStrip(
    deck: DeckState,
    channelMode: MixerChannelMode,
    accent: Color,
    onStemLevel: (StemType, Float) -> Unit,
    onToggleStemMute: (StemType) -> Unit,
    onIsolateAcapella: () -> Unit,
    onIsolateInstrumental: () -> Unit,
    onEqHigh: (Float) -> Unit,
    onEqMid: (Float) -> Unit,
    onEqLow: (Float) -> Unit,
    onToggleKill: (String) -> Unit,
    onFilter: (Float) -> Unit,
    onGain: (Float) -> Unit,
    onVolume: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val tagPrefix = "ch_${deck.deckId.label.lowercase()}"

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.background)
            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "CH ${deck.deckId.label}",
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily
        )

        if (channelMode == MixerChannelMode.STEMS) {
            // Instant Acapella & Instrumental macros
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                DjActionButton(
                    label = "ACAP",
                    active = deck.stems.isAcapella,
                    accentColor = palette.fxPurple,
                    tag = "${tagPrefix}_stem_acapella",
                    accessibilityLabel = "Deck ${deck.deckId.label} isolate Acapella vocal stem",
                    onClick = onIsolateAcapella,
                    modifier = Modifier.weight(1f)
                )
                DjActionButton(
                    label = "INST",
                    active = deck.stems.isInstrumental,
                    accentColor = accent,
                    tag = "${tagPrefix}_stem_instrumental",
                    accessibilityLabel = "Deck ${deck.deckId.label} isolate Instrumental stems",
                    onClick = onIsolateInstrumental,
                    modifier = Modifier.weight(1f)
                )
            }

            // 4 Real-Time Stem Separation Strips
            StemType.entries.forEach { stem ->
                val stemColor = when (stem) {
                    StemType.VOCAL -> palette.fxPurple
                    StemType.INSTRUMENTS -> accent
                    StemType.BASS -> palette.playGreen
                    StemType.DRUMS -> palette.warningAmber
                }
                val isMuted = deck.stems.isMuted(stem)
                EqBandRow(
                    bandLabel = stem.shortLabel,
                    value = deck.stems.levelOf(stem),
                    isKilled = isMuted,
                    accentColor = stemColor,
                    sliderTag = "${tagPrefix}_stem_level_${stem.name.lowercase()}",
                    killTag = "${tagPrefix}_stem_mute_${stem.name.lowercase()}",
                    onValueChange = { onStemLevel(stem, it) },
                    onToggleKill = { onToggleStemMute(stem) }
                )
            }
        } else {
            // Classic Gain + 3-Band EQ with Kills
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("GAIN", color = palette.textSecondary, fontSize = 9.sp, modifier = Modifier.padding(end = 4.dp))
                Slider(
                    value = deck.gain,
                    onValueChange = onGain,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_gain")
                        .semantics { contentDescription = "Channel ${deck.deckId.label} gain" },
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = palette.border)
                )
            }

            EqBandRow(
                bandLabel = "HI",
                value = deck.eqHigh,
                isKilled = deck.eqHighKill,
                accentColor = accent,
                sliderTag = "${tagPrefix}_eq_high",
                killTag = "${tagPrefix}_kill_high",
                onValueChange = onEqHigh,
                onToggleKill = { onToggleKill("high") }
            )
            EqBandRow(
                bandLabel = "MID",
                value = deck.eqMid,
                isKilled = deck.eqMidKill,
                accentColor = accent,
                sliderTag = "${tagPrefix}_eq_mid",
                killTag = "${tagPrefix}_kill_mid",
                onValueChange = onEqMid,
                onToggleKill = { onToggleKill("mid") }
            )
            EqBandRow(
                bandLabel = "LOW",
                value = deck.eqLow,
                isKilled = deck.eqLowKill,
                accentColor = accent,
                sliderTag = "${tagPrefix}_eq_low",
                killTag = "${tagPrefix}_kill_low",
                onValueChange = onEqLow,
                onToggleKill = { onToggleKill("low") }
            )
        }

        // Filter
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("FLT", color = palette.warningAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 4.dp))
            Slider(
                value = deck.filter,
                onValueChange = onFilter,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_filter")
                    .semantics { contentDescription = "Channel ${deck.deckId.label} filter" },
                colors = SliderDefaults.colors(thumbColor = palette.warningAmber, activeTrackColor = palette.warningAmber, inactiveTrackColor = palette.border)
            )
        }

        // Channel Volume Fader
        VerticalFader(
            value = deck.volume,
            onValueChange = onVolume,
            accentColor = accent,
            label = "VOL",
            valueText = "${(deck.volume * 100).toInt()}%",
            tag = "${tagPrefix}_volume",
            accessibilityLabel = "Channel ${deck.deckId.label} volume fader",
            modifier = Modifier.height(92.dp)
        )
    }
}
