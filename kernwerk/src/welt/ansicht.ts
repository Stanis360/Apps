import { BufferGeometry, Color, DirectionalLight, Fog, Frustum, HemisphereLight, Matrix4, Mesh, PMREMGenerator, Scene, SphereGeometry, Sphere, Vector3, CatmullRomCurve3, TubeGeometry, ShaderMaterial, BackSide } from 'three';
import type { Texture } from 'three';
import { GEBAEUDE, PLANETEN, istMetall } from '../daten';
import type { Typ, Ware } from '../daten';
import { BETON, PUMPEN, RICHTUNGEN, bautTeile, istMast } from '../fabrik';
import type { Fabrik, Gebaeude, Meteor, Richtung } from '../fabrik';
import { BREITE, HOEHE, MITTE_X, MITTE_Y, NORD, RADIUS, SUED, dX, feld, um } from '../karte';
import { fbm, wuerfel } from '../rauschen';
import type { Buehne } from './buehne';
import { Dunst, Wetter, Zeichen } from './effekte';
import { Former } from './former';
import type { Teil } from './former';
import { Gelaende, PEGEL } from './gelaende';
import { Himmel, LUFT, spiegelwelt } from './himmel';
import type { Kamera } from './kamera';
import { Leben } from './leben';
import { Siedler, faehre } from './siedler';
import { punkt, stelle } from './kugel';
import { bandmodell, drohne, flughoehe, modell, rotoren } from './modelle';
import type { Quelle } from './modelle';
import { BEWUCHS, RUND, ZIERDE, erzform, istKristall, meteorform, warenform, wrackform } from './natur';
import { Schar } from './schar';
import { Umwelt, glasstoff, stoff, teilestoff } from './stoff';
import { textur } from './texturen';

/** Teil eines Bauplans, relativ zur Ecke oben links. */
export interface Planteil { typ: Typ; x: number; y: number; richtung: Richtung; wahl?: Gebaeude['wahl']; rolle?: Gebaeude['rolle']; ziel?: string }
export interface Vorschau { typ: Typ; x: number; y: number; richtung: Richtung; frei: boolean; wahl?: Gebaeude['wahl']; rolle?: Gebaeude['rolle'] }
export interface Bild {
  gewaehlt: Gebaeude | null; abriss: Gebaeude | null; vorschau: Vorschau[]; auswahl: [number, number, number, number] | null;
  /** Umkreise aller Strommasten zeigen. */
  netz: boolean; raster: boolean; uhr: number;
  /** Mitte des Pinsels zum Abtragen oder Betonieren. */
  pinsel: { x: number; y: number; frei: boolean } | null;
}
/** Was sich die Ansicht je Gebäude merkt. */
interface Merker { m: Matrix4; ort: Vector3; neu: number; phase: number; form: number; zustand: number; geprueft: number; x: number; y: number; typ: Typ }
interface Teilchen { x: number; y: number; h: number; vx: number; vy: number; vh: number; seit: number; leben: number; groesse: number; ton: Color; hell: boolean; w: number; alpha: number }
interface Sektor { stuecke: [Matrix4, number, Color, number][]; mitte: Vector3; schmutzig: boolean }

const TAU = Math.PI * 2, klemme = (n: number, a = 0, b = 1) => Math.min(b, Math.max(a, n)), mix = (a: number, b: number, t: number) => a + (b - a) * t;
const M = new Matrix4(), N = new Matrix4(), S = new Matrix4(), G = new Matrix4(), v = new Vector3(), kugel = new Sphere(), sicht = new Frustum();
const TON: Record<Quelle[0], [Color, number, boolean]> = {
  rauch: [new Color('#8d8590'), 0.42, false], dampf: [new Color('#f4f6fa'), 0.4, false], staub: [new Color('#b7a99c'), 0.3, false], funken: [new Color('#ffb24a'), 1, true], glut: [new Color('#ff6a1c'), 0.6, true],
};
/** Wie dunkel Wolkenschatten sind. */
const WOLKIG: Record<Fabrik['id'], number> = { eis: 0.5, lava: 0.35, wueste: 0.4, salz: 0.45, pilz: 0.6, kristall: 0.4, sturm: 0.55, ruinen: 0.5 };
/** Restlicht in der Nacht: Auf dunklem Boden braucht es mehr, damit man noch bauen kann. */
const NACHTHELL: Partial<Record<Fabrik['id'], number>> = { lava: 1.5, sturm: 2.6, ruinen: 1.1, pilz: 1.1, wueste: 0.8 };
const WARM = new Color('#ffdcae');
const SEKTOREN = 30, REIHEN = 3, WEISSBLAU = new Color('#dff2ff'), SCHWEIF = new Color('#6ab4ff');
const MASTHOEHE = (g: Gebaeude) => (g.typ === 'grossmast' ? 2.3 : g.typ === 'umspannwerk' ? 1.9 : 1.42);
const MASTMITTE = (g: { typ: Typ }) => GEBAEUDE[g.typ].groesse / 2;
const DREHBAR: ReadonlySet<Typ> = new Set<Typ>(['band', 'filter', 'tunnel']);

/** Der Planet, auf dem man gerade baut, komplett in 3D. */
export class Ansicht {
  readonly szene = new Scene();
  readonly w: Umwelt;
  readonly gelaende: Gelaende;
  private readonly himmel: Himmel;
  private readonly sonne = new DirectionalLight('#fff', 3.4);
  private readonly mond = new DirectionalLight('#9fb4ff', 0);
  private readonly streu = new HemisphereLight('#fff', '#888', 1);
  private readonly dunst: Dunst;
  private readonly zeichen: Zeichen;
  private readonly wetter: Wetter;
  private readonly leben: Leben;
  private readonly siedler: Siedler;
  private abholung = -99;
  private erledigt: number;
  private readonly stoffe;
  private readonly scharen = new Map<string, Schar>();
  private readonly merker = new Map<Gebaeude, Merker>();
  private readonly teilchen: Teilchen[] = [];
  private readonly erz: Schar[];
  private readonly zier: Schar[];
  private readonly klein: Schar[];
  private readonly sektoren: { erz: Sektor[]; zier: Sektor[]; klein: Sektor[] } = { erz: [], zier: [], klein: [] };
  private readonly platten: Schar;
  private readonly altUmbau: Uint8Array;
  private kabel: Mesh | null = null;
  private stand = '';
  private umbauStand = -1;
  private lichtIn = 0;
  private umgebung: Texture;
  private readonly wrackOrte: [Matrix4, Vector3][];
  private readonly gesehen = new Set<Meteor>();
  /** Bei einer Landung: Sekunden bis zum Aufsetzen. */
  landung = 0;
  bebe: (n: number) => void = () => {};
  klang: (n: string, x: number, y: number) => void = () => {};

