import { PLANET_IDS, ROHRE, START_BARREN, TEMPO } from '../src/daten';
import { Fabrik } from '../src/fabrik';
import { ladeKarte } from '../src/karte';
import { bauer, laufe, mast, reich } from './hilfe';

describe('Karte', () => {
  it.each(PLANET_IDS)('%s hat alle Rohstoffe und eine freie Kapsel', (id) => {
    const k = ladeKarte(id);
    const arten = new Set<string>();
    for (let x = 0; x < 44; x++) for (let y = 0; y < 28; y++) if (k.erz(x, y)) arten.add(k.erz(x, y)!);
    expect([...arten].sort()).toEqual(['eigen', 'erz', 'roh']);
    expect(k.abstand(...k.kapsel)).toBeGreaterThan(3);
  });
});

describe('Bauen', () => {
  it('kostet Barren und gibt beim Abriss alles zurück', () => {
    const f = new Fabrik('eis');
    const g = f.baue('mine', 12, 19)!;
    expect(f.lager.barren).toBe(START_BARREN - 10);
    expect(f.reisseAb(g)).toBe(true);
    expect(f.lager.barren).toBe(START_BARREN);
    expect(f.bei(12, 19)).toBeUndefined();
  });
  it('lehnt mit Grund ab', () => {
    const f = new Fabrik('lava');
    expect(f.hindernis('mine', 20, 14)).toMatch(/Erz/);
    expect(f.hindernis('geo', 20, 14)).toMatch(/Spalte/);
    expect(f.hindernis('zelle', 20, 14)).toMatch(/nicht/);
    expect(f.hindernis('band', 3, -21)).toMatch(/Karte/);
    expect(f.hindernis('montage', 3, 47)).toMatch(/Karte/);
    expect(f.hindernis('band', ...f.karte.kapsel)).toMatch(/steht/);
    f.lager.barren = 5;
    expect(f.hindernis('wind', 20, 14)).toBe('Dir fehlen 3 Barren.');
    expect(f.baue('wind', 20, 14)).toBeNull();
    expect(f.lager.barren).toBe(5);
  });
  it('reißt die Kapsel nicht ab und erlaubt nur einen Kernbohrer', () => {
    const f = reich(new Fabrik('eis'));
    expect(f.reisseAb(f.gebaeude[0])).toBe(false);
    f.baue('bohrer', 20, 10);
    expect(f.hindernis('bohrer', 24, 10)).toMatch(/nur einen/);
  });
});

describe('Bänder', () => {
  it('bringen Waren in die Kapsel, auch um Ecken', () => {
    const f = new Fabrik('eis');
    bauer(f).band([19, 17], [21, 17], [21, 19], [23, 19]);
    f.bei(19, 17)!.waren.push({ ware: 'barren', pos: 0, von: 3 });
    const vorher = f.lager.barren;
    laufe(f, 5);
    expect(f.lager.barren).toBe(vorher + 1);
  });
  it('stauen am Ende, ohne etwas zu verlieren', () => {
    const f = reich(new Fabrik('eis'));
    const b = bauer(f);
    b.setz('mine', 12, 19);
    b.band([13, 19], [16, 19]);
    laufe(f, 200);
    const waren = f.gebaeude.flatMap((g) => g.waren);
    expect(waren.length).toBe(3 * 3);
    expect(f.zustand(f.bei(15, 19)!)).toMatch(/Staut/);
    for (const g of f.gebaeude) for (let i = 1; i < g.waren.length; i++) expect(g.waren[i - 1].pos - g.waren[i].pos).toBeGreaterThanOrEqual(TEMPO.bandAbstand - 1e-9);
    laufe(f, 20);
    expect(f.gebaeude.flatMap((g) => g.waren).length).toBe(9);
  });
  it('nehmen nichts von vorne an und die Kapsel kein Erz', () => {
    const f = reich(new Fabrik('eis'));
    f.baue('band', 20, 12, 1); f.baue('band', 21, 12, 3);
    f.bei(20, 12)!.waren.push({ ware: 'erz', pos: 0, von: 3 });
    f.baue('band', 22, 19, 1);
    f.bei(22, 19)!.waren.push({ ware: 'erz', pos: 0, von: 3 });
    laufe(f, 5);
    expect(f.bei(20, 12)!.waren.length).toBe(1);
    expect(f.bei(22, 19)!.waren.length).toBe(1);
  });
});

