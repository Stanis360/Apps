import { beforeEach, expect, test } from 'vitest';
import { BUILDS, PUFFER } from '../src/logic/balance';
import { place } from '../src/logic/actions';
import { ISLANDS } from '../src/logic/islands';
import { IDLE, update } from '../src/logic/sim';
import { mapChanged, newGame, type Crab, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds - 1e-6; t += 0.05) events.push(...update(g, w, input, 0.05));
  return events;
};
const beast = (kind: Crab['kind'], x: number, y: number, hp = 40): Crab => ({ id: g.nextId++, kind, x, y, hp, biteAt: 0, angle: 0, hurtAt: -9, leaving: false });
const bursts = (e: GameEvent[]) => e.filter((q) => q.type === 'puff' && q.what === 'burst').length;
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = []; mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5;
  Object.assign(g.items, { wood: 100, stone: 100, fiber: 100 });
  g.time = ISLANDS[0].daySeconds + 5; g.spawned = 99; g.bossCame = true;
});

test('Beim Spieler bläst er sich auf, wartet kurz und platzt. Wer weggeht, bleibt heil', () => {
  g.crabs = [beast('puffer', 41.3, 40.5)];
  expect(run(PUFFER.fuse - 0.2).some((e) => e.type === 'puff' && e.what === 'swell')).toBe(true);
  expect(g.player.health).toBe(100);
  g.player.x = 36;
  expect(bursts(run(0.5))).toBe(1);
  expect([g.player.health, g.crabs.length, g.kills]).toEqual([100, 0, 0]);
});

test('Stehen bleiben tut weh, und die Palisade daneben bekommt auch etwas ab', () => {
  place(g, w, 'palisade', 42, 40);
  g.crabs = [beast('puffer', 41.3, 40.5)];
  run(PUFFER.fuse + 0.3);
  expect(g.player.health).toBeLessThan(100 - PUFFER.player + 2);
  expect(g.buildings[0]?.hp ?? 0).toBe(BUILDS.palisade.hp - PUFFER.build);
});

test('Zurückgeschlagen platzt er beim ersten Angreifer und reißt die anderen mit', () => {
  g.crabs = [beast('puffer', 41.4, 40.5), beast('crab', 44, 40.2), beast('crab', 44.6, 41), beast('crab', 44.5, 39.8)];
  for (const c of g.crabs.slice(1)) c.biteAt = 1e9;
  const events = [...run(0.05, { ...IDLE, swing: true, aim: 0 }), ...run(0.7)];
  expect(bursts(events)).toBe(1);
  expect([g.crabs.length, g.kills, g.bestPuff, g.player.health]).toEqual([0, 4, 3, 100]);
});

test('Morgens lässt er die Luft wieder heraus', () => {
  g.crabs = [beast('puffer', 41.3, 40.5)];
  run(0.3); g.time = ISLANDS[0].daySeconds + ISLANDS[0].nightSeconds + 1;
  expect(bursts(run(2))).toBe(0);
});
