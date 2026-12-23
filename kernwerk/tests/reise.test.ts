import { FLUG, HUELLWELTEN, ROHRE, TORWELTEN } from '../src/daten';
import type { PlanetId } from '../src/daten';
import { Fabrik, POSTEN } from '../src/fabrik';
import { HUELL_ABSCHNITTE, Reise } from '../src/reise';
import { entpacke, lade, loescheAlles, packe, speichere } from '../src/speicher';
import { laufe, mast } from './hilfe';

const kern = (f: Fabrik, schaechte = 1) => { f.schaechte = new Array(schaechte).fill(ROHRE); f.kernZeit = 1; };
const laufeReise = (r: Reise, sekunden: number, dt = 1 / 30) => { for (let t = 0; t < sekunden; t += dt) r.schritt(dt); };
/** Eine Reise, die auf allen genannten Planeten den Kern erreicht hat. */
const reiseMit = (...ids: PlanetId[]) => {
  const [a, ...b] = ids.map((id) => { const f = new Fabrik(id); kern(f); return f; });
  return new Reise(a, b);
};

describe('Flug', () => {
  it('geht erst nach dem Kern und mit beladener Startrampe', () => {
    const f = new Fabrik('eis'), r = new Reise(f);
    expect(r.flugHindernis('lava')).toMatch(/Kern vom Eisplaneten/);
    expect(f.hindernis('rampe', 20, 11)).toMatch(/Kern/);
    kern(f);
    expect(r.flugHindernis('lava')).toMatch(/Bau zuerst eine Startrampe/);
    Object.assign(f.lager, { barren: 700, stoff: 400, motor: 15 });
    const g = f.baue('rampe', 20, 11)!;
    f.belade(g);
    expect(r.flugHindernis('lava')).toMatch(/Belade/);
    f.lager.motor = 9;
    f.belade(g);
    expect(f.startbereit(g)).toBe(true);
    expect([f.lager.barren, f.lager.stoff, f.lager.motor]).toEqual([0, 100, 4]);
    f.forschung.tunnel = 1; f.forschung.drucktanks = 1; f.leistung.mine = 2;
    const l = r.fliege('lava')!;
    expect(r.aktiv).toBe(l);
    expect(g.eingang).toEqual({});
    expect([l.lager.barren, l.lager.stoff, l.lager.motor]).toEqual([100 + FLUG.barren!, FLUG.stoff, FLUG.motor]);
    // Gemeinsame Forschung und Leistung gelten überall, der vierte Ast nicht.
    expect([l.forschung.tunnel, l.forschung.drucktanks, l.leistung.mine]).toEqual([1, undefined, 2]);
    expect(r.flugHindernis('salz')).toMatch(/Kern vom Lavaplaneten/);
    expect(r.flugHindernis('eis')).toMatch(/schon gelandet/);
  });
  it('Abriss der Startrampe gibt die Ladung zurück', () => {
    const f = new Fabrik('eis'); kern(f);
    for (const p of POSTEN) f.lager[p] = 1000;
    const g = f.baue('rampe', 20, 11)!;
    f.belade(g);
    f.reisseAb(g);
    expect([f.lager.barren, f.lager.stoff, f.lager.motor]).toEqual([1000, 1000, 1000]);
  });
});

