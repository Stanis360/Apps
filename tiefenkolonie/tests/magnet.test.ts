import { describe, it, expect } from 'vitest';
import { BALANCE } from '../src/logic/balance';
import { allFloorConnected, isFloor, TILE } from '../src/logic/cave';
import { checkCave, fallbackCave, generateCave } from '../src/logic/caveGen';
import { distanceField } from '../src/logic/flowfield';
import { enemyStats, LAYERS } from '../src/logic/layers';
import { catcherFor, inMagnet, KolossCycle, magnetProgress, makeMagnets, pullAt, stepMagnet, type Magnet } from '../src/logic/magnet';
import { createRng } from '../src/logic/rng';

const M = BALANCE.magnet, K = BALANCE.eisenkoloss;
const cave = LAYERS[4].cave;
const magnet = (phase: Magnet['phase'], left = 1): Magnet => ({ x: 0, y: 0, phase, left });

describe('Magnethallen: Höhle', () => {
  it('ist für viele Seeds gültig, mit genug freistehenden Magnetfelsen', () => {
    for (let seed = 1; seed <= 25; seed++) {
      const m = generateCave(cave, seed * 101);
      expect([seed, checkCave(m, cave)]).toEqual([seed, null]);
      expect(m.magnets!.length).toBeGreaterThanOrEqual(12);
      expect(allFloorConnected(m)).toBe(true);
      const field = distanceField(m, m.playerStart);
      for (const t of m.magnets!) {
        expect(isFloor(m, t.x, t.y)).toBe(false);
        for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) expect(field[(t.y + dy) * m.width + t.x + dx]).toBeGreaterThanOrEqual(0);
      }
    }
  }, 60000);

  it('zieht nicht am Start, am Aufzug und an Erzadern', () => {
    const m = generateCave(cave, 7);
    for (const q of [m.playerStart, m.elevator, ...m.oreVeins]) {
      for (const t of m.magnets!) expect(Math.hypot(t.x - q.x, t.y - q.y) * TILE).toBeGreaterThan(M.radius + BALANCE.ore.mineRange);
    }
  });

  it('kommt auch ohne Magnetfelsen aus (Ersatzhöhle)', () => {
    expect(makeMagnets(fallbackCave(cave), createRng(1))).toEqual([]);
  });

  it('Gegner haben das 2,5-fache Leben, der Koloss 20 000', () => {
    expect(enemyStats('schwaermer', 4).hp).toBe(25);
    expect(enemyStats('eisenkoloss', 4).hp).toBe(20000);
  });
});

describe('Magnetfelsen', () => {
  it('ruht, warnt 1 s, zieht 2 s und stößt dann weg', () => {
    const m = magnet('ruhe', 5), seen: [string, number][] = [];
    let blastAt = 0;
    for (let i = 1; i <= 85; i++) {
      const before = m.phase;
      if (stepMagnet(m, 0.1)) blastAt = i / 10;
      if (m.phase !== before) seen.push([m.phase, Math.round(i) / 10]);
    }
    expect(seen.map(([p]) => p)).toEqual(['warnen', 'ziehen', 'ruhe']);
    expect(seen[1][1] - seen[0][1]).toBeCloseTo(M.warnSec, 0);
    expect(blastAt).toBeCloseTo(8, 0);
    expect(magnetProgress(magnet('ziehen', 0.5))).toBeCloseTo(0.75);
  });

  it('starten versetzt', () => {
    const list = makeMagnets(generateCave(cave, 3), createRng(3));
    expect(new Set(list.map((m) => m.left.toFixed(2))).size).toBeGreaterThan(list.length / 2);
  });

  it('zieht nur beim Ziehen, nur im Kreis und nicht mehr am Felsen', () => {
    expect(pullAt([magnet('ziehen')], { x: 100, y: 0 }, 120)).toEqual({ x: -120, y: 0 });
    for (const [m, x] of [[magnet('warnen'), 100], [magnet('ziehen'), M.radius + 1], [magnet('ziehen'), M.core]] as const) {
      expect(pullAt([m], { x, y: 0 }, 120)).toEqual({ x: 0, y: 0 });
    }
  });

  it('jede Klasse kann weglaufen', () => {
    for (const c of Object.values(BALANCE.classes)) expect(c.speed).toBeGreaterThan(M.playerPull + 40);
  });
});

describe('Kugelfänger', () => {
  it('fängt nur Kugeln in seiner Nähe, der nächste zuerst', () => {
    const a = { x: 100, y: 0 }, b = { x: 60, y: 0 };
    expect(catcherFor({ x: 0, y: 0 }, [a, b])).toBe(b);
    expect(catcherFor({ x: 300, y: 0 }, [a, b])).toBeNull();
  });
});

describe('Eisenkoloss', () => {
  const until = (c: KolossCycle, dist: number, sec: number) => {
    const out: string[] = [];
    for (let i = 0; i < sec * 20; i++) { const e = c.update(0.05, dist); if (e) out.push(e); }
    return out;
  };

  it('wirft aus der Ferne Platten und stampft in der Nähe', () => {
    expect(until(new KolossCycle(), 250, 6)).toEqual(['werfen', 'werfen']);
    expect(until(new KolossCycle(), 80, 3.5)).toEqual(['ausholen', 'stampfen']);
    expect(until(new KolossCycle(), 900, 6)).toEqual([]);
  });

  it('mit Platten kommen 30 % durch; der Magnet reißt sie für 8 s ab und macht ihn 2 s benommen', () => {
    const c = new KolossCycle();
    expect([c.taken, c.stands]).toEqual([K.plateTaken, false]);
    expect(c.tearOff()).toBe(true);
    expect(c.tearOff()).toBe(false);
    expect([c.taken, c.stands]).toEqual([1, true]);
    until(c, 900, 2.1);
    expect([c.taken, c.stands]).toEqual([1, false]);
    expect(until(c, 900, 6)).toEqual(['plattenDran']);
    expect(c.taken).toBe(K.plateTaken);
  });

  it('Abreißen bricht das Stampfen ab, ohne Platten wirft er nicht', () => {
    const c = new KolossCycle();
    until(c, 80, 1.5);
    expect(c.stomp).toBeGreaterThan(0);
    c.tearOff();
    expect(until(c, 250, 7)).toEqual([]);
  });

  it('inMagnet misst den Kreis', () => {
    expect([inMagnet({ x: 0, y: 0 }, { x: M.radius, y: 0 }), inMagnet({ x: 0, y: 0 }, { x: M.radius + 1, y: 0 })]).toEqual([true, false]);
  });
});
