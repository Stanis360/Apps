import type { WeatherKind } from '../logic/weather';

type C = CanvasRenderingContext2D;
type View = { x0: number; y0: number; x1: number; y1: number };
const wrap = (v: number, m: number) => ((v % m) + m) % m;

/** Weiche Wolke als fertiges Bild, einmal je Farbe gezeichnet. */
const puffs = new Map<string, HTMLCanvasElement>();
function puff(color: string): HTMLCanvasElement {
  let p = puffs.get(color);
  if (!p) {
    p = document.createElement('canvas');
    p.width = 256; p.height = 160;
    const c = p.getContext('2d')!;
    for (const [x, y, r] of [[70, 92, 62], [122, 70, 66], [178, 90, 64], [120, 104, 56], [210, 98, 42], [44, 100, 40]]) {
      const g = c.createRadialGradient(x, y, 0, x, y, r);
      g.addColorStop(0, `rgba(${color},.5)`); g.addColorStop(0.5, `rgba(${color},.24)`); g.addColorStop(1, `rgba(${color},0)`);
      c.fillStyle = g; c.fillRect(0, 0, 256, 160);
    }
    puffs.set(color, p);
  }
  return p;
}

/** Ein Teppich aus treibenden Wolken in Weltkoordinaten. */
function drift(c: C, color: string, alpha: number, t: number, speed: number, cell: number, size: number, view: View, X: (x: number) => number, Y: (y: number) => number, u: number) {
  const img = puff(color), shift = t * speed, row0 = Math.floor(view.y0 / cell) - 1, row1 = Math.ceil(view.y1 / cell) + 1;
  c.globalAlpha = alpha;
  for (let r = row0; r <= row1; r++) {
    const col0 = Math.floor((view.x0 - shift) / cell) - 2, col1 = Math.ceil((view.x1 - shift) / cell) + 1;
    for (let q = col0; q <= col1; q++) {
      const h = Math.abs(Math.sin(q * 127.1 + r * 311.7) * 43758.5) % 1, h2 = (h * 57.3) % 1, w = size * (0.7 + h * 0.7) * u;
      c.drawImage(img, X((q + h) * cell + shift + Math.sin(t * 0.13 + h * 9) * 0.6), Y((r + h2) * cell), w, w * 0.62);
    }
  }
  c.globalAlpha = 1;
}

/** Weiches zeichnet kleiner und zieht es dann auf, das spart viel Zeit. */
const small = document.createElement('canvas'), SCALE = 0.2;
function soft(c: C, X: (x: number) => number, Y: (y: number) => number, u: number, paint: (q: C, X: (x: number) => number, Y: (y: number) => number, u: number) => void) {
  const w = Math.ceil(c.canvas.width * SCALE), h = Math.ceil(c.canvas.height * SCALE);
  if (small.width !== w || small.height !== h) { small.width = w; small.height = h; }
  const q = small.getContext('2d')!;
  q.clearRect(0, 0, w, h);
  paint(q, (x) => X(x) * SCALE, (y) => Y(y) * SCALE, u * SCALE);
  c.drawImage(small, 0, 0, w / SCALE, h / SCALE);
}

/** Bei schönem Wetter ziehen Wolkenschatten über die Insel. */
export function cloudShadows(c: C, t: number, view: View, X: (x: number) => number, Y: (y: number) => number, u: number, strength: number) {
  soft(c, X, Y, u, (q, x, y, k) => drift(q, '12,36,66', 0.34 * strength, t, 0.55, 17, 15, view, x, y, k));
}

