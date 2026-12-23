import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, machineSeconds } from '../src/logic/factory';
import { FactoryHost } from '../src/logic/factoryHost';
import { SAVE_KEY, serialize } from '../src/logic/factorySave';
import { enemyStats } from '../src/logic/layers';
import { PROGRESS_KEY } from '../src/logic/progressSave';
import { emptyProgress } from '../src/logic/skills';
import { PRESTIGE_KEY, bonusOre, buyPower, buyStar, canFound, crystalInFactory, emptyPrestige, freeStars, loadPrestige, type StarId } from '../src/logic/prestige';

const mem = () => {
  const m = new Map<string, string>();
  return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => { m.set(k, v); }, removeItem: (k: string) => { m.delete(k); } } as unknown as Storage;
};
const withStars = (stars: number, ...bought: StarId[]) => ({ ...emptyPrestige(), stars, bought });

describe('Sternenbaum', () => {
  it('kauft von oben nach unten und zieht Sterne ab', () => {
    const p = withStars(6);
    expect(buyStar(p, 'schnelleBaender')).toBe(false);
    expect(buyStar(p, 'startkapital')).toBe(true);
    expect(buyStar(p, 'startkapital')).toBe(false);
    expect(buyStar(p, 'schnelleBaender')).toBe(true);
    expect(freeStars(p)).toBe(3);
    expect(buyPower(p)).toBe(true);
    expect(freeStars(p)).toBe(0);
    expect(buyPower(p)).toBe(false);
  });
});

describe('Gefahr und Beute', () => {
  it('Gefahr macht Gegner zäher und stärker', () => {
    const a = enemyStats('koenigin', 2), b = enemyStats('koenigin', 2, 2);
    expect(b.hp).toBeCloseTo(a.hp * 1.5);
    expect(b.contactDps).toBeCloseTo(a.contactDps * 1.3);
    expect(b.speed).toBe(a.speed);
  });
  it('Beute wächst mit Gefahr und Reichen Adern', () => {
    expect(bonusOre(75, 0, [])).toBe(75);
    expect(bonusOre(10, 1, ['reicheAdern'])).toBe(15);
    expect(bonusOre(100, 3, ['reicheAdern'])).toBe(210);
    expect(bonusOre(75, 0, [], 1.5)).toBe(112);
    expect(bonusOre(100, 2, [], 1.5)).toBe(225);
  });
});

describe('Tempo-Boni', () => {
  it('Flotte Maschinen: genau 25 % mehr, auch mit Leuchtkern', () => {
    for (const core of [0, 1, 2]) {
      const made = (boost: number) => {
        const f = new Factory(createBaseMap());
        f.machineBoost = boost;
        f.place('mine', 22, 9, 0);
        const b = f.at(22, 9)!;
        b.core = core;
        let n = 0;
        for (let i = 0; i < 4000; i++) { f.tick(); n += b.outBuf.length; b.outBuf.length = 0; }
        expect(Number.isInteger(b.progress)).toBe(true);
        return n;
      };
      expect(made(1.25) / made(1)).toBeCloseTo(1.25, 2);
      expect(machineSeconds(20, core, 1.25)).toBeCloseTo(machineSeconds(20, core) / 1.25);
    }
  });
  it('Schnelle Bänder: Teil kommt in der halben Zeit an', () => {
    const ticks = (beltTicks: number) => {
      const f = new Factory(createBaseMap());
      f.beltTicks = beltTicks;
      for (let x = 5; x < 10; x++) f.place('band', x, 5, 0);
      f.putOnBelt(5, 5, 'eisenerz');
      let n = 0;
      while (!f.at(9, 5)!.slot) { f.tick(); n++; }
      return n;
    };
    expect(ticks(2) * 2).toBe(ticks(4));
  });
});

