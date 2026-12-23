import { board, TAXI, taxiNear } from './taxi';
import { buoyNear } from './dive';
import { BOAT_LEAK, BUILDS, DISH, FIRE, FOOD, HONED, INTERACT_REACH, MAP, OBJECTS, PLAYER, PUPPET, TOOLS, TURRET, UPGRADE, type BuildId, type Cost, type Item, type ToolId } from './balance';
import { seaLevel } from './clock';
import { isLava, tileHeight } from './island';
import { has, PERK, rollOffer } from './perks';
import { fish, shoalNear } from './fishing';
import { GULL, gullNear } from './gull';
import { TREASURE } from './treasure';
import { traderNear, VISIT } from './visits';
import { boatStages, mapChanged, type Building, type Game, type GameEvent, type World } from './state';

const entries = (c: Cost) => Object.entries(c) as [Item, number][];
export const canPay = (g: Game, cost: Cost) => entries(cost).every(([i, n]) => g.items[i] >= n);
const pay = (g: Game, cost: Cost) => entries(cost).forEach(([i, n]) => (g.items[i] -= n));
export const gain = (g: Game, cost: Cost) => entries(cost).forEach(([i, n]) => (g.items[i] += n));

export const covers = (b: Building, tx: number, ty: number) =>
  tx >= b.tx && ty >= b.ty && tx < b.tx + BUILDS[b.kind].w && ty < b.ty + BUILDS[b.kind].h;
export const centerOf = (b: Building) => ({ x: b.tx + BUILDS[b.kind].w / 2, y: b.ty + BUILDS[b.kind].h / 2 });
/** Abstand von einem Punkt zum Rand eines Bauwerks. */
export function distanceTo(b: Building, x: number, y: number): number {
  const { w, h } = BUILDS[b.kind];
  return Math.hypot(Math.max(b.tx - x, 0, x - b.tx - w), Math.max(b.ty - y, 0, y - b.ty - h));
}
export const fullHp = (b: Building) => (b.strong && UPGRADE[b.kind]?.hp) || BUILDS[b.kind].hp;
export const boatOf = (g: Game) => g.buildings.find((b) => b.kind === 'boat');
export const towerOf = (g: Game) => g.buildings.find((b) => b.kind === 'tower');
/** Worauf es die Angreifer außer dem Spieler abgesehen haben. */
export const prizeOf = (g: Game) => boatOf(g) ?? towerOf(g);
export const known = (g: Game, kind: BuildId) => !BUILDS[kind].needsPlan || g.plans.includes(kind);

export type PlaceProblem = 'plan' | 'cost' | 'far' | 'water' | 'blocked' | 'second' | 'many' | 'dolls' | null;

export function placeProblem(g: Game, w: World, kind: BuildId, tx: number, ty: number): PlaceProblem {
  const def = BUILDS[kind];
  if (!known(g, kind)) return 'plan';
  if (kind === 'boat' && boatOf(g)) return 'second';
  if (kind === 'turret' && g.buildings.filter((b) => b.kind === 'turret').length >= TURRET.max) return 'many';
  if (kind === 'puppet' && g.buildings.filter((b) => b.kind === 'puppet').length >= PUPPET.max) return 'dolls';
  if (!canPay(g, def.cost)) return 'cost';
  if (Math.hypot(tx + def.w / 2 - g.player.x, ty + def.h / 2 - g.player.y) > 5) return 'far';
  const sea = seaLevel(w.island.def, g.time);
  for (let y = ty; y < ty + def.h; y++) {
    for (let x = tx; x < tx + def.w; x++) {
      if (x < 0 || y < 0 || x >= MAP || y >= MAP || tileHeight(w.island.heights, x, y) <= sea + 0.05) return 'water';
      if (isLava(w.island, x, y) || g.buildings.some((b) => covers(b, x, y)) || g.objects.some((o) => o.tx === x && o.ty === y)) return 'blocked';
      const touches = (px: number, py: number, r: number) => px > x - r && px < x + 1 + r && py > y - r && py < y + 1 + r;
      if (kind !== 'trap' && kind !== 'gate' && touches(g.player.x, g.player.y, PLAYER.radius)) return 'blocked';
      if (g.crabs.some((c) => touches(c.x, c.y, 0.2))) return 'blocked';
    }
  }
  return null;
}

