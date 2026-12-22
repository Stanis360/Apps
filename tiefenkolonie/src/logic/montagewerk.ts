import type { Stock } from './factory';
import type { ClassProgress } from './skills';

/** Montagewerk aus Schicht 4: Stahl vom Band, Magneterz aus dem Lager, der fertige Bauteil geht direkt ins Lager. */
export const MONTAGEWERK = {
  /** Frei, sobald der Boss dieser Schicht besiegt ist. Höchstens eins je Kolonie. */
  unlockBoss: 4,
  /** Voller Bedarf in MW. Mit weniger Strom läuft es entsprechend langsamer, ohne Strom steht es. */
  mw: 10,
  /** Takte je Bauteil bei vollem Strom. */
  ticks: 200,
  recipe: { stahl: 2 },
  magneterz: 1,
  cost: { eisenbarren: 60, stahl: 30, magneterz: 10 } as Partial<Stock>,
} as const;

export const isMontagewerkUnlocked = (p: ClassProgress) => (p.bossesBeaten as number[]).includes(MONTAGEWERK.unlockBoss);

/** Stiefel aus Bauteilen: jede Stufe macht den Dash 1 s früher bereit. */
export const BOOTS_COST = [10, 20, 30] as const;
export const MAX_BOOTS = BOOTS_COST.length;
export const bootsCost = (boots: number): number | null => BOOTS_COST[boots] ?? null;