  constructor(readonly f: Fabrik, readonly kamera: Kamera, private readonly buehne: Buehne, private readonly ruhig: boolean) {
    const p = PLANETEN[f.id], w = (this.w = new Umwelt(f.id));
    w.u.uErz.value = (['erz', 'roh', 'eigen'] as const).map((r) => new Color(p.farben[r][0]));
    w.u.uNachtfarbe.value.setRGB(p.nacht[0] / 255, p.nacht[1] / 255, p.nacht[2] / 255, 'srgb').multiplyScalar(5);
    this.gelaende = new Gelaende(f.karte, w, 2, f.umbau);
    this.gelaende.setzeBreite(f.wegBreite);
    this.gelaende.schritt(10);
    this.altUmbau = f.umbau.slice();
    this.himmel = new Himmel(this.szene, f.id, w.u.uSonne, w.u.uUhr);
    this.stoffe = { teil: teilestoff(w), geist: teilestoff(w, true), glas: glasstoff(w), natur: teilestoff(w, false, true), rund: teilestoff(w, false, true, true) };
    this.stoffe.natur.flatShading = true;
    this.stoffe.natur.customProgramCacheKey = () => 'natur';
    this.sonne.color.set(LUFT[f.id].sonne);
    const s = this.sonne;
    s.castShadow = true; s.shadow.bias = -0.0005; s.shadow.normalBias = 0.035; s.shadow.radius = 2.2;
    this.szene.add(this.gelaende.gruppe, s, s.target, this.mond, this.mond.target, this.streu);
    this.szene.fog = new Fog(LUFT[f.id].tag, 60, 200);
    this.dunst = new Dunst(this.szene, w); this.zeichen = new Zeichen(this.szene); this.wetter = new Wetter(this.szene, f.id, w.u.uUhr);
    this.umgebung = spiegelwelt(buehne, f.id);
    this.szene.environment = this.umgebung;

    this.erz = [erzform(false), erzform(true)].map((g) => new Schar(g, this.stoffe.natur, this.szene, 512, true));
    this.klein = BEWUCHS[f.id].slice(0, 2).map((form) => { const b = new Former(false); (form as (b: Former) => void)(b); return new Schar(b.fertig().teile[0].geo, this.stoffe.natur, this.szene, 1024, true, false); });
    this.zier = ZIERDE[f.id].map(([form], i) => { const b = new Former(false); form(b); return new Schar(b.fertig().teile[0].geo, RUND[f.id]?.includes(i) ? this.stoffe.rund : this.stoffe.natur, this.szene, 256, true); });
    this.platten = new Schar(new Former(true).kasten(0, -0.62, 0, 0.985, 0.64, 0.985, ['#ffffff', 0.9, 0], { k: 0.035 }).fertig().teile[0].geo, betonstoff(w), this.szene, 256);
    this.streue();
    this.wrackOrte = f.karte.wracks.map(([x, y]) => [stelle(x + 1, y + 1, 0, new Matrix4()).multiply(S.makeRotationY(x * 1.7)), punkt(x + 1, y + 1, 0, new Vector3())]);
    for (const m of f.meteore) this.gesehen.add(m);
    for (const g of f.gebaeude) this.merke(g, -99);
    kamera.hoehe = this.gelaende.hoehe;
    this.leben = new Leben(f, this.gelaende.hoehe, (n, form) => this.schar(n, form));
    this.siedler = new Siedler(f, this.gelaende.hoehe, (n, form) => this.schar(n, form));
    this.erledigt = f.erledigt;
    kamera.dach = (x, y) => { const g = f.bei(Math.floor(x), Math.floor(y)); return g && g.typ !== 'band' ? Math.max(this.gelaende.hoehe(x, y), Math.min(1.1, modell(g.typ as Exclude<Typ, 'band'>, f.id).hoehe * 0.6)) : this.gelaende.hoehe(x, y); };
    this.schatten();
  }
  schatten(): void {
    const n = { hoch: 3072, mittel: 2048, niedrig: 1024 }[this.buehne.guete];
    if (this.sonne.shadow.mapSize.x === n) return;
    this.sonne.shadow.mapSize.set(n, n);
    this.sonne.shadow.map?.dispose();
    this.sonne.shadow.map = null;
  }

  /** Verteilt Brocken auf den Vorkommen und Zierde in der Landschaft. */
  private streue(): void {
    const { f } = this, k = f.karte, breit = BREITE / SEKTOREN, hoch = HOEHE / REIHEN, leer = () => Array.from({ length: SEKTOREN * REIHEN }, (_, i): Sektor => ({ stuecke: [], mitte: punkt(((i % SEKTOREN) + 0.5) * breit, NORD + (Math.floor(i / SEKTOREN) + 0.5) * hoch, 0, new Vector3()), schmutzig: true }));
    this.sektoren.erz = leer(); this.sektoren.zier = leer(); this.sektoren.klein = leer();
    const farben = PLANETEN[f.id].farben, zahl = ZIERDE[f.id].reduce((n, [, h]) => n + h, 0);
    for (let y = NORD; y < SUED; y++) for (let x = 0; x < BREITE; x++) {
      const s = Math.floor(x / breit) + SEKTOREN * Math.floor((y - NORD) / hoch), e = k.erz(x, y);
      if (e) {
        if (e === 'eigen' && PLANETEN[f.id].eigenIst === 'bauplatz') {
          for (let i = 0; i < 2; i++) { const a = wuerfel(x, y, i), b = wuerfel(y, x, i + 5); this.sektoren.erz[s].stuecke.push([stelle(x + 0.2 + a * 0.6, y + 0.2 + b * 0.6, 0, new Matrix4()).multiply(S.makeRotationY(a * 9)).multiply(S.makeScale(0.6, 0.3, 0.6)), 0, new Color(farben.eigen[1]), feld(x, y)]); }
          continue;
        }
        const kr = istKristall(f.id, e) ? 1 : 0, n = k.reich(x, y) ? 5 : 3;
        for (let i = 0; i < n; i++) {
          const a = wuerfel(x, y, i * 3), b = wuerfel(x, y, i * 3 + 1), c = wuerfel(x, y, i * 3 + 2), g = (0.6 + c * 0.75) * (k.reich(x, y) ? 1.2 : 1);
          this.sektoren.erz[s].stuecke.push([stelle(x + 0.12 + a * 0.76, y + 0.12 + b * 0.76, -0.01, new Matrix4()).multiply(S.makeRotationY(c * 20)).multiply(S.makeScale(g, g, g)), kr, new Color(farben[e][c < 0.3 ? 1 : c > 0.75 ? 2 : 0]), feld(x, y)]);
        }
        continue;
      }
      const dichte = fbm(x * 0.16, y * 0.16, 5, 2), wuchs = BEWUCHS[f.id][2] * klemme((fbm(x * 0.11 + 40, y * 0.11, 9, 2) - 0.36) * 5, 0.06);
      if (!k.berg(x, y) && k.abstand(x, y) > 1.1) for (let i = 0; i < 3; i++) if (wuerfel(x, y, 60 + i) < wuchs) {
        const a = x + wuerfel(x, y, 63 + i), b = y + wuerfel(x, y, 66 + i), g = 0.65 + wuerfel(x, y, 69 + i) * 0.75, h = 0.8 + wuerfel(x, y, 72 + i) * 0.4;
        this.sektoren.klein[s].stuecke.push([stelle(a, b, 0, new Matrix4()).multiply(S.makeRotationY(h * 60)).multiply(S.makeScale(g, g, g)), wuerfel(x, y, 75 + i) < 0.62 ? 0 : 1, new Color(h, h, h), feld(x, y)]);
      }
      const z = wuerfel(x, y, 40), start = Math.abs(dX(x, 24)) < 13 && Math.abs(y - 15) < 9;
      if (k.berg(x, y) ? z > 0.1 : z > (start ? 0.008 : 0.05 + Math.max(0, dichte - 0.5) * 0.5) || k.abstand(x, y) < 1.6 || k.wracks.some(([a, b]) => Math.abs(dX(x, a)) < 2.5 && Math.abs(y - b) < 2.5)) continue;
      let q = wuerfel(x, y, 41) * zahl, art = 0;
      while (art < 2 && (q -= ZIERDE[f.id][art][1]) > 0) art++;
      const g = 0.45 + wuerfel(x, y, 42) ** 2 * 1.1, a = x + 0.2 + wuerfel(x, y, 43) * 0.6, b = y + 0.2 + wuerfel(x, y, 44) * 0.6, h = 0.85 + wuerfel(x, y, 45) * 0.3;
      this.sektoren.zier[s].stuecke.push([stelle(a, b, Math.max(0, this.gelaende.hoehe(a, b)) - 0.03, new Matrix4()).multiply(S.makeRotationY(z * 900)).multiply(S.makeScale(g, g * h, g)), art, new Color(h, h, h), feld(x, y)]);
    }
  }
  private readonly gelegt = { erz: '', zier: '', klein: '' };
  /** Füllt nur Abschnitte, die auf der sichtbaren Seite des Planeten liegen. */
  private legeNatur(kraft: string): void {
    const f = this.f, da = (n: number) => f.bei(n % BREITE, Math.floor(n / BREITE) + NORD);
    for (const art of ['erz', 'zier', 'klein'] as const) {
      const zuFern = art === 'zier' ? this.kamera.d > 120 : art === 'klein' && (this.kamera.d > 52 || this.buehne.guete === 'niedrig');
      const nah = this.sektoren[art].map((s, i) => (v.copy(this.kamera.kam.position).normalize().dot(s.mitte) / RADIUS > (this.kamera.d > 90 ? 0 : 0.35) && (kugel.center.copy(s.mitte), (kugel.radius = 17), sicht.intersectsSphere(kugel)) ? i : -1)).filter((i) => i >= 0), 
        // Aus der Ferne reicht weniger Bewuchs.
        dicht = art === 'klein' ? Math.max(0.3, Math.ceil(klemme(1.55 - this.kamera.d / 42) * 5) / 5) : 1, name = `${nah}|${kraft}|${zuFern}|${dicht}`;
      if (this.gelegt[art] === name) continue;
      this.gelegt[art] = name;
      const ziele = this[art];
      for (const z of ziele) z.leere();
      if (!zuFern) for (const i of nah) for (const [m, sorte, c, n] of this.sektoren[art][i].stuecke) {
        if (dicht < 1 && (m.elements[12] * 97.3 + 1e4) % 1 > dicht) continue;
        const g = da(n);
        // Unter Minen bleibt das Erz sichtbar, alles andere räumt den Platz.
        if (art === 'erz' ? g && g.typ !== 'mine' && g.typ !== 'grossmine' : g || f.umbau[n] || f.meteorBei(n % BREITE, Math.floor(n / BREITE) + NORD)) continue;
        ziele[sorte].lege(m, 0, 1, 0, 0, c);
      }
      for (const z of ziele) z.schliesse();
    }
  }

