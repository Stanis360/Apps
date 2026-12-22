import { Matrix4 } from 'three';
import type { PlanetId } from '../daten';
import { Former } from './former';
import type { Gelenk, LackName, Teil } from './former';

/** Lampe am Boden: x, z, Reichweite, Farbe. */
export type Lampe = [number, number, number, string];
/** Quelle für Rauch, Dampf oder Funken: Art, x, y, z, Größe. */
export type Quelle = ['rauch' | 'dampf' | 'funken' | 'staub' | 'glut', number, number, number, number];
export interface Modell { hoehe: number; lampen: Lampe[]; quellen: Quelle[]; fein: Teil[]; grob: Teil[] }
export type Bau = { hoehe: number; lampen?: Lampe[]; quellen?: Quelle[]; form: (b: Former, p: PlanetId) => void };

export const TAU = Math.PI * 2, klemme = (n: number, a = 0, b = 1) => Math.min(b, Math.max(a, n));
export const WARM = '#ffb45e', HEISS = '#ff6a24', KALT = '#7fd8ff';
export const E4 = [[-1, -1], [1, -1], [1, 1], [-1, 1]] as const;
export const S = new Matrix4();
/** Dreht um die Hochachse am Ort (x, y, z). */
export const drehe = (x: number, y: number, z: number, tempo: number): Gelenk => (m, t) => m.makeRotationY(t * tempo).setPosition(x, y, z);
export const sockel = (b: Former, s: number, h = 0.08) => {
  const w = s - 0.08;
  b.kasten(0, -0.05, 0, w, h + 0.05, w, 'dunkel', { k: 0.03 });
  if (b.fein) for (const [i, j] of E4) b.zyl(i * (w / 2 - 0.09), h, j * (w / 2 - 0.09), 0.03, 0.03, 0.025, 'stahlS', { ecken: 6 });
  // Warnstreifen an zwei Kanten
  if (b.fein && s > 1) for (let i = 0; i < 9; i++) { const q = (i - 4) * 0.075; b.kasten(q, h - 0.012, w / 2 - 0.035, 0.074, 0.016, 0.05, i % 2 ? 'gold' : 'tief', { k: 0 }).kasten(w / 2 - 0.035, h - 0.012, q, 0.05, 0.016, 0.074, i % 2 ? 'gold' : 'tief', { k: 0 }); }
};
// ---------- Kleinkram, der Gebäude bewohnt aussehen lässt ----------
/** Lüftung mit Gitter, Oberkante der Fläche bei y. */
export const klima = (b: Former, x: number, y: number, z: number, g = 0.24) => { b.kasten(x, y, z, g, g * 0.55, g * 0.8, 'hellS', { k: 0.015 }).zyl(x, y + g * 0.55, z, g * 0.32, g * 0.32, 0.014, 'dunkel', { k: 0 }).ring(x, y + g * 0.56, z, g * 0.32, 0.01, 'stahl'); for (let k = 0; k < 4; k++) b.kasten(x, y + g * 0.565, z, g * 0.56, 0.006, 0.02, 'stahlS', { ry: (k * Math.PI) / 4, k: 0 }).kasten(x + g / 2, y + g * 0.1 + k * g * 0.1, z, 0.012, g * 0.045, g * 0.6, 'dunkel', { k: 0 }); };
export const antenne = (b: Former, x: number, y: number, z: number, h = 0.5) => { b.stab([x, y, z], [x, y + h, z], 0.012, 'stahl', 0.006, 5).kugel(x, y + h, z, 0.02, 'rotL'); for (let k = 0; k < 3; k++) b.stab([x - 0.07 + k * 0.015, y + h * (0.5 + k * 0.16), z], [x + 0.07 - k * 0.015, y + h * (0.5 + k * 0.16), z], 0.006, 'stahl', 0.006, 4); };
/** Leiter an einer Wand. quer: läuft entlang x, sonst entlang z. */
export const leiter = (b: Former, x: number, z: number, y0: number, y1: number, quer = true) => { const o = 0.055, p = (s: number, y: number) => (quer ? [x + s * o, y, z] : [x, y, z + s * o]); for (const s of [-1, 1]) b.stab(p(s, y0), p(s, y1), 0.009, 'gold', 0.009, 4); for (let y = y0 + 0.05; y < y1; y += 0.075) b.stab(p(-1, y), p(1, y), 0.007, 'gold', 0.007, 4); };
export const kiste = (b: Former, x: number, y: number, z: number, g = 0.16, f: LackName = 'holzS', ry = 0.2) => { b.kasten(x, y, z, g, g * 0.8, g, f, { ry, k: 0.01 }).kasten(x, y + g * 0.3, z, g * 1.03, g * 0.12, g * 1.03, 'dunkel', { ry, k: 0 }); };
export const fass = (b: Former, x: number, y: number, z: number, f: LackName = 'rot') => { b.zyl(x, y, z, 0.075, 0.075, 0.2, f, { ecken: 14, k: 0.01 }).ring(x, y + 0.06, z, 0.076, 0.007, 'stahlS').ring(x, y + 0.14, z, 0.076, 0.007, 'stahlS'); };
/** Schaltschrank mit Lämpchen. */
export const schrank = (b: Former, x: number, y: number, z: number, ry = 0) => { const c = Math.cos(ry), s = Math.sin(ry), v = (a: number, d: number) => [x + a * c + d * s, z - a * s + d * c] as const; b.kasten(x, y, z, 0.24, 0.34, 0.12, 'stahlS', { ry, k: 0.012 }); const [ax, az] = v(0, 0.062); b.kasten(ax, y + 0.2, az, 0.16, 0.09, 0.01, 'tief', { ry, k: 0 }); for (let k = 0; k < 3; k++) { const [lx, lz] = v(-0.05 + k * 0.05, 0.07); b.kasten(lx, y + 0.235, lz, 0.025, 0.02, 0.008, (['gruenL', 'glutH', 'blau'] as const)[k], { ry, k: 0 }); } };
/** Fensterband, das nachts leuchtet. */
export const fenster = (b: Former, x: number, y: number, z: number, br: number, n: number, f: LackName = 'fenster') => {
  for (let i = 0; i < n; i++) b.kasten(x + (i - (n - 1) / 2) * (br / n), y, z, (br / n) * 0.68, 0.1, 0.03, f, { k: 0.008 });
};
export const gelaender = (b: Former, x0: number, z0: number, x1: number, z1: number, y: number) => {
  if (!b.fein) return;
  const n = Math.max(1, Math.round(Math.hypot(x1 - x0, z1 - z0) / 0.28));
  for (let i = 0; i <= n; i++) b.stab([x0 + ((x1 - x0) * i) / n, y, z0 + ((z1 - z0) * i) / n], [x0 + ((x1 - x0) * i) / n, y + 0.16, z0 + ((z1 - z0) * i) / n], 0.009, 'gold', 0.009, 5);
  b.stab([x0, y + 0.16, z0], [x1, y + 0.16, z1], 0.012, 'gold', 0.012, 5);
};
export const schlot = (b: Former, x: number, y: number, z: number, r: number, h: number) => b.zyl(x, y, z, r * 1.25, r, h, 'stahlS').ring(x, y + h * 0.94, z, r * 1.05, r * 0.16, 'rot').zyl(x, y + h - 0.004, z, r * 0.7, r * 0.7, 0.012, 'loch', { k: 0 });

