import { PLANETEN } from './daten';
import type { PlanetId, TeilId, Typ, Ware } from './daten';
import type { Gebaeude, Richtung } from './fabrik';
import { KRISTALL, kristall } from './erzbilder';
import { TEILBILDER } from './teilebilder';
import { hatBand, maleBand3d, maleWare3d } from './bilder3d';

/** Alle Figuren in Feldmaßen: ein Feld ist 1 breit, der Aufrufer skaliert. */
export type Stift = CanvasRenderingContext2D;
export const TAU = Math.PI * 2;
export const mix = (a: number, b: number, t: number) => a + (b - a) * t;
export const klemme = (n: number, a = 0, b = 1) => Math.min(b, Math.max(a, n));

const C = {
  ivory: '#f3e9d6',
  ivoryS: '#c9bba3',
  red: '#d9421f',
  redS: '#9c2c14',
  dark: '#463a4b',
  darkS: '#2c2331',
  steel: '#a9a2b1',
  steelS: '#77707f',
  gold: '#f2b134',
  goldS: '#b57d18',
  hot: '#ff8a34',
  pan: '#2f5690',
};
export const FARBEN = C;

/** Hellt eine Farbe auf (t > 0) oder dunkelt sie ab. */
const toene = new Map<string, string>();
export function ton(c: string, t: number): string {
  const k = c + t, da = toene.get(k);
  if (da) return da;
  const n = [1, 3, 5].map((i) => parseInt(c.slice(i, i + 2), 16)), z = t > 0 ? [255, 246, 226] : [22, 10, 34], w = Math.abs(t);
  const f = `#${n.map((v, i) => Math.round(v + (z[i] - v) * w).toString(16).padStart(2, '0')).join('')}`;
  if (toene.size > 4000) toene.clear();
  toene.set(k, f);
  return f;
}

/** Verläufe hängen nur von Maßen und Farben ab und werden deshalb wiederverwendet. */
const verlaeufe = new Map<string, CanvasGradient>();
function verlauf(x: Stift, x0: number, y0: number, x1: number, y1: number, ...c: string[]): CanvasGradient {
  const k = `${x0},${y0},${x1},${y1},${c}`;
  let g = verlaeufe.get(k);
  if (g) return g;
  if (verlaeufe.size > 5000) verlaeufe.clear();
  g = x.createLinearGradient(x0, y0, x1, y1);
  c.forEach((f, i) => g!.addColorStop(i / (c.length - 1), f));
  verlaeufe.set(k, g);
  return g;
}

/** Kratzer und Flecken auf Metall, ein Muster für alle Gebäude. */
let patina: CanvasPattern | null | undefined;
function abnutzung(x: Stift): CanvasPattern | null {
  if (patina !== undefined) return patina;
  const c = document.createElement('canvas'), y = c.getContext('2d')!;
  c.width = c.height = 256;
  let s = 7;
  const rnd = () => (s = (s * 16807) % 2147483647) / 2147483647;
  for (let k = 0; k < 260; k++) { y.fillStyle = rnd() < 0.5 ? `rgba(255,250,235,${rnd() * 0.05})` : `rgba(60,34,50,${rnd() * 0.055})`; const r = 3 + rnd() * rnd() * 34; y.beginPath(); y.ellipse(rnd() * 256, rnd() * 256, r, r * (0.3 + rnd() * 0.5), rnd() * 3, 0, TAU); y.fill(); }
  for (let k = 0; k < 46; k++) { const a = rnd() * 256, b = rnd() * 256; y.strokeStyle = rnd() < 0.6 ? 'rgba(255,255,255,.13)' : 'rgba(30,12,30,.12)'; y.lineWidth = 0.7 + rnd(); y.beginPath(); y.moveTo(a, b); y.lineTo(a + (rnd() - 0.3) * 26, b + (rnd() - 0.5) * 12); y.stroke(); }
  patina = x.createPattern(c, 'repeat');
  patina?.setTransform(new DOMMatrix().scale(1 / 128));
  return patina;
}

