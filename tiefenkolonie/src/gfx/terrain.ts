import type Phaser from 'phaser';
import { canvas, css, dark, el, fill, glow, hash, INK, light, line, mix, poly, shard, vol, type C } from './paint';

/** Malt Boden und Fels als ein zusammenhängendes Bild in Stücken; die Felder darunter gelten nur noch für die Regeln. */
const T = 32, CHUNK = 512, TAU = Math.PI * 2;
/** So weit ragt die Oberseite der Felsen nach oben über ihre Vorderseite. */
const RISE = 11;

export interface Theme {
  floor: number;
  /** Zweite Bodenfarbe für große weiche Flecken. */
  patch: number;
  wall: number;
  edge: number;
  deep: number;
  /** Farbe des Eigenlichts (Pilze, Kristalle, Risse). */
  shine: number;
  /** Muster im Boden. */
  kind: 'stein' | 'kristall' | 'basalt' | 'eisen' | 'fleisch' | 'moos';
}

export const THEMES: Record<number | 'basis', Theme> = {
  1: { floor: 0x675274, patch: 0x7e6086, wall: 0x3c2b52, edge: 0x8a6fa8, deep: 0x120a20, shine: 0x5fe8d8, kind: 'stein' },
  2: { floor: 0x35526e, patch: 0x477a8c, wall: 0x233a5c, edge: 0x74b8d8, deep: 0x081020, shine: 0x7ff0ff, kind: 'kristall' },
  3: { floor: 0x6b4644, patch: 0x4e353a, wall: 0x40272a, edge: 0x9a5a44, deep: 0x100609, shine: 0xff7a2b, kind: 'basalt' },
  4: { floor: 0x425b66, patch: 0x556c70, wall: 0x283d49, edge: 0x7fa6b8, deep: 0x080f14, shine: 0x6fd6ff, kind: 'eisen' },
  5: { floor: 0x61304f, patch: 0x7c3f5e, wall: 0x431b3b, edge: 0xb0608e, deep: 0x16051a, shine: 0xffb52e, kind: 'fleisch' },
  basis: { floor: 0x588874, patch: 0x7c9e6c, wall: 0x3a3352, edge: 0x8d86b0, deep: 0x130d20, shine: 0x8dffb0, kind: 'moos' },
};

/** Kachelbares Rauschen 0 … 1. */
function noise(size: number, cell: number, seed: number): Float32Array {
  const n = size / cell, out = new Float32Array(size * size);
  const s = Float32Array.from({ length: size }, (_, i) => { const t = (i % cell) / cell; return t * t * (3 - 2 * t); });
  const at = Float32Array.from({ length: n * n }, (_, i) => hash(i % n, Math.floor(i / n), seed));
  for (let y = 0; y < size; y++) {
    const y0 = Math.floor(y / cell), y1 = (y0 + 1) % n, ty = s[y];
    for (let x = 0; x < size; x++) {
      const x0 = Math.floor(x / cell), x1 = (x0 + 1) % n, tx = s[x];
      const a = at[y0 * n + x0], b = at[y0 * n + x1], c = at[y1 * n + x0], d = at[y1 * n + x1];
      out[y * size + x] = (a + (b - a) * tx) * (1 - ty) + (c + (d - c) * tx) * ty;
    }
  }
  return out;
}

/** Steinige, kachelbare Fläche mit Licht von oben links. */
function stone(size: number, base: number, other: number, rough: number, seed: number): HTMLCanvasElement {
  const [c, g] = canvas(size, size);
  const big = noise(size, size / 4, seed), mid = noise(size, 32, seed + 1), fine = noise(size, 8, seed + 2), dust = noise(size, 2, seed + 3);
  const h = new Float32Array(size * size);
  for (let i = 0; i < h.length; i++) h[i] = big[i] * 0.4 + mid[i] * 0.55 + fine[i] * 0.26 + dust[i] * 0.09;
  const img = g.createImageData(size, size), px = img.data;
  const rgb = (n: number) => [n >> 16, (n >> 8) & 255, n & 255];
  const A = rgb(base), B = rgb(other);
  for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) {
    const i = y * size + x;
    // Gefälle nach unten rechts = Licht
    const slope = h[i] - h[((y + 2) % size) * size + ((x + 2) % size)];
    const k = 1 + slope * rough + (h[i] - 0.65) * 0.3, t = Math.max(0, Math.min(1, (big[i] - 0.35) * 1.6));
    for (let q = 0; q < 3; q++) px[i * 4 + q] = (A[q] + (B[q] - A[q]) * t * 0.55) * k;
    px[i * 4 + 3] = 255;
  }
  g.putImageData(img, 0, 0);
  return c;
}

