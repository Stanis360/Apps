import { PLANETEN, PLANET_IDS } from './daten';
import type { PlanetId, Rohstoff } from './daten';
import { BREITE, HOEHE, zufall } from './karte';
import type { Karte, Punkt } from './karte';
import { FARBEN as C, TAU, dot, hex, klemme, mix, rr, stroke } from './figuren';
import { FIGUREN } from './gebaeudebilder';
import type { Stift } from './figuren';

/** Streifen des gesperrten Geländes von außen nach innen: Breite, Farbe, Versatz nach unten. */
const WEGSTREIFEN: Record<PlanetId, [number, string, number][]> = {
  eis: [[2.2, '#d9eaf2', -0.08], [1.8, '#6d9fba', 0], [1.5, '#3c7698', 0.12], [1.05, '#1f4d6d', 0.24], [0.5, '#12344e', 0.32]],
  lava: [[2.35, '#2a1a1f', 0], [1.95, '#8f2413', 0.05], [1.55, '#e2501b', 0.06], [0.95, '#ff8a2a', 0.05], [0.36, '#ffd35e', 0.04]],
  wueste: [[2.35, '#f3cb86', -0.06], [2.1, '#8a5423', 0.02], [1.85, '#a9682b', 0.1], [1.2, '#b9762f', 0.12], [0.5, '#c98a45', 0.14]],
  // Das trockene Bett. Den See darin malt maleWege, weil er schrumpft.
  salz: [[2.45, '#fffafa', 0], [2.2, '#c7a6dc', 0.02]],
};
/** Steine: Schatten und Oberseite. */
const STEIN: Record<PlanetId, [string, string]> = { eis: ['#7398ad', '#e4f0f5'], lava: ['#2b1d23', '#6d5359'], wueste: ['#a06a30', '#c98a5a'], salz: ['#b99aa6', '#fffafa'] };

export interface Boden {
  /** Fertig gemalte Karte, 72 Bildpunkte je Feld. */
  bild: HTMLCanvasElement;
  /** Grobes Leuchten von Lava und heißen Spalten. */
  glut: HTMLCanvasElement;
}

