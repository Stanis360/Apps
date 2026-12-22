// Gelände: weiche Küsten, Berge mit Schnee, dazu Bäume und Gras als Modelle in mehreren Feinheiten.
import * as THREE from '../vendor/three.module.min.js';
import { MAP, PARCEL } from './data.js';
import { WATER, GRASS, ROCK, idx, inMap } from './world.js';
import { MAT } from './look.js';

const hash = (x, y, s = 0) => { let h = Math.imul(x * 374761393 + y * 668265263 + s * 982451653, 1274126177); h ^= h >>> 13; h = Math.imul(h, 1103515245); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };
const sm = (t) => t * t * (3 - 2 * t), mix = (a, b, t) => a + (b - a) * t, step = (a, b, v) => sm(Math.max(0, Math.min(1, (v - a) / (b - a))));
const vn = (x, y, s) => { const i = Math.floor(x), j = Math.floor(y), a = sm(x - i), b = sm(y - j); return mix(mix(hash(i, j, s), hash(i + 1, j, s), a), mix(hash(i, j + 1, s), hash(i + 1, j + 1, s), a), b); };
const N1 = MAP + 1;

// Höhen an den Feldecken: 0 auf Land, unter 0 im Wasser, darüber im Gebirge
export function cornerHeights(w) {
  const H = new Float32Array(N1 * N1), R = new Uint8Array(N1 * N1);
  for (let y = 0; y <= MAP; y++) for (let x = 0; x <= MAP; x++) {
    let wat = 0, rock = 0, n = 0, h = 0;
    for (const [a, b] of [[x - 1, y - 1], [x, y - 1], [x - 1, y], [x, y]]) if (inMap(a, b)) { n++; const t = w.ground[idx(a, b)]; if (t === WATER) wat++; if (t === ROCK) { rock++; h += w.rockH[idx(a, b)]; } }
    const i = y * N1 + x; H[i] = wat === n ? -0.75 : 0; if (rock === n) { R[i] = 1; H[i] = 0.9 + (h / n) * 3.2; }
  }
  // Je weiter innen im Fels, desto höher: so entstehen Grate statt Klötze
  const D = Float32Array.from(R, (v) => (v ? 9 : 0));
  for (let k = 0; k < 2; k++) { for (let y = 1; y < MAP; y++) for (let x = 1; x < MAP; x++) { const i = y * N1 + x; D[i] = Math.min(D[i], D[i - 1] + 1, D[i - N1] + 1, D[i - N1 - 1] + 1.4, D[i - N1 + 1] + 1.4); } for (let y = MAP - 1; y > 0; y--) for (let x = MAP - 1; x > 0; x--) { const i = y * N1 + x; D[i] = Math.min(D[i], D[i + 1] + 1, D[i + N1] + 1, D[i + N1 + 1] + 1.4, D[i + N1 - 1] + 1.4); } }
  for (let y = 0; y <= MAP; y++) for (let x = 0; x <= MAP; x++) { const i = y * N1 + x; if (R[i]) H[i] = Math.min(H[i], 0.55 + D[i] * 0.95) * (0.82 + 0.36 * vn(x * 0.31, y * 0.31, 3)) + Math.min(D[i], 5) * 0.16; }
  return H;
}
// Höhe an jeder Stelle. Wo gebaut werden darf, bleibt der Boden genau eben.
export function heightAt(w, H, x, y) {
  const i = Math.min(MAP - 1, Math.max(0, Math.floor(x))), j = Math.min(MAP - 1, Math.max(0, Math.floor(y))), k = j * N1 + i; let a = x - i, b = y - j;
  const h0 = H[k], h1 = H[k + 1], h2 = H[k + N1], h3 = H[k + N1 + 1];
  if (h0 === 0 && h1 === 0 && h2 === 0 && h3 === 0) return w.ground[idx(i, j)] === ROCK ? 0.35 * Math.sin(a * 3.1416) * Math.sin(b * 3.1416) * (0.6 + vn(x * 2, y * 2, 8)) : 0;
  const rock = h0 > 0 || h1 > 0 || h2 > 0 || h3 > 0; if (!rock) { a = sm(a); b = sm(b); }
  let h = mix(mix(h0, h1, a), mix(h2, h3, a), b);
  if (h > 0) { const r = 1 - Math.abs(vn(x * 0.85, y * 0.85, 11) * 2 - 1), q = 1 - Math.abs(vn(x * 1.9 + 7, y * 1.9, 12) * 2 - 1); h += Math.min(1, h * 0.8) * ((r - 0.55) * 1.25 + (q - 0.5) * 0.5 + (vn(x * 4.1, y * 4.1, 13) - 0.5) * 0.16); if (h < 0) h = 0; }
  else if (h < 0) h += (vn(x * 1.7, y * 1.7, 14) - 0.5) * 0.34 * Math.min(1, -h * 5) * Math.min(1, (0.75 + h) * 5);
  return h;
}
const C = (h) => new THREE.Color(h), SANDC = C(0xd9c795), WETC = C(0xa8946a), BED = C(0x7f8261), SNOW = C(0xf3f6f8), R1 = C(0x8f9694), R2 = C(0x767a78), R3 = C(0x9a8f80), MOOS = C(0x7f8a55);

