import { canPlaceTurret } from '../src/logic/turrets';
import { parseCave } from '../src/logic/cave';

const m = parseCave(['#######', '#@...A#', '#.....#', '#######']);

test('Geschütz-Regeln', () => {
  expect(canPlaceTurret(m, { x: 0, y: 0 }, [], 3)).toBe('wand');
  expect(canPlaceTurret(m, { x: 2, y: 2 }, [{ x: 1, y: 1 }, { x: 2, y: 1 }, { x: 3, y: 1 }], 3)).toBe('limit');
  expect(canPlaceTurret(m, { x: 2, y: 1 }, [{ x: 2, y: 1 }], 3)).toBe('belegt');
  expect(canPlaceTurret(m, { x: 3, y: 2 }, [{ x: 2, y: 1 }], 3)).toBe('ok');
});
