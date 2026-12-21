import { CLASSES } from './stats';
import { emptyProgress, skillOf, type ClassProgress } from './skills';

export const PROGRESS_KEY = 'tiefenkolonie.klassen';

/** Lädt Klassen-Erfahrung und Fähigkeiten; Kaputtes ergibt einen leeren Fortschritt. */
export function loadProgress(storage: Storage | null): ClassProgress {
  const p = emptyProgress();
  try {
    const raw = storage?.getItem(PROGRESS_KEY);
    if (!raw) return p;
    const d = JSON.parse(raw);
    if (!d || typeof d !== 'object') return p;
    for (const c of CLASSES) {
      const xp = d.xp?.[c] ?? 0;
      if (typeof xp !== 'number' || !Number.isFinite(xp) || xp < 0) return emptyProgress();
      p.xp[c] = Math.floor(xp);
      const bought = d.bought?.[c] ?? [];
      if (!Array.isArray(bought)) return emptyProgress();
      p.bought[c] = [...new Set(bought.filter((id: unknown) => typeof id === 'string' && skillOf(c, id as never)))];
    }
    return p;
  } catch {
    return emptyProgress();
  }
}

export function writeProgress(storage: Storage | null, p: ClassProgress) {
  try {
    storage?.setItem(PROGRESS_KEY, JSON.stringify(p));
  } catch {
    // Speicher voll oder gesperrt: Fortschritt bleibt nur im Speicher
  }
}

export function clearProgress(storage: Storage | null) {
  try { storage?.removeItem(PROGRESS_KEY); } catch { /* egal */ }
}
