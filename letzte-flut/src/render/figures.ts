import { dressBack, dressFront } from './boss';
import { inked, inkedPose, line, oval, poly, toolSprite, U } from './sprites';
import type { Look } from '../logic/achievements';
import type { ToolId } from '../logic/balance';

type Ctx = CanvasRenderingContext2D;

export interface PlayerPose { facing: number; walk: number; moving: boolean; swing: number; tool: ToolId | null; hurt: boolean; depth: number;
  /** Andere Urlauber: Farbe der Streifen und ein winkender Arm. */
  stripes?: string; wave?: boolean;
  /** Gewähltes Aussehen, sonst Strohhut und Ringelshirt. */
  hat?: Look['hat']; wear?: Look['wear'];
  /** Verbessertes Werkzeug. Beim Speer brennt die Spitze in der Farbe des Feuers. */
  fine?: boolean; fire?: Look['fire'];
  /** Kaum noch Leben: große Augen und Schweißtropfen. */
  weak?: boolean;
  /** Ausweichrolle von 0 bis 1, sonst fehlt der Wert. */
  roll?: number;
  /** Zur Kugel gemacht wie bei einer Arschbombe. */
  tuck?: boolean;
  /** Sitzt am Feuer und röstet etwas. */
  rest?: boolean }

/** Kopfbedeckung mit Mitte bei x. */
export function drawHat(c: Ctx, x: number, fx: number, back: boolean, hat: Look['hat'], band?: string) {
  if (hat === 'straw') {
    oval(c, x, -30, 12, 4.6, '#c99a3f');
    oval(c, x, -30.8, 11.4, 4, '#eec767');
    c.beginPath(); c.ellipse(x, -31, 6.8, 8, 0, Math.PI, 0); c.fillStyle = '#f5d98a'; c.fill();
    c.beginPath(); c.ellipse(x, -31.2, 6.8, 2.4, 0, 0, Math.PI); c.lineTo(x - 6.8, -33.4); c.lineTo(x + 6.8, -33.4); c.fillStyle = band ?? '#e4573d'; c.fill();
  } else if (hat === 'taxi') {
    c.beginPath(); c.roundRect(x - 11, -41, 22, 11, 3); c.fillStyle = '#e39a1a'; c.fill(); c.beginPath(); c.roundRect(x - 10, -40.4, 20, 8, 2.4); c.fillStyle = '#ffd84a'; c.fill();
    for (let i = 0; i < 8; i++) { c.fillStyle = i % 2 ? '#1d2630' : '#fff8e8'; c.fillRect(x - 10.4 + i * 2.6, -32.6, 2.6, 2.6); }
    if (!back) { c.fillStyle = '#1d2630'; c.font = '900 7px Figtree, sans-serif'; c.textAlign = 'center'; c.textBaseline = 'middle'; c.fillText('TAXI', x + fx * 0.5, -36); }
  } else if (hat === 'santa') {
    poly(c, [x - 9, -29, x + 9, -29, x + 7, -38, x - fx * 2, -45, x - 12, -40], '#c8262f'); poly(c, [x - 9, -29, x - 2, -29, x - 3, -40, x - 12, -40], '#ea4a4a');
    poly(c, [x - 3, -44, x - 12, -40, x - 15, -33, x - 11, -32], '#c8262f'); oval(c, x - 13.4, -31.4, 3.4, 3.4, '#ffffff'); oval(c, x - 14.2, -32.2, 1.5, 1.4, '#eaf6ff');
    c.beginPath(); c.roundRect(x - 10.4, -31.6, 20.8, 5.2, 2.6); c.fillStyle = '#ffffff'; c.fill(); c.fillStyle = 'rgba(150,180,205,.35)'; c.fillRect(x - 9, -28.2, 18, 1.4);
  } else if (hat === 'captain') {
    poly(c, [x - 8, -30, x + 8, -30, x + 10.5, -38, x + 3, -40.5, x - 10.5, -38], '#f7f7f2');
    poly(c, [x + 2, -30, x + 8, -30, x + 10.5, -38, x + 4, -40], '#d9dfe0');
    poly(c, [x - 8, -33, x + 8, -33, x + 8, -29, x - 8, -29], '#1e3553');
    if (!back) { oval(c, x + fx * 2, -28, 8, 2.4, '#14202c'); oval(c, x + fx * 3, -34, 2, 2.2, '#ffd66e'); }
  } else if (hat === 'frog') {
    c.beginPath(); c.ellipse(x, -29.5, 8.8, 9.2, 0, Math.PI, 0); c.fillStyle = '#7fb52e'; c.fill();
    poly(c, [x - 8.8, -31, x + 8.8, -31, x + 8.8, -28, x - 8.8, -28], '#5b7a1f');
    for (const s of [-1, 1]) {
      oval(c, x + s * 5, -38, 3.8, 3.8, '#7fb52e');
      if (!back) { oval(c, x + s * 5 + fx, -38, 2.5, 2.6, '#fff8e4'); oval(c, x + s * 5 + fx * 1.8, -37.7, 1.2, 1.5, '#2a2230'); }
    }
  } else if (hat === 'light') {
    for (const [y, w1, w2, h, col] of [[-29, 8, 7.2, 3.2, '#f7f7f2'], [-32.2, 7.2, 6.4, 3.2, '#e4573d'], [-35.4, 6.4, 5.8, 3, '#f7f7f2']] as const) poly(c, [x - w1, y, x + w1, y, x + w2, y - h, x - w2, y - h], col);
    poly(c, [x - 7, -38, x + 7, -38, x + 7, -39.6, x - 7, -39.6], '#1e3553');
    poly(c, [x - 4, -39.6, x + 4, -39.6, x + 4, -44, x - 4, -44], '#ffe58a'); oval(c, x, -41.8, 2.2, 1.8, '#fffbe0');
    poly(c, [x - 5.6, -44, x + 5.6, -44, x, -48.5], '#c8432d');
  } else if (hat === 'shroom') {
    c.beginPath(); c.moveTo(x - 12, -29); c.bezierCurveTo(x - 12, -45, x + 12, -45, x + 12, -29); c.quadraticCurveTo(x, -26, x - 12, -29); c.fillStyle = '#1f9a8e'; c.fill();
    oval(c, x - 3, -36.5, 6.5, 3.4, '#55d8bf');
    for (const [dx, y, r] of [[-7, -32.5, 1.8], [0.5, -34.5, 2.2], [7, -32.5, 1.7], [-2, -39, 1.4], [4.5, -38, 1.2]]) oval(c, x + dx, y, r, r * 0.9, '#e6fff6');
  } else if (hat === 'angler') {
    oval(c, x, -29.6, 11.4, 4.4, '#5b6b3c');
    oval(c, x, -30.4, 10.8, 3.7, '#8c9c5a');
    poly(c, [x - 7, -30, x + 7, -30, x + 5.8, -39.5, x - 5.8, -39.5], '#9dae68');
    poly(c, [x + 2, -30, x + 7, -30, x + 5.8, -39.5, x + 3, -39.5], '#74844a');
    oval(c, x, -39.5, 5.8, 1.9, '#b4c47e');
    c.fillStyle = '#4b3a2a'; c.fillRect(x - 6.8, -33.6, 13.6, 2.4);
    for (const [dx, col] of [[-4.6, '#e4573d'], [0.4, '#ffd66e'], [5, '#5fc4d8']] as const) { oval(c, x + dx, -33.6, 1.5, 2.3, col); oval(c, x + dx, -35.8, 0.8, 0.8, '#f7f7f2'); }
  } else if (hat === 'crown') {
    poly(c, [x - 8, -30, x + 8, -30, x + 9.5, -41, x + 4.4, -35.5, x, -42.5, x - 4.4, -35.5, x - 9.5, -41], '#f6c945');
    poly(c, [x + 2, -30, x + 8, -30, x + 9.5, -41, x + 4.4, -35.5], '#c98f1d');
    poly(c, [x - 8, -31.5, x + 8, -31.5, x + 8, -28.4, x - 8, -28.4], '#ffe58a');
    for (const [dx, y, col] of [[-9.5, -41, '#e4573d'], [0, -42.8, '#5fc4d8'], [9.5, -41, '#e4573d']] as const) oval(c, x + dx, y, 1.6, 1.6, col);
    if (!back) for (const [dx, col] of [[-4.5, '#5fc4d8'], [0, '#e4573d'], [4.5, '#5fc4d8']] as const) oval(c, x + dx + fx, -30, 1.3, 1.2, col);
  } else {
    // Der Stöpsel, falsch herum aufgesetzt.
    poly(c, [x - 7, -29, x + 7, -29, x + 9.5, -38, x - 9.5, -38], '#c8432d');
    poly(c, [x + 2, -29, x + 7, -29, x + 9.5, -38, x + 4, -38], '#9b3120');
    oval(c, x, -38.5, 11, 3.6, '#e4573d'); oval(c, x, -39.3, 11, 3.4, '#ff7a5c'); oval(c, x, -39.3, 7, 1.9, '#e4573d');
    c.strokeStyle = '#dfe5e6'; c.lineWidth = 1.5;
    c.beginPath(); c.arc(x, -42.6, 2.6, 0, 7); c.stroke();
    for (const [dx, dy] of [[4.4, -43], [8, -41.4], [11, -38.4], [12.4, -34.6]]) { c.beginPath(); c.ellipse(x + dx, dy, 2.2, 1.5, dx / 9, 0, 7); c.stroke(); }
  }
}

