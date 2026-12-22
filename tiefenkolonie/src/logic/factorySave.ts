import { type BaseMap, type ZoneId, ZONE_IDS } from './baseMap';
import { DRILL_KINDS } from './drills';
import { GLUTOFEN } from './glutofen';
import { MAX_BOOTS } from './montagewerk';
import { PICKS } from './dispenser';
import { MAX_ROBOT } from './roboterwerk';
import { ORDER_SLOTS, isOrder, type Order } from './orders';
import { MAX_MODULE, MAX_SLOTS, MODULE_IDS, type ModuleId, type ModuleLevels } from './modules';
import { BUFFER_MAX, BUILD, CORE_KINDS, Factory, MAX_CORE, PROGRESS_SCALE, forgeCost, isUnique, MAX_STORAGE_TIER, MAX_TIER, type BeltSlot, type Dir, type GearKind, type Item, type Kind, type Stock } from './factory';

export const SAVE_VERSION = 13;
export const SAVE_KEY = 'tiefenkolonie.spielstand';

export interface SavedBuilding {
  kind: Kind | 'aufzug';
  x: number;
  y: number;
  dir: Dir;
  inBuf: Item[];
  outBuf: Item[];
  progress: number;
  slot: BeltSlot | null;
  rr: number;
  lastSide: 0 | 1;
  core: number;
  fuel: number;
  pick: Item | null;
}
export interface SaveV13 { v: 13; storageTier: number; tick: number; stock: Stock; buildings: SavedBuilding[]; tiers: Record<GearKind, number>; pots: Record<GearKind, number>; boots: number; robot: number; modules: ModuleLevels; slots: number; fitted: ModuleId[]; orders: Order[]; ordersMade: number; delivered: number; unlocked: ZoneId[] }

const KINDS = ['band', 'mine', 'schmelze', 'lager', 'werkbank', 'waffenschmiede', 'ruestungsschmiede', 'hochofen', 'kessel', 'generator', 'glutofen', 'montagewerk', 'roboterwerk', 'teiler', 'kreuzung', 'elektronikwerk', 'legierungsofen', 'labor', 'handelsposten', 'ausgabe', ...DRILL_KINDS, 'aufzug'];
/** Teile, die es erst ab Version 13 gibt. */
const NEW_ITEMS = ['titanerz', 'quarz', 'titanbarren', 'glas', 'schaltkreis', 'titanstahl'];
const ITEMS = ['eisenerz', 'kupfererz', 'eisenbarren', 'kupferbarren', 'waffenteil', 'kohle', 'stahl', ...NEW_ITEMS];
const STOCK_KEYS = [...ITEMS, 'kristallerz', 'leuchterz', 'glutstein', 'magneterz', 'bauteil', 'bernstein'];
/** Was im Eingang und Ausgang je Gebäude liegen darf. */
const BUF_OK: Record<string, { in: string[]; out: string[] }> = {
  mine: { in: [], out: ['eisenerz', 'kupfererz', 'kohle', 'titanerz', 'quarz'] },
  schmelze: { in: ['eisenerz', 'kupfererz', 'titanerz', 'quarz'], out: ['eisenbarren', 'kupferbarren', 'titanbarren', 'glas'] },
  werkbank: { in: ['eisenbarren', 'kupferbarren'], out: ['waffenteil'] },
  hochofen: { in: ['eisenbarren', 'kohle'], out: ['stahl'] },
  ausgabe: { in: [], out: [...PICKS] },
  elektronikwerk: { in: ['kupferbarren', 'glas'], out: ['schaltkreis'] },
  legierungsofen: { in: ['titanbarren', 'stahl'], out: ['titanstahl'] },
  kessel: { in: ['kohle'], out: [] },
  montagewerk: { in: ['stahl'], out: [] },
};

export function serialize(f: Factory): SaveV13 {
  return {
    v: 13,
    storageTier: f.storageTier,
    unlocked: [...f.unlocked],
    tiers: { ...f.tiers },
    pots: { ...f.pots },
    boots: f.boots,
    robot: f.robot,
    modules: { ...f.modules },
    slots: f.slots,
    fitted: [...f.fitted],
    orders: f.orders.map((o) => ({ ...o })),
    ordersMade: f.ordersMade,
    delivered: f.delivered,
    tick: f.tickCount,
    stock: { ...f.stock },
    buildings: f.all().map((b) => ({
      kind: b.kind, x: b.x, y: b.y, dir: b.dir, inBuf: [...b.inBuf], outBuf: [...b.outBuf],
      progress: b.progress, slot: b.slot ? { ...b.slot } : null, rr: b.rr, lastSide: b.lastSide, core: b.core, fuel: b.fuel, pick: b.pick,
    })),
  };
}

