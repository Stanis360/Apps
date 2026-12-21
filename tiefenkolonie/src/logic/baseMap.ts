/** Karte der Basis an der Oberfläche: Fels am Rand, Erzfelder, fester Aufzug. */
export const BASE_W = 64;
export const BASE_H = 40;

export type OreKind = 'eisen' | 'kupfer';
export interface Rect { x: number; y: number; w: number; h: number }
export interface BaseMap {
  w: number;
  h: number;
  /** Erz je Feld, Index y * w + x. */
  ore: (OreKind | null)[];
  elevator: Rect;
  startLager: { x: number; y: number };
}

const ORE_FIELDS: { kind: OreKind; rect: Rect }[] = [
  { kind: 'eisen', rect: { x: 22, y: 9, w: 5, h: 5 } },
  { kind: 'eisen', rect: { x: 38, y: 25, w: 5, h: 5 } },
  { kind: 'kupfer', rect: { x: 38, y: 9, w: 5, h: 5 } },
];

export function createBaseMap(): BaseMap {
  const ore: (OreKind | null)[] = new Array(BASE_W * BASE_H).fill(null);
  for (const { kind, rect } of ORE_FIELDS) {
    for (let y = rect.y; y < rect.y + rect.h; y++) {
      for (let x = rect.x; x < rect.x + rect.w; x++) ore[y * BASE_W + x] = kind;
    }
  }
  return { w: BASE_W, h: BASE_H, ore, elevator: { x: 31, y: 19, w: 2, h: 2 }, startLager: { x: 28, y: 19 } };
}

/** Innerhalb der Karte und nicht Randfels. */
export function isBuildable(map: BaseMap, x: number, y: number): boolean {
  return x >= 1 && y >= 1 && x < map.w - 1 && y < map.h - 1;
}

export function oreAt(map: BaseMap, x: number, y: number): OreKind | null {
  if (x < 0 || y < 0 || x >= map.w || y >= map.h) return null;
  return map.ore[y * map.w + x];
}
