import { describe, it, expect } from 'vitest';
import { BALANCE } from '../src/logic/balance';
import { isFloor, TILE } from '../src/logic/cave';
import { checkCave, fallbackCave, generateCave } from '../src/logic/caveGen';
import { distanceField } from '../src/logic/flowfield';
import { enemyStats, LAYERS } from '../src/logic/layers';
import { createRng } from '../src/logic/rng';
import { Spawner } from '../src/logic/spawner';
import { inSlime, MutterCycle, nestBrood, nestSpots, nestWaves, type MutterEvent } from '../src/logic/urnest';

const N = BALANCE.brutnest, U = BALANCE.urmutter;
const cave = LAYERS[5].cave;

/** Lässt den Takt laufen und sammelt die Ereignisse. */
function play(c: MutterCycle, sec: number, near = true) {
  const out: { ev: MutterEvent; at: number }[] = [];
  for (let i = 1; i <= Math.round(sec * 20); i++) {
    const ev = c.update(0.05, near);
    if (ev) out.push({ ev, at: i / 20 });
  }
  return out;
}

describe('Urnest: Höhle', () => {
  it('ist für viele Seeds gültig und hat immer 6 erreichbare Nester', () => {
    for (let seed = 1; seed <= 25; seed++) {
      const m = generateCave(cave, seed * 101);
      expect([seed, checkCave(m, cave)]).toEqual([seed, null]);
      expect(m.nests).toHaveLength(6);
      const field = distanceField(m, m.playerStart);
      for (const t of m.nests!) {
        expect(isFloor(m, t.x, t.y)).toBe(true);
        expect(field[t.y * m.width + t.x]).toBeGreaterThan(0);
      }
    }
  }, 60000);

  it('Schleim liegt nie an Start, Aufzug und Erzadern', () => {
    const m = generateCave(cave, 7), nests = nestSpots(m);
    for (const q of [m.playerStart, m.elevator, ...m.oreVeins]) expect(inSlime(nests, { x: (q.x + 0.5) * TILE, y: (q.y + 0.5) * TILE })).toBe(false);
    expect(inSlime(nests, { x: nests[0].x + N.slimeRadius - 1, y: nests[0].y })).toBe(true);
  });

  it('kommt auch ohne Nester aus (Ersatzhöhle)', () => {
    expect(nestSpots(fallbackCave(cave))).toEqual([]);
    expect(nestWaves(0, 0)).toBe(1);
  });

  it('Gegner haben das 3-fache Leben, die Urmutter 36 000', () => {
    expect(enemyStats('schwaermer', 5).hp).toBe(30);
    expect(enemyStats('urmutter', 5).hp).toBe(36000);
  });
});

describe('Brutnester', () => {
  it('jedes zerstörte Nest macht die Wellen kleiner', () => {
    expect(nestWaves(6, 6)).toBe(1);
    expect(nestWaves(3, 6)).toBeCloseTo(0.8);
    expect(nestWaves(0, 6)).toBeCloseTo(0.6);
    const count = (waves: number) => {
      const s = new Spawner(createRng(1), 360, 5);
      s.waves = waves;
      let n = 0;
      for (let t = 0; t < 300; t++) n += s.update(1000, t, 0).length;
      return n;
    };
    expect(count(0.6) / count(1)).toBeCloseTo(0.6, 1);
  });
});

describe('Brut', () => {
  it('beginnt mit einem Schwärmer und wächst bis 3', () => {
    expect([0, 74, 75, 150, 900].map(nestBrood)).toEqual([1, 1, 2, 3, 3]);
  });
});

describe('Urmutter', () => {
  it('trinkt sich höchstens auf den Anfang des letzten Abschnitts hoch', () => {
    const c = new MutterCycle();
    c.hit(0.5);
    expect(c.drinkCap).toBe(1);
    c.nestGone();
    c.hit(0.2);
    expect(c.drinkCap).toBeCloseTo(2 / 3);
  });

  it('Abschnitt 1: Kugelring alle 2,6 s', () => {
    const e = play(new MutterCycle(), 10);
    expect(e.every((o) => o.ev === 'ring')).toBe(true);
    expect(Math.abs(e[1].at - e[0].at - U.ringEverySec)).toBeLessThan(0.11);
  });

  it('trinkt bei zwei Dritteln und einem Drittel, bis das Nest zerstört ist', () => {
    const c = new MutterCycle();
    expect(c.hit(0.7)).toBe(false);
    expect(c.floor).toBeCloseTo(2 / 3);
    expect(c.hit(0.6)).toBe(true);
    expect([c.mode, c.stage, c.stands]).toEqual(['trinkt', 1, true]);
    expect(play(c, 30)).toEqual([]);
    expect(c.hit(0)).toBe(false);
    c.nestGone();
    expect([c.mode, c.taken]).toEqual(['benommen', 2]);
    expect(play(c, U.dazeSec + 0.1)[0].ev).toBe('erholt');
    expect(c.taken).toBe(1);
    expect(c.hit(0.5)).toBe(false);
    expect(c.hit(0.1)).toBe(true);
    c.nestGone();
    // im letzten Abschnitt stirbt sie
    expect(c.floor).toBe(0);
    expect(c.hit(0)).toBe(false);
  });

  it('auch benommen beendet ein starker Treffer den Abschnitt', () => {
    const c = new MutterCycle();
    c.hit(0.5);
    c.nestGone();
    expect(c.hit(0.2)).toBe(true);
    expect([c.mode, c.dazed]).toEqual(['trinkt', 0]);
  });

  it('Abschnitt 2: zielt 1 s, dann kommt der Strahl', () => {
    const c = new MutterCycle();
    c.hit(0.5);
    c.nestGone();
    const e = play(c, 15).filter((o) => o.ev !== 'erholt');
    expect(e.slice(0, 4).map((o) => o.ev)).toEqual(['zielen', 'strahl', 'zielen', 'strahl']);
    expect(Math.abs(e[1].at - e[0].at - U.beamAimSec)).toBeLessThan(0.11);
  });

  it('Abschnitt 3: gräbt, warnt 1 s, bricht aus und schießt oben einen Ring', () => {
    const c = new MutterCycle();
    c.hit(0.5); c.nestGone(); c.hit(0.2); c.nestGone();
    const e = play(c, 25).filter((o) => o.ev !== 'erholt').map((o) => o.ev);
    const i = e.indexOf('abtauchen');
    expect(e.slice(i, i + 5)).toEqual(['abtauchen', 'warnen', 'ausbruch', 'ring', 'abtauchen']);
  });

  it('kommt sie nicht an, taucht sie nach spätestens 6 s auf', () => {
    const c = new MutterCycle();
    c.stage = 2;
    const e = play(c, 15, false);
    const down = e.find((o) => o.ev === 'abtauchen')!, warn = e.find((o) => o.ev === 'warnen')!;
    expect(Math.abs(warn.at - down.at - U.digMaxSec)).toBeLessThan(0.11);
  });
});
