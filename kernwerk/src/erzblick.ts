import { GEBAEUDE, PLANETEN } from './daten';
import type { PlanetId, Rohstoff } from './daten';
import type { Fabrik } from './fabrik';
import { dX } from './karte';

export const ERZARTEN = ['erz', 'roh', 'eigen'] as const satisfies readonly Rohstoff[];
/** So heißen die Bauplätze der Kraftwerke, die nur auf diesem Planeten stehen. */
const BAUPLATZ: Partial<Record<PlanetId, string>> = { lava: 'Heiße Spalte', wueste: 'Harter Fels', kristall: 'Resonanzfeld', sturm: 'Metallfels' };

/** Name eines Vorkommens und wofür man es braucht. */
export function erklaere(id: PlanetId, art: Rohstoff): { name: string; zweck: string } {
  const p = PLANETEN[id], w = p.waren;
  if (art === 'erz') return { name: w.erz, zweck: `Schmelze macht ${w.barren}` };
  if (art === 'roh') return { name: w.roh, zweck: `Schmelze macht ${w.stoff}` };
  const werk = GEBAEUDE[p.eigen].name;
  return p.eigenIst === 'bauplatz' ? { name: BAUPLATZ[id]!, zweck: `Bauplatz: ${werk}` } : { name: w.eis, zweck: `Strom: ${werk}` };
}

/** Kleiner Brocken in den Farben, die das Vorkommen auch auf dem Planeten hat. */
export const brocken = (id: PlanetId, art: Rohstoff): string => {
  const [mitte, hell, dunkel] = PLANETEN[id].farben[art];
  return `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 15 8 5l8-2 6 9-4 9H8z" fill="${mitte}"/><path d="M8 5l8-2-3 9-10 3z" fill="${hell}"/><path d="M13 12l9 0-4 9H8z" fill="${dunkel}"/></svg>`;
};

/** Das nächste Vorkommen dieser Art, von der Blickmitte aus gesehen, ohne die schon besuchten. */
export function naechstes(f: Fabrik, art: Rohstoff, x: number, y: number, besucht: ReadonlySet<number>): number {
  let bestes = -1, weg = Infinity;
  f.karte.vorkommen.forEach((v, i) => {
    const d = Math.hypot(dX(v.x, x), v.y - y);
    if (v.art === art && !besucht.has(i) && d < weg) { weg = d; bestes = i; }
  });
  return bestes;
}
