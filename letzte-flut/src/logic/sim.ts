import { BERRY_REGROW, BOMB, BRUTE, CRAB, DAMAGE, DEEP, FROG, MAP, OBJECTS, PLAYER, REACH, SLING, TRAP, type Cost } from './balance';
import { boatOf, centerOf, covers, distanceTo, gain, nearFire, prizeOf } from './actions';
import { clockAt, seaLevel, totalSeconds, type Clock } from './clock';
import { heightAt, tileHeight } from './island';
import { sinks, type IslandDef } from './islands';
import { judge } from './missions';
import { flowField, tilesOf } from './path';
import { nextRandom } from './rng';
import { boatStages, mapChanged, type Building, type Crab, type CreatureKind, type Game, type GameEvent, type LossCause, type World } from './state';

export interface Input { dx: number; dy: number; swing: boolean; aim: number | null; /** Richtung für einen Steinwurf. */ sling?: number | null }
export const IDLE: Input = { dx: 0, dy: 0, swing: false, aim: null };

const random = (g: Game) => {
  const [v, s] = nextRandom(g.rng);
  g.rng = s;
  return v;
};

export const statsOf = (kind: CreatureKind) => (kind === 'frog' ? FROG : kind === 'brute' ? BRUTE : CRAB);

export const depthAt = (g: Game, w: World, x: number, y: number) => seaLevel(w.island.def, g.time) - heightAt(w.island.heights, x, y);

function hurt(g: Game, amount: number, cause: LossCause, out: GameEvent[]) {
  g.player.health -= amount;
  if (g.player.health <= 0 && g.phase === 'playing') {
    g.player.health = 0;
    g.phase = 'lost';
    g.cause = cause;
    out.push({ type: 'end' });
  }
}

/** Kreis gegen gesperrte Felder, je Achse getrennt, damit man an Mauern entlanggleitet. */
function slide(p: { x: number; y: number }, dx: number, dy: number, r: number, blocked: (tx: number, ty: number) => boolean) {
  const hits = (x: number, y: number) => {
    for (let ty = Math.floor(y - r); ty <= Math.floor(y + r); ty++) {
      for (let tx = Math.floor(x - r); tx <= Math.floor(x + r); tx++) {
        if (!blocked(tx, ty)) continue;
        const nx = Math.max(tx, Math.min(x, tx + 1)), ny = Math.max(ty, Math.min(y, ty + 1));
        if ((x - nx) ** 2 + (y - ny) ** 2 < r * r - 1e-6) return true;
      }
    }
    return false;
  };
  const stuck = hits(p.x, p.y);
  if (stuck || !hits(p.x + dx, p.y)) p.x += dx;
  if (stuck || !hits(p.x, p.y + dy)) p.y += dy;
}

function movePlayer(g: Game, w: World, input: Input, dt: number, out: GameEvent[]) {
  const p = g.player;
  const len = Math.hypot(input.dx, input.dy);
  const depth = depthAt(g, w, p.x, p.y);
  p.moving = len > 0;
  if (len > 0) {
    const factor = depth > DEEP ? PLAYER.swimFactor : depth > 0.1 ? PLAYER.wadeFactor : 1;
    const step = (PLAYER.speed * factor * dt) / len;
    const { solid, barrier } = tilesOf(g, w);
    slide(p, input.dx * step, input.dy * step, PLAYER.radius, (tx, ty) => {
      const b = barrier.get(ty * MAP + tx);
      return solid.has(ty * MAP + tx) || (!!b && b.kind !== 'gate');
    });
    p.x = Math.max(1, Math.min(MAP - 1, p.x));
    p.y = Math.max(1, Math.min(MAP - 1, p.y));
    if (input.aim === null) p.facing = Math.atan2(input.dy, input.dx);
  }
  if (input.aim !== null) p.facing = input.aim;
  if (depth > DEEP) hurt(g, PLAYER.swimDamage * dt, sinks(w.island.def) && clockAt(w.island.def, g.time).day === w.island.def.waves.length - 1 ? 'flood' : 'swim', out);
}

