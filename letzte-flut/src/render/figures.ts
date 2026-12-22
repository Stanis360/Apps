import { oval, poly, toolSprite, U } from './sprites';
import type { ToolId } from '../logic/balance';

type Ctx = CanvasRenderingContext2D;

export interface PlayerPose { facing: number; walk: number; moving: boolean; swing: number; tool: ToolId | null; hurt: boolean; depth: number;
  /** Andere Urlauber: Farbe der Streifen und ein winkender Arm. */
  stripes?: string; wave?: boolean }

/** Figur mit Strohhut. swing läuft beim Schlag von 0 bis 1, sonst -1. */
export function drawPlayer(c: Ctx, x: number, y: number, unit: number, p: PlayerPose) {
  const k = unit / U, fx = Math.cos(p.facing), fy = Math.sin(p.facing);
  const step = p.moving ? Math.sin(p.walk * 13) : 0, bob = p.moving ? Math.abs(Math.cos(p.walk * 13)) * 1.6 : 0;
  const sunk = Math.min(1, Math.max(0, p.depth)) * 13;
  c.save();
  c.translate(x, y);
  c.scale(k, k);
  oval(c, 2, 2, 10, 4.5, 'rgba(18,40,48,.3)');
  c.beginPath();
  c.rect(-40, -70, 80, 72 + (sunk > 1 ? 1 : 12));
  c.clip();
  c.translate(0, sunk - bob);
  const skin = '#d99a6c', shirt = p.hurt ? '#ffffff' : '#f3ead2', back = fy < -0.3;
  if (sunk < 8) {
    poly(c, [-6, -8, -1, -8, -1.5, 1 + step * 2.4, -5.5, 1 + step * 2.4], '#2f5d73');
    poly(c, [1, -8, 6, -8, 5.5, 1 - step * 2.4, 1.5, 1 - step * 2.4], '#28506a');
  }
  const tool = () => {
    const wide = p.swing >= 0 ? (p.swing < 0.35 ? -1.3 + p.swing * 6 : 0.8 - (p.swing - 0.35) * 1.2) : 0.5;
    const a = p.facing + ((p.tool === 'spear' || p.tool === 'glass' || p.tool === 'sling') ? 0 : wide * (fx < 0 ? -1 : 1));
    const reach = p.tool === 'spear' || p.tool === 'glass' ? 9 + (p.swing >= 0 ? Math.sin(p.swing * Math.PI) * 13 : 0) : 11;
    const hx = Math.cos(a) * reach, hy = Math.sin(a) * reach * 0.75 - 13;
    c.strokeStyle = skin; c.lineWidth = 4; c.lineCap = 'round';
    c.beginPath(); c.moveTo(fx * 4, -15); c.lineTo(hx, hy); c.stroke();
    if (p.tool) {
      const s = toolSprite(p.tool);
      c.save(); c.translate(hx, hy); c.rotate(a + Math.PI / 4 + (p.tool === 'spear' || p.tool === 'glass' ? 0 : -0.2));
      c.drawImage(s.image, -s.ax + 5, -s.ay - 5, s.w, s.h);
      c.restore();
    }
    oval(c, hx, hy, 2.6, 2.6, skin);
  };
  if (back) tool();
  c.beginPath(); c.roundRect(-8, -21, 16, 15, 5); c.fillStyle = shirt; c.fill();
  c.save(); c.clip();
  for (const sy of [-18, -12.5]) { c.fillStyle = p.hurt ? '#fff' : p.stripes ?? '#e4573d'; c.fillRect(-9, sy, 18, 2.6); }
  c.fillStyle = 'rgba(30,40,70,.16)'; c.fillRect(3, -22, 6, 20);
  c.restore();
  oval(c, fx * 1.6, -26 + fy, 7.2, 7, skin);
  if (!back) {
    for (const s of [-2.8, 2.8]) oval(c, fx * 4.2 + s * (1 - Math.abs(fx) * 0.4), -25 + fy, 1.1, 1.5, '#2a2230');
  } else oval(c, 0, -25, 7, 6.4, '#6a3f24');
  oval(c, fx * 1.2, -30, 12, 4.6, '#c99a3f');
  oval(c, fx * 1.2, -30.8, 11.4, 4, '#eec767');
  c.beginPath(); c.ellipse(fx * 1.2, -31, 6.8, 8, 0, Math.PI, 0); c.fillStyle = '#f5d98a'; c.fill();
  c.beginPath(); c.ellipse(fx * 1.2, -31.2, 6.8, 2.4, 0, 0, Math.PI); c.lineTo(fx * 1.2 - 6.8, -33.4); c.lineTo(fx * 1.2 + 6.8, -33.4); c.fillStyle = p.stripes ?? '#e4573d'; c.fill();
  if (p.wave) {
    const hx = 13 + Math.sin(p.walk * 7) * 4;
    c.strokeStyle = skin; c.lineWidth = 4; c.lineCap = 'round';
    c.beginPath(); c.moveTo(7, -17); c.lineTo(hx, -31); c.stroke();
    oval(c, hx, -32, 2.8, 2.8, skin);
  } else if (!back) tool();
  c.restore();
  if (sunk > 1) {
    c.save(); c.translate(x, y); c.scale(k, k);
    c.strokeStyle = 'rgba(234,252,244,.75)'; c.lineWidth = 1.4;
    c.beginPath(); c.ellipse(0, 1, 11 + step, 4, 0, 0, 7); c.stroke();
    c.restore();
  }
}

