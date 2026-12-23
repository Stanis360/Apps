import type Phaser from 'phaser';
import { audio } from '../audio';
import { BALANCE } from '../logic/balance';
import { isFloor, nearestFloor, TILE } from '../logic/cave';
import { shotClear } from '../logic/flowfield';
import { onFloor } from '../logic/glut';
import { enemyStats, isBossKind, LAYERS } from '../logic/layers';
import { beamEnd, beamHits } from '../logic/queen';
import { nestBrood, inSlime, MutterCycle, nestSpots, nestWaves } from '../logic/urnest';
import { T } from '../texts/de';
import { ENEMY_RADIUS, type Enemy, type RunScene } from './RunScene';

const N = BALANCE.brutnest, A = BALANCE.amme, U = BALANCE.urmutter;
/** Körper des Spielers, zählt bei Flächentreffern mit. */
const BODY = 13;
const HEAL = 0x7df0a0, HURT = 0xff4d6d, AMBER = 0xffb52e, INK = 0x1b0f1a;

type Pt = { x: number; y: number };
interface Nest { e: Enemy; slime: Phaser.GameObjects.Image; /** Sekunden bis zur nächsten Brut. */ left: number; ofBoss: boolean }
interface Mutter { e: Enemy; cycle: MutterCycle; angle: number; trailMs: number }

/** Alles, was nur das Urnest kann: Brutnester mit Schleim, Teiler, Amme und die Urmutter. */
export class Urnest {
  nests: Nest[] = [];
  mutter: Mutter | null = null;
  /** So viele Nester hatte die Höhle am Anfang. */
  readonly total: number;
  /** Zähler für den Rauchtest. */
  broods = 0;
  healed = 0;
  rings = 0;
  beams = 0;
  bursts = 0;
  drinks = 0;
  private healMs = 0;
  private ground: Phaser.GameObjects.Graphics;
  private air: Phaser.GameObjects.Graphics;

  constructor(private run: RunScene) {
    this.ground = run.add.graphics().setDepth(3.5);
    this.air = run.add.graphics().setDepth(12);
    // versetzt, damit nicht alle zugleich brüten
    const spots = nestSpots(run.map);
    spots.forEach((p, i) => this.addNest(p, false, 1 + (i / spots.length) * N.everySec));
    this.total = spots.length;
  }

  private get now() { return this.run.state.timeSec; }

  private addNest(p: Pt, ofBoss: boolean, left: number): Nest {
    const run = this.run, e = run.spawnEnemyAt('brutnest', p.x, p.y);
    e.setPushable(false).setImmovable(true);
    if (ofBoss) e.hp = e.maxHp = (e.maxHp / N.hp) * U.nestHp;
    const slime = run.add.image(p.x, p.y, 'schleim').setDepth(1.5).setScale(0.3);
    run.tweens.add({ targets: slime, scale: 1, duration: 500, ease: 'Quad.easeOut' });
    const nest = { e, slime, left, ofBoss };
    this.nests.push(nest);
    return nest;
  }

  /** Lebende Nester der Höhle, ohne das der Urmutter. */
  get alive(): number { return this.nests.filter((n) => !n.ofBoss).length; }

  private playerWithin(at: Pt, r: number) {
    return Math.hypot(this.run.player.x - at.x, this.run.player.y - at.y) <= r;
  }

  private seen(at: Pt, pad = 160) {
    const v = this.run.cameras.main.worldView;
    return at.x > v.x - pad && at.x < v.right + pad && at.y > v.y - pad && at.y < v.bottom + pad;
  }

  /** Steckt der Spieler im Schleim? */
  get slowed(): boolean { return !this.run.dash.active && inSlime(this.nests.map((n) => n.e), this.run.player); }

