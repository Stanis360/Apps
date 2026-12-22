import { GEBAEUDE, PLANET_IDS, ROHRE, TEILE, TEIL_IDS, ausLager, rezept } from '../src/daten';
import type { PlanetId, Typ } from '../src/daten';
import { Fabrik, POSTEN } from '../src/fabrik';
import { ENDLOS, FESTE, MASCHINEN_IDS, baum, brauchtForschung, festeErforscht, finde, forschungsKosten, leistungsPreis } from '../src/forschung';
import { MEILENSTEINE, pruefeMeilensteine } from '../src/meilensteine';
import { entpacke, packe } from '../src/speicher';
import { laufe, mast } from './hilfe';

const voll = (id: PlanetId, ...keys: string[]) => {
  const f = new Fabrik(id);
  for (const p of POSTEN) f.lager[p] = 1e6;
  for (const k of keys) { if (!finde(id, k)) throw new Error(k); f.forschung[k] = 1; }
  f.neueWerte();
  return f;
};
/** Genug Strom, ohne ihn zu bauen. */
const strom = (f: Fabrik, mw = 1000) => { f.forschung.funkstrom = 1; f.neueWerte(); f.anderer.funk = mw; return mast(f); };
const fluss = (f: Fabrik, breit = 1): [number, number] => {
  for (let y = 1; y < 26; y++) for (let x = 1; x < 42; x++) {
    let ok = true;
    for (let i = 0; i < breit; i++) for (let j = 0; j < breit; j++) ok &&= f.gesperrt(x + i, y + j) && !f.bei(x + i, y + j);
    if (ok) return [x, y];
  }
  throw new Error('kein Fluss');
};

describe('Forschungsbaum', () => {
  it.each(PLANET_IDS)('%s: 65 verschiedene Forschungen, jede Voraussetzung liegt davor', (id) => {
    const alle = baum(id).flat();
    expect(alle.length).toBe(65);
    expect(new Set(alle.map((f) => f.key)).size).toBe(65);
    baum(id).forEach((reihe, r) => reihe.forEach((f) => { if (f.auch) expect(f.auch[0]).toBeLessThanOrEqual(r); }));
  });
  it.each(PLANET_IDS)('%s: jede Forschung ändert die Werte oder schaltet ein Gebäude frei', (id) => {
    for (const f of baum(id).flat()) {
      const a = new Fabrik(id), b = new Fabrik(id);
      b.forschung[f.key] = 1;
      b.neueWerte();
      const zeig = (x: Fabrik) => JSON.stringify([x.w, (['mine', 'schmelze', 'bohrer', 'labor'] as Typ[]).map((t) => x.w.bedarf(t))]);
      expect(brauchtForschung(f.key as Typ) ? b.verfuegbar(f.key as Typ) && !a.verfuegbar(f.key as Typ) : zeig(a) !== zeig(b), f.key).toBe(true);
    }
  });
  it('kostet Material, dauert im Labor und schaltet frei', () => {
    const f = new Fabrik('eis');
    f.lager.barren = 200; f.lager.stoff = 100;
    expect(f.forschungsHindernis(0, 0)).toMatch(/Labor/);
    f.baue('labor', 20, 12);
    expect(f.forschungsHindernis(1, 0)).toBe('Braucht zuerst: Tunnel');
    expect(f.hindernis('tunnel', 20, 8)).toMatch(/erforschen/);
    strom(f);
    expect(f.erforsche(0, 0)).toBe(true);
    expect([f.lager.barren, f.lager.stoff]).toEqual([130, 85]);
    expect(f.erforsche(0, 1)).toBe(false);
    laufe(f, 58);
    expect(f.forschung.tunnel).toBeUndefined();
    laufe(f, 3);
    expect(f.forschung.tunnel).toBe(1);
    expect(f.kannBauen('tunnel', 20, 8)).toBe(true);
  });
  it('zwei Labore forschen doppelt so schnell, ohne Strom nur mit 40 %', () => {
    const f = voll('eis');
    f.baue('labor', 20, 12); f.baue('labor', 23, 12);
    f.erforsche(0, 0);
    laufe(f, 30);
    expect(f.forscht!.t).toBeCloseTo(0.4, 1);
  });
  it('endlose Stufen werden 1,5-mal so teuer', () => {
    expect(forschungsKosten('eis', {}, ENDLOS, 0)).toEqual({ barren: 300, stoff: 150, probe3: 20 });
    expect(forschungsKosten('eis', { tempo: 2 }, ENDLOS, 0)).toEqual({ barren: 675, stoff: 338, probe3: 45 });
  });
});

