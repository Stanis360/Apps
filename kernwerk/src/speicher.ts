import { GEBAEUDE, PLANETEN, ROHRE } from './daten';
import type { PlanetId, Ware } from './daten';
import { Fabrik, felder } from './fabrik';
import type { Gebaeude, Richtung } from './fabrik';
import { drin } from './karte';

const VERSION = 1;
const schluessel = (id: PlanetId) => `kernwerk.${id}`;

export function packe(f: Fabrik): string {
  return JSON.stringify({
    version: VERSION, id: f.id, lager: f.lager, tiefe: f.tiefe, zeit: f.zeit, kernZeit: f.kernZeit, gebaut: f.gebaut, geliefert: f.geliefert,
    gebaeude: f.gebaeude.filter((g) => g.typ !== 'kapsel').map((g) => ({
      typ: g.typ, x: g.x, y: g.y, richtung: g.richtung, waren: g.waren, eingang: g.eingang, ausgang: g.ausgang, fortschritt: g.fortschritt, laeuft: g.laeuft,
    })),
  });
}

const istZahl = (n: unknown): n is number => typeof n === 'number' && Number.isFinite(n) && n >= 0;
const istRichtung = (n: unknown): n is Richtung => n === 0 || n === 1 || n === 2 || n === 3;

/** Liest einen Spielstand. Kaputte oder fremde Daten ergeben null. */
export function entpacke(text: string | null, id: PlanetId): Fabrik | null {
  if (!text) return null;
  try {
    const d = JSON.parse(text);
    if (d.version !== VERSION || d.id !== id) return null;
    if (![d.lager.barren, d.lager.stoff, d.tiefe, d.zeit].every(istZahl) || d.tiefe > ROHRE) return null;
    const f = new Fabrik(id);
    const waren = PLANETEN[id].waren;
    const istWare = (w: unknown): w is Ware => typeof w === 'string' && Object.hasOwn(waren, w);
    f.lager = { barren: d.lager.barren, stoff: d.lager.stoff };
    f.tiefe = d.tiefe;
    f.zeit = d.zeit;
    f.kernZeit = istZahl(d.kernZeit) ? d.kernZeit : null;
    for (const k of ['barren', 'stoff', 'rohr'] as const) f.gebaut[k] = istZahl(d.gebaut?.[k]) ? d.gebaut[k] : 0;
    for (const k of ['barren', 'stoff'] as const) f.geliefert[k] = istZahl(d.geliefert?.[k]) ? d.geliefert[k] : 0;
    for (const e of d.gebaeude as Partial<Gebaeude>[]) {
      if (!e.typ || !Object.hasOwn(GEBAEUDE, e.typ) || e.typ === 'kapsel' || !Number.isInteger(e.x) || !Number.isInteger(e.y) || !istRichtung(e.richtung)) return null;
      if (!felder(e.typ, e.x!, e.y!).every(([a, b]) => drin(a, b) && !f.bei(a, b))) return null;
      if (e.typ === 'mine' && !f.karte.erz(e.x!, e.y!)) return null;
      const g = f.setze(e.typ, e.x!, e.y!, e.richtung);
      g.waren = (e.waren ?? []).filter((w) => istWare(w.ware) && istZahl(w.pos) && istRichtung(w.von));
      g.ausgang = (e.ausgang ?? []).filter(istWare);
      for (const [w, n] of Object.entries(e.eingang ?? {})) if (istWare(w) && istZahl(n)) g.eingang[w] = n;
      g.fortschritt = istZahl(e.fortschritt) ? e.fortschritt : 0;
      g.laeuft = istWare(e.laeuft) ? e.laeuft : undefined;
    }
    return f;
  } catch {
    return null;
  }
}

/** Der Browser kann das Speichern verbieten; dann läuft das Spiel ohne. */
export function speichere(f: Fabrik): boolean {
  try { localStorage.setItem(schluessel(f.id), packe(f)); return true; } catch { return false; }
}
export function lade(id: PlanetId): Fabrik | null {
  try { return entpacke(localStorage.getItem(schluessel(id)), id); } catch { return null; }
}
export function loesche(id: PlanetId): void {
  try { localStorage.removeItem(schluessel(id)); } catch { /* nichts gespeichert */ }
}
