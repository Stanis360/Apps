import { SAIL, type Thing, type Voyage } from '../logic/voyage';
import { draw, line, oval, poly, sprite, type Ctx, type Sprite } from './sprites';

/** Klaus, der Krake: Kopf am Rand der Fahrrinne, dazu Arme, die quer übers Wasser schlagen. */
const SKIN = '#b8568f', LIGHT = '#e08ab4', DARK = '#7a3068', CUP = '#ffd9e6';

export function klausSprite(): Sprite {
  return sprite('klaus', 150, 140, 75, 122, (c) => {
    // Armansätze ringeln sich ums Gesicht
    for (const [x, y, r, s] of [[-50, -4, 13, 1], [50, -6, 13, -1], [-32, 4, 12, 1], [34, 4, 12, -1]]) {
      c.beginPath(); c.arc(x, y, r, 0.6, 4.6, s < 0); c.strokeStyle = DARK; c.lineWidth = 13; c.stroke(); c.strokeStyle = SKIN; c.lineWidth = 10; c.stroke();
      for (let i = 0; i < 4; i++) { const a = s > 0 ? 1.2 + i * 0.8 : 0.4 - i * 0.8; oval(c, x + Math.cos(a) * (r - 2), y + Math.sin(a) * (r - 2), 2, 2, CUP); }
    }
    c.beginPath(); c.moveTo(-36, 6); c.bezierCurveTo(-48, -34, -60, -56, -44, -84); c.bezierCurveTo(-28, -108, 28, -108, 44, -84); c.bezierCurveTo(60, -56, 48, -34, 36, 6); c.closePath(); c.fillStyle = SKIN; c.fill();
    c.save(); c.clip();
    c.beginPath(); c.ellipse(-20, -76, 25, 17, -0.5, 0, 7); c.fillStyle = LIGHT; c.fill();
    c.beginPath(); c.ellipse(34, -40, 17, 52, 0.12, 0, 7); c.fillStyle = 'rgba(90,30,84,.32)'; c.fill();
    for (const [x, y, r] of [[-36, -52, 5], [-40, -40, 3], [38, -72, 5.4], [30, -84, 3.4], [44, -58, 3], [6, -88, 4], [-30, -14, 4], [30, -12, 4.4]]) oval(c, x, y, r, r * 0.86, DARK);
    c.restore();
    // Augäpfel. Die Pupillen kommen beim Zeichnen dazu, sie folgen dem Boot.
    for (const s of [-1, 1]) { oval(c, s * 17, -38, 15, 16.5, DARK); oval(c, s * 17, -38, 13, 14.5, '#fff8e8'); }
    // Schnurrbart aus zwei kleinen Armen und ein Lächeln
    c.beginPath(); c.arc(0, -13, 9, 0.35, Math.PI - 0.35); c.strokeStyle = '#4b1c42'; c.lineWidth = 3; c.stroke();
    for (const s of [-1, 1]) { c.beginPath(); c.moveTo(s * 2, -20); c.quadraticCurveTo(s * 15, -23, s * 23, -14); c.quadraticCurveTo(s * 28, -10, s * 25, -18); c.strokeStyle = DARK; c.lineWidth = 6.4; c.stroke(); c.strokeStyle = LIGHT; c.lineWidth = 3.4; c.stroke(); }
    // Pagenmütze mit goldenem Band
    poly(c, [-25, -98, 25, -98, 21, -118, -21, -118], '#d63c34'); poly(c, [10, -98, 25, -98, 21, -118, 12, -118], '#a92a2a'); oval(c, 0, -118, 21, 4.4, '#ea5a4c');
    line(c, [-25, -98.6, 25, -98.6], '#ffd66e', 4.4); oval(c, 0, -119.4, 3, 2.6, '#ffd66e'); for (const x of [-12, 0, 12]) oval(c, x, -107, 2, 2, '#ffd66e');
  });
}

/** Flickzeug auf einem Rettungsring: stellt ein Stück Rumpf wieder her. */
export function patchSprite(): Sprite {
  return sprite('flickzeug', 44, 40, 22, 24, (c) => {
    c.beginPath(); c.ellipse(0, 2, 14, 8.6, 0, 0, 7); c.strokeStyle = '#fff8e8'; c.lineWidth = 7; c.stroke();
    for (let i = 0; i < 4; i++) { c.beginPath(); c.ellipse(0, 2, 14, 8.6, 0, i * 1.571 + 0.5, i * 1.571 + 1.1); c.strokeStyle = '#ff7a2e'; c.lineWidth = 7; c.stroke(); }
    poly(c, [-9, -3, 9, -5, 10, 1, -8, 3], '#d3a062'); for (const [x, y] of [[-6, -1], [7, -2.4]]) oval(c, x, y, 1.1, 1.1, '#5c381d');
    line(c, [-3, 0, 5, -14], '#8a5a34', 3); poly(c, [-1, -17, 10, -11, 8, -7, -3, -13], '#aab4b8'); poly(c, [-1, -17, 10, -11, 9.2, -9.6, -1.8, -15.4], '#e6ebe6');
  });
}

