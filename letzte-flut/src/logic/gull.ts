import type { Cost } from './balance';
import { MAP } from './balance';
import { clockAt, seaLevel } from './clock';
import { tileHeight } from './island';
import { mainland, tilesOf } from './path';
import { makeRng } from './rng';
import type { Crab, Game, GameEvent, World } from './state';

/** Kevin, die Möwe: Wer ihn füttert, hat für diese Insel einen Helfer. Er holt Beute und stürzt sich auf Angreifer. */
export interface Gull { x: number; y: number; tame: boolean;
  /** Beute im Schnabel. */
  load?: number;
  /** Nächster Sturzflug frühestens dann. */
  peckAt: number; left: boolean; seen?: boolean; day: number }
export const GULL = { food: { berry: 2 } as Cost, reach: 1.7, speed: 7, sees: 13, peck: 10, peckRange: 4.6, peckEvery: 4, from: 6 };

export const gullNear = (g: Game) => !!g.gull && !g.gull.tame && Math.hypot(g.gull.x - g.player.x, g.gull.y - g.player.y) < GULL.reach;

/** Ein freies Feld in der Nähe, für jeden Tag ein anderes. Eigener Zufall, damit die Insel sonst gleich bleibt. */
function perch(g: Game, w: World, day: number): { x: number; y: number } | null {
  const sea = seaLevel(w.island.def, g.time), { solid, barrier } = tilesOf(g, w), rng = makeRng(g.seed ^ (0x6b43a9b5 + day)), list: number[] = [];
  for (const i of mainland(g, w)) {
    const x = i % MAP, y = Math.floor(i / MAP), d = Math.hypot(x + 0.5 - g.player.x, y + 0.5 - g.player.y);
    if (d > 3 && d < 6.5 && tileHeight(w.island.heights, x, y) > sea + 0.2 && !solid.has(i) && !barrier.has(i)) list.push(i);
  }
  if (!list.length) return null;
  const i = list[Math.floor(rng() * list.length)];
  return { x: (i % MAP) + 0.5, y: Math.floor(i / MAP) + 0.5 };
}

export function moveGull(g: Game, w: World, dt: number, out: GameEvent[], hit: (c: Crab, amount: number) => void) {
  if (g.mission) return;
  const p = g.player, now = clockAt(w.island.def, g.time);
  if (!g.gull) {
    // Er sucht sich seinen Platz erst, wenn man angekommen ist, und nie bei Nacht.
    if (now.night || g.rush || now.progress * w.island.def.daySeconds < GULL.from) return;
    const at = perch(g, w, now.day);
    if (at) g.gull = { ...at, tame: false, peckAt: 0, left: at.x > p.x, day: now.day };
    return;
  }
  const q = g.gull;
  if (!q.tame) {
    if (now.night) { g.gull = undefined; return; }
    if (!q.seen && Math.hypot(q.x - p.x, q.y - p.y) < 6.5) { q.seen = true; if (q.day === 0) out.push({ type: 'gull', what: 'seen' }); }
    return;
  }
  let to = { x: p.x + (q.left ? 1.1 : -1.1), y: p.y - 0.5 };
  const load = q.load !== undefined ? g.drops.find((d) => d.id === q.load) : undefined;
  if (!load) q.load = undefined;
  const near = (o: { x: number; y: number }) => Math.hypot(o.x - p.x, o.y - p.y);
  const foe = !load && g.time > q.peckAt ? g.crabs.filter((c) => c.hp > 0 && !c.leaving && c.kind !== 'gold' && !c.guard && near(c) < GULL.peckRange).sort((a, b) => near(a) - near(b))[0] : undefined;
  const find = load || foe ? undefined : g.drops.filter((d) => near(d) > 1.6 && near(d) < GULL.sees).sort((a, b) => near(a) - near(b))[0];
  if (load) to = p;
  else if (foe) to = foe;
  else if (find) to = find;
  const dx = to.x - q.x, dy = to.y - q.y, d = Math.hypot(dx, dy), step = Math.min(d, GULL.speed * (foe ? 1.5 : 1) * dt * Math.min(1, 0.25 + d));
  if (d > 0.01) { q.x += (dx / d) * step; q.y += (dy / d) * step; }
  if (Math.abs(dx) > 0.25) q.left = dx < 0;
  if (foe && d < 0.5) {
    q.peckAt = g.time + GULL.peckEvery;
    hit(foe, GULL.peck);
    out.push({ type: 'gull', what: 'peck' });
  } else if (find && d < 0.4) q.load = find.id;
  // Die Beute hängt am Schnabel. Beim Spieler wird sie ganz normal aufgehoben.
  if (load) { load.x = q.x; load.y = q.y; }
}
