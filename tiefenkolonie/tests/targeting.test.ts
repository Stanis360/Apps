import { nearest } from '../src/logic/targeting';

test('nächstes Ziel in Reichweite', () => {
  const list = [{ x: 100, y: 0 }, { x: 50, y: 0 }, { x: 500, y: 0 }];
  expect(nearest({ x: 0, y: 0 }, list, 300)).toEqual({ x: 50, y: 0 });
  expect(nearest({ x: 0, y: 0 }, list, 10)).toBeNull();
  expect(nearest({ x: 0, y: 0 }, [], 300)).toBeNull();
});
