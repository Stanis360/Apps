import type { Look } from '../logic/achievements';
import { DIVE, eelReach, jellyY, type Dive, type DivePlace, type DiveThing } from '../logic/dive';
import { makeRng } from '../logic/rng';
import { drawHat, drawJelly } from './figures';
import { draw, line, objectSprite, oval, parcelSprite, perkSprite, poly, sprite, U, type Ctx } from './sprites';

/** Unterwasserwelt von der Seite. Fels und Schiff werden einmal gemalt, alles Bewegte kommt in jedem Bild dazu. */
const S = 48;
interface Scenery { map: string[]; image: HTMLCanvasElement; weeds: { x: number; y: number; h: number; col: number; shift: number }[]; lights: { x: number; y: number; r: number; color?: string }[] }
let scenery: Scenery | null = null;
const WATER: Record<Dive['look'], [string, string, string]> = { beach: ['#5fd0cf', '#1b7a9c', '#0a2f55'], jungle: ['#62cfa8', '#1c7a76', '#0a3346'], volcano: ['#e0a07a', '#7a4d6b', '#241f45'], glow: ['#6a8fe0', '#3a4aa0', '#141a4a'] };

/** Liegt das Feld im Schiffsbauch? Also unter dem obersten Deck und zwischen den Außenwänden. */
function inside(map: string[], x: number, y: number) {
  const row = map[y], hull = [...row].flatMap((q, i) => (q === '#' || q === 'e' ? [i] : [])), deck = map.findIndex((r) => r.split('#').length > 9);
  return y > deck && hull.length > 1 && x > hull[0] && x < hull[hull.length - 1] && row[x] !== '#' && row[x] !== 'e';
}

/** Eine Gruppe leuchtender Kristalle. */
function crystals(c: Ctx, x: number, y: number, col: [string, string], rng: () => number, down: boolean) {
  for (let i = 0; i < 4; i++) {
    const a = (i - 1.5) * 0.42 + (rng() - 0.5) * 0.2, l = (i % 3 ? 26 : 16) + rng() * 12, w = 5.5 + rng() * 2;
    c.save(); c.translate(x + (i - 1.5) * 7, y); c.rotate(down ? Math.PI - a : a);
    c.beginPath(); c.moveTo(-w, 4); c.lineTo(-w, -l * 0.7); c.lineTo(0, -l); c.lineTo(w, -l * 0.7); c.lineTo(w, 4); c.closePath(); c.fillStyle = col[0]; c.fill(); c.strokeStyle = '#1d2630'; c.lineWidth = 2.6; c.stroke();
    c.beginPath(); c.moveTo(-w + 1.4, 3); c.lineTo(-w + 1.4, -l * 0.68); c.lineTo(-0.5, -l + 3); c.lineTo(-0.5, 3); c.closePath(); c.fillStyle = col[1]; c.fill(); c.restore();
  }
}
const GEMS: [string, string, string][] = [['#4a63d8', '#a9c4ff', '130,160,255'], ['#1fa3a0', '#9ff2e0', '110,240,225'], ['#b04cc4', '#f0b4ff', '230,140,255']];

