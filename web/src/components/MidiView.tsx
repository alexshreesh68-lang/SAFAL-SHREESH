"use client";

import { useEffect } from "react";
import {
  Activity,
  Circle,
  Guitar,
  KeyboardMusic,
  Minus,
  Pause,
  Play,
  Plus,
  Square,
  Trash2,
  Usb,
} from "lucide-react";
import {
  GuitarChordPadsRow,
  InteractiveGuitarFretboard,
  InteractivePianoKeyboard,
} from "@/components/MidiInstruments";
import { useStudio } from "@/context/StudioContext";
import { GUITAR_CHORDS, GUITAR_TONES, PIANO_TONES } from "@/lib/catalog";
import type { MidiViewMode } from "@/lib/types";

const QWERTY_SEMITONES: Record<string, number> = {
  a: 0,
  w: 1,
  s: 2,
  e: 3,
  d: 4,
  f: 5,
  t: 6,
  g: 7,
  y: 8,
  h: 9,
  u: 10,
  j: 11,
  k: 12,
  o: 13,
  l: 14,
  p: 15,
  ";": 16,
};

export function MidiView() {
  const {
    midi,
    isPlaying,
    togglePlayPause,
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
  } = useStudio();

  // Desktop QWERTY keyboard playing
  useEffect(() => {
    const startMidi = (midi.baseOctave + 1) * 12;
    const isTypingTarget = (target: EventTarget | null) => {
      if (!(target instanceof HTMLElement)) return false;
      const tag = target.tagName;
      return tag === "INPUT" || tag === "TEXTAREA" || tag === "SELECT" || target.isContentEditable;
    };

    const onKeyDown = (e: KeyboardEvent) => {
      if (e.repeat || e.metaKey || e.ctrlKey || e.altKey || isTypingTarget(e.target)) return;
      const semi = QWERTY_SEMITONES[e.key.toLowerCase()];
      if (semi !== undefined) {
        e.preventDefault();
        playPianoNote(startMidi + semi, 0.85);
      }
    };

    const onKeyUp = (e: KeyboardEvent) => {
      if (isTypingTarget(e.target)) return;
      const semi = QWERTY_SEMITONES[e.key.toLowerCase()];
      if (semi !== undefined) {
        releasePianoNote(startMidi + semi);
      }
    };

    window.addEventListener("keydown", onKeyDown);
    window.addEventListener("keyup", onKeyUp);
    return () => {
      window.removeEventListener("keydown", onKeyDown);
      window.removeEventListener("keyup", onKeyUp);
    };
  }, [midi.baseOctave, playPianoNote, releasePianoNote]);

  const selectedChord =
    GUITAR_CHORDS.find((c) => c.name === midi.selectedChordName) ?? GUITAR_CHORDS[1];

  const whiteKeyCount = midi.viewMode === "DUAL" ? 12 : 15;

  const modeItems: Array<{ id: MidiViewMode; label: string }> = [
    { id: "DUAL", label: "Dual" },
    { id: "PIANO", label: "Piano" },
    { id: "GUITAR", label: "Guitar" },
  ];

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 18 }}>
      <div className="section-header">
        <div>
          <div className="section-kicker" style={{ color: "var(--accent)" }}>
            LIVE INSTRUMENT LAB
          </div>
          <h1 className="section-title text-grad-hero">
            Guitar &amp; Piano MIDI Studio
          </h1>
          <p className="section-subtitle">
            Play with mouse, touch, QWERTY keys (A–;), or connect a USB/Bluetooth
            MIDI keyboard. Record loops over the live studio backing beat.
          </p>
        </div>

        <span
          className="pill-badge"
          style={{
            color: midi.connectedDeviceName ? "var(--success)" : "var(--primary-bright)",
          }}
        >
          <Usb size={13} />
          <span>{midi.connectedDeviceName ?? "TOUCH, KEYS & USB MIDI"}</span>
        </span>
      </div>

      {/* Top Command Deck */}
      <div
        className="glass-card glass-card-pad"
        style={{
          borderColor: "rgba(0, 229, 255, 0.3)",
          display: "flex",
          flexDirection: "column",
          gap: 14,
        }}
      >
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            alignItems: "center",
            justifyContent: "space-between",
            gap: 12,
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
            <div
              style={{
                display: "inline-flex",
                background: "var(--console-well)",
                border: "1px solid var(--border)",
                borderRadius: 12,
                padding: 4,
                gap: 4,
              }}
            >
              {modeItems.map((m) => (
                <button
                  key={m.id}
                  type="button"
                  className={`chip${midi.viewMode === m.id ? " active-cyan" : ""}`}
                  style={{ borderRadius: 9, minWidth: 74 }}
                  onClick={() => setMidiViewMode(m.id)}
                >
                  {m.label}
                </button>
              ))}
            </div>

            <div
              className="font-mono"
              style={{
                minWidth: 102,
                minHeight: 44,
                padding: "0 14px",
                borderRadius: 10,
                background: "var(--console-well)",
                border: "1px solid rgba(255, 176, 32, 0.5)",
                color: "var(--accent-bright)",
                fontSize: "0.84rem",
                fontWeight: 700,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
              }}
            >
              {midi.lastNoteLabel}
            </div>
          </div>

          {/* Recorder & Transport Controls */}
          <div style={{ display: "flex", flexWrap: "wrap", gap: 8, alignItems: "center" }}>
            <button
              type="button"
              className={`chip${midi.isRecording ? " active-crimson" : ""}`}
              style={{ minHeight: 44 }}
              onClick={toggleMidiRecording}
            >
              {midi.isRecording ? <Square size={14} /> : <Circle size={14} fill="currentColor" />}
              <span>{midi.isRecording ? "Stop" : "Rec"}</span>
            </button>

            <button
              type="button"
              className={`chip${midi.isPlayingLoop ? " active-emerald" : ""}`}
              style={{ minHeight: 44 }}
              onClick={toggleMidiLoopPlayback}
            >
              {midi.isPlayingLoop ? <Pause size={15} /> : <Play size={15} />}
              <span>
                {midi.recordedNoteCount > 0 ? `Play (${midi.recordedNoteCount})` : "Play Loop"}
              </span>
            </button>

            {midi.recordedNoteCount > 0 && (
              <button
                type="button"
                className="btn-icon"
                onClick={clearMidiRecording}
                aria-label="Clear recording"
                title="Clear recording"
              >
                <Trash2 size={17} />
              </button>
            )}

            <button
              type="button"
              className={`chip${midi.metronomeEnabled ? " active-amber" : ""}`}
              style={{ minHeight: 44 }}
              onClick={toggleMetronome}
            >
              <Activity size={15} />
              <span>Click</span>
            </button>

            <button
              type="button"
              className={`chip${isPlaying ? " active-cyan" : ""}`}
              style={{ minHeight: 44 }}
              onClick={togglePlayPause}
            >
              {isPlaying ? <Pause size={15} /> : <Play size={15} />}
              <span>Backing Beat</span>
            </button>
          </div>
        </div>

        {/* Master MIDI Level & Reverb Sliders */}
        <div className="grid-2" style={{ gap: 18 }}>
          <label style={{ display: "flex", alignItems: "center", gap: 12 }}>
            <span className="font-mono" style={{ fontSize: "0.75rem", color: "var(--primary-bright)", minWidth: 50 }}>
              LEVEL
            </span>
            <input
              type="range"
              min={0}
              max={1}
              step={0.01}
              value={midi.volume}
              onChange={(e) => setMidiVolume(Number(e.target.value))}
              className="studio-range"
            />
            <span className="font-mono" style={{ fontSize: "0.74rem", color: "var(--foreground-secondary)", minWidth: 36 }}>
              {Math.round(midi.volume * 100)}%
            </span>
          </label>
          <label style={{ display: "flex", alignItems: "center", gap: 12 }}>
            <span className="font-mono" style={{ fontSize: "0.75rem", color: "var(--secondary-soft)", minWidth: 50 }}>
              SPACE
            </span>
            <input
              type="range"
              min={0}
              max={1}
              step={0.01}
              value={midi.reverb}
              onChange={(e) => setMidiReverb(Number(e.target.value))}
              className="studio-range"
            />
            <span className="font-mono" style={{ fontSize: "0.74rem", color: "var(--foreground-secondary)", minWidth: 36 }}>
              {Math.round(midi.reverb * 100)}%
            </span>
          </label>
        </div>
      </div>

      {/* Instruments Stage */}
      <div className={midi.viewMode === "DUAL" ? "grid-2" : ""} style={{ display: midi.viewMode === "DUAL" ? "grid" : "flex", flexDirection: "column", gap: 18 }}>
        {(midi.viewMode === "DUAL" || midi.viewMode === "PIANO") && (
          <div
            className="glass-card glass-card-pad"
            style={{
              borderColor: "rgba(0, 229, 255, 0.35)",
              display: "flex",
              flexDirection: "column",
              gap: 12,
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 8 }}>
              <div style={{ display: "inline-flex", alignItems: "center", gap: 8, color: "var(--primary-bright)" }}>
                <KeyboardMusic size={20} />
                <span className="font-display" style={{ fontSize: "0.9rem", fontWeight: 700 }}>
                  PIANO MIDI
                </span>
              </div>
              <div style={{ display: "inline-flex", alignItems: "center", gap: 8 }}>
                <button type="button" className="btn-icon" onClick={() => shiftOctave(-1)} aria-label="Octave down">
                  <Minus size={16} />
                </button>
                <span className="font-mono" style={{ fontSize: "0.82rem", fontWeight: 700 }}>
                  OCT C{midi.baseOctave}
                </span>
                <button type="button" className="btn-icon" onClick={() => shiftOctave(1)} aria-label="Octave up">
                  <Plus size={16} />
                </button>
              </div>
            </div>

            <div style={{ display: "flex", flexWrap: "wrap", gap: 6 }}>
              {PIANO_TONES.map((tone) => (
                <button
                  key={tone.id}
                  type="button"
                  className={`chip${midi.pianoTone === tone.id ? " active-cyan" : ""}`}
                  onClick={() => setPianoTone(tone.id)}
                >
                  {tone.label}
                </button>
              ))}
              <button
                type="button"
                className={`chip${midi.sustain ? " active-emerald" : ""}`}
                onClick={() => setMidiSustain(!midi.sustain)}
              >
                Sustain
              </button>
              <button
                type="button"
                className={`chip${midi.chordAssist ? " active-violet" : ""}`}
                onClick={toggleChordAssist}
              >
                Chords
              </button>
            </div>

            <InteractivePianoKeyboard
              baseOctave={midi.baseOctave}
              whiteKeyCount={whiteKeyCount}
              activeNotes={midi.activePianoNotes}
              onNoteOn={(n) => playPianoNote(n, 0.85)}
              onNoteOff={releasePianoNote}
            />
          </div>
        )}

        {(midi.viewMode === "DUAL" || midi.viewMode === "GUITAR") && (
          <div
            className="glass-card glass-card-pad"
            style={{
              borderColor: "rgba(255, 176, 32, 0.35)",
              display: "flex",
              flexDirection: "column",
              gap: 12,
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 8 }}>
              <div style={{ display: "inline-flex", alignItems: "center", gap: 8, color: "var(--accent-bright)" }}>
                <Guitar size={20} />
                <span className="font-display" style={{ fontSize: "0.9rem", fontWeight: 700 }}>
                  GUITAR MIDI · 6-STR
                </span>
              </div>
              <span className="font-mono" style={{ fontSize: "0.8rem", color: "var(--primary-bright)" }}>
                {selectedChord.name} · FRET +{midi.fretOffset}
              </span>
            </div>

            <div style={{ display: "flex", flexWrap: "wrap", gap: 6 }}>
              {GUITAR_TONES.map((tone) => (
                <button
                  key={tone.id}
                  type="button"
                  className={`chip${midi.guitarTone === tone.id ? " active-amber" : ""}`}
                  onClick={() => setGuitarTone(tone.id)}
                >
                  {tone.label}
                </button>
              ))}
              {[0, 3, 5, 7].map((offset) => (
                <button
                  key={offset}
                  type="button"
                  className={`chip${midi.fretOffset === offset ? " active-cyan" : ""}`}
                  onClick={() => setFretOffset(offset)}
                >
                  {offset === 0 ? "Open" : `F${offset}`}
                </button>
              ))}
            </div>

            <GuitarChordPadsRow
              selectedChordName={selectedChord.name}
              onSelectChord={(chord) => selectGuitarChord(chord, true)}
            />

            <InteractiveGuitarFretboard
              selectedChord={selectedChord}
              fretOffset={midi.fretOffset}
              stringPulseTicks={midi.stringPulseTicks}
              onPluckString={pluckGuitarString}
            />
          </div>
        )}
      </div>
    </div>
  );
}
