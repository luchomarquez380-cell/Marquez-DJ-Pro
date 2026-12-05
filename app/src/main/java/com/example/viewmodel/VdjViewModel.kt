package com.example.viewmodel

import android.app.Application
import android.bluetooth.BluetoothDevice
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioRecorderManager
import com.example.controller.ControllerManager
import com.example.controller.MidiLearnTarget
import com.example.controller.MidiMappingEngine
import com.example.data.MappingJsonSerializer
import com.example.data.SettingsRepository
import com.example.data.VdjDatabaseHelper
import com.example.library.LibraryRepository
import com.example.model.AppSettings
import com.example.model.ConnectionState
import com.example.model.ControllerDeviceInfo
import com.example.model.ControllerMappingProfile
import com.example.model.CrossfaderCurve
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.model.DeckTarget
import com.example.model.DiscoveredHost
import com.example.model.EffectType
import com.example.model.JogMode
import com.example.model.LibrarySortMode
import com.example.model.LibraryTrack
import com.example.model.MidiEventLog
import com.example.model.MidiMappingEntry
import com.example.model.MixerChannelMode
import com.example.model.MixerState
import com.example.model.PadMode
import com.example.model.RecordingInfo
import com.example.model.RecordingState
import com.example.model.RecordingTarget
import com.example.model.SessionLogEntry
import com.example.model.StemFxTarget
import com.example.model.StemType
import com.example.model.StemsState
import com.example.model.VdjAction
import com.example.network.VdjConnectionManager
import com.example.network.VdjDiscoveryManager
import com.example.network.VdjNetworkClient
import com.example.network.VdjResponse
import com.example.network.VdjScriptBuilder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class VdjViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val dbHelper = VdjDatabaseHelper(application)
    private val libraryRepo = LibraryRepository(dbHelper)
    private val networkClient = VdjNetworkClient()
    private val discoveryManager = VdjDiscoveryManager(application, networkClient)
    private val connectionManager = VdjConnectionManager(viewModelScope, networkClient, discoveryManager)

    private val _settings = MutableStateFlow(settingsRepo.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _deckA = MutableStateFlow(DeckState(DeckId.A))
    val deckA: StateFlow<DeckState> = _deckA.asStateFlow()

    private val _deckB = MutableStateFlow(DeckState(DeckId.B))
    val deckB: StateFlow<DeckState> = _deckB.asStateFlow()

    private val _mixer = MutableStateFlow(MixerState())
    val mixer: StateFlow<MixerState> = _mixer.asStateFlow()

    val connectionState: StateFlow<ConnectionState> = connectionManager.connectionState
    val discoveredHosts: StateFlow<List<DiscoveredHost>> = connectionManager.discoveredHosts

    private val _mappingProfiles = MutableStateFlow<List<ControllerMappingProfile>>(emptyList())
    val mappingProfiles: StateFlow<List<ControllerMappingProfile>> = _mappingProfiles.asStateFlow()

    private val mappingEngine = MidiMappingEngine(
        onMappedAction = { entry, value, relDelta ->
            handleMidiMappedAction(entry, value, relDelta)
        },
        onLearnCompleted = { updatedProfile ->
            dbHelper.upsertMapping(updatedProfile)
            refreshMappings(selectId = updatedProfile.id)
        }
    )

    val activeProfile: StateFlow<ControllerMappingProfile?> = mappingEngine.activeProfile
    val learnTarget: StateFlow<MidiLearnTarget?> = mappingEngine.learnTarget
    val recentMidiEvents: StateFlow<List<MidiEventLog>> = mappingEngine.recentEvents

    private val controllerManager = ControllerManager(application, viewModelScope, mappingEngine)
    val controllers: StateFlow<List<ControllerDeviceInfo>> = controllerManager.allControllers
    val bleScanResults: StateFlow<List<BluetoothDevice>> = controllerManager.bleScanResults
    val controllerStatus: StateFlow<String?> = controllerManager.statusMessage
    val isBluetoothMidiSupported: Boolean = controllerManager.isBluetoothMidiSupported
    val apiCompatibilityNotice: String? = controllerManager.apiCompatibilityNotice

    private val audioRecorder = AudioRecorderManager(
        context = application,
        scope = viewModelScope,
        onSendComputerRecordCommand = { start ->
            connectionManager.sendCommand(VdjScriptBuilder.recordControl(start))
        },
        onRecordingSaved = { info ->
            dbHelper.insertRecording(info)
            _recordings.value = dbHelper.getRecordings()
        }
    )
    val recordingState: StateFlow<RecordingState> = audioRecorder.recordingState

    private val _recordingTarget = MutableStateFlow(RecordingTarget.PHONE)
    val recordingTarget: StateFlow<RecordingTarget> = _recordingTarget.asStateFlow()

    private val _recordings = MutableStateFlow<List<RecordingInfo>>(emptyList())
    val recordings: StateFlow<List<RecordingInfo>> = _recordings.asStateFlow()

    private val _allTracks = MutableStateFlow<List<LibraryTrack>>(emptyList())
    private val _filteredTracks = MutableStateFlow<List<LibraryTrack>>(emptyList())
    val libraryTracks: StateFlow<List<LibraryTrack>> = _filteredTracks.asStateFlow()

    private val _libraryCrates = MutableStateFlow<List<String>>(listOf("All Crates"))
    val libraryCrates: StateFlow<List<String>> = _libraryCrates.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCrate = MutableStateFlow("All Crates")
    val selectedCrate: StateFlow<String> = _selectedCrate.asStateFlow()

    private val _sortMode = MutableStateFlow(LibrarySortMode.TITLE)
    val sortMode: StateFlow<LibrarySortMode> = _sortMode.asStateFlow()

    private val _sessionLogs = MutableStateFlow<List<SessionLogEntry>>(emptyList())
    val sessionLogs: StateFlow<List<SessionLogEntry>> = _sessionLogs.asStateFlow()

    private val _setTimerSeconds = MutableStateFlow(0L)
    val setTimerSeconds: StateFlow<Long> = _setTimerSeconds.asStateFlow()

    private val _isSetTimerRunning = MutableStateFlow(false)
    val isSetTimerRunning: StateFlow<Boolean> = _isSetTimerRunning.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var setTimerJob: Job? = null
    private var platterTickerJob: Job? = null
    private var autoFadeJob: Job? = null

    init {
        refreshMappings(selectId = _settings.value.activeMappingId)
        refreshLibrary()
        _sessionLogs.value = dbHelper.getSessionLogs()
        _recordings.value = dbHelper.getRecordings()

        connectionManager.setTelemetryListener { deckId, snapshot ->
            updateDeck(deckId) { current ->
                val peaks = if (snapshot.title != current.title && snapshot.title.isNotBlank()) {
                    generateDeterministicWaveform(snapshot.title + snapshot.artist)
                } else {
                    current.waveformPeaks
                }
                current.copy(
                    title = snapshot.title.ifBlank { current.title },
                    artist = snapshot.artist.ifBlank { current.artist },
                    bpm = if (snapshot.bpm > 0.0) snapshot.bpm else current.bpm,
                    musicalKey = snapshot.key,
                    elapsedSeconds = snapshot.elapsedSeconds,
                    totalSeconds = if (snapshot.totalSeconds > 0.0) snapshot.totalSeconds else current.totalSeconds,
                    isPlaying = snapshot.isPlaying,
                    waveformPeaks = peaks
                )
            }
        }

        controllerManager.start()
        startPlatterTicker()
    }

    private fun startPlatterTicker() {
        platterTickerJob?.cancel()
        platterTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(50L)
                if (_deckA.value.isPlaying) {
                    _deckA.update {
                        val nextAngle = (it.jogAngleDegrees + 9f * (1f + it.pitchPercent / 100f)) % 360f
                        val nextElapsed = if (it.totalSeconds > 0.0 && connectionState.value !is ConnectionState.Connected) {
                            (it.elapsedSeconds + 0.05 * (1.0 + it.pitchPercent / 100.0)).coerceAtMost(it.totalSeconds)
                        } else {
                            it.elapsedSeconds
                        }
                        it.copy(jogAngleDegrees = nextAngle, elapsedSeconds = nextElapsed)
                    }
                }
                if (_deckB.value.isPlaying) {
                    _deckB.update {
                        val nextAngle = (it.jogAngleDegrees + 9f * (1f + it.pitchPercent / 100f)) % 360f
                        val nextElapsed = if (it.totalSeconds > 0.0 && connectionState.value !is ConnectionState.Connected) {
                            (it.elapsedSeconds + 0.05 * (1.0 + it.pitchPercent / 100.0)).coerceAtMost(it.totalSeconds)
                        } else {
                            it.elapsedSeconds
                        }
                        it.copy(jogAngleDegrees = nextAngle, elapsedSeconds = nextElapsed)
                    }
                }
            }
        }
    }

    // --- Connection ---
    fun startDiscovery() {
        connectionManager.startDiscovery(_settings.value.bearerToken)
    }

    fun connectToHost(host: String, port: Int, bearerToken: String) {
        val updated = _settings.value.copy(
            lastHostIp = host.trim(),
            lastHostPort = port,
            bearerToken = bearerToken
        )
        saveSettings(updated)
        connectionManager.connect(host, port, bearerToken, updated.autoReconnect)
    }

    fun disconnectHost() {
        connectionManager.disconnect()
    }

    // --- Deck Controls ---
    fun togglePlayPause(deckId: DeckId) {
        updateDeck(deckId) { it.copy(isPlaying = !it.isPlaying, isCueing = false) }
        connectionManager.sendCommand(VdjScriptBuilder.playPause(deckId))
        if (!_isSetTimerRunning.value && (_deckA.value.isPlaying || _deckB.value.isPlaying)) {
            startSetTimer()
        }
    }

    fun triggerCue(deckId: DeckId) {
        updateDeck(deckId) { it.copy(isPlaying = false, isCueing = true) }
        connectionManager.sendCommand(VdjScriptBuilder.cue(deckId))
    }

    fun toggleSync(deckId: DeckId) {
        val other = if (deckId == DeckId.A) _deckB.value else _deckA.value
        updateDeck(deckId) { deck ->
            val nextSync = !deck.isSyncEnabled
            val adjustedPitch = if (nextSync && deck.bpm > 0.0 && other.effectiveBpm > 0.0) {
                (((other.effectiveBpm / deck.bpm) - 1.0) * 100.0).toFloat()
                    .coerceIn(-_settings.value.pitchRangePercent, _settings.value.pitchRangePercent)
            } else {
                deck.pitchPercent
            }
            deck.copy(isSyncEnabled = nextSync, pitchPercent = adjustedPitch)
        }
        connectionManager.sendCommand(VdjScriptBuilder.sync(deckId))
    }

    fun toggleKeyLock(deckId: DeckId) {
        val next = !getDeck(deckId).isKeyLockEnabled
        updateDeck(deckId) { it.copy(isKeyLockEnabled = next) }
        connectionManager.sendCommand(VdjScriptBuilder.keyLock(deckId, next))
    }

    fun shiftKey(deckId: DeckId, deltaSemitones: Int) {
        updateDeck(deckId) {
            it.copy(keyShiftSemitones = (it.keyShiftSemitones + deltaSemitones).coerceIn(-12, 12))
        }
        connectionManager.sendCommand(VdjScriptBuilder.keyShift(deckId, deltaSemitones))
    }

    fun toggleSlipMode(deckId: DeckId) {
        val next = !getDeck(deckId).isSlipModeEnabled
        updateDeck(deckId) { it.copy(isSlipModeEnabled = next) }
        connectionManager.sendCommand(VdjScriptBuilder.slipMode(deckId, next))
    }

    fun instantDouble(targetDeck: DeckId) {
        val sourceDeckId = if (targetDeck == DeckId.A) DeckId.B else DeckId.A
        val source = getDeck(sourceDeckId)
        if (source.title.isNotBlank()) {
            updateDeck(targetDeck) {
                it.copy(
                    title = source.title,
                    artist = source.artist,
                    bpm = source.bpm,
                    musicalKey = source.musicalKey,
                    elapsedSeconds = source.elapsedSeconds,
                    totalSeconds = source.totalSeconds,
                    isPlaying = source.isPlaying,
                    pitchPercent = source.pitchPercent,
                    waveformPeaks = source.waveformPeaks
                )
            }
            showToast("Instant Double -> Deck ${targetDeck.label} cloned from Deck ${sourceDeckId.label}")
        }
        connectionManager.sendCommand(VdjScriptBuilder.cloneDeck(targetDeck, sourceDeckId))
    }

    fun setPitchPercent(deckId: DeckId, pitchPercent: Float) {
        val range = _settings.value.pitchRangePercent
        val clamped = pitchPercent.coerceIn(-range, range)
        updateDeck(deckId) { it.copy(pitchPercent = clamped) }
        connectionManager.sendCommand(VdjScriptBuilder.pitchPercent(deckId, clamped))
    }

    fun nudgeDeck(deckId: DeckId, delta: Float) {
        updateDeck(deckId) { it.copy(jogAngleDegrees = (it.jogAngleDegrees + delta * 18f + 360f) % 360f) }
        connectionManager.sendCommand(VdjScriptBuilder.nudge(deckId, delta))
    }

    fun setJogMode(deckId: DeckId, mode: JogMode) {
        updateDeck(deckId) { it.copy(jogMode = mode) }
    }

    fun onJogTouch(deckId: DeckId, touched: Boolean) {
        val deck = getDeck(deckId)
        if (deck.jogMode == JogMode.SCRATCH) {
            connectionManager.sendCommand(VdjScriptBuilder.jogTouch(deckId, touched))
        }
    }

    fun onJogDelta(deckId: DeckId, delta: Float) {
        val deck = getDeck(deckId)
        updateDeck(deckId) { it.copy(jogAngleDegrees = (it.jogAngleDegrees + delta * 45f + 360f) % 360f) }
        connectionManager.sendCommand(
            VdjScriptBuilder.jogWheel(deckId, delta, scratchMode = deck.jogMode == JogMode.SCRATCH)
        )
    }

    fun setLoopIn(deckId: DeckId) {
        updateDeck(deckId) { it.copy(loopInSet = true) }
        connectionManager.sendCommand(VdjScriptBuilder.loopIn(deckId))
    }

    fun setLoopOut(deckId: DeckId) {
        updateDeck(deckId) { it.copy(loopOutSet = true, loopActive = true) }
        connectionManager.sendCommand(VdjScriptBuilder.loopOut(deckId))
    }

    fun toggleLoop(deckId: DeckId, beats: Float? = null) {
        if (beats != null) {
            updateDeck(deckId) { it.copy(loopSizeBeats = beats, loopActive = true) }
            connectionManager.sendCommand(VdjScriptBuilder.loopBeats(deckId, beats))
        } else {
            updateDeck(deckId) { it.copy(loopActive = !it.loopActive) }
            connectionManager.sendCommand(VdjScriptBuilder.loopToggle(deckId))
        }
    }

    fun halveLoop(deckId: DeckId) {
        updateDeck(deckId) { it.copy(loopSizeBeats = (it.loopSizeBeats / 2f).coerceAtLeast(0.25f)) }
        connectionManager.sendCommand(VdjScriptBuilder.loopHalf(deckId))
    }

    fun doubleLoop(deckId: DeckId) {
        updateDeck(deckId) { it.copy(loopSizeBeats = (it.loopSizeBeats * 2f).coerceAtMost(32f)) }
        connectionManager.sendCommand(VdjScriptBuilder.loopDouble(deckId))
    }

    fun beatJump(deckId: DeckId, beats: Float) {
        connectionManager.sendCommand(VdjScriptBuilder.beatJump(deckId, beats))
    }

    fun setPadMode(deckId: DeckId, mode: PadMode) {
        updateDeck(deckId) { it.copy(padMode = mode) }
    }

    fun triggerPad(deckId: DeckId, padIndex: Int) {
        val deck = getDeck(deckId)
        when (deck.padMode) {
            PadMode.STEMS -> when (padIndex) {
                1 -> toggleStemMute(deckId, StemType.VOCAL)
                2 -> toggleStemMute(deckId, StemType.INSTRUMENTS)
                3 -> toggleStemMute(deckId, StemType.BASS)
                4 -> toggleStemMute(deckId, StemType.DRUMS)
                5 -> isolateAcapella(deckId)
                6 -> isolateInstrumental(deckId)
                7 -> {
                    updateDeck(deckId) { it.copy(stems = it.stems.copy(vocalMuted = true)) }
                    connectionManager.sendCommand(VdjScriptBuilder.stemVocalEchoOut(deckId))
                }
                else -> resetStems(deckId)
            }
            PadMode.HOT_CUE -> {
                updateDeck(deckId) { d ->
                    val updated = d.hotCues.map { cue ->
                        if (cue.index == padIndex) {
                            cue.copy(isSet = true, positionSeconds = d.elapsedSeconds)
                        } else cue
                    }
                    d.copy(hotCues = updated)
                }
                connectionManager.sendCommand(VdjScriptBuilder.hotCue(deckId, padIndex))
            }
            PadMode.LOOP -> {
                val sizes = listOf(0.5f, 1f, 2f, 4f, 8f, 16f, 0.25f, 32f)
                val beats = sizes[(padIndex - 1).coerceIn(0, sizes.lastIndex)]
                toggleLoop(deckId, beats)
            }
            PadMode.SAMPLER -> {
                connectionManager.sendCommand(VdjScriptBuilder.samplerTrigger(padIndex))
            }
            PadMode.BEAT_ROLL -> {
                connectionManager.sendCommand(VdjScriptBuilder.beatRoll(deckId, padIndex))
            }
        }
    }

    // --- Real-Time Stems 2.0 ---
    fun setStemLevel(deckId: DeckId, stem: StemType, value: Float) {
        val v = value.coerceIn(0f, 1f)
        updateDeck(deckId) { deck ->
            val s = deck.stems
            val updated = when (stem) {
                StemType.VOCAL -> s.copy(vocalLevel = v, vocalMuted = v < 0.02f)
                StemType.INSTRUMENTS -> s.copy(instrumentsLevel = v, instrumentsMuted = v < 0.02f)
                StemType.BASS -> s.copy(bassLevel = v, bassMuted = v < 0.02f)
                StemType.DRUMS -> s.copy(drumsLevel = v, drumsMuted = v < 0.02f)
            }
            deck.copy(stems = updated)
        }
        connectionManager.sendCommand(VdjScriptBuilder.stemLevel(deckId, stem, v))
    }

    fun toggleStemMute(deckId: DeckId, stem: StemType) {
        val currentlyMuted = getDeck(deckId).stems.isMuted(stem)
        val nextMuted = !currentlyMuted
        updateDeck(deckId) { deck ->
            val s = deck.stems
            val updated = when (stem) {
                StemType.VOCAL -> s.copy(vocalMuted = nextMuted)
                StemType.INSTRUMENTS -> s.copy(instrumentsMuted = nextMuted)
                StemType.BASS -> s.copy(bassMuted = nextMuted)
                StemType.DRUMS -> s.copy(drumsMuted = nextMuted)
            }
            deck.copy(stems = updated)
        }
        connectionManager.sendCommand(VdjScriptBuilder.stemMute(deckId, stem, nextMuted))
    }

    fun isolateAcapella(deckId: DeckId) {
        val wasAcapella = getDeck(deckId).stems.isAcapella
        if (wasAcapella) {
            resetStems(deckId)
        } else {
            updateDeck(deckId) {
                it.copy(
                    stems = it.stems.copy(
                        vocalMuted = false,
                        instrumentsMuted = true,
                        bassMuted = true,
                        drumsMuted = true
                    )
                )
            }
            connectionManager.sendCommand(VdjScriptBuilder.stemIsolateAcapella(deckId))
        }
    }

    fun isolateInstrumental(deckId: DeckId) {
        val wasInst = getDeck(deckId).stems.isInstrumental
        if (wasInst) {
            resetStems(deckId)
        } else {
            updateDeck(deckId) {
                it.copy(
                    stems = it.stems.copy(
                        vocalMuted = true,
                        instrumentsMuted = false,
                        bassMuted = false,
                        drumsMuted = false
                    )
                )
            }
            connectionManager.sendCommand(VdjScriptBuilder.stemInstrumental(deckId))
        }
    }

    fun resetStems(deckId: DeckId) {
        updateDeck(deckId) { it.copy(stems = StemsState()) }
        connectionManager.sendCommand(VdjScriptBuilder.stemResetAll(deckId))
    }

    fun setMixerChannelMode(mode: MixerChannelMode) {
        _mixer.update { it.copy(channelMode = mode) }
    }

    fun setEqHigh(deckId: DeckId, value: Float) {
        val v = value.coerceIn(0f, 1f)
        updateDeck(deckId) { it.copy(eqHigh = v) }
        connectionManager.sendCommand(VdjScriptBuilder.eqHigh(deckId, v))
    }

    fun setEqMid(deckId: DeckId, value: Float) {
        val v = value.coerceIn(0f, 1f)
        updateDeck(deckId) { it.copy(eqMid = v) }
        connectionManager.sendCommand(VdjScriptBuilder.eqMid(deckId, v))
    }

    fun setEqLow(deckId: DeckId, value: Float) {
        val v = value.coerceIn(0f, 1f)
        updateDeck(deckId) { it.copy(eqLow = v) }
        connectionManager.sendCommand(VdjScriptBuilder.eqLow(deckId, v))
    }

    fun toggleEqKill(deckId: DeckId, band: String) {
        updateDeck(deckId) {
            when (band) {
                "high" -> it.copy(eqHighKill = !it.eqHighKill)
                "mid" -> it.copy(eqMidKill = !it.eqMidKill)
                "low" -> it.copy(eqLowKill = !it.eqLowKill)
                else -> it
            }
        }
        connectionManager.sendCommand(VdjScriptBuilder.eqKill(deckId, band))
    }

    fun setFilter(deckId: DeckId, value: Float) {
        val v = value.coerceIn(0f, 1f)
        updateDeck(deckId) { it.copy(filter = v) }
        connectionManager.sendCommand(VdjScriptBuilder.filter(deckId, v))
    }

    fun setGain(deckId: DeckId, value: Float) {
        val v = value.coerceIn(0f, 1f)
        updateDeck(deckId) { it.copy(gain = v) }
        connectionManager.sendCommand(VdjScriptBuilder.gain(deckId, v))
    }

    fun setVolume(deckId: DeckId, value: Float) {
        val v = value.coerceIn(0f, 1f)
        updateDeck(deckId) { it.copy(volume = v) }
        connectionManager.sendCommand(VdjScriptBuilder.volume(deckId, v))
    }

    // --- Mixer, XY FX & Auto-Fade ---
    fun setCrossfader(value: Float) {
        autoFadeJob?.cancel()
        val v = value.coerceIn(0f, 1f)
        _mixer.update { it.copy(crossfader = v, isAutoFading = false) }
        connectionManager.sendCommand(VdjScriptBuilder.crossfader(v))
    }

    fun autoFadeTo(targetDeck: DeckId) {
        autoFadeJob?.cancel()
        val startVal = _mixer.value.crossfader
        val endVal = if (targetDeck == DeckId.A) 0f else 1f
        _mixer.update { it.copy(isAutoFading = true) }

        autoFadeJob = viewModelScope.launch {
            val steps = 40
            for (i in 1..steps) {
                if (!isActive) break
                val t = i / steps.toFloat()
                val next = startVal + (endVal - startVal) * t
                _mixer.update { it.copy(crossfader = next) }
                connectionManager.sendCommand(VdjScriptBuilder.crossfader(next))
                delay(55L)
            }
            _mixer.update { it.copy(crossfader = endVal, isAutoFading = false) }
        }
    }

    fun setCrossfaderCurve(curve: CrossfaderCurve) {
        _mixer.update { it.copy(crossfaderCurve = curve) }
        connectionManager.sendCommand(VdjScriptBuilder.crossfaderCurve(curve))
    }

    fun setMasterVolume(value: Float) {
        val v = value.coerceIn(0f, 1f)
        _mixer.update { it.copy(masterVolume = v) }
        connectionManager.sendCommand(VdjScriptBuilder.masterVolume(v))
    }

    fun selectEffect(effect: EffectType) {
        _mixer.update { it.copy(selectedEffect = effect) }
    }

    fun selectEffectStemTarget(target: StemFxTarget) {
        _mixer.update { it.copy(effectStemTarget = target) }
        if (_mixer.value.effectActive) {
            connectionManager.sendCommand(
                VdjScriptBuilder.effectToggle(_mixer.value.selectedEffect, true, target)
            )
        }
    }

    fun toggleEffect() {
        val next = !_mixer.value.effectActive
        val fx = _mixer.value.selectedEffect
        val target = _mixer.value.effectStemTarget
        _mixer.update { it.copy(effectActive = next) }
        connectionManager.sendCommand(VdjScriptBuilder.effectToggle(fx, next, target))
    }

    fun setEffectWetDry(value: Float) {
        val v = value.coerceIn(0f, 1f)
        _mixer.update { it.copy(effectWetDry = v) }
        connectionManager.sendCommand(VdjScriptBuilder.effectWetDry(_mixer.value.selectedEffect, v))
    }

    fun setEffectXy(x: Float, y: Float, active: Boolean) {
        val nx = x.coerceIn(0f, 1f)
        val ny = y.coerceIn(0f, 1f)
        val fx = _mixer.value.selectedEffect
        val target = _mixer.value.effectStemTarget
        val wasActive = _mixer.value.effectActive
        _mixer.update {
            it.copy(
                effectParamX = nx,
                effectWetDry = ny,
                effectActive = active
            )
        }
        if (wasActive != active) {
            connectionManager.sendCommand(VdjScriptBuilder.effectToggle(fx, active, target))
        }
        if (active) {
            connectionManager.sendCommand(VdjScriptBuilder.effectParamX(fx, nx))
            connectionManager.sendCommand(VdjScriptBuilder.effectWetDry(fx, ny))
        }
    }

    fun setEffectBeatSync(beat: String) {
        _mixer.update { it.copy(effectBeatSync = beat) }
        connectionManager.sendCommand(VdjScriptBuilder.effectBeatSync(_mixer.value.selectedEffect, beat))
    }

    // --- Library & Session Log ---
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        applyLibraryFilter()
    }

    fun selectCrate(crate: String) {
        _selectedCrate.value = crate
        applyLibraryFilter()
    }

    fun setSortMode(mode: LibrarySortMode) {
        _sortMode.value = mode
        applyLibraryFilter()
    }

    fun loadTrackToDeck(track: LibraryTrack, deckId: DeckId) {
        updateDeck(deckId) {
            it.copy(
                title = track.title,
                artist = track.artist,
                bpm = track.bpm,
                musicalKey = track.musicalKey,
                keyShiftSemitones = 0,
                elapsedSeconds = 0.0,
                totalSeconds = track.durationSeconds.toDouble(),
                isPlaying = false,
                stems = StemsState(),
                waveformPeaks = generateDeterministicWaveform(track.title + track.artist)
            )
        }
        connectionManager.sendCommand(VdjScriptBuilder.loadTrack(deckId, track.filePath))
        val log = SessionLogEntry(
            timestampMillis = System.currentTimeMillis(),
            deckId = deckId,
            title = track.title,
            artist = track.artist,
            bpm = track.bpm,
            musicalKey = track.musicalKey,
            notes = "Loaded from ${track.crateName}"
        )
        dbHelper.insertSessionLog(log)
        _sessionLogs.value = dbHelper.getSessionLogs()
        showToast("Loaded \"${track.title}\" to Deck ${deckId.label}")
    }

    fun syncCurrentDeckInfoToLibraryCache() {
        val conn = connectionState.value
        if (conn !is ConnectionState.Connected) {
            showToast("Connect to VirtualDJ to sync active deck tracks into the local library cache.")
            return
        }
        viewModelScope.launch {
            val loaded = listOf(_deckA.value, _deckB.value)
                .filter { it.title.isNotBlank() }
                .map { deck ->
                    LibraryTrack(
                        id = "vdj_${deck.title.hashCode()}_${deck.artist.hashCode()}",
                        title = deck.title,
                        artist = deck.artist.ifBlank { "Unknown Artist" },
                        bpm = deck.bpm,
                        musicalKey = deck.musicalKey,
                        energy = 7,
                        durationSeconds = deck.totalSeconds.toInt(),
                        crateName = "VirtualDJ Live",
                        filePath = deck.title,
                        lastLoadedAt = System.currentTimeMillis()
                    )
                }
            if (loaded.isNotEmpty()) {
                libraryRepo.cacheTracks(loaded)
                refreshLibrary()
                showToast("Cached ${loaded.size} active VirtualDJ track(s) offline.")
            } else {
                val res = networkClient.query(conn.host, conn.port, "get_browsed_song 'title'", _settings.value.bearerToken)
                if (res is VdjResponse.Success && res.data.isNotBlank()) {
                    val trk = LibraryTrack(
                        id = "vdj_browsed_${res.data.hashCode()}",
                        title = res.data,
                        artist = "VirtualDJ Browser",
                        bpm = 0.0,
                        musicalKey = "--",
                        energy = 5,
                        durationSeconds = 0,
                        crateName = "VirtualDJ Browser",
                        filePath = res.data
                    )
                    libraryRepo.cacheTracks(listOf(trk))
                    refreshLibrary()
                    showToast("Cached selected VirtualDJ browser track.")
                } else {
                    showToast("Load a track in VirtualDJ first to capture its metadata.")
                }
            }
        }
    }

    fun importPlaylistText(content: String, crateName: String) {
        libraryRepo.parseM3uOrJsonPlaylist(content, crateName).fold(
            onSuccess = { tracks ->
                if (tracks.isEmpty()) {
                    showToast("No tracks found in the selected playlist file.")
                } else {
                    libraryRepo.cacheTracks(tracks)
                    refreshLibrary()
                    showToast("Imported ${tracks.size} tracks into crate \"$crateName\".")
                }
            },
            onFailure = { err ->
                showToast("Could not import playlist: ${err.localizedMessage ?: "Invalid format"}")
            }
        )
    }

    fun clearSessionLogs() {
        dbHelper.clearSessionLogs()
        _sessionLogs.value = emptyList()
    }

    private fun refreshLibrary() {
        val tracks = libraryRepo.getCachedTracks()
        _allTracks.value = tracks
        val crates = listOf("All Crates") + tracks.map { it.crateName }.distinct().sorted()
        _libraryCrates.value = crates
        applyLibraryFilter()
    }

    private fun applyLibraryFilter() {
        _filteredTracks.value = libraryRepo.filterAndSort(
            tracks = _allTracks.value,
            query = _searchQuery.value,
            crate = _selectedCrate.value,
            sortMode = _sortMode.value
        )
    }

    // --- Recording & Set Timer ---
    fun setRecordingTarget(target: RecordingTarget) {
        _recordingTarget.value = target
    }

    fun hasRecordPermission(): Boolean = audioRecorder.hasRecordAudioPermission()

    fun startRecording() {
        val connected = connectionState.value is ConnectionState.Connected
        audioRecorder.startRecording(_recordingTarget.value, isVdjConnected = connected)
    }

    fun stopRecording() {
        audioRecorder.stopRecording()
    }

    fun startSetTimer() {
        if (_isSetTimerRunning.value) return
        _isSetTimerRunning.value = true
        setTimerJob?.cancel()
        setTimerJob = viewModelScope.launch {
            while (isActive && _isSetTimerRunning.value) {
                delay(1000L)
                _setTimerSeconds.update { it + 1L }
            }
        }
    }

    fun pauseSetTimer() {
        _isSetTimerRunning.value = false
        setTimerJob?.cancel()
    }

    fun resetSetTimer() {
        pauseSetTimer()
        _setTimerSeconds.value = 0L
    }

    // --- Controllers & MIDI Mappings ---
    fun refreshControllers() {
        controllerManager.refreshUsbDevices()
    }

    fun requestUsbAccess() {
        controllerManager.requestUsbPermissionForAll()
    }

    fun startBleMidiScan() {
        controllerManager.startBleMidiScan()
    }

    fun connectBleMidiDevice(device: BluetoothDevice) {
        controllerManager.connectBleMidiDevice(device)
    }

    fun selectMappingProfile(profileId: String) {
        val profile = _mappingProfiles.value.firstOrNull { it.id == profileId } ?: return
        mappingEngine.setActiveProfile(profile)
        saveSettings(_settings.value.copy(activeMappingId = profile.id))
    }

    fun startMidiLearn(action: VdjAction, deckTarget: DeckTarget, isRelative: Boolean = false) {
        mappingEngine.startMidiLearn(action, deckTarget, isRelative)
    }

    fun cancelMidiLearn() {
        mappingEngine.cancelMidiLearn()
    }

    fun importMappingJson(jsonText: String) {
        MappingJsonSerializer.fromJson(jsonText, forceCustom = true).fold(
            onSuccess = { profile ->
                dbHelper.upsertMapping(profile)
                refreshMappings(selectId = profile.id)
                showToast("Imported controller mapping \"${profile.name}\" (${profile.entries.size} controls).")
            },
            onFailure = { err ->
                showToast("Mapping JSON error: ${err.localizedMessage ?: "Invalid JSON format"}")
            }
        )
    }

    fun exportActiveMappingJson(): String {
        val current = activeProfile.value ?: return "{}"
        return MappingJsonSerializer.toJson(current)
    }

    fun deleteCustomMapping(id: String) {
        dbHelper.deleteMapping(id)
        refreshMappings(selectId = "pioneer_ddj_400")
    }

    private fun refreshMappings(selectId: String) {
        val all = dbHelper.getAllMappings()
        _mappingProfiles.value = all
        val chosen = all.firstOrNull { it.id == selectId } ?: all.firstOrNull()
        if (chosen != null) {
            mappingEngine.setActiveProfile(chosen)
            if (_settings.value.activeMappingId != chosen.id) {
                saveSettings(_settings.value.copy(activeMappingId = chosen.id))
            }
        }
    }

    private fun handleMidiMappedAction(entry: MidiMappingEntry, value: Float, relativeDelta: Float) {
        val deck = when (entry.deckTarget) {
            DeckTarget.DECK_A -> DeckId.A
            DeckTarget.DECK_B -> DeckId.B
            DeckTarget.MASTER -> DeckId.A
        }

        when (entry.action) {
            VdjAction.PLAY_PAUSE -> togglePlayPause(deck)
            VdjAction.CUE -> triggerCue(deck)
            VdjAction.SYNC -> toggleSync(deck)
            VdjAction.KEY_LOCK -> toggleKeyLock(deck)
            VdjAction.SLIP_MODE -> toggleSlipMode(deck)
            VdjAction.INSTANT_DOUBLE -> instantDouble(deck)
            VdjAction.KEY_SHIFT_UP -> shiftKey(deck, 1)
            VdjAction.KEY_SHIFT_DOWN -> shiftKey(deck, -1)
            VdjAction.PITCH_FADER -> {
                val range = _settings.value.pitchRangePercent
                val pitch = (value * 2f - 1f) * range
                setPitchPercent(deck, pitch)
            }
            VdjAction.JOG_TOUCH -> onJogTouch(deck, value > 0.5f)
            VdjAction.JOG_WHEEL -> {
                val delta = if (abs(relativeDelta) > 0f) relativeDelta else (value - 0.5f)
                onJogDelta(deck, delta)
            }
            VdjAction.LOOP_IN -> setLoopIn(deck)
            VdjAction.LOOP_OUT -> setLoopOut(deck)
            VdjAction.LOOP_TOGGLE -> toggleLoop(deck)
            VdjAction.LOOP_HALF -> halveLoop(deck)
            VdjAction.LOOP_DOUBLE -> doubleLoop(deck)
            VdjAction.BEAT_JUMP_BACK -> beatJump(deck, -4f)
            VdjAction.BEAT_JUMP_FWD -> beatJump(deck, 4f)
            VdjAction.HOT_CUE_1 -> triggerPad(deck, 1)
            VdjAction.HOT_CUE_2 -> triggerPad(deck, 2)
            VdjAction.HOT_CUE_3 -> triggerPad(deck, 3)
            VdjAction.HOT_CUE_4 -> triggerPad(deck, 4)
            VdjAction.HOT_CUE_5 -> triggerPad(deck, 5)
            VdjAction.HOT_CUE_6 -> triggerPad(deck, 6)
            VdjAction.HOT_CUE_7 -> triggerPad(deck, 7)
            VdjAction.HOT_CUE_8 -> triggerPad(deck, 8)
            VdjAction.STEM_VOCAL_LEVEL -> setStemLevel(deck, StemType.VOCAL, value)
            VdjAction.STEM_INST_LEVEL -> setStemLevel(deck, StemType.INSTRUMENTS, value)
            VdjAction.STEM_BASS_LEVEL -> setStemLevel(deck, StemType.BASS, value)
            VdjAction.STEM_DRUMS_LEVEL -> setStemLevel(deck, StemType.DRUMS, value)
            VdjAction.STEM_VOCAL_MUTE -> toggleStemMute(deck, StemType.VOCAL)
            VdjAction.STEM_INST_MUTE -> toggleStemMute(deck, StemType.INSTRUMENTS)
            VdjAction.STEM_BASS_MUTE -> toggleStemMute(deck, StemType.BASS)
            VdjAction.STEM_DRUMS_MUTE -> toggleStemMute(deck, StemType.DRUMS)
            VdjAction.STEM_ACAPELLA -> isolateAcapella(deck)
            VdjAction.STEM_INSTRUMENTAL -> isolateInstrumental(deck)
            VdjAction.EQ_HIGH -> setEqHigh(deck, value)
            VdjAction.EQ_MID -> setEqMid(deck, value)
            VdjAction.EQ_LOW -> setEqLow(deck, value)
            VdjAction.EQ_HIGH_KILL -> toggleEqKill(deck, "high")
            VdjAction.EQ_MID_KILL -> toggleEqKill(deck, "mid")
            VdjAction.EQ_LOW_KILL -> toggleEqKill(deck, "low")
            VdjAction.FILTER -> setFilter(deck, value)
            VdjAction.GAIN -> setGain(deck, value)
            VdjAction.VOLUME -> setVolume(deck, value)
            VdjAction.CROSSFADER -> setCrossfader(value)
            VdjAction.MASTER_VOLUME -> setMasterVolume(value)
            VdjAction.AUTO_FADE_A -> autoFadeTo(DeckId.A)
            VdjAction.AUTO_FADE_B -> autoFadeTo(DeckId.B)
            VdjAction.FX_TOGGLE -> toggleEffect()
            VdjAction.FX_WET_DRY -> setEffectWetDry(value)
            VdjAction.BROWSER_SCROLL_UP -> connectionManager.sendCommand(VdjScriptBuilder.browserScroll(-1))
            VdjAction.BROWSER_SCROLL_DOWN -> connectionManager.sendCommand(VdjScriptBuilder.browserScroll(1))
            VdjAction.LOAD_TRACK -> connectionManager.sendCommand(VdjScriptBuilder.loadSelected(deck))
        }
    }

    // --- Settings ---
    fun toggleNightMode() {
        saveSettings(_settings.value.copy(nightMode = !_settings.value.nightMode))
    }

    fun toggleHighContrastMode() {
        saveSettings(_settings.value.copy(highContrastMode = !_settings.value.highContrastMode))
    }

    fun toggleKeepScreenAwake() {
        saveSettings(_settings.value.copy(keepScreenAwake = !_settings.value.keepScreenAwake))
    }

    fun toggleLeftHandedLayout() {
        saveSettings(_settings.value.copy(leftHandedLayout = !_settings.value.leftHandedLayout))
    }

    fun toggleAutoReconnect() {
        saveSettings(_settings.value.copy(autoReconnect = !_settings.value.autoReconnect))
    }

    fun setPitchRange(rangePercent: Float) {
        saveSettings(_settings.value.copy(pitchRangePercent = rangePercent))
    }

    private fun saveSettings(updated: AppSettings) {
        _settings.value = updated
        settingsRepo.save(updated)
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun getDeck(deckId: DeckId): DeckState = if (deckId == DeckId.A) _deckA.value else _deckB.value

    private fun updateDeck(deckId: DeckId, transform: (DeckState) -> DeckState) {
        if (deckId == DeckId.A) _deckA.update(transform) else _deckB.update(transform)
    }

    private fun generateDeterministicWaveform(seedText: String): List<Float> {
        var hash = seedText.hashCode()
        return List(64) { idx ->
            hash = hash * 1664525 + 1013904223 + idx
            val normalized = ((hash ushr 16) and 0xFF) / 255f
            0.22f + normalized * 0.78f
        }
    }

    override fun onCleared() {
        super.onCleared()
        controllerManager.stop()
        connectionManager.disconnect()
    }
}
