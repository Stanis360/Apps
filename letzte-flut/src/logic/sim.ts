import { drive, placeTaxi, TAXI } from './taxi';
import { BERRY_REGROW, BOMB, BOSS, BOUNCE, BRUTE, CRAB, DAMAGE, DEEP, DISH, FROG, HERMIT, HONE, JELLY, MAP, NUT, PEST, OBJECTS, PLAYER, PUFFER, PUPPET, REACH, RUNNER, SLING, SPLASH, STREAK, STRONG, TRAP, TURRET, type Cost, type Item } from './balance';
import { boatOf, centerOf, covers, distanceTo, fed, fullHp, gain, isHoned, nearFire, prizeOf } from './actions';
import { clockAt, seaLevel, totalSeconds, type Clock } from './clock';
import { heightAt, isLava, tileHeight } from './island';
import { has, PERK, rollOffer } from './perks';
import { takePhotos } from './sights';
import { SURF, surf, surfing } from './surf';
import { WEATHER, weatherNow, weatherStrength } from './weather';
import { crowdOf, dancing, EVENING, eveningNow, MOON, VIP_LOOT } from './evening';
import { covered, creamed, pestAt, pestGone, urged } from './pests';
import { placeBuoy } from './dive';
import { dazzle, frisbee, GADGET, insured } from './gadgets';
import { tasks } from './tasks';
import { BONUS, level } from './bonus';
import { bottles, canDig, dig } from './treasure';
import { fishing } from './fishing';
import { moveGull } from './gull';
import { bossOn, LOOKS, sinks, type IslandDef } from './islands';
import { judge } from './missions';
import { flowField, mainland, tilesOf } from './path';
import { moveGold, VISIT, visits } from './visits';
import { nextRandom } from './rng';
import { kick, placeBall, rollBall } from './ball';
import { rateNight, startNight } from './rating';
import { boatStages, defOf, mapChanged, type Building, type Crab, type CreatureKind, type Game, type GameEvent, type LossCause, type World } from './state';

export interface Input { dx: number; dy: number; swing: boolean; aim: number | null; /** Richtung für einen Steinwurf. */ sling?: number | null; /** Ziel einer Knallnuss. */ toss?: { x: number; y: number } | null; /** Ausweichrolle in Laufrichtung. */ dash?: boolean; /** Arschbombe, wenn der Wumms voll ist. */ splash?: boolean }
export const IDLE: Input = { dx: 0, dy: 0, swing: false, aim: null };

const random = (g: Game) => {
  const [v, s] = nextRandom(g.rng);
  g.rng = s;
  return v;
};

export const statsOf = (kind: CreatureKind) => (kind === 'frog' ? FROG : kind === 'brute' ? BRUTE : kind === 'boss' ? BOSS : kind === 'runner' ? RUNNER : kind === 'hermit' ? HERMIT : kind === 'jelly' ? JELLY : kind === 'puffer' ? PUFFER : kind === 'gold' ? VISIT.gold : CRAB);
/** Größe und Biss. Frösche sind so groß wie Krabben. */
const bodyOf = (kind: CreatureKind): typeof CRAB => (kind === 'frog' ? CRAB : (statsOf(kind) as typeof CRAB));
const angleGap = (a: number, b: number) => Math.abs(Math.atan2(Math.sin(a - b), Math.cos(a - b)));
/** Fängt das Haus des Einsiedlerkrebses einen Angriff ab, der von (x, y) kommt? */
export const shielded = (c: Crab, x: number, y: number) => c.kind === 'hermit' && !c.cracked && angleGap(Math.atan2(y - c.y, x - c.x), c.angle) < HERMIT.front;
/** Volle Lebenspunkte eines Angreifers. */
export const maxHp = (c: Crab) => c.max ?? statsOf(c.kind).hp;

export const depthAt = (g: Game, w: World, x: number, y: number) => seaLevel(w.island.def, g.time) - heightAt(w.island.heights, x, y);

function hurt(g: Game, amount: number, cause: LossCause, out: GameEvent[]) {
  g.player.health -= amount;
  if (g.player.health <= 0 && g.phase === 'playing' && !insured(g, out)) {
    g.player.health = 0;
    g.phase = 'lost';
    g.cause = cause;
    out.push({ type: 'end' });
  }
}

export const dashing = (g: Game) => g.time - g.player.dashAt < PLAYER.dashSeconds;
/** Fliegt der Spieler gerade von einem Springpilz weg? Über Hindernissen etwas länger, damit er nicht darin landet. */
export const bouncing = (g: Game) => g.time - (g.player.bounceAt ?? -9) < BOUNCE.seconds;
/** Gerade in der Luft zur Arschbombe. */
export const leaping = (g: Game) => g.time - (g.player.leapAt ?? -9) < SPLASH.seconds;
const charge = (g: Game, n: number) => { if (!leaping(g)) g.player.wumms = Math.min(1, (g.player.wumms ?? 0) + n * (has(g, 'pool') ? GADGET.pool : 1)); };
export const dashWait = (g: Game) => PLAYER.dashEvery * (has(g, 'energy') ? PERK.dash : 1) * (1 - BONUS.siesta * level(g, 'siesta'));

/** Im letzten Moment ausgewichen. Zählt je Rolle einmal. */
function dodged(g: Game, out: GameEvent[]) {
  const p = g.player;
  if (p.sharpDash === p.dashAt) return;
  p.sharpDash = p.dashAt;
  charge(g, SPLASH.perDodge);
  p.sharp = g.time + PLAYER.sharpSeconds;
  g.dodges = (g.dodges ?? 0) + 1;
  out.push({ type: 'dodge' });
  dazzle(g, out);
}

/** Treffer durch Angreifer oder Lava. In der Ausweichrolle geht er vorbei. */
function hitPlayer(g: Game, amount: number, cause: LossCause, out: GameEvent[]): boolean {
  if (dashing(g)) { dodged(g, out); return false; }
  if (bouncing(g) || leaping(g)) return false;
  g.player.hurtAt = g.time;
  g.log.hits++;
  out.push({ type: 'hurt' });
  hurt(g, amount * (has(g, 'sunscreen') ? PERK.armor : 1) * (1 - BONUS.shade * level(g, 'shade')) * (g.ride ? TAXI.armor : 1), cause, out);
  return true;
}

/** Kreis gegen gesperrte Felder, je Achse getrennt, damit man an Mauern entlanggleitet. */
function slide(p: { x: number; y: number }, dx: number, dy: number, r: number, blocked: (tx: number, ty: number) => boolean) {
  const hits = (x: number, y: number) => {
    for (let ty = Math.floor(y - r); ty <= Math.floor(y + r); ty++) {
      for (let tx = Math.floor(x - r); tx <= Math.floor(x + r); tx++) {
        if (!blocked(tx, ty)) continue;
        const nx = Math.max(tx, Math.min(x, tx + 1)), ny = Math.max(ty, Math.min(y, ty + 1));
        if ((x - nx) ** 2 + (y - ny) ** 2 < r * r - 1e-6) return true;
      }
    }
    return false;
  };
  const stuck = hits(p.x, p.y);
  if (stuck || !hits(p.x + dx, p.y)) p.x += dx;
  if (stuck || !hits(p.x, p.y + dy)) p.y += dy;
}

