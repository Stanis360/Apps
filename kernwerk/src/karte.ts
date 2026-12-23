import { PLANETEN, PLANET_IDS } from './daten';
import type { PlanetId, Rohstoff } from './daten';

export const BREITE = 44;
export const HOEHE = 28;
/** So viele Felder Landschaft sieht man rund um die Karte. Gebaut werden kann dort nicht. */
export const RAND_X = 14, RAND_Y = 9;
export type Punkt = [number, number];

export interface Karte {
  id: PlanetId;
  system: number;
  /** Gletscherspalten oder Lavaflüsse als Linienzüge. */
  wege: Punkt[][];
  /** Dieselben Linien weich gerundet, nur zum Zeichnen. Gebaut wird weiter nach den eckigen, damit alte Fabriken gültig bleiben. */
  lauf: Punkt[][];
  kapsel: Punkt;
  erz(x: number, y: number): Rohstoff | undefined;
  /** Abstand der Feldmitte zur nächsten Spalte oder zum nächsten Lavafluss. */
  abstand(x: number, y: number): number;
}

/** Zufall mit festem Startwert, damit jede Karte immer gleich aussieht. */
export function zufall(start: number): () => number {
  let s = start;
  return () => (s = (s * 16807) % 2147483647) / 2147483647;
}

export const feld = (x: number, y: number): number => x + y * BREITE;
export const drin = (x: number, y: number): boolean => x >= 0 && y >= 0 && x < BREITE && y < HOEHE;

/** Alle Planeten nutzen denselben Grundriss, gedreht oder gespiegelt. Im nächsten Sonnensystem liegt er wieder anders. */
export function dreheFeld(id: PlanetId, x: number, y: number, groesse = 1, system = 1): Punkt {
  const lage = (PLANET_IDS.indexOf(id) + system - 1) % 4;
  return [lage === 1 || lage === 2 ? BREITE - groesse - x : x, lage === 1 || lage === 3 ? HOEHE - groesse - y : y];
}

const WEGE: Punkt[][] = [
  [[-1, 18], [4, 18.6], [8, 22.5], [10, 29]],
  [[36.5, -1], [36, 5], [38.5, 11], [38, 18], [44.5, 22]],
];

function zurStrecke(px: number, py: number, [ax, ay]: Punkt, [bx, by]: Punkt): number {
  const dx = bx - ax, dy = by - ay;
  const t = Math.min(1, Math.max(0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy || 1)));
  return Math.hypot(px - ax - t * dx, py - ay - t * dy);
}

/** Zieht Knicke rund und lässt das Flussbett dafür sanft schlängeln. */
function runde(w: Punkt[]): Punkt[] {
  const n = w.length, an = (i: number): Punkt => {
    // Über die Enden hinaus gerade weiter, sonst zöge das Glätten den Fluss vom Kartenrand weg.
    if (i < 0) return [2 * w[0][0] - w[Math.min(-i, n - 1)][0], 2 * w[0][1] - w[Math.min(-i, n - 1)][1]];
    if (i >= n) { const m = Math.max(0, 2 * (n - 1) - i); return [2 * w[n - 1][0] - w[m][0], 2 * w[n - 1][1] - w[m][1]]; }
    return w[i];
  };
  const aus: Punkt[] = [], fein = 5;
  for (let k = 0; k <= (n - 1) * fein; k++) {
    const t = k / fein;
    let g = 0, x = 0, y = 0;
    for (let i = Math.floor(t) - 4; i <= Math.ceil(t) + 4; i++) { const q = Math.exp(-(((i - t) / 1.15) ** 2)), [a, b] = an(i); g += q; x += a * q; y += b * q; }
    aus.push([x / g, y / g]);
  }
  // Über den Kartenrand hinaus fließt er in sanften Bögen weiter.
  const weiter = ([ax, ay]: Punkt, [bx, by]: Punkt): Punkt[] => {
    const l = Math.hypot(ax - bx, ay - by) || 1, dx = (ax - bx) / l, dy = (ay - by) / l;
    return Array.from({ length: 40 }, (_, i) => { const s = (i + 1) * 0.5, q = Math.sin(s * 0.42) * s * 0.13; return [ax + dx * s - dy * q, ay + dy * s + dx * q] as Punkt; });
  };
  return [...weiter(aus[0], aus[fein]).reverse(), ...aus, ...weiter(aus[aus.length - 1], aus[aus.length - 1 - fein])];
}

export function ladeKarte(id: PlanetId, system = 1): Karte {
  const rnd = zufall([11, 29, 47, 83][PLANET_IDS.indexOf(id)] + (system - 1) * 101);
  const wege = WEGE.map((w) => {
    const punkte: Punkt[] = [];
    for (let i = 0; i < w.length - 1; i++)
      for (let k = 0; k < 6; k++)
        punkte.push([w[i][0] + ((w[i + 1][0] - w[i][0]) * k) / 6 + (rnd() - 0.5) * 0.5, w[i][1] + ((w[i + 1][1] - w[i][1]) * k) / 6 + (rnd() - 0.5) * 0.5]);
    punkte.push(w[w.length - 1]);
    return punkte.map(([x, y]) => dreheFeld(id, x, y, 0, system));
  });

  const erze = new Map<number, Rohstoff>();
  const lager = (art: Rohstoff, x: number, y: number, b: number, h: number, ecken = false) => {
    for (let i = 0; i < b; i++)
      for (let j = 0; j < h; j++)
        if (ecken || !((i === 0 || i === b - 1) && (j === 0 || j === h - 1))) erze.set(feld(...dreheFeld(id, x + i, y + j, 1, system)), art);
  };
  lager('erz', 3, 4, 6, 5);
  lager('roh', 3, 11, 6, 5);
  lager('erz', 12, 17, 6, 5);
  lager('roh', 32, 20, 5, 5);
  // Hinter dem Sternentor sind die Vorkommen knapper.
  if (system === 1) lager('erz', 26, 22, 4, 4);
  if (PLANETEN[id].eigenIst === 'bauplatz') for (const [x, y] of [[25, 15], [29, 13], [14, 23], [19, 5]]) lager('eigen', x, y, 2, 2, true);
  else lager('eigen', 27, 13, 6, 5);

  const abstaende = new Float32Array(BREITE * HOEHE);
  for (let y = 0; y < HOEHE; y++)
    for (let x = 0; x < BREITE; x++) {
      let d = Infinity;
      for (const w of wege) for (let i = 0; i < w.length - 1; i++) d = Math.min(d, zurStrecke(x + 0.5, y + 0.5, w[i], w[i + 1]));
      abstaende[feld(x, y)] = d;
    }
  return {
    id, system, wege, lauf: wege.map(runde), kapsel: dreheFeld(id, 23, 19, 2, system),
    erz: (x, y) => (drin(x, y) ? erze.get(feld(x, y)) : undefined),
    abstand: (x, y) => abstaende[feld(x, y)],
  };
}
