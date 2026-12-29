package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class Difficulty(
    val id: String,
    val label: String,
    val gameKey: String,
    val stars: String,
    val blurb: String,
    val accent: Color,
) {
    BEGINNER("beginner", "Beginner", "BG", "★ 1.5", "Relaxed spacing on main beats. Effortless warm-up.", Color(0xFF9DF1FF)),
    EASY("easy", "Easy", "EZ", "★ 2.6", "Wide gaps and gentle sustains to lock in your rhythm.", Color(0xFF7EF0B0)),
    NORMAL("normal", "Normal", "NM", "★ 4.1", "Balanced streams, clean chords and piano holds.", Color(0xFF3FE0FF)),
    HARD("hard", "Hard", "HD", "★ 5.8", "16th bursts, rolling staircases and stacked chords.", Color(0xFFFFC978)),
    INSANE("insane", "Overdrive", "IN", "★ 7.9", "Full-speed trills, chordjacks and polyphonic sustains.", Color(0xFFFF5FD2));

    companion object {
        fun fromId(id: String?): Difficulty = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class ChartStyle(val id: String, val label: String, val short: String, val blurb: String) {
    BALANCED("balanced", "Balanced", "BAL", "Natural mix of streams, accents, chords and holds."),
    STREAM("stream", "Stream Flow", "STM", "Rolling staircases, trills and clean single-note speed."),
    CHORDJACK("chordjack", "Chordjack", "CHJ", "Dense multi-key chords, hand jumps and bursts."),
    LN("ln", "Piano Sustain", "LN", "Expressive long notes and polyphonic hold control."),
    CHAOS("chaos", "Syncopated Tech", "TCH", "Cross-lane leaps and off-beat syncopation.");

    companion object {
        fun fromId(id: String?): ChartStyle = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class SpeedMod(val id: String) {
    NORMAL("normal"),
    HT("ht"),
    DT("dt");

    companion object {
        fun fromId(id: String?): SpeedMod = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class NoteSkin(val id: String, val label: String) {
    BARS("bars", "Neon bars"),
    PIANO("piano", "Piano tiles"),
    GEMS("gems", "Crystal gems"),
    ORBS("orbs", "Cyber orbs");

    companion object {
        fun fromId(id: String?): NoteSkin = entries.firstOrNull { it.id == id } ?: BARS
    }
}

enum class LaneColorTheme(val id: String, val label: String) {
    CYBER("cyber", "Cyan & gold"),
    SAKURA("sakura", "Sakura"),
    PIANO("piano", "Ivory"),
    EMERALD("emerald", "Mint & amber"),
    PRISM("prism", "Prism");

    companion object {
        fun fromId(id: String?): LaneColorTheme = entries.firstOrNull { it.id == id } ?: CYBER
    }
}

enum class HighwayView(val id: String, val label: String) {
    PERSPECTIVE("perspective", "3D tilt slab"),
    FLAT("flat", "2D flat");

    companion object {
        fun fromId(id: String?): HighwayView = entries.firstOrNull { it.id == id } ?: PERSPECTIVE
    }
}

enum class HitSoundPack(val id: String, val label: String) {
    CRYSTAL("crystal", "Crystal"),
    PIANO("piano", "Harmonic piano"),
    MECH("mech", "Mech switch"),
    TAIKO("taiko", "Arcade drum"),
    SOFT("soft", "Soft perc"),
    MUTE("mute", "Muted");

    companion object {
        fun fromId(id: String?): HitSoundPack = entries.firstOrNull { it.id == id } ?: CRYSTAL
    }
}

enum class VibeKey(
    val id: String,
    @DrawableRes val imageRes: Int,
    val label: String,
    val subtitle: String,
    val blurb: String,
    val accent: Color,
    val secondary: Color,
) {
    NEON("neon", R.drawable.scene_neon, "Neon Rooftop", "Sector 01", "Rain-slick concrete and a skyline humming at 140 BPM.", Color(0xFF3FE0FF), Color(0xFFFFC978)),
    SAKURA("sakura", R.drawable.scene_sakura, "Sakura Lane", "Sector 02", "Drifting petals, paper lanterns and a torii in dusk mist.", Color(0xFFFF7AD9), Color(0xFFC49BFF)),
    SUNSET("sunset", R.drawable.scene_sunset, "Golden Rooftop", "Sector 03", "Summer clouds and the last train home.", Color(0xFFFFC978), Color(0xFFFF7E6B)),
    ALLEY("alley", R.drawable.scene_alley, "Arcade Alley", "Sector 04", "Glowing rhythm cabinets and neon puddles in deep shadow.", Color(0xFFFF5FD2), Color(0xFF3FE0FF)),
    SHRINE("shrine", R.drawable.scene_shrine, "Aurora Shrine", "Sector 05", "Spirit lanterns and an aurora-lit midnight torii.", Color(0xFF5CF2D6), Color(0xFFFF6B6B)),
    STAGE("stage", R.drawable.scene_stage, "Starlight Stage", "Sector 06", "A glass concert deck above the clouds with prism lasers.", Color(0xFF7EA8FF), Color(0xFFFFE4BD)),
    SHIBUYA("shibuya", R.drawable.scene_shibuya, "Shibuya Skyline", "Sector 07", "A hundred billboards bleeding colour into the rain.", Color(0xFFFF5F87), Color(0xFF3FE0FF)),
    SNOW("snow", R.drawable.scene_snow, "Snow Lantern Village", "Sector 08", "Blue-hour snowfall and warm windows along the shrine path.", Color(0xFFA8DCFF), Color(0xFFFFC978)),
    COSMOS("cosmos", R.drawable.scene_cosmos, "Nebula Drift", "Sector 09", "Ringed planets, crystal islands and violet star clouds.", Color(0xFFC49BFF), Color(0xFF5CF2D6)),
    OCEAN("ocean", R.drawable.scene_ocean, "Coastal Dusk", "Sector 10", "Lanterns on the tide and a skyline in golden haze.", Color(0xFFFFB37A), Color(0xFF3FE0FF));

    companion object {
        fun fromId(id: String?): VibeKey = entries.firstOrNull { it.id == id } ?: NEON
    }
}

enum class CrateId(val id: String, val label: String, val short: String, val icon: String, val accent: Color) {
    ALL("all", "All", "All", "◈", Color(0xFF3FE0FF)),
    XQC("xqc", "xQc & Streamer", "xQc", "⚡", Color(0xFF3FE0FF)),
    ANIME("anime", "Anime Anthems", "Anime", "✿", Color(0xFFFF7AD9)),
    RHYTHM("rhythm", "Rhythm Core", "Rhythm", "✦", Color(0xFFC49BFF)),
    PIANO("piano", "Piano Virtuoso", "Piano", "♪", Color(0xFFFFE4BD)),
    PHONK("phonk", "Drift Phonk", "Phonk", "◢", Color(0xFFFF5FD2)),
    ELECTRONIC("electronic", "Synth & DnB", "Electronic", "◉", Color(0xFF5CF2D6)),
    CHILL("chill", "Lo-Fi & City Pop", "Chill", "☾", Color(0xFFFFC978)),
    GLOBAL("global", "Global & Rock", "Global", "★", Color(0xFF7EA8FF));

    companion object {
        fun fromId(id: String?): CrateId = entries.firstOrNull { it.id == id } ?: ALL
    }
}

enum class SynthStyle(val id: String) {
    CYBER("cyber"),
    PIANO("piano"),
    PHONK("phonk"),
    SAKURA("sakura"),
    BOSS("boss"),
    CHILL("chill"),
}

data class SynthPreset(
    val id: String,
    val title: String,
    val artist: String,
    val bpm: Int,
    val durationMs: Int,
    val rootMidi: Int,
    val scale: List<Int>,
    val progression: List<List<Int>>,
    val melodySeed: Long,
    val style: SynthStyle,
    val vibe: VibeKey,
    val crate: CrateId,
    val genre: String,
    val badge: String? = null,
)

enum class PlaybackKind {
    SYNTH,
    AUDIO_STREAM,
    LOCAL_URI,
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val artUrl: String = "",
    val playbackKind: PlaybackKind,
    val audioUrl: String? = null,
    val localUri: String? = null,
    val synthPresetId: String? = null,
    val vibe: VibeKey = VibeKey.NEON,
    val crate: CrateId = CrateId.RHYTHM,
    val genre: String = "",
    val badge: String? = null,
    val durationMs: Int = 120_000,
    val bpmHint: Int = 128,
    val isOfflineReady: Boolean = playbackKind != PlaybackKind.AUDIO_STREAM,
)

enum class Judge(
    val label: String,
    val short: String,
    val color: Color,
    val points: Int,
    val weight: Double,
    val hpDelta: Double,
) {
    MARVELOUS("MARVELOUS", "MARV", Color(0xFFE0FBFF), 320, 1.0, 2.4),
    PERFECT("PERFECT", "PERF", Color(0xFF3FE0FF), 300, 1.0, 1.8),
    GREAT("GREAT", "GRT", Color(0xFF7EF0B0), 200, 0.8, 0.8),
    GOOD("GOOD", "GOOD", Color(0xFFFFE4BD), 100, 0.5, -1.5),
    BAD("BAD", "BAD", Color(0xFFFF9F68), 50, 0.2, -5.5),
    MISS("MISS", "MISS", Color(0xFFFF5F87), 0, 0.0, -11.0),
}

data class GradeInfo(
    val grade: String,
    val label: String,
    val color: Color,
)

fun gradeFor(accuracy: Double): GradeInfo = when {
    accuracy >= 99.6 -> GradeInfo("SSS", "Transcendent", Color(0xFFE0FBFF))
    accuracy >= 98.5 -> GradeInfo("SS", "Flawless", Color(0xFFFFE4BD))
    accuracy >= 95.0 -> GradeInfo("S", "Superb", Color(0xFFFFC978))
    accuracy >= 90.0 -> GradeInfo("A", "Excellent", Color(0xFF9DF1FF))
    accuracy >= 80.0 -> GradeInfo("B", "Solid Groove", Color(0xFF3FE0FF))
    accuracy >= 70.0 -> GradeInfo("C", "Locked In", Color(0xFFB9C6D8))
    else -> GradeInfo("D", "Keep Practising", Color(0xFFFF8FA8))
}

data class GameplayMods(
    val noFail: Boolean = false,
    val easyWindows: Boolean = false,
    val hardRock: Boolean = false,
    val speed: SpeedMod = SpeedMod.NORMAL,
    val mirror: Boolean = false,
    val random: Boolean = false,
    val hidden: Boolean = false,
    val autoPlay: Boolean = false,
    val godMode: Boolean = false,
) {
    val activeCount: Int
        get() = listOf(noFail, easyWindows, hardRock, mirror, random, hidden, autoPlay, godMode).count { it } +
            if (speed != SpeedMod.NORMAL) 1 else 0

    fun playbackRate(): Float = when (speed) {
        SpeedMod.DT -> 1.25f
        SpeedMod.HT -> 0.75f
        SpeedMod.NORMAL -> 1.0f
    }

    fun scoreMultiplier(): Double {
        if (autoPlay || godMode) return 0.0
        var mult = 1.0
        if (noFail) mult *= 0.5
        if (easyWindows) mult *= 0.82
        if (hardRock) mult *= 1.12
        if (speed == SpeedMod.DT) mult *= 1.2
        if (speed == SpeedMod.HT) mult *= 0.72
        if (hidden) mult *= 1.08
        return kotlin.math.round(mult * 100.0) / 100.0
    }

    fun badges(): List<ModBadge> = buildList {
        if (godMode) add(ModBadge("GOD", "God Mode (Unranked)", Color(0xFFFFE4BD)))
        if (autoPlay) add(ModBadge("AT", "Auto-Play", Color(0xFFFF7AD9)))
        if (noFail) add(ModBadge("NF", "No-Fail", Color(0xFF94A3B8)))
        if (easyWindows) add(ModBadge("EZ", "Wide Timing", Color(0xFF7EF0B0)))
        if (hardRock) add(ModBadge("HR", "Strict Timing", Color(0xFFFF6B6B)))
        if (speed == SpeedMod.DT) add(ModBadge("DT", "1.25x Rush", Color(0xFFFFC978)))
        if (speed == SpeedMod.HT) add(ModBadge("HT", "0.75x Chill", Color(0xFF7EA8FF)))
        if (mirror) add(ModBadge("MR", "Mirror Lanes", Color(0xFF3FE0FF)))
        if (random) add(ModBadge("RD", "Randomize Lanes", Color(0xFFC49BFF)))
        if (hidden) add(ModBadge("HD", "Fade-Out Notes", Color(0xFFFFE4BD)))
    }
}

data class ModBadge(val code: String, val label: String, val color: Color)

data class GameSettings(
    val keyCount: Int = 4,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val chartStyle: ChartStyle = ChartStyle.BALANCED,
    val mods: GameplayMods = GameplayMods(),
    val scrollSpeed: Int = 22,
    val highwayView: HighwayView = HighwayView.PERSPECTIVE,
    val upscroll: Boolean = false,
    val noteSkin: NoteSkin = NoteSkin.BARS,
    val laneColorTheme: LaneColorTheme = LaneColorTheme.CYBER,
    val audioOffsetMs: Int = 0,
    val bgDim: Int = 60,
    val sceneOverride: String = "auto", // "auto" or VibeKey.id
    val hitSoundPack: HitSoundPack = HitSoundPack.CRYSTAL,
    val masterVolume: Int = 85,
    val hitSoundVolume: Int = 65,
    val showTimingBar: Boolean = true,
    val showFastSlow: Boolean = true,
    val showParticles: Boolean = true,
    val showPadLabels: Boolean = true,
    val hapticFeedback: Boolean = true,
    val slideAcrossLanes: Boolean = false,
) {
    fun approachMs(): Int {
        val clamped = scrollSpeed.coerceIn(10, 40)
        return kotlin.math.round(18200.0 / (clamped - 1.8)).toInt()
    }
}

data class BestRecord(
    val score: Int,
    val accuracy: Double,
    val grade: String,
    val maxCombo: Int,
    val noteCount: Int,
    val counts: Map<Judge, Int>,
    val difficulty: Difficulty,
    val keyCount: Int,
    val unstableRate: Double = 0.0,
    val meanOffsetMs: Double = 0.0,
    val fullCombo: Boolean = false,
    val allPerfect: Boolean = false,
    val modsSummary: String? = null,
    val date: Long = System.currentTimeMillis(),
)

data class HistoryEntry(
    val id: String,
    val trackId: String,
    val trackTitle: String,
    val trackArtist: String,
    val record: BestRecord,
    val xpEarned: Int,
)

data class CareerProfile(
    val xp: Int = 0,
    val totalRuns: Int = 0,
    val totalNotesHit: Int = 0,
    val bestComboEver: Int = 0,
    val bestAccuracyEver: Double = 0.0,
    val fullCombos: Int = 0,
    val history: List<HistoryEntry> = emptyList(),
)

data class RankMeta(
    val level: Int,
    val title: String,
    val progress01: Float,
    val currentIntoLevel: Int,
    val neededForNext: Int,
    val accent: Color,
)

fun levelFromXp(xp: Int): RankMeta {
    var level = 1
    var rem = xp.coerceAtLeast(0)
    var need = 400
    while (rem >= need && level < 99) {
        rem -= need
        level++
        need = (400 + (level - 1) * 180)
    }
    val (title, accent) = when {
        level >= 30 -> "Gana Grandmaster" to Color(0xFFFF5FD2)
        level >= 20 -> "8-Key Virtuoso" to Color(0xFFFFE4BD)
        level >= 14 -> "Chord Alchemist" to Color(0xFFFFC978)
        level >= 9 -> "Neon Pulseweaver" to Color(0xFF5CF2D6)
        level >= 5 -> "Midnight Striker" to Color(0xFF3FE0FF)
        level >= 2 -> "Arcade Regular" to Color(0xFF9DF1FF)
        else -> "Rookie Tapper" to Color(0xFFCBD5E1)
    }
    return RankMeta(
        level = level,
        title = title,
        progress01 = (rem.toFloat() / need.coerceAtLeast(1)).coerceIn(0f, 1f),
        currentIntoLevel = rem,
        neededForNext = need,
        accent = accent,
    )
}

data class LeaderboardEntry(
    val id: String,
    val playerId: String,
    val playerName: String,
    val trackId: String,
    val trackTitle: String,
    val trackArtist: String,
    val keyCount: Int,
    val difficulty: Difficulty,
    val score: Int,
    val accuracy: Double,
    val grade: String,
    val maxCombo: Int,
    val noteCount: Int,
    val unstableRate: Double = 0.0,
    val modsSummary: String? = null,
    val date: Long = System.currentTimeMillis(),
)

data class PlayerProfile(
    val id: String,
    val name: String,
)

fun bestKey(trackId: String, keyCount: Int, difficulty: Difficulty): String =
    "$trackId:${keyCount}k:${difficulty.id}"

fun formatTimeMs(ms: Int): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "$m:${s.toString().padStart(2, '0')}"
}

fun formatScore(score: Int): String = "%,d".format(java.util.Locale.US, score)

fun formatAccuracy(acc: Double): String = "%.2f%%".format(java.util.Locale.US, acc)