function movePlayer(g: Game, w: World, input: Input, dt: number, out: GameEvent[]) {
  const p = g.player;
  const len = Math.hypot(input.dx, input.dy);
  const depth = depthAt(g, w, p.x, p.y);
  p.moving = len > 0;
  const board = surfing(g, w);
  if (input.dash && !leaping(g) && (depth < DEEP || board) && g.time - p.dashAt >= dashWait(g)) {
    p.dashAt = g.time;
    p.dashTo = len > 0 ? Math.atan2(input.dy, input.dx) : p.facing;
    out.push({ type: 'dash' });
    // Wer kurz vor dem Biss losrollt, ist auch knapp entkommen.
    if (g.crabs.some((c) => c.biteAt > g.time && c.biteAt - g.time < PLAYER.early && c.kind !== 'frog' && c.kind !== 'jelly' && !c.leaving && Math.hypot(c.x - p.x, c.y - p.y) < PLAYER.radius + bodyOf(c.kind).radius + 0.3)) dodged(g, out);
  }
  if (w.island.def.counts.bounce && depth < 0.1 && g.time - (p.bounceAt ?? -9) > BOUNCE.rest) {
    const cap = g.objects.find((o) => o.kind === 'bounce' && Math.hypot(o.tx + 0.5 - p.x, o.ty + 0.5 - p.y) < BOUNCE.reach);
    if (cap && (len > 0 || dashing(g))) {
      p.dashTo = len > 0 ? Math.atan2(input.dy, input.dx) : p.dashTo;
      p.bounceAt = g.time;
      p.dashAt = -9;
      out.push({ type: 'bounce', x: cap.tx + 0.5, y: cap.ty + 0.5, who: 'player' });
    }
  }
  const air = bouncing(g), roll = dashing(g) || air, dx = roll ? Math.cos(p.dashTo) : input.dx, dy = roll ? Math.sin(p.dashTo) : input.dy;
  if (!board || roll) p.glide = undefined;
  if (board && !roll) {
    // Das Brett gleitet und nimmt neue Richtungen nur allmählich an.
    const v = PLAYER.speed * SURF.speed * (isHoned(g, 'board') ? SURF.rocket : 1), pull = Math.min(1, SURF.grip * dt), q = (p.glide ??= { x: 0, y: 0 });
    q.x += ((len ? input.dx / len : 0) * v - q.x) * pull;
    q.y += ((len ? input.dy / len : 0) * v - q.y) * pull;
    const { solid } = tilesOf(g, w);
    slide(p, q.x * dt, q.y * dt, PLAYER.radius, (tx, ty) => solid.has(ty * MAP + tx));
    p.x = Math.max(1, Math.min(MAP - 1, p.x));
    p.y = Math.max(1, Math.min(MAP - 1, p.y));
    if (input.aim === null && len) p.facing = Math.atan2(input.dy, input.dx);
  } else if (roll || len > 0) {
    const swim = PLAYER.swimFactor * (has(g, 'floaties') ? PERK.swimSpeed : 1);
    const factor = (depth > DEEP ? swim : depth > 0.1 && !g.ride && !has(g, 'snorkel') ? PLAYER.wadeFactor : 1) * (g.ride ? TAXI.speed : 1) * (has(g, 'flipflops') ? PERK.speed : 1) * (fed(g) ? DISH.speed : 1) * (1 + BONUS.sandals * level(g, 'sandals')) * (eveningNow(g) === 'moon' ? MOON.player : 1) * (air ? BOUNCE.factor : roll ? PLAYER.dashFactor : 1);
    const step = (PLAYER.speed * factor * dt) / (roll ? 1 : len);
    const { solid, barrier } = tilesOf(g, w);
    const closed = (x: number, y: number) => solid.has(Math.floor(y) * MAP + Math.floor(x)) || barrier.has(Math.floor(y) * MAP + Math.floor(x));
    // Noch über einem Baum oder Zaun: weiterfliegen, bis Platz ist.
    if (air && g.time + dt - p.bounceAt! >= BOUNCE.seconds && closed(p.x + dx * step, p.y + dy * step)) p.bounceAt! += dt;
    slide(p, dx * step, dy * step, PLAYER.radius, (tx, ty) => {
      if (air) return isLava(w.island, tx, ty);
      const b = barrier.get(ty * MAP + tx);
      return solid.has(ty * MAP + tx) || (!!b && b.kind !== 'gate');
    });
    p.x = Math.max(1, Math.min(MAP - 1, p.x));
    p.y = Math.max(1, Math.min(MAP - 1, p.y));
    if (input.aim === null) p.facing = Math.atan2(dy, dx);
  }
  if (input.aim !== null) p.facing = input.aim;
  if (depth > DEEP && !air && !board) hurt(g, PLAYER.swimDamage * (has(g, 'floaties') ? PERK.swimDamage : 1) * dt, sinks(w.island.def) && clockAt(w.island.def, g.time).day === w.island.def.waves.length - 1 ? 'flood' : 'swim', out);
}

/** Was ein Schlag gerade treffen würde: Krabben zuerst, dann das nächste Objekt. */
export function swingTarget(g: Game, wide = false, lunge = false) {
  const p = g.player;
  const spear = g.tools.includes('spear') || g.tools.includes('glass');
  const reach = spear ? DAMAGE.spearReach : REACH;
  const inFront = (x: number, y: number, max: number, arc: number) => {
    const d = Math.hypot(x - p.x, y - p.y);
    return d < max && (d < 0.7 || angleGap(Math.atan2(y - p.y, x - p.x), p.facing) < arc);
  };
  const crabs = g.crabs.filter((c) => inFront(c.x, c.y, reach + bodyOf(c.kind).radius + (wide ? 0.35 : 0) + (lunge ? PLAYER.lungeReach : 0), wide ? 2.4 : has(g, 'fan') ? PERK.arc : 1));
  const object = g.objects
    .filter((o) => o.kind !== 'chest' && o.kind !== 'bounce' && o.kind !== 'sight' && (o.kind !== 'berry' || o.readyAt <= g.time) && inFront(o.tx + 0.5, o.ty + 0.5, REACH + 0.2, 0.95))
    .sort((a, b) => Math.hypot(a.tx + 0.5 - p.x, a.ty + 0.5 - p.y) - Math.hypot(b.tx + 0.5 - p.x, b.ty + 0.5 - p.y))[0];
  return { crabs, object };
}

function swing(g: Game, w: World, out: GameEvent[]) {
  const p = g.player;
  if (g.time - p.swingAt < PLAYER.swingSeconds) return;
  p.swingAt = g.time;
  // Wer schnell hintereinander trifft, holt beim dritten Mal weit aus.
  p.combo = g.time - p.lastHit < DAMAGE.comboSeconds ? p.combo : 0;
  const finisher = p.combo === DAMAGE.combo - 1;
  // Direkt aus der Rolle heraus wird der erste Schlag zum weiten Stoß.
  const rolled = g.time - p.dashAt < PLAYER.lungeSeconds && p.lunged !== p.dashAt;
  const { crabs, object } = swingTarget(g, finisher, rolled), lunge = rolled && crabs.length > 0;
  if (lunge) p.lunged = p.dashAt;
  kick(g, out);
  out.push({ type: 'swing', finisher: finisher && crabs.length > 0, ...(lunge && { lunge }) });
  if (crabs.length) {
    p.combo = finisher ? 0 : p.combo + 1;
    p.lastHit = g.time;
    const sharp = (p.sharp ?? -1) > g.time;
    if (sharp) { p.sharp = undefined; out.push({ type: 'riposte', x: crabs[0].x, y: crabs[0].y }); }
    const damage = Math.max(lunge ? PLAYER.lungeFactor : 1, sharp ? PLAYER.sharpFactor : 1) * (finisher ? DAMAGE.comboFactor : 1) * (fed(g) ? DISH.damage : 1) * (has(g, 'gym') ? PERK.melee : 1) * (1 + BONUS.gym * level(g, 'gym')) * (g.tools.includes('glass') ? DAMAGE.glass : g.tools.includes('spear') ? DAMAGE.spear : g.tools.includes('axe') ? DAMAGE.axe : DAMAGE.fist);
    const fiery = (isHoned(g, 'spear') && (g.tools.includes('spear') || g.tools.includes('glass'))) || (finisher && has(g, 'chili'));
    for (const c of crabs) {
      const a = Math.atan2(c.y - p.y, c.x - p.x);
      if (c.kind === 'puffer') {
        c.flung = { to: a, until: g.time + PUFFER.throwSeconds };
        c.fuse = undefined;
        damageCrab(g, c, damage, out);
        out.push({ type: 'puff', x: c.x, y: c.y, what: 'back' }, { type: 'hit', x: c.x, y: c.y, what: 'crab' });
        continue;
      }
      const push = (c.kind === 'boss' ? 0 : c.kind === 'brute' ? 0.08 : shielded(c, p.x, p.y) ? 0.12 : 0.35) * (finisher ? DAMAGE.comboPush : 1) * (has(g, 'fan') ? PERK.push : 1), { solid, barrier } = tilesOf(g, w);
      slide(c, Math.cos(a) * push, Math.sin(a) * push, 0.24, (tx, ty) => solid.has(ty * MAP + tx) || barrier.has(ty * MAP + tx));
      if (finisher && c.kind === 'hermit' && !c.cracked) crack(c, out);
      const block = shielded(c, p.x, p.y), dealt = damage * (block ? HERMIT.shield : 1);
      charge(g, dealt * SPLASH.perDamage);
      damageCrab(g, c, dealt, out);
      if (fiery && !block && depthAt(g, w, c.x, c.y) < 0.5) {
        if ((c.burn ?? -1) < g.time) out.push({ type: 'burn', x: c.x, y: c.y });
        c.burn = g.time + HONE.burnSeconds;
      }
      out.push({ type: 'hit', x: c.x, y: c.y, what: block ? 'stone' : 'crab', amount: Math.round(dealt) });
    }
    return;
  }
  const far = (x: number, y: number) => Math.hypot(x - p.x, y - p.y);
  if (canDig(g) && (!object || far(object.tx + 0.5, object.ty + 0.5) > far(g.treasure!.x, g.treasure!.y))) { dig(g, w, out); return; }
  if (!object) return;
  const def = OBJECTS[object.kind];
  const x = object.tx + 0.5, y = object.ty + 0.5;
  if (def.needsTool && !g.tools.includes(def.tool!)) {
    out.push({ type: 'needTool', tool: def.tool! }, { type: 'hit', x, y, what: object.kind === 'obsidian' ? 'stone' : 'wood' });
    return;
  }
  object.hits++;
  out.push({ type: 'hit', x, y, what: object.kind === 'rock' || object.kind === 'obsidian' ? 'stone' : def.solid ? 'wood' : 'plant' });
  const fine = !!def.tool && isHoned(g, def.tool);
  const need = def.tool && g.tools.includes(def.tool) ? Math.max(1, def.toolHits! - (fine ? 1 : 0)) : def.hits;
  if (object.hits < need) return;
  const more = (fine ? HONE.yield : 1) * (has(g, 'craft') ? PERK.yield : 1) * (level(g, 'harvest') && random(g) < BONUS.harvest * level(g, 'harvest') ? 2 : 1);
  const gives = more > 1 ? (Object.fromEntries((Object.entries(def.gives) as [Item, number][]).map(([i, n]) => [i, Math.ceil(n * more)])) as Cost) : def.gives;
  // Nicht jede Palme trägt eine Knallnuss. Das steht mit dem Baum fest.
  const loot: Cost = object.kind === 'palm' && (object.look * 7) % 1 < NUT.share ? { ...gives, nut: 1 } : gives;
  gain(g, loot);
  out.push({ type: 'gain', x, y, items: loot });
  if (object.kind === 'berry') {
    object.hits = 0;
    object.readyAt = g.time + BERRY_REGROW;
    return;
  }
  if (object.kind === 'palm' || object.kind === 'tree' || object.kind === 'giant') out.push({ type: 'felled', x, y });
  g.objects = g.objects.filter((o) => o !== object);
  mapChanged(w);
}

