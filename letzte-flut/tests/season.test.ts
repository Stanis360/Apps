import { afterEach, describe, expect, it } from 'vitest';
import { ACHIEVEMENTS } from '../src/logic/achievements';
import { isFestive, season } from '../src/logic/season';

afterEach(() => { season.festive = false; });

describe('Weihnachten', () => {
  it('dauert vom 20. bis zum 27. Dezember', () => {
    expect(isFestive(new Date(2026, 11, 19))).toBe(false);
    expect(isFestive(new Date(2026, 11, 20))).toBe(true);
    expect(isFestive(new Date(2026, 11, 27, 23))).toBe(true);
    expect(isFestive(new Date(2026, 11, 28))).toBe(false);
    expect(isFestive(new Date(2026, 6, 24))).toBe(false);
  });
  it('die Mütze gibt es nur in dieser Zeit', () => {
    const a = ACHIEVEMENTS.find((q) => q.id === 'xmas')!, m = { g: { kills: 1 } } as never;
    expect(a.done(m)).toBe(false);
    season.festive = true;
    expect(a.done(m)).toBe(true);
  });
});
