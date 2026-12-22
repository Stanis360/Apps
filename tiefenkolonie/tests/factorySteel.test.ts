import { describe, it, expect } from 'vitest';
import { createBaseMap, oreAt, zoneAt } from '../src/logic/baseMap';
import { Factory, BUFFER_MAX, HOCHOFEN_TICKS, START_STOCK, forgeCost, mineOre, storageSteelCost, type Stock } from '../src/logic/factory';
import { deserialize, serialize } from '../src/logic/factorySave';

const RICH: Stock = { ...START_STOCK, eisenbarren: 100000, kupferbarren: 100000, kristallerz: 100000 };
const run = (f: Factory, n: number) => { for (let i = 0; i < n; i++) f.tick(); };
/** Hochofen bei (4, 4) in der freien Mitte. */
const furnace = (f = new Factory(createBaseMap(), RICH)) => {
  expect(f.place('hochofen', 4, 4, 0).ok).toBe(true);
  return { f, b: f.at(4, 4)! };
};

describe('Kohle und Stahl', () => {
  it('Kohlefeld 6 × 6 liegt im Gebiet West; dort fördert die Mine Kohle', () => {
    const map = createBaseMap();
    let n = 0;
    for (let y = map.y0; y < map.y0 + map.h; y++) {
      for (let x = map.x0; x < map.x0 + map.w; x++) {
        if (oreAt(map, x, y) === 'kohle') { n++; expect(zoneAt(map, x, y)?.id).toBe('west'); }
      }
    }
    expect(n).toBe(36);
    const f = new Factory(map, RICH);
    f.unlocked.add('west');
    expect(f.place('mine', -15, 17, 0).ok).toBe(true);
    expect(mineOre(f, f.at(-15, 17)!)).toBe('kohle');
    run(f, 20);
    expect(f.at(-15, 17)!.outBuf).toEqual(['kohle']);
  });

  it('Hochofen kostet 30 Eisenbarren und 10 Kupferbarren', () => {
    const f = new Factory(createBaseMap(), { ...START_STOCK, eisenbarren: 30, kupferbarren: 10 });
    expect(f.place('hochofen', 4, 4, 0).ok).toBe(true);
    expect([f.stock.eisenbarren, f.stock.kupferbarren]).toEqual([0, 0]);
  });

  it('1 Eisenbarren + 1 Kohle → 1 Stahl in 4 s; mit nur einer Zutat passiert nichts', () => {
    const { f, b } = furnace();
    b.inBuf.push('eisenbarren');
    run(f, HOCHOFEN_TICKS * 2);
    expect(b.outBuf).toEqual([]);
    b.inBuf.push('kohle');
    run(f, HOCHOFEN_TICKS - 1);
    expect(b.outBuf).toEqual([]);
    run(f, 1);
    expect(b.outBuf).toEqual(['stahl']);
    expect(b.inBuf).toEqual([]);
    expect(HOCHOFEN_TICKS).toBe(40);
  });

  it('nimmt vom Band nur Eisenbarren und Kohle an, je höchstens 10', () => {
    const { f } = furnace();
    // Band bei (3, 4) zeigt nach rechts in den Ofen
    f.place('band', 3, 4, 0);
    const feed = (item: 'eisenbarren' | 'kohle' | 'kupferbarren') => { f.putOnBelt(3, 4, item); run(f, 5); };
    feed('kupferbarren');
    expect(f.at(3, 4)!.slot?.item).toBe('kupferbarren'); // bleibt liegen
    f.at(3, 4)!.slot = null;
    for (let i = 0; i < BUFFER_MAX + 2; i++) feed('kohle');
    expect(f.at(4, 4)!.inBuf.filter((i) => i === 'kohle').length).toBe(BUFFER_MAX);
    expect(f.at(3, 4)!.slot?.item).toBe('kohle');
  });

  it('Stahl für Waffe und Rüstung ab Stufe 4: 15, dann 30; darunter keiner', () => {
    expect([1, 2, 3, 4].map((t) => forgeCost('waffe', t)!.steel)).toEqual([0, 0, 15, 30]);
    expect(forgeCost('ruestung', 3)!.steel).toBe(15);
  });

  it('Schmiede auf Stufe 4 wartet auf Stahl und zieht ihn dann ab', () => {
    const f = new Factory(createBaseMap(), RICH);
    f.place('ruestungsschmiede', 4, 4, 0);
    f.tiers.ruestung = 3;
    f.pots.ruestung = forgeCost('ruestung', 3)!.parts;
    expect(f.buyTier('ruestung')).toEqual({ ok: false, reason: 'zuTeuer' });
    f.stock.stahl = 20;
    expect(f.buyTier('ruestung').ok).toBe(true);
    expect(f.tiers.ruestung).toBe(4);
    expect(f.stock.stahl).toBe(5);
  });

  it('Lager Stufe 4 und 5 kosten zusätzlich 20 und 40 Stahl', () => {
    expect([1, 2, 3, 4, 5].map(storageSteelCost)).toEqual([0, 0, 20, 40, 0]);
    const f = new Factory(createBaseMap(), RICH);
    f.storageTier = 3;
    expect(f.upgradeStorage()).toEqual({ ok: false, reason: 'zuTeuer' });
    f.stock.stahl = 25;
    const crystal = f.stock.kristallerz;
    expect(f.upgradeStorage().ok).toBe(true);
    expect([f.storageTier, f.stock.stahl, crystal - f.stock.kristallerz]).toEqual([4, 5, 80]);
  });

  it('Kohle und Stahl zählen zur Lager-Grenze', () => {
    const f = new Factory(createBaseMap(), { ...RICH, kohle: 100, stahl: 99 });
    expect(f.isFull('kohle')).toBe(true);
    expect(f.isFull('stahl')).toBe(false);
  });

  it('Spielstand mit Hochofen, Kohle und Stahl; alter Stand ohne Kohle lädt mit 0', () => {
    const { f, b } = furnace();
    f.stock.kohle = 7;
    f.stock.stahl = 3;
    b.inBuf.push('kohle', 'eisenbarren');
    b.outBuf.push('stahl');
    const g = deserialize(createBaseMap(), JSON.parse(JSON.stringify(serialize(f))))!;
    expect(g.at(4, 4)!.kind).toBe('hochofen');
    expect(g.at(4, 4)!.inBuf).toEqual(['kohle', 'eisenbarren']);
    expect([g.stock.kohle, g.stock.stahl]).toEqual([7, 3]);
    const old = serialize(new Factory(createBaseMap())) as unknown as Record<string, unknown>;
    old.v = 5;
    const stock = { ...(old.stock as Record<string, number>) };
    delete stock.kohle;
    delete stock.stahl;
    old.stock = stock;
    const h = deserialize(createBaseMap(), old)!;
    expect([h.stock.kohle, h.stock.stahl]).toEqual([0, 0]);
  });
});
