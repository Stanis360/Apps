import { beforeEach, expect, test } from 'vitest';
import { DAMAGE, HONE, HONED, OBJECTS } from '../src/logic/balance';
import { craft, isHoned } from '../src/logic/actions';
import { ISLANDS } from '../src/logic/islands';
import { IDLE, update } from '../src/logic/sim';
import { mapChanged, newGame, type Crab, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds - 1e-6; t += 0.05) events.push(...update(g, w, input, 0.05));
  return events;
};
const crab = (x: number, y: number): Crab => ({ id: g.nextId++, kind: 'crab', x, y, hp: 500, max: 500, biteAt: 1e9, angle: 0, hurtAt: -9, leaving: false });
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = []; mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5;
  Object.assign(g.items, { wood: 100, stone: 100, fiber: 100 });
});

test('Dieselbe Taste verbessert ein vorhandenes Werkzeug genau einmal und kostet Material', () => {
  g.tools = ['axe'];
  const wood = g.items.wood;
  expect(craft(g, 'axe')).toEqual([{ type: 'honed', tool: 'axe' }]);
  expect(g.items.wood).toBe(wood - HONED.axe.wood!);
  expect(craft(g, 'axe')).toEqual([]);
  g.items.stone = 0; g.tools.push('pick');
  expect(craft(g, 'pick')).toEqual([]);
});

test('Der Obsidianspeer übernimmt den Grillspieß', () => {
  g.tools = ['spear']; craft(g, 'spear'); g.tools.push('glass');
  expect(isHoned(g, 'glass')).toBe(true);
});

test('Die Rettungsaxt fällt schneller und bringt anderthalbmal so viel Holz', () => {
  g.tools = ['axe']; craft(g, 'axe');
  g.objects = [{ id: 1, kind: 'tree', tx: 41, ty: 40, hits: 0, readyAt: 0, look: 0.5 }]; mapChanged(w);
  g.player.facing = 0;
  const wood = g.items.wood;
  const hits = run(3, { ...IDLE, swing: true, aim: 0 }).filter((e) => e.type === 'hit').length;
  expect(hits).toBe(OBJECTS.tree.toolHits! - 1);
  expect(g.items.wood - wood).toBe(Math.ceil(OBJECTS.tree.gives.wood! * HONE.yield));
});

test('Der Grillspieß setzt in Brand, und das Feuer geht von selbst aus', () => {
  g.time = ISLANDS[0].daySeconds + 5; g.spawned = 99; g.bossCame = true;
  g.tools = ['spear']; craft(g, 'spear');
  g.crabs = [crab(41.5, 40.5)];
  expect(run(0.05, { ...IDLE, swing: true, aim: 0 }).some((e) => e.type === 'burn')).toBe(true);
  run(HONE.burnSeconds + 0.5);
  expect(500 - g.crabs[0].hp).toBeCloseTo(DAMAGE.spear + HONE.burn * HONE.burnSeconds, 0);
});

test('Die Drillingsschleuder verschießt für einen Stein drei', () => {
  g.tools = ['sling']; craft(g, 'sling');
  const stone = g.items.stone;
  run(0.05, { ...IDLE, sling: 0 });
  expect([g.shots.length, stone - g.items.stone]).toEqual([3, 1]);
});
