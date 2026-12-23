import { gain } from './actions';
import { MAP, type Cost } from './balance';
import { clockAt, seaLevel } from './clock';
import { heightAt, tileHeight } from './island';
import { mainland } from './path';
import { makeRng, nextRandom } from './rng';
import type { Game, GameEvent, World } from './state';

/** Ein Fischschwarm nah am Ufer. Der letzte Fisch darin ist der dickste. */
export interface Shoal { x: number; y: number; left: number }
/** Die ausgeworfene Angel: wann es beißt und welchem Schwarm sie gilt. */
export interface Line { x: number; y: number; shoal: number; fromX: number; fromY: number; castAt: number; biteAt: number; bit?: boolean }
export type Catch = 'fish' | 'big' | 'junk';

export const FISHING = {
  from: 4, shoals: 2, each: 3, reach: 3.6, wade: 0.35,
  /** Wartezeit bis zum Biss und wie lange man danach zum Ziehen hat. */
  waitMin: 1.1, waitMore: 1.9, window: 0.85, quick: 0.38,
  junk: 0.22, pause: 0.35,
  loot: { fish: { meat: 1 }, big: { meat: 2, nut: 1 }, junk: { wood: 4, fiber: 3 } } as Record<Catch, Cost>,
};

const roll = (g: Game) => { const [v, s] = nextRandom(g.rng); g.rng = s; return v; };
const wait = (g: Game) => g.time + FISHING.waitMin + roll(g) * FISHING.waitMore;

/** Schwarm in Wurfweite, solange man selbst nicht zu tief im Wasser steht. */
export function shoalNear(g: Game, w: World): number {
  const p = g.player;
  if (!g.shoals || seaLevel(w.island.def, g.time) - heightAt(w.island.heights, p.x, p.y) > FISHING.wade) return -1;
  let best = -1, near = FISHING.reach;
  g.shoals.forEach((s, i) => { const d = Math.hypot(s.x - p.x, s.y - p.y); if (s.left > 0 && d < near) { near = d; best = i; } });
  return best;
}

/** Zwei Stellen im flachen Wasser, vom Trockenen aus erreichbar. Eigener Zufall, damit die Insel sonst gleich bleibt. */
function schools(g: Game, w: World, day: number): Shoal[] {
  const sea = seaLevel(w.island.def, g.time), h = (x: number, y: number) => tileHeight(w.island.heights, x, y), rng = makeRng(g.seed ^ (0x51f15e + day * 977));
  const spots = new Map<number, Shoal>(), found: Shoal[] = [];
  for (const i of mainland(g, w)) {
    const x = i % MAP, y = Math.floor(i / MAP);
    if (h(x, y) < sea + 0.08) continue;
    for (const [dx, dy] of [[2, 0], [-2, 0], [0, 2], [0, -2]]) {
      const tx = x + dx, ty = y + dy, deep = tx < 2 || ty < 2 || tx > MAP - 3 || ty > MAP - 3 ? 0 : sea - h(tx, ty);
      if (deep > 0.3 && deep < 1.6) spots.set(ty * MAP + tx, { x: tx + 0.5, y: ty + 0.5, left: FISHING.each });
    }
  }
  const list = [...spots.values()], from = (s: Shoal) => Math.hypot(s.x - g.player.x, s.y - g.player.y);
  for (let n = 0; n < FISHING.shoals; n++) {
    // Der erste Schwarm steht in der Nähe, der zweite ein Stück weiter.
    const free = list.filter((s) => found.every((o) => Math.hypot(o.x - s.x, o.y - s.y) > 9)).sort((a, b) => from(a) - from(b));
    if (free.length) found.push(free[Math.floor(rng() * Math.min(free.length, n ? 60 : 12))]);
  }
  return found;
}

/** E am Ufer: auswerfen. Hängt die Angel schon im Wasser: ziehen. */
export function fish(g: Game, w: World): GameEvent[] {
  const p = g.player, line = g.line;
  if (!line) {
    const i = shoalNear(g, w);
    if (i < 0) return [];
    const s = g.shoals![i], a = roll(g) * 6.283;
    g.line = { x: s.x + Math.cos(a) * 0.3, y: s.y + Math.sin(a) * 0.2, shoal: i, fromX: p.x, fromY: p.y, castAt: g.time, biteAt: wait(g) };
    return [{ type: 'fish', what: 'cast', x: g.line.x, y: g.line.y }];
  }
  if (g.time - line.castAt < FISHING.pause) return [];
  g.line = undefined;
  if (g.time < line.biteAt) return [{ type: 'fish', what: 'early', x: line.x, y: line.y }];
  const s = g.shoals![line.shoal], last = --s.left === 0, got: Catch = last ? 'big' : roll(g) < FISHING.junk ? 'junk' : 'fish';
  // Wer sofort zieht, bekommt vom normalen Fang das Doppelte.
  const quick = !last && g.time - line.biteAt < FISHING.quick, items: Cost = {};
  for (const [k, n] of Object.entries(FISHING.loot[got])) items[k as keyof Cost] = n * (quick ? 2 : 1);
  gain(g, items);
  if (got !== 'junk') g.fished = (g.fished ?? 0) + 1;
  return [{ type: 'fish', what: got, quick, x: line.x, y: line.y }, { type: 'gain', x: p.x, y: p.y, items }];
}

/** Schwärme kommen am Morgen und ziehen mit der Flut weiter. */
export function fishing(g: Game, w: World, out: GameEvent[]) {
  if (g.mission) return;
  const def = w.island.def, c = clockAt(def, g.time), p = g.player, line = g.line;
  if (c.night) { g.shoals = undefined; g.line = undefined; return; }
  if (g.shoaled !== c.day && c.progress * def.daySeconds >= FISHING.from) { g.shoaled = c.day; g.shoals = schools(g, w, c.day); }
  if (!line) return;
  // Loslaufen, zuschlagen oder getroffen werden holt die Angel ein.
  if (Math.hypot(p.x - line.fromX, p.y - line.fromY) > 0.35 || p.swingAt > line.castAt || p.hurtAt > line.castAt) { g.line = undefined; return; }
  if (g.time < line.biteAt) return;
  if (!line.bit) { line.bit = true; out.push({ type: 'fish', what: 'bite', x: line.x, y: line.y }); return; }
  if (g.time > line.biteAt + FISHING.window) { line.bit = false; line.biteAt = wait(g); out.push({ type: 'fish', what: 'gone', x: line.x, y: line.y }); }
}
