import type { Rng } from './rng';
import type { ClassId, PlayerStats } from './stats';

export type UpgradeId =
  | 'schaden' | 'feuerrate' | 'tempo' | 'leben' | 'magnet'
  | 'kreiselLaser' | 'drohne' | 'geschuetzMehr' | 'geschuetzSchaden'
  | 'granateSchaden' | 'granateTempo'
  | 'durchschlag' | 'kugelhagel' | 'schwarm' | 'ueberladung'
  | 'splittergranate' | 'sprengmeister' | 'dornenpanzer' | 'koloss';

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
  // Klassen-Boni: beliebig oft stapelbar
  durchschlag: { maxStacks: Infinity },
  kugelhagel: { maxStacks: Infinity },
  schwarm: { maxStacks: Infinity },
  ueberladung: { maxStacks: Infinity },
  splittergranate: { maxStacks: Infinity },
  sprengmeister: { maxStacks: Infinity },
  dornenpanzer: { maxStacks: Infinity },
  koloss: { maxStacks: Infinity },
};

/** Die zwei unbegrenzten Boni jeder Klasse. */
export const CLASS_BONUS: Record<ClassId, UpgradeId[]> = {
  soldat: ['durchschlag', 'kugelhagel'],
  ingenieur: ['schwarm', 'ueberladung'],
  geologe: ['splittergranate', 'sprengmeister'],
  tank: ['dornenpanzer', 'koloss'],
};

/** Obergrenzen, damit das Spiel flüssig bleibt. */
export const LIMITS = { shots: 15, drones: 12, grenades: 12, grenadeRadiusMult: 4, armor: 0.75 };

export const shotsPerVolley = (s: PlayerStats) => Math.min(LIMITS.shots, 1 + s.multishot);
export const droneCount = (s: PlayerStats) => Math.min(LIMITS.drones, s.drones);
export const grenadesPerThrow = (s: PlayerStats) => Math.min(LIMITS.grenades, s.grenadeCount);
/** Winkelversatz je Kugel: erste genau aufs Ziel, weitere abwechselnd +1, −1, +2, −2 … Schritte. */
export function volleyOffsets(n: number, step: number): number[] {
  const out = [0];
  for (let i = 1; i < n; i++) out.push(Math.ceil(i / 2) * step * (i % 2 ? 1 : -1));
  return out;
}

/** Bonus bringt bei diesen Werten nichts mehr (Obergrenze erreicht)? */
export function isCapped(id: UpgradeId, s: PlayerStats): boolean {
  switch (id) {
    case 'kugelhagel': return shotsPerVolley(s) >= LIMITS.shots;
    case 'schwarm': case 'drohne': return droneCount(s) >= LIMITS.drones;
    case 'splittergranate': return grenadesPerThrow(s) >= LIMITS.grenades;
    case 'sprengmeister': return s.grenadeRadiusMult >= LIMITS.grenadeRadiusMult;
    default: return false;
  }
}

export const grenadeRadius = (s: PlayerStats, base: number) => base * Math.min(LIMITS.grenadeRadiusMult, s.grenadeRadiusMult);

/** Upgrades, die nur eine bestimmte Klasse bekommt. */
const CLASS_ONLY: Partial<Record<UpgradeId, ClassId>> = {
  geschuetzMehr: 'ingenieur',
  geschuetzSchaden: 'ingenieur',
  granateSchaden: 'geologe',
  granateTempo: 'geologe',
  ...Object.fromEntries(Object.entries(CLASS_BONUS).flatMap(([c, ids]) => ids.map((id) => [id, c]))),
};

/** Upgrades, die eine Klasse bekommen kann (ohne Klasse: alle). */
export function upgradePool(classId?: ClassId): UpgradeId[] {
  const all = Object.keys(UPGRADES) as UpgradeId[];
  if (!classId) return all;
  return all.filter((id) => !CLASS_ONLY[id] || CLASS_ONLY[id] === classId);
}

/** Bis zu `count` verschiedene, noch nicht ausgereizte Upgrades. */
export function rollChoices(rng: Rng, owned: Partial<Record<UpgradeId, number>>, count = 3, classId?: ClassId, stats?: PlayerStats): UpgradeId[] {
  const pool = upgradePool(classId).filter((id) => (owned[id] ?? 0) < UPGRADES[id].maxStacks && !(stats && isCapped(id, stats)));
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
    case 'durchschlag': s.pierce += 1; break;
    case 'kugelhagel': s.multishot += 1; break;
    case 'schwarm': s.drones += 1; break;
    case 'ueberladung': s.turretFireRateMult += 0.2; break;
    case 'splittergranate': s.grenadeCount += 1; break;
    case 'sprengmeister': s.grenadeRadiusMult += 0.15; break;
    case 'dornenpanzer': s.thorns += 6; break;
    case 'koloss': s.maxHp += 25; s.armor = Math.min(LIMITS.armor, s.armor + 0.03); s.regen += 0.5; break;
  }
  return s;
}
