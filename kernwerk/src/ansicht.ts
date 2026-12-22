import { GEBAEUDE, PLANETEN } from './daten';
import type { Typ } from './daten';
import { maleBoden, maleGlut, maleWege } from './bilder';
import { maleErze } from './erzbilder';
import { Gelaende } from './gelaende';
import { FARBEN as C, TAU, aufBand, klemme, maleBand, mix, rr, zeichneWare } from './figuren';
import { FIGUREN, maleDrohne } from './gebaeudebilder';
import type { Stift } from './figuren';
import { PUMPEN, felder } from './fabrik';
import type { Fabrik, Gebaeude, Richtung } from './fabrik';
import { BREITE, HOEHE } from './karte';

export const FELD = 48;

/** Kamera in Feldern. Die Karte füllt immer das ganze Fenster. */
export class Kamera {
  x = BREITE / 2;
  y = HOEHE / 2;
  zoom = 1;

  begrenze() {
    this.zoom = klemme(this.zoom, Math.max(innerWidth / (BREITE * FELD), innerHeight / (HOEHE * FELD), 0.42), 2.4);
    const a = innerWidth / 2 / FELD / this.zoom, b = innerHeight / 2 / FELD / this.zoom;
    this.x = klemme(this.x, a, BREITE - a);
    this.y = klemme(this.y, b, HOEHE - b);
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
const SCHMAL: ReadonlySet<Typ> = new Set<Typ>(['wind', 'mast']);

/** Weicher, warmer Lichtfleck. */
function scheinbild(): HTMLCanvasElement {
  const c = document.createElement('canvas'), x = c.getContext('2d')!;
  c.width = c.height = 128;
  const g = x.createRadialGradient(64, 64, 0, 64, 64, 64);
  for (const [t, a] of [[0, 1], [0.25, 0.7], [0.5, 0.32], [0.75, 0.09], [1, 0]]) g.addColorStop(t, `rgba(255,205,135,${a})`);
  x.fillStyle = g;
  x.fillRect(0, 0, 128, 128);
  return c;
}

/** Teil eines Bauplans, relativ zur Ecke oben links. */
export interface Planteil { typ: Typ; x: number; y: number; richtung: Richtung; wahl?: Gebaeude['wahl']; rolle?: Gebaeude['rolle']; ziel?: string }
export interface Vorschau { typ: Typ; x: number; y: number; richtung: Richtung; frei: boolean; wahl?: Gebaeude['wahl']; rolle?: Gebaeude['rolle'] }
export interface Bild { gewaehlt: Gebaeude | null; abriss: Gebaeude | null; vorschau: Vorschau[]; auswahl: [number, number, number, number] | null; /** Umkreise aller Strommasten zeigen. */ netz: boolean; raster: boolean; uhr: number }

export class Ansicht {
  private gelaende: Gelaende | null;
  /** Nur ohne WebGL 2: der fertig gemalte, unbewegte Boden. */
  private boden: HTMLCanvasElement | null = null;
  private readonly erze: HTMLCanvasElement;
  private readonly glut: HTMLCanvasElement;
  /** Licht je Bildschirmstelle in Viertelauflösung: Mondlicht, dazu jede Lampe. */
  private readonly lichtbild = document.createElement('canvas');
  private readonly schein = scheinbild();
  private readonly flocken = Array.from({ length: 70 }, () => [Math.random(), Math.random(), 0.5 + Math.random()]);

  constructor(private readonly f: Fabrik, private readonly kamera: Kamera, private readonly ruhig: boolean) {
    this.gelaende = Gelaende.lade(f.karte);
    this.erze = maleErze(f.karte);
    this.glut = maleGlut(f.karte);
  }

  male(x: Stift, dpr: number, b: Bild) {
    const { f, kamera: k } = this;
    const z = FELD * k.zoom * dpr;
    x.setTransform(z, 0, 0, z, (innerWidth / 2) * dpr - k.x * z, (innerHeight / 2) * dpr - k.y * z);
    this.untergrund(x, dpr, b.uhr);
    if (b.raster) this.raster(x, f.id === 'lava');

    const [ax, ay] = k.welt(-60, -60), [bx, by] = k.welt(innerWidth + 60, innerHeight + 110);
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
    if (f.w.ponton || f.anzahl('magma')) this.pontons(x, haeuser);
    this.schatten(x, haeuser);
    for (const g of haeuser) this.amOrt(x, g.x, g.y, () => FIGUREN[g.typ as keyof typeof FIGUREN].male(x, g.uhr, g.x * 1.7 + g.y, f.id, g));
    this.drohnen(x, b.uhr);
    this.licht(x, haeuser);
    this.marken(x, haeuser, b.uhr);
    if (b.netz) this.umkreise(x, b.vorschau.filter((v) => v.typ === 'mast'));
    if (b.gewaehlt) this.rahmen(x, b.gewaehlt, '#fff');
    if (b.abriss) this.rahmen(x, b.abriss, '#ff4a35');
    for (const v of b.vorschau) this.geist(x, v);
    if (b.auswahl) { x.strokeStyle = '#fff'; x.lineWidth = 0.08; x.setLineDash([0.3, 0.2]); x.strokeRect(...b.auswahl); x.setLineDash([]); }

    x.setTransform(dpr, 0, 0, dpr, 0, 0);
    if (f.sturm > 0) this.sandsturm(x, f.sturm, this.ruhig ? 0 : b.uhr);
    if (!this.ruhig) this.wetter(x, b.uhr);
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

  private get sonne(): number { return klemme(Math.tan(klemme((this.f.tageszeit - 0.5) * TAU * 0.55, -1.1, 1.1)), -1.5, 1.5); }

  private static feinheit = 1;
  private static takte = 0;
  private static zuletzt = 0;
  /** Schafft der Rechner keine 45 Bilder je Sekunde, wird der Boden gröber gemalt. */
  private guete(): number {
    const A = Ansicht, jetzt = performance.now();
    if (++A.takte >= 90) {
      if ((jetzt - A.zuletzt) / A.takte > 22 && (jetzt - A.zuletzt) / A.takte < 200) A.feinheit = Math.max(0.4, A.feinheit * 0.75);
      A.takte = 0;
      A.zuletzt = jetzt;
    }
    return A.feinheit;
  }

  /** Boden, Fluss und Vorkommen. */
  private untergrund(x: Stift, dpr: number, uhr: number) {
    const { f, kamera: k } = this;
    if (this.gelaende && !this.gelaende.ok) this.gelaende = Gelaende.lade(f.karte);
    if (this.gelaende) {
      // Bei sehr feinen Bildschirmen reicht für den weichen Boden etwas weniger Auflösung.
      const d = Math.min(dpr, 1.5) * this.guete(), bild = this.gelaende.male({ x: k.x, y: k.y, jeFeld: FELD * k.zoom * d, breite: Math.round(innerWidth * d), hoehe: Math.round(innerHeight * d) }, this.ruhig ? 0 : uhr, f.wegBreite, f.licht, [-this.sonne, -0.62, 1.05]);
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
    for (const [r, a] of [[0.2, 0.05], [0.14, 0.06], [0.09, 0.07], [0.04, 0.1]]) {
      x.fillStyle = `rgba(20,8,34,${a})`;
      x.beginPath();
      for (const g of haeuser) { const s = GEBAEUDE[g.typ].groesse, i = SCHMAL.has(g.typ) ? 0.24 : 0; x.roundRect(g.x - r + i, g.y - r + 0.06 + i * 1.6, s + 2 * r - 2 * i, s + 2 * r - i * 2, 0.16); }
      x.fill();
    }
    const sx = this.sonne;
    x.fillStyle = `rgba(25,12,40,${0.1 + 0.26 * this.f.licht})`;
    x.beginPath();
    for (const g of haeuser) {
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
      if (lava) { y.globalAlpha = dunkel * glut; y.drawImage(this.glut, 0, 0, BREITE, HOEHE); }
      for (const g of lampen) for (const [u, v, r] of FIGUREN[g.typ as keyof typeof FIGUREN].lampen) {
        const R = r * 1.9 + 0.9;
        y.globalAlpha = dunkel * 0.85;
        y.drawImage(this.schein, g.x + u - R, g.y + v + 0.25 - R, R * 2, R * 2);
      }
      x.globalCompositeOperation = 'multiply';
      x.drawImage(c, ax, ay, b, h);
    }
    x.globalCompositeOperation = 'lighter';
    if (lava) { x.globalAlpha = (0.1 + dunkel * 0.3) * glut; x.drawImage(this.glut, 0, 0, BREITE, HOEHE); }
    for (const g of lampen) for (const [u, v, r] of FIGUREN[g.typ as keyof typeof FIGUREN].lampen) {
      x.globalAlpha = dunkel * 0.3;
      x.drawImage(this.schein, g.x + u - r * 0.8, g.y + v - r * 0.8, r * 1.6, r * 1.6);
    }
    x.globalAlpha = 1;
    x.globalCompositeOperation = 'source-over';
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
    const { f } = this, r = f.mastWeite + 0.5, alle = [...f.gebaeude.filter((g) => g.typ === 'mast'), ...neu];
    const kreis = (m: { x: number; y: number }) => { x.moveTo(m.x + 0.5 + r, m.y + 0.5); x.arc(m.x + 0.5, m.y + 0.5, r, 0, TAU); };
    x.beginPath();
    alle.forEach(kreis);
    x.fillStyle = 'rgba(255,205,70,.2)';
    x.fill();
    x.strokeStyle = '#fff3c4'; x.lineWidth = 0.07;
    x.stroke();
    x.beginPath();
    alle.forEach((a, i) => alle.slice(i + 1).forEach((b) => { if (f.verbunden(a, b)) { x.moveTo(a.x + 0.5, a.y); x.lineTo(b.x + 0.5, b.y); } }));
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
