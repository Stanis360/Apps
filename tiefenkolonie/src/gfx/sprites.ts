import type Phaser from 'phaser';
import { css, dark, el, fill, glow, gloss, INK, light, limb, line, mix, paintTex, plate, poly, rr, shard, vol, type C } from './paint';

const TAU = Math.PI * 2;
/** Bilder, die sich drehen, bekommen Licht von oben auf die Mitte. */
const FLAT = { l: [0, 0] as [number, number] };

function eye(g: C, x: number, y: number, r: number, color = 0xffe14d) {
  fill(g, el(x, y, r + 1.4), INK);
  glow(g, x, y, r * 2.6, color, 0.5);
  fill(g, el(x, y, r), color);
  fill(g, el(x - r * 0.3, y - r * 0.35, r * 0.38), 0xffffff, 0.95);
}
/** Beinpaare eines Tiers, das nach rechts schaut; laufen im Wechsel. */
function legs(g: C, xs: number[], cy: number, hip: number, len: number, w: number, color: number, i: number, n = 4) {
  xs.forEach((x, k) => {
    for (const s of [-1, 1]) {
      const swing = Math.sin((i / n) * TAU + k * Math.PI + (s > 0 ? Math.PI : 0)) * len * 0.26;
      const lean = (k - (xs.length - 1) / 2) * len * 0.3;
      const kx = x + lean * 0.6 + swing * 0.4, ky = cy + s * (hip + len * 0.5), fx = x + lean + swing - len * 0.12, fy = cy + s * (hip + len);
      limb(g, color, w, [x, cy + s * hip * 0.6, kx, ky, fx, fy]);
      line(g, light(color, 0.4), w * 0.35, [x, cy + s * hip * 0.6, kx, ky], 0.6);
    }
  });
}
const oval = (g: C, x: number, y: number, rx: number, ry: number, c: number, o = {}) => vol(g, el(x, y, rx, ry), c, x, y, Math.max(rx, ry), { ...FLAT, ...o });
/** Naht zwischen zwei Flügeldecken. */
const seam = (g: C, x0: number, x1: number, y: number) => { line(g, INK, 1.8, [x0, y, x1, y], 0.85); line(g, 0xffffff, 0.8, [x0 + 1, y - 1.4, x1 - 1, y - 1.4], 0.35); };

// ---- Helden ----

interface Suit { suit: number; helm: number; visor: number; pack: number; extra?: (g: C, bob: number) => void; behind?: (g: C, bob: number) => void; wide?: boolean }
const SUITS: Record<string, Suit> = {
  soldat: { suit: 0x3f9e54, helm: 0x5fd068, visor: 0xffe14d, pack: 0x2f6e4a },
  ingenieur: {
    suit: 0x5a6a86, helm: 0xffb020, visor: 0x7ff0ff, pack: 0x8a5a2a,
    behind: (g, b) => { limb(g, 0xc8cdd8, 2.6, [10, 24 - b, 6, 12 - b]); vol(g, el(6, 11 - b, 3.6), 0xc8cdd8, 6, 11 - b, 4, { line: 1.4 }); fill(g, el(6, 9 - b, 1.7), INK); },
    extra: (g, b) => { fill(g, rr(11, 6.5 - b, 22, 3.4, 1.7), INK, 0.4); plate(g, 19, 0.8 - b, 6, 8, 2, 0xffd76a, 1.2); },
  },
  geologe: {
    suit: 0x8a5a3c, helm: 0x4da6ff, visor: 0xfff0c2, pack: 0x5a3c2a,
    behind: (g, b) => { limb(g, 0x9a6a3c, 2.6, [12, 34 - b, 3, 15 - b]); limb(g, 0xc8cdd8, 2.6, [-0.5, 21 - b, 2.5, 14.5 - b, 10, 11 - b]); },
    extra: (g, b) => { glow(g, 28, 5 - b, 11, 0xfff0a0, 0.85); vol(g, el(27, 5.5 - b, 3.4), 0xfff6c8, 27, 5.5 - b, 3.4, { line: 1.4, rough: 0 }); },
  },
  tank: {
    suit: 0x3f7f5a, helm: 0x4f9a6a, visor: 0xffe14d, pack: 0x2c5a44, wide: true,
    extra: (g, b) => {
      for (const x of [6.5, 37.5]) { vol(g, el(x, 27 - b, 6.6, 7), 0x9fb0b8, x, 27 - b, 7, { line: 1.8 }); fill(g, el(x, 28 - b, 1.6), INK, 0.7); }
      plate(g, 14, 29 - b, 16, 6, 2, 0xb8c4cc, 1.4);
    },
  },
  zaehmer: {
    suit: 0x2b7a66, helm: 0x2fae8c, visor: 0xc6ff6a, pack: 0x6b4a2f,
    behind: (g, b) => { for (const s of [-1, 1]) { limb(g, 0x7de0b8, 1.8, [22 + s * 5, 7 - b, 22 + s * 10, 2 - b, 22 + s * 12, 3.5 - b]); fill(g, el(22 + s * 12, 4 - b, 3.2), INK); fill(g, el(22 + s * 12, 4 - b, 2), 0xc6ff6a); } },
  },
  brenner: {
    suit: 0xb8501f, helm: 0xff7a2e, visor: 0xffe9a0, pack: 0x8a2a1c,
    behind: (g, b) => { plate(g, 4.5, 17 - b, 9, 20, 4.5, 0xe8432e, 1.8); fill(g, rr(5, 24 - b, 8, 3, 1), 0xffe14d); plate(g, 7, 13.5 - b, 4, 4, 1, 0xb9b3c9, 1.2); },
  },
  blitzwerfer: {
    suit: 0x2c5fa8, helm: 0x3a86e0, visor: 0xffe14d, pack: 0x23406e,
    extra: (g, b) => { const p = poly(24, -0.5 - b, 17.5, 7 - b, 21.5, 7 - b, 19.5, 12.5 - b, 27, 4.8 - b, 23, 4.8 - b); g.strokeStyle = css(INK); g.lineWidth = 2.6; g.stroke(p); fill(g, p, 0xffe14d); },
  },
};

/** Kolonist von schräg oben. Bild 0 steht, 1 bis 4 laufen. Mitte des Körpers = Mitte des Bildes. */
function hero(g: C, s: Suit, i: number) {
  const step = i ? Math.sin(((i - 1) / 4) * TAU + 0.4) : 0, bob = i ? Math.abs(Math.cos(((i - 1) / 4) * TAU + 0.4)) * 1.8 : 0;
  g.translate(0, 1.5);
  const boot = (x: number, k: number) => vol(g, rr(x - 4.2, 35 - Math.max(0, k) * 4, 9.4, 8, 3.4), 0x4a4458, x, 38, 6, { line: 1.7, rough: 0.2 });
  s.behind?.(g, bob);
  boot(16.5 + step * 1.6, step);
  boot(27 - step * 1.6, -step);
  if (s.pack !== 0x8a2a1c) vol(g, rr(8, 20 - bob, 9, 15, 3.5), s.pack, 12, 26 - bob, 9, { line: 1.8 });
  const w = s.wide ? 24 : 19;
  vol(g, rr(22.5 - w / 2, 21 - bob, w, 17, 7), s.suit, 22, 28 - bob, 12, { line: 1.9 });
  fill(g, rr(22.5 - w / 2 + 1, 32.5 - bob, w - 2, 2.8, 1), INK, 0.55);
  fill(g, rr(21, 32.3 - bob, 4, 3.2, 1), 0xffd76a);
  s.extra && s.wide && s.extra(g, bob);
  vol(g, el(22.5, 15 - bob, 13, 12.2), s.helm, 22.5, 15 - bob, 13, { line: 2, rough: 0.25 });
  // Visier
  const v = rr(14.6, 10.4 - bob, 19, 10.6, 5);
  fill(g, rr(13.2, 9 - bob, 21.8, 13.4, 6.4), INK, 0.9);
  const f = g.createLinearGradient(15, 10 - bob, 32, 21 - bob);
  f.addColorStop(0, css(light(s.visor, 0.55)));
  f.addColorStop(0.45, css(s.visor));
  f.addColorStop(1, css(dark(s.visor, 0.5)));
  g.fillStyle = f;
  g.fill(v);
  g.save();
  g.clip(v);
  fill(g, poly(17, 8 - bob, 22, 8 - bob, 18, 23 - bob, 13, 23 - bob), 0xffffff, 0.55);
  fill(g, poly(24.5, 8 - bob, 26.5, 8 - bob, 22.5, 23 - bob, 20.5, 23 - bob), 0xffffff, 0.35);
  g.restore();
  gloss(g, 16.5, 6.2 - bob, 4, 1.7, 0.55, -0.6);
  if (!s.wide) s.extra?.(g, bob);
}

// ---- Alle Figuren ----

