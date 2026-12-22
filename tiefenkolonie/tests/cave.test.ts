import { parseCave, isFloor, allFloorConnected, pickSpawnTile, nearestFloor, TILE } from '../src/logic/cave';
import { CAVE_1 } from '../src/logic/caveLayout';
import { createRng } from '../src/logic/rng';

test('parseCave liest Wände, Start, Aufzug und Erz', () => {
  const m = parseCave(['#####', '#@.A#', '#.E.#', '#####']);
  expect(m.width).toBe(5);
  expect(m.height).toBe(4);
  expect(m.playerStart).toEqual({ x: 1, y: 1 });
  expect(m.elevator).toEqual({ x: 3, y: 1 });
  expect(m.oreVeins).toEqual([{ x: 2, y: 2 }]);
  expect(isFloor(m, 2, 2)).toBe(true);
  expect(isFloor(m, 0, 0)).toBe(false);
  expect(isFloor(m, -1, 0)).toBe(false);
  expect(isFloor(m, 5, 1)).toBe(false);
});

test('parseCave wirft bei zwei Startpunkten oder ungleichen Zeilen', () => {
  expect(() => parseCave(['#####', '#@@A#', '#####'])).toThrow();
  expect(() => parseCave(['#####', '#@A#', '#####'])).toThrow();
  expect(() => parseCave(['#####', '#@..#', '#####'])).toThrow();
});

test('allFloorConnected erkennt getrennte Bereiche', () => {
  expect(allFloorConnected(parseCave(['#####', '#@#A#', '#####']))).toBe(false);
  expect(allFloorConnected(parseCave(['#####', '#@.A#', '#####']))).toBe(true);
});

test('CAVE_1: Größe, Rand, Verbindung, Erzadern', () => {
  expect(CAVE_1.length).toBe(44);
  for (const row of CAVE_1) expect(row.length).toBe(64);
  const m = parseCave(CAVE_1);
  expect(allFloorConnected(m)).toBe(true);
  expect(m.oreVeins.length).toBe(6);
  for (let x = 0; x < 64; x++) {
    expect(isFloor(m, x, 0)).toBe(false);
    expect(isFloor(m, x, 43)).toBe(false);
  }
  for (let y = 0; y < 44; y++) {
    expect(isFloor(m, 0, y)).toBe(false);
    expect(isFloor(m, 63, y)).toBe(false);
  }
});

test('pickSpawnTile: nur Boden, mindestens 400 px vom Spieler', () => {
  const m = parseCave(CAVE_1);
  const rng = createRng(7);
  const p = { x: m.playerStart.x * TILE + TILE / 2, y: m.playerStart.y * TILE + TILE / 2 };
  for (let i = 0; i < 500; i++) {
    const t = pickSpawnTile(m, rng, p, 400);
    expect(t).not.toBeNull();
    expect(isFloor(m, t!.x, t!.y)).toBe(true);
    const d = Math.hypot(t!.x * TILE + TILE / 2 - p.x, t!.y * TILE + TILE / 2 - p.y);
    expect(d).toBeGreaterThanOrEqual(400);
  }
});

test('pickSpawnTile gibt null, wenn kein Feld weit genug weg ist', () => {
  const m = parseCave(['#####', '#@.A#', '#####']);
  expect(pickSpawnTile(m, createRng(1), { x: 48, y: 48 }, 400)).toBeNull();
});

test('nearestFloor: Punkt in der Wand landet auf dem nächsten Boden, Boden bleibt Boden', () => {
  const m = parseCave([
    '#######',
    '#@....#',
    '###.###',
    '###.###',
    '#####A#',
  ].map((r, i) => (i === 4 ? '#####.#' : r)).concat(['#..A..#', '#######']));
  // Boden: eigenes Feld
  expect(nearestFloor(m, 2 * TILE + 5, 1 * TILE + 20)).toEqual({ x: 2 * TILE + TILE / 2, y: 1 * TILE + TILE / 2 });
  // in der Wand rechts neben dem Gang (4,3) → Gang (3,3)
  expect(nearestFloor(m, 4 * TILE + 3, 3 * TILE + 16)).toEqual({ x: 3 * TILE + TILE / 2, y: 3 * TILE + TILE / 2 });
  // tief in der Wand (1,3) → nächstes Bodenfeld im Ring: (1,1)? Abstand 2; (3,3) Abstand 2 → beide gültig, Ergebnis ist Boden
  const r = nearestFloor(m, 1 * TILE + 16, 3 * TILE + 16);
  expect(isFloor(m, Math.floor(r.x / TILE), Math.floor(r.y / TILE))).toBe(true);
  expect(Math.hypot(r.x - (1 * TILE + 16), r.y - (3 * TILE + 16))).toBeLessThanOrEqual(2 * TILE + 1);
  // außerhalb der Karte → Boden in der Karte
  const o = nearestFloor(m, -50, -50);
  expect(isFloor(m, Math.floor(o.x / TILE), Math.floor(o.y / TILE))).toBe(true);
});
