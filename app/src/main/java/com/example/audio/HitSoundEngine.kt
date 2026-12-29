package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.model.HitSoundPack
import com.example.model.Judge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class HitSoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(16)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    @Volatile
    private var ready = false
    private val ids = HashMap<String, Int>()

    @Volatile
    var pack: HitSoundPack = HitSoundPack.CRYSTAL
    @Volatile
    var volume01: Float = 0.65f
    @Volatile
    var muted: Boolean = false

    init {
        CoroutineScope(Dispatchers.IO).launch {
            generateAndLoad()
        }
    }

    fun configure(pack: HitSoundPack, volume0to100: Int, muted: Boolean) {
        this.pack = pack
        this.volume01 = (volume0to100 / 100f).coerceIn(0f, 1f)
        this.muted = muted || pack == HitSoundPack.MUTE
    }

    fun playHit(judge: Judge, lane: Int = 0) {
        if (!ready || muted || pack == HitSoundPack.MUTE || judge == Judge.MISS) return
        val vol = volume01.coerceIn(0f, 1f)
        if (vol <= 0.005f) return

        val key = when (pack) {
            HitSoundPack.CRYSTAL -> when (judge) {
                Judge.MARVELOUS -> "crystal_0"
                Judge.PERFECT -> "crystal_1"
                Judge.GREAT -> "crystal_2"
                Judge.GOOD -> "crystal_3"
                Judge.BAD -> "crystal_4"
                Judge.MISS -> return
            }
            HitSoundPack.PIANO -> "piano_${lane.mod(8)}"
            HitSoundPack.MECH -> "mech_${lane.mod(4)}"
            HitSoundPack.TAIKO -> if (lane == 0 || lane >= 3) "taiko_outer" else "taiko_inner"
            HitSoundPack.SOFT -> "soft"
            HitSoundPack.MUTE -> return
        }
        val gainScale = if (judge == Judge.BAD) 0.5f else 1f
        ids[key]?.let { soundPool.play(it, vol * gainScale, vol * gainScale, 1, 0, 1f) }
    }

    fun playMiss() {
        if (!ready || muted || pack == HitSoundPack.MUTE) return
        val vol = (volume01 * 0.65f).coerceIn(0f, 1f)
        if (vol <= 0.005f) return
        ids["miss"]?.let { soundPool.play(it, vol, vol, 1, 0, 1f) }
    }

    fun playStart() {
        if (!ready || muted || pack == HitSoundPack.MUTE) return
        val vol = (volume01 * 0.8f).coerceIn(0f, 1f)
        if (vol <= 0.005f) return
        ids["start"]?.let { soundPool.play(it, vol, vol, 1, 0, 1f) }
    }

    fun playCalibrationPulse(accent: Boolean) {
        if (!ready) return
        val key = if (accent) "cal_accent" else "cal_normal"
        ids[key]?.let { soundPool.play(it, 0.85f, 0.85f, 2, 0, 1f) }
    }

    fun release() {
        soundPool.release()
    }

    private fun generateAndLoad() {
        val dir = File(appContext.cacheDir, "sfx_v1").apply { mkdirs() }
        val sr = 44100

        fun load(name: String, samples: ShortArray) {
            val f = File(dir, "$name.wav")
            if (!f.exists() || f.length() < 44L) {
                writeWav(f, samples, sr)
            }
            ids[name] = soundPool.load(f.absolutePath, 1)
        }

        // Crystal tiers
        val crystalFreqs = listOf(1760.0, 1560.0, 1320.0, 990.0, 720.0)
        crystalFreqs.forEachIndexed { idx, baseHz ->
            load("crystal_$idx", synthCrystal(sr, baseHz, isBad = idx == 4))
        }

        // Pentatonic 8-key piano
        val pianoHz = listOf(261.63, 293.66, 329.63, 392.0, 440.0, 523.25, 587.33, 659.25)
        pianoHz.forEachIndexed { lane, hz ->
            load("piano_$lane", synthPiano(sr, hz))
        }

        // Mechanical switch 4 pitch variations
        for (l in 0..3) {
            load("mech_$l", synthMech(sr, 3200.0 + l * 180.0))
        }

        // Taiko outer / inner
        load("taiko_outer", synthTaiko(sr, 420.0, 170.0, triangle = true))
        load("taiko_inner", synthTaiko(sr, 185.0, 68.0, triangle = false))

        // Soft perc
        load("soft", synthSoft(sr))

        // Miss & Start & Calibration
        load("miss", synthMiss(sr))
        load("start", synthStart(sr))
        load("cal_accent", synthCalibration(sr, accent = true))
        load("cal_normal", synthCalibration(sr, accent = false))

        ready = true
    }

    private fun synthCrystal(sr: Int, baseHz: Double, isBad: Boolean): ShortArray {
        val len = (sr * 0.11).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val freq = baseHz * 0.74.pow((t / 0.065).coerceAtMost(1.4))
            phase += 2 * PI * freq / sr
            val env = if (t < 0.005) t / 0.005 else exp(-(t - 0.005) * 48.0)
            val raw = if (isBad) {
                if (sin(phase) >= 0) 0.5 else -0.5
            } else {
                triangle(phase)
            }
            val amp = if (isBad) 0.25 else 0.52
            out[i] = (raw * env * amp * Short.MAX_VALUE).roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthPiano(sr: Int, hz: Double): ShortArray {
        val len = (sr * 0.25).toInt()
        val out = ShortArray(len)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            p1 += 2 * PI * hz / sr
            p2 += 2 * PI * (hz * 2.0) / sr
            val env = if (t < 0.005) t / 0.005 else exp(-(t - 0.005) * 18.0)
            val s = (triangle(p1) * 0.7 + sin(p2) * 0.35) * env * 0.55
            out[i] = (s * Short.MAX_VALUE).roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthMech(sr: Int, clickHz: Double): ShortArray {
        val len = (sr * 0.06).toInt()
        val out = ShortArray(len)
        val rng = Random(clickHz.toInt())
        var clickPhase = 0.0
        var thockPhase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            clickPhase += 2 * PI * clickHz / sr
            val thockHz = 240.0 * (85.0 / 240.0).pow((t / 0.045).coerceAtMost(1.2))
            thockPhase += 2 * PI * thockHz / sr
            val clickEnv = exp(-t * 190.0)
            val thockEnv = exp(-t * 95.0)
            val click = (sin(clickPhase) * 0.5 + (rng.nextDouble() * 2 - 1) * 0.5) * clickEnv * 0.45
            val thock = sin(thockPhase) * thockEnv * 0.55
            out[i] = ((click + thock) * Short.MAX_VALUE).roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthTaiko(sr: Int, fStart: Double, fEnd: Double, triangle: Boolean): ShortArray {
        val len = (sr * 0.12).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val freq = fStart * (fEnd / fStart).pow((t / 0.09).coerceAtMost(1.1))
            phase += 2 * PI * freq / sr
            val env = if (t < 0.003) t / 0.003 else exp(-(t - 0.003) * 44.0)
            val wave = if (triangle) triangle(phase) else sin(phase)
            out[i] = (wave * env * 0.65 * Short.MAX_VALUE).roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthSoft(sr: Int): ShortArray {
        val len = (sr * 0.07).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val freq = 680.0 * (310.0 / 680.0).pow((t / 0.055).coerceAtMost(1.1))
            phase += 2 * PI * freq / sr
            val env = exp(-t * 72.0)
            out[i] = (sin(phase) * env * 0.45 * Short.MAX_VALUE).roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthMiss(sr: Int): ShortArray {
        val len = (sr * 0.17).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val freq = 185.0 * (68.0 / 185.0).pow((t / 0.14).coerceAtMost(1.1))
            phase += 2 * PI * freq / sr
            val env = if (t < 0.01) t / 0.01 else exp(-(t - 0.01) * 28.0)
            val saw = ((phase / (2 * PI)) % 1.0) * 2.0 - 1.0
            out[i] = (saw * env * 0.25 * Short.MAX_VALUE).roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthStart(sr: Int): ShortArray {
        val len = (sr * 0.22).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val freq = 523.25 * 2.0.pow((t / 0.13).coerceAtMost(1.0))
            phase += 2 * PI * freq / sr
            val env = if (t < 0.02) t / 0.02 else exp(-(t - 0.02) * 20.0)
            out[i] = (sin(phase) * env * 0.4 * Short.MAX_VALUE).roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthCalibration(sr: Int, accent: Boolean): ShortArray {
        val len = (sr * 0.08).toInt()
        val out = ShortArray(len)
        val f0 = if (accent) 1200.0 else 860.0
        val f1 = if (accent) 600.0 else 430.0
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val freq = f0 * (f1 / f0).pow((t / 0.05).coerceAtMost(1.1))
            phase += 2 * PI * freq / sr
            val env = if (t < 0.003) t / 0.003 else exp(-(t - 0.003) * 65.0)
            out[i] = (triangle(phase) * env * (if (accent) 0.6 else 0.4) * Short.MAX_VALUE)
                .roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun triangle(phase: Double): Double {
        val t = (phase / (2 * PI)) % 1.0
        return if (t < 0.5) 4.0 * t - 1.0 else 3.0 - 4.0 * t
    }

    private fun writeWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val byteDataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + byteDataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(byteDataSize)
        }.array()
        FileOutputStream(file).use { fos ->
            fos.write(header)
            val dataBuf = ByteBuffer.allocate(byteDataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (s in pcm) dataBuf.putShort(s)
            fos.write(dataBuf.array())
        }
    }
}
