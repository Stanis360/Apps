import { LAYERS, enemyStats, frontArmorFactor } from '../src/logic/layers';
import { BALANCE } from '../src/logic/balance';

test('Panzer: vorne halber Schaden, hinten voll, Grenze bei 60°', () => {
  expect(frontArmorFactor(0, Math.PI)).toBe(0.5);
  expect(frontArmorFactor(0, 0)).toBe(1);
  expect(frontArmorFactor(0, Math.PI - 1.0)).toBe(0.5);
  expect(frontArmorFactor(0, Math.PI - 1.1)).toBe(1);
  expect(frontArmorFactor(Math.PI / 2, -Math.PI / 2)).toBe(0.5);
  expect(frontArmorFactor(3, 3 + Math.PI + 2 * Math.PI)).toBe(0.5);
});

test('Gegnerwerte je Schicht', () => {
  expect(enemyStats('schwaermer', 1)).toEqual({ hp: BALANCE.schwaermer.hp, speed: BALANCE.schwaermer.speed, contactDps: BALANCE.schwaermer.contactDps, xp: BALANCE.schwaermer.xp });
  const s2 = enemyStats('schwaermer', 2);
  expect(s2.hp).toBe(15);
  expect(s2.contactDps).toBe(7.5);
  expect(s2.xp).toBe(1.5);
  expect(s2.speed).toBe(BALANCE.schwaermer.speed);
  expect(enemyStats('panzerkaefer', 1).hp).toBe(120);
  expect(enemyStats('koenigin', 2).hp).toBe(9000);
});

test('Schicht-Werte laut Konzept', () => {
  expect(LAYERS[1].cave.width).toBe(64);
  expect(LAYERS[1].cave.height).toBe(44);
  expect(LAYERS[2].cave.width).toBe(84);
  expect(LAYERS[2].cave.height).toBe(56);
  expect(LAYERS[1].maxAlive).toBe(300);
  expect(LAYERS[2].maxAlive).toBe(450); // Konzept: 600; gesenkt, weil der Testbrowser bei 600 unter 30 fps fiel
  expect(LAYERS[2].hpMult).toBe(1.5);
  expect(LAYERS[2].dmgMult).toBe(1.5);
  expect(LAYERS[2].xpMult).toBe(1.5);
  expect(LAYERS[1].boss).toBe('boss');
  expect(LAYERS[2].boss).toBe('koenigin');
  expect(LAYERS[1].glowPerVein).toBe(0);
  expect(LAYERS[2].glowPerVein).toBe(2);
  expect(LAYERS[2].cave.pillars).toBeGreaterThan(0);
  expect(LAYERS[1].cave.pillars).toBe(0);
});

import { isBossKind } from '../src/logic/layers';

test('isBossKind: Brutmutter und Königin sind Bosse, sonst niemand', () => {
  expect(isBossKind('boss')).toBe(true);
  expect(isBossKind('koenigin')).toBe(true);
  for (const k of ['schwaermer', 'spucker', 'panzerkaefer', 'splitterflieger'] as const) expect(isBossKind(k)).toBe(false);
});
