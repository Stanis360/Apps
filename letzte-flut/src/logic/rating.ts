import type { Game } from './state';

/** Nachtbewertung: Am Morgen vergibt das Hotel bis zu drei Sterne. Jeder ist am Ende der Insel einen Stempel wert. */
export const RATING = { hits: 2 };
export const STARS = ['calm', 'tidy', 'empty'] as const;
export type StarId = (typeof STARS)[number];

/** Bei Einbruch der Nacht: ab hier wird gezählt. */
export function startNight(g: Game) {
  g.dusk = { hits: g.log.hits, lost: g.lost ?? 0 };
}

/** Am Morgen. cleared: Alle Angreifer der Nacht sind besiegt. Ohne gezählten Abend, etwa aus einem älteren Spielstand, gibt es keine Bewertung. */
export function rateNight(g: Game, cleared: boolean) {
  g.rating = undefined;
  if (g.mission || !g.dusk) return;
  const got: Record<StarId, boolean> = { calm: g.log.hits - g.dusk.hits <= RATING.hits, tidy: (g.lost ?? 0) === g.dusk.lost, empty: cleared };
  g.rating = STARS.filter((s) => got[s]);
  g.stars = (g.stars ?? 0) + g.rating.length;
  g.dusk = undefined;
}
