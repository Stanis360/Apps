import { beforeEach, expect, test } from 'vitest';
import { DEEP } from '../src/logic/balance';
import { craft } from '../src/logic/actions';
import { ISLANDS } from '../src/logic/islands';
import { depthAt, IDLE, update } from '../src/logic/sim';
import { SURF, surfing } from '../src/logic/surf';
import { newGame, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number, input: Partial<typeof IDLE> = {}) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds - 1e-6; t += 0.05) events.push(...update(g, w, { ...IDLE, ...input }, 0.05));
  return events;
};
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  // Mitten in der linken oberen Ecke ist nur Wasser.
  g.player.x = 6; g.player.y = 6;
});

test('Mit Brett gleitet man schnell und ohne Schaden, ohne Brett reißt die Strömung', () => {
  expect(depthAt(g, w, 6, 6)).toBeGreaterThan(DEEP);
  run(1);
  const hurt = g.player.health;
  expect(hurt).toBeLessThan(98);
  Object.assign(g.items, { wood: 20, fiber: 20 });
  expect(craft(g, 'board')).toEqual([{ type: 'crafted' }]);
  const x = g.player.x;
  run(1.5, { dx: 1 });
  expect(g.player.health).toBeGreaterThanOrEqual(hurt);
  expect(g.player.x - x).toBeGreaterThan(5);
  // Losgelassen rutscht es noch ein Stück.
  const y = g.player.x;
  run(0.3);
  expect(g.player.x - y).toBeGreaterThan(0.5);
});

test('Nachts hilft das Brett nicht', () => {
  g.tools = ['board'];
  expect(surfing(g, w)).toBe(true);
  g.time = ISLANDS[0].daySeconds + 5;
  expect(surfing(g, w)).toBe(false);
});

test('Jeden Tag schwimmt neues Treibgut draußen, auf jeder Insel und immer im Wasser', () => {
  for (let i = 0; i < 4; i++) for (let seed = 1; seed < 15; seed++) {
    ({ game: g, world: w } = newGame(i, seed));
    run(0.05);
    expect(g.flotsam).toHaveLength(SURF.crates);
    for (const o of g.flotsam!) expect(depthAt(g, w, o.x, o.y)).toBeGreaterThan(DEEP);
  }
});

test('Einsammeln bringt Material', () => {
  g.tools = ['board'];
  run(0.05);
  const o = g.flotsam!.find((q) => q.kind === 'planks')!, wood = g.items.wood;
  g.player.x = o.x; g.player.y = o.y;
  expect(run(0.05).some((e) => e.type === 'flotsam')).toBe(true);
  expect([g.items.wood - wood, g.salvaged]).toEqual([SURF.loot.planks.wood, 1]);
});

test('Wer draußen stehen bleibt, wird vom Hai gebissen. An Land verschwindet er', () => {
  g.tools = ['board'];
  const events = run(SURF.shark.after + 9);
  expect(events.filter((e) => e.type === 'shark').map((e) => (e as { what: string }).what)).toEqual(expect.arrayContaining(['comes', 'bite']));
  expect(g.player.health).toBeLessThan(100);
  g.player.x = 40.5; g.player.y = 40.5;
  run(0.2);
  expect(g.shark).toBeUndefined();
});
