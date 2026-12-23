import type { TeilId } from './daten';
import { FARBEN as C, dot, rr, stroke } from './figuren';
import type { Stift } from './figuren';

/** Bauteile, jeweils auf einer Fläche von 2 x 2. */
export const maleZahnrad = (x: Stift, a: number, b: number, r: number, c: string) => {
  x.fillStyle = c;
  for (let k = 0; k < 8; k++) { x.save(); x.translate(a, b); x.rotate((k * Math.PI) / 4); x.fillRect(-r * 0.2, -r * 1.25, r * 0.4, r * 0.5); x.restore(); }
  dot(x, a, b, r, c); dot(x, a, b, r * 0.38, C.dark);
};
export const TEILBILDER: Record<TeilId, (x: Stift) => void> = {
  zahnrad: (x) => { maleZahnrad(x, 1.03, 1.08, 0.62, C.steelS); maleZahnrad(x, 1, 1, 0.62, C.steel); },
  spule: (x) => { x.fillStyle = C.dark; rr(x, 0.3, 0.35, 0.26, 1.3, 0.08); x.fill(); rr(x, 1.44, 0.35, 0.26, 1.3, 0.08); x.fill(); for (let k = 0; k < 5; k++) { x.fillStyle = k % 2 ? '#c9702c' : '#e88a4a'; rr(x, 0.56 + k * 0.176, 0.5, 0.18, 1, 0.05); x.fill(); } },
  motor: (x) => { x.fillStyle = C.steel; x.fillRect(1.4, 0.88, 0.42, 0.24); x.fillStyle = C.redS; rr(x, 0.3, 0.55, 1.12, 1, 0.12); x.fill(); x.fillStyle = C.red; rr(x, 0.3, 0.45, 1.12, 0.9, 0.12); x.fill(); for (let k = 0; k < 4; k++) { x.fillStyle = C.redS; x.fillRect(0.48 + k * 0.22, 0.58, 0.08, 0.62); } x.fillStyle = C.dark; x.fillRect(0.42, 1.55, 0.9, 0.12); },
  krone: (x) => { x.fillStyle = C.steelS; rr(x, 0.66, 0.25, 0.68, 0.45, 0.06); x.fill(); x.fillStyle = C.steel; x.beginPath(); x.moveTo(0.4, 0.7); x.lineTo(1.6, 0.7); x.lineTo(1, 1.8); x.fill(); stroke(x, [[0.55, 0.92], [1.4, 0.8]], 0.09, C.dark); stroke(x, [[0.74, 1.24], [1.28, 1.12]], 0.09, C.dark); for (const [a, b] of [[0.45, 0.76], [1, 0.76], [1.55, 0.76]] as const) dot(x, a, b, 0.11, C.gold); },
  turbine: (x) => { dot(x, 1, 1, 0.78, C.dark); for (let k = 0; k < 7; k++) { x.save(); x.translate(1, 1); x.rotate((k * Math.PI * 2) / 7); x.fillStyle = k % 2 ? C.ivoryS : '#fff8ea'; x.beginPath(); x.moveTo(0, 0); x.quadraticCurveTo(0.34, -0.3, 0.2, -0.7); x.lineTo(-0.06, -0.7); x.closePath(); x.fill(); x.restore(); } dot(x, 1, 1, 0.18, C.red); },
  steuer: (x) => { for (let k = 0; k < 4; k++) { x.fillStyle = C.gold; x.fillRect(0.52 + k * 0.28, 0.25, 0.12, 1.5); x.fillRect(0.25, 0.52 + k * 0.28, 1.5, 0.12); } x.fillStyle = '#2f5a46'; rr(x, 0.4, 0.4, 1.2, 1.2, 0.1); x.fill(); x.fillStyle = C.dark; rr(x, 0.68, 0.68, 0.64, 0.64, 0.06); x.fill(); dot(x, 0.82, 0.82, 0.06, '#8dffb0'); },
  kern: (x) => { x.fillStyle = '#8f2a13'; rr(x, 0.3, 0.85, 1.4, 0.7, 0.12); x.fill(); x.fillStyle = '#ff8a34'; rr(x, 0.3, 0.6, 1.4, 0.7, 0.12); x.fill(); x.fillStyle = '#ffd873'; rr(x, 0.48, 0.7, 1.04, 0.28, 0.1); x.fill(); },
  formfeder: (x) => { for (let k = 0; k < 5; k++) { stroke(x, [[0.45, 0.5 + k * 0.25], [1.55, 0.4 + k * 0.25]], 0.15, C.steelS); if (k < 4) stroke(x, [[1.55, 0.4 + k * 0.25], [0.45, 0.75 + k * 0.25]], 0.13, '#d6d0de'); } stroke(x, [[0.4, 0.28], [1.6, 0.28]], 0.16, C.red); stroke(x, [[0.4, 1.7], [1.6, 1.7]], 0.16, C.red); },
  kernrechner: (x) => { x.fillStyle = C.gold; for (let k = 0; k < 4; k++) { x.fillRect(0.5 + k * 0.29, 0.22, 0.13, 1.56); x.fillRect(0.22, 0.5 + k * 0.29, 1.56, 0.13); } x.fillStyle = C.dark; rr(x, 0.38, 0.38, 1.24, 1.24, 0.12); x.fill(); dot(x, 1, 1, 0.36, C.hot); dot(x, 1, 1, 0.2, '#ffe08a'); },
  lichtsegel: (x) => { for (const [c, w] of [['#d3efa4', 0], ['#a9d66a', 1]] as const) { x.fillStyle = c; x.beginPath(); x.moveTo(1, 0.2); x.quadraticCurveTo(w ? 1.95 : 0.05, 0.75, 1, 1.45); x.fill(); } stroke(x, [[1, 0.2], [1, 1.75]], 0.09, C.gold); stroke(x, [[0.52, 0.85], [1.48, 0.85]], 0.05, C.gold); stroke(x, [[0.74, 1.75], [1.26, 1.75]], 0.16, C.dark); },
  blitzkern: (x) => { x.fillStyle = C.steelS; rr(x, 0.42, 0.22, 1.16, 0.28, 0.08); x.fill(); rr(x, 0.42, 1.5, 1.16, 0.28, 0.08); x.fill(); x.fillStyle = '#2f4a6b'; x.fillRect(0.56, 0.5, 0.88, 1); x.fillStyle = '#b8e2ff'; x.beginPath(); for (const [a, b] of [[1.14, 0.5], [0.7, 1.06], [0.96, 1.06], [0.84, 1.5], [1.3, 0.9], [1.04, 0.9], [1.24, 0.5]]) x.lineTo(a, b); x.fill(); stroke(x, [[0.5, 0.5], [0.5, 1.5]], 0.09, '#cf7440'); stroke(x, [[1.5, 0.5], [1.5, 1.5]], 0.09, '#cf7440'); },
  quantenkern: (x) => { dot(x, 1, 1, 0.4, '#1d7a72'); dot(x, 1, 1, 0.32, '#5ff5e0'); dot(x, 0.92, 0.9, 0.12, '#e6fffb'); x.lineWidth = 0.09; [C.gold, C.steelS, C.dark].forEach((c, k) => { x.strokeStyle = c; x.beginPath(); x.ellipse(1, 1, 0.8, 0.3, (k * Math.PI) / 3, 0, Math.PI * 2); x.stroke(); dot(x, 1 + Math.cos((k * Math.PI) / 3) * 0.8, 1 + Math.sin((k * Math.PI) / 3) * 0.8, 0.1, C.red); }); },
  grosszelle: (x) => { x.fillStyle = C.gold; x.fillRect(0.78, 0.2, 0.44, 0.2); x.fillStyle = C.ivoryS; rr(x, 0.45, 0.36, 1.1, 1.42, 0.16); x.fill(); x.fillStyle = C.red; x.fillRect(0.45, 0.62, 1.1, 0.24); x.fillStyle = C.dark; x.beginPath(); for (const [a, b] of [[1.1, 0.92], [0.7, 1.36], [0.96, 1.36], [0.88, 1.7], [1.3, 1.22], [1.04, 1.22]]) x.lineTo(a, b); x.fill(); },
};
