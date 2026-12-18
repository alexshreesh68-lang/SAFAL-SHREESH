"use client";

import { useCallback, useMemo, useRef } from "react";
import {
  GUITAR_CHORDS,
  GUITAR_STRING_LABELS,
  midiNoteName,
} from "@/lib/catalog";
import type { GuitarChord } from "@/lib/types";

const WHITE_OFFSETS = [0, 2, 4, 5, 7, 9, 11] as const;
const BLACK_AFTER_WHITE: Record<number, number> = {
  0: 1, // C#
  1: 3, // D#
  3: 6, // F#
  4: 8, // G#
  5: 10, // A#
};

interface InteractivePianoKeyboardProps {
  baseOctave: number;
  whiteKeyCount: number;
  activeNotes: number[];
  onNoteOn: (note: number) => void;
  onNoteOff: (note: number) => void;
}

export function InteractivePianoKeyboard({
  baseOctave,
  whiteKeyCount,
  activeNotes,
  onNoteOn,
  onNoteOff,
}: InteractivePianoKeyboardProps) {
  const areaRef = useRef<HTMLDivElement | null>(null);
  const pointerNotesRef = useRef<Map<number, number>>(new Map());
  const activeSet = useMemo(() => new Set(activeNotes), [activeNotes]);

  const { whiteKeys, blackKeys } = useMemo(() => {
    const startMidi = (baseOctave + 1) * 12; // C at baseOctave
    const whites: Array<{ idx: number; midi: number; label: string }> = [];
    const blacks: Array<{ whiteIdx: number; midi: number }> = [];

    for (let i = 0; i < whiteKeyCount; i++) {
      const octShift = Math.floor(i / 7);
      const deg = i % 7;
      const midi = startMidi + octShift * 12 + WHITE_OFFSETS[deg];
      whites.push({
        idx: i,
        midi,
        label: deg === 0 ? midiNoteName(midi) : midiNoteName(midi).replace(/\d+$/, ""),
      });
      const blackSemi = BLACK_AFTER_WHITE[deg];
      if (blackSemi !== undefined && i < whiteKeyCount - 1) {
        blacks.push({ whiteIdx: i, midi: startMidi + octShift * 12 + blackSemi });
      }
    }
    return { whiteKeys: whites, blackKeys: blacks };
  }, [baseOctave, whiteKeyCount]);

  const hitTestNote = useCallback(
    (clientX: number, clientY: number): number | null => {
      const el = areaRef.current;
      if (!el) return null;
      const rect = el.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) return null;
      const nx = (clientX - rect.left) / rect.width;
      const ny = (clientY - rect.top) / rect.height;
      if (nx < 0 || nx > 1 || ny < 0 || ny > 1) return null;

      const whiteW = 1 / whiteKeyCount;
      const blackW = whiteW * 0.62;

      // Check black keys first
      if (ny <= 0.6) {
        for (const bk of blackKeys) {
          const left = (bk.whiteIdx + 1) * whiteW - blackW / 2;
          if (nx >= left && nx <= left + blackW) {
            return bk.midi;
          }
        }
      }

      const wIdx = Math.min(whiteKeyCount - 1, Math.floor(nx / whiteW));
      return whiteKeys[wIdx]?.midi ?? null;
    },
    [blackKeys, whiteKeyCount, whiteKeys]
  );

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    const note = hitTestNote(e.clientX, e.clientY);
    if (note !== null) {
      pointerNotesRef.current.set(e.pointerId, note);
      onNoteOn(note);
    }
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!pointerNotesRef.current.has(e.pointerId)) return;
    const prev = pointerNotesRef.current.get(e.pointerId) ?? null;
    const next = hitTestNote(e.clientX, e.clientY);
    if (next !== prev) {
      if (prev !== null) onNoteOff(prev);
      if (next !== null) {
        pointerNotesRef.current.set(e.pointerId, next);
        onNoteOn(next);
      } else {
        pointerNotesRef.current.delete(e.pointerId);
      }
    }
  };

  const releasePointer = (e: React.PointerEvent<HTMLDivElement>) => {
    const prev = pointerNotesRef.current.get(e.pointerId);
    if (prev !== undefined) {
      pointerNotesRef.current.delete(e.pointerId);
      onNoteOff(prev);
    }
  };

  const whiteWPercent = 100 / whiteKeyCount;
  const blackWPercent = whiteWPercent * 0.62;

  return (
    <div className="piano-shell" aria-label="Interactive piano keyboard">
      <div
        ref={areaRef}
        className="piano-keys-area"
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={releasePointer}
        onPointerCancel={releasePointer}
      >
        {whiteKeys.map((wk) => (
          <div
            key={wk.midi}
            className={`piano-white-key${activeSet.has(wk.midi) ? " active" : ""}`}
            style={{
              left: `${wk.idx * whiteWPercent}%`,
              width: `${whiteWPercent}%`,
            }}
          >
            {wk.label}
          </div>
        ))}
        {blackKeys.map((bk) => (
          <div
            key={bk.midi}
            className={`piano-black-key${activeSet.has(bk.midi) ? " active" : ""}`}
            style={{
              left: `${(bk.whiteIdx + 1) * whiteWPercent - blackWPercent / 2}%`,
              width: `${blackWPercent}%`,
            }}
          />
        ))}
      </div>
    </div>
  );
}

