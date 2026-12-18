"use client";

import { STAGE_BACKDROP_SRC } from "@/lib/catalog";
import type { StudioPhoto } from "@/lib/types";

interface StudioPhotoFrameProps {
  photo: StudioPhoto;
  unifiedStage: boolean;
  aspectRatio?: string;
  className?: string;
  objectFit?: "cover" | "contain";
}

export function StudioPhotoFrame({
  photo,
  unifiedStage,
  aspectRatio,
  className = "",
  objectFit = "cover",
}: StudioPhotoFrameProps) {
  const showCutoutOnStage = photo.isCutout;
  const gradeClass =
    unifiedStage && !photo.isCutout ? `grade-${photo.gradeProfile}` : "";

  return (
    <div
      className={`photo-frame ${className}`}
      style={aspectRatio ? { aspectRatio } : undefined}
    >
      {(unifiedStage || showCutoutOnStage) && (
        <img
          src={STAGE_BACKDROP_SRC}
          alt=""
          aria-hidden="true"
          className="photo-stage-bg"
        />
      )}

      <img
        src={photo.src}
        alt={photo.title}
        className={`photo-img ${showCutoutOnStage ? "cutout" : ""} ${gradeClass}`}
        style={
          showCutoutOnStage
            ? undefined
            : {
                objectFit,
                objectPosition: photo.objectPosition,
                transform:
                  unifiedStage && objectFit === "cover"
                    ? `scale(${photo.studioScale})`
                    : undefined,
              }
        }
      />

      {unifiedStage && <div className="photo-stage-glow" />}
      {unifiedStage && <div className="photo-stage-vignette" />}
    </div>
  );
}
