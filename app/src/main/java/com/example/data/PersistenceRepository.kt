package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BestRecord
import com.example.model.CareerProfile
import com.example.model.ChartStyle
import com.example.model.Difficulty
import com.example.model.GameSettings
import com.example.model.GameplayMods
import com.example.model.HighwayView
import com.example.model.HitSoundPack
import com.example.model.HistoryEntry
import com.example.model.Judge
import com.example.model.LaneColorTheme
import com.example.model.LeaderboardEntry
import com.example.model.NoteSkin
import com.example.model.PlayerProfile
import com.example.model.SpeedMod
import com.example.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

private val Context.ganaDataStore by preferencesDataStore(name = "gana_mania_prefs")

class PersistenceRepository(private val context: Context) {

    private object Keys {
        val SETTINGS = stringPreferencesKey("settings_json")
        val BESTS = stringPreferencesKey("bests_json")
        val CAREER = stringPreferencesKey("career_json")
        val FAVORITES = stringPreferencesKey("favorites_json")
        val LEADERBOARD = stringPreferencesKey("leaderboard_json")
        val PROFILE = stringPreferencesKey("profile_json")
    }

    val settingsFlow: Flow<GameSettings> = context.ganaDataStore.data.map { prefs ->
        decodeSettings(prefs[Keys.SETTINGS])
    }

    val bestsFlow: Flow<Map<String, BestRecord>> = context.ganaDataStore.data.map { prefs ->
        decodeBests(prefs[Keys.BESTS])
    }

    val careerFlow: Flow<CareerProfile> = context.ganaDataStore.data.map { prefs ->
        decodeCareer(prefs[Keys.CAREER])
    }

    val favoritesFlow: Flow<Set<String>> = context.ganaDataStore.data.map { prefs ->
        decodeFavorites(prefs[Keys.FAVORITES])
    }

    val leaderboardFlow: Flow<List<LeaderboardEntry>> = context.ganaDataStore.data.map { prefs ->
        decodeLeaderboard(prefs[Keys.LEADERBOARD])
    }

    val profileFlow: Flow<PlayerProfile> = context.ganaDataStore.data.map { prefs ->
        decodeProfile(prefs[Keys.PROFILE])
    }

    suspend fun saveSettings(settings: GameSettings) {
        context.ganaDataStore.edit { it[Keys.SETTINGS] = encodeSettings(settings) }
    }

    suspend fun saveProfile(profile: PlayerProfile) {
        context.ganaDataStore.edit { it[Keys.PROFILE] = encodeProfile(profile) }
    }

    suspend fun toggleFavorite(trackId: String) {
        context.ganaDataStore.edit { prefs ->
            val current = decodeFavorites(prefs[Keys.FAVORITES]).toMutableSet()
            if (!current.add(trackId)) current.remove(trackId)
            val arr = JSONArray().apply { current.forEach(::put) }
            prefs[Keys.FAVORITES] = arr.toString()
        }
    }

