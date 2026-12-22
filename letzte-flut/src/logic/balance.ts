export type Item = 'wood' | 'stone' | 'fiber' | 'berry' | 'meat' | 'wreck';
export type Cost = Partial<Record<Item, number>>;
export type ToolId = 'axe' | 'pick' | 'spear';
export type BuildId = 'palisade' | 'gate' | 'fire' | 'boat' | 'wall' | 'trap';
export type ObjectKind = 'palm' | 'tree' | 'rock' | 'fiber' | 'berry' | 'chest';

export const MAP = 80;

export const PLAYER = {
  speed: 4.3, wadeFactor: 0.68, swimFactor: 0.5, radius: 0.3,
  swimDamage: 4, hungerPerSecond: 0.3, starveDamage: 1.5,
  restHeal: 0.4, fireHeal: 2.5, swingSeconds: 0.38,
};

/** Ab dieser Wassertiefe schwimmt man, und Bäume und Sträucher werden weggespült. */
export const DEEP = 0.75;
export const REACH = 1.5;
export const INTERACT_REACH = 1.9;

export const TOOLS: Record<ToolId, Cost> = {
  axe: { wood: 3, stone: 2 },
  pick: { wood: 4, stone: 3 },
  spear: { wood: 5, stone: 2, fiber: 3 },
};
export const DAMAGE = { fist: 7, axe: 11, spear: 19, spearReach: 2.2 };

export interface BuildDef { cost: Cost; hp: number; w: number; h: number; needsPlan?: boolean }
export const BUILDS: Record<BuildId, BuildDef> = {
  palisade: { cost: { wood: 2 }, hp: 80, w: 1, h: 1 },
  gate: { cost: { wood: 4, fiber: 1 }, hp: 100, w: 1, h: 1 },
  fire: { cost: { wood: 5, stone: 3 }, hp: 60, w: 1, h: 1 },
  boat: { cost: { wood: 10, fiber: 4 }, hp: 220, w: 3, h: 2 },
  wall: { cost: { stone: 4 }, hp: 240, w: 1, h: 1, needsPlan: true },
  trap: { cost: { wood: 3, fiber: 2 }, hp: 8, w: 1, h: 1, needsPlan: true },
};
export const BUILD_ORDER: BuildId[] = ['palisade', 'gate', 'fire', 'boat', 'wall', 'trap'];
export const TOOL_ORDER: ToolId[] = ['axe', 'pick', 'spear'];

export const BOAT_STAGES: Cost[] = [
  { wood: 40, stone: 10 },
  { wood: 30, stone: 12, wreck: 3 },
  { fiber: 36, wreck: 4 },
];
/** Wrackteile, die nach jeder Nacht insgesamt angespült sein sollen. So dauert die Flucht bis Tag 3. */
export const WRECK_TOTAL = [4, 9];
export const BOAT_LEAK: Cost = { wood: 10 };

/** Treffer bis zum Abbau ohne und mit Werkzeug, dazu der Ertrag. */
export const OBJECTS: Record<ObjectKind, { hits: number; tool?: ToolId; toolHits?: number; gives: Cost; solid: boolean }> = {
  palm: { hits: 5, tool: 'axe', toolHits: 2, gives: { wood: 4 }, solid: true },
  tree: { hits: 6, tool: 'axe', toolHits: 3, gives: { wood: 6 }, solid: true },
  rock: { hits: 6, tool: 'pick', toolHits: 3, gives: { stone: 4 }, solid: true },
  fiber: { hits: 1, gives: { fiber: 2 }, solid: false },
  berry: { hits: 1, gives: { berry: 3 }, solid: false },
  chest: { hits: 1, gives: {}, solid: true },
};
export const BERRY_REGROW = 100;

export const FOOD = {
  berry: { hunger: 12, health: 3 },
  meat: { hunger: 38, health: 12 },
};

export const CRAB = {
  hp: 32, speed: 2.1, radius: 0.36, biteSeconds: 1, bitePlayer: 8, biteBuild: 7,
  fireRange: 3.2, fireSlow: 0.55, meatChance: 0.6,
};
export const FIRE = { range: 3.4 };
export const TRAP = { damage: 24, cooldown: 0.9 };
