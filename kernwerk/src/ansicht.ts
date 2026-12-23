import { GEBAEUDE, METEOR, PLANETEN, bodenschatz } from './daten';
import type { Belag } from './boden';
import type { Typ } from './daten';
import { maleBoden, maleGlut, maleWege } from './bilder';
import { maleErze } from './erzbilder';
import { Gelaende } from './gelaende';
import { FARBEN as C, TAU, aufBand, dampf, dot, klemme, maleBand, mix, rr, zeichneWare } from './figuren';
import { FIGUREN, bildname, maleDrohne } from './gebaeudebilder';
import { DEKO_ARTEN, DEKO_FORMEN, hatDeko, hatHaus, maleBelag, maleDeko, maleHaus, maleKrater, maleKraterglut, maleNachtlicht, maleSchatten } from './bilder3d';
import { Trupp } from './roboter';
import { maleFunken, maleSchwaden } from './schwaden';
import type { Stift } from './figuren';
import { MASTEN, PUMPEN, felder } from './fabrik';
import type { Fabrik, Gebaeude, Mastort, Richtung } from './fabrik';
import { BREITE, HOEHE, RAND_X, RAND_Y, drin, feld, zufall } from './karte';

export const FELD = 48;

/** Kamera in Feldern. Die Karte füllt immer das ganze Fenster. */
export class Kamera {
  x = BREITE / 2;
  y = HOEHE / 2;
  zoom = 1;
  /** Anteil der Landschaft um die Karte, den man sehen darf. 0, wenn es dort keinen gemalten Boden gibt. */
  rand = 1;

  begrenze() {
    const rx = RAND_X * this.rand, ry = RAND_Y * this.rand;
    this.zoom = klemme(this.zoom, Math.max(innerWidth / ((BREITE + 2 * rx) * FELD), innerHeight / ((HOEHE + 2 * ry) * FELD), 0.3), 2.4);
    const a = innerWidth / 2 / FELD / this.zoom, b = innerHeight / 2 / FELD / this.zoom;
    this.x = klemme(this.x, a - rx, BREITE + rx - a);
    this.y = klemme(this.y, b - ry, HOEHE + ry - b);
  }
  welt(px: number, py: number): [number, number] {
    return [this.x + (px - innerWidth / 2) / FELD / this.zoom, this.y + (py - innerHeight / 2) / FELD / this.zoom];
  }
  zoomeUm(faktor: number, px: number, py: number) {
    const vorher = this.welt(px, py);
    this.zoom *= faktor;
    this.begrenze();
    const nachher = this.welt(px, py);
    this.x += vorher[0] - nachher[0];
    this.y += vorher[1] - nachher[1];
    this.begrenze();
  }
}

/** Schlanke Gebäude werfen nur einen schmalen Schatten. */
const SCHMAL: ReadonlySet<Typ> = new Set<Typ>(['wind', 'mast', 'laterne']);

let wolken: HTMLCanvasElement | null = null;
/** Nahtlose Kachel aus weichen Flecken für die Wolkenschatten. */
function wolkenbild(): HTMLCanvasElement {
  if (wolken) return wolken;
  const n = 256, x = (wolken = Object.assign(document.createElement('canvas'), { width: n, height: n })).getContext('2d')!, rnd = zufall(77);
  for (let k = 0; k < 9; k++) {
    const cx = rnd() * n, cy = rnd() * n;
    for (let i = 0; i < 9; i++) {
      const r = 14 + rnd() * 30, px = cx + (rnd() - 0.5) * 90, py = cy + (rnd() - 0.5) * 46;
      for (const u of [-n, 0, n]) for (const v of [-n, 0, n]) {
        const g = x.createRadialGradient(px + u, py + v, 0, px + u, py + v, r);
        g.addColorStop(0, '#140c2450'); g.addColorStop(0.6, '#140c2426'); g.addColorStop(1, '#140c2400');
        x.fillStyle = g; x.fillRect(px + u - r, py + v - r, r * 2, r * 2);
      }
    }
  }
  return wolken;
}

/** Weicher, warmer Lichtfleck. */
function scheinbild(): HTMLCanvasElement {
  const c = document.createElement('canvas'), x = c.getContext('2d')!;
  c.width = c.height = 128;
  const g = x.createRadialGradient(64, 64, 0, 64, 64, 64);
  for (const [t, a] of [[0, 1], [0.25, 0.7], [0.5, 0.32], [0.75, 0.09], [1, 0]]) g.addColorStop(t, `rgba(255,192,112,${a})`);
  x.fillStyle = g;
  x.fillRect(0, 0, 128, 128);
  return c;
}

/** Teil eines Bauplans, relativ zur Ecke oben links. */
export interface Planteil { typ: Typ; x: number; y: number; richtung: Richtung; wahl?: Gebaeude['wahl']; rolle?: Gebaeude['rolle']; ziel?: string }
export interface Vorschau { typ: Typ; x: number; y: number; richtung: Richtung; frei: boolean; wahl?: Gebaeude['wahl']; rolle?: Gebaeude['rolle'] }
export interface Bild { gewaehlt: Gebaeude | null; abriss: Gebaeude | null; vorschau: Vorschau[]; auswahl: [number, number, number, number] | null; /** Umkreise aller Strommasten zeigen. */ netz: boolean; /** Namensschilder auf den Vorkommen. */ namen?: boolean; raster: boolean; /** Feld unter dem Bodenpinsel. */ pinsel?: [number, number] | null; uhr: number }

/** Staub beim Bauen, Abreißen und Einschlagen. */
interface Wolke { x: number; y: number; r: number; seit: number; farbe?: string }

const fugen: Record<number, HTMLCanvasElement> = {};
/** Weicher Schatten, in dem ein Gebäude von s mal s Feldern steht, mit einem halben Feld Rand. */
function fuge(s: number): HTMLCanvasElement {
  if (fugen[s]) return fugen[s];
  const D = 48, w = (s + 1) * D, c = Object.assign(document.createElement('canvas'), { width: w, height: w }), y = c.getContext('2d')!, d = y.createImageData(w, w);
  for (let j = 0; j < w; j++) for (let i = 0; i < w; i++) {
    const weg = (p: number) => Math.max(0, Math.abs((p + 0.5) / D - (s + 1) / 2) - s / 2 + 0.08), t = Math.max(0, 1 - Math.hypot(weg(i), weg(j)) / 0.42), k = (j * w + i) * 4;
    d.data[k] = 20; d.data[k + 1] = 8; d.data[k + 2] = 34;
    // Etwas Rauschen verhindert sichtbare Stufen im Verlauf.
    d.data[k + 3] = Math.max(0, 118 * t * t * (3 - 2 * t) * (0.6 + 0.4 * t) + (t > 0 ? Math.random() - 0.5 : 0) * 2);
  }
  y.putImageData(d, 0, 0);
  return (fugen[s] = c);
}

