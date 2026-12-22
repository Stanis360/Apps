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

  constructor(private rng: Rng, private runSec: number, private layer: LayerId = 1) {}

  /** Gibt die Gegner zurück, die jetzt erscheinen sollen. Der Boss zählt nicht gegen das Limit. */
  update(dtMs: number, tSec: number, aliveCount: number): EnemyKind[] {
    const out: EnemyKind[] = [];
    const wave = waveAt(tSec, this.runSec);
    const L = LAYERS[this.layer];
    const p = tSec / this.runSec;
    let room = L.maxAlive - aliveCount;
    this.acc += dtMs;
    while (this.acc >= wave.intervalMs) {
      this.acc -= wave.intervalMs;
      for (let i = 0; i < wave.perSpawn * L.spawnMult && room > 0; i++, room--) {
        if (p >= L.panzerFrom && this.rng() < L.panzerShare) out.push('panzerkaefer');
        else out.push(this.rng() < wave.spuckerChance ? 'spucker' : 'schwaermer');
      }
    }
    if (!this.bossSpawned && tSec >= this.runSec) {
      this.bossSpawned = true;
      out.push(L.boss);
    }
    return out;
  }

  /** 0 oder die Größe eines Splitterflieger-Schwarms, der jetzt fällig ist. Bei vollem Limit wartet der Schwarm. */
  swarmDue(dtMs: number, tSec: number, aliveCount = 0): number {
    if (!LAYERS[this.layer].swarms) return 0;
    const F = BALANCE.splitterflieger;
    const p = Math.min(1, Math.max(0, tSec / this.runSec));
    this.swarmMs += dtMs;
    if (this.swarmMs < F.swarmEveryMs + (F.swarmEveryLateMs - F.swarmEveryMs) * p) return 0;
    if (aliveCount >= LAYERS[this.layer].maxAlive) return 0;
    this.swarmMs = 0;
    return F.swarmMin + Math.floor(this.rng() * (F.swarmMax - F.swarmMin + 1));
  }
}
