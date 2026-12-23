import type { Cost, Item } from './balance';
import type { IslandDef } from './islands';
import { makeRng } from './rng';
import type { Game } from './state';

/** Die Überfahrt: zwischen zwei Inseln selbst segeln. Ausweichen, springen und Treibgut einsammeln. */
export type ThingKind = 'rock' | 'chair' | 'fin' | 'swirl' | 'jelly' | 'crate' | 'chest' | 'bomb' | 'arm' | 'patch';
export interface Thing {
  id: number; kind: ThingKind; x: number; y: number; r: number;
  /** Haie und Quallen pendeln um diese Höhe. */
  base?: number; swing?: number; shift?: number;
  gone?: boolean;
  /** Lavabrocken, Tinte und Krakenarm: schlägt zu diesem Zeitpunkt ein. */
  at?: number;
  /** Krakenarm: kommt von oben (-1) oder unten (1) und reicht bis y. */
  side?: number;
  /** Tinte statt Lava. */
  ink?: boolean;
}
export interface Voyage {
  /** Ziel der Reise. */
  to: number; look: IslandDef['look'];
  time: number; length: number;
  /** Fortschritt in Feldern, dazu die Lage des Boots: ox ist der Vorsprung vor der Bildmitte, y quer dazu. */
  way: number; ox: number; y: number; vx: number; vy: number;
  hull: number; hurtAt: number; jumpAt: number;
  things: Thing[]; loot: Cost; crates: number; total: number; hits: number;
  /** Klaus, der Krake: Streckenabschnitt, Treffer beim Auftauchen und ob er schon wieder weg ist. */
  kraken?: { from: number; to: number; up?: number; gone?: number; hits: number };
  phase: 'sailing' | 'done' | 'wrecked'; endAt?: number;
}
export type VoyageEvent = { type: 'loot'; x: number; y: number; items: Cost; big: boolean } | { type: 'bump'; x: number; y: number; kind: ThingKind; lost?: Item } | { type: 'jump' } | { type: 'mend'; x: number; y: number } | { type: 'slam'; x: number; y: number } | { type: 'kraken'; what: 'rise' | 'tip' | 'bye' } | { type: 'land'; x: number; y: number } | { type: 'splash'; x: number; y: number } | { type: 'arrive'; ok: boolean };

export const SAIL = {
  half: 4.3, speed: 6.4, length: 225, hull: 3, safe: 1.3,
  push: 34, drag: 5.2, ahead: 4, back: -3.5,
  jump: 0.72, jumpEvery: 1.5, rx: 0.95, ry: 0.36, reach: 1.15,
  /** Krakenarm: Vorwarnung, dann liegt er so lange quer und lässt sich überspringen. */
  arm: { warn: 1.15, lie: 1.3, back: 0.5, wide: 0.42, every: 9.4, from: 0.56, to: 0.84, ink: 1.5 },
  bombWarn: 1.25, bombRadius: 1.15, outro: 1.7,
};
/** Springt das Boot gerade? Über Felsen hilft das nicht. */
export const flying = (v: Voyage) => v.time - v.jumpAt < SAIL.jump;
export const boatX = (v: Voyage) => v.way + v.ox;

const LOOT: Cost[] = [{ wood: 3 }, { wood: 3 }, { stone: 3 }, { stone: 2, fiber: 1 }, { fiber: 3 }, { fiber: 2, berry: 1 }, { berry: 3 }];