// Ein Gebiet als Netz. cornerColor(x, y, out) liefert die Bodenfarbe an einer Feldecke.
export function parcelGeometry(w, H, px, py, cornerColor, tileColor, tint, K) {
  const pos = [], nor = [], col = [], mt = [], ind = [], k4 = [C(0), C(0), C(0), C(0)], c = C(0), t0 = C(0), h = (x, y) => heightAt(w, H, x, y);
  const vert = (x, y, z, nx, ny, nz, q, m) => { pos.push(x, y, z); nor.push(nx, ny, nz); tint(q); col.push(q.r, q.g, q.b); mt.push(m); return mt.length - 1; };
  for (let y = py; y < py + PARCEL; y++) for (let x = px; x < px + PARCEL; x++) {
    const i = idx(x, y), g = w.ground[i], o = w.ore[i], k = y * N1 + x, flat = g !== ROCK && H[k] === 0 && H[k + 1] === 0 && H[k + N1] === 0 && H[k + N1 + 1] === 0; tileColor(x, y, t0);
    cornerColor(x, y, k4[0]); cornerColor(x + 1, y, k4[1]); cornerColor(x, y + 1, k4[2]); cornerColor(x + 1, y + 1, k4[3]); for (const q of k4) q.lerp(t0, o ? 0.4 : 0.12);
    if (flat && g !== WATER) { const m = g === GRASS && o !== 5 ? MAT.gras : MAT.sand, v = k4.map((q, n) => vert(x + (n & 1), 0, y + (n >> 1), 0, 1, 0, q, m)); ind.push(v[0], v[2], v[3], v[0], v[3], v[1]); continue; }
    if (H[k] < -0.7 && H[k + 1] < -0.7 && H[k + N1] < -0.7 && H[k + N1 + 1] < -0.7) { // offenes Wasser: der Grund ist kaum zu sehen
      const v = [0, 1, 2, 3].map((n) => vert(x + (n & 1), -0.75, y + (n >> 1), 0, 1, 0, c.copy(BED), MAT.sand)); ind.push(v[0], v[2], v[3], v[0], v[3], v[1]); continue;
    }
    const v0 = mt.length, e = 0.12;
    for (let b = 0; b <= K; b++) for (let a = 0; a <= K; a++) {
      const X = x + a / K, Y = y + b / K, hh = h(X, Y); let nx = h(X - e, Y) - h(X + e, Y), ny = 2 * e, nz = h(X, Y - e) - h(X, Y + e); const l = 1 / Math.hypot(nx, ny, nz); nx *= l; ny *= l; nz *= l;
      c.copy(k4[0]).lerp(k4[1], a / K); const u = t0.copy(k4[2]).lerp(k4[3], a / K); c.lerp(u, b / K);
      let m = MAT.sand;
      if (g === ROCK) {
        m = MAT.fels; const s = vn(X * 0.7, Y * 0.7 + hh * 1.6, 21), z = vn(X * 0.23, Y * 0.23, 22); t0.copy(R1).lerp(R2, s).lerp(R3, z * 0.6 * step(0.4, 0.8, vn(X * 0.4, hh * 2.2, 23)));
        t0.lerp(MOOS, (1 - step(0.5, 1.5, hh)) * step(0.55, 0.85, ny) * 0.85); t0.lerp(SNOW, step(2.3, 3.2, hh + (z - 0.5) * 1.3) * step(0.42, 0.68, ny + (s - 0.5) * 0.25)); c.lerp(t0, step(0.02, 0.4, hh));
      } else if (g === WATER || hh < -0.02) { const s = step(0, 0.06, -hh); c.lerp(SANDC, s * 0.9).lerp(WETC, step(0.1, 0.26, -hh)).lerp(BED, step(0.25, 0.62, -hh)); } else m = g === GRASS ? MAT.gras : MAT.sand;
      vert(X, hh, Y, nx, ny, nz, c, m);
    }
    for (let b = 0; b < K; b++) for (let a = 0; a < K; a++) { const q = v0 + b * (K + 1) + a, r = q + K + 1; if ((a + b) & 1) ind.push(q, r, q + 1, q + 1, r, r + 1); else ind.push(q, r, r + 1, q, r + 1, q + 1); }
  }
  // Steilküste am Kartenrand
  const wall = (x0, z0, x1, z1, nx, nz) => { const y0 = h(x0, z0), y1 = h(x1, z1), v = [[x0, y0, z0], [x1, y1, z1], [x0, -1.3, z0], [x1, -1.3, z1]].map((q) => vert(...q, nx, 0, nz, c.set(0x6f6252), MAT.fels)); ind.push(v[0], v[1], v[3], v[0], v[3], v[2], v[0], v[3], v[1], v[0], v[2], v[3]); };
  for (let k = 0; k < PARCEL; k++) { if (px === 0 && w.ground[idx(0, py + k)] !== WATER) wall(0, py + k, 0, py + k + 1, -1, 0); if (py === 0 && w.ground[idx(px + k, 0)] !== WATER) wall(px + k, 0, px + k + 1, 0, 0, -1); if (px + PARCEL === MAP && w.ground[idx(MAP - 1, py + k)] !== WATER) wall(MAP, py + k, MAP, py + k + 1, 1, 0); if (py + PARCEL === MAP && w.ground[idx(px + k, MAP - 1)] !== WATER) wall(px + k, MAP, px + k + 1, MAP, 0, 1); }
  const G = new THREE.BufferGeometry(); G.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); G.setAttribute('normal', new THREE.Float32BufferAttribute(nor, 3)); G.setAttribute('color', new THREE.Float32BufferAttribute(col, 3)); G.setAttribute('mt', new THREE.Float32BufferAttribute(mt, 1)); G.setIndex(ind); return G;
}

