import { beforeEach, expect, test } from 'vitest';
import { BOSS, DAMAGE, PLAYER } from '../src/logic/balance';
import { place, placeProblem } from '../src/logic/actions';
import { nextTrip, startTrip } from '../src/logic/endless';
import { ISLANDS, waveOf } from '../src/logic/islands';
import { choosePerk, rollOffer } from '../src/logic/perks';
import { keepPlans, loadGame, loadProfile, saveGame, saveProfile } from '../src/logic/save';
import { dashWait, IDLE, shielded, update } from '../src/logic/sim';
import { mapChanged, newGame, type Crab, type Game, type GameEvent, type World } from '../src/logic/state';

let g: Game, w: World;
const run = (seconds: number, input = IDLE) => {
  const events: GameEvent[] = [];
  for (let t = 0; t < seconds - 1e-6; t += 0.05) events.push(...update(g, w, input, 0.05));
  return events;
};
const beast = (kind: Crab['kind'], x: number, y: number, hp = 500): Crab => ({ id: g.nextId++, kind, x, y, hp, max: hp, biteAt: 0, angle: 0, hurtAt: -9, leaving: false });
const store = () => { const m = new Map<string, string>(); return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) } as unknown as Storage; };
beforeEach(() => {
  ({ game: g, world: w } = newGame(0, 42));
  g.objects = [];
  mapChanged(w);
  g.player.x = 40.5; g.player.y = 40.5; g.player.hunger = 100;
  Object.assign(g.items, { wood: 200, stone: 200, fiber: 200 });
});

test('die Ausweichrolle ist schneller als Laufen, hat eine Pause und schützt vor Treffern', () => {
  g.time = 5;
  const x = g.player.x;
  expect(run(0.05, { ...IDLE, dx: 1, dash: true }).some((e) => e.type === 'dash')).toBe(true);
  g.crabs = [beast('crab', g.player.x + 0.5, g.player.y)];
  g.crabs[0].biteAt = 0;
  const health = g.player.health;
  run(PLAYER.dashSeconds - 0.06, { ...IDLE, dx: 1 });
  expect(g.player.x - x).toBeGreaterThan(PLAYER.speed * PLAYER.dashSeconds * 1.8);
  expect(g.player.health).toBeGreaterThanOrEqual(health);
  g.crabs = [];
  expect(run(0.3, { ...IDLE, dx: 1, dash: true }).some((e) => e.type === 'dash')).toBe(false);
  expect(run(dashWait(g), { ...IDLE, dx: 1, dash: true }).some((e) => e.type === 'dash')).toBe(true);
});

test('jeder dritte Treffer in Folge ist ein Rundumschlag', () => {
  g.time = 5; g.tools = ['spear'];
  g.crabs = [beast('boss', 41.6, 40.5)];
  g.crabs[0].castAt = 999;
  const hits = run(1.8, { ...IDLE, swing: true, aim: 0 }).filter((e) => e.type === 'hit' && e.amount) as { amount: number }[];
  expect(hits.length).toBeGreaterThanOrEqual(3);
  expect(hits[0].amount).toBe(DAMAGE.spear);
  expect(hits[2].amount).toBeCloseTo(DAMAGE.spear * DAMAGE.comboFactor, 0);
});

test('Souvenirs: drei verschiedene zur Wahl, und nur ein angebotenes lässt sich nehmen', () => {
  rollOffer(g);
  expect(new Set(g.offer).size).toBe(3);
  const [a] = g.offer!, other = (['gym', 'tape', 'fan', 'shell'] as const).find((p) => !g.offer!.includes(p))!;
  expect(choosePerk(g, other)).toBe(false);
  expect(choosePerk(g, a)).toBe(true);
  expect(g.perks).toEqual([a]);
  expect(g.offer).toBeUndefined();
  rollOffer(g);
  expect(g.offer).not.toContain(a);
});

test('am Morgen gibt es eine Wahl, und sie übersteht das Speichern', () => {
  const def = ISLANDS[0];
  g.time = def.daySeconds + def.nightSeconds - 0.1; g.spawned = 99; g.bossCame = true;
  expect(run(0.3).some((e) => e.type === 'offer')).toBe(true);
  const s = store();
  saveGame(s, g);
  expect(loadGame(s, 'story')!.game.offer).toEqual(g.offer);
});