/** Malt etwas, das über den Rand der Kachel läuft, an allen Seiten mit. */
function wrap(size: number, x: number, y: number, r: number, draw: (x: number, y: number) => void) {
  for (const dx of [-size, 0, size]) for (const dy of [-size, 0, size]) {
    if (x + dx > -r && x + dx < size + r && y + dy > -r && y + dy < size + r) draw(x + dx, y + dy);
  }
}

/** Gezackter Riss ab (x, y). */
function crack(x: number, y: number, a: number, len: number, seed: number): number[] {
  const q = [x, y];
  for (let i = 0, n = Math.ceil(len / 9); i < n; i++) {
    a += (hash(i, seed, 31) - 0.5) * 1.3;
    x += Math.cos(a) * 9;
    y += Math.sin(a) * 9;
    q.push(x, y);
  }
  return q;
}

function floorTile(t: Theme, seed: number): HTMLCanvasElement {
  const S = 512, c = stone(S, t.floor, t.patch, t.kind === 'fleisch' || t.kind === 'moos' ? 0.9 : 1.35, seed), g = c.getContext('2d')!;
  g.lineCap = g.lineJoin = 'round';
  const R = (i: number, k: number) => hash(i, k, seed + 77);
  const many = (n: number, k: number, r: number, f: (x: number, y: number, i: number) => void) => {
    for (let i = 0; i < n; i++) wrap(S, R(i, k) * S, R(i, k + 1) * S, r, (x, y) => f(x, y, i));
  };
  const hollow = (q: number[], a: number, w: number) => {
    line(g, light(t.floor, 0.5), w, q.map((v, j) => (j % 2 ? v + 1.3 : v + 0.8)), a * 0.45);
    line(g, dark(t.floor, 0.7), w, q, a);
  };
  if (t.kind === 'eisen') {
    // große Platten mit Fugen und Rost
    many(16, 1, 60, (x, y, i) => { g.save(); g.globalAlpha = 0.16; vol(g, el(x, y, 26 + R(i, 5) * 26, 16 + R(i, 6) * 16, R(i, 7) * 3), 0x9a5a3a, x, y, 45, { line: 0, l: [0, 0] }); g.restore(); });
    many(16, 11, 90, (x, y, i) => hollow(crack(x, y, Math.floor(R(i, 9) * 4) * 0.785, 80, i + seed), 0.5, 1.6));
    many(90, 21, 6, (x, y, i) => fill(g, el(x, y, 1 + R(i, 3), 0.9), i % 3 ? 0xc6e2ee : 0x16242c, 0.4));
  } else if (t.kind === 'basalt') {
    many(26, 1, 90, (x, y, i) => {
      const q = crack(x, y, R(i, 9) * TAU, 60, i + seed);
      if (i % 3) { hollow(q, 0.65, 2); return; }
      line(g, 0x1a0b0d, 5, q, 0.6);
      line(g, 0xd9400f, 2.4, q, 0.6);
      line(g, 0xffa040, 1, q, 0.65);
    });
  } else if (t.kind === 'fleisch') {
    many(18, 1, 120, (x, y, i) => {
      const q = crack(x, y, R(i, 9) * TAU, 105, i + seed);
      line(g, 0x3a1230, 6, q, 0.35);
      line(g, 0xb0507e, 3, q, 0.45);
      line(g, 0xe08ab0, 1, q.map((v) => v - 0.8), 0.35);
    });
    many(34, 11, 14, (x, y, i) => { g.save(); g.globalAlpha = 0.5; vol(g, el(x, y, 3 + R(i, 4) * 6), mix(t.patch, 0xe08ab0, 0.25), x, y, 8, { line: 0.6 }); g.restore(); });
  } else if (t.kind === 'moos') {
    many(420, 1, 6, (x, y, i) => {
      const c2 = [0x6fae7c, 0x35604f, 0x8cc07a, 0x4f8f78][i % 4], b = (R(i, 6) - 0.5) * 3;
      line(g, c2, 1.3, [x, y, x + b, y - 3 - R(i, 5) * 4], 0.55);
      line(g, c2, 1.3, [x + 2, y, x + 2 + b * 1.4, y - 2 - R(i, 7) * 4], 0.5);
    });
    many(26, 21, 9, (x, y, i) => vol(g, el(x, y, 1.8 + R(i, 3) * 2.6, 1.5 + R(i, 3) * 1.8), 0x8b93a0, x, y, 4, { line: 0.7 }));
  } else {
    many(20, 1, 90, (x, y, i) => hollow(crack(x, y, R(i, 9) * TAU, 55, i + seed), 0.5, 1.6));
    if (t.kind === 'kristall') many(60, 41, 6, (x, y, i) => fill(g, poly(x, y - 2.4, x + 1.5, y, x, y + 2.4, x - 1.5, y), 0xbff6ff, 0.25 + R(i, 3) * 0.4));
  }
  if (t.kind !== 'moos' && t.kind !== 'fleisch') {
    many(60, 31, 12, (x, y, i) => {
      const r = 1.4 + R(i, 3) ** 3 * 5;
      fill(g, el(x + 1, y + r * 0.6, r * 1.15, r * 0.6), 0x0a0510, 0.35);
      vol(g, el(x, y, r, r * 0.78, R(i, 4) * 3), light(t.floor, 0.14), x, y, r, { line: 0.5 });
    });
  }
  return c;
}

