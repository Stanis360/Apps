import { beforeEach, expect, test } from 'vitest';
import { interact, interaction } from '../src/logic/actions';
import { clockAt } from '../src/logic/clock';
import { FISHING } from '../src/logic/fishing';
import { mainland } from '../src/logic/path';
import { MAP } from '../src/logic/balance';
import { depthAt, IDLE, update } from '../src/logic/sim';
import { newGame, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds; t += 0.05) events.push(...update(g, w, IDLE, 0.05));
  return events;
};
/** Trockenes Feld, von dem aus der Schwarm in Wurfweite ist. */
const shore = (i: number) => {
  const s = g.shoals![i];
  return [...mainland(g, w)].map((k) => ({ x: (k % MAP) + 0.5, y: Math.floor(k / MAP) + 0.5 })).filter((q) => depthAt(g, w, q.x, q.y) < 0).sort((a, b) => Math.hypot(a.x - s.x, a.y - s.y) - Math.hypot(b.x - s.x, b.y - s.y))[0];
};
const whats = (e: GameEvent[]) => e.flatMap((q) => (q.type === 'fish' ? [q.what] : []));
/** Auswerfen und auf den Biss warten. */
const bite = () => { expect(whats(interact(g, w))).toEqual(['cast']); for (let n = 0; n < 200; n++) if (whats(run(0.04)).includes('bite')) return; throw new Error('kein Biss'); };
beforeEach(() => { ({ game: g, world: w } = newGame(0, 42)); g.objects = []; run(FISHING.from + 0.5); Object.assign(g.player, shore(0)); g.gull = undefined; });

test('Auf jeder Insel stehen am Morgen zwei Schwärme, die man vom Trockenen aus erreicht', () => {
  for (const island of [0, 1, 2, 3]) for (const seed of [1, 7, 42]) {
    ({ game: g, world: w } = newGame(island, seed));
    run(FISHING.from + 0.5);
    expect(g.shoals).toHaveLength(FISHING.shoals);
    g.shoals!.forEach((s, i) => { const q = shore(i); expect(depthAt(g, w, s.x, s.y)).toBeGreaterThan(0.1); expect(Math.hypot(q.x - s.x, q.y - s.y)).toBeLessThan(FISHING.reach); });
  }
});
test('Wer beim Biss sofort zieht, bekommt das Doppelte, der letzte Fisch ist der dickste', () => {
  bite();
  const before = g.items.meat + g.items.wood;
  expect(interact(g, w)[0]).toMatchObject({ type: 'fish', quick: true });
  expect(g.items.meat + g.items.wood).toBeGreaterThanOrEqual(before + 2);
  bite(); run(0.5); expect(interact(g, w)[0]).toMatchObject({ quick: false });
  bite(); expect(whats(interact(g, w))).toEqual(['big']);
  expect(g.items.nut).toBe(1);
  expect(g.shoals![0].left).toBe(0);
  expect(interaction(g, w)?.kind).not.toBe('fish');
});
test('Zu früh gezogen gibt nichts, zu spät beißt es noch einmal', () => {
  interact(g, w); run(0.5);
  expect(whats(interact(g, w))).toEqual(['early']);
  bite();
  expect(whats(run(FISHING.window + 0.1))).toEqual(['gone']);
  expect(g.line).toBeDefined();
  expect(g.shoals![0].left).toBe(FISHING.each);
});
test('Weglaufen holt die Angel ein, und mit der Flut ziehen die Schwärme weiter', () => {
  interact(g, w); run(0.1);
  g.player.x -= 1; run(0.1);
  expect(g.line).toBeUndefined();
  g.time = w.island.def.daySeconds + 0.1; run(0.1);
  expect(clockAt(w.island.def, g.time).night).toBe(true);
  expect(g.shoals).toBeUndefined();
});
