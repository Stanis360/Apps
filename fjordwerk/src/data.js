// Alle Spielwerte und Texte zu Waren, Gebäuden, Forschung, Bewohnern und Zielen.
// Mengen je Sekunde sind mit "t" (Sekunden je Durchgang) angegeben.

export const TICK = 1 / 20;
export const MAP = 96;
export const PARCEL = 16;
export const DX = [1, 0, -1, 0]; // 0 rechts, 1 unten, 2 links, 3 oben
export const DY = [0, 1, 0, -1];
export const BELT_SPACING = 0.4;
export const BELT_SPEED = { band: 1, band2: 2, band3: 3.5 };
export const TREE_RADIUS = 5;

// g = Gruppe in den Listen, p = Grundpreis in Talern
export const ITEMS = {
  holz: { n: 'Stämme', g: 'Rohstoffe', c: 0x8a5a34, p: 2 },
  stein: { n: 'Stein', g: 'Rohstoffe', c: 0x9aa0a3, p: 2 },
  eisenerz: { n: 'Eisenerz', g: 'Rohstoffe', c: 0xa8583c, p: 2 },
  kupfererz: { n: 'Kupfererz', g: 'Rohstoffe', c: 0x3f9d86, p: 2 },
  kohle: { n: 'Kohle', g: 'Rohstoffe', c: 0x2d2f36, p: 2 },
  sand: { n: 'Sand', g: 'Rohstoffe', c: 0xe3cc8f, p: 2 },
  kristall: { n: 'Polarkristall', g: 'Rohstoffe', c: 0x7fe3d4, p: 14 },
  fisch: { n: 'Fisch', g: 'Versorgung', c: 0x8fb4c9, p: 3 },
  getreide: { n: 'Getreide', g: 'Versorgung', c: 0xe0b23f, p: 2 },
  wolle: { n: 'Wolle', g: 'Versorgung', c: 0xf1ece0, p: 3 },
  mehl: { n: 'Mehl', g: 'Versorgung', c: 0xf4ead2, p: 5 },
  brot: { n: 'Brot', g: 'Versorgung', c: 0xc98a45, p: 6 },
  stoff: { n: 'Stoff', g: 'Versorgung', c: 0xb8433a, p: 10 },
  konserve: { n: 'Konserven', g: 'Versorgung', c: 0xd9b04a, p: 12 },
  lampe: { n: 'Lampen', g: 'Versorgung', c: 0xffd98a, p: 18 },
  radio: { n: 'Radios', g: 'Versorgung', c: 0x9b5b34, p: 80 },
  bretter: { n: 'Bretter', g: 'Baustoffe', c: 0xd3a165, p: 4 },
  quader: { n: 'Steinquader', g: 'Baustoffe', c: 0xbfc4c4, p: 4 },
  glas: { n: 'Glas', g: 'Baustoffe', c: 0xa9dfe8, p: 6 },
  beton: { n: 'Beton', g: 'Baustoffe', c: 0x878d8f, p: 9 },
  stahl: { n: 'Stahl', g: 'Baustoffe', c: 0x5f7f9c, p: 14 },
  eisen: { n: 'Eisenbarren', g: 'Bauteile', c: 0xc6ccd2, p: 5 },
  kupfer: { n: 'Kupferbarren', g: 'Bauteile', c: 0xd9804a, p: 5 },
  zahnrad: { n: 'Zahnräder', g: 'Bauteile', c: 0xa7b0b8, p: 9 },
  draht: { n: 'Kupferdraht', g: 'Bauteile', c: 0xe08c4e, p: 4 },
  getriebe: { n: 'Getriebe', g: 'Bauteile', c: 0x6d8296, p: 36 },
  motor: { n: 'Motoren', g: 'Bauteile', c: 0x3f6f8f, p: 65 },
  schaltkreis: { n: 'Schaltkreise', g: 'Bauteile', c: 0x3e8a5a, p: 26 },
  akku: { n: 'Akkus', g: 'Bauteile', c: 0x4a4f8c, p: 60 },
  linse: { n: 'Linsen', g: 'Bauteile', c: 0xb9f1ea, p: 50 },
  kern: { n: 'Nordlichtkerne', g: 'Bauteile', c: 0x67f0b8, p: 420 },
  skizze: { n: 'Skizzen', g: 'Wissen', c: 0xf2e6c4, p: 12 },
  messgeraet: { n: 'Messgeräte', g: 'Wissen', c: 0xc9a13b, p: 26 },
  prototyp: { n: 'Prototypen', g: 'Wissen', c: 0x4f86b8, p: 110 },
  probe: { n: 'Lichtproben', g: 'Wissen', c: 0x8b6fc9, p: 150 },
};
export const ITEM_IDS = Object.keys(ITEMS);
export const PACKS = ['skizze', 'messgeraet', 'prototyp', 'probe'];

// Bodenschätze auf der Karte
export const ORES = ['', 'stein', 'eisenerz', 'kupfererz', 'kohle', 'sand', 'kristall', 'quelle'];

