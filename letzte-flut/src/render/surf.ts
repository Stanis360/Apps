import type { Flotsam, Shark } from '../logic/surf';
import { drawFlame } from './figures';
import { draw, finSprite, line, oval, parcelSprite, poly, sprite, type Sprite, U } from './sprites';

type Ctx = CanvasRenderingContext2D;

/** Das Brett von schräg oben, gedreht in Fahrtrichtung. */
export function drawBoard(c: Ctx, x: number, y: number, unit: number, angle: number, speed: number, rocket: boolean, time: number) {
  const k = unit / U;
  c.save(); c.translate(x, y); c.scale(k * 1.15, k * 0.72); c.rotate(angle);
  c.fillStyle = 'rgba(8,40,60,.28)'; c.beginPath(); c.ellipse(-2, 7, 25, 9, 0, 0, 7); c.fill();
  const shape = (g: number) => { c.beginPath(); c.moveTo(25 + g, 0); c.quadraticCurveTo(12, -9.5 - g, -14, -8 - g); c.quadraticCurveTo(-24 - g, -6 - g, -23 - g, 0); c.quadraticCurveTo(-24 - g, 6 + g, -14, 8 + g); c.quadraticCurveTo(12, 9.5 + g, 25 + g, 0); c.closePath(); };
  shape(1.4); c.fillStyle = '#1d2630'; c.fill();
  shape(0); c.fillStyle = '#fff3d6'; c.fill();
  c.save(); shape(0); c.clip();
  poly(c, [-30, -10, -12, -10, -4, 10, -22, 10], '#2fa7a4'); poly(c, [-6, -10, 1, -10, 9, 10, 2, 10], '#e4573d'); poly(c, [5, -10, 9, -10, 17, 10, 13, 10], '#ffd66e');
  c.restore();
  line(c, [-21, 0, 23, 0], 'rgba(29,38,48,.45)', 1);
  if (rocket) for (const s of [-1, 1]) { oval(c, -21, s * 5, 4.6, 4.2, '#1d2630'); oval(c, -21, s * 5, 3.6, 3.3, '#8a5429'); }
  c.restore();
  if (rocket && speed > 1.5) for (const s of [-1, 1]) {
    const px = x + (Math.cos(angle) * -30 - Math.sin(angle) * s * 5) * k, py = y + (Math.sin(angle) * -30 + Math.cos(angle) * s * 5) * 0.72 * k;
    c.save(); c.translate(px, py); c.rotate(Math.atan2(Math.sin(angle) * 0.62, Math.cos(angle)) - Math.PI / 2); drawFlame(c, 0, 0, unit * 0.62, time + s, 'warm'); c.restore();
  }
}

/** Kielwasser: zwei Schaumbahnen, die auseinanderlaufen. trail geht von neu nach alt. */
export function drawWake(c: Ctx, trail: { x: number; y: number; angle: number; at: number }[], now: number, life: number, X: (x: number) => number, Y: (y: number) => number, unit: number) {
  // Stumpfe Enden, sonst überlagern sich die durchsichtigen Stücke zu Perlen.
  c.lineCap = 'butt';
  for (const s of [-1, 1]) for (let i = 1; i < trail.length; i++) {
    const a = trail[i - 1], b = trail[i], ta = (now - a.at) / life, tb = (now - b.at) / life;
    if (tb >= 1) break;
    const at = (q: typeof a, t: number) => [X(q.x - Math.sin(q.angle) * s * (0.2 + t * 1.1)), Y(q.y + Math.cos(q.angle) * s * (0.2 + t * 0.8))] as const;
    c.strokeStyle = `rgba(234,252,244,${0.8 * (1 - tb)})`; c.lineWidth = unit * (0.2 - tb * 0.13);
    c.beginPath(); c.moveTo(...at(a, Math.max(0, ta))); c.lineTo(...at(b, tb)); c.stroke();
  }
}

