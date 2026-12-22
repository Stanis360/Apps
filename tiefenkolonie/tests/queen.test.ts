import { pickPillarTiles, beamHits, canGrowPillar } from '../src/logic/queen';
import { generateCave } from '../src/logic/caveGen';
import { LAYERS } from '../src/logic/layers';
import { allFloorConnected, floorDistance, isFloor, parseCave, TILE, type CaveMap, type TilePos } from '../src/logic/cave';
import { createRng } from '../src/logic/rng';

const withWalls = (m: CaveMap, tiles: TilePos[]): CaveMap => ({
  ...m,
  tiles: m.tiles.map((row, y) => row.map((t, x) => (tiles.some((p) => p.x === x && p.y === y) ? 'wall' : t))),
});

test('Säulen: 200 Höhlen, nie auf Spieler/avoid, nichts wird abgeschnitten', () => {
  let placed = 0;
  for (let seed = 1; seed <= 200; seed++) {
    const m = generateCave(LAYERS[2].cave, seed);
    const rng = createRng(seed * 7);
    const floors: TilePos[] = [];
    for (let y = 0; y < m.height; y++) for (let x = 0; x < m.width; x++) if (isFloor(m, x, y)) floors.push({ x, y });
    const player = floors[Math.floor(rng() * floors.length)];
    const avoid = [m.elevator, ...m.oreVeins];
    const spawnCheck = [m.elevator, m.playerStart];
    const tiles = pickPillarTiles(m, rng, player, avoid, 4, spawnCheck);
    expect(tiles.length).toBeLessThanOrEqual(4);
    placed += tiles.length;
    for (const t of tiles) {
      expect(isFloor(m, t.x, t.y)).toBe(true);
      expect(avoid.some((a) => a.x === t.x && a.y === t.y)).toBe(false);
      expect(t.x === player.x && t.y === player.y).toBe(false);
      const ring = Math.max(Math.abs(t.x - player.x), Math.abs(t.y - player.y));
      expect(ring).toBeGreaterThanOrEqual(2);
      expect(ring).toBeLessThanOrEqual(4);
    }
    const after = withWalls(m, tiles);
    expect(allFloorConnected(after, player)).toBe(true);
    const dist = floorDistance(after, player);
    for (const c of spawnCheck) expect(dist[c.y * m.width + c.x]).toBeGreaterThanOrEqual(0);
  }
  expect(placed).toBeGreaterThan(400);
});

test('Säulen verschließen keinen 1-Feld-Gang', () => {
  const m = parseCave([
    '###########',
    '#.........#',
    '#####.#####',
    '#####.#####',
    '#####@#####',
    '#####.#####',
    '#####.#####',
    '#...A.....#',
    '###########',
  ]);
  for (let s = 1; s <= 30; s++) {
    const tiles = pickPillarTiles(m, createRng(s), m.playerStart, [m.elevator], 4, [m.elevator]);
    expect(allFloorConnected(withWalls(m, tiles), m.playerStart)).toBe(true);
    for (const t of tiles) expect(t.x === 5 && t.y >= 2 && t.y <= 6).toBe(false);
  }
});

test('Strahl: trifft auf der Linie, nicht daneben, nicht durch Wände', () => {
  const m = parseCave([
    '############',
    '#@.........#',
    '#..........#',
    '#.....#....#',
    '#.....#..A.#',
    '############',
  ]);
  const from = { x: 1 * TILE + 16, y: 1 * TILE + 16 };
  expect(beamHits(m, from, 0, { x: 8 * TILE, y: from.y }, 18, 900)).toBe(true);
  expect(beamHits(m, from, 0, { x: 8 * TILE, y: from.y + 30 }, 18, 900)).toBe(false);
  // waagrecht in Reihe 3: Wand bei x = 6 liegt zwischen Start und Ziel
  const from3 = { x: 1 * TILE + 16, y: 3 * TILE + 16 };
  expect(beamHits(m, from3, 0, { x: 9 * TILE + 16, y: from3.y }, 18, 900)).toBe(false);
  // hinter dem Ende des Strahls: zu weit
  expect(beamHits(m, from, 0, { x: 10 * TILE, y: from.y }, 18, 100)).toBe(false);
});

test('Wachsen wird gegen aktuelle Sperrfelder (Geschütz, Ader) erneut geprüft', () => {
  const m = parseCave([
    '##########',
    '#........#',
    '#..@.....#',
    '#........#',
    '#.......A#',
    '##########',
  ]);
  const t = { x: 6, y: 2 };
  expect(canGrowPillar(m, t, m.playerStart, [m.elevator])).toBe(true);
  expect(canGrowPillar(m, t, m.playerStart, [m.elevator], [{ x: 6, y: 2 }])).toBe(false);
});