export const RECIPES = {
  bretter: { in: { holz: 1 }, out: { bretter: 1 }, t: 2 },
  quader: { in: { stein: 1 }, out: { quader: 1 }, t: 2 },
  eisen: { in: { eisenerz: 2, kohle: 1 }, out: { eisen: 2 }, t: 4 },
  kupfer: { in: { kupfererz: 2, kohle: 1 }, out: { kupfer: 2 }, t: 4 },
  glas: { in: { sand: 2, kohle: 1 }, out: { glas: 2 }, t: 4, tech: 'glas' },
  stahl: { in: { eisen: 2, kohle: 1 }, out: { stahl: 1 }, t: 4, tech: 'stahl' },
  e_eisen: { in: { eisenerz: 2 }, out: { eisen: 2 }, t: 2 },
  e_kupfer: { in: { kupfererz: 2 }, out: { kupfer: 2 }, t: 2 },
  e_glas: { in: { sand: 2 }, out: { glas: 2 }, t: 2 },
  e_stahl: { in: { eisen: 2, kohle: 1 }, out: { stahl: 1 }, t: 2 },
  zahnrad: { in: { eisen: 1 }, out: { zahnrad: 1 }, t: 3 },
  draht: { in: { kupfer: 1 }, out: { draht: 2 }, t: 3, tech: 'draht' },
  skizze: { in: { bretter: 1, kupfer: 1 }, out: { skizze: 1 }, t: 4 },
  messgeraet: { in: { zahnrad: 1, glas: 1, draht: 1 }, out: { messgeraet: 1 }, t: 5, tech: 'messtechnik' },
  lampe: { in: { glas: 1, draht: 2 }, out: { lampe: 1 }, t: 4, tech: 'lampen' },
  mehl: { in: { getreide: 2 }, out: { mehl: 1 }, t: 3 },
  brot: { in: { mehl: 1, kohle: 1 }, out: { brot: 2 }, t: 4 },
  stoff: { in: { wolle: 2 }, out: { stoff: 1 }, t: 4 },
  konserve: { in: { fisch: 2, eisen: 1 }, out: { konserve: 2 }, t: 4, tech: 'konserven' },
  beton: { in: { stein: 2, sand: 1 }, out: { beton: 2 }, t: 4, tech: 'beton' },
  getriebe: { in: { stahl: 1, zahnrad: 2 }, out: { getriebe: 1 }, t: 4 },
  motor: { in: { getriebe: 1, draht: 4 }, out: { motor: 1 }, t: 6, tech: 'motoren' },
  schaltkreis: { in: { draht: 3, glas: 1 }, out: { schaltkreis: 1 }, t: 4, tech: 'schaltkreise' },
  prototyp: { in: { motor: 1, schaltkreis: 1 }, out: { prototyp: 1 }, t: 8, tech: 'prototypen' },
  radio: { in: { schaltkreis: 2, lampe: 1, bretter: 1 }, out: { radio: 1 }, t: 6, tech: 'radio' },
  akku: { in: { kupfer: 2, stahl: 1, kohle: 2 }, out: { akku: 1 }, t: 6, tech: 'akkus' },
  linse: { in: { glas: 2, kristall: 2 }, out: { linse: 1 }, t: 6, tech: 'optik' },
  probe: { in: { linse: 1, akku: 1 }, out: { probe: 1 }, t: 8, tech: 'optik' },
  kern: { in: { linse: 2, akku: 2, motor: 1 }, out: { kern: 1 }, t: 12, tech: 'nordlicht' },
};

export const CATS = [
  { id: 'transport', n: 'Transport' },
  { id: 'rohstoff', n: 'Rohstoffe' },
  { id: 'fertigung', n: 'Fertigung' },
  { id: 'siedlung', n: 'Siedlung' },
  { id: 'energie', n: 'Energie' },
  { id: 'zier', n: 'Zierde' },
];

