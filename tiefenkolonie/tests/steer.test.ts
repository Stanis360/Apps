import { segmentClear, steerTarget } from '../src/logic/flowfield';
import { distanceField } from '../src/logic/flowfield';
import { parseCave, TILE } from '../src/logic/cave';

// L-förmiger Gang: Ziel unten rechts, Wandecke bei (2,1)/(2,2)
const m = parseCave([
  '########',
  '#@.#####',
  '#..#####',
  '#.....A#',
  '########',
]);

test('segmentClear berücksichtigt den Körperradius', () => {
  const a = { x: 1.5 * TILE, y: 1.5 * TILE };
  expect(segmentClear(m, a, { x: 1.5 * TILE, y: 3.5 * TILE }, 10)).toBe(true);
  // quer durch die Ecke: nicht frei
  expect(segmentClear(m, { x: 2.7 * TILE, y: 2.5 * TILE }, { x: 4.5 * TILE, y: 3.5 * TILE }, 10)).toBe(false);
});

test('steerTarget führt nie durch die Wandecke', () => {
  const field = distanceField(m, { x: 6, y: 3 });
  // Gegner dicht an der Ecke, rechte Seite des Ganges
  const pos = { x: 2.75 * TILE, y: 2.6 * TILE };
  const t = steerTarget(m, field, pos, 11);
  expect(t).not.toBeNull();
  expect(segmentClear(m, pos, t!, 11)).toBe(true);
});

test('steerTarget schaut auf geraden Strecken voraus', () => {
  const field = distanceField(m, { x: 6, y: 3 });
  const pos = { x: 1.5 * TILE, y: 3.5 * TILE };
  const t = steerTarget(m, field, pos, 11)!;
  expect(t.x).toBeGreaterThan(3 * TILE);
});
