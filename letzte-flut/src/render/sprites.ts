import type { Look } from '../logic/achievements';
import type { BuildId, Item, ObjectKind, ToolId } from '../logic/balance';

type Ctx = CanvasRenderingContext2D;
export interface Sprite { image: HTMLCanvasElement; w: number; h: number; ax: number; ay: number }

/** Ein Feld ist in den Zeichnungen 32 Einheiten groß. */
export const U = 32;
const SCALE = 3;
const cache = new Map<string, Sprite>();

function sprite(key: string, w: number, h: number, ax: number, ay: number, draw: (c: Ctx) => void): Sprite {
  let s = cache.get(key);
  if (!s) {
    const image = document.createElement('canvas');
    image.width = w * SCALE;
    image.height = h * SCALE;
    const c = image.getContext('2d')!;
    c.scale(SCALE, SCALE);
    c.translate(ax, ay);
    c.lineJoin = c.lineCap = 'round';
    draw(c);
    s = { image, w, h, ax, ay };
    cache.set(key, s);
  }
  return s;
}

export function poly(c: Ctx, points: number[], fill: string) {
  c.beginPath();
  for (let i = 0; i < points.length; i += 2) c.lineTo(points[i], points[i + 1]);
  c.closePath();
  c.fillStyle = fill;
  c.fill();
}
export function oval(c: Ctx, x: number, y: number, rx: number, ry: number, fill: string, turn = 0) {
  c.beginPath();
  c.ellipse(x, y, rx, ry, turn, 0, 7);
  c.fillStyle = fill;
  c.fill();
}
function line(c: Ctx, points: number[], color: string, width: number) {
  c.beginPath();
  for (let i = 0; i < points.length; i += 2) c.lineTo(points[i], points[i + 1]);
  c.strokeStyle = color;
  c.lineWidth = width;
  c.stroke();
}
const shadow = (c: Ctx, x: number, y: number, rx: number, ry: number) => oval(c, x, y, rx, ry, 'rgba(18,40,48,.28)');

function palm(c: Ctx, v: number) {
  const lean = [-7, 5, 10][v];
  shadow(c, 6, 1, 17, 6);
  for (let i = 0; i < 9; i++) {
    const t = i / 9, x = lean * t * t, y = -t * 44;
    poly(c, [x - 4 + t, y, x + 4 - t, y, x + 4.6 - t + lean * 0.05, y - 5.4, x - 4.6 + t + lean * 0.05, y - 5.4], i % 2 ? '#a06c3c' : '#8a5830');
    poly(c, [x + 1, y, x + 4 - t, y, x + 4.6 - t, y - 5.4, x + 1.4, y - 5.4], 'rgba(60,30,20,.25)');
  }
  const leaf = (a: number, len: number, col: string, mid: string) => {
    c.save();
    c.translate(lean, -45);
    c.rotate(a);
    c.beginPath();
    c.moveTo(0, 0);
    c.quadraticCurveTo(len * 0.5, -11, len, 5);
    c.lineTo(len * 0.86, 4); c.lineTo(len * 0.82, 8); c.lineTo(len * 0.68, 3.5); c.lineTo(len * 0.62, 7.5);
    c.lineTo(len * 0.48, 2.6); c.lineTo(len * 0.4, 6); c.lineTo(len * 0.26, 2);
    c.closePath();
    c.fillStyle = col;
    c.fill();
    line(c, [0, 0, len * 0.45, -4, len * 0.9, 3], mid, 1);
    c.restore();
  };
  for (const a of [2.7, 0.45, 1.5]) leaf(a, 25, '#2b6b3f', '#1f5433');
  for (const a of [3.4, -0.25, 2.1, 1.0]) leaf(a, 27, '#3f8d47', '#2f7440');
  for (const a of [4.1, 5.3, 4.7]) leaf(a, 23, '#6bb04c', '#4b9145');
  oval(c, lean - 3, -42, 3, 3, '#6b4020');
  oval(c, lean + 3, -41, 3, 3, '#7d4c26');
}

