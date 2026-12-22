import type Phaser from 'phaser';
import { css, dark, el, fill, glow, gloss, INK, light, limb, line, paintTex, plate, poly, rr, shard, vol, type C } from './paint';
import type { OreKind } from '../logic/baseMap';
import { miner } from './sprites';

const TAU = Math.PI * 2;
export const BELT_FRAMES = 8;
const FRAMES = 4;

const rivets = (g: C, q: number[]) => { for (let i = 0; i < q.length; i += 2) { fill(g, el(q[i], q[i + 1], 1.9), INK, 0.75); fill(g, el(q[i] - 0.4, q[i + 1] - 0.4, 1.1), 0xf0f4f8, 0.9); } };
/** Sockel und farbiges Gehäuse, für alle Maschinen gleich. */
function casing(g: C, color: number) {
  plate(g, 2.5, 3, 59, 58.5, 8, 0x4a4658, 2);
  plate(g, 6, 5.5, 52, 51, 7, color, 1.4);
  rivets(g, [10.5, 10, 53.5, 10, 10.5, 52, 53.5, 52]);
  for (let q = 0; q < 5; q++) line(g, 0x1c1826, 1.6, [20 + q * 6, 59.3, 23 + q * 6, 59.3]);
}
/** Vertiefung im Gehäuse. */
function pit(g: C, p: Path2D, color = 0x1c1428) {
  g.strokeStyle = css(INK); g.lineWidth = 3.4; g.stroke(p);
  g.strokeStyle = css(0xffffff, 0.22); g.lineWidth = 1; g.stroke(p);
  fill(g, p, color);
}
function fire(g: C, x: number, y: number, w: number, h: number, i: number, hot = 1) {
  glow(g, x, y - h * 0.35, w * 1.1, 0xff7a1f, 0.85 * hot);
  for (const [k, c] of [[1, 0xd93a10], [0.72, 0xff8a2b], [0.42, 0xffe07a]] as const) {
    const p = new Path2D();
    p.moveTo(x - (w / 2) * k, y);
    for (let q = 0; q < 3; q++) {
      const l = x - (w / 2) * k + (w * k * q) / 3, s = (w * k) / 3, top = y - h * k * (q === 1 ? 1 : 0.68) * (0.86 + 0.16 * Math.sin((i / FRAMES) * TAU + q * 2.1 + k * 3));
      p.quadraticCurveTo(l, y - h * k * 0.4, l + s / 2 + Math.sin((i / FRAMES) * TAU + q) * 1.3, top);
      p.quadraticCurveTo(l + s, y - h * k * 0.4, l + s, y - h * k * (q < 2 ? 0.22 : 0));
    }
    p.closePath();
    fill(g, p, c);
  }
}
function cog(g: C, x: number, y: number, r: number, color: number, a: number, teeth = 8, ln = 1.7) {
  const q: number[] = [];
  for (let i = 0; i < teeth; i++) for (const [d, R] of [[-0.3, 0.76], [-0.19, 1], [0.19, 1], [0.3, 0.76]]) { const b = a + ((i + d) / teeth) * TAU; q.push(x + Math.cos(b) * r * R, y + Math.sin(b) * r * R); }
  vol(g, poly(...q), color, x, y, r, { line: ln });
  fill(g, el(x, y, r * 0.36), INK, 0.85);
  fill(g, el(x, y, r * 0.18), light(color, 0.3));
}
function bolt(g: C, x: number, y: number, s: number, color = 0xffe14d) {
  const p = poly(x + 2 * s, y - 9 * s, x - 6 * s, y + 1.5 * s, x - 1 * s, y + 1.5 * s, x - 2.5 * s, y + 9 * s, x + 6 * s, y - 2 * s, x + 1 * s, y - 2 * s);
  g.strokeStyle = css(INK); g.lineWidth = 3 * Math.min(1, s + 0.2); g.stroke(p);
  fill(g, p, color);
}
function stack(g: C, x: number, y: number, w: number, h: number, color: number) {
  plate(g, x, y, w, h, 2, color, 1.8);
  plate(g, x - 1.5, y, w + 3, 4.5, 1.5, light(color, 0.15), 1.5);
  fill(g, rr(x + 1.5, y + 0.8, w - 3, 2.2, 1), 0x0c0812);
}
function ingot(g: C, x: number, y: number, color: number, s = 1) {
  const p = poly(x - 7 * s, y + 3.5 * s, x - 4.5 * s, y - 3.5 * s, x + 4.5 * s, y - 3.5 * s, x + 7 * s, y + 3.5 * s);
  vol(g, p, color, x, y, 7 * s, { line: 1.5, rough: 0.2 });
  fill(g, poly(x - 4 * s, y - 2.7 * s, x + 4 * s, y - 2.7 * s, x + 4.8 * s, y - 0.7 * s, x - 4.8 * s, y - 0.7 * s), 0xffffff, 0.45);
}

