import { PEST } from '../logic/balance';
import type { PestKind } from '../logic/state';
import { line, oval, poly, sprite, U, type Ctx, type Sprite } from './sprites';

/** Ausrüstung der Nervensägen. Sie sitzt über dem Panzer, der Nullpunkt liegt am Boden. */
const gear = (pest: PestKind, beat: number): Sprite => sprite(`nerv-${pest}${beat}`, 92, 100, 46, 84, (c) => {
  const sway = [0, 1, 0, -1][beat];
  if (pest === 'guide') {
    // Fähnchen an der langen Stange und eine Schirmmütze
    line(c, [17, -8, 21, -52], '#7d5a3a', 2.2); line(c, [16.6, -8, 20.6, -52], '#c89a68', 0.9);
    c.beginPath(); c.moveTo(21, -52); c.quadraticCurveTo(30, -57 - sway * 3, 41, -50 + sway * 3); c.lineTo(40, -36 + sway * 3); c.quadraticCurveTo(30, -42 - sway * 3, 20, -38); c.closePath(); c.fillStyle = '#ffd23e'; c.fill();
    c.beginPath(); c.moveTo(20.4, -43); c.quadraticCurveTo(30, -47 - sway * 3, 40.4, -41 + sway * 3); c.lineTo(40, -36 + sway * 3); c.quadraticCurveTo(30, -42 - sway * 3, 20, -38); c.closePath(); c.fillStyle = '#e59a1f'; c.fill();
    line(c, [30.4, -52, 30.2, -46.5], '#7a2432', 2.6); oval(c, 30.1, -42.8, 1.5, 1.5, '#7a2432');
c.translate(0, -11); oval(c, -1, -20, 10, 5.4, '#223a63'); oval(c, -2, -21.5, 7, 3.2, '#3d5f96'); poly(c, [-10, -17, 9, -17, 12, -14, -8, -14], '#16253f'); oval(c, -1, -19, 1.8, 1.8, '#ffd23e');
  } else if (pest === 'towel') {
    // Gestreiftes Handtuch quer über dem Rücken
    poly(c, [-17, -15, 14, -20, 20, -6 + sway, 15, -3, -13, 1, -20, -4 - sway], '#f7f3e6');
    for (const t of [0.08, 0.38, 0.68]) poly(c, [-17 + 31 * t, -15 - 5 * t, -17 + 31 * (t + 0.16), -15 - 5 * (t + 0.16), -20 + 40 * (t + 0.16), -2 - 3 * (t + 0.16), -20 + 40 * t, -2 - 3 * t], '#2f8fd0');
    for (let i = 0; i < 11; i++) line(c, [-18 + i * 3.6, -1.5 - i * 0.28, -18.4 + i * 3.6, 1.6 - i * 0.28], '#f7f3e6', 1.1);
    // Schildchen „Reserviert“
    line(c, [-6, -14, -8, -34], '#8a5a34', 1.8); poly(c, [-20, -46, 6, -48, 7, -34, -19, -32], '#fff3d6'); poly(c, [-20, -46, 6, -48, 6.3, -44, -19.7, -42], '#e4573d');
    for (const y of [-39.5, -36]) line(c, [-15, y, 2, y - 1.2], '#7b6a58', 1.4);
  } else if (pest === 'lotion') {
    // Sonnenschirm auf dem Rücken, weiße Nase
    for (const [x, y, r] of [[-7, -9, 0.4], [0, -11.4, 0], [6, -8, -0.4]]) oval(c, x, y, 3.6, 1.3, '#fffaf0', r);
    c.translate(7, -4);
    line(c, [9, -8, 12, -47], '#e8dcc2', 2.4);
    for (let i = 0; i < 6; i++) { const a = Math.PI + (i / 6) * Math.PI, b = Math.PI + ((i + 1) / 6) * Math.PI; c.beginPath(); c.moveTo(12 + sway, -57); c.quadraticCurveTo(12 + Math.cos(a) * 16, -55, 12 + Math.cos(a) * 24, -40 + Math.sin(a) * 3); c.quadraticCurveTo(12 + Math.cos((a + b) / 2) * 22, -36 + Math.sin((a + b) / 2) * 4, 12 + Math.cos(b) * 24, -40 + Math.sin(b) * 3); c.quadraticCurveTo(12 + Math.cos(b) * 16, -55, 12 + sway, -57); c.fillStyle = i % 2 ? '#fff3d6' : ['#ff7a94', '#f0607e', '#d94a6c'][i >> 1]; c.fill(); }
    oval(c, 12 + sway, -57.5, 1.7, 1.7, '#ffd66e');
  } else {
    // Zwei Koffer auf dem Rücken, aus dem oberen schauen Augen heraus
    c.translate(0, -10);
    poly(c, [-15, -31, 13, -32, 15, -16, -15, -15], '#8f4a2e'); poly(c, [-15, -31, 13, -32, 13.6, -27, -15, -26], '#b9683f'); line(c, [-7, -31, -7, -15], '#ffd66e', 2); line(c, [7, -32, 8, -16], '#ffd66e', 2);
    poly(c, [-10, -44 - sway, 9, -45 + sway, 10, -34, -10, -33], '#2f8582'); poly(c, [-10, -44 - sway, 9, -45 + sway, 9, -41 + sway, -10, -40 - sway], '#5fc0ae');
    for (const x of [-4.4, 3.6]) { line(c, [x, -44, x, -48], '#2fa7c4', 1.6); oval(c, x, -49 + sway * 0.6, 2.8, 2.9, '#ffffff'); oval(c, x + 0.7, -48.7 + sway * 0.6, 1.3, 1.5, '#1d2630'); }
  }
}, true);

export function drawGear(c: Ctx, pest: PestKind, x: number, y: number, unit: number, time: number) {
  const s = gear(pest, Math.floor(time * 7) & 3), k = (unit * 1.12) / U;
  c.drawImage(s.image, x - s.ax * k, y - s.ay * k, s.w * k, s.h * k);
}

/** Kreis am Boden: so weit reicht die Macke. */
export function drawAura(c: Ctx, pest: PestKind, x: number, y: number, unit: number, time: number, calm: boolean) {
  const reach = pest === 'guide' ? PEST.guideReach : pest === 'towel' ? PEST.towelReach : 0;
  if (!reach) return;
  const color = pest === 'guide' ? '255,210,62' : '110,190,255', turn = calm ? 0 : time * 0.7;
  c.save(); c.translate(x, y); c.scale(1, 0.92);
  c.fillStyle = `rgba(${color},.08)`; c.beginPath(); c.arc(0, 0, reach * unit, 0, 7); c.fill();
  c.strokeStyle = `rgba(${color},.6)`; c.lineWidth = unit * 0.07; c.setLineDash([unit * 0.5, unit * 0.35]); c.lineDashOffset = -turn * unit; c.beginPath(); c.arc(0, 0, reach * unit, 0, 7); c.stroke();
  c.restore();
}
