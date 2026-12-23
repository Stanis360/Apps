import type Phaser from 'phaser';

/** Malwerkzeuge für die Grafik: alles entsteht beim Start im Browser, ohne Bilddateien. */
export type C = CanvasRenderingContext2D;
export const INK = 0x150d20;
const TAU = Math.PI * 2;

export const css = (n: number, a = 1) => `rgba(${n >> 16},${(n >> 8) & 255},${n & 255},${a})`;
export function mix(a: number, b: number, t: number): number {
  const m = (s: number) => Math.round(((a >> s) & 255) + (((b >> s) & 255) - ((a >> s) & 255)) * t) << s;
  return m(16) | m(8) | m(0);
}
export const light = (n: number, t: number) => mix(n, 0xfff6e0, t);
export const dark = (n: number, t: number) => mix(n, 0x120820, t);

/** Fester Zufall aus zwei Koordinaten: gleiche Stelle, gleiches Bild. */
export function hash(x: number, y: number, s = 0): number {
  let h = Math.imul(x | 0, 374761393) ^ Math.imul(y | 0, 668265263) ^ Math.imul(s | 0, 2147483629);
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  return ((h ^ (h >>> 16)) >>> 0) / 4294967296;
}

export function canvas(w: number, h: number): [HTMLCanvasElement, C] {
  const c = document.createElement('canvas');
  c.width = w;
  c.height = h;
  return [c, c.getContext('2d')!];
}

/** Legt eine Textur an, bei mehreren Bildern nebeneinander als Einzelbilder 0, 1, 2 … (0 ist das Standardbild). */
export function paintTex(tm: Phaser.Textures.TextureManager, key: string, w: number, h: number, draw: (g: C, i: number) => void, frames = 1): void {
  if (tm.exists(key)) return;
  const t = tm.createCanvas(key, w * frames, h)!;
  const g = t.getContext();
  for (let i = 0; i < frames; i++) {
    g.save();
    g.translate(w * i, 0);
    g.beginPath();
    g.rect(0, 0, w, h);
    g.clip();
    g.lineCap = g.lineJoin = 'round';
    draw(g, i);
    g.restore();
    if (frames > 1) t.add(i, 0, w * i, 0, w, h);
  }
  t.refresh();
}

// ---- Formen ----

export function el(x: number, y: number, rx: number, ry = rx, rot = 0): Path2D {
  const p = new Path2D();
  p.ellipse(x, y, rx, ry, rot, 0, TAU);
  return p;
}
export function rr(x: number, y: number, w: number, h: number, r: number): Path2D {
  const p = new Path2D();
  p.roundRect(x, y, w, h, r);
  return p;
}
export function poly(...q: number[]): Path2D {
  const p = new Path2D();
  for (let i = 0; i < q.length; i += 2) i ? p.lineTo(q[i], q[i + 1]) : p.moveTo(q[i], q[i + 1]);
  p.closePath();
  return p;
}

let grainTile: HTMLCanvasElement | null = null;
/** Feines Korn, damit Flächen nicht glatt wirken. */
function grain(): HTMLCanvasElement {
  if (grainTile) return grainTile;
  const [c, g] = canvas(128, 128);
  for (let i = 0; i < 900; i++) {
    g.fillStyle = hash(i, 5) < 0.5 ? 'rgba(255,255,255,.22)' : 'rgba(0,0,0,.26)';
    const r = 0.5 + hash(i, 9) * 1.4;
    g.beginPath();
    g.ellipse(hash(i, 1) * 128, hash(i, 2) * 128, r * 1.6, r, hash(i, 3) * 3, 0, TAU);
    g.fill();
  }
  return (grainTile = c);
}

export interface VolOpts { /** Richtung des Lichts; [0, 0] für Bilder, die sich drehen. */ l?: [number, number]; line?: number; rough?: number; ink?: number }

/** Rundes Volumen: dunkler Rand, Licht, Schatten, Korn. */
export function vol(g: C, p: Path2D, color: number, x: number, y: number, r: number, o: VolOpts = {}): void {
  const [lx, ly] = o.l ?? [-0.35, -0.45], line = o.line ?? 2;
  if (line > 0) {
    g.strokeStyle = css(o.ink ?? INK);
    g.lineWidth = line * 2;
    g.stroke(p);
  }
  const f = g.createRadialGradient(x + lx * r, y + ly * r, 0, x, y, r * 1.12);
  f.addColorStop(0, css(light(color, 0.42)));
  f.addColorStop(0.42, css(color));
  f.addColorStop(1, css(dark(color, 0.52)));
  g.fillStyle = f;
  g.fill(p);
  const k = o.rough ?? 0.5;
  if (k > 0) {
    g.save();
    g.clip(p);
    g.globalAlpha = k;
    g.drawImage(grain(), x - 64, y - 64);
    g.restore();
  }
}

