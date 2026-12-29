package com.example

import com.example.audio.generateSynthScore
import com.example.data.SYNTH_PRESETS
import com.example.data.rankEntries
import com.example.model.ChartStyle
import com.example.model.Difficulty
import com.example.model.GameplayMods
import com.example.model.HighwayView
import com.example.model.LeaderboardEntry
import com.example.model.SpeedMod
import com.example.model.gradeFor
import com.example.model.levelFromXp
import com.example.game.ChartOptions
import com.example.game.buildSynthChart
import com.example.game.grooveFromSeed
import com.example.ui.game.computePlayfieldLayout
import com.example.ui.game.hitTestTouchLane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartAndEngineTest {

    @Test
    fun `synth score is deterministic and within preset duration`() {
        val preset = SYNTH_PRESETS.first()
        val s1 = generateSynthScore(preset)
        val s2 = generateSynthScore(preset)
        assertEquals(s1, s2)
        assertTrue(s1.isNotEmpty())
        assertTrue(s1.all { it.timeMs >= 2000.0 && it.timeMs < preset.durationMs })
    }

    @Test
    fun `chart generation produces valid non-overlapping notes across all key counts and styles`() {
        val preset = SYNTH_PRESETS.first()
        for (k in 3..8) {
            for (style in ChartStyle.entries) {
                val chart = buildSynthChart(
                    preset.id,
                    ChartOptions(
                        keyCount = k,
                        difficulty = Difficulty.HARD,
                        chartStyle = style,
                    ),
                )
                assertTrue("Expected notes for ${k}K $style", chart.notes.isNotEmpty())
                val lastLaneEnd = DoubleArray(k) { -1e9 }
                var prevTime = -1.0
                for (n in chart.notes) {
                    assertTrue(n.lane in 0 until k)
                    assertTrue(n.time >= prevTime)
                    assertTrue("Lane overlap on lane ${n.lane} at ${n.time}", n.time >= lastLaneEnd[n.lane])
                    if (n.end != null) {
                        assertTrue("Hold too short: ${n.end - n.time}", n.end - n.time >= 210.0)
                    }
                    lastLaneEnd[n.lane] = n.end ?: n.time
                    prevTime = n.time
                }
            }
        }
    }

    @Test
    fun `mirror option reflects note lanes symmetrically`() {
        val base = grooveFromSeed(12345L, ChartOptions(keyCount = 4, difficulty = Difficulty.NORMAL, chartStyle = ChartStyle.BALANCED), 30_000.0, 128)
        val mirrored = grooveFromSeed(12345L, ChartOptions(keyCount = 4, difficulty = Difficulty.NORMAL, chartStyle = ChartStyle.BALANCED, mirror = true), 30_000.0, 128)
        assertEquals(base.notes.size, mirrored.notes.size)
        for (t in base.notes.map { it.time }.distinct()) {
            val bLanes = base.notes.filter { it.time == t }.map { 3 - it.lane }.sorted()
            val mLanes = mirrored.notes.filter { it.time == t }.map { it.lane }.sorted()
            assertEquals(bLanes, mLanes)
        }
    }

    @Test
    fun `playfield layout keeps ergonomic finger pads across densities and maps bezel taps cleanly`() {
        val density = 3.0f // xxhdpi portrait phone
        val w = 1080f
        val h = 2100f
        val layout = computePlayfieldLayout(w, h, keyCount = 4, highwayView = HighwayView.PERSPECTIVE, upscroll = false, density = density)

        // Finger pads should be >= 72dp tall on phones
        assertTrue("Expected ergonomic pad >= 72dp, was ${layout.capH / density}dp", layout.capH >= 72f * density)

        // Outer left and right bezel taps snap to outer lanes 0 and 3
        assertEquals(0, hitTestTouchLane(4f, layout.capTop + 10f, layout, 4, density))
        assertEquals(3, hitTestTouchLane(w - 4f, layout.capTop + 10f, layout, 4, density))

        // Center-lane taps map linearly
        assertEquals(1, hitTestTouchLane(layout.x0 + layout.laneW * 1.5f, layout.hitY, layout, 4, density))
        assertEquals(2, hitTestTouchLane(layout.x0 + layout.laneW * 2.5f, layout.hitY, layout, 4, density))

        // Far top horizon tap is ignored in downscroll mode
        assertNull(hitTestTouchLane(w / 2f, layout.y0 + 10f, layout, 4, density))
    }

    @Test
    fun `scoring grades, XP progression, and leaderboard ranking behave accurately`() {
        assertEquals("SSS", gradeFor(99.8).grade)
        assertEquals("S", gradeFor(96.0).grade)
        assertEquals("D", gradeFor(52.0).grade)

        val lv1 = levelFromXp(0)
        val lvHigh = levelFromXp(5000)
        assertEquals(1, lv1.level)
        assertTrue(lvHigh.level > lv1.level)

        val mods = GameplayMods(hardRock = true, speed = SpeedMod.DT, hidden = true)
        assertTrue(mods.scoreMultiplier() > 1.3)
        assertEquals(0.0, GameplayMods(autoPlay = true).scoreMultiplier(), 0.001)

        val entries = listOf(
            LeaderboardEntry("1", "p1", "Alice", "t1", "Song A", "Art", 4, Difficulty.NORMAL, 80_000, 94.0, "A", 120, 150, date = 100L),
            LeaderboardEntry("2", "p1", "Alice", "t1", "Song A", "Art", 4, Difficulty.NORMAL, 95_000, 98.0, "S", 145, 150, date = 200L),
            LeaderboardEntry("3", "p2", "Bob", "t1", "Song A", "Art", 4, Difficulty.NORMAL, 102_000, 99.1, "SS", 150, 150, date = 150L),
        )
        val ranked = rankEntries(entries)
        // Deduplicated per player+track+keys+diff, sorted descending by score
        assertEquals(2, ranked.size)
        assertEquals("Bob", ranked[0].entry.playerName)
        assertEquals(1, ranked[0].rank)
        assertEquals(95_000, ranked[1].entry.score)
        assertNotNull(ranked[1].entry)
    }
}
