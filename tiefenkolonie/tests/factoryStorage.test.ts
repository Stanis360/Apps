import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, START_STOCK, storageCap, storageUpgradeCost, MAX_STORAGE_TIER } from '../src/logic/factory';
import { deserialize, serialize } from '../src/logic/factorySave';

const run = (f: Factory, n: number) => { for (let i = 0; i < n; i++) f.tick(); };

describe('Lager-Grenze und Lager-Stufen', () => {
  it('Tabelle: Platz verdoppelt sich, Kristallerz-Preis auch', () => {
    expect([1, 2, 3, 4, 5].map(storageCap)).toEqual([100, 200, 400, 800, 1600]);
    expect([1, 2, 3, 4].map(storageUpgradeCost)).toEqual([20, 40, 80, 160]);
    expect(storageUpgradeCost(5)).toBeNull();
    expect(MAX_STORAGE_TIER).toBe(5);
  });
  it('volle Sorte: Lager nimmt sie nicht mehr an, Band staut; andere Sorten laufen weiter', () => {
    const f = new Factory(createBaseMap(), { ...START_STOCK, kupferbarren: 100, eisenbarren: 99 });
    const { x, y } = f.map.startLager; // Lager 28,19 (2 × 2)
    f.place('band', x - 1, y, 0);
    f.putOnBelt(x - 1, y, 'kupferbarren');
    run(f, 10);
    expect(f.stock.kupferbarren).toBe(100);
    expect(f.at(x - 1, y)!.slot?.item).toBe('kupferbarren');
    f.place('band', x - 1, y + 1, 0);
    f.putOnBelt(x - 1, y + 1, 'eisenbarren');
    run(f, 10);
    expect(f.stock.eisenbarren).toBe(99 - 2 + 1); // zwei Bänder kosten 2, dann +1 vom Band
    expect(f.isFull('kupferbarren')).toBe(true);
    expect(f.isFull('eisenbarren')).toBe(false);
  });
  it('Kristallerz und Leuchterz sind nie voll', () => {
    const f = new Factory(createBaseMap(), { ...START_STOCK, kristallerz: 5000, leuchterz: 5000 });
    expect(f.isFull('kristallerz')).toBe(false);
    expect(f.isFull('leuchterz')).toBe(false);
  });
  it('verbessern kostet Kristallerz, hebt die Grenze; Höchststufe und zu wenig Erz werden abgelehnt', () => {
    const f = new Factory(createBaseMap(), { ...START_STOCK, kristallerz: 70 });
    let changed = 0;
    f.onChange = () => changed++;
    expect(f.storageStatus()).toEqual({ ok: true });
    expect(f.upgradeStorage()).toEqual({ ok: true });
    expect([f.storageTier, f.capacity(), f.stock.kristallerz, changed]).toEqual([2, 200, 50, 1]);
    expect(f.upgradeStorage()).toEqual({ ok: true });
    expect(f.upgradeStorage()).toEqual({ ok: false, reason: 'zuTeuer' });
    expect(f.storageTier).toBe(3);
    f.storageTier = 5;
    expect(f.upgradeStorage()).toEqual({ ok: false, reason: 'maxStufe' });
  });
  it('über der Grenze geht nichts verloren (Abriss-Rückgabe, alter Spielstand)', () => {
    const f = new Factory(createBaseMap(), { ...START_STOCK, eisenbarren: 100 });
    f.place('schmelze', 10, 10, 0);
    f.remove(10, 10);
    expect(f.stock.eisenbarren).toBe(100);
    const g = deserialize(createBaseMap(), { ...serialize(f), stock: { ...f.stock, eisenbarren: 450 } })!;
    expect(g.stock.eisenbarren).toBe(450);
  });
  it('Spielstand merkt sich die Stufe; ungültige Stufe wird abgelehnt; v4 lädt mit Stufe 1', () => {
    const f = new Factory(createBaseMap(), { ...START_STOCK, kristallerz: 20 });
    f.upgradeStorage();
    const save = JSON.parse(JSON.stringify(serialize(f)));
    expect(save.v).toBe(13);
    expect(deserialize(createBaseMap(), save)!.storageTier).toBe(2);
    expect(deserialize(createBaseMap(), { ...save, storageTier: 6 })).toBeNull();
    expect(deserialize(createBaseMap(), { ...save, storageTier: 0 })).toBeNull();
    const v4 = { ...save, v: 4 };
    delete v4.storageTier;
    expect(deserialize(createBaseMap(), v4)!.storageTier).toBe(1);
  });
});
