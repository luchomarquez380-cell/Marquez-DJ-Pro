package com.example.ui

import android.bluetooth.BluetoothDevice
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.library.FilePickerMode
import com.example.model.DeckId
import com.example.model.JogMode
import com.example.model.RecordingInfo
import com.example.ui.components.CenterMixerPanel
import com.example.ui.components.DeckPanel
import com.example.ui.components.ParallelWaveformStrip
import com.example.ui.components.StartupIntroOverlay
import com.example.ui.components.TopStatusBar
import com.example.ui.sheets.ConnectionSheet
import com.example.ui.sheets.ControllerMappingSheet
import com.example.ui.sheets.DeckToolsSheet
import com.example.ui.sheets.DeckToolsTab
import com.example.ui.sheets.InAppFilePickerSheet
import com.example.ui.sheets.LibraryDrawer
import com.example.ui.sheets.RecordingSessionSheet
import com.example.ui.sheets.SamplerSheet
import com.example.ui.sheets.SettingsSheet
import com.example.ui.sheets.StemSeparationSheet
import com.example.ui.sheets.StemStudioScope
import com.example.ui.sheets.VideoMixSheet
import com.example.ui.theme.LocalVdjPalette
import com.example.viewmodel.VdjViewModel

enum class ActiveOverlay {
    NONE,
    CONNECTION,
    LIBRARY,
    FILE_PICKER,
    STEMS,
    SAMPLER,
    VIDEO_MIX,
    DECK_TOOLS,
    CONTROLLERS,
    RECORDING,
    SETTINGS
}

