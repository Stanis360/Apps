import type { Stock } from './factory';
import type { ClassProgress } from './skills';

/** Roboterwerk aus Schicht 5: baut den Grubenroboter, der in jeden Einsatz mitkommt. Braucht weder Band noch Strom. */
export const ROBOTERWERK = {
  unlockBoss: 5,
  cost: { eisenbarren: 80, stahl: 40, bernstein: 10 } as Partial<Stock>,
} as const;

export const isRoboterwerkUnlocked = (p: ClassProgress) => (p.bossesBeaten as number[]).includes(ROBOTERWERK.unlockBoss);

/** Stufen des Roboters: 1 gräbt, 2 schießt, 3 rettet einmal je Einsatz. */
export const ROBOT_COST = [{ bauteil: 20, bernstein: 20 }, { bauteil: 30, bernstein: 40 }, { bauteil: 40, bernstein: 60 }] as const;
export const MAX_ROBOT = ROBOT_COST.length;
export const robotCost = (robot: number): { bauteil: number; bernstein: number } | null => ROBOT_COST[robot] ?? null;

/** Rettet der Roboter jetzt? Unter der Schwelle, ab Stufe 3 und nur einmal je Einsatz. */
export const rescues = (robot: number, used: boolean, hpShare: number, below: number) => robot >= MAX_ROBOT && !used && hpShare < below;
