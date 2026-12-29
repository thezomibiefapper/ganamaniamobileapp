package com.example.game

import com.example.audio.DecodedEnvelopes
import com.example.audio.generateSynthScore
import com.example.data.findSynthPreset
import com.example.data.hashString
import com.example.model.ChartStyle
import com.example.model.Difficulty
import com.example.model.GameplayMods
import com.example.model.PlaybackKind
import com.example.model.Track
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt

const val LEAD_IN_MS = 2000

data class ChartNote(
    val lane: Int,
    val time: Double,
    val end: Double?,
)

data class ChartMetrics(
    val starRating: Double,
    val peakNps: Double,
    val avgNps: Double,
    val tapCount: Int,
    val holdCount: Int,
    val chordCount: Int,
    val densityBuckets: List<Float>,
)

data class Chart(
    val notes: List<ChartNote>,
    val bpm: Int,
    val durationMs: Double,
    val keyCount: Int,
    val source: String, // "groove" | "audio" | "synth"
    val metrics: ChartMetrics,
)

data class ChartOptions(
    val keyCount: Int,
    val difficulty: Difficulty,
    val chartStyle: ChartStyle,
    val mirror: Boolean = false,
    val random: Boolean = false,
    val randomSeed: Long = System.currentTimeMillis(),
)

data class JudgeWindows(
    val marvelous: Int,
    val perfect: Int,
    val great: Int,
    val good: Int,
    val bad: Int,
    val miss: Int,
)

val BASE_JUDGE_WINDOW = JudgeWindows(
    marvelous = 18,
    perfect = 38,
    great = 70,
    good = 104,
    bad = 138,
    miss = 168,
)

fun getJudgeWindows(mods: GameplayMods?): JudgeWindows {
    val scale = when {
        mods?.easyWindows == true -> 1.28
        mods?.hardRock == true -> 0.76
        else -> 1.0
    }
    return JudgeWindows(
        marvelous = (BASE_JUDGE_WINDOW.marvelous * scale).roundToInt(),
        perfect = (BASE_JUDGE_WINDOW.perfect * scale).roundToInt(),
        great = (BASE_JUDGE_WINDOW.great * scale).roundToInt(),
        good = (BASE_JUDGE_WINDOW.good * scale).roundToInt(),
        bad = (BASE_JUDGE_WINDOW.bad * scale).roundToInt(),
        miss = (BASE_JUDGE_WINDOW.miss * scale).roundToInt(),
    )
}

data class DiffConfig(
    var sub: Int,
    var density: Double,
    var chord: Double,
    var maxSimultaneous: Int,
    var hold: Double,
    var burst: Double,
    var minGapMs: Double,
    var maxHoldMs: Double,
    var holdBeats: List<Double>,
    var defaultApproachMs: Int,
)

fun baseDiffConfig(difficulty: Difficulty): DiffConfig = when (difficulty) {
    Difficulty.BEGINNER -> DiffConfig(1, 0.62, 0.0, 1, 0.18, 0.0, 360.0, 1000.0, listOf(1.0, 2.0), 1380)
    Difficulty.EASY -> DiffConfig(2, 0.48, 0.02, 2, 0.22, 0.04, 255.0, 1150.0, listOf(1.0, 2.0), 1160)
    Difficulty.NORMAL -> DiffConfig(2, 0.74, 0.09, 2, 0.18, 0.18, 155.0, 1350.0, listOf(1.0, 1.5, 2.0, 3.0), 940)
    Difficulty.HARD -> DiffConfig(4, 0.56, 0.15, 3, 0.14, 0.38, 94.0, 1550.0, listOf(1.0, 1.5, 2.0, 3.0, 4.0), 760)
    Difficulty.INSANE -> DiffConfig(4, 0.78, 0.24, 4, 0.16, 0.56, 68.0, 1750.0, listOf(0.5, 1.0, 1.5, 2.0, 3.0), 630)
}

class Mulberry32(seed: Long) {
    private var a: UInt = seed.toUInt()

    fun next(): Double {
        a += 0x6d2b79f5u
        var t = (a xor (a shr 15)) * (1u or a)
        t = (t + (t xor (t shr 7)) * (61u or t)) xor t
        return (t xor (t shr 14)).toDouble() / 4294967296.0
    }
}

