package com.example.data

import com.example.model.CrateId
import com.example.model.PlaybackKind
import com.example.model.SynthPreset
import com.example.model.SynthStyle
import com.example.model.Track
import com.example.model.VibeKey

private fun itunesAudio(tail: String): String =
    "https://audio-ssl.itunes.apple.com/itunes-assets/$tail"

fun hashString(input: String): UInt {
    var h = 2166136261u
    for (i in input.indices) {
        h = h xor input[i].code.toUInt()
        h *= 16777619u
    }
    return h
}

fun estimatedBpmForTrack(id: String, crate: CrateId? = null, explicitBpm: Int? = null): Int {
    if (explicitBpm != null && explicitBpm > 0) return explicitBpm
    val h = (hashString(id) % 100000u).toInt()
    return when (crate) {
        CrateId.CHILL -> 84 + (h % 32)
        CrateId.PHONK -> 126 + (h % 34)
        CrateId.RHYTHM -> 156 + (h % 42)
        CrateId.PIANO -> 132 + (h % 48)
        CrateId.XQC -> 128 + (h % 48)
        else -> 118 + (h % 52)
    }
}

private val VIBE_FALLBACK = listOf(
    VibeKey.NEON,
    VibeKey.STAGE,
    VibeKey.SAKURA,
    VibeKey.ALLEY,
    VibeKey.SHRINE,
    VibeKey.SUNSET,
    VibeKey.SHIBUYA,
    VibeKey.COSMOS,
    VibeKey.OCEAN,
    VibeKey.SNOW,
)

fun pickVibe(title: String, artist: String, genre: String = ""): VibeKey {
    val text = "$title $artist $genre".lowercase()
    return when {
        Regex("(cosmos|nebula|space|star|galaxy|orbit|lunar|eclipse|comet)").containsMatchIn(text) -> VibeKey.COSMOS
        Regex("(snow|winter|frost|ice|yuki|crystal|christmas|blizzard)").containsMatchIn(text) -> VibeKey.SNOW
        Regex("(ocean|sea|wave|beach|shore|nami|tide|summer|aqua|lagoon)").containsMatchIn(text) -> VibeKey.OCEAN
        Regex("(shibuya|tokyo|city|crossing|metropolis|district|arcade|street)").containsMatchIn(text) -> VibeKey.SHIBUYA
        Regex("(shrine|spirit|torii|aurora|lantern|myth|forest|kami|prayer)").containsMatchIn(text) -> VibeKey.SHRINE
        Regex("(sakura|hanami|love|romance|kawaii|petal|blossom|circulation|uta|vocaloid|miku)").containsMatchIn(text) -> VibeKey.SAKURA
        Regex("(phonk|drift|rock|metal|punk|funk|trap|rap|hard|rage|drill)").containsMatchIn(text) -> VibeKey.ALLEY
        Regex("(sunset|golden|acoustic|lofi|chill|city pop|morning|cloud|dusk|amber)").containsMatchIn(text) -> VibeKey.SUNSET
        Regex("(piano|etude|sonata|campanella|chopin|liszt|symphony|concert|idol|stage|recital)").containsMatchIn(text) -> VibeKey.STAGE
        Regex("(j-pop|anime|electronic|dance|edm|synth|neon|xqc|hyper|bass)").containsMatchIn(text) -> VibeKey.NEON
        else -> VIBE_FALLBACK[(hashString(text) % VIBE_FALLBACK.size.toUInt()).toInt()]
    }
}

