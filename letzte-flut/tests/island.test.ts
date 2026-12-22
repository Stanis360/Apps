import { expect, test } from 'vitest';
import { BOAT_STAGES, BUILDS, MAP, OBJECTS, TOOLS, type Item } from '../src/logic/balance';
import { makeIsland, tileHeight } from '../src/logic/island';
import { ISLANDS } from '../src/logic/islands';

const def = ISLANDS[0];

test('gleicher Seed ergibt dieselbe Insel, anderer eine andere', () => {
  expect(makeIsland(def, 5).objects).toEqual(makeIsland(def, 5).objects);
  expect(makeIsland(def, 5).objects).not.toEqual(makeIsland(def, 6).objects);
});

test('über 30 Seeds: genug Material über der ersten Flutlinie, drei Kisten, Rand ist Meer', () => {
  const need: Record<Item, number> = { wood: 0, stone: 0, fiber: 0, berry: 0, meat: 0, wreck: 0 };
  for (const c of [...BOAT_STAGES, BUILDS.boat.cost, ...Object.values(TOOLS)]) for (const [i, n] of Object.entries(c)) if (n) need[i as Item] += n;
  for (let seed = 1; seed <= 30; seed++) {
    const { island, objects, start } = makeIsland(def, seed);
    const have: Record<string, number> = { wood: 0, stone: 0, fiber: 0 };
    for (const o of objects) {
      const h = tileHeight(island.heights, o.tx, o.ty);
      expect(h).toBeGreaterThan(def.seaLevels[0]);
      if (h > def.seaLevels[1]) for (const [i, n] of Object.entries(OBJECTS[o.kind].gives)) if (i in have) have[i] += n;
    }
    for (const i of ['wood', 'stone', 'fiber'] as const) expect(have[i], `${i} bei Seed ${seed}`).toBeGreaterThan(need[i] * 1.25);
    expect(objects.filter((o) => o.kind === 'chest').map((o) => o.holds).sort()).toEqual(['supplies', 'trap', 'wall']);
    expect(tileHeight(island.heights, Math.floor(start.x), Math.floor(start.y))).toBeGreaterThan(def.seaLevels[0]);
    for (let i = 0; i < MAP; i++) for (const [x, y] of [[i, 1], [i, MAP - 2], [1, i], [MAP - 2, i]]) expect(tileHeight(island.heights, x, y)).toBeLessThan(def.seaLevels[0]);
    expect(Math.max(...island.heights)).toBeLessThan(def.seaLevels.at(-1)!);
  }
});