function tree(c: Ctx, v: number) {
  shadow(c, 5, 1, 19, 7);
  poly(c, [-5, 2, -3.5, -18, 4, -18, 6, 2, 9, 4, -8, 4], '#6f4a2d');
  poly(c, [1, 3, 1, -18, 4, -18, 6, 2, 9, 4], '#573822');
  const blob = (x: number, y: number, r: number, col: string) => {
    c.beginPath();
    for (let i = 0; i < 9; i++) {
      const a = (i / 9) * 6.283 + v;
      c.arc(x + Math.cos(a) * r * 0.72, y + Math.sin(a) * r * 0.6, r * 0.42, 0, 7);
      c.closePath();
    }
    c.rect(x - r * 0.6, y - r * 0.5, r * 1.2, r);
    c.fillStyle = col;
    c.fill();
  };
  const w = [0, 2, -2][v];
  blob(w, -28, 21, '#235c3c');
  blob(w - 3, -34, 19, '#33794a');
  blob(w - 6, -40, 14, '#4f9a50');
  blob(w - 8, -44, 7, '#7dbb58');
  for (const [x, y] of [[8, -30], [-14, -26], [2, -20]]) oval(c, x, y, 2.2, 1.5, '#4f9a50');
}

function giant(c: Ctx, v: number) {
  shadow(c, 8, 2, 34, 11);
  for (const [x, y] of [[-24, 5], [-13, 9], [14, 9], [25, 4]]) poly(c, [x * 0.2, -26, x * 0.5, -6, x, y, x * 0.72, y + 1, x * 0.1, 2], '#54382a');
  poly(c, [-9, 6, -7, -62, 8, -62, 11, 6], '#6e4a34');
  poly(c, [2, 6, 2, -62, 8, -62, 11, 6], '#51352a');
  for (const x of [-4, 0, 5]) line(c, [x, -2, x * 0.8, -26, x, -52], 'rgba(40,24,20,.35)', 1.2);
  const crown = (x: number, y: number, rx: number, ry: number, col: string) => {
    c.beginPath();
    for (let i = 0; i < 11; i++) {
      const a = (i / 11) * 6.283 + v * 0.7;
      c.moveTo(x + Math.cos(a) * rx * 0.75 + rx * 0.33, y + Math.sin(a) * ry * 0.7);
      c.arc(x + Math.cos(a) * rx * 0.75, y + Math.sin(a) * ry * 0.7, rx * 0.33, 0, 7);
    }
    c.ellipse(x, y, rx * 0.8, ry * 0.8, 0, 0, 7);
    c.fillStyle = col;
    c.fill();
  };
  crown(0, -66, 41, 20, '#12463c');
  crown(-3, -74, 36, 18, '#1c6148');
  crown(-8, -82, 27, 13, '#2f8152');
  crown(-13, -88, 14, 7, '#62aa57');
  for (const [x, y, l] of [[-29, -58, 24], [-18, -52, 15], [21, -55, 28], [32, -60, 16]]) {
    c.beginPath(); c.moveTo(x, y); c.quadraticCurveTo(x + 3, y + l * 0.5, x - 1, y + l);
    c.strokeStyle = '#2f8152'; c.lineWidth = 1.8; c.stroke();
    oval(c, x - 1, y + l, 2.2, 3, v % 2 ? '#f07fa0' : '#f2b64a');
  }
}