export function maleBoden(k0: Karte): Boden {
  const id = k0.id,
    P = PLANETEN[id],
    W = BREITE,
    H = HOEHE,
    paths = k0.wege;
  const rnd = zufall([17, 31, 57, 73][PLANET_IDS.indexOf(id)] + k0.system - 1);
  const G = 72,
    L = id === 'lava';
  const bild = document.createElement('canvas');
  bild.width = W * G;
  bild.height = H * G;
  const x = bild.getContext('2d')!;
  x.scale(G, G);
  x.fillStyle = P.boden;
  x.fillRect(0, 0, W, H);
  if (L) {
    const S = 1.25,
      nx = Math.ceil(W / S) + 2,
      g: [number, number][][] = [];
    for (let j = 0; j <= H / S + 2; j++) {
      g.push([]);
      for (let i = 0; i <= nx; i++) g[j].push([(i - 0.5 + (j % 2) * 0.5 + (rnd() - 0.5) * 0.62) * S, (j - 0.5 + (rnd() - 0.5) * 0.62) * S]);
    }
    for (let j = 0; j < g.length - 1; j++)
      for (let i = 0; i < nx; i++) {
        const q = [g[j][i], g[j][i + 1], g[j + 1][i + 1], g[j + 1][i]],
          c = q.reduce<[number, number]>((a, b) => [a[0] + b[0] / 4, a[1] + b[1] / 4], [0, 0]),
          v = rnd();
        for (const [o, k] of [
          [0.05, '#33242a'],
          [0, `hsl(${344 + v * 14} ${14 + v * 4}% ${27 + v * 7}%)`],
        ] as [number, string][]) {
          x.fillStyle = k;
          x.beginPath();
          q.forEach(([a, b]) => x.lineTo(mix(a, c[0], 0.05), mix(b, c[1], 0.05) + o));
          x.closePath();
          x.fill();
        }
      }
  } else if (id === 'wueste') {
    // Dünenkämme: helle Sonnenseite, dunkler Schatten.
    for (let k = 0; k < 40; k++) {
      const y = k * 0.75 - 0.6, licht: Punkt[] = [], schatten: Punkt[] = [];
      for (let a = -1; a <= W + 1; a += 0.5) {
        const b = y + Math.sin(a * 0.42 + k * 1.7) * 0.26 + Math.sin(a * 0.15 + k * 0.6) * 0.4;
        licht.push([a, b]);
        schatten.push([a, b + 0.16]);
      }
      x.globalAlpha = 0.3;
      stroke(x, schatten, 0.2, '#b67c3a');
      x.globalAlpha = 0.45;
      stroke(x, licht, 0.09, '#f3cb86');
    }
    x.globalAlpha = 1;
  } else if (id === 'salz') {
    // Vieleckige Salzkruste mit hellen Rändern.
    const r = 0.86;
    for (let j = 0; j < H / (r * 1.5) + 2; j++)
      for (let i = 0; i < W / (r * 1.732) + 2; i++) {
        const a = (i + (j % 2) / 2) * r * 1.732 + (rnd() - 0.5) * 0.12, b = j * r * 1.5 + (rnd() - 0.5) * 0.12;
        hex(x, a, b, r * 1.03, '#fbf3f2', TAU / 12);
        hex(x, a, b, r * 0.94, `hsl(${345 + rnd() * 18} ${16 + rnd() * 12}% ${83 + rnd() * 6}%)`, TAU / 12);
      }
  } else {
    for (let k = 0; k < 240; k++) {
      x.fillStyle = rnd() < 0.6 ? '#c9dee8' : '#8fb2c6';
      x.globalAlpha = 0.14;
      x.beginPath();
      x.ellipse(rnd() * W, rnd() * H, 1 + rnd() * 3.4, 0.4 + rnd() * 1.2, -0.25, 0, TAU);
      x.fill();
    }
    x.globalAlpha = 0.5;
    for (let k = 0; k < 330; k++) {
      const a = rnd() * W,
        b = rnd() * H,
        l = 0.4 + rnd() * 1.3;
      x.strokeStyle = '#dcebf2';
      x.lineWidth = 0.035;
      x.lineCap = 'round';
      x.beginPath();
      x.moveTo(a, b);
      x.quadraticCurveTo(a + l / 2, b - 0.18, a + l, b - 0.05);
      x.stroke();
    }
    x.globalAlpha = 1;
  }
  const erze: [number, number, Rohstoff][] = [];
  for (let a = 0; a < W; a++)
    for (let c = 0; c < H; c++) {
      const e = k0.erz(a, c);
      if (e) erze.push([a, c, e]);
    }
  // Steine und Schneehügel
  for (let k = 0; k < 150; k++) {
    const a = rnd() * W,
      b = rnd() * H,
      i = a | 0,
      j = b | 0,
      r = 0.12 + rnd() * 0.24;
    if (k0.erz(i, j) || k0.abstand(i, j) < 1.3) continue;
    x.fillStyle = STEIN[id][0];
    x.beginPath();
    x.ellipse(a + 0.05, b + 0.07, r * 1.15, r * 0.8, 0, 0, TAU);
    x.fill();
    x.fillStyle = STEIN[id][1];
    x.beginPath();
    x.ellipse(a, b, r, r * 0.72, 0, 0, TAU);
    x.fill();
  }
  for (const p of paths)
    for (const [w, c, d] of WEGSTREIFEN[id])
      stroke(
        x,
        p.map(([a, b]): Punkt => [a, b + d]),
        w,
        c,
      );
  if (L)
    for (const p of paths)
      for (const [a, b] of p)
        if (rnd() < 0.6) {
          x.fillStyle = '#4a2320';
          x.beginPath();
          x.ellipse(a + (rnd() - 0.5) * 0.9, b + (rnd() - 0.5) * 0.7, 0.14 + rnd() * 0.16, 0.1 + rnd() * 0.1, rnd() * 3, 0, TAU);
          x.fill();
        }
  for (const [a, b, k] of erze) {
    const c = P.farben[k];
    x.fillStyle = c[2];
    x.globalAlpha = 0.3;
    rr(x, a - 0.04, b - 0.04, 1.08, 1.08, 0.3);
    x.fill();
    x.globalAlpha = 1;
    if (id === 'wueste' && k === 'eigen') {
      // Fels zum Bauen, kein Erz: große flache Platten.
      x.fillStyle = c[2]; rr(x, a + 0.01, b + 0.05, 0.98, 0.95, 0.16); x.fill();
      x.fillStyle = c[0]; rr(x, a + 0.01, b - 0.02, 0.98, 0.92, 0.16); x.fill();
      stroke(x, [[a + 0.15 + rnd() * 0.3, b + 0.2], [a + 0.5, b + 0.3 + rnd() * 0.3], [a + 0.6 + rnd() * 0.3, b + 0.75]], 0.05, c[1]);
      continue;
    }
    if (L && k === 'eigen') {
      for (let n = 0; n < 2; n++) {
        const p: Punkt[] = [
          [a + rnd() * 0.3, b + rnd()],
          [a + 0.35 + rnd() * 0.3, b + rnd()],
          [a + 0.75 + rnd() * 0.25, b + rnd()],
        ];
        stroke(x, p, 0.22, c[2]);
        stroke(x, p, 0.12, c[0]);
        stroke(x, p, 0.05, c[1]);
      }
      continue;
    }
    for (let n = 0; n < 4; n++) {
      const q = a + 0.27 + (n % 2) * 0.46 + (rnd() - 0.5) * 0.16,
        s = b + 0.28 + (n >> 1) * 0.46 + (rnd() - 0.5) * 0.16,
        r = 0.13 + rnd() * 0.1,
        w = rnd() * 2;
      if (L && k === 'roh') {
        hex(x, q, s + 0.06, 0.24, c[2]);
        hex(x, q, s, 0.23, n % 3 ? c[0] : c[1]);
        continue;
      }
      hex(x, q + 0.02, s + 0.05, r * 1.1, c[2], w);
      hex(x, q, s, r, c[0], w);
      x.fillStyle = c[1];
      x.beginPath();
      for (const [m, z] of [
        [0, 1],
        [1, 1],
        [2, 1],
        [1.5, 0.1],
      ])
        x.lineTo(q + Math.cos((m * TAU) / 6 + w + 3) * r * z, s + Math.sin((m * TAU) / 6 + w + 3) * r * z);
      x.fill();
    }
  }
  const glut = document.createElement('canvas');
  glut.width = W * 12;
  glut.height = H * 12;
  const y = glut.getContext('2d')!;
  y.scale(12, 12);
  if (L) {
    y.filter = 'blur(9px)';
    for (const p of paths) stroke(y, p, 2.4, '#ff5a1a');
    for (const [a, b, k] of erze) if (k === 'eigen') dot(y, a + 0.5, b + 0.5, 0.7, '#ff5a1a');
  }
  return { bild, glut };
}

