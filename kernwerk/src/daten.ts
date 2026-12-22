/** Alle Zahlen und Texte des Spiels. */
export type PlanetId = 'eis' | 'lava' | 'wueste' | 'salz' | 'pilz' | 'kristall' | 'sturm' | 'ruinen';
export const PLANET_IDS: PlanetId[] = ['eis', 'lava', 'wueste', 'salz', 'pilz', 'kristall', 'sturm', 'ruinen'];
/** Zwei Arten von Sonnensystemen wechseln sich ab: Im ersten wartet das Sternentor, dahinter die Sternenhülle. */
export const TORWELTEN = PLANET_IDS.slice(0, 4), HUELLWELTEN = PLANET_IDS.slice(4);
/** Hier kann eine neue Reise beginnen. Die anderen Planeten musst du anfliegen. */
export const STARTPLANETEN: PlanetId[] = ['eis', 'lava'];
export type Rohstoff = 'erz' | 'roh' | 'eigen';
export type TeilId = 'zahnrad' | 'spule' | 'motor' | 'krone' | 'turbine' | 'steuer' | 'kern' | 'formfeder' | 'kernrechner' | 'grosszelle' | 'lichtsegel' | 'blitzkern' | 'quantenkern';
export type Ware = 'erz' | 'roh' | 'eis' | 'barren' | 'stoff' | 'rohr' | TeilId;
/** Gesteinsproben je Schicht. Sie liegen nur im Lager, nie auf Bändern. */
export type Probe = 'probe1' | 'probe2' | 'probe3';
/** Barren von anderen Planeten. Sie kommen per Raumfrachter ins Lager und nur von dort ins Teilewerk. */
export type Metall = 'nickel' | 'titan' | 'silizium' | 'lithium' | 'kobalt' | 'kristall' | 'wolfram' | 'sternstahl';
export type Zutat = Ware | Probe | Metall;
/** Fällt beim Abtragen von Bergen an und wird zu Beton. Liegt nur im Lager. */
export type Posten = 'barren' | 'stoff' | 'gestein' | Probe | Metall | TeilId;
export type Kosten = Partial<Record<Posten, number>>;
export type Typ = 'band' | 'mine' | 'schmelze' | 'montage' | 'wind' | 'mast' | 'solar' | Eigenwerk | 'bohrer' | 'kraft' | 'kapsel'
  | 'labor' | 'teilewerk' | 'frachter' | 'rampe' | 'laterne' | 'umspannwerk' | 'taktgeber' | 'kuppel' | Freischaltbar;
/** Das eigene Kraftwerk jedes Planeten. */
export type Eigenwerk = 'zelle' | 'geo' | 'turm' | 'osmose' | 'bio' | 'resonator' | 'blitz' | 'plasma';
/** Gebäude, die erst erforscht werden. Die Forschung heißt wie das Gebäude. */
export const FREISCHALTBAR = ['tunnel', 'verteiler', 'filter', 'puffer', 'akku', 'grossmine', 'grossschmelze', 'station', 'pumpe', 'methan', 'fusion', 'lavapumpe', 'lavaschmelze', 'magma', 'sandpumpe', 'sonnenofen', 'solepumpe', 'elektrolyse', 'solarteich',
  'moorpumpe', 'brutkammer', 'pilzfarm', 'kluftbagger', 'prismenschmelze', 'prismenturm', 'quecksilberpumpe', 'lichtbogen', 'sturmturbine', 'nanopumpe', 'replikator', 'nullpunkt',
  'grossmast', 'rohrfabrik', 'schmiede', 'katapult', 'empfaenger', 'antimaterie'] as const;
export type Freischaltbar = (typeof FREISCHALTBAR)[number];