/** Figur mit Strohhut. swing läuft beim Schlag von 0 bis 1, sonst -1. */
export function drawPlayer(c: Ctx, x: number, y: number, unit: number, p: PlayerPose, lying = false) {
  const k = unit / U;
  if (p.depth < 0.35) blob(c, x + 2 * k, y + 2 * k, 11 * k, 5 * k);
  inked(c, x, y, unit, 1.9, (q) => {
    if (p.tuck) { q.translate(0, -14 * k); q.scale(1.12, 0.86); q.translate(0, 14 * k); }
    if (p.roll !== undefined) {
      // Ein Purzelbaum um die Körpermitte.
      q.translate(0, -14 * k);
      q.rotate(p.roll * Math.PI * 2 * (Math.cos(p.facing) < 0 ? -1 : 1));
      q.scale(0.86, 0.86);
      q.translate(0, 14 * k);
    }
    paintPlayer(q, unit, p);
  });
  if (p.depth > 0.08 && !lying) ripple(c, x, y + k, 12 * k, p.walk, p.moving);
}

/** Fünfzackiger Stern mit dunklem Rand. */
export function star(c: Ctx, x: number, y: number, r: number) {
  c.beginPath();
  for (let i = 0; i < 10; i++) { const a = -Math.PI / 2 + i * Math.PI / 5, d = i % 2 ? r * 0.45 : r; c.lineTo(x + Math.cos(a) * d, y + Math.sin(a) * d); }
  c.closePath(); c.lineJoin = 'round'; c.strokeStyle = '#7a4a12'; c.lineWidth = r * 0.45; c.stroke(); c.fillStyle = '#ffd66e'; c.fill();
}

/** Weicher Schatten unter einer Figur. */
function blob(c: Ctx, x: number, y: number, rx: number, ry: number) {
  c.fillStyle = 'rgba(14,26,40,.16)';
  for (const s of [1.12, 0.92, 0.7]) { c.beginPath(); c.ellipse(x, y, rx * s, ry * s, 0, 0, 7); c.fill(); }
}

/** Ringe im Wasser um alles, was darin watet. */
function ripple(c: Ctx, x: number, y: number, r: number, time: number, moving: boolean) {
  for (const o of moving ? [0, 0.5] : [0]) {
    const t = (time * 0.9 + o) % 1, s = moving ? 1 + t * 0.9 : 1;
    c.strokeStyle = `rgba(234,252,244,${moving ? 0.75 * (1 - t) : 0.6})`;
    c.lineWidth = r * 0.12;
    c.beginPath(); c.ellipse(x, y, r * s, r * 0.38 * s, 0, 0, 7); c.stroke();
  }
}

function healthBar(c: Ctx, x: number, y: number, k: number, v: number) {
  if (v >= 1) return;
  c.fillStyle = 'rgba(16,32,40,.8)'; c.beginPath(); c.roundRect(x - 11 * k, y, 22 * k, 3.8 * k, 1.9 * k); c.fill();
  c.fillStyle = v > 0.4 ? '#ffd66e' : '#ff7a55'; c.beginPath(); c.roundRect(x - 10.2 * k, y + 0.8 * k, 20.4 * k * Math.max(0.08, v), 2.2 * k, 1.1 * k); c.fill();
}

