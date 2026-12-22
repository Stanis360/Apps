import { OreRespawner } from '../src/logic/loot';
import { BALANCE } from '../src/logic/balance';

test('neue Erzader nach Ablauf der Zeit, höchstens maxVeins', () => {
  const r = new OreRespawner();
  const every = BALANCE.ore.respawnSeconds;
  expect(r.update(every - 1, 3)).toBe(false);
  expect(r.update(1.01, 3)).toBe(true);
  expect(r.update(every / 2, 3)).toBe(false);
  // volle Höhle: kein Nachwachsen, Zeit läuft nicht weiter auf
  const full = new OreRespawner();
  expect(full.update(every * 3, BALANCE.ore.maxVeins)).toBe(false);
  expect(full.update(0.1, BALANCE.ore.maxVeins - 1)).toBe(false);
});
