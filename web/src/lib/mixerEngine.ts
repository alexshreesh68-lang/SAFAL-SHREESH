import {
  createImpulseResponse,
  createNoiseBuffer,
  createWarmthCurve,
  getSharedAudioContext,
} from "./audioUtils";
import {
  EQ_BAND_FREQS,
  channelLinearGain,
  createDefaultChannels,
  createDefaultMaster,
  masterLinearGain,
  midiToFreq,
} from "./catalog";
import type { GrooveId, MasterBusState, MixerChannelState } from "./types";

interface ChannelNodes {
  input: GainNode;
  low: BiquadFilterNode;
  mid: BiquadFilterNode;
  high: BiquadFilterNode;
  gain: GainNode;
  pan: StereoPannerNode;
  analyser: AnalyserNode;
}

interface GroovePattern {
  kick: number[];
  snare: number[];
  hat: number[];
  bass: Array<number | null>;
  padChords: number[][];
  arp: Array<number | null>;
  lead: Array<number | null>;
}

const GROOVE_PATTERNS: Record<GrooveId, GroovePattern> = {
  midnight: {
    // F minor
    kick: [1, 0, 0, 0, 0, 0, 1, 0, 1, 0, 0, 1, 0, 0, 0, 0],
    snare: [0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0],
    hat: [0.6, 0, 0.8, 0.4, 0.6, 0, 0.9, 0.3, 0.6, 0, 0.8, 0.5, 0.6, 0.4, 0.9, 0.5],
    bass: [41, null, null, 41, null, null, 39, null, 37, null, null, 37, null, 44, null, 41],
    padChords: [
      [53, 56, 60, 63],
      [51, 55, 58, 63],
      [49, 53, 56, 60],
      [48, 53, 55, 60],
    ],
    arp: [65, null, 68, 72, null, 75, 72, null, 68, null, 65, 63, null, 68, 72, null],
    lead: [77, null, null, null, 75, null, 72, null, null, null, 68, null, 70, null, 72, null],
  },
  pulse: {
    // C minor
    kick: [1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1],
    snare: [0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0],
    hat: [0.5, 0.5, 0.9, 0.4, 0.5, 0.5, 0.9, 0.4, 0.5, 0.5, 0.9, 0.4, 0.5, 0.7, 0.9, 0.6],
    bass: [36, null, 36, null, 43, null, 39, null, 41, null, 41, null, 39, null, 34, null],
    padChords: [
      [48, 55, 58, 63],
      [51, 55, 58, 62],
      [53, 56, 60, 63],
      [46, 53, 58, 62],
    ],
    arp: [60, 63, 67, 70, 72, 70, 67, 63, 65, 68, 72, 75, 72, 68, 67, 62],
    lead: [72, null, 75, null, null, 79, 75, null, 74, null, 70, null, 72, null, null, null],
  },
  glow: {
    // A minor
    kick: [1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1, 0, 0, 0, 0],
    snare: [0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0],
    hat: [0.4, 0, 0.6, 0, 0.5, 0, 0.7, 0.3, 0.4, 0, 0.6, 0, 0.5, 0, 0.7, 0.4],
    bass: [45, null, null, null, 45, null, null, 43, 41, null, null, null, 40, null, 43, null],
    padChords: [
      [57, 60, 64, 67],
      [53, 57, 60, 64],
      [52, 55, 59, 64],
      [55, 59, 62, 67],
    ],
    arp: [69, null, 72, null, 76, null, 72, null, 69, null, 67, null, 64, null, 67, null],
    lead: [81, null, null, 79, 76, null, null, null, 72, null, 74, null, 76, null, null, null],
  },
};

export interface MeterFrame {
  channelLevels: [number, number, number, number, number, number];
  masterLeft: number;
  masterRight: number;
  spectrum: Uint8Array<ArrayBuffer>;
  waveform: Uint8Array<ArrayBuffer>;
}

