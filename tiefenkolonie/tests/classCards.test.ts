import { applyUpgrade, CLASS_BONUS, CLASS_EXTRA, CLASS_MASTER, isClassCard, isMaster, MASTER_LEVEL, rollChoices, UPGRADES, upgradePool, type UpgradeId } from '../src/logic/upgrades';
import { absorb, baseStats, CLASSES, situationMult } from '../src/logic/stats';
import { createRng } from '../src/logic/rng';
import { Dash } from '../src/logic/dash';

const roll = (seed: number, n: number, ...a: [Partial<Record<UpgradeId, number>>, number, (typeof CLASSES)[number], number]) => {
  const rng = createRng(seed);
  return Array.from({ length: n }, () => rollChoices(rng, a[0], a[1], a[2], baseStats(a[2]), a[3]));
};

test('jede Klasse hat vier weitere Boni und eine Meisterkarte, nur für sich', () => {
  for (const c of CLASSES) {
    expect(CLASS_EXTRA[c].length).toBe(4);
    expect(UPGRADES[CLASS_MASTER[c]].maxStacks).toBe(1);
    for (const id of [...CLASS_EXTRA[c], CLASS_MASTER[c]]) {
      for (const o of CLASSES) expect(upgradePool(o).includes(id)).toBe(o === c);
    }
  }
});

test('immer mindestens eine Klassen-Karte, keine doppelt, auch bei vier Karten', () => {
  for (const c of CLASSES) for (const n of [3, 4]) for (const r of roll(7, 300, {}, n, c, 3)) {
    expect(new Set(r).size).toBe(n);
    expect(r.some(isClassCard)).toBe(true);
  }
});

test('Meisterkarte: vor Level 8 nie, auf Level 8 sicher, danach manchmal, einmal genommen nie wieder', () => {
  for (const c of CLASSES) {
    const m = CLASS_MASTER[c];
    expect(roll(1, 300, {}, 3, c, MASTER_LEVEL - 1).flat().some(isMaster)).toBe(false);
    expect(roll(2, 100, {}, 3, c, MASTER_LEVEL).every((r) => r.includes(m))).toBe(true);
    const later = roll(3, 300, {}, 3, c, MASTER_LEVEL + 1).filter((r) => r.includes(m)).length;
    expect(later).toBeGreaterThan(0);
    expect(later).toBeLessThan(300);
    expect(roll(4, 300, { [m]: 1 }, 3, c, MASTER_LEVEL).flat()).not.toContain(m);
  }
});

test('die sichere Karte liegt auf jedem Platz', () => {
  const at = new Set(roll(5, 100, {}, 3, 'tank', MASTER_LEVEL).map((r) => r.indexOf('rammbock')));
  expect(at).toEqual(new Set([0, 1, 2]));
});

test('alle Klassen-Karten kommen auch wirklich vor', () => {
  for (const c of CLASSES) {
    const seen = new Set(roll(6, 600, {}, 3, c, 12).flat());
    for (const id of [...CLASS_BONUS[c], ...CLASS_EXTRA[c], CLASS_MASTER[c]]) expect(seen.has(id)).toBe(true);
  }
});

test('jeder neue Bonus verändert die Werte und stapelt sich', () => {
  for (const c of CLASSES) {
    for (const id of [...CLASS_EXTRA[c], CLASS_MASTER[c]]) {
      const base = baseStats(c), one = applyUpgrade(base, id);
      expect(one).not.toEqual(base);
      if (!isMaster(id)) expect(applyUpgrade(one, id)).not.toEqual(one);
    }
  }
});

test('Erzhunger und Gedränge: Schadensfaktor, Gedränge zählt bis 10 Gegner', () => {
  const s = baseStats('geologe');
  expect(situationMult(s, 9, 9)).toBe(1);
  expect(situationMult(applyUpgrade(s, 'erzhunger'), 4, 0)).toBeCloseTo(1.12);
  const t = applyUpgrade(applyUpgrade(baseStats('tank'), 'gedraenge'), 'gedraenge');
  expect(situationMult(t, 0, 5)).toBeCloseTo(1.2);
  expect(situationMult(t, 0, 50)).toBeCloseTo(1.4);
});

test('Schild fängt zuerst ab, der Rest geht aufs Leben', () => {
  expect(absorb(25, 10)).toEqual({ shield: 15, hp: 0 });
  expect(absorb(25, 40)).toEqual({ shield: 0, hp: 15 });
  expect(absorb(0, 5)).toEqual({ shield: 0, hp: 5 });
});

test('Rammbock kürzt die Abklingzeit, nie unter 0', () => {
  const d = new Dash(6000, 150);
  d.tryStart(1, 0);
  d.reduce(3000);
  expect(d.readyFrac).toBeCloseTo(0.5);
  d.reduce(9000);
  expect(d.ready).toBe(true);
});
