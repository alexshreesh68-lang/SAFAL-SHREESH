import { createImpulseResponse, getSharedAudioContext } from "./audioUtils";
import { midiToFreq } from "./catalog";
import type { GuitarTone, PianoTone } from "./types";

interface ActivePianoVoice {
  note: number;
  gain: GainNode;
  oscillators: OscillatorNode[];
  released: boolean;
}

interface MidiMessageEventLike {
  data?: Uint8Array | null;
}

interface MidiInputLike {
  name?: string | null;
  state?: string;
  onmidimessage: ((ev: MidiMessageEventLike) => void) | null;
}

interface MidiAccessLike {
  inputs: Map<string, MidiInputLike>;
  onstatechange: (() => void) | null;
}

interface NavigatorWithMidi {
  requestMIDIAccess?: () => Promise<MidiAccessLike>;
}

export interface HardwareMidiCallbacks {
  onNoteOn: (note: number, velocity: number) => void;
  onNoteOff: (note: number) => void;
  onSustainChange: (sustain: boolean) => void;
  onDeviceChange: (deviceName: string | null) => void;
}

export class MidiSynthEngine {
  private masterGain: GainNode | null = null;
  private dryGain: GainNode | null = null;
  private wetGain: GainNode | null = null;
  private convolver: ConvolverNode | null = null;
  private voices = new Map<number, ActivePianoVoice[]>();
  private sustainedNotes = new Set<number>();

  private pianoTone: PianoTone = "GRAND";
  private guitarTone: GuitarTone = "ACOUSTIC";
  private sustain = false;
  private volume = 0.8;
  private reverb = 0.28;

  private ensureGraph(): AudioContext | null {
    const ctx = getSharedAudioContext();
    if (!ctx) return null;
    if (!this.masterGain) {
      const master = ctx.createGain();
      const dry = ctx.createGain();
      const wet = ctx.createGain();
      const convolver = ctx.createConvolver();
      convolver.buffer = createImpulseResponse(ctx, 2.1, 2.6);

      const limiter = ctx.createDynamicsCompressor();
      limiter.threshold.value = -4;
      limiter.knee.value = 6;
      limiter.ratio.value = 8;
      limiter.attack.value = 0.003;
      limiter.release.value = 0.12;

      master.gain.value = this.volume * 0.7;
      dry.gain.value = 1 - this.reverb * 0.45;
      wet.gain.value = this.reverb * 0.65;

      master.connect(dry);
      master.connect(convolver);
      convolver.connect(wet);
      dry.connect(limiter);
      wet.connect(limiter);
      limiter.connect(ctx.destination);

      this.masterGain = master;
      this.dryGain = dry;
      this.wetGain = wet;
      this.convolver = convolver;
    }
    return ctx;
  }

  public setPianoTone(tone: PianoTone): void {
    this.pianoTone = tone;
  }

  public setGuitarTone(tone: GuitarTone): void {
    this.guitarTone = tone;
  }

  public setVolume(value: number): void {
    this.volume = Math.max(0, Math.min(1, value));
    const ctx = getSharedAudioContext();
    if (ctx && this.masterGain) {
      this.masterGain.gain.setTargetAtTime(this.volume * 0.7, ctx.currentTime, 0.02);
    }
  }

  public setReverb(value: number): void {
    this.reverb = Math.max(0, Math.min(1, value));
    const ctx = getSharedAudioContext();
    if (ctx && this.dryGain && this.wetGain) {
      this.dryGain.gain.setTargetAtTime(1 - this.reverb * 0.45, ctx.currentTime, 0.02);
      this.wetGain.gain.setTargetAtTime(this.reverb * 0.65, ctx.currentTime, 0.02);
    }
  }

  public setSustain(enabled: boolean): void {
    this.sustain = enabled;
    if (!enabled) {
      const toRelease = Array.from(this.sustainedNotes);
      this.sustainedNotes.clear();
      for (const note of toRelease) {
        this.releaseVoice(note);
      }
    }
  }