describe('Maschinen', () => {
  it('Mine und Schmelze füllen die Kapsel; ohne Strom mit 40 % Tempo', () => {
    const f = reich(new Fabrik('eis'));
    const b = bauer(f);
    b.setz('mine', 12, 19); b.band([13, 19], [18, 19]); b.setz('schmelze', 18, 19); b.band([19, 19], [23, 19]);
    laufe(f, 100);
    // 100 s * 0,4 / 4 s = 10 Erze, abzüglich Weg
    expect(f.geliefert.barren).toBeGreaterThanOrEqual(7);
    expect(f.geliefert.barren).toBeLessThanOrEqual(10);
    b.setz('wind', 20, 14); b.setz('wind', 21, 14); b.setz('mast', 17, 15);
    const vorher = f.geliefert.barren;
    laufe(f, 100);
    expect(f.geliefert.barren - vorher).toBeGreaterThanOrEqual(23);
  });
  it('Montagewerk baut aus 2 Stoff und 1 Barren ein Rohr', () => {
    const f = reich(new Fabrik('lava'));
    const m = f.baue('montage', 20, 12)!;
    m.eingang = { stoff: 4, barren: 1 };
    laufe(f, 60);
    expect(m.ausgang).toEqual(['rohr']);
    expect(m.eingang).toEqual({ stoff: 2, barren: 0 });
    expect(f.zustand(m)).toBe('Wartet auf Barren.');
  });
  it('legt nichts auf das Band, das in die Maschine führt', () => {
    const f = reich(new Fabrik('eis'));
    f.baue('schmelze', 20, 12); f.baue('band', 19, 12, 1);
    f.bei(20, 12)!.ausgang.push('barren');
    laufe(f, 2);
    expect(f.bei(19, 12)!.waren.length).toBe(0);
  });
  it('Kernbohrer steht ohne Strom und bohrt mit Strom', () => {
    const f = reich(new Fabrik('eis'));
    const d = f.baue('bohrer', 20, 12)!;
    d.eingang.rohr = 3;
    laufe(f, 60);
    expect(f.tiefe).toBe(0);
    expect(f.zustand(d)).toMatch(/kein Strom/);
    for (let i = 0; i < 6; i++) f.baue('wind', 14 + i, 10);
    laufe(f, 31);
    expect(f.tiefe).toBe(0);
    f.baue('mast', 17, 12);
    laufe(f, 31);
    expect(f.tiefe).toBe(3);
  });
  it('Brennstoffzelle liefert nur mit Eis, Solarfeld nur am Tag', () => {
    const f = mast(reich(new Fabrik('eis')));
    const z = f.baue('zelle', 20, 12)!;
    laufe(f, 1);
    expect(f.strom.angebot).toBe(0);
    z.eingang.eis = 1;
    laufe(f, 1);
    expect(f.strom.angebot).toBe(4);
    laufe(f, 4);
    expect(f.strom.angebot).toBe(0);
    f.baue('solar', 25, 5);
    f.zeit = 240 * 0.15; laufe(f, 0.1); // Mittag
    expect(f.strom.angebot).toBeCloseTo(0.4);
    f.zeit = 240 * 0.65; laufe(f, 0.1); // Mitternacht
    expect(f.strom.angebot).toBe(0);
  });
});

describe('Der Planet verändert sich', () => {
  const gesperrte = (f: Fabrik) => { let n = 0; for (let x = 0; x < 44; x++) for (let y = 0; y < 28; y++) if (f.gesperrt(x, y)) n++; return n; };
  it('Lava wird Bauland, Eis wird Wasser', () => {
    const l = new Fabrik('lava'), e = new Fabrik('eis');
    const l0 = gesperrte(l), e0 = gesperrte(e);
    l.tiefe = e.tiefe = ROHRE;
    expect(l0).toBeGreaterThan(30);
    expect(gesperrte(l)).toBe(0);
    expect(gesperrte(e)).toBeGreaterThan(e0 * 1.5);
  });
});