export interface GebaeudeDaten {
  name: string;
  /** Kantenlänge in Feldern. */
  groesse: 1 | 2 | 3;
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
  tunnel: { name: 'Tunnel', groesse: 1, barren: 5, stoff: 0, bedarf: 0, text: 'Das erste Stück ist der Eingang, das zweite in gleicher Richtung der Ausgang. Dazwischen passen bis zu fünf Felder.' },
  verteiler: { name: 'Verteiler', groesse: 1, barren: 5, stoff: 0, bedarf: 0, text: 'Teilt ein Band gleichmäßig auf alle Bänder auf, die von ihm wegführen, oder führt mehrere zusammen.' },
  filter: { name: 'Filter', groesse: 1, barren: 8, stoff: 0, bedarf: 0, text: 'Die gewählte Ware geht geradeaus, alles andere auf die Bänder an den Seiten.' },
  puffer: { name: 'Zwischenlager', groesse: 1, barren: 20, stoff: 0, bedarf: 0, text: 'Puffert bis zu 200 Waren zwischen zwei Bändern.' },
  akku: { name: 'Akku', groesse: 1, barren: 40, stoff: 10, bedarf: 0, text: 'Speichert überschüssigen Strom für später, ohne Ausbau 4 MW für 50 Sekunden.' },
  laterne: { name: 'Laterne', groesse: 1, barren: 3, stoff: 0, bedarf: 0, text: 'Macht nachts Licht. Lädt sich am Tag selbst auf und braucht keinen Mast.' },
  umspannwerk: { name: 'Umspannwerk', groesse: 2, barren: 150, stoff: 60, bedarf: 0, text: 'Ein Strommast mit doppelter Reichweite. Verbindet sich mit allen Masten, deren Kreis seinen berührt.' },
  taktgeber: { name: 'Taktgeber', groesse: 1, barren: 200, stoff: 100, bedarf: 4, text: 'Alle Maschinen, die ihn direkt berühren, arbeiten 50 % schneller. Zwei Taktgeber an einer Maschine wirken doppelt, mehr bringen nichts.' },
  kuppel: { name: 'Wohnkuppel', groesse: 3, barren: 120, stoff: 80, bedarf: 2, text: 'Hier ziehen bis zu 12 Siedler ein. Alle zusammen machen jede Maschine auf dem Planeten schneller. Braucht Strom und holt alle acht Sekunden 1 {stoff} aus dem Lager.' },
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
  // Hinter dem Sternentor
  bio: { name: 'Bioreaktor', groesse: 2, barren: 25, stoff: 0, bedarf: 0, text: 'Vergärt Sporen zu Strom: 4 MW am Tag, das Doppelte in der Nacht.' },
  moorpumpe: { name: 'Moorpumpe', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Steht im Moor und siebt viermal so viel Kobalterz heraus, wie eine Bohrmine fördert.' },
  brutkammer: { name: 'Brutkammer', groesse: 1, barren: 50, stoff: 10, bedarf: 0.6, text: 'Pilze übernehmen das Schmelzen: doppelt so schnell wie eine Schmelze und ein Stück {stoff} mehr aus jedem {roh}.' },
  pilzfarm: { name: 'Leuchtpilzfarm', groesse: 2, barren: 120, stoff: 60, bedarf: 0, text: 'Riesige Pilze sammeln am Tag Licht und geben es nachts ab: 4 MW am Tag, 16 MW in der Nacht.' },
  resonator: { name: 'Resonator', groesse: 2, barren: 25, stoff: 0, bedarf: 0, text: 'Schwingt mit dem Kristall unter ihm und liefert 4 MW. Jeder weitere im selben Stromnetz stimmt mit ein: 10 % mehr, höchstens das Doppelte.' },
  kluftbagger: { name: 'Kluftbagger', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Hängt über einer Kluft und holt viermal so viel Kristallerz wie eine Bohrmine.' },
  prismenschmelze: { name: 'Prismenschmelze', groesse: 1, barren: 50, stoff: 20, bedarf: 1.2, text: 'Bündelt Licht in einem Prisma und schmilzt dreimal so schnell wie eine Schmelze, Tag und Nacht.' },
  prismenturm: { name: 'Prismenturm', groesse: 2, barren: 160, stoff: 80, bedarf: 0, text: 'Zerlegt Sonnenlicht in alle Farben: bis zu 25 MW am Tag, aus dem Leuchten der Kristalle noch 10 MW in der Nacht.' },
  blitz: { name: 'Blitzfänger', groesse: 2, barren: 25, stoff: 0, bedarf: 0, text: 'Zieht Ladung aus der Luft und liefert 3 MW, im Gewitter das Fünffache. Steht nur auf Metallfels.' },
  quecksilberpumpe: { name: 'Quecksilberpumpe', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Steht im Quecksilber und filtert viermal so viel Wolframerz heraus, wie eine Bohrmine fördert.' },
  lichtbogen: { name: 'Lichtbogenofen', groesse: 1, barren: 60, stoff: 20, bedarf: 3, text: 'Schmilzt mit einem künstlichen Blitz viermal so schnell wie eine Schmelze, braucht aber viel Strom.' },
  sturmturbine: { name: 'Sturmturbine', groesse: 2, barren: 140, stoff: 70, bedarf: 0, text: 'Liefert 12 MW aus dem ewigen Wind, im Gewitter das Dreifache.' },
  plasma: { name: 'Plasmawerk', groesse: 2, barren: 30, stoff: 0, bedarf: 0, text: 'Weckt uralte Technik: 6 MW, solange Plasmazellen per Band ankommen.' },
  nanopumpe: { name: 'Nanopumpe', groesse: 1, barren: 40, stoff: 0, bedarf: 0.5, text: 'Steht im Nanoschlamm und holt viermal so viel Altmetall wie eine Bohrmine.' },
  replikator: { name: 'Replikator', groesse: 2, barren: 150, stoff: 60, bedarf: 6, text: 'Vervielfältigt Metall: 3 Barren aus 1 Altmetall, doppelt so schnell wie eine Schmelze. Braucht sehr viel Strom.' },
  nullpunkt: { name: 'Nullpunktreaktor', groesse: 3, barren: 600, stoff: 300, bedarf: 0, text: 'Zapft den leeren Raum an und liefert 60 MW, ohne Brennstoff.' },
  grossmast: { name: 'Großmast', groesse: 1, barren: 80, stoff: 30, bedarf: 0, text: 'Ein Strommast mit sehr großem Umkreis: 18 Felder in jede Richtung.' },
  rohrfabrik: { name: 'Rohrfabrik', groesse: 3, barren: 250, stoff: 100, bedarf: 5, text: 'Ersetzt sechs Montagewerke: baut Bohrrohre aus Barren und {stoff}.' },
  schmiede: { name: 'Sternenschmiede', groesse: 3, barren: 300, stoff: 150, bedarf: 5, text: 'Ersetzt fünf Teilewerke. Zutaten kommen per Band, Proben und Barren anderer Planeten aus dem Lager.' },
  katapult: { name: 'Sonnenkatapult', groesse: 3, barren: 400, stoff: 200, bedarf: 12, text: 'Schießt Bauteile zur Sonne. Dort setzen sie sich zur Sternenhülle zusammen. Nimmt die Teile per Band oder aus dem Lager.' },
  empfaenger: { name: 'Sternenempfänger', groesse: 2, barren: 200, stoff: 100, bedarf: 0, text: 'Fängt den Strahl der Sternenhülle auf: 3 MW für jeden fertigen Abschnitt, Tag und Nacht.' },
  antimaterie: { name: 'Antimateriereaktor', groesse: 3, barren: 900, stoff: 450, bedarf: 0, text: 'Liefert 150 MW. Verbraucht alle 20 Sekunden eine Kernlegierung, die per Band ankommt.' },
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
  antimaterie: 20,
  /** Sekunden je Schuss des Sonnenkatapults. */
  katapult: 2,
  /** Felder je Sekunde. */
  drohne: 6,
  /** Tempo ohne Strom. */
  ohneStrom: 0.4,
};

export const STROM = { wind: 0.5, solar: 1, zelle: 4, geo: 4, kraft: 6, methan: 8, fusion: 40, magma: 20, turm: 5, osmose: 4, solarteich: 10,
  bio: 4, resonator: 4, blitz: 3, plasma: 6, pilzfarm: 16, prismenturm: 25, sturmturbine: 12, nullpunkt: 60, empfaenger: 3, antimaterie: 150 };
/** Umkreis eines Strommasts in Feldern. */
export const MAST_WEITE = 7, GROSSMAST_WEITE = 18;
/** So viel schneller macht ein Taktgeber seine Nachbarn, und so viele wirken höchstens auf eine Maschine. */
export const TAKT_PLUS = 0.5, TAKT_MAX = 2;
/** Siedler je Wohnkuppel, Sekunden je Stück Versorgung und wie viel schneller jeder Siedler alle Maschinen macht. */
export const BEWOHNER = 12, VORRAT_SEKUNDEN = 8, SIEDLER_PLUS = 0.0025, SIEDLER_MAX = 0.5;
/** Diese Gebäude kommen ohne Forschung dazu, sobald ein Schacht so viele Rohre tief ist. */
export const AB_TIEFE: Partial<Record<Typ, number>> = { kuppel: 8, umspannwerk: 13, taktgeber: 30 };

/** Unwetter an jedem zweiten Nachmittag: Faktoren auf Solarstrom, Windräder und Erdwärme. */
export interface WetterDaten { name: string; text: string; sonne: number; wind: number; geo: number }
/** Für den Sandsturm der Wüste und das Gewitter gelten die Werte aus dem Forschungsbaum. Der Kristallplanet hat statt Wetter seine Resonanzwelle. */
export const WETTER: Partial<Record<PlanetId, WetterDaten>> = {
  eis: { name: 'Schneesturm', text: 'mehr Wind, weniger Sonne', sonne: 0.5, wind: 2, geo: 1 },
  lava: { name: 'Ascheregen', text: 'mehr Erdwärme, weniger Sonne', sonne: 0.5, wind: 1, geo: 1.25 },
  salz: { name: 'Salzwind', text: 'viel mehr Wind', sonne: 1, wind: 3, geo: 1 },
  pilz: { name: 'Sporensturm', text: 'mehr Wind, weniger Sonne', sonne: 0.5, wind: 2, geo: 1 },
  ruinen: { name: 'Staubsturm', text: 'mehr Wind, weniger Sonne', sonne: 0.5, wind: 2, geo: 1 },
};
/** MW-Sekunden je Akku. */
export const AKKU = 200;
export const TUNNEL_WEITE = 5;
/** Proben je Rohr ab der zweiten Schicht. */
export const PROBEN = 10;
export const START_BARREN = 100;
export const START_GESTEIN = 40;
/** Alle sieben Minuten fällt ein Meteorit. */
export const METEOR_SEKUNDEN = 420;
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
  lichtsegel: { name: 'Lichtsegel', mehr: 'Lichtsegel', ab: 'Pilz- und Kristallplanet', tiefe: 0, sekunden: 8, aus: { kobalt: 2, kristall: 2 } },
  blitzkern: { name: 'Blitzkern', mehr: 'Blitzkerne', ab: 'Sturm- und Kristallplanet', tiefe: 0, sekunden: 10, aus: { wolfram: 2, kristall: 1 } },
  quantenkern: { name: 'Quantenkern', mehr: 'Quantenkerne', ab: 'Ruinen- und Sturmplanet', tiefe: 0, sekunden: 12, aus: { sternstahl: 3, wolfram: 1 } },
};
export const TEIL_IDS = Object.keys(TEILE) as TeilId[];
/** Diese Teile gibt es erst hinter dem ersten Sternentor. */
export const STERNTEILE: TeilId[] = ['lichtsegel', 'blitzkern', 'quantenkern'];
export const METALLE: Metall[] = ['nickel', 'titan', 'silizium', 'lithium', 'kobalt', 'kristall', 'wolfram', 'sternstahl'];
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
  pilz: {
    name: 'Pilzplanet',
    text: 'Riesige Pilze über weichem Moos, nachts leuchtet alles. Das Moor wächst, je tiefer du bohrst, und aus Sporen wird Strom.',
    waren: { erz: 'Kobalterz', roh: 'Harz', eis: 'Sporen', barren: 'Kobaltbarren', stoff: 'Biofaser', rohr: 'Bohrrohr' },
    metall: 'kobalt', eigen: 'bio', eigenName: 'Bioreaktoren', eigenIst: 'ware', sonne: 0.6, weg: 'Moor', wegWird: 'breiter', schein: '#5fe0b0',
    nurHier: 'Kobalt und Harz', bonus: 'Alle Montagewerke und Teilewerke arbeiten 20 % schneller',
    schichten: [['Myzel', '#4f7a5a', 1], ['Wurzelmeer', '#2c5d58', 0.83], ['Mantel', '#54405f', 0.6], ['Kern', '#8dffb0', 0.26]],
    farben: { erz: ['#3b63c4', '#8fb4ff', '#24408a'], roh: ['#e39a2e', '#ffd479', '#a5631a'], eigen: ['#e05fb4', '#ffc0ea', '#97357a'] },
    barrenFarbe: '#6f8fe0', stoffFarbe: '#a9d66a', boden: '#4c6b4a', nacht: [18, 52, 62],
  },
  kristall: {
    name: 'Kristallplanet',
    text: 'Ein Planet aus violettem Glas. Regelmäßig läuft eine Resonanzwelle durch den Boden und treibt alle Maschinen an.',
    waren: { erz: 'Kristallerz', roh: 'Leuchtquarz', eis: 'Wassereis', barren: 'Kristallbarren', stoff: 'Glasfaser', rohr: 'Bohrrohr' },
    metall: 'kristall', eigen: 'resonator', eigenName: 'Resonatoren', eigenIst: 'bauplatz', sonne: 1.1, weg: 'Klüfte', wegWird: 'bleibt', schein: '#b98cff',
    nurHier: 'Kristallerz und Leuchtquarz', bonus: 'Alle Bohrminen fördern 20 % mehr',
    schichten: [['Kristallkruste', '#8f78c9', 1], ['Geoden', '#5a3f96', 0.84], ['Glasmantel', '#3b2f63', 0.62], ['Kern', '#ff8cf0', 0.27]],
    farben: { erz: ['#d65be8', '#ffc2ff', '#8a2fa0'], roh: ['#4fd8e8', '#d2fbff', '#2389a0'], eigen: ['#ffd86a', '#fff3c0', '#b98a2a'] },
    barrenFarbe: '#e39af2', stoffFarbe: '#a8f0f5', boden: '#8b7fb8', nacht: [40, 22, 92],
  },
  sturm: {
    name: 'Sturmplanet',
    text: 'Dunkle Wolken, ewiger Wind und Seen aus Quecksilber. Jede zweite Nacht tobt ein Gewitter, und jeder Blitz ist Strom.',
    waren: { erz: 'Wolframerz', roh: 'Graphit', eis: 'Wassereis', barren: 'Wolframbarren', stoff: 'Kohlefaser', rohr: 'Bohrrohr' },
    metall: 'wolfram', eigen: 'blitz', eigenName: 'Blitzfänger', eigenIst: 'bauplatz', sonne: 0.3, weg: 'Quecksilber', wegWird: 'schmaler', schein: '#7fa4c8',
    nurHier: 'Wolfram und Graphit', bonus: 'Alle Förderbänder laufen 20 % schneller',
    schichten: [['Schieferkruste', '#56626e', 1], ['Quecksilbermeer', '#9aa9b5', 0.84], ['Eisenmantel', '#5a3f3c', 0.62], ['Kern', '#8fd0ff', 0.27]],
    farben: { erz: ['#c9a23c', '#ffe08a', '#7d6120'], roh: ['#33373f', '#7b828e', '#1b1e24'], eigen: ['#7f98ad', '#c7dcee', '#4b6072'] },
    barrenFarbe: '#a7a295', stoffFarbe: '#4a5260', boden: '#5c6a72', nacht: [22, 32, 58],
  },
  ruinen: {
    name: 'Ruinenplanet',
    text: 'Hier stand einmal eine ganze Zivilisation. Aus ihrem Altmetall wird Sternstahl, und ihre Wracks sind voller Schätze.',
    waren: { erz: 'Altmetall', roh: 'Nanostaub', eis: 'Plasmazellen', barren: 'Sternstahl', stoff: 'Nanofaser', rohr: 'Bohrrohr' },
    metall: 'sternstahl', eigen: 'plasma', eigenName: 'Plasmawerke', eigenIst: 'ware', sonne: 0.9, weg: 'Nanoschlamm', wegWird: 'breiter', schein: '#ffb27a',
    nurHier: 'Altmetall und Nanostaub', bonus: 'Alle Gebäude kosten 15 % weniger',
    schichten: [['Trümmerfeld', '#8a7a68', 1], ['Versunkene Stadt', '#3f5a5c', 0.84], ['Maschinenmantel', '#4b4454', 0.62], ['Kern', '#5ff5e0', 0.27]],
    farben: { erz: ['#b5603a', '#e8a57c', '#6d3620'], roh: ['#39c4b4', '#a8fff0', '#1d7a72'], eigen: ['#ff5f6e', '#ffc0b8', '#a52a3c'] },
    barrenFarbe: '#dfe8ee', stoffFarbe: '#63d8c8', boden: '#84776a', nacht: [34, 30, 60],
  },
};

/** Der Planet, von dem ein Metall kommt. */
export const heimat = (m: Metall): PlanetId => PLANET_IDS.find((id) => PLANETEN[id].metall === m)!;
/** „Eisplanet“, im dritten Sonnensystem „Eisplanet 3“. Die Planeten hinter dem ersten Tor tragen dort noch keine Nummer. */
export const planetName = (id: PlanetId, system = 1, endung = ''): string => `${PLANETEN[id].name}${endung}${system > (HUELLWELTEN.includes(id) ? 2 : 1) ? ` ${system}` : ''}`;
export const istNeuland = (id: PlanetId): boolean => HUELLWELTEN.includes(id);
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
export function postenName(w: Zutat | 'gestein', id: PlanetId, menge = 2): string {
  if (w === 'gestein') return 'Gestein';
  if (istProbe(w)) return `${menge === 1 ? 'Probe' : 'Proben'}: ${PLANETEN[id].schichten[Number(w[5])][0]}`;
  if (istMetall(w)) return PLANETEN[heimat(w)].waren.barren;
  if (w in TEILE) return menge === 1 ? TEILE[w as TeilId].name : TEILE[w as TeilId].mehr;
  return PLANETEN[id].waren[w as Exclude<Ware, TeilId>];
}

export function kostenText({ barren, stoff }: { barren: number; stoff: number }, id: PlanetId): string {
  return `${barren} Barren${stoff ? `, ${stoff} ${PLANETEN[id].waren.stoff}` : ''}`;
}
