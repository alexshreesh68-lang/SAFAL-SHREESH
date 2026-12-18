import type {
  EqPreset,
  GuitarChord,
  GuitarTone,
  MasterBusState,
  MixerChannelState,
  PianoTone,
  SocialPlatform,
  StudioGroove,
  StudioPhoto,
  StudioService,
  StudioZone,
  YouTubeSong,
} from "./types";

export const STUDIO_CONTACT = {
  artistName: "ALEX SHREESH",
  studioName: "ALEX MUSIC STUDIO",
  studioAka: "AKA ALEX MUSIC STUDIO",
  tagline:
    "Future-Forward Sound Engineering, Vocal Production & Sonic Direction",
  phoneRaw: "9700188640",
  phoneDisplay: "+977 9700188640",
  phoneE164: "+9779700188640",
  phoneWhatsApp: "9779700188640",
  email: "alexshreesh68@gmail.com",
  location: "New Baneshwor, Kathmandu, Nepal",
  locationShort: "Kathmandu, Nepal",
  coordinates: "27.6889° N · 85.3356° E",
  lat: 27.6889,
  lng: 85.3356,
} as const;

export const STAGE_BACKDROP_SRC = "/studio/img_studio_stage_bg_1797606591033.jpg";
export const BRAND_ICON_SRC = "/studio/img_app_icon_fg_1797606589779.jpg";

export const ZONE_ACCENTS = [
  "#00E5FF",
  "#FFB020",
  "#A855F7",
  "#00E676",
] as const;

export const CHANNEL_COLORS = [
  "#FF3B5C",
  "#FFB020",
  "#A855F7",
  "#00E5FF",
  "#00E676",
  "#FF6B6B",
] as const;

export const EQ_BAND_LABELS = ["60Hz", "230Hz", "910Hz", "3.6k", "12k"] as const;
export const EQ_BAND_FREQS = [60, 230, 910, 3600, 12000] as const;

// Standard tuning MIDI notes: E2, A2, D3, G3, B3, E4
export const GUITAR_OPEN_MIDI = [40, 45, 50, 55, 59, 64] as const;
export const GUITAR_STRING_LABELS = ["E", "A", "D", "G", "B", "e"] as const;

export const PIANO_TONES: Array<{ id: PianoTone; label: string }> = [
  { id: "GRAND", label: "Grand" },
  { id: "ELECTRIC", label: "Rhodes" },
  { id: "FUTURE_SYNTH", label: "Future" },
];

export const GUITAR_TONES: Array<{ id: GuitarTone; label: string }> = [
  { id: "ACOUSTIC", label: "Acoustic" },
  { id: "STEEL", label: "Steel" },
  { id: "ELECTRIC", label: "Clean" },
];

export const GUITAR_CHORDS: GuitarChord[] = [
  { name: "Open", frets: [0, 0, 0, 0, 0, 0] },
  { name: "Em", frets: [0, 2, 2, 0, 0, 0] },
  { name: "C", frets: [-1, 3, 2, 0, 1, 0] },
  { name: "G", frets: [3, 2, 0, 0, 0, 3] },
  { name: "D", frets: [-1, -1, 0, 2, 3, 2] },
  { name: "Am", frets: [-1, 0, 2, 2, 1, 0] },
  { name: "F", frets: [1, 3, 3, 2, 1, 1] },
  { name: "Dm", frets: [-1, -1, 0, 2, 3, 1] },
  { name: "E", frets: [0, 2, 2, 1, 0, 0] },
];

export const DEFAULT_YOUTUBE_SONGS: YouTubeSong[] = [
  {
    slot: 0,
    title: "GAITE — Official Rap Song",
    subtitle: "Alex Shreesh · Original Release",
    tag: "TRACK 01",
    rawUrl: "",
    fallbackSearchQuery: "GAITE Official Rap Song Alex Shreesh",
    fallbackCoverSrc: "/studio/photo_alex_red_suit.jpg",
    isCutoutCover: false,
    accentIndex: 0,
  },
  {
    slot: 1,
    title: "Antim Chahana (VTEN Cover)",
    subtitle: "Alex Shreesh · Official Music & Video",
    tag: "TRACK 02",
    rawUrl: "",
    fallbackSearchQuery:
      "Antim Chahana VTEN Cover By ALEX SHREESH Official Music Video",
    fallbackCoverSrc: "/studio/photo_alex_mic.png",
    isCutoutCover: true,
    accentIndex: 1,
  },
  {
    slot: 2,
    title: "Alex Shreesh — Official Channel",
    subtitle: "Click Edit 3 Links to feature your 3rd YouTube song",
    tag: "TRACK 03",
    rawUrl: "",
    fallbackSearchQuery: "Alex Shreesh official song youtube",
    fallbackCoverSrc: "/studio/photo_alex_guitar.jpg",
    isCutoutCover: false,
    accentIndex: 2,
  },
];