export class MixerAudioEngine {
  private channels: ChannelNodes[] = [];
  private sumBus: GainNode | null = null;
  private eqNodes: BiquadFilterNode[] = [];
  private shaper: WaveShaperNode | null = null;
  private dryGain: GainNode | null = null;
  private reverbGain: GainNode | null = null;
  private delayNode: DelayNode | null = null;
  private delayGain: GainNode | null = null;
  private masterGain: GainNode | null = null;
  private masterPan: StereoPannerNode | null = null;
  private limiter: DynamicsCompressorNode | null = null;
  private masterAnalyser: AnalyserNode | null = null;
  private leftAnalyser: AnalyserNode | null = null;
  private rightAnalyser: AnalyserNode | null = null;
  private noiseBuffer: AudioBuffer | null = null;

  private audioEl: HTMLAudioElement | null = null;
  private objectUrl: string | null = null;

  private channelStates: MixerChannelState[] = createDefaultChannels();
  private masterState: MasterBusState = createDefaultMaster();
  private grooveId: GrooveId = "midnight";
  private bpm = 96;

  private isStemPlaying = false;
  private currentStep = 0;
  private nextStepTime = 0;
  private schedulerTimer: number | null = null;
  private onBeatChange: ((bar: number, beat: number) => void) | null = null;

  private spectrumBuf = new Uint8Array(64);
  private waveformBuf = new Uint8Array(64);
  private tempTimeBuf = new Uint8Array(128);

  public setBeatListener(listener: ((bar: number, beat: number) => void) | null): void {
    this.onBeatChange = listener;
  }

  private ensureGraph(): AudioContext | null {
    const ctx = getSharedAudioContext();
    if (!ctx) return null;
    if (this.sumBus) return ctx;

    this.noiseBuffer = createNoiseBuffer(ctx, 0.5);
    const sumBus = ctx.createGain();
    sumBus.gain.value = 0.82;

    // 6 stem channels
    const builtChannels: ChannelNodes[] = [];
    for (let i = 0; i < 6; i++) {
      const input = ctx.createGain();
      const low = ctx.createBiquadFilter();
      low.type = "lowshelf";
      low.frequency.value = 180;
      const mid = ctx.createBiquadFilter();
      mid.type = "peaking";
      mid.frequency.value = 1100;
      mid.Q.value = 1.0;
      const high = ctx.createBiquadFilter();
      high.type = "highshelf";
      high.frequency.value = 4500;
      const gain = ctx.createGain();
      const pan = ctx.createStereoPanner();
      const analyser = ctx.createAnalyser();
      analyser.fftSize = 128;

      input.connect(low);
      low.connect(mid);
      mid.connect(high);
      high.connect(gain);
      gain.connect(pan);
      pan.connect(analyser);
      analyser.connect(sumBus);

      builtChannels.push({ input, low, mid, high, gain, pan, analyser });
    }
    this.channels = builtChannels;

    // 5-band master EQ
    let chainHead: AudioNode = sumBus;
    this.eqNodes = EQ_BAND_FREQS.map((freq, idx) => {
      const filter = ctx.createBiquadFilter();
      filter.type =
        idx === 0 ? "lowshelf" : idx === EQ_BAND_FREQS.length - 1 ? "highshelf" : "peaking";
      filter.frequency.value = freq;
      filter.Q.value = 1.1;
      filter.gain.value = this.masterState.eqBandsDb[idx];
      chainHead.connect(filter);
      chainHead = filter;
      return filter;
    });

    // Warmth waveshaper
    const shaper = ctx.createWaveShaper();
    shaper.curve = createWarmthCurve(this.masterState.warmth);
    shaper.oversample = "2x";
    chainHead.connect(shaper);

    // Dry / Reverb / Delay parallel sends
    const fxMerge = ctx.createGain();
    const dryGain = ctx.createGain();
    const convolver = ctx.createConvolver();
    convolver.buffer = createImpulseResponse(ctx, 2.3, 2.5);
    const reverbGain = ctx.createGain();

    const delayNode = ctx.createDelay(1.0);
    delayNode.delayTime.value = (60 / this.bpm) * 0.75;
    const delayFeedback = ctx.createGain();
    delayFeedback.gain.value = 0.34;
    const delayFilter = ctx.createBiquadFilter();
    delayFilter.type = "lowpass";
    delayFilter.frequency.value = 3200;
    const delayGain = ctx.createGain();

    shaper.connect(dryGain);
    dryGain.connect(fxMerge);

    shaper.connect(convolver);
    convolver.connect(reverbGain);
    reverbGain.connect(fxMerge);

    shaper.connect(delayNode);
    delayNode.connect(delayFilter);
    delayFilter.connect(delayFeedback);
    delayFeedback.connect(delayNode);
    delayFilter.connect(delayGain);
    delayGain.connect(fxMerge);

    const masterGain = ctx.createGain();
    const masterPan = ctx.createStereoPanner();
    const limiter = ctx.createDynamicsCompressor();
    limiter.knee.value = 4;
    limiter.attack.value = 0.002;
    limiter.release.value = 0.1;

    const masterAnalyser = ctx.createAnalyser();
    masterAnalyser.fftSize = 128;
    masterAnalyser.smoothingTimeConstant = 0.78;

    const splitter = ctx.createChannelSplitter(2);
    const leftAnalyser = ctx.createAnalyser();
    leftAnalyser.fftSize = 128;
    const rightAnalyser = ctx.createAnalyser();
    rightAnalyser.fftSize = 128;

    fxMerge.connect(masterGain);
    masterGain.connect(masterPan);
    masterPan.connect(limiter);
    limiter.connect(masterAnalyser);
    limiter.connect(splitter);
    splitter.connect(leftAnalyser, 0);
    splitter.connect(rightAnalyser, 1);
    limiter.connect(ctx.destination);

    this.sumBus = sumBus;
    this.shaper = shaper;
    this.dryGain = dryGain;
    this.reverbGain = reverbGain;
    this.delayNode = delayNode;
    this.delayGain = delayGain;
    this.masterGain = masterGain;
    this.masterPan = masterPan;
    this.limiter = limiter;
    this.masterAnalyser = masterAnalyser;
    this.leftAnalyser = leftAnalyser;
    this.rightAnalyser = rightAnalyser;

    this.applyAllParameters();
    return ctx;
  }

