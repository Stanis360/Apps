import type { Guete, Stil } from './welt/buehne';

const FACH = 'kernwerk-einstellungen';
export interface Einstellungen { stil: Stil; guete: Guete | 'auto'; ton: boolean; musik: boolean }

/** Stil, Qualität und Ton. Sie überstehen auch einen Neuanfang. */
export function ladeEinstellungen(): Einstellungen {
  const e: Einstellungen = { stil: 'modell', guete: 'auto', ton: true, musik: true };
  try {
    const d = JSON.parse(localStorage.getItem(FACH) ?? '{}');
    if (['modell', 'comic', 'blaupause'].includes(d.stil)) e.stil = d.stil;
    if (['auto', 'hoch', 'mittel', 'niedrig'].includes(d.guete)) e.guete = d.guete;
    if (typeof d.ton === 'boolean') e.ton = d.ton;
    if (typeof d.musik === 'boolean') e.musik = d.musik;
  } catch { /* nichts gespeichert */ }
  return e;
}
export function merkeEinstellungen(e: Einstellungen): void { try { localStorage.setItem(FACH, JSON.stringify(e)); } catch { /* dann eben nur bis zum Schließen */ } }
