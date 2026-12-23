import { beforeEach, describe, expect, test } from 'vitest';
import { BOMB, BUILDS, DISH, PLAYER } from '../src/logic/balance';
import { boatOf, demolish, eat, fed, interact, interaction, place, placeProblem } from '../src/logic/actions';
import { clockAt, seaLevel } from '../src/logic/clock';
import { isLava, tileHeight } from '../src/logic/island';
import { ISLANDS } from '../src/logic/islands';
import { canRush, IDLE, toggleRush, update } from '../src/logic/sim';
import { loadGame, loadProfile, recordEscape, saveGame, toolsFor } from '../src/logic/save';
import { mapChanged, newGame, playedSeconds, type Crab, type Game, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => {
  const events = [];
  for (let t = 0; t < seconds; t += 0.05) events.push(...update(g, w, input, 0.05));
  return events;
};
/** Ohne Krabben und immer gesund, für Tests rund ums Wasser. */
const calm = (seconds: number) => {
  for (let t = 0; t < seconds; t += 0.05) {
    g.crabs = []; g.player.hunger = 100;
    if (g.phase === 'playing' && g.time < 3 * CYCLE - 5) g.player.health = 100;
    update(g, w, IDLE, 0.05);
  }
};
const crab = (x: number, y: number): Crab => ({ id: g.nextId++, kind: 'crab', x, y, hp: 32, biteAt: 0, angle: 0, hurtAt: -9, leaving: false });
const DAY = ISLANDS[0].daySeconds, CYCLE = DAY + ISLANDS[0].nightSeconds;
const NIGHT = DAY + 1;

beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = [];
  mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5;
  g.items = { wood: 200, stone: 200, fiber: 200, berry: 5, meat: 0, wreck: 9, hardwood: 9, obsidian: 9, nut: 0 };
});

test('das Meer steigt nur nachts und bis über den Gipfel', () => {
  const def = w.island.def;
  expect(seaLevel(def, DAY - 1)).toBe(1);
  expect(seaLevel(def, DAY + 30)).toBeCloseTo(1.8);
  expect(seaLevel(def, CYCLE + 1)).toBe(2.6);
  expect(seaLevel(def, 3 * CYCLE)).toBe(11);
  expect(clockAt(def, DAY + 5)).toMatchObject({ day: 0, night: true });
});

test('Axt fällt Bäume schneller', () => {
  const tree = () => ({ id: 1, kind: 'tree' as const, tx: 41, ty: 40, hits: 0, readyAt: 0, look: 0 });
  const swings = () => { g.objects = [tree()]; mapChanged(w); const t = g.time; while (g.objects.length) run(0.05, { dx: 0, dy: 0, swing: true, aim: 0 }); return g.time - t; };
  const bare = swings();
  g.tools.push('axe');
  expect(swings()).toBeLessThan(bare * 0.65);
  expect(g.items.wood).toBe(212);
});

test('im tiefen Wasser schwimmt man langsam und verliert Leben, bleibt aber beweglich', () => {
  g.player.x = 3; g.player.y = 40;
  run(2, { dx: 1, dy: 0, swing: false, aim: null });
  expect(g.player.x).toBeCloseTo(3 + 2 * PLAYER.speed * PLAYER.swimFactor, 0);
  expect(g.player.health).toBeLessThan(93);
});

test('nichts bauen auf sich selbst, auf Krabben, im Wasser oder ohne Bauplan; Tor geht', () => {
  expect(placeProblem(g, w, 'palisade', 40, 40)).toBe('blocked');
  expect(placeProblem(g, w, 'gate', 40, 40)).toBeNull();
  g.crabs.push(crab(42.5, 40.5));
  expect(placeProblem(g, w, 'palisade', 42, 40)).toBe('blocked');
  expect(placeProblem(g, w, 'wall', 43, 40)).toBe('plan');
  g.items.wood = 1;
  expect(placeProblem(g, w, 'palisade', 43, 41)).toBe('cost');
  g.items.wood = 50;
  g.player.x = 2.5;
  expect(placeProblem(g, w, 'palisade', 4, 40)).toBe('water');
});

