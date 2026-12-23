import { GUIDE, type GuideId } from './guide';
import { BONUSES, stepsOf, type Bonus } from './bonus';
import type { BuildId, ToolId } from './balance';
import { TOOLS } from './balance';
import { makeHeights } from './island';
import { ISLANDS, SECRET, STORY_ISLANDS } from './islands';
import { clockAt } from './clock';
import { tripSums } from './endless';
import { DEFAULT_LOOK, owns, SKINS, SLOTS_LOOK, type Look } from './achievements';
import { LEVELS, MISSIONS, type Level, type MissionId } from './missions';
import { defOf, newLog, playedSeconds, type Game, type World } from './state';

/** Geschichte, Endlos-Urlaub und Missionen haben getrennte Spielstände. */
export type SaveSlot = 'story' | 'trip' | 'mission';
const KEYS: Record<SaveSlot, string> = { story: 'letzte-flut/spiel/1', trip: 'letzte-flut/endlos/1', mission: 'letzte-flut/mission/1' };
const PROFILE_KEY = 'letzte-flut/profil/1';
export const slotOf = (g: Game): SaveSlot => (g.trip ? 'trip' : g.mission ? 'mission' : 'story');

/** Die beiden Enden: Stöpsel zurückstecken oder heimfahren und bewerten. */
export type Ending = 'plug' | 'review';

/** Baupläne, die man für immer behält. */
export const keepPlans = (plans: BuildId[]) => plans.filter((x) => x === 'wall' || x === 'trap' || x === 'turret');

export interface Profile { plans: BuildId[]; escapes: number; bestSeconds: number | null; muted: boolean; music: boolean;
  /** Höchste erreichte Insel und das Werkzeug, das man dorthin mitnimmt. */
  reached: number;
  /** Wie oft das Festland erreicht wurde. Schaltet später den Endlos-Modus frei. */
  finished: number; tools: ToolId[];
  /** Wie viele Briefe je Insel schon gelesen sind, und welche Enden man kennt. */
  letters: number[]; endings: Ending[];
  /** Rekord im Endlos-Urlaub. */
  best: TripScore | null;
  /** Erreichte Erfolge und das gewählte Aussehen. */
  achievements: string[]; look: Look;
  /** Bonusheft: Stempel zum Eintauschen und was schon eingetauscht ist. */
  stamps: number; bonus: Bonus;
  /** Auf welchen Inseln der Boss schon besiegt ist. */
  bosses: number[];
  /** Was im Reiseführer schon abgehakt ist. */
  tried: GuideId[];
  /** Je Mission, wie viele Schwierigkeiten bis zur höchsten geschafft sind: 1 leicht, 2 mittel, 3 schwer. */
  missions: Partial<Record<MissionId, number>> }
export interface TripScore { nights: number; islands: number; seconds: number }
type Store = Pick<Storage, 'getItem' | 'setItem' | 'removeItem'>;

const read = (s: Store | null, key: string): unknown => {
  try { return JSON.parse(s?.getItem(key) ?? 'null'); } catch { return null; }
};
const write = (s: Store | null, key: string, value: unknown) => {
  try { s?.setItem(key, JSON.stringify(value)); } catch { /* Speicher voll oder gesperrt: Spiel läuft ohne weiter. */ }
};

export function loadProfile(s: Store | null): Profile {
  const p = (read(s, PROFILE_KEY) ?? {}) as Partial<Profile>;
  const achievements = Array.isArray(p.achievements) ? p.achievements.filter((a) => typeof a === 'string') : [];
  const look = { ...DEFAULT_LOOK } as Record<string, string>;
  for (const s of SLOTS_LOOK) {
    const wish = p.look?.[s];
    if (wish && (SKINS[s] as readonly string[]).includes(wish) && owns({ achievements }, s, wish)) look[s] = wish;
  }
  return {
    achievements, look: look as Look,
    plans: Array.isArray(p.plans) ? keepPlans(p.plans) : [],
    escapes: Number(p.escapes) || 0,
    bestSeconds: typeof p.bestSeconds === 'number' ? p.bestSeconds : null,
    muted: p.muted === true, music: p.music !== false,
    // Wer schon vor der zweiten Insel entkommen ist, darf gleich weiter.
    reached: Math.max(0, Math.min(STORY_ISLANDS - 1, Math.floor(Number(p.reached ?? (p.escapes ? 1 : 0)) || 0))),
    finished: Number(p.finished) || 0,
    tools: Array.isArray(p.tools) ? p.tools.filter((t) => t in TOOLS) : [],
    letters: ISLANDS.map((_, i) => Math.max(0, Math.floor(Number(Array.isArray(p.letters) ? p.letters[i] : 0)) || 0)),
    endings: (['plug', 'review'] as const).filter((e) => Array.isArray(p.endings) && p.endings.includes(e)),
    // Wer schon vor dem Bonusheft entkommen ist, bekommt dafür nachträglich Stempel.
    stamps: Math.max(0, Math.floor(Number(p.stamps ?? (Number(p.escapes) || 0) * 12) || 0)),
    bonus: Object.fromEntries(BONUSES.map((id) => [id, Math.min(stepsOf(id), Math.max(0, Math.floor(Number(p.bonus?.[id]) || 0)))]).filter(([, n]) => n)),
    tried: GUIDE.filter((id) => Array.isArray(p.tried) && p.tried.includes(id)),
    bosses: ISLANDS.map((_, i) => i).filter((i) => Array.isArray(p.bosses) && p.bosses.includes(i)),
    missions: Object.fromEntries(MISSIONS.map((m) => [m.id, Math.min(LEVELS.length, Math.max(0, Math.floor(Number(p.missions?.[m.id]) || 0)))]).filter(([, n]) => n)),
    best: p.best && [p.best.nights, p.best.islands, p.best.seconds].every(Number.isFinite) ? p.best : null,
  };
}
export const saveProfile = (s: Store | null, p: Profile) => write(s, PROFILE_KEY, p);