function paintScenery(map: string[], seed: number, place: DivePlace): Scenery {
  const image = document.createElement('canvas'), wide = map[0].length, deep = map.length, rng = makeRng(seed + 77);
  image.width = wide * S; image.height = deep * S;
  const c = image.getContext('2d')!, at = (x: number, y: number) => map[y]?.[x] ?? (y >= deep ? 'X' : '.'), weeds: Scenery['weeds'] = [], lights: Scenery['lights'] = [];
  c.lineCap = c.lineJoin = 'round';
  const hull = (x: number, y: number) => at(x, y) === '#' || at(x, y) === 'e';
  // Innenräume: dunkle Holzwände, Bullaugen lassen Licht herein.
  for (let y = 0; y < deep; y++) for (let x = 0; x < wide; x++) if (inside(map, x, y)) {
    const px = x * S, py = y * S, low = y > 15;
    if (place === 'hotel') {
      // Tapete und Säulen der alten Hotelhalle, Kerzenleuchter brennen aus unerfindlichen Gründen noch.
      c.fillStyle = low ? '#2f4a4c' : y > 11 ? '#3a5653' : '#456460'; c.fillRect(px, py, S + 1, S + 1);
      c.fillStyle = 'rgba(214,190,130,.13)'; c.beginPath(); c.moveTo(px + 24, py + 8); c.lineTo(px + 36, py + 24); c.lineTo(px + 24, py + 40); c.lineTo(px + 12, py + 24); c.closePath(); c.fill();
      if (x % 4 === 1) { c.fillStyle = 'rgba(230,214,170,.3)'; c.fillRect(px + 13, py, 22, S + 1); c.fillStyle = 'rgba(16,30,34,.3)'; for (const q of [18, 24, 30]) c.fillRect(px + q, py, 2, S + 1); if (hull(x, y - 1)) { c.fillStyle = 'rgba(240,224,180,.55)'; c.fillRect(px + 6, py, 36, 9); } if (hull(x, y + 1)) { c.fillStyle = 'rgba(240,224,180,.55)'; c.fillRect(px + 7, py + 39, 34, 9); } }
      if (x % 6 === 3 && hull(x, y - 1)) {
        c.strokeStyle = '#d8b75e'; c.lineWidth = 3; c.beginPath(); c.moveTo(px + 24, py); c.lineTo(px + 24, py + 16); c.moveTo(px + 8, py + 18); c.quadraticCurveTo(px + 24, py + 32, px + 40, py + 18); c.stroke();
        for (const q of [8, 24, 40]) { c.fillStyle = '#fff3d6'; c.fillRect(px + q - 2, py + 11, 4, 8); c.fillStyle = '#9ff2e0'; c.beginPath(); c.ellipse(px + q, py + 7, 3, 5, 0, 0, 7); c.fill(); }
        lights.push({ x: x + 0.5, y: y + 0.3, r: 2.8, color: '130,245,215' });
      }
      continue;
    }
    c.fillStyle = low ? '#33303f' : '#3f4a5c'; c.fillRect(px, py, S + 1, S + 1);
    for (let i = 0; i < 3; i++) { c.fillStyle = `rgba(${low ? '90,70,70' : '110,130,150'},${0.12 + rng() * 0.16})`; c.fillRect(px + i * 16 + 1, py, 14, S + 1); c.fillStyle = 'rgba(8,14,28,.45)'; c.fillRect(px + i * 16, py, 1.5, S + 1); }
    if (x % 5 === 2 && (y === 13 || y === 18) && !hull(x, y - 1)) {
      c.fillStyle = '#8b7440'; c.beginPath(); c.arc(px + 24, py + 24, 14, 0, 7); c.fill();
      c.fillStyle = '#d8b75e'; c.beginPath(); c.arc(px + 23, py + 23, 12.5, 0, 7); c.fill();
      const g = c.createRadialGradient(px + 20, py + 19, 1, px + 24, py + 24, 10); g.addColorStop(0, '#c9f4ee'); g.addColorStop(1, '#3f94ab'); c.fillStyle = g; c.beginPath(); c.arc(px + 24, py + 24, 9.5, 0, 7); c.fill();
      lights.push({ x: x + 0.5, y: y + 0.5, r: 2.1 });
    }
  }
  // Schatten unter den Decks
  for (let y = 1; y < deep; y++) for (let x = 0; x < wide; x++) if (inside(map, x, y) && hull(x, y - 1)) { const g = c.createLinearGradient(0, y * S, 0, y * S + S * 0.8); g.addColorStop(0, 'rgba(6,10,24,.6)'); g.addColorStop(1, 'rgba(6,10,24,0)'); c.fillStyle = g; c.fillRect(x * S, y * S, S + 1, S * 0.8); }
  // Fels: erst eine dunkle Masse aus Kugeln, dann Licht von oben und Sand auf den freien Kanten.
  const rock = (r: number, dy: number, col: (x: number, y: number) => string | null) => { for (let y = 0; y < deep; y++) for (let x = 0; x < wide; x++) if (at(x, y) === 'X') { const f = col(x, y); if (!f) continue; const q = makeRng(x * 131 + y * 17); c.fillStyle = f; c.beginPath(); c.ellipse((x + 0.5) * S + (q() - 0.5) * 8, (y + 0.5) * S + dy + (q() - 0.5) * 6, S * r * (0.95 + q() * 0.16), S * r * (0.9 + q() * 0.16), 0, 0, 7); c.fill(); } };
  const open = (x: number, y: number) => y > 0 && at(x, y - 1) !== 'X';
  rock(0.76, 0, () => '#14263a'); rock(0.71, 0, () => '#2c4258'); rock(0.5, -4, (x, y) => ((x * 5 + y * 3) % 7 < 2 ? '#324a62' : null));
  rock(0.34, -12, (x, y) => (open(x, y) ? '#4f7288' : null));
  for (let y = 1; y < deep; y++) for (let x = 0; x < wide; x++) if (at(x, y) === 'X' && open(x, y)) {
    if (!hull(x, y - 1)) { c.fillStyle = '#a98f66'; c.beginPath(); c.ellipse((x + 0.5) * S, y * S - 2, S * 0.62, 10, 0, 0, 7); c.fill(); c.fillStyle = '#dcc795'; c.beginPath(); c.ellipse((x + 0.5) * S, y * S - 5, S * 0.58, 7, 0, 0, 7); c.fill(); }
    if (hull(x, y - 1) || at(x, y - 1) !== '.') continue;
    const kind = rng();
    if (place === 'cave' && kind < 0.32 && y > 8) { const g = GEMS[Math.floor(rng() * 3)]; crystals(c, (x + 0.5) * S, y * S - 3, [g[0], g[1]], rng, false); lights.push({ x: x + 0.5, y: y - 0.3, r: 2.6, color: g[2] }); }
    else if (kind < 0.4) for (let i = 0; i < 2; i++) weeds.push({ x: x + 0.25 + i * 0.4, y: y - 0.05, h: 0.9 + rng() * 1.5, col: Math.floor(rng() * 3), shift: rng() * 6 });
    else if (kind < 0.62) {
      const col = ['#f0607e', '#ff9a5c', '#b487f2'][Math.floor(rng() * 3)], bx = (x + 0.5) * S, by = y * S - 4;
      for (let i = 0; i < 7; i++) { const a = -2.7 + i * 0.37, l = 13 + rng() * 11; for (const [w, f] of [[6.5, '#1d2630'], [4.4, col]] as const) { c.strokeStyle = f; c.lineWidth = w; c.beginPath(); c.moveTo(bx, by); c.quadraticCurveTo(bx + Math.cos(a) * l * 0.4, by - l * 0.5, bx + Math.cos(a) * l, by + Math.sin(a) * l); c.stroke(); } }
    } else if (kind < 0.72) { c.save(); c.translate((x + 0.5) * S, y * S - 6); c.scale(1.4, 1.4); star5(c); c.restore(); }
  }
  // In der Höhle hängen auch welche von der Decke.
  if (place === 'cave') for (let y = 8; y < deep - 1; y++) for (let x = 1; x < wide - 1; x++) if (at(x, y) === 'X' && at(x, y + 1) === '.' && rng() < 0.2) { const g = GEMS[Math.floor(rng() * 3)]; crystals(c, (x + 0.5) * S, (y + 1) * S + 2, [g[0], g[1]], rng, true); lights.push({ x: x + 0.5, y: y + 1.3, r: 2.2, color: g[2] }); }
  // Schiffswände: oben weiß, unten rot, dazwischen das blaue Band. Schornsteine rot-weiß.
  for (let y = 0; y < deep; y++) for (let x = 0; x < wide; x++) if (hull(x, y)) {
    const px = x * S, py = y * S, funnel = y < 8;
    if (place === 'hotel') {
      // Sandstein mit Fugen und einem Fries aus Wellen
      c.fillStyle = ['#d9c28c', '#cfb67e', '#e0cb98'][(x * 3 + y * 5) % 3]; c.fillRect(px, py, S + 1, S + 1); c.strokeStyle = 'rgba(90,66,40,.45)'; c.lineWidth = 2; c.beginPath(); c.moveTo(px, py + 24); c.lineTo(px + S, py + 24); c.moveTo(px + (y % 2 ? 14 : 32), py); c.lineTo(px + (y % 2 ? 14 : 32), py + 24); c.moveTo(px + (y % 2 ? 34 : 12), py + 24); c.lineTo(px + (y % 2 ? 34 : 12), py + S); c.stroke();
      if (!hull(x, y - 1)) { c.strokeStyle = '#2fa7a4'; c.lineWidth = 4; c.beginPath(); for (let i = 0; i <= 12; i++) c.lineTo(px + i * 4, py + 15 + Math.sin((i / 12) * Math.PI * 4) * 4); c.stroke(); }
    } else { c.fillStyle = funnel ? (y === 6 ? '#efe6d2' : '#cf4a33') : y < 12 ? '#e6e0cf' : y < 15 ? '#d4d2c8' : y === 15 ? '#2f7d86' : '#a83f2e'; c.fillRect(px, py, S + 1, S + 1); }
    if (place === 'ship' && !funnel && y > 15) { c.fillStyle = 'rgba(60,14,16,.28)'; c.fillRect(px, py + 30, S + 1, 3); }
    // Rost und Bewuchs
    for (let i = 0; i < 2; i++) { c.fillStyle = `rgba(${rng() < 0.5 ? '140,78,40' : '52,110,86'},${0.06 + rng() * 0.16})`; c.beginPath(); c.ellipse(px + 6 + rng() * 36, py + 6 + rng() * 36, 3 + rng() * 7, 3 + rng() * 5, rng() * 3, 0, 7); c.fill(); }
    c.fillStyle = 'rgba(20,28,40,.5)'; for (const [a, b] of [[7, 7], [41, 7], [7, 41], [41, 41]]) { c.beginPath(); c.arc(px + a, py + b, 1.7, 0, 7); c.fill(); }
    c.fillStyle = 'rgba(255,250,230,.28)'; if (!hull(x, y - 1)) c.fillRect(px, py, S + 1, 7);
    c.fillStyle = 'rgba(10,20,40,.28)'; if (!hull(x, y + 1)) c.fillRect(px, py + S - 8, S + 1, 8);
    if (at(x, y) === 'e') { c.fillStyle = '#0a1220'; c.beginPath(); c.arc(px + 24, py + 24, 19, 0, 7); c.fill(); c.strokeStyle = '#6d5a3a'; c.lineWidth = 4; c.beginPath(); c.arc(px + 24, py + 24, 19, 0, 7); c.stroke(); }
  }
  c.strokeStyle = '#1d2630'; c.lineWidth = 4;
  for (let y = 0; y < deep; y++) for (let x = 0; x < wide; x++) if (hull(x, y)) for (const [dx, dy, a, b, e, f] of [[0, -1, 0, 0, 1, 0], [0, 1, 0, 1, 1, 1], [-1, 0, 0, 0, 0, 1], [1, 0, 1, 0, 1, 1]]) if (!hull(x + dx, y + dy)) { c.beginPath(); c.moveTo((x + a) * S, (y + b) * S); c.lineTo((x + e) * S, (y + f) * S); c.stroke(); }
  for (let y = 0; y < deep; y++) for (let x = 0; x < wide; x++) if (at(x, y) === 'w') for (let i = 0; i < 3; i++) weeds.push({ x: x + 0.2 + i * 0.3, y: y + 0.95, h: 1.6 + rng() * 2.2, col: Math.floor(rng() * 3), shift: rng() * 6 });
  return { map, image, weeds, lights };
}
function star5(c: Ctx) {
  for (const [r, f] of [[8, '#1d2630'], [6.4, '#ff8f5c']] as const) { c.fillStyle = f; c.beginPath(); for (let i = 0; i < 10; i++) { const a = i * 0.628 - 1.57, d = i % 2 ? r * 0.45 : r; c.lineTo(Math.cos(a) * d, Math.sin(a) * d * 0.7); } c.closePath(); c.lineJoin = 'round'; c.fill(); }
}

