import { season } from './season';
import { GUIDE } from './guide';
import { bookFull } from './bonus';
import { tripSums } from './endless';
import type { Profile } from './save';
import { SECRET, STORY_ISLANDS } from './islands';
import { LEVELS, MISSIONS } from './missions';
import { SAILOR_CRATES } from './voyage';
import { defOf, playedSeconds, type Game, type Log } from './state';

export type Tier = 'leicht' | 'mittel' | 'schwer' | 'extrem';
export type Slot = 'hat' | 'wear' | 'sail' | 'fire';
export const SKINS = {
  hat: ['straw', 'captain', 'frog', 'plug', 'light', 'crown', 'shroom', 'angler', 'santa', 'taxi'],
  wear: ['stripes', 'hawaii', 'vest', 'trunks', 'page', 'robe'],
  sail: ['plain', 'towel', 'star', 'pirate', 'gold', 'wave'],
  fire: ['warm', 'green', 'violet', 'blue', 'rainbow'],
} as const;
export type Look = { [S in Slot]: (typeof SKINS)[S][number] };
export const SLOTS_LOOK = Object.keys(SKINS) as Slot[];
export const DEFAULT_LOOK: Look = { hat: 'straw', wear: 'stripes', sail: 'plain', fire: 'warm' };

interface Moment {
  p: Profile;
  g: Game;
  won: boolean;
  /** Entkommen von dieser Story-Insel, die von Anfang an mitgezählt wurde. */
  fled: (island: number) => boolean;
  /** Nächte im laufenden Endlos-Urlaub, 0 in der Story. */
  nights: number;
  /** Zähler über den ganzen Endlos-Urlaub. */
  total: (key: keyof Log) => number;
}
export interface Achievement { id: string; tier: Tier; skin?: { [S in Slot]: [S, Look[S]] }[Slot]; done: (m: Moment) => boolean }

export const GOALS = { meat: 5, sling: 10, traps: 10, bombs: 3, nut: 5, puff: 3, splash: 6, pests: 3, dodges: 8, fish: 10, tasks: 3, express: 300, nights: 8, noFireNights: 5, manyNights: 15 };