/** level macht die Strecke voller: 0 bis etwa 4. */
export function startVoyage(to: number, look: IslandDef['look'], seed: number, level: number): Voyage {
  const rng = makeRng(seed ^ 0x51ab3c), things: Thing[] = [];
  let id = 1, lane = 0;
  const add = (kind: ThingKind, x: number, y: number, r: number, extra: Partial<Thing> = {}) => things.push({ id: id++, kind, x, y: Math.max(-SAIL.half, Math.min(SAIL.half, y)), r, ...extra });
  const near = (spread: number) => Math.max(-3.2, Math.min(3.2, lane + (rng() - 0.5) * 2 * spread));
  const special = look === 'glow' ? ['jelly', 'jelly'] : look === 'volcano' ? ['bomb', 'bomb'] : [];
  const kinds = ['gate', 'gate', 'crates', 'fins', 'chairs', 'swirl', 'crates', ...special];
  let last = '';
  const kraken = { from: SAIL.length * SAIL.arm.from, to: SAIL.length * SAIL.arm.to, hits: 0 };
  for (let x = 15; x < SAIL.length - 12; x += Math.max(6.2, 8.6 - level * 0.45) + rng() * 1.6) {
    if (x > kraken.from - 5 && x < kraken.to + 16) continue;
    let kind = kinds[Math.floor(rng() * kinds.length)];
    if (kind === last) kind = kinds[Math.floor(rng() * kinds.length)];
    last = kind;
    if (kind === 'gate') {
      // Felsen mit einer Lücke. Sie liegt nie weiter weg, als man bis dahin kommt.
      const gap = Math.max(1.35, 1.75 - level * 0.08);
      lane = near(3.4);
      for (let y = -SAIL.half; y <= SAIL.half; y += 1.65) if (Math.abs(y - lane) > gap + 0.55 && rng() < 0.86) add('rock', x + (rng() - 0.5) * 1.3, y, 0.62 + rng() * 0.2);
      add('crate', x + 0.4, lane, 0.5);
    } else if (kind === 'crates') {
      const from = near(2.5), bend = (rng() - 0.5) * 3.4, n = 4;
      for (let i = 0; i < n; i++) add('crate', x - 2.4 + i * 1.6, from + Math.sin((i / (n - 1)) * Math.PI) * bend, 0.5);
      if (rng() < 0.35) add('chest', x + 4.2, from, 0.6);
      lane = from;
    } else if (kind === 'fins') {
      for (let i = 0; i < (level > 1 ? 3 : 2); i++) add('fin', x + i * 2.1, 0, 0.55, { base: (rng() - 0.5) * 3, swing: 1.8 + rng() * 1.2, shift: rng() * 6.3 });
    } else if (kind === 'chairs') {
      const from = near(2.6), tilt = rng() < 0.5 ? -1 : 1;
      for (let i = 0; i < 4; i++) add('chair', x + i * 0.75, from + (i - 1.5) * 1.35 * tilt, 0.6);
      add('crate', x + 3.8, from, 0.5);
    } else if (kind === 'swirl') {
      const y = near(2.4);
      add('swirl', x, y, 1.05);
      add('chest', x + 2.6, y, 0.6);
    } else if (kind === 'jelly') {
      for (let i = 0; i < 3; i++) add('jelly', x + i * 1.6, 0, 0.6, { base: -2.8 + i * 2.8, swing: 0.9, shift: rng() * 6.3 });
    } else {
      for (let i = 0; i < 3; i++) add('bomb', x + i * 2.2, near(2), SAIL.bombRadius);
    }
  }
  // Vorher treibt noch ein Flickzeug vorbei.
  add('patch', kraken.from - 1.5, near(1.5), 0.6);
  // Klaus schlägt abwechselnd von beiden Seiten zu, später auch mit zwei Armen und Tinte dazwischen.
  let side = rng() < 0.5 ? -1 : 1;
  for (let x = kraken.from + 7, n = 0; x < kraken.to - 3; x += SAIL.arm.every, n++) {
    const both = n > 0 && n % 3 === 2 && level > 0, tip = -side * (0.1 + rng() * 1.3), mid = (rng() - 0.5) * 3;
    if (both) { add('arm', x, mid - 1.5, 0.5, { side: -1 }); add('arm', x + 0.5, mid + 1.5, 0.5, { side: 1 }); add('chest', x + 0.3, mid, 0.6); }
    else { add('arm', x, tip, 0.5, { side }); add('crate', x + 0.2, tip - side * 1.5, 0.5); add('crate', x + 1.8, tip - side * 1.5, 0.5); }
    if (level > 1 || n % 2) add('bomb', x + SAIL.arm.every / 2, (rng() - 0.5) * 4, SAIL.bombRadius, { ink: true });
    side = -side;
  }
  return {
    kraken, to, look, time: 0, length: SAIL.length, way: 0, ox: 0, y: 0, vx: 0, vy: 0, hull: SAIL.hull, hurtAt: -9, jumpAt: -9,
    things, loot: {}, crates: 0, total: things.filter((t) => t.kind === 'crate' || t.kind === 'chest').length, hits: 0, phase: 'sailing',
  };
}

