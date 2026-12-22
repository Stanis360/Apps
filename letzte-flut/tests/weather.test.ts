import { expect, test } from 'vitest';
import { clockAt } from '../src/logic/clock';
import { ISLANDS } from '../src/logic/islands';
import { IDLE, update } from '../src/logic/sim';
import { newGame } from '../src/logic/state';
import { WEATHER, weatherOf, weatherStrength } from '../src/logic/weather';

const seedWith = (island: number, day: number, night: boolean, kind: string) => {
  for (let s = 1; s < 400; s++) if (weatherOf({ seed: s, islandIndex: island }, day, night) === kind) return s;
  throw new Error(`kein ${kind}`);
};
const at = (island: number, day: number, night: boolean, kind: string) => {
  const run = newGame(island, seedWith(island, day, night, kind)), d = ISLANDS[island];
  run.game.time = day * (d.daySeconds + d.nightSeconds) + (night ? d.daySeconds : 0) + 8;
  run.game.spawned = 99; run.game.bossCame = true; run.game.player.hunger = 100;
  return run;
};

test('das Wetter steht mit der Insel fest, und der erste Tag samt Nacht am Strand bleibt schön', () => {
  for (let s = 1; s < 60; s++) {
    expect(weatherOf({ seed: s, islandIndex: 0 }, 0, false)).toBe('clear');
    expect(weatherOf({ seed: s, islandIndex: 0 }, 0, true)).toBe('clear');
    expect(weatherOf({ seed: s, islandIndex: 1 }, 2, true)).toBe(weatherOf({ seed: s, islandIndex: 1 }, 2, true));
    expect(['clear', 'ash']).toContain(weatherOf({ seed: s, islandIndex: 2 }, 1, true));
  }
});

test('bei Regen wachsen Beeren doppelt so schnell nach', () => {
  const { game: g, world: w } = at(1, 1, false, 'rain'), berry = g.objects.find((o) => o.kind === 'berry')!;
  berry.readyAt = g.time + 20;
  for (let i = 0; i < 100; i++) update(g, w, IDLE, 0.05);
  expect(berry.readyAt - g.time).toBeCloseTo(20 - 5 * WEATHER.regrow, 1);
});

test('ein Blitz warnt vorher, trifft auch Angreifer und zählt nicht als eigener Sieg', () => {
  const { game: g, world: w } = at(1, 1, true, 'storm');
  g.objects = []; g.bombs = []; g.nextBombAt = g.time + 99;
  g.crabs = [{ id: 1, kind: 'crab', x: g.player.x + 5, y: g.player.y, hp: 20, biteAt: 0, angle: 0, hurtAt: -9, leaving: false }];
  g.bombs = [{ id: 2, x: g.player.x + 5, y: g.player.y, at: g.time + 0.1, bolt: true }];
  const health = g.player.health, events = [];
  for (let i = 0; i < 4; i++) events.push(...update(g, w, IDLE, 0.05));
  expect(events).toContainEqual(expect.objectContaining({ type: 'impact', bolt: true }));
  expect(g.crabs).toHaveLength(0);
  expect(g.kills).toBe(0);
  expect(g.player.health).toBeGreaterThan(health - 5);
  g.nextBombAt = g.time;
  update(g, w, IDLE, 0.05);
  expect(g.bombs.length).toBe(2);
});

test('das Wetter zieht auf und ab', () => {
  const { game: g } = at(1, 1, true, 'fog'), d = ISLANDS[1];
  expect(weatherStrength(g)).toBe(1);
  g.time -= 7.5;
  expect(clockAt(d, g.time).night).toBe(true);
  expect(weatherStrength(g)).toBeLessThan(0.2);
});
