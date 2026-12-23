import type { Look } from '../logic/achievements';
import type { PerkId } from '../logic/perks';
import { makeRng } from '../logic/rng';
import type { IslandDef } from '../logic/islands';
import type { BuildId, Item, ObjectKind, ToolId } from '../logic/balance';

export type Ctx = CanvasRenderingContext2D;
export interface Sprite { image: HTMLCanvasElement; w: number; h: number; ax: number; ay: number; /** Schwarzer Umriss für den Schlagschatten. */ cast?: HTMLCanvasElement }

/** Ein Feld ist in den Zeichnungen 32 Einheiten groß. */
export const U = 32;
const SCALE = 4;
const cache = new Map<string, Sprite>();
/** Bodenschatten der gerade gezeichneten Figur. Sie kommen erst nach Kontur und Licht darunter. */
let shadows: [number, number, number, number][] = [];

function layer(w: number, h: number, scale = 1): [HTMLCanvasElement, Ctx] {
  const image = document.createElement('canvas');
  image.width = Math.ceil(w * scale);
  image.height = Math.ceil(h * scale);
  return [image, image.getContext('2d')!];
}

/** Zeichnet einmal und merkt sich das Bild. Alle bekommen dieselbe dunkle Kontur und dasselbe Licht von links oben. */
export function sprite(key: string, w: number, h: number, ax: number, ay: number, draw: (c: Ctx) => void, casts = false): Sprite {
  let s = cache.get(key);
  if (!s) {
    const [body, c] = layer(w, h, SCALE);
    c.scale(SCALE, SCALE);
    c.translate(ax, ay);
    c.lineJoin = c.lineCap = 'round';
    shadows = [];
    draw(c);
    c.setTransform(1, 0, 0, 1, 0, 0);
    c.globalCompositeOperation = 'source-atop';
    const light = c.createLinearGradient(body.width * 0.22, body.height * 0.1, body.width * 0.8, body.height * 0.95);
    light.addColorStop(0, 'rgba(255,246,206,.24)');
    light.addColorStop(0.45, 'rgba(255,240,200,0)');
    light.addColorStop(1, 'rgba(22,24,62,.3)');
    c.fillStyle = light;
    c.fillRect(0, 0, body.width, body.height);

    const [edge, e] = layer(body.width, body.height);
    for (let i = 0; i < 12; i++) { const a = (i / 12) * 6.283; e.drawImage(body, Math.cos(a) * SCALE * 0.75, Math.sin(a) * SCALE * 0.75); }
    e.globalCompositeOperation = 'source-in';
    e.fillStyle = '#1d2630';
    e.fillRect(0, 0, edge.width, edge.height);

    const [image, o] = layer(w, h, SCALE);
    o.save();
    o.scale(SCALE, SCALE);
    o.translate(ax, ay);
    for (const [x, y, rx, ry] of shadows) {
      const g = o.createRadialGradient(0, 0, 0, 0, 0, 1);
      g.addColorStop(0, 'rgba(14,26,40,.46)'); g.addColorStop(0.55, 'rgba(14,26,40,.3)'); g.addColorStop(1, 'rgba(14,26,40,0)');
      o.save(); o.translate(x, y); o.scale(rx * 1.15, ry * 1.2); o.fillStyle = g; o.beginPath(); o.arc(0, 0, 1, 0, 7); o.fill(); o.restore();
    }
    o.restore();
    o.globalAlpha = 0.72;
    o.drawImage(edge, 0, 0);
    o.globalAlpha = 1;
    o.drawImage(body, 0, 0);
    s = { image, w, h, ax, ay };
    if (casts) {
      const [cast, k] = layer(w, h);
      k.drawImage(edge, 0, 0, w, h);
      s.cast = cast;
    }
    cache.set(key, s);
  }
  return s;
}

/** Kleiner fester Zufall, damit jede Zeichnung bei jedem Start gleich aussieht. */
const dice = (seed: number) => makeRng(seed * 7919 + 13);

/**
 * Laub aus vielen kleinen Blättern: unten dunkel, oben links hell.
 * tones geht von dunkel nach hell.
 */
function foliage(c: Ctx, x: number, y: number, rx: number, ry: number, tones: string[], count: number, seed: number, size = 3.2) {
  const rng = dice(seed), leaves: { x: number; y: number; t: number; a: number; s: number }[] = [];
  for (let i = 0; i < count; i++) {
    const a = rng() * 6.283, r = Math.sqrt(rng()), px = Math.cos(a) * r, py = Math.sin(a) * r;
    leaves.push({ x: x + px * rx, y: y + py * ry, t: 0.46 - px * 0.24 - py * 0.4 + (rng() - 0.5) * 0.34, a: a + (rng() - 0.5) * 1.6, s: size * (0.7 + rng() * 0.6) });
  }
  leaves.sort((p, q) => p.t - q.t);
  for (const l of leaves) oval(c, l.x, l.y, l.s, l.s * 0.56, tones[Math.max(0, Math.min(tones.length - 1, Math.floor(l.t * tones.length)))], l.a);
}

export function poly(c: Ctx, points: number[], fill: string) {
  c.beginPath();
  for (let i = 0; i < points.length; i += 2) c.lineTo(points[i], points[i + 1]);
  c.closePath();
  c.fillStyle = fill;
  c.fill();
}
export function oval(c: Ctx, x: number, y: number, rx: number, ry: number, fill: string, turn = 0) {
  c.beginPath();
  c.ellipse(x, y, rx, ry, turn, 0, 7);
  c.fillStyle = fill;
  c.fill();
}
export function line(c: Ctx, points: number[], color: string, width: number) {
  c.beginPath();
  for (let i = 0; i < points.length; i += 2) c.lineTo(points[i], points[i + 1]);
  c.strokeStyle = color;
  c.lineWidth = width;
  c.stroke();
}
export const shadow = (_c: Ctx, x: number, y: number, rx: number, ry: number) => { shadows.push([x, y, rx, ry]); };

/** Rinde: Grundform, helle linke Kante und ein paar Risse. */
function trunk(c: Ctx, p: number[], base: string, light: string, dark: string, seed: number) {
  poly(c, p, base);
  c.save();
  c.beginPath();
  for (let i = 0; i < p.length; i += 2) c.lineTo(p[i], p[i + 1]);
  c.clip();
  const xs = p.filter((_, i) => i % 2 === 0), ys = p.filter((_, i) => i % 2), x0 = Math.min(...xs), x1 = Math.max(...xs), y0 = Math.min(...ys), y1 = Math.max(...ys), rng = dice(seed);
  for (let i = 0; i < (x1 - x0) * 1.6; i++) {
    const x = x0 + rng() * (x1 - x0), y = y0 + rng() * (y1 - y0), l = 4 + rng() * 9;
    line(c, [x, y, x + (rng() - 0.5) * 1.6, y + l], (x - x0) / (x1 - x0) < 0.42 ? light : dark, 0.7 + rng() * 0.7);
  }
  c.restore();
}

function palm(c: Ctx, v: number) {
  const lean = [-7, 5, 10][v];
  shadow(c, 4, 1, 15, 6);
  for (let i = 0; i < 12; i++) {
    const t = i / 12, x = lean * t * t, y = 2 - t * 47, w = 4.6 - t * 1.7;
    poly(c, [x - w, y, x + w, y, x + w + 0.9 + lean * 0.04, y - 4.6, x - w - 0.9 + lean * 0.04, y - 4.6], i % 2 ? '#b07c48' : '#9a6a3c');
    poly(c, [x - w, y, x - w + 1.8, y, x - w + 1.2, y - 4.4, x - w - 0.9, y - 4.6], '#d2a068');
    line(c, [x - w - 0.4, y - 4.3, x + w + 0.6, y - 4.3], '#6b4526', 0.8);
  }
  // Ein Wedel steigt erst in Richtung a und hängt dann nach unten durch, mit einzelnen Fiedern.
  const leaf = (a: number, len: number, tone: string, tip: string, mid: string) => {
    const at = (t: number) => [lean + Math.cos(a) * len * t, -47 + Math.sin(a) * len * 0.72 * t - 5 * Math.sin(t * 2.6) + 15 * t * t];
    for (let i = 1; i <= 15; i++) {
      const t = i / 15, [x, y] = at(t), [x2, y2] = at(t + 0.03), d = Math.atan2(y2 - y, x2 - x), l = 3 + 9 * Math.sin(Math.min(1, t * 1.25) * 2.6) * (1 - t * 0.35);
      for (const s of [-1, 1]) {
        const ex = x + Math.cos(d + s * 0.85) * l, ey = y + Math.sin(d + s * 0.85) * l + 2.2, nx = Math.cos(d) * 1.5, ny = Math.sin(d) * 1.5;
        poly(c, [x - nx, y - ny, (x + ex) / 2 + nx * 0.6, (y + ey) / 2 - 0.7, ex, ey, x + nx, y + ny], Math.sin(d + s * 0.85) < 0.25 ? tip : tone);
      }
    }
    line(c, [0, 0.3, 0.6, 1].flatMap(at), mid, 1.1);
  };
  for (const a of [-1.2, -2.1, -1.65]) leaf(a, 21, '#1f5a3a', '#27693f', '#173f2c');
  for (const a of [2.55, 0.6, 1.62]) leaf(a, 23, '#23653c', '#2f7a42', '#173f2c');
  for (const a of [3.3, -0.16]) leaf(a, 27, '#2f8045', '#4ca24c', '#1f5a34');
  for (const a of [3.85, -0.7]) leaf(a, 25, '#4a9a47', '#7cc056', '#2f743b');
  leaf(-2.4, 17, '#62ad4d', '#a0d563', '#3b8240');
  for (const [x, y] of [[-3.4, -43], [3.2, -42], [0, -40.6]]) { oval(c, lean + x, y, 3.2, 3.2, '#6b4020'); oval(c, lean + x - 1, y - 1.1, 1.1, 1, '#b98050'); }
}

function tree(c: Ctx, v: number) {
  shadow(c, 3, 1, 18, 7);
  trunk(c, [-6.5, 3.5, -4, -2, -3.4, -22, 4, -22, 5, -2, 8.5, 3.5, 3, 2.2, 0.5, 4, -2, 2.2], '#77502f', '#a5764a', '#4b301d', v + 1);
  const w = [0, 2, -2][v], tones = [['#1c4d36', '#26633d', '#357d44', '#4f9a4a', '#79b850', '#a8d264'], ['#23523a', '#2f6b3c', '#448542', '#66a048', '#93bb50', '#c2d668'], ['#174a3c', '#1f6146', '#2e7a4c', '#46964f', '#6bb158', '#9acb68']][v];
  for (const [x, y, rx, ry] of [[w, -28, 20, 13], [w - 9, -31, 12, 11], [w + 9, -32, 12, 11], [w - 1, -40, 16, 13]]) oval(c, x, y, rx, ry, tones[0]);
  foliage(c, w + 1, -26, 19, 11, tones.slice(0, 4), 120, v + 11);
  foliage(c, w - 9, -32, 12, 10, tones.slice(0, 5), 90, v + 12);
  foliage(c, w + 9, -34, 12, 10, tones.slice(0, 5), 90, v + 13);
  foliage(c, w - 2, -42, 15, 12, tones, 150, v + 14);
}

