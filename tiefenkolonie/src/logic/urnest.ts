import { BALANCE } from './balance';
import { TILE, type CaveMap } from './cave';

/** Regeln des Urnests (Schicht 5): Brutnester, Schleim und der Takt der Urmutter. */
const N = BALANCE.brutnest, U = BALANCE.urmutter;

type Pt = { x: number; y: number };

export const nestSpots = (map: CaveMap): Pt[] => (map.nests ?? []).map((t) => ({ x: (t.x + 0.5) * TILE, y: (t.y + 0.5) * TILE }));

export const inSlime = (nests: readonly Pt[], at: Pt) => nests.some((n) => Math.hypot(n.x - at.x, n.y - at.y) <= N.slimeRadius);

/** Faktor auf die Wellen: jedes zerstörte Nest macht sie kleiner. */
export const nestWaves = (alive: number, total: number) => (total === 0 ? 1 : 1 - N.waveShare * (1 - alive / total));

/** Schwärmer je Brut eines Nestes: am Anfang einer, alle broodStepSec einer mehr. */
export const nestBrood = (timeSec: number) => Math.min(N.brood, 1 + Math.floor(timeSec / N.broodStepSec));

export type MutterMode = 'kampf' | 'trinkt' | 'benommen';
export type MutterDig = 'oben' | 'unten' | 'warnen';
export type MutterEvent = 'ring' | 'zielen' | 'strahl' | 'abtauchen' | 'warnen' | 'ausbruch' | 'erholt';

/** Takt der Urmutter: 0 Kugelring, 1 Strahl, 2 Graben; dazwischen trinkt sie an einem Nest. */
export class MutterCycle {
  stage: 0 | 1 | 2 = 0;
  mode: MutterMode = 'kampf';
  /** Nur im dritten Abschnitt. */
  dig: MutterDig = 'oben';
  /** Sekunden bis zum Strahl, 0 = zielt nicht. */
  aim = 0;
  /** Sekunden, die sie noch benommen ist. */
  dazed = 0;
  /** Sekunden in der aktuellen Grab-Phase. */
  t = 0;
  private wait: number = U.ringEverySec / 2;

  /** near: ist sie unter dem Spieler angekommen? */
  update(dt: number, near: boolean): MutterEvent | null {
    if (this.mode === 'trinkt') return null;
    if (this.mode === 'benommen') {
      this.dazed = Math.max(0, this.dazed - dt);
      if (this.dazed > 0) return null;
      this.mode = 'kampf';
      return 'erholt';
    }
    if (this.stage === 2) {
      const ev = this.digging(dt, near);
      if (ev || this.dig !== 'oben') return ev;
    }
    if (this.aim > 0) {
      this.aim = Math.max(0, this.aim - dt);
      return this.aim === 0 ? 'strahl' : null;
    }
    this.wait -= dt;
    if (this.wait > 0) return null;
    if (this.stage === 1) {
      this.wait = U.beamEverySec;
      this.aim = U.beamAimSec;
      return 'zielen';
    }
    this.wait = U.ringEverySec;
    return 'ring';
  }

  private digging(dt: number, near: boolean): MutterEvent | null {
    this.t += dt;
    if (this.dig === 'oben') return this.t < U.upSec ? null : this.enter('unten', 'abtauchen');
    if (this.dig === 'unten') return this.t < U.digMinSec || (!near && this.t < U.digMaxSec) ? null : this.enter('warnen', 'warnen');
    if (this.t < U.warnSec) return null;
    this.wait = U.upSec / 2;
    return this.enter('oben', 'ausbruch');
  }

  private enter(dig: MutterDig, ev: MutterEvent): MutterEvent {
    this.dig = dig;
    this.t = 0;
    return ev;
  }

  /** Lebensanteil, unter den sie in diesem Abschnitt nicht fällt; 0 im letzten. */
  get floor(): number { return this.stage === 2 ? 0 : (2 - this.stage) / 3; }

  /** Nach einem Treffer: true, wenn der Abschnitt vorbei ist und sie jetzt trinkt. */
  hit(share: number): boolean {
    if (this.mode === 'trinkt' || this.stage === 2 || share > this.floor) return false;
    this.stage = this.stage === 0 ? 1 : 2;
    this.mode = 'trinkt';
    this.aim = this.dazed = 0;
    return true;
  }

  /** Ihr Nest ist zerstört. */
  nestGone() {
    this.mode = 'benommen';
    this.dazed = U.dazeSec;
    this.dig = 'oben';
    this.t = 0;
    this.wait = 1;
  }

  /** Mehr Leben als am Anfang des letzten Abschnitts trinkt sie sich nicht an. */
  get drinkCap(): number {
    return 1 - (this.stage - 1) / 3;
  }

  /** Steht still: trinkt, ist benommen, zielt oder steckt unter der Erde. */
  get stands(): boolean { return this.mode !== 'kampf' || this.aim > 0 || this.dig !== 'oben'; }
  get taken(): number { return this.mode === 'benommen' ? U.dazeDamage : 1; }
}
