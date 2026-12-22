import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, BUILD, forgeCost, gearBonus, MAX_TIER, START_STOCK, workbenchMissing, workbenchJammed, type Stock } from '../src/logic/factory';

const RICH: Stock = { eisenbarren: 100000, kupferbarren: 100000, kristallerz: 0, eisenerz: 0, kupfererz: 0, waffenteil: 0, leuchterz: 0, glutstein: 0, magneterz: 0, bauteil: 0, bernstein: 0, titanerz: 0, quarz: 0, titanbarren: 0, glas: 0, schaltkreis: 0, titanstahl: 0, kohle: 0, stahl: 0 };
const run = (f: Factory, n: number) => { for (let i = 0; i < n; i++) f.tick(); };
const rich = () => new Factory(createBaseMap(), RICH);

describe('Stufen-Kosten und Wirkung', () => {
  it('Kostentabelle laut Konzept', () => {
    expect([1, 2, 3, 4].map((n) => forgeCost('waffe', n))).toEqual([
      { parts: 10, crystal: 10, steel: 0, glut: 0, bauteile: 0 }, { parts: 16, crystal: 16, steel: 0, glut: 0, bauteile: 0 }, { parts: 26, crystal: 26, steel: 15, glut: 0, bauteile: 0 }, { parts: 41, crystal: 41, steel: 30, glut: 0, bauteile: 0 },
    ]);
    expect([1, 2, 3, 4].map((n) => forgeCost('ruestung', n)!.parts)).toEqual([15, 24, 38, 61]);
    expect(forgeCost('waffe', MAX_TIER)).toBeNull();
    expect(MAX_TIER).toBe(9);
    expect([7, 8].map((n) => forgeCost('waffe', n))).toEqual([
      { parts: 0, crystal: 168, steel: 0, glut: 0, bauteile: 20 }, { parts: 0, crystal: 268, steel: 0, glut: 0, bauteile: 40 },
    ]);
    expect([4, 5, 6].map((n) => forgeCost('waffe', n)!.glut)).toEqual([0, 40, 80]);
  });
  it('Wirkung je Stufe über 1', () => {
    expect(gearBonus({ waffe: 1, ruestung: 1 })).toEqual({ damageMult: 1, hpBonus: 0 });
    const g = gearBonus({ waffe: 3, ruestung: 2 });
    expect(g.damageMult).toBeCloseTo(1.4);
    expect(g.hpBonus).toBe(20);
  });
  it('neue Gebäude kosten laut Konzept, Startbestand hat 0 Waffenteile', () => {
    expect(BUILD.werkbank).toEqual({ size: 2, cost: { eisenbarren: 10, kupferbarren: 5 } });
    expect(BUILD.waffenschmiede).toEqual({ size: 2, cost: { eisenbarren: 20, kupferbarren: 10 } });
    expect(BUILD.ruestungsschmiede).toEqual({ size: 2, cost: { eisenbarren: 20, kupferbarren: 10 } });
    expect(START_STOCK.waffenteil).toBe(0);
    const f = new Factory(createBaseMap());
    expect(f.tiers).toEqual({ waffe: 1, ruestung: 1 });
    expect(f.pots).toEqual({ waffe: 0, ruestung: 0 });
    f.place('werkbank', 5, 5, 0);
    expect(f.stock.eisenbarren).toBe(50);
    expect(f.stock.kupferbarren).toBe(15);
  });
});

