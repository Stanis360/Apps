import { createRng, type Rng } from './rng';
import { floorDistance, isFloor, isOpen, type CaveMap, type Tile, type TilePos } from './cave';

/** Werte für eine zufällige Höhle. */
export interface CaveGenParams {
  width: number;
  height: number;
  /** Anteil Wand im Anfangsrauschen. */
  fill: number;
  smoothSteps: number;
  /** Anzahl freistehender Kristallsäulen (Wandblöcke 1×1 oder 2×2). */
  pillars: number;
  veins: number;
  /** Schicht 3: Lavaseen und Geysire, höchstens so viele wie Platz haben. */
  lava?: number;
  geysers?: number;
  /** Schicht 4: Magnetfelsen. */
  magnets?: number;
  /** Schicht 5: Brutnester, jedes muss Platz finden. */
  nests?: number;
}

const MAX_TRIES = 20;
const VEIN_GAP = 6;
/** Geysire: Abstand untereinander, zum Start und zum Aufzug (hier wartet man 3 s), zu Adern (hier steht man still). */
const GEYSER_GAP = 7, GEYSER_START = 6, GEYSER_ELEVATOR = 5, GEYSER_VEIN = 4;
/** Magnetfelsen reichen gut 4 Felder weit: am Start, am Aufzug und an Adern darf keiner ziehen. */
const MAGNET_GAP = 10, MAGNET_FREE = 6;
/** Mindestens dieser Anteil der gewünschten Magnetfelsen muss Platz finden. */
const MAGNET_MIN = 0.75;
/** Nester: weit verteilt, Schleim (3 Felder) nie an Start, Aufzug oder Ader. */
const NEST_GAP = 18, NEST_START = 14, NEST_FREE = 6;
const FLOOR_MIN = 0.4, FLOOR_MAX = 0.6;
const ELEVATOR_DIST = 0.4;

/** Liest `?seed=` – nur ganze Zahlen ≥ 0, sonst null. */
export function parseSeed(search: string): number | null {
  const v = new URLSearchParams(search).get('seed');
  if (v === null || !/^\d+$/.test(v)) return null;
  const n = Number(v);
  return Number.isSafeInteger(n) ? n : null;
}

/** Zufällige, faire Höhle; gleicher Seed ergibt dieselbe Höhle. */
export function generateCave(p: CaveGenParams, seed: number): CaveMap {
  for (let i = 0; i < MAX_TRIES; i++) {
    const m = tryCave(p, seed + i);
    if (m && checkCave(m, p) === null) return m;
  }
  return fallbackCave(p);
}

const grid = (w: number, h: number, t: Tile): Tile[][] => Array.from({ length: h }, () => Array<Tile>(w).fill(t));
const blank = (p: CaveGenParams, tiles: Tile[][]): CaveMap =>
  ({ width: p.width, height: p.height, tiles, playerStart: { x: 0, y: 0 }, elevator: { x: 0, y: 0 }, oreVeins: [] });

function tryCave(p: CaveGenParams, seed: number): CaveMap | null {
  const rng = createRng(seed);
  const { width: w, height: h } = p;
  let t = grid(w, h, 'wall');
  for (let y = 1; y < h - 1; y++) for (let x = 1; x < w - 1; x++) t[y][x] = rng() < p.fill ? 'wall' : 'floor';
  for (let s = 0; s < p.smoothSteps; s++) t = smooth(t, w, h);
  const m = blank(p, t);
  keepLargestRegion(m);
  widenNarrow(m);
  placePillars(m, rng, p.pillars);
  placeLava(m, rng, p.lava ?? 0);
  if (!placeStartAndElevator(m, rng)) return null;
  placeVeins(m, rng, p.veins);
  if (p.geysers) placeGeysers(m, rng, p.geysers);
  if (p.magnets) placeMagnets(m, rng, p.magnets);
  if (p.nests) placeNests(m, rng, p.nests);
  return m;
}

/** 4-5-Regel: Wand bei ≥ 5 Wandnachbarn, Boden bei ≤ 3, sonst bleibt es. */
function smooth(t: Tile[][], w: number, h: number): Tile[][] {
  const out = grid(w, h, 'wall');
  for (let y = 1; y < h - 1; y++) for (let x = 1; x < w - 1; x++) {
    let walls = 0;
    for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) if ((dx || dy) && t[y + dy][x + dx] === 'wall') walls++;
    out[y][x] = walls >= 5 ? 'wall' : walls <= 3 ? 'floor' : t[y][x];
  }
  return out;
}

