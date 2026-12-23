import { MAP, type Item } from '../src/logic/balance';
import { boatOf, centerOf, prizeOf, craft, demolish, distanceTo, eat, interact, missing, place, placeProblem } from '../src/logic/actions';
import { clockAt } from '../src/logic/clock';
import { heightAt, tileHeight } from '../src/logic/island';
import { choosePerk } from '../src/logic/perks';
import { tilesOf } from '../src/logic/path';
import { canRush, depthAt, toggleRush, update, type Input } from '../src/logic/sim';
import { boatStages, type Game, type World } from '../src/logic/state';

/** Besondere Spielweisen, die zeigen, dass die schweren Erfolge schaffbar sind. */
export interface Style {
  /** Kein Werkzeug herstellen. */
  bare?: boolean;
  /** Nie jemanden treffen: nachts vor den Angreifern davonlaufen, sie sind langsamer. */
  peace?: boolean;
  /** Nachts in einem Ring aus Palisaden stehen, von innen flicken und durch ihn hindurch kämpfen. */
  shell?: boolean;
  /** Die Flut rufen, sobald nur noch Wrackteile fehlen und es ihm gut geht. */
  hasty?: boolean;
  /** Nie Feuer machen, also nur Beeren essen. */
  nofire?: boolean;
}

/** Einfacher automatischer Spieler ohne Tricks: sammelt, baut das Boot, wehrt sich. */
export function playBot(g: Game, w: World, limit = 1500, style: Style = {}) {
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

  /** Missionen ohne Bootsbau. */
  const task = g.mission && g.mission.id !== 'rush' ? g.mission.id : null;
  const ready = () => style.bare || !!task || g.tools.length >= 3;
  let shell: number | null = null, mended = 0;
  /** Nächster Platz mit freiem Ring, der diese Nacht trocken bleibt. */
  const findShell = () => {
    const next = w.island.def.seaLevels[clockAt(w.island.def, g.time).day + 1] + 0.1, p = g.player;
    const ok = (i: number) => [-MAP - 1, -MAP, -MAP + 1, -1, 0, 1, MAP - 1, MAP, MAP + 1].every((d) => {
      const x = (i + d) % MAP, y = Math.floor((i + d) / MAP), h = tileHeight(w.island.heights, x, y);
      return h > next && h < (w.island.def.lava ?? 99) && !g.objects.some((o) => o.tx === x && o.ty === y) && !tilesOf(g, w).barrier.has(i + d);
    });
    return Array.from({ length: MAP * MAP }, (_, i) => i).filter((i) => heightAt(w.island.heights, i % MAP, Math.floor(i / MAP)) > next && ok(i))
      .sort((a, b) => Math.hypot((a % MAP) - p.x, Math.floor(a / MAP) - p.y) - Math.hypot((b % MAP) - p.x, Math.floor(b / MAP) - p.y))[0] ?? null;
  };

  let flight: number[] = [], fleeAt = 0;
  /** Weg zum sichersten Feld, auf dem unterwegs kein Angreifer früher da ist. */
  const flee = (): number[] => {
    const { solid, barrier } = tilesOf(g, w), p = g.player;
    const from = Math.floor(p.y) * MAP + Math.floor(p.x), prev = new Map<number, [number, number]>([[from, [-1, 0]]]), q = [from];
    const gap = (i: number) => Math.min(20, ...g.crabs.map((c) => Math.hypot(c.x - (i % MAP) - 0.5, c.y - Math.floor(i / MAP) - 0.5)));
    let best = from, bestGap = -1;
    for (let n = 0; n < q.length; n++) {
      const i = q[n], steps = prev.get(i)![1];
      const free = gap(i) - steps * 0.45;
      if (free > bestGap) { bestGap = free; best = i; }
      if (steps > 22) continue;
      for (const d of [1, -1, MAP, -MAP]) {
        const j = i + d;
        if (prev.has(j) || solid.has(j) || barrier.has(j) || depthAt(g, w, (j % MAP) + 0.5, Math.floor(j / MAP) + 0.5) > 0.5) continue;
        if (gap(j) < 1.3 + (steps + 1) * 0.5 && gap(j) <= gap(i)) continue;
        prev.set(j, [i, steps + 1]);
        q.push(j);
      }
    }
    const out: number[] = [];
    for (let k = best; k !== -1; k = prev.get(k)![0]) out.unshift(k);
    return out.slice(1);
  };

  while (g.phase === 'playing' && g.time < limit) {
    if (g.offer) choosePerk(g, g.offer[0]);
    const p = g.player;
    const clock = clockAt(w.island.def, g.time);
    if (style.shell && g.items.wood >= 2 && (clock.night || (clock.secondsLeft < 12 && clock.day < w.island.def.waves.length - 1) || (shell !== null && g.crabs.some((c) => Math.hypot(c.x - p.x, c.y - p.y) < 6)))) {
      if (p.hunger < 60 || p.health < 60) eat(g);
      shell ??= findShell();
      if (shell !== null) {
        const sx = shell % MAP, sy = Math.floor(shell / MAP), input: Input = { dx: 0, dy: 0, swing: false, aim: null };
        const off = Math.hypot(sx + 0.5 - p.x, sy + 0.5 - p.y);
        if (off > 0.12) {
          const way = off < 1 ? [shell] : route(sx, sy, 0), i = way.find((k) => Math.hypot((k % MAP) + 0.5 - p.x, Math.floor(k / MAP) + 0.5 - p.y) > 0.12) ?? shell;
          input.dx = (i % MAP) + 0.5 - p.x; input.dy = Math.floor(i / MAP) + 0.5 - p.y;
        } else {
          // Fehlende Pfähle setzen und Angeschlagenes flicken, höchstens so schnell wie ein Mensch.
          if (g.time - mended > 0.25) {
            mended = g.time;
            let placed = false;
            for (const [dx, dy] of [[0, -1], [1, 0], [0, 1], [-1, 0], [1, -1], [1, 1], [-1, 1], [-1, -1]]) if (!placed && place(g, w, 'palisade', sx + dx, sy + dy).length) placed = true;
            if (!placed) for (const b of [...g.buildings]) if (b.kind === 'palisade' && b.hp < 45 && distanceTo(b, p.x, p.y) < 1.3) { interact(g, w); break; }
          }
          const foe = g.crabs.filter((c) => Math.hypot(c.x - p.x, c.y - p.y) < (style.bare ? 1.86 : 2.5)).sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) - Math.hypot(b.x - p.x, b.y - p.y))[0];
          if (foe && !style.peace) { input.aim = Math.atan2(foe.y - p.y, foe.x - p.x); input.swing = true; }
        }
        update(g, w, input, dt);
        continue;
      }
    } else if (shell !== null) {
      // Morgens den Ring öffnen.
      for (const b of [...g.buildings]) if (b.kind === 'palisade') demolish(g, w, b.tx, b.ty);
      shell = null;
    }
    if (style.bare || task) { /* mit bloßen Händen oder fester Ausrüstung */ }
    else if (!g.tools.includes('axe')) craft(g, 'axe');
    else if (!g.tools.includes('pick')) craft(g, 'pick');
    else if (!g.tools.includes('spear')) craft(g, 'spear');
    if (g.tools.includes('spear') && task !== 'gems') craft(g, 'glass');
    if (p.hunger < 60 || p.health < 60) eat(g);
    if (!style.nofire && (p.hunger < 50 || p.health < 50) && g.items.berry === 0 && g.items.meat > 0 && g.items.wood >= 5) {
      for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) if (place(g, w, 'fire', Math.floor(p.x) + dx, Math.floor(p.y) + dy).length && task) break; // sonst mauert er sich ein
      while ((p.hunger < 80 || p.health < 75) && eat(g).length) { /* satt essen */ }
    }
    const boat = task ? prizeOf(g) : boatOf(g);
    if (!boat && !task && ready()) {
      for (const [dx, dy] of [[1, -1], [1, 0], [-3, -1], [-1, -2], [-1, 1], [-3, 0]]) {
        const tx = Math.floor(p.x) + dx, ty = Math.floor(p.y) + dy;
        if (tileHeight(w.island.heights, tx, ty) > safe - 0.1 && !placeProblem(g, w, 'boat', tx, ty)) { place(g, w, 'boat', tx, ty); break; }
      }
    }
    if (style.hasty && !task && boat && boat.stage! > 0 && !boat.leak && p.health > 70 && !g.rush && canRush(g, w) && g.drops.every((d) => d.item !== 'wreck')
      && (Object.entries(missing(g, boat)) as [Item, number][]).every(([i, n]) => i === 'wreck' || g.items[i] >= n)) toggleRush(g, w);
    const crab = g.crabs.map((c) => ({ c, d: Math.hypot(c.x - p.x, c.y - p.y) })).sort((a, b) => a.d - b.d)[0];
    if (g.time >= thinkAt) {
      thinkAt = g.time + 0.5;
      aim = null; swing = false; path = [];
      const want = (): Item[] => {
        if (g.items.berry < 3 && p.hunger < 70 && (style.nofire || g.items.meat === 0) && g.objects.some((o) => o.kind === 'berry' && o.readyAt <= g.time)) return ['berry'];
        if (!style.nofire && p.hunger < 60 && g.items.berry === 0 && g.items.meat > 0) {
          if (g.items.stone < 3) return ['stone'];
          if (g.items.wood < 5) return ['wood'];
        }
        if (task) {
          if (task === 'gems') return ['obsidian'];
          if (task === 'light' && !clock.night) return g.items.wood < 20 ? ['wood'] : g.items.stone < 10 ? ['stone'] : [];
          return [];
        }
        if (style.shell && ready() && g.items.wood < (style.peace ? 170 : 70)) return ['wood'];
        if (style.bare) { /* kein Werkzeug nötig */ }
        else if (!g.tools.includes('axe')) return g.items.wood < 3 ? ['wood'] : ['stone'];
        else if (!g.tools.includes('pick')) return g.items.wood < 4 ? ['wood'] : ['stone'];
        else if (!g.tools.includes('spear')) return g.items.wood < 5 ? ['wood'] : g.items.stone < 2 ? ['stone'] : ['fiber'];
        if (g.objects.some((o) => o.kind === 'obsidian') && !g.tools.includes('glass')) return g.items.obsidian < 4 ? ['obsidian'] : g.items.wood < 4 ? ['wood'] : ['fiber'];
        if (!boat) return g.items.wood < 10 ? ['wood'] : g.items.fiber < 4 ? ['fiber'] : [];
        if (boat.leak) return g.items.wood < 10 ? ['wood'] : [];
        return (Object.entries(missing(g, boat)) as [Item, number][]).filter(([i, n]) => g.items[i] < n).map(([i]) => i);
      };
      const kinds: Record<Item, string[]> = { wood: ['palm', 'tree'], stone: ['rock'], fiber: ['fiber', 'thicket'], berry: ['berry'], meat: [], wreck: [], hardwood: ['giant'], obsidian: ['obsidian'], nut: [] };
      const wanted = want();
      const raider = !style.peace && boat && !boat.leak && g.crabs.filter((c) => !c.leaving && !c.guard && c.kind !== 'gold' && (distanceTo(boat, c.x, c.y) < 7 || (c.kind === 'frog' && Math.hypot(c.x - p.x, c.y - p.y) < 6)))
        .sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) - Math.hypot(b.x - p.x, b.y - p.y))[0];
      const bag = task === 'luggage' && g.objects.filter((o) => o.holds === 'luggage').sort((a, b) => Math.hypot(a.tx - p.x, a.ty - p.y) - Math.hypot(b.tx - p.x, b.ty - p.y))[0];
      const prey = (task === 'frogs' || task === 'cab') && g.crabs.filter((c) => !c.leaving).sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) - Math.hypot(b.x - p.x, b.y - p.y))[0];
      // Trampolinpark: hinter den Springpilz stellen, der zwischen uns und dem nächsten Angreifer liegt.
      const guest = task === 'bounce' && g.crabs.filter((c) => !c.leaving && !c.flung).sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) - Math.hypot(b.x - p.x, b.y - p.y))[0];
      const cap = guest && g.objects.filter((o) => o.kind === 'bounce' && o.readyAt <= g.time + 1).map((o) => ({ x: o.tx + 0.5, y: o.ty + 0.5 })).sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) + Math.hypot(a.x - guest.x, a.y - guest.y) - Math.hypot(b.x - p.x, b.y - p.y) - Math.hypot(b.x - guest.x, b.y - guest.y))[0];
      if (guest && cap) { const a = Math.atan2(cap.y - guest.y, cap.x - guest.x); path = route(Math.floor(cap.x + Math.cos(a) * 1.9), Math.floor(cap.y + Math.sin(a) * 1.9), 0); }
      else if (bag && Math.hypot(bag.tx + 0.5 - p.x, bag.ty + 0.5 - p.y) < 1.7) interact(g, w);
      else if (bag) path = route(bag.tx, bag.ty);
      else if (prey) path = route(Math.floor(prey.x), Math.floor(prey.y));
      else if (raider) path = route(Math.floor(raider.x), Math.floor(raider.y));
      // Nachts beim Boot bleiben, wie es ein Mensch auch täte.
      else if (boat && !boat.leak && (task || boat.stage! < boatStages(g).length) && clockAt(w.island.def, g.time).night && distanceTo(boat, p.x, p.y) > 5) path = route(boat.tx + 1, boat.ty + 2, 0);
      else if (!boat && wanted.length === 0) path = route(camp % MAP, Math.floor(camp / MAP), 0);
      else if (boat && (wanted.length === 0 || boat.stage! >= boatStages(g).length)) {
        if (distanceTo(boat, p.x, p.y) < 1.2) interact(g, w);
        else { const c = centerOf(boat); path = route(Math.floor(c.x), boat.ty + 2, 0); }
      } else if (ready() && clockAt(w.island.def, g.time).night && depthAt(g, w, p.x, p.y) > 0.3) {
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
    if (style.peace && g.crabs.some((c) => Math.hypot(c.x - p.x, c.y - p.y) < (clock.night ? 9 : 3))) {
      if (g.time >= fleeAt || !flight.length) { fleeAt = g.time + 0.3; flight = flee(); }
      const at = (i: number) => ({ dx: (i % MAP) + 0.5 - p.x, dy: Math.floor(i / MAP) + 0.5 - p.y });
      while (flight.length && Math.hypot(at(flight[0]).dx, at(flight[0]).dy) < 0.15) flight.shift();
      update(g, w, { ...(flight.length ? at(flight[0]) : { dx: 0, dy: 0 }), swing: false, aim: null }, dt);
      thinkAt = 0;
      continue;
    }
    // Ohne Speer dem Boss ausweichen: Er ist viel langsamer.
    const giant = style.bare && g.crabs.find((c) => c.kind === 'boss' && !c.leaving && Math.hypot(c.x - p.x, c.y - p.y) < 5);
    if (giant) {
      if (g.time >= fleeAt || !flight.length) { fleeAt = g.time + 0.3; flight = flee(); }
      const at = (i: number) => ({ dx: (i % MAP) + 0.5 - p.x, dy: Math.floor(i / MAP) + 0.5 - p.y });
      while (flight.length && Math.hypot(at(flight[0]).dx, at(flight[0]).dy) < 0.15) flight.shift();
      update(g, w, { ...(flight.length ? at(flight[0]) : { dx: 0, dy: 0 }), swing: false, aim: null }, dt);
      thinkAt = 0;
      continue;
    }
    // Holt der Boss am Strand aus, aus dem Kreis laufen.
    const slam = w.island.def.look === 'beach' && g.crabs.find((c) => c.castEnd !== undefined && Math.hypot(c.x - p.x, c.y - p.y) < 3.2);
    if (slam) {
      update(g, w, { dx: p.x - slam.x || 1, dy: p.y - slam.y, swing: false, aim: null, dash: true }, dt);
      thinkAt = 0;
      continue;
    }
    // Berufsverkehr: auf den nächsten zuhalten, der nicht eben erst umgerannt wurde.
    const fare = task === 'cab' && g.ride && g.crabs.filter((c) => !c.leaving && c.hp > 0 && g.time - (c.rammed ?? -9) > 0.5 && depthAt(g, w, c.x, c.y) < 0.8).sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) - Math.hypot(b.x - p.x, b.y - p.y))[0];
    if (fare && Math.hypot(fare.x - p.x, fare.y - p.y) < 6) {
      update(g, w, { dx: fare.x - p.x, dy: fare.y - p.y, swing: false, aim: null }, dt);
      thinkAt = 0;
      if (p.health < 60) eat(g);
      continue;
    }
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
    } else if (crab && crab.d < 2.4 && !style.peace) {
      input.aim = Math.atan2(crab.c.y - p.y, crab.c.x - p.x);
      input.swing = true;
    } else if (path.length) {
      const x = (path[0] % MAP) + 0.5, y = Math.floor(path[0] / MAP) + 0.5;
      if (Math.hypot(x - p.x, y - p.y) < 0.15) path.shift();
      else { input.dx = x - p.x; input.dy = y - p.y; }
    }
    const far = task && task !== 'truce' && g.tools.includes('sling') && g.items.stone > 0 && g.crabs.filter((c) => !c.leaving && Math.hypot(c.x - p.x, c.y - p.y) < 7.5).sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) - Math.hypot(b.x - p.x, b.y - p.y))[0];
    if (task === 'bangs' && g.items.nut > 0) {
      const crowd = g.crabs.filter((c) => !c.leaving && Math.hypot(c.x - p.x, c.y - p.y) < 6).map((c) => ({ c, n: g.crabs.filter((o) => Math.hypot(o.x - c.x, o.y - c.y) < 1.8).length })).sort((a, b) => b.n - a.n)[0];
      if (crowd) input.toss = { x: crowd.c.x, y: crowd.c.y };
    }
    if (far) input.sling = Math.atan2(far.y - p.y, far.x - p.x);
    update(g, w, input, dt);
    log.minHealth = Math.min(log.minHealth, p.health);
    if (boat && boat.stage === 3 && !log.boatAt) log.boatAt = g.time;
  }
  return { ...log, day: clockAt(w.island.def, g.time).day };
}
