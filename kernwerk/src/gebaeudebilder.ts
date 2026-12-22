import type { PlanetId, Typ, Ware } from './daten';
import { FARBEN as C, GRUNDFIGUREN, TAU, block, can, dot, hex, klemme, mix, rr, stroke, zeichneWare } from './figuren';
import type { Figur, Stift } from './figuren';
import { maleZahnrad } from './teilebilder';

const rauch = (x: Stift, t: number, a: number, b: number, n = 3) => {
  for (let k = 0; k < n; k++) {
    const q = (t * 0.35 + k / n) % 1;
    dot(x, a + q * 0.35 + Math.sin(q * 5 + k) * 0.05, b - q * 0.9, 0.09 + q * 0.16, `rgba(240,230,235,${0.4 * (1 - q)})`);
  }
};
/** Dreht die Zeichnung eines 1 x 1 großen Gebäudes; Grundstellung ist nach rechts. */
const gedreht = (x: Stift, r: number, male: () => void) => {
  x.save();
  x.translate(0.5, 0.5);
  x.rotate(((r - 1) * Math.PI) / 2);
  x.translate(-0.5, -0.5);
  male();
  x.restore();
};
const pfeil = (x: Stift, a: number, b: number, c: string, z = 1) => stroke(x, [[a - 0.09 * z, b - 0.16 * z], [a + 0.09 * z, b], [a - 0.09 * z, b + 0.16 * z]], 0.1 * z, c);
const wellen = (x: Stift, p: PlanetId) => {
  const c = p === 'lava' ? '#ffd35e' : '#c9ecf8';
  stroke(x, [[0.06, 0.93], [0.3, 0.87], [0.62, 0.95], [0.94, 0.88]], 0.05, c);
};
const pumpe = (ware: Ware): Figur => ({
  hoehe: 0.5, lampen: [[0.5, 0.3, 0.5]],
  male(x, t, _o, p) {
    block(x, 0.08, 0.2, 0.84, 0.66, 0.08, C.dark, C.darkS);
    can(x, 0.38, 0.52, 0.24, 0.3, C.red, C.redS);
    x.save(); x.translate(0.38, 0.22); x.rotate(t * 4); stroke(x, [[-0.15, 0], [0.15, 0]], 0.07, C.ivory); stroke(x, [[0, -0.15], [0, 0.15]], 0.07, C.ivory); x.restore();
    stroke(x, [[0.6, 0.42], [0.78, 0.42], [0.78, 0.84]], 0.13, C.steel);
    zeichneWare(x, ware, 0.76, 0.24, 0.4, p, 0.8);
    wellen(x, p);
  },
});
const reaktor = (ring: string, mitte: string, hoehe: number): Figur => ({
  hoehe: 0.8, lampen: [[1, 0.7, 1.7]],
  male(x, t) {
    block(x, 0.06, 0.2, 1.88, 1.72, 0.1, C.dark, C.darkS);
    can(x, 1, 1.08, 0.78, hoehe, C.ivory, C.ivoryS);
    const b = 1.08 - hoehe;
    dot(x, 1, b, 0.6, C.dark);
    x.strokeStyle = ring; x.lineWidth = 0.16;
    x.beginPath(); x.arc(1, b, 0.42, 0, TAU); x.stroke();
    x.strokeStyle = mitte; x.lineWidth = 0.07;
    for (let k = 0; k < 3; k++) { x.beginPath(); x.arc(1, b, 0.42, t * 3 + (k * TAU) / 3, t * 3 + (k * TAU) / 3 + 0.9); x.stroke(); }
    dot(x, 1, b, 0.15 + 0.04 * Math.sin(t * 5), mitte);
    for (const a of [0.2, 1.8]) stroke(x, [[a, 0.6], [a, 1.62]], 0.14, C.red);
    x.fillStyle = ring; rr(x, 0.7, 1.5, 0.6, 0.14, 0.06); x.fill();
  },
});

