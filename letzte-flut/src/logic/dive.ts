import type { Cost, Item } from './balance';
import { MAP } from './balance';
import { clockAt, seaLevel } from './clock';
import type { IslandDef } from './islands';
import { tileHeight } from './island';
import { makeRng } from './rng';
import type { Game, GameEvent, World } from './state';

/** Der Tauchgang: einmal am Tag an der Boje hinunter zum Wrack, von der Seite gesehen. Luft holen, Kisten bergen, auftauchen. */
export const DIVE = {
  air: 40, push: 27, drag: 4.7, radius: 0.33, burst: 6.5, burstAir: 0.035, burstEvery: 0.9, reach: 0.85,
  vent: 0.5, ventRest: 9, safeSeconds: 1.2, start: 0.8, surface: 0.7, deepOnce: 3, outro: 1.5, safe: 1.1,
  eel: { sees: 3.6, high: 1, warn: 0.6, lunge: 0.45, back: 0.7, rest: 2.2, long: 2.9, air: 0.2 },
  jelly: { swing: 1.7, radius: 0.55, air: 0.15 }, urchin: { radius: 0.42, air: 0.12 },
  /** Wer ohne Luft ist, verliert die Hälfte der Beute und etwas Leben. */
  faint: 20, from: 6, to: 18,
};
/**
 * # Schiffswand, X Fels, o Kiste, O Tresor, b Luftblasen, e Muräne in der Wand, j Qualle, u Seeigel, w Tang.
 * Jede Karte kommt auch gespiegelt vor.
 */
export const WRECKS = [[
  '............................................',
  '............................................',
  '............................................',
  '............................................',
  '............................................',
  '.................##.........................',
  '.........j.......##.....##..................',
  '.................##.....##..........j.......',
  '..............#####.....#####...............',
  '..............#.............#.......o.......',
  '.....o........#..o......b...#...............',
  '..........#####..########...######..........',
  '..X.......e......#......#........#......X...',
  '.XX.......#..u...#..o...#...u....#.....XX...',
  '.XXX......#......#......#........e.....XXX..',
  '.XXXX.....####.#####.########.####....XXXX..',
  'XXXXX...b.#......#..........#....#...XXXXXX.',
  'XXXXX.....#......e..........#..o.#...XXXXXXX',
  'XXXXXX....#..o...#....O.....e....#..XXXXXXXX',
  'XXXXXXo...#.................#....#.oXXXXXXXX',
  'XXXXXXXwu.########################wXXXXXXXXX',
  'XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX',
], [
  '............................................',
  '............................................',
  '............................................',
  '............................................',
  '............................................',
  '............................................',
  '.......o...........................j........',
  '............j.......##......................',
  '....................##......................',
  '.X.............######.....######.........X..',
  '.XX............#......b........#...o....XXX.',
  '.XXX.......#####..#######..o...#.......XXXX.',
  'XXXX.......#......#.....##############.XXXXX',
  'XXXX...o...e......#..o..#............#.XXXXX',
  'XXXXX......#..o...#.....#..u.........e.XXXXX',
  'XXXXX.b....#......###.###......#.....#..XXXX',
  'XXXXXX.....####.#.......#####.########..XXXX',
  'XXXXXX........#.#..j....e......#.....#..XXXX',
  'XXXXXXX...u...#.#.......#......e.o...#.uXXXX',
  'XXXXXXXX......#.....O...#..............XXXXX',
  'XXXXXXXXw.w...###################.####wXXXXX',
  'XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX',
], [
  '............................................',
  '............................................',
  '............................................',
  '............................................',
  '............................................',
  '............................................',
  '................#..........#................',
  '................#####..#####................',
  '................#..........#................',
  '................#..........#................',
  '....j...........#........o.#................',
  '...........#######..#############...........',
  'X..........#.........#........o.#..........X',
  'XX......o............#..........e.........XX',
  'XXX.................b...o.......#........XXX',
  'XXX...#######..#############...#######...XXX',
  'XXXX..#..........#.....o...........o.#..XXXX',
  'XXXX.w#..........e........#.............XXXX',
  'XXXXX.#.....j....#........#...........wXXXXX',
  'XXXXX.#..o............O...#..b...u...#.XXXXX',
  'XXXXXX################################XXXXXX',
  'XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX',
], [
  '............................................',
  '............................................',
  '............................................',
  '............................................',
  '..........................................X.',
  '.X..........X.................X...j......XX.',
  '.XX.........XX................XX.........XX.',
  'XXXX..XXXXXXXXXXXXXXX..XXXXXXXXXXXXXX...XXXX',
  'XXXXo.XXXXXXXXXXXXXXX..XXXXXXXXXXXXXX...XXXX',
  'XXXX...XXXXXXXXXXXXX...XXXXXXXXXXXXXX...XXXX',
  'XXXXX...XXXXXX..........XXXXXXXXXXX...oXXXXX',
  'XXXXXX..XXX..............XXXXXXXX.....XXXXXX',
  'XXXXXX.....j....XoXXXXX.............XXXXXXXX',
  'XXXXXXX.....XXXXXXXXXXXX.........u...XXXXXXX',
  'XXXXXXX..XXXXXXXXXXXXXXX..b.XXXXXXX..XXXXXXX',
  'XXXXXX...XXXXXXXXXXXXXX...XXXXXXXXX...XXXXXX',
  'XXXXXX..XXXXXXXXXXXXX....XXXXXXXXXX..o.XXXXX',
  'XXXXX...XXXXXXX........j....XXXXX.....XXXXXX',
  'XXXXXXo.............................XXXXXXXX',
  'XXXXXXXX.......O.XXXXXXXXXXo...j..XXXXXXXXXX',
  'XXXXXXXXXbXXXXXXXXXXXXXXXXXXXXX.XXXXXXXXXXXX',
  'XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX',
]];
/** Wrack, versunkenes Hotel oder Kristallhöhle. Jede Insel hat ihre eigenen Tauchplätze. */
export type DivePlace = 'ship' | 'hotel' | 'cave';
export const PLACE: DivePlace[] = ['ship', 'ship', 'hotel', 'cave'];
const SITES: Record<IslandDef['look'], number[]> = { beach: [0, 1], jungle: [2, 2, 1], volcano: [3, 3, 0], glow: [3, 2] };