private fun <T> pickFrom(arr: List<T>, roll: Double): T =
    arr[min(arr.lastIndex, max(0, floor(roll * arr.size).toInt()))]

private fun styleAdjustedConfig(base: DiffConfig, style: ChartStyle, keyCount: Int): DiffConfig {
    val cfg = base.copy()
    val keyExtra = if (keyCount >= 7) 1 else 0
    cfg.maxSimultaneous = min(keyCount - 1, cfg.maxSimultaneous + keyExtra).coerceAtLeast(1)

    when (style) {
        ChartStyle.STREAM -> {
            cfg.chord *= 0.2
            cfg.hold *= 0.45
            cfg.burst = min(0.85, cfg.burst + 0.24)
            cfg.density = min(0.92, cfg.density * 1.12)
        }
        ChartStyle.CHORDJACK -> {
            cfg.chord = min(0.58, cfg.chord * 2.4 + 0.12)
            cfg.hold *= 0.5
            cfg.maxSimultaneous = min(keyCount, max(2, cfg.maxSimultaneous + 1))
        }
        ChartStyle.LN -> {
            cfg.hold = min(0.62, cfg.hold * 2.5 + 0.16)
            cfg.maxHoldMs = round(cfg.maxHoldMs * 1.35)
        }
        ChartStyle.CHAOS -> {
            cfg.burst = min(0.8, cfg.burst + 0.2)
            cfg.chord = min(0.42, cfg.chord * 1.35 + 0.04)
        }
        ChartStyle.BALANCED -> Unit
    }
    return cfg
}

fun computeChartMetrics(notes: List<ChartNote>, durationMs: Double, playbackRate: Double = 1.0): ChartMetrics {
    val bucketCount = 32
    val buckets = IntArray(bucketCount)
    if (notes.isEmpty()) {
        return ChartMetrics(
            starRating = 1.0,
            peakNps = 0.0,
            avgNps = 0.0,
            tapCount = 0,
            holdCount = 0,
            chordCount = 0,
            densityBuckets = List(bucketCount) { 0f },
        )
    }

    var holdCount = 0
    var tapCount = 0
    var chordCount = 0
    var lastTime = -1.0

    for (n in notes) {
        if (n.end != null) holdCount++ else tapCount++
        if (abs(n.time - lastTime) < 6.0) chordCount++
        lastTime = n.time

        val bIdx = floor((n.time / max(1.0, durationMs)) * bucketCount).toInt().coerceIn(0, bucketCount - 1)
        buckets[bIdx]++
    }

    val maxBucket = max(1, buckets.maxOrNull() ?: 1)
    val densityBuckets = buckets.map { (it.toFloat() / maxBucket).coerceIn(0f, 1f) }

    var peakInWindow = 0
    var left = 0
    for (right in notes.indices) {
        while (notes[right].time - notes[left].time > 1000.0) left++
        peakInWindow = max(peakInWindow, right - left + 1)
    }

    val spanSec = max(4.0, (notes.last().time - notes.first().time) / 1000.0)
    val avgNps = round(((notes.size / spanSec) * playbackRate) * 10.0) / 10.0
    val peakNps = round(peakInWindow * playbackRate * 10.0) / 10.0

    val holdBonus = (holdCount.toDouble() / max(1, notes.size)) * 0.85
    val chordBonus = (chordCount.toDouble() / max(1, notes.size)) * 1.15
    val rawStars = 0.75 + avgNps * 0.56 + peakNps * 0.24 + holdBonus + chordBonus
    val starRating = round(rawStars.coerceIn(0.8, 9.99) * 100.0) / 100.0

    return ChartMetrics(
        starRating = starRating,
        peakNps = peakNps,
        avgNps = avgNps,
        tapCount = tapCount,
        holdCount = holdCount,
        chordCount = chordCount,
        densityBuckets = densityBuckets,
    )
}

