import { Matrix4 } from 'three';
import { PLANETEN } from '../daten';
import type { PlanetId, Typ } from '../daten';
import type { Gebaeude } from '../fabrik';
import { Former } from './former';
import type { Farbe } from './former';
import type { Teil } from './former';
import { antenne, fass, kiste, klima, leiter, schrank } from './bauteile';
import { E4, HEISS, KALT, S, TAU, WARM, drehe, fenster, gelaender, klemme, pumpe, reaktor, schlot, sockel } from './bauteile';
import type { Bau, Modell } from './bauteile';
import { NEUBAU } from './neubau';

export type { Lampe, Modell, Quelle } from './bauteile';

/** Rakete, Boden bei y = 0. */
export const rakete = (b: Former, h = 2.1, r = 0.4) => {
  b.dreh(0, 0.18, 0, [[r * 0.7, 0], [r * 0.92, h * 0.12], [r, h * 0.35], [r * 0.93, h * 0.6], [r * 0.66, h * 0.8], [r * 0.3, h * 0.94], [0, h]], 'hell', { rund: true });
  b.dreh(0, 0, 0, [[r * 0.62, 0], [r * 0.42, 0.18], [0, 0.18]], 'stahlS').zyl(0, 0.18 + h * 0.27, 0, r * 1.005, r * 1.015, h * 0.07, 'rot', { k: 0.005 });
  b.dreh(0, 0.18, 0, [[r * 0.34, h * 0.925], [r * 0.3 * 0.5, h * 0.975], [0, h * 1.02]], 'rot', { rund: true });
  for (let k = 0; k < 4; k++) { const a = (k * TAU) / 4 + TAU / 8, c = Math.cos(a), s = Math.sin(a); b.kasten(c * r * 1.12, 0.05, s * r * 1.12, r * 0.6, h * 0.24, 0.05, 'rot', { ry: -a, rz: 0.25 }).stab([c * r * 1.36, -0.02, s * r * 1.36], [c * r * 1.3, h * 0.12, s * r * 1.3], 0.03, 'stahlS'); }
  b.kugel(0, 0.18 + h * 0.62, r * 0.82, r * 0.26, 'stahl').kugel(0, 0.18 + h * 0.62, r * 0.88, r * 0.23, 'blau');
};

/** Startbahn des Frachters: Höhe über der Rampe je Fortschritt, 0 wenn er steht. */
export const flughoehe = (g?: Partial<Gebaeude>): number => {
  if (!g?.arbeitet) return 0;
  const q = g.fortschritt ?? 0;
  return (q < 0.4 ? (q / 0.4) ** 2 : q > 0.6 ? ((1 - q) / 0.4) ** 2 : 1) * 60;
};
export const drohne = (b: Former) => {
  b.kasten(0, 0, 0, 0.3, 0.12, 0.22, 'rot', { k: 0.03 }).kugel(0.1, 0.1, 0, 0.07, 'glas').kasten(-0.08, 0.12, 0, 0.1, 0.03, 0.14, 'hell');
  for (const [i, j] of E4) b.stab([i * 0.1, 0.07, j * 0.07], [i * 0.27, 0.1, j * 0.22], 0.018, 'stahlS').zyl(i * 0.27, 0.07, j * 0.22, 0.03, 0.03, 0.06, 'dunkel');
  b.kugel(-0.15, 0.06, 0, 0.022, 'rotL').fertig();
};
export const rotoren = (b: Former) => { for (const [i, j] of E4) b.kasten(i * 0.27, 0.13, j * 0.22, 0.24, 0.008, 0.03, 'stahl', { ry: i * j * 0.8, k: 0 }).kasten(i * 0.27, 0.13, j * 0.22, 0.03, 0.008, 0.24, 'stahl', { ry: i * j * 0.8, k: 0 }); b.fertig(); };

const seite = (b: Former, z: number, x0 = -0.5, x1 = 0.5) => { b.kasten((x0 + x1) / 2, 0, z, x1 - x0, 0.25, 0.09, 'hell', { k: 0.02 }); b.kasten((x0 + x1) / 2, 0.06, z + Math.sign(z) * 0.045, x1 - x0, 0.05, 0.012, 'rot', { k: 0 }); };
/** Ein Stück Gummiband entlang einer Linie; u quer, v längs. */
const gummi = (b: Former, p: [number, number][], breite = 0.35) => {
  const g: number[] = [], uv: number[] = [];
  let v = 0;
  const quer = (i: number): [number, number] => { const [a, c] = [p[Math.max(0, i - 1)], p[Math.min(p.length - 1, i + 1)]], l = Math.hypot(c[0] - a[0], c[1] - a[1]); return [-(c[1] - a[1]) / l, (c[0] - a[0]) / l]; };
  for (let i = 0; i < p.length - 1; i++) {
    const n = quer(i), m = quer(i + 1), l = Math.hypot(p[i + 1][0] - p[i][0], p[i + 1][1] - p[i][1]);
    const P = (q: [number, number], r: [number, number], s: number) => [q[0] + r[0] * breite * s, 0.17, q[1] + r[1] * breite * s];
    const [A, B, C, D] = [P(p[i], n, -1), P(p[i], n, 1), P(p[i + 1], m, 1), P(p[i + 1], m, -1)];
    g.push(...A, ...B, ...C, ...A, ...C, ...D); uv.push(0, v, 1, v, 1, v + l, 0, v, 1, v + l, 0, v + l);
    v += l;
  }
  b.band(g, uv);
};
/** Förderband je Zulauf: Bit 1 von hinten, 2 von links, 4 von rechts. Es fährt nach +x. */
export const bandform = (zulauf: number) => (b: Former) => {
  const kurve = zulauf === 2 || zulauf === 4;
  if (kurve) {
    const s = zulauf === 2 ? -1 : 1, n = b.fein ? 8 : 4, m = [0.5, s * 0.5]; // links heißt von Norden, also -z
    const bogen = (r: number): [number, number][] => Array.from({ length: n + 1 }, (_, i) => { const a = (i / n) * Math.PI / 2; return [m[0] - r * Math.cos(a), m[1] - s * r * Math.sin(a)]; });
    gummi(b, bogen(0.5));
    const wand = bogen(0.93), innen = bogen(0.07);
    for (let i = 0; i < n; i++) for (const [w, t] of [[wand, 0.09], [innen, 0.09]] as const) {
      const [x0, z0] = w[i], [x1, z1] = w[i + 1], l = Math.hypot(x1 - x0, z1 - z0);
      if (w === innen && i !== n >> 1) continue;
      b.kasten((x0 + x1) / 2, 0, (z0 + z1) / 2, (w === innen ? 0.1 : l + 0.02), 0.25, t, 'hell', { ry: -Math.atan2(z1 - z0, x1 - x0), k: 0.01 });
    }
  } else {
    gummi(b, [[-0.5, 0], [0.5, 0]]);
    for (const [bit, z] of [[2, -0.43], [4, 0.43]] as const) {
      if (!(zulauf & bit)) { seite(b, z); continue; }
      const s = Math.sign(z);
      gummi(b, [[0, s * 0.5], [0, s * 0.3]]);
      for (const x of [-0.43, 0.43]) b.kasten(x, 0, z, 0.14, 0.25, 0.14, 'hell', { k: 0.02 });
    }
    if (!(zulauf & 1)) b.kasten(-0.46, 0, 0, 0.08, 0.25, 0.8, 'hell', { k: 0.02 });
  }
  b.kasten(0, -0.03, 0, 0.98, 0.15, 0.8, 'dunkel', { k: 0 }).fertig();
};

