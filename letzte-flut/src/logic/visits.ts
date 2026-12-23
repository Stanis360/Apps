import { boatOf, centerOf } from './actions';
import { CRAB, DEEP, MAP, type Cost } from './balance';
import { clockAt, seaLevel } from './clock';
import { heightAt, tileHeight } from './island';
import { mainland, tilesOf } from './path';
import { makeRng, nextRandom } from './rng';
import { mapChanged, type Crab, type CreatureKind, type Game, type GameEvent, type World } from './state';

/** Ereignisse am Tag: Goldkrabbe jagen, Hilfspaket erkämpfen, bei der Händlerin tauschen oder eine Flaschenpost finden. */
export type Visit = 'gold' | 'parcel' | 'trader' | 'bottle';
export const VISIT = {
  /** Ab diesem Teil des Tages kommt der Besuch, aber nicht mehr kurz vor der Flut. */
  from: 0.22, notAfter: 35,
  gold: { ...CRAB, hp: 30, speed: 3.7, radius: 0.34, meatChance: 0, stays: 45, sees: 5.5, runs: 2.2, pants: 1.1 },
  goldLoot: { wood: 14, stone: 8, fiber: 8, meat: 2 } as Cost,
  parcelFalls: 4, parcelLoot: { wood: 12, stone: 10, fiber: 10, meat: 2, berry: 3 } as Cost,
  guardSees: 5.5,
  trade: { wood: 14, stone: 8 } as Cost, traderReach: 2,
};

/** Was an diesem Tag kommt. Steht mit der Insel fest. Am allerersten Tag der Geschichte kommt nichts. */
export function visitOf(g: Pick<Game, 'seed' | 'islandIndex' | 'trip' | 'mission'>, day: number): Visit | null {
  if (g.mission || (day === 0 && g.islandIndex === 0 && !g.trip)) return null;
  const rng = makeRng(g.seed ^ 0x51ed270b);
  // Vier verschiedene in gemischter Reihenfolge, damit sich nichts sofort wiederholt.
  const order: Visit[] = ['gold', 'parcel', 'trader', 'bottle'];
  for (let i = 3; i > 0; i--) { const k = Math.floor(rng() * (i + 1)); [order[i], order[k]] = [order[k], order[i]]; }
  return order[day % 4];
}

const roll = (g: Game) => { const [v, s] = nextRandom(g.rng); g.rng = s; return v; };

/** Freies, erreichbares Feld über Wasser im gewünschten Abstand zum Spieler. */
export function spot(g: Game, w: World, near: number, far: number, low: number, high: number): { tx: number; ty: number } | null {
  const sea = seaLevel(w.island.def, g.time), { barrier } = tilesOf(g, w), land = mainland(g, w), list: number[] = [];
  const boat = boatOf(g), keep = boat && centerOf(boat);
  for (const i of land) {
    const x = i % MAP, y = Math.floor(i / MAP), h = tileHeight(w.island.heights, x, y) - sea, d = Math.hypot(x + 0.5 - g.player.x, y + 0.5 - g.player.y);
    if (h < low || h > high || d < near || d > far || barrier.has(i) || (keep && Math.hypot(x - keep.x, y - keep.y) < 3.5) || g.objects.some((o) => o.tx === x && o.ty === y)) continue;
    list.push(i);
  }
  if (!list.length) return null;
  const i = list[Math.floor(roll(g) * list.length)];
  return { tx: i % MAP, ty: Math.floor(i / MAP) };
}

export const creature = (g: Game, kind: CreatureKind, x: number, y: number, hp: number): Crab => ({ id: g.nextId++, kind, x, y, hp, max: hp, biteAt: 0, angle: 0, hurtAt: -9, leaving: false });

