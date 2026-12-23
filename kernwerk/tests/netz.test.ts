import { MAST_WEITE } from '../src/daten';
import { Fabrik } from '../src/fabrik';
import { naechstesZiel } from '../src/ziele';
import { laufe, reich } from './hilfe';

const neu = () => reich(new Fabrik('eis'));

describe('Strommasten', () => {
  it('nehmen Strom im Umkreis auf und verteilen ihn, außerhalb kommt nichts an', () => {
    const f = neu();
    f.baue('wind', 20, 10); f.baue('wind', 20, 11);
    f.schritt(0.1);
    expect([f.strom.angebot, f.ohneNetz.length]).toEqual([0, 2]);
    f.geliefert.barren = 1;
    expect(naechstesZiel(f)).toMatch(/Strommast/);
    f.baue('mast', 20 + MAST_WEITE, 10);
    f.schritt(0.1);
    expect(f.strom.angebot).toBe(0.5);
    expect(f.zustand(f.bei(20, 11)!)).toMatch(/Kein Strommast/);
  });
  it('mit berührenden Kreisen teilen sie, getrennte Netze rechnen für sich', () => {
    const f = neu();
    f.forschung.akku = 1; f.neueWerte();
    for (let i = 0; i < 6; i++) f.baue('wind', 12 + i, 10);
    f.baue('mast', 14, 11);
    const m = f.baue('montage', 33, 11)!, a = f.baue('akku', 12, 12)!;
    m.eingang = { stoff: 6, barren: 4 };
    f.baue('mast', 31, 11);
    laufe(f, 1);
    expect(f.netzVon(m)!.anteil).toBe(0);
    expect(f.tempoVon(m)).toBeCloseTo(0.4);
    expect(a.ladung).toBeGreaterThan(2);
    expect([f.strom.angebot, f.strom.bedarf, f.strom.anteil]).toEqual([3, 1, 0]);
    const mitte = f.baue('mast', 22, 11)!;
    laufe(f, 0.1);
    expect(f.tempoVon(m)).toBe(1);
    expect(f.zustand(mitte)).toMatch(/3 Masten: 3,0 MW erzeugt, 1,0 MW gebraucht/);
    f.reisseAb(mitte);
    laufe(f, 0.1);
    expect(f.tempoVon(m)).toBeCloseTo(0.4);
  });
  it('ein Kraftwerk ohne Mast verbrennt nichts', () => {
    const f = neu(), z = f.baue('zelle', 20, 12)!;
    z.eingang.eis = 3;
    laufe(f, 20);
    expect(z.eingang.eis).toBe(3);
  });
});
