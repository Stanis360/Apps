/** Alle Zahlen und Texte des Spiels. */
export type PlanetId = 'eis' | 'lava' | 'wueste' | 'salz';
export const PLANET_IDS: PlanetId[] = ['eis', 'lava', 'wueste', 'salz'];
/** Hier kann eine neue Reise beginnen. Die anderen Planeten musst du anfliegen. */
export const STARTPLANETEN: PlanetId[] = ['eis', 'lava'];
export type Rohstoff = 'erz' | 'roh' | 'eigen';
export type TeilId = 'zahnrad' | 'spule' | 'motor' | 'krone' | 'turbine' | 'steuer' | 'kern' | 'formfeder' | 'kernrechner' | 'grosszelle';
export type Ware = 'erz' | 'roh' | 'eis' | 'barren' | 'stoff' | 'rohr' | TeilId;
/** Gesteinsproben je Schicht. Sie liegen nur im Lager, nie auf Bändern. */
export type Probe = 'probe1' | 'probe2' | 'probe3';
/** Barren von anderen Planeten. Sie kommen per Raumfrachter ins Lager und nur von dort ins Teilewerk. */
export type Metall = 'nickel' | 'titan' | 'silizium' | 'lithium';
export type Zutat = Ware | Probe | Metall;
export type Posten = 'barren' | 'stoff' | Probe | Metall | TeilId;
export type Kosten = Partial<Record<Posten, number>>;
export type Typ = 'band' | 'mine' | 'schmelze' | 'montage' | 'wind' | 'mast' | 'solar' | Eigenwerk | 'bohrer' | 'kraft' | 'kapsel'
  | 'labor' | 'teilewerk' | 'frachter' | 'rampe' | 'laterne' | 'umspannwerk' | 'taktgeber' | Freischaltbar;
