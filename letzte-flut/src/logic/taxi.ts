import type { Cost } from './balance';
import { clockAt } from './clock';
import type { Crab, Game, GameEvent, World } from './state';
import { spot } from './visits';

/** Krabbentaxi: wartet jeden Tag irgendwo, kostet Beeren und rennt alles um, was im Weg steht. Es bleibt auch über Nacht. */
export const TAXI = {
  cost: { berry: 3 } as Cost, seconds: 40, speed: 1.75, reach: 1.7, near: 6, far: 17, from: 0.32,
  /** Wer im Weg steht, bekommt das ab und fliegt zur Seite. Derselbe erst nach einer kurzen Pause wieder. */
  damage: 30, boss: 14, again: 0.7, body: 0.8, throwSeconds: 0.26,
  /** Hoch auf dem Panzer tut alles nur halb so weh. */
  armor: 0.5,
};
/** Fahrt ohne Ende, für die Mission. */
export const SHIFT = 1e9;
export interface Ride { until: number; hits: number }

export const taxiNear = (g: Game) => !!g.taxi && !g.ride && Math.hypot(g.taxi.x - g.player.x, g.taxi.y - g.player.y) < TAXI.reach;

/** Jeden Tag ein neuer Standplatz. In Missionen und am allerersten Tag der Geschichte nicht. */
export function placeTaxi(g: Game, w: World, out: GameEvent[]) {
  const c = clockAt(w.island.def, g.time);
  if (g.mission || g.taxiDay === c.day || c.night || c.progress < TAXI.from || (c.day === 0 && g.islandIndex === 0 && !g.trip)) return;
  g.taxiDay = c.day;
  g.taxi = undefined;
  // Der Zufall des Spiels bleibt unberührt.
  const keep = g.rng;
  g.rng = (g.seed ^ (0x7a81 + c.day * 7919)) >>> 0;
  const at = spot(g, w, TAXI.near, TAXI.far, 0.15, 2.4) ?? spot(g, w, 2.5, 30, 0.1, 6);
  g.rng = keep;
  if (!at) return;
  g.taxi = { x: at.tx + 0.5, y: at.ty + 0.5 };
  out.push({ type: 'taxi', what: 'here', x: g.taxi.x, y: g.taxi.y });
}

export function board(g: Game): GameEvent[] {
  const { x, y } = g.taxi!;
  g.taxi = undefined;
  g.ride = { until: g.time + TAXI.seconds, hits: 0 };
  g.player.x = x; g.player.y = y;
  return [{ type: 'taxi', what: 'board', x, y }];
}

/** Während der Fahrt: umrennen, was im Weg ist. Danach steigt man ab. */
export function drive(g: Game, radius: (c: Crab) => number, strike: (c: Crab, amount: number) => void, out: GameEvent[]) {
  const r = g.ride, p = g.player;
  if (!r) return;
  if (g.time >= r.until) { g.ride = undefined; out.push({ type: 'taxi', what: 'end', x: p.x, y: p.y }); return; }
  if (!p.moving) return;
  for (const c of g.crabs) {
    if (c.hp <= 0 || c.leaving || g.time - (c.rammed ?? -9) < TAXI.again || Math.hypot(c.x - p.x, c.y - p.y) > TAXI.body + radius(c)) continue;
    c.rammed = g.time;
    r.hits++;
    if (g.mission?.id === 'cab') g.mission.found++;
    g.bestRide = Math.max(g.bestRide ?? 0, r.hits);
    if (c.kind !== 'boss' && c.kind !== 'jelly') c.flung = { to: Math.atan2(c.y - p.y, c.x - p.x), until: g.time + TAXI.throwSeconds };
    strike(c, c.kind === 'boss' ? TAXI.boss : TAXI.damage);
    out.push({ type: 'taxi', what: 'ram', x: c.x, y: c.y });
  }
}
