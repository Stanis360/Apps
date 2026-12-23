import type { Stock } from './factory';
import type { PlayerStats } from './stats';

/** Labor: baut Module aus Schaltkreisen und Titanstahl. Im Einsatz wirken nur die eingesetzten. */
export const LABOR = {
  cost: { eisenbarren: 40, stahl: 20, titanbarren: 10 } as Partial<Stock>,
} as const;

export const MODULE_IDS = ['feuerleit', 'platten', 'nanoweste', 'servobeine', 'titanbohrer', 'scanner', 'startpaket'] as const;
export type ModuleId = (typeof MODULE_IDS)[number];
export type ModuleLevels = Record<ModuleId, number>;

/** Wirkung je Stufe. */
export const MODULE_STEP: ModuleLevels = {
  /** Mehr Schaden (Anteil). */
  feuerleit: 0.1,
  /** Rüstung (Anteil weniger Schaden). */
  platten: 0.05,
  /** Leben pro Sekunde. */
  nanoweste: 0.5,
  /** Lauftempo. */
  servobeine: 12,
  /** Schnellerer Abbau (Anteil). */
  titanbohrer: 0.25,
  /** Mehr Erz je Ader (Anteil). */
  scanner: 0.2,
  /** Verbesserungen zu Beginn des Einsatzes. */
  startpaket: 1,
};

const MODULE_COST = [{ schaltkreis: 20, titanstahl: 10 }, { schaltkreis: 50, titanstahl: 30 }, { schaltkreis: 120, titanstahl: 80 }] as const;
export const MAX_MODULE = MODULE_COST.length;
/** Preis der nächsten Stufe; null ab der Höchststufe. */
export const moduleCost = (level: number): Partial<Stock> | null => MODULE_COST[level] ?? null;

/** Der erste Steckplatz ist gratis, die anderen brauchen Beute aus Schicht 2 und 3. */
const SLOT_COST: Partial<Stock>[] = [{ schaltkreis: 40, leuchterz: 30 }, { schaltkreis: 100, glutstein: 30 }];
export const MAX_SLOTS = SLOT_COST.length + 1;
/** Preis des nächsten Steckplatzes; null, wenn es alle gibt. */
export const slotCost = (slots: number): Partial<Stock> | null => SLOT_COST[slots - 1] ?? null;

export const emptyModules = (): ModuleLevels => Object.fromEntries(MODULE_IDS.map((id) => [id, 0])) as ModuleLevels;

/** Setzt die Wirkung der eingesetzten Module auf die Startwerte eines Einsatzes. */
export function applyModules(s: PlayerStats, levels: ModuleLevels, fitted: readonly ModuleId[]): PlayerStats {
  const v = (id: ModuleId) => (fitted.includes(id) ? levels[id] * MODULE_STEP[id] : 0);
  s.damageMult *= 1 + v('feuerleit');
  s.armor += v('platten');
  s.regen += v('nanoweste');
  s.speed += v('servobeine');
  s.mineSpeedMult *= 1 + v('titanbohrer');
  s.oreYieldMult *= 1 + v('scanner');
  return s;
}

/** Verbesserungen, die man gleich zu Beginn wählen darf. */
export const startCards = (levels: ModuleLevels, fitted: readonly ModuleId[]) => (fitted.includes('startpaket') ? levels.startpaket * MODULE_STEP.startpaket : 0);
