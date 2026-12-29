package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.SynthPreset
import com.example.model.SynthStyle
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

data class SynthStepEvent(
    val stepIndex: Int,
    val timeMs: Double,
    val leadScaleIdx: Int?,
    val isKick: Boolean,
    val isSnare: Boolean,
    val isChordHit: Boolean,
)

private fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

class DeterministicRng(seed: Long) {
    private var state: UInt = seed.toUInt()

    fun next(): Double {
        state = (state + 0x6d2b79f5u)
        var t = (state xor (state shr 15)) * (1u or state)
        t = (t + (t xor (t shr 7)) * (61u or t)) xor t
        return (t xor (t shr 14)).toDouble() / 4294967296.0
    }
}

/** Deterministic 16th-note musical score shared identically by audio synthesis and chart mapping. */
fun generateSynthScore(preset: SynthPreset, leadInMs: Int = 2000): List<SynthStepEvent> {
    val stepMs = 60000.0 / preset.bpm / 4.0
    val rng = DeterministicRng(preset.melodySeed)
    val events = ArrayList<SynthStepEvent>()

    val motifs = List(4) {
        var cursor = floor(rng.next() * preset.scale.size).toInt().coerceIn(0, preset.scale.lastIndex)
        List(16) { s ->
            val strong = s % 4 == 0
            val eighth = s % 2 == 0
            val prob = when (preset.style) {
                SynthStyle.PIANO, SynthStyle.BOSS -> when {
                    strong -> 0.95
                    eighth -> 0.85
                    else -> 0.62
                }
                SynthStyle.CHILL -> when {
                    strong -> 0.8
                    eighth -> 0.45
                    else -> 0.14
                }
                else -> when {
                    strong -> 0.9
                    eighth -> 0.68
                    else -> 0.34
                }
            }
            if (rng.next() < prob) {
                val delta = floor(rng.next() * 5).toInt() - 2
                cursor = (cursor + delta).coerceIn(0, preset.scale.lastIndex)
                cursor
            } else {
                null
            }
        }
    }

    var step = 0
    var t = leadInMs.toDouble()
    while (t < preset.durationMs - 800) {
        val posInBar = step % 16
        val barIdx = step / 16
        val section = (barIdx / 4) % 4
        val motif = motifs[(barIdx + section) % motifs.size]
        val isKick = if (preset.style == SynthStyle.CHILL) {
            posInBar == 0 || posInBar == 10
        } else {
            posInBar == 0 || posInBar == 8 || (section >= 1 && posInBar == 6 && preset.style == SynthStyle.PHONK)
        }
        val isSnare = posInBar == 4 || posInBar == 12
        val isChordHit = posInBar == 0 || (section >= 2 && posInBar == 8)
        var leadScaleIdx = motif[posInBar]
        if (leadScaleIdx != null && section == 2 && leadScaleIdx + 2 < preset.scale.size) {
            leadScaleIdx += 2
        }
        if (barIdx < 1 && posInBar % 4 != 0) {
            leadScaleIdx = null
        }
        events.add(
            SynthStepEvent(
                stepIndex = step,
                timeMs = t,
                leadScaleIdx = leadScaleIdx,
                isKick = isKick,
                isSnare = isSnare,
                isChordHit = isChordHit,
            ),
        )
        t += stepMs
        step++
    }
    return events
}

private enum class VoiceKind { KICK, SNARE, HAT, BASS, CHORD, LEAD }

