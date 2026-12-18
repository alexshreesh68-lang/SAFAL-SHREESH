"use client";

import { useEffect, useRef } from "react";
import {
  CHANNEL_COLORS,
  channelLinearGain,
  clamp,
  gainToDbLabel,
  masterLinearGain,
} from "@/lib/catalog";
import type { MeterFrame } from "@/lib/mixerEngine";
import type { MixerChannelState } from "@/lib/types";

interface MasterMeterDisplayProps {
  isPlaying: boolean;
  readMeters: () => MeterFrame;
  bar: number;
  beat: number;
}

export function MasterMeterDisplay({
  isPlaying,
  readMeters,
  bar,
  beat,
}: MasterMeterDisplayProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    let rafId = 0;

    const draw = () => {
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      const w = canvas.clientWidth || 400;
      const h = canvas.clientHeight || 92;
      if (canvas.width !== Math.floor(w * dpr) || canvas.height !== Math.floor(h * dpr)) {
        canvas.width = Math.floor(w * dpr);
        canvas.height = Math.floor(h * dpr);
      }
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

      // Background
      ctx.fillStyle = "#04060B";
      ctx.fillRect(0, 0, w, h);

      // Subtle grid lines
      ctx.strokeStyle = "rgba(35, 48, 74, 0.45)";
      ctx.lineWidth = 1;
      for (let i = 1; i < 4; i++) {
        const y = (h / 4) * i;
        ctx.beginPath();
        ctx.moveTo(0, y);
        ctx.lineTo(w, y);
        ctx.stroke();
      }

      const frame = readMeters();

      // 16 spectrum bars
      const barCount = 24;
      const vuWidth = 36;
      const plotW = w - vuWidth - 16;
      const gap = 4;
      const bw = Math.max(4, (plotW - gap * (barCount - 1)) / barCount);

      for (let i = 0; i < barCount; i++) {
        const binIdx = Math.min(frame.spectrum.length - 1, Math.floor((i / barCount) * frame.spectrum.length));
        const val = isPlaying ? frame.spectrum[binIdx] / 255 : 0.03;
        const bh = Math.max(3, val * (h - 14));
        const x = 8 + i * (bw + gap);
        const y = h - 7 - bh;
        const grad = ctx.createLinearGradient(0, h, 0, 0);
        grad.addColorStop(0, "#00E5FF");
        grad.addColorStop(0.55, "#A855F7");
        grad.addColorStop(1, "#FFB020");
        ctx.fillStyle = grad;
        ctx.fillRect(x, y, bw, bh);
      }

      // Waveform overlay
      ctx.strokeStyle = "rgba(124, 243, 255, 0.8)";
      ctx.lineWidth = 1.6;
      ctx.beginPath();
      for (let i = 0; i < frame.waveform.length; i++) {
        const v = (frame.waveform[i] - 128) / 128;
        const x = 8 + (i / (frame.waveform.length - 1)) * plotW;
        const y = h / 2 + v * (h * 0.34);
        if (i === 0) ctx.moveTo(x, y);
        else ctx.lineTo(x, y);
      }
      ctx.stroke();

      // Stereo L/R VU meters
      const drawVu = (level: number, x: number, label: string) => {
        const trackH = h - 22;
        ctx.fillStyle = "#111828";
        ctx.fillRect(x, 6, 10, trackH);
        const fillH = clamp(level, 0, 1) * trackH;
        const grad = ctx.createLinearGradient(0, 6 + trackH, 0, 6);
        grad.addColorStop(0, "#00E676");
        grad.addColorStop(0.7, "#FFB020");
        grad.addColorStop(1, "#FF3B5C");
        ctx.fillStyle = grad;
        ctx.fillRect(x, 6 + trackH - fillH, 10, fillH);
        ctx.fillStyle = "#7B8CA8";
        ctx.font = "700 9px monospace";
        ctx.fillText(label, x + 2, h - 4);
      };
      drawVu(isPlaying ? frame.masterLeft : 0, w - 34, "L");
      drawVu(isPlaying ? frame.masterRight : 0, w - 18, "R");

      if (isPlaying) {
        rafId = window.requestAnimationFrame(draw);
      }
    };

    draw();
    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
    };
  }, [isPlaying, readMeters]);

  return (
    <div
      style={{
        position: "relative",
        borderRadius: 14,
        border: "1px solid var(--border)",
        overflow: "hidden",
        background: "var(--console-well)",
      }}
    >
      <canvas
        ref={canvasRef}
        style={{ width: "100%", height: 96, display: "block" }}
        aria-label="Live stereo spectrum and waveform meter"
      />
      <div
        className="font-mono"
        style={{
          position: "absolute",
          top: 8,
          left: 12,
          fontSize: "0.7rem",
          fontWeight: 700,
          color: isPlaying ? "var(--success)" : "var(--muted-foreground)",
          background: "rgba(4,6,11,0.75)",
          padding: "2px 8px",
          borderRadius: 6,
        }}
      >
        {isPlaying ? `LIVE · BAR ${bar} : BEAT ${beat}` : "STANDBY · 44.1 kHz"}
      </div>
    </div>
  );
}

