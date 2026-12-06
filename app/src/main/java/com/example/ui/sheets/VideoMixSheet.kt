package com.example.ui.sheets

import android.view.Surface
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.model.MixerState
import com.example.model.VideoMixMode
import com.example.ui.components.DjActionButton
import com.example.ui.components.VideoMixMonitor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Dedicated Real-Time MP4 Video Mix Studio (separated from the center EQ knobs).
 * Renders hardware-accelerated dual Deck A & Deck B MP4 streams with sound,
 * transition blend/wipe/split/zoom controls, and per-deck video loading.
 */
@Composable
fun VideoMixSheet(
    deckA: DeckState,
    deckB: DeckState,
    mixer: MixerState,
    onVideoMixMode: (VideoMixMode) -> Unit,
    onToggleLinkCrossfader: () -> Unit,
    onVideoCrossfaderChange: (Float) -> Unit,
    onAttachSurface: (DeckId, Surface?) -> Unit,
    onDetachSurface: (DeckId, Surface?) -> Unit,
    onPickVideoForDeck: (DeckId) -> Unit,
    onTogglePlayDeck: (DeckId) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalVdjPalette.current
    val effectiveXf = if (mixer.videoLinkCrossfader) mixer.crossfader else mixer.videoCrossfader

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp, max = 340.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceElevated, palette.surface)
                )
            )
            .padding(10.dp)
            .testTag("video_mix_studio_sheet"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header + Transition Mode Tabs + Exit
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "REAL-TIME MP4 VIDEO MIX STUDIO",
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = SpaceGroteskFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Dual MP4 Video+Sound Output • Isolated from Center Mixer Knobs",
                    color = palette.playGreen,
                    fontSize = 9.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VideoMixMode.entries.forEach { vm ->
                    val active = mixer.videoMixMode == vm
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 56.dp, minHeight = 36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) palette.playGreen else palette.background)
                            .border(1.dp, if (active) palette.playGreen else palette.border, RoundedCornerShape(6.dp))
                            .clickable { onVideoMixMode(vm) }
                            .padding(horizontal = 8.dp)
                            .testTag("video_mode_${vm.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = vm.label,
                            color = if (active) palette.background else palette.textPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 54.dp, minHeight = 36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (mixer.videoLinkCrossfader) palette.deckA else palette.background)
                        .border(1.dp, if (mixer.videoLinkCrossfader) palette.deckA else palette.border, RoundedCornerShape(6.dp))
                        .clickable(onClick = onToggleLinkCrossfader)
                        .padding(horizontal = 8.dp)
                        .testTag("video_link_xf_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (mixer.videoLinkCrossfader) "LINK ON" else "UNLINK",
                        color = if (mixer.videoLinkCrossfader) palette.background else palette.textPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }

                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.cueRed,
                        contentColor = palette.background
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .sizeIn(minHeight = 36.dp)
                        .testTag("video_studio_close_btn")
                ) {
                    Text("EXIT", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Large Dual-Deck Video Output Stage
        VideoMixMonitor(
            deckA = deckA,
            deckB = deckB,
            videoCrossfader = effectiveXf,
            mixMode = mixer.videoMixMode,
            onAttachSurface = onAttachSurface,
            onDetachSurface = onDetachSurface,
            onPickVideoA = { onPickVideoForDeck(DeckId.A) },
            onPickVideoB = { onPickVideoForDeck(DeckId.B) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Bottom Studio Bar: Deck A Play/Load + Video Fader + Deck B Play/Load
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DjActionButton(
                label = if (deckA.isPlaying) "PAUSE A" else "PLAY A",
                active = deckA.isPlaying,
                accentColor = palette.playGreen,
                tag = "video_play_a",
                accessibilityLabel = "Play or pause Deck A video",
                onClick = { onTogglePlayDeck(DeckId.A) },
                fontSizeSp = 10,
                minHeight = 40.dp,
                modifier = Modifier.weight(0.9f).fillMaxHeight()
            )
            DjActionButton(
                label = "LOAD MP4 A",
                active = deckA.isVideo,
                accentColor = palette.deckA,
                tag = "video_load_a",
                accessibilityLabel = "Pick MP4 video for Deck A",
                onClick = { onPickVideoForDeck(DeckId.A) },
                fontSizeSp = 10,
                minHeight = 40.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )

            Column(
                modifier = Modifier.weight(1.8f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Slider(
                    value = effectiveXf,
                    onValueChange = {
                        if (mixer.videoLinkCrossfader) onToggleLinkCrossfader()
                        onVideoCrossfaderChange(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = SliderDefaults.colors(
                        thumbColor = palette.playGreen,
                        activeTrackColor = palette.deckB,
                        inactiveTrackColor = palette.deckA
                    )
                )
            }

            DjActionButton(
                label = "LOAD MP4 B",
                active = deckB.isVideo,
                accentColor = palette.deckB,
                tag = "video_load_b",
                accessibilityLabel = "Pick MP4 video for Deck B",
                onClick = { onPickVideoForDeck(DeckId.B) },
                fontSizeSp = 10,
                minHeight = 40.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            DjActionButton(
                label = if (deckB.isPlaying) "PAUSE B" else "PLAY B",
                active = deckB.isPlaying,
                accentColor = palette.playGreen,
                tag = "video_play_b",
                accessibilityLabel = "Play or pause Deck B video",
                onClick = { onTogglePlayDeck(DeckId.B) },
                fontSizeSp = 10,
                minHeight = 40.dp,
                modifier = Modifier.weight(0.9f).fillMaxHeight()
            )
        }
    }
}