/** Der Kugelfisch platzt: trifft Spieler, Bauwerke und alle anderen Angreifer im Umkreis. */
function burstPuffer(g: Game, c: Crab, out: GameEvent[]) {
  c.hp = 0;
  if (c.hitBack) g.kills++;
  out.push({ type: 'puff', x: c.x, y: c.y, what: 'burst' });
  const near = (x: number, y: number, r = 0) => Math.hypot(x - c.x, y - c.y) < PUFFER.blast + r;
  if (near(g.player.x, g.player.y)) hitPlayer(g, PUFFER.player, 'crab', out);
  for (const b of g.buildings) if (!b.leak && b.kind !== 'trap' && distanceTo(b, c.x, c.y) < PUFFER.blast * 0.7) b.hp -= PUFFER.build;
  let struck = 0;
  for (const o of g.crabs) {
    if (o === c || o.hp <= 0 || o.kind === 'gold' || !near(o.x, o.y, bodyOf(o.kind).radius)) continue;
    struck++;
    if (o.kind === 'hermit' && !o.cracked) crack(o, out);
    const amount = o.kind === 'boss' ? PUFFER.boss : PUFFER.creature;
    // Fremde Schuld zählt nicht als Kampf des Spielers.
    damageCrab(g, o, amount, out, c.hitBack ? undefined : 'bolt');
    out.push({ type: 'hit', x: o.x, y: o.y, what: 'crab', amount });
    if (o.kind !== 'boss' && o.kind !== 'puffer') o.flung = { to: Math.atan2(o.y - c.y, o.x - c.x), until: g.time + 0.2 };
  }
  if (c.hitBack) g.bestPuff = Math.max(g.bestPuff ?? 0, struck);
}

function crack(c: Crab, out: GameEvent[]) {
  c.cracked = true;
  out.push({ type: 'crack', x: c.x, y: c.y });
}

/** Ein Sieg mehr in der laufenden Serie. */
function prolong(g: Game, out: GameEvent[]) {
  const count = g.streak && g.time < g.streak.until ? g.streak.count + 1 : 1, step = STREAK.steps.indexOf(count);
  g.streak = { count, until: g.time + STREAK.seconds * (has(g, 'stopwatch') ? GADGET.stopwatch : 1) };
  g.bestStreak = Math.max(g.bestStreak ?? 0, count);
  if (step < 0) return;
  charge(g, STREAK.wumms);
  if (has(g, 'stopwatch')) g.player.health = Math.min(100, g.player.health + GADGET.stopwatchHeal);
  out.push({ type: 'streak', count, step });
}

function damageCrab(g: Game, c: Crab, amount: number, out: GameEvent[], by?: 'sling' | 'traps' | 'bombs' | 'bolt', quiet = false) {
  if (c.hp <= 0) return;
  if (c.kind === 'puffer') {
    // Stirbt nicht einfach, sondern platzt gleich.
    if (!quiet) c.hurtAt = g.time;
    c.hitBack = true;
    c.fuse = Math.min(c.fuse ?? Infinity, g.time + PUFFER.knocked);
    return;
  }
  c.hp -= covered(g, c) ? amount * PEST.towelShare : amount;
  if (!quiet) c.hurtAt = g.time;
  if (c.hp > 0) return;
  // Was der Blitz trifft, geht nicht auf das Konto des Spielers.
  if (c.kind === 'gold') {
    gain(g, VISIT.goldLoot);
    out.push({ type: 'goldCaught', x: c.x, y: c.y }, { type: 'gain', x: c.x, y: c.y, items: VISIT.goldLoot });
    return;
  }
  if (by !== 'bolt') { g.kills++; charge(g, SPLASH.perKill); prolong(g, out); }
  if (by && by !== 'bolt') g.log[by]++;
  out.push({ type: 'crabDead', x: c.x, y: c.y, kind: c.kind });
  if (c.kind === 'boss') {
    if (g.mission?.id === 'chiefs') g.mission.found++;
    // Beute: Fleisch, ein zusätzliches Souvenir und beim ersten Mal der Bauplan der Kokoskanone.
    const fresh = !g.plans.includes('turret');
    if (fresh) g.plans.push('turret');
    gain(g, { wood: 16, stone: 12, fiber: 8 });
    for (let i = 0; i < 3; i++) g.drops.push({ id: g.nextId++, x: c.x + i * 0.6 - 0.6, y: c.y + 0.3, item: 'meat' });
    if (g.offer) g.extraOffer = true; else rollOffer(g);
    g.bossBeaten = true;
    out.push({ type: 'bossDead', x: c.x, y: c.y, plan: fresh, look: c.look ?? defOf(g).look }, { type: 'offer' });
    return;
  }
  if (c.pest) {
    charge(g, PEST.wumms);
    pestGone(g, c, (loot) => gain(g, loot), (x, y, angle) => g.crabs.push({ id: g.nextId++, kind: 'runner', x, y, hp: RUNNER.hp, biteAt: g.time + 0.6, angle, hurtAt: -9, leaving: false }), out);
  }
  if (c.vip) {
    gain(g, VIP_LOOT);
    out.push({ type: 'gain', x: c.x, y: c.y, items: VIP_LOOT });
  }
  const buffet = eveningNow(g) === 'buffet';
  if (has(g, 'shell') && random(g) < 0.3) g.drops.push({ id: g.nextId++, x: c.x + 0.4, y: c.y, item: 'berry' });
  if (random(g) < statsOf(c.kind).meatChance * (has(g, 'shell') || buffet ? PERK.luck : 1)) g.drops.push({ id: g.nextId++, x: c.x, y: c.y, item: 'meat' });
}

function needs(g: Game, dt: number, out: GameEvent[]) {
  const p = g.player;
  p.hunger = Math.max(0, p.hunger - PLAYER.hungerPerSecond * (has(g, 'buffet') ? PERK.hunger : 1) * dt);
  if (p.hunger === 0) hurt(g, PLAYER.starveDamage * dt, 'hunger', out);
  else if (g.time - p.hurtAt > 4) {
    const heal = nearFire(g) ? PLAYER.fireHeal : p.hunger > 50 ? PLAYER.restHeal * (has(g, 'lounger') ? PERK.heal : 1) : 0;
    p.health = Math.min(100, p.health + heal * dt);
  }
  g.drops = g.drops.filter((d) => {
    const far = Math.hypot(d.x - p.x, d.y - p.y);
    if (far > 0.9 && far < PERK.magnet && has(g, 'magnet')) { d.x += ((p.x - d.x) / far) * 7 * dt; d.y += ((p.y - d.y) / far) * 7 * dt; }
    if (far > 0.9) return true;
    const items: Cost = { [d.item]: 1 };
    gain(g, items);
    out.push({ type: 'gain', x: d.x, y: d.y, items });
    return false;
  });
}

