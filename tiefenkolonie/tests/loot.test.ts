import { MiningProgress, ExtractProgress, lootAfterDeath, lootAfterExtract } from '../src/logic/loot';

test('Erzabbau nur im Stillstand, Bewegung setzt zurück', () => {
  const p = new MiningProgress();
  expect(p.update(1.5, false, true)).toBe(false);
  expect(p.update(0.1, true, true)).toBe(false);
  expect(p.update(1.5, false, true)).toBe(false);
  expect(p.update(0.5, false, true)).toBe(true);
  expect(p.update(5, false, true)).toBe(false);
});

test('Erzabbau außerhalb der Reichweite zählt nicht', () => {
  const p = new MiningProgress();
  expect(p.update(5, false, false)).toBe(false);
  expect(p.ratio()).toBe(0);
});

test('Aufzug: 3 s stehen, Verlassen setzt zurück', () => {
  const a = new ExtractProgress();
  expect(a.update(3, true)).toBe(true);
  const b = new ExtractProgress();
  expect(b.update(2, true)).toBe(false);
  expect(b.update(0.1, false)).toBe(false);
  expect(b.update(2, true)).toBe(false);
});

test('Beute', () => {
  expect(lootAfterDeath(25)).toBe(12);
  expect(lootAfterDeath(0)).toBe(0);
  expect(lootAfterExtract(25)).toBe(25);
});

test('Erzabbau mit eigener Dauer (Geologe: halbe Zeit)', () => {
  const p = new MiningProgress(1);
  expect(p.update(0.9, false, true)).toBe(false);
  expect(p.update(0.1, false, true)).toBe(true);
});
