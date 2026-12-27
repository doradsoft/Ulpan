"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { type CharRange, Reading, lookupReading } from "../core/reading";
import type { Level } from "../core/types";
import { speakOnDevice } from "./localVoice";
import type { SynthesizeResponse, WorkerRequest } from "./noa.worker";
import {
  type SampleSpan,
  VOICE_SAMPLE_RATE,
  buildApplauseSamples,
  decodeS16LeToFloat32,
  syllableIndexAtSample,
} from "./noaMath";

export interface PreparedClip {
  samples: Float32Array;
  spans: SampleSpan[];
}

export interface LanguageVoice {
  locale: string;
  speaker?: string;
  pronunciations?: Record<string, string>;
}

let sharedAudioCtx: AudioContext | null = null;
let sharedWorker: Worker | null = null;
let userInteracted = false;
let gestureHooked = false;
let nextReqId = 1;
const pendingRequests = new Map<
  number,
  { speaker: string; resolve: (clip: PreparedClip | null) => void }
>();
const globalClipCache = new Map<string, Promise<PreparedClip | null>>();
let applauseRawPromise: Promise<Float32Array | null> | null = null;

function ensureGestureListener(): void {
  if (typeof window === "undefined" || gestureHooked) return;
  gestureHooked = true;
  const mark = () => {
    userInteracted = true;
  };
  window.addEventListener("pointerdown", mark, { once: true, passive: true });
  window.addEventListener("keydown", mark, { once: true, passive: true });
}

export function unlockWebAudio(): AudioContext | null {
  if (typeof window === "undefined") return null;
  userInteracted = true;
  const Ctor =
    window.AudioContext ||
    (window as unknown as { webkitAudioContext?: typeof AudioContext })
      .webkitAudioContext;
  if (!Ctor) return null;
  if (!sharedAudioCtx) {
    sharedAudioCtx = new Ctor({ sampleRate: VOICE_SAMPLE_RATE });
  }
  if (sharedAudioCtx.state === "suspended") {
    sharedAudioCtx.resume().catch(() => {});
  }
  return sharedAudioCtx;
}

function getSpeechWorker(): Worker | null {
  if (typeof window === "undefined" || typeof Worker === "undefined")
    return null;
  if (!sharedWorker) {
    const worker = new Worker("/noa-worker.mjs", {
      type: "module",
    });
    sharedWorker = worker;
    worker.onerror = () => {
      if (worker !== sharedWorker) return;
      worker.terminate();
      sharedWorker = null;
      for (const request of pendingRequests.values()) request.resolve(null);
      pendingRequests.clear();
    };
    worker.onmessage = (ev: MessageEvent<SynthesizeResponse>) => {
      const msg = ev.data;
      if (msg.type !== "result") return;
      const waiter = pendingRequests.get(msg.requestId);
      if (!waiter) return;
      pendingRequests.delete(msg.requestId);
      // A worker from an older app cache cannot synthesize an English request.
      if ((msg.speaker ?? "noa") === waiter.speaker && msg.samples?.length) {
        waiter.resolve({ samples: msg.samples, spans: msg.spans });
      } else {
        waiter.resolve(null);
      }
    };
  }
  return sharedWorker;
}

export function synthesizeReading(
  reading: Reading,
): Promise<PreparedClip | null> {
  if (!reading.ipa) return Promise.resolve(null);
  const key = reading.key;
  const cached = globalClipCache.get(key);
  if (cached) return cached;

  const promise = new Promise<PreparedClip | null>((resolve) => {
    const worker = getSpeechWorker();
    if (!worker) {
      resolve(null);
      return;
    }
    const requestId = nextReqId;
    nextReqId += 1;
    pendingRequests.set(requestId, { speaker: reading.speaker, resolve });
    const req: WorkerRequest = {
      type: "synthesize",
      requestId,
      text: reading.text,
      ipa: reading.ipa,
      speaker: reading.speaker,
      syllables: reading.syllables,
      sounds: reading.sounds,
      cue: reading.cue,
    };
    worker.postMessage(req);
  }).then((res) => {
    if (!res) globalClipCache.delete(key);
    return res;
  });

  if (globalClipCache.size > 160) {
    const oldest = globalClipCache.keys().next().value;
    if (oldest) globalClipCache.delete(oldest);
  }
  globalClipCache.set(key, promise);
  return promise;
}

async function getApplauseRaw(): Promise<Float32Array | null> {
  if (!applauseRawPromise) {
    applauseRawPromise = fetch("/generated/audio/applause.pcm")
      .then((r) =>
        r.ok ? r.arrayBuffer() : Promise.reject(new Error("Missing applause")),
      )
      .then((buf) => decodeS16LeToFloat32(buf))
      .catch(() => null);
  }
  return applauseRawPromise;
}

export const RETRY_READING = new Reading(
  "נ|סו שוב",
  "na|sˈu ʃˈuv",
  "uh_oh.pcm",
);

