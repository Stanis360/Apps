import type { BufferGeometry } from 'three';
import { PLANETEN, TEIL_IDS } from '../daten';
import type { PlanetId, Rohstoff, Ware } from '../daten';
import { Former } from './former';

const TAU = Math.PI * 2;
const bau = (fein: boolean, f: (b: Former) => void): BufferGeometry => { const b = new Former(fein); f(b); return b.fertig().teile[0].geo; };

/** Welche Vorkommen als Kristalle wachsen; die anderen liegen als Brocken da. */
const KRISTALL: Record<PlanetId, Rohstoff[]> = { eis: ['roh', 'eigen'], lava: [], wueste: ['erz'], salz: ['erz', 'roh', 'eigen'] };
export const istKristall = (p: PlanetId, r: Rohstoff): boolean => KRISTALL[p].includes(r);

/** Eine Ware auf dem Band, Unterkante bei 0. */
export function warenform(w: Ware, p: PlanetId, fein: boolean): BufferGeometry {
  const d = PLANETEN[p];
  return bau(fein, (b) => {
    if (w === 'erz' || w === 'roh' || w === 'eis') {
      const r: Rohstoff = w === 'eis' ? 'eigen' : w, [c, hell] = d.farben[r];
      if (istKristall(p, r)) { b.kristall([0, 0, 0], [0.03, 0.27, 0], 0.075, [hell, 0.15, 0.1, 0.12]).kristall([0.05, 0, 0.02], [0.16, 0.17, 0.05], 0.055, [c, 0.15, 0.1, 0.12]).kristall([-0.05, 0, -0.02], [-0.14, 0.19, -0.07], 0.055, [c, 0.15, 0.1, 0.12]).kristall([0, 0, 0.05], [-0.04, 0.13, 0.15], 0.045, [hell, 0.15, 0.1, 0.12]); }
      else b.stein(0, 0.1, 0, 0.135, [c, 0.6, 0.25], 3).stein(0.09, 0.07, 0.07, 0.08, [hell, 0.35, 0.6], 5).stein(-0.08, 0.06, -0.07, 0.075, [d.farben[r][2], 0.7, 0.2], 7);
    } else if (w === 'barren') b.dreh(0, 0, 0, [[0.21, 0], [0.15, 0.13], [0, 0.13]], [d.barrenFarbe, 0.22, 0.9], { ecken: 4, start: TAU / 8, m: undefined }).kasten(0, 0.125, 0, 0.12, 0.012, 0.05, [d.barrenFarbe, 0.4, 0.8], { k: 0 });
    else if (w === 'stoff') {
      const c = [d.stoffFarbe, p === 'wueste' ? 0.25 : 0.35, p === 'wueste' ? 0.9 : 0.05] as const;
      b.zyl(0, 0.03, 0, 0.15, 0.15, 0.16, c).zyl(0, 0, 0, 0.18, 0.18, 0.03, 'dunkel').zyl(0, 0.19, 0, 0.18, 0.18, 0.03, 'dunkel').zyl(0, 0.2, 0, 0.05, 0.05, 0.03, 'stahl');
      for (let k = 0; k < (fein ? 4 : 0); k++) b.ring(0, 0.055 + k * 0.035, 0, 0.15, 0.012, c);
    } else if (w === 'rohr') b.stab([-0.2, 0.1, 0], [0.2, 0.1, 0], 0.085, 'stahl').stab([-0.21, 0.1, 0], [-0.13, 0.1, 0], 0.1, 'gold').stab([0.13, 0.1, 0], [0.21, 0.1, 0], 0.1, 'gold').stab([-0.215, 0.1, 0], [0.215, 0.1, 0], 0.05, 'loch');
    else if (w === 'zahnrad') b.zahnrad(0, 0, 0, 0.13, 0.07, 'stahl', 9);
    else if (w === 'spule') { b.zyl(0, 0, 0, 0.15, 0.15, 0.03, 'dunkel').zyl(0, 0.2, 0, 0.15, 0.15, 0.03, 'dunkel').zyl(0, 0.03, 0, 0.1, 0.1, 0.17, 'kupfer'); for (let k = 0; k < (fein ? 5 : 0); k++) b.ring(0, 0.05 + k * 0.033, 0, 0.105, 0.016, 'kupfer'); }
    else if (w === 'motor') { b.stab([-0.14, 0.11, 0], [0.1, 0.11, 0], 0.105, 'rot').stab([0.1, 0.11, 0], [0.2, 0.11, 0], 0.03, 'stahl').kasten(-0.02, 0, 0, 0.2, 0.04, 0.2, 'dunkel'); for (let k = 0; k < (fein ? 4 : 0); k++) b.nimm(new Former(true).ring(0, 0, 0, 0.108, 0.01, 'rotS', { rz: Math.PI / 2 }).fertig().teile[0].geo.translate(-0.1 + k * 0.05, 0.11, 0), 'rotS'); }
    else if (w === 'krone') { b.zyl(0, 0.17, 0, 0.09, 0.09, 0.09, 'stahlS').dreh(0, 0, 0, [[0, 0], [0.16, 0.13], [0.14, 0.18], [0, 0.18]], 'stahl', { ecken: 6 }); for (let k = 0; k < 6; k++) b.kugel(Math.cos((k * TAU) / 6) * 0.13, 0.12, Math.sin((k * TAU) / 6) * 0.13, 0.028, 'gold'); }
    else if (w === 'turbine') { b.ring(0, 0.07, 0, 0.16, 0.025, 'dunkel').kugel(0, 0.08, 0, 0.05, 'rot'); for (let k = 0; k < 8; k++) b.kasten(Math.cos((k * TAU) / 8) * 0.09, 0.06, Math.sin((k * TAU) / 8) * 0.09, 0.12, 0.015, 0.06, 'hell', { ry: (-k * TAU) / 8, rx: 0.5, k: 0 }); }
    else if (w === 'steuer') { b.kasten(0, 0.02, 0, 0.27, 0.05, 0.27, 'gruen').kasten(0, 0.07, 0, 0.14, 0.03, 0.14, 'dunkel').kasten(0.03, 0.1, 0.03, 0.03, 0.01, 0.03, 'gruenL', { k: 0 }); for (let k = 0; k < 4; k++) for (const s of [-1, 1]) b.kasten(-0.09 + k * 0.06, 0.02, s * 0.15, 0.025, 0.02, 0.04, 'gold', { k: 0 }).kasten(s * 0.15, 0.02, -0.09 + k * 0.06, 0.04, 0.02, 0.025, 'gold', { k: 0 }); }
    else if (w === 'kern') b.kasten(0, 0, 0, 0.32, 0.14, 0.18, ['#ff8a34', 0.3, 0.6, 0.9], { k: 0.03 }).kasten(0, 0.13, 0, 0.22, 0.02, 0.08, 'glutH', { k: 0 });
    else if (w === 'formfeder') { b.zyl(0, 0, 0, 0.13, 0.13, 0.025, 'rot').zyl(0, 0.22, 0, 0.13, 0.13, 0.025, 'rot').rohr(Array.from({ length: 21 }, (_, i) => [Math.cos(i * 0.31 * 4) * 0.09, 0.03 + i * 0.0095, Math.sin(i * 0.31 * 4) * 0.09]), 0.017, 'stahl'); }
    else if (w === 'kernrechner') b.kasten(0, 0, 0, 0.27, 0.08, 0.27, 'dunkel').kasten(0, 0.08, 0, 0.18, 0.03, 0.18, 'gold').zyl(0, 0.1, 0, 0.06, 0.06, 0.025, 'glutH', { k: 0 });
    else b.zyl(0, 0, 0, 0.12, 0.12, 0.23, 'hell').zyl(0, 0.05, 0, 0.123, 0.123, 0.05, 'rot').zyl(0, 0.23, 0, 0.05, 0.05, 0.035, 'gold').ring(0, 0.18, 0, 0.12, 0.012, 'gruenL');
  });
}
export const WAREN: Ware[] = ['erz', 'roh', 'eis', 'barren', 'stoff', 'rohr', ...TEIL_IDS];