  public syncChannels(next: MixerChannelState[]): void {
    this.channelStates = next;
    this.applyAllParameters();
  }

  public syncMaster(next: MasterBusState): void {
    this.masterState = next;
    this.applyAllParameters();
  }

  public setGroove(id: GrooveId): void {
    this.grooveId = id;
  }

  public setBpm(bpm: number): void {
    this.bpm = Math.max(60, Math.min(180, bpm));
    const ctx = getSharedAudioContext();
    if (ctx && this.delayNode) {
      const dottedEighth = Math.min(0.95, (60 / this.bpm) * 0.75);
      this.delayNode.delayTime.setTargetAtTime(dottedEighth, ctx.currentTime, 0.04);
    }
  }

  private applyAllParameters(): void {
    const ctx = getSharedAudioContext();
    if (!ctx || !this.sumBus) return;
    const now = ctx.currentTime;
    const anySolo = this.channelStates.some((ch) => ch.isSolo);

    for (let i = 0; i < this.channels.length; i++) {
      const node = this.channels[i];
      const st = this.channelStates[i];
      if (!st) continue;
      const audible = anySolo ? st.isSolo && !st.isMuted : !st.isMuted;
      const gain = audible ? channelLinearGain(st.fader) : 0;
      node.gain.gain.setTargetAtTime(gain, now, 0.015);
      node.pan.pan.setTargetAtTime(st.pan, now, 0.015);
      node.low.gain.setTargetAtTime(st.eqLow, now, 0.02);
      node.mid.gain.setTargetAtTime(st.eqMid, now, 0.02);
      node.high.gain.setTargetAtTime(st.eqHigh, now, 0.02);
    }

    this.eqNodes.forEach((filter, idx) => {
      filter.gain.setTargetAtTime(this.masterState.eqBandsDb[idx] ?? 0, now, 0.02);
    });

    if (this.shaper) {
      this.shaper.curve = createWarmthCurve(this.masterState.warmth);
    }
    if (this.dryGain && this.reverbGain) {
      this.dryGain.gain.setTargetAtTime(1 - this.masterState.reverb * 0.35, now, 0.02);
      this.reverbGain.gain.setTargetAtTime(this.masterState.reverb * 0.6, now, 0.02);
    }
    if (this.delayGain) {
      this.delayGain.gain.setTargetAtTime(this.masterState.delay * 0.42, now, 0.02);
    }
    if (this.masterGain) {
      this.masterGain.gain.setTargetAtTime(masterLinearGain(this.masterState.fader), now, 0.02);
    }
    if (this.masterPan) {
      this.masterPan.pan.setTargetAtTime(this.masterState.pan, now, 0.02);
    }
    if (this.limiter) {
      this.limiter.threshold.setTargetAtTime(this.masterState.limiterEnabled ? -2.0 : 0, now, 0.02);
      this.limiter.ratio.setTargetAtTime(this.masterState.limiterEnabled ? 14 : 1, now, 0.02);
    }
  }