const angleGap = (a: number, b: number) => Math.abs(Math.atan2(Math.sin(a - b), Math.cos(a - b)));

/** Was ein Schlag gerade treffen würde: Krabben zuerst, dann das nächste Objekt. */
export function swingTarget(g: Game) {
  const p = g.player;
  const spear = g.tools.includes('spear') || g.tools.includes('glass');
  const reach = spear ? DAMAGE.spearReach : REACH;
  const inFront = (x: number, y: number, max: number, arc: number) => {
    const d = Math.hypot(x - p.x, y - p.y);
    return d < max && (d < 0.7 || angleGap(Math.atan2(y - p.y, x - p.x), p.facing) < arc);
  };
  const crabs = g.crabs.filter((c) => inFront(c.x, c.y, reach + (c.kind === 'brute' ? BRUTE : CRAB).radius, 1));
  const object = g.objects
    .filter((o) => o.kind !== 'chest' && (o.kind !== 'berry' || o.readyAt <= g.time) && inFront(o.tx + 0.5, o.ty + 0.5, REACH + 0.2, 0.95))
    .sort((a, b) => Math.hypot(a.tx + 0.5 - p.x, a.ty + 0.5 - p.y) - Math.hypot(b.tx + 0.5 - p.x, b.ty + 0.5 - p.y))[0];
  return { crabs, object };
}

function swing(g: Game, w: World, out: GameEvent[]) {
  const p = g.player;
  if (g.time - p.swingAt < PLAYER.swingSeconds) return;
  p.swingAt = g.time;
  out.push({ type: 'swing' });
  const { crabs, object } = swingTarget(g);
  if (crabs.length) {
    const damage = g.tools.includes('glass') ? DAMAGE.glass : g.tools.includes('spear') ? DAMAGE.spear : g.tools.includes('axe') ? DAMAGE.axe : DAMAGE.fist;
    for (const c of crabs) {
      const a = Math.atan2(c.y - p.y, c.x - p.x);
      const push = c.kind === 'brute' ? 0.08 : 0.35;
      c.x += Math.cos(a) * push;
      c.y += Math.sin(a) * push;
      damageCrab(g, c, damage, out);
      out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab' });
    }
    return;
  }
  if (!object) return;
  const def = OBJECTS[object.kind];
  const x = object.tx + 0.5, y = object.ty + 0.5;
  if (def.needsTool && !g.tools.includes(def.tool!)) {
    out.push({ type: 'needTool', tool: def.tool! }, { type: 'hit', x, y, what: object.kind === 'obsidian' ? 'stone' : 'wood' });
    return;
  }
  object.hits++;
  out.push({ type: 'hit', x, y, what: object.kind === 'rock' || object.kind === 'obsidian' ? 'stone' : def.solid ? 'wood' : 'plant' });
  const need = def.tool && g.tools.includes(def.tool) ? def.toolHits! : def.hits;
  if (object.hits < need) return;
  gain(g, def.gives);
  out.push({ type: 'gain', x, y, items: def.gives });
  if (object.kind === 'berry') {
    object.hits = 0;
    object.readyAt = g.time + BERRY_REGROW;
    return;
  }
  if (object.kind === 'palm' || object.kind === 'tree' || object.kind === 'giant') out.push({ type: 'felled', x, y });
  g.objects = g.objects.filter((o) => o !== object);
  mapChanged(w);
}

function damageCrab(g: Game, c: Crab, amount: number, out: GameEvent[], by?: 'sling' | 'traps' | 'bombs') {
  if (c.hp <= 0) return;
  c.hp -= amount;
  c.hurtAt = g.time;
  if (c.hp > 0) return;
  g.kills++;
  if (by) g.log[by]++;
  out.push({ type: 'crabDead', x: c.x, y: c.y, kind: c.kind });
  if (random(g) < statsOf(c.kind).meatChance) g.drops.push({ id: g.nextId++, x: c.x, y: c.y, item: 'meat' });
}

