import { PLANETEN, PLANET_IDS } from './daten';
import type { PlanetId, Rohstoff } from './daten';
import { fbm, grate, weich, wuerfel } from './rauschen';

/**
 * Das Baugebiet läuft einmal um den Planeten: x von 0 bis 300 und wieder von vorn, y von Norden nach Süden.
 * Der alte Grundriss von 44 x 28 Feldern liegt unverändert am Ursprung, deshalb passen alte Spielstände weiter.
 */
export const BREITE = 300;
export const NORD = -20;
export const SUED = 48;
export const HOEHE = SUED - NORD;
/** Größe des Startgebiets rund um die Landekapsel. */
export const START_BREITE = 44;
export const START_HOEHE = 28;
/** Der Äquator und die Mitte des Startgebiets. */
export const MITTE_Y = (NORD + SUED) / 2;
export const MITTE_X = START_BREITE / 2;
/** Radius des Planeten in Feldern. */
export const RADIUS = BREITE / (Math.PI * 2);
export type Punkt = [number, number];
/** Halbe Breite der Spalten, Flüsse und Seen, bevor sich der Planet verändert. */
export const UFER = 1.15;

export interface Karte {
  id: PlanetId;
  system: number;
  /** Gletscherspalten oder Lavaflüsse als Linienzüge. */
  wege: Punkt[][];
  kapsel: Punkt;
  erz(x: number, y: number): Rohstoff | undefined;
  /** Vor der Verkleinerung der Felder lag hier dieser Rohstoff. Minen aus alten Spielständen fördern ihn weiter. */
  fruehesErz(x: number, y: number): Rohstoff | undefined;
  /** Mitte jedes Vorkommens. */
  vorkommen: { art: Rohstoff; x: number; y: number }[];
  /** Ergiebiges Vorkommen weit weg vom Start: Minen fördern hier doppelt so viel. */
  reich(x: number, y: number): boolean;
  /** Abstand der Feldmitte zur nächsten Spalte, zum nächsten Lavafluss oder See. */
  abstand(x: number, y: number): number;
  /** Dasselbe für jeden Punkt, auch zwischen den Feldern. */
  abstandBei(x: number, y: number): number;
  berg(x: number, y: number): boolean;
  /** Höhe des unberührten Geländes in Feldern. */
  hoeheBei(x: number, y: number): number;
  /** Wracks früherer Expeditionen, je 2 x 2 Felder. */
  wracks: Punkt[];
}

/** Zufall mit festem Startwert, damit jede Karte immer gleich aussieht. */
export function zufall(start: number): () => number {
  let s = start;
  return () => (s = (s * 16807) % 2147483647) / 2147483647;
}

/** Bringt x auf 0 bis 300: Wer nach Osten geht, kommt von Westen wieder. */
export const um = (x: number): number => ((x % BREITE) + BREITE) % BREITE;
/** Kürzester Weg von b nach a rund um den Planeten, mit Vorzeichen. */
export const dX = (a: number, b: number): number => um(a - b + BREITE / 2) - BREITE / 2;
export const weite = (ax: number, ay: number, bx: number, by: number): number => Math.hypot(dX(ax, bx), ay - by);
export const feld = (x: number, y: number): number => um(x) + (y - NORD) * BREITE;
export const drin = (_x: number, y: number): boolean => y >= NORD && y < SUED;