export function rr(x: Stift, a: number, b: number, w: number, h: number, r: number) {
  x.beginPath();
  x.roundRect(a, b, w, h, r);
}
/** Quader von schräg oben: Dach und Vorderseite. */
export function block(x: Stift, a: number, b: number, w: number, d: number, h: number, top: string, side: string, r = 0.06) {
  x.fillStyle = verlauf(x, a, b + d - h, a, b + d, ton(side, 0.1), ton(side, -0.32));
  rr(x, a, b - h, w, d + h, r);
  x.fill();
  x.fillStyle = verlauf(x, a, b - h, a + w * 0.7, b - h + d, ton(top, 0.2), top, ton(top, -0.16));
  rr(x, a, b - h, w, d, r);
  x.fill();
  const p = abnutzung(x);
  if (p) { x.fillStyle = p; x.fill(); }
  // Lichtkante oben links, dunkle Fuge an der Vorderkante
  const o = b - h, e = 0.014;
  x.lineCap = 'round';
  x.lineWidth = 0.028;
  x.strokeStyle = '#fffaf066';
  x.beginPath(); x.moveTo(a + e, o + d - r); x.lineTo(a + e, o + r); x.quadraticCurveTo(a + e, o + e, a + r, o + e); x.lineTo(a + w - r, o + e); x.stroke();
  x.strokeStyle = '#1a0b2440';
  x.beginPath(); x.moveTo(a + r, o + d - e); x.lineTo(a + w - r, o + d - e); x.stroke();
  // Grundplatten bekommen Nieten in den Ecken.
  if (w < 0.8 || d < 0.7 || top !== C.dark) return;
  for (const [u, v] of [[a + 0.09, o + 0.09], [a + w - 0.09, o + 0.09], [a + 0.09, o + d - 0.09], [a + w - 0.09, o + d - 0.09]]) { dot(x, u + 0.008, v + 0.01, 0.034, '#1a0b2480'); dot(x, u, v, 0.028, C.steelS); dot(x, u - 0.008, v - 0.009, 0.013, '#fff8'); }
}
export function can(x: Stift, a: number, b: number, r: number, h: number, top: string, side: string) {
  x.fillStyle = verlauf(x, a - r, 0, a + r, 0, side, ton(side, 0.3), ton(side, 0.04), ton(side, -0.42));
  x.beginPath();
  x.arc(a, b, r, 0, Math.PI);
  x.lineTo(a - r, b - h);
  x.arc(a, b - h, r, Math.PI, TAU);
  x.closePath();
  x.fill();
  x.fillStyle = verlauf(x, a - r * 0.7, b - h - r * 0.7, a + r * 0.7, b - h + r * 0.7, ton(top, 0.28), top, ton(top, -0.18));
  x.beginPath();
  x.arc(a, b - h, r, 0, TAU);
  x.fill();
  x.lineWidth = Math.min(0.03, r * 0.12);
  x.strokeStyle = '#fffaf070';
  x.beginPath(); x.arc(a, b - h, r - x.lineWidth / 2, 2.6, 5.4); x.stroke();
  x.strokeStyle = '#1a0b2438';
  x.beginPath(); x.arc(a, b - h, r - x.lineWidth / 2, -0.4, 2.1); x.stroke();
}
export function dot(x: Stift, a: number, b: number, r: number, c: string | CanvasGradient) {
  x.fillStyle = c;
  x.beginPath();
  x.arc(a, b, r, 0, TAU);
  x.fill();
}
export function stroke(x: Stift, p: [number, number][], w: number, c: string) {
  x.strokeStyle = c;
  x.lineWidth = w;
  x.lineCap = x.lineJoin = 'round';
  x.beginPath();
  p.forEach(([a, b], i) => (i ? x.lineTo(a, b) : x.moveTo(a, b)));
  x.stroke();
  // Rohre und Streben glänzen auf der Lichtseite.
  if (w < 0.055 || w > 0.2 || c.length !== 7) return;
  const o = w * 0.2;
  x.strokeStyle = '#fffaf05c';
  x.lineWidth = w * 0.26;
  x.beginPath();
  p.forEach(([a, b], i) => (i ? x.lineTo(a - o, b - o) : x.moveTo(a - o, b - o)));
  x.stroke();
}
export function hex(x: Stift, a: number, b: number, r: number, c: string, q = 0) {
  x.fillStyle = c;
  x.beginPath();
  for (let k = 0; k < 6; k++) x.lineTo(a + Math.cos((k * TAU) / 6 + q) * r, b + Math.sin((k * TAU) / 6 + q) * r);
  x.closePath();
  x.fill();
}

