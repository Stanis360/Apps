import Phaser from 'phaser';
import { audio } from '../audio';
import { BALANCE } from '../logic/balance';
import { burnDps, flameDps, flameHalf, flameRange, Heat, inCone, sparkRange, turnTo, ventDamage } from '../logic/flame';
import { shotClear } from '../logic/flowfield';
import { isBossKind } from '../logic/layers';
import { Pool } from '../gfx/pool';
import { T } from '../texts/de';
import { ENEMY_RADIUS, type Enemy, type RunScene } from './RunScene';

const F = BALANCE.flame;

interface Puff { x: number; y: number; vx: number; vy: number; t: number }
interface Fire { x: number; y: number; until: number; img: Phaser.GameObjects.Image }

/** Waffe des Brenners: Flamme, Brand, Hitzestoß und Feuerwalze. */
export class Flamethrower {
  readonly heat = new Heat();
  firing = false;
  private angle = 0;
  private hitMs = 0;
  private burnMs = 0;
  private puffs: Puff[] = [];
  private fires: Fire[] = [];
  private nozzle: Phaser.GameObjects.Image;
  private gfx: Phaser.GameObjects.Graphics;
  private flames: Pool;
  private burning: Pool;

  constructor(private run: RunScene) {
    this.nozzle = run.add.image(run.player.x, run.player.y, 'duese').setOrigin(0.15, 0.5).setDepth(10.5);
    this.gfx = run.add.graphics().setDepth(8.2);
    this.flames = new Pool(run, 'flamme', 8, true);
    this.burning = new Pool(run, 'brand', 8.1);
  }

  private get now() { return this.run.state.timeSec; }
  private get stats() { return this.run.state.stats; }

  isBurning(e: Enemy) { return e.burnUntil > this.now; }

  /** Verbrannte Erde: Tempo-Faktor eines Gegners. */
  pace(e: Enemy) {
    const slow = this.stats.burnSlow;
    return slow > 0 && this.isBurning(e) ? 1 - slow * (isBossKind(e.kind) ? BALANCE.slow.bossFactor : 1) : 1;
  }

  /** Hitzeschild: Anteil des Schadens, der bei laufender Flamme durchkommt. */
  get shield() { return this.firing ? 1 - this.stats.heatShield : 1; }

  private ignite(e: Enemy) { e.burnUntil = this.now + this.stats.burnSec; }

  /** Funkenflug: das Feuer eines besiegten Gegners springt über. */
  onKill(e: Enemy) {
    const r = sparkRange(this.stats);
    if (r <= 0 || !this.isBurning(e)) return;
    for (const o of this.run.activeEnemies()) {
      if (o !== e && Math.hypot(o.x - e.x, o.y - e.y) <= r + ENEMY_RADIUS[o.kind]) this.ignite(o);
    }
  }

  /** Hitzestoß (Taste T): alle Hitze als Feuerring ablassen. */
  vent() {
    const run = this.run, p = run.player, s = this.stats;
    const h = this.heat.vent();
    if (!h) {
      run.events.emit('hint', this.heat.jammed ? T.hud.jammed : T.hud.tooCold, '#ff9a2e');
      return;
    }
    audio.play('hitzestoss');
    const ring = run.add.circle(p.x, p.y, F.vent.radius, 0xff7a2e, 0.35).setStrokeStyle(8, 0xffe14d, 0.9).setDepth(12).setScale(0.15);
    run.tweens.add({ targets: ring, scale: 1, alpha: 0, duration: 320, ease: 'Quad.easeOut', onComplete: () => ring.destroy() });
    if (s.fireFloor) {
      const img = run.add.image(p.x, p.y, 'glutfleck').setDisplaySize(F.floor.radius * 2, F.floor.radius * 2).setDepth(1);
      this.fires.push({ x: p.x, y: p.y, until: this.now + F.floor.sec, img });
    }
    const dmg = ventDamage(s, run.gearDamage, h);
    for (const e of run.activeEnemies()) {
      if (Math.hypot(e.x - p.x, e.y - p.y) > F.vent.radius + ENEMY_RADIUS[e.kind]) continue;
      this.ignite(e);
      run.damageEnemy(e, dmg);
      if (run.over) return;
      if (!s.ventPush || !e.active || isBossKind(e.kind)) continue;
      e.stunUntil = Math.max(e.stunUntil, this.now + F.vent.stunSec);
      run.push(e, p.x, p.y);
    }
  }

