package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import java.util.Locale

@Composable
fun LibraryDrawer(
    tracks: List<LibraryTrack>,
    crates: List<String>,
    selectedCrate: String,
    searchQuery: String,
    sortMode: LibrarySortMode,
    onSearchQueryChange: (String) -> Unit,
    onSelectCrate: (String) -> Unit,
    onSelectSort: (LibrarySortMode) -> Unit,
    onLoadToDeck: (LibraryTrack, DeckId) -> Unit,
    onSyncFromVdj: () -> Unit,
    onImportPlaylist: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalVdjPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Track Library & Crates",
                color = palette.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onSyncFromVdj,
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("lib_sync_vdj_btn")
                ) {
                    Text("Sync VDJ")
                }
                OutlinedButton(
                    onClick = onImportPlaylist,
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("lib_import_playlist_btn")
                ) {
                    Text("Import M3U/JSON")
                }
                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("lib_close_btn")
                ) {
                    Text("Close")
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            label = { Text("Search title, artist, key, or crate") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lib_search_input")
        )

        // Crates filter + Sort mode pills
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
                        .sizeIn(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) palette.deckA else palette.surfaceElevated)
                        .border(1.dp, if (selected) palette.deckA else palette.border, RoundedCornerShape(8.dp))
                        .clickable { onSelectCrate(crate) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = crate,
                        color = if (selected) palette.background else palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Sort:", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LibrarySortMode.entries.forEach { mode ->
                val selected = sortMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) palette.deckB.copy(alpha = 0.25f) else palette.surfaceElevated)
                        .border(1.dp, if (selected) palette.deckB else palette.border, RoundedCornerShape(8.dp))
                        .clickable { onSelectSort(mode) }
                        .testTag("lib_sort_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) palette.deckB else palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (tracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceElevated)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No cached tracks yet. Connect to VirtualDJ and tap Sync VDJ, or import an exported .m3u / .json crate file.",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(tracks, key = { it.id }) { track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.artist} • ${track.crateName}",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${if (track.bpm > 0) String.format(Locale.US, "%.1f BPM", track.bpm) else "-- BPM"} • Key ${track.musicalKey} • E${track.energy} • ${formatSeconds(track.durationSeconds.toDouble())}",
                                color = palette.warningAmber,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            )
                        }

                        Button(
                            onClick = { onLoadToDeck(track, DeckId.A) },
                            modifier = Modifier
                                .sizeIn(minWidth = 64.dp, minHeight = 48.dp)
                                .testTag("lib_load_a_${track.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.deckA, contentColor = palette.background)
                        ) {
                            Text("LOAD A", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        Button(
                            onClick = { onLoadToDeck(track, DeckId.B) },
                            modifier = Modifier
                                .sizeIn(minWidth = 64.dp, minHeight = 48.dp)
                                .testTag("lib_load_b_${track.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.deckB, contentColor = palette.background)
                        ) {
                            Text("LOAD B", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