describe('Werkbank', () => {
  it('2 Eisenbarren + 1 Kupferbarren → 1 Waffenteil in 30 Takten', () => {
    const f = rich();
    f.place('werkbank', 10, 10, 0);
    const w = f.at(10, 10)!;
    w.inBuf.push('eisenbarren', 'kupferbarren', 'eisenbarren');
    run(f, 29);
    expect(w.outBuf).toEqual([]);
    run(f, 1);
    expect(w.outBuf).toEqual(['waffenteil']);
    expect(w.inBuf).toEqual([]);
  });
  it('wartet, bis alle Zutaten da sind', () => {
    const f = rich();
    f.place('werkbank', 10, 10, 0);
    const w = f.at(10, 10)!;
    w.inBuf.push('eisenbarren', 'eisenbarren');
    run(f, 100);
    expect(w.outBuf).toEqual([]);
    expect(w.inBuf.length).toBe(2);
  });
  it('nimmt Barren über ein Band an, kein Erz, höchstens 10 je Zutat', () => {
    const f = rich();
    f.place('band', 9, 10, 0);
    f.place('werkbank', 10, 10, 0);
    const w = f.at(10, 10)!;
    f.putOnBelt(9, 10, 'eisenerz');
    run(f, 10);
    expect(f.at(9, 10)!.slot?.item).toBe('eisenerz');
    f.at(9, 10)!.slot = null;
    w.inBuf = new Array(10).fill('kupferbarren');
    w.outBuf = new Array(10).fill('waffenteil');
    f.putOnBelt(9, 10, 'kupferbarren');
    run(f, 10);
    expect(f.at(9, 10)!.slot?.item).toBe('kupferbarren');
    f.at(9, 10)!.slot = null;
    f.putOnBelt(9, 10, 'eisenbarren');
    run(f, 4);
    expect(f.at(9, 10)!.slot).toBeNull();
  });
});

