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

test('es gibt genau Soldat und Ingenieur', () => {
  expect(CLASSES).toEqual(['soldat', 'ingenieur']);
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
