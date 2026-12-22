import { BALANCE } from './balance';
import type { PlayerStats } from './stats';

/** Regeln des Käferzähmers, ohne Phaser. */
const B = BALANCE.bugs;

/** Plätze im Rudel. */
export const bugCap = (s: PlayerStats) => Math.min(B.maxCap, B.cap + s.bugSlots);

/** Jeder wievielte besiegte Gegner ein Ei liegen lässt. */
export const killsPerEgg = (s: PlayerStats) => Math.max(2, B.killsPerEgg - s.eggFaster);

export const bugMaxHp = (s: PlayerStats, big = false) => (big ? B.brood.hp : B.hp) * (1 + s.bugPower) * s.bugHpMult;

/** Schaden pro Sekunde; Waffenschaden-Boni zählen im gleichen Maß wie beim Gewehr der anderen Klassen (+20 % sind +20 %). */
export function bugDps(s: PlayerStats, gear: number, raging: boolean, big = false): number {
  const weapon = 1 + s.damageMult - BALANCE.classes.zaehmer.damageMult;
  return (big ? B.brood.dps : B.dps) * (1 + s.bugPower) * weapon * gear * (raging ? B.call.damage : 1);
}

/** Leibwache: Anteil, um den Schaden am Spieler sinkt. */
export const guardShare = (s: PlayerStats, near: number) => Math.min(B.guardMax, s.bugGuard * near);

/** Zählt besiegte Gegner und legt Eier. */
export class EggCounter {
  private kills = 0;
  private eggs = 0;

  /** Wie viele Käfer das Ei dieses Gegners bringt: 0 = kein Ei. */
  kill(s: PlayerStats): 0 | 1 | 2 {
    this.kills++;
    if (this.kills < killsPerEgg(s)) return 0;
    this.kills = 0;
    this.eggs++;
    return s.twinEggs && this.eggs % B.twinEvery === 0 ? 2 : 1;
  }
}