test('Mauern halten den Spieler auf, das Tor lässt ihn durch', () => {
  place(g, w, 'palisade', 42, 40);
  run(2, { dx: 1, dy: 0, swing: false, aim: null });
  expect(g.player.x).toBeLessThanOrEqual(42 - PLAYER.radius + 0.01);
  demolish(g, w, 42, 40);
  place(g, w, 'gate', 42, 40);
  run(1, { dx: 1, dy: 0, swing: false, aim: null });
  expect(g.player.x).toBeGreaterThan(43);
});

test('eingemauert: Krabben brechen durch und beißen', () => {
  g.time = NIGHT;
  g.spawned = 99;
  for (const [x, y] of [[39, 39], [40, 39], [41, 39], [39, 40], [41, 40], [39, 41], [40, 41], [41, 41]]) place(g, w, 'palisade', x, y);
  expect(g.buildings).toHaveLength(8);
  g.crabs = [crab(45.5, 40.5), crab(46.5, 40.5)];
  const events = run(15);
  expect(g.buildings.length).toBeLessThan(8);
  expect(events.some((e) => e.type === 'hurt')).toBe(true);
});

test('zerbissenes Boot bekommt ein Leck, behält aber alle Teile und lässt sich flicken', () => {
  place(g, w, 'boat', 42, 40);
  g.player.x = 41.6;
  g.items = { wood: 40, stone: 10, fiber: 5, berry: 0, meat: 0, wreck: 1, hardwood: 0, obsidian: 0, nut: 0 };
  expect(interact(g, w)).toEqual([{ type: 'boatStage', stage: 1 }]);
  g.items.wood = 5;
  interact(g, w);
  expect(boatOf(g)!.stock).toEqual({ wood: 5, stone: 0, wreck: 1 });
  g.player.x = 30; g.time = NIGHT; g.spawned = 99;
  boatOf(g)!.hp = 5;
  g.crabs = [crab(45.4, 41)];
  const events = run(1);
  expect(events.some((e) => e.type === 'boatDamaged')).toBe(true);
  expect(boatOf(g)).toMatchObject({ stage: 1, stock: { wood: 5 }, leak: true });
  g.player.x = 41.6; g.items.wood = 10;
  interact(g, w);
  expect(boatOf(g)).toMatchObject({ leak: false, hp: BUILDS.boat.hp });
});

test('nach jeder Nacht liegen genug Wrackteile am Ufer, auch wenn welche verloren gingen', () => {
  g.items.wreck = 0;
  g.time = CYCLE - 1;
  calm(2);
  expect(g.drops.filter((d) => d.item === 'wreck')).toHaveLength(4);
  g.time = 2 * CYCLE - 1;
  calm(2);
  expect(g.drops.filter((d) => d.item === 'wreck')).toHaveLength(9);
  const sea = seaLevel(w.island.def, g.time);
  for (const d of g.drops) expect(tileHeight(w.island.heights, Math.floor(d.x), Math.floor(d.y))).toBeGreaterThan(sea);
});

test('fertiges Boot: E segelt los und gewinnt', () => {
  place(g, w, 'boat', 42, 40);
  g.player.x = 41.6;
  interact(g, w); interact(g, w); interact(g, w);
  expect(interaction(g, w)).toEqual({ kind: 'sail' });
  interact(g, w);
  expect(g.phase).toBe('won');
});

test('Feuer geht unter Wasser aus; Fleisch isst man nur am Feuer', () => {
  g.items.berry = 0; g.items.meat = 1; g.player.hunger = 20;
  expect(eat(g)).toEqual([]);
  place(g, w, 'fire', 42, 40);
  expect(eat(g)).toEqual([{ type: 'eat' }]);
  g.time = 2 * CYCLE + DAY - 5;
  while (!g.buildings[0].out && g.time < 3 * CYCLE - 7) calm(1);
  expect(g.buildings[0].out).toBe(true);
  expect(seaLevel(w.island.def, g.time)).toBeGreaterThan(tileHeight(w.island.heights, 42, 40));
});

