import type { Rng } from './rng';
import { bugCap } from './bugs';
import { jumpCount } from './lightning';
import { BALANCE } from './balance';
import type { ClassId, PlayerStats } from './stats';

export type UpgradeId =
  | 'schaden' | 'feuerrate' | 'tempo' | 'leben' | 'magnet'
  | 'kreiselLaser' | 'drohne' | 'geschuetzMehr' | 'geschuetzSchaden'
  | 'granateSchaden' | 'granateTempo'
  | 'durchschlag' | 'kugelhagel' | 'schwarm' | 'ueberladung'
  | 'splittergranate' | 'sprengmeister' | 'dornenpanzer' | 'koloss'
  | 'schwachstelle' | 'querschlaeger' | 'blutrausch' | 'grosswild' | 'kugelsturm'
  | 'frost' | 'schutzfeld' | 'drohnentuning' | 'selbstzerstoerung' | 'zwilling'
  | 'glutboden' | 'erzhunger' | 'steinhaut' | 'druckwelle' | 'aderbombe'
  | 'stampfer' | 'lebensraub' | 'saeurespiegel' | 'gedraenge' | 'rammbock'
  | 'grossesRudel' | 'brutpflege' | 'schnelleBrut' | 'saeurebiss' | 'platzer' | 'leibwache' | 'kleineBrutmutter'
  | 'brandsatz' | 'druckventil' | 'langeDuese' | 'funkenflug' | 'kuehlrippen' | 'hitzeschild' | 'feuerwalze'
  | 'ueberspringen' | 'hochspannung' | 'weiterFunke' | 'laehmung' | 'elektrozaun' | 'volleLadung' | 'gewitter';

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
  schwachstelle: { maxStacks: 5 },
  querschlaeger: { maxStacks: 3 },
  blutrausch: { maxStacks: 5 },
  grosswild: { maxStacks: Infinity },
  frost: { maxStacks: 3 },
  schutzfeld: { maxStacks: 3 },
  drohnentuning: { maxStacks: Infinity },
  selbstzerstoerung: { maxStacks: Infinity },
  glutboden: { maxStacks: Infinity },
  erzhunger: { maxStacks: Infinity },
  steinhaut: { maxStacks: Infinity },
  druckwelle: { maxStacks: 3 },
  stampfer: { maxStacks: Infinity },
  lebensraub: { maxStacks: 3 },
  saeurespiegel: { maxStacks: 4 },
  gedraenge: { maxStacks: Infinity },
  grossesRudel: { maxStacks: Infinity },
  brutpflege: { maxStacks: Infinity },
  schnelleBrut: { maxStacks: 3 },
  saeurebiss: { maxStacks: 3 },
  platzer: { maxStacks: Infinity },
  leibwache: { maxStacks: 3 },
  brandsatz: { maxStacks: Infinity },
  druckventil: { maxStacks: Infinity },
  langeDuese: { maxStacks: 3 },
  funkenflug: { maxStacks: 3 },
  kuehlrippen: { maxStacks: 3 },
  hitzeschild: { maxStacks: 3 },
  ueberspringen: { maxStacks: Infinity },
  hochspannung: { maxStacks: Infinity },
  weiterFunke: { maxStacks: 3 },
  laehmung: { maxStacks: 3 },
  elektrozaun: { maxStacks: Infinity },
  volleLadung: { maxStacks: 3 },
  // Meisterkarten: einmal je Einsatz
  kugelsturm: { maxStacks: 1 },
  zwilling: { maxStacks: 1 },
  aderbombe: { maxStacks: 1 },
  rammbock: { maxStacks: 1 },
  kleineBrutmutter: { maxStacks: 1 },
  feuerwalze: { maxStacks: 1 },
  gewitter: { maxStacks: 1 },
};

/** Die zwei unbegrenzten Boni jeder Klasse. */
export const CLASS_BONUS: Record<ClassId, UpgradeId[]> = {
  soldat: ['durchschlag', 'kugelhagel'],
  ingenieur: ['schwarm', 'ueberladung'],
  geologe: ['splittergranate', 'sprengmeister'],
  tank: ['dornenpanzer', 'koloss'],
  zaehmer: ['grossesRudel', 'brutpflege'],
  brenner: ['brandsatz', 'druckventil'],
  blitzwerfer: ['ueberspringen', 'hochspannung'],
};

/** Vier weitere Boni je Klasse. */
export const CLASS_EXTRA: Record<ClassId, UpgradeId[]> = {
  soldat: ['schwachstelle', 'querschlaeger', 'blutrausch', 'grosswild'],
  ingenieur: ['frost', 'schutzfeld', 'drohnentuning', 'selbstzerstoerung'],
  geologe: ['glutboden', 'erzhunger', 'steinhaut', 'druckwelle'],
  tank: ['stampfer', 'lebensraub', 'saeurespiegel', 'gedraenge'],
  zaehmer: ['schnelleBrut', 'saeurebiss', 'platzer', 'leibwache'],
  brenner: ['langeDuese', 'funkenflug', 'kuehlrippen', 'hitzeschild'],
  blitzwerfer: ['weiterFunke', 'laehmung', 'elektrozaun', 'volleLadung'],
};

