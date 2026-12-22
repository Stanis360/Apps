import { BALANCE } from './balance';
import { TILE, type CaveMap } from './cave';
import type { Rng } from './rng';

/** Regeln der Magnethallen (Schicht 4): Magnetfelsen, Kugelfänger und der Takt des Eisenkolosses. */
const M = BALANCE.magnet, K = BALANCE.eisenkoloss;

type Pt = { x: number; y: number };
export type MagnetPhase = 'ruhe' | 'warnen' | 'ziehen';
const NEXT = { ruhe: 'warnen', warnen: 'ziehen', ziehen: 'ruhe' } as const;
const LENGTH: Record<MagnetPhase, number> = { ruhe: M.restSec, warnen: M.warnSec, ziehen: M.pullSec };

export interface Magnet extends Pt {
  phase: MagnetPhase;
  /** Sekunden bis zur nächsten Phase. */
  left: number;
}

/** Magnetfelsen starten versetzt, damit nicht alle zugleich ziehen. */
export function makeMagnets(map: CaveMap, rng: Rng): Magnet[] {
  return (map.magnets ?? []).map((t) => ({ x: (t.x + 0.5) * TILE, y: (t.y + 0.5) * TILE, phase: 'ruhe', left: 1 + rng() * (M.restSec - 1) }));
}

/** true genau dann, wenn das Ziehen endet und der Felsen alles wegstößt. */
export function stepMagnet(m: Magnet, dt: number): boolean {
  m.left -= dt;
  if (m.left > 0) return false;
  const blast = m.phase === 'ziehen';
  m.phase = NEXT[m.phase];
  m.left += LENGTH[m.phase];
  return blast;
}

/** Wie weit die Phase schon ist, 0 … 1. */
export const magnetProgress = (m: Magnet) => 1 - Math.max(0, m.left) / LENGTH[m.phase];

export const inMagnet = (m: Pt, at: Pt) => Math.hypot(m.x - at.x, m.y - at.y) <= M.radius;

/** Zug aller gerade ziehenden Felsen an einer Stelle, als Geschwindigkeit. */
export function pullAt(magnets: readonly Magnet[], at: Pt, speed: number): Pt {
  const v = { x: 0, y: 0 };
  for (const m of magnets) {
    if (m.phase !== 'ziehen') continue;
    const dx = m.x - at.x, dy = m.y - at.y, d = Math.hypot(dx, dy);
    if (d > M.radius || d <= M.core) continue;
    v.x += (dx / d) * speed;
    v.y += (dy / d) * speed;
  }
  return v;
}

/** Nächster Kugelfänger, der diese Kugel zu sich zieht. */
export function catcherFor<T extends Pt>(shot: Pt, catchers: readonly T[]): T | null {
  let best: T | null = null, bestD: number = BALANCE.kugelfaenger.catchRadius;
  for (const c of catchers) {
    const d = Math.hypot(c.x - shot.x, c.y - shot.y);
    if (d <= bestD) { bestD = d; best = c; }
  }
  return best;
}

export type KolossEvent = 'werfen' | 'ausholen' | 'stampfen' | 'plattenDran';

/** Takt des Eisenkolosses: Platten werfen, in der Nähe stampfen, ohne Platten verwundbar. */
export class KolossCycle {
  /** Sekunden, die er noch ohne Platten ist; 0 = Platten dran. */
  bare = 0;
  /** Sekunden, die er noch benommen ist. */
  dazed = 0;
  /** Sekunden bis zum Aufstampfen, 0 = stampft nicht. */
  stomp = 0;
  private wait: number = K.attackEverySec / 2;

  /** dist: Abstand zum Spieler. */
  update(dt: number, dist: number): KolossEvent | null {
    if (this.bare > 0) {
      this.bare = Math.max(0, this.bare - dt);
      if (this.bare === 0) return 'plattenDran';
    }
    if (this.dazed > 0) {
      this.dazed = Math.max(0, this.dazed - dt);
      return null;
    }
    if (this.stomp > 0) {
      this.stomp = Math.max(0, this.stomp - dt);
      return this.stomp === 0 ? 'stampfen' : null;
    }
    this.wait -= dt;
    if (this.wait > 0) return null;
    if (dist < K.stompRange) {
      this.wait = K.attackEverySec;
      this.stomp = K.stompWarnSec;
      return 'ausholen';
    }
    // ohne Platten gibt es nichts zu werfen
    if (this.plated && dist < K.throwRange) {
      this.wait = K.attackEverySec;
      return 'werfen';
    }
    return null;
  }

  get plated(): boolean { return this.bare === 0; }
  /** Steht still: holt zum Stampfen aus oder ist benommen. */
  get stands(): boolean { return this.stomp > 0 || this.dazed > 0; }
  /** Anteil des Schadens, der durchkommt. */
  get taken(): number { return this.plated ? K.plateTaken : 1; }

  /** Ein ziehender Magnetfelsen reißt die Platten ab; false, wenn sie schon ab sind. */
  tearOff(): boolean {
    if (!this.plated) return false;
    this.bare = K.bareSec;
    this.dazed = K.dazeSec;
    this.stomp = 0;
    return true;
  }
}