describe('Neue Gebäude', () => {
  it('Tunnel bringt Waren unter anderen Gebäuden durch', () => {
    const f = voll('eis', 'tunnel');
    f.baue('band', 13, 11, 1); const e = f.baue('tunnel', 14, 11, 1)!; f.baue('schmelze', 16, 11); const a = f.baue('tunnel', 19, 11, 1)!; f.baue('band', 20, 11, 1);
    expect([e.rolle, a.rolle]).toEqual(['ein', 'aus']);
    expect(f.tunnelRolle(20, 11, 1)).toBe('ein');
    for (let i = 0; i < 3; i++) { f.bei(13, 11)!.waren.push({ ware: 'erz', pos: 0.8 - i * 0.4, von: 3 }); }
    laufe(f, 10);
    expect(f.bei(20, 11)!.waren.length).toBe(3);
    expect(f.bei(16, 11)!.eingang).toEqual({});
    expect(entpacke(packe(f), 'eis')!.bei(19, 11)!.rolle).toBe('aus');
  });
  it('Verteiler teilt gleichmäßig, Filter sortiert', () => {
    const f = voll('eis', 'verteiler', 'filter');
    f.baue('band', 14, 11, 1); f.baue('verteiler', 15, 11); f.baue('band', 16, 11, 1); f.baue('band', 15, 10, 0);
    f.bei(14, 11)!.waren.push({ ware: 'erz', pos: 0.9, von: 3 }, { ware: 'erz', pos: 0.5, von: 3 });
    laufe(f, 3);
    expect([f.bei(16, 11)!.waren.length, f.bei(15, 10)!.waren.length]).toEqual([1, 1]);
    f.baue('band', 24, 11, 1); f.baue('filter', 25, 11, 1); f.baue('band', 26, 11, 1); f.baue('band', 25, 12, 2);
    f.bei(24, 11)!.waren.push({ ware: 'erz', pos: 0.9, von: 3 }, { ware: 'barren', pos: 0.5, von: 3 });
    laufe(f, 3);
    expect(f.bei(26, 11)!.waren.map((w) => w.ware)).toEqual(['barren']);
    expect(f.bei(25, 12)!.waren.map((w) => w.ware)).toEqual(['erz']);
  });
  it('Akku trägt den Strom in die Nacht', () => {
    const f = mast(voll('eis', 'akku'));
    const m = f.baue('montage', 20, 12)!;
    f.baue('akku', 23, 12);
    m.eingang = { stoff: 6, barren: 3 };
    f.ladung = 10;
    laufe(f, 5);
    expect(f.strom.anteil).toBe(1);
    laufe(f, 10);
    expect(f.ladung).toBe(0);
    expect(f.strom.anteil).toBe(0);
  });
  it('Drohnen bringen nur, was die andere Station empfängt', () => {
    const f = strom(voll('eis', 'station'));
    const a = f.baue('station', 14, 11)!, b = f.baue('station', 28, 8)!;
    f.stelleUm(b, 'stoff', 'aus');
    a.ausgang = ['stoff', 'erz', 'stoff', 'stoff'];
    laufe(f, 10);
    expect(b.ausgang).toEqual(['stoff', 'stoff', 'stoff']);
    expect(a.ausgang).toEqual(['erz']);
  });
  it('Raumfrachter schickt Barren ab 50 Stück los', () => {
    const f = voll('lava');
    expect(f.hindernis('frachter', 20, 12)).toMatch(/Kern/);
    f.anderer.orte = ['eis'];
    const g = f.baue('frachter', 20, 12)!;
    g.eingang = { barren: 49 };
    laufe(f, 1);
    expect(f.versandt).toEqual([]);
    g.eingang.barren = 50;
    laufe(f, 1);
    expect(f.versandt).toEqual([{ ziel: 'eis', ladung: { barren: 50 } }]);
    laufe(f, 25);
    expect(g.arbeitet).toBe(false);
  });
  it('Großmine zählt wie sechs Bohrminen, Großschmelze wie sechs Schmelzen', () => {
    const f = strom(voll('eis', 'grossmine', 'grossschmelze', 'puffer'));
    expect(f.hindernis('grossmine', 20, 12)).toMatch(/vier Felder/);
    const m = f.baue('grossmine', 5, 5)!, s = f.baue('grossschmelze', 20, 12)!;
    f.baue('band', 7, 5, 1); f.baue('puffer', 8, 5);
    s.eingang.erz = 12;
    f.baue('band', 22, 12, 1); f.baue('puffer', 23, 12);
    laufe(f, 20);
    expect(f.bei(8, 5)!.ausgang.length).toBeGreaterThanOrEqual(27);
    expect(m.arbeitet).toBe(true);
    expect(f.gebaut.barren).toBe(12);
  });
  it('Eis: Pontons, Ozeanpumpe, Tiefseebergbau und Fusion', () => {
    const f = strom(voll('eis'));
    const [x, y] = fluss(f);
    expect(f.hindernis('band', x, y)).toMatch(/Wasser/);
    Object.assign(f.forschung, { ponton: 1, pumpe: 1, grossmine: 1, tiefsee: 1, fusion: 1, methan: 1 });
    f.neueWerte();
    f.tiefe = ROHRE;
    expect(f.kannBauen('band', x, y)).toBe(true);
    expect(f.hindernis('pumpe', 20, 12)).toMatch(/Wasser/);
    const p = f.baue('pumpe', x, y)!;
    laufe(f, 5);
    expect(p.ausgang).toEqual(['eis', 'eis', 'eis']);
    const g = f.baue('grossmine', ...fluss(f, 2))!;
    laufe(f, 5);
    expect(g.ausgang[0]).toBe('erz');
    f.anderer.funk = 0;
    f.baue('fusion', 20, 12)!.eingang.eis = 5; f.baue('methan', 23, 12)!.eingang.roh = 5;
    laufe(f, 0.5);
    expect(f.strom.je).toMatchObject({ fusion: 40, methan: 8 });
  });
  it('Lava: Pumpe, Lavaschmelze, Magmakraftwerk und Glut halten', () => {
    const f = strom(voll('lava', 'lavapumpe', 'lavaschmelze', 'magma'));
    const p = f.baue('lavapumpe', ...fluss(f))!;
    laufe(f, 2);
    expect(p.ausgang[0]).toBe('erz');
    expect(f.hindernis('magma', 20, 12)).toMatch(/Lava/);
    expect(f.hindernis('lavaschmelze', 20, 12)).toMatch(/Lava/);
    f.baue('magma', ...fluss(f, 2));
    f.schritt(0.1);
    expect(f.strom.je.magma).toBe(20);
    f.tiefe = ROHRE;
    expect(() => fluss(f)).toThrow();
    f.glut = true;
    expect(f.kannBauen('magma', ...fluss(f, 2))).toBe(true);
    expect(f.verfuegbar('fusion')).toBe(false);
  });
});

