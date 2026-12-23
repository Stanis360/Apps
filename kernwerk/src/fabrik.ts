import { AUFTRAEGE_MAX, AUFTRAG_AB, AUFTRAG_ALLE, neuerAuftrag } from './auftraege';
import type { Auftrag } from './auftraege';
import { AB_TIEFE, BEWOHNER, SIEDLER_MAX, SIEDLER_PLUS, VORRAT_SEKUNDEN, FLUG, GEBAEUDE, GROSSMAST_WEITE, MAST_WEITE, METALLE, PLANETEN, PROBEN_IDS, ROHRE, SCHICHTEN, START_BARREN, START_GESTEIN, METEOR_SEKUNDEN, TAG_SEKUNDEN, TAKT_MAX, TAKT_PLUS, TEILE, TEIL_IDS, TEMPO, TUNNEL_WEITE, TORWELTEN, WETTER, ausLager, istProbe, planetName, postenName, rezept, zahl } from './daten';
import type { Kosten, PlanetId, Posten, Probe, Rohstoff, TeilId, Typ, Ware, Zutat } from './daten';
import { STERNAST, STUFEN, baum, berechneWerte, brauchtForschung, fehlt, finde, forschungsKosten, klar, leistungsPreis, minuten } from './forschung';
import type { Boni, Maschine, Stand, Werte } from './forschung';
import { BREITE, HOEHE, MITTE_X, NORD, SUED, UFER, dX, drin, feld, ladeKarte, um, weite } from './karte';
import type { Karte } from './karte';
import { wuerfel } from './rauschen';
import { Statistik } from './statistik';

/** 0 oben, 1 rechts, 2 unten, 3 links. */
export type Richtung = 0 | 1 | 2 | 3;
export const RICHTUNGEN = [[0, -1], [1, 0], [0, 1], [-1, 0]] as const;

export interface BandWare { ware: Ware; pos: number; von: Richtung }
/** Eine Drohne unterwegs zu einer anderen Station und zurück. */
export interface Flug { x: number; y: number; ware: Ware; menge: number; t: number; dauer: number; da: boolean }
/** Ladung eines Raumfrachters, die bei einem anderen Planeten ankommen soll. */
export interface Sendung { ziel: string; ladung: Partial<Record<Ware, number>> }
/** Tunnel: Eingang oder Ausgang. Drohnenstation: verschickt (ein) oder empfängt (aus). */
export type Rolle = 'ein' | 'aus';

/** Masten, deren Kreise sich berühren. Jedes Netz rechnet seinen Strom für sich. */
export interface Netz { masten: Gebaeude[]; angebot: number; bedarf: number; anteil: number }

/** Umbau eines Felds durch den Spieler. */
export const PLANIERT = 1, BETON = 2;
export interface Meteor { x: number; y: number; /** Spielzeit des Einschlags. */ seit: number }

export interface Gebaeude {
  typ: Typ;
  x: number;
  y: number;
  richtung: Richtung;
  /** Waren auf dem Band oder im Tunnel, die vorderste zuerst. */
  waren: BandWare[];
  eingang: Partial<Record<Ware, number>>;
  ausgang: Ware[];
  /** Fortschritt des laufenden Stücks, 0 bis 1. */
  fortschritt: number;
  laeuft?: Ware;
  arbeitet: boolean;
  /** Läuft nur mit, während die Maschine arbeitet; treibt die Animation. */
  uhr: number;
  naechstesBand: number;
  /** Was die Maschine herstellt, durchlässt, empfängt oder welche Proben sie holt. */
  wahl?: Zutat;
  rolle?: Rolle;
  /** Rohre im laufenden Arbeitsgang des Kernbohrers oder Siedler in der Wohnkuppel. */
  menge?: number;
  /** Nummer des Schachts, an dem der Kernbohrer arbeitet. */
  schacht?: number;
  flug?: Flug;
  /** Strom in diesem Akku, in MW-Sekunden. */
  ladung?: number;
  /** Schüsse dieses Sonnenkatapults, damit die Ansicht jeden sieht. */
  schuesse?: number;
  /** Zielplanet des Raumfrachters, sonst fliegt er zum ersten anderen Planeten. */
  ziel?: string;
}

const AUSGANG_MAX = 3;
const PUFFER_MAX = 200;
const STATION_MAX = 40;
const EINGANG_MAX: Partial<Record<Typ, Partial<Record<Ware, number>>>> = {
  schmelze: { erz: 4, roh: 4 },
  lavaschmelze: { erz: 4, roh: 4 },
  grossschmelze: { erz: 12, roh: 12 },
  montage: { stoff: 6, barren: 4 },
  zelle: { eis: 5 },
  methan: { roh: 5 },
  fusion: { eis: 8 },
  sonnenofen: { erz: 6, roh: 6 },
  elektrolyse: { erz: 4 },
  osmose: { eis: 5 },
  bio: { eis: 5 },
  plasma: { eis: 5 },
  brutkammer: { erz: 4, roh: 4 },
  prismenschmelze: { erz: 6, roh: 6 },
  lichtbogen: { erz: 8, roh: 8 },
  replikator: { erz: 6 },
  rohrfabrik: { stoff: 24, barren: 16 },
  antimaterie: { kern: 5 },
};
const ERZEUGER: ReadonlySet<Typ> = new Set<Typ>(['wind', 'solar', 'zelle', 'geo', 'kraft', 'methan', 'fusion', 'magma', 'turm', 'osmose', 'solarteich', 'bio', 'resonator', 'blitz', 'plasma', 'pilzfarm', 'prismenturm', 'sturmturbine', 'nullpunkt', 'empfaenger', 'antimaterie']);
/** Stehen direkt auf dem gesperrten Gelände, auch ohne Pontons. */
export const PUMPEN: ReadonlySet<Typ> = new Set<Typ>(['pumpe', 'lavapumpe', 'sandpumpe', 'solepumpe', 'moorpumpe', 'kluftbagger', 'quecksilberpumpe', 'nanopumpe']);
const SCHMELZEN: ReadonlySet<Typ> = new Set<Typ>(['schmelze', 'grossschmelze', 'lavaschmelze', 'sonnenofen', 'elektrolyse', 'brutkammer', 'prismenschmelze', 'lichtbogen', 'replikator']);
/** Wie oft so schnell wie eine einfache Schmelze. */
const SCHMELZTEMPO: Partial<Record<Typ, number>> = { grossschmelze: 6, lavaschmelze: 2, sonnenofen: 3, brutkammer: 2, prismenschmelze: 3, lichtbogen: 4, replikator: 2 };
/** Barren je Stück Erz, sonst einer. */
const AUSBEUTE: Partial<Record<Typ, number>> = { elektrolyse: 2, replikator: 3 };
export const istMast = (g: { typ: Typ }): boolean => g.typ === 'mast' || g.typ === 'umspannwerk' || g.typ === 'grossmast';
/** Abstand der Gebäudemitte vom Feld links oben. */
const mitte = (g: { typ?: Typ }): number => (g.typ ? (GEBAEUDE[g.typ].groesse - 1) / 2 : 0);
/** Auf diese Maschinen wirkt ein Taktgeber. */
const TAKTBAR: ReadonlySet<Typ> = new Set<Typ>([...PUMPEN, ...SCHMELZEN, 'mine', 'grossmine', 'montage', 'rohrfabrik', 'teilewerk', 'schmiede', 'labor', 'bohrer', 'katapult']);
/** Bauen Bauteile nach Wahl. */
export const bautTeile = (typ: Typ): boolean => typ === 'teilewerk' || typ === 'schmiede';
/** Stehen nur auf dem Bauplatz ihres Planeten. */
const PLATZ: Partial<Record<Typ, string>> = {
  geo: 'Das Erdwärmewerk braucht eine heiße Spalte unter sich.', turm: 'Der Solarturm braucht harten Fels unter sich.',
  resonator: 'Der Resonator braucht ein goldenes Resonanzfeld unter sich.', blitz: 'Der Blitzfänger braucht blauen Metallfels unter sich.',
};
export const DREHBAR: ReadonlySet<Typ> = new Set<Typ>(['band', 'filter']);
const NUR_AUF: Partial<Record<Typ, PlanetId>> = { zelle: 'eis', geo: 'lava', turm: 'wueste', osmose: 'salz', bio: 'pilz', resonator: 'kristall', blitz: 'sturm', plasma: 'ruinen' };
export const POSTEN: Posten[] = ['barren', 'stoff', ...PROBEN_IDS, ...METALLE, ...TEIL_IDS, 'gestein'];
const istPosten = (w: string): w is Posten => (POSTEN as string[]).includes(w);

export const schichtBei = (tiefe: number): number => {
  const i = SCHICHTEN.findIndex((s) => tiefe < s.bis);
  return i < 0 ? SCHICHTEN.length - 1 : i;
};

export class Fabrik {
  readonly karte: Karte;
  readonly gebaeude: Gebaeude[] = [];
  private readonly belegt = new Map<number, Gebaeude>();
  lager = { ...Object.fromEntries(POSTEN.map((p) => [p, 0])), barren: START_BARREN, gestein: START_GESTEIN } as Record<Posten, number>;
  /** Verbaute Rohre je Schacht, 0 bis 60. */
  schaechte: number[] = [0];
  zeit = 0;
  /** Spielzeit, zu der der erste Schacht den Kern erreicht hat. */
  kernZeit: number | null = null;
  gebaut = { barren: 0, stoff: 0, rohr: 0 };
  geliefert = { barren: 0, stoff: 0 };
  strom = { angebot: 0, bedarf: 0, anteil: 1, je: {} as Partial<Record<Typ | 'waermerohr' | 'funk', number>> };
  /** Boni aller erreichten Kerne, auch der anderen Planeten. */
  boni: Boni = {};
  /** Forschung oder Leistung hat sich geändert und muss auf die anderen Planeten übertragen werden. */
  neu = false;
  /** Umkreis der Strommasten in Feldern. */
  mastWeite = MAST_WEITE;
  private netze: Netz[] = [];
  private readonly amNetz = new Map<Gebaeude, Netz>();
  /** Welche Maschinen an welchem Taktgeber stehen und umgekehrt. */
  private readonly amTakt = new Map<Gebaeude, Gebaeude[]>();
  readonly statistik = new Statistik();
  /** Nach jedem Bau und Abriss werden die Netze neu bestimmt. */
  private netzeAlt = true;

