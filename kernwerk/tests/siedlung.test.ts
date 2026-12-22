import { describe, expect, it } from 'vitest';
import { AUFTRAG_ALLE, AUFTRAG_FRIST, AUFTRAEGE_MAX, neuerAuftrag } from '../src/auftraege';
import { BEWOHNER, PLANET_IDS } from '../src/daten';
import { Fabrik } from '../src/fabrik';
import { entpacke, packe } from '../src/speicher';
import { laufe, mast, reich } from './hilfe';

const siedlung = (strom = true) => {
  const f = mast(reich(new Fabrik('eis')));
  f.schaechte[0] = 10;
  if (strom) for (let i = 0; i < 20; i++) f.setze('wind', 1 + i, 1);
  return f;
};

describe('Wohnkuppel', () => {
  it('füllt sich mit Siedlern, verbraucht Vorräte und macht alle Maschinen schneller', () => {
    const f = siedlung(), k = f.baue('kuppel', 20, 12)!, m = f.baue('mine', 30, 12) ?? f.setze('mine', 30, 12), vorher = f.lager.stoff;
    laufe(f, 80, 0.1);
    expect(k.menge).toBe(BEWOHNER);
    expect(vorher - f.lager.stoff).toBeGreaterThanOrEqual(10);
    expect(vorher - f.lager.stoff).toBeLessThanOrEqual(11);
    expect(f.tempoVon(m)).toBeCloseTo(1.03);
    expect(f.zustand(k)).toMatch(/12 von 12/);
  });
  it('leert sich ohne Vorräte oder ohne Strom', () => {
    const f = siedlung(), k = f.baue('kuppel', 20, 12)!;
    laufe(f, 70, 0.1);
    f.lager.stoff = 0;
    laufe(f, 40, 0.1);
    expect(k.menge).toBeLessThan(BEWOHNER);
    expect(f.zustand(k)).toMatch(/ziehen aus/);
    const g = siedlung(false), l = g.baue('kuppel', 20, 12)!;
    laufe(g, 30, 0.1);
    expect(l.menge).toBe(0);
  });
  it('beschleunigt höchstens um die Hälfte', () => { const f = siedlung(); f.siedler = 9999; expect(f.fleiss).toBe(1.5); });
});

describe('Aufträge', () => {
  it('kommen erst nach den ersten Lieferungen, höchstens drei, und verfallen', () => {
    const f = siedlung();
    laufe(f, AUFTRAG_ALLE + 1, 0.5);
    expect(f.auftraege).toEqual([]);
    f.geliefert.barren = 60;
    laufe(f, AUFTRAG_ALLE * 5, 0.5);
    expect(f.auftraege.length).toBe(AUFTRAEGE_MAX);
    const erster = f.auftraege[0].nr;
    laufe(f, AUFTRAG_FRIST, 0.5);
    expect(f.auftraege.every((a) => a.nr > erster)).toBe(true);
  });
  it('tauschen Ware gegen Lohn, aber nur wenn genug im Lager liegt', () => {
    const f = siedlung(), a = neuerAuftrag(f, 1);
    f.auftraege.push(a);
    f.lager[a.was] = a.menge - 1;
    expect(f.liefereAus(a)).toBe(false);
    f.lager[a.was] = a.menge;
    const [p, n] = Object.entries(a.lohn)[0] as [keyof typeof f.lager, number], vorher = f.lager[p];
    expect(f.liefereAus(a)).toBe(true);
    expect(f.lager[a.was]).toBe(0);
    expect(f.lager[p]).toBe(vorher + n);
    expect(f.erledigt).toBe(1);
    expect(f.liefereAus(a)).toBe(false);
  });
  it('sind auf jedem Planeten gültig und zahlen nie mit der bestellten Ware', () => {
    for (const id of PLANET_IDS) for (let nr = 1; nr < 60; nr++) {
      const f = new Fabrik(id), a = neuerAuftrag(f, nr);
      expect(a.menge).toBeGreaterThan(0);
      expect(Object.keys(a.lohn)).not.toContain(a.was);
      for (const n of Object.values(a.lohn)) expect(Number.isInteger(n) && n > 0).toBe(true);
    }
  });
  it('bleiben beim Speichern samt Siedlern erhalten, Unsinn fliegt raus', () => {
    const f = new Fabrik('eis');
    f.auftraege.push(neuerAuftrag(f, 3)); f.erledigt = 4; f.setze('kuppel', 20, 12).menge = 7.5;
    const g = entpacke(packe(f), 'eis')!;
    expect(g.auftraege).toEqual(f.auftraege);
    expect(g.erledigt).toBe(4);
    expect(g.gebaeude.find((k) => k.typ === 'kuppel')!.menge).toBe(7.5);
    const text = packe(f).replace(/"was":"\w+"/, '"was":"quatsch"');
    expect(entpacke(text, 'eis')!.auftraege).toEqual([]);
  });
});