describe('Schächte und Proben', () => {
  it('ab der zweiten Schicht kommen Proben, am Kern jede gewünschte Sorte', () => {
    const f = strom(voll('eis'));
    for (const p of ['probe1', 'probe2', 'probe3'] as const) f.lager[p] = 0;
    const d = f.baue('bohrer', 20, 12)!;
    const bohr = (tiefe: number) => { f.tiefe = tiefe; d.eingang.rohr = 1; laufe(f, 31); };
    bohr(12); expect(f.lager.probe1).toBe(0);
    bohr(13); expect(f.lager.probe1).toBe(10);
    bohr(30); expect(f.lager.probe2).toBe(10);
    bohr(59); expect(f.kernZeit).not.toBeNull();
    bohr(60); expect(f.lager.probe3).toBe(10);
    f.stelleUm(d, 'probe1');
    bohr(60); expect(f.lager.probe1).toBe(20);
    expect(f.tiefe).toBe(60);
  });
  it('mehrere Kernbohrer haben eigene Schächte, und ein neuer Bohrer setzt den alten Schacht fort', () => {
    const f = strom(voll('eis', 'schacht5'));
    const a = f.baue('bohrer', 14, 11)!, b = f.baue('bohrer', 17, 11)!;
    a.eingang.rohr = 2; b.eingang.rohr = 1;
    laufe(f, 25);
    expect(f.schaechte).toEqual([2, 1]);
    f.reisseAb(a);
    expect(f.baue('bohrer', 20, 11)!.schacht).toBe(0);
    const g = entpacke(packe(f), 'eis')!;
    expect(g.schaechte).toEqual([2, 1]);
    expect(g.gebaeude.map((x) => x.schacht)).toEqual(f.gebaeude.map((x) => x.schacht));
    for (let i = 0; i < 3; i++) f.baue('bohrer', 14 + i * 3, 8);
    expect(f.hindernis('bohrer', 26, 8)).toMatch(/Mehr als 5/);
  });
});

