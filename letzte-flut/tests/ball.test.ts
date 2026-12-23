import { beforeEach, expect, test } from 'vitest';
import { BALL } from '../src/logic/ball';
import { ISLANDS } from '../src/logic/islands';
import { IDLE, update } from '../src/logic/sim';
import { mapChanged, newGame, type Building, type Crab, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => { const out: GameEvent[] = []; for (let t = 0; t < seconds - 1e-6; t += 0.05) out.push(...update(g, w, input, 0.05)); return out; };
const beast = (x: number, y: number): Crab => ({ id: g.nextId++, kind: 'crab', x, y, hp: 200, max: 200, biteAt: 1e9, angle: 0, hurtAt: -9, leaving: false });
const shoot = () => run(0.05, { ...IDLE, swing: true, aim: 0 });
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = []; g.buildings = []; mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5;
  g.time = ISLANDS[0].daySeconds + 5; g.spawned = 99; g.bossCame = true;
  g.balled = true; g.ball = { x: 41.5, y: 40.5, vx: 0, vy: 0, hits: 0 };
});

test('Auf jeder Insel liegt einer nahe beim Start, in Missionen nicht', () => {
  for (const i of [0, 1, 2, 3]) {
    const n = newGame(i, 7), before = n.game.rng;
    update(n.game, n.world, IDLE, 0.05);
    expect(Math.hypot(n.game.ball!.x - n.game.player.x, n.game.ball!.y - n.game.player.y)).toBeLessThan(15);
    expect(n.game.rng).toBe(before);
  }
});

test('Ein Schlag schießt ihn von Angreifer zu Angreifer', () => {
  g.crabs = [beast(44.5, 40.5), beast(45.5, 43)];
  expect(shoot()).toContainEqual(expect.objectContaining({ type: 'ball', what: 'kick' }));
  run(1.2);
  expect(g.bestBall).toBeGreaterThanOrEqual(2);
  expect(g.crabs.every((c) => c.hp <= 200 - BALL.damage)).toBe(true);
});

test('Nach dem letzten Treffer kommt er zurück', () => {
  g.crabs = [beast(44.5, 40.5)];
  shoot();
  run(0.4);
  expect(g.ball!.vx).toBeLessThan(0);
  g.crabs = [];
  let best = 99;
  for (let i = 0; i < 40; i++) { run(0.05); best = Math.min(best, Math.hypot(g.ball!.x - g.player.x, g.ball!.y - g.player.y)); }
  expect(best).toBeLessThan(0.8);
});

test('Auch ein Fehlschuss rollt zurück', () => {
  shoot();
  run(1.5);
  expect(g.ball!.x).toBeGreaterThan(46);
  run(4);
  expect(Math.hypot(g.ball!.x - g.player.x, g.ball!.y - g.player.y)).toBeLessThan(3);
});

test('Er prallt am Zaun ab und bleibt auf der Karte', () => {
  g.buildings = [{ id: 900, kind: 'wall', tx: 44, ty: 40, hp: 500 } as Building]; mapChanged(w);
  shoot();
  run(2);
  expect(g.ball!.x).toBeLessThan(44);
  g.buildings = []; mapChanged(w);
  g.ball = { x: 78, y: 40.5, vx: 13, vy: 0, hits: 0 };
  run(3);
  expect(g.ball.x).toBeLessThan(80);
});

test('Auf dem Wasser treibt er zum Spieler', () => {
  g.ball = { x: 76.5, y: 40.5, vx: 0, vy: 0, hits: 0 };
  run(4);
  expect(g.ball.x).toBeLessThan(75);
});