/** Baumsorten. Sie wachsen in Gruppen, siehe treeKind. Holz geben alle gleich viel. */
export type TreeKind = 'oak' | 'birch' | 'pine' | 'blossom' | 'mango' | 'flame' | 'ember' | 'dragon' | 'coral' | 'willow';
function birch(c: Ctx, v: number) {
  shadow(c, 3, 1, 14, 5.5);
  const lean = [2, -2, 0][v];
  poly(c, [-4.4, 3, -2.6, -6, lean - 2.2, -44, lean + 2, -44, 3, -6, 5, 3], '#e9e6da'); poly(c, [1, 3, 0.8, -6, lean + 0.6, -44, lean + 2, -44, 3, -6, 5, 3], '#bdb9ad');
  for (const [x, y, l] of [[-2.6, -4, 3], [0, -10, 3.4], [-2, -15, 2.6], [0.6, -21, 2.6], [-1.6, -27, 2.4], [-3, 1, 3]]) line(c, [x + lean * (-y / 60), y, x + l + lean * (-y / 60), y - 0.4], '#3d3b3a', 1.3);
  const tones = ['#3f6a2c', '#5a8a35', '#7aa83e', '#a0c450', '#c8dc6e', '#e6ec98'];
  for (const [x, y, rx, ry] of [[lean, -36, 13, 14], [lean - 5, -46, 10, 11], [lean + 5, -50, 9, 11]]) oval(c, x, y, rx, ry, tones[0]);
  foliage(c, lean, -33, 14, 12, tones.slice(0, 4), 95, v + 41, 2.5); foliage(c, lean - 6, -45, 10, 10, tones.slice(0, 5), 80, v + 42, 2.5);
  foliage(c, lean + 5, -48, 9, 11, tones.slice(1), 80, v + 43, 2.5); foliage(c, lean - 1, -57, 8, 8, tones.slice(1), 70, v + 44, 2.5);
  for (const [x, l] of [[-10, 8], [9, 9], [-3, 6]]) for (let i = 0; i < l; i += 2.4) oval(c, lean + x + Math.sin(i) * 0.6, -24 + i, 1.7, 1.1, tones[2 + (i > 4 ? 1 : 0)], 0.6);
}
function pine(c: Ctx, v: number) {
  shadow(c, 3, 1, 16, 6);
  trunk(c, [-5, 3, -3, -12, 3.4, -12, 5.6, 3], '#6a4430', '#96674a', '#40281c', v + 51);
  const tones = [['#123c3a', '#1b5148', '#276a54', '#3c8560', '#64a672'], ['#18423a', '#235a46', '#33734f', '#4e8f58', '#7db06a'], ['#0f3a40', '#174f52', '#226760', '#37836c', '#5ea57e']][v];
  // Fünf Stockwerke aus hängenden Zweigen, unten zuerst.
  for (let i = 0; i < 5; i++) {
    const y = -10 - i * 11.4, wide = 20 - i * 3.5, high = 16 - i * 0.8;
    poly(c, [-wide, y, 0, y - high - 5, wide, y, wide * 0.55, y + 2.4, 0, y + 3.4, -wide * 0.55, y + 2.4], tones[0]);
    for (let n = 0; n < 26 - i * 3; n++) {
      const t = (n + 0.5) / (26 - i * 3), x = (t * 2 - 1) * wide, top = y - high * (1 - Math.abs(t * 2 - 1)) * 0.9, dir = (t * 2 - 1) * 0.5;
      for (let q = 0; q < 3; q++) { const f = q / 3, py = top + (y + 1 - top) * f; line(c, [x * (0.35 + f * 0.65), py, x * (0.35 + f * 0.65) + dir * 4, py + 5.4], tones[Math.max(1, Math.min(4, Math.round(3.6 - t * 2.4 - f * 0.9 + (n % 3) * 0.5)))], 1.7); }
    }
  }
  line(c, [0, -72, 0, -66], tones[3], 2);
  if (v !== 1) for (const [x, y] of [[-11, -8], [8, -18], [-5, -31]]) { oval(c, x, y, 1.9, 3, '#7a4c2c'); oval(c, x - 0.5, y - 0.8, 0.8, 1.3, '#b07c48'); }
}
/** Rundes Laub auf breitem Stamm, für alles, was blüht oder Früchte trägt. */
function bloomTree(c: Ctx, v: number, tones: string[], dots: [string, string], count: number, size: number) {
  shadow(c, 3, 1, 19, 7);
  trunk(c, [-6, 3.5, -3.6, -4, -4.4, -18, -12, -30, -9, -32, -1, -23, 7, -33, 10, -31, 4, -17, 4.6, -4, 8, 3.5, 1, 2.4], '#5e3d33', '#8f6350', '#38231f', v + 61);
  for (const [x, y, rx, ry] of [[-10, -33, 14, 11], [10, -34, 14, 11], [0, -44, 17, 12]]) oval(c, x, y, rx, ry, tones[0]);
  foliage(c, -11, -32, 13, 10, tones.slice(0, 5), 110, v + 62, 3); foliage(c, 11, -33, 13, 10, tones.slice(0, 4), 110, v + 63, 3); foliage(c, -1, -45, 17, 12, tones, 170, v + 64, 3);
  const rng = dice(v + 65);
  for (let i = 0; i < count; i++) { const a = rng() * 6.283, r = Math.sqrt(rng()), x = Math.cos(a) * r * 21, y = -38 + Math.sin(a) * r * 15; oval(c, x, y, size, size * 1.05, dots[0]); oval(c, x - size * 0.3, y - size * 0.35, size * 0.4, size * 0.36, dots[1]); }
}
/** Glutbaum: verkohlter Stamm, die Blätter glimmen noch. */
function emberTree(c: Ctx, v: number) {
  shadow(c, 4, 1, 17, 6);
  poly(c, [-6, 3, -3.6, -8, -4.4, -22, -14, -34, -11, -36, -1, -27, 5, -38, 8, -36, 4, -21, 4, -8, 7, 3], '#352a30'); poly(c, [-6, 3, -3.6, -8, -4.4, -22, -2, -23, -1.4, -8, -2, 3], '#54454a');
  line(c, [1, 1, -0.6, -8, 1.6, -16, 0, -24], '#ff8a3c', 1.5); line(c, [1.6, -16, 4, -24], '#ffc75a', 1);
  const tones = ['#4a1f22', '#7a2a22', '#b23c22', '#e0602a', '#ff9440', '#ffd27a'];
  for (const [x, y, rx, ry] of [[-11, -38, 12, 9], [9, -41, 13, 10], [-1, -50, 13, 9]]) oval(c, x, y, rx, ry, tones[0]);
  foliage(c, -12, -38, 12, 9, tones.slice(0, 5), 75, v + 81, 2.9); foliage(c, 10, -41, 12, 9, tones.slice(0, 5), 80, v + 82, 2.9); foliage(c, -1, -51, 13, 9, tones, 95, v + 83, 2.9);
}
/** Drachenbaum: viele Äste, darüber ein flacher Schirm. */
function dragonTree(c: Ctx, v: number) {
  shadow(c, 3, 1, 20, 7);
  trunk(c, [-6.4, 3, -4, -6, -3.6, -20, 3.6, -20, 4.4, -6, 7.4, 3, 1, 4], '#7a6257', '#a88d7c', '#4d3a35', v + 91);
  for (const [x, y] of [[-20, -44], [-11, -47], [-3, -49], [6, -48], [14, -46], [21, -43]]) { c.beginPath(); c.moveTo(x * 0.1, -18); c.quadraticCurveTo(x * 0.5, -26, x, y); c.strokeStyle = '#6a544b'; c.lineWidth = 3; c.stroke(); c.strokeStyle = '#a88d7c'; c.lineWidth = 0.9; c.stroke(); }
  const tones = ['#23382e', '#2f4c38', '#446643', '#61834c', '#8ba258', '#b9c474'];
  oval(c, 0, -49, 27, 9, tones[0]); oval(c, -2, -54, 20, 8, tones[0]);
  const rng = dice(v + 95);
  // Spitze Blattbüschel statt runder Blätter.
  for (let i = 0; i < 150; i++) { const a = rng() * 6.283, r = Math.sqrt(rng()), x = Math.cos(a) * r * 26, y = -52 + Math.sin(a) * r * 9 - (1 - Math.abs(x) / 27) * 5, t = Math.max(0, Math.min(5, Math.round(2.6 - x * 0.05 - Math.sin(a) * r * 2 + rng()))), d = -1.57 + x * 0.05 + (rng() - 0.5); line(c, [x, y, x + Math.cos(d) * 6, y + Math.sin(d) * 5], tones[t], 1.7); }
  for (const [x, y] of [[-15, -50], [4, -55], [15, -51]]) oval(c, x, y, 1.9, 1.9, '#e4573d');
}
/** Leuchtkoralle an Land: verzweigt sich immer feiner, die Spitzen leuchten. */
function coralTree(c: Ctx, v: number) {
  shadow(c, 3, 1, 17, 6);
  const tones = GLOW_CAPS[v], rng = dice(v * 13 + 101), tips: [number, number, number][] = [], limbs: [number[], number][] = [];
  const grow = (x: number, y: number, a: number, len: number, wide: number) => {
    const bend = a + (rng() - 0.5) * 0.3, mx = x + Math.cos(bend) * len * 0.55, my = y + Math.sin(bend) * len * 0.55, ex = mx + Math.cos(a) * len * 0.5, ey = my + Math.sin(a) * len * 0.5;
    limbs.push([[x, y, mx, my, ex, ey], wide]);
    if (wide < 2.4) { tips.push([ex, ey, wide]); return; }
    for (const s of [-1, 1]) grow(ex, ey, Math.max(-2.95, Math.min(-0.2, a + s * (0.36 + rng() * 0.28))), len * (0.7 + rng() * 0.12), wide * 0.68);
  };
  for (const [x, a, len] of [[-4, -2.15, 13], [4, -1.0, 13], [0, -1.57, 17]]) grow(x, 3, a, len, 6.4);
  // Erst die dunkle Seite, dann Farbe und Lichtkante, damit die Äste ineinander übergehen.
  for (const [pts, wide] of limbs) line(c, pts.map((q, i) => (i % 2 ? q + 0.9 : q + 0.9)), tones[0], wide);
  for (const [pts, wide] of limbs) line(c, pts, tones[1], wide * 0.78);
  for (const [pts, wide] of limbs) line(c, pts.map((q) => q - wide * 0.14), tones[2], wide * 0.26);
  for (const [x, y, wide] of tips) { oval(c, x, y, wide * 0.95, wide, tones[2]); oval(c, x - 0.3, y - 0.4, wide * 0.55, wide * 0.55, tones[3]); }
}
/** Laternenweide: dunkler Stamm, lange Leuchtfäden mit kleinen Laternen daran. */
function lanternWillow(c: Ctx, v: number) {
  shadow(c, 3, 1, 20, 7);
  const tones = GLOW_CAPS[v], rng = dice(v + 121);
  trunk(c, [-6, 3.5, -3.6, -5, -4.6, -20, -14, -38, -10, -40, 0, -26, 9, -41, 13, -38, 4, -19, 4.4, -5, 8, 3.5, 1, 2.4], '#443a6b', '#6d62a0', '#28224a', v + 71);
  for (const [x, y, rx, ry] of [[-11, -42, 14, 9], [11, -43, 14, 9], [0, -50, 17, 10]]) oval(c, x, y, rx, ry, '#1b2c55');
  const strand = (x: number, y: number, len: number, col: string, wide: number, lamp: boolean) => {
    const out = x * 0.2;
    c.beginPath(); c.moveTo(x * 0.6, y - 5); c.quadraticCurveTo(x + out, y - 3, x + out, y + len); c.strokeStyle = col; c.lineWidth = wide; c.stroke();
    if (lamp) { oval(c, x + out, y + len, 1.9, 2.5, tones[2]); oval(c, x + out, y + len + 0.3, 1.1, 1.5, tones[3]); }
  };
  for (let i = 0; i < 24; i++) { const t = (i + rng() * 0.6) / 24, x = (t * 2 - 1) * 20; strand(x, -46 + Math.abs(x) * 0.2, 16 + rng() * 13, tones[0], 1.8, false); }
  foliage(c, 0, -49, 19, 9, [...tones.slice(0, 1), '#1d3f6d', tones[0], tones[1], tones[1], tones[2]], 130, v + 72, 2.7);
  for (let i = 0; i < 17; i++) { const t = (i + rng() * 0.6) / 17, x = (t * 2 - 1) * 21; strand(x, -44 + Math.abs(x) * 0.2, 9 + rng() * 16, i % 2 ? tones[1] : tones[2], 1.2, i % 2 === 0); }
}
/** Welche Sorte steht hier? Sanfte Wellen über die Karte ergeben Haine, dazwischen mischt es sich. */
export function treeKind(land: IslandDef['look'], tx: number, ty: number, h: number, look: number): TreeKind {
  const a = Math.sin(tx * 0.23 + ty * 0.11) + Math.sin(ty * 0.19 - tx * 0.07) + (look - 0.5) * 1.1;
  // Der Drachenbaum hält sich unten am Ufer, oben glimmt und verkohlt alles.
  if (land === 'volcano') return h < 4.2 && a < 0.45 ? 'dragon' : a > 0.7 || (h > 4.2 && a < -1) ? 'ember' : 'oak';
  // Korallen wachsen unten, Weiden in Hainen, sonst stehen Pilze.
  if (land === 'glow') return h < 3.6 && a < -0.25 ? 'coral' : a > 0.75 ? 'willow' : 'oak';
  if (land === 'jungle') return a > 1.15 ? 'flame' : a < -0.95 ? 'mango' : 'oak';
  if (h > 5.6 || (h > 4.6 && look > 0.6)) return look > 0.22 ? 'pine' : 'birch';
  return a > 0.85 ? 'birch' : a < -1.05 ? 'blossom' : 'oak';
}

function giant(c: Ctx, v: number) {
  shadow(c, 5, 3, 32, 11);
  for (const [x, y] of [[-25, 6], [-13, 10], [14, 10], [26, 5]]) trunk(c, [x * 0.15, -26, x * 0.5, -6, x, y, x * 0.72, y + 1.6, x * 0.1, 3], '#5b3e2e', '#8a6248', '#38241b', Math.abs(x));
  trunk(c, [-10, 7, -8, -10, -7, -62, 8, -62, 9, -10, 12, 7, 1, 9], '#6f4b36', '#a07353', '#412a20', v + 31);
  oval(c, -2, -30, 2.6, 4, '#38241b'); oval(c, -2.4, -30, 1.4, 2.6, '#1f1512');
  // Schlingpflanze um den Stamm.
  c.beginPath(); c.moveTo(-9, 2); c.bezierCurveTo(14, -10, -16, -24, 8, -36); c.bezierCurveTo(12, -44, -8, -50, -4, -60); c.strokeStyle = '#3f8a4a'; c.lineWidth = 1.8; c.stroke();
  const tones = ['#0f3b36', '#17524a', '#1f6a4d', '#2f8552', '#4fa257', '#7dbd5c'];
  for (const [x, y, rx, ry] of [[0, -66, 39, 17], [-22, -70, 18, 14], [22, -71, 18, 14], [-3, -80, 30, 16]]) oval(c, x, y, rx, ry, tones[0]);
  foliage(c, 0, -64, 40, 15, tones.slice(0, 4), 260, v + 21, 3.8);
  foliage(c, -21, -73, 18, 13, tones.slice(0, 5), 130, v + 22, 3.8);
  foliage(c, 21, -74, 18, 13, tones.slice(0, 5), 130, v + 23, 3.8);
  foliage(c, -4, -84, 27, 14, tones, 230, v + 24, 3.8);
  for (const [x, y, l] of [[-29, -56, 24], [-18, -51, 15], [21, -53, 28], [32, -58, 16]]) {
    c.beginPath(); c.moveTo(x, y); c.quadraticCurveTo(x + 3, y + l * 0.5, x - 1, y + l);
    c.strokeStyle = '#2f8152'; c.lineWidth = 1.6; c.stroke();
    for (let i = 1; i < 4; i++) oval(c, x + 1.6, y + (l * i) / 4, 1.9, 1, '#5cab58', i % 2 ? 0.6 : -0.6);
    const petal = v % 2 ? '#f07fa0' : '#f2b64a';
    for (let i = 0; i < 5; i++) oval(c, x - 1 + Math.cos(i * 1.257) * 1.7, y + l + Math.sin(i * 1.257) * 1.7, 1.5, 1.5, petal);
    oval(c, x - 1, y + l, 1, 1, '#fff3c9');
  }
}

function thicket(c: Ctx, v: number) {
  shadow(c, 1, 5, 18, 6);
  const frond = (a: number, len: number, dark: string, light: string, rib: string) => {
    c.save(); c.translate(0, 3); c.rotate(a);
    for (const [s, col] of [[-1, light], [1, dark]] as const) {
      c.beginPath(); c.moveTo(0, 0); c.quadraticCurveTo(s * 7.5, -len * 0.5, 0, -len); c.closePath();
      c.fillStyle = col; c.fill();
    }
    for (let i = 1; i < 6; i++) for (const s of [-1, 1]) line(c, [0, -len * (0.12 + i * 0.13), s * 3.1 * (1 - i * 0.11), -len * (0.22 + i * 0.13)], rib, 0.55);
    line(c, [0, -1, 0, -len * 0.92], rib, 0.9);
    c.restore();
  };
  for (const a of [-1.4, 1.38, -0.5, 0.55]) frond(a, 25, '#124439', '#1c5a48', '#0c332c');
  for (const a of [-1, 0.95, 0.05]) frond(a, 26 + v * 2, '#1d6647', '#2f8455', '#124a38');
  for (const a of [-0.62, 0.36]) frond(a, 21, '#469a4e', '#7cc05c', '#2b7a4a');
  if (v === 1) for (const [x, y] of [[-6, -13], [8, -9]]) {
    for (let i = 0; i < 6; i++) oval(c, x + Math.cos(i * 1.047) * 2.8, y + Math.sin(i * 1.047) * 2.4, 2.2, 1.7, i % 2 ? '#f07fa0' : '#ff9db8', i * 1.047);
    oval(c, x, y, 1.5, 1.4, '#ffe58a');
  }
}

