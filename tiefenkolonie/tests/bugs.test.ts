import { bugCap, bugDps, bugMaxHp, EggCounter, guardShare, killsPerEgg } from '../src/logic/bugs';
import { applySkills, startUpgrades } from '../src/logic/skills';
import { baseStats, CLASSES } from '../src/logic/stats';
import { applyUpgrade, isCapped, type UpgradeId } from '../src/logic/upgrades';
import { classUnlockedBy, emptyPrestige, isClassUnlocked } from '../src/logic/prestige';

const base = () => baseStats('zaehmer');
const withCards = (id: UpgradeId, n: number) => { let s = base(); for (let i = 0; i < n; i++) s = applyUpgrade(s, id); return s; };

test('Start: 2 Käfer, 5 Plätze, 30 Leben, 16 Schaden pro Sekunde', () => {
  const s = base();
  expect([s.bugs, bugCap(s), bugMaxHp(s), killsPerEgg(s)]).toEqual([2, 5, 30, 5]);
  expect(bugDps(s, 1, false)).toBeCloseTo(16);
  for (const c of CLASSES) if (c !== 'zaehmer') expect(baseStats(c).bugs).toBe(0);
});

test('Ruf verdoppelt, Waffenschaden und Schmiede zählen auch für Käfer', () => {
  expect(bugDps(base(), 1, true)).toBeCloseTo(32);
  expect(bugDps(base(), 1.5, false)).toBeCloseTo(24);
  const s = withCards('schaden', 1);
  expect(bugDps(s, 1, false)).toBeCloseTo(16 * (1 + s.damageMult - base().damageMult));
  expect(bugDps(s, 1, false)).toBeGreaterThan(16);
});

test('jeder 5. besiegte Gegner legt ein Ei, mit Schneller Brut früher', () => {
  const eggs = (s = base(), n = 10) => { const c = new EggCounter(); return Array.from({ length: n }, () => c.kill(s)); };
  expect(eggs()).toEqual([0, 0, 0, 0, 1, 0, 0, 0, 0, 1]);
  expect(eggs(withCards('schnelleBrut', 3), 4)).toEqual([0, 1, 0, 1]);
});

test('Zwillingsei: jedes 4. Ei bringt zwei Käfer', () => {
  const s = applySkills(base(), 'zaehmer', ['zwillingsei']);
  const c = new EggCounter();
  expect(Array.from({ length: 40 }, () => c.kill(s)).filter(Boolean)).toEqual([1, 1, 1, 2, 1, 1, 1, 2]);
});

test('Großes Rudel endet bei 15 Käfern', () => {
  expect(isCapped('grossesRudel', withCards('grossesRudel', 9))).toBe(false);
  expect(isCapped('grossesRudel', withCards('grossesRudel', 10))).toBe(true);
  expect(bugCap(withCards('grossesRudel', 30))).toBe(15);
});

test('Brutpflege und Zähe Brut stärken die Käfer', () => {
  const s = withCards('brutpflege', 2);
  expect(bugMaxHp(s)).toBeCloseTo(45);
  expect(bugDps(s, 1, false)).toBeCloseTo(24);
  expect(bugMaxHp(applySkills(base(), 'zaehmer', ['zaeheBrut']))).toBeCloseTo(36);
  expect([bugMaxHp(base(), true), bugDps(base(), 1, false, true)]).toEqual([600, 80]);
});

test('Leibwache schützt je Käfer 2 %, höchstens die Hälfte', () => {
  expect(guardShare(withCards('leibwache', 1), 5)).toBeCloseTo(0.1);
  expect(guardShare(withCards('leibwache', 3), 15)).toBe(0.5);
  expect(guardShare(base(), 15)).toBe(0);
});

test('Skillbaum: Startkäfer, Ruf, Nest, Blutsband', () => {
  const s = applySkills(base(), 'zaehmer', ['handaufzucht', 'lauterRuf', 'groesseresNest', 'blutsband']);
  expect(s.bugs).toBe(4);
  expect(10 * s.callCooldownMult).toBeCloseTo(7);
  expect(bugCap(s)).toBe(6);
  expect(s.bloodBond).toBe(0.25);
  expect(startUpgrades('zaehmer', ['groesseresNest'])).toEqual({ grossesRudel: 1 });
});

test('Freischaltung: der Käferzähmer kommt mit der ersten Neugründung', () => {
  const p = emptyPrestige();
  expect(CLASSES.filter((c) => !isClassUnlocked(p, c))).toEqual(['zaehmer']);
  expect(isClassUnlocked({ ...p, founded: 1 }, 'zaehmer')).toBe(true);
  expect(classUnlockedBy(1)).toBe('zaehmer');
  expect(classUnlockedBy(2)).toBeUndefined();
});
