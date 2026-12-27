import * as ort from "/generated/ort/ort.wasm.min.mjs";

const VOICE_SAMPLE_RATE = 22_050;
const NOA_SCALES = [0.45, 1.5, 0.35];
const ENGLISH_SCALES = [0.45, 1.22, 0.35];

function buildNoaInputText(text, ipa, speaker = "noa") {
  const punct = text.trimEnd().endsWith("?") ? "?" : ".";
  // Preserve the last consonant of a short English word before the pause.
  const tail = speaker === "ljspeech" && !ipa.includes(" ") ? " " : "";
  return ` ${ipa}${tail}${punct}`;
}

function noaFrameIndex(ipaOffset) {
  return 2 * (1 + ipaOffset);
}

function tokenizeNoaInput(noaInputText, phonemeIdMap) {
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
      throw new Error(`Unknown Noa IPA symbol '${chars[i]}' in '${noaInputText}'`);
    }
    tokens[i * 2 + 1] = BigInt(id);
  }
  tokens[tokens.length - 1] = eos;
  return tokens;
}

function computeSyllableSampleSpans(sounds, frameEnds, hopLength, cueOffsetSamples = 0) {
  return sounds.map((s) => {
    const startIdx = noaFrameIndex(s.start);
    const endIdx = noaFrameIndex(s.end);
    const start = cueOffsetSamples + Math.trunc(Number(frameEnds[startIdx] ?? 0)) * hopLength;
    const end = cueOffsetSamples + Math.trunc(Number(frameEnds[endIdx] ?? 0)) * hopLength;
    return { start, end: Math.max(start + 1, end) };
  });
}

function decodeS16LeToFloat32(bytes) {
  const view = new DataView(bytes);
  const len = Math.floor(bytes.byteLength / 2);
  const out = new Float32Array(len);
  for (let i = 0; i < len; i += 1) {
    out[i] = view.getInt16(i * 2, true) / 32768;
  }
  return out;
}

function postProcessNoaWaveform(rawAudio, text, syllables, spans, cueSamples) {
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
    const fade = Math.floor(VOICE_SAMPLE_RATE / 100);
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

let sessionPromise = null;
const cueCache = new Map();

async function fetchCachedOrNetwork(url) {
  if ("caches" in self) {
    try {
      const cache = await caches.open("ulpan-voice");
      const hit = await cache.match(url);
      if (hit) return await hit.arrayBuffer();
      const resp = await fetch(url);
      if (resp.ok) {
        await cache.put(url, resp.clone());
        return await resp.arrayBuffer();
      }
    } catch {
      // Fall back to direct fetch below
    }
  }
  const resp = await fetch(url);
  if (!resp.ok) throw new Error(`HTTP ${resp.status} loading ${url}`);
  return await resp.arrayBuffer();
}

async function loadCue(name) {
  const existing = cueCache.get(name);
  if (existing) return existing;
  const buf = await fetchCachedOrNetwork(`/generated/audio/${name}`);
  const decoded = decodeS16LeToFloat32(buf);
  cueCache.set(name, decoded);
  return decoded;
}

async function ensureSession() {
  if (sessionPromise) return sessionPromise;
  sessionPromise = (async () => {
    ort.env.wasm.wasmPaths = "/generated/ort/";
    ort.env.wasm.simd = true;
    const isolated = typeof self.crossOriginIsolated === "boolean" && self.crossOriginIsolated;
    const cores = typeof navigator !== "undefined" ? navigator.hardwareConcurrency || 2 : 2;
    ort.env.wasm.numThreads = isolated ? Math.min(4, Math.max(1, cores)) : 1;

    const [configBuf, modelBuf] = await Promise.all([
      fetchCachedOrNetwork("/generated/audio/noa.json"),
      fetchCachedOrNetwork("/generated/audio/noa.onnx"),
    ]);
    const config = JSON.parse(new TextDecoder().decode(configBuf));
    const session = await ort.InferenceSession.create(modelBuf, {
      executionProviders: ["wasm"],
      graphOptimizationLevel: "all",
    });
    return { session, config };
  })();
  try {
    return await sessionPromise;
  } catch (err) {
    sessionPromise = null;
    throw err;
  }
}

let queue = Promise.resolve();

self.onmessage = (event) => {
  const msg = event.data;
  if (msg.type === "release") {
    queue = queue.then(async () => {
      if (sessionPromise) {
        try {
          const { session } = await sessionPromise;
          await session.release();
        } catch {
          // Ignore release errors
        }
        sessionPromise = null;
      }
    });
    return;
  }

  queue = queue.then(async () => {
    try {
      const [{ session, config }, cueSamples] = await Promise.all([
        ensureSession(),
        msg.cue ? loadCue(msg.cue) : Promise.resolve(null),
      ]);
      const inputText = buildNoaInputText(msg.text, msg.ipa, msg.speaker);
      const tokens = tokenizeNoaInput(inputText, config.phoneme_id_map);
      // Older pages omit the speaker and only request Hebrew.
      const speaker = msg.speaker ?? "noa";
      const sid = config.speaker_id_map[speaker];
      if (!Number.isInteger(sid) || sid < 0 || sid >= config.num_speakers) {
        throw new Error(`Unknown speech model speaker: ${speaker}`);
      }
      const scales = speaker === "ljspeech" ? ENGLISH_SCALES : NOA_SCALES;
      const feeds = {
        input: new ort.Tensor("int64", tokens, [1, tokens.length]),
        input_lengths: new ort.Tensor("int64", BigInt64Array.from([BigInt(tokens.length)]), [1]),
        sid: new ort.Tensor("int64", BigInt64Array.from([BigInt(sid)]), [1]),
        scales: new ort.Tensor("float32", Float32Array.from(scales), [3]),
      };

      const results = await session.run(feeds);
      const rawOutput = results.output?.data;
      const frameEnds = results.frame_ends?.data;
      if (!rawOutput || !frameEnds) {
        throw new Error("Missing output or frame_ends tensor from noa.onnx");
      }

      const spans = computeSyllableSampleSpans(
        msg.sounds,
        frameEnds,
        config.hop_length,
        cueSamples?.length ?? 0,
      );
      const samples = postProcessNoaWaveform(
        rawOutput,
        msg.text,
        msg.syllables,
        spans,
        cueSamples,
      );
      self.postMessage(
        {
          type: "result",
          requestId: msg.requestId,
          speaker,
          samples,
          spans,
        },
        [samples.buffer],
      );
    } catch (err) {
      self.postMessage({
        type: "result",
        requestId: msg.requestId,
        samples: null,
        spans: [],
        error: err instanceof Error ? err.message : String(err),
      });
    }
  });
};
