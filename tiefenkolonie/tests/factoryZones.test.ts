import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, START_STOCK } from '../src/logic/factory';
import { deserialize, serialize } from '../src/logic/factorySave';

const fresh = (kristallerz = 0, leuchterz = 0) => new Factory(createBaseMap(), { ...START_STOCK, eisenbarren: 1000, kristallerz, leuchterz });

describe('Gebiete freikaufen', () => {
  it('in einem gesperrten Gebiet wird nicht gebaut', () => {
    const f = fresh();
    expect(f.check('band', 10, -2, 0)).toEqual({ ok: false, reason: 'gesperrt' });
    expect(f.check('band', 10, 0, 0).ok).toBe(true);
    expect(f.check('schmelze', 10, -1, 0)).toEqual({ ok: false, reason: 'gesperrt' }); // ragt hinein
  });
  it('kaufen kostet den Preis und gibt das Gebiet frei', () => {
    const f = fresh(75);
    let changed = 0;
    f.onChange = () => changed++;
    expect(f.buyZone('nord')).toEqual({ ok: true });
    expect(f.stock.kristallerz).toBe(15);
    expect(f.isUnlocked('nord')).toBe(true);
    expect(changed).toBe(1);
    expect(f.place('mine', 26, -12, 0).ok).toBe(true);
    expect(f.buyZone('nord')).toEqual({ ok: false, reason: 'schonFrei' });
  });
  it('zu wenig im Lager: nichts passiert', () => {
    const f = fresh(59);
    expect(f.buyZone('nord')).toEqual({ ok: false, reason: 'zuTeuer' });
    expect(f.stock.kristallerz).toBe(59);
    expect(f.isUnlocked('nord')).toBe(false);
  });
  it('Ecken kosten Leuchterz und brauchen erst eine angrenzende Seite', () => {
    const f = fresh(200, 40);
    expect(f.buyZone('nordwest')).toEqual({ ok: false, reason: 'erstNachbar' });
    expect(f.buyZone('west').ok).toBe(true);
    expect(f.buyZone('nordwest')).toEqual({ ok: true });
    expect(f.stock).toMatchObject({ kristallerz: 100, leuchterz: 20 });
    expect(f.zoneStatus('suedost')).toEqual({ ok: false, reason: 'erstNachbar' });
  });
  it('Spielstand merkt sich freie Gebiete; Gebäude in gesperrten Gebieten sind ungültig', () => {
    const f = fresh(100);
    f.buyZone('nord');
    f.place('band', 5, -3, 0);
    const save = serialize(f);
    expect(save.v).toBe(10);
    expect(save.unlocked).toEqual(['nord']);
    const g = deserialize(createBaseMap(), JSON.parse(JSON.stringify(save)))!;
    expect(g.isUnlocked('nord')).toBe(true);
    expect(g.at(5, -3)?.kind).toBe('band');
    expect(deserialize(createBaseMap(), { ...save, unlocked: [] })).toBeNull();
    expect(deserialize(createBaseMap(), { ...save, unlocked: ['nord', 'mond'] })).toBeNull();
    expect(deserialize(createBaseMap(), { ...save, unlocked: ['nord', 'nord'] })).toBeNull();
  });
  it('alte Spielstände (v3) laden mit allen Gebieten gesperrt', () => {
    const save = { ...serialize(fresh()), v: 3 } as Record<string, unknown>;
    delete save.unlocked;
    const g = deserialize(createBaseMap(), save)!;
    expect(g).not.toBeNull();
    expect(g.unlocked.size).toBe(0);
  });
});