const WEISS = ['#ffffff', 0.75, 0.1] as const, KLAR = ['#ffffff', 0.18, 0.05, 0.1] as const;
/** Brocken und Kristalle auf Vorkommen. Die Farbe kommt je Stück dazu. */
export const erzform = (kristall: boolean): BufferGeometry => bau(false, (b) => {
  if (kristall) for (let k = 0; k < 4; k++) { const a = k * 1.9 + 0.4, h = 0.34 - k * 0.05; b.kristall([Math.cos(a) * 0.06 * k, -0.05, Math.sin(a) * 0.06 * k], [Math.cos(a) * (0.05 + 0.07 * k), h, Math.sin(a) * (0.05 + 0.07 * k)], 0.085 - k * 0.012, KLAR); }
  else b.stein(0, 0.06, 0, 0.17, WEISS, 4, 0.8, 0.25, 1).stein(0.17, 0.03, 0.08, 0.09, WEISS, 9).stein(-0.1, 0.02, 0.15, 0.07, WEISS, 13);
});

/** Zierde der Landschaft: je Planet drei Formen, ungefähr 1 hoch. Die zweite Zahl sagt, wie häufig sie ist. */
export const ZIERDE: Record<PlanetId, [(b: Former) => void, number][]> = {
  eis: [
    [(b) => { for (let k = 0; k < 5; k++) { const a = k * 1.4; b.kristall([Math.cos(a) * 0.12 * k, -0.1, Math.sin(a) * 0.12 * k], [Math.cos(a) * 0.2 * k, 1.05 - k * 0.17, Math.sin(a) * 0.2 * k], 0.17 - k * 0.02, [k % 2 ? '#9fd6ec' : '#d3f0fa', 0.08, 0.1, 0.1]); } }, 3],
    [(b) => { b.stein(0, 0.2, 0, 0.42, ['#8797a6', 0.8, 0], 2, 0.75, 0.22, b.fein ? 2 : 1).stein(0, 0.36, 0, 0.36, ['#f4fafd', 0.9, 0], 2, 0.5, 0.12, b.fein ? 2 : 1).stein(0.4, 0.08, 0.16, 0.17, ['#7b8b9a', 0.8, 0], 5); }, 3],
    [(b) => { for (let k = 0; k < 4; k++) b.stein(-0.3 + k * 0.22, 0.02, Math.sin(k * 2) * 0.12, 0.2 - (k % 2) * 0.05, ['#eaf5fa', 0.9, 0], k + 3, 0.55, 0.12, 1); }, 4],
  ],
  lava: [
    [(b) => { for (let k = 0; k < 9; k++) { const x = ((k % 3) - 1) * 0.24 + (Math.floor(k / 3) % 2) * 0.12, z = (Math.floor(k / 3) - 1) * 0.21; b.dreh(x, -0.1, z, [[0.135, 0], [0.135, 0.35 + ((k * 7) % 5) * 0.17], [0, 0.35 + ((k * 7) % 5) * 0.17]], [k % 2 ? '#4d3d43' : '#5d4b51', 0.75, 0.1], { ecken: 6 }); } }, 3],
    [(b) => { b.dreh(0, -0.05, 0, [[0.5, 0], [0.34, 0.22], [0.2, 0.5], [0.15, 0.56], [0.1, 0.5], [0, 0.46]], ['#3c2d33', 0.9, 0], { ecken: 9 }).zyl(0, 0.44, 0, 0.1, 0.1, 0.03, 'glutH', { k: 0 }); for (let k = 0; k < 3; k++) b.stab([Math.cos(k * 2.1) * 0.13, 0.5, Math.sin(k * 2.1) * 0.13], [Math.cos(k * 2.1) * 0.38, 0.14, Math.sin(k * 2.1) * 0.38], 0.02, 'glut'); }, 1.4],
    [(b) => { b.stein(0, 0.14, 0, 0.36, ['#4a3a40', 0.85, 0.05], 8, 0.8, 0.3, 1).stein(0.36, 0.06, 0.1, 0.17, ['#392a30', 0.85, 0.05], 6).stein(-0.28, 0.05, 0.24, 0.14, ['#5c484e', 0.85, 0.05], 4); }, 4],
  ],
  wueste: [
    [(b) => { let y = -0.05; for (let k = 0; k < 6; k++) { const r = 0.32 - k * 0.03 + Math.sin(k * 2.4) * 0.05; b.dreh(Math.sin(k) * 0.03, y, Math.cos(k * 2) * 0.03, [[r * 0.92, 0], [r, 0.09], [r * 0.9, 0.2], [0, 0.2]], [k % 2 ? '#b86f42' : '#d79a62', 0.85, 0], { ecken: 9 }); y += 0.19; } b.stein(0.03, y + 0.1, 0, 0.28, ['#c4804f', 0.85, 0], 3, 0.6, 0.2, 1); }, 2],
    [(b) => { b.stein(0, 0.1, 0, 0.34, ['#a4623a', 0.85, 0], 11, 0.7, 0.3, 1).stein(0.34, 0.05, -0.12, 0.18, ['#c98a57', 0.85, 0], 7).stein(-0.24, 0.03, 0.26, 0.12, ['#8f5434', 0.85, 0], 9); }, 4],
    [(b) => { for (let k = 0; k < 8; k++) b.stab([-0.26, 0.5 - k * 0.055, 0.28 - k * 0.08], [-0.3 + Math.sin((k / 7) * 3.1) * 0.12, 0, 0.5 - k * 0.14], 0.022, ['#efe2c8', 0.7, 0], 0.01).stab([-0.26, 0.5 - k * 0.055, 0.28 - k * 0.08], [0.1 + Math.sin((k / 7) * 3.1) * 0.12, 0, 0.42 - k * 0.12], 0.022, ['#efe2c8', 0.7, 0], 0.01); b.stab([-0.26, 0.54, 0.4], [-0.26, 0.06, -0.4], 0.03, ['#e2d2b4', 0.7, 0]); }, 0.6],
  ],
  salz: [
    [(b) => { for (let k = 0; k < 4; k++) { const x = (k - 1.5) * 0.22, h = 0.4 + ((k * 5) % 4) * 0.2; b.dreh(x, -0.05, Math.sin(k * 3) * 0.16, [[0.17, 0], [0.11, h * 0.3], [0.13, h * 0.5], [0.075, h * 0.8], [0.02, h], [0, h]], ['#fbf1ee', 0.6, 0], { rund: true, ecken: 9 }); } }, 3],
    [(b) => { for (let k = 0; k < 6; k++) { const a = k * 1.05; b.kristall([Math.cos(a) * 0.08, -0.05, Math.sin(a) * 0.08], [Math.cos(a) * 0.42, 0.55 - (k % 3) * 0.13, Math.sin(a) * 0.42], 0.09, [k % 2 ? '#f3a9bd' : '#fbdbe2', 0.1, 0.1, 0.12]); } }, 2],
    [(b) => { for (let k = 0; k < 5; k++) b.kasten(Math.sin(k * 4) * 0.24, 0, Math.cos(k * 3) * 0.24, 0.18 + (k % 2) * 0.1, 0.12 + (k % 3) * 0.1, 0.18, ['#fdf6f3', 0.45, 0], { ry: k, k: 0.01 }); }, 4],
  ],
};

