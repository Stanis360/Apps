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

/** Startwerte des Soldaten. */
export function baseStats(): PlayerStats {
  return {
    maxHp: BALANCE.player.hp,
    speed: BALANCE.player.speed,
    damageMult: 1,
    fireRateMult: 1,
    pickupRadius: BALANCE.player.pickupRadius,
    turretMax: BALANCE.turret.max,
    turretDamageMult: 1,
    orbitLasers: 0,
    drones: 0,
  };
}