test('ohne Boot geht man in der dritten Nacht unter', () => {
  g.time = 2 * CYCLE + DAY - 5;
  calm(115);
  expect(g).toMatchObject({ phase: 'lost', cause: 'flood' });
});

test('am Morgen verschwinden die Krabben', () => {
  const heal = (s: number) => { for (let i = 0; i < s; i++) { g.player.health = 100; run(1); } };
  g.time = DAY + 20;
  heal(30);
  expect(g.kills + g.crabs.length).toBeGreaterThan(0);
  heal(60);
  expect(g.crabs.filter((c) => !c.guard)).toHaveLength(0);
});

test('Spielstand übersteht Speichern; Defektes wird ignoriert', () => {
  const data = new Map<string, string>();
  const store = { getItem: (k: string) => data.get(k) ?? null, setItem: (k: string, v: string) => void data.set(k, v), removeItem: (k: string) => void data.delete(k) };
  saveGame(store, g);
  const back = loadGame(store)!;
  expect(back.game).toEqual(g);
  expect(back.world.island.heights).toEqual(w.island.heights);
  data.set([...data.keys()][0], '{"phase":"playing","islandIndex":0}');
  expect(loadGame(store)).toBeNull();
  data.set([...data.keys()][0], 'kaputt');
  expect(loadGame(store)).toBeNull();
});

const shooter = (x: number, y: number): Crab => ({ ...crab(x, y), kind: 'frog', hp: 26 });

test('Frosch warnt, spuckt und trifft; eine Palisade fängt die Spucke ab', () => {
  g.time = NIGHT; g.spawned = 99;
  g.crabs = [shooter(45, 40.5)];
  expect(run(0.5).some((e) => e.type === 'spit')).toBe(false);
  const events = run(1.6);
  expect(events.filter((e) => e.type === 'spit')).toHaveLength(1);
  expect(g.player.health).toBeLessThan(95);
  const health = g.player.health;
  place(g, w, 'palisade', 42, 40);
  run(2.6);
  expect(g.player.health).toBeGreaterThanOrEqual(health);
  expect(g.buildings[0].hp).toBeLessThan(80);
});

test('Froschspucke kann ein Boot leckschlagen, ohne es zu zerstören', () => {
  place(g, w, 'boat', 42, 40);
  g.player.x = 30; g.time = NIGHT; g.spawned = 99;
  boatOf(g)!.hp = 3;
  g.crabs = [shooter(47, 41)];
  run(2.5);
  expect(boatOf(g)).toMatchObject({ leak: true, hp: 0 });
});

test('Schleuder kostet einen Stein, trifft auf Entfernung und fliegt über eigene Mauern', () => {
  const shoot = { dx: 0, dy: 0, swing: false, aim: null, sling: 0 };
  g.time = NIGHT; g.spawned = 99;
  g.crabs = [crab(46.5, 40.5)];
  place(g, w, 'palisade', 42, 40);
  update(g, w, shoot, 0.05);
  expect(g.shots).toHaveLength(0);
  g.tools.push('sling');
  update(g, w, shoot, 0.05);
  run(0.8);
  expect(g.items.stone).toBe(199);
  expect(g.crabs[0].hp).toBe(14);
});

test('Urwaldriesen fallen nur mit Axt', () => {
  g.items.hardwood = 0;
  g.objects = [{ id: 1, kind: 'giant', tx: 41, ty: 40, hits: 0, readyAt: 0, look: 0 }];
  mapChanged(w);
  const chop = { dx: 0, dy: 0, swing: true, aim: 0 };
  expect(run(4, chop).some((e) => e.type === 'needTool' && e.tool === 'axe')).toBe(true);
  expect(g.objects).toHaveLength(1);
  g.tools.push('axe');
  run(4, chop);
  expect(g.items.hardwood).toBe(4);
});