// ---------- Pflanzen ----------
class Plant {
  constructor() { this.p = []; this.n = []; this.c = []; this.m = []; }
  tri(a, b, d, na, nb, nd, ca, cb, cd, m) { this.p.push(...a, ...b, ...d); this.n.push(...na, ...nb, ...nd); this.c.push(ca.r, ca.g, ca.b, cb.r, cb.g, cb.b, cd.r, cd.g, cd.b); this.m.push(m, m, m); }
  geo(g, color, m) { if (g.index) g = g.toNonIndexed(); const P = g.attributes.position, N = g.attributes.normal, k = C(0); for (let i = 0; i < P.count; i++) { this.p.push(P.getX(i), P.getY(i), P.getZ(i)); this.n.push(N.getX(i), N.getY(i), N.getZ(i)); k.set(color); this.c.push(k.r, k.g, k.b); this.m.push(m); } return this; }
  build() { const G = new THREE.BufferGeometry(); for (const [k, a, s] of [['position', this.p, 3], ['normal', this.n, 3], ['color', this.c, 3], ['mt', this.m, 1]]) G.setAttribute(k, new THREE.Float32BufferAttribute(a, s)); return G; }
}
const nrm = (a) => { const l = Math.hypot(...a) || 1; return a.map((v) => v / l); }, shade = (c, k) => C(c).multiplyScalar(k);
// Nadelbaum: Zweigkränze mit Zacken, innen dunkel, an den Spitzen hell
function conifer(dark, light, H, W, rings, seg, v) {
  const g = new Plant(); g.geo(new THREE.CylinderGeometry(0.035, 0.075, H * 0.4, seg > 6 ? 6 : 4, 1, true).translate(0, H * 0.2, 0), 0x6b4d36, MAT.holz);
  for (let r = 0; r < rings; r++) {
    const t = r / rings, y0 = H * (0.14 + 0.8 * t), rad = W * Math.pow(1 - t, 0.85) * (0.92 + 0.16 * hash(r, v, 1)) + 0.05, top = y0 + H * (1.15 / rings) + 0.05, n = seg * 2, P = [];
    for (let i = 0; i < n; i++) { const a = ((i + (r % 2) * 0.7 + v * 0.3) / n) * 6.2832, tip = i % 2 === 0, q = rad * (tip ? 1 + 0.18 * (hash(i, r, v) - 0.3) : 0.62), y = y0 - (tip ? 0.1 * rad + 0.05 : -0.04 * rad) + (hash(i, r, v + 5) - 0.5) * 0.05; P.push({ p: [Math.cos(a) * q, y, Math.sin(a) * q], n: nrm([Math.cos(a) * 0.85, 0.6, Math.sin(a) * 0.85]), c: shade(tip ? light : dark, (tip ? 0.95 : 0.8) + t * 0.25) }); }
    const A = [0, top, 0], ca = shade(dark, 0.72 + t * 0.3); for (let i = 0; i < n; i++) { const a = P[i], b = P[(i + 1) % n], m = nrm([a.n[0] + b.n[0], 1.2, a.n[2] + b.n[2]]); g.tri(A, b.p, a.p, m, b.n, a.n, ca, b.c, a.c, MAT.laub); }
  }
  return g.build();
}
// Laubbaum: mehrere verbeulte Kronenballen mit weichen Normalen
function leafy(cols, balls, trunk, detail, v) {
  const g = new Plant(); g.geo(new THREE.CylinderGeometry(0.03, 0.06, 0.95, detail ? 6 : 4, 1, true).translate(0, 0.47, 0), trunk, trunk === 0xe4e0d4 ? MAT.glatt : MAT.holz);
  if (detail) for (const s of [-1, 1]) { const b = new THREE.CylinderGeometry(0.014, 0.026, 0.42, 4, 1, true); b.rotateZ(s * 0.7); b.translate(-s * 0.13, 0.84, s * 0.03); g.geo(b, trunk, trunk === 0xe4e0d4 ? MAT.glatt : MAT.holz); }
  balls.forEach(([r, x, y, z], q) => {
    const I = new THREE.IcosahedronGeometry(1, detail), P = I.attributes.position, base = cols[q % cols.length], V = [];
    for (let i = 0; i < P.count; i++) { const n = [P.getX(i), P.getY(i), P.getZ(i)], k = 1 + (vn(n[0] * 2.3 + q * 5 + v * 9 + 20, n[1] * 2.3 + n[2] * 1.9 + 20, 31) - 0.5) * 0.55; V.push({ p: [x + n[0] * r * k, y + n[1] * r * k * 0.86, z + n[2] * r * k], n: nrm([n[0] + x * 1.2, n[1] + 0.35 + (y - 1) * 0.6, n[2] + z * 1.2]), c: shade(base, 0.7 + 0.42 * sm(Math.max(0, Math.min(1, n[1] * 0.5 + 0.5))) + (hash(i, q, v) - 0.5) * 0.06) }); }
    for (let i = 0; i < V.length; i += 3) g.tri(V[i].p, V[i + 1].p, V[i + 2].p, V[i].n, V[i + 1].n, V[i + 2].n, V[i].c, V[i + 1].c, V[i + 2].c, MAT.blatt);
  });
  return g.build();
}
const BALLS = [
  [[0.3, 0, 1.02, 0], [0.24, 0.24, 1.04, 0.12], [0.23, -0.22, 1.08, -0.12], [0.22, 0.06, 1.34, 0.04], [0.21, 0.06, 0.98, -0.27], [0.2, -0.13, 0.96, 0.25], [0.17, -0.14, 1.36, 0.08], [0.14, 0.1, 1.54, -0.03]],
  [[0.27, 0.02, 0.88, 0.04], [0.25, -0.15, 1.12, 0.08], [0.23, 0.17, 1.12, -0.12], [0.2, 0, 1.42, 0], [0.19, 0.16, 0.9, 0.2], [0.18, -0.14, 0.92, -0.19], [0.17, 0.12, 1.34, 0.12], [0.13, -0.03, 1.62, 0.02]],
];
// Zwei Formen je Baumart; fein: aus der Nähe, sonst einfacher
export function treeModels(fine) {
  const s = fine ? 7 : 5, r = fine ? 6 : 3, d = fine ? 1 : 0;
  return { 1: [conifer(0x2c5138, 0x5a8f5e, 2.05, 0.52, r, s, 1), conifer(0x31573b, 0x5f9462, 1.8, 0.58, r, s, 2)], 2: [conifer(0x3d6737, 0x79a955, 1.75, 0.6, Math.max(3, r - 1), s, 3), conifer(0x43703c, 0x82b05a, 1.55, 0.56, Math.max(3, r - 1), s, 4)], 3: [leafy([0x7fa444, 0x95b852, 0x8bae4b], (fine ? BALLS[0] : BALLS[0].slice(0, 4)), 0xe4e0d4, d, 1), leafy([0x6f9a42, 0x86ac4c, 0x9cbd57], (fine ? BALLS[1] : BALLS[1].slice(0, 4)), 0x7a6048, d, 2)] };
}
// Grasbüschel und Blumen für die Nahansicht
export function tuftModels() {
  const blade = (g, x, z, a, h, l, c0, c1, m) => { const dx = Math.cos(a), dz = Math.sin(a), w = 0.018, n = [dx * 0.35, 0.9, dz * 0.35]; g.tri([x - dz * w, 0, z + dx * w], [x + dz * w, 0, z - dx * w], [x + dx * l, h, z + dz * l], n, n, n, c0, c0, c1, m); };
  const grass = new Plant(); for (let i = 0; i < 9; i++) blade(grass, (hash(i, 1) - 0.5) * 0.2, (hash(i, 2) - 0.5) * 0.2, hash(i, 3) * 6.28, 0.1 + hash(i, 4) * 0.12, 0.05 + hash(i, 5) * 0.06, C(0x5f7f3a), C(0xa9c263), MAT.laub);
  const flower = new Plant(); for (let i = 0; i < 4; i++) { const x = (hash(i, 7) - 0.5) * 0.3, z = (hash(i, 8) - 0.5) * 0.3, h = 0.1 + hash(i, 9) * 0.08; blade(flower, x, z, hash(i, 3) * 6, h, 0.01, C(0x5f7f3a), C(0x86a64f), MAT.laub); for (let k = 0; k < 5; k++) { const a = k * 1.2566, b = a + 1.1, r = 0.034; flower.tri([x, h + 0.004, z], [x + Math.cos(b) * r, h + 0.014, z + Math.sin(b) * r], [x + Math.cos(a) * r, h + 0.014, z + Math.sin(a) * r], [0, 1, 0], [0, 1, 0], [0, 1, 0], C(0xf6d75a), C(0xffffff), C(0xffffff), MAT.glatt); } }
  return { grass: grass.build(), flower: flower.build() };
}
