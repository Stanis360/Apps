import type { ZoneId } from './baseMap';
import type { Stock } from './factory';
import type { ClassProgress } from './skills';

/** Bohrer holen den Rohstoff einer alten Schicht von allein ins Lager, je Schicht höchstens einer. */
export type DrillKind = 'bohrer1' | 'bohrer2' | 'bohrer3';
export interface DrillDef {
  /** Schicht, aus der er fördert. */
  layer: number;
  /** Frei, sobald der Boss dieser Schicht besiegt ist: immer zwei Schichten tiefer. */
  unlockBoss: number;
  item: 'kristallerz' | 'leuchterz' | 'glutstein';
  perMin: number;
  cost: Partial<Stock>;
}

/** Bohrer für tiefere Schichten sind weitere Einträge. Ihr Ertrag zählt nicht für Sterne. */
export const DRILLS: Record<DrillKind, DrillDef> = {
  bohrer1: { layer: 1, unlockBoss: 3, item: 'kristallerz', perMin: 2, cost: { eisenbarren: 40, stahl: 20, glutstein: 30 } },
  bohrer2: { layer: 2, unlockBoss: 4, item: 'leuchterz', perMin: 1, cost: { eisenbarren: 80, stahl: 40, magneterz: 30 } },
  // füllt zuerst den Glutofen nach, siehe Factory.runDrill
  bohrer3: { layer: 3, unlockBoss: 5, item: 'glutstein', perMin: 1, cost: { eisenbarren: 120, stahl: 60, bernstein: 30 } },
};
export const DRILL_KINDS = Object.keys(DRILLS) as DrillKind[];
/** Bohrer stehen nur in diesem Gebiet. */
export const DRILL_ZONE: ZoneId = 'ost';

export const isDrill = (kind: string): kind is DrillKind => kind in DRILLS;

export const isDrillUnlocked = (p: ClassProgress, kind: DrillKind) =>
  (p.bossesBeaten as number[]).includes(DRILLS[kind].unlockBoss);
