import { AB_TIEFE, MAST_WEITE, METEOR, TAG_SEKUNDEN } from '../src/daten';
import type { PlanetId } from '../src/daten';
import { Fabrik } from '../src/fabrik';
import { entpacke, packe } from '../src/speicher';
import { laufe, mast, reich } from './hilfe';

const tief = (id: PlanetId = 'eis') => { const f = reich(new Fabrik(id)); f.tiefe = 30; return f; };

describe('Umspannwerk', () => {
  it('gibt es ab der zweiten Schicht und reicht doppelt so weit wie ein Mast', () => {
    const f = reich(new Fabrik('eis'));
    expect(f.hindernis('umspannwerk', 20, 10)).toMatch(new RegExp(`${AB_TIEFE.umspannwerk} Rohren`));
    f.tiefe = AB_TIEFE.umspannwerk!;
    f.baue('umspannwerk', 20, 10);
    f.baue('wind', 21 - MAST_WEITE * 2, 10);
    f.schritt(0.1);
    expect(f.strom.angebot).toBe(0.5);
    expect(f.ohneNetz).toEqual([]);
  });
  it('verbindet sich mit Masten, deren Kreis seinen berührt', () => {
    const f = tief(), u = f.baue('umspannwerk', 10, 9)!, nah = f.baue('mast', 32, 9)!, fern = f.baue('mast', 34, 24)!;
    expect(f.netzVon(nah)).toBe(f.netzVon(u));
    expect(f.netzVon(fern)).not.toBe(f.netzVon(u));
  });
});

describe('Taktgeber', () => {
  const aufbau = (strom: boolean) => {
    const f = mast(tief());
    if (strom) for (let i = 0; i < 30; i++) f.setze('wind', 1 + i, 1);
    const m = f.baue('montage', 20, 12)!, t = f.baue('taktgeber', 22, 12)!;
    m.eingang = { stoff: 6, barren: 4 };
    laufe(f, 0.2);
    return { f, m, t };
  };
  it('macht berührende Maschinen 50 % schneller, zwei höchstens doppelt so schnell', () => {
    const { f, m, t } = aufbau(true);
    expect(f.tempoVon(m)).toBeCloseTo(1.5);
    expect(f.zustand(t)).toMatch(/50 % schneller/);
    f.baue('taktgeber', 22, 13); f.baue('taktgeber', 19, 12);
    laufe(f, 0.2);
    expect(f.tempoVon(m)).toBeCloseTo(2);
    expect(f.strom.bedarf).toBeCloseTo(13);
    f.reisseAb(t); f.reisseAb(f.bei(22, 13)!); f.reisseAb(f.bei(19, 12)!);
    laufe(f, 0.1);
    expect(f.tempoVon(m)).toBeCloseTo(1);
  });
  it('wirkt ohne Strom nicht', () => {
    const { f, m } = aufbau(false);
    expect(f.tempoVon(m)).toBeCloseTo(0.4);
  });
});

describe('Meteoriten', () => {
  it('schlagen ein, bringen beim Einsammeln etwas und verschwinden sonst wieder', () => {
    const f = new Fabrik('eis');
    laufe(f, METEOR.alle + 1);
    const m = f.meteor!;
    expect(f.sammle(m.x, m.y)).toBeNull();
    laufe(f, METEOR.flug);
    const vorher = f.lager[m.posten];
    expect(f.sammle(m.x, m.y)).toBe(m);
    expect(f.lager[m.posten]).toBe(vorher + m.menge);
    expect([f.gesammelt, f.meteor]).toEqual([1, null]);
    expect(entpacke(packe(f), 'eis')!.gesammelt).toBe(1);
    laufe(f, METEOR.alle);
    expect(f.meteor).not.toBeNull();
    laufe(f, METEOR.flug + METEOR.liegt);
    expect(f.meteor).toBeNull();
  });
  it('wer darauf baut, sammelt ihn ein', () => {
    const f = reich(new Fabrik('salz'));
    laufe(f, METEOR.alle + METEOR.flug + 1);
    f.baue('laterne', f.meteor!.x, f.meteor!.y);
    expect([f.gesammelt, f.meteor]).toEqual([1, null]);
  });
});

it('jeder Planet hat jeden zweiten Nachmittag sein Unwetter', () => {
  for (const [id, mw] of [['eis', 1], ['lava', 0.5], ['wueste', 0.5], ['salz', 1.5]] as [PlanetId, number][]) {
    const f = mast(reich(new Fabrik(id)));
    f.baue('wind', 20, 10);
    f.zeit = TAG_SEKUNDEN * (1.67 - 0.35);
    f.schritt(0.01);
    expect([id, f.unwetter, f.strom.angebot]).toEqual([id, 1, mw]);
    f.zeit += TAG_SEKUNDEN;
    expect(f.unwetter).toBe(0);
  }
});

it('die Statistik zählt Erzeugtes und Verbrauchtes je Minute', () => {
  const f = mast(reich(new Fabrik('eis')));
  for (let i = 0; i < 4; i++) f.setze('wind', 1 + i, 1);
  const s = f.baue('schmelze', 20, 12)!;
  f.baue('band', 21, 12, 1); f.baue('band', 22, 12, 1);
  for (let i = 0; i < 60; i++) { s.eingang.erz = 4; s.ausgang = []; laufe(f, 1); }
  expect(f.statistik.waren.sort()).toEqual(['barren', 'erz']);
  expect(f.statistik.jeMinute('barren', 'erzeugt')).toBeCloseTo(30, -0.5);
  expect(f.statistik.jeMinute('erz', 'verbraucht')).toBeCloseTo(30, -0.5);
  expect(f.statistik.verlauf.at(-1)!.angebot).toBeCloseTo(2);
});