  private merke(g: Gebaeude, neu: number): Merker {
    const s = GEBAEUDE[g.typ].groesse, m: Merker = { m: stelle(g.x + s / 2, g.y + s / 2, 0, new Matrix4()), ort: punkt(g.x + s / 2, g.y + s / 2, 0.4, new Vector3()), neu, phase: 0, form: -1, zustand: -1, geprueft: 0, x: g.x + s / 2, y: g.y + s / 2, typ: g.typ };
    this.merker.set(g, m);
    return m;
  }
  private schar(name: string, form: () => BufferGeometry, geist = false, glas = false): Schar {
    let s = this.scharen.get(name);
    if (!s) this.scharen.set(name, (s = new Schar(form(), geist ? this.stoffe.geist : glas ? this.stoffe.glas : this.stoffe.teil, this.szene, 16, false, !geist && !glas)));
    return s;
  }

  // ---------- Kurze Effekte ----------
  private stosse(x: number, y: number, h: number, n: number, art: 'staub' | 'funken' | 'rauch' | 'glut', weite = 1, groesse = 1): void {
    const [ton, alpha, hell] = TON[art], farbe = art === 'staub' ? new Color(PLANETEN[this.f.id].boden).lerp(new Color('#fff'), 0.25) : ton;
    for (let i = 0; i < n && this.teilchen.length < 900; i++) {
      const a = Math.random() * TAU, r = Math.random();
      this.teilchen.push({ x: x + Math.cos(a) * r * weite * 0.5, y: y + Math.sin(a) * r * weite * 0.5, h, vx: Math.cos(a) * weite * (0.4 + r), vy: Math.sin(a) * weite * (0.4 + r), vh: hell ? 1.4 + Math.random() * 2.6 : 0.3 + Math.random() * 0.8, seit: this.zeit, leben: hell ? 0.4 + Math.random() * 0.5 : 0.7 + Math.random() * 0.9, groesse: (hell ? 0.05 : 0.22 + Math.random() * 0.2) * groesse, ton: farbe, hell, w: Math.random(), alpha: hell ? 1 : alpha * 1.5 });
    }
  }
  umgebaut(felder: [number, number][], was: 'graben' | 'beton' = 'graben'): void { this.klang(was, ...felder[0]); for (const [x, y] of felder) this.stosse(x + 0.5, y + 0.5, 0.2, 5, 'staub', 0.8); this.bebe(0.12); }
  gefunden(x: number, y: number): void { this.klang('fund', x, y); this.stosse(x, y, 0.4, 26, 'funken', 1.2, 1.6); this.stosse(x, y, 0.2, 10, 'staub', 1.4); }
  private zeit = 0;

  // ---------- Jedes Bild ----------
  male(dt: number, b: Bild): void {
    const { f, kamera: k, w } = this;
    this.zeit += dt;
    w.u.uUhr.value = this.ruhig ? 0 : this.zeit;
    this.gelaende.setzeBreite(f.wegBreite);
    this.gelaende.glut.value = f.id === 'lava' ? (f.glut ? 1 : Math.max(0, 1 - f.anteilTiefe * 1.05)) : 1;
    this.zieheUmbauNach();
    this.gelaende.schritt(dt);
    this.beleuchte(dt, b);
    sicht.setFromProjectionMatrix(M.multiplyMatrices(k.kam.projectionMatrix, k.kam.matrixWorldInverse));

    for (const s of this.scharen.values()) s.leere();
    this.dunst.leere(); this.zeichen.leere();
    let stand = `${f.gebaeude.length}|${f.umbauStand}|${f.meteore.length}|${f.geborgen.length}|${f.mastWeite}`, summe = 0;
    for (const g of f.gebaeude) summe = (summe * 31 + g.x * 7 + g.y * 131 + g.richtung * 3 + (g.rolle === 'aus' ? 1 : 0)) % 1e9;
    stand += summe;
    const anders = stand !== this.stand;
    if (anders) { this.stand = stand; this.neuerStand(); }
    this.legeNatur(stand);
    const auge = v.copy(k.kam.position).normalize().clone(), hoch = k.kam.position.length(), rand = RADIUS / hoch, fein = k.d < 46 - Math.min(18, f.gebaeude.length / 30) && this.buehne.guete !== 'niedrig' || k.d < 22, feinBis = (k.d + 26 - Math.min(22, f.gebaeude.length / 25)) ** 2;
    const horizont = Math.cos(Math.acos(klemme(rand)) + 0.09);
    for (const g of f.gebaeude) {
      const m = this.merker.get(g)!;
      if (m.ort.dot(auge) / (RADIUS + 0.4) < horizont) continue;
      kugel.center.copy(m.ort); kugel.radius = 3.6;
      if (g.flug) this.fliegeDrohne(g, m);
      if (!sicht.intersectsSphere(kugel)) continue;
      // In großen Fabriken reicht hinten die einfache Form.
      this.stelleGebaeude(g, m, dt, fein && m.ort.distanceToSquared(k.kam.position) < feinBis, b);
    }
    if (this.landung > 0 && (this.landung -= dt) <= 0) {
      this.landung = 0;
      const [x, y] = f.karte.kapsel;
      this.stosse(x + 1, y + 1, 0.1, 60, 'staub', 3.4, 2.4); this.bebe(1); this.klang('landung', x, y);
    }
    this.legeFunde();
    this.legeBlitze();
    this.fliegen();
    if (!this.ruhig) this.leben.male(this.zeit, dt, k, this.dunst, this.gelaende.glut.value);
    if (k.d < 60) this.siedler.male(this.zeit, k);
    this.holeAb(dt);
    this.geister(b);
    this.lebe();
    for (const s of this.scharen.values()) s.schliesse();
    this.dunst.schliesse(); this.zeichen.schliesse();
    this.wettern();
  }

