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
/** Quader von schräg oben: Dach und Vorderseite. */
export function block(x: Stift, a: number, b: number, w: number, d: number, h: number, top: string, side: string, r = 0.06) {
  x.fillStyle = side;
  rr(x, a, b - h, w, d + h, r);
  x.fill();
  x.fillStyle = top;
  rr(x, a, b - h, w, d, r);
  x.fill();
}
export function can(x: Stift, a: number, b: number, r: number, h: number, top: string, side: string) {
  x.fillStyle = side;
  x.beginPath();
  x.arc(a, b, r, 0, Math.PI);
  x.lineTo(a - r, b - h);
  x.arc(a, b - h, r, Math.PI, TAU);
  x.closePath();
  x.fill();
  x.fillStyle = top;
  x.beginPath();
  x.arc(a, b - h, r, 0, TAU);
  x.fill();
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
        dot(x, 0.5 + q * 0.35 + Math.sin(q * 5 + k) * 0.05, -0.12 - q * 0.9, 0.09 + q * 0.16, `rgba(240,230,235,${0.4 * (1 - q)})`);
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
        dot(x, 1 + Math.sin(k * 9 + q * 3) * 0.2 + q * 0.3, 0.4 - q * 1.2, 0.12 + q * 0.24, `rgba(255,235,225,${0.38 * (1 - q)})`);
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
          dot(x, a + q * 0.35, 0.2 - q * 1.1, 0.12 + q * 0.22, `rgba(245,235,235,${0.4 * (1 - q)})`);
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
