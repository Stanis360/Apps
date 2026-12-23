import type { Ball } from './ball';
import type { StarId } from './rating';
import type { Ride } from './taxi';
import type { Flotsam, Shark } from './surf';
import { placeSights, type SightId } from './sights';
import type { Bonus } from './bonus';
import type { Catch, Line, Shoal } from './fishing';
import type { Gull } from './gull';
import type { Task } from './tasks';
import type { Treasure } from './treasure';
import type { Visit } from './visits';
import type { BuildId, Cost, Item, ToolId } from './balance';
import { makeIsland, type Island, type MapObject } from './island';
import type { Trip } from './endless';
import type { PerkId } from './perks';
import type { Mission } from './missions';
import { ISLANDS, type IslandDef } from './islands';

export interface Building {
  id: number; kind: BuildId; tx: number; ty: number; hp: number;
  /** Mit V verstärkt. */
  strong?: boolean;
  /** Boot: fertige Teile und was für das nächste schon geliefert ist. */
  stage?: number; stock?: Partial<Record<Item, number>>;
  /** Boot: Krabben haben ein Leck geschlagen, es muss erst geflickt werden. */
  leak?: boolean;
  /** Falle: wieder scharf ab. Feuer: aus, wenn es nass wurde. */
  readyAt?: number; out?: boolean;
  /** Kokoskanone: Richtung des letzten Schusses. */
  aim?: number;
}

export type CreatureKind = 'crab' | 'frog' | 'brute' | 'boss' | 'runner' | 'hermit' | 'gold' | 'jelly' | 'puffer';
/** Angreifer aus dem Meer. Spuckfrösche nutzen biteAt für den nächsten Spuckschuss. */
export type PestKind = 'guide' | 'towel' | 'lotion' | 'twin';
export interface Crab {
  /** Zuletzt vom Krabbentaxi umgerannt. */
  balled?: number; rammed?: number; id: number; kind: CreatureKind; x: number; y: number; hp: number; biteAt: number; angle: number; hurtAt: number; leaving: boolean;
  /** Volle Lebenspunkte, wenn sie vom Üblichen abweichen. Nur Boss: nächstes Ausholen und wann der laufende Angriff losgeht. */
  look?: IslandDef['look']; max?: number; castAt?: number; castEnd?: number; rage?: boolean;
  /** Vom Grillspieß in Brand gesetzt, bis wann. */
  burn?: number;
  /** Nur Kugelfisch: wann er platzt und ob ihn jemand angestoßen hat. */
  fuse?: number; hitBack?: boolean;
  /** Von einem Springpilz weggeschleudert: Richtung und bis wann. */
  flung?: { to: number; until: number };
  /** Stammgast aus der VIP-Nacht: Sonnenbrille, doppelt zäh, lässt Material da. */
  vip?: boolean;
  /** Vom Blitzlicht geblendet bis, und wann die Frisbee zuletzt traf. */
  dazed?: number; discAt?: number;
  /** Nervensäge mit eigener Macke. */
  pest?: PestKind;
  /** Nur Einsiedlerkrebs: Das Haus ist zerbrochen. */
  cracked?: boolean;
  /** Bewacht am Tag ein Hilfspaket und greift erst in der Nähe an. */
  guard?: { x: number; y: number } }

/** Lavabrocken im Flug, landet zur Zeit at. */
export interface Bomb { id: number; x: number; y: number; at: number; /** Blitz statt Lavabrocken. */ bolt?: boolean }
export interface Shot { id: number; from: 'player' | 'frog' | 'turret'; x: number; y: number; vx: number; vy: number; left: number }

/** Zähler für die Erfolge, je Insel. */
export interface Log {
  hits: number; fires: number; walls: number; leaks: number; chests: number; meat: number; crafted: number;
  /** Siege mit Schleuder, Falle und durch Lavabrocken. */
  sling: number; traps: number; bombs: number;
  /** Stand aus einer älteren Version: Es wurde nicht von Anfang an gezählt. */
  partial?: boolean;
}
export const newLog = (): Log => ({ hits: 0, fires: 0, walls: 0, leaks: 0, chests: 0, meat: 0, crafted: 0, sling: 0, traps: 0, bombs: 0 });

