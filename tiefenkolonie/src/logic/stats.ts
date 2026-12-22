import { BALANCE } from './balance';

export interface PlayerStats {
  maxHp: number;
  speed: number;
  damageMult: number;
  fireRateMult: number;
  pickupRadius: number;
  turretMax: number;
  turretDamageMult: number;
  orbitLasers: number;
  drones: number;
  mineSpeedMult: number;
  oreYieldMult: number;
  grenades: boolean;
  grenadeDamageMult: number;
  grenadeRateMult: number;
  /** Anteil weniger Schaden (0 … 0,75). */
  armor: number;
  /** Tank: Schaden wächst mit den maximalen Leben. */
  mightPerHp: boolean;
  pierce: number;
  multishot: number;
  thorns: number;
  thornsMult: number;
  grenadeCount: number;
  grenadeRadiusMult: number;
  grenadeRangeMult: number;
  turretFireRateMult: number;
  turretHpMult: number;
  turretRegen: number;
  /** Leben pro Sekunde, die von selbst zurückkommen (Tank). */
  regen: number;
  dashCooldownMult: number;
  dashKnock: number;
  adrenaline: number;
  lowHpArmor: number;
  oreXp: boolean;
}

export type ClassId = 'soldat' | 'ingenieur' | 'geologe' | 'tank';
export const CLASSES: ClassId[] = ['soldat', 'ingenieur', 'geologe', 'tank'];

/** Startwerte je Klasse. */
export function baseStats(classId: ClassId = 'soldat'): PlayerStats {
  const c = BALANCE.classes[classId];
  return {
    maxHp: c.hp,
    speed: c.speed,
    damageMult: c.damageMult,
    fireRateMult: c.fireRateMult,
    pickupRadius: BALANCE.player.pickupRadius,
    turretMax: c.turretMax,
    turretDamageMult: 1,
    orbitLasers: 0,
    drones: 0,
    mineSpeedMult: c.mineSpeedMult,
    oreYieldMult: c.oreYieldMult,
    grenades: c.grenades,
    grenadeDamageMult: 1,
    grenadeRateMult: 1,
    armor: c.armor,
    mightPerHp: c.mightPerHp,
    pierce: 0,
    multishot: 0,
    thorns: 0,
    thornsMult: 1,
    grenadeCount: 1,
    grenadeRadiusMult: 1,
    grenadeRangeMult: 1,
    turretFireRateMult: 1,
    turretHpMult: 1,
    turretRegen: 0,
    regen: c.regen,
    dashCooldownMult: 1,
    dashKnock: 0,
    adrenaline: 0,
    lowHpArmor: 0,
    oreXp: false,
  };
}

/** Schadensfaktor der Waffe inklusive Wucht (Tank). */
export function weaponDamageMult(s: PlayerStats): number {
  if (!s.mightPerHp) return s.damageMult;
  const bonus = Math.max(0, s.maxHp - BALANCE.might.baseHp) / BALANCE.might.hpPerPercent / 100;
  return s.damageMult * (1 + bonus);
}

/** Schaden nach Rüstung; hpFrac = aktuelle Leben / maximale Leben. */
export function damageTaken(s: PlayerStats, raw: number, hpFrac: number): number {
  let armor = s.armor + (hpFrac < BALANCE.armor.lowHpThreshold ? s.lowHpArmor : 0);
  armor = Math.min(BALANCE.armor.max, Math.max(0, armor));
  return raw * (1 - armor);
}
