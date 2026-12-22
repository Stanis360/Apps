import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, type Dir, type Stock } from '../src/logic/factory';

const RICH: Stock = { eisenbarren: 100000, kupferbarren: 100000, kristallerz: 0, eisenerz: 0, kupfererz: 0, waffenteil: 0, leuchterz: 0, glutstein: 0, magneterz: 0, bauteil: 0, bernstein: 0, titanerz: 0, quarz: 0, titanbarren: 0, glas: 0, schaltkreis: 0, titanstahl: 0, kohle: 0, stahl: 0 };
const fresh = () => new Factory(createBaseMap(), RICH);
const line = (f: Factory, x0: number, x1: number, y: number, dir: Dir = 0) => {
  for (let x = x0; x <= x1; x++) expect(f.place('band', x, y, dir).ok).toBe(true);
};
const run = (f: Factory, n: number) => { for (let i = 0; i < n; i++) f.tick(); };

describe('Förderbänder', () => {
  it('ein Teil wandert alle 4 Takte ein Feld', () => {
    const f = fresh();
    line(f, 10, 14, 5);
    expect(f.putOnBelt(10, 5, 'eisenerz')).toBe(true);
    run(f, 3);
    expect(f.at(10, 5)!.slot?.item).toBe('eisenerz');
    run(f, 1);
    expect(f.at(10, 5)!.slot).toBeNull();
    expect(f.at(11, 5)!.slot).toMatchObject({ item: 'eisenerz', age: 0, from: 0 });
    run(f, 12);
    expect(f.at(14, 5)!.slot?.item).toBe('eisenerz');
  });

  it('putOnBelt nur auf leeres Band', () => {
    const f = fresh();
    line(f, 10, 10, 5);
    expect(f.putOnBelt(10, 5, 'eisenerz')).toBe(true);
    expect(f.putOnBelt(10, 5, 'eisenerz')).toBe(false);
    expect(f.putOnBelt(20, 5, 'eisenerz')).toBe(false);
    expect(f.putOnBelt(31, 19, 'eisenerz')).toBe(false);
  });

  it('Band ins Leere, an den Fels oder auf den Aufzug: Teil bleibt liegen', () => {
    const f = fresh();
    line(f, 10, 11, 5); // zeigt auf leeres Feld (12,5)
    line(f, 61, 62, 5); // zeigt auf Randfels (63,5)
    line(f, 29, 30, 18); // zeigt auf freies Feld über dem Lager
    f.place('band', 30, 20, 0); // zeigt auf den Aufzug (31,20)
    f.putOnBelt(10, 5, 'eisenerz');
    f.putOnBelt(61, 5, 'kupfererz');
    f.putOnBelt(30, 20, 'eisenbarren');
    run(f, 100);
    expect(f.beltItems()).toBe(3);
    expect(f.at(11, 5)!.slot?.item).toBe('eisenerz');
    expect(f.at(62, 5)!.slot?.item).toBe('kupfererz');
    expect(f.at(30, 20)!.slot?.item).toBe('eisenbarren');
  });

  it('eine volle Linie rückt gemeinsam auf und läuft ins Lager', () => {
    const f = fresh();
    line(f, 10, 15, 5);
    f.place('lager', 16, 5, 0);
    for (let x = 11; x <= 15; x++) f.putOnBelt(x, 5, 'eisenerz');
    run(f, 4);
    expect(f.stock.eisenerz).toBe(1);
    expect([11, 12, 13, 14, 15].map((x) => f.at(x, 5)!.slot !== null)).toEqual([false, true, true, true, true]);
    run(f, 36);
    expect(f.stock.eisenerz).toBe(5);
    expect(f.beltItems()).toBe(0);
  });

  it('Zusammenführen: das Teil von hinten kommt zuerst', () => {
    const f = fresh();
    line(f, 9, 11, 10); // hinten (9,10), Ziel (10,10), weiter (11,10)
    f.place('band', 10, 9, 1); // Seite von oben
    f.putOnBelt(9, 10, 'eisenerz');
    f.putOnBelt(10, 9, 'kupfererz');
    run(f, 4);
    expect(f.at(10, 10)!.slot).toMatchObject({ item: 'eisenerz', from: 0 });
    expect(f.at(10, 9)!.slot?.item).toBe('kupfererz');
    run(f, 4);
    expect(f.at(10, 10)!.slot).toMatchObject({ item: 'kupfererz', from: 1 });
  });

  it('Zusammenführen: beide Seiten wechseln sich ab', () => {
    const f = fresh();
    line(f, 10, 14, 10);
    f.place('band', 10, 9, 1); // von oben
    f.place('band', 10, 11, 3); // von unten
    const seq: number[] = [];
    for (let t = 0; t < 80; t++) {
      if (!f.at(10, 9)!.slot) f.putOnBelt(10, 9, 'eisenerz');
      if (!f.at(10, 11)!.slot) f.putOnBelt(10, 11, 'kupfererz');
      f.tick();
      const s = f.at(10, 10)!.slot;
      if (s && s.age === 0) seq.push(s.from!);
      f.at(14, 10)!.slot = null; // Ende leeren
    }
    expect(seq.length).toBeGreaterThanOrEqual(10);
    for (let i = 1; i < seq.length; i++) expect(seq[i]).not.toBe(seq[i - 1]);
  });

  it('Kopf an Kopf: beide bleiben stehen', () => {
    const f = fresh();
    f.place('band', 20, 20, 0);
    f.place('band', 21, 20, 2);
    f.putOnBelt(20, 20, 'eisenerz');
    f.putOnBelt(21, 20, 'kupfererz');
    run(f, 100);
    expect(f.at(20, 20)!.slot?.item).toBe('eisenerz');
    expect(f.at(21, 20)!.slot?.item).toBe('kupfererz');
  });

  it('Band-Kreis: Teile kreisen, nichts geht verloren', () => {
    const f = fresh();
    f.place('band', 5, 5, 0);
    f.place('band', 6, 5, 1);
    f.place('band', 6, 6, 2);
    f.place('band', 5, 6, 3);
    f.putOnBelt(5, 5, 'eisenerz');
    f.putOnBelt(6, 5, 'kupfererz');
    f.putOnBelt(6, 6, 'eisenbarren');
    run(f, 4);
    expect(f.at(5, 6)!.slot?.item).toBe('eisenbarren');
    expect(f.at(5, 5)!.slot).toBeNull();
    run(f, 1000);
    expect(f.beltItems()).toBe(3);
    f.putOnBelt(5, 5, 'kupferbarren') || f.putOnBelt(6, 5, 'kupferbarren') || f.putOnBelt(6, 6, 'kupferbarren') || f.putOnBelt(5, 6, 'kupferbarren');
    run(f, 1000);
    expect(f.beltItems()).toBe(4);
  });
});