function paintPlayer(c: Ctx, unit: number, p: PlayerPose) {
  const k = unit / U, fx = Math.cos(p.facing), fy = Math.sin(p.facing);
  const step = p.moving ? Math.sin(p.walk * 13) : 0, bob = p.moving ? Math.abs(Math.cos(p.walk * 13)) * 1.6 : 0;
  const sunk = Math.min(1, Math.max(0, p.depth)) * 13;
  c.save();
  c.scale(k, k);
  c.beginPath();
  c.rect(-40, -70, 80, 72 + (sunk > 1 ? 1 : 12));
  c.clip();
  c.translate(0, sunk - bob);
  // Im Lauf legt er sich nach vorn, im Stehen atmet er.
  const breath = p.moving || p.roll !== undefined ? 0 : Math.sin(p.walk * 2.4) * 0.5;
  if (p.moving && p.roll === undefined) c.transform(1, 0, -fx * 0.13, 1, 0, 0);
  const skin = '#d99a6c', wear = p.wear ?? 'stripes', shirt = p.hurt ? '#ffffff' : { stripes: '#f3ead2', hawaii: '#1f9aa0', vest: '#f3ead2', trunks: '#d99a6c', page: '#b3263a', robe: '#fdfbf4' }[wear], back = fy < -0.3;
  if (p.rest) {
    // Sitzend: Die Beine liegen zum Feuer hin ausgestreckt.
    c.translate(0, 6);
    for (const s of [-1, 1]) { const x = s * 3 + fx * 11, y = -4.5 + s * (Math.abs(fx) > 0.5 ? 1.6 : 0) + Math.max(0, fy) * 6; c.strokeStyle = wear === 'trunks' ? skin : s < 0 ? '#28506a' : '#2f5d73'; c.lineWidth = 5; c.lineCap = 'round'; c.beginPath(); c.moveTo(s * 3, -7.5); c.lineTo(x, y); c.stroke(); oval(c, x + fx * 2, y - 0.6, 2.7, 2.5, '#d99a6c'); }
  } else if (sunk < 8) {
    poly(c, [-6, -8, -1, -8, -1.5, 1 + step * 2.4, -5.5, 1 + step * 2.4], wear === 'trunks' ? skin : '#2f5d73');
    poly(c, [1, -8, 6, -8, 5.5, 1 - step * 2.4, 1.5, 1 - step * 2.4], wear === 'trunks' ? '#c98a5e' : '#28506a');
  }
  const tool = () => {
    if (p.rest) {
      const a = p.facing, hx = Math.cos(a) * 9, hy = Math.sin(a) * 6 - 12, ex = hx + Math.cos(a) * 17, ey = hy + Math.sin(a) * 12 - 2 + breath;
      line(c, [fx * 4, -15, hx, hy], skin, 4); line(c, [hx - Math.cos(a) * 3, hy + 1, ex, ey], '#7a5230', 1.7);
      c.save(); c.translate(ex, ey); c.rotate(a * 0.5); c.beginPath(); c.roundRect(-3.4, -3, 6.8, 6, 2); c.fillStyle = '#fff6e6'; c.fill(); c.fillStyle = 'rgba(176,108,44,.55)'; c.fillRect(-3.2, 0.6, 6.4, 2); c.restore();
      oval(c, hx, hy, 2.6, 2.6, skin);
      return;
    }
    const wide = p.swing >= 0 ? (p.swing < 0.35 ? -1.3 + p.swing * 6 : 0.8 - (p.swing - 0.35) * 1.2) : 0.5;
    const a = p.facing + ((p.tool === 'spear' || p.tool === 'glass' || p.tool === 'sling') ? 0 : wide * (fx < 0 ? -1 : 1));
    const reach = p.tool === 'spear' || p.tool === 'glass' ? 9 + (p.swing >= 0 ? Math.sin(p.swing * Math.PI) * 13 : 0) : 11;
    const hx = Math.cos(a) * reach, hy = Math.sin(a) * reach * 0.75 - 13;
    c.strokeStyle = skin; c.lineWidth = 4; c.lineCap = 'round';
    c.beginPath(); c.moveTo(fx * 4, -15); c.lineTo(hx, hy); c.stroke();
    if (p.tool) {
      const s = toolSprite(p.tool, p.fine);
      c.save(); c.translate(hx, hy); c.rotate(a + Math.PI / 4 + (p.tool === 'spear' || p.tool === 'glass' ? 0 : -0.2));
      c.drawImage(s.image, -s.ax + 5, -s.ay - 5, s.w, s.h);
      c.restore();
      if (p.fine && (p.tool === 'spear' || p.tool === 'glass')) drawFlame(c, hx + Math.cos(a) * 22, hy + Math.sin(a) * 22 + 2, U * 0.55, p.walk, p.fire);
    }
    oval(c, hx, hy, 2.6, 2.6, skin);
  };
  // Der freie Arm schwingt gegen den Schritt und holt beim Schlagen Schwung.
  const free = () => {
    const side = fx < -0.2 ? 1 : fx > 0.2 ? -1 : back ? 1 : -1, sway = p.moving ? step * 5 : p.swing >= 0 ? -5 * Math.sin(p.swing * Math.PI) : 0;
    const hx = side * 9.5 + sway * (Math.abs(fx) > 0.4 ? 1 : 0.25), hy = -9.5 + breath * 0.6 - Math.abs(sway) * 0.35;
    c.strokeStyle = wear === 'page' && !p.hurt ? '#8f1d2f' : wear === 'robe' && !p.hurt ? '#e9ebe6' : '#c4865a'; c.lineWidth = 3.8; c.lineCap = 'round';
    c.beginPath(); c.moveTo(side * 6.6, -17.4 - breath); c.lineTo(hx, hy); c.stroke();
    oval(c, hx, hy + 0.4, 2.4, 2.4, skin);
  };
  if (!back) free();
  if (back) tool();
  c.beginPath(); c.roundRect(-8, -21 - breath, 16, 15 + breath, 5); c.fillStyle = shirt; c.fill();
  c.save(); c.clip();
  if (p.hurt) { /* beim Treffer blitzt alles weiß */ }
  else if (wear === 'stripes') for (const sy of [-18, -12.5]) { c.fillStyle = p.stripes ?? '#e4573d'; c.fillRect(-9, sy, 18, 2.6); }
  else if (wear === 'hawaii') {
    for (const [x, y, col] of [[-5, -18, '#ffd66e'], [1, -14, '#ff8ba0'], [6, -18.5, '#ffd66e'], [-5.5, -10, '#ff8ba0'], [5.5, -9.5, '#ffd66e']] as const) {
      for (let a = 0; a < 5; a++) oval(c, x + Math.cos(a * 1.257) * 1.5, y + Math.sin(a * 1.257) * 1.5, 1.1, 1.1, col);
      oval(c, x, y, 0.8, 0.8, '#fff3d6');
    }
    if (!back) poly(c, [-3, -22, 3, -22, 0, -16.5], skin);
  } else if (wear === 'vest') {
    c.fillStyle = '#ff7a2c'; c.fillRect(-9, -22, 18, 17);
    c.fillStyle = '#fff3d6'; c.fillRect(-9, -13.5, 18, 2.6);
    if (!back) { c.fillStyle = '#b84a12'; c.fillRect(-0.7, -22, 1.4, 17); c.fillStyle = '#2b3238'; c.fillRect(-2.4, -17.6, 4.8, 2.2); }
  } else if (wear === 'robe') {
    c.fillStyle = '#7fc4d6'; c.fillRect(-9, -13.4, 18, 2.6);
    if (!back) { poly(c, [-3.4, -22, 3.4, -22, 0, -14], skin); line(c, [-3.8, -22, 0, -13.6, 3.8, -22], '#7fc4d6', 1.6); oval(c, 5, -16.4, 1.7, 1.5, '#ffd66e'); }
  } else if (wear === 'page') {
    if (!back) for (const s of [-1, 1]) for (const y of [-17.5, -14, -10.5]) oval(c, s * 3, y, 1.1, 1.1, '#ffd66e');
    c.fillStyle = '#ffd66e'; c.fillRect(-9, -21.5, 18, 1.8); c.fillRect(-9, -7.6, 18, 1.4);
  } else if (!back) for (const s of [-1, 1]) oval(c, s * 3.6, -16, 0.8, 0.8, '#b06f48');
  c.fillStyle = 'rgba(30,40,70,.16)'; c.fillRect(3, -22, 6, 20);
  c.restore();
  if (wear === 'robe' && !p.hurt) {
    // Der Bademantel reicht bis zu den Knien, der Gürtel baumelt.
    poly(c, [-8, -10, 8, -10, 9.2, -2, -9.2, -2], '#fdfbf4'); poly(c, [3, -10, 8, -10, 9.2, -2, 4, -2], '#dfe3e2');
    if (!back) { line(c, [0, -11, 0.4, -2.4], '#cfd8d8', 1); line(c, [-1.4, -11.6, -3 - step, -5], '#7fc4d6', 1.7); }
  }
  if (wear === 'trunks' && !p.hurt) {
    poly(c, [-8, -11, 8, -11, 8.4, -2.5, 0.7, -2.5, 0, -5, -0.7, -2.5, -8.4, -2.5], '#ffd66e');
    for (const [sx, sy] of [[-5, -8], [0.5, -8.4], [5.4, -7.4], [-4, -4.6], [4, -4.4]]) oval(c, sx, sy, 1.2, 1.2, '#e4573d');
  }
  if (back) free();
  c.translate(0, -breath * 1.3);
  oval(c, fx * 1.6, -19.6 + fy * 0.4 + breath, 4.4, 2.6, '#b97a50');
  oval(c, fx * 1.6, -26 + fy, 7.2, 7, skin);
  if (!back) {
    for (const s of [-2.8, 2.8]) {
      const ex = fx * 4.2 + s * (1 - Math.abs(fx) * 0.4);
      const blink = !p.weak && (p.walk * 0.31) % 1 > 0.965;
      if (blink) line(c, [ex - 1.4, -24.6 + fy, ex + 1.4, -24.6 + fy], '#2a2230', 0.9);
      else {
        if (p.weak) oval(c, ex, -25 + fy, 2.3, 2.6, '#ffffff');
        oval(c, ex, -25 + fy, p.weak ? 1 : 1.2, p.weak ? 1.2 : 1.7, '#2a2230'); if (!p.weak) oval(c, ex - 0.4, -25.6 + fy, 0.45, 0.5, '#ffffff');
      }
      // Brauen: beim Schlagen grimmig.
      if (p.swing >= 0) line(c, [ex - 1.6, -27.6 + fy + (s < 0 ? -0.6 : 0.6), ex + 1.6, -27.6 + fy + (s < 0 ? 0.6 : -0.6)], '#6a3f24', 1);
      oval(c, ex + Math.sign(s) * 1.1, -22.4 + fy, 1.3, 0.8, 'rgba(226,96,72,.4)');
    }
    if (p.weak) { oval(c, fx * 4.4, -21 + fy, 1.6, 1.3, '#5a2a22'); const drip = (p.walk * 1.3) % 1; c.globalAlpha = 1 - drip * 0.8; oval(c, -8.4, -29 + drip * 7, 1.3, 1.9, '#8fe0f5'); c.globalAlpha = 1; }
    else if (p.swing >= 0) oval(c, fx * 4.4, -21.4 + fy, 1.5, 1.1, '#5a2a22');
    else { c.beginPath(); c.arc(fx * 4.4, -22.6 + fy, 1.5, 0.3, 2.84); c.strokeStyle = '#7d4a30'; c.lineWidth = 0.8; c.stroke(); }
  } else oval(c, 0, -25, 7, 6.4, '#6a3f24');
  drawHat(c, fx * 1.2, fx, back, p.hat ?? 'straw', p.stripes);
  if (p.wave) {
    const hx = 13 + Math.sin(p.walk * 7) * 4;
    c.strokeStyle = skin; c.lineWidth = 4; c.lineCap = 'round';
    c.beginPath(); c.moveTo(7, -17); c.lineTo(hx, -31); c.stroke();
    oval(c, hx, -32, 2.8, 2.8, skin);
  } else if (!back) tool();
  c.restore();
}

