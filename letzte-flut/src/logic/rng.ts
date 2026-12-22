/** Kleiner Zufallsgenerator (mulberry32). Der Zustand ist eine Zahl und lässt sich speichern. */
export function nextRandom(state: number): [value: number, state: number] {
  const s = (state + 0x6d2b79f5) | 0;
  let t = Math.imul(s ^ (s >>> 15), 1 | s);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return [((t ^ (t >>> 14)) >>> 0) / 4294967296, s];
}

export function makeRng(seed: number): () => number {
  let s = seed | 0;
  return () => {
    const [v, n] = nextRandom(s);
    s = n;
    return v;
  };
}
