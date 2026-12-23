import { expect, test } from 'vitest';
import { countEscapes } from './bot-runs';

test('ein einfacher automatischer Spieler schafft den Strand meistens', () => {
  expect(countEscapes(0, [])).toBeGreaterThanOrEqual(5);
}, 120000);
