export const hebrewRows = ["קראטוןםפ", "שדגכעיחלךף", "זסבהנמצתץ"];
export const englishRows = ["qwertyuiop", "asdfghjkl", "zxcvbnm"];

export interface Draft {
  draft: string;
  lockedLen: number;
  hasWrongChar: boolean;
}

export const emptyDraft: Draft = {
  draft: "",
  lockedLen: 0,
  hasWrongChar: false,
};

export function applyPrefixLockedTyping(
  target: string,
  prevLockedLen: number,
  proposedRaw: string,
  currentDraft: string,
): Draft {
  const letters = Array.from(target);
  const prefix = letters.slice(0, prevLockedLen).join("");
  const wrong = currentDraft !== prefix;
  const unchanged = {
    draft: currentDraft,
    lockedLen: prevLockedLen,
    hasWrongChar: wrong,
  };
  if (proposedRaw.length > 48) return unchanged;

  // Preserve Hebrew punctuation (e.g. maqaf) and a space within the model.
  const raw = proposedRaw.replace(/[\p{M}\u200E\u200F]/gu, "").trimStart();
  const proposal = target.startsWith(raw) ? raw : raw.trimEnd();
  if (wrong && proposal.length > prefix.length) return unchanged;
  if (!proposal.startsWith(prefix)) {
    return { draft: prefix, lockedLen: prevLockedLen, hasWrongChar: false };
  }
  const typed = Array.from(proposal);
  let lockedLen = prevLockedLen;
  while (lockedLen < typed.length && typed[lockedLen] === letters[lockedLen])
    lockedLen++;
  return {
    draft: typed.slice(0, lockedLen + 1).join(""),
    lockedLen,
    hasWrongChar: lockedLen < typed.length,
  };
}

/** Get just the accepted insertion, including replacements in the middle of a word. */
export function insertedText(previous: string, next: string): string {
  const before = Array.from(previous);
  const after = Array.from(next);
  let start = 0;
  while (start < before.length && before[start] === after[start]) start++;
  let end = 0;
  while (
    start + end < Math.min(before.length, after.length) &&
    before[before.length - end - 1] === after[after.length - end - 1]
  )
    end++;
  return after.slice(start, after.length - end).join("");
}
