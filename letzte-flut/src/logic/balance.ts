export type Item = 'wood' | 'stone' | 'fiber' | 'berry' | 'meat' | 'wreck' | 'hardwood' | 'obsidian' | 'nut';
export type Cost = Partial<Record<Item, number>>;
export type ToolId = 'axe' | 'pick' | 'spear' | 'sling' | 'glass' | 'board';
export type BuildId = 'palisade' | 'gate' | 'fire' | 'boat' | 'wall' | 'trap' | 'tower' | 'turret' | 'puppet';
export type ObjectKind = 'palm' | 'tree' | 'rock' | 'fiber' | 'berry' | 'chest' | 'giant' | 'thicket' | 'obsidian' | 'bounce' | 'sight';

export const MAP = 80;

export const PLAYER = {
  speed: 4.3, wadeFactor: 0.68, swimFactor: 0.5, radius: 0.3,
  swimDamage: 4, hungerPerSecond: 0.3, starveDamage: 1.5,
  /** Ausweichrolle: kurz sehr schnell und unverwundbar. */
  dashSeconds: 0.22, dashFactor: 3.3, dashEvery: 1.3,
  /** Stoß aus der Rolle: So lange nach dem Losrollen reicht der erste Schlag weiter und trifft härter. */
  lungeSeconds: 0.5, lungeFactor: 1.7, lungeReach: 1,
  /** Knapp ausgewichen: So lange ist der nächste Treffer stärker, und so viel. early ist die Nachsicht vor dem Biss. */
  sharpSeconds: 3, sharpFactor: 2, early: 0.28,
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
  sling: { hardwood: 2, fiber: 6 },
  glass: { obsidian: 4, wood: 4, fiber: 4 },
  board: { wood: 10, fiber: 6 },
};
/** Verbessertes Werkzeug: Kosten und Wirkung. Der Grillspieß gilt für Speer und Obsidianspeer. */
export const HONED: Record<ToolId, Cost> = {
  axe: { wood: 8, stone: 8, fiber: 6 },
  pick: { wood: 8, stone: 9, fiber: 4 },
  spear: { wood: 9, stone: 6, fiber: 9 },
  glass: { wood: 9, stone: 6, fiber: 9 },
  sling: { wood: 8, fiber: 12 },
  board: { wood: 6, nut: 2 },
};
export const HONE = { yield: 1.5, burnSeconds: 3, burn: 5, /** Winkel zwischen den drei Steinen. */ spread: 0.2 };
export const DAMAGE = { fist: 7, axe: 11, spear: 19, glass: 32, spearReach: 2.2,
  /** Der dritte Treffer in Folge ist ein Rundumschlag. */
  combo: 3, comboSeconds: 0.85, comboFactor: 1.6, comboPush: 2.4 };

export interface BuildDef { cost: Cost; hp: number; w: number; h: number; needsPlan?: boolean }
export const BUILDS: Record<BuildId, BuildDef> = {
  palisade: { cost: { wood: 2 }, hp: 80, w: 1, h: 1 },
  gate: { cost: { wood: 4, fiber: 1 }, hp: 100, w: 1, h: 1 },
  fire: { cost: { wood: 5, stone: 3 }, hp: 60, w: 1, h: 1 },
  boat: { cost: { wood: 10, fiber: 4 }, hp: 220, w: 3, h: 2 },
  wall: { cost: { stone: 4 }, hp: 240, w: 1, h: 1, needsPlan: true },
  trap: { cost: { wood: 3, fiber: 2 }, hp: 8, w: 1, h: 1, needsPlan: true },
  // Bauplan gibt es für den ersten besiegten Boss.
  turret: { cost: { wood: 8, stone: 6, fiber: 4 }, hp: 110, w: 1, h: 1, needsPlan: true },
  puppet: { cost: { wood: 2, fiber: 5 }, hp: 90, w: 1, h: 1 },
  // Nur in der Mission am Leuchtturm, nicht baubar.
  tower: { cost: {}, hp: 500, w: 2, h: 2, needsPlan: true },
};
/** Verstärken mit V, einmal je Bauwerk: Kosten und was es bringt. */
export const UPGRADE: Partial<Record<BuildId, { cost: Cost; hp: number }>> = {
  palisade: { cost: { wood: 1, fiber: 1 }, hp: 150 },
  gate: { cost: { wood: 2, fiber: 1 }, hp: 180 },
  wall: { cost: { stone: 3 }, hp: 400 },
  fire: { cost: { wood: 3, stone: 3 }, hp: 120 },
  trap: { cost: { wood: 2, stone: 2 }, hp: 16 },
  turret: { cost: { wood: 5, stone: 5 }, hp: 170 },
};
export const STRONG = { fireRange: 1.4, trap: 1.5, turret: 0.65 };
export const BUILD_ORDER: BuildId[] = ['palisade', 'gate', 'fire', 'boat', 'wall', 'trap', 'turret', 'puppet'];
export const TOOL_ORDER: ToolId[] = ['axe', 'pick', 'spear'];
/** Schleuder: verschießt Steine auf Entfernung. */
export const SLING = { damage: 18, speed: 13, range: 9, seconds: 0.65 };