const safeSprite = () => sprite('tresor', 48, 48, 24, 24, (c) => {
  c.beginPath(); c.roundRect(-17, -17, 34, 34, 4); c.fillStyle = '#5b6b7c'; c.fill(); c.beginPath(); c.roundRect(-13, -13, 26, 26, 3); c.fillStyle = '#8194a6'; c.fill();
  for (const [x, y] of [[-15, -15], [15, -15], [-15, 15], [15, 15]]) oval(c, x, y, 1.6, 1.6, '#d8b75e');
  oval(c, -2, 0, 8, 8, '#d8b75e'); oval(c, -2, 0, 5.4, 5.4, '#8b7440'); for (let i = 0; i < 3; i++) line(c, [-2 + Math.cos(i * 1.047) * 8, Math.sin(i * 1.047) * 8, -2 - Math.cos(i * 1.047) * 8, -Math.sin(i * 1.047) * 8], '#ffe58a', 1.8);
  line(c, [9.4, -5, 9.4, 5], '#dfe5e6', 2.4); poly(c, [-14, 17, -8, 17, -8, 20, -14, 20], '#3a4756'); poly(c, [8, 17, 14, 17, 14, 20, 8, 20], '#3a4756');
});

export interface DiveStage { c: Ctx; W: number; H: number; u: number; X: (x: number) => number; Y: (y: number) => number; now: number; calm: boolean; look: Look }

