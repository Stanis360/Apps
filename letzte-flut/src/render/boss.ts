import { line, oval, poly, type Ctx } from './sprites';

/** Was die vier Bosse tragen. Alle Maße in 32stel eines Feldes, Mitte unten ist 0, 0. */
export interface Dress { angle: number; time: number; hurt: boolean; cast: number; lift: number; depth: number }
const INK = '#1d2630';
const outline = (c: Ctx, d: () => void, fill: string, w = 3) => { c.beginPath(); d(); c.closePath(); c.lineJoin = 'round'; c.strokeStyle = INK; c.lineWidth = w; c.stroke(); c.fillStyle = fill; c.fill(); };

/** Eine große Schere. open 0..1 spreizt die Finger, side spiegelt sie. */
function claw(c: Ctx, x: number, y: number, turn: number, size: number, open: number, side: number, col: [string, string, string]) {
  c.save(); c.translate(x, y); c.rotate(turn); c.scale(side * size, size);
  c.save(); c.rotate(open * 0.45); outline(c, () => { c.moveTo(2, -2); c.quadraticCurveTo(13, -8, 11, -22); c.quadraticCurveTo(7, -13, 1, -11); }, col[1]); c.restore();
  outline(c, () => { c.moveTo(-9, 6); c.bezierCurveTo(-16, -8, -13, -26, 5, -30); c.quadraticCurveTo(0, -20, 2, -11); c.quadraticCurveTo(12, -4, 7, 7); c.quadraticCurveTo(-1, 13, -9, 6); }, col[0]);
  c.fillStyle = col[2]; c.beginPath(); c.moveTo(-9, 2); c.bezierCurveTo(-13, -8, -11, -20, -2, -26); c.bezierCurveTo(-7, -18, -7, -8, -4, 0); c.closePath(); c.fill();
  for (const [a, b] of [[0.4, -21], [-0.4, -15]]) oval(c, a, b, 1.5, 1.7, '#fff3d6');
  c.restore();
}
const arm = (c: Ctx, pts: number[], col: string, w: number) => { line(c, pts, INK, w + 3); line(c, pts, col, w); };

/** Hinter dem Körper: Arme mit Scheren. */
export function dressBack(c: Ctx, look: 'beach' | 'jungle' | 'volcano' | 'glow', o: Dress) {
  if (look !== 'beach' && look !== 'volcano') return;
  const hot = look === 'volcano', col: [string, string, string] = o.hurt ? ['#ffffff', '#ffffff', '#ffffff'] : hot ? ['#54424c', '#3f323c', '#7b6670'] : ['#e5432f', '#b92e24', '#ff8467'];
  for (const s of [-1, 1]) {
    const sway = Math.sin(o.time * 2.6 + s) * 2, near = Math.cos(o.angle) * s * 3, ex = s * (43 - o.lift * 4) + near, ey = -26 - o.lift * 14 + sway, x = s * (47 - o.lift * 13) + near, y = -40 - o.lift * 24 + sway;
    arm(c, [s * 22, -18, ex, ey, x, y], hot ? '#3f323c' : '#b92e24', 7);
    claw(c, x, y, s * (0.32 - o.lift * 0.35) + Math.sin(o.time * 1.7 + s) * 0.06, s < 0 ? 1.12 : 0.98, o.lift > 0.1 ? 0.5 + Math.sin(o.time * 26) * 0.5 : 0.35 + Math.sin(o.time * 3 + s * 2) * 0.3, s, col);
    if (hot) for (const [a, b] of [[-3, -4], [2, 3]]) { c.globalAlpha = 0.6 + Math.sin(o.time * 5 + a) * 0.3; line(c, [x + a - 3, y + b, x + a, y + b - 4, x + a + 3, y + b - 1], '#ff8a3c', 1.8); c.globalAlpha = 1; }
  }
}