// s = Kantenlänge, w = Arbeitskräfte, kw = Strombedarf (negativ = Erzeugung)
export const BUILDINGS = {
  kontor: { n: 'Kontor', s: 3, store: 200, d: 'Herz der Siedlung. Alles, was hier ankommt, liegt im gemeinsamen Lager.', fixed: true, cost: {} },

  band: { n: 'Förderband', cat: 'transport', s: 1, belt: true, cost: { taler: 1 }, d: 'Bewegt Waren. Ziehen baut eine ganze Strecke, Kreuzungen entstehen von selbst.' },
  band2: { n: 'Schnellband', cat: 'transport', s: 1, belt: true, tech: 'schnellband', cost: { taler: 2, zahnrad: 1 }, d: 'Doppelt so schnell. Über alte Bänder ziehen, um sie zu ersetzen.' },
  band3: { n: 'Expressband', cat: 'transport', s: 1, belt: true, tech: 'expressband', cost: { taler: 4, zahnrad: 1, stahl: 1 }, d: 'Fast dreimal so schnell wie das erste Band.' },
  kreuz: { n: 'Kreuzung', cat: 'transport', s: 1, node: true, cost: { taler: 5 }, d: 'Zwei Bänder kreuzen sich, ohne sich zu mischen.' },
  verteiler: { n: 'Verteiler', cat: 'transport', s: 1, node: true, dir: true, tech: 'verteiler', cost: { taler: 10, bretter: 2 }, d: 'Teilt ein Band gleichmäßig auf bis zu drei Richtungen auf.' },
  sortierer: { n: 'Sortierer', cat: 'transport', s: 1, node: true, dir: true, filter: true, tech: 'verteiler', cost: { taler: 15, bretter: 2, eisen: 1 }, d: 'Die gewählte Ware fährt geradeaus, alles andere zur Seite.' },
  lager: { n: 'Lagerhaus', cat: 'transport', s: 3, store: 150, cost: { taler: 120, bretter: 25, quader: 15 }, d: 'Weitere Annahmestelle für das gemeinsame Lager. Erhöht den Platz je Ware um 150.' },
  kran: { n: 'Verladekran', cat: 'transport', s: 1, dir: true, filter: true, cost: { taler: 20, bretter: 4 }, d: 'Steht direkt am Kontor oder Lagerhaus. Vor einer Maschine lädt er von selbst, was sie braucht. Vor einem Band wählst du die Ware.' },

  holzfaeller: { n: 'Holzfäller', cat: 'rohstoff', s: 2, dir: true, w: 3, extract: 'wald', t: 2.5, cost: { taler: 30 }, d: 'Fällt und pflanzt Bäume im Umkreis von 5 Feldern. Je mehr Bäume, desto schneller.' },
  fischerei: { n: 'Fischerei', cat: 'rohstoff', s: 2, dir: true, w: 3, extract: 'fisch', shore: true, t: 4, cost: { taler: 40, bretter: 6 }, d: 'Fängt Fisch. Muss am Ufer stehen.' },
  mine: { n: 'Mine', cat: 'rohstoff', s: 2, dir: true, w: 4, extract: 'erz', t: 2, cost: { taler: 45, bretter: 8 }, d: 'Fördert den Bodenschatz darunter. Volles Tempo, wenn alle vier Felder darauf liegen.' },
  farm: { n: 'Getreidefarm', cat: 'rohstoff', s: 3, dir: true, w: 4, extract: 'getreide', field: true, t: 2.5, tech: 'landwirtschaft', cost: { taler: 60, bretter: 12 }, d: 'Baut Getreide an. Braucht freie Wiese.' },
  schaeferei: { n: 'Schäferei', cat: 'rohstoff', s: 3, dir: true, w: 3, extract: 'wolle', field: true, t: 4, tech: 'schafzucht', cost: { taler: 60, bretter: 14 }, d: 'Schafe liefern Wolle. Braucht freie Wiese.' },
  tiefbohrer: { n: 'Tiefbohrer', cat: 'rohstoff', s: 3, dir: true, w: 8, kw: 80, extract: 'erz', deep: true, t: 0.8, tech: 'tiefbau', cost: { taler: 400, stahl: 20, getriebe: 6, beton: 15 }, d: 'Fördert mehr als doppelt so viel wie eine Mine und erreicht als Einziger Polarkristall.' },

  saegewerk: { n: 'Sägewerk', cat: 'fertigung', s: 2, dir: true, w: 3, recipes: ['bretter'], cost: { taler: 40, bretter: 4 }, d: 'Sägt Stämme zu Brettern.' },
  steinmetz: { n: 'Steinmetz', cat: 'fertigung', s: 2, dir: true, w: 3, recipes: ['quader'], cost: { taler: 40, bretter: 8 }, d: 'Behaut Stein zu Quadern.' },
  schmelze: { n: 'Schmelzofen', cat: 'fertigung', s: 2, dir: true, w: 4, recipes: ['eisen', 'kupfer', 'glas', 'stahl'], cost: { taler: 60, quader: 12 }, d: 'Schmilzt Erz und Sand mit Kohle.' },
  werkstatt: { n: 'Werkstatt', cat: 'fertigung', s: 2, dir: true, w: 5, recipes: ['skizze', 'zahnrad', 'draht', 'messgeraet', 'lampe'], cost: { taler: 70, bretter: 10, quader: 6 }, d: 'Fertigt einfache Bauteile und Wissen von Hand.' },
  muehle: { n: 'Mühle', cat: 'fertigung', s: 2, dir: true, w: 2, recipes: ['mehl'], tech: 'landwirtschaft', cost: { taler: 60, bretter: 12, quader: 6 }, d: 'Mahlt Getreide zu Mehl.' },
  baeckerei: { n: 'Bäckerei', cat: 'fertigung', s: 2, dir: true, w: 4, recipes: ['brot'], tech: 'landwirtschaft', cost: { taler: 70, bretter: 8, quader: 12 }, d: 'Bäckt Brot aus Mehl und Kohle.' },
  weberei: { n: 'Weberei', cat: 'fertigung', s: 2, dir: true, w: 4, recipes: ['stoff'], tech: 'schafzucht', cost: { taler: 70, bretter: 14 }, d: 'Webt Wolle zu Stoff.' },
  fabrik: { n: 'Fabrik', cat: 'fertigung', s: 3, dir: true, w: 10, kw: 60, recipes: ['getriebe', 'konserve', 'beton', 'motor', 'schaltkreis', 'prototyp', 'radio', 'akku', 'linse', 'probe', 'kern'], tech: 'fabrik', cost: { taler: 250, quader: 30, eisen: 20, zahnrad: 8 }, d: 'Fertigt anspruchsvolle Waren. Braucht Strom.' },
  elektroofen: { n: 'Elektroofen', cat: 'fertigung', s: 2, dir: true, w: 4, kw: 50, recipes: ['e_eisen', 'e_kupfer', 'e_glas', 'e_stahl'], tech: 'elektroofen', cost: { taler: 300, stahl: 12, schaltkreis: 6, quader: 20 }, d: 'Schmilzt doppelt so schnell und spart die Heizkohle.' },

  haus: { n: 'Wohnhaus', cat: 'siedlung', s: 2, dir: true, house: true, cost: { taler: 40, bretter: 6 }, d: 'Bewohner zahlen Steuern und arbeiten in deinen Betrieben. Lässt sich dreimal aufwerten.' },
  markt: { n: 'Marktplatz', cat: 'siedlung', s: 2, service: 'markt', r: 10, w: 2, cost: { taler: 60, bretter: 10, quader: 5 }, d: 'Versorgt Häuser im Umkreis von 10 Feldern mit Waren aus dem Lager.' },
  schule: { n: 'Schule', cat: 'siedlung', s: 3, service: 'schule', r: 12, w: 6, tech: 'handwerker', cost: { taler: 200, bretter: 30, quader: 25 }, d: 'Handwerker wollen, dass ihre Kinder lernen.' },
  bad: { n: 'Badehaus', cat: 'siedlung', s: 3, service: 'bad', r: 12, w: 6, kw: 20, tech: 'ingenieure', cost: { taler: 500, quader: 50, glas: 25, stahl: 10 }, d: 'Heißes Wasser für Ingenieure. Braucht Strom.' },
  theater: { n: 'Theater', cat: 'siedlung', s: 3, service: 'theater', r: 14, w: 12, kw: 40, tech: 'visionaere', cost: { taler: 1500, beton: 50, stahl: 30, lampe: 25, stoff: 25 }, d: 'Abendprogramm für Visionäre. Braucht Strom.' },
  akademie: { n: 'Akademie', cat: 'siedlung', s: 3, lab: true, w: 6, cost: { taler: 120, bretter: 20, quader: 15 }, d: 'Forscht mit Skizzen und anderem Wissen aus dem Lager. Mehrere Akademien forschen gemeinsam.' },
  hafen: { n: 'Hafen', cat: 'siedlung', s: 3, dir: true, harbor: true, shore: true, w: 6, tech: 'handel', cost: { taler: 250, bretter: 40, quader: 20 }, d: 'Handelsschiffe bringen Aufträge, kaufen Überschuss und verkaufen Rohstoffe. Muss am Ufer stehen.' },
  nordlicht: { n: 'Nordlichtwerk', cat: 'siedlung', s: 5, monument: true, w: 20, tech: 'nordlicht', unique: true, cost: { taler: 5000, beton: 100, stahl: 50 }, d: 'Das große Ziel: ein Turm, der das Nordlicht einfängt.' },

  mast: { n: 'Strommast', cat: 'energie', s: 1, pole: true, tech: 'wasserkraft', cost: { taler: 5, bretter: 2, kupfer: 1 }, d: 'Versorgt 4 Felder rundum und verbindet sich mit Masten bis 9 Felder Abstand.' },
  wasserrad: { n: 'Wasserrad', cat: 'energie', s: 2, dir: true, kw: -50, w: 1, shore: true, tech: 'wasserkraft', cost: { taler: 80, bretter: 20, zahnrad: 4 }, d: 'Liefert gleichmäßig 50 kW. Muss am Ufer stehen.' },
  windrad: { n: 'Windrad', cat: 'energie', s: 2, kw: -110, w: 1, wind: true, tech: 'windkraft', cost: { taler: 160, stahl: 6, zahnrad: 6, stoff: 4 }, d: 'Bis 110 kW, je nach Wind.' },
  kraftwerk: { n: 'Dampfkraftwerk', cat: 'energie', s: 3, dir: true, kw: -400, w: 8, fuel: 'kohle', t: 2.5, tech: 'dampfkraft', cost: { taler: 450, quader: 40, stahl: 20, zahnrad: 15 }, d: 'Bis 400 kW. Verheizt Kohle, je nach Last.' },
  geothermie: { n: 'Erdwärmewerk', cat: 'energie', s: 2, kw: -650, w: 4, vent: true, tech: 'geothermie', cost: { taler: 1200, beton: 40, stahl: 30, motor: 4 }, d: '650 kW ohne Brennstoff. Muss auf einer heißen Quelle stehen.' },

  weg: { n: 'Weg', cat: 'zier', s: 1, deco: 0.3, flat: true, cost: { taler: 1 }, d: 'Gepflasterter Weg. Lässt sich ziehen.' },
  blumen: { n: 'Blumenbeet', cat: 'zier', s: 1, deco: 1, cost: { taler: 6 }, d: 'Macht Häuser im Umkreis von 5 Feldern zufriedener.' },
  baum: { n: 'Birke', cat: 'zier', s: 1, deco: 1, cost: { taler: 6 }, d: 'Ein Baum für die Siedlung.' },
  bank: { n: 'Bank', cat: 'zier', s: 1, dir: true, deco: 1.5, tech: 'zierde', cost: { taler: 10, bretter: 2 }, d: 'Zum Ausruhen mit Blick auf den Fjord.' },
  laterne: { n: 'Laterne', cat: 'zier', s: 1, deco: 1.5, tech: 'zierde', cost: { taler: 10, eisen: 1 }, d: 'Leuchtet nachts.' },
  brunnen: { n: 'Brunnen', cat: 'zier', s: 2, deco: 5, tech: 'zierde', cost: { taler: 60, quader: 15 }, d: 'Plätschert auf dem Dorfplatz.' },
  maibaum: { n: 'Maibaum', cat: 'zier', s: 1, deco: 4, tech: 'zierde', cost: { taler: 50, bretter: 6, stoff: 2 }, d: 'Geschmückt mit bunten Bändern.' },
};