export const pumpe = (stoffe: LackName | readonly [string, number, number, number?, number?]): Bau => ({
  hoehe: 0.9, lampen: [[0, 0.3, 1.6, WARM]], quellen: [['dampf', 0.3, 0.7, 0, 0.5]],
  form(b) {
    for (const [i, j] of E4) b.stab([i * 0.36, -0.9, j * 0.36], [i * 0.36, 0.12, j * 0.36], 0.045, 'stahlS');
    b.kasten(0, 0.06, 0, 0.92, 0.09, 0.92, 'dunkel').zyl(-0.12, 0.15, 0, 0.26, 0.24, 0.42, 'hell').ring(-0.12, 0.24, 0, 0.26, 0.03, 'rot').ring(-0.12, 0.5, 0, 0.245, 0.02, 'gold').kuppel(-0.12, 0.56, 0, 0.23, 'hell', 0.5);
    b.rohr([[0.05, 0.42, 0.1], [0.3, 0.42, 0.12], [0.34, 0.3, 0.12], [0.34, -0.7, 0.12]], 0.065, 'rot').rohr([[-0.12, 0.3, 0.22], [-0.12, 0.26, 0.4], [0.2, 0.24, 0.42]], 0.045, 'stahl');
    b.zyl(0.3, 0.15, -0.26, 0.13, 0.13, 0.34, stoffe).zyl(0.3, 0.49, -0.26, 0.14, 0.12, 0.05, 'stahl').kasten(-0.12, 0.3, 0.255, 0.16, 0.1, 0.03, 'lampe');
    gelaender(b, -0.42, -0.42, 0.42, -0.42, 0.15);
    b.fertig();
    b.zyl(0, 0, 0, 0.07, 0.07, 0.1, 'stahl');
    for (let k = 0; k < 4; k++) b.kasten(Math.cos((k * TAU) / 4) * 0.13, 0.05, Math.sin((k * TAU) / 4) * 0.13, 0.2, 0.025, 0.07, 'gold', { ry: (-k * TAU) / 4, rx: 0.3 });
    b.fertig(drehe(-0.12, 0.68, 0, 5));
  },
});

