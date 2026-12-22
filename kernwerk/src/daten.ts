/** Alle Zahlen und Texte des Spiels. */
export type PlanetId = 'eis' | 'lava';
export type Rohstoff = 'erz' | 'roh' | 'eigen';
export type TeilId = 'zahnrad' | 'spule' | 'motor' | 'krone' | 'turbine' | 'steuer' | 'kern';
export type Ware = 'erz' | 'roh' | 'eis' | 'barren' | 'stoff' | 'rohr' | TeilId;
/** Gesteinsproben je Schicht. Sie liegen nur im Lager, nie auf Bändern. */
export type Probe = 'probe1' | 'probe2' | 'probe3';
export type Posten = 'barren' | 'stoff' | Probe | TeilId;
export type Kosten = Partial<Record<Posten, number>>;
export type Typ = 'band' | 'mine' | 'schmelze' | 'montage' | 'wind' | 'solar' | 'zelle' | 'geo' | 'bohrer' | 'kraft' | 'kapsel'
  | 'labor' | 'teilewerk' | Freischaltbar;
/** Gebäude, die erst erforscht werden. Die Forschung heißt wie das Gebäude. */
export const FREISCHALTBAR = ['tunnel', 'verteiler', 'filter', 'puffer', 'akku', 'grossmine', 'grossschmelze', 'station', 'frachter', 'pumpe', 'methan', 'fusion', 'lavapumpe', 'lavaschmelze', 'magma'] as const;
export type Freischaltbar = (typeof FREISCHALTBAR)[number];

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
  bohrer: { name: 'Kernbohrer', groesse: 2, barren: 60, stoff: 0, bedarf: 3, text: 'Setzt Bohrrohre aneinander, bis zum Kern. Braucht Strom, je Schicht mehr. Holt ab der zweiten Schicht Gesteinsproben ins Lager.' },
  kraft: { name: 'Tiefenkraftwerk', groesse: 2, barren: 30, stoff: 20, bedarf: 0, text: 'Macht Strom aus der Hitze im Schacht. Je tiefer der Schacht, desto mehr, bis zu 6 MW.' },
  kapsel: { name: 'Landekapsel', groesse: 2, barren: 0, stoff: 0, bedarf: 0, text: 'Dein Lager. Nimmt Barren, {stoff} und Bauteile vom Band an. Daraus baust und forschst du.' },
  labor: { name: 'Labor', groesse: 2, barren: 40, stoff: 0, bedarf: 2, text: 'Forscht mit Material aus deinem Lager. Mehrere Labore forschen gemeinsam und damit schneller.' },
  teilewerk: { name: 'Teilewerk', groesse: 2, barren: 40, stoff: 0, bedarf: 1, text: 'Baut Bauteile für den Leistungsbaum. Zutaten kommen per Band, Proben holt es selbst aus dem Lager.' },
  tunnel: { name: 'Tunnel', groesse: 1, barren: 5, stoff: 0, bedarf: 0, text: 'Das erste Stück ist der Eingang, das zweite in gleicher Richtung der Ausgang. Dazwischen passen bis zu fünf Felder.' },
  verteiler: { name: 'Verteiler', groesse: 1, barren: 5, stoff: 0, bedarf: 0, text: 'Teilt ein Band gleichmäßig auf alle Bänder auf, die von ihm wegführen, oder führt mehrere zusammen.' },
  filter: { name: 'Filter', groesse: 1, barren: 8, stoff: 0, bedarf: 0, text: 'Die gewählte Ware geht geradeaus, alles andere auf die Bänder an den Seiten.' },
  puffer: { name: 'Zwischenlager', groesse: 1, barren: 20, stoff: 0, bedarf: 0, text: 'Puffert bis zu 200 Waren zwischen zwei Bändern.' },
  akku: { name: 'Akku', groesse: 1, barren: 40, stoff: 10, bedarf: 0, text: 'Speichert überschüssigen Strom für später, ohne Ausbau 4 MW für 50 Sekunden.' },
  grossmine: { name: 'Großmine', groesse: 2, barren: 80, stoff: 0, bedarf: 1.2, text: 'Fördert so viel wie sechs Bohrminen. Alle vier Felder müssen auf demselben Rohstoff liegen.' },
  grossschmelze: { name: 'Großschmelze', groesse: 2, barren: 120, stoff: 0, bedarf: 2.4, text: 'Ersetzt sechs Schmelzen: macht Barren aus Erz und {stoff} aus {roh}.' },
  station: { name: 'Drohnenstation', groesse: 2, barren: 60, stoff: 30, bedarf: 0.5, text: 'Drohnen fliegen Waren von einer Station, die verschickt, zu Stationen, die diese Ware empfangen.' },
  frachter: { name: 'Raumfrachter', groesse: 2, barren: 150, stoff: 50, bedarf: 0, text: 'Startet mit je 50 Waren und bringt Barren und {stoff} ins Lager deines anderen Planeten.' },
  pumpe: { name: 'Ozeanpumpe', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Steht auf dem Wasser und holt viermal so viel Wassereis wie eine Bohrmine.' },
  methan: { name: 'Methankraftwerk', groesse: 2, barren: 80, stoff: 40, bedarf: 0, text: 'Liefert 8 MW, solange Methaneis per Band ankommt.' },
  fusion: { name: 'Fusionsreaktor', groesse: 2, barren: 300, stoff: 150, bedarf: 0, text: 'Liefert 40 MW aus dem Deuterium im Wassereis. Braucht jede Sekunde eines.' },
  lavapumpe: { name: 'Lavapumpe', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Steht auf der Lava und holt viermal so viel Titanerz wie eine Bohrmine.' },
  lavaschmelze: { name: 'Lavaschmelze', groesse: 1, barren: 40, stoff: 0, bedarf: 0.4, text: 'Steht neben oder auf der Lava und arbeitet doppelt so schnell wie eine Schmelze.' },
  magma: { name: 'Magmakraftwerk', groesse: 2, barren: 150, stoff: 80, bedarf: 0, text: 'Steht mit mindestens einem Feld in der Lava und liefert 20 MW.' },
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
  methan: 2,
  fusion: 1,
  /** Sekunden je Ware der Pumpen. */
  pumpe: 1,
  frachter: 20,
  /** Felder je Sekunde. */
  drohne: 6,
  /** Tempo ohne Strom. */
  ohneStrom: 0.4,
};

export const STROM = { wind: 0.5, solar: 1, zelle: 4, geo: 4, kraft: 6, methan: 8, fusion: 40, magma: 20 };
/** MW-Sekunden je Akku. */
export const AKKU = 200;
export const TUNNEL_WEITE = 5;
/** Proben je Rohr ab der zweiten Schicht. */
export const PROBEN = 10;
export const START_BARREN = 100;
export const ROHRE = 60;
export const TAG_SEKUNDEN = 240;
/** Drei Schichten bis zum Kern: Sekunden je Rohr und Strombedarf des Kernbohrers. */
export const SCHICHTEN = [
  { bis: 13, sekunden: 10, mw: 3 },
  { bis: 30, sekunden: 20, mw: 6 },
  { bis: ROHRE, sekunden: 30, mw: 10 },
];

export interface TeilDaten { name: string; mehr: string; ab: string; tiefe: number; sekunden: number; aus: Partial<Record<Ware | Probe, number>> }
/** Bauteile aus dem Teilewerk. Gezahlt wird damit nur im Leistungsbaum. */
export const TEILE: Record<TeilId, TeilDaten> = {
  zahnrad: { name: 'Zahnrad', mehr: 'Zahnräder', ab: 'Von Anfang an', tiefe: 0, sekunden: 3, aus: { barren: 2 } },
  spule: { name: 'Spule', mehr: 'Spulen', ab: 'Von Anfang an', tiefe: 0, sekunden: 4, aus: { barren: 1, stoff: 1 } },
  motor: { name: 'Motor', mehr: 'Motoren', ab: 'Von Anfang an', tiefe: 0, sekunden: 5, aus: { zahnrad: 2, spule: 1 } },
  krone: { name: 'Bohrkrone', mehr: 'Bohrkronen', ab: 'Ab der zweiten Schicht', tiefe: 13, sekunden: 6, aus: { barren: 3, probe1: 2 } },
  turbine: { name: 'Turbine', mehr: 'Turbinen', ab: 'Ab der zweiten Schicht', tiefe: 13, sekunden: 8, aus: { motor: 1, stoff: 4 } },
  steuer: { name: 'Steuergerät', mehr: 'Steuergeräte', ab: 'Ab der dritten Schicht', tiefe: 30, sekunden: 8, aus: { spule: 2, probe2: 2 } },
  kern: { name: 'Kernlegierung', mehr: 'Kernlegierungen', ab: 'Am Kern', tiefe: ROHRE, sekunden: 10, aus: { barren: 5, probe3: 1 } },
};
export const TEIL_IDS = Object.keys(TEILE) as TeilId[];
export const PROBEN_IDS: Probe[] = ['probe1', 'probe2', 'probe3'];
export const istProbe = (w: string): w is Probe => w.startsWith('probe');

export interface PlanetDaten {
  name: string;
  text: string;
  waren: Record<Exclude<Ware, TeilId>, string>;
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

/** Name einer Ware oder Probe, bei Bauteilen passend zur Menge. */
export function postenName(w: Ware | Probe, id: PlanetId, menge = 2): string {
  if (istProbe(w)) return `${menge === 1 ? 'Probe' : 'Proben'}: ${PLANETEN[id].schichten[Number(w[5])][0]}`;
  if (w in TEILE) return menge === 1 ? TEILE[w as TeilId].name : TEILE[w as TeilId].mehr;
  return PLANETEN[id].waren[w as Exclude<Ware, TeilId>];
}

export function kostenText({ barren, stoff }: { barren: number; stoff: number }, id: PlanetId): string {
  return `${barren} Barren${stoff ? `, ${stoff} ${PLANETEN[id].waren.stoff}` : ''}`;
}
