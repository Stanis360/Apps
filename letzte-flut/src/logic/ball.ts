import { clockAt } from './clock';
import type { Crab, Game, GameEvent, World } from './state';
import { spot } from './visits';

/** Strandball: Ein Schlag schießt ihn weg. Er prallt von Angreifer zu Angreifer und kommt zum Spieler zurück. */
export const BALL = {
  radius: 0.34, kick: 12.5, reach: 1.7, arc: 1.25, nudge: 4.2, top: 13,
  /** Bremsen je Sekunde an Land und im Wasser, und wie schnell er auf dem Wasser zum Spieler treibt. */
  drag: 1.05, wet: 1.8, drift: 1.1,
  /** Erst ab diesem Tempo tut er weh. Derselbe Angreifer erst nach einer kurzen Pause wieder. */
  fast: 4, damage: 13, boss: 9, again: 0.6, keep: 0.88, pass: 5.5, throwSeconds: 0.14,
};
export interface Ball { x: number; y: number; vx: number; vy: number; /** Treffer seit dem letzten Schlag. */ hits: number; seen?: boolean; from?: number; /** Unterwegs nach einem Schlag, noch nicht zurückgerollt. */ out?: boolean; /** Angreifer, zu dem er gerade unterwegs ist. */ to?: number }

const aimAt = (b: Ball, x: number, y: number, v: number) => { const a = Math.atan2(y - b.y, x - b.x); b.vx = Math.cos(a) * v; b.vy = Math.sin(a) * v; };

/** Einer je Insel, nicht weit vom Start. In Missionen keiner. */
export function placeBall(g: Game, w: World) {
  if (g.mission || g.balled || clockAt(w.island.def, g.time).night) return;
  g.balled = true;
  // Der Zufall des Spiels bleibt unberührt.
  const keep = g.rng;
  g.rng = (g.seed ^ 0xba11) >>> 0;
  const at = spot(g, w, 3, 7, 0.1, 3) ?? spot(g, w, 2, 14, 0.1, 9);
  g.rng = keep;
  if (at) g.ball = { x: at.tx + 0.5, y: at.ty + 0.5, vx: 0, vy: 0, hits: 0 };
}

/** Beim Schlag: Liegt der Ball vor dem Spieler, fliegt er in Blickrichtung los. */
export function kick(g: Game, out: GameEvent[]) {
  const b = g.ball, p = g.player;
  if (!b) return;
  const dx = b.x - p.x, dy = b.y - p.y, d = Math.hypot(dx, dy), gap = Math.abs(((Math.atan2(dy, dx) - p.facing + Math.PI * 3) % (Math.PI * 2)) - Math.PI);
  if (d > BALL.reach || (d > 0.7 && gap > BALL.arc)) return;
  b.vx = Math.cos(p.facing) * BALL.kick; b.vy = Math.sin(p.facing) * BALL.kick;
  b.hits = 0; b.from = g.time; b.to = undefined; b.out = true;
  out.push({ type: 'ball', what: 'kick', x: b.x, y: b.y, hits: 0 });
}

export function rollBall(g: Game, dt: number, depth: (x: number, y: number) => number, wall: (x: number, y: number) => boolean, radius: (c: Crab) => number, strike: (c: Crab, amount: number) => void, out: GameEvent[]) {
  const b = g.ball, p = g.player;
  if (!b) return;
  if (!b.seen && Math.hypot(b.x - p.x, b.y - p.y) < 2.6) { b.seen = true; out.push({ type: 'ball', what: 'near', x: b.x, y: b.y, hits: 0 }); }
  const wet = depth(b.x, b.y) > 0.25, slow = Math.exp(-(wet ? BALL.wet : BALL.drag) * dt);
  b.vx *= slow; b.vy *= slow;
  let v = Math.hypot(b.vx, b.vy);
  // Weit daneben: Der Wind bringt ihn ein Mal zurück.
  const gone = Math.hypot(b.x - p.x, b.y - p.y);
  if (b.out && v < 2.5) { b.out = false; if (gone > 4 && !wet) { v = Math.min(BALL.top, gone * BALL.drag + 0.4); aimAt(b, p.x, p.y, v); } }
  if (v < 0.35) { b.vx = b.vy = v = 0; }
  if (wet && v < BALL.drift) aimAt(b, p.x, p.y, BALL.drift);
  // Dagegenlaufen: Er rollt vor den Füßen her.
  const near = Math.hypot(b.x - p.x, b.y - p.y);
  if (p.moving && v < BALL.nudge && near < BALL.radius + 0.34) { const a = near > 0.05 ? Math.atan2(b.y - p.y, b.x - p.x) : p.facing; b.vx = Math.cos(a) * BALL.nudge; b.vy = Math.sin(a) * BALL.nudge; }
  const mark = b.to !== undefined && v > BALL.fast ? g.crabs.find((c) => c.id === b.to && c.hp > 0 && !c.leaving) : undefined;
  if (mark) aimAt(b, mark.x, mark.y, v); else b.to = undefined;
  // Steckt er schon in etwas fest, etwa unter einem neuen Zaun, darf er heraus.
  const stuck = wall(b.x, b.y), nx = b.x + b.vx * dt, ny = b.y + b.vy * dt;
  let hit = false;
  if (!stuck && wall(nx + Math.sign(b.vx) * BALL.radius, b.y)) { b.vx *= -0.8; hit = true; } else b.x = nx;
  if (!stuck && wall(b.x, ny + Math.sign(b.vy) * BALL.radius)) { b.vy *= -0.8; hit = true; } else b.y = ny;
  v = Math.hypot(b.vx, b.vy);
  if (hit) b.to = undefined;
  if (hit && v > 2) out.push({ type: 'ball', what: 'wall', x: b.x, y: b.y, hits: b.hits });
  if (v < BALL.fast) return;
  for (const c of g.crabs) {
    if (c.hp <= 0 || c.leaving || g.time - (c.balled ?? -9) < BALL.again || Math.hypot(c.x - b.x, c.y - b.y) > BALL.radius + radius(c)) continue;
    c.balled = g.time;
    b.hits++;
    g.bestBall = Math.max(g.bestBall ?? 0, b.hits);
    if (c.kind !== 'boss' && c.kind !== 'jelly' && c.kind !== 'brute') c.flung = { to: Math.atan2(b.vy, b.vx), until: g.time + BALL.throwSeconds };
    strike(c, c.kind === 'boss' ? BALL.boss : BALL.damage);
    // Weiter zum Nächsten, sonst zurück zum Spieler.
    const next = g.crabs.filter((o) => o !== c && o.hp > 0 && !o.leaving && g.time - (o.balled ?? -9) >= BALL.again && Math.hypot(o.x - b.x, o.y - b.y) < BALL.pass)
      .sort((o, q) => Math.hypot(o.x - b.x, o.y - b.y) - Math.hypot(q.x - b.x, q.y - b.y))[0], goal = next ?? p;
    b.to = next?.id;
    aimAt(b, goal.x, goal.y, Math.min(BALL.top, v * BALL.keep));
    out.push({ type: 'ball', what: 'hit', x: c.x, y: c.y, hits: b.hits });
    return;
  }
}
