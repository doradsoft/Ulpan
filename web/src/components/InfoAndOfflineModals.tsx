"use client";

import { useEffect, useState } from "react";

export function InfoDialog({
  title,
  creditsSections,
  privacySections,
  onClose,
}: {
  title: string;
  creditsSections?: Array<{ title: string; text: string }>;
  privacySections?: Array<{ heading: string; paragraphs: string[] }>;
  onClose: () => void;
}) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        e.preventDefault();
        onClose();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label={title}
      data-testid="info-dialog"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="modal-card selectable-prose" style={{ maxWidth: 800 }}>
        <div className="modal-header">
          <h2 style={{ margin: 0, fontSize: "1.4rem" }}>{title}</h2>
          <button
            type="button"
            className="chip-btn chip-btn--active"
            onClick={onClose}
          >
            סגירה
          </button>
        </div>
        <div
          className="modal-body"
          style={{ display: "flex", flexDirection: "column", gap: 14 }}
        >
          {privacySections?.map((sec, idx) => (
            <section key={`${sec.heading}-${idx}`}>
              {sec.heading && (
                <h3
                  style={{
                    margin: "6px 0 4px",
                    color: "var(--teal)",
                    fontSize: "1.2rem",
                  }}
                >
                  {sec.heading}
                </h3>
              )}
              {sec.paragraphs.map((p, i) => (
                <p
                  key={i}
                  style={{ margin: "0 0 8px", lineHeight: 1.65 }}
                  // biome-ignore lint/security/noDangerouslySetInnerHtml: built from docs/index.html
                  dangerouslySetInnerHTML={{ __html: p }}
                />
              ))}
            </section>
          ))}
          {creditsSections?.map((sec, idx) => (
            <section key={`${sec.title}-${idx}`}>
              {sec.title && (
                <h3
                  style={{
                    margin: "8px 0 4px",
                    color: "var(--teal)",
                    fontSize: "1.18rem",
                  }}
                >
                  {sec.title}
                </h3>
              )}
              <pre
                style={{
                  whiteSpace: "pre-wrap",
                  fontFamily: "inherit",
                  fontSize: "0.96rem",
                  lineHeight: 1.55,
                  background: "#FFFFFF",
                  padding: 12,
                  borderRadius: 14,
                  border: "1px solid var(--border-warm)",
                  margin: 0,
                }}
              >
                {sec.text}
              </pre>
            </section>
          ))}
        </div>
      </div>
    </div>
  );
}