  private neuerStand(): void {
    const f = this.f, da = new Set(f.gebaeude);
    for (const [g, m] of this.merker) if (!da.has(g)) { // abgerissen
      this.merker.delete(g);
      const s = GEBAEUDE[m.typ].groesse;
      this.stosse(m.x, m.y, 0.2, 8 * s * s, 'staub', s); this.stosse(m.x, m.y, 0.3, 5 * s, 'funken', s);
      this.klang('abriss', m.x, m.y);
    }
    for (const g of f.gebaeude) if (!this.merker.has(g)) {
      const m = this.merke(g, this.zeit), s = GEBAEUDE[g.typ].groesse;
      this.stosse(m.x, m.y, 0.05, g.typ === 'band' ? 3 : 7 * s * s, 'staub', s * 1.1);
      this.klang(g.typ === 'band' ? 'band' : s > 1 ? 'gross' : 'bau', m.x, m.y);
    }
    // Karten für Boden und Licht
    const erz = w4(this.w.u.tErz.value), zellen = w4(this.w.u.tZellen.value), masten = f.gebaeude.filter(istMast);
    for (let y = NORD; y < SUED; y++) for (let x = 0; x < BREITE; x++) {
      const n = feld(x, y), i = n * 4, e = f.karte.erz(x, y), bett = f.seebett(x, y);
      erz[i] = e === 'erz' || bett ? 255 : 0; erz[i + 1] = e === 'roh' ? 255 : 0; erz[i + 2] = e === 'eigen' ? 255 : 0; erz[i + 3] = 0;
      zellen[i] = f.gesperrt(x, y) || f.berg(x, y) ? 255 : 0; zellen[i + 1] = f.umbau[n] * 80;
    }
    this.mastVorschau = '';
    for (const m of masten) this.umkreis(m, f.weiteVon(m) + 0.5, erz);
    this.w.u.tErz.value.needsUpdate = this.w.u.tZellen.value.needsUpdate = true;
    this.spanneKabel(masten);
    this.lichtIn = 0;
  }
  private umkreis(m: { x: number; y: number; typ: Typ }, r: number, erz: Uint8Array): void {
    const c = Math.min(Math.ceil(r) + 1, 60), o = MASTMITTE(m) - 0.5;
    for (let j = -c; j <= c; j++) for (let i = -c; i <= c; i++) {
      const y = m.y + j;
      if (y < NORD || y >= SUED) continue;
      const a = feld(m.x + i, y) * 4 + 3, d = Math.hypot(i - o, j - o);
      erz[a] = Math.max(erz[a], klemme((r - d) * 0.5 + 0.5) * 255);
    }
  }

  /** Kabel zwischen verbundenen Masten, durchhängend wie echte. */
  private spanneKabel(masten: Gebaeude[]): void {
    this.kabel?.geometry.dispose();
    this.kabel?.removeFromParent();
    this.kabel = null;
    const b = new Former(false), fertig: Gebaeude[] = masten.slice(0, 1), offen = masten.slice(1);
    // Jeder Mast hängt am nächsten schon verbundenen: ein Netz ohne Schleifen.
    let strecken = 0;
    while (offen.length && strecken < 300) {
      let beste: [number, Gebaeude, Gebaeude] | null = null;
      for (const o of offen) for (const g of fertig) { const d = Math.hypot(dX(o.x, g.x), o.y - g.y); if (this.f.verbunden(o, g) && (!beste || d < beste[0])) beste = [d, o, g]; }
      if (!beste) { fertig.push(offen.shift()!); continue; }
      const [d, o, g] = beste, n = Math.max(4, Math.round(d)), mg = MASTMITTE(g), x0 = g.x + mg, y0 = g.y + mg, dx = dX(o.x, g.x) + MASTMITTE(o) - mg, dy = o.y - g.y + MASTMITTE(o) - mg;
      if (d < 60) for (const s of [-1, 1]) {
        const p = Array.from({ length: n + 1 }, (_, i) => { const t = i / n, hoch = MASTHOEHE(g) + (MASTHOEHE(o) - MASTHOEHE(g)) * t; return punkt(x0 + dx * t + (s * 0.3 * -dy) / (d || 1), y0 + dy * t + (s * 0.3 * dx) / (d || 1), hoch - Math.sin(t * Math.PI) * Math.min(0.75, d * 0.05), new Vector3()); });
        b.nimm(new TubeGeometry(new CatmullRomCurve3(p), n * 2, 0.016, 4), 'tief');
      }
      strecken++;
      fertig.push(o);
      offen.splice(offen.indexOf(o), 1);
    }
    const g = b.fertig().teile[0]?.geo;
    if (!g) return;
    this.kabel = new Mesh(g, this.stoffe.natur);
    this.kabel.castShadow = true;
    this.szene.add(this.kabel);
  }

  private zieheUmbauNach(): void {
    const f = this.f;
    if (this.umbauStand === f.umbauStand) return;
    const anfang = this.umbauStand < 0;
    this.umbauStand = f.umbauStand;
    const neu: [number, number][] = [];
    this.platten.leere();
    for (let n = 0; n < f.umbau.length; n++) {
      const x = n % BREITE, y = Math.floor(n / BREITE) + NORD;
      if (f.umbau[n] !== this.altUmbau[n]) { neu.push([x, y]); this.altUmbau[n] = f.umbau[n]; }
      if (f.umbau[n] === BETON) this.platten.lege(stelle(x + 0.5, y + 0.5, 0, N), 0, 1, 0, 0);
    }
    this.platten.schliesse();
    if (!anfang) this.gelaende.forme(neu);
  }

  private stelleGebaeude(g: Gebaeude, m: Merker, dt: number, fein: boolean, b: Bild): void {
    const f = this.f, alter = this.zeit - m.neu;
    M.copy(m.m);
    if (g.typ === 'kapsel' && this.landung > 0) M.multiply(S.makeTranslation(0, this.landung ** 2 * 1.7, 0));
    if (DREHBAR.has(g.typ)) M.multiply(S.makeRotationY(-(g.richtung - 1) * Math.PI / 2 + (g.typ === 'tunnel' && g.rolle === 'aus' ? Math.PI : 0)));
    let blitz = 0;
    if (alter < 0.5) { // Neue Gebäude federn aus dem Boden.
      const q = alter / 0.5, h = 1 - Math.exp(-6 * q) * Math.cos(q * 9), s = 0.75 + 0.25 * Math.min(1, q * 2.5);
      M.multiply(S.makeScale(s, Math.max(0.02, h), s));
      blitz = (1 - q) * 0.35;
    }
    if (g === b.abriss) blitz = 0.25 + 0.15 * Math.sin(this.zeit * 9);
    if (g.typ === 'band') { this.stelleBand(g, m, dt, fein, blitz); return; }
    const mo = modell(g.typ as Exclude<Typ, 'band'>, f.id), teile = fein ? mo.fein : mo.grob, an = g.arbeitet || g.typ === 'kapsel' || istMast(g) && !!f.netzVon(g) || g.typ === 'solar' || g.typ === 'puffer' || g.typ === 'verteiler' || g.typ === 'filter' || g.typ === 'station' ? 1 : 0;
    const uhr = g.uhr + m.x * 1.7 + m.y;
    this.setze(g.typ, teile, fein, uhr, g.typ === 'solar' ? Object.assign(Object.create(g), { neigung: this.sonnenneigung(m.x) }) : g, an, blitz);
    if (g.typ === 'tunnel') this.legeWaren(g, m, fein);
    if (g.typ === 'filter' && g.wahl) this.wareAuf(g.wahl as Ware, m, 0.42 - 0.02, 1.05, fein);
    if (g.typ === 'station' && g.rolle === 'aus' && g.wahl) this.wareAuf(g.wahl as Ware, m, 0.36, 2.2, fein);
    if (bautTeile(g.typ) && g.wahl) { const w = (istMetall(g.wahl) ? 'barren' : g.wahl) as Ware; if (g.typ === 'schmiede') this.wareAuf(w, m, 2.2, 1.7, fein, 0, 0.1); else this.wareAuf(w, m, 0.58, 1.1, fein, 0.62, 0.55); }
    if (g.typ === 'katapult') this.schiesse(g, m, uhr);
    if (!PUMPEN.has(g.typ) && g.typ !== 'solarteich' && g.typ !== 'lavaschmelze' && (f.w.ponton || g.typ === 'magma')) this.ponton(g);

    // Rauch und Funken, nur wenn die Maschine läuft
    if (g.arbeitet && this.kamera.d < 85 && !this.ruhig) for (const q of mo.quellen) this.qualme(q, m, uhr);
    if (g.typ === 'frachter' && g.arbeitet) this.feuer(m, flughoehe(g) + 0.2, dt);
    if (g.typ === 'kapsel' && this.landung > 0) this.feuer(m, this.landung ** 2 * 1.7 + 0.2, dt);
    // Zeichen über Maschinen, die Hilfe brauchen
    if (this.zeit > m.geprueft) { m.geprueft = this.zeit + 0.4 + Math.random() * 0.2; const z = f.zustand(g); m.zustand = this.ohneNetz.has(g) ? 0 : z.startsWith('Voll') || z.startsWith('Steht') ? 1 : -1; }
    if (m.zustand >= 0 && this.kamera.d < 70 && this.zeit % 1.6 < 1.15) this.zeichen.lege(punkt(m.x, m.y, Math.min(2.6, mo.hoehe) + 0.45, v), m.zustand);
  }
  /** Winkel zur Sonne: Solarfelder drehen sich mit. */
  private sonnenneigung(x: number): number { return klemme((this.f.tageszeitBei(x) - 0.5) * TAU * 0.8, -0.75, 0.75); }

