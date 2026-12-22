/** Alle Zahlen und Texte des Spiels. */
export type PlanetId = 'eis' | 'lava';
export type Rohstoff = 'erz' | 'roh' | 'eigen';
export type Ware = 'erz' | 'roh' | 'eis' | 'barren' | 'stoff' | 'rohr';
export type Typ = 'band' | 'mine' | 'schmelze' | 'montage' | 'wind' | 'solar' | 'zelle' | 'geo' | 'bohrer' | 'kraft' | 'kapsel';

export interface GebaeudeDaten {
  name: string;
  /** Kantenlänge in Feldern. */
  groesse: 1 | 2;
  text: string;
  barren: number;
  stoff: number;
  /** Strombedarf in MW, wenn die Maschine arbeitet. */
  bedarf: number;
}

export const GEBAEUDE: Record<Typ, GebaeudeDaten> = {
  band: { name: 'Förderband', groesse: 1, barren: 1, stoff: 0, bedarf: 0, text: 'Bringt Waren von Feld zu Feld. Mit gedrückter Maus ziehen.' },
  mine: { name: 'Bohrmine', groesse: 1, barren: 10, stoff: 0, bedarf: 0.2, text: 'Fördert, was unter ihr liegt, und legt es auf ein Band daneben.' },
  schmelze: { name: 'Schmelze', groesse: 1, barren: 15, stoff: 0, bedarf: 0.4, text: 'Macht Barren aus Erz und {stoff} aus {roh}.' },
  montage: { name: 'Montagewerk', groesse: 2, barren: 30, stoff: 0, bedarf: 1, text: 'Baut aus 2 {stoff} und 1 Barren ein Bohrrohr.' },
  wind: { name: 'Windrad', groesse: 1, barren: 8, stoff: 0, bedarf: 0, text: 'Liefert 0,5 MW, Tag und Nacht.' },
  solar: { name: 'Solarfeld', groesse: 1, barren: 5, stoff: 10, bedarf: 0, text: 'Liefert nur am Tag Strom, hier bis zu {sonne} MW.' },
  zelle: { name: 'Brennstoffzelle', groesse: 2, barren: 25, stoff: 0, bedarf: 0, text: 'Liefert 4 MW, solange Wassereis per Band ankommt.' },
  geo: { name: 'Erdwärmewerk', groesse: 2, barren: 25, stoff: 0, bedarf: 0, text: 'Liefert bis zu 4 MW, steht nur auf heißen Spalten. Wird schwächer, wenn der Planet abkühlt.' },
  bohrer: { name: 'Kernbohrer', groesse: 2, barren: 60, stoff: 0, bedarf: 3, text: 'Setzt Bohrrohre aneinander, bis zum Kern. Braucht Strom, je Schicht mehr. Nur einer je Planet.' },
  kraft: { name: 'Tiefenkraftwerk', groesse: 2, barren: 30, stoff: 20, bedarf: 0, text: 'Macht Strom aus der Hitze im Schacht. Je tiefer der Schacht, desto mehr, bis zu 6 MW.' },
  kapsel: { name: 'Landekapsel', groesse: 2, barren: 0, stoff: 0, bedarf: 0, text: 'Dein Lager. Nimmt Barren und {stoff} vom Band an. Daraus baust du.' },
};

export const TEMPO = {
  /** Felder je Sekunde. */
  band: 2,
  /** Mindestabstand zweier Waren auf dem Band, in Feldern. */
  bandAbstand: 0.36,
  /** Sekunden je Stück bei vollem Strom. */
  mine: 4,
  schmelze: 2,
  montage: 12,
  /** Sekunden je Wassereis. */
  zelle: 4,
  /** Tempo ohne Strom. */
  ohneStrom: 0.4,
};

export const STROM = { wind: 0.5, solar: 1, zelle: 4, geo: 4, kraft: 6 };
export const START_BARREN = 100;
export const ROHRE = 60;
export const TAG_SEKUNDEN = 240;
/** Drei Schichten bis zum Kern: Sekunden je Rohr und Strombedarf des Kernbohrers. */
export const SCHICHTEN = [
  { bis: 13, sekunden: 10, mw: 3 },
  { bis: 30, sekunden: 20, mw: 6 },
  { bis: ROHRE, sekunden: 30, mw: 10 },
];

export interface PlanetDaten {
  name: string;
  text: string;
  waren: Record<Ware, string>;
  eigen: 'zelle' | 'geo';
  eigenName: string;
  sonne: number;
  /** Name, Farbe und äußerer Rand (Anteil am Radius), von außen nach innen. */
  schichten: [string, string, number][];
  farben: Record<Rohstoff, [string, string, string]>;
  barrenFarbe: string;
  stoffFarbe: string;
  boden: string;
  nacht: [number, number, number];
}

export const PLANETEN: Record<PlanetId, PlanetDaten> = {
  eis: {
    name: 'Eisplanet',
    text: 'Nickelerz und Methaneis liegen unter dem Schnee. Die Sonne ist weit weg, dafür liefert Wassereis Strom.',
    waren: { erz: 'Nickelerz', roh: 'Methaneis', eis: 'Wassereis', barren: 'Nickelbarren', stoff: 'Folie', rohr: 'Bohrrohr' },
    eigen: 'zelle', eigenName: 'Brennstoffzellen', sonne: 0.4,
    schichten: [['Eispanzer', '#c4dde8', 1], ['Ozean', '#2f7fa6', 0.84], ['Gestein', '#6b5a66', 0.62], ['Kern', '#ff9a3c', 0.25]],
    farben: { erz: ['#6f7a5e', '#a3ad8b', '#4f573f'], roh: ['#b98fd0', '#e6cdf0', '#8a63a5'], eigen: ['#5fb4de', '#e2f6ff', '#3a86b4'] },
    barrenFarbe: '#c5cbb4', stoffFarbe: '#9fd8ec', boden: '#a9c6d5', nacht: [38, 46, 96],
  },
  lava: {
    name: 'Lavaplanet',
    text: 'Titanerz und Basalt liegen offen da. Strom kommt aus heißen Spalten, aber Lavaflüsse nehmen dir Platz.',
    waren: { erz: 'Titanerz', roh: 'Basalt', eis: 'Wassereis', barren: 'Titanbarren', stoff: 'Basaltfaser', rohr: 'Bohrrohr' },
    eigen: 'geo', eigenName: 'Erdwärme', sonne: 1.5,
    schichten: [['Kruste', '#5d464d', 1], ['Magma', '#e2501b', 0.86], ['Mantel', '#8f2f22', 0.68], ['Kern', '#ffc94f', 0.27]],
    farben: { erz: ['#5d74a8', '#a9bde6', '#3d4f7c'], roh: ['#8d868f', '#bdb6be', '#5e5862'], eigen: ['#ff7a1f', '#ffd25a', '#a52a12'] },
    barrenFarbe: '#b9c4dc', stoffFarbe: '#b8935e', boden: '#574046', nacht: [36, 22, 62],
  },
};

export const zahl = (n: number, stellen = 1): string => n.toFixed(stellen).replace('.', ',');

export function beschreibung(typ: Typ, id: PlanetId): string {
  const p = PLANETEN[id];
  return GEBAEUDE[typ].text.replace('{stoff}', p.waren.stoff).replace('{roh}', p.waren.roh).replace('{sonne}', zahl(STROM.solar * p.sonne));
}

export function kostenText(typ: Typ, id: PlanetId): string {
  const { barren, stoff } = GEBAEUDE[typ];
  return `${barren} Barren${stoff ? `, ${stoff} ${PLANETEN[id].waren.stoff}` : ''}`;
}