val SYNTH_PRESETS: List<SynthPreset> = listOf(
    SynthPreset(
        id = "synth-xqc-overdrive",
        title = "JUICER PROTOCOL // 6 CONSOLES",
        artist = "Gana Synth Lab",
        bpm = 148,
        durationMs = 98_000,
        rootMidi = 57,
        scale = listOf(0, 2, 3, 5, 7, 8, 10, 12, 14, 15),
        progression = listOf(listOf(0, 2, 4), listOf(5, 0, 2), listOf(3, 5, 0), listOf(4, 6, 1)),
        melodySeed = 9011L,
        style = SynthStyle.CYBER,
        vibe = VibeKey.NEON,
        crate = CrateId.XQC,
        genre = "Hyper-Electro",
        badge = "Offline Synth Original",
    ),
    SynthPreset(
        id = "synth-sakura-storm",
        title = "Senbon Petals at Midnight",
        artist = "Kitsune Circuit",
        bpm = 164,
        durationMs = 108_000,
        rootMidi = 62,
        scale = listOf(0, 2, 3, 7, 8, 12, 14, 15, 19),
        progression = listOf(listOf(0, 2, 3), listOf(4, 1, 3), listOf(2, 4, 0), listOf(3, 4, 2)),
        melodySeed = 4412L,
        style = SynthStyle.SAKURA,
        vibe = VibeKey.SAKURA,
        crate = CrateId.ANIME,
        genre = "J-Core Synth",
        badge = "Offline Synth Original",
    ),
    SynthPreset(
        id = "synth-grand-etude",
        title = "Nocturne Op. 88: Glass Virtuoso",
        artist = "Atelier Clavier",
        bpm = 156,
        durationMs = 112_000,
        rootMidi = 60,
        scale = listOf(0, 2, 3, 5, 7, 8, 11, 12, 14, 15, 17, 19),
        progression = listOf(listOf(0, 2, 4), listOf(3, 5, 0), listOf(4, 6, 1), listOf(0, 4, 7)),
        melodySeed = 7781L,
        style = SynthStyle.PIANO,
        vibe = VibeKey.STAGE,
        crate = CrateId.PIANO,
        genre = "Classical Virtuoso",
        badge = "8K Showcase",
    ),
    SynthPreset(
        id = "synth-boss-ascension",
        title = "STARLIGHT SERAPH // 190 BPM",
        artist = "Aetherial Core",
        bpm = 190,
        durationMs = 115_000,
        rootMidi = 58,
        scale = listOf(0, 2, 3, 5, 7, 8, 10, 12, 14, 15, 17),
        progression = listOf(listOf(0, 2, 4), listOf(5, 7, 2), listOf(3, 5, 7), listOf(6, 1, 4)),
        melodySeed = 1337L,
        style = SynthStyle.BOSS,
        vibe = VibeKey.STAGE,
        crate = CrateId.RHYTHM,
        genre = "Artcore Speed",
        badge = "Boss Chart",
    ),
    SynthPreset(
        id = "synth-touge-drift",
        title = "SHIBUYA DRIFT COWBELL",
        artist = "Phonk Ghost 99",
        bpm = 134,
        durationMs = 92_000,
        rootMidi = 53,
        scale = listOf(0, 1, 5, 7, 8, 12, 13, 17),
        progression = listOf(listOf(0, 3, 5), listOf(0, 4, 5), listOf(1, 3, 5), listOf(0, 2, 3)),
        melodySeed = 6602L,
        style = SynthStyle.PHONK,
        vibe = VibeKey.ALLEY,
        crate = CrateId.PHONK,
        genre = "Drift Phonk",
    ),
    SynthPreset(
        id = "synth-aurora-torii",
        title = "Lanterns of Mount Kurama",
        artist = "Hotaru Ensemble",
        bpm = 142,
        durationMs = 104_000,
        rootMidi = 64,
        scale = listOf(0, 2, 5, 7, 9, 12, 14, 17, 19),
        progression = listOf(listOf(0, 2, 3), listOf(4, 0, 2), listOf(1, 3, 4), listOf(2, 4, 0)),
        melodySeed = 3129L,
        style = SynthStyle.SAKURA,
        vibe = VibeKey.SHRINE,
        crate = CrateId.ANIME,
        genre = "Spirit Trance",
    ),
    SynthPreset(
        id = "synth-cyber-horizon",
        title = "Outrun 2099: Rain on Chrome",
        artist = "Vector Midnight",
        bpm = 126,
        durationMs = 100_000,
        rootMidi = 55,
        scale = listOf(0, 2, 3, 5, 7, 10, 12, 14, 15),
        progression = listOf(listOf(0, 2, 4), listOf(5, 0, 2), listOf(3, 5, 7), listOf(4, 6, 1)),
        melodySeed = 5520L,
        style = SynthStyle.CYBER,
        vibe = VibeKey.NEON,
        crate = CrateId.ELECTRONIC,
        genre = "Darksynth",
    ),
    SynthPreset(
        id = "synth-rooftop-amber",
        title = "Last Train Past Ikebukuro",
        artist = "Golden Hour Tape",
        bpm = 98,
        durationMs = 95_000,
        rootMidi = 60,
        scale = listOf(0, 2, 4, 7, 9, 11, 12, 14, 16),
        progression = listOf(listOf(0, 2, 5), listOf(3, 5, 0), listOf(1, 3, 4), listOf(4, 6, 2)),
        melodySeed = 2048L,
        style = SynthStyle.CHILL,
        vibe = VibeKey.SUNSET,
        crate = CrateId.CHILL,
        genre = "Lo-Fi Jazzhop",
    ),
    SynthPreset(
        id = "synth-winter-cascade",
        title = "Cascade in C# Minor",
        artist = "Atelier Clavier",
        bpm = 168,
        durationMs = 106_000,
        rootMidi = 61,
        scale = listOf(0, 2, 3, 5, 7, 8, 11, 12, 14, 15, 19),
        progression = listOf(listOf(0, 2, 4), listOf(4, 6, 1), listOf(5, 0, 2), listOf(3, 5, 0)),
        melodySeed = 8821L,
        style = SynthStyle.PIANO,
        vibe = VibeKey.SHRINE,
        crate = CrateId.PIANO,
        genre = "Romantic Etude",
    ),
    SynthPreset(
        id = "synth-quantum-break",
        title = "QUANTUM CHORDJACK",
        artist = "Gana Synth Lab",
        bpm = 176,
        durationMs = 110_000,
        rootMidi = 56,
        scale = listOf(0, 2, 3, 5, 7, 8, 10, 12, 14, 15),
        progression = listOf(listOf(0, 2, 4), listOf(3, 5, 7), listOf(5, 7, 9), listOf(4, 6, 8)),
        melodySeed = 7331L,
        style = SynthStyle.BOSS,
        vibe = VibeKey.ALLEY,
        crate = CrateId.RHYTHM,
        genre = "Hardcore Tech",
    ),
    SynthPreset(
        id = "synth-chat-spam",
        title = "777 // CHAT VELOCITY",
        artist = "Streamline DnB",
        bpm = 174,
        durationMs = 96_000,
        rootMidi = 55,
        scale = listOf(0, 2, 4, 7, 9, 12, 14, 16, 19),
        progression = listOf(listOf(0, 2, 3), listOf(4, 0, 3), listOf(1, 3, 5), listOf(2, 4, 6)),
        melodySeed = 7777L,
        style = SynthStyle.CYBER,
        vibe = VibeKey.STAGE,
        crate = CrateId.XQC,
        genre = "Liquid Drum & Bass",
    ),
    SynthPreset(
        id = "synth-velvet-citypop",
        title = "Bayshore Freeway 1984",
        artist = "Neon Cassette",
        bpm = 118,
        durationMs = 98_000,
        rootMidi = 63,
        scale = listOf(0, 2, 4, 5, 7, 9, 11, 12, 14),
        progression = listOf(listOf(3, 5, 7), listOf(4, 6, 1), listOf(2, 4, 6), listOf(5, 0, 2)),
        melodySeed = 1984L,
        style = SynthStyle.CHILL,
        vibe = VibeKey.SUNSET,
        crate = CrateId.GLOBAL,
        genre = "Future Funk",
    ),
    SynthPreset(
        id = "synth-obsidian-blade",
        title = "OBSIDIAN REAPER",
        artist = "Nightshade Phonk",
        bpm = 145,
        durationMs = 94_000,
        rootMidi = 52,
        scale = listOf(0, 1, 5, 7, 8, 12, 13, 17),
        progression = listOf(listOf(0, 2, 3), listOf(0, 3, 4), listOf(1, 2, 4), listOf(0, 2, 5)),
        melodySeed = 6161L,
        style = SynthStyle.PHONK,
        vibe = VibeKey.ALLEY,
        crate = CrateId.PHONK,
        genre = "Cyber Phonk",
    ),
    SynthPreset(
        id = "synth-prism-valkyrie",
        title = "Valkyrie of the Seventh Key",
        artist = "Aetherial Core",
        bpm = 182,
        durationMs = 118_000,
        rootMidi = 59,
        scale = listOf(0, 2, 3, 5, 7, 8, 11, 12, 14, 15, 17, 19),
        progression = listOf(listOf(0, 2, 4), listOf(5, 7, 9), listOf(3, 5, 7), listOf(4, 6, 8)),
        melodySeed = 9942L,
        style = SynthStyle.BOSS,
        vibe = VibeKey.STAGE,
        crate = CrateId.RHYTHM,
        genre = "Symphonic Speedcore",
    ),
    SynthPreset(
        id = "synth-crystal-rain",
        title = "Konbini Umbrella at 2 AM",
        artist = "Golden Hour Tape",
        bpm = 92,
        durationMs = 90_000,
        rootMidi = 58,
        scale = listOf(0, 2, 4, 7, 9, 12, 14, 16),
        progression = listOf(listOf(0, 2, 4), listOf(3, 5, 0), listOf(1, 3, 5), listOf(4, 6, 1)),
        melodySeed = 2026L,
        style = SynthStyle.CHILL,
        vibe = VibeKey.NEON,
        crate = CrateId.CHILL,
        genre = "Chillwave",
    ),
    SynthPreset(
        id = "synth-hyper-nova",
        title = "SOLAR FLARE ARPEGGIO",
        artist = "Vector Midnight",
        bpm = 138,
        durationMs = 102_000,
        rootMidi = 60,
        scale = listOf(0, 2, 4, 5, 7, 9, 11, 12, 14, 16),
        progression = listOf(listOf(0, 2, 4), listOf(4, 6, 1), listOf(5, 0, 2), listOf(3, 5, 0)),
        melodySeed = 4096L,
        style = SynthStyle.CYBER,
        vibe = VibeKey.STAGE,
        crate = CrateId.ELECTRONIC,
        genre = "Progressive Synth",
    ),
)

