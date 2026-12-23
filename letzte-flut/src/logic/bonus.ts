import { gain } from './actions';
import type { Cost } from './balance';
import { clockAt } from './clock';
import { defOf, type Game } from './state';

/** Das Bonusheft: Stempel für jede Insel, auch nach einem Untergang. Dafür gibt es kleine Vorteile für immer. */
export const BONUSES = ['shade', 'gym', 'sandals', 'siesta', 'luggage', 'harvest', 'kevin'] as const;
export type BonusId = (typeof BONUSES)[number];
export type Bonus = Partial<Record<BonusId, number>>;

/** Was eine Stufe bringt. Bewusst klein: Geschick soll mehr zählen als Sammeln. */
export const BONUS = { shade: 0.06, gym: 0.06, sandals: 0.03, siesta: 0.08, harvest: 0.1, luggage: { wood: 4, stone: 3, fiber: 3 } as Cost };
const PRICES: Record<BonusId, number[]> = {
  shade: [10, 20, 35], gym: [10, 20, 35], sandals: [10, 20, 35], siesta: [10, 20, 35], luggage: [8, 16, 28], harvest: [12, 24, 40], kevin: [30],
};
export const stepsOf = (id: BonusId) => PRICES[id].length;
/** Preis der nächsten Stufe, null wenn alles gekauft ist. */
export const priceOf = (b: Bonus, id: BonusId): number | null => PRICES[id][b[id] ?? 0] ?? null;
export const bookFull = (b: Bonus) => BONUSES.every((id) => priceOf(b, id) === null);
export const level = (g: Pick<Game, 'bonus'>, id: BonusId) => g.bonus?.[id] ?? 0;

export function buy(p: { stamps: number; bonus: Bonus }, id: BonusId): boolean {
  const price = priceOf(p.bonus, id);
  if (price === null || p.stamps < price) return false;
  p.stamps -= price;
  p.bonus[id] = (p.bonus[id] ?? 0) + 1;
  return true;
}

/** Zu Beginn einer Insel. Missionen spielt jeder mit derselben Ausrüstung. */
export function applyBonus(g: Game, bonus: Bonus) {
  if (g.mission) return;
  g.bonus = { ...bonus };
  for (let i = 0; i < level(g, 'luggage'); i++) gain(g, BONUS.luggage);
  if (level(g, 'kevin')) g.gull = { x: g.player.x + 1, y: g.player.y - 0.5, tame: true, peckAt: 0, left: false, seen: true, day: 0 };
}

export type StampFor = 'nights' | 'stars' | 'kills' | 'tasks' | 'fish' | 'photos' | 'boss' | 'escape' | 'mission';
/** Für jede neu geschaffte Schwierigkeit einer Mission. */
export const MISSION_STAMPS = 6;
/** Stempel für die gerade beendete Insel, nach Anlass. Leere Zeilen fehlen. */
export function stampsFor(g: Game): [StampFor, number][] {
  if (g.mission) return [];
  const all: [StampFor, number][] = [
    ['nights', clockAt(defOf(g), g.time).day * 2], ['stars', g.stars ?? 0], ['kills', Math.min(10, Math.floor(g.kills / 6))], ['tasks', (g.tasksDone ?? 0) * 2],
    ['fish', Math.min(5, Math.floor((g.fished ?? 0) / 2))], ['photos', g.photos ?? 0], ['boss', g.bossBeaten ? 6 : 0], ['escape', g.phase === 'won' ? 8 : 0],
  ];
  return all.filter(([, n]) => n > 0);
}
export const total = (list: [StampFor, number][]) => list.reduce((n, [, k]) => n + k, 0);
