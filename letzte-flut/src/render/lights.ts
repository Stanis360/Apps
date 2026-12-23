import type { Sprite } from './sprites';
import { oval, sprite, U, type Ctx } from './sprites';

/** Lichterketten an den Palmen, nur um Weihnachten. Die Birnen blinken abwechselnd. */
export const BULBS = ['#ff6a4d', '#ffd66e', '#6fe08a', '#6fc8ff', '#ff8fd0'];
const LEAN = [-7, 5, 10];
export function lightChain(v: number, beat: number): Sprite {
  return sprite(`kette${v}${beat}`, 80, 86, 40, 74, (c) => {
    const lean = LEAN[v], bulbs: [number, number][] = [];
    // Einmal um den Stamm herum nach oben
    c.strokeStyle = '#1f4a34'; c.lineWidth = 1;
    for (let i = 0; i < 5; i++) {
      const t0 = 0.12 + i * 0.17, t1 = t0 + 0.1, at = (t: number, s: number) => [lean * t * t + s * (4.4 - t * 1.6), 2 - t * 47] as const, [x0, y0] = at(t0, -1), [x1, y1] = at(t1, 1);
      c.beginPath(); c.moveTo(x0, y0); c.quadraticCurveTo((x0 + x1) / 2, (y0 + y1) / 2 + 3.4, x1, y1); c.stroke();
      bulbs.push([x0 + 1, y0 + 1.2], [(x0 + x1) / 2, (y0 + y1) / 2 + 2], [x1 - 1, y1 + 1]);
    }
    // Und in Bögen durch die Krone
    for (const [ax, ay, bx, by] of [[-21, -46, -2, -50], [-2, -50, 20, -46], [-14, -58, 14, -58]]) {
      c.beginPath(); c.moveTo(lean + ax, ay); c.quadraticCurveTo(lean + (ax + bx) / 2, (ay + by) / 2 + 9, lean + bx, by); c.stroke();
      for (let i = 0; i <= 4; i++) { const t = i / 4, s = 1 - t; bulbs.push([lean + s * s * ax + 2 * s * t * ((ax + bx) / 2) + t * t * bx, s * s * ay + 2 * s * t * ((ay + by) / 2 + 9) + t * t * by + 1]); }
    }
    bulbs.forEach(([x, y], i) => { const on = (i + beat) % 3 !== 0, col = BULBS[i % BULBS.length]; oval(c, x, y, on ? 2.2 : 1.7, on ? 2.6 : 2, on ? col : '#6a5a52'); if (on) oval(c, x - 0.5, y - 0.8, 0.8, 0.9, '#ffffff'); });
    // Stern auf der Spitze
    c.beginPath(); for (let i = 0; i < 10; i++) { const a = -1.571 + i * 0.6283, r = i % 2 ? 2.8 : 6.2; c.lineTo(lean + Math.cos(a) * r, -66 + Math.sin(a) * r); } c.closePath(); c.fillStyle = '#ffd66e'; c.fill(); oval(c, lean - 1, -67, 1.5, 1.5, '#fff8d8');
  });
}

/** Kleine Laterne an verstärkten Bauwerken. */
export function lantern(c: Ctx, x: number, y: number, unit: number, lit: boolean) {
  const s = sprite(`laterne${lit}`, 16, 20, 8, 12, (q) => {
    oval(q, 0, -7.6, 1.8, 1.8, '#59636d'); q.beginPath(); q.roundRect(-4, -6, 8, 10, 2); q.fillStyle = '#3a4756'; q.fill();
    q.beginPath(); q.roundRect(-2.8, -4.6, 5.6, 7.2, 1.4); q.fillStyle = lit ? '#ffd66e' : '#8fa6ad'; q.fill(); if (lit) oval(q, 0, -0.6, 1.5, 2.2, '#fff8d8');
  });
  const k = unit / U; c.drawImage(s.image, x - s.ax * k, y - s.ay * k, s.w * k, s.h * k);
}