export function OfflinePackDialog({ onClose }: { onClose: () => void }) {
  const [status, setStatus] = useState<
    "idle" | "downloading" | "done" | "cleared" | "error"
  >("idle");
  const [progress, setProgress] = useState<{ done: number; total: number }>({
    done: 0,
    total: 0,
  });
  const [quotaMb, setQuotaMb] = useState<number | null>(null);

  useEffect(() => {
    navigator.storage
      ?.estimate?.()
      .then((est) => {
        if (est.quota && est.usage !== undefined) {
          setQuotaMb(Math.round((est.quota - est.usage) / (1024 * 1024)));
        }
      })
      .catch(() => {});
  }, []);

  const downloadPack = async () => {
    try {
      setStatus("downloading");
      await navigator.storage?.persist?.().catch(() => {});
      const [assetRes, swRes] = await Promise.all([
        fetch("/generated/asset-manifest.json", { cache: "no-cache" }),
        fetch("/sw-manifest.json", { cache: "no-cache" }),
      ]);
      if (!assetRes.ok || !swRes.ok)
        throw new Error("Offline manifest unavailable");
      const assets = (await assetRes.json()) as Record<string, string>;
      const swData = (await swRes.json()) as {
        shell: Record<string, string>;
        routes: Record<string, string>;
      };

      const urls = [
        ...Object.keys(swData.shell),
        ...Object.keys(swData.routes),
        ...Object.keys(assets).map((rel) => `/generated/${rel}`),
      ];
      const unique = Array.from(new Set(urls));
      setProgress({ done: 0, total: unique.length });

      const shellCache = await caches.open("ulpan-shell");
      const voiceCache = await caches.open("ulpan-voice");
      const mediaCache = await caches.open("ulpan-media");
      const routeCache = await caches.open("ulpan-routes");

      let done = 0;
      const concurrency = 6;
      let cursor = 0;
      await Promise.all(
        Array.from({ length: concurrency }, async () => {
          while (cursor < unique.length) {
            const url = unique[cursor];
            cursor += 1;
            const targetCache =
              url.startsWith("/_next/") || url === "/index.html"
                ? shellCache
                : url.includes("/audio/noa.") || url.includes("/ort/")
                  ? voiceCache
                  : url.startsWith("/generated/")
                    ? mediaCache
                    : routeCache;
            const hit = await targetCache.match(url);
            if (!hit) {
              const res = await fetch(url);
              if (!res.ok)
                throw new Error(`Offline resource unavailable: ${url}`);
              await targetCache.put(url, res);
            }
            done += 1;
            setProgress({ done, total: unique.length });
          }
        }),
      );
      const meta = await caches.open("ulpan-meta");
      await meta.put("/__offline_pack__", new Response("complete"));
      setStatus("done");
    } catch {
      setStatus("error");
    }
  };

  const clearOfflineCaches = async () => {
    if ("caches" in window) {
      const names = await caches.keys();
      await Promise.all(
        names
          .filter((n) => n.startsWith("ulpan-"))
          .map((n) => caches.delete(n)),
      );
    }
    setStatus("cleared");
  };

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label="שמירה למשחק אופליין"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="modal-card" style={{ maxWidth: 540 }}>
        <div className="modal-header">
          <h2 style={{ margin: 0, fontSize: "1.35rem" }}>
            שמירה למשחק אופליין
          </h2>
          <button type="button" className="chip-btn" onClick={onClose}>
            סגירה
          </button>
        </div>
        <div
          className="modal-body"
          style={{ display: "flex", flexDirection: "column", gap: 12 }}
        >
          <p style={{ margin: 0, lineHeight: 1.6 }}>
            אפשר להוריד מראש למכשיר את כל האיורים, דפי המשחקים ומודל הקול העברי
            כדי לשחק ללא חיבור לאינטרנט וללא הורדה חוזרת בביקורים הבאים.
          </p>
          {quotaMb !== null && (
            <div
              style={{
                fontSize: "0.9rem",
                color: "var(--teal)",
                fontWeight: 700,
              }}
            >
              מקום פנוי בדפדפן: כ־{quotaMb.toLocaleString("he-IL")} מ״ב
            </div>
          )}
          {status === "downloading" && (
            <div style={{ fontWeight: 700 }}>
              מוריד קבצים למטמון המקומי: {progress.done} מתוך {progress.total}
              ...
            </div>
          )}
          {status === "done" && (
            <div style={{ color: "var(--teal)", fontWeight: 800 }}>
              כל המשחקים והקריינות נשמרו במכשיר וזמינים אופליין!
            </div>
          )}
          {status === "cleared" && (
            <div style={{ fontWeight: 700 }}>המטמון המקומי נוקה בהצלחה.</div>
          )}
          {status === "error" && (
            <div style={{ color: "var(--error-edge)", fontWeight: 700 }}>
              ההורדה לא הושלמה. בדקו את החיבור ונסו שוב.
            </div>
          )}
          <div style={{ display: "flex", flexWrap: "wrap", gap: 10 }}>
            <button
              type="button"
              className="chip-btn chip-btn--active"
              disabled={status === "downloading"}
              onClick={downloadPack}
            >
              הורדת כל המשחקים והקול
            </button>
            <button
              type="button"
              className="chip-btn"
              disabled={status === "downloading"}
              onClick={clearOfflineCaches}
            >
              ניקוי מטמון אופליין
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