  /** Abgetragene Berge und Beton, ein Eintrag je Feld. */
  readonly umbau = new Uint8Array(BREITE * HOEHE);
  /** Zählt jede Änderung am Gelände, damit die Ansicht nachzieht. */
  umbauStand = 0;
  umgebaut = 0;
  /** Nummern der geborgenen Wracks. */
  geborgen: number[] = [];
  meteore: Meteor[] = [];
  gesammelt = 0;

  auftraege: Auftrag[] = [];
  /** Ausgelieferte Aufträge auf diesem Planeten. */
  erledigt = 0;
  /** Alle Siedler auf dem Planeten und ihr Faktor auf das Tempo aller Maschinen. */
  siedler = 0;
  get fleiss(): number { return 1 + Math.min(SIEDLER_MAX, Math.floor(this.siedler) * SIEDLER_PLUS); }

  forschung: Stand = {};
  leistung: Stand = {};
  /** Laufende Forschung und ihr Fortschritt von 0 bis 1. */
  forscht: { key: string; t: number } | null = null;
  w: Werte;
  /** Erreichte Meilensteine. */
  meilen: Record<string, true> = {};
  windGebaut = false;
  /** Lavaflüsse bleiben flüssig (Forschung „Glut halten“). */
  glut = false;
  /** Laufende Nacht: true, solange der Strom gereicht hat. */
  nacht: boolean | null = null;
  nachtGeschafft = false;
  /** Gelieferte Barren je Sekunde der letzten Minute. */
  private minute = new Array<number>(60).fill(0);
  /** Geglätteter Überschuss an Strom, den die anderen Planeten per Funkstrom bekommen. */
  ueberschuss = 0;
  /** Vom Raumfrachter abgeschickt, aber noch nicht übergeben. */
  versandt: Sendung[] = [];
  /** Was die Reise über alle anderen Planeten weiß. */
  anderer = {
    /** Schlüssel der anderen Planeten, ihre erreichten Kerne und ihr Funkstrom in MW. */
    orte: [] as string[], kerne: 0, funk: 0,
    /** Fertige Abschnitte aller Sternentore und aller Sternenhüllen. */
    tor: 0, huelle: 0,
    /** Das neueste Sonnensystem, wie viele seiner Planeten eine Fabrik haben und wie weit sein Tor oder seine Hülle ist. */
    system: 1, gelandet: 1, stand: 0,
    /** Dieses Teil braucht die Sternenhülle gerade, sonst der Grund, warum sie keines nimmt. */
    bedarf: null as TeilId | null, grund: 'Eine Sternenhülle entsteht erst hinter dem Sternentor.',
  };
  /** Vom Sonnenkatapult verschossen, aber noch nicht verbaut. */
  geschossen = 0;

  constructor(readonly id: PlanetId, readonly system = 1) {
    this.karte = ladeKarte(id, system);
    this.w = berechneWerte(id, this.forschung, this.leistung);
    this.setze('kapsel', ...this.karte.kapsel);
  }

  /** Eindeutiger Name für Spielstand und Ziele: „eis“, im zweiten Sonnensystem „eis2“. */
  get ort(): string { return this.system > 1 ? `${this.id}${this.system}` : this.id; }
  get name(): string { return planetName(this.id, this.system); }
  /** Hinter jedem Sternentor braucht der Kernbohrer um die Hälfte mehr Strom und Zeit. */
  get haerte(): number { return 1 + (this.system - 1) * 0.5; }
  /** Strom aus dem Kern in MW. Er zählt für das Sternentor. */
  get kernStrom(): number { return (this.strom.je.kraft ?? 0) + (this.strom.je.waermerohr ?? 0); }

  /** Tiefe des tiefsten Schachts. */
  get tiefe(): number { return Math.max(0, ...this.schaechte); }
  set tiefe(n: number) { this.schaechte[0] = n; }
  get fertigeSchaechte(): number { return this.schaechte.filter((t) => t >= ROHRE).length; }
  get barrenJeMinute(): number { return this.minute.reduce((a, b) => a + b, 0); }

  /** 0 = Mitternacht, 0,5 = Mittag. Das Spiel beginnt am Vormittag. */
  get tageszeit(): number { return (this.zeit / TAG_SEKUNDEN + 0.35) % 1; }
  get licht(): number { return Math.min(1, Math.max(0, (Math.sin((this.tageszeit - 0.25) * Math.PI * 2) + 0.18) / 0.5)); }
  /** Ortszeit: Im Osten geht die Sonne früher auf, auf der Rückseite des Planeten ist Nacht, wenn an der Kapsel Tag ist. */
  tageszeitBei(x: number): number { return (this.zeit / TAG_SEKUNDEN + 1.35 + dX(x, MITTE_X) / BREITE) % 1; }
  /** Sonnenlicht an einem Ort, 0 bis 1. */
  lichtBei(x: number): number { return Math.min(1, Math.max(0, (Math.sin((this.tageszeitBei(x) - 0.25) * Math.PI * 2) + 0.18) / 0.5)); }
  /** Unwetter, 0 bis 1: jeden zweiten Nachmittag gut 40 Sekunden lang, auf dem Sturmplaneten als Gewitter jede zweite Nacht. */
  get sturm(): number {
    if (this.id === 'sturm') return !this.w.sturmrufer && Math.floor(this.zeit / TAG_SEKUNDEN + 0.35) % 2 === 1 ? 0 : Math.max(0, Math.min(1, (this.tageszeit - 0.72) * 40, (0.96 - this.tageszeit) * 40));
    if ((this.id !== 'wueste' && !WETTER[this.id]) || Math.floor(this.zeit / TAG_SEKUNDEN + 0.35) % 2 === 0) return 0;
    return Math.max(0, Math.min(1, (this.tageszeit - 0.58) * 40, (0.76 - this.tageszeit) * 40));
  }
  /** Resonanzwelle auf dem Kristallplaneten, 0 bis 1: alle zwei Minuten, eine halbe Minute lang. */
  get resonanz(): number {
    if (this.id !== 'kristall') return 0;
    const t = this.zeit % 120;
    return Math.max(0, Math.min(1, (t - 80) / 3, (112 - t) / 5));
  }
  get anteilTiefe(): number { return this.tiefe / ROHRE; }

  /** Halbe Breite des gesperrten Geländes: wächst, schrumpft oder bleibt, je nach Planet. */
  get wegBreite(): number {
    if (this.id === 'lava') return 1.15 * (this.glut ? 1 : 1 - this.anteilTiefe);
    if (PLANETEN[this.id].wegWird === 'bleibt') return 1.15;
    if (PLANETEN[this.id].wegWird === 'schmaler') return 1.15 * (1 - 0.5 * Math.min(1, this.anteilTiefe * this.w.verdunstung));
    return 1.15 + (this.w.eisschild ? 0 : (this.id === 'eis' ? 1.6 : 1.1) * this.anteilTiefe);
  }
  /** Trockengefallener Boden eines Salzsees. Er ist reines Lithiumsalz. */
  seebett(x: number, y: number): boolean { return this.id === 'salz' && this.karte.abstand(x, y) < UFER && !this.beton(x, y) && !this.gesperrt(x, y); }
  gesperrt(x: number, y: number): boolean { return this.karte.abstand(x, y) < this.wegBreite && !this.beton(x, y); }
  beton(x: number, y: number): boolean { return this.umbau[feld(x, y)] === BETON; }
  berg(x: number, y: number): boolean { return this.karte.berg(x, y) && !(drin(x, y) && this.umbau[feld(x, y)]); }
  /** Nummer des Wracks auf diesem Feld, solange es noch niemand geborgen hat. */
  wrackBei(x: number, y: number): number { return this.karte.wracks.findIndex(([a, b], i) => dX(x, a) >= 0 && dX(x, a) < 2 && y >= b && y < b + 2 && !this.geborgen.includes(i)); }
  meteorBei(x: number, y: number): Meteor | undefined { return this.meteore.find((m) => m.x === um(x) && m.y === y); }

  // ---------- Gelände umbauen ----------
  /** Liefert den Grund, warum sich dieses Feld nicht abtragen oder betonieren lässt, oder null. */
  umbauHindernis(was: 'graben' | 'beton', x: number, y: number): string | null {
    if (!drin(x, y)) return 'Die Polkappen bleiben, wie sie sind.';
    if (was === 'graben') return this.berg(x, y) ? null : 'Hier ist kein Berg.';
    if (this.beton(x, y)) return 'Hier liegt schon Beton.';
    if (this.berg(x, y)) return 'Hier steht ein Berg. Trag ihn zuerst ab.';
    // Wo das Wasser steigt, lässt sich auch das Ufer sichern, bevor es überflutet wird.
    if (!this.gesperrt(x, y) && !(PLANETEN[this.id].wegWird === 'breiter' && !this.w.eisschild && this.karte.abstand(x, y) < 2.8)) return `Beton legst du auf ${PLANETEN[this.id].weg}.`;
    const g = this.bei(x, y);
    if (g && (PUMPEN.has(g.typ) || g.typ === 'magma' || g.typ === 'solarteich')) return `${GEBAEUDE[g.typ].name} braucht ${PLANETEN[this.id].weg} unter sich.`;
    return this.lager.gestein < 1 ? 'Dir fehlt Gestein. Trag einen Berg ab, dann hast du wieder welches.' : null;
  }
  /** Baut ein Quadrat aus 3 x 3 Feldern um. Liefert die geänderten Felder und sonst den Grund. */
  baueUm(was: 'graben' | 'beton', mx: number, my: number): { felder: [number, number][]; grund: string | null } {
    const geaendert: [number, number][] = [];
    // Der Grund für das Feld unter der Maus zählt mehr als der seiner Nachbarn.
    let grund = this.umbauHindernis(was, mx, my);
    for (const [i, j] of [[0, 0], [-1, 0], [1, 0], [0, -1], [0, 1], [-1, -1], [1, -1], [-1, 1], [1, 1]]) {
      const x = mx + i, y = my + j, h = this.umbauHindernis(was, x, y);
      if (h) { if (h.startsWith('Dir fehlt')) grund = h; continue; }
      this.umbau[feld(x, y)] = was === 'graben' ? PLANIERT : BETON;
      this.lager.gestein += was === 'graben' ? 1 : -1;
      geaendert.push([um(x), y]);
    }
    if (geaendert.length) { this.umbauStand++; this.umgebaut += geaendert.length; }
    return { felder: geaendert, grund: geaendert.length ? null : grund };
  }
  /** Nimmt Beton wieder weg und gibt das Gestein zurück. */
  brichBetonAuf(x: number, y: number): boolean {
    if (!drin(x, y) || !this.beton(x, y) || this.bei(x, y)) return false;
    this.umbau[feld(x, y)] = this.karte.berg(x, y) ? PLANIERT : 0;
    this.lager.gestein++;
    this.umbauStand++;
    return true;
  }

