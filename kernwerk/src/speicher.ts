import { GEBAEUDE, PLANETEN, ROHRE, TEILE, istProbe } from './daten';
import type { PlanetId, Ware } from './daten';
import { Fabrik, POSTEN, felder } from './fabrik';
import type { Gebaeude, Richtung } from './fabrik';
import { ENDLOS, MASCHINEN_IDS, brauchtForschung, finde } from './forschung';
import { drin } from './karte';

const VERSION = 1;
const schluessel = (id: PlanetId) => `kernwerk.${id}`;

export function packe(f: Fabrik): string {
  return JSON.stringify({
    version: VERSION, id: f.id, lager: f.lager, tiefe: f.tiefe, schaechte: f.schaechte, zeit: f.zeit, kernZeit: f.kernZeit, gebaut: f.gebaut, geliefert: f.geliefert,
    forschung: f.forschung, leistung: f.leistung, forscht: f.forscht, meilen: f.meilen, ladung: f.ladung, windGebaut: f.windGebaut, glut: f.glut, nachtGeschafft: f.nachtGeschafft, ueberschuss: f.ueberschuss, versandt: f.versandt,
    gebaeude: f.gebaeude.filter((g) => g.typ !== 'kapsel').map((g) => ({
      typ: g.typ, x: g.x, y: g.y, richtung: g.richtung, waren: g.waren, eingang: g.eingang, ausgang: g.ausgang, fortschritt: g.fortschritt, laeuft: g.laeuft, arbeitet: g.typ === 'frachter' && g.arbeitet ? true : undefined,
      wahl: g.wahl, rolle: g.rolle, menge: g.menge, schacht: g.schacht, flug: g.flug,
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
    const istWare = (w: unknown): w is Ware => typeof w === 'string' && (Object.hasOwn(waren, w) || Object.hasOwn(TEILE, w));
    // Stände aus der ersten Version kennen nur Barren, Folie und einen Schacht.
    for (const p of POSTEN) if (istZahl(d.lager[p])) f.lager[p] = d.lager[p];
    f.schaechte = Array.isArray(d.schaechte) ? d.schaechte.map((t: unknown) => (istZahl(t) ? Math.min(ROHRE, t) : 0)) : [d.tiefe];
    for (const [k, n] of Object.entries(d.forschung ?? {})) {
      const wo = finde(id, k);
      if (wo && istZahl(n) && n > 0) f.forschung[k] = wo.r < ENDLOS ? 1 : Math.floor(n);
    }
    for (const m of MASCHINEN_IDS) if (istZahl(d.leistung?.[m])) f.leistung[m] = Math.min(5, Math.floor(d.leistung[m]));
    f.neueWerte();
    if (d.forscht && finde(id, d.forscht.key) && istZahl(d.forscht.t)) f.forscht = { key: d.forscht.key, t: d.forscht.t };
    for (const k of Object.keys(d.meilen ?? {})) f.meilen[k] = true;
    f.ladung = istZahl(d.ladung) ? d.ladung : 0;
    f.glut = d.glut === true && f.w.gluthalten;
    f.nachtGeschafft = d.nachtGeschafft === true;
    f.ueberschuss = istZahl(d.ueberschuss) ? d.ueberschuss : 0;
    for (const k of ['barren', 'stoff'] as const) f.versandt[k] = istZahl(d.versandt?.[k]) ? d.versandt[k] : 0;
    f.zeit = d.zeit;
    f.kernZeit = istZahl(d.kernZeit) ? d.kernZeit : null;
    for (const k of ['barren', 'stoff', 'rohr'] as const) f.gebaut[k] = istZahl(d.gebaut?.[k]) ? d.gebaut[k] : 0;
    for (const k of ['barren', 'stoff'] as const) f.geliefert[k] = istZahl(d.geliefert?.[k]) ? d.geliefert[k] : 0;
    for (const e of d.gebaeude as Partial<Gebaeude>[]) {
      if (!e.typ || !Object.hasOwn(GEBAEUDE, e.typ) || e.typ === 'kapsel' || !Number.isInteger(e.x) || !Number.isInteger(e.y) || !istRichtung(e.richtung)) return null;
      if (!felder(e.typ, e.x!, e.y!).every(([a, b]) => drin(a, b) && !f.bei(a, b))) return null;
      if (e.typ === 'mine' && !f.karte.erz(e.x!, e.y!)) return null;
      if (brauchtForschung(e.typ) && !finde(id, e.typ)) return null;
      const g = f.setze(e.typ, e.x!, e.y!, e.richtung);
      g.waren = (e.waren ?? []).filter((w) => istWare(w.ware) && istZahl(w.pos) && istRichtung(w.von));
      g.ausgang = (e.ausgang ?? []).filter(istWare);
      for (const [w, n] of Object.entries(e.eingang ?? {})) if (istWare(w) && istZahl(n)) g.eingang[w] = n;
      g.fortschritt = istZahl(e.fortschritt) ? e.fortschritt : 0;
      g.laeuft = istWare(e.laeuft) ? e.laeuft : undefined;
      if (e.typ === 'frachter') g.arbeitet = e.arbeitet === true;
      if (e.typ === 'teilewerk' ? typeof e.wahl === 'string' && Object.hasOwn(TEILE, e.wahl) : e.typ === 'bohrer' ? typeof e.wahl === 'string' && istProbe(e.wahl) : istWare(e.wahl)) g.wahl = e.wahl;
      if (e.rolle === 'ein' || e.rolle === 'aus') g.rolle = e.rolle;
      if (istZahl(e.menge)) g.menge = e.menge;
      if (e.typ === 'bohrer' && istZahl(e.schacht) && e.schacht < f.schaechte.length && !f.gebaeude.some((o) => o !== g && o.schacht === e.schacht)) g.schacht = e.schacht;
      const fl = e.flug;
      if (e.typ === 'station' && fl && istWare(fl.ware) && [fl.x, fl.y, fl.menge, fl.t, fl.dauer].every(istZahl)) g.flug = { ...fl, da: fl.da === true };
    }
    f.windGebaut = d.windGebaut === true || f.anzahl('wind') > 0;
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

/** Fracht an einen Planeten wartet, bis dort weitergespielt wird. */
const postfach = (id: PlanetId) => `kernwerk.fracht.${id}`;
type Fracht = { barren: number; stoff: number };
function liesFracht(id: PlanetId): Fracht {
  try {
    const d = JSON.parse(localStorage.getItem(postfach(id)) ?? 'null');
    return { barren: istZahl(d?.barren) ? d.barren : 0, stoff: istZahl(d?.stoff) ? d.stoff : 0 };
  } catch { return { barren: 0, stoff: 0 }; }
}
/** Übergibt alles, was die Raumfrachter abgeschickt haben, und speichert gleich, damit nichts doppelt ankommt. */
export function verschicke(f: Fabrik, ziel: PlanetId): void {
  const { barren, stoff } = f.versandt;
  if (!barren && !stoff) return;
  const da = liesFracht(ziel);
  try { localStorage.setItem(postfach(ziel), JSON.stringify({ barren: da.barren + barren, stoff: da.stoff + stoff })); } catch { return; }
  f.versandt = { barren: 0, stoff: 0 };
  speichere(f);
}
export function empfange(f: Fabrik): Fracht {
  const da = liesFracht(f.id);
  if (!da.barren && !da.stoff) return da;
  try { localStorage.removeItem(postfach(f.id)); } catch { return { barren: 0, stoff: 0 }; }
  f.lager.barren += da.barren;
  f.lager.stoff += da.stoff;
  speichere(f);
  return da;
}
