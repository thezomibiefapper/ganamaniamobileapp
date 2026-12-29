package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ALL_LIBRARY_TRACKS
import com.example.data.CATALOG_AUDIO_TRACKS
import com.example.data.SYNTH_TRACKS
import com.example.model.BestRecord
import com.example.model.CrateId
import com.example.model.GameSettings
import com.example.model.Track
import com.example.model.bestKey
import com.example.model.formatScore
import com.example.model.formatTimeMs
import com.example.ui.components.CoverArt
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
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

private enum class DeckTab(val label: String) {
    ALL("All"),
    OFFLINE_SYNTH("Offline Synth"),
    ONLINE_CLIPS("Online Clips"),
    LOCAL("My Files"),
}

private enum class TrackSort(val label: String) {
    FEATURED("Featured"),
    BPM_HIGH("BPM ↓"),
    BPM_LOW("BPM ↑"),
    TITLE("A–Z"),
    BEST("Best Score"),
}

@Composable
fun SetlistScreen(
    settings: GameSettings,
    bests: Map<String, BestRecord>,
    favorites: Set<String>,
    importedTracks: List<Track>,
    previewTrackId: String?,
    onPlayTrack: (Track) -> Unit,
    onTogglePreview: (Track) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onImportAudioUri: (Uri) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var activeCrate by remember { mutableStateOf(CrateId.ALL) }
    var deckTab by remember { mutableStateOf(DeckTab.ALL) }
    var sortBy by remember { mutableStateOf(TrackSort.FEATURED) }
    var offlineOnly by remember { mutableStateOf(false) }
    var favsOnly by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportAudioUri(uri)
    }

    val displayedTracks = remember(
        search,
        activeCrate,
        deckTab,
        sortBy,
        offlineOnly,
        favsOnly,
        importedTracks,
        bests,
        favorites,
        settings.keyCount,
        settings.difficulty,
    ) {
        val base = when (deckTab) {
            DeckTab.ALL -> importedTracks + ALL_LIBRARY_TRACKS
            DeckTab.OFFLINE_SYNTH -> importedTracks + SYNTH_TRACKS
            DeckTab.ONLINE_CLIPS -> CATALOG_AUDIO_TRACKS
            DeckTab.LOCAL -> importedTracks
        }
        val q = search.trim().lowercase()
        val filtered = base.filter { t ->
            val matchesCrate = activeCrate == CrateId.ALL || t.crate == activeCrate
            val matchesOffline = !offlineOnly || t.isOfflineReady
            val matchesFav = !favsOnly || favorites.contains(t.id)
            val matchesQuery = q.isEmpty() ||
                t.title.lowercase().contains(q) ||
                t.artist.lowercase().contains(q) ||
                t.genre.lowercase().contains(q)
            matchesCrate && matchesOffline && matchesFav && matchesQuery
        }

        when (sortBy) {
            TrackSort.FEATURED -> filtered
            TrackSort.BPM_HIGH -> filtered.sortedByDescending { it.bpmHint }
            TrackSort.BPM_LOW -> filtered.sortedBy { it.bpmHint }
            TrackSort.TITLE -> filtered.sortedBy { it.title.lowercase() }
            TrackSort.BEST -> filtered.sortedByDescending {
                bests[bestKey(it.id, settings.keyCount, settings.difficulty)]?.score ?: -1
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionHeader(
                eyebrow = "186+ Charts · ${settings.keyCount}K ${settings.difficulty.gameKey}",
                title = "Music Setlist",
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val pool = (importedTracks + SYNTH_TRACKS).ifEmpty { ALL_LIBRARY_TRACKS }
                        onPlayTrack(pool.random())
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("setlist_random_offline_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    border = BorderStroke(1.dp, Neon.copy(alpha = 0.45f)),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Play random offline track", tint = NeonSoft, modifier = Modifier.size(20.dp))
                }
                Button(
                    onClick = { filePicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("setlist_import_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search songs, artists, BPM, anime…", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search", tint = TextSecondary) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Neon,
                unfocusedBorderColor = BorderSubtle,
                focusedContainerColor = Ink800,
                unfocusedContainerColor = Ink800,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setlist_search_input"),
        )

        Spacer(Modifier.height(8.dp))

        // Source Deck Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DeckTab.entries.forEach { tab ->
                val count = when (tab) {
                    DeckTab.ALL -> ALL_LIBRARY_TRACKS.size + importedTracks.size
                    DeckTab.OFFLINE_SYNTH -> SYNTH_TRACKS.size + importedTracks.size
                    DeckTab.ONLINE_CLIPS -> CATALOG_AUDIO_TRACKS.size
                    DeckTab.LOCAL -> importedTracks.size
                }
                FilterChip(
                    selected = deckTab == tab,
                    onClick = { deckTab = tab },
                    label = { Text("${tab.label} ($count)", fontSize = 12.sp) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("deck_tab_${tab.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Neon.copy(alpha = 0.2f),
                        selectedLabelColor = NeonSoft,
                    ),
                )
            }
        }

        // Quick Filters & Sort
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = offlineOnly,
                onClick = { offlineOnly = !offlineOnly },
                leadingIcon = { Icon(Icons.Rounded.OfflinePin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Offline Ready", fontSize = 11.sp) },
                modifier = Modifier.height(48.dp),
            )
            FilterChip(
                selected = favsOnly,
                onClick = { favsOnly = !favsOnly },
                leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Favorites (${favorites.size})", fontSize = 11.sp) },
                modifier = Modifier.height(48.dp),
            )
            TrackSort.entries.forEach { s ->
                FilterChip(
                    selected = sortBy == s,
                    onClick = { sortBy = s },
                    label = { Text(s.label, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp) },
                    modifier = Modifier.height(48.dp),
                )
            }
        }

        // Crate Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CrateId.entries.forEach { crate ->
                val sel = activeCrate == crate
                Surface(
                    onClick = { activeCrate = crate },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("crate_chip_${crate.id}"),
                    shape = RoundedCornerShape(50),
                    color = if (sel) crate.accent.copy(alpha = 0.2f) else Ink700,
                    border = BorderStroke(1.dp, if (sel) crate.accent else BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(crate.icon, color = crate.accent, fontSize = 13.sp)
                        Text(
                            text = crate.short,
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (sel) Color.White else TextSecondary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (displayedTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = TextMuted, modifier = Modifier.size(44.dp))
                    Text(
                        text = if (deckTab == DeckTab.LOCAL) {
                            "No local songs imported yet. Tap Import above to play MP3/WAV/M4A files offline."
                        } else {
                            "No tracks match your current filter."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    if (deckTab == DeckTab.LOCAL) {
                        OutlinedButton(onClick = { filePicker.launch(arrayOf("audio/*")) }, modifier = Modifier.height(48.dp)) {
                            Text("Choose Audio File")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                search = ""
                                activeCrate = CrateId.ALL
                                deckTab = DeckTab.ALL
                                offlineOnly = false
                                favsOnly = false
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("setlist_reset_filters_button"),
                        ) {
                            Text("Reset All Filters")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(displayedTracks, key = { it.id }) { track ->
                    val best = bests[bestKey(track.id, settings.keyCount, settings.difficulty)]
                    TrackRowCard(
                        track = track,
                        best = best,
                        isFavorite = favorites.contains(track.id),
                        isPreviewing = previewTrackId == track.id,
                        onPlay = { onPlayTrack(track) },
                        onTogglePreview = { onTogglePreview(track) },
                        onToggleFavorite = { onToggleFavorite(track.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackRowCard(
    track: Track,
    best: BestRecord?,
    isFavorite: Boolean,
    isPreviewing: Boolean,
    onPlay: () -> Unit,
    onTogglePreview: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .testTag("track_card_${track.id}"),
        color = Ink800,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (track.isOfflineReady) BorderSubtle else BorderStrong),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CoverArt(track = track, modifier = Modifier.size(58.dp), cornerRadius = 12.dp)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.artist} · ${track.bpmHint} BPM · ${formatTimeMs(track.durationMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillBadge(
                        text = if (track.isOfflineReady) "OFFLINE" else "ONLINE",
                        color = if (track.isOfflineReady) Mint else Gold,
                    )
                    if (best != null) {
                        PillBadge(
                            text = "${best.grade} · ${formatScore(best.score)}",
                            color = NeonSoft,
                        )
                    } else if (!track.badge.isNullOrBlank()) {
                        Text(
                            text = track.badge,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            IconButton(
                onClick = onTogglePreview,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("preview_button_${track.id}"),
            ) {
                Icon(
                    imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPreviewing) "Stop preview" else "Preview track",
                    tint = if (isPreviewing) Gold else NeonSoft,
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("favorite_button_${track.id}"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Favorite track",
                    tint = if (isFavorite) Rose else TextMuted,
                )
            }
        }
    }
}
