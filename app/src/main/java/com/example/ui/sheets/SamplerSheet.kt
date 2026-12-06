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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SamplerPadInfo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Dedicated User Sampler Rack (completely isolated from Center Mixer knobs).
 * All 8 slots begin empty so the DJ can assign their own audio files from the
 * custom in-app File Browser—zero built-in SFX clutter.
 */
@Composable
fun SamplerSheet(
    samplerPads: List<SamplerPadInfo>,
    samplerVolume: Float,
    onSamplerVolumeChange: (Float) -> Unit,
    onTriggerPad: (Int) -> Unit,
    onPickAudioForSlot: (Int) -> Unit,
    onClearSlot: (Int) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalVdjPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 250.dp, max = 335.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceElevated, palette.surface)
                )
            )
            .padding(12.dp)
            .testTag("user_sampler_sheet"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header + Volume + Exit
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CUSTOM AUDIO SAMPLER",
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = SpaceGroteskFontFamily
                )
                Text(
                    text = "Tap any empty pad to load your own audio file",
                    color = palette.fxPurple,
                    fontSize = 10.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "VOL ${(samplerVolume * 100).toInt()}%",
                    color = palette.deckA,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily
                )
                Slider(
                    value = samplerVolume,
                    onValueChange = onSamplerVolumeChange,
                    modifier = Modifier.fillMaxWidth(0.28f),
                    colors = SliderDefaults.colors(
                        thumbColor = palette.fxPurple,
                        activeTrackColor = palette.fxPurple
                    )
                )
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.cueRed,
                        contentColor = palette.background
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("sampler_close_btn")
                ) {
                    Text("EXIT", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Spacious 4 x 2 Custom Audio Pads Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (row in 0..1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (col in 0..3) {
                        val slot = row * 4 + col + 1
                        val pad = samplerPads.getOrNull(slot - 1) ?: SamplerPadInfo(slot = slot)
                        SamplerSlotCard(
                            pad = pad,
                            onTrigger = {
                                if (pad.isLoaded) onTriggerPad(slot) else onPickAudioForSlot(slot)
                            },
                            onAssign = { onPickAudioForSlot(slot) },
                            onClear = { onClearSlot(slot) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SamplerSlotCard(
    pad: SamplerPadInfo,
    onTrigger: () -> Unit,
    onAssign: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val borderColor = when {
        pad.isPlaying -> palette.playGreen
        pad.isLoaded -> palette.fxPurple
        else -> palette.border
    }
    val bgColor = when {
        pad.isPlaying -> palette.playGreen.copy(alpha = 0.28f)
        pad.isLoaded -> palette.fxPurple.copy(alpha = 0.14f)
        else -> palette.background
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(if (pad.isLoaded) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onTrigger)
            .padding(8.dp)
            .testTag("sampler_slot_${pad.slot}")
            .semantics {
                contentDescription = if (pad.isLoaded) {
                    "Sampler slot ${pad.slot}: ${pad.name}. Tap to trigger."
                } else {
                    "Sampler slot ${pad.slot} empty. Tap to assign your audio."
                }
            },
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SLOT ${pad.slot}",
                color = if (pad.isLoaded) palette.fxPurple else palette.textSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = JetBrainsMonoFontFamily
            )
            if (pad.isLoaded) {
                Text(
                    text = if (pad.isPlaying) "PLAYING" else "READY",
                    color = if (pad.isPlaying) palette.playGreen else palette.textSecondary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }
        }

        Text(
            text = if (pad.isLoaded) pad.name else "+ ASSIGN AUDIO",
            color = if (pad.isLoaded) palette.textPrimary else palette.deckA,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (pad.isLoaded) {
                OutlinedButton(
                    onClick = onAssign,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 32.dp)
                        .testTag("sampler_change_${pad.slot}")
                ) {
                    Text("SWAP", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onClear,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier
                        .sizeIn(minWidth = 44.dp, minHeight = 32.dp)
                        .testTag("sampler_clear_${pad.slot}")
                ) {
                    Text("CLR", color = palette.cueRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.deckA.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onAssign),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "BROWSE AUDIO",
                        color = palette.deckA,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }
        }
    }
}