const BAU: Record<Exclude<Typ, 'band'>, Bau> = {
  mine: {
    hoehe: 1.3, lampen: [[0, 0.2, 1.7, WARM]], quellen: [['staub', 0, 0.12, 0, 0.55]],
    form(b, p) {
      b.kasten(0, -0.05, -0.36, 0.92, 0.12, 0.2, 'dunkel').kasten(0, -0.05, 0.36, 0.92, 0.12, 0.2, 'dunkel').kasten(-0.36, -0.05, 0, 0.2, 0.12, 0.6, 'dunkel').kasten(0.36, -0.05, 0, 0.2, 0.12, 0.6, 'dunkel');
      b.fachwerk(0.07, 0.9, 0.36, 0.15, 3, 0.032, 'rot').kasten(0, 0.94, 0, 0.5, 0.24, 0.42, 'hell', { k: 0.04 }).kasten(0.27, 0.99, 0, 0.1, 0.14, 0.26, 'stahlS').kasten(0, 1.18, 0, 0.3, 0.05, 0.26, 'rot');
      fenster(b, 0, 1.0, 0.215, 0.34, 2); b.kugel(-0.16, 1.24, 0.1, 0.035, 'rotL');
      b.rohr([[-0.25, 1.05, 0], [-0.4, 0.9, 0], [-0.43, 0.3, 0.05], [-0.36, 0.08, 0.1]], 0.025, 'gummi').kasten(0.33, 0.07, 0.3, 0.18, 0.16, 0.18, 'gold');
      for (let k = 0; k < (b.fein ? 7 : 3); k++) b.stein(Math.cos(k * 2.1) * 0.2, 0.02, Math.sin(k * 2.1) * 0.2, 0.06 + (k % 3) * 0.02, [PLANETEN[p].farben.erz[0], 0.8, 0.1], k);
      b.fertig();
      b.zyl(0, -0.3, 0, 0.05, 0.05, 0.86, 'stahl');
      for (let k = 0; k < (b.fein ? 26 : 9); k++) { const q = k / (b.fein ? 26 : 9), a = q * TAU * 3; b.kasten(Math.cos(a) * 0.1, -0.34 + q * 0.62, Math.sin(a) * 0.1, 0.13, 0.02, 0.08, k % 6 ? 'stahl' : 'gold', { ry: -a, rx: 0.25, k: 0 }); }
      b.dreh(0, -0.52, 0, [[0, 0], [0.14, 0.2], [0, 0.24]], 'stahlS', { ecken: 6 }).fertig((m, t) => m.makeRotationY(-t * 7).setPosition(0, 0.42 + Math.sin(t * 3) * 0.09, 0));
    },
  },
  schmelze: {
    hoehe: 1.5, lampen: [[0, 0.62, 2.1, HEISS]], quellen: [['rauch', 0.02, 1.46, -0.12, 0.75], ['funken', 0, 0.3, 0.42, 0.5]],
    form(b) {
      sockel(b, 1);
      b.dreh(0, 0.08, 0, [[0.43, 0], [0.43, 0.08], [0.39, 0.12], [0.36, 0.5], [0.28, 0.66], [0.17, 0.74], [0, 0.76]], 'hell').ring(0, 0.2, 0, 0.4, 0.028, 'stahlS').ring(0, 0.52, 0, 0.365, 0.035, 'rot');
      schlot(b, 0.02, 0.72, -0.12, 0.11, 0.68);
      b.kasten(0, 0.12, 0.36, 0.4, 0.32, 0.12, 'dunkel').kasten(0, 0.17, 0.415, 0.27, 0.19, 0.03, 'glut').kasten(0, 0.17, 0.425, 0.16, 0.09, 0.03, 'glutH').kasten(0, 0.08, 0.47, 0.22, 0.05, 0.06, 'glut');
      b.rohr([[0.32, 0.2, -0.2], [0.42, 0.4, -0.24], [0.34, 0.66, -0.2], [0.14, 0.74, -0.14]], 0.04, 'kupfer').kasten(-0.36, 0.08, -0.3, 0.2, 0.36, 0.2, 'gold').kasten(-0.36, 0.44, -0.3, 0.22, 0.04, 0.22, 'dunkel');
      if (b.fein) for (let k = 0; k < 10; k++) { const a = (k * TAU) / 10; b.kasten(Math.cos(a) * 0.385, 0.14, Math.sin(a) * 0.385, 0.03, 0.34, 0.05, 'hellS', { ry: -a, k: 0.005 }); }
      b.fertig();
    },
  },
  montage: {
    hoehe: 1.3, lampen: [[0, 1.1, 2.2, WARM], [0, 0, 2.4, WARM]], quellen: [['funken', 0, 0.86, 0, 0.6]],
    form(b) {
      sockel(b, 2);
      b.kasten(0, 0.08, 0, 1.78, 0.5, 1.7, 'hell', { k: 0.06 }).kasten(0, 0.2, 0, 1.81, 0.09, 1.73, 'rot', { k: 0.01 }).kasten(0, 0.56, 0, 1.4, 0.06, 1.3, 'dunkel').zyl(0, 0.6, 0, 0.6, 0.6, 0.06, 'stahlS').ring(0, 0.66, 0, 0.55, 0.018, 'gold');
      fenster(b, 0, 0.36, 0.86, 1.3, 6); fenster(b, 0, 0.36, -0.86, 1.3, 6);
      for (const [i, j] of E4) b.kasten(i * 0.78, 0.55, j * 0.74, 0.18, 0.12, 0.18, 'gold', { k: 0.03 });
      b.kasten(-0.86, 0.58, 0, 0.1, 0.5, 0.5, 'hellS').kasten(-0.8, 0.72, 0, 0.03, 0.26, 0.36, 'blau').kasten(0.66, 0.58, -0.7, 0.24, 0.24, 0.2, 'stahlS');
      gelaender(b, -0.6, 0.76, 0.6, 0.76, 0.58); gelaender(b, -0.6, -0.76, 0.6, -0.76, 0.58);
      b.fertig();
      b.nimm(new Former(b.fein).zyl(0, -0.42, 0, 0.12, 0.12, 0.84, 'stahl').ring(0, -0.3, 0, 0.125, 0.03, 'gold').ring(0, 0.3, 0, 0.125, 0.03, 'gold').fertig().teile[0].geo.rotateZ(Math.PI / 2), 'stahl').fertig((m, t) => m.makeRotationX(t * 1.6).setPosition(0, 0.84, 0));
      for (const s of [1, -1]) {
        b.zyl(0, 0, 0, 0.12, 0.1, 0.1, 'dunkel').stab([0, 0.08, 0], [0.04 * s, 0.5, 0], 0.055, 'gold').kugel(0.04 * s, 0.5, 0, 0.075, 'dunkel').stab([0.04 * s, 0.5, 0], [-0.4 * s, 0.42, 0], 0.045, 'gold').kugel(-0.4 * s, 0.42, 0, 0.055, 'dunkel').stab([-0.4 * s, 0.42, 0], [-0.44 * s, 0.24, 0], 0.03, 'stahl').kugel(-0.44 * s, 0.22, 0, 0.035, 'blauH');
        b.fertig((m, t) => m.makeRotationY(Math.sin(t * 1.4 + s) * 0.55).setPosition(0.62 * s, 0.6, 0.1 * s));
      }
    },
  },
  wind: {
    hoehe: 2.6, lampen: [], quellen: [],
    form(b) {
      b.zyl(0, -0.05, 0, 0.32, 0.28, 0.13, 'beton').zyl(0, 0.08, 0, 0.13, 0.12, 0.08, 'stahlS').dreh(0, 0.12, 0, [[0.075, 0], [0.04, 2.0], [0, 2.0]], 'hell').kasten(0, 0.14, 0.09, 0.07, 0.14, 0.03, 'rot');
      b.kasten(0, 2.08, -0.03, 0.15, 0.15, 0.36, 'hell', { k: 0.04 }).kasten(0, 2.23, -0.16, 0.02, 0.05, 0.1, 'rot').kugel(0, 2.26, 0.02, 0.022, 'rotL').fertig();
      for (let k = 0; k < 3; k++) {
        const h = new Former(b.fein).dreh(0, 0, 0, [[0.03, 0.04], [0.085, 0.24], [0.06, 0.6], [0.02, 1.02], [0, 1.04]], 'hell', { ecken: b.fein ? 8 : 4 }).fertig().teile[0].geo;
        b.nimm(h.scale(1, 1, 0.22).rotateY(0.35).rotateZ((k * TAU) / 3), 'hell');
      }
      b.nimm(new Former(b.fein).kuppel(0, 0, 0, 0.09, 'rot', 1.3).fertig().teile[0].geo.rotateX(Math.PI / 2), 'rot').fertig((m, t) => m.makeRotationZ(-t * 2.2).setPosition(0, 2.155, 0.17));
    },
  },
  mast: {
    hoehe: 2, lampen: [[0, 0, 2, WARM]], quellen: [],
    form(b) {
      b.kasten(0, -0.05, 0, 0.66, 0.13, 0.66, 'beton').fachwerk(0.08, 1.5, 0.22, 0.05, 4, 0.024, 'stahl');
      for (const [y, l] of [[1.2, 0.42], [1.48, 0.3]]) {
        b.stab([-l, y, 0], [l, y, 0], 0.022, 'stahl').stab([0, y, -l], [0, y, l], 0.022, 'stahl');
        for (const [i, j] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) for (let k = 0; k < 3; k++) b.zyl(i * l, y - 0.05 - k * 0.045, j * l, 0.04 - k * 0.006, 0.03 - k * 0.006, 0.03, 'rot', { k: 0 });
      }
      b.zyl(0, 1.58, 0, 0.07, 0.05, 0.08, 'dunkel').fertig();
      b.kugel(0, 0, 0, 0.115, 'lampe').fertig((m) => m.makeTranslation(0, 1.76, 0));
      b.ring(0, 0, 0, 0.2, 0.012, 'glutH').fertig((m, t, g) => { if (!g?.arbeitet) return false; const q = (t * 0.6) % 1, s = 0.5 + q * 2; m.makeScale(s, 1 - q, s).setPosition(0, 1.76 - q * 0.5, 0); });
    },
  },
  laterne: {
    hoehe: 1.5, lampen: [[0, 0, 4.4, WARM]], quellen: [],
    form(b) {
      b.zyl(0, -0.04, 0, 0.17, 0.13, 0.14, 'beton').zyl(0, 0.1, 0, 0.045, 0.032, 1.02, 'dunkel').ring(0, 0.34, 0, 0.05, 0.016, 'rot').ring(0, 1.02, 0, 0.05, 0.014, 'gold');
      b.zyl(0, 1.12, 0, 0.1, 0.13, 0.03, 'dunkel').zyl(0, 1.15, 0, 0.085, 0.1, 0.2, 'lampe');
      for (let k = 0; k < 4; k++) { const a = k * TAU / 4 + 0.785; b.stab([Math.cos(a) * 0.115, 1.14, Math.sin(a) * 0.115], [Math.cos(a) * 0.135, 1.36, Math.sin(a) * 0.135], 0.011, 'dunkel'); }
      b.zyl(0, 1.36, 0, 0.19, 0.03, 0.09, 'rot', { ecken: 4 }).kugel(0, 1.47, 0, 0.026, 'gold').fertig();
    },
  },
  kuppel: {
    hoehe: 1.9, lampen: [[0, 0, 4.4, WARM], [0, 1.6, 2.4, WARM]], quellen: [],
    form(b) {
      const wiese: Farbe = ['#6f9a48', 0.9, 0], laub: Farbe[] = [['#4f8a3a', 0.8, 0], ['#7fae45', 0.8, 0], ['#e08a3c', 0.8, 0]];
      b.zyl(0, -0.05, 0, 1.44, 1.4, 0.2, 'beton').ring(0, 0.16, 0, 1.36, 0.035, 'rot').zyl(0, 0.15, 0, 1.3, 1.26, 0.1, 'hell').ring(0, 0.27, 0, 1.25, 0.035, 'gold');
      b.drinnen = true;
      b.zyl(0, 0.2, 0, 1.2, 1.2, 0.08, wiese, { k: 0 });
      // Wege und ein Teich
      b.kasten(0, 0.27, 0.6, 0.2, 0.02, 1.2, ['#d8c39a', 0.9, 0], { k: 0 }).zyl(0, 0.27, 0, 0.27, 0.27, 0.02, ['#d8c39a', 0.9, 0], { k: 0 }).zyl(0.62, 0.27, 0.42, 0.26, 0.26, 0.015, ['#4fb6d8', 0.05, 0.1, 0.25], { k: 0 }).ring(0.62, 0.28, 0.42, 0.26, 0.022, 'beton');
      // Häuser mit Giebeldach, Tür und hellen Fenstern
      for (const [x, z, ry, g, dach] of [[-0.62, 0.3, 0.5, 1, 'rot'], [-0.5, -0.52, 2.2, 1.15, 'kupfer'], [0.5, -0.5, -0.7, 1.25, 'rot']] as const) {
        const c = Math.cos(ry), s = Math.sin(ry), o = (a: number, d: number) => [x + a * c + d * s, z - a * s + d * c] as const;
        b.kasten(x, 0.27, z, 0.36 * g, 0.24 * g, 0.28 * g, 'hell', { ry, k: 0.012 });
        const m = new Matrix4().makeRotationY(ry).setPosition(x, 0.27 + 0.24 * g, z);
        b.nimm(Object.assign(new Former(b.fein), { drinnen: true }).dreh(0, 0, 0, [[0.225 * g, -0.21 * g], [0.225 * g, 0.21 * g], [0, 0.21 * g]], dach, { ecken: 3, m: new Matrix4().makeRotationZ(Math.PI / 2).multiply(new Matrix4().makeRotationY(Math.PI)) }).fertig().teile[0].geo.scale(1, 0.75, 1).translate(0, 0.085 * g, 0), dach, m);
        for (const a of [-0.1, 0.1]) { const [u, w] = o(a * g, 0.145 * g); b.kasten(u, 0.27 + 0.1 * g, w, 0.075 * g, 0.075 * g, 0.012, 'fenster', { ry, k: 0 }); }
        const [u, w] = o(0, 0.145 * g); b.kasten(u, 0.27, w, 0.075 * g, 0.15 * g, 0.014, 'holzS', { ry, k: 0 });
        const [p, q] = o(0.1 * g, -0.05 * g); b.kasten(p, 0.27 + 0.3 * g, q, 0.05 * g, 0.16 * g, 0.05 * g, 'rotS', { ry, k: 0 });
      }
      // Bäume, Büsche und Beete
      for (const [x, z, h, i] of [[-0.95, -0.12, 0.5, 0], [-0.08, -0.86, 0.62, 1], [0.95, -0.06, 0.52, 2], [0.3, 0.86, 0.42, 0], [-0.4, 0.88, 0.46, 1], [0.05, -0.42, 0.44, 0]] as const) {
        b.stab([x, 0.26, z], [x + 0.02, 0.26 + h * 0.6, z], 0.022, 'holzS', 0.014, 6);
        for (let k = 0; k < 4; k++) b.stein(x + Math.cos(k * 2.1) * 0.07 * +(k > 0), 0.26 + h * (0.68 + (k % 3) * 0.13), z + Math.sin(k * 2.1) * 0.07 * +(k > 0), 0.115, laub[i], k, 0.9, 0.18);
      }
      if (b.fein) for (let k = 0; k < 26; k++) { const a = k * 2.4, r = 1.02 + (k % 3) * 0.06; if (Math.abs(Math.cos(a) * r) < 0.2 && Math.sin(a) > 0) continue; b.stein(Math.cos(a) * r, 0.3, Math.sin(a) * r, 0.04, k % 4 ? wiese : ([['#ff8fb0', 0.7, 0], ['#ffd45e', 0.7, 0], ['#d9a0ff', 0.7, 0]] as Farbe[])[k % 3], k, 1, 0.1, 0); }
      b.stab([0, 0.27, 0], [0, 0.72, 0], 0.016, 'dunkel').kugel(0, 0.76, 0, 0.06, 'lampe').kasten(0, 0.27, 0.16, 0.16, 0.06, 0.06, 'holzS', { k: 0 });
      // Rippen, Kranz und Schleuse
      b.drinnen = false;
      const R = 1.22, H = 1.32;
      for (let k = 0; k < 8; k++) { const a = (k * TAU) / 8 + TAU / 16; const p = (i: number) => { const q = (i / 6) * 1.45; return [Math.cos(a) * R * Math.cos(q), 0.28 + H * Math.sin(q), Math.sin(a) * R * Math.cos(q)]; }; for (let i = 0; i < 6; i++) b.stab(p(i), p(i + 1), 0.022, 'hell', 0.022, 7); }
      b.ring(0, 0.28 + H * Math.sin(0.62), 0, R * Math.cos(0.62), 0.016, 'hell').zyl(0, 0.24 + H, 0, 0.2, 0.14, 0.1, 'rot').kugel(0, 0.4 + H, 0, 0.04, 'rotL');
      b.kasten(0, 0.08, 1.28, 0.5, 0.52, 0.32, 'hell', { k: 0.05 }).kasten(0, 0.6, 1.28, 0.54, 0.05, 0.36, 'rot').kasten(0, 0.12, 1.435, 0.26, 0.36, 0.03, 'dunkel').kasten(0, 0.5, 1.45, 0.2, 0.04, 0.02, 'lampe').kasten(0, 0, 1.45, 0.4, 0.07, 0.1, 'stahlS');
      b.kasten(-1.02, 0.12, 1.02, 0.34, 0.36, 0.34, 'hellS', { ry: 0.78 }).kasten(1.02, 0.12, 1.02, 0.34, 0.36, 0.34, 'hellS', { ry: 0.78 }).fertig();
      b.kuppel(0, 0.28, 0, R, ['#d6f0f7', 0.04, 0.1], H / R).fertig(undefined, true);
    },
  },
  umspannwerk: {
    hoehe: 2.9, lampen: [[0, 0, 3, WARM]], quellen: [],
    form(b) {
      sockel(b, 2, 0.08);
      // Zwei Transformatoren mit Kühlrippen und Isolatoren
      for (const s of [-1, 1]) {
        b.kasten(s * 0.58, 0.1, 0.3, 0.5, 0.56, 0.84, 'hell', { k: 0.05 }).kasten(s * 0.58, 0.24, 0.3, 0.53, 0.09, 0.87, 'rot', { k: 0.01 });
        for (let k = 0; k < 6; k++) b.kasten(s * 0.86, 0.18, -0.02 + k * 0.128, 0.09, 0.42, 0.04, 'stahl');
        for (const z of [0.08, 0.52]) { for (let k = 0; k < 4; k++) b.zyl(s * 0.58, 0.66 + k * 0.06, z, 0.085 - k * 0.012, 0.065 - k * 0.012, 0.045, k % 2 ? 'hell' : 'rot', { k: 0 }); b.kugel(s * 0.58, 0.93, z, 0.04, 'gold').rohr([[s * 0.58, 0.93, z], [s * 0.34, 1.12, z * 0.5], [s * 0.1, 1.3, -0.3]], 0.014, 'kupfer'); }
      }
      b.kasten(0, 0.1, 0.62, 0.34, 0.42, 0.24, 'hellS', { k: 0.03 }).kasten(0, 0.3, 0.745, 0.2, 0.12, 0.02, 'lampe');
      b.fachwerk(0.08, 2.2, 0.34, 0.08, 6, 0.032, 'stahl', 0, -0.32);
      for (const [y, l] of [[1.72, 0.66], [2.06, 0.5]]) { b.stab([-l, y, -0.32], [l, y, -0.32], 0.028, 'rot'); for (const i of [-1, 1]) for (let k = 0; k < 4; k++) b.zyl(i * l, y - 0.06 - k * 0.05, -0.32, 0.055 - k * 0.007, 0.042 - k * 0.007, 0.035, k % 2 ? 'hell' : 'rot', { k: 0 }); }
      b.zyl(0, 2.26, -0.32, 0.09, 0.06, 0.1, 'dunkel').fertig();
      b.kugel(0, 0, 0, 0.15, 'lampe').fertig((m) => m.makeTranslation(0, 2.46, -0.32));
      for (let k = 0; k < 2; k++) b.ring(0, 0, 0, 0.24, 0.013, 'glutH').fertig((m, t, g) => { if (!g?.arbeitet) return false; const q = (t * 0.5 + k / 2) % 1, s = 0.5 + q * 2.6; return m.makeScale(s, 1 - q, s).setPosition(0, 2.46 - q * 0.6, -0.32); });
    },
  },
  taktgeber: {
    hoehe: 1.3, lampen: [[0, 0, 1.9, '#ffb14a']], quellen: [],
    form(b) {
      // Ein großes Metronom: Das Pendel schlägt, und mit jedem Schlag läuft ein Ring nach außen.
      sockel(b, 1, 0.08);
      b.zyl(0, 0.08, 0, 0.4, 0.36, 0.12, 'hell').ring(0, 0.2, 0, 0.35, 0.022, 'rot').zyl(0, 0.2, 0, 0.25, 0.13, 0.62, 'hell', { ecken: 4, k: 0.02 }).zyl(0, 0.82, 0, 0.14, 0.05, 0.12, 'rot', { ecken: 4 });
      b.kasten(0, 0.3, 0.19, 0.2, 0.06, 0.03, 'lampe').kugel(0, 0.97, 0, 0.045, 'gold').fertig();
      b.stab([0, 0, 0], [0, 0.72, 0], 0.017, 'stahl').kasten(0, 0.44, 0, 0.13, 0.1, 0.06, 'gold', { k: 0.015 }).kugel(0, 0.74, 0, 0.04, 'glutH').fertig((m, t, g) => m.makeRotationZ(Math.sin(t * 5) * (g?.arbeitet === false ? 0 : 0.5)).setPosition(0, 0.3, 0.24));
      b.ring(0, 0, 0, 0.36, 0.016, 'glutH').fertig((m, t, g) => { if (!g?.arbeitet) return false; const q = (t * 5 / Math.PI) % 1, s = 1 + q * 1.1; return m.makeScale(s, 1 - q, s).setPosition(0, 0.24, 0); });
    },
  },
  solar: {
    hoehe: 0.6, lampen: [], quellen: [],
    form(b) {
      b.kasten(0, -0.05, 0, 0.6, 0.1, 0.6, 'beton').zyl(0, 0.05, 0, 0.07, 0.055, 0.32, 'stahlS').fertig();
      b.kasten(0, 0, 0, 0.94, 0.05, 0.9, 'stahl', { k: 0.012 });
      for (let i = 0; i < 4; i++) for (let j = 0; j < 4; j++) b.kasten((i - 1.5) * 0.225, 0.045, (j - 1.5) * 0.215, 0.205, 0.016, 0.195, 'solar', { k: 0.006 });
      b.stab([-0.3, -0.02, 0], [0.3, -0.02, 0], 0.03, 'stahlS').fertig((m, _t, g) => m.makeRotationZ(klemme(((g as { neigung?: number } | undefined)?.neigung) ?? 0.3, -0.75, 0.75)).multiply(S.makeRotationX(0.28)).setPosition(0, 0.42, 0));
    },
  },
  zelle: {
    hoehe: 1.1, lampen: [[0, 0.8, 2.2, KALT]], quellen: [['dampf', 0, 1.2, -0.5, 0.8]],
    form(b) {
      sockel(b, 2);
      for (const x of [-0.56, 0, 0.56]) b.zyl(x, 0.08, 0.18, 0.25, 0.25, 0.7, 'hell').kuppel(x, 0.78, 0.18, 0.25, 'hell', 0.45).ring(x, 0.3, 0.18, 0.252, 0.022, 'rot').ring(x, 0.66, 0.18, 0.252, 0.018, 'stahl').kasten(x, 0.34, 0.43, 0.13, 0.24, 0.04, 'blau', { k: 0.01 }).rohr([[x, 0.86, 0.18], [x, 0.98, 0.05], [x, 0.86, -0.4]], 0.035, 'stahl');
      b.kasten(0, 0.08, -0.6, 1.74, 0.62, 0.46, 'hellS', { k: 0.05 }).kasten(0, 0.18, -0.6, 1.76, 0.08, 0.48, 'rot', { k: 0.01 }).kasten(0, 0.7, -0.6, 0.6, 0.24, 0.36, 'stahlS').kasten(0, 0.94, -0.6, 0.5, 0.02, 0.28, 'loch', { k: 0 }).stab([-0.85, 0.16, 0.72], [0.85, 0.16, 0.72], 0.05, 'gold');
      b.fertig();
    },
  },
  geo: {
    hoehe: 1.5, lampen: [[0, 0, 2.6, HEISS]], quellen: [['dampf', -0.34, 1.5, 0.1, 1.5], ['dampf', 0.42, 0.9, -0.42, 0.7]],
    form(b) {
      b.dreh(0, -0.05, 0, [[0.96, 0], [0.96, 0.1], [0.88, 0.14], [0.6, 0.16], [0.5, 0.1], [0, 0.08]], 'dunkel').ring(0, 0.1, 0, 0.55, 0.045, 'glut').ring(0, 0.1, 0, 0.4, 0.02, 'glutH');
      b.dreh(-0.34, 0.08, 0.1, [[0.44, 0], [0.33, 0.45], [0.27, 0.85], [0.29, 1.25], [0.33, 1.38], [0.29, 1.38], [0.24, 0.9], [0, 0.85]], 'hell', { rund: true }).ring(-0.34, 1.4, 0.1, 0.31, 0.025, 'rot').ring(-0.34, 0.3, 0.1, 0.385, 0.02, 'stahlS');
      b.kasten(0.46, 0.08, -0.36, 0.7, 0.5, 0.7, 'hellS', { k: 0.05 }).kasten(0.46, 0.2, -0.36, 0.72, 0.08, 0.72, 'rot', { k: 0.01 }).zyl(0.42, 0.58, -0.42, 0.14, 0.12, 0.3, 'stahlS'); fenster(b, 0.46, 0.38, 0.0, 0.56, 3);
      b.rohr([[-0.1, 0.4, 0.3], [0.2, 0.36, 0.5], [0.5, 0.36, 0.5], [0.6, 0.3, 0.02]], 0.075, 'kupfer').rohr([[-0.3, 0.2, 0.5], [0, 0.18, 0.72], [0.7, 0.18, 0.66], [0.78, 0.18, 0]], 0.05, 'stahl').zyl(0.6, 0.08, 0.62, 0.17, 0.17, 0.34, 'gold').kuppel(0.6, 0.42, 0.62, 0.17, 'gold', 0.5).fertig();
      b.stab([-0.08, 0, 0], [0.08, 0, 0], 0.012, 'rot').stab([0, 0, -0.08], [0, 0, 0.08], 0.012, 'rot').ring(0, 0, 0, 0.09, 0.014, 'rot').fertig((m, t) => m.makeRotationY(t).setPosition(0.3, 0.5, 0.52));
    },
  },
  bohrer: {
    hoehe: 3.6, lampen: [[0, 0, 3.4, HEISS], [0.8, 0.8, 1.6, WARM]], quellen: [['staub', 0, 0.2, 0, 1.2], ['funken', 0, 0.2, 0, 0.8]],
    form(b) {
      for (const [x, z, w, t] of [[0, -0.72, 1.92, 0.48], [0, 0.72, 1.92, 0.48], [-0.72, 0, 0.48, 0.96], [0.72, 0, 0.48, 0.96]]) b.kasten(x, -0.05, z, w, 0.15, t, 'dunkel');
      b.dreh(0, -0.3, 0, [[0.42, 0], [0.42, 0.44], [0.56, 0.44], [0.6, 0.38]], 'stahlS').ring(0, 0.12, 0, 0.5, 0.045, 'gold').zyl(0, -0.3, 0, 0.42, 0.42, 0.06, 'glut', { k: 0 });
      b.fachwerk(0.1, 2.7, 0.8, 0.26, 5, 0.05, 'rot').kasten(0, 2.8, 0, 0.8, 0.3, 0.7, 'hell', { k: 0.05 }).kasten(0, 2.86, 0, 0.83, 0.07, 0.73, 'rot', { k: 0.01 }).kasten(0, 3.1, 0, 0.36, 0.14, 0.36, 'dunkel').stab([0.18, 3.2, 0.1], [0.18, 3.62, 0.1], 0.014, 'stahl').kugel(0.18, 3.62, 0.1, 0.045, 'rotL'); fenster(b, 0, 2.94, 0.355, 0.6, 3);
      b.kasten(-0.72, 0.1, 0.74, 0.4, 0.44, 0.36, 'hell', { k: 0.04 }).kasten(-0.72, 0.28, 0.925, 0.26, 0.14, 0.02, 'fenster').kasten(-0.72, 0.54, 0.74, 0.44, 0.04, 0.4, 'rot');
      b.zyl(0.74, 0.1, -0.72, 0.16, 0.16, 0.6, 'gold').kuppel(0.74, 0.7, -0.72, 0.16, 'gold', 0.5).rohr([[0.74, 0.6, -0.56], [0.7, 0.8, -0.3], [0.44, 1.5, -0.2], [0.3, 2.6, -0.1]], 0.04, 'gummi');
      for (let k = 0; k < 4; k++) b.stab([0.5 + k * 0.085, 0.14, 0.62], [0.5 + k * 0.085, 0.14, 0.94], 0.038, 'stahl');
      gelaender(b, -0.42, 0.92, 0.42, 0.92, 0.1); gelaender(b, -0.92, -0.6, -0.92, 0.4, 0.1); b.fertig();
      b.zyl(0, -1.5, 0, 0.11, 0.11, 2.9, 'stahl');
      for (let k = 0; k < 6; k++) b.zyl(0, -1.3 + k * 0.5, 0, 0.145, 0.145, 0.08, k % 2 ? 'gold' : 'stahlS');
      b.kasten(0, 0.98, 0, 0.5, 0.09, 0.1, 'gold').kasten(0, 0.98, 0, 0.1, 0.09, 0.5, 'gold').fertig((m, t) => m.makeRotationY(-t * 3.6).setPosition(0, 1.28 + Math.sin(t * 1.3) * 0.16, 0));
      b.kasten(0, 0, 0, 0.52, 0.2, 0.42, 'stahlS', { k: 0.04 }).kasten(0, 0.2, 0, 0.3, 0.12, 0.26, 'rot').stab([-0.12, 0.3, 0], [-0.12, 0.5, 0], 0.012, 'dunkel').stab([0.12, 0.3, 0], [0.12, 0.5, 0], 0.012, 'dunkel').fertig((m, t) => m.makeTranslation(0, 2.32 + Math.sin(t * 1.3) * 0.16, 0));
    },
  },
  kraft: {
    hoehe: 1.5, lampen: [[0, 0.7, 2.6, HEISS]], quellen: [['dampf', 0.5, 1.5, -0.42, 1.1], ['dampf', -0.5, 1.5, -0.42, 1.1]],
    form(b) {
      sockel(b, 2);
      b.kasten(0, 0.08, -0.38, 1.76, 0.66, 0.94, 'hell', { k: 0.06 }).kasten(0, 0.22, -0.38, 1.79, 0.09, 0.97, 'rot', { k: 0.01 }); fenster(b, 0, 0.48, 0.1, 1.4, 6);
      for (const x of [-0.5, 0.5]) schlot(b, x, 0.72, -0.42, 0.19, 0.72);
      b.nimm(new Former(b.fein).zyl(0, -0.78, 0, 0.3, 0.3, 1.56, 'stahl').ring(0, -0.5, 0, 0.31, 0.03, 'gold').ring(0, 0, 0, 0.31, 0.03, 'gold').ring(0, 0.5, 0, 0.31, 0.03, 'gold').fertig().teile[0].geo.rotateZ(Math.PI / 2).translate(0, 0.38, 0.56), 'stahl');
      b.kasten(-0.5, 0.08, 0.56, 0.16, 0.2, 0.5, 'dunkel').kasten(0.5, 0.08, 0.56, 0.16, 0.2, 0.5, 'dunkel').rohr([[-0.9, 0.38, 0.56], [-0.92, 0.7, 0.3], [-0.7, 0.86, 0], [-0.6, 0.72, -0.2]], 0.075, 'kupfer').kasten(0, 0.1, 0.9, 0.5, 0.08, 0.08, 'glut');
      b.fertig();
      for (let k = 0; k < 8; k++) b.kasten(0, 0.13 * Math.cos((k * TAU) / 8), 0.13 * Math.sin((k * TAU) / 8), 0.02, 0.02, 0.18, 'gold', { rx: (k * TAU) / 8, k: 0 });
      b.fertig((m, t) => m.makeRotationX(t * 6).setPosition(0.82, 0.38, 0.56));
    },
  },
  kapsel: {
    hoehe: 1.8, lampen: [[0, 0.9, 3.2, WARM]], quellen: [],
    form(b) {
      for (const [i, j] of E4) b.stab([i * 0.4, 0.55, j * 0.4], [i * 0.8, 0.06, j * 0.8], 0.05, 'stahl').stab([i * 0.3, 0.32, j * 0.3], [i * 0.72, 0.16, j * 0.72], 0.028, 'stahlS').zyl(i * 0.8, -0.03, j * 0.8, 0.19, 0.14, 0.09, 'stahlS');
      b.dreh(0, 0.2, 0, [[0.28, 0], [0.42, 0.16], [0.62, 0.22], [0.74, 0.34], [0.74, 0.42]], 'dunkel').dreh(0, 0.62, 0, [[0.76, 0], [0.76, 0.12]], 'rot').dreh(0, 0.74, 0, [[0.74, 0], [0.66, 0.34], [0.48, 0.66], [0.3, 0.86], [0.27, 0.88]], 'hell', { rund: true });
      b.zyl(0, 1.6, 0, 0.29, 0.25, 0.12, 'rot').kuppel(0, 1.72, 0, 0.2, 'stahl', 0.5).stab([0.1, 1.76, 0], [0.16, 2.1, 0], 0.012, 'stahl').kugel(0.16, 2.12, 0, 0.03, 'rotL');
      for (let k = 0; k < 5; k++) { const a = (k * TAU) / 5 + TAU / 4, x = Math.cos(a), z = Math.sin(a); b.kugel(x * 0.6, 1.06, z * 0.6, 0.145, 'stahl').kugel(x * 0.635, 1.07, z * 0.635, 0.12, k ? 'fenster' : 'blau'); }
      b.kasten(0, 0.2, 0.72, 0.32, 0.05, 0.4, 'stahlS', { rx: 0.5 }).kasten(0.86, 0, 0.1, 0.2, 0.2, 0.28, 'gold').kasten(0.84, 0.2, 0.12, 0.16, 0.14, 0.18, 'hell').kasten(-0.88, 0, -0.1, 0.18, 0.24, 0.3, 'stahlS').fertig();
      b.dreh(0, 0, 0, [[0.01, 0], [0.12, 0.03], [0.2, 0.1], [0.19, 0.1], [0.1, 0.045], [0, 0.03]], 'hell', { m: new Matrix4().makeRotationX(0.7) }).fertig((m, t) => m.makeRotationY(t * 0.5 || 0.4).setPosition(-0.08, 1.86, 0));
    },
  },
  labor: {
    hoehe: 1.3, lampen: [[0, 0.6, 2.8, KALT]], quellen: [],
    form(b) {
      sockel(b, 2);
      b.kasten(0, 0.08, 0, 1.78, 0.42, 1.74, 'hell', { k: 0.07 }).kasten(0, 0.18, 0, 1.81, 0.08, 1.77, 'rot', { k: 0.01 }); fenster(b, 0.1, 0.32, 0.88, 1.3, 6);
      b.zyl(-0.28, 0.5, 0.06, 0.58, 0.58, 0.08, 'stahlS').kuppel(-0.28, 0.58, 0.06, 0.52, ['#7fc7dc', 0.05, 0.3, 0.25, 0], 0.95);
      if (b.fein) for (let k = 0; k < 6; k++) b.nimm(new Former(true).ring(0, 0, 0, 0.525, 0.014, 'hell', { bogen: Math.PI / 2 }).fertig().teile[0].geo.rotateX(-Math.PI / 2).rotateY((k * TAU) / 6).translate(-0.28, 0.58, 0.06), 'hell');
      b.kasten(0.6, 0.5, -0.5, 0.4, 0.26, 0.5, 'hellS').zyl(0.6, 0.5, 0.4, 0.09, 0.07, 0.36, 'stahlS');
      for (let k = 0; k < 3; k++) b.kasten(0.6, 0.77, -0.66 + k * 0.16, 0.3, 0.03, 0.08, 'gruenL');
      b.fertig();
      b.kuppel(0, 0, 0, 0.3, 'hell', 0.4, new Matrix4().makeRotationX(Math.PI - 0.9)).stab([0, 0, 0], [0, 0.26, 0.2], 0.012, 'stahl').kugel(0, 0.26, 0.2, 0.03, 'gold').fertig((m, t) => m.makeRotationY(Math.sin(t * 0.7) * 1.4).setPosition(0.6, 1.0, 0.4));
      b.ring(0, 0, 0, 0.2, 0.014, 'blau').kugel(0, 0, 0, 0.08, 'glutH').kugel(0.2, 0, 0, 0.035, 'rotL').fertig((m, t) => m.makeRotationY(t * 2).multiply(S.makeRotationZ(0.5)).setPosition(-0.28, 0.82, 0.06));
    },
  },
  teilewerk: {
    hoehe: 1.2, lampen: [[0, 1, 2.4, WARM]], quellen: [['funken', -0.2, 0.7, 0, 0.6], ['dampf', 0.7, 1.05, -0.7, 0.6]],
    form(b) {
      sockel(b, 2);
      b.kasten(0, 0.08, 0, 1.78, 0.46, 1.74, 'hell', { k: 0.05 }).kasten(0, 0.18, 0, 1.81, 0.09, 1.77, 'gold', { k: 0.01 }).kasten(-0.12, 0.52, 0, 1.36, 0.05, 1.3, 'dunkel'); fenster(b, 0, 0.34, 0.88, 1.4, 6);
      b.kasten(0.74, 0.54, 0.1, 0.2, 0.5, 1.1, 'hellS').kasten(0.63, 0.7, 0.1, 0.03, 0.2, 0.8, 'fenster').zyl(0.7, 0.54, -0.7, 0.1, 0.08, 0.5, 'stahlS');
      for (const z of [-0.6, 0.6]) b.stab([-0.75, 0.56, z], [-0.75, 1.1, z], 0.035, 'rot').stab([0.55, 0.56, z], [0.55, 1.1, z], 0.035, 'rot').stab([-0.75, 1.1, z], [0.55, 1.1, z], 0.035, 'rot'); b.fertig();
      b.zahnrad(0, 0, 0, 0.34, 0.1, 'stahl', 12).fertig(drehe(-0.38, 0.58, -0.16, 1.4));
      b.zahnrad(0, 0, 0, 0.24, 0.1, 'gold', 9).fertig((m, t) => m.makeRotationY(-t * 1.4 * (12 / 9) + 0.2).setPosition(0.22, 0.58, 0.14));
      b.stab([0, 0, -0.62], [0, 0, 0.62], 0.05, 'stahl').kasten(0, -0.16, 0, 0.24, 0.2, 0.22, 'rot').stab([0, -0.34, 0], [0, -0.16, 0], 0.03, 'stahl', 0.045).kugel(0, -0.35, 0, 0.028, 'blauH').fertig((m, t) => m.makeTranslation(-0.1 + Math.sin(t * 0.9) * 0.5, 1.12, 0));
    },
  },
  tunnel: {
    hoehe: 0.6, lampen: [], quellen: [],
    form(b) { // Eingang: fährt nach +x unter die Haube. Der Ausgang ist dasselbe Modell, umgedreht.
      gummi(b, [[-0.5, 0], [0.42, 0]]); seite(b, -0.43); seite(b, 0.43);
      b.kasten(0, -0.03, 0, 0.98, 0.15, 0.8, 'dunkel', { k: 0 }).kasten(0.27, 0.22, 0, 0.46, 0.26, 0.96, 'hell', { k: 0.05 }).kasten(0.04, 0.1, 0, 0.1, 0.42, 0.98, 'rot', { k: 0.03 }).kasten(0.28, 0.12, 0, 0.42, 0.13, 0.76, 'loch', { k: 0 }).kasten(0.46, 0.02, 0, 0.08, 0.26, 0.96, 'hell').kasten(0.27, 0.48, 0, 0.2, 0.02, 0.3, 'gold', { k: 0.005 }).kasten(0.0, 0.42, 0, 0.02, 0.05, 0.4, 'fenster').fertig();
    },
  },
  verteiler: {
    hoehe: 0.5, lampen: [], quellen: [],
    form(b) {
      b.kasten(0, -0.05, 0, 0.98, 0.17, 0.98, 'dunkel', { k: 0 }).kasten(0, 0.14, 0, 0.8, 0.2, 0.8, 'hell', { k: 0.05 }).zyl(0, 0.33, 0, 0.3, 0.28, 0.05, 'dunkel');
      for (const [i, j] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) b.kasten(i * 0.4, 0.12, j * 0.4, i ? 0.08 : 0.62, 0.16, j ? 0.08 : 0.62, 'loch', { k: 0 }).kasten(i * 0.43, 0.28, j * 0.43, i ? 0.08 : 0.72, 0.05, j ? 0.08 : 0.72, 'rot', { k: 0.01 });
      b.fertig();
      for (let k = 0; k < 3; k++) b.kasten(Math.cos((k * TAU) / 3) * 0.13, 0, Math.sin((k * TAU) / 3) * 0.13, 0.24, 0.04, 0.07, 'gold', { ry: (-k * TAU) / 3 });
      b.zyl(0, 0, 0, 0.06, 0.05, 0.07, 'stahl').fertig(drehe(0, 0.38, 0, 2));
    },
  },
  filter: {
    hoehe: 0.6, lampen: [], quellen: [],
    form(b) {
      b.kasten(0, -0.05, 0, 0.98, 0.17, 0.98, 'dunkel', { k: 0 }).kasten(-0.04, 0.14, 0, 0.82, 0.2, 0.82, 'dunkel', { k: 0.05 }).zyl(-0.06, 0.33, 0, 0.3, 0.27, 0.08, 'hell').ring(-0.06, 0.41, 0, 0.27, 0.02, 'gold');
      b.kasten(0.42, 0.12, 0, 0.1, 0.18, 0.62, 'gold', { k: 0.02 }).kasten(0.47, 0.13, 0, 0.03, 0.12, 0.5, 'loch', { k: 0 }).dreh(0.36, 0.35, 0, [[0.13, 0], [0.13, 0.03], [0, 0.03]], 'gold', { ecken: 3 });
      for (const j of [-1, 1]) b.kasten(0, 0.12, j * 0.42, 0.6, 0.16, 0.08, 'loch', { k: 0 }).kasten(0, 0.28, j * 0.44, 0.7, 0.05, 0.08, 'stahlS'); b.fertig();
    },
  },
  puffer: {
    hoehe: 0.95, lampen: [], quellen: [],
    form(b) {
      b.kasten(0, -0.05, 0, 0.96, 0.13, 0.96, 'dunkel').kasten(0, 0.08, 0, 0.84, 0.66, 0.84, 'hell', { k: 0.05 }).kasten(0, 0.18, 0, 0.87, 0.09, 0.87, 'rot', { k: 0.01 }).kasten(0, 0.74, 0, 0.7, 0.06, 0.7, 'stahlS');
      for (const [i, j] of E4) b.stab([i * 0.42, 0, j * 0.42], [i * 0.42, 0.8, j * 0.42], 0.03, 'stahl');
      for (const s of [-1, 1]) b.kasten(0, 0.32, s * 0.42, 0.26, 0.4, 0.03, 'loch', { k: 0 }); b.fertig();
      for (const s of [-1, 1]) b.kasten(0, 0, s * 0.43, 0.2, 0.36, 0.03, 'glutH', { k: 0 });
      b.fertig((m, _t, g) => m.makeScale(1, Math.max(0.02, klemme((g?.ausgang?.length ?? 60) / 200)), 1).setPosition(0, 0.34, 0));
    },
  },
  akku: {
    hoehe: 1, lampen: [[0, 0.4, 1.2, '#7dff9a']], quellen: [],
    form(b) {
      sockel(b, 1);
      for (const x of [-0.22, 0.22]) { b.zyl(x, 0.08, 0, 0.18, 0.18, 0.66, 'hell').zyl(x, 0.74, 0, 0.11, 0.1, 0.1, 'gold').ring(x, 0.22, 0, 0.182, 0.02, 'rot').ring(x, 0.62, 0, 0.182, 0.02, 'stahlS').kasten(x, 0.26, 0.17, 0.09, 0.34, 0.04, 'loch', { k: 0 }); }
      b.rohr([[-0.22, 0.84, 0], [-0.1, 0.94, 0], [0.1, 0.94, 0], [0.22, 0.84, 0]], 0.022, 'kupfer').kasten(0, 0.08, -0.32, 0.7, 0.4, 0.16, 'stahlS').fertig();
      for (const x of [-0.22, 0.22]) b.kasten(x, 0, 0.19, 0.06, 0.3, 0.02, 'gruenL', { k: 0 });
      b.fertig((m, _t, g) => m.makeScale(1, Math.max(0.03, klemme((g?.ladung ?? 120) / 200)), 1).setPosition(0, 0.28, 0));
    },
  },
  grossmine: {
    hoehe: 1.7, lampen: [[0, 0.5, 3, WARM]], quellen: [['staub', -0.45, 0.15, -0.45, 0.8], ['staub', 0.45, 0.15, 0.45, 0.8]],
    form(b) {
      for (const [x, z, w, t] of [[0, -0.86, 1.9, 0.2], [0, 0.86, 1.9, 0.2], [-0.86, 0, 0.2, 1.52], [0.86, 0, 0.2, 1.52], [0, 0, 1.52, 0.16], [0, 0, 0.16, 1.52]]) b.kasten(x, -0.05, z, w, 0.16, t, 'dunkel');
      b.fachwerk(0.1, 1.1, 0.82, 0.4, 2, 0.055, 'rot').kasten(0, 1.18, 0, 1.06, 0.34, 0.94, 'hell', { k: 0.07 }).kasten(0, 1.26, 0, 1.09, 0.09, 0.97, 'gold', { k: 0.01 }).kasten(-0.2, 1.52, 0, 0.4, 0.16, 0.5, 'stahlS').zyl(0.3, 1.52, 0.15, 0.09, 0.08, 0.3, 'stahlS').kugel(0.36, 1.58, -0.3, 0.045, 'rotL'); fenster(b, 0, 1.38, 0.475, 0.8, 4);
      for (const [i, j] of E4) b.stab([i * 0.42, 1.2, j * 0.42], [i * 0.42, 0.7, j * 0.42], 0.09, 'stahlS'); b.fertig();
      for (const [i, j] of E4) {
        b.zyl(0, -0.2, 0, 0.06, 0.06, 0.9, 'stahl').dreh(0, -0.42, 0, [[0, 0], [0.24, 0.26], [0.2, 0.34], [0, 0.36]], 'stahl', { ecken: 6 });
        for (let k = 0; k < (b.fein ? 16 : 6); k++) { const q = k / (b.fein ? 16 : 6), a = q * TAU * 2; b.kasten(Math.cos(a) * 0.14, -0.05 + q * 0.4, Math.sin(a) * 0.14, 0.2, 0.025, 0.1, k % 4 ? 'stahlS' : 'gold', { ry: -a, rx: 0.25, k: 0 }); }
        b.fertig((m, t) => m.makeRotationY(-i * j * t * 6).setPosition(i * 0.42, 0.42 + Math.sin(t * 2.4 + i + j) * 0.08, j * 0.42));
      }
    },
  },
  grossschmelze: {
    hoehe: 2.1, lampen: [[0, 1.2, 3.4, HEISS]], quellen: [['rauch', -0.5, 2.1, -0.45, 1.25], ['rauch', 0.5, 2.1, -0.45, 1.25], ['funken', 0, 0.35, 0.95, 0.9]],
    form(b) {
      sockel(b, 2);
      b.kasten(0, 0.08, -0.05, 1.76, 0.68, 1.6, 'hell', { k: 0.08 }).kasten(0, 0.22, -0.05, 1.79, 0.1, 1.63, 'rot', { k: 0.01 }).dreh(0, 0.76, 0.1, [[0.62, 0], [0.5, 0.26], [0.3, 0.36], [0, 0.38]], 'stahlS').ring(0, 0.8, 0.1, 0.6, 0.035, 'gold');
      for (const x of [-0.5, 0.5]) schlot(b, x, 0.7, -0.45, 0.2, 1.34);
      b.kasten(0, 0.1, 0.78, 1.16, 0.44, 0.2, 'dunkel').kasten(0, 0.16, 0.88, 0.96, 0.28, 0.03, 'glut').kasten(0, 0.16, 0.89, 0.7, 0.14, 0.03, 'glutH'); for (let k = -1; k < 2; k++) b.kasten(k * 0.3, 0.14, 0.9, 0.05, 0.32, 0.04, 'dunkel');
      b.rohr([[0.8, 0.3, 0.4], [0.98, 0.6, 0.4], [0.86, 1.0, 0.3], [0.44, 0.98, 0.14]], 0.075, 'kupfer').rohr([[-0.8, 0.3, 0.4], [-0.98, 0.6, 0.4], [-0.86, 1.0, 0.3], [-0.44, 0.98, 0.14]], 0.075, 'kupfer'); gelaender(b, -0.8, 0.7, 0.8, 0.7, 0.76); b.fertig();
    },
  },
  lavaschmelze: {
    hoehe: 1.4, lampen: [[0, 0.5, 2.3, HEISS]], quellen: [['rauch', 0, 1.36, 0, 0.7], ['glut', 0.3, 0.4, 0.3, 0.5]],
    form(b) {
      for (const [i, j] of E4) b.stab([i * 0.4, -0.8, j * 0.4], [i * 0.3, 0.2, j * 0.3], 0.05, 'stahlS');
      b.dreh(0, 0.08, 0, [[0.44, 0], [0.46, 0.08], [0.4, 0.14], [0.42, 0.42], [0.34, 0.6], [0.18, 0.7], [0, 0.72]], 'dunkel').ring(0, 0.34, 0, 0.42, 0.04, 'gold').ring(0, 0.62, 0, 0.32, 0.03, 'gold');
      schlot(b, 0, 0.74, 0, 0.13, 0.56);
      for (let k = 0; k < 4; k++) { const a = (k * TAU) / 4 + TAU / 8; b.kasten(Math.cos(a) * 0.4, 0.18, Math.sin(a) * 0.4, 0.05, 0.12, 0.2, 'glut', { ry: -a }).rohr([[Math.cos(a) * 0.4, 0.3, Math.sin(a) * 0.4], [Math.cos(a) * 0.54, 0.2, Math.sin(a) * 0.54], [Math.cos(a) * 0.5, -0.7, Math.sin(a) * 0.5]], 0.05, 'rot'); }
      b.fertig();
    },
  },
  station: {
    hoehe: 0.6, lampen: [[0, 0, 2.4, KALT]], quellen: [],
    form(b) {
      sockel(b, 2);
      b.kasten(0, 0.08, 0, 1.8, 0.22, 1.8, 'hell', { k: 0.08 }).kasten(0, 0.13, 0, 1.83, 0.07, 1.83, 'stahlS', { k: 0.01 }).zyl(0, 0.3, 0, 0.7, 0.68, 0.04, 'dunkel').ring(0, 0.34, 0, 0.6, 0.022, 'blau');
      for (const [i, j] of E4) b.zyl(i * 0.78, 0.3, j * 0.78, 0.05, 0.03, 0.18, 'gold').kugel(i * 0.78, 0.5, j * 0.78, 0.035, 'lampe');
      b.kasten(-0.7, 0.3, 0, 0.18, 0.3, 0.7, 'hellS').kasten(-0.6, 0.4, 0, 0.02, 0.12, 0.5, 'fenster').fertig();
      // Ein Pfeil zeigt, ob die Station verschickt oder empfängt.
      b.dreh(0, 0, 0, [[0, 0], [0.16, 0.24], [0, 0.24]], 'rot', { ecken: 4 }).zyl(0, 0.24, 0, 0.07, 0.07, 0.2, 'rot').fertig((m, t, g) => { const auf = g?.rolle !== 'aus'; m.makeRotationX(auf ? Math.PI : 0).setPosition(0.76, auf ? 1.0 + Math.sin(t * 2) * 0.05 : 0.55 + Math.sin(t * 2) * 0.05, 0); });
      drohne(b); b.teile[b.teile.length - 1].gelenk = (m, _t, g) => (g?.flug || g?.rolle === 'aus' ? false : m.makeScale(1.3, 1.3, 1.3).setPosition(0, 0.36, 0));
      rotoren(b); b.teile[b.teile.length - 1].gelenk = (m, _t, g) => (g?.flug || g?.rolle === 'aus' ? false : m.makeScale(1.3, 1.3, 1.3).setPosition(0, 0.36, 0));
    },
  },
  frachter: {
    hoehe: 2.6, lampen: [[0, 0.9, 2.6, WARM]], quellen: [],
    form(b) {
      sockel(b, 2);
      b.zyl(0, 0.08, 0, 0.84, 0.8, 0.08, 'stahlS').ring(0, 0.16, 0, 0.7, 0.03, 'gold').zyl(0, 0.13, 0, 0.42, 0.42, 0.04, 'loch', { k: 0 });
      for (const [i, j] of E4) b.kasten(i * 0.8, 0.08, j * 0.8, 0.2, 0.3, 0.2, 'hell', { k: 0.03 }).kugel(i * 0.8, 0.41, j * 0.8, 0.04, 'rotL'); b.fertig();
      rakete(b, 2.0, 0.42); b.fertig((m, t, g) => { const h = flughoehe(g); return h > 58 ? false : m.makeRotationY(h * 0.04).setPosition(Math.sin(t * 40) * (h > 0 && h < 1 ? 0.015 : 0), 0.18 + h, 0); });
    },
  },
  rampe: {
    hoehe: 3.6, lampen: [[0, 0.9, 3, WARM], [0.85, -0.6, 1.6, WARM]], quellen: [],
    form(b) {
      sockel(b, 2);
      b.zyl(-0.12, 0.08, 0.05, 0.76, 0.72, 0.1, 'stahlS').zyl(-0.12, 0.13, 0.05, 0.4, 0.4, 0.06, 'loch', { k: 0 }).ring(-0.12, 0.19, 0.05, 0.6, 0.03, 'gold');
      b.fachwerk(0.08, 3.1, 0.15, 0.13, 8, 0.03, 'rot', 0.76, -0.1).kasten(0.76, 3.18, -0.1, 0.36, 0.12, 0.36, 'hell').kugel(0.76, 3.36, -0.1, 0.05, 'rotL').stab([0.76, 3.3, -0.1], [0.2, 3.3, 0.0], 0.03, 'rot');
      for (const y of [1.1, 2.0]) b.kasten(0.46, y, -0.02, 0.36, 0.05, 0.12, 'gold').kasten(0.76, y - 0.05, -0.1, 0.4, 0.04, 0.4, 'stahlS');
      b.kasten(-0.76, 0.08, -0.74, 0.36, 0.5, 0.36, 'hell', { k: 0.04 }).kuppel(-0.76, 0.58, -0.74, 0.18, 'rot', 0.6).zyl(0.74, 0.08, 0.7, 0.17, 0.17, 0.5, 'stahl').kuppel(0.74, 0.58, 0.7, 0.17, 'stahl', 0.6).rohr([[0.74, 0.3, 0.5], [0.5, 0.25, 0.3], [0.3, 0.5, 0.16]], 0.035, 'gummi').fertig();
      // Das Schiff wächst Stück für Stück mit der Ladung.
      rakete(b, 2.7, 0.44); b.fertig((m, _t, g) => { const n = g?.eingang ? klemme(Object.values(g.eingang).reduce((a, c) => a + (c ?? 0), 0) / 720) : 1; return n <= 0 ? false : m.makeScale(0.55 + 0.45 * n, Math.max(0.06, n), 0.55 + 0.45 * n).setPosition(-0.12, 0.2, 0.05); });
    },
  },
  turm: {
    hoehe: 3, lampen: [[0, 0, 2, '#ffe08a']], quellen: [],
    form(b) {
      b.zyl(0, -0.05, 0, 0.98, 0.94, 0.12, 'beton', { ecken: b.fein ? 32 : 10 }).zyl(0, 0.07, 0, 0.3, 0.26, 0.16, 'dunkel').dreh(0, 0.2, 0, [[0.2, 0], [0.13, 1.2], [0.11, 2.1]], 'hell').ring(0, 0.8, 0, 0.165, 0.02, 'rot').ring(0, 1.5, 0, 0.13, 0.02, 'rot');
      b.zyl(0, 2.28, 0, 0.17, 0.21, 0.08, 'stahlS').zyl(0, 2.66, 0, 0.21, 0.14, 0.12, 'rot');
      for (const [i, j] of E4) b.stab([i * 0.13, 2.34, j * 0.13], [i * 0.13, 2.68, j * 0.13], 0.018, 'stahlS'); b.fertig();
      b.zyl(0, 0, 0, 0.13, 0.13, 0.3, 'glutH', { k: 0 }).fertig((m, t) => { const s = 1 + 0.05 * Math.sin(t * 4); m.makeScale(s, 1, s).setPosition(0, 2.36, 0); });
      for (let k = 0; k < 9; k++) {
        const a = (k * TAU) / 9 + 0.3, x = Math.cos(a) * 0.72, z = Math.sin(a) * 0.72;
        b.stab([x, 0.05, z], [x, 0.3, z], 0.02, 'stahlS').kasten(x, 0.29, z, 0.04, 0.24, 0.34, 'spiegel', { ry: -a, rz: 0.62, k: 0.006 }).kasten(x + Math.cos(a) * 0.025, 0.285, z + Math.sin(a) * 0.025, 0.03, 0.26, 0.36, 'stahlS', { ry: -a, rz: 0.62, k: 0.006 });
      }
      b.fertig();
    },
  },
  osmose: {
    hoehe: 1.1, lampen: [[0, 0.6, 2.6, '#7df0e0']], quellen: [['dampf', 0, 1.1, -0.7, 0.6]],
    form(b) {
      sockel(b, 2);
      // Zwei Paar Becken unter Glas, süß und salzig, dazwischen die Membran
      for (const [x, f] of [[-0.5, ['#2f9c94', 0.05, 0.1, 0.3]], [0.5, ['#3c86c4', 0.05, 0.1, 0.3]]] as const) for (const z of [-0.3, 0.46]) {
        b.zyl(x, 0.08, z, 0.38, 0.36, 0.34, 'hell').ring(x, 0.17, z, 0.375, 0.026, 'rot').ring(x, 0.42, z, 0.35, 0.03, 'gold').zyl(x, 0.41, z, 0.33, 0.33, 0.03, f as never, { k: 0 });
        for (let k = 0; k < 4; k++) { const a = (k * TAU) / 4 + 0.4; b.rohr([[x + Math.cos(a) * 0.34, 0.42, z + Math.sin(a) * 0.34], [x + Math.cos(a) * 0.26, 0.64, z + Math.sin(a) * 0.26], [x, 0.76, z]], 0.014, 'hell'); }
        b.zyl(x, 0.74, z, 0.07, 0.05, 0.06, 'rot');
      }
      b.kasten(0, 0.08, 0.08, 0.16, 0.86, 1.46, 'gold', { k: 0.03 }); for (let k = 0; k < 7; k++) b.kasten(0, 0.16, -0.54 + k * 0.205, 0.2, 0.66, 0.05, 'dunkel', { k: 0.01 }); b.kasten(0, 0.92, 0.08, 0.22, 0.05, 1.5, 'rot', { k: 0.012 });
      b.rohr([[-0.5, 0.4, -0.66], [-0.5, 0.86, -0.82], [0.5, 0.86, -0.82], [0.5, 0.4, -0.66]], 0.07, 'stahl').zyl(0, 0.08, -0.8, 0.16, 0.16, 0.9, 'stahlS').fertig();
      for (const x of [-0.5, 0.5]) for (let k = 0; k < 6; k++) b.kugel(x + Math.sin(k * 2.4) * 0.17, (k % 3) * 0.05, (k < 3 ? -0.3 : 0.46) + Math.cos(k * 2.4) * 0.17, 0.028, 'blauH');
      b.fertig((m, t) => m.makeTranslation(0, 0.46 + Math.sin(t * 3) * 0.03, 0));
      for (const x of [-0.5, 0.5]) for (const z of [-0.3, 0.46]) b.kuppel(x, 0.43, z, 0.33, ['#cfeef2', 0.04, 0.1], 0.95);
      b.fertig(undefined, true);
    },
  },
  sonnenofen: {
    hoehe: 1.1, lampen: [[0, 0, 1.4, '#ffe08a']], quellen: [['funken', 0.2, 0.55, 0.1, 0.5]],
    form(b) {
      sockel(b, 1);
      b.zyl(0.2, 0.08, 0.12, 0.22, 0.2, 0.36, 'hell').ring(0.2, 0.18, 0.12, 0.22, 0.022, 'rot').zyl(0.2, 0.42, 0.12, 0.17, 0.17, 0.03, 'dunkel').stab([-0.28, 0.08, -0.2], [-0.28, 0.55, -0.2], 0.04, 'stahlS'); b.fertig();
      b.zyl(0, 0, 0, 0.13, 0.13, 0.03, 'glutH', { k: 0 }).fertig((m, _t, g) => (g && !g.arbeitet ? false : m.makeTranslation(0.2, 0.45, 0.12)));
      const w = new Matrix4().makeRotationZ(-1.05);
      b.dreh(0, 0, 0, [[0, 0], [0.2, 0.04], [0.33, 0.12], [0.42, 0.24]], 'stahlS', { rund: true, m: w }).dreh(0, 0.012, 0, [[0.41, 0.24], [0.32, 0.125], [0.19, 0.045], [0, 0]], 'spiegel', { rund: true, m: w }).fertig((m, t) => m.makeRotationY(-0.6 + Math.sin(t * 0.3) * 0.05).setPosition(-0.28, 0.66, -0.2));
      // Lichtkegel vom Spiegel in den Ofen
      b.stab([-0.1, 0.86, -0.08], [0.2, 0.47, 0.12], 0.1, ['#fff2b0', 0.5, 0, 0.9, 0], 0.04).fertig((m, _t, g) => (g && !g.arbeitet ? false : m.identity()));
    },
  },
  elektrolyse: {
    hoehe: 1.1, lampen: [[0, 0.3, 1.9, '#ff9fe0']], quellen: [['dampf', 0, 0.75, 0, 0.6]],
    form(b) {
      sockel(b, 1);
      b.kasten(0, 0.08, 0, 0.84, 0.44, 0.8, 'hell', { k: 0.05 }).kasten(0, 0.16, 0, 0.87, 0.08, 0.83, 'rot', { k: 0.01 }).kasten(0, 0.5, 0, 0.68, 0.05, 0.62, 'dunkel').kasten(0, 0.545, 0, 0.58, 0.02, 0.52, ['#ff7fc0', 0.1, 0, 1.6], { k: 0 });
      for (const [x, f] of [[-0.2, 'dunkel'], [0, 'rot'], [0.2, 'dunkel']] as const) b.zyl(x, 0.5, 0, 0.055, 0.055, 0.42, f).zyl(x, 0.92, 0, 0.03, 0.03, 0.06, 'kupfer');
      b.stab([-0.3, 0.98, 0], [0.3, 0.98, 0], 0.03, 'gold').stab([-0.36, 0.5, 0], [-0.3, 0.98, 0], 0.025, 'gold').stab([0.36, 0.5, 0], [0.3, 0.98, 0], 0.025, 'gold').kasten(0.2, 0.3, 0.41, 0.2, 0.12, 0.02, 'lila').fertig();
      b.kugel(-0.1, 0, 0, 0.022, 'blauH').kugel(0.1, 0.05, 0.02, 0.018, 'blauH').fertig((m, t) => (Math.sin(t * 23) + Math.sin(t * 37) > 0.9 ? m.makeTranslation(0, 0.66 + 0.1 * Math.sin(t * 9), 0) : false));
    },
  },
  solarteich: {
    hoehe: 0.5, lampen: [[0, 0, 2.6, '#ffb27a']], quellen: [],
    form(b) {
      for (const [x, z, w, t] of [[0, -0.92, 2, 0.14], [0, 0.92, 2, 0.14], [-0.92, 0, 0.14, 1.7], [0.92, 0, 0.14, 1.7]]) b.kasten(x, -0.6, z, w, 0.86, t, 'hell', { k: 0.04 }).kasten(x, 0.18, z, w + 0.02, 0.05, t + 0.02, 'rot', { k: 0 });
      // Terrassen mit Salzkrusten, nach innen immer wärmer
      b.kasten(0, 0.06, 0, 1.74, 0.02, 1.74, ['#a84a78', 0.05, 0.1, 0.1], { k: 0 });
      for (const [r, c, e] of [[0.8, '#c65f86', 0.12], [0.6, '#e58a8e', 0.16], [0.41, '#f5a868', 0.24], [0.23, '#ffd873', 0.6]] as const) {
        const y = 0.08 + (0.8 - r) * 0.05;
        b.zyl(0, y, 0, r + 0.035, r + 0.02, 0.022, ['#fbeee6', 0.8, 0], { k: 0 }).zyl(0, y + 0.004, 0, r, r, 0.022, [c, 0.05, 0.1, e], { k: 0 });
        for (let k = 0; k < Math.round(r * 16); k++) { const a = k * 2.4 + r * 9; b.stein(Math.cos(a) * (r + 0.03), y + 0.02, Math.sin(a) * (r + 0.03), 0.028 + (k % 3) * 0.012, ['#fff6f0', 0.7, 0], k, 0.7, 0.3, 0); }
      }
      b.kasten(0.66, 0.1, 0.66, 0.44, 0.34, 0.44, 'hell', { k: 0.04 }).kasten(0.66, 0.44, 0.66, 0.46, 0.05, 0.46, 'rot').kugel(0.66, 0.54, 0.66, 0.05, 'lampe').rohr([[0.5, 0.3, 0.6], [0.2, 0.3, 0.5], [0, 0.12, 0.2]], 0.045, 'stahl').fertig();
      b.kasten(0, 0, 0, 0.3, 0.012, 0.016, ['#fff6e6', 0.3, 0, 0.7], { k: 0 }).kasten(0.1, 0, 0.3, 0.24, 0.012, 0.014, ['#fff6e6', 0.3, 0, 0.7], { k: 0 }).kasten(-0.2, 0, -0.34, 0.28, 0.012, 0.014, ['#fff6e6', 0.3, 0, 0.7], { k: 0 }).fertig((m, t) => m.makeTranslation(Math.sin(t * 0.8) * 0.12 - 0.1, 0.13, 0));
    },
  },
  methan: {
    hoehe: 1.6, lampen: [[0.5, 0.9, 2.6, HEISS]], quellen: [['rauch', 0.6, 1.7, -0.5, 1]],
    form(b) {
      sockel(b, 2);
      b.kugel(-0.42, 0.66, -0.2, 0.46, ['#d9b8e8', 0.25, 0.2]).ring(-0.42, 0.66, -0.2, 0.465, 0.022, 'hell').ring(-0.42, 0.66, -0.2, 0.465, 0.014, 'hell', { rx: Math.PI / 2 });
      for (let k = 0; k < 5; k++) { const a = (k * TAU) / 5; b.stab([-0.42 + Math.cos(a) * 0.44, 0.08, -0.2 + Math.sin(a) * 0.44], [-0.42 + Math.cos(a) * 0.4, 0.62, -0.2 + Math.sin(a) * 0.4], 0.03, 'stahlS'); }
      b.kasten(0.5, 0.08, 0.04, 0.72, 0.66, 1.5, 'hell', { k: 0.06 }).kasten(0.5, 0.2, 0.04, 0.75, 0.09, 1.53, 'rot', { k: 0.01 }).kasten(0.5, 0.18, 0.8, 0.34, 0.28, 0.03, 'glut').kasten(0.5, 0.18, 0.81, 0.18, 0.14, 0.03, 'glutH');
      schlot(b, 0.6, 0.7, -0.5, 0.16, 0.98); b.rohr([[-0.2, 0.3, 0.24], [0, 0.26, 0.5], [0.2, 0.3, 0.5]], 0.06, 'gold').zyl(-0.6, 0.08, 0.66, 0.18, 0.18, 0.36, 'stahl').kuppel(-0.6, 0.44, 0.66, 0.18, 'stahl', 0.5).fertig();
      b.kasten(0, -0.13, 0, 0.04, 0.26, 0.05, 'gold', { k: 0 }).kasten(0, -0.025, 0, 0.04, 0.05, 0.26, 'gold', { k: 0 }).ring(0, 0, 0, 0.14, 0.02, 'stahl', { rz: Math.PI / 2 }).fertig((m, t) => m.makeRotationX(t * 5).setPosition(0.88, 0.42, 0.2));
    },
  },
  pumpe: pumpe('blau'), lavapumpe: pumpe('glut'), sandpumpe: pumpe('gold'), solepumpe: pumpe('lila'),
  fusion: reaktor('blau', 'blauH', KALT, false), magma: reaktor('glut', 'glutH', HEISS, true),
  ...NEUBAU,
};

