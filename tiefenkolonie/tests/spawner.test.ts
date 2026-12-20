import { waveAt, Spawner } from '../src/logic/spawner';
import { createRng } from '../src/logic/rng';

test('waveAt am Anfang und am Ende', () => {
  expect(waveAt(0, 600)).toEqual({ intervalMs: 1200, perSpawn: 3, spuckerChance: 0 });
  expect(waveAt(600, 600).intervalMs).toBe(400);
  expect(waveAt(600, 600).perSpawn).toBe(10);
  expect(waveAt(600, 600).spuckerChance).toBeCloseTo(0.35);
  expect(waveAt(900, 600).intervalMs).toBe(400);
});

test('genau ein Boss, erst nach Ablauf der Zeit', () => {
  const s = new Spawner(createRng(2), 600);
  let bosses = 0, t = 0, bossAt = -1;
  while (t < 620) {
    t += 0.016;
    const out = s.update(16, t, 0);
    for (const k of out) if (k === 'boss') { bosses++; bossAt = t; }
  }
  expect(bosses).toBe(1);
  expect(bossAt).toBeGreaterThanOrEqual(600);
});

test('Gegner-Limit wird eingehalten', () => {
  const s = new Spawner(createRng(3), 600);
  expect(s.update(5000, 300, 295).length).toBeLessThanOrEqual(5);
  const s2 = new Spawner(createRng(3), 600);
  expect(s2.update(5000, 300, 300)).toEqual([]);
});

test('vor 30 % der Zeit keine Spucker', () => {
  const s = new Spawner(createRng(4), 600);
  let t = 0;
  while (t < 179) {
    t += 0.016;
    expect(s.update(16, t, 0)).not.toContain('spucker');
  }
});

test('später kommen Spucker', () => {
  const s = new Spawner(createRng(4), 600);
  const out = s.update(60000, 550, 0);
  expect(out).toContain('spucker');
  expect(out).toContain('schwaermer');
});
