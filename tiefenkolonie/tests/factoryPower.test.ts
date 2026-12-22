import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, KESSEL_TICKS, MINE_TICKS, PROGRESS_SCALE, SMELT_TICKS, START_STOCK, machineSeconds, type Stock } from '../src/logic/factory';
import { deserialize, serialize } from '../src/logic/factorySave';

const RICH: Stock = { ...START_STOCK, eisenbarren: 100000, kupferbarren: 100000, leuchterz: 1000 };
const run = (f: Factory, n: number) => { for (let i = 0; i < n; i++) f.tick(); };
const fresh = () => new Factory(createBaseMap(), RICH);

/** Heizkessel bei (4, 4), darüber und darunter je ein Dampfgenerator; n Schmelzen mit vollem Eingang. */
function plant(gens: number, smelters: number) {
  const f = fresh();
  f.place('kessel', 4, 4, 0);
  if (gens > 0) f.place('generator', 4, 2, 0);
  if (gens > 1) f.place('generator', 4, 6, 0);
  const ovens = Array.from({ length: smelters }, (_, i) => f.at(8 + 3 * (i % 6), 1 + 3 * Math.floor(i / 6)) ?? (f.place('schmelze', 8 + 3 * (i % 6), 1 + 3 * Math.floor(i / 6), 0), f.at(8 + 3 * (i % 6), 1 + 3 * Math.floor(i / 6))!));
  /** Läuft n Takte, füllt nach und zählt die Barren. */
  const make = (n: number, coal = true) => {
    let out = 0, burned = 0;
    const k = f.at(4, 4)!;
    for (let t = 0; t < n; t++) {
      while (coal && k.inBuf.length < 10) k.inBuf.push('kohle');
      for (const o of ovens) while (o.inBuf.length < 10) o.inBuf.push('eisenerz');
      const before = k.inBuf.length;
      f.tick();
      burned += before - k.inBuf.length;
      for (const o of ovens) { out += o.outBuf.length; o.outBuf.length = 0; }
    }
    return { out, burned };
  };
  return { f, make };
}

