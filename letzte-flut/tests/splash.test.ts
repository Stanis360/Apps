import { beforeEach, expect, test } from 'vitest';
import { SPLASH } from '../src/logic/balance';
import { ISLANDS } from '../src/logic/islands';
import { IDLE, leaping, update } from '../src/logic/sim';
import { mapChanged, newGame, type Crab, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds - 1e-6; t += 0.05) events.push(...update(g, w, input, 0.05));
  return events;
};
const jump = { ...IDLE, splash: true };
const beast = (kind: Crab['kind'], x: number, y: number, hp = 40): Crab => ({ id: g.nextId++, kind, x, y, hp, biteAt: 1e9, angle: 0, hurtAt: -9, leaving: false });
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = []; mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5;
  g.time = ISLANDS[0].daySeconds + 5; g.spawned = 99; g.bossCame = true;
});

test('Ohne vollen Balken passiert nichts', () => {
  g.player.wumms = 0.9;
  expect(run(0.1, jump).some((e) => e.type === 'leap')).toBe(false);
  expect(leaping(g)).toBe(false);
});

test('Treffer und Siege füllen den Balken, höchstens bis zum Rand', () => {
  g.crabs = [beast('crab', 41.4, 40.5, 5)];
  run(0.05, { ...IDLE, swing: true, aim: 0 });
  expect(g.kills).toBe(1);
  expect(g.player.wumms).toBeGreaterThan(SPLASH.perKill);
  g.player.wumms = 0.999;
  g.crabs = [beast('crab', 41.4, 40.5, 5)];
  run(1, { ...IDLE, swing: true, aim: 0 });
  expect(g.player.wumms).toBe(1);
});

test('Die Landung trifft alle ringsum, die Ferne nicht, und leert den Balken', () => {
  g.player.wumms = 1;
  g.crabs = [beast('crab', 41.5, 40.5), beast('crab', 39.5, 40.5), beast('crab', 40.5, 42), beast('crab', 48.5, 40.5)];
  const far = g.crabs[3].id;
  run(0.05, jump);
  expect(leaping(g)).toBe(true);
  const landing = run(SPLASH.seconds + 0.1).find((e) => e.type === 'splash');
  expect(landing).toMatchObject({ hits: 3 });
  expect([g.bestSplash, g.player.wumms, g.kills]).toEqual([3, 0, 3]);
  expect(run(0.1).some((e) => e.type === 'splash')).toBe(false);
  expect(g.crabs.map((c) => c.id)).toEqual([far]);
});

test('In der Luft kann einen niemand beißen', () => {
  g.player.wumms = 1;
  run(0.05, jump);
  g.crabs = [{ ...beast('crab', 41, 40.5, 500), biteAt: 0 }];
  run(SPLASH.seconds - 0.15);
  expect(g.player.health).toBe(100);
});

test('Drei Siege dicht hintereinander geben eine Serie, nach einer Pause fängt sie neu an', () => {
  const three = () => { g.crabs = [beast('crab', 41.3, 40.3, 1), beast('crab', 41.5, 40.5, 1), beast('crab', 41.3, 40.8, 1)]; g.player.swingAt = -9; return run(0.05, { ...IDLE, swing: true, aim: 0 }); };
  expect(three().filter((e) => e.type === 'streak')).toEqual([{ type: 'streak', count: 3, step: 0 }]);
  run(3.5);
  expect(three().filter((e) => e.type === 'streak')).toHaveLength(1);
  expect([g.bestStreak, g.streak!.count]).toEqual([3, 3]);
});
