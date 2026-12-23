import { beforeEach, expect, test } from 'vitest';
import { countEscapes } from './bot-runs';
import { place } from '../src/logic/actions';
import { BOSS, JELLY } from '../src/logic/balance';
import { ISLANDS, SECRET } from '../src/logic/islands';
import { award } from '../src/logic/achievements';
import { loadProfile, recordEscape } from '../src/logic/save';
import { IDLE, update } from '../src/logic/sim';
import { mapChanged, newGame, type Crab, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds - 1e-6; t += 0.05) events.push(...update(g, w, input, 0.05));
  return events;
};
const beast = (kind: Crab['kind'], x: number, y: number, hp: number): Crab => ({ id: g.nextId++, kind, x, y, hp, max: hp, biteAt: 1e9, angle: 0, hurtAt: -9, leaving: false });
beforeEach(() => {
  ({ game: g, world: w } = newGame(SECRET, 42));
  g.objects = [];
  w.island.heights.fill(6);
  mapChanged(w);
  Object.assign(g.player, { x: 40.5, y: 40.5 });
  Object.assign(g.items, { wood: 99, stone: 99, fiber: 99 });
  g.time = ISLANDS[SECRET].daySeconds + 6;
  g.spawned = 99;
});
const cap = (tx: number, ty: number) => g.objects.push({ id: 900 + tx, kind: 'bounce', tx, ty, hits: 0, readyAt: 0, look: 0 });

test('ein Springpilz trägt den Spieler über eine Palisade und schützt im Flug', () => {
  cap(41, 40);
  place(g, w, 'palisade', 43, 40);
  // Ein ferner Angreifer, sonst spult die Nacht vor.
  g.crabs = [beast('crab', 20, 20, 500)];
  const events = run(1.1, { ...IDLE, dx: 1 });
  expect(events.filter((e) => e.type === 'bounce')).toHaveLength(1);
  expect(g.player.x).toBeGreaterThan(44.3);
});
test('ein Springpilz schleudert Krabben vom Spieler weg', () => {
  cap(43, 40);
  g.crabs = [beast('crab', 44.2, 40.5, 500)];
  let far = 0;
  for (let i = 0; i < 30; i++) { run(0.1); far = Math.max(far, g.crabs[0].x); }
  expect(far).toBeGreaterThan(45.5);
  expect(g.crabs[0].hp).toBeLessThan(500);
});
test('eine Leuchtqualle schwebt über Mauern und warnt, bevor sie sich entlädt', () => {
  for (let y = 36; y < 46; y++) g.buildings.push({ id: 700 + y, kind: 'wall', tx: 43, ty: y, hp: 240 });
  mapChanged(w);
  g.crabs = [beast('jelly', 46, 40.5, JELLY.hp)];
  let warned = -1, zapped = -1;
  for (let i = 0; i < 200 && zapped < 0; i++) {
    const e = run(0.05);
    if (warned < 0 && g.crabs[0].castEnd !== undefined) warned = i;
    if (e.some((q) => q.type === 'zap')) zapped = i;
  }
  expect((zapped - warned) * 0.05).toBeGreaterThan(JELLY.charge - 0.11);
  expect(g.player.health).toBeLessThan(90);
});
test('Feuer lockt Leuchtquallen an', () => {
  g.buildings.push({ id: 700, kind: 'fire', tx: 50, ty: 40, hp: 60 });
  g.crabs = [beast('jelly', 45.5, 40.5, JELLY.hp)];
  run(2);
  expect(g.crabs[0].x).toBeGreaterThan(46);
});
test('der Ring des Nachtportiers trifft nur außen', () => {
  for (const [away, safe] of [[1.8, true], [4, false]] as const) {
    g.player.health = 100;
    g.player.hurtAt = -9;
    g.crabs = [{ ...beast('boss', g.player.x + away, 40.5, 400), look: 'glow', castAt: 0, castEnd: g.time + 0.1 }];
    run(0.2);
    expect(g.player.health > 95).toBe(safe);
  }
});
test('die Pilzinsel zählt nicht als Festland, gibt aber ihren Erfolg', () => {
  const p = loadProfile(null);
  p.finished = 1; p.reached = 2;
  g.phase = 'won';
  recordEscape(p, g);
  expect(p).toMatchObject({ finished: 1, reached: 2 });
  expect(award(p, g).map((a) => a.id)).toContain('secret');
  expect(BOSS.hpPerIsland).toHaveLength(ISLANDS.length);
});
test('ein einfacher automatischer Spieler schafft die Pilzinsel oft', () => {
  expect(countEscapes(SECRET, ['axe', 'pick', 'spear'])).toBeGreaterThanOrEqual(4);
}, 120000);