  private setze(name: string, teile: Teil[], fein: boolean, uhr: number, g: Gebaeude, an: number, blitz: number, geist = false, frei = true): void {
    const p = name === 'mine' ? this.f.id : '';
    teile.forEach((t, i) => {
      if (t.gelenk) { G.identity(); if (t.gelenk(G, uhr, g) === false) return; N.multiplyMatrices(M, G); } else N.copy(M);
      this.schar(`${geist ? 'geist-' : ''}${name}${p}-${i}-${fein}`, () => t.geo, geist, t.glas).lege(N, 0, geist ? +frei : an, blitz, 0);
    });
  }
  private bandform(g: Gebaeude): number {
    let n = 0;
    for (const s of this.f.zulauf(g)) { const d = (s - g.richtung + 4) % 4; n |= d === 2 ? 1 : d === 3 ? 2 : 4; }
    return n || 1;
  }
  private stelleBand(g: Gebaeude, m: Merker, dt: number, fein: boolean, blitz: number): void {
    m.form = this.bandform(g);
    const steht = (g.waren[0]?.pos ?? 0) >= 1;
    if (!steht && !this.ruhig) m.phase = (m.phase + dt * 2 * this.f.w.band) % 64;
    const [a, c] = bandmodell(m.form);
    // Die Phase zählt über die ganze Kugel gleich, damit die Winkel von Band zu Band weiterlaufen.
    this.schar(`band-${m.form}-${fein}`, () => (fein ? a : c).geo).lege(M, m.phase, 1, blitz, 0);
    if (this.kamera.d < 110) this.legeWaren(g, m, fein);
  }

  private legeWaren(g: Gebaeude, m: Merker, fein: boolean): void {
    for (const w of g.waren) {
      if (g.typ === 'tunnel' && (g.rolle === 'ein' ? w.pos > 0.5 : w.pos < 0.5)) continue;
      const [u, q, a] = aufKurve(w.von, g.richtung, w.pos);
      stelle(m.x + u, m.y + q, 0.175, N).multiply(S.makeRotationY(a));
      this.schar(`ware-${w.ware}-${fein}`, () => warenform(w.ware, this.f.id, fein)).lege(N);
    }
  }
  private wareAuf(w: Ware, m: Merker, h: number, z: number, fein: boolean, dx = 0, dy = 0): void {
    stelle(m.x + dx, m.y + dy, h, N).multiply(S.makeRotationY(this.zeit * 0.6)).multiply(S.makeScale(z, z, z));
    this.schar(`ware-${w}-${fein}`, () => warenform(w, this.f.id, fein)).lege(N);
  }
  private ponton(g: Gebaeude): void {
    const s = GEBAEUDE[g.typ].groesse;
    for (let i = 0; i < s; i++) for (let j = 0; j < s; j++) if (this.f.gesperrt(g.x + i, g.y + j)) this.schar('ponton', () => { const b = new Former(true); b.kasten(0, -0.14, 0, 1.02, 0.12, 1.02, 'stahlS', { k: 0.03 }); for (const x of [-0.32, 0.32]) b.stab([x, -0.26, -0.5], [x, -0.26, 0.5], 0.15, 'gold'); return b.fertig().teile[0].geo; }).lege(stelle(g.x + i + 0.5, g.y + j + 0.5, 0, N));
  }

  private qualme([art, x, h, z, g]: Quelle, m: Merker, uhr: number): void {
    const [ton, alpha, hell] = TON[art], n = hell ? 6 : 9, tempo = hell ? 1.5 : art === 'staub' ? 0.6 : 0.24;
    for (let i = 0; i < n; i++) {
      const roh = uhr * tempo + i / n, q = roh % 1, w = wuerfel(Math.floor(roh), i, 9), a = w * TAU;
      if (hell) { if (w < 0.5) continue; const r = q * 0.5 * g; punkt(m.x + x + Math.cos(a) * r, m.y + z + Math.sin(a) * r, h + q * 0.8 * g - q * q * 0.9 * g, v); this.dunst.lege(v, 0.075 * g, ton, 1 - q, true, w); continue; }
      const steigt = art === 'staub' ? 0.5 : 2.1, wind = q * q * (art === 'staub' ? 0.2 : 1.1);
      punkt(m.x + x + wind + Math.sin(q * 6 + a) * 0.07 * g + (art === 'staub' ? Math.cos(a) * q * 0.4 : 0), m.y + z - wind * 0.3 + (art === 'staub' ? Math.sin(a) * q * 0.4 : 0), h + q * steigt * g, v);
      this.dunst.lege(v, (0.15 + q * 0.5) * g, ton, alpha * 1.25 * Math.min(1, q * 7) * (1 - q) ** 1.3, false, w);
    }
  }
  /** Triebwerksfeuer und Rauch beim Starten und Landen. */
  private feuer(m: Merker, h: number, dt: number): void {
    if (h > 45) return;
    for (let i = 0; i < 9; i++) { const q = (this.zeit * 5 + i / 9) % 1; punkt(m.x, m.y, h - q * 1.6, v); this.dunst.lege(v, 0.34 * (1 - q * 0.6), i % 3 ? TON.funken[0] : TON.glut[0], (1 - q) * 1.1, true, i / 9); }
    if (h < 7 && Math.random() < dt * 60) this.stosse(m.x, m.y, 0.15, 3, h < 3 ? 'staub' : 'rauch', 2.6, 2.2);
    if (h < 7) this.bebe(0.1);
  }

  // ---------- Gewitter ----------
  private blitzlicht = 0;
  private blitzIn = 1;
  private readonly blitze: { m: Matrix4; form: number; seit: number }[] = [];
  /** Lässt Blitze einschlagen, am liebsten in Blitzfänger. */
  private gewittere(dt: number, sturm: number): void {
    this.blitzlicht *= Math.exp(-dt * 7);
    if (this.f.id !== 'sturm' || sturm < 0.3 || this.ruhig || (this.blitzIn -= dt) > 0) return;
    this.blitzIn = 0.5 + Math.random() * 2.6;
    const k = this.kamera, nah = this.f.gebaeude.filter((g) => g.typ === 'blitz' && Math.abs(dX(g.x, k.x)) < 40), g = Math.random() < 0.7 ? nah[Math.floor(Math.random() * nah.length)] : undefined;
    const x = g ? g.x + 1 : k.x + (Math.random() - 0.5) * k.d * 1.6, y = g ? g.y + 1 : klemme(k.y - Math.random() * k.d * 0.9 + 4, NORD + 1, SUED - 1), h = g ? 3.2 : Math.max(0, this.gelaende.hoehe(x, y));
    this.blitze.push({ m: stelle(x, y, h, new Matrix4()).multiply(S.makeRotationY(Math.random() * TAU)), form: Math.floor(Math.random() * 3), seit: this.zeit });
    this.blitzlicht = 1;
    this.stosse(x, y, h, 14, 'funken', 1.2, 1.4);
    this.klang('donner', x, y);
  }
  private legeBlitze(): void {
    for (let i = this.blitze.length - 1; i >= 0; i--) {
      const z = this.blitze[i], a = this.zeit - z.seit;
      if (a > 0.32) { this.blitze.splice(i, 1); continue; }
      if (a > 0.08 && a < 0.13) continue; // Blitze zucken zweimal
      this.schar(`blitz-${z.form}`, () => blitzform(z.form)).lege(z.m, 0, 1 - a * 2);
    }
  }

