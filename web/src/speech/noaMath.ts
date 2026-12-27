import type { CharRange } from "../core/reading";

export const VOICE_SAMPLE_RATE = 22_050;
export const NOA_SCALES: [number, number, number] = [0.45, 1.5, 0.35];

export interface SampleSpan {
  start: number; // inclusive
  end: number; // exclusive
}

/**
 * Leading space gives the initial consonant an internal word boundary
 * (preventing /k/ in קמץ from turning into /χ/).
 */
export function buildNoaInputText(
  text: string,
  ipa: string,
  speaker = "noa",
): string {
  const punct = text.trimEnd().endsWith("?") ? "?" : ".";
  // Preserve the last consonant of a short English word before the pause.
  const tail = speaker === "ljspeech" && !ipa.includes(" ") ? " " : "";
  return ` ${ipa}${tail}${punct}`;
}

export function noaFrameIndex(ipaOffset: number): number {
  return 2 * (1 + ipaOffset);
}

export function tokenizeNoaInput(
  noaInputText: string,
  phonemeIdMap: Record<string, number[]>,
): BigInt64Array {
  const blank = BigInt(phonemeIdMap._?.[0] ?? 0);
  const bos = BigInt(phonemeIdMap["^"]?.[0] ?? 1);
  const eos = BigInt(phonemeIdMap.$?.[0] ?? 2);
  const chars = Array.from(noaInputText);
  const tokens = new BigInt64Array(chars.length * 2 + 2);
  tokens.fill(blank);
  tokens[0] = bos;
  for (let i = 0; i < chars.length; i += 1) {
    const id = phonemeIdMap[chars[i]]?.[0];
    if (id === undefined) {
      throw new Error(
        `Unknown Noa IPA symbol '${chars[i]}' in '${noaInputText}'`,
      );
    }
    tokens[i * 2 + 1] = BigInt(id);
  }
  tokens[tokens.length - 1] = eos;
  return tokens;
}

export function computeSyllableSampleSpans(
  sounds: readonly CharRange[],
  frameEnds: ArrayLike<number>,
  hopLength: number,
  cueOffsetSamples = 0,
): SampleSpan[] {
  return sounds.map((s) => {
    const startIdx = noaFrameIndex(s.start);
    const endIdx = noaFrameIndex(s.end);
    const start =
      cueOffsetSamples +
      Math.trunc(Number(frameEnds[startIdx] ?? 0)) * hopLength;
    const end =
      cueOffsetSamples + Math.trunc(Number(frameEnds[endIdx] ?? 0)) * hopLength;
    return { start, end: Math.max(start + 1, end) };
  });
}

export function decodeS16LeToFloat32(bytes: ArrayBuffer): Float32Array {
  const view = new DataView(bytes);
  const len = Math.floor(bytes.byteLength / 2);
  const out = new Float32Array(len);
  for (let i = 0; i < len; i += 1) {
    out[i] = view.getInt16(i * 2, true) / 32768;
  }
  return out;
}

/**
 * Normalize model float output to 29,500 / 32,768 peak, prepend optional cue,
 * and boost quiet closed-mouth hums on `___` blanks with 10 ms edge fades.
 */