/** Zeichnungen der Maschinen (64 × 64), i = Bewegungsbild 0 bis 3. */
const DRAW: Record<string, [number, (g: C, i: number) => void]> = {
  mine: [0x3f8fd8, (g, i) => {
    pit(g, el(32, 33, 19.5), 0x3a2a20);
    for (let q = 0; q < 10; q++) { const a = q * 2.5; vol(g, el(32 + Math.cos(a) * 15, 33 + Math.sin(a) * 15, 2.6 + (q % 3)), 0x7a6450, 32 + Math.cos(a) * 15, 33 + Math.sin(a) * 15, 3, { line: 0.8 }); }
    for (let q = 0; q < 3; q++) { const a = (q / 3) * TAU + (i / FRAMES) * (TAU / 3); vol(g, poly(32 + Math.cos(a - 0.5) * 6, 33 + Math.sin(a - 0.5) * 6, 32 + Math.cos(a - 0.12) * 15.5, 33 + Math.sin(a - 0.12) * 15.5, 32 + Math.cos(a + 0.36) * 14, 33 + Math.sin(a + 0.36) * 14, 32 + Math.cos(a + 0.6) * 6, 33 + Math.sin(a + 0.6) * 6), 0xd5dce6, 32, 33, 15, { line: 1.6 }); }
    vol(g, el(32, 33, 6.4), 0xffc24a, 32, 33, 6.4, { line: 1.7 });
    for (const x of [11, 47]) plate(g, x, 28.5, 7, 9, 2, 0xffc24a, 1.5);
  }],
  schmelze: [0xe8643a, (g, i) => {
    stack(g, 42, 3, 10, 18, 0x6a6478);
    vol(g, new Path2D('M11 53 L11 31 Q11 15 28 15 Q45 15 45 31 L45 53Z'), 0x9a4a32, 28, 34, 22, { line: 2 });
    for (const [x, y] of [[14, 24], [22, 18], [31, 18], [38, 24]]) line(g, 0x4a1c14, 1.3, [x, y, x + 5, y + 1], 0.7);
    pit(g, rr(16, 31, 24, 19, 7), 0x3a0f0a);
    fire(g, 28, 49.5, 21, 18, i);
    for (const x of [22, 28, 34]) line(g, INK, 1.7, [x, 32, x, 50], 0.8);
    ingot(g, 51, 47, 0xffb060, 0.72); ingot(g, 51, 40.5, 0xd8d0e6, 0.72);
  }],
  lager: [0x7a5c3a, (g) => {
    const box = (x: number, y: number, w: number, h: number, c: number) => { plate(g, x, y, w, h, 2, c, 1.8); line(g, dark(c, 0.55), 1.8, [x + 2, y + 2, x + w - 2, y + h - 2], 0.75); plate(g, x, y, w, 4, 1.5, light(c, 0.12), 0.8); plate(g, x, y + h - 4, w, 4, 1.5, light(c, 0.05), 0.8); };
    box(9, 9, 22, 21, 0xc98d4f); box(33, 11, 21, 19, 0xb57a44); box(10, 32, 19, 20, 0xa86c3c); box(31, 32, 23, 20, 0xd39a5a);
    plate(g, 37.5, 38, 10, 8, 1.5, 0xf0e4c8, 1.1); fill(g, rr(39.5, 40.5, 6, 1.3, 0.5), INK, 0.6); fill(g, rr(39.5, 43, 4, 1.3, 0.5), INK, 0.6);
    line(g, 0xffe14d, 2.4, [20, 9, 20, 30], 0.9);
  }],
  werkbank: [0x4fae5c, (g, i) => {
    plate(g, 9, 24, 46, 27, 3, 0xb97f48, 2);
    for (const y of [31, 38, 45]) line(g, 0x6e4422, 1.2, [11, y, 53, y], 0.6);
    cog(g, 22, 37, 9.5, 0xc4ccd8, (i / FRAMES) * (TAU / 8));
    cog(g, 34.5, 30.5, 6, 0xffb060, -(i / FRAMES) * (TAU / 6) + 0.3, 6);
    limb(g, 0x8a5a30, 3, [42, 47, 50, 37]); plate(g, 45.5, 30.5, 10, 6.5, 1.8, 0x9aa4b4, 1.6);
    plate(g, 9, 9, 46, 11, 2, 0x3a4a44, 1.5);
    limb(g, 0xc4ccd8, 1.9, [15, 12, 15, 18], 1); limb(g, 0xffb020, 2.2, [23, 12, 23, 17.5], 1); limb(g, 0xc4ccd8, 1.9, [30, 12, 33, 17.5, 36, 12], 1); fill(g, el(46, 14.5, 3), 0xff5a4a);
  }],
  waffenschmiede: [0xc83c54, (g, i) => {
    pit(g, rr(9, 10, 46, 43, 5), 0x3a1420);
    // Amboss mit Klinge
    vol(g, poly(12, 32, 46, 32, 53, 35, 44, 40, 39, 41, 40, 46, 46, 51, 20, 51, 26, 46, 26, 41, 17, 39), 0x8a93a6, 32, 40, 20, { line: 2 });
    const hot = i === 1 ? 1 : 0.65;
    glow(g, 31, 29, 18, 0xff8a2b, hot);
    vol(g, poly(15, 27.5, 42, 27.5, 48, 30, 42, 32, 15, 32), 0xffb050, 31, 30, 17, { line: 1.5, rough: 0 });
    const h = [0, 7, 3, 0][i];
    limb(g, 0x8a5a30, 3.2, [51, 11 + h * 0.6, 38, 17 + h]); plate(g, 30, 12 + h, 10, 9, 2, 0xc4ccd8, 1.7);
    if (i === 1) for (const [x, y] of [[22, 22], [27, 18], [46, 23], [18, 26]]) fill(g, el(x, y, 1.4), 0xffe07a);
  }],
  ruestungsschmiede: [0x6876d8, (g) => {
    pit(g, rr(9, 9, 46, 45, 5), 0x1c1c48);
    glow(g, 32, 32, 24, 0x9fb0ff, 0.5);
    for (const s of [-1, 1]) vol(g, el(32 + s * 15, 22, 7, 6), 0x9aa8c0, 32 + s * 15, 22, 7, { line: 1.8 });
    vol(g, new Path2D('M20 17 Q26 21 27 15 L37 15 Q38 21 44 17 L45 33 Q43 47 32 51 Q21 47 19 33Z'), 0xc8d2e2, 32, 32, 19, { line: 2 });
    line(g, 0x5a6880, 1.6, [32, 20, 32, 49], 0.7); line(g, 0x5a6880, 1.4, [21, 34, 27, 37, 32, 36, 37, 37, 43, 34], 0.7);
    vol(g, poly(32, 23, 37, 28, 32, 34, 27, 28), 0x4da6ff, 32, 28, 6, { line: 1.3, rough: 0 }); gloss(g, 30.4, 26.6, 1.3, 0.8, 0.9);
    gloss(g, 24, 25, 1.6, 5, 0.5, 0.1);
  }],
  hochofen: [0x6d7788, (g, i) => {
    stack(g, 43, 2.5, 11, 24, 0x59627a);
    vol(g, poly(14, 54, 17, 27, 22, 12, 37, 12, 42, 27, 45, 54), 0x8a93a4, 29, 34, 24, { line: 2 });
    for (const [y, w] of [[19, 9.5], [27, 12.5]]) { line(g, INK, 4, [29.5 - w, y, 29.5 + w, y], 0.75); line(g, 0xb8c2d0, 1.7, [29.5 - w, y - 0.5, 29.5 + w, y - 0.5]); }
    pit(g, new Path2D('M19 51 L19 40 Q19 31 29.5 31 Q40 31 40 40 L40 51Z'), 0x3a0f0a);
    fire(g, 29.5, 50.5, 19, 20, i);
    glow(g, 29.5, 13, 9, 0xff9a3d, 0.7);
    // Stahl läuft in die Rinne
    plate(g, 42, 46, 14, 9, 2, 0x4a4658, 1.5); fill(g, rr(43.5, 48, 11, 4.5, 1.5), 0xff9a3d); fill(g, rr(44 + i * 2, 49, 5, 1.6, 0.8), 0xffe9a8); glow(g, 49, 50, 9, 0xff8a2b, 0.5);
  }],
  kessel: [0xb8432e, (g, i) => {
    stack(g, 9, 3, 9, 17, 0x6a6478);
    vol(g, rr(13, 12, 39, 26, 12), 0xd85a3c, 32, 24, 20, { line: 2 });
    for (const x of [22, 42]) { line(g, INK, 4.4, [x, 13, x, 37], 0.7); line(g, 0xffc24a, 2.2, [x, 13, x, 37]); }
    vol(g, el(32, 23, 7), 0xf4eedc, 32, 23, 7, { line: 1.8, rough: 0 });
    const a = -0.9 + Math.sin((i / FRAMES) * TAU) * 0.35; line(g, 0xd02030, 1.7, [32, 23, 32 + Math.sin(a + 1.2) * 5, 23 - Math.cos(a + 1.2) * 5]); fill(g, el(32, 23, 1.4), INK);
    pit(g, rr(15, 40, 34, 13, 4), 0x3a0f0a);
    fire(g, 32, 52.5, 30, 12, i);
    for (const x of [22, 28.7, 35.3, 42]) line(g, INK, 1.7, [x, 41, x, 53], 0.8);
  }],
  generator: [0x8a4fc8, (g, i) => {
    pit(g, el(32, 32, 21.5), 0x2a1a40);
    for (let q = 0; q < 8; q++) { const a = (q / 8) * TAU; plate(g, 32 + Math.cos(a) * 18 - 3.4, 32 + Math.sin(a) * 18 - 3.4, 6.8, 6.8, 2, 0xe08a3a, 1.3); }
    cog(g, 32, 32, 14.5, 0xb8a8d8, (i / FRAMES) * (TAU / 8), 8, 1.8);
    vol(g, el(32, 32, 9.6), 0x4a2f70, 32, 32, 9.6, { line: 1.7 });
    glow(g, 32, 32, 17, 0xffe14d, 0.4 + (i % 2) * 0.18);
    bolt(g, 32, 32, 0.88);
  }],
  glutofen: [0x5c4045, (g, i) => {
    for (const q of [[8, 17, 13, 22, 10, 30], [56, 27, 52, 33, 56, 41], [8, 49, 15, 47]]) { line(g, 0xc9300c, 3.6, q, 0.8); line(g, 0xffa040, 1.5, q); }
    vol(g, new Path2D('M12 55 L12 30 Q12 10 32 10 Q52 10 52 30 L52 55Z'), 0x7a565a, 32, 32, 24, { line: 2.1, rough: 1 });
    pit(g, new Path2D('M17 52 L17 32 Q17 16 32 16 Q47 16 47 32 L47 52Z'), 0x2a0c0a);
    fire(g, 32, 51.5, 29, 32, i);
    for (const [x, r] of [[22, 3.6], [29, 4.4], [37, 4], [43, 3]]) { vol(g, el(x, 50, r, r * 0.75), 0x8a2a14, x, 50, r, { line: 1.2 }); fill(g, el(x, 49.4, r * 0.4), 0xffb03a); }
    vol(g, el(52, 13, 9), 0x2a1a40, 52, 13, 9, { line: 1.8 }); bolt(g, 52, 13, 0.72);
  }],
  montagewerk: [0x47758c, (g, i) => {
    pit(g, rr(8, 9, 48, 31, 4), 0x16303c);
    plate(g, 7, 42, 50, 12, 3, 0x3c4654, 1.8);
    for (let q = 0; q < 5; q++) { const x = 10 + ((q * 10 + i * 2.5) % 46); fill(g, poly(x, 45, x + 4.5, 48, x, 51), 0x6fd6ff, 0.9); }
    const d = [0, 3, 5, 2][i];
    cog(g, 43, 41, 8.5, 0xdfeaf0, 0.2);
    limb(g, 0xffd23a, 5.4, [17, 17, 31, 13 + d * 0.4, 42, 21 + d], 2);
    line(g, 0xffffff, 1.5, [18, 15.5, 30, 12 + d * 0.4], 0.6);
    for (const s of [-1, 1]) limb(g, 0xc4ccd8, 2.2, [42, 22 + d, 42 + s * 5, 26 + d, 42 + s * 4, 30.5 + d], 1.3);
    for (const [x, y, r] of [[17, 17, 6.4], [31, 13 + d * 0.4, 4.2], [42, 21 + d, 3.8]]) vol(g, el(x, y, r), 0xe8443a, x, y, r, { line: 1.7 });
    fill(g, el(12, 35, 1.8), i % 2 ? 0x5fe88a : 0x2a7a48); fill(g, el(17.5, 35, 1.8), 0xffb020);
  }],
  roboterwerk: [0x80507c, (g, i) => {
    pit(g, rr(9, 8, 46, 46, 5), 0x2c1630);
    for (const x of [15, 49]) limb(g, 0x9a94ac, 2.4, [x, 9, x, 19 + (i % 2)], 1.3);
    glow(g, 32, 34, 25, 0xffb52e, 0.4);
    plate(g, 12, 47, 40, 6, 2, 0xffc24a, 1.6);
    for (let q = 0; q < 5; q++) fill(g, poly(14 + q * 8, 52.5, 18 + q * 8, 52.5, 21 + q * 8, 47.5, 17 + q * 8, 47.5), INK, 0.8);
    g.save(); g.translate(32, 33); g.scale(0.88, 0.88); miner(g, -4, -1 - (i === 1 ? 1 : 0), (i % 4) * 0.6); g.restore();
    if (i === 2) { glow(g, 49, 21, 9, 0x9fe8ff, 1); fill(g, el(49, 21, 1.8), 0xffffff); }
  }],
  elektronikwerk: [0x2f8f7a, (g, i) => {
    pit(g, rr(8.5, 8.5, 47, 46, 5), 0x0f3a34);
    // Leiterbahnen, auf denen Strom läuft
    const paths = [[12, 18, 22, 18, 26, 24], [12, 46, 20, 46, 25, 40], [52, 18, 43, 18, 38, 24], [52, 46, 44, 46, 39, 40], [32, 11, 32, 20], [32, 52, 32, 44]];
    paths.forEach((q, k) => { line(g, 0xffc94a, 2.2, q, 0.9); fill(g, el(q[0], q[1], 2.6), 0xffc94a); fill(g, el(q[0], q[1], 1.1), INK); if ((k + i) % 3 === 0) { glow(g, q[2], q[3], 6, 0x9fffe0, 1); fill(g, el(q[2], q[3], 1.6), 0xffffff); } });
    for (const k of [24, 30, 36]) for (const [x, y, w, h] of [[k, 17.5, 3.4, 29], [17.5, k, 29, 3.4]]) plate(g, x, y, w, h, 1, 0xe8d48a, 0.9);
    plate(g, 20.5, 20.5, 23, 23, 3, 0x2a2c3c, 2);
    plate(g, 26, 26, 12, 12, 2, 0x5fe8b8, 1.3);
    glow(g, 32, 32, 13, 0x7dffc8, 0.35 + (i % 2) * 0.25);
    gloss(g, 29, 28.6, 2, 1.1, 0.9);
  }],
  legierungsofen: [0x4a6fa5, (g, i) => {
    stack(g, 46, 3, 10, 15, 0x59627a);
    pit(g, rr(8.5, 20, 47, 34, 5), 0x1a2440);
    glow(g, 26, 40, 24, 0xff8a2b, 0.45);
    // Tiegel an der Achse, kippt und gießt
    limb(g, 0x9aa4b4, 3.4, [10, 23, 44, 23]);
    vol(g, poly(12, 17, 40, 17, 36.5, 37, 31, 41, 21, 41, 15.5, 37), 0x7a8498, 26, 28, 15, { line: 2 });
    fill(g, el(26, 17.5, 13, 3.6), INK); fill(g, el(26, 17.6, 11, 2.5), 0xff9a3d); fill(g, el(23 + i, 17.3, 5, 1.2), 0xffe9a8); glow(g, 26, 16, 13, 0xff9a3d, 0.7);
    line(g, INK, 5.4, [26, 40, 26, 48]); line(g, 0xffa040, 3.2, [26, 40, 26, 48]); line(g, 0xffe9a8, 1.3, [26, 40 + i, 26, 43 + i]);
    plate(g, 12, 45.5, 28, 9, 2, 0x4a4658, 1.7); fill(g, rr(14.5, 47.3, 23, 4, 1.5), 0xff9a3d); fill(g, rr(16 + i * 4, 48.2, 6, 1.6, 0.8), 0xffe9a8);
    ingot(g, 48, 49, 0x5a8fd0, 0.78); ingot(g, 48, 42, 0x5a8fd0, 0.78);
  }],
  labor: [0xb8aed0, (g, i) => {
    pit(g, rr(8.5, 8.5, 47, 46, 5), 0x2a2040);
    glow(g, 27, 40, 24, 0xb45cff, 0.6);
    plate(g, 9.5, 49, 45, 5, 1.5, 0x8a80a4, 1.3);
    // Kolben
    const flask = new Path2D('M22.5 12 L31.5 12 L31.5 25 L43 45 Q44.5 49.5 39 49.5 L15 49.5 Q9.5 49.5 11 45 L22.5 25Z');
    g.strokeStyle = css(INK); g.lineWidth = 3.6; g.stroke(flask);
    fill(g, flask, 0xdceaf8, 0.4);
    g.save(); g.clip(flask);
    const s = Math.sin((i / FRAMES) * TAU);
    fill(g, new Path2D(`M8 ${35 + s} Q18 ${33 - s} 27 ${35 + s} T46 ${35 - s} L46 52 L8 52Z`), 0xa04cf0); fill(g, new Path2D(`M8 ${35 + s} Q18 ${33 - s} 27 ${35 + s} T46 ${35 - s} L46 ${37 - s} Q27 ${38 + s} 8 ${37 + s}Z`), 0xe0b0ff);
    for (const [x, y, r] of [[20, 45, 2.2], [31, 43, 2.8], [26, 47, 1.6]]) { const q = y - ((i * 2.4 + x) % 8); fill(g, el(x, q, r), 0xf0d8ff, 0.85); }
    g.restore();
    line(g, 0xffffff, 2, [24.8, 15, 24.8, 26, 17, 40], 0.75);
    plate(g, 20.5, 9.5, 13, 4, 1.5, 0xc98d4f, 1.4);
    // Reagenzgläser
    for (const [x, c] of [[44, 0x5fe88a], [50.5, 0xffb52e]]) { plate(g, x - 2.4, 20, 4.8, 23, 2.4, 0xdceaf8, 1.3); fill(g, rr(x - 1.6, 30 + (x === 44 ? 0 : 3), 3.2, 12 - (x === 44 ? 0 : 3), 1.6), c); }
    plate(g, 40.5, 26, 13.5, 3, 1, 0x8a5a30, 1.1);
  }],
  handelsposten: [0x3f8fb0, (g, i) => {
    pit(g, rr(8.5, 8.5, 47, 46, 5), 0x12303f);
    // Funkmast
    for (const q of [[32, 14, 23, 41], [32, 14, 41, 41]]) limb(g, 0xc4ccd8, 2.4, q, 1.4);
    for (const [y, w] of [[23, 3.2], [30, 5.4], [36, 7.4]]) line(g, 0xc4ccd8, 1.5, [32 - w, y, 32 + w, y - 3.5]);
    for (let k = 0; k < 2; k++) { const r = 10 + k * 7, a = (i + 3 - k) % 4 < 2 ? 1 : 0.3; for (const m of [0, Math.PI]) { g.lineCap = 'round'; for (const [w, c] of [[4.4, INK], [2.2, 0x9fe8ff]] as const) { g.strokeStyle = css(c, a); g.lineWidth = w; g.beginPath(); g.arc(32, 15, r, m - 0.6, m + 0.6); g.stroke(); } } }
    glow(g, 32, 14, 9, 0xff5a4a, i % 2 ? 0.9 : 0.4); vol(g, el(32, 14, 3.8), 0xff5a4a, 32, 14, 3.8, { line: 1.5 });
    // Kisten mit Ware und Münzen
    plate(g, 11, 38, 21, 15.5, 2, 0xc98d4f, 1.8); line(g, 0x6e4422, 1.7, [13, 40, 30, 51.5], 0.75); plate(g, 11, 38, 21, 4, 1.5, 0xe0a868, 0.8);
    for (let k = 0; k < 3; k++) for (const x of k < 2 ? [40, 49] : [44.5]) { vol(g, el(x, 50.5 - k * 4, 5, 3), 0xffc930, x, 50.5 - k * 4, 5, { line: 1.3 }); fill(g, el(x, 49.8 - k * 4, 2.6, 1.2), 0xfff0a0, 0.9); }
  }],
  ausgabe: [0x8a6a42, (g) => {
    pit(g, rr(8.5, 8.5, 47, 46, 5), 0x2c1e14);
    plate(g, 11, 10.5, 42, 24, 2.5, 0xc98d4f, 2);
    for (const y of [17, 23.5]) line(g, 0x7a4c26, 1.4, [13, y, 51, y], 0.7);
    for (const x of [14.5, 45]) plate(g, x, 10.5, 4.5, 24, 1, 0x9aa4b4, 1.1);
    pit(g, rr(21, 24, 22, 28, 3), 0x120c18);
    // Pfeil nach draußen
    glow(g, 32, 42, 17, 0xffe14d, 0.5);
    vol(g, poly(27.5, 27, 36.5, 27, 36.5, 40, 43.5, 40, 32, 54, 20.5, 40, 27.5, 40), 0xffd23a, 32, 40, 13, { line: 2, rough: 0.1 });
  }],
};
const drill = (find: number) => [0xd8962a, (g: C, i: number) => {
  pit(g, el(32, 35, 20.5), 0x1a1026);
  for (let q = 0; q < 12; q++) { const a = (q / 12) * TAU; vol(g, el(32 + Math.cos(a) * 18.5, 35 + Math.sin(a) * 18.5, 3.2), 0x5a4a5c, 32 + Math.cos(a) * 18.5, 35 + Math.sin(a) * 18.5, 3.2, { line: 0.9 }); }
  plate(g, 20, 5, 24, 13, 3, 0x7a8294, 1.9); rivets(g, [24, 11.5, 40, 11.5]);
  vol(g, poly(20.5, 19, 43.5, 19, 32, 51), 0xd5dce6, 32, 28, 16, { line: 2 });
  g.save(); g.clip(poly(20.5, 19, 43.5, 19, 32, 51));
  for (let q = -1; q < 5; q++) { const y = 18 + q * 8 + i * 2; line(g, INK, 2.4, [18, y + 5, 46, y - 2], 0.8); line(g, 0xffffff, 1.1, [18, y + 7, 46, y], 0.6); }
  g.restore();
  glow(g, 49, 49, 13, find, 0.7);
  shard(g, 45, 56, 11, 3, -0.3, find, 1.4); shard(g, 53, 56, 10, 3, 0.3, find, 1.4); shard(g, 49, 57, 16, 3.4, 0, find, 1.4);
}] as [number, (g: C, i: number) => void];
DRAW.bohrer1 = drill(0x4da6ff);
DRAW.bohrer2 = drill(0x7ff0ff);
DRAW.bohrer3 = drill(0xff5a2b);

