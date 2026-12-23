import { AUFTRAEGE_OFFEN, auftrag, fuelleAuftraege, lehneAb, liefere } from '../src/auftraege';
import { TEILE } from '../src/daten';
import type { TeilId } from '../src/daten';
import { Fabrik } from '../src/fabrik';
import { feld } from '../src/karte';
import { entpacke, packe } from '../src/speicher';

describe('Aufträge der Raumstation', () => {
  it('kommen erst nach der ersten größeren Lieferung', () => {
    const f = new Fabrik('eis');
    fuelleAuftraege(f);
    expect(f.auftraege).toEqual([]);
    f.geliefert.barren = 100;
    fuelleAuftraege(f);
    expect(f.auftraege.length).toBe(AUFTRAEGE_OFFEN);
  });
  it('verlangen nur, was sich beim Stand des Schachts herstellen lässt', () => {
    for (const id of ['eis', 'lava', 'wueste', 'salz'] as const) for (let nr = 0; nr < 60; nr++) {
      const a = auftrag(id, 1, nr, 0);
      expect(a.menge).toBeGreaterThan(0);
      expect(Object.keys(a.lohn).length).toBeGreaterThan(0);
      expect(a.lohn[a.ware]).toBeUndefined();
      if (a.ware in TEILE) expect(TEILE[a.ware as TeilId].tiefe).toBe(0);
    }
  });
  it('tauschen Ware gegen Lohn und rücken nach', () => {
    const f = new Fabrik('eis');
    f.geliefert.barren = 100;
    fuelleAuftraege(f);
    const a = f.auftraege[0], [lohn, menge] = Object.entries(a.lohn)[0];
    f.lager[a.ware] = a.menge - 1;
    expect(liefere(f, a.nr)).toBeNull();
    f.lager[a.ware] = a.menge;
    const vorher = f.lager[lohn as TeilId];
    expect(liefere(f, a.nr)).toBe(a);
    expect(f.lager[a.ware]).toBe(0);
    expect(f.lager[lohn as TeilId]).toBe(vorher + menge!);
    expect(f.erledigt).toBe(1);
    expect(f.auftraege.length).toBe(AUFTRAEGE_OFFEN);
    const weg = f.auftraege[1].nr;
    lehneAb(f, weg);
    expect(f.auftraege.some((q) => q.nr === weg)).toBe(false);
    expect(f.auftraege.length).toBe(AUFTRAEGE_OFFEN);
  });
});

describe('Bodenbeläge', () => {
  it('kosten einen Barren, geben ihn zurück und stören niemanden', () => {
    const f = new Fabrik('eis');
    const n = f.lager.barren;
    expect(f.belege(20, 10, 'stahl')).toBeNull();
    expect(f.belege(20, 10, 'warnung')).toBeNull();
    expect(f.lager.barren).toBe(n - 1);
    expect(f.kannBauen('band', 20, 10)).toBe(true);
    expect(f.raeumeBelag(20, 10)).toBe(true);
    expect(f.raeumeBelag(20, 10)).toBe(false);
    expect(f.lager.barren).toBe(n);
    f.lager.barren = 0;
    expect(f.belege(20, 10, 'stahl')).toContain('fehlt');
  });
  it('halten nicht auf dem gesperrten Gelände', () => {
    const f = new Fabrik('eis');
    const [x, y] = Array.from({ length: 44 * 28 }, (_, k) => [k % 44, Math.floor(k / 44)]).find(([a, b]) => f.gesperrt(a, b))!;
    expect(f.belege(x, y, 'stahl')).not.toBeNull();
    expect(f.belege(-1, 3, 'stahl')).not.toBeNull();
  });
});

it('Beläge und Aufträge überstehen das Speichern, alte Stände laden ohne sie', () => {
  const f = new Fabrik('lava');
  f.geliefert.barren = 200;
  fuelleAuftraege(f);
  f.erledigt = 4;
  f.belege(20, 10, 'beton');
  const g = entpacke(packe(f), 'lava')!;
  expect(g.belag.get(feld(20, 10))).toBe('beton');
  expect(g.auftraege).toEqual(f.auftraege);
  expect([g.auftragNr, g.erledigt]).toEqual([f.auftragNr, 4]);
  const alt = JSON.parse(packe(f));
  for (const k of ['belag', 'auftraege', 'auftragNr', 'erledigt']) delete alt[k];
  const h = entpacke(JSON.stringify(alt), 'lava')!;
  expect([h.belag.size, h.auftraege.length, h.auftragNr, h.erledigt]).toEqual([0, 0, 0, 0]);
  const kaputt = { ...JSON.parse(packe(f)), belag: [[1, 'gold'], [99999, 'stahl'], 'x'], auftraege: [{ nr: 1, ware: 'kaese', menge: 3, lohn: {} }, null] };
  const k = entpacke(JSON.stringify(kaputt), 'lava')!;
  expect([k.belag.size, k.auftraege.length]).toEqual([0, 0]);
});