function rockTile(t: Theme, seed: number): HTMLCanvasElement {
  const c = stone(256, t.wall, mix(t.wall, t.edge, 0.3), 2.3, seed + 300), g = c.getContext('2d')!;
  g.lineCap = g.lineJoin = 'round';
  for (let i = 0; i < 15; i++) wrap(256, hash(i, 1, seed) * 256, hash(i, 2, seed) * 256, 60, (x, y) => {
    const q = crack(x, y, hash(i, 3, seed) * TAU, 42, i + seed + 50);
    line(g, t.edge, 1.2, q.map((v) => v + 1.2), 0.28);
    line(g, t.deep, 2, q, 0.6);
  });
  return c;
}

// ---- Umriss ----

export interface Grid { w: number; h: number; x0?: number; y0?: number; solid: (x: number, y: number) => boolean }

/** Umrisse aller Flächen, für die solid gilt, als runde, leicht krumme Linien (Koordinaten in Pixeln). */
export function contour(grid: Grid, wobble = 4, closed = false): Path2D {
  const { w, h } = grid, W = w + 1;
  const solid = (x: number, y: number) => (x < 0 || y < 0 || x >= w || y >= h ? !closed : grid.solid(x, y));
  const next = new Map<number, number[]>();
  const add = (ax: number, ay: number, bx: number, by: number) => {
    const k = ay * W + ax, v = next.get(k);
    if (v) v.push(by * W + bx);
    else next.set(k, [by * W + bx]);
  };
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    if (!solid(x, y)) continue;
    if (!solid(x, y - 1)) add(x, y, x + 1, y);
    if (!solid(x + 1, y)) add(x + 1, y, x + 1, y + 1);
    if (!solid(x, y + 1)) add(x + 1, y + 1, x, y + 1);
    if (!solid(x - 1, y)) add(x, y + 1, x, y);
  }
  // Randflächen außerhalb der Karte schließen den Umriss, falls Boden bis an den Rand reicht
  const px = (k: number): [number, number] => {
    const x = k % W, y = (k - x) / W;
    return [(x + (grid.x0 ?? 0)) * T + (hash(x, y, 1) - 0.5) * 2 * wobble, (y + (grid.y0 ?? 0)) * T + (hash(x, y, 2) - 0.5) * 2 * wobble];
  };
  const path = new Path2D();
  for (const [start, outs] of next) {
    while (outs.length) {
      const loop = [start];
      let from = start, at = outs.pop()!;
      while (at !== start) {
        loop.push(at);
        const o = next.get(at);
        if (!o?.length) break;
        let i = 0;
        if (o.length > 1) {
          // an einer Ecke mit zwei Wegen rechts abbiegen: schräg liegende Felsen bleiben getrennt
          const d = at - from, right = d === 1 ? W : d === W ? -1 : d === -1 ? -W : 1;
          i = Math.max(0, o.indexOf(at + right));
        }
        from = at;
        at = o.splice(i, 1)[0];
      }
      // Treppenstufen etwas glätten, damit schräge Wände schräg aussehen
      const raw = loop.map(px), n = raw.length;
      const p = raw.map((o, i) => { const a = raw[(i + n - 1) % n], b = raw[(i + 1) % n]; return [o[0] * 0.58 + (a[0] + b[0]) * 0.21, o[1] * 0.58 + (a[1] + b[1]) * 0.21] as [number, number]; });
      const m = (i: number) => [(p[i % n][0] + p[(i + 1) % n][0]) / 2, (p[i % n][1] + p[(i + 1) % n][1]) / 2] as const;
      path.moveTo(...m(0));
      for (let i = 1; i <= n; i++) path.quadraticCurveTo(...p[i % n], ...m(i));
      path.closePath();
    }
  }
  return path;
}

