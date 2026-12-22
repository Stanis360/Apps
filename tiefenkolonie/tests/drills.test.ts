import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { DRILLS, DRILL_KINDS, isDrillUnlocked } from '../src/logic/drills';
import { Factory, START_STOCK, type Stock } from '../src/logic/factory';
import { FactoryHost } from '../src/logic/factoryHost';
import { deserialize, serialize } from '../src/logic/factorySave';
import { emptyProgress } from '../src/logic/skills';

const RICH: Stock = { ...START_STOCK, eisenbarren: 1000, stahl: 1000, glutstein: 100, magneterz: 100, kristallerz: 100 };
const MINUTE = 600;
const run = (f: Factory, n: number) => { for (let i = 0; i < n; i++) f.tick(); };
const fresh = () => {
  const f = new Factory(createBaseMap(), RICH);
  f.unlocked.add('ost');
  return f;
};

describe('Bohrer: Freischaltung', () => {
  it('kommt immer zwei Schichten versetzt', () => {
    for (const k of DRILL_KINDS) expect(DRILLS[k].unlockBoss).toBe(DRILLS[k].layer + 2);
  });

  it('Bohrer 1 kommt mit dem Glutwurm, Bohrer 2 noch nicht', () => {
    const p = emptyProgress();
    p.bossesBeaten = [1, 2];
    expect(DRILL_KINDS.some((k) => isDrillUnlocked(p, k))).toBe(false);
    p.bossesBeaten.push(3);
    expect(isDrillUnlocked(p, 'bohrer1')).toBe(true);
    expect(isDrillUnlocked(p, 'bohrer2')).toBe(false);
  });
});

describe('Bohrer: Bauen', () => {
  it('steht nur ganz im freigekauften Gebiet Ost', () => {
    const f = new Factory(createBaseMap(), RICH);
    expect(f.place('bohrer1', 70, 10, 0)).toEqual({ ok: false, reason: 'gesperrt' });
    f.unlocked.add('ost');
    expect(f.place('bohrer1', 10, 10, 0)).toEqual({ ok: false, reason: 'nurOst' });
    expect(f.place('bohrer1', 63, 10, 0)).toEqual({ ok: false, reason: 'nurOst' });
    expect(f.place('bohrer1', 64, 10, 0).ok).toBe(true);
  });

  it('gibt es je Schicht einmal; Abriss gibt alles zurück', () => {
    const f = fresh();
    f.place('bohrer1', 70, 10, 0);
    expect(f.stock.stahl).toBe(1000 - DRILLS.bohrer1.cost.stahl!);
    expect(f.place('bohrer1', 74, 10, 0)).toEqual({ ok: false, reason: 'schonDa' });
    expect(f.place('bohrer2', 74, 10, 0).ok).toBe(true);
    f.remove(70, 10);
    f.remove(74, 10);
    expect(f.stock).toEqual(RICH);
    expect(f.place('bohrer1', 74, 10, 0).ok).toBe(true);
  });
});

describe('Bohrer: Ertrag', () => {
  it('bringt 2 Kristallerz und 1 Leuchterz pro Minute direkt ins Lager', () => {
    const f = fresh();
    f.place('bohrer1', 70, 10, 0);
    f.place('bohrer2', 74, 10, 0);
    run(f, MINUTE * 5);
    expect(f.stock.kristallerz).toBe(110);
    expect(f.stock.leuchterz).toBe(5);
  });

  it('läuft mit Flotten Maschinen nicht schneller und braucht keinen Strom', () => {
    const f = fresh();
    f.machineBoost = 1.25;
    f.place('bohrer1', 70, 10, 0);
    run(f, MINUTE);
    expect(f.stock.kristallerz).toBe(102);
    expect(f.powerNeed).toBe(0);
  });

  it('zählt nicht für Sterne', () => {
    const h = new FactoryHost(createBaseMap(), null);
    Object.assign(h.factory.stock, RICH);
    h.factory.unlocked.add('ost');
    h.factory.place('bohrer1', 70, 10, 0);
    const earned = h.prestige.earned;
    for (let i = 0; i < 61; i++) h.update(1000);
    expect(h.factory.stock.kristallerz).toBe(102);
    expect(h.prestige.earned).toBe(earned);
  });

  it('übersteht Speichern samt Fortschritt', () => {
    const f = fresh();
    f.place('bohrer1', 70, 10, 0);
    run(f, 299);
    const g = deserialize(createBaseMap(), JSON.parse(JSON.stringify(serialize(f))))!;
    expect(g.stock.kristallerz).toBe(100);
    g.tick();
    expect(g.stock.kristallerz).toBe(101);
    expect(serialize(g).v).toBe(12);
  });

  it('zwei gleiche Bohrer im Spielstand sind ungültig', () => {
    const f = fresh();
    f.addBuilding('bohrer1', 70, 10, 0);
    f.addBuilding('bohrer1', 74, 10, 0);
    expect(deserialize(createBaseMap(), serialize(f))).toBeNull();
  });
});
