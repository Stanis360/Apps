/** Alle Spielwerte an einem Ort. Startwerte, werden beim Feinschliff angepasst. */
export const BALANCE = {
  player: { hp: 100, speed: 200, pickupRadius: 60 },
  rifle: { damage: 10, intervalMs: 450, range: 420, projectileSpeed: 650 },
  schwaermer: { hp: 10, speed: 115, contactDps: 5, xp: 1 },
  spucker: {
    hp: 30, speed: 65, keepDistance: 260, shotIntervalMs: 2500,
    shotDamage: 10, shotSpeed: 260, xp: 3, contactDps: 8,
  },
  boss: {
    hp: 3000, speed: 70, contactDps: 25, burstIntervalMs: 3000,
    burstCount: 12, shotDamage: 12, shotSpeed: 220, oreDrop: 25,
  },
  classes: {
    soldat: { fireRateMult: 1.25, damageMult: 1, turretMax: 0 },
    ingenieur: { fireRateMult: 1, damageMult: 0.75, turretMax: 3 },
  },
  turret: { max: 3, damage: 8, intervalMs: 400, range: 300, hp: 80 },
  orbitLaser: { radius: 90, damage: 15, hitCooldownMs: 300, speedRadPerSec: 3 },
  drone: { intervalMs: 800, range: 300, damage: 6 },
  ore: { mineSeconds: 2, orePerVein: 5, mineRange: 48, respawnSeconds: 40, maxVeins: 6, respawnMinDistance: 200 },
  elevator: { extractSeconds: 3 },
  spawner: { maxAlive: 300, minSpawnDistance: 400 },
  loot: { deathKeepRatio: 0.5 },
} as const;

export function isFastMode(search: string): boolean {
  return new URLSearchParams(search).get('schnell') === '1';
}

export function isTestMode(search: string): boolean {
  return new URLSearchParams(search).get('test') === '1';
}

export function runLengthSec(fast: boolean): number {
  return fast ? 60 : 360;
}