describe('Mehrere Planeten', () => {
  it('laufen gleichzeitig, auch der nicht sichtbare', () => {
    const r = reiseMit('eis', 'lava');
    laufeReise(r, 30);
    expect(r.auf('lava')!.zeit).toBeCloseTo(30, 0);
    expect(r.auf('eis')!.zeit).toBeCloseTo(30, 0);
  });
  it('Fracht kommt als fremdes Metall an, Teile bleiben Teile', () => {
    const r = reiseMit('eis', 'lava', 'salz'), e = r.auf('eis')!, l = r.auf('lava')!, s = r.auf('salz')!;
    e.lager.barren = e.lager.stoff = 1000;
    const g = e.baue('frachter', 20, 11)!;
    g.ziel = 'salz';
    g.eingang = { barren: 50, stoff: 7, motor: 3 };
    const vorher = { ...s.lager };
    laufeReise(r, 1);
    expect([s.lager.nickel, s.lager.barren - vorher.barren, s.lager.stoff - vorher.stoff, s.lager.motor]).toEqual([50, 0, 7, 3]);
    expect(l.lager.nickel).toBe(0);
  });
  it('Formfedern entstehen aus eigenem und fremdem Metall', () => {
    const f = new Fabrik('lava');
    for (const p of POSTEN) f.lager[p] = 1000;
    f.forschung.funkstrom = 1; f.neueWerte(); f.anderer.funk = 100; mast(f);
    const g = f.baue('teilewerk', 20, 11)!;
    f.stelleUm(g, 'formfeder');
    g.eingang.barren = 2;
    f.lager.nickel = 1;
    laufe(f, 2);
    expect(f.zustand(g)).toBe('Wartet auf Nickelbarren.');
    f.lager.nickel = 5;
    laufe(f, 9);
    expect(g.ausgang).toEqual(['formfeder']);
    expect([f.lager.nickel, g.eingang.barren]).toEqual([3, 0]);
  });
  it('jeder Kern gibt allen Planeten seinen Bonus, zwölf Schächte doppelt', () => {
    const allein = new Fabrik('eis').w, r = reiseMit('eis', 'lava', 'wueste', 'salz'), w = r.auf('salz')!.w;
    expect(w.bedarf('mine')).toBeCloseTo(allein.bedarf('mine') * 0.9);
    expect(w.schmelze).toBeCloseTo(1.2);
    expect(w.labor).toBeCloseTo(1.2);
    expect(w.strom.kraft).toBeCloseTo(6 * 1.15);
    kern(r.auf('lava')!, 12);
    r.gleicheAb();
    expect(r.auf('eis')!.w.schmelze).toBeCloseTo(1.4);
  });
  it('Funkstrom verteilt jeden Überschuss nur einmal', () => {
    const r = reiseMit('eis', 'lava', 'salz');
    r.fabriken.forEach((f, i) => { f.ueberschuss = [90, 30, 0][i]; });
    r.gleicheAb();
    expect(r.fabriken.map((f) => f.anderer.funk)).toEqual([15, 45, 60]);
  });
  it('neue Forschung gilt sofort überall, doppelt laufende wird erstattet', () => {
    const r = reiseMit('eis', 'lava'), [e, l] = r.fabriken;
    for (const f of [e, l]) { f.lager.barren = 1000; f.lager.stoff = 1000; f.baue('labor', 20, 11); f.erforsche(0, 0); }
    expect(l.lager.barren).toBe(930);
    e.forscht!.t = 0.9999;
    laufeReise(r, 1);
    expect([e.forschung.tunnel, l.forschung.tunnel, l.forscht]).toEqual([1, 1, null]);
    expect(l.lager.barren).toBe(960);
  });
});