  /** Läuft nach der Bewegung von Spieler und Gegnern. */
  update(dt: number) {
    const run = this.run, p = run.player;
    if (this.slowed) p.setVelocity(p.body!.velocity.x * (1 - N.slow), p.body!.velocity.y * (1 - N.slow));
    for (const n of this.nests) this.brood(n, dt);
    this.heal(dt);
    if (this.mutter) this.updateMutter(this.mutter, dt);
    if (run.over) return;
    this.draw();
  }

  private brood(n: Nest, dt: number) {
    n.left -= dt;
    if (n.left > 0) return;
    n.left = n.ofBoss ? U.nestEverySec : N.everySec;
    const run = this.run, room = LAYERS[run.layer].maxAlive - run.enemies.countActive(true);
    for (let i = 0; i < Math.min(n.ofBoss ? U.nestBrood : nestBrood(run.state.timeSec), room); i++) {
      const a = run.rng() * Math.PI * 2;
      run.spawnEnemyAt('schwaermer', n.e.x + Math.cos(a) * 34, n.e.y + Math.sin(a) * 34);
      this.broods++;
    }
    run.tweens.add({ targets: n.e, scale: 1.12, yoyo: true, duration: 140 });
  }

  /** Ammen heilen alle Käfer in ihrem Kreis, aber keine Bosse, Nester oder sich selbst. */
  private heal(dt: number) {
    this.healMs += dt;
    if (this.healMs < A.tickSec) return;
    this.healMs -= A.tickSec;
    const all = this.run.activeEnemies(), nurses = all.filter((e) => e.kind === 'amme');
    if (!nurses.length) return;
    const share = (A.healPerSec * A.tickSec * enemyStats('amme', this.run.layer, this.run.danger, this.run.depth).hp) / A.hp;
    for (const e of all) {
      if (e.hp >= e.maxHp || isBossKind(e.kind) || e.kind === 'brutnest') continue;
      if (!nurses.some((n) => n !== e && Math.hypot(n.x - e.x, n.y - e.y) <= A.healRadius)) continue;
      const got = Math.min(e.maxHp - e.hp, share);
      e.hp += got;
      this.healed += got;
    }
  }

  /** Worauf die Waffe zuerst zielt: das Nest der Urmutter, sonst ein nahes Nest, wenn kein Käfer direkt vor einem steht. */
  aim(range: number): Enemy | null {
    const run = this.run, p = run.player;
    const own = this.nests.find((n) => n.ofBoss);
    if (own && Math.hypot(own.e.x - p.x, own.e.y - p.y) <= range && shotClear(run.map, p, own.e, 4)) return own.e;
    let best: Enemy | null = null, bestD = Infinity;
    for (const n of this.nests) {
      const d = Math.hypot(n.e.x - p.x, n.e.y - p.y);
      if (d > N.aimRange || d >= bestD || !shotClear(run.map, p, n.e, 4)) continue;
      best = n.e;
      bestD = d;
    }
    if (!best) return null;
    return run.activeEnemies().some((e) => e.kind !== 'brutnest' && this.playerWithin(e, N.crowdRange)) ? null : best;
  }

  // ---- Treffer ----

  taken(e: Enemy): number { return e === this.mutter?.e ? this.mutter.cycle.taken : 1; }

  /** Nach jedem Treffer: die Urmutter fällt nie unter das Ende ihres Abschnitts, dann trinkt sie. */
  afterHit(e: Enemy) {
    const m = this.mutter;
    if (e !== m?.e) return;
    const least = m.cycle.floor * e.maxHp;
    if (!m.cycle.hit(e.hp / e.maxHp)) return;
    e.hp = Math.max(e.hp, least);
    this.drink(m);
  }