  public startStems(): void {
    const ctx = this.ensureGraph();
    if (!ctx || this.isStemPlaying) return;
    this.pauseLocalTrack();
    this.isStemPlaying = true;
    this.nextStepTime = ctx.currentTime + 0.04;
    this.schedulerTimer = window.setInterval(() => this.schedulerTick(), 25);
  }

  public pauseStems(): void {
    this.isStemPlaying = false;
    if (this.schedulerTimer !== null) {
      window.clearInterval(this.schedulerTimer);
      this.schedulerTimer = null;
    }
  }

  public stopStems(): void {
    this.pauseStems();
    this.currentStep = 0;
    this.onBeatChange?.(1, 1);
  }

  private schedulerTick(): void {
    const ctx = getSharedAudioContext();
    if (!ctx || !this.isStemPlaying) return;
    const lookAhead = 0.12;
    const stepDuration = 60 / this.bpm / 4; // 16th note
    while (this.nextStepTime < ctx.currentTime + lookAhead) {
      this.triggerStep(ctx, this.currentStep, this.nextStepTime, stepDuration);
      const stepCopy = this.currentStep;
      const delayMs = Math.max(0, (this.nextStepTime - ctx.currentTime) * 1000);
      window.setTimeout(() => {
        if (!this.isStemPlaying) return;
        const bar = Math.floor((stepCopy % 64) / 16) + 1;
        const beat = Math.floor((stepCopy % 16) / 4) + 1;
        this.onBeatChange?.(bar, beat);
      }, delayMs);
      this.currentStep = (this.currentStep + 1) % 64;
      this.nextStepTime += stepDuration;
    }
  }

