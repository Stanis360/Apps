import { ZONES } from './baseMap';
import { MAX_TIER, START_STOCK, forgeCost, storageUpgradeCost, type Factory, type GearKind } from './factory';

import { CLASSES, type ClassId } from './stats';

export const PRESTIGE_KEY = 'tiefenkolonie.prestige';
export const CRYSTAL_PER_STAR = 100;
export const POWER_COST = 3;

export type StarId =
  | 'startkapital' | 'schnelleBaender' | 'flotteMaschinen'
  | 'notvorrat' | 'landrecht' | 'altePlaene'
  | 'reicheAdern' | 'vierteWahl' | 'zweiteChance';
export type StarColumn = 'fabrik' | 'kolonie' | 'einsatz';

/** Je Spalte von oben nach unten kaufen; Reihe n kostet n Sterne. */
export const STAR_TREE: Record<StarColumn, StarId[]> = {
  fabrik: ['startkapital', 'schnelleBaender', 'flotteMaschinen'],
  kolonie: ['notvorrat', 'landrecht', 'altePlaene'],
  einsatz: ['reicheAdern', 'vierteWahl', 'zweiteChance'],
};
const COLUMNS = Object.values(STAR_TREE);

export interface Prestige {
  /** Alle je verdienten Sterne. */
  stars: number;
  bought: StarId[];
  /** Stufen Sternenkraft. */
  power: number;
  /** Wie oft neu gegründet wurde; zugleich die höchste freie Gefahrenstufe. */
  founded: number;
  /** Kristallerz aus Einsätzen in dieser Kolonie. */
  earned: number;
  queenBeaten: boolean;
  /** Gewählte Gefahrenstufe. */
  danger: number;
}

export function emptyPrestige(): Prestige {
  return { stars: 0, bought: [], power: 0, founded: 0, earned: 0, queenBeaten: false, danger: 0 };
}

export const starRow = (id: StarId) => COLUMNS.find((c) => c.includes(id))!.indexOf(id) + 1;
export const starCost = starRow;

export function freeStars(p: Prestige): number {
  return p.stars - p.bought.reduce((a, id) => a + starCost(id), 0) - p.power * POWER_COST;
}

/** Ist der Bonus darüber schon gekauft? */
export function isStarOpen(p: Prestige, id: StarId): boolean {
  const col = COLUMNS.find((c) => c.includes(id))!, i = col.indexOf(id);
  return i === 0 || p.bought.includes(col[i - 1]);
}

export function canBuyStar(p: Prestige, id: StarId): boolean {
  return !p.bought.includes(id) && isStarOpen(p, id) && freeStars(p) >= starCost(id);
}

export function buyStar(p: Prestige, id: StarId): boolean {
  if (!canBuyStar(p, id)) return false;
  p.bought.push(id);
  return true;
}

export function buyPower(p: Prestige): boolean {
  if (freeStars(p) < POWER_COST) return false;
  p.power++;
  return true;
}

/** Sterne, die eine Neugründung jetzt bringt. */
export const pendingStars = (p: Prestige) => Math.floor(p.earned / CRYSTAL_PER_STAR);
export const canFound = (p: Prestige) => p.queenBeaten && pendingStars(p) > 0;

/** Ab der wievielten Neugründung eine Klasse frei ist; ohne Eintrag von Anfang an. */
export const CLASS_FOUNDED: Partial<Record<ClassId, number>> = { zaehmer: 1, brenner: 2, blitzwerfer: 3 };
export const isClassUnlocked = (p: Prestige, c: ClassId) => p.founded >= (CLASS_FOUNDED[c] ?? 0);
/** Klasse, die genau die n-te Neugründung freischaltet. */
export const classUnlockedBy = (founded: number) => CLASSES.find((c) => CLASS_FOUNDED[c] === founded);

/** Faktoren einer Gefahrenstufe. */
export function dangerMult(danger: number): { hp: number; dmg: number; ore: number } {
  return { hp: 1 + 0.25 * danger, dmg: 1 + 0.15 * danger, ore: 1 + 0.25 * danger };
}