const flotsamSprite = (kind: Flotsam['kind']): Sprite => kind === 'lunch' ? parcelSprite() : sprite(`treibgut-${kind}`, 52, 40, 26, 26, (c) => {
  if (kind === 'planks') {
    for (const [y, x, col] of [[4, -1, '#8a5a34'], [-2, 2, '#b98548'], [-8, -2, '#9b6a3c']] as const) { poly(c, [x - 19, y - 3, x + 17, y - 4, x + 19, y + 1, x - 17, y + 3], col); line(c, [x - 14, y, x + 13, y - 1.4], '#6b4526', 0.9); }
    line(c, [-8, -13, -5, 8], '#e8d48a', 2.4); line(c, [9, -13, 11, 6], '#e8d48a', 2.4);
  } else if (kind === 'net') {
    oval(c, 0, -1, 18, 10, '#3f7a5f'); oval(c, -2, -4, 14, 7, '#5fa07c');
    for (let i = -3; i < 4; i++) { line(c, [i * 5, -10, i * 5 + 4, 8], '#d9e6b8', 1); line(c, [i * 5 + 4, -10, i * 5 - 2, 8], '#d9e6b8', 1); }
    for (const [x, y] of [[-15, -3], [13, -6], [5, 7]]) { oval(c, x, y, 4.4, 4.4, '#e4573d'); oval(c, x - 1, y - 1.2, 1.6, 1.4, '#ffb39c'); }
  } else {
    // Zwei Knallnüsse im Schwimmring
    oval(c, 0, 1, 19, 11, '#ff7a55'); for (const x of [-13, 0.5, 13]) oval(c, x, 1 + (x === 0.5 ? 7 : 2), 4, 4.4, '#fff3d6'); oval(c, 0, -1, 11, 6, '#2b6f86');
    for (const x of [-5, 5]) { oval(c, x, -6, 6.4, 6.2, '#5a3318'); oval(c, x - 1, -7.2, 4.8, 4.4, '#8a5429'); oval(c, x - 2, -8.6, 2, 1.4, '#c08a50'); }
  }
});
export function drawFlotsam(c: Ctx, o: Flotsam, x: number, y: number, unit: number, time: number) {
  const bob = Math.sin(time * 1.7 + o.id) * unit * 0.05;
  for (const t of [0, 0.5]) { const q = (time * 0.45 + t + o.id * 0.3) % 1; c.strokeStyle = `rgba(234,252,244,${0.55 * (1 - q)})`; c.lineWidth = unit * 0.05; c.beginPath(); c.ellipse(x, y + unit * 0.08, unit * (0.5 + q * 0.5), unit * (0.24 + q * 0.24), 0, 0, 7); c.stroke(); }
  c.save(); c.translate(x, y + bob); c.rotate(Math.sin(time * 1.3 + o.id * 2) * 0.1); draw(c, flotsamSprite(o.kind), 0, 0, unit * 0.95); c.restore();
}

/** Hai: dunkler Umriss unter Wasser, darüber die Flosse mit Bugwelle. */
export function drawShark(c: Ctx, s: Shark, x: number, y: number, unit: number, time: number, hunts: boolean) {
  const k = unit / U, tail = Math.sin(time * 9) * 5;
  c.save(); c.translate(x, y); c.scale(k, k * 0.66); c.rotate(s.angle);
  c.fillStyle = 'rgba(10,30,50,.68)'; c.beginPath(); c.moveTo(34, 0); c.quadraticCurveTo(18, -13, -6, -9); c.quadraticCurveTo(-24, -4, -32, tail * 0.5); c.lineTo(-45, tail - 11); c.lineTo(-39, tail); c.lineTo(-45, tail + 11); c.lineTo(-32, tail * 0.5 + 2); c.quadraticCurveTo(-24, 5, -6, 9); c.quadraticCurveTo(18, 13, 34, 0); c.fill();
  for (const q of [-1, 1]) { c.beginPath(); c.moveTo(10, q * 8); c.lineTo(-4, q * 24); c.lineTo(-3, q * 7); c.fill(); }
  c.strokeStyle = 'rgba(234,252,244,.7)'; c.lineWidth = 2; for (const q of [-1, 1]) { c.beginPath(); c.moveTo(8, q * 3); c.quadraticCurveTo(-12, q * 9, -34, q * 17); c.stroke(); }
  c.restore();
  c.save(); c.translate(x, y); if (Math.cos(s.angle) > 0) c.scale(-1, 1); draw(c, finSprite(), 0, 0, unit * (hunts ? 1.2 : 1)); c.restore();
}