export const STUDIO_PHOTOS: StudioPhoto[] = [
  {
    id: "mic_session",
    src: "/studio/photo_alex_mic.png",
    title: "Live Vocal Session",
    subtitle: "Condenser Tracking · Alex Music Studio",
    category: "STUDIO",
    isCutout: true,
    gradeProfile: "CUTOUT_CLEAN",
    objectPosition: "50% 45%",
    studioScale: 1.0,
  },
  {
    id: "guitar_spotlight",
    src: "/studio/photo_alex_guitar.jpg",
    title: "Acoustic Spotlight",
    subtitle: "Unplugged Composition · Late Night",
    category: "STUDIO",
    isCutout: false,
    gradeProfile: "SPOTLIGHT_DARK",
    objectPosition: "50% 58%",
    studioScale: 1.02,
  },
  {
    id: "white_minimal",
    src: "/studio/photo_alex_white.png",
    title: "Monochrome Vision",
    subtitle: "Artist Portrait · Unified Stage",
    category: "PORTRAIT",
    isCutout: true,
    gradeProfile: "CUTOUT_CLEAN",
    objectPosition: "50% 35%",
    studioScale: 1.0,
  },
  {
    id: "crimson_suit",
    src: "/studio/photo_alex_red_suit.jpg",
    title: "Crimson Edition",
    subtitle: "Press & Release Editorial",
    category: "STYLE",
    isCutout: false,
    gradeProfile: "CRIMSON_POP",
    objectPosition: "50% 24%",
    studioScale: 1.04,
  },
  {
    id: "noir_suit",
    src: "/studio/photo_alex_black_suit.jpg",
    title: "Midnight Arrival",
    subtitle: "Black Label Press Frame",
    category: "STYLE",
    isCutout: false,
    gradeProfile: "CINEMA_DARK",
    objectPosition: "50% 28%",
    studioScale: 1.02,
  },
  {
    id: "city_dusk",
    src: "/studio/photo_alex_denim.jpg",
    title: "Skyline Pulse",
    subtitle: "Urban Studio Promo",
    category: "PORTRAIT",
    isCutout: false,
    gradeProfile: "CINEMA_DARK",
    objectPosition: "50% 26%",
    studioScale: 1.03,
  },
  {
    id: "street_stance",
    src: "/studio/photo_alex_street.jpg",
    title: "Off-Stage Energy",
    subtitle: "Full-Frame Artist Look",
    category: "STYLE",
    isCutout: false,
    gradeProfile: "OUTDOOR_COOL",
    objectPosition: "49% 28%",
    studioScale: 1.18,
  },
  {
    id: "sonic_bloom",
    src: "/studio/photo_alex_bloom.jpg",
    title: "Sonic Bloom",
    subtitle: "Ambient Visual Direction",
    category: "ART",
    isCutout: false,
    gradeProfile: "DREAM_DUSK",
    objectPosition: "50% 50%",
    studioScale: 1.02,
  },
];

