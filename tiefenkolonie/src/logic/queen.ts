import { allFloorConnected, floorDistance, isFloor, TILE, type CaveMap, type TilePos } from './cave';
import type { Rng } from './rng';

const RING_MIN = 2;
const RING_MAX = 4;
const BEAM_STEP = 8;

const ring = (a: TilePos, b: TilePos) => Math.max(Math.abs(a.x - b.x), Math.abs(a.y - b.y));
const withWall = (map: CaveMap, t: TilePos): CaveMap => ({
  ...map,
  tiles: map.tiles.map((row, y) => (y === t.y ? row.map((c, x) => (x === t.x ? 'wall' : c)) : row)),
});

/** Darf auf diesem Feld jetzt eine Säule wachsen? Boden, Abstand ≥ 2 zum Spieler, niemand wird abgeschnitten. */
export function canGrowPillar(map: CaveMap, t: TilePos, player: TilePos, spawnCheck: TilePos[]): boolean {
  if (!isFloor(map, t.x, t.y) || ring(t, player) < RING_MIN) return false;
  if (spawnCheck.some((c) => c.x === t.x && c.y === t.y)) return false;
  const after = withWall(map, t);
  if (!allFloorConnected(after, player)) return false;
  const dist = floorDistance(after, player);
  return spawnCheck.every((c) => !isFloor(map, c.x, c.y) || dist[c.y * map.width + c.x] >= 0);
}

/** Bis zu count Säulenfelder im Ring 2–4 um den Spieler, die keinen Bereich abschneiden. */
export function pickPillarTiles(map: CaveMap, rng: Rng, player: TilePos, avoid: TilePos[], count: number, spawnCheck: TilePos[]): TilePos[] {
  const cand: TilePos[] = [];
  for (let y = player.y - RING_MAX; y <= player.y + RING_MAX; y++) {
    for (let x = player.x - RING_MAX; x <= player.x + RING_MAX; x++) {
      const t = { x, y };
      if (ring(t, player) < RING_MIN || !isFloor(map, x, y) || avoid.some((a) => a.x === x && a.y === y)) continue;
      cand.push(t);
    }
  }
  for (let i = cand.length - 1; i > 0; i--) {
    const j = Math.floor(rng() * (i + 1));
    [cand[i], cand[j]] = [cand[j], cand[i]];
  }
  const out: TilePos[] = [];
  let m = map;
  for (const t of cand) {
    if (out.length >= count) break;
    if (!canGrowPillar(m, t, player, spawnCheck)) continue;
    m = withWall(m, t);
    out.push(t);
  }
  return out;
}

/** Endpunkt des Strahls: letzter Bodenpunkt vor der ersten Wand, höchstens maxLen weit. */
export function beamEnd(map: CaveMap, from: { x: number; y: number }, angle: number, maxLen: number): { x: number; y: number } {
  const dx = Math.cos(angle), dy = Math.sin(angle);
  let end = { ...from };
  for (let d = BEAM_STEP; d <= maxLen; d += BEAM_STEP) {
    const x = from.x + dx * d, y = from.y + dy * d;
    if (!isFloor(map, Math.floor(x / TILE), Math.floor(y / TILE))) break;
    end = { x, y };
  }
  return end;
}

/** Trifft der Strahl das Ziel? Abstand des Ziels zur Strahlstrecke ≤ halfWidth. */
export function beamHits(map: CaveMap, from: { x: number; y: number }, angle: number, target: { x: number; y: number }, halfWidth: number, maxLen: number): boolean {
  const end = beamEnd(map, from, angle, maxLen);
  const vx = end.x - from.x, vy = end.y - from.y;
  const len2 = vx * vx + vy * vy;
  const t = len2 === 0 ? 0 : Math.max(0, Math.min(1, ((target.x - from.x) * vx + (target.y - from.y) * vy) / len2));
  const cx = from.x + vx * t, cy = from.y + vy * t;
  return Math.hypot(target.x - cx, target.y - cy) <= halfWidth;
}
