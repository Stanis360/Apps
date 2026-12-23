import { expect, test } from 'vitest';
import { crowdOf, DANCE, dancing, EVENING, eveningOf, EVENINGS, VIP_LOOT, type EveningKind } from '../src/logic/evening';
import { bossOn, ISLANDS, waveOf } from '../src/logic/islands';
import { startMission } from '../src/logic/missions';
import { weatherOf } from '../src/logic/weather';
import { IDLE, statsOf, update } from '../src/logic/sim';
import { newGame, type Crab } from '../src/logic/state';

/** Spiel in der gewünschten Nacht, mitten im Motto. */
function nightWith(kind: EveningKind) {
  for (let seed = 1; seed < 400; seed++) for (let day = 0; day < 3; day++) {
    const run = newGame(1, seed);
    if (eveningOf(run.game, day) !== kind) continue;
    const def = ISLANDS[1];
    run.game.time = day * (def.daySeconds + def.nightSeconds) + def.daySeconds + 0.5;
    return { ...run, day };
  }
  throw new Error('kein Motto gefunden');
}

test('Mottos kommen alle vor, aber nie bei Boss, Mission oder in der ersten Strandnacht', () => {
  const seen = new Set<string>();
  for (let seed = 1; seed < 200; seed++) for (const island of [0, 1, 2, 3]) for (let day = 0; day < ISLANDS[island].waves.length; day++) {
    const g = { seed, islandIndex: island }, kind = eveningOf(g, day);
    if (bossOn(ISLANDS[island], day) || (island === 0 && day === 0)) expect(kind).toBeNull();
    if (kind) seen.add(kind);
    if (kind === 'moon') expect(weatherOf(g, day, true)).toBe('clear');
  }
  expect(seen.size).toBe(EVENINGS.length);
  expect(eveningOf(startMission('frogs', 1).game, 1)).toBeNull();
});

test('Happy Hour bringt mehr und schwächere, die VIP-Nacht wenige und zähe Angreifer', () => {
  for (const kind of ['happy', 'vip'] as const) {
    const { game, world, day } = nightWith(kind);
    expect(crowdOf(game, day)).toBe(Math.round(waveOf(ISLANDS[1], day) * EVENING[kind].count));
    for (let i = 0; i < 400 && !game.crabs.length; i++) update(game, world, IDLE, 0.05);
    const c = game.crabs[0];
    expect(c.hp).toBe(Math.round(statsOf(c.kind).hp * EVENING[kind].hp));
    expect(!!c.vip).toBe(kind === 'vip');
  }
});

test('Stammgäste lassen Material da', () => {
  const { game, world } = nightWith('vip'), p = game.player;
  game.crabs.push({ id: 1, kind: 'crab', x: p.x + 0.8, y: p.y, hp: 1, max: 64, vip: true, biteAt: 99999, angle: 0, hurtAt: -9, leaving: false });
  const wood = game.items.wood;
  update(game, world, { ...IDLE, swing: true, aim: 0 }, 0.02);
  expect(game.items.wood).toBe(wood + VIP_LOOT.wood!);
});

test('Beim Tanzen laufen und beißen Angreifer nicht', () => {
  const { game, world } = nightWith('disco'), p = game.player;
  game.time = Math.ceil(game.time / DANCE.every) * DANCE.every + 0.1;
  const c: Crab = { id: 1, kind: 'crab', x: p.x + 0.5, y: p.y, hp: 32, biteAt: 0, angle: 0, hurtAt: -9, leaving: false };
  game.crabs = [c];
  while (dancing(game.time + 0.05)) update(game, world, IDLE, 0.05);
  expect(p.health).toBe(100);
  expect(c.x).toBeCloseTo(p.x + 0.5, 1);
  for (let i = 0; i < 60; i++) update(game, world, IDLE, 0.05);
  expect(p.health).toBeLessThan(100);
});