/** Kleinkram je Gebäude, nur aus der Nähe zu sehen. */
const BEIWERK: Partial<Record<Typ, (b: Former) => void>> = {
  mine: (b) => { schrank(b, -0.33, 0.07, 0.33, 0.4); leiter(b, 0, -0.37, 0.1, 0.94); },
  schmelze: (b) => { kiste(b, 0.34, 0.08, 0.32, 0.13, 'dunkel', 0.5); leiter(b, -0.1, -0.44, 0.08, 0.6); },
  montage: (b) => { klima(b, 0.68, 0.58, 0.45, 0.2); klima(b, 0.68, 0.58, 0.2, 0.2); antenne(b, 0.72, 0.8, -0.72, 0.6); leiter(b, 0.5, 0.89, 0.08, 0.6); leiter(b, 0.9, -0.3, 0.08, 0.6, false); },
  zelle: (b) => { klima(b, -0.66, 0.7, -0.62, 0.24); klima(b, 0.66, 0.7, -0.62, 0.24); schrank(b, 0.78, 0.08, 0.68, 0.5); fass(b, -0.8, 0.08, -0.22, 'gold'); fass(b, -0.8, 0.08, -0.02, 'rot'); leiter(b, 0.3, -0.36, 0.1, 0.72); },
  geo: (b) => { leiter(b, 0.46, 0.0, 0.1, 0.6); antenne(b, 0.7, 0.58, -0.6, 0.5); klima(b, 0.7, 0.58, -0.2, 0.18); },
  kraft: (b) => { klima(b, 0, 0.74, -0.2, 0.3); klima(b, 0, 0.74, -0.62, 0.24); leiter(b, 0.89, -0.5, 0.08, 0.76, false); schrank(b, 0.72, 0.08, 0.24, 0); fass(b, -0.84, 0.08, 0.84, 'gold'); antenne(b, 0.8, 0.74, -0.76, 0.55); },
  labor: (b) => { antenne(b, 0.78, 0.76, -0.72, 0.7); klima(b, 0.72, 0.5, 0.74, 0.2); klima(b, -0.76, 0.5, -0.72, 0.18); leiter(b, -0.6, 0.89, 0.08, 0.5); b.rohr([[0.42, 0.62, -0.5], [0.3, 0.72, -0.62], [-0.1, 0.62, -0.72], [-0.2, 0.52, -0.56]], 0.03, 'kupfer'); },
  teilewerk: (b) => { klima(b, 0.74, 1.04, 0.4, 0.18); klima(b, 0.74, 1.04, 0.1, 0.18); kiste(b, -0.72, 0.57, 0.36, 0.13); kiste(b, -0.7, 0.57, 0.5, 0.1, 'rotS', 0.7); leiter(b, 0.4, 0.89, 0.08, 0.56); schrank(b, 0.44, 0.57, -0.42, 0); },
  grossmine: (b) => { klima(b, 0.34, 1.52, 0.34, 0.2); leiter(b, 0.2, 0.49, 0.9, 1.5); antenne(b, -0.44, 1.52, -0.36, 0.6); schrank(b, 0.86, 0.11, 0.6, 1.57); fass(b, -0.86, 0.11, 0.5, 'gold'); fass(b, -0.86, 0.11, 0.3, 'rot'); },
  grossschmelze: (b) => { klima(b, 0, 0.76, -0.68, 0.24); leiter(b, 0.89, -0.4, 0.08, 0.8, false); leiter(b, -0.89, -0.4, 0.08, 0.8, false); schrank(b, -0.78, 0.08, 0.86, 0); fass(b, 0.82, 0.08, 0.84, 'gold'); },
  station: (b) => { kiste(b, -0.36, 0.3, -0.76, 0.17); kiste(b, -0.16, 0.3, -0.78, 0.13, 'rotS', 0.6); kiste(b, -0.34, 0.43, -0.76, 0.12, 'gold', 0.5); schrank(b, 0.2, 0.3, -0.78, 0); antenne(b, -0.72, 0.6, 0.28, 0.6); },
  frachter: (b) => { schrank(b, 0, 0.08, -0.86, 0); fass(b, 0.3, 0.08, 0.84, 'gold'); fass(b, 0.48, 0.08, 0.86, 'rot'); b.rohr([[-0.78, 0.2, 0.2], [-0.62, 0.16, 0.1], [-0.4, 0.3, 0]], 0.03, 'gummi'); },
  rampe: (b) => { leiter(b, 0.92, -0.1, 0.1, 3.1, false); schrank(b, -0.36, 0.08, -0.84, 0); kiste(b, -0.8, 0.08, 0.76, 0.18); kiste(b, -0.6, 0.08, 0.82, 0.14, 'rotS', 0.6); fass(b, 0.3, 0.08, 0.84, 'gold'); },
  kuppel: (b) => { klima(b, -1.02, 0.48, 1.02, 0.2); klima(b, 1.02, 0.48, 1.02, 0.2); antenne(b, 1.12, 0.12, -0.9, 1.2); fass(b, -1.2, 0.12, -0.8, 'blau'); fass(b, -1.06, 0.12, -0.96, 'gold'); kiste(b, 1.3, 0.12, 0.5, 0.16); },
  methan: (b) => { klima(b, 0.42, 0.74, 0.44, 0.26); leiter(b, 0.88, 0.5, 0.08, 0.76, false); schrank(b, -0.2, 0.08, 0.8, 0); antenne(b, 0.76, 0.74, 0.1, 0.5); leiter(b, -0.42, 0.24, 0.1, 0.9); },
  fusion: (b) => { schrank(b, 0.62, 0.08, 0.8, 0.5); schrank(b, -0.62, 0.08, 0.8, -0.5); leiter(b, 0, -0.86, 0.1, 0.66); },
  magma: (b) => { schrank(b, 0.62, 0.08, 0.8, 0.5); fass(b, -0.66, 0.08, 0.76, 'gold'); fass(b, -0.8, 0.08, 0.64, 'rot'); leiter(b, 0, -0.86, 0.1, 0.66); },
  puffer: (b) => { leiter(b, 0.3, 0.43, 0.08, 0.76); klima(b, -0.15, 0.8, 0, 0.2); },
  akku: (b) => { schrank(b, 0.3, 0.08, 0.36, 0); },
  osmose: (b) => { leiter(b, -0.92, 0.3, 0.08, 0.76, false); schrank(b, 0.7, 0.08, -0.82, 3.14); fass(b, -0.78, 0.08, -0.8, 'gold'); },
  bio: (b) => { schrank(b, 0.74, 0.08, 0.82, 0.3); fass(b, -0.84, 0.08, 0.82, 'gruen'); },
  plasma: (b) => { schrank(b, 0.8, 0.08, 0.8, 0.6); antenne(b, 0.84, 0.08, -0.84, 1.3); },
  replikator: (b) => { schrank(b, 0.82, 0.08, 0.82, 0.6); schrank(b, -0.82, 0.08, 0.82, -0.6); },
  nullpunkt: (b) => { schrank(b, 0.4, 0.1, 1.34, 0); schrank(b, 0.1, 0.1, 1.34, 0); kiste(b, -1.3, 0.1, 1.2, 0.2); fass(b, -1.3, 0.1, 0.9, 'gold'); },
  rohrfabrik: (b) => { kiste(b, -1.34, 0.1, 1.3, 0.18); kiste(b, -1.32, 0.1, 1.06, 0.15, 'rotS', 0.6); fass(b, 1.34, 0.1, 1.34, 'gold'); fass(b, 1.18, 0.1, 1.36, 'rot'); schrank(b, 0.8, 0.1, 1.38, 0); },
  schmiede: (b) => { kiste(b, 1.32, 0.1, 1.3, 0.2, 'dunkel'); schrank(b, -1.3, 0.1, 1.32, -0.5); fass(b, 1.36, 0.1, 1.0, 'gold'); },
  antimaterie: (b) => { schrank(b, 1.3, 0.1, 1.3, 0.7); schrank(b, -1.3, 0.1, 1.3, -0.7); },
  katapult: (b) => { kiste(b, 1.3, 0.1, 1.28, 0.2); kiste(b, 1.28, 0.26, 1.26, 0.15, 'rotS', 0.6); schrank(b, 0.9, 0.1, 1.36, 0); },
};

const fertig = new Map<string, Modell>();
export function modell(typ: Exclude<Typ, 'band'>, p: PlanetId): Modell {
  const name = typ === 'mine' ? typ + p : typ;
  let m = fertig.get(name);
  if (!m) {
    const d = BAU[typ], mach = (fein: boolean) => { const b = new Former(fein); if (fein) BEIWERK[typ]?.(b); d.form(b, p); return b.teile; };
    fertig.set(name, (m = { hoehe: d.hoehe, lampen: d.lampen ?? [], quellen: d.quellen ?? [], fein: mach(true), grob: mach(false) }));
  }
  return m;
}
const baender = new Map<number, [Teil, Teil]>();
export function bandmodell(zulauf: number): [Teil, Teil] {
  let m = baender.get(zulauf);
  if (!m) baender.set(zulauf, (m = [true, false].map((fein) => { const b = new Former(fein); bandform(zulauf)(b); return b.teile[0]; }) as [Teil, Teil]));
  return m;
}
