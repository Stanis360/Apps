import { type BaseMap, type OreKind, type ZoneId, ZONES, inMap, isBuildable, oreAt, tileIndex, zoneAt } from './baseMap';
import { DRILLS, DRILL_ZONE, isDrill, type DrillKind } from './drills';
import { GLUTOFEN } from './glutofen';
import { MONTAGEWERK, bootsCost } from './montagewerk';
import { ROBOTERWERK, robotCost } from './roboterwerk';
import { AUSGABE } from './dispenser';
import { HANDELSPOSTEN, ORDER_SLOTS, makeOrder, orderGain, type Order } from './orders';
import { LABOR, emptyModules, moduleCost, slotCost, type ModuleId, type ModuleLevels } from './modules';

/** 0 rechts, 1 unten, 2 links, 3 oben */
export type Dir = 0 | 1 | 2 | 3;
export const DX = [1, 0, -1, 0] as const;
export const DY = [0, 1, 0, -1] as const;

export type Item = 'eisenerz' | 'kupfererz' | 'eisenbarren' | 'kupferbarren' | 'waffenteil' | 'kohle' | 'stahl' | 'titanerz' | 'quarz' | 'titanbarren' | 'glas' | 'schaltkreis' | 'titanstahl';
export type StockItem = Item | 'kristallerz' | 'leuchterz' | 'glutstein' | 'magneterz' | 'bauteil' | 'bernstein';
export type Stock = Record<StockItem, number>;
export type Kind = 'band' | 'mine' | 'schmelze' | 'lager' | 'werkbank' | 'waffenschmiede' | 'ruestungsschmiede' | 'hochofen' | 'kessel' | 'generator' | 'glutofen' | 'montagewerk' | 'roboterwerk' | 'teiler' | 'kreuzung' | 'elektronikwerk' | 'legierungsofen' | 'labor' | 'handelsposten' | 'ausgabe' | DrillKind;
export type GearKind = 'waffe' | 'ruestung';
export const MAX_TIER = 9;
/** Ab dieser Stufe kostet die nächste Bauteile statt Teile aus dem Topf der Schmiede. */
export const PART_TIER = 7;

export const TICK_MS = 100;
export const BELT_TICKS = 4;
export const MINE_TICKS = 20;
export const SMELT_TICKS = 20;
export const BUFFER_MAX = 10;
export const WORKBENCH_TICKS = 30;
/** Rezept der Werkbank: 2 Eisenbarren + 1 Kupferbarren → 1 Waffenteil. */
export const WORKBENCH_RECIPE = { eisenbarren: 2, kupferbarren: 1 } as const;
export const HOCHOFEN_TICKS = 40;
export const ELEKTRONIK_TICKS = 50;
export const LEGIERUNG_TICKS = 60;
/** Fortschritt zählt in 1/200 Takten: Leuchtkerne, Sternenbaum und voller Strom gehen genau auf, Strommangel wird gerundet. */
export const PROGRESS_SCALE = 200;
/** Fortschritt je Takt ohne Kern, mit Leuchtkern I, II und mit Glutkern. */
const CORE_STEP = [200, 300, 400, 500] as const;
/** Voller Strom bringt so viel vom Grundtempo dazu. */
export const POWER_BONUS = 0.5;
/** Leistung eines Dampfgenerators in Megawatt; jede arbeitende Maschine braucht 1 MW. */
export const GENERATOR_MW = 6;
/** So viele Dampfgeneratoren versorgt ein Heizkessel. */
export const KESSEL_GENERATORS = 2;
/** Brenndauer einer Kohle im voll ausgelasteten Heizkessel. */
export const KESSEL_TICKS = 20;
/** Über so viele Takte wird der angezeigte Bedarf gehalten, damit die Zahl nicht flackert. */
const NEED_WINDOW = 20;
/** Wie viel schneller eine Maschine mit Kern arbeitet. */
export const CORE_SPEED = CORE_STEP.map((s) => s / CORE_STEP[0]);
/** Sekunden je Teil, mit Leuchtkern und Strom (power: 0 … POWER_BONUS) entsprechend weniger. */
export function machineSeconds(ticks: number, core: number, boost = 1, power = 0): number {
  return (ticks * TICK_MS) / 1000 / ((CORE_SPEED[core] ?? 1) + power) / boost;
}
export const MAX_CORE = 3;
/** Preis des nächsten Kerns: zwei Leuchtkerne, dann der Glutkern; null ab der Höchststufe. */
const CORE_COST: { item: 'leuchterz' | 'glutstein'; n: number }[] = [{ item: 'leuchterz', n: 10 }, { item: 'leuchterz', n: 25 }, { item: 'glutstein', n: 15 }];
export function coreCost(core: number): { item: 'leuchterz' | 'glutstein'; n: number } | null {
  return CORE_COST[core] ?? null;
}
/** Maschinen, die einen Leuchtkern aufnehmen; genau diese laufen mit Strom schneller. */
export const CORE_KINDS: readonly Kind[] = ['mine', 'schmelze', 'werkbank', 'hochofen', 'elektronikwerk', 'legierungsofen'];
/** Rezept des Hochofens: 1 Eisenbarren + 1 Kohle → 1 Stahl. */
export const HOCHOFEN_RECIPE = { eisenbarren: 1, kohle: 1 } as const;

/** Maschinen, die Zutaten vom Band zu einem neuen Teil verarbeiten. */
export type ProducerKind = 'werkbank' | 'hochofen' | 'elektronikwerk' | 'legierungsofen';
export const PRODUCERS: Record<ProducerKind, { recipe: Partial<Record<Item, number>>; out: Item; ticks: number }> = {
  werkbank: { recipe: WORKBENCH_RECIPE, out: 'waffenteil', ticks: WORKBENCH_TICKS },
  hochofen: { recipe: HOCHOFEN_RECIPE, out: 'stahl', ticks: HOCHOFEN_TICKS },
  elektronikwerk: { recipe: { kupferbarren: 2, glas: 1 }, out: 'schaltkreis', ticks: ELEKTRONIK_TICKS },
  legierungsofen: { recipe: { titanbarren: 1, stahl: 1 }, out: 'titanstahl', ticks: LEGIERUNG_TICKS },
};
export const isProducer = (kind: string): kind is ProducerKind => kind in PRODUCERS;