export const FIGUREN: Record<Exclude<Typ, 'band'>, Figur> = {
  ...GRUNDFIGUREN,
  labor: {
    hoehe: 0.7, lampen: [[1, 0.8, 1.6]],
    male(x, t) {
      block(x, 0.06, 0.16, 1.88, 1.76, 0.1, C.dark, C.darkS);
      block(x, 0.16, 0.34, 1.68, 1.46, 0.3, C.ivory, C.ivoryS, 0.14);
      dot(x, 0.74, 0.72, 0.5, '#2f6d86');
      dot(x, 0.74, 0.72, 0.42, '#bfe8ee');
      x.fillStyle = '#fff8'; x.beginPath(); x.arc(0.62, 0.58, 0.16, 0, TAU); x.fill();
      stroke(x, [[0.74, 0.5], [0.74, 0.68], [0.56, 0.94], [0.92, 0.94], [0.74, 0.68]], 0.07, C.dark);
      dot(x, 0.74, 0.88, 0.09, C.red);
      for (let k = 0; k < 3; k++) { const q = (t * 0.7 + k / 3) % 1; dot(x, 0.72 + Math.sin(k * 4 + t) * 0.05, 0.82 - q * 0.4, 0.035, `rgba(217,66,31,${1 - q})`); }
      stroke(x, [[1.5, 0.9], [1.5, 0.24]], 0.08, C.steelS);
      x.save(); x.translate(1.5, 0.24); x.rotate(-0.6 + Math.sin(t * 0.8) * 0.5);
      x.fillStyle = C.steel; x.beginPath(); x.arc(0, 0, 0.27, 0, Math.PI); x.fill(); dot(x, 0, -0.1, 0.06, C.gold); x.restore();
      x.fillStyle = C.red; x.fillRect(0.16, 1.46, 1.68, 0.12);
      for (let k = 0; k < 4; k++) dot(x, 0.4 + k * 0.18, 1.66, 0.045, k === ((t * 3) | 0) % 4 ? C.gold : C.steelS);
    },
  },
  teilewerk: {
    hoehe: 0.6, lampen: [[1, 0.75, 1.5]],
    male(x, t, _o, p, g) {
      block(x, 0.06, 0.16, 1.88, 1.76, 0.1, C.dark, C.darkS);
      block(x, 0.16, 0.3, 1.68, 1.5, 0.34, C.ivory, C.ivoryS, 0.14);
      x.fillStyle = C.gold; x.fillRect(0.16, 1.36, 1.68, 0.13);
      x.fillStyle = '#4a3a30'; rr(x, 0.32, 0.1, 1.36, 1.08, 0.12); x.fill();
      for (const [a, b, r, s] of [[0.72, 0.52, 0.3, 1], [1.2, 0.82, 0.24, -1.25]] as const) {
        x.save(); x.translate(a, b); x.rotate(t * s * 1.6); maleZahnrad(x, 0, 0, r, s > 0 ? C.steel : C.gold); x.restore();
      }
      zeichneWare(x, g?.wahl && !g.wahl.startsWith('probe') ? (g.wahl as Ware) : 'zahnrad', 1.42, 0.38, 0, p, 1.1);
    },
  },
  tunnel: {
    hoehe: 0.25, lampen: [],
    male(x, _t, _o, _p, g) {
      const aus = g?.rolle === 'aus';
      gedreht(x, g?.richtung ?? 1, () => {
        x.fillStyle = C.darkS; x.fillRect(0, 0, 1, 1);
        x.fillStyle = '#5d5063'; x.fillRect(aus ? 0.4 : 0, 0.11, 0.6, 0.78);
        x.fillStyle = '#120c18'; x.fillRect(aus ? 0.36 : 0.4, 0.11, 0.24, 0.78);
        x.fillStyle = C.ivory; rr(x, aus ? 0 : 0.56, 0.02, 0.44, 0.96, 0.08); x.fill();
        x.fillStyle = C.red; x.fillRect(aus ? 0.34 : 0.56, 0.02, 0.1, 0.96);
        pfeil(x, aus ? 0.16 : 0.83, 0.5, C.dark, 0.9);
      });
    },
  },
  verteiler: {
    hoehe: 0.25, lampen: [],
    male(x) {
      block(x, 0.03, 0.16, 0.94, 0.8, 0.14, C.ivory, C.ivoryS);
      stroke(x, [[0.22, 0.44], [0.46, 0.44], [0.74, 0.22]], 0.1, C.red);
      stroke(x, [[0.46, 0.44], [0.74, 0.66]], 0.1, C.red);
      dot(x, 0.22, 0.44, 0.09, C.dark);
    },
  },
  filter: {
    hoehe: 0.25, lampen: [],
    male(x, _t, _o, p, g) {
      block(x, 0.03, 0.16, 0.94, 0.8, 0.14, C.dark, C.darkS);
      gedreht(x, g?.richtung ?? 1, () => pfeil(x, 0.85, 0.46, C.gold, 1.1));
      dot(x, 0.45, 0.42, 0.27, C.ivory);
      zeichneWare(x, (g?.wahl as Ware) ?? 'barren', 0.45, 0.42, 0.4, p, 1.05);
    },
  },
  puffer: {
    hoehe: 0.5, lampen: [],
    male(x, _t, _o, _p, g) {
      block(x, 0.04, 0.22, 0.92, 0.72, 0.3, C.ivory, C.ivoryS);
      x.fillStyle = C.red; x.fillRect(0.04, 0.64, 0.92, 0.1);
      const voll = klemme((g?.ausgang?.length ?? 60) / 200);
      x.fillStyle = C.dark; rr(x, 0.18, 0.04, 0.64, 0.46, 0.06); x.fill();
      x.fillStyle = C.gold; x.fillRect(0.23, 0.45 - 0.36 * voll, 0.54, 0.36 * voll);
    },
  },
  akku: {
    hoehe: 0.6, lampen: [[0.5, 0.4, 0.5]],
    male(x, t, _o, _p, g) {
      block(x, 0.05, 0.16, 0.9, 0.78, 0.08, C.dark, C.darkS);
      for (const a of [0.29, 0.71]) {
        can(x, a, 0.62, 0.18, 0.44, C.ivory, C.ivoryS);
        dot(x, a, 0.18, 0.08, C.gold);
        x.fillStyle = C.dark; x.fillRect(a - 0.05, 0.42, 0.1, 0.32);
        x.fillStyle = !g || g.arbeitet ? '#7fd06a' : C.steelS; x.fillRect(a - 0.05, 0.5 + 0.03 * Math.sin(t * 3 + a * 5), 0.1, 0.22);
      }
    },
  },
  grossmine: {
    hoehe: 1, lampen: [[1, 0.2, 1]],
    male(x, t) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.1, C.dark, C.darkS);
      for (const [a, b] of [[0.5, 0.66], [1.5, 0.66], [0.5, 1.46], [1.5, 1.46]] as const) {
        dot(x, a, b, 0.3, '#1c1118');
        x.save(); x.translate(a, b); x.rotate(t * 6 + a); hex(x, 0, 0, 0.23, C.steel); hex(x, 0, 0, 0.12, C.steelS); x.restore();
      }
      for (const [a, b] of [[0.16, 0.4], [1.84, 0.4], [0.16, 1.76], [1.84, 1.76]]) stroke(x, [[a, b], [mix(a, 1, 0.75), 0.42]], 0.12, b > 1 ? C.red : C.redS);
      block(x, 0.62, 0.4, 0.76, 0.46, 0.3, C.ivory, C.ivoryS);
      dot(x, 1, 0.32, 0.1, C.gold);
    },
  },
  grossschmelze: {
    hoehe: 1, lampen: [[1, 1.5, 1.8], [0.55, -0.1, 0.6], [1.45, -0.1, 0.6]],
    male(x, t) {
      block(x, 0.04, 0.2, 1.92, 1.74, 0.1, C.dark, C.darkS);
      block(x, 0.16, 0.5, 1.68, 1.22, 0.46, C.ivory, C.ivoryS, 0.14);
      x.fillStyle = C.red; x.fillRect(0.16, 1.28, 1.68, 0.12);
      for (const a of [0.55, 1.45]) { can(x, a, 0.5, 0.26, 0.5, C.steelS, C.dark); dot(x, a, 0, 0.17, C.hot); rauch(x, t + a, a, -0.06); }
      x.fillStyle = C.hot; rr(x, 0.5, 1.46, 1, 0.26, 0.1); x.fill();
      x.fillStyle = '#ffd873'; rr(x, 0.62 + 0.03 * Math.sin(t * 5), 1.56, 0.76, 0.14, 0.06); x.fill();
    },
  },
  lavaschmelze: {
    hoehe: 0.8, lampen: [[0.5, 0.7, 1.1]],
    male(x, t, o, p) {
      GRUNDFIGUREN.schmelze.male(x, t);
      x.fillStyle = C.gold; x.beginPath(); x.arc(0.5, 0.2, 0.38, 0, TAU); x.arc(0.5, 0.2, 0.3, 0, TAU, true); x.fill();
      stroke(x, [[0.08, 0.86], [0.08, 0.5]], 0.1, '#ff7a1f');
      stroke(x, [[0.92, 0.86], [0.92, 0.5]], 0.1, '#ff7a1f');
      void o; wellen(x, p);
    },
  },
  station: {
    hoehe: 0.35, lampen: [[1, 0.9, 1.2]],
    male(x, _t, _o, p, g) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.2, C.ivory, C.ivoryS, 0.14);
      dot(x, 1, 0.86, 0.68, C.dark);
      x.strokeStyle = g?.rolle === 'aus' ? C.gold : C.red; x.lineWidth = 0.09; x.beginPath(); x.arc(1, 0.86, 0.58, 0, TAU); x.stroke();
      if (!g?.flug && g?.rolle !== 'aus') maleDrohne(x, 1, 0.86, 0);
      if (g?.rolle === 'aus') zeichneWare(x, (g.wahl as Ware) ?? 'barren', 1, 0.86, 0.4, p, 1.8);
    },
  },
  frachter: {
    hoehe: 1.3, lampen: [[1, 1.4, 1.3]],
    male(x, _t, _o, _p, g) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.1, C.dark, C.darkS);
      dot(x, 1, 1.1, 0.7, C.steelS); dot(x, 1, 1.1, 0.58, C.darkS);
      const q = g?.arbeitet ? g.fortschritt! : 0, hoch = g?.arbeitet ? (q < 0.4 ? (q / 0.4) ** 2 : q > 0.6 ? ((1 - q) / 0.4) ** 2 : 1) * 14 : 0;
      if (hoch > 13.9) return;
      x.save(); x.translate(0, -hoch);
      if (hoch) { dot(x, 1, 1.75, 0.2, C.hot); dot(x, 1, 1.95, 0.13, '#ffd873'); }
      x.fillStyle = C.redS; x.beginPath(); x.moveTo(0.4, 1.6); x.lineTo(0.75, 0.9); x.lineTo(1.25, 0.9); x.lineTo(1.6, 1.6); x.fill();
      x.fillStyle = C.ivoryS; x.beginPath(); x.moveTo(1, -0.55); x.quadraticCurveTo(1.5, 0.2, 1.32, 1.55); x.lineTo(0.68, 1.55); x.quadraticCurveTo(0.5, 0.2, 1, -0.55); x.fill();
      x.fillStyle = C.ivory; x.beginPath(); x.moveTo(1, -0.55); x.quadraticCurveTo(0.5, 0.2, 0.68, 1.55); x.lineTo(1.08, 1.55); x.quadraticCurveTo(1.18, 0.2, 1, -0.55); x.fill();
      x.fillStyle = C.red; x.fillRect(0.65, 1.2, 0.7, 0.14);
      dot(x, 1, 0.42, 0.18, C.steelS); dot(x, 1, 0.42, 0.12, '#8fe3f2');
      x.restore();
    },
  },
  pumpe: pumpe('eis'),
  lavapumpe: pumpe('erz'),
  methan: {
    hoehe: 0.9, lampen: [[1, 1.4, 1.5]],
    male(x, t) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.1, C.dark, C.darkS);
      can(x, 0.62, 1.02, 0.46, 0.44, '#d9b8e8', '#8a63a5');
      dot(x, 0.62, 0.58, 0.3, '#b98fd0');
      block(x, 1.16, 0.6, 0.66, 1.06, 0.4, C.ivory, C.ivoryS);
      can(x, 1.49, 0.5, 0.16, 0.6, C.steelS, C.dark); rauch(x, t, 1.49, -0.12);
      stroke(x, [[0.9, 1.4], [1.3, 1.4]], 0.14, C.red);
      dot(x, 1.49, 1.42, 0.15, C.hot); dot(x, 1.49, 1.44, 0.07 + 0.03 * Math.sin(t * 6), '#ffd873');
    },
  },
  fusion: reaktor('#8fe3f2', '#ffffff', 0.44),
  magma: reaktor('#ff7a1f', '#ffd25a', 0.4),
};

export function maleDrohne(x: Stift, a: number, b: number, t: number) {
  for (const [u, v] of [[-0.3, -0.18], [0.3, -0.18], [-0.3, 0.2], [0.3, 0.2]]) {
    stroke(x, [[a, b], [a + u, b + v]], 0.07, C.steelS);
    dot(x, a + u, b + v, 0.15, t ? '#d6d0dea0' : C.steel);
    dot(x, a + u, b + v, 0.04, C.darkS);
  }
  block(x, a - 0.16, b - 0.1, 0.32, 0.22, 0.05, C.red, C.redS);
}
