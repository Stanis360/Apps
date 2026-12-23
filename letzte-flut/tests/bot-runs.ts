import { newGame } from '../src/logic/state';
import type { ToolId } from '../src/logic/balance';
import { playBot } from './bot';

/** Spielt 8 zufällige Inseln durch und zählt die gelungenen Fluchten. */
export function countEscapes(island: number, tools: ToolId[]): number {
  let escapes = 0;
  for (let i = 0; i < 8; i++) {
    const { game, world } = newGame(island, 1000 + i * 77, [], tools);
    playBot(game, world);
    if (game.phase === 'won') escapes++;
  }
  return escapes;
}
