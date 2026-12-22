import type { ClassId, PlayerStats } from './stats';
import type { LayerId } from './layers';
import type { UpgradeId } from './upgrades';
import { BALANCE } from './balance';

export type SkillId =
  | 'ruhigeHand' | 'schnellabzug' | 'sprinter' | 'vollmantel' | 'adrenalin' | 'doppellauf'
  | 'startdrohne' | 'feinmechanik' | 'vierterTurm' | 'robusteTuerme' | 'schwarmlogik' | 'selbstreparatur'
  | 'erzspuerer' | 'sprengkopf' | 'schnellbohrer' | 'weitwurf' | 'kettenreaktion' | 'erzrausch'
  | 'dornen' | 'dickeHaut' | 'bollwerk' | 'schulterstoss' | 'unbeugsam' | 'dornenkoenig'
  | 'handaufzucht' | 'zaeheBrut' | 'lauterRuf' | 'groesseresNest' | 'zwillingsei' | 'blutsband'
  | 'schutzanzug' | 'zunder' | 'schnellkuehlung' | 'breiteDuese' | 'rueckstoss' | 'verbrannteErde'
  | 'gummistiefel' | 'langerArm' | 'festerStand' | 'schnelllader' | 'doppelblitz' | 'letzterKnall';

export interface Skill { id: SkillId; row: 1 | 2 | 3; cost: number }

const tree = (ids: SkillId[]): Skill[] =>
  ids.map((id, i) => { const row = (Math.floor(i / 2) + 1) as 1 | 2 | 3; return { id, row, cost: row }; });

/** Je Klasse 6 Fähigkeiten: zwei pro Reihe, Reihe n kostet n Punkte. */
export const SKILLS: Record<ClassId, Skill[]> = {
  soldat: tree(['ruhigeHand', 'schnellabzug', 'sprinter', 'vollmantel', 'adrenalin', 'doppellauf']),
  ingenieur: tree(['startdrohne', 'feinmechanik', 'vierterTurm', 'robusteTuerme', 'schwarmlogik', 'selbstreparatur']),
  geologe: tree(['erzspuerer', 'sprengkopf', 'schnellbohrer', 'weitwurf', 'kettenreaktion', 'erzrausch']),
  tank: tree(['dornen', 'dickeHaut', 'bollwerk', 'schulterstoss', 'unbeugsam', 'dornenkoenig']),
  zaehmer: tree(['handaufzucht', 'zaeheBrut', 'lauterRuf', 'groesseresNest', 'zwillingsei', 'blutsband']),
  brenner: tree(['schutzanzug', 'zunder', 'schnellkuehlung', 'breiteDuese', 'rueckstoss', 'verbrannteErde']),
  blitzwerfer: tree(['gummistiefel', 'langerArm', 'festerStand', 'schnelllader', 'doppelblitz', 'letzterKnall']),
};

export const XP_PER_POINT = 5;

export interface ClassProgress { xp: Record<ClassId, number>; bought: Record<ClassId, SkillId[]>; bossesBeaten: LayerId[] }

export function emptyProgress(): ClassProgress {
  return {
    xp: { soldat: 0, ingenieur: 0, geologe: 0, tank: 0, zaehmer: 0, brenner: 0, blitzwerfer: 0 },
    bought: { soldat: [], ingenieur: [], geologe: [], tank: [], zaehmer: [], brenner: [], blitzwerfer: [] },
    bossesBeaten: [],
  };
}

/** Start-Skills als Stufen der passenden unbegrenzten Klassen-Boni, damit die Level-up-Karten richtig zählen. */
export function startUpgrades(c: ClassId, bought: SkillId[]): Partial<Record<UpgradeId, number>> {
  const map: Partial<Record<SkillId, UpgradeId>> = { dornen: 'dornenpanzer', startdrohne: 'schwarm', schwarmlogik: 'schwarm', groesseresNest: 'grossesRudel' };
  const out: Partial<Record<UpgradeId, number>> = {};
  for (const id of bought) {
    const u = map[id];
    if (u && skillOf(c, id)) out[u] = (out[u] ?? 0) + 1;
  }
  return out;
}

/** Schicht 1 ist immer frei; Schicht n nach dem Sieg über den Boss von Schicht n − 1. */
export function isLayerUnlocked(p: ClassProgress, layer: LayerId): boolean {
  return layer === 1 || p.bossesBeaten.includes((layer - 1) as LayerId);
}

export const skillOf = (c: ClassId, id: SkillId) => SKILLS[c].find((s) => s.id === id);

