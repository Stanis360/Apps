import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, KESSEL_TICKS, SMELT_TICKS, START_STOCK, type Stock } from '../src/logic/factory';
import { deserialize, serialize } from '../src/logic/factorySave';
import { GLUTOFEN, isGlutofenUnlocked } from '../src/logic/glutofen';
import { emptyProgress } from '../src/logic/skills';

const RICH: Stock = { ...START_STOCK, eisenbarren: 10000, kupferbarren: 10000, stahl: 1000, glutstein: 100 };
const OX = 50, OY = 30;

/** Glutofen mit fuel Glutstein, gens Dampfgeneratoren (0 bis 2 an einem Kessel) und n Schmelzen, die nie leer laufen. */
function plant(fuel: number, gens: number, n: number) {
  const f = new Factory(createBaseMap(), RICH);
  f.place('glutofen', OX, OY, 0);
  f.at(OX, OY)!.fuel = fuel;
  if (gens > 0) { f.place('kessel', 4, 30, 0); f.place('generator', 4, 28, 0); }
  if (gens > 1) f.place('generator', 4, 32, 0);
  const smelters = Array.from({ length: n }, (_, i) => f.addBuilding('schmelze', 2 + 3 * (i % 12), 1 + 3 * Math.floor(i / 12), 0));
  const make = (ticks: number) => {
    let out = 0, coal = 0;
    const k = f.at(4, 30);
    for (let t = 0; t < ticks; t++) {
      while (k && k.inBuf.length < 10) k.inBuf.push('kohle');
      for (const s of smelters) while (s.inBuf.length < 10) s.inBuf.push('eisenerz');
      f.tick();
      if (k) coal += 10 - k.inBuf.length;
      for (const s of smelters) { out += s.outBuf.length; s.outBuf.length = 0; }
    }
    return { out, coal };
  };
  /** Tempo je Maschine, 1 = ohne Strom. */
  const speed = () => { make(5); return make(SMELT_TICKS * 40).out / n / 40; };
  return { f, make, speed, oven: f.at(OX, OY)! };
}

describe('Glutofen: Freischalten und Bauen', () => {
  it('kommt mit dem Glutwurm', () => {
    const p = emptyProgress();
    p.bossesBeaten = [1, 2];
    expect(isGlutofenUnlocked(p)).toBe(false);
    p.bossesBeaten.push(3);
    expect(isGlutofenUnlocked(p)).toBe(true);
  });

  it('steht überall, aber nur einmal', () => {
    const f = new Factory(createBaseMap(), RICH);
    expect(f.place('glutofen', 10, 10, 0).ok).toBe(true);
    expect([f.stock.eisenbarren, f.stock.stahl, f.stock.glutstein]).toEqual([9960, 980, 90]);
    expect(f.place('glutofen', 14, 10, 0)).toEqual({ ok: false, reason: 'schonDa' });
  });

  it('nimmt 5 Glutstein je Ladung, höchstens 20; Abriss gibt sie bis auf den angebrannten zurück', () => {
    const f = new Factory(createBaseMap(), RICH);
    expect(f.addFuel(10, 10)).toEqual({ ok: false, reason: 'keinOfen' });
    f.place('glutofen', 10, 10, 0);
    for (let i = 0; i < 4; i++) expect(f.addFuel(10, 10).ok).toBe(true);
    expect(f.addFuel(10, 10)).toEqual({ ok: false, reason: 'voll' });
    expect([f.at(10, 10)!.fuel, f.stock.glutstein]).toEqual([20, 70]);
    f.remove(10, 10);
    expect(f.stock).toEqual(RICH);
    f.place('glutofen', 10, 10, 0);
    f.addFuel(10, 10);
    f.at(10, 10)!.progress = 1;
    f.remove(10, 10);
    expect(f.stock.glutstein).toBe(99);
    f.stock.glutstein = 14;
    f.place('glutofen', 10, 10, 0);
    expect(f.addFuel(10, 10)).toEqual({ ok: false, reason: 'zuTeuer' });
  });
});