function thicket(c: Ctx, v: number) {
  shadow(c, 2, 5, 18, 6);
  const frond = (a: number, len: number, col: string, rib: string) => {
    c.save(); c.translate(0, 2); c.rotate(a);
    c.beginPath(); c.moveTo(0, 0); c.quadraticCurveTo(-7, -len * 0.55, 0, -len); c.quadraticCurveTo(7, -len * 0.55, 0, 0);
    c.fillStyle = col; c.fill();
    line(c, [0, -2, 0, -len * 0.86], rib, 1);
    c.restore();
  };
  for (const a of [-1.35, 1.35, -0.45, 0.5]) frond(a, 24, '#175244', '#0f3d35');
  for (const a of [-0.95, 0.9, 0.05]) frond(a, 25 + v * 2, '#24764f', '#175244');
  for (const a of [-0.6, 0.35]) frond(a, 20, '#58a653', '#2f8152');
  if (v === 1) for (const [x, y] of [[-6, -13], [8, -9]]) { oval(c, x, y, 3.4, 3, '#f07fa0'); oval(c, x, y, 1.2, 1.1, '#ffe58a'); }
}

/** Verkohlter Baum auf der Vulkaninsel, manche mit glimmenden Rissen. */
function charred(c: Ctx, v: number) {
  shadow(c, 6, 1, 14, 5);
  const bark = '#3b3036', light = '#5a4a4c';
  poly(c, [-6, 3, -3.5, -30, 3, -31, 6, 3], bark);
  poly(c, [-6, 3, -3.5, -30, -1, -30, -2, 3], light);
  const arms = [[[-2, -24, -13, -37, -12, -47], [2, -28, 12, -42, 20, -46], [0, -30, 2, -52], [9, -38, 9, -50]],
    [[1, -20, 13, -31, 15, -44], [-1, -28, -8, -45, -5, -56], [-6, -40, -16, -44], [10, -29, 20, -31]],
    [[-1, -26, -14, -34, -21, -33], [1, -28, 8, -48, 6, -58], [6, -42, 15, -50], [-10, -32, -13, -45]]][v];
  for (const a of arms) line(c, a, bark, 3.6);
  for (const a of arms) line(c, a.map((n) => n - 0.7), light, 1.1);
  line(c, [0, 0, 2, -9, -1, -16], '#ff8a3c', 1.6);
  if (v !== 1) line(c, [2, -9, 4, -14], '#ffc75a', 1.1);
  for (const a of arms.slice(0, 2)) oval(c, a[a.length - 2], a[a.length - 1], 1.5, 1.5, '#ff8a3c');
}

function obsidian(c: Ctx, v: number, damage: number) {
  shadow(c, 4, 4, 17, 6);
  const shard = (x: number, y: number, w: number, h: number, lean: number) => {
    poly(c, [x - w, y, x - w * 0.7 + lean, y - h * 0.7, x + lean, y - h, x + w * 0.8 + lean, y - h * 0.6, x + w, y], '#2b2140');
    poly(c, [x - w, y, x - w * 0.7 + lean, y - h * 0.7, x + lean, y - h, x - w * 0.1, y], '#6b57a0');
    poly(c, [x + lean, y - h, x + w * 0.8 + lean, y - h * 0.6, x + w * 0.35, y - h * 0.35], '#453566');
    line(c, [x - w * 0.6 + lean, y - h * 0.66, x + lean, y - h], '#cbb8ff', 1.2);
  };
  shard(-8, 5, 6, 17 + v * 2, -4);
  shard(9, 5, 6, 15 + (v % 2) * 5, 4);
  shard(0, 7, 8, 27 - v * 2, v - 1);
  if (damage > 0) line(c, [-3, -10, 1, -5, -1, 1], '#f1eaff', 1.4);
}

function rock(c: Ctx, v: number, damage: number) {
  shadow(c, 4, 3, 17, 6);
  const p = [
    [-15, 3, -13, -9, -4, -17, 8, -14, 15, -4, 14, 4, 0, 6],
    [-14, 4, -15, -5, -8, -14, 3, -12, 10, -18, 15, -7, 15, 3, 2, 6],
    [-16, 3, -10, -13, 1, -19, 11, -10, 15, 3, 1, 6],
  ][v];
  poly(c, p, '#7d8286');
  poly(c, [p[2], p[3], p[4], p[5], p[6], p[7], 2, -7, -6, -4], '#b7b8b1');
  poly(c, [2, -7, p[6], p[7], p[8], p[9], p[10], p[11], 3, 5], '#5d6570');
  line(c, [2, -7, 3, 4], '#4f5761', 1);
  oval(c, -8, 3, 5, 2, '#6c9450');
  if (damage > 0) line(c, [-6, -13, -2, -8, -5, -3, 0, 1], '#3b424c', 1.6);
  if (damage > 0.5) line(c, [8, -11, 5, -6, 9, -1], '#3b424c', 1.6);
}