/** Vor dem Körper: Krawatte, Fliege, Sonnenbrille, Schlüsselbund. Von hinten sieht man davon nichts. */
export function dressFront(c: Ctx, look: 'beach' | 'jungle' | 'volcano' | 'glow', o: Dress) {
  const fx = Math.cos(o.angle) * 5, away = Math.sin(o.angle) < -0.55, swing = Math.sin(o.time * 2.2) * 0.12;
  if (look === 'jungle') {
    // Taktstock in der Hand, beim Ausholen gibt er den Einsatz.
    const s = Math.cos(o.angle) < -0.2 ? -1 : 1, beat = Math.sin(o.time * 5) * 0.35 - o.lift * 0.9;
    c.save(); c.translate(s * 38, -16 - o.lift * 12); c.rotate(s * (0.7 + beat)); line(c, [0, 2, 0, -30], INK, 5); line(c, [0, 2, 0, -29], '#fff8e8', 2.4); oval(c, 0, 3, 5.6, 5.6, INK); oval(c, 0, 3, 4.2, 4.2, '#8a5a34'); c.restore();
    arm(c, [s * 27, -8, s * 34, -9 - o.lift * 6, s * 38, -14 - o.lift * 12], '#5fae3d', 7);
    if (o.lift > 0.2) for (let i = 0; i < 3; i++) { const t = (o.time * 1.2 + i / 3) % 1, x = s * (44 + t * 22), y = -46 - t * 24 + Math.sin(t * 9) * 4; c.globalAlpha = 1 - t; oval(c, x, y, 3.4, 2.6, INK, -0.3); line(c, [x + 3, y, x + 3, y - 12, x + 8, y - 9], INK, 1.8); c.globalAlpha = 1; }
    if (away) return;
    c.save(); c.translate(fx, -13 + o.lift * 8);
    for (const q of [-1, 1]) outline(c, () => { c.moveTo(0, 0); c.quadraticCurveTo(q * 7, -9, q * 15, -8); c.quadraticCurveTo(q * 12, 0, q * 15, 8); c.quadraticCurveTo(q * 7, 8, 0, 0); }, '#1f2a3a', 2.6);
    for (const q of [-1, 1]) line(c, [q * 4, -2, q * 11, -5], '#54708f', 1.5);
    oval(c, 0, 0, 4.6, 5, INK); oval(c, 0, 0, 3.4, 3.8, '#e4573d'); c.restore();
    return;
  }
  if (away) return;
  if (look === 'beach') {
    // Krawatte mit Anker, Hemdkragen und Monokel
    c.save(); c.translate(fx, -15); for (const q of [-1, 1]) outline(c, () => { c.moveTo(0, 0); c.lineTo(q * 11, -5); c.lineTo(q * 8, 4); }, '#fff8e8', 2.2);
    c.rotate(swing * 0.6); outline(c, () => { c.moveTo(-3.6, -1); c.lineTo(3.6, -1); c.lineTo(2.6, 4); c.lineTo(6, 15); c.lineTo(0, 21); c.lineTo(-6, 15); c.lineTo(-2.6, 4); }, '#24507a', 2.2);
    for (const y of [8, 13]) line(c, [-3.4, y + 1.4, 3.4, y - 1.4], '#ffd66e', 1.8); c.restore();
    c.strokeStyle = INK; c.lineWidth = 4; c.beginPath(); c.arc(fx + 9.4, -35, 8.6, 0, 7); c.stroke(); c.strokeStyle = '#ffd66e'; c.lineWidth = 2.2; c.stroke();
    line(c, [fx + 17.6, -33, fx + 23, -24, fx + 21, -16], '#ffd66e', 1.4);
  } else if (look === 'volcano') {
    // Verspiegelte Sonnenbrille, Funkgerät und Dienstmarke
    for (const q of [-1, 1]) outline(c, () => { c.moveTo(fx + q * 1.6, -40); c.lineTo(fx + q * 20, -41); c.quadraticCurveTo(fx + q * 20, -25, fx + q * 10, -25); c.quadraticCurveTo(fx + q * 3, -26, fx + q * 1.6, -40); }, '#141a26', 2.4);
    line(c, [fx - 20, -40.6, fx + 20, -40.6], INK, 3.2);
    for (const q of [-13, 5]) { c.fillStyle = 'rgba(255,150,70,.85)'; c.beginPath(); c.moveTo(fx + q, -38); c.lineTo(fx + q + 6, -38); c.lineTo(fx + q + 2, -28); c.lineTo(fx + q - 1, -29); c.fill(); }
    line(c, [fx + 20, -39, fx + 25, -32, fx + 22, -21, fx + 13, -17], INK, 2.4); oval(c, fx + 12, -17, 3, 2.4, INK);
    c.save(); c.translate(fx - 15, -14); c.rotate(-0.1); c.beginPath(); for (let i = 0; i < 10; i++) { const a = -1.571 + i * 0.6283, r = i % 2 ? 4 : 8.4; c.lineTo(Math.cos(a) * r, Math.sin(a) * r); } c.closePath(); c.strokeStyle = INK; c.lineWidth = 2.6; c.stroke(); c.fillStyle = '#ffd66e'; c.fill(); oval(c, 0, 0, 2.6, 2.6, '#c98d22'); c.restore();
  } else {
    // Schnurrbart, Fliege und ein großer Schlüsselbund am Tentakel
    for (const q of [-1, 1]) outline(c, () => { c.moveTo(fx, -47); c.quadraticCurveTo(fx + q * 8, -51, fx + q * 17, -44); c.quadraticCurveTo(fx + q * 21, -40, fx + q * 20, -47); c.quadraticCurveTo(fx + q * 22, -36, fx + q * 11, -40); c.quadraticCurveTo(fx + q * 4, -42, fx, -44); }, '#f3ead2', 2.2);
    c.save(); c.translate(29, -26 + Math.sin(o.time * 2) * 2 - o.lift * 10); c.rotate(Math.sin(o.time * 3.2) * 0.25);
    c.beginPath(); c.arc(0, 0, 8, 0, 7); c.strokeStyle = INK; c.lineWidth = 5; c.stroke(); c.strokeStyle = '#c2ccd0'; c.lineWidth = 2.4; c.stroke();
    for (const [a, col] of [[-0.5, '#ffd66e'], [0.05, '#d98a4a'], [0.6, '#f6c945']] as const) { c.save(); c.rotate(a + Math.sin(o.time * 4 + a * 5) * 0.12); c.translate(0, 8); line(c, [0, 0, 0, 17], INK, 5.4); line(c, [0, 14, 5, 14], INK, 5); oval(c, 0, 1, 5, 5, INK); line(c, [0, 0, 0, 17], col, 2.8); line(c, [0, 14, 4.4, 14], col, 2.4); line(c, [0, 10.6, 3.6, 10.6], col, 1.8); oval(c, 0, 1, 3.6, 3.6, col); oval(c, 0, 1, 1.4, 1.4, INK); c.restore(); }
    c.restore();
    poly(c, [fx - 1, -40, fx + 1, -40, fx, -39], '#f3ead2');
  }
}