// ---- Dinge am Boden ----

type Decal = { c: HTMLCanvasElement; r: number };
function decal(r: number, draw: (g: C) => void): Decal {
  const [c, g] = canvas(r * 2, r * 2);
  g.lineCap = g.lineJoin = 'round';
  g.translate(r, r);
  draw(g);
  return { c, r };
}
const under = (g: C, w: number, h = w * 0.4) => fill(g, el(1, 2, w, h), 0x07030c, 0.4);

/** Kleine Dinge je Schicht; keins davon hält jemanden auf. */
function decals(t: Theme): Decal[] {
  const rock = (r: number, c: number) => decal(r + 6, (g) => {
    under(g, r * 1.1);
    vol(g, poly(-r, 0, -r * 0.7, -r * 0.7, 0, -r * 0.95, r * 0.75, -r * 0.55, r, 1, r * 0.4, r * 0.4, -r * 0.6, r * 0.4), c, 0, -r * 0.3, r, { line: 1.3 });
    fill(g, poly(-r * 0.6, -r * 0.6, 0, -r * 0.85, r * 0.3, -r * 0.5, -r * 0.3, -r * 0.35), 0xffffff, 0.16);
  });
  const shroom = (s: number, c: number) => decal(24, (g) => {
    glow(g, 0, -5, 22, c, 0.35);
    under(g, 9 * s);
    for (const [x, y, k] of [[-5, 2, 0.7], [6, 3, 0.55], [0, 0, 1]]) {
      const r = 6.5 * s * k;
      line(g, INK, 5 * k * s, [x, y, x, y - r]);
      line(g, 0xe8dcf0, 2.6 * k * s, [x, y, x, y - r]);
      const cap = new Path2D();
      cap.ellipse(x, y - r, r, r * 0.8, 0, Math.PI, 0);
      cap.closePath();
      vol(g, cap, c, x, y - r, r, { line: 1.2 });
      fill(g, el(x - r * 0.35, y - r * 1.35, r * 0.18), 0xffffff, 0.8);
      fill(g, el(x + r * 0.3, y - r * 1.3, r * 0.14), 0xffffff, 0.7);
    }
  });
  const gems = (c: number, s: number) => decal(26, (g) => {
    glow(g, 0, -6, 25, c, 0.35);
    under(g, 12 * s);
    shard(g, -6 * s, 2, 13 * s, 3 * s, -0.5, c, 1.2);
    shard(g, 6 * s, 2, 11 * s, 3 * s, 0.55, c, 1.2);
    shard(g, 0, 3, 19 * s, 3.8 * s, 0.05, c, 1.2);
  });
  const bones = decal(20, (g) => {
    for (const [w, c] of [[4.6, INK], [2.4, 0xd8cdb8]]) { line(g, c, w, [-10, 3, 6, -3]); line(g, c, w, [-6, -5, 9, 5]); }
    vol(g, el(-9, -4, 4.5, 4), 0xd8cdb8, -9, -4, 5, { line: 1.1 });
    fill(g, el(-10.5, -4, 1.1), INK);
    fill(g, el(-7.5, -4, 1.1), INK);
  });
  if (t.kind === 'kristall') return [gems(0x5fd8f0, 1), gems(0x8a9cff, 0.8), gems(0x7ff0ff, 0.6), rock(8, 0x4d6c8c), rock(5, 0x5c80a0)];
  if (t.kind === 'basalt') return [
    rock(9, 0x5c3c3c), rock(6, 0x6b4642), bones,
    decal(26, (g) => { glow(g, 0, 0, 24, 0xff6a1f, 0.5); fill(g, poly(-9, 1, -2, -5, 8, -2, 10, 3, 1, 6), 0x1a0b0d); fill(g, poly(-6, 1, -1, -3, 6, -1, 7, 2, 1, 4), 0xff7a2b); fill(g, poly(-3, 0.6, 0, -1.5, 4, 0, 1, 2.5), 0xffd76a); }),
    decal(24, (g) => { under(g, 11); shard(g, -5, 3, 12, 4, -0.35, 0x4a3038, 1.3); shard(g, 5, 3, 10, 4, 0.4, 0x4a3038, 1.3); shard(g, 0, 4, 18, 4.5, 0, 0x5c3c42, 1.3); }),
  ];
  if (t.kind === 'eisen') return [
    rock(9, 0x5f7a88), rock(6, 0x8a5a44),
    decal(22, (g) => { under(g, 11); for (let i = -4; i <= 4; i++) line(g, i % 2 ? 0x9fc0cf : 0x243641, 2, [i * 1.6, 2, i * 3.1, -8 - (4 - Math.abs(i)) * 2.2]); }),
    decal(20, (g) => { for (const r of [14, 9.5, 5]) { g.strokeStyle = css(0x8fd8f4, 0.22); g.lineWidth = 1.5; g.stroke(el(0, 0, r, r * 0.7)); } }),
    decal(18, (g) => { under(g, 9); vol(g, el(0, -2, 7, 6), 0x7d8f9a, 0, -2, 7, { line: 1.3 }); fill(g, el(0, -2, 2.6), INK); }),
  ];
  if (t.kind === 'fleisch') return [
    decal(24, (g) => { glow(g, 0, -4, 22, 0xffb52e, 0.35); under(g, 11); for (const [x, y, r] of [[-6, 0, 5], [6, 1, 4.5], [0, -4, 6.5]]) { vol(g, el(x, y, r, r * 1.15), 0xffb52e, x, y, r, { line: 1.3 }); fill(g, el(x + 0.5, y + 1, r * 0.4), 0x7a2f10, 0.6); } }),
    decal(24, (g) => { for (let i = 0; i < 6; i++) { const a = (i / 6) * TAU + 0.3; line(g, 0xe8b8d0, 1.3, [0, 0, Math.cos(a) * 20, Math.sin(a) * 14], 0.35); } for (const r of [6, 12, 17]) { g.strokeStyle = css(0xe8b8d0, 0.28); g.lineWidth = 1; g.stroke(el(0, 0, r, r * 0.7)); } }),
    decal(20, (g) => { under(g, 9); for (const x of [-6, 0, 6]) { const q = [x, 3, x * 1.25, -5, x * 0.9 + 1, -11 + Math.abs(x) * 0.5]; line(g, INK, 5.6, q); line(g, 0xc05a8c, 3.2, q); fill(g, el(q[4], q[5], 2.6), 0xf3a3cb); } }),
    bones,
  ];
  if (t.kind === 'moos') return [
    rock(9, 0x7f8794), rock(6, 0x969cab), shroom(0.8, 0xb98cff),
    decal(18, (g) => { for (let i = 0; i < 7; i++) line(g, [0x8fd08a, 0x3f7a58, 0xa8dc8c][i % 3], 1.8, [i - 3, 4, (i - 3) * 2.6, -7 - (3 - Math.abs(i - 3)) * 2.4]); }),
    decal(18, (g) => { for (let i = 0; i < 6; i++) { const a = (i / 6) * TAU; vol(g, el(Math.cos(a) * 4.5, Math.sin(a) * 4.5, 3.4), 0xff9ad0, 0, 0, 9, { line: 1, l: [0, 0], rough: 0 }); } vol(g, el(0, 0, 3), 0xffe14d, 0, 0, 3, { line: 0.8 }); }),
  ];
  return [shroom(1, 0x5fe8d8), shroom(0.75, 0xc58cff), rock(9, 0x7a6488), rock(6, 0x8c749a), bones];
}