  /** Ein Gegner ist gestorben: Teiler zerfallen, Nester geben Bernstein. */
  onKill(e: Enemy) {
    const run = this.run;
    if (e.kind === 'teiler') {
      for (let i = 0; i < BALANCE.teiler.pieces; i++) {
        const a = (i / BALANCE.teiler.pieces) * Math.PI * 2, x = e.x + Math.cos(a) * 18, y = e.y + Math.sin(a) * 18;
        const at = onFloor(run.map, x, y) ? { x, y } : { x: e.x, y: e.y };
        run.spawnEnemyAt('teilerling', at.x, at.y);
      }
      return;
    }
    const n = this.nests.find((o) => o.e === e);
    if (!n) return;
    this.nests = this.nests.filter((o) => o !== n);
    run.tweens.add({ targets: n.slime, alpha: 0, scale: 0.4, duration: 500, onComplete: () => n.slime.destroy() });
    this.shock(e, N.slimeRadius, AMBER);
    run.cameras.main.shake(180, 0.005);
    if (n.ofBoss) {
      const m = this.mutter;
      if (!m) return;
      m.cycle.nestGone();
      m.e.hidden = false;
      m.e.stunUntil = this.now + U.dazeSec;
      run.events.emit('hint', T.hud.mutterDazed, '#ffe14d');
      return;
    }
    run.state.glow += N.amber;
    run.setWaves(nestWaves(this.alive, this.total));
    run.events.emit('hint', T.hud.nestGone(N.amber, this.alive), '#ffcf5e');
  }

  private shock(at: Pt, r: number, color: number) {
    const run = this.run;
    const ring = run.add.circle(at.x, at.y, r, color, 0.4).setStrokeStyle(6, 0xffffff, 0.9).setDepth(12).setScale(0.3);
    run.tweens.add({ targets: ring, scale: 1, alpha: 0, duration: 380, ease: 'Quad.easeOut', onComplete: () => ring.destroy() });
  }

  // ---- Urmutter ----

  addMutter(e: Enemy) {
    this.mutter = { e, cycle: new MutterCycle(), angle: 0, trailMs: 0 };
  }

  /** Steht sie, entfällt die übliche Bewegung; Nester stehen immer. */
  moves(e: Enemy): boolean {
    if (e.kind !== 'brutnest' && !(e === this.mutter?.e && this.mutter.cycle.stands)) return false;
    e.setVelocity(0, 0);
    return true;
  }

  /** Abschnitt vorbei: sie legt ein Nest daneben und ist unverwundbar, bis es zerstört ist. */
  private drink(m: Mutter) {
    const run = this.run, e = m.e, p = run.player;
    this.drinks++;
    e.hidden = true;
    const toPlayer = Math.atan2(p.y - e.y, p.x - e.x);
    // möglichst zum Spieler hin, aber frei stehend und von ihr aus sichtbar
    const free = (x: number, y: number) => [-1, 0, 1].every((dy) => [-1, 0, 1].every((dx) => isFloor(run.map, Math.floor(x / TILE) + dx, Math.floor(y / TILE) + dy)));
    let at: Pt | null = null;
    for (let i = 0; i < 16 && !at; i++) {
      const a = toPlayer + (i % 2 ? 1 : -1) * Math.ceil(i / 2) * (Math.PI / 8);
      const q = { x: e.x + Math.cos(a) * U.nestDistance, y: e.y + Math.sin(a) * U.nestDistance };
      if (free(q.x, q.y) && shotClear(run.map, e, q, 6)) at = q;
    }
    this.addNest(at ?? nearestFloor(run.map, e.x, e.y), true, U.nestEverySec / 2);
    run.events.emit('hint', T.hud.mutterDrinks, '#ff4d6d');
    audio.play('bossWarnung');
  }

