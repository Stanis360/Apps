import { ausLager } from './daten';
import type { PlanetId, Typ, Ware } from './daten';
import { FARBEN as C, GRUNDFIGUREN, TAU, block, can, dampf, dot, hex, klemme, mix, rr, stroke, zeichneWare } from './figuren';
import type { Figur, Stift } from './figuren';
import { maleZahnrad } from './teilebilder';
import { hatHaus, maleHaus, maleTunnel3d } from './bilder3d';

const rauch = (x: Stift, t: number, a: number, b: number, n = 3) => {
  for (let k = 0; k < n; k++) {
    const q = (t * 0.35 + k / n) % 1;
    dampf(x, a + q * 0.35 + Math.sin(q * 5 + k) * 0.05, b - q * 0.9, 0.09 + q * 0.18, 0.75 * (1 - q));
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
  const c = { eis: '#c9ecf8', lava: '#ffd35e', wueste: '#fff0cf', salz: '#fbe3ec' }[p];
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

const GEZEICHNET: Record<Exclude<Typ, 'band'>, Figur> = {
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
      zeichneWare(x, g?.wahl && !ausLager(g.wahl) ? (g.wahl as Ware) : 'zahnrad', 1.42, 0.38, 0, p, 1.1);
    },
  },
  mast: {
    hoehe: 1.3, lampen: [[0.5, -0.5, 0.8]],
    male(x, t, _o, _p, g) {
      block(x, 0.2, 0.56, 0.6, 0.38, 0.08, C.dark, C.darkS);
      stroke(x, [[0.3, 0.66], [0.46, -0.4]], 0.07, C.steel);
      stroke(x, [[0.7, 0.66], [0.54, -0.4]], 0.07, C.steelS);
      stroke(x, [[0.33, 0.45], [0.64, 0.24], [0.39, 0.03], [0.59, -0.16]], 0.05, C.steel);
      for (const [b, r] of [[-0.2, 0.3], [-0.42, 0.22]] as const) {
        x.strokeStyle = C.red; x.lineWidth = 0.09;
        x.beginPath(); x.ellipse(0.5, b, r, r * 0.38, 0, 0, TAU); x.stroke();
      }
      dot(x, 0.5, -0.58, 0.13, !g || g.arbeitet ? C.gold : C.steelS);
      if (!g?.arbeitet) return;
      const q = (t * 0.6) % 1;
      x.strokeStyle = `rgba(255,214,90,${0.9 * (1 - q)})`; x.lineWidth = 0.05;
      x.beginPath(); x.ellipse(0.5, -0.58, 0.15 + q * 0.6, (0.15 + q * 0.6) * 0.45, 0, 0, TAU); x.stroke();
    },
  },
  umspannwerk: {
    hoehe: 1.5, lampen: [[1, -0.5, 1.3], [0.4, 0.9, 0.5], [1.6, 0.9, 0.5]],
    male(x, t, _o, _p, g) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.1, C.dark, C.darkS);
      // Zwei Transformatoren mit Kühlrippen
      for (const a of [0.14, 1.3]) {
        block(x, a, 0.86, 0.56, 0.82, 0.34, C.ivory, C.ivoryS);
        for (let k = 0; k < 4; k++) { x.fillStyle = C.ivoryS; x.fillRect(a + 0.08 + k * 0.12, 0.6, 0.05, 0.66); }
        x.fillStyle = C.red; x.fillRect(a, 1.4, 0.56, 0.1);
        for (const u of [0.16, 0.4]) { stroke(x, [[a + u, 0.56], [a + u, 0.34]], 0.09, C.steel); dot(x, a + u, 0.32, 0.08, C.gold); }
      }
      // Gittermast in der Mitte
      stroke(x, [[0.72, 1.62], [0.94, -0.62]], 0.09, C.steel);
      stroke(x, [[1.28, 1.62], [1.06, -0.62]], 0.09, C.steelS);
      stroke(x, [[0.75, 1.3], [1.22, 1.0], [0.81, 0.7], [1.16, 0.4], [0.87, 0.1], [1.1, -0.2]], 0.06, C.steel);
      for (const [b, r] of [[0.02, 0.62], [-0.3, 0.48], [-0.58, 0.34]] as const) {
        x.strokeStyle = C.red; x.lineWidth = 0.11;
        x.beginPath(); x.ellipse(1, b, r, r * 0.36, 0, 0, TAU); x.stroke();
      }
      dot(x, 1, -0.8, 0.18, !g || g.arbeitet ? C.gold : C.steelS); dot(x, 0.95, -0.85, 0.06, '#fff8');
      if (!g?.arbeitet) return;
      for (const v of [0, 0.5]) {
        const q = (t * 0.5 + v) % 1, r = 0.2 + q * 1.1;
        x.strokeStyle = `rgba(255,214,90,${0.8 * (1 - q)})`; x.lineWidth = 0.06;
        x.beginPath(); x.ellipse(1, -0.8, r, r * 0.42, 0, 0, TAU); x.stroke();
      }
    },
  },
  taktgeber: {
    hoehe: 0.7, lampen: [[0.5, 0.1, 0.8]],
    male(x, t, _o, _p, g) {
      const an = !g || g.arbeitet;
      block(x, 0.05, 0.16, 0.9, 0.78, 0.1, C.dark, C.darkS);
      for (const [a, b] of [[0.16, 0.26], [0.84, 0.26], [0.16, 0.8], [0.84, 0.8]]) { can(x, a, b, 0.1, 0.12, C.red, C.redS); }
      can(x, 0.5, 0.62, 0.3, 0.3, C.ivory, C.ivoryS);
      // Pendelnder Ring um einen leuchtenden Kern
      const q = an ? (t * 1.6) % 1 : 0, b = 0.24;
      dot(x, 0.5, b, 0.22, '#1c1118');
      dot(x, 0.5, b, 0.13 + 0.05 * (1 - q), an ? '#8fe3f2' : C.steelS); dot(x, 0.5, b, 0.07, an ? '#fff' : C.steel);
      x.strokeStyle = C.gold; x.lineWidth = 0.07;
      for (const s of [0, Math.PI]) { x.beginPath(); x.arc(0.5, b, 0.27, t * 5 + s, t * 5 + s + 1.9); x.stroke(); }
      if (!an) return;
      x.strokeStyle = `rgba(143,227,242,${0.75 * (1 - q)})`; x.lineWidth = 0.05;
      x.beginPath(); x.ellipse(0.5, 0.5, 0.3 + q * 0.55, 0.26 + q * 0.5, 0, 0, TAU); x.stroke();
    },
  },
  laterne: {
    hoehe: 1, lampen: [[0.5, -0.2, 2.6]],
    male(x) {
      can(x, 0.5, 0.76, 0.2, 0.08, C.dark, C.darkS);
      stroke(x, [[0.5, 0.72], [0.5, -0.06]], 0.09, C.steelS);
      x.fillStyle = '#ffe7a6'; rr(x, 0.34, -0.36, 0.32, 0.32, 0.08); x.fill();
      dot(x, 0.5, -0.2, 0.1, '#fff');
      x.strokeStyle = C.dark; x.lineWidth = 0.04; rr(x, 0.34, -0.36, 0.32, 0.32, 0.08); x.stroke();
      x.fillStyle = C.pan; x.beginPath(); x.moveTo(0.22, -0.34); x.lineTo(0.36, -0.52); x.lineTo(0.64, -0.52); x.lineTo(0.78, -0.34); x.fill();
      stroke(x, [[0.24, -0.35], [0.76, -0.35]], 0.05, C.ivory);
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
  sandpumpe: pumpe('erz'),
  solepumpe: pumpe('eis'),
  rampe: {
    hoehe: 1.6, lampen: [[1, 1.4, 1.5], [1.75, -0.7, 0.4]],
    male(x, _t, _o, _p, g) {
      block(x, 0.04, 0.2, 1.92, 1.74, 0.1, C.dark, C.darkS);
      dot(x, 0.86, 1.2, 0.66, C.steelS); dot(x, 0.86, 1.2, 0.52, '#1c1118');
      // Startturm mit Streben
      x.fillStyle = C.redS; x.fillRect(1.56, -0.7, 0.1, 2.1); x.fillStyle = C.red; x.fillRect(1.74, -0.7, 0.1, 2.1);
      for (let k = 0; k < 5; k++) stroke(x, [[1.61, -0.6 + k * 0.4], [1.79, -0.2 + k * 0.4]], 0.06, C.red);
      dot(x, 1.7, -0.74, 0.08, C.gold);
      const n = Object.values(g?.eingang ?? {}).reduce((a, b) => a + b, 0), voll = g?.eingang ? klemme(n / 720) : 1;
      // Das Schiff wächst mit der Ladung aus dem Gerüst.
      if (voll > 0) {
        x.save(); x.beginPath(); x.rect(-0.2, mix(1.62, -1.2, voll), 2, 3); x.clip();
        x.fillStyle = C.redS; x.beginPath(); x.moveTo(0.22, 1.62); x.lineTo(0.56, 0.8); x.lineTo(1.16, 0.8); x.lineTo(1.5, 1.62); x.fill();
        x.fillStyle = C.ivoryS; x.beginPath(); x.moveTo(0.86, -1.1); x.quadraticCurveTo(1.42, -0.2, 1.24, 1.5); x.lineTo(0.48, 1.5); x.quadraticCurveTo(0.3, -0.2, 0.86, -1.1); x.fill();
        x.fillStyle = C.ivory; x.beginPath(); x.moveTo(0.86, -1.1); x.quadraticCurveTo(0.3, -0.2, 0.48, 1.5); x.lineTo(0.94, 1.5); x.quadraticCurveTo(1.06, -0.2, 0.86, -1.1); x.fill();
        x.fillStyle = C.red; x.fillRect(0.42, 1, 0.88, 0.16); dot(x, 0.86, 0.1, 0.2, C.steelS); dot(x, 0.86, 0.1, 0.14, '#8fe3f2'); x.restore();
      }
      stroke(x, [[1.24, 0.5], [1.6, 0.5]], 0.09, C.gold);
    },
  },
  turm: {
    hoehe: 1.5, lampen: [[1, -0.6, 1]],
    male(x, t) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.06, '#8a5c42', '#54301f');
      const spiegel = (a: number, b: number) => { stroke(x, [[a, b + 0.16], [a, b]], 0.06, C.dark); x.save(); x.translate(a, b); x.rotate(Math.atan2(1 - b - 1.2, 1 - a) * 0.3); x.fillStyle = '#cfe6f2'; rr(x, -0.19, -0.12, 0.38, 0.22, 0.04); x.fill(); x.fillStyle = '#fff'; x.fillRect(-0.14, -0.08, 0.12, 0.05); x.restore(); };
      for (const [a, b] of [[0.32, 0.5], [1.68, 0.5], [0.26, 1], [1.74, 1]]) spiegel(a, b);
      can(x, 1, 1.14, 0.3, 0.1, C.dark, C.darkS);
      x.fillStyle = C.ivoryS; x.beginPath(); x.moveTo(0.8, 1.08); x.lineTo(0.9, -0.5); x.lineTo(1.1, -0.5); x.lineTo(1.2, 1.08); x.fill();
      x.fillStyle = C.ivory; x.beginPath(); x.moveTo(0.8, 1.08); x.lineTo(0.9, -0.5); x.lineTo(1, -0.5); x.lineTo(1, 1.08); x.fill();
      can(x, 1, -0.44, 0.2, 0.24, C.red, C.redS);
      dot(x, 1, -0.56, 0.15 + 0.02 * Math.sin(t * 4), '#ffd873'); dot(x, 1, -0.56, 0.08, '#fff');
      for (const [a, b] of [[0.42, 1.52], [1, 1.66], [1.58, 1.52]]) spiegel(a, b);
    },
  },
  osmose: {
    hoehe: 0.6, lampen: [[1, 1, 1.2]],
    male(x, t) {
      block(x, 0.06, 0.2, 1.88, 1.72, 0.1, C.dark, C.darkS);
      block(x, 0.18, 0.5, 0.72, 1.16, 0.36, C.ivory, C.ivoryS); block(x, 1.1, 0.5, 0.72, 1.16, 0.36, C.ivory, C.ivoryS);
      x.fillStyle = '#23766f'; rr(x, 0.27, 0.24, 0.54, 0.94, 0.08); x.fill(); x.fillStyle = '#2f6d86'; rr(x, 1.19, 0.24, 0.54, 0.94, 0.08); x.fill();
      for (let k = 0; k < 5; k++) { const q = (t * 0.4 + k / 5) % 1; dot(x, 0.38 + (k % 3) * 0.16, 1.1 - q * 0.8, 0.05, `rgba(181,240,230,${1 - q})`); dot(x, 1.3 + (k % 3) * 0.16, 1.1 - q * 0.8, 0.05, `rgba(143,227,242,${1 - q})`); }
      x.fillStyle = C.gold; x.fillRect(0.93, 0.16, 0.14, 1.5); for (let k = 0; k < 5; k++) { x.fillStyle = C.goldS; x.fillRect(0.93, 0.28 + k * 0.28, 0.14, 0.06); }
      stroke(x, [[0.54, 1.5], [0.54, 1.72], [1.46, 1.72], [1.46, 1.5]], 0.11, C.red);
    },
  },
  sonnenofen: {
    hoehe: 0.7, lampen: [],
    male(x, t, _o, _p, g) {
      block(x, 0.04, 0.2, 0.92, 0.74, 0.08, C.dark, C.darkS);
      can(x, 0.6, 0.66, 0.24, 0.26, C.ivory, C.ivoryS); dot(x, 0.6, 0.4, 0.16, '#2c1a1c');
      if (!g || g.arbeitet) { x.fillStyle = '#fff0a066'; x.beginPath(); x.moveTo(0.2, -0.02); x.lineTo(0.32, 0.42); x.lineTo(0.6, 0.42); x.fill(); dot(x, 0.6, 0.4, 0.12 + 0.015 * Math.sin(t * 7), '#ffd873'); dot(x, 0.6, 0.4, 0.06, '#fff'); }
      x.save(); x.translate(0.24, 0.2); x.rotate(-0.55); x.fillStyle = C.steelS; x.beginPath(); x.ellipse(-0.04, 0.03, 0.16, 0.36, 0, 0, TAU); x.fill(); x.fillStyle = '#cfe6f2'; x.beginPath(); x.ellipse(0, 0, 0.13, 0.32, 0, 0, TAU); x.fill(); x.fillStyle = '#fff'; x.beginPath(); x.ellipse(0.02, -0.12, 0.05, 0.12, 0, 0, TAU); x.fill(); x.restore();
      x.fillStyle = C.red; x.fillRect(0.38, 0.72, 0.44, 0.07);
    },
  },
  elektrolyse: {
    hoehe: 0.6, lampen: [[0.5, 0.4, 0.9]],
    male(x, t) {
      block(x, 0.04, 0.16, 0.92, 0.78, 0.26, C.ivory, C.ivoryS);
      x.fillStyle = '#6b2f5c'; rr(x, 0.14, 0, 0.72, 0.5, 0.08); x.fill(); x.fillStyle = '#ff9fb8'; rr(x, 0.18, 0.12, 0.64, 0.34, 0.06); x.fill();
      for (const [a, c] of [[0.3, C.dark], [0.5, C.red], [0.7, C.dark]] as const) { x.fillStyle = c; x.fillRect(a - 0.045, -0.22, 0.09, 0.52); }
      stroke(x, [[0.22, -0.2], [0.78, -0.2]], 0.08, C.gold);
      for (let k = 0; k < 3; k++) { const q = (t * 0.8 + k / 3) % 1; dot(x, 0.4 + k * 0.1, 0.36 - q * 0.3, 0.035, `rgba(255,255,255,${1 - q})`); }
      x.fillStyle = C.red; x.fillRect(0.04, 0.78, 0.92, 0.08);
    },
  },
  solarteich: {
    hoehe: 0.2, lampen: [[1, 1, 1.1]],
    male(x, t) {
      block(x, 0.02, 0.12, 1.96, 1.82, 0.1, C.ivory, C.ivoryS, 0.3);
      for (const [r, c] of [[0, '#c65f86'], [0.16, '#e58aa4'], [0.34, '#ffb27a'], [0.52, '#ffd873']] as const) { x.fillStyle = c; rr(x, 0.16 + r, 0.16 + r * 0.9, 1.68 - 2 * r, 1.52 - 1.8 * r, 0.26); x.fill(); }
      for (let k = 0; k < 3; k++) stroke(x, [[0.4 + k * 0.14, 0.5 + k * 0.34 + Math.sin(t + k) * 0.03], [0.8 + k * 0.2, 0.46 + k * 0.34]], 0.05, '#fff9');
      block(x, 1.44, 1.38, 0.44, 0.38, 0.2, C.red, C.redS); dot(x, 1.66, 1.37, 0.08, C.gold);
    },
  },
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