private fun applyLaneTransform(notes: List<ChartNote>, opts: ChartOptions): List<ChartNote> {
    val k = opts.keyCount
    val perm = IntArray(k) { it }
    if (opts.mirror) {
        for (i in 0 until k) perm[i] = k - 1 - perm[i]
    }
    if (opts.random) {
        val rng = Mulberry32(opts.randomSeed)
        for (i in k - 1 downTo 1) {
            val j = floor(rng.next() * (i + 1)).toInt()
            val tmp = perm[i]
            perm[i] = perm[j]
            perm[j] = tmp
        }
    }
    if (!opts.mirror && !opts.random) return notes
    return notes
        .map { it.copy(lane = perm[it.lane.mod(k)]) }
        .sortedWith(compareBy<ChartNote> { it.time }.thenBy { it.lane })
}

private fun finalizeChart(
    input: List<ChartNote>,
    bpm: Int,
    durationMs: Double,
    source: String,
    cfg: DiffConfig,
    opts: ChartOptions,
): Chart {
    val maxEnd = durationMs - 250.0
    val cleaned = input
        .map { n ->
            val lane = n.lane.mod(opts.keyCount)
            if (n.end == null) {
                ChartNote(lane, round(n.time), null)
            } else {
                val end = minOf(n.end, maxEnd, n.time + cfg.maxHoldMs)
                ChartNote(
                    lane = lane,
                    time = round(n.time),
                    end = if (end - n.time >= 210.0) round(end) else null,
                )
            }
        }
        .filter { it.time >= LEAD_IN_MS - 50 && it.time < durationMs - 280.0 }
        .sortedWith(compareBy<ChartNote> { it.time }.thenBy { it.lane })

    val deduped = ArrayList<ChartNote>(cleaned.size)
    val laneOccupiedUntil = DoubleArray(opts.keyCount) { -1e9 }
    for (n in cleaned) {
        if (n.time < laneOccupiedUntil[n.lane]) continue
        deduped.add(n)
        laneOccupiedUntil[n.lane] = if (n.end != null) n.end + 55.0 else n.time + 38.0
    }

    val transformed = applyLaneTransform(deduped, opts)
    val metrics = computeChartMetrics(transformed, durationMs, 1.0)
    return Chart(
        notes = transformed,
        bpm = bpm,
        durationMs = durationMs,
        keyCount = opts.keyCount,
        source = source,
        metrics = metrics,
    )
}

