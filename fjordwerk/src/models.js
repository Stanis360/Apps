// Alle 3D-Modelle, aus einfachen Körpern zusammengesetzt. Vorderseite (Ausgabe) zeigt nach +x.
import * as THREE from '../vendor/three.module.min.js';
import { ITEMS, BUILDINGS } from './data.js';
import { matOf, MAT } from './look.js';
import { addGuestModels } from './models3.js';
import { addModels, upgrade, SHAPES2, SHAPE2 } from './models2.js';

const RED = 0xa63d2d, OCHRE = 0xdba53f, WHITE = 0xf4efe3, SLATE = 0x4a5863, TIMBER = 0xa8764a, DARK = 0x5d4232,
  STONE = 0xa3abac, STONE2 = 0x858f92, SOD = 0x77994b, PATINA = 0x5fa695, IRON = 0x5a646c, STEEL = 0x8fa3b1, BRASS = 0xc99a3c, BLUE = 0x2f6c8c, CREAM = 0xe9dcc0, COAL = 0x2c2f36, BLACK = 0x33393f;

const col = new THREE.Color(), M = new THREE.Matrix4(), Q = new THREE.Quaternion(), EU = new THREE.Euler(), V = new THREE.Vector3(), S1 = new THREE.Vector3(1, 1, 1);

class Geo {
  constructor() { this.p = []; this.c = []; this.m = []; }
  add(g, x, y, z, c, r = {}) {
    if (g.index) g = g.toNonIndexed();
    const a = g.attributes.position;
    M.compose(V.set(x, y, z), Q.setFromEuler(EU.set(r.rx || 0, r.ry || 0, r.rz || 0)), S1);
    col.set(c);
    const v = new THREE.Vector3(), mt = r.mt ?? matOf(c);
    for (let i = 0; i < a.count; i++) { this.m.push(mt); v.fromBufferAttribute(a, i).applyMatrix4(M); this.p.push(v.x, v.y, v.z); this.c.push(col.r, col.g, col.b); }
    return this;
  }
  build(ao = true) {
    const g = new THREE.BufferGeometry();
    if (ao) for (let i = 0; i < this.p.length; i += 3) { const k = 0.74 + 0.26 * Math.min(1, Math.max(0, this.p[i + 1]) / 0.55); this.c[i] *= k; this.c[i + 1] *= k; this.c[i + 2] *= k; }
    g.setAttribute('position', new THREE.Float32BufferAttribute(this.p, 3));
    g.setAttribute('color', new THREE.Float32BufferAttribute(this.c, 3)); g.setAttribute('mt', new THREE.Float32BufferAttribute(this.m, 1));
    g.computeVertexNormals();
    return g;
  }
}

let cache = {};
// Feine Einzelheiten (Sprossen, Dachkanten) nur, wenn die Grafikstufe es hergibt
let fine = true;
export function setFine(on) { if (fine !== on) { fine = on; cache = {}; } }

class Model {
  constructor() { this.main = new Geo(); this.glow = new Geo(); this.parts = []; this.smoke = null; }
  // y ist immer die Unterkante
  box(w, h, d, x, y, z, c, r) { this.main.add(new THREE.BoxGeometry(w, h, d), x, y + h / 2, z, c, r); return this; }
  cyl(rt, rb, h, x, y, z, c, seg = 8, r) { this.main.add(new THREE.CylinderGeometry(rt, rb, h, seg), x, y + h / 2, z, c, r); return this; }
  ball(r0, x, y, z, c, det = 0) { this.main.add(new THREE.IcosahedronGeometry(r0, det), x, y, z, c); return this; }
  // Satteldach, First entlang "x" oder "z"
  roof(w, h, d, x, y, z, c, axis = 'x', over = 0.12, gable = null) {
    const L = (axis === 'x' ? w : d) / 2 + over, W = (axis === 'x' ? d : w) / 2 + over, t = 0.07;
    const quad = (a, b, e, f) => [...a, ...b, ...e, ...a, ...e, ...f];
    const drop = (h * over) / (W - over);
    const P = [];
    for (const s of [1, -1]) {
      const A = [-L, h, 0], B = [L, h, 0], C = [L, -drop, s * W], D = [-L, -drop, s * W];
      const up = (p) => [p[0], p[1] + t, p[2]];
      const f = s > 0 ? (a, b, e, g) => quad(a, g, e, b) : quad;
      P.push(...f(up(A), up(B), up(C), up(D)), ...f(D, C, B, A));
      P.push(...f(D, up(D), up(C), C), ...f(A, up(A), up(D), D), ...f(C, up(C), up(B), B));
    }
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(P, 3));
    const ry = axis === 'x' ? 0 : Math.PI / 2; this.main.add(g, x, y, z, c, { ry, mt: c === SOD ? MAT.gras : c === PATINA ? MAT.metall : MAT.schindel });
    if (fine) {
      this.main.add(new THREE.BoxGeometry(2 * L + 0.02, 0.05, 0.11), x, y + h + t, z, c === SOD ? 0x5d4232 : 0x3d4850, { ry, mt: MAT.metall });
      if (gable && W > 0.3) for (const e of [1, -1]) for (const s of [1, -1]) { const len = Math.hypot(W, h + drop), a = Math.atan2(h + drop, W), px = e * (L + 0.012), py = (h - drop) / 2 + t * 0.4, pz = (s * W) / 2, b = new THREE.BoxGeometry(0.035, 0.1, len); b.rotateX(s * a); this.main.add(b, x + (ry ? pz : px), y + py, z + (ry ? -px : pz), WHITE, { ry }); }
    }
    if (gable) {
      const G = [], l = L - over, w2 = W - over;
      G.push(l, 0, w2, l, 0, -w2, l, h, 0, -l, 0, -w2, -l, 0, w2, -l, h, 0);
      const k = new THREE.BufferGeometry(); k.setAttribute('position', new THREE.Float32BufferAttribute(G, 3));
      this.main.add(k, x, y, z, gable, { ry: axis === 'x' ? 0 : Math.PI / 2 });
    }
    return this;
  }
  // Fenster: side 'x+','x-','z+','z-', Rahmen weiß, Glas leuchtet nachts
  win(side, x, y, z, w = 0.2, h = 0.24, frame = WHITE, lite = false) {
    const sx = side[0] === 'x', s = side[1] === '+' ? 1 : -1;
    this.main.add(new THREE.BoxGeometry(sx ? 0.03 : w + 0.07, h + 0.07, sx ? w + 0.07 : 0.03), x, y, z, frame);
    this.glow.add(new THREE.BoxGeometry(sx ? 0.03 : w, h, sx ? w : 0.03), x + (sx ? s * 0.014 : 0), y, z + (sx ? 0 : s * 0.014), 0xffffff);
    if (fine && !lite) { // Sprossen und Fensterbank
      const X = x + (sx ? s * 0.03 : 0), Z = z + (sx ? 0 : s * 0.03); this.main.add(new THREE.BoxGeometry(sx ? 0.02 : 0.022, h, sx ? 0.022 : 0.02), X, y, Z, frame);
      if (h > 0.2) this.main.add(new THREE.BoxGeometry(sx ? 0.02 : w, 0.022, sx ? w : 0.02), X, y + h * 0.14, Z, frame);
      this.main.add(new THREE.BoxGeometry(sx ? 0.09 : w + 0.12, 0.03, sx ? w + 0.12 : 0.09), X, y - h / 2 - 0.045, Z, frame);
    }
    return this;
  }
  light(r, x, y, z) { this.glow.add(new THREE.IcosahedronGeometry(r, 1), x, y, z, 0xffffff); return this; }
  corners(w, h, d, x, y, z, c = WHITE) { for (const a of [-1, 1]) for (const b of [-1, 1]) this.box(0.07, h, 0.07, x + (a * w) / 2, y, z + (b * d) / 2, c); return this; }
  // Ausgaberutsche an der Vorderseite
  chute(s) { const x = s / 2; this.box(0.3, 0.26, 0.46, x - 0.17, 0, 0, IRON); this.box(0.06, 0.2, 0.34, x - 0.01, 0.05, 0, BLACK); this.box(0.34, 0.05, 0.54, x - 0.15, 0.26, 0, OCHRE); return this; }
  base(s, c = STONE2, h = 0.07) { this.box(s - 0.08, h, s - 0.08, 0, 0, 0, c); return this; }
  part(fn, x, y, z, axis, speed) { const g = new Geo(); const m = { main: g }; Object.setPrototypeOf(m, Model.prototype); m.glow = new Geo(); fn(m); this.parts.push({ geo: g.build(false), x, y, z, axis, speed }); return this; }
  done() { return { main: this.main.build(), glow: this.glow.p.length ? this.glow.build(false) : null, parts: this.parts, smoke: this.smoke }; }
}
const m = () => new Model();

function gear(g, r, t, c, n = 8) {
  g.cyl(r, r, t, 0, -t / 2, 0, c, 14);
  for (let i = 0; i < n; i++) { const a = (i / n) * 6.283; g.main.add(new THREE.BoxGeometry(r * 0.32, t, r * 0.36), Math.cos(a) * r * 1.08, 0, Math.sin(a) * r * 1.08, c, { ry: -a }); }
  return g;
}
const wheelV = (fn) => (p) => { fn(p); };
function crates(g, x, z, c = TIMBER) { g.box(0.26, 0.24, 0.26, x, 0.05, z, c).box(0.2, 0.2, 0.2, x + 0.05, 0.29, z - 0.02, c, { ry: 0.4 }); }

