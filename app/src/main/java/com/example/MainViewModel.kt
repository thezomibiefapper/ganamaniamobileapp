package com.example

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioDeck
import com.example.audio.HitSoundEngine
import com.example.audio.MediaPlayerAudioDeck
import com.example.audio.SynthAudioDeck
import com.example.data.ALL_LIBRARY_TRACKS
import com.example.data.CATALOG_AUDIO_TRACKS
import com.example.data.PersistenceRepository
import com.example.data.SYNTH_TRACKS
import com.example.data.TUTORIAL_TRACK
import com.example.data.findSynthPreset
import com.example.data.pickVibe
import com.example.model.BestRecord
import com.example.model.CareerProfile
import com.example.model.CrateId
import com.example.model.GameSettings
import com.example.model.HitSoundPack
import com.example.model.LeaderboardEntry
import com.example.model.PlaybackKind
import com.example.model.PlayerProfile
import com.example.model.Track
import com.example.model.VibeKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val CUTE_ANIME_STREAM_IDS = setOf(
    "cat-1679278167", // Idol - YOASOBI
    "cat-1439324904", // Renai Circulation
    "cat-1647112151", // Suzume
    "cat-1628261505", // Mixed Nuts
    "cat-1600972221", // Zankyou Sanka
    "cat-1537785962", // Crossing Field - LiSA
    "cat-1542182776", // Yoru ni kakeru - YOASOBI
    "cat-1720332181", // Bling-Bang-Bang-Born
    "cat-1771603031", // Otonoke
    "cat-1548412550", // Dramaturgy
    "cat-1523038689", // Sparkle
    "cat-1531847485", // homura
)

val SPLASH_ANIME_TRACKS: List<Track> by lazy {
    val offlineAnime = SYNTH_TRACKS.filter {
        it.crate == CrateId.ANIME || it.vibe == VibeKey.SAKURA || it.vibe == VibeKey.STAGE
    }
    val curatedStreams = CATALOG_AUDIO_TRACKS.filter {
        it.id in CUTE_ANIME_STREAM_IDS || it.crate == CrateId.ANIME
    }
    (curatedStreams + offlineAnime).distinctBy { it.id }.ifEmpty { SYNTH_TRACKS.take(10) }
}