test('der Boss kommt in seiner Nacht einmal, lässt Beute und beim ersten Mal den Bauplan da', () => {
  const def = ISLANDS[0], cycle = def.daySeconds + def.nightSeconds;
  g.spawned = 99;
  g.time = cycle * (def.waves.length - 1) + def.daySeconds + def.nightSeconds * 0.35;
  const seen = run(0.2);
  if (!seen.some((e) => e.type === 'boss')) { g.time -= cycle; run(0.2); }
  const boss = g.crabs.find((c) => c.kind === 'boss')!;
  expect(boss.max).toBe(BOSS.hpPerIsland[0]);
  boss.hp = 1; g.player.x = boss.x - 1; g.player.y = boss.y; g.offer = undefined;
  const events = run(0.6, { ...IDLE, swing: true, aim: 0 });
  expect(events).toContainEqual(expect.objectContaining({ type: 'bossDead', plan: true, look: 'beach' }));
  expect((g as Game).offer?.length).toBe(3);
  expect(keepPlans(g.plans)).toContain('turret');
  expect(run(1).some((e) => e.type === 'boss')).toBe(false);
});

test('der Boss am Strand trifft nur im Kreis', () => {
  g.time = ISLANDS[0].daySeconds + 2; g.spawned = 99; g.bossCame = true;
  const boss = beast('boss', 42.5, 40.5);
  g.crabs = [{ ...boss, castAt: 0 }];
  expect(run(0.1).some((e) => e.type === 'cast')).toBe(true);
  g.player.x = 40.5 - 4;
  const health = g.player.health;
  expect(run(BOSS.castSeconds + 0.1).some((e) => e.type === 'slam')).toBe(true);
  expect(g.player.health).toBeGreaterThanOrEqual(health);
});

test('die Kokoskanone braucht den Bauplan, schießt von selbst und ist auf vier begrenzt', () => {
  g.time = ISLANDS[0].daySeconds + 2; g.spawned = 99; g.bossCame = true;
  expect(place(g, w, 'turret', 42, 40)).toEqual([]);
  g.plans.push('turret');
  place(g, w, 'turret', 42, 40);
  g.crabs = [beast('crab', 46.5, 40.5, 30)];
  const events = run(2);
  expect(events.some((e) => e.type === 'shoot')).toBe(true);
  expect(events.some((e) => e.type === 'hit' && e.amount)).toBe(true);
  g.crabs = [];
  for (const y of [42, 44, 46]) { g.player.y = y - 1.5; place(g, w, 'turret', 42, y); }
  expect(g.buildings.length).toBe(4);
  g.player.y = 40.5;
  expect(placeProblem(g, w, 'turret', 40, 42)).toBe('many');
});

test('im Endlos-Urlaub reisen die Souvenirs mit, und alte Spielstände laden weiter', () => {
  const trip = startTrip(7, []);
  trip.game.perks = ['gym'];
  trip.game.phase = 'won';
  expect(nextTrip(trip.game, 9).game.perks).toEqual(['gym']);
  const s = store();
  const old = JSON.parse(JSON.stringify(g));
  for (const k of ['perks', 'bossCame']) delete old[k];
  for (const k of ['dashAt', 'dashTo', 'combo', 'lastHit']) delete old.player[k];
  saveGame(s, old);
  const back = loadGame(s, 'story')!;
  expect(back.game.perks).toEqual([]);
  update(back.game, back.world, { ...IDLE, dx: 1, dash: true }, 0.05);
  expect(Number.isFinite(back.game.player.x)).toBe(true);
  const p = loadProfile(s);
  p.bosses.push(1);
  saveProfile(s, p);
  expect(loadProfile(s).bosses).toEqual([1]);
});

test('das Haus des Einsiedlerkrebses hält von vorn stand, der dritte Treffer in Folge knackt es', () => {
  g.time = ISLANDS[0].daySeconds + 2; g.spawned = 99; g.bossCame = true; g.tools = ['spear'];
  g.crabs = [{ ...beast('hermit', 41.5, 40.5), angle: Math.PI }];
  const events = run(2, { ...IDLE, swing: true, aim: 0 }), hits = events.filter((e) => e.type === 'hit' && e.amount) as { amount: number; what: string }[];
  expect(hits[0]).toMatchObject({ what: 'stone', amount: Math.round(DAMAGE.spear * 0.2) });
  expect(events.some((e) => e.type === 'crack')).toBe(true);
  expect(hits[2]).toMatchObject({ what: 'crab', amount: Math.round(DAMAGE.spear * DAMAGE.comboFactor) });
});

test('ein Schlag von hinten trifft den Einsiedlerkrebs voll', () => {
  const c = { ...beast('hermit', 41.5, 40.5), angle: 0 };
  expect(shielded(c, 40.5, 40.5)).toBe(false);
  expect(shielded(c, 43, 40.5)).toBe(true);
  expect(shielded({ ...c, cracked: true }, 43, 40.5)).toBe(false);
});

