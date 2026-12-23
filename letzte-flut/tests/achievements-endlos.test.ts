import { expect, test } from 'vitest';
import { award } from '../src/logic/achievements';
import { nextTrip, startTrip } from '../src/logic/endless';
import { loadProfile } from '../src/logic/save';
import { playBot, type Style } from './bot';

/** Die Erfolge im Endlos-Urlaub, vom automatischen Spieler wirklich geholt. Laufen getrennt, weil sie lang sind. */
test.each<[string, Style]>([['nofire', { nofire: true }], ['manynights', {}]])('%s', (id, style) => {
  let done = false;
  for (const i of [1, 4, 8, 6]) {
    if (done) break;
    const p = loadProfile(null);
    let run = startTrip(500 + i * 77, []);
    for (let n = 0; n < 12 && !done; n++) {
      playBot(run.game, run.world, 3000, style);
      done = award(p, run.game).some((a) => a.id === id);
      if (run.game.phase !== 'won') break;
      run = nextTrip(run.game, 900 + i * 31 + n * 7);
    }
  }
  expect(done).toBe(true);
}, 90000);

