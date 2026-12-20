import { isFloor, type CaveMap, type TilePos } from './cave';

export type PlaceResult = 'ok' | 'wand' | 'limit' | 'belegt';

export function canPlaceTurret(map: CaveMap, tile: TilePos, placed: TilePos[], max: number): PlaceResult {
  if (!isFloor(map, tile.x, tile.y)) return 'wand';
  if (placed.length >= max) return 'limit';
  if (placed.some((p) => p.x === tile.x && p.y === tile.y)) return 'belegt';
  return 'ok';
}