const ringe = (x: Stift, a: number, b: number, t: number, r: number, farbe: string, n = 1) => {
  for (let k = 0; k < n; k++) {
    const q = (t * 0.6 + k / n) % 1;
    x.strokeStyle = `rgba(${farbe},${0.85 * (1 - q)})`; x.lineWidth = 0.045;
    x.beginPath(); x.ellipse(a, b, 0.13 + q * r, (0.13 + q * r) * 0.82, 0, 0, TAU); x.stroke();
  }
};
/** Was sich je nach Zustand ändert und deshalb über das 3D-Bild gezeichnet wird. */
const DARUEBER: Partial<Record<Typ, Figur['male']>> = {
  teilewerk: (x, _t, _o, p, g) => zeichneWare(x, g?.wahl && !ausLager(g.wahl) ? (g.wahl as Ware) : 'zahnrad', 1, 1.68, 0, p, 1.05),
  filter(x, _t, _o, p, g) {
    x.save(); x.translate(0, -0.2); gedreht(x, g?.richtung ?? 1, () => pfeil(x, 0.9, 0.5, C.gold, 0.9)); x.restore();
    zeichneWare(x, (g?.wahl as Ware) ?? 'barren', 0.5, 0.28, 0.4, p, 0.9);
  },
  puffer(x, _t, _o, _p, g) {
    const voll = klemme((g?.ausgang?.length ?? 60) / 200);
    for (let k = 0; k < 8; k++) { x.fillStyle = k < voll * 8 ? (k > 5 ? '#ff8a34' : '#ffce5a') : '#3b2f3f'; x.fillRect(0.265 + k * 0.059, 0.682, 0.047, 0.078); }
  },
  mast: (x, t, _o, _p, g) => { if (g?.arbeitet) ringe(x, 0.5, -0.83, t, 0.55, '255,214,90'); },
  umspannwerk: (x, t, _o, _p, g) => { if (g?.arbeitet) ringe(x, 1, -0.93, t, 1, '255,214,90', 2); },
  taktgeber: (x, t, _o, _p, g) => { if (!g || g.arbeitet) ringe(x, 0.5, 0.05, t, 0.5, '143,227,242'); },
  station(x, _t, _o, p, g) {
    if (g?.rolle === 'aus') zeichneWare(x, (g.wahl as Ware) ?? 'barren', 1, 0.6, 0.4, p, 1.5);
    else if (!g?.flug) maleDrohne(x, 1, 0.64, 0);
  },
  frachter(x, _t, _o, _p, g) {
    const q = g?.arbeitet ? g.fortschritt! : 0, hoch = g?.arbeitet ? (q < 0.4 ? (q / 0.4) ** 2 : q > 0.6 ? ((1 - q) / 0.4) ** 2 : 1) * 14 : 0;
    if (hoch > 13.9 || !hatHaus('frachter_schiff')) return;
    x.save(); x.translate(0, -hoch);
    if (hoch) flamme(x, 1, 0.92, 0.26, q * 90);
    maleHaus(x, 'frachter_schiff', 0);
    x.restore();
  },
  rampe(x, _t, _o, _p, g) {
    const n = Object.values(g?.eingang ?? {}).reduce((a, b) => a + b, 0), voll = g?.eingang ? klemme(n / 720) : 1;
    if (!voll || !hatHaus('rampe_schiff')) return;
    // Das Schiff wächst mit der Ladung aus dem Gerüst.
    x.save(); x.beginPath(); x.rect(-0.3, mix(1.35, -1.15, voll), 2.6, 4); x.clip();
    maleHaus(x, 'rampe_schiff', 0);
    x.restore();
  },
};

