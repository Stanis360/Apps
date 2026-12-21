import { describe, it, expect } from 'vitest';
import { createBaseMap, isBuildable, oreAt, BASE_W, BASE_H } from '../src/logic/baseMap';

describe('Basiskarte', () => {
  const m = createBaseMap();
  it('ist 64 × 40 Felder groß', () => {
    expect([BASE_W, BASE_H]).toEqual([64, 40]);
    expect([m.w, m.h]).toEqual([64, 40]);
    expect(m.ore.length).toBe(64 * 40);
  });
  it('Rand ist Fels, innen bebaubar', () => {
    expect(isBuildable(m, 0, 5)).toBe(false);
    expect(isBuildable(m, 63, 5)).toBe(false);
    expect(isBuildable(m, 5, 0)).toBe(false);
    expect(isBuildable(m, 5, 39)).toBe(false);
    expect(isBuildable(m, 1, 1)).toBe(true);
    expect(isBuildable(m, -1, 1)).toBe(false);
    expect(isBuildable(m, 70, 1)).toBe(false);
  });
  it('Erzfelder liegen an festen Stellen', () => {
    expect(oreAt(m, 22, 9)).toBe('eisen');
    expect(oreAt(m, 26, 13)).toBe('eisen');
    expect(oreAt(m, 27, 13)).toBe(null);
    expect(oreAt(m, 21, 9)).toBe(null);
    expect(oreAt(m, 38, 25)).toBe('eisen');
    expect(oreAt(m, 42, 29)).toBe('eisen');
    expect(oreAt(m, 38, 9)).toBe('kupfer');
    expect(oreAt(m, 42, 13)).toBe('kupfer');
    expect(oreAt(m, 10, 30)).toBe(null);
    const count = m.ore.filter((o) => o !== null).length;
    expect(count).toBe(75);
  });
  it('Aufzug und Start-Lager', () => {
    expect(m.elevator).toEqual({ x: 31, y: 19, w: 2, h: 2 });
    expect(m.startLager).toEqual({ x: 28, y: 19 });
  });
});