/** Das Wasser löscht Feuer und spült alles Leichte weg. Mauern und Boot bleiben stehen. */
function flood(g: Game, w: World, out: GameEvent[]) {
  const sea = seaLevel(w.island.def, g.time);
  const depth = (tx: number, ty: number) => sea - tileHeight(w.island.heights, tx, ty);
  const before = g.objects.length;
  g.objects = g.objects.filter((o) => o.kind === 'rock' || o.kind === 'obsidian' ? depth(o.tx, o.ty) < 1.6 : depth(o.tx, o.ty) < DEEP);
  if (g.objects.length !== before) mapChanged(w);
  for (const b of g.buildings) {
    if (b.kind === 'fire' && !b.out && depth(b.tx, b.ty) > 0) {
      b.out = true;
      out.push({ type: 'fireOut' });
    }
  }
}

/** Morgens liegen Wrackteile am neuen Ufer. Fehlende werden nachgelegt, damit die Flucht immer möglich bleibt. */
function washAshore(g: Game, w: World, out: GameEvent[]) {
  const def = w.island.def, c = clockAt(def, g.time);
  const boat = boatOf(g);
  const used = boat ? boatStages(g).slice(0, boat.stage).reduce((n, s) => n + (s.wreck ?? 0), boat.stock?.wreck ?? 0) : 0;
  g.drops = g.drops.filter((d) => d.item !== 'wreck');
  const count = (def.wreck[c.day - 1] ?? 0) - used - g.items.wreck;
  const sea = seaLevel(def, g.time), { barrier } = tilesOf(g, w), reachable = mainland(g, w);
  const shore: number[] = [];
  for (let i = 0; i < MAP * MAP; i++) {
    const h = tileHeight(w.island.heights, i % MAP, Math.floor(i / MAP));
    if (h > sea + 0.05 && h < sea + 0.45 && reachable.has(i) && !barrier.has(i)) shore.push(i);
  }
  const placed: { x: number; y: number }[] = [];
  for (let gap = 14; shore.length && placed.length < count && gap >= 0; gap -= 2) {
    for (let tries = 0; tries < 80 && placed.length < count; tries++) {
      const i = shore[Math.floor(random(g) * shore.length)];
      const spot = { x: (i % MAP) + 0.5, y: Math.floor(i / MAP) + 0.5 };
      if (placed.every((p) => Math.hypot(p.x - spot.x, p.y - spot.y) >= gap)) placed.push(spot);
    }
  }
  for (const p of placed) g.drops.push({ id: g.nextId++, ...p, item: 'wreck' });
  if (placed.length) out.push({ type: 'wreck', count: placed.length });
}

function spawnCrabs(g: Game, w: World, out: GameEvent[]) {
  const def = w.island.def, c = clockAt(def, g.time);
  if (!c.night) {
    g.spawned = 0;
    return;
  }
  const total = crowdOf(g, c.day), evening = eveningNow(g), wanted = Math.min(total, Math.ceil((c.progress / 0.5) * total));
  if (g.spawned >= wanted) return;
  const boat = prizeOf(g);
  const target = boat && random(g) < 0.5 ? centerOf(boat) : g.player;
  for (let tries = 0; tries < 60; tries++) {
    const a = random(g) * Math.PI * 2, r = 9 + random(g) * 22;
    const x = target.x + Math.cos(a) * r, y = target.y + Math.sin(a) * r;
    const d = depthAt(g, w, x, y);
    if (x < 1 || y < 1 || x > MAP - 1 || y > MAP - 1 || d < 0.3 || d > 2.2 || Math.hypot(x - g.player.x, y - g.player.y) < 8) continue;
    const n = def.waves[c.day], i = g.spawned;
    // Verteilt die besonderen Angreifer gleichmäßig über die Nacht.
    const due = (count: number, shift: number) => Math.floor(((i + 1) * count + shift) / n) > Math.floor((i * count + shift) / n);
    const pest = evening === 'vip' ? null : pestAt(g, c.day, i, total);
    const kind = pest ? 'crab' : due(def.jellies?.[c.day] ?? 0, Math.floor(n / 5)) ? 'jelly' : due(def.frogs[c.day], 0) ? 'frog' : due(def.brutes[c.day], Math.floor(n / 2)) ? 'brute'
      : due(def.hermits?.[c.day] ?? 0, Math.floor(n / 3)) ? 'hermit' : due(def.runners?.[c.day] ?? 0, Math.floor(n / 4)) ? 'runner' : due(def.puffers?.[c.day] ?? 0, Math.floor(n / 6)) ? 'puffer' : 'crab';
    for (let k = 0; k < (kind === 'runner' ? 2 : 1); k++) {
      const hp = Math.round(statsOf(kind).hp * (evening ? EVENING[evening].hp : 1) * (pest ? PEST.hp : 1));
      g.crabs.push({ id: g.nextId++, kind, x: x + k * 0.6, y, hp, ...((evening || pest) && { max: hp }), ...(pest && { pest }), ...(evening === 'vip' && { vip: true }), biteAt: 0, angle: a + Math.PI, hurtAt: -9, leaving: false });
    }
    if (pest) out.push({ type: 'pest', pest, what: 'comes', x, y });
    g.spawned++;
    return;
  }
  // Gerade kein Uferplatz in Reichweite: Die Krabbe kommt beim nächsten Versuch.
}

/** War der Boss dieser Nacht schon da? */
const bossWas = (g: Game, def: IslandDef, day: number) => (def.bosses ? g.bossDay === day : !!g.bossCame);

/** Der Boss kommt nach dem ersten Drittel seiner Nacht aus dem Wasser. */
function spawnBoss(g: Game, w: World, out: GameEvent[]) {
  const def = w.island.def, c = clockAt(def, g.time);
  const look = bossOn(def, c.day);
  if (!look || bossWas(g, def, c.day) || !c.night || c.progress < BOSS.from) return;
  for (let tries = 0; tries < 80; tries++) {
    const a = random(g) * Math.PI * 2, r = 9 + random(g) * 16, x = g.player.x + Math.cos(a) * r, y = g.player.y + Math.sin(a) * r, d = depthAt(g, w, x, y);
    if (x < 1 || y < 1 || x > MAP - 1 || y > MAP - 1 || d < 0.2 || d > 2.4) continue;
    const hp = Math.round(BOSS.hpPerIsland[LOOKS.indexOf(look)] * (def.bossHp ?? 1) * (1 + (g.trip?.level ?? 0) * BOSS.hpPerLevel));
    g.crabs.push({ id: g.nextId++, kind: 'boss', look, x, y, hp, max: hp, biteAt: 0, angle: a + Math.PI, hurtAt: -9, leaving: false, castAt: g.time + 4 });
    g.bossCame = true;
    g.bossDay = c.day;
    out.push({ type: 'boss', look });
    return;
  }
}

/** Der Boss verliert die Geduld. Seine Helfer kommen aus dem Boden ringsum. */
function enrage(g: Game, w: World, c: Crab, out: GameEvent[]) {
  c.rage = true;
  c.castAt = Math.min(c.castAt ?? 0, g.time + 1.6);
  out.push({ type: 'rage', x: c.x, y: c.y });
  const { solid, barrier } = tilesOf(g, w);
  for (let i = 0; i < BOSS.helpers; i++) {
    const a = c.angle + Math.PI + (i - 1) * 0.9, x = c.x + Math.cos(a) * 1.9, y = c.y + Math.sin(a) * 1.9, at = Math.floor(y) * MAP + Math.floor(x);
    if (!solid.has(at) && !barrier.has(at)) g.crabs.push({ id: g.nextId++, kind: 'runner', x, y, hp: RUNNER.hp, biteAt: g.time + 1, angle: a, hurtAt: -9, leaving: false });
  }
}

