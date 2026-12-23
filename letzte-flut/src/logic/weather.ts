import { clockAt } from './clock';
import { makeRng } from './rng';
import { defOf, type Game } from './state';

export type WeatherKind = 'clear' | 'rain' | 'fog' | 'storm' | 'ash';

export const WEATHER = {
  /** Regen: Beeren wachsen schneller nach, Feuer hält Angreifer auf kürzere Entfernung auf. */
  regrow: 2, fireRange: 0.65,
  /** Nebel und Asche: Angreifer finden langsamer her. */
  fogSpeed: 0.8,
  /** Blitze: Abstand der Einschläge in Sekunden, Warnzeit, Umkreis, Schaden. Bauten bleiben heil. */
  boltEvery: 6.5, boltWarn: 1.5, boltRadius: 1.3, boltPlayer: 16, boltCreature: 60, boltBoss: 30,
};

/** Wetter eines Tages oder einer Nacht. Es steht mit der Insel fest, damit man es ansagen kann. */
export function weatherOf(g: Pick<Game, 'seed' | 'islandIndex' | 'trip' | 'mission'>, day: number, night: boolean): WeatherKind {
  if (g.mission) return g.mission.id === 'light' && night ? (day === 2 ? 'storm' : day === 1 ? 'rain' : 'clear') : 'clear';
  // Der Anfang der Reise bleibt schön.
  if (day === 0 && (!night || (g.islandIndex === 0 && !g.trip))) return 'clear';
  const rng = makeRng(g.seed ^ ((day * 2 + (night ? 1 : 0) + 1) * 0x9e3779b1));
  rng();
  const r = rng();
  if (defOf(g).look === 'volcano') return night && r < 0.4 ? 'ash' : 'clear';
  if (!night) return r < 0.3 ? 'rain' : 'clear';
  // Die leuchtenden Nächte der Pilzinsel sollen meistens klar sein.
  if (defOf(g).look === 'glow') return r < 0.6 ? 'clear' : r < 0.78 ? 'rain' : r < 0.9 ? 'storm' : 'fog';
  return r < 0.34 ? 'clear' : r < 0.56 ? 'rain' : r < 0.78 ? 'fog' : 'storm';
}

export function weatherNow(g: Game): WeatherKind {
  const c = clockAt(defOf(g), g.time);
  return weatherOf(g, c.day, c.night);
}
/** Stärke von 0 bis 1: Das Wetter zieht in einigen Sekunden auf und wieder ab. */
export function weatherStrength(g: Game): number {
  const def = defOf(g), c = clockAt(def, g.time), into = c.progress * (c.night ? def.nightSeconds : def.daySeconds);
  return Math.max(0, Math.min(1, into / 5, c.secondsLeft / 5));
}
