import { test, expect } from 'vitest';
import { droneSlot } from '../src/logic/droneOrbit';

test('Drohnen stehen gleichmäßig im Kreis um den Spieler und überlappen nie', () => {
  for (let n = 1; n <= 12; n++) { // bis zur Obergrenze von 12 Drohnen
    for (const t of [0, 1234, 9999]) {
      const s = Array.from({ length: n }, (_, i) => droneSlot(i, n, t));
      const r = Math.hypot(s[0].x, s[0].y);
      expect(r).toBeGreaterThanOrEqual(40);
      for (const p of s) expect(Math.hypot(p.x, p.y)).toBeCloseTo(r, 5);
      for (let a = 0; a < n; a++) for (let b = a + 1; b < n; b++) {
        expect(Math.hypot(s[a].x - s[b].x, s[a].y - s[b].y)).toBeGreaterThanOrEqual(32);
      }
    }
  }
});

test('der Kreis dreht sich langsam mit der Zeit', () => {
  const a = droneSlot(0, 2, 0), b = droneSlot(0, 2, 1000);
  expect(Math.hypot(a.x - b.x, a.y - b.y)).toBeGreaterThan(5);
  expect(Math.hypot(a.x - b.x, a.y - b.y)).toBeLessThan(60);
});
