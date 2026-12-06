package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.net.Uri
import com.example.model.SamplerPadInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency 8-slot user-assignable SoundPool sampler + Startup Intro FX.
 * Ships with ZERO pre-loaded SFX pads — every slot starts empty until the DJ
 * assigns their own audio file from the in-app File Browser.
 */
class DjSamplerEngine(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val sampleRate = 22050
    private val samplerDir = File(context.filesDir, "user_sampler").apply { mkdirs() }
    private val prefs = context.applicationContext
        .getSharedPreferences("marquez_user_sampler", Context.MODE_PRIVATE)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .build()

    private val soundIds = IntArray(8)
    private val loadedFlags = BooleanArray(8)

    @Volatile
    private var introSoundId: Int = 0
    @Volatile
    private var introLoaded: Boolean = false
    @Volatile
    private var introPlayPending: Boolean = false
    @Volatile
    private var introAlreadyPlayedOnce: Boolean = false

    private val _pads = MutableStateFlow(
        (1..8).map { slot ->
            SamplerPadInfo(slot = slot, name = "EMPTY", isLoaded = false, isPlaying = false)
        }
    )
    val pads: StateFlow<List<SamplerPadInfo>> = _pads.asStateFlow()

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                if (sampleId == introSoundId && sampleId != 0) {
                    introLoaded = true
                    if (introPlayPending && !introAlreadyPlayedOnce) {
                        introPlayPending = false
                        introAlreadyPlayedOnce = true
                        runCatching { soundPool.play(introSoundId, 0.8f, 0.8f, 2, 0, 1f) }
                    }
                    return@setOnLoadCompleteListener
                }
                val idx = soundIds.indexOf(sampleId)
                if (idx >= 0) {
                    loadedFlags[idx] = true
                    _pads.update { list ->
                        list.mapIndexed { i, p -> if (i == idx) p.copy(isLoaded = true) else p }
                    }
                }
            }
        }
        prepareIntroAndRestoreUserSlots()
    }

    private fun prepareIntroAndRestoreUserSlots() {
        scope.launch(Dispatchers.IO) {
            // Remove any legacy pre-bundled SFX directory from older versions
            runCatching {
                File(context.filesDir, "sampler_pack").deleteRecursively()
            }

            // Prepare startup intro audio sweep
            runCatching {
                val introFile = File(context.cacheDir, "marquez_intro_fx.wav")
                if (!introFile.exists() || introFile.length() < 100L) {
                    writeStartupIntroWav(introFile)
                }
                introSoundId = soundPool.load(introFile.absolutePath, 2)
            }

            // Restore only audio samples explicitly added by the user
            for (slot in 1..8) {
                val savedPath = prefs.getString("slot_${slot}_path", null)
                val savedName = prefs.getString("slot_${slot}_name", null)
                if (!savedPath.isNullOrBlank()) {
                    val file = File(savedPath)
                    if (file.exists() && file.length() > 0L) {
                        val id = runCatching { soundPool.load(file.absolutePath, 1) }.getOrDefault(0)
                        if (id != 0) {
                            soundIds[slot - 1] = id
                            val label = savedName?.takeIf { it.isNotBlank() } ?: "AUDIO $slot"
                            _pads.update { list ->
                                list.mapIndexed { idx, p ->
                                    if (idx == slot - 1) p.copy(name = label, isLoaded = true, filePath = file.absolutePath) else p
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun playStartupIntroFx() {
        if (introAlreadyPlayedOnce) return
        if (introLoaded && introSoundId != 0) {
            introAlreadyPlayedOnce = true
            introPlayPending = false
            runCatching { soundPool.play(introSoundId, 0.8f, 0.8f, 2, 0, 1f) }
        } else {
            introPlayPending = true
        }
    }

    fun trigger(slot: Int, volume: Float = 0.85f): Boolean {
        val idx = (slot - 1).coerceIn(0, 7)
        val pad = _pads.value.getOrNull(idx) ?: return false
        val id = soundIds[idx]
        if (!pad.isLoaded || id == 0 || !loadedFlags[idx]) {
            return false
        }
        val v = volume.coerceIn(0f, 1f)
        runCatching { soundPool.play(id, v, v, 1, 0, 1f) }
        _pads.update { list ->
            list.mapIndexed { i, p -> if (i == idx) p.copy(isPlaying = true) else p }
        }
        scope.launch {
            delay(320L)
            _pads.update { list ->
                list.mapIndexed { i, p -> if (i == idx) p.copy(isPlaying = false) else p }
            }
        }
        return true
    }

    fun loadCustomSample(slot: Int, uri: Uri, displayName: String? = null) {
        val clampedSlot = slot.coerceIn(1, 8)
        val idx = clampedSlot - 1
        scope.launch(Dispatchers.IO) {
            runCatching {
                val prevId = soundIds[idx]
                if (prevId != 0) {
                    runCatching { soundPool.unload(prevId) }
                }
                loadedFlags[idx] = false

                // Clean up older copied files for this slot
                samplerDir.listFiles()?.filter { it.name.startsWith("user_slot_${clampedSlot}_") }?.forEach {
                    runCatching { it.delete() }
                }

                val ext = displayName?.substringAfterLast('.', "")?.takeIf { it.isNotBlank() } ?: "audio"
                val dest = File(samplerDir, "user_slot_${clampedSlot}_${System.currentTimeMillis()}.$ext")
                val copied = if (uri.scheme == "file" && uri.path != null) {
                    val src = File(uri.path!!)
                    if (src.exists()) {
                        src.inputStream().use { inp -> FileOutputStream(dest).use { out -> inp.copyTo(out) } }
                        true
                    } else false
                } else {
                    context.contentResolver.openInputStream(uri)?.use { inp ->
                        FileOutputStream(dest).use { out -> inp.copyTo(out) }
                        true
                    } ?: false
                }

                if (!copied || !dest.exists() || dest.length() == 0L) return@runCatching

                val id = soundPool.load(dest.absolutePath, 1)
                soundIds[idx] = id
                val label = displayName?.substringBeforeLast('.')?.take(14)?.uppercase() ?: "USER $clampedSlot"
                prefs.edit()
                    .putString("slot_${clampedSlot}_path", dest.absolutePath)
                    .putString("slot_${clampedSlot}_name", label)
                    .apply()

                _pads.update { list ->
                    list.mapIndexed { i, p ->
                        if (i == idx) p.copy(name = label, isLoaded = true, filePath = dest.absolutePath) else p
                    }
                }
            }
        }
    }

    fun clearSlot(slot: Int) {
        val clampedSlot = slot.coerceIn(1, 8)
        val idx = clampedSlot - 1
        val prevId = soundIds[idx]
        if (prevId != 0) {
            runCatching { soundPool.unload(prevId) }
        }
        soundIds[idx] = 0
        loadedFlags[idx] = false
        prefs.edit()
            .remove("slot_${clampedSlot}_path")
            .remove("slot_${clampedSlot}_name")
            .apply()
        scope.launch(Dispatchers.IO) {
            samplerDir.listFiles()?.filter { it.name.startsWith("user_slot_${clampedSlot}_") }?.forEach {
                runCatching { it.delete() }
            }
        }
        _pads.update { list ->
            list.mapIndexed { i, p ->
                if (i == idx) SamplerPadInfo(slot = clampedSlot, name = "EMPTY", isLoaded = false, isPlaying = false, filePath = "") else p
            }
        }
    }

    private fun writeStartupIntroWav(file: File) {
        val durationSec = 1.65f
        val numSamples = (sampleRate * durationSec).toInt()
        val pcm = ShortArray(numSamples)
        val rng = Random(2026)

        for (i in 0 until numSamples) {
            val t = i / sampleRate.toFloat()
            val sampleVal: Double = if (t < 0.72f) {
                val p = t / 0.72f
                val sweepFreq = 180.0 + 920.0 * (p * p)
                val tone = sin(2.0 * PI * sweepFreq * t) * 0.35
                val air = (rng.nextDouble() * 2.0 - 1.0) * 0.25 * p
                (tone + air) * p
            } else {
                val dt = t - 0.72f
                val env = exp(-2.1 * dt)
                val sub = sin(2.0 * PI * (110.0 * exp(-3.0 * dt) + 46.0) * dt) * 0.55
                val chord = (
                    sin(2.0 * PI * 220.0 * dt) +
                        0.75 * sin(2.0 * PI * 329.63 * dt) +
                        0.65 * sin(2.0 * PI * 440.0 * dt) +
                        0.50 * sin(2.0 * PI * 554.37 * dt)
                    ) * 0.24
                val transient = if (dt < 0.04f) (rng.nextDouble() * 2.0 - 1.0) * 0.35 else 0.0
                (sub + chord + transient) * env
            }

            pcm[i] = (sampleVal.coerceIn(-0.96, 0.96) * 32767.0).toInt().toShort()
        }

        writePcmWav(file, pcm)
    }

    private fun writePcmWav(file: File, pcm: ShortArray) {
        val byteOut = ByteArrayOutputStream(44 + pcm.size * 2)
        val dataBytes = pcm.size * 2
        val byteRate = sampleRate * 2
        byteOut.write("RIFF".toByteArray())
        byteOut.write(intToLe(36 + dataBytes))
        byteOut.write("WAVE".toByteArray())
        byteOut.write("fmt ".toByteArray())
        byteOut.write(intToLe(16))
        byteOut.write(shortToLe(1))
        byteOut.write(shortToLe(1))
        byteOut.write(intToLe(sampleRate))
        byteOut.write(intToLe(byteRate))
        byteOut.write(shortToLe(2))
        byteOut.write(shortToLe(16))
        byteOut.write("data".toByteArray())
        byteOut.write(intToLe(dataBytes))
        for (sample in pcm) {
            byteOut.write(shortToLe(sample.toInt()))
        }
        FileOutputStream(file).use { it.write(byteOut.toByteArray()) }
    }

    private fun intToLe(v: Int): ByteArray = byteArrayOf(
        (v and 0xFF).toByte(),
        ((v ushr 8) and 0xFF).toByte(),
        ((v ushr 16) and 0xFF).toByte(),
        ((v ushr 24) and 0xFF).toByte()
    )

    private fun shortToLe(v: Int): ByteArray = byteArrayOf(
        (v and 0xFF).toByte(),
        ((v ushr 8) and 0xFF).toByte()
    )

    fun release() {
        runCatching { soundPool.release() }
    }
}
