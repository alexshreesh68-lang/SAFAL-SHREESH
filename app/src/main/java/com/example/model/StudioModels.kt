package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.R

object StudioContactInfo {
    const val ARTIST_NAME = "ALEX SHREESH"
    const val STUDIO_NAME = "ALEX MUSIC STUDIO"
    const val PHONE_RAW = "9700188640"
    const val PHONE_E164 = "+9779700188640"
    const val PHONE_WHATSAPP = "9779700188640"
    const val EMAIL = "alexshreesh68@gmail.com"
    const val LOCATION = "New Baneshwor, Kathmandu, Nepal"
    const val LAT = 27.6889
    const val LNG = 85.3356
}

object StudioRoutes {
    const val STUDIO = "studio"
    const val MIDI = "midi"
    const val MIXER = "mixer"
    const val GALLERY = "gallery"
    const val CONTACT = "contact"
}

enum class PhotoCategory { ALL, STUDIO, PORTRAIT, STYLE, ART }

enum class GradeProfile {
    CUTOUT_CLEAN,
    SPOTLIGHT_DARK,
    CINEMA_DARK,
    CRIMSON_POP,
    OUTDOOR_COOL,
    DREAM_DUSK
}

@Immutable
data class StudioPhoto(
    val id: String,
    @param:DrawableRes val drawableRes: Int,
    val title: String,
    val subtitle: String,
    val category: PhotoCategory,
    val isCutout: Boolean,
    val gradeProfile: GradeProfile,
    val biasX: Float = 0f,
    val biasY: Float = -0.25f,
    val studioScale: Float = 1f
)

@Immutable
data class StudioZone(
    val id: String,
    val tabLabel: String,
    val title: String,
    val description: String,
    @param:DrawableRes val imageRes: Int,
    val specs: List<Pair<String, String>>,
    val accentIndex: Int
)

@Immutable
data class StudioService(
    val id: String,
    val title: String,
    val tag: String,
    val description: String,
    val deliverables: List<String>,
    val accentIndex: Int
)

enum class SocialPlatform(
    val key: String,
    val displayName: String,
    val baseUrl: String,
    val homeUrl: String,
    val handlePrefix: String
) {
    WHATSAPP(
        key = "whatsapp",
        displayName = "WhatsApp",
        baseUrl = "https://wa.me/",
        homeUrl = "https://wa.me/${StudioContactInfo.PHONE_WHATSAPP}",
        handlePrefix = ""
    ),
    YOUTUBE(
        key = "youtube",
        displayName = "YouTube",
        baseUrl = "https://www.youtube.com/@",
        homeUrl = "https://www.youtube.com",
        handlePrefix = "@"
    ),
    INSTAGRAM(
        key = "instagram",
        displayName = "Instagram",
        baseUrl = "https://www.instagram.com/",
        homeUrl = "https://www.instagram.com",
        handlePrefix = "@"
    ),
    TIKTOK(
        key = "tiktok",
        displayName = "TikTok",
        baseUrl = "https://www.tiktok.com/@",
        homeUrl = "https://www.tiktok.com",
        handlePrefix = "@"
    ),
    FACEBOOK(
        key = "facebook",
        displayName = "Facebook",
        baseUrl = "https://www.facebook.com/",
        homeUrl = "https://www.facebook.com",
        handlePrefix = ""
    ),
    SPOTIFY(
        key = "spotify",
        displayName = "Spotify",
        baseUrl = "https://open.spotify.com/search/",
        homeUrl = "https://open.spotify.com",
        handlePrefix = ""
    ),
    SOUNDCLOUD(
        key = "soundcloud",
        displayName = "SoundCloud",
        baseUrl = "https://soundcloud.com/",
        homeUrl = "https://soundcloud.com",
        handlePrefix = ""
    );

    fun resolveUrl(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (this == WHATSAPP && trimmed.isBlank()) return homeUrl
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val cleaned = trimmed.removePrefix("@")
        return when (this) {
            WHATSAPP -> {
                val digits = cleaned.filter { it.isDigit() }
                if (digits.isNotEmpty()) "$baseUrl$digits" else homeUrl
            }
            SPOTIFY -> "$baseUrl${java.net.URLEncoder.encode(cleaned, "UTF-8")}"
            else -> "$baseUrl$cleaned"
        }
    }
}

