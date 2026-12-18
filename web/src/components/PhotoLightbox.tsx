"use client";

import { useCallback, useEffect } from "react";
import { ChevronLeft, ChevronRight, Layers, X } from "lucide-react";
import { StudioPhotoFrame } from "@/components/StudioPhotoFrame";
import { useStudio } from "@/context/StudioContext";
import { STUDIO_PHOTOS } from "@/lib/catalog";

export function PhotoLightbox() {
  const {
    lightboxPhotoId,
    setLightboxPhotoId,
    unifiedStudioStage,
    setUnifiedStudioStage,
  } = useStudio();

  const index = lightboxPhotoId
    ? STUDIO_PHOTOS.findIndex((p) => p.id === lightboxPhotoId)
    : -1;
  const photo = index >= 0 ? STUDIO_PHOTOS[index] : null;

  const goPrev = useCallback(() => {
    if (index < 0) return;
    const prevIdx = (index - 1 + STUDIO_PHOTOS.length) % STUDIO_PHOTOS.length;
    setLightboxPhotoId(STUDIO_PHOTOS[prevIdx].id);
  }, [index, setLightboxPhotoId]);

  const goNext = useCallback(() => {
    if (index < 0) return;
    const nextIdx = (index + 1) % STUDIO_PHOTOS.length;
    setLightboxPhotoId(STUDIO_PHOTOS[nextIdx].id);
  }, [index, setLightboxPhotoId]);

  useEffect(() => {
    if (!photo) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setLightboxPhotoId(null);
      else if (e.key === "ArrowLeft") goPrev();
      else if (e.key === "ArrowRight") goNext();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [goNext, goPrev, photo, setLightboxPhotoId]);

  if (!photo) return null;

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label={photo.title}
      onClick={() => setLightboxPhotoId(null)}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        style={{
          width: "100%",
          maxWidth: 900,
          display: "flex",
          flexDirection: "column",
          gap: 12,
        }}
      >
        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            gap: 12,
          }}
        >
          <div>
            <div style={{ fontWeight: 700, fontSize: "1.1rem" }}>
              {photo.title}
            </div>
            <div style={{ fontSize: "0.82rem", color: "var(--foreground-secondary)" }}>
              {photo.subtitle} · {index + 1} / {STUDIO_PHOTOS.length}
            </div>
          </div>
          <div style={{ display: "flex", gap: 8 }}>
            <button
              type="button"
              className={`chip${unifiedStudioStage ? " active-cyan" : ""}`}
              onClick={() => setUnifiedStudioStage(!unifiedStudioStage)}
            >
              <Layers size={15} />
              <span>{unifiedStudioStage ? "STUDIO STAGE" : "ORIGINAL"}</span>
            </button>
            <button
              type="button"
              className="btn-icon"
              onClick={() => setLightboxPhotoId(null)}
              aria-label="Close photo viewer"
            >
              <X size={20} />
            </button>
          </div>
        </div>

        <div
          style={{
            position: "relative",
            borderRadius: 18,
            overflow: "hidden",
            border: "1px solid var(--border)",
            height: "min(72vh, 660px)",
            background: "var(--console-well)",
          }}
        >
          <StudioPhotoFrame
            photo={photo}
            unifiedStage={unifiedStudioStage}
            objectFit="contain"
            className="lightbox-frame"
          />
          <button
            type="button"
            className="btn-icon"
            onClick={goPrev}
            aria-label="Previous photo"
            style={{
              position: "absolute",
              left: 14,
              top: "50%",
              transform: "translateY(-50%)",
              zIndex: 5,
            }}
          >
            <ChevronLeft size={22} />
          </button>
          <button
            type="button"
            className="btn-icon"
            onClick={goNext}
            aria-label="Next photo"
            style={{
              position: "absolute",
              right: 14,
              top: "50%",
              transform: "translateY(-50%)",
              zIndex: 5,
            }}
          >
            <ChevronRight size={22} />
          </button>
        </div>
      </div>
    </div>
  );
}