/** Liegt der Krakenarm gerade quer über der Fahrrinne? */
export const armLies = (t: Thing, time: number) => t.at !== undefined && time >= t.at && time < t.at + SAIL.arm.lie;

/** Wo ein Ding gerade ist. Haie und Quallen pendeln. */
export const thingY = (t: Thing, time: number) => (t.base === undefined ? t.y : Math.max(-SAIL.half, Math.min(SAIL.half, t.base + Math.sin(time * (t.kind === 'fin' ? 1.7 : 1.1) + t.shift!) * t.swing!)));

export function stepVoyage(v: Voyage, input: { dx: number; dy: number; jump: boolean }, dt: number): VoyageEvent[] {
  const out: VoyageEvent[] = [], was = flying(v);
  if (v.endAt !== undefined && v.time >= v.endAt) return out;
  v.time += dt;
  const over = v.phase !== 'sailing', len = Math.hypot(input.dx, input.dy) || 1;
  // Am Ziel steuert das Boot von selbst zur Mitte, ein Wrack treibt aus.
  const ax = over ? 0 : input.dx / len, ay = over ? (v.phase === 'done' ? -v.y * 0.2 : 0) : input.dy / len;
  v.vx += (ax * SAIL.push - v.vx * SAIL.drag) * dt;
  v.vy += (ay * SAIL.push - v.vy * SAIL.drag) * dt;
  v.ox = Math.max(SAIL.back, Math.min(SAIL.ahead, v.ox + v.vx * dt));
  v.y = Math.max(-SAIL.half, Math.min(SAIL.half, v.y + v.vy * dt));
  // Zum Schluss wird es etwas schneller.
  v.way += SAIL.speed * (1 + 0.25 * Math.min(1, v.way / v.length)) * (v.phase === 'wrecked' ? Math.max(0, 1 - (v.time - v.hurtAt) * 0.8) : 1) * dt;
  if (over) return out;
  if (input.jump && v.time - v.jumpAt > SAIL.jumpEvery) { v.jumpAt = v.time; out.push({ type: 'jump' }); }
  const x = boatX(v), air = flying(v);
  if (was && !air) out.push({ type: 'land', x, y: v.y });

  const k = v.kraken;
  if (k && k.up === undefined && v.way > k.from - 6) { k.up = v.time; k.hits = v.hits; out.push({ type: 'kraken', what: 'rise' }); }
  if (k && k.up !== undefined && k.gone === undefined && v.way > k.to) {
    // Wer ihm heil entkommt, bekommt Trinkgeld.
    k.gone = v.time;
    const clean = v.hits === k.hits;
    if (clean) for (let i = 0; i < 3; i++) v.things.push({ id: 900 + i, kind: 'chest', x: v.way + 11 + i * 1.7, y: Math.max(-3, Math.min(3, v.y)) + (i - 1) * 0.5, r: 0.6 });
    if (clean) { v.total += 3; k.hits = -1; }
    out.push({ type: 'kraken', what: clean ? 'tip' : 'bye' });
  }

  for (const t of v.things) {
    if (t.gone || t.x < v.way - 14 || t.x > v.way + 16) continue;
    if (t.kind === 'bomb') {
      if (t.at === undefined) { if (t.x - x < SAIL.bombWarn * SAIL.speed + 0.6) t.at = v.time + SAIL.bombWarn; continue; }
      if (v.time < t.at) continue;
      t.gone = true;
      out.push({ type: 'splash', x: t.x, y: t.y });
      if (Math.hypot(t.x - x, (t.y - v.y) * 1.1) < t.r + 0.35) bump(v, t, out);
      continue;
    }
    if (t.kind === 'arm') {
      if (t.at === undefined) { if (t.x - x < SAIL.arm.warn * SAIL.speed + 2.8) t.at = v.time + SAIL.arm.warn; continue; }
      if (v.time < t.at) continue;
      if (v.time - dt < t.at) out.push({ type: 'slam', x: t.x, y: t.y });
      if (v.time > t.at + SAIL.arm.lie + SAIL.arm.back) t.gone = true;
      else if (armLies(t, v.time) && !air && Math.abs(t.x - x) < SAIL.rx * 0.8 + SAIL.arm.wide && (v.y - t.y) * t.side! > -SAIL.ry - 0.1) bump(v, t, out);
      if (v.phase !== 'sailing') return out;
      continue;
    }
    const y = thingY(t, v.time), dx = t.x - x, dy = y - v.y;
    if (t.kind === 'patch') {
      if (Math.hypot(dx * 0.85, dy) > SAIL.reach + 0.2) continue;
      t.gone = true;
      v.hull = Math.min(SAIL.hull, v.hull + 1);
      out.push({ type: 'mend', x: t.x, y });
      continue;
    }
    if (t.kind === 'crate' || t.kind === 'chest') {
      if (Math.hypot(dx * 0.85, dy) > SAIL.reach) continue;
      t.gone = true;
      v.crates++;
      const items: Cost = t.kind === 'chest' ? { nut: 1, meat: 1, wood: 4, stone: 2 } : LOOT[(t.id * 7) % LOOT.length];
      for (const [i, n] of Object.entries(items) as [Item, number][]) v.loot[i] = (v.loot[i] ?? 0) + n;
      out.push({ type: 'loot', x: t.x, y, items, big: t.kind === 'chest' });
      continue;
    }
    // Der Strudel zieht das Boot zu sich.
    if (t.kind === 'swirl' && !air && Math.hypot(dx, dy) < 3) v.vy += Math.sign(dy) * 9 * dt;
    if (air && t.kind !== 'rock') continue;
    if ((dx / (SAIL.rx + t.r * 0.8)) ** 2 + (dy / (SAIL.ry + t.r * 0.7)) ** 2 < 1) bump(v, t, out);
    if (v.phase !== 'sailing') return out;
  }
  if (v.way >= v.length) { v.phase = 'done'; v.endAt = v.time + SAIL.outro; out.push({ type: 'arrive', ok: true }); }
  return out;
}