test('nach der Flucht kommt das Werkzeug mit, das Material nicht; der Strand beginnt wieder leer', () => {
  const p = loadProfile(null);
  g.tools = ['axe', 'spear']; g.time = 600;
  recordEscape(p, g);
  expect(p).toMatchObject({ reached: 1, escapes: 1, bestSeconds: 600, tools: ['axe', 'spear'] });
  const next = newGame(1, 5, p.plans, toolsFor(p, 1)).game;
  expect(next.tools).toEqual(['axe', 'spear']);
  expect(next.items.wood).toBe(0);
  next.tools.push('sling');
  expect(p.tools).toEqual(['axe', 'spear']);
  expect(toolsFor(p, 0)).toEqual([]);
});

test('Spielstände und Profile aus der ersten Version laden weiter', () => {
  const old = JSON.parse(JSON.stringify({ ...g, crabs: [{ ...crab(45, 40), kind: undefined }] }));
  delete old.shots; delete old.slungAt; delete old.items.hardwood; delete old.items.obsidian; delete old.bombs; delete old.nextBombAt;
  const store = (value: unknown) => ({ getItem: () => JSON.stringify(value), setItem: () => {}, removeItem: () => {} });
  const back = loadGame(store(old))!.game;
  expect(back).toMatchObject({ shots: [], bombs: [], items: { hardwood: 0, obsidian: 0, nut: 0 } });
  expect(back.crabs[0].kind).toBe('crab');
  expect(loadProfile(store({ plans: ['wall'], escapes: 2, bestSeconds: 700, muted: false }))).toMatchObject({ reached: 1, tools: [] });
});

describe('Vulkan', () => {
  beforeEach(() => {
    ({ game: g, world: w } = newGame(2, 42));
    g.objects = [];
    mapChanged(w);
    g.player.x = 40.5; g.player.y = 58.5;
    g.items.wood = 50;
  });

  test('Lava ist gesperrt: man läuft nicht hinein und baut nicht darauf', () => {
    expect(isLava(w.island, 40, 40)).toBe(true);
    run(12, { dx: 0, dy: -1, swing: false, aim: null });
    expect(isLava(w.island, Math.floor(g.player.x), Math.floor(g.player.y))).toBe(false);
    let y = Math.floor(g.player.y);
    while (!isLava(w.island, 40, y)) y--;
    expect(placeProblem(g, w, 'palisade', 40, y)).toBe('blocked');
  });

  test('Lavabrocken warnt vorher, trifft nur im Umkreis und schadet Bauwerken', () => {
    place(g, w, 'palisade', 42, 58);
    g.nextBombAt = 1e9;
    g.bombs = [{ id: 1, x: 41.4, y: 58.5, at: 1.9 }, { id: 2, x: 60, y: 60, at: 1.9 }];
    run(1.8);
    expect(g.player.health).toBe(100);
    run(0.2);
    expect(g.player.health).toBeLessThan(84);
    expect(g.player.health).toBeGreaterThan(80);
    expect(g.buildings[0].hp).toBe(80 - BOMB.build);
    expect(g.bombs).toHaveLength(0);
  });

  test('Obsidian aus Brocken lässt ringsum Platz und mauert nie ein', () => {
    for (let i = 0; i < 400; i++) {
      g.nextBombAt = 1e9; g.player.health = 100;
      g.bombs = [{ id: 1, x: 36 + (i * 7) % 10, y: 54 + (i * 3) % 9, at: 0 }];
      update(g, w, IDLE, 0.01);
    }
    expect(g.objects.length).toBeGreaterThan(3);
    for (const a of g.objects) for (const b of g.objects) if (a !== b) expect(Math.max(Math.abs(a.tx - b.tx), Math.abs(a.ty - b.ty))).toBeGreaterThan(1);
  });

  test('wer ausweicht, bleibt unverletzt', () => {
    g.nextBombAt = 0.05;
    update(g, w, IDLE, 0.05);
    expect(g.bombs.length).toBeGreaterThanOrEqual(2);
    g.bombs = g.bombs.slice(0, 1);
    g.nextBombAt = 1e9;
    run(1, { dx: 1, dy: 0, swing: false, aim: null });
    run(1.5);
    expect(g.player.health).toBe(100);
  });

  test('Panzerkrabbe reißt Palisaden ein und braucht mit dem Obsidianspeer drei Treffer', () => {
    g.nextBombAt = 1e9; g.time = ISLANDS[2].daySeconds + 1; g.spawned = 99;
    g.player.x = 40.5;
    g.tools = ['glass'];
    g.crabs = [{ ...crab(42.2, 58.5), kind: 'brute', hp: 95 }];
    let hits = 0;
    while (g.crabs.length && hits < 9) hits += run(0.05, { dx: 0, dy: 0, swing: true, aim: 0 }).filter((e) => e.type === 'hit').length;
    expect(hits).toBe(3);
  });

  test('vom Vulkan aus erreicht man das Festland', () => {
    const p = loadProfile(null);
    recordEscape(p, g);
    expect(p).toMatchObject({ reached: 2, finished: 1 });
  });
});