/** Kamera folgt dem Taucher und bleibt innerhalb der Karte. */
export const diveCamera = (d: Dive, wide: number, high: number) => {
  const keep = (v: number, half: number, max: number) => (max < half * 2 ? max / 2 : Math.max(half, Math.min(max - half, v)));
  return { x: keep(d.x + d.vx * 0.12, wide / 2, d.wide), y: Math.max(high / 2 - 2.4, Math.min(d.deep - high / 2, d.y + d.vy * 0.1)) };
};

export function paintDive(s: DiveStage, d: Dive) {
  const { c, W, H, u, X, Y, now } = s, tone = WATER[d.look];
  if (scenery?.map !== d.map) scenery = paintScenery(d.map, d.wide, d.place);
  const world = scenery;
  const sky = c.createLinearGradient(0, Y(-3), 0, Y(0.2));
  sky.addColorStop(0, d.look === 'volcano' ? '#e8a27e' : d.look === 'glow' ? '#3a3f8f' : '#a9e4ee'); sky.addColorStop(1, '#eafcf4');
  c.fillStyle = sky; c.fillRect(0, 0, W, H);
  const water = c.createLinearGradient(0, Y(0), 0, Y(d.deep));
  water.addColorStop(0, tone[0]); water.addColorStop(0.42, tone[1]); water.addColorStop(1, tone[2]);
  const wave = (x: number) => Y(0.22 + Math.sin(x * 1.3 + now * 1.7) * 0.07 + Math.sin(x * 0.6 - now * 1.1) * 0.08);
  c.fillStyle = water; c.beginPath(); c.moveTo(0, H);
  const left = (0 - X(0)) / u;
  for (let i = 0; i <= 40; i++) c.lineTo((i / 40) * W, wave(left + ((i / 40) * W) / u));
  c.lineTo(W, H); c.closePath(); c.fill();
  c.strokeStyle = 'rgba(255,255,255,.85)'; c.lineWidth = u * 0.07; c.beginPath();
  for (let i = 0; i <= 40; i++) { const x = (i / 40) * W; if (i) c.lineTo(x, wave(left + x / u)); else c.moveTo(x, wave(left)); }
  c.stroke();
  // Ferne Riffe und Türme, halb so schnell wie der Vordergrund.
  for (const [far, col, base] of [[0.35, 'rgba(12,52,84,.28)', 13], [0.6, 'rgba(10,40,72,.4)', 16]] as const) {
    c.fillStyle = col; c.beginPath(); c.moveTo(0, H);
    const shift = -X(0) * far / u;
    for (let i = 0; i <= 48; i++) { const x = shift + (i / 48) * (W / u); c.lineTo((i / 48) * W, Y(0) * far + (base - Math.abs(Math.sin(x * 0.42)) * 4 - Math.abs(Math.sin(x * 1.1 + far * 9)) * 1.7) * u * (0.55 + far * 0.45) + H * (1 - far) * 0.28); }
    c.lineTo(W, H); c.fill();
  }
  // Lichtstrahlen von der Oberfläche
  c.save(); c.globalCompositeOperation = 'lighter';
  for (let i = 0; i < 9; i++) {
    const x = X(i * 5.3 + 1 + Math.sin(now * 0.23 + i * 2) * 1.2), top = Math.max(-10, Y(0.3)), l = u * (9 + (i % 3) * 3), a = (0.1 + 0.06 * Math.sin(now * 0.6 + i * 1.9));
    const g = c.createLinearGradient(0, top, 0, Y(0.3) + l); g.addColorStop(0, `rgba(220,255,240,${a})`); g.addColorStop(1, 'rgba(220,255,240,0)');
    c.fillStyle = g; c.beginPath(); c.moveTo(x, top); c.lineTo(x + u * (0.9 + (i % 2) * 0.7), top); c.lineTo(x + u * (3.6 + (i % 2)) , Y(0.3) + l); c.lineTo(x + u * 1.6, Y(0.3) + l); c.fill();
  }
  c.restore();
  // Fischschwärme ziehen durch.
  for (let n = 0; n < 4; n++) {
    const dir = n % 2 ? 1 : -1, span = d.wide + 14, cx = ((now * (1.1 + n * 0.25) * dir + n * 13) % span + span) % span - 7, cy = 3.2 + n * 2.6, col = ['#ffd66e', '#ff8f7a', '#9fe8ff', '#d9a6ff'][n];
    for (let i = 0; i < 8; i++) {
      const x = cx + ((i * 0.618) % 1) * 2.6, y = cy + ((i * 0.381) % 1) * 1.5 + Math.sin(now * 2 + i) * 0.1, k = u * 0.15, wag = Math.sin(now * 14 + i * 2) * 0.35;
      if (X(x) < -20 || X(x) > W + 20) continue;
      c.save(); c.translate(X(x), Y(y)); c.scale(dir * k, k); c.globalAlpha = 0.85; c.fillStyle = col;
      c.beginPath(); c.ellipse(0, 0, 1.2, 0.62, 0, 0, 7); c.fill(); c.beginPath(); c.moveTo(-0.9, 0); c.lineTo(-2, -0.7 + wag); c.lineTo(-2, 0.7 + wag); c.fill();
      c.fillStyle = '#1d2630'; c.beginPath(); c.arc(0.6, -0.12, 0.17, 0, 7); c.fill(); c.restore();
    }
  }
  c.globalAlpha = 1;
  c.imageSmoothingEnabled = true;
  c.drawImage(world.image, X(0), Y(0), d.wide * u, d.deep * u);
  // Boje an der Leine über dem Einstieg
  c.strokeStyle = 'rgba(240,230,200,.7)'; c.lineWidth = u * 0.05; c.beginPath(); c.moveTo(X(d.wide / 2), Y(0.2)); c.quadraticCurveTo(X(d.wide / 2 + Math.sin(now) * 0.3), Y(3), X(d.wide / 2), Y(5.2)); c.stroke();
  drawBuoy(c, X(d.wide / 2), Y(0.35 + Math.sin(now * 1.7) * 0.07), u, now);
  for (const w of world.weeds) {
    const x = X(w.x); if (x < -u * 2 || x > W + u * 2) continue;
    const bend = Math.sin(now * 1.1 + w.shift) * 0.3, cols = [['#1f6b4c', '#4fb06a'], ['#5b7a2c', '#a5c24a'], ['#7a3a5e', '#d0708f']][w.col];
    for (const [q, f] of [[0.2, '#132433'], [0.13, cols[0]], [0.05, cols[1]]] as const) { c.strokeStyle = f; c.lineWidth = u * q; c.lineCap = 'round'; c.beginPath(); c.moveTo(x, Y(w.y)); c.bezierCurveTo(x - u * 0.2, Y(w.y - w.h * 0.35), x + u * (0.25 + bend * 0.5), Y(w.y - w.h * 0.65), x + u * bend, Y(w.y - w.h)); c.stroke(); }
  }
  for (const t of d.things) if (!t.gone && X(t.x) > -u * 4 && X(t.x) < W + u * 4) thing(s, d, t);
  diver(s, d);
  // Je tiefer, desto dunkler. Die Stirnlampe leuchtet voraus, Bullaugen schimmern.
  const dark = Math.min(0.72, Math.max(0, (d.y - 5) / 16));
  if (dark > 0.02) {
    const g = c.createRadialGradient(X(d.x + d.facing * 0.8), Y(d.y), u * 0.8, X(d.x + d.facing * 0.8), Y(d.y), u * 6.5);
    g.addColorStop(0, 'rgba(4,12,34,0)'); g.addColorStop(0.45, `rgba(4,12,34,${dark * 0.45})`); g.addColorStop(1, `rgba(4,12,34,${dark})`);
    c.fillStyle = g; c.fillRect(0, 0, W, H);
    c.globalCompositeOperation = 'lighter';
    for (const l of world.lights) glow(c, X(l.x), Y(l.y), l.r * u, l.color ?? '120,220,230', (l.color ? 0.42 : 0.28) * dark);
    for (const t of d.things) if (!t.gone && (t.kind === 'jelly' || t.kind === 'safe')) glow(c, X(t.x), Y(t.kind === 'jelly' ? jellyY(t, d.time) : t.y), u * 1.7, t.kind === 'jelly' ? '110,235,255' : '255,214,110', 0.5 * dark);
    c.globalCompositeOperation = 'source-over';
  }
}
function glow(c: Ctx, x: number, y: number, r: number, color: string, a: number) {
  const g = c.createRadialGradient(x, y, 0, x, y, r); g.addColorStop(0, `rgba(${color},${a})`); g.addColorStop(1, `rgba(${color},0)`); c.fillStyle = g; c.fillRect(x - r, y - r, r * 2, r * 2);
}