describe('Teilewerk und Leistung', () => {
  it('stellt jedes Bauteil nach Rezept her', () => {
    const f = strom(voll('eis'));
    f.tiefe = ROHRE;
    const g = f.baue('teilewerk', 20, 12)!;
    for (const t of TEIL_IDS) {
      f.stelleUm(g, t);
      const vorher = { ...f.lager };
      for (const [w, n] of rezept(t, 'eis')) if (!ausLager(w)) g.eingang[w as 'barren'] = n;
      laufe(f, TEILE[t].sekunden + 1);
      expect(g.ausgang, t).toEqual([t]);
      // Liegen alle Zutaten im Lager, hat das nächste Stück schon begonnen.
      const laeufe = g.laeuft ? 2 : 1;
      for (const [w, n] of rezept(t, 'eis')) if (ausLager(w)) expect(f.lager[w]).toBe(vorher[w] - n * laeufe);
      Object.assign(g, { ausgang: [], laeuft: undefined, fortschritt: 0 });
    }
  });
  it('Teile aus tieferen Schichten warten auf den Schacht', () => {
    const f = strom(voll('eis'));
    const g = f.baue('teilewerk', 20, 12)!;
    f.stelleUm(g, 'steuer');
    g.eingang.spule = 2;
    laufe(f, 20);
    expect(g.ausgang).toEqual([]);
    expect(f.zustand(g)).toMatch(/ab 30 Rohren/);
  });
  it('alle zwölf Maschinen lassen sich zehnmal verbessern, bezahlt mit Teilen', () => {
    const f = new Fabrik('eis');
    expect(f.verbessere('mine')).toBe(false);
    f.lager.zahnrad = 25;
    expect(f.verbessere('mine')).toBe(true);
    expect(f.lager.zahnrad).toBe(5);
    expect(f.w.mine.erz).toBeCloseTo(1.1);
    for (const p of POSTEN) f.lager[p] = 1e5;
    for (const m of MASCHINEN_IDS) while (f.verbessere(m));
    expect(MASCHINEN_IDS.map((m) => f.leistung[m])).toEqual(new Array(12).fill(10));
    expect(leistungsPreis('mine', 5)).toEqual([['formfeder', 20]]);
    expect(leistungsPreis('labor', 9)).toEqual([['kern', 60], ['kernrechner', 160]]);
    expect(leistungsPreis('mine', 10)).toEqual([]);
    expect([f.w.mine.erz, f.w.band, f.w.bohrer, f.w.strom.wind, f.w.akku]).toEqual([4, 4, 4, 2, 800]);
  });
});

