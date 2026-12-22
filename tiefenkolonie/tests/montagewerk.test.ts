import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { dashCooldown } from '../src/logic/dash';
import { DRILLS } from '../src/logic/drills';
import { Factory, forgeCost, KESSEL_TICKS, SMELT_TICKS, START_STOCK, type Stock } from '../src/logic/factory';
import { FactoryHost } from '../src/logic/factoryHost';
import { deserialize, serialize } from '../src/logic/factorySave';
import { bootsCost, isMontagewerkUnlocked, MONTAGEWERK } from '../src/logic/montagewerk';
import { emptyProgress } from '../src/logic/skills';

const RICH: Stock = { ...START_STOCK, eisenbarren: 10000, kupferbarren: 10000, stahl: 1000, glutstein: 100, magneterz: 100, kristallerz: 1000 };
const WX = 40, WY = 30;

/** Montagewerk mit Stahl, dazu Glutofen (fuel), gens Dampfgeneratoren (0 bis 2) und n Schmelzen, die nie leer laufen. */
function plant(fuel: number, gens: number, n: number) {
  const f = new Factory(createBaseMap(), RICH);
  f.place('montagewerk', WX, WY, 0);
  if (fuel) { f.place('glutofen', 50, 30, 0); f.at(50, 30)!.fuel = fuel; }
  if (gens > 0) { f.place('kessel', 4, 30, 0); f.place('generator', 4, 28, 0); }
  if (gens > 1) f.place('generator', 4, 32, 0);
  const smelters = Array.from({ length: n }, (_, i) => f.addBuilding('schmelze', 2 + 3 * (i % 12), 1 + 3 * Math.floor(i / 12), 0));
  const work = f.at(WX, WY)!;
  let coal = 0;
  const run = (ticks: number) => {
    let out = 0;
    const k = f.at(4, 30);
    for (let t = 0; t < ticks; t++) {
      while (k && k.inBuf.length < 10) k.inBuf.push('kohle');
      while (work.inBuf.length < 10) work.inBuf.push('stahl');
      for (const s of smelters) while (s.inBuf.length < 10) s.inBuf.push('eisenerz');
      f.tick();
      if (k) coal += 10 - k.inBuf.length;
      for (const s of smelters) { out += s.outBuf.length; s.outBuf.length = 0; }
    }
    return out;
  };
  /** Tempo je Schmelze, 1 = ohne Strom. */
  const speed = () => { run(5); return run(SMELT_TICKS * 40) / n / 40; };
  return { f, run, speed, work, burnt: () => coal };
}

describe('Montagewerk: Freischalten und Bauen', () => {
  it('kommt mit dem Eisenkoloss', () => {
    const p = emptyProgress();
    p.bossesBeaten = [1, 2, 3];
    expect(isMontagewerkUnlocked(p)).toBe(false);
    p.bossesBeaten.push(4);
    expect(isMontagewerkUnlocked(p)).toBe(true);
  });

  it('gibt es nur einmal, Abriss gibt alles zurück', () => {
    const f = new Factory(createBaseMap(), RICH);
    expect(f.place('montagewerk', 10, 10, 0).ok).toBe(true);
    expect([f.stock.eisenbarren, f.stock.stahl, f.stock.magneterz]).toEqual([9940, 970, 90]);
    expect(f.place('montagewerk', 14, 10, 0)).toEqual({ ok: false, reason: 'schonDa' });
    f.at(10, 10)!.inBuf.push('stahl');
    f.remove(10, 10);
    expect(f.stock).toEqual({ ...RICH, stahl: RICH.stahl + 1 });
  });

  it('Bohrer 2 kostet zusätzlich 30 Magneterz', () => {
    expect(DRILLS.bohrer2.cost.magneterz).toBe(30);
  });
});

