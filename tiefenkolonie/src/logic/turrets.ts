import { isFloor, type CaveMap, type TilePos } from './cave';

export type PlaceResult = 'ok' | 'wand' | 'limit' | 'belegt';

export function canPlaceTurret(map: CaveMap, tile: TilePos, placed: TilePos[], max: number): PlaceResult {
  if (!isFloor(map, tile.x, tile.y)) return 'wand';
  if (placed.length >= max) return 'limit';
  if (placed.some((p) => p.x === tile.x && p.y === tile.y)) return 'belegt';
  return 'ok';
}

export type TurretPlan =
  | { action: 'setzen' }
  | { action: 'ersetzen'; index: number }
  | { action: 'ablehnen'; reason: 'wand' | 'belegt' | 'keine' };

/** Wie ein neues Geschütz gesetzt wird: frei → setzen, Limit voll → ältestes (Index 0) ersetzen. */
export function planTurret(map: CaveMap, tile: TilePos, placed: TilePos[], max: number): TurretPlan {
  if (max <= 0) return { action: 'ablehnen', reason: 'keine' };
  const res = canPlaceTurret(map, tile, placed, max);
  if (res === 'ok') return { action: 'setzen' };
  if (res === 'limit') return { action: 'ersetzen', index: 0 };
  return { action: 'ablehnen', reason: res };
}
