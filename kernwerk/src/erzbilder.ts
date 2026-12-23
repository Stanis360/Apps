import { hatErze, maleErz } from './bilder3d';
import { PLANETEN, PLANET_IDS } from './daten';
import type { PlanetId, Rohstoff } from './daten';
import { TAU, mix, rr, stroke, ton } from './figuren';
import type { Stift } from './figuren';
import { BREITE, HOEHE, zufall } from './karte';
import type { Karte, Punkt } from './karte';

type Farben = readonly [string, string, string];
export type Kristallart = 'brocken' | 'splitter' | 'saeule' | 'wuerfel';

/** Wie die Rohstoffe wachsen: grobe Brocken, spitze Splitter, Basaltsäulen oder Salzwürfel. */
export const KRISTALL: Record<PlanetId, Record<Rohstoff, Kristallart>> = {
  eis: { erz: 'brocken', roh: 'splitter', eigen: 'splitter' },
  lava: { erz: 'brocken', roh: 'saeule', eigen: 'brocken' },
  wueste: { erz: 'splitter', roh: 'brocken', eigen: 'brocken' },
  salz: { erz: 'splitter', roh: 'wuerfel', eigen: 'brocken' },
};

const flaeche = (x: Stift, c: string, p: Punkt[]) => { x.fillStyle = c; x.beginPath(); p.forEach(([a, b]) => x.lineTo(a, b)); x.closePath(); x.fill(); };

/** Ein Stück Rohstoff mit Facetten. Das Licht kommt von links oben. */
export function kristall(x: Stift, a: number, b: number, r: number, [mitte, hell, dunkel]: Farben, art: Kristallart, rnd: () => number) {
  if (art === 'saeule') {
    const h = r * (0.35 + rnd() * 0.9), ecke = (k: number, y: number): Punkt => [a + Math.cos((k * TAU) / 6) * r, b - y + Math.sin((k * TAU) / 6) * r * 0.8];
    flaeche(x, ton(dunkel, 0.05), [ecke(3, h), ecke(2, h), ecke(2, 0), ecke(3, 0)]);
    flaeche(x, dunkel, [ecke(2, h), ecke(1, h), ecke(1, 0), ecke(2, 0)]);
    flaeche(x, ton(dunkel, -0.3), [ecke(1, h), ecke(0, h), ecke(0, 0), ecke(1, 0)]);
    const oben = [0, 1, 2, 3, 4, 5].map((k) => ecke(k, h));
    flaeche(x, rnd() < 0.35 ? hell : mitte, oben);
    stroke(x, [oben[2], oben[3], oben[4], oben[5]], r * 0.09, ton(hell, 0.25));
    return;
  }
  if (art === 'wuerfel') {
    const w = r * 0.8, h = r * (0.9 + rnd() * 0.5), s = (rnd() - 0.5) * 0.5, p = (u: number, v: number, y: number): Punkt => [a + u * w + v * s * w, b + v * w * 0.55 - y];
    flaeche(x, dunkel, [p(-1, 1, 0), p(1, 1, 0), p(1, 1, h), p(-1, 1, h)]);
    flaeche(x, ton(dunkel, -0.25), [p(1, 1, 0), p(1, -1, 0), p(1, -1, h), p(1, 1, h)]);
    flaeche(x, mitte, [p(-1, 1, 0), p(0.1, 1, 0), p(0.1, 1, h), p(-1, 1, h)]);
    flaeche(x, hell, [p(-1, -1, h), p(1, -1, h), p(1, 1, h), p(-1, 1, h)]);
    stroke(x, [p(-1, 1, h), p(1, 1, h)], r * 0.08, '#ffffffb0');
    return;
  }
  if (art === 'splitter') {
    // Drei bis vier Prismen aus einem Punkt, die hinteren zuerst.
    const n = 3 + Math.floor(rnd() * 2);
    for (let k = 0; k < n; k++) {
      const w = (k - (n - 1) / 2) * 0.55 + (rnd() - 0.5) * 0.3, l = r * (1.75 - Math.abs(w) * 0.7) * (0.8 + rnd() * 0.4), d = r * (0.3 + rnd() * 0.12);
      const ux = Math.sin(w), uy = -Math.cos(w), fx = a + w * r * 0.6, fy = b + r * 0.45 - Math.abs(w) * r * 0.1, sp: Punkt = [fx + ux * l, fy + uy * l];
      const l1: Punkt = [fx - d, fy], l2: Punkt = [fx + ux * l * 0.7 - d, fy + uy * l * 0.7], m1: Punkt = [fx + d * 0.15, fy + d * 0.45], m2: Punkt = [fx + ux * l * 0.62 + d * 0.15, fy + uy * l * 0.62 + d * 0.2], r1: Punkt = [fx + d, fy], r2: Punkt = [fx + ux * l * 0.7 + d, fy + uy * l * 0.7];
      flaeche(x, ton(mitte, 0.12), [l1, l2, m2, m1]);
      flaeche(x, dunkel, [r1, r2, m2, m1]);
      flaeche(x, ton(hell, 0.2), [l2, sp, m2]);
      flaeche(x, mitte, [r2, sp, m2]);
      stroke(x, [m1, m2], r * 0.06, '#ffffff70');
    }
    return;
  }
  const n = 6 + Math.floor(rnd() * 2), w = rnd() * TAU, rand: Punkt[] = [], innen: Punkt[] = [];
  for (let k = 0; k < n; k++) {
    const q = r * (0.82 + rnd() * 0.3), v = (k * TAU) / n + w;
    rand.push([a + Math.cos(v) * q, b + Math.sin(v) * q * 0.86]);
    innen.push([a - r * 0.1 + Math.cos(v) * q * 0.5, b - r * 0.2 + Math.sin(v) * q * 0.42]);
  }
  for (let k = 0; k < n; k++) {
    const m = (k + 1) % n, v = ((k + 0.5) * TAU) / n + w, l = -(Math.cos(v) * 0.6 + Math.sin(v) * 0.8);
    flaeche(x, l > 0.45 ? ton(hell, 0.1) : l > 0 ? ton(mitte, 0.15) : l > -0.55 ? mitte : dunkel, [rand[k], rand[m], innen[m], innen[k]]);
  }
  flaeche(x, ton(hell, -0.08), innen);
  flaeche(x, ton(hell, 0.35), [innen[0], innen[1], innen[2]]);
}