function fiber(c: Ctx, v: number) {
  shadow(c, 2, 2, 11, 4);
  for (let i = 0; i < 11; i++) {
    const t = i / 10 - 0.5, h = 15 + ((i * 7 + v * 3) % 5) * 2;
    c.beginPath();
    c.moveTo(t * 10 - 1.6, 3);
    c.quadraticCurveTo(t * 14, -h * 0.6, t * 28, -h);
    c.quadraticCurveTo(t * 14 + 2.4, -h * 0.5, t * 10 + 1.6, 3);
    c.fillStyle = ['#b9b04c', '#8fa044', '#d6c765'][i % 3];
    c.fill();
  }
  for (const [x, y] of [[-7, -19], [1, -23], [8, -18]]) oval(c, x, y, 1.8, 4, '#f0e2a0', x / 20);
}

function berry(c: Ctx, full: boolean) {
  shadow(c, 3, 3, 15, 5);
  for (const [x, y, r, col] of [[-6, -4, 9, '#2f6b45'], [6, -4, 10, '#2a6040'], [0, -10, 10, '#3f8450'], [-3, -13, 6, '#5b9f59']] as const) oval(c, x, y, r, r * 0.85, col);
  if (full) for (const [x, y] of [[-9, -5], [-3, -3], [4, -7], [10, -4], [1, -13], [-5, -12], [7, -12]]) {
    oval(c, x, y, 2.6, 2.6, '#c22f5b');
    oval(c, x - 0.8, y - 0.9, 0.8, 0.8, '#ffc2d2');
  }
}

function chest(c: Ctx) {
  shadow(c, 3, 5, 16, 5);
  poly(c, [-13, -6, 13, -6, 12, 6, -12, 6], '#8d5a2e');
  poly(c, [-14, -13, -10, -17, 10, -17, 14, -13, 14, -6, -14, -6], '#b0763c');
  line(c, [-14, -6, 14, -6], '#5c381d', 1.6);
  for (const x of [-8, 8]) line(c, [x, -17, x, 6], '#e0b04a', 2.6);
  poly(c, [-3, -8, 3, -8, 3, -1, -3, -1], '#ffd66e');
  oval(c, 0, -5, 1, 1.4, '#5c381d');
}

function stake(c: Ctx, x: number, y: number, h: number, col: string, side: string) {
  poly(c, [x - 4, y, x - 4, y - h, x, y - h - 6, x + 4, y - h, x + 4, y], col);
  poly(c, [x + 1, y, x + 1, y - h - 4.5, x + 4, y - h, x + 4, y], side);
}