  private updateMutter(m: Mutter, dt: number) {
    const run = this.run, e = m.e, p = run.player, c = m.cycle;
    if (!e.active) { this.mutter = null; return; }
    if (c.mode === 'trinkt') {
      e.hp = Math.max(e.hp, Math.min(e.maxHp * c.drinkCap, e.hp + e.maxHp * U.healPerSec * dt));
      const n = this.nests.find((o) => o.ofBoss);
      if (n) e.setRotation(Math.atan2(n.e.y - e.y, n.e.x - e.x));
      return;
    }
    const d = Math.hypot(p.x - e.x, p.y - e.y);
    if (c.dig === 'unten' && d > 4) {
      const v = Math.min(Math.max(U.digSpeed, d * 0.8) * dt, d);
      e.setPosition(e.x + ((p.x - e.x) / d) * v, e.y + ((p.y - e.y) / d) * v);
      m.trailMs += dt * 1000;
      if (m.trailMs > 70 && this.seen(e)) { m.trailMs = 0; this.dirt(e); }
    }
    if (c.aim > U.beamLockSec) m.angle = Math.atan2(p.y - e.y, p.x - e.x);
    if (c.mode === 'kampf' && c.dig === 'oben') e.setRotation(c.aim > 0 ? m.angle : Math.atan2(p.y - e.y, p.x - e.x));
    const ev = c.update(dt, d < 40);
    if (ev === 'ring') this.ring(e);
    else if (ev === 'zielen') m.angle = Math.atan2(p.y - e.y, p.x - e.x);
    else if (ev === 'strahl') this.beam(m);
    else if (ev === 'abtauchen') {
      e.hidden = true;
      e.body!.enable = false;
      e.setVisible(false);
    } else if (ev === 'warnen') {
      const at = onFloor(run.map, e.x, e.y) ? e : nearestFloor(run.map, e.x, e.y);
      e.setPosition(at.x, at.y);
    } else if (ev === 'ausbruch') {
      this.bursts++;
      e.hidden = false;
      e.enableBody(true, e.x, e.y, true, true);
      this.shock(e, U.burstRadius, HURT);
      audio.play('hitzestoss');
      run.cameras.main.shake(200, 0.006);
      if (this.playerWithin(e, U.burstRadius + BODY)) run.hurtPlayer(U.burstDamage * run.enemyDmg * e.rageDmg);
    }
  }

  private ring(e: Enemy) {
    const run = this.run, off = run.rng() * Math.PI;
    this.rings++;
    for (let i = 0; i < U.ringShots; i++) run.fireAcid(e.x, e.y, off + (i / U.ringShots) * Math.PI * 2, U.ringSpeed, U.ringDamage * run.enemyDmg * e.rageDmg, e);
    run.tweens.add({ targets: e, scale: 1.12, yoyo: true, duration: 120 });
  }

  private beam(m: Mutter) {
    const run = this.run, e = m.e, end = beamEnd(run.map, e, m.angle, U.beamLen);
    this.beams++;
    const g = run.add.graphics().setDepth(12);
    g.lineStyle(U.beamHalfWidth * 2, AMBER, 0.9).lineBetween(e.x, e.y, end.x, end.y).lineStyle(U.beamHalfWidth, 0xfff6d8, 0.95).lineBetween(e.x, e.y, end.x, end.y);
    run.tweens.add({ targets: g, alpha: 0, duration: 250, onComplete: () => g.destroy() });
    audio.play('hitzestoss');
    if (beamHits(run.map, e, m.angle, run.player, U.beamHalfWidth + BODY, U.beamLen)) run.hurtPlayer(U.beamDamage * run.enemyDmg * e.rageDmg);
  }

  private dirt(at: Pt) {
    const run = this.run;
    const c = run.add.image(at.x + (Math.random() - 0.5) * 18, at.y + (Math.random() - 0.5) * 18, 'stein').setTint(0xc878ac).setScale(0.6 + Math.random() * 0.5).setRotation(Math.random() * 6).setDepth(3);
    run.tweens.add({ targets: c, alpha: 0, scale: 0.3, delay: 500, duration: 500, onComplete: () => c.destroy() });
  }

  // ---- Zeichnen ----