const H = {
  kontor: () => {
    const g = m().base(3, STONE);
    g.box(2.1, 0.95, 1.7, -0.1, 0.07, -0.25, RED).corners(2.1, 0.95, 1.7, -0.1, 0.07, -0.25).roof(2.1, 0.75, 1.7, -0.1, 1.02, -0.25, SLATE, 'x', 0.16, RED);
    g.box(0.8, 1.9, 0.8, 0.65, 0.07, 0.55, WHITE).box(0.92, 0.1, 0.92, 0.65, 1.97, 0.55, SLATE);
    g.cyl(0, 0.66, 0.8, 0.65, 2.05, 0.55, PATINA, 4, { ry: Math.PI / 4 }).cyl(0.03, 0.03, 0.5, 0.65, 2.75, 0.55, BRASS, 5);
    for (const x of [-0.8, -0.3, 0.2]) g.win('z+', x, 0.6, 0.61);
    for (const x of [-0.8, -0.2, 0.4]) g.win('z-', x, 0.6, -1.11);
    g.win('z+', 0.65, 1.5, 0.96, 0.26, 0.3).win('x+', 1.06, 1.5, 0.55, 0.26, 0.3).win('x-', -1.16, 0.6, -0.25, 0.3);
    g.box(0.3, 0.5, 0.05, 0.65, 0.07, 0.96, DARK);
    crates(g, -1.05, 1.05); crates(g, -0.6, 1.1, OCHRE); g.cyl(0.14, 0.14, 0.3, -0.2, 0.07, 1.15, DARK, 9);
    g.part((p) => { p.box(0.5, 0.26, 0.02, 0.27, 0, 0, WHITE).box(0.5, 0.09, 0.03, 0.27, 0.17, 0, RED).box(0.5, 0.08, 0.03, 0.27, 0, 0, PATINA); }, 0.65, 2.98, 0.55, 'flag', 1);
    return g;
  },
  lager: () => {
    const g = m().base(3, STONE);
    g.box(2.5, 1, 2.3, 0, 0.07, 0, 0xb5813f).corners(2.5, 1, 2.3, 0, 0.07, 0, DARK);
    g.roof(2.5, 0.8, 2.3, 0, 1.07, 0, SLATE, 'x', 0.14, 0xb5813f);
    for (const s of ['x+', 'x-']) { const k = s === 'x+' ? 1 : -1; g.box(0.05, 0.75, 0.9, k * 1.26, 0.07, 0, DARK).box(0.06, 0.05, 1, k * 1.27, 0.82, 0, WHITE).win(s, k * 1.26, 1.3, 0, 0.26, 0.26); }
    for (const k of [1, -1]) { g.box(0.9, 0.75, 0.05, 0, 0.07, k * 1.16, DARK).box(1, 0.05, 0.06, 0, 0.82, k * 1.17, WHITE); g.win(k > 0 ? 'z+' : 'z-', -0.85, 0.65, k * 1.16).win(k > 0 ? 'z+' : 'z-', 0.85, 0.65, k * 1.16); }
    g.box(0.35, 0.4, 0.35, 0, 1.75, 0, 0xb5813f).cyl(0, 0.34, 0.25, 0, 2.15, 0, SLATE, 4, { ry: Math.PI / 4 });
    return g;
  },
  kreuz: () => m().box(1, 0.1, 0.62, 0, 0, 0, IRON).box(0.62, 0.1, 1, 0, 0, 0, IRON).box(0.7, 0.44, 0.7, 0, 0, 0, STONE).box(0.8, 0.08, 0.8, 0, 0.44, 0, SLATE)
    .box(0.76, 0.3, 0.44, 0, 0.07, 0, BLACK).box(0.44, 0.3, 0.76, 0, 0.07, 0, BLACK).box(0.5, 0.03, 0.1, 0, 0.52, 0, OCHRE).box(0.1, 0.03, 0.5, 0, 0.52, 0, OCHRE),
  verteiler: () => { const g = m().box(1, 0.1, 0.62, 0, 0, 0, IRON).box(0.62, 0.1, 1, 0, 0, 0, IRON).box(0.72, 0.4, 0.72, 0, 0, 0, BLUE).box(0.8, 0.07, 0.8, 0, 0.4, 0, WHITE).box(0.78, 0.26, 0.42, 0, 0.09, 0, BLACK).box(0.42, 0.26, 0.78, 0, 0.09, 0, BLACK); g.part((p) => { for (let i = 0; i < 3; i++) p.box(0.32, 0.06, 0.1, Math.cos(i * 2.09) * 0.15, 0, -Math.sin(i * 2.09) * 0.15, OCHRE, { ry: i * 2.09 }); }, 0, 0.48, 0, 'y', 1.5); return g; },
  sortierer: () => m().box(1, 0.1, 0.62, 0, 0, 0, IRON).box(0.62, 0.1, 1, 0, 0, 0, IRON).box(0.72, 0.4, 0.72, 0, 0, 0, OCHRE).box(0.8, 0.07, 0.8, 0, 0.4, 0, WHITE).box(0.78, 0.26, 0.42, 0, 0.09, 0, BLACK).box(0.42, 0.26, 0.78, 0, 0.09, 0, BLACK).box(0.36, 0.05, 0.1, -0.04, 0.47, 0, RED).cyl(0, 0.17, 0.05, 0.2, 0.47, 0, RED, 3, { ry: Math.PI / 2 }),
  kran: () => {
    const g = m().box(0.7, 0.14, 0.7, 0, 0, 0, STONE2).box(0.4, 0.34, 0.4, 0, 0.14, 0, OCHRE).box(0.44, 0.05, 0.44, 0, 0.48, 0, DARK);
    g.part((p) => { p.box(0.12, 0.5, 0.12, 0, 0, 0, IRON).box(0.72, 0.09, 0.1, 0.24, 0.46, 0, OCHRE).box(0.14, 0.14, 0.16, -0.16, 0.44, 0, IRON).box(0.02, 0.26, 0.02, 0.52, 0.22, 0, BLACK).box(0.16, 0.07, 0.16, 0.52, 0.16, 0, IRON); }, 0, 0.5, 0, 'crane', 1);
    return g;
  },
  holzfaeller: () => {
    const g = m(); g.box(1.1, 0.62, 1, -0.3, 0, -0.3, TIMBER).roof(1.1, 0.5, 1, -0.3, 0.62, -0.3, SOD, 'z', 0.13, TIMBER);
    for (let i = 0; i < 3; i++) g.box(1.14, 0.03, 1.04, -0.3, 0.14 + i * 0.17, -0.3, DARK);
    g.win('z+', -0.3, 0.38, 0.21).box(0.05, 0.42, 0.24, 0.26, 0, -0.3, DARK);
    for (const [x, y, z] of [[-0.45, 0.1, 0.62], [-0.45, 0.1, 0.82], [-0.45, 0.27, 0.72]]) g.main.add(new THREE.CylinderGeometry(0.1, 0.1, 0.8, 7), x, y, z, 0x8a5a34, { rz: Math.PI / 2 });
    g.cyl(0.16, 0.19, 0.24, 0.35, 0, 0.55, DARK, 8).box(0.03, 0.36, 0.03, 0.35, 0.24, 0.55, TIMBER, { rz: 0.5 }).box(0.16, 0.1, 0.03, 0.27, 0.5, 0.55, STEEL, { rz: 0.5 });
    return g.chute(2);
  },
  fischerei: () => {
    const g = m(); g.box(1.8, 0.1, 1.8, 0, 0.02, 0, TIMBER); for (let i = -4; i < 5; i++) g.box(1.82, 0.02, 0.02, 0, 0.115, i * 0.2, DARK);
    // Tür, Steg und Trockengestell zeigen zum Wasser (-x), die Rutsche gibt hinten zum Land hin aus (+x)
    g.box(1, 0.65, 1.15, 0.22, 0.12, 0, RED).corners(1, 0.65, 1.15, 0.22, 0.12, 0).roof(1, 0.5, 1.15, 0.22, 0.77, 0, SLATE, 'x', 0.12, RED);
    g.box(0.04, 0.46, 0.28, -0.29, 0.12, 0.2, WHITE).box(0.05, 0.4, 0.21, -0.295, 0.12, 0.2, DARK).win('x-', -0.29, 0.5, -0.25, 0.26, 0.24).win('z+', 0.22, 0.48, 0.585).win('z-', 0.22, 0.48, -0.585);
    g.box(0.5, 0.08, 0.6, -1.12, 0.02, 0.45, TIMBER); for (const z of [0.2, 0.7]) g.cyl(0.05, 0.06, 0.95, -1.3, -0.65, z, DARK, 6);
    for (const z of [-0.8, 0]) g.box(0.05, 0.75, 0.05, -0.72, 0.1, z, DARK);
    g.box(0.04, 0.04, 0.9, -0.72, 0.8, -0.4, DARK);
    for (let i = 0; i < 4; i++) g.main.add(new THREE.ConeGeometry(0.05, 0.26, 4), -0.72, 0.64, -0.67 + i * 0.18, 0x9cbccb, { rx: Math.PI });
    g.cyl(0.13, 0.11, 0.26, -0.5, 0.12, 0.74, DARK, 9).cyl(0.13, 0.11, 0.26, 0.76, 0.12, 0.74, DARK, 9);
    return g.chute(2);
  },
  mine: () => {
    const g = m().base(2, 0x7c7468);
    for (const a of [-1, 1]) for (const b of [-1, 1]) g.main.add(new THREE.BoxGeometry(0.1, 1.5, 0.1), -0.2 + a * 0.3, 0.78, b * 0.3, DARK, { rz: a * 0.2, rx: -b * 0.2 });
    g.box(0.56, 0.08, 0.56, -0.2, 1.42, 0, TIMBER).box(0.62, 0.06, 0.62, -0.2, 0.7, 0, DARK);
    g.cyl(0.42, 0.5, 0.16, -0.2, 0.06, 0, STONE, 9).cyl(0.34, 0.34, 0.03, -0.2, 0.21, 0, COAL, 9);
    g.box(0.5, 0.5, 0.5, 0.55, 0.07, -0.62, RED).roof(0.5, 0.25, 0.5, 0.55, 0.57, -0.62, SLATE, 'x', 0.08, RED).win('x+', 0.81, 0.36, -0.62, 0.18, 0.18);
    g.part((p) => { p.main.add(new THREE.TorusGeometry(0.26, 0.045, 5, 14), 0, 0, 0, IRON); for (let i = 0; i < 3; i++) p.main.add(new THREE.BoxGeometry(0.5, 0.04, 0.04), 0, 0, 0, STEEL, { rz: (i * Math.PI) / 3 }); }, -0.2, 1.72, 0, 'z', 2.4);
    g.box(0.05, 0.34, 0.06, -0.2, 1.46, 0.12, DARK).box(0.05, 0.34, 0.06, -0.2, 1.46, -0.12, DARK);
    g.ball(0.17, -0.75, 0.16, 0.7, STONE2).ball(0.13, -0.5, 0.14, 0.8, STONE).ball(0.14, -0.8, 0.13, -0.75, STONE2);
    return g.chute(2);
  },
  farm: () => {
    const g = m(); g.box(2.9, 0.05, 2.9, 0, 0, 0, 0x7a5a38);
    for (let i = 0; i < 6; i++) { g.box(2.6, 0.22, 0.2, 0, 0.05, 0.05 + i * 0.26, i % 2 ? 0xe0b23f : 0xd2a033); }
    g.box(1.3, 0.75, 0.9, -0.6, 0.05, -0.85, RED).corners(1.3, 0.75, 0.9, -0.6, 0.05, -0.85).roof(1.3, 0.55, 0.9, -0.6, 0.8, -0.85, SLATE, 'x', 0.13, RED);
    g.box(0.44, 0.5, 0.04, -0.6, 0.05, -0.39, WHITE).win('z+', -1.05, 0.5, -0.4, 0.16, 0.18).win('x+', 0.06, 0.5, -0.85);
    g.cyl(0.3, 0.3, 1.1, 0.75, 0.05, -0.95, CREAM, 10).cyl(0, 0.36, 0.3, 0.75, 1.15, -0.95, PATINA, 10);
    return g.chute(3);
  },
  schaeferei: () => {
    const g = m(); g.box(2.9, 0.04, 2.9, 0, 0, 0, 0x8fae55);
    for (const [x, z, a] of [[0, 1.4, 0], [-1.4, 0, 1], [0, -1.4, 0]]) for (const y of [0.18, 0.36]) g.box(a ? 0.05 : 2.8, 0.05, a ? 2.8 : 0.05, x, y, z, WHITE);
    for (let i = 0; i < 6; i++) { const p = -1.4 + i * 0.56; g.box(0.07, 0.46, 0.07, p, 0, 1.4, WHITE).box(0.07, 0.46, 0.07, p, 0, -1.4, WHITE).box(0.07, 0.46, 0.07, -1.4, 0, p, WHITE); }
    g.box(1.2, 0.6, 0.9, 0.5, 0.04, -0.75, TIMBER).roof(1.2, 0.5, 0.9, 0.5, 0.64, -0.75, SOD, 'x', 0.13, TIMBER).box(0.4, 0.42, 0.04, 0.5, 0.04, -0.29, DARK);
    for (const [x, z, r] of [[-0.8, 0.5, 0.3], [-0.2, 0.9, 1.8], [-0.7, -0.6, 2.6], [0.4, 0.45, -0.6]]) {
      g.main.add(new THREE.IcosahedronGeometry(0.2, 1), x, 0.32, z, 0xf4f0e6); g.main.add(new THREE.BoxGeometry(0.14, 0.13, 0.12), x + Math.cos(r) * 0.22, 0.38, z - Math.sin(r) * 0.22, BLACK, { ry: r });
      for (const a of [-1, 1]) for (const b of [-1, 1]) g.box(0.04, 0.18, 0.04, x + a * 0.09, 0, z + b * 0.08, BLACK);
    }
    return g.chute(3);
  },
  tiefbohrer: () => {
    const g = m().base(3, STONE2, 0.12);
    for (const a of [-1, 1]) for (const b of [-1, 1]) g.main.add(new THREE.BoxGeometry(0.13, 3, 0.13), -0.2 + a * 0.5, 1.5, b * 0.5, RED, { rz: a * 0.2, rx: -b * 0.2 });
    for (const y of [0.7, 1.4, 2.1]) { const w = 1.5 - y * 0.42; for (const k of [-1, 1]) g.box(w, 0.07, 0.07, -0.2, y, (k * w) / 2, WHITE).box(0.07, 0.07, w, -0.2 + (k * w) / 2, y, 0, WHITE); }
    g.box(0.5, 0.3, 0.5, -0.2, 2.85, 0, OCHRE).cyl(0.6, 0.7, 0.2, -0.2, 0.1, 0, IRON, 12);
    g.box(0.8, 0.7, 0.8, 0.9, 0.12, -0.95, BLUE).box(0.86, 0.08, 0.86, 0.9, 0.82, -0.95, WHITE).win('x+', 1.31, 0.55, -0.95, 0.4, 0.2);
    g.cyl(0.25, 0.25, 0.8, -1.1, 0.12, 1, STEEL, 10).cyl(0.25, 0.25, 0.8, -0.55, 0.12, 1.1, STEEL, 10);
    g.part((p) => { p.cyl(0.09, 0.09, 2.5, 0, -1.3, 0, STEEL, 6); for (let i = 0; i < 5; i++) p.box(0.42, 0.05, 0.1, 0, -1.2 + i * 0.28, 0, IRON, { ry: i * 0.7 }); }, -0.2, 1.6, 0, 'y', 7);
    return g.chute(3);
  },
  saegewerk: () => {
    const g = m().base(2, TIMBER, 0.08);
    g.box(1.2, 0.7, 0.8, -0.2, 0.08, -0.5, RED).corners(1.2, 0.7, 0.8, -0.2, 0.08, -0.5).roof(1.2, 0.42, 0.8, -0.2, 0.78, -0.5, SLATE, 'x', 0.12, RED).win('x-', -0.81, 0.48, -0.5).win('z-', -0.2, 0.48, -0.91, 0.5, 0.2);
    for (const x of [-0.75, 0.35]) g.box(0.07, 0.72, 0.07, x, 0.08, 0.75, DARK);
    g.main.add(new THREE.BoxGeometry(1.45, 0.06, 1), -0.2, 0.83, 0.38, SLATE, { rx: 0.16 });
    g.box(1.2, 0.26, 0.3, -0.2, 0.08, 0.35, DARK); g.main.add(new THREE.CylinderGeometry(0.1, 0.1, 0.7, 7), -0.45, 0.42, 0.35, 0x8a5a34, { rz: Math.PI / 2 });
    g.part((p) => { p.main.add(new THREE.CylinderGeometry(0.24, 0.24, 0.02, 12), 0, 0, 0, STEEL, { rx: Math.PI / 2 }); for (let i = 0; i < 12; i++) p.main.add(new THREE.BoxGeometry(0.07, 0.07, 0.022), Math.cos(i * 0.5236) * 0.23, Math.sin(i * 0.5236) * 0.23, 0, STEEL, { rz: i * 0.5236 + 0.5 }); }, 0.1, 0.36, 0.35, 'z', 12);
    return g.chute(2);
  },
  steinmetz: () => {
    const g = m().base(2, STONE, 0.08);
    g.box(1.1, 0.7, 0.9, -0.3, 0.08, -0.4, STONE).roof(1.1, 0.45, 0.9, -0.3, 0.78, -0.4, 0x7d5140, 'z', 0.12, STONE).win('z+', -0.3, 0.5, 0.06, 0.26);
    for (let i = 0; i < 9; i++) g.box(0.24, 0.1, 0.04, -0.75 + (i % 3) * 0.42, 0.16 + ((i / 3) | 0) * 0.2, 0.06, STONE2);
    for (const [x, y, z] of [[-0.7, 0.08, 0.7], [-0.4, 0.08, 0.7], [-0.55, 0.3, 0.7], [-0.1, 0.08, 0.75]]) g.box(0.26, 0.2, 0.26, x, y, z, 0xc6cbca);
    g.cyl(0.04, 0.04, 0.9, 0.45, 0.08, 0.6, DARK, 5);
    g.part((p) => { p.box(0.5, 0.06, 0.08, -0.12, -0.03, 0, DARK).box(0.14, 0.24, 0.16, -0.38, -0.14, 0, IRON); }, 0.45, 0.85, 0.6, 'hammer', 5);
    g.box(0.3, 0.32, 0.3, 0.08, 0.08, 0.6, STONE2);
    return g.chute(2);
  },
  schmelze: () => {
    const g = m().base(2, STONE2, 0.08);
    g.cyl(0.42, 0.62, 1.15, -0.25, 0.08, -0.15, 0x9a5a45, 10).cyl(0.46, 0.46, 0.09, -0.25, 1.23, -0.15, STONE2, 10).cyl(0.2, 0.27, 0.8, -0.25, 1.3, -0.15, 0x8a4c3a, 8).cyl(0.23, 0.23, 0.07, -0.25, 2.1, -0.15, STONE2, 8);
    for (const y of [0.35, 0.75]) g.cyl(0.62 - y * 0.13, 0.63 - y * 0.13, 0.06, -0.25, y, -0.15, IRON, 10);
    g.glow.add(new THREE.BoxGeometry(0.06, 0.24, 0.3), 0.29, 0.3, -0.15, 0xff9a55); g.box(0.1, 0.08, 0.44, 0.28, 0.44, -0.15, STONE2);
    g.box(0.5, 0.4, 0.5, 0.55, 0.08, 0.62, RED).roof(0.5, 0.22, 0.5, 0.55, 0.48, 0.62, SLATE, 'x', 0.07, RED);
    g.box(0.6, 0.22, 0.4, -0.45, 0.08, 0.72, DARK).ball(0.15, -0.55, 0.32, 0.72, COAL).ball(0.13, -0.32, 0.31, 0.7, COAL).ball(0.12, -0.45, 0.33, 0.82, COAL);
    g.smoke = [-0.25, 2.2, -0.15]; return g.chute(2);
  },
  werkstatt: () => {
    const g = m().base(2, STONE, 0.08);
    g.box(1.5, 0.75, 1.5, -0.12, 0.08, 0, OCHRE).corners(1.5, 0.75, 1.5, -0.12, 0.08, 0).roof(1.5, 0.5, 1.5, -0.12, 0.83, 0, SLATE, 'z', 0.12, OCHRE);
    g.win('z+', -0.5, 0.52, 0.76).win('z+', 0.22, 0.52, 0.76).win('z-', -0.5, 0.52, -0.76).win('z-', 0.22, 0.52, -0.76).win('x-', -0.88, 0.52, 0, 0.5, 0.26);
    g.box(0.18, 0.7, 0.18, -0.6, 1, -0.4, 0x8a4c3a);
    g.part((p) => gear(p, 0.26, 0.08, BRASS), 0.67, 0.98, 0, 'gx', 1.2);
    g.smoke = [-0.6, 1.75, -0.4]; return g.chute(2);
  },
  muehle: () => {
    const g = m().base(2, STONE, 0.08);
    g.cyl(0.46, 0.66, 1.35, -0.1, 0.08, 0, WHITE, 8).cyl(0.52, 0.52, 0.1, -0.1, 1.43, 0, DARK, 8).cyl(0.05, 0.54, 0.5, -0.1, 1.53, 0, SLATE, 8);
    g.win('z+', -0.1, 0.95, 0.56, 0.16, 0.2).win('x-', -0.64, 0.95, 0, 0.16, 0.2).box(0.3, 0.5, 0.06, -0.1, 0.08, 0.62, DARK);
    g.part((p) => { for (let i = 0; i < 4; i++) { const a = (i * Math.PI) / 2; p.main.add(new THREE.BoxGeometry(0.05, 0.95, 0.05), Math.sin(a) * 0.0 - Math.sin(a) * 0.45, Math.cos(a) * 0.45, 0, DARK, { rz: a }); p.main.add(new THREE.BoxGeometry(0.24, 0.72, 0.02), -Math.sin(a) * 0.55 + Math.cos(a) * 0.12, Math.cos(a) * 0.55 + Math.sin(a) * 0.12, 0, CREAM, { rz: a }); } p.main.add(new THREE.CylinderGeometry(0.08, 0.08, 0.14, 8), 0, 0, 0, IRON, { rx: Math.PI / 2 }); }, -0.1, 1.6, 0.66, 'z', 1.1);
    g.box(0.3, 0.24, 0.24, 0.55, 0.08, 0.6, CREAM).box(0.26, 0.2, 0.22, 0.55, 0.32, 0.62, CREAM, { ry: 0.4 });
    return g.chute(2);
  },
  baeckerei: () => {
    const g = m().base(2, STONE, 0.08);
    g.box(1.45, 0.78, 1.3, -0.12, 0.08, -0.12, CREAM).corners(1.45, 0.78, 1.3, -0.12, 0.08, -0.12, RED).roof(1.45, 0.55, 1.3, -0.12, 0.86, -0.12, 0xa3503a, 'x', 0.12, CREAM);
    g.box(0.34, 1.3, 0.34, -0.55, 0.3, -0.4, 0x8a4c3a).win('z+', -0.5, 0.55, 0.54, 0.3).box(0.26, 0.5, 0.05, 0.05, 0.08, 0.54, DARK).win('z-', -0.12, 0.55, -0.78, 0.4);
    for (let i = 0; i < 5; i++) g.main.add(new THREE.BoxGeometry(0.16, 0.03, 0.34), -0.66 + i * 0.16, 0.8, 0.68, i % 2 ? RED : WHITE, { rx: 0.45 });
    g.box(0.05, 0.4, 0.05, 0.6, 0.08, 0.72, DARK); g.main.add(new THREE.TorusGeometry(0.12, 0.04, 5, 10), 0.6, 0.58, 0.72, BRASS);
    g.smoke = [-0.55, 1.7, -0.4]; return g.chute(2);
  },
  weberei: () => {
    const g = m().base(2, STONE, 0.08);
    g.box(1.4, 0.75, 1.1, -0.15, 0.08, -0.25, 0x4d7f94).corners(1.4, 0.75, 1.1, -0.15, 0.08, -0.25).roof(1.4, 0.5, 1.1, -0.15, 0.83, -0.25, SLATE, 'x', 0.12, 0x4d7f94);
    g.win('z+', -0.5, 0.52, 0.31).win('z+', 0.2, 0.52, 0.31).win('z-', -0.15, 0.52, -0.81, 0.6);
    for (const x of [-0.8, -0.1, 0.55]) g.box(0.05, 0.6, 0.05, x, 0.08, 0.75, DARK);
    g.box(1.4, 0.03, 0.03, -0.12, 0.66, 0.75, DARK);
    [0xb8433a, OCHRE, 0xf1ece0, 0xb8433a].forEach((c, i) => g.box(0.26, 0.4, 0.03, -0.63 + i * 0.32 + (i > 1 ? 0.05 : 0), 0.26, 0.75, c));
    return g.chute(2);
  },
  fabrik: () => {
    const g = m().base(3, STONE2, 0.1);
    g.box(2.4, 1.05, 2.5, -0.2, 0.1, 0, 0x9c4a3a).box(2.46, 0.08, 2.56, -0.2, 1.12, 0, WHITE);
    for (let i = 0; i < 3; i++) { // Sheddach
      const z = -0.83 + i * 0.83, P = [-1.2, 0, 0.41, 1.2, 0, 0.41, 1.2, 0.5, 0.41, -1.2, 0, 0.41, 1.2, 0.5, 0.41, -1.2, 0.5, 0.41, -1.2, 0.5, 0.41, 1.2, 0.5, 0.41, 1.2, 0, -0.42, -1.2, 0.5, 0.41, 1.2, 0, -0.42, -1.2, 0, -0.42, 1.2, 0, 0.41, 1.2, 0, -0.42, 1.2, 0.5, 0.41, -1.2, 0, -0.42, -1.2, 0, 0.41, -1.2, 0.5, 0.41];
      const k = new THREE.BufferGeometry(); k.setAttribute('position', new THREE.Float32BufferAttribute(P, 3)); g.main.add(k, -0.2, 1.2, z, SLATE);
      for (let j = 0; j < 4; j++) g.glow.add(new THREE.BoxGeometry(0.46, 0.3, 0.02), -1.07 + j * 0.58, 1.44, z + 0.415, 0xffffff);
    }
    for (let i = 0; i < 4; i++) g.win('z+', -1.07 + i * 0.58, 0.68, 1.26, 0.34, 0.4).win('z-', -1.07 + i * 0.58, 0.68, -1.26, 0.34, 0.4);
    for (const z of [-0.8, 0, 0.8]) g.win('x-', -1.41, 0.68, z, 0.36, 0.4);
    g.cyl(0.15, 0.22, 2.3, 1.2, 0.1, -1.15, 0x8a4c3a, 8).cyl(0.18, 0.18, 0.08, 1.2, 2.4, -1.15, STONE2, 8).cyl(0.2, 0.2, 0.6, 1.25, 0.1, 1.05, STEEL, 10).cyl(0.06, 0.2, 0.15, 1.25, 0.7, 1.05, STEEL, 10);
    g.part((p) => { gear(p, 0.34, 0.09, BRASS, 10); }, 1.04, 1.0, 0.1, 'gx', 1.4);
    g.part((p) => { gear(p, 0.2, 0.09, STEEL, 7); }, 1.05, 1.0, 0.68, 'gx', -2.2);
    g.smoke = [1.2, 2.6, -1.15]; return g.chute(3);
  },
  elektroofen: () => {
    const g = m().base(2, STONE2, 0.08);
    g.box(1.3, 0.9, 1.3, -0.2, 0.08, 0, STEEL).box(1.38, 0.08, 1.38, -0.2, 0.98, 0, WHITE).box(1.38, 0.08, 1.38, -0.2, 0.3, 0, BLUE);
    for (const z of [-0.36, 0, 0.36]) { g.cyl(0.1, 0.1, 0.5, -0.2, 1.06, z, 0x3c4248, 8).cyl(0.13, 0.13, 0.05, -0.2, 1.3, z, BRASS, 8); g.light(0.06, -0.2, 1.62, z); }
    g.glow.add(new THREE.BoxGeometry(0.04, 0.26, 0.6), 0.46, 0.58, 0, 0xffa860); g.glow.add(new THREE.BoxGeometry(0.7, 0.1, 0.03), -0.2, 0.62, 0.66, 0xffa860); g.glow.add(new THREE.BoxGeometry(0.7, 0.1, 0.03), -0.2, 0.62, -0.66, 0xffa860);
    return g.chute(2);
  },
  haus0: () => {
    const g = m(); g.box(1.3, 0.12, 1.2, -0.1, 0, 0, STONE2).box(1.2, 0.62, 1.1, -0.1, 0.1, 0, RED).corners(1.2, 0.62, 1.1, -0.1, 0.1, 0).roof(1.2, 0.6, 1.1, -0.1, 0.72, 0, SOD, 'z', 0.14, RED);
    g.box(0.05, 0.44, 0.24, 0.51, 0.1, 0.1, WHITE).box(0.16, 0.08, 0.34, 0.6, 0, 0.1, STONE).win('x+', 0.5, 0.45, -0.28).win('x-', -0.7, 0.45, 0, 0.24).win('z+', -0.1, 0.45, 0.55).win('z-', -0.1, 0.45, -0.55).win('z+', -0.1, 0.98, 0.55, 0.14, 0.16);
    g.box(0.16, 0.5, 0.16, -0.4, 0.95, -0.25, STONE); g.box(0.4, 0.3, 0.3, 0.55, 0, 0.75, DARK);
    g.smoke = [-0.4, 1.5, -0.25]; return g;
  },
  haus1: () => {
    const g = m(); g.box(1.6, 0.14, 1.4, -0.1, 0, 0, STONE2).box(1.5, 1, 1.3, -0.1, 0.12, 0, OCHRE).corners(1.5, 1, 1.3, -0.1, 0.12, 0).box(1.54, 0.05, 1.34, -0.1, 0.62, 0, WHITE).roof(1.5, 0.6, 1.3, -0.1, 1.12, 0, SLATE, 'x', 0.14, OCHRE);
    g.box(0.05, 0.42, 0.24, 0.66, 0.12, 0, BLUE).box(0.2, 0.1, 0.4, 0.76, 0, 0, STONE);
    for (const y of [0.42, 0.88]) { for (const x of [-0.55, -0.1, 0.35]) g.win('z+', x, y, 0.65, 0.18, 0.22).win('z-', x, y, -0.65, 0.18, 0.22); g.win('x-', -0.86, y, -0.3, 0.18, 0.22).win('x-', -0.86, y, 0.3, 0.18, 0.22).win('x+', 0.66, y, -0.4, 0.18, 0.22).win('x+', 0.66, y, 0.4, 0.18, 0.22); }
    g.win('x+', 0.66, 1.32, 0, 0.18, 0.18).box(0.2, 0.5, 0.2, -0.5, 1.4, -0.2, 0x8a4c3a);
    g.smoke = [-0.5, 2, -0.2]; return g;
  },
  haus2: () => {
    const g = m(); g.box(1.8, 0.14, 1.7, 0, 0, 0, STONE).box(1.6, 1.5, 1.5, 0, 0.12, 0, 0x5d8ca3).corners(1.6, 1.5, 1.5, 0, 0.12, 0);
    for (const y of [0.6, 1.08]) g.box(1.66, 0.05, 1.56, 0, y, 0, WHITE);
    g.box(1.76, 0.1, 1.66, 0, 1.62, 0, WHITE).roof(1.6, 0.5, 1.5, 0, 1.7, 0, 0x7d3b31, 'x', 0.1, 0x5d8ca3);
    for (const y of [0.38, 0.86, 1.36]) { for (const x of [-0.5, 0, 0.5]) g.win('z+', x, y, 0.75, 0.2, 0.24).win('z-', x, y, -0.75, 0.2, 0.24); for (const z of [-0.45, 0.45]) g.win('x+', 0.8, y, z, 0.2, 0.24).win('x-', -0.8, y, z, 0.2, 0.24); }
    g.box(0.3, 0.05, 0.5, 0.92, 0.98, 0, WHITE).box(0.03, 0.2, 0.5, 1.05, 0.98, 0, IRON).box(0.05, 0.44, 0.26, 0.81, 0.12, 0, RED).win('x+', 0.8, 1.36, 0, 0.2, 0.24);
    g.box(0.2, 0.6, 0.2, 0.4, 1.9, -0.3, 0x8a4c3a).box(0.2, 0.6, 0.2, -0.5, 1.9, 0.2, 0x8a4c3a);
    g.smoke = [0.4, 2.6, -0.3]; return g;
  },
  haus3: () => {
    const g = m(); g.box(1.9, 0.16, 1.9, 0, 0, 0, STONE).box(1.6, 2.1, 1.6, 0, 0.14, 0, WHITE);
    for (const y of [0.62, 1.12, 1.62]) g.box(1.68, 0.06, 1.68, 0, y, 0, BRASS);
    g.box(1.8, 0.1, 1.8, 0, 2.24, 0, SLATE).cyl(0.75, 1.18, 0.5, 0, 2.34, 0, PATINA, 4, { ry: Math.PI / 4 }).box(1, 0.05, 1, 0, 2.84, 0, WHITE);
    g.cyl(0.32, 0.32, 0.4, 0, 2.88, 0, WHITE, 10).cyl(0.02, 0.38, 0.34, 0, 3.28, 0, PATINA, 10);
    for (const y of [0.38, 0.88, 1.38, 1.9]) { for (const x of [-0.5, 0, 0.5]) { g.win('z+', x, y, 0.8, 0.24, 0.28, SLATE).win('z-', x, y, -0.8, 0.24, 0.28, SLATE).win('x-', -0.8, y, x, 0.24, 0.28, SLATE); if (x || y > 0.5) g.win('x+', 0.8, y, x, 0.24, 0.28, SLATE); } }
    g.box(0.06, 0.46, 0.3, 0.82, 0.14, 0, BLUE).box(0.3, 0.05, 0.6, 0.92, 0.66, 0, BRASS);
    return g;
  },
  markt: () => {
    const g = m(); g.box(1.94, 0.06, 1.94, 0, 0, 0, 0xc4b9a0);
    for (let i = 0; i < 4; i++) for (let j = 0; j < 4; j++) if ((i + j) % 2) g.box(0.46, 0.02, 0.46, -0.72 + i * 0.48, 0.055, -0.72 + j * 0.48, 0xb0a48b);
    const stall = (x, z, c, goods) => { for (const a of [-1, 1]) for (const b of [-1, 1]) g.box(0.04, 0.6, 0.04, x + a * 0.33, 0.06, z + b * 0.22, DARK); g.box(0.7, 0.26, 0.4, x, 0.06, z, TIMBER); for (let i = 0; i < 5; i++) g.main.add(new THREE.BoxGeometry(0.165, 0.04, 0.6), x - 0.33 + i * 0.165, 0.7, z, i % 2 ? WHITE : c, { rx: 0.18 }); for (let i = 0; i < 4; i++) g.ball(0.07, x - 0.24 + i * 0.16, 0.36, z + 0.05, goods); };
    stall(-0.5, -0.55, RED, 0xd9a441); stall(0.5, -0.55, BLUE, 0x9cbccb); stall(-0.5, 0.55, 0x4f8a4a, 0xb8433a);
    g.cyl(0.26, 0.3, 0.2, 0.5, 0.06, 0.5, STONE, 8).cyl(0.2, 0.2, 0.03, 0.5, 0.24, 0.5, 0x4d9ab0, 8).cyl(0.05, 0.05, 0.5, 0.5, 0.2, 0.5, STONE, 6);
    return g;
  },
  schule: () => {
    const g = m().base(3, 0xb9ad93, 0.06);
    g.box(2.3, 0.95, 1.4, -0.1, 0.06, -0.4, OCHRE).corners(2.3, 0.95, 1.4, -0.1, 0.06, -0.4).roof(2.3, 0.65, 1.4, -0.1, 1.01, -0.4, 0x7d3b31, 'x', 0.14, OCHRE);
    for (const x of [-0.95, -0.5, 0.3, 0.75]) g.win('z+', x, 0.58, 0.3, 0.26, 0.4).win('z-', x, 0.58, -1.1, 0.26, 0.4);
    g.box(0.34, 0.56, 0.05, -0.1, 0.06, 0.31, BLUE).box(0.4, 0.7, 0.4, -0.1, 1.45, -0.4, WHITE).cyl(0, 0.36, 0.5, -0.1, 2.15, -0.4, PATINA, 4, { ry: Math.PI / 4 }).light(0.07, -0.1, 1.95, -0.18);
    g.box(0.06, 0.5, 0.06, 0.7, 0.06, 0.95, DARK).box(0.06, 0.5, 0.06, 1.2, 0.06, 0.95, DARK).box(0.56, 0.05, 0.05, 0.95, 0.54, 0.95, DARK).box(0.22, 0.03, 0.12, 0.95, 0.22, 0.95, RED);
    g.box(0.7, 0.05, 0.2, -0.8, 0.2, 0.95, TIMBER, { rz: 0.2 }).box(0.1, 0.16, 0.2, -0.8, 0.06, 0.95, DARK);
    return g;
  },
  bad: () => {
    const g = m().base(3, STONE, 0.08);
    g.box(1.9, 0.9, 1.9, -0.3, 0.08, -0.3, WHITE).box(2, 0.1, 2, -0.3, 0.98, -0.3, PATINA); g.main.add(new THREE.SphereGeometry(0.8, 12, 6, 0, 6.3, 0, 1.57), -0.3, 1.06, -0.3, PATINA); g.cyl(0.05, 0.05, 0.3, -0.3, 1.8, -0.3, BRASS, 6);
    for (const x of [-0.9, -0.3, 0.3]) g.win('z+', x, 0.55, 0.66, 0.24, 0.42).win('x+', 0.66, 0.55, x, 0.24, 0.42).win('x-', -1.26, 0.55, x, 0.24, 0.42);
    g.box(0.8, 0.12, 2.4, 1, 0.08, 0.1, 0xd8d2c0).box(0.6, 0.05, 2.1, 1, 0.17, 0.1, 0x62c0c9).box(1.6, 0.12, 0.7, -0.3, 0.08, 1.05, 0xd8d2c0).box(1.4, 0.05, 0.5, -0.3, 0.17, 1.05, 0x62c0c9);
    g.smoke = [0.9, 0.3, 0.2]; return g;
  },
  theater: () => {
    const g = m().base(3, STONE, 0.1);
    g.box(2.2, 1.3, 2.4, -0.25, 0.1, 0, 0x8d3344).box(2.3, 0.12, 2.5, -0.25, 1.4, 0, CREAM).box(1.2, 0.7, 1.6, -0.6, 1.5, 0, 0x8d3344).box(1.3, 0.1, 1.7, -0.6, 2.2, 0, CREAM);
    for (let i = 0; i < 5; i++) g.cyl(0.09, 0.1, 1.05, 1.08, 0.2, -0.96 + i * 0.48, CREAM, 8);
    g.box(0.5, 0.12, 2.3, 1.05, 0.1, 0, CREAM).box(0.55, 0.12, 2.4, 1.05, 1.25, 0, CREAM).roof(0.45, 0.45, 2.3, 1.02, 1.37, 0, CREAM, 'x', 0.05, CREAM);
    for (const z of [-0.72, -0.24, 0.24, 0.72]) g.win('x+', 0.86, 0.62, z, 0.24, 0.6, BRASS);
    for (const x of [-0.95, -0.4, 0.2]) g.win('z+', x, 0.75, 1.21, 0.26, 0.5, BRASS).win('z-', x, 0.75, -1.21, 0.26, 0.5, BRASS);
    g.light(0.09, 1.35, 0.55, 1.2).light(0.09, 1.35, 0.55, -1.2).box(0.04, 0.4, 0.04, 1.35, 0.1, 1.2, BLACK).box(0.04, 0.4, 0.04, 1.35, 0.1, -1.2, BLACK);
    return g;
  },
  akademie: () => {
    const g = m().base(3, STONE, 0.08);
    g.box(2.2, 1, 1.5, 0, 0.08, -0.4, 0x4a6f86).corners(2.2, 1, 1.5, 0, 0.08, -0.4).roof(2.2, 0.55, 1.5, 0, 1.08, -0.4, SLATE, 'x', 0.13, 0x4a6f86);
    for (const x of [-0.8, -0.3, 0.3, 0.8]) g.win('z+', x, 0.6, 0.35, 0.24, 0.42).win('z-', x, 0.6, -1.15, 0.24, 0.42);
    g.cyl(0.5, 0.54, 1.3, 0.75, 0.08, 0.75, WHITE, 12).cyl(0.56, 0.56, 0.08, 0.75, 1.38, 0.75, BRASS, 12); g.win('x+', 1.27, 0.8, 0.75, 0.22, 0.3).win('z+', 0.75, 0.8, 1.27, 0.22, 0.3);
    g.part((p) => { p.main.add(new THREE.SphereGeometry(0.5, 12, 6, 0, 6.3, 0, 1.57), 0, 0, 0, PATINA); p.main.add(new THREE.BoxGeometry(0.3, 0.3, 0.14), 0.36, 0.28, 0, BLACK, { rz: 0.7 }); p.main.add(new THREE.CylinderGeometry(0.08, 0.1, 0.6, 8), 0.42, 0.42, 0, BRASS, { rz: -0.9 }); }, 0.75, 1.46, 0.75, 'y', 0.25);
    g.box(0.5, 0.06, 0.5, -0.7, 0.08, 0.95, 0x8fae55).cyl(0.03, 0.03, 0.3, -0.7, 0.08, 0.95, DARK, 5).ball(0.2, -0.7, 0.5, 0.95, 0x5f8f45);
    return g;
  },
  hafen: () => {
    const g = m(); g.box(2.96, 0.14, 2.96, 0, 0.02, 0, TIMBER); for (let i = -7; i < 8; i++) g.box(2.97, 0.02, 0.02, 0, 0.155, i * 0.2, DARK);
    g.box(1.7, 0.95, 1.1, -0.5, 0.16, -0.75, RED).corners(1.7, 0.95, 1.1, -0.5, 0.16, -0.75).roof(1.7, 0.6, 1.1, -0.5, 1.11, -0.75, SLATE, 'x', 0.14, RED);
    for (const x of [-1, -0.5, 0]) g.win('z+', x, 0.65, -0.19).win('z-', x, 0.65, -1.31);
    g.box(0.16, 1.7, 0.16, 0.95, 0.16, 0.7, IRON);
    g.part((p) => { p.box(1.5, 0.12, 0.12, 0.45, 0, 0, OCHRE).box(0.26, 0.24, 0.24, -0.3, -0.06, 0, IRON).box(0.02, 0.6, 0.02, 1.1, -0.6, 0, BLACK).box(0.3, 0.26, 0.3, 1.1, -0.85, 0, TIMBER); }, 0.95, 1.9, 0.7, 'sway', 0.5);
    crates(g, -1.1, 0.4); crates(g, -0.7, 0.9, OCHRE); g.box(0.3, 0.26, 0.3, -0.1, 0.16, 0.5, BLUE);
    for (const [x, z] of [[-1.35, 1.35], [0, 1.35], [1.35, 1.35], [1.35, -1.35]]) g.cyl(0.08, 0.09, 0.4, x, 0.02, z, DARK, 7);
    g.light(0.08, 1.35, 0.75, -1.35).box(0.04, 0.5, 0.04, 1.35, 0.2, -1.35, BLACK);
    return g;
  },
  mast: () => { const g = m(); g.cyl(0.05, 0.08, 1.9, 0, 0, 0, DARK, 6).box(0.08, 0.07, 0.8, 0, 1.6, 0, DARK).box(0.24, 0.1, 0.24, 0, 0, 0, STONE2); for (const z of [-0.34, 0.34]) g.cyl(0.04, 0.05, 0.12, 0, 1.67, z, 0xdfeee8, 6); return g; },
  wasserrad: () => {
    const g = m(); g.box(1.8, 0.1, 1.8, 0, 0, 0, STONE2).box(0.9, 0.75, 1.2, -0.45, 0.1, 0, TIMBER).roof(0.9, 0.45, 1.2, -0.45, 0.85, 0, SOD, 'z', 0.12, TIMBER).win('z+', -0.45, 0.5, 0.61).win('x-', -0.91, 0.5, 0, 0.3);
    g.box(0.1, 0.8, 0.14, 0.95, 0.1, 0, DARK);
    g.part((p) => { for (const x of [-0.17, 0.17]) p.main.add(new THREE.TorusGeometry(0.62, 0.045, 4, 14), x, 0, 0, DARK, { ry: Math.PI / 2 }); for (let i = 0; i < 10; i++) { const a = (i / 10) * 6.283; p.main.add(new THREE.BoxGeometry(0.36, 0.03, 0.2), 0, Math.cos(a) * 0.62, Math.sin(a) * 0.62, TIMBER, { rx: -a + 1.57 }); if (i % 2) p.main.add(new THREE.BoxGeometry(0.04, 1.2, 0.05), 0, 0, 0, DARK, { rx: a }); } p.main.add(new THREE.CylinderGeometry(0.06, 0.06, 0.9, 6), -0.1, 0, 0, IRON, { rz: 1.57 }); }, 0.6, 0.62, 0, 'x', 1.1);
    return g;
  },
  windrad: () => {
    const g = m(); g.cyl(0.6, 0.75, 0.16, 0, 0, 0, STONE, 10).cyl(0.09, 0.24, 3.6, 0, 0.1, 0, WHITE, 10).cyl(0.17, 0.18, 0.2, 0, 0.9, 0, RED, 10).box(0.3, 0.28, 0.6, 0, 3.6, -0.05, WHITE).box(0.24, 0.4, 0.04, 0, 0.14, 0.26, BLUE);
    g.part((p) => { for (let i = 0; i < 3; i++) { const a = (i * 2 * Math.PI) / 3; p.main.add(new THREE.BoxGeometry(0.17, 1.35, 0.04), -Math.sin(a) * 0.72, Math.cos(a) * 0.72, 0, WHITE, { rz: a }); p.main.add(new THREE.BoxGeometry(0.175, 0.22, 0.045), -Math.sin(a) * 1.25, Math.cos(a) * 1.25, 0, RED, { rz: a }); } p.main.add(new THREE.ConeGeometry(0.13, 0.26, 8), 0, 0, 0.08, RED, { rx: Math.PI / 2 }); }, 0, 3.74, 0.32, 'z', 2.2);
    return g;
  },
  kraftwerk: () => {
    const g = m().base(3, STONE2, 0.1);
    g.box(2.3, 1.2, 1.6, -0.2, 0.1, -0.5, 0x9c4a3a).box(2.36, 0.1, 1.66, -0.2, 1.3, -0.5, WHITE).roof(2.3, 0.45, 1.6, -0.2, 1.4, -0.5, SLATE, 'x', 0.05, 0x9c4a3a);
    for (const x of [-1, -0.45, 0.1, 0.6]) g.win('z+', x, 0.78, 0.31, 0.26, 0.55).win('z-', x, 0.78, -1.31, 0.26, 0.55);
    for (const x of [-0.8, 0.1]) g.cyl(0.18, 0.3, 2.9, x, 0.1, 0.9, 0x8a4c3a, 10).cyl(0.22, 0.22, 0.1, x, 2.95, 0.9, STONE2, 10).cyl(0.245, 0.255, 0.14, x, 1.7, 0.9, WHITE, 10);
    g.main.add(new THREE.CylinderGeometry(0.3, 0.3, 0.9, 12), 0.95, 0.45, 0.9, STEEL, { rx: 1.57 });
    g.part((p) => { p.main.add(new THREE.TorusGeometry(0.34, 0.06, 6, 14), 0, 0, 0, RED, { ry: Math.PI / 2 }); for (let i = 0; i < 3; i++) p.main.add(new THREE.BoxGeometry(0.05, 0.66, 0.05), 0, 0, 0, RED, { rx: (i * Math.PI) / 3 }); }, 1.06, 0.6, -0.5, 'x', 4);
    g.smoke = [-0.8, 3.1, 0.9]; g.smoke2 = [0.1, 3.1, 0.9]; return g;
  },
  geothermie: () => {
    const g = m().base(2, STONE, 0.1); g.cyl(0.55, 0.62, 0.5, -0.2, 0.1, -0.2, STEEL, 12); g.main.add(new THREE.SphereGeometry(0.55, 12, 6, 0, 6.3, 0, 1.57), -0.2, 0.6, -0.2, WHITE);
    g.box(0.6, 0.6, 0.7, 0.6, 0.1, 0.5, PATINA).box(0.66, 0.07, 0.76, 0.6, 0.7, 0.5, WHITE).win('x+', 0.91, 0.45, 0.5, 0.3);
    g.main.add(new THREE.TorusGeometry(0.3, 0.07, 6, 10, 3.14), 0.35, 0.4, -0.2, BRASS); for (const x of [-0.6, -0.2]) g.cyl(0.12, 0.14, 1, x, 0.1, 0.7, STEEL, 8);
    g.smoke = [-0.6, 1.2, 0.7]; g.smoke2 = [-0.2, 1.2, 0.7]; return g;
  },
  weg: () => { const g = m(); g.box(1, 0.04, 1, 0, 0, 0, 0xa79c86); for (const [x, z, w, d] of [[-0.25, -0.3, 0.44, 0.3], [0.24, -0.3, 0.42, 0.32], [-0.3, 0.05, 0.32, 0.3], [0.14, 0.05, 0.5, 0.3], [-0.16, 0.36, 0.56, 0.22], [0.32, 0.36, 0.28, 0.22]]) g.box(w, 0.03, d, x, 0.03, z, 0xc9bfa9); return g; },
  blumen: () => { const g = m(); g.box(0.86, 0.1, 0.86, 0, 0, 0, STONE).box(0.76, 0.05, 0.76, 0, 0.07, 0, 0x6d4d34); const c = [0xe2574c, 0xf2c14e, 0xf4efe3, 0x9a6fc4, 0xec8fa4]; for (let i = 0; i < 16; i++) { const x = -0.27 + (i % 4) * 0.18, z = -0.27 + ((i / 4) | 0) * 0.18; g.box(0.03, 0.14, 0.03, x, 0.1, z, 0x4f8a4a).ball(0.075, x, 0.27, z, c[(i * 7 + ((i / 4) | 0)) % 5]); } return g; },
  baum: () => { const g = m(); g.cyl(0.05, 0.07, 0.9, 0, 0, 0, 0xeeeae0, 6).box(0.13, 0.03, 0.13, 0, 0.3, 0, BLACK).box(0.12, 0.03, 0.12, 0, 0.55, 0, BLACK).ball(0.38, 0, 1.15, 0, 0x8db04c, 1).ball(0.28, 0.2, 0.92, 0.1, 0x7da142, 1).ball(0.25, -0.18, 1.45, -0.05, 0x9fc05a, 1); return g; },
  bank: () => m().box(0.7, 0.03, 0.8, 0, 0, 0, 0xb9ad93).box(0.26, 0.05, 0.76, 0, 0.2, 0, TIMBER).box(0.05, 0.26, 0.76, -0.15, 0.25, 0, TIMBER).box(0.22, 0.2, 0.05, 0, 0, 0.3, IRON).box(0.22, 0.2, 0.05, 0, 0, -0.3, IRON),
  laterne: () => m().cyl(0.09, 0.12, 0.1, 0, 0, 0, STONE2, 8).cyl(0.03, 0.04, 1.05, 0, 0.1, 0, BLACK, 6).box(0.22, 0.03, 0.22, 0, 1.12, 0, BLACK).light(0.1, 0, 1.26, 0).cyl(0.02, 0.17, 0.12, 0, 1.36, 0, BLACK, 4, { ry: Math.PI / 4 }),
  brunnen: () => { const g = m(); g.box(1.94, 0.05, 1.94, 0, 0, 0, 0xc4b9a0).cyl(0.75, 0.8, 0.26, 0, 0.04, 0, STONE, 12).cyl(0.66, 0.66, 0.03, 0, 0.28, 0, 0x5fb4c6, 12).cyl(0.1, 0.14, 0.6, 0, 0.2, 0, STONE, 8).cyl(0.34, 0.16, 0.12, 0, 0.75, 0, STONE, 10).cyl(0.29, 0.29, 0.03, 0, 0.86, 0, 0x9fdbe4, 10).cyl(0.05, 0.07, 0.24, 0, 0.86, 0, STONE, 6).ball(0.1, 0, 1.16, 0, PATINA, 1); g.smoke = [0, 1, 0]; return g; },
  maibaum: () => { const g = m(); g.cyl(0.05, 0.06, 2.6, 0, 0, 0, WHITE, 6).cyl(0.2, 0.24, 0.12, 0, 0, 0, STONE2, 8).box(0.06, 0.06, 1, 0, 2, 0, SOD); for (let i = 0; i < 5; i++) g.cyl(0.062, 0.062, 0.12, 0, 0.3 + i * 0.36, 0, i % 2 ? BLUE : RED, 6); for (const z of [-0.42, 0.42]) { g.main.add(new THREE.TorusGeometry(0.17, 0.045, 5, 10), 0, 1.78, z, 0x5f8f45); g.box(0.02, 0.4, 0.04, 0, 1.22, z, RED).box(0.02, 0.32, 0.04, 0.02, 1.3, z + 0.06, OCHRE); } g.ball(0.1, 0, 2.66, 0, OCHRE, 1); return g; },
};
// Nordlichtwerk wächst in fünf Abschnitten
for (let st = 0; st <= 5; st++) H['nordlicht' + st] = () => {
  const g = m().base(5, STONE, 0.16);
  if (st < 5) { for (const [a, b] of [[-1, -1], [1, -1], [-1, 1], [1, 1]]) { g.box(0.1, 1.6 + st * 1.3, 0.1, a * 1.9, 0.1, b * 1.9, TIMBER); } for (let y = 1; y < 1.6 + st * 1.3; y += 1) for (const k of [-1, 1]) g.box(3.8, 0.06, 0.06, 0, y, k * 1.9, TIMBER).box(0.06, 0.06, 3.8, k * 1.9, y, 0, TIMBER); crates(g, 2, 0.6); }
  if (st >= 1) { g.cyl(1.7, 2, 0.6, 0, 0.16, 0, 0x8b979b, 12).cyl(1.45, 1.6, 0.3, 0, 0.76, 0, STONE, 12); for (let i = 0; i < 6; i++) g.box(0.3, 0.8, 0.3, Math.cos(i * 1.047) * 1.8, 0.16, Math.sin(i * 1.047) * 1.8, STONE2, { ry: -i * 1.047 }); }
  if (st >= 2) { g.cyl(0.75, 1.15, 3.4, 0, 1, 0, WHITE, 12); for (const y of [1.8, 2.7, 3.6]) g.cyl(1.17 - (y - 1) * 0.118, 1.19 - (y - 1) * 0.118, 0.14, 0, y, 0, RED, 12); for (let i = 0; i < 4; i++) { const a = i * 1.571; g.glow.add(new THREE.BoxGeometry(0.05, 0.5, 0.26), Math.cos(a) * 0.96, 2.4, Math.sin(a) * 0.96, 0xffffff, { ry: -a }); } }
  if (st >= 3) { g.cyl(1.15, 0.8, 0.4, 0, 4.4, 0, PATINA, 12).cyl(1.2, 1.2, 0.1, 0, 4.8, 0, BRASS, 12); for (let i = 0; i < 3; i++) { const a = i * 2.09 + 0.5; g.box(0.7, 0.6, 0.5, Math.cos(a) * 1.7, 0.7, Math.sin(a) * 1.7, BLUE, { ry: -a }); } g.part((p) => gear(p, 0.7, 0.12, BRASS, 12), 0, 1.25, 1.55, 'gz', 0.8); }
  if (st >= 4) { for (let i = 0; i < 8; i++) { const a = i * 0.785; g.box(0.07, 1.2, 0.07, Math.cos(a) * 0.95, 4.9, Math.sin(a) * 0.95, BRASS); } g.glow.add(new THREE.CylinderGeometry(0.5, 0.5, 1.1, 8), 0, 5.45, 0, 0xb8fff0); g.cyl(0.1, 1.15, 0.7, 0, 6.1, 0, PATINA, 12).cyl(0.03, 0.04, 0.9, 0, 6.7, 0, BRASS, 6); }
  if (st >= 5) { g.part((p) => { for (let i = 0; i < 2; i++) p.main.add(new THREE.TorusGeometry(1.5, 0.05, 5, 28), 0, 0, 0, BRASS, { rx: 1.57 + (i ? 0.4 : -0.4) }); }, 0, 5.4, 0, 'y', 0.9); }
  return g;
};