const lump = (g: C, c: number, hi: number) => {
  vol(g, poly(2.5, 10.5, 4, 5, 8.5, 2.5, 13.5, 4, 15.8, 9, 13.5, 14, 8, 15.8, 4, 14), c, 9, 9, 7.5, { line: 1.5 });
  fill(g, poly(5, 6, 8.6, 4, 9.5, 7, 6.5, 8.5), hi, 0.85); fill(g, poly(11, 9, 13.6, 8, 13.2, 11.5, 11, 12), hi, 0.5);
};
const gemItem = (g: C, c: number) => { shard(g, 5, 15, 9, 2.6, -0.3, c, 1.2); shard(g, 13, 15, 8.4, 2.6, 0.3, c, 1.2); shard(g, 9, 16, 14, 3.2, 0, c, 1.3); };
const ITEMS: Record<string, (g: C) => void> = {
  kohle: (g) => lump(g, 0x3c3c4c, 0x9a9ab4),
  eisenerz: (g) => lump(g, 0x857a9c, 0xe0d8f0),
  kupfererz: (g) => lump(g, 0x3a9a68, 0xffb070),
  stahl: (g) => { ingot(g, 9, 9.5, 0x8fa4ba); },
  eisenbarren: (g) => { ingot(g, 9, 9.5, 0xd8d0e6); },
  kupferbarren: (g) => { ingot(g, 9, 9.5, 0xff9a4d); },
  waffenteil: (g) => { limb(g, 0xc4ccd8, 2.6, [4, 14, 12.5, 5.5], 1.3); cog(g, 11.5, 6.5, 5, 0xc4ccd8, 0.2, 6, 1.3); cog(g, 5.5, 13, 3.6, 0xffb060, 0, 6, 1.2); },
  kristallerz: (g) => gemItem(g, 0x4da6ff),
  leuchterz: (g) => { glow(g, 9, 9, 9, 0x7ff0ff, 0.6); gemItem(g, 0x7ff0ff); },
  glutstein: (g) => { lump(g, 0x8a2410, 0xff8a3d); glow(g, 9, 9, 8, 0xff6a1f, 0.7); line(g, 0xffd76a, 1.3, [4.5, 10.5, 8, 8.5, 10, 11, 13.5, 8]); },
  magneterz: (g) => {
    for (const [w, c] of [[7.6, INK], [4.6, 0xe8443a], [1.2, 0xffb0a0]] as const) { g.strokeStyle = css(c); g.lineWidth = w; g.lineCap = 'butt'; g.beginPath(); g.moveTo(4.2, 15.6); g.lineTo(4.2, 8); g.arc(9, 8, 4.8, Math.PI, 0); g.lineTo(13.8, 15.6); g.stroke(); }
    for (const x of [1.8, 11.4]) { fill(g, rr(x - 0.8, 11.6, 6.4, 5.4, 0.8), INK); fill(g, rr(x + 0.2, 12.4, 4.4, 3.6, 0.5), 0xe8f2f7); }
  },
  titanerz: (g) => lump(g, 0x3f8fb0, 0xd8f6ff),
  quarz: (g) => { shard(g, 5, 15, 9, 2.8, -0.35, 0xf2d6ea, 1.2); shard(g, 13, 15, 8, 2.8, 0.35, 0xf2d6ea, 1.2); shard(g, 9, 16, 14, 3.6, 0, 0xffeef8, 1.3); },
  titanbarren: (g) => { ingot(g, 9, 9.5, 0x7fd6f0); },
  titanstahl: (g) => { ingot(g, 9, 9.5, 0x4a7fc0); line(g, 0xffffff, 1.4, [5.5, 11.2, 12.5, 11.2], 0.8); },
  glas: (g) => { const p = rr(2.5, 2.5, 13, 13, 2); g.strokeStyle = css(INK); g.lineWidth = 2.6; g.stroke(p); fill(g, p, 0xbfeef8); fill(g, poly(4, 11, 11, 4, 14, 4, 4, 14), 0xffffff, 0.8); line(g, 0x5fa8c0, 1.2, [8, 14, 14, 8], 0.8); },
  schaltkreis: (g) => { for (const k of [5, 9, 13]) { line(g, INK, 2.8, [k, 1.2, k, 16.8]); line(g, INK, 2.8, [1.2, k, 16.8, k]); } for (const k of [5, 9, 13]) { line(g, 0xffd23a, 1.4, [k, 1.4, k, 16.6]); line(g, 0xffd23a, 1.4, [1.4, k, 16.6, k]); } plate(g, 3.6, 3.6, 10.8, 10.8, 1.5, 0x2f9f7a, 1.3); fill(g, rr(6.5, 6.5, 5, 5, 1), 0x9fffd8); },
  bauteil: (g) => cog(g, 9, 9, 8, 0x6fd6ff, 0.2, 8, 1.4),
  bernstein: (g) => { glow(g, 9, 11, 8, 0xffb52e, 0.5); vol(g, new Path2D('M9 1.5 Q15.6 8 15 12 Q13.8 16.6 9 16.6 Q4.2 16.6 3 12 Q2.4 8 9 1.5Z'), 0xffb52e, 9, 11, 7, { line: 1.4, rough: 0.1 }); fill(g, el(10, 12, 2, 1.4, 0.6), 0x7a3010, 0.7); gloss(g, 6.4, 9.4, 1, 1.9, 0.9, 0.3); },
};