export type CatchKind = 'crate' | 'safe';
export interface DiveThing { id: number; kind: CatchKind | 'vent' | 'eel' | 'jelly' | 'urchin'; x: number; y: number; gone?: boolean; items?: Cost;
  /** Muräne: Richtung aus der Wand und Beginn des Angriffs. Luftblasen: wann es wieder welche gibt. */
  dir?: number; at?: number; shift?: number }
export interface Dive {
  look: IslandDef['look']; place: DivePlace; map: string[]; /** So viel länger reicht die Luft. */ lungs: number; wide: number; deep: number;
  time: number; x: number; y: number; vx: number; vy: number; facing: number; air: number; hurtAt: number; burstAt: number;
  things: DiveThing[]; loot: Cost; crates: number; total: number; opening: number; wasDeep: boolean;
  phase: 'diving' | 'done' | 'fainted'; endAt?: number;
}
export type DiveEvent = { type: 'loot'; x: number; y: number; items: Cost; big: boolean } | { type: 'air'; x: number; y: number } | { type: 'warn'; x: number; y: number } | { type: 'bump'; x: number; y: number } | { type: 'burst'; x: number; y: number } | { type: 'crack'; x: number; y: number } | { type: 'arrive'; ok: boolean };

const LOOT: Cost[] = [{ wood: 7 }, { stone: 6 }, { fiber: 6 }, { nut: 2 }, { meat: 2, berry: 2 }];
export const SAFE: Cost = { wreck: 2, nut: 2, stone: 6 };
export const solidAt = (map: string[], x: number, y: number) => { const q = map[Math.floor(y)]?.[Math.floor(x)]; return q === undefined ? y >= 0 : q === '#' || q === 'X' || q === 'e'; };

export function startDive(look: IslandDef['look'], seed: number, lungs = 1): Dive {
  const rng = makeRng(seed ^ 0x1d1e5), site = SITES[look][Math.floor(rng() * SITES[look].length)], base = WRECKS[site], map = rng() < 0.5 ? base : base.map((r) => [...r].reverse().join(''));
  const things: DiveThing[] = [], shift = Math.floor(rng() * LOOT.length), wide = map[0].length;
  let n = 0;
  map.forEach((row, ty) => [...row].forEach((q, tx) => {
    const x = tx + 0.5, y = ty + 0.5, id = things.length + 1;
    if (q === 'o') things.push({ id, kind: 'crate', x, y: y + 0.12, items: LOOT[(shift + n++) % LOOT.length] });
    else if (q === 'O') things.push({ id, kind: 'safe', x, y: y + 0.05, items: SAFE });
    else if (q === 'b') things.push({ id, kind: 'vent', x, y });
    else if (q === 'u') things.push({ id, kind: 'urchin', x, y: y + 0.15 });
    else if (q === 'j') things.push({ id, kind: 'jelly', x, y, shift: rng() * 6.3 });
    // Eine Muräne schaut dorthin, wo mehr Platz ist.
    else if (q === 'e') { const free = (s: number) => { let k = 1; while (k < 9 && !solidAt(map, x + s * k, y)) k++; return k; }; things.push({ id, kind: 'eel', x, y, dir: free(1) >= free(-1) ? 1 : -1, at: -99 }); }
  }));
  return { look, place: PLACE[site], map, lungs, wide, deep: map.length, time: 0, x: wide / 2, y: DIVE.start, vx: 0, vy: 0, facing: 1, air: 1, hurtAt: -9, burstAt: -9, things, loot: {}, crates: 0,
    total: things.filter((t) => t.kind === 'crate' || t.kind === 'safe').length, opening: 0, wasDeep: false, phase: 'diving' };
}