/** Farben je Krabbenart: Panzer, Rand, Glanz, Größe. */
const SHELLS = {
  crab: { col: '#e4573d', dark: '#a92f2b', shine: '#ff8a66', size: 1 },
  brute: { col: '#4b4050', dark: '#2b232f', shine: '#6d5f72', size: 1.65 },
  runner: { col: '#2fa7c4', dark: '#17607c', shine: '#93e6f2', size: 0.7 },
  gold: { col: '#ffc62e', dark: '#b5720c', shine: '#fff2ad', size: 0.95 },
  // Nervensägen
  guide: { col: '#3f7fd0', dark: '#214a86', shine: '#8fbcf5', size: 1.35 },
  towel: { col: '#e08a2e', dark: '#9a5316', shine: '#ffc06a', size: 1.35 },
  lotion: { col: '#ee6f8c', dark: '#a83a58', shine: '#ffb3c2', size: 1.35 },
  twin: { col: '#8a5fc0', dark: '#553481', shine: '#c3a0ef', size: 1.35 },
  hermit: { col: '#f0935a', dark: '#a9502c', shine: '#ffc49a', size: 1.05 },
};
export type CrabKind = keyof typeof SHELLS;

/** Blickrichtung in 16 Stufen, damit sich Haltungen wiederholen. */
const step = (angle: number) => (Math.round((angle / Math.PI) * 8) & 15) * Math.PI / 8;

