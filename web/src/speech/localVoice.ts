/** Never use the browser's default voice. It may send the prompt off device. */
export function localVoice(
  voices: readonly SpeechSynthesisVoice[],
  locale: string,
): SpeechSynthesisVoice | undefined {
  const tag = locale.toLowerCase();
  const language = tag.split("-")[0];
  const local = voices.filter((voice) => voice.localService);
  return (
    local.find((voice) => voice.lang.toLowerCase() === tag) ??
    local.find(
      (voice) => voice.lang.toLowerCase().split(/[-_]/)[0] === language,
    )
  );
}

/** A browser may populate its voice list asynchronously on the first request. */
export function speakOnDevice(
  text: string,
  locale: string,
  unavailable: () => void,
  speed = 1,
  onStart?: () => void,
): () => void {
  const synth = window.speechSynthesis;
  if (!synth || !window.SpeechSynthesisUtterance) {
    unavailable();
    return () => {};
  }
  let utterance: SpeechSynthesisUtterance | undefined;
  let timer: number | undefined;
  const stopWaiting = () => {
    window.clearTimeout(timer);
    synth.removeEventListener("voiceschanged", play);
  };
  function play() {
    stopWaiting();
    const voice = localVoice(synth.getVoices(), locale);
    if (!voice) {
      unavailable();
      return;
    }
    utterance = new SpeechSynthesisUtterance(text);
    utterance.voice = voice;
    utterance.lang = voice.lang;
    utterance.rate = 0.85 * speed;
    utterance.onstart = () => onStart?.();
    utterance.onend = () => {
      utterance = undefined;
    };
    utterance.onerror = () => {
      utterance = undefined;
      unavailable();
    };
    synth.speak(utterance);
  }
  if (synth.getVoices().length) play();
  else {
    synth.addEventListener("voiceschanged", play);
    timer = window.setTimeout(play, 1500);
  }
  return () => {
    stopWaiting();
    if (!utterance) return;
    utterance.onerror = null;
    utterance.onend = null;
    synth.cancel();
  };
}