// Bedarf je Bewohner und Minute
export const TIERS = [
  { n: 'Siedler', cap: 8, tax: 1.3, needs: { fisch: 0.12 }, services: ['markt'] },
  { n: 'Handwerker', cap: 14, tax: 2, needs: { fisch: 0.1, brot: 0.1, stoff: 0.04 }, services: ['markt', 'schule'], tech: 'handwerker', cost: { taler: 60, bretter: 10, quader: 10 } },
  { n: 'Ingenieure', cap: 22, tax: 3.2, needs: { brot: 0.12, stoff: 0.05, konserve: 0.08, lampe: 0.04 }, services: ['markt', 'schule', 'bad'], tech: 'ingenieure', cost: { taler: 180, quader: 20, glas: 10, stahl: 4 } },
  { n: 'Visionäre', cap: 32, tax: 5, needs: { brot: 0.12, konserve: 0.1, lampe: 0.05, radio: 0.025 }, services: ['markt', 'schule', 'bad', 'theater'], tech: 'visionaere', cost: { taler: 450, beton: 25, stahl: 12, lampe: 5 } },
];
export const SERVICE_NAMES = { markt: 'Marktplatz', schule: 'Schule', bad: 'Badehaus', theater: 'Theater' };

// x,y = Platz im Forschungsbaum; c = Kosten; e = dauerhafte Wirkung
export const TECHS = {
  verteiler: { n: 'Verteiler', a: 0, y: 0, c: { skizze: 8 }, d: 'Verteiler und Sortierer für Bänder.' },
  landwirtschaft: { n: 'Landwirtschaft', a: 0, y: 1, c: { skizze: 15 }, d: 'Getreidefarm, Mühle und Bäckerei.' },
  schafzucht: { n: 'Schafzucht', a: 0, y: 2, c: { skizze: 15 }, d: 'Schäferei und Weberei.' },
  zierde: { n: 'Dorfplatz', a: 0, y: 3, c: { skizze: 8 }, d: 'Brunnen, Bank, Laterne und Maibaum.' },
  glas: { n: 'Glasschmelze', a: 0, y: 4, c: { skizze: 15 }, d: 'Schmelzöfen machen Glas aus Sand.' },
  wasserkraft: { n: 'Wasserkraft', a: 0, y: 5, c: { skizze: 15 }, d: 'Wasserrad und Strommast.' },

  lagerkunde: { n: 'Lagerkunde', a: 1, y: 0, c: { skizze: 20 }, r: ['verteiler'], e: { cap: 100 }, d: 'Jedes Lager fasst 100 mehr je Ware.' },
  handwerker: { n: 'Handwerkerviertel', a: 1, y: 1.5, c: { skizze: 30 }, r: ['landwirtschaft', 'schafzucht'], d: 'Schule. Häuser werden zu Handwerkerhäusern.' },
  handel: { n: 'Seehandel', a: 1, y: 3, c: { skizze: 20 }, r: ['zierde'], d: 'Hafen mit Aufträgen und Handelsschiffen.' },
  werkzeug: { n: 'Bessere Hacken', a: 1, y: 4, c: { skizze: 25 }, r: ['glas'], e: { mine: 0.2 }, d: 'Minen und Holzfäller arbeiten 20 % schneller.' },
  draht: { n: 'Drahtzieherei', a: 1, y: 5, c: { skizze: 15 }, r: ['wasserkraft'], d: 'Werkstätten ziehen Kupferdraht.' },
  messtechnik: { n: 'Messtechnik', a: 2, y: 4.5, c: { skizze: 30 }, r: ['glas', 'draht'], d: 'Messgeräte für die nächste Forschungsstufe.' },

  schnellband: { n: 'Schnellband', a: 3, y: 0, c: { skizze: 25, messgeraet: 25 }, r: ['lagerkunde', 'messtechnik'], d: 'Bänder mit doppeltem Tempo. Kräne laden schneller.', e: { kran: 1 } },
  baupause: { n: 'Baupläne', a: 3, y: 1, c: { skizze: 15, messgeraet: 15 }, r: ['messtechnik'], d: 'Ganze Anlagen kopieren und einfügen.' },
  duenger: { n: 'Fruchtfolge', a: 3, y: 2, c: { skizze: 25, messgeraet: 25 }, r: ['handwerker', 'messtechnik'], e: { farm: 0.3 }, d: 'Farmen, Schäfereien und Fischereien liefern 30 % mehr.' },
  stahl: { n: 'Stahlkocherei', a: 3, y: 3.5, c: { skizze: 20, messgeraet: 20 }, r: ['messtechnik'], d: 'Schmelzöfen kochen Stahl.' },
  lampen: { n: 'Glühlampen', a: 3, y: 5, c: { skizze: 25, messgeraet: 25 }, r: ['messtechnik'], d: 'Werkstätten bauen Lampen.' },

  fabrik: { n: 'Fabrikhalle', a: 4, y: 3, c: { skizze: 40, messgeraet: 40 }, r: ['stahl'], d: 'Fabrik mit Getrieben.' },
  windkraft: { n: 'Windkraft', a: 4, y: 4, c: { skizze: 25, messgeraet: 25 }, r: ['stahl'], d: 'Windräder.' },
  dampfkraft: { n: 'Dampfkraft', a: 4, y: 5, c: { skizze: 35, messgeraet: 35 }, r: ['stahl'], d: 'Dampfkraftwerk mit Kohle.' },
  konserven: { n: 'Konserven', a: 5, y: 1, c: { skizze: 30, messgeraet: 30 }, r: ['fabrik'], d: 'Fabriken füllen Fisch in Dosen.' },
  ingenieure: { n: 'Ingenieurviertel', a: 6, y: 1.5, c: { skizze: 60, messgeraet: 60 }, r: ['konserven', 'lampen'], d: 'Badehaus. Handwerkerhäuser lassen sich aufwerten.' },
  beton: { n: 'Beton', a: 5, y: 2.5, c: { skizze: 30, messgeraet: 30 }, r: ['fabrik'], d: 'Fabriken mischen Beton.' },
  motoren: { n: 'Motoren', a: 5, y: 3.5, c: { skizze: 45, messgeraet: 45 }, r: ['fabrik'], d: 'Fabriken bauen Motoren.' },
  schaltkreise: { n: 'Schaltkreise', a: 5, y: 4.5, c: { skizze: 45, messgeraet: 45 }, r: ['fabrik', 'lampen'], d: 'Fabriken löten Schaltkreise.' },
  prototypen: { n: 'Prototypenbau', a: 6, y: 4, c: { skizze: 60, messgeraet: 60 }, r: ['motoren', 'schaltkreise'], d: 'Prototypen für die dritte Forschungsstufe.' },

  expressband: { n: 'Expressband', a: 7, y: 0, c: { skizze: 50, messgeraet: 50, prototyp: 50 }, r: ['schnellband', 'prototypen'], e: { kran: 1.5 }, d: 'Die schnellsten Bänder.' },
  radio: { n: 'Rundfunk', a: 7, y: 1.5, c: { skizze: 50, messgeraet: 50, prototyp: 40 }, r: ['ingenieure', 'prototypen'], d: 'Fabriken bauen Radios.' },
  fliessband: { n: 'Schichtplan', a: 7, y: 2.7, c: { skizze: 60, messgeraet: 60, prototyp: 50 }, r: ['prototypen'], e: { craft: 0.25 }, d: 'Alle Fertigung läuft 25 % schneller.' },
  tiefbau: { n: 'Tiefbau', a: 7, y: 3.8, c: { skizze: 40, messgeraet: 40, prototyp: 40 }, r: ['prototypen', 'beton'], d: 'Tiefbohrer, auch für Polarkristall.' },
  elektroofen: { n: 'Elektroofen', a: 7, y: 5, c: { skizze: 40, messgeraet: 40, prototyp: 40 }, r: ['prototypen'], d: 'Schneller schmelzen ohne Heizkohle.' },
  geothermie: { n: 'Erdwärme', a: 8, y: 5, c: { skizze: 40, messgeraet: 40, prototyp: 40 }, r: ['tiefbau'], d: 'Strom aus heißen Quellen.' },
  visionaere: { n: 'Neue Oberstadt', a: 8, y: 1.5, c: { skizze: 80, messgeraet: 80, prototyp: 80 }, r: ['radio'], d: 'Theater. Ingenieurhäuser lassen sich aufwerten.' },
  akkus: { n: 'Akkus', a: 8, y: 3, c: { skizze: 50, messgeraet: 50, prototyp: 50 }, r: ['tiefbau'], d: 'Fabriken bauen Akkus.' },
  optik: { n: 'Polaroptik', a: 9, y: 3.5, c: { skizze: 60, messgeraet: 60, prototyp: 60 }, r: ['akkus'], d: 'Linsen aus Polarkristall und Lichtproben.' },
  nordlicht: { n: 'Nordlichtwerk', a: 10, y: 3.5, c: { skizze: 100, messgeraet: 100, prototyp: 100, probe: 60 }, r: ['optik'], d: 'Nordlichtkerne und der große Turm.' },
  inf_mine: { n: 'Fördertechnik', a: 10, y: 1, inf: true, c: { skizze: 60, messgeraet: 60, prototyp: 60, probe: 30 }, r: ['optik'], e: { mine: 0.1, farm: 0.1 }, d: 'Alle Rohstoffe 10 % schneller. Beliebig oft.' },
  inf_craft: { n: 'Fertigungstechnik', a: 10, y: 2.2, inf: true, c: { skizze: 60, messgeraet: 60, prototyp: 60, probe: 30 }, r: ['optik'], e: { craft: 0.1 }, d: 'Alle Fertigung 10 % schneller. Beliebig oft.' },
  inf_taler: { n: 'Handelskunst', a: 10, y: 5, inf: true, c: { skizze: 60, messgeraet: 60, prototyp: 60, probe: 30 }, r: ['optik'], e: { taler: 0.1 }, d: '10 % mehr Taler aus Steuern und Handel. Beliebig oft.' },
};

