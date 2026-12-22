import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { FactoryHost } from '../src/logic/factoryHost';
import { SAVE_KEY, serialize } from '../src/logic/factorySave';
import { Factory } from '../src/logic/factory';

class MemStorage {
  data = new Map<string, string>();
  getItem(k: string) { return this.data.get(k) ?? null; }
  setItem(k: string, v: string) { this.data.set(k, v); }
  removeItem(k: string) { this.data.delete(k); }
}
const mem = () => new MemStorage() as unknown as Storage & MemStorage;

describe('FactoryHost', () => {
  it('rechnet 10 Takte pro Sekunde', () => {
    const h = new FactoryHost(createBaseMap(), null);
    expect(h.update(1000)).toBe(10);
    expect(h.factory.tickCount).toBe(10);
    let n = 0;
    for (let i = 0; i < 60; i++) n += h.update(1000 / 60);
    expect(n).toBeGreaterThanOrEqual(9);
    expect(n).toBeLessThanOrEqual(11);
  });
  it('holt lange Pausen nicht nach (höchstens 10 Takte pro Bild)', () => {
    const h = new FactoryHost(createBaseMap(), null);
    expect(h.update(5000)).toBe(10);
    expect(h.update(16)).toBeLessThanOrEqual(1);
  });
  it('frac liegt zwischen 0 und 1', () => {
    const h = new FactoryHost(createBaseMap(), null);
    h.update(150);
    expect(h.frac).toBeCloseTo(0.5);
  });
  it('speichert nach 10 Sekunden Spielzeit', () => {
    const s = mem();
    const h = new FactoryHost(createBaseMap(), s);
    for (let i = 0; i < 9; i++) h.update(1000);
    expect(s.data.has(SAVE_KEY)).toBe(false);
    h.update(1000);
    expect(s.data.has(SAVE_KEY)).toBe(true);
  });
  it('lädt einen vorhandenen Spielstand', () => {
    const s = mem();
    const f = new Factory(createBaseMap());
    f.place('band', 5, 5, 0);
    f.tiers.waffe = 3;
    s.setItem(SAVE_KEY, JSON.stringify(serialize(f)));
    const h = new FactoryHost(createBaseMap(), s);
    expect(h.factory.at(5, 5)?.kind).toBe('band');
    expect(h.factory.tiers.waffe).toBe(3);
  });
  it('reset baut eine frische Fabrik und meldet es', () => {
    const s = mem();
    const h = new FactoryHost(createBaseMap(), s);
    h.factory.place('band', 5, 5, 0);
    let called = 0;
    h.onReset = () => called++;
    h.reset();
    expect(h.factory.at(5, 5)).toBeUndefined();
    expect(h.factory.stock.eisenbarren).toBe(60);
    expect(called).toBe(1);
    expect(JSON.parse(s.data.get(SAVE_KEY)!).buildings.length).toBe(2);
  });
  it('schreibt die Beute eines Einsatzes genau einmal gut und speichert', () => {
    const s = mem();
    const h = new FactoryHost(createBaseMap(), s);
    expect(h.creditRun(7, 30)).toBe(true);
    expect(h.creditRun(7, 30)).toBe(false);
    expect(h.factory.stock.kristallerz).toBe(30);
    expect(JSON.parse(s.data.get(SAVE_KEY)!).stock.kristallerz).toBe(30);
    expect(h.creditRun(8, 5)).toBe(true);
    expect(h.factory.stock.kristallerz).toBe(35);
  });
  it('neue Einsatz-Nummern sind eindeutig', () => {
    const h = new FactoryHost(createBaseMap(), null);
    expect(h.nextRunId()).not.toBe(h.nextRunId());
  });
  it('Klassen-Erfahrung wird einmal gutgeschrieben, gespeichert und beim Zurücksetzen geleert', () => {
    const st = mem();
    const h = new FactoryHost(createBaseMap(), st);
    const id = h.nextRunId();
    expect(h.creditRun(id, 3, { classId: 'tank', xp: 7 })).toBe(true);
    expect(h.creditRun(id, 3, { classId: 'tank', xp: 7 })).toBe(false);
    expect(h.progress.xp.tank).toBe(7);
    const h2 = new FactoryHost(createBaseMap(), st);
    expect(h2.progress.xp.tank).toBe(7);
    h2.reset();
    expect(h2.progress.xp.tank).toBe(0);
    expect(new FactoryHost(createBaseMap(), st).progress.xp.tank).toBe(0);
  });
  it('Leuchterz und Bosssieg werden einmal gutgeschrieben und beim Zurücksetzen geleert', () => {
    const st = mem();
    const h = new FactoryHost(createBaseMap(), st);
    const id = h.nextRunId();
    expect(h.creditRun(id, 3, undefined, { glow: 4, bossBeaten: 1 })).toBe(true);
    expect(h.creditRun(id, 3, undefined, { glow: 4, bossBeaten: 1 })).toBe(false);
    expect(h.factory.stock.leuchterz).toBe(4);
    expect(h.progress.bossesBeaten).toEqual([1]);
    h.creditRun(h.nextRunId(), 0, undefined, { bossBeaten: 1 });
    expect(h.progress.bossesBeaten).toEqual([1]);
    const h2 = new FactoryHost(createBaseMap(), st);
    expect(h2.factory.stock.leuchterz).toBe(4);
    expect(h2.progress.bossesBeaten).toEqual([1]);
    h2.reset();
    expect(h2.factory.stock.leuchterz).toBe(0);
    expect(h2.progress.bossesBeaten).toEqual([]);
  });
});