describe('Neue Kolonie', () => {
  it('braucht die Königin und mindestens 100 Kristallerz', () => {
    const h = new FactoryHost(createBaseMap(), mem());
    h.creditRun(1, 250);
    expect(h.found()).toBe(0);
    h.creditRun(2, 0, undefined, { bossBeaten: 1 });
    expect(canFound(h.prestige)).toBe(false);
    h.creditRun(3, 0, undefined, { bossBeaten: 2 });
    expect(h.found()).toBe(2);
    expect(h.found()).toBe(0);
  });
  it('löscht die Fabrik, behält Klassen und Schichten, macht Gefahr frei und bleibt gespeichert', () => {
    const s = mem();
    const h = new FactoryHost(createBaseMap(), s);
    h.creditRun(1, 800, { classId: 'tank', xp: 12 }, { glow: 9, bossBeaten: 2 });
    h.factory.unlocked.add('nord');
    h.factory.tiers.waffe = 4;
    h.factory.storageTier = 3;
    h.factory.place('band', 5, 5, 0);
    expect(h.found()).toBe(8);
    for (const x of [h, new FactoryHost(createBaseMap(), s)]) {
      expect(x.factory.at(5, 5)).toBeUndefined();
      expect(x.factory.stock).toMatchObject({ kristallerz: 0, leuchterz: 0, eisenbarren: 60 });
      expect([x.factory.tiers.waffe, x.factory.storageTier, x.factory.unlocked.size]).toEqual([1, 1, 0]);
      expect(x.progress.xp.tank).toBe(12);
      expect(x.progress.bossesBeaten).toContain(2);
      expect(x.prestige).toMatchObject({ stars: 8, founded: 1, earned: 0, queenBeaten: false });
    }
  });
  it('Start-Boni wirken beim Kauf sofort und in jeder neuen Kolonie, aber nicht doppelt beim Laden', () => {
    const s = mem();
    const h = new FactoryHost(createBaseMap(), s);
    h.prestige.stars = 30;
    for (const id of ['startkapital', 'schnelleBaender', 'flotteMaschinen', 'notvorrat', 'landrecht', 'altePlaene'] as StarId[]) expect(h.buyStar(id)).toBe(true);
    const ok = (f: Factory) => {
      expect(f.stock).toMatchObject({ eisenbarren: 100, kupferbarren: 60, kristallerz: 60 });
      expect(f.unlocked.has('west')).toBe(true);
      expect(f.tiers).toEqual({ waffe: 2, ruestung: 2 });
      expect([f.beltTicks, f.machineBoost]).toEqual([2, 1.25]);
    };
    ok(h.factory);
    ok(new FactoryHost(createBaseMap(), s).factory);
    expect(h.prestige.earned).toBe(0); // geschenktes Kristallerz zählt nicht für Sterne
    h.prestige.earned = 100;
    h.prestige.queenBeaten = true;
    h.found();
    ok(h.factory);
  });
  it('Zurücksetzen löscht auch Prestige', () => {
    const h = new FactoryHost(createBaseMap(), mem());
    h.prestige.stars = 30;
    h.buyStar('startkapital');
    h.reset();
    expect(h.prestige).toEqual(emptyPrestige());
    expect(h.factory.stock.eisenbarren).toBe(60);
  });
});

describe('Laden', () => {
  it('rechnet alte Spielstände zurück', () => {
    const s = mem(), f = new Factory(createBaseMap());
    f.stock.kristallerz = 7;
    f.tiers = { waffe: 5, ruestung: 5 };
    f.storageTier = 5;
    for (const z of ['nord', 'sued', 'west', 'ost', 'nordwest'] as const) f.unlocked.add(z);
    expect(crystalInFactory(f)).toBe(806 + 7);
    s.setItem(SAVE_KEY, JSON.stringify(serialize(f)));
    s.setItem(PROGRESS_KEY, JSON.stringify({ ...emptyProgress(), bossesBeaten: [1, 2] }));
    const h = new FactoryHost(createBaseMap(), s);
    expect(h.prestige).toMatchObject({ earned: 813, queenBeaten: true, stars: 0 });
    expect(h.found()).toBe(8);
  });
  it('verwirft Unbezahltes und begrenzt die Gefahr', () => {
    const s = mem(), f = new Factory(createBaseMap());
    s.setItem(PRESTIGE_KEY, JSON.stringify({ stars: 4, bought: ['landrecht', 'startkapital', 'quatsch', 'zweiteChance'], power: 9, founded: 2, earned: 5, queenBeaten: true, danger: 7 }));
    expect(loadPrestige(s, f, false)).toEqual({ stars: 4, bought: ['startkapital'], power: 1, founded: 2, earned: 5, queenBeaten: true, danger: 2 });
    for (const bad of ['{', 'null', '{"stars":-1}']) {
      s.setItem(PRESTIGE_KEY, bad);
      expect(loadPrestige(s, f, false)).toEqual(emptyPrestige());
    }
  });
});