export const STAGES = [
  { n: 'Fundament', c: { beton: 150, stahl: 80 } },
  { n: 'Turmschaft', c: { stahl: 120, getriebe: 60, glas: 150 } },
  { n: 'Maschinenraum', c: { motor: 50, schaltkreis: 80 } },
  { n: 'Linsenkranz', c: { linse: 50, akku: 50, kristall: 80 } },
  { n: 'Zündung', c: { kern: 20, lampe: 80 } },
];

// Aufgaben führen durch das Spiel. Typen: build, made (hergestellt), tech, pop, tier, land, stage, power, trade
export const QUESTS = [
  { n: 'Holz für den Anfang', t: 'build', k: 'holzfaeller', v: 1, d: 'Öffne „Bauen“, dann „Rohstoffe“. Stelle einen Holzfäller an den Waldrand.', r: { taler: 40 } },
  { n: 'Das erste Band', t: 'made', k: 'holz', v: 5, d: 'Ziehe ein Förderband vom Pfeil des Holzfällers bis ans Kontor. Dort landen die Stämme im Lager.', r: { taler: 60 } },
  { n: 'Fisch auf den Tisch', t: 'made', k: 'fisch', v: 5, d: 'Baue eine Fischerei ans Ufer und ziehe ein Band von ihrem Pfeil ans Kontor.', r: { taler: 60 } },
  { n: 'Ein Dach über dem Kopf', t: 'build', k: 'haus', v: 4, d: 'Baue 4 Wohnhäuser. Bewohner zahlen Steuern und arbeiten für dich.', r: { taler: 60, bretter: 15 } },
  { n: 'Markttag', t: 'build', k: 'markt', v: 1, d: 'Ein Marktplatz in der Nähe versorgt die Häuser mit Fisch.', r: { taler: 80 } },
  { n: 'Bretter sägen', t: 'made', k: 'bretter', v: 10, d: 'Führe die Stämme durch ein Sägewerk. Tipp: Ein Verladekran am Kontor belädt eine Maschine direkt davor von selbst.', r: { taler: 80 } },
  { n: 'Stein und Quader', t: 'made', k: 'quader', v: 10, d: 'Mine auf graues Steinfeld, dann ein Steinmetz.', r: { taler: 80 } },
  { n: 'Glut im Ofen', t: 'made', k: 'kupfer', v: 10, d: 'Ein Schmelzofen braucht Kupfererz und Kohle. Wähle im Ofen „Kupferbarren“. Beide Waren dürfen auf demselben Band kommen.', r: { taler: 120 } },
  { n: 'Erste Ideen', t: 'made', k: 'skizze', v: 5, d: 'Eine Werkstatt macht Skizzen aus Brettern und Kupfer.', r: { taler: 120 } },
  { n: 'Wissen ist Macht', t: 'build', k: 'akademie', v: 1, d: 'Baue eine Akademie und wähle unter „Forschung“ dein erstes Thema.', r: { taler: 100, skizze: 8 } },
  { n: 'Mehr Hände', t: 'pop', v: 60, d: '60 Bewohner. Zu wenige Arbeitskräfte bremsen alle Betriebe.', r: { taler: 150 } },
  { n: 'Neues Land', t: 'land', v: 1, d: 'Zoome heraus und tippe ein blasses Gebiet neben deinem an, um es zu erschließen.', r: { taler: 150 } },
  { n: 'Täglich Brot', t: 'made', k: 'brot', v: 20, d: 'Erforsche Landwirtschaft. Getreide wird in der Mühle zu Mehl, Mehl in der Bäckerei zu Brot.', r: { taler: 200 } },
  { n: 'Warme Kleidung', t: 'made', k: 'stoff', v: 10, d: 'Erforsche Schafzucht und webe Stoff.', r: { taler: 200 } },
  { n: 'Handwerker ziehen ein', t: 'tier', k: 1, v: 3, d: 'Erforsche das Handwerkerviertel, baue eine Schule und werte 3 Häuser auf.', r: { taler: 300 } },
  { n: 'Die Kraft des Wassers', t: 'power', v: 50, d: 'Erforsche Wasserkraft. Stelle ein Wasserrad ans Ufer und einen Strommast daneben.', r: { taler: 200, kupfer: 20 } },
  { n: 'Klares Glas', t: 'made', k: 'glas', v: 20, d: 'Sand liegt oft in Ufernähe. Vielleicht musst du dafür Land erschließen.', r: { taler: 200 } },
  { n: 'Genau gemessen', t: 'made', k: 'messgeraet', v: 10, d: 'Zahnrad, Glas und Draht ergeben ein Messgerät.', r: { taler: 300 } },
  { n: 'Schiff in Sicht', t: 'trade', v: 1, d: 'Baue einen Hafen und erfülle einen Auftrag.', r: { taler: 400 } },
  { n: 'Harter Stahl', t: 'made', k: 'stahl', v: 20, d: 'Eisenbarren und Kohle werden im Schmelzofen zu Stahl.', r: { taler: 400 } },
  { n: 'Die Fabrikhalle', t: 'build', k: 'fabrik', v: 1, d: 'Fabriken brauchen Strom. Setze einen Mast in die Nähe.', r: { taler: 500 } },
  { n: 'Eine kleine Stadt', t: 'pop', v: 250, d: '250 Bewohner. Aufwerten spart Platz.', r: { taler: 600 } },
  { n: 'Ingenieure gesucht', t: 'tier', k: 2, v: 3, d: 'Konserven, Lampen und ein Badehaus locken Ingenieure an.', r: { taler: 800 } },
  { n: 'Prototypen', t: 'made', k: 'prototyp', v: 10, d: 'Motor und Schaltkreis zusammen ergeben einen Prototyp.', r: { taler: 1000 } },
  { n: 'Tief unter dem Eis', t: 'made', k: 'kristall', v: 20, d: 'Polarkristall liegt am Rand der Karte. Nur der Tiefbohrer erreicht ihn.', r: { taler: 1500 } },
  { n: 'Funkstille gibt es nicht', t: 'made', k: 'radio', v: 10, d: 'Baue Radios für die Visionäre.', r: { taler: 1500 } },
  { n: 'Licht in der Probe', t: 'made', k: 'probe', v: 10, d: 'Linse und Akku ergeben eine Lichtprobe.', r: { taler: 2000 } },
  { n: 'Der große Turm', t: 'build', k: 'nordlicht', v: 1, d: 'Erforsche das Nordlichtwerk und lege den Grundstein.', r: { taler: 3000 } },
  { n: 'Das Nordlicht', t: 'stage', v: 5, d: 'Beliefere alle fünf Bauabschnitte aus dem Lager.', r: { taler: 10000 } },
];

