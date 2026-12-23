import type { Line, Shoal } from '../logic/fishing';
import { FISHING } from '../logic/fishing';

type Ctx = CanvasRenderingContext2D;
type Map2 = (v: number) => number;

/** Fischschatten, die im Kreis ziehen. Ab und zu springt einer. */
export function drawShoal(c: Ctx, s: Shoal, X: Map2, Y: Map2, u: number, t: number, busy: boolean) {
  const cx = X(s.x), cy = Y(s.y);
  for (const o of [0, 0.5]) {
    const k = (t * 0.45 + o) % 1;
    c.strokeStyle = `rgba(236,252,246,${0.55 * (1 - k)})`; c.lineWidth = u * 0.045;
    c.beginPath(); c.ellipse(cx, cy, u * (0.35 + k * 0.75), u * (0.2 + k * 0.46), 0, 0, 7); c.stroke();
  }
  const n = s.left * 2;
  for (let i = 0; i < n; i++) {
    const a = t * (0.9 + (i % 3) * 0.12) + (i / n) * 6.283, r = 0.42 + (i % 3) * 0.17, big = i === 0 ? 1.5 : 1;
    const x = cx + Math.cos(a) * r * u, y = cy + Math.sin(a) * r * 0.62 * u, dir = Math.atan2(Math.cos(a) * 0.62, -Math.sin(a)), wag = Math.sin(t * 9 + i * 2) * 0.35;
    c.save(); c.translate(x, y); c.rotate(dir); c.scale(big, big);
    c.fillStyle = 'rgba(12,54,74,.62)';
    c.beginPath(); c.ellipse(0, 0, u * 0.17, u * 0.072, 0, 0, 7); c.fill();
    c.beginPath(); c.moveTo(-u * 0.13, 0); c.lineTo(-u * 0.26, u * (0.08 + wag * 0.1)); c.lineTo(-u * 0.26, u * (-0.08 + wag * 0.1)); c.fill();
    c.restore();
  }
  // Der Springer verrät den Schwarm schon von Weitem. Wer angelt, hat Ruhe davor.
  const hop = (t + s.x * 1.7) % 3.4;
  if (busy || hop > 0.75) return;
  const k = hop / 0.75, side = Math.floor((t + s.x * 1.7) / 3.4) % 2 ? 1 : -1, x = cx + (k - 0.5) * u * 1.1 * side, y = cy - Math.sin(k * Math.PI) * u * 0.8;
  c.save(); c.translate(x, y); c.scale(side, 1); c.rotate(-0.95 + k * 1.9);
  c.fillStyle = '#1d2f3c'; c.beginPath(); c.ellipse(0, 0, u * 0.235, u * 0.125, 0, 0, 7); c.fill();
  c.beginPath(); c.moveTo(-u * 0.14, 0); c.lineTo(-u * 0.37, u * 0.15); c.lineTo(-u * 0.37, -u * 0.15); c.fill();
  c.fillStyle = '#8fd0dc'; c.beginPath(); c.ellipse(0, 0, u * 0.2, u * 0.09, 0, 0, 7); c.fill();
  c.beginPath(); c.moveTo(-u * 0.15, 0); c.lineTo(-u * 0.33, u * 0.1); c.lineTo(-u * 0.33, -u * 0.1); c.fill();
  c.fillStyle = '#eefcff'; c.beginPath(); c.ellipse(u * 0.02, u * 0.035, u * 0.15, u * 0.045, 0, 0, 7); c.fill();
  c.fillStyle = '#1d2f3c'; c.beginPath(); c.arc(u * 0.12, -u * 0.02, u * 0.022, 0, 7); c.fill();
  c.restore();
}

