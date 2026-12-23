import { expect, test } from 'vitest';
import { newGame } from '../src/logic/state';
import { boatX, flying, startVoyage, stepVoyage, thingY, unload, type Voyage, type VoyageEvent } from '../src/logic/voyage';

const IDLE = { dx: 0, dy: 0, jump: false };
const empty = (): Voyage => ({ ...startVoyage(1, 'jungle', 1, 0), things: [] });
const run = (v: Voyage, seconds: number, input = IDLE) => { const out: VoyageEvent[] = []; for (let t = 0; t < seconds; t += 1 / 60) out.push(...stepVoyage(v, input, 1 / 60)); return out; };

test('Ohne Hindernisse kommt das Boot in unter einer Minute an', () => {
  const v = empty();
  run(v, 50);
  expect(v.phase).toBe('done');
  expect(v.time).toBeLessThan(45);
});

test('Kisten landen in der Beute und dann in den Taschen', () => {
  const v = empty();
  v.things = [{ id: 1, kind: 'crate', x: 5, y: 0, r: 0.5 }, { id: 2, kind: 'chest', x: 8, y: 0, r: 0.6 }];
  expect(run(v, 3).filter((e) => e.type === 'loot').length).toBe(2);
  const { game } = newGame(1, 3);
  unload(v, game);
  expect(game.items.nut).toBe(1);
  expect(game.voyage).toEqual({ hits: 0, crates: 2 });
});

test('Springen hilft gegen Liegestühle, aber nicht gegen Felsen', () => {
  for (const [kind, hits] of [['chair', 0], ['rock', 1]] as const) {
    const v = empty();
    v.things = [{ id: 1, kind, x: 6, y: 0, r: 0.6 }];
    while (boatX(v) < 3.6) stepVoyage(v, IDLE, 1 / 60);
    stepVoyage(v, { ...IDLE, jump: true }, 1 / 60);
    expect(flying(v)).toBe(true);
    run(v, 1);
    expect(v.hits).toBe(hits);
  }
});

test('Drei Treffer: Die Beute ist weg, angekommen wird trotzdem', () => {
  const v = empty();
  v.loot = { wood: 9 };
  v.things = [0, 1, 2].map((i) => ({ id: i + 1, kind: 'rock' as const, x: 8 + i * 12, y: 0, r: 3 }));
  const events = run(v, 12);
  expect(events.at(-1)).toEqual({ type: 'arrive', ok: false });
  expect([v.phase, v.loot]).toEqual(['wrecked', {}]);
});

/** Einfacher Steuermann: schaut voraus und nimmt die freieste Bahn. */
function pilot(v: Voyage) {
  const x = boatX(v);
  let best = 0, score = -Infinity;
  for (let y = -4.2; y <= 4.2; y += 0.3) {
    let s = -Math.abs(y - v.y) * 0.25;
    for (const t of v.things) {
      const d = t.x - x;
      if (t.gone || d < -0.8 || d > 9) continue;
      const ty = thingY(t, v.time + d / 6.8), gap = Math.abs(ty - y);
      if (t.kind === 'crate' || t.kind === 'chest') { if (gap < 0.9) s += 1.2 - d * 0.08; } else if (gap < t.r + 0.75) s -= 9 - d * 0.6;
    }
    if (s > score) { score = s; best = y; }
  }
  return { dx: 0, dy: Math.abs(best - v.y) < 0.12 ? 0 : Math.sign(best - v.y), jump: v.things.some((t) => !t.gone && t.kind !== 'crate' && t.kind !== 'chest' && t.x - x > 0.5 && t.x - x < 2.2 && Math.abs(thingY(t, v.time) - v.y) < t.r + 0.5) };
}
test('Ein mittelmäßiger Steuermann bringt meistens Beute heim', () => {
  let safe = 0, crates = 0;
  const looks = ['jungle', 'volcano', 'glow', 'beach'] as const;
  for (let i = 0; i < 20; i++) {
    const v = startVoyage(1, looks[i % 4], i * 31 + 5, i % 5);
    for (let n = 0, input = IDLE; v.phase === 'sailing'; n++) { if (n % 4 === 0) input = pilot(v); stepVoyage(v, input, 1 / 60); }
    if (v.phase === 'done') safe++;
    crates += v.crates / v.total;
  }
  expect(safe).toBeGreaterThan(12);
  expect(crates / 20).toBeGreaterThan(0.4);
}, 30000);
