package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.rankEntries
import com.example.data.summaryForPlayer
import com.example.model.CareerProfile
import com.example.model.Difficulty
import com.example.model.GameSettings
import com.example.model.LeaderboardEntry
import com.example.model.PlayerProfile
import com.example.model.VibeKey
import com.example.model.formatAccuracy
import com.example.model.formatScore
import com.example.model.levelFromXp
import com.example.ui.components.EyebrowLabel
import com.example.ui.components.GlassPanel
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.Danger
import com.example.ui.theme.Gold
import com.example.ui.theme.Ink
import com.example.ui.theme.Ink700
import com.example.ui.theme.Ink800
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Mint
import com.example.ui.theme.Neon
import com.example.ui.theme.NeonSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun WorldsRanksScreen(
    settings: GameSettings,
    career: CareerProfile,
    profile: PlayerProfile,
    leaderboard: List<LeaderboardEntry>,
    onSettingsChange: (GameSettings) -> Unit,
    onReplayEntry: (LeaderboardEntry) -> Unit,
    onExportLeaderboardJson: suspend () -> String,
    onImportLeaderboardJson: suspend (String) -> Result<Int>,
    onClearLeaderboard: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rank = remember(career.xp) { levelFromXp(career.xp) }
    val summary = remember(leaderboard, profile.id) { summaryForPlayer(leaderboard, profile.id) }

    var filterKeyCount by remember { mutableStateOf<Int?>(null) }
    var filterDiff by remember { mutableStateOf<Difficulty?>(null) }
    var myRunsOnly by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportLeaderboardJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    Toast.makeText(context, "Leaderboard exported.", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Export failed.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                    onImportLeaderboardJson(raw).getOrThrow()
                }
                res.onSuccess { total ->
                    Toast.makeText(context, "Imported! $total scores on board.", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Invalid leaderboard JSON.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val rankedBoard = remember(leaderboard, filterKeyCount, filterDiff, myRunsOnly, profile.id) {
        val filtered = leaderboard.filter { e ->
            (filterKeyCount == null || e.keyCount == filterKeyCount) &&
                (filterDiff == null || e.difficulty == filterDiff) &&
                (!myRunsOnly || e.playerId == profile.id)
        }
        rankEntries(filtered)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionHeader(
            eyebrow = "Worlds · Progression · High Scores",
            title = "Worlds & Ranks",
        )

        // 1. Anime Worlds Backdrop Selector
        GlassPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    EyebrowLabel("Stage Backdrops")
                    Text("10 Anime Worlds", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                FilterChip(
                    selected = settings.sceneOverride == "auto",
                    onClick = { onSettingsChange(settings.copy(sceneOverride = "auto")) },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Auto-Match", fontSize = 11.sp) },
                    modifier = Modifier.height(48.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VibeKey.entries.forEach { vibe ->
                    val selected = settings.sceneOverride == vibe.id
                    Box(
                        modifier = Modifier
                            .size(width = 164.dp, height = 104.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) vibe.accent else BorderSubtle,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { onSettingsChange(settings.copy(sceneOverride = vibe.id)) }
                            .testTag("world_card_${vibe.id}"),
                    ) {
                        Image(
                            painter = painterResource(vibe.imageRes),
                            contentDescription = vibe.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (selected) 0.92f else 0.65f),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(listOf(Color.Transparent, Ink.copy(alpha = 0.88f))),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = vibe.subtitle.uppercase(),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                color = vibe.accent,
                            )
                            Text(
                                text = vibe.label,
                                fontFamily = ChakraPetchFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // 2. Career Progression Card
        GlassPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    EyebrowLabel("Career Rank")
                    Text("Lv.${rank.level} · ${rank.title}", style = MaterialTheme.typography.titleLarge, color = rank.accent)
                }
                PillBadge("${career.xp} XP", NeonSoft)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { rank.progress01 },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = rank.accent,
                trackColor = Color.White.copy(alpha = 0.08f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${rank.currentIntoLevel} / ${rank.neededForNext} XP to Lv.${rank.level + 1}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = TextMuted,
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Runs", career.totalRuns.toString(), Modifier.weight(1f))
                MiniStat("Notes Hit", career.totalNotesHit.toString(), Modifier.weight(1f))
                MiniStat("Max Combo", career.bestComboEver.toString(), Modifier.weight(1f))
                MiniStat("FCs", career.fullCombos.toString(), Modifier.weight(1f))
            }
        }

        // 3. Local Leaderboard + Import/Export
        GlassPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    EyebrowLabel("Hall of Fame · ${profile.name}")
                    Text("Local Leaderboard", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                if (summary.bestRank != null) {
                    PillBadge("BEST #${summary.bestRank}", Gold)
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = myRunsOnly,
                    onClick = { myRunsOnly = !myRunsOnly },
                    label = { Text("My Runs", fontSize = 11.sp) },
                    modifier = Modifier.height(48.dp),
                )
                FilterChip(
                    selected = filterKeyCount == null,
                    onClick = { filterKeyCount = null },
                    label = { Text("All Keys", fontSize = 11.sp) },
                    modifier = Modifier.height(48.dp),
                )
                (3..8).forEach { k ->
                    FilterChip(
                        selected = filterKeyCount == k,
                        onClick = { filterKeyCount = if (filterKeyCount == k) null else k },
                        label = { Text("${k}K", fontSize = 11.sp) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Difficulty.entries.forEach { d ->
                    FilterChip(
                        selected = filterDiff == d,
                        onClick = { filterDiff = if (filterDiff == d) null else d },
                        label = { Text(d.gameKey, fontSize = 11.sp) },
                        modifier = Modifier.height(48.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = d.accent.copy(alpha = 0.2f),
                            selectedLabelColor = d.accent,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            if (rankedBoard.isEmpty()) {
                Text(
                    text = "Complete any ranked song to claim your spot on the leaderboard!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rankedBoard.take(25).forEach { ranked ->
                        val e = ranked.entry
                        Surface(
                            color = Ink700,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "#${ranked.rank}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ranked.rank <= 3) Gold else TextSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.width(34.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = e.trackTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${e.playerName} · ${e.keyCount}K ${e.difficulty.gameKey} · ${e.grade} ${formatAccuracy(e.accuracy)}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatScore(e.score),
                                        fontFamily = ChakraPetchFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = NeonSoft,
                                    )
                                    Text(
                                        text = "${e.maxCombo}x",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                    )
                                }
                                IconButton(
                                    onClick = { onReplayEntry(e) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Replay track", tint = Mint)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { exportLauncher.launch("ganamania-leaderboard.json") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    enabled = leaderboard.isNotEmpty(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("clear_leaderboard_button"),
                    border = BorderStroke(1.dp, Danger.copy(alpha = 0.45f)),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear leaderboard", tint = Danger, modifier = Modifier.size(18.dp))
                }
            }
        }

        // 4. Recent Run History
        if (career.history.isNotEmpty()) {
            GlassPanel {
                EyebrowLabel("Session Log")
                Text("Recent Runs", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    career.history.take(6).forEach { h ->
                        Surface(
                            color = Ink700,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PillBadge(h.record.grade, NeonSoft)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = h.trackTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${h.record.keyCount}K ${h.record.difficulty.gameKey} · ${formatAccuracy(h.record.accuracy)} · ${h.record.maxCombo}x",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatScore(h.record.score),
                                        fontFamily = ChakraPetchFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "+${h.xpEarned} XP",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = Mint,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = Ink800,
            title = {
                Text("Clear Leaderboard?", style = MaterialTheme.typography.titleLarge, color = Color.White)
            },
            text = {
                Text(
                    "This removes all saved leaderboard entries on this device. Your career XP and profile name stay intact.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearLeaderboard()
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Clear Scores", color = Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearConfirm = false },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Ink700)
            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontFamily = ChakraPetchFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
        Text(label.uppercase(), fontFamily = JetBrainsMonoFamily, fontSize = 8.5.sp, color = TextMuted)
    }
}