addModels(H, { m, gear, crates }); addGuestModels(H, { m });

// Bänder: Kasten (Rahmen) und Lauffläche mit Laufrichtung in der Textur
export function beltGeo(kind, tier) {
  const rail = [0x6b5640, 0x4d7f94, 0x9c3a2c, 0x9a854f][tier], g = new Geo(), W = 0.36, H0 = 0.2;
  const pos = [], uv = [];
  if (kind === 'I') {
    for (const s of [-1, 1]) g.add(new THREE.BoxGeometry(1, 0.13, 0.08), 0, H0 - 0.02, s * (W + 0.03), rail);
    for (const x of [-0.3, 0.3]) for (const s of [-1, 1]) g.add(new THREE.BoxGeometry(0.08, H0 - 0.05, 0.07), x, (H0 - 0.05) / 2, s * W, 0x4a4038);
    pos.push(-0.5, H0, W, 0.5, H0, W, 0.5, H0, -W, -0.5, H0, W, 0.5, H0, -W, -0.5, H0, -W);
    uv.push(0, 0, 1, 0, 1, 1, 0, 0, 1, 1, 0, 1);
  } else { // Eingang von -x, Ausgang nach +z (R) oder -z (L)
    const s = kind === 'R' ? 1 : -1, N = 6, cx = -0.5, cz = 0.5 * s;
    const pt = (r, a) => [cx + Math.sin(a) * r, cz - Math.cos(a) * r * s];
    for (let i = 0; i < N; i++) {
      const a = (i / N) * 1.5708, b = ((i + 1) / N) * 1.5708, u0 = i / N, u1 = (i + 1) / N;
      const [ax, az] = pt(0.5 - W, a), [bx, bz] = pt(0.5 + W, a), [dx, dz] = pt(0.5 - W, b), [ex, ez] = pt(0.5 + W, b);
      const q = s > 0 ? [ax, az, u0, 0, dx, dz, u1, 0, ex, ez, u1, 1, ax, az, u0, 0, ex, ez, u1, 1, bx, bz, u0, 1] : [ax, az, u0, 0, ex, ez, u1, 1, dx, dz, u1, 0, ax, az, u0, 0, bx, bz, u0, 1, ex, ez, u1, 1];
      for (let k = 0; k < 24; k += 4) { pos.push(q[k], H0, q[k + 1]); uv.push(q[k + 2], q[k + 3]); }
      const mid = (a + b) / 2;
      for (const r of [0.5 + W + 0.03, 0.5 - W - 0.03]) { const [x, z] = pt(r, mid); g.add(new THREE.BoxGeometry(r * 0.29 + 0.02, 0.13, 0.08), x, H0 - 0.02, z, rail, { ry: -mid * s }); }
    }
    for (const a of [0.4, 1.17]) for (const r of [0.5 + W, 0.5 - W]) { const [x, z] = pt(r, a); g.add(new THREE.BoxGeometry(0.07, H0 - 0.05, 0.07), x, (H0 - 0.05) / 2, z, 0x4a4038); }
  }
  const top = new THREE.BufferGeometry();
  top.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); top.setAttribute('uv', new THREE.Float32BufferAttribute(uv, 2)); top.computeVertexNormals();
  return { frame: g.build(false), top };
}

