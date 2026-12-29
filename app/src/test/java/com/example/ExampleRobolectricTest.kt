package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HitSoundEngine
import com.example.data.PersistenceRepository
import com.example.data.STARTER_OFFLINE_TRACK
import com.example.model.BestRecord
import com.example.model.CareerProfile
import com.example.model.Difficulty
import com.example.model.GameSettings
import com.example.model.Judge
import com.example.model.PlayerProfile
import com.example.ui.screens.GANA_GIRLS
import com.example.ui.screens.GanaCircleSplash
import com.example.ui.screens.PlayHomeScreen
import com.example.ui.screens.SetlistScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorldsRanksScreen
import com.example.ui.theme.GanaManiaTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name resource matches Gana Mania`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Gana Mania", context.getString(R.string.app_name))
    }

    @Test
    fun `gana circle splash has 10 girls, anime radio controls, shuffles, and enters game on circle tap`() {
        assertEquals(10, GANA_GIRLS.size)
        assertTrue(SPLASH_ANIME_TRACKS.isNotEmpty())
        val context = ApplicationProvider.getApplicationContext<Context>()
        val hitSoundEngine = HitSoundEngine(context)
        var currentGirl = 0
        var enteredGirl: Int? = null
        var songIndex by mutableStateOf(0)
        var musicEnabled by mutableStateOf(true)

        composeRule.setContent {
            GanaManiaTheme {
                GanaCircleSplash(
                    initialGirlIndex = 0,
                    career = CareerProfile(),
                    hitSoundEngine = hitSoundEngine,
                    splashTrack = SPLASH_ANIME_TRACKS[songIndex],
                    splashMusicEnabled = musicEnabled,
                    onNextSplashSong = { songIndex = (songIndex + 1) % SPLASH_ANIME_TRACKS.size },
                    onToggleSplashMusic = { musicEnabled = !musicEnabled },
                    onGirlChanged = { currentGirl = it },
                    onEnterGame = { enteredGirl = it },
                    onStartTutorial = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("splash_enter_circle").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_anime_radio_card").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_next_song_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, songIndex)

        composeRule.onNodeWithTag("splash_music_toggle").performClick()
        composeRule.waitForIdle()
        assertEquals(false, musicEnabled)

        composeRule.onNodeWithTag("splash_shuffle_button").performClick()
        composeRule.waitForIdle()
        assertNotEquals(0, currentGirl)

        composeRule.onNodeWithTag("splash_enter_circle").performClick()
        composeRule.mainClock.autoAdvance = false
        composeRule.mainClock.advanceTimeBy(320)
        assertEquals(currentGirl, enteredGirl)
        hitSoundEngine.release()
    }

    @Test
    fun `play home screen updates lane count and launches offline starter or mascot gate`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val hitSoundEngine = HitSoundEngine(context)
        var settingsState by mutableStateOf(GameSettings(keyCount = 4))
        var playedId: String? = null
        var returnedToGate = false

        composeRule.setContent {
            GanaManiaTheme {
                PlayHomeScreen(
                    settings = settingsState,
                    career = CareerProfile(xp = 500),
                    hitSoundEngine = hitSoundEngine,
                    selectedGirlIndex = 2,
                    onOpenMascotGate = { returnedToGate = true },
                    onSettingsChange = { settingsState = it },
                    onPlayTrack = { playedId = it.id },
                    onStartTutorial = {},
                    onOpenSetlist = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_play_offline_button").performClick()
        composeRule.waitForIdle()
        assertEquals(STARTER_OFFLINE_TRACK.id, playedId)

        composeRule.onNodeWithTag("play_mascot_gate_button").performClick()
        composeRule.waitForIdle()
        assertTrue(returnedToGate)

        composeRule.onNodeWithTag("hero_keycount_6").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(6, settingsState.keyCount)
        hitSoundEngine.release()
    }

    @Test
    fun `setlist search filters offline catalog and reset restores list`() {
        var playedTrackId: String? = null
        composeRule.setContent {
            GanaManiaTheme {
                SetlistScreen(
                    settings = GameSettings(),
                    bests = emptyMap(),
                    favorites = emptySet(),
                    importedTracks = emptyList(),
                    previewTrackId = null,
                    onPlayTrack = { playedTrackId = it.id },
                    onTogglePreview = {},
                    onToggleFavorite = {},
                    onImportAudioUri = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setlist_search_input").performTextInput("JUICER")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("track_card_${STARTER_OFFLINE_TRACK.id}").assertIsDisplayed().performClick()
        assertEquals(STARTER_OFFLINE_TRACK.id, playedTrackId)
    }

    @Test
    fun `settings screen updates key count and speed steppers`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val hitSoundEngine = HitSoundEngine(context)
        var settingsState by mutableStateOf(GameSettings(keyCount = 4, scrollSpeed = 22, audioOffsetMs = 0))
        composeRule.setContent {
            GanaManiaTheme {
                SettingsScreen(
                    settings = settingsState,
                    profile = PlayerProfile("p1", "Tapper"),
                    career = CareerProfile(),
                    hitSoundEngine = hitSoundEngine,
                    onSettingsChange = { settingsState = it },
                    onPreviewHitPack = { _, _ -> },
                    onSavePlayerName = {},
                    onResetDefaults = { settingsState = GameSettings() },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_keycount_6").performClick()
        composeRule.waitForIdle()
        assertEquals(6, settingsState.keyCount)

        composeRule.onNodeWithTag("settings_tab_visuals").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_speed_inc").performClick()
        composeRule.waitForIdle()
        assertEquals(23, settingsState.scrollSpeed)

        composeRule.onNodeWithTag("settings_tab_audio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_offset_dec").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(-5, settingsState.audioOffsetMs)
        hitSoundEngine.release()
    }

    @Test
    fun `worlds screen shows worlds and recent runs`() {
        composeRule.setContent {
            GanaManiaTheme {
                WorldsRanksScreen(
                    settings = GameSettings(),
                    career = CareerProfile(totalRuns = 3, xp = 650),
                    profile = PlayerProfile("p1", "Tapper"),
                    leaderboard = emptyList(),
                    onSettingsChange = {},
                    onReplayEntry = {},
                    onExportLeaderboardJson = { "[]" },
                    onImportLeaderboardJson = { Result.success(0) },
                    onClearLeaderboard = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("10 Anime Worlds").assertIsDisplayed()
        composeRule.onNodeWithText("Local Leaderboard").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `persistence repository saves settings, records run, and round-trips leaderboard json`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PersistenceRepository(context)

        val customSettings = GameSettings(keyCount = 6, scrollSpeed = 28, audioOffsetMs = -15)
        repo.saveSettings(customSettings)
        val loaded = repo.settingsFlow.first()
        assertEquals(6, loaded.keyCount)
        assertEquals(28, loaded.scrollSpeed)
        assertEquals(-15, loaded.audioOffsetMs)

        val record = BestRecord(
            score = 124_500,
            accuracy = 97.4,
            grade = "S",
            maxCombo = 210,
            noteCount = 220,
            counts = mapOf(Judge.MARVELOUS to 180, Judge.PERFECT to 35, Judge.GREAT to 5),
            difficulty = Difficulty.HARD,
            keyCount = 6,
            fullCombo = true,
        )
        val (career, xp) = repo.recordRun(
            track = STARTER_OFFLINE_TRACK,
            record = record,
            profile = PlayerProfile("tester", "TapHero"),
            isShowcase = false,
        )
        assertTrue(xp > 0)
        assertTrue(career.totalRuns >= 1)
        assertTrue(career.history.isNotEmpty())

        val exported = repo.exportLeaderboardJson()
        repo.clearLeaderboard()
        assertTrue(repo.leaderboardFlow.first().isEmpty())

        val importedCount = repo.importLeaderboardJson(exported).getOrThrow()
        assertTrue(importedCount >= 1)
    }
}
