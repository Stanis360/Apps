import { MAP, type BuildId, type Item, type ToolId } from './balance';
import { towerOf } from './actions';
import { clockAt, totalSeconds } from './clock';
import { tileHeight } from './island';
import { ISLANDS, type ChestContent, type IslandDef } from './islands';
import { mapChanged, newGame, type Game, type GameEvent, type LossCause, type World } from './state';

/** 0 leicht, 1 mittel, 2 schwer. */
export type Level = 0 | 1 | 2;
export const LEVELS: Level[] = [0, 1, 2];
export type MissionId = 'light' | 'rush' | 'truce' | 'luggage' | 'frogs' | 'gems' | 'chiefs';

/** Laufende Mission. Steht im Spielstand. */
export interface Mission {
  id: MissionId;
  level: Level;
  /** Wie viele Koffer, Siege oder Obsidian nötig sind. 0, wenn nur das Ende der letzten Nacht zählt. */
  need: number;
  /** Schon gefundene Koffer oder besiegte Bosse. */
  found: number;
  def: IslandDef;
}

interface Plan {
  id: MissionId;
  /** Landschaft. Die Mission ist frei, sobald man diese Insel in der Geschichte erreicht hat. */
  island: number;
  /** Fester Startwert: Die Insel sieht jedes Mal gleich aus. */
  seed: number;
  tools: ToolId[];
  plans: BuildId[];
  items: Partial<Record<Item, number>>;
  need?: [number, number, number];
  def: (level: Level) => Partial<IslandDef>;
}

/** Koffer gleichmäßig von unten nach oben verteilt: Die untersten holt schon die erste Flut. */
const suitcases = (n: number, top: number): IslandDef['chests'] =>
  Array.from({ length: n }, (_, i): [number, number, ChestContent] => [1.5 + (i / n) * (top - 1.5), 1.5 + ((i + 1) / n) * (top - 1.5), 'luggage']);

export const MISSIONS: Plan[] = [
  {
    id: 'light', island: 0, seed: 4711, tools: ['axe', 'pick', 'spear'], plans: ['wall', 'trap'], items: { wood: 30, stone: 16, fiber: 10, berry: 6 },
    def: (l) => ({
      seaLevels: [1, 2.6, 4.2, 5.6], waves: [[7, 12, 18], [11, 20, 28], [15, 26, 36]][l], frogs: [[0, 0, 0], [0, 3, 5], [2, 5, 8]][l], brutes: [[0, 0, 0], [0, 0, 1], [0, 1, 2]][l], boss: l === 2,
      runners: [[0, 2, 3], [2, 3, 5], [3, 5, 7]][l], hermits: [[0, 0, 2], [0, 2, 4], [1, 3, 5]][l],
      daySeconds: [80, 70, 60][l], nightSeconds: 60, chests: [], wreck: [],
    }),
  },
  {
    id: 'rush', island: 0, seed: 2024, tools: [], plans: [], items: {},
    def: (l) => ({
      seaLevels: [1, 11], waves: [[10], [18], [26]][l], frogs: [0], brutes: [0], daySeconds: [200, 150, 110][l], nightSeconds: 60, chests: [], wreck: [],
      boat: [{ wood: 40, stone: 10 }, { wood: 30, stone: 12 }, { fiber: 30 }],
    }),
  },
  {
    id: 'truce', island: 0, seed: 99, tools: ['axe'], plans: [], items: { berry: 4 },
    def: (l) => ({
      seaLevels: [1, 2.6, 4.2, 5.4].slice(0, l === 2 ? 4 : 3), waves: [[6, 12], [12, 22], [10, 15, 20]][l], frogs: [[0, 0], [0, 0], [0, 0, 0]][l], brutes: [[0, 0], [0, 0], [0, 0, 0]][l],
      daySeconds: [70, 60, 50][l], nightSeconds: 60, chests: [], wreck: [],
    }),
  },
  {
    id: 'luggage', island: 1, seed: 31, tools: ['axe', 'spear', 'sling'], plans: ['trap'], items: { stone: 12, berry: 4 }, need: [9, 12, 14],
    def: (l) => ({
      seaLevels: [1, 2.8, 4.8, 6.6], waves: [[6, 10, 14], [10, 16, 22], [14, 22, 30]][l], frogs: [[2, 3, 5], [3, 6, 8], [5, 9, 12]][l], brutes: [0, 0, 0],
      daySeconds: [50, 35, 25][l], nightSeconds: 50, chests: suitcases(14, 9), wreck: [],
    }),
  },
  {
    id: 'frogs', island: 1, seed: 1234, tools: ['axe', 'spear', 'sling'], plans: ['wall', 'trap'], items: { wood: 24, stone: 40, fiber: 12, berry: 12 }, need: [14, 24, 34],
    def: (l) => ({
      seaLevels: [1, 2.3, 3.9], waves: [[9, 13], [15, 20], [20, 25]][l], frogs: [[6, 9], [10, 14], [13, 17]][l], brutes: [0, 0], daySeconds: [60, 50, 45][l], nightSeconds: 65, chests: [], wreck: [],
    }),
  },
  {
    id: 'gems', island: 2, seed: 808, tools: ['pick', 'spear'], plans: ['wall'], items: { wood: 20, stone: 6, berry: 6 }, need: [36, 54, 72],
    def: (l) => ({
      seaLevels: [1, 2.6, 4.4], waves: [[8, 12], [12, 20], [18, 28]][l], frogs: [[1, 3], [3, 6], [5, 9]][l], brutes: [[0, 1], [1, 3], [2, 6]][l],
      eruptions: [[11, 9], [8, 7], [6, 5]][l], daySeconds: [55, 45, 35][l], nightSeconds: 60, chests: [], wreck: [],
      counts: { ...ISLANDS[2].counts, obsidian: 36 },
    }),
  },
  {
    id: 'chiefs', island: 2, seed: 77, tools: ['axe', 'pick', 'glass', 'sling'], plans: ['wall', 'trap', 'turret'], items: { wood: 40, stone: 34, fiber: 16, berry: 8, meat: 4 }, need: [3, 3, 3],
    def: (l) => ({
      seaLevels: [1, 2.2, 3.4, 4.6], waves: [[4, 6, 8], [8, 11, 14], [11, 14, 17]][l], frogs: [[0, 1, 2], [1, 3, 4], [2, 4, 6]][l], brutes: [[0, 0, 1], [0, 1, 2], [1, 2, 3]][l],
      bosses: ['beach', 'jungle', 'volcano'], bossHp: [0.8, 1, 1.15][l], eruptions: undefined, daySeconds: [45, 35, 25][l], nightSeconds: 70, chests: [], wreck: [],
    }),
  },
];
export const planOf = (id: MissionId) => MISSIONS.find((m) => m.id === id)!;