describe('Montagewerk: Strom', () => {
  it('mit 10 MW wird aus 2 Stahl und 1 Magneterz in 20 s ein Bauteil', () => {
    const p = plant(20, 0, 0);
    p.run(199);
    expect(p.f.stock.bauteil).toBe(0);
    p.run(2);
    expect([p.f.stock.bauteil, p.f.stock.magneterz]).toEqual([1, 89]);
    p.run(MONTAGEWERK.ticks * 4);
    expect(p.f.stock.bauteil).toBe(5);
  });

  it('nimmt Stahl vom Band an', () => {
    const p = plant(0, 0, 0);
    p.f.place('band', WX - 1, WY, 0);
    for (let i = 0; i < 2; i++) { p.f.putOnBelt(WX - 1, WY, 'stahl'); for (let t = 0; t < 10; t++) p.f.tick(); }
    expect(p.work.inBuf).toEqual(['stahl', 'stahl']);
    p.f.putOnBelt(WX - 1, WY, 'eisenbarren');
    for (let t = 0; t < 10; t++) p.f.tick();
    expect(p.f.at(WX - 1, WY)!.slot?.item).toBe('eisenbarren');
  });

  it('mit 6 MW aus einem Dampfgenerator ist es langsamer, ohne Strom steht es', () => {
    const p = plant(0, 1, 0);
    p.run(2000 / 0.6 + 5);
    expect([p.f.assembly, p.f.stock.bauteil]).toEqual([6, 10]);
    const off = plant(0, 0, 3);
    off.run(2000);
    expect([off.f.assembly, off.f.stock.bauteil, off.work.progress]).toEqual([0, 0, 0]);
    expect(off.speed()).toBeCloseTo(1, 1);
    expect([off.f.powerCap, off.f.powerNeed]).toEqual([0, 13]);
  });

  it('ohne Magneterz oder Stahl steht es und braucht keinen Strom', () => {
    const p = plant(20, 0, 0);
    p.f.stock.magneterz = 0;
    p.run(100);
    expect([p.f.assembly, p.f.glutLoad, p.work.progress]).toEqual([0, 0, 0]);
    expect(p.f.assemblyMissing(p.work)).toEqual(['magneterz']);
    p.work.inBuf = [];
    expect(p.f.assemblyMissing(p.work)).toEqual(['stahl', 'magneterz']);
  });

  it('ein Glutofen reicht für das Montagewerk und 7 Maschinen in doppeltem Tempo', () => {
    const p = plant(20, 0, 7);
    expect(p.speed()).toBeCloseTo(2, 1);
    expect([p.f.assembly, p.f.glutLoad, p.f.powerNeed]).toEqual([10, 24, 24]);
    // mehr Maschinen teilen sich die übrigen 14 MW
    expect(plant(20, 0, 14).speed()).toBeCloseTo(1.5, 1);
  });

  it('nimmt zuerst Kohle, die keine Maschine braucht', () => {
    const p = plant(20, 2, 2);
    p.run(50);
    expect([p.f.powerCap, p.f.assembly, p.f.glutLoad]).toEqual([36, 10, 2]);
    expect(p.speed()).toBeCloseTo(2, 1);
  });

  it('nimmt den Maschinen Kohlestrom weg, wenn er knapp ist; Kohle verbrennt nur nach Last', () => {
    const p = plant(0, 2, 12);
    // 12 MW: 10 fürs Montagewerk, 2 für 12 Maschinen
    expect(p.speed()).toBeCloseTo(1 + 0.5 * (2 / 12), 1);
    const alone = plant(0, 2, 0);
    alone.run(5);
    const before = alone.burnt();
    alone.run(KESSEL_TICKS * 60);
    // 10 von 12 MW gebraucht
    expect(alone.burnt() - before).toBe(50);
  });
});