/** Sonnenstrahlen fallen schräg durchs Blätterdach. lean ist die Richtung der Sonne, von -1 bis 1. */
export function sunRays(c: C, t: number, view: View, X: (x: number) => number, Y: (y: number) => number, u: number, strength: number, lean: number) {
  c.globalCompositeOperation = 'lighter';
  soft(c, X, Y, u, (q, x, y, k) => {
    const cell = 5.5, len = 8.5, slant = -lean * 3.2 - 1.2;
    for (let i = Math.floor(view.x0 / cell) - 2; i <= view.x1 / cell + 2; i++) for (let j = Math.floor(view.y0 / 9) - 1; j <= view.y1 / 9 + 1; j++) {
      const h = Math.abs(Math.sin(i * 91.3 + j * 47.9) * 43758.5) % 1, on = Math.max(0, Math.sin(t * (0.16 + h * 0.12) + h * 40)) * strength;
      if (on < 0.03 || h < 0.25) continue;
      const wide = (0.5 + h * 1.1) * k, x0 = x((i + h) * cell), y0 = y((j + ((h * 7.7) % 1)) * 9), x1 = x0 + slant * k, y1 = y0 + len * k;
      const g = q.createLinearGradient(x0, y0, x1, y1);
      g.addColorStop(0, 'rgba(255,240,170,0)'); g.addColorStop(0.35, `rgba(255,240,170,${on * 0.2})`); g.addColorStop(1, 'rgba(255,240,170,0)');
      q.fillStyle = g;
      // Zwei Breiten übereinander geben weiche Ränder.
      for (const w of [wide, wide * 0.5]) { q.beginPath(); q.moveTo(x0 - w * 0.5, y0); q.lineTo(x0 + w * 0.5, y0); q.lineTo(x1 + w, y1); q.lineTo(x1 - w, y1); q.fill(); }
    }
  });
  c.globalCompositeOperation = 'source-over';
}

/** Blätter und Blüten segeln vorbei. colors wechseln je Landschaft. */
export function driftingLeaves(c: C, t: number, view: View, X: (x: number) => number, Y: (y: number) => number, u: number, colors: string[], n: number, alpha: number) {
  for (let i = 0; i < n; i++) {
    const h = Math.abs(Math.sin(i * 57.7) * 43758.5) % 1, h2 = (h * 91.7) % 1;
    const x = wrap(h * 44 + t * (0.7 + h2 * 0.6) - view.x0, 44) + view.x0 - 2, y = wrap(h2 * 30 + t * (0.35 + h * 0.35) + Math.sin(t * 1.1 + i) * 0.5 - view.y0, 30) + view.y0 - 2;
    if (x > view.x1 + 1 || y > view.y1 + 1) continue;
    const turn = t * (1.4 + h) + i, flat = Math.abs(Math.sin(turn * 1.3)), px = X(x), py = Y(y);
    c.globalAlpha = alpha * 0.25; c.fillStyle = '#10242c'; c.beginPath(); c.ellipse(px + u * 0.12, py + u * 0.75, u * 0.09, u * 0.04, 0, 0, 7); c.fill();
    c.globalAlpha = alpha; c.fillStyle = colors[i % colors.length]; c.beginPath(); c.ellipse(px, py, u * 0.115, u * (0.025 + flat * 0.05), turn, 0, 7); c.fill();
  }
  c.globalAlpha = 1;
}

/** Ringe, wo Tropfen auf Boden und Wasser fallen. Liegt unter den Figuren. */
export function rainRings(c: C, t: number, view: View, X: (x: number) => number, Y: (y: number) => number, u: number, power: number) {
  c.lineWidth = Math.max(1, u * 0.025);
  for (let i = 0; i < 90 * power; i++) {
    const life = (t * 1.9 + i * 0.37) % 1, n = Math.floor(t * 1.9 + i * 0.37), a = Math.abs(Math.sin(i * 91.7 + n * 47.3) * 9631.7) % 1, b = Math.abs(Math.sin(i * 33.1 + n * 83.9) * 7411.3) % 1;
    // In ganzen Feldern verankert, damit die Ringe beim Laufen liegen bleiben.
    const x = wrap(a * 60 - view.x0, 60) + view.x0, y = wrap(b * 40 - view.y0, 40) + view.y0;
    if (x > view.x1 || y > view.y1) continue;
    c.strokeStyle = `rgba(214,238,248,${(1 - life) * 0.5})`;
    c.beginPath(); c.ellipse(X(x), Y(y), u * (0.05 + life * 0.2), u * (0.03 + life * 0.12), 0, 0, 7); c.stroke();
  }
}

