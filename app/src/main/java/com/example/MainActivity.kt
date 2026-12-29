package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.GameSettings
import com.example.ui.game.GamePlayScreen
import com.example.ui.screens.GANA_GIRLS
import com.example.ui.screens.GanaCircleSplash
import com.example.ui.screens.PlayHomeScreen
import com.example.ui.screens.SetlistScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorldsRanksScreen
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.GanaManiaTheme
import com.example.ui.theme.Ink
import com.example.ui.theme.Ink800
import com.example.ui.theme.Neon
import com.example.ui.theme.NeonSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.random.Random

private enum class GanaTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    PLAY("play_home", "Play", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle),
    SETLIST("setlist", "Setlist", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    WORLDS("worlds_ranks", "Worlds", Icons.Rounded.Leaderboard, Icons.Outlined.Leaderboard),
    SETTINGS("settings", "Settings", Icons.Rounded.Tune, Icons.Outlined.Tune),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            GanaManiaTheme {
                GanaManiaApp()
            }
        }
    }
}

@Composable
private fun GanaManiaApp(viewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: GanaTab.PLAY.route

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bests by viewModel.bests.collectAsStateWithLifecycle()
    val career by viewModel.career.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val importedTracks by viewModel.importedTracks.collectAsStateWithLifecycle()
    val activeTrack by viewModel.activeTrack.collectAsStateWithLifecycle()
    val previewTrackId by viewModel.previewTrackId.collectAsStateWithLifecycle()
    val splashTrack by viewModel.splashTrack.collectAsStateWithLifecycle()
    val splashMusicEnabled by viewModel.splashMusicEnabled.collectAsStateWithLifecycle()

    var showMascotSplash by rememberSaveable { mutableStateOf(true) }
    var currentGirlIndex by rememberSaveable { mutableIntStateOf(Random.nextInt(GANA_GIRLS.size)) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, showMascotSplash, activeTrack, splashMusicEnabled) {
        if (showMascotSplash && activeTrack == null && splashMusicEnabled) {
            viewModel.ensureSplashMusicPlaying()
        } else {
            viewModel.stopSplashMusic()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.stopSplashMusic()
                Lifecycle.Event.ON_START -> {
                    if (showMascotSplash && activeTrack == null && splashMusicEnabled) {
                        viewModel.ensureSplashMusicPlaying()
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = Ink,
            bottomBar = {
                if (!useRail && activeTrack == null && !showMascotSplash) {
                    NavigationBar(containerColor = Ink800) {
                        GanaTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontFamily = ChakraPetchFamily,
                                        fontSize = 11.sp,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonSoft,
                                    selectedTextColor = NeonSoft,
                                    indicatorColor = Neon.copy(alpha = 0.18f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextSecondary,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && activeTrack == null && !showMascotSplash) {
                    NavigationRail(containerColor = Ink800) {
                        GanaTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, fontFamily = ChakraPetchFamily, fontSize = 11.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonSoft,
                                    selectedTextColor = NeonSoft,
                                    indicatorColor = Neon.copy(alpha = 0.18f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = GanaTab.PLAY.route,
                        modifier = Modifier.widthIn(max = 680.dp),
                    ) {
                        composable(GanaTab.PLAY.route) {
                            PlayHomeScreen(
                                settings = settings,
                                career = career,
                                hitSoundEngine = viewModel.hitSoundEngine,
                                selectedGirlIndex = currentGirlIndex,
                                onOpenMascotGate = { showMascotSplash = true },
                                onSettingsChange = viewModel::updateSettings,
                                onPlayTrack = viewModel::startTrack,
                                onStartTutorial = viewModel::startTutorial,
                                onOpenSetlist = { navigateTo(GanaTab.SETLIST.route) },
                            )
                        }
                        composable(GanaTab.SETLIST.route) {
                            SetlistScreen(
                                settings = settings,
                                bests = bests,
                                favorites = favorites,
                                importedTracks = importedTracks,
                                previewTrackId = previewTrackId,
                                onPlayTrack = viewModel::startTrack,
                                onTogglePreview = viewModel::togglePreview,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onImportAudioUri = { uri -> viewModel.importLocalAudioUri(uri, autoPlay = true) },
                            )
                        }
                        composable(GanaTab.WORLDS.route) {
                            WorldsRanksScreen(
                                settings = settings,
                                career = career,
                                profile = profile,
                                leaderboard = leaderboard,
                                onSettingsChange = viewModel::updateSettings,
                                onReplayEntry = { entry ->
                                    viewModel.replayLeaderboardEntry(entry) { track ->
                                        viewModel.startTrack(track)
                                    }
                                },
                                onExportLeaderboardJson = viewModel::exportLeaderboardJson,
                                onImportLeaderboardJson = viewModel::importLeaderboardJson,
                                onClearLeaderboard = viewModel::clearLeaderboard,
                            )
                        }
                        composable(GanaTab.SETTINGS.route) {
                            SettingsScreen(
                                settings = settings,
                                profile = profile,
                                career = career,
                                hitSoundEngine = viewModel.hitSoundEngine,
                                onSettingsChange = viewModel::updateSettings,
                                onPreviewHitPack = viewModel::previewHitSoundPack,
                                onSavePlayerName = viewModel::updatePlayerName,
                                onResetDefaults = { viewModel.updateSettings(GameSettings()) },
                            )
                        }
                    }
                }
            }
        }

        // Quirky osu!-style Interactive Pink Circle Landing Gate
        AnimatedVisibility(
            visible = showMascotSplash && activeTrack == null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            GanaCircleSplash(
                initialGirlIndex = currentGirlIndex,
                career = career,
                hitSoundEngine = viewModel.hitSoundEngine,
                splashTrack = splashTrack,
                splashMusicEnabled = splashMusicEnabled,
                onNextSplashSong = viewModel::nextRandomSplashSong,
                onToggleSplashMusic = viewModel::toggleSplashMusic,
                onPlaySplashSong = { track ->
                    showMascotSplash = false
                    viewModel.startTrack(track)
                },
                onGirlChanged = { currentGirlIndex = it },
                onEnterGame = { idx ->
                    currentGirlIndex = idx
                    showMascotSplash = false
                    viewModel.stopSplashMusic()
                },
                onStartTutorial = { idx ->
                    currentGirlIndex = idx
                    showMascotSplash = false
                    viewModel.startTutorial()
                },
            )
        }

        // Full-Screen Multi-Touch Rhythm Gameplay Overlay
        activeTrack?.let { track ->
            GamePlayScreen(
                track = track,
                settings = settings,
                profile = profile,
                repository = viewModel.repository,
                hitSoundEngine = viewModel.hitSoundEngine,
                onSettingsChange = viewModel::updateSettings,
                onOpenControls = {
                    viewModel.closeTrack()
                    navigateTo(GanaTab.SETTINGS.route)
                },
                onClose = viewModel::closeTrack,
                onPlayOfflineFallback = viewModel::startTrack,
            )
        }
    }
}
