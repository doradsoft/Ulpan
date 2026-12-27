import type { CharRange } from "../core/reading";
import type { SampleSpan } from "./noaMath";

export interface SynthesizeRequest {
  type: "synthesize";
  requestId: number;
  text: string;
  ipa: string;
  speaker: string;
  syllables: CharRange[];
  sounds: CharRange[];
  cue?: string;
}

export interface ReleaseRequest {
  type: "release";
}

export type WorkerRequest = SynthesizeRequest | ReleaseRequest;

export interface SynthesizeResponse {
  type: "result";
  requestId: number;
  speaker?: string;
  samples: Float32Array | null;
  spans: SampleSpan[];
  error?: string;
}
