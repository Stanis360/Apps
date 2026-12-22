import { expect, test } from 'vitest';
import { newGame } from '../src/logic/state';
import { playBot } from './bot';

test('ein einfacher automatischer Spieler schafft die meisten Inseln', () => {
  const runs = Array.from({ length: 8 }, (_, i) => {
    const { game, world } = newGame(0, 1000 + i * 77);
    const r = playBot(game, world);
    return { phase: game.phase, cause: game.cause, time: Math.round(game.time), kills: game.kills, ...r };
  });
  if (import.meta.env.VITE_ZEIGEN) console.table(runs);
  expect(runs.filter((r) => r.phase === 'won').length).toBeGreaterThanOrEqual(5);
}, 120000);
