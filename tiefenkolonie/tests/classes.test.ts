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

test('es gibt Soldat, Ingenieur und Geologe', () => {
  expect(CLASSES).toEqual(['soldat', 'ingenieur', 'geologe']);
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