describe('Bauteile: Stufe 8 und 9, Stiefel', () => {
  const ready = (bauteil: number) => {
    const f = new Factory(createBaseMap(), { ...RICH, bauteil });
    f.place('waffenschmiede', 10, 10, 0);
    f.place('ruestungsschmiede', 20, 10, 0);
    f.place('montagewerk', 30, 10, 0);
    f.tiers = { waffe: 7, ruestung: 7 };
    return f;
  };

  it('Stufe 8 und 9 werden gekauft, nie von selbst geschmiedet', () => {
    const f = ready(60);
    for (let i = 0; i < 20; i++) f.tick();
    expect(f.tiers).toEqual({ waffe: 7, ruestung: 7 });
    expect(f.buyTier('waffe').ok).toBe(true);
    expect([f.tiers.waffe, f.stock.bauteil, f.stock.kristallerz]).toEqual([8, 40, 1000 - forgeCost('waffe', 7)!.crystal]);
    expect(f.buyTier('waffe').ok).toBe(true);
    expect([f.tiers.waffe, f.stock.bauteil]).toEqual([9, 0]);
    expect(f.buyTier('waffe')).toEqual({ ok: false, reason: 'maxStufe' });
    expect(f.buyTier('ruestung')).toEqual({ ok: false, reason: 'zuTeuer' });
  });

  it('niedrige Stufen lassen sich nicht kaufen, ohne Schmiede geht nichts', () => {
    const f = ready(60);
    f.tiers.waffe = 3;
    expect(f.buyTier('waffe')).toEqual({ ok: false, reason: 'keinWerk' });
    f.remove(20, 10);
    expect(f.buyTier('ruestung')).toEqual({ ok: false, reason: 'keinWerk' });
  });

  it('Stiefel kosten 10, 20 und 30 und machen den Dash bis zu 3 s früher bereit', () => {
    const f = ready(60);
    expect([0, 1, 2, 3].map(bootsCost)).toEqual([10, 20, 30, null]);
    for (let i = 0; i < 3; i++) expect(f.buyBoots().ok).toBe(true);
    expect([f.boots, f.stock.bauteil]).toEqual([3, 0]);
    expect(f.buyBoots()).toEqual({ ok: false, reason: 'maxStufe' });
    expect([0, 1, 2, 3].map((n) => dashCooldown(1, n))).toEqual([6000, 5000, 4000, 3000]);
    // mit Sprinter aus dem Skillbaum
    expect(dashCooldown(0.75, 3)).toBe(2250);
  });

  it('Stiefel brauchen das Montagewerk und Bauteile', () => {
    const f = ready(9);
    expect(f.buyBoots()).toEqual({ ok: false, reason: 'zuTeuer' });
    f.remove(30, 10);
    expect(f.buyBoots()).toEqual({ ok: false, reason: 'keinWerk' });
  });
});

describe('Montagewerk: Spielstand', () => {
  const copy = (f: Factory) => JSON.parse(JSON.stringify(serialize(f)));

  it('behält Stahl, Fortschritt, Lager und Stiefel', () => {
    const p = plant(20, 0, 0);
    p.run(100);
    p.f.boots = 2;
    p.f.stock.bauteil = 5;
    const g = deserialize(createBaseMap(), copy(p.f))!;
    expect([g.boots, g.stock.bauteil, g.stock.magneterz]).toEqual([2, 5, 90]);
    expect([g.at(WX, WY)!.kind, g.at(WX, WY)!.progress, g.at(WX, WY)!.inBuf]).toEqual(['montagewerk', p.work.progress, p.work.inBuf]);
    expect(p.work.progress).toBeGreaterThan(0);
  });

  it('Version 10 lädt ohne Magneterz, Bauteile und Stiefel', () => {
    const old = copy(new Factory(createBaseMap(), RICH));
    old.v = 10;
    delete old.stock.magneterz; delete old.stock.bauteil; delete old.boots;
    const g = deserialize(createBaseMap(), old)!;
    expect([g.boots, g.stock.magneterz, g.stock.bauteil]).toEqual([0, 0, 0]);
    expect(deserialize(createBaseMap(), { ...old, v: 11 })).toBeNull();
  });

  it('lehnt zwei Montagewerke und zu hohe Stiefel ab', () => {
    const p = plant(0, 0, 0);
    p.f.boots = 4;
    expect(deserialize(createBaseMap(), copy(p.f))).toBeNull();
    p.f.boots = 3;
    expect(deserialize(createBaseMap(), copy(p.f))).not.toBeNull();
    p.f.addBuilding('montagewerk', 60, 30, 0);
    expect(deserialize(createBaseMap(), copy(p.f))).toBeNull();
  });

  it('Magneterz aus dem Einsatz kommt ins Lager', () => {
    const h = new FactoryHost(createBaseMap(), null);
    h.creditRun(1, 10, undefined, { glow: 7, rare: 'magneterz' });
    expect([h.factory.stock.magneterz, h.factory.stock.leuchterz]).toEqual([7, 0]);
  });
});
