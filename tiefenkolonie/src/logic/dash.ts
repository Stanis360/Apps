import { BALANCE } from './balance';

/** Abklingzeit in ms: Stiefel nehmen je Stufe 1 s weg, der Skillbaum danach seinen Anteil. */
export const dashCooldown = (mult: number, boots: number) => (BALANCE.dash.cooldownMs - boots * 1000) * mult;

/** Ausweichsprung: kurz aktiv, danach Abklingzeit. Richtung = Laufrichtung oder zuletzt gelaufene. */
export class Dash {
  dir = { x: 1, y: 0 };
  private last = { x: 1, y: 0 };
  private activeMs = 0;
  private cooldownLeft = 0;

  constructor(public cooldownMs: number, private readonly durationMs: number) {}

  get active(): boolean { return this.activeMs > 0; }
  get ready(): boolean { return this.cooldownLeft <= 0; }
  get readyFrac(): number { return this.ready ? 1 : 1 - this.cooldownLeft / this.cooldownMs; }

  /** Merkt sich die Laufrichtung (Stillstand wird ignoriert). */
  remember(dx: number, dy: number) {
    const len = Math.hypot(dx, dy);
    if (len > 0) this.last = { x: dx / len, y: dy / len };
  }

  tryStart(dx: number, dy: number): boolean {
    if (!this.ready) return false;
    this.remember(dx, dy);
    this.dir = { ...this.last };
    this.activeMs = this.durationMs;
    this.cooldownLeft = this.cooldownMs;
    return true;
  }

  /** Verkürzt die laufende Abklingzeit. */
  reduce(ms: number) {
    this.cooldownLeft = Math.max(0, this.cooldownLeft - ms);
  }

  update(dtMs: number) {
    this.activeMs = Math.max(0, this.activeMs - dtMs);
    this.cooldownLeft = Math.max(0, this.cooldownLeft - dtMs);
  }
}
