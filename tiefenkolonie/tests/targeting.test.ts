import { nearest, withinRadius } from '../src/logic/targeting';

test('nächstes Ziel in Reichweite', () => {
  const list = [{ x: 100, y: 0 }, { x: 50, y: 0 }, { x: 500, y: 0 }];
  expect(nearest({ x: 0, y: 0 }, list, 300)).toEqual({ x: 50, y: 0 });
  expect(nearest({ x: 0, y: 0 }, list, 10)).toBeNull();
  expect(nearest({ x: 0, y: 0 }, [], 300)).toBeNull();
});

test('Explosion trifft alle im Radius (mit Körpergröße)', () => {
  const list = [{ x: 50, y: 0, r: 10 }, { x: 85, y: 0, r: 10 }, { x: 200, y: 0, r: 10 }];
  expect(withinRadius({ x: 0, y: 0 }, list, 75)).toEqual([list[0], list[1]]);
});