/** Kugelfisch in Badelatschen. swell läuft beim Aufblasen von 0 bis 1, spin dreht ihn im Flug. */
export function drawPuffer(c: Ctx, x: number, y: number, unit: number, o: { angle: number; time: number; id: number; hurt: boolean; swell: number; spin: number; depth: number; calm?: boolean }) {
  const k = unit / U, r = 10.5 * (1 + o.swell * 0.75) + (o.swell > 0 && !o.calm ? Math.sin(o.time * (18 + o.swell * 30)) * 0.8 : 0), walk = o.swell > 0 || o.spin ? 0 : Math.sin(o.time * 13 + o.id), sunk = Math.min(1, Math.max(0, o.depth)) * 8;
  if (o.depth < 0.35 && !o.spin) blob(c, x + k, y + 4 * k, r * 1.1 * k, 5.4 * k);
  c.save();
  c.translate(x, y); c.scale(k, k);
  if (sunk > 1) { c.beginPath(); c.rect(-40, -70, 80, 72); c.clip(); }
  c.translate(walk * 1.2, sunk - r - 3 - Math.abs(walk) * 1.6);
  if (o.spin) c.rotate(o.spin); else c.rotate(walk * 0.09);
  const hot = o.swell > 0 && !o.calm && Math.sin(o.time * (12 + o.swell * 26)) > 0.2, body = o.hurt ? '#ffffff' : hot ? '#ff8a5c' : '#f2b632', belly = o.hurt ? '#ffffff' : '#fff3d6', fx = Math.cos(o.angle), fy = Math.sin(o.angle);
  // Latschen
  for (const s of [-1, 1]) { oval(c, s * 5, r + 1.4 + walk * s * 1.6, 5, 2.6, '#1d2630'); oval(c, s * 5, r + 0.8 + walk * s * 1.6, 4, 1.8, '#3fa7c4'); }
  // Stacheln und Umriss
  const long = 2.6 + o.swell * 5;
  c.beginPath();
  for (let i = 0; i < 32; i++) { const a = (i / 32) * 6.283, q = r + 1.2 + (i % 2 ? long : 0); c.lineTo(Math.cos(a) * q, Math.sin(a) * q * 0.94); }
  c.closePath(); c.fillStyle = '#1d2630'; c.lineJoin = 'round'; c.lineWidth = 1.6; c.strokeStyle = '#1d2630'; c.fill(); c.stroke();
  c.beginPath();
  for (let i = 0; i < 32; i++) { const a = (i / 32) * 6.283, q = r + (i % 2 ? long * 0.8 : 0); c.lineTo(Math.cos(a) * q, Math.sin(a) * q * 0.94); }
  c.closePath(); c.fillStyle = o.hurt ? '#ffffff' : '#c98a1c'; c.fill();
  oval(c, 0, 0, r, r * 0.94, body);
  c.save(); c.beginPath(); c.ellipse(0, 0, r, r * 0.94, 0, 0, 7); c.clip();
  oval(c, 0, r * 0.62, r * 0.95, r * 0.62, belly);
  if (!o.hurt) { for (const [sx, sy] of [[-0.55, -0.5], [0.1, -0.78], [0.6, -0.42], [-0.15, -0.34]]) oval(c, sx * r, sy * r, r * 0.13, r * 0.1, '#a8641a'); oval(c, -r * 0.4, -r * 0.55, r * 0.3, r * 0.15, 'rgba(255,255,255,.5)', -0.5); }
  c.restore();
  // Flossen flattern
  const flap = Math.sin(o.time * 16 + o.id) * 0.35;
  for (const s of [-1, 1]) { c.save(); c.translate(s * r * 0.95, r * 0.05); c.rotate(s * (0.3 + flap)); poly(c, [0, -2.4, s * 7, -5, s * 6, 0, s * 7, 4, 0, 2.4], '#1d2630'); poly(c, [0, -1.4, s * 5.6, -3.6, s * 4.8, 0, s * 5.6, 2.8, 0, 1.4], '#ff9a3c'); c.restore(); }
  if (fy > -0.75) {
    const ex = fx * r * 0.22, ey = -r * 0.16 + fy * r * 0.1, wide = r * 0.4, big = 3.4 + o.swell * 1.3;
    for (const s of [-1, 1]) { oval(c, ex + s * wide, ey, big, big, '#1d2630'); oval(c, ex + s * wide, ey, big - 0.8, big - 0.8, '#ffffff'); oval(c, ex + s * wide + fx * 0.9, ey + fy * 0.7, 1.3, 1.5, '#1d2630'); }
    oval(c, ex, ey + r * 0.46, 2.6 + o.swell * 0.8, 2 + o.swell * 1.6, '#1d2630'); oval(c, ex, ey + r * 0.46, 1.5, 0.9 + o.swell * 1.2, '#d9587f');
    if (o.swell > 0) for (const s of [-1, 1]) oval(c, ex + s * r * 0.62, ey + r * 0.34, 2.6, 1.7, 'rgba(255,90,80,.6)');
  }
  c.restore();
}

interface CrabPose { /** Sonnenbrille der Stammgäste. */ shades?: boolean; kind?: CrabKind; cracked?: boolean;  angle: number; time: number; hurt: boolean; biting: number; depth: number; health: number; id: number }
export function drawCrab(c: Ctx, x: number, y: number, unit: number, o: CrabPose) {
  const k = (unit / U) * SHELLS[o.kind ?? 'crab'].size, house = o.kind === 'hermit' && !o.cracked;
  if (o.depth < 0.35) blob(c, x + k, y + 4 * k, 16 * k, 6.5 * k);
  const reach = o.kind === 'brute' ? 1.9 : house ? 1.7 : 1.2;
  if (unit > 90) inked(c, x, y, unit, reach, (q) => paintCrab(q, unit, o));
  else {
    // Beine in acht Bildern je Schritt, die Schere in vier.
    const pace = o.kind === 'runner' ? 26 : 16, legs = Math.round(((o.time * pace + o.id) / (2 * Math.PI)) * 8) & 7;
    const q = { ...o, angle: step(o.angle), biting: Math.round(o.biting * 4) / 4, depth: o.depth < 0.35 ? 0 : 1, id: 0, time: ((legs / 8) * 2 * Math.PI) / pace };
    inkedPose(c, x, y, unit, reach, `${o.kind}|${o.cracked}|${o.shades}|${q.angle}|${q.hurt}|${q.biting}|${q.depth}|${legs}`, (i) => paintCrab(i, unit, q));
  }
  if (o.depth >= 0.35) ripple(c, x, y + k, 15 * k, o.time + o.id * 0.3, true);
  healthBar(c, x, y - (house ? 34 : 25) * k, k, o.health);
}