export const skillPoints = (p: ClassProgress, c: ClassId) => Math.floor(p.xp[c] / XP_PER_POINT);

export function freePoints(p: ClassProgress, c: ClassId): number {
  const spent = p.bought[c].reduce((a, id) => a + (skillOf(c, id)?.cost ?? 0), 0);
  return skillPoints(p, c) - spent;
}

export function canBuy(p: ClassProgress, c: ClassId, id: SkillId): boolean {
  const sk = skillOf(c, id);
  if (!sk || p.bought[c].includes(id)) return false;
  if (freePoints(p, c) < sk.cost) return false;
  if (sk.row === 1) return true;
  return p.bought[c].some((b) => skillOf(c, b)?.row === sk.row - 1);
}

export function buy(p: ClassProgress, c: ClassId, id: SkillId): boolean {
  if (!canBuy(p, c, id)) return false;
  p.bought[c].push(id);
  return true;
}

/** Setzt den Baum einer Klasse kostenlos zurück. */
export function refund(p: ClassProgress, c: ClassId) {
  p.bought[c] = [];
}

/** Klassen-Erfahrung eines Einsatzes: Levelaufstiege, bei Tod die Hälfte. */
export function runClassXp(level: number, outcome: 'flucht' | 'sieg' | 'tod'): number {
  const xp = Math.max(0, level - 1);
  return outcome === 'tod' ? Math.floor(xp / 2) : xp;
}

/** Wendet gekaufte Fähigkeiten an; fremde Fähigkeiten werden ignoriert. */
export function applySkills(stats: PlayerStats, c: ClassId, bought: SkillId[]): PlayerStats {
  const s = { ...stats };
  for (const id of bought) {
    if (!skillOf(c, id)) continue;
    switch (id) {
      case 'ruhigeHand': s.damageMult += 0.1; break;
      case 'schnellabzug': s.fireRateMult += 0.1; break;
      case 'sprinter': s.dashCooldownMult -= 0.25; break; // 6 s → 4,5 s
      case 'vollmantel': s.pierce += 1; break;
      case 'adrenalin': s.adrenaline += 0.4; break;
      case 'doppellauf': s.multishot += 1; break;
      case 'startdrohne': s.drones += 1; break;
      case 'feinmechanik': s.turretDamageMult += 0.15; break;
      case 'vierterTurm': s.turretMax += 1; break;
      case 'robusteTuerme': s.turretHpMult += 0.5; break;
      case 'schwarmlogik': s.drones += 1; break;
      case 'selbstreparatur': s.turretRegen += 5; break;
      case 'erzspuerer': s.oreYieldMult *= 1.2; break;
      case 'sprengkopf': s.grenadeDamageMult += 0.15; break;
      case 'schnellbohrer': s.mineSpeedMult *= 1.3; break;
      case 'weitwurf': s.grenadeRangeMult += 0.3; break;
      case 'kettenreaktion': s.grenadeCount += 1; break;
      case 'erzrausch': s.oreXp = true; break;
      case 'dornen': s.thorns += 6; break;
      case 'dickeHaut': s.armor = Math.min(BALANCE.armor.max, s.armor + 0.05); break;
      case 'bollwerk': s.maxHp += 40; break;
      case 'schulterstoss': s.dashKnock += 20; break;
      case 'unbeugsam': s.lowHpArmor += 0.2; break;
      case 'dornenkoenig': s.thornsMult *= 2; break;
      case 'gummistiefel': s.acidResist += 0.25; break;
      case 'langerArm': s.boltRange += 50; break;
      case 'festerStand': s.rodSec += 3; break;
      case 'schnelllader': s.fireRateMult += 0.1; break;
      case 'doppelblitz': s.doubleBolt = true; break;
      case 'letzterKnall': s.rodBlast += 80; break;
      case 'schutzanzug': s.maxHp += 20; break;
      case 'zunder': s.burnSec += 1.5; break;
      case 'schnellkuehlung': s.jamSec = 0.8; break;
      case 'breiteDuese': s.flameWidth += 1 / 3; break;
      case 'rueckstoss': s.ventPush = true; break;
      case 'verbrannteErde': s.burnSlow += 0.15; break;
      case 'handaufzucht': s.bugs += 2; break;
      case 'zaeheBrut': s.bugHpMult += 0.2; break;
      case 'lauterRuf': s.callCooldownMult -= 0.3; break; // 10 s → 7 s
      case 'groesseresNest': s.bugSlots += 1; break;
      case 'zwillingsei': s.twinEggs = true; break;
      case 'blutsband': s.bloodBond += 0.25; break;
    }
  }
  return s;
}
