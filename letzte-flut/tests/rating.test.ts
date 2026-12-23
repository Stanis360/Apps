import { beforeEach, expect, test } from 'vitest';
import { stampsFor } from '../src/logic/bonus';
import { ISLANDS } from '../src/logic/islands';
import { IDLE, update } from '../src/logic/sim';
import { mapChanged, newGame, type Building, type Game, type World } from '../src/logic/state';

let g: Game, w: World;
const until = (done: () => boolean) => { for (let i = 0; i < 4000 && !done(); i++) update(g, w, IDLE, 0.05); };
const wall = (hp: number): Building => ({ id: g.nextId++, kind: 'wall', tx: 44, ty: 40, hp });
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = []; mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5;
  g.time = ISLANDS[0].daySeconds - 0.1;
  until(() => !!g.dusk);
  g.spawned = 99; g.crabs = []; g.bossCame = true;
});

test('Eine ruhige Nacht bringt drei Sterne und drei Stempel', () => {
  until(() => !!g.rating);
  expect(g.rating).toEqual(['calm', 'tidy', 'empty']);
  expect(stampsFor(g)).toContainEqual(['stars', 3]);
});

test('Treffer, ein zerstörtes Bauwerk und übrige Angreifer kosten je einen Stern', () => {
  g.log.hits += 3;
  g.buildings.push(wall(0));
  g.crabs = [{ id: 900, kind: 'crab', x: 5, y: 5, hp: 999, max: 999, biteAt: 1e9, angle: 0, hurtAt: -9, leaving: false }];
  update(g, w, IDLE, 0.05);
  g.player.health = 1e6;
  until(() => !!g.rating);
  expect(g.rating).toEqual([]);
  expect(g.stars).toBe(0);
});

test('Eine abgenutzte Falle ist kein Verlust, und Missionen bekommen keine Sterne', () => {
  g.buildings.push({ ...wall(0), kind: 'trap' });
  until(() => !!g.rating);
  expect(g.rating).toContain('tidy');
  g.rating = undefined; g.mission = { id: 'light' } as Game['mission']; g.dusk = { hits: 0, lost: 0 };
  g.phase = 'playing';
  expect(stampsFor(g)).toEqual([]);
});
