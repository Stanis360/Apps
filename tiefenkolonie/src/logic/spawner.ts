import { BALANCE } from './balance';
import type { Rng } from './rng';

export type EnemyKind = 'schwaermer' | 'spucker' | 'boss';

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

  constructor(private rng: Rng, private runSec: number) {}

  /** Gibt die Gegner zurück, die jetzt erscheinen sollen. Der Boss zählt nicht gegen das Limit. */
  update(dtMs: number, tSec: number, aliveCount: number): EnemyKind[] {
    const out: EnemyKind[] = [];
    const wave = waveAt(tSec, this.runSec);
    let room = BALANCE.spawner.maxAlive - aliveCount;
    this.acc += dtMs;
    while (this.acc >= wave.intervalMs) {
      this.acc -= wave.intervalMs;
      for (let i = 0; i < wave.perSpawn && room > 0; i++, room--) {
        out.push(this.rng() < wave.spuckerChance ? 'spucker' : 'schwaermer');
      }
    }
    if (!this.bossSpawned && tSec >= this.runSec) {
      this.bossSpawned = true;
      out.push('boss');
    }
    return out;
  }
}