const isInt = (v: unknown, min: number = 0, max = Number.MAX_SAFE_INTEGER): v is number =>
  typeof v === 'number' && Number.isInteger(v) && v >= min && v <= max;
const isItems = (v: unknown): v is Item[] => Array.isArray(v) && v.length <= 100 && v.every((i) => ITEMS.includes(i as string));

/** Baut eine Fabrik aus gespeicherten Daten; null, wenn sie nicht passen. */
export function deserialize(map: BaseMap, data: unknown): Factory | null {
  if (!data || typeof data !== 'object') return null;
  const d = data as Partial<Omit<SaveV13, 'v'>> & { v?: number };
  if (!isInt(d.v, 1, SAVE_VERSION) || !isInt(d.tick) || !d.stock || typeof d.stock !== 'object' || !Array.isArray(d.buildings)) return null;
  const stock = {} as Stock;
  for (const k of STOCK_KEYS) {
    let n = (d.stock as Record<string, unknown>)[k];
    if (d.v === 1 && k === 'waffenteil' && n === undefined) n = 0;
    if (d.v < 3 && k === 'leuchterz' && n === undefined) n = 0;
    if (d.v < 6 && (k === 'kohle' || k === 'stahl') && n === undefined) n = 0;
    if (d.v < 9 && k === 'glutstein' && n === undefined) n = 0;
    if (d.v < 11 && (k === 'magneterz' || k === 'bauteil') && n === undefined) n = 0;
    if (d.v < 12 && k === 'bernstein' && n === undefined) n = 0;
    if (d.v < 13 && NEW_ITEMS.includes(k) && n === undefined) n = 0;
    if (!isInt(n)) return null;
    stock[k as keyof Stock] = n;
  }
  const f = new Factory(map, stock, false);
  f.tickCount = d.tick;
  if (d.v >= 2) {
    const t = d.tiers as Record<string, unknown> | undefined, p = d.pots as Record<string, unknown> | undefined;
    if (!t || !p || typeof t !== 'object' || typeof p !== 'object') return null;
    for (const g of ['waffe', 'ruestung'] as GearKind[]) {
      // ein Topf füllt sich nie über die Kosten der aktuellen Stufe
      if (!isInt(t[g], 1, MAX_TIER) || !isInt(p[g], 0, forgeCost(g, t[g] as number)?.parts ?? 0)) return null;
      f.tiers[g] = t[g] as number;
      f.pots[g] = p[g] as number;
    }
  }
  if (d.v >= 11) {
    if (!isInt(d.boots, 0, MAX_BOOTS)) return null;
    f.boots = d.boots;
  }
  if (d.v >= 12) {
    if (!isInt(d.robot, 0, MAX_ROBOT)) return null;
    f.robot = d.robot;
  }
  if (d.v >= 13) {
    const m = d.modules as Record<string, unknown> | undefined, fit = d.fitted as unknown;
    if (!m || typeof m !== 'object' || !isInt(d.slots, 1, MAX_SLOTS) || !Array.isArray(fit)) return null;
    for (const id of MODULE_IDS) {
      const level = m[id];
      if (!isInt(level, 0, MAX_MODULE)) return null;
      f.modules[id] = level;
    }
    if (fit.length > d.slots || new Set(fit).size !== fit.length || !fit.every((id) => MODULE_IDS.includes(id) && f.modules[id as ModuleId] > 0)) return null;
    f.slots = d.slots;
    f.fitted = [...fit];
    const o = d.orders as unknown;
    if (!Array.isArray(o) || o.length > ORDER_SLOTS || !o.every(isOrder) || !isInt(d.ordersMade) || !isInt(d.delivered)) return null;
    f.orders = o.map(({ want, n, pay, gain }) => ({ want, n, pay, gain }));
    f.ordersMade = d.ordersMade;
    f.delivered = d.delivered;
  }
  if (d.v >= 5) {
    if (!isInt(d.storageTier, 1, MAX_STORAGE_TIER)) return null;
    f.storageTier = d.storageTier;
  }
  if (d.v >= 4) {
    // Gebiete zuerst, damit die Gebäude darin gültig sind
    const u = d.unlocked as unknown;
    if (!Array.isArray(u) || !u.every((z) => ZONE_IDS.includes(z)) || new Set(u).size !== u.length) return null;
    for (const z of u as ZoneId[]) f.unlocked.add(z);
  }
  let elevators = 0;
  for (const raw of d.buildings as unknown[]) {
    if (!raw || typeof raw !== 'object') return null;
    const s = raw as SavedBuilding;
    if (!KINDS.includes(s.kind) || !isInt(s.x, map.x0) || !isInt(s.y, map.y0) || !isInt(s.dir, 0, 3)) return null;
    if (!isItems(s.inBuf) || !isItems(s.outBuf) || !isInt(s.progress) || !isInt(s.rr) || (s.lastSide !== 0 && s.lastSide !== 1)) return null;
    if (s.outBuf.length > BUFFER_MAX || ITEMS.some((it) => s.inBuf.filter((i) => i === it).length > BUFFER_MAX)) return null;
    const ok = BUF_OK[s.kind] ?? { in: [], out: [] };
    if (!s.inBuf.every((i) => ok.in.includes(i)) || !s.outBuf.every((i) => ok.out.includes(i))) return null;
    // Leuchtkerne gibt es ab Version 7, nur in Maschinen
    const core = d.v >= 7 ? s.core : 0;
    if (!isInt(core, 0, CORE_KINDS.includes(s.kind as Kind) ? MAX_CORE : 0)) return null;
    // Glutstein im Glutofen gibt es ab Version 10
    const fuel = d.v >= 10 ? s.fuel : 0;
    if (!isInt(fuel, 0, s.kind === 'glutofen' ? GLUTOFEN.max : 0)) return null;
    const pick = s.pick ?? null;
    if (pick !== null && (s.kind !== 'ausgabe' || !(PICKS as readonly string[]).includes(pick))) return null;
    const size = s.kind === 'aufzug' ? 2 : BUILD[s.kind].size;
    for (let dy = 0; dy < size; dy++) {
      for (let dx = 0; dx < size; dx++) {
        if (!f.isOpen(s.x + dx, s.y + dy) || f.at(s.x + dx, s.y + dy)) return null;
      }
    }
    if (s.kind !== 'aufzug' && isUnique(s.kind) && f.has(s.kind)) return null;
    let slot: BeltSlot | null = null;
    if (s.slot) {
      if ((s.kind !== 'band' && s.kind !== 'teiler') || !ITEMS.includes(s.slot.item) || !isInt(s.slot.age) || (s.slot.from !== null && !isInt(s.slot.from, 0, 3))) return null;
      slot = { item: s.slot.item, age: s.slot.age, from: s.slot.from };
    }
    if (s.kind === 'aufzug') {
      if (s.x !== map.elevator.x || s.y !== map.elevator.y) return null;
      elevators++;
    }
    const b = f.addBuilding(s.kind, s.x, s.y, s.dir as Dir);
    // bis Version 6 zählte der Fortschritt in ganzen, in Version 7 in halben Takten
    const progress = s.progress * (d.v >= 8 ? 1 : d.v === 7 ? PROGRESS_SCALE / 2 : PROGRESS_SCALE);
    Object.assign(b, { inBuf: [...s.inBuf], outBuf: [...s.outBuf], progress, slot, rr: s.rr, lastSide: s.lastSide, core, fuel, pick });
  }
  return elevators === 1 ? f : null;
}

/** localStorage, falls vorhanden und benutzbar. */
export function safeStorage(): Storage | null {
  try {
    const s = globalThis.localStorage;
    if (!s) return null;
    s.getItem(SAVE_KEY);
    return s;
  } catch {
    return null;
  }
}

export function loadSave(s: Storage | null): unknown {
  if (!s) return null;
  try {
    const raw = s.getItem(SAVE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function writeSave(s: Storage | null, f: Factory): void {
  if (!s) return;
  try { s.setItem(SAVE_KEY, JSON.stringify(serialize(f))); } catch { /* Speicher voll oder gesperrt */ }
}

export function clearSave(s: Storage | null): void {
  if (!s) return;
  try { s.removeItem(SAVE_KEY); } catch { /* egal */ }
}