describe('Strom', () => {
  it('Kosten: Heizkessel 15 + 5, Dampfgenerator 15 + 10', () => {
    const f = new Factory(createBaseMap(), { ...START_STOCK, eisenbarren: 30, kupferbarren: 15 });
    expect(f.place('kessel', 4, 4, 0).ok).toBe(true);
    expect([f.stock.eisenbarren, f.stock.kupferbarren]).toEqual([15, 10]);
    expect(f.place('generator', 4, 6, 0).ok).toBe(true);
    expect([f.stock.eisenbarren, f.stock.kupferbarren]).toEqual([0, 0]);
  });

  it('Kessel nimmt nur Kohle, höchstens 10', () => {
    const f = fresh();
    f.place('kessel', 4, 4, 0);
    f.place('band', 3, 4, 0);
    f.putOnBelt(3, 4, 'eisenerz');
    run(f, 6);
    expect(f.at(3, 4)!.slot?.item).toBe('eisenerz');
    f.at(3, 4)!.slot = null;
    for (let i = 0; i < 12; i++) { f.putOnBelt(3, 4, 'kohle'); run(f, 5); }
    expect(f.at(4, 4)!.inBuf.length).toBe(10);
  });

  it('6 MW je Dampfgenerator mit Dampf; ohne Kohle, ohne Kessel oder nur über Eck keiner', () => {
    const f = fresh();
    f.place('generator', 4, 2, 0);
    f.place('generator', 2, 2, 0); // über Eck
    run(f, 1);
    expect(f.powerCap).toBe(0);
    f.place('kessel', 4, 4, 0);
    run(f, 1);
    expect(f.powerCap).toBe(0);
    f.at(4, 4)!.inBuf.push('kohle');
    run(f, 1);
    expect(f.powerCap).toBe(6);
  });

  it('ein Kessel versorgt höchstens 2 Dampfgeneratoren; ein zweiter Kessel hilft auch über Umwege', () => {
    const f = fresh();
    f.place('kessel', 10, 10, 0);
    for (const [x, y] of [[10, 8], [8, 10], [12, 10]]) f.place('generator', x, y, 0);
    f.at(10, 10)!.inBuf.push('kohle');
    run(f, 1);
    expect(f.powerCap).toBe(12);
    // der zweite Kessel berührt nur den zuerst versorgten Generator oben
    f.place('kessel', 10, 6, 0);
    f.at(10, 6)!.inBuf.push('kohle');
    run(f, 1);
    expect(f.powerCap).toBe(18);
  });

  it('voller Strom: 50 % schneller; halber Strom: 25 %; ohne Strom normal', () => {
    const rate = (gens: number, n: number) => {
      const p = plant(gens, n);
      p.make(100);
      return p.make(SMELT_TICKS * 60).out / n / 60;
    };
    expect(rate(1, 6)).toBeCloseTo(1.5, 1);
    expect(rate(2, 12)).toBeCloseTo(1.5, 1);
    expect(rate(1, 12)).toBeCloseTo(1.25, 1);
    expect(rate(0, 6)).toBeCloseTo(1, 1);
  });

  it('Bonus zählt zum Leuchtkern dazu, Flotte Maschinen wirkt auf alles', () => {
    const { f, make } = plant(1, 1);
    f.addCore(8, 1); f.addCore(8, 1);
    make(SMELT_TICKS);
    expect(make(SMELT_TICKS * 20).out).toBe(50);
    f.machineBoost = 1.25;
    expect(make(SMELT_TICKS * 40).out).toBe(125);
    expect(machineSeconds(20, 2, 1, 0.5)).toBeCloseTo(0.8);
  });

  it('Verbrauch: voll ausgelastet 1 Kohle in 2 s, bei halbem Bedarf die Hälfte, ohne Bedarf nichts', () => {
    const burn = (gens: number, n: number) => { const p = plant(gens, n); p.make(5); return p.make(KESSEL_TICKS * 40).burned; };
    expect(burn(2, 12)).toBe(40);
    expect(burn(2, 6)).toBe(20);
    expect(burn(2, 18)).toBe(40);
    expect(burn(1, 6)).toBe(20);
    expect(burn(2, 0)).toBe(0);
  });

  it('geht die Kohle aus, läuft alles im normalen Tempo weiter', () => {
    const { f, make } = plant(1, 6);
    make(10);
    make(KESSEL_TICKS * 25, false);
    expect(f.at(4, 4)!.inBuf).toEqual([]);
    expect([f.powerCap, f.powerBonus]).toEqual([0, 0]);
    expect(make(SMELT_TICKS * 10, false).out).toBe(60);
  });

  it('eine Kohlemine hält ein ganzes Kraftwerk mit 12 MW am Laufen', () => {
    const f = fresh();
    f.unlocked.add('west');
    expect(f.place('mine', -15, 17, 0).ok).toBe(true);
    expect(f.place('band', -13, 17, 0).ok).toBe(true);
    expect(f.place('kessel', -12, 17, 0).ok).toBe(true);
    expect(f.place('generator', -12, 15, 0).ok).toBe(true);
    expect(f.place('generator', -12, 19, 0).ok).toBe(true);
    const ovens = Array.from({ length: 11 }, (_, i) => { f.place('schmelze', 2 + 3 * i, 1, 0); return f.at(2 + 3 * i, 1)!; });
    let low = 0;
    for (let t = 0; t < 4000; t++) {
      for (const o of ovens) { while (o.inBuf.length < 5) o.inBuf.push('eisenerz'); o.outBuf.length = 0; }
      f.tick();
      if (t > 200 && f.powerCap < 12) low++;
    }
    expect(low).toBe(0);
  });

  it('Bedarf zum Anzeigen hält die Spitze und fällt wieder', () => {
    const { f, make } = plant(1, 6);
    make(3);
    expect(f.powerNeed).toBe(6);
    for (const b of f.all()) if (b.kind === 'schmelze') b.inBuf.length = 0;
    run(f, 45);
    expect(f.powerNeed).toBe(0);
  });

  it('Spielstand mit Kraftwerk; Version 7 lädt mit gleichem Fortschritt', () => {
    const { f, make } = plant(2, 5);
    make(13);
    const g = deserialize(createBaseMap(), JSON.parse(JSON.stringify(serialize(f))))!;
    expect(g.at(4, 4)!.inBuf.length).toBe(f.at(4, 4)!.inBuf.length);
    expect(g.at(4, 4)!.progress).toBe(f.at(4, 4)!.progress);
    expect(g.at(4, 6)!.kind).toBe('generator');
    const h = fresh();
    h.place('mine', 22, 9, 0);
    const old = serialize(h) as unknown as { v: number; buildings: { kind: string; progress: number }[] };
    old.v = 7;
    old.buildings.find((b) => b.kind === 'mine')!.progress = MINE_TICKS; // halbe Takte: halb fertig
    expect(deserialize(createBaseMap(), old)!.at(22, 9)!.progress).toBe((MINE_TICKS / 2) * PROGRESS_SCALE);
  });
});