function paintCrab(c: Ctx, unit: number, o: CrabPose) {
  const k = unit / U, kind = o.kind ?? 'crab', brute = kind === 'brute', tone = SHELLS[kind], t = o.time * (kind === 'runner' ? 26 : 16) + o.id;
  c.save();
  // Die Panzerkrabbe ist dieselbe Figur in groß, mit dunklem Panzer und glühenden Rissen.
  c.scale(k * tone.size, k * tone.size);
  const col = o.hurt ? '#fff3ea' : tone.col, dark = o.hurt ? '#ffd9c2' : tone.dark;
  c.lineCap = 'round';
  if (o.depth < 0.35) for (const s of [-1, 1]) for (let i = 0; i < 3; i++) {
    const lift = Math.sin(t + i * 2.1 + (s > 0 ? 1.5 : 0)) * 2.4;
    c.strokeStyle = dark; c.lineWidth = 2.4;
    c.beginPath(); c.moveTo(s * 8, -3 + i * 2.4); c.lineTo(s * (15 + i), -6 + i * 3 - Math.max(0, lift)); c.lineTo(s * (17 + i), 2 + i * 3 - Math.max(0, lift)); c.stroke();
  }
  const fx = Math.cos(o.angle) * 3, fy = Math.sin(o.angle) * 3, open = o.biting > 0 ? Math.sin(o.biting * Math.PI) * 5 : 0;
  const claws = () => {
    for (const s of [-1, 1]) {
      const cx = s * (12 - open * 0.8) + fx * 1.8, cy = -9 + fy * 2.2 - open * 0.4;
      c.strokeStyle = dark; c.lineWidth = 3.4;
      c.beginPath(); c.moveTo(s * 8, -5); c.lineTo(cx, cy + 2); c.stroke();
      oval(c, cx, cy, 5, 4.4, col, s * 0.6);
      poly(c, [cx - 1.4, cy - 5.4, cx + s * 1.4, cy, cx + 1.8, cy - 5.6], dark);
    }
  };
  // Das Schneckenhaus sitzt hinten, also auf der abgewandten Seite.
  const house = () => {
    if (kind !== 'hermit' || o.cracked) return;
    const hx = -fx * 1.7, hy = -13 - fy * 0.9;
    c.save(); c.translate(hx, hy); c.scale(fx < 0 ? -1 : 1, 1);
    oval(c, 0, 0, 13, 12.5, o.hurt ? '#fff' : '#b98352'); oval(c, 0.6, -1, 12, 11.2, o.hurt ? '#fff' : '#ecd2a0');
    c.lineCap = 'round'; c.strokeStyle = '#b06c3f'; c.lineWidth = 2.6; c.beginPath();
    for (let i = 0; i <= 34; i++) { const a = i * 0.42 + 0.6, r = 10.6 - i * 0.29; c.lineTo(Math.cos(a) * r, Math.sin(a) * r * 0.94 - 0.6); }
    c.stroke();
    for (const a of [-2.7, -2.1, -1.5, -0.9]) poly(c, [Math.cos(a - 0.16) * 11.4, Math.sin(a - 0.16) * 11, Math.cos(a) * 16, Math.sin(a) * 15.4, Math.cos(a + 0.16) * 11.4, Math.sin(a + 0.16) * 11], '#d9ac74');
    oval(c, -4, -7, 3.4, 1.8, 'rgba(255,250,232,.8)', -0.5);
    c.restore();
  };
  if (fy >= 0) house();
  if (fy < 0) claws();
  oval(c, 0, -3, 12, 8.6, dark);
  oval(c, 0, -5, 12, 8, col);
  oval(c, -3, -8, 6, 2.8, o.hurt ? '#fff' : tone.shine);
  if (brute) {
    c.strokeStyle = '#ff8a3c'; c.lineWidth = 1.5;
    c.beginPath(); c.moveTo(-9, -4); c.lineTo(-4, -6); c.lineTo(-1, -2); c.lineTo(4, -5); c.lineTo(9, -3); c.moveTo(-1, -2); c.lineTo(0, 2); c.stroke();
    for (const s of [-7, 0, 7]) poly(c, [s - 2.4, -10, s, -15 - (s === 0 ? 1 : 0), s + 2.4, -10], '#2b232f');
  }
  for (const [dx, dy] of [[-6, -3], [5, -2], [1, -5], [7, -6]]) oval(c, dx, dy, 1.1, 0.9, dark);
  for (const s of [-1, 1]) {
    c.strokeStyle = dark; c.lineWidth = 1.8;
    c.beginPath(); c.moveTo(s * 3.6 + fx, -9 + fy); c.lineTo(s * 4 + fx, -14 + fy); c.stroke();
    oval(c, s * 4 + fx, -15 + fy, 2.5, 2.7, '#fff8e4');
    oval(c, s * 4 + fx * 1.25, -15 + fy * 1.2, 1.2, 1.5, '#241b2b');
  }
  if (o.shades) shades(c, fx * 1.2, -15 + fy * 1.1, 4.2);
  if (fy < 0) house();
  if (fy >= 0) claws();
  c.restore();
}

interface JellyPose { time: number; hurt: boolean; charge: number; id: number; health: number; angle: number; violet?: boolean }
/** Leuchtqualle: schwebt, pumpt mit dem Schirm und zittert beim Aufladen (charge 0 bis 1). */
export function drawJelly(c: Ctx, x: number, y: number, unit: number, o: JellyPose) {
  const k = unit / U, beat = Math.sin(o.time * 3.2 + o.id), step8 = Math.round(((o.time * 3.2 + o.id) / (2 * Math.PI)) * 12) % 12, pump = Math.sin((step8 / 12) * 2 * Math.PI);
  const shake = o.charge > 0 ? Math.sin(o.time * 90) * 1.2 * o.charge * k : 0, up = (17 + beat * 2.4) * k;
  blob(c, x, y + 2 * k, 10 * k, 4 * k);
  const glow = o.violet ? '215,120,255' : '110,235,255', r = (24 + o.charge * 16) * k, g = c.createRadialGradient(x, y - up - 8 * k, 0, x, y - up - 8 * k, r);
  g.addColorStop(0, `rgba(${glow},${0.34 + o.charge * 0.45})`); g.addColorStop(1, `rgba(${glow},0)`);
  c.globalCompositeOperation = 'lighter'; c.fillStyle = g; c.fillRect(x - r, y - up - 8 * k - r, r * 2, r * 2); c.globalCompositeOperation = 'source-over';
  const lit = Math.round(o.charge * 3) / 3, tones = o.hurt || (o.charge > 0.6 && Math.sin(o.time * 40) > 0) ? ['#e6fbff', '#ffffff', '#ffffff', '#ffffff'] : o.violet ? ['#6a2f9e', '#a653d8', '#dd9bff', '#ffe6ff'] : ['#1f6fa8', '#36aede', '#8fe6fb', '#ecffff'];
  const paint = (q: Ctx) => {
    q.save(); q.scale(k, k);
    // Fangarme wehen hinterher.
    for (let i = -3; i <= 3; i++) {
      const sway = Math.sin((step8 / 12) * 2 * Math.PI + i * 0.9) * 2.6, len = i % 2 ? 14 : 18;
      q.beginPath(); q.moveTo(i * 2.7, -2); q.bezierCurveTo(i * 3.2 + sway, 3, i * 2.6 - sway, len * 0.6, i * 3 + sway * 0.8, len); q.strokeStyle = i % 2 ? tones[2] : tones[1]; q.lineWidth = i % 2 ? 1.5 : 2.3; q.lineCap = 'round'; q.stroke();
    }
    const w = 12.5 + pump * 1.4, h = 15 - pump * 1.6;
    q.beginPath(); q.moveTo(-w, 0); q.bezierCurveTo(-w, -h * 1.35, w, -h * 1.35, w, 0);
    for (let i = 3; i >= -3; i--) q.quadraticCurveTo((i + 0.5) * w * 0.286, 3.6, (i - 0.5) * w * 0.286, 0);
    q.closePath(); q.fillStyle = tones[0]; q.fill();
    q.save(); q.clip();
    oval(q, -0.6, -h * 0.52, w * 0.92, h * 0.62, tones[1]); oval(q, -3, -h * 0.72, w * 0.56, h * 0.3, tones[2]);
    oval(q, -5, -h * 0.82, 2.6, 1.5, tones[3], -0.4);
    for (const [px, py] of [[7, -8], [3.6, -10.6], [8.6, -4.6]]) oval(q, px, py, 1.2, 1.2, tones[3]);
    q.restore();
    const lx = Math.cos(o.angle) * 1.6, ly = Math.sin(o.angle) * 0.8;
    for (const s of [-1, 1]) { oval(q, s * 4.4, -4.4, 2.7, 3.1, '#ffffff'); oval(q, s * 4.4 + lx, -4.2 + ly, 1.4, 1.8, '#1b2340'); }
    if (lit > 0) { q.beginPath(); q.arc(0, 0.2, 2, 0, 7); q.fillStyle = '#1b2340'; q.fill(); }
    else { q.beginPath(); q.arc(0, -1.8, 2, 0.3, Math.PI - 0.3); q.strokeStyle = '#1b2340'; q.lineWidth = 1.1; q.stroke(); }
    q.restore();
  };
  if (unit > 90) inked(c, x + shake, y - up, unit, 1.2, paint);
  else inkedPose(c, x + shake, y - up, unit, 1.2, `qualle|${step8}|${tones[0]}|${step(o.angle)}|${lit > 0}`, (q) => { paint(q); });
  healthBar(c, x, y - 42 * k, k, o.health);
}