export const STUDIO_ZONES: StudioZone[] = [
  {
    id: "control_room",
    tabLabel: "Control Room",
    title: "Hybrid Mixing & Monitoring Desk",
    description:
      "Calibrated for tight low-end translation, crisp vocal separation, and wide stereo imaging. Acoustic wood slat diffusers and corner absorption keep every mix decision accurate from phone speakers to club rigs.",
    imageSrc: "/studio/img_studio_console_setup_1797606593263.jpg",
    specs: [
      { label: "MONITORING", value: "Dual Nearfield Reference" },
      { label: "WORKFLOW", value: "Hybrid DAW + DSP Console" },
      { label: "ACOUSTICS", value: "Wood Slat Diffusers & Traps" },
      { label: "SAMPLE RATE", value: "Up to 24-Bit / 96 kHz" },
    ],
    accentIndex: 0,
  },
  {
    id: "vocal_booth",
    tabLabel: "Vocal Booth",
    title: "Isolated Vocal & Instrument Suite",
    description:
      "A calm, focused booth engineered to capture intimate acoustic guitar plucks and powerhouse studio vocals without room flutter or outside street noise.",
    imageSrc: "/studio/img_studio_vocal_booth_1797606593179.jpg",
    specs: [
      { label: "CAPTURE", value: "Large-Diaphragm Condenser" },
      { label: "ISOLATION", value: "Shock Mount & Pop Shield" },
      { label: "CREATIVE", value: "MIDI Keys & Acoustic Rack" },
      { label: "LIGHTING", value: "Mood-Tuned Ambient LED" },
    ],
    accentIndex: 1,
  },
  {
    id: "live_stage",
    tabLabel: "Acoustic",
    title: "Songwriting & Unplugged Corner",
    description:
      "From raw chord sketches on acoustic guitar to structured hooks and vocal harmonies, every track starts with feel and authentic musical storytelling.",
    imageSrc: "/studio/photo_alex_guitar.jpg",
    specs: [
      { label: "INSTRUMENTS", value: "Acoustic Guitar & Keys" },
      { label: "DIRECTION", value: "Vocal Arrangement & Coaching" },
      { label: "REVISITS", value: "Collaborative Take Comping" },
      { label: "LOCATION", value: "New Baneshwor, Kathmandu" },
    ],
    accentIndex: 2,
  },
  {
    id: "mastering",
    tabLabel: "Mastering",
    title: "Final Polish & Release Readiness",
    description:
      "Transparent multi-band tone shaping, gentle analog-style saturation, true-peak limiting, and loudness balancing tailored for Spotify, YouTube, Apple Music, and TikTok.",
    imageSrc: "/studio/img_studio_stage_bg_1797606591033.jpg",
    specs: [
      { label: "EQUALIZATION", value: "Precision Linear & Sculpt EQ" },
      { label: "DYNAMICS", value: "Soft Saturation & Limiter" },
      { label: "FORMATS", value: "WAV Master + Streaming MP3" },
      { label: "DELIVERY", value: "Radio, Club & Acapella Stems" },
    ],
    accentIndex: 0,
  },
];

export const STUDIO_SERVICES: StudioService[] = [
  {
    id: "vocal_recording",
    title: "Vocal Recording",
    tag: "TRACKING",
    description:
      "Clean, expressive vocal capture with real-time headphone monitoring and guided take selection.",
    deliverables: ["Treated Booth", "Comping", "Raw WAVs"],
    accentIndex: 0,
  },
  {
    id: "audio_mixing",
    title: "Pro Mixing",
    tag: "BALANCE",
    description:
      "Precision EQ, compression, stereo placement, vocal tuning, and spatial FX for punchy, radio-ready depth.",
    deliverables: ["Multi-Track Mix", "Vocal FX", "Revisions"],
    accentIndex: 1,
  },
  {
    id: "mastering_service",
    title: "Mastering",
    tag: "FINISH",
    description:
      "Cohesive loudness, warmth, and clarity optimized for every major streaming platform.",
    deliverables: ["24-Bit Master", "LUFS Check", "Clean Cuts"],
    accentIndex: 2,
  },
  {
    id: "beat_production",
    title: "Music Production",
    tag: "CREATE",
    description:
      "Custom instrumentals, pop/R&B/hip-hop beats, and modern arrangements shaped around your voice.",
    deliverables: ["Custom Beat", "Full Stems", "Arrangement"],
    accentIndex: 3,
  },
];