function needs(g: Game, dt: number, out: GameEvent[]) {
  const p = g.player;
  p.hunger = Math.max(0, p.hunger - PLAYER.hungerPerSecond * dt);
  if (p.hunger === 0) hurt(g, PLAYER.starveDamage * dt, 'hunger', out);
  else if (g.time - p.hurtAt > 4) {
    const heal = nearFire(g) ? PLAYER.fireHeal : p.hunger > 50 ? PLAYER.restHeal : 0;
    p.health = Math.min(100, p.health + heal * dt);
  }
  g.drops = g.drops.filter((d) => {
    if (Math.hypot(d.x - p.x, d.y - p.y) > 0.9) return true;
    const items: Cost = { [d.item]: 1 };
    gain(g, items);
    out.push({ type: 'gain', x: d.x, y: d.y, items });
    return false;
  });
}

/** Das Wasser löscht Feuer und spült alles Leichte weg. Mauern und Boot bleiben stehen. */
function flood(g: Game, w: World, out: GameEvent[]) {
  const sea = seaLevel(w.island.def, g.time);
  const depth = (tx: number, ty: number) => sea - tileHeight(w.island.heights, tx, ty);
  const before = g.objects.length;
  g.objects = g.objects.filter((o) => o.kind === 'rock' || o.kind === 'obsidian' ? depth(o.tx, o.ty) < 1.6 : depth(o.tx, o.ty) < DEEP);
  if (g.objects.length !== before) mapChanged(w);
  for (const b of g.buildings) {
    if (b.kind === 'fire' && !b.out && depth(b.tx, b.ty) > 0) {
      b.out = true;
      out.push({ type: 'fireOut' });
    }
  }
}