fun grooveFromSeed(seed: Long, opts: ChartOptions, rawDurationMs: Double, explicitBpm: Int? = null): Chart {
    val cfg = styleAdjustedConfig(baseDiffConfig(opts.difficulty), opts.chartStyle, opts.keyCount)
    val rng = Mulberry32(seed)
    val k = opts.keyCount
    val durationMs = max(12000.0, rawDurationMs)
    val bpm = if (explicitBpm != null && explicitBpm >= 70) explicitBpm else 118 + floor(rng.next() * 52).toInt()
    val beat = 60000.0 / bpm
    val step = beat / cfg.sub
    val lastTime = max(LEAD_IN_MS + 7000.0, durationMs - 650.0)
    val laneBusy = DoubleArray(k)
    val notes = ArrayList<ChartNote>()

    var prevLane = floor(rng.next() * k).toInt()
    var stairDir = if (rng.next() < 0.5) 1 else -1
    var run = 0
    var lastPlaced = -1e9
    var forceBurst = 0
    var idx = 0
    var t = LEAD_IN_MS.toDouble()

    while (t < lastTime && notes.size < 3600) {
        val barIdx = idx / (cfg.sub * 4)
        val phraseBoost = if (barIdx % 8 >= 4) 1.14 else 0.94
        val onBeat = idx % cfg.sub == 0
        val gapOk = t - lastPlaced >= cfg.minGapMs

        val place = if (forceBurst > 0) {
            if (gapOk) {
                forceBurst--
                true
            } else false
        } else {
            val baseChance = cfg.density * phraseBoost * when {
                onBeat -> 1.22
                opts.chartStyle == ChartStyle.CHAOS -> 1.05
                else -> 0.76
            }
            gapOk && rng.next() < baseChance
        }

        if (place) {
            val free = (0 until k).filter { laneBusy[it] <= t + 14.0 }
            if (free.isNotEmpty()) {
                val lane = if (opts.chartStyle == ChartStyle.STREAM && rng.next() < 0.72) {
                    var target = prevLane + stairDir
                    if (target >= k || target < 0) {
                        stairDir = -stairDir
                        target = (prevLane + stairDir).coerceIn(0, k - 1)
                    }
                    if (free.contains(target)) target else pickFrom(free, rng.next())
                } else {
                    val fresh = free.filter { !(it == prevLane && (run >= 2 || rng.next() < 0.68)) }
                    val usable = fresh.ifEmpty { free }
                    var total = 0.0
                    val weights = DoubleArray(usable.size) { m ->
                        val dist = abs(usable[m] - prevLane)
                        val w = when (dist) {
                            0 -> 0.1
                            1 -> 1.35
                            2 -> 1.15
                            else -> 0.9
                        }
                        total += w
                        w
                    }
                    var roll = rng.next() * total
                    var chosen = usable.last()
                    for (m in usable.indices) {
                        roll -= weights[m]
                        if (roll <= 0.0) {
                            chosen = usable[m]
                            break
                        }
                    }
                    if (rng.next() < 0.18) stairDir = -stairDir
                    chosen
                }

                val chordRoll = rng.next()
                val holdRoll = rng.next()
                val extraPool = free.filter { it != lane }
                val wantChord = cfg.maxSimultaneous >= 2 &&
                    extraPool.isNotEmpty() &&
                    chordRoll < cfg.chord * (if (onBeat) 1.9 else 0.85)

                var end: Double? = null
                if ((!wantChord || opts.chartStyle == ChartStyle.LN) && holdRoll < cfg.hold) {
                    val beats = pickFrom(cfg.holdBeats, rng.next())
                    val maxEnd = min(lastTime + 450.0, durationMs - 280.0)
                    val candidate = minOf(t + beats * beat, t + cfg.maxHoldMs, maxEnd)
                    if (candidate - t >= 230.0) end = candidate
                }

                notes.add(ChartNote(lane, t, end))
                laneBusy[lane] = if (end != null) end + 75.0 else t + 45.0
                lastPlaced = t
                run = if (lane == prevLane) run + 1 else 1
                prevLane = lane

                if (wantChord) {
                    val maxAdd = min(extraPool.size, cfg.maxSimultaneous - 1)
                    val addCount = if (maxAdd >= 2 && rng.next() < 0.28) 2 else 1
                    val poolCopy = extraPool.toMutableList()
                    var c = 0
                    while (c < addCount && poolCopy.isNotEmpty()) {
                        val pickIdx = floor(rng.next() * poolCopy.size).toInt()
                        val partner = poolCopy.removeAt(pickIdx)
                        val partnerEnd = if (opts.chartStyle == ChartStyle.LN && rng.next() < 0.35 && end != null) end else null
                        notes.add(ChartNote(partner, t, partnerEnd))
                        laneBusy[partner] = if (partnerEnd != null) partnerEnd + 75.0 else t + 45.0
                        c++
                    }
                }

                if (!wantChord && rng.next() < cfg.burst) {
                    forceBurst = if (opts.difficulty == Difficulty.INSANE) 2 else 1
                }
            }
        }

        t += step
        idx++
    }

    return finalizeChart(notes, bpm, durationMs, "groove", cfg, opts)
}

