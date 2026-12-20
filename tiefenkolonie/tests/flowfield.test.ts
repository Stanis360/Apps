import { distanceField, nextStep } from '../src/logic/flowfield';
import { parseCave } from '../src/logic/cave';

// Wand mit Lücke unten: der Weg führt außen herum
const m = parseCave([
  '#######',
  '#@.#..#',
  '#..#.A#',
  '#.....#',
  '#######',
]);

test('Distanzfeld per Breitensuche, Wände -1', () => {
  const f = distanceField(m, { x: 5, y: 1 });
  expect(f[1 * 7 + 5]).toBe(0);
  expect(f[1 * 7 + 3]).toBe(-1);
  expect(f[1 * 7 + 1]).toBe(8);
});

test('nextStep führt um die Wand herum, nicht hindurch', () => {
  const f = distanceField(m, { x: 5, y: 1 });
  const s = nextStep(m, f, { x: 2, y: 1 });
  expect(s).not.toBeNull();
  expect(f[s!.y * 7 + s!.x]).toBeLessThan(f[1 * 7 + 2]);
  expect(s!.x === 3 && s!.y === 1).toBe(false);
});

test('nextStep am Ziel oder in der Wand gibt null', () => {
  const f = distanceField(m, { x: 5, y: 1 });
  expect(nextStep(m, f, { x: 5, y: 1 })).toBeNull();
  expect(nextStep(m, f, { x: 0, y: 0 })).toBeNull();
});