export class Ansicht {
  private wolken: Wolke[] = [];
  /** Frisch gebaute Gebäude wachsen kurz aus dem Boden. */
  private readonly jung = new Map<Gebaeude, number>();
  private gelaende: Gelaende | null;
  /** Nur ohne WebGL 2: der fertig gemalte, unbewegte Boden. */
  private boden: HTMLCanvasElement | null = null;
  /** Flussbreite, mit der das Standbild gemalt wurde. */
  private bodenWeite = 0;
  private readonly erze: HTMLCanvasElement;
  private readonly glut: HTMLCanvasElement;
  /** Licht je Bildschirmstelle in Viertelauflösung: Mondlicht, dazu jede Lampe. */
  private readonly lichtbild = document.createElement('canvas');
  /** Schattenwurf und Nachtlicht der 3D-Bilder in halber Auflösung, dazu ein kleines Bild für den Lichthof. */
  private readonly schattenbild = document.createElement('canvas');
  private readonly leuchtbild = document.createElement('canvas');
  private readonly hof = document.createElement('canvas');
  /** Felsen und Pflanzen auf freiem Grund: Feld, Art, Form, Versatz und Größe. */
  private readonly deko: { x: number; y: number; art: number; form: number; u: number; v: number; z: number; abstand: number }[] = [];
  private readonly schein = scheinbild();
  private readonly flocken = Array.from({ length: 70 }, () => [Math.random(), Math.random(), 0.5 + Math.random()]);

  /** Mitte jedes zusammenhängenden Vorkommens. */
  private readonly vorkommen: { x: number; y: number; name: string; farbe: string }[] = [];
  readonly trupp: Trupp;
  constructor(private readonly f: Fabrik, private readonly kamera: Kamera, private readonly ruhig: boolean) {
    this.gelaende = Gelaende.lade(f.karte);
    this.erze = maleErze(f.karte);
    this.glut = maleGlut(f.karte);
    const rnd = zufall(301 + f.karte.system * 17 + f.id.length * 5), [ka, kb] = f.karte.kapsel;
    for (let y = 0; y < HOEHE; y++) for (let x = 0; x < BREITE; x++) {
      // Felsen stehen in Grüppchen, dazwischen bleibt Platz.
      const dicht = Math.sin(x * 0.42 + 1.3) + Math.sin(y * 0.55 + x * 0.21) + Math.sin((x - y) * 0.33 + 2), [p, art, form, u, v, z] = Array.from({ length: 6 }, rnd);
      if (p > 0.05 + Math.max(0, dicht) * 0.11 || f.karte.erz(x, y) || Math.hypot(x - ka - 0.5, y - kb - 0.5) < 3) continue;
      this.deko.push({ x, y, art: Math.floor(art * DEKO_ARTEN), form: Math.floor(form * DEKO_FORMEN), u: (u - 0.5) * 0.5, v: (v - 0.5) * 0.4, z: 0.7 + z * z * 0.7, abstand: f.karte.abstand(x, y) });
    }
    this.trupp = new Trupp(f, new Set(this.deko.map((d) => feld(d.x, d.y))));
    // Auch jenseits der Karte liegen Felsen, dort kann aber niemand hin.
    for (let y = -RAND_Y; y < HOEHE + RAND_Y; y++) for (let x = -RAND_X; x < BREITE + RAND_X; x++) {
      const [p, art, form, u, v, z] = Array.from({ length: 6 }, rnd);
      if (drin(x, y) || p > 0.13) continue;
      const nah = Math.min(...f.karte.lauf.flatMap((w) => w.map(([a, b]) => Math.hypot(a - x - 0.5, b - y - 0.5))));
      this.deko.push({ x, y, art: Math.floor(art * DEKO_ARTEN), form: Math.floor(form * DEKO_FORMEN), u: (u - 0.5) * 0.5, v: (v - 0.5) * 0.4, z: 0.8 + z * z * 0.9, abstand: nah });
    }
    this.deko.sort((a, b) => a.y - b.y);
    const gesehen = new Set<number>();
    for (let y = 0; y < HOEHE; y++) for (let x = 0; x < BREITE; x++) {
      const art = f.karte.erz(x, y), feld0: [number, number][] = [[x, y]];
      if (!art || gesehen.has(feld(x, y))) continue;
      gesehen.add(feld(x, y));
      for (const [a, b] of feld0) for (const [c, d] of [[a + 1, b], [a - 1, b], [a, b + 1], [a, b - 1]]) if (f.karte.erz(c, d) === art && !gesehen.has(feld(c, d))) { gesehen.add(feld(c, d)); feld0.push([c, d]); }
      const mitte = (k: 0 | 1) => feld0.reduce((s, p) => s + p[k], 0) / feld0.length + 0.5;
      this.vorkommen.push({ x: mitte(0), y: mitte(1), name: bodenschatz(f.id, art).name, farbe: PLANETEN[f.id].farben[art][1] });
    }
  }

  /** Felsen und Pflanzen auf allen Feldern, die noch frei sind. */
  private natur(x: Stift, sicht: Gebaeude[], ax: number, ay: number, bx: number, by: number) {
    if (!hatDeko()) return;
    const belegt = new Set<number>();
    for (const g of sicht) for (const [a, b] of felder(g.typ, g.x, g.y)) belegt.add(feld(a, b));
    const m = this.f.meteor;
    for (const d of this.deko) {
      if (d.x + 2 < ax || d.x - 1 > bx || d.y + 1 < ay || d.y - 1 > by || d.abstand < this.f.wegBreite + 0.75 || (drin(d.x, d.y) && (belegt.has(feld(d.x, d.y)) || this.f.belag.has(feld(d.x, d.y)))) || (m && m.x === d.x && m.y === d.y)) continue;
      maleDeko(x, this.f.id, d.art, d.form, d.x + 0.5 - 0.5 * d.z + d.u, d.y + 0.55 - 0.55 * d.z + d.v, d.z);
    }
  }

