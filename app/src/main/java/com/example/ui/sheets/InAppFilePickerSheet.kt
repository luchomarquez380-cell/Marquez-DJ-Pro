package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.library.DiscoveredMediaFile
import com.example.library.FilePickerMode
import com.example.library.PickerFileType
import com.example.model.DeckId
import com.example.ui.components.formatSeconds
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.Locale

private enum class PickerSidebarNode(val id: String, val label: String) {
    ALL("ALL", "★ Auto-Found"),
    AUDIO("AUDIO", "♪ Audio"),
    VIDEO("VIDEO", "▶ MP4 Video"),
    CRATES("CRATES", "▤ VDJ / Serato"),
    JSON("JSON", "⚙ MIDI JSON")
}

private enum class PickerTypeFilter(val label: String) {
    ALL("ALL"),
    AUDIO("AUDIO"),
    VIDEO("MP4"),
    CRATE("CRATES"),
    JSON("JSON")
}

@Composable
fun InAppFilePickerSheet(
    mode: FilePickerMode,
    targetDeck: DeckId?,
    targetSamplerSlot: Int? = null,
    files: List<DiscoveredMediaFile>,
    folders: List<String>,
    isScanning: Boolean,
    scanSummary: String,
    linkedFolderCount: Int,
    onAutoScan: () -> Unit,
    onMountFolder: () -> Unit,
    onPickFileForDeck: (DiscoveredMediaFile, DeckId?) -> Unit,
    onAddFileToVault: (DiscoveredMediaFile) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalVdjPalette.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedSidebarId by remember { mutableStateOf(PickerSidebarNode.ALL.id) }
    var activeFilter by remember(mode) {
        mutableStateOf(
            when (mode) {
                FilePickerMode.MEDIA_FOR_DECK -> PickerTypeFilter.ALL
                FilePickerMode.VIDEO_FOR_DECK -> PickerTypeFilter.VIDEO
                FilePickerMode.PLAYLIST_CRATE -> PickerTypeFilter.CRATE
                FilePickerMode.MIDI_JSON -> PickerTypeFilter.JSON
                FilePickerMode.SAMPLER_AUDIO_FOR_SLOT -> PickerTypeFilter.AUDIO
            }
        )
    }

    LaunchedEffect(mode) {
        selectedSidebarId = when (mode) {
            FilePickerMode.MEDIA_FOR_DECK -> PickerSidebarNode.ALL.id
            FilePickerMode.VIDEO_FOR_DECK -> PickerSidebarNode.VIDEO.id
            FilePickerMode.PLAYLIST_CRATE -> PickerSidebarNode.CRATES.id
            FilePickerMode.MIDI_JSON -> PickerSidebarNode.JSON.id
            FilePickerMode.SAMPLER_AUDIO_FOR_SLOT -> PickerSidebarNode.AUDIO.id
        }
    }

    val displayedFiles = remember(files, searchQuery, selectedSidebarId, activeFilter) {
        val q = searchQuery.trim().lowercase(Locale.US)
        files.filter { file ->
            val matchesFilter = when (activeFilter) {
                PickerTypeFilter.ALL -> true
                PickerTypeFilter.AUDIO -> file.type == PickerFileType.AUDIO
                PickerTypeFilter.VIDEO -> file.type == PickerFileType.VIDEO
                PickerTypeFilter.CRATE -> file.type == PickerFileType.PLAYLIST_CRATE
                PickerTypeFilter.JSON -> file.type == PickerFileType.MIDI_JSON
            }
            val matchesSidebar = when (selectedSidebarId) {
                PickerSidebarNode.ALL.id -> true
                PickerSidebarNode.AUDIO.id -> file.type == PickerFileType.AUDIO
                PickerSidebarNode.VIDEO.id -> file.type == PickerFileType.VIDEO
                PickerSidebarNode.CRATES.id -> file.type == PickerFileType.PLAYLIST_CRATE
                PickerSidebarNode.JSON.id -> file.type == PickerFileType.MIDI_JSON
                else -> file.folderName.equals(selectedSidebarId, ignoreCase = true)
            }
            val matchesQuery = q.isEmpty() ||
                file.name.lowercase(Locale.US).contains(q) ||
                file.title.lowercase(Locale.US).contains(q) ||
                file.artist.lowercase(Locale.US).contains(q) ||
                file.folderName.lowercase(Locale.US).contains(q) ||
                file.musicalKey.lowercase(Locale.US).contains(q)
            matchesFilter && matchesSidebar && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 250.dp, max = 335.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceElevated, palette.surface)
                )
            )
            .padding(10.dp)
            .testTag("in_app_file_picker"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Header Row: Title + Target Deck + Auto-Find + Mount Folder + Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = mode.title,
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = SpaceGroteskFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (targetDeck != null) {
                        val deckColor = if (targetDeck == DeckId.A) palette.deckA else palette.deckB
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(deckColor.copy(alpha = 0.22f))
                                .border(1.dp, deckColor, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "DECK ${targetDeck.label}",
                                color = deckColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    } else if (mode == FilePickerMode.SAMPLER_AUDIO_FOR_SLOT && targetSamplerSlot != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.fxPurple.copy(alpha = 0.22f))
                                .border(1.dp, palette.fxPurple, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "SLOT $targetSamplerSlot",
                                color = palette.fxPurple,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                }
                Text(
                    text = if (isScanning) "Scanning MediaStore, Music, Downloads, VirtualDJ & _Serato_…"
                    else "$scanSummary${if (linkedFolderCount > 0) " • $linkedFolderCount mounted" else ""}",
                    color = palette.deckA,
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
                Button(
                    onClick = onAutoScan,
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.playGreen,
                        contentColor = palette.background
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("picker_autofind_btn")
                        .semantics { contentDescription = "Auto-find local audio, MP4, VirtualDJ and Serato files" }
                ) {
                    Text(
                        text = if (isScanning) "SCANNING…" else "AUTO-FIND",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = onMountFolder,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("picker_mount_folder_btn")
                        .semantics { contentDescription = "Mount a Music, VirtualDJ, or Serato folder" }
                ) {
                    Text("+ FOLDER", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.cueRed,
                        contentColor = palette.background
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .sizeIn(minHeight = 40.dp)
                        .testTag("picker_close_btn")
                ) {
                    Text("EXIT", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Search + Quick Type Filter Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search file, artist, folder, BPM, 8A…", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier
                    .weight(1.25f)
                    .testTag("picker_search_input")
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PickerTypeFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 44.dp, minHeight = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) palette.deckB.copy(alpha = 0.25f) else palette.background)
                            .border(1.dp, if (selected) palette.deckB else palette.border, RoundedCornerShape(8.dp))
                            .clickable {
                                activeFilter = filter
                                selectedSidebarId = when (filter) {
                                    PickerTypeFilter.ALL -> PickerSidebarNode.ALL.id
                                    PickerTypeFilter.AUDIO -> PickerSidebarNode.AUDIO.id
                                    PickerTypeFilter.VIDEO -> PickerSidebarNode.VIDEO.id
                                    PickerTypeFilter.CRATE -> PickerSidebarNode.CRATES.id
                                    PickerTypeFilter.JSON -> PickerSidebarNode.JSON.id
                                }
                            }
                            .padding(horizontal = 8.dp)
                            .testTag("picker_filter_${filter.name.lowercase(Locale.US)}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label,
                            color = if (selected) palette.deckB else palette.textPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Two-Pane VirtualDJ / Serato Style Tree + File List
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left Sidebar: Smart Categories + Discovered Local Folders
            LazyColumn(
                modifier = Modifier
                    .weight(0.32f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.background)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Text(
                        text = "AUTO SOURCES",
                        color = palette.textSecondary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = JetBrainsMonoFontFamily,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                items(PickerSidebarNode.entries, key = { it.id }) { node ->
                    val count = when (node) {
                        PickerSidebarNode.ALL -> files.size
                        PickerSidebarNode.AUDIO -> files.count { it.type == PickerFileType.AUDIO }
                        PickerSidebarNode.VIDEO -> files.count { it.type == PickerFileType.VIDEO }
                        PickerSidebarNode.CRATES -> files.count { it.type == PickerFileType.PLAYLIST_CRATE }
                        PickerSidebarNode.JSON -> files.count { it.type == PickerFileType.MIDI_JSON }
                    }
                    SidebarFolderRow(
                        label = node.label,
                        count = count,
                        selected = selectedSidebarId == node.id,
                        onClick = {
                            selectedSidebarId = node.id
                            activeFilter = when (node) {
                                PickerSidebarNode.ALL -> PickerTypeFilter.ALL
                                PickerSidebarNode.AUDIO -> PickerTypeFilter.AUDIO
                                PickerSidebarNode.VIDEO -> PickerTypeFilter.VIDEO
                                PickerSidebarNode.CRATES -> PickerTypeFilter.CRATE
                                PickerSidebarNode.JSON -> PickerTypeFilter.JSON
                            }
                        }
                    )
                }

                if (folders.isNotEmpty()) {
                    item {
                        Text(
                            text = "FOLDERS (${folders.size})",
                            color = palette.textSecondary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = JetBrainsMonoFontFamily,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                        )
                    }

                    items(folders, key = { "folder_$it" }) { folderName ->
                        val count = files.count { it.folderName.equals(folderName, ignoreCase = true) }
                        SidebarFolderRow(
                            label = "📁 $folderName",
                            count = count,
                            selected = selectedSidebarId.equals(folderName, ignoreCase = true),
                            onClick = {
                                selectedSidebarId = folderName
                                activeFilter = PickerTypeFilter.ALL
                            }
                        )
                    }
                }
            }

            // Right Pane: File Browser Results
            Box(
                modifier = Modifier
                    .weight(0.68f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.background)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .padding(6.dp)
            ) {
                if (displayedFiles.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isScanning) "Scanning your device…" else "No matching files found in this view",
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap AUTO-FIND to rescan Music, Downloads, VirtualDJ, and _Serato_, or tap + FOLDER to mount your DJ folder once.",
                            color = palette.textSecondary,
                            fontSize = 10.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = onAutoScan,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.deckA,
                                    contentColor = palette.background
                                ),
                                modifier = Modifier.sizeIn(minHeight = 40.dp)
                            ) {
                                Text("AUTO-FIND NOW", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = onMountFolder,
                                modifier = Modifier.sizeIn(minHeight = 40.dp)
                            ) {
                                Text("MOUNT FOLDER", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(displayedFiles, key = { it.id }) { file ->
                            DiscoveredFileRow(
                                file = file,
                                mode = mode,
                                targetDeck = targetDeck,
                                targetSamplerSlot = targetSamplerSlot,
                                onPickForDeck = { d -> onPickFileForDeck(file, d) },
                                onAddToVault = { onAddFileToVault(file) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarFolderRow(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalVdjPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 32.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) palette.deckA.copy(alpha = 0.2f) else palette.surface)
            .border(
                width = 1.dp,
                color = if (selected) palette.deckA else palette.border.copy(alpha = 0.5f),
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (selected) palette.deckA else palette.textPrimary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            color = if (selected) palette.deckA else palette.textSecondary,
            fontSize = 9.sp,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DiscoveredFileRow(
    file: DiscoveredMediaFile,
    mode: FilePickerMode,
    targetDeck: DeckId?,
    targetSamplerSlot: Int?,
    onPickForDeck: (DeckId?) -> Unit,
    onAddToVault: () -> Unit
) {
    val palette = LocalVdjPalette.current
    val badgeColor = when (file.type) {
        PickerFileType.AUDIO -> palette.deckA
        PickerFileType.VIDEO -> palette.fxPurple
        PickerFileType.PLAYLIST_CRATE -> palette.warningAmber
        PickerFileType.MIDI_JSON -> palette.playGreen
        PickerFileType.FOLDER -> palette.textSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("picker_file_row_${file.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 44.dp, minHeight = 32.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(badgeColor.copy(alpha = 0.18f))
                .border(1.dp, badgeColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = file.type.shortBadge,
                color = badgeColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = JetBrainsMonoFontFamily
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.title,
                color = palette.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${file.folderName} • ${file.sourceTag} • ${formatFileSize(file.sizeBytes)}",
                color = palette.textSecondary,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val metaParts = buildList {
                if (file.bpm > 0.0) add(String.format(Locale.US, "%.0f BPM", file.bpm))
                if (file.musicalKey != "--") add(file.musicalKey)
                if (file.durationSeconds > 0) add(formatSeconds(file.durationSeconds.toDouble()))
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" • "),
                    color = palette.warningAmber,
                    fontSize = 9.sp,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }
        }

        when (file.type) {
            PickerFileType.AUDIO, PickerFileType.VIDEO -> {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (mode == FilePickerMode.SAMPLER_AUDIO_FOR_SLOT && targetSamplerSlot != null) {
                        Button(
                            onClick = { onPickForDeck(null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.fxPurple,
                                contentColor = palette.background
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier
                                .sizeIn(minWidth = 76.dp, minHeight = 36.dp)
                                .testTag("picker_assign_slot_${file.id}")
                        ) {
                            Text("SLOT $targetSamplerSlot", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    } else if (targetDeck != null) {
                        val deckColor = if (targetDeck == DeckId.A) palette.deckA else palette.deckB
                        Button(
                            onClick = { onPickForDeck(targetDeck) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = deckColor,
                                contentColor = palette.background
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .sizeIn(minWidth = 54.dp, minHeight = 36.dp)
                                .testTag("picker_load_target_${file.id}")
                        ) {
                            Text("LOAD ${targetDeck.label}", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = onAddToVault,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 36.dp)
                        ) {
                            Text("+", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { onPickForDeck(DeckId.A) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.deckA,
                                contentColor = palette.background
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 36.dp)
                        ) {
                            Text("A", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Button(
                            onClick = { onPickForDeck(DeckId.B) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.deckB,
                                contentColor = palette.background
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 36.dp)
                        ) {
                            Text("B", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = onAddToVault,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 36.dp)
                        ) {
                            Text("+", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            PickerFileType.PLAYLIST_CRATE -> {
                Button(
                    onClick = { onPickForDeck(null) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.warningAmber,
                        contentColor = palette.background
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.sizeIn(minHeight = 36.dp)
                ) {
                    Text("IMPORT", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            PickerFileType.MIDI_JSON -> {
                Button(
                    onClick = { onPickForDeck(null) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.playGreen,
                        contentColor = palette.background
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.sizeIn(minHeight = 36.dp)
                ) {
                    Text("LOAD JSON", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            PickerFileType.FOLDER -> Unit
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "--"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}