interface RotaryKnobProps {
  label: string;
  value: number;
  min: number;
  max: number;
  defaultValue: number;
  color: string;
  displayText: string;
  onChange: (next: number) => void;
}

export function RotaryKnob({
  label,
  value,
  min,
  max,
  defaultValue,
  color,
  displayText,
  onChange,
}: RotaryKnobProps) {
  const dragRef = useRef<{ startY: number; startVal: number } | null>(null);
  const norm = (value - min) / (max - min);
  const angleDeg = -135 + clamp(norm, 0, 1) * 270;

  const onPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    dragRef.current = { startY: e.clientY, startVal: value };
  };

  const onPointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!dragRef.current) return;
    const dy = dragRef.current.startY - e.clientY;
    const delta = (dy / 110) * (max - min);
    onChange(clamp(dragRef.current.startVal + delta, min, max));
  };

  const onPointerUp = () => {
    dragRef.current = null;
  };

  return (
    <div
      className="knob-wrap"
      onPointerDown={onPointerDown}
      onPointerMove={onPointerMove}
      onPointerUp={onPointerUp}
      onPointerCancel={onPointerUp}
      onDoubleClick={() => onChange(defaultValue)}
      title={`${label}: ${displayText} (double-click to reset)`}
    >
      <div className="knob-dial" style={{ borderColor: color }}>
        <div
          className="knob-pointer"
          style={{
            background: color,
            transform: `rotate(${angleDeg}deg)`,
          }}
        />
      </div>
      <span className="font-mono" style={{ fontSize: 9, color: "var(--muted-foreground)" }}>
        {label}
      </span>
      <span className="font-mono" style={{ fontSize: 9, color: "var(--foreground-secondary)" }}>
        {displayText}
      </span>
    </div>
  );
}

interface VerticalFaderProps {
  value: number;
  color: string;
  meterLevel: number;
  defaultValue: number;
  onChange: (next: number) => void;
  ariaLabel: string;
}

function VerticalFader({
  value,
  color,
  meterLevel,
  defaultValue,
  onChange,
  ariaLabel,
}: VerticalFaderProps) {
  const wellRef = useRef<HTMLDivElement | null>(null);
  const draggingRef = useRef(false);

  const updateFromClientY = (clientY: number) => {
    const el = wellRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const norm = 1 - (clientY - rect.top) / rect.height;
    onChange(clamp(norm, 0, 1));
  };

  return (
    <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
      <div
        ref={wellRef}
        className="fader-well"
        role="slider"
        tabIndex={0}
        aria-label={ariaLabel}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={Math.round(value * 100)}
        onPointerDown={(e) => {
          e.currentTarget.setPointerCapture(e.pointerId);
          draggingRef.current = true;
          updateFromClientY(e.clientY);
        }}
        onPointerMove={(e) => {
          if (draggingRef.current) updateFromClientY(e.clientY);
        }}
        onPointerUp={() => {
          draggingRef.current = false;
        }}
        onPointerCancel={() => {
          draggingRef.current = false;
        }}
        onDoubleClick={() => onChange(defaultValue)}
        onKeyDown={(e) => {
          if (e.key === "ArrowUp") {
            e.preventDefault();
            onChange(clamp(value + 0.04, 0, 1));
          } else if (e.key === "ArrowDown") {
            e.preventDefault();
            onChange(clamp(value - 0.04, 0, 1));
          }
        }}
      >
        <div className="fader-slot">
          <div style={{ height: `${clamp(value, 0, 1) * 100}%`, background: color, opacity: 0.7 }} />
        </div>
        <div className="fader-cap" style={{ bottom: `${clamp(value, 0, 1) * 100}%` }} />
      </div>
      <div className="vu-column" aria-hidden="true">
        <div
          style={{
            height: `${clamp(meterLevel, 0, 1) * 100}%`,
            background: "linear-gradient(180deg, #FF3B5C 0%, #FFB020 35%, #00E676 100%)",
            transition: "height 0.06s linear",
          }}
        />
      </div>
    </div>
  );
}

interface ChannelFaderStripProps {
  channel: MixerChannelState;
  meterLevel: number;
  onUpdate: (patch: Partial<MixerChannelState>) => void;
}

