import { type Page, expect, test } from "./test";

export async function monitorSpeech(
  page: Page,
  options?: { suspendAt: number },
) {
  test.setTimeout(75_000);
  type AudioTrace = {
    requests: { speaker: string; text: string }[];
    playback: {
      peak: number;
      length: number;
      rate: number;
      state: string;
      stopped: boolean;
    }[];
  };
  await page.addInitScript((suspendAt) => {
    Object.defineProperty(window, "speechSynthesis", { value: undefined });
    const trace: AudioTrace = { requests: [], playback: [] };
    Object.assign(window, { audioTrace: trace });
    // Observe the actual worker and audio graph without replacing synthesis.
    const send = Worker.prototype.postMessage;
    Worker.prototype.postMessage = function (this: Worker, ...args: unknown[]) {
      const msg = args[0] as { type: string; speaker: string; text: string };
      if (msg?.type === "synthesize")
        trace.requests.push({ speaker: msg.speaker, text: msg.text });
      Reflect.apply(send, this, args);
    };
    const start = AudioBufferSourceNode.prototype.start;
    AudioBufferSourceNode.prototype.start = function (...args) {
      start.apply(this, args);
      if (!this.buffer) return;
      Object.assign(window, { speechContext: this.context });
      const samples = this.buffer.getChannelData(0);
      let peak = 0;
      for (const sample of samples) peak = Math.max(peak, Math.abs(sample));
      const clip = {
        peak,
        length: samples.length,
        rate: this.buffer.sampleRate,
        state: this.context.state,
        stopped: false,
      };
      trace.playback.push(clip);
      // Hold the real source open for an interruption test, even on a slow runner.
      if (
        trace.playback.length === suspendAt &&
        this.context instanceof AudioContext
      )
        void this.context.suspend();
      const stop = this.stop.bind(this);
      this.stop = (when) => {
        clip.stopped = true;
        stop(when);
      };
    };
  }, options?.suspendAt);
  const resume = () =>
    page.evaluate(() =>
      (
        window as unknown as { speechContext: AudioContext }
      ).speechContext.resume(),
    );
  const trace = () =>
    page.evaluate(
      () => (window as unknown as { audioTrace: AudioTrace }).audioTrace,
    );
  const played = (count: number) =>
    expect
      .poll(async () => (await trace()).playback.length, { timeout: 25_000 })
      .toBe(count);
  return { trace, played, resume };
}