/** Zusammenstoß: ein Schaden am Rumpf, und die größte Beute verliert ein paar Stück. */
function bump(v: Voyage, t: Thing, out: VoyageEvent[]) {
  if (v.time - v.hurtAt < SAIL.safe) return;
  v.hurtAt = v.time;
  v.hits++;
  v.hull--;
  if (t.kind !== 'swirl') v.vy += (t.side ? -t.side : Math.sign(v.y - thingY(t, v.time) || 1)) * 5;
  if (t.kind === 'chair') t.gone = true;
  const lost = (Object.entries(v.loot) as [Item, number][]).sort((a, b) => b[1] - a[1])[0]?.[0];
  if (lost) { v.loot[lost] = v.loot[lost]! - 3; if (v.loot[lost]! <= 0) delete v.loot[lost]; }
  out.push({ type: 'bump', x: t.x, y: thingY(t, v.time), kind: t.kind, lost });
  if (v.hull > 0) return;
  v.phase = 'wrecked';
  v.loot = {};
  v.endAt = v.time + SAIL.outro;
  out.push({ type: 'arrive', ok: false });
}

/** Legt die Beute auf der neuen Insel in die Taschen. */
export function unload(v: Voyage, g: Game) {
  for (const [i, n] of Object.entries(v.loot) as [Item, number][]) g.items[i] += n;
  g.voyage = { hits: v.hits, crates: v.crates, klaus: v.kraken?.gone !== undefined && v.phase !== 'wrecked' && v.kraken.hits === -1 };
}
/** Alle Kisten einsammeln geht selten. So viele braucht der Erfolg. */
export const SAILOR_CRATES = 12;
