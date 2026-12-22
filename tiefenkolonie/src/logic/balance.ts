/** Alle Spielwerte an einem Ort. Startwerte, werden beim Feinschliff angepasst. */
export const BALANCE = {
  player: { hp: 100, speed: 200, pickupRadius: 60 },
  rifle: { damage: 10, intervalMs: 450, range: 420, projectileSpeed: 650, spreadRad: 0.12, extraShotDamage: 0.7 },
  schwaermer: { hp: 10, speed: 115, contactDps: 5, xp: 1 },
  spucker: {
    hp: 30, speed: 65, keepDistance: 260, shotIntervalMs: 2500,
    shotDamage: 10, shotSpeed: 260, xp: 3, contactDps: 8,
  },
  boss: {
    hp: 3000, speed: 70, contactDps: 25, burstIntervalMs: 3000,
    burstCount: 12, shotDamage: 12, shotSpeed: 220, oreDrop: 25,
  },
  panzerkaefer: { hp: 120, speed: 50, contactDps: 12, xp: 4 },
  splitterflieger: { hp: 8, speed: 170, contactDps: 6, xp: 1, swarmMin: 5, swarmMax: 8, swarmEveryMs: 20000, swarmEveryLateMs: 12000, warnMs: 1000 },
  koenigin: {
    hp: 6000, speed: 55, contactDps: 30, xp: 0, oreDrop: 40, glowDrop: 15,
    pillarIntervalMs: 8000, pillarMin: 3, pillarMax: 4, pillarWarnMs: 1000, pillarLifeMs: 10000,
    beamIntervalMs: 5000, beamAimMs: 1000, beamDamage: 35, beamHalfWidth: 18, beamLen: 900,
  },
  /** Schicht 3. Lava und Geysire: Schaden am Spieler je Sekunde bzw. Ausbruch; Schaden an Gegnern wächst mit Gefahr und Tiefe mit. */
  lava: { dps: 15 },
  geysir: { everySec: 7, warnSec: 1, radius: 80, playerDamage: 25, enemyDamage: 120 },
  pfuetze: { sec: 4, radius: 46, playerDps: 10, enemyDps: 30, tickMs: 500, max: 60 },
  glutkaefer: { hp: 60, speed: 55, contactDps: 10, xp: 3 },
  springer: { hp: 30, speed: 80, contactDps: 6, xp: 3, range: 270, everySec: 3, crouchSec: 0.3, flightSec: 0.5, radius: 45, damage: 14 },
  glutwurm: {
    hp: 8750, speed: 230, contactDps: 25, xp: 0, oreDrop: 50, glowDrop: 15,
    digMinSec: 2.4, digMaxSec: 6, warnSec: 1, upSec: 4, burstRadius: 75, burstDamage: 30,
    geyserRange: 115, dazeSec: 3, dazeDamage: 2,
    spitEverySec: 1.5, spitCount: 3, spitFlightSec: 0.9, spitRadius: 40, spitDamage: 12, spitSpread: 110,
  },
  /** Schicht 4. Magnetfelsen ziehen erst alle heran und stoßen sie dann weg; pull in Pixeln pro Sekunde, core = Rand des Felsens. */
  magnet: { restSec: 5, warnSec: 1, pullSec: 2, radius: 135, core: 36, playerPull: 120, enemyPull: 170, playerDamage: 25, enemyDamage: 150, push: 45 },
  rollassel: { hp: 45, speed: 60, contactDps: 6, xp: 3, range: 330, aimSec: 0.8, rollSec: 1, rollSpeed: 430, rollWidth: 13, damage: 16, restSec: 2.5, dazeSec: 3, dazeDamage: 2 },
  kugelfaenger: { hp: 55, speed: 50, contactDps: 8, xp: 4, catchRadius: 115 },
  eisenkoloss: {
    hp: 8000, speed: 80, contactDps: 25, xp: 0, oreDrop: 60, glowDrop: 15,
    plateTaken: 0.3, bareSec: 8, dazeSec: 2, attackEverySec: 2.6,
    throwRange: 340, throwCount: 3, throwSpread: 0.35, throwSpeed: 330, throwOutSec: 0.8, throwRadius: 13, throwDamage: 12,
    stompRange: 150, stompWarnSec: 1, stompRadius: 125, stompDamage: 26,
  },
  /** Schicht 5. Nester stehen fest, spucken Schwärmer aus und bremsen mit Schleim; waveShare: so viel kleiner sind die Wellen ohne Nester. */
  brutnest: { hp: 250, speed: 0, contactDps: 0, xp: 0, amber: 5, slimeRadius: 95, slow: 0.35, everySec: 5, brood: 3, broodStepSec: 75, waveShare: 0.4, aimRange: 200, crowdRange: 70 },
  teiler: { hp: 40, speed: 48, contactDps: 12, xp: 3, pieces: 3 },
  teilerling: { hp: 7, speed: 140, contactDps: 4, xp: 1 },
  amme: { hp: 35, speed: 75, contactDps: 4, xp: 4, keepDistance: 225, healRadius: 110, healPerSec: 12, tickSec: 0.5 },
  urmutter: {
    hp: 12000, speed: 65, contactDps: 25, xp: 0, oreDrop: 80, glowDrop: 25,
    ringEverySec: 2.6, ringShots: 12, ringSpeed: 200, ringDamage: 9,
    beamEverySec: 2.4, beamAimSec: 1, beamLockSec: 0.4, beamHalfWidth: 18, beamLen: 900, beamDamage: 22,
    digSpeed: 230, digMinSec: 2.4, digMaxSec: 6, warnSec: 1, upSec: 3.5, burstRadius: 80, burstDamage: 22,
    nestHp: 600, nestDistance: 105, nestEverySec: 7, nestBrood: 2, healPerSec: 0.006, dazeSec: 4, dazeDamage: 2,
  },
  /** Grubenroboter aus dem Roboterwerk. */
  roboter: { range: 300, speed: 240, mineSec: 2.5, shotRange: 300, shotEverySec: 0.45, shotDamage: 0.25, rescueBelow: 0.3, rescueSec: 5 },
  classes: {
    soldat: { fireRateMult: 1.25, damageMult: 1, turretMax: 0, mineSpeedMult: 1, oreYieldMult: 1, grenades: false, hp: 100, speed: 200, armor: 0, mightPerHp: false, regen: 0 },
    ingenieur: { fireRateMult: 1, damageMult: 0.75, turretMax: 3, mineSpeedMult: 1, oreYieldMult: 1, grenades: false, hp: 100, speed: 200, armor: 0, mightPerHp: false, regen: 0 },
    geologe: { fireRateMult: 1, damageMult: 0.8, turretMax: 0, mineSpeedMult: 2, oreYieldMult: 1.6, grenades: true, hp: 100, speed: 200, armor: 0, mightPerHp: false, regen: 0 },
    tank: { fireRateMult: 1, damageMult: 0.9, turretMax: 0, mineSpeedMult: 1, oreYieldMult: 1, grenades: false, hp: 180, speed: 175, armor: 0.3, mightPerHp: true, regen: 2 },
    zaehmer: { fireRateMult: 1, damageMult: 0.6, turretMax: 0, mineSpeedMult: 1, oreYieldMult: 1, grenades: false, hp: 90, speed: 200, armor: 0, mightPerHp: false, regen: 0 },
    brenner: { fireRateMult: 1, damageMult: 1, turretMax: 0, mineSpeedMult: 1, oreYieldMult: 1, grenades: false, hp: 110, speed: 200, armor: 0, mightPerHp: false, regen: 0 },
    blitzwerfer: { fireRateMult: 1, damageMult: 1, turretMax: 0, mineSpeedMult: 1, oreYieldMult: 1, grenades: false, hp: 95, speed: 200, armor: 0, mightPerHp: false, regen: 0 },
  },
  /** Rüstung höchstens 75 %; Wucht: +1 % Schaden je 5 Leben über 100. */
  armor: { max: 0.75, lowHpThreshold: 0.3 },
  might: { hpPerPercent: 5, baseHp: 100 },
  dash: { cooldownMs: 6000, durationMs: 150, distance: 170 },
  thorns: { intervalMs: 500 },
  adrenalineSec: 3,
  /** Klassen-Boni: feste Werte, die nicht mit den Stufen wachsen. */
  crit: { mult: 2 },
  ricochet: { range: 220, damage: 0.6 },
  killRushSec: 3,
  dashVolley: { shots: 16 },
  /** Bosse werden nur halb so stark gebremst und nie betäubt oder gestoßen. */
  slow: { sec: 1, bossFactor: 0.5 },
  turretShieldRange: 120,
  /** Versetzte Geschütze explodieren erst nach dieser Standzeit, sonst wäre T-Hämmern eine Waffe. */
  turretBlast: { radius: 90, minStandSec: 3 },
  ember: { sec: 3, tickMs: 500 },
  veinBlast: { damage: 3, radius: 1.6 },
  stomp: { intervalMs: 4000, radius: 130 },
  acidReflect: { damage: 3 },
  crowd: { radius: 150, max: 10 },
  ram: { cooldownMs: 500, maxPerDashMs: 3000 },
  /** Käferzähmer. Rudel, Eier, Ruf und Kleine Brutmutter. */
  bugs: {
    start: 2, cap: 5, maxCap: 15, killsPerEgg: 5, hatchSec: 1, twinEvery: 4,
    hp: 30, dps: 16, speed: 190, radius: 12, biteMs: 250, reach: 5,
    sight: 260, leash: 380, lostRange: 900, decoyRange: 45,
    guardRange: 130, guardMax: 0.5, acidSec: 3, blastRadius: 70,
    call: { cooldownSec: 10, sec: 3, damage: 2, speed: 420 },
    brood: { hp: 600, dps: 80, speed: 150, radius: 26, returnSec: 20 },
  },
  /** Brenner. Flamme und Brand in Schaden pro Sekunde, Hitze in Sekunden bis voll bzw. leer. */
  flame: {
    range: 130, halfAngle: 0.4, dps: 20, tickMs: 150, turnSpeed: 9, touch: 14,
    burnDps: 6, burnSec: 3, burnTickMs: 500, sparkStep: 45,
    heatSec: 5, coolSec: 2, jamSec: 1.5,
    vent: { minHeat: 0.3, damage: 60, radius: 150, stunSec: 1 },
    floor: { dps: 30, sec: 4, radius: 150 },
  },
  /** Blitzwerfer. Kette, Ableiter, Elektrozaun und Gewitter. */
  lightning: {
    intervalSec: 1, range: 260, damage: 12, jumps: 3, maxJumps: 12, hop: 110, jumpGain: 0.15, doubleEvery: 4, fenceSec: 1,
    rod: { sec: 6, cooldownSec: 12, blastRadius: 110 },
    storm: { everySec: 4, targets: 6, damage: 40, radius: 420 },
  },
  grenade: { intervalMs: 3000, damage: 30, radius: 75, range: 350, flightMs: 550 },
  turret: { max: 3, damage: 8, intervalMs: 400, range: 300, hp: 80 },
  orbitLaser: { radius: 90, damage: 15, hitCooldownMs: 300, speedRadPerSec: 3 },
  drone: { intervalMs: 800, range: 300, damage: 6 },
  ore: { mineSeconds: 2, orePerVein: 5, xpPerVein: 6, mineRange: 48, respawnSeconds: 40, maxVeins: 6, respawnMinDistance: 200 },
  elevator: { extractSeconds: 3 },
  spawner: { minSpawnDistance: 400 },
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