function keepLargestRegion(m: CaveMap) {
  const seen = new Uint8Array(m.width * m.height);
  let best: TilePos | null = null, bestSize = 0;
  for (let y = 0; y < m.height; y++) for (let x = 0; x < m.width; x++) {
    if (!isFloor(m, x, y) || seen[y * m.width + x]) continue;
    const d = floorDistance(m, { x, y });
    let size = 0;
    for (let k = 0; k < d.length; k++) if (d[k] >= 0) { seen[k] = 1; size++; }
    if (size > bestSize) { bestSize = size; best = { x, y }; }
  }
  if (!best) return;
  const d = floorDistance(m, best);
  for (let y = 0; y < m.height; y++) for (let x = 0; x < m.width; x++) if (d[y * m.width + x] < 0) m.tiles[y][x] = 'wall';
}

const inner = (m: CaveMap, x: number, y: number) => x >= 1 && y >= 1 && x < m.width - 1 && y < m.height - 1;

/** Bodenfeld mit Wand auf beiden Seiten (waagrecht oder senkrecht)? */
function pinched(m: CaveMap, x: number, y: number): 'h' | 'v' | null {
  if (!isFloor(m, x, y)) return null;
  if (!isFloor(m, x - 1, y) && !isFloor(m, x + 1, y)) return 'h';
  if (!isFloor(m, x, y - 1) && !isFloor(m, x, y + 1)) return 'v';
  return null;
}

/** Weitet 1-Feld-Durchlässe auf 2 Felder, bis keiner mehr da ist. */
function widenNarrow(m: CaveMap) {
  let changed = true;
  while (changed) {
    changed = false;
    for (let y = 1; y < m.height - 1; y++) for (let x = 1; x < m.width - 1; x++) {
      const k = pinched(m, x, y);
      if (!k) continue;
      const [ax, ay, bx, by] = k === 'h' ? [x + 1, y, x - 1, y] : [x, y + 1, x, y - 1];
      if (inner(m, ax, ay)) m.tiles[ay][ax] = 'floor';
      else if (inner(m, bx, by)) m.tiles[by][bx] = 'floor';
      changed = true;
    }
  }
}

const areaFloor = (m: CaveMap, x0: number, y0: number, x1: number, y1: number) => {
  for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) if (!isFloor(m, x, y)) return false;
  return true;
};

/** Freistehende Wandblöcke mit 2 Feldern Boden rundum, damit keine Engstelle entsteht. */
function placePillars(m: CaveMap, rng: Rng, count: number) {
  let placed = 0;
  for (let tries = 0; placed < count && tries < count * 60; tries++) {
    const s = rng() < 0.5 ? 1 : 2;
    const x = 3 + Math.floor(rng() * (m.width - 6 - s)), y = 3 + Math.floor(rng() * (m.height - 6 - s));
    if (!areaFloor(m, x - 2, y - 2, x + s + 1, y + s + 1)) continue;
    for (let dy = 0; dy < s; dy++) for (let dx = 0; dx < s; dx++) m.tiles[y + dy][x + dx] = 'wall';
    placed++;
  }
}

/**
 * Lavaseen: rundliche Flecken. Rundum werden 2 Felder Boden freigeräumt, also ist Lava nie der einzige Weg
 * und nie eine Engstelle.
 */
