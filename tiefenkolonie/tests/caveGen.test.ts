import { generateCave, fallbackCave, checkCave, parseSeed, type CaveGenParams } from '../src/logic/caveGen';
import { allFloorConnected, floorDistance, isFloor, parseCave, type CaveMap } from '../src/logic/cave';

import { LAYERS } from '../src/logic/layers';

const L1: CaveGenParams = LAYERS[1].cave;
const L2: CaveGenParams = LAYERS[2].cave;

test('500 Seeds Schicht 1 und 2 erfüllen alle Regeln', () => {
  for (const p of [L1, L2]) {
    for (let s = 0; s < 500; s++) {
      const m = generateCave(p, s);
      expect(m.width).toBe(p.width);
      expect(m.height).toBe(p.height);
      const bad = checkCave(m, p);
      if (bad) throw new Error(`Seed ${s} (${p.width}×${p.height}) verletzt '${bad}'`);
    }
  }
}, 30000); // 1000 Höhlen brauchen auf langsamen Rechnern mehr als die üblichen 5 s

test('gleicher Seed, gleiche Höhle', () => {
  expect(JSON.stringify(generateCave(L2, 123))).toBe(JSON.stringify(generateCave(L2, 123)));
});

test('anderer Seed, andere Höhle', () => {
  expect(JSON.stringify(generateCave(L1, 1))).not.toBe(JSON.stringify(generateCave(L1, 2)));
});

test('Ersatzhöhle bei unmöglichen Werten', () => {
  const p = { ...L1, fill: 0.99 };
  expect(checkCave(generateCave(p, 0), p)).toBeNull();
  expect(checkCave(fallbackCave(L2), L2)).toBeNull();
});

const freePillar = (m: CaveMap): boolean => {
  const floorRing = (x0: number, y0: number, s: number) => {
    for (let y = y0 - 1; y <= y0 + s; y++) for (let x = x0 - 1; x <= x0 + s; x++) {
      const inside = x >= x0 && x < x0 + s && y >= y0 && y < y0 + s;
      if (inside ? isFloor(m, x, y) : !isFloor(m, x, y)) return false;
    }
    return true;
  };
  for (let y = 1; y < m.height - 1; y++) for (let x = 1; x < m.width - 1; x++) {
    if (floorRing(x, y, 1) || floorRing(x, y, 2)) return true;
  }
  return false;
};

test('Schicht 2 hat Säulen', () => {
  let n = 0;
  for (let s = 0; s < 100; s++) if (freePillar(generateCave(L2, s))) n++;
  expect(n).toBeGreaterThanOrEqual(90);
});

test('parseSeed', () => {
  expect(parseSeed('?seed=42')).toBe(42);
  expect(parseSeed('?test=1&seed=7')).toBe(7);
  for (const s of ['?seed=abc', '?seed=-5', '?seed=1.5', '', '?seed=']) expect(parseSeed(s)).toBeNull();
});

test('floorDistance und allFloorConnected ab beliebigem Feld', () => {
  const m = parseCave(['######', '#@..A#', '#.##.#', '######']);
  const d = floorDistance(m, { x: 1, y: 1 });
  expect(d[1 * m.width + 4]).toBe(3);
  expect(d[0]).toBe(-1);
  expect(allFloorConnected(m, { x: 4, y: 2 })).toBe(true);
  const cut = parseCave(['#####', '#@#A#', '#####']);
  expect(allFloorConnected(cut, { x: 3, y: 1 })).toBe(false);
});

test('Startadern liegen nicht direkt am Aufzug (Abstand ≥ 2 Felder)', () => {
  for (const L of [L1, L2]) {
    for (let seed = 1; seed <= 300; seed++) {
      const m = generateCave(L, seed);
      for (const v of m.oreVeins) expect(Math.max(Math.abs(v.x - m.elevator.x), Math.abs(v.y - m.elevator.y))).toBeGreaterThanOrEqual(2);
    }
    const f = fallbackCave(L);
    for (const v of f.oreVeins) expect(Math.max(Math.abs(v.x - f.elevator.x), Math.abs(v.y - f.elevator.y))).toBeGreaterThanOrEqual(2);
  }
});
