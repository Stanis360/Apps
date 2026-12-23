import { beforeEach, expect, test } from 'vitest';
import { place, placeProblem } from '../src/logic/actions';
import { BUILDS, PUPPET } from '../src/logic/balance';
import { IDLE, update } from '../src/logic/sim';
import { newGame, type Crab, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const crab = (id: number, x: number, y: number): Crab => ({ id, kind: 'crab', x, y, hp: 60, max: 60, biteAt: 0, angle: 0, hurtAt: -9, leaving: false });
const run = (seconds: number) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds; t += 0.05) { g.player.health = 100; events.push(...update(g, w, IDLE, 0.05)); }
  return events;
};
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  w.island.heights.fill(6);
  g.objects = []; g.spawned = 99; g.shoaled = 0; g.time = w.island.def.daySeconds + 5;
  Object.assign(g.player, { x: 40.5, y: 40.5 });
  g.items.wood = 20; g.items.fiber = 20;
});

test('Angreifer gehen zum Gummi-Urlauber statt zum Spieler', () => {
  expect(place(g, w, 'puppet', 45, 40)).toHaveLength(1);
  g.crabs = [crab(900, 46.5, 34.5)];
  run(4);
  expect(Math.hypot(g.crabs[0].x - 45.5, g.crabs[0].y - 40.5)).toBeLessThan(1.6);
  expect(g.buildings[0].hp).toBeLessThan(BUILDS.puppet.hp);
  expect(g.log.walls).toBe(0);
});
test('Beim Platzen werden alle ringsum verletzt und zurückgeworfen', () => {
  place(g, w, 'puppet', 44, 40);
  g.crabs = [crab(900, 45.4, 40.5), crab(901, 44.5, 41.4), crab(902, 50.5, 40.5)];
  g.buildings[0].hp = 1;
  const events = run(0.5);
  expect(events.filter((e) => e.type === 'pop')).toHaveLength(1);
  expect(g.buildings).toHaveLength(0);
  expect(g.crabs.filter((c) => c.hp === 60 - PUPPET.damage).map((c) => c.id)).toEqual([900, 901]);
  expect(Math.hypot(g.crabs[0].x - 44.5, g.crabs[0].y - 40.5)).toBeGreaterThan(2);
});
test('Mehr als zwei auf einmal gibt es nicht', () => {
  place(g, w, 'puppet', 42, 40); place(g, w, 'puppet', 42, 42);
  expect(placeProblem(g, w, 'puppet', 42, 38)).toBe('dolls');
});
