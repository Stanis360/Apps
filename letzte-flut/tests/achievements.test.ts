import { describe, expect, test } from 'vitest';
import { ACHIEVEMENTS, award, DEFAULT_LOOK, owns, SKINS, SLOTS_LOOK } from '../src/logic/achievements';
import { place } from '../src/logic/actions';
import type { ToolId } from '../src/logic/balance';
import { nextTrip, startTrip } from '../src/logic/endless';
import { loadGame, loadProfile, recordEscape, saveProfile } from '../src/logic/save';
import { newGame, type Game } from '../src/logic/state';
import { ACHIEVEMENT, SKIN } from '../src/texts/erfolge';
import { playBot, type Style } from './bot';

const memory = () => {
  const m = new Map<string, string>();
  return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) };
};
const ids = (g: Game, p = loadProfile(null)) => award(p, g).map((a) => a.id);
const won = (island: number, change: (g: Game) => void = () => {}) => {
  const { game } = newGame(island, 5);
  game.time = 700;
  game.phase = 'won';
  change(game);
  return game;
};

test('jeder Erfolg und jedes Aussehen hat einen Namen, und jedes Aussehen ist erreichbar', () => {
  expect(ACHIEVEMENTS.map((a) => a.id).sort()).toEqual(Object.keys(ACHIEVEMENT).sort());
  for (const slot of SLOTS_LOOK) {
    expect(Object.keys(SKIN[slot])).toEqual([...SKINS[slot]]);
    for (const skin of SKINS[slot]) expect(owns({ achievements: ACHIEVEMENTS.map((a) => a.id) }, slot, skin), skin).toBe(true);
  }
});

test('Zähler: Ohne-Erfolge gibt es nur, wenn wirklich nichts passiert ist', () => {
  expect(ids(won(1))).toEqual(expect.arrayContaining(['noleak', 'untouched']));
  expect(ids(won(1, (g) => { g.log.leaks = 1; g.log.hits = 1; }))).toEqual([]);
  expect(ids(won(0, (g) => { g.kills = 1; g.log.crafted = 1; }))).toEqual([]);
  expect(ids(won(0, (g) => { g.time = 290; g.kills = 1; }))).toEqual(['express', 'barehands']);
  expect(ids(won(2, (g) => { g.log.walls = 1; }))).toEqual([]);
  // Verloren oder noch unterwegs zählt nicht.
  expect(ids(won(1, (g) => { g.phase = 'lost'; }))).toEqual([]);
});

test('Bauen und Feuer werden gezählt; jeder Erfolg kommt nur einmal', () => {
  const { game: g, world: w } = newGame(0, 42), p = loadProfile(null);
  g.objects = []; g.player.x = 40.5; g.player.y = 40.5; g.items.wood = g.items.stone = 50;
  place(g, w, 'fire', 42, 40);
  place(g, w, 'palisade', 43, 40);
  expect(g.log).toMatchObject({ fires: 1, walls: 1 });
  g.log.meat = 5;
  expect(ids(g, p)).toEqual(['meat']);
  expect(ids(g, p)).toEqual([]);
});

test('ältere Spielstände schenken keine Ohne-Erfolge', () => {
  const store = memory(), { game } = newGame(1, 5), { log: _log, ...old } = game;
  store.setItem('letzte-flut/spiel/1', JSON.stringify(old));
  const back = loadGame(store)!.game;
  back.phase = 'won';
  expect(ids(back)).toEqual([]);
});

test('Feuer zählt über den ganzen Endlos-Urlaub', () => {
  const run = (fires: number) => {
    const { game } = startTrip(3, []);
    game.log.fires = fires; game.phase = 'won';
    const next = nextTrip(game, 4).game;
    next.trip!.nights = 5;
    return ids(next);
  };
  expect(run(0)).toEqual(['nofire']);
  expect(run(1)).toEqual([]);
});

test('Aussehen wird gespeichert, aber nur, wenn es verdient ist', () => {
  const store = memory(), p = loadProfile(store);
  p.escapes = 1;
  ids(newGame(0, 1).game, p);
  Object.assign(p.look, { sail: 'towel', hat: 'plug' });
  saveProfile(store, p);
  expect(loadProfile(store).look).toEqual({ ...DEFAULT_LOOK, sail: 'towel' });
});

/** Für jeden schweren Erfolg gibt es eine Spielweise, mit der ihn der automatische Spieler wirklich holt. */
describe('auch die schweren Erfolge sind schaffbar', () => {
  const ALL: ToolId[] = ['axe', 'pick', 'spear'];
  test.each<[string, number, ToolId[], Style]>([
    ['express', 0, [], { hasty: true }], ['noleak', 1, ALL, {}], ['nowalls', 2, ALL, {}],
    ['barehands', 0, [], { bare: true }], ['peace', 0, [], { peace: true }], ['untouched', 1, ALL, { shell: true }],
  ])('%s', (id, island, tools, style) => {
    let done = false;
    for (let seed = 2000; seed < 2000 + 31 * 12 && !done; seed += 31) {
      const { game, world } = newGame(island, seed, [], tools), p = loadProfile(null);
      playBot(game, world, 1500, style);
      if (game.phase === 'won') recordEscape(p, game);
      done = ids(game, p).includes(id);
    }
    expect(done).toBe(true);
  }, 90000);
});