let wolke: HTMLCanvasElement | undefined;
/** Weiche Dampfwolke. */
export function dampf(x: Stift, a: number, b: number, r: number, deckung: number) {
  if (!wolke) {
    wolke = document.createElement('canvas');
    wolke.width = wolke.height = 64;
    const y = wolke.getContext('2d')!;
    for (const [u, v, q] of [[32, 34, 26], [22, 28, 18], [42, 26, 18], [30, 20, 14]]) {
      const g = y.createRadialGradient(u - 4, v - 6, 0, u, v, q);
      g.addColorStop(0, 'rgba(255,250,246,.75)'); g.addColorStop(0.6, 'rgba(236,224,232,.3)'); g.addColorStop(1, 'rgba(220,205,220,0)');
      y.fillStyle = g; y.fillRect(0, 0, 64, 64);
    }
  }
  const vorher = x.globalAlpha;
  x.globalAlpha = vorher * klemme(deckung);
  x.drawImage(wolke, a - r * 1.5, b - r * 1.5, r * 3, r * 3);
  x.globalAlpha = vorher;
}

export interface Figur {
  /** Höhe für den Schatten. */
  hoehe: number;
  /** Lichtflecken bei Nacht: x, y, Radius. */
  lampen: [number, number, number][];
  /** t: Uhr der Maschine, o: fester Versatz, p: Planet. g fehlt in Bauleiste und Zeichen. */
  male(x: Stift, t: number, o: number, p: PlanetId, g?: Partial<Gebaeude>): void;
}

