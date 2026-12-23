import { MAP } from './balance';
import { gain } from './actions';
import { tileHeight, type Island, type MapObject } from './island';
import type { IslandDef } from './islands';
import { rollOffer } from './perks';
import { makeRng } from './rng';
import type { Game, GameEvent } from './state';

/** Sehenswürdigkeiten: Jede Insel hat fünf. Wer nah herangeht, macht ein Foto. Die Flut wartet nicht. */
export const SIGHTS = {
  beach: ['chair', 'parasol', 'bar', 'flamingo', 'sign'],
  jungle: ['head', 'arch', 'hammock', 'phone', 'totem'],
  volcano: ['ribs', 'tub', 'piano', 'vent', 'snowman'],
  glow: ['gnome', 'teacup', 'ball', 'loo', 'stop'],
} as const satisfies Record<IslandDef['look'], readonly string[]>;
export type SightId = (typeof SIGHTS)[IslandDef['look']][number];
export const PHOTO = { reach: 2.1, loot: { wood: 2, stone: 2, fiber: 2 }, apart: 9 };

/** Verteilt die fünf auf freie Felder, die tiefste nah am Wasser. Eigener Zufall, damit sich sonst nichts an der Insel ändert. */
export function placeSights(island: Island, objects: MapObject[], start: { x: number; y: number }): void {
  const rng = makeRng(island.seed ^ 0x3c6ef372), { def, heights } = island, low = def.seaLevels[0] + 0.4, high = Math.min(def.peak - 0.4, (def.lava ?? 99) - 0.6);
  const kinds = SIGHTS[def.look], put: { tx: number; ty: number }[] = [], step = (high - low) / kinds.length;
  kinds.forEach((sight, i) => {
    for (let tries = 0; tries < 900; tries++) {
      const tx = 2 + Math.floor(rng() * (MAP - 4)), ty = 2 + Math.floor(rng() * (MAP - 4)), h = tileHeight(heights, tx, ty);
      // Erst streng nach Höhe und Abstand, später Hauptsache Land.
      const strict = tries < 600;
      if (h < (strict ? low + step * i : low) || h > (strict ? low + step * (i + 1.4) : high)) continue;
      if (Math.hypot(tx + 0.5 - start.x, ty + 0.5 - start.y) < 6 || put.some((q) => Math.hypot(q.tx - tx, q.ty - ty) < (strict ? PHOTO.apart : 4))) continue;
      if (objects.some((o) => Math.abs(o.tx - tx) < 2 && Math.abs(o.ty - ty) < 2)) continue;
      put.push({ tx, ty });
      objects.push({ id: objects.length + 1, kind: 'sight', sight, tx, ty, hits: 0, readyAt: 0, look: 0 });
      return;
    }
  });
}

export function takePhotos(g: Game, out: GameEvent[]): void {
  const p = g.player, o = g.objects.find((q) => q.kind === 'sight' && !q.shot && Math.hypot(q.tx + 0.5 - p.x, q.ty + 0.5 - p.y) < PHOTO.reach);
  if (!o) return;
  o.shot = true;
  g.photos = (g.photos ?? 0) + 1;
  const all = g.objects.every((q) => q.kind !== 'sight' || q.shot);
  gain(g, PHOTO.loot);
  out.push({ type: 'photo', sight: o.sight!, count: g.photos, all, x: o.tx + 0.5, y: o.ty + 0.5 }, { type: 'gain', x: o.tx + 0.5, y: o.ty + 0.5, items: PHOTO.loot });
  if (all && g.offer) g.extraOffer = true;
  else if (all) rollOffer(g);
}