function cupSprite(): Sprite {
  return sprite('trinkgeld', 40, 44, 20, 40, (c) => {
    poly(c, [-11, 0, -14, -24, 14, -24, 11, 0], '#f7ecd0'); poly(c, [4, 0, 6, -24, 14, -24, 11, 0], '#d9c59a'); oval(c, 0, -24, 14, 4, '#c9b184');
    for (const [x, y] of [[-6, -26], [4, -27], [0, -30]]) { oval(c, x, y, 4.4, 4, '#c98d22'); oval(c, x - 0.6, y - 0.7, 3.4, 3, '#ffd66e'); }
    c.beginPath(); c.moveTo(0, -7); c.bezierCurveTo(-10, -14, -4, -19, 0, -14); c.bezierCurveTo(4, -19, 10, -14, 0, -7); c.fillStyle = '#e4573d'; c.fill();
  });
}

/** Ein Arm als Kette von Kreisen: erst der dunkle Rand, dann Haut, Glanz und Saugnäpfe. */
function limb(c: Ctx, pts: [number, number][], thick: number, thin: number, u: number, cups: number) {
  const n = pts.length - 1, r = (i: number) => u * (thick + (thin - thick) * (i / n));
  const pass = (grow: number, shift: number, col: string) => { c.fillStyle = col; c.beginPath(); pts.forEach(([x, y], i) => { const q = Math.max(0.5, r(i) * grow + (grow === 1 && shift === 0 && col === '#1d2630' ? u * 0.05 : 0)); c.moveTo(x + q, y + shift * r(i)); c.arc(x, y + shift * r(i), q, 0, 7); }); c.fill(); };
  pass(1, 0, '#1d2630'); pass(1, 0, DARK); pass(0.86, -0.1, SKIN); pass(0.3, -0.5, LIGHT);
  for (let i = 1; i < n; i += Math.max(1, Math.round(n / 10))) { const [x, y] = pts[i], q = r(i); c.fillStyle = CUP; c.beginPath(); c.ellipse(x + cups * q * 0.55, y + q * 0.22, q * 0.3, q * 0.24, 0, 0, 7); c.fill(); }
}

interface Place { c: Ctx; u: number; X: (x: number) => number; Y: (y: number) => number; now: number }

/** Schatten und Blasen vor dem Schlag. Liegen flach auf dem Wasser. */
export function armShadow({ c, u, X, Y, now }: Place, t: Thing, lane: number, time: number) {
  if (t.at === undefined || time > t.at) return;
  const k = Math.max(0, Math.min(1, 1 - (t.at - time) / SAIL.arm.warn)), edge = lane + t.side! * (SAIL.half + 0.9), tip = lane + t.y, w = u * (SAIL.arm.wide + 0.18), top = Math.min(edge, tip), high = Math.abs(edge - tip);
  c.fillStyle = `rgba(228,60,50,${0.16 + k * 0.2})`; c.strokeStyle = `rgba(255,214,110,${0.5 + k * 0.5})`; c.lineWidth = u * 0.055;
  c.beginPath(); c.roundRect(X(t.x) - w, Y(top), w * 2, high * u, w); c.fill(); c.setLineDash([u * 0.24, u * 0.16]); c.lineDashOffset = -now * u; c.stroke(); c.setLineDash([]);
  c.fillStyle = 'rgba(30,16,48,.4)'; c.beginPath(); c.roundRect(X(t.x) - w * 0.7, t.side! < 0 ? Y(top) : Y(edge - high * k), w * 1.4, high * k * u, w * 0.7); c.fill();
}

export function drawArm({ c, u, X, Y, now }: Place, t: Thing, lane: number, time: number) {
  if (t.at === undefined) return;
  const A = SAIL.arm, q = time - t.at, edge = lane + t.side! * (SAIL.half + 0.9), tip = lane + t.y;
  // Aufrichten, zuschlagen, liegen, zurückziehen
  const out = q < 0 ? Math.min(1, (q + A.warn) / (A.warn * 0.55)) : q < A.lie ? 1 : Math.max(0, 1 - (q - A.lie) / A.back), lift = q < -0.16 ? out : q < 0 ? -q / 0.16 : 0;
  if (out <= 0.02) return;
  const pts: [number, number][] = [], n = 30;
  for (let i = 0; i <= n; i++) {
    const k = i / n, flat = edge + (tip - edge) * k * (lift > 0 ? 0.5 + 0.5 * (1 - lift) : 1) * out, sway = Math.sin(now * 4 + k * 5 + t.id) * (lift > 0 ? 0.22 * k : 0.07);
    pts.push([X(t.x + sway + (lift > 0 ? Math.sin(k * 3) * 0.3 * lift : 0)), Y(flat - Math.sin(k * 1.75) * 3.1 * lift * out)]);
  }
  if (lift === 0) for (const s of [-1, 1]) {
    c.strokeStyle = `rgba(234,252,244,${0.85 * out})`; c.lineWidth = u * 0.09; c.beginPath();
    pts.forEach(([x, y], i) => c.lineTo(x + s * u * (0.62 - i * 0.006 + Math.sin(now * 6 + i) * 0.05), y)); c.stroke();
  }
  limb(c, pts, 0.42, 0.2, u, t.side! < 0 ? 1 : -1);
  // Die Spitze ringelt sich ein
  const [x, y] = pts[n], a = lift > 0 ? 1 : 0.4;
  limb(c, Array.from({ length: 6 }, (_, i) => { const w = i * 0.75 * a, r = u * 0.3; return [x + Math.sin(w) * r, y + (t.side! < 0 ? 1 : -1) * (1 - Math.cos(w)) * r] as [number, number]; }), 0.2, 0.09, u, 1);
}