/** Verkohlter Baum auf der Vulkaninsel, manche mit glimmenden Rissen. */
/** Hutfarben der Leuchtpilze von dunkel nach hell, zuletzt das Licht der Lamellen. */
const GLOW_CAPS = [['#12625f', '#1f9a8e', '#55d8bf', '#c9fff0'], ['#4a2a86', '#7a4ac4', '#b487f2', '#f0dcff'], ['#1f3f8f', '#3569cf', '#74a9f7', '#d8ecff']];
/** Lichtschein dazu, in der Reihenfolge der Hutfarben. Der letzte gehört zum Springpilz. */
export const GLOW_LIGHT = ['80,240,215', '190,120,255', '95,165,255', '255,150,90'];
/** Ein Pilz mit Fuß bei (x, y), Höhe h und Hutradius r. */
function mushroom(c: Ctx, x: number, y: number, h: number, r: number, tones: string[], v: number, bend = 0) {
  const s = r * 0.24, top = y - h;
  c.beginPath(); c.moveTo(x - s * 1.5, y); c.quadraticCurveTo(x - s * 0.7 + bend, y - h * 0.5, x - s + bend * 0.4, top);
  c.lineTo(x + s + bend * 0.4, top); c.quadraticCurveTo(x + s * 0.7 + bend, y - h * 0.5, x + s * 1.5, y); c.closePath();
  c.fillStyle = '#d9cfe6'; c.fill();
  c.beginPath(); c.moveTo(x + s * 0.2, y); c.quadraticCurveTo(x + s * 0.4 + bend, y - h * 0.5, x + s * 0.3 + bend * 0.4, top); c.lineTo(x + s + bend * 0.4, top); c.quadraticCurveTo(x + s * 0.7 + bend, y - h * 0.5, x + s * 1.5, y); c.closePath();
  c.fillStyle = '#a394bd'; c.fill();
  const cx = x + bend * 0.4;
  // Lamellen leuchten von unten.
  oval(c, cx, top, r * 0.98, r * 0.32, tones[3]);
  for (let i = -3; i <= 3; i++) line(c, [cx + i * r * 0.08, top - r * 0.1, cx + i * r * 0.27, top + r * (0.28 - Math.abs(i) * 0.05)], tones[2], Math.max(0.5, r * 0.035));
  const dome = (k: number, dx: number, dy: number) => { c.beginPath(); c.moveTo(cx - r * k + dx, top + dy); c.bezierCurveTo(cx - r * k + dx, top - r * 1.15 * k + dy, cx + r * k + dx, top - r * 1.15 * k + dy, cx + r * k + dx, top + dy); c.quadraticCurveTo(cx + dx, top + r * 0.16 * k + dy, cx - r * k + dx, top + dy); };
  dome(1.04, 0, 0); c.fillStyle = tones[0]; c.fill();
  c.save(); dome(1.04, 0, 0); c.clip();
  oval(c, cx - r * 0.12, top - r * 0.5, r * 0.98, r * 0.52, tones[1]);
  oval(c, cx - r * 0.26, top - r * 0.64, r * 0.62, r * 0.3, tones[2]);
  // Punkte leuchten in der Farbe der Lamellen.
  const rng = dice(v * 7 + Math.round(r) + 3);
  for (let i = 0; i < 7; i++) { const a = rng() * 6.283, d = 0.2 + rng() * 0.65, k = r * (0.06 + rng() * 0.07); oval(c, cx + Math.cos(a) * r * d, top - r * 0.42 + Math.sin(a) * r * 0.3 * d, k * 1.2, k, tones[3]); }
  c.restore();
}
function glowTree(c: Ctx, v: number, small: boolean) {
  shadow(c, 3, 1, small ? 13 : 18, small ? 5 : 7);
  if (small) {
    mushroom(c, 7, 2, 20, 8, GLOW_CAPS[(v + 1) % 3], v + 2, 2);
    mushroom(c, -2, 2, 38, 14, GLOW_CAPS[v], v, -5 + v * 4);
    mushroom(c, -9, 4, 9, 5, GLOW_CAPS[v], v + 1);
  } else {
    mushroom(c, 12, 3, 17, 9, GLOW_CAPS[v], v + 1, 2);
    mushroom(c, 0, 3, 34, 22, GLOW_CAPS[v], v + 2, [2, -3, 0][v]);
    mushroom(c, -12, 5, 11, 7, GLOW_CAPS[(v + 2) % 3], v + 3);
  }
}
function glowGiant(c: Ctx, v: number) {
  shadow(c, 5, 3, 30, 10);
  // Kleine Etagen am Stamm, oben ein sehr breiter Hut.
  mushroom(c, 20, 6, 20, 11, GLOW_CAPS[(v + 1) % 3], v + 4, 3);
  mushroom(c, 0, 6, 66, 39, GLOW_CAPS[v], v + 5, v * 3 - 3);
  for (const [x, y, r] of [[-9, -18, 8], [9, -32, 7], [-8, -44, 6]]) { oval(c, x, y + 1.4, r, r * 0.42, GLOW_CAPS[v][3]); oval(c, x, y, r, r * 0.4, GLOW_CAPS[v][1]); oval(c, x - 1.4, y - 0.8, r * 0.6, r * 0.2, GLOW_CAPS[v][2]); }
  for (const [x, l] of [[-28, 13], [-15, 20], [17, 17], [29, 11]]) { line(c, [x, -56, x, -56 + l], GLOW_CAPS[v][2], 0.9); oval(c, x, -56 + l, 1.8, 2.2, GLOW_CAPS[v][3]); }
  mushroom(c, -20, 8, 13, 8, GLOW_CAPS[(v + 2) % 3], v + 6);
}
/** Springpilz: flach und breit, mit Punkten. squash von 0 bis 2 ist die Stauchung nach dem Absprung. */
function bounceCap(c: Ctx, squash: number) {
  const h = 12 - squash * 4, r = 14 + squash * 1.4;
  shadow(c, 2, 5, 15, 6);
  poly(c, [-6, 6, -5, 6 - h, 5, 6 - h, 6, 6], '#f3e2d0'); poly(c, [1, 6, 1.4, 6 - h, 5, 6 - h, 6, 6], '#c9a58f');
  oval(c, 0, 6 - h, r, r * 0.42, '#ffd9b0');
  c.beginPath(); c.moveTo(-r, 6 - h); c.bezierCurveTo(-r, -6 - h * 0.8, r, -6 - h * 0.8, r, 6 - h); c.quadraticCurveTo(0, 9 - h, -r, 6 - h); c.fillStyle = '#c4422f'; c.fill();
  c.save(); c.clip();
  oval(c, -2, -h + 0.5, r * 0.9, 6, '#f0703a'); oval(c, -4, -h - 1.4, r * 0.5, 3, '#ff9d5c');
  for (const [x, y, q] of [[-8, 1, 2.2], [0, -1.6, 2.8], [8, 1.4, 2.1], [-2.6, 4, 1.7], [4.6, 4.2, 1.5]]) oval(c, x, y - h + 0.6, q * 1.2, q * 0.85, '#fff3d6');
  c.restore();
}
export const bounceSprite = (squash: number) => sprite(`bounce${squash}`, 44, 34, 20, 20, (c) => bounceCap(c, squash), true);
export const shroomLight = (kind: ObjectKind, look: number) => (kind === 'bounce' ? 3 : third(look));

function charred(c: Ctx, v: number) {
  shadow(c, 6, 1, 14, 5);
  const bark = '#3b3036', light = '#5a4a4c';
  poly(c, [-6, 3, -3.5, -30, 3, -31, 6, 3], bark);
  poly(c, [-6, 3, -3.5, -30, -1, -30, -2, 3], light);
  const arms = [[[-2, -24, -13, -37, -12, -47], [2, -28, 12, -42, 20, -46], [0, -30, 2, -52], [9, -38, 9, -50]],
    [[1, -20, 13, -31, 15, -44], [-1, -28, -8, -45, -5, -56], [-6, -40, -16, -44], [10, -29, 20, -31]],
    [[-1, -26, -14, -34, -21, -33], [1, -28, 8, -48, 6, -58], [6, -42, 15, -50], [-10, -32, -13, -45]]][v];
  for (const a of arms) line(c, a, bark, 3.6);
  for (const a of arms) line(c, a.map((n) => n - 0.7), light, 1.1);
  line(c, [0, 0, 2, -9, -1, -16], '#ff8a3c', 1.6);
  if (v !== 1) line(c, [2, -9, 4, -14], '#ffc75a', 1.1);
  for (const a of arms.slice(0, 2)) oval(c, a[a.length - 2], a[a.length - 1], 1.5, 1.5, '#ff8a3c');
}

function obsidian(c: Ctx, v: number, damage: number) {
  shadow(c, 4, 4, 17, 6);
  const shard = (x: number, y: number, w: number, h: number, lean: number) => {
    poly(c, [x - w, y, x - w * 0.7 + lean, y - h * 0.7, x + lean, y - h, x + w * 0.8 + lean, y - h * 0.6, x + w, y], '#2b2140');
    poly(c, [x - w, y, x - w * 0.7 + lean, y - h * 0.7, x + lean, y - h, x - w * 0.1, y], '#6b57a0');
    poly(c, [x + lean, y - h, x + w * 0.8 + lean, y - h * 0.6, x + w * 0.35, y - h * 0.35], '#453566');
    line(c, [x - w * 0.6 + lean, y - h * 0.66, x + lean, y - h], '#cbb8ff', 1.2);
  };
  shard(-8, 5, 6, 17 + v * 2, -4);
  shard(9, 5, 6, 15 + (v % 2) * 5, 4);
  shard(0, 7, 8, 27 - v * 2, v - 1);
  if (damage > 0) line(c, [-3, -10, 1, -5, -1, 1], '#f1eaff', 1.4);
}

function rock(c: Ctx, v: number, damage: number) {
  shadow(c, 3, 3, 18, 6.5);
  const p = [
    [-15, 3, -13, -9, -4, -17, 8, -14, 15, -4, 14, 4, 0, 6],
    [-14, 4, -15, -5, -8, -14, 3, -12, 10, -18, 15, -7, 15, 3, 2, 6],
    [-16, 3, -10, -13, 1, -19, 11, -10, 15, 3, 1, 6],
  ][v], rng = dice(v + 51);
  poly(c, p, '#858a8a');
  poly(c, [p[0], p[1], p[2], p[3], -5, -4, -3, 5.4], '#9a9d98');
  poly(c, [p[2], p[3], p[4], p[5], p[6], p[7], 2, -7, -5, -4], '#cfcdc0');
  poly(c, [p[4], p[5], p[6], p[7], 2, -7], '#e2dfcf');
  poly(c, [2, -7, p[6], p[7], p[8], p[9], p[10], p[11], 3, 5.6], '#636b75');
  poly(c, [p[8], p[9], p[10], p[11], 7, 5, 8, -3], '#4f5763');
  c.save();
  c.beginPath();
  for (let i = 0; i < p.length; i += 2) c.lineTo(p[i], p[i + 1]);
  c.clip();
  for (let i = 0; i < 46; i++) oval(c, -15 + rng() * 30, -18 + rng() * 24, 0.4 + rng() * 0.8, 0.4 + rng() * 0.6, rng() < 0.5 ? 'rgba(40,46,56,.3)' : 'rgba(255,255,240,.28)');
  // Moos wächst von unten herauf.
  foliage(c, -8, 5, 9, 3.4, ['#3f6b3a', '#56873f', '#7fa84c'], 34, v + 52, 1.7);
  foliage(c, 9, 6, 6, 2.2, ['#3f6b3a', '#56873f'], 14, v + 53, 1.6);
  c.restore();
  line(c, [2, -7, 3, 4], '#454d58', 0.9);
  if (damage > 0) line(c, [-6, -13, -2, -8, -5, -3, 0, 1], '#2d333c', 1.6);
  if (damage > 0.5) line(c, [8, -11, 5, -6, 9, -1], '#2d333c', 1.6);
}

function fiber(c: Ctx, v: number) {
  shadow(c, 1, 2, 11, 4);
  const rng = dice(v + 61);
  for (let i = 0; i < 22; i++) {
    const t = rng() - 0.5, h = 12 + rng() * 11, x = t * 11, tip = t * 27 + (rng() - 0.5) * 5;
    c.beginPath();
    c.moveTo(x - 1.2, 3 - Math.abs(t) * 2);
    c.quadraticCurveTo(t * 13, -h * 0.6, tip, -h);
    c.quadraticCurveTo(t * 13 + 1.8, -h * 0.5, x + 1.2, 3 - Math.abs(t) * 2);
    c.fillStyle = ['#8c8d3c', '#a8a346', '#c9bb58', '#e2d578', '#7d9440'][Math.floor(rng() * 5)];
    c.fill();
  }
  for (const [x, y] of [[-8, -19], [0, -23], [8, -18], [4, -14]]) {
    line(c, [x * 0.4, -2, x, y + 3], '#b9a850', 0.9);
    oval(c, x, y, 2, 4.4, '#e9cf86', x / 20);
    oval(c, x - 0.6, y - 0.8, 0.9, 3, '#fff0bc', x / 20);
  }
}

function berry(c: Ctx, full: boolean) {
  shadow(c, 2, 3, 15, 5);
  const tones = ['#1f5138', '#2a6640', '#3b8048', '#589b52', '#83b75a'];
  for (const [x, y, r] of [[-6, -4, 9], [6, -4, 10], [0, -10, 10]]) oval(c, x, y, r, r * 0.85, tones[0]);
  foliage(c, 0, -4, 15, 7, tones.slice(0, 4), 110, 71, 2.6);
  foliage(c, -1, -11, 10, 7, tones, 80, 72, 2.6);
  if (full) for (const [x, y] of [[-9, -5], [-3, -2], [4, -7], [10, -4], [1, -13], [-5, -11], [7, -12]]) {
    oval(c, x, y + 0.5, 2.9, 2.9, '#7c1638');
    oval(c, x, y, 2.6, 2.6, '#d2335f');
    oval(c, x - 0.8, y - 0.9, 0.9, 0.8, '#ffd7e2');
  }
}

function chest(c: Ctx) {
  shadow(c, 3, 5, 16, 5);
  poly(c, [-13, -6, 13, -6, 12, 6, -12, 6], '#8d5a2e');
  poly(c, [-14, -13, -10, -17, 10, -17, 14, -13, 14, -6, -14, -6], '#b0763c');
  line(c, [-14, -6, 14, -6], '#5c381d', 1.6);
  for (const x of [-8, 8]) line(c, [x, -17, x, 6], '#e0b04a', 2.6);
  poly(c, [-3, -8, 3, -8, 3, -1, -3, -1], '#ffd66e');
  oval(c, 0, -5, 1, 1.4, '#5c381d');
}

function suitcase(c: Ctx, v: number) {
  const [col, dark, light] = [['#c8553d', '#8f3427', '#e8836a'], ['#3b7f94', '#235567', '#6fb4c6'], ['#d9a13b', '#9c6d1d', '#f5cd74']][v];
  shadow(c, 2, 6, 15, 5);
  c.beginPath(); c.moveTo(-5, -13); c.lineTo(-5, -18); c.lineTo(5, -18); c.lineTo(5, -13); c.strokeStyle = '#4a3324'; c.lineWidth = 2.4; c.stroke();
  c.beginPath(); c.roundRect(-14, -13, 28, 20, 3.5); c.fillStyle = col; c.fill();
  c.beginPath(); c.roundRect(-14, -13, 28, 6, 3); c.fillStyle = light; c.fill();
  c.beginPath(); c.roundRect(-14, 2, 28, 5, 3); c.fillStyle = dark; c.fill();
  for (const x of [-8.5, 8.5]) { line(c, [x, -13, x, 7], '#6b4526', 2.8); oval(c, x, -4, 1.7, 1.7, '#ffd66e'); }
  // Aufkleber von früheren Reisen.
  oval(c, -1.5, -3.4, 3.4, 3.2, '#fbf1da'); oval(c, -1.5, -3.4, 1.8, 1.7, '#2fa7a4'); poly(c, [2.6, -1, 6.4, -2, 6.8, 1.4, 3, 2.2], '#fbf1da');
}

