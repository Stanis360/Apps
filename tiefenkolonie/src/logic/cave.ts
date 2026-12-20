import type { Rng } from './rng';

export const TILE = 32;

export type Tile = 'wall' | 'floor';
export type TilePos = { x: number; y: number };

export interface CaveMap {
  width: number;
  height: number;
  /** tiles[y][x] */
  tiles: Tile[][];
  playerStart: TilePos;
  elevator: TilePos;
  oreVeins: TilePos[];
}

/** Zeichen: # Wand, . Boden, @ Start, A Aufzug, E Erzader (alles außer # ist Boden). */
export function parseCave(rows: string[]): CaveMap {
  const width = rows[0]?.length ?? 0;
  const tiles: Tile[][] = [];
  const starts: TilePos[] = [];
  const elevators: TilePos[] = [];
  const oreVeins: TilePos[] = [];
  rows.forEach((row, y) => {
    if (row.length !== width) throw new Error(`Zeile ${y} hat ${row.length} statt ${width} Zeichen`);
    const line: Tile[] = [];
    for (let x = 0; x < width; x++) {
      const c = row[x];
      line.push(c === '#' ? 'wall' : 'floor');
      if (c === '@') starts.push({ x, y });
      else if (c === 'A') elevators.push({ x, y });
      else if (c === 'E') oreVeins.push({ x, y });
      else if (c !== '#' && c !== '.') throw new Error(`Unbekanntes Zeichen '${c}' bei ${x},${y}`);
    }
    tiles.push(line);
  });
  if (starts.length !== 1) throw new Error(`Genau ein Start (@) nötig, gefunden: ${starts.length}`);
  if (elevators.length !== 1) throw new Error(`Genau ein Aufzug (A) nötig, gefunden: ${elevators.length}`);
  return { width, height: rows.length, tiles, playerStart: starts[0], elevator: elevators[0], oreVeins };
}

export function isFloor(map: CaveMap, x: number, y: number): boolean {
  if (x < 0 || y < 0 || x >= map.width || y >= map.height) return false;
  return map.tiles[y][x] === 'floor';
}

/** Alle Bodenfelder hängen zusammen (4er-Nachbarschaft). */
export function allFloorConnected(map: CaveMap): boolean {
  let total = 0;
  for (let y = 0; y < map.height; y++) for (let x = 0; x < map.width; x++) if (isFloor(map, x, y)) total++;
  const seen = new Set<number>();
  const stack: TilePos[] = [map.playerStart];
  seen.add(map.playerStart.y * map.width + map.playerStart.x);
  while (stack.length) {
    const { x, y } = stack.pop()!;
    for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
      const nx = x + dx, ny = y + dy, k = ny * map.width + nx;
      if (isFloor(map, nx, ny) && !seen.has(k)) {
        seen.add(k);
        stack.push({ x: nx, y: ny });
      }
    }
  }
  return seen.size === total;
}

/** Zufälliges Bodenfeld, dessen Mittelpunkt mindestens minDistPx von avoidPx entfernt ist. */
export function pickSpawnTile(map: CaveMap, rng: Rng, avoidPx: { x: number; y: number }, minDistPx: number): TilePos | null {
  for (let i = 0; i < 200; i++) {
    const x = Math.floor(rng() * map.width);
    const y = Math.floor(rng() * map.height);
    if (!isFloor(map, x, y)) continue;
    const d = Math.hypot(x * TILE + TILE / 2 - avoidPx.x, y * TILE + TILE / 2 - avoidPx.y);
    if (d >= minDistPx) return { x, y };
  }
  return null;
}