/** Kristallerz am Ende des Einsatzes mit Gefahr, Reichen Adern und einem weiteren Faktor (Wache Höhle). */
export function bonusOre(ore: number, danger: number, bought: StarId[], extra = 1): number {
  // 1e-6: 10 × 1,2 × 1,25 soll nicht wegen Rundung auf 14 fallen
  return Math.floor(ore * dangerMult(danger).ore * (bought.includes('reicheAdern') ? 1.2 : 1) * extra + 1e-6);
}

/** Sternenkraft: Faktor auf jeden Schaden und auf das Startleben. */
export const powerMult = (p: Prestige) => 1 + 0.05 * p.power;

/** Dauerhafte Tempo-Boni auf eine Fabrik setzen (nach Laden, Gründen und Kaufen). */
export function applyFactoryBonus(f: Factory, p: Prestige) {
  f.beltTicks = p.bought.includes('schnelleBaender') ? 2 : 4;
  f.machineBoost = p.bought.includes('flotteMaschinen') ? 1.25 : 1;
}

/** Einmaliger Start-Bonus: beim Kauf für die laufende Kolonie, beim Gründen für die neue. */
export function grantStartBonus(f: Factory, id: StarId) {
  switch (id) {
    case 'startkapital':
      f.stock.eisenbarren += 100 - START_STOCK.eisenbarren;
      f.stock.kupferbarren += 60 - START_STOCK.kupferbarren;
      break;
    case 'notvorrat': f.stock.kristallerz += 60; break;
    case 'landrecht': f.unlocked.add('west'); break;
    case 'altePlaene':
      for (const g of ['waffe', 'ruestung'] as GearKind[]) f.tiers[g] = Math.max(2, f.tiers[g]);
      break;
  }
}

/** Kristallerz, das in Lager, Stufen und Gebieten einer Fabrik steckt (für Spielstände von vor Prestige). */
export function crystalInFactory(f: Factory): number {
  let n = f.stock.kristallerz;
  for (const g of ['waffe', 'ruestung'] as GearKind[]) {
    for (let t = 1; t < Math.min(f.tiers[g], MAX_TIER); t++) n += forgeCost(g, t)!.crystal;
  }
  for (let t = 1; t < f.storageTier; t++) n += storageUpgradeCost(t) ?? 0;
  for (const z of ZONES) if (f.unlocked.has(z.id) && z.cost.item === 'kristallerz') n += z.cost.n;
  return n;
}

const isCount = (v: unknown): v is number => typeof v === 'number' && Number.isSafeInteger(v) && v >= 0;

/** Lädt Prestige; fehlt es oder ist es kaputt, wird die laufende Kolonie aus Fabrik und Bossen zurückgerechnet. */
export function loadPrestige(storage: Storage | null, f: Factory, queenBeaten: boolean): Prestige {
  const fresh = (): Prestige => ({ ...emptyPrestige(), earned: crystalInFactory(f), queenBeaten });
  try {
    const raw = storage?.getItem(PRESTIGE_KEY);
    if (!raw) return fresh();
    const d = JSON.parse(raw);
    if (!d || typeof d !== 'object') return fresh();
    if (![d.stars, d.power, d.founded, d.earned].every(isCount) || !Array.isArray(d.bought)) return fresh();
    const p: Prestige = { ...emptyPrestige(), stars: d.stars, founded: d.founded, earned: d.earned, queenBeaten: d.queenBeaten === true };
    p.danger = isCount(d.danger) ? Math.min(d.danger, p.founded) : 0;
    // nach Reihe neu kaufen: was gegen die Regeln verstößt, fällt weg
    const known = COLUMNS.flat().filter((id) => d.bought.includes(id)).sort((a, b) => starRow(a) - starRow(b));
    for (const id of known) buyStar(p, id);
    p.power = Math.min(d.power, Math.floor(freeStars(p) / POWER_COST));
    return p;
  } catch {
    return fresh();
  }
}

export function writePrestige(storage: Storage | null, p: Prestige) {
  try { storage?.setItem(PRESTIGE_KEY, JSON.stringify(p)); } catch { /* Speicher voll oder gesperrt */ }
}