/** Metallplatte: Verlauf von oben nach unten, helle Kante, dunkler Rand. */
export function plate(g: C, x: number, y: number, w: number, h: number, r: number, color: number, line = 2): void {
  const p = rr(x, y, w, h, r);
  if (line > 0) {
    g.strokeStyle = css(INK);
    g.lineWidth = line * 2;
    g.stroke(p);
  }
  const f = g.createLinearGradient(x, y, x + w * 0.3, y + h);
  f.addColorStop(0, css(light(color, 0.3)));
  f.addColorStop(0.5, css(color));
  f.addColorStop(1, css(dark(color, 0.45)));
  g.fillStyle = f;
  g.fill(p);
  g.save();
  g.clip(p);
  g.globalAlpha = 0.45;
  g.drawImage(grain(), x - 10, y - 10);
  g.globalAlpha = 1;
  g.strokeStyle = css(0xffffff, 0.35);
  g.lineWidth = 1.5;
  g.stroke(rr(x + 0.8, y + 0.8, w, h + 4, r));
  g.restore();
}

export function fill(g: C, p: Path2D, color: number, a = 1): void {
  g.fillStyle = css(color, a);
  g.fill(p);
}
export function line(g: C, color: number, w: number, q: number[], a = 1): void {
  g.strokeStyle = css(color, a);
  g.lineWidth = w;
  g.beginPath();
  for (let i = 0; i < q.length; i += 2) i ? g.lineTo(q[i], q[i + 1]) : g.moveTo(q[i], q[i + 1]);
  g.stroke();
}
/** Linie mit dunklem Rand (Beine, Rohre, Fühler). */
export function limb(g: C, color: number, w: number, q: number[], edge = 1.6): void {
  line(g, INK, w + edge * 2, q);
  line(g, color, w, q);
}
/** Weiches Leuchten. */
export function glow(g: C, x: number, y: number, r: number, color: number, a = 0.7): void {
  const f = g.createRadialGradient(x, y, 0, x, y, r);
  f.addColorStop(0, css(color, a));
  f.addColorStop(0.45, css(color, a * 0.35));
  f.addColorStop(1, css(color, 0));
  g.save();
  g.globalCompositeOperation = 'lighter';
  g.fillStyle = f;
  g.fillRect(x - r, y - r, r * 2, r * 2);
  g.restore();
}
/** Glanzfleck. */
export function gloss(g: C, x: number, y: number, rx: number, ry: number, a = 0.55, rot = -0.5): void {
  fill(g, el(x, y, rx, ry, rot), 0xffffff, a);
}
/** Kristallzacke von der Basis (x, y) zur Spitze, mit heller und dunkler Seite. */
export function shard(g: C, x: number, y: number, h: number, w: number, tilt: number, color: number, ln = 1.8): void {
  const tx = x + Math.sin(tilt) * h, ty = y - Math.cos(tilt) * h, nx = Math.cos(tilt) * w, ny = Math.sin(tilt) * w;
  const mx = x + Math.sin(tilt) * h * 0.72, my = y - Math.cos(tilt) * h * 0.72;
  const all = [x - nx, y - ny, mx - nx, my - ny, tx, ty, mx + nx, my + ny, x + nx, y + ny];
  if (ln > 0) line(g, INK, ln * 2, [...all, all[0], all[1]]);
  const q = nx * 0.15, r = ny * 0.15;
  fill(g, poly(x - nx, y - ny, mx - nx, my - ny, tx, ty, mx - q, my - r, x - q, y - r), light(color, 0.45));
  fill(g, poly(x + nx, y + ny, mx + nx, my + ny, tx, ty, mx - q, my - r, x - q, y - r), dark(color, 0.25));
  line(g, 0xffffff, 0.9, [x - nx * 0.6, y - ny * 0.6 - h * 0.1, mx - nx * 0.6, my - ny * 0.6], 0.75);
}
