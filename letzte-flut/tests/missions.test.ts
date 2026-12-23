import { describe, expect, test } from 'vitest';
import { award } from '../src/logic/achievements';
import { interact, towerOf } from '../src/logic/actions';
import { totalSeconds } from '../src/logic/clock';
import { sinks } from '../src/logic/islands';
import { LEVELS, MISSIONS, progress, startMission, type MissionId } from '../src/logic/missions';
import { loadGame, loadProfile, missionOpen, recordMission, saveGame, saveProfile } from '../src/logic/save';
import { canRush, IDLE, update } from '../src/logic/sim';
import { newGame, type Game, type World } from '../src/logic/state';
import { MISSION } from '../src/texts/missionen';
import { playBot } from './bot';

const memory = () => {
  const m = new Map<string, string>();
  return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) };
};
/** Springt kurz vor das Ende der letzten Nacht, ohne Angreifer. */
const toEnd = (g: Game, w: World) => { g.time = totalSeconds(w.island.def) - 0.05; g.spawned = 999; g.crabs = []; for (let i = 0; i < 4; i++) update(g, w, IDLE, 0.05); };

test('jede Mission hat Texte und beginnt jedes Mal gleich', () => {
  for (const m of MISSIONS) {
    expect(MISSION[m.id].name).toBeTruthy();
    for (const l of LEVELS) {
      const a = startMission(m.id, l).game, b = startMission(m.id, l).game;
      expect(a).toEqual(b);
      const n = a.mission!.def.waves.length;
      expect([a.mission!.def.frogs.length, a.mission!.def.brutes.length, a.mission!.def.seaLevels.length - 1]).toEqual([n, n, n]);
      expect(a.mission!.need).toBeLessThanOrEqual(m.id === 'frogs' ? a.mission!.def.waves.reduce((x, y) => x + y) : m.id === 'luggage' ? a.objects.filter((o) => o.holds === 'luggage').length : 99);
    }
  }
});

test('Leuchtturm: durchhalten gewinnt, ein eingestürzter Turm verliert, abreißen geht nicht', () => {
  const won = startMission('light', 0);
  expect(sinks(won.world.island.def)).toBe(false);
  toEnd(won.game, won.world);
  expect(won.game.phase).toBe('won');
  const lost = startMission('light', 0);
  towerOf(lost.game)!.hp = 0;
  update(lost.game, lost.world, IDLE, 0.05);
  expect([lost.game.phase, lost.game.cause]).toEqual(['lost', 'tower']);
});

test('Bitte nicht hauen: ein Sieg beendet die Mission', () => {
  const { game, world } = startMission('truce', 1);
  game.kills = 1;
  update(game, world, IDLE, 0.05);
  expect([game.phase, game.cause]).toEqual(['lost', 'truce']);
});

test('Gepäck: Koffer zählen, und zu viele verlorene beenden die Mission', () => {
  const { game, world } = startMission('luggage', 2), bag = game.objects.find((o) => o.holds === 'luggage')!;
  Object.assign(game.player, { x: bag.tx + 0.5, y: bag.ty + 1.4 });
  expect(interact(game, world)).toEqual([{ type: 'luggage', found: 1 }]);
  update(game, world, IDLE, 0.05);
  expect([game.phase, progress(game)]).toEqual(['playing', 1]);
  game.objects = game.objects.filter((o) => o !== game.objects.find((q) => q.holds === 'luggage'));
  update(game, world, IDLE, 0.05);
  expect([game.phase, game.cause]).toEqual(['lost', 'luggage']);
});

test('Sammeln und Besiegen: Ziel erreicht gewinnt sofort, Zeit vorbei verliert', () => {
  for (const id of ['gems', 'frogs'] as MissionId[]) {
    const a = startMission(id, 0);
    if (id === 'gems') a.game.items.obsidian = a.game.mission!.need; else a.game.kills = a.game.mission!.need;
    update(a.game, a.world, IDLE, 0.05);
    expect(a.game.phase).toBe('won');
    const b = startMission(id, 0);
    toEnd(b.game, b.world);
    expect([b.game.phase, b.game.cause]).toEqual(['lost', 'time']);
  }
});

test('Die Flut kann man auch am letzten Tag rufen, außer sie verschluckt die Insel', () => {
  const light = startMission('light', 0), rush = startMission('rush', 0), def = light.world.island.def;
  light.game.time = 2 * (def.daySeconds + def.nightSeconds) + 5;
  expect(canRush(light.game, light.world)).toBe(true);
  expect(canRush(rush.game, rush.world)).toBe(false);
});

test('eigener Spielstand, und die beste Schwierigkeit bleibt', () => {
  const store = memory(), story = newGame(1, 3).game, m = startMission('luggage', 1).game;
  saveGame(store, story);
  saveGame(store, m);
  expect(loadGame(store)!.game.mission).toBeUndefined();
  expect(loadGame(store, 'mission')!.game.mission).toEqual(m.mission);
  const p = loadProfile(store);
  expect([recordMission(p, 'luggage', 1), recordMission(p, 'luggage', 0), recordMission(p, 'luggage', 2)]).toEqual([true, false, true]);
  saveProfile(store, p);
  expect(loadProfile(store).missions).toEqual({ luggage: 3 });
  expect([missionOpen(p, 0), missionOpen(p, 1)]).toEqual([true, false]);
});

test('Erfolge: eine, alle, alle schwer; Missionen zählen nicht als Flucht oder für Kisten', () => {
  const p = loadProfile(memory()), { game } = startMission('rush', 0);
  game.phase = 'won';
  recordMission(p, 'rush', 0);
  expect(award(p, game).map((a) => a.id)).toEqual(['mission']);
  for (const m of MISSIONS) recordMission(p, m.id, 0);
  expect(award(p, game).map((a) => a.id)).toEqual(['allmissions']);
  for (const m of MISSIONS) recordMission(p, m.id, 2);
  expect(award(p, game).map((a) => a.id)).toEqual(['hardmissions']);
});

// Der automatische Spieler schafft jede Mission in jeder Schwierigkeit in mindestens einem von sechs Anläufen.
describe.each(MISSIONS.map((m) => m.id))('Mission %s ist schaffbar', (id) => {
  test.each(LEVELS)('Schwierigkeit %i', (level) => {
    const won = [0, 1, 2, 3, 4, 5].some((n) => {
      const { game, world } = startMission(id, level);
      game.rng += n * 9973;
      playBot(game, world, 1500, { peace: id === 'truce' });
      return game.phase === 'won';
    });
    expect(won).toBe(true);
  }, 60000);
});

test('Beschwerdestelle: jede Nacht ein anderer Boss, wer einen verpasst, verliert', () => {
  const { game: g, world: w } = startMission('chiefs', 0), def = w.island.def, cycle = def.daySeconds + def.nightSeconds, seen: string[] = [];
  for (let day = 0; day < 3; day++) {
    g.time = day * cycle + def.daySeconds + def.nightSeconds * 0.35; g.spawned = 99; g.player.health = 100;
    for (const e of update(g, w, IDLE, 0.05)) if (e.type === 'boss') seen.push(e.look);
    if (day < 2) { g.crabs = []; g.mission!.found++; }
  }
  expect(seen).toEqual(['beach', 'jungle', 'volcano']);
  toEnd(g, w);
  expect(g.phase).toBe('lost');
  const late = startMission('chiefs', 0);
  late.game.time = def.daySeconds + def.nightSeconds * 0.35;
  update(late.game, late.world, IDLE, 0.05);
  late.game.time = cycle + 1;
  update(late.game, late.world, IDLE, 0.05);
  expect(late.game.cause).toBe('chief');
});
