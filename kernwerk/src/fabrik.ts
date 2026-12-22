import { GEBAEUDE, PLANETEN, ROHRE, SCHICHTEN, START_BARREN, STROM, TAG_SEKUNDEN, TEMPO } from './daten';
import type { PlanetId, Typ, Ware } from './daten';
import { drin, feld, ladeKarte } from './karte';
import type { Karte } from './karte';

/** 0 oben, 1 rechts, 2 unten, 3 links. */
export type Richtung = 0 | 1 | 2 | 3;
export const RICHTUNGEN = [[0, -1], [1, 0], [0, 1], [-1, 0]] as const;

export interface BandWare { ware: Ware; pos: number; von: Richtung }

export interface Gebaeude {
  typ: Typ;
  x: number;
  y: number;
  richtung: Richtung;
  /** Waren auf dem Band, die vorderste zuerst. */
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
}

const AUSGANG_MAX = 3;
const EINGANG_MAX: Partial<Record<Typ, Partial<Record<Ware, number>>>> = {
  schmelze: { erz: 4, roh: 4 },
  montage: { stoff: 6, barren: 4 },
  zelle: { eis: 5 },
  bohrer: { rohr: 3 },
};
const ERZEUGER: ReadonlySet<Typ> = new Set<Typ>(['wind', 'solar', 'zelle', 'geo', 'kraft']);

export const schichtBei = (tiefe: number): number => {
  const i = SCHICHTEN.findIndex((s) => tiefe < s.bis);
  return i < 0 ? SCHICHTEN.length - 1 : i;
};

export class Fabrik {
  readonly karte: Karte;
  readonly gebaeude: Gebaeude[] = [];
  private readonly belegt = new Map<number, Gebaeude>();
  lager = { barren: START_BARREN, stoff: 0 };
  /** Verbaute Rohre, 0 bis 60. */
  tiefe = 0;
  zeit = 0;
  /** Spielzeit, zu der der Kern erreicht wurde. */
  kernZeit: number | null = null;
  gebaut = { barren: 0, stoff: 0, rohr: 0 };
  geliefert = { barren: 0, stoff: 0 };
  strom = { angebot: 0, bedarf: 0, anteil: 1, je: {} as Partial<Record<Typ, number>> };

  constructor(readonly id: PlanetId) {
    this.karte = ladeKarte(id);
    this.setze('kapsel', ...this.karte.kapsel);
  }

  /** 0 = Mitternacht, 0,5 = Mittag. Das Spiel beginnt am Vormittag. */
  get tageszeit(): number { return (this.zeit / TAG_SEKUNDEN + 0.35) % 1; }
  get licht(): number { return Math.min(1, Math.max(0, (Math.sin((this.tageszeit - 0.25) * Math.PI * 2) + 0.18) / 0.5)); }
  get anteilTiefe(): number { return this.tiefe / ROHRE; }

  /** Halbe Breite der Gletscherspalten (wächst) oder Lavaflüsse (schrumpft). */
  get wegBreite(): number { return this.id === 'lava' ? 1.15 * (1 - this.anteilTiefe) : 1.15 + 1.6 * this.anteilTiefe; }
  gesperrt(x: number, y: number): boolean { return this.karte.abstand(x, y) < this.wegBreite; }

  bei(x: number, y: number): Gebaeude | undefined { return drin(x, y) ? this.belegt.get(feld(x, y)) : undefined; }
  anzahl(typ: Typ): number { return this.gebaeude.reduce((n, g) => n + (g.typ === typ ? 1 : 0), 0); }

