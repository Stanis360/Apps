import type { Stock } from './factory';
import type { ClassProgress } from './skills';

/** Glutofen: Kraftwerk aus Schicht 3. Höchstens einer je Kolonie, Glutstein kommt von Hand hinein. */
export const GLUTOFEN = {
  /** Frei, sobald der Boss dieser Schicht besiegt ist. */
  unlockBoss: 3,
  /** Leistung in MW: 12 Maschinen mit je 2 MW. */
  mw: 24,
  /** Solange er brennt, darf jede Maschine so viele MW ziehen (sonst 1). */
  machineMw: 2,
  /** Brenndauer eines Glutsteins bei voller Last. */
  stoneTicks: 1200,
  /** So viele Glutstein kommen je Befüllen hinein … */
  load: 5,
  /** … und so viele passen hinein. */
  max: 20,
  cost: { eisenbarren: 40, stahl: 20, glutstein: 10 } as Partial<Stock>,
} as const;

export const isGlutofenUnlocked = (p: ClassProgress) => (p.bossesBeaten as number[]).includes(GLUTOFEN.unlockBoss);