export const FEATS = [
  { id: 'belt500', n: 'Bandmeister', d: '500 Bänder verlegt', f: (g) => g.countBelts() >= 500, v: 500 },
  { id: 'pop100', n: 'Dorf', d: '100 Bewohner', f: (g) => g.pop >= 100, v: 200 },
  { id: 'pop500', n: 'Stadt', d: '500 Bewohner', f: (g) => g.pop >= 500, v: 1000 },
  { id: 'pop1000', n: 'Metropole am Fjord', d: '1.000 Bewohner', f: (g) => g.pop >= 1000, v: 3000 },
  { id: 'land10', n: 'Landvermesser', d: '10 Gebiete erschlossen', f: (g) => g.landBought >= 10, v: 800 },
  { id: 'landall', n: 'Der ganze Fjord', d: 'Alle Gebiete erschlossen', f: (g) => g.landBought >= 32, v: 10000 },
  { id: 'happy', n: 'Wohlfühlort', d: '95 % Zufriedenheit bei 150 Bewohnern', f: (g) => g.pop >= 150 && g.happy >= 0.95, v: 500 },
  { id: 'power1000', n: 'Unter Strom', d: '1.000 kW Leistung', f: (g) => g.powerMade >= 1000, v: 1000 },
  { id: 'rich', n: 'Volle Truhe', d: '20.000 Taler besitzen', f: (g) => g.taler >= 20000, v: 2000 },
  { id: 'trade10', n: 'Ehrbarer Kaufmann', d: '10 Aufträge erfüllt', f: (g) => g.trades >= 10, v: 1000 },
  { id: 'deco50', n: 'Grüner Daumen', d: '50-mal Zierde gebaut', f: (g) => g.countDeco() >= 50, v: 500 },
  { id: 'made10k', n: 'Fließbandarbeit', d: '10.000 Waren gefertigt', f: (g) => g.madeTotal >= 10000, v: 1500 },
];
