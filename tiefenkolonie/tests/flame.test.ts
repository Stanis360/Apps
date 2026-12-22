import { burnDps, flameDps, flameHalf, flameRange, Heat, inCone, sparkRange, turnTo, ventDamage } from '../src/logic/flame';
import { classUnlockedBy, emptyPrestige, isClassUnlocked } from '../src/logic/prestige';
import { applySkills } from '../src/logic/skills';
import { baseStats, CLASSES } from '../src/logic/stats';
import { applyUpgrade, type UpgradeId } from '../src/logic/upgrades';

const base = () => baseStats('brenner');
const withCards = (id: UpgradeId, n: number) => { let s = base(); for (let i = 0; i < n; i++) s = applyUpgrade(s, id); return s; };
const fireUntilJam = (s = base()) => { const h = new Heat(); let t = 0; while (!h.update(0.01, true, s) && t < 60) t += 0.01; return { h, t }; };

test('nur der Brenner hat den Flammenwerfer: 110 Leben, 20 + 6 Schaden pro Sekunde, 130 weit', () => {
  expect(CLASSES.filter((c) => baseStats(c).flame)).toEqual(['brenner']);
  const s = base();
  expect([s.maxHp, flameDps(s, 1), burnDps(s, 1), flameRange(s)]).toEqual([110, 20, 6, 130]);
});

test('Waffenschaden, Feuerrate und Schmiede stärken die Flamme', () => {
  expect(flameDps(withCards('schaden', 1), 1)).toBeCloseTo(24);
  expect(flameDps(withCards('feuerrate', 1), 1)).toBeCloseTo(23);
  expect(flameDps(base(), 1.5)).toBeCloseTo(30);
  expect(burnDps(withCards('schaden', 1), 1)).toBeCloseTo(7.2);
});

test('Kegel: vorne ja, seitlich, hinten und zu weit nein, ganz nah immer', () => {
  const at = (x: number, y: number) => inCone({ x: 0, y: 0 }, 0, 130, 0.4, { x, y }, 10);
  expect([at(100, 0), at(100, 40), at(135, 0)]).toEqual([true, true, true]);
  expect([at(100, 80), at(-100, 0), at(145, 0)]).toEqual([false, false, false]);
  expect(at(-15, 0)).toBe(true);
});

test('Drehweg geht über die Naht bei 180 Grad', () => {
  expect(turnTo(3, -3)).toBeCloseTo(2 * Math.PI - 6);
});

test('überhitzt nach 5 s, fällt 1,5 s aus und ist dann kalt', () => {
  const { h, t } = fireUntilJam();
  expect(t).toBeCloseTo(5, 1);
  expect([h.jammed, h.canVent, h.vent()]).toEqual([true, false, 0]);
  h.update(1.4, true, base());
  expect(h.jammed).toBe(true);
  h.update(0.11, true, base());
  expect([h.jammed, h.value]).toEqual([false, 0]);
});

test('kühlt ohne Ziel in 2 s ab', () => {
  const h = new Heat();
  h.value = 0.9;
  h.update(1, false, base());
  expect(h.value).toBeCloseTo(0.4);
  h.update(1, false, base());
  expect(h.value).toBe(0);
});

test('Hitzestoß ab 30 %, Schaden nach Hitze, danach kalt', () => {
  const h = new Heat();
  h.value = 0.29;
  expect(h.vent()).toBe(0);
  h.value = 0.5;
  expect(h.vent()).toBe(0.5);
  expect(h.value).toBe(0);
  expect(ventDamage(base(), 1, 1)).toBe(60);
  expect(ventDamage(withCards('druckventil', 2), 1, 0.5)).toBeCloseTo(55);
});

test('Karten: Brandsatz, Lange Düse, Funkenflug, Kühlrippen', () => {
  expect(burnDps(withCards('brandsatz', 2), 1)).toBe(12);
  expect(flameRange(withCards('langeDuese', 3))).toBeCloseTo(188.5);
  expect([sparkRange(base()), sparkRange(withCards('funkenflug', 2))]).toEqual([0, 90]);
  expect(fireUntilJam(withCards('kuehlrippen', 3)).t).toBeCloseTo(5 / 0.55, 1);
});

test('Skillbaum', () => {
  const s = applySkills(base(), 'brenner', ['schutzanzug', 'zunder', 'schnellkuehlung', 'breiteDuese', 'rueckstoss', 'verbrannteErde']);
  expect([s.maxHp, s.burnSec, s.jamSec, s.ventPush, s.burnSlow]).toEqual([130, 4.5, 0.8, true, 0.15]);
  expect(flameHalf(s) / flameHalf(base())).toBeCloseTo(4 / 3);
});

test('Freischaltung mit der zweiten Neugründung', () => {
  const p = emptyPrestige();
  expect(isClassUnlocked({ ...p, founded: 1 }, 'brenner')).toBe(false);
  expect(isClassUnlocked({ ...p, founded: 2 }, 'brenner')).toBe(true);
  expect([classUnlockedBy(1), classUnlockedBy(2), classUnlockedBy(3)]).toEqual(['zaehmer', 'brenner', undefined]);
});