function placeLava(m: CaveMap, rng: Rng, count: number) {
  let placed = 0;
  for (let tries = 0; placed < count && tries < count * 60; tries++) {
    const rx = 1.5 + rng() * 2, ry = 1.4 + rng() * 1.4;
    const cx = 7 + rng() * (m.width - 14), cy = 7 + rng() * (m.height - 14);
    const lake: TilePos[] = [], shore: TilePos[] = [];
    let walls = 0, blocked = false;
    for (let y = Math.floor(cy - ry); y <= cy + ry; y++) for (let x = Math.floor(cx - rx); x <= cx + rx; x++) {
      if (((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1) lake.push({ x, y });
    }
    if (lake.length < 5) continue;
    for (const t of lake) for (let y = t.y - 2; y <= t.y + 2; y++) for (let x = t.x - 2; x <= t.x + 2; x++) {
      if (m.tiles[y][x] === 'lava') blocked = true;
      shore.push({ x, y });
    }
    for (const t of lake) if (m.tiles[t.y][t.x] === 'wall') walls++;
    // nur in Hallen und an deren Rand, nicht mitten im Fels
    if (blocked || walls > lake.length * 0.3) continue;
    for (const t of shore) m.tiles[t.y][t.x] = 'floor';
    for (const t of lake) m.tiles[t.y][t.x] = 'lava';
    placed++;
  }
  if (placed) widenNarrow(m);
}

function placeGeysers(m: CaveMap, rng: Rng, count: number) {
  const out: TilePos[] = m.geysers = [];
  const far = (a: TilePos, b: TilePos, d: number) => Math.hypot(a.x - b.x, a.y - b.y) >= d;
  for (let tries = 0; out.length < count && tries < 4000; tries++) {
    const t = { x: 2 + Math.floor(rng() * (m.width - 4)), y: 2 + Math.floor(rng() * (m.height - 4)) };
    if (!areaFloor(m, t.x - 1, t.y - 1, t.x + 1, t.y + 1)) continue;
    if (far(t, m.playerStart, GEYSER_START) && far(t, m.elevator, GEYSER_ELEVATOR) && out.every((o) => far(t, o, GEYSER_GAP)) && m.oreVeins.every((o) => far(t, o, GEYSER_VEIN))) out.push(t);
  }
}

/** Ein Wandfeld mit 2 Feldern Boden rundum, damit keine Engstelle entsteht. */
function placeMagnets(m: CaveMap, rng: Rng, count: number) {
  const out: TilePos[] = m.magnets = [];
  const quiet = [m.playerStart, m.elevator, ...m.oreVeins];
  const far = (a: TilePos, b: TilePos, d: number) => Math.hypot(a.x - b.x, a.y - b.y) >= d;
  for (let tries = 0; out.length < count && tries < 6000; tries++) {
    const t = { x: 3 + Math.floor(rng() * (m.width - 6)), y: 3 + Math.floor(rng() * (m.height - 6)) };
    if (!areaFloor(m, t.x - 2, t.y - 2, t.x + 2, t.y + 2)) continue;
    if (!out.every((o) => far(t, o, MAGNET_GAP)) || !quiet.every((q) => far(t, q, MAGNET_FREE))) continue;
    m.tiles[t.y][t.x] = 'wall';
    out.push(t);
  }
}

/** Brutnester stehen frei auf Boden und versperren keinen Weg. */
function placeNests(m: CaveMap, rng: Rng, count: number) {
  const out: TilePos[] = m.nests = [];
  const far = (a: TilePos, b: TilePos, d: number) => Math.hypot(a.x - b.x, a.y - b.y) >= d;
  for (let tries = 0; out.length < count && tries < 6000; tries++) {
    const t = { x: 3 + Math.floor(rng() * (m.width - 6)), y: 3 + Math.floor(rng() * (m.height - 6)) };
    if (!areaFloor(m, t.x - 2, t.y - 2, t.x + 2, t.y + 2) || !far(t, m.playerStart, NEST_START)) continue;
    if (out.every((o) => far(t, o, NEST_GAP)) && [m.elevator, ...m.oreVeins].every((q) => far(t, q, NEST_FREE))) out.push(t);
  }
}

function placeStartAndElevator(m: CaveMap, rng: Rng): boolean {
  const starts: TilePos[] = [];
  for (let y = 3; y < m.height - 3; y++) for (let x = 3; x < m.width - 3; x++) if (areaFloor(m, x - 2, y - 2, x + 2, y + 2)) starts.push({ x, y });
  if (!starts.length) return false;
  // mehrere Kandidaten probieren, den mit dem weitesten Aufzugsweg nehmen
  let best: { start: TilePos; el: TilePos; d: number } | null = null;
  for (let i = 0; i < 6; i++) {
    const start = starts[Math.floor(rng() * starts.length)];
    const dist = floorDistance(m, start);
    for (let y = 2; y < m.height - 2; y++) for (let x = 2; x < m.width - 2; x++) {
      const d = dist[y * m.width + x];
      if (d > (best?.d ?? -1) && areaFloor(m, x - 1, y - 1, x + 1, y + 1)) best = { start, el: { x, y }, d };
    }
  }
  if (!best) return false;
  m.playerStart = best.start;
  m.elevator = best.el;
  return true;
}

function placeVeins(m: CaveMap, rng: Rng, count: number) {
  const ok = (t: TilePos) =>
    isFloor(m, t.x, t.y) && Math.hypot(t.x - m.playerStart.x, t.y - m.playerStart.y) >= VEIN_GAP &&
    Math.max(Math.abs(t.x - m.elevator.x), Math.abs(t.y - m.elevator.y)) >= 2 &&
    m.oreVeins.every((v) => Math.hypot(t.x - v.x, t.y - v.y) >= VEIN_GAP);
  for (let tries = 0; m.oreVeins.length < count && tries < 4000; tries++) {
    const t = { x: 1 + Math.floor(rng() * (m.width - 2)), y: 1 + Math.floor(rng() * (m.height - 2)) };
    if (ok(t)) m.oreVeins.push(t);
  }
}

/** Ersatz: Halle mit regelmäßigen Wandblöcken, Start links, Aufzug rechts. */
export function fallbackCave(p: CaveGenParams): CaveMap {
  const { width: w, height: h } = p;
  const t = grid(w, h, 'wall');
  for (let y = 1; y < h - 1; y++) for (let x = 1; x < w - 1; x++) {
    const cx = (x - 1) % 8, cy = (y - 1) % 8;
    t[y][x] = cx >= 2 && cy >= 3 && x < w - 4 && y < h - 4 ? 'wall' : 'floor';
  }
  const m = blank(p, t);
  const clear = (cx: number, cy: number, r: number) => {
    for (let y = cy - r; y <= cy + r; y++) for (let x = cx - r; x <= cx + r; x++) if (inner(m, x, y)) m.tiles[y][x] = 'floor';
  };
  m.playerStart = { x: 4, y: Math.floor(h / 2) };
  m.elevator = { x: w - 4, y: Math.floor(h / 2) };
  clear(m.playerStart.x, m.playerStart.y, 2);
  clear(m.elevator.x, m.elevator.y, 1);
  widenNarrow(m);
  placeVeins(m, createRng(1), p.veins);
  return m;
}

/** Name der ersten verletzten Regel, sonst null. */
export function checkCave(m: CaveMap, p: CaveGenParams): string | null {
  const { width: w, height: h } = m;
  for (let x = 0; x < w; x++) if (isFloor(m, x, 0) || isFloor(m, x, h - 1)) return 'rand';
  for (let y = 0; y < h; y++) if (isFloor(m, 0, y) || isFloor(m, w - 1, y)) return 'rand';
  const dist = floorDistance(m, m.playerStart);
  let floor = 0, open = 0;
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    if (isOpen(m, x, y)) open++;
    if (!isFloor(m, x, y)) continue;
    floor++;
    if (dist[y * w + x] < 0) return 'verbunden';
  }
  const s = m.playerStart, e = m.elevator;
  if (!areaFloor(m, s.x - 2, s.y - 2, s.x + 2, s.y + 2)) return 'startplatz';
  if (!areaFloor(m, e.x - 1, e.y - 1, e.x + 1, e.y + 1)) return 'aufzugplatz';
  if (dist[e.y * w + e.x] < ELEVATOR_DIST * Math.max(w, h)) return 'aufzugweg';
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) if (pinched(m, x, y)) return 'gang';
  const ratio = open / (w * h);
  if (ratio < FLOOR_MIN || ratio > FLOOR_MAX) return 'boden';
  if (p.lava && open - floor < p.lava * 4) return 'lava';
  if (p.geysers && (m.geysers?.length ?? 0) < p.geysers) return 'geysire';
  if (p.magnets && (m.magnets?.length ?? 0) < p.magnets * MAGNET_MIN) return 'magnete';
  if (p.nests && (m.nests?.length ?? 0) < p.nests) return 'nester';
  if (m.oreVeins.length !== p.veins) return 'adern';
  for (const [i, v] of m.oreVeins.entries()) {
    if (!isFloor(m, v.x, v.y) || Math.hypot(v.x - s.x, v.y - s.y) < VEIN_GAP) return 'adern';
    if (Math.max(Math.abs(v.x - e.x), Math.abs(v.y - e.y)) < 2) return 'adern';
    if (m.oreVeins.some((o, j) => j !== i && Math.hypot(o.x - v.x, o.y - v.y) < VEIN_GAP)) return 'adern';
  }
  return null;
}
