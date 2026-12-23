import { expect, test } from 'vitest';
import { interact } from '../src/logic/actions';
import { clockAt } from '../src/logic/clock';
import { tileHeight } from '../src/logic/island';
import { IDLE, update } from '../src/logic/sim';
import { newGame, type GameEvent } from '../src/logic/state';
import { TREASURE } from '../src/logic/treasure';
import { VISIT, visitOf } from '../src/logic/visits';

const start = (from: number) => {
  let seed = from;
  while (visitOf({ seed, islandIndex: 1 }, 0) !== 'bottle') seed++;
  const { game: g, world: w } = newGame(1, seed, [], ['axe', 'pick', 'spear']), events: GameEvent[] = [];
  const go = (seconds: number, input = IDLE) => { for (let t = 0; t < seconds; t += 0.05) { g.player.health = g.player.hunger = 100; events.push(...update(g, w, input, 0.05)); } };
  g.time = w.island.def.daySeconds * VISIT.from - 0.02;
  go(0.1);
  return { g, w, events, go };
};

test('In der Flasche steckt eine Karte, und der Schatz bleibt in der nächsten Nacht trocken', () => {
  for (const from of [1, 20, 40, 60]) {
    const { g, w, go, events } = start(from);
    expect(g.bottle).toBeDefined();
    Object.assign(g.player, g.bottle);
    go(0.1);
    expect(g.bottle).toBeUndefined();
    expect(events.some((e) => e.type === 'treasure' && e.what === 'map')).toBe(true);
    const t = g.treasure!, next = w.island.def.seaLevels[clockAt(w.island.def, g.time).day + 1];
    expect(tileHeight(w.island.heights, Math.floor(t.x), Math.floor(t.y))).toBeGreaterThan(next);
  }
});
test('Graben weckt die Wächter, die Truhe bringt Material, Nüsse und ein Souvenir', () => {
  const { g, w, go, events } = start(1);
  Object.assign(g.player, g.bottle);
  go(0.1);
  g.objects = [];
  w.tiles = undefined;
  Object.assign(g.player, { x: g.treasure!.x - 1, y: g.treasure!.y });
  go(2.6, { ...IDLE, swing: true, aim: 0 });
  expect(g.treasure).toBeUndefined();
  expect(events.filter((e) => e.type === 'treasure' && e.what === 'dig')).toHaveLength(TREASURE.digs);
  expect(g.crabs.filter((c) => c.guard).length).toBeGreaterThan(0);
  const wood = g.items.wood, chests = g.log.chests;
  expect(interact(g, w).map((e) => e.type)).toEqual(['treasure', 'gain', 'offer']);
  expect(g.items.wood).toBe(wood + TREASURE.loot.wood!);
  expect(g.items.nut).toBeGreaterThanOrEqual(3);
  expect(g.offer).toHaveLength(3);
  expect(g.log.chests).toBe(chests);
});
test('Liegt die Flasche bei Flut noch da, nimmt das Meer sie mit', () => {
  const { g, w, go } = start(1);
  g.time = w.island.def.daySeconds + 0.1;
  go(0.1);
  expect(g.bottle).toBeUndefined();
});
