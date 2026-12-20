import { xpForLevel, XpTracker } from '../src/logic/xp';

test('xpForLevel', () => {
  expect(xpForLevel(1)).toBe(5);
  expect(xpForLevel(3)).toBe(13);
});

test('Level-up mit Restpunkten', () => {
  const t = new XpTracker();
  expect(t.add(4)).toBe(0);
  expect(t.add(1)).toBe(1);
  expect(t.level).toBe(2);
  expect(t.xp).toBe(0);
});

test('mehrere Level auf einmal gehen nicht verloren', () => {
  const t = new XpTracker();
  expect(t.add(5 + 9 + 13 + 2)).toBe(3);
  expect(t.level).toBe(4);
  expect(t.xp).toBe(2);
});
