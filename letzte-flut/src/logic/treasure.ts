import type { Cost } from './balance';
import { clockAt } from './clock';
import { MAP } from './balance';
import { tilesOf } from './path';
import { creature, spot } from './visits';
import { mapChanged, type Game, type GameEvent, type World } from './state';

/** Flaschenpost am Ufer. Darin steckt eine Schatzkarte: Das Kreuz muss man ausgraben, und die Krabben haben etwas dagegen. */
export interface Treasure { x: number; y: number; dug: number }
export const TREASURE = { digs: 5, reach: 1.5, pick: 0.8, loot: { wood: 12, stone: 12, fiber: 10, nut: 3 } as Cost, guards: 3 };

/** Flasche aufheben. Der Schatz liegt nie dort, wo ihn die nächste Flut holt. */
export function bottles(g: Game, w: World, out: GameEvent[]) {
  const b = g.bottle, def = w.island.def, c = clockAt(def, g.time);
  if (!b) return;
  if (c.night) { g.bottle = undefined; return; }
  if (Math.hypot(b.x - g.player.x, b.y - g.player.y) > TREASURE.pick) return;
  g.bottle = undefined;
  const rise = Math.max(0, (def.seaLevels[c.day + 1] ?? 0) - def.seaLevels[c.day]), top = (def.lava ?? 99) - def.seaLevels[c.day] - 0.8;
  const at = spot(g, w, 8, 18, Math.min(rise + 0.2, top - 1), top) ?? spot(g, w, 4, 26, 0.3, top);
  if (!at) return;
  g.treasure = { x: at.tx + 0.5, y: at.ty + 0.5, dug: 0 };
  out.push({ type: 'treasure', what: 'map', ...g.treasure });
}
export const canDig = (g: Game) => !!g.treasure && Math.hypot(g.treasure.x - g.player.x, g.treasure.y - g.player.y) < TREASURE.reach;

/** Ein Schlag auf das Kreuz. Beim letzten kommt die Kiste zum Vorschein, und mit ihr die Wächter. */
export function dig(g: Game, w: World, out: GameEvent[]) {
  const t = g.treasure!, def = w.island.def;
  t.dug++;
  out.push({ type: 'treasure', what: 'dig', x: t.x, y: t.y });
  if (t.dug < TREASURE.digs) return;
  g.treasure = undefined;
  g.objects.push({ id: g.nextId++, kind: 'chest', tx: Math.floor(t.x), ty: Math.floor(t.y), hits: 0, readyAt: 0, look: 0, holds: 'treasure' });
  mapChanged(w);
  const n = TREASURE.guards + Math.min(3, clockAt(def, g.time).day), { solid, barrier } = tilesOf(g, w);
  for (let i = 0; i < n; i++) {
    const a = (i / n) * Math.PI * 2 + 0.7, x = t.x + Math.cos(a) * 2.4, y = t.y + Math.sin(a) * 2.4, at = Math.floor(y) * MAP + Math.floor(x), kind = i % 3 === 1 ? 'runner' : 'crab';
    if (!solid.has(at) && !barrier.has(at)) g.crabs.push({ ...creature(g, kind, x, y, kind === 'runner' ? 14 : 28), biteAt: g.time + 0.9, guard: { x: t.x, y: t.y } });
  }
  out.push({ type: 'treasure', what: 'found', x: t.x, y: t.y });
}
