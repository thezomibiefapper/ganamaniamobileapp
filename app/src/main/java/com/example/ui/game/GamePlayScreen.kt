package com.example.ui.game

import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.audio.AudioDeck
import com.example.audio.HitSoundEngine
import com.example.audio.LocalAudioChartDecoder
import com.example.audio.MediaPlayerAudioDeck
import com.example.audio.SynthAudioDeck
import com.example.data.PersistenceRepository
import com.example.data.STARTER_OFFLINE_TRACK
import com.example.data.findSynthPreset
import com.example.data.hashString
import com.example.game.Chart
import com.example.game.ChartOptions
import com.example.game.buildAudioChart
import com.example.game.buildTrackChart
import com.example.game.getJudgeWindows
import com.example.model.BestRecord
import com.example.model.CareerProfile
import com.example.model.GameSettings
import com.example.model.HighwayView
import com.example.model.Judge
import com.example.model.PlaybackKind
import com.example.model.PlayerProfile
import com.example.model.Track
import com.example.model.VibeKey
import com.example.model.formatAccuracy
import com.example.model.formatScore
import com.example.model.formatTimeMs
import com.example.model.gradeFor
import com.example.model.levelFromXp
import com.example.ui.components.CoverArt
import com.example.ui.components.DifficultyChip
import com.example.ui.components.EyebrowLabel
import com.example.ui.components.GlassPanel
import com.example.ui.components.PillBadge
import com.example.ui.components.padLabelsFor
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.Danger
import com.example.ui.theme.Gold
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.Ink700
import com.example.ui.theme.Ink800
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Mint
import com.example.ui.theme.Neon
import com.example.ui.theme.NeonSoft
import com.example.ui.theme.Rose
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private enum class PlayMode { PREPARING, READY, PLAYING, PAUSED, FAILED, RESULTS, ERROR }
private enum class TutorialStepId { PADS, TIMING, HOLD, CHORD }

private class GameplayRuntime(chart: Chart) {
    val keyCount = chart.keyCount
    val notes: List<RtNote> = chart.notes.map { RtNote(it.lane, it.time, it.end) }
    val laneNotes: Array<List<RtNote>> = Array(keyCount) { lane -> notes.filter { it.lane == lane } }
    val lanePtr = IntArray(keyCount)
    var autoPtr = 0
    var scan = 0
    var drawStartIndex = 0
    val counts = IntArray(Judge.entries.size)
    var combo = 0
    var maxCombo = 0
    var score = 0
    var weightSum = 0.0
    var hp = 100.0
    val held = BooleanArray(keyCount)
    val autoReleaseAt = DoubleArray(keyCount) { -1.0 }
    val holding = arrayOfNulls<RtNote>(keyCount)
    val tickAccum = DoubleArray(keyCount)
    val laneFlash = Array(keyCount) { LaneFlash() }
    val popups = ArrayList<RenderPopup>(24)
    val particles = ArrayList<HitParticle>(100)
    val timingTicks = ArrayList<TimingTick>(40)
    val hitOffsetsMs = ArrayList<Double>(chart.notes.size)
    var hitFlashMs = -1e9
    var comboPulse = 0f
    var lastFrameMs = 0.0
}

private data class SessionResult(
    val record: BestRecord,
    val isBest: Boolean,
    val noteCount: Int,
    val bpm: Int,
    val starRating: Double,
    val sourceLabel: String,
    val xpEarned: Int,
    val career: CareerProfile,
    val histogram: List<Int>,
)