/** Hilfspaket: Holzkiste mit rotem Band und dem Zeichen des Veranstalters. */
function parcel(c: Ctx) {
  shadow(c, 2, 7, 17, 6);
  poly(c, [-14, -12, 0, -18, 14, -12, 0, -6], '#e9c084'); poly(c, [-14, -12, 0, -6, 0, 10, -14, 4], '#c8904f'); poly(c, [14, -12, 0, -6, 0, 10, 14, 4], '#a26d36');
  poly(c, [-8.6, -14.4, -5, -15.9, 9, -10, 5.4, -8.4], '#e4573d'); poly(c, [5.4, -8.4, 9, -10, 9, 6.2, 5.4, 7.7], '#a92f2b');
  poly(c, [-8.6, -9.6, -5, -8.1, -5, 7.9, -8.6, 6.4], '#e4573d');
  line(c, [-14, -4, 0, 2, 14, -4], 'rgba(80,46,20,.5)', 1.2);
}
export const parcelSprite = () => sprite('parcel', 44, 40, 22, 26, parcel, true);
/** Flaschenpost, halb im Sand. */
export const bottleSprite = () => sprite('flasche', 40, 34, 20, 22, (c) => {
  shadow(c, 1, 5, 13, 4);
  c.save(); c.translate(0, -1); c.rotate(-0.42);
  c.beginPath(); c.roundRect(-12, -5.5, 18, 11, 4.5); c.fillStyle = '#3f9a78'; c.fill();
  c.beginPath(); c.roundRect(4, -2.8, 8, 5.6, 1.5); c.fillStyle = '#3f9a78'; c.fill();
  c.beginPath(); c.roundRect(-9, -3.4, 12, 6.8, 1.6); c.fillStyle = '#fbf1da'; c.fill();
  line(c, [-7, -1, 0, -1], '#b98a5a', 1); line(c, [-7, 1.2, -2, 1.2], '#b98a5a', 1); oval(c, 1, 1, 1.4, 1.4, '#e4573d');
  c.beginPath(); c.roundRect(11, -2.4, 4.4, 4.8, 1); c.fillStyle = '#c98d4a'; c.fill();
  line(c, [-9.5, -3.8, 3.5, -3.8], '#bff0d8', 1.5);
  c.restore();
  oval(c, -9, 6, 6, 2.2, '#e6c687'); oval(c, 3, 6.6, 7, 2, '#e6c687');
}, true);
/** Schatztruhe: dunkler, mit Gold und Münzen. */
export const treasureSprite = () => sprite('schatz', 48, 44, 24, 30, (c) => {
  shadow(c, 3, 6, 18, 6);
  oval(c, 0, 6, 19, 5, '#6b4a2c');
  poly(c, [-15, -7, 15, -7, 14, 7, -14, 7], '#7b2f33');
  c.beginPath(); c.moveTo(-16, -7); c.quadraticCurveTo(-16, -21, 0, -21); c.quadraticCurveTo(16, -21, 16, -7); c.closePath(); c.fillStyle = '#a5413c'; c.fill();
  for (const [x, y] of [[-10, -7.5], [-5, -9], [0, -8], [5, -9.2], [10, -7.6]]) { oval(c, x, y, 3.4, 2.6, '#c98f1d'); oval(c, x, y - 0.8, 3, 2, '#ffd24a'); }
  line(c, [-16, -5.6, 16, -5.6], '#ffd66e', 2.4);
  for (const x of [-10, 10]) line(c, [x, -4, x, 7], '#ffd66e', 3);
  c.beginPath(); c.moveTo(-10, -18.6); c.lineTo(-10, -11); c.moveTo(10, -18.6); c.lineTo(10, -11); c.strokeStyle = '#ffd66e'; c.lineWidth = 3; c.stroke();
  poly(c, [-4, -5, 4, -5, 4, 3, -4, 3], '#ffe58a'); oval(c, 0, -1.6, 1.3, 1.8, '#5c381d');
}, true);
/** Zeichen für die Goldkrabbe am Bildrand. */
export const crabMark = () => sprite('crabmark', 36, 32, 18, 16, (c) => {
  for (const s of [-1, 1]) { line(c, [s * 6, 2, s * 12, 8], '#b5720c', 2.6); line(c, [s * 6, 0, s * 11, -5], '#b5720c', 3); oval(c, s * 11.5, -7, 4, 3.6, '#ffc62e'); oval(c, s * 3.4, -7.6, 2.2, 2.4, '#fff8e4'); oval(c, s * 3.4, -7.4, 1, 1.3, '#241b2b'); }
  oval(c, 0, 2, 10.4, 7, '#b5720c'); oval(c, 0, 0.8, 10, 6.4, '#ffc62e'); oval(c, -2.6, -1.6, 4.4, 2, '#fff2ad');
});
/** Fallschirm, Mitte unten ist der Haken. */
export function chuteSprite(): Sprite {
  return sprite('chute', 80, 76, 40, 66, (c) => {
    for (const x of [-30, -12, 12, 30]) line(c, [x, -30, 0, -2], '#f4ead2', 1.3);
    const cols = ['#e4573d', '#fff3d6', '#e4573d', '#fff3d6', '#e4573d'];
    cols.forEach((col, i) => { const a = -32 + i * 12.8, b = a + 12.8; c.beginPath(); c.moveTo(a, -28); c.quadraticCurveTo(a * 0.86, -54, 0, -60); c.quadraticCurveTo(b * 0.86, -54, b, -28); c.quadraticCurveTo((a + b) / 2, -33, a, -28); c.fillStyle = col; c.fill(); });
    c.beginPath(); c.moveTo(8, -56); c.quadraticCurveTo(28, -50, 32, -28); c.quadraticCurveTo(26, -32, 19.2, -28); c.quadraticCurveTo(18, -46, 8, -56); c.fillStyle = 'rgba(70,20,40,.18)'; c.fill();
  });
}
/** Schildkröte Herta mit Sonnenschirm und Souvenirs auf dem Panzer. */
export function traderSprite(sold: boolean): Sprite {
  return sprite(`trader${sold}`, 104, 100, 50, 74, (c) => {
    shadow(c, 2, 12, 38, 11);
    for (const [x, y, r] of [[-24, 8, 0.5], [22, 9, -0.5], [-20, -4, 0.9], [22, -3, -0.8]]) { oval(c, x, y, 11, 6, '#3f7f54', r); oval(c, x - 1, y - 1.4, 8, 3.4, '#6db27a', r); }
    oval(c, 0, 0, 30, 17, '#5b3b22'); oval(c, 0, -5, 29, 17, '#8a5f33'); oval(c, -3, -9, 22, 10, '#b58a4e');
    for (const [x, y] of [[-14, -6], [0, -11], [13, -6], [-4, 1], [10, 3]]) { oval(c, x, y, 6.4, 4.4, '#6f4a26'); oval(c, x - 0.8, y - 1, 4.6, 2.8, '#cda35f'); }
    // Kopf mit Lesebrille
    oval(c, -34, -6, 11, 9.4, '#3f7f54'); oval(c, -35, -8, 9.6, 7.4, '#6db27a');
    for (const x of [-39, -31]) { oval(c, x, -9, 3.6, 3.6, '#fff8e4'); oval(c, x - 0.6, -8.6, 1.5, 1.9, '#241b2b'); c.beginPath(); c.arc(x, -9, 4, 0, 7); c.strokeStyle = '#b3263a'; c.lineWidth = 1.2; c.stroke(); }
    line(c, [-39, -2.4, -35, -1.2, -31, -2.6], '#2c5a3b', 1.3);
    // Schirm
    line(c, [8, -8, 8, -46], '#d9c07a', 2.6);
    ['#ffd66e', '#2fa7a4', '#ffd66e', '#2fa7a4', '#ffd66e'].forEach((col, i) => { const a = -20 + i * 11.2, b = a + 11.2; poly(c, [8, -60, b, -38, (a + b) / 2, -35.5, a, -38], col); });
    oval(c, 8, -60, 2, 2, '#e4573d');
    if (sold) { poly(c, [-13, -28, 9, -28, 9, -17, -13, -17], '#fff3d6'); c.fillStyle = '#b3263a'; c.font = '800 7px sans-serif'; c.textAlign = 'center'; c.fillText('ZU', -2, -20); return; }
    // Ware
    box3(c, -10, -22, '#e4573d'); box3(c, 1, -20, '#3f7fc0'); oval(c, 17, -19, 4.4, 4.4, '#ffb3a0'); oval(c, 16, -20.4, 2, 1.6, '#fff0dc');
  }, true);
}
const box3 = (c: Ctx, x: number, y: number, col: string) => { c.fillStyle = col; c.fillRect(x - 4, y - 4, 8, 9); c.fillStyle = 'rgba(255,255,255,.35)'; c.fillRect(x - 4, y - 4, 8, 2.4); c.fillStyle = '#fff3d6'; c.fillRect(x - 1, y - 4, 2, 9); };

/** Das gesunkene Kreuzfahrtschiff MS Ebbe & Flott: Der Bug ragt noch aus dem Wasser. Die Wasserlinie liegt bei y = 0. */
export const pearlSprite = () => sprite('perle', 36, 32, 18, 20, (c) => {
  const fan = (y: number, flip: number, tone: string, rib: string) => {
    c.beginPath(); c.moveTo(0, y); for (let i = 0; i <= 6; i++) { const a = Math.PI + (i / 6) * Math.PI; c.lineTo(Math.cos(a) * 11, y + Math.sin(a) * 9 * flip); } c.closePath(); c.fillStyle = tone; c.fill();
    for (let i = 1; i < 6; i++) { const a = Math.PI + (i / 6) * Math.PI; line(c, [0, y, Math.cos(a) * 10, y + Math.sin(a) * 8 * flip], rib, 0.9); }
  };
  shadow(c, 1, 6, 11, 4);
  fan(1, 1.25, '#ff9db8', '#e4738f'); fan(1, -0.55, '#ffc4d3', '#e4738f');
  oval(c, 0, 0, 4.2, 4, '#fff6ea'); oval(c, -1.3, -1.4, 1.4, 1.2, '#ffffff'); oval(c, 1.2, 1.6, 2, 1.2, '#d9c6e6');
}, true);
/** Fahne des Animationsteams. lit ist die, die als Nächstes dran ist. */
export const flagSprite = (lit: boolean, frame: number) => sprite(`fahne${lit}${frame}`, 48, 60, 12, 50, (c) => {
  shadow(c, 3, 1, 8, 3);
  line(c, [0, 2, 0, -42], '#8a5a34', 3); line(c, [-0.8, 0, -0.8, -42], '#c69355', 1);
  oval(c, 0, -43, 2.4, 2.4, '#ffd66e');
  const s = Math.sin((frame / 4) * Math.PI * 2) * 2.4;
  c.beginPath(); c.moveTo(1.5, -40); c.quadraticCurveTo(12, -43 + s, 27, -37 - s); c.lineTo(20, -31 - s * 0.4); c.lineTo(27, -24 - s); c.quadraticCurveTo(12, -27 + s, 1.5, -23); c.closePath();
  c.fillStyle = lit ? '#e4573d' : '#8fa3a8'; c.fill();
  c.beginPath(); c.moveTo(1.5, -34); c.quadraticCurveTo(12, -37 + s, 23.5, -33 - s * 0.6); c.lineTo(23.5, -29.6 - s * 0.6); c.quadraticCurveTo(12, -32 + s, 1.5, -29); c.closePath(); c.fillStyle = lit ? '#fff3d6' : '#c9d4d6'; c.fill();
}, true);
/** Delfin im Sprung, Nase nach rechts. Auf der Pilzinsel leuchtet er. */
export const dolphinSprite = (lit: boolean) => sprite(`delfin${lit}`, 64, 44, 32, 24, (c) => {
  const [dark, mid, light] = lit ? ['#3b56c4', '#6f9bff', '#c9f4ff'] : ['#35566e', '#54809c', '#d5e6ec'];
  poly(c, [-24, 1, -31, -7, -29, 1, -31, 9, -23, 4], dark);
  c.beginPath(); c.moveTo(-25, 2); c.quadraticCurveTo(-8, -14, 14, -7); c.quadraticCurveTo(22, -5, 28, 0); c.quadraticCurveTo(22, 2, 17, 3); c.quadraticCurveTo(0, 9, -25, 3); c.closePath(); c.fillStyle = mid; c.fill();
  c.beginPath(); c.moveTo(-14, 4); c.quadraticCurveTo(4, 1, 19, -0.4); c.lineTo(27, 0.4); c.quadraticCurveTo(20, 2.6, 16, 3.4); c.quadraticCurveTo(0, 9, -14, 4); c.fillStyle = light; c.fill();
  poly(c, [-4, -8, -9, -17, 4, -9], dark); poly(c, [4, 3, -2, 12, 10, 4], dark);
  oval(c, 17, -3.6, 1.2, 1.4, '#16222c');
}, true);
export function linerSprite(): Sprite {
  return sprite('liner', 330, 250, 165, 190, (c) => {
    c.save();
    c.beginPath(); c.rect(-165, -190, 330, 192); c.clip();
    c.rotate(-0.3); c.translate(4, 26);
    // Rumpf
    poly(c, [-150, -34, 138, -34, 112, 34, -140, 34], '#f3ecdc'); poly(c, [-150, -34, 138, -34, 132, -20, -148, -20], '#ffffff');
    poly(c, [-146, 4, 124, 4, 119, 16, -144, 16], '#e4573d'); poly(c, [-144, 16, 119, 16, 112, 34, -140, 34], '#1f5361');
    poly(c, [138, -34, 112, 34, 96, 34, 116, -34], 'rgba(30,40,70,.14)');
    for (let i = 0; i < 15; i++) { oval(c, -132 + i * 16.4, -8, 4, 4, '#8fa6ad'); oval(c, -132 + i * 16.4, -8, 2.9, 2.9, i % 4 === 1 ? '#ffd66e' : '#24404e'); }
    // Roststreifen
    for (const [x, l] of [[-92, 16], [-34, 22], [31, 13], [88, 19]]) poly(c, [x, -2, x + 4, -2, x + 2.4, l], 'rgba(160,88,40,.5)');
    // Aufbauten
    poly(c, [-118, -58, 84, -58, 96, -34, -118, -34], '#fbf6ea'); poly(c, [-118, -58, 84, -58, 86, -53, -118, -53], '#2fa7a4');
    for (let i = 0; i < 12; i++) { c.fillStyle = i % 5 === 2 ? '#ffd66e' : '#35596a'; c.fillRect(-110 + i * 16, -49, 10, 9); }
    poly(c, [-88, -80, 48, -80, 62, -58, -88, -58], '#f3ecdc'); poly(c, [-88, -80, 48, -80, 50, -75, -88, -75], '#2fa7a4');
    for (let i = 0; i < 8; i++) { c.fillStyle = i === 5 ? '#ffd66e' : '#35596a'; c.fillRect(-80 + i * 16, -71, 10, 8); }
    // Schornsteine
    for (const x of [-60, -14]) { poly(c, [x, -114, x + 24, -114, x + 28, -80, x - 2, -80], '#e4573d'); poly(c, [x, -114, x + 24, -114, x + 25, -105, x - 0.6, -105], '#24303a'); poly(c, [x - 1, -98, x + 26, -98, x + 26.6, -91, x - 1.4, -91], '#fff3d6'); poly(c, [x + 18, -114, x + 24, -114, x + 28, -80, x + 20, -80], 'rgba(60,10,20,.22)'); }
    // Mast mit Wimpeln
    line(c, [92, -34, 96, -92], '#7a4f2b', 3);
    line(c, [96, -90, 30, -80], '#d9c07a', 1); line(c, [96, -90, 136, -36], '#d9c07a', 1);
    ['#e4573d', '#ffd66e', '#2fa7a4', '#ffffff'].forEach((col, i) => { const t = 0.16 + i * 0.22; poly(c, [96 + 40 * t, -90 + 54 * t, 96 + 40 * (t + 0.13), -90 + 54 * (t + 0.13), 92 + 40 * (t + 0.05), -76 + 54 * (t + 0.05)], col); });
    // Rettungsringe
    for (const x of [-96, -72, 60]) { c.beginPath(); c.arc(x, -65, 4.4, 0, 7); c.strokeStyle = '#ff7a2c'; c.lineWidth = 3.4; c.stroke(); }
    c.save(); c.fillStyle = '#24404e'; c.font = '900 14px sans-serif'; c.textAlign = 'right'; c.fillText('EBBE & FLOTT', 118, -20); c.restore();
    c.restore();
  });
}

/** Leuchtturm auf zwei mal zwei Feldern, Mittelpunkt bei 0, 0. */
function lighthouse(c: Ctx, worn: number) {
  shadow(c, 6, 22, 40, 14);
  for (const [x, y, r] of [[-26, 22, 9], [-14, 28, 9], [0, 30, 10], [14, 28, 9], [26, 21, 9]]) { oval(c, x, y, r, r * 0.7, '#7d858d'); oval(c, x - 2, y - 2, r * 0.6, r * 0.32, '#c2c4bd'); }
  const at = (y: number) => 25 - (25 - y) * 0.095, bottom = 26, top = -86;
  for (let i = 0; i < 7; i++) {
    const y0 = bottom - ((bottom - top) * i) / 7, y1 = bottom - ((bottom - top) * (i + 1)) / 7, a = at(y0), b = at(y1), red = i % 2 === 0;
    c.beginPath(); c.moveTo(-a, y0); c.quadraticCurveTo(0, y0 + 7, a, y0); c.lineTo(b, y1); c.quadraticCurveTo(0, y1 + 7, -b, y1); c.closePath(); c.fillStyle = red ? '#df4f37' : '#fbf3e2'; c.fill();
    c.beginPath(); c.moveTo(-a, y0); c.quadraticCurveTo(-a * 0.75, y0 + 3, -a * 0.5, y0 + 4.6); c.lineTo(-b * 0.5, y1 + 4.6); c.lineTo(-b, y1); c.closePath(); c.fillStyle = red ? '#f27a5e' : '#ffffff'; c.fill();
    c.beginPath(); c.moveTo(a, y0); c.quadraticCurveTo(a * 0.75, y0 + 3, a * 0.45, y0 + 5); c.lineTo(b * 0.45, y1 + 5); c.lineTo(b, y1); c.closePath(); c.fillStyle = red ? '#ab3324' : '#d2c9b8'; c.fill();
  }
  c.beginPath(); c.moveTo(-6, 31); c.lineTo(-6, 15); c.arc(0, 15, 6, Math.PI, 0); c.lineTo(6, 31); c.closePath(); c.fillStyle = '#4a2f1c'; c.fill();
  c.beginPath(); c.moveTo(-4.4, 30); c.lineTo(-4.4, 15.4); c.arc(0, 15.4, 4.4, Math.PI, 0); c.lineTo(4.4, 30); c.closePath(); c.fillStyle = '#8a5a34'; c.fill(); oval(c, 2.6, 22, 0.9, 0.9, '#ffd66e');
  for (const [x, y] of [[-3, -14], [3, -48]]) { c.beginPath(); c.roundRect(x - 3.4, y - 5, 6.8, 10, 3); c.fillStyle = '#1e3553'; c.fill(); poly(c, [x - 2, y - 3, x, y - 3, x - 2, y + 2], '#8fc7dc'); }
  oval(c, 0, -84, 19, 6, '#1e3553'); poly(c, [-19, -84, 19, -84, 19, -88, -19, -88], '#1e3553'); oval(c, 0, -88, 19, 5.4, '#35557c');
  for (let i = -3; i <= 3; i++) line(c, [i * 5.8, -86 + Math.abs(i) * -0.6, i * 5.8, -97 - Math.abs(i) * 0.4], '#e6ecef', 1.2);
  line(c, [-18, -98, 0, -96.4, 18, -98], '#e6ecef', 1.4);
  poly(c, [-10, -90, 10, -90, 10, -110, -10, -110], '#ffe9a0'); poly(c, [-10, -90, -4, -90, -4, -110, -10, -110], '#fff8d6'); oval(c, 0, -100, 5, 6, '#ffffff');
  for (const x of [-10, -3.4, 3.4, 10]) line(c, [x, -90, x, -110], '#1e3553', 1.5);
  c.beginPath(); c.moveTo(-14, -110); c.quadraticCurveTo(-10, -123, 0, -125); c.quadraticCurveTo(10, -123, 14, -110); c.quadraticCurveTo(0, -105, -14, -110); c.fillStyle = '#c8432d'; c.fill();
  c.beginPath(); c.moveTo(-12, -111); c.quadraticCurveTo(-8, -121, 0, -124); c.quadraticCurveTo(-4, -117, -5, -108.6); c.closePath(); c.fillStyle = '#f27a5e'; c.fill();
  oval(c, 0, -126, 2.4, 2.4, '#ffd66e');
  if (worn > 0) { line(c, [-14, 6, -7, -2, -12, -12, -5, -20], '#5c2018', 1.8); line(c, [10, -30, 5, -38, 9, -46], '#5c2018', 1.6); }
  if (worn > 0.5) { line(c, [12, 12, 6, 2, 11, -8, 4, -16], '#5c2018', 2.2); line(c, [-9, -56, -4, -64, -8, -74], '#5c2018', 1.8); }
}