  // ---------- Funde ----------
  private nimmFund(k: Kosten): Kosten { for (const [p, n] of Object.entries(k)) this.lager[p as Posten] += n!; return k; }
  birgWrack(nr: number): Kosten | null {
    if (!this.karte.wracks[nr] || this.geborgen.includes(nr)) return null;
    this.geborgen.push(nr);
    const teile: Kosten[] = [{ zahnrad: 15 }, { spule: 15 }, { motor: 8 }, { probe1: 15 }, { turbine: 5 }];
    const k: Kosten = { barren: 60, stoff: 30, gestein: 20, ...teile[nr % teile.length], ...(this.id === 'ruinen' ? [{ kern: 5 }, { quantenkern: 3 }, { lichtsegel: 5 }, { blitzkern: 4 }][nr % 4] : {}) };
    return this.nimmFund(Object.fromEntries(Object.entries(k).map(([p, n]) => [p, n! * this.w.wrack])));
  }
  sammleMeteor(m: Meteor): Kosten | null {
    const i = this.meteore.indexOf(m);
    if (i < 0) return null;
    this.meteore.splice(i, 1);
    this.gesammelt++;
    return this.nimmFund({ gestein: 25, barren: 20, ...(this.tiefe >= 13 ? { probe1: 8 } : {}), ...(this.tiefe >= 30 ? { probe2: 5 } : {}) });
  }
  /** Meteoriten fallen auf freie Felder in der Nähe der Kapsel. Höchstens drei bleiben liegen. */
  private pruefeMeteor(vorher: number): void {
    const n = Math.floor(this.zeit / METEOR_SEKUNDEN);
    if (n === Math.floor(vorher / METEOR_SEKUNDEN) || this.meteore.length >= 3) return;
    for (let v = 0; v < 40; v++) {
      const x = um(this.karte.kapsel[0] + Math.floor((wuerfel(n, v, 1) - 0.5) * 56)), y = this.karte.kapsel[1] + Math.floor((wuerfel(n, v, 2) - 0.5) * 34);
      if (!drin(x, y) || this.bei(x, y) || this.berg(x, y) || this.gesperrt(x, y) || this.erzBei(x, y) || this.wrackBei(x, y) >= 0) continue;
      this.meteore.push({ x, y, seit: this.zeit });
      return;
    }
  }

  // ---------- Aufträge und Siedler ----------
  private pruefeAuftraege(vorher: number): void {
    const n = Math.floor(this.zeit / AUFTRAG_ALLE);
    if (n === Math.floor(vorher / AUFTRAG_ALLE)) return;
    this.auftraege = this.auftraege.filter((a) => a.bis > this.zeit);
    if (this.auftraege.length < AUFTRAEGE_MAX && this.geliefert.barren >= AUFTRAG_AB) this.auftraege.push(neuerAuftrag(this, n));
  }
  /** Nimmt die Ware aus dem Lager und zahlt den Lohn. */
  liefereAus(a: Auftrag): boolean {
    const i = this.auftraege.indexOf(a);
    if (i < 0 || a.bis <= this.zeit || this.lager[a.was] < a.menge) return false;
    this.lager[a.was] -= a.menge;
    this.auftraege.splice(i, 1);
    this.erledigt++;
    this.nimmFund(a.lohn);
    return true;
  }
  /** Siedler ziehen ein, solange Strom und Vorräte da sind, und sonst langsam wieder aus. */
  private schrittKuppel(g: Gebaeude, dt: number): void {
    if (g.fortschritt <= 0 && this.lager.stoff >= 1 && this.netzVon(g)) { this.lager.stoff--; this.statistik.verbrauche('stoff'); g.fortschritt = 1; }
    g.arbeitet = g.fortschritt > 0;
    g.fortschritt = Math.max(0, g.fortschritt - dt / VORRAT_SEKUNDEN);
    const gut = g.arbeitet && (this.netzVon(g)?.anteil ?? 0) > 0.5;
    g.menge = Math.min(BEWOHNER, Math.max(0, (g.menge ?? 0) + dt * (gut ? 0.2 : -0.1)));
  }

  bei(x: number, y: number): Gebaeude | undefined { return drin(x, y) ? this.belegt.get(feld(x, y)) : undefined; }
  anzahl(typ: Typ): number { return this.gebaeude.reduce((n, g) => n + (g.typ === typ ? 1 : 0), 0); }

  // ---------- Forschung und Leistung ----------
  neueWerte(): void { this.w = berechneWerte(this.id, this.forschung, this.leistung, this.boni); }
  reicht(k: Kosten): boolean { return Object.entries(k).every(([p, n]) => this.lager[p as Posten] >= n!); }
  private zahle(k: Kosten): void { for (const [p, n] of Object.entries(k)) this.lager[p as Posten] -= n!; }

  /** Grund, warum diese Forschung nicht starten kann, oder null. */
  forschungsHindernis(r: number, a: number): string | null {
    if (a === STERNAST && !this.hinterDemTor) return 'Braucht zuerst: das Sternentor';
    const f = baum(this.id)[r][a], vorher = fehlt(this.id, this.forschung, r, a);
    if (vorher.length) return `Braucht zuerst: ${vorher.map((v) => klar(v.name)).join(' und ')}`;
    if (this.forscht) return this.forscht.key === f.key ? 'Wird erforscht' : 'Das Labor ist beschäftigt';
    if (!this.anzahl('labor')) return 'Bau zuerst ein Labor';
    const k = forschungsKosten(this.id, this.forschung, r, a);
    return this.fehlendes(k);
  }
  fehlendes(k: Kosten): string | null {
    const e = Object.entries(k).find(([p, n]) => this.lager[p as Posten] < n!);
    if (!e) return null;
    const n = e[1]! - this.lager[e[0] as Posten];
    return `Dir fehlen ${n} ${postenName(e[0] as Posten, this.id, n)}`;
  }
  erforsche(r: number, a: number): boolean {
    if (this.forschungsHindernis(r, a)) return false;
    this.zahle(forschungsKosten(this.id, this.forschung, r, a));
    this.forscht = { key: baum(this.id)[r][a].key, t: 0 };
    return true;
  }
  /** Baut die nächste Leistungsstufe ein, sofort und ohne Labor. */
  verbessere(m: Maschine): boolean {
    const stufe = this.leistung[m] ?? 0, k = Object.fromEntries(leistungsPreis(m, stufe)) as Kosten;
    if (stufe >= STUFEN || !this.reicht(k)) return false;
    this.zahle(k);
    this.leistung[m] = stufe + 1;
    this.neu = true;
    this.neueWerte();
    return true;
  }
  /** Ab dem zweiten Sonnensystem gibt es den Sternenast. */
  get hinterDemTor(): boolean { return this.anderer.system > 1 || this.system > 1 || !TORWELTEN.includes(this.id); }
  /** Ab dem ersten Kern gibt es Startrampe und Raumfrachter. */
  get raumfahrt(): boolean { return this.kernZeit !== null || this.anderer.orte.length > 0; }
  gibtEs(typ: Typ): boolean { return (NUR_AUF[typ] ?? this.id) === this.id && (!brauchtForschung(typ) || !!finde(this.id, typ)); }
  /** Gibt es das Gebäude auf diesem Planeten, und ist es erforscht? */
  verfuegbar(typ: Typ): boolean {
    if (typ === 'kapsel' || !this.gibtEs(typ)) return false;
    if (typ === 'rampe' || typ === 'frachter') return this.raumfahrt;
    if (AB_TIEFE[typ]) return this.tiefe >= AB_TIEFE[typ] || this.anderer.kerne > 0;
    return !brauchtForschung(typ) || !!this.forschung[typ];
  }
  teilFrei(t: TeilId): boolean { return this.tiefe >= TEILE[t].tiefe; }

  // ---------- Bauen ----------
  kosten(typ: Typ): { barren: number; stoff: number } {
    const d = GEBAEUDE[typ], k = (n: number) => (n ? Math.max(1, Math.round(n * this.w.kosten)) : 0);
    return { barren: k(d.barren), stoff: k(d.stoff) };
  }

  /** Felder unter Minen aus alten Spielständen, die heute kein Erz mehr hätten. */
  readonly altesErz = new Set<number>();
  /** Was hier im Boden liegt. */
  erzBei(x: number, y: number): Rohstoff | undefined { return this.karte.erz(x, y) ?? (this.altesErz.has(feld(x, y)) ? this.karte.fruehesErz(x, y) : undefined); }
  /** Rohstoff unter einer Mine. Die Großmine braucht vier gleiche Felder oder das offene Meer. */
  sorte(typ: Typ, x: number, y: number): Rohstoff | undefined {
    const bei = (a: number, b: number) => this.erzBei(a, b) ?? (this.seebett(a, b) ? 'erz' : undefined);
    const alle = felder(typ, x, y), e = bei(x, y);
    if (typ === 'grossmine' && this.w.tiefsee && alle.every(([a, b]) => this.gesperrt(a, b))) return 'erz';
    if (!e || (e === 'eigen' && PLANETEN[this.id].eigenIst === 'bauplatz')) return undefined;
    return alle.every(([a, b]) => bei(a, b) === e) ? e : undefined;
  }