function building(c: Ctx, kind: BuildId, worn: number, extra: number, sail: Look['sail'] = 'plain') {
  const cloth = CLOTH[sail];
  switch (kind) {
    case 'palisade':
      shadow(c, 3, 14, 17, 5);
      for (const [x, h] of [[-12, 25], [-4, 29], [4, 26], [12, 28]]) stake(c, x, 14, h - worn * (x === 4 ? 14 : 5), '#a87443', '#825530');
      line(c, [-16, 2, 16, 1], '#d9c07a', 3);
      line(c, [-16, 3.4, 16, 2.4], '#a68f50', 1);
      break;
    case 'gate':
      shadow(c, 3, 14, 17, 5);
      stake(c, -13, 14, 33, '#a87443', '#825530');
      stake(c, 13, 14, 33, '#a87443', '#825530');
      for (const y of [-8, 0, 8]) poly(c, [-9, y, 9, y, 9, y + 5, -9, y + 5], '#c69355');
      line(c, [-8, 12, 8, -7], '#8a5d33', 3);
      oval(c, 6, 3, 1.6, 1.6, '#4a2f1c');
      break;
    case 'wall':
      shadow(c, 3, 14, 18, 5);
      poly(c, [-16, 15, -16, -14, 16, -14, 16, 15], '#5d6570');
      for (let r = 0; r < 3; r++) for (let i = -1; i < 3; i++) {
        const x = Math.max(-16, -16 + i * 13 + (r % 2) * 6), y = -6 + r * 7, e = Math.min(16, -16 + i * 13 + (r % 2) * 6 + 12);
        if (e - x > 2) poly(c, [x, y, e, y, e, y + 6, x, y + 6], ['#8d949a', '#7d858d', '#9ba09f'][(i + r + 3) % 3]);
      }
      poly(c, [-16, -16, 16, -16, 16, -7, -16, -7], '#c2c4bd');
      line(c, [-6, -16, -6, -7, 5, -7, 5, -16], '#9ba09f', 1);
      if (worn > 0.4) line(c, [-10, -12, -5, -2, -9, 4, -3, 12], '#3b424c', 2);
      break;
    case 'trap':
      poly(c, [-14, -10, 14, -10, 14, 13, -14, 13], '#6b4528');
      poly(c, [-12, -8, 12, -8, 12, 11, -12, 11], '#4b2f1c');
      for (let y = 0; y < 3; y++) for (let x = 0; x < 3; x++) poly(c, [-11 + x * 8, y * 6, -8 + x * 8, y * 6 - 10, -5 + x * 8, y * 6], (x + y) % 2 ? '#e9ddb8' : '#cbb98a');
      break;
    case 'fire':
      shadow(c, 2, 8, 15, 6);
      for (let i = 0; i < 9; i++) {
        const a = (i / 9) * 6.283;
        oval(c, Math.cos(a) * 12, 5 + Math.sin(a) * 6.5, 4, 3.2, i % 2 ? '#7d858d' : '#9aa09f');
      }
      line(c, [-8, 7, 7, 0], '#6b4528', 4);
      line(c, [8, 7, -7, 0], '#8a5a34', 4);
      if (extra) oval(c, 0, 4, 6, 3, '#3a3a3f');
      break;
    case 'boat': {
      // Mittelpunkt des 3 × 2 Felder großen Platzes. extra = fertige Teile.
      shadow(c, 3, 19, 48, 11);
      for (const x of [-28, 0, 28]) line(c, [x - 7, 24, x + 7, 24], '#6b4528', 5);
      if (extra === 0) {
        line(c, [-38, 12, 40, 12], '#8a5a34', 5);
        for (let i = 0; i < 7; i++) line(c, [-32 + i * 11, 13, -35 + i * 12, -6 - Math.abs(3 - i)], '#c69355', 3.4);
        line(c, [-38, 12, -45, -9], '#a87443', 4);
        line(c, [40, 12, 48, -12], '#a87443', 4);
      } else {
        c.beginPath();
        c.moveTo(-46, -8); c.quadraticCurveTo(0, 2, 50, -13);
        c.quadraticCurveTo(43, 20, 22, 22); c.lineTo(-26, 22); c.quadraticCurveTo(-42, 18, -46, -8);
        c.fillStyle = '#b0763c'; c.fill();
        c.beginPath();
        c.moveTo(-46, -8); c.quadraticCurveTo(0, 2, 50, -13); c.quadraticCurveTo(4, -15, -46, -8);
        c.fillStyle = '#5c381d'; c.fill();
        for (const y of [4, 12]) { c.beginPath(); c.moveTo(-43, y - 5); c.quadraticCurveTo(0, y + 6, 46, y - 8); c.strokeStyle = '#8a5a34'; c.lineWidth = 1.5; c.stroke(); }
        c.beginPath(); c.moveTo(-46, -8); c.quadraticCurveTo(0, 2, 50, -13); c.strokeStyle = '#e8c07a'; c.lineWidth = 2.6; c.stroke();
      }
      if (extra >= 2) {
        line(c, [2, -4, 2, -70], '#7a4f2b', 5);
        line(c, [-26, -14, 34, -18], '#8a5a34', 3.4);
        line(c, [2, -68, 46, -14], '#d9c07a', 1);
        line(c, [2, -68, -42, -8], '#d9c07a', 1);
      }
      if (extra >= 3) {
        c.beginPath(); c.moveTo(6, -66); c.quadraticCurveTo(36, -44, 35, -20); c.lineTo(6, -17); c.closePath();
        c.fillStyle = cloth[0]; c.fill();
        const front = new Path2D('M6 -66 Q36 -44 35 -20 L6 -17 Z');
        c.beginPath(); c.moveTo(-2, -62); c.quadraticCurveTo(-20, -38, -27, -16); c.lineTo(-2, -16); c.closePath();
        c.fillStyle = cloth[1]; c.fill();
        c.save(); c.clip(front); pattern(c, sail); c.restore();
        poly(c, [2, -70, 18, -76, 2, -80], cloth[2]);
      }
      break;
    }
  }
}