/** Größte zusammenhängende Fläche, die man ohne Schwimmen erreicht. */
function mainland(g: Game, w: World): Set<number> {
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

/** Morgens liegen Wrackteile am neuen Ufer. Fehlende werden nachgelegt, damit die Flucht immer möglich bleibt. */
function washAshore(g: Game, w: World, out: GameEvent[]) {
  const def = w.island.def, c = clockAt(def, g.time);
  const boat = boatOf(g);
  const used = boat ? boatStages(g).slice(0, boat.stage).reduce((n, s) => n + (s.wreck ?? 0), boat.stock?.wreck ?? 0) : 0;
  g.drops = g.drops.filter((d) => d.item !== 'wreck');
  const count = (def.wreck[c.day - 1] ?? 0) - used - g.items.wreck;
  const sea = seaLevel(def, g.time), { barrier } = tilesOf(g, w), reachable = mainland(g, w);
  const shore: number[] = [];
  for (let i = 0; i < MAP * MAP; i++) {
    const h = tileHeight(w.island.heights, i % MAP, Math.floor(i / MAP));
    if (h > sea + 0.05 && h < sea + 0.45 && reachable.has(i) && !barrier.has(i)) shore.push(i);
  }
  const placed: { x: number; y: number }[] = [];
  for (let gap = 14; shore.length && placed.length < count && gap >= 0; gap -= 2) {
    for (let tries = 0; tries < 80 && placed.length < count; tries++) {
      const i = shore[Math.floor(random(g) * shore.length)];
      const spot = { x: (i % MAP) + 0.5, y: Math.floor(i / MAP) + 0.5 };
      if (placed.every((p) => Math.hypot(p.x - spot.x, p.y - spot.y) >= gap)) placed.push(spot);
    }
  }
  for (const p of placed) g.drops.push({ id: g.nextId++, ...p, item: 'wreck' });
  if (placed.length) out.push({ type: 'wreck', count: placed.length });
}

function spawnCrabs(g: Game, w: World) {
  const def = w.island.def, c = clockAt(def, g.time);
  if (!c.night) {
    g.spawned = 0;
    return;
  }
  const wanted = Math.min(def.waves[c.day], Math.ceil((c.progress / 0.5) * def.waves[c.day]));
  if (g.spawned >= wanted) return;
  const boat = prizeOf(g);
  const target = boat && random(g) < 0.5 ? centerOf(boat) : g.player;
  for (let tries = 0; tries < 60; tries++) {
    const a = random(g) * Math.PI * 2, r = 9 + random(g) * 22;
    const x = target.x + Math.cos(a) * r, y = target.y + Math.sin(a) * r;
    const d = depthAt(g, w, x, y);
    if (x < 1 || y < 1 || x > MAP - 1 || y > MAP - 1 || d < 0.3 || d > 2.2 || Math.hypot(x - g.player.x, y - g.player.y) < 8) continue;
    const n = def.waves[c.day], i = g.spawned;
    // Verteilt die besonderen Angreifer gleichmäßig über die Nacht.
    const due = (count: number, shift: number) => Math.floor(((i + 1) * count + shift) / n) > Math.floor((i * count + shift) / n);
    const kind = due(def.frogs[c.day], 0) ? 'frog' : due(def.brutes[c.day], Math.floor(n / 2)) ? 'brute' : 'crab';
    g.crabs.push({ id: g.nextId++, kind, x, y, hp: statsOf(kind).hp, biteAt: 0, angle: a + Math.PI, hurtAt: -9, leaving: false });
    g.spawned++;
    return;
  }
  // Gerade kein Uferplatz in Reichweite: Die Krabbe kommt beim nächsten Versuch.
}

function moveCrabs(g: Game, w: World, dt: number, out: GameEvent[]) {
  const c0 = clockAt(w.island.def, g.time);
  if (g.crabs.length === 0) return;
  if (!w.field || g.time - w.field.at > 0.4) w.field = { dist: flowField(g, w), at: g.time };
  const field = w.field.dist;
  const { solid, barrier } = tilesOf(g, w);
  const fires = g.buildings.filter((b) => b.kind === 'fire' && !b.out);
  const traps = g.buildings.filter((b) => b.kind === 'trap');
  const p = g.player, prize = prizeOf(g), boat = prize?.leak ? undefined : prize;
  for (const c of g.crabs) {
    const m = c.kind === 'brute' ? BRUTE : CRAB;
    c.leaving = !c0.night;
    let ax = 0, ay = 0;
    const toPlayer = Math.hypot(p.x - c.x, p.y - c.y);
    if (c.leaving) {
      // Morgens zurück ins Meer: dorthin, wo es am steilsten hinuntergeht.
      const h = w.island.heights;
      ax = heightAt(h, c.x - 1, c.y) - heightAt(h, c.x + 1, c.y);
      ay = heightAt(h, c.x, c.y - 1) - heightAt(h, c.x, c.y + 1);
      if (Math.abs(ax) + Math.abs(ay) < 0.01) ax = 1;
    } else {
      const spitAt = c.kind === 'frog' ? spitTarget(g, c, boat) : null;
      const canBite = c.kind !== 'frog' && toPlayer < PLAYER.radius + m.radius + 0.25;
      const tx = Math.floor(c.x), ty = Math.floor(c.y);
      let best = field[ty * MAP + tx] ?? Infinity, goal: [number, number] | null = null;
      for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
        const nx = tx + dx, ny = ty + dy;
        if (nx < 0 || ny < 0 || nx >= MAP || ny >= MAP) continue;
        const d = field[ny * MAP + nx];
        if (d < best) { best = d; goal = [nx, ny]; }
      }
      const wall = goal && barrier.get(goal[1] * MAP + goal[0]);
      const atBoat = boat && distanceTo(boat, c.x, c.y) < m.radius + 0.25 ? boat : undefined;
      const victim = canBite ? null : (wall && !wall.leak && distanceTo(wall, c.x, c.y) < m.radius + 0.25 ? wall : atBoat);
      if (spitAt) {
        c.angle = Math.atan2(spitAt.y - c.y, spitAt.x - c.x);
        if (c.biteAt < g.time - 1) c.biteAt = g.time + FROG.warnSeconds;
        else if (g.time >= c.biteAt) {
          c.biteAt = g.time + FROG.spitSeconds;
          g.shots.push({ id: g.nextId++, from: 'frog', x: c.x, y: c.y, vx: Math.cos(c.angle) * FROG.spitSpeed, vy: Math.sin(c.angle) * FROG.spitSpeed, left: 1.3 });
          out.push({ type: 'spit', x: c.x, y: c.y });
        }
      } else if (canBite || victim) {
        const t = victim ? centerOf(victim) : p;
        c.angle = Math.atan2(t.y - c.y, t.x - c.x);
        if (g.time >= c.biteAt) {
          c.biteAt = g.time + CRAB.biteSeconds;
          if (victim) {
            victim.hp -= m.biteBuild;
            out.push({ type: 'hit', x: c.x, y: c.y, what: victim.kind === 'wall' ? 'stone' : 'wood' });
          } else {
            p.hurtAt = g.time;
            g.log.hits++;
            out.push({ type: 'hurt' });
            hurt(g, m.bitePlayer, 'crab', out);
          }
        }
      } else if (toPlayer < 1.6 && field[ty * MAP + tx] < 3) {
        ax = p.x - c.x; ay = p.y - c.y;
      } else if (goal) {
        ax = goal[0] + 0.5 - c.x; ay = goal[1] + 0.5 - c.y;
      }
    }
    const len = Math.hypot(ax, ay);
    if (len > 0) {
      const slow = fires.some((f) => distanceTo(f, c.x, c.y) < CRAB.fireRange) ? m.fireSlow : 1;
      const v = ((c.kind === 'frog' ? FROG.speed * hop(g.time, c.id) : m.speed) * slow * (c.leaving ? 1.6 : 1) * dt) / len;
      slide(c, ax * v, ay * v, 0.24, (tx, ty) => solid.has(ty * MAP + tx) || barrier.has(ty * MAP + tx));
      c.angle = Math.atan2(ay, ax);
    }
    for (const o of g.crabs) {
      if (o === c) continue;
      const dx = c.x - o.x, dy = c.y - o.y, d = Math.hypot(dx, dy);
      if (d > 0.001 && d < CRAB.radius * 2) slide(c, (dx / d) * dt, (dy / d) * dt, 0.24, (tx, ty) => solid.has(ty * MAP + tx) || barrier.has(ty * MAP + tx));
    }
    for (const t of traps) {
      if (t.hp <= 0 || (t.readyAt ?? 0) > g.time || !covers(t, Math.floor(c.x), Math.floor(c.y))) continue;
      t.hp--;
      t.readyAt = g.time + TRAP.cooldown;
      damageCrab(g, c, TRAP.damage, out, 'traps');
      out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab' });
    }
  }
  g.crabs = g.crabs.filter((c) => c.hp > 0 && !(c.leaving && depthAt(g, w, c.x, c.y) > 0.9));
}

