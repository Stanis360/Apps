/**
 * Karte der Basis an der Oberfläche: Fels am äußeren Rand, Erzfelder, fester Aufzug.
 * Die alte Basis (0 … 63 × 0 … 39) ist die freie Kernfläche; ringsum liegen 8 Gebiete zum Freikaufen,
 * deshalb reicht die Karte in negative Koordinaten (x0, y0).
 */
export const BASE_W = 112;
export const BASE_H = 72;
const X0 = -24, Y0 = -16;
export const CORE = { x: 0, y: 0, w: 64, h: 40 };

export type OreKind = 'eisen' | 'kupfer' | 'kohle' | 'titan' | 'quarz';
export interface Rect { x: number; y: number; w: number; h: number }
export type ZoneId = 'nord' | 'sued' | 'west' | 'ost' | 'nordwest' | 'nordost' | 'suedwest' | 'suedost';
export interface Zone {
  id: ZoneId;
  rect: Rect;
  cost: { item: 'kristallerz' | 'leuchterz'; n: number };
  /** Eine davon muss schon frei sein (Ecken liegen sonst abgeschnitten). */
  needs: ZoneId[];
  /** Was drin liegt, für die Info: Erzfeld oder Platz für einen späteren Rohstoff. */
  content: OreKind | 'spaeter' | null;
}
export interface BaseMap {
  w: number;
  h: number;
  /** Linke obere Ecke der Karte in Feldern. */
  x0: number;
  y0: number;
  /** Erz je Feld, Index (y - y0) * w + (x - x0). */
  ore: (OreKind | null)[];
  elevator: Rect;
  startLager: { x: number; y: number };
}

export const ZONES: Zone[] = [
  { id: 'nord', rect: { x: 0, y: -15, w: 64, h: 15 }, cost: { item: 'kristallerz', n: 60 }, needs: [], content: 'eisen' },
  { id: 'sued', rect: { x: 0, y: 40, w: 64, h: 15 }, cost: { item: 'kristallerz', n: 60 }, needs: [], content: 'kupfer' },
  { id: 'west', rect: { x: -23, y: 0, w: 23, h: 40 }, cost: { item: 'kristallerz', n: 100 }, needs: [], content: 'kohle' },
  { id: 'ost', rect: { x: 64, y: 0, w: 23, h: 40 }, cost: { item: 'kristallerz', n: 100 }, needs: [], content: 'spaeter' },
  { id: 'nordwest', rect: { x: -23, y: -15, w: 23, h: 15 }, cost: { item: 'leuchterz', n: 20 }, needs: ['nord', 'west'], content: 'kupfer' },
  { id: 'nordost', rect: { x: 64, y: -15, w: 23, h: 15 }, cost: { item: 'leuchterz', n: 20 }, needs: ['nord', 'ost'], content: 'titan' },
  { id: 'suedwest', rect: { x: -23, y: 40, w: 23, h: 15 }, cost: { item: 'leuchterz', n: 30 }, needs: ['sued', 'west'], content: 'quarz' },
  { id: 'suedost', rect: { x: 64, y: 40, w: 23, h: 15 }, cost: { item: 'leuchterz', n: 30 }, needs: ['sued', 'ost'], content: 'eisen' },
];
export const ZONE_IDS = ZONES.map((z) => z.id);

const ORE_FIELDS: { kind: OreKind; rect: Rect }[] = [
  { kind: 'eisen', rect: { x: 22, y: 9, w: 5, h: 5 } },
  { kind: 'eisen', rect: { x: 38, y: 25, w: 5, h: 5 } },
  { kind: 'kupfer', rect: { x: 38, y: 9, w: 5, h: 5 } },
  { kind: 'eisen', rect: { x: 26, y: -12, w: 6, h: 6 } }, // Nord
  { kind: 'kupfer', rect: { x: 46, y: 42, w: 6, h: 6 } }, // Süd
  { kind: 'kupfer', rect: { x: -18, y: -11, w: 4, h: 4 } }, // Nordwest
  { kind: 'eisen', rect: { x: 76, y: 44, w: 4, h: 4 } }, // Südost
  { kind: 'kohle', rect: { x: -15, y: 17, w: 6, h: 6 } }, // West
  { kind: 'titan', rect: { x: 73, y: -11, w: 6, h: 6 } }, // Nordost
  { kind: 'quarz', rect: { x: -15, y: 45, w: 6, h: 6 } }, // Südwest
];

export function createBaseMap(): BaseMap {
  const map: BaseMap = { w: BASE_W, h: BASE_H, x0: X0, y0: Y0, ore: new Array(BASE_W * BASE_H).fill(null), elevator: { x: 31, y: 19, w: 2, h: 2 }, startLager: { x: 28, y: 19 } };
  for (const { kind, rect } of ORE_FIELDS) {
    for (let y = rect.y; y < rect.y + rect.h; y++) {
      for (let x = rect.x; x < rect.x + rect.w; x++) map.ore[tileIndex(map, x, y)] = kind;
    }
  }
  return map;
}

/** Liegt das Feld auf der Karte (Fels eingeschlossen)? */
export function inMap(map: BaseMap, x: number, y: number): boolean {
  return x >= map.x0 && y >= map.y0 && x < map.x0 + map.w && y < map.y0 + map.h;
}

/** Index in Feld-Arrays der Karte; nur für Felder auf der Karte. */
export function tileIndex(map: BaseMap, x: number, y: number): number {
  return (y - map.y0) * map.w + (x - map.x0);
}

/** Innerhalb der Karte und nicht Randfels (ob das Gebiet frei ist, prüft die Fabrik). */
export function isBuildable(map: BaseMap, x: number, y: number): boolean {
  return x > map.x0 && y > map.y0 && x < map.x0 + map.w - 1 && y < map.y0 + map.h - 1;
}

export function oreAt(map: BaseMap, x: number, y: number): OreKind | null {
  return inMap(map, x, y) ? map.ore[tileIndex(map, x, y)] : null;
}

/** Gebiet, in dem ein Feld liegt; null für Kernfläche und Fels. */
export function zoneAt(map: BaseMap, x: number, y: number): Zone | null {
  if (!isBuildable(map, x, y)) return null;
  return ZONES.find((z) => x >= z.rect.x && x < z.rect.x + z.rect.w && y >= z.rect.y && y < z.rect.y + z.rect.h) ?? null;
}
