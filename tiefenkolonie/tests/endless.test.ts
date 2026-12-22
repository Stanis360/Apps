import { depthBosses, depthMult, emptyRecords, ENDLESS_KEY, isEndlessUnlocked, loadRecords, rageLevel, rageMult, recordDepth, writeRecords } from '../src/logic/endless';
import { enemyStats } from '../src/logic/layers';
import { createRng } from '../src/logic/rng';
import { emptyProgress } from '../src/logic/skills';
import { Spawner } from '../src/logic/spawner';
import { FactoryHost } from '../src/logic/factoryHost';
import { createBaseMap } from '../src/logic/baseMap';

function mem(init: Record<string, string> = {}): Storage {
  const m = new Map(Object.entries(init));
  return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) } as unknown as Storage;
}

test('Tiefe 0 ändert nichts, danach wird malgenommen', () => {
  expect(depthMult(0)).toEqual({ hp: 1, dmg: 1 });
  expect(depthMult(2).hp).toBeCloseTo(2.25);
  expect(depthMult(2).dmg).toBeCloseTo(1.44);
});

test('Tiefe kommt auf Schicht und Gefahr obendrauf', () => {
  const a = enemyStats('spucker', 2, 2), b = enemyStats('spucker', 2, 2, 3);
  expect(b.hp / a.hp).toBeCloseTo(1.5 ** 3);
  expect(b.contactDps / a.contactDps).toBeCloseTo(1.2 ** 3);
  expect(b.xp).toBe(a.xp);
});

test('ab Tiefe 5 zwei Bosse, der eigene zuerst', () => {
  expect(depthBosses(1, 4)).toEqual(['boss']);
  expect(depthBosses(1, 5)).toEqual(['boss', 'koenigin']);
  expect(depthBosses(2, 9)).toEqual(['koenigin', 'boss']);
});

test('Boss wird ab 1 Minute alle 20 s wütender, aber nie im normalen Einsatz', () => {
  expect([59.9, 60, 79.9, 80, 180].map((s) => rageLevel(s, 1))).toEqual([0, 1, 1, 2, 7]);
  expect(rageLevel(600, 0)).toBe(0);
  expect(rageMult(0)).toEqual({ dmg: 1, speed: 1 });
  expect(rageMult(2).dmg).toBeCloseTo(1.96);
  expect(rageMult(20).speed).toBe(1.6);
});

test('frei erst nach der Kristallkönigin', () => {
  const p = emptyProgress();
  p.bossesBeaten = [1];
  expect(isEndlessUnlocked(p)).toBe(false);
  p.bossesBeaten.push(2);
  expect(isEndlessUnlocked(p)).toBe(true);
});

test('Wellen einer Tiefe starten wie zur Mitte und enden mit beiden Bossen, genau einmal', () => {
  const s = new Spawner(createRng(1), 180, 1, 0.5, ['boss', 'koenigin']);
  expect(s.update(1100, 0, 0)).toHaveLength(6); // waveAt(0,5): alle 1,1 s 6 Gegner
  expect(s.update(16, 179.9, 0)).not.toContain('boss');
  const end = s.update(16, 180, 300);
  expect(end).toEqual(['boss', 'koenigin']);
  expect(s.update(16, 181, 300)).toEqual([]);
});

test('Rekorde: nur tiefer zählt, je Klasse und Schicht getrennt', () => {
  const r = emptyRecords();
  expect(recordDepth(r, 'tank', 2, 3)).toBe(true);
  expect(recordDepth(r, 'tank', 2, 3)).toBe(false);
  expect(recordDepth(r, 'tank', 2, 2)).toBe(false);
  expect(r.tank).toEqual({ 1: 0, 2: 3, 3: 0, 4: 0, 5: 0 });
  expect(r.soldat[2]).toBe(0);
});

test('Rekorde laden, Kaputtes wird 0', () => {
  const s = mem();
  const r = emptyRecords();
  r.geologe[1] = 7;
  writeRecords(s, r);
  expect(loadRecords(s)).toEqual(r);
  expect(loadRecords(mem({ [ENDLESS_KEY]: '{kaputt' }))).toEqual(emptyRecords());
  expect(loadRecords(mem({ [ENDLESS_KEY]: '{"tank":{"1":-2,"2":"x"},"soldat":{"1":4}}' })).soldat[1]).toBe(4);
  expect(loadRecords(mem({ [ENDLESS_KEY]: '{"tank":{"1":-2,"2":"x"}}' })).tank).toEqual({ 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 });
  expect(loadRecords(null)).toEqual(emptyRecords());
});

test('Besiegter Boss und Rekord werden sofort gespeichert, Zurücksetzen löscht sie', () => {
  const s = mem(), map = createBaseMap();
  const h = new FactoryHost(map, s);
  h.beatBoss(2);
  expect(h.recordDepth('soldat', 1, 4)).toBe(true);
  const again = new FactoryHost(map, s);
  expect(again.prestige.queenBeaten).toBe(true);
  expect(again.progress.bossesBeaten).toEqual([2]);
  expect(again.records.soldat[1]).toBe(4);
  again.reset();
  expect(new FactoryHost(map, s).records).toEqual(emptyRecords());
});