export const reaktor = (glanz: LackName, mitte: LackName, licht: string, heiss: boolean): Bau => ({
  hoehe: 1.5, lampen: [[0, 0, 4.2, licht], [0, 0.9, 2, WARM]], quellen: [[heiss ? 'rauch' : 'dampf', 0.72, 1.05, -0.72, 0.8]],
  form(b) {
    sockel(b, 2);
    b.dreh(0, 0.08, 0, [[0.86, 0], [0.86, 0.12], [0.78, 0.18], [0.78, 0.5], [0.7, 0.6], [0.5, 0.62], [0.44, 0.54], [0, 0.5]], 'hell');
    b.ring(0, 0.34, 0, 0.79, 0.05, 'rot').ring(0, 0.72, 0, 0.6, 0.11, 'stahlS');
    for (let k = 0; k < 8; k++) { const a = (k * TAU) / 8 + 0.2; b.kasten(Math.cos(a) * 0.6, 0.56, Math.sin(a) * 0.6, 0.1, 0.32, 0.3, 'dunkel', { ry: -a }).stab([Math.cos(a) * 0.86, 0.16, Math.sin(a) * 0.86], [Math.cos(a) * 0.74, 0.62, Math.sin(a) * 0.74], 0.035, 'gold'); }
    for (const [i, j] of [[-1, -1], [1, -1]] as const) b.zyl(i * 0.74, 0.08, j * 0.74, 0.17, 0.17, 0.8, 'stahl').kuppel(i * 0.74, 0.88, j * 0.74, 0.17, 'rot', 0.7).rohr([[i * 0.74, 0.5, j * 0.74], [i * 0.66, 0.66, j * 0.5], [i * 0.5, 0.7, j * 0.3]], 0.04, 'stahl');
    b.kasten(0, 0.08, 0.86, 0.7, 0.34, 0.2, 'hellS'); fenster(b, 0, 0.24, 0.965, 0.6, 4);
    b.fertig();
    b.kugel(0, 0, 0, 0.23, mitte).fertig((m, t) => { const s = 1 + 0.07 * Math.sin(t * 5); m.makeScale(s, s, s).setPosition(0, 0.86, 0); });
    for (let k = 0; k < 3; k++) b.nimm(new Former(b.fein).ring(0, 0, 0, 0.42, 0.028, glanz, { bogen: 1.5 }).fertig().teile[0].geo.rotateY((k * TAU) / 3), glanz);
    b.fertig((m, t) => m.makeRotationY(t * 3).multiply(S.makeRotationX(0.25)).setPosition(0, 0.86, 0));
    b.ring(0, 0, 0, 0.33, 0.02, mitte).fertig((m, t) => m.makeRotationZ(t * 2.1).multiply(S.makeRotationX(t * 1.3)).setPosition(0, 0.86, 0));
  },
});
