import type { IslandDef } from './islands';

export interface Clock { day: number; night: boolean; progress: number; secondsLeft: number }

/** day zählt ab 0. progress läuft innerhalb des Tages oder der Nacht von 0 bis 1. */
export function clockAt(def: IslandDef, time: number): Clock {
  const cycle = def.daySeconds + def.nightSeconds;
  const last = def.waves.length - 1;
  const day = Math.min(last, Math.floor(time / cycle));
  const t = Math.min(cycle, time - day * cycle);
  const night = t >= def.daySeconds;
  const length = night ? def.nightSeconds : def.daySeconds;
  const into = night ? t - def.daySeconds : t;
  return { day, night, progress: Math.min(1, into / length), secondsLeft: Math.max(0, length - into) };
}

/** Das Meer steigt nur nachts, gleichmäßig bis zum nächsten Pegel. */
export function seaLevel(def: IslandDef, time: number): number {
  const c = clockAt(def, time);
  const from = def.seaLevels[c.day], to = def.seaLevels[c.day + 1];
  return c.night ? from + (to - from) * c.progress : from;
}

export const totalSeconds = (def: IslandDef) => def.waves.length * (def.daySeconds + def.nightSeconds);
