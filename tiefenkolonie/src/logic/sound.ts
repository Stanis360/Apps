/** Alle Töne des Spiels. */
export type SfxId =
  | 'schuss' | 'treffer' | 'platzt' | 'kristall' | 'levelup' | 'dash' | 'abbau' | 'erzFertig' | 'schaden'
  | 'aufzug' | 'bossWarnung' | 'schwarm' | 'bauen' | 'abreissen' | 'kaufen' | 'schmiede' | 'ruf' | 'flamme' | 'hitzestoss' | 'blitz';
export type TrackId = 'basis' | 'einsatz' | 'boss';

export interface SoundSettings { music: number; sfx: number; muted: boolean }
export const DEFAULT_SOUND: Readonly<SoundSettings> = Object.freeze({ music: 0.5, sfx: 0.8, muted: false });

const vol = (v: unknown, def: number) => (typeof v === 'number' && Number.isFinite(v) ? Math.min(1, Math.max(0, v)) : def);

/** Gespeicherte Einstellungen lesen; Unbrauchbares fällt auf die Grundwerte. */
export function parseSoundSettings(raw: string | null): SoundSettings {
  let o: Record<string, unknown> = {};
  try {
    const p = raw ? JSON.parse(raw) : null;
    if (p && typeof p === 'object') o = p;
  } catch { /* Grundwerte */ }
  return {
    music: vol(o.music, DEFAULT_SOUND.music),
    sfx: vol(o.sfx, DEFAULT_SOUND.sfx),
    muted: typeof o.muted === 'boolean' ? o.muted : DEFAULT_SOUND.muted,
  };
}

/** Mindestabstand in ms, bevor derselbe Ton wieder klingt (bei Hunderten Gegnern knattert es sonst). */
const GAP_MS: Record<SfxId, number> = {
  schuss: 70, treffer: 45, platzt: 50, kristall: 40, levelup: 300, dash: 100, abbau: 330, erzFertig: 200,
  schaden: 160, aufzug: 1000, bossWarnung: 1500, schwarm: 600, bauen: 40, abreissen: 40, kaufen: 200, schmiede: 400, ruf: 300, flamme: 130, hitzestoss: 200, blitz: 90,
};

export class SoundGate {
  private last = new Map<SfxId, number>();

  allow(id: SfxId, nowMs: number): boolean {
    const t = this.last.get(id);
    if (t !== undefined && nowMs - t < GAP_MS[id]) return false;
    this.last.set(id, nowMs);
    return true;
  }
}