describe('Schmieden', () => {
  it('Waffenschmiede sammelt bis zu den Kosten; Kristallerz geht erst beim Kauf weg', () => {
    const f = rich();
    f.place('band', 9, 10, 0);
    f.place('waffenschmiede', 10, 10, 0);
    for (let i = 0; i < 12; i++) {
      if (!f.at(9, 10)!.slot) f.putOnBelt(9, 10, 'waffenteil');
      run(f, 4);
    }
    expect(f.pots.waffe).toBe(10);
    expect(f.at(9, 10)!.slot?.item).toBe('waffenteil'); // Topf voll, Band staut
    expect(f.tiers.waffe).toBe(1);
    expect(f.buyTier('waffe')).toEqual({ ok: false, reason: 'zuTeuer' });
    f.stock.kristallerz = 12;
    run(f, 50);
    expect([f.tiers.waffe, f.stock.kristallerz]).toEqual([1, 12]); // nie von selbst
    expect(f.buyTier('waffe').ok).toBe(true);
    expect(f.tiers.waffe).toBe(2);
    expect(f.pots.waffe).toBe(0);
    expect(f.stock.kristallerz).toBe(2);
  });
  it('Rüstungsschmiede nimmt Eisenbarren, keine Waffenteile', () => {
    const f = rich();
    f.place('band', 9, 10, 0);
    f.place('ruestungsschmiede', 10, 10, 0);
    f.putOnBelt(9, 10, 'waffenteil');
    run(f, 8);
    expect(f.at(9, 10)!.slot?.item).toBe('waffenteil');
    f.at(9, 10)!.slot = null;
    f.putOnBelt(9, 10, 'eisenbarren');
    run(f, 4);
    expect(f.pots.ruestung).toBe(1);
  });
  it('zwei Schmieden teilen den Topf; erst die letzte gibt ihn beim Abriss ins Lager', () => {
    const f = rich();
    f.place('waffenschmiede', 10, 10, 0);
    f.place('waffenschmiede', 20, 10, 0);
    f.pots.waffe = 7;
    const before = f.stock.waffenteil;
    f.remove(10, 10);
    expect(f.pots.waffe).toBe(7);
    expect(f.stock.waffenteil).toBe(before);
    f.remove(20, 10);
    expect(f.pots.waffe).toBe(0);
    expect(f.stock.waffenteil).toBe(before + 7);
  });
  it('Rüstungs-Topf geht beim Abriss als Eisenbarren ins Lager', () => {
    const f = rich();
    f.place('ruestungsschmiede', 10, 10, 0);
    f.pots.ruestung = 5;
    const before = f.stock.eisenbarren;
    f.remove(10, 10);
    expect(f.stock.eisenbarren).toBe(before + 20 + 5);
  });
  it('Waffenschmiede holt Waffenteile aus dem Lager, nur so viele wie nötig', () => {
    const f = rich();
    f.stock.waffenteil = 14;
    run(f, 3);
    expect(f.stock.waffenteil).toBe(14); // ohne Schmiede bleibt alles im Lager
    f.place('waffenschmiede', 10, 10, 0);
    run(f, 1);
    expect(f.pots.waffe).toBe(10);
    expect(f.stock.waffenteil).toBe(4);
    f.stock.kristallerz = 10;
    f.buyTier('waffe');
    run(f, 1);
    expect(f.tiers.waffe).toBe(2);
    expect(f.pots.waffe).toBe(4);
    expect(f.stock.waffenteil).toBe(0);
  });
  it('Rüstungsschmiede holt keine Eisenbarren aus dem Lager', () => {
    const f = rich();
    f.place('ruestungsschmiede', 10, 10, 0);
    run(f, 3);
    expect(f.pots.ruestung).toBe(0);
  });
  it('Stufe 6 braucht 40 Glutstein', () => {
    const f = rich();
    f.place('waffenschmiede', 10, 10, 0);
    f.tiers.waffe = 5;
    f.pots.waffe = forgeCost('waffe', 5)!.parts;
    f.stock.kristallerz = f.stock.stahl = 1000;
    f.stock.glutstein = 39;
    expect(f.buyTier('waffe').ok).toBe(false);
    f.stock.glutstein = 41;
    expect(f.buyTier('waffe').ok).toBe(true);
    expect([f.tiers.waffe, f.stock.glutstein]).toEqual([6, 1]);
  });
  it('bei Stufe 7 nimmt die Schmiede nichts mehr an', () => {
    const f = rich();
    f.place('band', 9, 10, 0);
    f.place('waffenschmiede', 10, 10, 0);
    f.tiers.waffe = 7;
    f.putOnBelt(9, 10, 'waffenteil');
    run(f, 20);
    expect(f.at(9, 10)!.slot?.item).toBe('waffenteil');
    expect(f.pots.waffe).toBe(0);
  });
  it('ohne Schmiede steigt keine Stufe, auch mit vollem Lager', () => {
    const f = rich();
    f.stock.kristallerz = 1000;
    f.pots.waffe = 10;
    expect(f.buyTier('waffe')).toEqual({ ok: false, reason: 'keinWerk' });
    expect(f.tiers.waffe).toBe(1);
  });
  it('ganze Kette: Werkbank → Band → Waffenschmiede, dann schmieden', () => {
    const f = rich();
    f.stock.kristallerz = 100;
    f.place('werkbank', 10, 10, 0);
    f.at(10, 10)!.inBuf.push(...new Array(10).fill('eisenbarren'), ...new Array(5).fill('kupferbarren'));
    f.place('band', 12, 10, 0);
    f.place('band', 13, 10, 0);
    f.place('waffenschmiede', 14, 10, 0);
    run(f, 200);
    f.at(10, 10)!.inBuf.push(...new Array(10).fill('eisenbarren'), ...new Array(5).fill('kupferbarren'));
    run(f, 200);
    expect(f.pots.waffe).toBe(10);
    expect(f.buyTier('waffe').ok).toBe(true);
    expect([f.tiers.waffe, f.stock.kristallerz]).toEqual([2, 90]);
  });
});

describe('Werkbank meldet, worauf sie wartet', () => {
  it('fehlende Zutaten und festgefahren bei voller anderer Zutat', () => {
    const f = rich();
    f.place('werkbank', 10, 10, 0);
    const wb = f.at(10, 10)!;
    expect(workbenchMissing(wb)).toEqual(['eisenbarren', 'kupferbarren']);
    expect(workbenchJammed(wb)).toBe(false);
    wb.inBuf.push(...Array(10).fill('kupferbarren'), 'eisenbarren');
    expect(workbenchMissing(wb)).toEqual(['eisenbarren']);
    expect(workbenchJammed(wb)).toBe(true);
    wb.inBuf.push('eisenbarren');
    expect(workbenchMissing(wb)).toEqual([]);
    expect(workbenchJammed(wb)).toBe(false);
  });
});