/** Läuft in jedem Zeitschritt: Besuch ankündigen, Paket landen lassen, abends alle verabschieden. */
export function visits(g: Game, w: World, out: GameEvent[]) {
  const def = w.island.def, c = clockAt(def, g.time);
  if (c.night) {
    g.trader = undefined;
    for (const q of g.crabs) q.guard = undefined;
    if (g.crabs.some((q) => q.kind === 'gold')) g.crabs = g.crabs.filter((q) => q.kind !== 'gold');
    return;
  }
  const gold = g.crabs.find((q) => q.kind === 'gold');
  if (gold && g.time > gold.castAt!) {
    g.crabs = g.crabs.filter((q) => q !== gold);
    out.push({ type: 'goldGone', x: gold.x, y: gold.y });
  }
  if (g.parcel && g.time >= g.parcel.at) {
    const { tx, ty } = g.parcel;
    g.parcel = undefined;
    g.objects.push({ id: g.nextId++, kind: 'chest', tx, ty, hits: 0, readyAt: 0, look: 0, holds: 'parcel' });
    mapChanged(w);
    const n = 2 + Math.min(3, c.day), { solid, barrier } = tilesOf(g, w);
    for (let i = 0; i < n; i++) {
      const a = (i / n) * Math.PI * 2 + 0.4, x = tx + 0.5 + Math.cos(a) * 1.5, y = ty + 0.5 + Math.sin(a) * 1.5, at = Math.floor(y) * MAP + Math.floor(x);
      if (!solid.has(at) && !barrier.has(at)) g.crabs.push({ ...creature(g, i % 3 === 2 ? 'runner' : 'crab', x, y, i % 3 === 2 ? 14 : 24), guard: { x, y } });
    }
    out.push({ type: 'parcelDown', x: tx + 0.5, y: ty + 0.5 });
  }
  const kind = visitOf(g, c.day);
  if (!kind || g.visited === c.day || g.rush || c.progress < VISIT.from || c.secondsLeft < VISIT.notAfter) return;
  const at = kind === 'gold' ? spot(g, w, 6, 11, 0.3, 9) : kind === 'parcel' ? spot(g, w, 8, 16, 0.9, 9) : kind === 'bottle' ? spot(g, w, 5, 14, 0.03, 0.6) : spot(g, w, 5, 18, 0.15, 1);
  g.visited = c.day;
  if (!at) return;
  if (kind === 'gold') g.crabs.push({ ...creature(g, 'gold', at.tx + 0.5, at.ty + 0.5, VISIT.gold.hp), castAt: g.time + VISIT.gold.stays });
  else if (kind === 'parcel') g.parcel = { ...at, at: g.time + VISIT.parcelFalls };
  else if (kind === 'bottle') g.bottle = { x: at.tx + 0.5, y: at.ty + 0.5 };
  else g.trader = { x: at.tx + 0.5, y: at.ty + 0.5 };
  out.push({ type: 'visit', kind });
}

/** Die Goldkrabbe rennt weg, muss aber immer wieder verschnaufen. */
export function moveGold(g: Game, w: World, c: Crab, dt: number, slide: (dx: number, dy: number) => void) {
  const p = g.player, V = VISIT.gold, far = Math.hypot(p.x - c.x, p.y - c.y), t = (g.time + c.id) % (V.runs + V.pants);
  if (far > V.sees || t > V.runs) return;
  const { solid, barrier } = tilesOf(g, w), sea = seaLevel(w.island.def, g.time);
  let best = -Infinity, dir = c.angle;
  for (let i = 0; i < 12; i++) {
    const a = (i / 12) * Math.PI * 2, x = c.x + Math.cos(a) * 1.3, y = c.y + Math.sin(a) * 1.3, at = Math.floor(y) * MAP + Math.floor(x);
    if (solid.has(at) || barrier.has(at) || sea - heightAt(w.island.heights, x, y) > DEEP * 0.5) continue;
    // Weg vom Spieler, aber lieber geradeaus als im Zickzack.
    const score = Math.hypot(x - p.x, y - p.y) + Math.cos(a - c.angle) * 0.35;
    if (score > best) { best = score; dir = a; }
  }
  if (best === -Infinity) return;
  c.angle = dir;
  slide(Math.cos(dir) * V.speed * dt, Math.sin(dir) * V.speed * dt);
}
/** Verschnauft sie gerade? Für die Anzeige. */
export const pants = (g: Game, c: Crab) => (g.time + c.id) % (VISIT.gold.runs + VISIT.gold.pants) > VISIT.gold.runs;
export const traderNear = (g: Game) => !!g.trader && !g.trader.sold && Math.hypot(g.trader.x - g.player.x, g.trader.y - g.player.y) < VISIT.traderReach;
