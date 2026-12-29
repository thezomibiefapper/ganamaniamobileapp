package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.HitSoundEngine
import com.example.model.CareerProfile
import com.example.model.GameSettings
import com.example.model.HighwayView
import com.example.model.HitSoundPack
import com.example.model.Judge
import com.example.model.LaneColorTheme
import com.example.model.NoteSkin
import com.example.model.PlayerProfile
import com.example.ui.components.EyebrowLabel
import com.example.ui.components.GlassPanel
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.padLabelsFor
import com.example.ui.game.laneColorsFor
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ChakraPetchFamily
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
import kotlin.math.roundToInt

private enum class SettingsTab(val title: String) {
    TOUCH("Touch & Pads"),
    VISUALS("Visuals"),
    AUDIO("Audio"),
    PROFILE("Profile"),
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    profile: PlayerProfile,
    career: CareerProfile,
    hitSoundEngine: HitSoundEngine,
    onSettingsChange: (GameSettings) -> Unit,
    onPreviewHitPack: (HitSoundPack, Int) -> Unit,
    onSavePlayerName: (String) -> Unit,
    onResetDefaults: () -> Unit,
) {
    var activeTab by remember { mutableStateOf(SettingsTab.TOUCH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        SectionHeader(
            eyebrow = "Tune Touch Pads · Highway · Audio Sync",
            title = "Settings Hub",
        )
        Spacer(Modifier.height(10.dp))

        TabRow(
            selectedTabIndex = activeTab.ordinal,
            containerColor = Ink800,
            contentColor = NeonSoft,
        ) {
            SettingsTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = {
                        Text(
                            text = tab.title,
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.testTag("settings_tab_${tab.name.lowercase()}"),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (activeTab) {
                SettingsTab.TOUCH -> TouchControlsTab(settings, hitSoundEngine, onSettingsChange)
                SettingsTab.VISUALS -> VisualsTab(settings, onSettingsChange, onResetDefaults)
                SettingsTab.AUDIO -> AudioTab(settings, hitSoundEngine, onSettingsChange, onPreviewHitPack)
                SettingsTab.PROFILE -> ProfileTab(profile, career, onSavePlayerName)
            }
        }
    }
}

@Composable
private fun TouchControlsTab(
    settings: GameSettings,
    hitSoundEngine: HitSoundEngine,
    onSettingsChange: (GameSettings) -> Unit,
) {
    val k = settings.keyCount
    val colors = remember(k, settings.laneColorTheme) { laneColorsFor(k, settings.laneColorTheme) }
    val labels = remember(k) { padLabelsFor(k) }

    GlassPanel {
        EyebrowLabel("Lane Count (3K–8K)")
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (3..8).forEach { count ->
                val sel = count == k
                Surface(
                    onClick = { onSettingsChange(settings.copy(keyCount = count)) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_keycount_$count"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) Neon.copy(alpha = 0.24f) else Ink700,
                    border = BorderStroke(1.dp, if (sel) Neon else BorderSubtle),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${count}K",
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) NeonSoft else TextSecondary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Interactive Pad Width & Sound Test", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (lane in 0 until k) {
                Surface(
                    onClick = { hitSoundEngine.playHit(Judge.PERFECT, lane) },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors[lane].main.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors[lane].main.copy(alpha = 0.55f)),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (settings.showPadLabels) labels[lane] else "•",
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }

    GlassPanel {
        EyebrowLabel("Mobile Touch Behavior")
        Spacer(Modifier.height(8.dp))
        SettingToggleRow(
            title = "Haptic Tap Feedback",
            subtitle = "Crisp tactile tick when your finger hits a tile pad",
            checked = settings.hapticFeedback,
            onCheckedChange = { onSettingsChange(settings.copy(hapticFeedback = it)) },
        )
        SettingToggleRow(
            title = "Slide Finger Across Lanes",
            subtitle = "Allow dragging one finger horizontally between pads",
            checked = settings.slideAcrossLanes,
            onCheckedChange = { onSettingsChange(settings.copy(slideAcrossLanes = it)) },
        )
        SettingToggleRow(
            title = "Show Pad Numbers",
            subtitle = "Display 1–$k labels on bottom touch pads",
            checked = settings.showPadLabels,
            onCheckedChange = { onSettingsChange(settings.copy(showPadLabels = it)) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisualsTab(
    settings: GameSettings,
    onSettingsChange: (GameSettings) -> Unit,
    onResetDefaults: () -> Unit,
) {
    GlassPanel {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Scroll Speed", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text("${settings.scrollSpeed} · ${settings.approachMs()} ms", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = NeonSoft)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedButton(
                onClick = { onSettingsChange(settings.copy(scrollSpeed = (settings.scrollSpeed - 1).coerceIn(10, 40))) },
                modifier = Modifier.size(48.dp).testTag("settings_speed_dec"),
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
                modifier = Modifier.size(48.dp).testTag("settings_speed_inc"),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("+1", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Highway Perspective & Direction", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = settings.highwayView == HighwayView.PERSPECTIVE,
                onClick = { onSettingsChange(settings.copy(highwayView = HighwayView.PERSPECTIVE)) },
                label = { Text("3D Tilt Slab") },
                modifier = Modifier.weight(1f).height(48.dp),
            )
            FilterChip(
                selected = settings.highwayView == HighwayView.FLAT,
                onClick = { onSettingsChange(settings.copy(highwayView = HighwayView.FLAT)) },
                label = { Text("2D Flat") },
                modifier = Modifier.weight(1f).height(48.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !settings.upscroll,
                onClick = { onSettingsChange(settings.copy(upscroll = false)) },
                label = { Text("Downscroll") },
                modifier = Modifier.weight(1f).height(48.dp),
            )
            FilterChip(
                selected = settings.upscroll,
                onClick = { onSettingsChange(settings.copy(upscroll = true)) },
                label = { Text("Upscroll") },
                modifier = Modifier.weight(1f).height(48.dp),
            )
        }

        Spacer(Modifier.height(12.dp))
        Text("Tile Skin", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteSkin.entries.forEach { skin ->
                FilterChip(
                    selected = settings.noteSkin == skin,
                    onClick = { onSettingsChange(settings.copy(noteSkin = skin)) },
                    label = { Text(skin.label) },
                    modifier = Modifier.height(48.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Lane Color Theme", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LaneColorTheme.entries.forEach { theme ->
                FilterChip(
                    selected = settings.laneColorTheme == theme,
                    onClick = { onSettingsChange(settings.copy(laneColorTheme = theme)) },
                    label = { Text(theme.label) },
                    modifier = Modifier.height(48.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Backdrop Dim", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text("${settings.bgDim}%", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = GoldSoft)
        }
        Slider(
            value = settings.bgDim.toFloat(),
            onValueChange = { onSettingsChange(settings.copy(bgDim = it.roundToInt().coerceIn(20, 95))) },
            valueRange = 20f..95f,
            colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold),
        )

        SettingToggleRow("Timing Scatter Bar", "Live early/late hit bar above the hit line", settings.showTimingBar) {
            onSettingsChange(settings.copy(showTimingBar = it))
        }
        SettingToggleRow("FAST / SLOW Indicator", "Micro-feedback under judgement popups", settings.showFastSlow) {
            onSettingsChange(settings.copy(showFastSlow = it))
        }
        SettingToggleRow("Hit Spark Particles", "Neon burst sparks on accurate hits", settings.showParticles) {
            onSettingsChange(settings.copy(showParticles = it))
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onResetDefaults,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text("Reset Gameplay & Visual Defaults")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioTab(
    settings: GameSettings,
    hitSoundEngine: HitSoundEngine,
    onSettingsChange: (GameSettings) -> Unit,
    onPreviewHitPack: (HitSoundPack, Int) -> Unit,
) {
    var calRunning by remember { mutableStateOf(false) }
    var beatPulse by remember { mutableStateOf(false) }
    var lastBeatMs by remember { mutableLongStateOf(0L) }
    val calSamples = remember { mutableStateListOf<Double>() }
    var calBeatCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(calRunning) {
        if (!calRunning) return@LaunchedEffect
        calSamples.clear()
        calBeatCount = 0
        while (isActive && calRunning) {
            val now = android.os.SystemClock.elapsedRealtime()
            lastBeatMs = now
            val accent = calBeatCount % 4 == 0
            hitSoundEngine.playCalibrationPulse(accent)
            beatPulse = true
            calBeatCount++
            delay(130)
            beatPulse = false
            delay(370)
        }
    }

    DisposableEffect(Unit) {
        onDispose { calRunning = false }
    }

    GlassPanel {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Music Volume", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text("${settings.masterVolume}%", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = NeonSoft)
        }
        Slider(
            value = settings.masterVolume.toFloat(),
            onValueChange = { onSettingsChange(settings.copy(masterVolume = it.roundToInt().coerceIn(0, 100))) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = Neon, activeTrackColor = Neon),
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Hit Sound Volume", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text("${settings.hitSoundVolume}%", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = GoldSoft)
        }
        Slider(
            value = settings.hitSoundVolume.toFloat(),
            onValueChange = { onSettingsChange(settings.copy(hitSoundVolume = it.roundToInt().coerceIn(0, 100))) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold),
        )

        Spacer(Modifier.height(8.dp))
        Text("Hit Sound Pack (Tap to Preview)", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HitSoundPack.entries.forEach { pack ->
                FilterChip(
                    selected = settings.hitSoundPack == pack,
                    onClick = {
                        onSettingsChange(settings.copy(hitSoundPack = pack))
                        onPreviewHitPack(pack, settings.hitSoundVolume)
                    },
                    label = { Text(pack.label) },
                    modifier = Modifier.height(48.dp),
                )
            }
        }
    }

    // Audio Offset + Interactive 120 BPM Tap Calibrator
    GlassPanel(borderColor = BorderStrong) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Audio Offset", style = MaterialTheme.typography.titleMedium, color = Color.White)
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
                modifier = Modifier.size(48.dp).testTag("settings_offset_dec"),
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
                modifier = Modifier.size(48.dp).testTag("settings_offset_inc"),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("+5", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(6.dp))
        EyebrowLabel("Tap-to-Calibrate (120 BPM)")
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Start the metronome and tap the pad on every beat to measure your Bluetooth/device audio latency.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(10.dp))

        val measuredAvg = if (calSamples.isNotEmpty()) {
            calSamples.sorted()[calSamples.size / 2].roundToInt().coerceIn(-200, 200)
        } else null

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { calRunning = !calRunning },
                modifier = Modifier.weight(1f).height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (calRunning) Rose else Neon,
                    contentColor = Ink,
                ),
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (calRunning) "Stop Pulse" else "Start Metronome")
            }
            if (measuredAvg != null) {
                OutlinedButton(
                    onClick = {
                        onSettingsChange(settings.copy(audioOffsetMs = measuredAvg))
                        calRunning = false
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Apply ${measuredAvg}ms")
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            onClick = {
                if (calRunning && lastBeatMs > 0L) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    var diff = (now - lastBeatMs).toDouble()
                    if (diff > 250.0) diff -= 500.0
                    calSamples.add(diff)
                    if (calSamples.size > 16) calSamples.removeAt(0)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .testTag("calibration_tap_pad"),
            shape = RoundedCornerShape(16.dp),
            color = if (beatPulse) Neon.copy(alpha = 0.28f) else Ink700,
            border = BorderStroke(1.5.dp, if (beatPulse) Neon else BorderStrong),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = if (beatPulse) Color.White else NeonSoft)
                    Text(
                        text = if (calRunning) "TAP IN SYNC WITH PULSE" else "Start Metronome to Calibrate",
                        fontFamily = ChakraPetchFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
                if (measuredAvg != null) {
                    Text(
                        text = "Samples: ${calSamples.size} · Median Error: ${measuredAvg} ms",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = Mint,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileTab(
    profile: PlayerProfile,
    career: CareerProfile,
    onSavePlayerName: (String) -> Unit,
) {
    var nameDraft by remember(profile.name) { mutableStateOf(profile.name) }

    GlassPanel {
        EyebrowLabel("Player Identity")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = nameDraft,
            onValueChange = { nameDraft = it.take(24) },
            label = { Text("Display Name") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Neon,
                unfocusedBorderColor = BorderSubtle,
                focusedContainerColor = Ink700,
                unfocusedContainerColor = Ink700,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_name_input"),
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onSavePlayerName(nameDraft) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("profile_save_button"),
        ) {
            Text("Save Name")
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillBadge("${career.totalRuns} Runs", NeonSoft)
            PillBadge("${career.fullCombos} FCs", Mint)
            PillBadge("%.1f%% Best Acc".format(career.bestAccuracyEver), GoldSoft)
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontSize = 14.sp)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
