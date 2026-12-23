import { beforeEach, expect, test } from 'vitest';
import { PEST } from '../src/logic/balance';
import { ISLANDS } from '../src/logic/islands';
import { pestAt, PESTS, urged } from '../src/logic/pests';
import { IDLE, update } from '../src/logic/sim';
import { mapChanged, newGame, type Crab, type Game, type GameEvent, type PestKind, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds - 1e-6; t += 0.05) events.push(...update(g, w, input, 0.05));
  return events;
};
const beast = (x: number, y: number, hp = 40, pest?: PestKind): Crab => ({ id: g.nextId++, kind: 'crab', x, y, hp, max: 80, biteAt: 1e9, angle: 0, hurtAt: -9, leaving: false, ...(pest && { pest }) });
const hit = () => run(0.05, { ...IDLE, swing: true, aim: 0 });
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = []; mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5;
  g.time = ISLANDS[0].daySeconds + 5; g.spawned = 99; g.bossCame = true;
});

test('Erste Nacht ohne, danach eine und mehr, in Missionen keine', () => {
  const list = (day: number) => Array.from({ length: 20 }, (_, i) => pestAt(g, day, i, 20)).filter(Boolean);
  expect(list(0)).toEqual([]);
  expect(list(1)).toHaveLength(1);
  expect(new Set(list(3)).size).toBe(3);
  expect(list(9)).toHaveLength(PEST.most);
  expect(PESTS).toEqual(expect.arrayContaining(list(3)));
  g.mission = { id: 'light' } as Game['mission'];
  expect(list(3)).toEqual([]);
});

test('Der Reiseleiter treibt nur die Gruppe in seiner Nähe an', () => {
  g.crabs = [beast(50, 40, 80, 'guide'), beast(52, 40), beast(60, 40)];
  expect(g.crabs.map((c) => urged(g, c))).toEqual([false, true, false]);
});

test('Neben dem Handtuch tut ein Schlag nur halb so weh', () => {
  g.crabs = [beast(41.4, 40.5, 80)];
  hit();
  const open = 80 - g.crabs[0].hp;
  g.player.swingAt = -9; g.player.combo = 0; g.player.lastHit = -9;
  g.crabs = [beast(41.4, 40.5, 80), beast(44, 40.5, 80, 'towel')];
  hit();
  expect(80 - g.crabs[0].hp).toBeCloseTo(open * PEST.towelShare);
});

test('Der Sonnenanbeter erholt sich, solange ihn niemand trifft', () => {
  g.crabs = [beast(50, 40.5, 40, 'lotion')];
  g.crabs[0].hurtAt = g.time;
  run(PEST.lotionRest - 0.2);
  expect(g.crabs[0].hp).toBe(40);
  run(1.2);
  expect(g.crabs[0].hp).toBeGreaterThan(46);
});

test('Der Doppelbucher lässt drei Mitreisende und Beute da', () => {
  g.crabs = [beast(41.4, 40.5, 1, 'twin')];
  const events = hit();
  expect(events.some((e) => e.type === 'pest' && e.what === 'gone')).toBe(true);
  expect(g.crabs.filter((c) => c.kind === 'runner')).toHaveLength(PEST.twins);
  expect([g.pests, g.items.wood, g.player.wumms! >= PEST.wumms]).toEqual([['twin'], PEST.loot.wood, true]);
});
