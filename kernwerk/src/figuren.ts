import { PLANETEN } from './daten';
import type { PlanetId, TeilId, Typ, Ware } from './daten';
import type { Gebaeude, Richtung } from './fabrik';
import { TEILBILDER } from './teilebilder';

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

export function rr(x: Stift, a: number, b: number, w: number, h: number, r: number) {
  x.beginPath();
  x.roundRect(a, b, w, h, r);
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
}
export function hex(x: Stift, a: number, b: number, r: number, c: string, q = 0) {
  x.fillStyle = c;
  x.beginPath();
  for (let k = 0; k < 6; k++) x.lineTo(a + Math.cos((k * TAU) / 6 + q) * r, b + Math.sin((k * TAU) / 6 + q) * r);
  x.closePath();
  x.fill();
}

/** Mitte jeder Seite eines Felds. */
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

export function maleBand(x: Stift, r: Richtung, zu: Richtung[], t: number) {
  x.fillStyle = C.darkS;
  x.fillRect(0, 0, 1, 1);
  x.fillStyle = '#5d5063';
  x.fillRect(0.11, 0.11, 0.78, 0.78);
  const offen = [r, ...zu];
  for (const k of offen) x.fillRect(k === 3 ? 0 : k === 1 ? 0.8 : 0.11, k === 0 ? 0 : k === 2 ? 0.8 : 0.11, k % 2 ? 0.2 : 0.78, k % 2 ? 0.78 : 0.2);
  x.strokeStyle = '#a294a8';
  x.lineWidth = 0.07;
  x.lineCap = x.lineJoin = 'round';
  for (let k = 0; k < 2; k++) {
    const q = (k / 2 + t * 2) % 1;
    const [ix, iy] = SEITE[zu[0]],
      [ox, oy] = SEITE[r];
    x.save();
    x.translate(...aufBand(zu[0], r, q));
    x.rotate(q < 0.5 ? Math.atan2(0.5 - iy, 0.5 - ix) : Math.atan2(oy - 0.5, ox - 0.5));
    x.beginPath();
    x.moveTo(-0.08, -0.2);
    x.lineTo(0.08, 0);
    x.lineTo(-0.08, 0.2);
    x.stroke();
    x.restore();
  }
  x.fillStyle = C.ivory;
  for (let k = 0; k < 4; k++)
    if (!offen.includes(k as Richtung)) k % 2 ? x.fillRect(k === 1 ? 0.9 : 0, 0, 0.1, 1) : x.fillRect(0, k === 2 ? 0.9 : 0, 1, 0.1);
}

export function zeichneWare(x: Stift, ware: Ware, a: number, b: number, q: number, id: PlanetId, z = 1) {
  const p = PLANETEN[id];
  x.save();
  x.translate(a, b);
  x.scale(z, z);
  if (ware === 'rohr') {
    x.fillStyle = '#0005';
    rr(x, -0.27, -0.07, 0.58, 0.28, 0.05);
    x.fill();
    x.fillStyle = C.steelS;
    rr(x, -0.29, -0.14, 0.58, 0.28, 0.05);
    x.fill();
    x.fillStyle = '#d6d0de';
    rr(x, -0.29, -0.14, 0.58, 0.16, 0.05);
    x.fill();
    x.fillStyle = C.gold;
    x.fillRect(-0.25, -0.15, 0.09, 0.3);
    x.fillRect(0.16, -0.15, 0.09, 0.3);
  } else if (ware === 'barren') {
    x.fillStyle = '#0005';
    rr(x, -0.15, -0.08, 0.32, 0.25, 0.04);
    x.fill();
    x.fillStyle = p.barrenFarbe;
    rr(x, -0.16, -0.14, 0.32, 0.25, 0.05);
    x.fill();
    x.fillStyle = '#fff7';
    x.fillRect(-0.11, -0.1, 0.22, 0.06);
  } else if (ware === 'stoff') {
    dot(x, 0.02, 0.05, 0.17, '#0005');
    dot(x, 0, 0, 0.17, p.stoffFarbe);
    dot(x, 0, 0, 0.1, '#fff6');
    dot(x, 0, 0, 0.05, C.dark);
  } else if (ware in TEILBILDER) {
    dot(x, 0.02, 0.05, 0.22, '#0005');
    dot(x, 0, 0, 0.22, C.ivory);
    x.scale(0.2, 0.2);
    x.translate(-1, -1);
    TEILBILDER[ware as TeilId](x);
  } else {
    const f = p.farben[ware === 'eis' ? 'eigen' : (ware as 'erz' | 'roh')];
    hex(x, 0.02, 0.06, 0.17, '#0005', q);
    hex(x, 0, 0, 0.17, f[0], q);
    hex(x, -0.03, -0.04, 0.08, f[1], q);
  }
  x.restore();
}