/** Lavaflüsse erstarren, Gletscherspalten tauen auf, Salzseen trocknen aus. breite ist die halbe gesperrte Breite. */
export function maleWege(x: Stift, k: Karte, breite: number) {
  if (k.id === 'salz') {
    for (const w of k.wege) for (const [b, c] of [[2, '#fffafa'], [1.86, '#e58aa4'], [1.45, '#d2708f'], [0.8, '#b85680']] as const) stroke(x, w, breite * b, c);
    return;
  }
  if (Math.abs(breite - 1.15) < 0.005) return;
  const s = breite / 1.15;
  for (const w of k.wege) {
    if (k.id === 'lava') {
      stroke(x, w, 2.3, '#4a383d');
      stroke(x, w, 2.0, '#3d2b31');
      if (s > 0.02) {
        stroke(x, w, 1.95 * s, '#8f2413');
        stroke(x, w, 1.5 * s, '#e2501b');
        stroke(x, w, 0.95 * s, '#ff8a2a');
        stroke(x, w, 0.36 * s, '#ffd35e');
      }
    } else {
      stroke(x, w, breite * 2, '#7fb6cf');
      stroke(x, w, breite * 1.8, '#3b86ab');
      stroke(x, w, breite * 1.1, '#2a6c91');
    }
  }
}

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