  /** Namensschild auf jedem Vorkommen, bei jeder Vergrößerung gleich groß. */
  private schilder(x: Stift) {
    const e = 1 / (FELD * this.kamera.zoom);
    x.font = `500 ${15 * e}px Rubik,sans-serif`; x.textAlign = 'left'; x.textBaseline = 'middle';
    for (const v of this.vorkommen) {
      const w = x.measureText(v.name).width + 34 * e, a = v.x - w / 2, b = v.y - 14 * e;
      x.fillStyle = '#1b1524e0'; x.beginPath(); x.roundRect(a, b, w, 28 * e, 8 * e); x.fill();
      x.fillStyle = v.farbe; x.beginPath(); x.arc(a + 14 * e, v.y, 5 * e, 0, TAU); x.fill();
      x.fillStyle = '#fff'; x.fillText(v.name, a + 24 * e, v.y + e);
    }
  }

  private rahmenbild?: HTMLCanvasElement;
  /** Dämpft die Landschaft außerhalb der Karte, damit klar ist, wo gebaut werden kann. */
  private umland(x: Stift, ax: number, ay: number, bx: number, by: number) {
    if (ax > 0 && ay > 0 && bx < BREITE && by < HOEHE) return;
    const D = 8, B = (BREITE + 2 * RAND_X) * D, H = (HOEHE + 2 * RAND_Y) * D;
    if (!this.rahmenbild) {
      const c = (this.rahmenbild = Object.assign(document.createElement('canvas'), { width: B, height: H })), y = c.getContext('2d')!, d = y.createImageData(B, H);
      for (let j = 0; j < H; j++) for (let i = 0; i < B; i++) {
        const u = (i + 0.5) / D - RAND_X, v = (j + 0.5) / D - RAND_Y, weg = Math.hypot(Math.max(0, -u, u - BREITE), Math.max(0, -v, v - HOEHE)), k = (j * B + i) * 4;
        d.data[k] = 22; d.data[k + 1] = 14; d.data[k + 2] = 34;
        d.data[k + 3] = weg ? 255 * Math.min(0.72, 0.24 + weg * 0.055) : 0;
      }
      y.putImageData(d, 0, 0);
    }
    x.drawImage(this.rahmenbild, -RAND_X, -RAND_Y, BREITE + 2 * RAND_X, HOEHE + 2 * RAND_Y);
    x.strokeStyle = '#fff3'; x.lineWidth = 1.5 / (FELD * this.kamera.zoom); x.setLineDash([0.4, 0.4]); x.strokeRect(0, 0, BREITE, HOEHE); x.setLineDash([]);
  }

  /** Zeigt, dass hier gerade gebaut oder abgerissen wurde. */
  staube(x: number, y: number, groesse: number, neu?: Gebaeude) {
    if (this.ruhig) return;
    const jetzt = performance.now();
    this.wolken.push({ x: x + groesse / 2, y: y + groesse / 2, r: groesse * 0.6, seit: jetzt });
    if (neu) this.jung.set(neu, jetzt);
  }

  private haus(x: Stift, g: Gebaeude) {
    const seit = this.jung.get(g), figur = FIGUREN[g.typ as keyof typeof FIGUREN], s = GEBAEUDE[g.typ].groesse;
    x.save();
    x.translate(g.x, g.y);
    if (seit !== undefined) {
      const q = (performance.now() - seit) / 260;
      if (q >= 1) this.jung.delete(g);
      else { const z = 1 + 0.35 * Math.sin(q * Math.PI) * (1 - q) - 0.5 * (1 - q) ** 2; x.translate(s / 2, s); x.scale(2 - z, z); x.translate(-s / 2, -s); }
    }
    figur.male(x, g.uhr, g.x * 1.7 + g.y, this.f.id, g);
    x.restore();
  }

  private staubwolken(x: Stift) {
    const jetzt = performance.now();
    this.wolken = this.wolken.filter((w) => jetzt - w.seit < 700);
    for (const w of this.wolken) {
      const q = (jetzt - w.seit) / 700;
      for (let k = 0; k < 7; k++) { const a = (k / 7) * TAU + w.x, d = w.r * (0.75 + q * 0.9); dampf(x, w.x + Math.cos(a) * d, w.y + Math.sin(a) * d * 0.7 + w.r * 0.2, w.r * (0.3 + q * 0.3), 0.8 * (1 - q)); }
    }
  }

  private eingeschlagen: object | null = null;
  /** Der Meteorit: erst ein Feuerschweif am Himmel, dann ein Krater mit glühenden Brocken. */
  private meteorit(x: Stift, uhr: number) {
    const m = this.f.meteor;
    if (!m) return;
    const a = m.x + 0.5, b = m.y + 0.5, vor = METEOR.flug - m.t;
    if (vor > 0) {
      const h = vor * 9;
      x.fillStyle = `rgba(20,8,30,${0.4 * (1 - vor / METEOR.flug)})`; x.beginPath(); x.ellipse(a, b, 0.7, 0.4, 0, 0, TAU); x.fill();
      for (let k = 14; k >= 0; k--) dot(x, a + h * 0.7 + k * 0.17, b - h - k * 0.25, 0.42 - k * 0.022, k > 8 ? '#d9421f55' : k > 3 ? '#ff8a34aa' : '#ffd873');
      dot(x, a + h * 0.7, b - h, 0.3, '#fff3cf');
      return;
    }
    if (this.eingeschlagen !== m) {
      this.eingeschlagen = m;
      if (-vor < 1) for (const r of [0.6, 1.2]) this.wolken.push({ x: a, y: b, r, seit: performance.now() });
    }
    const heiss = klemme(1 + vor / 40), puls = 0.5 + 0.5 * Math.sin(uhr * 4);
    const gemalt = maleKrater(x, a, b, heiss * (0.8 + 0.2 * puls));
    if (!gemalt) {
      x.fillStyle = 'rgba(24,10,30,.55)'; x.beginPath(); x.ellipse(a, b + 0.05, 0.95, 0.68, 0, 0, TAU); x.fill();
      x.fillStyle = 'rgba(12,4,18,.6)'; x.beginPath(); x.ellipse(a, b + 0.1, 0.68, 0.46, 0, 0, TAU); x.fill();
      for (const [u, v, r] of [[-0.3, 0.12, 0.2], [0.32, 0.16, 0.17], [0.02, -0.02, 0.3], [0.12, 0.3, 0.13]]) {
        dot(x, a + u, b + v + 0.05, r, '#2a1c30'); dot(x, a + u, b + v, r, '#6b5a72'); dot(x, a + u - r * 0.25, b + v - r * 0.3, r * 0.5, '#9a86a3');
        dot(x, a + u + r * 0.2, b + v + r * 0.15, r * 0.45, `rgba(255,150,60,${0.35 + 0.6 * heiss})`);
      }
    }
    x.strokeStyle = `rgba(255,214,90,${0.45 + 0.5 * puls})`; x.lineWidth = 0.07; x.beginPath(); x.ellipse(a, b + 0.05, 1.12 + 0.1 * puls, (gemalt ? 1.1 : 0.78) + 0.08 * puls, 0, 0, TAU); x.stroke();
  }