interface GuitarChordPadsRowProps {
  selectedChordName: string;
  onSelectChord: (chord: GuitarChord) => void;
}

export function GuitarChordPadsRow({
  selectedChordName,
  onSelectChord,
}: GuitarChordPadsRowProps) {
  return (
    <div style={{ display: "flex", flexWrap: "wrap", gap: 6 }}>
      {GUITAR_CHORDS.map((chord) => {
        const active = chord.name === selectedChordName;
        return (
          <button
            key={chord.name}
            type="button"
            className={`chip${active ? " active-amber" : ""}`}
            style={{ minWidth: 50, padding: "0 12px" }}
            onClick={() => onSelectChord(chord)}
          >
            {chord.name}
          </button>
        );
      })}
    </div>
  );
}

interface InteractiveGuitarFretboardProps {
  selectedChord: GuitarChord;
  fretOffset: number;
  stringPulseTicks: [number, number, number, number, number, number];
  onPluckString: (stringIndex: number, fret: number) => void;
}

const VISIBLE_FRETS = 5;
const STRING_THICKNESS = [3.6, 3.1, 2.6, 2.1, 1.7, 1.3];

export function InteractiveGuitarFretboard({
  selectedChord,
  fretOffset,
  stringPulseTicks,
  onPluckString,
}: InteractiveGuitarFretboardProps) {
  const boardRef = useRef<HTMLDivElement | null>(null);
  const strumRef = useRef<HTMLDivElement | null>(null);
  const lastStrumStringRef = useRef<Map<number, number>>(new Map());

  // Display top string = high e (index 5) down to bottom = low E (index 0)
  const displayOrder = [5, 4, 3, 2, 1, 0];

  const handleBoardPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    const el = boardRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const nx = (e.clientX - rect.left) / rect.width;
    const ny = (e.clientY - rect.top) / rect.height;
    const rowIdx = Math.max(0, Math.min(5, Math.floor(ny * 6)));
    const stringIndex = displayOrder[rowIdx];

    // Left 13% = open string / nut zone; rest divided across VISIBLE_FRETS
    let fret = 0;
    if (nx > 0.13) {
      const f = Math.floor(((nx - 0.13) / 0.87) * VISIBLE_FRETS) + 1;
      fret = Math.max(1, Math.min(VISIBLE_FRETS, f));
    }
    onPluckString(stringIndex, fret);
  };

  const pluckFromStrumY = (pointerId: number, clientY: number) => {
    const el = strumRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const ny = (clientY - rect.top) / rect.height;
    if (ny < 0 || ny > 1) return;
    const rowIdx = Math.max(0, Math.min(5, Math.floor(ny * 6)));
    const stringIndex = displayOrder[rowIdx];
    const prev = lastStrumStringRef.current.get(pointerId);
    if (prev === stringIndex) return;
    lastStrumStringRef.current.set(pointerId, stringIndex);
    const chordFret = selectedChord.frets[stringIndex] ?? 0;
    if (chordFret >= 0) {
      onPluckString(stringIndex, chordFret);
    }
  };

  const handleStrumDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    lastStrumStringRef.current.delete(e.pointerId);
    pluckFromStrumY(e.pointerId, e.clientY);
  };

  const handleStrumMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!lastStrumStringRef.current.has(e.pointerId)) return;
    pluckFromStrumY(e.pointerId, e.clientY);
  };

  const handleStrumUp = (e: React.PointerEvent<HTMLDivElement>) => {
    lastStrumStringRef.current.delete(e.pointerId);
  };

  return (
    <div className="guitar-shell" aria-label="Interactive 6-string guitar fretboard">
      <div
        ref={boardRef}
        className="guitar-fretboard"
        onPointerDown={handleBoardPointerDown}
      >
        {/* Nut + Fret wires */}
        <div className="guitar-fret-line guitar-nut" style={{ left: "13%" }} />
        {Array.from({ length: VISIBLE_FRETS }).map((_, idx) => (
          <div
            key={idx}
            className="guitar-fret-line"
            style={{ left: `${13 + ((idx + 1) / VISIBLE_FRETS) * 87}%` }}
          />
        ))}

        {/* Fret inlay markers */}
        <div className="guitar-inlay" style={{ left: `${13 + (2.5 / VISIBLE_FRETS) * 87}%`, top: "50%" }} />
        <div className="guitar-inlay" style={{ left: `${13 + (4.5 / VISIBLE_FRETS) * 87}%`, top: "50%" }} />

        {/* 6 Strings */}
        {displayOrder.map((strIdx) => {
          const tick = stringPulseTicks[strIdx];
          const chordFret = selectedChord.frets[strIdx] ?? 0;
          const isMuted = chordFret < 0;
          const isLit = tick > 0;
          const thickness = STRING_THICKNESS[strIdx];
          const dotLeft =
            chordFret === 0
              ? "6.5%"
              : `${13 + ((chordFret - 0.5) / VISIBLE_FRETS) * 87}%`;

          return (
            <div key={strIdx} className="guitar-string-row">
              {/* String label */}
              <span
                className="font-mono"
                style={{
                  position: "absolute",
                  left: 6,
                  fontSize: 10,
                  fontWeight: 700,
                  color: isMuted ? "var(--destructive)" : "var(--accent-bright)",
                  zIndex: 4,
                  pointerEvents: "none",
                }}
              >
                {isMuted ? "×" : GUITAR_STRING_LABELS[strIdx]}
              </span>

              {/* Vibrating string wire */}
              <div
                key={`wire-${strIdx}-${tick}`}
                className={`guitar-string-wire${isLit ? " vibrating" : ""}`}
                style={{
                  height: thickness,
                  background: isLit
                    ? "linear-gradient(90deg, #ffd67a, #00e5ff, #ffd67a)"
                    : strIdx <= 2
                    ? "linear-gradient(90deg, #d97706, #fbbf24, #d97706)"
                    : "#cbd5e1",
                  boxShadow: isLit ? "0 0 10px rgba(255, 214, 122, 0.85)" : undefined,
                  opacity: isMuted ? 0.35 : 0.92,
                }}
              />

              {/* Active chord fingering dot */}
              {chordFret >= 0 && chordFret <= VISIBLE_FRETS && (
                <div
                  className="font-mono"
                  style={{
                    position: "absolute",
                    left: dotLeft,
                    transform: "translateX(-50%)",
                    width: chordFret === 0 ? 18 : 22,
                    height: chordFret === 0 ? 18 : 22,
                    borderRadius: "50%",
                    background:
                      chordFret === 0
                        ? "rgba(0, 229, 255, 0.2)"
                        : "linear-gradient(135deg, #ffb020, #ff6b6b)",
                    border:
                      chordFret === 0
                        ? "1.5px solid #00e5ff"
                        : "1.5px solid #fff",
                    color: chordFret === 0 ? "#7cf3ff" : "#05070d",
                    fontSize: 10,
                    fontWeight: 700,
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    zIndex: 3,
                    pointerEvents: "none",
                  }}
                >
                  {chordFret + fretOffset}
                </div>
              )}
            </div>
          );
        })}
      </div>

      {/* Dedicated Right-Edge Vertical Strum Pad */}
      <div
        ref={strumRef}
        className="guitar-strum-pad"
        onPointerDown={handleStrumDown}
        onPointerMove={handleStrumMove}
        onPointerUp={handleStrumUp}
        onPointerCancel={handleStrumUp}
        title="Drag vertically to strum all 6 strings"
      >
        STRUM
      </div>
    </div>
  );
}