export function startMission(id: MissionId, level: Level): { game: Game; world: World } {
  const plan = planOf(id), def: IslandDef = { ...ISLANDS[plan.island], boss: false, runners: [], hermits: [], jellies: [], ...plan.def(level) };
  const run = newGame(plan.island, plan.seed, plan.plans, plan.tools, { mission: { id, level, need: plan.need?.[level] ?? 0, found: 0, def } });
  Object.assign(run.game.items, plan.items);
  if (id === 'light') buildTower(run.game, run.world);
  return run;
}

/** Der Leuchtturm steht auf der ebensten hohen Stelle, ringsum ist gerodet. Der Spieler wartet davor. */
function buildTower(g: Game, w: World) {
  const flat = (x: number, y: number) => {
    const h = [-2, 0, 1, 3].flatMap((dx) => [-2, 0, 1, 4].map((dy) => tileHeight(w.island.heights, x + dx, y + dy)));
    return Math.min(...h) - (Math.max(...h) - Math.min(...h));
  };
  let best = { tx: MAP / 2, ty: MAP / 2, score: -Infinity };
  for (let ty = 20; ty < 60; ty++) for (let tx = 20; tx < 60; tx++) {
    const score = flat(tx, ty);
    if (score > best.score) best = { tx, ty, score };
  }
  const { tx, ty } = best;
  g.objects = g.objects.filter((o) => o.tx < tx - 3 || o.tx > tx + 4 || o.ty < ty - 3 || o.ty > ty + 5);
  g.buildings.push({ id: g.nextId++, kind: 'tower', tx, ty, hp: 500 });
  g.player.x = tx + 1;
  g.player.y = ty + 3.4;
  g.player.facing = Math.PI / 2;
  mapChanged(w);
}

/** Wie weit das Ziel ist, für Anzeige und Wertung. */
export function progress(g: Game): number {
  const m = g.mission!;
  return m.id === 'luggage' || m.id === 'chiefs' ? m.found : m.id === 'frogs' ? g.kills : m.id === 'gems' ? g.items.obsidian : 0;
}

/** Läuft am Ende jedes Zeitschritts: Ist die Mission geschafft oder verloren? */
export function judge(g: Game, w: World, out: GameEvent[]) {
  const m = g.mission;
  if (!m || g.phase !== 'playing') return;
  const end = (cause?: LossCause) => {
    g.phase = cause ? 'lost' : 'won';
    g.cause = cause;
    out.push({ type: 'end' });
  };
  const over = g.time >= totalSeconds(w.island.def) - 1e-6;
  if (m.need && progress(g) >= m.need) end();
  else if (m.id === 'light' && !towerOf(g)) end('tower');
  else if (m.id === 'chiefs' && m.found < clockAt(w.island.def, g.time).day) end('chief');
  else if (m.id === 'truce' && g.kills > 0) end('truce');
  else if (m.id === 'luggage' && m.found + g.objects.filter((o) => o.holds === 'luggage').length < m.need) end('luggage');
  else if (over && m.id !== 'rush') end(m.need ? 'time' : undefined);
}
