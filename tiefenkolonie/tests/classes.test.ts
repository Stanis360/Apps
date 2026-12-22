import { baseStats, CLASSES } from '../src/logic/stats';
import { rollChoices, upgradePool } from '../src/logic/upgrades';
import { createRng } from '../src/logic/rng';

test('Soldat: keine Geschütze, schießt 25 % schneller', () => {
  const s = baseStats('soldat');
  expect(s.turretMax).toBe(0);
  expect(s.fireRateMult).toBeCloseTo(1.25);
  expect(s.damageMult).toBe(1);
});

test('Ingenieur: 3 Geschütze, 25 % weniger Waffenschaden', () => {
  const s = baseStats('ingenieur');
  expect(s.turretMax).toBe(3);
  expect(s.damageMult).toBeCloseTo(0.75);
  expect(s.fireRateMult).toBe(1);
});

test('es gibt Soldat, Ingenieur, Geologe, Tank, Käferzähmer, Brenner und Blitzwerfer', () => {
  expect(CLASSES).toEqual(['soldat', 'ingenieur', 'geologe', 'tank', 'zaehmer', 'brenner', 'blitzwerfer']);
});

test('Geologe: schneller abbauen, mehr Erz, Granaten, schwächere Waffe, keine Geschütze', () => {
  const s = baseStats('geologe');
  expect(s.turretMax).toBe(0);
  expect(s.damageMult).toBeCloseTo(0.8);
  expect(s.mineSpeedMult).toBe(2);
  expect(s.oreYieldMult).toBeCloseTo(1.6);
  expect(s.grenades).toBe(true);
  expect(baseStats('soldat').grenades).toBe(false);
  expect(baseStats('soldat').mineSpeedMult).toBe(1);
});

test('Granaten-Upgrades nur für den Geologen', () => {
  expect(upgradePool('geologe')).toContain('granateSchaden');
  expect(upgradePool('geologe')).toContain('granateTempo');
  expect(upgradePool('geologe')).not.toContain('geschuetzMehr');
  expect(upgradePool('soldat')).not.toContain('granateSchaden');
  expect(upgradePool('ingenieur')).not.toContain('granateTempo');
});

test('Geschütz-Upgrades nur für den Ingenieur', () => {
  expect(upgradePool('soldat')).not.toContain('geschuetzMehr');
  expect(upgradePool('soldat')).not.toContain('geschuetzSchaden');
  expect(upgradePool('ingenieur')).toContain('geschuetzMehr');
  const rng = createRng(4);
  for (let i = 0; i < 300; i++) {
    const c = rollChoices(rng, {}, 3, 'soldat');
    expect(c).not.toContain('geschuetzMehr');
    expect(c).not.toContain('geschuetzSchaden');
  }
});

import { weaponDamageMult, damageTaken } from '../src/logic/stats';

test('Tank: 180 Leben, 30 % Rüstung, langsamer, keine Geschütze oder Granaten', () => {
  const s = baseStats('tank');
  expect(s.maxHp).toBe(180);
  expect(s.armor).toBeCloseTo(0.3);
  expect(s.speed).toBe(175);
  expect(s.damageMult).toBeCloseTo(0.9);
  expect(s.turretMax).toBe(0);
  expect(s.grenades).toBe(false);
  expect(s.mightPerHp).toBe(true);
});

test('andere Klassen: 100 Leben, keine Rüstung, keine Wucht', () => {
  for (const c of ['soldat', 'ingenieur', 'geologe'] as const) {
    const s = baseStats(c);
    expect(s.maxHp).toBe(100);
    expect(s.armor).toBe(0);
    expect(s.speed).toBe(200);
    expect(s.mightPerHp).toBe(false);
    expect(weaponDamageMult(s)).toBeCloseTo(s.damageMult);
  }
});

test('Wucht: +1 % Schaden je 5 Leben über 100', () => {
  const s = baseStats('tank');
  expect(weaponDamageMult(s)).toBeCloseTo(0.9 * 1.16);
  expect(weaponDamageMult({ ...s, maxHp: 280 })).toBeCloseTo(0.9 * 1.36);
  expect(weaponDamageMult({ ...s, maxHp: 90 })).toBeCloseTo(0.9);
});

test('Rüstung verringert Schaden, höchstens 75 %', () => {
  const s = baseStats('tank');
  expect(damageTaken(s, 10, 1)).toBeCloseTo(7);
  expect(damageTaken({ ...s, armor: 0.9 }, 10, 1)).toBeCloseTo(2.5);
  expect(damageTaken(baseStats('soldat'), 10, 1)).toBeCloseTo(10);
});

test('Unbeugsam: unter 30 % Leben +20 % Rüstung', () => {
  const s = { ...baseStats('tank'), lowHpArmor: 0.2 };
  expect(damageTaken(s, 10, 0.5)).toBeCloseTo(7);
  expect(damageTaken(s, 10, 0.29)).toBeCloseTo(5);
});

test('neue Werte starten neutral', () => {
  const s = baseStats('soldat');
  expect([s.pierce, s.multishot, s.thorns, s.grenadeCount, s.turretRegen, s.dashKnock, s.adrenaline, s.lowHpArmor]).toEqual([0, 0, 0, 1, 0, 0, 0, 0]);
  expect([s.thornsMult, s.grenadeRadiusMult, s.grenadeRangeMult, s.turretFireRateMult, s.turretHpMult, s.dashCooldownMult]).toEqual([1, 1, 1, 1, 1, 1]);
  expect(s.oreXp).toBe(false);
});