/** Frösche springen: kurz sitzen, dann ein Satz. Im Mittel bleibt das Tempo gleich. */
export const hop = (time: number, id: number) => Math.max(0, Math.sin(time * 7 + id)) * Math.PI;

/** Wen ein Frosch von hier aus anspuckt: den Spieler zuerst, sonst das Boot. */
function spitTarget(g: Game, c: Crab, boat?: Building): { x: number; y: number } | null {
  if (Math.hypot(g.player.x - c.x, g.player.y - c.y) < FROG.rangePlayer) return g.player;
  return boat && distanceTo(boat, c.x, c.y) < FROG.rangeBoat ? centerOf(boat) : null;
}

function sling(g: Game, angle: number, out: GameEvent[]) {
  if (!g.tools.includes('sling') || g.items.stone < 1 || g.time - g.slungAt < SLING.seconds) return;
  g.slungAt = g.time;
  g.items.stone--;
  g.shots.push({ id: g.nextId++, from: 'player', x: g.player.x, y: g.player.y, vx: Math.cos(angle) * SLING.speed, vy: Math.sin(angle) * SLING.speed, left: SLING.range / SLING.speed });
  out.push({ type: 'sling' });
}

/** Eigene Steine fliegen über Bauwerke hinweg, Froschspucke bleibt an ihnen hängen. */
function moveShots(g: Game, w: World, dt: number, out: GameEvent[]) {
  if (!g.shots.length) return;
  const { solid, barrier } = tilesOf(g, w);
  g.shots = g.shots.filter((s) => {
    s.left -= dt;
    s.x += s.vx * dt;
    s.y += s.vy * dt;
    const tile = Math.floor(s.y) * MAP + Math.floor(s.x);
    if (s.from === 'player') {
      const c = g.crabs.find((o) => o.hp > 0 && Math.hypot(o.x - s.x, o.y - s.y) < 0.55);
      if (c) {
        damageCrab(g, c, SLING.damage, out, 'sling');
        out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab' });
        return false;
      }
      if (solid.has(tile)) out.push({ type: 'hit', x: s.x, y: s.y, what: 'stone' });
      return s.left > 0 && !solid.has(tile);
    }
    const p = g.player, b = barrier.get(tile);
    if (Math.hypot(p.x - s.x, p.y - s.y) < 0.45) {
      p.hurtAt = g.time;
      g.log.hits++;
      out.push({ type: 'hurt' }, { type: 'splat', x: s.x, y: s.y });
      hurt(g, FROG.spitPlayer, 'crab', out);
      return false;
    }
    if (b && !b.leak) b.hp -= FROG.spitBuild;
    if (b || solid.has(tile) || s.left <= 0) {
      out.push({ type: 'splat', x: s.x, y: s.y });
      return false;
    }
    return true;
  });
}