export const SOCIAL_PLATFORMS: SocialPlatform[] = [
  {
    key: "whatsapp",
    displayName: "WhatsApp",
    baseUrl: "https://wa.me/",
    homeUrl: `https://wa.me/${STUDIO_CONTACT.phoneWhatsApp}`,
    handlePrefix: "",
    color: "#25D366",
  },
  {
    key: "youtube",
    displayName: "YouTube",
    baseUrl: "https://www.youtube.com/@",
    homeUrl: "https://www.youtube.com",
    handlePrefix: "@",
    color: "#FF3333",
  },
  {
    key: "instagram",
    displayName: "Instagram",
    baseUrl: "https://www.instagram.com/",
    homeUrl: "https://www.instagram.com",
    handlePrefix: "@",
    color: "#E1306C",
  },
  {
    key: "tiktok",
    displayName: "TikTok",
    baseUrl: "https://www.tiktok.com/@",
    homeUrl: "https://www.tiktok.com",
    handlePrefix: "@",
    color: "#25F4EE",
  },
  {
    key: "facebook",
    displayName: "Facebook",
    baseUrl: "https://www.facebook.com/",
    homeUrl: "https://www.facebook.com",
    handlePrefix: "",
    color: "#3B82F6",
  },
  {
    key: "spotify",
    displayName: "Spotify",
    baseUrl: "https://open.spotify.com/search/",
    homeUrl: "https://open.spotify.com",
    handlePrefix: "",
    color: "#1DB954",
  },
  {
    key: "soundcloud",
    displayName: "SoundCloud",
    baseUrl: "https://soundcloud.com/",
    homeUrl: "https://soundcloud.com",
    handlePrefix: "",
    color: "#FF5500",
  },
];

export const STUDIO_GROOVES: StudioGroove[] = [
  { id: "midnight", title: "Midnight Wave", keyLabel: "F MIN", defaultBpm: 96 },
  { id: "pulse", title: "Future Pulse", keyLabel: "C MIN", defaultBpm: 118 },
  { id: "glow", title: "Velvet Horizon", keyLabel: "A MIN", defaultBpm: 84 },
];

export const EQ_PRESETS: EqPreset[] = [
  { id: "flat", label: "Flat", bandsDb: [0, 0, 0, 0, 0] },
  { id: "vocal", label: "Vocal Air", bandsDb: [-2, -1, 2.5, 4, 3] },
  { id: "bass", label: "Deep Bass", bandsDb: [6, 3.5, -1, 1.5, 2.5] },
  { id: "bright", label: "Future", bandsDb: [2, 0, 1.5, 4.5, 6] },
  { id: "warm", label: "Analog", bandsDb: [3.5, 2, 0.5, -1, -2] },
];

export function createDefaultChannels(): MixerChannelState[] {
  return [
    { index: 0, name: "Kick", shortName: "KCK", fader: 0.8, pan: 0, eqLow: 0, eqMid: 0, eqHigh: 0, isMuted: false, isSolo: false },
    { index: 1, name: "Drums", shortName: "DRM", fader: 0.72, pan: 0.06, eqLow: 0, eqMid: 0, eqHigh: 0, isMuted: false, isSolo: false },
    { index: 2, name: "Sub Bass", shortName: "BAS", fader: 0.74, pan: 0, eqLow: 0, eqMid: 0, eqHigh: 0, isMuted: false, isSolo: false },
    { index: 3, name: "Synth Pad", shortName: "PAD", fader: 0.62, pan: -0.1, eqLow: 0, eqMid: 0, eqHigh: 0, isMuted: false, isSolo: false },
    { index: 4, name: "Arp", shortName: "ARP", fader: 0.56, pan: 0.14, eqLow: 0, eqMid: 0, eqHigh: 0, isMuted: false, isSolo: false },
    { index: 5, name: "Lead", shortName: "LED", fader: 0.68, pan: 0, eqLow: 0, eqMid: 0, eqHigh: 0, isMuted: false, isSolo: false },
  ];
}

export function createDefaultMaster(): MasterBusState {
  return {
    fader: 0.8,
    pan: 0,
    eqBandsDb: [0, 0, 0, 0, 0],
    activePresetId: "flat",
    reverb: 0.28,
    delay: 0.2,
    warmth: 0.14,
    limiterEnabled: true,
  };
}

export function isSafeHttpUrl(raw: string): boolean {
  try {
    const parsed = new URL(raw);
    return parsed.protocol === "https:" || parsed.protocol === "http:";
  } catch {
    return false;
  }
}