export const BUILD: Record<Kind, { size: 1 | 2; cost: Partial<Stock> }> = {
  band: { size: 1, cost: { eisenbarren: 1 } },
  mine: { size: 2, cost: { eisenbarren: 8 } },
  schmelze: { size: 2, cost: { eisenbarren: 10 } },
  lager: { size: 2, cost: { eisenbarren: 10 } },
  werkbank: { size: 2, cost: { eisenbarren: 10, kupferbarren: 5 } },
  waffenschmiede: { size: 2, cost: { eisenbarren: 20, kupferbarren: 10 } },
  ruestungsschmiede: { size: 2, cost: { eisenbarren: 20, kupferbarren: 10 } },
  hochofen: { size: 2, cost: { eisenbarren: 30, kupferbarren: 10 } },
  kessel: { size: 2, cost: { eisenbarren: 15, kupferbarren: 5 } },
  generator: { size: 2, cost: { eisenbarren: 15, kupferbarren: 10 } },
  glutofen: { size: 2, cost: GLUTOFEN.cost },
  montagewerk: { size: 2, cost: MONTAGEWERK.cost },
  bohrer1: { size: 2, cost: DRILLS.bohrer1.cost },
  bohrer2: { size: 2, cost: DRILLS.bohrer2.cost },
  bohrer3: { size: 2, cost: DRILLS.bohrer3.cost },
  roboterwerk: { size: 2, cost: ROBOTERWERK.cost },
  teiler: { size: 1, cost: { eisenbarren: 4 } },
  kreuzung: { size: 1, cost: { eisenbarren: 4 } },
  elektronikwerk: { size: 2, cost: { eisenbarren: 30, kupferbarren: 20 } },
  legierungsofen: { size: 2, cost: { eisenbarren: 40, stahl: 15 } },
  labor: { size: 2, cost: LABOR.cost },
  handelsposten: { size: 2, cost: HANDELSPOSTEN.cost },
  ausgabe: { size: 2, cost: AUSGABE.cost },
};

/** Davon steht höchstens eins (Bohrer: je Art eins). */
export const isUnique = (kind: string) => kind === 'glutofen' || kind === 'montagewerk' || kind === 'roboterwerk' || kind === 'labor' || kind === 'handelsposten' || isDrill(kind);

/** Takte je Stück bei so vielen Stück pro Minute. */
export const drillTicks = (perMin: number) => Math.round(60000 / TICK_MS / perMin);

/** Welche Schmiede gehört zu welcher Ausrüstung, und was sammelt sie? */
export const FORGES: Record<GearKind, { kind: Kind; item: Item; base: number }> = {
  waffe: { kind: 'waffenschmiede', item: 'waffenteil', base: 10 },
  ruestung: { kind: 'ruestungsschmiede', item: 'eisenbarren', base: 15 },
};

/** Kosten von Stufe tier auf tier + 1; null ab der Höchststufe. */
export function forgeCost(g: GearKind, tier: number): { parts: number; crystal: number; steel: number; glut: number; bauteile: number } | null {
  if (tier >= MAX_TIER) return null;
  const f = 1.6 ** (tier - 1);
  if (tier >= PART_TIER) return { parts: 0, crystal: Math.round(10 * f), steel: 0, glut: 0, bauteile: 20 * 2 ** (tier - PART_TIER) };
  return { parts: Math.round(FORGES[g].base * f), crystal: Math.round(10 * f), steel: tier >= 3 ? 15 * 2 ** (tier - 3) : 0, glut: tier >= 5 ? 40 * 2 ** (tier - 5) : 0, bauteile: 0 };
}

/** Wirkung der Ausrüstung im Einsatz. */
export function gearBonus(tiers: Record<GearKind, number>): { damageMult: number; hpBonus: number } {
  return { damageMult: 1 + 0.2 * (tiers.waffe - 1), hpBonus: 20 * (tiers.ruestung - 1) };
}

export const MAX_STORAGE_TIER = 5;
/** Platz je Sorte (Erz, Barren, Waffenteile) auf einer Lager-Stufe: 100, 200, 400, 800, 1600. */
export function storageCap(tier: number): number {
  return 100 * 2 ** (tier - 1);
}
/** Kristallerz für die nächste Lager-Stufe; null ab der Höchststufe. */
export function storageUpgradeCost(tier: number): number | null {
  return tier >= MAX_STORAGE_TIER ? null : 20 * 2 ** (tier - 1);
}
/** Stahl für die nächste Lager-Stufe: erst Stufe 4 und 5 brauchen welchen. */
export function storageSteelCost(tier: number): number {
  return tier >= 3 && tier < MAX_STORAGE_TIER ? 20 * 2 ** (tier - 3) : 0;
}
/** Was nur aus Einsätzen kommt, ist nicht begrenzt. */
export const UNCAPPED: StockItem[] = ['kristallerz', 'leuchterz', 'glutstein', 'magneterz', 'bauteil', 'bernstein'];

const forgeOf = (kind: Kind | 'aufzug'): GearKind | null =>
  kind === 'waffenschmiede' ? 'waffe' : kind === 'ruestungsschmiede' ? 'ruestung' : null;

export const START_STOCK: Readonly<Stock> = Object.freeze({ eisenbarren: 60, kupferbarren: 20, kristallerz: 0, eisenerz: 0, kupfererz: 0, waffenteil: 0, leuchterz: 0, glutstein: 0, magneterz: 0, bauteil: 0, bernstein: 0, kohle: 0, stahl: 0, titanerz: 0, quarz: 0, titanbarren: 0, glas: 0, schaltkreis: 0, titanstahl: 0 });

export interface BeltSlot { item: Item; age: number; from: Dir | null }

export interface Building {
  id: number;
  kind: Kind | 'aufzug';
  x: number;
  y: number;
  /** Beim Teiler: Richtung des letzten Teils, das hineinkam. */
  dir: Dir;
  size: 1 | 2;
  slot: BeltSlot | null;
  inBuf: Item[];
  outBuf: Item[];
  progress: number;
  rr: number;
  lastSide: 0 | 1;
  /** Kern: 0 keiner, 1 und 2 Leuchtkern, 3 Glutkern. */
  core: number;
  /** Glutstein im Glutofen, sonst 0. */
  fuel: number;
  /** Ware, die eine Ausgabe aus dem Lager holt; null = aus. */
  pick: Item | null;
}