/** Zerbrochenes Schiff einer früheren Expedition auf 2 x 2 Feldern. */
export const wrackform = (fein: boolean): BufferGeometry => bau(fein, (b) => {
  const rost = ['#9a5a3a', 0.85, 0.3] as const, grau = ['#a49a94', 0.6, 0.5] as const;
  b.stab([-0.75, 0.2, -0.3], [0.3, 0.42, 0.1], 0.36, grau, 0.34, fein ? 14 : 7).stab([0.2, 0.4, 0.06], [0.42, 0.44, 0.15], 0.345, rost, 0.33, fein ? 14 : 7).stab([0.36, 0.43, 0.12], [0.43, 0.445, 0.155], 0.3, 'loch', 0.3, fein ? 14 : 7);
  b.stab([-0.72, 0.2, -0.3], [-0.95, 0.14, -0.4], 0.36, 'rotS', 0.12, fein ? 14 : 7).kasten(-0.2, 0.52, -0.3, 0.5, 0.04, 0.5, rost, { ry: 0.3, rz: 0.4, rx: 0.5 }).kasten(-0.1, 0.02, 0.6, 0.7, 0.05, 0.34, 'rotS', { ry: 0.5, rz: 0.15 }).kasten(0.62, 0.0, -0.4, 0.4, 0.05, 0.44, grau, { ry: 1, rx: 0.25 });
  for (let k = 0; k < 4; k++) b.ring(-0.5 + k * 0.24, 0.26 + k * 0.05, -0.2 + k * 0.095, 0.36, 0.018, 'stahlS', { rz: Math.PI / 2 - 0.2 });
  b.kasten(0.6, -0.02, 0.4, 0.26, 0.24, 0.26, 'gold', { ry: 0.4, rz: 0.1 }).kasten(0.72, 0, 0.1, 0.18, 0.18, 0.18, 'hell', { ry: 1.1 }).stab([0.3, 0.7, 0], [0.42, 1.25, -0.1], 0.014, 'stahl').kugel(0.42, 1.26, -0.1, 0.045, 'rotL');
});
export const meteorform = (fein: boolean): BufferGeometry => bau(fein, (b) => {
  b.stein(0, 0.16, 0, 0.3, ['#3a2f36', 0.7, 0.4], 21, 0.85, 0.28, fein ? 2 : 1).stein(0.1, 0.24, 0.08, 0.16, ['#8a5cc0', 0.2, 0.3, 0.7], 5).stein(-0.12, 0.22, -0.05, 0.12, ['#c49bff', 0.2, 0.3, 1], 8).ring(0, 0.0, 0, 0.42, 0.07, ['#2c232a', 0.95, 0]);
});