describe('Wüste und Salz', () => {
  it('Sandsturm drosselt die Sonne, die Forschung hilft', () => {
    const f = new Fabrik('wueste');
    f.lager.barren = f.lager.stoff = 1000;
    mast(f).baue('solar', 20, 11);
    const bei = (zeit: number) => { f.zeit = zeit; f.schritt(0.001); return f.strom.je.solar! / f.licht; };
    const klar = bei(240 * 0.3), sturm = 240 * 1.32;
    expect(bei(sturm) / klar).toBeCloseTo(0.3);
    f.forschung.wischer = 1; f.neueWerte();
    expect(bei(sturm) / klar).toBeCloseTo(0.8);
    expect(new Fabrik('eis').sturm).toBe(0);
  });
  it('Solarturm steht nur auf Fels und liefert auch nachts', () => {
    const f = mast(new Fabrik('wueste'));
    f.lager.barren = 1000;
    expect(f.hindernis('turm', 20, 11)).toMatch(/Fels/);
    let gebaut = false;
    for (let y = 0; y < 27 && !gebaut; y++) for (let x = 0; x < 43 && !gebaut; x++) gebaut = !!f.baue('turm', x, y);
    expect(gebaut).toBe(true);
    f.zeit = 240 * 0.65; f.schritt(0.01);
    expect(f.licht).toBe(0);
    expect(f.strom.je.turm).toBeCloseTo(1.5);
  });
  it('trockene Salzseen geben Lithiumsalz frei, und Bohrminen darauf überstehen das Laden', () => {
    const f = new Fabrik('salz');
    f.lager.barren = 1000;
    const rand: [number, number][] = [];
    for (let y = 0; y < 28; y++) for (let x = 0; x < 44; x++) if (f.gesperrt(x, y) && !f.karte.erz(x, y) && f.karte.abstand(x, y) > 0.7) rand.push([x, y]);
    expect(f.hindernis('mine', ...rand[0])).toMatch(/Salzsee/);
    f.tiefe = ROHRE;
    const g = f.baue('mine', ...rand[0])!;
    laufe(f, 12);
    expect(g.ausgang[0]).toBe('erz');
    expect(entpacke(packe(f), 'salz')!.gebaeude.length).toBe(2);
  });
  it('Elektrolyse macht zwei Barren, der Sonnenofen braucht Tag statt Strom', () => {
    const s = new Fabrik('salz'), w = new Fabrik('wueste');
    for (const [f, k] of [[s, 'elektrolyse'], [w, 'sonnenofen']] as const) { f.lager.barren = f.lager.stoff = 1000; f.forschung[k] = 1; f.neueWerte(); f.baue(k, 20, 11)!.eingang.erz = 1; }
    laufe(s, 6); laufe(w, 2);
    expect(s.bei(20, 11)!.ausgang).toEqual(['barren', 'barren']);
    expect(w.bei(20, 11)!.ausgang).toEqual(['barren']);
    w.zeit = 240 * 0.65; w.bei(20, 11)!.eingang.erz = 1; w.bei(20, 11)!.ausgang = [];
    laufe(w, 10);
    expect(w.bei(20, 11)!.ausgang).toEqual([]);
    expect(w.zustand(w.bei(20, 11)!)).toBe('Wartet auf den Tag.');
  });
});

describe('Sternentor', () => {
  it('zwölf Abschnitte aus allen Lagern, dann ein neues Sonnensystem', () => {
    const r = reiseMit('eis', 'lava');
    expect(r.torHindernis()).toMatch(/50 Formfedern/);
    r.fabriken[0].lager.formfeder = 30; r.fabriken[1].lager.formfeder = 470;
    expect(r.torHindernis()).toMatch(/100 MW/);
    for (const f of r.fabriken) f.strom.je.kraft = 5000;
    expect(r.baueTor()).toBe(true);
    expect(r.fabriken.map((f) => f.lager.formfeder)).toEqual([0, 450]);
    for (let i = 0; i < 3; i++) expect(r.baueTor()).toBe(true);
    expect(r.vorrat('formfeder')).toBe(0);
    expect(r.torHindernis()).toMatch(/Kern vom Wüstenplaneten/);
    for (const id of ['wueste', 'salz'] as const) { const f = new Fabrik(id); kern(f); f.lager.kernrechner = f.lager.grosszelle = 5000; r.fabriken.push(f); }
    r.gleicheAb();
    while (r.baueTor());
    expect([r.tor, r.durchsTor(), r.system, r.tor, r.angekommen]).toEqual([12, true, 2, 0, true]);
    expect([r.ziel, r.planeten()]).toEqual(['huelle', HUELLWELTEN]);
    expect(r.flugHindernis('salz')).toMatch(/anderen Sonnensystem/);
    const n = r.fliege('sturm')!;
    expect([n.ort, n.name, n.haerte, n.lager.barren]).toEqual(['sturm2', 'Sturmplanet', 1.5, 1100]);
    expect(r.flugHindernis('pilz')).toMatch(/Kern vom Sturmplaneten/);
    expect(n.boni).toEqual({ eis: 1, lava: 1, wueste: 1, salz: 1 });
    expect(r.torHindernis()).toMatch(/Sternenhülle/);
    kern(n);
    r.gleicheAb();
    expect(n.boni.sturm).toBe(1);
  });
  it('ein alter Stand mit den ersten Planeten hinter dem Tor behält sie, danach kommen die neuen', () => {
    const r = reiseMit(...TORWELTEN), alt = new Fabrik('eis', 2);
    r.system = 2; r.fabriken.push(alt); kern(alt);
    expect([r.ziel, r.planeten(), alt.name]).toEqual(['tor', TORWELTEN, 'Eisplanet 2']);
    r.gleicheAb();
    expect(r.torPreis).toMatchObject({ menge: 100, mw: 200 });
    r.tor = 12;
    expect([r.durchsTor(), r.system, r.ziel]).toEqual([true, 3, 'huelle']);
    expect(r.fliege('pilz')!.name).toBe('Pilzplanet 3');
  });
});