function count(items: Item[], item: Item): number {
  let n = 0;
  for (const i of items) if (i === item) n++;
  return n;
}

/** Nimmt n Stück einer Sorte aus der Liste (die ersten zuerst). */
function take(items: Item[], item: Item, n: number) {
  for (let i = 0; i < items.length && n > 0; ) {
    if (items[i] === item) { items.splice(i, 1); n--; } else i++;
  }
}

const SMELT: Partial<Record<Item, Item>> = { eisenerz: 'eisenbarren', kupfererz: 'kupferbarren', titanerz: 'titanbarren', quarz: 'glas' };

/** Welches Erz fördert die Mine? Mehrheit der Erzfelder darunter, bei Gleichstand Eisen, dann Kupfer. */
export function mineOre(f: Factory, b: Building): OreKind {
  const n: Record<OreKind, number> = { eisen: 0, kupfer: 0, kohle: 0, titan: 0, quarz: 0 };
  for (let dy = 0; dy < b.size; dy++) {
    for (let dx = 0; dx < b.size; dx++) {
      const o = oreAt(f.map, b.x + dx, b.y + dy);
      if (o) n[o]++;
    }
  }
  return (['eisen', 'kupfer', 'kohle', 'titan', 'quarz'] as OreKind[]).reduce((best, k) => (n[k] > n[best] ? k : best), 'eisen');
}
/** Was die Mine aus dem Erzfeld holt. */
export const MINED: Record<OreKind, Item> = { eisen: 'eisenerz', kupfer: 'kupfererz', kohle: 'kohle', titan: 'titanerz', quarz: 'quarz' };

export type PlaceCheck = { ok: true } | { ok: false; reason: 'rand' | 'gesperrt' | 'belegt' | 'keinErz' | 'zuTeuer' | 'nurOst' | 'schonDa' };
export type StorageCheck = { ok: true } | { ok: false; reason: 'maxStufe' | 'zuTeuer' };
export type CoreCheck = { ok: true } | { ok: false; reason: 'keineMaschine' | 'maxStufe' | 'zuTeuer' };
export type FuelCheck = { ok: true } | { ok: false; reason: 'keinOfen' | 'voll' | 'zuTeuer' };
export type PartCheck = { ok: true } | { ok: false; reason: 'keinWerk' | 'maxStufe' | 'zuTeuer' };
export type ZoneCheck = { ok: true } | { ok: false; reason: 'schonFrei' | 'erstNachbar' | 'zuTeuer' };