export function place(g: Game, w: World, kind: BuildId, tx: number, ty: number): GameEvent[] {
  if (g.phase !== 'playing' || placeProblem(g, w, kind, tx, ty)) return [];
  pay(g, BUILDS[kind].cost);
  const b: Building = { id: g.nextId++, kind, tx, ty, hp: BUILDS[kind].hp };
  if (kind === 'boat') Object.assign(b, { stage: 0, stock: {} });
  g.buildings.push(b);
  if (kind === 'fire') g.log.fires++;
  else if (kind !== 'boat' && kind !== 'puppet') g.log.walls++;
  mapChanged(w);
  return [{ type: 'built', ...centerOf(b) }];
}

const honedKey = (tool: ToolId) => (tool === 'glass' ? 'spear' : tool);
export const isHoned = (g: Game, tool: ToolId) => !!g.honed?.includes(honedKey(tool));

/** Stellt ein Werkzeug her. Wer es schon hat, verbessert es. */
export function craft(g: Game, tool: ToolId): GameEvent[] {
  if (g.phase === 'playing' && g.tools.includes(tool)) {
    if (isHoned(g, tool) || !canPay(g, HONED[tool])) return [];
    pay(g, HONED[tool]);
    (g.honed ??= []).push(honedKey(tool));
    return [{ type: 'honed', tool }];
  }
  if (g.phase !== 'playing' || g.tools.includes(tool) || !canPay(g, TOOLS[tool])) return [];
  pay(g, TOOLS[tool]);
  g.tools.push(tool);
  g.log.crafted++;
  return [{ type: 'crafted' }];
}

/** Abreißen gibt die Hälfte zurück. Das Boot lässt sich nicht abreißen. */
export function demolish(g: Game, w: World, tx: number, ty: number): GameEvent[] {
  const b = g.buildings.find((o) => covers(o, tx, ty));
  if (g.phase !== 'playing' || !b || b.kind === 'boat' || b.kind === 'tower' || distanceTo(b, g.player.x, g.player.y) > 5) return [];
  g.buildings = g.buildings.filter((o) => o !== b);
  const back: Cost = {};
  const whole = b.hp / fullHp(b);
  for (const [i, n] of entries(BUILDS[b.kind].cost)) back[i] = Math.floor((n / 2) * whole);
  gain(g, back);
  mapChanged(w);
  return [{ type: 'broken', ...centerOf(b) }, { type: 'gain', ...centerOf(b), items: back }];
}

export const nearFire = (g: Game) =>
  g.buildings.some((b) => b.kind === 'fire' && !b.out && distanceTo(b, g.player.x, g.player.y) < FIRE.range);

/** Wirkt der Grillteller gerade? */
export const fed = (g: Game) => (g.player.fed ?? -1) > g.time;

export function edible(g: Game): 'dish' | 'meat' | 'berry' | null {
  if (g.items.meat >= DISH.meat && g.items.berry >= DISH.berry && !fed(g) && nearFire(g)) return 'dish';
  if (g.items.meat > 0 && nearFire(g)) return 'meat';
  return g.items.berry > 0 ? 'berry' : null;
}

export function eat(g: Game): GameEvent[] {
  const food = edible(g);
  if (g.phase === 'playing' && food === 'dish') {
    g.items.meat -= DISH.meat;
    g.items.berry -= DISH.berry;
    g.log.meat++;
    g.player.fed = g.time + DISH.seconds;
    g.player.hunger = Math.min(100, g.player.hunger + DISH.hunger);
    g.player.health = Math.min(100, g.player.health + DISH.health);
    return [{ type: 'eat', dish: true }];
  }
  if (g.phase !== 'playing' || !food || food === 'dish' || (g.player.hunger > 97 && g.player.health > 97)) return [];
  g.items[food]--;
  if (food === 'meat') g.log.meat++;
  g.player.hunger = Math.min(100, g.player.hunger + FOOD[food].hunger);
  g.player.health = Math.min(100, g.player.health + FOOD[food].health);
  return [{ type: 'eat' }];
}

