import { expect, test } from 'vitest';
import { countEscapes } from './bot-runs';

test('ein einfacher automatischer Spieler schafft den Vulkan meistens', () => {
  expect(countEscapes(2, ['axe', 'pick', 'spear'])).toBeGreaterThanOrEqual(5);
}, 120000);