export function drawCrab(c: Ctx, x: number, y: number, unit: number, o: { angle: number; time: number; hurt: boolean; biting: number; depth: number; health: number; id: number; brute?: boolean }) {
  const k = unit / U, t = o.time * 16 + o.id;
  c.save();
  c.translate(x, y);
  // Die Panzerkrabbe ist dieselbe Figur in groß, mit dunklem Panzer und glühenden Rissen.
  const size = o.brute ? 1.65 : 1;
  c.scale(k * size, k * size);
  if (o.depth < 0.35) oval(c, 1, 4, 15, 6, 'rgba(18,40,48,.32)');
  const col = o.hurt ? '#fff3ea' : o.brute ? '#4b4050' : '#e4573d', dark = o.hurt ? '#ffd9c2' : o.brute ? '#2b232f' : '#a92f2b';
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
  if (fy < 0) claws();
  oval(c, 0, -3, 12, 8.6, dark);
  oval(c, 0, -5, 12, 8, col);
  oval(c, -3, -8, 6, 2.8, o.hurt ? '#fff' : o.brute ? '#6d5f72' : '#ff8a66');
  if (o.brute) {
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
  if (fy >= 0) claws();
  if (o.health < 1) {
    c.fillStyle = 'rgba(16,32,40,.7)'; c.fillRect(-11, -25, 22, 3.6);
    c.fillStyle = '#ffd66e'; c.fillRect(-10.4, -24.4, 20.8 * o.health, 2.4);
  }
  c.restore();
}

export function drawFlame(c: Ctx, x: number, y: number, unit: number, time: number) {
  const k = unit / U;
  c.save();
  c.translate(x, y);
  c.scale(k, k);
  for (const [w, h, col, sp] of [[8, 24, '#e4573d', 9], [6, 18, '#ff9a3c', 12], [3.4, 11, '#ffe58a', 15]] as const) {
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
export function drawFrog(c: Ctx, x: number, y: number, unit: number, o: { angle: number; hurt: boolean; puff: number; air: number; depth: number; health: number }) {
  const k = unit / U, fx = Math.cos(o.angle), fy = Math.sin(o.angle);
  const col = o.hurt ? '#fffbe0' : '#a9c934', dark = o.hurt ? '#efe7b0' : '#5b7a1f', spot = o.hurt ? '#fff' : '#6a3a86';
  c.save();
  c.translate(x, y);
  c.scale(k, k);
  if (o.depth < 0.35) oval(c, 1, 4, 13 - o.air * 0.25, 5 - o.air * 0.1, 'rgba(18,40,48,.32)');
  c.translate(0, -o.air);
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
  if (o.health < 1) {
    c.fillStyle = 'rgba(16,32,40,.7)'; c.fillRect(-11, -25, 22, 3.6);
    c.fillStyle = '#ffd66e'; c.fillRect(-10.4, -24.4, 20.8 * o.health, 2.4);
  }
  c.restore();
}