private val BATCH2_NAMES = listOf(
    "Neon Cascade", "Sakura Circuit", "Cyber Sonata", "Lunar Anthem", "Solar Drift",
    "Crystal Protocol", "Ember Mirage", "Aurora Walker", "Velvet Horizon", "Turbo Bloom",
    "Midnight Requiem", "Prism Engine", "Ghost Frequency", "Silver Tempest", "Thunder Garden",
    "Frozen Circuit", "Radiant Vice", "Obsidian Waltz", "Starlight Vector", "Hyper Fragrance",
    "Neon Samurai", "Sakura Voltage", "Cyber Kintsugi", "Lunar Parallax", "Solar Onmyoji",
    "Crystal Typhoon", "Ember District", "Aurora Kaidan", "Velvet Overdrive", "Turbo Shibuya",
    "Midnight Hanabi", "Prism Lotus", "Ghost Sumire", "Silver Oni", "Thunder Kitsune",
    "Frozen Yuki Drive", "Radiant Kinetic", "Obsidian Ronin", "Starlight Hanami", "Hyper Kogane",
    "Neon Kirin", "Sakura Tempo", "Cyber Wagakki", "Lunar Yozora", "Solar Raimei",
    "Crystal Sumibi", "Ember Kagerou", "Aurora Sekai", "Velvet Muse", "Turbo Kaminari",
    "Midnight Sonnet", "Prism Dial", "Ghost Wave", "Silver Lining", "Thunder Arc",
    "Frozen Meridian", "Radiant Pulse", "Obsidian Tide", "Starlight Echo", "Hyperion Drift",
    "Neon Reverie", "Sakura Afterglow", "Cyber Lullaby", "Lunar Fever", "Solar Vortex",
    "Crystal Whirl", "Ember Dynasty", "Aurora Sprint", "Velvet Nova", "Turbo Zenith",
    "Midnight Sapphire", "Prism Zero", "Ghost Alloy", "Silver Halide", "Thunder Melody",
    "Frozen Zen", "Radiant Halo", "Obsidian Skyline", "Starlight Chorus", "Hyper Velocity",
    "Neon Odyssey", "Sakura Firefly", "Cyber Cathedral", "Lunar Samurai", "Solar Blossom",
    "Crystal Overpass", "Ember Signal", "Aurora Palace", "Velvet Spiral", "Turbo Dragon",
    "Midnight Arcade", "Prism Sanctuary", "Ghost Lantern", "Silver Comet", "Thunder District",
    "Frozen Iris", "Radiant Mirai", "Obsidian Beat", "Starlight Groove", "Hyper Mantra",
)

private val BATCH2_ARTISTS = listOf(
    "Vector Midnight", "Kitsune Circuit", "Aetherial Core", "Phonk Ghost 99",
    "Atelier Clavier", "Golden Hour Tape", "Neon Cassette", "Streamline DnB",
    "Nightshade Phonk", "Hotaru Ensemble",
)

private val STYLE_BY_CRATE = mapOf(
    CrateId.XQC to SynthStyle.CYBER,
    CrateId.ANIME to SynthStyle.SAKURA,
    CrateId.RHYTHM to SynthStyle.BOSS,
    CrateId.PIANO to SynthStyle.PIANO,
    CrateId.PHONK to SynthStyle.PHONK,
    CrateId.ELECTRONIC to SynthStyle.CYBER,
    CrateId.CHILL to SynthStyle.CHILL,
    CrateId.GLOBAL to SynthStyle.CYBER,
)

private val GENRE_BY_CRATE = mapOf(
    CrateId.XQC to listOf("Streamer DnB", "Hype Electro", "Juicer Breaks"),
    CrateId.ANIME to listOf("J-Core Synth", "Spirit Trance", "Sakura Bass"),
    CrateId.RHYTHM to listOf("Artcore Speed", "Hardcore Tech", "Boss Rush"),
    CrateId.PIANO to listOf("Classical Virtuoso", "Romantic Etude", "Recital Cut"),
    CrateId.PHONK to listOf("Drift Phonk", "Cyber Phonk", "Midnight Cowbell"),
    CrateId.ELECTRONIC to listOf("Darksynth", "Progressive Synth", "Nightdrive Electro"),
    CrateId.CHILL to listOf("Lo-Fi Jazzhop", "Chillwave", "City Pop Synth"),
    CrateId.GLOBAL to listOf("Future Funk", "Stadium Electro", "Retro Arcade"),
)

private val SCALES = mapOf(
    SynthStyle.CYBER to listOf(0, 2, 3, 5, 7, 8, 10, 12, 14, 15),
    SynthStyle.PIANO to listOf(0, 2, 3, 5, 7, 8, 11, 12, 14, 15, 17, 19),
    SynthStyle.PHONK to listOf(0, 1, 5, 7, 8, 12, 13, 17),
    SynthStyle.SAKURA to listOf(0, 2, 3, 7, 8, 12, 14, 15, 19),
    SynthStyle.BOSS to listOf(0, 2, 3, 5, 7, 8, 10, 12, 14, 15, 17),
    SynthStyle.CHILL to listOf(0, 2, 4, 7, 9, 11, 12, 14, 16),
)

private val PROGRESSIONS = listOf(
    listOf(listOf(0, 2, 4), listOf(5, 0, 2), listOf(3, 5, 0), listOf(4, 6, 1)),
    listOf(listOf(0, 2, 3), listOf(4, 1, 3), listOf(2, 4, 0), listOf(3, 4, 2)),
    listOf(listOf(0, 2, 4), listOf(4, 6, 1), listOf(5, 0, 2), listOf(3, 5, 7)),
    listOf(listOf(3, 5, 7), listOf(4, 6, 1), listOf(2, 4, 6), listOf(5, 0, 2)),
    listOf(listOf(0, 2, 4), listOf(3, 5, 7), listOf(5, 7, 9), listOf(4, 6, 8)),
    listOf(listOf(0, 2, 3), listOf(0, 3, 4), listOf(1, 2, 4), listOf(0, 2, 5)),
)

private val VIBE_BY_CRATE = mapOf(
    CrateId.XQC to listOf(VibeKey.NEON, VibeKey.SHIBUYA, VibeKey.STAGE),
    CrateId.ANIME to listOf(VibeKey.SAKURA, VibeKey.SHRINE, VibeKey.SNOW),
    CrateId.RHYTHM to listOf(VibeKey.STAGE, VibeKey.COSMOS, VibeKey.ALLEY),
    CrateId.PIANO to listOf(VibeKey.STAGE, VibeKey.SUNSET, VibeKey.OCEAN),
    CrateId.PHONK to listOf(VibeKey.ALLEY, VibeKey.SHIBUYA, VibeKey.NEON),
    CrateId.ELECTRONIC to listOf(VibeKey.NEON, VibeKey.COSMOS, VibeKey.SHIBUYA),
    CrateId.CHILL to listOf(VibeKey.OCEAN, VibeKey.SUNSET, VibeKey.SNOW),
    CrateId.GLOBAL to listOf(VibeKey.SHIBUYA, VibeKey.OCEAN, VibeKey.COSMOS),
)

private val CRATE_CYCLE = listOf(
    CrateId.ELECTRONIC,
    CrateId.ANIME,
    CrateId.RHYTHM,
    CrateId.PIANO,
    CrateId.PHONK,
    CrateId.CHILL,
    CrateId.XQC,
    CrateId.GLOBAL,
)