describe('Sternenhülle', () => {
  /** Zweites Sonnensystem, alle vier neuen Planeten am Kern. */
  const imZweiten = () => {
    const r = reiseMit('eis');
    r.system = 2;
    for (const id of HUELLWELTEN) { const f = new Fabrik(id, 2); kern(f); r.fabriken.push(f); }
    r.gleicheAb();
    return r;
  };
  const katapult = (f: Fabrik) => {
    f.forschung.katapult = f.forschung.empfaenger = f.forschung.funkstrom = 1; f.neueWerte();
    Object.assign(f.lager, { barren: 5000, stoff: 5000 }); mast(f); f.anderer.funk = 500;
    return f.baue('katapult', 20, 10) ?? expect.fail(f.hindernis('katapult', 20, 10)!);
  };
  it('das Katapult schießt das gesuchte Teil aus dem Lager, bis der Abschnitt steht', () => {
    const r = imZweiten(), f = r.auf('pilz')!, g = katapult(f);
    r.aktiv = f;
    expect(r.huellPreis).toEqual({ teil: 'lichtsegel', aus: ['pilz', 'kristall'], menge: 20 });
    f.lager.lichtsegel = 25;
    laufeReise(r, 21);
    expect(g.schuesse).toBeGreaterThan(3);
    laufeReise(r, 140);
    expect([r.tor, r.geladen, f.lager.lichtsegel, f.anderer.huelle]).toEqual([1, 5, 0, 1]);
    expect(f.zustand(g)).toMatch(/Wartet auf Lichtsegel/);
    // Jeder Abschnitt gibt Strom.
    f.baue('empfaenger', 24, 10) ?? expect.fail(f.hindernis('empfaenger', 24, 10)!);
    laufeReise(r, 1);
    expect(f.strom.je.empfaenger).toBeCloseTo(3);
  });
  it('achtzehn Abschnitte aus drei Teilen, dann geht es zum nächsten Stern', () => {
    const r = imZweiten(), f = r.auf('ruinen')!, teile: string[] = [];
    expect(r.durchsTor()).toBe(false);
    for (let i = 0; i < HUELL_ABSCHNITTE; i++) { teile.push(r.huellPreis.teil); f.geschossen = r.huellPreis.menge; r.gleicheAb(); expect(r.tor).toBe(i + 1); }
    expect([...new Set(teile)]).toEqual(['lichtsegel', 'blitzkern', 'quantenkern']);
    expect(f.anderer.bedarf).toBeNull();
    expect([r.durchsTor(), r.system, r.ziel, r.tor]).toEqual([true, 3, 'tor', 0]);
    expect(r.fliege('eis')!.name).toBe('Eisplanet 3');
    expect(f.anderer).toMatchObject({ tor: 12, huelle: 18 });
  });
  it('zwei Katapulte schießen die ganze Hülle in unter einer Dreiviertelstunde', () => {
    const r = imZweiten(), f = r.auf('ruinen')!;
    r.aktiv = f;
    katapult(f); f.forschung.nullpunkt = 1; f.neueWerte();
    f.baue('katapult', 24, 10) ?? expect.fail(f.hindernis('katapult', 24, 10)!);
    let t = 0;
    for (; t < 3600 && r.tor < HUELL_ABSCHNITTE; t += 0.1) { f.anderer.funk = 500; for (const k of ['lichtsegel', 'blitzkern', 'quantenkern'] as const) f.lager[k] = 50; r.schritt(0.1); }
    expect(r.tor).toBe(HUELL_ABSCHNITTE);
    expect(t / 60).toBeGreaterThan(20);
    expect(t / 60).toBeLessThan(45);
  });
  it('überzählige Teile zählen weiter oder kommen zurück ins Lager', () => {
    const r = imZweiten(), f = r.auf('pilz')!;
    f.geschossen = 25; r.gleicheAb();
    expect([r.tor, r.geladen]).toEqual([1, 5]);
    r.tor = 5; r.geladen = 0;
    f.geschossen = r.huellPreis.menge + 3; r.gleicheAb();
    expect([r.tor, r.geladen, f.lager.lichtsegel]).toEqual([6, 0, 3]);
  });
  it('nimmt nichts an, bevor die Kerne der Metallplaneten erreicht sind', () => {
    const r = reiseMit('eis'); r.system = 2;
    const f = new Fabrik('pilz', 2); kern(f); r.fabriken.push(f); r.gleicheAb();
    const g = katapult(f); f.lager.lichtsegel = 5;
    laufeReise(r, 5);
    expect([f.lager.lichtsegel, f.zustand(g)]).toEqual([5, 'Erreiche zuerst den Kern vom Kristallplaneten.']);
  });
});

