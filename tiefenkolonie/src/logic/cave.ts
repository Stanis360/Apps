import type { Rng } from './rng';

export const TILE = 32;

/** Lava ist kein Boden (Gegner, Adern und Geschütze meiden sie), hält aber keine Schüsse auf. */
export type Tile = 'wall' | 'floor' | 'lava';
export type TilePos = { x: number; y: number };

export interface CaveMap {
  width: number;
  height: number;
  /** tiles[y][x] */
  tiles: Tile[][];
  playerStart: TilePos;
  elevator: TilePos;
  oreVeins: TilePos[];
  /** Nur Schicht 3. */
  geysers?: TilePos[];
  /** Nur Schicht 4: Magnetfelsen, jeder steht als Wand auf einem Feld. */
  magnets?: TilePos[];
  /** Nur Schicht 5: Brutnester, sie stehen auf Boden. */
  nests?: TilePos[];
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

/** Weder Wand noch Rand: Schüsse, Strahlen und Blicke gehen hier durch, auch über Lava. */
export function isOpen(map: CaveMap, x: number, y: number): boolean {
  return x >= 0 && y >= 0 && x < map.width && y < map.height && map.tiles[y][x] !== 'wall';
}

/** Laufweg in Feldern ab `from` (4er-Nachbarschaft, Breitensuche); −1 = unerreichbar. Index y * width + x. */
export function floorDistance(map: CaveMap, from: TilePos): Int32Array {
  const w = map.width;
  const dist = new Int32Array(w * map.height).fill(-1);
  if (!isFloor(map, from.x, from.y)) return dist;
  const queue = new Int32Array(w * map.height);
  let head = 0, tail = 0;
  dist[from.y * w + from.x] = 0;
  queue[tail++] = from.y * w + from.x;
  while (head < tail) {
    const k = queue[head++];
    const x = k % w, y = (k - x) / w;
    for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
      const nx = x + dx, ny = y + dy, nk = ny * w + nx;
      if (isFloor(map, nx, ny) && dist[nk] < 0) {
        dist[nk] = dist[k] + 1;
        queue[tail++] = nk;
      }
    }
  }
  return dist;
}

/** Alle Bodenfelder hängen zusammen (4er-Nachbarschaft), gesehen von `from`. */
export function allFloorConnected(map: CaveMap, from: TilePos = map.playerStart): boolean {
  const dist = floorDistance(map, from);
  for (let y = 0; y < map.height; y++) for (let x = 0; x < map.width; x++) {
    if (isFloor(map, x, y) && dist[y * map.width + x] < 0) return false;
  }
  return true;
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

/** Mittelpunkt (Pixel) des nächsten Bodenfelds zu einem Punkt; Suche ringförmig, auch von außerhalb der Karte. */
export function nearestFloor(map: CaveMap, px: number, py: number): { x: number; y: number } {
  const cx = Math.min(map.width - 1, Math.max(0, Math.floor(px / TILE)));
  const cy = Math.min(map.height - 1, Math.max(0, Math.floor(py / TILE)));
  let best: { x: number; y: number } | null = null;
  let bestD = Infinity;
  const maxR = Math.max(map.width, map.height);
  for (let r = 0; r <= maxR; r++) {
    if (best && (r - 1) * TILE > Math.sqrt(bestD)) break;
    for (let y = cy - r; y <= cy + r; y++) {
      for (let x = cx - r; x <= cx + r; x++) {
        if (Math.max(Math.abs(x - cx), Math.abs(y - cy)) !== r || !isFloor(map, x, y)) continue;
        const mx = x * TILE + TILE / 2, my = y * TILE + TILE / 2;
        const d = (mx - px) ** 2 + (my - py) ** 2;
        if (d < bestD) { bestD = d; best = { x: mx, y: my }; }
      }
    }
  }
  return best ?? { x: map.playerStart.x * TILE + TILE / 2, y: map.playerStart.y * TILE + TILE / 2 };
}
