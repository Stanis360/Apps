import type { BuildId, Cost, Item, ToolId } from './balance';
import { clockAt } from './clock';
import type { PerkId } from './perks';
import { ISLANDS, type IslandDef } from './islands';
import { makeRng } from './rng';
import { defOf, newGame, newLog, playedSeconds, type Game, type Log, type World } from './state';

/** Motto einer Endlos-Insel: verändert nur die Zahlen der Insel, keine Regeln. */
export type Motto = 'start' | 'group' | 'wellness' | 'guards' | 'seaview' | 'short' | 'bare' | 'quiet' | 'stones';
const MOTTOS: Motto[] = ['group', 'wellness', 'guards', 'seaview', 'short', 'bare', 'quiet'];

/** Was über die einzelne Insel hinaus zählt. Steht im Spielstand. */
export interface Trip {
  /** Wie viele Inseln schon geschafft sind, und die Nächte, Sekunden und Siege von dort. */
  level: number; nights: number; seconds: number; kills: number;
  motto: Motto;
  /** Zähler der Inseln davor, für die Erfolge. */
  log: Log;
  /** Die gewürfelte Insel, damit alte Spielstände auch nach Änderungen am Würfeln passen. */
  def: IslandDef;
}

/** Insel für die Stufe level. Alles wächst ohne Obergrenze der Stufe weiter, nur die Bildlast ist gedeckelt. */
export function endlessDef(island: number, seed: number, level: number, motto: Motto): IslandDef {
  const base = ISLANDS[island], rng = makeRng(seed ^ 0x3c6ef372);
  const nights = level === 0 ? 2 : level === 1 ? 2 + Math.floor(rng() * 2) : 3 + Math.floor(rng() * (level > 3 ? 2 : 1));
  const each = <T>(n: number, f: (i: number) => T) => Array.from({ length: n }, (_, i) => f(i));
  const radius = Math.round(base.radius + (rng() - 0.5) * 4), area = (radius / base.radius) ** 2;
  const volcano = base.look === 'volcano', jungle = base.look === 'jungle';

  const crowd = (motto === 'group' ? 1.35 : motto === 'guards' || motto === 'quiet' ? 0.7 : 1);
  const waves = each(nights, (i) => Math.min(80, Math.round((7 + level * 3.5) * (1 + i * 0.45) * crowd)));
  const frogShare = motto === 'wellness' ? 0.6 : jungle ? 0.3 : level > 0 ? Math.min(0.35, 0.08 + level * 0.02) : 0;
  const bruteShare = Math.min(0.45, (volcano ? 0.05 : 0) + (level > 1 ? level * 0.015 : 0) + (motto === 'guards' ? 0.15 : 0));

  const top = 1 + 2.2 + (nights - 2) * 1.3 + (motto === 'seaview' ? 0.7 : 0);
  const effort = (nights / base.waves.length) * Math.min(1.4, 1 + level * 0.04) * (motto === 'short' ? 0.7 : 1);
  const parts = [[2, 3], [3, 4], [4, 6]][nights - 2];
  const boat = base.boat.map((stage, n): Cost => Object.fromEntries((Object.entries(stage) as [Item, number][])
    .map(([item, count]) => [item, item === 'wreck' ? parts[n - 1] : Math.max(2, Math.round(count * effort))])));
  const plenty = area * (motto === 'bare' ? 0.8 : 1);

  return {
    ...base,
    radius,
    rough: base.rough * (0.8 + rng() * 0.4),
    seaLevels: [...each(nights, (i) => Math.round((1 + ((top - 1) * i) / (nights - 1)) * 10) / 10), base.seaLevels.at(-1)!],
    waves,
    frogs: waves.map((n) => Math.round(n * frogShare)),
    brutes: waves.map((n, i) => Math.round(n * bruteShare * (i ? 1 : 0.5))),
    runners: waves.map((n) => Math.round(n * (motto === 'group' ? 0.35 : level > 0 ? 0.18 : 0.08))),
    puffers: waves.map((n) => Math.round(n * (level > 0 ? 0.1 : 0))),
    ...(base.jellies && { jellies: waves.map((n) => Math.round(n * 0.25)) }),
    hermits: waves.map((n) => Math.round(n * (motto === 'guards' ? 0.25 : level > 0 ? 0.13 : 0))),
    ...(base.eruptions && { eruptions: each(nights, (i) => Math.max(6, (24 - level - i * 3) * (motto === 'stones' ? 0.6 : 1))) }),
    boss: level > 0 && level % 2 === 0,
    daySeconds: Math.max(95, (motto === 'short' ? 115 : 145) - level * 4),
    nightSeconds: 65,
    counts: Object.fromEntries(Object.entries(base.counts).map(([k, n]) => [k, Math.round(n * (k === 'berry' || k === 'fiber' ? area : k === 'obsidian' && motto === 'stones' ? 1.8 : plenty))])) as IslandDef['counts'],
    chests: motto === 'bare' || motto === 'group' ? [...base.chests, [1.5, 3, 'supplies'], [3, top + 1, 'supplies']] : base.chests,
    boat,
    wreck: [[6], [4, 9], [4, 8, 12]][nights - 2],
  };
}

function trip(seed: number, before: { island: number; motto: Motto } | null, sums: Pick<Trip, 'level' | 'nights' | 'seconds' | 'kills' | 'log'>, plans: BuildId[], tools: ToolId[], perks: PerkId[]) {
  const rng = makeRng(seed ^ 0x1b873593);
  const pick = <T>(list: T[]) => list[Math.floor(rng() * list.length)];
  // Der Urlaub beginnt nie auf dem Vulkan, und keine Insel gleicht der davor.
  const island = pick(ISLANDS.map((_, i) => i).filter((i) => (before ? i !== before.island : i < 2)));
  const motto = before ? pick([...MOTTOS, ...(island === 2 ? ['stones' as const] : [])].filter((m) => m !== before.motto)) : 'start';
  return newGame(island, seed, plans, tools, { trip: { ...sums, motto, def: endlessDef(island, seed, sums.level, motto) }, perks });
}

/** Neuer Endlos-Urlaub, mit leeren Händen. */
export const startTrip = (seed: number, plans: BuildId[]) => trip(seed, null, { level: 0, nights: 0, seconds: 0, kills: 0, log: newLog() }, plans, [], []);

/** Nach der Flucht: die nächste Insel, eine Stufe schwerer. Werkzeug und Baupläne kommen mit. */
export const nextTrip = (g: Game, seed: number): { game: Game; world: World } =>
  trip(seed, { island: g.islandIndex, motto: g.trip!.motto }, { ...tripSums(g), log: sumLogs(g) }, g.plans, g.tools, g.perks);

function sumLogs(g: Game): Log {
  const sum = newLog(), a = g.trip!.log, b = g.log;
  for (const k of Object.keys(sum) as Exclude<keyof Log, 'partial'>[]) sum[k] = a[k] + b[k];
  return a.partial || b.partial ? { ...sum, partial: true } : sum;
}

/** Stand des ganzen Urlaubs einschließlich der laufenden Insel. level zählt die geschafften Inseln. */
export function tripSums(g: Game) {
  const t = g.trip!;
  return { level: t.level + (g.phase === 'won' ? 1 : 0), nights: t.nights + clockAt(defOf(g), g.time).day, seconds: t.seconds + playedSeconds(g), kills: t.kills + g.kills };
}