  /** Liefert den Grund, warum hier nicht gebaut werden kann, oder null. */
  hindernis(typ: Typ, x: number, y: number): string | null {
    const d = GEBAEUDE[typ];
    if (typ === 'kapsel' || ((typ === 'zelle' || typ === 'geo') && PLANETEN[this.id].eigen !== typ)) return 'Das gibt es hier nicht.';
    for (const [a, b] of felder(typ, x, y)) {
      if (!drin(a, b)) return 'Hier endet die Karte.';
      if (this.belegt.has(feld(a, b))) return 'Hier steht schon etwas.';
      if (this.gesperrt(a, b)) return this.id === 'lava' ? 'Auf Lava kannst du nicht bauen.' : 'Auf Wasser kannst du nicht bauen.';
      if (typ === 'geo' && this.karte.erz(a, b) !== 'eigen') return 'Das Erdwärmewerk braucht eine heiße Spalte unter sich.';
    }
    if (typ === 'mine') {
      const e = this.karte.erz(x, y);
      if (!e || (e === 'eigen' && this.id === 'lava')) return 'Bohrminen brauchen Erz, Eis oder Gestein unter sich.';
    }
    if (typ === 'bohrer' && this.anzahl('bohrer')) return 'Es gibt nur einen Kernbohrer je Planet.';
    if (this.lager.barren < d.barren) return `Dir fehlen ${d.barren - this.lager.barren} Barren.`;
    if (this.lager.stoff < d.stoff) return `Dir fehlen ${d.stoff - this.lager.stoff} ${PLANETEN[this.id].waren.stoff}.`;
    return null;
  }

  kannBauen(typ: Typ, x: number, y: number): boolean { return this.hindernis(typ, x, y) === null; }

  baue(typ: Typ, x: number, y: number, richtung: Richtung = 1): Gebaeude | null {
    if (!this.kannBauen(typ, x, y)) return null;
    this.lager.barren -= GEBAEUDE[typ].barren;
    this.lager.stoff -= GEBAEUDE[typ].stoff;
    return this.setze(typ, x, y, richtung);
  }

  /** Stellt ein Gebäude ohne Prüfung und ohne Kosten auf (Kapsel, Laden). */
  setze(typ: Typ, x: number, y: number, richtung: Richtung = 1): Gebaeude {
    const g: Gebaeude = { typ, x, y, richtung, waren: [], eingang: {}, ausgang: [], fortschritt: 0, arbeitet: false, uhr: 0, naechstesBand: 0 };
    for (const [a, b] of felder(typ, x, y)) this.belegt.set(feld(a, b), g);
    this.gebaeude.push(g);
    return g;
  }

  /** Reißt ab und gibt die Kosten voll zurück. Waren darin gehen verloren. */
  reisseAb(g: Gebaeude): boolean {
    const i = this.gebaeude.indexOf(g);
    if (g.typ === 'kapsel' || i < 0) return false;
    this.gebaeude.splice(i, 1);
    for (const [a, b] of felder(g.typ, g.x, g.y)) this.belegt.delete(feld(a, b));
    this.lager.barren += GEBAEUDE[g.typ].barren;
    this.lager.stoff += GEBAEUDE[g.typ].stoff;
    return true;
  }

  vor(band: Gebaeude): Gebaeude | undefined {
    const [dx, dy] = RICHTUNGEN[band.richtung];
    return this.bei(band.x + dx, band.y + dy);
  }

  /** Seiten, von denen ein Band beliefert wird. Ohne Zulauf die Rückseite. */
  zulauf(band: Gebaeude): Richtung[] {
    const seiten = ([0, 1, 2, 3] as Richtung[]).filter((s) => {
      const n = this.bei(band.x + RICHTUNGEN[s][0], band.y + RICHTUNGEN[s][1]);
      return s !== band.richtung && n?.typ === 'band' && this.vor(n) === band;
    });
    return seiten.length ? seiten : [((band.richtung + 2) % 4) as Richtung];
  }

  schritt(dt: number): void {
    this.zeit += dt;
    this.rechneStrom(dt);
    const tempo = TEMPO.ohneStrom + (1 - TEMPO.ohneStrom) * this.strom.anteil;
    for (const g of this.gebaeude) {
      if (g.typ === 'band') this.schrittBand(g, dt);
      else if (g.typ === 'mine') this.schrittMine(g, dt * tempo);
      else if (g.typ === 'schmelze') this.schrittSchmelze(g, dt * tempo);
      else if (g.typ === 'montage') this.schrittMontage(g, dt * tempo);
      else if (g.typ === 'bohrer') this.schrittBohrer(g, dt * this.strom.anteil);
      if (g.arbeitet) g.uhr += ERZEUGER.has(g.typ) ? dt : dt * (g.typ === 'bohrer' ? this.strom.anteil : tempo);
      if (g.ausgang.length) this.legeAb(g);
    }
  }

