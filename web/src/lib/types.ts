export type StudioTab = "studio" | "midi" | "mixer" | "gallery" | "contact";

export type PhotoCategory = "ALL" | "STUDIO" | "PORTRAIT" | "STYLE" | "ART";

export type GradeProfile =
  | "CUTOUT_CLEAN"
  | "SPOTLIGHT_DARK"
  | "CINEMA_DARK"
  | "CRIMSON_POP"
  | "OUTDOOR_COOL"
  | "DREAM_DUSK";

export interface StudioPhoto {
  id: string;
  src: string;
  title: string;
  subtitle: string;
  category: Exclude<PhotoCategory, "ALL">;
  isCutout: boolean;
  gradeProfile: GradeProfile;
  objectPosition: string;
  studioScale: number;
}

export interface StudioZone {
  id: string;
  tabLabel: string;
  title: string;
  description: string;
  imageSrc: string;
  specs: Array<{ label: string; value: string }>;
  accentIndex: number;
}

export interface StudioService {
  id: string;
  title: string;
  tag: string;
  description: string;
  deliverables: string[];
  accentIndex: number;
}

export type SocialPlatformKey =
  | "whatsapp"
  | "youtube"
  | "instagram"
  | "tiktok"
  | "facebook"
  | "spotify"
  | "soundcloud";

export interface SocialPlatform {
  key: SocialPlatformKey;
  displayName: string;
  baseUrl: string;
  homeUrl: string;
  handlePrefix: string;
  color: string;
}

export interface YouTubeSong {
  slot: number;
  title: string;
  subtitle: string;
  tag: string;
  rawUrl: string;
  fallbackSearchQuery: string;
  fallbackCoverSrc: string;
  isCutoutCover: boolean;
  accentIndex: number;
}

export type MidiViewMode = "DUAL" | "PIANO" | "GUITAR";
export type PianoTone = "GRAND" | "ELECTRIC" | "FUTURE_SYNTH";
export type GuitarTone = "ACOUSTIC" | "STEEL" | "ELECTRIC";
export type MidiInstrumentType = "PIANO" | "GUITAR";

export interface GuitarChord {
  name: string;
  frets: number[];
}

export interface MidiRecordedEvent {
  timeMs: number;
  midiNote: number;
  isNoteOn: boolean;
  instrument: MidiInstrumentType;
  stringIndex: number;
}

export type MixerMode = "STEM_SYNTH" | "LOCAL_TRACK";
export type GrooveId = "midnight" | "pulse" | "glow";

export interface StudioGroove {
  id: GrooveId;
  title: string;
  keyLabel: string;
  defaultBpm: number;
}

export interface EqPreset {
  id: string;
  label: string;
  bandsDb: [number, number, number, number, number];
}

export interface MixerChannelState {
  index: number;
  name: string;
  shortName: string;
  fader: number; // 0..1 (unity at 0.78)
  pan: number; // -1..+1
  eqLow: number; // -12..+12 dB
  eqMid: number; // -12..+12 dB
  eqHigh: number; // -12..+12 dB
  isMuted: boolean;
  isSolo: boolean;
}

export interface MasterBusState {
  fader: number; // 0..1 (unity at 0.80)
  pan: number; // -1..+1
  eqBandsDb: [number, number, number, number, number];
  activePresetId: string | null;
  reverb: number; // 0..1
  delay: number; // 0..1
  warmth: number; // 0..1
  limiterEnabled: boolean;
}

export interface LocalTrackInfo {
  name: string;
  durationSec: number;
  currentSec: number;
}

export interface SavedMixPreset {
  grooveId: GrooveId;
  bpm: number;
  channels: MixerChannelState[];
  master: MasterBusState;
}

export interface BookingDraft {
  name: string;
  contact: string;
  selectedServiceTitle: string;
  message: string;
  includeVibe: boolean;
  nameError: string | null;
  messageError: string | null;
}

export interface MidiStudioState {
  viewMode: MidiViewMode;
  pianoTone: PianoTone;
  guitarTone: GuitarTone;
  baseOctave: number;
  fretOffset: number;
  sustain: boolean;
  chordAssist: boolean;
  selectedChordName: string;
  activePianoNotes: number[];
  stringPulseTicks: [number, number, number, number, number, number];
  lastNoteLabel: string;
  volume: number;
  reverb: number;
  isRecording: boolean;
  isPlayingLoop: boolean;
  recordedNoteCount: number;
  metronomeEnabled: boolean;
  connectedDeviceName: string | null;
}

export interface ToastMessage {
  id: number;
  text: string;
}