/** Die Gebäude der ersten Stunde. Alle zusammen stehen in gebaeudebilder.ts. */
export const GRUNDFIGUREN = {
  mine: {
    hoehe: 0.7,
    lampen: [[0.5, 0.12, 0.5]],
    male(x, t) {
      block(x, 0.06, 0.12, 0.88, 0.8, 0.08, C.dark, C.darkS);
      for (let k = 0; k < 5; k++) {
        x.fillStyle = k % 2 ? C.steel : C.steelS;
        const y = 0.8 - k * 0.07;
        rr(x, 0.5 - 0.15 + k * 0.012 + Math.sin(t * 9 + k * 1.3) * 0.02, y - 0.04, 0.3 - k * 0.024, 0.07, 0.03);
        x.fill();
      }
      for (const [a, b] of [
        [0.16, 0.8],
        [0.84, 0.8],
      ])
        stroke(
          x,
          [
            [a, b],
            [mix(a, 0.5, 0.6), 0.22],
          ],
          0.09,
          C.redS,
        );
      stroke(
        x,
        [
          [0.2, 0.78],
          [0.4, 0.22],
        ],
        0.06,
        C.red,
      );
      stroke(
        x,
        [
          [0.8, 0.78],
          [0.6, 0.22],
        ],
        0.06,
        C.red,
      );
      block(x, 0.27, 0.2, 0.46, 0.24, 0.14, C.ivory, C.ivoryS);
      dot(x, 0.5, 0.17, 0.055, C.gold);
    },
  },
  schmelze: {
    hoehe: 0.8,
    lampen: [
      [0.5, 0.78, 0.9],
      [0.5, -0.12, 0.5],
    ],
    male(x, t) {
      block(x, 0.04, 0.14, 0.92, 0.8, 0.08, C.dark, C.darkS);
      can(x, 0.5, 0.52, 0.38, 0.32, C.ivory, C.ivoryS);
      x.fillStyle = C.red;
      x.beginPath();
      x.arc(0.5, 0.2, 0.38, 0, TAU);
      x.arc(0.5, 0.2, 0.3, 0, TAU, true);
      x.fill();
      x.fillStyle = C.hot;
      rr(x, 0.35, 0.6, 0.3, 0.2, 0.08);
      x.fill();
      x.fillStyle = '#ffd873';
      rr(x, 0.41, 0.67, 0.18, 0.13, 0.05);
      x.fill();
      can(x, 0.5, 0.2, 0.15, 0.28, C.steelS, C.dark);
      dot(x, 0.5, -0.08, 0.09, C.hot);
      for (let k = 0; k < 3; k++) {
        const q = (t * 0.35 + k / 3) % 1;
        dampf(x, 0.5 + q * 0.35 + Math.sin(q * 5 + k) * 0.05, -0.12 - q * 0.9, 0.09 + q * 0.18, 0.75 * (1 - q));
      }
    },
  },
  montage: {
    hoehe: 0.6,
    lampen: [[1, 0.75, 1.5]],
    male(x, t, o, p) {
      block(x, 0.06, 0.16, 1.88, 1.76, 0.1, C.dark, C.darkS);
      block(x, 0.16, 0.3, 1.68, 1.5, 0.34, C.ivory, C.ivoryS, 0.14);
      x.fillStyle = C.red;
      rr(x, 0.16, 1.36, 1.68, 0.13, 0);
      x.fill();
      x.fillStyle = '#3a5964';
      rr(x, 0.36, 0.12, 1.28, 1.04, 0.2);
      x.fill();
      x.save();
      x.translate(1, 0.66);
      x.save();
      x.rotate(-0.5);
      zeichneWare(x, 'rohr', 0, 0, 0, p, 1.7);
      x.restore();
      for (const s of [0, 1]) {
        const a = s * Math.PI + Math.sin(t * 1.6 + s) * 0.6;
        stroke(
          x,
          [
            [Math.cos(a) * 0.56, Math.sin(a) * 0.42],
            [Math.cos(a + 0.5) * 0.3, Math.sin(a + 0.5) * 0.26],
          ],
          0.1,
          C.gold,
        );
        dot(x, Math.cos(a) * 0.56, Math.sin(a) * 0.42, 0.09, C.dark);
      }
      x.restore();
      x.fillStyle = '#fff3';
      x.beginPath();
      x.moveTo(0.42, 0.7);
      x.lineTo(0.42, 0.2);
      x.lineTo(0.95, 0.18);
      x.closePath();
      x.fill();
      for (let k = 0; k < 3; k++) dot(x, 0.36 + k * 0.16, 1.62, 0.045, k === ((t * 2) | 0) % 3 ? C.gold : C.steelS);
    },
  },
  wind: {
    hoehe: 1.5,
    lampen: [[0.5, -0.75, 0.3]],
    male(x, t, o) {
      can(x, 0.5, 0.72, 0.24, 0.08, C.dark, C.darkS);
      x.fillStyle = C.ivoryS;
      x.beginPath();
      x.moveTo(0.42, 0.66);
      x.lineTo(0.47, -0.72);
      x.lineTo(0.53, -0.72);
      x.lineTo(0.58, 0.66);
      x.fill();
      x.fillStyle = C.ivory;
      x.beginPath();
      x.moveTo(0.42, 0.66);
      x.lineTo(0.47, -0.72);
      x.lineTo(0.5, -0.72);
      x.lineTo(0.5, 0.66);
      x.fill();
      x.save();
      x.translate(0.5, -0.75);
      x.rotate(t * 2 + o);
      for (let k = 0; k < 3; k++) {
        x.rotate(TAU / 3);
        x.fillStyle = C.ivory;
        x.strokeStyle = '#0004';
        x.lineWidth = 0.02;
        x.beginPath();
        x.moveTo(-0.03, 0);
        x.quadraticCurveTo(-0.15, -0.24, -0.02, -0.72);
        x.lineTo(0.04, -0.02);
        x.closePath();
        x.fill();
        x.stroke();
      }
      x.restore();
      dot(x, 0.5, -0.75, 0.09, C.red);
    },
  },
  solar: {
    hoehe: 0.2,
    lampen: [],
    male(x) {
      block(x, 0.05, 0.16, 0.9, 0.78, 0.12, C.ivory, C.ivoryS);
      for (let i = 0; i < 3; i++)
        for (let j = 0; j < 2; j++) {
          x.fillStyle = (i + j) % 2 ? C.pan : '#3a669f';
          x.fillRect(0.1 + i * 0.275, 0.1 + j * 0.35, 0.25, 0.32);
        }
      x.fillStyle = '#fff3';
      x.beginPath();
      x.moveTo(0.1, 0.6);
      x.lineTo(0.55, 0.1);
      x.lineTo(0.75, 0.1);
      x.lineTo(0.1, 0.77);
      x.fill();
    },
  },
  zelle: {
    hoehe: 0.6,
    lampen: [
      [0.6, 0.9, 0.9],
      [1.4, 0.9, 0.9],
    ],
    male(x, t) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.1, C.dark, C.darkS);
      for (const a of [0.56, 1.44]) {
        can(x, a, 1.02, 0.38, 0.52, C.ivory, C.ivoryS);
        dot(x, a, 0.5, 0.27, '#2f6d86');
        const l = 0.5 + 0.5 * Math.sin(t * 2 + a * 3);
        dot(x, a, 0.5, 0.16 + l * 0.07, '#8fe3f2');
      }
      stroke(
        x,
        [
          [0.56, 1.5],
          [0.56, 1.66],
          [1.44, 1.66],
          [1.44, 1.5],
        ],
        0.1,
        C.red,
      );
      block(x, 0.8, 1.42, 0.4, 0.36, 0.16, C.gold, C.goldS);
    },
  },
  geo: {
    hoehe: 0.7,
    lampen: [
      [1, 1.5, 1.4],
      [1, 0.3, 0.8],
    ],
    male(x, t) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.1, C.dark, C.darkS);
      can(x, 1, 1, 0.68, 0.5, C.ivory, C.ivoryS);
      dot(x, 1, 0.5, 0.5, C.redS);
      dot(x, 1, 0.5, 0.42, '#2c1a1c');
      x.save();
      x.translate(1, 0.5);
      x.rotate(t * 2.4);
      for (let k = 0; k < 6; k++) {
        x.rotate(TAU / 6);
        x.fillStyle = C.gold;
        x.beginPath();
        x.moveTo(0.05, 0);
        x.lineTo(0.4, -0.1);
        x.lineTo(0.4, 0.05);
        x.fill();
      }
      x.restore();
      dot(x, 1, 0.5, 0.1, C.ivory);
      for (const a of [0.28, 1.72])
        stroke(
          x,
          [
            [a, 0.55],
            [a, 1.6],
          ],
          0.13,
          C.red,
        );
      x.fillStyle = C.hot;
      rr(x, 0.72, 1.36, 0.56, 0.15, 0.07);
      x.fill();
      for (let k = 0; k < 4; k++) {
        const q = (t * 0.4 + k / 4) % 1;
        dampf(x, 1 + Math.sin(k * 9 + q * 3) * 0.2 + q * 0.3, 0.4 - q * 1.2, 0.12 + q * 0.26, 0.75 * (1 - q));
      }
    },
  },
  bohrer: {
    hoehe: 1.1,
    lampen: [
      [1, 1.1, 1.5],
      [1, -0.6, 0.5],
    ],
    male(x, t) {
      block(x, 0.04, 0.2, 1.92, 1.74, 0.1, C.dark, C.darkS);
      dot(x, 1, 1.12, 0.62, C.steelS);
      dot(x, 1, 1.12, 0.52, '#1c1118');
      dot(x, 1, 1.12, 0.4, '#7a2412');
      dot(x, 1, 1.14, 0.24, C.hot);
      const z = Math.sin(t * 2.2) * 0.1;
      x.fillStyle = C.steelS;
      x.fillRect(0.88, -0.35 + z, 0.24, 1.5);
      x.fillStyle = C.steel;
      x.fillRect(0.88, -0.35 + z, 0.1, 1.5);
      for (let i = 0; i < 6; i++) {
        const y = -0.3 + z + ((i * 0.25 + t * 0.7) % 1.42);
        x.fillStyle = C.gold;
        x.fillRect(0.84, y, 0.32, 0.07);
      }
      for (const [a, b] of [
        [0.2, 0.45],
        [1.8, 0.45],
      ])
        stroke(
          x,
          [
            [a, b],
            [mix(a, 1, 0.72), -0.5],
          ],
          0.09,
          C.redS,
        );
      for (const [a, b] of [
        [0.16, 1.72],
        [1.84, 1.72],
      ])
        stroke(
          x,
          [
            [a, b],
            [mix(a, 1, 0.72), -0.42],
          ],
          0.12,
          C.red,
        );
      for (const q of [0.3, 0.62]) {
        const a = mix(0.16, 0.76, q),
          y = mix(1.72, -0.42, q);
        stroke(
          x,
          [
            [a, y],
            [2 - a, y],
          ],
          0.06,
          C.red,
        );
      }
      block(x, 0.66, -0.6, 0.68, 0.3, 0.16, C.ivory, C.ivoryS);
      dot(x, 1, -0.6, 0.08, C.gold);
      block(x, 1.42, 1.3, 0.44, 0.36, 0.24, C.ivory, C.ivoryS);
    },
  },
  kraft: {
    hoehe: 0.8,
    lampen: [
      [1, 1.5, 1.4],
      [0.58, 0.1, 0.6],
      [1.42, 0.1, 0.6],
    ],
    male(x, t) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.1, C.dark, C.darkS);
      for (const a of [0.56, 1.44]) {
        can(x, a, 0.86, 0.4, 0.56, C.ivory, C.ivoryS);
        dot(x, a, 0.3, 0.3, C.redS);
        dot(x, a, 0.3, 0.24, '#2c1a1c');
        dot(x, a, 0.3, 0.13 + 0.03 * Math.sin(t * 3 + a * 4), C.hot);
        for (let k = 0; k < 3; k++) {
          const q = (t * 0.3 + k / 3 + a) % 1;
          dampf(x, a + q * 0.35, 0.2 - q * 1.1, 0.12 + q * 0.24, 0.75 * (1 - q));
        }
      }
      block(x, 0.24, 1.22, 1.52, 0.42, 0.2, C.ivory, C.ivoryS);
      x.fillStyle = C.red;
      x.fillRect(0.24, 1.46, 1.52, 0.09);
      for (let k = 0; k < 4; k++) dot(x, 0.45 + k * 0.36, 1.22, 0.09, k / 4 < (t * 0.6) % 1 ? C.gold : C.steelS);
    },
  },
  kapsel: {
    hoehe: 0.9,
    lampen: [[1, 0.95, 1.6]],
    male(x) {
      for (const [a, b] of [
        [0.2, 0.6],
        [1.8, 0.6],
        [0.3, 1.72],
        [1.7, 1.72],
      ]) {
        stroke(
          x,
          [
            [1, 1],
            [a, b],
          ],
          0.13,
          C.steelS,
        );
        can(x, a, b, 0.15, 0.05, C.steel, C.steelS);
      }
      x.fillStyle = C.ivoryS;
      x.beginPath();
      x.arc(1, 1.12, 0.76, 0, Math.PI);
      x.lineTo(0.62, 0.3);
      x.lineTo(1.38, 0.3);
      x.closePath();
      x.fill();
      x.fillStyle = C.ivory;
      x.beginPath();
      x.arc(1, 1.12, 0.76, 0.9, Math.PI);
      x.lineTo(0.62, 0.3);
      x.lineTo(1.14, 0.3);
      x.closePath();
      x.fill();
      x.fillStyle = C.red;
      x.beginPath();
      x.arc(1, 1.12, 0.77, 0, Math.PI);
      x.arc(1, 0.98, 0.75, Math.PI, 0, true);
      x.fill();
      dot(x, 1, 0.3, 0.38, C.dark);
      dot(x, 1, 0.28, 0.27, C.steel);
      dot(x, 1, 0.92, 0.23, C.steelS);
      dot(x, 1, 0.92, 0.17, '#ffdf94');
    },
  },
} satisfies Partial<Record<Typ, Figur>>;