  male(x: Stift, dpr: number, b: Bild) {
    const { f, kamera: k } = this;
    const z = FELD * k.zoom * dpr;
    x.setTransform(z, 0, 0, z, (innerWidth / 2) * dpr - k.x * z, (innerHeight / 2) * dpr - k.y * z);
    this.untergrund(x, dpr, b.uhr);
    const [ax, ay] = k.welt(-60, -60), [bx, by] = k.welt(innerWidth + 60, innerHeight + 110);
    this.belaege(x, ax, ay, bx, by);
    if (b.raster) this.raster(x, f.id === 'lava');
    if (b.pinsel) { x.strokeStyle = '#fff'; x.lineWidth = 0.06; x.strokeRect(b.pinsel[0], b.pinsel[1], 1, 1); }

    const sicht = f.gebaeude.filter((g) => g.x + 2 > ax && g.x < bx && g.y + 2 > ay && g.y - 1 < by);
    const flach = (g: Gebaeude) => g.typ === 'band' || g.typ === 'tunnel';
    const baender = sicht.filter((g) => g.typ === 'band'), tunnel = sicht.filter((g) => g.typ === 'tunnel');
    const haeuser = sicht.filter((g) => !flach(g)).sort((p, q) => p.y + GEBAEUDE[p.typ].groesse - q.y - GEBAEUDE[q.typ].groesse);

    for (const g of baender) this.amOrt(x, g.x, g.y, () => maleBand(x, g.richtung, f.zulauf(g), (g.waren[0]?.pos ?? 0) >= 1 ? 0 : b.uhr));
    for (const g of tunnel) this.amOrt(x, g.x, g.y, () => FIGUREN.tunnel.male(x, 0, 0, f.id, g));
    for (const g of [...baender, ...tunnel])
      for (const w of g.waren) {
        // Im Tunnel sieht man nur das Stück vor dem Eingang und hinter dem Ausgang.
        if (g.typ === 'tunnel' && (g.rolle === 'ein' ? w.pos > 0.45 : w.pos < 0.55)) continue;
        const [u, v] = aufBand(w.von, g.richtung, w.pos);
        zeichneWare(x, w.ware, g.x + u, g.y + v, g.x + g.y, f.id, w.ware === 'rohr' ? 0.62 : 1);
      }
    this.natur(x, sicht, ax, ay, bx, by);
    this.umland(x, ax, ay, bx, by);
    if (f.w.ponton || f.anzahl('magma')) this.pontons(x, haeuser);
    if (!this.ruhig) { this.trupp.takt(b.uhr); this.trupp.male(x); }
    this.schatten(x, haeuser);
    const flug = f.meteor && f.meteor.t < METEOR.flug;
    if (!flug) this.meteorit(x, b.uhr);
    for (const g of haeuser) this.haus(x, g);
    const wind = f.unwetter > 0 ? 2.6 : 0.8;
    if (!this.ruhig) for (const g of haeuser) maleSchwaden(x, g, wind, k.zoom < 0.7);
    this.staubwolken(x);
    this.drohnen(x, b.uhr);
    if (!this.ruhig) this.wolkenschatten(x, ax, ay, bx, by, b.uhr);
    this.licht(x, haeuser);
    if (flug) this.meteorit(x, b.uhr);
    else if (f.meteor) maleKraterglut(x, f.meteor.x + 0.5, f.meteor.y + 0.5, klemme(1 - (f.meteor.t - METEOR.flug) / 90) * (0.75 + 0.25 * Math.sin(b.uhr * 4)));
    this.marken(x, haeuser, b.uhr);
    if (b.namen) this.schilder(x);
    if (b.netz) this.umkreise(x, b.vorschau.filter((v) => MASTEN.has(v.typ)));
    if (b.gewaehlt) this.rahmen(x, b.gewaehlt, '#fff');
    if (b.abriss) this.rahmen(x, b.abriss, '#ff4a35');
    for (const v of b.vorschau) this.geist(x, v);
    if (b.auswahl) { x.strokeStyle = '#fff'; x.lineWidth = 0.08; x.setLineDash([0.3, 0.2]); x.strokeRect(...b.auswahl); x.setLineDash([]); }

    x.setTransform(dpr, 0, 0, dpr, 0, 0);
    if (f.unwetter > 0) this.unwetter(x, f.unwetter, this.ruhig ? 0 : b.uhr);
    if (f.id === 'eis' && f.licht < 0.4) this.polarlicht(x, 1 - f.licht * 2.5, this.ruhig ? 0 : b.uhr);
    if (!this.ruhig) this.wetter(x, b.uhr);
  }

  /** Bodenbeläge, am Rand mit einem weichen Schatten vom Gelände abgesetzt. */
  private belaege(x: Stift, ax: number, ay: number, bx: number, by: number) {
    const { belag } = this.f, hier: [number, number, Belag][] = [];
    if (!belag.size) return;
    for (let b = Math.max(0, Math.floor(ay)); b < Math.min(HOEHE, by); b++) for (let a = Math.max(0, Math.floor(ax)); a < Math.min(BREITE, bx); a++) {
      const art = belag.get(feld(a, b));
      if (art) hier.push([a, b, art]);
    }
    x.fillStyle = '#160e1c26';
    for (const r of [0.16, 0.1, 0.05]) { x.beginPath(); for (const [a, b] of hier) x.rect(a - r, b - r * 0.6, 1 + 2 * r, 1 + r * 2.2); x.fill(); }
    for (const [a, b, art] of hier) maleBelag(x, art, a, b);
  }

