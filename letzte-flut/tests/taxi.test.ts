import { beforeEach, expect, test } from 'vitest';
import { interact, interaction } from '../src/logic/actions';
import { ISLANDS } from '../src/logic/islands';
import { IDLE, update } from '../src/logic/sim';
import { mapChanged, newGame, type Crab, type Game, type GameEvent, type World } from '../src/logic/state';
import { placeTaxi, TAXI } from '../src/logic/taxi';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => { const out: GameEvent[] = []; for (let t = 0; t < seconds - 1e-6; t += 0.05) out.push(...update(g, w, input, 0.05)); return out; };
const beast = (x: number, y: number, kind: Crab['kind'] = 'crab', hp = 200): Crab => ({ id: g.nextId++, kind, x, y, hp, max: hp, biteAt: 1e9, angle: 0, hurtAt: -9, leaving: false });
const mount = () => { g.items.berry = 3; g.taxi = { x: g.player.x + 1, y: g.player.y }; return interact(g, w); };
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = []; g.buildings = []; mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5;
  g.time = ISLANDS[0].daySeconds + 5; g.spawned = 99; g.bossCame = true; g.taxiDay = 0;
});

test('Am ersten Tag keins, danach täglich eins in Laufweite, ohne den Zufall des Spiels zu stören', () => {
  const def = ISLANDS[0], out: GameEvent[] = [];
  g.taxiDay = undefined;
  g.time = def.daySeconds * 0.5;
  placeTaxi(g, w, out);
  expect(g.taxi).toBeUndefined();
  g.time += def.daySeconds + def.nightSeconds;
  const before = g.rng;
  placeTaxi(g, w, out);
  expect(Math.hypot(g.taxi!.x - g.player.x, g.taxi!.y - g.player.y)).toBeLessThan(TAXI.far + 1);
  expect([g.rng, out.length]).toEqual([before, 1]);
  placeTaxi(g, w, out);
  expect(out.length).toBe(1);
});

test('Einsteigen kostet Beeren, ohne Beeren geht es nicht', () => {
  g.taxi = { x: g.player.x + 1, y: g.player.y };
  g.items.berry = 2;
  expect(interaction(g, w)).toMatchObject({ kind: 'taxi', ready: false });
  expect(interact(g, w)).toEqual([]);
  expect(mount()).toMatchObject([{ type: 'taxi', what: 'board' }]);
  expect([g.items.berry, g.taxi]).toEqual([0, undefined]);
});

test('Die Fahrt ist schneller und endet von selbst', () => {
  const walk = () => { const x = g.player.x; run(1, { ...IDLE, dx: 1 }); return g.player.x - x; };
  const slow = walk();
  g.player.x = 40.5;
  mount();
  g.player.x = 40.5;
  expect(walk() / slow).toBeCloseTo(TAXI.speed, 1);
  expect(run(TAXI.seconds).some((e) => e.type === 'taxi' && e.what === 'end')).toBe(true);
  expect(g.ride).toBeUndefined();
});

test('Umrennen tut weh und schleudert weg, aber nur im Fahren und nicht mehrmals sofort', () => {
  mount();
  const c = beast(g.player.x + 1, g.player.y);
  g.crabs = [c];
  run(0.2);
  expect(c.hp).toBe(200);
  const hits = run(0.3, { ...IDLE, dx: 1 }).filter((e) => e.type === 'taxi' && e.what === 'ram').length;
  expect([hits, g.bestRide]).toEqual([1, 1]);
  expect(c.hp).toBeLessThanOrEqual(200 - TAXI.damage);
});

test('Ein Boss lässt sich nicht wegschleudern', () => {
  mount();
  const c = beast(g.player.x + 1.2, g.player.y, 'boss', 400);
  g.crabs = [c];
  run(0.2, { ...IDLE, dx: 1 });
  expect(c.hp).toBe(400 - TAXI.boss);
  expect(c.flung).toBeUndefined();
});
