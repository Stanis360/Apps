import { expect, test } from 'vitest';
import { interact, interaction } from '../src/logic/actions';
import { ISLANDS } from '../src/logic/islands';
import { IDLE, update } from '../src/logic/sim';
import { newGame, type GameEvent } from '../src/logic/state';
import { pants, VISIT, visitOf, type Visit } from '../src/logic/visits';

const start = (kind: Visit) => {
  let seed = 1;
  while (visitOf({ seed, islandIndex: 1 }, 0) !== kind) seed++;
  const run = newGame(1, seed, [], ['axe', 'pick', 'spear']), g = run.game;
  g.player.hunger = 100;
  g.time = ISLANDS[1].daySeconds * VISIT.from - 0.02;
  const events: GameEvent[] = [];
  const go = (seconds: number, input = IDLE) => { for (let t = 0; t < seconds; t += 0.05) events.push(...update(g, run.world, input, 0.05)); };
  go(0.1);
  return { g, w: run.world, events, go };
};

test('am ersten Tag der Geschichte und in Missionen kommt niemand, danach jeden Tag etwas anderes', () => {
  for (let seed = 1; seed < 40; seed++) {
    expect(visitOf({ seed, islandIndex: 0 }, 0)).toBeNull();
    expect(new Set([0, 1, 2, 3].map((d) => visitOf({ seed, islandIndex: 1 }, d))).size).toBe(4);
  }
});

test('die Goldkrabbe verschnauft, gibt Beute, zählt nicht als Sieg und vergräbt sich sonst', () => {
  const a = start('gold'), crab = a.g.crabs.find((c) => c.kind === 'gold')!;
  expect(a.events).toContainEqual({ type: 'visit', kind: 'gold' });
  a.g.player.x = crab.x - 1; a.g.player.y = crab.y; crab.hp = 1;
  const wood = a.g.items.wood;
  while (!pants(a.g, crab)) a.g.time += 0.05;
  a.go(0.1, { ...IDLE, swing: true, aim: 0 });
  expect(a.g.crabs.some((c) => c.kind === 'gold')).toBe(false);
  expect(a.g.items.wood).toBe(wood + VISIT.goldLoot.wood!);
  expect(a.g.kills).toBe(0);
  const b = start('gold');
  b.go(VISIT.gold.stays + 0.2);
  expect(b.g.crabs.some((c) => c.kind === 'gold')).toBe(false);
  expect(b.events.some((e) => e.type === 'goldGone')).toBe(true);
});

test('das Hilfspaket landet mit Wachen, die erst in der Nähe angreifen, und lässt sich öffnen', () => {
  const { g, w, go, events } = start('parcel');
  expect(g.parcel).toBeTruthy();
  go(VISIT.parcelFalls + 0.1);
  const box = g.objects.find((o) => o.holds === 'parcel')!, guards = g.crabs.filter((c) => c.guard);
  expect(events.some((e) => e.type === 'parcelDown')).toBe(true);
  expect(guards.length).toBeGreaterThanOrEqual(1);
  const [x, y] = [guards[0].x, guards[0].y];
  go(1);
  expect([guards[0].x, guards[0].y]).toEqual([x, y]);
  g.player.x = box.tx + 0.5; g.player.y = box.ty + 1.6;
  const chests = g.log.chests, stone = g.items.stone;
  expect(interact(g, w)).toContainEqual({ type: 'parcel' });
  expect(g.items.stone).toBe(stone + VISIT.parcelLoot.stone!);
  expect(g.log.chests).toBe(chests);
});

test('Händlerin Herta tauscht einmal Material gegen eine Souvenirwahl und geht zur Flut', () => {
  const { g, w } = start('trader');
  g.player.x = g.trader!.x; g.player.y = g.trader!.y + 1;
  g.objects = [];
  expect(interaction(g, w)).toMatchObject({ kind: 'trade', ready: false });
  expect(interact(g, w)).toEqual([]);
  Object.assign(g.items, { wood: 20, stone: 20 });
  expect(interact(g, w).map((e) => e.type)).toEqual(['traded', 'offer']);
  expect(g.offer).toHaveLength(3);
  expect(g.items.wood).toBe(20 - VISIT.trade.wood!);
  g.offer = undefined;
  expect(interaction(g, w)).toBeNull();
  g.time = ISLANDS[1].daySeconds + 0.1;
  update(g, w, IDLE, 0.05);
  expect(g.trader).toBeUndefined();
});