function stake(c: Ctx, x: number, y: number, h: number, col: string, side: string) {
  poly(c, [x - 4, y, x - 4, y - h, x, y - h - 6, x + 4, y - h, x + 4, y], col);
  poly(c, [x + 1, y, x + 1, y - h - 4.5, x + 4, y - h, x + 4, y], side);
}

/** Nachbarn eines Zaun- oder Mauerstücks. look wählt eine von drei Spielarten. */
export interface Join { left: boolean; right: boolean; up: boolean; down: boolean; look: number }
const ALONE: Join = { left: false, right: false, up: false, down: false, look: 0 };

function palisade(c: Ctx, worn: number, strong: boolean, j: Join) {
  shadow(c, 3, 14, 17, 5);
  const high = [[25, 29, 26, 28], [28, 25, 29, 26], [26, 28, 24, 29]][j.look], tone = [['#a87443', '#825530'], ['#b38050', '#8a5d36'], ['#9d6b3d', '#784c2a']];
  const l = j.left ? -20 : -16, r = j.right ? 20 : 16;
  for (let i = -1; i < 5; i++) {
    if ((i < 0 && !j.left) || (i > 3 && !j.right)) continue;
    // Die Pfähle am Rand sehen bei allen Spielarten gleich aus, sonst gäbe es eine Naht.
    const h = high[i] ?? 26, k = tone[i < 0 || i > 3 ? 0 : (i * 2 + j.look) % 3];
    stake(c, -12 + i * 8, 14, h - worn * (i === 2 ? 14 : 5), k[0], k[1]);
    if ((i + j.look) % 3 === 1) line(c, [-14 + i * 8, 11, -14 + i * 8, -4], 'rgba(70,40,20,.35)', 1);
  }
  line(c, [l, 2, r, 2], '#d9c07a', 3); line(c, [l, 3.4, r, 3.4], '#a68f50', 1);
  // Knoten im Seil, Moos am Fuß
  if (j.look !== 1) { const x = j.look ? 5 : -4; line(c, [x - 2, 0, x + 2, 5], '#e8d39a', 2.2); line(c, [x + 1, 4, x + 2.6, 9], '#d9c07a', 1.6); }
  if (j.look === 1 && !strong) for (const [x, y] of [[-9, 13], [-5, 12], [7, 13]]) oval(c, x, y, 3, 1.8, '#6f9a44');
  if (strong) for (const y of [-7, 9]) {
    // Querbalken mit Nägeln.
    line(c, [l, y + 0.6, r, y + 0.6], '#5c381d', 6.4); line(c, [l, y - 0.6, r, y - 0.6], '#c69355', 4);
    for (const x of [-12, -4, 4, 12]) oval(c, x, y - 1, 1.4, 1.4, '#e6ebe6');
  }
}

function wall(c: Ctx, worn: number, strong: boolean, j: Join) {
  shadow(c, 3, 14, 18, 5);
  const l = j.left ? -20 : -16, r = j.right ? 20 : 16, grey = ['#8d949a', '#7d858d', '#9ba09f', '#878a8c'];
  const stones = (joints: number[], y: number, h: number, row: number, tones: string[]) => {
    // Fugen wiederholen sich alle 32 Einheiten, deshalb laufen die Steine über die Feldgrenze.
    for (let i = -1; i <= joints.length; i++) {
      const n = joints.length, at = (q: number) => joints[((q % n) + n) % n] + Math.floor(q / n) * 32 - 16;
      const edge = at(i) < -16 || at(i + 1) > 16, x = Math.max(l, at(i) + 0.5), e = Math.min(r, at(i + 1) - 0.5);
      if (e - x < 1) continue;
      const col = tones[(edge ? row : i + row * 2 + j.look + 1) % tones.length];
      poly(c, [x, y, e, y, e, y + h, x, y + h], col);
      line(c, [x + 0.8, y + 0.8, e - 0.8, y + 0.8], 'rgba(255,255,255,.22)', 1);
    }
  };
  poly(c, [l, 15, l, -14, r, -14, r, 15], '#5d6570');
  if (j.down) {
    // Läuft die Mauer nach unten weiter, sieht man nur ihre Oberseite.
    poly(c, [l, j.up ? -20 : -16, r, j.up ? -20 : -16, r, 20, l, 20], '#9a9e9a');
    for (let q = 0; q < 3; q++) stones(q % 2 ? [5, 19] : [11, 25], -15.4 + q * 10.8, 9.8, q, ['#c2c4bd', '#b6b9b3', '#cccdc5']);
  } else {
    [[6, 17, 28], [11, 23], [4, 16, 27]].forEach((q, row) => stones(q, -6 + row * 7, 6, row, grey));
    poly(c, [l, j.up ? -20 : -16, r, j.up ? -20 : -16, r, -7, l, -7], '#9ba09f'); stones(j.look === 1 ? [9, 21] : [10, 24], -16, 8.4, 0, ['#c2c4bd', '#b9bcb5', '#c9cac2']);
    if (j.look === 1) for (const [x, y] of [[-9, 13], [-4, 14], [-7, 10.6]]) oval(c, x, y, 3.2, 2, '#6f9a44');
    if (j.look === 2 && !strong) { line(c, [8, -8, 9, -2, 7, 4], '#4f8a3f', 1.3); for (const [x, y] of [[8, -7], [10.4, -3], [6.6, 0], [8, 4.6]]) oval(c, x, y, 2.2, 1.7, '#6fae4e'); }
  }
  if (strong) {
    for (const x of j.down ? [-12, 12] : [-12, 0, 12]) { poly(c, [x - 4, -15, x - 4, -22, x + 4, -22, x + 4, -15], '#d5d7cf'); poly(c, [x + 1, -15, x + 1, -22, x + 4, -22, x + 4, -15], '#a5aaa6'); }
    if (!j.down) for (const x of [...(j.left ? [] : [-15]), ...(j.right ? [] : [12])]) poly(c, [x, -7, x + 3, -7, x + 3, 15, x, 15], '#59636d');
  }
  if (worn > 0.4) line(c, [-10, -12, -5, -2, -9, 4, -3, 12], '#3b424c', 2);
}

function building(c: Ctx, kind: BuildId, worn: number, extra: number, sail: Look['sail'] = 'plain', strong = false, join = ALONE) {
  const cloth = CLOTH[sail];
  switch (kind) {
    case 'palisade': palisade(c, worn, strong, join); break;
    case 'gate':
      shadow(c, 3, 14, 17, 5);
      stake(c, -13, 14, 33, '#a87443', '#825530');
      stake(c, 13, 14, 33, '#a87443', '#825530');
      for (const y of [-8, 0, 8]) poly(c, [-9, y, 9, y, 9, y + 5, -9, y + 5], '#c69355');
      line(c, [-8, 12, 8, -7], '#8a5d33', 3);
      oval(c, 6, 3, 1.6, 1.6, '#4a2f1c');
      if (strong) for (const y of [-6, 10]) { line(c, [-13, y, 13, y], '#59636d', 4); line(c, [-13, y - 1, 13, y - 1], '#aab4b8', 1.6); for (const x of [-10, 10]) oval(c, x, y, 1.5, 1.5, '#e6ebe6'); }
      break;
    case 'wall': wall(c, worn, strong, join); break;
    case 'trap':
      poly(c, [-14, -10, 14, -10, 14, 13, -14, 13], '#6b4528');
      poly(c, [-12, -8, 12, -8, 12, 11, -12, 11], '#4b2f1c');
      for (let y = 0; y < 3; y++) for (let x = 0; x < 3; x++) poly(c, [-11 + x * 8, y * 6, -8 + x * 8, y * 6 - 10, -5 + x * 8, y * 6], strong ? ((x + y) % 2 ? '#dfe8ea' : '#9fb0b8') : (x + y) % 2 ? '#e9ddb8' : '#cbb98a');
      if (strong) for (const [x, y] of [[-13, -9], [13, -9], [-13, 12], [13, 12]]) oval(c, x, y, 2, 2, '#ffd66e');
      break;
    case 'fire':
      shadow(c, 2, 8, 15, 6);
      for (let i = 0; i < 9; i++) {
        const a = (i / 9) * 6.283;
        oval(c, Math.cos(a) * 12, 5 + Math.sin(a) * 6.5, 4, 3.2, i % 2 ? '#7d858d' : '#9aa09f');
      }
      if (strong) for (let i = 0; i < 11; i++) { const a = (i / 11) * 6.283; oval(c, Math.cos(a) * 15.5, 5 + Math.sin(a) * 9 - 2, 4, 3.4, i % 2 ? '#b5b9b3' : '#8d949a'); }
      line(c, [-8, 7, 7, 0], '#6b4528', 4);
      line(c, [8, 7, -7, 0], '#8a5a34', 4);
      if (extra) oval(c, 0, 4, 6, 3, '#3a3a3f');
      break;
    case 'puppet': {
      // Aufblasbarer Urlauber im Entenring. Geht ihm die Luft aus, sackt er zusammen.
      const low = worn * 7, skin = '#ffb98e', dark = '#e8936a';
      shadow(c, 2, 14, 16, 6);
      oval(c, 0, 11, 14.5, 7, '#d99a1c'); oval(c, 0, 9.4, 14.5, 6.6, '#ffd24a'); oval(c, -4, 7, 7, 2, '#ffeb9c');
      poly(c, [-7, 10, -8, -8 + low, 8, -8 + low, 7, 10], '#2fa7a4');
      for (const y of [-4, 2]) poly(c, [-8, y + low * 0.7, 8, y + low * 0.7, 8, y + 2.6 + low * 0.7, -8, y + 2.6 + low * 0.7], '#fff3d6');
      line(c, [-7, -5 + low, -15, -13 + low * 1.6], skin, 5); line(c, [7, -5 + low, 15, -14 + low * 1.6], skin, 5);
      oval(c, 0, -17 + low, 9.4, 9.6, dark); oval(c, -0.8, -17.8 + low, 8.6, 8.8, skin); oval(c, -4, -23 + low, 2.4, 1.7, '#ffe3cf');
      for (const s of [-1, 1]) oval(c, s * 3.8, -18.4 + low, 3.5, 2.9, '#1d2630');
      line(c, [-8, -19.4 + low, 8, -19.4 + low], '#1d2630', 1.6);
      for (const s of [-1, 1]) oval(c, s * 3.8 - 1, -19.4 + low, 1, 0.8, '#8ff0ff');
      if (worn < 0.9) { c.beginPath(); c.arc(0, -14.5 + low, 3.6, 0.2, Math.PI - 0.2); c.strokeStyle = '#8a3a2a'; c.lineWidth = 1.7; c.stroke(); } else oval(c, 0, -11 + low, 2, 2.4, '#8a3a2a');
      // Entenkopf am Ring, dazu ein Flicken, wenn er schon gelitten hat.
      oval(c, 11, 3, 5, 4.8, '#ffd24a'); poly(c, [14.6, 2, 20, 4, 14.6, 6], '#ff8a3c'); oval(c, 12.4, 1.6, 1.1, 1.3, '#1d2630');
      if (worn) { poly(c, [-6, 3, -1, 2, 0, 7, -5, 8], '#e4573d'); line(c, [-5, 5.4, -1, 4.6], '#fff3d6', 1); }
      break;
    }
    case 'tower': lighthouse(c, worn); break;
    case 'turret':
      shadow(c, 2, 11, 16, 6);
      for (const x of [-10, 10]) line(c, [x, 13, x * 0.3, -4], '#6b4528', 4.4);
      line(c, [0, 15, 0, -4], '#8a5a34', 4.4);
      line(c, [-8, 6, 8, 6], '#d9c07a', 2.4);
      oval(c, 0, -4, 8, 4.6, '#6b4528'); oval(c, 0, -5.4, 8, 4.4, '#b07c48');
      for (const [x, y] of [[-12, 13], [-6, 16], [12, 14]]) { oval(c, x, y, 3.6, 3.4, '#6b4020'); oval(c, x - 1, y - 1.2, 1.2, 1, '#b98050'); }
      if (strong) { line(c, [-9, 4, 9, 4], '#59636d', 3.4); line(c, [-9, 3, 9, 3], '#c2ccd0', 1.2); oval(c, 0, -5.4, 5, 2.8, '#ffd66e'); oval(c, 0, -5.4, 3, 1.6, '#c98d22'); }
      if (worn > 0.4) line(c, [-6, 0, 3, 6, -2, 11], '#3b2414', 1.4);
      break;
    case 'boat': {
      // Mittelpunkt des 3 × 2 Felder großen Platzes. extra = fertige Teile.
      shadow(c, 3, 19, 48, 11);
      for (const x of [-28, 0, 28]) line(c, [x - 7, 24, x + 7, 24], '#6b4528', 5);
      if (extra === 0) {
        line(c, [-38, 12, 40, 12], '#8a5a34', 5);
        for (let i = 0; i < 7; i++) line(c, [-32 + i * 11, 13, -35 + i * 12, -6 - Math.abs(3 - i)], '#c69355', 3.4);
        line(c, [-38, 12, -45, -9], '#a87443', 4);
        line(c, [40, 12, 48, -12], '#a87443', 4);
      } else {
        c.beginPath();
        c.moveTo(-46, -8); c.quadraticCurveTo(0, 2, 50, -13);
        c.quadraticCurveTo(43, 20, 22, 22); c.lineTo(-26, 22); c.quadraticCurveTo(-42, 18, -46, -8);
        c.fillStyle = '#b0763c'; c.fill();
        c.beginPath();
        c.moveTo(-46, -8); c.quadraticCurveTo(0, 2, 50, -13); c.quadraticCurveTo(4, -15, -46, -8);
        c.fillStyle = '#5c381d'; c.fill();
        for (const y of [4, 12]) { c.beginPath(); c.moveTo(-43, y - 5); c.quadraticCurveTo(0, y + 6, 46, y - 8); c.strokeStyle = '#8a5a34'; c.lineWidth = 1.5; c.stroke(); }
        c.beginPath(); c.moveTo(-46, -8); c.quadraticCurveTo(0, 2, 50, -13); c.strokeStyle = '#e8c07a'; c.lineWidth = 2.6; c.stroke();
        // Heller Streifen unter der Reling, dunkler Kiel, Stöße und Nägel in den Planken, ein aufgenagelter Flicken
        const hull = new Path2D('M-46 -8 Q0 2 50 -13 Q43 20 22 22 L-26 22 Q-42 18 -46 -8 Z');
        c.save(); c.clip(hull);
        c.beginPath(); c.moveTo(-48, 20); c.quadraticCurveTo(0, 15, 48, 16); c.lineTo(48, 26); c.lineTo(-48, 26); c.fillStyle = 'rgba(70,36,18,.38)'; c.fill();
        c.beginPath(); c.moveTo(-46, -4.6); c.quadraticCurveTo(0, 5.4, 50, -9.6); c.strokeStyle = '#2fa7a4'; c.lineWidth = 3; c.stroke();
        for (const [x, y] of [[-26, 5], [-6, 13], [15, 6], [32, 9]]) { line(c, [x, y - 3.4, x, y + 3.4], '#8a5a34', 1.2); for (const s of [-2, 2]) oval(c, x + s, y, 0.8, 0.8, '#5c381d'); }
        c.restore();
        poly(c, [-23, 9, -12, 10.4, -12.6, 17, -23.4, 15.6], '#d3a062'); for (const [x, y] of [[-21.4, 10.8], [-14, 11.8], [-21.6, 14.4], [-14.2, 15.4]]) oval(c, x, y, 0.8, 0.8, '#5c381d');
        // Bug mit Beschlag
        line(c, [49, -12, 43.6, 4], '#d9c07a', 2.4);
      }
      if (extra >= 2) {
        // Koffer und Kiste schauen aus dem Rumpf, außen hängt ein Rettungsring.
        poly(c, [-34, -17, -20, -18, -20, -5.4, -34, -6.4], '#e4573d'); line(c, [-34, -11.6, -20, -12], '#a83a26', 1.4); line(c, [-29.6, -18, -29.6, -20.4, -24.6, -20.8, -24.6, -18.4], '#7a4f2b', 1.5);
        poly(c, [14, -15, 26, -16.4, 26, -6.6, 14, -4.8], '#c69355'); line(c, [14, -10, 26, -11.6], '#8a5a34', 1.3);
        c.beginPath(); c.arc(6, 9, 5.6, 0, 7); c.strokeStyle = '#fff3d6'; c.lineWidth = 3.6; c.stroke();
        for (let i = 0; i < 4; i++) { c.beginPath(); c.arc(6, 9, 5.6, i * 1.571 + 0.45, i * 1.571 + 1.12); c.strokeStyle = '#ff7a2e'; c.lineWidth = 3.6; c.stroke(); }
        line(c, [2, -4, 2, -70], '#7a4f2b', 5);
        line(c, [-26, -14, 34, -18], '#8a5a34', 3.4);
        line(c, [2, -68, 46, -14], '#d9c07a', 1);
        line(c, [2, -68, -42, -8], '#d9c07a', 1);
      }
      if (extra >= 3) {
        c.beginPath(); c.moveTo(6, -66); c.quadraticCurveTo(36, -44, 35, -20); c.lineTo(6, -17); c.closePath();
        c.fillStyle = cloth[0]; c.fill();
        const front = new Path2D('M6 -66 Q36 -44 35 -20 L6 -17 Z');
        c.beginPath(); c.moveTo(-2, -62); c.quadraticCurveTo(-20, -38, -27, -16); c.lineTo(-2, -16); c.closePath();
        c.fillStyle = cloth[1]; c.fill();
        c.save(); c.clip(front); pattern(c, sail);
        // Falten im Tuch: hell, wo es sich bläht, dunkel an der Naht
        for (const x of [14, 23]) { c.beginPath(); c.moveTo(x - 7, -62); c.quadraticCurveTo(x + 6, -42, x + 3, -16); c.strokeStyle = 'rgba(60,40,60,.12)'; c.lineWidth = 1.4; c.stroke(); }
        c.beginPath(); c.moveTo(8, -60); c.quadraticCurveTo(29, -42, 30, -20); c.strokeStyle = 'rgba(255,255,255,.3)'; c.lineWidth = 3; c.stroke(); c.restore();
        poly(c, [2, -70, 18, -76, 2, -80], cloth[2]);
      }
      break;
    }
  }
}

