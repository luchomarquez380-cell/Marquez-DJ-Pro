package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.view.Surface
import androidx.annotation.RequiresApi
import com.example.model.CrossfaderCurve
import com.example.model.DeckId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.sin

data class LocalMediaMeta(
    val title: String,
    val artist: String,
    val durationSeconds: Int,
    val isVideo: Boolean
)

/**
 * Real-time dual-deck local MP4 video + sound playback manager built on Android MediaPlayer
 * and TextureView Surfaces (API 21+ compatible, zero extra library bloat).
 * Thread-safe and hardened against Surface lifecycle transitions and backgrounding.
 */
class DeckVideoPlayerManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val lock = Any()
    private val players = ConcurrentHashMap<DeckId, MediaPlayer>()
    private val prepared = ConcurrentHashMap<DeckId, Boolean>().apply {
        put(DeckId.A, false)
        put(DeckId.B, false)
    }
    private val surfaces = ConcurrentHashMap<DeckId, Surface>()
    private val wantsPlay = ConcurrentHashMap<DeckId, Boolean>().apply {
        put(DeckId.A, false)
        put(DeckId.B, false)
    }
    private val currentUris = ConcurrentHashMap<DeckId, String>()

    fun attachSurface(deckId: DeckId, surface: Surface?) {
        synchronized(lock) {
            if (surface == null) {
                surfaces.remove(deckId)
                runCatching { players[deckId]?.setSurface(null) }
                return
            }
            if (!surface.isValid) return
            surfaces[deckId] = surface
            runCatching { players[deckId]?.setSurface(surface) }
        }
    }

    fun detachSurfaceIfMatches(deckId: DeckId, expectedSurface: Surface?) {
        if (expectedSurface == null) return
        synchronized(lock) {
            val current = surfaces[deckId]
            if (current === expectedSurface) {
                surfaces.remove(deckId)
                runCatching { players[deckId]?.setSurface(null) }
            }
        }
    }

    fun loadUri(
        deckId: DeckId,
        uriString: String,
        initialGain: Float,
        seekFraction: Float = 0f,
        autoPlay: Boolean = false,
        onPrepared: (durationSec: Double, hasVideo: Boolean) -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull()
        if (uri == null) {
            onError("Invalid media URI.")
            return
        }

        synchronized(lock) {
            releaseDeckInternal(deckId)
            prepared[deckId] = false
            wantsPlay[deckId] = autoPlay
            currentUris[deckId] = uriString
        }

        val mp = MediaPlayer()
        players[deckId] = mp

        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            mp.setDataSource(context, uri)
            surfaces[deckId]?.takeIf { it.isValid }?.let { mp.setSurface(it) }

            mp.setOnPreparedListener { player ->
                if (players[deckId] !== player) {
                    runCatching { player.release() }
                    return@setOnPreparedListener
                }
                prepared[deckId] = true
                val durSec = runCatching { (player.duration.coerceAtLeast(0)) / 1000.0 }.getOrDefault(0.0)
                val hasVideo = runCatching { player.videoWidth > 0 && player.videoHeight > 0 }.getOrDefault(false)
                runCatching { player.setVolume(initialGain, initialGain) }
                if (seekFraction > 0f && durSec > 0.0) {
                    runCatching {
                        val ms = (durSec * 1000.0 * seekFraction.coerceIn(0f, 1f)).toInt()
                        player.seekTo(ms)
                    }
                }
                onPrepared(durSec, hasVideo)
                if (wantsPlay[deckId] == true) {
                    runCatching { player.start() }
                }
            }
            mp.setOnCompletionListener {
                wantsPlay[deckId] = false
                onCompleted()
            }
            mp.setOnErrorListener { player, what, extra ->
                if (players[deckId] === player) {
                    prepared[deckId] = false
                    wantsPlay[deckId] = false
                    onError("Video/audio decoder error ($what/$extra).")
                }
                true
            }
            mp.prepareAsync()
        }.onFailure { err ->
            synchronized(lock) {
                if (players[deckId] === mp) {
                    prepared[deckId] = false
                    wantsPlay[deckId] = false
                    players.remove(deckId)
                }
            }
            runCatching { mp.release() }
            onError(err.localizedMessage ?: "Could not open media file.")
        }
    }

    fun setPlaying(deckId: DeckId, play: Boolean) {
        wantsPlay[deckId] = play
        val mp = players[deckId] ?: return
        if (prepared[deckId] != true) return
        runCatching {
            if (play && !mp.isPlaying) {
                mp.start()
            } else if (!play && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    fun pauseForBackground() {
        DeckId.entries.forEach { deckId ->
            val mp = players[deckId] ?: return@forEach
            if (prepared[deckId] == true) {
                runCatching {
                    if (mp.isPlaying) mp.pause()
                }
            }
        }
    }

    fun cueToStart(deckId: DeckId) {
        wantsPlay[deckId] = false
        val mp = players[deckId] ?: return
        if (prepared[deckId] != true) return
        runCatching {
            if (mp.isPlaying) mp.pause()
            mp.seekTo(0)
        }
    }

    fun seekToFraction(deckId: DeckId, fraction: Float) {
        val mp = players[deckId] ?: return
        if (prepared[deckId] != true) return
        runCatching {
            val dur = mp.duration
            if (dur > 0) {
                mp.seekTo((dur * fraction.coerceIn(0f, 1f)).toInt())
            }
        }
    }

    fun setPitchPercent(deckId: DeckId, pitchPercent: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val mp = players[deckId] ?: return
        if (prepared[deckId] != true) return
        val speed = (1f + pitchPercent / 100f).coerceIn(0.5f, 2f)
        Api23SpeedHelper.applySpeed(mp, speed)
    }

    fun updateMixGain(
        deckId: DeckId,
        deckVolume: Float,
        crossfader: Float,
        masterVolume: Float,
        curve: CrossfaderCurve
    ) {
        val mp = players[deckId] ?: return
        if (prepared[deckId] != true) return
        val xfGain = computeCrossfaderGain(deckId, crossfader, curve)
        val finalGain = (deckVolume * xfGain * masterVolume).coerceIn(0f, 1f)
        runCatching { mp.setVolume(finalGain, finalGain) }
    }

    fun getCurrentPositionSeconds(deckId: DeckId): Double? {
        val mp = players[deckId] ?: return null
        if (prepared[deckId] != true) return null
        return runCatching { mp.currentPosition / 1000.0 }.getOrNull()
    }

    fun isLoaded(deckId: DeckId): Boolean = prepared[deckId] == true

    suspend fun extractArtworkBitmap(uriString: String, isVideoHint: Boolean): Bitmap? =
        withContext(Dispatchers.IO) {
            val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val embedded = retriever.embeddedPicture
                if (embedded != null && embedded.isNotEmpty()) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(embedded, 0, embedded.size, opts)
                    var sampleSize = 1
                    val maxDim = maxOf(opts.outWidth, opts.outHeight)
                    while (maxDim / sampleSize > 320) {
                        sampleSize *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val bmp = BitmapFactory.decodeByteArray(embedded, 0, embedded.size, decodeOpts)
                    if (bmp != null) return@withContext bmp
                }

                val hasVideo = isVideoHint ||
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
                if (hasVideo) {
                    val frame = retriever.getFrameAtTime(2_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(0L)
                    if (frame != null) {
                        val scale = 256f / maxOf(frame.width, frame.height).coerceAtLeast(1)
                        return@withContext if (scale < 1f) {
                            val w = (frame.width * scale).toInt().coerceAtLeast(1)
                            val h = (frame.height * scale).toInt().coerceAtLeast(1)
                            val scaled = Bitmap.createScaledBitmap(frame, w, h, true)
                            if (scaled !== frame) frame.recycle()
                            scaled
                        } else {
                            frame
                        }
                    }
                }
                null
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    fun probeMetadata(uri: Uri, fallbackName: String, onResult: (LocalMediaMeta) -> Unit) {
        scope.launch(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            var title = fallbackName.substringBeforeLast('.').ifBlank { "Local Media" }
            var artist = "Local Device"
            var durationSec = 0
            var hasVideo = false
            runCatching {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }?.let { artist = it }
                durationSec = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.div(1000L) ?: 0L).toInt()
                hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
            }
            runCatching { retriever.release() }
            withContext(Dispatchers.Main) {
                onResult(
                    LocalMediaMeta(
                        title = title,
                        artist = artist,
                        durationSeconds = durationSec,
                        isVideo = hasVideo
                    )
                )
            }
        }
    }

    fun releaseDeck(deckId: DeckId) {
        synchronized(lock) {
            releaseDeckInternal(deckId)
        }
    }

    private fun releaseDeckInternal(deckId: DeckId) {
        prepared[deckId] = false
        wantsPlay[deckId] = false
        currentUris.remove(deckId)
        players.remove(deckId)?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }

    fun releaseAll() {
        releaseDeck(DeckId.A)
        releaseDeck(DeckId.B)
        synchronized(lock) {
            surfaces.clear()
        }
    }

    companion object {
        fun computeCrossfaderGain(deckId: DeckId, crossfader: Float, curve: CrossfaderCurve): Float {
            val x = crossfader.coerceIn(0f, 1f)
            return when (curve) {
                CrossfaderCurve.SMOOTH -> {
                    val angle = x * (Math.PI / 2.0)
                    if (deckId == DeckId.A) cos(angle).toFloat() else sin(angle).toFloat()
                }
                CrossfaderCurve.SHARP -> {
                    if (deckId == DeckId.A) (1f - x) else x
                }
                CrossfaderCurve.CUT -> {
                    if (deckId == DeckId.A) {
                        if (x > 0.92f) 0f else 1f
                    } else {
                        if (x < 0.08f) 0f else 1f
                    }
                }
            }.coerceIn(0f, 1f)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.M)
private object Api23SpeedHelper {
    fun applySpeed(player: MediaPlayer, speed: Float) {
        runCatching {
            val wasPlaying = player.isPlaying
            val params: PlaybackParams = player.playbackParams
            params.speed = speed
            player.playbackParams = params
            if (!wasPlaying && player.isPlaying) {
                player.pause()
            }
        }
    }
}