  /** Große, weiche Wolkenschatten ziehen bei Tag über die Landschaft. */
  private wolkenschatten(x: Stift, ax: number, ay: number, bx: number, by: number, uhr: number) {
    const staerke = Math.min(1, this.f.licht * 1.4 - 0.4) * { eis: 0.2, lava: 0.3, wueste: 0.12, salz: 0.16 }[this.f.id];
    if (staerke <= 0.01) return;
    const W = 26, dx = (uhr * 0.35) % W, dy = (uhr * 0.12) % W, alt = x.globalAlpha;
    x.globalAlpha = staerke;
    for (let b = Math.floor((ay - dy) / W) * W + dy; b < by; b += W) for (let a = Math.floor((ax - dx) / W) * W + dx; a < bx; a += W) x.drawImage(wolkenbild(), a, b, W, W);
    x.globalAlpha = alt;
  }

  /** Stahlplatten unter allem, was auf Wasser oder Lava steht. */
  private pontons(x: Stift, haeuser: Gebaeude[]) {
    for (const g of haeuser) {
      const s = GEBAEUDE[g.typ].groesse;
      if (PUMPEN.has(g.typ) || g.typ === 'solarteich' || !felder(g.typ, g.x, g.y).some(([a, b]) => this.f.gesperrt(a, b))) continue;
      x.fillStyle = '#4b4452'; rr(x, g.x - 0.06, g.y + 0.02, s + 0.12, s + 0.1, 0.1); x.fill();
      x.fillStyle = '#8d8697'; rr(x, g.x - 0.06, g.y - 0.06, s + 0.12, s + 0.1, 0.1); x.fill();
    }
  }

  private drohnen(x: Stift, uhr: number) {
    for (const g of this.f.gebaeude) {
      if (!g.flug) continue;
      const fl = g.flug, q = klemme(fl.t / fl.dauer) * 2, t = q > 1 ? 2 - q : q;
      const a = mix(g.x, fl.x, t) + 1, b = mix(g.y, fl.y, t) + 0.86, hoch = Math.min(1, t * 6, (1 - t) * 6 + (q > 1 ? 0.2 : 0)) * 0.9;
      x.fillStyle = '#0003'; x.beginPath(); x.ellipse(a + 0.3, b + 0.3, 0.35, 0.2, 0, 0, TAU); x.fill();
      maleDrohne(x, a, b - hoch, uhr + 1);
      if (!fl.da) zeichneWare(x, fl.ware, a, b - hoch + 0.3, 0, this.f.id);
    }
  }

  private amOrt(x: Stift, a: number, b: number, male: () => void) { x.save(); x.translate(a, b); male(); x.restore(); }

  private raster(x: Stift, lava: boolean) {
    x.strokeStyle = lava ? '#fff2' : '#1d3b4f2e';
    x.lineWidth = 0.03;
    x.beginPath();
    for (let a = 0; a <= BREITE; a++) { x.moveTo(a, 0); x.lineTo(a, HOEHE); }
    for (let a = 0; a <= HOEHE; a++) { x.moveTo(0, a); x.lineTo(BREITE, a); }
    x.stroke();
  }

  private get sonne(): number {
    // Die Bilder sind von links oben beleuchtet. Darum fällt jeder Schatten nach rechts und wird nur kürzer und länger.
    return 0.75 + 0.42 * klemme(Math.tan(klemme((this.f.tageszeit - 0.5) * TAU * 0.55, -1.1, 1.1)), -1.5, 1.5);
  }

  private static feinheit = 1;
  private static takte = 0;
  private static summe = 0;
  private static zuletzt = 0;
  /** Schafft der Rechner keine 45 Bilder je Sekunde, wird der Boden gröber gemalt. */
  private guete(): number {
    const A = Ansicht, jetzt = performance.now();
    // Lange Lücken stammen von einem Tab im Hintergrund oder einem anderen Fenster im Spiel, nicht vom Zeichnen.
    if (jetzt - A.zuletzt < 500) { A.summe += jetzt - A.zuletzt; A.takte++; }
    A.zuletzt = jetzt;
    if (A.takte >= 60) {
      const schnitt = A.summe / A.takte;
      if (schnitt > 60 && A.feinheit < 0.6) Gelaende.halteAn();
      else if (schnitt > 22) A.feinheit = Math.max(0.4, A.feinheit * (schnitt > 60 ? 0.5 : 0.75));
      A.takte = A.summe = 0;
    }
    return A.feinheit;
  }

  /** Boden, Fluss und Vorkommen. */
  private untergrund(x: Stift, dpr: number, uhr: number) {
    const { f, kamera: k } = this;
    if (this.gelaende && !this.gelaende.ok) this.gelaende = Gelaende.lade(f.karte);
    if (k.rand !== +!!this.gelaende) { k.rand = +!!this.gelaende; k.begrenze(); }
    if (this.gelaende && Gelaende.still) {
      // Der Fluss ändert mit der Bohrtiefe seine Breite. Ein neues Bild lohnt erst ab einem sichtbaren Unterschied.
      if (!this.boden || Math.abs(this.bodenWeite - f.wegBreite) > 0.08) { this.boden = this.gelaende.standbild(f.wegBreite); this.bodenWeite = f.wegBreite; }
      x.drawImage(this.boden, -RAND_X, -RAND_Y, BREITE + 2 * RAND_X, HOEHE + 2 * RAND_Y);
    } else if (this.gelaende) {
      const fein = this.guete();
      // Bei sehr feinen Bildschirmen reicht für den weichen Boden etwas weniger Auflösung.
      const d = Math.min(dpr, 1.5) * fein, bild = this.gelaende.male({ x: k.x, y: k.y, jeFeld: FELD * k.zoom * d, breite: Math.round(innerWidth * d), hoehe: Math.round(innerHeight * d) }, this.ruhig ? 0 : uhr, f.wegBreite, f.licht, [-this.sonne, -0.62, 1.05]);
      const b = innerWidth / FELD / k.zoom, h = innerHeight / FELD / k.zoom;
      x.drawImage(bild, k.x - b / 2, k.y - h / 2, b, h);
    } else {
      this.boden ??= maleBoden(f.karte);
      x.drawImage(this.boden, 0, 0, BREITE, HOEHE);
      maleWege(x, f.karte, f.wegBreite);
    }
    x.drawImage(this.erze, 0, 0, BREITE, HOEHE);
  }