/** Vorsegel, Hintersegel und Wimpel je Skin. */
const CLOTH: Record<Look['sail'], [string, string, string]> = {
  plain: ['#f7ecd0', '#e6d5ab', '#e4573d'], towel: ['#eaf6f4', '#cfe3e2', '#2fa7a4'], star: ['#24507a', '#1b3d60', '#ffd66e'],
  pirate: ['#2c2a33', '#1f1d25', '#e4573d'], gold: ['#f6c945', '#d79c22', '#fff3d6'], wave: ['#fdf6e6', '#dfe9ea', '#2f8fc0'],
};
/** Muster auf dem großen Segel, etwa 6..35 breit und -66..-17 hoch. */
function pattern(c: Ctx, sail: Look['sail']) {
  if (sail === 'plain') poly(c, [6, -48, 27, -46, 40, -36, 6, -36], '#e4573d');
  else if (sail === 'towel') for (let y = -62; y < -16; y += 11) poly(c, [4, y, 40, y + 2, 40, y + 7, 4, y + 5], y % 2 ? '#ff8ba0' : '#2fa7a4');
  else if (sail === 'star') {
    const points: number[] = [];
    for (let i = 0; i < 10; i++) { const a = -Math.PI / 2 + (i * Math.PI) / 5, r = i % 2 ? 4.4 : 10.5; points.push(18 + Math.cos(a) * r, -33 + Math.sin(a) * r); }
    poly(c, points, '#ffd66e');
  } else if (sail === 'wave') {
    // Drei Wellen, darüber eine kleine Sonne.
    oval(c, 17, -46, 5.4, 5.4, '#ffb03c');
    for (const [y, col] of [[-34, '#7fd0e0'], [-27, '#2f8fc0'], [-20, '#1d5f8c']] as const) {
      const wave: number[] = [];
      for (let x = 4; x <= 44; x += 2) wave.push(x, y + Math.sin(x * 0.55 + y) * 2.2);
      poly(c, [...wave, 44, -14, 4, -14], col);
    }
  } else if (sail === 'pirate') {
    // Eine Krabbe statt Totenkopf, die Scheren gekreuzt.
    for (const s of [-1, 1]) { line(c, [18 - s * 9, -24, 18 + s * 9, -40], '#f3ead2', 3); oval(c, 18 + s * 9.5, -41, 4, 3.2, '#f3ead2', s * 0.6); }
    oval(c, 18, -32, 8.5, 6.6, '#f3ead2');
    for (const s of [-1, 1]) oval(c, 18 + s * 3.2, -33, 1.9, 2.3, '#2c2a33');
  } else {
    poly(c, [6, -70, 14, -62, 6, -16], '#ffe58a');
    poly(c, [18, -58, 24, -52, 20, -16, 12, -16], 'rgba(255,240,170,.75)');
    for (const [x, y] of [[27, -28], [11, -40]]) poly(c, [x, y - 5, x + 1.3, y - 1.3, x + 5, y, x + 1.3, y + 1.3, x, y + 5, x - 1.3, y + 1.3, x - 5, y, x - 1.3, y - 1.3], '#fffbe0');
  }
}

const third = (look: number) => Math.min(2, Math.floor(look * 3));

export function objectSprite(kind: ObjectKind, look: number, damage: number, full: boolean, land: IslandDef['look'] = 'beach', luggage = false, wood: TreeKind = 'oak'): Sprite {
  const v = third(look);
  if (luggage) return sprite(`suitcase${v}`, 40, 36, 20, 24, (c) => suitcase(c, v), true);
  if (land === 'glow') {
    if (wood === 'coral' || wood === 'willow') return sprite(`${wood}${v}`, 72, 80, 36, 68, (c) => (wood === 'coral' ? coralTree : lanternWillow)(c, v), true);
    if (kind === 'palm' || kind === 'tree') return sprite(`glow${kind}${v}`, 64, 74, 32, 62, (c) => glowTree(c, v, kind === 'palm'), true);
    if (kind === 'giant') return sprite(`glowgiant${v}`, 100, 122, 50, 106, (c) => glowGiant(c, v), true);
  }
  if (land === 'volcano' && (wood === 'ember' || wood === 'dragon')) return sprite(`${wood}${v}`, 72, 80, 36, 68, (c) => (wood === 'ember' ? emberTree : dragonTree)(c, v), true);
  if (land === 'volcano' && (kind === 'palm' || kind === 'tree')) return sprite(`charred${v}`, 56, 72, 28, 62, (c) => charred(c, v), true);
  if (kind === 'tree' && wood !== 'oak') return sprite(`${wood}${v}`, 64, 88, 32, 78, (c) => {
    if (wood === 'birch') birch(c, v);
    else if (wood === 'pine') pine(c, v);
    else if (wood === 'blossom') bloomTree(c, v, ['#8f3f62', '#b8557d', '#dc7b9e', '#f29fba', '#fbc4d4', '#ffe6ec'], ['#fff6f8', '#ffd66e'], 16, 1.5);
    else if (wood === 'flame') bloomTree(c, v, ['#1c4d36', '#26633d', '#8f3a22', '#d0532a', '#f2803a', '#ffb45c'], ['#ffd66e', '#fff3c9'], 14, 1.5);
    else bloomTree(c, v, ['#174a3c', '#1f6146', '#2e7a4c', '#46964f', '#6bb158', '#9acb68'], ['#ff9a3c', '#ffe58a'], 9, 2.9);
  }, true);
  switch (kind) {
    case 'palm': return sprite(`palm${v}`, 80, 86, 40, 74, (c) => palm(c, v), true);
    case 'tree': return sprite(`tree${v}`, 64, 72, 32, 62, (c) => tree(c, v), true);
    case 'giant': return sprite(`giant${v}`, 100, 122, 50, 106, (c) => giant(c, v), true);
    case 'obsidian': return sprite(`obsidian${v}${damage > 0}`, 48, 44, 24, 30, (c) => obsidian(c, v, damage), true);
    case 'thicket': return sprite(`thicket${v}`, 60, 46, 30, 34, (c) => thicket(c, v), true);
    case 'rock': { const d = damage > 0.5 ? 0.6 : damage > 0 ? 0.3 : 0; return sprite(`rock${v}${d}`, 44, 36, 22, 24, (c) => rock(c, v, d), true); }
    case 'fiber': return sprite(`fiber${v}`, 36, 36, 18, 28, (c) => fiber(c, v), true);
    case 'berry': return sprite(`berry${full}`, 40, 36, 20, 26, (c) => berry(c, full), true);
    case 'bounce': return bounceSprite(0);
    case 'chest': case 'sight': return sprite('chest', 40, 34, 20, 22, chest, true);
  }
}

const joined = new Map<string, Sprite>();
export function buildingSprite(kind: BuildId, whole: number, extra = 0, sail: Look['sail'] = 'plain', strong = false, join?: Join): Sprite {
  const worn = whole > 0.66 ? 0 : whole > 0.33 ? 0.5 : 1;
  if (kind === 'boat') return sprite(`boat${extra}${sail}`, 120, 118, 58, 86, (c) => building(c, kind, 0, extra, sail), true);
  if (kind === 'tower') return sprite(`tower${worn}`, 92, 176, 44, 134, (c) => building(c, kind, worn, 0), true);
  if (join && (kind === 'wall' || kind === 'palisade')) {
    const key = `${kind}${worn}${strong ? '+' : ''}${+join.left}${+join.right}${+join.up}${+join.down}${join.look}`, old = joined.get(key);
    if (old) return old;
    const s = sprite(key, 48, 58, 23, 37, (c) => building(c, kind, worn, 0, sail, strong, join), true);
    // An den verbundenen Seiten fällt der Umriss weg, damit die Stücke ohne Naht aneinanderstoßen.
    const c = s.image.getContext('2d')!, k = s.image.width / s.w, cut = 16.3;
    c.save(); c.setTransform(1, 0, 0, 1, 0, 0); c.globalCompositeOperation = 'source-over';
    if (join.left) c.clearRect(0, 0, (s.ax - cut) * k, s.image.height);
    if (join.right) c.clearRect((s.ax + cut) * k, 0, s.image.width, s.image.height);
    if (join.up && kind === 'wall' && !strong) c.clearRect(0, 0, s.image.width, (s.ay - cut) * k);
    if (join.down && kind === 'wall' && !strong) c.clearRect(0, (s.ay + cut) * k, s.image.width, s.image.height);
    c.restore();
    joined.set(key, s);
    return s;
  }
  return sprite(`${kind}${worn}${extra}${strong ? '+' : ''}`, 48, 58, 23, 37, (c) => building(c, kind, worn, extra, sail, strong), kind !== 'trap' && kind !== 'fire');
}

export function wreckSprite(): Sprite {
  return sprite('wreck', 36, 28, 18, 16, (c) => {
    shadow(c, 2, 5, 14, 4);
    poly(c, [-14, 2, 10, -8, 13, -3, -11, 7], '#9b6a3c');
    poly(c, [-9, -6, -5, -9, 12, 5, 8, 8], '#c08a4e');
    oval(c, -7, 1, 1.4, 1.4, '#dfe5e6');
    oval(c, 6, -4, 1.4, 1.4, '#dfe5e6');
    c.beginPath(); c.arc(1, 0, 6, 0, 7); c.strokeStyle = '#6f8790'; c.lineWidth = 2.6; c.stroke();
  });
}

function handle(c: Ctx) { line(c, [-9, 10, 7, -7], '#8a5a34', 3.6); }
export function toolSprite(tool: ToolId, fine = false): Sprite {
  return sprite(`tool-${tool}${fine ? '-edel' : ''}`, 32, 32, 16, 16, (c) => {
    if (tool === 'spear' || tool === 'glass') {
      line(c, [-12, 12, 6, -6], '#8a5a34', 3);
      if (tool === 'glass') { poly(c, [1, -8, 8, -14, 15, -15, 14, -8, 8, -1], '#3a2c58'); poly(c, [1, -8, 8, -14, 15, -15, 6, -6], '#a08be0'); }
      else poly(c, [3, -7, 13, -13, 7, -3], '#c7cbca');
      line(c, [3, -7, 7, -3], '#e8d48a', 3);
      return;
    }
    if (tool === 'board') {
      c.save(); c.rotate(0.62);
      const shape = () => { c.beginPath(); c.moveTo(0, -15); c.quadraticCurveTo(7, -7, 6, 8); c.quadraticCurveTo(5, 14, 0, 14); c.quadraticCurveTo(-5, 14, -6, 8); c.quadraticCurveTo(-7, -7, 0, -15); c.closePath(); };
      shape(); c.fillStyle = '#fff3d6'; c.fill(); c.save(); shape(); c.clip(); poly(c, [-9, 3, 9, -2, 9, 5, -9, 10], '#2fa7a4'); poly(c, [-9, -4, 9, -9, 9, -5, -9, 0], '#e4573d'); c.restore(); line(c, [0, -13, 0, 13], '#a8793c', 0.8);
      if (fine) for (const x of [-4, 4]) { oval(c, x, 14, 3, 3.4, '#8a5429'); oval(c, x - 0.8, 13, 1.1, 1, '#c08a50'); }
      c.restore();
      return;
    }
    if (tool === 'sling') {
      line(c, [0, 13, 0, 2], '#6b4528', 4.4);
      line(c, [0, 3, -8, -9], '#8a5a34', 4);
      line(c, [0, 3, 8, -9], '#8a5a34', 4);
      c.beginPath(); c.moveTo(-8, -9); c.quadraticCurveTo(0, 3, 8, -9); c.strokeStyle = '#e8d48a'; c.lineWidth = 1.8; c.stroke();
      oval(c, 0, -3.4, 3.4, 3, '#b7b8b1');
      if (fine) { oval(c, -5, -5.6, 2.6, 2.4, '#d5d9d6'); oval(c, 5, -5.6, 2.6, 2.4, '#d5d9d6'); line(c, [0, 10, 0, 5], '#e4573d', 4.8); }
      return;
    }
    handle(c);
    if (fine && tool === 'axe') { poly(c, [0, -10, 7, -16, 16, -5, 9, 2, 3, -3], '#c22f24'); poly(c, [7, -16, 16, -5, 13.6, -3.6, 5, -14], '#f0f3f1'); poly(c, [2, -8, 5, -11, 9, -4, 6, -1], '#ffd66e'); }
    else if (fine) { c.beginPath(); c.moveTo(-9, -12); c.quadraticCurveTo(10, -16, 13, 9); c.quadraticCurveTo(5, -4, -9, -12); c.fillStyle = '#e0a01e'; c.fill(); c.beginPath(); c.moveTo(-9, -12); c.quadraticCurveTo(8, -14, 12, 2); c.quadraticCurveTo(6, -8, -9, -12); c.fillStyle = '#ffe58a'; c.fill(); }
    else if (tool === 'axe') { poly(c, [1, -9, 7, -14, 14, -5, 9, 0, 4, -3], '#9aa3a8'); poly(c, [7, -14, 14, -5, 12, -4, 5, -12], '#d5d9d6'); }
    else { c.beginPath(); c.moveTo(-6, -11); c.quadraticCurveTo(9, -14, 12, 6); c.quadraticCurveTo(5, -4, -6, -11); c.fillStyle = '#b3babc'; c.fill(); }
    line(c, [3, -7, 7, -3], '#e8d48a', 2.4);
  });
}