export const BOAT_LEAK: Cost = { wood: 10 };

/** Treffer bis zum Abbau ohne und mit Werkzeug, dazu der Ertrag. */
export const OBJECTS: Record<ObjectKind, { hits: number; tool?: ToolId; toolHits?: number; needsTool?: boolean; gives: Cost; solid: boolean }> = {
  palm: { hits: 5, tool: 'axe', toolHits: 2, gives: { wood: 4 }, solid: true },
  tree: { hits: 6, tool: 'axe', toolHits: 3, gives: { wood: 6 }, solid: true },
  giant: { hits: 7, tool: 'axe', toolHits: 7, needsTool: true, gives: { hardwood: 4, wood: 3 }, solid: true },
  obsidian: { hits: 5, tool: 'pick', toolHits: 5, needsTool: true, gives: { obsidian: 3 }, solid: true },
  thicket: { hits: 4, tool: 'axe', toolHits: 2, gives: { fiber: 3, wood: 1 }, solid: true },
  rock: { hits: 6, tool: 'pick', toolHits: 3, gives: { stone: 4 }, solid: true },
  fiber: { hits: 1, gives: { fiber: 2 }, solid: false },
  berry: { hits: 1, gives: { berry: 3 }, solid: false },
  chest: { hits: 1, gives: {}, solid: true },
  // Springpilz: nur auf der Pilzinsel, lässt sich nicht abbauen.
  bounce: { hits: 1, gives: {}, solid: false },
  // Sehenswürdigkeit: nur fürs Foto, siehe sights.ts.
  sight: { hits: 1, gives: {}, solid: true },
};
export const BERRY_REGROW = 100;

/** Serie: Siege, die dicht aufeinander folgen. Jede Stufe füllt den Wumms ein Stück. */
export const STREAK = { seconds: 3.2, steps: [3, 5, 8, 12, 17, 25], wumms: 0.08 };
/** Nervensägen, ab der zweiten Nacht. Jede hat eine Macke und lässt Beute da. */
export const PEST = { from: 1, most: 3, hp: 2.3, guideReach: 5, guideSpeed: 1.35, towelReach: 4, towelShare: 0.5, lotionRest: 2, lotionHeal: 0.12, twins: 3, wumms: 0.25,
  loot: { wood: 6, stone: 4, fiber: 4, nut: 1 } as Cost };
/** Arschbombe: Der Wumms füllt sich beim Treffen, Ausweichen und Besiegen. Voll geladen springt man in die Menge. */
export const SPLASH = { perDamage: 1 / 380, perKill: 0.035, perDodge: 0.12, seconds: 0.62, radius: 3.1, damage: 52, boss: 75, throwSeconds: 0.32 };
/** Grillteller: am Feuer aus Fleisch und Beeren. Er sättigt und macht eine Weile stark und flink. */
export const DISH = { meat: 1, berry: 2, hunger: 60, health: 22, seconds: 80, damage: 1.25, speed: 1.1 };
export const FOOD = {
  berry: { hunger: 12, health: 3 },
  meat: { hunger: 38, health: 12 },
};

