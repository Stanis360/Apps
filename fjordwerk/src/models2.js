// Modelle der Kapitel zwei bis vier: Öl, Luftfahrt, Sterne.
import * as THREE from '../vendor/three.module.min.js';

const RED = 0xa63d2d, OCHRE = 0xdba53f, WHITE = 0xf4efe3, SLATE = 0x4a5863, TIMBER = 0xa8764a, DARK = 0x5d4232, STONE = 0xa3abac, STONE2 = 0x858f92, SOD = 0x77994b,
  PATINA = 0x5fa695, IRON = 0x5a646c, STEEL = 0x8fa3b1, BRASS = 0xc99a3c, BLUE = 0x2f6c8c, CREAM = 0xe9dcc0, BLACK = 0x33393f, BRICK = 0x9c4a3a, PIPE = 0xb9c4ca, SOLAR = 0x27457f, HEDGE = 0x4f8a4a;
const P2 = Math.PI / 2;
const dome = (r) => new THREE.SphereGeometry(r, 14, 6, 0, 6.3, 0, P2);
const tank = (g, r, h, x, z, c = PIPE, y = 0.08) => { g.cyl(r, r, h, x, y, z, c, 12).cyl(r * 0.35, r, r * 0.35, x, y + h, z, c, 12); for (const k of [0.3, 0.72]) g.cyl(r + 0.02, r + 0.02, 0.05, x, y + h * k, z, IRON, 12); return g; };
const lying = (g, r, l, x, y, z, c, alongX = true) => { g.main.add(new THREE.CapsuleGeometry(r, l, 3, 10), x, y, z, c, alongX ? { rz: P2 } : { rx: P2 }); return g; };
const pipe = (g, l, x, y, z, axis = 'x', c = PIPE, r = 0.05) => { g.main.add(new THREE.CylinderGeometry(r, r, l, 7), x, y, z, c, axis === 'x' ? { rz: P2 } : axis === 'z' ? { rx: P2 } : {}); return g; };
const fence = (g, w, z0, c = WHITE) => { for (const y of [0.18, 0.36]) g.box(w, 0.05, 0.05, 0, y, z0, c); for (let i = 0; i < 6; i++) g.box(0.07, 0.46, 0.07, -w / 2 + (i * w) / 5, 0, z0, c); };
const scaffold = (g, w, h, d = w) => { for (const a of [-1, 1]) for (const b of [-1, 1]) g.box(0.1, h, 0.1, (a * w) / 2, 0.1, (b * d) / 2, TIMBER); for (let y = 0.9; y < h; y += 1) for (const k of [-1, 1]) g.box(w, 0.06, 0.06, 0, y, (k * d) / 2, TIMBER).box(0.06, 0.06, d, (k * w) / 2, y, 0, TIMBER); return g; };
const bush = (g, x, z, r = 0.2, c = HEDGE) => g.ball(r, x, r * 0.8, z, c, 1);

