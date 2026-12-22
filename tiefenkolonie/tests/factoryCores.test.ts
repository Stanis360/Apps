import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, MINE_TICKS, SMELT_TICKS, START_STOCK, coreCost, type Stock } from '../src/logic/factory';
import { deserialize, serialize } from '../src/logic/factorySave';

const RICH: Stock = { ...START_STOCK, eisenbarren: 100000, kupferbarren: 100000, leuchterz: 100 };
const run = (f: Factory, n: number) => { for (let i = 0; i < n; i++) f.tick(); };

describe('Leuchtkerne', () => {
  it('Kern I kostet 10 Leuchterz, Kern II weitere 25, der Glutkern 15 Glutstein, danach nichts mehr', () => {
    expect([0, 1, 2, 3].map(coreCost)).toEqual([{ item: 'leuchterz', n: 10 }, { item: 'leuchterz', n: 25 }, { item: 'glutstein', n: 15 }, null]);
    const f = new Factory(createBaseMap(), RICH);
    f.place('mine', 22, 9, 0);
    expect(f.addCore(22, 9).ok).toBe(true);
    expect(f.at(22, 9)!.core).toBe(1);
    expect(f.stock.leuchterz).toBe(90);
    expect(f.addCore(23, 10).ok).toBe(true); // jedes Feld der Maschine zählt
    expect(f.stock.leuchterz).toBe(65);
    expect(f.addCore(22, 9)).toEqual({ ok: false, reason: 'zuTeuer' });
    f.stock.glutstein = 20;
    expect(f.addCore(22, 9).ok).toBe(true);
    expect(f.stock.glutstein).toBe(5);
    expect(f.addCore(22, 9)).toEqual({ ok: false, reason: 'maxStufe' });
    f.remove(22, 9);
    expect([f.stock.leuchterz, f.stock.glutstein]).toEqual([100, 20]);
  });

  it('nur Bohrmine, Schmelze, Werkbank und Hochofen; ohne Leuchterz kein Kern', () => {
    const f = new Factory(createBaseMap(), { ...RICH, leuchterz: 9 });
    f.place('schmelze', 4, 4, 0);
    f.place('band', 8, 4, 0);
    f.place('waffenschmiede', 10, 4, 0);
    expect(f.coreStatus(4, 4)).toEqual({ ok: false, reason: 'zuTeuer' });
    expect(f.coreStatus(8, 4)).toEqual({ ok: false, reason: 'keineMaschine' });
    expect(f.coreStatus(10, 4)).toEqual({ ok: false, reason: 'keineMaschine' });
    expect(f.coreStatus(28, 19)).toEqual({ ok: false, reason: 'keineMaschine' }); // Lager
  });

  it('Mine mit Kern I fördert 50 % schneller, mit Kern II doppelt so schnell', () => {
    const count = (cores: number) => {
      const f = new Factory(createBaseMap(), RICH);
      f.place('mine', 22, 9, 0);
      for (let i = 0; i < cores; i++) f.addCore(22, 9);
      run(f, MINE_TICKS * 3);
      return f.at(22, 9)!.outBuf.length;
    };
    expect([count(0), count(1), count(2)]).toEqual([3, 4, 6]);
  });

  it('Schmelze mit Kern II braucht nur die halbe Zeit', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('schmelze', 4, 4, 0);
    f.addCore(4, 4); f.addCore(4, 4);
    f.at(4, 4)!.inBuf.push('eisenerz', 'eisenerz');
    run(f, SMELT_TICKS);
    expect(f.at(4, 4)!.outBuf).toEqual(['eisenbarren', 'eisenbarren']);
  });

  it('Abriss gibt das Leuchterz voll zurück', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('schmelze', 4, 4, 0);
    f.addCore(4, 4); f.addCore(4, 4);
    expect(f.stock.leuchterz).toBe(65);
    f.remove(4, 4);
    expect(f.stock.leuchterz).toBe(100);
  });

  it('Spielstand merkt sich Kerne; ältere Stände laden ohne Kern und mit gleichem Fortschritt', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('mine', 22, 9, 0);
    f.addCore(22, 9);
    run(f, 3);
    const g = deserialize(createBaseMap(), JSON.parse(JSON.stringify(serialize(f))))!;
    expect(g.at(22, 9)!.core).toBe(1);
    expect(g.at(22, 9)!.progress).toBe(f.at(22, 9)!.progress);
    const bad = serialize(f) as unknown as { buildings: { kind: string; core: number }[] };
    bad.buildings.find((b) => b.kind === 'mine')!.core = 4;
    expect(deserialize(createBaseMap(), bad)).toBeNull();
    // alter Stand: Fortschritt in ganzen Takten, ohne Kern
    const h = new Factory(createBaseMap(), RICH);
    h.place('mine', 22, 9, 0);
    const old = serialize(h) as unknown as { v: number; buildings: { kind: string; core?: number; progress: number }[] };
    old.v = 6;
    const m = old.buildings.find((b) => b.kind === 'mine')!;
    delete m.core;
    m.progress = 10; // halb fertig
    const k = deserialize(createBaseMap(), old)!;
    expect(k.at(22, 9)!.core).toBe(0);
    run(k, MINE_TICKS / 2 - 1);
    expect(k.at(22, 9)!.outBuf).toEqual([]);
    run(k, 1);
    expect(k.at(22, 9)!.outBuf).toEqual(['eisenerz']);
  });
});
