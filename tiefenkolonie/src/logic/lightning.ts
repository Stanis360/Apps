import { BALANCE } from './balance';
import { weaponDamageMult, type PlayerStats } from './stats';

/** Regeln des Blitzwerfers, ohne Phaser. */
const L = BALANCE.lightning;

export interface Point { x: number; y: number }
export interface Body extends Point { r: number }

export const jumpCount = (s: PlayerStats) => Math.min(L.maxJumps, L.jumps + s.jumps);
export const hopRange = (s: PlayerStats) => L.hop * (1 + s.hopRange);
export const boltInterval = (s: PlayerStats) => L.intervalSec / s.fireRateMult;
/** Schaden des i-ten Treffers einer Kette (0 = erster). */
export const boltDamage = (s: PlayerStats, gear: number, i: number) => L.damage * (1 + (L.jumpGain + s.jumpGain) * i) * weaponDamageMult(s) * gear;
/** Volle Ladung: jeder wievielte Blitz doppelt trifft, 0 = nie. */
export const surgeEvery = (s: PlayerStats) => (s.surge > 0 ? 7 - s.surge : 0);
/** Doppelter Schaden für den n-ten Blitz (ab 1)? */
export const isSurge = (s: PlayerStats, n: number) => surgeEvery(s) > 0 && n % surgeEvery(s) === 0;
export const strikesTwice = (s: PlayerStats, n: number) => s.doubleBolt && n % L.doubleEvery === 0;

/**
 * Verfolgt eine Blitzkette. `hit` bekommt jeden Treffer und meldet, ob das Ziel noch lebt.
 * Neue Gegner gehen vor; findet der Blitz keinen mehr, springt er über den Ableiter weiter,
 * von dort auch auf schon Getroffene. Der Umweg kostet keinen Sprung.
 * Ergebnis: alle Punkte der Kette, leer ohne Ziel.
 */
export function traceChain<B extends Body>(
  from: Point, bodies: B[], o: { range: number; hop: number; jumps: number; rod?: Point | null; sees: (a: Point, b: Point) => boolean },
  hit: (b: B, i: number) => boolean,
): Point[] {
  const alive = new Set(bodies), seen = new Set<B>();
  const next = (p: Point, range: number, again = false): B | null => {
    const near: { b: B; d: number }[] = [];
    for (const b of alive) {
      if (!again && seen.has(b)) continue;
      const d = Math.hypot(b.x - p.x, b.y - p.y) - b.r;
      if (d <= range) near.push({ b, d });
    }
    near.sort((a, b) => a.d - b.d);
    return near.find((n) => o.sees(p, n.b))?.b ?? null;
  };
  let cur = next(from, o.range);
  if (!cur) return [];
  const path: Point[] = [{ x: from.x, y: from.y }];
  for (let i = 0; cur && i <= o.jumps; i++) {
    const at: B = cur;
    seen.add(at);
    path.push({ x: at.x, y: at.y });
    if (!hit(at, i)) alive.delete(at);
    if (i === o.jumps) break;
    cur = next(at, o.hop);
    if (!cur && o.rod && Math.hypot(o.rod.x - at.x, o.rod.y - at.y) - at.r <= o.hop && o.sees(at, o.rod)) {
      cur = next(o.rod, o.hop) ?? next(o.rod, o.hop, true);
      if (cur) path.push({ x: o.rod.x, y: o.rod.y });
    }
  }
  return path;
}
