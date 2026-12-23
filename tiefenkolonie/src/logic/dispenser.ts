import type { Item, Stock } from './factory';

/** Ausgabe: legt eine gewählte Ware aus dem Lager aufs Band, so schnell wie ein Band sie trägt. */
export const AUSGABE = {
  cost: { eisenbarren: 20, stahl: 10 } as Partial<Stock>,
  /** So viel bleibt immer im Lager, damit Baumaterial nicht ausgeht. */
  keep: 30,
} as const;

/** Alles, was eine Maschine vom Band braucht. */
export const PICKS = ['eisenbarren', 'kupferbarren', 'kohle', 'stahl', 'titanbarren', 'glas'] as const satisfies readonly Item[];
