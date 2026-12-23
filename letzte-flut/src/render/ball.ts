import { oval, U, type Ctx } from './sprites';

const STRIPES = ['#ff6b4a', '#fff6e2', '#ffc63d', '#fff6e2', '#35b5c9', '#fff6e2'];
/** Der Strandball. turn ist, wie weit er gerollt ist, hop die Höhe über dem Boden in Feldern. */
export function drawBall(c: Ctx, x: number, y: number, unit: number, turn: number, hop: number) {
  const k = (unit / U) * 1.25, r = 11, up = hop * unit;
  c.fillStyle = `rgba(14,26,40,${0.3 - Math.min(0.15, hop * 0.2)})`;
  c.beginPath(); c.ellipse(x + 2 * k, y, r * k * 0.95, r * k * 0.4, 0, 0, 7); c.fill();
  c.save(); c.translate(x, y - r * k - up); c.scale(k, k);
  c.beginPath(); c.arc(0, 0, r + 1.5, 0, 7); c.fillStyle = '#22303a'; c.fill();
  c.beginPath(); c.arc(0, 0, r, 0, 7); c.clip();
  // Der Pol sitzt etwas außerhalb der Mitte, dadurch wirkt er rund.
  c.save(); c.rotate(turn);
  STRIPES.forEach((s, i) => { const a = (i / STRIPES.length) * 6.2832; c.beginPath(); c.moveTo(2.6, -2.6); c.arc(0, 0, r + 2, a, a + 6.2832 / STRIPES.length + 0.02); c.closePath(); c.fillStyle = s; c.fill(); });
  oval(c, 2.6, -2.6, 2.4, 2.4, '#fff6e2');
  c.restore();
  c.beginPath(); c.arc(-3.5, -4.5, r + 5.5, 0, 7); c.arc(0, 0, r + 4, 0, 7, true); c.fillStyle = 'rgba(30,40,80,.26)'; c.fill('evenodd');
  oval(c, -4, -5.4, 3.4, 2.1, 'rgba(255,255,255,.8)', -0.6);
  c.restore();
}