function thing(s: DiveStage, d: Dive, t: DiveThing) {
  const { c, u, X, Y, now } = s, x = X(t.x), y = Y(t.y);
  if (t.kind === 'crate' || t.kind === 'safe') {
    const near = Math.hypot(t.x - d.x, t.y - d.y) < 4, beat = s.calm ? 0.5 : (now * 0.8 + t.id * 0.3) % 1;
    if (near || t.kind === 'safe') { c.strokeStyle = `rgba(255,232,140,${0.9 - beat * 0.9})`; c.lineWidth = u * 0.06; c.beginPath(); c.arc(x, y, u * (0.5 + beat * 0.45), 0, 7); c.stroke(); }
    if (t.kind === 'crate') draw(c, t.id % 3 ? parcelSprite() : objectSprite('chest', 0.5, 0, true), x, y + u * 0.3, u * 0.92);
    else {
      const shake = d.opening > 0 && !s.calm ? Math.sin(now * 60) * u * 0.03 : 0;
      draw(c, safeSprite(), x + shake, y, u);
      if (d.opening > 0) { c.strokeStyle = '#ffd66e'; c.lineWidth = u * 0.12; c.lineCap = 'round'; c.beginPath(); c.arc(x, y, u * 0.85, -Math.PI / 2, -Math.PI / 2 + Math.min(1, d.opening / DIVE.safeSeconds) * Math.PI * 2); c.stroke(); }
    }
  } else if (t.kind === 'vent') {
    const full = d.time >= (t.at ?? 0);
    c.fillStyle = '#14263a'; c.beginPath(); c.ellipse(x, y + u * 0.46, u * 0.36, u * 0.12, 0, 0, 7); c.fill();
    for (let i = 0; i < (full ? 11 : 2); i++) { const k = (now * 0.55 + i * 0.137) % 1; bubble(c, x + Math.sin(k * 7 + i * 2) * u * 0.24, y + u * (0.4 - k * 2.3), u * (0.07 + (i % 4) * 0.035) * (0.6 + k * 0.6), full ? 1 - k * 0.6 : 0.4); }
    if (full) bubble(c, x, y - u * 0.35 + Math.sin(now * 2) * u * 0.06, u * 0.36, 1);
  } else if (t.kind === 'eel') {
    const reach = eelReach(t, d.time);
    if (reach <= 0) { if (Math.sin(now * 0.9 + t.id) > -0.2) for (const e of [-1, 1]) oval(c, x + e * u * 0.1, y, u * 0.05, u * 0.05, '#ffe04a'); return; }
    const warn = d.time - t.at! < DIVE.eel.warn, tip = x + t.dir! * u * (0.3 + reach), wig = (k: number) => Math.sin(k * 7 - now * 16) * u * 0.09 * Math.min(1, reach);
    c.save(); c.beginPath(); c.rect(t.dir! > 0 ? x : x - u * 9, y - u * 3, u * 9, u * 6); c.clip(); c.lineCap = 'round'; c.lineJoin = 'round';
    for (const [w, f] of [[0.56, '#1d2630'], [0.46, '#6f8a35'], [0.2, '#a9c25a']] as const) { c.strokeStyle = f; c.lineWidth = u * w; c.beginPath(); for (let i = 0; i <= 12; i++) { const k = i / 12, px = x + (tip - x) * k; if (i) c.lineTo(px, y + wig(k) - (w === 0.2 ? u * 0.08 : 0)); else c.moveTo(px, y); } c.stroke(); }
    c.translate(tip, y + wig(1)); c.scale(t.dir!, 1);
    const jaw = warn ? 0.12 + Math.abs(Math.sin(now * 20)) * 0.08 : 0.24;
    for (const [q, f] of [[1.14, '#1d2630'], [1, '#7f9c3d']] as const) { c.fillStyle = f; c.beginPath(); c.ellipse(u * 0.12, -u * jaw * 0.6, u * 0.36 * q, u * 0.2 * q, -jaw, 0, 7); c.fill(); c.beginPath(); c.ellipse(u * 0.1, u * jaw * 0.7, u * 0.32 * q, u * 0.13 * q, jaw, 0, 7); c.fill(); }
    c.fillStyle = '#fff3d6'; for (let i = 0; i < 4; i++) { c.beginPath(); c.moveTo(u * (0.12 + i * 0.08), -u * jaw * 0.25); c.lineTo(u * (0.16 + i * 0.08), u * 0.05); c.lineTo(u * (0.2 + i * 0.08), -u * jaw * 0.3); c.fill(); }
    oval(c, u * 0.1, -u * jaw - u * 0.05, u * 0.09, u * 0.09, '#ffe04a'); oval(c, u * 0.13, -u * jaw - u * 0.05, u * 0.04, u * 0.06, '#1d2630');
    c.restore();
    if (warn) { c.fillStyle = '#ff7a55'; c.font = `900 ${u * 0.8}px Figtree, sans-serif`; c.textAlign = 'center'; c.strokeStyle = '#1d2630'; c.lineWidth = u * 0.14; c.strokeText('!', x + t.dir! * u * 0.7, y - u * 0.7); c.fillText('!', x + t.dir! * u * 0.7, y - u * 0.7); }
  } else if (t.kind === 'jelly') drawJelly(c, x, Y(jellyY(t, d.time) + 0.45), u * 1.05, { time: now + t.id, hurt: false, charge: 0, id: t.id, health: 1, angle: Math.PI / 2 });
  else draw(c, perkSprite('urchin'), x, y, u * 0.95);
}