// ---- Zusammensetzen ----

const cache = new Map<Theme, { floor: HTMLCanvasElement; rock: HTMLCanvasElement; decals: Decal[] }>();
export function themeArt(t: Theme) {
  let a = cache.get(t);
  if (!a) cache.set(t, (a = { floor: floorTile(t, t.floor % 997), rock: rockTile(t, t.wall % 991), decals: decals(t) }));
  return a;
}

export interface TerrainOpts {
  /** Felder ohne Schmuck: Start, Aufzug, Adern … */
  bare?: (x: number, y: number) => boolean;
  seed?: number;
  /** Anteil der Bodenfelder mit Schmuck. */
  density?: number;
  /** Zusätzliches auf dem Boden, unter den Felsen (Erzfelder). `box`: die Felder, die dieses Stück berührt. */
  ground?: (g: C, box: { x0: number; y0: number; x1: number; y1: number }) => void;
}

/** Pause zwischen zwei Stücken, die noch niemand sieht. */
const REST_MS = 450;
/** Am Anfang ist genug anderes zu tun. */
const FIRST_MS = 5000;

/** Bild der ganzen Karte aus Stücken. Das sichtbare Stück kommt sofort, der Rest in den Bildern danach. */
export class Terrain {
  private nextAt: number;
  private todo: { x: number; y: number }[] = [];
  private keys: string[] = [];
  private wall: Path2D;
  private shadeWall: HTMLCanvasElement;
  private things: { x: number; y: number; d: Decal; flip: boolean }[] = [];
  private static seq = 0;
  private readonly id = `gelaende${Terrain.seq++}`;

