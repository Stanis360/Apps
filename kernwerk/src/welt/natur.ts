import { Matrix4, Quaternion, TorusGeometry, Vector3 } from 'three';
import type { BufferGeometry } from 'three';
import { PLANETEN, TEIL_IDS } from '../daten';
import type { PlanetId, Rohstoff, Ware } from '../daten';
import { Former } from './former';

const TAU = Math.PI * 2;
const bau = (fein: boolean, f: (b: Former) => void): BufferGeometry => { const b = new Former(fein); f(b); return b.fertig().teile[0].geo; };

/** Welche Vorkommen als Kristalle wachsen; die anderen liegen als Brocken da. */
const KRISTALL: Record<PlanetId, Rohstoff[]> = { eis: ['roh', 'eigen'], lava: [], wueste: ['erz'], salz: ['erz', 'roh', 'eigen'], pilz: [], kristall: ['erz', 'roh', 'eigen'], sturm: [], ruinen: ['eigen'] };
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
    else if (w === 'lichtsegel') { b.zyl(0, 0, 0, 0.05, 0.05, 0.05, 'dunkel').stab([0, 0, 0], [0, 0.3, 0], 0.014, 'gold'); for (let k = 0; k < 4; k++) b.dreh(0, 0, 0, [[0.01, 0.06], [0.2, 0.16], [0.01, 0.29]], [k % 2 ? '#b9e08a' : '#e6f7c8', 0.12, 0.7, 0.25], { ecken: 4, start: (k * TAU) / 16, m: new Matrix4().makeRotationY((k * TAU) / 8).multiply(new Matrix4().makeScale(1, 1, 0.08)) }); }
    else if (w === 'blitzkern') { b.zyl(0, 0, 0, 0.13, 0.13, 0.04, 'stahlS').zyl(0, 0.24, 0, 0.13, 0.13, 0.04, 'stahlS').zyl(0, 0.04, 0, 0.055, 0.055, 0.2, ['#8fd0ff', 0.2, 0, 2.4]); for (let k = 0; k < 4; k++) b.stab([Math.cos(k * 1.57) * 0.11, 0.04, Math.sin(k * 1.57) * 0.11], [Math.cos(k * 1.57) * 0.11, 0.24, Math.sin(k * 1.57) * 0.11], 0.016, 'kupfer'); }
    else if (w === 'quantenkern') b.kugel(0, 0.15, 0, 0.085, ['#5ff5e0', 0.15, 0.1, 2.2]).ring(0, 0.15, 0, 0.14, 0.013, 'gold', { rx: 0.5 }).ring(0, 0.15, 0, 0.14, 0.013, 'stahl', { rz: 1.2 }).ring(0, 0.15, 0, 0.14, 0.013, 'dunkel', { rx: -0.9, rz: 0.6 }).zyl(0, 0, 0, 0.09, 0.05, 0.03, 'dunkel');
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