  private rechneStrom(dt: number): void {
    const je: Partial<Record<Typ, number>> = {};
    let bedarf = 0;
    for (const g of this.gebaeude) {
      let p = 0;
      if (g.typ === 'wind') p = STROM.wind;
      else if (g.typ === 'solar') p = STROM.solar * PLANETEN[this.id].sonne * this.licht;
      else if (g.typ === 'geo') p = STROM.geo * (1 - 0.7 * this.anteilTiefe);
      else if (g.typ === 'kraft') p = this.anzahl('bohrer') ? STROM.kraft * this.anteilTiefe : 0;
      else if (g.typ === 'zelle') p = this.verbrenne(g, dt) ? STROM.zelle : 0;
      else if (g.arbeitet) bedarf += g.typ === 'bohrer' ? SCHICHTEN[schichtBei(this.tiefe)].mw : GEBAEUDE[g.typ].bedarf;
      if (ERZEUGER.has(g.typ)) {
        g.arbeitet = p > 0;
        je[g.typ] = (je[g.typ] ?? 0) + p;
      }
    }
    const angebot = Object.values(je).reduce((a, b) => a + b, 0);
    this.strom = { angebot, bedarf, anteil: bedarf > 0 ? Math.min(1, angebot / bedarf) : Math.min(1, angebot), je };
  }

  private verbrenne(g: Gebaeude, dt: number): boolean {
    if (g.fortschritt <= 0) {
      if (!g.eingang.eis) return false;
      g.eingang.eis--;
      g.fortschritt = 1;
    }
    g.fortschritt -= dt / TEMPO.zelle;
    return true;
  }

  private schrittBand(g: Gebaeude, dt: number): void {
    // Erst die vorderste Ware bewegen und übergeben, dann rücken die anderen nach.
    let grenze = Infinity;
    const erste = g.waren[0];
    if (erste && erste.pos + dt * TEMPO.band >= 1) {
      const ziel = this.vor(g);
      const rest = erste.pos + dt * TEMPO.band - 1;
      if (ziel && this.nimm(ziel, erste.ware, ((g.richtung + 2) % 4) as Richtung, rest)) g.waren.shift();
      else grenze = 1;
    }
    for (const w of g.waren) {
      w.pos = Math.max(w.pos, Math.min(w.pos + dt * TEMPO.band, grenze));
      grenze = w.pos - TEMPO.bandAbstand;
    }
  }