  constructor(private scene: Phaser.Scene, private grid: Grid, private theme: Theme, private o: TerrainOpts = {}) {
    const { w, h } = grid, x0 = grid.x0 ?? 0, y0 = grid.y0 ?? 0, art = themeArt(theme);
    this.nextAt = scene.game.loop.time + FIRST_MS;
    this.wall = contour(grid);
    this.wall.rect((x0 - 3) * T, (y0 - 3) * T, (w + 6) * T, (h + 6) * T);
    // Tiefe im Fels: je weiter vom Boden weg, desto dunkler
    const depth = new Uint8Array(w * h).fill(9);
    let ring: number[] = [];
    for (let i = 0; i < w * h; i++) if (!grid.solid(i % w, Math.floor(i / w))) { depth[i] = 0; ring.push(i); }
    for (let d = 1; d < 6; d++) {
      const out: number[] = [];
      for (const i of ring) for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
        const x = (i % w) + dx, y = Math.floor(i / w) + dy;
        if (x >= 0 && y >= 0 && x < w && y < h && depth[y * w + x] === 9) { depth[y * w + x] = d; out.push(y * w + x); }
      }
      ring = out;
    }
    const [sc, sg] = canvas(w, h), img = sg.createImageData(w, h), D = theme.deep;
    for (let i = 0; i < w * h; i++) img.data.set([D >> 16, (D >> 8) & 255, D & 255, [0, 20, 130, 205, 238, 250][depth[i]] ?? 255], i * 4);
    sg.putImageData(img, 0, 0);
    this.shadeWall = sc;
    const seed = o.seed ?? 1;
    for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
      if (grid.solid(x, y) || o.bare?.(x, y)) continue;
      const nearWall = grid.solid(x - 1, y) || grid.solid(x + 1, y) || grid.solid(x, y - 1);
      if (hash(x, y, seed) > (o.density ?? 0.05) * (nearWall ? 3.2 : 0.7)) continue;
      const d = art.decals[Math.floor(hash(x, y, seed + 1) * art.decals.length)];
      this.things.push({ x: (x + x0 + 0.3 + hash(x, y, 7) * 0.4) * T, y: (y + y0 + 0.4 + hash(x, y, 8) * 0.4) * T, d, flip: hash(x, y, 9) < 0.5 });
    }
    for (let y = 0; y < Math.ceil((h * T) / CHUNK); y++) for (let x = 0; x < Math.ceil((w * T) / CHUNK); x++) this.todo.push({ x: x * CHUNK + x0 * T, y: y * CHUNK + y0 * T });
    scene.events.once('shutdown', () => { for (const k of this.keys) scene.textures.remove(k); this.todo = []; });
  }

  /** Malt alles im Blick sofort, den Rest nach und nach: ein Stück kostet einige Millisekunden, jedes Bild eins würde ruckeln. */
  update(view: { x: number; y: number; right: number; bottom: number }, pad = 64) {
    if (!this.todo.length) return;
    const cx = (view.x + view.right) / 2 - CHUNK / 2, cy = (view.y + view.bottom) / 2 - CHUNK / 2;
    const near = (p: { x: number; y: number }) => p.x < view.right + pad && p.x + CHUNK > view.x - pad && p.y < view.bottom + pad && p.y + CHUNK > view.y - pad;
    this.todo.sort((a, b) => Math.hypot(b.x - cx, b.y - cy) - Math.hypot(a.x - cx, a.y - cy));
    const now = this.scene.game.loop.time;
    let extra = now >= this.nextAt ? 1 : 0;
    if (extra) this.nextAt = now + REST_MS;
    while (this.todo.length && (near(this.todo[this.todo.length - 1]) || extra-- > 0)) this.bake(this.todo.pop()!);
  }

  private bake({ x: ox, y: oy }: { x: number; y: number }) {
    const { grid, theme: t } = this, art = themeArt(t), x0 = (grid.x0 ?? 0) * T, y0 = (grid.y0 ?? 0) * T;
    // 1 Pixel Überlappung, sonst blitzen beim Zoomen Nähte auf
    const W = Math.min(CHUNK + 1, x0 + grid.w * T - ox), H = Math.min(CHUNK + 1, y0 + grid.h * T - oy);
    const key = `${this.id}-${ox}-${oy}`, tex = this.scene.textures.createCanvas(key, W, H)!, g = tex.getContext();
    this.keys.push(key);
    g.lineCap = g.lineJoin = 'round';
    g.translate(-ox, -oy);
    const paper = (c: HTMLCanvasElement) => g.createPattern(c, 'repeat')!;
    g.fillStyle = paper(art.floor);
    g.fillRect(ox, oy, W, H);
    // große weiche Flecken gegen das Kachelmuster
    for (let y = Math.floor(oy / 256) - 1; y <= (oy + H) / 256 + 1; y++) for (let x = Math.floor(ox / 256) - 1; x <= (ox + W) / 256 + 1; x++) {
      const cx = (x + hash(x, y, 3)) * 256, cy = (y + hash(x, y, 4)) * 256, r = 130 + hash(x, y, 5) * 150, f = g.createRadialGradient(cx, cy, 0, cx, cy, r);
      const c = hash(x, y, 6) < 0.5 ? dark(t.floor, 0.6) : light(t.patch, 0.12);
      f.addColorStop(0, css(c, t.kind === 'moos' ? 0.2 : 0.3));
      f.addColorStop(1, css(c, 0));
      g.fillStyle = f;
      g.fillRect(cx - r, cy - r, r * 2, r * 2);
    }
    const box = { x0: Math.max(grid.x0 ?? 0, Math.floor(ox / T) - 2), y0: Math.max(grid.y0 ?? 0, Math.floor(oy / T) - 2), x1: Math.min((grid.x0 ?? 0) + grid.w, Math.ceil((ox + W) / T) + 2), y1: Math.min((grid.y0 ?? 0) + grid.h, Math.ceil((oy + H) / T) + 2) };
    this.o.ground?.(g, box);
    // am Kartenrand steht immer Fels
    let rock = ox <= x0 || oy <= y0 || ox + CHUNK >= x0 + grid.w * T || oy + CHUNK >= y0 + grid.h * T;
    for (let y = box.y0; y < box.y1 && !rock; y++) for (let x = box.x0; x < box.x1 && !rock; x++) rock = grid.solid(x - (grid.x0 ?? 0), y - (grid.y0 ?? 0));
    // Schatten der Felsen auf dem Boden, nach unten versetzt
    if (rock) {
      g.save();
      g.translate(2, 7);
      for (const [w, a] of [[46, 0.09], [32, 0.11], [20, 0.14], [9, 0.2]]) { g.strokeStyle = css(0x07030c, a); g.lineWidth = w; g.stroke(this.wall); }
      g.restore();
    }
    for (const { x, y, d, flip } of this.things) {
      if (x < ox - 30 || x > ox + W + 30 || y < oy - 30 || y > oy + H + 30) continue;
      g.save();
      g.translate(x, y);
      if (flip) g.scale(-1, 1);
      g.drawImage(d.c, -d.r, -d.r);
      g.restore();
    }
    if (rock) this.rocks(g, art, x0, y0);
    tex.refresh();
    this.scene.add.image(ox, oy, key).setOrigin(0).setDepth(-1);
  }

  private rocks(g: C, art: ReturnType<typeof themeArt>, x0: number, y0: number) {
    const { grid, theme: t } = this, paper = (c: HTMLCanvasElement) => g.createPattern(c, 'repeat')!;
    // Vorderseite der Felsen
    g.fillStyle = paper(art.rock);
    g.fill(this.wall, 'evenodd');
    g.fillStyle = css(t.deep, 0.62);
    g.fill(this.wall, 'evenodd');
    g.strokeStyle = css(INK, 0.9);
    g.lineWidth = 2.5;
    g.stroke(this.wall);
    // Oberseite
    g.save();
    g.translate(0, -RISE);
    g.fillStyle = paper(art.rock);
    g.fill(this.wall, 'evenodd');
    g.save();
    g.clip(this.wall, 'evenodd');
    for (const [w, a] of [[30, 0.1], [15, 0.14], [6, 0.3]]) { g.strokeStyle = css(t.edge, a); g.lineWidth = w; g.stroke(this.wall); }
    g.imageSmoothingEnabled = true;
    g.imageSmoothingQuality = 'high';
    g.drawImage(this.shadeWall, x0, y0, grid.w * T, grid.h * T);
    g.restore();
    g.strokeStyle = css(INK, 0.85);
    g.lineWidth = 3.4;
    g.stroke(this.wall);
    g.strokeStyle = css(light(t.edge, 0.25), 0.75);
    g.lineWidth = 1.3;
    g.stroke(this.wall);
    g.restore();
  }
}

