import type { Crab, Game, GameEvent } from './state';
import { has } from './perks';

/** Souvenirs, die von selbst etwas tun. */
export const GADGET = {
  frisbee: { radius: 1.3, turn: 3.6, reach: 0.5, damage: 9, rest: 0.45 },
  flash: { radius: 4.2, seconds: 2.2 }, insurance: { health: 45, radius: 4.5, fling: 0.35 },
  stopwatch: 1.6, stopwatchHeal: 5, pool: 1.6, poolRadius: 1.3, lungs: 2,
};
export const frisbeeAt = (g: Game, n = 0) => { const a = g.time * GADGET.frisbee.turn + n * Math.PI, r = GADGET.frisbee.radius; return { x: g.player.x + Math.cos(a) * r, y: g.player.y - 0.2 + Math.sin(a) * r * 0.9 }; };

/** Die Frisbeescheibe kreist um den Spieler und trifft, was ihr in den Weg kommt. */
export function frisbee(g: Game, radius: (c: Crab) => number, strike: (c: Crab, damage: number) => void) {
  if (!has(g, 'frisbee')) return;
  const F = GADGET.frisbee, at = frisbeeAt(g);
  for (const c of g.crabs) {
    if (c.hp <= 0 || c.kind === 'gold' || c.guard || (c.discAt ?? -9) > g.time - F.rest || Math.hypot(c.x - at.x, c.y - at.y) > F.reach + radius(c)) continue;
    c.discAt = g.time;
    strike(c, F.damage);
  }
}

/** Knapp ausgewichen: Blitz! Wer nah dran ist, steht kurz benommen da. */
export function dazzle(g: Game, out: GameEvent[]) {
  if (!has(g, 'flash')) return;
  for (const c of g.crabs) if (c.kind !== 'boss' && Math.hypot(c.x - g.player.x, c.y - g.player.y) < GADGET.flash.radius) c.dazed = g.time + GADGET.flash.seconds;
  out.push({ type: 'dazzle' });
}

/** Die Reiserücktrittsversicherung zahlt genau einmal je Insel. */
export function insured(g: Game, out: GameEvent[]): boolean {
  if (!has(g, 'insurance') || g.claimed) return false;
  g.claimed = true;
  g.player.health = GADGET.insurance.health;
  for (const c of g.crabs) if (c.kind !== 'boss' && c.kind !== 'jelly' && Math.hypot(c.x - g.player.x, c.y - g.player.y) < GADGET.insurance.radius) c.flung = { to: Math.atan2(c.y - g.player.y, c.x - g.player.x), until: g.time + GADGET.insurance.fling };
  out.push({ type: 'insured' });
  return true;
}
