import { AUFTRAEGE_MAX } from './auftraege';
import { BEWOHNER, GEBAEUDE, PLANETEN, ROHRE, TEILE, istProbe } from './daten';
import type { PlanetId, Ware } from './daten';
import { BETON, Fabrik, PLANIERT, POSTEN, bautTeile, felder } from './fabrik';
import type { Gebaeude, Richtung } from './fabrik';
import { ENDLOS, MASCHINEN_IDS, STUFEN, finde } from './forschung';
import { BREITE, HOEHE, drin, feld } from './karte';
import { Reise, liesOrt } from './reise';

const VERSION = 1;

/** Nummern aller Felder, die der Spieler so umgebaut hat. */
const umgebaut = (f: Fabrik, was: number): number[] => { const n: number[] = []; f.umbau.forEach((u, i) => { if (u === was) n.push(i); }); return n; };

export function packe(f: Fabrik): string {
  return JSON.stringify({
    version: VERSION, masten: true, id: f.id, system: f.system, lager: f.lager, tiefe: f.tiefe, schaechte: f.schaechte, zeit: f.zeit, kernZeit: f.kernZeit, gebaut: f.gebaut, geliefert: f.geliefert,
    forschung: f.forschung, leistung: f.leistung, forscht: f.forscht, meilen: f.meilen, ladung: f.ladung, windGebaut: f.windGebaut, glut: f.glut, nachtGeschafft: f.nachtGeschafft, ueberschuss: f.ueberschuss,
    planiert: umgebaut(f, PLANIERT), beton: umgebaut(f, BETON), umgebaut: f.umgebaut, geborgen: f.geborgen, meteore: f.meteore, gesammelt: f.gesammelt, auftraege: f.auftraege, erledigt: f.erledigt,
    gebaeude: f.gebaeude.filter((g) => g.typ !== 'kapsel').map((g) => ({
      typ: g.typ, x: g.x, y: g.y, richtung: g.richtung, waren: g.waren, eingang: g.eingang, ausgang: g.ausgang, fortschritt: g.fortschritt, laeuft: g.laeuft, arbeitet: g.typ === 'frachter' && g.arbeitet ? true : undefined,
      wahl: g.wahl, rolle: g.rolle, menge: g.menge, schacht: g.schacht, ladung: g.ladung, flug: g.flug, ziel: g.ziel,
    })),
  });
}

const istZahl = (n: unknown): n is number => typeof n === 'number' && Number.isFinite(n) && n >= 0;
const istRichtung = (n: unknown): n is Richtung => n === 0 || n === 1 || n === 2 || n === 3;