  private triggerStep(ctx: AudioContext, step64: number, time: number, stepDur: number): void {
    const pattern = GROOVE_PATTERNS[this.grooveId];
    const s = step64 % 16;
    const barIdx = Math.floor(step64 / 16) % pattern.padChords.length;

    // 0: Kick
    if (pattern.kick[s] > 0 && this.channels[0]) {
      const osc = ctx.createOscillator();
      const g = ctx.createGain();
      osc.type = "sine";
      osc.frequency.setValueAtTime(145, time);
      osc.frequency.exponentialRampToValueAtTime(42, time + 0.11);
      g.gain.setValueAtTime(0.95, time);
      g.gain.exponentialRampToValueAtTime(0.001, time + 0.34);
      osc.connect(g);
      g.connect(this.channels[0].input);
      osc.start(time);
      osc.stop(time + 0.36);
    }

    // 1: Drums (Snare + Hi-Hat)
    if (this.channels[1] && this.noiseBuffer) {
      if (pattern.snare[s] > 0) {
        const noise = ctx.createBufferSource();
        noise.buffer = this.noiseBuffer;
        const hp = ctx.createBiquadFilter();
        hp.type = "bandpass";
        hp.frequency.value = 1800;
        const ng = ctx.createGain();
        ng.gain.setValueAtTime(0.45, time);
        ng.gain.exponentialRampToValueAtTime(0.001, time + 0.19);
        noise.connect(hp);
        hp.connect(ng);
        ng.connect(this.channels[1].input);
        noise.start(time);
        noise.stop(time + 0.21);

        const body = ctx.createOscillator();
        const bg = ctx.createGain();
        body.type = "triangle";
        body.frequency.setValueAtTime(210, time);
        body.frequency.exponentialRampToValueAtTime(115, time + 0.08);
        bg.gain.setValueAtTime(0.32, time);
        bg.gain.exponentialRampToValueAtTime(0.001, time + 0.11);
        body.connect(bg);
        bg.connect(this.channels[1].input);
        body.start(time);
        body.stop(time + 0.12);
      }
      const hatVel = pattern.hat[s];
      if (hatVel > 0) {
        const noise = ctx.createBufferSource();
        noise.buffer = this.noiseBuffer;
        const hp = ctx.createBiquadFilter();
        hp.type = "highpass";
        hp.frequency.value = 7200;
        const hg = ctx.createGain();
        hg.gain.setValueAtTime(0.14 * hatVel, time);
        hg.gain.exponentialRampToValueAtTime(0.001, time + 0.055);
        noise.connect(hp);
        hp.connect(hg);
        hg.connect(this.channels[1].input);
        noise.start(time);
        noise.stop(time + 0.065);
      }
    }

    // 2: Sub Bass
    const bassMidi = pattern.bass[s];
    if (bassMidi !== null && this.channels[2]) {
      const osc = ctx.createOscillator();
      const lp = ctx.createBiquadFilter();
      const g = ctx.createGain();
      osc.type = "triangle";
      osc.frequency.setValueAtTime(midiToFreq(bassMidi), time);
      lp.type = "lowpass";
      lp.frequency.value = 340;
      g.gain.setValueAtTime(0.001, time);
      g.gain.linearRampToValueAtTime(0.68, time + 0.015);
      g.gain.exponentialRampToValueAtTime(0.001, time + stepDur * 2.8);
      osc.connect(lp);
      lp.connect(g);
      g.connect(this.channels[2].input);
      osc.start(time);
      osc.stop(time + stepDur * 3);
    }

    // 3: Synth Pad (on bar downbeat)
    if (s === 0 && this.channels[3]) {
      const chord = pattern.padChords[barIdx];
      const barDur = stepDur * 16;
      const lp = ctx.createBiquadFilter();
      lp.type = "lowpass";
      lp.frequency.value = 1400;
      const g = ctx.createGain();
      g.gain.setValueAtTime(0.001, time);
      g.gain.linearRampToValueAtTime(0.18, time + 0.35);
      g.gain.exponentialRampToValueAtTime(0.001, time + barDur * 0.96);
      lp.connect(g);
      g.connect(this.channels[3].input);
      for (const note of chord) {
        const osc = ctx.createOscillator();
        osc.type = "sawtooth";
        osc.frequency.setValueAtTime(midiToFreq(note), time);
        osc.connect(lp);
        osc.start(time);
        osc.stop(time + barDur);
      }
    }

    // 4: Arp
    const arpMidi = pattern.arp[s];
    if (arpMidi !== null && this.channels[4]) {
      const osc = ctx.createOscillator();
      const lp = ctx.createBiquadFilter();
      const g = ctx.createGain();
      osc.type = "square";
      osc.frequency.setValueAtTime(midiToFreq(arpMidi), time);
      lp.type = "lowpass";
      lp.frequency.setValueAtTime(2400, time);
      lp.frequency.exponentialRampToValueAtTime(620, time + stepDur * 1.4);
      g.gain.setValueAtTime(0.001, time);
      g.gain.linearRampToValueAtTime(0.14, time + 0.008);
      g.gain.exponentialRampToValueAtTime(0.001, time + stepDur * 1.5);
      osc.connect(lp);
      lp.connect(g);
      g.connect(this.channels[4].input);
      osc.start(time);
      osc.stop(time + stepDur * 1.6);
    }

    // 5: Lead
    const leadMidi = pattern.lead[s];
    if (leadMidi !== null && this.channels[5]) {
      const osc = ctx.createOscillator();
      const lp = ctx.createBiquadFilter();
      const g = ctx.createGain();
      osc.type = "sawtooth";
      osc.frequency.setValueAtTime(midiToFreq(leadMidi), time);
      lp.type = "lowpass";
      lp.frequency.setValueAtTime(3600, time);
      lp.frequency.exponentialRampToValueAtTime(980, time + stepDur * 3);
      g.gain.setValueAtTime(0.001, time);
      g.gain.linearRampToValueAtTime(0.2, time + 0.02);
      g.gain.exponentialRampToValueAtTime(0.001, time + stepDur * 3.4);
      osc.connect(lp);
      lp.connect(g);
      g.connect(this.channels[5].input);
      osc.start(time);
      osc.stop(time + stepDur * 3.6);
    }
  }

