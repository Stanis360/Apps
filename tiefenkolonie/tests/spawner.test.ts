import { waveAt, Spawner } from '../src/logic/spawner';
import { createRng } from '../src/logic/rng';

test('waveAt am Anfang und am Ende', () => {
  expect(waveAt(0, 600)).toEqual({ intervalMs: 1800, perSpawn: 2, spuckerChance: 0 });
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

import type { EnemyKind } from '../src/logic/spawner';
import { LAYERS } from '../src/logic/layers';

const simulate = (layer: 1 | 2, seed = 5) => {
  const s = new Spawner(createRng(seed), 360, layer);
  const kinds: { k: EnemyKind; t: number }[] = [];
  const swarms: number[] = [];
  for (let t = 0; t < 380; t += 0.05) {
    for (const k of s.update(50, t, 0)) kinds.push({ k, t });
    const n = s.swarmDue(50, t);
    if (n > 0) swarms.push(n);
  }
  return { kinds, swarms };
};

test('Schicht 1: keine Käfer, keine Schwärme, genau ein Brutmutter-Boss', () => {
  const { kinds, swarms } = simulate(1);
  expect(kinds.some((x) => x.k === 'panzerkaefer')).toBe(false);
  expect(swarms).toEqual([]);
  expect(kinds.filter((x) => x.k === 'boss').length).toBe(1);
  expect(kinds.some((x) => x.k === 'koenigin')).toBe(false);
});

test('Schicht 2: Käfer erst ab panzerFrom, eine Königin, Schwärme zu 5–8', () => {
  const { kinds, swarms } = simulate(2);
  const from = LAYERS[2].panzerFrom * 360;
  expect(kinds.some((x) => x.k === 'panzerkaefer' && x.t < from)).toBe(false);
  expect(kinds.some((x) => x.k === 'panzerkaefer')).toBe(true);
  expect(kinds.filter((x) => x.k === 'koenigin').length).toBe(1);
  expect(kinds.some((x) => x.k === 'boss')).toBe(false);
  expect(swarms.length).toBeGreaterThanOrEqual(12);
  for (const n of swarms) { expect(n).toBeGreaterThanOrEqual(5); expect(n).toBeLessThanOrEqual(8); }
});

test('Schicht 2 bringt etwa doppelt so viele Gegner', () => {
  const n1 = simulate(1).kinds.filter((x) => x.k !== 'boss').length;
  const n2 = simulate(2).kinds.filter((x) => x.k !== 'koenigin').length;
  expect(n2 / n1).toBeGreaterThanOrEqual(1.7);
  expect(n2 / n1).toBeLessThanOrEqual(2.3);
});

test('Limit je Schicht: voll heißt nur noch Boss', () => {
  const s = new Spawner(createRng(1), 360, 2);
  expect(s.update(5000, 100, LAYERS[2].maxAlive)).toEqual([]);
  expect(s.update(5000, 361, LAYERS[2].maxAlive)).toEqual(['koenigin']);
});

test('Schwarm wartet, solange das Gegnerlimit voll ist, und kommt danach', () => {
  const s = new Spawner(createRng(9), 360, 2);
  const full = LAYERS[2].maxAlive;
  let t = 0;
  for (; t < 60; t += 0.05) expect(s.swarmDue(50, t, full)).toBe(0);
  expect(s.swarmDue(50, t, full - 10)).toBeGreaterThanOrEqual(5);
});
