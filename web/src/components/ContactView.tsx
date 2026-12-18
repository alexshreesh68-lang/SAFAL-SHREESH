"use client";

import { useState } from "react";
import {
  AlertCircle,
  ArrowUpRight,
  Copy,
  ExternalLink,
  Mail,
  MapPin,
  MessageCircle,
  Pencil,
  Phone,
  Send,
  SlidersHorizontal,
  X,
} from "lucide-react";
import { useStudio } from "@/context/StudioContext";
import {
  SOCIAL_PLATFORMS,
  STUDIO_CONTACT,
  STUDIO_GROOVES,
  STUDIO_SERVICES,
  isSafeHttpUrl,
  resolveSocialUrl,
} from "@/lib/catalog";
import type { SocialPlatformKey } from "@/lib/types";

export function ContactView() {
  const {
    socialLinks,
    saveSocialLinks,
    booking,
    updateBooking,
    validateBooking,
    buildBookingMessage,
    grooveId,
    bpm,
    copyText,
    navigate,
  } = useStudio();

  const [socialModalOpen, setSocialModalOpen] = useState(false);
  const [draftSocial, setDraftSocial] = useState<Record<SocialPlatformKey, string>>(socialLinks);

  const openSocialEditor = () => {
    setDraftSocial({ ...socialLinks });
    setSocialModalOpen(true);
  };

  const handleSaveSocials = (e: React.FormEvent) => {
    e.preventDefault();
    saveSocialLinks(draftSocial);
    setSocialModalOpen(false);
  };

  const mapsUrl = `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(
    STUDIO_CONTACT.location
  )}`;
  const whatsappDirectUrl = `https://wa.me/${STUDIO_CONTACT.phoneWhatsApp}`;
  const activeGroove = STUDIO_GROOVES.find((g) => g.id === grooveId) ?? STUDIO_GROOVES[0];

  const handleSendEmail = () => {
    if (!validateBooking()) return;
    const subject = `Booking: ${booking.selectedServiceTitle} - ${booking.name.trim()}`;
    const body = buildBookingMessage();
    window.location.href = `mailto:${STUDIO_CONTACT.email}?subject=${encodeURIComponent(
      subject
    )}&body=${encodeURIComponent(body)}`;
  };

  const handleSendWhatsApp = () => {
    if (!validateBooking()) return;
    const body = buildBookingMessage();
    window.open(
      `https://wa.me/${STUDIO_CONTACT.phoneWhatsApp}?text=${encodeURIComponent(body)}`,
      "_blank",
      "noopener,noreferrer"
    );
  };

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 26 }}>
      <div className="section-header">
        <div>
          <div className="section-kicker" style={{ color: "var(--primary)" }}>
            DIRECT CONNECTION
          </div>
          <h1 className="section-title text-grad-hero">Contact &amp; Booking</h1>
          <p className="section-subtitle">
            Reach out directly for vocal sessions, full production, mixing,
            mastering, or collaborations at Alex Music Studio.
          </p>
        </div>
      </div>

      {/* 4 Direct Contact Cards */}
      <div className="grid-4">
        <div className="glass-card glass-card-pad" style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <span className="pill-badge" style={{ color: "var(--primary-bright)" }}>
              <Phone size={12} /> Call Studio
            </span>
            <button
              type="button"
              className="btn-icon"
              onClick={() => copyText(STUDIO_CONTACT.phoneRaw)}
              aria-label="Copy phone number"
            >
              <Copy size={16} />
            </button>
          </div>
          <div className="font-mono" style={{ fontSize: "1.1rem", fontWeight: 700 }}>
            {STUDIO_CONTACT.phoneRaw}
          </div>
          <a href={`tel:${STUDIO_CONTACT.phoneE164}`} className="btn btn-outline" style={{ width: "100%" }}>
            Call {STUDIO_CONTACT.phoneDisplay}
          </a>
        </div>

        <div className="glass-card glass-card-pad" style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <span className="pill-badge" style={{ color: "var(--accent-bright)" }}>
              <Mail size={12} /> Email
            </span>
            <button
              type="button"
              className="btn-icon"
              onClick={() => copyText(STUDIO_CONTACT.email)}
              aria-label="Copy email address"
            >
              <Copy size={16} />
            </button>
          </div>
          <div
            className="font-mono"
            style={{
              fontSize: "0.86rem",
              fontWeight: 700,
              wordBreak: "break-all",
            }}
          >
            {STUDIO_CONTACT.email}
          </div>
          <a href={`mailto:${STUDIO_CONTACT.email}`} className="btn btn-outline" style={{ width: "100%" }}>
            Write Email
          </a>
        </div>

        <div className="glass-card glass-card-pad" style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <span className="pill-badge" style={{ color: "var(--whatsapp)" }}>
              <MessageCircle size={12} /> WhatsApp
            </span>
            <button
              type="button"
              className="btn-icon"
              onClick={() => copyText(STUDIO_CONTACT.phoneDisplay)}
              aria-label="Copy WhatsApp number"
            >
              <Copy size={16} />
            </button>
          </div>
          <div className="font-mono" style={{ fontSize: "1.02rem", fontWeight: 700 }}>
            {STUDIO_CONTACT.phoneDisplay}
          </div>
          <a
            href={whatsappDirectUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="btn"
            style={{
              width: "100%",
              background: "rgba(37, 211, 102, 0.16)",
              border: "1px solid rgba(37, 211, 102, 0.6)",
              color: "#fff",
            }}
          >
            <span>Chat Now</span>
            <ExternalLink size={15} />
          </a>
        </div>

        <div className="glass-card glass-card-pad" style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <span className="pill-badge" style={{ color: "var(--secondary-soft)" }}>
              <MapPin size={12} /> Location
            </span>
            <button
              type="button"
              className="btn-icon"
              onClick={() => copyText(STUDIO_CONTACT.location)}
              aria-label="Copy studio address"
            >
              <Copy size={16} />
            </button>
          </div>
          <div style={{ fontSize: "0.94rem", fontWeight: 700 }}>
            {STUDIO_CONTACT.location}
          </div>
          <a
            href={mapsUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="btn btn-outline"
            style={{ width: "100%" }}
          >
            <span>Get Directions</span>
            <ExternalLink size={15} />
          </a>
        </div>
      </div>

      {/* Social Media + Booking Form */}
      <div className="grid-2" style={{ alignItems: "start" }}>
        {/* Left: Social Links + Mixer Quick Card */}
        <div style={{ display: "flex", flexDirection: "column", gap: 18 }}>
          <div className="glass-card glass-card-pad" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
              <div>
                <div className="section-kicker" style={{ color: "var(--accent)", marginBottom: 2 }}>
                  SOCIAL MEDIA
                </div>
                <h2 className="font-display text-grad-title" style={{ margin: 0, fontSize: "1.15rem" }}>
                  Connect Online
                </h2>
              </div>
              <button type="button" className="btn btn-outline" onClick={openSocialEditor}>
                <Pencil size={15} />
                <span>Edit Links</span>
              </button>
            </div>

            <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
              {SOCIAL_PLATFORMS.map((platform) => {
                const raw = socialLinks[platform.key] ?? "";
                const resolved = resolveSocialUrl(platform, raw);
                const connected = Boolean(resolved && isSafeHttpUrl(resolved));

                return connected ? (
                  <a
                    key={platform.key}
                    href={resolved}
                    target="_blank"
                    rel="noopener noreferrer"
                    style={{
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "space-between",
                      gap: 12,
                      padding: "12px 14px",
                      borderRadius: 12,
                      background: "var(--console-well)",
                      border: `1px solid ${platform.color}66`,
                    }}
                  >
                    <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                      <span
                        style={{
                          width: 10,
                          height: 10,
                          borderRadius: "50%",
                          background: platform.color,
                          boxShadow: `0 0 10px ${platform.color}`,
                        }}
                      />
                      <div>
                        <div style={{ fontWeight: 700, fontSize: "0.94rem" }}>
                          {platform.displayName}
                        </div>
                        <div style={{ fontSize: "0.76rem", color: "var(--success)" }}>
                          {raw.trim() || "Connected"}
                        </div>
                      </div>
                    </div>
                    <ExternalLink size={16} color={platform.color} />
                  </a>
                ) : (
                  <button
                    key={platform.key}
                    type="button"
                    onClick={openSocialEditor}
                    style={{
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "space-between",
                      gap: 12,
                      padding: "12px 14px",
                      borderRadius: 12,
                      background: "var(--console-well)",
                      border: "1px solid var(--border)",
                      textAlign: "left",
                    }}
                  >
                    <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                      <span
                        style={{
                          width: 10,
                          height: 10,
                          borderRadius: "50%",
                          background: platform.color,
                          opacity: 0.55,
                        }}
                      />
                      <div>
                        <div style={{ fontWeight: 700, fontSize: "0.94rem" }}>
                          {platform.displayName}
                        </div>
                        <div style={{ fontSize: "0.76rem", color: "var(--muted-foreground)" }}>
                          Click to add link
                        </div>
                      </div>
                    </div>
                    <Pencil size={15} color="var(--muted-foreground)" />
                  </button>
                );
              })}
            </div>
          </div>

          <div
            className="glass-card glass-card-pad"
            style={{
              borderColor: "rgba(0, 229, 255, 0.3)",
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              gap: 16,
              flexWrap: "wrap",
            }}
          >
            <div>
              <div style={{ display: "inline-flex", alignItems: "center", gap: 8, color: "var(--primary-bright)", fontWeight: 700 }}>
                <SlidersHorizontal size={18} />
                <span>Test Our Live Mixing Console</span>
              </div>
              <p style={{ margin: "6px 0 0", fontSize: "0.85rem", color: "var(--foreground-secondary)" }}>
                Dial in faders, 5-band EQ, reverb, delay, or load your own track before booking.
              </p>
            </div>
            <button type="button" className="btn btn-primary" onClick={() => navigate("mixer")}>
              <span>Open Console</span>
              <ArrowUpRight size={16} />
            </button>
          </div>
        </div>

        {/* Right: Validated Booking Form */}
        <div className="glass-card glass-card-pad" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          <div>
            <div className="section-kicker" style={{ color: "var(--secondary-accent)", marginBottom: 2 }}>
              SESSION INQUIRY
            </div>
            <h2 className="font-display text-grad-warm" style={{ margin: 0, fontSize: "1.18rem" }}>
              Book Your Studio Time
            </h2>
          </div>

          <div>
            <div className="field-label">Select Service</div>
            <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
              {STUDIO_SERVICES.map((svc) => (
                <button
                  key={svc.id}
                  type="button"
                  className={`chip${booking.selectedServiceTitle === svc.title ? " active-amber" : ""}`}
                  onClick={() => updateBooking({ selectedServiceTitle: svc.title })}
                >
                  {svc.title}
                </button>
              ))}
            </div>
          </div>

          <div>
            <label className="field-label" htmlFor="booking-name">
              Your Name *
            </label>
            <input
              id="booking-name"
              type="text"
              className="studio-input"
              placeholder="Enter your name or artist name"
              value={booking.name}
              onChange={(e) => updateBooking({ name: e.target.value, nameError: null })}
            />
            {booking.nameError && (
              <div className="field-error">
                <AlertCircle size={14} /> {booking.nameError}
              </div>
            )}
          </div>

          <div>
            <label className="field-label" htmlFor="booking-contact">
              Your Phone or Email
            </label>
            <input
              id="booking-contact"
              type="text"
              className="studio-input"
              placeholder="Optional contact for reply"
              value={booking.contact}
              onChange={(e) => updateBooking({ contact: e.target.value })}
            />
          </div>

          <div>
            <label className="field-label" htmlFor="booking-message">
              Project Details *
            </label>
            <textarea
              id="booking-message"
              className="studio-textarea"
              placeholder="Share your song genre, preferred date, or reference vibe..."
              value={booking.message}
              onChange={(e) => updateBooking({ message: e.target.value, messageError: null })}
            />
            {booking.messageError && (
              <div className="field-error">
                <AlertCircle size={14} /> {booking.messageError}
              </div>
            )}
          </div>

          <label
            style={{
              display: "flex",
              alignItems: "center",
              gap: 10,
              cursor: "pointer",
              padding: "10px 12px",
              borderRadius: 12,
              background: "var(--console-well)",
              border: "1px solid var(--border)",
              fontSize: "0.86rem",
            }}
          >
            <input
              type="checkbox"
              checked={booking.includeVibe}
              onChange={(e) => updateBooking({ includeVibe: e.target.checked })}
              style={{ width: 18, height: 18, accentColor: "#00E5FF" }}
            />
            <span>
              Attach active mixer groove &amp; BPM (
              <strong style={{ color: "var(--primary-bright)" }}>
                {activeGroove.title} · {bpm} BPM
              </strong>
              )
            </span>
          </label>

          <div className="grid-2" style={{ gap: 10, marginTop: 4 }}>
            <button type="button" className="btn btn-primary" onClick={handleSendEmail}>
              <Send size={16} />
              <span>Send Email</span>
            </button>
            <button
              type="button"
              className="btn"
              onClick={handleSendWhatsApp}
              style={{
                background: "linear-gradient(90deg, #25D366, #16A34A)",
                color: "#041109",
                fontWeight: 700,
              }}
            >
              <MessageCircle size={16} />
              <span>Send WhatsApp</span>
            </button>
          </div>
        </div>
      </div>

      {/* Social Links Editor Modal */}
      {socialModalOpen && (
        <div
          className="modal-backdrop"
          role="dialog"
          aria-modal="true"
          aria-labelledby="social-editor-title"
          onClick={() => setSocialModalOpen(false)}
        >
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: 12, marginBottom: 16 }}>
              <div>
                <h3 id="social-editor-title" className="font-display text-grad-hero" style={{ margin: 0, fontSize: "1.2rem" }}>
                  Manage Social Links
                </h3>
                <p style={{ margin: "6px 0 0", fontSize: "0.84rem", color: "var(--foreground-secondary)" }}>
                  Paste your handle or full https:// profile URL so visitors can
                  jump straight to your real channels.
                </p>
              </div>
              <button
                type="button"
                className="btn-icon"
                onClick={() => setSocialModalOpen(false)}
                aria-label="Close modal"
              >
                <X size={18} />
              </button>
            </div>

            <form onSubmit={handleSaveSocials} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
              {SOCIAL_PLATFORMS.map((platform) => (
                <div key={platform.key}>
                  <label className="field-label" htmlFor={`social-${platform.key}`} style={{ color: platform.color }}>
                    {platform.displayName}
                  </label>
                  <input
                    id={`social-${platform.key}`}
                    type="text"
                    className="studio-input"
                    placeholder={
                      platform.key === "whatsapp"
                        ? STUDIO_CONTACT.phoneDisplay
                        : `${platform.handlePrefix}alexshreesh or https://...`
                    }
                    value={draftSocial[platform.key] ?? ""}
                    onChange={(e) =>
                      setDraftSocial((prev) => ({
                        ...prev,
                        [platform.key]: e.target.value,
                      }))
                    }
                  />
                </div>
              ))}
              <button type="submit" className="btn btn-primary" style={{ width: "100%", marginTop: 6 }}>
                Save Links
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