  /** Liefert den Grund, warum hier nicht gebaut werden kann, oder null. */
  hindernis(typ: Typ, x: number, y: number): string | null {
    if (typ === 'kapsel' || !this.gibtEs(typ)) return 'Das gibt es hier nicht.';
    if (!this.verfuegbar(typ)) return AB_TIEFE[typ] ? `Das gibt es erst ab ${AB_TIEFE[typ]} Rohren Tiefe.` : typ === 'rampe' || typ === 'frachter' ? 'Dafür musst du erst einen Kern erreichen.' : 'Das musst du erst erforschen.';
    const imFluss = PUMPEN.has(typ), weg = PLANETEN[this.id].weg, alle = felder(typ, x, y);
    for (const [a, b] of alle) {
      if (!drin(a, b)) return 'Hier endet die Karte: Auf den Polkappen kannst du nicht bauen.';
      if (this.belegt.has(feld(a, b))) return 'Hier steht schon etwas.';
      if (this.berg(a, b)) return 'Hier steht ein Berg. Trag ihn zuerst ab, unter Gelände.';
      if (this.wrackBei(a, b) >= 0) return 'Hier liegt ein Wrack. Klick es ohne Werkzeug an, um es zu bergen.';
      if (this.meteorBei(a, b)) return 'Hier liegt ein Meteorit. Klick ihn ohne Werkzeug an, um ihn einzusammeln.';
      if (imFluss && !this.gesperrt(a, b)) return `Das geht nur auf ${weg}.`;
      if (!this.w.ponton && !imFluss && typ !== 'magma' && typ !== 'solarteich' && this.gesperrt(a, b)) return `Auf ${weg} kannst du nicht bauen. Mit Beton, unter Gelände, wird fester Boden daraus.`;
      if (typ === 'solarteich' && (this.karte.abstand(a, b) >= UFER || this.beton(a, b))) return 'Der Solarteich braucht vier Felder im Salzsee oder in seinem trockenen Bett.';
      if (PLATZ[typ] && this.karte.erz(a, b) !== 'eigen') return PLATZ[typ]!;
    }
    if (typ === 'mine' && !this.sorte(typ, x, y)) return 'Bohrminen brauchen Erz, Eis oder Gestein unter sich.';
    if (typ === 'grossmine' && !this.sorte(typ, x, y)) return this.w.tiefsee ? 'Die Großmine braucht vier gleiche Erzfelder oder ganz Wasser unter sich.' : 'Die Großmine braucht vier Felder mit demselben Rohstoff.';
    if (typ === 'magma' && !alle.some(([a, b]) => this.gesperrt(a, b))) return 'Das Magmakraftwerk muss in der Lava stehen.';
    if (typ === 'lavaschmelze' && ![[0, 0], ...RICHTUNGEN].some(([a, b]) => drin(x + a, y + b) && this.gesperrt(x + a, y + b))) return 'Die Lavaschmelze muss an der Lava stehen.';
    if (typ === 'bohrer' && this.anzahl('bohrer') >= this.w.schaechte) return this.w.schaechte === 1 ? 'Noch darfst du nur einen Kernbohrer bauen.' : `Mehr als ${this.w.schaechte} Kernbohrer darfst du noch nicht bauen.`;
    const fehlend = this.fehlendes(this.kosten(typ));
    return fehlend && `${fehlend.replace(PLANETEN[this.id].waren.barren, 'Barren')}.`;
  }

  kannBauen(typ: Typ, x: number, y: number): boolean { return this.hindernis(typ, x, y) === null; }

  baue(typ: Typ, x: number, y: number, richtung: Richtung = 1): Gebaeude | null {
    if (!this.kannBauen(typ, x, y)) return null;
    this.zahle(this.kosten(typ));
    if (typ === 'wind') this.windGebaut = true;
    return this.setze(typ, x, y, richtung);
  }

  /** Stellt ein Gebäude ohne Prüfung und ohne Kosten auf (Kapsel, Laden). */
  setze(typ: Typ, x: number, y: number, richtung: Richtung = 1): Gebaeude {
    x = um(x);
    const g: Gebaeude = { typ, x, y, richtung, waren: [], eingang: {}, ausgang: [], fortschritt: 0, arbeitet: false, uhr: 0, naechstesBand: 0 };
    if (bautTeile(typ)) g.wahl = 'zahnrad';
    if (typ === 'filter') g.wahl = 'barren';
    if (typ === 'station') { g.wahl = 'barren'; g.rolle = 'ein'; }
    if (typ === 'tunnel') g.rolle = this.tunnelRolle(x, y, richtung);
    if (typ === 'bohrer') g.schacht = this.freierSchacht();
    for (const [a, b] of felder(typ, x, y)) this.belegt.set(feld(a, b), g);
    this.gebaeude.push(g);
    this.netzeAlt = true;
    return g;
  }

  /** Der tiefste Schacht ohne Bohrer, sonst ein neuer. */
  private freierSchacht(): number {
    const benutzt = new Set(this.gebaeude.map((g) => g.schacht));
    let bester = -1;
    this.schaechte.forEach((t, i) => { if (!benutzt.has(i) && (bester < 0 || t > this.schaechte[bester])) bester = i; });
    return bester >= 0 ? bester : this.schaechte.push(0) - 1;
  }

  /** Reißt ab und gibt die Kosten voll zurück. Waren darin gehen verloren. */
  reisseAb(g: Gebaeude): boolean {
    const i = this.gebaeude.indexOf(g);
    if (g.typ === 'kapsel' || i < 0) return false;
    this.gebaeude.splice(i, 1);
    this.netzeAlt = true;
    for (const [a, b] of felder(g.typ, g.x, g.y)) this.belegt.delete(feld(a, b));
    const k = this.kosten(g.typ);
    this.lager.barren += k.barren;
    this.lager.stoff += k.stoff;
    if (g.typ === 'rampe') for (const [w, n] of Object.entries(g.eingang)) this.lager[w as Posten] += n;
    return true;
  }

  /** Stellt um, was eine Maschine tut. Zutaten, die sie nicht mehr braucht, gehen ins Lager. */
  stelleUm(g: Gebaeude, wahl: Zutat | undefined, rolle = g.rolle): void {
    g.wahl = wahl;
    g.rolle = rolle;
    if (!bautTeile(g.typ)) return;
    for (const [w, n] of Object.entries(g.eingang) as [Ware, number][])
      if (!rezept(wahl as TeilId, this.id).some(([z]) => z === w)) { if (istPosten(w)) this.lager[w] += n; delete g.eingang[w]; }
  }

  // ---------- Bänder und Tunnel ----------
  vor(band: Gebaeude): Gebaeude | undefined {
    const [dx, dy] = RICHTUNGEN[band.richtung];
    return this.bei(band.x + dx, band.y + dy);
  }

  /** Seiten, von denen ein Band beliefert wird. Ohne Zulauf die Rückseite. */
  zulauf(band: Gebaeude): Richtung[] {
    const seiten = ([0, 1, 2, 3] as Richtung[]).filter((s) => {
      const n = this.bei(band.x + RICHTUNGEN[s][0], band.y + RICHTUNGEN[s][1]);
      return s !== band.richtung && (n?.typ === 'band' || (n?.typ === 'tunnel' && n.rolle === 'aus')) && this.vor(n) === band;
    });
    return seiten.length ? seiten : [((band.richtung + 2) % 4) as Richtung];
  }

  /** Der Ausgang zu einem Tunneleingang und sein Abstand. */
  tunnelZiel(g: Gebaeude): { ziel: Gebaeude; weite: number } | null {
    const [dx, dy] = RICHTUNGEN[g.richtung];
    for (let i = 1; i <= TUNNEL_WEITE + 1; i++) {
      const n = this.bei(g.x + dx * i, g.y + dy * i);
      if (n?.typ === 'tunnel' && n.richtung === g.richtung) return n.rolle === 'aus' ? { ziel: n, weite: i } : null;
    }
    return null;
  }

  /** Hinter einem offenen Eingang entsteht ein Ausgang, sonst ein neuer Eingang. */
  tunnelRolle(x: number, y: number, richtung: Richtung): Rolle {
    const [dx, dy] = RICHTUNGEN[richtung];
    for (let i = 1; i <= TUNNEL_WEITE + 1; i++) {
      const n = this.bei(x - dx * i, y - dy * i);
      if (n?.typ === 'tunnel' && n.richtung === richtung) return n.rolle === 'ein' && !this.tunnelZiel(n) ? 'aus' : 'ein';
    }
    return 'ein';
  }

  // ---------- Ablauf ----------
  schritt(dt: number): void {
    const vorher = this.zeit, sekunde = Math.floor(vorher);
    this.zeit += dt;
    this.pruefeMeteor(vorher);
    this.pruefeAuftraege(vorher);
    if (Math.floor(this.zeit) !== sekunde) this.minute[Math.floor(this.zeit) % 60] = 0;
    this.rechneStrom(dt);
    this.statistik.schritt(dt, this.strom.angebot, this.strom.bedarf);
    this.pruefeNacht();
    let labore = 0;
    this.siedler = this.gebaeude.reduce((n, g) => n + (g.typ === 'kuppel' ? g.menge ?? 0 : 0), 0);
    for (const g of this.gebaeude) {
      const tempo = this.tempoVon(g), d = dt * tempo;
      switch (g.typ) {
        case 'band': case 'tunnel': this.schrittBand(g, dt); break;
        case 'mine': case 'grossmine': case 'pumpe': case 'lavapumpe': case 'sandpumpe': case 'solepumpe': case 'moorpumpe': case 'kluftbagger': case 'quecksilberpumpe': case 'nanopumpe': this.schrittMine(g, d); break;
        case 'schmelze': case 'grossschmelze': case 'lavaschmelze': case 'sonnenofen': case 'elektrolyse': case 'brutkammer': case 'prismenschmelze': case 'lichtbogen': case 'replikator': this.schrittSchmelze(g, d); break;
        case 'montage': case 'rohrfabrik': this.schrittMontage(g, d); break;
        case 'teilewerk': case 'schmiede': this.schrittTeilewerk(g, d); break;
        case 'labor': g.arbeitet = !!this.forscht; if (g.arbeitet) labore += d * this.w.labor; break;
        case 'bohrer': this.schrittBohrer(g, d); break;
        case 'station': this.schrittStation(g, d); break;
        case 'frachter': this.schrittFrachter(g, dt); break;
        case 'filter': this.schrittFilter(g); break;
        case 'katapult': this.schrittKatapult(g, d); break;
        case 'akku': g.arbeitet = (g.ladung ?? 0) > 0; break;
        case 'mast': case 'umspannwerk': case 'grossmast': g.arbeitet = this.netzVon(g)!.angebot > 0; break;
        case 'taktgeber': g.arbeitet = !!this.amTakt.get(g)?.some((n) => n.arbeitet); break;
        case 'laterne': g.arbeitet = true; break;
        case 'kuppel': this.schrittKuppel(g, dt); break;
      }
      if (g.arbeitet) g.uhr += ERZEUGER.has(g.typ) ? dt : d;
      if (g.ausgang.length && g.typ !== 'filter' && !(g.typ === 'station' && g.rolle === 'ein')) this.legeAb(g);
    }
    if (labore) this.schrittForschung(labore);
  }

