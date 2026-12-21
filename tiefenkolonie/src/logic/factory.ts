import { type BaseMap, isBuildable, oreAt } from './baseMap';

/** 0 rechts, 1 unten, 2 links, 3 oben */
export type Dir = 0 | 1 | 2 | 3;
export const DX = [1, 0, -1, 0] as const;
export const DY = [0, 1, 0, -1] as const;

export type Item = 'eisenerz' | 'kupfererz' | 'eisenbarren' | 'kupferbarren';
export type StockItem = Item | 'kristallerz';
export type Stock = Record<StockItem, number>;
export type Kind = 'band' | 'mine' | 'schmelze' | 'lager';

export const TICK_MS = 100;
export const BELT_TICKS = 4;
export const MINE_TICKS = 20;
export const SMELT_TICKS = 20;
export const BUFFER_MAX = 10;

export const BUILD: Record<Kind, { size: 1 | 2; cost: Partial<Stock> }> = {
  band: { size: 1, cost: { eisenbarren: 1 } },
  mine: { size: 2, cost: { eisenbarren: 8 } },
  schmelze: { size: 2, cost: { eisenbarren: 10 } },
  lager: { size: 2, cost: { eisenbarren: 10 } },
};

export const START_STOCK: Readonly<Stock> = Object.freeze({ eisenbarren: 60, kupferbarren: 20, kristallerz: 0, eisenerz: 0, kupfererz: 0 });

export interface BeltSlot { item: Item; age: number; from: Dir | null }

export interface Building {
  id: number;
  kind: Kind | 'aufzug';
  x: number;
  y: number;
  dir: Dir;
  size: 1 | 2;
  slot: BeltSlot | null;
  inBuf: Item[];
  outBuf: Item[];
  progress: number;
  rr: number;
  lastSide: 0 | 1;
}

export type PlaceCheck = { ok: true } | { ok: false; reason: 'rand' | 'belegt' | 'keinErz' | 'zuTeuer' };

export class Factory {
  readonly map: BaseMap;
  stock: Stock;
  tickCount = 0;
  onChange?: () => void;
  protected grid: Int32Array;
  protected byId = new Map<number, Building>();
  private nextId = 1;

  constructor(map: BaseMap, stock: Stock = START_STOCK, withStart = true) {
    this.map = map;
    this.stock = { ...stock };
    this.grid = new Int32Array(map.w * map.h);
    if (withStart) {
      const e = map.elevator;
      this.addBuilding('aufzug', e.x, e.y, 0);
      this.addBuilding('lager', map.startLager.x, map.startLager.y, 0);
    }
  }

  at(x: number, y: number): Building | undefined {
    if (x < 0 || y < 0 || x >= this.map.w || y >= this.map.h) return undefined;
    const id = this.grid[y * this.map.w + x];
    return id ? this.byId.get(id) : undefined;
  }

  all(): Building[] {
    return [...this.byId.values()];
  }

  check(kind: Kind, x: number, y: number, _dir: Dir): PlaceCheck {
    const s = BUILD[kind].size;
    let ore = false;
    for (let dy = 0; dy < s; dy++) {
      for (let dx = 0; dx < s; dx++) {
        if (!isBuildable(this.map, x + dx, y + dy)) return { ok: false, reason: 'rand' };
        if (this.at(x + dx, y + dy)) return { ok: false, reason: 'belegt' };
        if (oreAt(this.map, x + dx, y + dy)) ore = true;
      }
    }
    if (kind === 'mine' && !ore) return { ok: false, reason: 'keinErz' };
    for (const [k, n] of Object.entries(BUILD[kind].cost) as [StockItem, number][]) {
      if (this.stock[k] < n) return { ok: false, reason: 'zuTeuer' };
    }
    return { ok: true };
  }

  place(kind: Kind, x: number, y: number, dir: Dir): PlaceCheck & { id?: number } {
    const c = this.check(kind, x, y, dir);
    if (!c.ok) return c;
    for (const [k, n] of Object.entries(BUILD[kind].cost) as [StockItem, number][]) this.stock[k] -= n;
    const b = this.addBuilding(kind, x, y, dir);
    this.onChange?.();
    return { ok: true, id: b.id };
  }

  remove(x: number, y: number): boolean {
    const b = this.at(x, y);
    if (!b || b.kind === 'aufzug') return false;
    for (const [k, n] of Object.entries(BUILD[b.kind].cost) as [StockItem, number][]) this.stock[k] += n;
    if (b.slot) this.stock[b.slot.item]++;
    for (const it of b.inBuf) this.stock[it]++;
    for (const it of b.outBuf) this.stock[it]++;
    this.forEachTile(b, (i) => { this.grid[i] = 0; });
    this.byId.delete(b.id);
    this.onChange?.();
    return true;
  }

  tick(): void {
    this.tickCount++;
  }

  /** Setzt ein Gebäude ohne Prüfung und ohne Kosten (Start, Laden). */
  addBuilding(kind: Kind | 'aufzug', x: number, y: number, dir: Dir): Building {
    const size = kind === 'band' ? 1 : 2;
    const b: Building = { id: this.nextId++, kind, x, y, dir, size, slot: null, inBuf: [], outBuf: [], progress: 0, rr: 0, lastSide: 0 };
    this.byId.set(b.id, b);
    this.forEachTile(b, (i) => { this.grid[i] = b.id; });
    return b;
  }

  protected forEachTile(b: Building, fn: (index: number) => void) {
    for (let dy = 0; dy < b.size; dy++) {
      for (let dx = 0; dx < b.size; dx++) fn((b.y + dy) * this.map.w + b.x + dx);
    }
  }
}