/** Rute, Schnur und Schwimmer. px und py sind die Füße des Spielers auf dem Bildschirm. */
export function drawRod(c: Ctx, line: Line, px: number, py: number, X: Map2, Y: Map2, u: number, time: number) {
  const bx = X(line.x), by = Y(line.y), a = Math.atan2(by - py, bx - px), bite = !!line.bit, pull = bite ? Math.sin(time * 38) * 0.05 : 0;
  const hx = px + Math.cos(a) * u * 0.34, hy = py - u * 0.42 + Math.sin(a) * u * 0.24;
  // Zeigt die Rute genau auf den Betrachter oder von ihm weg, kippt sie zur Seite, sonst sähe man sie nicht.
  const lean = (Math.cos(a) < 0 ? -1 : 1) * (1 - Math.abs(Math.cos(a))) * 0.55;
  const tx = hx + (Math.cos(a) * (bite ? 1.1 : 0.95) + lean) * u, ty = hy + Math.sin(a) * u * 0.5 - u * (bite ? 0.42 : 0.72) + pull * u;
  const stroke = (color: string, w: number) => { c.strokeStyle = color; c.lineWidth = w; c.beginPath(); c.moveTo(hx - Math.cos(a) * u * 0.16, hy + u * 0.1); c.quadraticCurveTo((hx + tx) / 2, (hy + ty) / 2 - u * (bite ? 0.3 : 0.12), tx, ty); c.stroke(); };
  c.lineCap = 'round';
  stroke('#1d2630', u * 0.12); stroke('#c98d4a', u * 0.065);
  // Beim Auswerfen fliegt der Schwimmer erst einmal im Bogen.
  const fly = Math.min(1, (time - line.castAt) / 0.35), fx = tx + (bx - tx) * fly, wave = Math.sin(time * 3) * 0.03, dip = bite ? 0.12 + Math.sin(time * 26) * 0.05 : 0;
  const fy = ty + (by - ty) * fly - Math.sin(fly * Math.PI) * u * 0.7 + (fly < 1 ? 0 : (wave + dip) * u);
  c.strokeStyle = 'rgba(255,255,255,.8)'; c.lineWidth = Math.max(1, u * 0.02);
  c.beginPath(); c.moveTo(tx, ty); c.quadraticCurveTo((tx + fx) / 2, Math.max(ty, fy) + u * (bite ? 0 : 0.18), fx, fy - u * 0.12); c.stroke();
  if (fly >= 1) {
    const k = (time * (bite ? 3 : 0.8)) % 1;
    c.strokeStyle = `rgba(240,253,248,${(bite ? 0.95 : 0.55) * (1 - k)})`; c.lineWidth = u * 0.05;
    c.beginPath(); c.ellipse(bx, by + u * 0.03, u * (0.14 + k * (bite ? 0.75 : 0.32)), u * (0.08 + k * (bite ? 0.42 : 0.18)), 0, 0, 7); c.stroke();
  }
  c.fillStyle = '#1d2630'; c.beginPath(); c.arc(fx, fy - u * 0.04, u * 0.13, 0, 7); c.fill();
  c.fillStyle = '#fff8e4'; c.beginPath(); c.arc(fx, fy - u * 0.04, u * 0.1, 0, 7); c.fill();
  c.fillStyle = '#e4573d'; c.beginPath(); c.arc(fx, fy - u * 0.04, u * 0.1, Math.PI, 0); c.fill();
  if (!bite) return;
  // Ausrufezeichen, dessen Ring zeigt, wie viel Zeit noch bleibt.
  const left = Math.max(0, 1 - (time - line.biteAt) / FISHING.window), y = py - u * 1.75;
  c.fillStyle = '#1d2630'; c.beginPath(); c.arc(px, y, u * 0.34, 0, 7); c.fill();
  c.strokeStyle = left > 0.55 ? '#7fe0a0' : '#ffd66e'; c.lineWidth = u * 0.09;
  c.beginPath(); c.arc(px, y, u * 0.27, -Math.PI / 2, -Math.PI / 2 + left * 6.283); c.stroke();
  c.fillStyle = '#fff8e4'; c.beginPath(); c.roundRect(px - u * 0.045, y - u * 0.15, u * 0.09, u * 0.18, u * 0.04); c.fill();
  c.beginPath(); c.arc(px, y + u * 0.11, u * 0.05, 0, 7); c.fill();
}
