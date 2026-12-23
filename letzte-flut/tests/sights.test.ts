import { expect, test } from 'vitest';
import { stampsFor } from '../src/logic/bonus';
import { startMission } from '../src/logic/missions';
import { IDLE, update } from '../src/logic/sim';
import { SIGHTS } from '../src/logic/sights';
import { newGame, type GameEvent } from '../src/logic/state';

test('Jede Insel hat ihre fünf Sehenswürdigkeiten auf eigenen, freien Feldern', () => {
  for (const [i, look] of (['beach', 'jungle', 'volcano', 'glow'] as const).entries()) for (let seed = 1; seed < 25; seed++) {
    const { game: g } = newGame(i, seed), found = g.objects.filter((o) => o.kind === 'sight');
    expect(found.map((o) => o.sight).sort()).toEqual([...SIGHTS[look]].sort());
    for (const s of found) expect(g.objects.filter((o) => o.tx === s.tx && o.ty === s.ty)).toHaveLength(1);
    expect(new Set(g.objects.map((o) => o.id)).size).toBe(g.objects.length);
  }
});

test('Wer nah herangeht, fotografiert jede genau einmal. Alle fünf bringen ein Souvenir und Stempel', () => {
  const { game: g, world: w } = newGame(0, 42), events: GameEvent[] = [];
  for (const s of g.objects.filter((o) => o.kind === 'sight')) for (let i = 0; i < 2; i++) {
    g.player.x = s.tx + 0.5; g.player.y = s.ty + 1.6;
    events.push(...update(g, w, IDLE, 0.02));
  }
  const shots = events.filter((e) => e.type === 'photo');
  expect(shots.map((e) => [e.count, e.all])).toEqual([[1, false], [2, false], [3, false], [4, false], [5, true]]);
  expect(g.offer).toHaveLength(3);
  expect(stampsFor(g)).toContainEqual(['photos', 5]);
});

test('In Missionen gibt es keine', () => {
  expect(startMission('light', 0).game.objects.some((o) => o.kind === 'sight')).toBe(false);
});
