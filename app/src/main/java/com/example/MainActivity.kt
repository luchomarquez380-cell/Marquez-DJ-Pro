package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.RecordingInfo
import com.example.model.RecordingTarget
import com.example.ui.MainScreen
import com.example.ui.theme.VdjMobileTheme
import com.example.viewmodel.VdjViewModel
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: VdjViewModel by viewModels()
    private var pendingWavExportFile: File? = null

    private val mountFolderTreeLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.onMountFolderTree(treeUri)
        }
    }

    private val exportMappingLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(viewModel.exportActiveMappingJson())
                }
                viewModel.showToast("Exported controller mapping JSON.")
            }.onFailure {
                viewModel.showToast("Failed to export mapping JSON.")
            }
        }
    }

    private val exportWavLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        val src = pendingWavExportFile
        if (uri != null && src != null && src.exists()) {
            runCatching {
                contentResolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { inp -> inp.copyTo(out) }
                }
                viewModel.showToast("Saved WAV recording copy.")
            }.onFailure {
                viewModel.showToast("Could not export WAV recording.")
            }
        }
        pendingWavExportFile = null
    }

    private val recordAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startRecording()
        } else {
            viewModel.showToast("Microphone permission is needed for Phone WAV recording. You can still record on Computer.")
        }
    }

    private val blePermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val anyDenied = results.values.any { !it }
        if (anyDenied) {
            viewModel.showToast("Bluetooth permission is required to scan for wireless MIDI controllers.")
        } else {
            viewModel.startBleMidiScan()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState != null) {
            viewModel.dismissStartupIntro()
        }

        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onPause(owner: LifecycleOwner) {
                viewModel.onAppBackgrounded()
            }

            override fun onStop(owner: LifecycleOwner) {
                viewModel.onAppBackgrounded()
            }

            override fun onResume(owner: LifecycleOwner) {
                viewModel.onAppResumed()
            }
        })

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            LaunchedEffect(settings.keepScreenAwake) {
                if (settings.keepScreenAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            VdjMobileTheme(
                nightMode = settings.nightMode,
                highContrastMode = settings.highContrastMode
            ) {
                MainScreen(
                    viewModel = viewModel,
                    onRequestExportMappingJson = {
                        val name = (viewModel.activeProfile.value?.id ?: "marquez_mapping") + ".json"
                        runCatching {
                            exportMappingLauncher.launch(name)
                        }.onFailure {
                            viewModel.showToast("No file saver available to export JSON.")
                        }
                    },
                    onRequestMountFolder = {
                        runCatching {
                            mountFolderTreeLauncher.launch(null)
                        }.onFailure {
                            viewModel.showToast("Folder mounting is unavailable on this device.")
                        }
                    },
                    onRequestExportRecording = { info: RecordingInfo ->
                        pendingWavExportFile = File(info.filePath)
                        runCatching {
                            exportWavLauncher.launch(info.fileName)
                        }.onFailure {
                            pendingWavExportFile = null
                            viewModel.showToast("No file saver available to export WAV.")
                        }
                    },
                    onRequestStartPhoneRecording = {
                        if (viewModel.recordingTarget.value == RecordingTarget.PHONE && !viewModel.hasRecordPermission()) {
                            runCatching {
                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        } else {
                            viewModel.startRecording()
                        }
                    },
                    onRequestBleScanWithPermissions = {
                        requestBleMidiScan()
                    },
                    onExitApp = {
                        viewModel.autoSaveSession(synchronous = true)
                        finishAffinity()
                    }
                )
            }
        }
    }

    private fun requestBleMidiScan() {
        val requiredPermissions = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
            else -> emptyArray()
        }
        if (requiredPermissions.isEmpty()) {
            viewModel.startBleMidiScan()
        } else {
            runCatching {
                blePermissionsLauncher.launch(requiredPermissions)
            }
        }
    }
}