    suspend fun recordRun(
        track: Track,
        record: BestRecord,
        profile: PlayerProfile,
        isShowcase: Boolean,
    ): Pair<CareerProfile, Int> {
        var outCareer = CareerProfile()
        var xpEarned = 0
        var isNewBest = false

        context.ganaDataStore.edit { prefs ->
            // 1. Personal Best
            if (!isShowcase) {
                val bests = decodeBests(prefs[Keys.BESTS]).toMutableMap()
                val key = com.example.model.bestKey(track.id, record.keyCount, record.difficulty)
                val prev = bests[key]
                isNewBest = prev == null ||
                    record.score > prev.score ||
                    (record.score == prev.score && record.accuracy > prev.accuracy)
                if (isNewBest) {
                    bests[key] = record
                    prefs[Keys.BESTS] = encodeBests(bests)
                }
            }

            // 2. Career Progression
            val currentCareer = decodeCareer(prefs[Keys.CAREER])
            if (isShowcase) {
                outCareer = currentCareer
            } else {
                val hits = record.counts.entries.filter { it.key != Judge.MISS }.sumOf { it.value }
                val diffMult = when (record.difficulty) {
                    Difficulty.INSANE -> 1.7
                    Difficulty.HARD -> 1.35
                    Difficulty.NORMAL -> 1.1
                    Difficulty.EASY -> 0.9
                    Difficulty.BEGINNER -> 0.75
                }
                val keyBonus = 1.0 + (record.keyCount - 4) * 0.08
                val accBonus = max(0.4, record.accuracy / 100.0)
                val fcBonus = if (record.fullCombo) 120.0 else 0.0
                xpEarned = max(25, ((hits * 1.4 + record.maxCombo * 0.9) * diffMult * keyBonus * accBonus + fcBonus).roundToInt())

                val entry = HistoryEntry(
                    id = "${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(5)}",
                    trackId = track.id,
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    record = record,
                    xpEarned = xpEarned,
                )
                val nextCareer = CareerProfile(
                    xp = currentCareer.xp + xpEarned,
                    totalRuns = currentCareer.totalRuns + 1,
                    totalNotesHit = currentCareer.totalNotesHit + hits,
                    bestComboEver = maxOf(currentCareer.bestComboEver, record.maxCombo),
                    bestAccuracyEver = maxOf(currentCareer.bestAccuracyEver, record.accuracy),
                    fullCombos = currentCareer.fullCombos + if (record.fullCombo) 1 else 0,
                    history = (listOf(entry) + currentCareer.history).take(30),
                )
                prefs[Keys.CAREER] = encodeCareer(nextCareer)
                outCareer = nextCareer
            }

            // 3. Leaderboard
            if (!isShowcase) {
                val entries = decodeLeaderboard(prefs[Keys.LEADERBOARD]).toMutableList()
                entries.add(
                    0,
                    LeaderboardEntry(
                        id = "${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(5)}",
                        playerId = profile.id,
                        playerName = profile.name,
                        trackId = track.id,
                        trackTitle = track.title,
                        trackArtist = track.artist,
                        keyCount = record.keyCount,
                        difficulty = record.difficulty,
                        score = record.score,
                        accuracy = record.accuracy,
                        grade = record.grade,
                        maxCombo = record.maxCombo,
                        noteCount = record.noteCount,
                        unstableRate = record.unstableRate,
                        modsSummary = record.modsSummary,
                        date = record.date,
                    ),
                )
                prefs[Keys.LEADERBOARD] = encodeLeaderboard(entries.take(400))
            }
        }

        return outCareer to xpEarned
    }

    suspend fun isCurrentBest(trackId: String, keyCount: Int, difficulty: Difficulty, score: Int, accuracy: Double): Boolean {
        val prefs = context.ganaDataStore.data.first()
        val prev = decodeBests(prefs[Keys.BESTS])[com.example.model.bestKey(trackId, keyCount, difficulty)]
        return prev == null || score > prev.score || (score == prev.score && accuracy > prev.accuracy)
    }

    suspend fun clearLeaderboard() {
        context.ganaDataStore.edit { it[Keys.LEADERBOARD] = "[]" }
    }

    suspend fun exportLeaderboardJson(): String {
        val entries = leaderboardFlow.first()
        val root = JSONObject().apply {
            put("app", "gana-mania")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("entries", JSONArray(encodeLeaderboard(entries)))
        }
        return root.toString(2)
    }

