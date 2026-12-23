import { expect, test } from 'vitest';
import { applyBonus, BONUSES, BONUS, buy, priceOf, stampsFor, stepsOf, total, type Bonus } from '../src/logic/bonus';
import { startMission } from '../src/logic/missions';
import { loadProfile, saveProfile } from '../src/logic/save';
import { dashWait, IDLE, update } from '../src/logic/sim';
import { newGame } from '../src/logic/state';

const memory = (start: Record<string, unknown> = {}) => {
  const m = new Map(Object.entries(start).map(([k, v]) => [k, JSON.stringify(v)]));
  return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) };
};
const all = Object.fromEntries(BONUSES.map((id) => [id, stepsOf(id)])) as Bonus;

test('Tauschen kostet Stempel und endet bei der letzten Stufe', () => {
  const p = { stamps: 31, bonus: {} as Bonus };
  expect(buy(p, 'gym')).toBe(true);
  expect(buy(p, 'gym')).toBe(true);
  expect(p).toEqual({ stamps: 1, bonus: { gym: 2 } });
  expect(buy(p, 'gym')).toBe(false);
  p.stamps = 999;
  expect(buy(p, 'gym')).toBe(true);
  expect(priceOf(p.bonus, 'gym')).toBeNull();
  expect(buy(p, 'gym')).toBe(false);
});
test('Das Heft überlebt das Speichern, Unsinn wird gekappt, alte Fluchten zählen nach', () => {
  const s = memory(), p = loadProfile(s);
  expect(p).toMatchObject({ stamps: 0, bonus: {} });
  Object.assign(p, { stamps: 7, bonus: { kevin: 1, shade: 2 } });
  saveProfile(s, p);
  expect(loadProfile(s)).toMatchObject({ stamps: 7, bonus: { kevin: 1, shade: 2 } });
  expect(loadProfile(memory({ 'letzte-flut/profil/1': { escapes: 2, bonus: { kevin: 9, quatsch: 3 } } }))).toMatchObject({ stamps: 24, bonus: { kevin: 1 } });
  expect(loadProfile(memory({ 'letzte-flut/profil/1': { bonus: { quatsch: 3 } } })).bonus).toEqual({});
});
test('Vorteile gelten auf der Insel, aber nicht in Missionen', () => {
  const plain = newGame(0, 42).game, { game, world } = newGame(0, 42);
  applyBonus(game, all);
  expect(dashWait(game)).toBeCloseTo(dashWait(plain) * (1 - 3 * BONUS.siesta));
  expect(game.items).toMatchObject({ wood: 12, stone: 9, fiber: 9 });
  for (let t = 0; t < 2; t += 0.05) update(game, world, IDLE, 0.05);
  expect(game.gull?.tame).toBe(true);
  const m = startMission('light', 0).game, before = { ...m.items };
  applyBonus(m, all);
  expect(m.items).toEqual(before);
  expect(m.bonus).toBeUndefined();
});
test('Stempel gibt es für Nächte, Siege, Aufgaben, Angeln, Boss und Flucht', () => {
  const { game, world } = newGame(0, 42), def = world.island.def;
  expect(stampsFor(game)).toEqual([]);
  Object.assign(game, { time: 2 * (def.daySeconds + def.nightSeconds) + 5, kills: 25, tasksDone: 1, fished: 4, bossBeaten: true, phase: 'won' });
  expect(stampsFor(game)).toEqual([['nights', 4], ['kills', 4], ['tasks', 2], ['fish', 2], ['boss', 6], ['escape', 8]]);
  expect(total(stampsFor(game))).toBe(26);
  expect(stampsFor(startMission('light', 0).game)).toEqual([]);
});
