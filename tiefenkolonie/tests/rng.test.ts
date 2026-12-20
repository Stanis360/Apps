import { createRng, pick } from '../src/logic/rng';
import { isFastMode, runLengthSec } from '../src/logic/balance';

test('gleicher Seed, gleiche Folge', () => {
  const a = createRng(42), b = createRng(42);
  expect([a(), a(), a()]).toEqual([b(), b(), b()]);
});

test('Werte liegen in [0,1)', () => {
  const r = createRng(1);
  for (let i = 0; i < 1000; i++) {
    const v = r();
    expect(v).toBeGreaterThanOrEqual(0);
    expect(v).toBeLessThan(1);
  }
});

test('pick liefert ein Element der Liste', () => {
  const r = createRng(3);
  for (let i = 0; i < 50; i++) expect(['a', 'b', 'c']).toContain(pick(r, ['a', 'b', 'c']));
});

test('Lauflänge', () => {
  expect(runLengthSec(false)).toBe(600);
  expect(runLengthSec(true)).toBe(60);
  expect(isFastMode('?schnell=1')).toBe(true);
  expect(isFastMode('?test=1&schnell=1')).toBe(true);
  expect(isFastMode('')).toBe(false);
});