/** Das eigene Kraftwerk jedes Planeten. */
export type Eigenwerk = 'zelle' | 'geo' | 'turm' | 'osmose';
/** Gebäude, die erst erforscht werden. Die Forschung heißt wie das Gebäude. */
export const FREISCHALTBAR = ['tunnel', 'verteiler', 'filter', 'puffer', 'akku', 'grossmine', 'grossschmelze', 'station', 'pumpe', 'methan', 'fusion', 'lavapumpe', 'lavaschmelze', 'magma', 'sandpumpe', 'sonnenofen', 'solepumpe', 'elektrolyse', 'solarteich'] as const;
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
  mast: { name: 'Strommast', groesse: 1, barren: 15, stoff: 0, bedarf: 0, text: 'Nimmt den Strom aller Kraftwerke in seinem Umkreis auf und verteilt ihn dort kabellos. Berühren sich zwei Kreise, teilen sich die Masten ihren Strom.' },
  solar: { name: 'Solarfeld', groesse: 1, barren: 5, stoff: 10, bedarf: 0, text: 'Liefert nur am Tag Strom, hier bis zu {sonne} MW.' },
  zelle: { name: 'Brennstoffzelle', groesse: 2, barren: 25, stoff: 0, bedarf: 0, text: 'Liefert 4 MW, solange Wassereis per Band ankommt.' },
  geo: { name: 'Erdwärmewerk', groesse: 2, barren: 25, stoff: 0, bedarf: 0, text: 'Liefert bis zu 4 MW, steht nur auf heißen Spalten. Wird schwächer, wenn der Planet abkühlt.' },
  bohrer: { name: 'Kernbohrer', groesse: 2, barren: 60, stoff: 0, bedarf: 3, text: 'Setzt Bohrrohre aneinander, bis zum Kern. Braucht Strom, je Schicht mehr. Holt ab der zweiten Schicht Gesteinsproben ins Lager.' },
  kraft: { name: 'Tiefenkraftwerk', groesse: 2, barren: 30, stoff: 20, bedarf: 0, text: 'Macht Strom aus der Hitze im Schacht. Je tiefer der Schacht, desto mehr, bis zu 6 MW.' },
  kapsel: { name: 'Landekapsel', groesse: 2, barren: 0, stoff: 0, bedarf: 0, text: 'Dein Lager. Nimmt Barren, {stoff} und Bauteile vom Band an. Daraus baust und forschst du.' },
  labor: { name: 'Labor', groesse: 2, barren: 40, stoff: 0, bedarf: 2, text: 'Forscht mit Material aus deinem Lager. Mehrere Labore forschen gemeinsam und damit schneller.' },
  teilewerk: { name: 'Teilewerk', groesse: 2, barren: 40, stoff: 0, bedarf: 1, text: 'Baut Bauteile. Zutaten kommen per Band, Proben und Barren anderer Planeten holt es selbst aus dem Lager.' },
  laterne: { name: 'Laterne', groesse: 1, barren: 3, stoff: 0, bedarf: 0, text: 'Macht nachts Licht. Lädt sich am Tag selbst auf und braucht keinen Mast.' },
  umspannwerk: { name: 'Umspannwerk', groesse: 2, barren: 150, stoff: 60, bedarf: 0, text: 'Ein Strommast mit doppelter Reichweite. Verbindet sich mit allen Masten, deren Kreis seinen berührt.' },
  taktgeber: { name: 'Taktgeber', groesse: 1, barren: 200, stoff: 100, bedarf: 4, text: 'Alle Maschinen, die ihn direkt berühren, arbeiten 50 % schneller. Zwei Taktgeber an einer Maschine wirken doppelt, mehr bringen nichts.' },
  tunnel: { name: 'Tunnel', groesse: 1, barren: 5, stoff: 0, bedarf: 0, text: 'Das erste Stück ist der Eingang, das zweite in gleicher Richtung der Ausgang. Dazwischen passen bis zu fünf Felder.' },
  verteiler: { name: 'Verteiler', groesse: 1, barren: 5, stoff: 0, bedarf: 0, text: 'Teilt ein Band gleichmäßig auf alle Bänder auf, die von ihm wegführen, oder führt mehrere zusammen.' },
  filter: { name: 'Filter', groesse: 1, barren: 8, stoff: 0, bedarf: 0, text: 'Die gewählte Ware geht geradeaus, alles andere auf die Bänder an den Seiten.' },
  puffer: { name: 'Zwischenlager', groesse: 1, barren: 20, stoff: 0, bedarf: 0, text: 'Puffert bis zu 200 Waren zwischen zwei Bändern.' },
  akku: { name: 'Akku', groesse: 1, barren: 40, stoff: 10, bedarf: 0, text: 'Speichert überschüssigen Strom für später, ohne Ausbau 4 MW für 50 Sekunden.' },
  grossmine: { name: 'Großmine', groesse: 2, barren: 80, stoff: 0, bedarf: 1.2, text: 'Fördert so viel wie sechs Bohrminen. Alle vier Felder müssen auf demselben Rohstoff liegen.' },
  grossschmelze: { name: 'Großschmelze', groesse: 2, barren: 120, stoff: 0, bedarf: 2.4, text: 'Ersetzt sechs Schmelzen: macht Barren aus Erz und {stoff} aus {roh}.' },
  station: { name: 'Drohnenstation', groesse: 2, barren: 60, stoff: 30, bedarf: 0.5, text: 'Drohnen fliegen Waren von einer Station, die verschickt, zu Stationen, die diese Ware empfangen.' },
  frachter: { name: 'Raumfrachter', groesse: 2, barren: 150, stoff: 50, bedarf: 0, text: 'Bringt Barren, {stoff} und Bauteile ins Lager eines anderen Planeten. Startet, sobald eine Ware voll geladen ist.' },
  rampe: { name: 'Startrampe', groesse: 2, barren: 200, stoff: 100, bedarf: 0, text: 'Hier wird dein Schiff für den Flug zum nächsten Planeten beladen, per Band oder aus dem Lager. Die Ladung hast du nach der Landung dabei.' },
  pumpe: { name: 'Ozeanpumpe', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Steht auf dem Wasser und holt viermal so viel Wassereis wie eine Bohrmine.' },
  methan: { name: 'Methankraftwerk', groesse: 2, barren: 80, stoff: 40, bedarf: 0, text: 'Liefert 8 MW, solange Methaneis per Band ankommt.' },
  fusion: { name: 'Fusionsreaktor', groesse: 2, barren: 300, stoff: 150, bedarf: 0, text: 'Liefert 40 MW aus dem Deuterium im Wassereis. Braucht jede Sekunde eines.' },
  lavapumpe: { name: 'Lavapumpe', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Steht auf der Lava und holt viermal so viel Titanerz wie eine Bohrmine.' },
  lavaschmelze: { name: 'Lavaschmelze', groesse: 1, barren: 40, stoff: 0, bedarf: 0.4, text: 'Steht neben oder auf der Lava und arbeitet doppelt so schnell wie eine Schmelze.' },
  magma: { name: 'Magmakraftwerk', groesse: 2, barren: 150, stoff: 80, bedarf: 0, text: 'Steht mit mindestens einem Feld in der Lava und liefert 20 MW.' },
  turm: { name: 'Solarturm', groesse: 2, barren: 25, stoff: 0, bedarf: 0, text: 'Spiegel bündeln die Sonne auf einen Turm: am Tag bis zu 5 MW, nachts der Rest aus gespeicherter Hitze. Steht nur auf hartem Fels.' },
  sandpumpe: { name: 'Sandsauger', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Steht auf dem Treibsand und holt viermal so viel Quarzsand wie eine Bohrmine.' },
  sonnenofen: { name: 'Sonnenofen', groesse: 1, barren: 50, stoff: 10, bedarf: 0, text: 'Schmilzt mit gebündeltem Sonnenlicht, ganz ohne Strom. Am Tag dreimal so schnell wie eine Schmelze, nachts gar nicht.' },
  osmose: { name: 'Osmosekraftwerk', groesse: 2, barren: 25, stoff: 0, bedarf: 0, text: 'Gewinnt 4 MW aus dem Salzgehalt der Sole, solange Sole per Band ankommt.' },
  solepumpe: { name: 'Solepumpe', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Steht im Salzsee und holt viermal so viel Sole wie eine Bohrmine.' },
  elektrolyse: { name: 'Elektrolyseofen', groesse: 1, barren: 60, stoff: 20, bedarf: 3, text: 'Trennt Lithium mit viel Strom sauber vom Salz: 2 Lithiumbarren aus 1 Lithiumsalz.' },
  solarteich: { name: 'Solarteich', groesse: 2, barren: 100, stoff: 60, bedarf: 0, text: 'Fängt Sonnenwärme in schwerem Salzwasser und liefert Tag und Nacht 10 MW. Steht im Salzsee oder in seinem trockenen Bett.' },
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

export const STROM = { wind: 0.5, solar: 1, zelle: 4, geo: 4, kraft: 6, methan: 8, fusion: 40, magma: 20, turm: 5, osmose: 4, solarteich: 10 };
/** Umkreis eines Strommasts in Feldern. */
export const MAST_WEITE = 7;
/** So viel schneller macht ein Taktgeber seine Nachbarn, und so viele wirken höchstens auf eine Maschine. */
export const TAKT_PLUS = 0.5;
export const TAKT_MAX = 2;
/** Diese Gebäude kommen ohne Forschung dazu, sobald ein Schacht so viele Rohre tief ist. */
export const AB_TIEFE: Partial<Record<Typ, number>> = { umspannwerk: 13, taktgeber: 30 };
/** Meteoriten: Abstand zweier Einschläge, Flugzeit und wie lange die Brocken liegen bleiben, in Sekunden. */
export const METEOR = { alle: 200, flug: 3, liegt: 120 };

/** Unwetter an jedem zweiten Nachmittag: Faktoren auf Solarstrom, Windräder und Erdwärme. */
export interface WetterDaten { name: string; text: string; sonne: number; wind: number; geo: number }
/** Für den Sandsturm der Wüste gelten die Werte aus dem Forschungsbaum. */
export const WETTER: Record<PlanetId, WetterDaten> = {
  eis: { name: 'Schneesturm', text: 'mehr Wind, weniger Sonne', sonne: 0.5, wind: 2, geo: 1 },
  lava: { name: 'Ascheregen', text: 'mehr Erdwärme, weniger Sonne', sonne: 0.5, wind: 1, geo: 1.25 },
  wueste: { name: 'Sandsturm', text: 'weniger Sonne, langsamere Bänder', sonne: 1, wind: 1, geo: 1 },
  salz: { name: 'Salzwind', text: 'viel mehr Wind', sonne: 1, wind: 3, geo: 1 },
};
/** MW-Sekunden je Akku. */
export const AKKU = 200;
export const TUNNEL_WEITE = 5;
/** Proben je Rohr ab der zweiten Schicht. */
export const PROBEN = 10;
export const START_BARREN = 100;
export const ROHRE = 60;
export const TAG_SEKUNDEN = 240;
/** Ware, Menge: Ladung des Schiffs für einen Flug. */
export const FLUG: Partial<Record<Ware, number>> = { barren: 500, stoff: 200, motor: 20 };
/** Drei Schichten bis zum Kern: Sekunden je Rohr und Strombedarf des Kernbohrers. */
export const SCHICHTEN = [
  { bis: 13, sekunden: 10, mw: 3 },
  { bis: 30, sekunden: 20, mw: 6 },
  { bis: ROHRE, sekunden: 30, mw: 10 },
];

export interface TeilDaten { name: string; mehr: string; ab: string; tiefe: number; sekunden: number; aus: Partial<Record<Zutat, number>> }
/** Bauteile aus dem Teilewerk. Gezahlt wird damit nur im Leistungsbaum. */
export const TEILE: Record<TeilId, TeilDaten> = {
  zahnrad: { name: 'Zahnrad', mehr: 'Zahnräder', ab: 'Von Anfang an', tiefe: 0, sekunden: 3, aus: { barren: 2 } },
  spule: { name: 'Spule', mehr: 'Spulen', ab: 'Von Anfang an', tiefe: 0, sekunden: 4, aus: { barren: 1, stoff: 1 } },
  motor: { name: 'Motor', mehr: 'Motoren', ab: 'Von Anfang an', tiefe: 0, sekunden: 5, aus: { zahnrad: 2, spule: 1 } },
  krone: { name: 'Bohrkrone', mehr: 'Bohrkronen', ab: 'Ab der zweiten Schicht', tiefe: 13, sekunden: 6, aus: { barren: 3, probe1: 2 } },
  turbine: { name: 'Turbine', mehr: 'Turbinen', ab: 'Ab der zweiten Schicht', tiefe: 13, sekunden: 8, aus: { motor: 1, stoff: 4 } },
  steuer: { name: 'Steuergerät', mehr: 'Steuergeräte', ab: 'Ab der dritten Schicht', tiefe: 30, sekunden: 8, aus: { spule: 2, probe2: 2 } },
  kern: { name: 'Kernlegierung', mehr: 'Kernlegierungen', ab: 'Am Kern', tiefe: ROHRE, sekunden: 10, aus: { barren: 5, probe3: 1 } },
  formfeder: { name: 'Formfeder', mehr: 'Formfedern', ab: 'Eis- und Lavaplanet', tiefe: 0, sekunden: 8, aus: { nickel: 2, titan: 2 } },
  kernrechner: { name: 'Kernrechner', mehr: 'Kernrechner', ab: 'Wüsten- und Lavaplanet', tiefe: 0, sekunden: 10, aus: { silizium: 3, titan: 1 } },
  grosszelle: { name: 'Großzelle', mehr: 'Großzellen', ab: 'Salz- und Eisplanet', tiefe: 0, sekunden: 8, aus: { lithium: 3, nickel: 1 } },
};
export const TEIL_IDS = Object.keys(TEILE) as TeilId[];
export const METALLE: Metall[] = ['nickel', 'titan', 'silizium', 'lithium'];
export const PROBEN_IDS: Probe[] = ['probe1', 'probe2', 'probe3'];
export const istMetall = (w: string): w is Metall => METALLE.includes(w as Metall);
export const istProbe = (w: string): w is Probe => w.startsWith('probe');

export interface PlanetDaten {
  name: string;
  text: string;
  waren: Record<Exclude<Ware, TeilId>, string>;
  /** So heißen die Barren dieses Planeten, sobald sie woanders ankommen. */
  metall: Metall;
  eigen: Eigenwerk;
  eigenName: string;
  /** Bodenschatz „eigen“: eine Ware für Bohrminen oder nur ein Bauplatz. */
  eigenIst: 'ware' | 'bauplatz';
  /** Name des gesperrten Geländes mit „Auf …“ und was mit ihm geschieht, je tiefer der Schacht ist. */
  weg: string;
  wegWird: 'breiter' | 'schmaler' | 'bleibt';
  /** Farbe des Scheins um den Planeten. */
  schein: string;
  /** Bonus für alle Planeten, sobald der Kern erreicht ist. */
  bonus: string;
  nurHier: string;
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
    metall: 'nickel', eigen: 'zelle', eigenName: 'Brennstoffzellen', eigenIst: 'ware', sonne: 0.4, weg: 'Wasser', wegWird: 'breiter', schein: '#a6d8f0',
    nurHier: 'Nickel und Methaneis', bonus: 'Alle Maschinen brauchen 10 % weniger Strom',
    schichten: [['Eispanzer', '#c4dde8', 1], ['Ozean', '#2f7fa6', 0.84], ['Gestein', '#6b5a66', 0.62], ['Kern', '#ff9a3c', 0.25]],
    farben: { erz: ['#6f7a5e', '#a3ad8b', '#4f573f'], roh: ['#b98fd0', '#e6cdf0', '#8a63a5'], eigen: ['#5fb4de', '#e2f6ff', '#3a86b4'] },
    barrenFarbe: '#c5cbb4', stoffFarbe: '#9fd8ec', boden: '#a9c6d5', nacht: [38, 46, 96],
  },
  lava: {
    name: 'Lavaplanet',
    text: 'Titanerz und Basalt liegen offen da. Strom kommt aus heißen Spalten, aber Lavaflüsse nehmen dir Platz.',
    waren: { erz: 'Titanerz', roh: 'Basalt', eis: 'Wassereis', barren: 'Titanbarren', stoff: 'Basaltfaser', rohr: 'Bohrrohr' },
    metall: 'titan', eigen: 'geo', eigenName: 'Erdwärme', eigenIst: 'bauplatz', sonne: 1.5, weg: 'Lava', wegWird: 'schmaler', schein: '#ff6a2a',
    nurHier: 'Titan und Basalt', bonus: 'Alle Schmelzen arbeiten 20 % schneller',
    schichten: [['Kruste', '#5d464d', 1], ['Magma', '#e2501b', 0.86], ['Mantel', '#8f2f22', 0.68], ['Kern', '#ffc94f', 0.27]],
    farben: { erz: ['#5d74a8', '#a9bde6', '#3d4f7c'], roh: ['#8d868f', '#bdb6be', '#5e5862'], eigen: ['#ff7a1f', '#ffd25a', '#a52a12'] },
    barrenFarbe: '#b9c4dc', stoffFarbe: '#b8935e', boden: '#574046', nacht: [36, 22, 62],
  },
  wueste: {
    name: 'Wüstenplanet',
    text: 'Quarzsand und Kupfererz unter starker Sonne. Alle zwei Tage deckt ein Sandsturm Solarfelder und Bänder zu.',
    waren: { erz: 'Quarzsand', roh: 'Kupfererz', eis: 'Wassereis', barren: 'Siliziumbarren', stoff: 'Kupferdraht', rohr: 'Bohrrohr' },
    metall: 'silizium', eigen: 'turm', eigenName: 'Solartürme', eigenIst: 'bauplatz', sonne: 1.8, weg: 'Treibsand', wegWird: 'bleibt', schein: '#f2b06a',
    nurHier: 'Quarzsand und Kupfer', bonus: 'Alle Labore forschen 20 % schneller',
    schichten: [['Sandmeer', '#c98a45', 1], ['Sandstein', '#8f5a34', 0.82], ['Mantel', '#5f3b34', 0.6], ['Kern', '#ff9a3c', 0.26]],
    farben: { erz: ['#fff0cf', '#ffffff', '#c9a468'], roh: ['#3f9c86', '#8fd9bd', '#256253'], eigen: ['#7d4a34', '#a86c4a', '#54301f'] },
    barrenFarbe: '#7f8aa6', stoffFarbe: '#e0793a', boden: '#d9a25a', nacht: [44, 30, 82],
  },
  salz: {
    name: 'Salzplanet',
    text: 'Weiße Kruste voller Lithiumsalz und Steinsalz. Die Salzseen trocknen aus, je tiefer du bohrst, und ihr Bett ist reines Lithiumsalz.',
    waren: { erz: 'Lithiumsalz', roh: 'Steinsalz', eis: 'Sole', barren: 'Lithiumbarren', stoff: 'Kunststoff', rohr: 'Bohrrohr' },
    metall: 'lithium', eigen: 'osmose', eigenName: 'Osmosekraftwerke', eigenIst: 'ware', sonne: 1, weg: 'Salzseen', wegWird: 'schmaler', schein: '#f0c6d4',
    nurHier: 'Lithiumsalz und Steinsalz', bonus: 'Alle Kraftwerke liefern 15 % mehr Strom',
    schichten: [['Salzkruste', '#e6d3d6', 1], ['Solemeer', '#a9788c', 0.82], ['Mantel', '#5d4560', 0.6], ['Kern', '#ffb04a', 0.26]],
    farben: { erz: ['#b48ad6', '#e4ccf5', '#7d57a0'], roh: ['#f08a6a', '#ffd0bd', '#b3543a'], eigen: ['#3fb0a8', '#b5f0e6', '#23766f'] },
    barrenFarbe: '#d8d2ea', stoffFarbe: '#f4f1e6', boden: '#e3d2d2', nacht: [46, 34, 92],
  },
};

/** Name eines Vorkommens und wozu es gut ist. */
export function bodenschatz(id: PlanetId, art: Rohstoff): { name: string; text: string } {
  const { waren: w, eigen, eigenIst, eigenName } = PLANETEN[id];
  if (art === 'erz') return { name: w.erz, text: `Eine Schmelze macht daraus ${w.barren}, dein Baumaterial.` };
  if (art === 'roh') return { name: w.roh, text: `Eine Schmelze macht daraus ${w.stoff}, zum Beispiel für Bohrrohre.` };
  if (eigenIst === 'ware') return { name: w.eis, text: `Treibt ${eigenName} an, muss nicht in die Schmelze.` };
  return { name: eigen === 'geo' ? 'Heiße Spalte' : 'Harter Fels', text: `Bauplatz für ${eigen === 'geo' ? 'ein Erdwärmewerk' : 'einen Solarturm'}. Hier gibt es nichts zu fördern.` };
}

/** Der Planet, von dem ein Metall kommt. */
export const heimat = (m: Metall): PlanetId => PLANET_IDS.find((id) => PLANETEN[id].metall === m)!;
/** „Eisplanet“, im zweiten Sonnensystem „Eisplanet 2“. */
export const planetName = (id: PlanetId, system = 1, endung = ''): string => `${PLANETEN[id].name}${endung}${system > 1 ? ` ${system}` : ''}`;
/** Zutaten je Stück. Das eigene Metall heißt auf seinem Planeten einfach Barren und kommt per Band. */
const REZEPTE = Object.fromEntries(PLANET_IDS.map((id) => [id, Object.fromEntries(TEIL_IDS.map((t) =>
  [t, Object.entries(TEILE[t].aus).map(([w, n]) => [w === PLANETEN[id].metall ? 'barren' : w, n])]))])) as unknown as Record<PlanetId, Record<TeilId, [Zutat, number][]>>;
export const rezept = (t: TeilId, id: PlanetId): [Zutat, number][] => REZEPTE[id][t];
/** Diese Zutaten holt das Teilewerk selbst aus dem Lager. */
export const ausLager = (w: Zutat): w is Probe | Metall => istProbe(w) || istMetall(w);

export const zahl = (n: number, stellen = 1): string => n.toFixed(stellen).replace('.', ',');

export function beschreibung(typ: Typ, id: PlanetId): string {
  const p = PLANETEN[id];
  return GEBAEUDE[typ].text.replace('{stoff}', p.waren.stoff).replace('{roh}', p.waren.roh).replace('{sonne}', zahl(STROM.solar * p.sonne));
}

/** Name einer Ware oder Probe, bei Bauteilen passend zur Menge. */
export function postenName(w: Zutat, id: PlanetId, menge = 2): string {
  if (istProbe(w)) return `${menge === 1 ? 'Probe' : 'Proben'}: ${PLANETEN[id].schichten[Number(w[5])][0]}`;
  if (istMetall(w)) return PLANETEN[heimat(w)].waren.barren;
  if (w in TEILE) return menge === 1 ? TEILE[w as TeilId].name : TEILE[w as TeilId].mehr;
  return PLANETEN[id].waren[w as Exclude<Ware, TeilId>];
}

export function kostenText({ barren, stoff }: { barren: number; stoff: number }, id: PlanetId): string {
  return `${barren} Barren${stoff ? `, ${stoff} ${PLANETEN[id].waren.stoff}` : ''}`;
}