/** Der Kopf fährt neben dem Boot her und schaut es an. Danach winkt er mit dem Trinkgeldbecher. */
export function drawKlaus({ c, u, X, Y, now }: Place, v: Voyage, lane: number, bx: number) {
  const k = v.kraken!;
  if (k.up === undefined) return;
  const rise = Math.min(1, (v.time - k.up) / 1.2), left = k.gone === undefined ? 0 : Math.max(0, (v.time - k.gone - 1.6) / 1), up = 1 - (1 - rise) ** 3 - Math.min(1.1, left * left);
  if (up <= 0) return;
  const x = v.way + 11.2, y = lane - SAIL.half + 0.45, size = 0.95, bob = Math.sin(now * 1.6) * 0.1, px = X(x), py = Y(y), g = u * size, sunk = (1 - up) * 4.4 + bob, happy = k.hits === -1;
  c.fillStyle = 'rgba(10,30,56,.38)'; c.beginPath(); c.ellipse(px, py + u * 0.1, u * 2.5, u * 0.62, 0, 0, 7); c.fill();
  c.save(); c.beginPath(); c.rect(px - u * 5, py - u * 9, u * 10, u * 9.15); c.clip();
  // Zwei Arme schwanken hinter ihm, einer hält den Becher.
  for (const s of [-1, 1]) {
    const pts = Array.from({ length: 25 }, (_, i) => { const q = i / 24; return [px + s * u * (1.3 + Math.sin(q * 2.4) * 1 + Math.sin(now * (k.gone && s > 0 ? 7 : 2) + q * 3 + s) * 0.24 * q), py + u * (sunk + 0.4 - q * 3.1)] as [number, number]; });
    limb(c, pts, 0.32, 0.15, u, -s);
    if (s < 0) draw(c, cupSprite(), pts[24][0], pts[24][1] + u * 0.2, u * 1.05);
  }
  draw(c, klausSprite(), px, py + sunk * u, g);
  const ex = Math.max(-1, Math.min(1, (bx - x) / 7)), ey = Math.max(-0.2, Math.min(1, (v.y + SAIL.half) / 7)), blink = now % 3.7 < 0.12;
  for (const s of [-1, 1]) {
    const qx = px + (s * 17 + ex * 6) * g / 32, qy = py + sunk * u + (-38 + ey * 6.5) * g / 32;
    if (blink) { c.fillStyle = SKIN; c.beginPath(); c.ellipse(px + s * 17 * g / 32, py + sunk * u - 38 * g / 32, g * 0.41, g * 0.46, 0, 0, 7); c.fill(); c.strokeStyle = DARK; c.lineWidth = u * 0.07; c.beginPath(); c.arc(px + s * 17 * g / 32, py + sunk * u - 40 * g / 32, g * 0.3, 0.4, 2.74); c.stroke(); continue; }
    c.fillStyle = '#1d1430'; c.beginPath(); c.ellipse(qx, qy, g * 0.2, g * 0.24, 0, 0, 7); c.fill();
    c.fillStyle = '#ffffff'; c.beginPath(); c.arc(qx - g * 0.07, qy - g * 0.09, g * 0.07, 0, 7); c.fill();
    // Zornige Brauen, solange er zuschlägt, danach hebt er sie freundlich.
    c.strokeStyle = '#4b1c42'; c.lineCap = 'round'; c.lineWidth = u * 0.16; c.beginPath();
    const by = py + sunk * u - (happy ? 60 : 55) * g / 32, t = happy ? -1 : k.gone ? 0 : 1; c.moveTo(px + s * 29 * g / 32, by - t * 5 * g / 32); c.lineTo(px + s * 7 * g / 32, by + t * 5 * g / 32); c.stroke();
  }
  c.restore();
  c.strokeStyle = 'rgba(234,252,244,.8)'; c.lineWidth = u * 0.08;
  for (let i = 0; i < 2; i++) { const w = (now * 0.6 + i / 2) % 1; c.globalAlpha = 1 - w; c.beginPath(); c.ellipse(px, py + u * 0.12, u * (1.9 + w * 0.8), u * (0.36 + w * 0.24), 0, 0, Math.PI); c.stroke(); }
  c.globalAlpha = 1;
}