  // ---------- Sonnenkatapult ----------
  private readonly schuesse = new WeakMap<Gebaeude, number>();
  private readonly geschosse: { x: number; y: number; w: number; seit: number }[] = [];
  private schiesse(g: Gebaeude, m: Merker, uhr: number): void {
    const n = g.schuesse ?? 0, alt = this.schuesse.get(g);
    this.schuesse.set(g, n);
    if (alt === undefined || alt === n) return;
    this.geschosse.push({ x: m.x, y: m.y, w: uhr * 0.05, seit: this.zeit });
    this.klang('schuss', m.x, m.y);
    this.bebe(0.18);
  }
  /** Leuchtende Kugeln, die mit Schweif zur Sonne steigen. */
  private fliegen(): void {
    for (let i = this.geschosse.length - 1; i >= 0; i--) {
      const s = this.geschosse[i], a = this.zeit - s.seit;
      if (a > 2.4) { this.geschosse.splice(i, 1); continue; }
      const c = Math.cos(s.w), d = -Math.sin(s.w);
      for (let k = 0; k < 44; k++) {
        const t = a - k * 0.0055;
        if (t < 0) break;
        const l = 3 + t * 34 + t * t * 14, q = -0.72 + 0.58 * l;
        punkt(s.x + c * q, s.y + d * q, 1.04 + 0.81 * l, v);
        this.dunst.lege(v, (0.28 - k * 0.0045) * (1 + a), k < 5 ? WEISSBLAU : SCHWEIF, (1 - k / 44) * (1 - a / 2.4) * 0.8, true, k / 44);
      }
      if (a < 0.35) for (let k = 0; k < 6; k++) { const l = 2.9 + k * 0.1, q = -0.72 + 0.58 * l; punkt(s.x + c * q, s.y + d * q, 1.04 + 0.81 * l, v); this.dunst.lege(v, 0.7 * (0.4 + a * 3), WEISSBLAU, (0.35 - a) * 2.4, true, k / 6); }
    }
  }

  /** Nach einem Auftrag schwebt eine Fähre über die Kapsel, zieht die Kisten hoch und fliegt davon. */
  private holeAb(dt: number): void {
    if (this.f.erledigt !== this.erledigt) { this.erledigt = this.f.erledigt; this.abholung = this.zeit; this.klang('landung', ...this.f.karte.kapsel); }
    const t = this.zeit - this.abholung;
    if (t > 11) return;
    const [x, y] = this.f.karte.kapsel, X = x + 1, Y = y + 1, an = klemme(1 - t / 3.6), ab = klemme((t - 7.4) / 3.6), weg = an ** 2 * 46 - ab ** 2.4 * 70, h = 3.1 + an ** 1.7 * 22 + ab ** 2 * 34 + Math.sin(this.zeit * 1.7) * 0.05 * (1 - an) * (1 - ab), neig = an * 0.35 - Math.min(1, ab * 3) * (1 - ab) * 0.5 - ab * 0.25;
    stelle(X - weg, Y - weg * 0.22, h, N).multiply(S.makeRotationY(-0.22)).multiply(S.makeRotationZ(neig));
    faehre((n, form) => this.schar(n, form)).lege(N);
    for (const [a, c] of [[-0.75, 0.72], [-0.75, -0.72], [0.65, 0.72], [0.65, -0.72]]) for (let i = 0; i < 6; i++) { const q = (this.zeit * 6 + i / 6) % 1; v.set(a, -0.2 - q * 0.75, c).applyMatrix4(N); this.dunst.lege(v, 0.2 * (1 - q * 0.6), i % 2 ? WEISSBLAU : SCHWEIF, (1 - q) * 0.9, true, i / 6); }
    if (ab > 0) for (let i = 0; i < 12; i++) { v.set(-1.4 - i * 0.22 * ab * 3, 0.1, 0).applyMatrix4(N); this.dunst.lege(v, 0.36 * (1 - i / 14), i < 4 ? WEISSBLAU : SCHWEIF, (1 - i / 12) * 1.2, true, i / 12); }
    if (h < 6 && Math.random() < dt * 40) this.stosse(X, Y, 0.1, 2, 'staub', 2.8, 1.8);
    // Kisten steigen im Lichtstrahl auf.
    if (t > 3.6 && t < 7.4) {
      for (let i = 0; i < 22; i++) { const q = (this.zeit * 0.7 + i / 22) % 1; punkt(X + Math.cos(i * 2.4) * 0.3, Y + Math.sin(i * 2.4) * 0.3, 1 + q * 1.8, v); this.dunst.lege(v, 0.09, WEISSBLAU, Math.sin(q * Math.PI) * 0.8, true, i / 22); }
      for (let i = 0; i < 4; i++) { const q = (t - 3.8 - i * 0.7) / 1.3; if (q > 0 && q < 1) this.schar('frachtkiste', () => new Former(true).kasten(0, -0.14, 0, 0.3, 0.26, 0.3, 'gold', { k: 0.02 }).kasten(0, -0.04, 0, 0.31, 0.06, 0.31, 'rot', { k: 0 }).fertig().teile[0].geo).lege(stelle(X, Y, 1.1 + q * 1.8, G).multiply(S.makeRotationY(q * 3 + i))); }
    }
  }
  private fliegeDrohne(g: Gebaeude, m: Merker): void {
    const fl = g.flug!, q = klemme(fl.t / fl.dauer) * 2, t = q > 1 ? 2 - q : q, h = 0.45 + Math.min(1, t * 6, (1 - t) * 6 + (q > 1 ? 0.2 : 0)) * 1.7, dx = dX(fl.x + 1, m.x), dy = fl.y + 1 - m.y, a = Math.atan2(dy, dx) + (q > 1 ? Math.PI : 0);
    stelle(m.x + dx * t, m.y + dy * t, h + Math.sin(this.zeit * 3 + m.x) * 0.04, N).multiply(S.makeRotationY(-a)).multiply(S.makeRotationZ(-0.16)).multiply(S.makeScale(1.35, 1.35, 1.35));
    this.schar('drohne', () => { const b = new Former(true); drohne(b); return b.teile[0].geo; }).lege(N);
    this.schar('rotoren', () => { const b = new Former(true); rotoren(b); return b.teile[0].geo; }).lege(N);
    if (!fl.da) { N.multiply(S.makeTranslation(0, -0.2, 0)); this.schar(`ware-${fl.ware}-true`, () => warenform(fl.ware, this.f.id, true)).lege(N); }
  }

  private legeFunde(): void {
    const f = this.f, nah = this.kamera.d < 120;
    this.wrackOrte.forEach(([m, o], i) => {
      if (f.geborgen.includes(i)) return;
      this.schar('wrack', () => wrackform(true)).lege(m, 0, 0.6 + 0.4 * Math.sin(this.zeit * 3));
      const s = 1 + 1.35 / RADIUS;
      if (nah && v.copy(o).dot(this.kamera.kam.position) / RADIUS / this.kamera.kam.position.length() > 0.5) this.zeichen.lege(v.copy(o).multiplyScalar(s), 2);
    });
    for (const m of f.meteore) {
      const alter = f.zeit - m.seit;
      if (!this.gesehen.has(m)) { this.gesehen.add(m); this.einschlag.push([m, this.zeit + 1.6]); this.klang('meteor', m.x, m.y); }
      if (this.einschlag.some(([n]) => n === m)) continue;
      this.schar('meteor', () => meteorform(true)).lege(stelle(m.x + 0.5, m.y + 0.5, 0, N), 0, 0.35 + 1.2 * Math.exp(-alter / 25));
      if (alter < 90 && !this.ruhig) this.qualme(['rauch', 0, 0.35, 0, 0.9], { x: m.x + 0.5, y: m.y + 0.5 } as Merker, this.zeit);
      if (nah) this.zeichen.lege(punkt(m.x + 0.5, m.y + 0.5, 1.1, v), 2);
    }
    for (let i = this.einschlag.length - 1; i >= 0; i--) {
      const [m, wann] = this.einschlag[i], t = (wann - this.zeit) / 1.6;
      if (t <= 0) { this.einschlag.splice(i, 1); this.stosse(m.x + 0.5, m.y + 0.5, 0.2, 40, 'staub', 3, 2); this.stosse(m.x + 0.5, m.y + 0.5, 0.3, 40, 'funken', 2.4, 2); this.bebe(Math.max(0, 0.9 - Math.abs(dX(m.x, this.kamera.x)) / 60)); this.klang('einschlag', m.x, m.y); continue; }
      for (let j = 0; j < 26; j++) { const s = t + j * 0.012; punkt(m.x + 0.5 - s * 34, m.y + 0.5 - s * 9, 0.3 + s * 44, v); this.dunst.lege(v, (1 - j / 28) * 0.7, j < 5 ? TON.funken[0] : TON.glut[0], (1 - j / 26) * 1.6, true, j / 26); }
    }
  }
  private readonly einschlag: [Meteor, number][] = [];

