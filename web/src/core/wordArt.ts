import reviewedForms from "../../public/generated/data/word_art.json";

type Pictures = Readonly<Record<string, string>>;

/** Only explicitly reviewed forms may name an image. Prefixes remain part of each word. */
export function wordPictures(
  text: string,
  forms: Pictures = reviewedForms,
): string[] {
  const clean = text
    .normalize("NFD")
    .replace(/[\p{M}|]/gu, "")
    .trim();
  const tokens = clean.match(/[\p{L}\p{N}]+/gu);
  if (!tokens) return [];
  for (const key of [clean, tokens.join(" ")]) {
    if (Object.hasOwn(forms, key)) return [forms[key]];
  }
  const stems = new Set<string>();
  for (const token of tokens) {
    if (Object.hasOwn(forms, token)) stems.add(forms[token]);
    if (stems.size === 2) break;
  }
  return [...stems];
}

export function answerPictures(
  choices: readonly string[],
  forms: Pictures = reviewedForms,
): string[] {
  if (choices.some((text) => text.length > 30)) return [];
  const pictures = choices.map((text) => wordPictures(text, forms)[0]);
  return pictures.every(Boolean) ? pictures : [];
}