export function bubble(c: Ctx, x: number, y: number, r: number, a: number) {
  c.fillStyle = `rgba(210,250,255,${0.22 * a})`; c.strokeStyle = `rgba(240,255,255,${0.8 * a})`; c.lineWidth = Math.max(1, r * 0.16);
  c.beginPath(); c.arc(x, y, r, 0, 7); c.fill(); c.stroke();
  c.fillStyle = `rgba(255,255,255,${0.9 * a})`; c.beginPath(); c.arc(x - r * 0.35, y - r * 0.38, r * 0.2, 0, 7); c.fill();
}

/** Der Taucher: liegt in Schwimmrichtung, mit Maske, Schnorchel und Flossen. Der Hut bleibt selbstverständlich auf. */
function diver(s: DiveStage, d: Dive) {
  const { c, u, X, Y, now } = s, k = u / U, speed = Math.hypot(d.vx, d.vy), out = d.phase === 'fainted', hurt = d.time - d.hurtAt < 0.14, safe = d.time - d.hurtAt < DIVE.safe && Math.floor(d.time * 14) % 2 === 0;
  const pitch = out ? -0.5 : speed > 0.8 ? Math.atan2(d.vy, Math.abs(d.vx) + 0.6) : 0.12, kick = Math.sin(now * (5 + speed * 2.2)), shirt = hurt ? '#ffffff' : { stripes: '#f3ead2', hawaii: '#1f9aa0', vest: '#ff7a2c', trunks: '#d99a6c', page: '#b3263a', robe: '#fdfbf4' }[s.look.wear], skin = '#d99a6c';
  c.save(); c.translate(X(d.x), Y(d.y + Math.sin(now * 2) * 0.04)); c.scale(d.facing * k * 0.92, k * 0.92); c.rotate(pitch); c.globalAlpha = safe ? 0.6 : 1; c.lineCap = c.lineJoin = 'round';
  const limb = (pts: number[], col: string, w: number) => { line(c, pts, '#1d2630', w + 2); line(c, pts, col, w); };
  // Beine und Flossen schlagen gegeneinander.
  for (const f of [1, -1]) {
    const a = kick * f * 5; limb([-7, 1 + f, -15, 1 + a * 0.5, -21, 1 + a], f > 0 ? '#28506a' : '#2f5d73', 4.4);
    c.save(); c.translate(-21, 1 + a); c.rotate(a * 0.07); poly(c, [1, -3, -12, -5.6, -14, 1, -12, 6, 1, 3], '#1d2630'); poly(c, [0, -2, -11, -4.2, -12.4, 0.8, -11, 4.6, 0, 2], f > 0 ? '#ff9a3c' : '#ffb95c'); c.restore();
  }
  const reach = Math.sin(now * (3 + speed)) * 4;
  limb([4, 2, 11, 7 + reach * 0.5, 17, 5 + reach], '#c4865a', 3.6);
  c.beginPath(); c.roundRect(-10, -6.6, 19, 13, 5.5); c.fillStyle = '#1d2630'; c.fill(); c.beginPath(); c.roundRect(-9, -5.6, 17, 11, 5); c.fillStyle = shirt; c.fill();
  if (s.look.wear === 'stripes' && !hurt) { c.save(); c.clip(); c.fillStyle = '#e4573d'; for (const x of [-7, -1.5, 4]) c.fillRect(x, -7, 2.7, 14); c.restore(); }
  limb([2, -1, 9, -4 - reach * 0.6, 16, -3 - reach], skin, 3.8);
  // Netz mit der Beute hinter dem Rücken
  if (d.crates) { const r = Math.min(8, 3.6 + d.crates * 0.6); oval(c, -4, -9 - r * 0.6, r + 1, r + 1, '#1d2630'); oval(c, -4, -9 - r * 0.6, r, r, '#c69355'); for (let i = -1; i <= 1; i++) { line(c, [-4 + i * r * 0.6, -9 - r * 1.5, -4 + i * r * 0.6, -9 + r * 0.3], '#fff3d6', 0.8); line(c, [-4 - r * 0.9, -9 - r * 0.6 + i * r * 0.55, -4 + r * 0.9, -9 - r * 0.6 + i * r * 0.55], '#fff3d6', 0.8); } }
  // Kopf bleibt aufrecht.
  c.translate(12.5, -5); c.rotate(-pitch * 0.75);
  oval(c, 0, 0, 8.3, 8.1, '#1d2630'); oval(c, 0, 0, 7.3, 7.1, skin);
  c.save(); c.translate(-0.6, 25.4); drawHat(c, 0, 0.6, false, s.look.hat); c.restore();
  c.beginPath(); c.roundRect(-1.4, -3.4, 9.4, 6.6, 2.6); c.fillStyle = '#1d2630'; c.fill(); c.beginPath(); c.roundRect(-0.4, -2.4, 7.4, 4.6, 1.8); c.fillStyle = '#9fe8f5'; c.fill();
  if (out) { for (const x of [1.4, 5]) { line(c, [x - 1, -1, x + 1, 1], '#1d2630', 0.9); line(c, [x + 1, -1, x - 1, 1], '#1d2630', 0.9); } } else { oval(c, 2, 0, 1.1, 1.6, '#2a2230'); oval(c, 5.4, 0, 1.1, 1.6, '#2a2230'); }
  line(c, [-4.6, 1.6, -7.6, -2, -8, -12], '#1d2630', 4); line(c, [-4.6, 1.6, -7.6, -2, -8, -12], '#e4573d', 2.2); line(c, [-8, -10.6, -8, -12.6], '#ffd66e', 2.4);
  oval(c, 4.4, 4.6, d.air < 0.25 ? 1.8 : 1, d.air < 0.25 ? 1.7 : 0.7, '#7d4a30');
  c.restore();
  // Luftring um den Kopf, sobald es knapp wird
  if (d.phase === 'diving' && d.air < 0.35) { const beat = 0.7 + Math.sin(now * 10) * 0.3; c.strokeStyle = `rgba(255,110,80,${beat})`; c.lineWidth = u * 0.1; c.beginPath(); c.arc(X(d.x), Y(d.y), u * 1.15, -Math.PI / 2, -Math.PI / 2 + d.air * Math.PI * 2); c.stroke(); }
}

/** Rote Boje mit Fähnchen, auch auf der Insel zu sehen. */
export function drawBuoy(c: Ctx, x: number, y: number, unit: number, time: number) {
  const s = sprite('boje', 44, 60, 22, 46, (q) => {
    line(q, [0, -14, 0, -38], '#e8dcc2', 2); poly(q, [0.6, -38, 15, -33, 0.6, -27.4], '#ffd66e'); poly(q, [0.6, -32.6, 15, -33, 0.6, -27.4], '#e59a1f');
    oval(q, 0, -2, 12, 11, '#e4573d'); poly(q, [-11.4, -5, 11.4, -5, 12, 0.6, -12, 0.6], '#fff3d6'); poly(q, [-7, -11, 7, -11, 4.4, -16, -4.4, -16], '#b3263a'); oval(q, -4.4, -7.4, 3, 1.8, '#ff9d85');
  });
  c.save(); c.translate(x, y); c.rotate(Math.sin(time * 1.9) * 0.12); draw(c, s, 0, 0, unit * 1.05); c.restore();
}