  /** Tempo einer Maschine aus Strom, Überladung und der endlosen Forschung „Tempo“. */
  tempoVon(g: Gebaeude): number {
    const takt = this.takt(g);
    if (g.typ === 'sonnenofen') return this.lichtBei(g.x) * this.sonneImSturm * this.w.alle * this.fleiss * takt;
    if (this.w.schmelzeOhneStrom && SCHMELZEN.has(g.typ)) return this.schub(g) * this.w.alle * this.fleiss * takt;
    const a = this.netzVon(g)?.anteil ?? 0;
    return (g.typ === 'bohrer' ? a : TEMPO.ohneStrom + (1 - TEMPO.ohneStrom) * a) * this.schub(g) * this.w.alle * this.fleiss * takt;
  }
  /** Faktor durch die Taktgeber neben dieser Maschine. Ohne vollen Strom wirken sie schwächer. */
  takt(g: Gebaeude): number {
    if (this.netzeAlt) this.bildeNetze();
    const t = TAKTBAR.has(g.typ) && this.amTakt.get(g);
    return t ? 1 + TAKT_PLUS * t.map((n) => this.netzVon(n)?.anteil ?? 0).sort((a, b) => b - a).slice(0, TAKT_MAX).reduce((a, b) => a + b, 0) : 1;
  }
  /** Faktor des Unwetters auf Sonne, Wind oder Erdwärme, gleitend mit seiner Stärke. */
  private wetterFaktor(was: 'sonne' | 'wind' | 'geo'): number { return 1 + ((WETTER[this.id]?.[was] ?? (was === 'geo' ? 1 : this.w.sturm[was])) - 1) * this.sturm; }
  private get sonneImSturm(): number { return this.wetterFaktor('sonne'); }
  private schub(g: Gebaeude): number {
    const { angebot, bedarf } = this.netzVon(g) ?? { angebot: 0, bedarf: 0 };
    return (this.w.ueberladung && bedarf > 0 && angebot > bedarf ? 1 + Math.min(0.5, (angebot / bedarf - 1) / 2) : 1) * (1 + this.w.resonanz * this.resonanz);
  }

  // ---------- Stromnetze ----------
  /** Muss im Umkreis eines Masts stehen, um Strom zu liefern, zu speichern oder zu bekommen. */
  brauchtNetz(typ: Typ): boolean { return ERZEUGER.has(typ) || typ === 'akku' || GEBAEUDE[typ].bedarf * this.w.bedarf(typ) > 0; }
  netzVon(g: Gebaeude): Netz | undefined {
    if (this.netzeAlt) this.bildeNetze();
    return this.amNetz.get(g);
  }
  /** Alles, was Strom bräuchte oder liefern könnte, aber außerhalb aller Masten steht. Vor dem ersten Kraftwerk zählt nichts. */
  get ohneNetz(): Gebaeude[] {
    return this.gebaeude.some((g) => ERZEUGER.has(g.typ)) ? this.gebaeude.filter((g) => this.brauchtNetz(g.typ) && !this.netzVon(g)) : [];
  }
  /** Umkreis dieses Masts in Feldern. */
  weiteVon(m: { typ?: Typ }): number { return m.typ === 'grossmast' ? Math.max(GROSSMAST_WEITE, this.mastWeite) : this.mastWeite * (m.typ === 'umspannwerk' ? 2 : 1); }
  private imUmkreis(m: { x: number; y: number; typ?: Typ }, g: Gebaeude): boolean {
    return felder(g.typ, g.x, g.y).some(([a, b]) => weite(a, b, m.x + mitte(m), m.y + mitte(m)) <= this.weiteVon(m));
  }
  /** Zwei Masten teilen sich ihren Strom, sobald sich ihre Kreise berühren. */
  verbunden(a: { x: number; y: number; typ?: Typ }, b: { x: number; y: number; typ?: Typ }): boolean { return weite(a.x + mitte(a), a.y + mitte(a), b.x + mitte(b), b.y + mitte(b)) <= this.weiteVon(a) + this.weiteVon(b) + 1; }

  private bildeNetze(): void {
    this.netzeAlt = false;
    this.netze = [];
    this.amNetz.clear();
    this.amTakt.clear();
    const merke = (a: Gebaeude, b: Gebaeude) => { const l = this.amTakt.get(a); if (l) l.push(b); else this.amTakt.set(a, [b]); };
    for (const t of this.gebaeude) if (t.typ === 'taktgeber') for (const n of new Set(RICHTUNGEN.map(([a, b]) => this.bei(t.x + a, t.y + b)))) if (n && TAKTBAR.has(n.typ)) { merke(t, n); merke(n, t); }
    const masten = this.gebaeude.filter(istMast);
    for (const erster of masten) {
      if (this.amNetz.has(erster)) continue;
      const netz: Netz = { masten: [erster], angebot: 0, bedarf: 0, anteil: 0 };
      this.amNetz.set(erster, netz);
      for (const a of netz.masten) for (const b of masten) if (!this.amNetz.has(b) && this.verbunden(a, b)) { netz.masten.push(b); this.amNetz.set(b, netz); }
      this.netze.push(netz);
    }
    for (const g of this.gebaeude) {
      const m = !istMast(g) && masten.find((k) => this.imUmkreis(k, g));
      if (m) this.amNetz.set(g, this.amNetz.get(m)!);
    }
  }

  /** Stellt kostenlos so viele Masten auf, dass alles in einem Netz hängt. Für Spielstände aus der Zeit ohne Masten. */
  versorge(): void {
    const frei: [number, number, number][] = [];
    // Nur rund um die Fabrik suchen, nicht auf dem ganzen Planeten.
    const xs = this.gebaeude.map((g) => dX(g.x, MITTE_X) + MITTE_X), ys = this.gebaeude.map((g) => g.y), rand = this.mastWeite < 20 ? 8 : 2;
    for (let y = Math.max(NORD, Math.min(...ys) - rand); y < Math.min(SUED, Math.max(...ys) + rand); y++) for (let x = Math.min(...xs) - rand; x < Math.max(...xs) + rand; x++) {
      if (this.bei(x, y) || this.gesperrt(x, y) || this.berg(x, y)) continue;
      // Lieber nicht auf Erz und nicht mitten in die Fabrik.
      const eng = RICHTUNGEN.filter(([a, b]) => this.bei(x + a, y + b)).length;
      frei.push([x, y, (this.karte.erz(x, y) ? 0.5 : 0) + eng * 0.1]);
    }
    const abstand = (x: number, y: number, g: Gebaeude) => weite(g.x, g.y, x, y);
    for (let offen = this.ohneNetz; offen.length; offen = offen.filter((g) => !this.netzVon(g))) {
      const masten = this.gebaeude.filter(istMast), ziel = offen[0];
      let bester: [number, number] | null = null, wert = 0;
      for (const [x, y, stoert] of frei) {
        if (this.bei(x, y) || (masten.length && !masten.some((m) => this.verbunden(m, { x, y })))) continue;
        const n = offen.filter((g) => this.imUmkreis({ x, y }, g)).length;
        if (n && n - stoert > wert) { wert = n - stoert; bester = [x, y]; }
      }
      if (!bester) {
        // Zu weit weg: ein Mast als Zwischenschritt in Richtung des nächsten Gebäudes.
        let weite = Math.min(...masten.map((m) => abstand(m.x, m.y, ziel))) - 0.5;
        for (const [x, y] of frei) {
          if (this.bei(x, y) || !masten.some((m) => this.verbunden(m, { x, y })) || abstand(x, y, ziel) >= weite) continue;
          weite = abstand(x, y, ziel);
          bester = [x, y];
        }
      }
      if (bester) this.setze('mast', ...bester);
      else offen = offen.slice(1);
    }
  }