export function itemSprite(item: Item): Sprite {
  if (item === 'wreck') return wreckSprite();
  return sprite(`item-${item}`, 32, 32, 16, 16, (c) => {
    if (item === 'nut') {
      oval(c, 0, 2, 10, 9.4, '#5a3318'); oval(c, -1.4, 0.6, 8, 7.4, '#8a5429'); oval(c, -3.6, -2.4, 3.6, 2.4, '#c08a50', -0.5);
      for (const [x, y] of [[1, 3], [5, 1.6], [3.4, 6]]) oval(c, x, y, 1.3, 1.3, '#2e180a');
      c.beginPath(); c.moveTo(1, -7); c.quadraticCurveTo(3, -13, 8, -11); c.strokeStyle = '#e9ddb8'; c.lineWidth = 1.8; c.stroke();
      oval(c, 8.4, -11.4, 2.6, 2.6, '#ff9a3c'); oval(c, 8.4, -11.4, 1.3, 1.3, '#fff3c9');
    } else if (item === 'wood') {
      for (const [x, y] of [[-3, 5], [3, -3]]) {
        c.save(); c.translate(x, y); c.rotate(-0.35);
        poly(c, [-9, -4, 9, -4, 9, 4, -9, 4], '#9b6a3c'); oval(c, 9, 0, 2.6, 4, '#e2b678'); oval(c, 9, 0, 1.2, 2, '#b98548'); oval(c, -9, 0, 2, 4, '#9b6a3c');
        c.restore();
      }
    } else if (item === 'hardwood') {
      c.save(); c.rotate(-0.35);
      poly(c, [-11, -7, 9, -7, 9, 7, -11, 7], '#6d2f2a'); poly(c, [-11, -7, 9, -7, 9, -3, -11, -3], '#8f4437');
      oval(c, 9, 0, 4, 7, '#e09a72'); oval(c, 9, 0, 2.4, 4.4, '#b9643f'); oval(c, 9, 0, 1, 1.8, '#e09a72');
      c.restore();
    } else if (item === 'obsidian') {
      poly(c, [-8, 10, -11, -1, -2, -12, 7, -7, 10, 7, 3, 11], '#2b2140'); poly(c, [-11, -1, -2, -12, 0, 2, -8, 10], '#6b57a0'); poly(c, [-2, -12, 7, -7, 0, 2], '#9a86d8');
    } else if (item === 'stone') {
      poly(c, [-11, 7, -9, -4, 0, -9, 9, -4, 11, 6, 0, 10], '#7d8286'); poly(c, [-9, -4, 0, -9, 9, -4, 1, 0], '#c2c4bd'); poly(c, [1, 0, 9, -4, 11, 6, 0, 10], '#5d6570');
    } else if (item === 'fiber') {
      for (const x of [-6, -2, 2, 6]) line(c, [x * 0.5, 11, x, -2, x * 1.6, -11], x % 4 ? '#b9b04c' : '#dccd70', 2.6);
      line(c, [-5, 4, 5, 4], '#8a5a34', 3);
    } else if (item === 'berry') {
      for (const [x, y] of [[-5, 3], [5, 4], [0, -4]]) { oval(c, x, y, 5.4, 5.4, '#c22f5b'); oval(c, x - 1.6, y - 1.8, 1.5, 1.5, '#ffc2d2'); }
      oval(c, 4, -10, 5, 2.6, '#4f9a50', -0.5);
    } else {
      oval(c, 1, 0, 11, 8, '#e4573d', -0.3); oval(c, 2, 0, 7.5, 5, '#ffd9c2', -0.3); line(c, [-3, 2, 5, -2], '#f0a184', 1.6);
      poly(c, [-9, 4, -14, 8, -10, 9], '#c23c2a');
    }
  });
}

export type DecorKind = 'curl' | 'starbloom' | 'shell' | 'star' | 'pebbles' | 'driftwood' | 'tuft' | 'drytuft' | 'daisy' | 'poppy' | 'orchid' | 'fern' | 'mushroom' | 'leaves' | 'bones' | 'glowcap' | 'bluetuft' | 'firelily' | 'steam';
/** Kleinkram für den Boden, siehe decor.ts. */
export function decorSprite(kind: DecorKind, v: number): Sprite {
  return sprite(`decor-${kind}${v}`, 28, 24, 14, 16, (c) => {
    const rng = dice(v + 101);
    const blades = (tones: string[], n: number, tall: number) => {
      for (let i = 0; i < n; i++) {
        const t = rng() - 0.5, h = tall * (0.6 + rng() * 0.5), x = t * 7;
        c.beginPath(); c.moveTo(x - 0.9, 2); c.quadraticCurveTo(x, -h * 0.6, x + t * 8, -h); c.quadraticCurveTo(x + 1.2, -h * 0.5, x + 0.9, 2);
        c.fillStyle = tones[i % tones.length]; c.fill();
      }
    };
    const flowers = (petal: string, eye: string, n: number) => {
      blades(['#4c8a3e', '#6aa548'], 5, 7);
      for (let f = 0; f < n; f++) {
        const x = -5 + f * 5 + rng() * 2, y = -4 - rng() * 6;
        line(c, [x * 0.5, 2, x, y], '#4c8a3e', 0.9);
        for (let i = 0; i < 5; i++) oval(c, x + Math.cos(i * 1.257) * 1.7, y + Math.sin(i * 1.257) * 1.5, 1.4, 1.2, petal);
        oval(c, x, y, 1, 0.9, eye);
      }
    };
    switch (kind) {
      case 'shell':
        c.beginPath(); c.arc(0, 1, 5, Math.PI, 0); c.quadraticCurveTo(0, 6, -5, 1); c.fillStyle = ['#f7d9c8', '#f4c4b0', '#fbf0dc'][v]; c.fill();
        for (let i = -2; i <= 2; i++) line(c, [0, 3, i * 1.9, -3.2 + Math.abs(i) * 0.8], '#c98d78', 0.6);
        break;
      case 'star':
        for (let i = 0; i < 5; i++) { const a = i * 1.257 - 1.57 + v; line(c, [0, 0, Math.cos(a) * 5.4, Math.sin(a) * 4.4], '#e8743f', 3); line(c, [0, -0.4, Math.cos(a) * 4.4, Math.sin(a) * 3.6 - 0.4], '#ffab6b', 0.9); }
        break;
      case 'pebbles':
        for (let i = 0; i < 4; i++) { const x = -6 + rng() * 12, y = -1 + rng() * 5, r = 1.2 + rng() * 1.7; oval(c, x, y, r * 1.3, r, ['#8b8c88', '#a3a196', '#767b80'][i % 3]); oval(c, x - r * 0.3, y - r * 0.35, r * 0.6, r * 0.35, '#cfccbd'); }
        break;
      case 'driftwood':
        line(c, [-9, 2, -2, 0, 8, -3], '#a48a68', 3.4); line(c, [-1, 0, 3, -6], '#a48a68', 2); line(c, [-8, 1.2, -2, -0.8, 7, -3.8], '#d2bd98', 1);
        break;
      case 'tuft': blades(['#5c9440', '#7fb24c', '#a3c95a', '#4c8240'], 9, 10); break;
      case 'drytuft': blades(['#8d7a48', '#b09a58', '#6b5e40'], 8, 9); break;
      case 'firelily':
        for (const [x, h] of [[-4, 9], [2, 12], [6, 7]].slice(v % 2)) {
          line(c, [x * 0.4, 3, x, 3 - h], '#5a3a34', 1.3);
          for (const s of [-1, 0, 1]) poly(c, [x - 1, 3 - h, x + s * 4 - 0.6, -h - 1.6, x + s * 4 + 0.8, -h - 0.4, x + 1, 3.4 - h], s ? '#ff6a3a' : '#ffb04a');
          oval(c, x, 2.4 - h, 1.1, 1.1, '#fff0a8');
        }
        break;
      case 'steam':
        // Spalte im Boden. Der Dampf darüber kommt aus dem Renderer.
        poly(c, [-10, 2, -5, -1, 0, 0, 6, -2, 11, 1, 5, 4, -1, 3, -6, 5], '#5a4a4c'); poly(c, [-7, 2, -4, 0.4, 0, 1.2, 6, -0.4, 8, 1, 4, 2.4, -1, 2, -5, 3.4], '#ff8a3c'); poly(c, [-4, 1.9, 0, 1.4, 5, 0.6, 3, 1.8, -1, 1.9], '#ffe08a');
        break;
      case 'daisy': flowers('#fffaf0', '#ffce4a', 3); break;
      case 'poppy': flowers(['#ff8a6a', '#f2688c', '#ffc34d'][v], '#fff3c9', 3); break;
      case 'orchid': flowers(['#d98ae6', '#ff9db8', '#8fb4ff'][v], '#fff3c9', 2); break;
      case 'fern':
        for (let k = 0; k < 5; k++) {
          const a = -2.7 + k * 0.56, l = 8 + rng() * 3;
          for (let i = 1; i < 7; i++) { const t = i / 7, x = Math.cos(a) * l * t, y = Math.sin(a) * l * t * 0.9 + 3 * t * t; for (const s of [-1, 1]) line(c, [x, y, x + Math.cos(a + s) * 2.6 * (1.1 - t), y + Math.sin(a + s) * 2.6 * (1.1 - t)], k % 2 ? '#3f8a4c' : '#5aa653', 1.1); }
        }
        break;
      case 'mushroom':
        for (const [x, y, r] of [[-3, 0, 3.4], [3, 2, 2.6]]) { line(c, [x, y + 1.5, x, y - 2], '#f3e6cb', r * 0.6); c.beginPath(); c.ellipse(x, y - 2, r, r * 0.9, 0, Math.PI, 0); c.fillStyle = ['#e4573d', '#d08a3c', '#8f6fc0'][v]; c.fill(); oval(c, x - 1, y - 3.4, 0.7, 0.5, '#fff3dc'); }
        break;
      case 'glowcap':
        for (const [x, y, r] of [[-4, 1, 3.6], [2.4, -1, 4.6], [6.6, 3, 2.8]]) mushroom(c, x, y + 2, r * 1.7, r, GLOW_CAPS[v], v);
        break;
      case 'curl':
        // Eingerollte Farne, die Schnecke leuchtet.
        for (const [x, l, s] of [[-4, 9, -1], [1, 13, 1], [5, 7, 1]]) {
          c.beginPath(); c.moveTo(x, 4); c.quadraticCurveTo(x - s * 2, 4 - l * 0.6, x, 4 - l);
          for (let t = 0; t < 7; t += 0.5) { const r = 2.7 * (1 - t / 8); c.lineTo(x + s * (2.7 - Math.cos(t) * r), 4 - l - Math.sin(t) * r); }
          c.strokeStyle = GLOW_CAPS[v][1]; c.lineWidth = 1.7; c.stroke(); c.strokeStyle = GLOW_CAPS[v][3]; c.lineWidth = 0.6; c.stroke();
        }
        break;
      case 'starbloom': flowers(['#c9fff0', '#e6c9ff', '#cfe4ff'][v], '#ffe58a', 3); break;
      case 'bluetuft': blades(['#1f5f68', '#2f8582', '#63b8a0', '#8f8fd8'], 7, 9); break;
      case 'leaves':
        for (let i = 0; i < 4; i++) oval(c, -7 + rng() * 14, -2 + rng() * 6, 2.3, 1.1, ['#b5803c', '#8f9a3c', '#c9a14a'][i % 3], rng() * 3);
        break;
      case 'bones':
        line(c, [-6, 2, 5, -2], '#e6dcc4', 1.7); for (const [x, y] of [[-6.4, 1], [-5.8, 3], [4.8, -3], [5.6, -1.2]]) oval(c, x, y, 1.3, 1.3, '#f3ead2');
        break;
    }
  });
}

/** Drehbares Rohr der Kokoskanone, zeigt nach rechts. */
export function barrelSprite(): Sprite {
  return sprite('barrel', 48, 30, 16, 15, (c) => {
    poly(c, [-9, -6, 22, -5, 22, 5, -9, 6], '#8f9b45'); poly(c, [-9, -6, 22, -5, 22, -2, -9, -2.4], '#c3cf6a'); poly(c, [-9, 2.6, 22, 2, 22, 5, -9, 6], '#66702f');
    for (const x of [-3, 6, 15]) line(c, [x, -5.6, x, 5.6], '#5a632a', 1.4);
    oval(c, 22, 0, 2.4, 5, '#2d3319'); oval(c, -9, 0, 3.4, 6, '#a7b356');
    line(c, [-2, -6, -2, 6], '#d9c07a', 2.6); line(c, [10, -5.4, 10, 5.4], '#d9c07a', 2.6);
  });
}

