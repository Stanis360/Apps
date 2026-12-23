import type { GameEvent } from './state';

/** Der Reiseführer hakt ab, was man schon ausprobiert hat. */
export const GUIDE = ['photo', 'fish', 'dive', 'taxi', 'ball', 'surf', 'task', 'treasure', 'gull', 'dish', 'honed', 'strong', 'dodge', 'splash', 'nut', 'streak', 'pest', 'boss'] as const;
export type GuideId = (typeof GUIDE)[number];

export function triedBy(e: GameEvent): GuideId | null {
  switch (e.type) {
    case 'photo': return 'photo';
    case 'fish': return e.what === 'fish' || e.what === 'big' ? 'fish' : null;
    case 'dive': return 'dive';
    case 'taxi': return e.what === 'board' ? 'taxi' : null;
    case 'ball': return e.what === 'hit' ? 'ball' : null;
    case 'flotsam': return 'surf';
    case 'task': return e.what === 'done' ? 'task' : null;
    case 'treasure': return e.what === 'open' ? 'treasure' : null;
    case 'gull': return e.what === 'tame' ? 'gull' : null;
    case 'eat': return e.dish ? 'dish' : null;
    case 'honed': return 'honed';
    case 'stronger': return 'strong';
    case 'dodge': return 'dodge';
    case 'splash': return e.hits > 0 ? 'splash' : null;
    case 'toss': return 'nut';
    case 'streak': return 'streak';
    case 'pest': return e.what === 'gone' ? 'pest' : null;
    case 'bossDead': return 'boss';
    default: return null;
  }
}