export function paintSprites(tm: Phaser.Textures.TextureManager): void {
  const tex = (key: string, w: number, h: number, draw: (g: C, i: number) => void, frames = 1) => paintTex(tm, key, w, h, draw, frames);

  for (const [id, s] of Object.entries(SUITS)) tex(`held-${id}`, 45, 48, (g, i) => hero(g, s, i), 5);
  tex('gewehr', 38, 16, (g) => {
    plate(g, 3, 5, 10, 7, 2, 0x5a4a6a, 1.6);
    plate(g, 10, 3.5, 15, 8, 2.5, 0x8d93a8, 1.6);
    plate(g, 24, 5, 10, 4.4, 1.5, 0xb9c0d0, 1.6);
    fill(g, rr(13, 5.5, 8, 2, 1), 0x7ff0ff);
    glow(g, 17, 6.5, 6, 0x7ff0ff, 0.5);
  });
  tex('duese', 36, 16, (g) => {
    plate(g, 2, 4, 22, 8, 3, 0x9a94ac, 1.7);
    plate(g, 22, 2.6, 10, 10.8, 3, 0xe8702e, 1.7);
    for (const x of [7, 12, 17]) line(g, INK, 1.2, [x, 5, x, 11], 0.6);
    fill(g, el(31, 8, 1.8, 3.4), 0xffe14d);
    glow(g, 31, 8, 5, 0xff9a2e, 0.8);
  });
  tex('blitzrohr', 36, 18, (g) => {
    plate(g, 2, 5, 22, 8, 3, 0x6b86b0, 1.7);
    for (const x of [8, 13, 18]) plate(g, x, 3.5, 3, 11, 1.2, 0xffd76a, 1.1);
    vol(g, el(28, 9, 5), 0x7cc7ff, 28, 9, 5, { line: 1.8, rough: 0 });
    glow(g, 28, 9, 8, 0x9fdcff, 0.9);
  });
  tex('ableiter', 40, 60, (g) => {
    glow(g, 20, 12, 19, 0x9fdcff, 0.6);
    fill(g, el(20, 53, 17, 5), 0x07030c, 0.35);
    plate(g, 7, 45, 26, 10, 4, 0x7d8aa0);
    plate(g, 17, 14, 6, 33, 2, 0xa8b2c4);
    for (const y of [22, 29, 36]) plate(g, 13, y, 14, 4, 2, 0xffc24a, 1.4);
    vol(g, el(20, 12, 8.5), 0xffe14d, 20, 12, 8.5, { rough: 0.1 });
    gloss(g, 17, 9, 2.6, 1.6, 0.9);
  });

  // ---- Zahme Käfer ----
  const pet = (key: string, s: number) => tex(key, 36 * s, 34 * s, (g, i) => {
    g.scale(s, s);
    legs(g, [11, 16, 21], 17, 7, 8, 2, 0x3f8a3a, i);
    for (const k of [-1, 1]) limb(g, 0x5fbf45, 1.4, [27, 17 + k * 3, 32, 17 + k * 6, 34, 17 + k * 5], 1);
    oval(g, 26, 17, 6, 6.6, 0x6fd64f);
    oval(g, 14.5, 17, 11.5, 9.6, 0x8dff6a);
    seam(g, 4, 23, 17);
    for (const [x, y] of [[10, 12.6], [17, 12], [10, 21.4], [17, 22]]) fill(g, el(x, y, 1.9), 0x2f7a35, 0.75);
    for (const k of [-1, 1]) { fill(g, el(28, 17 + k * 3.4, 2.8), INK); fill(g, el(28.2, 17 + k * 3.4, 2.1), 0xffffff); fill(g, el(28.8, 17 + k * 3.4, 1), INK); }
    if (s > 1) { limb(g, 0xffe14d, 1.6, [5, 17, 9, 13.5, 13, 17, 9, 20.5, 5, 17], 0.8); }
  }, 4);
  pet('zahm', 1);
  pet('zahmGross', 2);
  tex('ei', 28, 32, (g) => {
    glow(g, 14, 17, 14, 0x9dff7a, 0.5);
    vol(g, el(14, 16, 9, 11.5), 0xd9ffc9, 14, 16, 12, { line: 1.8, rough: 0.2 });
    for (const [x, y, r] of [[10, 19, 2.6], [17, 12, 2.1], [17, 22, 1.8], [11, 11, 1.4]]) fill(g, el(x, y, r), 0x5fbf45, 0.85);
    gloss(g, 10.5, 9.5, 2.2, 3.2, 0.7, 0.5);
  });

  // ---- Schicht 1 ----
  tex('schwaermer', 40, 36, (g, i) => {
    legs(g, [16, 20.5, 25], 18, 4, 10, 1.9, 0xa84a1c, i);
    const jaw = i % 2 ? 1.2 : 0;
    for (const s of [-1, 1]) { limb(g, 0xffd9a0, 1.7, [32, 18 + s * 2.5, 37, 18 + s * (4.4 + jaw), 38, 18 + s * 1.6], 1.1); limb(g, 0xd9682a, 1.1, [31, 18 + s * 4, 33, 18 + s * 10], 0.9); }
    oval(g, 11, 18, 9.6, 8.4, 0xff8a3d, { line: 1.8 });
    for (const x of [6, 10.5, 15]) line(g, 0x8a3412, 2, [x, 18 - 7 + Math.abs(x - 10.5) * 0.5, x + 1.6, 18, x, 18 + 7 - Math.abs(x - 10.5) * 0.5], 0.75);
    oval(g, 21.5, 18, 5.2, 5.4, 0xe0662a, { line: 1.7 });
    oval(g, 29, 18, 6, 6.4, 0xff9a4d, { line: 1.8 });
    for (const s of [-1, 1]) eye(g, 31, 18 + s * 3.5, 1.9, 0xffe14d);
  }, 4);
  tex('spucker', 46, 46, (g, i) => {
    // Auge auf Fangarmen, schwebt
    const k = Math.sin((i / 4) * TAU), y = 20 - k * 1.2;
    for (let q = 0; q < 6; q++) {
      const x = 11 + q * 4.8, sw = Math.sin((i / 4) * TAU + q * 1.3) * 3;
      limb(g, 0x8a3fc8, 2.9, [x, y + 8, x + sw * 0.4, y + 14, x + sw, y + 18 + (q % 2) * 2], 1.4);
    }
    vol(g, el(23, y, 15.5, 14.5 + k * 0.5), 0xb45cff, 23, y, 15, { line: 2 });
    for (const [x, yy, r] of [[11.5, y - 4, 2.1], [34.5, y - 6, 1.9], [13, y + 7, 1.6], [34, y + 7, 2]]) fill(g, el(x, yy, r), 0x6fef3a, 0.9);
    fill(g, el(24, y - 0.5, 9.2, 8.6), INK);
    vol(g, el(24, y - 0.5, 7.8, 7.2), 0xf4f0e0, 24, y, 8, { line: 0, rough: 0 });
    for (const a of [0.5, 2.2, 3.6, 5.2]) line(g, 0xe05a6a, 0.8, [24 + Math.cos(a) * 7, y + Math.sin(a) * 6.4, 24 + Math.cos(a + 0.3) * 4.6, y + Math.sin(a + 0.3) * 4.4], 0.75);
    fill(g, el(26, y, 4.3), 0x4fc02a);
    fill(g, el(26.4, y, 2.2), INK);
    fill(g, el(24.6, y - 1.8, 1.4), 0xffffff);
    fill(g, el(23, y + 11, 3.2, 2.2), INK);
    fill(g, el(23, y + 11.2, 2, 1.3), 0x9cff3a);
  }, 4);
  tex('boss', 132, 128, (g, i) => {
    // Brutmutter: aufgeblähter Leib voller Eier, Stachelkranz, Maul
    const k = Math.sin((i / 4) * TAU), cx = 66, cy = 62;
    for (let q = 0; q < 4; q++) for (const s of [-1, 1]) {
      const sw = Math.sin((i / 4) * TAU + q * 1.6 + s) * 4, y = cy + 8 + q * 10;
      limb(g, 0x8a2440, 6, [cx + s * 34, y, cx + s * 51, y - 9 + sw * 0.5, cx + s * 57, y + 15 + sw], 2.2);
    }
    for (let q = 0; q < 11; q++) {
      const a = Math.PI + (q / 10) * Math.PI, r = 41, x = cx + Math.cos(a) * r, y = cy + Math.sin(a) * r;
      const p = poly(x - Math.sin(a) * 7, y + Math.cos(a) * 7, x + Math.cos(a) * (17 + (q % 2) * 5), y + Math.sin(a) * (17 + (q % 2) * 5), x + Math.sin(a) * 7, y - Math.cos(a) * 7);
      vol(g, p, 0xffd0a8, x, y, 16, { line: 2 });
    }
    vol(g, el(cx, cy + 4, 46 + k, 45 - k), 0xe0405e, cx, cy + 4, 46, { line: 2.8, rough: 0.6 });
    // Eier schimmern durch die Haut
    for (const [x, y, r] of [[-32, 20, 9], [-22, 35, 8], [32, 20, 9], [22, 35, 8], [0, 41, 8]]) {
      fill(g, el(cx + x, cy + y, r + 1.6), 0x7a1430, 0.8);
      vol(g, el(cx + x, cy + y, r + k * 0.5), 0xffb24a, cx + x, cy + y, r, { line: 0, rough: 0.2 });
      fill(g, el(cx + x + 1, cy + y + 1.5, r * 0.42), 0x7a2010, 0.6);
      gloss(g, cx + x - r * 0.35, cy + y - r * 0.4, r * 0.28, r * 0.18, 0.8);
    }
    for (const [x, y, r] of [[-30, -17, 4], [29, -20, 5], [-6, -31, 5], [12, -29, 3]]) { fill(g, el(cx + x, cy + y, r), 0x9a1f3c, 0.7); gloss(g, cx + x - 1, cy + y - 1, r * 0.4, r * 0.25, 0.4); }
    for (const [x, y, r] of [[-17, -6, 9], [17, -6, 9], [-31, 1, 4.5], [31, 1, 4.5], [0, -17, 5]]) {
      fill(g, el(cx + x, cy + y, r + 2.4), INK);
      vol(g, el(cx + x, cy + y, r), 0xfff3d0, cx + x, cy + y, r, { line: 0, rough: 0 });
      fill(g, el(cx + x * 0.93, cy + y + 1.2, r * 0.5), 0xd02040);
      fill(g, el(cx + x * 0.93, cy + y + 1.2, r * 0.26), INK);
      fill(g, el(cx + x - r * 0.35, cy + y - r * 0.35, r * 0.24), 0xffffff);
    }
    line(g, INK, 4.5, [cx - 28, cy - 18, cx - 9, cy - 13]);
    line(g, INK, 4.5, [cx + 28, cy - 18, cx + 9, cy - 13]);
    const open = 7 + k * 2;
    fill(g, el(cx, cy + 16, 18, open + 2.4), INK);
    fill(g, el(cx, cy + 16, 15.5, open), 0x5a0c22);
    for (let q = -2; q <= 2; q++) {
      fill(g, poly(cx + q * 6 - 3, cy + 16 - open + Math.abs(q) * 1.6, cx + q * 6 + 3, cy + 16 - open + Math.abs(q) * 1.6, cx + q * 6, cy + 16 - open + 8), 0xfff3dc);
      if (q % 2 === 0) fill(g, poly(cx + q * 6 - 2.6, cy + 16 + open - Math.abs(q), cx + q * 6 + 2.6, cy + 16 + open - Math.abs(q), cx + q * 6, cy + 11 + open), 0xfff3dc);
    }
  }, 4);

  // ---- Schicht 2 ----
  tex('panzerkaefer', 50, 44, (g, i) => {
    legs(g, [14, 21, 28], 22, 9, 10, 2.8, 0x4a54a8, i);
    oval(g, 20, 22, 17, 13.6, 0x7f8cff);
    seam(g, 4, 30, 22);
    for (const s of [-1, 1]) for (const [x, r] of [[11, 2.8], [18, 3.4], [25, 2.6]]) fill(g, el(x, 22 + s * 7, r, r * 0.8), 0x4350b8, 0.8);
    // Schild vorn
    const p = new Path2D('M33 5 Q46 10 46 22 Q46 34 33 39 Q38 22 33 5Z');
    vol(g, p, 0xd4dae6, 40, 22, 17, { line: 2.2, l: [0.1, 0] });
    for (const y of [12, 22, 32]) { fill(g, el(39.5 + (y === 22 ? 2 : 0), y, 1.8), INK, 0.75); fill(g, el(39 + (y === 22 ? 2 : 0), y - 0.5, 0.8), 0xffffff, 0.8); }
    for (const s of [-1, 1]) { limb(g, 0xaab4d8, 2, [43, 22 + s * 5, 48, 22 + s * 8], 1.2); eye(g, 33, 22 + s * 6, 2, 0xff6a8a); }
  }, 4);
  tex('splitterflieger', 38, 34, (g, i) => {
    const f = [1, 0.55, 0.2, 0.55][i];
    for (const s of [-1, 1]) {
      const p = poly(20, 17 + s * 2, 13, 17 + s * (5 + 11 * f), 3, 17 + s * (3 + 11 * f), 11, 17 + s * 2);
      g.strokeStyle = css(INK); g.lineWidth = 2.6; g.stroke(p);
      fill(g, p, 0xc8f6ff, 0.85);
      line(g, 0x4fb4d0, 1, [19, 17 + s * 3, 6, 17 + s * (3 + 10 * f)], 0.8);
    }
    const body = poly(6, 17, 14, 11, 24, 10.5, 35, 17, 24, 23.5, 14, 23);
    vol(g, body, 0x5fdcf4, 20, 17, 15, { ...FLAT, line: 1.8, rough: 0.2 });
    fill(g, poly(8, 17, 15, 12.5, 24, 12, 33, 17), 0xffffff, 0.45);
    line(g, 0x1f7a98, 1, [8, 17, 33, 17], 0.7);
    line(g, 0x1f7a98, 1, [15, 12, 18, 17, 15, 22], 0.5);
    for (const s of [-1, 1]) eye(g, 27.5, 17 + s * 3, 1.6, 0xff4d6d);
  }, 4);
  tex('koenigin', 140, 140, (g, i) => {
    const k = Math.sin((i / 4) * TAU), cx = 70, cy = 82;
    glow(g, cx, cy - 10, 70, 0x7ff0ff, 0.28);
    for (const s of [-1, 1]) for (let q = 0; q < 3; q++) shard(g, cx + s * (34 + q * 5), cy + 22 + q * 9, 30 - q * 6, 7, s * (1.15 + q * 0.28 + k * 0.05), 0x4fb4e0, 2.2);
    for (const [x, h, t] of [[-34, 38, -0.62], [34, 38, 0.62], [-20, 50, -0.32], [20, 50, 0.32], [0, 60, 0]]) shard(g, cx + x, cy - 26 + Math.abs(x) * 0.45, h + k * 1.5, 8.5, t, 0x7ff0ff, 2.4);
    // geschliffener Leib
    const R: [number, number][] = Array.from({ length: 10 }, (_, q) => { const a = (q / 10) * TAU - Math.PI / 2; return [cx + Math.cos(a) * 48, cy + 6 + Math.sin(a) * 40]; });
    vol(g, poly(...R.flat()), 0x4cc4e0, cx, cy, 48, { line: 2.8, rough: 0.2 });
    R.forEach(([x, y], q) => {
      const [x2, y2] = R[(q + 1) % 10], m = 0.55, a: [number, number] = [cx + (x - cx) * m, cy + 4 + (y - cy - 6) * m], b: [number, number] = [cx + (x2 - cx) * m, cy + 4 + (y2 - cy - 6) * m];
      const up = (y + y2) / 2 < cy, face = poly(x, y, x2, y2, ...b, ...a);
      fill(g, face, up ? 0xffffff : 0x0a3a60, up ? 0.14 + (q % 3) * 0.13 : 0.12 + (q % 2) * 0.17);
      line(g, 0xdffaff, 1.1, [x, y, ...a, ...b], 0.55);
    });
    for (const s of [-1, 1]) {
      const x = cx + s * 17;
      fill(g, poly(x - 13, cy - 4, x, cy - 14, x + 13, cy - 4 + s * 0, x, cy + 8), INK);
      glow(g, x, cy - 3, 18, 0xff3a5a, 0.7);
      fill(g, poly(x - 9.5, cy - 3.6, x, cy - 11, x + 9.5, cy - 3.6, x, cy + 4.8), 0xff4d6d);
      fill(g, poly(x - 2.4, cy - 3.4, x, cy - 9, x + 2.4, cy - 3.4, x, cy + 2.6), INK);
      fill(g, el(x - 4, cy - 6, 1.7), 0xffffff);
    }
    line(g, INK, 4.4, [cx - 32, cy - 20, cx - 9, cy - 12]);
    line(g, INK, 4.4, [cx + 32, cy - 20, cx + 9, cy - 12]);
    fill(g, poly(cx - 15, cy + 18, cx + 15, cy + 18, cx + 8, cy + 28 + k, cx - 8, cy + 28 + k), INK);
    for (let q = -2; q <= 2; q++) fill(g, poly(cx + q * 5 - 2.4, cy + 18.5, cx + q * 5 + 2.4, cy + 18.5, cx + q * 5, cy + 25), 0xe8fcff);
  }, 4);
  tex('saeule', 44, 56, (g) => {
    glow(g, 22, 34, 22, 0x7ff0ff, 0.45);
    fill(g, el(23, 48, 17, 6), 0x07030c, 0.4);
    shard(g, 12, 48, 24, 5.5, -0.32, 0x5fd8f0);
    shard(g, 33, 48, 21, 5.5, 0.34, 0x5fd8f0);
    shard(g, 22, 50, 44, 8, 0.03, 0x7ff0ff);
  });
  tex('riss', 40, 40, (g) => {
    glow(g, 20, 20, 19, 0x7ff0ff, 0.5);
    for (const q of [[4, 20, 13, 15, 21, 24, 35, 17], [13, 15, 16, 4], [21, 24, 19, 36], [27, 20, 32, 30]]) { line(g, 0x0a2030, 4.5, q, 0.8); line(g, 0xbff8ff, 1.8, q); }
  });

  // ---- Schicht 3 ----
  tex('geysir', 60, 58, (g) => {
    fill(g, el(31, 33, 28, 23), 0x07030c, 0.35);
    for (let q = 0; q < 9; q++) { const a = (q / 9) * TAU, x = 30 + Math.cos(a) * 19, y = 29 + Math.sin(a) * 17, r = 7 + (q % 3) * 1.6; vol(g, el(x, y, r, r * 0.9), q % 2 ? 0x7d5a52 : 0x8c675c, x, y, r, { line: 1.8 }); }
    fill(g, el(30, 29, 15, 13.4), INK);
    glow(g, 30, 29, 26, 0xff6a1f, 0.7);
    vol(g, el(30, 30, 12.5, 11), 0xff6a1f, 30, 30, 12, { line: 0, l: [0, 0.1], rough: 0.2 });
    fill(g, el(31, 31, 5.5, 4.5), 0xffd76a);
    fill(g, el(26, 26, 1.8), 0xffe9a8);
  });
  tex('glutkaefer', 56, 52, (g, i) => {
    legs(g, [16, 24, 32], 26, 11, 12, 3.4, 0x5c2f28, i);
    const hot = 0.75 + 0.25 * Math.sin((i / 4) * TAU);
    for (const s of [-1, 1]) limb(g, 0x8a4a34, 3, [44, 26 + s * 5, 51, 26 + s * 8, 53, 26 + s * 3], 1.5);
    oval(g, 40, 26, 9.6, 10, 0x7a3a2a);
    oval(g, 22, 26, 18.5, 16, 0x4c2c2e, { line: 2.3, rough: 0.9 });
    // glühende Risse im Panzer
    for (const q of [[5, 26, 38, 26], [14, 26, 9, 16], [14, 26, 9, 36], [22, 26, 19, 12], [22, 26, 19, 40], [30, 26, 29, 14], [30, 26, 29, 38]]) { line(g, 0xc9300c, 4, q, 0.85); line(g, mix(0xff7a2b, 0xffe07a, hot), 1.8, q); }
    glow(g, 21, 26, 20, 0xff6a1f, 0.35 * hot);
    for (const s of [-1, 1]) eye(g, 43.5, 26 + s * 4.8, 2.4, 0xffd24a);
  }, 4);
  tex('springer', 56, 60, (g, i) => {
    const k = Math.sin((i / 4) * TAU) * 1.6;
    for (const s of [-1, 1]) {
      limb(g, 0xa8300f, 4.4, [23, 30 + s * 6, 9 - k, 30 + s * 23, 35 - k, 30 + s * 26], 2);
      line(g, 0xffb03a, 1.3, [21, 30 + s * 9, 10 - k, 30 + s * 22], 0.8);
      limb(g, 0xa8300f, 3.2, [33, 30 + s * 6, 43 + k, 30 + s * 16, 48 + k, 30 + s * 14], 1.7);
    }
    oval(g, 26, 30, 18, 11.5, 0xe8431f, { line: 2.2 });
    for (const x of [12, 18, 24]) line(g, 0x7a1a08, 2, [x, 23, x + 2.4, 30, x, 37], 0.7);
    glow(g, 19, 30, 13, 0xffb03a, 0.55);
    for (const s of [-1, 1]) { vol(g, el(37, 30 + s * 6.6, 6), 0xff7a3a, 37, 30 + s * 6.6, 6, { ...FLAT, line: 2 }); fill(g, el(38.4, 30 + s * 6.6, 3.9), 0xffeeb8); fill(g, el(39.6, 30 + s * 6.6, 1.7, 2.6), INK); }
  }, 4);
  tex('wurmloch', 140, 130, (g) => {
    fill(g, el(71, 70, 66, 56), 0x07030c, 0.35);
    for (let q = 0; q < 15; q++) { const a = (q / 15) * TAU + 0.2, x = 70 + Math.cos(a) * 52, y = 65 + Math.sin(a) * 46, r = 9 + (q % 4) * 2.4; vol(g, poly(...Array.from({ length: 6 }, (_, j) => { const b = (j / 6) * TAU + q; return [x + Math.cos(b) * r, y + Math.sin(b) * r * 0.85]; }).flat()), q % 2 ? 0x7d5a52 : 0x674541, x, y, r, { line: 2 }); }
    const f = g.createRadialGradient(70, 70, 8, 70, 65, 48);
    f.addColorStop(0, css(0xff6a1f, 0.9)); f.addColorStop(0.5, css(0x8a2008)); f.addColorStop(1, css(0x12060a));
    g.fillStyle = f; g.fill(el(70, 65, 46, 41));
  });
  tex('glutwurm', 140, 140, (g, i) => {
    const k = Math.sin((i / 4) * TAU), cy = 70;
    for (let q = 5; q >= 0; q--) {
      const r = 29 + (5 - q) * 1.6, x = 68 - q * 8.5, y = cy + Math.sin((i / 4) * TAU + q * 0.9) * 1.6;
      vol(g, el(x, y, r * 0.7, r), q % 2 ? 0xc2401a : 0x8f2a12, x, y, r, { ...FLAT, line: 2.4, rough: 0.8 });
      line(g, 0xffa040, 2, [x - 10, y - r * 0.72, x - 13, y, x - 10, y + r * 0.72], 0.55);
    }
    for (const s of [-1, 1]) for (const [x, h] of [[56, 15], [42, 12], [30, 9]]) vol(g, poly(x - 6, cy + s * 31, x - 9, cy + s * (31 + h), x + 5, cy + s * 31), 0xffc890, x, cy + s * 34, 10, { ...FLAT, line: 1.8 });
    const jaw = 14 + k * 3;
    for (const s of [-1, 1]) vol(g, poly(88, cy + s * 34, 112, cy + s * 31, 132, cy + s * jaw, 111, cy + s * 19, 98, cy + s * 14), 0xffdca8, 108, cy + s * 24, 24, { ...FLAT, line: 2.6 });
    oval(g, 82, cy, 35, 38, 0xd8451a, { line: 2.8, rough: 0.9 });
    for (const a of [2, 2.6, 3.7, 4.3]) line(g, 0xffb03a, 2.2, [82 + Math.cos(a) * 28, cy + Math.sin(a) * 28, 82 + Math.cos(a + 0.2) * 34, cy + Math.sin(a + 0.2) * 35], 0.8);
    fill(g, el(92, cy, 23.5, 25), INK);
    const f = g.createRadialGradient(92, cy, 2, 92, cy, 22);
    f.addColorStop(0, css(0xffe07a)); f.addColorStop(0.35, css(0xff6a1f)); f.addColorStop(1, css(0x3a0c0c));
    g.fillStyle = f; g.fill(el(92, cy, 21, 22.5));
    for (let ring = 0; ring < 2; ring++) for (let q = 0; q < 11; q++) {
      const a = (q / 11) * TAU + ring * 0.28 + k * 0.05, R = ring ? 15 : 22, d = 0.2, L = ring ? 7 : 12;
      fill(g, poly(92 + Math.cos(a - d) * R, cy + Math.sin(a - d) * R, 92 + Math.cos(a + d) * R, cy + Math.sin(a + d) * R, 92 + Math.cos(a) * (R - L), cy + Math.sin(a) * (R - L)), ring ? 0xe8b890 : 0xfff3dc);
    }
    for (const s of [-1, 1]) { eye(g, 66, cy + s * 24, 5.2, 0xffd24a); eye(g, 56, cy + s * 15, 3.4, 0xffd24a); line(g, INK, 3.4, [60, cy + s * 32, 73, cy + s * 28]); }
  }, 4);

  // ---- Schicht 4 ----
  const rock = (g: C, on: boolean) => {
    if (on) glow(g, 42, 40, 40, 0x6fd6ff, 0.6);
    fill(g, el(44, 64, 34, 13), 0x07030c, 0.45);
    vol(g, poly(12, 58, 15, 26, 30, 11, 41, 15, 41, 62, 26, 67), 0xd8402f, 28, 38, 30, { line: 2.4, rough: 0.9 });
    vol(g, poly(72, 57, 68, 27, 53, 12, 41, 15, 41, 62, 58, 67), on ? 0x58b8f0 : 0x3a78b8, 55, 38, 30, { line: 2.4, rough: 0.9 });
    fill(g, poly(16, 34, 21, 24, 32, 13, 35, 24, 27, 38), 0xffb0a0, 0.45);
    fill(g, poly(46, 17, 54, 15, 63, 28, 52, 35), 0xe4f8ff, on ? 0.75 : 0.4);
    for (const q of [[22, 50, 28, 43, 36, 47], [49, 47, 57, 42, 65, 48]]) line(g, INK, 1.7, q, 0.6);
    for (const [x, y, a] of [[15, 22, -0.8], [22, 14, -0.5], [64, 17, 0.6], [70, 26, 0.9], [44, 11, 0]]) line(g, 0x1a2830, 2.2, [x, y, x + Math.sin(a) * 9, y - Math.cos(a) * 9]);
    if (on) for (const q of [[20, 26, 32, 30, 27, 38, 40, 41], [62, 26, 50, 32, 58, 39, 44, 46]]) { line(g, 0x6fd6ff, 3.6, q, 0.5); line(g, 0xffffff, 1.3, q); }
  };
  tex('magnetfels', 84, 80, (g) => rock(g, false));
  tex('magnetfelsAn', 84, 80, (g) => rock(g, true));
  tex('rollassel', 70, 58, (g, i) => {
    legs(g, [18, 27, 36, 45], 29, 11, 11, 2.6, 0x5a4a48, i);
    for (const s of [-1, 1]) limb(g, 0xc56a4a, 1.8, [58, 29 + s * 4, 66, 29 + s * 9], 1.2);
    oval(g, 55, 29, 9.5, 10.5, 0xc56a4a);
    for (let q = 0; q < 6; q++) {
      const x = 12 + q * 7.4, h = 17.5 - Math.abs(q - 2.6) * 2.1;
      vol(g, el(x, 29, 7.4, h), q % 2 ? 0xa3b1c0 : 0x8494a6, x + 1.5, 29, h, { ...FLAT, line: 1.9 });
      line(g, 0xffffff, 1.3, [x + 2.6, 29 - h * 0.66, x + 4.6, 29, x + 2.6, 29 + h * 0.66], 0.4);
    }
    for (const s of [-1, 1]) eye(g, 58.5, 29 + s * 4.4, 2.2, 0xffe14d);
  }, 4);
  tex('rollasselKugel', 60, 60, (g) => {
    vol(g, el(30, 30, 20), 0x8b9bad, 30, 30, 20, { ...FLAT, line: 2.4 });
    g.save(); g.clip(el(30, 30, 20));
    for (const r of [5, 11, 17]) for (const [c, d] of [[INK, 0], [0xdfe8f0, 1.4]] as const) { g.strokeStyle = css(c, d ? 0.45 : 0.85); g.lineWidth = d ? 1.2 : 2; g.beginPath(); g.arc(22, 30, r + 4 + d, -1.3, 1.3); g.stroke(); }
    g.restore();
    gloss(g, 22, 20, 5, 2.6, 0.5);
    for (const [a] of [[0.4], [2.5], [4.4]]) line(g, 0xffffff, 1.6, [30 + Math.cos(a) * 25, 30 + Math.sin(a) * 25, 30 + Math.cos(a + 0.5) * 26, 30 + Math.sin(a + 0.5) * 26], 0.6);
  });
  tex('rollasselRuecken', 64, 58, (g) => {
    for (const x of [18, 26, 34, 42]) for (const s of [-1, 1]) limb(g, 0x7a5a50, 2.4, [x, 29 + s * 9, x + 3, 29 + s * 18, x - 3, 29 + s * 24], 1.5);
    vol(g, el(31, 29, 24, 18), 0x8494a6, 31, 29, 24, { ...FLAT });
    vol(g, el(31, 29, 19, 13), 0xe0c8ac, 31, 29, 19, { ...FLAT, line: 1.6 });
    for (const x of [18, 25, 32, 39]) line(g, 0x8a6a54, 1.8, [x, 19, x + 2, 29, x, 39], 0.75);
    for (const s of [-1, 1]) { const y = 29 + s * 4.5; line(g, INK, 1.7, [48, y - 2, 52, y + 2]); line(g, INK, 1.7, [52, y - 2, 48, y + 2]); }
  });
  tex('kugelfaenger', 62, 54, (g, i) => {
    legs(g, [18, 26, 34], 27, 11, 11, 2.8, 0x2c3f64, i);
    oval(g, 24, 27, 18, 16, 0x466aa8, { line: 2.2 });
    seam(g, 7, 20, 27);
    // Hufeisenmagnet auf dem Rücken
    for (const [w, c] of [[15, INK], [10.5, 0x9a2018], [8.5, 0xe8443a], [2.4, 0xffb0a0]] as const) {
      g.strokeStyle = css(c, w < 3 ? 0.7 : 1); g.lineWidth = w; g.lineCap = 'butt';
      const o = w < 3 ? -2 : 0;
      g.beginPath(); g.moveTo(49, 15 + o); g.lineTo(34, 15 + o); g.arc(34, 27 + o, 12, -Math.PI / 2, Math.PI / 2, true); g.lineTo(49, 39 + o); g.stroke();
    }
    g.lineCap = 'round';
    for (const y of [15, 39]) { plate(g, 45, y - 5.2, 10, 10.4, 1.5, 0xe4ecf2, 1.9); glow(g, 54, y, 9 + (i % 2) * 2, 0x6fd6ff, 0.8); }
    for (const s of [-1, 1]) eye(g, 39, 27 + s * 3.4, 2, 0x9fe8ff);
  }, 4);
  for (const plated of [true, false]) tex(plated ? 'eisenkoloss' : 'eisenkolossNackt', 164, 164, (g, i) => {
    const cx = 78, cy = 82;
    legs(g, [cx - 24, cx + 2, cx + 26], cy, 28, 42, 9, 0x7a5242, i);
    oval(g, cx, cy, 44, 42, 0xa5523a, { line: 3, rough: 0.9 });
    if (plated) {
      for (let q = 0; q < 7; q++) {
        const a = ((q + 1) * Math.PI) / 4;
        g.save(); g.translate(cx, cy); g.rotate(a);
        const p = poly(24, -18, 47, -17, 53, 0, 47, 17, 24, 18, 18, 0);
        vol(g, p, q % 2 ? 0xa3b7c4 : 0x8299a8, 36, 0, 24, { ...FLAT, line: 2.4, rough: 0.9 });
        line(g, 0xffffff, 1.6, [26, -15, 45.5, -14.5, 50.5, 0], 0.45);
        line(g, 0x4a5a66, 1.2, [32, 4, 41, 9], 0.7);
        for (const y of [-9, 9]) { fill(g, el(42, y, 2.8), INK, 0.7); fill(g, el(41.4, y - 0.7, 1.7), 0xf0f6fa); }
        g.restore();
      }
      vol(g, el(cx, cy, 15), 0x6b7f8c, cx, cy, 15, { ...FLAT, line: 2.2 });
      glow(g, cx, cy, 17, 0x6fd6ff, 0.8);
      fill(g, el(cx, cy, 5.5), 0xc8f2ff);
    } else {
      for (const q of [[44, 66, 60, 76, 55, 94, 66, 106], [76, 52, 84, 70, 78, 86, 94, 98], [96, 58, 90, 72]]) { line(g, 0x5c1c10, 6, q, 0.85); line(g, 0xffa078, 2.6, q); }
      for (const [x, y] of [[52, 58], [100, 104], [62, 112], [104, 62]]) { fill(g, el(x, y, 4), 0x5c1c10, 0.7); }
      glow(g, cx, cy, 38, 0xff6a3a, 0.35);
    }
    for (const s of [-1, 1]) vol(g, poly(cx + 42, cy + s * 9, cx + 68, cy + s * 24, cx + 80, cy + s * 9, cx + 66, cy + s * 3), 0xf0e2cc, cx + 62, cy + s * 12, 20, { ...FLAT, line: 2.4 });
    oval(g, cx + 38, cy, 20, 23, 0xc56a4a, { line: 2.8 });
    if (plated) { vol(g, poly(cx + 30, cy - 15, cx + 50, cy - 9, cx + 53, cy, cx + 50, cy + 9, cx + 30, cy + 15), 0x9fb3bf, cx + 41, cy, 16, { ...FLAT, line: 2 }); }
    for (const s of [-1, 1]) { eye(g, cx + 47, cy + s * 11, 4.4, 0xffe14d); line(g, INK, 3.2, [cx + 40, cy + s * 18, cx + 52, cy + s * 14.5]); }
  }, 4);
  tex('platte', 44, 44, (g) => {
    vol(g, poly(6, 12, 22, 4, 38, 12, 38, 32, 22, 40, 6, 32), 0xb4c8d4, 22, 22, 20, { ...FLAT, line: 2.2, rough: 0.9 });
    line(g, 0xffffff, 1.5, [8.5, 14, 22, 7, 35.5, 14], 0.6);
    for (const [x, y] of [[13, 16], [31, 16], [13, 28], [31, 28]]) { fill(g, el(x, y, 2.6), INK, 0.7); fill(g, el(x - 0.6, y - 0.6, 1.5), 0xf0f6fa); }
    line(g, 0x5a6c78, 1.6, [17, 25, 22, 19, 28, 24], 0.8);
  });

  // ---- Schicht 5 ----
  tex('schleim', 220, 220, (g) => {
    const blob = (r: number) => poly(...Array.from({ length: 72 }, (_, q) => { const a = (q / 72) * TAU, k = r * (1 + 0.06 * Math.sin(a * 4 + 1) + 0.04 * Math.sin(a * 7)); return [110 + Math.cos(a) * k, 110 + Math.sin(a) * k]; }).flat());
    const f = g.createRadialGradient(110, 110, 20, 110, 110, 104);
    f.addColorStop(0, css(0xe060b8, 0.8)); f.addColorStop(0.7, css(0xa83a90, 0.62)); f.addColorStop(1, css(0x7a2470, 0.7));
    g.fillStyle = f; g.fill(blob(96));
    g.strokeStyle = css(0xffa8e4, 0.75); g.lineWidth = 3; g.stroke(blob(95));
    g.strokeStyle = css(0xffffff, 0.16); g.lineWidth = 5; g.stroke(blob(86));
    for (let q = 0; q < 22; q++) { const a = q * 2.4, d = 24 + q * 3, x = 110 + Math.cos(a) * d, y = 110 + Math.sin(a) * d, r = 3 + (q % 4) * 1.8; fill(g, el(x, y, r), 0xffb8ea, 0.35); g.strokeStyle = css(0xffe0f6, 0.5); g.lineWidth = 1; g.stroke(el(x, y, r)); fill(g, el(x - r * 0.3, y - r * 0.4, r * 0.25), 0xffffff, 0.85); }
  });
  tex('brutnest', 100, 92, (g, i) => {
    const k = Math.sin((i / 4) * TAU) * 1.1;
    fill(g, el(51, 76, 44, 13), 0x07030c, 0.45);
    for (const s of [-1, 1]) for (const q of [0, 1]) limb(g, 0x7a2860, 6, [50 + s * 26, 62 + q * 6, 50 + s * 38, 66 + q * 8, 50 + s * (45 - q * 7), 76 + q * 7], 2);
    for (const [x, y, r, c] of [[26, 57, 21, 0x8c2f6f], [73, 58, 20, 0x8c2f6f], [50, 42, 29, 0xb3448d]]) vol(g, el(x, y, r + k * 0.4, r - k * 0.4), c, x, y, r, { line: 2.3, rough: 0.8 });
    for (const q of [[30, 22, 40, 14, 58, 14], [14, 48, 20, 40], [84, 46, 79, 41]]) line(g, 0xffb0e0, 2, q, 0.4);
    for (const [x, y, r] of [[50, 38, 12.5], [25, 57, 9], [75, 58, 9], [38, 66, 7], [63, 19, 6.5], [60, 65, 6]]) {
      glow(g, x, y, r * 2, 0xffa52e, 0.35 + k * 0.08);
      vol(g, el(x, y, r + k * 0.4), 0xffb52e, x, y, r, { line: 1.8, rough: 0.1 });
      fill(g, el(x + 1, y + r * 0.2, r * 0.45, r * 0.35, 0.6), 0x8a3010, 0.65);
      gloss(g, x - r * 0.35, y - r * 0.42, r * 0.3, r * 0.19, 0.9);
    }
  }, 4);
  tex('teiler', 66, 62, (g, i) => {
    legs(g, [21, 30, 39], 31, 12, 13, 2.8, 0x9a3f6c, i);
    const k = Math.sin((i / 4) * TAU);
    for (const [x, y, r, c] of [[21, 31, 16, 0xd46a9f], [42, 21.5 - k * 0.6, 12, 0xe98abb], [42, 40.5 + k * 0.6, 12, 0xe98abb]]) {
      oval(g, x, y, r, r, c, { line: 2.1 });
      fill(g, el(x - 1, y, r * 0.42), 0x8a2a5c, 0.55);
      gloss(g, x - r * 0.35, y - r * 0.4, r * 0.28, r * 0.17, 0.6);
    }
    for (const q of [[30, 31, 39, 31]]) line(g, INK, 2.4, q);
    for (const y of [21.5, 40.5]) { eye(g, 49, y - 3, 1.9, 0xfff0a0); eye(g, 49, y + 3, 1.9, 0xfff0a0); }
  }, 4);
  tex('teilerling', 32, 32, (g, i) => {
    legs(g, [11, 15, 19], 16, 5, 7, 1.7, 0x9a3f6c, i);
    oval(g, 16, 16, 9, 8.4, 0xf3a3cb, { line: 1.7 });
    fill(g, el(12, 16, 3.2), 0xb04a80, 0.5);
    gloss(g, 12, 12, 2.4, 1.4, 0.7);
    for (const s of [-1, 1]) eye(g, 20.5, 16 + s * 3.2, 1.6, 0xfff0a0);
  }, 4);
  tex('amme', 62, 54, (g, i) => {
    legs(g, [20, 27, 34], 27, 9, 13, 2.2, 0x4f9a6a, i);
    for (const s of [-1, 1]) limb(g, 0xbff0cc, 1.6, [46, 27 + s * 4, 54, 27 + s * 9, 57, 27 + s * 8], 1.1);
    oval(g, 21, 27, 17, 13.5, 0x8be0a4, { line: 2.1 });
    glow(g, 20, 27, 17, 0xc8ffd8, 0.35 + 0.15 * Math.sin((i / 4) * TAU));
    oval(g, 42, 27, 9, 9, 0xe8fff0, { line: 2 });
    fill(g, rr(11.5, 23, 17, 8, 2), INK, 0.35); fill(g, rr(16, 18.5, 8, 17, 2), INK, 0.35);
    fill(g, rr(12.5, 24, 15, 6, 1.5), 0xffffff); fill(g, rr(17, 19.5, 6, 15, 1.5), 0xffffff);
    fill(g, rr(13.5, 25, 13, 4, 1), 0x1f9a56); fill(g, rr(18, 20.5, 4, 13, 1), 0x1f9a56);
    for (const s of [-1, 1]) eye(g, 45, 27 + s * 4, 2.1, 0x5fe88a);
  }, 4);
  tex('urmutter', 212, 160, (g, i) => {
    const cx = 116, cy = 80, k = Math.sin((i / 4) * TAU);
    legs(g, [cx - 10, cx + 10, cx + 28], cy, 22, 44, 6.5, 0x7a2a60, i);
    // Hinterleib voller Bernstein
    for (const s of [-1, 1]) for (const x of [-92, -72, -50]) vol(g, poly(cx + x - 6, cy + s * 30, cx + x - 12, cy + s * (47 + (x + 92) * 0.1), cx + x + 8, cy + s * 34), 0xffd98a, cx + x, cy + s * 38, 11, { ...FLAT, line: 1.8 });
    oval(g, cx - 56, cy, 48 + k, 40 - k, 0xc9408f, { line: 3, rough: 0.7 });
    for (const x of [-88, -70, -50, -30]) { const h = 34 - Math.abs(x + 56) * 0.35; line(g, 0x6a1850, 3, [cx + x, cy - h, cx + x + 7, cy, cx + x, cy + h], 0.55); }
    for (const [x, y, r] of [[-82, -9, 8.5], [-62, -21, 9], [-44, -2, 11.5], [-66, 8, 9], [-80, 13, 6.5], [-48, 22, 8.5], [-36, -22, 7]]) {
      glow(g, cx + x, cy + y, r * 1.9, 0xffa52e, 0.35 + k * 0.08);
      oval(g, cx + x, cy + y, r + k * 0.4, r + k * 0.4, 0xffb52e, { line: 1.9, rough: 0.1 });
      fill(g, el(cx + x + 1, cy + y + 1, r * 0.4), 0x8a3010, 0.6);
      gloss(g, cx + x - r * 0.35, cy + y - r * 0.4, r * 0.28, r * 0.18, 0.9);
    }
    oval(g, cx + 6, cy, 29, 26, 0x8c2f6f, { line: 2.6 });
    line(g, 0xffb0e0, 2, [cx - 12, cy - 14, cx + 4, cy - 19, cx + 20, cy - 15], 0.4);
    for (const s of [-1, 1]) {
      vol(g, poly(cx + 22, cy + s * 13, cx + 2, cy + s * 50, cx + 38, cy + s * 23), 0xffd98a, cx + 20, cy + s * 28, 24, { ...FLAT, line: 2.4 });
      vol(g, poly(cx + 14, cy + s * 9, cx - 14, cy + s * 27, cx + 26, cy + s * 17), 0xffe4a8, cx + 10, cy + s * 17, 18, { ...FLAT, line: 2.2 });
      vol(g, poly(cx + 50, cy + s * 8, cx + 74, cy + s * (20 + k * 2), cx + 90, cy + s * (4 + k * 2), cx + 70, cy + s * 5), 0xfff0c2, cx + 70, cy + s * 10, 20, { ...FLAT, line: 2.4 });
    }
    oval(g, cx + 38, cy, 23, 24, 0xe275b5, { line: 2.7 });
    vol(g, poly(cx + 26, cy, cx + 40, cy - 7, cx + 52, cy, cx + 40, cy + 7), 0xffb52e, cx + 40, cy, 11, { ...FLAT, line: 1.8, rough: 0.1 });
    for (const s of [-1, 1]) { eye(g, cx + 49, cy + s * 11, 4.8, 0xfff0a0); eye(g, cx + 40, cy + s * 17, 3, 0xfff0a0); eye(g, cx + 54, cy + s * 4.5, 2.2, 0xfff0a0); line(g, INK, 3, [cx + 42, cy + s * 13, cx + 54, cy + s * 15.5].map((v, q) => (q % 2 ? v + s * 3 : v))); }
  }, 4);

  // ---- Einsatz: Dinge und Geschosse ----
  tex('roboter', 64, 50, (g) => miner(g, 29, 28, 0));
  tex('ore', 44, 44, (g) => {
    fill(g, el(23, 36, 17, 6), 0x07030c, 0.4);
    for (const [x, y, r] of [[11, 35, 6], [33, 35, 6.5], [22, 37, 7]]) vol(g, el(x, y, r, r * 0.7), 0x5a5470, x, y, r, { line: 1.6 });
    shard(g, 13, 35, 19, 4.6, -0.36, 0x3a8ae8, 1.7);
    shard(g, 31, 35, 21, 4.8, 0.34, 0x3a8ae8, 1.7);
    shard(g, 22, 37, 31, 6, 0.02, 0x4da6ff, 1.8);
    fill(g, el(19, 14, 1.3), 0xffffff);
  });
  tex('elevator', 80, 80, lift);
  tex('b-aufzug', 64, 64, (g) => { g.translate(-3, -3); g.scale(0.875, 0.875); lift(g); });
  tex('turret', 44, 44, (g) => {
    fill(g, el(23, 26, 20, 17), 0x07030c, 0.35);
    for (const a of [0.8, 2.35, 3.95, 5.5]) limb(g, 0x7d8494, 5, [22 + Math.cos(a) * 11, 22 + Math.sin(a) * 11, 22 + Math.cos(a) * 18, 22 + Math.sin(a) * 18], 1.8);
    vol(g, el(22, 22, 14), 0xffb020, 22, 22, 14, { line: 2.1 });
    vol(g, el(22, 22, 8.5), 0x5a5470, 22, 22, 8.5, { line: 1.6 });
  });
  tex('turretGun', 42, 18, (g) => {
    plate(g, 20, 3.6, 17, 4, 1.4, 0xc4ccd8, 1.6);
    plate(g, 20, 10.4, 17, 4, 1.4, 0xc4ccd8, 1.6);
    vol(g, rr(3, 2.5, 20, 13, 5), 0xffc24a, 13, 9, 11, { line: 1.8 });
    fill(g, rr(13, 6.6, 6, 4.8, 2), INK); fill(g, rr(14, 7.4, 4, 3.2, 1.3), 0xff5a4a);
  });
  tex('drone', 34, 34, (g) => {
    for (const [x, y] of [[7, 7], [27, 7], [7, 27], [27, 27]]) { limb(g, 0x7d8494, 2.2, [17, 17, x, y], 1.4); fill(g, el(x, y, 6.4), 0xd8f4ff, 0.35); g.strokeStyle = css(INK, 0.8); g.lineWidth = 1.3; g.stroke(el(x, y, 6.2)); line(g, 0xffffff, 1.4, [x - 5, y - 2, x + 5, y + 2], 0.8); fill(g, el(x, y, 1.6), INK); }
    vol(g, el(17, 17, 7.6), 0x7fd6ff, 17, 17, 7.6, { line: 1.9 });
    fill(g, el(17, 18, 3.6), INK); fill(g, el(17, 18, 2.4), 0xff5a4a); fill(g, el(16.2, 17.2, 0.8), 0xffffff);
  });
  tex('laser', 36, 36, (g) => { glow(g, 18, 18, 18, 0xff5ce1, 0.95); vol(g, el(18, 18, 6.6), 0xff5ce1, 18, 18, 7, { line: 1.6, rough: 0 }); fill(g, el(18, 18, 3.6), 0xffffff, 0.9); });
  tex('grenade', 24, 24, (g) => {
    plate(g, 9.5, 1.5, 5, 5, 1.5, 0xc8cdd8, 1.5);
    limb(g, 0xc8cdd8, 1.4, [14, 3, 18.5, 5, 18.5, 9], 1);
    vol(g, el(12, 13.5, 8), 0x5f9a3f, 12, 13.5, 8, { line: 1.8 });
    line(g, INK, 1.1, [4.6, 13.5, 19.4, 13.5], 0.6); line(g, INK, 1.1, [12, 6, 12, 21], 0.6);
    fill(g, rr(5, 9, 14, 2.6, 1), 0xffe14d);
  });
  tex('bullet', 26, 12, (g) => {
    const f = g.createLinearGradient(1, 0, 22, 0);
    f.addColorStop(0, css(0xffa02e, 0)); f.addColorStop(1, css(0xffd23a, 0.95));
    g.fillStyle = f; g.fill(poly(1, 6, 18, 2, 18, 10));
    fill(g, el(19, 6, 5.4, 4.2), 0x7a3a08);
    fill(g, el(19, 6, 4.4, 3.2), 0xffd23a);
    fill(g, el(20, 5.6, 2.5, 1.7), 0xffffff);
  });
  tex('acid', 30, 20, (g) => {
    glow(g, 18, 10, 10, 0x9cff3a, 0.6);
    fill(g, poly(2, 10, 16, 4, 16, 16), 0x6fd020, 0.45);
    fill(g, el(6, 7, 1.8), 0x9cff3a, 0.7); fill(g, el(4.5, 13, 1.3), 0x9cff3a, 0.6);
    vol(g, el(19, 10, 6.6, 6), 0x9cff3a, 19, 10, 6.6, { line: 1.7, rough: 0, ink: 0x1f4a08 });
    fill(g, el(16.8, 7.6, 1.7), 0xffffff);
  });
  tex('gem', 22, 26, (g) => {
    glow(g, 11, 13, 11, 0x3ce8d8, 0.7);
    const p = poly(11, 3, 17.5, 11, 11, 23, 4.5, 11);
    g.strokeStyle = css(INK); g.lineWidth = 3; g.stroke(p);
    fill(g, poly(11, 3, 4.5, 11, 11, 11), 0xc8fff8); fill(g, poly(11, 3, 17.5, 11, 11, 11), 0x6ff4e6);
    fill(g, poly(4.5, 11, 11, 11, 11, 23), 0x35d6c8); fill(g, poly(17.5, 11, 11, 11, 11, 23), 0x178a8a);
    fill(g, el(8.6, 8.8, 1.1), 0xffffff);
  });
  tex('spark', 10, 10, (g) => { const f = g.createRadialGradient(5, 5, 0, 5, 5, 5); f.addColorStop(0, '#fff'); f.addColorStop(0.55, 'rgba(255,255,255,.95)'); f.addColorStop(1, 'rgba(255,255,255,0)'); g.fillStyle = f; g.fillRect(0, 0, 10, 10); });
  tex('feuer', 34, 24, (g) => { glow(g, 10, 12, 12, 0xffb03a, 1); fill(g, poly(3, 12, 10, 6, 32, 12, 10, 18), 0xffd76a, 0.9); fill(g, poly(4, 12, 10, 9, 22, 12, 10, 15), 0xffffff); });
  tex('warnung', 56, 52, (g) => {
    glow(g, 28, 30, 27, 0xffd23a, 0.55);
    vol(g, new Path2D('M28 5 L50 44 Q51 47 47 47 L9 47 Q5 47 6 44Z'), 0xffd23a, 28, 32, 24, { line: 3, rough: 0.2 });
    fill(g, rr(25.4, 17, 5.2, 16, 2.4), INK); fill(g, el(28, 39.5, 3.1), INK);
  });

  // ---- Feuer, Lava, Trümmer ----
  tex('flamme', 32, 32, (g) => { const f = g.createRadialGradient(16, 16, 0, 16, 16, 16); f.addColorStop(0, 'rgba(255,255,255,1)'); f.addColorStop(0.4, 'rgba(255,255,255,.75)'); f.addColorStop(1, 'rgba(255,255,255,0)'); g.fillStyle = f; for (const [x, y, r] of [[16, 16, 14], [11, 13, 8], [21, 19, 8]]) { g.save(); g.clip(el(x, y, r)); g.globalAlpha = 0.6; g.fillRect(0, 0, 32, 32); g.restore(); } });
  tex('brand', 32, 36, (g, i) => {
    glow(g, 16, 22, 16, 0xff7a1f, 0.6);
    for (const [k, c] of [[1, 0xe8432e], [0.68, 0xff9a2e], [0.36, 0xffe98a]] as const) {
      const s = Math.sin((i / 4) * TAU) * 3 * k, h = 26 * k, w = 10 * k;
      fill(g, new Path2D(`M${16 - w} 28 Q${16 - w * 1.1} ${28 - h * 0.5} ${16 - w * 0.45 - s} ${28 - h * 0.7} Q${16 - w * 0.2} ${28 - h * 0.5} ${16 + s} ${28 - h} Q${16 + w * 0.5} ${28 - h * 0.6} ${16 + w * 0.6 + s * 0.6} ${28 - h * 0.62} Q${16 + w * 1.2} ${28 - h * 0.3} ${16 + w} 28 Q16 ${28 + w * 0.6} ${16 - w} 28Z`), c, 0.92);
    }
  }, 4);
  tex('knall', 128, 128, (g) => {
    glow(g, 64, 64, 63, 0xffa02e, 1);
    for (const [R, c, n] of [[60, 0xd93a10, 13], [48, 0xff8a2b, 11], [33, 0xffd76a, 9], [18, 0xffffff, 7]] as const) fill(g, poly(...Array.from({ length: n * 2 }, (_, q) => { const a = (q / (n * 2)) * TAU, r = q % 2 ? R * 0.68 : R * (0.86 + ((q * 5) % 3) * 0.07); return [64 + Math.cos(a) * r, 64 + Math.sin(a) * r]; }).flat()), c, 0.8);
  });
  tex('glutfleck', 128, 128, (g) => {
    const f = g.createRadialGradient(64, 64, 4, 64, 64, 64); f.addColorStop(0, css(0xff7a2b, 0.62)); f.addColorStop(0.75, css(0xd93a10, 0.4)); f.addColorStop(1, css(0xd93a10, 0)); g.fillStyle = f; g.fill(el(64, 64, 64));
    for (let q = 0; q < 26; q++) { const a = q * 2.4, d = 8 + q * 1.9, x = 64 + Math.cos(a) * d, y = 64 + Math.sin(a) * d; fill(g, el(x, y, 4 + (q % 3) * 1.6, 3 + (q % 2), a), 0x3a1410, 0.75); line(g, 0xffc23a, 1.5, [x - 5, y + 3, x + 5, y + 2], 0.8); }
  });
  tex('pfuetze', 96, 96, (g) => {
    const p = (r: number) => poly(...Array.from({ length: 36 }, (_, q) => { const a = (q / 36) * TAU, k = r * (1 + 0.05 * Math.sin(a * 3) + 0.04 * Math.sin(a * 7 + 1)); return [48 + Math.cos(a) * k, 48 + Math.sin(a) * k]; }).flat());
    fill(g, p(44), 0x1c0a0a, 0.9);
    vol(g, p(39.5), 0xff6a1f, 48, 48, 44, { ...FLAT, line: 0, rough: 0.3 });
    for (let q = 0; q < 11; q++) { const a = q * 2.4, d = 9 + q * 2.3; fill(g, el(48 + Math.cos(a) * d, 48 + Math.sin(a) * d, 5.5 - (q % 3), 3.6, a), 0xa82a10, 0.65); }
    for (const [x, y, r] of [[40, 40, 4], [57, 53, 5], [50, 30, 2.6]]) { fill(g, el(x, y, r), 0xffd76a); fill(g, el(x - 1, y - 1, r * 0.35), 0xffffff, 0.9); }
  });
  tex('stein', 24, 24, (g) => vol(g, poly(3, 13, 6, 5, 13, 2.5, 20, 7, 21, 15, 15, 21, 7, 20), 0xd8d0d8, 12, 12, 10, { line: 1.8, rough: 0.8 }));
  tex('huegel', 68, 68, (g) => { for (let q = 0; q < 10; q++) { const a = (q / 10) * TAU, x = 34 + Math.cos(a) * 20, y = 34 + Math.sin(a) * 20; vol(g, el(x, y, 9 + (q % 3) * 1.5, 8), q % 2 ? 0x8a645a : 0x74524c, x, y, 9, { ...FLAT, line: 1.8 }); } vol(g, el(34, 34, 19), 0x9a7266, 34, 34, 19, { ...FLAT, line: 1.6, rough: 1 }); });
  tex('brocken', 40, 40, (g) => { glow(g, 20, 20, 20, 0xff7a1f, 0.9); vol(g, poly(9, 20, 13, 11, 22, 9, 30, 14, 31, 23, 24, 30, 14, 29), 0x7a2a18, 20, 20, 12, { ...FLAT, line: 1.8 }); for (const q of [[12, 18, 19, 20, 24, 14], [19, 20, 21, 27], [24, 21, 29, 22]]) line(g, 0xffc23a, 2, q); });

  // ---- Zeichen für Karten ----
  tex('u-herz', 48, 48, (g) => { vol(g, new Path2D('M24 42 C6 29 4 19 8 13 C12 7 20 7 24 15 C28 7 36 7 40 13 C44 19 42 29 24 42Z'), 0xff4d6d, 24, 23, 20, { line: 2.4, rough: 0.15 }); gloss(g, 14.5, 15.5, 4, 2.4, 0.75); });
  tex('u-schild', 48, 48, (g) => { vol(g, new Path2D('M24 5 Q32 10 41 10 Q42 32 24 44 Q6 32 7 10 Q16 10 24 5Z'), 0x7f9cf0, 24, 23, 20, { line: 2.4, rough: 0.3 }); fill(g, new Path2D('M24 9 L24 40 Q10 30 11 13 Q18 13 24 9Z'), 0xffffff, 0.22); });
  tex('u-stiefel', 48, 48, (g) => { vol(g, new Path2D('M13 6 L27 6 L27 24 Q40 26 41 38 L13 38Z'), 0xb8743c, 24, 22, 20, { line: 2.4 }); plate(g, 11, 36, 32, 6.5, 2.5, 0x4a4458, 2); plate(g, 11.5, 5, 17, 6, 2.5, 0xe8d8b8, 1.8); for (const y of [16, 22, 28]) line(g, 0xffffff, 2.2, [2, y, 9, y], 0.7); });
  tex('u-zahn', 48, 48, (g) => { glow(g, 24, 24, 22, 0x9cff3a, 0.4); for (const s of [-1, 1]) vol(g, poly(24 + s * 4, 8, 24 + s * 17, 11, 24 + s * 8, 38), 0xfff3dc, 24 + s * 9, 18, 16, { line: 2.2, rough: 0.1 }); fill(g, el(32, 41, 2.8, 3.6), 0x9cff3a); });
  tex('u-stern', 48, 48, (g) => { glow(g, 24, 24, 24, 0xffe14d, 0.7); vol(g, poly(...Array.from({ length: 10 }, (_, q) => { const a = (q / 10) * TAU - Math.PI / 2, r = q % 2 ? 8.5 : 19; return [24 + Math.cos(a) * r, 25 + Math.sin(a) * r]; }).flat()), 0xffd23a, 24, 24, 18, { line: 2.4, rough: 0.1 }); });

  // ---- Licht und Schatten ----
  const soft = (key: string, c: number, a: number) => tex(key, 64, 64, (g) => { const f = g.createRadialGradient(32, 32, 0, 32, 32, 32); f.addColorStop(0, css(c, a)); f.addColorStop(0.5, css(c, a * 0.42)); f.addColorStop(1, css(c, 0)); g.fillStyle = f; g.fillRect(0, 0, 64, 64); });
  soft('schein', 0xffffff, 0.8);
  tex('schatten', 64, 64, (g) => { const f = g.createRadialGradient(32, 32, 8, 32, 32, 31); f.addColorStop(0, css(0x05020a, 1)); f.addColorStop(0.6, css(0x05020a, 0.75)); f.addColorStop(1, css(0x05020a, 0)); g.fillStyle = f; g.fillRect(0, 0, 64, 64); });
  tex('staub', 32, 32, (g) => { for (const [x, y, r] of [[13, 18, 9], [20, 17, 8], [16, 12, 8]]) { const f = g.createRadialGradient(x, y, 0, x, y, r); f.addColorStop(0, 'rgba(255,255,255,.75)'); f.addColorStop(1, 'rgba(255,255,255,0)'); g.fillStyle = f; g.fillRect(0, 0, 32, 32); } });
  tex('dunkel', 340, 192, (g) => { g.scale(340 / 192, 1); const f = g.createRadialGradient(96, 96, 16, 96, 96, 60); f.addColorStop(0, 'rgba(255,255,255,0)'); f.addColorStop(0.45, 'rgba(255,255,255,.2)'); f.addColorStop(0.8, 'rgba(255,255,255,.58)'); f.addColorStop(1, 'rgba(255,255,255,.74)'); g.fillStyle = f; g.fillRect(0, 0, 192, 192); });
  tex('schloss', 46, 54, (g) => {
    for (const [w, c] of [[11, INK], [6.5, 0xb8a03a], [3, 0xffe98a]] as const) { g.strokeStyle = css(c); g.lineWidth = w; g.beginPath(); g.moveTo(12, 28); g.lineTo(12, 18); g.arc(23, 18, 11, Math.PI, 0); g.lineTo(34, 28); g.stroke(); }
    vol(g, rr(5, 23, 36, 27, 6), 0xffd23a, 23, 34, 22, { line: 2.4 });
    fill(g, el(23, 34, 4.2), INK); fill(g, rr(21, 34, 4, 9, 1.5), INK);
  });
}