@Composable
fun GamePlayScreen(
    track: Track,
    settings: GameSettings,
    profile: PlayerProfile,
    repository: PersistenceRepository,
    hitSoundEngine: HitSoundEngine,
    onSettingsChange: (GameSettings) -> Unit,
    onOpenControls: () -> Unit,
    onClose: () -> Unit,
    onPlayOfflineFallback: (Track) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val latestSettings by rememberUpdatedState(settings)
    val isTutorial = track.id == "ganamania-tutorial"
    val scene = if (settings.sceneOverride == "auto") track.vibe else VibeKey.fromId(settings.sceneOverride)
    val modBadges = remember(settings.mods) { settings.mods.badges() }
    val padLabels = remember(settings.keyCount) { padLabelsFor(settings.keyCount) }

    var mode by remember { mutableStateOf(PlayMode.PREPARING) }
    var prepLabel by remember { mutableStateOf("Warming up the audio deck…") }
    var errorMsg by remember { mutableStateOf("") }
    var tutorialStep by remember { mutableStateOf<TutorialStepId?>(null) }
    var muted by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    var activeChart by remember { mutableStateOf<Chart?>(null) }
    var activeDeck by remember { mutableStateOf<AudioDeck?>(null) }
    var runtime by remember { mutableStateOf<GameplayRuntime?>(null) }
    var result by remember { mutableStateOf<SessionResult?>(null) }

    // Lightweight HUD observables updated only when values change
    var hudScore by remember { mutableIntStateOf(0) }
    var hudAcc by remember { mutableDoubleStateOf(100.0) }
    var hudCombo by remember { mutableIntStateOf(0) }
    var hudTimeMs by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var frameTick by remember { mutableLongStateOf(0L) }

    val tutorialShown = remember(track.id, attempt) { mutableSetOf<TutorialStepId>() }
    val pointerLanes = remember(track.id, attempt) { mutableMapOf<PointerId, Int>() }

    val displayTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.chakra_petch) }.getOrNull()
    }
    val monoTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
    }
    val paints = remember(displayTypeface, monoTypeface) { RendererPaints(displayTypeface, monoTypeface) }

    LaunchedEffect(settings.hitSoundPack, settings.hitSoundVolume, muted) {
        hitSoundEngine.configure(settings.hitSoundPack, settings.hitSoundVolume, muted)
    }

    LaunchedEffect(settings.masterVolume, muted, activeDeck) {
        activeDeck?.setVolume(if (muted) 0f else (settings.masterVolume / 100f).coerceIn(0f, 1f))
    }

    // Properly dispose each deck instance when replaced or leaving GamePlayScreen
    DisposableEffect(activeDeck) {
        val deckToDispose = activeDeck
        onDispose {
            deckToDispose?.destroy()
        }
    }

    // Keep phone screen awake during active rhythm play
    DisposableEffect(view, mode) {
        view.keepScreenOn = (mode == PlayMode.PLAYING)
        onDispose {
            view.keepScreenOn = false
        }
    }

    fun songTimeMs(): Double {
        val d = activeDeck ?: return 0.0
        return d.currentTimeMs() - latestSettings.audioOffsetMs
    }

    fun spawnParticles(rt: GameplayRuntime, lane: Int, nowMs: Double) {
        val cfg = latestSettings
        if (!cfg.showParticles || canvasSize.width < 10 || canvasSize.height < 10) return
        val L = computePlayfieldLayout(canvasSize.width.toFloat(), canvasSize.height.toFloat(), cfg.keyCount, cfg.highwayView, cfg.upscroll, density)
        val laneW = L.boardW / cfg.keyCount
        val cx = L.x0 + (lane + 0.5f) * laneW
        val colors = laneColorsFor(cfg.keyCount, cfg.laneColorTheme)
        val c = colors[lane].main
        val velScale = (density * 0.48f).coerceAtLeast(0.75f)
        repeat(8) {
            val angle = -PI * 0.1 - Random.nextDouble() * PI * 0.8
            val speed = (110.0 + Random.nextDouble() * 260.0) * velScale
            rt.particles.add(
                HitParticle(
                    x = cx + ((Random.nextFloat() - 0.5f) * laneW * 0.48f),
                    y = L.hitY,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed * (if (cfg.upscroll) -0.7 else 1.0)).toFloat(),
                    color = c,
                    born = nowMs,
                    life = 280.0 + Random.nextDouble() * 190.0,
                    size = 3.5f + Random.nextFloat() * 3.5f,
                ),
            )
        }
        if (rt.particles.size > 96) {
            rt.particles.subList(0, rt.particles.size - 96).clear()
        }
    }

    fun finishRun() {
        if (mode == PlayMode.RESULTS || mode == PlayMode.ERROR) return
        val deck = activeDeck
        val rt = runtime
        val chart = activeChart
        deck?.pause()
        if (rt == null || chart == null) {
            onClose()
            return
        }

        for (note in rt.notes) {
            if (note.state == 0) {
                note.state = 2
                note.judged = Judge.MISS
                rt.counts[Judge.MISS.ordinal]++
            } else if (note.state == 3) {
                note.state = 5
                if (rt.holding[note.lane] === note) rt.holding[note.lane] = null
            }
        }

        val cfg = latestSettings
        val noteCount = rt.notes.size
        val accuracy = if (noteCount > 0) (rt.weightSum / noteCount) * 100.0 else 100.0
        val gradeInfo = gradeFor(accuracy)
        val auto = cfg.mods.autoPlay || cfg.mods.godMode
        val mult = cfg.mods.scoreMultiplier()
        val finalScore = if (auto) rt.score else (rt.score * mult).roundToInt()

        val offsets = rt.hitOffsetsMs
        val meanOffset = if (offsets.isNotEmpty()) {
            (offsets.sum() / offsets.size * 10.0).roundToInt() / 10.0
        } else 0.0
        val variance = if (offsets.size > 1) {
            offsets.sumOf { val d = it - meanOffset; d * d } / offsets.size
        } else 0.0
        val ur = (sqrt(variance) * 10.0 * 10.0).roundToInt() / 10.0

        val bins = IntArray(15)
        for (off in offsets) {
            val idx = floor(((off + 140.0) / 280.0) * 15.0).toInt().coerceIn(0, 14)
            bins[idx]++
        }

        val countMap = Judge.entries.associateWith { rt.counts[it.ordinal] }
        val fullCombo = (countMap[Judge.MISS] ?: 0) == 0 && noteCount > 0
        val allPerfect = fullCombo &&
            (countMap[Judge.GREAT] ?: 0) == 0 &&
            (countMap[Judge.GOOD] ?: 0) == 0 &&
            (countMap[Judge.BAD] ?: 0) == 0
        val modCodes = cfg.mods.badges().joinToString("+") { it.code }.ifBlank { null }

        val record = BestRecord(
            score = finalScore,
            accuracy = accuracy,
            grade = gradeInfo.grade,
            maxCombo = rt.maxCombo,
            noteCount = noteCount,
            counts = countMap,
            difficulty = cfg.difficulty,
            keyCount = cfg.keyCount,
            unstableRate = ur,
            meanOffsetMs = meanOffset,
            fullCombo = fullCombo,
            allPerfect = allPerfect,
            modsSummary = modCodes,
            date = System.currentTimeMillis(),
        )

        result = SessionResult(
            record = record,
            isBest = false,
            noteCount = noteCount,
            bpm = chart.bpm,
            starRating = chart.metrics.starRating,
            sourceLabel = deck?.label ?: chart.source,
            xpEarned = 0,
            career = CareerProfile(),
            histogram = bins.toList(),
        )
        mode = PlayMode.RESULTS
        scope.launch {
            val wasBest = if (!auto) {
                repository.isCurrentBest(track.id, cfg.keyCount, cfg.difficulty, finalScore, accuracy)
            } else false
            val (nextCareer, xpEarned) = repository.recordRun(track, record, profile, isShowcase = auto)
            result = SessionResult(
                record = record,
                isBest = wasBest,
                noteCount = noteCount,
                bpm = chart.bpm,
                starRating = chart.metrics.starRating,
                sourceLabel = deck?.label ?: chart.source,
                xpEarned = xpEarned,
                career = nextCareer,
                histogram = bins.toList(),
            )
        }
    }

    fun onLanePress(lane: Int) {
        val rt = runtime ?: return
        val cfg = latestSettings
        val auto = cfg.mods.autoPlay || cfg.mods.godMode
        if (mode != PlayMode.PLAYING || auto || tutorialStep != null) return
        if (lane !in 0 until rt.keyCount || rt.held[lane]) return
        rt.held[lane] = true

        if (cfg.hapticFeedback) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }

        val win = getJudgeWindows(cfg.mods)
        val now = songTimeMs()
        val list = rt.laneNotes[lane]

        for (i in rt.lanePtr[lane] until list.size) {
            val note = list[i]
            if (note.state != 0) {
                if (i == rt.lanePtr[lane]) rt.lanePtr[lane] = i + 1
                continue
            }
            val delta = now - note.time
            if (delta < -win.bad) break
            if (delta > win.miss) break

            val absD = abs(delta)
            val judged = when {
                absD <= win.marvelous -> Judge.MARVELOUS
                absD <= win.perfect -> Judge.PERFECT
                absD <= win.great -> Judge.GREAT
                absD <= win.good -> Judge.GOOD
                else -> Judge.BAD
            }
            note.judged = judged
            rt.counts[judged.ordinal]++
            rt.weightSum += judged.weight
            val comboBonus = min(1.5, 1.0 + rt.combo * 0.004)
            rt.score += (judged.points * comboBonus).roundToInt()
            rt.combo++
            rt.maxCombo = max(rt.maxCombo, rt.combo)
            rt.hp = (rt.hp + judged.hpDelta).coerceIn(0.0, 100.0)
            rt.comboPulse = 1f
            rt.hitFlashMs = now
            rt.laneFlash[lane].t = now
            rt.laneFlash[lane].miss = false
            rt.hitOffsetsMs.add(delta)
            rt.timingTicks.add(TimingTick(delta, judged.color, now))
            if (rt.timingTicks.size > 36) rt.timingTicks.removeAt(0)

            val showMicro = cfg.showFastSlow && judged != Judge.MARVELOUS && absD > 16.0
            rt.popups.add(
                RenderPopup(
                    text = judged.label,
                    subText = if (showMicro) (if (delta < 0) "FAST" else "SLOW") else null,
                    subColor = if (delta < 0) Color(0xFF67E8F9) else Color(0xFFFDA4AF),
                    color = judged.color,
                    t = now,
                    lane = lane,
                ),
            )

            if (note.end != null) {
                note.state = 3
                rt.holding[lane] = note
                rt.tickAccum[lane] = 0.0
            } else {
                note.state = 1
            }
            spawnParticles(rt, lane, now)
            hitSoundEngine.playHit(judged, lane)
            break
        }
        frameTick++
    }

    fun onLaneRelease(lane: Int) {
        val rt = runtime ?: return
        val cfg = latestSettings
        if (lane !in 0 until rt.keyCount) return
        if (cfg.mods.autoPlay || cfg.mods.godMode) return
        rt.held[lane] = false
        val hold = rt.holding[lane] ?: return
        val holdEnd = hold.end ?: return
        val now = songTimeMs()
        rt.holding[lane] = null
        if (now >= holdEnd - 115.0) {
            hold.state = 5
            rt.combo++
            rt.maxCombo = max(rt.maxCombo, rt.combo)
            rt.score += 160
            rt.comboPulse = 1f
            rt.laneFlash[lane].t = now
            rt.laneFlash[lane].miss = false
            spawnParticles(rt, lane, now)
        } else {
            hold.state = 4
            hold.releaseAt = now
            rt.combo = 0
            rt.popups.add(RenderPopup("LET GO", null, null, Gold, now, lane))
        }
        frameTick++
    }

    fun syncPointerLanes() {
        val rt = runtime ?: return
        val newHeld = BooleanArray(rt.keyCount)
        for (l in pointerLanes.values) {
            if (l in 0 until rt.keyCount) newHeld[l] = true
        }
        for (l in 0 until rt.keyCount) {
            if (newHeld[l] && !rt.held[l]) {
                onLanePress(l)
            } else if (!newHeld[l] && rt.held[l]) {
                onLaneRelease(l)
            }
        }
    }

    fun beginPlayback() {
        val deck = activeDeck ?: return
        if (mode == PlayMode.READY) deck.seek(0.0)
        deck.play()
        hitSoundEngine.playStart()
        mode = PlayMode.PLAYING
    }

    fun pauseGame() {
        if (mode != PlayMode.PLAYING) return
        activeDeck?.pause()
        pointerLanes.clear()
        syncPointerLanes()
        mode = PlayMode.PAUSED
    }

    // Auto-pause whenever user backgrounds app, receives a call, or locks screen
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                pauseGame()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun resumeGame() {
        activeDeck?.play()
        mode = PlayMode.PLAYING
    }

    fun restartRun() {
        val chart = activeChart ?: return
        val deck = activeDeck ?: return
        pointerLanes.clear()
        tutorialShown.clear()
        tutorialStep = null
        result = null
        hudScore = 0
        hudAcc = 100.0
        hudCombo = 0
        hudTimeMs = 0
        val fresh = GameplayRuntime(chart)
        runtime = fresh
        deck.pause()
        deck.seek(0.0)
        deck.play()
        hitSoundEngine.playStart()
        mode = PlayMode.PLAYING
        frameTick++
    }

    fun dismissTutorialStep() {
        tutorialStep = null
        activeDeck?.play()
    }

    fun skipTutorial() {
        tutorialShown.addAll(TutorialStepId.entries)
        dismissTutorialStep()
    }

    // Prepare audio + chart whenever track or attempt changes
    LaunchedEffect(track.id, attempt) {
        mode = PlayMode.PREPARING
        result = null
        activeChart = null
        runtime = null
        activeDeck?.destroy()
        activeDeck = null
        pointerLanes.clear()
        tutorialShown.clear()
        tutorialStep = null
        hudScore = 0
        hudAcc = 100.0
        hudCombo = 0
        hudTimeMs = 0

        val cfg = latestSettings
        val rate = cfg.mods.playbackRate()
        val vol = if (muted) 0f else (cfg.masterVolume / 100f).coerceIn(0f, 1f)
        val chartOpts = ChartOptions(
            keyCount = cfg.keyCount,
            difficulty = cfg.difficulty,
            chartStyle = cfg.chartStyle,
            mirror = cfg.mods.mirror,
            random = cfg.mods.random,
            randomSeed = System.currentTimeMillis(),
        )

        val onDeckEnded: () -> Unit = {
            scope.launch {
                if (mode == PlayMode.PLAYING) finishRun()
            }
        }

        try {
            val builtChart: Chart
            val builtDeck: AudioDeck
            when (track.playbackKind) {
                PlaybackKind.SYNTH -> {
                    prepLabel = "Synthesizing multi-voice instrument channels offline…"
                    val preset = findSynthPreset(track.synthPresetId)
                    val sd = SynthAudioDeck(preset, onDeckEnded)
                    sd.setPlaybackRate(rate)
                    sd.setVolume(vol)
                    builtDeck = sd
                    builtChart = buildTrackChart(track, chartOpts, preset.durationMs.toDouble())
                }
                PlaybackKind.LOCAL_URI -> {
                    val uri = Uri.parse(track.localUri)
                    prepLabel = "Decoding your device audio file…"
                    val mp = MediaPlayerAudioDeck.createFromUrlOrUri(
                        context = context,
                        url = null,
                        localUri = uri,
                        fallbackDurationMs = track.durationMs.toDouble(),
                        label = "On-Device Audio",
                        onEnded = onDeckEnded,
                    )
                    mp.setPlaybackRate(rate)
                    mp.setVolume(vol)
                    prepLabel = "Analyzing bass, mids & highs across ${cfg.keyCount} lanes…"
                    val env = LocalAudioChartDecoder.decodeEnvelopes(context, uri)
                    builtChart = buildAudioChart(
                        envelopes = env,
                        opts = chartOpts,
                        seed = hashString("${track.id}|${cfg.keyCount}|${cfg.difficulty.id}|${cfg.chartStyle.id}").toLong(),
                    )
                    builtDeck = mp
                }
                PlaybackKind.AUDIO_STREAM -> {
                    prepLabel = "Buffering audio stream…"
                    val mp = MediaPlayerAudioDeck.createFromUrlOrUri(
                        context = context,
                        url = track.audioUrl,
                        localUri = null,
                        fallbackDurationMs = track.durationMs.toDouble(),
                        label = "Online Audio Stream",
                        onEnded = onDeckEnded,
                    )
                    mp.setPlaybackRate(rate)
                    mp.setVolume(vol)
                    builtDeck = mp
                    prepLabel = "Generating ${cfg.keyCount}-key ${cfg.chartStyle.label} chart…"
                    delay(120)
                    builtChart = buildTrackChart(track, chartOpts, mp.durationMs())
                }
            }

            activeDeck = builtDeck
            activeChart = builtChart
            runtime = GameplayRuntime(builtChart)
            mode = PlayMode.READY
            // Smoothly auto-start playback cleanly on mobile tap-in!
            delay(180)
            if (mode == PlayMode.READY) {
                beginPlayback()
            }
        } catch (t: Throwable) {
            errorMsg = t.message ?: "Unable to prepare this track."
            mode = PlayMode.ERROR
        }
    }

    // 60/120fps game loop driven by Compose frame clock
    LaunchedEffect(mode, tutorialStep, runtime, activeChart) {
        val rt = runtime ?: return@LaunchedEffect
        val chart = activeChart ?: return@LaunchedEffect
        if (mode != PlayMode.PLAYING || tutorialStep != null) return@LaunchedEffect

        rt.lastFrameMs = songTimeMs()
        while (isActive && mode == PlayMode.PLAYING && tutorialStep == null) {
            withFrameNanos {
                val deck = activeDeck ?: return@withFrameNanos
                val cfg = latestSettings
                val win = getJudgeWindows(cfg.mods)
                val now = deck.currentTimeMs() - cfg.audioOffsetMs

                if (isTutorial && tutorialStep == null) {
                    val nextTut = when {
                        now >= 1500.0 && !tutorialShown.contains(TutorialStepId.PADS) -> TutorialStepId.PADS
                        now >= 1980.0 && !tutorialShown.contains(TutorialStepId.TIMING) -> TutorialStepId.TIMING
                        now >= 7050.0 && !tutorialShown.contains(TutorialStepId.HOLD) -> TutorialStepId.HOLD
                        now >= 9950.0 && !tutorialShown.contains(TutorialStepId.CHORD) -> TutorialStepId.CHORD
                        else -> null
                    }
                    if (nextTut != null) {
                        tutorialShown.add(nextTut)
                        tutorialStep = nextTut
                        deck.pause()
                        frameTick++
                        return@withFrameNanos
                    }
                }

                val delta = if (rt.lastFrameMs > 0.0) (now - rt.lastFrameMs).coerceIn(0.0, 64.0) else 16.0
                rt.lastFrameMs = now
                rt.comboPulse = max(0f, rt.comboPulse - (delta / 280.0).toFloat())

                // Auto-Play / GOD MODE
                if (cfg.mods.autoPlay || cfg.mods.godMode) {
                    for (l in 0 until rt.keyCount) {
                        if (rt.autoReleaseAt[l] > 0 && now >= rt.autoReleaseAt[l] && rt.holding[l] == null) {
                            rt.held[l] = false
                            rt.autoReleaseAt[l] = -1.0
                        }
                    }
                    while (rt.autoPtr < rt.notes.size && rt.notes[rt.autoPtr].time <= now) {
                        val note = rt.notes[rt.autoPtr++]
                        if (note.state != 0) continue
                        val lane = note.lane
                        val j = Judge.MARVELOUS
                        note.judged = j
                        rt.counts[j.ordinal]++
                        rt.weightSum += j.weight
                        rt.score += j.points
                        rt.combo++
                        rt.maxCombo = max(rt.maxCombo, rt.combo)
                        rt.comboPulse = 1f
                        rt.hitFlashMs = now
                        rt.laneFlash[lane].t = now
                        rt.laneFlash[lane].miss = false
                        rt.hitOffsetsMs.add(0.0)
                        rt.timingTicks.add(TimingTick(0.0, j.color, now))
                        if (rt.timingTicks.size > 36) rt.timingTicks.removeAt(0)
                        rt.popups.add(RenderPopup(j.label, null, null, j.color, now, lane))
                        spawnParticles(rt, lane, now)
                        hitSoundEngine.playHit(j, lane)
                        rt.held[lane] = true
                        if (note.end != null) {
                            note.state = 3
                            rt.holding[lane] = note
                            rt.tickAccum[lane] = 0.0
                        } else {
                            note.state = 1
                            rt.autoReleaseAt[lane] = now + 70.0
                        }
                    }
                }

                // Miss sweep
                while (rt.scan < rt.notes.size) {
                    val note = rt.notes[rt.scan]
                    if (note.time + win.miss >= now) break
                    rt.scan++
                    if (note.state != 0) continue
                    note.state = 2
                    note.judged = Judge.MISS
                    rt.counts[Judge.MISS.ordinal]++
                    rt.combo = 0
                    rt.hp = (rt.hp + Judge.MISS.hpDelta).coerceIn(0.0, 100.0)
                    rt.laneFlash[note.lane].t = now
                    rt.laneFlash[note.lane].miss = true
                    rt.popups.add(RenderPopup(Judge.MISS.label, null, null, Judge.MISS.color, now, note.lane))
                    hitSoundEngine.playMiss()
                }

                // Fail check
                if (!isTutorial && !cfg.mods.noFail && !cfg.mods.autoPlay && !cfg.mods.godMode && rt.hp <= 0.0) {
                    deck.pause()
                    mode = PlayMode.FAILED
                    frameTick++
                    return@withFrameNanos
                }

                // Hold sustain ticks
                for (lane in 0 until chart.keyCount) {
                    val hold = rt.holding[lane] ?: continue
                    val holdEnd = hold.end ?: continue
                    if (!cfg.mods.autoPlay && !cfg.mods.godMode && !rt.held[lane]) {
                        hold.state = 4
                        hold.releaseAt = now
                        rt.holding[lane] = null
                        rt.combo = 0
                        continue
                    }
                    if (now >= holdEnd) {
                        hold.state = 5
                        rt.holding[lane] = null
                        if (cfg.mods.autoPlay || cfg.mods.godMode) rt.held[lane] = false
                        rt.combo++
                        rt.maxCombo = max(rt.maxCombo, rt.combo)
                        rt.score += 160
                        rt.comboPulse = 1f
                        rt.laneFlash[lane].t = now
                        rt.laneFlash[lane].miss = false
                        spawnParticles(rt, lane, now)
                        continue
                    }
                    rt.tickAccum[lane] += delta
                    if (rt.tickAccum[lane] >= 95.0) {
                        val ticks = floor(rt.tickAccum[lane] / 95.0).toInt()
                        rt.tickAccum[lane] -= ticks * 95.0
                        rt.combo += ticks
                        rt.maxCombo = max(rt.maxCombo, rt.combo)
                        rt.score += ticks * 14
                    }
                }

                if (rt.popups.size > 20) rt.popups.subList(0, rt.popups.size - 20).clear()

                while (rt.drawStartIndex < rt.notes.size) {
                    val head = rt.notes[rt.drawStartIndex]
                    val stillActiveHold = head.state == 3 || head.state == 4
                    val endTime = head.end ?: head.time
                    if (stillActiveHold || endTime >= now - 260.0) break
                    rt.drawStartIndex++
                }

                // HUD throttling
                val judged = rt.counts.sum()
                val acc = if (judged > 0) (rt.weightSum / judged) * 100.0 else 100.0
                if (hudScore != rt.score) hudScore = rt.score
                if (abs(hudAcc - acc) > 0.005) hudAcc = acc
                if (hudCombo != rt.combo) hudCombo = rt.combo
                val tMs = now.toInt().coerceAtLeast(0)
                if (tMs / 500 != hudTimeMs / 500) hudTimeMs = tMs

                val last = rt.notes.lastOrNull()
                val lastEnd = if (last != null) max(last.time, last.end ?: 0.0) else 0.0
                val endAt = if (last != null) min(chart.durationMs + 2500.0, lastEnd + 1600.0) else chart.durationMs
                if (deck.isEnded() || now > endAt) {
                    finishRun()
                    return@withFrameNanos
                }

                frameTick++
            }
        }
    }

    // Back button behavior: pause during active play, otherwise return to Setlist
    BackHandler {
        when {
            mode == PlayMode.PLAYING && tutorialStep == null -> pauseGame()
            else -> onClose()
        }
    }

    // Optional physical keyboard lane fallback alongside multi-touch finger pads
    val keyMod = Modifier.onPreviewKeyEvent { ev ->
        val k = settings.keyCount
        val lane = mapPhysicalKeyToLane(ev.key, k)
        if (ev.key == Key.Escape && ev.type == KeyEventType.KeyDown) {
            if (mode == PlayMode.PLAYING) pauseGame() else if (mode == PlayMode.PAUSED) resumeGame()
            return@onPreviewKeyEvent true
        }
        if (lane != null) {
            when (ev.type) {
                KeyEventType.KeyDown -> if (mode == PlayMode.PLAYING) {
                    onLanePress(lane)
                    true
                } else false
                KeyEventType.KeyUp -> {
                    onLaneRelease(lane)
                    true
                }
                else -> false
            }
        } else false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .then(keyMod),
    ) {
        // Scene Backdrop with Dim Vignette
        Image(
            painter = painterResource(scene.imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.7f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Ink.copy(alpha = (settings.bgDim * 0.65f) / 100f),
                            Ink.copy(alpha = (settings.bgDim / 100f + 0.22f).coerceAtMost(0.97f)),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top Arena Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CoverArt(track = track, modifier = Modifier.size(44.dp), cornerRadius = 11.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                DifficultyChip(difficulty = settings.difficulty, keyCount = settings.keyCount)

                IconButton(
                    onClick = { muted = !muted },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("game_mute_button"),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.06f),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (muted) "Unmute audio" else "Mute audio",
                    )
                }

                IconButton(
                    onClick = { if (mode == PlayMode.PAUSED) resumeGame() else pauseGame() },
                    enabled = mode == PlayMode.PLAYING || mode == PlayMode.PAUSED,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("game_pause_button"),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.06f),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = if (mode == PlayMode.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (mode == PlayMode.PAUSED) "Resume" else "Pause",
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("game_close_button"),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.06f),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Exit to setlist")
                }
            }

            // Live 4-Column HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudStatCol("Score", formatScore(hudScore))
                HudStatCol("Accuracy", formatAccuracy(hudAcc), accent = NeonSoft)
                HudStatCol("Combo", hudCombo.toString(), accent = GoldSoft)
                HudStatCol("Time", formatTimeMs(hudTimeMs))
            }

            if (modBadges.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    modBadges.take(5).forEach { badge ->
                        PillBadge(text = badge.code, color = badge.color)
                    }
                }
            }

            // Multi-touch Canvas Highway Playfield
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(settings.keyCount, settings.slideAcrossLanes, mode, tutorialStep) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val cfg = latestSettings
                                if (mode != PlayMode.PLAYING || tutorialStep != null) {
                                    if (pointerLanes.isNotEmpty()) {
                                        pointerLanes.clear()
                                        syncPointerLanes()
                                    }
                                    continue
                                }
                                val layout = computePlayfieldLayout(
                                    size.width.toFloat(),
                                    size.height.toFloat(),
                                    cfg.keyCount,
                                    cfg.highwayView,
                                    cfg.upscroll,
                                    density,
                                )
                                var changed = false
                                for (change in event.changes) {
                                    val pid = change.id
                                    if (!change.pressed) {
                                        if (pointerLanes.remove(pid) != null) {
                                            changed = true
                                        }
                                        change.consume()
                                    } else if (change.previousPressed.not()) {
                                        val lane = hitTestTouchLane(
                                            change.position.x,
                                            change.position.y,
                                            layout,
                                            cfg.keyCount,
                                            density,
                                        )
                                        if (lane != null) {
                                            pointerLanes[pid] = lane
                                            changed = true
                                            change.consume()
                                        }
                                    } else if (cfg.slideAcrossLanes && pointerLanes.containsKey(pid)) {
                                        val lane = hitTestTouchLane(
                                            change.position.x,
                                            change.position.y,
                                            layout,
                                            cfg.keyCount,
                                            density,
                                        )
                                        if (lane != null && pointerLanes[pid] != lane) {
                                            pointerLanes[pid] = lane
                                            changed = true
                                        }
                                        change.consume()
                                    }
                                }
                                if (changed) syncPointerLanes()
                            }
                        }
                    },
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("game_playfield_canvas"),
                ) {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = frameTick
                    val rt = runtime ?: return@Canvas
                    val cfg = latestSettings
                    val baseApproach = cfg.approachMs().toDouble()
                    val approachMs = if (cfg.mods.hardRock) baseApproach * 0.86 else baseApproach
                    val snapshot = FrameSnapshot(
                        nowMs = songTimeMs(),
                        keyCount = cfg.keyCount,
                        padLabels = padLabels,
                        notes = rt.notes,
                        held = rt.held,
                        laneFlash = rt.laneFlash,
                        popups = rt.popups,
                        particles = rt.particles,
                        timingTicks = rt.timingTicks,
                        combo = rt.combo,
                        comboPulse = rt.comboPulse,
                        hitFlashMs = rt.hitFlashMs,
                        hp = rt.hp,
                        approachMs = approachMs,
                        highwayView = cfg.highwayView,
                        upscroll = cfg.upscroll,
                        noteSkin = cfg.noteSkin,
                        laneColorTheme = cfg.laneColorTheme,
                        hiddenMod = cfg.mods.hidden,
                        godMode = cfg.mods.godMode,
                        showTimingBar = cfg.showTimingBar,
                        showPadLabels = cfg.showPadLabels,
                        density = density,
                        startNoteIndex = rt.drawStartIndex,
                    )
                    drawPlayfield(snapshot, paints)
                }
            }

            // Bottom Song Progress + Density Bar
            val durationMs = activeChart?.durationMs ?: track.durationMs.toDouble()
            val progressFrac = (hudTimeMs / durationMs.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${settings.keyCount}K TOUCH",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f)),
                ) {
                    val buckets = activeChart?.metrics?.densityBuckets
                    if (buckets != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 3.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            buckets.forEach { v ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight((0.2f + v * 0.8f).coerceIn(0.2f, 1f))
                                        .background(NeonSoft.copy(alpha = 0.25f)),
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFrac)
                            .background(Brush.horizontalGradient(listOf(Neon, NeonSoft, Gold))),
                    )
                }
                Text(
                    text = formatTimeMs(durationMs.toInt()),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }

        // --- Overlays ---
        when {
            mode == PlayMode.PREPARING -> PreparingOverlay(track, settings, prepLabel, onClose)
            mode == PlayMode.READY -> ReadyOverlay(settings, ::beginPlayback, onOpenControls, onClose)
            mode == PlayMode.PLAYING && tutorialStep != null -> TutorialOverlay(
                step = tutorialStep!!,
                keyCount = settings.keyCount,
                onContinue = ::dismissTutorialStep,
                onSkip = ::skipTutorial,
                onOpenControls = {
                    pauseGame()
                    onOpenControls()
                },
            )
            mode == PlayMode.PAUSED -> PausedOverlay(
                settings = settings,
                onSettingsChange = onSettingsChange,
                onResume = ::resumeGame,
                onRestart = ::restartRun,
                onOpenControls = onOpenControls,
                onQuit = onClose,
            )
            mode == PlayMode.FAILED -> FailedOverlay(
                settings = settings,
                onRetry = ::restartRun,
                onEnableNoFailRetry = {
                    onSettingsChange(settings.copy(mods = settings.mods.copy(noFail = true)))
                    restartRun()
                },
                onQuit = onClose,
            )
            mode == PlayMode.ERROR -> ErrorOverlay(
                errorMsg = errorMsg,
                onRetry = { attempt++ },
                onPlayOffline = { onPlayOfflineFallback(STARTER_OFFLINE_TRACK) },
                onQuit = onClose,
            )
            mode == PlayMode.RESULTS && result != null -> ResultsOverlay(
                track = track,
                settings = settings,
                result = result!!,
                onPlayAgain = ::restartRun,
                onOpenControls = onOpenControls,
                onQuit = onClose,
            )
        }
    }
}

