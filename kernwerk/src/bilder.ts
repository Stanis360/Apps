import { PLANETEN, PLANET_IDS } from './daten';
import type { PlanetId } from './daten';
import { zufall } from './karte';
import type { Punkt } from './karte';
import { FARBEN as C, TAU, dot, hex, klemme, mix, rr, stroke } from './figuren';
import type { Stift } from './figuren';

/** Reihenfolge der zwölf Schächte rund um den Planeten, als Uhrzeiten. */
const UHRZEITEN = [0, 6, 3, 9, 1, 7, 4, 10, 2, 8, 5, 11];
/** Querschnitt des Planeten. tiefen: je Schacht 0 bis 1, 1 ist der Kern. */
export function maleKern(x: Stift, id: PlanetId, cx: number, cy: number, r: number, tiefen: number[], time: number, gross = false) {
  const rnd = zufall([5, 9, 13, 21][PLANET_IDS.indexOf(id)]);
  const Ls = PLANETEN[id].schichten,
    kr = Ls[3][2] * r,
    pul = 1 + 0.03 * Math.sin(time * 2);
  let g = x.createRadialGradient(cx, cy, r * 0.95, cx, cy, r * 1.25);
  g.addColorStop(0, `${PLANETEN[id].schein}66`);
  g.addColorStop(1, '#0000');
  x.fillStyle = g;
  x.fillRect(cx - r * 1.4, cy - r * 1.4, r * 2.8, r * 2.8);
  Ls.slice(0, 3).forEach(([, c, q], k) => {
    dot(x, cx, cy, q * r, '#00000040');
    dot(x, cx, cy, q * r - r * 0.012, c);
    if (k === 2) return;
    for (let i = 0; i < 34; i++) {
      const a = rnd() * TAU,
        d = mix(Ls[k + 1][2], q, 0.2 + rnd() * 0.6) * r;
      x.save();
      x.translate(cx + Math.cos(a) * d, cy + Math.sin(a) * d);
      x.rotate(a + TAU / 4);
      x.fillStyle = i % 2 ? '#ffffff1f' : '#0000001f';
      x.beginPath();
      x.ellipse(0, 0, r * (0.03 + rnd() * 0.06), r * 0.013, 0, 0, TAU);
      x.fill();
      x.restore();
    }
  });
  g = x.createRadialGradient(cx, cy, kr * 0.5, cx, cy, r * 0.68);
  g.addColorStop(0, '#ffb04aee');
  g.addColorStop(0.5, '#ff6a2a55');
  g.addColorStop(1, '#ff6a2a00');
  x.fillStyle = g;
  dot(x, cx, cy, r * 0.68, g);
  g = x.createRadialGradient(cx, cy, 0, cx, cy, kr * pul);
  g.addColorStop(0, '#fffbe6');
  g.addColorStop(0.6, '#ffe08a');
  g.addColorStop(1, Ls[3][1]);
  dot(x, cx, cy, kr * pul, g);
  for (const [i, d] of tiefen.entries()) {
    if (d <= 0) continue;
    const a = (UHRZEITEN[i % 12] * TAU) / 12 - TAU / 4;
    x.save();
    x.translate(cx, cy);
    x.rotate(a);
    const e = mix(r, kr * 0.8, d),
      w = r * 0.034;
    x.fillStyle = '#241720';
    x.fillRect(e, -w, r - e, w * 2);
    x.fillStyle = d >= 1 ? '#ff8a34' : '#8d8596';
    x.fillRect(e, -w * 0.55, r - e, w * 1.1);
    if (d >= 1) {
      for (let k = 0; k < 4; k++) {
        const q = (time * 0.35 + k / 4) % 1;
        x.fillStyle = '#fff3c4';
        x.fillRect(mix(kr, r * 0.98, q), -w * 0.55, r * 0.05, w * 1.1);
      }
    } else {
      x.fillStyle = C.gold;
      for (let k = e; k < r - r * 0.02; k += r * 0.055) x.fillRect(k, -w * 0.55, r * 0.012, w * 1.1);
      x.fillStyle = C.red;
      x.beginPath();
      x.moveTo(e + r * 0.03, -w * 1.3);
      x.lineTo(e - r * 0.035, 0);
      x.lineTo(e + r * 0.03, w * 1.3);
      x.fill();
    }
    x.fillStyle = C.dark;
    x.fillRect(r * 0.99, -r * 0.075, r * 0.03, r * 0.15);
    x.fillStyle = C.ivory;
    x.fillRect(r * 1.02, -r * 0.065, r * 0.055, r * 0.05);
    x.fillRect(r * 1.02, r * 0.02, r * 0.04, r * 0.045);
    x.fillStyle = C.red;
    x.beginPath();
    x.moveTo(r * 1.02, -w);
    x.lineTo(r * 1.13, -w * 0.3);
    x.lineTo(r * 1.13, w * 0.3);
    x.lineTo(r * 1.02, w);
    x.fill();
    x.restore();
  }
  if (gross) {
    x.font = `500 ${klemme(r * 0.06, 13, 19)}px Rubik,sans-serif`;
    x.textAlign = 'center';
    x.textBaseline = 'middle';
    Ls.forEach(([t, , q], k) => {
      const m = k === 3 ? 0 : ((q + Ls[k + 1][2]) / 2) * r,
        a = ((k % 2 ? 45 : 15) * TAU) / 360,
        X = cx + Math.cos(a) * m,
        Y = cy + Math.sin(a) * m,
        w = x.measureText(t).width + 14;
      x.fillStyle = '#1b1524d9';
      rr(x, X - w / 2, Y - 13, w, 26, 8);
      x.fill();
      x.fillStyle = '#fff';
      x.fillText(t, X, Y + 1);
    });
  }
}