  /** Dunkle Fuge rund um jedes Gebäude und ein Schatten, der mit der Sonne wandert. */
  private schatten(x: Stift, haeuser: Gebaeude[]) {
    for (const g of haeuser) {
      const s = GEBAEUDE[g.typ].groesse;
      if (SCHMAL.has(g.typ)) x.drawImage(fuge(1), g.x - 0.05, g.y + 0.35, 1.1, 0.9);
      else x.drawImage(fuge(s), g.x - 0.5, g.y - 0.44, s + 1, s + 1);
    }
    const sx = this.sonne, k = this.kamera, b = innerWidth / FELD / k.zoom, hb = innerHeight / FELD / k.zoom, bild = this.schattenbild, y = bild.getContext('2d')!;
    const B = Math.ceil(innerWidth / 2), H = Math.ceil(innerHeight / 2), je = B / b;
    if (bild.width !== B || bild.height !== H) { bild.width = B; bild.height = H; }
    y.setTransform(1, 0, 0, 1, 0, 0); y.globalAlpha = 1; y.globalCompositeOperation = 'source-over';
    y.clearRect(0, 0, B, H);
    y.setTransform(je, 0, 0, je, -(k.x - b / 2) * je, -(k.y - hb / 2) * je);
    for (const g of haeuser) {
      const name = bildname(g.typ, g);
      if (hatHaus(name)) this.amOrt(y, g.x, g.y, () => maleSchatten(y, name, sx, je));
    }
    y.setTransform(1, 0, 0, 1, 0, 0); y.globalCompositeOperation = 'source-in'; y.fillStyle = '#1b0d2c'; y.fillRect(0, 0, B, H);
    x.globalAlpha = 0.12 + 0.46 * this.f.licht;
    x.drawImage(bild, k.x - b / 2, k.y - hb / 2, b, hb);
    x.globalAlpha = 1;
    x.fillStyle = `rgba(25,12,40,${0.1 + 0.26 * this.f.licht})`;
    x.beginPath();
    for (const g of haeuser) {
      if (hatHaus(bildname(g.typ, g))) continue;
      const h = FIGUREN[g.typ as keyof typeof FIGUREN].hoehe, s = GEBAEUDE[g.typ].groesse, schmal = SCHMAL.has(g.typ);
      const a = g.x + (schmal ? 0.42 : 0.1), c = g.y + (schmal ? 0.6 : 0.3), w = schmal ? 0.16 : s - 0.2, d = schmal ? 0.12 : s - 0.36, ox = h * sx, oy = h * 0.38;
      const p = ox > 0
        ? [[a, c], [a + w, c], [a + w + ox, c + oy], [a + w + ox, c + d + oy], [a + ox, c + d + oy], [a, c + d]]
        : [[a + w, c], [a + w, c + d], [a + w + ox, c + d + oy], [a + ox, c + d + oy], [a + ox, c + oy], [a, c]];
      p.forEach(([u, v], i) => (i ? x.lineTo(u, v) : x.moveTo(u, v)));
      x.closePath();
    }
    x.fill();
  }

  /** Bei Nacht wird alles dunkel bis auf das, was Lampen, Lava und heiße Spalten beleuchten. */
  private licht(x: Stift, haeuser: Gebaeude[]) {
    const { f, kamera: k, lichtbild: c } = this, li = f.licht, dunkel = 1 - li, daemmerung = klemme(1 - Math.abs(li - 0.45) * 2.6);
    const lava = f.id === 'lava', glut = f.glut ? 1 : 1 - 0.85 * f.anteilTiefe, b = innerWidth / FELD / k.zoom, h = innerHeight / FELD / k.zoom, ax = k.x - b / 2, ay = k.y - h / 2;
    const lampen = dunkel > 0.08 ? haeuser.filter((g) => g.arbeitet || g.typ === 'kapsel') : [];
    if (dunkel > 0.01 || daemmerung > 0) {
      const B = Math.ceil(innerWidth / 4), H = Math.ceil(innerHeight / 4), y = c.getContext('2d')!;
      if (c.width !== B || c.height !== H) { c.width = B; c.height = H; }
      y.setTransform(1, 0, 0, 1, 0, 0);
      y.globalCompositeOperation = 'source-over';
      y.globalAlpha = 1;
      const warm = [255, 206, 168];
      y.fillStyle = `rgb(${PLANETEN[f.id].nacht.map((n, i) => Math.round(mix(mix(255, n + 14, dunkel * 0.8), warm[i], daemmerung * 0.4)))})`;
      y.fillRect(0, 0, B, H);
      y.globalCompositeOperation = 'lighter';
      const m = B / b;
      y.setTransform(m, 0, 0, m, -ax * m, -ay * m);
      if (lava) { y.globalAlpha = dunkel * glut; y.drawImage(this.glut, -RAND_X, -RAND_Y, BREITE + 2 * RAND_X, HOEHE + 2 * RAND_Y); }
      for (const g of lampen) for (const [u, v, r] of FIGUREN[g.typ as keyof typeof FIGUREN].lampen) {
        const R = r * 1.9 + 0.9;
        y.globalAlpha = dunkel * 0.72;
        y.drawImage(this.schein, g.x + u - R, g.y + v + 0.25 - R, R * 2, R * 2);
      }
      const krater = f.meteor && f.meteor.t > METEOR.flug ? [[f.meteor.x + 0.5, f.meteor.y + 0.5, 1.7]] : [];
      for (const [u, v, r] of [...this.trupp.lichter(), ...krater]) { y.globalAlpha = dunkel * 0.7; y.drawImage(this.schein, u - r, v - r, r * 2, r * 2); }
      x.globalCompositeOperation = 'multiply';
      x.drawImage(c, ax, ay, b, h);
    }
    x.globalCompositeOperation = 'lighter';
    if (lava) { x.globalAlpha = (0.1 + dunkel * 0.3) * glut; x.drawImage(this.glut, -RAND_X, -RAND_Y, BREITE + 2 * RAND_X, HOEHE + 2 * RAND_Y); }
    if (lampen.length) this.leuchten(x, haeuser, dunkel, ax, ay, b, h);
    if (!this.ruhig) for (const g of haeuser) maleFunken(x, g);
    for (const g of lampen) for (const [u, v, r] of FIGUREN[g.typ as keyof typeof FIGUREN].lampen) {
      x.globalAlpha = dunkel * (hatHaus(g.typ) ? 0.16 : 0.3);
      x.drawImage(this.schein, g.x + u - r * 0.8, g.y + v - r * 0.8, r * 1.6, r * 1.6);
    }
    x.globalAlpha = 1;
    x.globalCompositeOperation = 'source-over';
  }

