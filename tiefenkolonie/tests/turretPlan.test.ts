import { planTurret } from '../src/logic/turrets';
import { parseCave } from '../src/logic/cave';

const m = parseCave(['#######', '#@...A#', '#.....#', '#######']);

test('freier Platz: setzen', () => {
  expect(planTurret(m, { x: 3, y: 2 }, [{ x: 1, y: 1 }], 3)).toEqual({ action: 'setzen' });
});

test('Limit erreicht: ältestes Geschütz wird ersetzt', () => {
  const placed = [{ x: 1, y: 1 }, { x: 2, y: 1 }, { x: 3, y: 1 }];
  expect(planTurret(m, { x: 2, y: 2 }, placed, 3)).toEqual({ action: 'ersetzen', index: 0 });
});

test('gleiches Feld oder Wand: ablehnen', () => {
  expect(planTurret(m, { x: 2, y: 1 }, [{ x: 2, y: 1 }], 3)).toEqual({ action: 'ablehnen', reason: 'belegt' });
  expect(planTurret(m, { x: 0, y: 0 }, [], 3)).toEqual({ action: 'ablehnen', reason: 'wand' });
});

test('Klasse ohne Geschütze: ablehnen', () => {
  expect(planTurret(m, { x: 2, y: 2 }, [], 0)).toEqual({ action: 'ablehnen', reason: 'keine' });
});
