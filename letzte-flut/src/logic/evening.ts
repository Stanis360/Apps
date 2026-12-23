import type { Cost } from './balance';
import { clockAt } from './clock';
import { bossOn, waveOf } from './islands';
import { makeRng } from './rng';
import { defOf, type Game } from './state';
import { weatherOf } from './weather';

/** Das Abendprogramm: Viele Nächte haben ein Motto, das man schon am Tag davor lesen kann. */
export type EveningKind = 'happy' | 'disco' | 'buffet' | 'vip' | 'moon';
export const EVENINGS: EveningKind[] = ['happy', 'disco', 'buffet', 'vip', 'moon'];

export const EVENING: Record<EveningKind, { /** Anzahl und Lebenspunkte der Angreifer. */ count: number; hp: number }> = {
  happy: { count: 1.5, hp: 0.55 },
  disco: { count: 1.25, hp: 1 },
  buffet: { count: 1.2, hp: 1 },
  vip: { count: 0.55, hp: 2 },
  moon: { count: 1, hp: 1 },
};
export const DANCE = { every: 6.5, seconds: 2.2 };
export const VIP_LOOT: Cost = { wood: 2, stone: 2 };
/** Bei Vollmond sind alle schneller. */
export const MOON = { crab: 1.12, player: 1.18 };

type Ref = Pick<Game, 'seed' | 'islandIndex' | 'trip' | 'mission'>;

/** Motto der Nacht. Die erste Nacht am Strand, Bossnächte und Missionen haben keins. */
export function eveningOf(g: Ref, day: number): EveningKind | null {
  const def = defOf(g);
  if (g.mission || bossOn(def, day) || (day === 0 && g.islandIndex === 0)) return null;
  const rng = makeRng(g.seed ^ 0x61c88647), order = [...EVENINGS], quiet: number[] = [];
  for (let i = order.length - 1; i > 0; i--) { const k = Math.floor(rng() * (i + 1)); [order[i], order[k]] = [order[k], order[i]]; }
  for (let i = 0; i <= day; i++) quiet.push(rng());
  if (quiet[day] < 0.2) return null;
  const kind = order[day % order.length];
  // Vollmond braucht klaren Himmel, und im Nebel sähe man die Tänzer nicht.
  const sky = weatherOf(g, day, true);
  return (kind === 'moon' && sky !== 'clear') || (kind === 'disco' && sky === 'fog') ? 'buffet' : kind;
}
export function eveningNow(g: Game): EveningKind | null {
  const c = clockAt(defOf(g), g.time);
  return c.night ? eveningOf(g, c.day) : null;
}

/** Angreifer dieser Nacht mit Motto. */
export function crowdOf(g: Ref, day: number): number {
  const kind = eveningOf(g, day);
  return Math.round(waveOf(defOf(g), day) * (kind ? EVENING[kind].count : 1));
}

/** Krabben-Disco: Tanzen gerade alle? Wer tanzt, läuft und beißt nicht. */
export const dancing = (time: number) => time % DANCE.every < DANCE.seconds;
