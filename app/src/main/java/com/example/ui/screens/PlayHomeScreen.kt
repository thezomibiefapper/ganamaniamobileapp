package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.HitSoundEngine
import com.example.data.STARTER_OFFLINE_TRACK
import com.example.data.STARTER_ONLINE_TRACK
import com.example.data.SYNTH_TRACKS
import com.example.model.CareerProfile
import com.example.model.ChartStyle
import com.example.model.Difficulty
import com.example.model.GameSettings
import com.example.model.Judge
import com.example.model.SpeedMod
import com.example.model.Track
import com.example.model.VibeKey
import com.example.model.levelFromXp
import com.example.ui.components.EyebrowLabel
import com.example.ui.components.GlassPanel
import com.example.ui.components.LogoWordmark
import com.example.ui.components.PillBadge
import com.example.ui.components.padLabelsFor
import com.example.ui.game.laneColorsFor
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.Gold
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.Ink600
import com.example.ui.theme.Ink700
import com.example.ui.theme.Ink800
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Mint
import com.example.ui.theme.Neon
import com.example.ui.theme.NeonSoft
import com.example.ui.theme.Rose
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.isActive

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayHomeScreen(
    settings: GameSettings,
    career: CareerProfile,
    hitSoundEngine: HitSoundEngine,
    selectedGirlIndex: Int = 0,
    onOpenMascotGate: () -> Unit = {},
    onSettingsChange: (GameSettings) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onStartTutorial: () -> Unit,
    onOpenSetlist: () -> Unit,
) {
    val rank = remember(career.xp) { levelFromXp(career.xp) }
    val activeGirl = GANA_GIRLS[selectedGirlIndex.coerceIn(0, GANA_GIRLS.lastIndex)]
    val heroVibe = if (settings.sceneOverride == "auto") null else VibeKey.fromId(settings.sceneOverride)
    var showMods by remember { mutableStateOf(settings.mods.activeCount > 0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Intuitive Brand + Mascot Gate Return Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                onClick = onOpenMascotGate,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("play_mascot_gate_button"),
                color = Ink800,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Rose.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(start = 5.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color.White, CircleShape),
                    ) {
                        Image(
                            painter = painterResource(activeGirl.imageRes),
                            contentDescription = "Return to Gana circle gate",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column {
                        LogoWordmark(compact = true)
                        Text(
                            text = "TAP FOR CIRCLE GATE",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 8.sp,
                            letterSpacing = 0.8.sp,
                            color = Rose,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PillBadge(text = "LV.${rank.level}", color = rank.accent)
                PillBadge(text = "${settings.keyCount}K · ${settings.difficulty.gameKey}", color = Neon)
            }
        }

        // 2. Ready-to-Drop Quick Play Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, BorderStrong, RoundedCornerShape(24.dp)),
        ) {
            Image(
                painter = painterResource(heroVibe?.imageRes ?: activeGirl.imageRes),
                contentDescription = "${heroVibe?.label ?: activeGirl.name} stage backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.42f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Ink.copy(alpha = 0.42f),
                                Ink800.copy(alpha = 0.86f),
                                Ink.copy(alpha = 0.96f),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EyebrowLabel("Quick Launch", color = activeGirl.accent)
                    val mult = settings.mods.scoreMultiplier()
                    PillBadge(
                        text = if (settings.mods.autoPlay || settings.mods.godMode) "UNRANKED" else "${mult}x SCORE",
                        color = GoldSoft,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Drop Into the Beat",
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "${settings.keyCount}K Touch · ${settings.difficulty.label} (${settings.difficulty.stars}) · ${settings.chartStyle.label}",
                        fontFamily = ChakraPetchFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = NeonSoft,
                    )
                }

                // Primary 1-Tap Play CTA
                Button(
                    onClick = { onPlayTrack(STARTER_OFFLINE_TRACK) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("home_play_offline_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Neon, contentColor = Ink),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "PLAY STARTER · ${STARTER_OFFLINE_TRACK.title}",
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${STARTER_OFFLINE_TRACK.bpmHint} BPM · 100% Offline Synth",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = Ink.copy(alpha = 0.78f),
                        )
                    }
                }

                // Clean 3-Button Ergonomic Action Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickLaunchMiniButton(
                        icon = Icons.Rounded.Casino,
                        label = "Random",
                        accent = Rose,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_play_random_button"),
                        onClick = { onPlayTrack(SYNTH_TRACKS.random()) },
                    )
                    QuickLaunchMiniButton(
                        icon = Icons.Rounded.Wifi,
                        label = "xQc Live",
                        accent = Gold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_play_online_button"),
                        onClick = { onPlayTrack(STARTER_ONLINE_TRACK) },
                    )
                    QuickLaunchMiniButton(
                        icon = Icons.Rounded.School,
                        label = "Tutorial",
                        accent = Mint,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_tutorial_button"),
                        onClick = onStartTutorial,
                    )
                }
            }
        }

        // 3. Step 1: Finger Count & Interactive Pad Preview
        HeroFingerDeck(
            settings = settings,
            hitSoundEngine = hitSoundEngine,
            onKeyCountChange = { k -> onSettingsChange(settings.copy(keyCount = k)) },
        )

        // 4. Step 2: Difficulty, Chart Style & Mods
        GlassPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EyebrowLabel("Step 2 · Chart & Mods")
                PillBadge(text = "${settings.approachMs()} ms scroll", color = NeonSoft)
            }
            Spacer(Modifier.height(12.dp))

            // Difficulty Picker
            Text("Difficulty", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Difficulty.entries.forEach { diff ->
                    val selected = settings.difficulty == diff
                    Surface(
                        onClick = { onSettingsChange(settings.copy(difficulty = diff)) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("diff_chip_${diff.id}"),
                        color = if (selected) diff.accent.copy(alpha = 0.22f) else Ink700,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) diff.accent else BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = diff.gameKey,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = diff.accent,
                                fontSize = 11.sp,
                            )
                            Text(
                                text = diff.label,
                                fontFamily = ChakraPetchFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else TextSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                color = settings.difficulty.accent.copy(alpha = 0.09f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, settings.difficulty.accent.copy(alpha = 0.24f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = settings.difficulty.stars,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = settings.difficulty.accent,
                    )
                    Text(
                        text = settings.difficulty.blurb,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Chart Style Picker
            Text("Pattern Style", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChartStyle.entries.forEach { style ->
                    val selected = settings.chartStyle == style
                    FilterChip(
                        selected = selected,
                        onClick = { onSettingsChange(settings.copy(chartStyle = style)) },
                        label = { Text(style.label, fontSize = 12.sp) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("style_chip_${style.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Neon.copy(alpha = 0.22f),
                            selectedLabelColor = NeonSoft,
                        ),
                    )
                }
            }
            Text(
                text = settings.chartStyle.blurb,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp),
            )

            Spacer(Modifier.height(12.dp))

            // Expandable Gameplay Mods Bar
            Surface(
                onClick = { showMods = !showMods },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = Ink700,
                border = BorderStroke(
                    1.dp,
                    if (settings.mods.activeCount > 0) Gold.copy(alpha = 0.5f) else BorderSubtle,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Gold, modifier = Modifier.size(18.dp))
                        Text("Gameplay Mods", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        if (settings.mods.activeCount > 0) {
                            PillBadge("${settings.mods.activeCount} ON", Gold)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val mult = settings.mods.scoreMultiplier()
                        Text(
                            text = if (settings.mods.autoPlay || settings.mods.godMode) "UNRANKED" else "${mult}x",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = GoldSoft,
                        )
                        Icon(
                            imageVector = if (showMods) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle mods",
                            tint = TextSecondary,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showMods) {
                val m = settings.mods
                FlowRow(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModChip("NF · No-Fail", m.noFail) { onSettingsChange(settings.copy(mods = m.copy(noFail = !m.noFail))) }
                    ModChip("EZ · Wide", m.easyWindows) {
                        onSettingsChange(settings.copy(mods = m.copy(easyWindows = !m.easyWindows, hardRock = if (!m.easyWindows) false else m.hardRock)))
                    }
                    ModChip("HR · Strict", m.hardRock) {
                        onSettingsChange(settings.copy(mods = m.copy(hardRock = !m.hardRock, easyWindows = if (!m.hardRock) false else m.easyWindows)))
                    }
                    ModChip("HT · 0.75x", m.speed == SpeedMod.HT) {
                        onSettingsChange(settings.copy(mods = m.copy(speed = if (m.speed == SpeedMod.HT) SpeedMod.NORMAL else SpeedMod.HT)))
                    }
                    ModChip("DT · 1.25x", m.speed == SpeedMod.DT) {
                        onSettingsChange(settings.copy(mods = m.copy(speed = if (m.speed == SpeedMod.DT) SpeedMod.NORMAL else SpeedMod.DT)))
                    }
                    ModChip("MR · Mirror", m.mirror) { onSettingsChange(settings.copy(mods = m.copy(mirror = !m.mirror))) }
                    ModChip("RD · Random", m.random) { onSettingsChange(settings.copy(mods = m.copy(random = !m.random))) }
                    ModChip("HD · Hidden", m.hidden) { onSettingsChange(settings.copy(mods = m.copy(hidden = !m.hidden))) }
                    ModChip("AT · Auto", m.autoPlay) { onSettingsChange(settings.copy(mods = m.copy(autoPlay = !m.autoPlay))) }
                    ModChip("GOD MODE", m.godMode, accent = Gold) {
                        onSettingsChange(settings.copy(mods = m.copy(godMode = !m.godMode)))
                    }
                }
            }
        }

        // 5. Step 3: Browse Full 186-Track Setlist & MP3 Import Card
        Surface(
            onClick = onOpenSetlist,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_browse_setlist_button"),
            shape = RoundedCornerShape(20.dp),
            color = Ink800,
            border = BorderStroke(1.dp, Neon.copy(alpha = 0.42f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Neon.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = NeonSoft,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        EyebrowLabel("Step 3 · Song Library")
                        Text(
                            text = "Browse All 186 Tracks & Import MP3",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "116 Offline Synth · 70 Curated Streams · Phone Audio",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open Setlist",
                    tint = NeonSoft,
                )
            }
        }
    }
}

@Composable
private fun QuickLaunchMiniButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        contentPadding = PaddingValues(horizontal = 8.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Ink700.copy(alpha = 0.72f)),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontFamily = ChakraPetchFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ModChip(
    label: String,
    active: Boolean,
    accent: Color = Neon,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp) },
        modifier = Modifier.height(48.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent.copy(alpha = 0.24f),
            selectedLabelColor = Color.White,
        ),
    )
}

@Composable
private fun HeroFingerDeck(
    settings: GameSettings,
    hitSoundEngine: HitSoundEngine,
    onKeyCountChange: (Int) -> Unit,
) {
    val k = settings.keyCount
    val colors = remember(k, settings.laneColorTheme) { laneColorsFor(k, settings.laneColorTheme) }
    val padLabels = remember(k) { padLabelsFor(k) }
    val padPulses = remember(k) { mutableStateListOf<Float>().apply { repeat(k) { add(0f) } } }
    var pulseGeneration by remember { mutableIntStateOf(0) }
    val infiniteTransition = rememberInfiniteTransition(label = "hero_highway")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "hero_phase",
    )

    LaunchedEffect(k, pulseGeneration) {
        if (padPulses.none { it > 0f }) return@LaunchedEffect
        var lastNs = 0L
        while (isActive && padPulses.any { it > 0f }) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1e9f).coerceIn(0f, 0.05f)
                lastNs = ns
                for (i in padPulses.indices) {
                    if (padPulses[i] > 0f) padPulses[i] = (padPulses[i] - dt * 3.5f).coerceAtLeast(0f)
                }
            }
        }
    }

    GlassPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                EyebrowLabel("Step 1 · Fingers & Pads")
                Text("Choose Lanes & Test Touch", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            PillBadge("${k}K TOUCH", NeonSoft)
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            (3..8).forEach { count ->
                val active = count == k
                Surface(
                    onClick = { onKeyCountChange(count) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_keycount_$count"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) Neon.copy(alpha = 0.25f) else Ink700,
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) Neon else BorderSubtle),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${count}K",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) NeonSoft else TextSecondary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Mini Animated Highway Preview
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Ink)
                .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp)),
        ) {
            val laneW = size.width / k
            for (i in 1 until k) {
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(i * laneW, 0f),
                    end = Offset(i * laneW, size.height),
                    strokeWidth = 1.5f,
                )
            }
            val hitY = size.height - 15f
            drawLine(
                color = Neon.copy(alpha = 0.72f),
                start = Offset(8f, hitY),
                end = Offset(size.width - 8f, hitY),
                strokeWidth = 3f,
            )
            for (i in 0 until k) {
                val offset = (phase + i * (1f / k)) % 1f
                val y = offset * (size.height - 12f)
                val x = i * laneW + laneW * 0.14f
                val w = laneW * 0.72f
                drawRoundRect(
                    color = colors[i].main.copy(alpha = 0.9f),
                    topLeft = Offset(x, y - 6f),
                    size = Size(w, 12f),
                    cornerRadius = CornerRadius(6f, 6f),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Ergonomic Tappable Finger Pads
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (lane in 0 until k) {
                val c = colors[lane].main
                val pulse = padPulses.getOrElse(lane) { 0f }
                Surface(
                    onClick = {
                        if (lane < padPulses.size) {
                            padPulses[lane] = 1f
                            pulseGeneration++
                        }
                        hitSoundEngine.playHit(Judge.PERFECT, lane)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("hero_pad_$lane"),
                    shape = RoundedCornerShape(14.dp),
                    color = c.copy(alpha = 0.09f + pulse * 0.36f),
                    border = BorderStroke(if (pulse > 0.2f) 2.dp else 1.dp, c.copy(alpha = 0.45f + pulse * 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 7.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = padLabels[lane],
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.58f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(c),
                        )
                    }
                }
            }
        }
    }
}
