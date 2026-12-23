import { STERNTEILE, TEIL_IDS } from './daten';
import type { Kosten, Posten, TeilId } from './daten';
import type { Fabrik } from './fabrik';
import { wuerfel } from './rauschen';

/** Eine Bestellung aus dem All: Ware aus dem Lager gegen Lohn, bis die Zeit abläuft. */
export interface Auftrag { nr: number; was: Posten; menge: number; lohn: Kosten; /** Spielzeit, zu der er verfällt. */ bis: number }

export const AUFTRAG_ALLE = 150, AUFTRAG_FRIST = 900, AUFTRAEGE_MAX = 3;
/** Der erste Auftrag kommt, sobald so viele Barren per Band geliefert sind. */
export const AUFTRAG_AB = 50;
const KUNDEN = ['Werft Orion', 'Forschungsschiff Kepler', 'Kolonie Neu-Bremen', 'Station Polarstern', 'Frachter Albatros', 'Observatorium Vega', 'Minengilde Ceres', 'Raumhafen Lübeck', 'Expedition Morgenrot', 'Werkstatt Andromeda'];
export const kunde = (a: Auftrag): string => KUNDEN[a.nr % KUNDEN.length];

/** Wie viel eine Ware ungefähr wert ist, gemessen in Barren. */
const WERT: Partial<Record<Posten, number>> = { barren: 1, stoff: 1, gestein: 1.5, zahnrad: 2.5, spule: 2.5, motor: 8, krone: 8, turbine: 13, steuer: 12, kern: 20, formfeder: 16, kernrechner: 18, grosszelle: 18, probe1: 2.5, probe2: 4, probe3: 6 };
const runde = (n: number) => { const s = n >= 200 ? 50 : n >= 50 ? 10 : n >= 20 ? 5 : 1; return Math.max(1, Math.round(n / s) * s); };

/** Würfelt einen Auftrag, der zur Größe der Fabrik passt. Gleiche Nummer, gleicher Auftrag. */
export function neuerAuftrag(f: Fabrik, nr: number): Auftrag {
  const z = (k: number) => wuerfel(nr, k, 131), teile = TEIL_IDS.filter((t) => f.teilFrei(t) && !STERNTEILE.includes(t) && WERT[t]);
  // Bestellt wird, was die Fabrik schon einmal hatte, bezahlt gern mit etwas anderem.
  const kennt = (['barren', 'stoff', ...teile.filter((t) => f.lager[t] > 0)] as Posten[]).filter((p) => p !== 'stoff' || f.gebaut.stoff > 0);
  const was = kennt[Math.floor(z(1) * kennt.length)], wucht = 80 + Math.min(4000, f.barrenJeMinute * 5) * (0.5 + z(2)) + 60 * z(3) + f.tiefe * 3;
  const menge = runde(wucht / WERT[was]!), wert = menge * WERT[was]! * 1.7;
  const gaben = ([...teile.filter((t: TeilId) => !['formfeder', 'kernrechner', 'grosszelle'].includes(t) || f.anderer.orte.length > 0), 'gestein', ...(f.tiefe >= 13 ? ['probe1'] : []), ...(f.tiefe >= 30 ? ['probe2'] : [])] as Posten[]).filter((p) => p !== was);
  const a = gaben[Math.floor(z(4) * gaben.length)], b = gaben[Math.floor(z(5) * gaben.length)], lohn: Kosten = {};
  for (const [p, teil] of a === b ? [[a, 1] as const] : [[a, 0.65] as const, [b, 0.35] as const]) lohn[p] = runde((wert * teil) / WERT[p]!);
  return { nr, was, menge, lohn, bis: f.zeit + AUFTRAG_FRIST };
}
