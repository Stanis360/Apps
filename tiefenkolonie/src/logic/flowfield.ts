import { isFloor, isOpen, TILE, type CaveMap, type TilePos } from './cave';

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

/**
 * Bosse laufen mit schmalem Körper: mit ihrer vollen Breite passen sie nicht auf die Feldmitten
 * neben einer Wand und blieben in zwei Felder breiten Gängen für immer hängen.
 */
export const BOSS_PATH_RADIUS = 13;

type Px = { x: number; y: number };

/**
 * Ist die Strecke a→b für einen Körper mit Radius frei? (Mitte und beide Ränder werden abgetastet)
 * free: isFloor zum Laufen, isOpen zum Schießen (Lava stört dann nicht).
 */
export function segmentClear(map: CaveMap, a: Px, b: Px, radius: number, free: typeof isFloor = isFloor): boolean {
  const dx = b.x - a.x, dy = b.y - a.y;
  const len = Math.hypot(dx, dy);
  const nx = len ? -dy / len : 0, ny = len ? dx / len : 0;
  const steps = Math.max(1, Math.ceil(len / 6));
  for (let i = 0; i <= steps; i++) {
    const px = a.x + (dx * i) / steps, py = a.y + (dy * i) / steps;
    // knapp innerhalb des Körpers prüfen: ein Rand genau auf der Kachelkante zählt nicht als Wand
    const r = Math.max(0, radius - 0.5);
    for (const o of [0, r, -r]) {
      const x = px + nx * o, y = py + ny * o;
      if (!free(map, Math.floor(x / TILE), Math.floor(y / TILE))) return false;
    }
  }
  return true;
}

/** Freie Schusslinie: nur Wände stören. */
export const shotClear = (map: CaveMap, a: Px, b: Px, radius: number) => segmentClear(map, a, b, radius, isOpen);

/**
 * Lenkziel für einen Gegner: so weit wie möglich den Weg entlang, solange die Strecke frei ist.
 * Ist nicht einmal der nächste Schritt frei (Gegner klebt an einer Ecke), zuerst zur eigenen Feldmitte.
 * null = schon im Zielfeld.
 */
export function steerTarget(map: CaveMap, field: Int32Array, pos: Px, radius: number, maxSteps = 5): Px | null {
  let tile = { x: Math.floor(pos.x / TILE), y: Math.floor(pos.y / TILE) };
  const own = { x: tile.x * TILE + TILE / 2, y: tile.y * TILE + TILE / 2 };
  let best: Px | null = null;
  for (let i = 0; i < maxSteps; i++) {
    const next = nextStep(map, field, tile);
    if (!next) break;
    const c = { x: next.x * TILE + TILE / 2, y: next.y * TILE + TILE / 2 };
    if (!segmentClear(map, pos, c, radius)) break;
    best = c;
    tile = next;
  }
  if (best) return best;
  return nextStep(map, field, tile) ? own : null;
}
