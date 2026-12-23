import { expect, test } from 'vitest';
import { interact } from '../src/logic/actions';
import { DIVE, eelReach, giveUp, solidAt, startDive, stepDive, surfaced, WRECKS, type Dive, type DiveEvent } from '../src/logic/dive';
import { ISLANDS } from '../src/logic/islands';
import { IDLE, update } from '../src/logic/sim';
import { newGame } from '../src/logic/state';

const still = { dx: 0, dy: 0, burst: false };
const run = (d: Dive, seconds: number, input = still) => { const e: DiveEvent[] = []; for (let t = 0; t < seconds; t += 1 / 60) e.push(...stepDive(d, input, 1 / 60)); return e; };
/** Schritte bis zu jedem Feld, vom Einstieg aus. */
function reach(map: string[], from: [number, number]) {
  const dist = new Map<string, number>([[from.join(), 0]]), queue = [from];
  while (queue.length) { const [x, y] = queue.shift()!; for (const [a, b] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) { const nx = x + a, ny = y + b, key = `${nx},${ny}`; if (nx < 0 || ny < 0 || nx >= map[0].length || ny >= map.length || dist.has(key) || solidAt(map, nx + 0.5, ny + 0.5)) continue; dist.set(key, dist.get(`${x},${y}`)! + 1); queue.push([nx, ny]); } }
  return dist;
}

test('Jede Kiste und jede Luftblase ist erreichbar, der Tresor auch mit einem Atemzug', () => {
  for (const map of WRECKS) {
    const dist = reach(map, [22, 1]);
    map.forEach((row, y) => [...row].forEach((q, x) => { if ('oOb'.includes(q)) expect(dist.has(`${x},${y}`), `${q} bei ${x},${y}`).toBe(true); if (q === 'O') expect((dist.get(`${x},${y}`)! * 2) / 5.5).toBeLessThan(DIVE.air * 0.75); }));
    expect(new Set(map.map((r) => r.length)).size).toBe(1);
  }
});

test('Unten geht die Luft aus, dann ist die halbe Beute weg', () => {
  const d = startDive('beach', 1), { game } = newGame(0, 1);
  d.y = 4; d.wasDeep = true; d.loot = { wood: 7, nut: 1 };
  expect(run(d, DIVE.air + 1).some((e) => e.type === 'arrive' && !e.ok)).toBe(true);
  expect(d.loot).toEqual({ wood: 3 });
  const wood = game.items.wood;
  surfaced(d, game, false);
  expect([game.items.wood - wood, game.player.health, game.dives]).toEqual([3, 100 - DIVE.faint, 1]);
});

test('Auftauchen bringt alles heim, Aufgeben in der Tiefe nur die Hälfte', () => {
  const d = startDive('beach', 1);
  run(d, 1.2, { ...still, dy: 1 });
  expect(d.wasDeep).toBe(true);
  d.loot = { wood: 8 };
  expect(run(d, 3, { ...still, dy: -1 }).some((e) => e.type === 'arrive' && e.ok)).toBe(true);
  expect(d.loot).toEqual({ wood: 8 });
  const q = startDive('beach', 1);
  q.wasDeep = true; q.y = 6; q.loot = { wood: 8 };
  giveUp(q);
  expect([q.phase, q.loot.wood]).toEqual(['fainted', 4]);
});

test('Kiste, Tresor, Luftblasen und Muräne', () => {
  const d = startDive('beach', 1), at = (kind: string) => d.things.find((t) => t.kind === kind)!;
  const go = (t: { x: number; y: number }, dx = 0) => { d.x = t.x + dx; d.y = t.y; d.vx = d.vy = 0; };
  go(at('crate')); run(d, 0.1);
  expect(d.crates).toBe(1);
  go(at('safe')); run(d, 0.6);
  expect(d.crates).toBe(1);
  run(d, 0.8);
  expect([d.crates, d.loot.wreck]).toEqual([2, 2]);
  d.air = 0.3; go(at('vent')); run(d, 0.05);
  expect(d.air).toBeCloseTo(0.3 + DIVE.vent, 1);
  const eel = at('eel'), air = d.air;
  go(eel, eel.dir! * 1.8);
  const events = run(d, 1.4);
  expect(events.filter((e) => e.type === 'warn')).toHaveLength(1);
  expect(events.some((e) => e.type === 'bump')).toBe(true);
  expect(d.air).toBeLessThan(air - DIVE.eel.air);
  expect(eelReach(eel, eel.at! + 0.3)).toBeLessThan(0.5);
});

test('Die Boje kommt ab dem zweiten Tag, einmal am Tag, und E taucht ab', () => {
  const { game: g, world: w } = newGame(0, 42), def = ISLANDS[0];
  g.time = 20; update(g, w, IDLE, 0.05);
  expect(g.buoy).toBeUndefined();
  g.spawned = 99; g.bossCame = true;
  g.time = def.daySeconds + def.nightSeconds + 20;
  expect(update(g, w, IDLE, 0.05).some((e) => e.type === 'buoy')).toBe(true);
  g.player.x = g.buoy!.x; g.player.y = g.buoy!.y; g.offer = undefined; g.objects = [];
  expect(interact(g, w)).toEqual([{ type: 'dive' }]);
  expect(g.buoy).toBeUndefined();
  expect(update(g, w, IDLE, 0.05).some((e) => e.type === 'buoy')).toBe(false);
});

test('Jede Insel hat eigene Tauchplätze', () => {
  const places = (look: 'beach' | 'jungle' | 'volcano' | 'glow') => [...new Set(Array.from({ length: 40 }, (_, i) => startDive(look, i * 977 + 3).place))].sort();
  expect(places('beach')).toEqual(['ship']);
  expect(places('jungle')).toEqual(['hotel', 'ship']);
  expect(places('volcano')).toEqual(['cave', 'ship']);
  expect(places('glow')).toEqual(['cave', 'hotel']);
});