  update(dt: number) {
    const run = this.run, p = run.player, s = this.stats;
    const range = flameRange(s), half = flameHalf(s);
    const sees = (e: Enemy) => shotClear(run.map, p, e, 4);
    const near = run.activeEnemies()
      .map((e) => ({ e, d: Math.hypot(e.x - p.x, e.y - p.y) - ENEMY_RADIUS[e.kind] }))
      .filter((o) => o.d <= range)
      .sort((a, b) => a.d - b.d);
    const target = near.find((o) => sees(o.e))?.e;
    if (target) {
      const w = turnTo(this.angle, Math.atan2(target.y - p.y, target.x - p.x));
      this.angle += Math.sign(w) * Math.min(Math.abs(w), F.turnSpeed * dt);
    }
    this.firing = !!target && !this.heat.jammed;
    if (this.firing) audio.play('flamme');
    if (this.heat.update(dt, this.firing, s)) {
      this.firing = false;
      run.events.emit('hint', T.hud.overheated, '#ff7a2e');
    }

    // Schaden gebündelt, damit nicht jedes Bild jeden Gegner einfärbt
    this.hitMs = this.firing ? this.hitMs + dt * 1000 : 0;
    if (this.hitMs >= F.tickMs) {
      this.hitMs -= F.tickMs;
      const dmg = (flameDps(s, run.gearDamage) * F.tickMs) / 1000;
      for (const { e } of near) {
        if (!e.active || !inCone(p, this.angle, range, half, e, ENEMY_RADIUS[e.kind]) || !sees(e)) continue;
        this.ignite(e);
        run.damageEnemy(e, dmg);
        if (run.over) return;
      }
    }
    this.burn(dt);
    if (run.over) return;
    this.draw(dt, range, half);
  }

  /** Brand und Feuerwalze, zweimal pro Sekunde. */
  private burn(dt: number) {
    const run = this.run, s = this.stats;
    this.fires = this.fires.filter((f) => {
      if (f.until > this.now) { f.img.setAlpha(0.35 + (0.65 * (f.until - this.now)) / F.floor.sec); return true; }
      f.img.destroy();
      return false;
    });
    this.burnMs += dt * 1000;
    if (this.burnMs < F.burnTickMs) return;
    this.burnMs -= F.burnTickMs;
    const sec = F.burnTickMs / 1000;
    const burn = burnDps(s, run.gearDamage) * sec, floor = F.floor.dps * s.damageMult * run.gearDamage * sec;
    // erst merken, wer brennt: Funkenflug zündet sonst mitten in der Runde weiter
    for (const { e, lit } of run.activeEnemies().map((x) => ({ e: x, lit: this.isBurning(x) }))) {
      const onFire = e.kind !== 'splitterflieger' && this.fires.some((f) => Math.hypot(f.x - e.x, f.y - e.y) <= F.floor.radius + ENEMY_RADIUS[e.kind]);
      const dmg = (lit ? burn : 0) + (onFire ? floor : 0);
      if (dmg > 0) run.damageEnemy(e, dmg);
      if (run.over) return;
    }
  }

  private draw(dt: number, range: number, half: number) {
    const run = this.run, p = run.player, g = this.gfx.clear();
    const life = 0.34;
    if (this.firing) {
      const c = Math.cos(this.angle), n = Math.sin(this.angle);
      for (let i = 0; i < 3; i++) {
        const a = this.angle + (Math.random() - 0.5) * half * 1.7, v = (range - 26) / life * (0.8 + Math.random() * 0.25);
        this.puffs.push({ x: p.x + c * 22, y: p.y + n * 22, vx: Math.cos(a) * v, vy: Math.sin(a) * v, t: life });
      }
    }
    this.puffs = this.puffs.filter((o) => {
      o.x += o.vx * dt; o.y += o.vy * dt; o.t -= dt;
      // an Wänden endet die Flamme
      return o.t > 0 && shotClear(run.map, p, o, 1);
    });
    this.flames.begin();
    for (const o of this.puffs) {
      const k = 1 - o.t / life;
      this.flames.put(o.x, o.y).setTint(k < 0.3 ? 0xffe07a : k < 0.65 ? 0xff9a3e : 0xf0502e).setAlpha(0.95 - k * 0.7).setScale((9 + k * 26) / 32).setRotation(o.vx + k * 3);
    }
    this.flames.end();
    this.burning.begin();
    const view = run.cameras.main.worldView;
    for (const e of run.activeEnemies()) {
      if (!this.isBurning(e) || !view.contains(e.x, e.y)) continue;
      const r = ENEMY_RADIUS[e.kind];
      this.burning.put(e.x, e.y - r * 0.4).setScale(0.55 + r / 40).setFrame(Math.floor(this.now * 12 + e.x) % 4);
    }
    this.burning.end();
    this.nozzle.setPosition(p.x, p.y + 5).setRotation(this.angle).setTint(this.heat.jammed ? 0xff6a50 : 0xffffff);
    // Hitze direkt über dem Kopf, damit man nicht in die Ecke schauen muss
    const h = this.heat.value;
    if (h > 0.02) {
      g.fillStyle(0x1b1230).fillRect(p.x - 21, p.y - 33, 42, 8);
      g.fillStyle(this.heat.jammed ? 0xe8432e : h > 0.75 ? 0xff7a2e : 0xffb02e).fillRect(p.x - 19, p.y - 31, 38 * h, 4);
    }
  }
}