describe('Glutofen: Strom', () => {
  it('macht allein 12 Maschinen doppelt so schnell, 24 noch 50 % schneller', () => {
    expect(plant(20, 0, 12).speed()).toBeCloseTo(2, 1);
    expect(plant(20, 0, 24).speed()).toBeCloseTo(1.5, 1);
  });

  it('mit Kohle dazu reicht es für mehr Maschinen; leer gilt wieder die Kohle', () => {
    expect(plant(20, 2, 18).speed()).toBeCloseTo(2, 1);
    expect(plant(20, 2, 24).speed()).toBeCloseTo(1.75, 1);
    expect(plant(0, 2, 12).speed()).toBeCloseTo(1.5, 1);
    expect(plant(0, 0, 12).speed()).toBeCloseTo(1, 1);
  });

  it('volle Last: 1 Glutstein in 2 Minuten; Kohle übernimmt das erste MW', () => {
    const full = plant(20, 0, 12);
    full.make(1 + GLUTOFEN.stoneTicks * 3);
    expect([full.oven.fuel, full.f.glutLoad]).toEqual([17, 24]);
    const half = plant(20, 2, 12);
    half.make(1 + GLUTOFEN.stoneTicks * 4);
    expect([half.oven.fuel, half.f.glutLoad]).toEqual([18, 12]);
  });

  it('Kohle verbrennt mit und ohne Glutofen gleich schnell', () => {
    const burn = (fuel: number) => { const p = plant(fuel, 2, 6); p.make(5); return p.make(KESSEL_TICKS * 40).coal; };
    expect(burn(20)).toBe(burn(0));
    expect(burn(20)).toBe(20);
  });

  it('verbrennt ohne arbeitende Maschinen nichts', () => {
    const p = plant(5, 0, 0);
    p.make(GLUTOFEN.stoneTicks * 2);
    expect([p.oven.fuel, p.oven.progress, p.f.glutLoad]).toEqual([5, 0, 0]);
  });

  it('geht aus, wenn der letzte Glutstein verbrannt ist', () => {
    const p = plant(1, 0, 12);
    p.make(GLUTOFEN.stoneTicks + 60);
    expect([p.oven.fuel, p.f.powerCap, p.f.powerBonus, p.f.glutLoad]).toEqual([0, 0, 0, 0]);
  });

  it('zeigt 24 MW und den doppelten Bedarf', () => {
    const p = plant(5, 0, 12);
    p.make(3);
    expect([p.f.powerCap, p.f.powerNeed]).toEqual([24, 24]);
  });
});

describe('Glutofen: Spielstand', () => {
  const copy = (f: Factory) => JSON.parse(JSON.stringify(serialize(f)));

  it('behält Glutstein und Fortschritt', () => {
    const p = plant(7, 0, 5);
    p.make(50);
    const b = deserialize(createBaseMap(), copy(p.f))!.at(OX, OY)!;
    expect([b.kind, b.fuel, b.progress]).toEqual(['glutofen', 7, p.oven.progress]);
    expect(b.progress).toBeGreaterThan(0);
  });

  it('Version 9 lädt ohne fuel', () => {
    const f = new Factory(createBaseMap(), RICH);
    const old = copy(f);
    old.v = 9;
    for (const b of old.buildings) delete b.fuel;
    expect(deserialize(createBaseMap(), old)!.stock).toEqual(RICH);
  });

  it('lehnt zu viel Glutstein und zwei Öfen ab', () => {
    const p = plant(21, 0, 0);
    expect(deserialize(createBaseMap(), copy(p.f))).toBeNull();
    p.oven.fuel = 5;
    p.f.addBuilding('glutofen', 40, 30, 0);
    expect(deserialize(createBaseMap(), copy(p.f))).toBeNull();
  });
});