const buschel = (b: Former, n: number, hoch: number, weit: number, toene: string[], dick = 0.018, leucht = 0) => {
  for (let k = 0; k < n; k++) { const a = k * 2.4, r = 0.02 + 0.09 * Math.sqrt(k / n) * weit * 2, h = hoch * (0.6 + ((k * 7) % 5) * 0.1), x = Math.cos(a) * r, z = Math.sin(a) * r;
    const halm = (p: number[], q: number[], d0: number, d1: number) => { const v = new Vector3(q[0] - p[0], q[1] - p[1], q[2] - p[2]), l = v.length(); b.dreh(0, 0, 0, [[d0, 0], [d1, l]], [toene[k % toene.length], 0.75, 0, leucht, 3], { ecken: 3, m: new Matrix4().compose(new Vector3(...p), new Quaternion().setFromUnitVectors(new Vector3(0, 1, 0), v.normalize()), new Vector3(1, 1, 1)) }); };
    halm([x, -0.03, z], [x * 1.9, h * 0.62, z * 1.9], dick, dick * 0.75); halm([x * 1.9, h * 0.62, z * 1.9], [x * 3.2, h, z * 3.2], dick * 0.75, 0); }
};
const kiesel = (b: Former, n: number, toene: string[], rauh = 0.8) => { for (let k = 0; k < n; k++) { const a = k * 2.4, r = 0.13 * Math.sqrt(k); b.stein(Math.cos(a) * r, 0.01, Math.sin(a) * r, 0.045 + ((k * 5) % 4) * 0.016, [toene[k % toene.length], rauh, 0], k + 2, 0.65); } };
const splitter = (b: Former, n: number, toene: string[], hoch: number, leucht = 0.12) => { for (let k = 0; k < n; k++) { const a = k * 2.2, r = 0.05 * k; b.kristall([Math.cos(a) * r * 0.6, -0.02, Math.sin(a) * r * 0.6], [Math.cos(a) * r * 1.4, hoch * (1 - (k % 3) * 0.24), Math.sin(a) * r * 1.4], 0.028 + (k % 2) * 0.01, [toene[k % toene.length], 0.08, 0.1, leucht]); } };
/** Kleiner Bewuchs, der dicht in Flecken steht: zwei Formen je Planet und wie dicht. */
export const BEWUCHS: Record<PlanetId, [(b: Former) => void, (b: Former) => void, number]> = {
  eis: [(b) => splitter(b, 5, ['#cfeefa', '#9fd6ec'], 0.24, 0.06), (b) => kiesel(b, 5, ['#e8f3f8', '#b9cddb', '#8fa3b3']), 0.16],
  lava: [(b) => kiesel(b, 6, ['#33262b', '#4d3b41', '#241a1e'], 0.55), (b) => { kiesel(b, 4, ['#3a2c31', '#54434a']); b.stein(0.02, 0.005, 0.1, 0.05, ['#ff6a1c', 0.7, 0, 1.4], 3, 0.4); }, 0.2],
  wueste: [(b) => buschel(b, 13, 0.3, 0.6, ['#c9a45a', '#a8843e', '#dcc07c']), (b) => kiesel(b, 6, ['#b8743f', '#d49a63', '#8f5a36']), 0.17],
  salz: [(b) => { for (let k = 0; k < 6; k++) b.kasten(Math.sin(k * 4) * 0.12, -0.01, Math.cos(k * 3) * 0.12, 0.05 + (k % 3) * 0.02, 0.05 + (k % 2) * 0.04, 0.06, ['#fff8f5', 0.4, 0], { ry: k, k: 0 }); }, (b) => buschel(b, 9, 0.2, 0.5, ['#d8667f', '#b8506e', '#f09aa8'], 0.026), 0.17],
  pilz: [(b) => buschel(b, 15, 0.34, 0.7, ['#5f8f45', '#7fae58', '#4a7a3e']), (b) => { for (let k = 0; k < 5; k++) { const a = k * 2.3, r = 0.05 * k, x = Math.cos(a) * r, z = Math.sin(a) * r, h = 0.17 - k * 0.018; b.stab([x, -0.02, z], [x, h, z], 0.014, ['#efe4cf', 0.7, 0], 0.011, 5).dreh(x, h - 0.01, z, [[0.055, 0], [0.05, 0.025], [0.028, 0.045], [0, 0.052]], [k % 2 ? '#d9a25a' : '#c9603f', 0.45, 0, 0.25, 2], { rund: true, ecken: 9 }); } }, 0.42],
  kristall: [(b) => splitter(b, 6, ['#d9b8ff', '#a98be8', '#7fe0f0'], 0.3, 0.16), (b) => splitter(b, 4, ['#f0dcff', '#c08cff'], 0.17, 0.12), 0.24],
  sturm: [(b) => buschel(b, 13, 0.3, 0.6, ['#5b6a5c', '#7a8872', '#46554c']), (b) => kiesel(b, 7, ['#6b7a85', '#4d5a64', '#8a98a2'], 0.3), 0.24],
  ruinen: [(b) => buschel(b, 11, 0.3, 0.6, ['#7f8a4f', '#a09a58', '#5f7a55']), (b) => { kiesel(b, 4, ['#b5a58c', '#8f8068']); b.kasten(0.1, 0, 0.06, 0.16, 0.03, 0.05, ['#8a5038', 0.6, 0.6], { ry: 0.6, k: 0 }).kasten(-0.12, 0, -0.05, 0.1, 0.05, 0.09, ['#a5967e', 0.85, 0], { ry: 1.4, k: 0 }); }, 0.24],
};
/** Formen, deren Rundungen weich gezeichnet werden. */
export const RUND: Partial<Record<PlanetId, number[]>> = { pilz: [0, 1, 2], salz: [0] };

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
  pilz: [
    [(b) => {
      const pilz = (x: number, z: number, h: number, r: number, hut: string, neig: number) => {
        const X = x + neig * h, k: [number, number][] = [[r * 0.3, 0], [r * 0.92, -r * 0.1], [r, 0], [r * 0.96, r * 0.16], [r * 0.83, r * 0.33], [r * 0.6, r * 0.49], [r * 0.32, r * 0.59], [0, r * 0.63]];
        b.rohr([[x, -0.1, z], [x + neig * h * 0.3, h * 0.4, z], [X, h, z]], r * 0.17, ['#e9dcc4', 0.7, 0]).dreh(X, h, z, k, [hut, 0.3, 0], { rund: true, ecken: 22 }).dreh(X, h - 0.01, z, [[r * 0.94, -r * 0.09], [r * 0.2, -r * 0.02]], ['#8dffcf', 0.5, 0, 1.5, 2], { ecken: 22 });
        for (let i = 0; i < 5; i++) { const a = i * 1.26 + h * 5; b.kugel(X + Math.cos(a) * r * 0.62, h + r * 0.44, z + Math.sin(a) * r * 0.62, r * 0.1, ['#fff0d8', 0.5, 0, 0.5, 2], 0.6); }
      };
      pilz(0, 0, 1.7, 0.72, '#c4452f', 0.07); pilz(0.46, 0.3, 0.86, 0.34, '#d8653f', 0.2); pilz(-0.42, 0.26, 0.6, 0.25, '#b83a3a', -0.25);
    }, 2.2],
    [(b) => { for (let k = 0; k < 7; k++) { const a = k * 2.4, r = 0.1 + k * 0.055, x = Math.cos(a) * r, z = Math.sin(a) * r, h = 0.95 - k * 0.1; b.stab([x * 0.6, -0.05, z * 0.6], [x, h, z], 0.03, ['#cfe6d8', 0.6, 0, 0.12, 2], 0.02).dreh(x, h - 0.02, z, [[0.13, 0], [0.09, 0.09], [0, 0.17]], [k % 2 ? '#3fd6c0' : '#6a8cff', 0.35, 0, 1.3, 2], { rund: true, ecken: 12 }); } }, 2.6],
    [(b) => { for (let k = 0; k < 9; k++) { const a = k * 0.7 + (k % 2) * 0.2, l = 0.36 + (k % 3) * 0.12; b.rohr([[0, 0, 0], [Math.cos(a) * l * 0.5, l * 0.95, Math.sin(a) * l * 0.5], [Math.cos(a) * l * 1.15, l * 0.55, Math.sin(a) * l * 1.15]], 0.035, [k % 2 ? '#5f9a4e' : '#7fb85c', 0.7, 0]); } b.kugel(0, 0.1, 0, 0.13, ['#e05fb4', 0.4, 0, 0.7, 2]); }, 4],
  ],
  kristall: [
    [(b) => { for (let k = 0; k < 6; k++) { const a = k * 1.25, r = 0.13 * k; b.kristall([Math.cos(a) * r * 0.5, -0.15, Math.sin(a) * r * 0.5], [Math.cos(a) * r * 1.15, 1.9 - k * 0.27, Math.sin(a) * r * 1.15], 0.25 - k * 0.025, [['#c08cff', '#e6c6ff', '#8f6ae8'][k % 3], 0.06, 0.15, 0.14]); } }, 2.4],
    [(b) => { for (let k = 0; k < 7; k++) { const a = k * 0.92; b.kristall([Math.cos(a) * 0.1, -0.05, Math.sin(a) * 0.1], [Math.cos(a) * 0.5, 0.78 - (k % 3) * 0.17, Math.sin(a) * 0.5], 0.1, [k % 2 ? '#5fe0ee' : '#c8f8ff', 0.06, 0.1, 0.3]); } }, 2],
    [(b) => { for (let k = 0; k < 6; k++) b.kasten(Math.sin(k * 4) * 0.3, -0.04, Math.cos(k * 3) * 0.3, 0.05, 0.3 + (k % 3) * 0.16, 0.26, [k % 2 ? '#d9b8ff' : '#a98be8', 0.08, 0.2, 0.08], { ry: k * 1.3, rz: 0.5 - (k % 3) * 0.4, k: 0 }); }, 3.6],
  ],
  sturm: [
    [(b) => { for (let k = 0; k < 5; k++) { const h = 1.5 - k * 0.24, x = -0.3 + k * 0.17; b.dreh(0, 0, 0, [[0.34 - k * 0.03, -0.1], [0.3 - k * 0.03, h * 0.45], [0.13, h * 0.85], [0, h]], [k % 2 ? '#5c6a75' : '#46525c', 0.38, 0.1], { ecken: 5, start: k, m: new Matrix4().makeTranslation(x, 0, Math.sin(k * 2.3) * 0.22).multiply(new Matrix4().makeRotationZ(-0.42)).multiply(new Matrix4().makeScale(1, 1, 0.42)) }); } }, 2.4],
    [(b) => { b.stein(0, 0.13, 0, 0.36, ['#4a5660', 0.32, 0.05], 14, 0.62, 0.2, 1).stein(0.36, 0.06, 0.12, 0.2, ['#5f6d78', 0.32, 0.05], 6, 0.7).stein(-0.28, 0.05, 0.24, 0.15, ['#39444d', 0.32, 0.05], 9, 0.7); }, 4],
    [(b) => { for (let k = 0; k < 6; k++) { const a = k * 1.3, h = 0.95 - (k % 4) * 0.2; b.stab([Math.cos(a) * 0.16, -0.05, Math.sin(a) * 0.16], [Math.cos(a) * 0.2 + h * 0.3, h, Math.sin(a) * 0.2], 0.055, ['#a9b6c0', 0.22, 0.95], 0.006, 5); } b.stein(0, 0.02, 0, 0.26, ['#7a4a38', 0.7, 0.3], 3, 0.4); }, 2],
  ],
  ruinen: [
    [(b) => { b.kasten(0, -0.08, 0, 0.62, 0.22, 0.62, ['#a39480', 0.85, 0], { ry: 0.2 }).dreh(0, 0.12, 0, [[0.24, 0], [0.2, 0.08], [0.185, 1.2], [0.2, 1.24], [0.12, 1.42], [0, 1.3]], ['#c3b39a', 0.8, 0], { ecken: 8 }).ring(0, 0.52, 0, 0.195, 0.025, ['#4fe6d2', 0.3, 0.1, 1.5, 2]).ring(0, 0.95, 0, 0.19, 0.02, ['#8a5a3a', 0.6, 0.6]).stab([0.5, 0.08, -0.3], [0.86, 0.1, 0.42], 0.17, ['#b5a58c', 0.85, 0], 0.17, 8).stab([0.05, 1.2, 0.03], [0.12, 1.75, 0.08], 0.016, ['#8a4f33', 0.7, 0.6]); }, 2.2],
    [(b) => { for (const x of [-0.62, 0.62]) b.kasten(x, -0.1, 0, 0.26, x < 0 ? 1.0 : 0.72, 0.34, ['#a8987f', 0.85, 0]); b.nimm(new TorusGeometry(0.62, 0.13, 5, 9, 2.1).rotateZ(1.05).translate(0, 0.86, 0), ['#b9a88d', 0.85, 0]).kasten(-0.62, 0.5, 0.175, 0.1, 0.24, 0.02, ['#4fe6d2', 0.3, 0.1, 1.4, 2]).stein(0.5, 0.06, 0.42, 0.2, ['#93846f', 0.9, 0], 4).stein(0.2, 0.03, -0.36, 0.14, ['#a8977d', 0.9, 0], 8); }, 1.2],
    [(b) => { b.kasten(0, 0, 0, 0.5, 0.09, 0.4, ['#9a8b76', 0.85, 0], { ry: 0.5, rz: 0.28 }).kasten(-0.24, 0, 0.22, 0.34, 0.22, 0.28, ['#b5a48a', 0.85, 0], { ry: 1.2, rx: 0.2 }).kasten(0.3, 0, -0.2, 0.2, 0.3, 0.2, ['#8a6248', 0.6, 0.5], { ry: 0.7, rz: -0.3 }).rohr([[-0.1, 0.02, -0.2], [0.05, 0.36, -0.28], [0.3, 0.42, -0.1]], 0.018, ['#8a4f33', 0.7, 0.6]).rohr([[-0.2, 0.02, 0], [-0.18, 0.42, 0.06], [0, 0.55, 0.16]], 0.014, ['#8a4f33', 0.7, 0.6]); }, 4.4],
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
