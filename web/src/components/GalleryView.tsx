"use client";

import { Layers } from "lucide-react";
import { StudioPhotoFrame } from "@/components/StudioPhotoFrame";
import { useStudio } from "@/context/StudioContext";
import { STUDIO_PHOTOS } from "@/lib/catalog";
import type { PhotoCategory } from "@/lib/types";

const CATEGORIES: Array<{ id: PhotoCategory; label: string }> = [
  { id: "ALL", label: "All" },
  { id: "STUDIO", label: "Studio" },
  { id: "PORTRAIT", label: "Portrait" },
  { id: "STYLE", label: "Style" },
  { id: "ART", label: "Art" },
];

export function GalleryView() {
  const {
    photoCategory,
    setPhotoCategory,
    unifiedStudioStage,
    setUnifiedStudioStage,
    setLightboxPhotoId,
  } = useStudio();

  const filtered =
    photoCategory === "ALL"
      ? STUDIO_PHOTOS
      : STUDIO_PHOTOS.filter((p) => p.category === photoCategory);

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 22 }}>
      <div className="section-header">
        <div>
          <div className="section-kicker" style={{ color: "var(--secondary-accent)" }}>
            ARTIST PORTFOLIO
          </div>
          <h1 className="section-title text-grad-title">Studio Gallery</h1>
          <p className="section-subtitle">
            Every frame graded onto the unified Alex Music Studio acoustic
            stage. Switch anytime to compare with the original photos.
          </p>
        </div>

        <button
          type="button"
          className={`btn ${unifiedStudioStage ? "btn-primary" : "btn-outline"}`}
          onClick={() => setUnifiedStudioStage(!unifiedStudioStage)}
        >
          <Layers size={17} />
          <span>{unifiedStudioStage ? "Same Studio BG" : "Original"}</span>
        </button>
      </div>

      <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
        {CATEGORIES.map((cat) => (
          <button
            key={cat.id}
            type="button"
            className={`chip${photoCategory === cat.id ? " active-cyan" : ""}`}
            onClick={() => setPhotoCategory(cat.id)}
          >
            {cat.label}
          </button>
        ))}
      </div>

      <div className="grid-4">
        {filtered.map((photo) => (
          <button
            key={photo.id}
            type="button"
            className="gallery-card"
            onClick={() => setLightboxPhotoId(photo.id)}
            style={{ textAlign: "left" }}
          >
            <StudioPhotoFrame
              photo={photo}
              unifiedStage={unifiedStudioStage}
              aspectRatio="3 / 4"
            />
            <div style={{ padding: "12px 14px" }}>
              <div
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "center",
                  gap: 8,
                }}
              >
                <span style={{ fontWeight: 700, fontSize: "0.95rem" }}>
                  {photo.title}
                </span>
                <span
                  className="font-mono"
                  style={{ fontSize: "0.66rem", color: "var(--primary-bright)" }}
                >
                  {photo.category}
                </span>
              </div>
              <div
                style={{
                  fontSize: "0.78rem",
                  color: "var(--foreground-secondary)",
                  marginTop: 3,
                }}
              >
                {photo.subtitle}
              </div>
            </div>
          </button>
        ))}
      </div>
    </div>
  );
}