  private rechneStrom(dt: number): void {
    if (this.netzeAlt) this.bildeNetze();
    for (const n of this.netze) n.angebot = n.bedarf = 0;
    const je: typeof this.strom.je = {}, w = this.w.strom, t = this.anteilTiefe;
    const kraft = this.anzahl('bohrer') && t ? Math.max(w.kraft * t, w.kraftMin) : 0;
    const sonne = this.sonneImSturm, wind = this.wetterFaktor('wind'), geo = this.wetterFaktor('geo'), bohrStrom = this.haerte;
    /** Resonatoren je Stromnetz: Gemeinsam schwingen sie stärker. */
    const chor = new Map<Netz, number>();
    if (this.id === 'kristall') for (const g of this.gebaeude) { const n = g.typ === 'resonator' && this.amNetz.get(g); if (n) chor.set(n, (chor.get(n) ?? 0) + 1); }
    let ohne = 0;
    for (const g of this.gebaeude) {
      const netz = this.amNetz.get(g);
      let p = 0;
      if (!netz && ERZEUGER.has(g.typ)) p = 0;
      else if (g.typ === 'wind') p = w.wind * (this.lichtBei(g.x) < 0.5 ? w.nachtwind : 1) * wind;
      else if (g.typ === 'solar') p = w.solar * Math.max(this.lichtBei(g.x) * sonne, w.solarNacht);
      else if (g.typ === 'turm') p = w.turm * Math.max(this.lichtBei(g.x) * sonne, w.turmNacht);
      else if (g.typ === 'osmose') p = this.verbrenne(g, 'eis', TEMPO.zelle, dt) ? w.osmose : 0;
      else if (g.typ === 'solarteich') p = w.solarteich;
      else if (g.typ === 'geo') p = w.geo * (1 - this.w.geoVerlust * t) * geo;
      else if (g.typ === 'kraft') p = kraft;
      else if (g.typ === 'zelle') p = this.verbrenne(g, 'eis', TEMPO.zelle, dt) ? w.zelle : 0;
      else if (g.typ === 'methan') p = this.verbrenne(g, 'roh', TEMPO.methan, dt) ? w.methan : 0;
      else if (g.typ === 'fusion') p = this.verbrenne(g, 'eis', TEMPO.fusion, dt) ? w.fusion : 0;
      else if (g.typ === 'magma') p = w.magma;
      else if (g.typ === 'bio') p = this.verbrenne(g, 'eis', TEMPO.zelle, dt) ? w.bio * (this.lichtBei(g.x) < 0.5 ? 2 : 1) : 0;
      else if (g.typ === 'plasma') p = this.verbrenne(g, 'eis', TEMPO.zelle, dt) ? w.plasma : 0;
      else if (g.typ === 'resonator') p = w.resonator * (1 + 0.1 * Math.min(10, (chor.get(netz!) ?? 1) - 1));
      else if (g.typ === 'blitz') p = w.blitz * (1 + 4 * this.sturm);
      else if (g.typ === 'pilzfarm') p = w.pilzfarm * (this.lichtBei(g.x) < 0.5 ? 1 : 0.25);
      else if (g.typ === 'prismenturm') p = w.prismenturm * Math.max(this.lichtBei(g.x), 0.4);
      else if (g.typ === 'sturmturbine') p = w.sturmturbine * (1 + 2 * this.sturm);
      else if (g.typ === 'nullpunkt') p = w.nullpunkt;
      else if (g.typ === 'empfaenger') p = w.empfaenger * this.anderer.huelle;
      else if (g.typ === 'antimaterie') p = this.verbrenne(g, 'kern', TEMPO.antimaterie, dt) ? w.antimaterie : 0;
      else if (g.arbeitet) {
        const mw = (g.typ === 'bohrer' ? SCHICHTEN[schichtBei(this.schaechte[g.schacht!])].mw * bohrStrom : GEBAEUDE[g.typ].bedarf) * this.w.bedarf(g.typ);
        if (netz) netz.bedarf += mw;
        else ohne += mw;
      }
      if (ERZEUGER.has(g.typ)) {
        g.arbeitet = p > 0;
        je[g.typ] = (je[g.typ] ?? 0) + p;
        if (netz) netz.angebot += p;
      }
    }
    // Strom ohne eigenes Gebäude nimmt das Netz an der Landekapsel auf, sonst das älteste.
    const haupt = this.amNetz.get(this.gebaeude[0]) ?? this.netze[0];
    if (haupt && w.waermerohr && this.fertigeSchaechte) haupt.angebot += je.waermerohr = w.waermerohr * this.fertigeSchaechte;
    const uebrig = this.netze.reduce((n, z) => n + Math.max(0, z.angebot - z.bedarf), 0);
    this.ueberschuss += (uebrig - this.ueberschuss) * Math.min(1, dt / TAG_SEKUNDEN);
    if (haupt && this.w.funkstrom && this.anderer.funk > 0) haupt.angebot += je.funk = this.anderer.funk;
    let angebot = 0, bedarf = ohne, gedeckt = 0, bester = 0;
    for (const n of this.netze) {
      n.anteil = this.speichere(n, dt);
      angebot += n.angebot;
      bedarf += n.bedarf;
      gedeckt += n.bedarf * n.anteil;
      bester = Math.max(bester, n.anteil);
    }
    this.strom = { angebot, bedarf, anteil: bedarf > 0 ? gedeckt / bedarf : bester, je };
  }

  /** Die Akkus eines Netzes nehmen auf, was übrig ist, und füllen auf, was fehlt. Liefert den gedeckten Anteil des Bedarfs. */
  private speichere({ angebot, bedarf, masten }: Netz, dt: number): number {
    const akkus = this.gebaeude.filter((g) => g.typ === 'akku' && this.amNetz.get(g)?.masten === masten);
    const vorher = akkus.reduce((n, g) => n + Math.min(g.ladung ?? 0, this.w.akku), 0);
    const hilfe = angebot < bedarf ? Math.min(vorher, (bedarf - angebot) * dt) : 0;
    const ladung = Math.min(akkus.length * this.w.akku, vorher - hilfe + Math.max(0, angebot - bedarf) * dt);
    for (const g of akkus) g.ladung = ladung / akkus.length;
    return bedarf > 0 ? Math.min(1, (angebot + hilfe / dt) / bedarf) : Math.min(1, angebot + ladung);
  }

  /** Strom in allen Akkus zusammen, in MW-Sekunden. Beim Setzen verteilt er sich gleichmäßig. */
  get ladung(): number { return this.gebaeude.reduce((n, g) => n + (g.ladung ?? 0), 0); }
  set ladung(n: number) {
    const akkus = this.gebaeude.filter((g) => g.typ === 'akku');
    for (const g of akkus) g.ladung = Math.min(this.w.akku, n / akkus.length);
  }
  /** Größte Ladung aller Akkus zusammen. */
  get ladungMax(): number { return this.anzahl('akku') * this.w.akku; }

  private pruefeNacht(): void {
    if (this.licht > 0) {
      if (this.nacht) this.nachtGeschafft = true;
      this.nacht = null;
    } else if (this.nacht === null) this.nacht = this.strom.bedarf > 0 && this.strom.anteil > 0.995;
    else if (!(this.strom.bedarf > 0) || this.strom.anteil < 0.995) this.nacht = false;
  }

  private schrittForschung(sekunden: number): void {
    const wo = this.forscht && finde(this.id, this.forscht.key);
    if (!wo) { this.forscht = null; return; }
    this.forscht!.t += sekunden / (minuten(wo.r) * 60);
    if (this.forscht!.t < 1) return;
    this.forschung[wo.f.key] = (this.forschung[wo.f.key] ?? 0) + 1;
    this.forscht = null;
    this.neu = true;
    this.neueWerte();
  }

  private verbrenne(g: Gebaeude, ware: Ware, sekunden: number, dt: number): boolean {
    if (g.fortschritt <= 0) {
      if (!g.eingang[ware]) return false;
      g.eingang[ware]!--;
      this.statistik.verbrauche(ware);
      g.fortschritt = 1;
    }
    g.fortschritt -= dt / sekunden;
    return true;
  }

  private schrittBand(g: Gebaeude, dt: number): void {
    if (!g.waren.length) return;
    // Im Tunnel liegen alle Waren im Eingang und laufen bis zum Ausgang durch.
    const unten = g.typ === 'tunnel' && g.rolle === 'ein' ? this.tunnelZiel(g) : null;
    const offen = g.typ === 'band' || g.rolle === 'aus' || !!unten, ende = unten?.weite ?? 1, weg = dt * TEMPO.band * this.w.band * (g.typ === 'band' ? 1 - (1 - this.w.sturm.band) * this.sturm : 1);
    // Erst die vorderste Ware bewegen und übergeben, dann rücken die anderen nach.
    let grenze = Infinity;
    const erste = g.waren[0];
    if (erste.pos + weg >= ende) {
      const ziel = unten?.ziel ?? (offen ? this.vor(g) : undefined);
      const rest = erste.pos + weg - ende, von = ((g.richtung + 2) % 4) as Richtung;
      if (ziel && (unten ? this.legeAuf(ziel, erste.ware, von, rest) : this.nimm(ziel, erste.ware, von, rest))) g.waren.shift();
      else grenze = ende;
    }
    for (const w of g.waren) {
      w.pos = Math.max(w.pos, Math.min(w.pos + weg, grenze));
      grenze = w.pos - TEMPO.bandAbstand;
    }
  }

  private legeAuf(band: Gebaeude, ware: Ware, von: Richtung, pos: number): boolean {
    if (von === band.richtung) return false;
    const letzte = band.waren[band.waren.length - 1];
    if (letzte && letzte.pos < TEMPO.bandAbstand) return false;
    band.waren.push({ ware, von, pos: Math.max(0, Math.min(pos, 1, letzte ? letzte.pos - TEMPO.bandAbstand : 1)) });
    return true;
  }

  /** So viel nimmt eine Maschine von einer Ware an. */
  private eingangMax(ziel: Gebaeude, ware: Ware): number {
    if (ziel.typ === 'katapult') return ware === this.anderer.bedarf ? 20 : 0;
    if (bautTeile(ziel.typ)) return (ziel.typ === 'schmiede' ? 5 : 2) * (rezept(ziel.wahl as TeilId, this.id).find(([w]) => w === ware)?.[1] ?? 0);
    if (ziel.typ === 'frachter') return ware === 'barren' || ware === 'stoff' || ware in TEILE ? this.w.fracht : 0;
    if (ziel.typ === 'rampe') return this.flugLadung[ware] ?? 0;
    if (ziel.typ === 'bohrer') return ware === 'rohr' ? this.w.rohrVorrat : 0;
    return EINGANG_MAX[ziel.typ]?.[ware] ?? 0;
  }

  /** Versucht, eine Ware an ein Gebäude zu übergeben. */
  private nimm(ziel: Gebaeude, ware: Ware, von: Richtung, pos = 0): boolean {
    switch (ziel.typ) {
      case 'band': return this.legeAuf(ziel, ware, von, pos);
      case 'tunnel': return ziel.rolle === 'ein' && this.legeAuf(ziel, ware, von, pos);
      case 'kapsel':
        if (!istPosten(ware)) return false;
        this.lager[ware]++;
        if (ware === 'barren' || ware === 'stoff') this.geliefert[ware]++;
        if (ware === 'barren') this.minute[Math.floor(this.zeit) % 60]++;
        return true;
      case 'verteiler': case 'filter':
        if (ziel.ausgang.length >= 2) return false;
        ziel.ausgang.push(ware);
        return true;
      case 'puffer':
        if (ziel.ausgang.length >= PUFFER_MAX) return false;
        ziel.ausgang.push(ware);
        return true;
      case 'station':
        if (ziel.rolle !== 'ein' || ziel.ausgang.length >= STATION_MAX || !this.gebaeude.some((g) => g.typ === 'station' && g.rolle === 'aus' && g.wahl === ware)) return false;
        ziel.ausgang.push(ware);
        return true;
    }
    if ((ziel.eingang[ware] ?? 0) >= this.eingangMax(ziel, ware)) return false;
    ziel.eingang[ware] = (ziel.eingang[ware] ?? 0) + 1;
    return true;
  }

  /** Legt Fertiges reihum auf angrenzende Bänder, die nicht in die Maschine führen. */
  private legeAb(g: Gebaeude): void {
    const n = GEBAEUDE[g.typ].groesse;
    const plaetze: [number, number, Richtung][] = [];
    for (let i = 0; i < n; i++) plaetze.push([g.x + i, g.y - 1, 2], [g.x + n, g.y + i, 3], [g.x + i, g.y + n, 0], [g.x - 1, g.y + i, 1]);
    for (let k = 0; k < plaetze.length; k++) {
      const j = (g.naechstesBand + k) % plaetze.length;
      const [x, y, von] = plaetze[j];
      const band = this.bei(x, y);
      if (!band || !(band.typ === 'band' || (band.typ === 'tunnel' && band.rolle === 'ein')) || this.vor(band) === g || !this.legeAuf(band, g.ausgang[0], von, 0)) continue;
      g.ausgang.shift();
      g.naechstesBand = j + 1;
      return;
    }
  }