export function paintMachines(tm: Phaser.Textures.TextureManager): void {
  for (const [k, [color, draw]] of Object.entries(DRAW)) paintTex(tm, `b-${k}`, 64, 64, (g, i) => { casing(g, color); draw(g, i); }, FRAMES);
  for (const [k, draw] of Object.entries(ITEMS)) paintTex(tm, `i-${k}`, 18, 18, draw);
  // Band läuft nach rechts; vier Pfeile je zwei Felder, damit sich das Bild nahtlos wiederholt
  paintTex(tm, 'b-band', 32, 32, (g, i) => {
    fill(g, rr(0, 1.5, 32, 29, 0), INK);
    const f = g.createLinearGradient(0, 5, 0, 27);
    f.addColorStop(0, css(0x37324a)); f.addColorStop(0.5, css(0x5e5876)); f.addColorStop(1, css(0x37324a));
    g.fillStyle = f; g.fillRect(0, 5.5, 32, 21);
    const off = (i / BELT_FRAMES) * 16;
    for (let x = -16 + off; x < 34; x += 8) line(g, 0x1c1828, 1.3, [x, 6, x, 26], 0.6);
    for (let x = -16 + off; x < 40; x += 16) { line(g, 0x1c1828, 5, [x, 10.5, x + 5.5, 16, x, 21.5], 0.8); line(g, 0xffd23a, 2.7, [x, 10.5, x + 5.5, 16, x, 21.5], 0.95); }
    for (const y of [2.6, 26.4]) { g.fillStyle = css(0x9a94ac); g.fillRect(0, y, 32, 3); g.fillStyle = css(0xffffff, 0.4); g.fillRect(0, y, 32, 1); }
    for (const x of [6, 26]) for (const y of [4.1, 27.9]) fill(g, el(x, y, 1), INK, 0.8);
  }, BELT_FRAMES);
  const rail = (g: C) => {
    fill(g, rr(0, 1.5, 32, 29, 0), INK);
    const f = g.createLinearGradient(0, 5, 0, 27);
    f.addColorStop(0, css(0x37324a)); f.addColorStop(0.5, css(0x5e5876)); f.addColorStop(1, css(0x37324a));
    g.fillStyle = f; g.fillRect(0, 5.5, 32, 21);
    for (const y of [2.6, 26.4]) { g.fillStyle = css(0x9a94ac); g.fillRect(0, y, 32, 3); g.fillStyle = css(0xffffff, 0.4); g.fillRect(0, y, 32, 1); }
  };
  const upright = (g: C, draw: (g: C) => void) => { g.save(); g.translate(16, 16); g.rotate(Math.PI / 2); g.translate(-16, -16); draw(g); g.restore(); };
  // Teiler: Drehscheibe, von der ein Pfeil in jede Richtung zeigt
  paintTex(tm, 'b-teiler', 32, 32, (g) => {
    rail(g); upright(g, rail);
    vol(g, el(16, 16, 13), 0x4a5a78, 16, 16, 13, { line: 1.8 });
    for (let k = 0; k < 4; k++) { g.save(); g.translate(16, 16); g.rotate((k * TAU) / 4); const p = poly(5.2, -4.4, 11.4, 0, 5.2, 4.4); g.strokeStyle = css(INK); g.lineWidth = 2.4; g.stroke(p); fill(g, p, 0x6fd6ff); g.restore(); }
    vol(g, el(16, 16, 3.4), 0xffd23a, 16, 16, 3.4, { line: 1.4 });
  });
  // Kreuzung: ein Band führt als Brücke über das andere
  paintTex(tm, 'b-kreuzung', 32, 32, (g) => {
    upright(g, rail);
    fill(g, rr(0, 4, 32, 26, 0), 0x05020a, 0.45);
    rail(g);
    for (const x of [1.5, 28]) plate(g, x, 3, 2.6, 26, 1, 0xffd23a, 0.9);
    for (const x of [9, 17]) line(g, 0xffd23a, 2.2, [x, 11.5, x + 4.5, 16, x, 20.5], 0.8);
  });
  const halo = (key: string, c: number) => paintTex(tm, key, 120, 120, (g) => { const f = g.createRadialGradient(60, 60, 26, 60, 60, 60); f.addColorStop(0, css(c, 0.85)); f.addColorStop(0.5, css(c, 0.3)); f.addColorStop(1, css(c, 0)); g.fillStyle = f; g.fillRect(0, 0, 120, 120); });
  halo('stromglow', 0xffe14d);
  halo('kernglow', 0x7ff0ff);
  paintTex(tm, 'blitz', 22, 24, (g) => { vol(g, el(11, 12, 9.4), 0x3a2460, 11, 12, 9.4, { line: 1.5 }); bolt(g, 11, 12, 0.72); });
  paintTex(tm, 'kern', 18, 24, (g) => { glow(g, 9, 12, 9, 0x7ff0ff, 0.7); shard(g, 9, 22, 19, 4, 0, 0x7ff0ff, 1.4); });
  paintTex(tm, 'glutkern', 18, 24, (g) => { glow(g, 9, 12, 9, 0xff7a2b, 0.7); shard(g, 9, 22, 19, 4.2, 0, 0xff7a2b, 1.4); });
}

