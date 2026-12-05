package com.example.ui

import android.bluetooth.BluetoothDevice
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DeckId
import com.example.model.JogMode
import com.example.model.RecordingInfo
import com.example.ui.components.CenterMixerPanel
import com.example.ui.components.DeckPanel
import com.example.ui.components.ParallelWaveformStrip
import com.example.ui.components.TopStatusBar
import com.example.ui.sheets.ConnectionSheet
import com.example.ui.sheets.ControllerMappingSheet
import com.example.ui.sheets.LibraryDrawer
import com.example.ui.sheets.RecordingSessionSheet
import com.example.ui.sheets.SettingsSheet
import com.example.ui.theme.LocalVdjPalette
import com.example.viewmodel.VdjViewModel

enum class ActiveOverlay {
    NONE,
    CONNECTION,
    LIBRARY,
    CONTROLLERS,
    RECORDING,
    SETTINGS
}

@Composable
fun MainScreen(
    viewModel: VdjViewModel,
    onRequestImportMappingJson: () -> Unit,
    onRequestExportMappingJson: () -> Unit,
    onRequestImportPlaylist: () -> Unit,
    onRequestExportRecording: (RecordingInfo) -> Unit,
    onRequestStartPhoneRecording: () -> Unit,
    onRequestBleScanWithPermissions: () -> Unit
) {
    val palette = LocalVdjPalette.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val deckA by viewModel.deckA.collectAsStateWithLifecycle()
    val deckB by viewModel.deckB.collectAsStateWithLifecycle()
    val mixer by viewModel.mixer.collectAsStateWithLifecycle()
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

    var activeOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }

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
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TopStatusBar(
                    connectionState = connectionState,
                    controllers = controllers,
                    recordingState = recordingState,
                    setTimerSeconds = setTimerSeconds,
                    isSetTimerRunning = isSetTimerRunning,
                    nightMode = settings.nightMode,
                    highContrastMode = settings.highContrastMode,
                    onOpenConnection = { activeOverlay = ActiveOverlay.CONNECTION },
                    onOpenLibrary = { activeOverlay = ActiveOverlay.LIBRARY },
                    onOpenControllers = { activeOverlay = ActiveOverlay.CONTROLLERS },
                    onOpenRecording = { activeOverlay = ActiveOverlay.RECORDING },
                    onOpenSettings = { activeOverlay = ActiveOverlay.SETTINGS },
                    onToggleSetTimer = {
                        if (isSetTimerRunning) viewModel.pauseSetTimer() else viewModel.startSetTimer()
                    },
                    onToggleNightMode = { viewModel.toggleNightMode() }
                )

                // Full-width VirtualDJ Dual Parallel Waveforms + Phase & Harmonic Key Match
                ParallelWaveformStrip(
                    deckA = deckA,
                    deckB = deckB,
                    leftHandedLayout = settings.leftHandedLayout,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                val deckAComposable: @Composable (Modifier) -> Unit = { mod ->
                    DeckPanel(
                        deck = deckA,
                        pitchRangePercent = settings.pitchRangePercent,
                        onTogglePlayPause = { viewModel.togglePlayPause(DeckId.A) },
                        onCue = { viewModel.triggerCue(DeckId.A) },
                        onToggleSync = { viewModel.toggleSync(DeckId.A) },
                        onToggleKeyLock = { viewModel.toggleKeyLock(DeckId.A) },
                        onShiftKey = { viewModel.shiftKey(DeckId.A, it) },
                        onToggleSlipMode = { viewModel.toggleSlipMode(DeckId.A) },
                        onInstantDouble = { viewModel.instantDouble(DeckId.A) },
                        onPitchChange = { viewModel.setPitchPercent(DeckId.A, it) },
                        onNudge = { viewModel.nudgeDeck(DeckId.A, it) },
                        onToggleJogMode = {
                            val next = if (deckA.jogMode == JogMode.SCRATCH) JogMode.PITCH_BEND else JogMode.SCRATCH
                            viewModel.setJogMode(DeckId.A, next)
                        },
                        onJogTouch = { viewModel.onJogTouch(DeckId.A, it) },
                        onJogDelta = { viewModel.onJogDelta(DeckId.A, it) },
                        onLoopIn = { viewModel.setLoopIn(DeckId.A) },
                        onLoopOut = { viewModel.setLoopOut(DeckId.A) },
                        onLoopToggle = { viewModel.toggleLoop(DeckId.A) },
                        onLoopSelectSize = { viewModel.toggleLoop(DeckId.A, it) },
                        onBeatJump = { viewModel.beatJump(DeckId.A, it) },
                        onSelectPadMode = { viewModel.setPadMode(DeckId.A, it) },
                        onTriggerPad = { viewModel.triggerPad(DeckId.A, it) },
                        onToggleStemMute = { viewModel.toggleStemMute(DeckId.A, it) },
                        onOpenLibrary = { activeOverlay = ActiveOverlay.LIBRARY },
                        modifier = mod
                    )
                }

                val deckBComposable: @Composable (Modifier) -> Unit = { mod ->
                    DeckPanel(
                        deck = deckB,
                        pitchRangePercent = settings.pitchRangePercent,
                        onTogglePlayPause = { viewModel.togglePlayPause(DeckId.B) },
                        onCue = { viewModel.triggerCue(DeckId.B) },
                        onToggleSync = { viewModel.toggleSync(DeckId.B) },
                        onToggleKeyLock = { viewModel.toggleKeyLock(DeckId.B) },
                        onShiftKey = { viewModel.shiftKey(DeckId.B, it) },
                        onToggleSlipMode = { viewModel.toggleSlipMode(DeckId.B) },
                        onInstantDouble = { viewModel.instantDouble(DeckId.B) },
                        onPitchChange = { viewModel.setPitchPercent(DeckId.B, it) },
                        onNudge = { viewModel.nudgeDeck(DeckId.B, it) },
                        onToggleJogMode = {
                            val next = if (deckB.jogMode == JogMode.SCRATCH) JogMode.PITCH_BEND else JogMode.SCRATCH
                            viewModel.setJogMode(DeckId.B, next)
                        },
                        onJogTouch = { viewModel.onJogTouch(DeckId.B, it) },
                        onJogDelta = { viewModel.onJogDelta(DeckId.B, it) },
                        onLoopIn = { viewModel.setLoopIn(DeckId.B) },
                        onLoopOut = { viewModel.setLoopOut(DeckId.B) },
                        onLoopToggle = { viewModel.toggleLoop(DeckId.B) },
                        onLoopSelectSize = { viewModel.toggleLoop(DeckId.B, it) },
                        onBeatJump = { viewModel.beatJump(DeckId.B, it) },
                        onSelectPadMode = { viewModel.setPadMode(DeckId.B, it) },
                        onTriggerPad = { viewModel.triggerPad(DeckId.B, it) },
                        onToggleStemMute = { viewModel.toggleStemMute(DeckId.B, it) },
                        onOpenLibrary = { activeOverlay = ActiveOverlay.LIBRARY },
                        modifier = mod
                    )
                }

                val mixerComposable: @Composable (Modifier) -> Unit = { mod ->
                    CenterMixerPanel(
                        deckA = deckA,
                        deckB = deckB,
                        mixer = mixer,
                        leftHandedLayout = settings.leftHandedLayout,
                        onSelectChannelMode = { viewModel.setMixerChannelMode(it) },
                        onStemLevel = { d, s, v -> viewModel.setStemLevel(d, s, v) },
                        onToggleStemMute = { d, s -> viewModel.toggleStemMute(d, s) },
                        onIsolateAcapella = { viewModel.isolateAcapella(it) },
                        onIsolateInstrumental = { viewModel.isolateInstrumental(it) },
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
                        onEffectWetDry = { viewModel.setEffectWetDry(it) },
                        onEffectBeatSync = { viewModel.setEffectBeatSync(it) },
                        modifier = mod
                    )
                }

                // Landscape-Only Dual-Deck Console (Mirrors when Left-Handed Layout is enabled)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("landscape_console_layout"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (settings.leftHandedLayout) {
                        deckBComposable(
                            Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        )
                        mixerComposable(
                            Modifier
                                .weight(1.0f)
                                .fillMaxHeight()
                        )
                        deckAComposable(
                            Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        )
                    } else {
                        deckAComposable(
                            Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        )
                        mixerComposable(
                            Modifier
                                .weight(1.0f)
                                .fillMaxHeight()
                        )
                        deckBComposable(
                            Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
            }

            // Overlay Sheets
            if (activeOverlay != ActiveOverlay.NONE) {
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
                            .fillMaxWidth(0.92f)
                            .widthIn(max = 760.dp)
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
                                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                onSelectCrate = { viewModel.selectCrate(it) },
                                onSelectSort = { viewModel.setSortMode(it) },
                                onLoadToDeck = { trk, deck ->
                                    viewModel.loadTrackToDeck(trk, deck)
                                    activeOverlay = ActiveOverlay.NONE
                                },
                                onSyncFromVdj = { viewModel.syncCurrentDeckInfoToLibraryCache() },
                                onImportPlaylist = onRequestImportPlaylist,
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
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
                                onImportJson = onRequestImportMappingJson,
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
                                onToggleNightMode = { viewModel.toggleNightMode() },
                                onToggleHighContrast = { viewModel.toggleHighContrastMode() },
                                onToggleKeepAwake = { viewModel.toggleKeepScreenAwake() },
                                onToggleLeftHanded = { viewModel.toggleLeftHandedLayout() },
                                onToggleAutoReconnect = { viewModel.toggleAutoReconnect() },
                                onSelectPitchRange = { viewModel.setPitchRange(it) },
                                onClose = { activeOverlay = ActiveOverlay.NONE }
                            )
                            ActiveOverlay.NONE -> Unit
                        }
                    }
                }
            }
        }
    }
}