/** Liest einen Spielstand. Kaputte oder fremde Daten ergeben null. */
export function entpacke(text: string | null, id: PlanetId, system = 1): Fabrik | null {
  if (!text) return null;
  try {
    const d = JSON.parse(text);
    if (d.version !== VERSION || d.id !== id || (d.system ?? 1) !== system) return null;
    if (![d.lager.barren, d.lager.stoff, d.tiefe, d.zeit].every(istZahl) || d.tiefe > ROHRE) return null;
    const f = new Fabrik(id, system);
    const waren = PLANETEN[id].waren;
    const istWare = (w: unknown): w is Ware => typeof w === 'string' && (Object.hasOwn(waren, w) || Object.hasOwn(TEILE, w));
    // Stände aus der ersten Version kennen nur Barren, Folie und einen Schacht.
    for (const p of POSTEN) if (istZahl(d.lager[p])) f.lager[p] = d.lager[p];
    f.schaechte = Array.isArray(d.schaechte) ? d.schaechte.map((t: unknown) => (istZahl(t) ? Math.min(ROHRE, t) : 0)) : [d.tiefe];
    for (const [k, n] of Object.entries(d.forschung ?? {})) {
      const wo = finde(id, k);
      if (wo && istZahl(n) && n > 0) f.forschung[k] = wo.r < ENDLOS ? 1 : Math.floor(n);
    }
    for (const m of MASCHINEN_IDS) if (istZahl(d.leistung?.[m])) f.leistung[m] = Math.min(STUFEN, Math.floor(d.leistung[m]));
    f.kernZeit = istZahl(d.kernZeit) ? d.kernZeit : null;
    f.neueWerte();
    if (d.forscht && finde(id, d.forscht.key) && istZahl(d.forscht.t)) f.forscht = { key: d.forscht.key, t: d.forscht.t };
    for (const k of Object.keys(d.meilen ?? {})) f.meilen[k] = true;
    f.glut = d.glut === true && f.w.gluthalten;
    f.nachtGeschafft = d.nachtGeschafft === true;
    f.ueberschuss = istZahl(d.ueberschuss) ? d.ueberschuss : 0;
    f.zeit = d.zeit;
    for (const k of ['barren', 'stoff', 'rohr'] as const) f.gebaut[k] = istZahl(d.gebaut?.[k]) ? d.gebaut[k] : 0;
    for (const k of ['barren', 'stoff'] as const) f.geliefert[k] = istZahl(d.geliefert?.[k]) ? d.geliefert[k] : 0;
    for (const [liste, was] of [[d.planiert, PLANIERT], [d.beton, BETON]] as const)
      for (const n of Array.isArray(liste) ? liste : []) if (Number.isInteger(n) && n >= 0 && n < BREITE * HOEHE) f.umbau[n] = was;
    f.umgebaut = istZahl(d.umgebaut) ? d.umgebaut : 0;
    f.gesammelt = istZahl(d.gesammelt) ? d.gesammelt : 0;
    f.erledigt = istZahl(d.erledigt) ? d.erledigt : 0;
    const istPosten = (p: unknown) => (POSTEN as unknown[]).includes(p);
    if (Array.isArray(d.auftraege)) f.auftraege = d.auftraege.filter((a: Record<string, unknown>) => a && istPosten(a.was) && [a.nr, a.menge, a.bis].every(istZahl) && Object.entries(a.lohn ?? {}).every(([p, n]) => istPosten(p) && istZahl(n))).slice(0, AUFTRAEGE_MAX);
    if (Array.isArray(d.geborgen)) f.geborgen = d.geborgen.filter((n: unknown) => Number.isInteger(n) && !!f.karte.wracks[n as number]);
    if (Array.isArray(d.meteore)) f.meteore = d.meteore.filter((m: Record<string, unknown>) => m && Number.isInteger(m.x) && Number.isInteger(m.y) && drin(m.x as number, m.y as number) && istZahl(m.seit)).map(({ x, y, seit }: { x: number; y: number; seit: number }) => ({ x, y, seit }));
    for (const e of d.gebaeude as Partial<Gebaeude>[]) {
      if (!e.typ || !Object.hasOwn(GEBAEUDE, e.typ) || e.typ === 'kapsel' || !Number.isInteger(e.x) || e.x! < 0 || e.x! >= BREITE || !Number.isInteger(e.y) || !istRichtung(e.richtung)) return null;
      if (!felder(e.typ, e.x!, e.y!).every(([a, b]) => drin(a, b) && !f.bei(a, b))) return null;
      if (e.typ === 'mine' || e.typ === 'grossmine') for (const [a, b] of felder(e.typ, e.x!, e.y!)) if (!f.karte.erz(a, b) && f.karte.fruehesErz(a, b)) f.altesErz.add(feld(a, b));
      if (e.typ === 'mine' && !f.sorte('mine', e.x!, e.y!)) return null;
      if (!f.gibtEs(e.typ)) return null;
      const g = f.setze(e.typ, e.x!, e.y!, e.richtung);
      g.waren = (e.waren ?? []).filter((w) => istWare(w.ware) && istZahl(w.pos) && istRichtung(w.von));
      g.ausgang = (e.ausgang ?? []).filter(istWare);
      for (const [w, n] of Object.entries(e.eingang ?? {})) if (istWare(w) && istZahl(n)) g.eingang[w] = n;
      g.fortschritt = istZahl(e.fortschritt) ? e.fortschritt : 0;
      g.laeuft = istWare(e.laeuft) ? e.laeuft : undefined;
      if (e.typ === 'frachter') g.arbeitet = e.arbeitet === true;
      if (bautTeile(e.typ) ? typeof e.wahl === 'string' && Object.hasOwn(TEILE, e.wahl) : e.typ === 'bohrer' ? typeof e.wahl === 'string' && istProbe(e.wahl) : istWare(e.wahl)) g.wahl = e.wahl;
      if (e.rolle === 'ein' || e.rolle === 'aus') g.rolle = e.rolle;
      if (typeof e.ziel === 'string') g.ziel = e.ziel;
      if (istZahl(e.menge)) g.menge = e.typ === 'kuppel' ? Math.min(BEWOHNER, e.menge) : e.menge;
      if (e.typ === 'akku' && istZahl(e.ladung)) g.ladung = e.ladung;
      if (e.typ === 'bohrer' && istZahl(e.schacht) && e.schacht < f.schaechte.length && !f.gebaeude.some((o) => o !== g && o.schacht === e.schacht)) g.schacht = e.schacht;
      const fl = e.flug;
      if (e.typ === 'station' && fl && istWare(fl.ware) && [fl.x, fl.menge, fl.t, fl.dauer].every(istZahl) && Number.isInteger(fl.y)) g.flug = { ...fl, da: fl.da === true };
    }
    f.windGebaut = d.windGebaut === true || f.anzahl('wind') > 0;
    // Früher lag aller Strom in einem Topf. Solche Fabriken bekommen ihre Masten geschenkt.
    if (d.masten !== true) {
      if (istZahl(d.ladung)) f.ladung = d.ladung;
      f.versorge();
    }
    return f;
  } catch {
    return null;
  }
}

