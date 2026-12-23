import { MAP, OBJECTS, type ObjectKind } from './balance';
import type { ChestContent, IslandDef } from './islands';
import { makeRng } from './rng';
import type { SightId } from './sights';

export interface Island {
  def: IslandDef;
  seed: number;
  /** Höhen an den Feldecken, (MAP + 1)² Werte. */
  heights: Float32Array;
}

export interface MapObject {
  id: number;
  kind: ObjectKind;
  tx: number;
  ty: number;
  /** Bisherige Treffer. */
  hits: number;
  /** Beeren: Spielzeit, ab der wieder etwas dran ist. */
  readyAt: number;
  /** Aussehen, 0 bis 1. */
  look: number;
  holds?: ChestContent;
  /** Nur Sehenswürdigkeit: welche und ob es schon ein Foto gibt. */
  sight?: SightId;
  shot?: boolean;
}

const N = MAP + 1;

function noise(rng: () => number, cells: number): (x: number, y: number) => number {
  const size = cells + 2;
  const grid = Array.from({ length: size * size }, () => rng() * 2 - 1);
  const ease = (t: number) => t * t * (3 - 2 * t);
  return (x, y) => {
    const gx = (x / MAP) * cells, gy = (y / MAP) * cells;
    const ix = Math.floor(gx), iy = Math.floor(gy);
    const fx = ease(gx - ix), fy = ease(gy - iy);
    const at = (cx: number, cy: number) => grid[cy * size + cx];
    const top = at(ix, iy) * (1 - fx) + at(ix + 1, iy) * fx;
    const bottom = at(ix, iy + 1) * (1 - fx) + at(ix + 1, iy + 1) * fx;
    return top * (1 - fy) + bottom * fy;
  };
}

export function makeHeights(def: IslandDef, seed: number): Float32Array {
  const rng = makeRng(seed);
  const coarse = noise(rng, 5), fine = noise(rng, 12);
  const heights = new Float32Array(N * N);
  for (let y = 0; y < N; y++) {
    for (let x = 0; x < N; x++) {
      const dx = x - MAP / 2, dy = y - MAP / 2;
      const d = Math.hypot(dx, dy) / def.radius + coarse(x, y) * def.rough;
      const base = d < 0 ? def.peak : def.peak * (1 - Math.pow(d, 1.25));
      const h = base + fine(x, y) * 0.55;
      heights[y * N + x] = Math.max(-6, Math.min(def.peak, h));
    }
  }
  return heights;
}

export function heightAt(heights: Float32Array, x: number, y: number): number {
  if (x < 0 || y < 0 || x >= MAP || y >= MAP) return -6;
  const ix = Math.floor(x), iy = Math.floor(y), fx = x - ix, fy = y - iy;
  const i = iy * N + ix;
  return (heights[i] * (1 - fx) + heights[i + 1] * fx) * (1 - fy)
    + (heights[i + N] * (1 - fx) + heights[i + N + 1] * fx) * fy;
}

export const tileHeight = (heights: Float32Array, tx: number, ty: number) => heightAt(heights, tx + 0.5, ty + 0.5);

export const isLava = (island: Island, tx: number, ty: number) => island.def.lava !== undefined && tileHeight(island.heights, tx, ty) >= island.def.lava;

type Land = { tx: number; ty: number; h: number }[];
function landOf({ def, heights }: Pick<Island, 'def' | 'heights'>): Land {
  const land: Land = [], sea = def.seaLevels[0];
  for (let ty = 0; ty < MAP; ty++) {
    for (let tx = 0; tx < MAP; tx++) {
      const h = tileHeight(heights, tx, ty);
      if (h > sea + 0.15 && h < (def.lava ?? Infinity) - 0.2) land.push({ tx, ty, h });
    }
  }
  return land;
}
/** Start am Strand im Süden, dort schaut man auf die Insel hinauf. */
export function startOf(island: Pick<Island, 'def' | 'heights'>, land = landOf(island)): { x: number; y: number } {
  const beach = land.filter((t) => t.h < island.def.seaLevels[0] + 0.9);
  const spot = beach.reduce((a, b) => (b.ty - Math.abs(b.tx - MAP / 2) * 0.6 > a.ty - Math.abs(a.tx - MAP / 2) * 0.6 ? b : a));
  return { x: spot.tx + 0.5, y: spot.ty + 0.5 };
}

export function makeIsland(def: IslandDef, seed: number): { island: Island; objects: MapObject[]; start: { x: number; y: number } } {
  const heights = makeHeights(def, seed);
  const rng = makeRng(seed ^ 0x51ed270b);
  const land = landOf({ def, heights }), start = startOf({ def, heights }, land);

  const used = new Set<number>();
  const objects: MapObject[] = [];
  const free = (tx: number, ty: number, gap: number) => {
    for (let y = ty - gap; y <= ty + gap; y++) for (let x = tx - gap; x <= tx + gap; x++) if (used.has(y * MAP + x)) return false;
    return true;
  };
  const put = (kind: ObjectKind, tx: number, ty: number) => {
    const o: MapObject = { id: objects.length + 1, kind, tx, ty, hits: 0, readyAt: 0, look: rng() };
    objects.push(o);
    used.add(ty * MAP + tx);
    return o;
  };
  const scatter = (count: number, weight: (h: number) => number, kind: (h: number) => ObjectKind) => {
    for (let tries = 0, placed = 0; placed < count && tries < count * 60; tries++) {
      const t = land[Math.floor(rng() * land.length)];
      const near = Math.hypot(t.tx + 0.5 - start.x, t.ty + 0.5 - start.y);
      const k = kind(t.h);
      if (near < 2 || rng() > weight(t.h) || used.has(t.ty * MAP + t.tx)) continue;
      // Feste Hindernisse lassen immer ein Feld Platz, damit nie etwas zugewachsen ist.
      if (OBJECTS[k].solid && !free(t.tx, t.ty, 1)) continue;
      put(k, t.tx, t.ty);
      placed++;
    }
  };

  // Eine Kiste liegt immer tief unten: Die erste Flut holt sie.
  for (const [lo, hi, holds] of def.chests) {
    const options = land.filter((t) => t.h >= lo && t.h < hi && Math.hypot(t.tx - start.x, t.ty - start.y) > 9);
    const pool = options.length ? options : land;
    let t = pool[Math.floor(rng() * pool.length)];
    while (used.has(t.ty * MAP + t.tx)) t = land[Math.floor(rng() * land.length)];
    put('chest', t.tx, t.ty).holds = holds;
  }
  const c = def.counts;
  scatter(c.giant, (h) => (h < 3 ? 0.12 : 1), () => 'giant');
  scatter(c.obsidian, (h) => (h < 5 ? 0.08 : h < 7 ? 0.5 : 1), () => 'obsidian');
  scatter(c.tree, (h) => (h < 2.3 ? 0.4 : h < 6.5 ? 1 : 0.25), (h) => (h < 2.7 ? 'palm' : 'tree'));
  scatter(c.rock, (h) => (h < 2.5 ? 0.3 : h < 5.5 ? 0.35 : 1), () => 'rock');
  scatter(c.fiber, (h) => (h < 1.8 ? 0.2 : h < 6 ? 1 : 0.2), () => 'fiber');
  scatter(c.berry, (h) => (h < 2 ? 0.05 : h < 6 ? 1 : 0.3), () => 'berry');
  scatter(c.thicket, (h) => (h < 2 ? 0.15 : 1), () => 'thicket');
  if (c.bounce) scatter(c.bounce, (h) => (h < 1.6 ? 0 : 1), () => 'bounce');
  return { island: { def, seed, heights }, objects, start };
}
