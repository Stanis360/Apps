import type { BuildId } from './balance';
import { makeHeights } from './island';
import { ISLANDS } from './islands';
import type { Game, World } from './state';

const GAME_KEY = 'letzte-flut/spiel/1', PROFILE_KEY = 'letzte-flut/profil/1';

export interface Profile { plans: BuildId[]; escapes: number; bestSeconds: number | null; muted: boolean }
type Store = Pick<Storage, 'getItem' | 'setItem' | 'removeItem'>;

const read = (s: Store | null, key: string): unknown => {
  try { return JSON.parse(s?.getItem(key) ?? 'null'); } catch { return null; }
};
const write = (s: Store | null, key: string, value: unknown) => {
  try { s?.setItem(key, JSON.stringify(value)); } catch { /* Speicher voll oder gesperrt: Spiel läuft ohne weiter. */ }
};

export function loadProfile(s: Store | null): Profile {
  const p = (read(s, PROFILE_KEY) ?? {}) as Partial<Profile>;
  return {
    plans: Array.isArray(p.plans) ? p.plans.filter((x) => x === 'wall' || x === 'trap') : [],
    escapes: Number(p.escapes) || 0,
    bestSeconds: typeof p.bestSeconds === 'number' ? p.bestSeconds : null,
    muted: p.muted === true,
  };
}
export const saveProfile = (s: Store | null, p: Profile) => write(s, PROFILE_KEY, p);

export const saveGame = (s: Store | null, g: Game) => write(s, GAME_KEY, g);
export const clearGame = (s: Store | null) => { try { s?.removeItem(GAME_KEY); } catch { /* egal */ } };

export function loadGame(s: Store | null): { game: Game; world: World } | null {
  const g = read(s, GAME_KEY) as Game | null;
  const ok = g && g.phase === 'playing' && ISLANDS[g.islandIndex] && Number.isFinite(g.seed) && Number.isFinite(g.time)
    && Number.isFinite(g.player?.x) && Number.isFinite(g.player?.health)
    && [g.objects, g.buildings, g.crabs, g.drops, g.tools, g.plans].every(Array.isArray) && g.items;
  if (!ok) return null;
  const def = ISLANDS[g.islandIndex];
  return { game: g, world: { island: { def, seed: g.seed, heights: makeHeights(def, g.seed) } } };
}