  /** Fenster, Glut und Lampen der 3D-Bilder. Gebäude weiter vorn verdecken das Licht dahinter. */
  private leuchten(x: Stift, haeuser: Gebaeude[], dunkel: number, ax: number, ay: number, b: number, h: number) {
    const c = this.leuchtbild, y = c.getContext('2d')!, B = Math.ceil(innerWidth * 0.75), H = Math.ceil(innerHeight * 0.75), je = B / b;
    if (c.width !== B || c.height !== H) { c.width = B; c.height = H; this.hof.width = Math.ceil(B / 10); this.hof.height = Math.ceil(H / 10); }
    y.setTransform(1, 0, 0, 1, 0, 0); y.globalAlpha = 1; y.globalCompositeOperation = 'source-over';
    y.clearRect(0, 0, B, H);
    for (const g of haeuser) {
      const name = bildname(g.typ, g);
      if (!hatHaus(name)) continue;
      y.setTransform(je, 0, 0, je, (g.x - ax) * je, (g.y - ay) * je);
      y.globalAlpha = 1; y.globalCompositeOperation = 'destination-out';
      maleHaus(y, name, g.uhr, je);
      if (!g.arbeitet && g.typ !== 'kapsel') continue;
      // Die Kessel des Tiefenkraftwerks sind groß und hell, mehrere davon würden sonst alles überstrahlen.
      y.globalAlpha = (0.9 + 0.1 * Math.sin(g.uhr * 5 + g.x * 3 + g.y)) * (g.typ === 'kraft' ? 0.5 : g.typ === 'fusion' ? 0.7 : 1);
      y.globalCompositeOperation = 'lighter';
      maleNachtlicht(y, name, je);
    }
    const z = this.hof.getContext('2d')!;
    z.clearRect(0, 0, this.hof.width, this.hof.height);
    z.imageSmoothingQuality = 'high';
    z.drawImage(c, 0, 0, this.hof.width, this.hof.height);
    // Volle Stärke würde helle Gehäuse zu weißen Flecken ausbrennen.
    x.globalAlpha = dunkel * 0.62;
    x.drawImage(c, ax, ay, b, h);
    x.globalAlpha = dunkel * 0.5;
    x.drawImage(this.hof, ax, ay, b, h);
    x.globalAlpha = 1;
  }

  /** Blinkendes Zeichen über Maschinen, denen Strom ganz fehlt oder deren Ausgang voll ist. */
  private marken(x: Stift, haeuser: Gebaeude[], uhr: number) {
    if (uhr % 1.4 > 0.9) return;
    for (const g of this.f.ohneNetz) {
      const a = g.x + 0.14, b = g.y + 0.08;
      x.fillStyle = C.dark; x.beginPath(); x.arc(a, b, 0.24, 0, TAU); x.fill();
      x.fillStyle = C.gold; x.beginPath();
      for (const [u, v] of [[0.05, -0.18], [-0.11, 0.03], [-0.01, 0.03], [-0.05, 0.18], [0.11, -0.04], [0.01, -0.04]]) x.lineTo(a + u, b + v);
      x.fill();
    }
    for (const g of haeuser) {
      const z = this.f.zustand(g);
      if (!z.startsWith('Voll') && !z.startsWith('Steht')) continue;
      const a = g.x + GEBAEUDE[g.typ].groesse - 0.12, b = g.y + 0.05;
      x.fillStyle = '#d9421f'; x.beginPath(); x.arc(a, b, 0.2, 0, TAU); x.fill();
      x.fillStyle = '#fff'; rr(x, a - 0.03, b - 0.12, 0.06, 0.14, 0.02); x.fill(); x.fillRect(a - 0.03, b + 0.05, 0.06, 0.06);
    }
  }

  /** Kreise aller Masten als eine Fläche, dazu Linien zwischen verbundenen Masten. */
  private umkreise(x: Stift, neu: Vorschau[]) {
    const { f } = this, alle: Mastort[] = [...f.gebaeude.filter((g) => MASTEN.has(g.typ)), ...neu];
    const halb = (m: Mastort) => (m.typ === 'umspannwerk' ? 1 : 0.5);
    const kreis = (m: Mastort) => { const r = f.weite(m.typ) + 0.5, h = halb(m); x.moveTo(m.x + h + r, m.y + h); x.arc(m.x + h, m.y + h, r, 0, TAU); };
    x.beginPath();
    alle.forEach(kreis);
    x.fillStyle = 'rgba(255,205,70,.12)';
    x.fill();
    x.strokeStyle = '#fff3c4'; x.lineWidth = 0.07;
    x.stroke();
    x.beginPath();
    alle.forEach((a, i) => alle.slice(i + 1).forEach((b) => { if (f.verbunden(a, b)) { x.moveTo(a.x + halb(a), a.y); x.lineTo(b.x + halb(b), b.y); } }));
    x.setLineDash([0.25, 0.2]); x.strokeStyle = C.gold; x.lineWidth = 0.09; x.stroke(); x.setLineDash([]);
  }

  private rahmen(x: Stift, g: Gebaeude, farbe: string) {
    const s = GEBAEUDE[g.typ].groesse;
    x.strokeStyle = farbe; x.lineWidth = 0.08; rr(x, g.x - 0.05, g.y - 0.05, s + 0.1, s + 0.1, 0.14); x.stroke();
  }