/** Alle Vorkommen eines Planeten auf durchsichtigem Grund, dicht Bildpunkte je Feld. */
export function maleErze(k0: Karte, dicht = 88): HTMLCanvasElement {
  const { id } = k0, P = PLANETEN[id], rnd = zufall(91 + PLANET_IDS.indexOf(id) * 7 + k0.system);
  const bild = document.createElement('canvas');
  bild.width = BREITE * dicht;
  bild.height = HOEHE * dicht;
  const x = bild.getContext('2d')!;
  x.scale(dicht, dicht);
  const felder: [number, number, Rohstoff][] = [];
  for (let b = 0; b < HOEHE; b++) for (let a = 0; a < BREITE; a++) { const e = k0.erz(a, b); if (e) felder.push([a, b, e]); }
  // Verfärbter Boden rund um die Vorkommen
  for (const [a, b, e] of felder) {
    if (id === 'wueste' && e === 'eigen') continue;
    const g = x.createRadialGradient(a + 0.5, b + 0.5, 0.1, a + 0.5, b + 0.5, 0.85), c = id === 'lava' && e === 'eigen' ? '#1d1014' : P.farben[e][2];
    g.addColorStop(0, `${c}78`); g.addColorStop(0.6, `${c}40`); g.addColorStop(1, `${c}00`);
    x.fillStyle = g; x.fillRect(a - 0.4, b - 0.4, 1.8, 1.8);
  }
  if (hatErze()) {
    // Platten und heiße Spalten füllen ihr Feld genau. Ihren Umriss formt eine Maske.
    const flaechig = (id === 'wueste' || id === 'lava') ? felder.filter(([, , e]) => e === 'eigen') : [];
    if (flaechig.length) maleFlaechen(x, k0, dicht, rnd);
    for (const [a, b, e] of felder) {
      if (flaechig.length && e === 'eigen') continue;
      // Alles andere liegt etwas durcheinander.
      const w = 0.3;
      maleErz(x, id, e, Math.floor(rnd() * 6), a + (rnd() - 0.5) * w, b + (rnd() - 0.5) * w);
      // Kleinere Brocken auf den Fugen, sonst sieht man das Raster der Felder.
      if (k0.erz(a + 1, b) === e && k0.erz(a, b + 1) === e && k0.erz(a + 1, b + 1) === e) maleErz(x, id, e, Math.floor(rnd() * 6), a + 0.7 + rnd() * 0.2, b + 0.55 + rnd() * 0.2, undefined, 0.55);
    }
    return bild;
  }
  for (const [a, b, e] of felder) {
    const c = P.farben[e];
    if (id === 'wueste' && e === 'eigen') { platte(x, a, b, c, rnd); continue; }
    if (id === 'lava' && e === 'eigen') { spalte(x, a, b, c, rnd); continue; }
    const art = KRISTALL[id][e], stuecke: [number, number, number][] = [];
    for (let n = 0; n < 4; n++) stuecke.push([a + 0.27 + (n % 2) * 0.46 + (rnd() - 0.5) * 0.3, b + 0.32 + (n >> 1) * 0.42 + (rnd() - 0.5) * 0.24, art === 'saeule' ? 0.25 : 0.09 + rnd() * rnd() * 0.2]);
    for (let n = 0; n < 5; n++) stuecke.push([a + rnd(), b + rnd(), 0.04 + rnd() * 0.03]);
    for (const [u, v, r] of stuecke.sort((p, q) => p[1] - q[1])) {
      x.fillStyle = '#160b1e55';
      x.beginPath(); x.ellipse(u + r * 0.4, v + r * 0.5, r * 1.35, r * 0.75, 0.2, 0, TAU); x.fill();
      kristall(x, u, v, r, c, r < 0.08 ? 'brocken' : art, rnd);
    }
  }
  return bild;
}