/** Grubenroboter; auch auf dem Roboterwerk zu sehen. */
export function miner(g: C, cx: number, cy: number, turn: number) {
  for (const s of [-1, 1]) plate(g, cx + s * 9 - 5.5, cy + 8, 11, 8, 3.5, 0x4a5560, 1.7);
  limb(g, 0xc8cdd8, 1.8, [cx, cy - 10, cx, cy - 17], 1.3);
  vol(g, el(cx, cy - 19, 3), 0xff5a4a, cx, cy - 19, 3, { line: 1.4, rough: 0 });
  plate(g, cx - 15, cy - 11, 30, 21, 5, 0xffb52e, 2);
  fill(g, rr(cx - 11.5, cy - 7.5, 22, 11.5, 3), INK);
  fill(g, rr(cx - 10, cy - 6, 19, 8.5, 2), 0x1f4a6a);
  for (const x of [-4.5, 4]) { glow(g, cx + x, cy - 1.8, 5, 0x7ff0ff, 0.8); fill(g, rr(cx + x - 1.6, cy - 4, 3.2, 4.6, 1.4), 0xbff6ff); }
  vol(g, poly(cx + 16, cy - 7, cx + 30, cy, cx + 16, cy + 7), 0xdfe8ee, cx + 20, cy, 10, { line: 1.8 });
  for (let q = 0; q < 3; q++) { const x = cx + 17.5 + q * 4 + turn, h = 6 - q * 1.9; line(g, INK, 1.2, [x, cy - h, x + 1.6, cy + h], 0.7); }
}