/** Spezialangriff des Bosses. true, solange er ausholt und deshalb steht. */
function bossCasts(g: Game, w: World, c: Crab, out: GameEvent[]): boolean {
  const p = g.player, look = c.look ?? w.island.def.look;
  if (c.castEnd === undefined) {
    if (g.time < c.castAt! || Math.hypot(p.x - c.x, p.y - c.y) > (look === 'beach' ? BOSS.slamRadius + 0.6 : BOSS.castRange)) return false;
    c.castEnd = g.time + BOSS.castSeconds;
    c.angle = Math.atan2(p.y - c.y, p.x - c.x);
    out.push({ type: 'cast', x: c.x, y: c.y });
    return true;
  }
  if (g.time < c.castEnd) return true;
  c.castEnd = undefined;
  // Verletzt wird er wütend und greift öfter an.
  c.castAt = g.time + BOSS.castEvery * (c.rage ? BOSS.rageEvery : 1);
  if (look === 'beach') {
    out.push({ type: 'slam', x: c.x, y: c.y });
    if (Math.hypot(p.x - c.x, p.y - c.y) < BOSS.slamRadius) hitPlayer(g, BOSS.slamPlayer, 'crab', out);
    for (const b of g.buildings) if (!b.leak && b.kind !== 'trap' && distanceTo(b, c.x, c.y) < BOSS.slamRadius) b.hp -= BOSS.slamBuild;
  } else if (look === 'glow') {
    // Ring um den Boss: Wer nah herangeht, steht sicher.
    out.push({ type: 'slam', x: c.x, y: c.y, ring: true });
    const inRing = (d: number) => d > BOSS.ringIn && d < BOSS.ringOut;
    if (inRing(Math.hypot(p.x - c.x, p.y - c.y))) hitPlayer(g, BOSS.ringPlayer, 'jelly', out);
    for (const b of g.buildings) if (!b.leak && b.kind !== 'trap' && inRing(distanceTo(b, c.x, c.y))) b.hp -= BOSS.ringBuild;
    if (c.hp < maxHp(c) * 0.6 && g.crabs.filter((o) => o.kind === 'jelly').length < 5) g.crabs.push({ id: g.nextId++, kind: 'jelly', x: c.x + 1, y: c.y, hp: JELLY.hp, biteAt: 0, angle: 0, hurtAt: -9, leaving: false });
  } else if (look === 'jungle') {
    for (let i = 0; i < BOSS.spits; i++) {
      const a = c.angle + (i / BOSS.spits) * Math.PI * 2;
      g.shots.push({ id: g.nextId++, from: 'frog', x: c.x + Math.cos(a) * 0.9, y: c.y + Math.sin(a) * 0.9, vx: Math.cos(a) * FROG.spitSpeed, vy: Math.sin(a) * FROG.spitSpeed, left: 1.5 });
    }
    out.push({ type: 'spit', x: c.x, y: c.y });
  } else {
    out.push({ type: 'rumble' });
    for (let i = 0; i < BOSS.bombs; i++) {
      const a = random(g) * Math.PI * 2, r = i === 0 ? 0 : 1.6 + random(g) * 2.6;
      g.bombs.push({ id: g.nextId++, x: p.x + Math.cos(a) * r, y: p.y + Math.sin(a) * r, at: g.time + BOMB.warnSeconds * 0.75 + i * 0.16 });
    }
  }
  return true;
}

/** Kokoskanonen zielen auf den nächsten Angreifer in Reichweite. */
function fireTurrets(g: Game, out: GameEvent[]) {
  for (const b of g.buildings) {
    if (b.kind !== 'turret' || (b.readyAt ?? 0) > g.time) continue;
    const x = b.tx + 0.5, y = b.ty + 0.5;
    const c = g.crabs.filter((o) => !o.leaving && o.kind !== 'gold' && Math.hypot(o.x - x, o.y - y) < TURRET.range).sort((p, q) => Math.hypot(p.x - x, p.y - y) - Math.hypot(q.x - x, q.y - y))[0];
    if (!c) continue;
    b.readyAt = g.time + TURRET.seconds * (b.strong ? STRONG.turret : 1);
    b.aim = Math.atan2(c.y - y, c.x - x);
    g.shots.push({ id: g.nextId++, from: 'turret', x, y, vx: Math.cos(b.aim) * TURRET.speed, vy: Math.sin(b.aim) * TURRET.speed, left: (TURRET.range + 0.6) / TURRET.speed });
    out.push({ type: 'shoot', x, y });
  }
}

/** Die Leuchtqualle schwebt geradeaus über alles hinweg zum nächsten Feuer, sonst zum Spieler oder zum Boot. */
function moveJelly(g: Game, w: World, c: Crab, dt: number, fires: Building[], boat: Building | undefined, haste: number, out: GameEvent[]) {
  const p = g.player, from = (q: { x: number; y: number }) => Math.hypot(q.x - c.x, q.y - c.y);
  if (c.leaving) {
    c.castEnd = undefined;
    const a = Math.atan2(c.y - MAP / 2, c.x - MAP / 2);
    c.x += Math.cos(a) * JELLY.speed * 2 * dt; c.y += Math.sin(a) * JELLY.speed * 2 * dt;
    return;
  }
  if (c.castEnd !== undefined) {
    if (g.time < c.castEnd) return;
    c.castEnd = undefined;
    c.castAt = g.time + JELLY.every;
    out.push({ type: 'zap', x: c.x, y: c.y });
    if (from(p) < JELLY.zapRadius + PLAYER.radius) hitPlayer(g, JELLY.zapPlayer, 'jelly', out);
    for (const b of g.buildings) if (!b.leak && b.kind !== 'trap' && distanceTo(b, c.x, c.y) < JELLY.zapRadius) b.hp -= JELLY.zapBuild;
    return;
  }
  const lure = fires.map(centerOf).filter((q) => from(q) < JELLY.lure).sort((a, b) => from(a) - from(b))[0];
  const ship = boat && centerOf(boat), to = lure ?? (ship && from(ship) < from(p) * 0.7 ? ship : p), d = from(to);
  c.angle = Math.atan2(to.y - c.y, to.x - c.x);
  if (Math.min(d, from(p)) < JELLY.near && g.time >= (c.castAt ?? 0)) { c.castEnd = g.time + JELLY.charge; return; }
  if (d > 0.6) {
    // Schwimmt in Stößen, wie Quallen das tun.
    const v = JELLY.speed * haste * (0.55 + 0.9 * Math.max(0, Math.sin(g.time * 3.2 + c.id))) * dt;
    c.x += Math.cos(c.angle) * v; c.y += Math.sin(c.angle) * v;
  }
  for (const o of g.crabs) {
    const dx = c.x - o.x, dy = c.y - o.y, e = Math.hypot(dx, dy);
    if (o !== c && o.kind === 'jelly' && e > 0.001 && e < 0.9) { c.x += (dx / e) * dt; c.y += (dy / e) * dt; }
  }
}

