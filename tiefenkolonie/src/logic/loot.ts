import { BALANCE } from './balance';

/** Zählt Zeit hoch, solange die Bedingung gilt; meldet einmal, wenn die Dauer erreicht ist. */
class HoldProgress {
  private t = 0;
  private done = false;
  constructor(private seconds: number) {}

  protected step(dtSec: number, active: boolean): boolean {
    if (this.done) return false;
    if (!active) { this.t = 0; return false; }
    this.t += dtSec;
    if (this.t >= this.seconds - 1e-9) { this.done = true; return true; }
    return false;
  }

  ratio(): number {
    return this.done ? 1 : Math.min(1, this.t / this.seconds);
  }

  reset(): void {
    this.t = 0;
    this.done = false;
  }
}

export class MiningProgress extends HoldProgress {
  constructor(seconds: number = BALANCE.ore.mineSeconds) { super(seconds); }
  update(dtSec: number, playerMoving: boolean, inRange: boolean): boolean {
    return this.step(dtSec, inRange && !playerMoving);
  }
}

export class ExtractProgress extends HoldProgress {
  constructor() { super(BALANCE.elevator.extractSeconds); }
  update(dtSec: number, onElevator: boolean): boolean {
    return this.step(dtSec, onElevator);
  }
}

export function lootAfterDeath(ore: number): number {
  return Math.floor(ore * BALANCE.loot.deathKeepRatio);
}

export function lootAfterExtract(ore: number): number {
  return ore;
}

/** Lässt abgebaute Erzadern nach und nach nachwachsen. */
export class OreRespawner {
  private t = 0;

  /** true, wenn jetzt eine neue Ader erscheinen soll. Bei voller Höhle läuft die Zeit nicht auf. */
  update(dtSec: number, veinCount: number): boolean {
    if (veinCount >= BALANCE.ore.maxVeins) { this.t = 0; return false; }
    this.t += dtSec;
    if (this.t >= BALANCE.ore.respawnSeconds) { this.t = 0; return true; }
    return false;
  }
}
