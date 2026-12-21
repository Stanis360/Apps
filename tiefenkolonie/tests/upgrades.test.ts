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

import { upgradePool, CLASS_BONUS, shotsPerVolley, droneCount, grenadesPerThrow, LIMITS } from '../src/logic/upgrades';
import { CLASSES } from '../src/logic/stats';

test('jede Klasse hat genau ihre zwei Klassen-Boni', () => {
  for (const c of CLASSES) {
    const pool = upgradePool(c);
    for (const other of CLASSES) {
      for (const id of CLASS_BONUS[other]) expect(pool.includes(id)).toBe(other === c);
    }
    expect(CLASS_BONUS[c].length).toBe(2);
  }
  const tank = upgradePool('tank');
  for (const id of ['geschuetzMehr', 'geschuetzSchaden', 'granateSchaden', 'granateTempo', 'ueberladung', 'splittergranate']) {
    expect(tank).not.toContain(id);
  }
});

test('Klassen-Boni haben keine Obergrenze und kommen auch nach 50 Stapeln', () => {
  const rng = createRng(3);
  for (const c of CLASSES) {
    for (const id of CLASS_BONUS[c]) expect(UPGRADES[id].maxStacks).toBe(Infinity);
    const owned: Partial<Record<UpgradeId, number>> = {};
    for (const id of CLASS_BONUS[c]) owned[id] = 50;
    const seen = new Set<UpgradeId>();
    for (let i = 0; i < 300; i++) rollChoices(rng, owned, 3, c).forEach((id) => seen.add(id));
    for (const id of CLASS_BONUS[c]) expect(seen.has(id)).toBe(true);
  }
});

test('Werte der Klassen-Boni', () => {
  const s = baseStats('soldat');
  expect(applyUpgrade(s, 'durchschlag').pierce).toBe(1);
  expect(applyUpgrade(s, 'kugelhagel').multishot).toBe(1);
  expect(applyUpgrade(s, 'schwarm').drones).toBe(1);
  expect(applyUpgrade(s, 'ueberladung').turretFireRateMult).toBeCloseTo(1.2);
  expect(applyUpgrade(s, 'splittergranate').grenadeCount).toBe(2);
  expect(applyUpgrade(s, 'sprengmeister').grenadeRadiusMult).toBeCloseTo(1.15);
  expect(applyUpgrade(s, 'dornenpanzer').thorns).toBe(6);
  const t = baseStats('tank');
  const k = applyUpgrade(t, 'koloss');
  expect(k.maxHp).toBe(t.maxHp + 25);
  expect(k.armor).toBeCloseTo(t.armor + 0.03);
  let many = t;
  for (let i = 0; i < 40; i++) many = applyUpgrade(many, 'koloss');
  expect(many.armor).toBe(0.75);
});

test('Obergrenzen für Kugeln, Drohnen und Granaten', () => {
  const s = { ...baseStats('soldat'), multishot: 100, drones: 100, grenadeCount: 100 };
  expect(shotsPerVolley(s)).toBe(LIMITS.shots);
  expect(droneCount(s)).toBe(LIMITS.drones);
  expect(grenadesPerThrow(s)).toBe(LIMITS.grenades);
  expect(LIMITS.shots).toBe(15);
  expect(LIMITS.drones).toBe(12);
  expect(shotsPerVolley(baseStats('soldat'))).toBe(1);
});
