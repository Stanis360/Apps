import { describe, expect, test } from 'vitest';
import { BUILDS, OBJECTS, TOOLS, type Item } from '../src/logic/balance';
import { endlessDef, nextTrip, startTrip, tripSums } from '../src/logic/endless';
import { tileHeight } from '../src/logic/island';
import { loadGame, loadProfile, recordTrip, saveGame } from '../src/logic/save';
import { newGame, newLog } from '../src/logic/state';
import { MOTTO } from '../src/texts/briefe';
import { playBot } from './bot';

const memory = () => {
  const m = new Map<string, string>();
  return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) };
};
const cycle = (g: { trip?: { def: { daySeconds: number; nightSeconds: number } } }) => g.trip!.def.daySeconds + g.trip!.def.nightSeconds;

test('die Reise beginnt leer und nie auf dem Vulkan; keine Insel und kein Motto zweimal hintereinander', () => {
  for (let seed = 1; seed <= 12; seed++) {
    let { game } = startTrip(seed, ['wall']);
    expect(game.islandIndex).toBeLessThan(2);
    expect(game.tools).toEqual([]);
    for (let n = 0; n < 4; n++) {
      game.phase = 'won';
      const next = nextTrip(game, seed * 100 + n).game;
      expect(next.islandIndex).not.toBe(game.islandIndex);
      expect(next.trip!.motto).not.toBe(game.trip!.motto);
      expect(next.trip!.level).toBe(n + 1);
      game = next;
    }
  }
});

test('Werkzeug und Baupläne kommen mit, Material nicht; Nächte, Zeit und Siege zählen zusammen', () => {
  const { game } = startTrip(7, ['wall']);
  Object.assign(game, { tools: ['axe', 'sling'], phase: 'won', kills: 5, time: cycle(game) + 20 });
  game.items.wood = 50;
  const next = nextTrip(game, 8).game;
  expect(next).toMatchObject({ tools: ['axe', 'sling'], plans: ['wall'], items: { wood: 0 }, trip: { level: 1, nights: 1, kills: 5, seconds: cycle(game) + 20 } });
  next.time = 2 * cycle(next) - 1;
  next.kills = 3;
  expect(tripSums(next)).toMatchObject({ level: 1, nights: 2, kills: 8 });
});

test('spätere Inseln haben mehr Angreifer', () => {
  const sum = (level: number) => endlessDef(0, 5, level, 'quiet').waves[1];
  expect(sum(3)).toBeGreaterThan(sum(1));
  expect(sum(9)).toBeGreaterThan(sum(3));
});

describe.each(Object.keys(MOTTO) as (keyof typeof MOTTO)[])('Motto %s', (motto) => {
  test('jede Insel ist schaffbar: genug Material und Wrackteile, Boot erst am letzten Tag', () => {
    for (const island of motto === 'stones' ? [2] : [0, 1, 2]) for (const level of motto === 'start' ? [0] : [1, 4, 9, 20]) for (let seed = 1; seed <= 4; seed++) {
      const def = endlessDef(island, seed, level, motto), n = def.waves.length, label = `${def.id} Stufe ${level} Seed ${seed}`;
      expect([def.frogs.length, def.brutes.length, def.seaLevels.length - 1], label).toEqual([n, n, n]);
      expect([...def.seaLevels].sort((a, b) => a - b)).toEqual(def.seaLevels);
      const wreck = def.boat.reduce((s, c) => s + (c.wreck ?? 0), 0);
      expect(wreck).toBeLessThanOrEqual(def.wreck[n - 2]);
      expect(wreck).toBeGreaterThan(def.wreck[n - 3] ?? 0);
      const { game, world } = newGame(island, seed, [], [], { trip: { level, nights: 0, seconds: 0, kills: 0, motto, def, log: newLog() } });
      const need: Record<string, number> = {}, have: Record<string, number> = {};
      for (const c of [...def.boat, BUILDS.boat.cost, TOOLS.axe, TOOLS.pick, TOOLS.spear]) for (const [i, k] of Object.entries(c) as [Item, number][]) if (i !== 'wreck') need[i] = (need[i] ?? 0) + k;
      for (const o of game.objects) if (tileHeight(world.island.heights, o.tx, o.ty) > def.seaLevels[1]) for (const [i, k] of Object.entries(OBJECTS[o.kind].gives)) have[i] = (have[i] ?? 0) + k;
      for (const i in need) expect(have[i] ?? 0, `${i} auf ${label}`).toBeGreaterThan(need[i] * 1.25);
    }
  });
});

test('Story und Endlos-Urlaub haben getrennte Spielstände', () => {
  const store = memory(), story = newGame(1, 3).game, trip = startTrip(4, []).game;
  saveGame(store, story);
  saveGame(store, trip);
  expect(loadGame(store)!.game.trip).toBeUndefined();
  const back = loadGame(store, 'trip')!;
  expect(back.game.trip).toEqual(trip.trip);
  expect(back.world.island.def).toEqual(trip.trip!.def);
});

test('Rekord: erst Nächte, dann Inseln; ohne Nacht kein Rekord; Story bleibt unberührt', () => {
  const store = memory(), p = loadProfile(store), { game } = startTrip(4, []);
  game.phase = 'lost';
  expect(recordTrip(p, game)).toBe(false);
  game.time = cycle(game) + 5;
  expect(recordTrip(p, game)).toBe(true);
  expect(recordTrip(p, game)).toBe(false);
  game.phase = 'won';
  expect(recordTrip(p, game)).toBe(true);
  expect(p).toMatchObject({ best: { nights: 1, islands: 1 }, reached: 0, escapes: 0, finished: 0 });
});

test('ein einfacher automatischer Spieler kommt meistens über die ersten Inseln', () => {
  const nights = [500, 577, 654, 731, 808, 885, 962, 1039].map((seed) => {
    let run = startTrip(seed, []);
    for (let n = 0; n < 3; n++) {
      playBot(run.game, run.world, 3000);
      if (run.game.phase !== 'won') break;
      run = nextTrip(run.game, seed + n + 1);
    }
    return tripSums(run.game).nights;
  });
  expect(nights.filter((n) => n >= 3).length).toBeGreaterThanOrEqual(5);
}, 120000);