describe('Meilensteine', () => {
  it('jeder ist erreichbar und zahlt sein Paket genau einmal', () => {
    const f = voll('eis');
    for (const p of POSTEN) f.lager[p] = 0;
    expect(pruefeMeilensteine(f)).toEqual([]);
    f.geliefert.barren = 100;
    expect(pruefeMeilensteine(f).map((m) => m.key)).toEqual(['lieferung']);
    expect(f.lager.barren).toBe(50);
    expect(pruefeMeilensteine(f)).toEqual([]);
    for (const v of baum('eis').slice(0, ENDLOS).flat()) f.forschung[v.key] = 1;
    expect(festeErforscht('eis', f.forschung)).toBe(FESTE);
    f.gebaut.rohr = 1; f.schaechte = new Array(12).fill(60); f.kernZeit = 2000; f.strom.angebot = 1000; f.strom.je.empfaenger = 100; f.nachtGeschafft = true; Object.assign(f.anderer, { kerne: 7, tor: 12, huelle: 18, system: 2, gelandet: 1 }); f.lager.formfeder = 50; f.lager.barren = 5000;
    f.umgebaut = 150; f.geborgen = f.karte.wracks.map((_, i) => i); f.gesammelt = 5;
    f.mastWeite = 999; f.setze('mast', 0, 0); f.setze('solar', 1, 0); f.setze('solar', 151, 0); f.setze('mine', 120, 5);
    (f as unknown as { minute: number[] }).minute[0] = 300;
    f.gesammelt = 10; f.siedler = 100; f.erledigt = 30;
    for (let i = 0; i < 160; i++) f.setze(i < 15 ? 'mast' : 'laterne', 60 + (i % 40), Math.floor(i / 40));
    pruefeMeilensteine(f);
    expect(Object.keys(f.meilen).length).toBe(MEILENSTEINE.length);
    expect(MEILENSTEINE.length).toBe(41);
  });
  it('eine Nacht mit genug Strom zählt, eine mit Strommangel nicht', () => {
    for (const mw of [100, 0.1]) {
      const f = strom(voll('eis'), mw);
      f.forschung.puffer = 1; f.neueWerte();
      f.baue('mine', 5, 5); f.baue('band', 6, 5, 1); f.baue('puffer', 7, 5);
      laufe(f, 240, 1 / 10);
      expect(f.nachtGeschafft).toBe(mw === 100);
    }
  });
});

it('Stände aus der ersten Version laden weiter', () => {
  const alt = { version: 1, id: 'eis', lager: { barren: 77, stoff: 5 }, tiefe: 21, zeit: 900, kernZeit: null, gebaut: { barren: 9, stoff: 9, rohr: 9 }, geliefert: { barren: 5, stoff: 5 },
    gebaeude: [{ typ: 'wind', x: 20, y: 15, richtung: 1, waren: [], eingang: {}, ausgang: [], fortschritt: 0 }, { typ: 'bohrer', x: 24, y: 8, richtung: 1, waren: [], eingang: { rohr: 1 }, ausgang: [], fortschritt: 0.5, laeuft: 'rohr' }] };
  const f = entpacke(JSON.stringify(alt), 'eis')!;
  expect([f.lager.barren, f.lager.probe1, f.tiefe, f.gebaeude[2].schacht, f.windGebaut]).toEqual([77, 0, 21, 0, true]);
  laufe(f, 5);
});
it('Kosten sinken durch Forschung, aber nie auf null', () => {
  const f = voll('lava', 'leichtbau');
  expect(f.kosten('bohrer').barren).toBe(GEBAEUDE.bohrer.barren * 0.75);
  f.forschung.baukunst = 80; f.neueWerte();
  expect(f.kosten('band').barren).toBe(1);
});