/** Vorsegel, Hintersegel und Wimpel je Skin. */
const CLOTH: Record<Look['sail'], [string, string, string]> = {
  plain: ['#f7ecd0', '#e6d5ab', '#e4573d'], towel: ['#eaf6f4', '#cfe3e2', '#2fa7a4'], star: ['#24507a', '#1b3d60', '#ffd66e'],
  pirate: ['#2c2a33', '#1f1d25', '#e4573d'], gold: ['#f6c945', '#d79c22', '#fff3d6'],
};
/** Muster auf dem großen Segel, etwa 6..35 breit und -66..-17 hoch. */
function pattern(c: Ctx, sail: Look['sail']) {
  if (sail === 'plain') poly(c, [6, -48, 27, -46, 40, -36, 6, -36], '#e4573d');
  else if (sail === 'towel') for (let y = -62; y < -16; y += 11) poly(c, [4, y, 40, y + 2, 40, y + 7, 4, y + 5], y % 2 ? '#ff8ba0' : '#2fa7a4');
  else if (sail === 'star') {
    const points: number[] = [];
    for (let i = 0; i < 10; i++) { const a = -Math.PI / 2 + (i * Math.PI) / 5, r = i % 2 ? 4.4 : 10.5; points.push(18 + Math.cos(a) * r, -33 + Math.sin(a) * r); }
    poly(c, points, '#ffd66e');
  } else if (sail === 'pirate') {
    // Eine Krabbe statt Totenkopf, die Scheren gekreuzt.
    for (const s of [-1, 1]) { line(c, [18 - s * 9, -24, 18 + s * 9, -40], '#f3ead2', 3); oval(c, 18 + s * 9.5, -41, 4, 3.2, '#f3ead2', s * 0.6); }
    oval(c, 18, -32, 8.5, 6.6, '#f3ead2');
    for (const s of [-1, 1]) oval(c, 18 + s * 3.2, -33, 1.9, 2.3, '#2c2a33');
  } else {
    poly(c, [6, -70, 14, -62, 6, -16], '#ffe58a');
    poly(c, [18, -58, 24, -52, 20, -16, 12, -16], 'rgba(255,240,170,.75)');
    for (const [x, y] of [[27, -28], [11, -40]]) poly(c, [x, y - 5, x + 1.3, y - 1.3, x + 5, y, x + 1.3, y + 1.3, x, y + 5, x - 1.3, y + 1.3, x - 5, y, x - 1.3, y - 1.3], '#fffbe0');
  }
}

const third = (look: number) => Math.min(2, Math.floor(look * 3));

