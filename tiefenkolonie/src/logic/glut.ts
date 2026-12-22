import { BALANCE } from './balance';
import { isFloor, TILE, type CaveMap } from './cave';
import type { Rng } from './rng';

/** Regeln der Glutkammern (Schicht 3): Geysire und der Takt des Glutwurms. */
export interface Geyser { x: number; y: number; /** Sekunden bis zum Ausbruch. */ left: number }

const G = BALANCE.geysir, W = BALANCE.glutwurm;

/** Geysire starten versetzt, damit nicht alle zugleich ausbrechen. */
export function makeGeysers(map: CaveMap, rng: Rng): Geyser[] {
  return (map.geysers ?? []).map((t) => ({ x: (t.x + 0.5) * TILE, y: (t.y + 0.5) * TILE, left: G.warnSec + 1 + rng() * (G.everySec - 1) }));
}

/** true genau dann, wenn der Geysir jetzt ausbricht. */
export function stepGeyser(g: Geyser, dt: number): boolean {
  g.left -= dt;
  if (g.left > 0) return false;
  g.left = G.everySec;
  return true;
}

export const geyserWarns = (g: Geyser) => g.left <= G.warnSec;

export const isLava = (map: CaveMap, px: number, py: number) => map.tiles[Math.floor(py / TILE)]?.[Math.floor(px / TILE)] === 'lava';
export const onFloor = (map: CaveMap, px: number, py: number) => isFloor(map, Math.floor(px / TILE), Math.floor(py / TILE));

export type WormPhase = 'graben' | 'warnen' | 'oben';
export type WormEvent = 'warnen' | 'ausbruch' | 'spucken' | 'abtauchen';

/** Takt des Glutwurms: graben (unverwundbar), 1 s warnen, ausbrechen, oben bleiben und spucken. */
export class WormCycle {
  phase: WormPhase = 'graben';
  /** Sekunden in der aktuellen Phase. */
  t = 0;
  private upFor: number = W.upSec;
  private spit = 0;
  /** Benommen, bis die Zeit in der Phase oben so weit ist. */
  private dazedUntil = 0;

  /** near: ist er unter dem Spieler angekommen? */
  update(dt: number, near: boolean): WormEvent | null {
    this.t += dt;
    if (this.phase === 'graben') {
      if (this.t < W.digMinSec || (!near && this.t < W.digMaxSec)) return null;
      return this.enter('warnen', 'warnen');
    }
    if (this.phase === 'warnen') {
      if (this.t < W.warnSec) return null;
      this.upFor = W.upSec;
      this.dazedUntil = 0;
      this.spit = W.spitEverySec / 2;
      return this.enter('oben', 'ausbruch');
    }
    if (this.t >= this.upFor) return this.enter('graben', 'abtauchen');
    if (this.dazed) return null;
    this.spit -= dt;
    if (this.spit > 0) return null;
    this.spit = W.spitEverySec;
    return 'spucken';
  }

  /** Von einem Geysir getroffen: benommen, dafür bleibt er etwas länger oben. */
  daze() {
    this.dazedUntil = this.t + W.dazeSec;
    this.upFor = W.upSec + 1;
  }

  get dazed(): boolean { return this.phase === 'oben' && this.t < this.dazedUntil; }

  private enter(phase: WormPhase, ev: WormEvent): WormEvent {
    this.phase = phase;
    this.t = 0;
    return ev;
  }
}