private fun buildBatch2Preset(index: Int, title: String): SynthPreset {
    val seed = hashString("$title::$index")
    val crate = CRATE_CYCLE[index % CRATE_CYCLE.size]
    val style = STYLE_BY_CRATE.getValue(crate)
    val scale = SCALES.getValue(style)
    val progression = PROGRESSIONS[(seed % PROGRESSIONS.size.toUInt()).toInt()]
    val vibeBank = VIBE_BY_CRATE.getValue(crate)
    val vibe = vibeBank[(seed % vibeBank.size.toUInt()).toInt()]
    val genres = GENRE_BY_CRATE.getValue(crate)
    val genre = genres[((seed shr 3) % genres.size.toUInt()).toInt()]
    val sInt = (seed % 100000u).toInt()
    val baseBpm = when (style) {
        SynthStyle.BOSS -> 168 + (sInt % 26)
        SynthStyle.PHONK -> 124 + (sInt % 26)
        SynthStyle.CHILL -> 88 + (sInt % 24)
        SynthStyle.PIANO -> 138 + (sInt % 40)
        else -> 122 + (sInt % 34)
    }
    return SynthPreset(
        id = "synth2-${(index + 1).toString().padStart(3, '0')}",
        title = title,
        artist = BATCH2_ARTISTS[((seed shr 5) % BATCH2_ARTISTS.size.toUInt()).toInt()],
        bpm = baseBpm,
        durationMs = 72_000 + (sInt % 46) * 1000,
        rootMidi = 52 + (sInt % 13),
        scale = scale,
        progression = progression,
        melodySeed = (seed xor 0x5f3759dfu).toLong(),
        style = style,
        vibe = vibe,
        crate = crate,
        genre = genre,
        badge = "Synth Pack II",
    )
}

val BATCH2_PRESETS: List<SynthPreset> = BATCH2_NAMES.mapIndexed { i, title -> buildBatch2Preset(i, title) }

val ALL_SYNTH_PRESETS: List<SynthPreset> = SYNTH_PRESETS + BATCH2_PRESETS

private fun presetToTrack(p: SynthPreset): Track = Track(
    id = p.id,
    title = p.title,
    artist = p.artist,
    artUrl = "",
    playbackKind = PlaybackKind.SYNTH,
    synthPresetId = p.id,
    vibe = p.vibe,
    crate = p.crate,
    genre = p.genre,
    badge = p.badge ?: "Synth Original",
    durationMs = p.durationMs,
    bpmHint = p.bpm,
    isOfflineReady = true,
)

private data class RawCat(
    val id: String,
    val t: String,
    val a: String,
    val art: String,
    val au: String,
    val g: String,
    val d: Int,
    val c: CrateId,
    val v: VibeKey,
    val b: String? = null,
)

