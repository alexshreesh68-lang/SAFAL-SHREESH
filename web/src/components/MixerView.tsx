"use client";

import { useEffect, useRef, useState } from "react";
import {
  ArrowUpRight,
  Minus,
  Pause,
  Play,
  Plus,
  RotateCcw,
  Save,
  Square,
  Upload,
} from "lucide-react";
import {
  ChannelFaderStrip,
  MasterFaderStrip,
  MasterMeterDisplay,
} from "@/components/MixerControls";
import { useStudio } from "@/context/StudioContext";
import {
  EQ_BAND_LABELS,
  EQ_PRESETS,
  STUDIO_GROOVES,
  formatTimeSec,
} from "@/lib/catalog";

export function MixerView() {
  const {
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
    togglePlayPause,
    stopPlayback,
    updateChannel,
    updateMaster,
    updateMasterEqBand,
    applyEqPreset,
    resetConsole,
    saveMixPreset,
    loadLocalTrack,
    seekLocalTrack,
    readMeters,
    prefillBookingForService,
  } = useStudio();

  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [stripLevels, setStripLevels] = useState<[number, number, number, number, number, number]>([
    0, 0, 0, 0, 0, 0,
  ]);
  const [masterLevel, setMasterLevel] = useState(0);

  // Smooth LED meter polling while audio plays
  useEffect(() => {
    if (!isPlaying) {
      setStripLevels([0, 0, 0, 0, 0, 0]);
      setMasterLevel(0);
      return;
    }
    const timer = window.setInterval(() => {
      const frame = readMeters();
      setStripLevels(frame.channelLevels);
      setMasterLevel((frame.masterLeft + frame.masterRight) * 0.5);
    }, 65);
    return () => window.clearInterval(timer);
  }, [isPlaying, readMeters]);

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      loadLocalTrack(file);
    }
    e.target.value = "";
  };

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 18 }}>
      <div className="section-header">
        <div>
          <div className="section-kicker" style={{ color: "var(--primary)" }}>
            PRO AUDIO CONSOLE
          </div>
          <h1 className="section-title text-grad-hero">
            Mixing &amp; Mastering Desk
          </h1>
          <p className="section-subtitle">
            Drag faders or knobs · Double-click any control to reset to unity.
          </p>
        </div>

        <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
          <button type="button" className="btn btn-outline" onClick={resetConsole}>
            <RotateCcw size={16} />
            <span>Reset</span>
          </button>
          <button type="button" className="btn btn-primary" onClick={saveMixPreset}>
            <Save size={16} />
            <span>Save Mix</span>
          </button>
        </div>
      </div>

      {/* Transport & Mode Deck */}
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
          {/* Deck Switcher */}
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
            <button
              type="button"
              className={`chip${mixerMode === "STEM_SYNTH" ? " active-cyan" : ""}`}
              style={{ borderRadius: 9 }}
              onClick={() => setMixerMode("STEM_SYNTH")}
            >
              Live Stems
            </button>
            <button
              type="button"
              className={`chip${mixerMode === "LOCAL_TRACK" ? " active-amber" : ""}`}
              style={{ borderRadius: 9 }}
              onClick={() => setMixerMode("LOCAL_TRACK")}
            >
              My Audio
            </button>
          </div>

          {/* Play / Stop */}
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <button
              type="button"
              className="btn btn-primary"
              onClick={togglePlayPause}
              style={{ minWidth: 118 }}
            >
              {isPlaying ? <Pause size={18} /> : <Play size={18} />}
              <span>{isPlaying ? "Pause" : "Play"}</span>
            </button>
            <button
              type="button"
              className="btn-icon"
              onClick={stopPlayback}
              aria-label="Stop audio"
              title="Stop audio"
            >
              <Square size={17} />
            </button>
          </div>

          {/* BPM Stepper (Stem mode) */}
          {mixerMode === "STEM_SYNTH" && (
            <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
              <span className="font-mono" style={{ fontSize: "0.74rem", color: "var(--muted-foreground)" }}>
                TEMPO
              </span>
              <button
                type="button"
                className="btn-icon"
                onClick={() => setBpm(bpm - 2)}
                aria-label="Decrease BPM"
              >
                <Minus size={16} />
              </button>
              <span
                className="font-mono"
                style={{
                  minWidth: 74,
                  textAlign: "center",
                  fontSize: "0.95rem",
                  fontWeight: 700,
                  color: "var(--accent-bright)",
                }}
              >
                {bpm} BPM
              </span>
              <button
                type="button"
                className="btn-icon"
                onClick={() => setBpm(bpm + 2)}
                aria-label="Increase BPM"
              >
                <Plus size={16} />
              </button>
            </div>
          )}
        </div>

        {/* Live Spectrum & VU Meter */}
        <MasterMeterDisplay
          isPlaying={isPlaying}
          readMeters={readMeters}
          bar={barBeat.bar}
          beat={barBeat.beat}
        />

        {/* Groove Selector OR Local Track Loader */}
        {mixerMode === "STEM_SYNTH" ? (
          <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
            {STUDIO_GROOVES.map((g) => (
              <button
                key={g.id}
                type="button"
                className={`chip${grooveId === g.id ? " active-violet" : ""}`}
                onClick={() => selectGroove(g.id)}
              >
                <span>{g.title}</span>
                <span className="font-mono" style={{ fontSize: "0.72rem", opacity: 0.8 }}>
                  {g.keyLabel} · {g.defaultBpm}
                </span>
              </button>
            ))}
          </div>
        ) : (
          <div
            style={{
              background: "var(--console-well)",
              border: "1px dashed var(--border)",
              borderRadius: 14,
              padding: 16,
              display: "flex",
              flexDirection: "column",
              gap: 12,
            }}
          >
            <input
              ref={fileInputRef}
              type="file"
              accept="audio/*"
              onChange={handleFileChange}
              style={{ display: "none" }}
            />
            {localTrack ? (
              <>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12, flexWrap: "wrap" }}>
                  <div>
                    <div className="font-mono" style={{ fontSize: "0.7rem", color: "var(--success)" }}>
                      LOADED TRACK · MASTER EQ &amp; FX ACTIVE
                    </div>
                    <div style={{ fontWeight: 700, marginTop: 2 }}>{localTrack.name}</div>
                  </div>
                  <button
                    type="button"
                    className="btn btn-outline"
                    onClick={() => fileInputRef.current?.click()}
                  >
                    <Upload size={16} />
                    <span>Change Track</span>
                  </button>
                </div>
                <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
                  <span className="font-mono" style={{ fontSize: "0.74rem", minWidth: 38 }}>
                    {formatTimeSec(localTrack.currentSec)}
                  </span>
                  <input
                    type="range"
                    min={0}
                    max={Math.max(1, localTrack.durationSec)}
                    step={0.1}
                    value={localTrack.currentSec}
                    onChange={(e) => seekLocalTrack(Number(e.target.value))}
                    className="studio-range"
                  />
                  <span className="font-mono" style={{ fontSize: "0.74rem", minWidth: 38 }}>
                    {formatTimeSec(localTrack.durationSec)}
                  </span>
                </div>
              </>
            ) : (
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 16, flexWrap: "wrap" }}>
                <div>
                  <div style={{ fontWeight: 700 }}>No local track loaded</div>
                  <div style={{ fontSize: "0.86rem", color: "var(--foreground-secondary)", marginTop: 4 }}>
                    Pick any MP3, WAV, M4A, or audio file from your device to
                    audition with live 5-band EQ, Reverb, Delay, Warmth, and pan.
                  </div>
                </div>
                <button
                  type="button"
                  className="btn btn-warm"
                  onClick={() => fileInputRef.current?.click()}
                >
                  <Upload size={17} />
                  <span>Import Audio Track</span>
                </button>
              </div>
            )}
          </div>
        )}
      </div>

      {/* 6 Channel Strips + Master Bus */}
      <div className="glass-card glass-card-pad">
        <div
          className="font-display"
          style={{
            fontSize: "0.78rem",
            color: "var(--primary-bright)",
            marginBottom: 12,
            letterSpacing: "0.12em",
          }}
        >
          6-CHANNEL CONSOLE &amp; MASTER BUS
        </div>
        <div className="mixer-channels-scroll">
          {channels.map((ch) => (
            <ChannelFaderStrip
              key={ch.index}
              channel={ch}
              meterLevel={mixerMode === "STEM_SYNTH" ? stripLevels[ch.index] : 0}
              onUpdate={(patch) => updateChannel(ch.index, patch)}
            />
          ))}
          <MasterFaderStrip
            fader={master.fader}
            pan={master.pan}
            meterLevel={masterLevel}
            onFader={(fader) => updateMaster({ fader })}
            onPan={(pan) => updateMaster({ pan })}
          />
        </div>
      </div>

      {/* 5-Band Master EQ & Master FX */}
      <div className="grid-2">
        <div className="glass-card glass-card-pad" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 8 }}>
            <h2 className="font-display text-grad-title" style={{ margin: 0, fontSize: "1rem" }}>
              5-Band Master EQ
            </h2>
          </div>
          <div style={{ display: "flex", flexWrap: "wrap", gap: 6 }}>
            {EQ_PRESETS.map((preset) => (
              <button
                key={preset.id}
                type="button"
                className={`chip${master.activePresetId === preset.id ? " active-cyan" : ""}`}
                onClick={() => applyEqPreset(preset.id)}
              >
                {preset.label}
              </button>
            ))}
          </div>
          <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
            {EQ_BAND_LABELS.map((label, idx) => {
              const db = master.eqBandsDb[idx];
              return (
                <label key={label} style={{ display: "flex", alignItems: "center", gap: 12 }}>
                  <span className="font-mono" style={{ fontSize: "0.76rem", color: "var(--primary-bright)", minWidth: 46 }}>
                    {label}
                  </span>
                  <input
                    type="range"
                    min={-12}
                    max={12}
                    step={0.5}
                    value={db}
                    onChange={(e) => updateMasterEqBand(idx, Number(e.target.value))}
                    onDoubleClick={() => updateMasterEqBand(idx, 0)}
                    className="studio-range"
                  />
                  <span className="font-mono" style={{ fontSize: "0.74rem", minWidth: 50, textAlign: "right" }}>
                    {db > 0 ? `+${db.toFixed(1)}` : db.toFixed(1)} dB
                  </span>
                </label>
              );
            })}
          </div>
        </div>

        <div className="glass-card glass-card-pad" style={{ display: "flex", flexDirection: "column", justifyContent: "space-between", gap: 16 }}>
          <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
            <h2 className="font-display text-grad-warm" style={{ margin: 0, fontSize: "1rem" }}>
              Master FX &amp; Dynamics
            </h2>

            <label style={{ display: "flex", alignItems: "center", gap: 12 }}>
              <span className="font-mono" style={{ fontSize: "0.76rem", color: "var(--secondary-soft)", minWidth: 68 }}>
                REVERB
              </span>
              <input
                type="range"
                min={0}
                max={1}
                step={0.01}
                value={master.reverb}
                onChange={(e) => updateMaster({ reverb: Number(e.target.value) })}
                className="studio-range"
              />
              <span className="font-mono" style={{ fontSize: "0.74rem", minWidth: 38, textAlign: "right" }}>
                {Math.round(master.reverb * 100)}%
              </span>
            </label>

            <label style={{ display: "flex", alignItems: "center", gap: 12 }}>
              <span className="font-mono" style={{ fontSize: "0.76rem", color: "var(--primary-bright)", minWidth: 68 }}>
                DELAY
              </span>
              <input
                type="range"
                min={0}
                max={1}
                step={0.01}
                value={master.delay}
                onChange={(e) => updateMaster({ delay: Number(e.target.value) })}
                className="studio-range"
              />
              <span className="font-mono" style={{ fontSize: "0.74rem", minWidth: 38, textAlign: "right" }}>
                {Math.round(master.delay * 100)}%
              </span>
            </label>

            <label style={{ display: "flex", alignItems: "center", gap: 12 }}>
              <span className="font-mono" style={{ fontSize: "0.76rem", color: "var(--accent-bright)", minWidth: 68 }}>
                WARMTH
              </span>
              <input
                type="range"
                min={0}
                max={1}
                step={0.01}
                value={master.warmth}
                onChange={(e) => updateMaster({ warmth: Number(e.target.value) })}
                className="studio-range"
              />
              <span className="font-mono" style={{ fontSize: "0.74rem", minWidth: 38, textAlign: "right" }}>
                {Math.round(master.warmth * 100)}%
              </span>
            </label>

            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", paddingTop: 4 }}>
              <span className="font-mono" style={{ fontSize: "0.78rem", fontWeight: 700 }}>
                SOFT LIMITER
              </span>
              <button
                type="button"
                className={`chip${master.limiterEnabled ? " active-emerald" : ""}`}
                onClick={() => updateMaster({ limiterEnabled: !master.limiterEnabled })}
              >
                {master.limiterEnabled ? "ON · -2.0 dB" : "BYPASS"}
              </button>
            </div>
          </div>

          <button
            type="button"
            className="btn btn-warm"
            style={{ width: "100%" }}
            onClick={() => prefillBookingForService("Pro Mixing", true)}
          >
            <span>Book Mix With This Vibe</span>
            <ArrowUpRight size={17} />
          </button>
        </div>
      </div>
    </div>
  );
}
