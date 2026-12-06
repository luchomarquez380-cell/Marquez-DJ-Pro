package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CrossfaderCurve
import com.example.model.CrossoverMode
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.model.EffectType
import com.example.model.MixerChannelMode
import com.example.model.MixerState
import com.example.model.StemFxTarget
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import java.util.Locale

/**
 * Clean Pro-Club Center Mixer: strictly 3-Band EQ / Gain / Filter / Volume, FX, Crossover,
 * Headphone PFL, Master Gain, and Crossfader. Zero Video Monitor and Zero Sampler buttons inside
 * the knobs area so controls stay big, sharp, and collision-free.
 */
@Composable
fun CenterMixerPanel(
    deckA: DeckState,
    deckB: DeckState,
    mixer: MixerState,
    tapBpm: Double?,
    leftHandedLayout: Boolean,
    onSelectChannelMode: (MixerChannelMode) -> Unit,
    onTogglePfl: (DeckId) -> Unit,
    onTapBpm: () -> Unit,
    onCenterCrossfader: () -> Unit,
    onCrossoverMode: (CrossoverMode) -> Unit,
    onCrossoverLowHz: (Float) -> Unit,
    onCrossoverHighHz: (Float) -> Unit,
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
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceElevated.copy(alpha = 0.65f), palette.surface)
                )
            )
            .border(
                width = if (palette.isHighContrast) 1.5.dp else 1.dp,
                color = palette.border,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 1. Clean 3-Bay Switcher: EQ | FX | X-OVR (large, clear tabs — no Video or Sampler in knobs)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                MixerChannelMode.EQ,
                MixerChannelMode.FX,
                MixerChannelMode.CROSSOVER
            ).forEach { mode ->
                val selected = mixer.channelMode == mode
                val color = when (mode) {
                    MixerChannelMode.EQ -> palette.deckA
                    MixerChannelMode.FX -> palette.cueRed
                    MixerChannelMode.CROSSOVER -> palette.warningAmber
                }
                val shortLabel = when (mode) {
                    MixerChannelMode.EQ -> "EQ"
                    MixerChannelMode.FX -> "FX"
                    MixerChannelMode.CROSSOVER -> "X-OVR"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) color else palette.background)
                        .border(1.dp, if (selected) color else palette.border, RoundedCornerShape(6.dp))
                        .clickable { onSelectChannelMode(mode) }
                        .testTag("mixer_mode_${mode.name.lowercase()}")
                        .semantics { contentDescription = "Mixer mode ${mode.label}" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shortLabel,
                        color = if (selected) palette.background else palette.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = JetBrainsMonoFontFamily,
                        maxLines = 1
                    )
                }
            }
        }

        // 2. Clean 3-Button Booth Cue & Tap Bar (PFL A | TAP BPM | PFL B)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DjActionButton(
                label = "PFL ${leftDeck.deckId.label}",
                active = leftDeck.isPflActive,
                accentColor = leftAccent,
                tag = "center_pfl_${leftDeck.deckId.label.lowercase()}",
                accessibilityLabel = "Headphone cue PFL Deck ${leftDeck.deckId.label}",
                onClick = { onTogglePfl(leftDeck.deckId) },
                fontSizeSp = 9,
                minHeight = 24.dp,
                minWidth = 36.dp,
                showLedStrip = true,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            DjActionButton(
                label = if (tapBpm != null) String.format(Locale.US, "%.0f BPM", tapBpm) else "TAP BPM",
                active = tapBpm != null,
                accentColor = palette.warningAmber,
                tag = "center_tap_bpm_btn",
                accessibilityLabel = "Tap BPM counter",
                onClick = onTapBpm,
                fontSizeSp = 9,
                minHeight = 24.dp,
                minWidth = 44.dp,
                modifier = Modifier.weight(1.1f).fillMaxHeight()
            )
            DjActionButton(
                label = "PFL ${rightDeck.deckId.label}",
                active = rightDeck.isPflActive,
                accentColor = rightAccent,
                tag = "center_pfl_${rightDeck.deckId.label.lowercase()}",
                accessibilityLabel = "Headphone cue PFL Deck ${rightDeck.deckId.label}",
                onClick = { onTogglePfl(rightDeck.deckId) },
                fontSizeSp = 9,
                minHeight = 24.dp,
                minWidth = 36.dp,
                showLedStrip = true,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        // 3. Dedicated Center Mixer Stage (EQ | FX | X-OVR)
        AnimatedContent(
            targetState = mixer.channelMode,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = "mixer_center_stage"
        ) { mode ->
            when (mode) {
                MixerChannelMode.FX -> {
                    FxBayPanel(
                        mixer = mixer,
                        onToggleEffect = onToggleEffect,
                        onSelectEffect = onSelectEffect,
                        onSelectEffectStemTarget = onSelectEffectStemTarget,
                        onEffectXy = onEffectXy,
                        onEffectBeatSync = onEffectBeatSync,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                MixerChannelMode.CROSSOVER -> {
                    CrossoverPanel(
                        deckA = leftDeck,
                        deckB = rightDeck,
                        leftAccent = leftAccent,
                        rightAccent = rightAccent,
                        mixer = mixer,
                        onCrossoverMode = onCrossoverMode,
                        onLowHz = onCrossoverLowHz,
                        onHighHz = onCrossoverHighHz,
                        onVolume = onVolume,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                MixerChannelMode.EQ -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ChannelStrip(
                            deck = leftDeck,
                            accent = leftAccent,
                            onEqHigh = { onEqHigh(leftDeck.deckId, it) },
                            onEqMid = { onEqMid(leftDeck.deckId, it) },
                            onEqLow = { onEqLow(leftDeck.deckId, it) },
                            onToggleKill = { onToggleEqKill(leftDeck.deckId, it) },
                            onFilter = { onFilter(leftDeck.deckId, it) },
                            onGain = { onGain(leftDeck.deckId, it) },
                            onVolume = { onVolume(leftDeck.deckId, it) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        // Center 3-Bar Stereo LED VU Bridge
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.background)
                                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                                .padding(horizontal = 3.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val masterPlaying = deckA.isPlaying || deckB.isPlaying
                            val masterGain = (
                                (if (deckA.isPlaying) deckA.volume else 0f) +
                                    (if (deckB.isPlaying) deckB.volume else 0f)
                                ).coerceAtMost(1f) * mixer.masterVolume

                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                VuMeterBar(
                                    isPlaying = leftDeck.isPlaying,
                                    channelGain = leftDeck.volume * leftDeck.gain,
                                    label = leftDeck.deckId.label,
                                    modifier = Modifier.fillMaxHeight()
                                )
                                VuMeterBar(
                                    isPlaying = masterPlaying,
                                    channelGain = masterGain,
                                    label = "M",
                                    modifier = Modifier.fillMaxHeight()
                                )
                                VuMeterBar(
                                    isPlaying = rightDeck.isPlaying,
                                    channelGain = rightDeck.volume * rightDeck.gain,
                                    label = rightDeck.deckId.label,
                                    modifier = Modifier.fillMaxHeight()
                                )
                            }
                        }

                        ChannelStrip(
                            deck = rightDeck,
                            accent = rightAccent,
                            onEqHigh = { onEqHigh(rightDeck.deckId, it) },
                            onEqMid = { onEqMid(rightDeck.deckId, it) },
                            onEqLow = { onEqLow(rightDeck.deckId, it) },
                            onToggleKill = { onToggleEqKill(rightDeck.deckId, it) },
                            onFilter = { onFilter(rightDeck.deckId, it) },
                            onGain = { onGain(rightDeck.deckId, it) },
                            onVolume = { onVolume(rightDeck.deckId, it) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }

        // 4. Readable Master Output Gain Bar
        MasterGainBar(
            masterVolume = mixer.masterVolume,
            onMasterVolume = onMasterVolume
        )

        // 5. Crossfader + Curve + Auto-Fade + Center Reset
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(palette.background)
                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DjActionButton(
                    label = "◀${leftDeck.deckId.label}",
                    active = mixer.isAutoFading && mixer.crossfader < 0.5f,
                    accentColor = leftAccent,
                    tag = "mixer_autofade_left",
                    accessibilityLabel = "Auto fade crossfader to Deck ${leftDeck.deckId.label}",
                    onClick = { onAutoFadeTo(leftDeck.deckId) },
                    fontSizeSp = 9,
                    minHeight = 20.dp,
                    minWidth = 24.dp,
                    modifier = Modifier.weight(0.8f).fillMaxHeight()
                )
                CrossfaderCurve.entries.forEach { curve ->
                    val selected = mixer.crossfaderCurve == curve
                    val shortCurve = when (curve) {
                        CrossfaderCurve.SMOOTH -> "SMTH"
                        CrossfaderCurve.SHARP -> "SHRP"
                        CrossfaderCurve.CUT -> "CUT"
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (selected) palette.textPrimary else palette.surfaceElevated)
                            .border(1.dp, palette.border, RoundedCornerShape(5.dp))
                            .clickable { onCrossfaderCurve(curve) }
                            .testTag("xfader_curve_${curve.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shortCurve,
                            color = if (selected) palette.background else palette.textSecondary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                DjActionButton(
                    label = "CTR",
                    active = mixer.crossfader in 0.48f..0.52f,
                    accentColor = palette.textPrimary,
                    tag = "mixer_center_xfader_btn",
                    accessibilityLabel = "Center crossfader to 50 percent",
                    onClick = onCenterCrossfader,
                    fontSizeSp = 9,
                    minHeight = 20.dp,
                    minWidth = 26.dp,
                    modifier = Modifier.weight(0.85f).fillMaxHeight()
                )
                DjActionButton(
                    label = "${rightDeck.deckId.label}▶",
                    active = mixer.isAutoFading && mixer.crossfader > 0.5f,
                    accentColor = rightAccent,
                    tag = "mixer_autofade_right",
                    accessibilityLabel = "Auto fade crossfader to Deck ${rightDeck.deckId.label}",
                    onClick = { onAutoFadeTo(rightDeck.deckId) },
                    fontSizeSp = 9,
                    minHeight = 20.dp,
                    minWidth = 24.dp,
                    modifier = Modifier.weight(0.8f).fillMaxHeight()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = leftDeck.deckId.label,
                    color = leftAccent,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
                HardwareCrossfader(
                    value = if (leftHandedLayout) 1f - mixer.crossfader else mixer.crossfader,
                    onValueChange = { uiVal ->
                        onCrossfader(if (leftHandedLayout) 1f - uiVal else uiVal)
                    },
                    leftColor = leftAccent,
                    rightColor = rightAccent,
                    tag = "mixer_crossfader",
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = rightDeck.deckId.label,
                    color = rightAccent,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun MasterGainBar(
    masterVolume: Float,
    onMasterVolume: (Float) -> Unit
) {
    val palette = LocalVdjPalette.current
    var barWidthPx by remember { mutableIntStateOf(1) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(palette.background)
            .border(1.dp, palette.border, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "MST",
            color = palette.textSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = JetBrainsMonoFontFamily
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(14.dp)
                .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
                .testTag("mixer_master_volume")
                .semantics {
                    contentDescription = "Master output volume ${(masterVolume * 100).toInt()} percent"
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { onMasterVolume(0.85f) },
                        onTap = { offset ->
                            onMasterVolume((offset.x / barWidthPx.toFloat()).coerceIn(0f, 1f))
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onMasterVolume((change.position.x / barWidthPx.toFloat()).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                if (w <= 2f || h <= 2f) return@Canvas
                val barH = 4.dp.toPx()
                val topY = (h - barH) / 2f
                drawRoundRect(
                    color = palette.surfaceElevated,
                    topLeft = Offset(0f, topY),
                    size = Size(w, barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                )
                val fillW = (w * masterVolume.coerceIn(0f, 1f)).coerceAtLeast(1f)
                drawRoundRect(
                    color = palette.playGreen,
                    topLeft = Offset(0f, topY),
                    size = Size(fillW, barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                )
                drawCircle(
                    color = palette.textPrimary,
                    radius = 5.dp.toPx(),
                    center = Offset(fillW.coerceIn(5.dp.toPx(), w - 5.dp.toPx()), h / 2f)
                )
            }
        }
        Text(
            text = "${(masterVolume * 100).toInt()}%",
            color = palette.textPrimary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily
        )
    }
}

@Composable
private fun FxBayPanel(
    mixer: MixerState,
    onToggleEffect: () -> Unit,
    onSelectEffect: (EffectType) -> Unit,
    onSelectEffectStemTarget: (StemFxTarget) -> Unit,
    onEffectXy: (Float, Float, Boolean) -> Unit,
    onEffectBeatSync: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.background)
            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DjActionButton(
                label = if (mixer.effectActive) "FX ON" else "FX",
                active = mixer.effectActive,
                accentColor = palette.fxPurple,
                tag = "fx_toggle_btn",
                accessibilityLabel = "Toggle ${mixer.selectedEffect.label} effect",
                onClick = onToggleEffect,
                fontSizeSp = 9,
                minHeight = 24.dp,
                minWidth = 32.dp,
                modifier = Modifier.weight(1.1f).fillMaxHeight()
            )
            EffectType.entries.forEach { fx ->
                val selected = mixer.selectedEffect == fx
                val shortFx = when (fx) {
                    EffectType.ECHO -> "ECHO"
                    EffectType.REVERB -> "REV"
                    EffectType.FLANGER -> "FLNG"
                    EffectType.FILTER_SWEEP -> "SWP"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) palette.fxPurple.copy(alpha = 0.24f) else palette.surfaceElevated)
                        .border(1.dp, if (selected) palette.fxPurple else palette.border, RoundedCornerShape(5.dp))
                        .clickable { onSelectEffect(fx) }
                        .testTag("fx_select_${fx.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shortFx,
                        color = if (selected) palette.fxPurple else palette.textSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StemFxTarget.entries.forEach { target ->
                val chosen = mixer.effectStemTarget == target
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (chosen) palette.deckA.copy(alpha = 0.22f) else palette.surfaceElevated)
                        .border(1.dp, if (chosen) palette.deckA else palette.border, RoundedCornerShape(5.dp))
                        .clickable { onSelectEffectStemTarget(target) }
                        .testTag("fx_target_${target.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = target.label,
                        color = if (chosen) palette.deckA else palette.textSecondary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            listOf("1/4", "1/2", "1", "2").forEach { beat ->
                val active = mixer.effectBeatSync == beat
                Box(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (active) palette.fxPurple.copy(alpha = 0.24f) else palette.surfaceElevated)
                        .border(1.dp, if (active) palette.fxPurple else palette.border, RoundedCornerShape(5.dp))
                        .clickable { onEffectBeatSync(beat) }
                        .testTag("fx_beat_$beat"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = beat,
                        color = if (active) palette.fxPurple else palette.textSecondary,
                        fontSize = 8.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (mixer.effectActive) palette.fxPurple.copy(alpha = 0.18f) else palette.surfaceElevated,
                            palette.surface
                        )
                    )
                )
                .border(
                    1.dp,
                    if (mixer.effectActive) palette.fxPurple else palette.border,
                    RoundedCornerShape(6.dp)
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
                if (size.width <= 2f || size.height <= 2f) return@Canvas
                val px = size.width * mixer.effectParamX
                val py = size.height * (1f - mixer.effectWetDry)
                drawLine(
                    color = palette.fxPurple.copy(alpha = 0.32f),
                    start = Offset(px, 0f),
                    end = Offset(px, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = palette.fxPurple.copy(alpha = 0.32f),
                    start = Offset(0f, py),
                    end = Offset(size.width, py),
                    strokeWidth = 1.dp.toPx()
                )
                drawCircle(
                    color = (if (mixer.effectActive) palette.fxPurple else palette.textSecondary).copy(alpha = 0.28f),
                    radius = 14.dp.toPx(),
                    center = Offset(px, py)
                )
                drawCircle(
                    color = if (mixer.effectActive) palette.fxPurple else palette.textSecondary,
                    radius = 6.dp.toPx(),
                    center = Offset(px, py)
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${mixer.selectedEffect.label.uppercase()} • ${mixer.effectStemTarget.label}",
                    color = palette.textPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily
                )
                Text(
                    text = "WET ${(mixer.effectWetDry * 100).toInt()}% • ${mixer.effectBeatSync}B",
                    color = palette.fxPurple,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }
        }
    }
}

@Composable
private fun CrossoverPanel(
    deckA: DeckState,
    deckB: DeckState,
    leftAccent: Color,
    rightAccent: Color,
    mixer: MixerState,
    onCrossoverMode: (CrossoverMode) -> Unit,
    onLowHz: (Float) -> Unit,
    onHighHz: (Float) -> Unit,
    onVolume: (DeckId, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val lowNorm = ((mixer.crossoverLowHz - 70f) / (650f - 70f)).coerceIn(0f, 1f)
    val highNorm = ((mixer.crossoverHighHz - 1400f) / (8000f - 1400f)).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.background)
            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "3-BAND CROSSOVER • ${mixer.crossoverLowHz.toInt()}Hz / ${(mixer.crossoverHighHz / 1000f).let { String.format(Locale.US, "%.1fkHz", it) }}",
            color = palette.warningAmber,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily,
            maxLines = 1
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            CrossoverMode.entries.forEach { mode ->
                val selected = mixer.crossoverMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) palette.warningAmber.copy(alpha = 0.25f) else palette.surfaceElevated)
                        .border(1.dp, if (selected) palette.warningAmber else palette.border, RoundedCornerShape(5.dp))
                        .clickable { onCrossoverMode(mode) }
                        .testTag("xover_mode_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) palette.warningAmber else palette.textSecondary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VerticalFader(
                value = deckA.volume,
                onValueChange = { onVolume(deckA.deckId, it) },
                accentColor = leftAccent,
                label = "CH ${deckA.deckId.label}",
                valueText = "${(deckA.volume * 100).toInt()}%",
                tag = "xover_vol_left",
                accessibilityLabel = "Channel ${deckA.deckId.label} volume",
                defaultValue = 0.85f,
                faderWidth = 36.dp,
                modifier = Modifier.fillMaxHeight()
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RotaryKnob(
                    value = lowNorm,
                    onValueChange = { norm -> onLowHz(70f + norm * (650f - 70f)) },
                    label = "${mixer.crossoverLowHz.toInt()}Hz",
                    accentColor = palette.playGreen,
                    tag = "xover_low_hz_knob",
                    accessibilityLabel = "Low-Mid crossover frequency",
                    knobSize = 26.dp,
                    defaultValue = 0.31f,
                    bipolar = false
                )
                RotaryKnob(
                    value = highNorm,
                    onValueChange = { norm -> onHighHz(1400f + norm * (8000f - 1400f)) },
                    label = String.format(Locale.US, "%.1fk", mixer.crossoverHighHz / 1000f),
                    accentColor = palette.deckA,
                    tag = "xover_high_hz_knob",
                    accessibilityLabel = "Mid-High crossover frequency",
                    knobSize = 26.dp,
                    defaultValue = 0.27f,
                    bipolar = false
                )
            }
            VerticalFader(
                value = deckB.volume,
                onValueChange = { onVolume(deckB.deckId, it) },
                accentColor = rightAccent,
                label = "CH ${deckB.deckId.label}",
                valueText = "${(deckB.volume * 100).toInt()}%",
                tag = "xover_vol_right",
                accessibilityLabel = "Channel ${deckB.deckId.label} volume",
                defaultValue = 0.85f,
                faderWidth = 36.dp,
                modifier = Modifier.fillMaxHeight()
            )
        }
    }
}

@Composable
private fun ChannelStrip(
    deck: DeckState,
    accent: Color,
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
            .padding(horizontal = 3.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "CH ${deck.deckId.label}",
            color = accent,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = JetBrainsMonoFontFamily,
            maxLines = 1
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RotaryKnob(
                value = deck.eqHigh,
                onValueChange = onEqHigh,
                label = "HI",
                accentColor = accent,
                tag = "${tagPrefix}_eq_high",
                accessibilityLabel = "Channel ${deck.deckId.label} EQ high",
                knobSize = 20.dp,
                defaultValue = 0.5f,
                isKilled = deck.eqHighKill,
                onToggleKill = { onToggleKill("high") }
            )
            RotaryKnob(
                value = deck.eqMid,
                onValueChange = onEqMid,
                label = "MID",
                accentColor = accent,
                tag = "${tagPrefix}_eq_mid",
                accessibilityLabel = "Channel ${deck.deckId.label} EQ mid",
                knobSize = 20.dp,
                defaultValue = 0.5f,
                isKilled = deck.eqMidKill,
                onToggleKill = { onToggleKill("mid") }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RotaryKnob(
                value = deck.eqLow,
                onValueChange = onEqLow,
                label = "LOW",
                accentColor = accent,
                tag = "${tagPrefix}_eq_low",
                accessibilityLabel = "Channel ${deck.deckId.label} EQ low",
                knobSize = 20.dp,
                defaultValue = 0.5f,
                isKilled = deck.eqLowKill,
                onToggleKill = { onToggleKill("low") }
            )
            RotaryKnob(
                value = deck.gain,
                onValueChange = onGain,
                label = "GAIN",
                accentColor = accent,
                tag = "${tagPrefix}_gain",
                accessibilityLabel = "Channel ${deck.deckId.label} gain",
                knobSize = 20.dp,
                defaultValue = 0.5f
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob(
                value = deck.filter,
                onValueChange = onFilter,
                label = "FLT",
                accentColor = palette.warningAmber,
                tag = "${tagPrefix}_filter",
                accessibilityLabel = "Channel ${deck.deckId.label} filter",
                knobSize = 21.dp,
                defaultValue = 0.5f
            )
            VerticalFader(
                value = deck.volume,
                onValueChange = onVolume,
                accentColor = accent,
                label = "VOL",
                valueText = "${(deck.volume * 100).toInt()}%",
                tag = "${tagPrefix}_volume",
                accessibilityLabel = "Channel ${deck.deckId.label} volume fader",
                defaultValue = 0.85f,
                faderWidth = 32.dp,
                modifier = Modifier.fillMaxHeight()
            )
        }
    }
}