export interface BoardReaderController {
  soundOn: boolean;
  localVoiceUnavailable: boolean;
  speakLanguage: (
    text: string,
    voice: LanguageVoice,
    followUps?: readonly string[],
  ) => void;
  preparing: boolean;
  failed: boolean;
  activeText: string | null;
  activeRange: CharRange | null;
  stop: () => void;
  speakReading: (
    reading: Reading,
    options?: {
      followUps?: Reading[];
      applause?: "STAGE" | "GAME" | null;
      byLetter?: boolean;
    },
  ) => void;
  speakText: (
    text: string,
    options?: { followUps?: string[]; applause?: "STAGE" | "GAME" | null },
  ) => void;
  playRetry: (word?: string | Reading) => void;
  playApplauseOnly: (kind: "STAGE" | "GAME") => void;
  highlightFor: (text: string) => CharRange | null;
  resolveReading: (text: string) => Reading | null;
}

export function useBoardReader(
  soundOn: boolean,
  level: Level,
  vocabulary?: {
    readings?: Record<string, [string, string]>;
    answers?: Record<string, [string, string]>;
  },
  warmPrompts: Reading[] = [],
): BoardReaderController {
  const [preparing, setPreparing] = useState(false);
  const [failed, setFailed] = useState(false);
  const [activeText, setActiveText] = useState<string | null>(null);
  const [activeRange, setActiveRange] = useState<CharRange | null>(null);

  const soundRef = useRef(soundOn);
  soundRef.current = soundOn;
  const levelRef = useRef(level);
  levelRef.current = level;

  const activeSourceRef = useRef<AudioBufferSourceNode | null>(null);
  const [localVoiceUnavailable, setLocalVoiceUnavailable] = useState(false);
  const cancelLocal = useRef<(() => void) | null>(null);
  const rafRef = useRef<number | null>(null);
  const tokenRef = useRef(0);

  const stop = useCallback(() => {
    tokenRef.current += 1;
    cancelLocal.current?.();
    cancelLocal.current = null;
    if (rafRef.current !== null) {
      cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    }
    if (activeSourceRef.current) {
      try {
        activeSourceRef.current.stop();
      } catch {
        // Already stopped
      }
      activeSourceRef.current.disconnect();
      activeSourceRef.current = null;
    }
    setActiveText(null);
    setActiveRange(null);
    setPreparing(false);
  }, []);

  useEffect(() => {
    if (!soundOn) stop();
  }, [soundOn, stop]);

  useEffect(() => {
    const onVis = () => {
      if (document.visibilityState === "hidden") stop();
    };
    document.addEventListener("visibilitychange", onVis);
    return () => {
      document.removeEventListener("visibilitychange", onVis);
      stop();
    };
  }, [stop]);

  // Pre-warm board prompts in background only when unmuted AND after first user gesture (D4 bandwidth shield)
  useEffect(() => {
    ensureGestureListener();
    if (!soundOn || !userInteracted) return;
    for (const r of warmPrompts) {
      synthesizeReading(r).catch(() => {});
    }
  }, [soundOn, warmPrompts]);

  const playSamples = useCallback(
    (
      samples: Float32Array,
      token: number,
      onSample?: (sample: number) => void,
    ): Promise<boolean> => {
      return new Promise((resolve) => {
        if (tokenRef.current !== token || !soundRef.current) {
          resolve(false);
          return;
        }
        const ctx = unlockWebAudio();
        if (!ctx || ctx.state === "suspended") {
          resolve(false);
          return;
        }
        const buffer = ctx.createBuffer(1, samples.length, VOICE_SAMPLE_RATE);
        buffer.getChannelData(0).set(samples);
        const src = ctx.createBufferSource();
        src.buffer = buffer;
        src.connect(ctx.destination);
        activeSourceRef.current = src;

        const startAt = ctx.currentTime;
        const tick = () => {
          if (tokenRef.current !== token) return;
          const elapsed = Math.floor(
            (ctx.currentTime - startAt) * VOICE_SAMPLE_RATE,
          );
          if (elapsed < samples.length) {
            onSample?.(Math.max(0, elapsed));
            rafRef.current = requestAnimationFrame(tick);
          }
        };

        src.onended = () => {
          if (activeSourceRef.current === src) activeSourceRef.current = null;
          if (rafRef.current !== null) {
            cancelAnimationFrame(rafRef.current);
            rafRef.current = null;
          }
          resolve(tokenRef.current === token);
        };

        src.start();
        if (onSample) rafRef.current = requestAnimationFrame(tick);
      });
    },
    [],
  );

  const resolveReading = useCallback(
    (text: string): Reading | null =>
      lookupReading(text, vocabulary?.readings, vocabulary?.answers),
    [vocabulary?.readings, vocabulary?.answers],
  );

  const runSequence = useCallback(
    async (
      items: Reading[],
      applause: "STAGE" | "GAME" | null,
      byLetter: boolean,
    ) => {
      if (!soundRef.current) return;
      // Unlock inside the tap, before the worker yields and loses the user gesture.
      if (navigator.userActivation?.isActive) unlockWebAudio();
      stop();
      const token = tokenRef.current;

      if (applause === "STAGE") {
        const raw = await getApplauseRaw();
        if (raw && tokenRef.current === token) {
          await playSamples(buildApplauseSamples(raw, "STAGE"), token);
        }
      }

      for (const reading of items) {
        if (tokenRef.current !== token || !soundRef.current) return;
        setPreparing(true);
        const clip = await synthesizeReading(reading);
        if (tokenRef.current !== token) return;
        setPreparing(false);
        if (!clip) {
          setFailed(true);
          continue;
        }
        setFailed(false);
        setActiveText(reading.text);
        await playSamples(clip.samples, token, (sample) => {
          const sylIdx = syllableIndexAtSample(clip.spans, sample);
          const range =
            sylIdx !== null
              ? reading.highlightAt(sylIdx, levelRef.current, byLetter)
              : null;
          setActiveRange(range);
        });
        if (tokenRef.current === token) {
          setActiveText(null);
          setActiveRange(null);
        }
      }

      if (
        applause === "GAME" &&
        tokenRef.current === token &&
        soundRef.current
      ) {
        const raw = await getApplauseRaw();
        if (raw && tokenRef.current === token) {
          await playSamples(buildApplauseSamples(raw, "GAME"), token);
        }
      }
    },
    [playSamples, stop],
  );

  const speakReading = useCallback(
    (
      reading: Reading,
      options?: {
        followUps?: Reading[];
        applause?: "STAGE" | "GAME" | null;
        byLetter?: boolean;
      },
    ) => {
      void runSequence(
        [reading, ...(options?.followUps ?? [])],
        options?.applause ?? null,
        options?.byLetter ?? false,
      );
    },
    [runSequence],
  );

  const speakText = useCallback(
    (
      text: string,
      options?: { followUps?: string[]; applause?: "STAGE" | "GAME" | null },
    ) => {
      const primary = resolveReading(text);
      const extras = (options?.followUps ?? [])
        .map(resolveReading)
        .filter((r): r is Reading => r !== null);
      const list = primary ? [primary, ...extras] : extras;
      if (list.length === 0) {
        if (options?.applause) {
          void runSequence([], options.applause, false);
        }
        return;
      }
      void runSequence(list, options?.applause ?? null, false);
    },
    [resolveReading, runSequence],
  );

  const speakLanguage = useCallback(
    (text: string, voice: LanguageVoice, followUps: readonly string[] = []) => {
      if (!soundRef.current || document.hidden) return;
      setLocalVoiceUnavailable(false);
      if (voice.speaker) {
        const queue: Reading[] = [];
        for (const line of [text, ...followUps]) {
          const ipa = voice.pronunciations?.[line];
          if (typeof ipa !== "string" || !ipa) {
            stop();
            setLocalVoiceUnavailable(true);
            return;
          }
          queue.push(new Reading(line, ipa, undefined, voice.speaker));
        }
        unlockWebAudio();
        speakReading(queue[0], { followUps: queue.slice(1) });
        return;
      }
      stop();
      cancelLocal.current = speakOnDevice(
        [text, ...followUps].join(" "),
        voice.locale,
        () => setLocalVoiceUnavailable(true),
      );
    },
    [speakReading, stop],
  );

  const playRetry = useCallback(
    (word?: string | Reading) => {
      const spoken = typeof word === "string" ? resolveReading(word) : word;
      void runSequence(
        spoken ? [spoken, RETRY_READING] : [RETRY_READING],
        null,
        false,
      );
    },
    [resolveReading, runSequence],
  );

  const playApplauseOnly = useCallback(
    (kind: "STAGE" | "GAME") => {
      void runSequence([], kind, false);
    },
    [runSequence],
  );

  const highlightFor = useCallback(
    (text: string): CharRange | null => {
      if (!activeText || !activeRange) return null;
      return activeText === text.replace(/\|/g, "") ? activeRange : null;
    },
    [activeRange, activeText],
  );

  return useMemo(
    () => ({
      soundOn,
      speakLanguage,
      localVoiceUnavailable,
      preparing,
      failed,
      activeText,
      activeRange,
      stop,
      speakReading,
      speakText,
      playRetry,
      playApplauseOnly,
      highlightFor,
      resolveReading,
    }),
    [
      soundOn,
      speakLanguage,
      localVoiceUnavailable,
      preparing,
      failed,
      activeText,
      activeRange,
      stop,
      speakReading,
      speakText,
      playRetry,
      playApplauseOnly,
      highlightFor,
      resolveReading,
    ],
  );
}
