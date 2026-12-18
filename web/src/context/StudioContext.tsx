"use client";

import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import {
  DEFAULT_YOUTUBE_SONGS,
  EQ_PRESETS,
  GUITAR_CHORDS,
  GUITAR_OPEN_MIDI,
  STUDIO_GROOVES,
  clamp,
  createDefaultChannels,
  createDefaultMaster,
  midiNoteName,
} from "@/lib/catalog";
import { MidiSynthEngine, connectHardwareMidi } from "@/lib/midiEngine";
import { type MeterFrame, MixerAudioEngine } from "@/lib/mixerEngine";
import type {
  BookingDraft,
  GrooveId,
  GuitarChord,
  GuitarTone,
  LocalTrackInfo,
  MasterBusState,
  MidiRecordedEvent,
  MidiStudioState,
  MidiViewMode,
  MixerChannelState,
  MixerMode,
  PhotoCategory,
  PianoTone,
  SavedMixPreset,
  SocialPlatformKey,
  StudioTab,
  ToastMessage,
  YouTubeSong,
} from "@/lib/types";

const STORAGE_YT = "alex_studio_youtube_v1";
const STORAGE_SOCIAL = "alex_studio_social_v1";
const STORAGE_MIX = "alex_studio_mix_v1";

type SocialLinksMap = Record<SocialPlatformKey, string>;

const EMPTY_SOCIAL: SocialLinksMap = {
  whatsapp: "",
  youtube: "",
  instagram: "",
  tiktok: "",
  facebook: "",
  spotify: "",
  soundcloud: "",
};

const INITIAL_MIDI: MidiStudioState = {
  viewMode: "DUAL",
  pianoTone: "GRAND",
  guitarTone: "ACOUSTIC",
  baseOctave: 4,
  fretOffset: 0,
  sustain: false,
  chordAssist: false,
  selectedChordName: "Em",
  activePianoNotes: [],
  stringPulseTicks: [0, 0, 0, 0, 0, 0],
  lastNoteLabel: "READY",
  volume: 0.8,
  reverb: 0.28,
  isRecording: false,
  isPlayingLoop: false,
  recordedNoteCount: 0,
  metronomeEnabled: false,
  connectedDeviceName: null,
};

interface StudioContextValue {
  activeTab: StudioTab;
  navigate: (tab: StudioTab) => void;
  selectedZoneId: string;
  setSelectedZoneId: (id: string) => void;

  // Gallery
  photoCategory: PhotoCategory;
  setPhotoCategory: (cat: PhotoCategory) => void;
  unifiedStudioStage: boolean;
  setUnifiedStudioStage: (val: boolean) => void;
  lightboxPhotoId: string | null;
  setLightboxPhotoId: (id: string | null) => void;

  // YouTube
  youtubeSongs: YouTubeSong[];
  activeYouTubeSlot: number | null;
  playYouTubeInline: (slot: number) => void;
  closeYouTubeInline: () => void;
  saveYouTubeSongs: (updates: Array<{ title: string; rawUrl: string }>) => void;

  // Social & Booking
  socialLinks: SocialLinksMap;
  saveSocialLinks: (next: SocialLinksMap) => void;
  booking: BookingDraft;
  updateBooking: (patch: Partial<BookingDraft>) => void;
  prefillBookingForService: (serviceTitle: string, attachVibe?: boolean) => void;
  validateBooking: () => boolean;
  buildBookingMessage: () => string;

  // Mixer
  mixerMode: MixerMode;
  setMixerMode: (mode: MixerMode) => void;
  grooveId: GrooveId;
  selectGroove: (id: GrooveId) => void;
  bpm: number;
  setBpm: (bpm: number) => void;
  channels: MixerChannelState[];
  master: MasterBusState;
  isPlaying: boolean;
  barBeat: { bar: number; beat: number };
  localTrack: LocalTrackInfo | null;
  nowPlayingTitle: string;
  togglePlayPause: () => void;
  stopPlayback: () => void;
  pauseAllAudio: () => void;
  updateChannel: (index: number, patch: Partial<MixerChannelState>) => void;
  updateMaster: (patch: Partial<MasterBusState>) => void;
  updateMasterEqBand: (bandIndex: number, db: number) => void;
  applyEqPreset: (presetId: string) => void;
  resetConsole: () => void;
  saveMixPreset: () => void;
  loadLocalTrack: (file: File) => void;
  seekLocalTrack: (sec: number) => void;
  readMeters: () => MeterFrame;

