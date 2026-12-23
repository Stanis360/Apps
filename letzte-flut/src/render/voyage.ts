import type { Look } from '../logic/achievements';
import { MAP } from '../logic/balance';
import { ISLANDS, type IslandDef } from '../logic/islands';
import type { Island } from '../logic/island';
import { makeRng } from '../logic/rng';
import { boatX, flying, SAIL, thingY, type Thing, type Voyage } from '../logic/voyage';
import { patchSprite, armShadow, drawArm, drawKlaus } from './kraken';
import { drawJelly, drawPlayer } from './figures';
import { buildingSprite, chairSprite, dolphinSprite, draw, drawSwaying, finSprite, objectSprite, parcelSprite, type Sprite } from './sprites';
import { FINE, FN, type FineHeights } from './terrain';

/** In der Seekarte liegt die Fahrrinne auf dieser Höhe. */
export const LANE = MAP / 2;

interface Isle { x: number; y: number; r: number; look: number }
/** Kleine Inseln am Rand. Die Karte wiederholt sich alle 80 Felder. */
const ISLES: Isle[] = [{ x: 9, y: LANE - 7.6, r: 2.7, look: 0.2 }, { x: 25, y: LANE + 7.4, r: 2.2, look: 0.5 }, { x: 41, y: LANE - 7.9, r: 3.1, look: 0.75 }, { x: 57, y: LANE + 7.9, r: 2.8, look: 0.1 }, { x: 71, y: LANE - 7.3, r: 2, look: 0.4 }];

/** Offenes Meer mit ein paar Inselchen, als Höhenkarte für denselben Boden wie im Spiel. */
export function seaChart(look: IslandDef['look']): { island: Island; fine: FineHeights } {
  const def: IslandDef = { ...ISLANDS.find((d) => d.look === look)!, seaLevels: [1, 99], lava: undefined }, fine = new Float32Array(FN * FN), rng = makeRng(99);
  const waves = Array.from({ length: 5 }, () => [1 + Math.floor(rng() * 4), rng() * 6.3, 0.1 + rng() * 0.5]);
  for (let y = 0; y < FN; y++) for (let x = 0; x < FN; x++) {
    const px = x / FINE, py = y / FINE;
    let h = -2.6;
    for (const [n, shift, k] of waves) h += Math.sin((px / MAP) * n * 6.2832 + shift + py * k) * 0.42;
    for (const i of ISLES) {
      const d = Math.hypot(px - i.x, (py - i.y) * 1.25) / (i.r * (1 + 0.14 * Math.sin(Math.atan2(py - i.y, px - i.x) * 3 + i.look * 9)));
      if (d < 2.4) h = Math.max(h, 2.5 - d * 1.55 - Math.max(0, d - 1.4) * 1.4);
    }
    fine[y * FN + x] = h;
  }
  return { island: { def, seed: 1, heights: new Float32Array(0) }, fine };
}

export interface Stage {
  c: CanvasRenderingContext2D; u: number; X: (x: number) => number; Y: (y: number) => number;
  view: { x0: number; y0: number; x1: number; y1: number };
  /** Sekunden für Bewegungen. Steht still, wenn der Spieler weniger Bewegung möchte. */
  now: number; calm: boolean; look: Look;
}

const foam = (s: Stage, x: number, y: number, rx: number, ry: number, alpha = 0.75) => {
  const { c, u, X, Y, now } = s;
  for (let i = 0; i < 2; i++) {
    const w = (now * 0.5 + i / 2 + x * 0.1) % 1;
    c.strokeStyle = `rgba(234,252,244,${alpha * (1 - w)})`; c.lineWidth = u * 0.07;
    c.beginPath(); c.ellipse(X(x), Y(y), u * rx * (1 + w * 0.35), u * ry * (1 + w * 0.35), 0, 0, 7); c.stroke();
  }
};
/** Alles, was schwimmt, steckt mit dem unteren Rand im Wasser. */
function afloat(s: Stage, img: Sprite, x: number, y: number, size: number, sink: number, tilt = 0, flip = false) {
  const { c, u, X, Y } = s;
  c.save(); c.beginPath(); c.rect(X(x) - u * 4, Y(y) - u * 6, u * 8, u * (6 + sink)); c.clip();
  c.translate(X(x), Y(y)); c.rotate(tilt); draw(c, img, 0, 0, u * size, flip); c.restore();
}