fun buildSynthChart(presetId: String, opts: ChartOptions): Chart {
    val preset = findSynthPreset(presetId)
    val cfg = styleAdjustedConfig(baseDiffConfig(opts.difficulty), opts.chartStyle, opts.keyCount)
    val k = opts.keyCount
    val rng = Mulberry32(hashString("${preset.id}|$k|${opts.difficulty.id}|${opts.chartStyle.id}").toLong())
    val score = generateSynthScore(preset, LEAD_IN_MS)
    val laneBusy = DoubleArray(k)
    val notes = ArrayList<ChartNote>()
    val stepMs = 60000.0 / preset.bpm / 4.0
    var lastPlaced = -1e9
    var prevLane = 0

    for (i in score.indices) {
        val ev = score[i]
        val t = ev.timeMs
        if (t - lastPlaced < cfg.minGapMs) continue

        val isStrong = ev.stepIndex % 4 == 0
        val isEighth = ev.stepIndex % 2 == 0
        val shouldPlace = when (opts.difficulty) {
            Difficulty.BEGINNER -> isStrong && (ev.isKick || ev.isSnare || ev.leadScaleIdx != null)
            Difficulty.EASY -> isStrong || (isEighth && ev.leadScaleIdx != null && rng.next() < 0.55)
            Difficulty.NORMAL -> ev.isKick || ev.isSnare || (isEighth && ev.leadScaleIdx != null)
            Difficulty.HARD -> ev.leadScaleIdx != null || ev.isKick || ev.isSnare
            Difficulty.INSANE -> ev.leadScaleIdx != null || ev.isKick || ev.isSnare || (opts.chartStyle == ChartStyle.STREAM && rng.next() < 0.5)
        }
        if (!shouldPlace) continue

        val free = (0 until k).filter { laneBusy[it] <= t + 14.0 }
        if (free.isEmpty()) continue

        var targetLane = when {
            ev.leadScaleIdx != null -> round((ev.leadScaleIdx.toDouble() / max(1, preset.scale.size - 1)) * (k - 1)).toInt()
            ev.isKick -> 0
            else -> k / 2
        }.coerceIn(0, k - 1)

        if (targetLane == prevLane && free.size > 1 && rng.next() < 0.65) {
            targetLane = (targetLane + 1) % k
        }
        val lane = if (free.contains(targetLane)) targetLane else pickFrom(free, rng.next())

        var end: Double? = null
        val nextLeadEmpty = i + 1 < score.size && score[i + 1].leadScaleIdx == null
        if ((nextLeadEmpty || opts.chartStyle == ChartStyle.LN) && rng.next() < cfg.hold) {
            val holdLen = stepMs * (if (opts.chartStyle == ChartStyle.LN) 6 else 4)
            val cand = min(t + holdLen, preset.durationMs - 300.0)
            if (cand - t >= 220.0) end = cand
        }

        notes.add(ChartNote(lane, t, end))
        laneBusy[lane] = if (end != null) end + 60.0 else t + 40.0
        lastPlaced = t
        prevLane = lane

        val extra = free.filter { it != lane }
        if (extra.isNotEmpty() && cfg.maxSimultaneous >= 2 && (ev.isChordHit || opts.chartStyle == ChartStyle.CHORDJACK) && rng.next() < cfg.chord * 2.1) {
            val partner = if (ev.isKick && extra.contains(0)) 0 else pickFrom(extra, rng.next())
            notes.add(ChartNote(partner, t, null))
            laneBusy[partner] = t + 40.0
        }
    }

    return finalizeChart(notes, preset.bpm, preset.durationMs.toDouble(), "synth", cfg, opts)
}

fun buildTutorialChart(opts: ChartOptions): Chart {
    val k = opts.keyCount
    fun lane(idx: Int): Int = idx.coerceIn(0, k - 1)
    val last = k - 1
    val midL = min(last, 1)
    val midR = min(last, max(1, k - 2))

    val notes = listOf(
        ChartNote(lane(0), 2300.0, null),
        ChartNote(midL, 3300.0, null),
        ChartNote(midR, 4100.0, null),
        ChartNote(last, 4900.0, null),
        ChartNote(lane(0), 5700.0, null),
        ChartNote(midL, 7400.0, 8800.0),
        ChartNote(lane(0), 10300.0, null),
        ChartNote(last, 10300.0, null),
        ChartNote(midL, 11400.0, null),
        ChartNote(midR, 12100.0, null),
        ChartNote(last, 12800.0, 13800.0),
        ChartNote(lane(0), 14600.0, null),
        ChartNote(midR, 15300.0, null),
        ChartNote(midL, 16200.0, null),
        ChartNote(midR, 16200.0, null),
        ChartNote(lane(0), 17300.0, null),
        ChartNote(last, 18100.0, null),
        ChartNote(lane(0), 19000.0, 20100.0),
        ChartNote(last, 19000.0, 20100.0),
    )

    val durationMs = 22000.0
    return Chart(
        notes = notes,
        bpm = 120,
        durationMs = durationMs,
        keyCount = k,
        source = "synth",
        metrics = computeChartMetrics(notes, durationMs, 1.0),
    )
}

