/** Jede Insel der Reise ist ein Eintrag hier. Neue Inseln hinten anhängen. */
export interface IslandDef {
  id: string;
  /** Landradius in Feldern. */
  radius: number;
  peak: number;
  /** Pegel vor der ersten Nacht und nach jeder Nacht. Der letzte Wert liegt über dem Gipfel. */
  seaLevels: number[];
  /** Anzahl Krabben je Nacht. */
  waves: number[];
  daySeconds: number;
  nightSeconds: number;
  counts: { tree: number; rock: number; fiber: number; berry: number };
}

export const ISLANDS: IslandDef[] = [
  {
    id: 'strand',
    radius: 31,
    peak: 9.4,
    seaLevels: [1, 2.6, 4.6, 11],
    waves: [8, 15, 24],
    daySeconds: 180,
    nightSeconds: 90,
    counts: { tree: 150, rock: 70, fiber: 90, berry: 34 },
  },
];