// ---- Lava ----

const lavaTiles: HTMLCanvasElement[] = [];
/** Kachelbare Lava: dunkle Schollen, dazwischen Glut. Zwei Fassungen, die ineinander überblenden. */
function lavaTile(v: number): HTMLCanvasElement {
  if (lavaTiles[v]) return lavaTiles[v];
  const S = 192, n = 6, cell = S / n, [c, g] = canvas(S, S), img = g.createImageData(S, S), warp = noise(S, 32, 60 + v), fine = noise(S, 8, 70 + v);
  const stops: [number, number][] = [[0, 0xfff0a0], [0.1, 0xffc23a], [0.26, 0xff7a1f], [0.5, 0xd93a10], [1, 0x8c1f10]];
  for (let y = 0; y < S; y++) for (let x = 0; x < S; x++) {
    const i = y * S + x, px = x + (warp[i] - 0.5) * 26, py = y + (warp[(i + 5000) % (S * S)] - 0.5) * 26;
    const cx = Math.floor(px / cell), cy = Math.floor(py / cell);
    let a = 1e9, b = 1e9;
    for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) {
      const kx = ((cx + dx) % n + n) % n, ky = ((cy + dy) % n + n) % n;
      const d = Math.hypot((cx + dx + 0.15 + hash(kx, ky, 80 + v) * 0.7) * cell - px, (cy + dy + 0.15 + hash(kx, ky, 90 + v) * 0.7) * cell - py);
      if (d < a) { b = a; a = d; } else if (d < b) b = d;
    }
    const k = Math.min(1, ((b - a) / cell) * 1.25 + (fine[i] - 0.5) * 0.12);
    let q = 1;
    while (q < stops.length - 1 && k > stops[q][0]) q++;
    const col = mix(stops[q - 1][1], stops[q][1], Math.max(0, Math.min(1, (k - stops[q - 1][0]) / (stops[q][0] - stops[q - 1][0]))));
    img.data.set([col >> 16, (col >> 8) & 255, col & 255, 255], i * 4);
  }
  g.putImageData(img, 0, 0);
  return (lavaTiles[v] = c);
}

