import { beforeEach, expect, test } from 'vitest';
import { interact, interaction } from '../src/logic/actions';
import { GULL } from '../src/logic/gull';
import { IDLE, update } from '../src/logic/sim';
import { newGame, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds; t += 0.05) events.push(...update(g, w, IDLE, 0.05));
  return events;
};
const feed = () => { Object.assign(g.gull!, { x: g.player.x + 1, y: g.player.y }); g.items.berry = 2; return interact(g, w); };
beforeEach(() => { ({ game: g, world: w } = newGame(0, 42)); g.objects = []; run(GULL.from + 1); });

test('Kevin landet am ersten Tag in der Nähe und lässt sich mit Beeren zähmen', () => {
  expect(Math.hypot(g.gull!.x - g.player.x, g.gull!.y - g.player.y)).toBeLessThan(7);
  Object.assign(g.gull!, { x: g.player.x + 1, y: g.player.y });
  expect(interaction(g, w)).toMatchObject({ kind: 'feed', ready: false });
  expect(feed()).toEqual([{ type: 'gull', what: 'tame' }]);
  expect(g.items.berry).toBe(0);
});
test('Der zahme Kevin bringt Beute', () => {
  feed();
  g.drops = [{ id: 900, x: g.player.x + 7, y: g.player.y, item: 'meat' }];
  run(5);
  expect(g.items.meat).toBe(1);
  expect(g.drops).toEqual([]);
});
test('Kevin stürzt sich auf Angreifer, aber nur mit Pausen', () => {
  feed();
  g.time = w.island.def.daySeconds + 5;
  g.spawned = 99;
  g.crabs = [{ id: 901, kind: 'crab', x: g.player.x + 3, y: g.player.y, hp: 500, max: 500, biteAt: 1e9, angle: 0, hurtAt: -9, leaving: false }];
  const pecks = run(GULL.peckEvery * 2.5).filter((e) => e.type === 'gull').length;
  expect(pecks).toBeGreaterThan(1);
  expect(pecks).toBeLessThan(4);
});
test('Ungezähmt fliegt er mit der Flut weg und kommt am nächsten Tag wieder', () => {
  g.time = w.island.def.daySeconds + 1;
  run(0.2);
  expect(g.gull).toBeUndefined();
  g.time = w.island.def.daySeconds + w.island.def.nightSeconds + GULL.from + 1;
  g.player.health = 100;
  run(0.2);
  expect(g.gull?.tame).toBe(false);
});