// Waren, etwa 0,3 Felder groß, Unterkante bei 0
const box = (g, w, h, d, x, y, z, c, r) => g.add(new THREE.BoxGeometry(w, h, d), x, y + h / 2, z, c, r);
const I = {
  log: (g, c) => { for (const [y, z] of [[0.07, -0.08], [0.07, 0.08], [0.2, 0]]) g.add(new THREE.CylinderGeometry(0.075, 0.075, 0.34, 7), 0, y, z, c, { rz: 1.571 }).add(new THREE.CylinderGeometry(0.06, 0.06, 0.345, 7), 0, y, z, 0xd9b98a, { rz: 1.571 }); },
  lump: (g, c) => { g.add(new THREE.IcosahedronGeometry(0.13, 0), -0.05, 0.11, 0.04, c).add(new THREE.IcosahedronGeometry(0.1, 0), 0.1, 0.08, -0.06, c, { ry: 1 }).add(new THREE.IcosahedronGeometry(0.08, 0), 0.08, 0.07, 0.1, c, { ry: 2 }); },
  ingot: (g, c) => { for (const [x, y, z] of [[0, 0, -0.08], [0, 0, 0.08], [0, 0.09, 0]]) box(g, 0.3, 0.085, 0.14, x, y, z, c); },
  plank: (g, c) => { for (let i = 0; i < 3; i++) box(g, 0.36, 0.045, 0.24, 0, i * 0.055, 0, i % 2 ? c : 0xbf8d54, { ry: i % 2 ? 0.06 : 0 }); },
  block: (g, c) => box(g, 0.28, 0.2, 0.26, 0, 0, 0, c),
  sack: (g, c) => { g.add(new THREE.CylinderGeometry(0.1, 0.15, 0.2, 8), 0, 0.1, 0, c).add(new THREE.CylinderGeometry(0.09, 0.05, 0.07, 8), 0, 0.23, 0, c).add(new THREE.CylinderGeometry(0.065, 0.065, 0.025, 8), 0, 0.2, 0, 0x8a5a34); },
  fish: (g, c) => { for (const [z, y] of [[-0.07, 0.05], [0.08, 0.05]]) { g.add(new THREE.OctahedronGeometry(0.09), 0, y, z, c); g.add(new THREE.BoxGeometry(0.2, 0.08, 0.06), 0, y, z, c).add(new THREE.ConeGeometry(0.07, 0.1, 4), -0.15, y, z, 0x6c93aa, { rz: -1.571 }); } box(g, 0.02, 0.02, 0.02, 0.07, 0.08, 0.11, 0x222222); },
  wheat: (g, c) => { for (let i = 0; i < 6; i++) g.add(new THREE.ConeGeometry(0.045, 0.3, 5), Math.cos(i * 1.05) * 0.06, 0.16, Math.sin(i * 1.05) * 0.06, c, { rz: -Math.cos(i * 1.05) * 0.35, rx: Math.sin(i * 1.05) * 0.35 }); g.add(new THREE.CylinderGeometry(0.075, 0.075, 0.04, 8), 0, 0.12, 0, 0xa8432f); },
  puff: (g, c) => g.add(new THREE.IcosahedronGeometry(0.13, 1), -0.04, 0.12, 0, c).add(new THREE.IcosahedronGeometry(0.1, 1), 0.1, 0.1, 0.05, c).add(new THREE.IcosahedronGeometry(0.09, 1), 0.05, 0.12, -0.09, c),
  loaf: (g, c) => { for (const z of [-0.08, 0.08]) { g.add(new THREE.CapsuleGeometry(0.075, 0.16, 3, 7), 0, 0.075, z, c, { rz: 1.571 }); for (const x of [-0.06, 0.04]) box(g, 0.02, 0.02, 0.1, x, 0.135, z, 0xf0d6a4, { ry: 0.4 }); } },
  roll: (g, c) => { for (const [y, z] of [[0.08, -0.09], [0.08, 0.09]]) g.add(new THREE.CylinderGeometry(0.085, 0.085, 0.32, 10), 0, y, z, c, { rz: 1.571 }).add(new THREE.CylinderGeometry(0.03, 0.03, 0.34, 6), 0, y, z, 0xf4efe3, { rz: 1.571 }); },
  can: (g, c) => { for (const [x, z] of [[-0.09, -0.06], [0.09, -0.06], [0, 0.09]]) g.add(new THREE.CylinderGeometry(0.08, 0.08, 0.17, 10), x, 0.085, z, 0xb9c2c8).add(new THREE.CylinderGeometry(0.083, 0.083, 0.1, 10), x, 0.085, z, c); },
  lamp: (g, c) => { g.add(new THREE.CylinderGeometry(0.05, 0.05, 0.1, 8), 0, 0.05, 0, 0x8b949b).add(new THREE.IcosahedronGeometry(0.11, 1), 0, 0.2, 0, c); },
  radio: (g, c) => { box(g, 0.32, 0.22, 0.16, 0, 0, 0, c); g.add(new THREE.CylinderGeometry(0.07, 0.07, 0.02, 12), -0.06, 0.12, 0.085, 0xe9dcc0, { rx: 1.571 }); box(g, 0.05, 0.05, 0.02, 0.1, 0.14, 0.085, 0xc99a3c); box(g, 0.05, 0.05, 0.02, 0.1, 0.05, 0.085, 0xc99a3c); },
  pane: (g, c) => { for (let i = 0; i < 3; i++) box(g, 0.28, 0.26, 0.025, 0, 0, -0.09 + i * 0.09, i % 2 ? 0xc9eef4 : c); box(g, 0.32, 0.04, 0.26, 0, 0, 0, 0xa8764a); },
  gear: (g, c) => { const k = { cyl: (a, b, h, x, y, z, cc, s) => g.add(new THREE.CylinderGeometry(a, b, h, s), x, y + h / 2, z, cc), main: g }; for (const y of [0.05, 0.14]) { g.add(new THREE.CylinderGeometry(0.12, 0.12, 0.07, 12), 0, y, 0, c); for (let i = 0; i < 8; i++) { const a = i * 0.785 + y * 3; g.add(new THREE.BoxGeometry(0.05, 0.07, 0.055), Math.cos(a) * 0.135, y, Math.sin(a) * 0.135, c, { ry: -a }); } } g.add(new THREE.CylinderGeometry(0.04, 0.04, 0.2, 8), 0, 0.1, 0, 0x3b4248); },
  coil: (g, c) => { g.add(new THREE.CylinderGeometry(0.12, 0.12, 0.03, 12), 0, 0.02, 0, 0x8a5a34).add(new THREE.CylinderGeometry(0.095, 0.095, 0.16, 12), 0, 0.1, 0, c).add(new THREE.CylinderGeometry(0.12, 0.12, 0.03, 12), 0, 0.19, 0, 0x8a5a34); },
  gearbox: (g, c) => { box(g, 0.26, 0.18, 0.2, 0, 0, 0, c); g.add(new THREE.CylinderGeometry(0.08, 0.08, 0.05, 10), 0, 0.1, 0.12, 0xc99a3c, { rx: 1.571 }).add(new THREE.CylinderGeometry(0.03, 0.03, 0.38, 6), 0, 0.1, 0, 0xb8c2ca, { rz: 1.571 }); },
  motor: (g, c) => { g.add(new THREE.CylinderGeometry(0.11, 0.11, 0.26, 10), 0, 0.13, 0, c, { rz: 1.571 }); for (let i = 0; i < 3; i++) g.add(new THREE.CylinderGeometry(0.12, 0.12, 0.02, 10), -0.08 + i * 0.08, 0.13, 0, 0xe08c4e, { rz: 1.571 }); g.add(new THREE.CylinderGeometry(0.03, 0.03, 0.42, 6), 0, 0.13, 0, 0xc6ccd2, { rz: 1.571 }); box(g, 0.22, 0.03, 0.2, 0, 0, 0, 0x3b4248); },
  chip: (g, c) => { box(g, 0.32, 0.04, 0.26, 0, 0, 0, c); box(g, 0.1, 0.06, 0.1, -0.05, 0.04, 0, 0x26302c); box(g, 0.05, 0.08, 0.05, 0.1, 0.04, 0.07, 0xc99a3c); box(g, 0.05, 0.05, 0.05, 0.1, 0.04, -0.06, 0xa9dfe8); for (let i = 0; i < 4; i++) box(g, 0.02, 0.045, 0.24, -0.13 + i * 0.03, 0.002, 0, 0xe08c4e); },
  battery: (g, c) => { for (const x of [-0.08, 0.08]) { g.add(new THREE.CylinderGeometry(0.07, 0.07, 0.2, 10), x, 0.1, 0, c).add(new THREE.CylinderGeometry(0.072, 0.072, 0.06, 10), x, 0.17, 0, 0xc99a3c).add(new THREE.CylinderGeometry(0.03, 0.03, 0.04, 8), x, 0.22, 0, 0xc6ccd2); } },
  crystal: (g, c) => { for (const [x, z, h, r] of [[0, 0, 0.32, 0], [0.09, 0.05, 0.22, -0.35], [-0.08, 0.05, 0.2, 0.35], [0, -0.09, 0.2, 0]]) g.add(new THREE.ConeGeometry(0.06, h, 5), x, h / 2, z, c, { rz: r }); },
  lens: (g, c) => { g.add(new THREE.TorusGeometry(0.12, 0.025, 6, 14), 0, 0.15, 0, 0xc99a3c, { ry: 0.5 }); const s = new THREE.SphereGeometry(0.11, 10, 6); s.scale(1, 1, 0.35); g.add(s, 0, 0.15, 0, c, { ry: 0.5 }); box(g, 0.16, 0.03, 0.12, 0, 0, 0, 0x5d4232); },
  core: (g, c) => { g.add(new THREE.OctahedronGeometry(0.12), 0, 0.17, 0, c); for (const r of [0.6, -0.6]) g.add(new THREE.TorusGeometry(0.15, 0.015, 5, 16), 0, 0.17, 0, 0xc99a3c, { rx: 1.571 + r }); },
  paper: (g, c) => { box(g, 0.28, 0.03, 0.22, 0, 0, 0, 0x2f6c8c); box(g, 0.26, 0.03, 0.2, 0, 0.03, 0, c, { ry: 0.1 }); g.add(new THREE.CylinderGeometry(0.035, 0.035, 0.28, 7), 0, 0.1, -0.02, c, { rz: 1.571, ry: 0.4 }); box(g, 0.02, 0.02, 0.2, 0.1, 0.06, 0.02, 0xa63d2d, { ry: 0.6 }); },
  gauge: (g, c) => { g.add(new THREE.CylinderGeometry(0.13, 0.13, 0.08, 14), 0, 0.15, 0, c, { rx: 1.2 }).add(new THREE.CylinderGeometry(0.1, 0.1, 0.085, 14), 0, 0.153, 0.005, 0xf4efe3, { rx: 1.2 }).add(new THREE.BoxGeometry(0.02, 0.02, 0.09), 0.02, 0.18, 0.045, 0xa63d2d, { rx: -0.4, ry: 0.6 }); box(g, 0.2, 0.05, 0.14, 0, 0, 0, 0x5d4232); },
  proto: (g, c) => { box(g, 0.28, 0.12, 0.22, 0, 0, 0, c); g.add(new THREE.CylinderGeometry(0.06, 0.08, 0.12, 8), -0.06, 0.18, 0, 0xc99a3c).add(new THREE.IcosahedronGeometry(0.05, 1), 0.08, 0.16, 0.03, 0xe2574c); box(g, 0.03, 0.16, 0.03, 0.08, 0.1, -0.06, 0xc6ccd2); },
  vial: (g, c) => { for (const x of [-0.09, 0, 0.09]) { g.add(new THREE.CylinderGeometry(0.035, 0.035, 0.22, 7), x, 0.14, 0, c).add(new THREE.CylinderGeometry(0.028, 0.028, 0.05, 6), x, 0.27, 0, 0x8a5a34); } box(g, 0.3, 0.05, 0.12, 0, 0, 0, 0xa8764a); box(g, 0.3, 0.03, 0.12, 0, 0.13, 0, 0xa8764a); },
};
const SHAPE = { holz: 'log', stein: 'lump', eisenerz: 'lump', kupfererz: 'lump', kohle: 'lump', sand: 'sack', kristall: 'crystal', fisch: 'fish', getreide: 'wheat', wolle: 'puff', mehl: 'sack', brot: 'loaf', stoff: 'roll', konserve: 'can', lampe: 'lamp', radio: 'radio', bretter: 'plank', quader: 'block', glas: 'pane', beton: 'block', stahl: 'ingot', eisen: 'ingot', kupfer: 'ingot', zahnrad: 'gear', draht: 'coil', getriebe: 'gearbox', motor: 'motor', schaltkreis: 'chip', akku: 'battery', linse: 'lens', kern: 'core', skizze: 'paper', messgeraet: 'gauge', prototyp: 'proto', probe: 'vial' };

