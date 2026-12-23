import { nextRandom } from './rng';
import type { Game } from './state';

/** Souvenirs: Nach jeder Nacht wählt man eines von dreien. Sie gelten bis zum Ende der Insel, im Endlos-Urlaub bis zum Ende des Urlaubs. */
export const PERKS = ['flipflops', 'sunscreen', 'buffet', 'gym', 'lounger', 'magnet', 'craft', 'tape', 'urchin', 'floaties', 'energy', 'fan', 'lighter', 'shell', 'frisbee', 'flash', 'chili', 'pool', 'stopwatch', 'insurance', 'service', 'snorkel'] as const;
export type PerkId = (typeof PERKS)[number];

export const PERK = {
  speed: 1.15, armor: 0.75, hunger: 0.55, melee: 1.3, heal: 3, magnet: 3.6, yield: 1.35, repair: 2.5,
  thorns: 7, swimDamage: 0.35, swimSpeed: 1.7, dash: 0.5, push: 2.6, arc: 1.45, burn: 4, luck: 2,
};
export const has = (g: Game, id: PerkId) => g.perks.includes(id);

/** Legt drei noch nicht genommene Souvenirs zur Wahl. */
export function rollOffer(g: Game) {
  // Im Naturschutzgebiet nichts anbieten, was von selbst Tiere verletzt.
  const pool = PERKS.filter((p) => !has(g, p) && !(g.mission?.id === 'truce' && (p === 'urchin' || p === 'lighter' || p === 'frisbee' || p === 'chili')) && !(g.mission && p === 'snorkel'));
  const offer: PerkId[] = [];
  while (offer.length < 3 && pool.length) {
    const [v, s] = nextRandom(g.rng);
    g.rng = s;
    offer.push(pool.splice(Math.floor(v * pool.length), 1)[0]);
  }
  g.offer = offer.length ? offer : undefined;
}

export function choosePerk(g: Game, id: PerkId): boolean {
  if (!g.offer?.includes(id)) return false;
  g.perks.push(id);
  g.offer = undefined;
  // Siegesbeute vom Boss kommt als zweite Wahl hinterher.
  if (g.extraOffer) { g.extraOffer = false; rollOffer(g); }
  return true;
}
