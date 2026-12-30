"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { type CharRange, Reading, lookupReading } from "../core/reading";
import type { Level } from "../core/types";
import {
  type HebrewCurriculumJson,
  loadGeneratedJson,
} from "../games/clientData";
import { speakOnDevice } from "./localVoice";
import type { SynthesizeResponse, WorkerRequest } from "./noa.worker";
import {
  SLOW_SPEED,
  type SampleSpan,
  VOICE_SAMPLE_RATE,
  buildApplauseSamples,
  changeSpeed,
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

export async function unlockWebAudio(): Promise<AudioContext | null> {
  if (typeof window === "undefined") return null;
  userInteracted = true;
  const Ctor =
    window.AudioContext ||
    (window as unknown as { webkitAudioContext?: typeof AudioContext })
      .webkitAudioContext;
  if (!Ctor) return null;
  try {
    sharedAudioCtx ??= new Ctor({ sampleRate: VOICE_SAMPLE_RATE });
    if (sharedAudioCtx.state === "suspended") {
      // Unprompted autoplay can leave resume pending until a future gesture.
      if (navigator.userActivation && !navigator.userActivation.hasBeenActive)
        return null;
      await sharedAudioCtx.resume();
    }
    return sharedAudioCtx;
  } catch {
    return null;
  }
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

function packReading(line: string, voice: LanguageVoice): Reading | null {
  const ipa = voice.speaker && voice.pronunciations?.[line];
  return typeof ipa === "string" && ipa
    ? new Reading(line, ipa, undefined, voice.speaker)
    : null;
}

type Applause = "STAGE" | "GAME" | null;
type Alphabet = "HEBREW" | "ENGLISH";

interface SpellingData {
  languages: { id: string; speaker?: string }[];
  letterNames: Record<
    Alphabet,
    Record<string, { marked: string; ipa: string }>
  >;
}

interface SequenceOptions {
  speed?: number;
  onStart?: () => void;
  /** The line showing a single spoken word. */
  within?: { text: string; range: CharRange };
  /** Committed selections and letters must play in the order entered. */
  translation?: string;
  letters?: { language: Alphabet; text: string };
  /** The name of a thing in the hand. What follows waits for it. */
  lifted?: boolean;
}

export interface BoardReaderController {
  lift: (text: string) => void;
  drop: (act: () => void) => void;
  soundOn: boolean;
  localVoiceUnavailable: boolean;
  selectionPending: boolean;
  speakLetters: (language: Alphabet, text: string) => void;
  speakSelection: (
    voice: LanguageVoice & { id: string },
    meaning: string | undefined,
    english?: string,
  ) => void;
  speakLanguage: (
    text: string,
    voice: LanguageVoice,
    followUps?: readonly string[],
  ) => void;
  /** The prompt of a language lesson. Every further replay changes between regular speed and SLOW_SPEED. */
  recite: (
    lines: readonly string[],
    voice: LanguageVoice,
    replay?: boolean,
  ) => void;
  /** One word of a line, highlighted in its place. */
  speakWord: (line: string, index: number, voice: LanguageVoice) => void;
  preparing: boolean;
  failed: boolean;
  activeText: string | null;
  activeRange: CharRange | null;
  stop: (options?: { preserveSelections?: boolean }) => void;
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
  /**
   * Reads one line for a board that answers to the voice itself. "silent" means
   * that no voice was heard, and "stopped" that something else interrupted it.
   */
  narrate: (
    reading: Reading,
    onSyllable: (index: number) => void,
  ) => Promise<"heard" | "silent" | "stopped">;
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
  const selectionTail = useRef<Promise<void> | null>(null);
  const [selectionPending, setSelectionPending] = useState(false);
  /** The name that was read when a thing was lifted, which its drop leaves out. */
  const lifted = useRef("");
  const dropping = useRef(false);
  const recitation = useRef({ prompt: "", heard: 0 });

  const stop = useCallback((options?: { preserveSelections?: boolean }) => {
    if (options?.preserveSelections && selectionTail.current) return;
    selectionTail.current = null;
    setSelectionPending(false);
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
    async (
      samples: Float32Array,
      token: number,
      onSample?: (sample: number) => void,
    ): Promise<boolean> => {
      const current = () => tokenRef.current === token && soundRef.current;
      if (!current()) return false;
      const ctx = await unlockWebAudio();
      // A new prompt, mute or navigation may have cancelled this reading.
      if (ctx?.state !== "running" || !current()) return false;
      return new Promise((resolve) => {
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
          // stop() can deliver this event after a replacement has started.
          if (activeSourceRef.current === src) {
            activeSourceRef.current = null;
            if (rafRef.current !== null) {
              cancelAnimationFrame(rafRef.current);
              rafRef.current = null;
            }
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

  const playSequence = useCallback(
    async (
      token: number,
      items: Reading[],
      applause: Applause,
      byLetter: boolean,
      language?: SequenceOptions,
    ) => {
      if (token !== tokenRef.current || !soundRef.current) return;
      if (language?.letters) {
        const { language: id, text } = language.letters;
        const data = await loadGeneratedJson<SpellingData>("languages.json");
        const speaker = data.languages.find((pack) => pack.id === id)?.speaker;
        const names = data.letterNames[id];
        for (const ch of text.toLowerCase()) {
          const name = names[ch];
          if (name)
            items.push(new Reading(name.marked, name.ipa, undefined, speaker));
        }
      }
      if (language?.translation) {
        // A first tap can arrive before the shell's vocabulary has loaded.
        const dict = await loadGeneratedJson<HebrewCurriculumJson>(
          "hebrew.json",
        ).catch(() => null);
        if (token !== tokenRef.current || !soundRef.current) return;
        const hebrew = lookupReading(
          language.translation,
          dict?.readings,
          dict?.answers,
        );
        if (hebrew) items.push(hebrew);
      }
      const speed = language?.speed ?? 1;
      const within = language?.within;
      let onStart = language?.onStart;
      if (within) {
        setActiveText(within.text);
        setActiveRange(within.range);
      }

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
          setActiveText(null);
          setActiveRange(null);
          setFailed(true);
          continue;
        }
        setFailed(false);
        setActiveText(within?.text ?? reading.text);
        const samples = changeSpeed(clip.samples, speed);
        await playSamples(samples, token, (sample) => {
          onStart?.();
          onStart = undefined;
          if (within) return;
          const sylIdx = syllableIndexAtSample(clip.spans, sample * speed);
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
    [playSamples],
  );

  const runSequence = useCallback(
    (
      lines: Reading[],
      applause: Applause,
      byLetter: boolean,
      options?: SequenceOptions,
    ) => {
      if (!soundRef.current || document.hidden) return;
      const items = dropping.current
        ? lines.filter((line) => line.text !== lifted.current)
        : lines;
      if (lines.length && !items.length && !applause) return;
      // Unlock before yielding the user's gesture to synthesis or a previous selection.
      if (navigator.userActivation?.isActive) unlockWebAudio();
      const previous = selectionTail.current;
      if (!previous) stop();
      const token = tokenRef.current;
      const play = () =>
        playSequence(token, items, applause, byLetter, options);
      // Prompts and previews normally interrupt one another. A committed choice
      // must finish before feedback, the next prompt or another rapid choice.
      if (
        !previous &&
        !options?.translation &&
        !options?.letters &&
        !options?.lifted
      )
        return play();
      const next = (previous ?? Promise.resolve()).then(play).catch(() => {
        if (tokenRef.current === token) setFailed(true);
      });
      selectionTail.current = next;
      setSelectionPending(true);
      void next.then(() => {
        if (selectionTail.current !== next) return;
        selectionTail.current = null;
        setSelectionPending(false);
      });
    },
    [playSequence, stop],
  );

  const speakLetters = useCallback(
    (language: Alphabet, text: string) => {
      if (text) runSequence([], null, false, { letters: { language, text } });
    },
    [runSequence],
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

  /**
   * Something is lifted, and its name is read once for the whole drag. After a
   * quick drag it goes on, and the feedback waits for it, until the next one.
   */
  const lift = useCallback(
    (text: string) => {
      const reading = resolveReading(text);
      lifted.current = reading?.text ?? "";
      if (!reading) return;
      stop();
      runSequence([reading], null, false, { lifted: true });
    },
    [resolveReading, runSequence, stop],
  );

  /** What was lifted is dropped. `act` does not read its name again. */
  const drop = useCallback((act: () => void) => {
    dropping.current = true;
    try {
      act();
    } finally {
      dropping.current = false;
    }
  }, []);

  /** Reads with the pack's own speaker, or with a voice of the device when it has none. */
  const speakPack = useCallback(
    (
      lines: readonly string[],
      voice: LanguageVoice,
      speed = 1,
      onStart?: () => void,
    ) => {
      if (!soundRef.current || document.hidden) return;
      setLocalVoiceUnavailable(false);
      if (voice.speaker) {
        const queue: Reading[] = [];
        for (const line of lines) {
          const reading = packReading(line, voice);
          if (!reading) {
            stop();
            setLocalVoiceUnavailable(true);
            return;
          }
          queue.push(reading);
        }
        unlockWebAudio();
        void runSequence(queue, null, false, { speed, onStart });
        return;
      }
      stop();
      cancelLocal.current = speakOnDevice(
        lines.join(" "),
        voice.locale,
        () => setLocalVoiceUnavailable(true),
        speed,
        onStart,
      );
    },
    [runSequence, stop],
  );

  const speakLanguage = useCallback(
    (text: string, voice: LanguageVoice, followUps: readonly string[] = []) =>
      speakPack([text, ...followUps], voice),
    [speakPack],
  );

  const speakSelection = useCallback(
    (
      voice: LanguageVoice & { id: string },
      meaning: string | undefined,
      english?: string,
    ) => {
      if (voice.id !== "ENGLISH" || !meaning) {
        if (english) speakLanguage(english, voice);
        return;
      }
      const entry = english && packReading(english, voice);
      runSequence(entry ? [entry] : [], null, false, { translation: meaning });
    },
    [runSequence, speakLanguage],
  );

  const recite = useCallback(
    (lines: readonly string[], voice: LanguageVoice, replay = false) => {
      const prompt = lines.join("\n");
      if (!replay || recitation.current.prompt !== prompt) {
        recitation.current = { prompt, heard: 0 };
      }
      const current = recitation.current;
      // A reading that never started, such as one that the browser blocked, does not count.
      speakPack(lines, voice, current.heard % 2 ? SLOW_SPEED : 1, () => {
        current.heard += 1;
      });
    },
    [speakPack],
  );

  const speakWord = useCallback(
    (line: string, index: number, voice: LanguageVoice) => {
      const reading = packReading(line, voice);
      if (!reading) {
        speakPack([line.split(" ")[index]], voice);
        return;
      }
      if (!soundRef.current || document.hidden) return;
      setLocalVoiceUnavailable(false);
      unlockWebAudio();
      void runSequence([reading.word(index)], null, false, {
        within: { text: reading.text, range: reading.words[index] },
      });
    },
    [runSequence, speakPack],
  );

  const narrate = useCallback(
    async (reading: Reading, onSyllable: (index: number) => void) => {
      if (!soundRef.current) return "silent";
      stop();
      const token = tokenRef.current;
      setPreparing(true);
      const clip = await synthesizeReading(reading);
      if (tokenRef.current !== token) return "stopped";
      setPreparing(false);
      setFailed(!clip);
      if (!clip) return "silent";
      let last = -1;
      const whole = await playSamples(clip.samples, token, (sample) => {
        const index = syllableIndexAtSample(clip.spans, sample) ?? last;
        if (index === last) return;
        last = index;
        onSyllable(index);
      });
      if (whole) return "heard";
      return tokenRef.current === token ? "silent" : "stopped";
    },
    [playSamples, stop],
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
      selectionPending,
      speakLetters,
      speakSelection,
      speakLanguage,
      recite,
      speakWord,
      localVoiceUnavailable,
      preparing,
      failed,
      activeText,
      activeRange,
      stop,
      speakReading,
      speakText,
      lift,
      drop,
      narrate,
      playRetry,
      playApplauseOnly,
      highlightFor,
      resolveReading,
    }),
    [
      soundOn,
      selectionPending,
      speakLetters,
      speakSelection,
      speakLanguage,
      recite,
      speakWord,
      localVoiceUnavailable,
      preparing,
      failed,
      activeText,
      activeRange,
      stop,
      speakReading,
      speakText,
      lift,
      drop,
      narrate,
      playRetry,
      playApplauseOnly,
      highlightFor,
      resolveReading,
    ],
  );
}
