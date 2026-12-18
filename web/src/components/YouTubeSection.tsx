"use client";

import { useState } from "react";
import { Check, ExternalLink, Link2, Pencil, Play, X } from "lucide-react";
import { useStudio } from "@/context/StudioContext";
import {
  STAGE_BACKDROP_SRC,
  extractYouTubeVideoId,
  getYouTubeUrls,
  zoneAccent,
} from "@/lib/catalog";

export function YouTubeSection() {
  const {
    youtubeSongs,
    activeYouTubeSlot,
    playYouTubeInline,
    closeYouTubeInline,
    saveYouTubeSongs,
  } = useStudio();

  const [editorOpen, setEditorOpen] = useState(false);
  const [draftTitles, setDraftTitles] = useState<string[]>([]);
  const [draftUrls, setDraftUrls] = useState<string[]>([]);

  const openEditor = () => {
    setDraftTitles(youtubeSongs.map((s) => s.title));
    setDraftUrls(youtubeSongs.map((s) => s.rawUrl));
    setEditorOpen(true);
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    saveYouTubeSongs(
      youtubeSongs.map((_, idx) => ({
        title: draftTitles[idx] ?? "",
        rawUrl: draftUrls[idx] ?? "",
      }))
    );
    setEditorOpen(false);
  };

  const activeSong =
    activeYouTubeSlot !== null
      ? youtubeSongs.find((s) => s.slot === activeYouTubeSlot) ?? null
      : null;
  const activeUrls = activeSong ? getYouTubeUrls(activeSong) : null;

  return (
    <section aria-label="YouTube Releases">
      <div className="section-header" style={{ marginBottom: 20 }}>
        <div>
          <div className="section-kicker" style={{ color: "var(--youtube)" }}>
            YOUTUBE RELEASES
          </div>
          <h2 className="section-title text-grad-hero">
            Featured Tracks &amp; Videos
          </h2>
          <p className="section-subtitle">
            Watch Alex Shreesh on YouTube or paste your 3 direct video links to
            play right inside the studio theater.
          </p>
        </div>
        <button
          type="button"
          className="btn btn-outline"
          onClick={openEditor}
        >
          <Pencil size={16} />
          <span>Edit 3 Links</span>
        </button>
      </div>

      {/* Inline Privacy-Enhanced YouTube Theater */}
      {activeSong && activeUrls?.embedUrl && (
        <div className="yt-theater-wrap">
          <div className="yt-theater-bar">
            <div style={{ minWidth: 0 }}>
              <div
                className="font-display"
                style={{
                  fontSize: "0.68rem",
                  fontWeight: 700,
                  letterSpacing: "0.14em",
                  color: "var(--youtube)",
                }}
              >
                NOW PLAYING · YOUTUBE
              </div>
              <div
                style={{
                  fontWeight: 700,
                  fontSize: "1rem",
                  whiteSpace: "nowrap",
                  overflow: "hidden",
                  textOverflow: "ellipsis",
                }}
              >
                {activeSong.title}
              </div>
            </div>
            <div style={{ display: "flex", gap: 8, flexShrink: 0 }}>
              <a
                href={activeUrls.externalUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="btn-icon"
                aria-label="Open on YouTube"
                title="Open on YouTube"
              >
                <ExternalLink size={18} />
              </a>
              <button
                type="button"
                className="btn-icon"
                onClick={closeYouTubeInline}
                aria-label="Close player"
                title="Close player"
              >
                <X size={18} />
              </button>
            </div>
          </div>
          <div className="yt-iframe-box">
            <iframe
              key={activeUrls.embedUrl}
              src={activeUrls.embedUrl}
              title={activeSong.title}
              allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
              referrerPolicy="strict-origin-when-cross-origin"
              allowFullScreen
            />
          </div>
        </div>
      )}

      {/* 3 YouTube Track Cards */}
      <div className="grid-3">
        {youtubeSongs.slice(0, 3).map((song) => {
          const urls = getYouTubeUrls(song);
          const hasEmbed = Boolean(urls.embedUrl);
          const isPlayingThis = activeSong?.slot === song.slot && hasEmbed;
          const accent = isPlayingThis ? "var(--youtube)" : zoneAccent(song.accentIndex);

          const handlePrimary = () => {
            if (hasEmbed) {
              playYouTubeInline(song.slot);
            } else {
              window.open(urls.externalUrl, "_blank", "noopener,noreferrer");
            }
          };

          return (
            <article
              key={song.slot}
              className="glass-card"
              style={{ borderColor: isPlayingThis ? "rgba(255,51,51,0.7)" : undefined }}
            >
              <div
                className="yt-thumb"
                role="button"
                tabIndex={0}
                onClick={handlePrimary}
                onKeyDown={(e) => {
                  if (e.key === "Enter" || e.key === " ") {
                    e.preventDefault();
                    handlePrimary();
                  }
                }}
                aria-label={hasEmbed ? `Play ${song.title}` : `Watch ${song.title} on YouTube`}
              >
                <img
                  src={STAGE_BACKDROP_SRC}
                  alt=""
                  aria-hidden="true"
                  className="photo-stage-bg"
                />
                <img
                  src={urls.thumbnailUrl ?? song.fallbackCoverSrc}
                  alt={song.title}
                  className="photo-img"
                  style={{
                    objectFit:
                      !urls.thumbnailUrl && song.isCutoutCover ? "contain" : "cover",
                    objectPosition: "50% 24%",
                  }}
                />
                <div
                  style={{
                    position: "absolute",
                    inset: 0,
                    background:
                      "linear-gradient(180deg, rgba(5,7,13,0.35) 0%, transparent 45%, rgba(5,7,13,0.9) 100%)",
                    zIndex: 2,
                  }}
                />
                <div
                  style={{
                    position: "absolute",
                    top: 12,
                    left: 12,
                    right: 12,
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    gap: 8,
                    zIndex: 3,
                  }}
                >
                  <span className="pill-badge" style={{ color: accent }}>
                    {song.tag}
                  </span>
                  <span
                    className="pill-badge"
                    style={{
                      color: hasEmbed ? "var(--success)" : "var(--youtube)",
                    }}
                  >
                    {hasEmbed ? "EMBED READY" : "YOUTUBE SEARCH"}
                  </span>
                </div>
                <div className="yt-thumb-play">
                  <Play size={26} fill="currentColor" style={{ marginLeft: 3 }} />
                </div>
              </div>

              <div style={{ padding: 16 }}>
                <h3
                  style={{
                    margin: 0,
                    fontSize: "1.02rem",
                    fontWeight: 700,
                    whiteSpace: "nowrap",
                    overflow: "hidden",
                    textOverflow: "ellipsis",
                  }}
                >
                  {song.title}
                </h3>
                <p
                  style={{
                    margin: "4px 0 14px",
                    fontSize: "0.82rem",
                    color: "var(--foreground-secondary)",
                    whiteSpace: "nowrap",
                    overflow: "hidden",
                    textOverflow: "ellipsis",
                  }}
                >
                  {song.subtitle}
                </p>
                <div style={{ display: "flex", gap: 8 }}>
                  <button
                    type="button"
                    className="btn"
                    onClick={handlePrimary}
                    style={{
                      flex: 1,
                      background: "rgba(255, 51, 51, 0.16)",
                      border: "1px solid rgba(255, 51, 51, 0.55)",
                      color: "var(--foreground)",
                      fontSize: "0.85rem",
                    }}
                  >
                    {hasEmbed ? <Play size={16} /> : <ExternalLink size={16} />}
                    <span>{hasEmbed ? "Play Video" : "Open YouTube"}</span>
                  </button>
                  {hasEmbed ? (
                    <a
                      href={urls.externalUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="btn-icon"
                      aria-label="Open on YouTube"
                      title="Open on YouTube"
                    >
                      <ExternalLink size={17} />
                    </a>
                  ) : (
                    <button
                      type="button"
                      className="btn-icon"
                      onClick={openEditor}
                      aria-label="Paste direct link"
                      title="Paste direct link"
                    >
                      <Link2 size={17} />
                    </button>
                  )}
                </div>
              </div>
            </article>
          );
        })}
      </div>

      {/* Edit 3 YouTube Links Modal */}
      {editorOpen && (
        <div
          className="modal-backdrop"
          role="dialog"
          aria-modal="true"
          aria-labelledby="yt-editor-title"
          onClick={() => setEditorOpen(false)}
        >
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "flex-start",
                gap: 12,
                marginBottom: 16,
              }}
            >
              <div>
                <h3
                  id="yt-editor-title"
                  className="font-display text-grad-hero"
                  style={{ margin: 0, fontSize: "1.25rem" }}
                >
                  Manage 3 YouTube Songs
                </h3>
                <p
                  style={{
                    margin: "6px 0 0",
                    fontSize: "0.85rem",
                    color: "var(--foreground-secondary)",
                  }}
                >
                  Paste any YouTube watch, share (youtu.be), Shorts, or 11-char
                  video ID to embed and play each track directly here.
                </p>
              </div>
              <button
                type="button"
                className="btn-icon"
                onClick={() => setEditorOpen(false)}
                aria-label="Close modal"
              >
                <X size={18} />
              </button>
            </div>

            <form onSubmit={handleSave} style={{ display: "flex", flexDirection: "column", gap: 16 }}>
              {youtubeSongs.map((song, idx) => {
                const validId = extractYouTubeVideoId(draftUrls[idx] ?? "");
                return (
                  <div
                    key={song.slot}
                    style={{
                      padding: 14,
                      borderRadius: 14,
                      background: "rgba(4, 6, 11, 0.7)",
                      border: "1px solid var(--border)",
                      display: "flex",
                      flexDirection: "column",
                      gap: 10,
                    }}
                  >
                    <div
                      className="font-mono"
                      style={{
                        fontSize: "0.72rem",
                        fontWeight: 700,
                        color: validId ? "var(--success)" : "var(--accent-bright)",
                        display: "flex",
                        alignItems: "center",
                        gap: 6,
                      }}
                    >
                      <span>TRACK 0{idx + 1}</span>
                      {validId && (
                        <>
                          <Check size={13} />
                          <span>ID: {validId}</span>
                        </>
                      )}
                    </div>
                    <div>
                      <label className="field-label" htmlFor={`yt-title-${idx}`}>
                        Song Title
                      </label>
                      <input
                        id={`yt-title-${idx}`}
                        type="text"
                        className="studio-input"
                        value={draftTitles[idx] ?? ""}
                        onChange={(e) => {
                          const next = [...draftTitles];
                          next[idx] = e.target.value;
                          setDraftTitles(next);
                        }}
                      />
                    </div>
                    <div>
                      <label className="field-label" htmlFor={`yt-url-${idx}`}>
                        YouTube URL or Video ID
                      </label>
                      <input
                        id={`yt-url-${idx}`}
                        type="text"
                        className="studio-input"
                        placeholder="https://youtu.be/... or youtube.com/watch?v=..."
                        value={draftUrls[idx] ?? ""}
                        onChange={(e) => {
                          const next = [...draftUrls];
                          next[idx] = e.target.value;
                          setDraftUrls(next);
                        }}
                      />
                    </div>
                  </div>
                );
              })}

              <button type="submit" className="btn btn-primary" style={{ width: "100%" }}>
                Save 3 Songs
              </button>
            </form>
          </div>
        </div>
      )}
    </section>
  );
}