const SEITE: [number, number][] = [
  [0.5, 0],
  [1, 0.5],
  [0.5, 1],
  [0, 0.5],
];

/** Ort einer Ware auf dem Band: von der Eingangsseite über die Mitte zur Ausgangsseite. */
export function aufBand(von: Richtung, nach: Richtung, pos: number): [number, number] {
  const [a, b] = SEITE[pos < 0.5 ? von : nach];
  const t = pos < 0.5 ? pos * 2 : (1 - pos) * 2;
  return [mix(a, 0.5, t), mix(b, 0.5, t)];
}

/** Bildpunkte je Feld der vorgemalten Bänder und Waren. */
const FEIN = 160, BILDER_JE_TAKT = 20;
const bandbilder = new Map<string, HTMLCanvasElement>();

/** Ein Bandstück. Jede Form gibt es einmal je Bewegungsschritt als fertiges Bild. */
export function maleBand(x: Stift, r: Richtung, zu: Richtung[], t: number) {
  const takt = (((t * 4) % 1) + 1) % 1;
  if (hatBand()) {
    let maske = 0;
    for (const z of zu) maske |= 1 << ((z - r + 3) % 4);
    maleBand3d(x, r, maske & 7 || 2, Math.floor(takt * 12));
    return;
  }
  const n = Math.floor(takt * BILDER_JE_TAKT), k = `${r}${zu.join('')}/${n}`;
  let c = bandbilder.get(k);
  if (!c) {
    c = document.createElement('canvas');
    c.width = c.height = FEIN;
    const y = c.getContext('2d')!;
    y.scale(FEIN, FEIN);
    bandstueck(y, r, zu, n / BILDER_JE_TAKT / 4);
    bandbilder.set(k, c);
  }
  x.drawImage(c, 0, 0, 1, 1);
}

