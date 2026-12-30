import { shuffleArray } from "./hebrewCalendar";

const recentSignatures = new Map<string, string[]>();
const lastOpeners = new Map<string, string>();
const playedSubjects = new Map<string, { played: string[]; last: string[] }>();
const recentLayouts = new Map<string, number[]>();
let lastRandomGameId: string | null = null;

export const DealHistory = {
  /** Compare actual exercises, ignoring shuffles of their answer choices. */
  dealFreshRounds<T>(
    key: string,
    identify: (round: T) => string,
    produce: () => T[],
  ): T[] {
    const previous = lastOpeners.get(key);
    const history = recentSignatures.get(key) ?? [];
    let best: T[] = [];
    let bestIds: string[] = [];
    let bestScore = -1;
    // Usually a single deal suffices. Keep a changed sequence if the first exercise is fixed.
    for (let i = 0; i < 6; i++) {
      const rounds = produce();
      if (!rounds.length) continue;
      const ids = rounds.map(identify);
      const signature = JSON.stringify(ids);
      const score =
        (ids[0] === previous ? 0 : 3) +
        (signature === history.at(-1)
          ? 0
          : history.includes(signature)
            ? 1
            : 2);
      if (score > bestScore) {
        best = rounds;
        bestIds = ids;
        bestScore = score;
      }
      if (bestScore === 5) break;
    }
    if (bestIds.length) {
      lastOpeners.set(key, bestIds[0]);
      const signature = JSON.stringify(bestIds);
      recentSignatures.set(
        key,
        [...history.filter((s) => s !== signature), signature].slice(-4),
      );
    }
    return best;
  },

  dealFresh<T>(
    key: string,
    signature: (deal: T) => string,
    produce: () => T,
    attempts = 16,
    historyLimit = 4,
  ): T {
    const history = recentSignatures.get(key) ?? [];
    let best = produce();
    let bestSig = signature(best);
    for (let i = 0; i < attempts; i += 1) {
      if (!history.includes(bestSig)) break;
      const candidate = produce();
      const sig = signature(candidate);
      best = candidate;
      bestSig = sig;
    }
    const nextHistory = [
      ...history.filter((s) => s !== bestSig),
      bestSig,
    ].slice(-historyLimit);
    recentSignatures.set(key, nextHistory);
    return best;
  },

  /**
   * Draws the subjects of a deal, such as the district of a map.
   * A subject comes back only after all of the others were played.
   */
  pickSubjects<T>(
    key: string,
    items: readonly T[],
    identify: (item: T) => string,
    count: number,
    rng: () => number = Math.random,
  ): T[] {
    const { played, last } = playedSubjects.get(key) ?? {
      played: [],
      last: [],
    };
    const age = (item: T) => {
      const id = identify(item);
      return last.includes(id) ? 2 : played.includes(id) ? 1 : 0;
    };
    const chosen = shuffleArray([...items], rng)
      .sort((a, b) => age(a) - age(b))
      .slice(0, count);
    const ids = chosen.map(identify);
    if (ids.length)
      playedSubjects.set(key, {
        played: chosen.some(age) ? ids : [...played, ...ids],
        last: ids,
      });
    return chosen;
  },

  pickRandomGame<T extends { id: string }>(
    eligible: readonly T[],
    rng: () => number = Math.random,
  ): T | null {
    if (eligible.length === 0) return null;
    const unique = Array.from(new Map(eligible.map((g) => [g.id, g])).values());
    if (unique.length === 1) {
      lastRandomGameId = unique[0].id;
      return unique[0];
    }
    const filtered = unique.filter((g) => g.id !== lastRandomGameId);
    const picked = shuffleArray(
      filtered.length > 0 ? filtered : unique,
      rng,
    )[0];
    lastRandomGameId = picked.id;
    return picked;
  },

  previousLayout(key: string): number[] {
    return recentLayouts.get(key) ?? [];
  },

  recordLayout(key: string, order: number[]): void {
    recentLayouts.set(key, [...order]);
  },

  resetForTests(): void {
    lastOpeners.clear();
    recentSignatures.clear();
    playedSubjects.clear();
    recentLayouts.clear();
    lastRandomGameId = null;
  },
};
