import { BALANCE } from '../src/logic/balance';
import { checkCave, generateCave } from '../src/logic/caveGen';
import { isFloor, isOpen, TILE } from '../src/logic/cave';
import { depthBosses } from '../src/logic/endless';
import { segmentClear, shotClear } from '../src/logic/flowfield';
import { geyserWarns, isLava, makeGeysers, stepGeyser, WormCycle } from '../src/logic/glut';
import { BOSS_LAYER, enemyStats, isBossKind, LAYERS } from '../src/logic/layers';
import { createRng } from '../src/logic/rng';
import { emptyProgress, isLayerUnlocked } from '../src/logic/skills';
import { Spawner } from '../src/logic/spawner';

const P = LAYERS[3].cave;

test('Glutkammern: 100 Seeds fair, mit Lava und allen Geysiren, keine Ersatzhöhle', () => {
  let lava = 0;
  for (let seed = 0; seed < 100; seed++) {
    const m = generateCave(P, seed * 101);
    expect(checkCave(m, P)).toBeNull();
    expect(m.geysers).toHaveLength(P.geysers!);
    for (const g of m.geysers!) expect(isFloor(m, g.x, g.y)).toBe(true);
    lava += m.tiles.flat().filter((t) => t === 'lava').length;
  }
  expect(lava / 100).toBeGreaterThan(70);
}, 60000);

test('gleicher Seed, gleiche Höhle; Schicht 1 und 2 haben keine Lava', () => {
  expect(generateCave(P, 7)).toEqual(generateCave(P, 7));
  for (const l of [1, 2] as const) {
    const m = generateCave(LAYERS[l].cave, 7);
    expect(m.tiles.flat()).not.toContain('lava');
    expect(m.geysers).toBeUndefined();
  }
});

test('Lava: Gegner laufen herum, Schüsse gehen drüber', () => {
  const m = generateCave(P, 3);
  let y = 0, x = -1;
  for (y = 0; y < m.height && x < 0; y++) x = m.tiles[y].indexOf('lava');
  y--;
  const px = (x + 0.5) * TILE, py = (y + 0.5) * TILE;
  expect(isLava(m, px, py)).toBe(true);
  expect([isFloor(m, x, y), isOpen(m, x, y)]).toEqual([false, true]);
  const a = { x: px - TILE * 1.4, y: py }, b = { x: px, y: py };
  expect(segmentClear(m, a, b, 4)).toBe(false);
  expect(shotClear(m, a, b, 4)).toBe(true);
});

test('Geysir: warnt 1 s, bricht alle 7 s aus, Start versetzt', () => {
  const g = { x: 0, y: 0, left: 7 };
  let bursts = 0, warned = 0;
  for (let i = 0; i < 2100; i++) { if (geyserWarns(g)) warned++; if (stepGeyser(g, 0.01)) bursts++; }
  expect(bursts).toBeGreaterThanOrEqual(2);
  expect(warned / 100 / 3).toBeCloseTo(1, 1);
  const all = makeGeysers(generateCave(P, 1), createRng(1));
  expect(new Set(all.map((o) => o.left)).size).toBe(all.length);
  expect(Math.min(...all.map((o) => o.left))).toBeGreaterThan(BALANCE.geysir.warnSec);
});

test('Glutwurm: graben, warnen, ausbrechen, spucken, abtauchen', () => {
  const w = new WormCycle(), ev: string[] = [];
  for (let i = 0; i < 80; i++) { const e = w.update(0.1, true); if (e) ev.push(e); }
  expect(ev).toEqual(['warnen', 'ausbruch', 'spucken', 'spucken', 'spucken', 'abtauchen']);
});

test('Glutwurm: gräbt höchstens 6 s hinterher; benommen spuckt er nicht', () => {
  const w = new WormCycle();
  let t = 0;
  while (w.phase === 'graben') { w.update(0.1, false); t += 0.1; }
  expect(t).toBeCloseTo(BALANCE.glutwurm.digMaxSec, 0);
  while (w.phase === 'warnen') w.update(0.1, false);
  w.daze();
  for (let i = 0; i < 28; i++) expect(w.update(0.1, false)).toBeNull();
  expect(w.dazed).toBe(true);
  for (let i = 0; i < 4; i++) w.update(0.1, false);
  expect(w.dazed).toBe(false);
  expect(w.phase).toBe('oben');
});

test('Schicht 3: frei nach der Königin, eigene Gegner, eigener Boss', () => {
  const p = emptyProgress();
  p.bossesBeaten = [1];
  expect(isLayerUnlocked(p, 3)).toBe(false);
  p.bossesBeaten.push(2);
  expect(isLayerUnlocked(p, 3)).toBe(true);
  expect(isBossKind('glutwurm')).toBe(true);
  expect(isBossKind('springer')).toBe(false);
  expect(BOSS_LAYER.glutwurm).toBe(3);
  expect(enemyStats('glutwurm', 3).hp).toBe(17500);
  expect(depthBosses(3, 5)).toEqual(['glutwurm', 'koenigin']);
  const s = new Spawner(createRng(5), 360, 3), n: Record<string, number> = {};
  for (let t = 200; t < 300; t += 0.1) for (const k of s.update(100, t, 0)) n[k] = (n[k] ?? 0) + 1;
  const all = Object.values(n).reduce((a, b) => a + b, 0);
  expect(n.glutkaefer / all).toBeCloseTo(0.12, 1);
  expect(n.springer / all).toBeCloseTo(0.1, 1);
  expect(n.panzerkaefer).toBeUndefined();
  expect(s.update(16, 360, 0)).toContain('glutwurm');
});