fun buildTrackChart(track: Track, opts: ChartOptions, durationMs: Double): Chart {
    if (track.id == "ganamania-tutorial") return buildTutorialChart(opts)
    if (track.playbackKind == PlaybackKind.SYNTH && !track.synthPresetId.isNullOrBlank()) {
        return buildSynthChart(track.synthPresetId, opts)
    }
    val seed = hashString("${track.id}|${opts.keyCount}|${opts.difficulty.id}|${opts.chartStyle.id}").toLong()
    return grooveFromSeed(seed, opts, durationMs, track.bpmHint)
}

private data class OnsetCandidate(val t: Double, val s: Double, val tilt: Double)

fun buildAudioChart(envelopes: DecodedEnvelopes, opts: ChartOptions, seed: Long): Chart {
    val cfg = styleAdjustedConfig(baseDiffConfig(opts.difficulty), opts.chartStyle, opts.keyCount)
    val k = opts.keyCount
    val rng = Mulberry32(seed xor 0x9e3779b9L)
    val durationMs = max(12000.0, envelopes.durationMs)
    val frames = minOf(envelopes.lowEnv.size, envelopes.midEnv.size, envelopes.highEnv.size)
    if (frames < 100) return grooveFromSeed(seed, opts, durationMs)

    fun meanOf(arr: FloatArray): Double {
        var s = 0.0
        for (i in 0 until frames) s += arr[i]
        return s / max(1, frames) + 1e-6
    }

    val ml = meanOf(envelopes.lowEnv)
    val mm = meanOf(envelopes.midEnv)
    val mh = meanOf(envelopes.highEnv)

    val flux = DoubleArray(frames)
    val bandTilt = DoubleArray(frames) { 0.5 }
    for (f in 1 until frames) {
        val fl = max(0.0, (envelopes.lowEnv[f] - envelopes.lowEnv[f - 1]).toDouble()) / ml
        val fm = max(0.0, (envelopes.midEnv[f] - envelopes.midEnv[f - 1]).toDouble()) / mm
        val fh = max(0.0, (envelopes.highEnv[f] - envelopes.highEnv[f - 1]).toDouble()) / mh
        val tot = fl + fm + fh * 0.75
        flux[f] = tot
        bandTilt[f] = if (tot > 1e-5) (fm * 0.5 + fh * 0.75) / tot else 0.5
    }

    val smooth = DoubleArray(frames)
    for (f in 1 until frames - 1) {
        smooth[f] = (flux[f - 1] + flux[f] * 2.0 + flux[f + 1]) / 4.0
    }

    val candidates = ArrayList<OnsetCandidate>()
    for (f in 3 until frames - 3) {
        val v = smooth[f]
        if (v <= smooth[f - 1] || v < smooth[f + 1]) continue
        var sum = 0.0
        var count = 0
        val lo = max(0, f - 25)
        val hi = min(frames, f + 26)
        for (idx in lo until hi) {
            sum += smooth[idx]
            count++
        }
        if (v > (sum / max(1, count)) * 1.45 + 0.035) {
            candidates.add(OnsetCandidate(t = f * 0.01, s = v, tilt = bandTilt[f]))
        }
    }
    if (candidates.isEmpty()) return grooveFromSeed(seed, opts, durationMs)

    val strongest = candidates.sortedByDescending { it.s }
    val peaks = ArrayList<OnsetCandidate>()
    for (c in strongest) {
        var ok = true
        for (p in peaks) {
            if (abs(p.t - c.t) < 0.07) {
                ok = false
                break
            }
        }
        if (ok) peaks.add(c)
        if (peaks.size > 6000) break
    }
    peaks.sortBy { it.t }

    // Autocorrelation BPM detector
    val n = min(frames, 6000)
    var envMean = 0.0
    for (i in 0 until n) envMean += smooth[i]
    envMean /= max(1, n)
    var variance = 0.0
    for (i in 0 until n) variance += (smooth[i] - envMean).pow(2)
    variance = variance / max(1, n) + 1e-9

    var bestLag = 50
    var bestCorr = Double.NEGATIVE_INFINITY
    for (lag in 30..72) {
        var sum = 0.0
        for (i in lag until n) sum += (smooth[i] - envMean) * (smooth[i - lag] - envMean)
        val corr = sum / max(1, n - lag) / variance
        if (corr > bestCorr) {
            bestCorr = corr
            bestLag = lag
        }
    }
    var bpmD = 6000.0 / bestLag
    while (bpmD < 84.0) bpmD *= 2.0
    while (bpmD > 180.0) bpmD /= 2.0
    val bpm = if (bestCorr < 0.05) 128 else bpmD.roundToInt()

    val keepFrac = when (opts.difficulty) {
        Difficulty.BEGINNER -> 0.28
        Difficulty.EASY -> 0.45
        Difficulty.NORMAL -> 0.68
        Difficulty.HARD -> 0.9
        Difficulty.INSANE -> 1.0
    }
    val npsCap = when (opts.difficulty) {
        Difficulty.BEGINNER -> 1.4
        Difficulty.EASY -> 2.3
        Difficulty.NORMAL -> 4.5
        Difficulty.HARD -> 7.8
        Difficulty.INSANE -> 11.5
    }
    val minGapSec = cfg.minGapMs / 1000.0
    val durationSec = durationMs / 1000.0
    val limit = min(
        max(8, floor(durationSec * npsCap).toInt()),
        max(1, ceil(peaks.size * keepFrac).toInt()),
    )

    val accepted = ArrayList<OnsetCandidate>()
    for (c in peaks.sortedByDescending { it.s }) {
        if (accepted.size >= limit) break
        var ok = true
        for (a in accepted) {
            if (abs(a.t - c.t) < minGapSec) {
                ok = false
                break
            }
        }
        if (ok) accepted.add(c)
    }
    accepted.sortBy { it.t }
    if (accepted.size < 8) return grooveFromSeed(seed, opts, durationMs)

    val beatMs = 60000.0 / bpm
    val sortedStrength = accepted.map { it.s }.sorted()
    val strongThreshold = sortedStrength[floor(sortedStrength.size * 0.7).toInt().coerceIn(0, sortedStrength.lastIndex)]
    val laneFree = DoubleArray(k)
    val notes = ArrayList<ChartNote>()
    var prevLane = -1

    for (onset in accepted) {
        val t = LEAD_IN_MS + onset.t * 1000.0
        if (t > durationMs - 450.0) break

        fun busy(l: Int) = laneFree[l] > t + 36.0
        var lane = floor(onset.tilt * k + (rng.next() - 0.5) * 1.4).toInt().coerceIn(0, k - 1)
        if (opts.chartStyle == ChartStyle.STREAM) {
            lane = (prevLane + 1 + floor(rng.next() * 2).toInt()) % k
        } else if (lane == prevLane && rng.next() < 0.65) {
            lane = (lane + 1 + floor(rng.next() * max(1, k - 1)).toInt()) % k
        }
        if (busy(lane)) {
            val alt = (0 until k).firstOrNull { !busy(it) } ?: continue
            lane = alt
        }

        val strong = onset.s >= strongThreshold
        var end: Double? = null
        if (strong && rng.next() < cfg.hold * 1.5) {
            val beats = if (opts.chartStyle == ChartStyle.LN) 2 + floor(rng.next() * 2).toInt() else 1 + floor(rng.next() * 2).toInt()
            val candidate = minOf(t + beats * beatMs, t + cfg.maxHoldMs, durationMs - 300.0)
            if (candidate - t >= 230.0) end = candidate
        }

        notes.add(ChartNote(lane, t, end))
        laneFree[lane] = if (end != null) end + 80.0 else t + 60.0

        if (end == null && strong && cfg.maxSimultaneous >= 2 && rng.next() < cfg.chord * 1.6) {
            val others = (0 until k).filter { it != lane && !busy(it) }
            if (others.isNotEmpty()) {
                val partner = pickFrom(others, rng.next())
                notes.add(ChartNote(partner, t, null))
                laneFree[partner] = t + 60.0
            }
        }
        prevLane = lane
    }

    if (notes.size < 8) return grooveFromSeed(seed, opts, durationMs)
    return finalizeChart(notes, bpm, durationMs, "audio", cfg, opts)
}
