import { rollChoices, applyUpgrade, UPGRADES, type UpgradeId } from '../src/logic/upgrades';
import { baseStats } from '../src/logic/stats';
import { createRng } from '../src/logic/rng';

test('drei verschiedene Auswahlen', () => {
  const rng = createRng(5);
  for (let i = 0; i < 100; i++) {
    const c = rollChoices(rng, {});
    expect(c.length).toBe(3);
    expect(new Set(c).size).toBe(3);
  }
});

test('ausgereizte Upgrades kommen nicht mehr', () => {
  const rng = createRng(9);
  const owned = { kreiselLaser: 3, drohne: 2, geschuetzMehr: 2 };
  for (let i = 0; i < 200; i++) {
    const c = rollChoices(rng, owned);
    expect(c).not.toContain('kreiselLaser');
    expect(c).not.toContain('drohne');
    expect(c).not.toContain('geschuetzMehr');
  }
});

test('weniger Auswahl, wenn kaum etwas übrig ist', () => {
  const ids = Object.keys(UPGRADES) as UpgradeId[];
  const owned: Partial<Record<UpgradeId, number>> = {};
  for (const id of ids.slice(2)) owned[id] = UPGRADES[id].maxStacks;
  const c = rollChoices(createRng(1), owned);
  expect(c.length).toBe(2);
  expect(rollChoices(createRng(1), { ...owned, [ids[0]]: 99, [ids[1]]: 99 })).toEqual([]);
});

test('applyUpgrade verändert nur die Kopie', () => {
  const base = baseStats('ingenieur');
  const s = applyUpgrade(base, 'geschuetzMehr');
  expect(s.turretMax).toBe(4);
  expect(base.turretMax).toBe(3);
  expect(applyUpgrade(base, 'schaden').damageMult).toBeCloseTo(base.damageMult + 0.2);
  expect(applyUpgrade(base, 'feuerrate').fireRateMult).toBeCloseTo(1.15);
  expect(applyUpgrade(base, 'tempo').speed).toBe(220);
  expect(applyUpgrade(base, 'leben').maxHp).toBe(120);
  expect(applyUpgrade(base, 'magnet').pickupRadius).toBe(90);
  expect(applyUpgrade(base, 'kreiselLaser').orbitLasers).toBe(1);
  expect(applyUpgrade(base, 'drohne').drones).toBe(1);
  expect(applyUpgrade(base, 'geschuetzSchaden').turretDamageMult).toBeCloseTo(1.25);
  expect(applyUpgrade(base, 'granateSchaden').grenadeDamageMult).toBeCloseTo(1.25);
  expect(applyUpgrade(base, 'granateTempo').grenadeRateMult).toBeCloseTo(1.15);
});
