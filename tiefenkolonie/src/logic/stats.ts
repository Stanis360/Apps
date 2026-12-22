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
  // Klassen-Boni. Soldat:
  critChance: number;
  /** So oft springt eine Kugel nach dem Treffer weiter. */
  ricochet: number;
  /** Mehr Feuerrate kurz nach einem besiegten Gegner. */
  killRush: number;
  /** Mehr Schaden an Bossen und Panzerkäfern. */
  bigGame: number;
  dashVolley: boolean;
  // Ingenieur:
  turretSlow: number;
  turretShield: number;
  droneDamageMult: number;
  turretBlast: number;
  turretTwin: boolean;
  // Geologe:
  emberDps: number;
  /** Mehr Schaden je abgebauter Ader. */
  oreDamage: number;
  oreShield: number;
  /** Sekunden Betäubung durch Explosionen; über 0 stoßen sie auch weg. */
  blastStun: number;
  veinBlast: boolean;
  // Tank:
  stomp: number;
  killHeal: number;
  acidReflect: number;
  /** Mehr Schaden je Gegner in der Nähe. */
  crowdDamage: number;
  ram: number;
  // Käferzähmer:
  /** Käfer zu Beginn; über 0 nur beim Käferzähmer. */
  bugs: number;
  bugSlots: number;
  /** Mehr Leben und Schaden der Käfer. */
  bugPower: number;
  bugHpMult: number;
  eggFaster: number;
  twinEggs: boolean;
  /** Gebissene nehmen so viel mehr Schaden. */
  bugAcid: number;
  bugBlast: number;
  /** Weniger Schaden am Spieler je Käfer in der Nähe. */
  bugGuard: number;
  /** Anteil des Schadens, den nahe Käfer abfangen. */
  bloodBond: number;
  callCooldownMult: number;
  broodMother: boolean;
  // Brenner:
  /** Flammenwerfer statt Kugeln. */
  flame: boolean;
  flameRange: number;
  flameWidth: number;
  /** Mehr Schaden pro Sekunde durch Brand. */
  burnBonus: number;
  burnSec: number;
  /** Brennende sind so viel langsamer. */
  burnSlow: number;
  /** Funkenflug-Stufe. */
  sparks: number;
  /** So viel langsamer wird der Werfer heiß. */
  cooling: number;
  jamSec: number;
  ventBonus: number;
  ventPush: boolean;
  heatShield: number;
  fireFloor: boolean;
  // Blitzwerfer:
  /** Kettenblitz statt Kugeln. */
  lightning: boolean;
  jumps: number;
  /** Mehr Schaden je Sprung, zusätzlich zum Grundwert. */
  jumpGain: number;
  hopRange: number;
  boltRange: number;
  /** Lähmung in Sekunden. */
  shock: number;
  /** Elektrozaun: Schaden je Schlag. */
  fence: number;
  /** Stufe von Volle Ladung. */
  surge: number;
  storm: boolean;
  /** Weniger Schaden durch Säure. */
  acidResist: number;
  rodSec: number;
  rodBlast: number;
  doubleBolt: boolean;
}

export type ClassId = 'soldat' | 'ingenieur' | 'geologe' | 'tank' | 'zaehmer' | 'brenner' | 'blitzwerfer';
export const CLASSES: ClassId[] = ['soldat', 'ingenieur', 'geologe', 'tank', 'zaehmer', 'brenner', 'blitzwerfer'];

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
    critChance: 0, ricochet: 0, killRush: 0, bigGame: 0, dashVolley: false,
    turretSlow: 0, turretShield: 0, droneDamageMult: 1, turretBlast: 0, turretTwin: false,
    emberDps: 0, oreDamage: 0, oreShield: 0, blastStun: 0, veinBlast: false,
    stomp: 0, killHeal: 0, acidReflect: 0, crowdDamage: 0, ram: 0,
    bugs: classId === 'zaehmer' ? BALANCE.bugs.start : 0, bugSlots: 0, bugPower: 0, bugHpMult: 1, eggFaster: 0, twinEggs: false,
    bugAcid: 0, bugBlast: 0, bugGuard: 0, bloodBond: 0, callCooldownMult: 1, broodMother: false,
    flame: classId === 'brenner', flameRange: 0, flameWidth: 1, burnBonus: 0, burnSec: BALANCE.flame.burnSec, burnSlow: 0, sparks: 0,
    cooling: 0, jamSec: BALANCE.flame.jamSec, ventBonus: 0, ventPush: false, heatShield: 0, fireFloor: false,
    lightning: classId === 'blitzwerfer', jumps: 0, jumpGain: 0, hopRange: 0, boltRange: 0, shock: 0, fence: 0, surge: 0, storm: false,
    acidResist: 0, rodSec: BALANCE.lightning.rod.sec, rodBlast: 0, doubleBolt: false,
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

/** Schadensfaktor aus Erzhunger (abgebaute Adern) und Gedränge (Gegner in der Nähe). */
export function situationMult(s: PlayerStats, veinsMined: number, near: number): number {
  return (1 + s.oreDamage * veinsMined) * (1 + s.crowdDamage * Math.min(BALANCE.crowd.max, near));
}

/** Schild fängt Schaden vor dem Leben ab. */
export function absorb(shield: number, amount: number): { shield: number; hp: number } {
  const used = Math.min(shield, amount);
  return { shield: shield - used, hp: amount - used };
}