/**
 * Zusammenhängende Flächen mit gewachsenem Umriss: Die belegten Felder werden weichgezeichnet und
 * verrauscht, und dort, wo der Wert groß genug ist, liegt Material. So bleibt kein Quadrat sichtbar.
 */
function maleFlaechen(x: Stift, k0: Karte, dicht: number, rnd: () => number) {
  const D = 24, B = BREITE * D, H = HOEHE * D, lava = k0.id === 'lava';
  const belegt = (a: number, b: number) => a >= 0 && b >= 0 && a < BREITE && b < HOEHE && k0.erz(a, b) === 'eigen';
  const gitter = (n: number) => { const g = Float32Array.from({ length: (BREITE * n + 2) * (HOEHE * n + 2) }, rnd), w = BREITE * n + 2; return (u: number, v: number) => { const p = u * n, q = v * n, i = Math.floor(p), j = Math.floor(q), s = p - i, t = q - j, k = j * w + i; return mix(mix(g[k], g[k + 1], s), mix(g[k + w], g[k + w + 1], s), t) - 0.5; }; };
  const grob = gitter(2), fein = gitter(6);
  const leer = () => { const c = document.createElement('canvas'); c.width = B; c.height = H; return c; };
  const maske = leer(), saum = leer(), mx = maske.getContext('2d')!, sx = saum.getContext('2d')!;
  const m = mx.createImageData(B, H), s = sx.createImageData(B, H), stufe = (a: number, b: number, w: number) => { const t = Math.min(1, Math.max(0, (w - a) / (b - a))); return t * t * (3 - 2 * t); };
  for (let j = 0; j < H; j++) for (let i = 0; i < B; i++) {
    const u = (i + 0.5) / D, v = (j + 0.5) / D, a = Math.floor(u), b = Math.floor(v);
    let w = 0;
    for (let q = b - 1; q <= b + 1; q++) for (let p = a - 1; p <= a + 1; p++) if (belegt(p, q)) {
      // Anteil des Feldes unter einem Fenster von 1,3 Feldern Breite
      const l = (c: number, f: number) => Math.max(0, Math.min(c + 0.65, f + 1) - Math.max(c - 0.65, f)) / 1.3;
      w += l(u, p) * l(v, q);
    }
    if (!w) continue;
    w += grob(u, v) * 0.22 + fein(u, v) * 0.16;
    const k = (j * B + i) * 4;
    m.data[k + 3] = 255 * stufe(0.4, 0.47, w);
    // Rundherum verkohlter oder sandiger Boden, direkt an der Kante am dunkelsten
    const r = stufe(0.05, 0.42, w);
    s.data[k] = lava ? 24 : 70; s.data[k + 1] = lava ? 10 : 34; s.data[k + 2] = lava ? 14 : 22;
    s.data[k + 3] = (lava ? 215 : 120) * r;
  }
  mx.putImageData(m, 0, 0); sx.putImageData(s, 0, 0);
  const lage = document.createElement('canvas');
  lage.width = BREITE * dicht; lage.height = HOEHE * dicht;
  const y = lage.getContext('2d')!;
  y.scale(dicht, dicht);
  for (let b = 0; b < HOEHE; b++) for (let a = 0; a < BREITE; a++) {
    let nah = false;
    for (let q = -1; q <= 1; q++) for (let p = -1; p <= 1; p++) nah ||= belegt(a + p, b + q);
    if (nah) maleErz(y, k0.id, 'eigen', Math.floor(rnd() * 6), a, b);
  }
  y.globalCompositeOperation = 'destination-in';
  y.drawImage(maske, 0, 0, BREITE, HOEHE);
  x.drawImage(saum, 0, 0, BREITE, HOEHE);
  x.drawImage(lage, 0, 0, BREITE, HOEHE);
}