export const jellyY = (t: DiveThing, time: number) => t.y + Math.sin(time * 1.1 + t.shift!) * DIVE.jelly.swing;
/** Wie weit ragt die Muräne aus der Wand? Vor dem Angriff schaut nur der Kopf heraus. */
export function eelReach(t: DiveThing, time: number): number {
  const E = DIVE.eel, q = time - t.at!;
  if (q < 0 || q > E.warn + E.lunge + E.back) return 0;
  if (q < E.warn) return 0.45;
  if (q < E.warn + E.lunge) return 0.45 + (E.long - 0.45) * Math.sin(((q - E.warn) / E.lunge) * Math.PI / 2);
  return E.long * (1 - (q - E.warn - E.lunge) / E.back);
}

function hurt(d: Dive, air: number, x: number, y: number, out: DiveEvent[]) {
  if (d.time - d.hurtAt < DIVE.safe) return;
  d.hurtAt = d.time;
  d.air = Math.max(0, d.air - air);
  const a = Math.atan2(d.y - y, d.x - x);
  d.vx += Math.cos(a) * 6; d.vy += Math.sin(a) * 6;
  out.push({ type: 'bump', x, y });
}

function end(d: Dive, ok: boolean, out: DiveEvent[]) {
  d.phase = ok ? 'done' : 'fainted';
  d.endAt = d.time + DIVE.outro;
  if (!ok) for (const [i, n] of Object.entries(d.loot) as [Item, number][]) { const left = Math.floor(n / 2); if (left) d.loot[i] = left; else delete d.loot[i]; }
  out.push({ type: 'arrive', ok });
}
/** Von selbst aufgeben ist wie ohne Luft, nur ohne blaue Flecken. */
export function giveUp(d: Dive): DiveEvent[] { const out: DiveEvent[] = []; if (d.phase === 'diving') end(d, !d.wasDeep || d.y < 2.5, out); return out; }