/** Malt einen Lavasee (Felder relativ zur linken oberen Ecke) als Uferbild und zweite Glut darüber. */
export function paintLake(tm: Phaser.Textures.TextureManager, key: string, w: number, h: number, has: (x: number, y: number) => boolean): [string, string] {
  const shape = contour({ w, h, solid: has }, 3, true), keys: [string, string] = [`${key}-a`, `${key}-b`];
  keys.forEach((k, v) => {
    if (tm.exists(k)) tm.remove(k);
    const t = tm.createCanvas(k, w * T, h * T)!, g = t.getContext();
    g.lineCap = g.lineJoin = 'round';
    if (!v) {
      for (const [lw, a] of [[60, 0.05], [44, 0.07], [28, 0.1]]) { g.strokeStyle = css(0xff6a1f, a); g.lineWidth = lw; g.stroke(shape); }
      g.strokeStyle = css(INK); g.lineWidth = 17; g.stroke(shape);
      g.strokeStyle = css(0x4a2f30); g.lineWidth = 13; g.stroke(shape);
      g.strokeStyle = css(0x7a5048, 0.8); g.lineWidth = 3; g.save(); g.translate(-1, -3); g.stroke(shape); g.restore();
    }
    g.save();
    g.clip(shape);
    g.fillStyle = g.createPattern(lavaTile(v), 'repeat')!;
    g.fillRect(0, 0, w * T, h * T);
    // unter dem Ufer ist es dunkler
    g.translate(0, 2);
    for (const [lw, a] of [[22, 0.16], [11, 0.3], [5, 0.5]]) { g.strokeStyle = css(0x3a0c08, a); g.lineWidth = lw; g.stroke(shape); }
    g.restore();
    t.refresh();
  });
  return keys;
}