    suspend fun importLeaderboardJson(rawJson: String): Result<Int> = runCatching {
        val trimmed = rawJson.trim()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).getJSONArray("entries")
        }
        val imported = decodeLeaderboard(arr.toString())
        var finalCount = 0
        context.ganaDataStore.edit { prefs ->
            val current = decodeLeaderboard(prefs[Keys.LEADERBOARD])
            val seen = HashSet<String>()
            val merged = (imported + current).filter { seen.add(it.id) }
                .sortedByDescending { it.score }
                .take(400)
            finalCount = merged.size
            prefs[Keys.LEADERBOARD] = encodeLeaderboard(merged)
        }
        finalCount
    }

    // --- Serialization helpers ---

    private fun encodeSettings(s: GameSettings): String = JSONObject().apply {
        put("keyCount", s.keyCount)
        put("difficulty", s.difficulty.id)
        put("chartStyle", s.chartStyle.id)
        put("scrollSpeed", s.scrollSpeed)
        put("highwayView", s.highwayView.id)
        put("upscroll", s.upscroll)
        put("noteSkin", s.noteSkin.id)
        put("laneColorTheme", s.laneColorTheme.id)
        put("audioOffsetMs", s.audioOffsetMs)
        put("bgDim", s.bgDim)
        put("sceneOverride", s.sceneOverride)
        put("hitSoundPack", s.hitSoundPack.id)
        put("masterVolume", s.masterVolume)
        put("hitSoundVolume", s.hitSoundVolume)
        put("showTimingBar", s.showTimingBar)
        put("showFastSlow", s.showFastSlow)
        put("showParticles", s.showParticles)
        put("showPadLabels", s.showPadLabels)
        put("hapticFeedback", s.hapticFeedback)
        put("slideAcrossLanes", s.slideAcrossLanes)
        put("mods", JSONObject().apply {
            put("noFail", s.mods.noFail)
            put("easyWindows", s.mods.easyWindows)
            put("hardRock", s.mods.hardRock)
            put("speed", s.mods.speed.id)
            put("mirror", s.mods.mirror)
            put("random", s.mods.random)
            put("hidden", s.mods.hidden)
            put("autoPlay", s.mods.autoPlay)
            put("godMode", s.mods.godMode)
        })
    }.toString()

    private fun decodeSettings(raw: String?): GameSettings {
        if (raw.isNullOrBlank()) return GameSettings()
        return runCatching {
            val o = JSONObject(raw)
            val mo = o.optJSONObject("mods")
            val mods = if (mo != null) {
                GameplayMods(
                    noFail = mo.optBoolean("noFail", false),
                    easyWindows = mo.optBoolean("easyWindows", false),
                    hardRock = mo.optBoolean("hardRock", false),
                    speed = SpeedMod.fromId(mo.optString("speed")),
                    mirror = mo.optBoolean("mirror", false),
                    random = mo.optBoolean("random", false),
                    hidden = mo.optBoolean("hidden", false),
                    autoPlay = mo.optBoolean("autoPlay", false),
                    godMode = mo.optBoolean("godMode", false),
                )
            } else GameplayMods()
            GameSettings(
                keyCount = o.optInt("keyCount", 4).coerceIn(3, 8),
                difficulty = Difficulty.fromId(o.optString("difficulty")),
                chartStyle = ChartStyle.fromId(o.optString("chartStyle")),
                mods = mods,
                scrollSpeed = o.optInt("scrollSpeed", 22).coerceIn(10, 40),
                highwayView = HighwayView.fromId(o.optString("highwayView")),
                upscroll = o.optBoolean("upscroll", false),
                noteSkin = NoteSkin.fromId(o.optString("noteSkin")),
                laneColorTheme = LaneColorTheme.fromId(o.optString("laneColorTheme")),
                audioOffsetMs = o.optInt("audioOffsetMs", 0).coerceIn(-250, 250),
                bgDim = o.optInt("bgDim", 60).coerceIn(20, 95),
                sceneOverride = o.optString("sceneOverride", "auto"),
                hitSoundPack = HitSoundPack.fromId(o.optString("hitSoundPack")),
                masterVolume = o.optInt("masterVolume", 85).coerceIn(0, 100),
                hitSoundVolume = o.optInt("hitSoundVolume", 65).coerceIn(0, 100),
                showTimingBar = o.optBoolean("showTimingBar", true),
                showFastSlow = o.optBoolean("showFastSlow", true),
                showParticles = o.optBoolean("showParticles", true),
                showPadLabels = o.optBoolean("showPadLabels", true),
                hapticFeedback = o.optBoolean("hapticFeedback", true),
                slideAcrossLanes = o.optBoolean("slideAcrossLanes", false),
            )
        }.getOrDefault(GameSettings())
    }

    private fun recordToJson(r: BestRecord): JSONObject = JSONObject().apply {
        put("score", r.score)
        put("accuracy", r.accuracy)
        put("grade", r.grade)
        put("maxCombo", r.maxCombo)
        put("noteCount", r.noteCount)
        put("difficulty", r.difficulty.id)
        put("keyCount", r.keyCount)
        put("unstableRate", r.unstableRate)
        put("meanOffsetMs", r.meanOffsetMs)
        put("fullCombo", r.fullCombo)
        put("allPerfect", r.allPerfect)
        put("modsSummary", r.modsSummary ?: "")
        put("date", r.date)
        put("counts", JSONObject().apply {
            Judge.entries.forEach { put(it.name, r.counts[it] ?: 0) }
        })
    }

    private fun jsonToRecord(o: JSONObject): BestRecord {
        val co = o.optJSONObject("counts")
        val counts = Judge.entries.associateWith { co?.optInt(it.name, 0) ?: 0 }
        return BestRecord(
            score = o.optInt("score", 0),
            accuracy = o.optDouble("accuracy", 0.0),
            grade = o.optString("grade", "C"),
            maxCombo = o.optInt("maxCombo", 0),
            noteCount = o.optInt("noteCount", 0),
            counts = counts,
            difficulty = Difficulty.fromId(o.optString("difficulty")),
            keyCount = o.optInt("keyCount", 4),
            unstableRate = o.optDouble("unstableRate", 0.0),
            meanOffsetMs = o.optDouble("meanOffsetMs", 0.0),
            fullCombo = o.optBoolean("fullCombo", false),
            allPerfect = o.optBoolean("allPerfect", false),
            modsSummary = o.optString("modsSummary").ifBlank { null },
            date = o.optLong("date", 0L),
        )
    }

    private fun encodeBests(map: Map<String, BestRecord>): String = JSONObject().apply {
        map.forEach { (k, v) -> put(k, recordToJson(v)) }
    }.toString()

    private fun decodeBests(raw: String?): Map<String, BestRecord> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            buildMap {
                val keys = o.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, jsonToRecord(o.getJSONObject(k)))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeCareer(c: CareerProfile): String = JSONObject().apply {
        put("xp", c.xp)
        put("totalRuns", c.totalRuns)
        put("totalNotesHit", c.totalNotesHit)
        put("bestComboEver", c.bestComboEver)
        put("bestAccuracyEver", c.bestAccuracyEver)
        put("fullCombos", c.fullCombos)
        put("history", JSONArray().apply {
            c.history.forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("trackId", h.trackId)
                    put("trackTitle", h.trackTitle)
                    put("trackArtist", h.trackArtist)
                    put("xpEarned", h.xpEarned)
                    put("record", recordToJson(h.record))
                })
            }
        })
    }.toString()

    private fun decodeCareer(raw: String?): CareerProfile {
        if (raw.isNullOrBlank()) return CareerProfile()
        return runCatching {
            val o = JSONObject(raw)
            val histArr = o.optJSONArray("history") ?: JSONArray()
            val hist = buildList {
                for (i in 0 until histArr.length()) {
                    val h = histArr.getJSONObject(i)
                    add(
                        HistoryEntry(
                            id = h.optString("id"),
                            trackId = h.optString("trackId"),
                            trackTitle = h.optString("trackTitle"),
                            trackArtist = h.optString("trackArtist"),
                            record = jsonToRecord(h.getJSONObject("record")),
                            xpEarned = h.optInt("xpEarned", 0),
                        )
                    )
                }
            }
            CareerProfile(
                xp = o.optInt("xp", 0),
                totalRuns = o.optInt("totalRuns", 0),
                totalNotesHit = o.optInt("totalNotesHit", 0),
                bestComboEver = o.optInt("bestComboEver", 0),
                bestAccuracyEver = o.optDouble("bestAccuracyEver", 0.0),
                fullCombos = o.optInt("fullCombos", 0),
                history = hist.take(30),
            )
        }.getOrDefault(CareerProfile())
    }

    private fun decodeFavorites(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(emptySet())
    }

    private fun encodeLeaderboard(entries: List<LeaderboardEntry>): String = JSONArray().apply {
        entries.forEach { e ->
            put(JSONObject().apply {
                put("id", e.id)
                put("playerId", e.playerId)
                put("playerName", e.playerName)
                put("trackId", e.trackId)
                put("trackTitle", e.trackTitle)
                put("trackArtist", e.trackArtist)
                put("keyCount", e.keyCount)
                put("difficulty", e.difficulty.id)
                put("score", e.score)
                put("accuracy", e.accuracy)
                put("grade", e.grade)
                put("maxCombo", e.maxCombo)
                put("noteCount", e.noteCount)
                put("unstableRate", e.unstableRate)
                put("modsSummary", e.modsSummary ?: "")
                put("date", e.date)
            })
        }
    }.toString()

    private fun decodeLeaderboard(raw: String?): List<LeaderboardEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val e = arr.getJSONObject(i)
                    val id = e.optString("id")
                    if (id.isNotBlank()) {
                        add(
                            LeaderboardEntry(
                                id = id,
                                playerId = e.optString("playerId", "guest-local"),
                                playerName = e.optString("playerName", "Guest Tapper"),
                                trackId = e.optString("trackId"),
                                trackTitle = e.optString("trackTitle"),
                                trackArtist = e.optString("trackArtist"),
                                keyCount = e.optInt("keyCount", 4),
                                difficulty = Difficulty.fromId(e.optString("difficulty")),
                                score = e.optInt("score", 0),
                                accuracy = e.optDouble("accuracy", 0.0),
                                grade = e.optString("grade", "C"),
                                maxCombo = e.optInt("maxCombo", 0),
                                noteCount = e.optInt("noteCount", 0),
                                unstableRate = e.optDouble("unstableRate", 0.0),
                                modsSummary = e.optString("modsSummary").ifBlank { null },
                                date = e.optLong("date", 0L),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeProfile(p: PlayerProfile): String = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
    }.toString()

    private fun decodeProfile(raw: String?): PlayerProfile {
        if (raw.isNullOrBlank()) return PlayerProfile(id = "guest-local", name = "Mobile Tapper")
        return runCatching {
            val o = JSONObject(raw)
            PlayerProfile(
                id = o.optString("id", "guest-local").ifBlank { "guest-local" },
                name = o.optString("name", "Mobile Tapper").ifBlank { "Mobile Tapper" },
            )
        }.getOrDefault(PlayerProfile(id = "guest-local", name = "Mobile Tapper"))
    }
}

data class RankedEntry(
    val rank: Int,
    val entry: LeaderboardEntry,
)

data class PlayerSummary(
    val runs: Int,
    val topScore: Int,
    val avgAccuracy: Double,
    val bestRank: Int?,
)

fun rankEntries(entries: List<LeaderboardEntry>): List<RankedEntry> {
    val best = LinkedHashMap<String, LeaderboardEntry>()
    for (e in entries) {
        val k = "${e.playerId}|${e.trackId}|${e.keyCount}|${e.difficulty.id}"
        val existing = best[k]
        if (existing == null || e.score > existing.score || (e.score == existing.score && e.accuracy > existing.accuracy)) {
            best[k] = e
        }
    }
    return best.values
        .sortedWith(compareByDescending<LeaderboardEntry> { it.score }.thenByDescending { it.accuracy }.thenBy { it.date })
        .mapIndexed { idx, e -> RankedEntry(rank = idx + 1, entry = e) }
}

fun summaryForPlayer(entries: List<LeaderboardEntry>, playerId: String): PlayerSummary {
    val mine = entries.filter { it.playerId == playerId }
    val ranked = rankEntries(entries)
    val bestRank = ranked.firstOrNull { it.entry.playerId == playerId }?.rank
    return PlayerSummary(
        runs = mine.size,
        topScore = mine.maxOfOrNull { it.score } ?: 0,
        avgAccuracy = if (mine.isEmpty()) 0.0 else mine.sumOf { it.accuracy } / mine.size,
        bestRank = bestRank,
    )
}
