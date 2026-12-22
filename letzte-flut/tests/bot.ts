import { MAP, type Item } from '../src/logic/balance';
import { boatOf, centerOf, craft, distanceTo, eat, interact, missing, place, placeProblem } from '../src/logic/actions';
import { clockAt } from '../src/logic/clock';
import { tileHeight } from '../src/logic/island';
import { tilesOf } from '../src/logic/path';
import { depthAt, update, type Input } from '../src/logic/sim';
import { boatStages, type Game, type World } from '../src/logic/state';

/** Einfacher automatischer Spieler ohne Tricks: sammelt, baut das Boot, wehrt sich. */
export function playBot(g: Game, w: World, limit = 1500) {
  let path: number[] = [], thinkAt = 0, aim: number | null = null, swing = false;
  const dt = 1 / 20, log = { boatAt: 0, minHealth: 100 };

  // Lagerplatz: das nächste freie Feld, das erst in der letzten Nacht untergeht.
  const safe = w.island.def.seaLevels.at(-2)! + 0.4;
  const camp = Array.from({ length: MAP * MAP }, (_, i) => i)
    .filter((i) => { const h = tileHeight(w.island.heights, i % MAP, Math.floor(i / MAP)); return h > safe && h < (w.island.def.lava ?? 99) - 1 && [0, 1 - MAP, 2 - MAP, 3 - MAP, 1, 2, 3].every((d) => !g.objects.some((o) => o.ty * MAP + o.tx === i + d)); })
    .sort((a, b) => Math.hypot((a % MAP) - g.player.x, Math.floor(a / MAP) - g.player.y) - Math.hypot((b % MAP) - g.player.x, Math.floor(b / MAP) - g.player.y))[0];

  const route = (tx: number, ty: number, near = 1): number[] => {
    const { solid, barrier: bar } = tilesOf(g, w);
    const goal = ty * MAP + tx, from = Math.floor(g.player.y) * MAP + Math.floor(g.player.x);
    const prev = new Map<number, number>([[from, -1]]), q = [from];
    for (let n = 0; n < q.length; n++) {
      const i = q[n], x = i % MAP, y = (i - x) / MAP;
      if (Math.abs(x - tx) <= near && Math.abs(y - ty) <= near && (i !== goal || !solid.has(goal))) {
        const out: number[] = [];
        for (let k = i; k !== -1; k = prev.get(k)!) out.unshift(k);
        // Schon da: noch zur Feldmitte, damit der Arm reicht.
        return out.length > 1 ? out.slice(1) : out;
      }
      for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
        const j = (y + dy) * MAP + x + dx;
        if (prev.has(j) || solid.has(j) || (bar.has(j) && bar.get(j)!.kind !== 'gate') || x + dx < 1 || y + dy < 1 || x + dx >= MAP - 1 || y + dy >= MAP - 1) continue;
        // Tiefes Wasser meiden, außer man steht schon darin.
        if (depthAt(g, w, x + dx + 0.5, y + dy + 0.5) > 0.6 && depthAt(g, w, x + 0.5, y + 0.5) < 0.6) continue;
        prev.set(j, i);
        q.push(j);
      }
    }
    return near ? [] : route(tx, ty, 1);
  };

  while (g.phase === 'playing' && g.time < limit) {
    const p = g.player;
    if (!g.tools.includes('axe')) craft(g, 'axe');
    else if (!g.tools.includes('pick')) craft(g, 'pick');
    else if (!g.tools.includes('spear')) craft(g, 'spear');
    if (g.tools.includes('spear')) craft(g, 'glass');
    if (p.hunger < 60 || p.health < 60) eat(g);
    if ((p.hunger < 50 || p.health < 50) && g.items.berry === 0 && g.items.meat > 0 && g.items.wood >= 5) {
      for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) place(g, w, 'fire', Math.floor(p.x) + dx, Math.floor(p.y) + dy);
      while ((p.hunger < 80 || p.health < 75) && eat(g).length) { /* satt essen */ }
    }
    const boat = boatOf(g);
    if (!boat && g.tools.length >= 3) {
      for (const [dx, dy] of [[1, -1], [1, 0], [-3, -1], [-1, -2], [-1, 1], [-3, 0]]) {
        const tx = Math.floor(p.x) + dx, ty = Math.floor(p.y) + dy;
        if (tileHeight(w.island.heights, tx, ty) > safe - 0.1 && !placeProblem(g, w, 'boat', tx, ty)) { place(g, w, 'boat', tx, ty); break; }
      }
    }
    const crab = g.crabs.map((c) => ({ c, d: Math.hypot(c.x - p.x, c.y - p.y) })).sort((a, b) => a.d - b.d)[0];
    if (g.time >= thinkAt) {
      thinkAt = g.time + 0.5;
      aim = null; swing = false; path = [];
      const want = (): Item[] => {
        if (g.items.berry < 3 && p.hunger < 70 && g.items.meat === 0 && g.objects.some((o) => o.kind === 'berry' && o.readyAt <= g.time)) return ['berry'];
        if (p.hunger < 60 && g.items.berry === 0 && g.items.meat > 0) {
          if (g.items.stone < 3) return ['stone'];
          if (g.items.wood < 5) return ['wood'];
        }
        if (!g.tools.includes('axe')) return g.items.wood < 3 ? ['wood'] : ['stone'];
        if (!g.tools.includes('pick')) return g.items.wood < 4 ? ['wood'] : ['stone'];
        if (!g.tools.includes('spear')) return g.items.wood < 5 ? ['wood'] : g.items.stone < 2 ? ['stone'] : ['fiber'];
        if (g.objects.some((o) => o.kind === 'obsidian') && !g.tools.includes('glass')) return g.items.obsidian < 4 ? ['obsidian'] : g.items.wood < 4 ? ['wood'] : ['fiber'];
        if (!boat) return g.items.wood < 10 ? ['wood'] : g.items.fiber < 4 ? ['fiber'] : [];
        if (boat.leak) return g.items.wood < 10 ? ['wood'] : [];
        return (Object.entries(missing(g, boat)) as [Item, number][]).filter(([i, n]) => g.items[i] < n).map(([i]) => i);
      };
      const kinds: Record<Item, string[]> = { wood: ['palm', 'tree'], stone: ['rock'], fiber: ['fiber', 'thicket'], berry: ['berry'], meat: [], wreck: [], hardwood: ['giant'], obsidian: ['obsidian'] };
      const wanted = want();
      const raider = boat && !boat.leak && g.crabs.filter((c) => !c.leaving && (distanceTo(boat, c.x, c.y) < 7 || (c.kind === 'frog' && Math.hypot(c.x - p.x, c.y - p.y) < 6)))
        .sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) - Math.hypot(b.x - p.x, b.y - p.y))[0];
      if (raider) path = route(Math.floor(raider.x), Math.floor(raider.y));
      // Nachts beim Boot bleiben, wie es ein Mensch auch täte.
      else if (boat && !boat.leak && boat.stage! < boatStages(g).length && clockAt(w.island.def, g.time).night && distanceTo(boat, p.x, p.y) > 5) path = route(boat.tx + 1, boat.ty + 2, 0);
      else if (!boat && wanted.length === 0) path = route(camp % MAP, Math.floor(camp / MAP), 0);
      else if (boat && (wanted.length === 0 || boat.stage! >= boatStages(g).length)) {
        if (distanceTo(boat, p.x, p.y) < 1.2) interact(g, w);
        else { const c = centerOf(boat); path = route(Math.floor(c.x), boat.ty + 2, 0); }
      } else if (g.tools.length >= 3 && clockAt(w.island.def, g.time).night && depthAt(g, w, p.x, p.y) > 0.3) {
        path = boat && !boat.leak ? route(boat.tx + 1, boat.ty + 2, 0) : route(camp % MAP, Math.floor(camp / MAP), 0);
      } else {
        const part = wanted.includes('wreck') && g.drops.filter((d) => d.item === 'wreck').sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) - Math.hypot(b.x - p.x, b.y - p.y))[0];
        const o = !part && g.objects.filter((o) => wanted.some((i) => kinds[i].includes(o.kind)) && o.readyAt <= g.time)
          .sort((a, b) => Math.hypot(a.tx - p.x, a.ty - p.y) - Math.hypot(b.tx - p.x, b.ty - p.y))[0];
        if (part) path = [...route(Math.floor(part.x), Math.floor(part.y)), Math.floor(part.y) * MAP + Math.floor(part.x)];
        // Gerade nichts zu holen: zurück zum Lager statt draußen herumzustehen.
        if (!part && !o) path = boat ? route(boat.tx + 1, boat.ty + 2, 0) : route(camp % MAP, Math.floor(camp / MAP), 0);
        if (o) {
          if (Math.hypot(o.tx + 0.5 - p.x, o.ty + 0.5 - p.y) < 1.65) { aim = Math.atan2(o.ty + 0.5 - p.y, o.tx + 0.5 - p.x); swing = true; }
          else path = route(o.tx, o.ty);
        }
      }
    }
    const input: Input = { dx: 0, dy: 0, swing, aim };
    const bomb = g.bombs.find((b) => Math.hypot(b.x - p.x, b.y - p.y) < 1.5);
    if (bomb) {
      // Von acht Richtungen die nehmen, die frei ist und am weitesten von allen Brocken wegführt.
      const { solid, barrier } = tilesOf(g, w);
      const best = Array.from({ length: 8 }, (_, i) => (i * Math.PI) / 4).map((a) => {
        const free = [0.7, 1.4].every((r) => { const i = Math.floor(p.y + Math.sin(a) * r) * MAP + Math.floor(p.x + Math.cos(a) * r); return !solid.has(i) && !barrier.has(i); });
        const x = p.x + Math.cos(a) * 1.6, y = p.y + Math.sin(a) * 1.6;
        return { a, score: (free ? 0 : -9) - (depthAt(g, w, x, y) > 0.6 ? 5 : 0) + Math.min(...g.bombs.map((b) => Math.hypot(b.x - x, b.y - y))) };
      }).sort((q, r) => r.score - q.score)[0].a;
      input.dx = Math.cos(best); input.dy = Math.sin(best); input.swing = false;
      thinkAt = 0;
    } else if (crab && crab.d < 2.4) {
      input.aim = Math.atan2(crab.c.y - p.y, crab.c.x - p.x);
      input.swing = true;
    } else if (path.length) {
      const x = (path[0] % MAP) + 0.5, y = Math.floor(path[0] / MAP) + 0.5;
      if (Math.hypot(x - p.x, y - p.y) < 0.15) path.shift();
      else { input.dx = x - p.x; input.dy = y - p.y; }
    }
    update(g, w, input, dt);
    log.minHealth = Math.min(log.minHealth, p.health);
    if (boat && boat.stage === 3 && !log.boatAt) log.boatAt = g.time;
  }
  return { ...log, day: clockAt(w.island.def, g.time).day };
}