export function addModels(H, { m, gear, crates }) {
  H.grosslager = () => {
    const g = m().base(4, STONE2, 0.1); g.box(3.5, 1.5, 3.1, 0, 0.1, 0, 0x587f8f).box(3.56, 0.3, 3.16, 0, 0.1, 0, STONE);
    for (let i = 0; i < 3; i++) g.roof(3.5, 0.5, 1.03, 0, 1.6, -1.03 + i * 1.03, SLATE, 'x', 0.05, 0x587f8f);
    for (const k of [1, -1]) { for (const x of [-1, 0.0, 1]) g.box(0.8, 1, 0.05, x, 0.1, k * 1.57, OCHRE).box(0.88, 0.07, 0.07, x, 1.1, k * 1.58, WHITE); for (const z of [-0.8, 0.8]) g.box(0.05, 1, 0.9, k * 1.77, 0.1, z, OCHRE).box(0.07, 0.07, 0.98, k * 1.78, 1.1, z, WHITE); }
    for (const z of [-1.03, 0, 1.03]) for (const s of ['x+', 'x-']) g.win(s, s === 'x+' ? 1.76 : -1.76, 1.72, z, 0.3, 0.16);
    g.cyl(0.03, 0.03, 0.8, 0, 2.05, 0, IRON, 5).light(0.07, 0, 2.9, 0); crates(g, -1.7, 1.75); crates(g, 1.55, -1.75, OCHRE); return g;
  };
  H.kuhweide = () => {
    const g = m(); g.box(2.9, 0.04, 2.9, 0, 0, 0, 0x84a64e); fence(g, 2.8, 1.4, TIMBER); fence(g, 2.8, -1.4, TIMBER); for (const y of [0.18, 0.36]) g.box(0.05, 0.05, 2.8, -1.4, y, 0, TIMBER);
    g.box(1.6, 0.85, 1, -0.4, 0.04, -0.8, RED).corners(1.6, 0.85, 1, -0.4, 0.04, -0.8).roof(1.6, 0.6, 1, -0.4, 0.89, -0.8, SLATE, 'x', 0.13, RED).box(0.5, 0.6, 0.05, -0.4, 0.04, -0.29, WHITE).win('z+', -0.95, 0.55, -0.3, 0.2, 0.2).win('z+', 0.15, 0.55, -0.3, 0.2, 0.2).win('x+', 0.41, 0.95, -0.8, 0.2, 0.2);
    for (const [x, z, r, c] of [[-0.8, 0.5, 0.4, 0xf4efe3], [0.1, 0.95, 2.2, 0x8a5a3a], [0.55, 0.3, -0.7, 0xf4efe3]]) {
      const a = Math.cos(r), b = -Math.sin(r); g.box(0.44, 0.24, 0.22, x, 0.2, z, c, { ry: r }).box(0.16, 0.15, 0.13, x + a * 0.28, 0.34, z + b * 0.28, c, { ry: r }).box(0.16, 0.12, 0.225, x - a * 0.05, 0.27, z - b * 0.05, BLACK, { ry: r });
      for (const p of [-1, 1]) for (const q of [-1, 1]) g.box(0.05, 0.2, 0.05, x + a * p * 0.16 - b * q * 0.07, 0.03, z + b * p * 0.16 + a * q * 0.07, c);
    }
    for (const x of [0.7, 0.92]) g.cyl(0.07, 0.1, 0.26, x, 0.04, -0.9, PIPE, 9); return g.chute(3);
  };
  H.beerengarten = () => {
    const g = m(); g.box(2.9, 0.05, 2.9, 0, 0, 0, 0x6d5236);
    for (let r = 0; r < 4; r++) for (let i = 0; i < 6; i++) { const x = -1.2 + i * 0.44, z = 0.05 + r * 0.36; g.ball(0.17, x, 0.2, z, r % 2 ? 0x5b8f48 : 0x4f8242, 0); for (let k = 0; k < 3; k++) g.ball(0.035, x + Math.cos(k * 2 + i) * 0.15, 0.27, z + Math.sin(k * 2 + i) * 0.13, r % 2 ? 0xa8325a : 0x5a3a8a); }
    g.box(1.5, 0.35, 0.9, -0.5, 0.05, -0.85, STONE); for (let i = 0; i < 5; i++) g.box(0.04, 0.5, 0.92, -1.2 + i * 0.35, 0.4, -0.85, WHITE); g.main.add(new THREE.BoxGeometry(1.5, 0.45, 0.84), -0.5, 0.62, -0.85, 0xbfe0e2); g.roof(1.5, 0.35, 0.9, -0.5, 0.88, -0.85, 0xa9d3d8, 'x', 0.05, 0xbfe0e2);
    g.box(0.5, 0.6, 0.5, 0.8, 0.05, -0.95, OCHRE).roof(0.5, 0.3, 0.5, 0.8, 0.65, -0.95, SLATE, 'x', 0.08, OCHRE); return g.chute(3);
  };
  H.bohrinsel = () => {
    const g = m(); for (const a of [-1, 1]) for (const b of [-1, 1]) { g.cyl(0.15, 0.15, 1.7, a * 1.1, -0.9, b * 1.1, OCHRE, 9); } for (const k of [-1, 1]) { g.main.add(new THREE.BoxGeometry(2.3, 0.07, 0.07), 0, 0.2, k * 1.1, OCHRE, { rz: 0.35 }); g.main.add(new THREE.BoxGeometry(0.07, 0.07, 2.3), k * 1.1, 0.2, 0, OCHRE, { rx: 0.35 }); }
    g.box(2.8, 0.18, 2.8, 0, 0.72, 0, IRON).box(2.86, 0.06, 2.86, 0, 0.86, 0, OCHRE); for (const k of [-1, 1]) g.box(2.8, 0.04, 0.03, 0, 1.12, k * 1.38, WHITE).box(0.03, 0.04, 2.8, k * 1.38, 1.12, 0, WHITE);
    for (const a of [-1, 1]) for (const b of [-1, 1]) g.main.add(new THREE.BoxGeometry(0.1, 2.6, 0.1), -0.3 + a * 0.34, 2.2, b * 0.34, RED, { rz: a * 0.15, rx: -b * 0.15 }); for (const y of [1.4, 2, 2.6]) { const w = 1.28 - y * 0.32; for (const k of [-1, 1]) g.box(w, 0.05, 0.05, -0.3, y, (k * w) / 2, WHITE).box(0.05, 0.05, w, -0.3 + (k * w) / 2, y, 0, WHITE); } g.box(0.36, 0.2, 0.36, -0.3, 3.4, 0, OCHRE).light(0.07, -0.3, 3.68, 0);
    g.box(0.9, 0.8, 0.8, 0.8, 0.9, -0.8, WHITE).box(0.96, 0.07, 0.86, 0.8, 1.7, -0.8, BLUE).win('x+', 1.26, 1.35, -0.8, 0.5, 0.24).win('z+', 0.8, 1.35, -0.39, 0.5, 0.24); tank(g, 0.26, 0.6, -1, 1, PIPE, 0.9); tank(g, 0.26, 0.6, -0.4, 1.05, PIPE, 0.9);
    g.main.add(new THREE.BoxGeometry(1.1, 0.06, 0.06), -1.3, 1.55, -1.1, IRON, { rz: -0.5, ry: 0.6 }); g.part((p) => { p.cyl(0.07, 0.07, 2.3, 0, -1.2, 0, STEEL, 6).box(0.4, 0.08, 0.12, 0, -0.9, 0, IRON); }, -0.3, 2.1, 0, 'y', 6);
    g.smoke = [-1.75, 1.95, -1.4]; g.box(0.3, 0.86, 0.46, 1.32, 0, 0, IRON).box(0.34, 0.05, 0.54, 1.34, 0.28, 0, OCHRE); return g;
  };
  H.feinkost = () => {
    const g = m().base(2, STONE, 0.08); g.box(1.5, 0.8, 1.2, -0.12, 0.08, -0.2, 0x6f9a86).corners(1.5, 0.8, 1.2, -0.12, 0.08, -0.2).roof(1.5, 0.55, 1.2, -0.12, 0.88, -0.2, 0x7d3b31, 'x', 0.12, 0x6f9a86).win('z+', -0.55, 0.55, 0.41, 0.3).win('z+', 0.3, 0.55, 0.41, 0.3).win('z-', -0.12, 0.55, -0.81, 0.6).box(0.26, 0.5, 0.05, -0.12, 0.08, 0.41, WHITE);
    for (let i = 0; i < 3; i++) g.cyl(0.13, 0.13, 0.08, -0.6, 0.08 + i * 0.09, 0.7, 0xf0c64e, 12); g.cyl(0.1, 0.12, 0.3, -0.25, 0.08, 0.72, PIPE, 10).cyl(0.1, 0.12, 0.3, 0.02, 0.08, 0.72, PIPE, 10).cyl(0.12, 0.12, 0.5, 0.45, 1.1, -0.4, BRICK, 8);
    g.smoke = [0.45, 1.75, -0.4]; return g.chute(2);
  };
  H.tischlerei = () => {
    const g = m().base(2, TIMBER, 0.08); g.box(1.5, 0.75, 1.2, -0.12, 0.08, -0.25, 0x7f5a37).corners(1.5, 0.75, 1.2, -0.12, 0.08, -0.25, CREAM).roof(1.5, 0.6, 1.2, -0.12, 0.83, -0.25, SOD, 'x', 0.14, 0x7f5a37).win('z+', -0.6, 0.52, 0.36).win('z+', 0.35, 0.52, 0.36).win('x-', -0.88, 0.52, -0.25, 0.4).box(0.36, 0.55, 0.05, -0.12, 0.08, 0.36, DARK);
    for (let i = 0; i < 4; i++) g.box(0.8, 0.05, 0.3, -0.45, 0.08 + i * 0.065, 0.7, i % 2 ? 0xd3a165 : 0xbf8d54); g.box(0.24, 0.05, 0.24, 0.35, 0.28, 0.7, OCHRE).box(0.05, 0.3, 0.24, 0.25, 0.32, 0.7, OCHRE); for (const a of [-1, 1]) for (const b of [-1, 1]) g.box(0.04, 0.2, 0.04, 0.35 + a * 0.1, 0.08, 0.7 + b * 0.1, OCHRE); return g.chute(2);
  };
  H.raffinerie = () => {
    const g = m().base(3, STONE2, 0.1); for (const [x, z, h, r] of [[-0.9, -0.9, 2.7, 0.24], [-0.25, -1, 2.1, 0.2], [0.3, -0.95, 1.6, 0.17]]) { g.cyl(r, r, h, x, 0.1, z, PIPE, 12).cyl(0.05, r, 0.2, x, 0.1 + h, z, PIPE, 12); for (let y = 0.5; y < h; y += 0.55) g.cyl(r + 0.09, r + 0.09, 0.04, x, y, z, OCHRE, 12); }
    tank(g, 0.46, 0.7, -0.85, 0.75, WHITE); tank(g, 0.46, 0.7, 0.15, 0.85, WHITE); pipe(g, 2.2, 0, 0.95, -0.55); pipe(g, 1.9, -0.35, 1.2, 0, 'z'); pipe(g, 1.6, 0.6, 0.6, 0, 'z', RED); for (const x of [-0.9, 0.0, 0.9]) g.box(0.06, 0.9, 0.06, x, 0.1, -0.55, IRON);
    g.box(0.7, 0.65, 0.8, 1, 0.1, 0.9, BLUE).box(0.76, 0.07, 0.86, 1, 0.75, 0.9, WHITE).win('x+', 1.36, 0.5, 0.9, 0.44, 0.22).cyl(0.06, 0.09, 2.6, 1.1, 0.1, -1.1, IRON, 7).light(0.09, 1.1, 2.8, -1.1); g.smoke = [1.1, 2.9, -1.1]; return g.chute(3);
  };
  H.lichtbogen = () => {
    const g = m().base(3, STONE2, 0.1); g.box(2.5, 1.4, 1.5, -0.1, 0.1, -0.6, 0x5c6b78).box(2.56, 0.1, 1.56, -0.1, 1.5, -0.6, WHITE).roof(2.5, 0.4, 1.5, -0.1, 1.6, -0.6, SLATE, 'x', 0.04, 0x5c6b78); for (const x of [-0.95, -0.4, 0.2, 0.75]) g.win('z+', x, 1.1, 0.16, 0.34, 0.3).win('z-', x, 0.9, -1.36, 0.34, 0.5);
    g.cyl(0.62, 0.5, 0.6, -0.5, 0.2, 0.75, IRON, 14).cyl(0.66, 0.66, 0.1, -0.5, 0.78, 0.75, STEEL, 14); g.glow.add(new THREE.CylinderGeometry(0.5, 0.5, 0.03, 14), -0.5, 0.895, 0.75, 0xffb060); for (let i = 0; i < 3; i++) g.cyl(0.07, 0.07, 0.9, -0.5 + Math.cos(i * 2.09) * 0.22, 0.9, 0.75 + Math.sin(i * 2.09) * 0.22, BLACK, 8); g.box(1.3, 0.09, 0.12, -0.5, 1.75, 0.75, OCHRE).box(0.12, 1.7, 0.12, -1.15, 0.1, 0.75, OCHRE).box(0.12, 1.7, 0.12, 0.15, 0.1, 0.75, OCHRE);
    for (const z of [0.55, 1]) g.box(0.4, 0.5, 0.34, 0.75, 0.1, z, 0x5f7a5f).cyl(0.04, 0.05, 0.16, 0.75, 0.6, z, WHITE, 6); g.cyl(0.18, 0.24, 1.6, -1, 1.5, -0.9, STEEL, 10); g.smoke = [-1, 3.2, -0.9]; return g.chute(3);
  };
  H.reinraum = () => {
    const g = m().base(3, 0xc7ccca, 0.1); g.box(2.5, 1.1, 2.4, -0.1, 0.1, 0, 0xe9edec).box(2.6, 0.12, 2.5, -0.1, 1.2, 0, BLUE).box(2.54, 0.14, 2.44, -0.1, 0.1, 0, STEEL); for (const s of [-1, 1]) g.glow.add(new THREE.BoxGeometry(2.1, 0.3, 0.03), -0.1, 0.75, s * 1.205, 0xffffff); g.glow.add(new THREE.BoxGeometry(0.03, 0.3, 2), -1.355, 0.75, 0, 0xffffff);
    for (const [x, z] of [[-0.8, -0.7], [0.1, -0.7], [-0.8, 0.2]]) g.box(0.6, 0.3, 0.6, x, 1.32, z, PIPE).cyl(0.2, 0.2, 0.05, x, 1.62, z, IRON, 12); pipe(g, 1.6, -0.2, 1.45, 0.8); g.cyl(0.3, 0.3, 0.7, 0.7, 1.32, 0.6, WHITE, 12).main.add(dome(0.3), 0.7, 2.02, 0.6, PATINA); g.part((p) => { for (let i = 0; i < 4; i++) p.box(0.34, 0.02, 0.09, 0.16 * Math.cos(i * P2), 0, -0.16 * Math.sin(i * P2), IRON, { ry: i * P2 }); }, -0.8, 1.7, -0.7, 'y', 6); return g.chute(3);
  };
  H.montage = () => {
    const g = m().base(4, STONE2, 0.1); g.box(3.4, 1.7, 3.2, -0.1, 0.1, 0, 0xb8894a).box(3.46, 0.35, 3.26, -0.1, 0.1, 0, STONE).box(3.5, 0.1, 3.3, -0.1, 1.8, 0, WHITE); g.main.add(new THREE.CylinderGeometry(1.72, 1.72, 3.4, 18, 1, false, 0, Math.PI).scale(0.42, 1, 1), -0.1, 1.88, 0, SLATE, { rz: P2 });
    for (let i = 0; i < 5; i++) for (const s of [1, -1]) g.win(s > 0 ? 'z+' : 'z-', -1.4 + i * 0.65, 1.15, s * 1.61, 0.44, 0.75); for (const z of [-1, 0, 1]) g.win('x-', -1.81, 1.15, z, 0.6, 0.75); g.box(0.06, 1.35, 1.5, 1.61, 0.1, -0.7, BLUE).box(0.08, 0.08, 1.6, 1.62, 1.45, -0.7, WHITE).win('x+', 1.61, 1.2, 0.9, 0.7, 0.5);
    g.part((p) => gear(p, 0.42, 0.1, BRASS, 12), 1.72, 1.35, 0.55, 'gx', 0.9); g.cyl(0.16, 0.2, 1.3, -1.3, 2.2, -0.9, BRICK, 9).cyl(0.2, 0.2, 0.08, -1.3, 3.5, -0.9, STONE2, 9); g.smoke = [-1.3, 3.7, -0.9]; return g.chute(4);
  };
  H.klinik = () => {
    const g = m().base(3, 0xc9c6b8, 0.08); g.box(2.4, 1.5, 1.2, 0, 0.08, -0.6, WHITE).box(1, 1.1, 1.1, -0.7, 0.08, 0.5, WHITE).box(2.5, 0.1, 1.3, 0, 1.58, -0.6, PATINA).box(1.1, 0.1, 1.2, -0.7, 1.18, 0.5, PATINA).roof(2.4, 0.35, 1.2, 0, 1.68, -0.6, PATINA, 'x', 0.03, WHITE);
    for (const y of [0.55, 1.15]) for (const x of [-0.9, -0.45, 0, 0.45, 0.9]) { g.win('z-', x, y, -1.21, 0.24, 0.32); if (x > -0.2) g.win('z+', x, y, 0.01, 0.24, 0.32); } g.win('x-', -1.21, 0.65, 0.5, 0.3, 0.34).win('z+', -0.7, 0.65, 1.06, 0.5, 0.34).box(0.3, 0.09, 0.03, 0.45, 1.75, 0.06, RED).box(0.09, 0.3, 0.03, 0.45, 1.645, 0.06, RED);
    for (const [x, z] of [[0.5, 0.7], [1, 0.5], [0.8, 1.1]]) bush(g, x, z); g.box(0.6, 0.04, 0.2, 0.3, 0.2, 1.15, TIMBER).box(0.05, 0.14, 0.2, 0.05, 0.08, 1.15, IRON).box(0.05, 0.14, 0.2, 0.55, 0.08, 1.15, IRON); return g;
  };
  H.bibliothek = () => {
    const g = m().base(3, STONE, 0.1); g.box(2.3, 1.3, 1.9, -0.1, 0.1, -0.2, 0xb5653f).corners(2.3, 1.3, 1.9, -0.1, 0.1, -0.2, CREAM).box(2.4, 0.1, 2, -0.1, 1.4, -0.2, CREAM).roof(2.3, 0.8, 1.9, -0.1, 1.5, -0.2, SLATE, 'x', 0.12, 0xb5653f); for (const x of [-0.95, -0.52, -0.1, 0.32, 0.75]) g.win('z+', x, 0.85, 0.76, 0.24, 0.7, CREAM).win('z-', x, 0.85, -1.16, 0.24, 0.7, CREAM);
    for (const z of [-0.75, 0.35]) g.win('x+', 1.06, 0.85, z, 0.24, 0.7, CREAM); g.box(0.3, 0.1, 1, 1.2, 0.1, -0.2, CREAM).box(0.05, 0.7, 0.4, 1.07, 0.1, -0.2, DARK); for (const z of [-0.6, 0.2]) g.cyl(0.06, 0.07, 0.9, 1.28, 0.1, z, CREAM, 8); g.roof(0.4, 0.3, 1, 1.18, 1, -0.2, SLATE, 'x', 0.05, CREAM).cyl(0.25, 0.25, 0.35, -0.1, 2.15, -0.2, CREAM, 8).cyl(0.02, 0.3, 0.35, -0.1, 2.5, -0.2, PATINA, 8).light(0.08, 1.3, 0.8, 1.2).cyl(0.03, 0.03, 0.7, 1.3, 0.1, 1.2, BLACK, 5); bush(g, -1, 1.1); bush(g, 0, 1.1); return g;
  };
  H.planetarium = () => {
    const g = m().base(4, STONE, 0.12); g.cyl(1.55, 1.65, 0.9, 0, 0.12, 0, CREAM, 20).cyl(1.68, 1.68, 0.1, 0, 1.02, 0, BRASS, 20); g.main.add(dome(1.5), 0, 1.12, 0, BLUE); for (let i = 0; i < 8; i++) { const a = i * 0.785 + 0.39; g.cyl(0.08, 0.09, 0.9, Math.cos(a) * 1.72, 0.12, Math.sin(a) * 1.72, CREAM, 7); g.glow.add(new THREE.BoxGeometry(0.03, 0.5, 0.3), Math.cos(a + 0.39) * 1.62, 0.6, Math.sin(a + 0.39) * 1.62, 0xffffff, { ry: -a - 0.39 }); }
    for (let i = 0; i < 16; i++) { const a = i * 2.4, e = 0.25 + (i % 5) * 0.22; g.light(0.04, Math.cos(a) * Math.cos(e) * 1.51, 1.12 + Math.sin(e) * 1.51, Math.sin(a) * Math.cos(e) * 1.51); }
    g.part((p) => { p.main.add(new THREE.TorusGeometry(1.8, 0.035, 5, 32), 0, 0, 0, BRASS, { rx: P2 + 0.35 }); p.main.add(new THREE.IcosahedronGeometry(0.15, 1), 1.8, 0, 0, OCHRE); p.main.add(new THREE.IcosahedronGeometry(0.1, 1), -1.7, 0.2, 0.55, PATINA); }, 0, 2.1, 0, 'y', 0.35); g.box(0.7, 0.12, 0.9, 1.6, 0.05, 0, CREAM); for (const [x, z] of [[-1.6, -1.6], [1.6, -1.6], [-1.6, 1.6], [1.6, 1.6]]) bush(g, x, z, 0.24); return g;
  };
  H.universitaet = () => {
    const g = m().base(4, STONE, 0.1); g.box(3.4, 1.4, 1.1, 0, 0.1, -1.15, BRICK).box(1, 1.2, 1.9, -1.2, 0.1, 0.45, BRICK).box(1, 1.2, 1.9, 1.2, 0.1, 0.45, BRICK).roof(3.4, 0.6, 1.1, 0, 1.5, -1.15, SLATE, 'x', 0.1, BRICK).roof(1, 0.5, 1.9, -1.2, 1.3, 0.45, SLATE, 'z', 0.1, BRICK).roof(1, 0.5, 1.9, 1.2, 1.3, 0.45, SLATE, 'z', 0.1, BRICK);
    for (const y of [0.5, 1.05]) { for (let i = 0; i < 7; i++) g.win('z-', -1.44 + i * 0.48, y, -1.71, 0.24, 0.32); for (const z of [-0.2, 0.45, 1.1]) g.win('x-', -1.71, y, z, 0.24, 0.32).win('x+', 1.71, y, z, 0.24, 0.32).win('x+', -0.69, y, z, 0.24, 0.32).win('x-', 0.69, y, z, 0.24, 0.32); }
    g.box(0.9, 2.5, 0.9, 0, 0.1, -0.95, CREAM).box(1, 0.1, 1, 0, 2.6, -0.95, BRASS).cyl(0.1, 0.72, 0.9, 0, 2.7, -0.95, PATINA, 4, { ry: Math.PI / 4 }).box(0.4, 0.7, 0.06, 0, 0.1, -0.49, DARK).win('z+', 0, 1.3, -0.49, 0.3, 0.4); g.main.add(new THREE.CylinderGeometry(0.26, 0.26, 0.05, 16), 0, 2.15, -0.48, WHITE, { rx: P2 }); g.box(0.03, 0.2, 0.03, 0, 2.13, -0.44, BLACK).box(0.14, 0.03, 0.03, 0.06, 2.13, -0.44, BLACK);
    g.box(1.2, 0.03, 1.9, 0, 0.1, 0.6, 0x84a64e).cyl(0.2, 0.24, 0.3, 0, 0.12, 0.6, STONE2, 8).cyl(0.07, 0.12, 0.5, 0, 0.42, 0.6, PATINA, 7).ball(0.1, 0, 1, 0.6, PATINA, 1); g.part((p) => { p.box(0.42, 0.22, 0.02, 0.22, 0, 0, BLUE).box(0.42, 0.07, 0.03, 0.22, 0.08, 0, OCHRE); }, 0, 3.7, -0.95, 'flag', 1); g.cyl(0.025, 0.025, 0.7, 0, 3.4, -0.95, IRON, 5); return g;
  };
  H.gasturbine = () => {
    const g = m().base(3, STONE2, 0.1); g.box(2.2, 0.9, 1.1, -0.2, 0.1, -0.7, 0x4f7d78).box(2.26, 0.08, 1.16, -0.2, 1, -0.7, WHITE); for (const x of [-0.9, -0.2, 0.5]) g.win('z-', x, 0.65, -1.26, 0.4, 0.3); lying(g, 0.42, 1.3, -0.1, 0.62, 0.6, PIPE); g.main.add(new THREE.CylinderGeometry(0.5, 0.42, 0.3, 14), 0.95, 0.62, 0.6, IRON, { rz: P2 }); for (const x of [-0.7, 0, 0.6]) g.box(0.12, 0.35, 0.9, x, 0.1, 0.6, IRON); for (const x of [-0.4, 0.2]) g.main.add(new THREE.TorusGeometry(0.44, 0.04, 6, 16), x, 0.62, 0.6, OCHRE, { ry: P2 });
    g.part((p) => { for (let i = 0; i < 8; i++) p.main.add(new THREE.BoxGeometry(0.03, 0.4, 0.12), 0, Math.cos(i * 0.785) * 0.22, Math.sin(i * 0.785) * 0.22, STEEL, { rx: i * 0.785 }); p.main.add(new THREE.ConeGeometry(0.1, 0.2, 8), 0.05, 0, 0, RED, { rz: -P2 }); }, 1.1, 0.62, 0.6, 'x', 12); tank(g, 0.32, 0.8, 1.1, -0.8, RED); g.cyl(0.26, 0.3, 1.9, -0.95, 1.05, -0.7, PIPE, 12).cyl(0.3, 0.3, 0.12, -0.95, 2.8, -0.7, RED, 12); g.smoke = [-0.95, 3, -0.7]; return g;
  };
  H.solarpark = () => {
    const g = m(); g.box(2.92, 0.04, 2.92, 0, 0, 0, 0x8fae55); for (let i = 0; i < 4; i++) { const z = -1.08 + i * 0.72; g.main.add(new THREE.BoxGeometry(2.6, 0.05, 0.6), 0, 0.42, z, SOLAR, { rx: 0.5 }).add(new THREE.BoxGeometry(2.66, 0.03, 0.66), 0, 0.405, z - 0.005, PIPE, { rx: 0.5 }); for (let k = 1; k < 6; k++) g.main.add(new THREE.BoxGeometry(0.02, 0.055, 0.6), -1.3 + k * 0.433, 0.423, z, PIPE, { rx: 0.5 }); for (const x of [-1, 0, 1]) g.box(0.05, 0.4, 0.05, x, 0, z, IRON); } g.box(0.3, 0.45, 0.24, 1.25, 0, 1.3, WHITE).light(0.04, 1.42, 0.38, 1.3); return g;
  };
  H.sternreaktor = () => {
    const g = m().base(4, 0xb7bec1, 0.14); g.cyl(1.5, 1.7, 0.5, 0, 0.14, 0, STEEL, 20).cyl(1.3, 1.3, 0.3, 0, 0.64, 0, WHITE, 20); g.main.add(new THREE.TorusGeometry(1.15, 0.34, 9, 26), 0, 1.25, 0, PIPE, { rx: P2 }); for (let i = 0; i < 10; i++) { const a = i * 0.628; g.main.add(new THREE.TorusGeometry(0.4, 0.07, 6, 12), Math.cos(a) * 1.15, 1.25, Math.sin(a) * 1.15, i % 2 ? BLUE : BRASS, { ry: -a }); }
    g.glow.add(new THREE.IcosahedronGeometry(0.42, 2), 0, 1.4, 0, 0xffe9a0); g.part((p) => { for (const r of [0.5, -0.5]) p.main.add(new THREE.TorusGeometry(0.62, 0.035, 5, 22), 0, 0, 0, BRASS, { rx: P2 + r }); }, 0, 1.4, 0, 'y', 2.4); for (const [a, b] of [[-1, -1], [1, -1], [-1, 1], [1, 1]]) { g.cyl(0.2, 0.26, 1.7, a * 1.5, 0.14, b * 1.5, WHITE, 10).cyl(0.23, 0.23, 0.12, a * 1.5, 1.2, b * 1.5, BLUE, 10).light(0.1, a * 1.5, 1.95, b * 1.5); } return g;
  };
  H.pavillon = () => { const g = m(); g.cyl(0.9, 0.95, 0.14, 0, 0, 0, STONE, 8).cyl(0.82, 0.82, 0.03, 0, 0.14, 0, TIMBER, 8); for (let i = 0; i < 8; i++) { const a = i * 0.785 + 0.39; g.cyl(0.04, 0.04, 0.85, Math.cos(a) * 0.78, 0.15, Math.sin(a) * 0.78, WHITE, 6); if (i) g.box(0.03, 0.05, 0.56, Math.cos(a - 0.39) * 0.72, 0.42, Math.sin(a - 0.39) * 0.72, WHITE, { ry: -a + 0.39 }); } g.cyl(0.92, 0.92, 0.08, 0, 1, 0, WHITE, 8).cyl(0.12, 0.98, 0.5, 0, 1.08, 0, PATINA, 8).ball(0.1, 0, 1.66, 0, BRASS, 1).light(0.08, 0, 0.92, 0); return g; };
  H.statue = () => { const g = m(); g.box(1.9, 0.05, 1.9, 0, 0, 0, 0xc4b9a0).box(1, 0.2, 1, 0, 0.05, 0, STONE).box(0.7, 0.6, 0.7, 0, 0.25, 0, STONE2).box(0.8, 0.08, 0.8, 0, 0.85, 0, STONE); g.cyl(0.13, 0.24, 0.75, 0, 0.93, 0, PATINA, 8).ball(0.13, 0, 1.82, 0, PATINA, 1).cyl(0.02, 0.17, 0.1, 0, 1.9, 0, PATINA, 8); g.main.add(new THREE.BoxGeometry(0.09, 0.55, 0.09), 0.2, 1.72, 0, PATINA, { rz: -0.7 }); g.ball(0.1, 0.4, 1.98, 0, BRASS, 1); for (const a of [-1, 1]) for (const b of [-1, 1]) bush(g, a * 0.72, b * 0.72, 0.16); return g; };

  // Häuser der höheren Stufen
  const flat = (w, floors, c, top, band, fr = WHITE) => () => {
    const g = m().base(2, STONE, 0.12), h = floors * 0.48; g.box(w, h, w, 0, 0.12, 0, c).box(w + 0.03, 0.42, w + 0.03, 0, 0.12, 0, STONE);
    for (let f = 0; f < floors; f++) { const y = 0.38 + f * 0.48; if (f) g.box(w + 0.07, 0.05, w + 0.07, 0, y - 0.24, 0, band); for (const p of [-0.5, 0, 0.5]) { g.win('z+', p, y, w / 2, 0.26, 0.28, fr, floors > 5).win('z-', p, y, -w / 2, 0.26, 0.28, fr, floors > 5).win('x-', -w / 2, y, p, 0.26, 0.28, fr, floors > 5); if (f || p) g.win('x+', w / 2, y, p, 0.26, 0.28, fr, floors > 5); } if (f && f % 2) g.box(0.24, 0.04, 0.6, w / 2 + 0.12, y - 0.2, 0, WHITE).box(0.03, 0.17, 0.6, w / 2 + 0.23, y - 0.17, 0, IRON); }
    g.box(0.05, 0.36, 0.3, w / 2 + 0.01, 0.12, 0, DARK); top(g, 0.12 + h, w); return g;
  };
  H.haus4 = flat(1.6, 5, 0xc98f5a, (g, y, w) => { g.box(w + 0.14, 0.1, w + 0.14, 0, y, 0, CREAM).roof(w, 0.6, w, 0, y + 0.1, 0, SLATE, 'x', 0.06, 0xc98f5a).box(0.2, 0.55, 0.2, 0.4, y + 0.35, -0.35, BRICK).box(0.2, 0.55, 0.2, -0.45, y + 0.35, 0.3, BRICK); g.smoke = [0.4, y + 1, -0.35]; }, CREAM);
  H.haus5 = flat(1.58, 7, 0xd5dcda, (g, y, w) => { g.box(w + 0.1, 0.08, w + 0.1, 0, y, 0, PATINA).box(w - 0.2, 0.06, w - 0.2, 0, y + 0.08, 0, 0x6d9a50); for (const [x, z] of [[-0.45, -0.45], [0.45, -0.4], [-0.4, 0.45]]) g.ball(0.17, x, y + 0.26, z, HEDGE, 1); g.box(0.5, 0.35, 0.5, 0.35, y + 0.08, 0.35, WHITE); }, PATINA, SLATE);
  H.haus6 = flat(1.5, 9, 0x3f5468, (g, y, w) => { g.box(w + 0.1, 0.1, w + 0.1, 0, y, 0, BRASS).box(w - 0.4, 0.6, w - 0.4, 0, y + 0.1, 0, WHITE).main.add(dome(0.56), 0, y + 0.7, 0, 0x6fb0c4); g.cyl(0.02, 0.03, 0.7, 0, y + 1.2, 0, BRASS, 5).light(0.06, 0, y + 1.95, 0); }, BRASS, 0x26384a);

  // Große Bauwerke
  for (let st = 0; st <= 3; st++) H['leuchtturm' + st] = () => {
    const g = m(); g.cyl(0.92, 0.98, 0.2, 0, 0, 0, STONE2, 10); if (st < 3) scaffold(g, 1.5, 1.2 + st * 1.2); if (st >= 1) g.cyl(0.62, 0.8, 0.7, 0, 0.2, 0, STONE, 12).box(0.06, 0.45, 0.28, 0.76, 0.2, 0, RED);
    if (st >= 2) { g.cyl(0.4, 0.6, 2.6, 0, 0.9, 0, WHITE, 14).cyl(0.535, 0.575, 0.5, 0, 1.4, 0, RED, 14).cyl(0.46, 0.5, 0.5, 0, 2.4, 0, RED, 14); g.win('x+', 0.53, 1.95, 0, 0.16, 0.22).win('z+', 0, 1.2, 0.57, 0.16, 0.22).win('z-', 0, 2.2, -0.5, 0.16, 0.22); }
    if (st >= 3) { g.cyl(0.6, 0.5, 0.1, 0, 3.5, 0, IRON, 14).cyl(0.02, 0.44, 0.4, 0, 4.15, 0, RED, 12).cyl(0.02, 0.02, 0.3, 0, 4.5, 0, BRASS, 5); for (let i = 0; i < 8; i++) g.box(0.03, 0.55, 0.03, Math.cos(i * 0.785) * 0.34, 3.6, Math.sin(i * 0.785) * 0.34, IRON); g.glow.add(new THREE.CylinderGeometry(0.28, 0.28, 0.5, 10), 0, 3.87, 0, 0xfff0b0); g.main.add(new THREE.TorusGeometry(0.58, 0.02, 4, 18), 0, 3.8, 0, WHITE, { rx: P2 }); } return g;
  };
  for (let st = 0; st <= 5; st++) H['luftwerft' + st] = () => {
    const g = m().base(5, STONE, 0.14); if (st < 2) scaffold(g, 4.2, 2.4 + st); crates(g, 2, 2);
    if (st >= 1) { for (const k of [-1, 1]) g.box(4.4, 0.5, 0.3, 0, 0.14, k * 2, STONE2); for (let i = 0; i < 5; i++) g.box(0.2, 0.06, 3.6, -2 + i, 0.14, 0, TIMBER); }
    if (st >= 2) for (let i = 0; i < 5; i++) { const x = -2 + i; g.main.add(new THREE.TorusGeometry(2, 0.09, 6, 14, Math.PI), x, 0.6, 0, BLUE, { ry: P2 }); if (i < 4) for (const a of [0.5, 1.1, 1.57, 2.04, 2.64]) g.box(1, 0.07, 0.07, x + 0.5, 0.57 + Math.sin(a) * 2, Math.cos(a) * 2, STEEL); }
    if (st >= 3) { const s = new THREE.CylinderGeometry(2.1, 2.1, 2.05, 18, 1, true, 0, Math.PI); g.main.add(s, -1, 0.6, 0, SLATE, { rz: P2 }); g.box(0.1, 2.2, 3.4, -2.02, 0.4, 0, WHITE); for (const z of [-1, 0, 1]) g.win('x-', -2.08, 1.3, z, 0.5, 0.7); }
    if (st >= 4) { const b = new THREE.SphereGeometry(1, 18, 12); b.scale(2.35, 0.95, 0.95); g.main.add(b, 0.3, 1.9, 0, CREAM, { mt: 0 }); for (const x of [-0.9, 0.3, 1.5]) { const r = 0.96 * Math.sqrt(1 - ((x - 0.3) / 2.35) ** 2); g.main.add(new THREE.TorusGeometry(r, 0.035, 5, 22), x, 1.9, 0, RED, { ry: P2 }); } g.box(1.1, 0.34, 0.42, 0.4, 0.62, 0, TIMBER).win('z+', 0.2, 0.82, 0.21, 0.5, 0.14).win('z-', 0.2, 0.82, -0.21, 0.5, 0.14); }
    if (st >= 5) { for (const a of [0, P2, Math.PI, -P2]) g.main.add(new THREE.BoxGeometry(0.6, 0.7, 0.05), -1.75, 1.9 + Math.cos(a) * 0.65, Math.sin(a) * 0.65, RED, { rx: a }); for (const z of [-0.5, 0.5]) { lying(g, 0.12, 0.3, -0.3, 1, z, IRON); g.part((p) => { for (let i = 0; i < 3; i++) p.main.add(new THREE.BoxGeometry(0.03, 0.5, 0.08), 0, Math.cos(i * 2.09) * 0.24, Math.sin(i * 2.09) * 0.24, BRASS, { rx: i * 2.09 }); }, -0.62, 1, z, 'x', 9); } g.cyl(0.08, 0.14, 3.4, 2.2, 0.14, -2.1, IRON, 7).light(0.12, 2.2, 3.65, -2.1); } return g;
  };
  for (let st = 0; st <= 6; st++) H['sternwarte' + st] = () => {
    const g = m().base(5, STONE, 0.18); if (st < 4) scaffold(g, 3.9, 1.8 + st); crates(g, 2.1, 1.4);
    if (st >= 1) { g.cyl(2, 2.2, 0.8, 0, 0.18, 0, STONE2, 18).cyl(1.75, 1.75, 0.1, 0, 0.98, 0, STONE, 18); for (let i = 0; i < 4; i++) g.box(0.9 - i * 0.16, 0.2, 1.2, 2.1 - i * 0.08, 0.18 + i * 0.2, 0, STONE); }
    if (st >= 2) { g.cyl(1.5, 1.6, 1.7, 0, 1.08, 0, CREAM, 18); for (let i = 0; i < 9; i++) { const a = i * 0.698 + 0.35; g.cyl(0.09, 0.1, 1.7, Math.cos(a) * 1.75, 1.08, Math.sin(a) * 1.75, WHITE, 8); g.glow.add(new THREE.BoxGeometry(0.04, 0.8, 0.32), Math.cos(a + 0.35) * 1.57, 1.9, Math.sin(a + 0.35) * 1.57, 0xffffff, { ry: -a - 0.35 }); } }
    if (st >= 3) g.cyl(1.95, 1.85, 0.2, 0, 2.78, 0, BRASS, 18).cyl(1.6, 1.6, 0.35, 0, 2.98, 0, BLUE, 18); 
    if (st >= 4) g.part((p) => { p.main.add(new THREE.SphereGeometry(1.55, 20, 8, 0.3, 5.7, 0, P2), 0, 0, 0, PATINA); p.main.add(new THREE.SphereGeometry(1.5, 20, 8, 0, 6.3, 0, P2), 0, 0, 0, BLACK); if (st >= 5) { p.main.add(new THREE.CylinderGeometry(0.32, 0.26, 2.3, 12), -0.95, 1.3, 0.05, BRASS, { rz: 0.8 }); p.main.add(new THREE.CylinderGeometry(0.36, 0.36, 0.2, 12), -1.72, 2.05, 0.05, WHITE, { rz: 0.8 }); } }, 0, 3.33, 0, 'y', 0.18);
    if (st >= 5) for (const [a, b] of [[-1, -1], [1, -1], [-1, 1], [1, 1]]) { g.cyl(0.28, 0.36, 1.9, a * 2, 0.18, b * 2, WHITE, 10).main.add(dome(0.32), a * 2, 2.08, b * 2, PATINA); g.light(0.08, a * 2, 2.5, b * 2); }
    if (st >= 6) g.part((p) => { for (const r of [0.35, -0.35, 0]) p.main.add(new THREE.TorusGeometry(2.35, 0.045, 5, 36), 0, 0, 0, BRASS, { rx: P2 + r }); p.main.add(new THREE.IcosahedronGeometry(0.22, 1), 2.35, 0, 0, OCHRE); p.main.add(new THREE.IcosahedronGeometry(0.16, 1), -2.2, 0.8, 0, PATINA); }, 0, 3.7, 0, 'y', 0.5); return g;
  };
}
// Ausbaustufe eines Betriebs: je Stufe ein Kessel mit Licht an der hinteren Ecke
export function upgrade(g, s, n) { for (let i = 0; i < n; i++) { const x = -s / 2 + 0.19 + i * 0.27, z = -s / 2 + 0.17; g.cyl(0.11, 0.12, 0.62, x, 0.05, z, BRASS, 10).cyl(0.03, 0.11, 0.1, x, 0.67, z, BRASS, 10).cyl(0.125, 0.125, 0.05, x, 0.4, z, IRON, 10).light(0.045, x, 0.82, z); } return g; }

