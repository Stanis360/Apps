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
}

export type ClassId = 'soldat' | 'ingenieur';
export const CLASSES: ClassId[] = ['soldat', 'ingenieur'];

/** Startwerte je Klasse. */
export function baseStats(classId: ClassId = 'soldat'): PlayerStats {
  const c = BALANCE.classes[classId];
  return {
    maxHp: BALANCE.player.hp,
    speed: BALANCE.player.speed,
    damageMult: c.damageMult,
    fireRateMult: c.fireRateMult,
    pickupRadius: BALANCE.player.pickupRadius,
    turretMax: c.turretMax,
    turretDamageMult: 1,
    orbitLasers: 0,
    drones: 0,
  };
}