/** Kleine Bilder der Souvenirs. */
export function perkSprite(id: PerkId): Sprite {
  return sprite(`perk-${id}`, 40, 40, 20, 20, (c) => {
    const ring = (x: number, y: number, r: number, col: string, w: number) => { c.beginPath(); c.arc(x, y, r, 0, 7); c.strokeStyle = col; c.lineWidth = w; c.stroke(); };
    const box = (x: number, y: number, w: number, h: number, r: number, col: string) => { c.beginPath(); c.roundRect(x, y, w, h, r); c.fillStyle = col; c.fill(); };
    switch (id) {
      case 'flipflops': for (const x of [-7, 7]) { oval(c, x, 1, 5.8, 13, '#2fa7a4'); oval(c, x, 0, 4.6, 11.4, '#7fdcd2'); line(c, [x - 4, 2, x, -5, x + 4, 2], '#e4573d', 2.2); } break;
      case 'sunscreen': box(-7, -9, 14, 24, 4, '#ff9a3c'); box(-7, -9, 5, 24, 3, '#ffbf72'); box(-4, -16, 8, 7, 2, '#fff3d6'); oval(c, 0, 3, 5, 5, '#ffe58a'); for (let i = 0; i < 8; i++) line(c, [Math.cos(i * 0.785) * 6, 3 + Math.sin(i * 0.785) * 6, Math.cos(i * 0.785) * 7.6, 3 + Math.sin(i * 0.785) * 7.6], '#fff3d6', 1.2); break;
      case 'buffet': c.save(); c.scale(1, 0.62); ring(0, 2, 13, '#b3263a', 9); ring(0, 0, 13, '#e4573d', 6); c.restore(); box(-5, 3, 10, 9, 2, '#ffd66e'); line(c, [-2, 7.5, 2, 7.5], '#8a5a1a', 1.4); break;
      case 'gym': line(c, [-10, 4, 10, -4], '#c7cbca', 3.4); for (const s of [-1, 1]) { line(c, [s * 9 - 2.4, -s * 3.6 - 6, s * 9 + 2.4, -s * 3.6 + 6], '#35557c', 6); line(c, [s * 13 - 1.8, -s * 5.2 - 4, s * 13 + 1.8, -s * 5.2 + 4], '#1e3553', 4.4); } break;
      case 'lounger': poly(c, [-13, -8, 9, -13, 14, 8, -8, 13], '#eaf6f4'); for (const t of [0.12, 0.42, 0.72]) poly(c, [-13 + 22 * t, -8 - 5 * t, -13 + 22 * (t + 0.15), -8 - 5 * (t + 0.15), -8 + 22 * (t + 0.15), 13 - 5 * (t + 0.15), -8 + 22 * t, 13 - 5 * t], '#ff8ba0'); break;
      case 'magnet': c.beginPath(); c.arc(0, 0, 9, 0, Math.PI, true); c.lineTo(-9, 10); c.moveTo(9, 0); c.lineTo(9, 10); c.lineCap = 'butt'; c.strokeStyle = '#e4573d'; c.lineWidth = 7; c.stroke(); for (const x of [-9, 9]) box(x - 3.5, 7, 7, 6, 0.5, '#e6ecef'); c.lineCap = 'round'; break;
      case 'craft': box(-13, -10, 26, 19, 2, '#fbf1da'); for (const y of [-5, -1]) line(c, [-8, y, 8, y], '#a68f70', 1.6); oval(c, 7, 6, 4.6, 4.6, '#e4573d'); poly(c, [4, 9, 10, 9, 10, 16, 7, 13.4, 4, 16], '#b3263a'); break;
      case 'tape': c.save(); c.rotate(-0.3); ring(0, 0, 9.5, '#8d949a', 8); ring(0, 0, 11, '#c2c4bd', 3.4); ring(0, 0, 6, '#b98548', 2.4); poly(c, [2, 9, 15, 9, 14, 14, 0, 14], '#aeb4b6'); c.restore(); break;
      case 'urchin': for (let i = 0; i < 16; i++) { const a = i * 0.3927; line(c, [Math.cos(a) * 5, Math.sin(a) * 5, Math.cos(a) * (i % 2 ? 15 : 12), Math.sin(a) * (i % 2 ? 15 : 12)], i % 3 ? '#4b2f6b' : '#7a54a8', 2.2); } oval(c, 0, 0, 8, 7.6, '#5d3d85'); oval(c, -2.4, -2.6, 2.6, 2, '#a07fd0'); break;
      case 'floaties': for (const [x, y] of [[-6, 3], [7, -3]]) { oval(c, x, y, 8, 9.5, '#ff9a3c', 0.3); oval(c, x - 2, y - 2.6, 4, 4.6, '#ffc987', 0.3); oval(c, x + 1, y + 1, 2.8, 4.4, '#b5561c', 0.3); } break;
      case 'energy': box(-7, -13, 14, 27, 3, '#3f7fc0'); box(-7, -13, 5, 27, 3, '#7fb4ea'); oval(c, 0, -13, 7, 2.2, '#e6ecef'); poly(c, [2, -8, -5, 2, -0.6, 2, -2, 10, 5, -1, 0.8, -1], '#ffe04a'); break;
      case 'fan': line(c, [-13, 13, 3, -3], '#8a5a34', 3.8); c.save(); c.translate(8, -8); c.rotate(0.785); oval(c, 0, 0, 6.4, 10.5, '#d29a58'); oval(c, -1.6, -1, 3, 8, '#edc48a'); line(c, [-5, 2, 5, 2], '#e4573d', 2.4); c.restore(); break;
      case 'lighter': box(-6, -4, 12, 19, 2.6, '#e4573d'); box(-6, -4, 4, 19, 2, '#ff8f75'); box(-5, -8, 10, 4.6, 1, '#c7cbca'); c.beginPath(); c.moveTo(0, -20); c.quadraticCurveTo(6, -12, 0, -8.6); c.quadraticCurveTo(-6, -12, 0, -20); c.fillStyle = '#ffb53c'; c.fill(); oval(c, 0, -11, 1.7, 2.6, '#fff3c9'); break;
      case 'frisbee': oval(c, 0, 3, 15, 8.5, '#b3263a', -0.25); oval(c, 0, 0, 15, 8.5, '#e4573d', -0.25); oval(c, -0.6, -0.8, 10, 5.4, '#ffd66e', -0.25); oval(c, -1, -1.2, 5, 2.6, '#e4573d', -0.25); break;
      case 'flash': box(-13, -6, 26, 18, 3, '#3a4756'); box(-13, -6, 26, 6, 3, '#5f7183'); box(-5, -13, 12, 8, 2, '#fff3d6'); oval(c, 0, 4, 6.4, 6.4, '#1d2630'); oval(c, 0, 4, 4.4, 4.4, '#5fc4d8'); oval(c, -1.4, 2.4, 1.5, 1.5, '#eafcf4'); for (let i = 0; i < 5; i++) line(c, [1 + Math.cos(-2.6 + i * 0.52) * 9, -10 + Math.sin(-2.6 + i * 0.52) * 7, 1 + Math.cos(-2.6 + i * 0.52) * 13, -10 + Math.sin(-2.6 + i * 0.52) * 10], '#ffe04a', 1.8); break;
      case 'chili': box(-6, -6, 12, 21, 3.4, '#b3263a'); box(-6, -6, 4.4, 21, 3, '#e4573d'); box(-3, -13, 6, 8, 1.4, '#b3263a'); box(-4, -16, 8, 4.6, 1.6, '#3f8a4c'); box(-6, 0, 12, 9, 0, '#fff3d6'); c.beginPath(); c.moveTo(0, 0.6); c.quadraticCurveTo(4, 5, 0, 8.4); c.quadraticCurveTo(-4, 5, 0, 0.6); c.fillStyle = '#ff7a2c'; c.fill(); break;
      case 'pool': c.save(); c.rotate(-0.12); box(-14, -10, 28, 20, 2.5, '#5fc4d8'); box(-14, -10, 28, 6, 2.5, '#2b7d9e'); for (let i = 0; i < 10; i++) { const x = -10 + (i % 5) * 5, y = 0 + (i > 4 ? 5.4 : 0); oval(c, x, y, 1.8, 1.8, i < 3 ? '#e4573d' : '#eafcf4'); } line(c, [-10, -7, 4, -7], '#eafcf4', 1.6); c.restore(); break;
      case 'stopwatch': box(-2.4, -17, 4.8, 6, 1, '#c7cbca'); line(c, [8, -10, 11, -13], '#c7cbca', 3); oval(c, 0, 2, 13, 13, '#d8a23a'); oval(c, 0, 2, 10.4, 10.4, '#fff8e4'); for (let i = 0; i < 12; i++) line(c, [Math.cos(i * 0.5236) * 8, 2 + Math.sin(i * 0.5236) * 8, Math.cos(i * 0.5236) * 9.4, 2 + Math.sin(i * 0.5236) * 9.4], '#59636d', 0.9); line(c, [0, 2, 5, -4], '#e4573d', 1.8); oval(c, 0, 2, 1.7, 1.7, '#1d2630'); break;
      case 'insurance': c.beginPath(); c.moveTo(0, -15); c.quadraticCurveTo(7, -10, 13, -10); c.quadraticCurveTo(13, 8, 0, 16); c.quadraticCurveTo(-13, 8, -13, -10); c.quadraticCurveTo(-7, -10, 0, -15); c.fillStyle = '#2f8582'; c.fill(); c.save(); c.clip(); c.fillStyle = '#5fc0ae'; c.fillRect(-14, -16, 14, 34); c.restore(); line(c, [-5, 0, -1, 5, 6.4, -5], '#fff8e4', 3.2); break;
      case 'service': oval(c, 0, 10, 15, 3.4, '#aeb4b6'); c.beginPath(); c.arc(0, 8, 12.5, Math.PI, 0); c.closePath(); c.fillStyle = '#d8a23a'; c.fill(); c.beginPath(); c.arc(-3, 7, 8, Math.PI, -0.9); c.strokeStyle = '#ffe58a'; c.lineWidth = 2; c.stroke(); oval(c, 0, -5.6, 2.6, 2.4, '#ffe58a'); line(c, [-13, -7, -10, -4], '#fff3d6', 1.8); line(c, [13, -7, 10, -4], '#fff3d6', 1.8); break;
      case 'snorkel': line(c, [11, 6, 12, -6, 11, -16], '#1f6b8f', 5); line(c, [11, 6, 12, -6, 11, -16], '#5fc4d8', 2.6); line(c, [11, -14, 11, -16.6], '#ff7a55', 4); box(-14, -5, 23, 15, 5, '#ff7a55'); box(-11.4, -2.4, 17.8, 9.6, 3, '#9fe8f5'); line(c, [-8, 4, -4, -1], '#ffffff', 2); line(c, [-1, 7, -4, 11], '#ff7a55', 2.4); break;
      case 'shell': c.beginPath(); c.arc(0, 4, 13, Math.PI, 0); c.quadraticCurveTo(4, 13, 0, 13); c.quadraticCurveTo(-4, 13, -13, 4); c.fillStyle = '#ffb3a0'; c.fill(); for (let i = -3; i <= 3; i++) line(c, [0, 12, i * 3.7, -7.6 + Math.abs(i) * 1.9], i % 2 ? '#fff0dc' : '#e07f70', 1.7); oval(c, 0, 12, 3.4, 2.4, '#e07f70'); break;
    }
  });
}

/** Zeichnet mit Wiegen im Wind: sway verschiebt die Spitze waagerecht, in Feldern. */
export function drawSwaying(c: Ctx, s: Sprite, x: number, y: number, unit: number, flip: boolean, sway: number, over?: Sprite) {
  const k = unit / U;
  c.save();
  c.transform(flip ? -1 : 1, 0, (-sway * U) / s.ay, 1, x, y);
  c.drawImage(s.image, -s.ax * k, -s.ay * k, s.w * k, s.h * k);
  if (over) c.drawImage(over.image, -over.ax * k, -over.ay * k, over.w * k, over.h * k);
  c.restore();
}

/** Schlagschatten: der Umriss, vom Fußpunkt aus auf den Boden gelegt. */
export function drawCast(c: Ctx, s: Sprite, x: number, y: number, unit: number, flip: boolean, lean: number, length: number) {
  if (!s.cast) return;
  const k = unit / U;
  c.save();
  c.transform(flip ? -1 : 1, 0, -lean, length, x, y);
  c.drawImage(s.cast, -s.ax * k, -s.ay * k, s.w * k, s.h * k);
  c.restore();
}

let ink: [HTMLCanvasElement, Ctx, HTMLCanvasElement, Ctx] | null = null;
/**
 * Bewegte Figuren bekommen dieselbe Kontur und dasselbe Licht wie die gemerkten Bilder.
 * paint zeichnet mit dem Fußpunkt bei 0, 0 in Feldgröße unit.
 */
export function inked(c: Ctx, x: number, y: number, unit: number, reach: number, paint: (c: Ctx) => void) {
  const size = Math.ceil(unit * reach * 2), w = unit * 0.028;
  ink ??= [...layer(8, 8), ...layer(8, 8)] as [HTMLCanvasElement, Ctx, HTMLCanvasElement, Ctx];
  const [a, ac, b, bc] = ink;
  // Rand, damit die verschobene Kontur nicht aus dem Bild läuft.
  if (a.width < size + 8) for (const q of [a, b]) q.width = q.height = size + 8;
  for (const q of [ac, bc]) { q.setTransform(1, 0, 0, 1, 0, 0); q.globalCompositeOperation = 'source-over'; q.clearRect(0, 0, a.width, a.height); }
  ac.save();
  ac.translate(size / 2, size * 0.72);
  paint(ac);
  ac.restore();
  ac.globalCompositeOperation = 'source-atop';
  const light = ac.createLinearGradient(size * 0.36, size * 0.3, size * 0.66, size * 0.76);
  light.addColorStop(0, 'rgba(255,246,206,.26)'); light.addColorStop(0.5, 'rgba(255,240,200,0)'); light.addColorStop(1, 'rgba(22,24,62,.3)');
  ac.fillStyle = light;
  ac.fillRect(0, 0, size, size);
  for (let i = 0; i < 8; i++) bc.drawImage(a, 0, 0, size, size, Math.cos(i * 0.785) * w, Math.sin(i * 0.785) * w, size, size);
  bc.globalCompositeOperation = 'source-in';
  bc.fillStyle = '#1d2630';
  bc.fillRect(0, 0, size, size);
  const px = Math.round(x - size / 2), py = Math.round(y - size * 0.72);
  c.save();
  c.globalAlpha *= 0.75;
  c.drawImage(b, 0, 0, size, size, px, py, size, size);
  c.restore();
  c.drawImage(a, 0, 0, size, size, px, py, size, size);
}

const poses = new Map<string, HTMLCanvasElement>();
let posePixels = 0;
/** Wie inked, aber gemerkt: gleiche Haltung, gleiches Bild. Für Figuren, die in großer Zahl kommen. */
export function inkedPose(c: Ctx, x: number, y: number, unit: number, reach: number, key: string, paint: (c: Ctx) => void) {
  const size = Math.ceil(unit * reach * 2), full = `${key}|${size}`;
  let img = poses.get(full);
  if (!img) {
    if (posePixels > 2e7) { poses.clear(); posePixels = 0; }
    const [canvas, q] = layer(8, 8);
    canvas.width = canvas.height = size + 8;
    q.setTransform(1, 0, 0, 1, 0, 0);
    inked(q, size / 2, size * 0.72, unit, reach, paint);
    poses.set(full, (img = canvas));
    posePixels += (size + 8) ** 2;
  }
  c.drawImage(img, Math.round(x - size / 2), Math.round(y - size * 0.72));
}

export function draw(c: Ctx, s: Sprite, x: number, y: number, unit: number, flip = false) {
  const k = unit / U;
  if (!flip) c.drawImage(s.image, x - s.ax * k, y - s.ay * k, s.w * k, s.h * k);
  else {
    c.save();
    c.translate(x, y);
    c.scale(-1, 1);
    c.drawImage(s.image, -s.ax * k, -s.ay * k, s.w * k, s.h * k);
    c.restore();
  }
}

/** Treibender Liegestuhl mit reserviertem Handtuch. */
export const chairSprite = (v: number) => sprite(`liege${v}`, 60, 44, 30, 28, (c) => {
  const [a, b] = [['#e4573d', '#fff6e2'], ['#2fa7a4', '#fff6e2'], ['#f2b64a', '#fff6e2']][v % 3];
  poly(c, [-24, 2, 14, 6, 24, 0, -14, -5], '#8a5a34'); poly(c, [-22, 0, 14, 4, 22, -1, -14, -6], '#d9ac74');
  poly(c, [10, 4, 22, -1, 27, -17, 15, -13], '#c69355');
  // Handtuch: über Sitz und Lehne.
  for (let i = 0; i < 5; i++) { const t = i / 5, u = (i + 1) / 5; poly(c, [-16 + t * 28, -1 + t * 4, -16 + u * 28, -1 + u * 4, -8 + u * 28, -5.6 + u * 4, -8 + t * 28, -5.6 + t * 4], i % 2 ? a : b); }
  poly(c, [12, 2, 20, -1.5, 25, -15, 17, -12], a); line(c, [15, -4, 22, -7.4], b, 2); line(c, [16.4, -8.6, 23.4, -11.6], b, 2);
  line(c, [-20, 1, -21, 6], '#8a5a34', 2.4); line(c, [12, 5, 11, 9], '#8a5a34', 2.4);
});
/** Rückenflosse, die Welle davor malt die Überfahrt. */
export const finSprite = () => sprite('flosse', 44, 40, 22, 32, (c) => {
  c.beginPath(); c.moveTo(-13, 2); c.quadraticCurveTo(-8, -20, 9, -25); c.quadraticCurveTo(5, -12, 13, 2); c.closePath(); c.fillStyle = '#55707f'; c.fill();
  c.beginPath(); c.moveTo(-9, 2); c.quadraticCurveTo(-5, -15, 6, -21); c.quadraticCurveTo(-1, -10, 1, 2); c.closePath(); c.fillStyle = '#86a2af'; c.fill();
  line(c, [5, -6, 10, -7], '#3d5562', 1.6); line(c, [5, -2, 11, -3], '#3d5562', 1.6);
});