/** Boss je Landschaft: die bekannte Figur in riesig, mit Krone. cast läuft beim Ausholen von 0 bis 1. */
export function drawBoss(c: Ctx, x: number, y: number, unit: number, o: { look: 'beach' | 'jungle' | 'volcano' | 'glow'; angle: number; time: number; hurt: boolean; biting: number; depth: number; id: number; cast: number }) {
  const lift = o.cast > 0 ? Math.sin(o.cast * Math.PI * 0.5) : 0, sit = 1 + lift * 0.08, breath = 1 + Math.sin(o.time * 2.2) * 0.012;
  c.save();
  c.translate(x, y);
  c.scale(sit * (2 - breath), sit * breath);
  const pose = { angle: o.angle, time: o.time * 0.45, hurt: o.hurt, biting: o.cast > 0 ? 0.5 : o.biting, depth: o.depth, health: 1, id: o.id };
  let top: number, wide: number;
  const wear = { angle: o.angle, time: o.time, hurt: o.hurt, cast: o.cast, lift, depth: o.depth }, dressed = (paint: typeof dressBack) => { c.save(); c.scale(unit / U, unit / U); paint(c, o.look, wear); c.restore(); };
  dressed(dressBack);
  if (o.look === 'jungle') {
    drawFrog(c, 0, 0, unit * 2.7, { angle: o.angle, hurt: o.hurt, puff: lift, air: o.cast > 0 ? 0 : Math.abs(Math.sin(o.time * 3)) * 2, depth: o.depth, health: 1 });
    top = -1.3; wide = 0.58;
  } else if (o.look === 'glow') {
    drawJelly(c, 0, 0, unit * 2.6, { time: o.time * 0.6, hurt: o.hurt, charge: o.cast, id: o.id, health: 1, angle: o.angle, violet: true });
    top = -2.42; wide = 0.62;
  } else {
    drawCrab(c, 0, 0, unit * (o.look === 'volcano' ? 1.75 : 2.75), { ...pose, kind: o.look === 'volcano' ? 'brute' : 'crab' });
    top = o.look === 'volcano' ? -1.4 : -1.22; wide = 0.44;
  }
  dressed(dressFront);
  // Die Krone sitzt zwischen den Augen.
  const k = (unit * wide) / 16, cx = Math.cos(o.angle) * unit * 0.12, cy = unit * top + Math.sin(o.angle) * unit * 0.1;
  c.translate(cx, cy);
  c.rotate(Math.sin(o.time * 2.2) * 0.05);
  c.scale(k, k);
  const crown = [-8, 0, 8, 0, 10, -12, 4.6, -5.6, 0, -14, -4.6, -5.6, -10, -12];
  c.lineJoin = 'round'; c.strokeStyle = '#1d2630'; c.lineWidth = 2.6; c.beginPath();
  for (let i = 0; i < crown.length; i += 2) c.lineTo(crown[i], crown[i + 1]);
  c.closePath(); c.stroke();
  poly(c, crown, '#f6c945'); poly(c, [2, 0, 8, 0, 10, -12, 4.6, -5.6], '#c98f1d'); poly(c, [-8, -2, 8, -2, 8, 1.6, -8, 1.6], '#ffe58a');
  for (const [dx, dy, col] of [[-10, -12, '#e4573d'], [0, -14, '#5fc4d8'], [10, -12, '#e4573d'], [-4, -0.2, '#5fc4d8'], [4, -0.2, '#e4573d']] as const) oval(c, dx, dy, 1.7, 1.7, col);
  c.restore();
}

/** Farben des Feuers von außen nach innen, dazu der Lichtschein. */
export const FLAME: Record<Look['fire'], { colors: [string, string, string]; glow: string }> = {
  warm: { colors: ['#e4573d', '#ff9a3c', '#ffe58a'], glow: '255,140,50' },
  green: { colors: ['#1f9e5a', '#5fd36a', '#e6ffb0'], glow: '80,220,110' },
  violet: { colors: ['#7a3fc0', '#b978ee', '#f3d9ff'], glow: '170,100,240' },
  rainbow: { colors: ['#ff4f8b', '#ffd24a', '#8df5e6'], glow: '255,150,210' },
  blue: { colors: ['#2864d8', '#4fb0f5', '#dff6ff'], glow: '80,150,255' },
};
export function drawFlame(c: Ctx, x: number, y: number, unit: number, time: number, fire: Look['fire'] = 'warm') {
  const [outer, middle, inner] = FLAME[fire].colors;
  const k = unit / U;
  c.save();
  c.translate(x, y);
  c.scale(k, k);
  for (const [w, h, col, sp] of [[8, 24, outer, 9], [6, 18, middle, 12], [3.4, 11, inner, 15]] as const) {
    const sway = Math.sin(time * sp) * 2, tall = h * (0.88 + Math.sin(time * sp * 1.4) * 0.12);
    c.beginPath();
    c.moveTo(-w, 3);
    c.bezierCurveTo(-w * 1.2, -tall * 0.5, sway - 1, -tall * 0.5, sway, -tall);
    c.bezierCurveTo(sway + 2, -tall * 0.6, w * 1.2, -tall * 0.4, w, 3);
    c.quadraticCurveTo(0, 7, -w, 3);
    c.fillStyle = col;
    c.fill();
  }
  c.restore();
}

/** puff läuft vor dem Spucken von 0 bis 1: Die Kehle bläht sich auf. air ist die Sprunghöhe. */
export function drawFrog(c: Ctx, x: number, y: number, unit: number, o: FrogPose) {
  const k = unit / U;
  if (o.depth < 0.35) blob(c, x + k, y + 4 * k, (14 - o.air * 0.25) * k, (5.5 - o.air * 0.1) * k);
  if (unit > 90) inked(c, x, y - o.air * k, unit, 1.2, (q) => paintFrog(q, unit, o));
  else {
    const q = { ...o, angle: step(o.angle), puff: Math.round(o.puff * 5) / 5, air: Math.round(o.air) };
    inkedPose(c, x, y - o.air * k, unit, 1.2, `frosch|${o.shades}|${q.angle}|${q.hurt}|${q.puff}|${q.air}`, (i) => paintFrog(i, unit, q));
  }
  if (o.depth >= 0.35 && o.air < 2) ripple(c, x, y + k, 13 * k, 0, false);
  healthBar(c, x, y - (25 + o.air) * k, k, o.health);
}