@Immutable
data class YouTubeSong(
    val slot: Int,
    val title: String,
    val subtitle: String,
    val tag: String,
    val rawUrl: String,
    val fallbackSearchQuery: String,
    @param:DrawableRes val fallbackCoverRes: Int,
    val accentIndex: Int
) {
    val videoId: String?
        get() = extractYouTubeVideoId(rawUrl)

    val thumbnailUrl: String?
        get() = videoId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }

    val embedUrl: String?
        get() = videoId?.let { "https://www.youtube-nocookie.com/embed/$it?autoplay=1&rel=0&playsinline=1" }

    val externalUrl: String
        get() {
            val id = videoId
            if (id != null) return "https://www.youtube.com/watch?v=$id"
            val trimmed = rawUrl.trim()
            if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                return trimmed
            }
            val encoded = java.net.URLEncoder.encode(fallbackSearchQuery, "UTF-8")
            return "https://www.youtube.com/results?search_query=$encoded"
        }
}

fun extractYouTubeVideoId(input: String): String? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null
    val bareId = Regex("^[A-Za-z0-9_-]{11}$")
    if (bareId.matches(trimmed)) return trimmed
    val patterns = listOf(
        Regex("(?:youtube\\.com/watch\\?(?:.*&)?v=)([A-Za-z0-9_-]{11})"),
        Regex("(?:youtu\\.be/)([A-Za-z0-9_-]{11})"),
        Regex("(?:youtube\\.com/embed/)([A-Za-z0-9_-]{11})"),
        Regex("(?:youtube\\.com/shorts/)([A-Za-z0-9_-]{11})"),
        Regex("(?:youtube\\.com/live/)([A-Za-z0-9_-]{11})")
    )
    for (p in patterns) {
        val match = p.find(trimmed)
        if (match != null) return match.groupValues[1]
    }
    return null
}

enum class MidiViewMode { PIANO, GUITAR, DUAL }

enum class PianoTone(val label: String) {
    GRAND("Grand"),
    ELECTRIC("Rhodes"),
    FUTURE_SYNTH("Future")
}

enum class GuitarTone(val label: String) {
    ACOUSTIC("Acoustic"),
    STEEL("Steel"),
    ELECTRIC("Clean")
}

enum class MidiInstrumentType { PIANO, GUITAR }

@Immutable
data class GuitarChord(
    val name: String,
    val frets: List<Int>
)

@Immutable
data class MidiRecordedEvent(
    val timeMs: Long,
    val midiNote: Int,
    val isNoteOn: Boolean,
    val instrument: MidiInstrumentType,
    val stringIndex: Int = 0
)

fun midiNoteName(midi: Int): String {
    val names = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    val safe = midi.coerceIn(0, 127)
    val octave = (safe / 12) - 1
    return "${names[safe % 12]}$octave"
}

enum class MixerMode { STEM_SYNTH, LOCAL_TRACK }

enum class StudioGroove(
    val id: String,
    val title: String,
    val keyLabel: String,
    val defaultBpm: Int
) {
    KATHMANDU_MIDNIGHT("midnight", "Midnight Wave", "F MIN", 96),
    FUTURE_PULSE("pulse", "Future Pulse", "C MIN", 118),
    HIMALAYAN_GLOW("glow", "Velvet Horizon", "A MIN", 84)
}