/** Regen, Nebel und Asche über allem. strength von 0 bis 1. */
export function drawSky(c: C, kind: WeatherKind, strength: number, night: boolean, t: number, W: number, H: number, ox: number, oy: number, view: View, X: (x: number) => number, Y: (y: number) => number, u: number) {
  if (kind === 'clear' || strength <= 0) return;
  if (kind === 'fog' || kind === 'ash') {
    const color = kind === 'fog' ? (night ? '150,172,204' : '226,236,238') : '92,66,70';
    c.fillStyle = `rgba(${color},${(kind === 'fog' ? 0.14 : 0.2) * strength})`;
    c.fillRect(0, 0, W, H);
    soft(c, X, Y, u, (q, x, y, k) => {
      drift(q, color, (kind === 'fog' ? 0.62 : 0.7) * strength, t, 0.5, 6.5, 13, view, x, y, k);
      drift(q, color, 0.4 * strength, t + 90, 1.1, 9, 15, view, x, y, k);
      // Rund um den Spieler lichtet er sich, damit man sieht, wer beißt.
      const cx = q.canvas.width / 2, cy = q.canvas.height / 2, r = k * 6.5, g = q.createRadialGradient(cx, cy, 0, cx, cy, r);
      g.addColorStop(0, 'rgba(0,0,0,.72)'); g.addColorStop(0.45, 'rgba(0,0,0,.55)'); g.addColorStop(1, 'rgba(0,0,0,0)');
      q.globalCompositeOperation = 'destination-out'; q.fillStyle = g; q.fillRect(cx - r, cy - r, r * 2, r * 2); q.globalCompositeOperation = 'source-over';
    });
    return;
  }
  const storm = kind === 'storm', slant = storm ? 0.36 : 0.16, n = storm ? 360 : 260;
  c.fillStyle = `rgba(34,58,84,${(storm ? 0.26 : 0.18) * strength})`;
  c.fillRect(0, 0, W, H);
  c.lineCap = 'butt';
  for (const [layer, alpha, len, speed, wide] of [[0, 0.2, 0.55, 15, 0.02], [1, 0.34, 0.95, 24, 0.032]] as const) {
    c.strokeStyle = `rgba(206,230,246,${alpha * strength})`; c.lineWidth = Math.max(1, u * wide);
    c.beginPath();
    for (let i = layer; i < n; i += 2) {
      const v = t * u * speed * (0.85 + (i % 7) * 0.05), y = wrap(i * 211.3 + v + oy * (0.7 + layer * 0.3), H + u * 2) - u, x = wrap(i * 397.7 - v * slant + ox * (0.7 + layer * 0.3), W + u * 2) - u, l = u * len;
      c.moveTo(x, y); c.lineTo(x - l * slant, y + l);
    }
    c.stroke();
  }
}

/** Gezackter Blitz vom Himmel bis zum Ziel. seed bestimmt die Form. */
export function drawBolt(c: C, x: number, y: number, u: number, life: number, seed: number) {
  const rnd = (i: number) => (Math.abs(Math.sin(seed * 12.9 + i * 78.2) * 43758.5) % 1) - 0.5, pts: [number, number][] = [];
  for (let i = 0; i <= 12; i++) pts.push([x + (i ? rnd(i) * u * 1.3 + (i / 12) * u * 1.6 : 0), y - (i / 12) * u * 13]);
  c.save();
  c.globalCompositeOperation = 'lighter';
  c.lineJoin = 'round'; c.lineCap = 'round';
  const g = c.createRadialGradient(x, y, 0, x, y, u * 3.4);
  g.addColorStop(0, `rgba(190,214,255,${0.75 * life})`); g.addColorStop(1, 'rgba(120,160,255,0)');
  c.fillStyle = g; c.fillRect(x - u * 3.4, y - u * 3.4, u * 6.8, u * 6.8);
  for (const [w, col] of [[0.5, '110,150,255'], [0.2, '190,214,255'], [0.08, '255,255,255']] as const) {
    c.strokeStyle = `rgba(${col},${life * (w > 0.3 ? 0.35 : 0.95)})`; c.lineWidth = u * w;
    c.beginPath(); pts.forEach(([a, b]) => c.lineTo(a, b)); c.stroke();
    for (const k of [4, 7]) { c.lineWidth = u * w * 0.5; c.beginPath(); c.moveTo(...pts[k]); c.lineTo(pts[k][0] + rnd(k + 30) * u * 3, pts[k][1] + u * 1.5); c.lineTo(pts[k][0] + rnd(k + 30) * u * 4.4, pts[k][1] + u * 2.6); c.stroke(); }
  }
  c.restore();
}