function bandstueck(x: Stift, r: Richtung, zu: Richtung[], t: number) {
  const offen = [r, ...zu], quer = r % 2 === 0;
  x.fillStyle = C.darkS;
  x.fillRect(0, 0, 1, 1);
  const arm = (k: number, i: number) => x.rect(k === 3 ? 0 : k === 1 ? 0.5 : i, k === 0 ? 0 : k === 2 ? 0.5 : i, k % 2 ? 0.5 : 1 - 2 * i, k % 2 ? 1 - 2 * i : 0.5);
  x.save();
  x.beginPath(); x.rect(0.13, 0.13, 0.74, 0.74); for (const k of offen) arm(k, 0.13);
  x.clip();
  x.fillStyle = '#54485b'; x.fillRect(0, 0, 1, 1);
  const g = quer ? x.createLinearGradient(0.13, 0, 0.87, 0) : x.createLinearGradient(0, 0.13, 0, 0.87);
  g.addColorStop(0, '#1b0f2499'); g.addColorStop(0.16, '#0000'); g.addColorStop(0.45, '#fff2e01c'); g.addColorStop(0.86, '#0000'); g.addColorStop(1, '#1b0f2470');
  // Gummirippen, die mitlaufen
  if (zu.length === 1 && zu[0] === (r + 2) % 4) {
    const s = r === 1 || r === 2 ? 1 : -1;
    for (let k = -1; k < 9; k++) {
      const q = (k + ((t * 2 * s * 8) % 1)) / 8;
      x.fillStyle = '#3b3143'; quer ? x.fillRect(0, q, 1, 0.022) : x.fillRect(q, 0, 0.022, 1);
      x.fillStyle = '#6d6076'; quer ? x.fillRect(0, q + 0.022, 1, 0.012) : x.fillRect(q + 0.022, 0, 0.012, 1);
    }
  }
  x.fillStyle = g; x.fillRect(0, 0, 1, 1);
  x.lineCap = x.lineJoin = 'round';
  for (let k = 0; k < 2; k++) {
    const q = (k / 2 + t * 2) % 1, [ix, iy] = SEITE[zu[0]], [ox, oy] = SEITE[r];
    x.save();
    x.translate(...aufBand(zu[0], r, q));
    x.rotate(q < 0.5 ? Math.atan2(0.5 - iy, 0.5 - ix) : Math.atan2(oy - 0.5, ox - 0.5));
    for (const [w, c, o] of [[0.085, '#2c2331', 0.015], [0.07, '#b3a4b8', 0]] as const) { x.strokeStyle = c; x.lineWidth = w; x.beginPath(); x.moveTo(-0.08, -0.2 + o); x.lineTo(0.08, o); x.lineTo(-0.08, 0.2 + o); x.stroke(); }
    x.restore();
  }
  x.restore();
  // Seitenleisten aus lackiertem Blech
  for (let k = 0; k < 4; k++) {
    if (offen.includes(k as Richtung)) continue;
    const [a, b, w, h] = k % 2 ? [k === 1 ? 0.89 : 0, 0, 0.11, 1] : [0, k === 2 ? 0.89 : 0, 1, 0.11];
    x.fillStyle = k === 0 || k === 3 ? C.ivory : ton(C.ivory, -0.1); x.fillRect(a, b, w, h);
    x.fillStyle = '#fff9'; k % 2 ? x.fillRect(a, 0, 0.02, 1) : x.fillRect(0, b, 1, 0.02);
    x.fillStyle = '#5a47584d'; k % 2 ? x.fillRect(a + w - 0.022, 0, 0.022, 1) : x.fillRect(0, b + h - 0.022, 1, 0.022);
    for (const q of [0.25, 0.75]) dot(x, k % 2 ? a + w / 2 : q, k % 2 ? q : b + h / 2, 0.018, C.steelS);
  }
}

