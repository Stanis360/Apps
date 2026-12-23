import { Matrix4 } from 'three';
import { E4, HEISS, KALT, S, TAU, WARM, drehe, fenster, gelaender, klemme, pumpe, sockel } from './bauteile';
import type { Bau } from './bauteile';
import { Former } from './former';
import type { Gelenk } from './former';

type Neu = 'bio' | 'resonator' | 'blitz' | 'plasma' | 'moorpumpe' | 'brutkammer' | 'pilzfarm' | 'kluftbagger' | 'prismenschmelze' | 'prismenturm' | 'quecksilberpumpe' | 'lichtbogen' | 'sturmturbine' | 'nanopumpe' | 'replikator'
  | 'nullpunkt' | 'grossmast' | 'rohrfabrik' | 'schmiede' | 'katapult' | 'empfaenger' | 'antimaterie';
type Stoff = readonly [string, number, number, number?, number?];
const GRUEN = '#6dffb0', LILA = '#c48cff', TUERKIS = '#4ff0dc', BLITZ = '#9fd4ff';
const gruenH: Stoff = ['#9dffcf', 0.3, 0, 1.7, 2], lilaH: Stoff = ['#e2b4ff', 0.2, 0, 1.6], tuerkis: Stoff = ['#5ff5e0', 0.25, 0, 2.2], strom: Stoff = ['#b8e2ff', 0.2, 0, 3.2], glasK: Stoff = ['#a8f0cf', 0.04, 0.1], glasL: Stoff = ['#c79bff', 0.05, 0.3, 0.3];
const flimmer = (t: number) => Math.sin(t * 31) + Math.sin(t * 47 + 1) > 0.35;
const arbeitet = (g?: { arbeitet?: boolean }) => !g || g.arbeitet !== false;
/** Gezackter Blitz zwischen zwei Punkten. */
const zacken = (b: Former, a: readonly [number, number, number], c: readonly [number, number, number], n: number, weite: number, r: number, start = 1): void => {
  let v = [...a] as [number, number, number];
  for (let i = 1; i <= n; i++) {
    const q = i / n, w = i === n ? 0 : weite, p: [number, number, number] = [a[0] + (c[0] - a[0]) * q + Math.sin(i * 7.3 + start) * w, a[1] + (c[1] - a[1]) * q, a[2] + (c[2] - a[2]) * q + Math.cos(i * 5.1 + start * 2) * w];
    b.stab(v, p, r, strom, r, 4);
    v = p;
  }
};
/** Pilz aus Stiel und Hut, Hut unten leuchtend. */
const pilz = (b: Former, x: number, y: number, z: number, h: number, r: number, hut: Stoff): void => {
  b.zyl(x, y, z, r * 0.24, r * 0.17, h, ['#eadfc8', 0.6, 0]).dreh(x, y + h, z, [[r * 0.3, 0], [r * 0.95, -r * 0.08], [r, 0.01], [r * 0.82, r * 0.34], [r * 0.45, r * 0.55], [0, r * 0.62]], hut, { rund: true }).dreh(x, y + h - 0.012, z, [[r * 0.93, -r * 0.06], [r * 0.2, 0]], gruenH);
};
const umlauf = (n: number, r: number, y: number, tempo: number): Gelenk => (m, t) => m.makeRotationY(t * tempo + n).multiply(S.makeTranslation(r, y, 0));

