import { describe, it, expect } from 'vitest';
import { Dash } from '../src/logic/dash';
import { BALANCE } from '../src/logic/balance';

describe('Dash', () => {
  it('Werte laut Konzept', () => {
    expect(BALANCE.dash).toEqual({ cooldownMs: 6000, durationMs: 150, distance: 170 });
  });
  it('startet in Laufrichtung, ist kurz aktiv und dann 6 s gesperrt', () => {
    const d = new Dash(6000, 150);
    expect(d.ready).toBe(true);
    expect(d.tryStart(3, 4)).toBe(true);
    expect(d.dir.x).toBeCloseTo(0.6);
    expect(d.dir.y).toBeCloseTo(0.8);
    expect(d.active).toBe(true);
    expect(d.ready).toBe(false);
    expect(d.tryStart(1, 0)).toBe(false);
    d.update(150);
    expect(d.active).toBe(false);
    d.update(5800);
    expect(d.ready).toBe(false);
    expect(d.readyFrac).toBeCloseTo(5950 / 6000);
    d.update(50);
    expect(d.ready).toBe(true);
    expect(d.readyFrac).toBe(1);
  });
  it('im Stillstand gilt die zuletzt gelaufene Richtung, anfangs rechts', () => {
    const d = new Dash(6000, 150);
    d.tryStart(0, 0);
    expect(d.dir).toEqual({ x: 1, y: 0 });
    const e = new Dash(6000, 150);
    e.remember(0, -2);
    e.remember(0, 0);
    e.tryStart(0, 0);
    expect(e.dir.x).toBeCloseTo(0);
    expect(e.dir.y).toBeCloseTo(-1);
  });
});
