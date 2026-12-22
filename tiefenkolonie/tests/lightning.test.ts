import { boltDamage, boltInterval, hopRange, isSurge, jumpCount, strikesTwice, surgeEvery, traceChain, type Body, type Point } from '../src/logic/lightning';
import { classUnlockedBy, emptyPrestige, isClassUnlocked } from '../src/logic/prestige';
import { applySkills } from '../src/logic/skills';
import { baseStats, CLASSES } from '../src/logic/stats';
import { applyUpgrade, isCapped, type UpgradeId } from '../src/logic/upgrades';

const base = () => baseStats('blitzwerfer');
const withCards = (id: UpgradeId, n: number) => { let s = base(); for (let i = 0; i < n; i++) s = applyUpgrade(s, id); return s; };
const at = (x: number, y = 0): Body => ({ x, y, r: 10 });
const chain = (bodies: Body[], o: { rod?: Point; jumps?: number; sees?: (a: Point, b: Point) => boolean; dies?: boolean } = {}) => {
  const hits: number[] = [];
  const path = traceChain({ x: 0, y: 0 }, bodies, { range: 260, hop: 110, jumps: o.jumps ?? 3, rod: o.rod, sees: o.sees ?? (() => true) }, (b) => { hits.push(bodies.indexOf(b)); return !o.dies; });
  return { hits, path };
};

test('nur der Blitzwerfer hat den Kettenblitz: 95 Leben, 12 Schaden, jede Sekunde, 3 Sprünge', () => {
  expect(CLASSES.filter((c) => baseStats(c).lightning)).toEqual(['blitzwerfer']);
  const s = base();
  expect([s.maxHp, boltDamage(s, 1, 0), boltInterval(s), jumpCount(s), hopRange(s)]).toEqual([95, 12, 1, 3, 110]);
});

test('jeder Sprung macht 15 % mehr Schaden, mit Hochspannung mehr', () => {
  expect(boltDamage(base(), 1, 3)).toBeCloseTo(17.4);
  expect(boltDamage(withCards('hochspannung', 2), 1, 2)).toBeCloseTo(18);
  expect(boltDamage(withCards('schaden', 1), 1.5, 0)).toBeCloseTo(21.6);
});

test('springt vom Nächsten weiter, jeden nur einmal, höchstens drei Sprünge', () => {
  expect(chain([at(300), at(100), at(200), at(400), at(500)]).hits).toEqual([1, 2, 0, 3]);
  expect(chain([at(100), at(350)]).hits).toEqual([0]);
  expect(chain([at(400)])).toEqual({ hits: [], path: [] });
});

test('Wände halten den Blitz auf', () => {
  const sees = (_a: Point, b: Point) => b.x !== 200;
  expect(chain([at(100), at(200), at(180, 60)], { sees }).hits).toEqual([0, 2]);
});

test('über den Ableiter trifft er denselben Gegner mehrmals, ohne Ableiter nicht', () => {
  expect(chain([at(100)]).hits).toEqual([0]);
  const r = chain([at(100)], { rod: { x: 150, y: 0 } });
  expect(r.hits).toEqual([0, 0, 0, 0]);
  expect(r.path.length).toBe(1 + 4 + 3);
  expect(chain([at(100)], { rod: { x: 300, y: 0 } }).hits).toEqual([0]);
});

test('Ableiter: neue Gegner zuerst, Besiegte nie noch einmal', () => {
  expect(chain([at(100), at(250)], { rod: { x: 180, y: 0 } }).hits).toEqual([0, 1, 1, 1]);
  expect(chain([at(100)], { rod: { x: 150, y: 0 }, dies: true }).hits).toEqual([0]);
});

test('Karten: Sprünge enden bei 12, Weiter Funke, Volle Ladung', () => {
  expect([jumpCount(withCards('ueberspringen', 2)), jumpCount(withCards('ueberspringen', 20))]).toEqual([5, 12]);
  expect([isCapped('ueberspringen', withCards('ueberspringen', 8)), isCapped('ueberspringen', withCards('ueberspringen', 9))]).toEqual([false, true]);
  expect(hopRange(withCards('weiterFunke', 3))).toBeCloseTo(176);
  expect([0, 1, 2, 3].map((n) => surgeEvery(withCards('volleLadung', n)))).toEqual([0, 6, 5, 4]);
  expect([5, 6, 12].map((n) => isSurge(withCards('volleLadung', 1), n))).toEqual([false, true, true]);
  expect(isSurge(base(), 6)).toBe(false);
});

test('Skillbaum', () => {
  const s = applySkills(base(), 'blitzwerfer', ['gummistiefel', 'langerArm', 'festerStand', 'schnelllader', 'doppelblitz', 'letzterKnall']);
  expect([s.acidResist, s.boltRange, s.rodSec, s.rodBlast]).toEqual([0.25, 50, 9, 80]);
  expect(boltInterval(s)).toBeCloseTo(1 / 1.1);
  expect([3, 4, 8].map((n) => strikesTwice(s, n))).toEqual([false, true, true]);
  expect(strikesTwice(base(), 4)).toBe(false);
});

test('Freischaltung mit der dritten Neugründung', () => {
  const p = emptyPrestige();
  expect([2, 3].map((founded) => isClassUnlocked({ ...p, founded }, 'blitzwerfer'))).toEqual([false, true]);
  expect([classUnlockedBy(3), classUnlockedBy(4)]).toEqual(['blitzwerfer', undefined]);
});
