import { isFloor, type CaveMap, type TilePos } from './cave';

/** Schritte (4er-Nachbarschaft) von jedem Bodenfeld zum Ziel; Wände und Unerreichbares = -1. Index y*width+x. */
export function distanceField(map: CaveMap, target: TilePos): Int32Array {
  const f = new Int32Array(map.width * map.height).fill(-1);
  if (!isFloor(map, target.x, target.y)) return f;
  const queue: number[] = [target.y * map.width + target.x];
  f[queue[0]] = 0;
  for (let head = 0; head < queue.length; head++) {
    const k = queue[head];
    const x = k % map.width, y = (k - x) / map.width;
    for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
      const nx = x + dx, ny = y + dy, nk = ny * map.width + nx;
      if (isFloor(map, nx, ny) && f[nk] === -1) {
        f[nk] = f[k] + 1;
        queue.push(nk);
      }
    }
  }
  return f;
}

/** Nachbarfeld (8 Richtungen, keine Ecken schneiden) mit kleinerer Distanz; null am Ziel oder ohne Weg. */
export function nextStep(map: CaveMap, field: Int32Array, from: TilePos): TilePos | null {
  const cur = isFloor(map, from.x, from.y) ? field[from.y * map.width + from.x] : -1;
  if (cur <= 0) return null;
  let best: TilePos | null = null;
  let bestD = cur;
  for (let dy = -1; dy <= 1; dy++) {
    for (let dx = -1; dx <= 1; dx++) {
      if (!dx && !dy) continue;
      const nx = from.x + dx, ny = from.y + dy;
      if (!isFloor(map, nx, ny)) continue;
      if (dx && dy && (!isFloor(map, from.x + dx, from.y) || !isFloor(map, from.x, from.y + dy))) continue;
      const d = field[ny * map.width + nx];
      if (d >= 0 && d < bestD) { bestD = d; best = { x: nx, y: ny }; }
    }
  }
  return best;
}