/** Farbe und Glanz der Erze im Boden. */
const ORES: Record<OreKind, [number, number]> = {
  eisen: [0x8a80a4, 0xe6def4], kupfer: [0x3aa870, 0xffb070], kohle: [0x3a3a4a, 0x9c9cb8], titan: [0x4aa0c4, 0xe0faff], quarz: [0xdcb4d0, 0xffffff],
};

/** Erzbrocken im Boden der Basis; vier Formen je Sorte. */
export function oreLump(g: C, x: number, y: number, kind: OreKind, r: number[]) {
  const [c, hi] = ORES[kind];
  [[-7, -5, 7], [7, 4, 6.4], [-6, 8, 4.6], [8, -8, 4]].forEach(([dx, dy, s], k) => {
    const px = x + dx + (r[k % r.length] - 0.5) * 5, py = y + dy + (r[(k + 1) % r.length] - 0.5) * 4, R = s * (0.85 + r[(k + 2) % r.length] * 0.35);
    const q = Array.from({ length: 7 }, (_, j) => { const a = (j / 7) * TAU + r[k % r.length] * 3, m = R * (0.82 + ((j * 7 + k * 3) % 5) * 0.07); return [px + Math.cos(a) * m, py + Math.sin(a) * m * 0.85]; }).flat();
    fill(g, el(px + 1.5, py + R * 0.6, R * 1.1, R * 0.6), 0x05020a, 0.4);
    vol(g, poly(...q), c, px, py, R, { line: 1.4 });
    fill(g, poly(px - R * 0.55, py - R * 0.2, px - R * 0.1, py - R * 0.65, px + R * 0.15, py - R * 0.25, px - R * 0.2, py), hi, 0.9);
    fill(g, el(px + R * 0.3, py + R * 0.2, R * 0.18), hi, 0.75);
  });
}
