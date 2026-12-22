import { describe, it, expect } from 'vitest';
import { createBaseMap } from '../src/logic/baseMap';
import { Factory, START_STOCK, type Stock } from '../src/logic/factory';
import { deserialize, serialize } from '../src/logic/factorySave';
import { GLUTOFEN } from '../src/logic/glutofen';
import { isDrillUnlocked } from '../src/logic/drills';
import { isRoboterwerkUnlocked, MAX_ROBOT, rescues, robotCost } from '../src/logic/roboterwerk';
import { emptyProgress } from '../src/logic/skills';

const RICH: Stock = { ...START_STOCK, eisenbarren: 1000, stahl: 1000, glutstein: 100, bauteil: 100, bernstein: 200 };
const fresh = () => new Factory(createBaseMap(), RICH);

describe('Roboterwerk', () => {
  it('kommt mit der Urmutter, wie Bohrer 3', () => {
    const p = emptyProgress();
    p.bossesBeaten = [1, 2, 3, 4];
    expect([isRoboterwerkUnlocked(p), isDrillUnlocked(p, 'bohrer3')]).toEqual([false, false]);
    p.bossesBeaten.push(5);
    expect([isRoboterwerkUnlocked(p), isDrillUnlocked(p, 'bohrer3')]).toEqual([true, true]);
  });

  it('gibt es nur einmal, Abriss gibt alles zurück', () => {
    const f = fresh();
    expect(f.place('roboterwerk', 10, 10, 0).ok).toBe(true);
    expect(f.stock.bernstein).toBe(190);
    expect(f.place('roboterwerk', 14, 10, 0)).toEqual({ ok: false, reason: 'schonDa' });
    f.remove(10, 10);
    expect(f.stock).toEqual(RICH);
  });

  it('baut 3 Stufen für Bauteile und Bernstein', () => {
    const f = fresh();
    expect(f.buyRobot()).toEqual({ ok: false, reason: 'keinWerk' });
    f.place('roboterwerk', 10, 10, 0);
    for (let i = 0; i < MAX_ROBOT; i++) expect(f.buyRobot().ok).toBe(true);
    expect([f.robot, f.stock.bauteil, f.stock.bernstein]).toEqual([3, 10, 70]);
    expect(f.buyRobot()).toEqual({ ok: false, reason: 'maxStufe' });
    expect(robotCost(3)).toBeNull();
  });

  it('beides muss reichen', () => {
    const f = fresh();
    f.place('roboterwerk', 10, 10, 0);
    f.stock.bernstein = 19;
    expect(f.buyRobot()).toEqual({ ok: false, reason: 'zuTeuer' });
    f.stock.bernstein = 20; f.stock.bauteil = 19;
    expect(f.buyRobot()).toEqual({ ok: false, reason: 'zuTeuer' });
  });

  it('rettet erst ab Stufe 3, unter 30 % und nur einmal', () => {
    expect(rescues(3, false, 0.29, 0.3)).toBe(true);
    expect(rescues(3, false, 0.3, 0.3)).toBe(false);
    expect(rescues(3, true, 0.1, 0.3)).toBe(false);
    expect(rescues(2, false, 0.1, 0.3)).toBe(false);
  });
});

describe('Bohrer 3', () => {
  const drill = (fuel: number | null) => {
    const f = fresh();
    f.unlocked.add('ost');
    f.addBuilding('bohrer3', 70, 10, 0);
    if (fuel !== null) { f.addBuilding('glutofen', 10, 10, 0); f.at(10, 10)!.fuel = fuel; }
    for (let i = 0; i < 1800; i++) f.tick();
    return [f.at(10, 10)?.fuel, f.stock.glutstein];
  };

  it('bringt 1 Glutstein pro Minute ins Lager', () => expect(drill(null)).toEqual([undefined, 103]));
  it('füllt zuerst den Glutofen nach', () => expect(drill(0)).toEqual([3, 100]));
  it('ist der Ofen voll, geht der Rest ins Lager', () => expect(drill(GLUTOFEN.max - 1)).toEqual([GLUTOFEN.max, 102]));
});

describe('Spielstand Version 12', () => {
  it('Roboter und Bernstein überstehen Speichern', () => {
    const f = fresh();
    f.place('roboterwerk', 10, 10, 0);
    f.buyRobot();
    const g = deserialize(createBaseMap(), JSON.parse(JSON.stringify(serialize(f))))!;
    expect([g.robot, g.stock.bernstein, g.has('roboterwerk')]).toEqual([1, 170, true]);
  });

  it('Version 11 lädt ohne Roboter und Bernstein', () => {
    const f = fresh();
    f.boots = 2;
    const d = JSON.parse(JSON.stringify(serialize(f)));
    d.v = 11; delete d.robot; delete d.stock.bernstein;
    const g = deserialize(createBaseMap(), d)!;
    expect([g.boots, g.robot, g.stock.bernstein]).toEqual([2, 0, 0]);
  });

  it('eine unmögliche Stufe ist ungültig', () => {
    const d = JSON.parse(JSON.stringify(serialize(fresh())));
    d.robot = 4;
    expect(deserialize(createBaseMap(), d)).toBeNull();
  });
});
