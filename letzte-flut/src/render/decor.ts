import { MAP } from '../logic/balance';
import type { Island } from '../logic/island';
import { heightAt } from '../logic/island';
import { makeRng } from '../logic/rng';
import type { DecorKind } from './sprites';

/** Kleinkram auf dem Boden: Muscheln, Blumen, Kiesel. Reine Zierde, man läuft darüber. */
export interface Decor { x: number; y: number; h: number; kind: DecorKind; v: number; flip: boolean; size: number }

const KINDS: Record<Island['def']['look'], [upTo: number, share: number, kinds: DecorKind[]][]> = {
  beach: [[2, 0.2, ['shell', 'star', 'pebbles', 'pebbles', 'driftwood']], [6.9, 0.75, ['tuft', 'tuft', 'tuft', 'tuft', 'daisy', 'poppy', 'pebbles']], [99, 0.3, ['pebbles', 'tuft']]],
  jungle: [[1.7, 0.22, ['shell', 'pebbles', 'driftwood']], [3.9, 0.8, ['tuft', 'tuft', 'tuft', 'daisy', 'orchid']], [8.3, 0.8, ['fern', 'fern', 'tuft', 'mushroom', 'orchid', 'leaves', 'leaves']], [99, 0.3, ['pebbles', 'fern']]],
  glow: [[1.8, 0.25, ['shell', 'star', 'pebbles', 'glowcap']], [4.6, 0.8, ['bluetuft', 'bluetuft', 'bluetuft', 'starbloom', 'curl', 'glowcap', 'pebbles']], [8, 0.8, ['bluetuft', 'bluetuft', 'curl', 'curl', 'starbloom', 'glowcap', 'glowcap']], [99, 0.35, ['pebbles', 'glowcap']]],
  volcano: [[2, 0.3, ['pebbles', 'pebbles', 'bones', 'shell']], [3.4, 0.6, ['drytuft', 'drytuft', 'drytuft', 'pebbles', 'firelily']], [7.2, 0.4, ['pebbles', 'drytuft', 'bones', 'firelily', 'firelily', 'steam']], [99, 0.16, ['pebbles', 'steam']]],
};

/** Nach Zeilen sortiert, damit pro Bild nur die sichtbaren gezeichnet werden. */
export function makeDecor(island: Island): Decor[][] {
  const rng = makeRng(island.seed ^ 0x5eed), bands = KINDS[island.def.look];
  return Array.from({ length: MAP }, (_, row) => {
    const out: Decor[] = [];
    for (let col = 0; col < MAP; col++) {
      const x = col + rng(), y = row + rng(), h = heightAt(island.heights, x, y), pick = rng(), kindAt = rng(), v = Math.floor(rng() * 3), flip = rng() < 0.5, size = 0.8 + rng() * 0.45;
      // In Grüppchen statt gleichmäßig verstreut, damit freie Flächen bleiben.
      const lush = Math.sin(x * 0.55 + island.seed) + Math.sin(y * 0.62 - x * 0.2) > 0.1 ? 0.85 : 0.18;
      const [, share, kinds] = bands.find(([upTo]) => h < upTo)!;
      if (h > 0.1 && h < (island.def.lava ?? 99) - 0.5 && pick < share * lush) out.push({ x, y, h, kind: kinds[Math.floor(kindAt * kinds.length)], v, flip, size });
    }
    return out.sort((a, b) => a.y - b.y);
  });
}
