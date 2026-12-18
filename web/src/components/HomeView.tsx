"use client";

import {
  ArrowUpRight,
  Guitar,
  Headphones,
  KeyboardMusic,
  Mail,
  MapPin,
  Mic,
  Phone,
  SlidersHorizontal,
  Sparkles,
} from "lucide-react";
import { StudioPhotoFrame } from "@/components/StudioPhotoFrame";
import { YouTubeSection } from "@/components/YouTubeSection";
import { useStudio } from "@/context/StudioContext";
import {
  STUDIO_CONTACT,
  STUDIO_PHOTOS,
  STUDIO_SERVICES,
  STUDIO_ZONES,
  zoneAccent,
} from "@/lib/catalog";

export function HomeView() {
  const {
    navigate,
    selectedZoneId,
    setSelectedZoneId,
    setLightboxPhotoId,
    prefillBookingForService,
  } = useStudio();

  const heroPhoto = STUDIO_PHOTOS[0]; // Live Vocal Session cutout
  const aboutPhoto = STUDIO_PHOTOS[1]; // Acoustic Spotlight
  const activeZone =
    STUDIO_ZONES.find((z) => z.id === selectedZoneId) ?? STUDIO_ZONES[0];
  const mapsUrl = `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(
    STUDIO_CONTACT.location
  )}`;

  return (
    <div className="home-stack">
      {/* Desktop / Responsive Hero Banner */}
      <section className="hero-card" aria-label="Artist Presentation">
        <div className="hero-copy">
          <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
            <span className="pill-badge" style={{ color: "var(--primary-bright)" }}>
              <Sparkles size={12} />
              OFFICIAL STUDIO PRESENTATION
            </span>
            <span className="pill-badge" style={{ color: "var(--accent-bright)" }}>
              <MapPin size={12} />
              {STUDIO_CONTACT.locationShort}
            </span>
          </div>

          <div>
            <h1 className="hero-title text-grad-hero">
              {STUDIO_CONTACT.artistName}
            </h1>
            <p className="hero-aka">{STUDIO_CONTACT.studioAka}</p>
          </div>

          <p className="hero-tagline">{STUDIO_CONTACT.tagline}</p>

          <div className="hero-ctas">
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => navigate("mixer")}
            >
              <SlidersHorizontal size={18} />
              <span>Launch Mixer</span>
            </button>
            <button
              type="button"
              className="btn btn-outline"
              onClick={() => navigate("midi")}
            >
              <KeyboardMusic size={18} />
              <span>MIDI Studio</span>
            </button>
            <button
              type="button"
              className="btn btn-warm"
              onClick={() => navigate("contact")}
            >
              <span>Book Studio</span>
              <ArrowUpRight size={17} />
            </button>
          </div>

          <div className="hero-stats">
            <div className="stat-tile">
              <div className="stat-val">44.1 kHz</div>
              <div className="stat-lbl">LIVE DSP ENGINE</div>
            </div>
            <div className="stat-tile">
              <div className="stat-val" style={{ color: "var(--accent-bright)" }}>
                6-CH PRO
              </div>
              <div className="stat-lbl">STEM CONSOLE</div>
            </div>
            <div className="stat-tile">
              <div className="stat-val" style={{ color: "var(--secondary-soft)" }}>
                KTM · NP
              </div>
              <div className="stat-lbl">NEW BANESHWOR</div>
            </div>
          </div>
        </div>

        <div className="hero-visual">
          <StudioPhotoFrame
            photo={heroPhoto}
            unifiedStage={true}
            className="hero-visual"
          />
        </div>
      </section>

      {/* 3-Song YouTube Showcase */}
      <YouTubeSection />

      {/* Interactive Studio Tools Spotlight */}
      <section className="grid-2" aria-label="Interactive Studio Tools">
        <div
          className="glass-card glass-card-pad"
          style={{
            borderColor: "rgba(0, 229, 255, 0.35)",
            display: "flex",
            flexDirection: "column",
            justifyContent: "space-between",
            gap: 16,
          }}
        >
          <div>
            <div
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: 8,
                color: "var(--primary-bright)",
                marginBottom: 10,
              }}
            >
              <KeyboardMusic size={22} />
              <Guitar size={22} />
              <span className="section-kicker" style={{ margin: 0 }}>
                LIVE INSTRUMENT LAB
              </span>
            </div>
            <h3
              className="font-display text-grad-title"
              style={{ margin: 0, fontSize: "1.3rem" }}
            >
              Guitar &amp; Piano MIDI Studio
            </h3>
            <p
              style={{
                margin: "8px 0 0",
                color: "var(--foreground-secondary)",
                fontSize: "0.92rem",
                lineHeight: 1.5,
              }}
            >
              Play polyphonic piano chords (Grand, Rhodes, Future Synth) and
              strum the vibrating 6-string guitar fretboard with mouse, touch,
              computer keyboard, or a USB/Bluetooth MIDI controller.
            </p>
          </div>
          <div>
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => navigate("midi")}
            >
              <span>Open MIDI Lab</span>
              <ArrowUpRight size={16} />
            </button>
          </div>
        </div>

        <div
          className="glass-card glass-card-pad"
          style={{
            borderColor: "rgba(255, 176, 32, 0.35)",
            display: "flex",
            flexDirection: "column",
            justifyContent: "space-between",
            gap: 16,
          }}
        >
          <div>
            <div
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: 8,
                color: "var(--accent-bright)",
                marginBottom: 10,
              }}
            >
              <SlidersHorizontal size={22} />
              <Headphones size={22} />
              <span className="section-kicker" style={{ margin: 0 }}>
                PRO AUDIO CONSOLE
              </span>
            </div>
            <h3
              className="font-display text-grad-warm"
              style={{ margin: 0, fontSize: "1.3rem" }}
            >
              6-Channel Mixing &amp; Mastering Desk
            </h3>
            <p
              style={{
                margin: "8px 0 0",
                color: "var(--foreground-secondary)",
                fontSize: "0.92rem",
                lineHeight: 1.5,
              }}
            >
              Sculpt 3 live-synthesized grooves or import your own MP3/WAV track
              with real-time faders, pan, 3-band channel EQ, 5-band master EQ,
              reverb, delay, warmth, limiter, and live VU/spectrum meters.
            </p>
          </div>
          <div>
            <button
              type="button"
              className="btn btn-warm"
              onClick={() => navigate("mixer")}
            >
              <span>Launch Console</span>
              <ArrowUpRight size={16} />
            </button>
          </div>
        </div>
      </section>

      {/* About & Studio Setup */}
      <section className="grid-2" aria-label="About and Studio Setup">
        <div
          className="glass-card"
          style={{ display: "flex", flexDirection: "column" }}
        >
          <div style={{ height: 240, position: "relative" }}>
            <StudioPhotoFrame
              photo={aboutPhoto}
              unifiedStage={true}
              className="h-full"
            />
          </div>
          <div className="glass-card-pad" style={{ flex: 1 }}>
            <div className="section-kicker" style={{ color: "var(--primary)" }}>
              ABOUT THE ARTIST
            </div>
            <h2 className="section-title text-grad-title">
              Where Emotion Meets Precision
            </h2>
            <p
              style={{
                margin: "12px 0 18px",
                color: "var(--foreground-secondary)",
                lineHeight: 1.65,
                fontSize: "0.95rem",
              }}
            >
              Alex Shreesh is a singer, music producer, and audio engineer based
              in New Baneshwor, Kathmandu. At Alex Music Studio, every vocal
              take, beat arrangement, and final master blends raw musical soul
              with clean, futuristic studio architecture — built for artists
              ready to sound unmistakable on every speaker.
            </p>
            <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
              <span className="pill-badge" style={{ color: "var(--primary-bright)" }}>
                <Mic size={12} /> Vocalist
              </span>
              <span className="pill-badge" style={{ color: "var(--accent-bright)" }}>
                <KeyboardMusic size={12} /> Producer
              </span>
              <span className="pill-badge" style={{ color: "var(--secondary-soft)" }}>
                <SlidersHorizontal size={12} /> Mix Engineer
              </span>
            </div>
          </div>
        </div>

        <div className="glass-card glass-card-pad" style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <div>
            <div className="section-kicker" style={{ color: "var(--accent)" }}>
              REAL STUDIO SETUP
            </div>
            <h2 className="section-title text-grad-warm">
              Acoustic &amp; Signal Architecture
            </h2>
          </div>

          <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
            {STUDIO_ZONES.map((zone) => {
              const active = zone.id === activeZone.id;
              return (
                <button
                  key={zone.id}
                  type="button"
                  className={`chip${active ? " active-amber" : ""}`}
                  onClick={() => setSelectedZoneId(zone.id)}
                >
                  {zone.tabLabel}
                </button>
              );
            })}
          </div>

          <div
            style={{
              borderRadius: 14,
              overflow: "hidden",
              aspectRatio: "16 / 9",
              border: "1px solid var(--border)",
            }}
          >
            <img
              src={activeZone.imageSrc}
              alt={activeZone.title}
              style={{ width: "100%", height: "100%", objectFit: "cover" }}
            />
          </div>

          <div>
            <h3 style={{ margin: 0, fontSize: "1.1rem", fontWeight: 700 }}>
              {activeZone.title}
            </h3>
            <p
              style={{
                margin: "6px 0 12px",
                color: "var(--foreground-secondary)",
                fontSize: "0.9rem",
                lineHeight: 1.55,
              }}
            >
              {activeZone.description}
            </p>
            <div className="grid-2" style={{ gap: 10 }}>
              {activeZone.specs.map((spec) => (
                <div
                  key={spec.label}
                  style={{
                    background: "var(--console-well)",
                    border: "1px solid var(--border)",
                    borderRadius: 10,
                    padding: "9px 12px",
                  }}
                >
                  <div
                    className="font-mono"
                    style={{
                      fontSize: "0.66rem",
                      letterSpacing: "0.1em",
                      color: zoneAccent(activeZone.accentIndex),
                    }}
                  >
                    {spec.label}
                  </div>
                  <div style={{ fontSize: "0.84rem", fontWeight: 600, marginTop: 2 }}>
                    {spec.value}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Visual Showcase Lookbook Preview (4 columns on desktop) */}
      <section aria-label="Visual Showcase">
        <div className="section-header" style={{ marginBottom: 18 }}>
          <div>
            <div className="section-kicker" style={{ color: "var(--secondary-accent)" }}>
              UNIFIED STUDIO STAGE
            </div>
            <h2 className="section-title text-grad-title">Visual Showcase</h2>
          </div>
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => navigate("gallery")}
          >
            <span>View All 8 Photos</span>
            <ArrowUpRight size={16} />
          </button>
        </div>

        <div className="grid-4">
          {STUDIO_PHOTOS.slice(0, 4).map((photo) => (
            <button
              key={photo.id}
              type="button"
              className="gallery-card"
              onClick={() => setLightboxPhotoId(photo.id)}
              style={{ textAlign: "left" }}
            >
              <StudioPhotoFrame
                photo={photo}
                unifiedStage={true}
                aspectRatio="3 / 4"
              />
              <div style={{ padding: "12px 14px" }}>
                <div style={{ fontWeight: 700, fontSize: "0.94rem" }}>
                  {photo.title}
                </div>
                <div
                  style={{
                    fontSize: "0.78rem",
                    color: "var(--foreground-secondary)",
                    marginTop: 2,
                  }}
                >
                  {photo.subtitle}
                </div>
              </div>
            </button>
          ))}
        </div>
      </section>

      {/* Services Grid */}
      <section aria-label="Studio Services">
        <div className="section-header" style={{ marginBottom: 18 }}>
          <div>
            <div className="section-kicker" style={{ color: "var(--primary)" }}>
              STUDIO SERVICES
            </div>
            <h2 className="section-title text-grad-hero">
              Built For Your Next Release
            </h2>
            <p className="section-subtitle">
              Select a service to start a studio booking inquiry directly with
              Alex Music Studio.
            </p>
          </div>
        </div>

        <div className="grid-2">
          {STUDIO_SERVICES.map((service) => {
            const accent = zoneAccent(service.accentIndex);
            return (
              <div
                key={service.id}
                className="glass-card glass-card-pad"
                style={{
                  display: "flex",
                  flexDirection: "column",
                  justifyContent: "space-between",
                  gap: 14,
                }}
              >
                <div>
                  <div
                    style={{
                      display: "flex",
                      justifyContent: "space-between",
                      alignItems: "center",
                      gap: 10,
                    }}
                  >
                    <h3 style={{ margin: 0, fontSize: "1.15rem", fontWeight: 700 }}>
                      {service.title}
                    </h3>
                    <span className="pill-badge" style={{ color: accent }}>
                      {service.tag}
                    </span>
                  </div>
                  <p
                    style={{
                      margin: "8px 0 12px",
                      color: "var(--foreground-secondary)",
                      fontSize: "0.92rem",
                      lineHeight: 1.55,
                    }}
                  >
                    {service.description}
                  </p>
                  <div style={{ display: "flex", flexWrap: "wrap", gap: 6 }}>
                    {service.deliverables.map((item) => (
                      <span
                        key={item}
                        className="font-mono"
                        style={{
                          fontSize: "0.72rem",
                          padding: "4px 9px",
                          borderRadius: 8,
                          background: "var(--console-well)",
                          border: "1px solid var(--border)",
                          color: "var(--foreground-secondary)",
                        }}
                      >
                        {item}
                      </span>
                    ))}
                  </div>
                </div>
                <div>
                  <button
                    type="button"
                    className="btn btn-outline"
                    onClick={() => prefillBookingForService(service.title)}
                  >
                    <span>Inquire</span>
                    <ArrowUpRight size={16} />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      </section>

      {/* 3-Column Desktop Website Footer */}
      <footer className="studio-footer">
        <div className="grid-3" style={{ gap: 24 }}>
          <div>
            <div className="font-display text-grad-hero" style={{ fontSize: "1.1rem", fontWeight: 800 }}>
              {STUDIO_CONTACT.artistName}
            </div>
            <div
              className="font-mono"
              style={{ fontSize: "0.72rem", color: "var(--accent-bright)", marginTop: 4 }}
            >
              {STUDIO_CONTACT.studioAka}
            </div>
            <p
              style={{
                margin: "10px 0 0",
                fontSize: "0.86rem",
                color: "var(--foreground-secondary)",
                lineHeight: 1.5,
              }}
            >
              Crafted at Alex Music Studio · New Baneshwor, Kathmandu.
            </p>
          </div>

          <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
            <div className="font-display" style={{ fontSize: "0.78rem", color: "var(--primary-bright)" }}>
              DIRECT CONTACT
            </div>
            <a
              href={`tel:${STUDIO_CONTACT.phoneE164}`}
              style={{ display: "inline-flex", alignItems: "center", gap: 8, fontSize: "0.9rem" }}
            >
              <Phone size={15} /> {STUDIO_CONTACT.phoneRaw} ({STUDIO_CONTACT.phoneDisplay})
            </a>
            <a
              href={`mailto:${STUDIO_CONTACT.email}`}
              style={{ display: "inline-flex", alignItems: "center", gap: 8, fontSize: "0.9rem" }}
            >
              <Mail size={15} /> {STUDIO_CONTACT.email}
            </a>
            <a
              href={mapsUrl}
              target="_blank"
              rel="noopener noreferrer"
              style={{ display: "inline-flex", alignItems: "center", gap: 8, fontSize: "0.9rem" }}
            >
              <MapPin size={15} /> {STUDIO_CONTACT.location}
            </a>
          </div>

          <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
            <div className="font-display" style={{ fontSize: "0.78rem", color: "var(--accent-bright)" }}>
              EXPLORE STUDIO
            </div>
            <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
              <button type="button" className="chip" onClick={() => navigate("midi")}>
                MIDI Studio
              </button>
              <button type="button" className="chip" onClick={() => navigate("mixer")}>
                Pro Mixer
              </button>
              <button type="button" className="chip" onClick={() => navigate("gallery")}>
                Gallery
              </button>
              <button type="button" className="chip" onClick={() => navigate("contact")}>
                Book Now
              </button>
            </div>
            <div className="font-mono" style={{ fontSize: "0.72rem", color: "var(--muted-foreground)", marginTop: 4 }}>
              {STUDIO_CONTACT.coordinates}
            </div>
          </div>
        </div>
      </footer>
    </div>
  );
}