export type Phase = 'playing' | 'won' | 'lost';
export type LossCause = 'flood' | 'swim' | 'crab' | 'hunger' | 'lava' | 'bolt' | 'tower' | 'truce' | 'luggage' | 'time' | 'chief' | 'shark' | 'jelly';

export interface Game {
  /** Nur im Endlos-Urlaub. islandIndex nennt dann die Landschaft. */
  trip?: Trip;
  /** Nur in einer Mission. */
  mission?: Mission;
  islandIndex: number;
  seed: number;
  rng: number;
  time: number;
  /** Vorgespulte Sekunden. time enthält sie, die gezeigte Spielzeit nicht. */
  skipped: number;
  /** Zeitraffer: Der Spieler hat die Flut gerufen, oder nachts sind alle Angreifer besiegt. */
  rush?: boolean;
  phase: Phase;
  cause?: LossCause;
  player: { x: number; y: number; facing: number; health: number; hunger: number; swingAt: number; hurtAt: number; moving: boolean;
    /** Letzte Ausweichrolle und ihre Richtung, dazu die laufende Schlagfolge. */
    dashAt: number; dashTo: number; /** Letzter Absprung von einem Springpilz. */ bounceAt?: number; combo: number; lastHit: number;
    /** Knapp ausgewichen: Bis dahin trifft der nächste Schlag doppelt. sharpDash ist die Rolle, die schon gezählt hat. */
    sharp?: number; sharpDash?: number; /** Rolle, aus der schon zugestoßen wurde. */ lunged?: number;
    /** Bis dahin wirkt der Grillteller. */
    fed?: number;
    /** Wumms von 0 bis 1 und der Absprung zur letzten Arschbombe. */
    wumms?: number; leapAt?: number;
    /** Fahrt auf dem Surfbrett, Felder je Sekunde. */
    glide?: { x: number; y: number } };
  /** Gewählte Souvenirs, und die drei, die gerade zur Wahl stehen. */
  perks: PerkId[];
  offer?: PerkId[];
  extraOffer?: boolean;
  /** Vorteile aus dem Bonusheft, Stand bei der Ankunft. */
  bonus?: Bonus;
  bossBeaten?: boolean;
  /** Der Boss dieser Insel war schon da. */
  bossCame?: boolean;
  /** Tag des letzten Bosses, wenn jede Nacht einer kommt. */
  bossDay?: number;
  /** Tag des letzten Besuchs, dazu das fallende Paket und die Händlerin. */
  visited?: number;
  parcel?: { tx: number; ty: number; at: number };
  trader?: { x: number; y: number; sold?: boolean };
  bottle?: { x: number; y: number };
  treasure?: Treasure;
  treasures?: number;
  /** Treibgut, Hai, Tag des letzten Treibguts, Zeit im tiefen Wasser und wie viel geborgen wurde. */
  flotsam?: Flotsam[];
  /** Boje über dem Wrack, wann sie zuletzt kam, und was die Tauchgänge brachten. */
  buoy?: { x: number; y: number }; buoyDay?: number; dives?: number; divedAll?: boolean;
  /** Krabbentaxi: wo es wartet, die laufende Fahrt und wie viele man höchstens auf einer Fahrt umgerannt hat. */
  taxi?: { x: number; y: number }; taxiDay?: number; ride?: Ride; bestRide?: number;
  shark?: Shark;
  floated?: number;
  afloat?: number;
  salvaged?: number;
  /** Fotografierte Sehenswürdigkeiten auf dieser Insel. */
  photos?: number;
  gull?: Gull;
  /** Fischschwärme des Tages, der Tag der letzten, die Angel im Wasser und die Fische dieser Insel. */
  shoals?: Shoal[];
  shoaled?: number;
  line?: Line;
  fished?: number;
  /** Aufgabe des Tages, der Tag der letzten und wie viele auf dieser Insel geschafft sind. */
  task?: Task;
  tasked?: number;
  tasksDone?: number;
  items: Record<Item, number>;
  tools: ToolId[];
  /** Verbesserte Werkzeuge, nur auf dieser Insel. Ein Obsidianspeer zählt hier als Speer. */
  honed?: ToolId[];
  plans: BuildId[];
  objects: MapObject[];
  buildings: Building[];
  crabs: Crab[];
  shots: Shot[];
  bombs: Bomb[];
  nextBombAt: number;
  /** Zeitpunkt des letzten Steinwurfs. */
  slungAt: number;
  /** Geworfene Knallnüsse im Flug: von wo, wohin und wann sie platzen. */
  nuts?: { id: number; fx: number; fy: number; x: number; y: number; at: number }[];
  nutAt?: number;
  /** Wie die Überfahrt hierher lief. */
  voyage?: { hits: number; crates: number; /** Ohne Treffer an Klaus vorbei. */ klaus?: boolean };
  /** Wie oft auf dieser Insel knapp ausgewichen. */
  dodges?: number;
  /** Meiste Angreifer, die eine einzige Knallnuss getroffen hat. */
  bestNut?: number;
  /** Die Versicherung hat schon gezahlt. */
  claimed?: boolean;
  /** Meiste Angreifer, die eine Arschbombe getroffen hat. */
  bestSplash?: number;
  /** Laufende Serie und die längste auf dieser Insel. */
  streak?: { count: number; until: number }; bestStreak?: number;
  /** Nervensägen, die man auf dieser Insel losgeworden ist. */
  pests?: PestKind[];
  /** Meiste Angreifer, die ein zurückgeschlagener Kugelfisch erwischt hat. */
  bestPuff?: number;
  /** Nachtbewertung: Stand am Abend, zerstörte Bauwerke, die Sterne der letzten Nacht und alle dieser Insel. */
  dusk?: { hits: number; lost: number }; lost?: number; rating?: StarId[]; stars?: number;
  /** Strandball, ob er schon ausgelegt wurde, und die meisten Treffer mit einem Schlag. */
  ball?: Ball; balled?: boolean; bestBall?: number;
  drops: { id: number; x: number; y: number; item: Item }[];
  spawned: number;
  kills: number;
  log: Log;
  nextId: number;
}

