import { gain } from './actions';
import { MAP, type Cost } from './balance';
import { clockAt, seaLevel } from './clock';
import { tileHeight } from './island';
import { mainland, tilesOf } from './path';
import { makeRng } from './rng';
import type { Game, GameEvent, World } from './state';

/** Das Animationsprogramm: jeden Tag eine kleine freiwillige Aufgabe, die bis zur Flut gilt. */
export type TaskKind = 'shells' | 'climb' | 'race' | 'fell' | 'build';
export interface Task {
  kind: TaskKind; day: number; have: number; need: number; done?: boolean;
  /** Muscheln, Fahne oder die Tore des Strandlaufs. Beim Lauf zählt die Reihenfolge. */
  spots: { x: number; y: number }[];
  /** Strandlauf: bis dahin muss das nächste Tor erreicht sein. */
  until?: number;
  /** Bauen: Stand des Zählers am Anfang. */
  from?: number;
}
export const TASK = {
  after: 9, reach: 0.85, leg: 7, need: { shells: 5, climb: 1, race: 5, fell: 6, build: 4 } as Record<TaskKind, number>,
  loot: { wood: 8, stone: 6, fiber: 4, nut: 2 } as Cost, heal: 35,
};

/** Aufgabe eines Tages. Der allererste Tag bringt das Muschelsuchen, da lernt man das Ufer kennen. */
export function taskOf(g: Pick<Game, 'seed' | 'islandIndex' | 'trip' | 'mission'>, day: number): TaskKind | null {
  if (g.mission) return null;
  const rng = makeRng(g.seed ^ 0x2545f491), order: TaskKind[] = ['shells', 'climb', 'race', 'fell', 'build'];
  for (let i = 4; i > 0; i--) { const k = Math.floor(rng() * (i + 1)); [order[i], order[k]] = [order[k], order[i]]; }
  if (g.islandIndex === 0 && !g.trip) { order.splice(order.indexOf('shells'), 1); order.unshift('shells'); }
  return order[day % 5];
}

type Spot = { x: number; y: number };
const gap = (a: Spot, b: Spot) => Math.hypot(a.x - b.x, a.y - b.y);

function spotsFor(kind: TaskKind, g: Game, w: World, day: number): Spot[] {
  if (kind === 'fell' || kind === 'build') return [];
  const { solid, barrier } = tilesOf(g, w), sea = seaLevel(w.island.def, g.time), rng = makeRng(g.seed ^ (0x7f4a7c15 + day));
  const land = [...mainland(g, w)].filter((i) => !solid.has(i) && !barrier.has(i)).map((i) => ({ x: (i % MAP) + 0.5, y: Math.floor(i / MAP) + 0.5, h: tileHeight(w.island.heights, i % MAP, Math.floor(i / MAP)) - sea })).filter((q) => q.h > 0.12);
  const top = (w.island.def.lava ?? Infinity) - sea - 0.7;
  if (kind === 'climb') {
    const high = land.filter((q) => q.h < top).sort((a, b) => b.h - a.h)[0];
    return high ? [{ x: high.x, y: high.y }] : [];
  }
  const found: Spot[] = [];
  let from: Spot = g.player;
  for (let n = 0; n < TASK.need[kind]; n++) {
    const fits = land.filter((q) => (kind === 'shells' ? q.h < 1.1 && gap(q, g.player) > 3.5 && gap(q, g.player) < 24 && found.every((o) => gap(o, q) > 4)
      : q.h < top && gap(q, from) > (n ? 6.5 : 3) && gap(q, from) < (n ? 9 : 5) && found.every((o) => gap(o, q) > 5)));
    if (!fits.length) break;
    const q = fits[Math.floor(rng() * fits.length)];
    from = { x: q.x, y: q.y };
    found.push(from);
  }
  return found;
}

/** Läuft in jedem Zeitschritt nach der Bewegung. Gefällte Bäume liest er aus den Ereignissen. */
export function tasks(g: Game, w: World, out: GameEvent[]) {
  const def = w.island.def, c = clockAt(def, g.time), kind = c.night ? null : taskOf(g, c.day), t = g.task;
  if (t && (c.night || t.day !== c.day)) {
    if (!t.done) out.push({ type: 'task', what: 'over' });
    g.task = undefined;
    return;
  }
  if (!t) {
    if (!kind || g.rush || g.tasked === c.day || c.progress * def.daySeconds < TASK.after || c.secondsLeft < 30) return;
    g.tasked = c.day;
    const spots = spotsFor(kind, g, w, c.day), need = spots.length || TASK.need[kind];
    // Zu wenig Platz auf der Insel: Dann fällt das Programm heute aus.
    if ((kind === 'shells' || kind === 'race') && spots.length < 3 || (kind === 'climb' && !spots.length)) return;
    g.task = { kind, day: c.day, have: 0, need, spots, ...(kind === 'build' && { from: g.log.walls }) };
    out.push({ type: 'task', what: 'new' });
    return;
  }
  if (t.done) return;
  const before = t.have, p = g.player;
  if (t.kind === 'build') t.have = Math.min(t.need, g.log.walls - t.from!);
  else if (t.kind === 'fell') t.have = Math.min(t.need, t.have + out.filter((e) => e.type === 'felled').length);
  else if (t.kind === 'race') {
    if (t.until !== undefined && g.time > t.until) { t.have = 0; t.until = undefined; out.push({ type: 'task', what: 'late' }); return; }
    if (gap(t.spots[t.have], p) < TASK.reach) { t.have++; t.until = g.time + TASK.leg; }
  } else {
    const left = t.spots.filter((q) => gap(q, p) > TASK.reach);
    t.have += t.spots.length - left.length;
    t.spots = left;
  }
  if (t.have === before) return;
  if (t.have < t.need) { out.push({ type: 'task', what: 'step' }); return; }
  t.done = true;
  gain(g, TASK.loot);
  p.health = Math.min(100, p.health + TASK.heal);
  g.tasksDone = (g.tasksDone ?? 0) + 1;
  out.push({ type: 'task', what: 'done' }, { type: 'gain', x: p.x, y: p.y, items: TASK.loot });
}
