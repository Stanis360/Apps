import { inkedPose, line, oval, poly, U, type Ctx } from './sprites';

/** Das Krabbentaxi: gelb, mit Schachbrettstreifen und Leuchtschild. left ist der Rest der Fahrt von 0 bis 1, ohne Fahrgast fehlt er. */
export function drawTaxi(c: Ctx, x: number, y: number, unit: number, o: { facing: number; moving: boolean; time: number; left?: number }) {
  const k = (unit / U) * 1.5, step = o.moving ? Math.floor(o.time * 22) % 6 : Math.floor(o.time * 1.6) % 2 ? 6 : 7, look = Math.round(Math.cos(o.facing) * 2) / 2, up = Math.sin(o.facing) < -0.5, blink = o.time % 3.1 < 0.12;
  c.fillStyle = 'rgba(14,26,40,.2)'; for (const s of [1.1, 0.85]) { c.beginPath(); c.ellipse(x + k, y + 2 * k, 21 * k * s, 7.5 * k * s, 0, 0, 7); c.fill(); }
  const bob = o.moving ? Math.abs(Math.sin(o.time * 22 * 0.52)) * 1.6 : Math.sin(o.time * 2) * 0.4;
  inkedPose(c, x, y - bob * k, unit * 1.5, 1.4, `taxi|${step}|${look}|${up}|${blink}|${o.left === undefined}`, (q) => {
    q.save(); q.scale(k, k);
    for (const s of [-1, 1]) for (let i = 0; i < 3; i++) {
      const w = o.moving ? Math.sin((step / 6) * 6.283 + i * 2.1 + (s > 0 ? 3.1 : 0)) : 0;
      line(q, [s * (11 + i), -8 + i * 2.4, s * (18 + i * 1.4), -9 + i * 3 - Math.max(0, w) * 3, s * (21 + i * 0.6) + w * 2, 0.5 + i * 1.4 - Math.max(0, w) * 3.5], i % 2 ? '#d98f16' : '#c67f10', 3);
    }
    // Scheren halten sich an der Stoßstange fest.
    for (const s of [-1, 1]) { line(q, [s * 13, -8, s * 18 + look * 3, -3], '#d98f16', 3.4); oval(q, s * 18 + look * 4, -1.6, 5, 4.2, '#ffc531'); poly(q, [s * 15 + look * 4, 0.6, s * 18 + look * 4, 4.6, s * 19.4 + look * 4, 0.6], '#e39a1a'); }
    q.beginPath(); q.ellipse(0, -10, 17.5, 11, 0, 0, 7); q.fillStyle = '#ffc531'; q.fill();
    q.save(); q.clip();
    q.fillStyle = '#e09a18'; q.beginPath(); q.ellipse(0, 1.5, 19, 7, 0, 0, 7); q.fill();
    for (let i = -8; i < 8; i++) for (let j = 0; j < 2; j++) { q.fillStyle = (i + j) % 2 ? '#1d2630' : '#fff8e8'; const cx = i * 2.6; q.fillRect(cx, -7.4 + j * 2.6 + (1 - (cx / 17) ** 2) * 2.2, 2.7, 2.7); }
    q.fillStyle = 'rgba(255,248,210,.75)'; q.beginPath(); q.ellipse(-6, -17, 7, 2.4, -0.2, 0, 7); q.fill();
    q.restore();
    // Sattel aus einem roten Kissen
    oval(q, 0, -19, 9.4, 3.4, '#a3262a'); oval(q, 0, -20, 8.6, 2.8, '#e4573d');
    if (!up) for (const s of [-1, 1]) {
      const ex = s * 7 + look * 4; line(q, [ex * 0.8, -13, ex, -8 - 9], '#d98f16', 2.6);
      oval(q, ex, -18, 4, 4.4, '#ffffff'); if (blink) line(q, [ex - 3, -18, ex + 3, -18], '#1d2630', 1.3); else oval(q, ex + look * 1.5, -17.6, 1.9, 2.3, '#1d2630');
      oval(q, s * 11.6 + look * 2, -3.4, 2.3, 1.9, '#fff6c0');
    }
    if (!up) { q.beginPath(); q.arc(look * 3, -1.8, 3.2, 0.3, 2.84); q.strokeStyle = '#7a4a10'; q.lineWidth = 1.4; q.stroke(); }
    q.restore();
  });
  // Schild am Heck: leuchtet, solange es frei ist. Während der Fahrt läuft die Uhr.
  const sx = x - look * 13 * k, sy = y - (30 + bob) * k;
  c.save(); c.translate(sx, sy); c.scale(k, k);
  line(c, [0, 14, 0, 2], '#1d2630', 2.6);
  c.beginPath(); c.roundRect(-11, -6, 22, 10, 2.6); c.fillStyle = '#1d2630'; c.fill();
  c.beginPath(); c.roundRect(-9.8, -4.8, 19.6, 7.6, 1.8); c.fillStyle = o.left === undefined ? '#ffe58a' : '#3a4756'; c.fill();
  if (o.left === undefined) { c.fillStyle = '#1d2630'; c.font = '900 7px Figtree, sans-serif'; c.textAlign = 'center'; c.textBaseline = 'middle'; c.fillText('TAXI', 0, -0.6); }
  else { c.beginPath(); c.roundRect(-8.6, -3.4, Math.max(0.6, 17.2 * o.left), 4.8, 1.2); c.fillStyle = o.left < 0.25 ? '#ff7a55' : '#8ff0a4'; c.fill(); }
  c.restore();
}
