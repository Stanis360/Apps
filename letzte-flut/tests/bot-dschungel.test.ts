import { expect, test } from 'vitest';
import { countEscapes } from './bot-runs';

test('ein einfacher automatischer Spieler schafft den Dschungel meistens', () => {
  expect(countEscapes(1, ['axe', 'pick', 'spear'])).toBeGreaterThanOrEqual(5);
}, 120000);