  private lebe(): void {
    for (let i = this.teilchen.length - 1; i >= 0; i--) {
      const t = this.teilchen[i], a = this.zeit - t.seit, q = a / t.leben;
      if (q >= 1) { this.teilchen.splice(i, 1); continue; }
      const br = t.hell ? a : (1 - Math.exp(-a * 3)) / 3;
      punkt(t.x + t.vx * br, t.y + t.vy * br, Math.max(0.03, t.h + t.vh * br * (t.hell ? 1 : 1.6) - (t.hell ? 3.4 * a * a : 0)), v);
      this.dunst.lege(v, t.groesse * (t.hell ? 1 - q * 0.5 : 1 + q * 2), t.ton, t.alpha * (t.hell ? 1 - q : (1 - q) ** 1.5), t.hell, t.w);
    }
  }

  // ---------- Vorschau und Markierungen ----------
  private readonly rahmenteil = () => this.schar('rahmen', () => new Former(false).kasten(0.5, 0, 0, 1, 0.05, 0.07, ['#ffffff', 0.5, 0, 1.6], { k: 0 }).fertig().teile[0].geo);
  private rahmen(x: number, y: number, b: number, h: number, hoehe = 0.04): void {
    for (const [a, c, l, r] of [[x, y, b, 0], [x, y + h, b, 0], [x, y, h, 1], [x + b, y, h, 1]] as const) {
      const n = Math.ceil(l / 2); // kurze Stücke, damit der Rahmen der Kugel folgt
      for (let i = 0; i < n; i++) { const s = l / n, t = i * s; this.rahmenteil().lege(stelle(r ? a : a + t, r ? c + t : c, hoehe, N).multiply(S.makeRotationY(r ? -Math.PI / 2 : 0)).multiply(G.makeScale(s, 1, 1)), 0, 1.2); }
    }
  }
  private geister(b: Bild): void {
    const f = this.f;
    if (b.gewaehlt) { const s = GEBAEUDE[b.gewaehlt.typ].groesse; this.rahmen(b.gewaehlt.x - 0.06, b.gewaehlt.y - 0.06, s + 0.12, s + 0.12); }
    if (b.auswahl) this.rahmen(...b.auswahl);
    if (b.pinsel) { const { x, y, frei } = b.pinsel; for (let i = -1; i < 2; i++) for (let j = -1; j < 2; j++) this.schar('geist-feld', () => new Former(true).kasten(0, 0, 0, 0.94, 0.08, 0.94, 'hell', { k: 0.02 }).fertig().teile[0].geo, true).lege(stelle(x + i + 0.5, y + j + 0.5, Math.max(PEGEL, this.gelaende.hoehe(x + i + 0.5, y + j + 0.5)) + 0.06, N), 0, +frei); }
    for (const g of b.vorschau) {
      const s = GEBAEUDE[g.typ].groesse;
      stelle(g.x + s / 2, g.y + s / 2, 0.02, M);
      this.schar(`geist-platte-${s}`, () => new Former(false).kasten(0, 0, 0, s, 0.03, s, 'hell', { k: 0 }).fertig().teile[0].geo, true).lege(M, 0, +g.frei);
      const rolle = g.rolle ?? (g.typ === 'tunnel' ? f.tunnelRolle(g.x, g.y, g.richtung) : undefined);
      if (DREHBAR.has(g.typ)) M.multiply(S.makeRotationY(-(g.richtung - 1) * Math.PI / 2 + (g.typ === 'tunnel' && rolle === 'aus' ? Math.PI : 0)));
      if (g.typ === 'band') { this.schar('geist-band', () => bandmodell(1)[0].geo, true).lege(M, this.zeit * 2 % 64, +g.frei); continue; }
      const mo = modell(g.typ, f.id);
      this.setze(g.typ, mo.fein, true, this.zeit * 0.4, { ...g, rolle, wahl: g.wahl } as unknown as Gebaeude, 1, 0, true, g.frei);
    }
    const neu = b.vorschau.filter(istMast), schluessel = neu.map((m) => `${m.typ} ${um(m.x)},${m.y}`).join();
    if (schluessel !== this.mastVorschau) { this.mastVorschau = schluessel; const e = w4(this.w.u.tErz.value); for (let i = 3; i < e.length; i += 4) e[i] = 0; for (const m of [...f.gebaeude.filter(istMast), ...neu]) this.umkreis(m, f.weiteVon(m) + 0.5, e); this.w.u.tErz.value.needsUpdate = true; }
  }
  private mastVorschau = '';
  private ohneNetz: ReadonlySet<Gebaeude> = new Set();

  // ---------- Licht ----------
  private beleuchte(dt: number, b: Bild): void {
    const { f, kamera: k, w, sonne } = this, a = (0.5 - f.tageszeit) * TAU, fern = k.fern, sturm = f.sturm * (1 - fern);
    // Die Sonne steht etwas südlich, damit Gebäude auch mittags Schatten werfen und von vorn beleuchtet sind.
    const s = w.u.uSonne.value.set(Math.sin(a), Math.cos(a), 0.5).normalize(), tag = klemme((s.dot(k.auf) + 0.12) / 0.34);
    // Goldene Stunde: tiefe Sonne, kräftige Farbe, lange Schatten.
    const gold = klemme(1.15 - Math.abs(s.dot(k.auf) - 0.15) * 3.2) * (1 - fern);
    sonne.color.set(LUFT[f.id].sonne).lerp(new Color(LUFT[f.id].abend), gold * 0.8);
    sonne.intensity = 4.4 * (fern > 0.4 ? 1 : klemme((s.dot(k.auf) + 0.1) * 5)) * (1 - sturm * 0.6) * (1 + gold * 0.75);
    const weit = Math.min(k.d * 0.92 + 5, 62), ziel = sonne.target.position.copy(k.mitte).addScaledVector(k.auf, fern * RADIUS * 0.4);
    // Auf ganze Schattenpunkte runden, sonst flimmern die Kanten beim Verschieben.
    const punkte = (weit * 2) / sonne.shadow.mapSize.x * 4;
    ziel.set(Math.round(ziel.x / punkte) * punkte, Math.round(ziel.y / punkte) * punkte, Math.round(ziel.z / punkte) * punkte);
    sonne.position.copy(ziel).addScaledVector(s, 90);
    sonne.target.updateMatrixWorld();
    const c = sonne.shadow.camera;
    if (Math.abs(c.right - weit) > 0.4) { c.left = c.bottom = -weit; c.right = c.top = weit; c.near = 5; c.far = 190; c.updateProjectionMatrix(); }
    this.mond.intensity = (1 - tag) * 1.5; this.mond.target.position.copy(k.mitte); this.mond.position.copy(k.mitte).addScaledVector(k.auf, 40).addScaledVector(k.ost, -26).addScaledVector(k.sued, 22); this.mond.target.updateMatrixWorld();
    this.streu.position.copy(k.auf); this.streu.color.set(LUFT[f.id].tag).lerp(new Color('#fff'), 0.5); this.streu.groundColor.set(PLANETEN[f.id].boden); this.streu.intensity = mix(0.62, 0.35, fern) * (1 - gold * 0.35);
    this.szene.environmentIntensity = mix(0.55, 0.25, fern) * (1 - sturm * 0.4) * (1 - gold * 0.3);
    this.szene.environmentRotation.setFromRotationMatrix(M.makeBasis(k.ost, k.auf, k.sued));
    const nebel = this.szene.fog as Fog;
    nebel.color.set(LUFT[f.id].tag).lerp(new Color(LUFT[f.id].abend), klemme(1 - Math.abs(s.dot(k.auf) - 0.05) * 3.4) * 0.6).multiplyScalar(0.02 + 0.98 * tag).lerp(new Color(LUFT[f.id].sturm).multiplyScalar((0.1 + tag) * 0.55), sturm * 0.8);
    this.gewittere(dt, sturm);
    if (this.blitzlicht > 0.01) { nebel.color.lerp(new Color('#a9b8e8'), this.blitzlicht * 0.4); this.mond.intensity += this.blitzlicht * 3.2; this.streu.intensity += this.blitzlicht * 1.2; }
    nebel.near = mix(k.d * 0.8 + 3, 900, weich2(fern)) * (1 - sturm * 0.75); nebel.far = mix(k.d + 72, 1600, weich2(fern)) * (1 - sturm * 0.45);
    this.himmel.stelleEin(fern, sturm, this.blitzlicht);
    const welle = f.resonanz;
    if (welle > 0.02 && w.u.uWelle.value <= 0.02) this.klang('welle', k.x, k.y);
    w.u.uWelle.value = welle;
    const u = w.u;
    u.uWolk.value = WOLKIG[f.id] * (1 - fern * 0.4) * (this.ruhig ? 0.6 : 1) * (1 - gold * 0.6); u.uNachtlicht.value = mix(NACHTHELL[f.id] ?? 0.5, 0.6, fern); u.uSturm.value += (f.sturm * 0.8 - u.uSturm.value) * Math.min(1, dt);
    u.uRaster.value += ((b.raster ? 1 : 0) - u.uRaster.value) * Math.min(1, dt * 9); u.uNetz.value += ((b.netz ? 1 : 0) - u.uNetz.value) * Math.min(1, dt * 9);
    if ((this.lichtIn -= dt) < 0) { this.lichtIn = 0.5; this.leuchte(); this.ohneNetz = new Set(f.ohneNetz); }
  }
  /** Schreibt das Licht aller Lampen in eine Karte: hell nur, wo etwas arbeitet. */
  private leuchte(): void {
    const f = this.f, t = this.w.u.tLicht.value, d = w4(t), summe = (this.lampen ??= new Float32Array(BREITE * HOEHE * 3)).fill(0), c = new Color();
    for (const g of f.gebaeude) {
      if (g.typ === 'band' || !(g.arbeitet || g.typ === 'kapsel')) continue;
      const m = this.merker.get(g);
      if (!m) continue;
      for (const [lx, lz, r, ton] of modell(g.typ as Exclude<Typ, 'band'>, f.id).lampen) {
        c.set(ton).lerp(WARM, 0.3);
        const X = m.x + lx, Y = m.y + lz, R = r * 1.25;
        for (let y = Math.max(NORD, Math.floor(Y - R)); y <= Math.min(SUED - 1, Y + R); y++) for (let x = Math.floor(X - R); x <= X + R; x++) {
          const q = klemme(1 - Math.hypot(x + 0.5 - X, y + 0.5 - Y) / R), k = q * q * 0.75, n = feld(x, y) * 3;
          if (k > 0) { summe[n] += c.r * k; summe[n + 1] += c.g * k; summe[n + 2] += c.b * k; }
        }
      }
    }
    // Alpha: festgetretener Boden rund um alles Gebaute.
    for (let n = 3; n < d.length; n += 4) d[n] = 0;
    for (const g of f.gebaeude) {
      const s = GEBAEUDE[g.typ].groesse, band = g.typ === 'band';
      for (let j = -1; j <= s; j++) for (let i = -1; i <= s; i++) {
        const y = g.y + j;
        if (y < NORD || y >= SUED) continue;
        const n = feld(g.x + i, y) * 4 + 3, innen = i >= 0 && j >= 0 && i < s && j < s;
        d[n] = Math.max(d[n], innen ? (band ? 190 : 255) : band ? 40 : 120);
      }
    }
    for (let n = 0; n < BREITE * HOEHE; n++) for (let k = 0; k < 3; k++) d[n * 4 + k] = 255 * (1 - Math.exp(-summe[n * 3 + k]));
    t.needsUpdate = true;
  }
  private lampen?: Float32Array;

