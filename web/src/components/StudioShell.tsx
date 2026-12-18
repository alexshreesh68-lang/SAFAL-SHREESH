"use client";

import {
  Home,
  Image as ImageIcon,
  KeyboardMusic,
  Pause,
  Phone,
  SlidersHorizontal,
} from "lucide-react";
import { ContactView } from "@/components/ContactView";
import { GalleryView } from "@/components/GalleryView";
import { HomeView } from "@/components/HomeView";
import { MidiView } from "@/components/MidiView";
import { MixerView } from "@/components/MixerView";
import { PhotoLightbox } from "@/components/PhotoLightbox";
import { useStudio } from "@/context/StudioContext";
import { BRAND_ICON_SRC, STUDIO_CONTACT } from "@/lib/catalog";
import type { StudioTab } from "@/lib/types";

const NAV_ITEMS: Array<{
  id: StudioTab;
  label: string;
  Icon: typeof Home;
}> = [
  { id: "studio", label: "Studio", Icon: Home },
  { id: "midi", label: "MIDI", Icon: KeyboardMusic },
  { id: "mixer", label: "Mixer", Icon: SlidersHorizontal },
  { id: "gallery", label: "Gallery", Icon: ImageIcon },
  { id: "contact", label: "Contact", Icon: Phone },
];

export function StudioShell() {
  const {
    activeTab,
    navigate,
    isPlaying,
    nowPlayingTitle,
    togglePlayPause,
    toasts,
  } = useStudio();

  return (
    <div className="studio-root">
      {/* Sticky Desktop Website Navbar */}
      <header className="desktop-nav">
        <div className="desktop-nav-inner">
          <button
            type="button"
            className="brand-btn"
            onClick={() => navigate("studio")}
            aria-label={STUDIO_CONTACT.studioName}
          >
            <img
              src={BRAND_ICON_SRC}
              alt={STUDIO_CONTACT.studioName}
              className="brand-avatar"
            />
            <div>
              <div className="brand-title text-grad-hero">
                {STUDIO_CONTACT.artistName}
              </div>
              <div className="brand-sub">{STUDIO_CONTACT.studioName}</div>
            </div>
          </button>

          <nav className="nav-links" aria-label="Primary navigation">
            {NAV_ITEMS.map(({ id, label, Icon }) => (
              <button
                key={id}
                type="button"
                className={`nav-link${activeTab === id ? " active" : ""}`}
                onClick={() => navigate(id)}
              >
                <Icon size={17} />
                <span>{label}</span>
              </button>
            ))}
          </nav>

          <div className="nav-actions">
            {isPlaying && activeTab !== "mixer" && (
              <button
                type="button"
                className="mini-pill"
                onClick={togglePlayPause}
                title="Pause console playback"
              >
                <Pause size={15} />
                <span style={{ overflow: "hidden", textOverflow: "ellipsis" }}>
                  {nowPlayingTitle}
                </span>
              </button>
            )}
            <button
              type="button"
              className="btn btn-warm nav-book-cta"
              onClick={() => navigate("contact")}
            >
              Book Studio
            </button>
          </div>
        </div>
      </header>

      {/* Main Content Area */}
      <main className="studio-main">
        {activeTab === "studio" && <HomeView />}
        {activeTab === "midi" && <MidiView />}
        {activeTab === "mixer" && <MixerView />}
        {activeTab === "gallery" && <GalleryView />}
        {activeTab === "contact" && <ContactView />}
      </main>

      {/* Mobile Bottom Navigation */}
      <nav className="mobile-nav" aria-label="Mobile navigation">
        <div className="mobile-nav-grid">
          {NAV_ITEMS.map(({ id, label, Icon }) => (
            <button
              key={id}
              type="button"
              className={`mobile-nav-btn${activeTab === id ? " active" : ""}`}
              onClick={() => navigate(id)}
            >
              <Icon size={20} />
              <span>{label}</span>
            </button>
          ))}
        </div>
      </nav>

      {/* Fullscreen Photo Lightbox */}
      <PhotoLightbox />

      {/* Toast Notifications */}
      <div className="toast-stack" role="status" aria-live="polite">
        {toasts.map((toast) => (
          <div key={toast.id} className="toast-item">
            {toast.text}
          </div>
        ))}
      </div>
    </div>
  );
}
