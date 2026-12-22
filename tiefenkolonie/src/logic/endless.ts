import type { BossKind, LayerId } from './layers';
import { LAYER_IDS, LAYERS } from './layers';
import type { ClassProgress } from './skills';
import { CLASSES, type ClassId } from './stats';

export const ENDLESS_KEY = 'tiefenkolonie.endlos';

/** Endlosmodus: nach dem Boss geht es Tiefe für Tiefe weiter. Tiefe 0 ist der normale Einsatz. */
export const ENDLESS = {
  /** Je Tiefe malgenommen: Gefahrenstufen wachsen nur gleichmäßig und holen die Level-up-Boni nie ein. */
  hpGrowth: 1.5,
  dmgGrowth: 1.2,
  depthSec: 180,
  fastDepthSec: 30,
  /** Wellen starten so stark wie an dieser Stelle eines normalen Einsatzes. */
  waveFrom: 0.5,
  twoBossesFrom: 5,
  /** Boss in den Tiefen: ab afterSec alle everySec eine Stufe wütender, ohne Obergrenze beim Schaden. */
  rage: { afterSec: 60, everySec: 20, dmg: 1.4, speed: 0.1, speedMax: 1.6 },
};

/** Wutstufe eines Bosses nach so vielen Sekunden, 0 = ruhig. Im normalen Einsatz (Tiefe 0) wird er nie wütend. */
export function rageLevel(aliveSec: number, depth: number): number {
  const R = ENDLESS.rage;
  return depth > 0 && aliveSec >= R.afterSec ? Math.floor((aliveSec - R.afterSec) / R.everySec) + 1 : 0;
}

export const rageMult = (level: number) => ({
  dmg: ENDLESS.rage.dmg ** level,
  speed: Math.min(ENDLESS.rage.speedMax, 1 + ENDLESS.rage.speed * level),
});

export const depthMult = (depth: number) => ({ hp: ENDLESS.hpGrowth ** depth, dmg: ENDLESS.dmgGrowth ** depth });
export const depthLengthSec = (fast: boolean) => (fast ? ENDLESS.fastDepthSec : ENDLESS.depthSec);

/** Frei, sobald die Kristallkönigin einmal besiegt ist; das übersteht auch eine neue Kolonie. */
export const isEndlessUnlocked = (p: ClassProgress) => p.bossesBeaten.includes(2);

/** Bosse am Ende einer Tiefe; der Boss der Schicht steht vorn. */
export function depthBosses(layer: LayerId, depth: number): BossKind[] {
  const own = LAYERS[layer].boss;
  return depth >= ENDLESS.twoBossesFrom ? [own, own === 'koenigin' ? 'boss' : 'koenigin'] : [own];
}

/** Tiefste geschaffte Tiefe je Klasse und Schicht, 0 = noch keine. */
export type DepthRecords = Record<ClassId, Record<LayerId, number>>;

export function emptyRecords(): DepthRecords {
  return Object.fromEntries(CLASSES.map((c) => [c, Object.fromEntries(LAYER_IDS.map((l) => [l, 0]))])) as DepthRecords;
}

/** Trägt eine geschaffte Tiefe ein; true = neuer Rekord. */
export function recordDepth(r: DepthRecords, c: ClassId, layer: LayerId, depth: number): boolean {
  if (depth <= r[c][layer]) return false;
  r[c][layer] = depth;
  return true;
}

/** Lädt die Rekorde; kaputte Einträge zählen als 0. */
export function loadRecords(storage: Storage | null): DepthRecords {
  const r = emptyRecords();
  try {
    const d = JSON.parse(storage?.getItem(ENDLESS_KEY) ?? 'null');
    for (const c of CLASSES) for (const l of LAYER_IDS) {
      const n = d?.[c]?.[l];
      if (Number.isSafeInteger(n) && n > 0) r[c][l] = n;
    }
  } catch { /* unlesbar: ohne Rekorde weiter */ }
  return r;
}

export function writeRecords(storage: Storage | null, r: DepthRecords) {
  try { storage?.setItem(ENDLESS_KEY, JSON.stringify(r)); } catch { /* Speicher voll oder gesperrt */ }
}