  private geist(x: Stift, v: Vorschau) {
    const s = GEBAEUDE[v.typ].groesse;
    x.fillStyle = v.frei ? '#7dffa680' : '#ff4a3580';
    x.fillRect(v.x, v.y, s, s);
    x.save(); x.globalAlpha = 0.75; x.translate(v.x, v.y);
    if (v.typ === 'band') maleBand(x, v.richtung, [((v.richtung + 2) % 4) as Richtung], 0);
    else FIGUREN[v.typ].male(x, 0, 0, this.f.id, { richtung: v.richtung, wahl: v.wahl, rolle: v.rolle ?? (v.typ === 'tunnel' ? this.f.tunnelRolle(v.x, v.y, v.richtung) : undefined) });
    x.restore();
  }

  /** Grüne und violette Schleier, die nachts über den Eisplaneten wandern. */
  private polarlicht(x: Stift, staerke: number, uhr: number) {
    x.globalCompositeOperation = 'lighter';
    for (const [k, c] of ['90,255,190', '120,140,255', '80,240,220'].entries()) {
      const a = innerWidth * (0.2 + k * 0.3 + 0.08 * Math.sin(uhr * 0.11 + k * 2)), breit = innerWidth * (0.16 + 0.04 * Math.sin(uhr * 0.17 + k));
      const g = x.createLinearGradient(a - breit, 0, a + breit, innerHeight * 0.25);
      g.addColorStop(0, `rgba(${c},0)`); g.addColorStop(0.5, `rgba(${c},${staerke * (0.12 + 0.05 * Math.sin(uhr * 0.4 + k * 3))})`); g.addColorStop(1, `rgba(${c},0)`);
      x.fillStyle = g;
      x.fillRect(0, 0, innerWidth, innerHeight);
    }
    x.globalCompositeOperation = 'source-over';
  }

  private unwetter(x: Stift, staerke: number, uhr: number) {
    const { id } = this.f;
    if (id === 'wueste') { this.sandsturm(x, staerke, uhr); return; }
    x.fillStyle = { eis: `rgba(214,232,246,${0.34 * staerke})`, lava: `rgba(46,34,42,${0.4 * staerke})`, salz: `rgba(255,236,240,${0.26 * staerke})` }[id];
    x.fillRect(0, 0, innerWidth, innerHeight);
    const rest = (n: number) => ((n % 1) + 1) % 1, [vx, vy] = { eis: [0.5, 0.42], lava: [0.05, 0.16], salz: [0.8, 0.03] }[id];
    x.lineCap = 'round';
    for (let lage = 0; lage < 3; lage++) for (const [u, v, s] of this.flocken) {
      const a = (rest(u + lage * 0.37 + uhr * vx * s) * 1.2 - 0.1) * innerWidth, b = (rest(v + lage * 0.61 + uhr * vy * s) * 1.2 - 0.1) * innerHeight;
      if (id === 'lava') {
        x.fillStyle = `rgba(${lage ? '158,142,150' : '255,140,60'},${(lage ? 0.75 : 0.6) * staerke})`;
        x.beginPath(); x.ellipse(a + Math.sin(uhr * 2 + u * 30) * 8, b, 3.2 * s, 1.9 * s, u * 6 + uhr, 0, TAU); x.fill();
      } else {
        const l = id === 'eis' ? 16 : 70;
        x.strokeStyle = `rgba(255,255,255,${(id === 'eis' ? 0.8 : 0.5) * staerke})`; x.lineWidth = (id === 'eis' ? 2.6 : 1.4) * s;
        x.beginPath(); x.moveTo(a, b); x.lineTo(a - l * vx * s * 2, b - l * vy * s * 2); x.stroke();
      }
    }
  }

  /** Gelber Schleier mit treibenden Sandstreifen. */
  private sandsturm(x: Stift, staerke: number, uhr: number) {
    x.fillStyle = `rgba(150,92,40,${0.42 * staerke})`;
    x.fillRect(0, 0, innerWidth, innerHeight);
    x.lineCap = 'round';
    for (const [u, v, s] of this.flocken) {
      const a = ((u + uhr * 0.55 * s) % 1.3) * innerWidth - innerWidth * 0.15, b = (v + Math.sin(uhr * 0.7 + u * 9) * 0.02) * innerHeight, l = 90 + 150 * s;
      x.strokeStyle = `rgba(255,226,170,${0.6 * staerke})`;
      x.lineWidth = 2 * s;
      x.beginPath(); x.moveTo(a - l, b); x.quadraticCurveTo(a - l / 2, b - 9 * s, a, b + 4); x.stroke();
    }
  }

  private wetter(x: Stift, uhr: number) {
    const lava = this.f.id === 'lava';
    if (this.f.id === 'wueste' || this.f.id === 'salz') { this.staub(x, uhr); return; }
    const rest = (n: number) => ((n % 1) + 1) % 1;
    for (const [u, v, s] of this.flocken) {
      const a = rest(u + uhr * 0.012 * s * (lava ? 1 : 2.2) - this.kamera.x * 0.02 * s) * innerWidth;
      const b = rest(v + (lava ? -1 : 1) * uhr * 0.03 * s - this.kamera.y * 0.03 * s) * innerHeight;
      x.fillStyle = lava ? `rgba(255,150,60,${0.5 + 0.4 * Math.sin(uhr * 4 + u * 40)})` : 'rgba(255,255,255,.75)';
      x.beginPath(); x.arc(a, b, (lava ? 1.3 : 1.9) * s, 0, TAU); x.fill();
    }
  }

  /** Feiner Sand oder glitzerndes Salz, das waagerecht vorbeizieht. */
  private staub(x: Stift, uhr: number) {
    const salz = this.f.id === 'salz', rest = (n: number) => ((n % 1) + 1) % 1;
    for (const [u, v, s] of this.flocken) {
      const a = rest(u + uhr * (salz ? 0.008 : 0.03) * s - this.kamera.x * 0.02 * s) * innerWidth, b = rest(v + Math.sin(uhr * 0.3 + u * 20) * 0.02 - this.kamera.y * 0.03 * s) * innerHeight;
      x.fillStyle = salz ? `rgba(255,255,255,${0.35 + 0.6 * Math.abs(Math.sin(uhr * 1.6 + u * 40))})` : 'rgba(255,238,200,.6)';
      x.beginPath(); x.arc(a, b, (salz ? 1.5 : 1.2) * s, 0, TAU); x.fill();
    }
  }
}