  private wetterZeit = 0;
  private wettern(): void {
    const k = this.kamera, u = this.wetter.u, weite = klemme(k.d * 1.1, 12, 34);
    this.wetter.netz.visible = !this.ruhig && k.d < 90;
    (u.uMitte.value as Vector3).copy(k.mitte); (u.uOst.value as Vector3).copy(k.ost); (u.uAuf.value as Vector3).copy(k.auf); (u.uSued.value as Vector3).copy(k.sued);
    u.uLauf.value = (u.uLauf.value as number) + (this.zeit - this.wetterZeit) * (1 + this.f.sturm * 5); this.wetterZeit = this.zeit;
    u.uWeg.value = [k.x, k.y]; u.uWeite.value = weite; u.uSicht.value = klemme((90 - k.d) / 40); u.uSturm.value = this.f.sturm; u.uTag.value = this.f.lichtBei(k.x); u.uHoch.value = this.buehne.maler.domElement.height * 1.4;
  }

  dispose(): void {
    for (const s of [...this.scharen.values(), ...this.erz, ...this.zier, ...this.klein, this.platten]) s.dispose();
    this.leben.dispose(); this.gelaende.dispose(); this.himmel.dispose(); this.dunst.dispose(); this.zeichen.dispose(); this.wetter.dispose(); this.w.dispose(); this.umgebung.dispose();
    this.kabel?.geometry.dispose();
    for (const m of Object.values(this.stoffe)) m.dispose();
    this.sonne.shadow.map?.dispose();
  }
}

/** Verästelter Blitz vom Boden bis in die Wolken. */
function blitzform(nr: number): BufferGeometry {
  const b = new Former(false), ton = ['#cfe4ff', 0.3, 0, 7] as const, ast = (x: number, y: number, z: number, hoch: number, n: number, d: number, start: number) => {
    for (let i = 0; i < n; i++) {
      const X = x + (wuerfel(i, start, nr) - 0.5) * hoch * 1.1, Y = y + hoch, Z = z + (wuerfel(i, start + 7, nr) - 0.5) * hoch * 1.1;
      b.stab([x, y, z], [X, Y, Z], d, ton, d * 0.9, 4);
      if (d > 0.03 && i > 2 && wuerfel(i, start + 3, nr) > 0.62) ast(X, Y, Z, -hoch * 0.6, 4, d * 0.45, start + i * 11);
      x = X; y = Y; z = Z;
    }
  };
  ast(0, 0, 0, 1.3, 15, 0.055, 5);
  return b.fertig().teile[0].geo;
}
const weich2 = (t: number) => t * t * (3 - 2 * t);
const w4 = (t: { image: { data: unknown } }) => t.image.data as Uint8Array;
/** Ort und Drehung einer Ware auf dem Band, in der Kurve auf einem Bogen. Feldmitte ist 0. */
function aufKurve(von: Richtung, nach: Richtung, pos: number): [number, number, number] {
  const [ax, ay] = RICHTUNGEN[von], [bx, by] = RICHTUNGEN[nach], p = klemme(pos);
  if ((von + nach) % 2 === 0) { const t = p - 0.5; return [bx * t, by * t, -Math.atan2(by, bx)]; }
  // Mittelpunkt des Bogens ist die Ecke zwischen den beiden Seiten.
  const w = (p * Math.PI) / 2, c = Math.cos(w), s = Math.sin(w), x = (ax + bx) / 2 - (bx / 2) * c - (ax / 2) * s, y = (ay + by) / 2 - (by / 2) * c - (ay / 2) * s;
  return [x, y, -Math.atan2(by * s - ay * c, bx * s - ax * c)];
}

/** Beton auf Feldern, die einmal Wasser oder Lava waren. */
function betonstoff(w: Umwelt) {
  return stoff(w, {
    name: 'beton', uniforms: { tB: { value: textur('beton') }, tBn: { value: textur('beton-n') } },
    vertexKopf: 'varying vec3 vObj, vObjN; varying mat3 vDreh;', vertex: 'vObj = position; vObjN = normal; vDreh = normalMatrix * mat3(instanceMatrix);',
    fragmentKopf: 'varying vec3 vObj, vObjN; varying mat3 vDreh; uniform sampler2D tB, tBn; vec2 bOrt;',
    farbe: 'bOrt = abs(vObjN.y) > .6 ? vObj.xz : abs(vObjN.x) > .5 ? vObj.zy : vObj.xy; bOrt = bOrt * .245 + .125 + floor(kartenort(vPlanet) * vec2(300., 68.)) * .25; diffuseColor.rgb = texture2D(tB, bOrt).rgb * .92;',
    rauheit: 'roughnessFactor = .92;', neigung: 'if (vObjN.y > .6) { vec2 n = texture2D(tBn, bOrt).rg * 2. - 1.; normal = normalize(normal + vDreh * vec3(n.x, 0., n.y) * .7); }',
  });
}