/** Alle Gebäude hinter dem Sternentor. */
export const NEUBAU: Record<Neu, Bau> = {
  // ---------- Pilzplanet ----------
  bio: {
    hoehe: 1.5, lampen: [[0, 0.1, 3, GRUEN]], quellen: [['dampf', 0.66, 1.4, -0.62, 0.7]],
    form(b) {
      sockel(b, 2);
      b.zyl(-0.22, 0.08, 0.12, 0.66, 0.62, 0.3, 'hell').ring(-0.22, 0.2, 0.12, 0.65, 0.035, 'rot').ring(-0.22, 0.4, 0.12, 0.6, 0.03, 'gold');
      // Unter dem Glas wächst ein kleiner Pilzgarten.
      b.drinnen = true;
      b.zyl(-0.22, 0.38, 0.12, 0.55, 0.55, 0.05, ['#4c7a3a', 0.9, 0], { k: 0 });
      for (let k = 0; k < (b.fein ? 9 : 4); k++) { const a = k * 2.4, r = 0.14 + (k % 3) * 0.13; pilz(b, -0.22 + Math.cos(a) * r, 0.42, 0.12 + Math.sin(a) * r, 0.13 + (k % 4) * 0.06, 0.07 + (k % 3) * 0.02, ([['#e0612f', 0.5, 0, 0.25], ['#63d8a4', 0.4, 0, 0.6], ['#c46be0', 0.5, 0, 0.35]] as Stoff[])[k % 3]); }
      b.drinnen = false;
      for (let k = 0; k < 6; k++) { const a = (k * TAU) / 6; b.rohr([[-0.22 + Math.cos(a) * 0.6, 0.38, 0.12 + Math.sin(a) * 0.6], [-0.22 + Math.cos(a) * 0.55, 0.78, 0.12 + Math.sin(a) * 0.55], [-0.22 + Math.cos(a) * 0.12, 1.12, 0.12 + Math.sin(a) * 0.12]], 0.022, 'hell'); }
      b.zyl(-0.22, 1.08, 0.12, 0.14, 0.1, 0.12, 'rot');
      b.kasten(0.64, 0.08, 0.3, 0.46, 0.5, 1.1, 'hell', { k: 0.05 }).kasten(0.64, 0.2, 0.3, 0.49, 0.08, 1.13, 'rot', { k: 0.01 }).zyl(0.66, 0.08, -0.62, 0.2, 0.17, 1.2, 'stahlS').ring(0.66, 1.18, -0.62, 0.18, 0.03, 'rot').zyl(-0.68, 0.08, -0.68, 0.19, 0.19, 0.5, ['#e05fb4', 0.35, 0.1]).kuppel(-0.68, 0.58, -0.68, 0.19, 'hell', 0.6);
      fenster(b, 0.64, 0.36, 0.86, 0.36, 2); b.rohr([[-0.68, 0.5, -0.5], [-0.6, 0.74, -0.4], [-0.44, 0.62, -0.3]], 0.05, 'kupfer').rohr([[0.2, 0.3, 0.6], [0.4, 0.3, 0.74], [0.5, 0.26, 0.6]], 0.05, 'stahl').fertig();
      for (let k = 0; k < 7; k++) b.kugel(Math.cos(k * 2.2) * 0.28, (k % 4) * 0.13, Math.sin(k * 2.2) * 0.28, 0.05 + (k % 3) * 0.02, k % 2 ? gruenH : ['#ffb0e2', 0.3, 0, 1.4, 2]);
      b.fertig((m, t) => m.makeRotationY(t * 0.5).multiply(S.makeScale(0.7, 0.8, 0.7)).setPosition(-0.22, 0.66 + Math.sin(t * 1.3) * 0.06, 0.12));
      b.kuppel(-0.22, 0.4, 0.12, 0.57, glasK, 1.25).fertig(undefined, true);
    },
  },
  moorpumpe: pumpe(['#6fae4a', 0.4, 0.1]),
  brutkammer: {
    hoehe: 1.3, lampen: [[0, 0.4, 2, GRUEN]], quellen: [['dampf', 0.24, 1.2, -0.24, 0.5]],
    form(b) {
      sockel(b, 1);
      b.zyl(0, 0.08, 0, 0.42, 0.4, 0.26, 'hell').ring(0, 0.17, 0, 0.415, 0.028, 'rot').ring(0, 0.35, 0, 0.385, 0.022, 'gold');
      pilz(b, -0.08, 0.34, 0.04, 0.2, 0.17, ['#e0612f', 0.35, 0, 0.35]); pilz(b, 0.15, 0.34, -0.06, 0.13, 0.11, ['#d8453a', 0.35, 0, 0.35]); pilz(b, 0.05, 0.34, 0.2, 0.08, 0.08, ['#ff9a4a', 0.35, 0, 0.35]);
      b.zyl(0.28, 0.08, -0.3, 0.1, 0.085, 1.0, 'stahlS').ring(0.28, 1.04, -0.3, 0.09, 0.02, 'rot').kasten(-0.34, 0.08, -0.32, 0.18, 0.44, 0.18, 'gold').rohr([[0.28, 0.6, -0.22], [0.2, 0.8, -0.1], [0.05, 0.72, 0]], 0.03, 'kupfer').kasten(0, 0.14, 0.41, 0.24, 0.14, 0.05, 'glut').fertig();
      for (let k = 0; k < 5; k++) b.kugel(Math.cos(k * 1.3) * 0.2, (k % 3) * 0.08, Math.sin(k * 1.3) * 0.2, 0.018, gruenH);
      b.fertig((m, t) => m.makeRotationY(t * 0.9).setPosition(0, 0.5 + Math.sin(t * 1.8) * 0.04, 0));
      b.kuppel(0, 0.35, 0, 0.37, glasK, 1.0).fertig(undefined, true);
    },
  },
  pilzfarm: {
    hoehe: 2.2, lampen: [[0, 0, 4.4, GRUEN]], quellen: [],
    form(b) {
      b.zyl(0, -0.05, 0, 0.98, 0.94, 0.2, 'hell', { ecken: b.fein ? 36 : 10 }).ring(0, 0.1, 0, 0.95, 0.03, 'rot').zyl(0, 0.13, 0, 0.86, 0.86, 0.05, ['#3a2f2c', 0.95, 0]);
      for (const [x, z, h, r, c] of [[-0.12, -0.08, 1.35, 0.7, '#3fa3b8'], [0.55, 0.35, 0.72, 0.34, '#5a7fe0'], [-0.5, 0.5, 0.5, 0.28, '#4fc7a0'], [0.42, -0.6, 0.42, 0.22, '#7a6ae8']] as const) pilz(b, x, 0.14, z, h, r, [c, 0.32, 0, 0.45, 2]);
      for (let k = 0; k < 8; k++) { const a = (k * TAU) / 8 + 0.2; b.kugel(Math.cos(a) * 0.62 - 0.12, 1.66, Math.sin(a) * 0.62 * 0.8 - 0.08, 0.05, gruenH, 0.5); }
      for (const [i, j] of E4) b.rohr([[i * 0.72, 0.16, j * 0.66], [i * 0.5, 0.3, j * 0.44], [i * 0.1 - 0.12, 0.24, j * 0.1 - 0.08]], 0.028, 'kupfer');
      b.kasten(0.02, 0.1, 0.86, 0.4, 0.26, 0.16, 'hell', { k: 0.03 }).kasten(0.02, 0.2, 0.945, 0.28, 0.08, 0.02, 'fenster').fertig();
      for (let k = 0; k < 9; k++) b.kugel(Math.cos(k * 0.7) * (0.4 + (k % 3) * 0.16), (k % 5) * 0.2, Math.sin(k * 0.7) * (0.4 + (k % 3) * 0.16), 0.022, gruenH);
      b.fertig((m, t) => m.makeRotationY(t * 0.35).setPosition(0, 0.5 + Math.sin(t * 0.8) * 0.1, 0));
    },
  },
  // ---------- Kristallplanet ----------
  resonator: {
    hoehe: 2, lampen: [[0, 0, 3.4, LILA]], quellen: [],
    form(b) {
      b.zyl(0, -0.05, 0, 0.96, 0.9, 0.16, 'dunkel', { ecken: 6 }).zyl(0, 0.1, 0, 0.74, 0.68, 0.14, 'hell', { ecken: 6 }).ring(0, 0.18, 0, 0.72, 0.03, 'rot');
      // Stimmgabeln rund um den Kristall
      for (let k = 0; k < 3; k++) { const a = (k * TAU) / 3 + 0.5, x = Math.cos(a) * 0.66, z = Math.sin(a) * 0.66; b.kasten(x, 0.1, z, 0.22, 0.34, 0.28, 'hell', { ry: -a, k: 0.03 }); for (const s of [-1, 1]) b.stab([x - Math.sin(a) * 0.09 * s, 0.42, z + Math.cos(a) * 0.09 * s], [x * 0.94 - Math.sin(a) * 0.09 * s, 1.5, z * 0.94 + Math.cos(a) * 0.09 * s], 0.035, 'gold'); b.stab([x - Math.sin(a) * 0.09, 0.46, z + Math.cos(a) * 0.09], [x + Math.sin(a) * 0.09, 0.46, z - Math.cos(a) * 0.09], 0.045, 'gold'); }
      b.fertig();
      const schwebt: Gelenk = (m, t) => m.makeRotationY(t * 0.9).setPosition(0, 0.86 + Math.sin(t * 1.7) * 0.06, 0);
      b.kristall([0, -0.2, 0], [0, 0.5, 0], 0.1, lilaH).kristall([0.2, -0.1, 0], [0.3, 0.3, 0.02], 0.05, lilaH).kristall([-0.2, -0.16, 0.05], [-0.29, 0.16, 0.08], 0.045, lilaH).fertig(schwebt);
      b.kristall([0, 0, 0], [0, 0.72, 0], 0.22, ['#cfa6ff', 0.04, 0.1]).kristall([0, 0, 0], [0, -0.4, 0], 0.22, ['#cfa6ff', 0.04, 0.1]).fertig(schwebt, true);
      for (let k = 0; k < 2; k++) b.ring(0, 0, 0, 0.3, 0.014, lilaH).fertig((m, t, g) => { if (!arbeitet(g)) return false; const q = (t * 0.5 + k / 2) % 1, s = 0.7 + q * 2.1; return m.makeScale(s, 1 - q, s).setPosition(0, 0.3 + q * 0.9, 0); });
    },
  },
  kluftbagger: {
    hoehe: 1.3, lampen: [[0, 0.2, 1.8, LILA]], quellen: [['staub', 0, -0.1, 0, 0.6]],
    form(b) {
      for (const [i, j] of E4) b.stab([i * 0.44, -1.1, j * 0.44], [i * 0.4, 0.14, j * 0.4], 0.05, 'stahlS').stab([i * 0.4, 0.14, j * 0.4], [i * 0.14, 1.0, j * 0.14], 0.032, 'rot');
      for (const [x, z, w, t] of [[0, -0.4, 0.94, 0.14], [0, 0.4, 0.94, 0.14], [-0.4, 0, 0.14, 0.7], [0.4, 0, 0.14, 0.7]]) b.kasten(x, 0.08, z, w, 0.1, t, 'dunkel');
      b.kasten(0, 0.96, 0, 0.44, 0.22, 0.4, 'hell', { k: 0.04 }).kasten(0, 1.02, 0, 0.47, 0.06, 0.43, 'gold', { k: 0.01 }).kugel(0.14, 1.22, 0.1, 0.035, 'rotL'); fenster(b, 0, 1.06, 0.205, 0.3, 2); gelaender(b, -0.42, 0.44, 0.42, 0.44, 0.18); b.fertig();
      // Greifer am Seil
      for (const s of [-0.06, 0.06]) b.stab([s, 0.1, 0], [s, 1.6, 0], 0.012, 'gummi');
      b.zyl(0, 0, 0, 0.12, 0.09, 0.14, 'gold'); for (let k = 0; k < 4; k++) { const a = (k * TAU) / 4; b.rohr([[Math.cos(a) * 0.08, 0.02, Math.sin(a) * 0.08], [Math.cos(a) * 0.2, -0.1, Math.sin(a) * 0.2], [Math.cos(a) * 0.05, -0.28, Math.sin(a) * 0.05]], 0.03, 'stahl'); }
      b.kristall([0, -0.26, 0], [0.03, 0.02, 0.02], 0.07, lilaH).fertig((m, t) => m.makeRotationY(t * 0.8).setPosition(0, -0.36 + Math.sin(t * 1.4) * 0.44, 0));
    },
  },
  prismenschmelze: {
    hoehe: 1.4, lampen: [[0, 0.3, 2.1, LILA], [0, 0.6, 1.2, HEISS]], quellen: [['funken', 0, 0.44, 0.1, 0.5]],
    form(b) {
      sockel(b, 1);
      b.zyl(0, 0.08, 0.06, 0.38, 0.34, 0.26, 'hell').ring(0, 0.17, 0.06, 0.375, 0.026, 'rot').zyl(0, 0.34, 0.06, 0.24, 0.24, 0.03, 'dunkel').zyl(0, 0.36, 0.06, 0.19, 0.19, 0.015, 'glutH', { k: 0 });
      for (const s of [-1, 1]) b.stab([s * 0.4, 0.08, -0.32], [s * 0.34, 0.95, -0.12], 0.04, 'stahlS').stab([s * 0.34, 0.95, -0.12], [s * 0.2, 1.02, 0.04], 0.03, 'gold');
      b.kasten(0, 0.08, -0.36, 0.5, 0.36, 0.14, 'hellS').fertig();
      // Dreikantiges Prisma aus Glas mit goldenen Fassungen und einem hellen Faden darin
      const wiege: Gelenk = (m, t) => m.makeRotationX(Math.sin(t * 0.7) * 0.4).setPosition(0, 1.02, 0.04), quer = (y: number, r: number, h: number, f: Stoff) => b.nimm(new Former(b.fein).zyl(0, y, 0, r, r, h, f, { ecken: 3, k: 0 }).fertig().teile[0].geo.rotateZ(Math.PI / 2), f);
      quer(-0.26, 0.22, 0.05, ['#eea827', 0.32, 0.45]); quer(0.21, 0.22, 0.05, ['#eea827', 0.32, 0.45]); quer(-0.21, 0.13, 0.42, ['#d9b4ff', 0.05, 0.1, 0.8]); b.fertig(wiege);
      quer(-0.21, 0.19, 0.42, ['#e3d0ff', 0.03, 0.1]); b.fertig(wiege, true);
      ([['#ff5a4a', -0.1], ['#ffd25a', -0.035], ['#5affa0', 0.035], ['#6a8cff', 0.1]] as const).forEach(([c, x]) => b.stab([x * 0.5, 0.98, 0.04], [x * 1.3, 0.37, 0.06], 0.012, [c, 0.4, 0, 2.6], 0.02));
      b.fertig((m, _t, g) => (arbeitet(g) ? m.identity() : false));
    },
  },
  prismenturm: {
    hoehe: 3.2, lampen: [[0, 0, 4, LILA]], quellen: [],
    form(b) {
      b.zyl(0, -0.05, 0, 0.98, 0.94, 0.14, 'beton', { ecken: 6 }).zyl(0, 0.08, 0, 0.5, 0.4, 0.34, 'hell', { ecken: 6 }).ring(0, 0.3, 0, 0.44, 0.03, 'rot');
      b.fachwerk(0.4, 1.3, 0.26, 0.1, 4, 0.03, 'stahl').zyl(0, 1.7, 0, 0.2, 0.26, 0.12, 'hell').ring(0, 1.8, 0, 0.24, 0.022, 'gold');
      ['#ff5a4a', '#ffa04a', '#ffe06a', '#5affa0', '#5ac8ff', '#a06aff'].forEach((c, k) => { const a = (k * TAU) / 6 + TAU / 12, x = Math.cos(a) * 0.76, z = Math.sin(a) * 0.76; b.stab([x, 0.05, z], [x, 0.26, z], 0.03, 'stahlS').kasten(x, 0.24, z, 0.05, 0.3, 0.36, [c, 0.12, 0.3, 0.55], { ry: -a, rz: 0.5, k: 0.01 }); });
      b.fertig();
      b.kristall([0, 0, 0], [0, 0.86, 0], 0.3, glasL).kristall([0, 0, 0], [0, -0.3, 0], 0.3, glasL).fertig((m, t) => m.makeRotationY(t * 0.4).setPosition(0, 2.14, 0));
      b.kristall([0, 0.05, 0], [0, 0.55, 0], 0.13, lilaH).fertig((m, t) => { const s = 1 + 0.08 * Math.sin(t * 3); return m.makeScale(s, s, s).setPosition(0, 2.12, 0); });
    },
  },
  // ---------- Sturmplanet ----------
  blitz: {
    hoehe: 3.3, lampen: [[0, 0, 3.2, BLITZ]], quellen: [['funken', 0, 2.9, 0, 0.6]],
    form(b) {
      sockel(b, 2);
      b.zyl(0, 0.08, 0, 0.56, 0.48, 0.3, 'hell').ring(0, 0.2, 0, 0.55, 0.035, 'rot').zyl(0, 0.38, 0, 0.3, 0.26, 0.16, 'stahlS');
      b.dreh(0, 0.54, 0, [[0.14, 0], [0.09, 1.2], [0.05, 2.1], [0.012, 2.7]], 'stahl');
      for (let k = 0; k < 6; k++) b.ring(0, 0.66 + k * 0.17, 0, 0.21 - k * 0.012, 0.035, k % 2 ? 'kupfer' : 'kupfer');
      b.ring(0, 2.0, 0, 0.34, 0.05, 'stahl').ring(0, 2.4, 0, 0.2, 0.035, 'stahl');
      for (const [i, j] of E4) b.zyl(i * 0.72, 0.08, j * 0.72, 0.14, 0.14, 0.5, 'gold').kuppel(i * 0.72, 0.58, j * 0.72, 0.14, 'stahl', 0.6).rohr([[i * 0.72, 0.62, j * 0.72], [i * 0.5, 0.86, j * 0.5], [i * 0.22, 0.6, j * 0.22]], 0.026, 'kupfer');
      b.fertig();
      for (let k = 0; k < 3; k++) { const a = (k * TAU) / 3; zacken(b, [Math.cos(a) * 0.32, 2.0, Math.sin(a) * 0.32], [Math.cos(a + 1) * 0.12, 1.1, Math.sin(a + 1) * 0.12], 5, 0.09, 0.012, k + 1); b.fertig((m, t, g) => (arbeitet(g) && flimmer(t * 0.7 + k * 9) ? m.identity() : false)); }
    },
  },
  quecksilberpumpe: pumpe('stahl'),
  lichtbogen: {
    hoehe: 1.3, lampen: [[0, 0.2, 2.6, BLITZ]], quellen: [['funken', 0, 0.5, 0, 0.9], ['rauch', 0.3, 1.1, -0.3, 0.5]],
    form(b) {
      sockel(b, 1);
      b.zyl(0, 0.08, 0, 0.42, 0.4, 0.36, 'stahlS').ring(0, 0.18, 0, 0.42, 0.03, 'rot').ring(0, 0.42, 0, 0.39, 0.035, 'hell').zyl(0, 0.42, 0, 0.33, 0.33, 0.02, 'glut', { k: 0 });
      b.kasten(-0.36, 0.08, -0.36, 0.2, 0.98, 0.2, 'hell', { k: 0.03 }).kasten(0.36, 0.08, -0.36, 0.2, 0.98, 0.2, 'hell', { k: 0.03 }).kasten(0, 0.98, -0.3, 0.92, 0.12, 0.2, 'gold', { k: 0.02 });
      for (const x of [-0.17, 0, 0.17]) b.stab([x, 1.04, -0.26], [x * 0.8, 1.04, 0], 0.035, 'gold').zyl(x * 0.8, 0.6, 0, 0.035, 0.045, 0.5, 'dunkel').rohr([[x, 1.08, -0.3], [x * 1.6, 1.22, -0.36], [x * 1.9, 0.9, -0.42]], 0.018, 'kupfer');
      b.fertig();
      for (const [k, x] of [-0.136, 0, 0.136].entries()) { zacken(b, [x, 0.6, 0], [x * 1.4, 0.44, 0.06], 3, 0.045, 0.013, k + 2); b.fertig((m, t, g) => (arbeitet(g) && flimmer(t + k * 5) ? m.identity() : false)); }
    },
  },
  sturmturbine: {
    hoehe: 3, lampen: [[0, 0.8, 2, WARM]], quellen: [],
    form(b) {
      b.zyl(0, -0.05, 0, 0.96, 0.9, 0.18, 'beton', { ecken: b.fein ? 32 : 10 }).zyl(0, 0.12, 0, 0.42, 0.36, 0.3, 'hell').ring(0, 0.26, 0, 0.42, 0.035, 'rot').zyl(0, 0.4, 0, 0.09, 0.07, 2.3, 'stahlS');
      for (let k = 0; k < 3; k++) { const a = (k * TAU) / 3; b.stab([Math.cos(a) * 0.86, 0.1, Math.sin(a) * 0.86], [Math.cos(a) * 0.86, 2.6, Math.sin(a) * 0.86], 0.045, 'stahl').stab([Math.cos(a) * 0.86, 2.6, Math.sin(a) * 0.86], [0, 2.72, 0], 0.035, 'stahl').kugel(Math.cos(a) * 0.86, 2.64, Math.sin(a) * 0.86, 0.045, 'rotL'); }
      b.ring(0, 2.6, 0, 0.86, 0.035, 'stahl').zyl(0, 2.68, 0, 0.14, 0.08, 0.12, 'rot'); fenster(b, 0, 0.24, 0.4, 0.4, 2); b.fertig();
      // Verdrehte Flügel um die Hochachse
      for (let k = 0; k < 3; k++) { const n = b.fein ? 11 : 5; for (let i = 0; i < n; i++) { const q = i / (n - 1), a = (k * TAU) / 3 + q * 1.9, r = 0.62 * Math.sin(Math.PI * (0.18 + q * 0.64)); b.kasten(Math.cos(a) * r, q * 1.85, Math.sin(a) * r, 0.06, 1.9 / (n - 1), 0.3, i % 4 === 3 ? 'rot' : 'hell', { ry: -a, rx: -0.42, k: 0.012 }); if (i % 5 === 0) b.stab([0, q * 1.85 + 0.08, 0], [Math.cos(a) * r, q * 1.85 + 0.08, Math.sin(a) * r], 0.022, 'stahlS'); } }
      b.fertig(drehe(0, 0.6, 0, 3.4));
    },
  },
  // ---------- Ruinenplanet ----------
  plasma: {
    hoehe: 1.7, lampen: [[0, 0, 3.4, '#ff8a9a']], quellen: [['dampf', -0.7, 1.0, -0.7, 0.6]],
    form(b) {
      b.kasten(0, -0.05, 0, 1.92, 0.18, 1.92, ['#b8a88f', 0.75, 0.05], { k: 0.05 }).kasten(0, 0.12, 0, 1.66, 0.1, 1.66, ['#cbbca2', 0.75, 0.05], { k: 0.03 });
      // Alte Technik: Bögen aus Stein, neu verkabelt
      for (let k = 0; k < 4; k++) { const a = (k * TAU) / 4 + TAU / 8, c = Math.cos(a), s = Math.sin(a); b.kasten(c * 0.92, 0.1, s * 0.92, 0.3, 0.7, 0.3, ['#c3b399', 0.7, 0.05], { ry: -a, k: 0.04 }).rohr([[c * 0.92, 0.78, s * 0.92], [c * 0.8, 1.24, s * 0.8], [c * 0.4, 1.5, s * 0.4]], 0.085, ['#a89a84', 0.7, 0.1]).kasten(c * 0.77, 0.34, s * 0.77, 0.03, 0.28, 0.1, tuerkis, { ry: -a, k: 0.01 }).zyl(c * 0.4, 1.36, s * 0.4, 0.07, 0.1, 0.16, 'gold'); }
      b.zyl(0, 0.22, 0, 0.44, 0.36, 0.14, 'dunkel').ring(0, 0.34, 0, 0.36, 0.03, 'gold').rohr([[0.4, 0.26, 0.1], [0.8, 0.24, 0.3], [0.86, 0.2, 0.86]], 0.05, 'rot').fertig();
      b.kugel(0, 0, 0, 0.29, ['#ff6a7e', 0.3, 0, 1.6]).fertig((m, t) => { const s = 1 + 0.06 * Math.sin(t * 6); return m.makeScale(s, 1 / s, s).setPosition(0, 0.86, 0); });
      for (let k = 0; k < 3; k++) b.ring(0, 0, 0, 0.38 + k * 0.05, 0.014, k === 1 ? tuerkis : ['#ffd0c8', 0.3, 0, 2.2]).fertig((m, t) => m.makeRotationX(t * (1.1 + k * 0.4) + k).multiply(S.makeRotationZ(t * 0.7 + k * 2)).setPosition(0, 0.86, 0));
    },
  },
  nanopumpe: pumpe(tuerkis),
  replikator: {
    hoehe: 1.6, lampen: [[0, 0, 3.2, TUERKIS], [0, 0.9, 1.6, WARM]], quellen: [],
    form(b) {
      sockel(b, 2);
      b.kasten(0, 0.08, 0, 1.76, 0.36, 1.76, 'hell', { k: 0.07 }).kasten(0, 0.16, 0, 1.79, 0.08, 1.79, 'gold', { k: 0.01 }).zyl(0, 0.44, 0, 0.62, 0.58, 0.06, 'dunkel').ring(0, 0.5, 0, 0.52, 0.022, tuerkis); fenster(b, 0, 0.3, 0.885, 1.2, 5);
      for (const [i, j] of E4) b.rohr([[i * 0.74, 0.42, j * 0.74], [i * 0.78, 1.0, j * 0.78], [i * 0.5, 1.42, j * 0.5]], 0.06, 'stahl').kugel(i * 0.48, 1.4, j * 0.48, 0.08, 'dunkel').zyl(i * 0.74, 0.4, j * 0.74, 0.14, 0.11, 0.14, 'rot');
      b.zyl(0, 1.42, 0, 0.4, 0.44, 0.08, 'hell').ring(0, 1.42, 0, 0.42, 0.024, tuerkis); for (const [i, j] of E4) b.stab([i * 0.48, 1.42, j * 0.48], [i * 0.28, 1.46, j * 0.28], 0.035, 'stahl');
      b.fertig();
      // Drei Barren, einer nach dem anderen
      for (let k = 0; k < 3; k++) b.kasten(0, 0, 0, 0.26, 0.11, 0.15, ['#dfe8ee', 0.15, 0.9, 0.12], { k: 0.02 }).fertig((m, t, g) => { const q = klemme((((g?.fortschritt ?? (t * 0.4) % 1)) * 3 - k) * 1.4); return q <= 0.02 || !arbeitet(g) ? false : m.makeRotationY((k * TAU) / 3 + t * 0.3).multiply(S.makeTranslation(0.26, 0.58 + Math.sin(t * 2 + k) * 0.02, 0)).multiply(new Matrix4().makeScale(q, q, q)); });
      b.ring(0, 0, 0, 0.48, 0.012, tuerkis).ring(0, 0.03, 0, 0.46, 0.006, tuerkis).fertig((m, t, g) => (arbeitet(g) ? m.makeTranslation(0, 0.94 + Math.sin(t * 2.6) * 0.38, 0) : false));
    },
  },
  nullpunkt: {
    hoehe: 2.7, lampen: [[0, 0, 5, TUERKIS], [1.1, 1.1, 2, WARM]], quellen: [],
    form(b) {
      sockel(b, 3, 0.1);
      b.zyl(0, 0.1, 0, 1.36, 1.28, 0.3, 'hell', { ecken: 8 }).zyl(0, 0.2, 0, 1.4, 1.4, 0.1, 'rot', { ecken: 8, k: 0.01 }).zyl(0, 0.4, 0, 0.86, 0.7, 0.16, 'dunkel').ring(0, 0.52, 0, 0.72, 0.035, tuerkis);
      for (let k = 0; k < 4; k++) { const a = (k * TAU) / 4 + TAU / 8, c = Math.cos(a), s = Math.sin(a); b.rohr([[c * 1.16, 0.38, s * 1.16], [c * 1.34, 1.2, s * 1.34], [c * 1.0, 2.1, s * 1.0], [c * 0.4, 2.42, s * 0.4]], 0.1, 'hell').rohr([[c * 1.08, 0.4, s * 1.08], [c * 1.25, 1.2, s * 1.25], [c * 0.94, 2.0, s * 0.94]], 0.03, tuerkis).kasten(c * 1.18, 0.36, s * 1.18, 0.34, 0.34, 0.4, 'stahlS', { ry: -a }); }
      b.zyl(0, 2.34, 0, 0.42, 0.34, 0.2, 'rot').zyl(0, 2.54, 0, 0.2, 0.16, 0.12, 'stahlS').ring(0, 2.34, 0, 0.36, 0.03, tuerkis);
      b.kasten(0, 0.38, 1.12, 0.7, 0.26, 0.24, 'hellS'); fenster(b, 0, 0.46, 1.245, 0.6, 4); gelaender(b, -0.9, -1.0, 0.9, -1.0, 0.4); b.fertig();
      // In der Mitte ein Stück Nichts, von Licht umgeben
      b.kugel(0, 0, 0, 0.36, ['#020104', 0.05, 0]).fertig((m, t) => { const s = 1 + 0.04 * Math.sin(t * 2.2); return m.makeScale(s, s, s).setPosition(0, 1.35, 0); });
      b.dreh(0, 0, 0, [[0.42, 0], [0.74, 0.012], [0.42, 0.02]], tuerkis).dreh(0, 0.004, 0, [[0.46, 0], [0.56, 0.02], [0.46, 0.03]], ['#ffffff', 0.3, 0, 2.6]).fertig((m, t) => m.makeRotationY(t * 1.5).multiply(S.makeRotationX(0.35 + Math.sin(t * 0.4) * 0.1)).setPosition(0, 1.35, 0));
      for (let k = 0; k < 2; k++) b.ring(0, 0, 0, 0.86 + k * 0.1, 0.03, 'gold').kugel(0.86 + k * 0.1, 0, 0, 0.06, tuerkis).kugel(-0.86 - k * 0.1, 0, 0, 0.06, tuerkis).fertig((m, t) => m.makeRotationX(t * (0.7 + k * 0.3) + k * 1.5).multiply(S.makeRotationY(t * 1.1)).setPosition(0, 1.35, 0));
    },
  },
  // ---------- Sterne ----------
  grossmast: {
    hoehe: 3.6, lampen: [[0, 0, 3.4, WARM]], quellen: [],
    form(b) {
      b.kasten(0, -0.05, 0, 0.9, 0.16, 0.9, 'beton').fachwerk(0.1, 2.7, 0.36, 0.09, 6, 0.032, 'stahl');
      for (const [y, l] of [[2.0, 0.62], [2.38, 0.5], [2.72, 0.36]]) {
        b.stab([-l, y, 0], [l, y, 0], 0.028, 'rot').stab([0, y, -l], [0, y, l], 0.028, 'rot');
        for (const [i, j] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) for (let k = 0; k < 4; k++) b.zyl(i * l, y - 0.06 - k * 0.05, j * l, 0.055 - k * 0.007, 0.042 - k * 0.007, 0.035, k % 2 ? 'hell' : 'rot', { k: 0 });
      }
      b.zyl(0, 2.8, 0, 0.1, 0.07, 0.12, 'dunkel').stab([0, 2.9, 0], [0, 3.5, 0], 0.016, 'stahl').kugel(0, 3.5, 0, 0.05, 'rotL').kasten(0.3, 0.1, 0.3, 0.26, 0.4, 0.22, 'hell', { k: 0.03 }).kasten(0.3, 0.3, 0.415, 0.14, 0.1, 0.02, 'lampe').fertig();
      b.kugel(0, 0, 0, 0.17, 'lampe').fertig((m) => m.makeTranslation(0, 3.02, 0));
      for (let k = 0; k < 2; k++) b.ring(0, 0, 0, 0.26, 0.014, 'glutH').fertig((m, t, g) => { if (!g?.arbeitet) return false; const q = (t * 0.5 + k / 2) % 1, s = 0.5 + q * 3; return m.makeScale(s, 1 - q, s).setPosition(0, 3.02 - q * 0.8, 0); });
    },
  },
  rohrfabrik: {
    hoehe: 1.9, lampen: [[0, 1.5, 3.4, WARM], [0, 0, 3.6, HEISS]], quellen: [['funken', 0.1, 0.9, 0.2, 1], ['rauch', -1.0, 1.9, -1.0, 1], ['dampf', -0.4, 1.8, -1.0, 0.9]],
    form(b) {
      sockel(b, 3, 0.1);
      b.kasten(0, 0.1, -0.74, 2.76, 0.9, 1.2, 'hell', { k: 0.08 }).kasten(0, 0.28, -0.74, 2.79, 0.12, 1.23, 'rot', { k: 0.01 });
      // Sägezahndach mit Oberlichtern
      for (let k = 0; k < 4; k++) { const x = -1.02 + k * 0.68; b.nimm(new Former(b.fein).zyl(0, -0.56, 0, 0.36, 0.36, 1.12, 'hellS', { ecken: 3, k: 0 }).fertig().teile[0].geo.rotateX(Math.PI / 2).rotateZ(-0.5), 'hellS', new Matrix4().makeTranslation(x, 1.06, -0.74)); }
      fenster(b, 0, 0.62, -0.13, 2.4, 9);
      for (const x of [-1.0, -0.4]) b.zyl(x, 0.9, -1.1, 0.15, 0.12, 0.98, 'stahlS').ring(x, 1.8, -1.1, 0.13, 0.025, 'rot');
      b.kasten(0, 0.1, 0.62, 2.7, 0.28, 1.2, 'dunkel', { k: 0.04 }).kasten(0, 0.38, 0.62, 2.5, 0.04, 0.9, 'stahlS');
      for (const x of [-0.95, 0.15, 1.1]) for (const s of [-1, 1]) b.stab([x, 0.38, 0.62 + s * 0.5], [x, 1.16, 0.62 + s * 0.5], 0.05, 'gold');
      for (const x of [-0.95, 0.15, 1.1]) b.kasten(x, 1.12, 0.62, 0.16, 0.14, 1.16, 'gold', { k: 0.02 }); gelaender(b, -1.3, 1.24, 1.3, 1.24, 0.38); b.fertig();
      b.nimm(new Former(b.fein).zyl(0, -1.2, 0, 0.2, 0.2, 2.4, 'stahl').ring(0, -1.0, 0, 0.21, 0.04, 'gold').ring(0, -0.3, 0, 0.21, 0.04, 'gold').ring(0, 0.4, 0, 0.21, 0.04, 'gold').ring(0, 1.06, 0, 0.21, 0.04, 'gold').fertig().teile[0].geo.rotateZ(Math.PI / 2), 'stahl').fertig((m, t) => m.makeRotationX(t * 2.4).setPosition(0, 0.68, 0.62));
      for (const [k, x] of [-0.95, 0.15, 1.1].entries()) { b.kasten(0, 0, 0, 0.28, 0.24, 0.3, 'rot', { k: 0.03 }).zyl(0, -0.12, 0, 0.03, 0.06, 0.13, 'blauH'); b.fertig((m, t) => m.makeTranslation(x + Math.sin(t * 1.3 + k * 2) * 0.24, 0.98, 0.62)); }
    },
  },
  schmiede: {
    hoehe: 2.5, lampen: [[0, 0.3, 4.6, HEISS], [0, 1.4, 2.4, WARM]], quellen: [['funken', 0, 0.9, 0.2, 1.3], ['rauch', 1.05, 2.4, -1.05, 1], ['rauch', -1.05, 2.4, -1.05, 1]],
    form(b) {
      sockel(b, 3, 0.1);
      b.zyl(0, 0.1, 0, 1.36, 1.3, 0.42, 'hell', { ecken: b.fein ? 36 : 12 }).ring(0, 0.26, 0, 1.35, 0.06, 'gold').zyl(0, 0.52, 0, 1.1, 1.1, 0.05, 'dunkel').ring(0, 0.58, 0, 0.98, 0.03, 'glut');
      for (let k = 0; k < (b.fein ? 16 : 8); k++) { const a = (k * TAU) / (b.fein ? 16 : 8); b.kasten(Math.cos(a) * 1.33, 0.34, Math.sin(a) * 1.33, 0.04, 0.1, 0.22, 'fenster', { ry: -a, k: 0.01 }); }
      for (const x of [-1.05, 1.05]) b.zyl(x, 0.1, -1.05, 0.26, 0.2, 2.2, 'stahlS').ring(x, 2.2, -1.05, 0.21, 0.04, 'rot').ring(x, 1.2, -1.05, 0.24, 0.03, 'gold');
      b.zyl(0, 0.56, 0, 0.4, 0.34, 0.18, 'stahlS').kasten(0, 0.74, 0, 0.62, 0.12, 0.36, 'stahl', { k: 0.03 });
      for (const s of [-1, 1]) b.kasten(s * 0.98, 0.52, 0.1, 0.24, 1.2, 0.34, 'hell', { k: 0.05 }).kasten(s * 0.98, 0.9, 0.1, 0.27, 0.1, 0.37, 'rot', { k: 0.01 });
      b.kasten(0, 1.62, 0.1, 2.24, 0.24, 0.4, 'rot', { k: 0.05 }).kasten(0, 1.86, 0.1, 0.7, 0.24, 0.5, 'hell', { k: 0.05 }).rohr([[1.05, 1.5, -0.84], [1.0, 1.4, -0.5], [0.98, 1.2, -0.1]], 0.07, 'kupfer').rohr([[-1.05, 1.5, -0.84], [-1.0, 1.4, -0.5], [-0.98, 1.2, -0.1]], 0.07, 'kupfer').fertig();
      // Hammer, Werkstück und Zahnkränze
      b.zyl(0, 0.4, 0, 0.1, 0.1, 0.8, 'stahl').kasten(0, 0, 0, 0.46, 0.4, 0.34, 'dunkel', { k: 0.05 }).kasten(0, 0.1, 0, 0.49, 0.08, 0.37, 'gold', { k: 0.01 }).fertig((m, t) => { const q = (t * 0.7) % 1; return m.makeTranslation(0, 0.98 + 0.42 * (q < 0.75 ? q / 0.75 : 1 - ((q - 0.75) / 0.25) ** 2), 0.05); });
      b.kasten(0, 0, 0, 0.32, 0.09, 0.2, 'glutH', { k: 0.02 }).fertig((m, t, g) => (arbeitet(g) ? m.makeRotationY(Math.floor(t * 0.7) * 1.57).setPosition(0, 0.86, 0.03) : false));
      b.zahnrad(0, 0, 0, 0.36, 0.1, 'gold', 13).fertig(drehe(-0.52, 0.58, 0.72, 1.1)); b.zahnrad(0, 0, 0, 0.3, 0.1, 'stahl', 11).fertig((m, t) => m.makeRotationY(-t * 1.1 * (13 / 11) + 0.13).setPosition(0.17, 0.58, 0.8));
    },
  },
  katapult: {
    hoehe: 3.4, lampen: [[0, 1.0, 3.6, BLITZ], [-1.1, -0.9, 2.2, WARM]], quellen: [['dampf', 0.9, 0.7, -0.9, 0.8]],
    form(b) {
      sockel(b, 3, 0.1);
      b.zyl(0, 0.1, 0, 1.3, 1.22, 0.24, 'hell', { ecken: b.fein ? 36 : 12 }).ring(0, 0.22, 0, 1.29, 0.05, 'rot').zyl(0, 0.34, 0, 1.0, 0.94, 0.08, 'dunkel').ring(0, 0.42, 0, 0.9, 0.03, 'blau');
      for (const [i, j] of [[-1, -1], [1, -1]] as const) b.zyl(i * 1.14, 0.1, j * 1.14, 0.24, 0.24, 0.7, 'gold').kuppel(i * 1.14, 0.8, j * 1.14, 0.24, 'hell', 0.6).rohr([[i * 1.14, 0.7, j * 0.9], [i * 0.9, 0.9, j * 0.7], [i * 0.5, 0.6, j * 0.4]], 0.05, 'gummi');
      b.kasten(-1.1, 0.1, 1.1, 0.5, 0.5, 0.5, 'hell', { k: 0.05 }).kasten(-1.1, 0.34, 1.36, 0.34, 0.14, 0.02, 'fenster').kasten(-1.1, 0.6, 1.1, 0.54, 0.05, 0.54, 'rot'); b.fertig();
      // Drehbare Lafette mit schrägem Lauf aus zwei Schienen und Spulen
      const lauf = new Matrix4().makeRotationZ(-0.62).setPosition(-0.72, 0.62, 0), s = new Former(b.fein);
      for (const z of [-0.2, 0.2]) s.kasten(0, 0, z, 0.16, 3.0, 0.1, 'hell', { k: 0.02 }).kasten(0.085, 0.05, z * 0.8, 0.02, 2.9, 0.03, 'blauH', { k: 0 });
      for (let k = 0; k < 7; k++) s.ring(0, 0.25 + k * 0.42, 0, 0.32 - k * 0.012, 0.05, k % 2 ? 'gold' : 'kupfer');
      s.kasten(0, -0.12, 0, 0.5, 0.3, 0.62, 'rot', { k: 0.05 }).ring(0, 2.98, 0, 0.27, 0.04, 'rot').fertig();
      b.zyl(0, 0, 0, 0.8, 0.74, 0.1, 'stahlS').nimm(s.teile[0].geo, 'hell', lauf);
      for (const z of [-0.46, 0.46]) b.stab([0.2, 0.1, z], [-0.1, 1.34, z * 0.7], 0.07, 'stahl').stab([0.55, 0.1, z], [0.3, 1.86, z * 0.7], 0.06, 'stahl').kasten(-0.62, 0.08, z, 0.42, 0.6, 0.14, 'hell', { k: 0.03 }); b.fertig((m, t) => m.makeRotationY(t * 0.05).setPosition(0, 0.42, 0));
      // Das Geschoss wandert durch den Lauf
      const weg = new Matrix4();
      b.kugel(0, 0, 0, 0.13, strom).fertig((m, t, g) => { if (!arbeitet(g)) return false; const q = klemme(g?.fortschritt ?? (t * 0.3) % 1); return m.makeRotationY(t * 0.05).setPosition(0, 0.42, 0).multiply(weg.copy(lauf)).multiply(S.makeTranslation(0, 0.1 + q ** 3 * 2.8, 0)); });
    },
  },
  empfaenger: {
    hoehe: 2.4, lampen: [[0, 0, 3.6, '#ffe08a']], quellen: [],
    form(b) {
      sockel(b, 2);
      b.zyl(0, 0.08, 0, 0.6, 0.5, 0.26, 'hell').ring(0, 0.2, 0, 0.59, 0.035, 'rot').zyl(0, 0.34, 0, 0.2, 0.15, 0.6, 'stahlS').ring(0, 0.6, 0, 0.17, 0.02, 'gold');
      for (const [i, j] of E4) b.zyl(i * 0.76, 0.08, j * 0.76, 0.13, 0.13, 0.4, 'gold').kugel(i * 0.76, 0.52, j * 0.76, 0.05, 'lampe'); b.fertig();
      const s = new Former(b.fein).dreh(0, 0, 0, [[0.05, 0], [0.42, 0.07], [0.7, 0.2], [0.92, 0.4], [0.94, 0.4], [0.72, 0.17], [0.42, 0.03], [0, -0.05]], 'hell', { rund: true }).dreh(0, 0.012, 0, [[0.9, 0.39], [0.68, 0.2], [0.4, 0.07], [0, 0.005]], ['#ffcf6a', 0.12, 0.9, 0.18], { rund: true }).ring(0, 0.4, 0, 0.93, 0.025, 'rot');
      for (let k = 0; k < 3; k++) { const a = (k * TAU) / 3; s.stab([Math.cos(a) * 0.7, 0.2, Math.sin(a) * 0.7], [0, 0.86, 0], 0.02, 'stahl'); }
      s.zyl(0, 0.8, 0, 0.09, 0.06, 0.12, 'gold').kugel(0, 0.8, 0, 0.075, 'glutH').fertig();
      b.nimm(s.teile[0].geo, 'hell').fertig((m, t) => m.makeRotationY(t * 0.12).multiply(S.makeRotationX(0.45)).setPosition(0, 0.98, 0));
      b.dreh(0, 0, 0, [[0.05, 0.78], [0.012, 6]], ['#ffe9a8', 0.4, 0, 1.6], { ecken: 8 }).fertig((m, t, g) => (arbeitet(g) ? m.makeRotationY(t * 0.12).multiply(S.makeRotationX(0.45)).setPosition(0, 0.98, 0) : false));
    },
  },
  antimaterie: {
    hoehe: 2.4, lampen: [[0, 0, 5.4, '#ff7ad8'], [0, 1.5, 2, WARM]], quellen: [['dampf', 1.15, 1.3, -1.15, 1], ['dampf', -1.15, 1.3, -1.15, 1]],
    form(b) {
      sockel(b, 3, 0.1);
      b.dreh(0, 0.1, 0, [[1.38, 0], [1.38, 0.16], [1.28, 0.24], [1.28, 0.5], [1.1, 0.62], [0.72, 0.62], [0.64, 0.5], [0, 0.44]], 'hell').ring(0, 0.34, 0, 1.29, 0.06, 'rot').ring(0, 0.86, 0, 1.0, 0.16, 'stahlS').ring(0, 0.86, 0, 1.0, 0.164, 'gold', { bogen: 0.5 });
      for (let k = 0; k < 12; k++) { const a = (k * TAU) / 12; b.kasten(Math.cos(a), 0.64, Math.sin(a), 0.4, 0.44, 0.16, k % 3 ? 'dunkel' : 'rot', { ry: -a, k: 0.03 }); }
      for (const [i, j] of E4) b.zyl(i * 1.18, 0.1, j * 1.18, 0.22, 0.2, 1.0, 'stahl').kuppel(i * 1.18, 1.1, j * 1.18, 0.2, 'rot', 0.7).rohr([[i * 1.18, 0.9, j * 1.18], [i * 0.9, 1.3, j * 0.9], [i * 0.5, 1.5, j * 0.5]], 0.05, 'kupfer');
      b.dreh(0, 1.6, 0, [[0.52, 0], [0.62, 0.1], [0.5, 0.3], [0.2, 0.42], [0, 0.44]], 'hell').ring(0, 1.7, 0, 0.6, 0.035, 'rot').zyl(0, 2.04, 0, 0.12, 0.08, 0.26, 'stahlS').kugel(0, 2.34, 0, 0.05, 'rotL').zyl(0, 0.54, 0, 0.34, 0.26, 0.16, 'dunkel'); fenster(b, 0, 0.22, 1.4, 0.8, 5); b.fertig();
      b.kugel(0, 0, 0, 0.24, ['#ff8ae0', 0.2, 0, 2.2]).kugel(0, 0, 0, 0.17, ['#fff0fb', 0.2, 0, 3.4]).fertig((m, t) => { const s = 1 + 0.09 * Math.sin(t * 7); return m.makeScale(s, s, s).setPosition(0, 1.15, 0); });
      b.stab([0, 0.7, 0], [0, 1.62, 0], 0.03, ['#ff8ae0', 0.3, 0, 2.6]).fertig((m, t, g) => (arbeitet(g) && flimmer(t * 0.5) ? m.identity() : false));
      for (let k = 0; k < 6; k++) b.kugel(0, 0, 0, 0.055, k % 2 ? ['#ff8ae0', 0.2, 0, 3] : strom).fertig(umlauf((k * TAU) / 6, 1.0, 1.06 + (k % 2) * 0.02, k % 2 ? 4.2 : -3.4));
    },
  },
};