/** Liegt neben den Planeten: welche es gibt, welcher zu sehen ist und wie weit das Sternentor ist. */
const REISE = 'kernwerk.reise';

/** Der Browser kann das Speichern verbieten; dann läuft das Spiel ohne. */
export function speichere(r: Reise): boolean {
  try {
    for (const f of r.fabriken) localStorage.setItem(`kernwerk.${f.ort}`, packe(f));
    localStorage.setItem(REISE, JSON.stringify({ version: VERSION, system: r.system, tor: r.tor, geladen: r.geladen, aktiv: r.aktiv.ort, orte: r.fabriken.map((f) => f.ort) }));
    return true;
  } catch { return false; }
}

export function lade(): Reise | null {
  try {
    const d = JSON.parse(localStorage.getItem(REISE) ?? 'null');
    // Ohne Reise stammt der Stand aus einer Zeit, in der jeder Planet für sich lief.
    const orte = (Array.isArray(d?.orte) ? d.orte : ['eis', 'lava']).map(liesOrt).filter((o: ReturnType<typeof liesOrt>) => !!o) as [PlanetId, number][];
    const fabriken = orte.map(([id, system]) => entpacke(localStorage.getItem(`kernwerk.${id}${system > 1 ? system : ''}`), id, system)).filter((f) => !!f);
    if (!fabriken.length) return null;
    for (const f of fabriken) alteFracht(f);
    const aktiv = fabriken.find((f) => f.ort === d?.aktiv) ?? fabriken.reduce((a, b) => (b.zeit > a.zeit ? b : a));
    const r = new Reise(aktiv, fabriken.filter((f) => f !== aktiv));
    r.system = Math.max(...fabriken.map((f) => f.system), Number.isInteger(d?.system) ? d.system : 1);
    r.tor = Number.isInteger(d?.tor) ? Math.min(r.abschnitte, Math.max(0, d.tor)) : 0;
    r.geladen = istZahl(d?.geladen) ? Math.min(d.geladen, r.huellPreis.menge - 1) : 0;
    r.gleicheAb();
    return r;
  } catch { return null; }
}

/** Fracht aus der Zeit vor der Sternenkarte wartete in einem Postfach. */
function alteFracht(f: Fabrik): void {
  const fach = `kernwerk.fracht.${f.ort}`, d = JSON.parse(localStorage.getItem(fach) ?? 'null');
  if (!d) return;
  localStorage.removeItem(fach);
  if (istZahl(d.barren)) f.lager[f.id === 'eis' ? 'titan' : 'nickel'] += d.barren;
  if (istZahl(d.stoff)) f.lager.stoff += d.stoff;
}

export function loescheAlles(): void {
  try { for (const k of Object.keys(localStorage)) if (k.startsWith('kernwerk.')) localStorage.removeItem(k); } catch { /* nichts gespeichert */ }
}