Object.assign(I, SHAPES2); Object.assign(SHAPE, SHAPE2);

export function itemGeo(k) { if (!cache['i' + k]) { const g = new Geo(); I[SHAPE[k]](g, ITEMS[k].c); cache['i' + k] = g.build(false); } return cache['i' + k]; }
// Schlüssel: Haus mit Stufe, Bauwerk mit Abschnitt, Betrieb mit Ausbaustufe ("mine^2")
export const modelKey = (type, e, stage) => (type === 'haus' ? 'haus' + (e?.tier || 0) : BUILDINGS[type]?.monument ? type + (stage ?? PROJ_MAX[type]) : e?.lvl ? type + '^' + e.lvl : type);
const PROJ_MAX = { nordlicht: 5, leuchtturm: 3, luftwerft: 5, sternwarte: 6, oper: 4 };
export function model(key) { if (!cache[key]) { const [t, n] = key.split('^'), g = H[t](); if (n) upgrade(g, BUILDINGS[t].s, +n); cache[key] = g.done(); } return cache[key]; }
export const modelKeys = Object.keys(H);

// Natur
export function treeGeo(kind, geo, x, z, s, tint, rnd) {
  const c = (h) => col.set(h).lerp(tint.c, tint.f).getHex(), L = { mt: MAT.laub }, W = { mt: MAT.holz }, sh = 0.9 + ((rnd * 7.3) % 1) * 0.2, k = (h) => c(col.set(h).multiplyScalar(sh).getHex());
  if (kind === 3) { // Birke
    geo.add(new THREE.CylinderGeometry(0.03 * s, 0.05 * s, 0.9 * s, 5, 1, true), x, 0.45 * s, z, c(0xe4e0d4), { mt: 0 });
    for (const [r, dx, y, dz, h] of [[0.33, 0, 0.92, 0, 0x86a648], [0.25, 0.17, 1.12, 0.08, 0x9ab955], [0.22, -0.16, 1.18, -0.08, 0x92b250], [0.2, 0.02, 1.42, 0.02, 0xa7c362]]) { const g = new THREE.IcosahedronGeometry(r * s, 0); g.scale(1, 0.86, 1); geo.add(g, x + dx * s, y * s, z + dz * s, k(h), { ry: rnd * 9 + y * 5, mt: MAT.laub }); }
    return;
  }
  const g1 = kind === 1 ? 0x345c42 : 0x426d3d, g2 = kind === 1 ? 0x4f8058 : 0x64934f, N = fine ? 5 : 3, H = (kind === 1 ? 1.9 : 1.65) * s;
  geo.add(new THREE.CylinderGeometry(0.045 * s, 0.07 * s, 0.32 * s, 5, 1, true), x, 0.16 * s, z, c(0x6d4d34), W);
  for (let i = 0; i < N; i++) { const t = i / N, r = 0.46 * s * (1 - t * 0.78), h = (H * 1.55) / (N + 1), g = new THREE.ConeGeometry(r, h, 7, 1, true), p = g.attributes.position; for (let j = 8; j < p.count; j++) { const q = 0.84 + (((j * 13 + i * 7 + ((rnd * 97) | 0)) % 7) / 7) * 0.32; p.setXYZ(j, p.getX(j) * q, p.getY(j) - (q - 1) * 0.16 * s, p.getZ(j) * q); } p.setXYZ(p.count - 1, p.getX(8), p.getY(8), p.getZ(8)); geo.add(g, x, 0.26 * s + h / 2 + t * (H - h * 0.75), z, k(col.set(g1).lerp(new THREE.Color(g2), t).getHex()), { ry: rnd * 6 + i * 1.3, ...L }); }
}
export { Geo };

