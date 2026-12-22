import type Phaser from 'phaser';
import { audio } from '../audio';
import { BALANCE } from '../logic/balance';
import { nearestFloor } from '../logic/cave';
import { depthMult } from '../logic/endless';
import { geyserWarns, isLava, makeGeysers, onFloor, stepGeyser, WormCycle, type Geyser } from '../logic/glut';
import { dangerMult } from '../logic/prestige';
import { T } from '../texts/de';
import { ENEMY_RADIUS, type Enemy, type RunScene } from './RunScene';

const G = BALANCE.geysir, P = BALANCE.pfuetze, S = BALANCE.springer, W = BALANCE.glutwurm;
/** Körper des Spielers, zählt bei Flächentreffern mit. */
const BODY = 13;

interface Puddle { x: number; y: number; r: number; until: number }
/** Fliegender Lavabrocken des Wurms. */
/** dmg: Wutfaktor des Wurms beim Spucken. */
interface Lob { fx: number; fy: number; x: number; y: number; t: number; dmg: number }
interface Leap { fx: number; fy: number; x: number; y: number; t: number }
interface Worm { e: Enemy; cycle: WormCycle; hole: Phaser.GameObjects.Image; trailMs: number }
type Pt = { x: number; y: number };

/** Alles, was nur die Glutkammern können: Lava, Geysire, Pfützen, Springer und der Glutwurm. */
export class GlutCave {
  readonly geysers: (Geyser & { img: Phaser.GameObjects.Image })[];
  puddles: Puddle[] = [];
  lobs: Lob[] = [];
  worm: Worm | null = null;
  /** Zähler für den Rauchtest. */
  bursts = 0;
  dazes = 0;
  leaps = 0;
  private leaping = new Map<Enemy, Leap>();
  private tickMs = 0;
  private bubbleMs = 0;
  private lavaTiles: Pt[] = [];
  private ground: Phaser.GameObjects.Graphics;
  private air: Phaser.GameObjects.Graphics;

  constructor(private run: RunScene) {
    this.drawLakes();
    this.geysers = makeGeysers(run.map, run.rng).map((g) => ({ ...g, img: run.add.image(g.x, g.y, 'geysir').setDepth(2) }));
    this.ground = run.add.graphics().setDepth(3.5);
    this.air = run.add.graphics().setDepth(12);
  }

  private get now() { return this.run.state.timeSec; }
  /** Die Höhle soll auch bei Gefahr und Tiefe noch etwas ausrichten. */
  private get enemyScale() { return dangerMult(this.run.danger).hp * depthMult(this.run.depth).hp; }
  private get playerScale() { return dangerMult(this.run.danger).dmg * depthMult(this.run.depth).dmg; }

  private playerWithin(at: Pt, r: number) {
    return Math.hypot(this.run.player.x - at.x, this.run.player.y - at.y) <= r;
  }