/** Der Vulkan schleudert Brocken in die Nähe des Spielers. Wo sie landen, bleibt manchmal Obsidian liegen. */
function erupt(g: Game, w: World, out: GameEvent[]) {
  const def = w.island.def;
  if (!def.eruptions) return;
  const day = clockAt(def, g.time).day;
  if (g.time >= g.nextBombAt) {
    g.nextBombAt = g.time + def.eruptions[day] * (0.8 + random(g) * 0.4);
    out.push({ type: 'rumble' });
    for (let i = 0; i < 2 + Math.floor(day / 2); i++) {
      const a = random(g) * Math.PI * 2, r = i === 0 ? random(g) : 1.5 + random(g) * BOMB.spread;
      g.bombs.push({ id: g.nextId++, x: g.player.x + Math.cos(a) * r, y: g.player.y + Math.sin(a) * r, at: g.time + BOMB.warnSeconds + i * 0.35 });
    }
  }
  g.bombs = g.bombs.filter((b) => {
    if (g.time < b.at) return true;
    const wet = depthAt(g, w, b.x, b.y) > 0.1, near = (x: number, y: number) => Math.hypot(x - b.x, y - b.y) < BOMB.radius;
    out.push({ type: 'impact', x: b.x, y: b.y, wet });
    if (near(g.player.x, g.player.y)) {
      g.player.hurtAt = g.time;
      g.log.hits++;
      out.push({ type: 'hurt' });
      hurt(g, BOMB.player, 'lava', out);
    }
    for (const c of g.crabs) if (near(c.x, c.y)) damageCrab(g, c, BOMB.creature, out, 'bombs');
    for (const q of g.buildings) if (!q.leak && q.kind !== 'trap' && distanceTo(q, b.x, b.y) < BOMB.radius * 0.6) q.hp -= BOMB.build;
    const tx = Math.floor(b.x), ty = Math.floor(b.y), { solid } = tilesOf(g, w);
    // Ringsum muss ein Feld frei bleiben, sonst mauern die Brocken den Spieler ein.
    let taken = [g.player, ...g.crabs].some((q) => Math.hypot(q.x - tx - 0.5, q.y - ty - 0.5) < 1.1) || g.objects.some((o) => o.tx === tx && o.ty === ty);
    for (let y = ty - 1; y <= ty + 1; y++) for (let x = tx - 1; x <= tx + 1; x++) if (solid.has(y * MAP + x) || g.buildings.some((q) => covers(q, x, y))) taken = true;
    if (!wet && !taken && random(g) < BOMB.obsidianChance) {
      g.objects.push({ id: g.nextId++, kind: 'obsidian', tx, ty, hits: 0, readyAt: 0, look: random(g) });
      mapChanged(w);
    }
    return false;
  });
}