/** Alles, was sich aus dem Spielstand neu berechnen lässt. Wird nicht gespeichert. */
export interface World {
  island: Island;
  field?: { dist: Float32Array; at: number };
  tiles?: { solid: Set<number>; barrier: Map<number, Building> };
}

/** Nach jeder Änderung an Objekten oder Bauwerken aufrufen. */
export function mapChanged(w: World) {
  w.field = undefined;
  w.tiles = undefined;
}

export type GameEvent =
  | { type: 'swing'; finisher: boolean; lunge?: boolean } | { type: 'dash' } | { type: 'dodge' } | { type: 'riposte'; x: number; y: number } | { type: 'offer' } | { type: 'shoot'; x: number; y: number }
  | { type: 'visit'; kind: Visit } | { type: 'goldGone'; x: number; y: number } | { type: 'goldCaught'; x: number; y: number } | { type: 'parcelDown'; x: number; y: number } | { type: 'parcel' } | { type: 'traded' }
  | { type: 'gull'; what: 'seen' | 'tame' | 'peck' }
  | { type: 'fish'; what: 'cast' | 'bite' | 'gone' | 'early' | Catch; quick?: boolean; x: number; y: number }
  | { type: 'bounce'; x: number; y: number; who: 'player' | 'crab' } | { type: 'zap'; x: number; y: number }
  | { type: 'treasure'; what: 'map' | 'dig' | 'found' | 'open'; x: number; y: number }
  | { type: 'photo'; sight: SightId; count: number; all: boolean; x: number; y: number }
  | { type: 'puff'; x: number; y: number; what: 'swell' | 'back' | 'burst' }
  | { type: 'flotsam'; x: number; y: number } | { type: 'shark'; x: number; y: number; what: 'comes' | 'bite' }
  | { type: 'pest'; pest: PestKind; what: 'comes' | 'gone'; x: number; y: number }
  | { type: 'streak'; count: number; step: number }
  | { type: 'taxi'; what: 'here' | 'board' | 'ram' | 'end'; x: number; y: number }
  | { type: 'buoy'; x: number; y: number } | { type: 'dive' }
  | { type: 'dazzle' } | { type: 'insured' } | { type: 'service' }
  | { type: 'leap' } | { type: 'splash'; x: number; y: number; hits: number; wet: boolean }
  | { type: 'rage'; x: number; y: number }
  | { type: 'pop'; x: number; y: number }
  | { type: 'toss' } | { type: 'bang'; x: number; y: number }
  | { type: 'task'; what: 'new' | 'step' | 'late' | 'done' | 'over' }
  | { type: 'crack'; x: number; y: number } | { type: 'boss'; look: IslandDef['look'] } | { type: 'cast'; x: number; y: number } | { type: 'slam'; x: number; y: number; ring?: boolean } | { type: 'bossDead'; x: number; y: number; plan: boolean; look: IslandDef['look'] }
  | { type: 'hit'; x: number; y: number; what: 'wood' | 'stone' | 'plant' | 'crab'; amount?: number }
  | { type: 'gain'; x: number; y: number; items: Partial<Record<Item, number>> }
  | { type: 'felled'; x: number; y: number }
  | { type: 'hurt' } | { type: 'eat'; dish?: boolean } | { type: 'built'; x: number; y: number } | { type: 'stronger'; x: number; y: number } | { type: 'crafted' } | { type: 'honed'; tool: ToolId } | { type: 'burn'; x: number; y: number }
  | { type: 'broken'; x: number; y: number } | { type: 'crabDead'; x: number; y: number; kind: CreatureKind }
  | { type: 'sling' } | { type: 'spit'; x: number; y: number } | { type: 'splat'; x: number; y: number } | { type: 'needTool'; tool: ToolId }
  | { type: 'rumble' } | { type: 'impact'; x: number; y: number; wet: boolean; bolt?: boolean }
  | { type: 'plan'; plan: 'wall' | 'trap'; known: boolean } | { type: 'supplies' } | { type: 'luggage'; found: number }
  | { type: 'boatStage'; stage: number } | { type: 'boatDamaged' } | { type: 'wreck'; count: number }
  | { type: 'ball'; what: 'near' | 'kick' | 'hit' | 'wall'; x: number; y: number; hits: number }
  | { type: 'night'; index: number } | { type: 'day'; index: number }
  | { type: 'cleared' } | { type: 'fireOut' } | { type: 'end' };