describe('kein Leerlauf', () => {
  test('N ruft die Flut: Der Tag läuft im Zeitraffer, zählt aber nicht als Spielzeit; noch einmal N hält an', () => {
    g.time = 10;
    expect(toggleRush(g, w)).toBe(true);
    run(1);
    const reached = g.time;
    expect(reached).toBeGreaterThan(30);
    expect(playedSeconds(g)).toBeCloseTo(11, 0);
    expect(toggleRush(g, w)).toBe(false);
    run(1);
    expect(g.time).toBeCloseTo(reached + 1, 1);
    toggleRush(g, w);
    const events = run(6);
    expect(events.filter((e) => e.type === 'night')).toHaveLength(1);
    expect(g.rush).toBe(false);
    expect(g.time).toBeLessThan(DAY + 6);
    expect(canRush(g, w)).toBe(false);
  });

  test('am letzten Tag lässt sich die Flut nicht rufen', () => {
    g.time = 2 * CYCLE + 5;
    expect(toggleRush(g, w)).toBe(false);
  });

  test('sind alle Angreifer besiegt, kommt der Morgen früher; solange einer lebt, nicht', () => {
    g.time = NIGHT + 32; g.spawned = 99; g.items.wreck = 0;
    g.crabs = [crab(70, 40)];
    run(1);
    expect(g.time).toBeCloseTo(NIGHT + 33, 0);
    g.crabs = [];
    const events = run(3);
    expect(events.map((e) => e.type)).toEqual(expect.arrayContaining(['cleared', 'day', 'wreck']));
    expect(events.filter((e) => e.type === 'cleared')).toHaveLength(1);
    expect(g.rush).toBe(false);
    expect(seaLevel(w.island.def, g.time)).toBe(2.6);
  });

  test('alte Spielstände landen an der gleichen Stelle des kürzeren Ablaufs', () => {
    const { skipped: _s, ...old } = JSON.parse(JSON.stringify(g));
    const load = (time: number) => clockAt(w.island.def, loadGame({ getItem: () => JSON.stringify({ ...old, time }), setItem: () => {}, removeItem: () => {} })!.game.time);
    expect(load(90)).toMatchObject({ day: 0, night: false, progress: 0.5 });
    expect(load(270 + 180 + 45)).toMatchObject({ day: 1, night: true, progress: 0.5 });
  });
});

test('Am Feuer wird aus Fleisch und Beeren ein Grillteller, der eine Weile stärker macht', () => {
  place(g, w, 'fire', 42, 40);
  Object.assign(g.items, { meat: 2, berry: 3 });
  g.player.hunger = 100; g.player.health = 100;
  expect(eat(g)).toEqual([{ type: 'eat', dish: true }]);
  expect([g.items.meat, g.items.berry, fed(g)]).toEqual([1, 1, true]);
  g.time += DISH.seconds + 1;
  expect(fed(g)).toBe(false);
});