  public noteOn(midiNote: number, velocity = 0.85): void {
    const ctx = this.ensureGraph();
    if (!ctx || !this.masterGain) return;
    const now = ctx.currentTime;
    const freq = midiToFreq(midiNote);
    const vel = Math.max(0.1, Math.min(1, velocity));

    const env = ctx.createGain();
    const filter = ctx.createBiquadFilter();
    const oscillators: OscillatorNode[] = [];

    if (this.pianoTone === "GRAND") {
      filter.type = "lowpass";
      filter.frequency.setValueAtTime(Math.min(freq * 7, 7200), now);
      filter.frequency.exponentialRampToValueAtTime(Math.max(freq * 2.1, 420), now + 1.4);

      const partials: Array<{ ratio: number; type: OscillatorType; gain: number }> = [
        { ratio: 1, type: "triangle", gain: 0.65 },
        { ratio: 2, type: "sine", gain: 0.24 },
        { ratio: 3, type: "sine", gain: 0.09 },
      ];
      for (const p of partials) {
        const osc = ctx.createOscillator();
        const pg = ctx.createGain();
        osc.type = p.type;
        osc.frequency.setValueAtTime(freq * p.ratio, now);
        pg.gain.value = p.gain;
        osc.connect(pg);
        pg.connect(filter);
        osc.start(now);
        oscillators.push(osc);
      }
      env.gain.setValueAtTime(0.0001, now);
      env.gain.linearRampToValueAtTime(vel * 0.42, now + 0.008);
      env.gain.exponentialRampToValueAtTime(vel * 0.14, now + 0.45);
      env.gain.exponentialRampToValueAtTime(0.0008, now + 3.6);
    } else if (this.pianoTone === "ELECTRIC") {
      filter.type = "lowpass";
      filter.frequency.setValueAtTime(Math.min(freq * 5, 4600), now);

      const carrier = ctx.createOscillator();
      carrier.type = "sine";
      carrier.frequency.setValueAtTime(freq, now);

      const mod = ctx.createOscillator();
      mod.type = "sine";
      mod.frequency.setValueAtTime(freq * 2, now);
      const modGain = ctx.createGain();
      modGain.gain.setValueAtTime(freq * 1.4 * vel, now);
      modGain.gain.exponentialRampToValueAtTime(freq * 0.08, now + 0.55);
      mod.connect(modGain);
      modGain.connect(carrier.frequency);

      carrier.connect(filter);
      carrier.start(now);
      mod.start(now);
      oscillators.push(carrier, mod);

      env.gain.setValueAtTime(0.0001, now);
      env.gain.linearRampToValueAtTime(vel * 0.45, now + 0.006);
      env.gain.exponentialRampToValueAtTime(vel * 0.18, now + 0.5);
      env.gain.exponentialRampToValueAtTime(0.0008, now + 3.1);
    } else {
      // FUTURE_SYNTH: detuned stereo-like saw + sub
      filter.type = "lowpass";
      filter.Q.value = 3.2;
      filter.frequency.setValueAtTime(Math.min(freq * 6, 6500), now);
      filter.frequency.exponentialRampToValueAtTime(Math.max(freq * 1.8, 380), now + 1.1);

      const detunes = [-9, 0, 9];
      for (const d of detunes) {
        const osc = ctx.createOscillator();
        const pg = ctx.createGain();
        osc.type = "sawtooth";
        osc.frequency.setValueAtTime(freq, now);
        osc.detune.setValueAtTime(d, now);
        pg.gain.value = 0.22;
        osc.connect(pg);
        pg.connect(filter);
        osc.start(now);
        oscillators.push(osc);
      }
      env.gain.setValueAtTime(0.0001, now);
      env.gain.linearRampToValueAtTime(vel * 0.36, now + 0.025);
      env.gain.exponentialRampToValueAtTime(vel * 0.24, now + 0.35);
      env.gain.exponentialRampToValueAtTime(0.0008, now + 4.2);
    }

    filter.connect(env);
    env.connect(this.masterGain);

    this.sustainedNotes.delete(midiNote);
    const voice: ActivePianoVoice = { note: midiNote, gain: env, oscillators, released: false };
    const existing = this.voices.get(midiNote) ?? [];
    if (existing.length >= 2) {
      const oldest = existing.shift();
      if (oldest) this.fadeOutVoice(ctx, oldest, 0.06);
    }
    existing.push(voice);
    this.voices.set(midiNote, existing);
  }

  public noteOff(midiNote: number): void {
    if (this.sustain) {
      this.sustainedNotes.add(midiNote);
      return;
    }
    this.releaseVoice(midiNote);
  }

  private releaseVoice(midiNote: number): void {
    const ctx = getSharedAudioContext();
    const list = this.voices.get(midiNote);
    if (!ctx || !list || list.length === 0) return;
    const rel = this.pianoTone === "FUTURE_SYNTH" ? 0.38 : 0.24;
    for (const voice of list) {
      this.fadeOutVoice(ctx, voice, rel);
    }
    this.voices.delete(midiNote);
  }

  private fadeOutVoice(ctx: AudioContext, voice: ActivePianoVoice, releaseSec: number): void {
    if (voice.released) return;
    voice.released = true;
    const now = ctx.currentTime;
    try {
      voice.gain.gain.cancelScheduledValues(now);
      voice.gain.gain.setValueAtTime(Math.max(voice.gain.gain.value, 0.0001), now);
      voice.gain.gain.exponentialRampToValueAtTime(0.0001, now + releaseSec);
      for (const osc of voice.oscillators) {
        osc.stop(now + releaseSec + 0.03);
      }
    } catch {
      // Oscillator already stopped
    }
  }