export function ChannelFaderStrip({
  channel,
  meterLevel,
  onUpdate,
}: ChannelFaderStripProps) {
  const color = CHANNEL_COLORS[channel.index % CHANNEL_COLORS.length];
  const dbText = gainToDbLabel(channel.fader, channelLinearGain(channel.fader));
  const panText =
    Math.abs(channel.pan) < 0.05
      ? "C"
      : channel.pan < 0
      ? `L${Math.round(Math.abs(channel.pan) * 100)}`
      : `R${Math.round(channel.pan * 100)}`;

  return (
    <div className="channel-strip" style={{ borderTop: `3px solid ${color}` }}>
      <div style={{ textAlign: "center" }}>
        <div className="font-display" style={{ fontSize: 12, fontWeight: 700, color }}>
          {channel.shortName}
        </div>
        <div style={{ fontSize: 10, color: "var(--muted-foreground)" }}>
          {channel.name}
        </div>
      </div>

      <RotaryKnob
        label="PAN"
        value={channel.pan}
        min={-1}
        max={1}
        defaultValue={0}
        color={color}
        displayText={panText}
        onChange={(pan) => onUpdate({ pan })}
      />

      <div style={{ display: "grid", gridTemplateColumns: "repeat(3, 1fr)", gap: 4 }}>
        <RotaryKnob
          label="HI"
          value={channel.eqHigh}
          min={-12}
          max={12}
          defaultValue={0}
          color="#7CF3FF"
          displayText={`${channel.eqHigh >= 0 ? "+" : ""}${Math.round(channel.eqHigh)}`}
          onChange={(eqHigh) => onUpdate({ eqHigh })}
        />
        <RotaryKnob
          label="MID"
          value={channel.eqMid}
          min={-12}
          max={12}
          defaultValue={0}
          color="#D8B4FE"
          displayText={`${channel.eqMid >= 0 ? "+" : ""}${Math.round(channel.eqMid)}`}
          onChange={(eqMid) => onUpdate({ eqMid })}
        />
        <RotaryKnob
          label="LO"
          value={channel.eqLow}
          min={-12}
          max={12}
          defaultValue={0}
          color="#FFD67A"
          displayText={`${channel.eqLow >= 0 ? "+" : ""}${Math.round(channel.eqLow)}`}
          onChange={(eqLow) => onUpdate({ eqLow })}
        />
      </div>

      <VerticalFader
        value={channel.fader}
        color={color}
        meterLevel={meterLevel}
        defaultValue={0.78}
        onChange={(fader) => onUpdate({ fader })}
        ariaLabel={`${channel.name} volume fader`}
      />

      <div className="font-mono" style={{ fontSize: 11, fontWeight: 700, color: "var(--foreground-secondary)" }}>
        {dbText} dB
      </div>

      <div className="ms-row">
        <button
          type="button"
          className={`ms-btn${channel.isMuted ? " muted" : ""}`}
          onClick={() => onUpdate({ isMuted: !channel.isMuted })}
          aria-pressed={channel.isMuted}
        >
          M
        </button>
        <button
          type="button"
          className={`ms-btn${channel.isSolo ? " soloed" : ""}`}
          onClick={() => onUpdate({ isSolo: !channel.isSolo })}
          aria-pressed={channel.isSolo}
        >
          S
        </button>
      </div>
    </div>
  );
}

interface MasterFaderStripProps {
  fader: number;
  pan: number;
  meterLevel: number;
  onFader: (val: number) => void;
  onPan: (val: number) => void;
}

export function MasterFaderStrip({
  fader,
  pan,
  meterLevel,
  onFader,
  onPan,
}: MasterFaderStripProps) {
  const dbText = gainToDbLabel(fader, masterLinearGain(fader));
  const panText =
    Math.abs(pan) < 0.05
      ? "C"
      : pan < 0
      ? `L${Math.round(Math.abs(pan) * 100)}`
      : `R${Math.round(pan * 100)}`;

  return (
    <div className="channel-strip master" style={{ borderTop: "3px solid var(--accent)" }}>
      <div style={{ textAlign: "center" }}>
        <div className="font-display" style={{ fontSize: 12, fontWeight: 800, color: "var(--accent-bright)" }}>
          MST
        </div>
        <div style={{ fontSize: 10, color: "var(--muted-foreground)" }}>
          Master Bus
        </div>
      </div>

      <RotaryKnob
        label="BAL"
        value={pan}
        min={-1}
        max={1}
        defaultValue={0}
        color="#FFB020"
        displayText={panText}
        onChange={onPan}
      />

      <div
        className="font-mono"
        style={{
          fontSize: 9,
          color: "var(--accent-bright)",
          textAlign: "center",
          padding: "16px 4px",
        }}
      >
        MAIN OUT
      </div>

      <VerticalFader
        value={fader}
        color="#FFB020"
        meterLevel={meterLevel}
        defaultValue={0.8}
        onChange={onFader}
        ariaLabel="Master bus volume fader"
      />

      <div className="font-mono" style={{ fontSize: 11, fontWeight: 700, color: "var(--accent-bright)" }}>
        {dbText} dB
      </div>

      <div
        className="font-mono"
        style={{
          fontSize: 10,
          color: "var(--success)",
          minHeight: 36,
          display: "flex",
          alignItems: "center",
        }}
      >
        STEREO
      </div>
    </div>
  );
}