/** Reihenfolge ist die Reihenfolge der Anzeige. */
export const ACHIEVEMENTS: Achievement[] = [
  { id: 'escape', tier: 'leicht', skin: ['sail', 'towel'], done: ({ p }) => p.escapes > 0 },
  { id: 'meat', tier: 'leicht', done: ({ g }) => g.log.meat >= GOALS.meat },
  { id: 'chests', tier: 'leicht', done: ({ g }) => !g.mission && g.log.chests >= defOf(g).chests.length },
  { id: 'kevin', tier: 'leicht', done: ({ g }) => !!g.gull?.tame },
  { id: 'program', tier: 'leicht', done: ({ g }) => (g.tasksDone ?? 0) >= GOALS.tasks },
  { id: 'mission', tier: 'leicht', skin: ['wear', 'page'], done: ({ p }) => Object.values(p.missions).some((n) => n > 0) },
  { id: 'story', tier: 'mittel', skin: ['hat', 'captain'], done: ({ p }) => p.finished > 0 },
  { id: 'endings', tier: 'mittel', skin: ['sail', 'star'], done: ({ p }) => p.endings.length === 2 },
  { id: 'sling', tier: 'mittel', skin: ['hat', 'frog'], done: ({ g }) => g.log.sling >= GOALS.sling },
  { id: 'traps', tier: 'mittel', skin: ['fire', 'green'], done: ({ g }) => g.log.traps >= GOALS.traps },
  { id: 'bombs', tier: 'mittel', done: ({ g }) => g.log.bombs >= GOALS.bombs },
  { id: 'bignut', tier: 'mittel', done: ({ g }) => (g.bestNut ?? 0) >= GOALS.nut },
  { id: 'splash', tier: 'mittel', done: ({ g }) => (g.bestSplash ?? 0) >= GOALS.splash },
  { id: 'pests', tier: 'mittel', done: ({ g }) => (g.pests?.length ?? 0) >= GOALS.pests },
  { id: 'xmas', tier: 'leicht', skin: ['hat', 'santa'], done: ({ g }) => season.festive && g.kills > 0 },
  { id: 'taxi', tier: 'mittel', skin: ['hat', 'taxi'], done: ({ g }) => (g.bestRide ?? 0) >= 12 },
  { id: 'klaus', tier: 'mittel', done: ({ g }) => !!g.voyage?.klaus },
  { id: 'puffer', tier: 'mittel', done: ({ g }) => (g.bestPuff ?? 0) >= GOALS.puff },
  { id: 'sailor', tier: 'mittel', skin: ['sail', 'wave'], done: ({ g }) => g.voyage?.hits === 0 && g.voyage.crates >= SAILOR_CRATES },
  { id: 'angler', tier: 'mittel', skin: ['hat', 'angler'], done: ({ g }) => (g.fished ?? 0) >= GOALS.fish },
  { id: 'treasure', tier: 'mittel', done: ({ g }) => (g.treasures ?? 0) > 0 },
  { id: 'photos', tier: 'mittel', done: ({ g }) => (g.photos ?? 0) >= 5 },
  { id: 'dodge', tier: 'mittel', done: ({ g }) => (g.dodges ?? 0) >= GOALS.dodges },
  { id: 'express', tier: 'mittel', done: ({ g, fled }) => fled(0) && playedSeconds(g) <= GOALS.express },
  { id: 'nights', tier: 'mittel', skin: ['wear', 'hawaii'], done: ({ p, nights }) => Math.max(nights, p.best?.nights ?? 0) >= GOALS.nights },
  { id: 'allmissions', tier: 'mittel', skin: ['hat', 'light'], done: ({ p }) => MISSIONS.every((m) => (p.missions[m.id] ?? 0) > 0) },
  { id: 'boss', tier: 'mittel', done: ({ p }) => p.bosses.length > 0 },
  { id: 'diver', tier: 'schwer', done: ({ g }) => !!g.divedAll },
  { id: 'guide', tier: 'schwer', done: ({ p }) => p.tried.length === GUIDE.length },
  { id: 'allbosses', tier: 'schwer', skin: ['hat', 'crown'], done: ({ p }) => p.bosses.filter((i) => i < STORY_ISLANDS).length === STORY_ISLANDS },
  { id: 'regular', tier: 'schwer', skin: ['wear', 'robe'], done: ({ p }) => bookFull(p.bonus) },
  { id: 'secret', tier: 'schwer', skin: ['hat', 'shroom'], done: ({ fled }) => fled(SECRET) },
  { id: 'noleak', tier: 'schwer', skin: ['sail', 'pirate'], done: ({ g, fled }) => fled(1) && g.log.leaks === 0 },
  { id: 'nowalls', tier: 'schwer', skin: ['wear', 'vest'], done: ({ g, fled }) => fled(2) && g.log.walls === 0 },
  { id: 'nofire', tier: 'schwer', skin: ['fire', 'violet'], done: ({ nights, total }) => nights >= GOALS.noFireNights && total('fires') + total('partial') === 0 },
  { id: 'barehands', tier: 'schwer', skin: ['fire', 'blue'], done: ({ g, fled }) => fled(0) && g.log.crafted === 0 },
  { id: 'peace', tier: 'extrem', skin: ['wear', 'trunks'], done: ({ g, fled }) => fled(0) && g.kills === 0 },
  { id: 'untouched', tier: 'extrem', skin: ['hat', 'plug'], done: ({ g, fled }) => fled(1) && g.log.hits === 0 },
  { id: 'manynights', tier: 'extrem', skin: ['sail', 'gold'], done: ({ p, nights }) => Math.max(nights, p.best?.nights ?? 0) >= GOALS.manyNights },
  { id: 'hardmissions', tier: 'extrem', skin: ['fire', 'rainbow'], done: ({ p }) => MISSIONS.every((m) => p.missions[m.id] === LEVELS.length) },
];

/** Trägt alles neu Erreichte ins Profil ein und gibt es zurück. */
export function award(p: Profile, g: Game): Achievement[] {
  const won = g.phase === 'won';
  const m: Moment = {
    p, g, won,
    fled: (island) => won && !g.trip && !g.mission && !g.log.partial && g.islandIndex === island,
    nights: g.trip ? tripSums(g).nights : 0,
    total: (key) => Number(g.log[key] ?? 0) + Number(g.trip?.log[key] ?? 0),
  };
  const fresh = ACHIEVEMENTS.filter((a) => !p.achievements.includes(a.id) && a.done(m));
  p.achievements.push(...fresh.map((a) => a.id));
  return fresh;
}

/** Aussehen gibt es von Anfang an oder für einen Erfolg. */
export const unlockedBy = (slot: Slot, skin: string) => ACHIEVEMENTS.find((a) => a.skin?.[0] === slot && a.skin[1] === skin);
export function owns(p: Pick<Profile, 'achievements'>, slot: Slot, skin: string): boolean {
  const a = unlockedBy(slot, skin);
  return DEFAULT_LOOK[slot] === skin || (!!a && p.achievements.includes(a.id));
}
