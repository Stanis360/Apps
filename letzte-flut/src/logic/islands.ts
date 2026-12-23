import type { Cost } from './balance';

export type ChestContent = 'wall' | 'trap' | 'supplies' | 'luggage' | 'parcel' | 'treasure';

/** Jede Insel der Reise ist ein Eintrag hier. Neue Inseln hinten anhängen. */
export interface IslandDef {
  id: string;
  look: 'beach' | 'jungle' | 'volcano' | 'glow';
  /** Landradius in Feldern. */
  radius: number;
  /** Wie zerklüftet die Küste ist. */
  rough: number;
  peak: number;
  /** Pegel vor der ersten Nacht und nach jeder Nacht. Der letzte Wert liegt über dem Gipfel. */
  seaLevels: number[];
  /** Angreifer je Nacht und wie viele davon Spuckfrösche sind. */
  waves: number[];
  frogs: number[];
  brutes: number[];
  /** Wie viele davon Flitzkrabben und Einsiedlerkrebse sind. Fehlt in alten Spielständen. */
  runners?: number[];
  hermits?: number[];
  puffers?: number[];
  /** Leuchtquallen, nur auf der Pilzinsel. */
  jellies?: number[];
  /** Ab dieser Höhe ist der Boden Lava und gesperrt. */
  lava?: number;
  /** Sekunden zwischen zwei Ausbrüchen, je Tag. */
  eruptions?: number[];
  /** Kommt in der letzten Nacht, die man überstehen kann, ein Boss? */
  boss?: boolean;
  /** Statt boss: welcher Boss in welcher Nacht kommt, und wie zäh er ist. Nur in Missionen. */
  bosses?: IslandDef['look'][];
  bossHp?: number;
  daySeconds: number;
  nightSeconds: number;
  counts: { tree: number; rock: number; fiber: number; berry: number; giant: number; thicket: number; obsidian: number; bounce?: number };
  /** Kisten: Höhe von, Höhe bis, Inhalt. */
  chests: [number, number, ChestContent][];
  /** Was Rumpf, Mast und Segel kosten. */
  boat: Cost[];
  /** Wrackteile, die nach jeder Nacht insgesamt angespült sein sollen. Sie bestimmen, wann die Flucht frühestens gelingt. */
  wreck: number[];
}

/** Geht die Insel in der letzten Nacht unter? In manchen Missionen kommt vorher Rettung. */
export const sinks = (def: IslandDef) => def.seaLevels.at(-1)! > def.peak;
/** Tag, in dessen Nacht der Boss kommt, sonst -1. */
export const bossNight = (def: IslandDef) => (def.boss ? def.waves.length - (sinks(def) ? 2 : 1) : -1);
/** Welcher Boss kommt in der Nacht dieses Tages? */
export const bossOn = (def: IslandDef, day: number) => (def.bosses ? (def.bosses[day] ?? null) : day === bossNight(def) ? def.look : null);
/** Angreifer einer Nacht. In der Bossnacht kommen weniger, damit der Boss die Bühne hat. */
export const waveOf = (def: IslandDef, day: number) => Math.round(def.waves[day] * (bossOn(def, day) ? 0.6 : 1));

/** Reihenfolge für Texte und Werte je Landschaft. */
export const LOOKS: IslandDef['look'][] = ['beach', 'jungle', 'volcano', 'glow'];
/** So viele Inseln hat die Geschichte. Danach kommt der Geheimtipp. */
export const STORY_ISLANDS = 3;
export const SECRET = 3;