export type Interaction =
  | { kind: 'chest'; id: number } | { kind: 'deliver'; ready: boolean } | { kind: 'sail' }
  | { kind: 'trade'; cost: Cost; ready: boolean } | { kind: 'feed'; cost: Cost; ready: boolean }
  | { kind: 'taxi'; cost: Cost; ready: boolean } | { kind: 'dive' } | { kind: 'fish' } | { kind: 'reel' }
  | { kind: 'leak'; id: number; cost: Cost; ready: boolean }
  | { kind: 'relight'; id: number; cost: Cost; ready: boolean }
  | { kind: 'repair'; id: number; cost: Cost; ready: boolean };

export const missing = (g: Game, b: Building): Cost => {
  const need = boatStages(g)[b.stage ?? 0] ?? {};
  const rest: Cost = {};
  for (const [i, n] of entries(need)) if (n > (b.stock?.[i] ?? 0)) rest[i] = n - (b.stock?.[i] ?? 0);
  return rest;
};

/** Was die Taste E gerade tun würde. */
export function interaction(g: Game, w: World): Interaction | null {
  const { x, y } = g.player;
  if (g.line) return { kind: 'reel' };
  const chest = g.objects.find((o) => o.kind === 'chest' && Math.hypot(o.tx + 0.5 - x, o.ty + 0.5 - y) < INTERACT_REACH);
  if (chest) return { kind: 'chest', id: chest.id };
  if (traderNear(g) && !g.offer) return { kind: 'trade', cost: VISIT.trade, ready: canPay(g, VISIT.trade) };
  if (buoyNear(g)) return { kind: 'dive' };
  if (gullNear(g)) return { kind: 'feed', cost: GULL.food, ready: canPay(g, GULL.food) };
  const near = g.buildings.filter((b) => distanceTo(b, x, y) < 1.3).sort((a, b) => distanceTo(a, x, y) - distanceTo(b, x, y));
  const boat = near.find((b) => b.kind === 'boat');
  if (boat) {
    if (boat.leak) return { kind: 'leak', id: boat.id, cost: BOAT_LEAK, ready: canPay(g, BOAT_LEAK) };
    if (boat.stage! >= boatStages(g).length) return { kind: 'sail' };
    if (entries(missing(g, boat)).some(([i]) => g.items[i] > 0)) return { kind: 'deliver', ready: true };
  }
  const cold = near.find((b) => b.kind === 'fire' && b.out);
  if (cold && tileHeight(w.island.heights, cold.tx, cold.ty) > seaLevel(w.island.def, g.time)) {
    return { kind: 'relight', id: cold.id, cost: { wood: 2 }, ready: canPay(g, { wood: 2 }) };
  }
  const damaged = near.find((b) => b.hp < fullHp(b) && b.kind !== 'trap');
  if (damaged) {
    const cost: Cost = damaged.kind === 'wall' ? { stone: 1 } : damaged.kind === 'tower' ? { wood: 2, stone: 1 } : { wood: 1 };
    return { kind: 'repair', id: damaged.id, cost, ready: canPay(g, cost) };
  }
  if (taxiNear(g)) return { kind: 'taxi', cost: TAXI.cost, ready: canPay(g, TAXI.cost) };
  if (shoalNear(g, w) >= 0) return { kind: 'fish' };
  return boat ? { kind: 'deliver', ready: false } : null;
}

