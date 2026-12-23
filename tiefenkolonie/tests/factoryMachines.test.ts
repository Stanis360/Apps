import { describe, it, expect } from 'vitest';
import { createBaseMap, tileIndex } from '../src/logic/baseMap';
import { Factory, mineOre, type Dir, type Stock } from '../src/logic/factory';

const RICH: Stock = { eisenbarren: 100000, kupferbarren: 100000, kristallerz: 0, eisenerz: 0, kupfererz: 0, waffenteil: 0, leuchterz: 0, glutstein: 0, magneterz: 0, bauteil: 0, bernstein: 0, titanerz: 0, quarz: 0, titanbarren: 0, glas: 0, schaltkreis: 0, titanstahl: 0, kohle: 0, stahl: 0 };
const run = (f: Factory, n: number) => { for (let i = 0; i < n; i++) f.tick(); };
const line = (f: Factory, x0: number, x1: number, y: number, dir: Dir = 0) => {
  for (let x = x0; x <= x1; x++) expect(f.place('band', x, y, dir).ok).toBe(true);
};

describe('Maschinen', () => {
  it('Bohrmine ohne Ausgabeband füllt ihren Speicher bis 10', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('mine', 22, 9, 0);
    const m = f.at(22, 9)!;
    run(f, 20);
    expect(m.outBuf).toEqual(['eisenerz']);
    run(f, 300);
    expect(m.outBuf.length).toBe(10);
    expect(m.outBuf.every((i) => i === 'eisenerz')).toBe(true);
  });

  it('Bohrmine auf Kupfer liefert Kupfererz, Gleichstand zählt als Eisen', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('mine', 38, 9, 0);
    expect(mineOre(f, f.at(38, 9)!)).toBe('kupfer');
    run(f, 20);
    expect(f.at(38, 9)!.outBuf).toEqual(['kupfererz']);
    const g = new Factory(createBaseMap(), RICH);
    g.place('mine', 37, 9, 0); // steht zur Hälfte auf Kupfer (x 38), Rest ohne Erz
    expect(mineOre(g, g.at(37, 9)!)).toBe('kupfer');
    const map = createBaseMap();
    map.ore[tileIndex(map, 10, 9)] = 'eisen';
    map.ore[tileIndex(map, 11, 9)] = 'kupfer';
    const h = new Factory(map, RICH);
    h.place('mine', 10, 9, 0);
    expect(mineOre(h, h.at(10, 9)!)).toBe('eisen');
  });

  it('ganze Kette: Mine → Band → Schmelze → Band → Lager', () => {
    const f = new Factory(createBaseMap());
    f.place('mine', 22, 9, 0);
    line(f, 24, 28, 9);
    f.place('schmelze', 29, 9, 0);
    line(f, 31, 32, 9);
    f.place('lager', 33, 9, 0);
    expect(f.stock.eisenbarren).toBe(25);
    run(f, 600);
    const after600 = f.stock.eisenbarren;
    expect(after600).toBeGreaterThan(25);
    run(f, 600);
    expect(f.stock.eisenbarren).toBeGreaterThan(after600);
    expect(f.stock.eisenerz).toBe(0);
  });

  it('Schmelze macht aus Kupfererz Kupferbarren', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('band', 9, 10, 0);
    f.place('schmelze', 10, 10, 0);
    f.putOnBelt(9, 10, 'kupfererz');
    run(f, 4);
    const s = f.at(10, 10)!;
    expect(s.inBuf).toEqual(['kupfererz']);
    run(f, 20);
    expect(s.outBuf).toEqual(['kupferbarren']);
  });

  it('Schmelze arbeitet in Ankunftsreihenfolge und hält bei vollem Ausgang an', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('schmelze', 10, 10, 0);
    const s = f.at(10, 10)!;
    s.inBuf.push('kupfererz', 'eisenerz');
    run(f, 20);
    expect(s.outBuf).toEqual(['kupferbarren']);
    run(f, 20);
    expect(s.outBuf).toEqual(['kupferbarren', 'eisenbarren']);
    s.outBuf = new Array(10).fill('eisenbarren');
    s.inBuf = ['eisenerz'];
    run(f, 100);
    expect(s.inBuf).toEqual(['eisenerz']);
    expect(s.outBuf.length).toBe(10);
  });

  it('Schmelze nimmt höchstens 10 Erz einer Sorte an', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('band', 9, 10, 0);
    f.place('schmelze', 10, 10, 0);
    const s = f.at(10, 10)!;
    s.inBuf = new Array(10).fill('eisenerz');
    s.outBuf = new Array(10).fill('eisenbarren');
    f.putOnBelt(9, 10, 'eisenerz');
    run(f, 10);
    expect(f.at(9, 10)!.slot?.item).toBe('eisenerz');
    f.at(9, 10)!.slot = null;
    f.putOnBelt(9, 10, 'kupfererz');
    run(f, 4);
    expect(f.at(9, 10)!.slot).toBeNull();
    expect(s.inBuf.filter((i) => i === 'kupfererz').length).toBe(1);
  });

  it('was die Schmelze nicht braucht, bleibt auf dem Band', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('band', 9, 10, 0);
    f.place('schmelze', 10, 10, 0);
    f.putOnBelt(9, 10, 'eisenbarren');
    run(f, 50);
    expect(f.at(9, 10)!.slot?.item).toBe('eisenbarren');
    expect(f.at(10, 10)!.inBuf).toEqual([]);
  });

  it('Mine und Aufzug nehmen nichts an', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('mine', 22, 9, 0);
    f.place('band', 21, 9, 0);
    f.putOnBelt(21, 9, 'eisenerz');
    run(f, 10);
    expect(f.at(21, 9)!.slot?.item).toBe('eisenerz');
  });

  it('zwei Ausgabebänder bekommen reihum', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('mine', 22, 9, 0);
    f.place('band', 24, 9, 0); // rechts, zeigt weg
    f.place('band', 22, 11, 1); // unten, zeigt weg
    run(f, 40);
    expect(f.at(24, 9)!.slot?.item).toBe('eisenerz');
    expect(f.at(22, 11)!.slot?.item).toBe('eisenerz');
  });

  it('ein Band, das zur Maschine hin zeigt, bekommt keine Ausgabe', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('mine', 22, 9, 0);
    f.place('band', 24, 9, 2); // zeigt in die Mine
    f.place('band', 24, 10, 1); // zeigt seitlich vorbei
    run(f, 100);
    expect(f.at(24, 9)!.slot).toBeNull();
    expect(f.at(24, 10)!.slot).toBeNull();
  });

  it('Schmelze mit Inhalt abreißen: Inhalt landet im Lager', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('schmelze', 10, 10, 0);
    const s = f.at(10, 10)!;
    s.inBuf.push('eisenerz', 'kupfererz');
    s.outBuf.push('eisenbarren');
    const before = { ...f.stock };
    f.remove(11, 11);
    expect(f.stock.eisenerz).toBe(before.eisenerz + 1);
    expect(f.stock.kupfererz).toBe(before.kupfererz + 1);
    expect(f.stock.eisenbarren).toBe(before.eisenbarren + 1 + 10);
  });

  it('1.000 Bänder und 100 Schmelzen: 600 Takte unter 500 ms', () => {
    const f = new Factory(createBaseMap(), RICH, false);
    // 100 Schmelzen in 4 Reihen (y 30–37), 1.000 Bänder in 20 Reihen à 50 (y 1–20)
    for (let i = 0; i < 100; i++) expect(f.place('schmelze', 2 + (i % 25) * 2, 30 + Math.floor(i / 25) * 2, 0).ok).toBe(true);
    for (let y = 1; y <= 20; y++) for (let x = 2; x < 52; x++) expect(f.place('band', x, y, 0).ok).toBe(true);
    for (const b of f.all()) if (b.kind === 'band' && (b.x + b.y) % 2 === 0) b.slot = { item: 'eisenerz', age: 0, from: 0 };
    for (const b of f.all()) if (b.kind === 'schmelze') b.inBuf.push('eisenerz', 'eisenerz');
    expect(f.all().filter((b) => b.kind === 'band').length).toBeGreaterThanOrEqual(1000);
    const t0 = performance.now();
    run(f, 600);
    expect(performance.now() - t0).toBeLessThan(500);
  });
});