/** Plattform des Aufzugs (80 × 80), im Einsatz und in der Basis. */
function lift(g: C) {
  fill(g, el(42, 45, 38, 35), 0x07030c, 0.35);
  plate(g, 5, 5, 70, 70, 12, 0x5d6678, 2.4);
  plate(g, 11, 11, 58, 58, 8, 0x98a2b6, 1.4);
  // Warnstreifen am Rand
  g.save(); const p = new Path2D(); p.roundRect(11, 11, 58, 58, 8); p.roundRect(18, 18, 44, 44, 5); g.clip(p, 'evenodd');
  for (let q = -80; q < 160; q += 13) fill(g, poly(q, 80, q + 6.5, 80, q + 86.5, 0, q + 80, 0), 0xffd23a, 0.95);
  for (let q = -73.5; q < 160; q += 13) fill(g, poly(q, 80, q + 6.5, 80, q + 86.5, 0, q + 80, 0), 0x2a2236, 0.95);
  g.restore();
  plate(g, 18, 18, 44, 44, 5, 0x4a5266, 1.6);
  for (let q = 24; q < 60; q += 6) line(g, 0x2c3242, 1.4, [20, q, 60, q], 0.8);
  glow(g, 40, 40, 24, 0xffe14d, 0.55);
  const a = poly(40, 23, 55, 40, 46, 40, 46, 56, 34, 56, 34, 40, 25, 40);
  g.strokeStyle = css(INK); g.lineWidth = 4.5; g.stroke(a);
  vol(g, a, 0xffe14d, 40, 40, 20, { line: 0, rough: 0.1 });
  for (const [x, y] of [[9, 9], [71, 9], [9, 71], [71, 71]]) { fill(g, el(x, y, 2.4), INK); fill(g, el(x - 0.5, y - 0.5, 1.5), 0xd8e0ec); }
}
