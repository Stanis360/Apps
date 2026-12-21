import type { Rng } from './rng';
import type { ClassId, PlayerStats } from './stats';

export type UpgradeId =
  | 'schaden' | 'feuerrate' | 'tempo' | 'leben' | 'magnet'
  | 'kreiselLaser' | 'drohne' | 'geschuetzMehr' | 'geschuetzSchaden'
  | 'granateSchaden' | 'granateTempo';

export const UPGRADES: Record<UpgradeId, { maxStacks: number }> = {
  schaden: { maxStacks: 5 },
  feuerrate: { maxStacks: 5 },
  tempo: { maxStacks: 5 },
  leben: { maxStacks: 5 },
  magnet: { maxStacks: 5 },
  kreiselLaser: { maxStacks: 3 },
  drohne: { maxStacks: 2 },
  geschuetzMehr: { maxStacks: 2 },
  geschuetzSchaden: { maxStacks: 5 },
  granateSchaden: { maxStacks: 5 },
  granateTempo: { maxStacks: 5 },
};

/** Upgrades, die nur eine bestimmte Klasse bekommt. */
const CLASS_ONLY: Partial<Record<UpgradeId, ClassId>> = {
  geschuetzMehr: 'ingenieur',
  geschuetzSchaden: 'ingenieur',
  granateSchaden: 'geologe',
  granateTempo: 'geologe',
};

/** Upgrades, die eine Klasse bekommen kann (ohne Klasse: alle). */
export function upgradePool(classId?: ClassId): UpgradeId[] {
  const all = Object.keys(UPGRADES) as UpgradeId[];
  if (!classId) return all;
  return all.filter((id) => !CLASS_ONLY[id] || CLASS_ONLY[id] === classId);
}

/** Bis zu `count` verschiedene, noch nicht ausgereizte Upgrades. */
export function rollChoices(rng: Rng, owned: Partial<Record<UpgradeId, number>>, count = 3, classId?: ClassId): UpgradeId[] {
  const pool = upgradePool(classId).filter((id) => (owned[id] ?? 0) < UPGRADES[id].maxStacks);
  const out: UpgradeId[] = [];
  while (out.length < count && pool.length) {
    out.push(pool.splice(Math.floor(rng() * pool.length), 1)[0]);
  }
  return out;
}

export function applyUpgrade(stats: PlayerStats, id: UpgradeId): PlayerStats {
  const s = { ...stats };
  switch (id) {
    case 'schaden': s.damageMult += 0.2; break;
    case 'feuerrate': s.fireRateMult += 0.15; break;
    case 'tempo': s.speed += 20; break;
    case 'leben': s.maxHp += 20; break;
    case 'magnet': s.pickupRadius += 30; break;
    case 'kreiselLaser': s.orbitLasers += 1; break;
    case 'drohne': s.drones += 1; break;
    case 'geschuetzMehr': s.turretMax += 1; break;
    case 'geschuetzSchaden': s.turretDamageMult += 0.25; break;
    case 'granateSchaden': s.grenadeDamageMult += 0.25; break;
    case 'granateTempo': s.grenadeRateMult += 0.15; break;
  }
  return s;
}