export function interact(g: Game, w: World): GameEvent[] {
  const act = g.phase === 'playing' ? interaction(g, w) : null;
  if (!act) return [];
  if (act.kind === 'dive') { g.buoy = undefined; return [{ type: 'dive' }]; }
  if (act.kind === 'fish' || act.kind === 'reel') return fish(g, w);
  if (act.kind === 'chest') {
    const chest = g.objects.find((o) => o.id === act.id)!;
    g.objects = g.objects.filter((o) => o !== chest);
    if (chest.holds !== 'parcel' && chest.holds !== 'treasure') g.log.chests++;
    mapChanged(w);
    const spot = { x: chest.tx + 0.5, y: chest.ty + 0.5 };
    if (chest.holds === 'wall' || chest.holds === 'trap') {
      const plan = chest.holds;
      const had = g.plans.includes(plan);
      if (!had) g.plans.push(plan);
      const items: Cost = had ? (plan === 'wall' ? { stone: 12 } : { wood: 8, fiber: 6 }) : (plan === 'wall' ? { stone: 4 } : { wood: 3, fiber: 2 });
      gain(g, items);
      return [{ type: 'plan', plan, known: had }, { type: 'gain', ...spot, items }];
    }
    if (chest.holds === 'parcel') {
      gain(g, VISIT.parcelLoot);
      return [{ type: 'parcel' }, { type: 'gain', ...spot, items: VISIT.parcelLoot }];
    }
    if (chest.holds === 'treasure') {
      gain(g, TREASURE.loot);
      rollOffer(g);
      g.treasures = (g.treasures ?? 0) + 1;
      return [{ type: 'treasure', what: 'open', ...spot }, { type: 'gain', ...spot, items: TREASURE.loot }, { type: 'offer' }];
    }
    if (chest.holds === 'luggage') {
      const m = g.mission!;
      return [{ type: 'luggage', found: ++m.found }];
    }
    const items: Cost = { wood: 8, stone: 6, fiber: 8, berry: 4, ...(g.islandIndex > 0 ? { hardwood: 2 } : {}) };
    gain(g, items);
    return [{ type: 'supplies' }, { type: 'gain', ...spot, items }];
  }
  const boat = boatOf(g);
  if (act.kind === 'sail') {
    g.phase = 'won';
    return [{ type: 'end' }];
  }
  if (act.kind === 'deliver') {
    if (!boat || !act.ready) return [];
    for (const [i, n] of entries(missing(g, boat))) {
      const give = Math.min(n, g.items[i]);
      g.items[i] -= give;
      boat.stock![i] = (boat.stock![i] ?? 0) + give;
    }
    if (entries(missing(g, boat)).length === 0) {
      boat.stage!++;
      boat.stock = {};
      boat.hp = BUILDS.boat.hp;
      return [{ type: 'boatStage', stage: boat.stage! }];
    }
    return [{ type: 'built', ...centerOf(boat) }];
  }
  if (!act.ready) return [];
  if (act.kind === 'taxi') { pay(g, act.cost); return board(g); }
  if (act.kind === 'feed') {
    pay(g, act.cost);
    g.gull!.tame = true;
    return [{ type: 'gull', what: 'tame' }];
  }
  if (act.kind === 'trade') {
    pay(g, act.cost);
    g.trader!.sold = true;
    rollOffer(g);
    return [{ type: 'traded' }, { type: 'offer' }];
  }
  const b = g.buildings.find((o) => o.id === act.id)!;
  pay(g, act.cost);
  if (act.kind === 'relight') b.out = false;
  else if (act.kind === 'leak') {
    b.leak = false;
    b.hp = BUILDS.boat.hp;
    mapChanged(w);
  }
  else b.hp = Math.min(fullHp(b), b.hp + 40 * (has(g, 'tape') ? PERK.repair : 1));
  return [{ type: 'built', ...centerOf(b) }];
}

/** Was die Taste V gerade verstärken würde: das nächste Bauwerk, das noch nicht verstärkt ist. */
export function upgradable(g: Game): { b: Building; cost: Cost; ready: boolean } | null {
  const { x, y } = g.player;
  const b = g.buildings.filter((o) => UPGRADE[o.kind] && !o.strong && !o.out && distanceTo(o, x, y) < 1.3).sort((p, q) => distanceTo(p, x, y) - distanceTo(q, x, y))[0];
  if (!b) return null;
  const { cost } = UPGRADE[b.kind]!;
  return { b, cost, ready: canPay(g, cost) };
}
/** Schäden bleiben beim Verstärken anteilig erhalten. */
export function upgrade(g: Game): GameEvent[] {
  const u = g.phase === 'playing' ? upgradable(g) : null;
  if (!u?.ready) return [];
  pay(g, u.cost);
  const whole = u.b.hp / fullHp(u.b);
  u.b.strong = true;
  u.b.hp = Math.round(fullHp(u.b) * whole);
  return [{ type: 'stronger', ...centerOf(u.b) }];
}

/** Felder mit Bäumen, Felsen und Kisten, dazu Lava. */
export function solidTiles(g: Game, w: World): Set<number> {
  const s = new Set<number>();
  for (const o of g.objects) if (OBJECTS[o.kind].solid) s.add(o.ty * MAP + o.tx);
  if (w.island.def.lava !== undefined) for (let i = 0; i < MAP * MAP; i++) if (isLava(w.island, i % MAP, Math.floor(i / MAP))) s.add(i);
  return s;
}