/** Planet mit Anschnitt für Auswahl und Sternenkarte, 840 x 840. */
export function malePlanet(c: HTMLCanvasElement, id: PlanetId, kapsel = true) {
  const x = c.getContext('2d')!,
    L = id === 'lava',
    r = 340,
    m = 420,
    rnd = zufall([17, 91, 53, 71][PLANET_IDS.indexOf(id)]);
  let g = x.createRadialGradient(m, m, r * 0.9, m, m, r * 1.2);
  g.addColorStop(0, `${PLANETEN[id].schein}88`);
  g.addColorStop(1, '#0000');
  x.fillStyle = g;
  x.fillRect(0, 0, 840, 840);
  x.save();
  x.beginPath();
  x.arc(m, m, r, 0, TAU);
  x.clip();
  x.fillStyle = { eis: '#b7d2df', lava: '#513a41', wueste: '#d99a4e', salz: '#eadfdf' }[id];
  x.fillRect(0, 0, 840, 840);
  const curve = (a: number, b: number): Punkt => {
    const q = Math.asin(klemme(b / r, -1, 1));
    return [m + a * Math.cos(q * 0.8), m + b];
  };
  if (L) {
    for (let k = 0; k < 420; k++) {
      const [a, b] = curve((rnd() - 0.5) * 760, (rnd() - 0.5) * 700),
        v = rnd();
      hex(x, a, b, 20 + rnd() * 26, `hsl(${344 + v * 14} 15% ${22 + v * 13}%)`, rnd() * 3);
    }
    for (let k = 0; k < 8; k++) {
      let a = (rnd() - 0.5) * 560,
        b = (rnd() - 0.5) * 560,
        p: Punkt[] = [],
        w = rnd() * TAU;
      for (let i = 0; i < 13; i++) {
        p.push(curve(a, b));
        w += (rnd() - 0.5) * 1.3;
        a += Math.cos(w) * 36;
        b += Math.sin(w) * 30;
      }
      const f = k < 3 ? 1.7 : 0.8;
      stroke(x, p, 30 * f, '#2a1a1f');
      stroke(x, p, 21 * f, '#a92d14');
      stroke(x, p, 14 * f, '#ff6a1f');
      stroke(x, p, 5 * f, '#ffd35e');
    }
  } else if (id === 'wueste') {
    for (let k = 0; k < 26; k++) {
      const y = 60 + k * 29, p: Punkt[] = [];
      for (let a = 60; a < 800; a += 40) p.push([a, y + Math.sin(a / 70 + k * 1.3) * 13]);
      stroke(x, p, 12, k % 2 ? '#c27f3a' : '#edb86c');
    }
    for (let k = 0; k < 26; k++) {
      const a = 90 + rnd() * 660, b = 90 + rnd() * 660, z = 14 + rnd() * 26;
      hex(x, a + 6, b + 8, z, '#8f5a3488', rnd());
      hex(x, a, b, z, '#a4623a', rnd());
    }
  } else if (id === 'salz') {
    for (let k = 0; k < 260; k++) hex(x, 80 + rnd() * 680, 80 + rnd() * 680, 26 + rnd() * 22, `hsl(${345 + rnd() * 14} ${18 + rnd() * 18}% ${80 + rnd() * 13}%)`);
    for (let k = 0; k < 9; k++) {
      const a = 130 + rnd() * 580, b = 130 + rnd() * 580, z = 26 + rnd() * 62;
      for (const [q, f] of [[1.18, '#fff'], [1, '#e58aa4'], [0.68, '#c65f86']] as const) {
        x.fillStyle = f;
        x.beginPath();
        x.ellipse(a, b, z * q, z * q * 0.55, -0.15, 0, TAU);
        x.fill();
      }
    }
  } else {
    for (let k = 0; k < 150; k++) {
      const [a, b] = curve((rnd() - 0.5) * 760, (rnd() - 0.5) * 700);
      x.globalAlpha = 0.4;
      x.fillStyle = rnd() < 0.6 ? '#e6f2f7' : '#86afc5';
      x.beginPath();
      x.ellipse(a, b, 30 + rnd() * 90, 8 + rnd() * 22, -0.2, 0, TAU);
      x.fill();
    }
    x.globalAlpha = 1;
    for (let k = 0; k < 9; k++) {
      let a = (rnd() - 0.5) * 600,
        b = (rnd() - 0.5) * 560,
        p: Punkt[] = [],
        w = rnd() * TAU;
      for (let i = 0; i < 11; i++) {
        p.push(curve(a, b));
        w += (rnd() - 0.5) * 0.9;
        a += Math.cos(w) * 38;
        b += Math.sin(w) * 30;
      }
      const f = k < 4 ? 1 : 0.45;
      stroke(x, p, 20 * f, '#e9f5fa');
      stroke(x, p, 13 * f, '#4c88a9');
      stroke(x, p, 6 * f, '#1f4d6d');
    }
    x.fillStyle = '#eff8fb';
    x.beginPath();
    x.ellipse(m, m - r + 30, 230, 66, 0, 0, TAU);
    x.fill();
  }
  g = x.createRadialGradient(m + (L ? -130 : 130), m - 120, 60, m, m, r * 1.12);
  g.addColorStop(0, '#fff3');
  g.addColorStop(0.35, '#0000');
  g.addColorStop(1, '#120a22e8');
  x.fillStyle = g;
  x.fillRect(0, 0, 840, 840);
  x.restore();
  const Q: [number, number] = [0.1, 1.42],
    Ls = PLANETEN[id].schichten;
  x.fillStyle = '#1b1524';
  Ls.forEach(([, c, q], k) => {
    const R = q * r * (k ? 1 : 0.985);
    x.fillStyle = c;
    if (k === 3) {
      const h = x.createRadialGradient(m, m, 0, m, m, R);
      h.addColorStop(0, '#fffbe6');
      h.addColorStop(0.6, '#ffe08a');
      h.addColorStop(1, c);
      x.fillStyle = h;
    }
    x.beginPath();
    x.moveTo(m, m);
    x.arc(m, m, R, ...Q);
    x.closePath();
    x.fill();
    if (k === 2) {
      const h = x.createRadialGradient(m, m, 60, m, m, R);
      h.addColorStop(0, '#ff9a4acc');
      h.addColorStop(1, '#ff6a2a00');
      x.fillStyle = h;
      x.fill();
    }
  });
  stroke(
    x,
    [
      [m + Math.cos(Q[0]) * r, m + Math.sin(Q[0]) * r],
      [m, m],
      [m + Math.cos(Q[1]) * r, m + Math.sin(Q[1]) * r],
    ],
    5,
    '#1b152499',
  );
  // Landekapsel als Größenvergleich
  if (!kapsel) return;
  x.save();
  x.translate(m - 40, m - r * 0.98 - 52);
  x.scale(40, 40);
  FIGUREN.kapsel.male(x, 0, 0, id);
  x.restore();
}