/** Zerstörtes wegräumen. Das Boot geht nie verloren, es muss nur geflickt werden. */
function wreckage(g: Game, w: World, out: GameEvent[]) {
  for (const b of g.buildings) {
    if (b.hp > 0) continue;
    if (b.kind === 'boat') {
      if (b.leak) continue;
      b.leak = true;
      g.log.leaks++;
      b.hp = 0;
      w.field = undefined;
      out.push({ type: 'boatDamaged' });
    } else out.push({ type: 'broken', ...centerOf(b) });
  }
  const standing = g.buildings.filter((b) => b.hp > 0 || b.kind === 'boat');
  if (standing.length !== g.buildings.length) {
    g.buildings = standing;
    mapChanged(w);
  }
}

/** Kann der Spieler gerade die Flut rufen? Am letzten Tag nicht, wenn die das Ende wäre. */
export const canRush = (g: Game, w: World) => {
  const c = clockAt(w.island.def, g.time);
  return g.phase === 'playing' && !c.night && (c.day < w.island.def.waves.length - 1 || !sinks(w.island.def));
};
/** Ruft die Flut oder nimmt den Ruf zurück. */
export function toggleRush(g: Game, w: World): boolean {
  g.rush = canRush(g, w) && !g.rush;
  return g.rush;
}
/** Zeitraffer gegen Leerlauf: am Tag auf Wunsch, nachts von selbst, sobald alle Angreifer besiegt sind. */
function hurry(g: Game, c: Clock, def: IslandDef, dt: number, out: GameEvent[]) {
  const last = c.day === def.waves.length - 1 && sinks(def);
  if (last || (c.night ? g.spawned < def.waves[c.day] || g.crabs.length > 0 : !g.rush)) return;
  if (c.night && !g.rush) {
    g.rush = true;
    out.push({ type: 'cleared' });
  }
  const extra = Math.max(0, Math.min(dt * (c.night ? 14 : 24), c.secondsLeft - dt));
  g.time += extra;
  g.skipped += extra;
  g.nextBombAt += extra;
}

/** Ein Zeitschritt. Verändert den Zustand und meldet, was passiert ist. */
export function update(g: Game, w: World, input: Input, dt: number): GameEvent[] {
  const out: GameEvent[] = [];
  if (g.phase !== 'playing') return out;
  const def = w.island.def, before = clockAt(def, g.time);
  g.time += dt;
  hurry(g, before, def, dt, out);
  const now = clockAt(def, g.time);
  if (now.night && !before.night) {
    g.rush = false;
    out.push({ type: 'night', index: now.day });
  }
  if (!now.night && before.night) {
    g.rush = false;
    out.push({ type: 'day', index: now.day });
    washAshore(g, w, out);
  }
  movePlayer(g, w, input, dt, out);
  if (input.swing) swing(g, w, out);
  if (input.sling != null) sling(g, input.sling, out);
  g.crabs = g.crabs.filter((c) => c.hp > 0);
  needs(g, dt, out);
  flood(g, w, out);
  spawnCrabs(g, w);
  if (g.phase === 'playing') moveCrabs(g, w, dt, out);
  if (g.phase === 'playing') moveShots(g, w, dt, out);
  if (g.phase === 'playing') erupt(g, w, out);
  wreckage(g, w, out);
  judge(g, w, out);
  if (g.phase === 'playing' && g.time >= totalSeconds(def)) hurt(g, 1000, 'flood', out);
  return out;
}
