// Erzeugt die Karte aus einer Zahl. Gleiche Zahl, gleiche Karte.
import { MAP, PARCEL, CORE, OFF } from './data.js';

export const WATER = 0, GRASS = 1, SAND = 2, ROCK = 3;
export const idx = (x, y) => y * MAP + x;
export const inMap = (x, y) => x >= 0 && y >= 0 && x < MAP && y < MAP;
export const parcelOf = (x, y) => ((y / PARCEL) | 0) * (MAP / PARCEL) + ((x / PARCEL) | 0);

export function rng(seed) {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function noise2(seed) {
  const r = rng(seed);
  const P = new Float32Array(65536);
  for (let i = 0; i < 65536; i++) P[i] = r();
  const at = (x, y) => P[((y & 255) << 8) | (x & 255)];
  const s = (t) => t * t * (3 - 2 * t);
  const one = (x, y) => {
    const xi = Math.floor(x), yi = Math.floor(y), fx = s(x - xi), fy = s(y - yi);
    const a = at(xi, yi), b = at(xi + 1, yi), c = at(xi, yi + 1), d = at(xi + 1, yi + 1);
    return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
  };
  return (x, y) => one(x, y) * 0.6 + one(x * 2.1 + 40, y * 2.1 + 17) * 0.28 + one(x * 4.3 + 9, y * 4.3 + 71) * 0.12;
}

// Das Herz der Karte, 96 mal 96 Felder. Muss Feld für Feld gleich bleiben, damit alte Städte darauf passen.
// gen 1: Karten vor der Vergrößerung, gen 2: weniger Erzfelder rund um den Start
function makeCore(seed, gen) {
  const MAP = CORE, idx = (x, y) => y * CORE + x, inMap = (x, y) => x >= 0 && y >= 0 && x < CORE && y < CORE;
  const r = rng(seed * 7919 + 13);
  const nW = noise2(seed + 1), nM = noise2(seed + 2), nF = noise2(seed + 3);
  const N = MAP * MAP;
  const ground = new Uint8Array(N), ore = new Uint8Array(N), tree = new Uint8Array(N), rockH = new Float32Array(N);
  const ph = r() * 6.28, C = MAP / 2;
  // Der Fjord schlängelt sich westlich der Startfläche von Nord nach Süd und öffnet sich zum Meer.
  const fjordX = (y) => C - 11 + Math.sin(y * 0.075 + ph) * 7 - Math.sin(C * 0.075 + ph) * 7 + Math.sin(y * 0.19 + ph * 2) * 2;
  const start = { x: C + 1, y: C };
  const coastE = MAP - 6;
  for (let y = 0; y < MAP; y++) for (let x = 0; x < MAP; x++) {
    const i = idx(x, y), w = nW(x * 0.09, y * 0.09);
    const half = 3.6 + (w - 0.5) * 4 + Math.max(0, (y - 70) * 0.28);
    const dF = Math.abs(x - fjordX(y)) - half;
    const sea = Math.min(MAP - 7 + (w - 0.5) * 9 - y, coastE + 9 + (w - 0.5) * 10 - x);
    const dS = Math.hypot(x - start.x, y - start.y);
    const lake = dS > 17 ? 0.29 - nW(x * 0.075 + 90, y * 0.075 + 31) : -1;
    if (dF < 0 || sea < 0 || lake > 0) { ground[i] = WATER; continue; }
    const shore = Math.min(dF, sea);
    ground[i] = shore < 1 + w * 1.2 && w > 0.42 ? SAND : GRASS;
    const m = nM(x * 0.07, y * 0.07) + (C - y) * 0.0022;
    if (m > 0.62 && dS > 15 && shore > 2.5) { ground[i] = ROCK; rockH[i] = Math.min(1, (m - 0.62) * 7); }
  }
  // Einzelne Felszacken entfernen
  for (let y = 1; y < MAP - 1; y++) for (let x = 1; x < MAP - 1; x++) {
    const i = idx(x, y);
    if (ground[i] !== ROCK) continue;
    let n = 0;
    for (const j of [i - 1, i + 1, i - MAP, i + MAP]) if (ground[j] === ROCK) n++;
    if (n < 2) { ground[i] = GRASS; rockH[i] = 0; }
  }
  // Erzfelder
  const landAt = (x, y) => inMap(x, y) && (ground[idx(x, y)] === GRASS || ground[idx(x, y)] === SAND);
  function patch(cx, cy, k, rad) {
    let placed = 0;
    for (let y = -rad - 1; y <= rad + 1; y++) for (let x = -rad - 1; x <= rad + 1; x++) {
      const X = cx + x, Y = cy + y;
      if (!landAt(X, Y) || ore[idx(X, Y)]) continue;
      if (Math.hypot(x, y) > rad + (nW(X * 0.5, Y * 0.5) - 0.5) * 1.6) continue;
      ore[idx(X, Y)] = k; placed++;
    }
    return placed;
  }
  function room(cx, cy, rad) {
    for (let y = -rad; y <= rad; y++) for (let x = -rad; x <= rad; x++) {
      const X = cx + x, Y = cy + y;
      if (!landAt(X, Y) || ore[idx(X, Y)]) return false;
      if (Math.abs(X - start.x) < 6 && Math.abs(Y - start.y) < 6) return false;
    }
    return true;
  }
  const inStart = (x, y) => x >= 33 && y >= 33 && x < 63 && y < 63;
  function tryPlace(k, rad, ok, tries = 500) {
    for (let t = 0; t < tries; t++) {
      const x = 3 + ((r() * (MAP - 6)) | 0), y = 3 + ((r() * (MAP - 6)) | 0);
      if (ok(x, y) && room(x, y, rad)) { patch(x, y, k, rad); return true; }
    }
    return false;
  }
  for (const k of [1, 2, 3, 4]) if (!tryPlace(k, 3, inStart, 1500)) tryPlace(k, 2, inStart, 3000);
  const near = (x, y) => !inStart(x, y) && x > 14 && y > 14 && x < 81 && y < 81;
  const far = (x, y) => x < 20 || y < 20 || x > 74 || y > 74;
  const many = gen < 2;
  for (let n = 0; n < (many ? 3 : 2); n++) tryPlace(5, 3, near);
  for (let n = 0; n < (many ? 3 : 1); n++) for (const k of [1, 2, 3, 4]) tryPlace(k, 3 + (r() < 0.4 ? 1 : 0), near);
  for (let n = 0; n < (many ? 2 : 1); n++) for (const k of [1, 2, 3, 4, 5]) tryPlace(k, 4, far);
  let kr = 0;
  for (let n = 0; n < 5; n++) if (tryPlace(6, 2, far)) kr++;
  if (!kr) tryPlace(6, 2, (x, y) => !inStart(x, y), 5000);
  let vents = 0;
  for (let t = 0; t < 4000 && vents < 6; t++) {
    const x = 4 + ((r() * (MAP - 8)) | 0), y = 4 + ((r() * (MAP - 8)) | 0);
    if (inStart(x, y) || !room(x, y, 2)) continue;
    for (const [a, b] of [[0, 0], [1, 0], [0, 1], [1, 1]]) ore[idx(x + a, y + b)] = 7;
    vents++;
  }
  // Wald
  for (let y = 0; y < MAP; y++) for (let x = 0; x < MAP; x++) {
    const i = idx(x, y);
    if (ground[i] !== GRASS || ore[i]) continue;
    const dS = Math.hypot(x - start.x, y - start.y), f = nF(x * 0.1, y * 0.1);
    if (dS < 6) continue;
    if (f > 0.53 ? r() < 0.75 : r() < 0.03) tree[i] = 1 + ((r() * 3) | 0);
  }
  // Ein sicherer Waldrand in Startnähe
  let c = 0;
  for (let y = 33; y < 63; y++) for (let x = 33; x < 63; x++) if (tree[idx(x, y)]) c++;
  for (let t = 0; t < 3000 && c < 60; t++) {
    const x = start.x + 8 + ((r() * 7) | 0), y = start.y - 14 + ((r() * 10) | 0), i = idx(x, y);
    if (ground[i] === GRASS && !ore[i] && !tree[i]) { tree[i] = 1 + ((r() * 3) | 0); c++; }
  }
  return { ground, ore, tree, rockH, start, nW, nM, nF, fjordX };
}

// Die ganze Karte: das Herz liegt im Südosten, nach Norden und Westen schließt weites Land an.
export function makeWorld(seed, gen = 2) {
  const K = makeCore(seed, gen), { nW, nM, nF, fjordX } = K, r = rng(seed * 6151 + 401), N = MAP * MAP;
  const ground = new Uint8Array(N), ore = new Uint8Array(N), tree = new Uint8Array(N), rockH = new Float32Array(N);
  const out = (u, v) => Math.max(-u, -v); // Abstand zum Herz, über 0 heißt: neues Land
  for (let y = 0; y < MAP; y++) for (let x = 0; x < MAP; x++) {
    const i = idx(x, y), u = x - OFF, v = y - OFF, d = out(u, v);
    if (d <= 0) { const c = v * CORE + u; ground[i] = K.ground[c]; ore[i] = K.ore[c]; tree[i] = K.tree[c]; rockH[i] = K.rockH[c]; continue; }
    // Dieselben Formeln wie im Herz, damit Fjord, Seen und Berge ohne Naht weiterlaufen
    const w = nW(u * 0.09, v * 0.09), ramp = Math.min(1, d / 8);
    const half = 3.6 + (w - 0.5) * 4 + Math.max(0, (v - 70) * 0.28), dF = Math.abs(u - fjordX(v)) - half;
    const sea = Math.min(x - 4 + (w - 0.5) * 9, y - 4 + (w - 0.5) * 9, CORE - 7 + (w - 0.5) * 9 - v, CORE + 3 + (w - 0.5) * 10 - u);
    const lake = 0.29 - ramp * 0.03 - nW(u * 0.075 + 90, v * 0.075 + 31);
    if (dF < 0 || sea < 0 || lake > 0) continue;
    const shore = Math.min(dF, sea), m = nM(u * 0.07, v * 0.07) + (CORE / 2 - Math.max(0, v)) * 0.0022 - ramp * 0.09;
    ground[i] = shore < 1 + w * 1.2 && w > 0.42 ? SAND : GRASS;
    if (m > 0.62 && shore > 2.5) { ground[i] = ROCK; rockH[i] = Math.min(1, (m - 0.62) * 7); }
  }
  for (let y = 1; y < MAP - 1; y++) for (let x = 1; x < MAP - 1; x++) {
    const i = idx(x, y); if (out(x - OFF, y - OFF) <= 0 || ground[i] !== ROCK) continue;
    let n = 0; for (const j of [i - 1, i + 1, i - MAP, i + MAP]) if (ground[j] === ROCK) n++;
    if (n < 2) { ground[i] = GRASS; rockH[i] = 0; }
  }
  // Wenige, dafür große Erzfelder, alle weit draußen. Direkt am Herz bleibt freie Wiese zum Siedeln.
  const free = (x, y) => inMap(x, y) && (ground[idx(x, y)] === GRASS || ground[idx(x, y)] === SAND) && !ore[idx(x, y)];
  const spot = (rad) => { for (let t = 0; t < 900; t++) {
    const x = 5 + ((r() * (MAP - 10)) | 0), y = 5 + ((r() * (MAP - 10)) | 0); if (out(x - OFF, y - OFF) < 20 + rad) continue;
    let ok = true; for (let b = -rad; b <= rad && ok; b++) for (let a = -rad; a <= rad; a++) if (!free(x + a, y + b)) { ok = false; break; } if (ok) return [x, y];
  } return null; };
  const field = (k, rad) => { const p = spot(rad) || spot(rad - 2); if (!p) return; for (let b = -rad - 1; b <= rad + 1; b++) for (let a = -rad - 1; a <= rad + 1; a++) { const X = p[0] + a, Y = p[1] + b; if (free(X, Y) && Math.hypot(a, b) <= rad + (nW(X * 0.5, Y * 0.5) - 0.5) * 1.6) ore[idx(X, Y)] = k; } };
  for (let n = 0; n < 3; n++) for (const k of [1, 2, 3, 4, 5]) field(k, 4 + (n === 0 ? 1 : 0));
  for (let n = 0; n < 4; n++) field(6, 3);
  for (let n = 0; n < 4; n++) { const p = spot(2); if (p) for (const [a, b] of [[0, 0], [1, 0], [0, 1], [1, 1]]) ore[idx(p[0] + a, p[1] + b)] = 7; }
  for (let y = 0; y < MAP; y++) for (let x = 0; x < MAP; x++) {
    const i = idx(x, y), u = x - OFF, v = y - OFF; if (out(u, v) <= 0 || ground[i] !== GRASS || ore[i]) continue;
    if (nF(u * 0.1, v * 0.1) > 0.56 ? r() < 0.7 : r() < 0.02) tree[i] = 1 + ((r() * 3) | 0);
  }
  return { seed, gen, ground, ore, tree, rockH, start: { x: K.start.x + OFF, y: K.start.y + OFF } };
}

// Sorgt dafür, dass eine neue Karte immer gut spielbar beginnt.
export function goodSeed(from) {
  for (let s = from; ; s++) {
    const w = makeCore(s, 2), have = {};
    let land = 0;
    for (let y = 32; y < 64; y++) for (let x = 32; x < 64; x++) {
      const i = y * CORE + x;
      have[w.ore[i]] = (have[w.ore[i]] || 0) + 1;
      if (w.ground[i] === GRASS || w.ground[i] === SAND) land++;
    }
    const all = {};
    for (const o of w.ore) all[o] = (all[o] || 0) + 1;
    if ([1, 2, 3, 4].every((k) => have[k] >= 14) && land > 560 && all[5] > 40 && all[6] > 20 && all[7] >= 8) return s;
  }
}
