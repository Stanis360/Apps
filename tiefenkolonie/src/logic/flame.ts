import { BALANCE } from './balance';
import { weaponDamageMult, type PlayerStats } from './stats';

/** Regeln des Brenners, ohne Phaser. */
const F = BALANCE.flame;

export const flameRange = (s: PlayerStats) => F.range * (1 + s.flameRange);
/** Halber Öffnungswinkel in Bogenmaß. */
export const flameHalf = (s: PlayerStats) => F.halfAngle * s.flameWidth;
/** Schaden pro Sekunde im Kegel; Feuerrate zählt wie bei Kugeln. */
export const flameDps = (s: PlayerStats, gear: number) => F.dps * s.fireRateMult * weaponDamageMult(s) * gear;
export const burnDps = (s: PlayerStats, gear: number) => (F.burnDps + s.burnBonus) * weaponDamageMult(s) * gear;
export const ventDamage = (s: PlayerStats, gear: number, heat: number) => (F.vent.damage + s.ventBonus) * heat * weaponDamageMult(s) * gear;
/** Funkenflug: so weit springt das Feuer eines Besiegten. */
export const sparkRange = (s: PlayerStats) => s.sparks * F.sparkStep;

/** Kürzester Drehweg von a nach b, −π bis π. */
export const turnTo = (a: number, b: number) => Math.atan2(Math.sin(b - a), Math.cos(b - a));

/** Trifft der Kegel einen Kreis mit Radius r? Ganz nah zählt immer, sonst stünde man sicher im Gegner. */
export function inCone(from: { x: number; y: number }, angle: number, range: number, half: number, e: { x: number; y: number }, r: number): boolean {
  const d = Math.hypot(e.x - from.x, e.y - from.y);
  if (d > range + r) return false;
  if (d < r + F.touch) return true;
  return Math.abs(turnTo(angle, Math.atan2(e.y - from.y, e.x - from.x))) <= half + Math.asin(Math.min(1, r / d));
}

/** Hitze des Werfers: 0 bis 1, bei 1 fällt er eine Weile aus. */
export class Heat {
  value = 0;
  private jamLeft = 0;
  private jamTotal = 1;

  get jammed() { return this.jamLeft > 0; }
  get canVent() { return !this.jammed && this.value >= F.vent.minHeat; }

  /** Ein Zeitschritt; meldet true in dem Moment, in dem der Werfer überhitzt. */
  update(dt: number, firing: boolean, s: PlayerStats): boolean {
    if (this.jammed) {
      this.jamLeft = Math.max(0, this.jamLeft - dt);
      this.value = this.jamLeft / this.jamTotal;
      return false;
    }
    if (!firing) { this.value = Math.max(0, this.value - dt / F.coolSec); return false; }
    this.value += (dt / F.heatSec) * (1 - s.cooling);
    if (this.value < 1) return false;
    this.value = 1;
    this.jamLeft = this.jamTotal = s.jamSec;
    return true;
  }

  /** Hitzestoß: gibt die abgelassene Hitze zurück, 0 wenn er nicht geht. */
  vent(): number {
    if (!this.canVent) return 0;
    const h = this.value;
    this.value = 0;
    return h;
  }
}