@Composable
fun MainScreen(
    viewModel: VdjViewModel,
    onRequestExportMappingJson: () -> Unit,
    onRequestMountFolder: () -> Unit,
    onRequestExportRecording: (RecordingInfo) -> Unit,
    onRequestStartPhoneRecording: () -> Unit,
    onRequestBleScanWithPermissions: () -> Unit,
    onExitApp: () -> Unit
) {
    val palette = LocalVdjPalette.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val deckA by viewModel.deckA.collectAsStateWithLifecycle()
    val deckB by viewModel.deckB.collectAsStateWithLifecycle()
    val deckAArtwork by viewModel.deckAArtwork.collectAsStateWithLifecycle()
    val deckBArtwork by viewModel.deckBArtwork.collectAsStateWithLifecycle()
    val mixer by viewModel.mixer.collectAsStateWithLifecycle()
    val samplerPads by viewModel.samplerPads.collectAsStateWithLifecycle()
    val extensions by viewModel.extensions.collectAsStateWithLifecycle()
    val tapBpm by viewModel.tapBpmDisplay.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val discoveredHosts by viewModel.discoveredHosts.collectAsStateWithLifecycle()
    val controllers by viewModel.controllers.collectAsStateWithLifecycle()
    val bleScanResults by viewModel.bleScanResults.collectAsStateWithLifecycle()
    val controllerStatus by viewModel.controllerStatus.collectAsStateWithLifecycle()
    val mappingProfiles by viewModel.mappingProfiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val learnTarget by viewModel.learnTarget.collectAsStateWithLifecycle()
    val recentMidiEvents by viewModel.recentMidiEvents.collectAsStateWithLifecycle()
    val libraryTracks by viewModel.libraryTracks.collectAsStateWithLifecycle()
    val libraryCrates by viewModel.libraryCrates.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCrate by viewModel.selectedCrate.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
    val recordingTarget by viewModel.recordingTarget.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val sessionLogs by viewModel.sessionLogs.collectAsStateWithLifecycle()
    val setTimerSeconds by viewModel.setTimerSeconds.collectAsStateWithLifecycle()
    val isSetTimerRunning by viewModel.isSetTimerRunning.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val showStartupIntro by viewModel.showStartupIntro.collectAsStateWithLifecycle()
    val pickerFiles by viewModel.pickerFiles.collectAsStateWithLifecycle()
    val pickerFolders by viewModel.pickerFolders.collectAsStateWithLifecycle()
    val isScanningMedia by viewModel.isScanningMedia.collectAsStateWithLifecycle()
    val pickerScanSummary by viewModel.pickerScanSummary.collectAsStateWithLifecycle()
    val pickerMode by viewModel.pickerMode.collectAsStateWithLifecycle()
    val pickerTargetDeck by viewModel.pickerTargetDeck.collectAsStateWithLifecycle()
    val pickerTargetSamplerSlot by viewModel.pickerTargetSamplerSlot.collectAsStateWithLifecycle()
    val linkedFolderCount by viewModel.linkedFolderCount.collectAsStateWithLifecycle()

    var activeOverlay by rememberSaveable { mutableStateOf(ActiveOverlay.NONE) }
    var returnOverlayAfterPicker by rememberSaveable { mutableStateOf(ActiveOverlay.NONE) }
    var stemStudioScope by rememberSaveable { mutableStateOf(StemStudioScope.DUAL) }
    var toolsDeckId by rememberSaveable { mutableStateOf(DeckId.A) }
    var toolsInitialTab by rememberSaveable { mutableStateOf(DeckToolsTab.PADS) }
    var showExitConfirm by rememberSaveable { mutableStateOf(false) }

    fun openInAppPicker(
        mode: FilePickerMode,
        targetDeck: DeckId?,
        targetSamplerSlot: Int? = null,
        returnTo: ActiveOverlay = ActiveOverlay.NONE
    ) {
        returnOverlayAfterPicker = returnTo
        viewModel.openFilePicker(mode, targetDeck, targetSamplerSlot)
        activeOverlay = ActiveOverlay.FILE_PICKER
    }

    fun openStemsStudio(scope: StemStudioScope = StemStudioScope.DUAL) {
        stemStudioScope = scope
        activeOverlay = ActiveOverlay.STEMS
    }

    fun openDeckTools(deckId: DeckId, tab: DeckToolsTab) {
        toolsDeckId = deckId
        toolsInitialTab = tab
        activeOverlay = ActiveOverlay.DECK_TOOLS
    }

    BackHandler(enabled = showExitConfirm || activeOverlay != ActiveOverlay.NONE) {
        when {
            showExitConfirm -> showExitConfirm = false
            activeOverlay == ActiveOverlay.FILE_PICKER -> activeOverlay = returnOverlayAfterPicker
            activeOverlay != ActiveOverlay.NONE -> activeOverlay = ActiveOverlay.NONE
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        containerColor = palette.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val hasAnyStemsActive = deckA.stems.vocalMuted || deckA.stems.instrumentsMuted ||
                    deckA.stems.bassMuted || deckA.stems.drumsMuted ||
                    deckB.stems.vocalMuted || deckB.stems.instrumentsMuted ||
                    deckB.stems.bassMuted || deckB.stems.drumsMuted

                TopStatusBar(
                    connectionState = connectionState,
                    controllers = controllers,
                    recordingState = recordingState,
                    setTimerSeconds = setTimerSeconds,
                    isSetTimerRunning = isSetTimerRunning,
                    nightMode = settings.nightMode,
                    highContrastMode = settings.highContrastMode,
                    isAnyDeckPlaying = deckA.isPlaying || deckB.isPlaying,
                    hasVideoLoaded = deckA.isVideo || deckB.isVideo,
                    hasStemsActive = hasAnyStemsActive,
                    hasSamplerLoaded = samplerPads.any { it.isLoaded },
                    onOpenConnection = { activeOverlay = ActiveOverlay.CONNECTION },
                    onOpenLibrary = { activeOverlay = ActiveOverlay.LIBRARY },
                    onOpenFileBrowser = { openInAppPicker(FilePickerMode.MEDIA_FOR_DECK, null) },
                    onOpenStems = { openStemsStudio(StemStudioScope.DUAL) },
                    onOpenSampler = { activeOverlay = ActiveOverlay.SAMPLER },
                    onOpenControllers = { activeOverlay = ActiveOverlay.CONTROLLERS },
                    onOpenRecording = { activeOverlay = ActiveOverlay.RECORDING },
                    onOpenVideoMix = { activeOverlay = ActiveOverlay.VIDEO_MIX },
                    onOpenSettings = { activeOverlay = ActiveOverlay.SETTINGS },
                    onToggleSetTimer = {
                        if (isSetTimerRunning) viewModel.pauseSetTimer() else viewModel.startSetTimer()
                    },
                    onToggleNightMode = { viewModel.toggleNightMode() },
                    onRequestExit = { showExitConfirm = true }
                )

                // Full-width VirtualDJ Dual Parallel Interactive Waveforms + Harmonic Key Match
                ParallelWaveformStrip(
                    deckA = deckA,
                    deckB = deckB,
                    leftHandedLayout = settings.leftHandedLayout,
                    onSeekDeck = { d, frac -> viewModel.seekDeck(d, frac) },
                    modifier = Modifier.padding(horizontal = 5.dp)
                )

                val deckAComposable: @Composable (Modifier) -> Unit = { mod ->
                    DeckPanel(
                        deck = deckA,
                        artworkBitmap = deckAArtwork,
                        pitchRangePercent = settings.pitchRangePercent,
                        onTogglePlayPause = { viewModel.togglePlayPause(DeckId.A) },
                        onCue = { viewModel.triggerCue(DeckId.A) },
                        onToggleSync = { viewModel.toggleSync(DeckId.A) },
                        onPitchChange = { viewModel.setPitchPercent(DeckId.A, it) },
                        onToggleJogMode = {
                            val next = if (deckA.jogMode == JogMode.SCRATCH) JogMode.PITCH_BEND else JogMode.SCRATCH
                            viewModel.setJogMode(DeckId.A, next)
                        },
                        onJogTouch = { viewModel.onJogTouch(DeckId.A, it) },
                        onJogDelta = { viewModel.onJogDelta(DeckId.A, it) },
                        onSeek = { viewModel.seekDeck(DeckId.A, it) },
                        onLoopToggle = { viewModel.toggleLoop(DeckId.A) },
                        onOpenStems = { openStemsStudio(StemStudioScope.DECK_A) },
                        onOpenPadsSheet = { openDeckTools(DeckId.A, DeckToolsTab.PADS) },
                        onOpenToolsSheet = { openDeckTools(DeckId.A, DeckToolsTab.LOOP_TOOLS) },
                        onOpenLibrary = { activeOverlay = ActiveOverlay.LIBRARY },
                        modifier = mod
                    )
                }

                val deckBComposable: @Composable (Modifier) -> Unit = { mod ->
                    DeckPanel(
                        deck = deckB,
                        artworkBitmap = deckBArtwork,
                        pitchRangePercent = settings.pitchRangePercent,
                        onTogglePlayPause = { viewModel.togglePlayPause(DeckId.B) },
                        onCue = { viewModel.triggerCue(DeckId.B) },
                        onToggleSync = { viewModel.toggleSync(DeckId.B) },
                        onPitchChange = { viewModel.setPitchPercent(DeckId.B, it) },
                        onToggleJogMode = {
                            val next = if (deckB.jogMode == JogMode.SCRATCH) JogMode.PITCH_BEND else JogMode.SCRATCH
                            viewModel.setJogMode(DeckId.B, next)
                        },
                        onJogTouch = { viewModel.onJogTouch(DeckId.B, it) },
                        onJogDelta = { viewModel.onJogDelta(DeckId.B, it) },
                        onSeek = { viewModel.seekDeck(DeckId.B, it) },
                        onLoopToggle = { viewModel.toggleLoop(DeckId.B) },
                        onOpenStems = { openStemsStudio(StemStudioScope.DECK_B) },
                        onOpenPadsSheet = { openDeckTools(DeckId.B, DeckToolsTab.PADS) },
                        onOpenToolsSheet = { openDeckTools(DeckId.B, DeckToolsTab.LOOP_TOOLS) },
                        onOpenLibrary = { activeOverlay = ActiveOverlay.LIBRARY },
                        modifier = mod
                    )
                }

                val mixerComposable: @Composable (Modifier) -> Unit = { mod ->
                    CenterMixerPanel(
                        deckA = deckA,
                        deckB = deckB,
                        mixer = mixer,
                        tapBpm = tapBpm,
                        leftHandedLayout = settings.leftHandedLayout,
                        onSelectChannelMode = { viewModel.setMixerChannelMode(it) },
                        onTogglePfl = { viewModel.togglePfl(it) },
                        onTapBpm = { viewModel.onTapBpm() },
                        onCenterCrossfader = { viewModel.centerCrossfader() },
                        onCrossoverMode = { viewModel.setCrossoverMode(it) },
                        onCrossoverLowHz = { viewModel.setCrossoverLowHz(it) },
                        onCrossoverHighHz = { viewModel.setCrossoverHighHz(it) },
                        onEqHigh = { d, v -> viewModel.setEqHigh(d, v) },
                        onEqMid = { d, v -> viewModel.setEqMid(d, v) },
                        onEqLow = { d, v -> viewModel.setEqLow(d, v) },
                        onToggleEqKill = { d, band -> viewModel.toggleEqKill(d, band) },
                        onFilter = { d, v -> viewModel.setFilter(d, v) },
                        onGain = { d, v -> viewModel.setGain(d, v) },
                        onVolume = { d, v -> viewModel.setVolume(d, v) },
                        onCrossfader = { viewModel.setCrossfader(it) },
                        onAutoFadeTo = { viewModel.autoFadeTo(it) },
                        onCrossfaderCurve = { viewModel.setCrossfaderCurve(it) },
                        onMasterVolume = { viewModel.setMasterVolume(it) },
                        onSelectEffect = { viewModel.selectEffect(it) },
                        onSelectEffectStemTarget = { viewModel.selectEffectStemTarget(it) },
                        onToggleEffect = { viewModel.toggleEffect() },
                        onEffectXy = { x, y, active -> viewModel.setEffectXy(x, y, active) },
                        onEffectBeatSync = { viewModel.setEffectBeatSync(it) },
                        modifier = mod
                    )
                }

                // Non-Scrollable Landscape-Only Dual-Deck Hardware Console (Big JogWheel Decks)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(start = 6.dp, end = 6.dp, bottom = 5.dp)
                        .testTag("landscape_console_layout"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (settings.leftHandedLayout) {
                        deckBComposable(Modifier.weight(1.22f).fillMaxHeight())
                        mixerComposable(Modifier.weight(0.95f).fillMaxHeight())
                        deckAComposable(Modifier.weight(1.22f).fillMaxHeight())
                    } else {
                        deckAComposable(Modifier.weight(1.22f).fillMaxHeight())
                        mixerComposable(Modifier.weight(0.95f).fillMaxHeight())
                        deckBComposable(Modifier.weight(1.22f).fillMaxHeight())
                    }
                }
            }

            // Animated Overlay Sheets
            AnimatedVisibility(
                visible = activeOverlay != ActiveOverlay.NONE,
                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                exit = fadeOut() + scaleOut(targetScale = 0.96f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background.copy(alpha = 0.78f))
                        .clickable { activeOverlay = ActiveOverlay.NONE }
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth(if (activeOverlay == ActiveOverlay.VIDEO_MIX) 0.95f else 0.92f)
                            .widthIn(max = 820.dp)
                            .clickable(enabled = false) {},
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
                    ) {
                        when (activeOverlay) {
                            ActiveOverlay.CONNECTION -> ConnectionSheet(
                                connectionState = connectionState,
                                discoveredHosts = discoveredHosts,
                                initialHost = settings.lastHostIp,
                                initialPort = settings.lastHostPort,
                                initialToken = settings.bearerToken,
                                onStartDiscovery = { viewModel.startDiscovery() },
                                onConnect = { h, p, t -> viewModel.connectToHost(h, p, t) },
                                onDisconnect = { viewModel.disconnectHost() },
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
                            ActiveOverlay.LIBRARY -> LibraryDrawer(
                                tracks = libraryTracks,
                                crates = libraryCrates,
                                selectedCrate = selectedCrate,
                                searchQuery = searchQuery,
                                sortMode = sortMode,
                                activeDeckAKey = deckA.musicalKey,
                                activeDeckBKey = deckB.musicalKey,
                                isScanningMedia = isScanningMedia,
                                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                onSelectCrate = { viewModel.selectCrate(it) },
                                onSelectSort = { viewModel.setSortMode(it) },
                                onLoadToDeck = { trk, deck ->
                                    viewModel.loadTrackToDeck(trk, deck)
                                    activeOverlay = ActiveOverlay.NONE
                                },
                                onSyncFromVdj = { viewModel.syncCurrentDeckInfoToLibraryCache() },
                                onAutoFindMedia = { viewModel.autoScanLocalMedia(importToVault = true, showToastOnComplete = true) },
                                onImportPlaylist = { openInAppPicker(FilePickerMode.PLAYLIST_CRATE, null, returnTo = ActiveOverlay.LIBRARY) },
                                onPickMp4VideoToLibrary = { openInAppPicker(FilePickerMode.VIDEO_FOR_DECK, null, returnTo = ActiveOverlay.LIBRARY) },
                                onPickLocalAudioToLibrary = { openInAppPicker(FilePickerMode.MEDIA_FOR_DECK, null, returnTo = ActiveOverlay.LIBRARY) },
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
                            ActiveOverlay.FILE_PICKER -> InAppFilePickerSheet(
                                mode = pickerMode,
                                targetDeck = pickerTargetDeck,
                                targetSamplerSlot = pickerTargetSamplerSlot,
                                files = pickerFiles,
                                folders = pickerFolders,
                                isScanning = isScanningMedia,
                                scanSummary = pickerScanSummary,
                                linkedFolderCount = linkedFolderCount,
                                onAutoScan = { viewModel.autoScanLocalMedia(importToVault = true, showToastOnComplete = true) },
                                onMountFolder = onRequestMountFolder,
                                onPickFileForDeck = { file, deck ->
                                    viewModel.selectFileFromPicker(file, deck) {
                                        activeOverlay = when {
                                            pickerMode == FilePickerMode.SAMPLER_AUDIO_FOR_SLOT -> returnOverlayAfterPicker
                                            deck != null -> ActiveOverlay.NONE
                                            else -> returnOverlayAfterPicker
                                        }
                                    }
                                },
                                onAddFileToVault = { file -> viewModel.addPickedMediaToVault(file) },
                                onClose = { activeOverlay = returnOverlayAfterPicker }
                            )
                            ActiveOverlay.STEMS -> StemSeparationSheet(
                                deckA = deckA,
                                deckB = deckB,
                                initialScope = stemStudioScope,
                                onStemLevel = { d, s, v -> viewModel.setStemLevel(d, s, v) },
                                onToggleStemMute = { d, s -> viewModel.toggleStemMute(d, s) },
                                onIsolateAcapella = { viewModel.isolateAcapella(it) },
                                onIsolateInstrumental = { viewModel.isolateInstrumental(it) },
                                onIsolateDrumsAndBass = { viewModel.isolateDrumsAndBass(it) },
                                onMuteDrumsOnly = { viewModel.muteDrumsOnly(it) },
                                onVocalEchoOut = { viewModel.vocalEchoOut(it) },
                                onSwapBassAcrossDecks = { viewModel.swapBassAcrossDecks() },
                                onAcapellaOverInstrumentalSwap = { viewModel.acapellaOverInstrumentalSwap() },
                                onResetDeckStems = { viewModel.resetStems(it) },
                                onResetAllStems = { viewModel.resetAllDecksStems() },
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
                            ActiveOverlay.SAMPLER -> SamplerSheet(
                                samplerPads = samplerPads,
                                samplerVolume = mixer.samplerVolume,
                                onSamplerVolumeChange = { viewModel.setSamplerVolume(it) },
                                onTriggerPad = { viewModel.triggerSamplerSlot(it) },
                                onPickAudioForSlot = { slot ->
                                    openInAppPicker(
                                        mode = FilePickerMode.SAMPLER_AUDIO_FOR_SLOT,
                                        targetDeck = null,
                                        targetSamplerSlot = slot,
                                        returnTo = ActiveOverlay.SAMPLER
                                    )
                                },
                                onClearSlot = { viewModel.clearSamplerSlot(it) },
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
                            ActiveOverlay.VIDEO_MIX -> VideoMixSheet(
                                deckA = deckA,
                                deckB = deckB,
                                mixer = mixer,
                                onVideoMixMode = { viewModel.setVideoMixMode(it) },
                                onToggleLinkCrossfader = { viewModel.toggleVideoLinkCrossfader() },
                                onVideoCrossfaderChange = { viewModel.setVideoCrossfader(it) },
                                onAttachSurface = { d, s -> viewModel.attachVideoSurface(d, s) },
                                onDetachSurface = { d, s -> viewModel.detachVideoSurface(d, s) },
                                onPickVideoForDeck = { d ->
                                    openInAppPicker(
                                        mode = FilePickerMode.VIDEO_FOR_DECK,
                                        targetDeck = d,
                                        returnTo = ActiveOverlay.VIDEO_MIX
                                    )
                                },
                                onTogglePlayDeck = { viewModel.togglePlayPause(it) },
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
                            ActiveOverlay.DECK_TOOLS -> {
                                val targetDeckState = if (toolsDeckId == DeckId.A) deckA else deckB
                                DeckToolsSheet(
                                    deck = targetDeckState,
                                    initialTab = toolsInitialTab,
                                    onSelectPadMode = { viewModel.setPadMode(toolsDeckId, it) },
                                    onTriggerPad = { viewModel.triggerPad(toolsDeckId, it) },
                                    onLoopIn = { viewModel.setLoopIn(toolsDeckId) },
                                    onLoopOut = { viewModel.setLoopOut(toolsDeckId) },
                                    onLoopToggle = { viewModel.toggleLoop(toolsDeckId) },
                                    onLoopSelectSize = { viewModel.toggleLoop(toolsDeckId, it) },
                                    onHalveLoop = { viewModel.halveLoop(toolsDeckId) },
                                    onDoubleLoop = { viewModel.doubleLoop(toolsDeckId) },
                                    onBeatJump = { viewModel.beatJump(toolsDeckId, it) },
                                    onToggleKeyLock = { viewModel.toggleKeyLock(toolsDeckId) },
                                    onShiftKey = { viewModel.shiftKey(toolsDeckId, it) },
                                    onToggleSlipMode = { viewModel.toggleSlipMode(toolsDeckId) },
                                    onNudge = { viewModel.nudgeDeck(toolsDeckId, it) },
                                    onInstantDouble = { viewModel.instantDouble(toolsDeckId) },
                                    onOpenStemsForDeck = {
                                        openStemsStudio(if (toolsDeckId == DeckId.A) StemStudioScope.DECK_A else StemStudioScope.DECK_B)
                                    },
                                    onPickMp4Video = { openInAppPicker(FilePickerMode.VIDEO_FOR_DECK, toolsDeckId, returnTo = ActiveOverlay.DECK_TOOLS) },
                                    onClose = { activeOverlay = ActiveOverlay.NONE }
                                )
                            }
                            ActiveOverlay.CONTROLLERS -> ControllerMappingSheet(
                                controllers = controllers,
                                bleScanResults = bleScanResults,
                                isBluetoothMidiSupported = viewModel.isBluetoothMidiSupported,
                                apiCompatibilityNotice = viewModel.apiCompatibilityNotice,
                                statusMessage = controllerStatus,
                                profiles = mappingProfiles,
                                activeProfile = activeProfile,
                                learnTarget = learnTarget,
                                recentMidiEvents = recentMidiEvents,
                                onRefreshUsb = { viewModel.refreshControllers() },
                                onRequestUsbAccess = { viewModel.requestUsbAccess() },
                                onScanBleMidi = onRequestBleScanWithPermissions,
                                onConnectBleMidi = { dev: BluetoothDevice -> viewModel.connectBleMidiDevice(dev) },
                                onSelectProfile = { viewModel.selectMappingProfile(it) },
                                onImportJson = { openInAppPicker(FilePickerMode.MIDI_JSON, null, returnTo = ActiveOverlay.CONTROLLERS) },
                                onExportJson = onRequestExportMappingJson,
                                onDeleteCustomProfile = { viewModel.deleteCustomMapping(it) },
                                onStartMidiLearn = { action, target, rel ->
                                    viewModel.startMidiLearn(action, target, rel)
                                },
                                onCancelMidiLearn = { viewModel.cancelMidiLearn() },
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
                            ActiveOverlay.RECORDING -> RecordingSessionSheet(
                                recordingTarget = recordingTarget,
                                recordingState = recordingState,
                                recordings = recordings,
                                sessionLogs = sessionLogs,
                                setTimerSeconds = setTimerSeconds,
                                isSetTimerRunning = isSetTimerRunning,
                                onSelectTarget = { viewModel.setRecordingTarget(it) },
                                onStartRecording = onRequestStartPhoneRecording,
                                onStopRecording = { viewModel.stopRecording() },
                                onExportRecording = onRequestExportRecording,
                                onToggleSetTimer = {
                                    if (isSetTimerRunning) viewModel.pauseSetTimer() else viewModel.startSetTimer()
                                },
                                onResetSetTimer = { viewModel.resetSetTimer() },
                                onClearSessionLogs = { viewModel.clearSessionLogs() },
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
                            ActiveOverlay.SETTINGS -> SettingsSheet(
                                settings = settings,
                                extensions = extensions,
                                onToggleNightMode = { viewModel.toggleNightMode() },
                                onToggleHighContrast = { viewModel.toggleHighContrastMode() },
                                onToggleKeepAwake = { viewModel.toggleKeepScreenAwake() },
                                onToggleLeftHanded = { viewModel.toggleLeftHandedLayout() },
                                onToggleAutoReconnect = { viewModel.toggleAutoReconnect() },
                                onSelectPitchRange = { viewModel.setPitchRange(it) },
                                onInstallExtension = { viewModel.installExtension(it) },
                                onUninstallExtension = { viewModel.uninstallExtension(it) },
                                onDownloadCustomExtension = { viewModel.downloadCustomExtension(it) },
                                onExitApp = {
                                    activeOverlay = ActiveOverlay.NONE
                                    showExitConfirm = true
                                },
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
                            ActiveOverlay.NONE -> Unit
                        }
                    }
                }
            }

            // Safe Exit Confirmation Dialog
            if (showExitConfirm) {
                AlertDialog(
                    onDismissRequest = { showExitConfirm = false },
                    title = { Text("Exit Marquez DJ Pro?", fontWeight = FontWeight.Bold) },
                    text = { Text("Your decks, faders, and booth session are auto-saved. Active video feeds or live connection to VirtualDJ will close.") },
                    confirmButton = {
                        Button(
                            onClick = onExitApp,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.cueRed,
                                contentColor = palette.background
                            ),
                            modifier = Modifier.testTag("confirm_exit_btn")
                        ) {
                            Text("Exit App", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        OutlinedButton(
                            onClick = { showExitConfirm = false },
                            modifier = Modifier.testTag("cancel_exit_btn")
                        ) {
                            Text("Stay in Booth")
                        }
                    }
                )
            }

            // Animated Startup Intro Overlay with Synchronized Audio FX Sweep
            AnimatedVisibility(
                visible = showStartupIntro,
                enter = fadeIn(),
                exit = fadeOut(animationSpec = tween(durationMillis = 420)) + scaleOut(targetScale = 1.04f)
            ) {
                StartupIntroOverlay(
                    onStartIntroFx = { viewModel.playStartupIntroFx() },
                    onFinished = { viewModel.dismissStartupIntro() }
                )
            }
        }
    }
}