/** Triebwerksstrahl, Düse bei (a, b). */
export function flamme(x: Stift, a: number, b: number, r: number, t: number) {
  const l = r * (4.6 + Math.sin(t * 7) * 0.5 + Math.sin(t * 17) * 0.3);
  x.save();
  x.globalCompositeOperation = 'lighter';
  for (const [w, h, c] of [[1.15, 1, '#ff5a14'], [0.75, 0.8, '#ff9a3a'], [0.4, 0.55, '#fff0c0']] as const) {
    const g = x.createLinearGradient(0, b, 0, b + l * h);
    g.addColorStop(0, c); g.addColorStop(1, `${c}00`);
    x.fillStyle = g; x.beginPath(); x.moveTo(a - r * w, b); x.quadraticCurveTo(a - r * w * 1.1, b + l * h * 0.4, a, b + l * h); x.quadraticCurveTo(a + r * w * 1.1, b + l * h * 0.4, a + r * w, b); x.fill();
  }
  x.restore();
}

/** Name des 3D-Bilds; Stationen zum Empfangen sehen anders aus. */
export const bildname = (typ: Typ, g?: { rolle?: string }): string => (typ === 'station' && g?.rolle === 'aus' ? 'station_aus' : typ);

/** Alle Gebäude: als 3D-Bild, sobald es geladen ist, sonst gezeichnet. */
export const FIGUREN = Object.fromEntries(Object.entries(GEZEICHNET).map(([typ, figur]) => [typ, {
  ...figur,
  male(x, t, o, p, g) {
    if (typ === 'tunnel' && maleTunnel3d(x, g?.richtung ?? 1, g?.rolle === 'aus')) return;
    const name = bildname(typ as Typ, g);
    if (!hatHaus(name)) { figur.male(x, t, o, p, g); return; }
    maleHaus(x, name, t + o * 0.37);
    DARUEBER[typ as Typ]?.(x, t, o, p, g);
  },
} satisfies Figur])) as unknown as Record<Exclude<Typ, 'band'>, Figur>;

export function maleDrohne(x: Stift, a: number, b: number, t: number) {
  if (hatHaus('drohne')) { x.save(); x.translate(a - 0.5, b - 0.28); maleHaus(x, 'drohne', t); x.restore(); return; }
  for (const [u, v] of [[-0.3, -0.18], [0.3, -0.18], [-0.3, 0.2], [0.3, 0.2]]) {
    stroke(x, [[a, b], [a + u, b + v]], 0.07, C.steelS);
    dot(x, a + u, b + v, 0.15, t ? '#d6d0dea0' : C.steel);
    dot(x, a + u, b + v, 0.04, C.darkS);
  }
  block(x, a - 0.16, b - 0.1, 0.32, 0.22, 0.05, C.red, C.redS);
}