function moveCrabs(g: Game, w: World, dt: number, out: GameEvent[]) {
  const c0 = clockAt(w.island.def, g.time);
  if (g.crabs.length === 0) return;
  if (!w.field || g.time - w.field.at > 0.4) w.field = { dist: flowField(g, w), at: g.time };
  const field = w.field.dist;
  const { solid, barrier } = tilesOf(g, w);
  const fires = g.buildings.filter((b) => b.kind === 'fire' && !b.out);
  const traps = g.buildings.filter((b) => b.kind === 'trap');
  const caps = w.island.def.counts.bounce ? g.objects.filter((o) => o.kind === 'bounce') : [];
  const evening = eveningNow(g), party = evening === 'disco' && dancing(g.time);
  const sky = weatherNow(g), fireRange = CRAB.fireRange * (sky === 'rain' || sky === 'storm' ? WEATHER.fireRange : 1), haste = sky === 'fog' || sky === 'ash' ? WEATHER.fogSpeed : evening === 'moon' ? MOON.crab : 1;
  const guided = g.crabs.some((c) => c.pest === 'guide');
  const p = g.player, prize = prizeOf(g), boat = prize?.leak ? undefined : prize;
  creamed(g, w, dt);
  for (const c of g.crabs) {
    const m = bodyOf(c.kind);
    if (c.kind === 'gold') { moveGold(g, w, c, dt, (dx, dy) => slide(c, dx, dy, 0.24, (tx, ty) => solid.has(ty * MAP + tx) || barrier.has(ty * MAP + tx))); continue; }
    c.leaving = !c0.night && !c.guard;
    if (c.burn && g.time < c.burn) {
      // Im Wasser geht das Feuer aus.
      if (depthAt(g, w, c.x, c.y) > 0.5) c.burn = undefined;
      else damageCrab(g, c, HONE.burn * dt, out, undefined, true);
    }
    if (c.kind === 'puffer') {
      if (c.leaving && !c.hitBack) c.fuse = undefined;
      const lands = c.flung && c.hitBack && g.crabs.some((o) => o !== c && o.hp > 0 && Math.hypot(o.x - c.x, o.y - c.y) < bodyOf(o.kind).radius + PUFFER.radius);
      if (lands || (c.fuse !== undefined && g.time >= c.fuse)) { burstPuffer(g, c, out); continue; }
      // Wer sich aufbläst, bleibt stehen.
      if (c.fuse !== undefined && !c.flung) continue;
    }
    if (c.flung) {
      if (g.time < c.flung.until) {
        const v = (c.kind === 'puffer' ? PUFFER.throwSpeed : BOUNCE.throwSpeed) * dt;
        slide(c, Math.cos(c.flung.to) * v, Math.sin(c.flung.to) * v, 0.24, (tx, ty) => solid.has(ty * MAP + tx) || barrier.has(ty * MAP + tx));
        continue;
      }
      c.flung = undefined;
    }
    if ((c.dazed ?? -1) > g.time) { c.biteAt = Math.max(c.biteAt, g.time + 0.4); continue; }
    if (party && c.kind !== 'boss' && !c.guard) { c.biteAt = Math.max(c.biteAt, g.time + 0.4); continue; }
    if (c.kind === 'jelly') { moveJelly(g, w, c, dt, fires, boat, haste, out); continue; }
    const cap = caps.length && c.kind !== 'boss' ? caps.find((o) => o.readyAt <= g.time && Math.hypot(o.tx + 0.5 - c.x, o.ty + 0.5 - c.y) < BOUNCE.reach) : undefined;
    if (cap) {
      cap.readyAt = g.time + BOUNCE.rest;
      c.flung = { to: Math.atan2(c.y - p.y, c.x - p.x), until: g.time + BOUNCE.throwSeconds };
      if (g.mission?.id === 'bounce') g.mission.found++;
      out.push({ type: 'bounce', x: cap.tx + 0.5, y: cap.ty + 0.5, who: 'crab' });
      damageCrab(g, c, BOUNCE.damage, out);
      continue;
    }
    let ax = 0, ay = 0;
    const toPlayer = Math.hypot(p.x - c.x, p.y - c.y);
    if (c.leaving) {
      // Morgens zurück ins Meer: dorthin, wo es am steilsten hinuntergeht.
      const h = w.island.heights;
      ax = heightAt(h, c.x - 1, c.y) - heightAt(h, c.x + 1, c.y);
      ay = heightAt(h, c.x, c.y - 1) - heightAt(h, c.x, c.y + 1);
      if (Math.abs(ax) + Math.abs(ay) < 0.01) ax = 1;
    } else {
      if (c.guard) {
        if (toPlayer > VISIT.guardSees) { c.angle = Math.atan2(c.y - c.guard.y || 1, c.x - c.guard.x); continue; }
      }
      if (c.kind === 'boss' && !c.rage && c.hp < maxHp(c) * BOSS.rage) enrage(g, w, c, out);
      if (c.kind === 'boss' && bossCasts(g, w, c, out)) continue;
      const spitAt = c.kind === 'frog' ? spitTarget(g, c, boat) : null;
      const canBite = c.kind !== 'frog' && toPlayer < PLAYER.radius + m.radius + 0.25;
      const tx = Math.floor(c.x), ty = Math.floor(c.y);
      let best = field[ty * MAP + tx] ?? Infinity, goal: [number, number] | null = null;
      for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
        const nx = tx + dx, ny = ty + dy;
        if (nx < 0 || ny < 0 || nx >= MAP || ny >= MAP) continue;
        const d = field[ny * MAP + nx];
        if (d < best) { best = d; goal = [nx, ny]; }
      }
      const wall = goal && barrier.get(goal[1] * MAP + goal[0]);
      const atBoat = boat && distanceTo(boat, c.x, c.y) < m.radius + 0.25 ? boat : undefined;
      const victim = canBite ? null : (wall && !wall.leak && distanceTo(wall, c.x, c.y) < m.radius + 0.25 ? wall : atBoat);
      if (spitAt) {
        c.angle = Math.atan2(spitAt.y - c.y, spitAt.x - c.x);
        if (c.biteAt < g.time - 1) c.biteAt = g.time + FROG.warnSeconds;
        else if (g.time >= c.biteAt) {
          c.biteAt = g.time + FROG.spitSeconds;
          g.shots.push({ id: g.nextId++, from: 'frog', x: c.x, y: c.y, vx: Math.cos(c.angle) * FROG.spitSpeed, vy: Math.sin(c.angle) * FROG.spitSpeed, left: 1.3 });
          out.push({ type: 'spit', x: c.x, y: c.y });
        }
      } else if (canBite || victim) {
        const t = victim ? centerOf(victim) : p;
        if (c.kind === 'puffer') {
          c.fuse = g.time + PUFFER.fuse;
          out.push({ type: 'puff', x: c.x, y: c.y, what: 'swell' });
          continue;
        }
        c.angle = Math.atan2(t.y - c.y, t.x - c.x);
        if (g.time >= c.biteAt) {
          c.biteAt = g.time + m.biteSeconds;
          if (victim) {
            victim.hp -= m.biteBuild;
            if (has(g, 'urchin') && (victim.kind === 'palisade' || victim.kind === 'wall' || victim.kind === 'gate')) damageCrab(g, c, PERK.thorns, out);
            out.push({ type: 'hit', x: c.x, y: c.y, what: victim.kind === 'wall' ? 'stone' : 'wood' });
          } else {
            hitPlayer(g, m.bitePlayer, 'crab', out);
          }
        }
      } else if (toPlayer < 1.6 && field[ty * MAP + tx] < 3) {
        ax = p.x - c.x; ay = p.y - c.y;
      } else if (goal) {
        ax = goal[0] + 0.5 - c.x; ay = goal[1] + 0.5 - c.y;
      }
    }
    const len = Math.hypot(ax, ay), warm = fires.some((f) => distanceTo(f, c.x, c.y) < fireRange * (f.strong ? STRONG.fireRange : 1));
    if (warm && !c.leaving && has(g, 'lighter')) damageCrab(g, c, PERK.burn * dt, out, undefined, true);
    if (len > 0) {
      const slow = (warm ? m.fireSlow : 1) * haste * (guided && urged(g, c) ? PEST.guideSpeed : 1);
      const v = ((c.kind === 'frog' ? FROG.speed * hop(g.time, c.id) : m.speed * (c.rage ? BOSS.rageSpeed : 1)) * slow * (c.leaving ? 1.6 : 1) * dt) / len;
      slide(c, ax * v, ay * v, 0.24, (tx, ty) => solid.has(ty * MAP + tx) || barrier.has(ty * MAP + tx));
      c.angle = Math.atan2(ay, ax);
    }
    for (const o of g.crabs) {
      if (o === c) continue;
      const dx = c.x - o.x, dy = c.y - o.y, d = Math.hypot(dx, dy);
      if (d > 0.001 && d < CRAB.radius * 2) slide(c, (dx / d) * dt, (dy / d) * dt, 0.24, (tx, ty) => solid.has(ty * MAP + tx) || barrier.has(ty * MAP + tx));
    }
    for (const t of traps) {
      if (t.hp <= 0 || (t.readyAt ?? 0) > g.time || !covers(t, Math.floor(c.x), Math.floor(c.y))) continue;
      t.hp--;
      t.readyAt = g.time + TRAP.cooldown;
      if (c.kind === 'hermit' && !c.cracked) crack(c, out);
      damageCrab(g, c, TRAP.damage * (t.strong ? STRONG.trap : 1), out, 'traps');
      out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab' });
    }
  }
  g.crabs = g.crabs.filter((c) => c.hp > 0 && !(c.leaving && depthAt(g, w, c.x, c.y) > 0.9));
}

/** Frösche springen: kurz sitzen, dann ein Satz. Im Mittel bleibt das Tempo gleich. */
export const hop = (time: number, id: number) => Math.max(0, Math.sin(time * 7 + id)) * Math.PI;

/** Wen ein Frosch von hier aus anspuckt: den Spieler zuerst, sonst das Boot. */
function spitTarget(g: Game, c: Crab, boat?: Building): { x: number; y: number } | null {
  const doll = g.buildings.find((b) => b.kind === 'puppet' && b.hp > 0 && distanceTo(b, c.x, c.y) < FROG.rangePlayer);
  if (doll) return centerOf(doll);
  if (Math.hypot(g.player.x - c.x, g.player.y - c.y) < FROG.rangePlayer) return g.player;
  return boat && distanceTo(boat, c.x, c.y) < FROG.rangeBoat ? centerOf(boat) : null;
}