  /** Seen als runde, zusammengewachsene Flecken; je See ein Bild. */
  private drawLakes() {
    const run = this.run, m = run.map, seen = new Set<number>();
    let n = 0;
    for (let y = 0; y < m.height; y++) for (let x = 0; x < m.width; x++) {
      if (m.tiles[y][x] !== 'lava' || seen.has(y * m.width + x)) continue;
      const lake: Pt[] = [], todo = [{ x, y }];
      seen.add(y * m.width + x);
      while (todo.length) {
        const t = todo.pop()!;
        lake.push(t);
        for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
          const nx = t.x + dx, ny = t.y + dy, k = ny * m.width + nx;
          if (m.tiles[ny]?.[nx] === 'lava' && !seen.has(k)) { seen.add(k); todo.push({ x: nx, y: ny }); }
        }
      }
      const x0 = Math.min(...lake.map((t) => t.x)) - 2, y0 = Math.min(...lake.map((t) => t.y)) - 2;
      const w = (Math.max(...lake.map((t) => t.x)) - x0 + 3) * 32, h = (Math.max(...lake.map((t) => t.y)) - y0 + 3) * 32;
      const g = run.make.graphics({ x: 0, y: 0 }, false);
      // Kreise je Feld, dazwischen aufgefüllt: ergibt einen glatten, runden Umriss
      const blob = (tiles: Pt[], r: number, color: number, alpha = 1) => {
        const has = (x: number, y: number) => tiles.some((t) => t.x === x && t.y === y);
        g.fillStyle(color, alpha);
        for (const t of tiles) {
          const cx = (t.x - x0 + 0.5) * 32, cy = (t.y - y0 + 0.5) * 32, right = has(t.x + 1, t.y), down = has(t.x, t.y + 1);
          g.fillCircle(cx, cy, r);
          if (right) g.fillRect(cx, cy - r, 32, 2 * r);
          if (down) g.fillRect(cx - r, cy, 2 * r, 32);
          if (right && down && has(t.x + 1, t.y + 1)) g.fillRect(cx, cy, 32, 32);
        }
      };
      for (const [r, alpha] of [[48, 0.05], [36, 0.07]]) { g.fillStyle(0xff6a1f, alpha); for (const t of lake) g.fillCircle((t.x - x0 + 0.5) * 32, (t.y - y0 + 0.5) * 32, r); }
      blob(lake, 24, 0x1c0f13);
      blob(lake, 20, 0xc9300c);
      blob(lake, 15, 0xff7a2b);
      // hell nur dort, wo rundum Lava ist
      blob(lake.filter((t) => [[1, 0], [-1, 0], [0, 1], [0, -1]].every(([dx, dy]) => m.tiles[t.y + dy][t.x + dx] === 'lava')), 15, 0xffb03a);
      const key = `lavasee-${n++}`;
      if (run.textures.exists(key)) run.textures.remove(key);
      g.generateTexture(key, w, h);
      g.destroy();
      run.add.image(x0 * 32, y0 * 32, key).setOrigin(0).setDepth(1);
      this.lavaTiles.push(...lake.map((t) => ({ x: (t.x + 0.5) * 32, y: (t.y + 0.5) * 32 })));
    }
  }

  update(dt: number) {
    const run = this.run;
    if (isLava(run.map, run.player.x, run.player.y)) run.hurtPlayer(BALANCE.lava.dps * dt);
    for (const g of this.geysers) {
      if (stepGeyser(g, dt)) this.burst(g);
      if (run.over) return;
    }
    this.updateLobs(dt);
    this.updatePuddles(dt);
    if (run.over) return;
    if (this.worm) this.updateWorm(this.worm, dt);
    if (run.over) return;
    this.draw(dt);
  }

  private seen(at: Pt, pad = 120) {
    const v = this.run.cameras.main.worldView;
    return at.x > v.x - pad && at.x < v.right + pad && at.y > v.y - pad && at.y < v.bottom + pad;
  }

  /** Geysir bricht aus: trifft alle im Kreis, den Spieler schwächer. */
  private burst(g: Geyser) {
    const run = this.run;
    g.left = G.everySec;
    this.bursts++;
    if (this.seen(g)) {
      audio.play('hitzestoss');
      this.splash(g, G.radius, 26);
    }
    if (this.playerWithin(g, G.radius + BODY)) run.hurtPlayer(G.playerDamage * this.playerScale);
    for (const e of run.activeEnemies()) {
      if (Math.hypot(e.x - g.x, e.y - g.y) > G.radius + ENEMY_RADIUS[e.kind]) continue;
      run.damageEnemy(e, G.enemyDamage * this.enemyScale);
      if (run.over) return;
    }
  }

  private splash(at: Pt, r: number, n: number) {
    const run = this.run;
    const ring = run.add.circle(at.x, at.y, r, 0xff8a2b, 0.5).setStrokeStyle(6, 0xffe9a8, 0.9).setDepth(12).setScale(0.3);
    run.tweens.add({ targets: ring, scale: 1, alpha: 0, duration: 380, ease: 'Quad.easeOut', onComplete: () => ring.destroy() });
    const p = run.add.particles(at.x, at.y, 'spark', { speed: { min: 60, max: r * 3.2 }, lifespan: 450, scale: { start: 1.6, end: 0 }, emitting: false, tint: [0xffd24a, 0xff7a2b, 0xd93a10] }).setDepth(12);
    p.explode(n);
    run.time.delayedCall(550, () => p.destroy());
  }

  private puddle(x: number, y: number, r: number = P.radius) {
    if (this.puddles.length >= P.max) this.puddles.shift();
    this.puddles.push({ x, y, r, until: this.now + P.sec });
  }

  /** Ein Gegner ist gestorben: der Glutkäfer läuft aus. */
  onKill(e: Enemy) {
    this.leaping.delete(e);
    if (e.kind === 'glutkaefer') this.puddle(e.x, e.y);
  }

  private updatePuddles(dt: number) {
    const run = this.run;
    this.puddles = this.puddles.filter((p) => p.until > this.now);
    // mehrere Pfützen übereinander zählen nur einmal
    if (this.puddles.some((p) => this.playerWithin(p, p.r))) run.hurtPlayer(P.playerDps * this.playerScale * dt);
    this.tickMs += dt * 1000;
    if (this.tickMs < P.tickMs) return;
    this.tickMs -= P.tickMs;
    if (!this.puddles.length) return;
    const dmg = (P.enemyDps * this.enemyScale * P.tickMs) / 1000;
    for (const e of run.activeEnemies()) {
      // der Wurm badet in seiner eigenen Lava
      if (e.kind === 'glutwurm' || !this.puddles.some((p) => Math.hypot(p.x - e.x, p.y - e.y) <= p.r)) continue;
      run.damageEnemy(e, dmg);
      if (run.over) return;
    }
  }

  // ---- Magmaspringer ----

  /** Sprung und Wurm bewegen sich selbst; true = die übliche Bewegung entfällt. */
  moves(e: Enemy, dt: number): boolean {
    if (e.kind === 'glutwurm') { e.setVelocity(0, 0); return true; }
    if (e.kind !== 'springer') return false;
    const leap = this.leaping.get(e);
    if (!leap) {
      e.shotMs += dt * 1000;
      const p = this.run.player;
      if (e.stunUntil > this.now || e.shotMs < S.everySec * 1000 || Math.hypot(p.x - e.x, p.y - e.y) > S.range) return false;
      const to = onFloor(this.run.map, p.x, p.y) ? { x: p.x, y: p.y } : nearestFloor(this.run.map, p.x, p.y);
      this.leaping.set(e, { fx: e.x, fy: e.y, ...to, t: 0 });
      e.setVelocity(0, 0).setRotation(Math.atan2(to.y - e.y, to.x - e.x));
      return true;
    }
    if (!e.hidden && e.stunUntil > this.now) { this.leaping.delete(e); return false; }
    leap.t += dt;
    e.setVelocity(0, 0);
    if (leap.t < S.crouchSec) return true;
    const k = Math.min(1, (leap.t - S.crouchSec) / S.flightSec);
    if (!e.hidden) {
      // in der Luft unverwundbar und berührungslos
      leap.fx = e.x; leap.fy = e.y;
      e.hidden = true;
      e.body!.enable = false;
      e.setDepth(11);
    }
    const lift = Math.sin(k * Math.PI);
    e.setPosition(leap.fx + (leap.x - leap.fx) * k, leap.fy + (leap.y - leap.fy) * k - lift * 46).setScale(1 + lift * 0.5);
    if (k < 1) return true;
    this.leaping.delete(e);
    this.leaps++;
    e.hidden = false;
    e.shotMs = 0;
    e.setScale(1).setDepth(5);
    e.enableBody(true, leap.x, leap.y, true, true);
    if (this.seen(leap)) this.splash(leap, S.radius, 6);
    if (this.playerWithin(leap, S.radius + BODY)) this.run.hurtPlayer(S.damage * this.run.enemyDmg);
    return true;
  }

  // ---- Glutwurm ----

  addWorm(e: Enemy) {
    this.worm = { e, cycle: new WormCycle(), hole: this.run.add.image(e.x, e.y, 'wurmloch').setDepth(4).setVisible(false), trailMs: 0 };
    this.dive(this.worm);
  }

  private dive(w: Worm) {
    w.e.hidden = true;
    w.e.body!.enable = false;
    w.e.setVisible(false);
    w.hole.setVisible(false);
  }

  private updateWorm(w: Worm, dt: number) {
    const run = this.run, e = w.e, p = run.player;
    if (!e.active) { w.hole.destroy(); this.worm = null; return; }
    const d = Math.hypot(p.x - e.x, p.y - e.y);
    if (w.cycle.phase === 'graben' && d > 4) {
      // gräbt durch Fels; ist er weit weg, holt er auf
      const v = Math.min(Math.max(e.speed, d * 0.8) * dt, d);
      e.setPosition(e.x + ((p.x - e.x) / d) * v, e.y + ((p.y - e.y) / d) * v);
      w.trailMs += dt * 1000;
      if (w.trailMs > 70 && this.seen(e)) { w.trailMs = 0; this.dirt(e); }
    }
    const ev = w.cycle.update(dt, d < 40);
    if (ev === 'warnen') {
      const at = onFloor(run.map, e.x, e.y) ? e : nearestFloor(run.map, e.x, e.y);
      e.setPosition(at.x, at.y);
    } else if (ev === 'ausbruch') {
      e.hidden = false;
      e.enableBody(true, e.x, e.y, true, true);
      w.hole.setPosition(e.x, e.y).setVisible(true);
      e.setScale(0.3);
      run.tweens.add({ targets: e, scale: 1, duration: 200, ease: 'Back.easeOut' });
      this.splash(e, W.burstRadius, 20);
      audio.play('hitzestoss');
      run.cameras.main.shake(200, 0.006);
      if (this.playerWithin(e, W.burstRadius + BODY)) run.hurtPlayer(W.burstDamage * run.enemyDmg * e.rageDmg);
      this.lure(w);
    } else if (ev === 'spucken') this.spit(e);
    else if (ev === 'abtauchen') this.dive(w);
    if (w.cycle.phase === 'oben' && !w.cycle.dazed) e.setRotation(Math.atan2(p.y - e.y, p.x - e.x));
  }

  /** Neben einem Geysir aufgetaucht: der bricht sofort aus und macht den Wurm benommen. */
  private lure(w: Worm) {
    const e = w.e;
    const g = this.geysers.find((o) => Math.hypot(o.x - e.x, o.y - e.y) <= W.geyserRange);
    if (!g) return;
    this.dazes++;
    w.cycle.daze();
    e.stunUntil = this.now + W.dazeSec;
    this.run.events.emit('hint', T.hud.wormDazed, '#ffe14d');
    this.burst(g);
  }

  private spit(e: Enemy) {
    const run = this.run, p = run.player;
    for (let i = 0; i < W.spitCount; i++) {
      const a = run.rng() * Math.PI * 2, d = i ? 45 + run.rng() * (W.spitSpread - 45) : 0;
      const to = { x: p.x + Math.cos(a) * d, y: p.y + Math.sin(a) * d };
      if (onFloor(run.map, to.x, to.y)) this.lobs.push({ fx: e.x, fy: e.y, ...to, t: 0, dmg: e.rageDmg });
    }
  }

  private updateLobs(dt: number) {
    this.lobs = this.lobs.filter((o) => {
      o.t += dt;
      if (o.t < W.spitFlightSec) return true;
      this.puddle(o.x, o.y, W.spitRadius);
      if (this.playerWithin(o, W.spitRadius + BODY)) this.run.hurtPlayer(W.spitDamage * this.run.enemyDmg * o.dmg);
      return false;
    });
  }

  private dirt(at: Pt) {
    const run = this.run;
    const c = run.add.circle(at.x + (Math.random() - 0.5) * 18, at.y + (Math.random() - 0.5) * 18, 8 + Math.random() * 7, 0x8a645a).setStrokeStyle(3, 0x1c0f13).setDepth(3);
    run.tweens.add({ targets: c, alpha: 0, scale: 0.5, delay: 500, duration: 500, onComplete: () => c.destroy() });
  }

  // ---- Zeichnen ----

  private draw(dt: number) {
    const g = this.ground.clear(), a = this.air.clear(), t = this.now;
    const danger = (x: number, y: number, r: number, k: number) => {
      g.fillStyle(0xff3a1e, 0.28).fillCircle(x, y, r).lineStyle(4, 0xffd24a, 0.95).strokeCircle(x, y, r).lineStyle(4, 0xff7a2b, 1).strokeCircle(x, y, r * Math.min(1, k));
    };
    for (const p of this.puddles) {
      if (!this.seen(p)) continue;
      const k = Math.min(1, (p.until - t) / 0.6);
      g.fillStyle(0x1c0f13, 0.8 * k).fillCircle(p.x, p.y, p.r).fillStyle(0xd93a10, k).fillCircle(p.x, p.y, p.r - 4).fillStyle(0xff9a33, k).fillCircle(p.x + 3, p.y + 2, p.r - 14);
    }
    for (const o of this.geysers) {
      if (!this.seen(o)) continue;
      const warn = geyserWarns(o);
      o.img.setTint(warn ? 0xffd9a0 : 0xffffff).setScale(warn ? 1 + Math.sin(t * 40) * 0.06 : 1);
      if (warn) danger(o.x, o.y, G.radius, 1 - o.left / G.warnSec);
      else g.lineStyle(2, 0xffbe78, 0.22).strokeCircle(o.x, o.y, G.radius);
    }
    for (const l of this.leaping.values()) if (this.seen(l)) danger(l.x, l.y, S.radius, l.t / (S.crouchSec + S.flightSec));
    const w = this.worm;
    if (w?.cycle.phase === 'warnen') danger(w.e.x, w.e.y, W.burstRadius, w.cycle.t / W.warnSec);
    if (w?.cycle.phase === 'graben' && this.seen(w.e)) g.fillStyle(0x1c0f13).fillCircle(w.e.x, w.e.y, 27).fillStyle(0x9a7266).fillCircle(w.e.x, w.e.y, 23);
    for (const o of this.lobs) {
      const k = o.t / W.spitFlightSec, x = o.fx + (o.x - o.fx) * k, y = o.fy + (o.y - o.fy) * k - Math.sin(k * Math.PI) * 90;
      danger(o.x, o.y, W.spitRadius, k);
      a.fillStyle(0x1c0f13).fillCircle(x, y, 12).fillStyle(0xffb03a).fillCircle(x, y, 9);
    }
    if (w?.cycle.dazed) for (let i = 0; i < 4; i++) {
      const q = t * 4 + (i * Math.PI) / 2, x = w.e.x + Math.cos(q) * 40, y = w.e.y - 52 + Math.sin(q) * 11;
      a.fillStyle(0x1c0f13).fillCircle(x, y, 8).fillStyle(0xffe14d).fillCircle(x, y, 5);
    }
    // ein paar Blasen in den sichtbaren Seen
    this.bubbleMs += dt * 1000;
    if (this.bubbleMs < 90) return;
    this.bubbleMs = 0;
    const near = this.lavaTiles.filter((o) => this.seen(o, 0));
    if (!near.length) return;
    const o = near[Math.floor(Math.random() * near.length)];
    const c = this.run.add.circle(o.x + (Math.random() - 0.5) * 20, o.y + (Math.random() - 0.5) * 20, 8).setStrokeStyle(2.5, 0xffe9a8).setDepth(1.5).setScale(0.2);
    this.run.tweens.add({ targets: c, scale: 1, alpha: 0, duration: 800, onComplete: () => c.destroy() });
  }
}
