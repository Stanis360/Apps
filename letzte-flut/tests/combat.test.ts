import { beforeEach, expect, test } from 'vitest';
import { BOSS, DAMAGE, PLAYER } from '../src/logic/balance';
import { place, placeProblem } from '../src/logic/actions';
import { nextTrip, startTrip } from '../src/logic/endless';
import { ISLANDS } from '../src/logic/islands';
import { choosePerk, rollOffer } from '../src/logic/perks';
import { keepPlans, loadGame, loadProfile, saveGame, saveProfile } from '../src/logic/save';
import { dashWait, IDLE, update } from '../src/logic/sim';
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
  expect(events).toContainEqual(expect.objectContaining({ type: 'bossDead', plan: true }));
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