export function objectSprite(kind: ObjectKind, look: number, damage: number, full: boolean, volcano = false): Sprite {
  const v = third(look);
  if (volcano && (kind === 'palm' || kind === 'tree')) return sprite(`charred${v}`, 56, 72, 28, 62, (c) => charred(c, v));
  switch (kind) {
    case 'palm': return sprite(`palm${v}`, 80, 86, 40, 74, (c) => palm(c, v));
    case 'tree': return sprite(`tree${v}`, 64, 72, 32, 62, (c) => tree(c, v));
    case 'giant': return sprite(`giant${v}`, 100, 122, 50, 106, (c) => giant(c, v));
    case 'obsidian': return sprite(`obsidian${v}${damage > 0}`, 48, 44, 24, 30, (c) => obsidian(c, v, damage));
    case 'thicket': return sprite(`thicket${v}`, 60, 46, 30, 34, (c) => thicket(c, v));
    case 'rock': { const d = damage > 0.5 ? 0.6 : damage > 0 ? 0.3 : 0; return sprite(`rock${v}${d}`, 44, 36, 22, 24, (c) => rock(c, v, d)); }
    case 'fiber': return sprite(`fiber${v}`, 36, 36, 18, 28, (c) => fiber(c, v));
    case 'berry': return sprite(`berry${full}`, 40, 36, 20, 26, (c) => berry(c, full));
    case 'chest': return sprite('chest', 40, 34, 20, 22, chest);
  }
}

export function buildingSprite(kind: BuildId, whole: number, extra = 0, sail: Look['sail'] = 'plain'): Sprite {
  const worn = whole > 0.66 ? 0 : whole > 0.33 ? 0.5 : 1;
  if (kind === 'boat') return sprite(`boat${extra}${sail}`, 120, 118, 58, 86, (c) => building(c, kind, 0, extra, sail));
  return sprite(`${kind}${worn}${extra}`, 44, 56, 21, 36, (c) => building(c, kind, worn, extra));
}

export function wreckSprite(): Sprite {
  return sprite('wreck', 36, 28, 18, 16, (c) => {
    shadow(c, 2, 5, 14, 4);
    poly(c, [-14, 2, 10, -8, 13, -3, -11, 7], '#9b6a3c');
    poly(c, [-9, -6, -5, -9, 12, 5, 8, 8], '#c08a4e');
    oval(c, -7, 1, 1.4, 1.4, '#dfe5e6');
    oval(c, 6, -4, 1.4, 1.4, '#dfe5e6');
    c.beginPath(); c.arc(1, 0, 6, 0, 7); c.strokeStyle = '#6f8790'; c.lineWidth = 2.6; c.stroke();
  });
}

function handle(c: Ctx) { line(c, [-9, 10, 7, -7], '#8a5a34', 3.6); }
export function toolSprite(tool: ToolId): Sprite {
  return sprite(`tool-${tool}`, 32, 32, 16, 16, (c) => {
    if (tool === 'spear' || tool === 'glass') {
      line(c, [-12, 12, 6, -6], '#8a5a34', 3);
      if (tool === 'glass') { poly(c, [1, -8, 8, -14, 15, -15, 14, -8, 8, -1], '#3a2c58'); poly(c, [1, -8, 8, -14, 15, -15, 6, -6], '#a08be0'); }
      else poly(c, [3, -7, 13, -13, 7, -3], '#c7cbca');
      line(c, [3, -7, 7, -3], '#e8d48a', 3);
      return;
    }
    if (tool === 'sling') {
      line(c, [0, 13, 0, 2], '#6b4528', 4.4);
      line(c, [0, 3, -8, -9], '#8a5a34', 4);
      line(c, [0, 3, 8, -9], '#8a5a34', 4);
      c.beginPath(); c.moveTo(-8, -9); c.quadraticCurveTo(0, 3, 8, -9); c.strokeStyle = '#e8d48a'; c.lineWidth = 1.8; c.stroke();
      oval(c, 0, -3.4, 3.4, 3, '#b7b8b1');
      return;
    }
    handle(c);
    if (tool === 'axe') { poly(c, [1, -9, 7, -14, 14, -5, 9, 0, 4, -3], '#9aa3a8'); poly(c, [7, -14, 14, -5, 12, -4, 5, -12], '#d5d9d6'); }
    else { c.beginPath(); c.moveTo(-6, -11); c.quadraticCurveTo(9, -14, 12, 6); c.quadraticCurveTo(5, -4, -6, -11); c.fillStyle = '#b3babc'; c.fill(); }
    line(c, [3, -7, 7, -3], '#e8d48a', 2.4);
  });
}