@Composable
private fun HudStatCol(label: String, value: String, accent: Color = Color.White) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(),
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            letterSpacing = 1.6.sp,
            color = TextMuted,
        )
        Text(
            text = value,
            fontFamily = ChakraPetchFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            color = accent,
        )
    }
}

@Composable
private fun PreparingOverlay(
    track: Track,
    settings: GameSettings,
    prepLabel: String,
    onCancel: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.78f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            CircularProgressIndicator(
                color = Neon,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(20.dp))
            EyebrowLabel("Charting ${settings.keyCount}K")
            Spacer(Modifier.height(8.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "${track.artist} · ${settings.difficulty.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = prepLabel,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = NeonSoft,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("prep_cancel_button"),
            ) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun ReadyOverlay(
    settings: GameSettings,
    onStart: () -> Unit,
    onOpenControls: () -> Unit,
    onQuit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.68f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(borderColor = BorderStrong) {
            EyebrowLabel("Chart Ready")
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${settings.difficulty.label} · ${settings.keyCount} Touch Pads",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap the glowing pads at the bottom as tiles cross the hit line. Multi-finger chords are supported.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("ready_start_button"),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Start Run")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenControls,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Touch & Speed Settings")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onQuit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Back to Setlist")
            }
        }
    }
}

@Composable
private fun TutorialOverlay(
    step: TutorialStepId,
    keyCount: Int,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onOpenControls: () -> Unit,
) {
    val stepIndex = when (step) {
        TutorialStepId.PADS -> 1
        TutorialStepId.TIMING -> 2
        TutorialStepId.HOLD -> 3
        TutorialStepId.CHORD -> 4
    }
    val labels = padLabelsFor(keyCount)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.65f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(borderColor = Neon.copy(alpha = 0.5f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EyebrowLabel("Interactive Tutorial · Step $stepIndex of 4")
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("tutorial_skip_button"),
                ) {
                    Text("Skip", fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            when (step) {
                TutorialStepId.PADS -> {
                    Text("Meet Your ${keyCount}K Touch Pads", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tap the illuminated pads at the bottom of each lane with your thumbs or fingers:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    ) {
                        labels.forEachIndexed { idx, lbl ->
                            Surface(
                                color = Neon.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Neon.copy(alpha = 0.45f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text("L${idx + 1}", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = TextSecondary)
                                    Text(lbl, fontFamily = ChakraPetchFamily, fontWeight = FontWeight.Bold, color = NeonSoft)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("tutorial_continue_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Got it — Drop the first tile!")
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onOpenControls,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("Change Lane Count (3K–8K)")
                    }
                }
                TutorialStepId.TIMING -> {
                    Text("When to Tap", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tap Lane 1 right as the tile reaches the glowing hit line for MARVELOUS or PERFECT. Tapping early or late shows FAST/SLOW above the lane.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("tutorial_continue_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Resume & Tap It!")
                    }
                }
                TutorialStepId.HOLD -> {
                    Text("Long Tiles (Hold Notes)", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tap Lane 2 when the front head arrives — and KEEP YOUR FINGER HELD DOWN until the glowing ribbon tail passes the line.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("tutorial_continue_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Got it — Hold & Play!")
                    }
                }
                TutorialStepId.CHORD -> {
                    Text("Multi-Finger Chords", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Two tiles arrive together! Tap Lane 1 and Lane $keyCount at the exact same time with two fingers. Press Pause anytime to tune scroll speed or audio offset.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("tutorial_continue_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Finish the Tutorial!")
                    }
                }
            }
        }
    }
}

@Composable
private fun PausedOverlay(
    settings: GameSettings,
    onSettingsChange: (GameSettings) -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onOpenControls: () -> Unit,
    onQuit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.78f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(borderColor = BorderStrong) {
            EyebrowLabel("Paused")
            Spacer(Modifier.height(4.dp))
            Text("Quick Mid-Run Tuner", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Scroll Speed", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TextSecondary)
                Text("${settings.scrollSpeed} (${settings.approachMs()} ms)", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = NeonSoft)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = { onSettingsChange(settings.copy(scrollSpeed = (settings.scrollSpeed - 1).coerceIn(10, 40))) },
                    modifier = Modifier.size(48.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text("-1", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                }
                Slider(
                    value = settings.scrollSpeed.toFloat(),
                    onValueChange = { onSettingsChange(settings.copy(scrollSpeed = it.roundToInt().coerceIn(10, 40))) },
                    valueRange = 10f..40f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = Neon, activeTrackColor = Neon),
                )
                OutlinedButton(
                    onClick = { onSettingsChange(settings.copy(scrollSpeed = (settings.scrollSpeed + 1).coerceIn(10, 40))) },
                    modifier = Modifier.size(48.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text("+1", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Audio Offset", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TextSecondary)
                val sign = if (settings.audioOffsetMs > 0) "+" else ""
                Text("$sign${settings.audioOffsetMs} ms", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = GoldSoft)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = { onSettingsChange(settings.copy(audioOffsetMs = (settings.audioOffsetMs - 5).coerceIn(-250, 250))) },
                    modifier = Modifier.size(48.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text("-5", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                }
                Slider(
                    value = settings.audioOffsetMs.toFloat(),
                    onValueChange = { onSettingsChange(settings.copy(audioOffsetMs = it.roundToInt().coerceIn(-250, 250))) },
                    valueRange = -200f..200f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold),
                )
                OutlinedButton(
                    onClick = { onSettingsChange(settings.copy(audioOffsetMs = (settings.audioOffsetMs + 5).coerceIn(-250, 250))) },
                    modifier = Modifier.size(48.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text("+5", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Haptic Tap Feedback", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                Switch(
                    checked = settings.hapticFeedback,
                    onCheckedChange = { onSettingsChange(settings.copy(hapticFeedback = it)) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Slide Across Lanes", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                Switch(
                    checked = settings.slideAcrossLanes,
                    onCheckedChange = { onSettingsChange(settings.copy(slideAcrossLanes = it)) },
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val nextView = if (settings.highwayView == HighwayView.PERSPECTIVE) HighwayView.FLAT else HighwayView.PERSPECTIVE
                        onSettingsChange(settings.copy(highwayView = nextView))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(if (settings.highwayView == HighwayView.PERSPECTIVE) "3D Tilt" else "2D Flat", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenControls,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${settings.keyCount}K Setup", fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pause_resume_button"),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Resume")
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_restart_button"),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restart")
                }
                OutlinedButton(
                    onClick = onQuit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_quit_button"),
                ) {
                    Text("Quit")
                }
            }
        }
    }
}

@Composable
private fun FailedOverlay(
    settings: GameSettings,
    onRetry: () -> Unit,
    onEnableNoFailRetry: () -> Unit,
    onQuit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.84f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(borderColor = Danger.copy(alpha = 0.5f)) {
            EyebrowLabel("Groove Depleted", color = Danger)
            Spacer(Modifier.height(6.dp))
            Text("Stage Failed", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your groove gauge hit zero on ${settings.difficulty.label} (${settings.keyCount}K). Jump right back in or enable No-Fail.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("failed_retry_button"),
            ) {
                Text("Retry Stage")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onEnableNoFailRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Enable No-Fail (NF) & Retry")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onQuit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Back to Setlist")
            }
        }
    }
}

@Composable
private fun ErrorOverlay(
    errorMsg: String,
    onRetry: () -> Unit,
    onPlayOffline: () -> Unit,
    onQuit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.84f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(borderColor = Rose.copy(alpha = 0.5f)) {
            EyebrowLabel("Stream Unavailable", color = Rose)
            Spacer(Modifier.height(6.dp))
            Text("Couldn't Load Audio", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text(errorMsg, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onPlayOffline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("error_offline_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink),
            ) {
                Text("Play Offline Synth Track Instead")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Try Stream Again")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onQuit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Back to Setlist")
            }
        }
    }
}

@Composable
private fun ResultsOverlay(
    track: Track,
    settings: GameSettings,
    result: SessionResult,
    onPlayAgain: () -> Unit,
    onOpenControls: () -> Unit,
    onQuit: () -> Unit,
) {
    val grade = gradeFor(result.record.accuracy)
    val rank = levelFromXp(result.career.xp)
    val maxBin = max(1, result.histogram.maxOrNull() ?: 1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.86f))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassPanel(borderColor = grade.color.copy(alpha = 0.5f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(grade.color.copy(alpha = 0.16f))
                            .border(1.5.dp, grade.color.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = result.record.grade,
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            color = grade.color,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        EyebrowLabel("Run Complete")
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${grade.label} · ${settings.difficulty.label} · ${settings.keyCount}K · ★ %.2f".format(result.starRating),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = grade.color,
                        )
                    }
                }

                // Milestones
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (settings.mods.godMode) PillBadge("GOD Showcase", GoldSoft)
                    else if (settings.mods.autoPlay) PillBadge("Auto-Play", Rose)
                    if (result.record.allPerfect && !settings.mods.autoPlay && !settings.mods.godMode) PillBadge("ALL PERFECT", NeonSoft)
                    else if (result.record.fullCombo && !settings.mods.autoPlay && !settings.mods.godMode) PillBadge("FULL COMBO", Mint)
                    if (result.isBest) PillBadge("New ${settings.keyCount}K Best", GoldSoft)
                }

                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResultStatBox("Score", formatScore(result.record.score), Modifier.weight(1f))
                    ResultStatBox("Accuracy", formatAccuracy(result.record.accuracy), Modifier.weight(1f), grade.color)
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResultStatBox("Max Combo", "${result.record.maxCombo} / ${result.noteCount}", Modifier.weight(1f))
                    ResultStatBox("Unstable Rate", "%.1f UR".format(result.record.unstableRate), Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val sign = if (result.record.meanOffsetMs > 0) "+" else ""
                    ResultStatBox("Mean Offset", "$sign%.1f ms".format(result.record.meanOffsetMs), Modifier.weight(1f))
                    ResultStatBox("Tempo", "${result.bpm} BPM", Modifier.weight(1f))
                }

                // 6-Tier Judgement Breakdown
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Judge.entries.forEach { j ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = (result.record.counts[j] ?: 0).toString(),
                                fontFamily = ChakraPetchFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = j.color,
                            )
                            Text(
                                text = j.short,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 8.5.sp,
                                color = TextMuted,
                            )
                        }
                    }
                }

                // 15-Bin Timing Histogram
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.03f))
                        .padding(12.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Early", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = TextMuted)
                        Text("Hit Timing Distribution", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = TextSecondary)
                        Text("Late", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = TextMuted)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        result.histogram.forEachIndexed { idx, cnt ->
                            val dist = abs(idx - 7)
                            val barColor = when {
                                cnt == 0 -> Color.White.copy(alpha = 0.08f)
                                dist <= 1 -> Neon
                                dist <= 3 -> Mint
                                else -> Gold
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight((cnt.toFloat() / maxBin).coerceIn(0.1f, 1f))
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(barColor),
                            )
                        }
                    }
                }

                // Career XP & Rank Bar
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.03f))
                        .padding(12.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "Lv.${rank.level} ${rank.title}",
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = rank.accent,
                            fontSize = 13.sp,
                        )
                        Text(
                            text = "+${result.xpEarned} XP",
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonSoft,
                            fontSize = 11.sp,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { rank.progress01 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = Neon,
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("results_replay_button"),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Play Again")
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenControls,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Settings")
                    }
                    OutlinedButton(
                        onClick = onQuit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("results_back_button"),
                    ) {
                        Text("Back to Setlist")
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatBox(label: String, value: String, modifier: Modifier = Modifier, accent: Color = Color.White) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label.uppercase(),
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            color = TextMuted,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = ChakraPetchFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun mapPhysicalKeyToLane(key: Key, keyCount: Int): Int? {
    val bank = when (keyCount) {
        3 -> listOf(Key.F, Key.Spacebar, Key.J)
        4 -> listOf(Key.D, Key.F, Key.J, Key.K)
        5 -> listOf(Key.D, Key.F, Key.Spacebar, Key.J, Key.K)
        6 -> listOf(Key.S, Key.D, Key.F, Key.J, Key.K, Key.L)
        7 -> listOf(Key.S, Key.D, Key.F, Key.Spacebar, Key.J, Key.K, Key.L)
        else -> listOf(Key.A, Key.S, Key.D, Key.F, Key.J, Key.K, Key.L, Key.Semicolon)
    }
    val idx = bank.indexOf(key)
    if (idx >= 0) return idx
    if (keyCount == 4) {
        return when (key) {
            Key.DirectionLeft -> 0
            Key.DirectionDown -> 1
            Key.DirectionUp -> 2
            Key.DirectionRight -> 3
            else -> null
        }
    }
    return null
}
