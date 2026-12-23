import { beforeEach, expect, test } from 'vitest';
import { place } from '../src/logic/actions';
import { ISLANDS } from '../src/logic/islands';
import { startMission } from '../src/logic/missions';
import { IDLE, update } from '../src/logic/sim';
import { newGame, type Game, type GameEvent, type World } from '../src/logic/state';
import { TASK, taskOf, tasks, type TaskKind } from '../src/logic/tasks';

let g: Game, w: World;
const step = () => update(g, w, IDLE, 0.05);
const start = (kind: TaskKind) => {
  const day = [0, 1, 2, 3, 4].find((d) => taskOf(g, d) === kind)!;
  // Tag auf den ersten legen: Es zählt nur, welche Aufgabe dran ist.
  g.seed = Array.from({ length: 400 }, (_, i) => i).find((s) => taskOf({ ...g, seed: s, islandIndex: 1 }, 0) === kind)!;
  g.islandIndex = 1;
  g.time = TASK.after + 0.1;
  expect(day).toBeGreaterThanOrEqual(0);
  const out: GameEvent[] = [];
  tasks(g, w, out);
  expect(out).toEqual([{ type: 'task', what: 'new' }]);
  return g.task!;
};
beforeEach(() => { ({ game: g, world: w } = newGame(0, 42)); });

test('jeden Tag gibt es eine andere Aufgabe, am ersten Strandtag die Muschelsuche', () => {
  expect(taskOf(g, 0)).toBe('shells');
  expect(new Set([0, 1, 2, 3, 4].map((d) => taskOf(g, d))).size).toBe(5);
  expect(taskOf(startMission('light', 0).game, 0)).toBeNull();
});
test('Muscheln liegen am Ufer verteilt und bringen am Ende eine Belohnung', () => {
  const t = start('shells');
  expect(t.spots.length).toBe(TASK.need.shells);
  g.player.health = 40;
  const wood = g.items.wood, events: GameEvent[] = [];
  while (!t.done) { Object.assign(g.player, t.spots[0]); events.push(...step()); }
  expect(events.some((e) => e.type === 'task' && e.what === 'done')).toBe(true);
  expect(g.items.wood).toBe(wood + TASK.loot.wood!);
  expect(g.items.nut).toBe(2);
  expect(g.player.health).toBeGreaterThan(70);
});
test('beim Strandlauf zählt die Reihenfolge, und zu langsam heißt von vorn', () => {
  const t = start('race');
  Object.assign(g.player, t.spots[1]); step();
  expect(t.have).toBe(0);
  Object.assign(g.player, t.spots[0]); step();
  expect(t.have).toBe(1);
  g.time = t.until! + 0.1;
  expect(step().some((e) => e.type === 'task' && e.what === 'late')).toBe(true);
  for (const q of t.spots) { Object.assign(g.player, q); step(); }
  expect(t.done).toBe(true);
});
test('die Fahne steht auf dem Gipfel, auf dem Vulkan außerhalb der Lava', () => {
  ({ game: g, world: w } = newGame(2, 42));
  const day = [0, 1, 2, 3, 4].find((d) => taskOf(g, d) === 'climb')!, def = ISLANDS[2];
  g.time = day * (def.daySeconds + def.nightSeconds) + TASK.after + 0.1;
  tasks(g, w, []);
  Object.assign(g.player, g.task!.spots[0]);
  step();
  expect(g.task!.done).toBe(true);
  expect(g.phase).toBe('playing');
});
test('gebaute Palisaden zählen, und nachts ist das Programm vorbei', () => {
  const t = start('build');
  g.objects = []; w.tiles = undefined;
  g.items.wood = 40;
  w.island.heights.fill(6);
  place(g, w, 'palisade', Math.floor(g.player.x) + 1, Math.floor(g.player.y)); step();
  expect(t.have).toBe(1);
  g.time = w.island.def.daySeconds + 1;
  expect(step().some((e) => e.type === 'task' && e.what === 'over')).toBe(true);
  expect(g.task).toBeUndefined();
});
