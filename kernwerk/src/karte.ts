import type { PlanetId, Rohstoff } from './daten';

export const BREITE = 44;
export const HOEHE = 28;
export type Punkt = [number, number];

export interface Karte {
  id: PlanetId;
  /** Gletscherspalten oder Lavaflüsse als Linienzüge. */
  wege: Punkt[][];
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

/** Der Lavaplanet nutzt denselben Grundriss, um 180 Grad gedreht. */
export const dreheFeld = (id: PlanetId, x: number, y: number, groesse = 1): Punkt =>
  id === 'lava' ? [BREITE - groesse - x, HOEHE - groesse - y] : [x, y];

const WEGE: Punkt[][] = [
  [[-1, 18], [4, 18.6], [8, 22.5], [10, 29]],
  [[36.5, -1], [36, 5], [38.5, 11], [38, 18], [44.5, 22]],
];

function zurStrecke(px: number, py: number, [ax, ay]: Punkt, [bx, by]: Punkt): number {
  const dx = bx - ax, dy = by - ay;
  const t = Math.min(1, Math.max(0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy || 1)));
  return Math.hypot(px - ax - t * dx, py - ay - t * dy);
}

export function ladeKarte(id: PlanetId): Karte {
  const rnd = zufall(id === 'eis' ? 11 : 29);
  const wege = WEGE.map((w) => {
    const punkte: Punkt[] = [];
    for (let i = 0; i < w.length - 1; i++)
      for (let k = 0; k < 6; k++)
        punkte.push([w[i][0] + ((w[i + 1][0] - w[i][0]) * k) / 6 + (rnd() - 0.5) * 0.5, w[i][1] + ((w[i + 1][1] - w[i][1]) * k) / 6 + (rnd() - 0.5) * 0.5]);
    punkte.push(w[w.length - 1]);
    return id === 'lava' ? punkte.map(([x, y]): Punkt => [BREITE - x, HOEHE - y]) : punkte;
  });

  const erze = new Map<number, Rohstoff>();
  const lager = (art: Rohstoff, x: number, y: number, b: number, h: number, ecken = false) => {
    for (let i = 0; i < b; i++)
      for (let j = 0; j < h; j++)
        if (ecken || !((i === 0 || i === b - 1) && (j === 0 || j === h - 1))) erze.set(feld(...dreheFeld(id, x + i, y + j)), art);
  };
  lager('erz', 3, 4, 6, 5);
  lager('roh', 3, 11, 6, 5);
  lager('erz', 12, 17, 6, 5);
  lager('roh', 32, 20, 5, 5);
  lager('erz', 26, 22, 4, 4);
  if (id === 'lava') for (const [x, y] of [[25, 15], [29, 13], [14, 23], [19, 5]]) lager('eigen', x, y, 2, 2, true);
  else lager('eigen', 27, 13, 6, 5);

  const abstaende = new Float32Array(BREITE * HOEHE);
  for (let y = 0; y < HOEHE; y++)
    for (let x = 0; x < BREITE; x++) {
      let d = Infinity;
      for (const w of wege) for (let i = 0; i < w.length - 1; i++) d = Math.min(d, zurStrecke(x + 0.5, y + 0.5, w[i], w[i + 1]));
      abstaende[feld(x, y)] = d;
    }
  return {
    id, wege, kapsel: dreheFeld(id, 23, 19, 2),
    erz: (x, y) => (drin(x, y) ? erze.get(feld(x, y)) : undefined),
    abstand: (x, y) => abstaende[feld(x, y)],
  };
}