export const CRAB = {
  hp: 32, speed: 2.1, radius: 0.36, biteSeconds: 1, bitePlayer: 8, biteBuild: 7,
  fireRange: 3.2, fireSlow: 0.55, meatChance: 0.6,
};
/** Panzerkrabbe: langsam und zäh, reißt Mauern ein und lässt sich vom Feuer nicht bremsen. */
export const BRUTE = { ...CRAB, hp: 90, speed: 1.4, radius: 0.5, bitePlayer: 13, biteBuild: 22, fireSlow: 1, meatChance: 1 };
/** Flitzkrabbe: klein und schnell, kommt immer zu zweit. */
export const RUNNER = { ...CRAB, hp: 14, speed: 3.5, radius: 0.27, biteSeconds: 0.8, bitePlayer: 4, biteBuild: 3, meatChance: 0.15 };
/** Einsiedlerkrebs: Sein Haus fängt Schläge von vorn ab, bis ein dritter Treffer in Folge oder eine Falle es knackt. */
export const HERMIT = { ...CRAB, hp: 40, speed: 1.65, radius: 0.42, bitePlayer: 9, biteBuild: 10, meatChance: 0.8, shield: 0.2, front: 1.35 };
/** Leuchtqualle: schwebt über Mauern hinweg, wird von Feuer angelockt und entlädt sich nach einer Warnung im Umkreis. */
export const JELLY = { ...CRAB, hp: 24, speed: 1.55, radius: 0.36, meatChance: 0.25, near: 1, lure: 9, charge: 0.95, every: 2.8, zapRadius: 1.65, zapPlayer: 13, zapBuild: 15 };
/** Kugelfisch: bläst sich an Mauern und beim Spieler auf und platzt. Ein Schlag schickt ihn in die Menge zurück. */
export const PUFFER = { ...CRAB, hp: 40, speed: 1.75, radius: 0.36, fireSlow: 0.8, fuse: 1.3, knocked: 0.75, blast: 1.9, player: 17, build: 50, creature: 60, boss: 40, throwSeconds: 0.5, throwSpeed: 9 };
/** Springpilz: wirft den Spieler über Hindernisse und Angreifer zurück ins Weite. */
export const BOUNCE = { reach: 0.55, seconds: 0.5, most: 0.9, factor: 2.6, rest: 1.2, throwSeconds: 0.45, throwSpeed: 8, damage: 9 };
/** Lavabrocken aus dem Vulkan. Der Schatten am Boden warnt warnSeconds vorher. */
export const BOMB = { warnSeconds: 1.9, radius: 1.15, player: 18, creature: 45, build: 18, spread: 5, obsidianChance: 0.45 };

/** Spuckfrosch: hält Abstand und spuckt. Mauern und Bäume fangen die Spucke ab. */
export const FROG = {
  hp: 26, speed: 2.5, rangePlayer: 5.4, rangeBoat: 4.6, spitSeconds: 2.4, warnSeconds: 0.7,
  spitSpeed: 5.5, spitPlayer: 7, spitBuild: 8, meatChance: 0.35,
};
/** Boss je Insel. In der vorletzten Nacht kommt er an Land. Die Lebenspunkte wachsen mit der Insel. */
export const BOSS = {
  ...CRAB, hp: 400, hpPerIsland: [340, 280, 600, 480], hpPerLevel: 0.06, speed: 1.25, radius: 0.95, bitePlayer: 15, biteBuild: 30, fireSlow: 1, meatChance: 1,
  /** Unter halben Lebenspunkten wird er wütend: schneller, öfter Spezialangriffe, und er pfeift Helfer herbei. */
  rage: 0.5, rageSpeed: 1.3, rageEvery: 0.65, helpers: 3,
  /** So oft holt er zum Spezialangriff aus, so lange warnt er vorher. */
  from: 0.3, castEvery: 6, castSeconds: 1.1, castRange: 7.5,
  slamRadius: 2.9, slamPlayer: 24, slamBuild: 45, spits: 10, bombs: 5,
  /** Ringentladung auf der Pilzinsel: nah am Boss ist man sicher. */
  ringIn: 2.4, ringOut: 6.2, ringPlayer: 22, ringBuild: 20,
};
/** Knallnuss: fällt aus manchen Palmen, fliegt im Bogen über alles hinweg und platzt beim Aufprall. */
export const NUT = { share: 0.32, /** Nur im Feuerwerk: so oft lässt ein Besiegter eine Nuss da. */ back: 0.45, range: 7.5, flight: 0.55, every: 0.6, radius: 2.1, damage: 36, boss: 40, throwSeconds: 0.22 };
/** Kokoskanone: schießt von selbst auf den nächsten Angreifer. */
export const TURRET = { range: 6.8, seconds: 1.5, damage: 17, speed: 12, max: 4 };
/** Gummi-Urlauber: Angreifer gehen lieber zu ihm als zu dir. Geht er kaputt, knallt er und wirft alle um sich zurück. */
export const PUPPET = { max: 2, lure: 7, radius: 2.3, damage: 22 };
export const FIRE = { range: 3.4 };
export const TRAP = { damage: 24, cooldown: 0.9 };