export function paintVoyage(s: Stage, v: Voyage) {
  const { c, u, X, Y, now, view } = s, list: [number, () => void][] = [], bob = (n: number) => (s.calm ? 0 : Math.sin(now * 2.1 + n * 1.7) * 0.06), bx = boatX(v), air = flying(v) ? Math.sin(((v.time - v.jumpAt) / SAIL.jump) * Math.PI) : 0;

  // Inselchen am Rand mit Palmen und Felsen.
  for (let turn = Math.floor(view.x0 / MAP) - 1; turn <= view.x1 / MAP; turn++) for (const i of ISLES) {
    const x = i.x + turn * MAP;
    if (x < view.x0 - 5 || x > view.x1 + 5) continue;
    const n = turn * 5 + ISLES.indexOf(i);
    for (let k = 0; k < 2 + (n & 1); k++) {
      const px = x + (k - 0.9) * i.r * 0.55 + Math.sin(n * 3 + k) * 0.3, py = i.y + Math.sin(n * 7 + k * 4) * i.r * 0.22, look = Math.abs(Math.sin(n * 5.3 + k * 2.1)), kind = k === 2 ? 'rock' : 'palm';
      const img = objectSprite(kind, look, 0, true, v.look);
      list.push([py, () => (kind === 'rock' ? draw(c, img, X(px), Y(py), u) : drawSwaying(c, img, X(px), Y(py), u * 1.25, look > 0.5, s.calm ? 0 : Math.sin(now * 1.1 + px) * u * 0.04))]);
    }
  }

  const thing = (t: Thing) => {
    const y = LANE + thingY(t, v.time), x = t.x;
    if (t.kind === 'arm') { armShadow(s, t, LANE, v.time); list.push([t.side! < 0 ? y : LANE + SAIL.half, () => drawArm(s, t, LANE, v.time)]); return; }
    if (t.kind === 'bomb') {
      if (t.at === undefined) return;
      const k = Math.max(0, Math.min(1, 1 - (t.at - v.time) / SAIL.bombWarn)), r = u * t.r;
      c.fillStyle = t.ink ? 'rgba(120,60,190,.3)' : 'rgba(255,90,40,.25)'; c.beginPath(); c.ellipse(X(x), Y(y), r, r * 0.8, 0, 0, 7); c.fill();
      c.strokeStyle = '#ffd66e'; c.lineWidth = u * 0.055; c.stroke();
      c.fillStyle = 'rgba(40,14,20,.5)'; c.beginPath(); c.ellipse(X(x), Y(y), r * k, r * 0.8 * k, 0, 0, 7); c.fill();
      const left = t.at - v.time;
      if (t.ink && left < 0.6) {
        // Ein Tintenklecks, den Klaus herüberspuckt
        list.push([99, () => { const px = X(x + left * 2), py = Y(y - left * 11); for (const [dx, dy, r, col] of [[0.3, -0.95, 0.12, '#2a1746'], [0.2, -0.6, 0.18, '#2a1746'], [0, 0, 0.4, '#1b1030'], [0, 0, 0.33, '#41246b'], [-0.1, -0.12, 0.1, '#a487d6']] as const) { c.fillStyle = col; c.beginPath(); c.arc(px + dx * u, py + dy * u, r * u, 0, 7); c.fill(); } }]);
        return;
      }
      if (left < 0.6) list.push([99, () => {
        const px = X(x + left * 3), py = Y(y - left * 14), tail = c.createLinearGradient(px, py, px + u, py - u * 2.2);
        tail.addColorStop(0, 'rgba(255,170,70,.9)'); tail.addColorStop(1, 'rgba(255,90,40,0)');
        c.strokeStyle = tail; c.lineWidth = u * 0.42; c.lineCap = 'round'; c.beginPath(); c.moveTo(px, py); c.lineTo(px + u * 0.45, py - u * 2.2); c.stroke();
        c.fillStyle = '#3b2530'; c.beginPath(); c.arc(px, py, u * 0.34, 0, 7); c.fill(); c.fillStyle = '#ff8a3c'; c.beginPath(); c.arc(px + u * 0.07, py + u * 0.08, u * 0.17, 0, 7); c.fill();
      }]);
      return;
    }
    if (t.kind === 'swirl') {
      for (let a = 0; a < 3; a++) {
        c.strokeStyle = `rgba(234,252,244,${0.75 - a * 0.15})`; c.lineWidth = u * (0.1 - a * 0.02); c.beginPath();
        for (let i = 0; i <= 26; i++) { const k = i / 26, w = now * 3.4 + a * 2.1 - k * 7, r = u * t.r * (0.15 + k * 1.15); c.lineTo(X(x) + Math.cos(w) * r, Y(y) + Math.sin(w) * r * 0.62); }
        c.stroke();
      }
      c.fillStyle = 'rgba(8,40,60,.55)'; c.beginPath(); c.ellipse(X(x), Y(y), u * t.r * 0.3, u * t.r * 0.19, 0, 0, 7); c.fill();
      return;
    }
    list.push([y, () => {
      if (t.kind === 'rock') {
        foam(s, x, y + 0.12, t.r * 1.15, t.r * 0.6);
        afloat(s, objectSprite('rock', (t.id * 0.37) % 1, 0, true, v.look), x, y + 0.1, t.r * 2.1, 0.22, 0, t.id % 2 === 0);
      } else if (t.kind === 'chair') {
        foam(s, x, y + 0.15, 0.75, 0.3, 0.5);
        afloat(s, chairSprite(t.id), x, y + bob(t.id), 1.15, 0.26, bob(t.id + 2) * 1.6, t.id % 2 === 0);
      } else if (t.kind === 'fin') {
        const up = Math.cos(v.time * 1.7 + t.shift!) * t.swing!;
        c.strokeStyle = 'rgba(234,252,244,.7)'; c.lineWidth = u * 0.07;
        for (const k of [-1, 1]) { c.beginPath(); c.moveTo(X(x), Y(y + 0.05)); c.quadraticCurveTo(X(x + k * 0.4), Y(y - up * 0.12), X(x + k * 0.75), Y(y - up * 0.45)); c.stroke(); }
        c.fillStyle = 'rgba(8,40,60,.3)'; c.beginPath(); c.ellipse(X(x), Y(y + 0.2), u * 0.8, u * 0.26, 0, 0, 7); c.fill();
        afloat(s, finSprite(), x, y + 0.1, 1.15, 0.05, bob(t.id) * 2);
      } else if (t.kind === 'jelly') drawJelly(c, X(x), Y(y + 0.3), u * 1.1, { time: v.time, hurt: false, charge: 0, id: t.id, health: 1, angle: Math.PI / 2, violet: t.id % 2 === 0 });
      else if (t.kind === 'patch') {
        // Rettungsring mit Werkzeug: leuchtet grün, weil er heilt
        const w = s.calm ? 0.4 : (now * 0.8) % 1;
        c.strokeStyle = `rgba(143,240,164,${1 - w * 0.9})`; c.lineWidth = u * 0.08; c.beginPath(); c.ellipse(X(x), Y(y + 0.1), u * (0.55 + w * 0.6), u * (0.3 + w * 0.32), 0, 0, 7); c.stroke();
        afloat(s, patchSprite(), x, y + bob(t.id), 1.15, 0.2, bob(t.id + 1) * 1.6);
      } else {
        // Treibgut leuchtet, damit man es von Hindernissen unterscheidet.
        const w = s.calm ? 0.4 : (now * 0.8 + t.id * 0.3) % 1;
        c.strokeStyle = `rgba(255,232,140,${0.95 - w * 0.9})`; c.lineWidth = u * 0.07; c.beginPath(); c.ellipse(X(x), Y(y + 0.12), u * (0.45 + w * 0.5), u * (0.22 + w * 0.26), 0, 0, 7); c.stroke();
        afloat(s, t.kind === 'chest' ? objectSprite('chest', 0.5, 0, true) : parcelSprite(), x, y + bob(t.id), t.kind === 'chest' ? 1.05 : 0.95, 0.12, bob(t.id + 1) * 1.8);
      }
    }]);
  };
  for (const t of v.things) if (!t.gone && t.x > view.x0 - 2 && t.x < view.x1 + 2) thing(t);

  if (v.kraken) list.push([LANE - SAIL.half, () => drawKlaus(s, v, LANE, bx)]);

  // Delfine begleiten ein heiles Boot.
  if (v.hits === 0 && !s.calm && v.look !== 'volcano') for (const [n, side] of [[0, -1], [1, 1]]) {
    const t = ((now * 0.55 + n * 0.5) % 1) * 2, x = bx - 0.4 + n * 1.4 + (t - 0.5) * 2, y = LANE + v.y + side * 1.75;
    if (t > 1) continue;
    list.push([y, () => { c.save(); c.beginPath(); c.rect(X(x) - u * 2, Y(y) - u * 4, u * 4, u * 4); c.clip(); c.translate(X(x), Y(y - Math.sin(t * Math.PI) * 1.1 + 0.25)); c.rotate(-Math.cos(t * Math.PI) * 0.8); draw(c, dolphinSprite(v.look === 'glow'), 0, 0, u * 0.9); c.restore(); }]);
  }

  // Das Boot: Kielwasser, Schatten beim Sprung, Rumpf und Steuermann.
  const by = LANE + v.y, hurt = v.time - v.hurtAt < SAIL.safe && Math.floor(v.time * 14) % 2 === 0, sunk = v.phase === 'wrecked' ? Math.min(1.6, (v.time - v.hurtAt) * 1.1) : 0;
  if (!air && !sunk) {
    // Zwei Schaumbahnen laufen auseinander, dazwischen liegt ruhiges, helles Wasser. Wellen darin wandern nach hinten.
    const far = 6.2, x0 = bx - 0.95, t0 = s.calm ? 0 : now, fade = (alpha: number) => { const g = c.createLinearGradient(X(x0), 0, X(x0 - far), 0); g.addColorStop(0, `rgba(234,252,244,${alpha})`); g.addColorStop(0.45, `rgba(234,252,244,${alpha * 0.55})`); g.addColorStop(1, 'rgba(234,252,244,0)'); return g; };
    const mid = (k: number, side: number) => Y(by + 0.42 + side * (0.16 + Math.pow(k, 0.8) * 1.15) - v.vy * k * 0.14 + Math.sin(k * 15 + t0 * 7 + side) * 0.05 * k);
    c.beginPath(); c.moveTo(X(x0), mid(0, -1));
    for (let n = 1; n <= 16; n++) c.lineTo(X(x0 - (n / 16) * far), mid(n / 16, -1));
    for (let n = 16; n >= 0; n--) c.lineTo(X(x0 - (n / 16) * far), mid(n / 16, 1));
    c.fillStyle = fade(0.2); c.fill();
    c.fillStyle = fade(0.85);
    for (const side of [-1, 1]) {
      const wide = (k: number) => u * (0.1 * (1 - k * 0.5) + 0.035 * Math.sin(k * 24 + t0 * 9 + side * 2));
      c.beginPath(); c.moveTo(X(x0), mid(0, side));
      for (let n = 0; n <= 24; n++) c.lineTo(X(x0 - (n / 24) * far), mid(n / 24, side) - wide(n / 24));
      for (let n = 24; n >= 0; n--) c.lineTo(X(x0 - (n / 24) * far), mid(n / 24, side) + wide(n / 24));
      c.fill();
    }
    // Schaumflocken treiben in der Mitte zurück.
    c.fillStyle = fade(0.7);
    for (let n = 0; n < 12; n++) { const k = (n / 12 + t0 * 0.35) % 1, r = u * (0.07 + (n % 3) * 0.03) * (1 - k * 0.5); c.beginPath(); c.ellipse(X(x0 - k * far), Y(by + 0.42 + Math.sin(n * 5.1) * (0.1 + k * 0.75) - v.vy * k * 0.14), r * 1.6, r * 0.7, 0, 0, 7); c.fill(); }
    // Bugwelle
    c.strokeStyle = 'rgba(234,252,244,.75)'; c.lineCap = 'round';
    for (const [q, w] of [[0, 0.1], [0.28, 0.05]]) { const lift = Math.sin(t0 * 8 + q * 9) * 0.04; c.lineWidth = u * w; c.beginPath(); c.moveTo(X(bx + 0.55 - q), Y(by + 0.86 + q * 0.6)); c.quadraticCurveTo(X(bx + 1.35), Y(by + 0.72 + q * 0.4 + lift), X(bx + 1.5 + q * 0.5), Y(by + 0.36 + lift)); c.stroke(); }
  }
  list.push([by + 0.4, () => {
    const up = air * 1.25 - bob(0), tilt = (s.calm ? 0 : Math.sin(now * 2.6) * 0.03) + v.vy * 0.022 - (air ? Math.cos(((v.time - v.jumpAt) / SAIL.jump) * Math.PI) * 0.22 : 0) + sunk * 0.25;
    c.fillStyle = `rgba(8,40,60,${0.35 - air * 0.12})`; c.beginPath(); c.ellipse(X(bx), Y(by + 0.5), u * 1.35 * (1 - air * 0.2), u * 0.3, 0, 0, 7); c.fill();
    c.save();
    if (!air) { c.beginPath(); c.rect(X(bx) - u * 4, Y(by) - u * 6, u * 8, u * 6.62); c.clip(); }
    c.globalAlpha = hurt ? 0.55 : 1;
    c.translate(X(bx), Y(by - up + sunk)); c.rotate(tilt);
    drawPlayer(c, -u * 1.12, u * 0.1, u, { facing: 0, walk: 0, moving: false, swing: -1, tool: null, hurt: false, depth: 0, wave: v.phase === 'done', hat: s.look.hat, wear: s.look.wear });
    draw(c, buildingSprite('boat', v.hull / SAIL.hull > 0.4 ? 1 : 0.4, 3, s.look.sail), 0, 0, u);
    c.restore();
    if (!air && !sunk) { c.strokeStyle = 'rgba(234,252,244,.7)'; c.lineWidth = u * 0.07; c.beginPath(); c.ellipse(X(bx), Y(by + 0.56), u * 1.2, u * 0.22, 0, 0, Math.PI); c.stroke(); }
  }]);
  list.sort((a, b) => a[0] - b[0]);
  for (const [, paint] of list) paint();
}