/** Die Meisterkarte jeder Klasse: ab MASTER_LEVEL, dort sicher dabei, einmal je Einsatz. */
export const CLASS_MASTER: Record<ClassId, UpgradeId> = {
  soldat: 'kugelsturm', ingenieur: 'zwilling', geologe: 'aderbombe', tank: 'rammbock', zaehmer: 'kleineBrutmutter', brenner: 'feuerwalze', blitzwerfer: 'gewitter',
};
export const MASTER_LEVEL = 8;
const MASTERS = Object.values(CLASS_MASTER);
export const isMaster = (id: UpgradeId) => MASTERS.includes(id);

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
    case 'grossesRudel': return bugCap(s) >= BALANCE.bugs.maxCap;
    case 'ueberspringen': return jumpCount(s) >= BALANCE.lightning.maxJumps;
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
  ...Object.fromEntries([...Object.entries(CLASS_BONUS), ...Object.entries(CLASS_EXTRA), ...Object.entries(CLASS_MASTER).map(([c, id]) => [c, [id]] as [string, UpgradeId[]])].flatMap(([c, ids]) => ids.map((id) => [id, c]))),
};

/** Gehört die Karte nur einer Klasse? */
export const isClassCard = (id: UpgradeId) => !!CLASS_ONLY[id];

/** Upgrades, die eine Klasse bekommen kann (ohne Klasse: alle). */
export function upgradePool(classId?: ClassId): UpgradeId[] {
  const all = Object.keys(UPGRADES) as UpgradeId[];
  if (!classId) return all;
  return all.filter((id) => !CLASS_ONLY[id] || CLASS_ONLY[id] === classId);
}

/**
 * Bis zu `count` verschiedene, noch nicht ausgereizte Upgrades für den Aufstieg auf `level`.
 * Mit Klasse ist mindestens eine Karte dieser Klasse dabei, auf MASTER_LEVEL die Meisterkarte.
 */
export function rollChoices(rng: Rng, owned: Partial<Record<UpgradeId, number>>, count = 3, classId?: ClassId, stats?: PlayerStats, level = Infinity): UpgradeId[] {
  const pool = upgradePool(classId).filter((id) => (owned[id] ?? 0) < UPGRADES[id].maxStacks
    && !(stats && isCapped(id, stats)) && !(isMaster(id) && level < MASTER_LEVEL));
  const out: UpgradeId[] = [];
  const take = (from: UpgradeId[]) => {
    const id = from[Math.floor(rng() * from.length)];
    pool.splice(pool.indexOf(id), 1);
    out.push(id);
  };
  if (classId && count > 0) {
    const master = CLASS_MASTER[classId];
    const own = level === MASTER_LEVEL && pool.includes(master) ? [master] : pool.filter(isClassCard);
    if (own.length) take(own);
  }
  while (out.length < count && pool.length) take(pool);
  // die sichere Karte soll nicht immer links liegen
  if (classId && out.length > 1) {
    const i = Math.floor(rng() * out.length);
    [out[0], out[i]] = [out[i], out[0]];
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
    case 'schwachstelle': s.critChance += 0.1; break;
    case 'querschlaeger': s.ricochet += 1; break;
    case 'blutrausch': s.killRush += 0.1; break;
    case 'grosswild': s.bigGame += 0.2; break;
    case 'kugelsturm': s.dashVolley = true; break;
    case 'frost': s.turretSlow += 0.2; break;
    case 'schutzfeld': s.turretShield += 0.15; break;
    case 'drohnentuning': s.droneDamageMult += 0.25; break;
    case 'selbstzerstoerung': s.turretBlast += 60; break;
    case 'zwilling': s.turretTwin = true; break;
    case 'glutboden': s.emberDps += 10; break;
    case 'erzhunger': s.oreDamage += 0.03; break;
    case 'steinhaut': s.oreShield += 25; break;
    case 'druckwelle': s.blastStun += 0.5; break;
    case 'aderbombe': s.veinBlast = true; break;
    case 'stampfer': s.stomp += 20; break;
    case 'lebensraub': s.killHeal += 1; break;
    case 'saeurespiegel': s.acidReflect += 0.25; break;
    case 'gedraenge': s.crowdDamage += 0.02; break;
    case 'rammbock': s.ram += 60; break;
    case 'grossesRudel': s.bugSlots += 1; break;
    case 'brutpflege': s.bugPower += 0.25; break;
    case 'schnelleBrut': s.eggFaster += 1; break;
    case 'saeurebiss': s.bugAcid += 0.1; break;
    case 'platzer': s.bugBlast += 40; break;
    case 'leibwache': s.bugGuard += 0.02; break;
    case 'kleineBrutmutter': s.broodMother = true; break;
    case 'brandsatz': s.burnBonus += 3; break;
    case 'druckventil': s.ventBonus += 25; break;
    case 'langeDuese': s.flameRange += 0.15; break;
    case 'funkenflug': s.sparks += 1; break;
    case 'kuehlrippen': s.cooling += 0.15; break;
    case 'hitzeschild': s.heatShield += 0.08; break;
    case 'feuerwalze': s.fireFloor = true; break;
    case 'ueberspringen': s.jumps += 1; break;
    case 'hochspannung': s.jumpGain += 0.05; break;
    case 'weiterFunke': s.hopRange += 0.2; break;
    case 'laehmung': s.shock += 0.2; break;
    case 'elektrozaun': s.fence += 15; break;
    case 'volleLadung': s.surge += 1; break;
    case 'gewitter': s.storm = true; break;
    case 'dornenpanzer': s.thorns += 6; break;
    case 'koloss': s.maxHp += 25; s.armor = Math.min(LIMITS.armor, s.armor + 0.03); s.regen += 0.5; break;
  }
  return s;
}