export const saveGame = (s: Store | null, g: Game) => write(s, KEYS[slotOf(g)], g);
export const clearGame = (s: Store | null, slot: SaveSlot) => { try { s?.removeItem(KEYS[slot]); } catch { /* egal */ } };

export function loadGame(s: Store | null, slot: SaveSlot = 'story'): { game: Game; world: World } | null {
  const g = read(s, KEYS[slot]) as Game | null;
  const ok = g && g.phase === 'playing' && ISLANDS[g.islandIndex] && Number.isFinite(g.seed) && Number.isFinite(g.time)
    && Number.isFinite(g.player?.x) && Number.isFinite(g.player?.health)
    && [g.objects, g.buildings, g.crabs, g.drops, g.tools, g.plans].every(Array.isArray) && g.items
    && slot === slotOf(g) && (!g.trip || (Number.isFinite(g.trip.level) && Array.isArray(g.trip.def?.waves)))
    && (!g.mission || (MISSIONS.some((m) => m.id === g.mission!.id) && Array.isArray(g.mission.def?.waves)));
  if (!ok) return null;
  // Stände aus der ersten Version kennen weder Frösche noch Geschosse oder Hartholz.
  g.perks ??= [];
  g.player.dashAt ??= -9;
  g.player.dashTo ??= 0;
  g.player.combo ??= 0;
  g.player.lastHit ??= -9;
  g.shots ??= [];
  g.slungAt ??= -9;
  g.bombs ??= [];
  g.nextBombAt ??= 0;
  g.items.hardwood ??= 0;
  g.items.obsidian ??= 0;
  g.items.nut ??= 0;
  g.log ??= { ...newLog(), partial: true };
  if (g.trip) g.trip.log ??= { ...newLog(), partial: true };
  for (const c of g.crabs) c.kind ??= 'crab';
  const def = defOf(g);
  if (g.skipped === undefined) {
    g.skipped = 0;
    if (!g.trip) {
      // Damals hatten Tage 180 und Nächte 90 Sekunden: gleiche Stelle im neuen, kürzeren Ablauf.
      const old = clockAt({ ...def, daySeconds: 180, nightSeconds: 90 }, g.time);
      g.time = old.day * (def.daySeconds + def.nightSeconds) + (old.night ? def.daySeconds + old.progress * def.nightSeconds : old.progress * def.daySeconds);
    }
  }
  return { game: g, world: { island: { def, seed: g.seed, heights: makeHeights(def, g.seed) } } };
}

/** Nach einer Flucht: nächste Insel freischalten und das Werkzeug mitnehmen. Material bleibt zurück. */
export function recordEscape(p: Profile, g: Game) {
  p.escapes++;
  // Die Bestzeit gilt für die Strandinsel, damit sie vergleichbar bleibt.
  if (g.islandIndex === 0) p.bestSeconds = Math.min(p.bestSeconds ?? Infinity, playedSeconds(g));
  if (g.islandIndex === STORY_ISLANDS - 1) p.finished++;
  p.reached = Math.min(STORY_ISLANDS - 1, Math.max(p.reached, g.islandIndex + 1));
  for (const t of g.tools) if (!p.tools.includes(t)) p.tools.push(t);
}

/** Wertet den Endlos-Urlaub nach jeder Insel. Erst zählen die Nächte, dann die Inseln. true bei neuem Rekord. */
export function recordTrip(p: Profile, g: Game): boolean {
  const { nights, level: islands, seconds } = tripSums(g), b = p.best;
  if (nights === 0 || (b && (nights < b.nights || (nights === b.nights && islands <= b.islands)))) return false;
  p.best = { nights, islands, seconds };
  return true;
}

/** Merkt sich die höchste geschaffte Schwierigkeit. true, wenn sie neu ist. */
export function recordMission(p: Profile, id: MissionId, level: Level): boolean {
  const fresh = level + 1 > (p.missions[id] ?? 0);
  if (fresh) p.missions[id] = level + 1;
  return fresh;
}
/** Missionen auf einer Insel sind frei, sobald man sie in der Geschichte erreicht hat. */
export const missionOpen = (p: Profile, island: number) => (island === SECRET ? p.finished > 0 : island <= p.reached);

/** Nächster ungelesener Brief der Insel. So stimmt die Reihenfolge, egal welche Kiste man zuerst öffnet. */
export function takeLetter<T>(p: Profile, islandIndex: number, letters: T[]): T | null {
  const n = p.letters[islandIndex];
  if (n >= letters.length) return null;
  p.letters[islandIndex] = n + 1;
  return letters[n];
}

/** Auf der ersten Insel fängt man mit leeren Händen an, später mit dem mitgebrachten Werkzeug. */
export const toolsFor = (p: Profile, islandIndex: number): ToolId[] => (islandIndex === 0 ? [] : p.tools);