private val RAW_CATALOG_ITEMS = listOf(
    RawCat("xqc-corecore", "xQc corecore", "JettSett", "https://is1-ssl.mzstatic.com/image/thumb/Music126/v4/81/2e/13/812e1325-9c4c-af0a-d581-7655db1dc22b/artwork.jpg/600x600bb.jpg", "AudioPreview126/v4/fc/44/af/fc44aff3-41a8-b50a-6c57-64489bab3a04/mzaf_16839081600841098914.plus.aac.p.m4a", "Downtempo", 102799, CrateId.XQC, VibeKey.NEON, "xQc Starter"),
    RawCat("cat-1710867019", "xQc hopecore", "JettSett", "https://is1-ssl.mzstatic.com/image/thumb/Music126/v4/22/d8/c7/22d8c794-410c-a99a-7aeb-29e638e5dc4f/artwork.jpg/600x600bb.jpg", "AudioPreview116/v4/62/d6/cc/62d6cc94-c3eb-5911-150a-75b1bed8b094/mzaf_8192820924798487979.plus.aac.p.m4a", "Downtempo", 164125, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1800406410", "XQC FUNK", "TOXIUM, RezaDead & Mxnvra", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/f9/37/45/f937459e-e376-e2e3-0903-60c77e43f3be/325401.jpg/600x600bb.jpg", "AudioPreview221/v4/80/a2/f6/80a2f651-53da-645e-3eaf-9e2f445ec4db/mzaf_13942629959312693451.plus.aac.p.m4a", "Funk", 72466, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1600792002", "Give 'Em the Love", "xqcL", "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/39/b6/55/39b655dd-f60c-1425-6e7d-2e91b40fb2ce/artwork.jpg/600x600bb.jpg", "AudioPreview126/v4/af/1c/97/af1c975c-991f-cf7f-d046-d7ef621eef07/mzaf_11152883542350817656.plus.aac.p.m4a", "Electronica", 146895, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1561922202", "Feeling xqcL", "Row Sauce Studios", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/f5/d1/0f/f5d10f64-5c0a-e414-5d6f-8cc961fa6259/859747046679_cover.jpg/600x600bb.jpg", "AudioPreview124/v4/f7/6e/e3/f76ee3db-0b1f-ca20-e542-07dcd69c8cbd/mzaf_10160599154322238323.plus.aac.p.m4a", "Rock", 153731, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1260217500", "Make Me Feel", "Macky Gee", "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/c0/b8/30/c0b830f4-58de-7e87-4178-7f9fb38335b5/cover.jpg/600x600bb.jpg", "AudioPreview221/v4/f6/ee/97/f6ee976d-0bfb-719d-e41e-8d1ba616d1b7/mzaf_7443306910126639934.plus.aac.p.m4a", "Dance", 355200, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1282939530", "Tour", "Macky Gee", "https://is1-ssl.mzstatic.com/image/thumb/Music125/v4/c2/1f/74/c21f7471-9bd6-a3bf-303d-3e61dea29e0b/cover.jpg/600x600bb.jpg", "AudioPreview211/v4/eb/11/47/eb114716-c5cb-3ab5-e489-2e328e30deb1/mzaf_9118328718401461655.plus.aac.p.m4a", "Breakbeat", 289371, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1440851025", "Opus", "Eric Prydz", "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/e9/6e/5d/e96e5de7-f9ca-792c-014c-646017c2d854/00602547503701.rgb.jpg/600x600bb.jpg", "AudioPreview211/v4/76/89/b1/7689b1ff-209b-5d2b-0c39-5d1f60eb8c42/mzaf_15472529562433833316.plus.aac.p.m4a", "Dance", 543445, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1831703008", "Piercing Light (feat. Mako)", "League of Legends Music", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/1c/ac/94/1cac947f-1ff5-b23c-0f77-845d97bdc29e/00198704649974_Cover.jpg/600x600bb.jpg", "AudioPreview211/v4/60/1f/93/601f93f0-8fb1-c073-4b6c-5dab8b77b56f/mzaf_11964235935933860239.plus.aac.p.m4a", "Dance", 291315, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1473302143", "Bruises (Curbi Remix)", "Curbi & Fox Stevenson", "https://is1-ssl.mzstatic.com/image/thumb/Music122/v4/69/4f/33/694f337d-fe33-75eb-d0c9-77be2e6d1a37/5055199528946.png/600x600bb.jpg", "AudioPreview122/v4/cb/60/61/cb60610d-6659-108c-dfdb-fac9d4315246/mzaf_4816224055692218356.plus.aac.p.m4a", "Dance", 195483, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1473152283", "Solar System", "Sub Focus", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/45/37/ad/4537add7-de76-15cf-c1c2-7fc119d9e0ce/19UMGIM60111.rgb.jpg/600x600bb.jpg", "AudioPreview221/v4/87/87/11/87871118-5a38-45fb-4769-5085c9d60be5/mzaf_16591579207639247635.plus.aac.p.m4a", "Electronic", 288000, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1464221004", "UK", "Dimension", "https://is1-ssl.mzstatic.com/image/thumb/Music113/v4/d8/6f/9a/d86f9ad0-43e3-5300-c942-8a8fecef29d1/190296897399.jpg/600x600bb.jpg", "AudioPreview221/v4/f4/0c/6b/f40c6ba0-2ce4-34e7-ac72-6b0971d91b57/mzaf_606364738132620630.plus.aac.p.m4a", "Dance", 284138, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1355051455", "Watercolour (Matrix & Futurebound Remix)", "Pendulum", "https://is1-ssl.mzstatic.com/image/thumb/Music125/v4/2f/51/48/2f5148ea-e7d0-e351-79e2-2584403bbba0/190296956485.jpg/600x600bb.jpg", "AudioPreview221/v4/9b/9b/7a/9b9b7a90-9af3-40f0-1967-a4403677f88f/mzaf_812401928166232387.plus.aac.p.m4a", "Dance", 329247, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-338349243", "Sandstorm", "Darude", "https://is1-ssl.mzstatic.com/image/thumb/Music/01/a1/c8/mzi.tqopjuka.jpg/600x600bb.jpg", "AudioPreview221/v4/41/18/93/41189355-9033-e6e4-d7ce-97a7515e7aa9/mzaf_17924145138458674060.plus.aac.p.m4a", "Dance", 225474, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1440759730", "Shooting Stars", "Bag Raiders", "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/16/1a/e7/161ae7fa-026b-453a-e443-626924179812/00602527174396.rgb.jpg/600x600bb.jpg", "AudioPreview221/v4/11/4f/ff/114fffb5-5bfd-7342-f97a-91d44d559cc4/mzaf_8206851760913978848.plus.aac.p.m4a", "Alternative", 227000, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1529543135", "Gurenge", "LiSA", "https://is1-ssl.mzstatic.com/image/thumb/Music125/v4/51/b3/58/51b35899-bda2-50d2-2c00-b2b95999b3c3/4547366473681.jpg/600x600bb.jpg", "AudioPreview221/v4/02/9f/31/029f31d9-865f-8238-795d-0a69106cd7bd/mzaf_4087349157470098609.plus.aac.p.m4a", "J-Pop", 237587, CrateId.ANIME, VibeKey.ALLEY),
    RawCat("cat-1537785962", "Crossing Field", "LiSA", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/bc/b1/d0/bcb1d0bc-8736-61ac-cb16-51c623c2b0bc/jacket_SVWC07875B00Z_550.jpg/600x600bb.jpg", "AudioPreview211/v4/7b/98/f8/7b98f82c-21e1-e719-88ed-a94812bf02c7/mzaf_4584398930797681924.plus.aac.p.m4a", "Anime", 250973, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1531847485", "homura", "LiSA", "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/88/ce/67/88ce6774-3358-e238-5244-1b0788adea50/4547366475562.jpg/600x600bb.jpg", "AudioPreview211/v4/0b/4a/47/0b4a47b3-159e-fdb0-c2a2-608a1c3a8bb1/mzaf_4434592051303284611.plus.aac.p.m4a", "Anime", 274412, CrateId.ANIME, VibeKey.SAKURA),
    RawCat("cat-1537785552", "Oath Sign", "LiSA", "https://is1-ssl.mzstatic.com/image/thumb/Music114/v4/b6/e8/75/b6e87557-292a-463e-2fd7-daadff97ba51/jacket_SVWC07804B00Z_550.jpg/600x600bb.jpg", "AudioPreview221/v4/00/e9/ef/00e9ef1a-e552-c7de-69c5-794a32bdd0eb/mzaf_18207629086908825135.plus.aac.p.m4a", "Anime", 249293, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1679278167", "Idol", "YOASOBI", "https://is1-ssl.mzstatic.com/image/thumb/Music126/v4/3a/17/eb/3a17eb30-eacb-82eb-51df-d1321dbb55bc/197188492205.jpg/600x600bb.jpg", "AudioPreview221/v4/f0/db/16/f0db16be-457e-f10f-98b6-f30b11de34e4/mzaf_5189430943078523093.plus.aac.p.m4a", "J-Pop", 213234, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1542182776", "Yoru ni kakeru", "YOASOBI", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/7f/8c/90/7f8c90dd-e11f-30d5-271d-4b72eee970bd/195497666737.jpg/600x600bb.jpg", "AudioPreview211/v4/04/c0/bc/04c0bcbf-399f-b668-4c1a-8eb37f63d6e3/mzaf_8386400470233731365.plus.aac.p.m4a", "J-Pop", 258840, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1547820191", "Kaibutsu (Beastars)", "Akano", "https://is1-ssl.mzstatic.com/image/thumb/Music114/v4/d8/b5/dd/d8b5dda6-f802-90f5-b228-58da045f9e89/194152878997.png/600x600bb.jpg", "AudioPreview211/v4/a5/70/cd/a570cd60-0052-f06c-7ebe-8495812c57f7/mzaf_10519611794196444367.plus.aac.p.m4a", "Anime", 88235, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1707001466", "Yuusha", "YOASOBI", "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/d5/fb/70/d5fb7086-9fbe-feca-215e-da448bcf4596/197189862939.jpg/600x600bb.jpg", "AudioPreview221/v4/61/86/50/618650a6-af0f-600a-95ef-e1dcfbf00408/mzaf_8571805456869798591.plus.aac.p.m4a", "J-Pop", 194164, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1648272180", "KICK BACK", "Kenshi Yonezu", "https://is1-ssl.mzstatic.com/image/thumb/Music122/v4/4e/a8/75/4ea875d1-bdb6-9b83-185a-646391cbffbd/4547366589849.jpg/600x600bb.jpg", "AudioPreview221/v4/86/2d/45/862d4572-805c-3a72-49a4-905a8c327888/mzaf_14805576631717868964.plus.aac.p.m4a", "J-Pop", 193495, CrateId.ANIME, VibeKey.ALLEY),
    RawCat("cat-1538275660", "Peace Sign", "Kenshi Yonezu", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/1b/7a/5e/1b7a5e77-b0c4-6e32-f3ee-c09c70f8378e/jacket_SRCL09571B00Z_550.jpg/600x600bb.jpg", "AudioPreview211/v4/55/c0/aa/55c0aaf3-d74d-9b62-4126-63d9c0345561/mzaf_6612008514607888435.plus.aac.p.m4a", "J-Pop", 238525, CrateId.ANIME, VibeKey.SUNSET),
    RawCat("cat-1538098094", "Unravel", "TK from Ling tosite sigure", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/b5/28/30/b5283070-a9c6-29ba-6644-635f566f26a4/jacket_AICL02717B00Z_550.jpg/600x600bb.jpg", "AudioPreview221/v4/3e/6b/f2/3e6bf2a5-f547-f33f-615f-7b8a37d5bbed/mzaf_13110023540909055333.plus.aac.p.m4a", "Rock", 238360, CrateId.ANIME, VibeKey.ALLEY),
    RawCat("cat-1500836562", "A Cruel Angel's Thesis", "Yoko Takahashi", "https://is1-ssl.mzstatic.com/image/thumb/Music114/v4/77/65/fa/7765fa66-2af8-dce3-fb4c-18cc68d6ba77/886448179139.jpg/600x600bb.jpg", "AudioPreview211/v4/bc/73/1b/bc731b20-2b4a-aa0a-08e3-cdead8d612bf/mzaf_2050640833676529854.plus.aac.p.m4a", "Soundtrack", 245093, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1439324904", "Renai Circulation", "MONOGATARI Series", "https://is1-ssl.mzstatic.com/image/thumb/Music118/v4/dd/2f/03/dd2f03fc-2952-b2b0-75c8-6da0b5c2f11a/886447376645.jpg/600x600bb.jpg", "AudioPreview221/v4/04/10/89/0410897d-9839-de40-3dc1-9f19484659f7/mzaf_9160368085782893830.plus.aac.p.m4a", "Soundtrack", 255027, CrateId.ANIME, VibeKey.SAKURA),
    RawCat("cat-1089186523", "Blue Bird", "Ikimonogakari", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/48/f2/f7/48f2f77a-1229-2f65-87da-5efa9dab85b1/886445760033.jpg/600x600bb.jpg", "AudioPreview221/v4/9a/a5/c3/9aa5c3d6-b763-a852-e3f2-60f5270f196e/mzaf_13214537326205111491.plus.aac.p.m4a", "J-Pop", 215707, CrateId.ANIME, VibeKey.SUNSET),
    RawCat("cat-1538157315", "Silhouette", "KANA-BOON", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/32/6b/cc/326bcc4d-5c22-1451-4935-4d693cde2ad1/jacket_KSCL02535B00Z_550.jpg/600x600bb.jpg", "AudioPreview211/v4/46/f6/8b/46f68b4a-fb0f-b118-4f1f-6b464e5e6579/mzaf_11941046521694916490.plus.aac.p.m4a", "Rock", 240133, CrateId.ANIME, VibeKey.SUNSET),
    RawCat("cat-1523038689", "Sparkle", "RADWIMPS", "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/fa/1d/26/fa1d26c2-f6fa-b317-ef04-d23931e2441a/859755977873_cover.jpg/600x600bb.jpg", "AudioPreview221/v4/d8/fa/07/d8fa073d-c1ca-6928-b5ee-94a437af581f/mzaf_1898817050310855929.plus.aac.p.m4a", "Rock", 410213, CrateId.ANIME, VibeKey.SAKURA),
    RawCat("cat-1434005783", "Zenzenzense - Movie Ver.", "RADWIMPS", "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/56/b3/8c/56b38c05-1728-402c-016c-c1e4b0635be8/4988031167618_cover.jpg/600x600bb.jpg", "AudioPreview221/v4/f8/fd/9f/f8fd9f88-67e8-ce12-f44d-1b4fe421f1f9/mzaf_5313510550820503304.plus.aac.p.m4a", "Rock", 285880, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1647112151", "Suzume (feat. Toaka)", "RADWIMPS", "https://is1-ssl.mzstatic.com/image/thumb/Music112/v4/eb/0c/e3/eb0ce3d8-b9b9-ce8d-47f9-38d147128dee/0602448618207_cover.jpg/600x600bb.jpg", "AudioPreview221/v4/1b/91/c6/1b91c682-1f1d-f678-6fb6-e16bffc22beb/mzaf_8572139935794413888.plus.aac.p.m4a", "Rock", 236391, CrateId.ANIME, VibeKey.SAKURA),
    RawCat("cat-1720332181", "Bling-Bang-Bang-Born", "Creepy Nuts", "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/12/81/dc/1281dc28-48e6-5ff7-642d-6cf4d487d9e0/4547366660890.jpg/600x600bb.jpg", "AudioPreview211/v4/5c/54/5e/5c545e9a-c8ca-c673-f85d-a74b14c2c882/mzaf_2313943576213161760.plus.aac.p.m4a", "Hip-Hop/Rap", 168136, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1771603031", "Otonoke", "Creepy Nuts", "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/2c/66/b5/2c66b5b5-a46f-1064-4802-fe82c0e56200/4547366705638.jpg/600x600bb.jpg", "AudioPreview221/v4/de/3c/55/de3c5508-301a-2aae-a8e6-069a1e2edb04/mzaf_14245211407965810210.plus.aac.p.m4a", "Hip-Hop/Rap", 185626, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1702823583", "SPECIALZ", "King Gnu", "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/aa/33/55/aa335541-9932-d73c-6b1e-62bd484fc83d/4547366642308.jpg/600x600bb.jpg", "AudioPreview221/v4/04/5d/57/045d57fb-d1c4-2979-31ef-485662a97783/mzaf_7661994685536659402.plus.aac.p.m4a", "Alternative", 238987, CrateId.ANIME, VibeKey.ALLEY),
    RawCat("cat-1536681825", "Kaikai Kitan (Jujutsu Kaisen)", "Shayne Orok", "https://is1-ssl.mzstatic.com/image/thumb/Music114/v4/a8/35/f8/a835f846-6439-ae7b-9a6a-caede340f120/194152659879.png/600x600bb.jpg", "AudioPreview211/v4/d3/fb/10/d3fb10c1-073c-6f81-ff26-0eaaec8d5f67/mzaf_7675024289171523059.plus.aac.p.m4a", "Anime", 88054, CrateId.ANIME, VibeKey.ALLEY),
    RawCat("cat-1548412550", "Dramaturgy", "EVE", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/2a/84/07/2a8407ff-01ef-b4df-a29b-c63e192aa51a/195497876488.jpg/600x600bb.jpg", "AudioPreview211/v4/12/50/31/125031ad-0a04-0eed-cd4e-04dc551734cf/mzaf_15184808399637208893.plus.aac.p.m4a", "J-Pop", 238181, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1541308316", "Inferno (Instrumental)", "Mrs. GREEN APPLE", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/d6/ea/b1/d6eab107-5a4d-4b71-3bd9-8ce6350b912f/20UM1IM01408.rgb.jpg/600x600bb.jpg", "AudioPreview211/v4/ef/43/0e/ef430e00-4ded-aab0-3ac0-bee865cc15c7/mzaf_3703981967857722295.plus.aac.p.m4a", "Rock", 216173, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1521453384", "Tank!", "SEATBELTS", "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/5a/bb/df/5abbdf28-bf0e-0530-e5f8-0f0ca3150e0a/195081633657.jpg/600x600bb.jpg", "AudioPreview221/v4/5c/c4/94/5cc494a0-7e75-79cf-e48b-b100cbdd174e/mzaf_15399371244227236105.plus.aac.p.m4a", "TV Soundtrack", 210333, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1537445612", "Again", "YUI", "https://is1-ssl.mzstatic.com/image/thumb/Music114/v4/f5/b4/ef/f5b4ef5e-653c-0a15-0f4b-86f87b2aad9c/jacket_SRCL08197B00Z_550.jpg/600x600bb.jpg", "AudioPreview211/v4/52/1b/de/521bde3d-8424-1394-6483-5399fe9bdcd5/mzaf_7017228999404591967.plus.aac.p.m4a", "J-Pop", 255213, CrateId.ANIME, VibeKey.SUNSET),
    RawCat("cat-624982730", "Guren no Yumiya (TV Size)", "Linked Horizon", "https://is1-ssl.mzstatic.com/image/thumb/Music/v4/50/50/b3/5050b320-cd45-2ad7-b1b2-1b9b473d2475/PCSP_01397_itunes.png/600x600bb.jpg", "AudioPreview211/v4/8e/d3/23/8ed323de-3b4a-5978-63e8-e8da11cc8403/mzaf_13830835556296346443.plus.aac.p.m4a", "Anime", 94283, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1249608136", "Shinzou wo Sasageyo!", "Miura Jam", "https://is1-ssl.mzstatic.com/image/thumb/Music127/v4/82/7a/3b/827a3b18-741d-0d02-7ed9-ef359dbb8215/6bda430f-52bd-4172-ba7b-1345a59ac4be.jpg/600x600bb.jpg", "AudioPreview221/v4/a6/cc/17/a6cc177e-2622-bd85-2cfe-d905059dc254/mzaf_3744164336718233462.plus.aac.p.m4a", "Rock", 89670, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1605714256", "Departure!", "GALNERYUS", "https://is1-ssl.mzstatic.com/image/thumb/Music126/v4/7a/b3/64/7ab3645b-b9df-3679-155c-9c0a479b34a1/VPCC-82306_990000.jpg/600x600bb.jpg", "AudioPreview126/v4/f2/55/73/f255739e-f77d-9984-916a-8cd561b61423/mzaf_6196556838069118631.plus.aac.p.m4a", "Metal", 297293, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1538160322", "Colors", "FLOW", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/cd/ca/89/cdca8927-8181-fe15-976c-e4ece60f53ea/jacket_KSCL03035B00Z_550.jpg/600x600bb.jpg", "AudioPreview211/v4/09/e7/9a/09e79aee-4a40-6651-979e-034daab2d26f/mzaf_17363127222195917506.plus.aac.p.m4a", "Rock", 219800, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1536141427", "PAPERMOON", "Tommy heavenly6", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/61/f5/43/61f5435a-f65c-9102-9491-54a6392634ed/jacket_DFXX00359B00Z_550.jpg/600x600bb.jpg", "AudioPreview211/v4/f4/11/fa/f411fa8d-c552-3a3a-b14c-b6663185ca98/mzaf_17760540981165979431.plus.aac.p.m4a", "J-Pop", 262547, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1119496702", "The Day", "Porno Graffitti", "https://is1-ssl.mzstatic.com/image/thumb/Music60/v4/e7/51/2f/e7512ff4-2306-125b-e67f-890dd93c3e03/886445939736.jpg/600x600bb.jpg", "AudioPreview221/v4/6a/5a/57/6a5a570e-6a98-f3b3-a30a-782e02f59c0c/mzaf_15658015507799278484.plus.aac.p.m4a", "J-Pop", 240373, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1492026897", "Black Catcher", "Vickeblanka", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/69/1b/6f/691b6ff6-a5d9-c11f-0f83-411b6e020eff/ANTCD-A0000000841.jpg/600x600bb.jpg", "AudioPreview211/v4/72/1f/81/721f8150-9e02-bc81-ae38-004baf64bd2a/mzaf_13307220116577833618.plus.aac.p.m4a", "J-Pop", 195000, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1354279790", "Black Rover", "VK Blanka", "https://is1-ssl.mzstatic.com/image/thumb/Music125/v4/4c/68/e4/4c68e445-8704-3800-ce75-3f834dc7e956/ANTCD-27152.jpg/600x600bb.jpg", "AudioPreview211/v4/85/ed/84/85ed8417-f002-4519-bea8-f4a6e5ae085c/mzaf_4578829856619735033.plus.aac.p.m4a", "J-Pop", 208300, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1563683060", "Cry Baby", "OFFICIAL HIGE DANDISM", "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/e5/06/f2/e506f2a5-ebde-dd12-b347-7cf322d40644/PCSP_03508_A.jpg/600x600bb.jpg", "AudioPreview221/v4/3b/fb/b9/3bfbb919-71d2-7358-a0c8-f39b6381a442/mzaf_8987359075267074414.plus.aac.p.m4a", "J-Pop", 240285, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1628261505", "Mixed Nuts", "OFFICIAL HIGE DANDISM", "https://is1-ssl.mzstatic.com/image/thumb/Music122/v4/53/5a/c7/535ac721-ead3-a0c4-036e-6574a4a260d1/PCCA_06138_A.jpg/600x600bb.jpg", "AudioPreview211/v4/35/38/dc/3538dccf-fb77-6a1a-af9f-198aef790aba/mzaf_4391440222308549528.plus.aac.p.m4a", "J-Pop", 213987, CrateId.ANIME, VibeKey.SHRINE),
    RawCat("cat-1600972221", "Zankyou Sanka (Demon Slayer)", "Miura Jam", "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/73/b7/d8/73b7d80b-ff15-f2da-c6b0-a73079c50154/198001599057.png/600x600bb.jpg", "AudioPreview221/v4/12/8c/c8/128cc8f0-49ed-af01-6e7c-8a52262e989a/mzaf_1396224265280635615.plus.aac.p.m4a", "Anime", 183603, CrateId.ANIME, VibeKey.SAKURA),
    RawCat("cat-1350310324", "Freedom Dive", "xi", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/de/4f/1e/de4f1e53-d408-6e1b-e656-4b99fbaf23cb/4582451410660.png/600x600bb.jpg", "AudioPreview221/v4/ae/12/87/ae1287cd-3b21-b646-e1a0-2cc65b967fb9/mzaf_10812004492646151569.plus.aac.p.m4a", "Jazz", 269533, CrateId.RHYTHM, VibeKey.STAGE),
    RawCat("cat-1350310317", "Blue Zenith", "xi", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/de/4f/1e/de4f1e53-d408-6e1b-e656-4b99fbaf23cb/4582451410660.png/600x600bb.jpg", "AudioPreview211/v4/84/b7/37/84b7372a-4a94-e6b3-9827-6cf9e85ff4f0/mzaf_17827374762891803961.plus.aac.p.m4a", "Jazz", 258987, CrateId.RHYTHM, VibeKey.STAGE),
    RawCat("cat-1121709653", "Anima", "xi", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/1e/e9/c8/1ee9c809-e26b-9aab-7217-320a8aa2c7d0/4582451410639.png/600x600bb.jpg", "AudioPreview211/v4/9e/99/12/9e9912d9-21ac-7c0e-4974-e996e0c066f3/mzaf_2039361092752267371.plus.aac.p.m4a", "Electronic", 270800, CrateId.RHYTHM, VibeKey.STAGE),
    RawCat("cat-1080230445", "Crystallized", "Camellia", "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/2f/d2/5b/2fd25b95-4437-ad5e-5a92-3bf9f2a54edb/859752822503_cover.png/600x600bb.jpg", "AudioPreview221/v4/06/63/c6/0663c608-c22f-0c2c-c412-d9e838786f3d/mzaf_6666959930373713309.plus.aac.p.m4a", "Dance", 277000, CrateId.RHYTHM, VibeKey.STAGE),
    RawCat("cat-1049687858", "Exit This Earth's Atomosphere", "Camellia", "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/07/ce/94/07ce94d4-33e6-4d58-7b52-3a10644767d7/859752596237_cover.jpg/600x600bb.jpg", "AudioPreview125/v4/0a/3d/bb/0a3dbb86-07d4-730a-65ea-442bf396bf0f/mzaf_1539701476628027808.plus.aac.p.m4a", "Electronic", 332000, CrateId.RHYTHM, VibeKey.STAGE),
    RawCat("cat-6781079518", "Don't Stop Me Now", "Queen", "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/9e/ae/4a/9eae4a23-130a-4ed7-d590-bfa701f9acaf/602527717685.jpg/600x600bb.jpg", "AudioPreview221/v4/09/8a/5a/098a5a86-64e8-c5dc-1361-69bb8bfae005/mzaf_16847470439783324197.plus.aac.p.m4a", "Rock", 209391, CrateId.GLOBAL, VibeKey.STAGE),
    RawCat("cat-1576907730", "xQc Hey Delilah", "xqcL Frogs", "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/4d/dd/41/4ddd41a5-02b7-27d0-052b-67f46ff8e70f/artwork.jpg/600x600bb.jpg", "AudioPreview115/v4/f8/07/ed/f807edf9-28dc-7ebd-b25c-99a5189ca917/mzaf_7689791986884601913.plus.aac.p.m4a", "Hip-Hop/Rap", 178617, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1679679948", "xQc Anyone Knows That Boy", "xqcL Frogs", "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/2d/21/be/2d21be85-a606-25b9-a581-2aea37ead88e/artwork.jpg/600x600bb.jpg", "AudioPreview126/v4/d5/28/84/d52884aa-2267-a7b8-1dd8-282ffb53a514/mzaf_13931678156339801549.plus.aac.p.m4a", "Pop", 62784, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1814736926", "xqc nick mira intro", "Zachz Winner", "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/3c/a1/7c/3ca17c8a-2af5-8bf8-10aa-24a940ba0c21/cover.jpg/600x600bb.jpg", "AudioPreview211/v4/fb/e5/20/fbe520c5-24f3-f39b-0990-9bd03bd7809f/mzaf_2928801243697776077.plus.aac.p.m4a", "Electronic", 18631, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1576643239", "Red: Xqc", "Hide Spikes", "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/84/71/ca/8471cae0-c869-ae7d-d083-3b936e3d7405/198000695811.jpg/600x600bb.jpg", "AudioPreview125/v4/f2/b6/fa/f2b6faec-81a5-d25a-3673-ea142e743e04/mzaf_6456850647663302723.plus.aac.p.m4a", "Easy Listening", 302226, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1639751625", "xqc (Bizzaro)", "Gj", "https://is1-ssl.mzstatic.com/image/thumb/Music112/v4/26/3c/d8/263cd889-7e6b-263a-17cd-c0c851e1eea4/artwork.jpg/600x600bb.jpg", "AudioPreview122/v4/c5/06/0a/c5060a33-1f16-9d85-d2e4-c7dc03adeadb/mzaf_2640255227427668411.plus.aac.p.m4a", "Techno", 205055, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1884798519", "XQC", "ROTKHA", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/8e/ba/e2/8ebae232-80a7-6d21-c893-9d070c63493a/artwork.jpg/600x600bb.jpg", "AudioPreview211/v4/10/5f/5b/105f5be7-2d1f-b871-5c2e-df9e198cd019/mzaf_7086432945210096089.plus.aac.p.m4a", "Techno", 346581, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1691833198", "xqc (8-Bit)", "Gj", "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/d1/10/cc/d110cc9a-4549-0d26-fd71-2c98567f597d/artwork.jpg/600x600bb.jpg", "AudioPreview126/v4/85/6a/c0/856ac071-61f2-e23e-e5e6-873d4b062c6b/mzaf_6000069626142402748.plus.aac.p.m4a", "Techno", 149067, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1805875683", "xqc", "Gj", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/e5/37/10/e5371057-da39-3593-6d22-30f724d5eb6e/artwork.jpg/600x600bb.jpg", "AudioPreview221/v4/c2/53/2f/c2532f42-8db6-7b84-e693-f357f583c725/mzaf_885650818341196187.plus.aac.p.m4a", "Techno", 156107, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1888967055", "xQc", "SLYFREEZY GAMER", "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/a3/05/d0/a305d09f-66fe-0b86-8fa4-7d3d47273ebb/1111325.jpg/600x600bb.jpg", "AudioPreview221/v4/e4/d4/5a/e4d45ab8-c16f-3709-4291-9fe14112cf62/mzaf_11121109134841485754.plus.aac.p.m4a", "Rock", 159960, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1723790806", "Xqc", "CHAXOTT", "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/0b/1d/55/0b1d5507-dca2-378f-0fdf-a680deea2c23/artwork.jpg/600x600bb.jpg", "AudioPreview126/v4/65/bd/ae/65bdaee9-7edc-7e18-92b1-4ab42496f5ef/mzaf_14949729833508214585.plus.aac.p.m4a", "Afro-Pop", 63120, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1800406417", "XQC FUNK - SLOWED", "TOXIUM, RezaDead & Mxnvra", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/f9/37/45/f937459e-e376-e2e3-0903-60c77e43f3be/325401.jpg/600x600bb.jpg", "AudioPreview211/v4/17/6a/5f/176a5f4c-ec31-4fdb-0f7a-75026ca5e2bd/mzaf_5458048716349366955.plus.aac.p.m4a", "Funk", 80518, CrateId.XQC, VibeKey.NEON),
    RawCat("cat-1800406424", "XQC FUNK - ULTRASLOWED", "TOXIUM, RezaDead & Mxnvra", "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/f9/37/45/f937459e-e376-e2e3-0903-60c77e43f3be/325401.jpg/600x600bb.jpg", "AudioPreview211/v4/b1/c7/77/b1c77758-ad80-a228-75d8-fd5504d0065a/mzaf_6566348973608358838.plus.aac.p.m4a", "Funk", 90583, CrateId.XQC, VibeKey.NEON),
)

val SYNTH_TRACKS: List<Track> = ALL_SYNTH_PRESETS.map(::presetToTrack)

val CATALOG_AUDIO_TRACKS: List<Track> = RAW_CATALOG_ITEMS.map { item ->
    Track(
        id = item.id,
        title = item.t,
        artist = item.a,
        artUrl = item.art,
        playbackKind = PlaybackKind.AUDIO_STREAM,
        audioUrl = itunesAudio(item.au),
        vibe = item.v,
        crate = item.c,
        genre = item.g,
        badge = item.b,
        durationMs = item.d,
        bpmHint = estimatedBpmForTrack(item.id, item.c),
        isOfflineReady = false,
    )
}

val STARTER_OFFLINE_TRACK: Track = SYNTH_TRACKS.first()
val STARTER_ONLINE_TRACK: Track = CATALOG_AUDIO_TRACKS.first()

val TUTORIAL_TRACK: Track = Track(
    id = "ganamania-tutorial",
    title = "Touch & Hold Tutorial",
    artist = "Interactive Guide",
    artUrl = "",
    playbackKind = PlaybackKind.SYNTH,
    synthPresetId = "synth-aurora-torii",
    vibe = VibeKey.NEON,
    crate = CrateId.RHYTHM,
    genre = "Interactive Tutorial",
    badge = "Offline Tutorial",
    durationMs = 22_000,
    bpmHint = 120,
    isOfflineReady = true,
)

private fun interleaveTracks(a: List<Track>, b: List<Track>): List<Track> {
    val max = maxOf(a.size, b.size)
    return buildList {
        for (i in 0 until max) {
            a.getOrNull(i)?.let(::add)
            b.getOrNull(i)?.let(::add)
        }
    }
}

val ALL_LIBRARY_TRACKS: List<Track> = buildList {
    add(STARTER_OFFLINE_TRACK)
    add(STARTER_ONLINE_TRACK)
    addAll(interleaveTracks(SYNTH_TRACKS.drop(1), CATALOG_AUDIO_TRACKS.drop(1)))
}

fun findSynthPreset(presetId: String?): SynthPreset =
    ALL_SYNTH_PRESETS.firstOrNull { it.id == presetId } ?: SYNTH_PRESETS.first()
