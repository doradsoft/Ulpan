import { shuffleArray } from "./hebrewCalendar";

const recentSignatures = new Map<string, string[]>();
const recentLayouts = new Map<string, number[]>();
let lastRandomGameId: string | null = null;

export const DealHistory = {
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
    recentSignatures.clear();
    recentLayouts.clear();
    lastRandomGameId = null;
  },
};
