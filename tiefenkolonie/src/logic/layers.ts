import { BALANCE } from './balance';
import type { CaveGenParams } from './caveGen';
import { depthMult } from './endless';
import { dangerMult } from './prestige';

export type EnemyKind = 'schwaermer' | 'spucker' | 'boss' | 'panzerkaefer' | 'splitterflieger' | 'koenigin';
export type LayerId = 1 | 2;
export const LAYER_IDS: LayerId[] = [1, 2];

export interface LayerDef {
  cave: CaveGenParams;
  hpMult: number;
  dmgMult: number;
  xpMult: number;
  maxAlive: number;
  /** Faktor auf die Gegnerzahl je Welle. */
  spawnMult: number;
  /** Ab diesem Anteil der Einsatzzeit kommen Panzerkäfer … */
  panzerFrom: number;
  /** … mit diesem Anteil an den neuen Gegnern. */
  panzerShare: number;
  swarms: boolean;
  boss: 'boss' | 'koenigin';
  glowPerVein: number;
}

/** Jede Schicht als Eintrag; eine neue Schicht ist vor allem ein neuer Eintrag. */
export const LAYERS: Record<LayerId, LayerDef> = {
  1: {
    cave: { width: 64, height: 44, fill: 0.45, smoothSteps: 5, pillars: 0, veins: 6 },
    hpMult: 1, dmgMult: 1, xpMult: 1, maxAlive: 300, spawnMult: 1,
    panzerFrom: 1, panzerShare: 0, swarms: false, boss: 'boss', glowPerVein: 0,
  },
  2: {
    cave: { width: 84, height: 56, fill: 0.45, smoothSteps: 5, pillars: 10, veins: 8 },
    hpMult: 1.5, dmgMult: 1.5, xpMult: 1.5, maxAlive: 450, spawnMult: 2,
    panzerFrom: 0.2, panzerShare: 0.15, swarms: true, boss: 'koenigin', glowPerVein: 2,
  },
};

/** Bosse: Brutmutter und Kristallkönigin. */
export function isBossKind(kind: EnemyKind): boolean {
  return kind === 'boss' || kind === 'koenigin';
}

/** Gegnerwerte mit den Faktoren von Schicht, Gefahrenstufe und Tiefe. */
export function enemyStats(kind: EnemyKind, layer: LayerId, danger = 0, depth = 0): { hp: number; speed: number; contactDps: number; xp: number } {
  const b = BALANCE[kind] as { hp: number; speed: number; contactDps: number; xp?: number };
  const L = LAYERS[layer], D = dangerMult(danger), E = depthMult(depth);
  return { hp: b.hp * L.hpMult * D.hp * E.hp, speed: b.speed, contactDps: b.contactDps * L.dmgMult * D.dmg * E.dmg, xp: (b.xp ?? 0) * L.xpMult };
}

const FRONT_HALF_ANGLE = Math.PI / 3; // ±60°

/** Panzer: Geschoss kommt von vorne (gegen die Laufrichtung) → halber Schaden. */
export function frontArmorFactor(facingRad: number, shotDirRad: number): number {
  let d = (shotDirRad + Math.PI - facingRad) % (Math.PI * 2);
  if (d < 0) d += Math.PI * 2;
  if (d > Math.PI) d = Math.PI * 2 - d;
  return d <= FRONT_HALF_ANGLE + 1e-9 ? 0.5 : 1;
}