private class SynthVoice(
    val kind: VoiceKind,
    val startHz: Double,
    val endHz: Double,
    val durSec: Double,
    val amp: Double,
    val waveType: Int, // 0 sine, 1 tri, 2 saw, 3 square, 4 noise
    val lpAlpha: Double = 1.0,
) {
    var elapsed = 0.0
    var phase = 0.0
    var lpState = 0.0
    var hpPrevX = 0.0
    var hpPrevY = 0.0

    fun renderSample(dt: Double, rng: Random): Double {
        if (elapsed >= durSec) return 0.0
        val u = (elapsed / durSec).coerceIn(0.0, 1.0)
        val env = when (kind) {
            VoiceKind.LEAD -> if (elapsed < 0.008) elapsed / 0.008 else exp(-(elapsed - 0.008) * (4.5 / durSec.coerceAtLeast(0.05)))
            else -> if (elapsed < 0.004) elapsed / 0.004 else exp(-(elapsed - 0.004) * (5.2 / durSec.coerceAtLeast(0.03)))
        }
        val freq = if (startHz == endHz) startHz else startHz * (endHz / startHz).pow(u)
        phase += 2.0 * PI * freq * dt
        val raw = when (waveType) {
            0 -> sin(phase)
            1 -> {
                val p = (phase / (2.0 * PI)) % 1.0
                if (p < 0.5) 4.0 * p - 1.0 else 3.0 - 4.0 * p
            }
            2 -> ((phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0
            3 -> if (sin(phase) >= 0.0) 0.7 else -0.7
            else -> {
                val n = rng.nextDouble() * 2.0 - 1.0
                val a = if (kind == VoiceKind.HAT) 0.78 else 0.90
                hpPrevY = a * (hpPrevY + n - hpPrevX)
                hpPrevX = n
                hpPrevY
            }
        }
        val shaped = if (lpAlpha < 0.999) {
            lpState += lpAlpha * (raw - lpState)
            lpState
        } else {
            raw
        }
        elapsed += dt
        return shaped * env * amp
    }

    val isDone: Boolean get() = elapsed >= durSec
}

/** Real-time AudioTrack PCM engine playing SynthPreset 100% offline. */
class SynthAudioEngine(
    private val preset: SynthPreset,
    private val onEnded: () -> Unit,
) {
    companion object {
        private const val SAMPLE_RATE = 44100
        private const val CHUNK_FRAMES = 1024
    }

    private val score = generateSynthScore(preset)
    private val lock = Any()
    private val activeVoices = ArrayList<SynthVoice>(32)
    private val noiseRng = Random(preset.melodySeed.toInt())

    @Volatile
    private var playing = false
    @Volatile
    private var destroyed = false
    @Volatile
    private var mediaPosMs = 0.0
    @Volatile
    private var clockAnchorMs = 0.0
    @Volatile
    private var clockAnchorNanos = 0L
    @Volatile
    private var rate = 1.0f
    @Volatile
    private var volume = 0.85f
    @Volatile
    private var nextStepPtr = 0
    @Volatile
    private var endedNotified = false

    private var track: AudioTrack? = null
    private var renderThread: Thread? = null

    fun play() {
        synchronized(lock) {
            if (destroyed || playing) return
            if (track == null) {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                val bufBytes = max(minBuf, CHUNK_FRAMES * 4 * 2)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(bufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }
            syncPointerLocked()
            clockAnchorMs = mediaPosMs
            clockAnchorNanos = android.os.SystemClock.elapsedRealtimeNanos()
            track?.play()
            playing = true
            startThreadLocked()
        }
    }

    fun pause() {
        synchronized(lock) {
            if (playing) {
                mediaPosMs = getCurrentTimeMs()
                clockAnchorMs = mediaPosMs
                clockAnchorNanos = android.os.SystemClock.elapsedRealtimeNanos()
            }
            playing = false
            try {
                track?.pause()
            } catch (_: Throwable) {
            }
        }
    }

    fun seek(sec: Double) {
        synchronized(lock) {
            mediaPosMs = (sec * 1000.0).coerceIn(0.0, preset.durationMs.toDouble())
            clockAnchorMs = mediaPosMs
            clockAnchorNanos = android.os.SystemClock.elapsedRealtimeNanos()
            endedNotified = false
            activeVoices.clear()
            syncPointerLocked()
            try {
                track?.flush()
            } catch (_: Throwable) {
            }
        }
    }

    fun setPlaybackRate(newRate: Float) {
        synchronized(lock) {
            if (playing) {
                val now = getCurrentTimeMs()
                mediaPosMs = now
                clockAnchorMs = now
                clockAnchorNanos = android.os.SystemClock.elapsedRealtimeNanos()
            }
            rate = newRate.coerceIn(0.5f, 2.0f)
        }
    }

    fun setVolume(vol01: Float) {
        volume = vol01.coerceIn(0f, 1f)
    }

    fun getCurrentTimeMs(): Double {
        if (!playing || clockAnchorNanos == 0L) return mediaPosMs
        val dtMs = (android.os.SystemClock.elapsedRealtimeNanos() - clockAnchorNanos) / 1_000_000.0
        val interpolated = clockAnchorMs + dtMs * rate.toDouble()
        // Clamp within +-35ms of written buffer progress to stay rock-solid at 60/120fps without drifting
        return interpolated.coerceIn(
            (mediaPosMs - 45.0).coerceAtLeast(0.0),
            (mediaPosMs + 28.0).coerceAtMost(preset.durationMs.toDouble()),
        )
    }

    fun getDurationMs(): Double = preset.durationMs.toDouble()

    fun isEnded(): Boolean = mediaPosMs >= preset.durationMs.toDouble()

    fun destroy() {
        synchronized(lock) {
            destroyed = true
            playing = false
            activeVoices.clear()
        }
        try {
            renderThread?.join(250)
        } catch (_: Throwable) {
        }
        renderThread = null
        try {
            track?.pause()
            track?.flush()
            track?.release()
        } catch (_: Throwable) {
        }
        track = null
    }

    private fun syncPointerLocked() {
        val ms = mediaPosMs
        var idx = 0
        while (idx < score.size && score[idx].timeMs < ms - 10.0) idx++
        nextStepPtr = idx
    }

    private fun startThreadLocked() {
        if (renderThread?.isAlive == true) return
        renderThread = Thread({
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
            val pcm = ShortArray(CHUNK_FRAMES)
            val dt = 1.0 / SAMPLE_RATE
            val chunkWallMs = CHUNK_FRAMES * 1000.0 / SAMPLE_RATE

            while (!destroyed) {
                if (!playing) {
                    try {
                        Thread.sleep(15)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }

                val currentRate = rate.toDouble()
                val masterVol = volume.toDouble() * 0.65
                val sampleMediaStepMs = (1000.0 / SAMPLE_RATE) * currentRate

                val writtenPosMs: Double
                synchronized(lock) {
                    var pos = mediaPosMs
                    for (i in 0 until CHUNK_FRAMES) {
                        while (nextStepPtr < score.size && score[nextStepPtr].timeMs <= pos) {
                            spawnVoicesForEvent(score[nextStepPtr], currentRate)
                            nextStepPtr++
                        }
                        var mix = 0.0
                        var idx = activeVoices.size - 1
                        while (idx >= 0) {
                            val v = activeVoices[idx]
                            mix += v.renderSample(dt, noiseRng)
                            if (v.isDone) {
                                activeVoices.removeAt(idx)
                            }
                            idx--
                        }
                        val outSample = (tanh(mix * 1.15) * masterVol * Short.MAX_VALUE)
                            .roundToInt()
                            .coerceIn(-32767, 32767)
                            .toShort()
                        pcm[i] = outSample
                        pos += sampleMediaStepMs
                    }
                    writtenPosMs = min(preset.durationMs.toDouble(), pos)
                    mediaPosMs = writtenPosMs
                }

                val t = track ?: break
                if (playing && !destroyed) {
                    t.write(pcm, 0, CHUNK_FRAMES, AudioTrack.WRITE_BLOCKING)
                    synchronized(lock) {
                        if (playing && !destroyed) {
                            clockAnchorMs = writtenPosMs
                            clockAnchorNanos = android.os.SystemClock.elapsedRealtimeNanos()
                        }
                    }
                }

                if (mediaPosMs >= preset.durationMs && !endedNotified) {
                    endedNotified = true
                    playing = false
                    onEnded()
                }
                if (chunkWallMs < 1.0) break
            }
        }, "GanaSynthAudio").apply {
            isDaemon = true
            start()
        }
    }

    private fun spawnVoicesForEvent(ev: SynthStepEvent, currentRate: Double) {
        val barIdx = ev.stepIndex / 16
        val chord = preset.progression[barIdx % preset.progression.size]
        val stepDurSec = 60.0 / preset.bpm / 4.0 / currentRate

        if (ev.isKick && preset.style != SynthStyle.PIANO) {
            activeVoices.add(SynthVoice(VoiceKind.KICK, 145.0, 42.0, 0.16, 0.45, waveType = 0))
        }
        if (ev.isSnare && preset.style != SynthStyle.PIANO) {
            val amp = if (preset.style == SynthStyle.CHILL) 0.14 else 0.24
            activeVoices.add(SynthVoice(VoiceKind.SNARE, 0.0, 0.0, 0.11, amp, waveType = 4))
        }
        if (ev.stepIndex % 2 == 1 && preset.style != SynthStyle.PIANO) {
            activeVoices.add(SynthVoice(VoiceKind.HAT, 0.0, 0.0, 0.04, 0.08, waveType = 4))
        }
        if (ev.stepIndex % 2 == 0) {
            val rootOffset = preset.scale[chord[0] % preset.scale.size]
            val bassMidi = preset.rootMidi - 12 + rootOffset
            val wave = when (preset.style) {
                SynthStyle.PIANO -> 1
                SynthStyle.CHILL -> 0
                else -> 2
            }
            val cutoffHz = if (preset.style == SynthStyle.PIANO) 1400.0 else 520.0
            val lp = (1.0 - exp(-2.0 * PI * cutoffHz / SAMPLE_RATE)).coerceIn(0.02, 0.99)
            activeVoices.add(
                SynthVoice(VoiceKind.BASS, midiToHz(bassMidi), midiToHz(bassMidi), stepDurSec * 1.9, 0.2, wave, lp),
            )
        }
        if (ev.isChordHit) {
            for (deg in chord) {
                val semi = preset.scale[deg % preset.scale.size]
                val hz = midiToHz(preset.rootMidi + semi)
                activeVoices.add(SynthVoice(VoiceKind.CHORD, hz, hz, stepDurSec * 6.5, 0.065, waveType = 1))
            }
        }
        if (ev.leadScaleIdx != null) {
            val semi = preset.scale[ev.leadScaleIdx % preset.scale.size]
            val midi = preset.rootMidi + 12 + semi
            val wave = when (preset.style) {
                SynthStyle.PHONK -> 3
                SynthStyle.PIANO, SynthStyle.SAKURA -> 1
                SynthStyle.CHILL -> 0
                else -> 2
            }
            val cutoffHz = if (preset.style == SynthStyle.PHONK) 1900.0 else 2800.0
            val lp = (1.0 - exp(-2.0 * PI * cutoffHz / SAMPLE_RATE)).coerceIn(0.05, 0.99)
            val hz = midiToHz(midi)
            activeVoices.add(SynthVoice(VoiceKind.LEAD, hz, hz, stepDurSec * 2.4, 0.22, wave, lp))
        }

        if (activeVoices.size > 48) {
            activeVoices.subList(0, activeVoices.size - 48).clear()
        }
    }
}
