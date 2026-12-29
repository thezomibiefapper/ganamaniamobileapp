package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import com.example.model.SynthPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface AudioDeck {
    val label: String
    fun play()
    fun pause()
    fun seek(sec: Double)
    fun setPlaybackRate(rate: Float)
    fun setVolume(vol01: Float)
    fun currentTimeMs(): Double
    fun durationMs(): Double
    fun isEnded(): Boolean
    fun destroy()
}

class SynthAudioDeck(
    preset: SynthPreset,
    onEnded: () -> Unit,
) : AudioDeck {
    override val label: String = "Offline Synth Original"
    private val engine = SynthAudioEngine(preset, onEnded)

    override fun play() = engine.play()
    override fun pause() = engine.pause()
    override fun seek(sec: Double) = engine.seek(sec)
    override fun setPlaybackRate(rate: Float) = engine.setPlaybackRate(rate)
    override fun setVolume(vol01: Float) = engine.setVolume(vol01)
    override fun currentTimeMs(): Double = engine.getCurrentTimeMs()
    override fun durationMs(): Double = engine.getDurationMs()
    override fun isEnded(): Boolean = engine.isEnded()
    override fun destroy() = engine.destroy()
}

class MediaPlayerAudioDeck private constructor(
    private val player: MediaPlayer,
    private val fallbackDurationMs: Double,
    override val label: String,
    private val onEndedFlag: () -> Boolean,
) : AudioDeck {

    private var currentRate = 1.0f
    private var playingState = false
    private var lastRawPosMs = -1.0
    private var anchorPosMs = 0.0
    private var anchorNanos = 0L

    override fun play() {
        try {
            if (!player.isPlaying) {
                player.start()
                applyRate(currentRate)
                playingState = true
                lastRawPosMs = player.currentPosition.toDouble()
                anchorPosMs = lastRawPosMs
                anchorNanos = android.os.SystemClock.elapsedRealtimeNanos()
            }
        } catch (_: Throwable) {
        }
    }

    override fun pause() {
        try {
            playingState = false
            if (player.isPlaying) player.pause()
            lastRawPosMs = player.currentPosition.toDouble()
            anchorPosMs = lastRawPosMs
            anchorNanos = android.os.SystemClock.elapsedRealtimeNanos()
        } catch (_: Throwable) {
        }
    }

    override fun seek(sec: Double) {
        try {
            val targetMs = (sec * 1000.0).toInt().coerceAtLeast(0)
            player.seekTo(targetMs)
            lastRawPosMs = targetMs.toDouble()
            anchorPosMs = lastRawPosMs
            anchorNanos = android.os.SystemClock.elapsedRealtimeNanos()
        } catch (_: Throwable) {
        }
    }

    override fun setPlaybackRate(rate: Float) {
        currentRate = rate.coerceIn(0.5f, 2.0f)
        applyRate(currentRate)
        anchorPosMs = currentTimeMs()
        anchorNanos = android.os.SystemClock.elapsedRealtimeNanos()
    }

    private fun applyRate(rate: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                if (player.isPlaying) {
                    val params = PlaybackParams().setSpeed(rate)
                    player.playbackParams = params
                }
            } catch (_: Throwable) {
            }
        }
    }

    override fun setVolume(vol01: Float) {
        val v = vol01.coerceIn(0f, 1f)
        try {
            player.setVolume(v, v)
        } catch (_: Throwable) {
        }
    }

    override fun currentTimeMs(): Double = try {
        val raw = player.currentPosition.toDouble()
        val nowNs = android.os.SystemClock.elapsedRealtimeNanos()
        if (!playingState || !player.isPlaying) {
            lastRawPosMs = raw
            anchorPosMs = raw
            anchorNanos = nowNs
            raw
        } else {
            if (raw != lastRawPosMs || anchorNanos == 0L) {
                lastRawPosMs = raw
                anchorPosMs = raw
                anchorNanos = nowNs
                raw
            } else {
                val elapsedMs = (nowNs - anchorNanos) / 1_000_000.0 * currentRate
                (anchorPosMs + elapsedMs).coerceAtMost(raw + 60.0)
            }
        }
    } catch (_: Throwable) {
        0.0
    }

    override fun durationMs(): Double = try {
        val d = player.duration
        if (d > 0) d.toDouble() else fallbackDurationMs
    } catch (_: Throwable) {
        fallbackDurationMs
    }

    override fun isEnded(): Boolean = onEndedFlag()

    override fun destroy() {
        try {
            if (player.isPlaying) player.stop()
        } catch (_: Throwable) {}
        try {
            player.release()
        } catch (_: Throwable) {}
    }

    companion object {
        suspend fun createFromUrlOrUri(
            context: Context,
            url: String?,
            localUri: Uri?,
            fallbackDurationMs: Double,
            label: String,
            onEnded: () -> Unit,
        ): MediaPlayerAudioDeck = withContext(Dispatchers.IO) {
            var completed = false
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
            }
            mp.setOnCompletionListener {
                completed = true
                onEnded()
            }

            try {
                if (localUri != null) {
                    mp.setDataSource(context, localUri)
                } else if (!url.isNullOrBlank()) {
                    mp.setDataSource(url)
                } else {
                    error("No audio source provided.")
                }

                suspendCancellableCoroutine { cont ->
                    mp.setOnPreparedListener {
                        if (cont.isActive) cont.resume(Unit)
                    }
                    mp.setOnErrorListener { _, what, extra ->
                        if (cont.isActive) {
                            cont.resumeWithException(
                                IllegalStateException("Audio stream unavailable (error $what/$extra). Try an offline Synth track or check internet connection."),
                            )
                        }
                        true
                    }
                    cont.invokeOnCancellation {
                        try { mp.release() } catch (_: Throwable) {}
                    }
                    mp.prepareAsync()
                }
                MediaPlayerAudioDeck(mp, fallbackDurationMs, label) { completed }
            } catch (t: Throwable) {
                try { mp.release() } catch (_: Throwable) {}
                throw t
            }
        }
    }
}