private val OFFLINE_ANIME_FALLBACKS: List<Track> by lazy {
    SYNTH_TRACKS.filter {
        it.crate == CrateId.ANIME || it.vibe == VibeKey.SAKURA || it.vibe == VibeKey.STAGE
    }.ifEmpty { SYNTH_TRACKS }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repository = PersistenceRepository(application)
    val hitSoundEngine = HitSoundEngine(application)

    val settings: StateFlow<GameSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GameSettings())

    val bests: StateFlow<Map<String, BestRecord>> = repository.bestsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val career: StateFlow<CareerProfile> = repository.careerFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, CareerProfile())

    val favorites: StateFlow<Set<String>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val leaderboard: StateFlow<List<LeaderboardEntry>> = repository.leaderboardFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val profile: StateFlow<PlayerProfile> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfile("guest-local", "Mobile Tapper"))

    private val _importedTracks = MutableStateFlow<List<Track>>(emptyList())
    val importedTracks: StateFlow<List<Track>> = _importedTracks.asStateFlow()

    private val _activeTrack = MutableStateFlow<Track?>(null)
    val activeTrack: StateFlow<Track?> = _activeTrack.asStateFlow()

    private val _previewTrackId = MutableStateFlow<String?>(null)
    val previewTrackId: StateFlow<String?> = _previewTrackId.asStateFlow()

    private val _splashTrack = MutableStateFlow(SPLASH_ANIME_TRACKS.random())
    val splashTrack: StateFlow<Track> = _splashTrack.asStateFlow()

    private val _splashMusicEnabled = MutableStateFlow(true)
    val splashMusicEnabled: StateFlow<Boolean> = _splashMusicEnabled.asStateFlow()

    private var previewDeck: AudioDeck? = null
    private var previewJob: Job? = null
    private var splashDeck: AudioDeck? = null
    private var splashJob: Job? = null

    init {
        viewModelScope.launch {
            settings.collect { s ->
                hitSoundEngine.configure(s.hitSoundPack, s.hitSoundVolume, muted = false)
                splashDeck?.setVolume((s.masterVolume / 100f * 0.68f).coerceIn(0f, 1f))
            }
        }
    }

    fun updateSettings(next: GameSettings) {
        viewModelScope.launch { repository.saveSettings(next) }
    }

    fun updatePlayerName(name: String) {
        val clean = name.trim().take(24).ifBlank { "Mobile Tapper" }
        val current = profile.value
        viewModelScope.launch { repository.saveProfile(current.copy(name = clean)) }
    }

    fun toggleFavorite(trackId: String) {
        viewModelScope.launch { repository.toggleFavorite(trackId) }
    }

    fun startTrack(track: Track) {
        stopSplashMusic()
        stopPreview()
        _activeTrack.value = track
    }

    fun closeTrack() {
        _activeTrack.value = null
    }

    fun startTutorial() {
        startTrack(TUTORIAL_TRACK)
    }

    fun previewHitSoundPack(pack: HitSoundPack, volume: Int) {
        hitSoundEngine.configure(pack, volume, muted = false)
        hitSoundEngine.playHit(com.example.model.Judge.PERFECT, 1)
    }

    fun ensureSplashMusicPlaying() {
        if (!_splashMusicEnabled.value || _activeTrack.value != null) return
        if (splashDeck != null || splashJob?.isActive == true) return
        playSplashTrackInternal(_splashTrack.value)
    }

    fun nextRandomSplashSong() {
        val current = _splashTrack.value
        val next = SPLASH_ANIME_TRACKS.filter { it.id != current.id }.randomOrNull() ?: SPLASH_ANIME_TRACKS.first()
        _splashTrack.value = next
        if (_splashMusicEnabled.value && _activeTrack.value == null) {
            playSplashTrackInternal(next)
        }
    }

    fun toggleSplashMusic() {
        val nextEnabled = !_splashMusicEnabled.value
        _splashMusicEnabled.value = nextEnabled
        if (nextEnabled) {
            playSplashTrackInternal(_splashTrack.value)
        } else {
            stopSplashMusic()
        }
    }

    fun stopSplashMusic() {
        splashJob?.cancel()
        splashJob = null
        runCatching { splashDeck?.destroy() }
        splashDeck = null
    }

    private fun playSplashTrackInternal(track: Track) {
        stopSplashMusic()
        if (!_splashMusicEnabled.value || _activeTrack.value != null) return
        splashJob = viewModelScope.launch {
            try {
                val deck = createDeckForTrack(track) {
                    viewModelScope.launch { nextRandomSplashSong() }
                }
                if (!_splashMusicEnabled.value || _activeTrack.value != null || _splashTrack.value.id != track.id) {
                    deck.destroy()
                    return@launch
                }
                splashDeck = deck
                deck.setVolume((settings.value.masterVolume / 100f * 0.68f).coerceIn(0f, 1f))
                if (track.playbackKind == PlaybackKind.SYNTH) deck.seek(2.0)
                deck.play()
            } catch (_: Throwable) {
                // Fallback automatically to an offline cute anime synth track if stream is unavailable
                val fallback = OFFLINE_ANIME_FALLBACKS.filter { it.id != track.id }.randomOrNull()
                    ?: OFFLINE_ANIME_FALLBACKS.first()
                _splashTrack.value = fallback
                try {
                    val synthDeck = SynthAudioDeck(findSynthPreset(fallback.synthPresetId)) {
                        viewModelScope.launch { nextRandomSplashSong() }
                    }
                    if (!_splashMusicEnabled.value || _activeTrack.value != null) {
                        synthDeck.destroy()
                        return@launch
                    }
                    splashDeck = synthDeck
                    synthDeck.setVolume((settings.value.masterVolume / 100f * 0.68f).coerceIn(0f, 1f))
                    synthDeck.seek(2.0)
                    synthDeck.play()
                } catch (_: Throwable) {
                    stopSplashMusic()
                }
            }
        }
    }

    private suspend fun createDeckForTrack(track: Track, onEnded: () -> Unit): AudioDeck = when (track.playbackKind) {
        PlaybackKind.SYNTH -> {
            val preset = findSynthPreset(track.synthPresetId)
            SynthAudioDeck(preset, onEnded = onEnded)
        }
        PlaybackKind.AUDIO_STREAM -> {
            MediaPlayerAudioDeck.createFromUrlOrUri(
                context = getApplication(),
                url = track.audioUrl,
                localUri = null,
                fallbackDurationMs = track.durationMs.toDouble(),
                label = "Anime Splash Radio",
                onEnded = onEnded,
            )
        }
        PlaybackKind.LOCAL_URI -> {
            MediaPlayerAudioDeck.createFromUrlOrUri(
                context = getApplication(),
                url = null,
                localUri = Uri.parse(track.localUri),
                fallbackDurationMs = track.durationMs.toDouble(),
                label = "Local Splash",
                onEnded = onEnded,
            )
        }
    }

    fun togglePreview(track: Track) {
        stopSplashMusic()
        if (_previewTrackId.value == track.id) {
            stopPreview()
            return
        }
        stopPreview()
        _previewTrackId.value = track.id
        previewJob = viewModelScope.launch {
            try {
                val deck: AudioDeck = when (track.playbackKind) {
                    PlaybackKind.SYNTH -> {
                        val preset = findSynthPreset(track.synthPresetId)
                        SynthAudioDeck(preset) {
                            viewModelScope.launch { stopPreview() }
                        }
                    }
                    PlaybackKind.AUDIO_STREAM -> {
                        MediaPlayerAudioDeck.createFromUrlOrUri(
                            context = getApplication(),
                            url = track.audioUrl,
                            localUri = null,
                            fallbackDurationMs = track.durationMs.toDouble(),
                            label = "Stream Preview",
                            onEnded = { viewModelScope.launch { stopPreview() } },
                        )
                    }
                    PlaybackKind.LOCAL_URI -> {
                        MediaPlayerAudioDeck.createFromUrlOrUri(
                            context = getApplication(),
                            url = null,
                            localUri = Uri.parse(track.localUri),
                            fallbackDurationMs = track.durationMs.toDouble(),
                            label = "Local Preview",
                            onEnded = { viewModelScope.launch { stopPreview() } },
                        )
                    }
                }
                if (_previewTrackId.value != track.id) {
                    deck.destroy()
                    return@launch
                }
                previewDeck = deck
                deck.setVolume((settings.value.masterVolume / 100f).coerceIn(0f, 1f))
                if (track.playbackKind == PlaybackKind.SYNTH) deck.seek(2.0)
                deck.play()
            } catch (_: Throwable) {
                stopPreview()
            }
        }
    }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
        previewDeck?.destroy()
        previewDeck = null
        _previewTrackId.value = null
    }

    fun importLocalAudioUri(uri: Uri, autoPlay: Boolean = true) {
        val ctx = getApplication<Application>()
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        var displayName = "Imported Song"
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    displayName = cursor.getString(idx)?.substringBeforeLast('.')?.ifBlank { "Imported Song" } ?: "Imported Song"
                }
            }
        }

        var durationMs = 120_000
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(ctx, uri)
            val dStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durationMs = dStr?.toIntOrNull()?.coerceAtLeast(10_000) ?: 120_000
        } catch (_: Throwable) {
        } finally {
            try { mmr.release() } catch (_: Throwable) {}
        }

        val track = Track(
            id = "local-${uri.toString().hashCode()}",
            title = displayName,
            artist = "Device Audio File",
            artUrl = "",
            playbackKind = PlaybackKind.LOCAL_URI,
            localUri = uri.toString(),
            vibe = pickVibe(displayName, "Device Audio", "Local"),
            crate = CrateId.RHYTHM,
            genre = "On-Device Audio",
            badge = "Offline Local File",
            durationMs = durationMs,
            bpmHint = 128,
            isOfflineReady = true,
        )
        _importedTracks.value = listOf(track) + _importedTracks.value.filterNot { it.id == track.id }
        if (autoPlay) startTrack(track)
    }

    fun replayLeaderboardEntry(entry: LeaderboardEntry, onOpenTrackSettings: (Track) -> Unit) {
        val found = (_importedTracks.value + ALL_LIBRARY_TRACKS).firstOrNull { it.id == entry.trackId } ?: return
        val cur = settings.value
        updateSettings(cur.copy(keyCount = entry.keyCount, difficulty = entry.difficulty))
        onOpenTrackSettings(found)
    }

    fun clearLeaderboard() {
        viewModelScope.launch { repository.clearLeaderboard() }
    }

    suspend fun exportLeaderboardJson(): String = repository.exportLeaderboardJson()

    suspend fun importLeaderboardJson(raw: String): Result<Int> = repository.importLeaderboardJson(raw)

    override fun onCleared() {
        stopSplashMusic()
        stopPreview()
        hitSoundEngine.release()
        super.onCleared()
    }
}