export const ISLANDS: IslandDef[] = [
  {
    id: 'strand',
    look: 'beach',
    radius: 31,
    rough: 0.17,
    peak: 9.4,
    seaLevels: [1, 2.6, 4.6, 11],
    waves: [12, 24, 36],
    frogs: [0, 0, 0],
    brutes: [0, 0, 0],
    runners: [0, 5, 8],
    puffers: [0, 0, 4],
    hermits: [0, 3, 6],
    boss: true,
    daySeconds: 130,
    nightSeconds: 60,
    counts: { tree: 150, rock: 70, fiber: 90, berry: 34, giant: 0, thicket: 0, obsidian: 0 },
    chests: [[1.4, 2.6, 'trap'], [3, 4.6, 'supplies'], [6, 9.4, 'wall']],
    boat: [{ wood: 40, stone: 10 }, { wood: 30, stone: 12, wreck: 3 }, { fiber: 36, wreck: 4 }],
    wreck: [4, 9],
  },
  {
    id: 'dschungel',
    look: 'jungle',
    radius: 35,
    rough: 0.1,
    peak: 9.8,
    seaLevels: [1, 2.3, 3.9, 5.8, 11.5],
    waves: [9, 14, 19, 26],
    frogs: [2, 4, 6, 9],
    brutes: [0, 0, 0, 0],
    runners: [1, 2, 3, 4],
    puffers: [0, 1, 2, 3],
    hermits: [0, 1, 2, 3],
    boss: true,
    daySeconds: 150,
    nightSeconds: 65,
    counts: { tree: 150, rock: 75, fiber: 60, berry: 40, giant: 34, thicket: 110, obsidian: 0 },
    chests: [[1.4, 2.3, 'supplies'], [2.6, 3.9, 'trap'], [4.5, 5.8, 'supplies'], [6.5, 9.8, 'wall']],
    boat: [{ wood: 50, hardwood: 12 }, { hardwood: 16, stone: 18, wreck: 4 }, { fiber: 48, wreck: 6 }],
    wreck: [4, 8, 12],
  },
  {
    id: 'vulkan',
    look: 'volcano',
    radius: 35,
    rough: 0.1,
    peak: 10,
    seaLevels: [1, 2, 3.2, 4.6, 6.2, 12],
    waves: [10, 15, 20, 26, 32],
    frogs: [2, 4, 6, 8, 10],
    brutes: [0, 1, 2, 3, 5],
    runners: [2, 3, 4, 5, 6],
    puffers: [0, 1, 2, 3, 4],
    hermits: [1, 2, 3, 4, 5],
    lava: 9,
    eruptions: [24, 21, 18, 15, 13],
    boss: true,
    daySeconds: 160,
    nightSeconds: 70,
    counts: { tree: 170, rock: 95, fiber: 95, berry: 40, giant: 0, thicket: 0, obsidian: 20 },
    chests: [[1.4, 2, 'supplies'], [2.2, 3.2, 'trap'], [3.6, 4.6, 'supplies'], [5, 6.2, 'supplies'], [6.8, 8.6, 'wall']],
    boat: [{ wood: 60, obsidian: 6 }, { wood: 36, stone: 24, wreck: 5 }, { fiber: 50, obsidian: 6, wreck: 6 }],
    wreck: [3, 6, 9, 12],
  },
  // Geheimtipp nach dem Ende der Geschichte.
  {
    id: 'pilz',
    look: 'glow',
    radius: 34,
    rough: 0.13,
    peak: 9.8,
    seaLevels: [1, 2.3, 3.8, 5.6, 11.5],
    waves: [11, 17, 22, 28],
    frogs: [1, 2, 3, 4],
    brutes: [0, 1, 2, 3],
    runners: [2, 3, 4, 5],
    puffers: [0, 2, 3, 4],
    hermits: [0, 1, 2, 3],
    jellies: [3, 5, 7, 9],
    boss: true,
    daySeconds: 145,
    nightSeconds: 70,
    counts: { tree: 150, rock: 85, fiber: 85, berry: 44, giant: 26, thicket: 30, obsidian: 0, bounce: 34 },
    chests: [[1.4, 2.3, 'supplies'], [2.6, 3.8, 'trap'], [4.2, 5.6, 'supplies'], [6.2, 9.8, 'wall']],
    boat: [{ wood: 55, hardwood: 10 }, { hardwood: 12, stone: 22, wreck: 4 }, { fiber: 48, wreck: 6 }],
    wreck: [4, 8, 12],
  },
];