/** Sonnenbrille mit Goldrand, gap ist der halbe Augenabstand. */
function shades(c: Ctx, x: number, y: number, gap: number) {
  c.fillStyle = '#ffc62e'; c.fillRect(x - gap - 3.6, y - 2.6, gap * 2 + 7.2, 1.9);
  for (const s of [-1, 1]) {
    oval(c, x + s * gap, y, 4, 3.5, '#ffc62e'); oval(c, x + s * gap, y + 0.2, 3.1, 2.7, '#241b2b');
    oval(c, x + s * gap - 1, y - 0.8, 1, 0.7, '#9fd0ff', -0.5);
  }
}

interface FrogPose { shades?: boolean; angle: number; hurt: boolean; puff: number; air: number; depth: number; health: number }
function paintFrog(c: Ctx, unit: number, o: FrogPose) {
  const k = unit / U, fx = Math.cos(o.angle), fy = Math.sin(o.angle);
  const col = o.hurt ? '#fffbe0' : '#a9c934', dark = o.hurt ? '#efe7b0' : '#5b7a1f', spot = o.hurt ? '#fff' : '#6a3a86';
  c.save();
  c.scale(k, k);
  for (const s of [-1, 1]) {
    oval(c, s * 10, 1 + o.air * 0.3, 5, 4, dark, s * 0.5);
    poly(c, [s * 9, 3 + o.air * 0.3, s * 16, 5 + o.air * 0.5, s * 8, 6 + o.air * 0.5], dark);
  }
  oval(c, 0, -3, 11.5, 8.5, dark);
  oval(c, 0, -5, 11.5, 8, col);
  for (const [dx, dy, r] of [[-6, -6, 2.2], [1, -9, 1.8], [7, -5, 2], [-1, -4, 1.4]]) oval(c, dx - fx * 2, dy - fy, r, r * 0.8, spot);
  if (fy > -0.4) {
    const r = 4 + o.puff * 4.5;
    oval(c, fx * 5, -1 + fy * 2, r, r * 0.8, o.puff > 0 ? '#d66ad0' : '#e6e59a');
    c.beginPath(); c.moveTo(fx * 5 - 5, -4 + fy * 2); c.quadraticCurveTo(fx * 5, -2 + fy * 2, fx * 5 + 5, -4 + fy * 2); c.strokeStyle = dark; c.lineWidth = 1.4; c.stroke();
  }
  for (const s of [-1, 1]) {
    oval(c, s * 6 + fx * 2, -12 + fy, 4, 4, dark);
    oval(c, s * 6 + fx * 2.6, -12.4 + fy, 3, 3, '#fff8e4');
    oval(c, s * 6 + fx * 3.6, -12.2 + fy * 1.8, 1.7, 1.3, '#241b2b');
  }
  if (o.shades) shades(c, fx * 3.2, -12.4 + fy * 1.4, 5.8);
  c.restore();
}

/** Kevin. fly ist die Flughöhe in Feldern, flap der Flügelschlag. Zahm trägt er ein rotes Halstuch. */
export function drawGull(c: Ctx, x: number, y: number, unit: number, o: { left: boolean; tame: boolean; fly: number; flap: number; look: number; santa?: boolean }) {
  const k = unit / U, up = o.fly * unit, wing = Math.round(Math.sin(o.flap) * 4) / 4, look = Math.round(o.look * 2) / 2;
  blob(c, x + k, y + 2 * k, (9 - o.fly * 2.4) * k, (3.6 - o.fly) * k);
  inkedPose(c, x, y - up, unit, 1.1, `kevin|${o.santa}|${o.left}|${o.tame}|${o.fly > 0.1}|${o.fly > 0.1 ? wing : look}`, (q) => {
    q.save();
    q.scale(o.left ? -k : k, k);
    if (o.fly > 0.1) {
      poly(q, [-3, -9, -11, -10 - wing * 13, -19, -7 - wing * 15, -8, -5], '#8fa3b0');
      poly(q, [-17, -8 - wing * 14, -19, -7 - wing * 15, -14, -6 - wing * 11], '#2b3640');
      poly(q, [-12, -6, -19, -8, -18, -3], '#e6edf0');
      oval(q, 0, -7, 11, 6, '#ffffff', -0.1);
      oval(q, 1, -4.6, 8, 3.2, '#d9e4ea');
      oval(q, 10, -11, 5.2, 4.8, '#ffffff');
      poly(q, [3, -9, 0, -11 - wing * 15, 9, -9 - wing * 20, 9, -7], '#b4c4ce');
      poly(q, [3, -10.4 - wing * 17, 9, -9 - wing * 20, 7, -8 - wing * 14], '#2b3640');
    } else {
      for (const s of [-2, 3]) line(q, [s, -3, s, 2, s + 3, 2], '#f0923a', 1.6);
      poly(q, [-8, -9, -18, -7, -9, -4], '#2b3640');
      oval(q, 0, -8, 10.5, 6.6, '#ffffff', -0.15);
      oval(q, -2.5, -8.6, 8.4, 4.6, '#a9bac5', -0.1);
      oval(q, 7, -14, 4, 6, '#ffffff');
      oval(q, 8.4 + look, -18, 5.4, 5, '#ffffff');
    }
    const hx = o.fly > 0.1 ? 10 : 8.4 + look, hy = o.fly > 0.1 ? -11 : -18;
    poly(q, [hx + 4, hy - 1.6, hx + 12, hy + 0.8, hx + 11, hy + 2.8, hx + 4, hy + 2.6], '#ffb02e');
    oval(q, hx + 9.6, hy + 2.2, 1.2, 1, '#e4573d');
    oval(q, hx + 1.6, hy - 0.8, 1.5, 1.7, '#241b2b');
    line(q, [hx - 0.6, hy - 3.2, hx + 3.6, hy - 2.4], '#5c6a74', 1.2);
    if (o.santa) { poly(q, [hx - 5, hy - 3.4, hx + 4, hy - 4, hx - 1, hy - 11, hx - 8, hy - 8], '#d8323a'); oval(q, hx - 8, hy - 7, 2, 2, '#ffffff'); line(q, [hx - 4.6, hy - 3.6, hx + 3.8, hy - 4.2], '#ffffff', 2.4); }
    if (o.tame) {
      const ny = hy + 5;
      poly(q, [hx - 6, ny - 1.6, hx + 3.4, ny - 0.6, hx + 2.8, ny + 2.4, hx - 6.4, ny + 1.6], '#e4573d');
      poly(q, [hx - 4, ny + 1, hx - 9, ny + 5, hx - 3, ny + 5], '#c43f2a');
    }
    q.restore();
  });
}