export function stepDive(d: Dive, input: { dx: number; dy: number; burst: boolean }, dt: number): DiveEvent[] {
  const out: DiveEvent[] = [];
  d.time += dt;
  const over = d.phase !== 'diving', len = Math.hypot(input.dx, input.dy) || 1, ax = over ? 0 : input.dx / len, ay = over ? (d.phase === 'fainted' ? -0.55 : 0) : input.dy / len;
  if (!over && input.burst && d.time - d.burstAt > DIVE.burstEvery && (ax || ay)) {
    d.burstAt = d.time;
    d.air -= DIVE.burstAir;
    d.vx += ax * DIVE.burst; d.vy += ay * DIVE.burst;
    out.push({ type: 'burst', x: d.x, y: d.y });
  }
  d.vx += (ax * DIVE.push - d.vx * DIVE.drag) * dt;
  d.vy += (ay * DIVE.push - d.vy * DIVE.drag) * dt;
  if (Math.abs(ax) > 0.1) d.facing = Math.sign(ax);
  const r = DIVE.radius, blocked = (x: number, y: number) => x < r || x > d.wide - r || [[-r, -r], [r, -r], [-r, r], [r, r]].some(([a, b]) => solidAt(d.map, x + a, y + b));
  const nx = d.x + d.vx * dt, ny = Math.max(0.45, d.y + d.vy * dt);
  if (!blocked(nx, d.y)) d.x = nx; else d.vx = 0;
  if (!blocked(d.x, ny)) d.y = ny; else d.vy = 0;
  if (over) return out;
  if (d.y > DIVE.deepOnce) d.wasDeep = true;
  if (d.y > DIVE.surface + 0.3) d.air -= dt / (DIVE.air * d.lungs); else d.air = Math.min(1, d.air + dt);

  let safe = false;
  for (const t of d.things) {
    if (t.gone) continue;
    const y = t.kind === 'jelly' ? jellyY(t, d.time) : t.y, far = Math.hypot(t.x - d.x, y - d.y);
    if (t.kind === 'crate' || t.kind === 'safe') {
      if (far > DIVE.reach) continue;
      if (t.kind === 'safe') {
        safe = true;
        if (Math.floor(d.opening * 4) !== Math.floor((d.opening + dt) * 4)) out.push({ type: 'crack', x: t.x, y: t.y });
        d.opening += dt;
        if (d.opening < DIVE.safeSeconds) continue;
      }
      t.gone = true;
      d.crates++;
      for (const [i, n] of Object.entries(t.items!) as [Item, number][]) d.loot[i] = (d.loot[i] ?? 0) + n;
      out.push({ type: 'loot', x: t.x, y: t.y, items: t.items!, big: t.kind === 'safe' });
    } else if (t.kind === 'vent') {
      if (d.time < (t.at ?? 0) || Math.abs(t.x - d.x) > 0.8 || d.y > t.y + 0.6 || d.y < t.y - 1.8 || d.air > 0.97) continue;
      t.at = d.time + DIVE.ventRest;
      d.air = Math.min(1, d.air + DIVE.vent);
      out.push({ type: 'air', x: t.x, y: t.y });
    } else if (t.kind === 'eel') {
      const E = DIVE.eel, ahead = (d.x - t.x) * t.dir!, reach = eelReach(t, d.time);
      if (reach > 0.5 && ahead > 0 && ahead < reach + 0.75 && Math.abs(d.y - t.y) < 0.62) hurt(d, E.air, t.x, t.y, out);
      if (d.time - t.at! > E.warn + E.lunge + E.back + E.rest && ahead > 0 && ahead < E.sees && Math.abs(d.y - t.y) < E.high) { t.at = d.time; out.push({ type: 'warn', x: t.x + t.dir! * 0.8, y: t.y }); }
    } else if (t.kind === 'jelly') { if (far < DIVE.jelly.radius + r) hurt(d, DIVE.jelly.air, t.x, y, out); }
    else if (far < DIVE.urchin.radius + r) hurt(d, DIVE.urchin.air, t.x, y, out);
  }
  if (!safe) d.opening = Math.max(0, d.opening - dt * 2);
  if (d.air <= 0) { d.air = 0; end(d, false, out); }
  else if (d.wasDeep && d.y < DIVE.surface) end(d, true, out);
  return out;
}

/** Zurück an der Boje: Beute in die Taschen. */
export function surfaced(d: Dive, g: Game, gaveUp: boolean) {
  for (const [i, n] of Object.entries(d.loot) as [Item, number][]) g.items[i] += n;
  if (d.phase === 'fainted' && !gaveUp) g.player.health = Math.max(5, g.player.health - DIVE.faint);
  g.dives = (g.dives ?? 0) + 1;
  if (d.phase === 'done' && d.crates === d.total) g.divedAll = true;
}

/** Jeden Tag wippt eine Boje im flachen Wasser, gut zu Fuß zu erreichen. Am allerersten Tag und in Missionen nicht. */
export function placeBuoy(g: Game, w: World, out: GameEvent[]) {
  const def = w.island.def, c = clockAt(def, g.time);
  if (c.night) { g.buoy = undefined; return; }
  if (g.buoyDay === c.day || g.mission || (c.day === 0 && g.islandIndex === 0 && !g.trip) || c.progress < 0.04) return;
  g.buoyDay = c.day;
  const sea = seaLevel(def, g.time), rng = makeRng(g.seed ^ (0x60b1 + c.day * 977)), p = g.player, found: { x: number; y: number; d: number }[] = [];
  for (let y = 2; y < MAP - 2; y++) for (let x = 2; x < MAP - 2; x++) {
    const deep = sea - tileHeight(w.island.heights, x, y), d = Math.hypot(x + 0.5 - p.x, y + 0.5 - p.y);
    if (deep > 0.35 && deep < 0.75 && d > DIVE.from && !g.objects.some((o) => o.tx === x && o.ty === y)) found.push({ x: x + 0.5, y: y + 0.5, d });
  }
  if (!found.length) return;
  const close = found.filter((q) => q.d < DIVE.to), list = close.length ? close : found.sort((a, b) => a.d - b.d).slice(0, 5), at = list[Math.floor(rng() * list.length)];
  g.buoy = { x: at.x, y: at.y };
  out.push({ type: 'buoy', x: at.x, y: at.y });
}
export const BUOY_REACH = 1.7;
export const buoyNear = (g: Game) => !!g.buoy && Math.hypot(g.buoy.x - g.player.x, g.buoy.y - g.player.y) < BUOY_REACH;