  private draw() {
    const run = this.run, g = this.ground.clear(), a = this.air.clear(), t = this.now, p = run.player;
    for (const n of this.nests) {
      if (!this.seen(n.e) || n.e.hp >= n.e.maxHp) continue;
      a.fillStyle(INK).fillRect(n.e.x - 30, n.e.y - 52, 60, 10).fillStyle(AMBER).fillRect(n.e.x - 28, n.e.y - 50, 56 * Math.max(0, n.e.hp / n.e.maxHp), 6);
    }
    for (const e of run.activeEnemies()) {
      if (e.kind === 'amme' && this.seen(e)) g.fillStyle(HEAL, 0.1).fillCircle(e.x, e.y, A.healRadius).lineStyle(2, HEAL, 0.6).strokeCircle(e.x, e.y, A.healRadius);
    }
    this.pointer(a, p);
    const m = this.mutter;
    if (!m?.e.active) return;
    const { e, cycle: c } = m;
    if (c.mode === 'trinkt') {
      const n = this.nests.find((o) => o.ofBoss);
      if (n) for (const [w, col] of [[13, INK], [7, AMBER]] as const) {
        g.lineStyle(w, col).beginPath().moveTo(e.x, e.y);
        for (let i = 1; i <= 8; i++) {
          const k = i / 8;
          g.lineTo(e.x + (n.e.x - e.x) * k, e.y + (n.e.y - e.y) * k + Math.sin(k * Math.PI) * (-22 + Math.sin(t * 7) * 8));
        }
        g.strokePath();
      }
      g.lineStyle(4, AMBER, 0.7 + 0.3 * Math.sin(t * 6)).strokeCircle(e.x, e.y, 62);
    }
    if (c.aim > 0) {
      const end = beamEnd(run.map, e, m.angle, U.beamLen);
      g.lineStyle(U.beamHalfWidth * 2, HURT, c.aim > U.beamLockSec ? 0.18 : 0.42).lineBetween(e.x, e.y, end.x, end.y).lineStyle(3, HURT, 0.95).lineBetween(e.x, e.y, end.x, end.y);
    }
    if (c.dig === 'unten' && this.seen(e)) g.fillStyle(INK).fillCircle(e.x, e.y, 27).fillStyle(0x8a4a78).fillCircle(e.x, e.y, 23);
    if (c.dig === 'warnen') {
      g.fillStyle(HURT, 0.28).fillCircle(e.x, e.y, U.burstRadius).lineStyle(4, HURT, 1).strokeCircle(e.x, e.y, U.burstRadius)
        .lineStyle(4, 0xffffff, 1).strokeCircle(e.x, e.y, U.burstRadius * Math.min(1, c.t / U.warnSec));
    }
    if (c.dazed > 0) for (let i = 0; i < 4; i++) {
      const q = t * 4 + (i * Math.PI) / 2, x = e.x + Math.cos(q) * 34, y = e.y - 54 + Math.sin(q) * 10;
      a.fillStyle(INK).fillCircle(x, y, 9).fillStyle(0xffe14d).fillCircle(x, y, 6);
    }
  }

  /** Kleiner Pfeil um den Spieler zum nächsten Nest, solange es nicht im Bild ist. */
  private pointer(a: Phaser.GameObjects.Graphics, p: Pt) {
    let best: Enemy | null = null, d = Infinity;
    for (const n of this.nests) {
      const q = Math.hypot(n.e.x - p.x, n.e.y - p.y);
      if (q < d) { d = q; best = n.e; }
    }
    if (!best || this.seen(best, -20)) return;
    const w = Math.atan2(best.y - p.y, best.x - p.x), at = (r: number, o: number) => [p.x + Math.cos(w + o) * r, p.y + Math.sin(w + o) * r] as const;
    a.fillStyle(INK).fillTriangle(...at(66, 0), ...at(46, 0.28), ...at(46, -0.28)).fillStyle(AMBER).fillTriangle(...at(61, 0), ...at(49, 0.18), ...at(49, -0.18));
  }
}