function toss(g: Game, to: { x: number; y: number }, out: GameEvent[]) {
  if (g.items.nut < 1 || g.time - (g.nutAt ?? -9) < NUT.every) return;
  const p = g.player, d = Math.hypot(to.x - p.x, to.y - p.y), k = d > NUT.range ? NUT.range / d : 1;
  g.nutAt = g.time;
  g.items.nut--;
  (g.nuts ??= []).push({ id: g.nextId++, fx: p.x, fy: p.y, x: p.x + (to.x - p.x) * k, y: p.y + (to.y - p.y) * k, at: g.time + NUT.flight });
  out.push({ type: 'toss' });
}
/** Die Knallnuss trifft alle Angreifer im Umkreis, knackt Häuser und wirft sie zurück. Dem Spieler und Bauten tut sie nichts. */
function landNuts(g: Game, out: GameEvent[]) {
  if (!g.nuts?.length) return;
  for (const n of g.nuts) {
    if (g.time < n.at) continue;
    out.push({ type: 'bang', x: n.x, y: n.y });
    let struck = 0;
    for (const c of g.crabs) {
      const d = Math.hypot(c.x - n.x, c.y - n.y);
      if (c.hp <= 0 || d > NUT.radius + bodyOf(c.kind).radius) continue;
      struck++;
      if (c.kind === 'hermit' && !c.cracked) crack(c, out);
      const amount = c.kind === 'boss' ? NUT.boss : NUT.damage;
      damageCrab(g, c, amount, out);
      if (g.mission?.id === 'bangs' && c.hp <= 0) {
        // Nachschub: Manche Angreifer hatten selbst eine dabei.
        g.mission.found++;
        if (random(g) < NUT.back) g.drops.push({ id: g.nextId++, x: c.x, y: c.y + 0.3, item: 'nut' });
      }
      out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab', amount });
      if (c.kind !== 'boss' && c.kind !== 'gold') c.flung = { to: Math.atan2(c.y - n.y, c.x - n.x), until: g.time + NUT.throwSeconds };
    }
    g.bestNut = Math.max(g.bestNut ?? 0, struck);
  }
  g.nuts = g.nuts.filter((n) => g.time < n.at);
}

function sling(g: Game, angle: number, out: GameEvent[]) {
  if (!g.tools.includes('sling') || g.items.stone < 1 || g.time - g.slungAt < SLING.seconds) return;
  g.slungAt = g.time;
  g.items.stone--;
  for (const a of isHoned(g, 'sling') ? [angle, angle - HONE.spread, angle + HONE.spread] : [angle])
    g.shots.push({ id: g.nextId++, from: 'player', x: g.player.x, y: g.player.y, vx: Math.cos(a) * SLING.speed, vy: Math.sin(a) * SLING.speed, left: SLING.range / SLING.speed });
  out.push({ type: 'sling' });
}

/** Eigene Steine fliegen über Bauwerke hinweg, Froschspucke bleibt an ihnen hängen. */
function moveShots(g: Game, w: World, dt: number, out: GameEvent[]) {
  if (!g.shots.length) return;
  const { solid, barrier } = tilesOf(g, w);
  g.shots = g.shots.filter((s) => {
    s.left -= dt;
    s.x += s.vx * dt;
    s.y += s.vy * dt;
    const tile = Math.floor(s.y) * MAP + Math.floor(s.x);
    if (s.from !== 'frog') {
      const c = g.crabs.find((o) => o.hp > 0 && Math.hypot(o.x - s.x, o.y - s.y) < (o.kind === 'boss' ? 1.1 : 0.55));
      if (c) {
        const block = shielded(c, s.x - s.vx, s.y - s.vy), damage = (s.from === 'turret' ? TURRET.damage : SLING.damage) * (block ? HERMIT.shield : 1);
        damageCrab(g, c, damage, out, s.from === 'turret' ? undefined : 'sling');
        out.push({ type: 'hit', x: c.x, y: c.y, what: block ? 'stone' : 'crab', amount: Math.round(damage) });
        return false;
      }
      if (solid.has(tile)) out.push({ type: 'hit', x: s.x, y: s.y, what: 'stone' });
      return s.left > 0 && !solid.has(tile);
    }
    const p = g.player, b = barrier.get(tile);
    if (Math.hypot(p.x - s.x, p.y - s.y) < 0.45 && hitPlayer(g, FROG.spitPlayer, 'crab', out)) {
      out.push({ type: 'splat', x: s.x, y: s.y });
      return false;
    }
    if (b && !b.leak) b.hp -= FROG.spitBuild;
    if (b || solid.has(tile) || s.left <= 0) {
      out.push({ type: 'splat', x: s.x, y: s.y });
      return false;
    }
    return true;
  });
}

/** Regen gießt die Beeren, im Gewitter schlagen Blitze ein. Der Kreis warnt vorher, und auch Angreifer werden getroffen. */
function weather(g: Game, dt: number) {
  const sky = weatherNow(g);
  if (sky !== 'rain' && sky !== 'storm') return;
  for (const o of g.objects) if (o.kind === 'berry' && o.readyAt > g.time) o.readyAt -= dt * (WEATHER.regrow - 1);
  if (sky !== 'storm' || weatherStrength(g) < 1) return;
  if (g.nextBombAt < g.time - 5) g.nextBombAt = g.time + 1;
  if (g.time < g.nextBombAt) return;
  g.nextBombAt = g.time + WEATHER.boltEvery * (0.7 + random(g) * 0.6);
  for (let i = 0; i < 2; i++) {
    const a = random(g) * Math.PI * 2, r = i === 0 ? random(g) * 1.6 : 2.5 + random(g) * 3.5;
    g.bombs.push({ id: g.nextId++, x: g.player.x + Math.cos(a) * r, y: g.player.y + Math.sin(a) * r, at: g.time + WEATHER.boltWarn + i * 0.3, bolt: true });
  }
}

/** Der Vulkan schleudert Brocken in die Nähe des Spielers. Wo sie landen, bleibt manchmal Obsidian liegen. */
function erupt(g: Game, w: World, out: GameEvent[]) {
  const def = w.island.def, day = clockAt(def, g.time).day;
  if (def.eruptions && g.time >= g.nextBombAt) {
    g.nextBombAt = g.time + def.eruptions[day] * (0.8 + random(g) * 0.4);
    out.push({ type: 'rumble' });
    for (let i = 0; i < 2 + Math.floor(day / 2); i++) {
      const a = random(g) * Math.PI * 2, r = i === 0 ? random(g) : 1.5 + random(g) * BOMB.spread;
      g.bombs.push({ id: g.nextId++, x: g.player.x + Math.cos(a) * r, y: g.player.y + Math.sin(a) * r, at: g.time + BOMB.warnSeconds + i * 0.35 });
    }
  }
  g.bombs = g.bombs.filter((b) => {
    if (g.time < b.at) return true;
    if (b.bolt) {
      const hit = (x: number, y: number) => Math.hypot(x - b.x, y - b.y) < WEATHER.boltRadius;
      out.push({ type: 'impact', x: b.x, y: b.y, wet: false, bolt: true });
      if (hit(g.player.x, g.player.y)) hitPlayer(g, WEATHER.boltPlayer, 'bolt', out);
      for (const c of g.crabs) if (hit(c.x, c.y)) damageCrab(g, c, c.kind === 'boss' ? WEATHER.boltBoss : WEATHER.boltCreature, out, 'bolt');
      return false;
    }
    const wet = depthAt(g, w, b.x, b.y) > 0.1, near = (x: number, y: number) => Math.hypot(x - b.x, y - b.y) < BOMB.radius;
    out.push({ type: 'impact', x: b.x, y: b.y, wet });
    if (near(g.player.x, g.player.y)) hitPlayer(g, BOMB.player, 'lava', out);
    for (const c of g.crabs) if (c.kind !== 'boss' && near(c.x, c.y)) damageCrab(g, c, BOMB.creature, out, 'bombs');
    for (const q of g.buildings) if (!q.leak && q.kind !== 'trap' && distanceTo(q, b.x, b.y) < BOMB.radius * 0.6) q.hp -= BOMB.build;
    const tx = Math.floor(b.x), ty = Math.floor(b.y), { solid } = tilesOf(g, w);
    // Ringsum muss ein Feld frei bleiben, sonst mauern die Brocken den Spieler ein.
    let taken = [g.player, ...g.crabs].some((q) => Math.hypot(q.x - tx - 0.5, q.y - ty - 0.5) < 1.1) || g.objects.some((o) => o.tx === tx && o.ty === ty);
    for (let y = ty - 1; y <= ty + 1; y++) for (let x = tx - 1; x <= tx + 1; x++) if (solid.has(y * MAP + x) || g.buildings.some((q) => covers(q, x, y))) taken = true;
    if (!wet && !taken && random(g) < BOMB.obsidianChance) {
      g.objects.push({ id: g.nextId++, kind: 'obsidian', tx, ty, hits: 0, readyAt: 0, look: random(g) });
      mapChanged(w);
    }
    return false;
  });
}