  // MIDI
  midi: MidiStudioState;
  setMidiViewMode: (mode: MidiViewMode) => void;
  setPianoTone: (tone: PianoTone) => void;
  setGuitarTone: (tone: GuitarTone) => void;
  shiftOctave: (delta: number) => void;
  setFretOffset: (offset: number) => void;
  setMidiSustain: (enabled: boolean) => void;
  toggleChordAssist: () => void;
  playPianoNote: (note: number, velocity?: number) => void;
  releasePianoNote: (note: number) => void;
  pluckGuitarString: (stringIndex: number, fretOffsetInChord: number) => void;
  selectGuitarChord: (chord: GuitarChord, strumNow?: boolean) => void;
  setMidiVolume: (val: number) => void;
  setMidiReverb: (val: number) => void;
  toggleMidiRecording: () => void;
  toggleMidiLoopPlayback: () => void;
  clearMidiRecording: () => void;
  toggleMetronome: () => void;

  // Utilities & Toasts
  toasts: ToastMessage[];
  showToast: (text: string) => void;
  copyText: (text: string) => void;
}

const StudioContext = createContext<StudioContextValue | null>(null);

export function StudioProvider({ children }: { children: React.ReactNode }) {
  const [activeTab, setActiveTab] = useState<StudioTab>("studio");
  const [selectedZoneId, setSelectedZoneId] = useState("control_room");

  const [photoCategory, setPhotoCategory] = useState<PhotoCategory>("ALL");
  const [unifiedStudioStage, setUnifiedStudioStage] = useState(true);
  const [lightboxPhotoId, setLightboxPhotoId] = useState<string | null>(null);

  const [youtubeSongs, setYoutubeSongs] = useState<YouTubeSong[]>(DEFAULT_YOUTUBE_SONGS);
  const [activeYouTubeSlot, setActiveYouTubeSlot] = useState<number | null>(null);

  const [socialLinks, setSocialLinks] = useState<SocialLinksMap>(EMPTY_SOCIAL);
  const [booking, setBooking] = useState<BookingDraft>({
    name: "",
    contact: "",
    selectedServiceTitle: "Vocal Recording",
    message: "",
    includeVibe: false,
    nameError: null,
    messageError: null,
  });

  const [mixerMode, setMixerModeState] = useState<MixerMode>("STEM_SYNTH");
  const [grooveId, setGrooveId] = useState<GrooveId>("midnight");
  const [bpm, setBpmState] = useState(96);
  const [channels, setChannels] = useState<MixerChannelState[]>(createDefaultChannels);
  const [master, setMaster] = useState<MasterBusState>(createDefaultMaster);
  const [isStemPlaying, setIsStemPlaying] = useState(false);
  const [isLocalPlaying, setIsLocalPlaying] = useState(false);
  const [barBeat, setBarBeat] = useState({ bar: 1, beat: 1 });
  const [localTrack, setLocalTrack] = useState<LocalTrackInfo | null>(null);

  const [midi, setMidi] = useState<MidiStudioState>(INITIAL_MIDI);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const mixerEngineRef = useRef<MixerAudioEngine | null>(null);
  const midiEngineRef = useRef<MidiSynthEngine | null>(null);
  const toastCounterRef = useRef(0);

  // MIDI recording refs
  const isRecordingRef = useRef(false);
  const recordStartRef = useRef(0);
  const recordedEventsRef = useRef<MidiRecordedEvent[]>([]);
  const recordDurationRef = useRef(0);
  const loopTimersRef = useRef<number[]>([]);
  const loopIntervalRef = useRef<number | null>(null);
  const metronomeTimerRef = useRef<number | null>(null);
  const metronomeBeatRef = useRef(0);
  const strumTimersRef = useRef<number[]>([]);

  const chordAssistRef = useRef(false);
  chordAssistRef.current = midi.chordAssist;
  const fretOffsetRef = useRef(0);
  fretOffsetRef.current = midi.fretOffset;

  const getMixerEngine = useCallback(() => {
    if (!mixerEngineRef.current) {
      mixerEngineRef.current = new MixerAudioEngine();
    }
    return mixerEngineRef.current;
  }, []);

  const getMidiEngine = useCallback(() => {
    if (!midiEngineRef.current) {
      midiEngineRef.current = new MidiSynthEngine();
    }
    return midiEngineRef.current;
  }, []);

  const showToast = useCallback((text: string) => {
    const id = ++toastCounterRef.current;
    setToasts((prev) => [...prev.slice(-2), { id, text }]);
    window.setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 2800);
  }, []);

  // Hydrate persisted state from localStorage after mount
  useEffect(() => {
    try {
      const rawYt = window.localStorage.getItem(STORAGE_YT);
      if (rawYt) {
        const parsed = JSON.parse(rawYt) as Array<{ title?: string; rawUrl?: string }>;
        if (Array.isArray(parsed)) {
          setYoutubeSongs(
            DEFAULT_YOUTUBE_SONGS.map((def, idx) => ({
              ...def,
              title: parsed[idx]?.title?.trim() || def.title,
              rawUrl: typeof parsed[idx]?.rawUrl === "string" ? parsed[idx].rawUrl.trim() : "",
            }))
          );
        }
      }
      const rawSocial = window.localStorage.getItem(STORAGE_SOCIAL);
      if (rawSocial) {
        const parsed = JSON.parse(rawSocial) as Partial<SocialLinksMap>;
        if (parsed && typeof parsed === "object") {
          setSocialLinks({ ...EMPTY_SOCIAL, ...parsed });
        }
      }
      const rawMix = window.localStorage.getItem(STORAGE_MIX);
      if (rawMix) {
        const parsed = JSON.parse(rawMix) as Partial<SavedMixPreset>;
        if (parsed.grooveId && STUDIO_GROOVES.some((g) => g.id === parsed.grooveId)) {
          setGrooveId(parsed.grooveId);
        }
        if (typeof parsed.bpm === "number") {
          setBpmState(clamp(Math.round(parsed.bpm), 60, 180));
        }
        if (Array.isArray(parsed.channels) && parsed.channels.length === 6) {
          setChannels(parsed.channels);
        }
        if (parsed.master && Array.isArray(parsed.master.eqBandsDb)) {
          setMaster({ ...createDefaultMaster(), ...parsed.master });
        }
      }
    } catch {
      // Ignore corrupt localStorage entries
    }
  }, []);

  // Keep engine parameters synchronized
  useEffect(() => {
    const engine = getMixerEngine();
    engine.syncChannels(channels);
  }, [channels, getMixerEngine]);

  useEffect(() => {
    const engine = getMixerEngine();
    engine.syncMaster(master);
  }, [master, getMixerEngine]);

  useEffect(() => {
    const engine = getMixerEngine();
    engine.setGroove(grooveId);
  }, [grooveId, getMixerEngine]);

  useEffect(() => {
    const engine = getMixerEngine();
    engine.setBpm(bpm);
  }, [bpm, getMixerEngine]);

  useEffect(() => {
    const engine = getMixerEngine();
    engine.setBeatListener((bar, beat) => {
      setBarBeat((prev) => (prev.bar === bar && prev.beat === beat ? prev : { bar, beat }));
    });
    return () => {
      engine.dispose();
      midiEngineRef.current?.allNotesOff();
      for (const t of loopTimersRef.current) window.clearTimeout(t);
      if (loopIntervalRef.current !== null) window.clearInterval(loopIntervalRef.current);
      if (metronomeTimerRef.current !== null) window.clearInterval(metronomeTimerRef.current);
      for (const t of strumTimersRef.current) window.clearTimeout(t);
    };
  }, [getMixerEngine]);

  const stopMidiLoopInternal = useCallback(() => {
    for (const t of loopTimersRef.current) window.clearTimeout(t);
    loopTimersRef.current = [];
    if (loopIntervalRef.current !== null) {
      window.clearInterval(loopIntervalRef.current);
      loopIntervalRef.current = null;
    }
    setMidi((prev) => (prev.isPlayingLoop ? { ...prev, isPlayingLoop: false } : prev));
  }, []);

  const stopMetronomeInternal = useCallback(() => {
    if (metronomeTimerRef.current !== null) {
      window.clearInterval(metronomeTimerRef.current);
      metronomeTimerRef.current = null;
    }
    setMidi((prev) => (prev.metronomeEnabled ? { ...prev, metronomeEnabled: false } : prev));
  }, []);

  const pauseAllAudio = useCallback(() => {
    const engine = getMixerEngine();
    engine.pauseStems();
    engine.pauseLocalTrack();
    setIsStemPlaying(false);
    setIsLocalPlaying(false);
    stopMidiLoopInternal();
    stopMetronomeInternal();
    midiEngineRef.current?.allNotesOff();
  }, [getMixerEngine, stopMetronomeInternal, stopMidiLoopInternal]);

  const navigate = useCallback((tab: StudioTab) => {
    setActiveTab(tab);
    if (tab !== "studio") {
      setActiveYouTubeSlot(null);
    }
    if (typeof window !== "undefined") {
      window.scrollTo({ top: 0, behavior: "smooth" });
    }
  }, []);

  // YouTube actions
  const playYouTubeInline = useCallback(
    (slot: number) => {
      pauseAllAudio();
      setActiveYouTubeSlot(slot);
    },
    [pauseAllAudio]
  );

  const closeYouTubeInline = useCallback(() => {
    setActiveYouTubeSlot(null);
  }, []);

  const saveYouTubeSongs = useCallback(
    (updates: Array<{ title: string; rawUrl: string }>) => {
      const next = DEFAULT_YOUTUBE_SONGS.map((def, idx) => ({
        ...def,
        title: updates[idx]?.title?.trim() || def.title,
        rawUrl: updates[idx]?.rawUrl?.trim() ?? "",
      }));
      setYoutubeSongs(next);
      setActiveYouTubeSlot(null);
      try {
        window.localStorage.setItem(
          STORAGE_YT,
          JSON.stringify(next.map((s) => ({ title: s.title, rawUrl: s.rawUrl })))
        );
      } catch {
        // Ignore storage quota errors
      }
      showToast("YouTube songs updated");
    },
    [showToast]
  );

  // Social & Booking
  const saveSocialLinks = useCallback(
    (next: SocialLinksMap) => {
      setSocialLinks(next);
      try {
        window.localStorage.setItem(STORAGE_SOCIAL, JSON.stringify(next));
      } catch {
        // Ignore storage errors
      }
      showToast("Social links updated");
    },
    [showToast]
  );

  const updateBooking = useCallback((patch: Partial<BookingDraft>) => {
    setBooking((prev) => ({ ...prev, ...patch }));
  }, []);

  const prefillBookingForService = useCallback(
    (serviceTitle: string, attachVibe = false) => {
      setBooking((prev) => ({
        ...prev,
        selectedServiceTitle: serviceTitle,
        includeVibe: attachVibe ? true : prev.includeVibe,
      }));
      navigate("contact");
    },
    [navigate]
  );

  const validateBooking = useCallback(() => {
    const nameError = booking.name.trim() ? null : "Please enter your name";
    const messageError = booking.message.trim()
      ? null
      : "Please share a brief note about your project";
    setBooking((prev) => ({ ...prev, nameError, messageError }));
    return !nameError && !messageError;
  }, [booking.message, booking.name]);

  const buildBookingMessage = useCallback(() => {
    const groove = STUDIO_GROOVES.find((g) => g.id === grooveId) ?? STUDIO_GROOVES[0];
    const lines = [
      "Hello Alex Music Studio,",
      `Name: ${booking.name.trim()}`,
      booking.contact.trim() ? `Contact: ${booking.contact.trim()}` : null,
      `Service: ${booking.selectedServiceTitle}`,
      booking.includeVibe ? `Reference Vibe: ${groove.title} (${bpm} BPM, ${groove.keyLabel})` : null,
      `Details: ${booking.message.trim()}`,
    ].filter((line): line is string => Boolean(line));
    return lines.join("\n");
  }, [booking, bpm, grooveId]);

  // Mixer actions
  const setMixerMode = useCallback(
    (mode: MixerMode) => {
      const engine = getMixerEngine();
      if (mode === "LOCAL_TRACK") {
        engine.pauseStems();
        setIsStemPlaying(false);
      } else {
        engine.pauseLocalTrack();
        setIsLocalPlaying(false);
      }
      setMixerModeState(mode);
    },
    [getMixerEngine]
  );

  const selectGroove = useCallback((id: GrooveId) => {
    const groove = STUDIO_GROOVES.find((g) => g.id === id);
    setGrooveId(id);
    if (groove) setBpmState(groove.defaultBpm);
  }, []);

  const setBpm = useCallback((next: number) => {
    setBpmState(clamp(Math.round(next), 60, 180));
  }, []);

  const togglePlayPause = useCallback(() => {
    const engine = getMixerEngine();
    setActiveYouTubeSlot(null);
    if (mixerMode === "STEM_SYNTH") {
      if (isStemPlaying) {
        engine.pauseStems();
        setIsStemPlaying(false);
      } else {
        engine.startStems();
        setIsStemPlaying(true);
      }
    } else {
      if (!localTrack) {
        showToast("Upload an audio file first");
        return;
      }
      if (isLocalPlaying) {
        engine.pauseLocalTrack();
        setIsLocalPlaying(false);
      } else {
        void engine.playLocalTrack().then((ok) => {
          setIsLocalPlaying(ok);
          if (!ok) showToast("Unable to play selected audio file");
        });
      }
    }
  }, [getMixerEngine, isLocalPlaying, isStemPlaying, localTrack, mixerMode, showToast]);

  const stopPlayback = useCallback(() => {
    const engine = getMixerEngine();
    if (mixerMode === "STEM_SYNTH") {
      engine.stopStems();
      setIsStemPlaying(false);
      setBarBeat({ bar: 1, beat: 1 });
    } else {
      engine.stopLocalTrack();
      setIsLocalPlaying(false);
      setLocalTrack((prev) => (prev ? { ...prev, currentSec: 0 } : null));
    }
  }, [getMixerEngine, mixerMode]);

  const updateChannel = useCallback((index: number, patch: Partial<MixerChannelState>) => {
    setChannels((prev) => prev.map((ch) => (ch.index === index ? { ...ch, ...patch } : ch)));
  }, []);

  const updateMaster = useCallback((patch: Partial<MasterBusState>) => {
    setMaster((prev) => ({ ...prev, ...patch }));
  }, []);

  const updateMasterEqBand = useCallback((bandIndex: number, db: number) => {
    setMaster((prev) => {
      const nextBands = [...prev.eqBandsDb] as [number, number, number, number, number];
      nextBands[bandIndex] = clamp(Math.round(db * 2) / 2, -12, 12);
      return { ...prev, eqBandsDb: nextBands, activePresetId: null };
    });
  }, []);

  const applyEqPreset = useCallback((presetId: string) => {
    const preset = EQ_PRESETS.find((p) => p.id === presetId);
    if (!preset) return;
    setMaster((prev) => ({
      ...prev,
      eqBandsDb: [...preset.bandsDb] as [number, number, number, number, number],
      activePresetId: preset.id,
    }));
  }, []);

  const resetConsole = useCallback(() => {
    setChannels(createDefaultChannels());
    setMaster(createDefaultMaster());
    setGrooveId("midnight");
    setBpmState(96);
    showToast("Console reset to studio defaults");
  }, [showToast]);

  const saveMixPreset = useCallback(() => {
    const payload: SavedMixPreset = { grooveId, bpm, channels, master };
    try {
      window.localStorage.setItem(STORAGE_MIX, JSON.stringify(payload));
      showToast("Mixer preset saved locally");
    } catch {
      showToast("Could not save mixer preset");
    }
  }, [bpm, channels, grooveId, master, showToast]);

  const loadLocalTrack = useCallback(
    (file: File) => {
      const engine = getMixerEngine();
      setIsStemPlaying(false);
      setIsLocalPlaying(false);
      setLocalTrack({ name: file.name, durationSec: 0, currentSec: 0 });
      engine.loadLocalTrack(
        file,
        (duration) =>
          setLocalTrack((prev) => (prev ? { ...prev, durationSec: duration } : null)),
        (current) =>
          setLocalTrack((prev) => (prev ? { ...prev, currentSec: current } : null)),
        () => setIsLocalPlaying(false),
        () => {
          setIsLocalPlaying(false);
          showToast("Unable to open selected audio file");
        }
      );
      showToast(`Loaded: ${file.name}`);
    },
    [getMixerEngine, showToast]
  );

  const seekLocalTrack = useCallback(
    (sec: number) => {
      getMixerEngine().seekLocalTrack(sec);
      setLocalTrack((prev) => (prev ? { ...prev, currentSec: sec } : null));
    },
    [getMixerEngine]
  );

  const readMeters = useCallback(() => getMixerEngine().readMeters(), [getMixerEngine]);

  // MIDI actions
  const triggerPianoNoteInternal = useCallback(
    (note: number, velocity: number, record: boolean) => {
      const engine = getMidiEngine();
      const notesToPlay =
        chordAssistRef.current && record ? [note, note + 4, note + 7] : [note];
      for (const n of notesToPlay) {
        engine.noteOn(n, velocity);
        if (record && isRecordingRef.current) {
          recordedEventsRef.current.push({
            timeMs: performance.now() - recordStartRef.current,
            midiNote: n,
            isNoteOn: true,
            instrument: "PIANO",
            stringIndex: 0,
          });
        }
      }
      setMidi((prev) => {
        const set = new Set(prev.activePianoNotes);
        for (const n of notesToPlay) set.add(n);
        return {
          ...prev,
          activePianoNotes: Array.from(set),
          lastNoteLabel: `PN · ${midiNoteName(note)}`,
          recordedNoteCount: record && isRecordingRef.current
            ? recordedEventsRef.current.filter((e) => e.isNoteOn).length
            : prev.recordedNoteCount,
        };
      });
    },
    [getMidiEngine]
  );

  const releasePianoNoteInternal = useCallback(
    (note: number, record: boolean) => {
      const engine = getMidiEngine();
      const notesToRelease =
        chordAssistRef.current && record ? [note, note + 4, note + 7] : [note];
      for (const n of notesToRelease) {
        engine.noteOff(n);
        if (record && isRecordingRef.current) {
          recordedEventsRef.current.push({
            timeMs: performance.now() - recordStartRef.current,
            midiNote: n,
            isNoteOn: false,
            instrument: "PIANO",
            stringIndex: 0,
          });
        }
      }
      setMidi((prev) => ({
        ...prev,
        activePianoNotes: prev.activePianoNotes.filter((n) => !notesToRelease.includes(n)),
      }));
    },
    [getMidiEngine]
  );

  const playPianoNote = useCallback(
    (note: number, velocity = 0.85) => triggerPianoNoteInternal(note, velocity, true),
    [triggerPianoNoteInternal]
  );

  const releasePianoNote = useCallback(
    (note: number) => releasePianoNoteInternal(note, true),
    [releasePianoNoteInternal]
  );

  const pluckGuitarInternal = useCallback(
    (stringIndex: number, midiNote: number, record: boolean) => {
      if (stringIndex < 0 || stringIndex > 5) return;
      getMidiEngine().pluckGuitar(midiNote, 0.88);
      if (record && isRecordingRef.current) {
        recordedEventsRef.current.push({
          timeMs: performance.now() - recordStartRef.current,
          midiNote,
          isNoteOn: true,
          instrument: "GUITAR",
          stringIndex,
        });
      }
      setMidi((prev) => {
        const ticks = [...prev.stringPulseTicks] as [number, number, number, number, number, number];
        ticks[stringIndex] = ticks[stringIndex] + 1;
        return {
          ...prev,
          stringPulseTicks: ticks,
          lastNoteLabel: `GT · ${midiNoteName(midiNote)}`,
          recordedNoteCount: record && isRecordingRef.current
            ? recordedEventsRef.current.filter((e) => e.isNoteOn).length
            : prev.recordedNoteCount,
        };
      });
    },
    [getMidiEngine]
  );

  const pluckGuitarString = useCallback(
    (stringIndex: number, fret: number) => {
      if (stringIndex < 0 || stringIndex > 5 || fret < 0) return;
      const midiNote = GUITAR_OPEN_MIDI[stringIndex] + fret + fretOffsetRef.current;
      pluckGuitarInternal(stringIndex, midiNote, true);
    },
    [pluckGuitarInternal]
  );

  const selectGuitarChord = useCallback(
    (chord: GuitarChord, strumNow = true) => {
      setMidi((prev) => ({ ...prev, selectedChordName: chord.name }));
      if (!strumNow) return;
      for (const t of strumTimersRef.current) window.clearTimeout(t);
      strumTimersRef.current = [];
      let delay = 0;
      chord.frets.forEach((fret, strIdx) => {
        if (fret >= 0) {
          const timer = window.setTimeout(() => {
            pluckGuitarString(strIdx, fret);
          }, delay);
          strumTimersRef.current.push(timer);
          delay += 34;
        }
      });
    },
    [pluckGuitarString]
  );

  const setMidiSustain = useCallback(
    (enabled: boolean) => {
      getMidiEngine().setSustain(enabled);
      setMidi((prev) => ({ ...prev, sustain: enabled }));
    },
    [getMidiEngine]
  );

  // Connect Web MIDI hardware keyboard when browser supports it
  useEffect(() => {
    const disconnect = connectHardwareMidi({
      onNoteOn: (note, vel) => playPianoNote(note, vel),
      onNoteOff: (note) => releasePianoNote(note),
      onSustainChange: (sust) => setMidiSustain(sust),
      onDeviceChange: (deviceName) =>
        setMidi((prev) => ({ ...prev, connectedDeviceName: deviceName })),
    });
    return disconnect;
  }, [playPianoNote, releasePianoNote, setMidiSustain]);

  const setMidiViewMode = useCallback((viewMode: MidiViewMode) => {
    setMidi((prev) => ({ ...prev, viewMode }));
  }, []);

  const setPianoTone = useCallback(
    (pianoTone: PianoTone) => {
      getMidiEngine().setPianoTone(pianoTone);
      setMidi((prev) => ({ ...prev, pianoTone }));
    },
    [getMidiEngine]
  );

  const setGuitarTone = useCallback(
    (guitarTone: GuitarTone) => {
      getMidiEngine().setGuitarTone(guitarTone);
      setMidi((prev) => ({ ...prev, guitarTone }));
    },
    [getMidiEngine]
  );

  const shiftOctave = useCallback((delta: number) => {
    setMidi((prev) => ({ ...prev, baseOctave: clamp(prev.baseOctave + delta, 2, 6) }));
  }, []);

  const setFretOffset = useCallback((fretOffset: number) => {
    setMidi((prev) => ({ ...prev, fretOffset: clamp(fretOffset, 0, 12) }));
  }, []);

  const toggleChordAssist = useCallback(() => {
    setMidi((prev) => ({ ...prev, chordAssist: !prev.chordAssist }));
  }, []);

  const setMidiVolume = useCallback(
    (val: number) => {
      const clamped = clamp(val, 0, 1);
      getMidiEngine().setVolume(clamped);
      setMidi((prev) => ({ ...prev, volume: clamped }));
    },
    [getMidiEngine]
  );

  const setMidiReverb = useCallback(
    (val: number) => {
      const clamped = clamp(val, 0, 1);
      getMidiEngine().setReverb(clamped);
      setMidi((prev) => ({ ...prev, reverb: clamped }));
    },
    [getMidiEngine]
  );

  const toggleMidiRecording = useCallback(() => {
    if (isRecordingRef.current) {
      isRecordingRef.current = false;
      const elapsed = Math.max(800, performance.now() - recordStartRef.current);
      recordDurationRef.current = elapsed;
      const count = recordedEventsRef.current.filter((e) => e.isNoteOn).length;
      setMidi((prev) => ({ ...prev, isRecording: false, recordedNoteCount: count }));
    } else {
      stopMidiLoopInternal();
      recordedEventsRef.current = [];
      recordStartRef.current = performance.now();
      isRecordingRef.current = true;
      setMidi((prev) => ({ ...prev, isRecording: true, recordedNoteCount: 0 }));
    }
  }, [stopMidiLoopInternal]);

  const toggleMidiLoopPlayback = useCallback(() => {
    if (midi.isPlayingLoop) {
      stopMidiLoopInternal();
      return;
    }
    const events = recordedEventsRef.current;
    if (events.length === 0) {
      showToast("Tap Rec and play a few notes first");
      return;
    }
    if (isRecordingRef.current) {
      isRecordingRef.current = false;
      recordDurationRef.current = Math.max(800, performance.now() - recordStartRef.current);
    }
    const loopLen = Math.max(
      800,
      recordDurationRef.current || (events[events.length - 1]?.timeMs ?? 1000) + 400
    );

    const schedulePass = () => {
      for (const ev of events) {
        const timer = window.setTimeout(() => {
          if (ev.instrument === "GUITAR") {
            pluckGuitarInternal(ev.stringIndex, ev.midiNote, false);
          } else if (ev.isNoteOn) {
            triggerPianoNoteInternal(ev.midiNote, 0.8, false);
          } else {
            releasePianoNoteInternal(ev.midiNote, false);
          }
        }, ev.timeMs);
        loopTimersRef.current.push(timer);
      }
    };

    setMidi((prev) => ({ ...prev, isRecording: false, isPlayingLoop: true }));
    schedulePass();
    loopIntervalRef.current = window.setInterval(schedulePass, loopLen);
  }, [
    midi.isPlayingLoop,
    pluckGuitarInternal,
    releasePianoNoteInternal,
    showToast,
    stopMidiLoopInternal,
    triggerPianoNoteInternal,
  ]);

  const clearMidiRecording = useCallback(() => {
    stopMidiLoopInternal();
    isRecordingRef.current = false;
    recordedEventsRef.current = [];
    recordDurationRef.current = 0;
    setMidi((prev) => ({
      ...prev,
      isRecording: false,
      isPlayingLoop: false,
      recordedNoteCount: 0,
    }));
  }, [stopMidiLoopInternal]);

  const toggleMetronome = useCallback(() => {
    if (midi.metronomeEnabled) {
      stopMetronomeInternal();
      return;
    }
    metronomeBeatRef.current = 0;
    const intervalMs = Math.round(60000 / bpm);
    getMidiEngine().playMetronomeClick(true);
    metronomeBeatRef.current = 1;
    metronomeTimerRef.current = window.setInterval(() => {
      getMidiEngine().playMetronomeClick(metronomeBeatRef.current % 4 === 0);
      metronomeBeatRef.current = (metronomeBeatRef.current + 1) % 4;
    }, intervalMs);
    setMidi((prev) => ({ ...prev, metronomeEnabled: true }));
  }, [bpm, getMidiEngine, midi.metronomeEnabled, stopMetronomeInternal]);

  // Keep selected chord helper clean on mount
  useEffect(() => {
    if (!GUITAR_CHORDS.some((c) => c.name === midi.selectedChordName)) {
      setMidi((prev) => ({ ...prev, selectedChordName: GUITAR_CHORDS[1].name }));
    }
  }, [midi.selectedChordName]);

  const copyText = useCallback(
    (text: string) => {
      if (typeof navigator !== "undefined" && navigator.clipboard) {
        void navigator.clipboard
          .writeText(text)
          .then(() => showToast("Copied to clipboard"))
          .catch(() => showToast("Copy failed"));
      }
    },
    [showToast]
  );

  const isPlaying = isStemPlaying || isLocalPlaying;
  const currentGroove = STUDIO_GROOVES.find((g) => g.id === grooveId) ?? STUDIO_GROOVES[0];
  const nowPlayingTitle =
    mixerMode === "LOCAL_TRACK" && localTrack
      ? localTrack.name
      : `${currentGroove.title} · ${bpm} BPM`;

  const value = useMemo<StudioContextValue>(
    () => ({
      activeTab,
      navigate,
      selectedZoneId,
      setSelectedZoneId,
      photoCategory,
      setPhotoCategory,
      unifiedStudioStage,
      setUnifiedStudioStage,
      lightboxPhotoId,
      setLightboxPhotoId,
      youtubeSongs,
      activeYouTubeSlot,
      playYouTubeInline,
      closeYouTubeInline,
      saveYouTubeSongs,
      socialLinks,
      saveSocialLinks,
      booking,
      updateBooking,
      prefillBookingForService,
      validateBooking,
      buildBookingMessage,
      mixerMode,
      setMixerMode,
      grooveId,
      selectGroove,
      bpm,
      setBpm,
      channels,
      master,
      isPlaying,
      barBeat,
      localTrack,
      nowPlayingTitle,
      togglePlayPause,
      stopPlayback,
      pauseAllAudio,
      updateChannel,
      updateMaster,
      updateMasterEqBand,
      applyEqPreset,
      resetConsole,
      saveMixPreset,
      loadLocalTrack,
      seekLocalTrack,
      readMeters,
      midi,
      setMidiViewMode,
      setPianoTone,
      setGuitarTone,
      shiftOctave,
      setFretOffset,
      setMidiSustain,
      toggleChordAssist,
      playPianoNote,
      releasePianoNote,
      pluckGuitarString,
      selectGuitarChord,
      setMidiVolume,
      setMidiReverb,
      toggleMidiRecording,
      toggleMidiLoopPlayback,
      clearMidiRecording,
      toggleMetronome,
      toasts,
      showToast,
      copyText,
    }),
    [
      activeTab,
      navigate,
      selectedZoneId,
      photoCategory,
      unifiedStudioStage,
      lightboxPhotoId,
      youtubeSongs,
      activeYouTubeSlot,
      playYouTubeInline,
      closeYouTubeInline,
      saveYouTubeSongs,
      socialLinks,
      saveSocialLinks,
      booking,
      updateBooking,
      prefillBookingForService,
      validateBooking,
      buildBookingMessage,
      mixerMode,
      setMixerMode,
      grooveId,
      selectGroove,
      bpm,
      setBpm,
      channels,
      master,
      isPlaying,
      barBeat,
      localTrack,
      nowPlayingTitle,
      togglePlayPause,
      stopPlayback,
      pauseAllAudio,
      updateChannel,
      updateMaster,
      updateMasterEqBand,
      applyEqPreset,
      resetConsole,
      saveMixPreset,
      loadLocalTrack,
      seekLocalTrack,
      readMeters,
      midi,
      setMidiViewMode,
      setPianoTone,
      setGuitarTone,
      shiftOctave,
      setFretOffset,
      setMidiSustain,
      toggleChordAssist,
      playPianoNote,
      releasePianoNote,
      pluckGuitarString,
      selectGuitarChord,
      setMidiVolume,
      setMidiReverb,
      toggleMidiRecording,
      toggleMidiLoopPlayback,
      clearMidiRecording,
      toggleMetronome,
      toasts,
      showToast,
      copyText,
    ]
  );

  return <StudioContext.Provider value={value}>{children}</StudioContext.Provider>;
}

export function useStudio(): StudioContextValue {
  const ctx = useContext(StudioContext);
  if (!ctx) throw new Error("useStudio must be used inside StudioProvider");
  return ctx;
}