  /** Versucht, eine Ware an ein Gebäude zu übergeben. */
  private nimm(ziel: Gebaeude, ware: Ware, von: Richtung, pos = 0): boolean {
    if (ziel.typ === 'band') {
      if (von === ziel.richtung) return false;
      const letzte = ziel.waren[ziel.waren.length - 1];
      if (letzte && letzte.pos < TEMPO.bandAbstand) return false;
      ziel.waren.push({ ware, von, pos: letzte ? Math.min(pos, letzte.pos - TEMPO.bandAbstand) : pos });
      return true;
    }
    if (ziel.typ === 'kapsel') {
      if (ware !== 'barren' && ware !== 'stoff') return false;
      this.lager[ware]++;
      this.geliefert[ware]++;
      return true;
    }
    if ((ziel.eingang[ware] ?? 0) >= (EINGANG_MAX[ziel.typ]?.[ware] ?? 0)) return false;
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
      if (band?.typ !== 'band' || this.vor(band) === g || !this.nimm(band, g.ausgang[0], von)) continue;
      g.ausgang.shift();
      g.naechstesBand = j + 1;
      return;
    }
  }

  private schrittMine(g: Gebaeude, dt: number): void {
    g.arbeitet = g.ausgang.length < AUSGANG_MAX;
    if (!g.arbeitet || (g.fortschritt += dt / TEMPO.mine) < 1) return;
    g.fortschritt -= 1;
    const e = this.karte.erz(g.x, g.y);
    g.ausgang.push(e === 'eigen' ? 'eis' : e!);
  }

  private schrittSchmelze(g: Gebaeude, dt: number): void {
    if (!g.laeuft && g.ausgang.length < AUSGANG_MAX) {
      const ware = (['erz', 'roh'] as const).find((w) => g.eingang[w]);
      if (ware) { g.eingang[ware]!--; g.laeuft = ware; }
    }
    g.arbeitet = !!g.laeuft;
    if (!g.laeuft || (g.fortschritt += dt / TEMPO.schmelze) < 1) return;
    this.fertig(g, g.laeuft === 'erz' ? 'barren' : 'stoff');
  }

  private schrittMontage(g: Gebaeude, dt: number): void {
    if (!g.laeuft && g.ausgang.length < AUSGANG_MAX && (g.eingang.stoff ?? 0) >= 2 && g.eingang.barren) {
      g.eingang.stoff! -= 2;
      g.eingang.barren--;
      g.laeuft = 'rohr';
    }
    g.arbeitet = !!g.laeuft;
    if (g.laeuft && (g.fortschritt += dt / TEMPO.montage) >= 1) this.fertig(g, 'rohr');
  }

  private fertig(g: Gebaeude, ware: 'barren' | 'stoff' | 'rohr'): void {
    g.fortschritt = 0;
    g.laeuft = undefined;
    g.ausgang.push(ware);
    this.gebaut[ware]++;
  }

  private schrittBohrer(g: Gebaeude, dt: number): void {
    if (!g.laeuft && this.tiefe < ROHRE && g.eingang.rohr) { g.eingang.rohr--; g.laeuft = 'rohr'; }
    g.arbeitet = !!g.laeuft;
    if (!g.laeuft || (g.fortschritt += dt / SCHICHTEN[schichtBei(this.tiefe)].sekunden) < 1) return;
    g.fortschritt = 0;
    g.laeuft = undefined;
    if (++this.tiefe === ROHRE) this.kernZeit = this.zeit;
  }

  /** Was die Maschine gerade tut, für die Infotafel. */
  zustand(g: Gebaeude): string {
    const w = PLANETEN[this.id].waren;
    if (g.typ === 'band') return (g.waren[0]?.pos ?? 0) >= 1 ? 'Staut: Das nächste Feld nimmt nichts an.' : 'Läuft.';
    if (g.typ === 'kapsel') return `Im Lager: ${this.lager.barren} Barren, ${this.lager.stoff} ${w.stoff}.`;
    if (ERZEUGER.has(g.typ)) {
      if (g.arbeitet) return 'Liefert Strom.';
      return g.typ === 'zelle' ? 'Wartet auf Wassereis.' : g.typ === 'solar' ? 'Wartet auf den Tag.' : 'Wartet auf einen Schacht vom Kernbohrer.';
    }
    if (g.ausgang.length >= AUSGANG_MAX && !g.laeuft) return 'Voll: Kein freies Band daneben.';
    if (g.typ === 'bohrer' && this.tiefe >= ROHRE) return 'Am Kern angekommen.';
    if (g.arbeitet) {
      if (this.strom.anteil >= 1) return 'Arbeitet mit vollem Tempo.';
      const tempo = g.typ === 'bohrer' ? this.strom.anteil : TEMPO.ohneStrom + (1 - TEMPO.ohneStrom) * this.strom.anteil;
      return tempo < 0.01 ? 'Steht still: kein Strom.' : `Zu wenig Strom: arbeitet mit ${Math.round(tempo * 100)} %.`;
    }
    if (g.typ === 'schmelze') return `Wartet auf ${w.erz} oder ${w.roh}.`;
    if (g.typ === 'bohrer') return 'Wartet auf Bohrrohre.';
    const fehlt = [(g.eingang.stoff ?? 0) < 2 && w.stoff, !g.eingang.barren && 'Barren'].filter(Boolean);
    return `Wartet auf ${fehlt.join(' und ')}.`;
  }
}

export function felder(typ: Typ, x: number, y: number): [number, number][] {
  return GEBAEUDE[typ].groesse === 1 ? [[x, y]] : [[x, y], [x + 1, y], [x, y + 1], [x + 1, y + 1]];
}