  public loadLocalTrack(
    file: File,
    onMeta: (duration: number) => void,
    onTime: (current: number) => void,
    onEnded: () => void,
    onError: () => void
  ): void {
    const ctx = this.ensureGraph();
    if (!ctx || !this.sumBus) {
      onError();
      return;
    }
    this.pauseStems();
    if (this.objectUrl) {
      URL.revokeObjectURL(this.objectUrl);
      this.objectUrl = null;
    }
    if (!this.audioEl) {
      const el = new Audio();
      el.crossOrigin = "anonymous";
      el.preload = "metadata";
      const src = ctx.createMediaElementSource(el);
      src.connect(this.sumBus);
      this.audioEl = el;
    }
    const url = URL.createObjectURL(file);
    this.objectUrl = url;
    this.audioEl.onloadedmetadata = () => {
      onMeta(this.audioEl?.duration ?? 0);
    };
    this.audioEl.ontimeupdate = () => {
      onTime(this.audioEl?.currentTime ?? 0);
    };
    this.audioEl.onended = onEnded;
    this.audioEl.onerror = onError;
    this.audioEl.src = url;
    this.audioEl.load();
  }

  public async playLocalTrack(): Promise<boolean> {
    this.ensureGraph();
    if (!this.audioEl || !this.audioEl.src) return false;
    this.pauseStems();
    try {
      await this.audioEl.play();
      return true;
    } catch {
      return false;
    }
  }

  public pauseLocalTrack(): void {
    if (this.audioEl && !this.audioEl.paused) {
      this.audioEl.pause();
    }
  }

  public stopLocalTrack(): void {
    this.pauseLocalTrack();
    if (this.audioEl) {
      this.audioEl.currentTime = 0;
    }
  }

  public seekLocalTrack(sec: number): void {
    if (this.audioEl && Number.isFinite(sec)) {
      this.audioEl.currentTime = Math.max(0, sec);
    }
  }

  private sampleRms(analyser: AnalyserNode): number {
    analyser.getByteTimeDomainData(this.tempTimeBuf);
    let sum = 0;
    for (let i = 0; i < this.tempTimeBuf.length; i++) {
      const v = (this.tempTimeBuf[i] - 128) / 128;
      sum += v * v;
    }
    return Math.min(1, Math.sqrt(sum / this.tempTimeBuf.length) * 2.4);
  }

  public readMeters(): MeterFrame {
    const channelLevels: [number, number, number, number, number, number] = [0, 0, 0, 0, 0, 0];
    if (this.channels.length === 6) {
      for (let i = 0; i < 6; i++) {
        channelLevels[i] = this.sampleRms(this.channels[i].analyser);
      }
    }
    const masterLeft = this.leftAnalyser ? this.sampleRms(this.leftAnalyser) : 0;
    const masterRight = this.rightAnalyser ? this.sampleRms(this.rightAnalyser) : 0;
    if (this.masterAnalyser) {
      this.masterAnalyser.getByteFrequencyData(this.spectrumBuf);
      this.masterAnalyser.getByteTimeDomainData(this.waveformBuf);
    } else {
      this.spectrumBuf.fill(0);
      this.waveformBuf.fill(128);
    }
    return {
      channelLevels,
      masterLeft,
      masterRight,
      spectrum: this.spectrumBuf,
      waveform: this.waveformBuf,
    };
  }

  public dispose(): void {
    this.pauseStems();
    this.pauseLocalTrack();
    if (this.objectUrl) {
      URL.revokeObjectURL(this.objectUrl);
      this.objectUrl = null;
    }
  }
}