test('Flitzkrabben kommen zu zweit, und in der Bossnacht kommen weniger Angreifer', () => {
  const def = ISLANDS[0];
  g.time = def.daySeconds * 2 + def.nightSeconds; g.bossCame = true;
  const kinds = new Map<string, number>();
  for (let i = 0; i < 900; i++) { g.crabs = []; g.player.health = 100; update(g, w, IDLE, 0.05); for (const c of g.crabs) kinds.set(c.kind, (kinds.get(c.kind) ?? 0) + 1); }
  expect(kinds.get('runner')! % 2).toBe(0);
  expect(kinds.get('hermit')).toBeGreaterThan(0);
  expect(waveOf(def, 1)).toBeLessThan(def.waves[1]);
  expect(waveOf(def, 2)).toBe(def.waves[2]);
});

test('eine Knallnuss trifft alle im Umkreis, knackt Häuser und schont Spieler und Bauten', () => {
  g.time = 5;
  g.items.nut = 1;
  place(g, w, 'palisade', 44, 41);
  g.crabs = [beast('crab', 44, 40.5), beast('hermit', 45, 40.5), beast('crab', 52, 40.5)];
  const hp = g.buildings[0].hp, events = [...run(0.05, { ...IDLE, toss: { x: 44.5, y: 40.5 } }), ...run(0.7)];
  expect(events.filter((e) => e.type === 'bang')).toHaveLength(1);
  expect(g.items.nut).toBe(0);
  expect(g.crabs.map((c) => c.hp < c.max!)).toEqual([true, true, false]);
  expect(g.crabs[1].cracked).toBe(true);
  expect(g.buildings[0].hp).toBe(hp);
  expect(run(1, { ...IDLE, toss: { x: 44.5, y: 40.5 } }).some((e) => e.type === 'toss')).toBe(false);
});

test('Knapp ausgewichen: kein Schaden, und der nächste Schlag trifft doppelt', () => {
  const { game, world } = newGame(0, 5), p = game.player;
  const c = (id: number, hp: number) => ({ id, kind: 'crab' as const, x: p.x + 0.7, y: p.y, hp, biteAt: 0, angle: 0, hurtAt: -9, leaving: false });
  game.time = ISLANDS[0].daySeconds + 5;
  game.crabs = [c(1, 500)];
  p.dashAt = game.time;
  const events = update(game, world, IDLE, 0.02);
  expect(events.some((e) => e.type === 'dodge')).toBe(true);
  expect([p.health, game.dodges]).toEqual([100, 1]);
  // Dieselbe Rolle zählt nur einmal.
  game.crabs[0].biteAt = 0;
  expect(update(game, world, IDLE, 0.02).some((e) => e.type === 'dodge')).toBe(false);
  for (const factor of [2, 1]) {
    game.crabs = [c(2, 500)];
    game.crabs[0].x = p.x + 0.8; game.crabs[0].y = p.y; game.crabs[0].biteAt = 1e9;
    p.swingAt = -9; p.combo = 0;
    update(game, world, { ...IDLE, swing: true, aim: 0 }, 0.02);
    expect(500 - game.crabs[0].hp).toBe(DAMAGE.fist * factor);
  }
});

test('Der erste Schlag aus der Rolle ist ein weiter Stoß, der zweite wieder normal', () => {
  g.time = 5; g.tools = ['spear'];
  const far = 40.5 + DAMAGE.spearReach + 1.1;
  g.crabs = [beast('crab', far, 40.5)];
  g.crabs[0].biteAt = 1e9;
  expect(run(0.05, { ...IDLE, swing: true, aim: 0 }).some((e) => e.type === 'hit')).toBe(false);
  g.time = 7; g.player.dashAt = g.time - 0.25; g.crabs[0].x = far; g.crabs[0].y = 40.5;
  expect(run(0.05, { ...IDLE, swing: true, aim: 0 })).toContainEqual(expect.objectContaining({ type: 'swing', lunge: true }));
  expect(500 - g.crabs[0].hp).toBeCloseTo(DAMAGE.spear * PLAYER.lungeFactor);
  g.time += 0.15; g.player.swingAt = -9; g.player.combo = 0; g.crabs[0].x = 41.5; g.crabs[0].y = 40.5; g.crabs[0].hp = 500;
  run(0.05, { ...IDLE, swing: true, aim: 0 });
  expect(500 - g.crabs[0].hp).toBeCloseTo(DAMAGE.spear);
});

test('Unter halben Lebenspunkten wird der Boss einmal wütend und ruft Helfer', () => {
  g.time = ISLANDS[0].daySeconds + 2; g.spawned = 99; g.bossCame = true;
  g.crabs = [{ ...beast('boss', 47, 40.5), hp: 240, castAt: 1e9 }];
  g.player.health = 100;
  const events = run(0.6);
  expect(events.filter((e) => e.type === 'rage')).toHaveLength(1);
  expect(g.crabs.filter((c) => c.kind === 'runner').length).toBeGreaterThan(0);
  expect(g.crabs[0].castAt).toBeLessThan(g.time + 2);
});