export function itemSprite(item: Item): Sprite {
  if (item === 'wreck') return wreckSprite();
  return sprite(`item-${item}`, 32, 32, 16, 16, (c) => {
    if (item === 'wood') {
      for (const [x, y] of [[-3, 5], [3, -3]]) {
        c.save(); c.translate(x, y); c.rotate(-0.35);
        poly(c, [-9, -4, 9, -4, 9, 4, -9, 4], '#9b6a3c'); oval(c, 9, 0, 2.6, 4, '#e2b678'); oval(c, 9, 0, 1.2, 2, '#b98548'); oval(c, -9, 0, 2, 4, '#9b6a3c');
        c.restore();
      }
    } else if (item === 'hardwood') {
      c.save(); c.rotate(-0.35);
      poly(c, [-11, -7, 9, -7, 9, 7, -11, 7], '#6d2f2a'); poly(c, [-11, -7, 9, -7, 9, -3, -11, -3], '#8f4437');
      oval(c, 9, 0, 4, 7, '#e09a72'); oval(c, 9, 0, 2.4, 4.4, '#b9643f'); oval(c, 9, 0, 1, 1.8, '#e09a72');
      c.restore();
    } else if (item === 'obsidian') {
      poly(c, [-8, 10, -11, -1, -2, -12, 7, -7, 10, 7, 3, 11], '#2b2140'); poly(c, [-11, -1, -2, -12, 0, 2, -8, 10], '#6b57a0'); poly(c, [-2, -12, 7, -7, 0, 2], '#9a86d8');
    } else if (item === 'stone') {
      poly(c, [-11, 7, -9, -4, 0, -9, 9, -4, 11, 6, 0, 10], '#7d8286'); poly(c, [-9, -4, 0, -9, 9, -4, 1, 0], '#c2c4bd'); poly(c, [1, 0, 9, -4, 11, 6, 0, 10], '#5d6570');
    } else if (item === 'fiber') {
      for (const x of [-6, -2, 2, 6]) line(c, [x * 0.5, 11, x, -2, x * 1.6, -11], x % 4 ? '#b9b04c' : '#dccd70', 2.6);
      line(c, [-5, 4, 5, 4], '#8a5a34', 3);
    } else if (item === 'berry') {
      for (const [x, y] of [[-5, 3], [5, 4], [0, -4]]) { oval(c, x, y, 5.4, 5.4, '#c22f5b'); oval(c, x - 1.6, y - 1.8, 1.5, 1.5, '#ffc2d2'); }
      oval(c, 4, -10, 5, 2.6, '#4f9a50', -0.5);
    } else {
      oval(c, 1, 0, 11, 8, '#e4573d', -0.3); oval(c, 2, 0, 7.5, 5, '#ffd9c2', -0.3); line(c, [-3, 2, 5, -2], '#f0a184', 1.6);
      poly(c, [-9, 4, -14, 8, -10, 9], '#c23c2a');
    }
  });
}

export function draw(c: Ctx, s: Sprite, x: number, y: number, unit: number, flip = false) {
  const k = unit / U;
  if (!flip) c.drawImage(s.image, x - s.ax * k, y - s.ay * k, s.w * k, s.h * k);
  else {
    c.save();
    c.translate(x, y);
    c.scale(-1, 1);
    c.drawImage(s.image, -s.ax * k, -s.ay * k, s.w * k, s.h * k);
    c.restore();
  }
}
