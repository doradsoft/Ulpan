import { useEffect } from "react";

// A tab can stay open for days, so opening the site is not the only moment to
// look for a new release.
let cameBack = false;

export function markReturn(): void {
  cameBack = true;
}

async function openCurrentRelease(cancelled: () => boolean): Promise<void> {
  const response = await fetch("/version.json", { cache: "no-store" });
  if (!response.ok) return;
  const { version } = (await response.json()) as { version: string };
  if (cancelled() || version === process.env.NEXT_PUBLIC_VERSION) return;
  // Try each release once, in case the older page comes back.
  if (sessionStorage.getItem("ulpan-release") === version) return;
  sessionStorage.setItem("ulpan-release", version);
  window.location.reload();
}

/** Replaces a Home left open from an older release when the player returns to it. */
export function useCurrentRelease(idle: boolean): void {
  useEffect(() => {
    if (process.env.NODE_ENV !== "production" || !idle) return;
    let cancelled = false;
    const check = () => {
      if (document.visibilityState !== "visible") return;
      openCurrentRelease(() => cancelled).catch(() => {});
    };
    if (cameBack) check();
    document.addEventListener("visibilitychange", check);
    return () => {
      cancelled = true;
      document.removeEventListener("visibilitychange", check);
    };
  }, [idle]);
}
