import { beforeEach, expect, test } from 'vitest';
import { place } from '../src/logic/actions';
import { BUILDS, SPLASH } from '../src/logic/balance';
import { startDive, stepDive } from '../src/logic/dive';
import { GADGET } from '../src/logic/gadgets';
import { ISLANDS } from '../src/logic/islands';
import { PERKS } from '../src/logic/perks';
import { IDLE, update } from '../src/logic/sim';
import { mapChanged, newGame, type Crab, type Game, type GameEvent, type World } from '../src/logic/state';
import { PERK_TEXT } from '../src/texts/souvenirs';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => { const e: GameEvent[] = []; for (let t = 0; t < seconds - 1e-6; t += 0.05) e.push(...update(g, w, input, 0.05)); return e; };
const beast = (x: number, y: number, hp = 40): Crab => ({ id: g.nextId++, kind: 'crab', x, y, hp, biteAt: 1e9, angle: 0, hurtAt: -9, leaving: false });
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = []; mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5;
  Object.assign(g.items, { wood: 100, stone: 100, fiber: 100 });
  g.time = ISLANDS[0].daySeconds + 5; g.spawned = 99; g.bossCame = true;
});

test('Jedes Souvenir hat einen Text', () => { for (const id of PERKS) expect(PERK_TEXT[id].name.length).toBeGreaterThan(2); });

test('Die Frisbee trifft von selbst, aber nicht dauernd', () => {
  g.perks = ['frisbee'];
  g.crabs = [beast(42.2, 40.4, 400)];
  g.crabs[0].flung = { to: 0, until: 0 };
  const hits = run(3).filter((e) => e.type === 'hit').length;
  expect(hits).toBeGreaterThanOrEqual(1);
  expect(hits).toBeLessThanOrEqual(6);
});

test('Das Blitzlicht hält Angreifer nach knappem Ausweichen fest', () => {
  g.perks = ['flash'];
  g.crabs = [{ ...beast(41.2, 40.5), biteAt: 0 }, beast(42.5, 40.5)];
  g.player.dashAt = g.time;
  const events = run(0.05);
  expect(events.some((e) => e.type === 'dodge')).toBe(true);
  expect(g.crabs[1].dazed).toBeGreaterThan(g.time + 1);
  const x = g.crabs[1].x;
  run(0.5);
  expect(g.crabs[1].x).toBe(x);
});

test('Die Versicherung zahlt genau einmal', () => {
  g.perks = ['insurance']; g.player.health = 1; g.player.hunger = 0;
  expect(run(3).some((e) => e.type === 'insured')).toBe(true);
  expect(g.phase).toBe('playing');
  g.player.health = 0.1; run(3);
  expect(g.phase).toBe('lost');
});

test('Der Zimmerservice repariert am Morgen, die Freibadkarte lädt schneller', () => {
  g.perks = ['service', 'pool'];
  place(g, w, 'palisade', 42, 40); g.buildings[0].hp = 10;
  g.crabs = [beast(41.4, 40.5, 5)];
  run(0.05, { ...IDLE, swing: true, aim: 0 });
  expect(g.player.wumms).toBeGreaterThan(SPLASH.perKill * GADGET.pool);
  g.time = ISLANDS[0].daySeconds + ISLANDS[0].nightSeconds - 0.02;
  expect(run(0.1).some((e) => e.type === 'service')).toBe(true);
  expect(g.buildings[0].hp).toBe(BUILDS.palisade.hp);
});

test('Mit dem Schnorchel reicht die Luft doppelt so lang', () => {
  const air = (lungs: number) => { const d = startDive('beach', 1, lungs); d.y = 4; for (let i = 0; i < 300; i++) stepDive(d, { dx: 0, dy: 0, burst: false }, 1 / 60); return 1 - d.air; };
  expect(air(1) / air(GADGET.lungs)).toBeCloseTo(GADGET.lungs);
});