  public pluckGuitar(midiNote: number, velocity = 0.88): void {
    const ctx = this.ensureGraph();
    if (!ctx || !this.masterGain) return;

    // Karplus-Strong physical-modeling buffer synthesis
    const sampleRate = ctx.sampleRate;
    const freq = midiToFreq(midiNote);
    const period = Math.max(16, Math.round(sampleRate / freq));
    const durationSec = this.guitarTone === "ELECTRIC" ? 2.6 : 2.3;
    const totalSamples = Math.floor(sampleRate * durationSec);
    const buffer = ctx.createBuffer(1, totalSamples, sampleRate);
    const output = buffer.getChannelData(0);

    const ring = new Float32Array(period);
    for (let i = 0; i < period; i++) {
      ring[i] = Math.random() * 2 - 1;
    }

    // Smooth initial noise burst for warm nylon/acoustic body
    const passes = this.guitarTone === "ACOUSTIC" ? 2 : this.guitarTone === "ELECTRIC" ? 1 : 0;
    for (let p = 0; p < passes; p++) {
      for (let i = 0; i < period; i++) {
        ring[i] = 0.5 * (ring[i] + ring[(i + 1) % period]);
      }
    }

    const damping =
      this.guitarTone === "STEEL" ? 0.9968 : this.guitarTone === "ELECTRIC" ? 0.9974 : 0.9958;
    const blend = this.guitarTone === "STEEL" ? 0.42 : 0.5;

    let idx = 0;
    for (let i = 0; i < totalSamples; i++) {
      const current = ring[idx];
      const next = ring[(idx + 1) % period];
      output[i] = current;
      ring[idx] = damping * (blend * current + (1 - blend) * next);
      idx = (idx + 1) % period;
    }

    const now = ctx.currentTime;
    const src = ctx.createBufferSource();
    src.buffer = buffer;

    const filter = ctx.createBiquadFilter();
    filter.type = "lowpass";
    filter.frequency.value =
      this.guitarTone === "STEEL" ? 5600 : this.guitarTone === "ELECTRIC" ? 4200 : 3200;

    const gain = ctx.createGain();
    const vel = Math.max(0.15, Math.min(1, velocity));
    gain.gain.setValueAtTime(vel * 0.55, now);
    gain.gain.exponentialRampToValueAtTime(0.0008, now + durationSec);

    src.connect(filter);
    filter.connect(gain);
    gain.connect(this.masterGain);
    src.start(now);
    src.stop(now + durationSec + 0.02);
  }

  public playMetronomeClick(accent: boolean): void {
    const ctx = this.ensureGraph();
    if (!ctx || !this.masterGain) return;
    const now = ctx.currentTime;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = "triangle";
    osc.frequency.setValueAtTime(accent ? 1320 : 880, now);
    gain.gain.setValueAtTime(accent ? 0.28 : 0.16, now);
    gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.045);
    osc.connect(gain);
    gain.connect(this.masterGain);
    osc.start(now);
    osc.stop(now + 0.05);
  }

  public allNotesOff(): void {
    const ctx = getSharedAudioContext();
    if (!ctx) return;
    for (const list of this.voices.values()) {
      for (const voice of list) {
        this.fadeOutVoice(ctx, voice, 0.08);
      }
    }
    this.voices.clear();
    this.sustainedNotes.clear();
  }
}

export function connectHardwareMidi(callbacks: HardwareMidiCallbacks): () => void {
  if (typeof navigator === "undefined") return () => {};
  const nav = navigator as unknown as NavigatorWithMidi;
  if (!nav.requestMIDIAccess) return () => {};

  let disposed = false;
  let accessRef: MidiAccessLike | null = null;

  const bindInputs = (access: MidiAccessLike) => {
    let firstConnectedName: string | null = null;
    access.inputs.forEach((input) => {
      if (input.state !== "disconnected" && !firstConnectedName) {
        firstConnectedName = input.name || "USB MIDI Device";
      }
      input.onmidimessage = (ev: MidiMessageEventLike) => {
        const data = ev.data;
        if (!data || data.length < 2) return;
        const status = data[0] & 0xf0;
        const d1 = data[1];
        const d2 = data.length > 2 ? data[2] : 0;
        if (status === 0x90 && d2 > 0) {
          callbacks.onNoteOn(d1, d2 / 127);
        } else if (status === 0x80 || (status === 0x90 && d2 === 0)) {
          callbacks.onNoteOff(d1);
        } else if (status === 0xb0 && d1 === 64) {
          callbacks.onSustainChange(d2 >= 64);
        }
      };
    });
    callbacks.onDeviceChange(firstConnectedName);
  };

  void nav
    .requestMIDIAccess()
    .then((access) => {
      if (disposed) return;
      accessRef = access;
      bindInputs(access);
      access.onstatechange = () => {
        if (!disposed) bindInputs(access);
      };
    })
    .catch(() => {
      callbacks.onDeviceChange(null);
    });

  return () => {
    disposed = true;
    if (accessRef) {
      accessRef.onstatechange = null;
      accessRef.inputs.forEach((input) => {
        input.onmidimessage = null;
      });
    }
  };
}