describe('Speichern', () => {
  const daten = new Map<string, string>();
  beforeEach(() => {
    daten.clear();
    vi.stubGlobal('localStorage', new Proxy({
      getItem: (k: string) => daten.get(k) ?? null, setItem: (k: string, v: string) => { daten.set(k, v); }, removeItem: (k: string) => { daten.delete(k); },
    }, { ownKeys: () => [...daten.keys()], getOwnPropertyDescriptor: () => ({ enumerable: true, configurable: true }) }));
  });
  afterEach(() => vi.unstubAllGlobals());

  it('ganze Reise samt Tor, Zielen und zweitem Sonnensystem', () => {
    const r = reiseMit(...TORWELTEN);
    r.fabriken[0].lager.barren = r.fabriken[0].lager.stoff = 1000;
    r.fabriken[0].baue('frachter', 20, 11)!.ziel = 'salz';
    r.fabriken[1].lager.nickel = 44;
    r.system = 2; r.tor = 3; r.geladen = 7;
    speichere(r);
    // Noch auf keinem Planeten hinter dem Tor gelandet: Die Reise steht trotzdem in Sonnensystem 2.
    expect([lade()!.system, lade()!.angekommen]).toEqual([2, true]);
    r.fliege('pilz');
    speichere(r);
    const n = lade()!;
    expect([n.system, n.tor, n.geladen, n.aktiv.ort, n.fabriken.length]).toEqual([2, 3, 7, 'pilz2', 5]);
    expect(n.suche('eis')!.gebaeude[1].ziel).toBe('salz');
    expect(n.suche('lava')!.lager.nickel).toBe(44);
    expect(n.fabriken.map(packe).sort()).toEqual(r.fabriken.map(packe).sort());
    loescheAlles();
    expect(lade()).toBeNull();
  });
  it('alte Stände einzelner Planeten werden eine Reise, wartende Fracht geht nicht verloren', () => {
    const e = new Fabrik('eis'), l = new Fabrik('lava');
    e.zeit = 500; l.zeit = 900; e.forschung.tunnel = 1; l.leistung.mine = 3;
    daten.set('kernwerk.eis', packe(e)); daten.set('kernwerk.lava', packe(l));
    daten.set('kernwerk.fracht.lava', JSON.stringify({ barren: 20, stoff: 5 }));
    const r = lade()!;
    expect(r.aktiv.id).toBe('lava');
    expect(r.fabriken.map((f) => [f.forschung.tunnel, f.leistung.mine])).toEqual([[1, 3], [1, 3]]);
    expect([r.aktiv.lager.nickel, r.aktiv.lager.stoff]).toEqual([20, 5]);
    expect(daten.has('kernwerk.fracht.lava')).toBe(false);
  });
  it('ein kaputter Planet reißt die anderen nicht mit', () => {
    speichere(reiseMit('eis', 'lava'));
    daten.set('kernwerk.lava', '{');
    expect(lade()!.fabriken.map((f) => f.ort)).toEqual(['eis']);
  });
});
