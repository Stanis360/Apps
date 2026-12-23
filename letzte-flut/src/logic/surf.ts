import { gain } from './actions';
import { DEEP, MAP, type Cost } from './balance';
import { clockAt, seaLevel } from './clock';
import { heightAt } from './island';
import { makeRng } from './rng';
import type { Game, GameEvent, World } from './state';

/** Treibgut draußen im Wasser, jeden Tag neu. */
export interface Flotsam { id: number; x: number; y: number; kind: FlotsamKind }
export type FlotsamKind = 'planks' | 'net' | 'lunch' | 'nuts';
/** Ein Hai zieht seine Kreise, sobald jemand länger draußen ist. */
export interface Shark { x: number; y: number; angle: number; restUntil: number; leaving?: boolean }

export const SURF = {
  /** Tempo gegenüber Laufen, mit Knallnuss-Antrieb mehr. Das Brett zieht nach: grip sagt, wie schnell es die Richtung annimmt. */
  speed: 1.75, rocket: 1.35, grip: 2.6,
  crates: 6, reach: 0.95,
  loot: { planks: { wood: 7 }, net: { fiber: 7 }, lunch: { berry: 2, meat: 2 }, nuts: { nut: 2 } } as Record<FlotsamKind, Cost>,
  shark: { after: 5, deep: 1.1, from: 10, speed: 5.6, turn: 1.7, reach: 0.75, bite: 14, rest: 2.6 },
};
const KINDS: FlotsamKind[] = ['planks', 'net', 'planks', 'lunch', 'net', 'nuts'];

const depthOf = (g: Game, w: World, x: number, y: number) => seaLevel(w.island.def, g.time) - heightAt(w.island.heights, x, y);
/** Steht der Spieler auf dem Brett? Nachts ist Baden verboten, dann hilft es nicht. */
export const surfing = (g: Game, w: World) => g.tools.includes('board') && !clockAt(w.island.def, g.time).night && depthOf(g, w, g.player.x, g.player.y) > DEEP;

function adrift(g: Game, w: World, day: number): Flotsam[] {
  const rng = makeRng(g.seed ^ (0x7a31c + day * 613)), found: Flotsam[] = [];
  for (let tries = 0; tries < 900 && found.length < SURF.crates; tries++) {
    const x = 3 + rng() * (MAP - 6), y = 3 + rng() * (MAP - 6), d = depthOf(g, w, x, y);
    if (d < 0.95 || d > (tries < 500 ? 2.6 : 9) || found.some((o) => Math.hypot(o.x - x, o.y - y) < (tries < 500 ? 11 : 5))) continue;
    found.push({ id: g.nextId++, x, y, kind: KINDS[found.length % KINDS.length] });
  }
  return found;
}

/** Treibgut, Hai und alles, was sonst auf dem Wasser passiert. bite trifft den Spieler und sagt, ob es geklappt hat. */
export function surf(g: Game, w: World, dt: number, bite: () => boolean, out: GameEvent[]): void {
  const c = clockAt(w.island.def, g.time), p = g.player, deep = depthOf(g, w, p.x, p.y);
  if (c.night) { g.flotsam = undefined; if (g.shark) g.shark.leaving = true; }
  else if (g.floated !== c.day) { g.floated = c.day; g.flotsam = adrift(g, w, c.day); }
  const hit = g.flotsam?.find((o) => Math.hypot(o.x - p.x, o.y - p.y) < SURF.reach);
  if (hit) {
    g.flotsam = g.flotsam!.filter((o) => o !== hit);
    g.salvaged = (g.salvaged ?? 0) + 1;
    gain(g, SURF.loot[hit.kind]);
    out.push({ type: 'flotsam', x: hit.x, y: hit.y }, { type: 'gain', x: hit.x, y: hit.y, items: SURF.loot[hit.kind] });
  }

  const S = SURF.shark;
  g.afloat = deep > S.deep && !c.night ? (g.afloat ?? 0) + dt : 0;
  if (!g.shark && g.afloat > S.after) {
    for (let i = 0; i < 24 && !g.shark; i++) {
      const a = (i * 2.4 + g.time) % 6.283, x = p.x + Math.cos(a) * S.from, y = p.y + Math.sin(a) * S.from;
      if (x > 1 && y > 1 && x < MAP - 1 && y < MAP - 1 && depthOf(g, w, x, y) > S.deep) { g.shark = { x, y, angle: a + Math.PI, restUntil: 0 }; out.push({ type: 'shark', x, y, what: 'comes' }); }
    }
  }
  const s = g.shark;
  if (!s) return;
  const far = Math.hypot(p.x - s.x, p.y - s.y), hunts = !s.leaving && g.afloat > 0 && g.time > s.restUntil;
  // Er schwimmt immer vorwärts und lenkt nur langsam: Wer Haken schlägt, entkommt.
  const want = hunts ? Math.atan2(p.y - s.y, p.x - s.x) : s.angle + 0.9, gap = Math.atan2(Math.sin(want - s.angle), Math.cos(want - s.angle));
  s.angle += Math.max(-S.turn * dt, Math.min(S.turn * dt, gap));
  const v = S.speed * (hunts ? 1 : 0.5) * dt, nx = s.x + Math.cos(s.angle) * v, ny = s.y + Math.sin(s.angle) * v;
  if (nx > 0.5 && ny > 0.5 && nx < MAP - 0.5 && ny < MAP - 0.5 && depthOf(g, w, nx, ny) > 0.8) { s.x = nx; s.y = ny; }
  else s.angle += 2.8 * dt;
  if (hunts && far < S.reach) { s.restUntil = g.time + S.rest; if (bite()) out.push({ type: 'shark', x: s.x, y: s.y, what: 'bite' }); }
  if ((s.leaving || g.afloat === 0) && far > 13) g.shark = undefined;
}