// Ein Feld Steg auf Pfählen, Oberkante auf Bodenhöhe
export function deckGeo() {
  const g = new Geo();
  for (let i = 0; i < 4; i++) g.add(new THREE.BoxGeometry(1, 0.07, 0.235), 0, -0.025, -0.375 + i * 0.25, i % 2 ? 0x8a5a34 : 0x7f5a37);
  for (const x of [-0.42, 0.42]) { g.add(new THREE.BoxGeometry(0.09, 0.1, 1), x, -0.1, 0, 0x5d4232); for (const z of [-0.38, 0.38]) g.add(new THREE.CylinderGeometry(0.06, 0.07, 1.1, 6), x, -0.65, z, 0x5d4232); }
  return g.build(false);
}
export function shipGeo() {
  const g = m(), P = [];
  const L = [[-1.3, 0.42], [-1.1, 0.5], [0.5, 0.5], [1.5, 0]];
  const hull = (y0, y1, k, c) => { P.length = 0; for (let i = 0; i < 3; i++) for (const s of [1, -1]) { const [x0, w0] = L[i], [x1, w1] = L[i + 1]; const a = [x0 * 0.94, y0, w0 * k * s], b = [x1 * 0.9, y0, w1 * k * s], d = [x1, y1, w1 * s], e = [x0, y1, w0 * s]; P.push(...(s > 0 ? [...a, ...b, ...d, ...a, ...d, ...e] : [...a, ...d, ...b, ...a, ...e, ...d])); } P.push(-1.22, y0, 0.42 * k, -1.3, y1, 0.42, -1.3, y1, -0.42, -1.22, y0, 0.42 * k, -1.3, y1, -0.42, -1.22, y0, -0.42 * k); const b = new THREE.BufferGeometry(); b.setAttribute('position', new THREE.Float32BufferAttribute(P, 3)); g.main.add(b, 0, 0, 0, c); };
  hull(-0.2, 0.35, 0.7, 0x2f4d5e); hull(0.35, 0.48, 1, WHITE);
  g.box(2.1, 0.04, 0.8, -0.25, 0.4, 0, TIMBER).box(0.7, 0.4, 0.6, -0.8, 0.44, 0, RED).box(0.76, 0.06, 0.66, -0.8, 0.84, 0, WHITE).cyl(0.12, 0.14, 0.45, -0.9, 0.9, 0, OCHRE, 8);
  g.cyl(0.03, 0.04, 1.5, 0.3, 0.44, 0, DARK, 5).box(0.03, 0.03, 0.9, 0.3, 1.5, 0, DARK).box(0.02, 0.6, 0.8, 0.33, 0.88, 0, CREAM); crates(g, 0.65, 0); g.box(0.3, 0.26, 0.3, 0, 0.44, 0.1, BLUE); g.win('x+', -0.44, 0.66, 0, 0.3, 0.16);
  return g.done();
}
export function manGeo() { const g = new Geo(); g.add(new THREE.CylinderGeometry(0.055, 0.085, 0.2, 6), 0, 0.13, 0, 0xffffff).add(new THREE.IcosahedronGeometry(0.06, 1), 0, 0.29, 0, 0xffffff); return g.build(false); }
export function gullGeo() {
  const g = new Geo(); g.add(new THREE.ConeGeometry(0.035, 0.24, 5), 0, 0, 0, WHITE, { rz: 1.571 });
  for (const s of [1, -1]) { const w = (a, y0, y1, z0, z1, c) => { const k = new THREE.BufferGeometry(); k.setAttribute('position', new THREE.Float32BufferAttribute([0.05 - a, y0, s * z0, -0.05 - a, y0, s * z0, -0.09 - a * 2, y1, s * z1, 0.05 - a, y0, s * z0, -0.09 - a * 2, y1, s * z1, -0.03 - a * 2, y1, s * z1], 3)); g.add(k, 0, 0, 0, c); }; w(0, 0.01, 0.07, 0.02, 0.17, 0xf1f3f3); w(0.035, 0.07, 0.04, 0.17, 0.3, 0x9aa5ab); }
  return g.build(false);
}
