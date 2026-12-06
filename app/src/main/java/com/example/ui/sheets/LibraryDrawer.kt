package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckId
import com.example.model.LibrarySortMode
import com.example.model.LibraryTrack
import com.example.ui.components.formatSeconds
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.util.CamelotKeyHelper
import java.util.Locale

@Composable
fun LibraryDrawer(
    tracks: List<LibraryTrack>,
    crates: List<String>,
    selectedCrate: String,
    searchQuery: String,
    sortMode: LibrarySortMode,
    activeDeckAKey: String,
    activeDeckBKey: String,
    isScanningMedia: Boolean = false,
    onSearchQueryChange: (String) -> Unit,
    onSelectCrate: (String) -> Unit,
    onSelectSort: (LibrarySortMode) -> Unit,
    onLoadToDeck: (LibraryTrack, DeckId) -> Unit,
    onSyncFromVdj: () -> Unit,
    onAutoFindMedia: () -> Unit = {},
    onImportPlaylist: () -> Unit,
    onPickMp4VideoToLibrary: () -> Unit,
    onPickLocalAudioToLibrary: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalVdjPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceElevated, palette.surface)
                )
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Aesthetic Header + Quick Pickers + Exit
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CRATE VAULT & MEDIA BROWSER",
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = SpaceGroteskFontFamily
                )
                Text(
                    text = "← SWIPE LEFT: LOAD DECK A   •   SWIPE RIGHT: LOAD DECK B →",
                    color = palette.deckA,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAutoFindMedia,
                    enabled = !isScanningMedia,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.playGreen,
                        contentColor = palette.background
                    ),
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("lib_autofind_btn")
                ) {
                    Text(if (isScanningMedia) "SCAN…" else "AUTO-FIND", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
                Button(
                    onClick = onPickMp4VideoToLibrary,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.fxPurple,
                        contentColor = palette.background
                    ),
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("lib_pick_mp4_btn")
                ) {
                    Text("+ MP4", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = onPickLocalAudioToLibrary,
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("lib_pick_audio_btn")
                ) {
                    Text("+ AUDIO", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onSyncFromVdj,
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("lib_sync_vdj_btn")
                ) {
                    Text("SYNC", fontSize = 10.sp)
                }
                OutlinedButton(
                    onClick = onImportPlaylist,
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("lib_import_playlist_btn")
                ) {
                    Text("CRATE", fontSize = 10.sp)
                }
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.cueRed,
                        contentColor = palette.background
                    ),
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("lib_close_btn")
                ) {
                    Text("EXIT", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Search + Sort compact row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search title, artist, BPM, Camelot key…", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("lib_search_input")
            )

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LibrarySortMode.entries.forEach { mode ->
                    val selected = sortMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) palette.deckB.copy(alpha = 0.25f) else palette.background)
                            .border(1.dp, if (selected) palette.deckB else palette.border, RoundedCornerShape(8.dp))
                            .clickable { onSelectSort(mode) }
                            .testTag("lib_sort_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) palette.deckB else palette.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Crates filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            crates.forEach { crate ->
                val selected = crate == selectedCrate
                Box(
                    modifier = Modifier
                        .sizeIn(minHeight = 32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (selected) Brush.horizontalGradient(listOf(palette.deckA, palette.fxPurple))
                            else Brush.horizontalGradient(listOf(palette.background, palette.surfaceElevated))
                        )
                        .border(1.dp, if (selected) palette.deckA else palette.border, RoundedCornerShape(16.dp))
                        .clickable { onSelectCrate(crate) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = crate,
                        color = if (selected) palette.background else palette.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (tracks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.background)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Your Crate Vault is ready",
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap + MP4 to load music videos with real-time sound, + AUDIO for local songs, M3U to import crates, or SYNC when connected to VirtualDJ.",
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(tracks, key = { it.id }) { track ->
                    SwipeableTrackCard(
                        track = track,
                        activeDeckAKey = activeDeckAKey,
                        activeDeckBKey = activeDeckBKey,
                        onLoadToDeck = onLoadToDeck
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeableTrackCard(
    track: LibraryTrack,
    activeDeckAKey: String,
    activeDeckBKey: String,
    onLoadToDeck: (LibraryTrack, DeckId) -> Unit
) {
    val palette = LocalVdjPalette.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { 88.dp.toPx() }
    var dragOffsetPx by remember(track.id) { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "swipe_track_offset"
    )

    val matchA = CamelotKeyHelper.evaluateMatch(activeDeckAKey, track.musicalKey).isCompatible
    val matchB = CamelotKeyHelper.evaluateMatch(activeDeckBKey, track.musicalKey).isCompatible
    val harmonicMatch = matchA || matchB

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    animatedOffset < -20f -> palette.deckA.copy(alpha = 0.28f)
                    animatedOffset > 20f -> palette.deckB.copy(alpha = 0.28f)
                    else -> palette.background
                }
            )
            .testTag("lib_track_card_${track.id}")
    ) {
        // Directional Reveal Backdrop Labels
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "→ LOAD DECK B",
                color = palette.deckB,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = JetBrainsMonoFontFamily
            )
            Text(
                text = "LOAD DECK A ←",
                color = palette.deckA,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = JetBrainsMonoFontFamily
            )
        }

        // Foreground Draggable Track Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = animatedOffset }
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(palette.surfaceElevated, palette.surface)
                    )
                )
                .border(
                    width = if (harmonicMatch) 1.2.dp else 1.dp,
                    color = when {
                        animatedOffset < -20f -> palette.deckA
                        animatedOffset > 20f -> palette.deckB
                        harmonicMatch -> palette.playGreen.copy(alpha = 0.7f)
                        else -> palette.border
                    },
                    shape = RoundedCornerShape(10.dp)
                )
                .pointerInput(track.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            when {
                                dragOffsetPx <= -thresholdPx -> onLoadToDeck(track, DeckId.A)
                                dragOffsetPx >= thresholdPx -> onLoadToDeck(track, DeckId.B)
                            }
                            dragOffsetPx = 0f
                        },
                        onDragCancel = { dragOffsetPx = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-thresholdPx * 1.4f, thresholdPx * 1.4f)
                        }
                    )
                }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Aesthetic Camelot / Media Badge
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (track.isVideo) palette.fxPurple.copy(alpha = 0.22f)
                        else if (harmonicMatch) palette.playGreen.copy(alpha = 0.2f)
                        else palette.background
                    )
                    .border(
                        1.dp,
                        if (track.isVideo) palette.fxPurple
                        else if (harmonicMatch) palette.playGreen
                        else palette.border,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (track.isVideo) "MP4" else track.musicalKey.take(3),
                    color = if (track.isVideo) palette.fxPurple else if (harmonicMatch) palette.playGreen else palette.textPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (harmonicMatch) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.playGreen.copy(alpha = 0.18f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "HARMONIC",
                                color = palette.playGreen,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                }
                Text(
                    text = "${track.artist} • ${track.crateName}",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (track.bpm > 0) String.format(Locale.US, "%.1f BPM", track.bpm) else "-- BPM"} • ${track.musicalKey} • E${track.energy} • ${formatSeconds(track.durationSeconds.toDouble())}",
                    color = palette.warningAmber,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = { onLoadToDeck(track, DeckId.A) },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 40.dp)
                        .testTag("lib_load_a_${track.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.deckA, contentColor = palette.background)
                ) {
                    Text("A", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }

                Button(
                    onClick = { onLoadToDeck(track, DeckId.B) },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 40.dp)
                        .testTag("lib_load_b_${track.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.deckB, contentColor = palette.background)
                ) {
                    Text("B", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }
        }
    }
}
