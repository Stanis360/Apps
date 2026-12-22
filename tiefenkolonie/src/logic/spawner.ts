import { BALANCE } from './balance';
import type { Rng } from './rng';
import { LAYERS, type EnemyKind, type LayerId } from './layers';

export type { EnemyKind } from './layers';

/** Wellenstärke zum Zeitpunkt tSec, relativ zur Lauflänge runSec. */
export function waveAt(tSec: number, runSec: number): { intervalMs: number; perSpawn: number; spuckerChance: number } {
  const p = Math.min(1, Math.max(0, tSec / runSec));
  return {
    intervalMs: Math.round(1800 - 1400 * p),
    perSpawn: Math.round(2 + 8 * p),
    spuckerChance: p < 0.3 ? 0 : (0.35 * (p - 0.3)) / 0.7,
  };
}

export class Spawner {
  private acc = 0;
  private bossSpawned = false;
  private swarmMs = 0;
  /** Faktor auf die Wellen: im Urnest kleiner, wenn Nester zerstört sind. */
  waves = 1;

  /** from: Stelle des Einsatzes (0 … 1), bei der die Wellen beginnen; bosses: kommen gemeinsam am Ende. */
  constructor(
    private rng: Rng, private runSec: number, private layer: LayerId = 1,
    private from = 0, private bosses: EnemyKind[] = [LAYERS[layer].boss],
  ) {}

  /** Fortschritt der Wellen, ab 1 kommt der Boss. */
  private progress(tSec: number): number {
    return this.from + (1 - this.from) * (tSec / this.runSec);
  }

  /** Gibt die Gegner zurück, die jetzt erscheinen sollen. Bosse zählen nicht gegen das Limit. */
  update(dtMs: number, tSec: number, aliveCount: number): EnemyKind[] {
    const out: EnemyKind[] = [];
    const p = this.progress(tSec);
    const wave = waveAt(p, 1);
    const L = LAYERS[this.layer];
    let room = L.maxAlive - aliveCount;
    this.acc += dtMs;
    while (this.acc >= wave.intervalMs) {
      this.acc -= wave.intervalMs;
      for (let i = 0; i < wave.perSpawn * L.spawnMult * this.waves && room > 0; i++, room--) {
        if (p >= L.panzerFrom && this.rng() < L.panzerShare) out.push('panzerkaefer');
        else out.push(this.extra(p) ?? (this.rng() < wave.spuckerChance ? 'spucker' : 'schwaermer'));
      }
    }
    if (!this.bossSpawned && tSec >= this.runSec) {
      this.bossSpawned = true;
      out.push(...this.bosses);
    }
    return out;
  }

  /** Besondere Gegner der Schicht, sonst null. */
  private extra(p: number): EnemyKind | null {
    const list = LAYERS[this.layer].extra.filter((x) => p >= x.from);
    if (!list.length) return null;
    let r = this.rng();
    for (const x of list) if ((r -= x.share) < 0) return x.kind;
    return null;
  }

  /** 0 oder die Größe eines Splitterflieger-Schwarms, der jetzt fällig ist. Bei vollem Limit wartet der Schwarm. */
  swarmDue(dtMs: number, tSec: number, aliveCount = 0): number {
    if (!LAYERS[this.layer].swarms) return 0;
    const F = BALANCE.splitterflieger;
    const p = Math.min(1, Math.max(0, this.progress(tSec)));
    this.swarmMs += dtMs;
    if (this.swarmMs < F.swarmEveryMs + (F.swarmEveryLateMs - F.swarmEveryMs) * p) return 0;
    if (aliveCount >= LAYERS[this.layer].maxAlive) return 0;
    this.swarmMs = 0;
    return F.swarmMin + Math.floor(this.rng() * (F.swarmMax - F.swarmMin + 1));
  }
}