export function postProcessNoaWaveform(
  rawAudio: Float32Array,
  text: string,
  syllables: readonly CharRange[],
  spans: readonly SampleSpan[],
  cueSamples?: Float32Array | null,
): Float32Array {
  let peak = 0;
  for (let i = 0; i < rawAudio.length; i += 1) {
    const a = Math.abs(rawAudio[i]);
    if (a > peak) peak = a;
  }
  const targetPeak = 29_500 / 32_768;
  const normScale = peak > 0 && Number.isFinite(peak) ? targetPeak / peak : 1;

  const offset = cueSamples?.length ?? 0;
  const out = new Float32Array(offset + rawAudio.length);
  if (cueSamples) out.set(cueSamples, 0);
  for (let i = 0; i < rawAudio.length; i += 1) {
    out[offset + i] = rawAudio[i] * normScale;
  }

  if (text.includes("___")) {
    const fade = Math.floor(VOICE_SAMPLE_RATE / 100); // 10 ms
    for (let idx = 0; idx < syllables.length && idx < spans.length; idx += 1) {
      const sylText = text.slice(syllables[idx].start, syllables[idx].end);
      if (!sylText.includes("___")) continue;
      const span = spans[idx];
      const first = Math.max(0, span.start);
      const last = Math.min(out.length - 1, span.end - 1);
      let spanPeak = 0;
      for (let i = first; i <= last; i += 1) {
        const a = Math.abs(out[i]);
        if (a > spanPeak) spanPeak = a;
      }
      if (spanPeak > 0 && spanPeak < targetPeak) {
        const gain = Math.min(2.55, targetPeak / spanPeak);
        for (let i = first; i <= last; i += 1) {
          const edge = Math.min(i - first, last - i, fade);
          const scale = 1 + (gain - 1) * (Math.max(0, edge) / fade);
          out[i] = Math.max(-1, Math.min(1, out[i] * scale));
        }
      }
    }
  }
  return out;
}

/**
 * Stage completion plays first 760 ms of applause at 80% gain with 160 ms fade-out;
 * final game completion plays the full recording.
 */
export function buildApplauseSamples(
  fullApplause: Float32Array,
  kind: "STAGE" | "GAME",
): Float32Array {
  if (kind === "GAME") return fullApplause;
  const size = Math.min(
    fullApplause.length,
    Math.floor((VOICE_SAMPLE_RATE * 760) / 1000),
  );
  const fade = Math.floor((VOICE_SAMPLE_RATE * 160) / 1000);
  const out = new Float32Array(size);
  for (let i = 0; i < size; i += 1) {
    const gain = 0.8 * Math.min(1, (size - 1 - i) / fade);
    out[i] = fullApplause[i] * gain;
  }
  return out;
}

/** The slower of the two speeds that a repeated language prompt alternates between. */
export const SLOW_SPEED = 0.667;

/**
 * Changes the speed of speech without changing its pitch. Each 30 ms window is taken from the
 * place near its nominal position that best continues the previous window (WSOLA).
 */
export function changeSpeed(
  samples: Float32Array,
  speed: number,
): Float32Array {
  const hop = Math.round(VOICE_SAMPLE_RATE * 0.015);
  const reach = Math.round(VOICE_SAMPLE_RATE * 0.008);
  const length = Math.floor(samples.length / speed);
  if (speed === 1 || length < 4 * hop) return samples;
  const at = (i: number) => samples[i] ?? 0;
  const out = new Float32Array(length);
  out.set(samples.subarray(0, hop));
  let previous = 0;
  for (let to = hop; to < length; to += hop) {
    // Without a change of speed, this is what would have been heard next.
    const natural = previous + hop;
    const nominal = Math.round(to * speed);
    let from = nominal;
    let best = Number.NEGATIVE_INFINITY;
    for (
      let start = Math.max(0, nominal - reach);
      start <= nominal + reach;
      start += 2
    ) {
      let match = 0;
      let energy = 1e-6;
      for (let i = 0; i < hop; i += 3) {
        const sample = at(start + i);
        match += sample * at(natural + i);
        energy += sample * sample;
      }
      const score = match / Math.sqrt(energy);
      if (score > best) {
        best = score;
        from = start;
      }
    }
    for (let i = 0; i < hop && to + i < length; i += 1) {
      const blend = 0.5 - 0.5 * Math.cos((Math.PI * i) / hop);
      out[to + i] = at(natural + i) * (1 - blend) + at(from + i) * blend;
    }
    previous = from;
  }
  return out;
}

export function syllableIndexAtSample(
  spans: readonly SampleSpan[],
  sample: number,
): number | null {
  for (let i = 0; i < spans.length; i += 1) {
    if (sample >= spans[i].start && sample < spans[i].end) return i;
  }
  return null;
}
