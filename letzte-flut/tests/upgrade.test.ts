import { expect, test } from 'vitest';
import { demolish, fullHp, interact, place, upgradable, upgrade } from '../src/logic/actions';
import { BUILDS, UPGRADE } from '../src/logic/balance';
import { newGame, type Game, type World } from '../src/logic/state';

/** Flaches, leeres Land um den Spieler. */
function camp(): { g: Game; w: World } {
  const { game: g, world: w } = newGame(0, 5);
  w.island.heights.fill(9);
  g.objects = [];
  Object.assign(g.player, { x: 40.5, y: 40.5 });
  for (const i of Object.keys(g.items) as (keyof typeof g.items)[]) g.items[i] = 30;
  return { g, w };
}

test('V verstärkt das nächste Bauwerk einmal und kostet Material', () => {
  const { g, w } = camp();
  place(g, w, 'palisade', 41, 40);
  const wood = g.items.wood, b = g.buildings[0];
  expect(upgrade(g)[0].type).toBe('stronger');
  expect(b.hp).toBe(UPGRADE.palisade!.hp);
  expect(g.items.wood).toBe(wood - UPGRADE.palisade!.cost.wood!);
  expect(upgradable(g)).toBeNull();
  expect(upgrade(g)).toEqual([]);
});
test('Schaden bleibt beim Verstärken anteilig, Reparieren geht bis zur neuen Grenze', () => {
  const { g, w } = camp();
  place(g, w, 'palisade', 41, 40);
  const b = g.buildings[0];
  b.hp = BUILDS.palisade.hp / 2;
  upgrade(g);
  expect(b.hp).toBe(fullHp(b) / 2);
  for (let i = 0; i < 6; i++) interact(g, w);
  expect(b.hp).toBe(fullHp(b));
});
test('Ohne Material und am Boot passiert nichts', () => {
  const { g, w } = camp();
  place(g, w, 'boat', 41, 40);
  expect(upgradable(g)).toBeNull();
  demolish(g, w, 41, 40);
  place(g, w, 'gate', 40, 41);
  g.items.fiber = 0;
  expect(upgradable(g)?.ready).toBe(false);
  expect(upgrade(g)).toEqual([]);
});