const bx = (g, w, h, d, x, y, z, c, r) => g.add(new THREE.BoxGeometry(w, h, d), x, y + h / 2, z, c, r);
const cy = (g, r, h, x, y, z, c, r2 = {}, n = 10) => g.add(new THREE.CylinderGeometry(r, r, h, n), x, y, z, c, r2);
export const SHAPES2 = {
  barrel: (g, c) => { cy(g, 0.12, 0.27, 0, 0.135, 0, c, {}, 12); for (const y of [0.02, 0.135, 0.25]) cy(g, 0.128, 0.025, 0, y, 0, 0x8a949b, {}, 12); },
  ice: (g, c) => { bx(g, 0.2, 0.18, 0.2, -0.05, 0, 0.02, c, { ry: 0.2 }); bx(g, 0.13, 0.12, 0.13, 0.11, 0, -0.05, 0xbfe6f2, { ry: 0.7 }); bx(g, 0.1, 0.1, 0.1, -0.02, 0.18, 0, 0xf2fbfd, { ry: 0.5 }); },
  churn: (g, c) => { g.add(new THREE.CylinderGeometry(0.1, 0.11, 0.2, 10), 0, 0.1, 0, c).add(new THREE.CylinderGeometry(0.06, 0.1, 0.06, 10), 0, 0.23, 0, c); cy(g, 0.07, 0.03, 0, 0.275, 0, 0x9aa5ab); },
  basket: (g, c) => { g.add(new THREE.CylinderGeometry(0.15, 0.11, 0.11, 10), 0, 0.055, 0, 0xa8764a); for (let i = 0; i < 7; i++) g.add(new THREE.IcosahedronGeometry(0.05, 0), i ? Math.cos(i * 1.05) * 0.09 : 0, i ? 0.13 : 0.17, i ? Math.sin(i * 1.05) * 0.09 : 0, i % 2 ? c : 0xb03a5a); },
  cheese: (g, c) => { g.add(new THREE.CylinderGeometry(0.15, 0.15, 0.1, 14, 1, false, 0.5, 5.2), 0, 0.05, 0, c); cy(g, 0.11, 0.08, 0.02, 0.14, 0, 0xe0a93a, {}, 12); },
  jar: (g, c) => { for (const x of [-0.08, 0.08]) { cy(g, 0.07, 0.15, x, 0.075, 0, c); cy(g, 0.074, 0.05, x, 0.17, 0, 0xf4efe3); } },
  chair: (g, c) => { bx(g, 0.2, 0.03, 0.2, 0, 0.13, 0, c); bx(g, 0.03, 0.18, 0.2, -0.09, 0.15, 0, c); for (const a of [-1, 1]) for (const b of [-1, 1]) bx(g, 0.03, 0.14, 0.03, a * 0.08, 0, b * 0.08, 0x5d4232); bx(g, 0.16, 0.03, 0.16, 0, 0.16, 0, 0xa63d2d); },
  bike: (g, c) => { for (const x of [-0.11, 0.11]) g.add(new THREE.TorusGeometry(0.08, 0.014, 5, 14), x, 0.095, 0, 0x33393f); for (const [x, y, l, r] of [[0, 0.17, 0.17, 1.57], [-0.05, 0.12, 0.14, 0.5], [0.07, 0.15, 0.16, -0.3], [0, 0.12, 0.18, -0.7]]) g.add(new THREE.CylinderGeometry(0.014, 0.014, l, 5), x, y, 0, c, { rz: r }); bx(g, 0.07, 0.02, 0.05, -0.08, 0.2, 0, 0x5d4232); bx(g, 0.02, 0.02, 0.14, 0.09, 0.22, 0, 0xc6ccd2); },
  phone: (g, c) => { bx(g, 0.22, 0.12, 0.16, 0, 0, 0, c); cy(g, 0.055, 0.02, 0, 0.1, 0.085, 0xf4efe3, { rx: 1.4 }); bx(g, 0.28, 0.04, 0.05, 0, 0.14, 0, 0x33393f); for (const x of [-0.12, 0.12]) bx(g, 0.05, 0.05, 0.07, x, 0.11, 0, 0x33393f); },
  computer: (g, c) => { bx(g, 0.26, 0.22, 0.18, 0, 0.04, -0.02, c); bx(g, 0.18, 0.13, 0.02, 0, 0.09, 0.075, 0x1f5a4a); bx(g, 0.1, 0.02, 0.02, -0.02, 0.17, 0.082, 0x7fe3b4); bx(g, 0.28, 0.03, 0.1, 0, 0, 0.13, 0xa9a28e); },
  tyre: (g, c) => { for (const y of [0.05, 0.14]) g.add(new THREE.TorusGeometry(0.1, 0.045, 6, 14), 0, y, 0, c, { rx: 1.571 }); },
  wafer: (g, c) => { for (let i = 0; i < 4; i++) cy(g, 0.12, 0.012, -0.09 + i * 0.06, 0.13, 0, i % 2 ? 0x9a86c4 : c, { rz: 1.571 }, 16); bx(g, 0.3, 0.05, 0.16, 0, 0, 0, 0xe9edec); },
  panel: (g, c) => { for (const y of [0.03, 0.09]) { bx(g, 0.34, 0.03, 0.26, 0, y - 0.015, 0, c); bx(g, 0.35, 0.02, 0.02, 0, y, 0, 0xc6ccd2); for (const x of [-0.08, 0.08]) bx(g, 0.012, 0.034, 0.26, x, y - 0.017, 0, 0xc6ccd2); } },
  fan: (g, c) => { g.add(new THREE.TorusGeometry(0.14, 0.02, 6, 18), 0, 0.16, 0, 0x5f7f9c); for (let i = 0; i < 8; i++) g.add(new THREE.BoxGeometry(0.035, 0.1, 0.02), Math.sin(i * 0.785) * 0.075, 0.16 + Math.cos(i * 0.785) * 0.075, 0, c, { rz: -i * 0.785, ry: 0.4 }); g.add(new THREE.ConeGeometry(0.035, 0.09, 8), 0, 0.16, 0.04, 0xa63d2d, { rx: 1.571 }); bx(g, 0.16, 0.03, 0.1, 0, 0, 0, 0x3b4248); },
  hull: (g, c) => { g.add(new THREE.CylinderGeometry(0.15, 0.15, 0.26, 14, 1, true, 0, Math.PI), 0, 0.02, 0, c, { rz: 1.571 }); for (const x of [-0.13, 0, 0.13]) g.add(new THREE.TorusGeometry(0.15, 0.015, 5, 12, Math.PI), x, 0.02, 0, 0x8fa3b1, { ry: 1.571 }); },
  laser: (g, c) => { cy(g, 0.05, 0.3, 0, 0.13, 0, 0xc6ccd2, { rz: 1.571 }); cy(g, 0.055, 0.06, -0.08, 0.13, 0, 0x33393f, { rz: 1.571 }); cy(g, 0.03, 0.06, 0.17, 0.13, 0, c, { rz: 1.571 }); bx(g, 0.24, 0.06, 0.12, 0, 0, 0, 0x4a5863); },
  book: (g, c) => { bx(g, 0.26, 0.05, 0.2, 0, 0, 0, c); bx(g, 0.25, 0.03, 0.19, 0.005, 0.01, 0.01, 0xf4efe3); bx(g, 0.24, 0.05, 0.19, 0, 0.05, 0, 0xa63d2d, { ry: 0.3 }); bx(g, 0.08, 0.01, 0.08, 0, 0.1, 0, 0xc99a3c, { ry: 0.3 }); },
  scroll: (g, c) => { bx(g, 0.28, 0.015, 0.22, 0, 0, 0, c); for (const x of [-0.14, 0.14]) cy(g, 0.03, 0.26, x, 0.03, 0, 0xc99a3c, { rx: 1.571 }); for (const [x, z] of [[-0.07, 0.05], [0, -0.05], [0.06, 0.03], [-0.02, 0.08], [0.08, -0.07]]) g.add(new THREE.OctahedronGeometry(0.018), x, 0.025, z, 0xffe9a0); },
};
export const SHAPE2 = { oel: 'barrel', eis: 'ice', silber: 'lump', titanerz: 'lump', milch: 'churn', beeren: 'basket', kaffee: 'sack', kaese: 'cheese', marmelade: 'jar', moebel: 'chair', fahrrad: 'bike', telefon: 'phone', computer: 'computer', kunststoff: 'block', titan: 'ingot', gummi: 'tyre', treibstoff: 'barrel', silizium: 'wafer', prozessor: 'chip', solarzelle: 'panel', turbine: 'fan', rumpf: 'hull', laser: 'laser', supraleiter: 'coil', sternkern: 'core', rezeptur: 'paper', flugbuch: 'book', sternkarte: 'scroll' };