  private schrittFilter(g: Gebaeude): void {
    const ware = g.ausgang[0];
    if (!ware) return;
    const seiten = ware === g.wahl ? [g.richtung] : [(g.richtung + 1 + 2 * (g.naechstesBand % 2)) % 4, (g.richtung + 3 + 2 * (g.naechstesBand % 2)) % 4];
    for (const s of seiten as Richtung[]) {
      const ziel = this.bei(g.x + RICHTUNGEN[s][0], g.y + RICHTUNGEN[s][1]);
      if (!ziel || !this.nimm(ziel, ware, ((s + 2) % 4) as Richtung)) continue;
      g.ausgang.shift();
      g.naechstesBand++;
      return;
    }
  }

  private schrittMine(g: Gebaeude, dt: number): void {
    const pumpe = PUMPEN.has(g.typ);
    const e = pumpe ? undefined : (this.sorte(g.typ, g.x, g.y) ?? (g.typ === 'grossmine' ? 'erz' : undefined));
    g.arbeitet = (pumpe || !!e) && g.ausgang.length < AUSGANG_MAX;
    if (!g.arbeitet) return;
    g.fortschritt += pumpe ? (dt * this.w.mine.erz) / TEMPO.pumpe : (dt * this.w.mine[e!] * (g.typ === 'grossmine' ? 6 : 1) * (this.karte.reich(g.x, g.y) ? 2 : 1)) / TEMPO.mine;
    if (g.fortschritt < 1) return;
    g.fortschritt = Math.min(0.99, g.fortschritt - 1);
    const ware = g.typ === 'pumpe' || g.typ === 'solepumpe' || e === 'eigen' ? 'eis' : pumpe ? 'erz' : e!;
    g.ausgang.push(ware);
    this.statistik.erzeuge(ware);
  }

  private schrittSchmelze(g: Gebaeude, dt: number): void {
    if (!g.laeuft && g.ausgang.length < AUSGANG_MAX) {
      const ware = (['erz', 'roh'] as const).find((w) => g.eingang[w]);
      if (ware) { g.eingang[ware]!--; g.laeuft = ware; this.statistik.verbrauche(ware); }
    }
    g.arbeitet = !!g.laeuft;
    const mal = this.w.schmelze * (SCHMELZTEMPO[g.typ] ?? 1);
    if (!g.laeuft || (g.fortschritt += (dt * mal) / TEMPO.schmelze) < 1) return;
    this.fertig(g, g.laeuft === 'erz' ? 'barren' : 'stoff', g.laeuft === 'roh' ? this.w.stoffJeRoh + (g.typ === 'brutkammer' ? 1 : 0) : AUSBEUTE[g.typ] ?? 1);
  }

  private schrittMontage(g: Gebaeude, dt: number): void {
    if (!g.laeuft && g.ausgang.length < AUSGANG_MAX && (g.eingang.stoff ?? 0) >= this.w.rohrStoff && g.eingang.barren) {
      g.eingang.stoff! -= this.w.rohrStoff;
      g.eingang.barren--;
      this.statistik.verbrauche('stoff', this.w.rohrStoff);
      this.statistik.verbrauche('barren');
      g.laeuft = 'rohr';
    }
    g.arbeitet = !!g.laeuft;
    if (g.laeuft && (g.fortschritt += (dt * this.w.montage * (g.typ === 'rohrfabrik' ? 6 : 1)) / TEMPO.montage) >= 1) this.fertig(g, 'rohr');
  }

  private fertig(g: Gebaeude, ware: 'barren' | 'stoff' | 'rohr', menge = 1): void {
    g.fortschritt = 0;
    g.laeuft = undefined;
    for (let i = 0; i < menge; i++) g.ausgang.push(ware);
    this.gebaut[ware] += menge;
    this.statistik.erzeuge(ware, menge);
  }

  /** Zutaten, die dem Teilewerk für das nächste Stück fehlen. */
  private teilFehlt(g: Gebaeude): Zutat[] {
    return rezept(g.wahl as TeilId, this.id)
      .filter(([w, n]) => (ausLager(w) ? this.lager[w] : (g.eingang[w] ?? 0)) < n).map(([w]) => w);
  }

  private schrittTeilewerk(g: Gebaeude, dt: number): void {
    if (!g.laeuft && g.ausgang.length < AUSGANG_MAX && this.teilFrei(g.wahl as TeilId) && !this.teilFehlt(g).length) {
      for (const [w, n] of rezept(g.wahl as TeilId, this.id)) {
        if (ausLager(w)) this.lager[w] -= n;
        else { g.eingang[w]! -= n; this.statistik.verbrauche(w, n); }
      }
      g.laeuft = g.wahl as TeilId;
    }
    g.arbeitet = !!g.laeuft;
    if (!g.laeuft || (g.fortschritt += (dt * this.w.teilewerk * (g.typ === 'schmiede' ? 5 : 1)) / TEILE[g.laeuft as TeilId].sekunden) < 1) return;
    g.ausgang.push(g.laeuft);
    this.statistik.erzeuge(g.laeuft);
    g.fortschritt = 0;
    g.laeuft = undefined;
  }

  /** Nimmt sich das gesuchte Teil vom Band oder aus dem Lager und schießt es zur Sonne. */
  private schrittKatapult(g: Gebaeude, dt: number): void {
    const teil = this.anderer.bedarf;
    // Der nächste Abschnitt braucht andere Teile: Was noch im Katapult liegt, kommt ins Lager.
    for (const [w, n] of Object.entries(g.eingang) as [Ware, number][]) if (w !== teil) { if (istPosten(w)) this.lager[w] += n; delete g.eingang[w]; }
    if (!g.laeuft && teil && (g.eingang[teil] || this.lager[teil] > 0)) {
      if (g.eingang[teil]) g.eingang[teil]!--; else this.lager[teil]--;
      g.laeuft = teil;
      this.statistik.verbrauche(teil);
    }
    g.arbeitet = !!g.laeuft;
    if (!g.laeuft || (g.fortschritt += (dt * this.w.katapult) / TEMPO.katapult) < 1) return;
    g.fortschritt = 0;
    // Wurde der Abschnitt inzwischen fertig, bleibt das Teil hier.
    if (g.laeuft === teil) { this.geschossen++; g.schuesse = (g.schuesse ?? 0) + 1; } else if (istPosten(g.laeuft)) this.lager[g.laeuft]++;
    g.laeuft = undefined;
  }

  private schrittBohrer(g: Gebaeude, dt: number): void {
    const i = g.schacht!, da = this.schaechte[i], amKern = da >= ROHRE;
    if (!g.laeuft && g.eingang.rohr) {
      g.menge = Math.min(this.w.rohreAufEinmal, g.eingang.rohr, amKern ? 2 : ROHRE - da);
      g.eingang.rohr -= g.menge;
      this.statistik.verbrauche('rohr', g.menge);
      g.laeuft = 'rohr';
    }
    g.arbeitet = !!g.laeuft;
    if (!g.laeuft || (g.fortschritt += (dt * this.w.bohrer) / (SCHICHTEN[schichtBei(da)].sekunden * this.haerte)) < 1) return;
    const menge = g.menge ?? 1;
    g.fortschritt = 0;
    g.laeuft = undefined;
    if (amKern) { this.lager[istProbe(g.wahl ?? '') ? (g.wahl as Probe) : 'probe3'] += menge * this.w.proben; return; }
    const schicht = schichtBei(da);
    if (schicht) this.lager[PROBEN_IDS[schicht - 1]] += menge * this.w.proben;
    this.schaechte[i] = da + menge;
    if (this.schaechte[i] >= ROHRE) this.kernZeit ??= this.zeit;
  }

  private schrittStation(g: Gebaeude, dt: number): void {
    g.arbeitet = !!g.flug;
    if (g.flug) {
      const fl = g.flug;
      fl.t += dt;
      if (!fl.da && fl.t >= fl.dauer / 2) {
        fl.da = true;
        const ziel = this.bei(fl.x, fl.y);
        const lager = ziel?.typ === 'station' && ziel.rolle === 'aus' && ziel.wahl === fl.ware ? ziel : g;
        for (; fl.menge > 0; fl.menge--) lager.ausgang.push(fl.ware);
      }
      if (fl.t >= fl.dauer) g.flug = undefined;
      return;
    }
    if (g.rolle !== 'ein' || !g.ausgang.length) return;
    const ziele = this.gebaeude.filter((z) => z.typ === 'station' && z.rolle === 'aus');
    for (let k = 0; k < ziele.length; k++) {
      const z = ziele[(g.naechstesBand + k) % ziele.length], ware = z.wahl as Ware;
      const unterwegs = this.gebaeude.reduce((n, a) => n + (a.flug && !a.flug.da && a.flug.x === z.x && a.flug.y === z.y ? a.flug.menge : 0), 0);
      const menge = Math.min(10, g.ausgang.filter((w) => w === ware).length, STATION_MAX - z.ausgang.length - unterwegs);
      if (menge <= 0) continue;
      for (let i = 0; i < menge; i++) g.ausgang.splice(g.ausgang.indexOf(ware), 1);
      g.flug = { x: z.x, y: z.y, ware, menge, t: 0, dauer: (2 * weite(z.x, z.y, g.x, g.y)) / TEMPO.drohne + 1, da: false };
      g.naechstesBand = (g.naechstesBand + k + 1) % ziele.length;
      return;
    }
  }

  /** Wohin dieser Raumfrachter fliegt. */
  frachtZiel(g: Gebaeude): string | undefined { return this.anderer.orte.includes(g.ziel ?? '') ? g.ziel : this.anderer.orte[0]; }

  // ---------- Startrampe ----------
  /** Ladung für einen Flug. Hinter dem Sternentor wird sie größer. */
  get flugLadung(): Partial<Record<Ware, number>> { return Object.fromEntries(Object.entries(FLUG).map(([w, n]) => [w, n * this.system])); }
  startbereit(g: Gebaeude): boolean { return g.typ === 'rampe' && Object.entries(this.flugLadung).every(([w, n]) => (g.eingang[w as Ware] ?? 0) >= n); }
  /** Füllt die Rampe aus dem Lager, so weit es reicht. */
  belade(g: Gebaeude): void {
    for (const [w, n] of Object.entries(this.flugLadung) as ['barren' | 'stoff' | 'motor', number][]) {
      const menge = Math.min(this.lager[w], n - (g.eingang[w] ?? 0));
      this.lager[w] -= menge;
      g.eingang[w] = (g.eingang[w] ?? 0) + menge;
    }
  }

