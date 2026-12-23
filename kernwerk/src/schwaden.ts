import type { Typ } from './daten';
import { TAU, klemme } from './figuren';
import type { Stift } from './figuren';
import type { Gebaeude } from './fabrik';
import { zufall } from './karte';

/** Rauch, Dampf, Staub und Funken. Alles folgt allein aus der Uhr des Gebäudes, es gibt keinen Teilchenspeicher. */

interface Quelle { x: number; y: number; r: number; art: 'rauch' | 'dampf' | 'staub'; hoch: number; n: number }
const q = (art: Quelle['art'], x: number, y: number, r: number, hoch: number, n: number): Quelle => ({ art, x, y, r, hoch, n });
export const QUELLEN: Partial<Record<Typ, Quelle[]>> = {
  schmelze: [q('rauch', 0.5, -0.33, 0.1, 1.3, 6)],
  grossschmelze: [q('rauch', 0.52, -0.3, 0.14, 1.7, 7), q('rauch', 1.48, -0.3, 0.14, 1.7, 7)],
  lavaschmelze: [q('rauch', 0.5, 0.02, 0.12, 0.9, 5)],
  methan: [q('rauch', 1.5, -0.29, 0.12, 1.5, 6)],
  kraft: [q('dampf', 0.55, -0.02, 0.27, 1.7, 7), q('dampf', 1.45, -0.02, 0.27, 1.7, 7)],
  geo: [q('dampf', 1, 0.42, 0.3, 1.7, 8)],
  mine: [q('staub', 0.3, 0.86, 0.1, 0.25, 3), q('staub', 0.76, 0.84, 0.1, 0.25, 3)],
  grossmine: [q('staub', 0.5, 0.75, 0.14, 0.3, 3), q('staub', 1.5, 0.75, 0.14, 0.3, 3), q('staub', 0.5, 1.7, 0.14, 0.3, 3), q('staub', 1.5, 1.7, 0.14, 0.3, 3)],
  bohrer: [q('dampf', 1, 1.05, 0.2, 0.9, 5)],
};
/** Orte, an denen Funken fliegen: Mitte, Weite, Höhe. */
const FUNKEN: Partial<Record<Typ, [number, number, number, number][]>> = {
  schmelze: [[0.5, 0.8, 0.3, 0.35]],
  grossschmelze: [[1, 1.5, 0.75, 0.5], [1, 0.78, 0.7, 0.5]],
  lavaschmelze: [[0.5, 0.06, 0.4, 0.5]],
  bohrer: [[1, 1.0, 0.7, 0.8]],
  magma: [[1, 0.35, 0.6, 0.5]],
  teilewerk: [[1.55, 0.2, 0.25, 0.2]],
};

const TOENE = { rauch: [[196, 186, 190], [104, 92, 104]], dampf: [[255, 255, 255], [186, 196, 214]], staub: [[222, 200, 172], [150, 124, 104]] } as const;
const ballen = new Map<string, HTMLCanvasElement>();
/** Ein Rauchballen aus vielen kleinen Kugeln, oben links hell. */
function ballenbild(art: Quelle['art'], form: number): HTMLCanvasElement {
  const k = art + form;
  let c = ballen.get(k);
  if (c) return c;
  c = document.createElement('canvas');
  c.width = c.height = 96;
  const x = c.getContext('2d')!, rnd = zufall(form * 71 + 9), [hell, dunkel] = TOENE[art];
  for (let n = 0; n < 26; n++) {
    const w = rnd() * TAU, d = Math.sqrt(rnd()) * 24, r = 10 + rnd() * 13, a = 48 + Math.cos(w) * d, b = 48 + Math.sin(w) * d, l = klemme(0.5 - (Math.cos(w) * 0.6 + Math.sin(w) * 0.8) * (d / 24) * 0.55), t = dunkel.map((v, i) => Math.round(v + (hell[i] - v) * l)).join();
    const g = x.createRadialGradient(a - r * 0.2, b - r * 0.25, 0, a, b, r);
    g.addColorStop(0, `rgba(${t},.30)`); g.addColorStop(0.6, `rgba(${t},.16)`); g.addColorStop(1, `rgba(${t},0)`);
    x.fillStyle = g; x.fillRect(a - r, b - r, 2 * r, 2 * r);
  }
  ballen.set(k, c);
  return c;
}

const rest = (n: number) => n - Math.floor(n);

/** wind: seitlicher Zug in Feldern je Umlauf. */
export function maleSchwaden(x: Stift, g: Gebaeude, wind: number, sparsam: boolean) {
  const quellen = QUELLEN[g.typ];
  if (!quellen || !g.arbeitet) return;
  const eigen = rest(Math.sin(g.x * 12.9 + g.y * 78.2) * 43758.5);
  for (const [i, s] of quellen.entries()) {
    const n = sparsam ? Math.ceil(s.n / 2) : s.n, tempo = s.art === 'staub' ? 0.5 : s.art === 'dampf' ? 0.2 : 0.24;
    for (let k = 0; k < n; k++) {
      const lauf = g.uhr * tempo + k / n + eigen + i * 0.31, t = rest(lauf), form = (Math.floor(lauf) + k) & 3;
      const r = s.r * (1 + t * (s.art === 'staub' ? 1.6 : 2.4)) * 1.75, a = g.x + s.x + t * t * wind + Math.sin(lauf * 7 + k) * 0.05 * t, b = g.y + s.y - (1 - (1 - t) ** 1.6) * s.hoch;
      x.globalAlpha = Math.min(1, t * 7) * (1 - t) ** 1.4 * (s.art === 'staub' ? 0.55 : 0.62);
      x.drawImage(ballenbild(s.art, form), a - r, b - r, 2 * r, 2 * r);
    }
  }
  x.globalAlpha = 1;
}

/** Glühende Funken; gedacht für die Mischart „lighter“. */
export function maleFunken(x: Stift, g: Gebaeude) {
  const orte = FUNKEN[g.typ];
  if (!orte || !g.arbeitet) return;
  for (const [i, [u, v, weit, hoch]] of orte.entries()) for (let k = 0; k < 7; k++) {
    const lauf = g.uhr * (0.7 + (k % 3) * 0.17) + k * 0.37 + g.x * 0.61 + i, t = rest(lauf), z = Math.sin(Math.floor(lauf) * 91.7 + k * 17.3 + g.y);
    if (rest(z * 57.3) < 0.45 || t > 0.6) continue;
    const s = t / 0.6, a = g.x + u + z * weit * s, b = g.y + v - hoch * 4 * s * (1 - s) * (0.5 + 0.5 * Math.abs(z)) + s * s * 0.25, dx = z * weit * 0.07, dy = -hoch * 4 * (1 - 2 * s) * 0.05;
    x.strokeStyle = `rgba(255,${Math.round(210 - s * 120)},${Math.round(120 - s * 90)},${1 - s})`; x.lineWidth = 0.028;
    x.beginPath(); x.moveTo(a - dx, b - dy); x.lineTo(a, b); x.stroke();
  }
}