/** Der Gummi-Urlauber platzt: Alle ringsum fliegen zurück. */
function pop(g: Game, at: { x: number; y: number }, out: GameEvent[]) {
  out.push({ type: 'pop', ...at });
  for (const c of g.crabs) {
    if (c.hp <= 0 || c.leaving || c.kind === 'gold' || Math.hypot(c.x - at.x, c.y - at.y) > PUPPET.radius + bodyOf(c.kind).radius) continue;
    if (c.kind !== 'boss' && c.kind !== 'jelly') c.flung = { to: Math.atan2(c.y - at.y, c.x - at.x), until: g.time + BOUNCE.throwSeconds };
    damageCrab(g, c, PUPPET.damage, out);
    out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab', amount: PUPPET.damage });
  }
}

/** Absprung und Landung der Arschbombe. In der Luft ist man unverwundbar. */
function splash(g: Game, w: World, wanted: boolean, out: GameEvent[]) {
  const p = g.player;
  if (wanted && (p.wumms ?? 0) >= 1 && !leaping(g) && !dashing(g) && !bouncing(g) && depthAt(g, w, p.x, p.y) < DEEP) {
    p.wumms = 0;
    p.leapAt = g.time;
    out.push({ type: 'leap' });
    return;
  }
  if (p.leapAt === undefined || leaping(g)) return;
  p.leapAt = undefined;
  let hits = 0;
  for (const c of g.crabs) {
    if (c.hp <= 0 || c.kind === 'gold' || Math.hypot(c.x - p.x, c.y - p.y) > SPLASH.radius * (has(g, 'pool') ? GADGET.poolRadius : 1) + bodyOf(c.kind).radius) continue;
    hits++;
    if (c.kind === 'hermit' && !c.cracked) crack(c, out);
    const amount = c.kind === 'boss' ? SPLASH.boss : SPLASH.damage;
    if (c.kind !== 'boss' && c.kind !== 'jelly') c.flung = { to: Math.atan2(c.y - p.y, c.x - p.x), until: g.time + SPLASH.throwSeconds };
    damageCrab(g, c, amount, out);
    out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab', amount });
  }
  // Der Treffer selbst lädt nicht gleich die nächste auf.
  p.wumms = 0;
  g.bestSplash = Math.max(g.bestSplash ?? 0, hits);
  out.push({ type: 'splash', x: p.x, y: p.y, hits, wet: depthAt(g, w, p.x, p.y) > 0.05 });
}

/** Zerstörtes wegräumen. Das Boot geht nie verloren, es muss nur geflickt werden. */
function wreckage(g: Game, w: World, out: GameEvent[]) {
  for (const b of g.buildings) {
    if (b.hp > 0) continue;
    if (b.kind === 'boat') {
      if (b.leak) continue;
      b.leak = true;
      g.log.leaks++;
      b.hp = 0;
      w.field = undefined;
      out.push({ type: 'boatDamaged' });
    } else if (b.kind === 'puppet') pop(g, centerOf(b), out);
    else {
      // Fallen nutzen sich von selbst ab, das zählt nicht als Verlust.
      if (b.kind !== 'trap') g.lost = (g.lost ?? 0) + 1;
      out.push({ type: 'broken', ...centerOf(b) });
    }
  }
  const standing = g.buildings.filter((b) => b.hp > 0 || b.kind === 'boat');
  if (standing.length !== g.buildings.length) {
    g.buildings = standing;
    mapChanged(w);
  }
}

/** Kann der Spieler gerade die Flut rufen? Am letzten Tag nicht, wenn die das Ende wäre. */
export const canRush = (g: Game, w: World) => {
  const c = clockAt(w.island.def, g.time);
  return g.phase === 'playing' && !c.night && (c.day < w.island.def.waves.length - 1 || !sinks(w.island.def));
};
/** Ruft die Flut oder nimmt den Ruf zurück. */
export function toggleRush(g: Game, w: World): boolean {
  g.rush = canRush(g, w) && !g.rush;
  return g.rush;
}
/** Zeitraffer gegen Leerlauf: am Tag auf Wunsch, nachts von selbst, sobald alle Angreifer besiegt sind. */
function hurry(g: Game, c: Clock, def: IslandDef, dt: number, out: GameEvent[]) {
  const last = c.day === def.waves.length - 1 && sinks(def);
  if (last || (c.night ? g.spawned < crowdOf(g, c.day) || g.crabs.length > 0 : !g.rush)) return;
  // Kommt der Boss noch, geht es nur schneller bis zu seinem Auftritt.
  const chief = c.night && !!bossOn(def, c.day) && !bossWas(g, def, c.day);
  if (c.night && !g.rush && !chief) {
    g.rush = true;
    out.push({ type: 'cleared' });
  }
  const extra = Math.max(0, Math.min(dt * (c.night ? 14 : 24), c.secondsLeft - dt));
  g.time += extra;
  g.skipped += extra;
  g.nextBombAt += extra;
}

/** Ein Zeitschritt. Verändert den Zustand und meldet, was passiert ist. */
export function update(g: Game, w: World, input: Input, dt: number): GameEvent[] {
  const out: GameEvent[] = [];
  if (g.phase !== 'playing') return out;
  const def = w.island.def, before = clockAt(def, g.time);
  g.time += dt;
  hurry(g, before, def, dt, out);
  const now = clockAt(def, g.time);
  if (now.night && !before.night) {
    g.rush = false;
    startNight(g);
    out.push({ type: 'night', index: now.day });
  }
  if (!now.night && before.night) {
    rateNight(g, !!g.rush);
    g.rush = false;
    out.push({ type: 'day', index: now.day });
    washAshore(g, w, out);
    if (has(g, 'service')) {
      for (const b of g.buildings) { b.hp = Math.max(b.hp, fullHp(b)); if (b.kind === 'fire' && tileHeight(w.island.heights, b.tx, b.ty) > seaLevel(def, g.time)) b.out = false; }
      out.push({ type: 'service' });
    }
    rollOffer(g);
    if (g.offer) out.push({ type: 'offer' });
  }
  visits(g, w, out);
  placeBuoy(g, w, out);
  placeTaxi(g, w, out);
  placeBall(g, w);
  takePhotos(g, out);
  surf(g, w, dt, () => hitPlayer(g, SURF.shark.bite, 'shark', out), out);
  movePlayer(g, w, input, dt, out);
  splash(g, w, !!input.splash, out);
  drive(g, (c) => bodyOf(c.kind).radius, (c, amount) => { if (c.kind === 'hermit' && !c.cracked) crack(c, out); damageCrab(g, c, amount, out); out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab', amount }); }, out);
  if (g.ball) {
    const { solid, barrier } = tilesOf(g, w), wall = (x: number, y: number) => x < 1 || y < 1 || x > MAP - 1 || y > MAP - 1 || solid.has(Math.floor(y) * MAP + Math.floor(x)) || barrier.has(Math.floor(y) * MAP + Math.floor(x)) || isLava(w.island, Math.floor(x), Math.floor(y));
    rollBall(g, dt, (x, y) => depthAt(g, w, x, y), wall, (c) => bodyOf(c.kind).radius, (c, amount) => { charge(g, amount * SPLASH.perDamage); damageCrab(g, c, amount, out); out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab', amount }); }, out);
  }
  if (input.swing && !leaping(g)) swing(g, w, out);
  tasks(g, w, out);
  fishing(g, w, out);
  bottles(g, w, out);
  if (input.toss) toss(g, input.toss, out);
  landNuts(g, out);
  if (input.sling != null) sling(g, input.sling, out);
  frisbee(g, (c) => bodyOf(c.kind).radius, (c, amount) => { damageCrab(g, c, amount, out); out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab', amount }); });
  g.crabs = g.crabs.filter((c) => c.hp > 0);
  moveGull(g, w, dt, out, (c, amount) => { damageCrab(g, c, amount, out); out.push({ type: 'hit', x: c.x, y: c.y, what: 'crab', amount }); });
  needs(g, dt, out);
  flood(g, w, out);
  spawnCrabs(g, w, out);
  spawnBoss(g, w, out);
  if (g.phase === 'playing') moveCrabs(g, w, dt, out);
  if (g.phase === 'playing') fireTurrets(g, out);
  if (g.phase === 'playing') moveShots(g, w, dt, out);
  if (g.phase === 'playing') weather(g, dt);
  if (g.phase === 'playing') erupt(g, w, out);
  wreckage(g, w, out);
  judge(g, w, out);
  if (g.phase === 'playing' && g.time >= totalSeconds(def)) hurt(g, 1000, 'flood', out);
  return out;
}