export class Factory {
  readonly map: BaseMap;
  stock: Stock;
  tickCount = 0;
  tiers: Record<GearKind, number> = { waffe: 1, ruestung: 1 };
  pots: Record<GearKind, number> = { waffe: 0, ruestung: 0 };
  /** Stufe der Stiefel, 0 = keine. */
  boots = 0;
  /** Stufe des Grubenroboters, 0 = keiner. */
  robot = 0;
  /** Stufen der Module aus dem Labor, 0 = noch nicht gebaut. */
  modules: ModuleLevels = emptyModules();
  /** Steckplätze für Module und was darin steckt. */
  slots = 1;
  fitted: ModuleId[] = [];
  /** Offene Aufträge am Handelsposten, wie viele es schon gab und wie viele geliefert sind. */
  orders: Order[] = [];
  ordersMade = 0;
  delivered = 0;
  /** Lager-Stufe, gilt für alle Lager zusammen. */
  storageTier = 1;
  /** Freigekaufte Gebiete. */
  unlocked = new Set<ZoneId>();
  /** Takte je Bandfeld und Tempo der Maschinen; der Sternenbaum macht beides schneller. */
  beltTicks = BELT_TICKS;
  machineBoost = 1;
  /** Verfügbare Leistung in MW. */
  powerCap = 0;
  /** Leistung in MW, die der Glutofen gerade liefert. */
  glutLoad = 0;
  /** Leistung in MW, die das Montagewerk gerade bekommt; 0 = es steht. */
  assembly = 0;
  /** Gebrauchte Leistung in MW zum Anzeigen: Spitze der letzten Takte. */
  powerNeed = 0;
  /** Tempo-Bonus durch Strom in diesem Takt, 0 … POWER_BONUS, mit Glutofen bis zum Doppelten. */
  powerBonus = 0;
  /** Dampfgeneratoren, die gerade Dampf haben, und der Heizkessel dazu. */
  steam = new Map<Building, Building>();
  /** Maschinen, die in diesem Takt gearbeitet haben. */
  private working = 0;
  private needPeak = 0;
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
    if (!inMap(this.map, x, y)) return undefined;
    const id = this.grid[tileIndex(this.map, x, y)];
    return id ? this.byId.get(id) : undefined;
  }

  all(): Building[] {
    return [...this.byId.values()];
  }

  check(kind: Kind, x: number, y: number, _dir: Dir): PlaceCheck {
    const s = BUILD[kind].size;
    let ore = false;
    for (let dy = 0; dy < s; dy++) {
      for (let dx = 0; dx < s; dx++) if (!isBuildable(this.map, x + dx, y + dy)) return { ok: false, reason: 'rand' };
    }
    if (isDrill(kind)) {
      for (let dy = 0; dy < s; dy++) {
        for (let dx = 0; dx < s; dx++) if (zoneAt(this.map, x + dx, y + dy)?.id !== DRILL_ZONE) return { ok: false, reason: 'nurOst' };
      }
    }
    if (isUnique(kind) && this.has(kind)) return { ok: false, reason: 'schonDa' };
    for (let dy = 0; dy < s; dy++) {
      for (let dx = 0; dx < s; dx++) {
        if (!this.isOpen(x + dx, y + dy)) return { ok: false, reason: 'gesperrt' };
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

  /** Steht mindestens ein Gebäude dieser Art? */
  has(kind: Kind): boolean {
    for (const b of this.byId.values()) if (b.kind === kind) return true;
    return false;
  }

  /** Platz je Sorte auf der aktuellen Lager-Stufe. */
  capacity(): number {
    return storageCap(this.storageTier);
  }

  /** Nimmt das Lager von dieser Sorte nichts mehr an? */
  isFull(item: StockItem): boolean {
    return !UNCAPPED.includes(item) && this.stock[item] >= this.capacity();
  }

  storageStatus(): StorageCheck {
    const cost = storageUpgradeCost(this.storageTier);
    if (cost === null) return { ok: false, reason: 'maxStufe' };
    if (this.stock.kristallerz < cost || this.stock.stahl < storageSteelCost(this.storageTier)) return { ok: false, reason: 'zuTeuer' };
    return { ok: true };
  }

  /** Lager eine Stufe höher: doppelt so viel Platz je Sorte. */
  upgradeStorage(): StorageCheck {
    const c = this.storageStatus();
    if (!c.ok) return c;
    this.stock.kristallerz -= storageUpgradeCost(this.storageTier)!;
    this.stock.stahl -= storageSteelCost(this.storageTier);
    this.storageTier++;
    this.onChange?.();
    return c;
  }

  isUnlocked(id: ZoneId): boolean {
    return this.unlocked.has(id);
  }

  /** Bebaubar und nicht in einem gesperrten Gebiet. */
  isOpen(x: number, y: number): boolean {
    if (!isBuildable(this.map, x, y)) return false;
    const z = zoneAt(this.map, x, y);
    return !z || this.unlocked.has(z.id);
  }

  /** Kann das Gebiet jetzt gekauft werden? */
  zoneStatus(id: ZoneId): ZoneCheck {
    const z = ZONES.find((q) => q.id === id)!;
    if (this.unlocked.has(id)) return { ok: false, reason: 'schonFrei' };
    if (z.needs.length && !z.needs.some((n) => this.unlocked.has(n))) return { ok: false, reason: 'erstNachbar' };
    if (this.stock[z.cost.item] < z.cost.n) return { ok: false, reason: 'zuTeuer' };
    return { ok: true };
  }

  /** Kauft ein Gebiet mit Erz aus dem Lager frei. */
  buyZone(id: ZoneId): ZoneCheck {
    const c = this.zoneStatus(id);
    if (!c.ok) return c;
    const z = ZONES.find((q) => q.id === id)!;
    this.stock[z.cost.item] -= z.cost.n;
    this.unlocked.add(id);
    this.onChange?.();
    return c;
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
    for (let c = 0; c < b.core; c++) this.stock[coreCost(c)!.item] += coreCost(c)!.n;
    // Der angebrannte Glutstein ist verloren
    this.stock.glutstein += Math.max(0, b.fuel - (b.progress > 0 ? 1 : 0));
    this.forEachTile(b, (i) => { this.grid[i] = 0; });
    this.byId.delete(b.id);
    const g = forgeOf(b.kind);
    if (g && !this.all().some((o) => o.kind === b.kind)) {
      this.stock[FORGES[g].item] += this.pots[g];
      this.pots[g] = 0;
    }
    this.onChange?.();
    return true;
  }

  /** Kann in die Maschine auf diesem Feld jetzt ein (weiterer) Kern? */
  coreStatus(x: number, y: number): CoreCheck {
    const b = this.at(x, y);
    if (!b || !CORE_KINDS.includes(b.kind as Kind)) return { ok: false, reason: 'keineMaschine' };
    const cost = coreCost(b.core);
    if (cost === null) return { ok: false, reason: 'maxStufe' };
    if (this.stock[cost.item] < cost.n) return { ok: false, reason: 'zuTeuer' };
    return { ok: true };
  }

  /** Setzt den nächsten Kern ein. */
  addCore(x: number, y: number): CoreCheck {
    const c = this.coreStatus(x, y);
    if (!c.ok) return c;
    const b = this.at(x, y)!, cost = coreCost(b.core)!;
    this.stock[cost.item] -= cost.n;
    b.core++;
    this.onChange?.();
    return c;
  }

  /** Passt eine Ladung Glutstein in den Glutofen auf diesem Feld, und liegt sie im Lager? */
  fuelStatus(x: number, y: number): FuelCheck {
    const b = this.at(x, y);
    if (b?.kind !== 'glutofen') return { ok: false, reason: 'keinOfen' };
    if (b.fuel + GLUTOFEN.load > GLUTOFEN.max) return { ok: false, reason: 'voll' };
    if (this.stock.glutstein < GLUTOFEN.load) return { ok: false, reason: 'zuTeuer' };
    return { ok: true };
  }

  /** Legt eine Ladung Glutstein aus dem Lager in den Glutofen. */
  addFuel(x: number, y: number): FuelCheck {
    const c = this.fuelStatus(x, y);
    if (!c.ok) return c;
    this.stock.glutstein -= GLUTOFEN.load;
    this.at(x, y)!.fuel += GLUTOFEN.load;
    this.onChange?.();
    return c;
  }

  /** Kann die nächste Stufe jetzt geschmiedet werden? Von selbst passiert das nie: Kristallerz verteilt der Spieler. */
  tierStatus(g: GearKind): PartCheck {
    const cost = forgeCost(g, this.tiers[g]);
    if (!cost) return { ok: false, reason: 'maxStufe' };
    if (!this.has(FORGES[g].kind)) return { ok: false, reason: 'keinWerk' };
    const s = this.stock;
    if (this.pots[g] < cost.parts || s.bauteil < cost.bauteile || s.kristallerz < cost.crystal || s.stahl < cost.steel || s.glutstein < cost.glut) return { ok: false, reason: 'zuTeuer' };
    return { ok: true };
  }

  buyTier(g: GearKind): PartCheck {
    const c = this.tierStatus(g);
    if (!c.ok) return c;
    const cost = forgeCost(g, this.tiers[g])!;
    this.pots[g] -= cost.parts;
    this.stock.bauteil -= cost.bauteile;
    this.stock.kristallerz -= cost.crystal;
    this.stock.stahl -= cost.steel;
    this.stock.glutstein -= cost.glut;
    this.tiers[g]++;
    this.onChange?.();
    return c;
  }

  /** Kann das Montagewerk jetzt die nächste Stufe der Stiefel bauen? */
  bootsStatus(): PartCheck {
    const cost = bootsCost(this.boots);
    if (cost === null) return { ok: false, reason: 'maxStufe' };
    if (!this.has('montagewerk')) return { ok: false, reason: 'keinWerk' };
    return this.stock.bauteil < cost ? { ok: false, reason: 'zuTeuer' } : { ok: true };
  }

  buyBoots(): PartCheck {
    const c = this.bootsStatus();
    if (!c.ok) return c;
    this.stock.bauteil -= bootsCost(this.boots)!;
    this.boots++;
    this.onChange?.();
    return c;
  }

  /** Kann das Roboterwerk jetzt die nächste Stufe des Grubenroboters bauen? */
  robotStatus(): PartCheck {
    const cost = robotCost(this.robot);
    if (!cost) return { ok: false, reason: 'maxStufe' };
    if (!this.has('roboterwerk')) return { ok: false, reason: 'keinWerk' };
    return this.stock.bauteil < cost.bauteil || this.stock.bernstein < cost.bernstein ? { ok: false, reason: 'zuTeuer' } : { ok: true };
  }

  buyRobot(): PartCheck {
    const c = this.robotStatus();
    if (!c.ok) return c;
    const cost = robotCost(this.robot)!;
    this.stock.bauteil -= cost.bauteil;
    this.stock.bernstein -= cost.bernstein;
    this.robot++;
    this.onChange?.();
    return c;
  }

  private affords(cost: Partial<Stock>): boolean {
    return (Object.entries(cost) as [StockItem, number][]).every(([k, n]) => this.stock[k] >= n);
  }

  private pay(cost: Partial<Stock>) {
    for (const [k, n] of Object.entries(cost) as [StockItem, number][]) this.stock[k] -= n;
  }

  /** Füllt freie Plätze mit neuen Aufträgen; ohne Handelsposten passiert nichts. */
  refillOrders(bosses: readonly number[]) {
    if (!this.has('handelsposten')) return;
    while (this.orders.length < ORDER_SLOTS) this.orders.push(makeOrder(this, this.ordersMade++, bosses, this.orders.map((o) => o.want)));
    this.onChange?.();
  }

  /** Liefert einen Auftrag aus dem Lager; false, wenn Ware oder Handelsposten fehlt. */
  deliver(i: number): boolean {
    const o = this.orders[i];
    if (!o || !this.has('handelsposten') || this.stock[o.want] < o.n) return false;
    this.stock[o.want] -= o.n;
    this.stock[o.pay] += orderGain(o, this.delivered);
    this.delivered++;
    this.orders.splice(i, 1);
    this.onChange?.();
    return true;
  }

  /** Lehnt einen Auftrag ab; der Platz füllt sich nach dem nächsten Einsatz. */
  declineOrder(i: number) {
    this.orders.splice(i, 1);
    this.onChange?.();
  }

  private labStatus(cost: Partial<Stock> | null): PartCheck {
    if (!cost) return { ok: false, reason: 'maxStufe' };
    if (!this.has('labor')) return { ok: false, reason: 'keinWerk' };
    return this.affords(cost) ? { ok: true } : { ok: false, reason: 'zuTeuer' };
  }

  /** Kann das Labor jetzt die nächste Stufe dieses Moduls bauen? */
  moduleStatus(id: ModuleId): PartCheck {
    return this.labStatus(moduleCost(this.modules[id]));
  }

  /** Baut die nächste Stufe; ein neues Modul kommt gleich in einen freien Steckplatz. */
  buyModule(id: ModuleId): PartCheck {
    const c = this.moduleStatus(id);
    if (!c.ok) return c;
    this.pay(moduleCost(this.modules[id])!);
    if (++this.modules[id] === 1 && this.fitted.length < this.slots) this.fitted.push(id);
    this.onChange?.();
    return c;
  }

  slotStatus(): PartCheck {
    return this.labStatus(slotCost(this.slots));
  }

  buySlot(): PartCheck {
    const c = this.slotStatus();
    if (!c.ok) return c;
    this.pay(slotCost(this.slots)!);
    this.slots++;
    this.onChange?.();
    return c;
  }

  /** Setzt ein Modul ein oder nimmt es heraus, kostenlos; false, wenn es fehlt oder kein Platz ist. */
  toggleModule(id: ModuleId): boolean {
    if (this.fitted.includes(id)) this.fitted = this.fitted.filter((m) => m !== id);
    else if (this.modules[id] > 0 && this.fitted.length < this.slots) this.fitted.push(id);
    else return false;
    this.onChange?.();
    return true;
  }

  /** Legt ein Teil auf ein leeres Band. */
  putOnBelt(x: number, y: number, item: Item, from: Dir | null = null): boolean {
    const b = this.at(x, y);
    if (!b || b.kind !== 'band' || b.slot) return false;
    b.slot = { item, age: 0, from };
    return true;
  }

  beltItems(): number {
    let n = 0;
    for (const b of this.byId.values()) if (b.slot) n++;
    return n;
  }

  tick(): void {
    this.tickCount++;
    this.runPower();
    const belts: Building[] = [];
    for (const b of this.byId.values()) {
      if (b.kind === 'band') belts.push(b);
      else if (b.kind === 'teiler') {
        this.runSplitter(b);
        if (b.slot) b.slot.age++;
      } else if (b.kind === 'mine' || b.kind === 'schmelze' || isProducer(b.kind)) this.runMachine(b);
      else if (b.kind === 'ausgabe') this.runDispenser(b);
      else if (b.kind === 'montagewerk') this.runAssembly(b);
      else if (isDrill(b.kind)) this.runDrill(b, b.kind);
    }
    for (const b of belts) if (b.slot) b.slot.age++;
    // 0 offen, 1 in Arbeit, 2 fertig. Auflösung von vorne nach hinten, damit volle Linien gemeinsam aufrücken.
    const state = new Map<number, number>();
    for (const b of belts) if (b.slot && !state.has(b.id)) this.moveBelt(b, state);
    this.fillWeaponPot();
  }

  /** Waffenteile, die im Lager liegen, holt sich die Waffenschmiede selbst (Eisenbarren nicht: die sind Baumaterial). */
  private fillWeaponPot() {
    const cost = forgeCost('waffe', this.tiers.waffe);
    if (!cost || this.stock.waffenteil === 0 || !this.has(FORGES.waffe.kind)) return;
    const take = Math.min(this.stock.waffenteil, Math.max(0, cost.parts - this.pots.waffe));
    this.stock.waffenteil -= take;
    this.pots.waffe += take;
  }

  /** Kraftwerk: Dampf verteilen, Tempo-Bonus aus Angebot und Bedarf bestimmen, Kohle und Glutstein verbrennen. */
  private runPower() {
    // Bedarf aus dem letzten Takt: wer gearbeitet hat, braucht 1 MW
    const need = this.working;
    this.working = 0;
    let oven: Building | null = null;
    let assembler = false;
    for (const b of this.byId.values()) {
      if (b.kind === 'glutofen' && b.fuel > 0) oven = b;
      else if (b.kind === 'montagewerk') assembler = this.assemblyMissing(b).length === 0;
    }
    // Brennt der Glutofen, darf jede Maschine mehr ziehen
    const limit = oven ? GLUTOFEN.machineMw : 1;
    const wanted = need * limit + (assembler ? MONTAGEWERK.mw : 0);
    this.needPeak = Math.max(this.needPeak, wanted);
    this.powerNeed = Math.max(this.powerNeed, wanted);
    if (this.tickCount % NEED_WINDOW === 0) {
      this.powerNeed = this.needPeak;
      this.needPeak = 0;
    }
    this.steam = this.steamSupply((k) => k.inBuf.length > 0);
    const coalCap = this.steam.size * GENERATOR_MW;
    const glutCap = oven ? GLUTOFEN.mw : 0;
    this.powerCap = coalCap + glutCap;
    // Das Montagewerk kommt zuerst dran: erst Kohle, die keiner braucht, dann Glutofen, dann die Kohle der Maschinen
    this.assembly = assembler ? Math.min(MONTAGEWERK.mw, this.powerCap) : 0;
    const spare = Math.min(this.assembly, Math.max(0, coalCap - need));
    const fromGlut = Math.min(this.assembly - spare, glutCap);
    const fromCoal = this.assembly - fromGlut;
    // Kohle deckt höchstens das erste MW je Maschine, der Glutofen den Rest
    const n = Math.max(1, need), coal = Math.min(coalCap - fromCoal, n);
    const glut = Math.min(glutCap - fromGlut, n * limit - coal);
    this.powerBonus = (POWER_BONUS * (coal + glut)) / n;
    this.glutLoad = fromGlut + (need === 0 ? 0 : glut);
    if (oven && this.glutLoad > 0) {
      oven.progress += this.glutLoad; // in MW-Takten
      if (oven.progress >= GLUTOFEN.mw * GLUTOFEN.stoneTicks) {
        oven.progress -= GLUTOFEN.mw * GLUTOFEN.stoneTicks;
        oven.fuel--;
      }
    }
    const burnt = fromCoal + (need === 0 ? 0 : coal);
    if (burnt === 0) return;
    // Verbrannt wird nur, was gebraucht wird, auf alle Dampfgeneratoren gleich verteilt
    const share = Math.round((PROGRESS_SCALE / KESSEL_GENERATORS) * (burnt / coalCap));
    for (const k of this.steam.values()) k.progress += share;
    for (const k of new Set(this.steam.values())) {
      if (k.progress < KESSEL_TICKS * PROGRESS_SCALE) continue;
      k.progress -= KESSEL_TICKS * PROGRESS_SCALE;
      k.inBuf.shift();
    }
  }

  /** Teilt Dampfgeneratoren den angrenzenden Heizkesseln zu, so dass möglichst viele Dampf haben. */
  private steamSupply(fired: (kessel: Building) => boolean): Map<Building, Building> {
    const of = new Map<Building, Building>();
    const load = new Map<Building, Building[]>();
    // Ist ein Kessel voll, darf ein anderer Generator auf einen freien Kessel ausweichen
    const assign = (g: Building, seen: Set<Building>): boolean => {
      for (const k of this.neighbors(g)) {
        if (k.kind !== 'kessel' || seen.has(k) || !fired(k)) continue;
        seen.add(k);
        const list = load.get(k) ?? [];
        load.set(k, list);
        const free = list.length < KESSEL_GENERATORS ? list.length : list.findIndex((o) => assign(o, seen));
        if (free < 0) continue;
        list[free] = g;
        of.set(g, k);
        return true;
      }
      return false;
    };
    for (const b of this.byId.values()) if (b.kind === 'generator') assign(b, new Set());
    return of;
  }

  /** Gebäude, die mit einer Kante anliegen (nicht nur über Eck). */
  neighbors(b: Building): Building[] {
    const res = new Set<Building>();
    for (let k = 0; k < b.size; k++) {
      for (const [x, y] of [[b.x + b.size, b.y + k], [b.x + k, b.y + b.size], [b.x - 1, b.y + k], [b.x + k, b.y - 1]]) {
        const o = this.at(x, y);
        if (o) res.add(o);
      }
    }
    return [...res];
  }

  /** Steht ein Kraftwerksteil? Dann zeigt die Basis den Strom an. */
  hasPowerPlant(): boolean {
    for (const b of this.byId.values()) if (b.kind === 'kessel' || b.kind === 'generator' || b.kind === 'glutofen' || b.kind === 'montagewerk') return true;
    return false;
  }

  /** Ein Arbeitstakt; true, wenn ein Teil fertig ist (Überschuss zählt fürs nächste). */
  private work(b: Building, ticks: number): boolean {
    this.working++;
    b.progress += Math.round(((CORE_STEP[b.core] ?? CORE_STEP[0]) + this.powerBonus * PROGRESS_SCALE) * this.machineBoost);
    if (b.progress < ticks * PROGRESS_SCALE) return false;
    b.progress -= ticks * PROGRESS_SCALE;
    return true;
  }

  /** Was dem Montagewerk fürs nächste Bauteil fehlt. */
  assemblyMissing(b: Building): StockItem[] {
    return [...recipeMissing(b), ...(this.stock.magneterz < MONTAGEWERK.magneterz ? ['magneterz' as const] : [])];
  }

  /** Montagewerk: so schnell, wie Strom da ist; fertige Bauteile gehen direkt ins Lager. */
  private runAssembly(b: Building) {
    if (this.assembly === 0 || this.assemblyMissing(b).length) return;
    b.progress += Math.round((PROGRESS_SCALE * this.assembly * this.machineBoost) / MONTAGEWERK.mw);
    if (b.progress < MONTAGEWERK.ticks * PROGRESS_SCALE) return;
    b.progress -= MONTAGEWERK.ticks * PROGRESS_SCALE;
    take(b.inBuf, 'stahl', MONTAGEWERK.recipe.stahl);
    this.stock.magneterz -= MONTAGEWERK.magneterz;
    this.stock.bauteil++;
  }

  /** Bohrer: festes Tempo, ohne Strom und Band; der Fund geht direkt ins Lager. */
  private runDrill(b: Building, kind: DrillKind) {
    const { item, perMin } = DRILLS[kind];
    if (++b.progress < drillTicks(perMin)) return;
    b.progress = 0;
    // Glutstein geht zuerst in den Glutofen, solange dort Platz ist
    const oven = item === 'glutstein' ? this.all().find((o) => o.kind === 'glutofen' && o.fuel < GLUTOFEN.max) : undefined;
    if (oven) oven.fuel++;
    else this.stock[item]++;
  }

  /** Stellt ein, was die Ausgabe holt; was noch darin liegt, geht zurück ins Lager. */
  setPick(x: number, y: number, item: Item | null) {
    const b = this.at(x, y);
    if (b?.kind !== 'ausgabe') return;
    for (const it of b.outBuf) this.stock[it]++;
    b.outBuf = [];
    b.pick = item;
    this.onChange?.();
  }

  /** Ausgabe: je Bandtakt ein Teil, solange das Lager mehr als den Rest hat, der liegen bleibt. */
  private runDispenser(b: Building) {
    if (b.progress > 0) b.progress--;
    if (b.pick && b.progress === 0 && b.outBuf.length === 0 && this.stock[b.pick] > AUSGABE.keep && this.outputBelts(b).length > 0) {
      this.stock[b.pick]--;
      b.outBuf.push(b.pick);
      b.progress = this.beltTicks;
    }
    this.eject(b);
  }

  private runMachine(b: Building) {
    if (b.outBuf.length < BUFFER_MAX) {
      if (b.kind === 'mine') {
        if (this.work(b, MINE_TICKS)) b.outBuf.push(MINED[mineOre(this, b)]);
      } else if (isProducer(b.kind)) {
        const p = PRODUCERS[b.kind];
        if (recipeMissing(b).length === 0 && this.work(b, p.ticks)) {
          for (const [item, n] of Object.entries(p.recipe) as [Item, number][]) take(b.inBuf, item, n);
          b.outBuf.push(p.out);
        }
      } else if (b.inBuf.length > 0) {
        if (this.work(b, SMELT_TICKS)) b.outBuf.push(SMELT[b.inBuf.shift()!]!);
      }
    }
    this.eject(b);
  }

  /** Legt ein fertiges Teil auf das nächste freie Band ringsum. */
  private eject(b: Building) {
    if (b.outBuf.length > 0) {
      const outs = this.outputBelts(b);
      for (let i = 0; i < outs.length; i++) {
        const k = (b.rr + i) % outs.length;
        const t = outs[k];
        if (!t.slot) {
          t.slot = { item: b.outBuf.shift()!, age: 0, from: t.dir };
          b.rr = (k + 1) % outs.length;
          break;
        }
      }
    }
  }

  /** Gebäude auf diesem Feld; Kreuzungen werden in Richtung dir übersprungen, weil Teile gerade darüber laufen. */
  across(x: number, y: number, dir: number): Building | undefined {
    let t = this.at(x, y);
    while (t?.kind === 'kreuzung') t = this.at((x += DX[dir]), (y += DY[dir]));
    return t;
  }

  /** Teiler: gibt Teile reihum an Bänder, Teiler und Maschinen ringsum weiter, nie dorthin zurück, woher sie kamen. */
  private runSplitter(b: Building) {
    // ein Takt früher als beim Band, weil Teiler vor den Bändern dran sind: so bleibt der Durchsatz gleich
    if (!b.slot || b.slot.age < this.beltTicks - 1) return;
    const { item, from } = b.slot;
    for (let i = 0; i < 4; i++) {
      const d = ((b.rr + i) % 4) as Dir;
      if (from !== null && d === (from + 2) % 4) continue;
      const t = this.across(b.x + DX[d], b.y + DY[d], d);
      if (!t || t === b) continue;
      if (t.kind === 'band' || t.kind === 'teiler') {
        if (t.slot || (t.kind === 'band' && t.dir === (d + 2) % 4)) continue;
        t.slot = { item, age: 0, from: d };
        if (t.kind === 'teiler') t.dir = d;
      } else if (!this.accept(t, item)) continue;
      b.slot = null;
      b.rr = (d + 1) % 4;
      return;
    }
  }

  /** Angrenzende Bänder, die von der Maschine weg zeigen. */
  outputBelts(b: Building): Building[] {
    const res: Building[] = [];
    for (let d = 0; d < 4; d++) {
      for (let k = 0; k < b.size; k++) {
        const x = d === 0 ? b.x + b.size : d === 2 ? b.x - 1 : b.x + k;
        const y = d === 1 ? b.y + b.size : d === 3 ? b.y - 1 : b.y + k;
        const t = this.across(x, y, d);
        if (t && t.kind === 'band' && t.dir === d) res.push(t);
      }
    }
    return res;
  }

  /** Nimmt die Maschine (kein Band) das Teil an? Legt es dann hinein. */
  protected accept(target: Building, item: Item): boolean {
    if (target.kind === 'lager') {
      if (this.isFull(item)) return false; // voll: Band staut
      this.stock[item]++;
      return true;
    }
    const r = RECIPES[target.kind];
    if ((target.kind === 'schmelze' && SMELT[item]) || (r && item in r)) {
      if (count(target.inBuf, item) >= BUFFER_MAX) return false;
      target.inBuf.push(item);
      return true;
    }
    const g = forgeOf(target.kind);
    if (g && FORGES[g].item === item) {
      const cost = forgeCost(g, this.tiers[g]);
      if (!cost || this.pots[g] >= cost.parts) return false;
      this.pots[g]++;
      return true;
    }
    return false;
  }

  private ready(b: Building | undefined, state: Map<number, number>): b is Building {
    return !!b && b.kind === 'band' && !!b.slot && b.slot.age >= this.beltTicks && state.get(b.id) !== 2;
  }

  private moveBelt(b: Building, state: Map<number, number>) {
    if (!b.slot || b.slot.age < this.beltTicks) return;
    state.set(b.id, 1);
    const t = this.across(b.x + DX[b.dir], b.y + DY[b.dir], b.dir);
    if (t && t.kind === 'band') {
      if ((t.dir + 2) % 4 !== b.dir) {
        if (t.slot && !state.has(t.id)) this.moveBelt(t, state);
        if (!t.slot && this.winner(t, state) === b) {
          const side = b.dir === t.dir ? -1 : this.sideIndex(t, b);
          t.slot = { item: b.slot.item, age: 0, from: b.dir };
          b.slot = null;
          if (side >= 0) t.lastSide = (1 - side) as 0 | 1;
        }
      }
    } else if (t?.kind === 'teiler') {
      // Bei mehreren Zuläufen kommt der andere dran
      if (!t.slot && !(t.dir === b.dir && this.otherFeed(t, b.dir, state))) {
        t.slot = { item: b.slot.item, age: 0, from: b.dir };
        t.dir = b.dir;
        b.slot = null;
      }
    } else if (t && this.accept(t, b.slot.item)) {
      b.slot = null;
    }
    state.set(b.id, 2);
  }

  /** Seite 0: im Uhrzeigersinn neben der Bandrichtung, Seite 1: gegen den Uhrzeigersinn. */
  private sideIndex(t: Building, src: Building): number {
    return src.dir === (t.dir + 3) % 4 ? 0 : 1;
  }

  /** Band, das von der Seite dir auf t zeigt und ein Teil abgeben will. */
  private feed(t: Building, dir: number, state: Map<number, number>): Building | undefined {
    const s = this.across(t.x + DX[dir], t.y + DY[dir], dir);
    return this.ready(s, state) && s.dir === (dir + 2) % 4 ? s : undefined;
  }

  /** Wartet am Teiler ein Teil aus einer anderen Richtung als dir? */
  private otherFeed(t: Building, dir: Dir, state: Map<number, number>): boolean {
    return [0, 1, 2, 3].some((side) => side !== (dir + 2) % 4 && this.feed(t, side, state));
  }

  /** Wer darf als Nächstes auf das Band t? Zuerst hinten, dann die Seiten abwechselnd. */
  private winner(t: Building, state: Map<number, number>): Building | undefined {
    const feeds = (dir: number) => this.feed(t, dir, state);
    const back = feeds((t.dir + 2) % 4);
    if (back) return back;
    const sides = [feeds((t.dir + 1) % 4), feeds((t.dir + 3) % 4)];
    return sides[t.lastSide] ?? sides[1 - t.lastSide];
  }

  /** Setzt ein Gebäude ohne Prüfung und ohne Kosten (Start, Laden). */
  addBuilding(kind: Kind | 'aufzug', x: number, y: number, dir: Dir): Building {
    const size = kind === 'aufzug' ? 2 : BUILD[kind].size;
    const b: Building = { id: this.nextId++, kind, x, y, dir, size, slot: null, inBuf: [], outBuf: [], progress: 0, rr: 0, lastSide: 0, core: 0, fuel: 0, pick: null };
    this.byId.set(b.id, b);
    this.forEachTile(b, (i) => { this.grid[i] = b.id; });
    return b;
  }

  protected forEachTile(b: Building, fn: (index: number) => void) {
    for (let dy = 0; dy < b.size; dy++) {
      for (let dx = 0; dx < b.size; dx++) fn(tileIndex(this.map, b.x + dx, b.y + dy));
    }
  }
}

type RefuseReason = Extract<PlaceCheck, { ok: false }>['reason'];

/**
 * Legt Bänder auf alle freien, bezahlbaren Felder einer gezogenen Linie.
 * Hinweis: der erste Grund außer „belegt“ (Geld aus, Rand, …); „belegt“ nur, wenn gar nichts gelegt wurde.
 */
export function placeBeltLine(f: Factory, tiles: { x: number; y: number }[], dir: Dir): { placed: number; hint: RefuseReason | null } {
  let placed = 0;
  let hint: RefuseReason | null = null;
  let occupied = false;
  for (const t of tiles) {
    const r = f.place('band', t.x, t.y, dir);
    if (r.ok) placed++;
    else if (r.reason === 'belegt') occupied = true;
    else hint ??= r.reason;
  }
  if (!hint && placed === 0 && occupied) hint = 'belegt';
  return { placed, hint };
}

/** Zutaten je Maschine, die mehr als Erz annimmt. */
const RECIPES: Partial<Record<Kind | 'aufzug', Partial<Record<Item, number>>>> = {
  ...(Object.fromEntries(Object.entries(PRODUCERS).map(([k, p]) => [k, p.recipe])) as Record<ProducerKind, Partial<Record<Item, number>>>),
  kessel: { kohle: 1 }, montagewerk: MONTAGEWERK.recipe,
};

/** Zutaten, die Werkbank, Hochofen, Heizkessel oder Montagewerk noch fehlen. */
export function recipeMissing(b: Building): Item[] {
  const r = RECIPES[b.kind] ?? {};
  return (Object.keys(r) as Item[]).filter((i) => count(b.inBuf, i) < r[i]!);
}

/** Steckt die Maschine fest? Eine Zutat ist voll, die andere fehlt – auf einem gemischten Band kommt sie nie an. */
export function recipeJammed(b: Building): boolean {
  const missing = recipeMissing(b);
  const other = Object.keys(RECIPES[b.kind] ?? {}).find((i) => i !== missing[0]) as Item | undefined;
  return missing.length === 1 && !!other && count(b.inBuf, other) >= BUFFER_MAX;
}

/** Zutaten, die der Werkbank fürs nächste Waffenteil noch fehlen. */
export const workbenchMissing = (b: Building) => recipeMissing(b) as ('eisenbarren' | 'kupferbarren')[];
export const workbenchJammed = recipeJammed;