/** Harter Fels zum Bauen: flache Platten mit Kanten und Rissen. */
function platte(x: Stift, a: number, b: number, c: Farben, rnd: () => number) {
  x.fillStyle = ton(c[2], -0.25); rr(x, a + 0.02, b + 0.1, 0.98, 0.94, 0.14); x.fill();
  const g = x.createLinearGradient(a, b, a + 1, b + 1);
  g.addColorStop(0, ton(c[1], 0.08)); g.addColorStop(0.45, c[0]); g.addColorStop(1, ton(c[2], 0.12));
  x.fillStyle = g; rr(x, a + 0.01, b - 0.01, 0.97, 0.95, 0.14); x.fill();
  for (let k = 0; k < 22; k++) { x.fillStyle = rnd() < 0.5 ? '#ffffff1c' : '#2a140c30'; x.beginPath(); x.ellipse(a + 0.08 + rnd() * 0.84, b + 0.06 + rnd() * 0.8, 0.02 + rnd() * 0.07, 0.015 + rnd() * 0.03, rnd() * 3, 0, TAU); x.fill(); }
  const riss: Punkt[] = [[a + 0.1 + rnd() * 0.3, b + 0.06], [a + 0.4 + rnd() * 0.2, b + 0.35 + rnd() * 0.2], [a + 0.55 + rnd() * 0.35, b + 0.88]];
  stroke(x, riss.map(([u, v]): Punkt => [u + 0.02, v + 0.02]), 0.03, ton(c[1], 0.2));
  stroke(x, riss, 0.035, ton(c[2], -0.4));
  stroke(x, [[a + 0.12, b + 0.02], [a + 0.86, b + 0.02]], 0.03, '#ffe0c055');
}

/** Heiße Spalte: glühende Risse in verkohltem Boden. */
function spalte(x: Stift, a: number, b: number, c: Farben, rnd: () => number) {
  for (let n = 0; n < 3; n++) {
    const p: Punkt[] = [[a + rnd() * 0.2, b + rnd()]];
    for (let k = 1; k < 5; k++) p.push([a + k * 0.24 + (rnd() - 0.5) * 0.12, mix(p[k - 1][1], b + rnd(), 0.6)]);
    for (const [w, f] of [[0.3, '#1a0c10a0'], [0.2, '#7d1c10'], [0.12, c[0]], [0.055, c[1]], [0.02, '#fff6cf']] as const) stroke(x, p, w, f);
  }
}