/** Zahlen der aktuellen Insel: aus der Story, gewürfelt oder aus der Mission. */
export const defOf = (g: Pick<Game, 'islandIndex' | 'trip' | 'mission'>): IslandDef => g.trip?.def ?? g.mission?.def ?? ISLANDS[g.islandIndex];

export function newGame(islandIndex: number, seed: number, plans: BuildId[] = [], tools: ToolId[] = [], extra: Pick<Game, 'trip' | 'mission'> & { perks?: PerkId[] } = {}): { game: Game; world: World } {
  const { perks = [], ...mode } = extra, { island, objects, start } = makeIsland(defOf({ islandIndex, ...mode }), seed);
  if (!mode.mission) placeSights(island, objects, start);
  return {
    world: { island },
    game: {
      ...mode, perks: [...perks], islandIndex, seed, rng: seed ^ 0x2f6e2b1, time: 0, skipped: 0, phase: 'playing',
      player: { x: start.x, y: start.y, facing: -Math.PI / 2, health: 100, hunger: 80, swingAt: -9, hurtAt: -9, moving: false, dashAt: -9, dashTo: 0, combo: 0, lastHit: -9 },
      items: { wood: 0, stone: 0, fiber: 0, berry: 0, meat: 0, wreck: 0, hardwood: 0, obsidian: 0, nut: 0 },
      tools: [...tools], plans: [...plans], objects, buildings: [], crabs: [], shots: [], bombs: [], nextBombAt: 25, slungAt: -9, drops: [],
      spawned: 0, kills: 0, log: newLog(), nextId: 10000,
    },
  };
}

export const playedSeconds = (g: Game) => g.time - g.skipped;

export const boatStages = (g: Game): Cost[] => defOf(g).boat;