export function extractYouTubeVideoId(input: string): string | null {
  const trimmed = input.trim();
  if (!trimmed) return null;
  if (/^[A-Za-z0-9_-]{11}$/.test(trimmed)) return trimmed;
  const patterns = [
    /(?:youtube\.com\/watch\?(?:.*&)?v=)([A-Za-z0-9_-]{11})/,
    /(?:youtu\.be\/)([A-Za-z0-9_-]{11})/,
    /(?:youtube\.com\/embed\/)([A-Za-z0-9_-]{11})/,
    /(?:youtube\.com\/shorts\/)([A-Za-z0-9_-]{11})/,
    /(?:youtube\.com\/live\/)([A-Za-z0-9_-]{11})/,
  ];
  for (const pattern of patterns) {
    const match = pattern.exec(trimmed);
    if (match?.[1]) return match[1];
  }
  return null;
}

export function getYouTubeUrls(song: YouTubeSong) {
  const videoId = extractYouTubeVideoId(song.rawUrl);
  const thumbnailUrl = videoId
    ? `https://img.youtube.com/vi/${videoId}/hqdefault.jpg`
    : null;
  const embedUrl = videoId
    ? `https://www.youtube-nocookie.com/embed/${videoId}?autoplay=1&rel=0&playsinline=1`
    : null;
  let externalUrl = `https://www.youtube.com/results?search_query=${encodeURIComponent(song.fallbackSearchQuery)}`;
  if (videoId) {
    externalUrl = `https://www.youtube.com/watch?v=${videoId}`;
  } else {
    const trimmed = song.rawUrl.trim();
    if (isSafeHttpUrl(trimmed)) {
      externalUrl = trimmed;
    }
  }
  return { videoId, thumbnailUrl, embedUrl, externalUrl };
}

export function resolveSocialUrl(platform: SocialPlatform, rawInput: string): string {
  const trimmed = rawInput.trim();
  if (platform.key === "whatsapp" && !trimmed) return platform.homeUrl;
  if (!trimmed) return "";
  if (isSafeHttpUrl(trimmed)) return trimmed;
  const cleaned = trimmed.replace(/^@+/, "");
  if (platform.key === "whatsapp") {
    const digits = cleaned.replace(/\D/g, "");
    return digits ? `${platform.baseUrl}${digits}` : platform.homeUrl;
  }
  if (platform.key === "spotify") {
    return `${platform.baseUrl}${encodeURIComponent(cleaned)}`;
  }
  return `${platform.baseUrl}${encodeURIComponent(cleaned)}`;
}

const NOTE_NAMES = ["C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"] as const;

export function midiNoteName(midi: number): string {
  const safe = Math.max(0, Math.min(127, Math.round(midi)));
  const octave = Math.floor(safe / 12) - 1;
  return `${NOTE_NAMES[safe % 12]}${octave}`;
}

export function midiToFreq(midi: number): number {
  return 440 * Math.pow(2, (midi - 69) / 12);
}

export function channelLinearGain(fader: number): number {
  if (fader <= 0.005) return 0;
  const shaped = fader / 0.78;
  return Math.min(shaped * shaped * shaped, 1.85);
}

export function masterLinearGain(fader: number): number {
  if (fader <= 0.005) return 0;
  const shaped = fader / 0.8;
  return Math.min(shaped * shaped, 1.6);
}

export function gainToDbLabel(fader: number, linearGain: number): string {
  if (fader <= 0.005 || linearGain <= 0.0001) return "-INF";
  const db = 20 * Math.log10(linearGain);
  const rounded = Math.round(db * 10) / 10;
  return rounded > 0 ? `+${rounded.toFixed(1)}` : rounded.toFixed(1);
}

export function formatTimeSec(sec: number): string {
  if (!Number.isFinite(sec) || sec <= 0) return "0:00";
  const total = Math.floor(sec);
  const mins = Math.floor(total / 60);
  const rem = total % 60;
  return `${mins}:${rem.toString().padStart(2, "0")}`;
}

export function clamp(val: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, val));
}

export function zoneAccent(index: number): string {
  return ZONE_ACCENTS[Math.abs(index) % ZONE_ACCENTS.length];
}