enum class EqPreset(
    val id: String,
    val label: String,
    val bandsDb: List<Float>
) {
    FLAT("flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    VOCAL("vocal", "Vocal Air", listOf(-2f, -1f, 2.5f, 4f, 3f)),
    CLUB_BASS("bass", "Deep Bass", listOf(6f, 3.5f, -1f, 1.5f, 2.5f)),
    FUTURE_BRIGHT("bright", "Future", listOf(2f, 0f, 1.5f, 4.5f, 6f)),
    WARM_STUDIO("warm", "Analog", listOf(3.5f, 2f, 0.5f, -1f, -2f))
}

@Immutable
data class MixerChannelState(
    val index: Int,
    val name: String,
    val shortName: String,
    val fader: Float = 0.78f, // 0f..1f -> -inf..+6 dB
    val pan: Float = 0f,      // -1f (L) .. +1f (R)
    val eqLow: Float = 0f,    // -12..+12 dB
    val eqMid: Float = 0f,    // -12..+12 dB
    val eqHigh: Float = 0f,   // -12..+12 dB
    val isMuted: Boolean = false,
    val isSolo: Boolean = false
) {
    val linearGain: Float
        get() {
            if (fader <= 0.005f) return 0f
            // Unity (0 dB) around fader = 0.78, +6 dB (~1.995) at 1.0
            val shaped = fader / 0.78f
            return (shaped * shaped * shaped).coerceAtMost(1.85f)
        }

    val dbLabel: String
        get() {
            if (fader <= 0.005f) return "-INF"
            val db = 20.0 * kotlin.math.log10(linearGain.toDouble())
            val rounded = kotlin.math.round(db * 10.0) / 10.0
            return if (rounded > 0) "+${rounded}" else "$rounded"
        }
}

@Immutable
data class MasterBusState(
    val fader: Float = 0.80f,
    val pan: Float = 0f,
    val eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val activePreset: EqPreset? = EqPreset.FLAT,
    val reverb: Float = 0.28f,   // 0..1
    val delay: Float = 0.20f,    // 0..1
    val warmth: Float = 0.14f,   // 0..1
    val bassBoost: Float = 0.2f, // 0..1 (used in local track hardware FX)
    val limiterEnabled: Boolean = true
) {
    val linearGain: Float
        get() {
            if (fader <= 0.005f) return 0f
            val shaped = fader / 0.80f
            return (shaped * shaped).coerceAtMost(1.6f)
        }

    val dbLabel: String
        get() {
            if (fader <= 0.005f) return "-INF"
            val db = 20.0 * kotlin.math.log10(linearGain.toDouble())
            val rounded = kotlin.math.round(db * 10.0) / 10.0
            return if (rounded > 0) "+${rounded}" else "$rounded"
        }
}

@Immutable
data class LocalTrackState(
    val uriString: String? = null,
    val displayName: String? = null,
    val durationMs: Int = 0,
    val positionMs: Int = 0,
    val isPlaying: Boolean = false,
    val hardwareFxSupported: Boolean = false
)

@Immutable
data class MixerMeterSnapshot(
    val channelLevels: List<Float> = List(6) { 0f },
    val channelPeaks: List<Float> = List(6) { 0f },
    val masterLeft: Float = 0f,
    val masterRight: Float = 0f,
    val masterPeakLeft: Float = 0f,
    val masterPeakRight: Float = 0f,
    val isClipping: Boolean = false,
    val spectrumBands: List<Float> = List(16) { 0f },
    val waveform: List<Float> = List(48) { 0f },
    val bar: Int = 1,
    val beat: Int = 1
)

object StudioCatalog {
    val eqBandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6k", "12k")

    // Standard tuning MIDI notes: E2, A2, D3, G3, B3, E4
    val guitarOpenMidi = listOf(40, 45, 50, 55, 59, 64)
    val guitarStringLabels = listOf("E", "A", "D", "G", "B", "e")

    val guitarChords: List<GuitarChord> = listOf(
        GuitarChord("Open", listOf(0, 0, 0, 0, 0, 0)),
        GuitarChord("Em", listOf(0, 2, 2, 0, 0, 0)),
        GuitarChord("C", listOf(-1, 3, 2, 0, 1, 0)),
        GuitarChord("G", listOf(3, 2, 0, 0, 0, 3)),
        GuitarChord("D", listOf(-1, -1, 0, 2, 3, 2)),
        GuitarChord("Am", listOf(-1, 0, 2, 2, 1, 0)),
        GuitarChord("F", listOf(1, 3, 3, 2, 1, 1)),
        GuitarChord("Dm", listOf(-1, -1, 0, 2, 3, 1)),
        GuitarChord("E", listOf(0, 2, 2, 1, 0, 0))
    )

    val defaultYouTubeSongs: List<YouTubeSong> = listOf(
        YouTubeSong(
            slot = 0,
            title = "GAITE — Official Rap Song",
            subtitle = "Alex Shreesh · Original Release",
            tag = "TRACK 01",
            rawUrl = "",
            fallbackSearchQuery = "GAITE Official Rap Song Alex Shreesh",
            fallbackCoverRes = R.drawable.photo_alex_red_suit,
            accentIndex = 0
        ),
        YouTubeSong(
            slot = 1,
            title = "Antim Chahana (VTEN Cover)",
            subtitle = "Alex Shreesh · Official Music & Video",
            tag = "TRACK 02",
            rawUrl = "",
            fallbackSearchQuery = "Antim Chahana VTEN Cover By ALEX SHREESH Official Music Video",
            fallbackCoverRes = R.drawable.photo_alex_mic,
            accentIndex = 1
        ),
        YouTubeSong(
            slot = 2,
            title = "Alex Shreesh — Official Channel",
            subtitle = "Tap Paste Link to feature your 3rd YouTube song",
            tag = "TRACK 03",
            rawUrl = "",
            fallbackSearchQuery = "Alex Shreesh official song youtube",
            fallbackCoverRes = R.drawable.photo_alex_guitar,
            accentIndex = 2
        )
    )

    val defaultChannels: List<MixerChannelState> = listOf(
        MixerChannelState(0, "Kick", "KCK", fader = 0.80f),
        MixerChannelState(1, "Drums", "DRM", fader = 0.72f, pan = 0.06f),
        MixerChannelState(2, "Sub Bass", "BAS", fader = 0.74f),
        MixerChannelState(3, "Synth Pad", "PAD", fader = 0.62f, pan = -0.10f),
        MixerChannelState(4, "Arp", "ARP", fader = 0.56f, pan = 0.14f),
        MixerChannelState(5, "Lead", "LED", fader = 0.68f, pan = 0f)
    )

    val photos: List<StudioPhoto> = listOf(
        StudioPhoto(
            id = "mic_session",
            drawableRes = R.drawable.photo_alex_mic,
            title = "Live Vocal Session",
            subtitle = "Condenser Tracking · Alex Music Studio",
            category = PhotoCategory.STUDIO,
            isCutout = true,
            gradeProfile = GradeProfile.CUTOUT_CLEAN,
            biasX = 0f,
            biasY = -0.1f,
            studioScale = 1.0f
        ),
        StudioPhoto(
            id = "guitar_spotlight",
            drawableRes = R.drawable.photo_alex_guitar,
            title = "Acoustic Spotlight",
            subtitle = "Unplugged Composition · Late Night",
            category = PhotoCategory.STUDIO,
            isCutout = false,
            gradeProfile = GradeProfile.SPOTLIGHT_DARK,
            biasX = 0f,
            biasY = 0.15f,
            studioScale = 1.02f
        ),
        StudioPhoto(
            id = "white_minimal",
            drawableRes = R.drawable.photo_alex_white,
            title = "Monochrome Vision",
            subtitle = "Artist Portrait · Unified Stage",
            category = PhotoCategory.PORTRAIT,
            isCutout = true,
            gradeProfile = GradeProfile.CUTOUT_CLEAN,
            biasX = 0f,
            biasY = -0.25f,
            studioScale = 1.0f
        ),
        StudioPhoto(
            id = "crimson_suit",
            drawableRes = R.drawable.photo_alex_red_suit,
            title = "Crimson Edition",
            subtitle = "Press & Release Editorial",
            category = PhotoCategory.STYLE,
            isCutout = false,
            gradeProfile = GradeProfile.CRIMSON_POP,
            biasX = 0f,
            biasY = -0.42f,
            studioScale = 1.04f
        ),
        StudioPhoto(
            id = "noir_suit",
            drawableRes = R.drawable.photo_alex_black_suit,
            title = "Midnight Arrival",
            subtitle = "Black Label Press Frame",
            category = PhotoCategory.STYLE,
            isCutout = false,
            gradeProfile = GradeProfile.CINEMA_DARK,
            biasX = 0f,
            biasY = -0.35f,
            studioScale = 1.02f
        ),
        StudioPhoto(
            id = "city_dusk",
            drawableRes = R.drawable.photo_alex_denim,
            title = "Skyline Pulse",
            subtitle = "Urban Studio Promo",
            category = PhotoCategory.PORTRAIT,
            isCutout = false,
            gradeProfile = GradeProfile.CINEMA_DARK,
            biasX = 0f,
            biasY = -0.38f,
            studioScale = 1.03f
        ),
        StudioPhoto(
            id = "street_stance",
            drawableRes = R.drawable.photo_alex_street,
            title = "Off-Stage Energy",
            subtitle = "Full-Frame Artist Look",
            category = PhotoCategory.STYLE,
            isCutout = false,
            gradeProfile = GradeProfile.OUTDOOR_COOL,
            biasX = -0.02f,
            biasY = -0.35f,
            studioScale = 1.24f
        ),
        StudioPhoto(
            id = "sonic_bloom",
            drawableRes = R.drawable.photo_alex_bloom,
            title = "Sonic Bloom",
            subtitle = "Ambient Visual Direction",
            category = PhotoCategory.ART,
            isCutout = false,
            gradeProfile = GradeProfile.DREAM_DUSK,
            biasX = 0f,
            biasY = 0f,
            studioScale = 1.02f
        )
    )

    val studioZones: List<StudioZone> = listOf(
        StudioZone(
            id = "control_room",
            tabLabel = "Control Room",
            title = "Hybrid Mixing & Monitoring Desk",
            description = "Calibrated for tight low-end translation, crisp vocal separation, and wide stereo imaging. Acoustic wood slat diffusers and corner absorption keep every mix decision accurate from phone speakers to club rigs.",
            imageRes = R.drawable.img_studio_console_setup_1797606593263,
            specs = listOf(
                "MONITORING" to "Dual Nearfield Reference",
                "WORKFLOW" to "Hybrid DAW + DSP Console",
                "ACOUSTICS" to "Wood Slat Diffusers & Traps",
                "SAMPLE RATE" to "Up to 24-Bit / 96 kHz"
            ),
            accentIndex = 0
        ),
        StudioZone(
            id = "vocal_booth",
            tabLabel = "Vocal Booth",
            title = "Isolated Vocal & Instrument Suite",
            description = "A calm, focused booth engineered to capture intimate acoustic guitar plucks and powerhouse studio vocals without room flutter or outside street noise.",
            imageRes = R.drawable.img_studio_vocal_booth_1797606593179,
            specs = listOf(
                "CAPTURE" to "Large-Diaphragm Condenser",
                "ISOLATION" to "Shock Mount & Pop Shield",
                "CREATIVE" to "MIDI Keys & Acoustic Rack",
                "LIGHTING" to "Mood-Tuned Ambient LED"
            ),
            accentIndex = 1
        ),
        StudioZone(
            id = "live_stage",
            tabLabel = "Acoustic",
            title = "Songwriting & Unplugged Corner",
            description = "From raw chord sketches on acoustic guitar to structured hooks and vocal harmonies, every track starts with feel and authentic musical storytelling.",
            imageRes = R.drawable.photo_alex_guitar,
            specs = listOf(
                "INSTRUMENTS" to "Acoustic Guitar & Keys",
                "DIRECTION" to "Vocal Arrangement & Coaching",
                "REVISITS" to "Collaborative Take Comping",
                "LOCATION" to "New Baneshwor, Kathmandu"
            ),
            accentIndex = 2
        ),
        StudioZone(
            id = "mastering",
            tabLabel = "Mastering",
            title = "Final Polish & Release Readiness",
            description = "Transparent multi-band tone shaping, gentle analog-style saturation, true-peak limiting, and loudness balancing tailored for Spotify, YouTube, Apple Music, and TikTok.",
            imageRes = R.drawable.img_studio_stage_bg_1797606591033,
            specs = listOf(
                "EQUALIZATION" to "Precision Linear & Sculpt EQ",
                "DYNAMICS" to "Soft Saturation & Limiter",
                "FORMATS" to "WAV Master + Streaming MP3",
                "DELIVERY" to "Radio, Club & Acapella Stems"
            ),
            accentIndex = 0
        )
    )

    val services: List<StudioService> = listOf(
        StudioService(
            id = "vocal_recording",
            title = "Vocal Recording",
            tag = "TRACKING",
            description = "Clean, expressive vocal capture with real-time headphone monitoring and guided take selection.",
            deliverables = listOf("Treated Booth", "Comping", "Raw WAVs"),
            accentIndex = 0
        ),
        StudioService(
            id = "audio_mixing",
            title = "Pro Mixing",
            tag = "BALANCE",
            description = "Precision EQ, compression, stereo placement, vocal tuning, and spatial FX for punchy, radio-ready depth.",
            deliverables = listOf("Multi-Track Mix", "Vocal FX", "Revisions"),
            accentIndex = 1
        ),
        StudioService(
            id = "mastering_service",
            title = "Mastering",
            tag = "FINISH",
            description = "Cohesive loudness, warmth, and clarity optimized for every major streaming platform.",
            deliverables = listOf("24-Bit Master", "LUFS Check", "Clean Cuts"),
            accentIndex = 2
        ),
        StudioService(
            id = "beat_production",
            title = "Music Production",
            tag = "CREATE",
            description = "Custom instrumentals, pop/R&B/hip-hop beats, and modern arrangements shaped around your voice.",
            deliverables = listOf("Custom Beat", "Full Stems", "Arrangement"),
            accentIndex = 3
        )
    )
}
