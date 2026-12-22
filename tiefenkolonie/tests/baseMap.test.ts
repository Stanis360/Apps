import { describe, it, expect } from 'vitest';
import { createBaseMap, isBuildable, oreAt, zoneAt, BASE_W, BASE_H, ZONES } from '../src/logic/baseMap';

describe('Basiskarte', () => {
  const m = createBaseMap();
  it('ist 112 × 72 Felder groß, die alte Basis liegt unverändert bei 0 … 63 × 0 … 39', () => {
    expect([BASE_W, BASE_H]).toEqual([112, 72]);
    expect([m.w, m.h, m.x0, m.y0]).toEqual([112, 72, -24, -16]);
    expect(m.ore.length).toBe(112 * 72);
  });
  it('nur der äußere Rand ist Fels', () => {
    expect(isBuildable(m, -24, 5)).toBe(false);
    expect(isBuildable(m, 87, 5)).toBe(false);
    expect(isBuildable(m, 5, -16)).toBe(false);
    expect(isBuildable(m, 5, 55)).toBe(false);
    expect(isBuildable(m, -23, -15)).toBe(true);
    expect(isBuildable(m, 86, 54)).toBe(true);
    expect(isBuildable(m, 0, 0)).toBe(true); // früher Randfels, jetzt Kernfläche
    expect(isBuildable(m, 200, 1)).toBe(false);
  });
  it('alte Erzfelder an festen Stellen, neue in den Gebieten', () => {
    expect(oreAt(m, 22, 9)).toBe('eisen');
    expect(oreAt(m, 26, 13)).toBe('eisen');
    expect(oreAt(m, 27, 13)).toBe(null);
    expect(oreAt(m, 38, 25)).toBe('eisen');
    expect(oreAt(m, 38, 9)).toBe('kupfer');
    expect(oreAt(m, 26, -12)).toBe('eisen'); // Nord
    expect(oreAt(m, 46, 42)).toBe('kupfer'); // Süd
    expect(oreAt(m, -18, -11)).toBe('kupfer'); // Nordwest
    expect(oreAt(m, 76, 44)).toBe('eisen'); // Südost
    expect(oreAt(m, -15, 17)).toBe('kohle'); // West
    expect(m.ore.filter((o) => o !== null).length).toBe(75 + 36 + 36 + 16 + 16 + 36 + 2 * 36);
  });
  it('Aufzug und Start-Lager bleiben', () => {
    expect(m.elevator).toEqual({ x: 31, y: 19, w: 2, h: 2 });
    expect(m.startLager).toEqual({ x: 28, y: 19 });
  });
  it('8 Gebiete rund um die Kernfläche; Kern und Fels gehören zu keinem', () => {
    expect(ZONES.map((z) => z.id)).toEqual(['nord', 'sued', 'west', 'ost', 'nordwest', 'nordost', 'suedwest', 'suedost']);
    expect(zoneAt(m, 10, 10)).toBeNull();
    expect(zoneAt(m, 0, -1)?.id).toBe('nord');
    expect(zoneAt(m, 63, 40)?.id).toBe('sued');
    expect(zoneAt(m, -1, 39)?.id).toBe('west');
    expect(zoneAt(m, 64, 0)?.id).toBe('ost');
    expect(zoneAt(m, -1, -1)?.id).toBe('nordwest');
    expect(zoneAt(m, 86, -15)?.id).toBe('nordost');
    expect(zoneAt(m, -23, 54)?.id).toBe('suedwest');
    expect(zoneAt(m, 64, 40)?.id).toBe('suedost');
    expect(zoneAt(m, -24, 0)).toBeNull();
    // jedes bebaubare Feld außerhalb des Kerns liegt in genau einem Gebiet
    let outside = 0;
    for (let y = m.y0; y < m.y0 + m.h; y++) for (let x = m.x0; x < m.x0 + m.w; x++) {
      const inCore = x >= 0 && x < 64 && y >= 0 && y < 40;
      if (isBuildable(m, x, y) && !inCore) {
        outside++;
        expect(ZONES.filter((z) => x >= z.rect.x && x < z.rect.x + z.rect.w && y >= z.rect.y && y < z.rect.y + z.rect.h).length).toBe(1);
      }
    }
    expect(outside).toBe(110 * 70 - 64 * 40);
  });
  it('Preise: Seiten Kristallerz, Ecken Leuchterz; Ecken brauchen eine angrenzende Seite', () => {
    const z = Object.fromEntries(ZONES.map((q) => [q.id, q]));
    expect(z.nord.cost).toEqual({ item: 'kristallerz', n: 60 });
    expect(z.west.cost).toEqual({ item: 'kristallerz', n: 100 });
    expect(z.nordwest.cost).toEqual({ item: 'leuchterz', n: 20 });
    expect(z.suedost.cost).toEqual({ item: 'leuchterz', n: 30 });
    expect(z.nord.needs).toEqual([]);
    expect(z.nordwest.needs).toEqual(['nord', 'west']);
    expect(z.suedost.needs).toEqual(['sued', 'ost']);
  });
});
