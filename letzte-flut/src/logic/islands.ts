import type { Cost } from './balance';

export type ChestContent = 'wall' | 'trap' | 'supplies';

/** Jede Insel der Reise ist ein Eintrag hier. Neue Inseln hinten anhängen. */
export interface IslandDef {
  id: string;
  look: 'beach' | 'jungle';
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
  daySeconds: number;
  nightSeconds: number;
  counts: { tree: number; rock: number; fiber: number; berry: number; giant: number; thicket: number };
  /** Kisten: Höhe von, Höhe bis, Inhalt. */
  chests: [number, number, ChestContent][];
  /** Was Rumpf, Mast und Segel kosten. */
  boat: Cost[];
  /** Wrackteile, die nach jeder Nacht insgesamt angespült sein sollen. Sie bestimmen, wann die Flucht frühestens gelingt. */
  wreck: number[];
}

export const ISLANDS: IslandDef[] = [
  {
    id: 'strand',
    look: 'beach',
    radius: 31,
    rough: 0.17,
    peak: 9.4,
    seaLevels: [1, 2.6, 4.6, 11],
    waves: [8, 15, 24],
    frogs: [0, 0, 0],
    daySeconds: 180,
    nightSeconds: 90,
    counts: { tree: 150, rock: 70, fiber: 90, berry: 34, giant: 0, thicket: 0 },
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
    waves: [10, 16, 22, 30],
    frogs: [2, 5, 8, 12],
    daySeconds: 180,
    nightSeconds: 90,
    counts: { tree: 150, rock: 75, fiber: 60, berry: 40, giant: 34, thicket: 110 },
    chests: [[1.4, 2.3, 'supplies'], [2.6, 3.9, 'trap'], [4.5, 5.8, 'supplies'], [6.5, 9.8, 'wall']],
    boat: [{ wood: 50, hardwood: 12 }, { hardwood: 16, stone: 18, wreck: 4 }, { fiber: 48, wreck: 6 }],
    wreck: [4, 8, 12],
  },
];