  private schrittFrachter(g: Gebaeude, dt: number): void {
    if (g.arbeitet) {
      if ((g.fortschritt += (dt * this.w.frachter) / TEMPO.frachter) >= 1) { g.fortschritt = 0; g.arbeitet = false; }
      return;
    }
    const ziel = this.frachtZiel(g);
    if (!ziel || !Object.values(g.eingang).some((n) => n >= this.w.fracht)) return;
    this.versandt.push({ ziel, ladung: g.eingang });
    g.eingang = {};
    g.fortschritt = 0;
    g.arbeitet = true;
  }

  /** Was die Maschine gerade tut, für die Infotafel. */
  zustand(g: Gebaeude): string {
    const w = PLANETEN[this.id].waren;
    if (this.brauchtNetz(g.typ) && !this.netzVon(g)) {
      if (ERZEUGER.has(g.typ) || g.typ === 'akku') return 'Kein Strommast in Reichweite: Der Strom kommt nirgends an.';
      if (g.arbeitet) return g.typ === 'bohrer' ? 'Steht still: kein Strommast in Reichweite.' : `Kein Strommast in Reichweite: arbeitet mit ${Math.round((this.tempoVon(g) / this.w.alle) * 100)} %.`;
    }
    switch (g.typ) {
      case 'band': return (g.waren[0]?.pos ?? 0) >= 1 ? 'Staut: Das nächste Feld nimmt nichts an.' : 'Läuft.';
      case 'tunnel': return g.rolle === 'aus' ? 'Ausgang.' : this.tunnelZiel(g) ? 'Eingang, verbunden.' : 'Eingang ohne Ausgang: Setz ein zweites Stück in gleicher Richtung.';
      case 'kapsel': return `Im Lager: ${this.lager.barren} Barren, ${this.lager.stoff} ${w.stoff}.`;
      case 'verteiler': return g.ausgang.length >= 2 ? 'Staut: Kein Band nimmt etwas an.' : 'Läuft.';
      case 'filter': return g.ausgang.length >= 2 ? `Staut: ${postenName(g.ausgang[0], this.id)} kommt nicht weiter.` : `Lässt geradeaus nur ${postenName(g.wahl!, this.id)} durch.`;
      case 'puffer': return `${g.ausgang.length} von ${PUFFER_MAX} Waren im Lager.`;
      case 'akku': return `${Math.round(((g.ladung ?? 0) / this.w.akku) * 100)} % voll.`;
      case 'laterne': return this.lichtBei(g.x) > 0.5 ? 'Lädt sich für die Nacht auf.' : 'Leuchtet.';
      case 'kuppel': {
        const n = Math.floor(g.menge ?? 0), alle = `Alle ${Math.floor(this.siedler)} Siedler zusammen: Maschinen ${zahl((this.fleiss - 1) * 100)} % schneller.`;
        return `${n} von ${BEWOHNER} Plätzen bewohnt. ${!g.arbeitet ? `Es fehlt ${w.stoff} im Lager, die Siedler ziehen aus.` : (this.netzVon(g)?.anteil ?? 0) <= 0.5 ? 'Zu wenig Strom, die Siedler ziehen aus.' : alle}`;
      }
      case 'taktgeber': {
        const n = this.amTakt.get(g)?.length ?? 0;
        if (!n) return 'Wartet: Neben ihm steht keine Maschine.';
        return `${n === 1 ? 'Eine Maschine' : `${n} Maschinen`} daneben ${n === 1 ? 'arbeitet' : 'arbeiten'} ${Math.round(TAKT_PLUS * (this.netzVon(g)?.anteil ?? 0) * 100)} % schneller.`;
      }
      case 'mast': case 'umspannwerk': case 'grossmast': {
        const n = this.netzVon(g)!, m = n.masten.length;
        return `${m > 1 ? `Netz aus ${m} Masten` : g.typ === 'umspannwerk' ? 'Ein Netz für sich' : 'Ein Mast für sich'}: ${zahl(n.angebot)} MW erzeugt, ${zahl(n.bedarf)} MW gebraucht.`;
      }
      case 'katapult':
        if (!this.anderer.bedarf) return this.anderer.grund;
        return g.arbeitet ? this.tempoText(g) ?? `Schießt ${postenName(this.anderer.bedarf, this.id)} zur Sonne.` : `Wartet auf ${postenName(this.anderer.bedarf, this.id)}, per Band oder im Lager.`;
      case 'empfaenger': return g.arbeitet ? `Empfängt Strom von ${this.anderer.huelle} Abschnitten der Sternenhülle.` : 'Wartet: Noch ist kein Abschnitt der Sternenhülle fertig.';
      case 'labor': return !this.forscht ? 'Wartet auf eine Forschung. Öffne den Baum mit F.' : this.tempoText(g) ?? 'Forscht mit vollem Tempo.';
      case 'station':
        if (g.rolle === 'aus') return `Empfängt ${postenName(g.wahl!, this.id)}: ${g.ausgang.length} von ${STATION_MAX} da.`;
        if (g.flug) return `Fliegt ${postenName(g.flug.ware, this.id)} aus.`;
        return this.gebaeude.some((z) => z.typ === 'station' && z.rolle === 'aus') ? 'Wartet auf Waren, die eine Station empfangen will.' : 'Wartet: Stell eine zweite Station auf „Empfängt“.';
      case 'frachter': {
        if (g.arbeitet) return 'Ist unterwegs.';
        if (!this.frachtZiel(g)) return 'Wartet: Du bist noch auf keinem anderen Planeten gelandet.';
        const da = (Object.entries(g.eingang) as [Ware, number][]).map(([x, n]) => `${n} ${postenName(x, this.id, n)}`).join(', ');
        return `${da ? `Geladen: ${da}` : 'Wartet auf Ladung'}. Startet bei ${this.w.fracht} Stück einer Ware.`;
      }
      case 'rampe': return this.startbereit(g) ? 'Startbereit. Öffne die Sternenkarte mit M.'
        : `Geladen: ${(Object.entries(this.flugLadung) as [Ware, number][]).map(([x, n]) => `${g.eingang[x] ?? 0} von ${n} ${postenName(x, this.id)}`).join(', ')}.`;
    }
    if (ERZEUGER.has(g.typ)) {
      if (g.arbeitet) {
        if ((g.typ === 'blitz' || g.typ === 'sturmturbine') && this.sturm > 0.5) return 'Gewitter: liefert ein Vielfaches an Strom.';
        return g.typ === 'resonator' ? `Schwingt mit ${this.gebaeude.filter((r) => r !== g && r.typ === 'resonator' && this.netzVon(r) === this.netzVon(g)).length} weiteren Resonatoren.` : 'Liefert Strom.';
      }
      if (g.typ === 'zelle' || g.typ === 'fusion') return 'Wartet auf Wassereis.';
      if (g.typ === 'osmose' || g.typ === 'bio' || g.typ === 'plasma') return `Wartet auf ${w.eis}.`;
      if (g.typ === 'antimaterie') return 'Wartet auf Kernlegierungen.';
      return g.typ === 'methan' ? 'Wartet auf Methaneis.' : g.typ === 'solar' ? 'Wartet auf den Tag.' : 'Wartet auf einen Schacht vom Kernbohrer.';
    }
    if (g.ausgang.length >= AUSGANG_MAX && !g.laeuft) return 'Voll: Kein freies Band daneben.';
    if (g.typ === 'sonnenofen' && this.lichtBei(g.x) < 0.05) return 'Wartet auf den Tag.';
    if (g.arbeitet) return this.tempoText(g) ?? (this.resonanz > 0.5 ? 'Resonanzwelle: arbeitet viel schneller.' : g.typ === 'bohrer' ? this.bohrText(g) : (g.typ === 'mine' || g.typ === 'grossmine') && this.karte.reich(g.x, g.y) ? 'Reiches Vorkommen: fördert doppelt so viel.' : 'Arbeitet mit vollem Tempo.');
    if (g.typ === 'elektrolyse' || g.typ === 'replikator') return `Wartet auf ${w.erz}.`;
    if (SCHMELZEN.has(g.typ)) return `Wartet auf ${w.erz} oder ${w.roh}.`;
    if (g.typ === 'bohrer') return this.schaechte[g.schacht!] >= ROHRE ? 'Am Kern angekommen. Mit weiteren Rohren holt er Proben.' : 'Wartet auf Bohrrohre.';
    if (bautTeile(g.typ)) {
      const t = g.wahl as TeilId;
      return this.teilFrei(t) ? `Wartet auf ${this.teilFehlt(g).map((x) => postenName(x, this.id)).join(' und ')}.` : `${TEILE[t].mehr} gibt es erst ab ${TEILE[t].tiefe} Rohren Tiefe.`;
    }
    const fehlend = [(g.eingang.stoff ?? 0) < this.w.rohrStoff && w.stoff, !g.eingang.barren && 'Barren'].filter(Boolean);
    return `Wartet auf ${fehlend.join(' und ')}.`;
  }

  private bohrText(g: Gebaeude): string {
    const t = this.schaechte[g.schacht!];
    return t >= ROHRE ? `Holt ${postenName(g.wahl ?? 'probe3', this.id)}.` : `Arbeitet mit vollem Tempo. ${t} von ${ROHRE} Rohren.`;
  }
  /** Nur bei Strommangel ein Text. */
  private tempoText(g: Gebaeude): string | null {
    const tempo = this.tempoVon(g) / this.w.alle;
    if (tempo > 1.001) return `Arbeitet mit ${Math.round(tempo * 100)} % Tempo.`;
    if (tempo >= 0.999) return null;
    if (g.typ === 'sonnenofen') return `Zu wenig Sonne: arbeitet mit ${Math.round(tempo * 100)} %.`;
    return tempo < 0.01 ? 'Steht still: kein Strom.' : `Zu wenig Strom: arbeitet mit ${Math.round(tempo * 100)} %.`;
  }
}

export function felder(typ: Typ, x: number, y: number): [number, number][] {
  const n = GEBAEUDE[typ].groesse;
  return n === 1 ? [[x, y]] : Array.from({ length: n * n }, (_, i) => [x + (i % n), y + Math.floor(i / n)]);
}
