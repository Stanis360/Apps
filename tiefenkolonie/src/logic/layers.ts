import { BALANCE } from './balance';
import type { CaveGenParams } from './caveGen';
import { depthMult } from './endless';
import { dangerMult } from './prestige';

export type EnemyKind = 'schwaermer' | 'spucker' | 'boss' | 'panzerkaefer' | 'splitterflieger' | 'koenigin' | 'glutkaefer' | 'springer' | 'glutwurm' | 'rollassel' | 'kugelfaenger' | 'eisenkoloss'
  | 'brutnest' | 'teiler' | 'teilerling' | 'amme' | 'urmutter';
export type BossKind = 'boss' | 'koenigin' | 'glutwurm' | 'eisenkoloss' | 'urmutter';
export type LayerId = 1 | 2 | 3 | 4 | 5;
/** Rohstoff, den es nur in einer bestimmten Schicht gibt. */
export type RareItem = 'leuchterz' | 'glutstein' | 'magneterz' | 'bernstein';
export const LAYER_IDS: LayerId[] = [1, 2, 3, 4, 5];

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
  /** Weitere Gegnerarten: ab from (Anteil der Einsatzzeit) mit share an den neuen Gegnern. */
  extra: { kind: EnemyKind; from: number; share: number }[];
  boss: BossKind;
  /** Seltener Rohstoff der Schicht und wie viel jede Ader davon gibt. */
  rare: RareItem | null;
  glowPerVein: number;
}

/** Jede Schicht als Eintrag; eine neue Schicht ist vor allem ein neuer Eintrag. */
export const LAYERS: Record<LayerId, LayerDef> = {
  1: {
    cave: { width: 64, height: 44, fill: 0.45, smoothSteps: 5, pillars: 0, veins: 6 },
    hpMult: 1, dmgMult: 1, xpMult: 1, maxAlive: 300, spawnMult: 1,
    panzerFrom: 1, panzerShare: 0, swarms: false, extra: [], boss: 'boss', rare: null, glowPerVein: 0,
  },
  2: {
    cave: { width: 84, height: 56, fill: 0.45, smoothSteps: 5, pillars: 10, veins: 8 },
    hpMult: 1.5, dmgMult: 1.5, xpMult: 1.5, maxAlive: 450, spawnMult: 2,
    panzerFrom: 0.2, panzerShare: 0.15, swarms: true, extra: [], boss: 'koenigin', rare: 'leuchterz', glowPerVein: 2,
  },
  3: {
    cave: { width: 96, height: 64, fill: 0.46, smoothSteps: 5, pillars: 0, veins: 9, lava: 12, geysers: 18 },
    hpMult: 2, dmgMult: 2.2, xpMult: 1.6, maxAlive: 450, spawnMult: 2.2,
    panzerFrom: 1, panzerShare: 0, swarms: false,
    extra: [{ kind: 'glutkaefer', from: 0.08, share: 0.12 }, { kind: 'springer', from: 0.2, share: 0.1 }],
    boss: 'glutwurm', rare: 'glutstein', glowPerVein: 2,
  },
  4: {
    cave: { width: 104, height: 70, fill: 0.45, smoothSteps: 5, pillars: 0, veins: 10, magnets: 16 },
    hpMult: 2.5, dmgMult: 2.6, xpMult: 1.7, maxAlive: 450, spawnMult: 2.3,
    panzerFrom: 1, panzerShare: 0, swarms: false,
    extra: [{ kind: 'rollassel', from: 0.08, share: 0.1 }, { kind: 'kugelfaenger', from: 0.2, share: 0.07 }],
    boss: 'eisenkoloss', rare: 'magneterz', glowPerVein: 2,
  },
  5: {
    cave: { width: 112, height: 76, fill: 0.45, smoothSteps: 5, pillars: 0, veins: 11, nests: 6 },
    hpMult: 3, dmgMult: 3, xpMult: 1.8, maxAlive: 450, spawnMult: 2.4,
    panzerFrom: 1, panzerShare: 0, swarms: false,
    extra: [{ kind: 'teiler', from: 0.08, share: 0.1 }, { kind: 'amme', from: 0.2, share: 0.04 }],
    boss: 'urmutter', rare: 'bernstein', glowPerVein: 2,
  },
};

/** Zu welcher Schicht ein Boss gehört. */
export const BOSS_LAYER: Record<BossKind, LayerId> = { boss: 1, koenigin: 2, glutwurm: 3, eisenkoloss: 4, urmutter: 5 };

/** Bosse: Brutmutter, Kristallkönigin, Glutwurm, Eisenkoloss und Urmutter. */
export function isBossKind(kind: EnemyKind): kind is BossKind {
  return kind in BOSS_LAYER;
}

/** Wache Höhle: wählbare schwerere Schicht 1. waveFrom: Wellen starten so stark wie an dieser Stelle eines normalen Einsatzes. */
export const AWAKE = { layer: 1 as LayerId, hp: 1.5, dmg: 1.5, ore: 1.5, waveFrom: 0.2 };
/** Faktoren der Wachen Höhle, sonst alles 1. */
export const awakeMult = (awake: boolean) => (awake ? AWAKE : { hp: 1, dmg: 1, ore: 1 });
/** Frei, sobald die Brutmutter einmal besiegt ist. */
export const isAwakeUnlocked = (bossesBeaten: readonly LayerId[]) => bossesBeaten.includes(AWAKE.layer);

/** Gegnerwerte mit den Faktoren von Schicht, Gefahrenstufe, Tiefe und Wacher Höhle. */
export function enemyStats(kind: EnemyKind, layer: LayerId, danger = 0, depth = 0, awake = false): { hp: number; speed: number; contactDps: number; xp: number } {
  const b = BALANCE[kind] as { hp: number; speed: number; contactDps: number; xp?: number };
  const L = LAYERS[layer], D = dangerMult(danger), E = depthMult(depth), A = awakeMult(awake);
  return { hp: b.hp * L.hpMult * D.hp * E.hp * A.hp, speed: b.speed, contactDps: b.contactDps * L.dmgMult * D.dmg * E.dmg * A.dmg, xp: (b.xp ?? 0) * L.xpMult };
}

const FRONT_HALF_ANGLE = Math.PI / 3; // ±60°

/** Panzer: Geschoss kommt von vorne (gegen die Laufrichtung) → halber Schaden. */
export function frontArmorFactor(facingRad: number, shotDirRad: number): number {
  let d = (shotDirRad + Math.PI - facingRad) % (Math.PI * 2);
  if (d < 0) d += Math.PI * 2;
  if (d > Math.PI) d = Math.PI * 2 - d;
  return d <= FRONT_HALF_ANGLE + 1e-9 ? 0.5 : 1;
}
