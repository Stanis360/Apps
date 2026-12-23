import { METALLE, PLANETEN, TEILE, TEIL_IDS } from './daten';
import type { Kosten, PlanetId, Posten, TeilId } from './daten';
import type { Fabrik } from './fabrik';
import { zufall } from './karte';

/** Aufträge der Raumstation: Waren aus dem Lager gegen Dinge, die es hier nicht oder erst später gibt.
 * Freiwillig, ohne Frist und ohne Ende. Welche kommen, steht mit der laufenden Nummer fest. */
export interface Auftrag { nr: number; ware: Posten; menge: number; lohn: Kosten }

export const AUFTRAEGE_OFFEN = 3;
/** So viele gelieferte Barren braucht es, bis die Station sich meldet. */
export const AUFTRAG_AB = 100;

/** Wie viel ein Stück ungefähr wert ist, gemessen in Barren. */
const WERT: Record<Posten, number> = (() => {
  const w = { barren: 1, stoff: 1.5, probe1: 3, probe2: 5, probe3: 9, nickel: 4, titan: 4, silizium: 4, lithium: 4 } as Record<Posten, number>;
  for (const t of TEIL_IDS) w[t] = Object.entries(TEILE[t].aus).reduce((n, [p, k]) => n + (w[p as Posten] ?? 1) * k!, 0) * 1.35;
  return w;
})();

/** Verlangt wird nur, was diese Fabrik beim Stand der Nummer schon herstellen kann. */
function wuensche(nr: number, tiefe: number): Posten[] {
  const teile = TEIL_IDS.filter((t) => TEILE[t].tiefe <= tiefe && !Object.keys(TEILE[t].aus).some((p) => (METALLE as string[]).includes(p)));
  return nr < 2 ? ['barren', 'stoff'] : ['barren', 'stoff', ...teile];
}
const rund = (n: number) => { const s = n >= 1000 ? 100 : n >= 200 ? 50 : n >= 50 ? 10 : n >= 20 ? 5 : 1; return Math.max(1, Math.round(n / s) * s); };

export function auftrag(id: PlanetId, system: number, nr: number, tiefe: number): Auftrag {
  const rnd = zufall(977 + nr * 613 + system * 71 + id.length * 13 + id.charCodeAt(0));
  rnd();
  const liste = wuensche(nr, tiefe), ware = liste[Math.floor(rnd() * liste.length)];
  // Jeder Auftrag wird etwas größer, erst schnell und dann immer langsamer.
  const wert = 110 * (1 + nr * 0.22) ** 1.15 * (0.8 + rnd() * 0.5), menge = rund(wert / WERT[ware]);
  const eigen = PLANETEN[id].metall, fremd = METALLE.filter((m) => m !== eigen);
  const gaben: Posten[] = [...fremd, 'zahnrad', 'spule', 'motor', ...(nr > 3 ? ['probe1', 'krone', 'turbine'] as Posten[] : []), ...(nr > 7 ? ['probe2', 'steuer'] as Posten[] : []), ...(nr > 12 ? ['probe3', 'kern'] as Posten[] : [])];
  const erste = gaben[Math.floor(rnd() * gaben.length)], rest = gaben.filter((p) => p !== ware && p !== erste), zweite = rest[Math.floor(rnd() * rest.length)];
  const lohn: Kosten = {};
  // Der Lohn ist mehr wert als die Ware, sonst wäre Selberbauen immer besser.
  if (erste !== ware) lohn[erste] = rund((wert * 0.8) / WERT[erste]);
  lohn[zweite] = rund((wert * 0.65) / WERT[zweite]);
  return { nr, ware, menge, lohn };
}

export const stationMeldet = (f: Fabrik): boolean => f.geliefert.barren >= AUFTRAG_AB;

/** Ersetzt erledigte und abgelehnte Aufträge durch neue. */
export function fuelleAuftraege(f: Fabrik): void {
  while (stationMeldet(f) && f.auftraege.length < AUFTRAEGE_OFFEN) {
    const da = f.auftraege.map((a) => a.ware);
    let a = auftrag(f.id, f.system, f.auftragNr++, f.tiefe);
    // Zweimal dieselbe Ware nebeneinander langweilt; nach drei Versuchen ist es auch gut.
    for (let k = 0; k < 3 && da.includes(a.ware); k++) a = auftrag(f.id, f.system, f.auftragNr++, f.tiefe);
    f.auftraege.push(a);
  }
}

export function liefere(f: Fabrik, nr: number): Auftrag | null {
  const i = f.auftraege.findIndex((a) => a.nr === nr), a = f.auftraege[i];
  if (!a || f.lager[a.ware] < a.menge) return null;
  f.lager[a.ware] -= a.menge;
  for (const [p, n] of Object.entries(a.lohn)) f.lager[p as Posten] += n!;
  f.auftraege.splice(i, 1);
  f.erledigt++;
  fuelleAuftraege(f);
  return a;
}
export function lehneAb(f: Fabrik, nr: number): void {
  const i = f.auftraege.findIndex((a) => a.nr === nr);
  if (i < 0) return;
  f.auftraege.splice(i, 1);
  fuelleAuftraege(f);
}

export const istTeil = (p: string): p is TeilId => p in TEILE;