const warenbilder = new Map<string, HTMLCanvasElement>();
/** q wählt eine von vier Formen eines Rohstoffs. */
export function zeichneWare(x: Stift, ware: Ware, a: number, b: number, q: number, id: PlanetId, z = 1) {
  const roh = ware === 'erz' || ware === 'roh' || ware === 'eis', form = roh ? Math.abs(Math.floor(q * 1.7)) % 4 : 0, k = `${id}${ware}${form}`;
  if (maleWare3d(x, ware, a, b, form, id, z)) return;
  let c = warenbilder.get(k);
  if (!c) {
    c = document.createElement('canvas');
    c.width = c.height = FEIN;
    const y = c.getContext('2d')!;
    y.scale(FEIN / 0.8, FEIN / 0.8);
    y.translate(0.4, 0.4);
    warenbild(y, ware, form, id);
    warenbilder.set(k, c);
  }
  x.drawImage(c, a - 0.4 * z, b - 0.4 * z, 0.8 * z, 0.8 * z);
}

function warenbild(x: Stift, ware: Ware, form: number, id: PlanetId) {
  const p = PLANETEN[id], schatten = (w: number, h: number, y: number) => { x.fillStyle = '#12081a66'; x.beginPath(); x.ellipse(0.025, y, w, h, 0, 0, TAU); x.fill(); };
  if (ware === 'rohr') {
    x.fillStyle = '#12081a66'; rr(x, -0.27, -0.06, 0.6, 0.28, 0.08); x.fill();
    x.fillStyle = verlauf(x, 0, -0.14, 0, 0.14, '#efeaf3', '#c3bccb', '#8b8494', '#575060'); rr(x, -0.3, -0.14, 0.6, 0.28, 0.05); x.fill();
    for (const a of [-0.25, 0.16]) { x.fillStyle = verlauf(x, 0, -0.15, 0, 0.15, '#ffdf94', C.gold, C.goldS); x.fillRect(a, -0.155, 0.09, 0.31); }
    x.fillStyle = '#2c2331'; x.beginPath(); x.ellipse(0.3, 0, 0.045, 0.13, 0, 0, TAU); x.fill();
    x.fillStyle = '#fff9'; x.fillRect(-0.14, -0.105, 0.28, 0.025);
  } else if (ware === 'barren') {
    // Gegossener Barren: Kegelstumpf mit heller Oberseite
    const c = p.barrenFarbe;
    schatten(0.21, 0.13, 0.08);
    x.fillStyle = verlauf(x, -0.2, 0, 0.2, 0, ton(c, -0.18), ton(c, -0.5)); x.beginPath(); x.moveTo(-0.2, 0.13); x.lineTo(-0.15, -0.13); x.lineTo(0.15, -0.13); x.lineTo(0.2, 0.13); x.closePath(); x.fill();
    x.fillStyle = verlauf(x, -0.15, -0.16, 0.12, 0.08, ton(c, 0.55), c, ton(c, -0.12)); rr(x, -0.145, -0.16, 0.29, 0.2, 0.03); x.fill();
    x.strokeStyle = ton(c, -0.35); x.lineWidth = 0.014; rr(x, -0.095, -0.125, 0.19, 0.13, 0.02); x.stroke();
    x.fillStyle = '#fffc'; x.fillRect(-0.12, -0.15, 0.2, 0.018);
  } else if (ware === 'stoff') {
    // Rolle mit Wicklungen
    const c = p.stoffFarbe;
    schatten(0.2, 0.17, 0.05);
    dot(x, 0, 0.02, 0.185, ton(c, -0.45));
    dot(x, 0, -0.01, 0.18, verlauf(x, -0.12, -0.14, 0.12, 0.14, ton(c, 0.45), c, ton(c, -0.25)));
    x.lineWidth = 0.011; x.strokeStyle = ton(c, -0.3); for (const r of [0.15, 0.12, 0.09]) { x.beginPath(); x.arc(0, -0.01, r, 0, TAU); x.stroke(); }
    dot(x, 0, -0.01, 0.06, C.ivory); dot(x, 0, -0.01, 0.036, C.dark);
  } else if (ware in TEILBILDER) {
    schatten(0.22, 0.18, 0.06);
    dot(x, 0, 0.015, 0.225, C.ivoryS);
    dot(x, 0, 0, 0.22, verlauf(x, -0.15, -0.15, 0.15, 0.15, '#fffaf0', C.ivory, '#dccfb8'));
    x.scale(0.2, 0.2); x.translate(-1, -1);
    TEILBILDER[ware as TeilId](x);
  } else {
    const e = ware === 'eis' ? 'eigen' : (ware as 'erz' | 'roh');
    let s = 40 + form * 977;
    const rnd = () => (s = (s * 16807) % 2147483647) / 2147483647;
    rnd();
    schatten(0.18, 0.11, 0.1);
    kristall(x, 0, 0.02, 0.17, p.farben[e], KRISTALL[id][e], rnd);
  }
}