/** Alle Planeten nutzen denselben Grundriss, gedreht oder gespiegelt. Im nächsten Sonnensystem liegt er wieder anders. */
export function dreheFeld(id: PlanetId, x: number, y: number, groesse = 1, system = 1): Punkt {
  const lage = (PLANET_IDS.indexOf(id) + system - 1) % 4;
  return [lage === 1 || lage === 2 ? START_BREITE - groesse - x : x, lage === 1 || lage === 3 ? START_HOEHE - groesse - y : y];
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

/** Richtung vom Planetenmittelpunkt zu einem Punkt der Karte, Länge 1. */
export function richtungZu(x: number, y: number): [number, number, number] {
  const a = (x - MITTE_X) / RADIUS, b = (y - MITTE_Y) / RADIUS, c = Math.cos(b);
  return [Math.sin(a) * c, Math.cos(a) * c, Math.sin(b)];
}

/** Berge je Planet: Gletschergrate, Vulkane, Tafelberge oder sanfte Salzdome. */
function bergform(id: PlanetId, s: number): (cx: number, cy: number, cz: number) => number {
  const lage = (cx: number, cy: number, cz: number, f: number, v: number) => fbm(cx * f + s + v, cy * f + s, cz * f - s + v);
  if (id === 'eis') return (a, b, c) => Math.max(0, lage(a, b, c, 5, 0) - 0.5) * 27 * (0.35 + grate(a * 13 + s, b * 13, c * 13) * 1.3);
  if (id === 'lava') return (a, b, c) => {
    const n = lage(a, b, c, 5.4, 0), kegel = Math.max(0, n - 0.515) * 31;
    // Oben offen: Aus hohen Kegeln werden Krater.
    return (kegel > 4.4 ? 4.4 - (kegel - 4.4) * 1.5 : kegel) * (0.75 + grate(a * 20, b * 20 + s, c * 20) * 0.5);
  };
  if (id === 'wueste') return (a, b, c) => {
    const n = Math.max(0, lage(a, b, c, 5.6, 0) - 0.51) * 25, stufe = 1.5, k = Math.floor(n / stufe), r = n / stufe - k;
    return (k + weich(0.05, 0.42, r)) * stufe * (0.94 + lage(a, b, c, 30, 7) * 0.12);
  };
  // Weiche, bewachsene Kuppen
  if (id === 'pilz') return (a, b, c) => { const n = Math.max(0, lage(a, b, c, 6.4, 0) - 0.5) * 24; return Math.min(n, 1.6 + n * 0.35) * (0.8 + fbm(a * 14, b * 14, c * 14 + s) * 0.45); };
  // Schräge Platten, wie zerbrochenes Glas
  if (id === 'kristall') return (a, b, c) => {
    const n = Math.max(0, lage(a, b, c, 5.2, 0) - 0.51) * 26, k = 17, u = a * k + b * 6 + s, v = c * k - b * 9, i = Math.floor(u), j = Math.floor(v);
    return n * (0.45 + wuerfel(i, j, 11) * 0.75 + (u - i) * (wuerfel(i, j, 12) - 0.5) * 0.8 + (v - j) * (wuerfel(i, j, 13) - 0.5) * 0.8);
  };
  // Scharfe, vom Wind geschliffene Grate
  if (id === 'sturm') return (a, b, c) => Math.max(0, lage(a, b, c, 4.8, 0) - 0.5) * 24 * (0.3 + grate(a * 9 + b * 5 + s, b * 22, c * 22) ** 1.4 * 1.7);
  // Terrassen versunkener Städte
  if (id === 'ruinen') return (a, b, c) => {
    const n = Math.max(0, lage(a, b, c, 5.4, 0) - 0.505) * 24, k = 26, i = Math.floor(a * k), j = Math.floor(c * k), block = wuerfel(i, j, Math.floor(b * k));
    return Math.floor(n / 0.9 + weich(0.7, 1, n / 0.9 % 1)) * 0.9 * (0.75 + (block > 0.55 ? block * 0.6 : 0.1));
  };
  return (a, b, c) => Math.max(0, lage(a, b, c, 5.2, 0) - 0.51) * 19 * (0.7 + fbm(a * 16, b * 16, c * 16 + s) * 0.6);
}

const RASTER = 2, RB = BREITE * RASTER, RH = HOEHE * RASTER + 1;
/** Abstand jedes halben Felds zum Rand der Seen, innen negativ. */
function seeAbstand(see: (x: number, y: number) => boolean): Float32Array {
  const innen = new Uint8Array(RB * RH);
  for (let j = 0; j < RH; j++) for (let i = 0; i < RB; i++) innen[i + j * RB] = see(i / RASTER, j / RASTER + NORD) ? 1 : 0;
  const zu = (ziel: 0 | 1) => {
    const d = new Float32Array(RB * RH).fill(1e6);
    for (let n = 0; n < d.length; n++) if (innen[n] === ziel) d[n] = 0;
    // Zwei Durchläufe hin und zurück, doppelt, damit auch die Naht bei x = 0 stimmt.
    for (let mal = 0; mal < 2; mal++) for (const r of [1, -1]) for (let jj = 0; jj < RH; jj++) for (let ii = 0; ii < RB; ii++) {
      const i = r > 0 ? ii : RB - 1 - ii, j = r > 0 ? jj : RH - 1 - jj, n = i + j * RB, v = (i - r + RB) % RB, w = (i + r + RB) % RB, h = j - r;
      let e = Math.min(d[n], d[v + j * RB] + 1);
      if (h >= 0 && h < RH) e = Math.min(e, d[i + h * RB] + 1, d[v + h * RB] + 1.4142, d[w + h * RB] + 1.4142);
      d[n] = e;
    }
    return d;
  };
  const a = zu(1), b = zu(0);
  return a.map((n, i) => (n > 0 ? n - 0.5 : 0.5 - b[i]) / RASTER);
}

const fertig = new Map<string, Karte>();
export function ladeKarte(id: PlanetId, system = 1): Karte {
  const name = `${id}${system}`;
  let k = fertig.get(name);
  if (!k) fertig.set(name, (k = baueKarte(id, system)));
  return k;
}

function baueKarte(id: PlanetId, system: number): Karte {
  const nr = PLANET_IDS.indexOf(id), rnd = zufall([11, 29, 47, 83, 131, 173, 211, 257][nr] + (system - 1) * 101), s = nr * 17.3 + system * 5.1;
  const wege = WEGE.map((w) => {
    const punkte: Punkt[] = [];
    for (let i = 0; i < w.length - 1; i++)
      for (let k = 0; k < 6; k++)
        punkte.push([w[i][0] + ((w[i + 1][0] - w[i][0]) * k) / 6 + (rnd() - 0.5) * 0.5, w[i][1] + ((w[i + 1][1] - w[i][1]) * k) / 6 + (rnd() - 0.5) * 0.5]);
    punkte.push(w[w.length - 1]);
    return punkte.map(([x, y]) => dreheFeld(id, x, y, 0, system));
  });

  const erze = new Map<number, Rohstoff>(), reich = new Set<number>(), vorkommen: Karte['vorkommen'] = [];
  /** Der ganze Platz eines Vorkommens, auch wo kein Erz mehr liegt: Berge, Seen und Wracks bleiben damit, wo sie immer waren. */
  const platzVon = new Map<number, Rohstoff>();
  /** b und h: der Platz, eb und eh: wie viel davon Erz ist. */
  const lager = (art: Rohstoff, x: number, y: number, b: number, h: number, eb = b, eh = h, ecken = false) => {
    const fuelle = (ziel: Map<number, Rohstoff>, b: number, h: number) => {
      for (let i = 0; i < b; i++) for (let j = 0; j < h; j++) if (ecken || !((i === 0 || i === b - 1) && (j === 0 || j === h - 1))) ziel.set(feld(...dreheFeld(id, x + i, y + j, 1, system)), art);
    };
    fuelle(platzVon, b, h); fuelle(erze, eb, eh);
    const [u, v] = dreheFeld(id, x + Math.floor(eb / 2), y + Math.floor(eh / 2), 1, system);
    vorkommen.push({ art, x: u + 0.5, y: v + 0.5 });
  };
  lager('erz', 3, 4, 6, 5, 5, 4);
  lager('roh', 3, 11, 6, 5, 5, 4);
  lager('erz', 12, 17, 6, 5, 5, 4);
  lager('roh', 32, 20, 5, 5, 5, 4);
  // Hinter dem Sternentor sind die Vorkommen knapper.
  if (system === 1) lager('erz', 26, 22, 4, 4, 3, 3);
  const bauplatz = PLANETEN[id].eigenIst === 'bauplatz';
  if (bauplatz) for (const [x, y] of [[25, 15], [29, 13], [14, 23], [19, 5]]) lager('eigen', x, y, 2, 2, 2, 2, true);
  else lager('eigen', 27, 13, 6, 5, 5, 4);

  /** Wie weit ein Punkt außerhalb des Startgebiets liegt. */
  const ausserhalb = (x: number, y: number) => { const u = dX(x, MITTE_X); return Math.max(Math.abs(u) - START_BREITE / 2, -y, y - START_HOEHE, 0); };

  // ---------- Seen ----------
  /** Jeder Fluss des Startgebiets mündet außerhalb in einen See. */
  const muendungen = wege.flatMap((w) => [w[0], w[w.length - 1]]).map(([x, y]): Punkt => [x < 0 ? x - 3.8 : x > START_BREITE ? x + 3.8 : x, y < 0 ? y - 3.8 : y > START_HOEHE ? y + 3.8 : y]);
  const see = seeAbstand((x, y) => {
    // Zum Startgebiet hin werden die Seen schmaler, sonst endeten sie an einer geraden Kante.
    const aus = ausserhalb(x, y);
    if (aus < 0.6) return false;
    const [a, b, c] = richtungZu(x, y), n = fbm(a * 5.6 + s * 2, b * 5.6 - s, c * 5.6 + s, 4);
    for (const [u, v] of muendungen) if (weite(x, y, u, v) + Math.max(0, 2.6 - aus) * 1.5 < 3.2 + n * 3) return true;
    return aus > 4 && n < 0.385 - Math.max(0, 10 - aus) * 0.016;
  });
  const seeBei = (x: number, y: number) => {
    const u = um(x) * RASTER, v = Math.min(RH - 1.001, Math.max(0, (y - NORD) * RASTER)), i = Math.floor(u), j = Math.floor(v), p = u - i, q = v - j, o = (i + 1) % RB;
    const d = (see[i + j * RB] * (1 - p) + see[o + j * RB] * p) * (1 - q) + (see[i + (j + 1) * RB] * (1 - p) + see[o + (j + 1) * RB] * p) * q;
    // Innen zählt nur die Tiefe zum Ufer, damit auch große Seen ganz verschwinden können.
    return d > 0 ? UFER + d : UFER * (1 - Math.min(1, -d / 4));
  };
  const abstandBei = (x: number, y: number) => {
    let d = seeBei(x, y);
    const u = dX(x, MITTE_X) + MITTE_X;
    if (ausserhalb(x, y) < 9) for (const w of wege) for (let i = 0; i < w.length - 1; i++) d = Math.min(d, zurStrecke(u, y, w[i], w[i + 1]));
    return d;
  };
  const abstaende = new Float32Array(BREITE * HOEHE);
  for (let y = NORD; y < SUED; y++) for (let x = 0; x < BREITE; x++) abstaende[feld(x, y)] = abstandBei(x + 0.5, y + 0.5);

  // ---------- Berge ----------
  const form = bergform(id, s);
  /** Feste Plätze für Vorkommen und Wracks bleiben eben. */
  const eben: [number, number, number][] = [];
  const roh = (x: number, y: number) => {
    const offen = weich(0, 7, ausserhalb(x, y));
    if (!offen) return 0;
    const [a, b, c] = richtungZu(x, y), pol = weich(0, 9, Math.max(NORD - y, y - SUED));
    return Math.min(7, form(a, b, c) * offen + pol * (1.2 + grate(a * 9 + s, b * 9, c * 9) * 3.2)) * weich(2.6, 5, abstandBei(x, y) + Math.max(0, NORD - y, y - SUED) * 1.3);
  };
  const hoeheBei = (x: number, y: number) => {
    let h = roh(x, y);
    if (h > 0) for (const [u, v, r] of eben) if (Math.abs(y - v) < r + 3) h *= weich(r, r + 3, weite(x, y, u, v));
    return h;
  };

  // ---------- Vorkommen in der Ferne ----------
  const frei = (x: number, y: number, b: number, h: number) => {
    for (let i = -1; i <= b; i++) for (let j = -1; j <= h; j++) {
      const k = feld(x + i, y + j);
      if (!drin(x, y + j) || platzVon.has(k) || abstaende[k] < 3 || ausserhalb(x + i, y + j) < 1) return false;
    }
    return true;
  };
  let anzahl = 0;
  for (let v = 0; v < 3000 && anzahl < 64; v++) {
    const x = Math.floor(wuerfel(v, 1, nr + system * 9) * BREITE), y = NORD + 2 + Math.floor(wuerfel(v, 5, nr + system * 9) * (HOEHE - 9));
    const art = (['erz', 'roh', 'eigen', 'erz', 'roh'] as const)[anzahl % 5], platz = art === 'eigen' && bauplatz;
    const fern = ausserhalb(x, y) > 45, b = platz ? 2 : (fern ? 6 : 4) + Math.floor(wuerfel(v, 8, 3) * 3), h = platz ? 2 : (fern ? 5 : 4) + Math.floor(wuerfel(v, 9, 4) * 2);
    if (!frei(x, y, b, h) || roh(x + b / 2, y + h / 2) > 2.5) continue;
    anzahl++;
    eben.push([um(x + b / 2), y + h / 2, Math.hypot(b, h) / 2 + 0.5]);
    // Jedes vierte Vorkommen bleibt leer, die übrigen füllen ihren Platz nur in der Mitte.
    const leer = anzahl % 4 === 0;
    if (!leer) vorkommen.push({ art, x: um(x + b / 2), y: y + h / 2 });
    for (let i = 0; i < b; i++) for (let j = 0; j < h; j++) {
      const rand = Math.hypot((i + 0.5 - b / 2) / (b / 2), (j + 0.5 - h / 2) / (h / 2)), grenze = 0.92 + wuerfel(x + i, y + j, 5) * 0.25;
      if (!platz && rand > grenze) continue;
      platzVon.set(feld(x + i, y + j), art);
      if (fern && !platz) reich.add(feld(x + i, y + j));
      if (!leer && (platz || rand <= grenze * 0.88)) erze.set(feld(x + i, y + j), art);
    }
  }
  const wracks: Punkt[] = [];
  const zahl = id === 'ruinen' ? 20 : 10, abstandWracks = id === 'ruinen' ? 15 : 22;
  for (let v = 0; v < 3000 && wracks.length < zahl; v++) {
    const x = Math.floor(wuerfel(v, 21, nr + system * 9) * BREITE), y = NORD + 3 + Math.floor(wuerfel(v, 25, nr + system * 9) * (HOEHE - 8));
    if (ausserhalb(x, y) < 6 || !frei(x, y, 2, 2) || roh(x + 1, y + 1) > 3 || wracks.some(([a, b]) => weite(a, b, x, y) < abstandWracks)) continue;
    wracks.push([x, y]);
    eben.push([x + 1, y + 1, 1.8]);
  }

  const berge = new Uint8Array(BREITE * HOEHE);
  for (let y = NORD; y < SUED; y++) for (let x = 0; x < BREITE; x++) if (!platzVon.has(feld(x, y)) && hoeheBei(x + 0.5, y + 0.5) > 0.35) berge[feld(x, y)] = 1;

  return {
    id, system, wege, wracks, vorkommen, kapsel: dreheFeld(id, 23, 19, 2, system), abstandBei, hoeheBei,
    erz: (x, y) => (drin(x, y) ? erze.get(feld(x, y)) : undefined),
    fruehesErz: (x, y) => (drin(x, y) ? platzVon.get(feld(x, y)) : undefined),
    reich: (x, y) => reich.has(feld(x, y)),
    abstand: (x, y) => (drin(x, y) ? abstaende[feld(x, y)] : 9),
    berg: (x, y) => !drin(x, y) || berge[feld(x, y)] === 1,
  };
}
