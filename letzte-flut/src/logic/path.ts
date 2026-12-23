import { BUILDS, DEEP, MAP, PUPPET } from './balance';
import { seaLevel } from './clock';
import { tileHeight } from './island';
import { prizeOf, solidTiles } from './actions';
import type { Building, Game, World } from './state';

/** Bauwerk je Feld, das Krabben aufhält. Fallen und Feuer halten nichts auf. */
export function barrierTiles(g: Game): Map<number, Building> {
  const m = new Map<number, Building>();
  for (const b of g.buildings) {
    if (b.kind === 'trap') continue;
    const { w, h } = BUILDS[b.kind];
    for (let y = b.ty; y < b.ty + h; y++) for (let x = b.tx; x < b.tx + w; x++) m.set(y * MAP + x, b);
  }
  return m;
}

export const tilesOf = (g: Game, w: World) => (w.tiles ??= { solid: solidTiles(g, w), barrier: barrierTiles(g) });

/**
 * Wegkosten zum nächsten Ziel (Spieler, Boot oder Leuchtturm) für jedes Feld. Mauern sind
 * teuer statt unpassierbar: Krabben laufen außen herum, wenn es sich lohnt, sonst brechen sie durch.
 */
export function flowField(g: Game, w: World): Float32Array {
  const dist = new Float32Array(MAP * MAP).fill(Infinity);
  const { solid, barrier } = tilesOf(g, w);
  const buckets: number[][] = [[]];
  const push = (i: number, d: number) => {
    if (d >= dist[i]) return;
    dist[i] = d;
    (buckets[Math.floor(d)] ??= []).push(i);
  };
  const at = (x: number, y: number) => Math.min(MAP - 1, Math.max(0, Math.floor(y))) * MAP + Math.min(MAP - 1, Math.max(0, Math.floor(x)));
  // Steht ein Gummi-Urlauber herum, wirken Spieler und Boot weiter weg, als sie sind.
  const dolls = g.buildings.filter((b) => b.kind === 'puppet'), shy = dolls.length ? PUPPET.lure : 0;
  for (const b of dolls) push(b.ty * MAP + b.tx, 0);
  push(at(g.player.x, g.player.y), shy);
  const boat = prizeOf(g);
  if (boat && !boat.leak) for (const [i, b] of barrier) if (b === boat) push(i, 3 + shy);
  for (let k = 0; k < buckets.length; k++) {
    const bucket = buckets[k];
    if (!bucket) continue;
    for (let n = 0; n < bucket.length; n++) {
      const i = bucket[n], d = dist[i];
      if (Math.floor(d) < k) continue;
      const x = i % MAP, y = (i - x) / MAP;
      for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
        const nx = x + dx, ny = y + dy;
        if (nx < 0 || ny < 0 || nx >= MAP || ny >= MAP) continue;
        const j = ny * MAP + nx;
        if (solid.has(j) || (boat?.leak && barrier.get(j) === boat)) continue;
        push(j, d + (barrier.has(j) ? 1 + barrier.get(j)!.hp / 12 : 1));
      }
    }
  }
  return dist;
}

/** Größte zusammenhängende Fläche, die man ohne Schwimmen erreicht. */
export function mainland(g: Game, w: World): Set<number> {
  const sea = seaLevel(w.island.def, g.time), { solid } = tilesOf(g, w), open = new Set<number>();
  for (let i = 0; i < MAP * MAP; i++) if (!solid.has(i) && sea - tileHeight(w.island.heights, i % MAP, Math.floor(i / MAP)) < DEEP) open.add(i);
  let best = new Set<number>();
  while (open.size > best.size) {
    const first = open.values().next().value!, part = new Set([first]);
    open.delete(first);
    for (const i of part) {
      const x = i % MAP;
      for (const j of [x > 0 ? i - 1 : -1, x < MAP - 1 ? i + 1 : -1, i - MAP, i + MAP]) if (open.delete(j)) part.add(j);
    }
    if (part.size > best.size) best = part;
  }
  return best;
}
