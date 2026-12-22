import Phaser from 'phaser';
import { audio } from '../audio';
import { BALANCE } from '../logic/balance';
import { EggCounter, bugCap, bugDps, bugMaxHp, guardShare } from '../logic/bugs';
import { isFloor, nearestFloor, TILE } from '../logic/cave';
import { segmentClear, steerTarget } from '../logic/flowfield';
import { nearest } from '../logic/targeting';
import { T } from '../texts/de';
import { ENEMY_RADIUS, type Enemy, type RunScene } from './RunScene';

const B = BALANCE.bugs;

interface Bug {
  img: Phaser.Physics.Arcade.Sprite;
  hp: number;
  maxHp: number;
  big: boolean;
  biteMs: number;
  thinkMs: number;
  prey: Enemy | null;
  steer: { x: number; y: number } | null;
}
interface Egg { img: Phaser.GameObjects.Image; at: number; bugs: number }

/** Das Rudel des Käferzähmers: Eier, zahme Käfer, Ruf und Kleine Brutmutter. */
export class BugPack {
  bugs: Bug[] = [];
  private eggs: Egg[] = [];
  private counter = new EggCounter();
  private group: Phaser.Physics.Arcade.Group;
  private bars: Phaser.GameObjects.Graphics;
  private readyAt = 0;
  private rageUntil = 0;
  private broodAt = 0;

  constructor(private run: RunScene, wall: Phaser.Tilemaps.TilemapLayer, start: number) {
    this.group = run.physics.add.group();
    run.physics.add.collider(this.group, wall);
    this.bars = run.add.graphics().setDepth(7);
    for (let i = 0; i < start; i++) this.hatch(run.player.x, run.player.y);
  }

  private get now() { return this.run.state.timeSec; }
  private get stats() { return this.run.state.stats; }
  get raging() { return this.now < this.rageUntil; }
  /** Sekunden, bis der Ruf wieder geht. */
  get callIn() { return Math.max(0, this.readyAt - this.now); }
  /** Käfer ohne die Kleine Brutmutter. */
  get count() { return this.bugs.filter((b) => !b.big).length; }
  get cap() { return bugCap(this.stats); }

  private hatch(x: number, y: number, big = false) {
    const p = nearestFloor(this.run.map, x, y);
    const a = this.run.rng() * Math.PI * 2;
    const img = (this.group.create(p.x + Math.cos(a) * 4, p.y + Math.sin(a) * 4, big ? 'zahmGross' : 'zahm') as Phaser.Physics.Arcade.Sprite).setDepth(6);
    const r = big ? B.brood.radius : B.radius;
    // schmaler Körper gegen Wände, damit auch die Große durch die Gänge passt
    const body = Math.min(r, 13);
    img.setCircle(body, img.width / 2 - body, img.height / 2 - body);
    img.setScale(0.2);
    this.run.tweens.add({ targets: img, scale: 1, duration: 220, ease: 'Back.easeOut' });
    const hp = bugMaxHp(this.stats, big);
    this.bugs.push({ img, hp, maxHp: hp, big, biteMs: 0, thinkMs: 0, prey: null, steer: null });
  }

  /** Ein Gegner wurde besiegt: vielleicht bleibt ein Ei liegen. */
  onKill(x: number, y: number) {
    const n = this.counter.kill(this.stats);
    if (!n || this.count >= this.cap) return;
    const p = isFloor(this.run.map, Math.floor(x / TILE), Math.floor(y / TILE)) ? { x, y } : nearestFloor(this.run.map, x, y);
    const img = this.run.add.image(p.x, p.y, 'ei').setDepth(4);
    this.run.tweens.add({ targets: img, angle: { from: -10, to: 10 }, yoyo: true, repeat: -1, duration: 90 });
    this.eggs.push({ img, at: this.now + B.hatchSec, bugs: n });
  }

  /** Nach einer Karte: neue Höchstwerte, Zuwachs heilt. */
  sync() {
    for (const b of this.bugs) {
      const max = bugMaxHp(this.stats, b.big);
      b.hp += Math.max(0, max - b.maxHp);
      b.maxHp = max;
    }
  }

  /** Ruf (Taste T): alle zum Spieler, 3 Sekunden doppelter Schaden. */
  call() {
    if (this.callIn > 0) {
      this.run.events.emit('hint', T.hud.callWait(Math.ceil(this.callIn)), '#8dff6a');
      return;
    }
    this.readyAt = this.now + B.call.cooldownSec * this.stats.callCooldownMult;
    this.rageUntil = this.now + B.call.sec;
    audio.play('ruf');
    const ring = this.run.add.circle(this.run.player.x, this.run.player.y, 160).setStrokeStyle(5, 0x8dff6a, 0.9).setDepth(4).setScale(0.2);
    this.run.tweens.add({ targets: ring, scale: 1, alpha: 0, duration: 350, onComplete: () => ring.destroy() });
  }

  private nearPlayer() {
    const p = this.run.player;
    return this.bugs.filter((b) => Math.hypot(b.img.x - p.x, b.img.y - p.y) <= B.guardRange);
  }

  /** Leibwache und Blutsband: was vom Schaden für den Spieler übrig bleibt. */
  shieldPlayer(amount: number): number {
    const s = this.stats;
    if (s.bugGuard <= 0 && s.bloodBond <= 0) return amount;
    const near = this.nearPlayer();
    amount *= 1 - guardShare(s, near.length);
    if (!near.length || s.bloodBond <= 0) return amount;
    const taken = amount * s.bloodBond;
    for (const b of near) b.hp -= taken / near.length;
    return amount - taken;
  }

  /** Käfer, auf den ein Gegner losgeht, weil er dicht vor ihm steht. */
  decoy(e: Enemy): { x: number; y: number } | null {
    const b = nearest(e, this.bugs.map((q) => q.img), B.decoyRange + ENEMY_RADIUS[e.kind]);
    return b && segmentClear(this.run.map, e, b, 4) ? b : null;
  }

  update(dt: number) {
    const run = this.run, now = this.now;
    this.eggs = this.eggs.filter((g) => {
      if (g.at > now) return true;
      for (let i = 0; i < g.bugs && this.count < this.cap; i++) this.hatch(g.img.x, g.img.y);
      run.tweens.killTweensOf(g.img);
      g.img.destroy();
      return false;
    });
    if (this.stats.broodMother && now >= this.broodAt && !this.bugs.some((b) => b.big)) this.hatch(run.player.x, run.player.y, true);

    const enemies = run.activeEnemies();
    this.bugs.forEach((b, i) => this.move(b, i, dt, enemies));
    this.fight(dt, enemies);
    if (run.over) return;
    const dead = this.bugs.filter((b) => b.hp <= 0);
    this.bugs = this.bugs.filter((b) => b.hp > 0);
    for (const b of dead) {
      this.die(b);
      if (run.over) return;
    }
    this.drawBars();
  }

  private move(b: Bug, i: number, dt: number, enemies: Enemy[]) {
    const run = this.run, p = run.player, img = b.img;
    let gap = Math.hypot(img.x - p.x, img.y - p.y);
    // in einer Säule eingemauert oder weit abgehängt: zurück auf Boden bzw. zum Spieler
    if (gap > B.lostRange) { img.body!.reset(p.x, p.y); gap = 0; }
    else if (!isFloor(run.map, Math.floor(img.x / TILE), Math.floor(img.y / TILE))) {
      const f = nearestFloor(run.map, img.x, img.y);
      img.body!.reset(f.x, f.y);
    }
    // die erste Sekunde nach dem Ruf rennen alle zum Spieler
    const called = this.rageUntil - this.now > B.call.sec - 1;
    b.thinkMs -= dt * 1000;
    if (b.thinkMs <= 0) {
      b.thinkMs = 140 + run.rng() * 60;
      b.prey = called || gap > B.leash ? null : this.findPrey(img, enemies);
      b.steer = b.prey || segmentClear(run.map, img, p, 10) ? null : steerTarget(run.map, run.fieldToPlayer, img, 10);
    }
    if (b.prey && !b.prey.active) b.prey = null;
    const slot = (i / this.bugs.length) * Math.PI * 2;
    const t = called || !b.prey ? b.steer ?? { x: p.x + Math.cos(slot) * 42, y: p.y + Math.sin(slot) * 42 } : b.prey;
    const d = Math.hypot(t.x - img.x, t.y - img.y);
    const speed = called ? B.call.speed : b.big ? B.brood.speed : Math.max(B.speed, b.prey ? 0 : this.stats.speed);
    // Restweg kürzer als ein Schritt: langsamer, sonst zittert der Käfer
    const v = d < 4 ? 0 : Math.min(speed, d / Math.max(dt, 1 / 60));
    let vx = d ? ((t.x - img.x) / d) * v : 0, vy = d ? ((t.y - img.y) / d) * v : 0;
    if (v > 20) img.setRotation(Math.atan2(vy, vx));
    // nicht aufeinander kleben
    for (const o of this.bugs) {
      const dx = img.x - o.img.x, dy = img.y - o.img.y, near = Math.hypot(dx, dy);
      if (o !== b && near > 0 && near < 24) { vx += (dx / near) * 70; vy += (dy / near) * 70; }
    }
    img.setVelocity(vx, vy).setTint(this.raging ? 0xffe14d : 0xffffff);
  }

  /** Nächster Gegner in Sicht, der nicht zu weit vom Spieler weg ist. */
  private findPrey(from: { x: number; y: number }, enemies: Enemy[]): Enemy | null {
    const p = this.run.player;
    const near = enemies
      .map((e) => ({ e, d: Math.hypot(e.x - from.x, e.y - from.y) }))
      .filter((o) => o.d <= B.sight && Math.hypot(o.e.x - p.x, o.e.y - p.y) <= B.leash)
      .sort((a, b) => a.d - b.d);
    return near.slice(0, 4).find((o) => segmentClear(this.run.map, from, o.e, 6))?.e ?? null;
  }

  private fight(dt: number, enemies: Enemy[]) {
    const run = this.run, s = this.stats;
    for (const b of [...this.bugs]) {
      const r = b.big ? B.brood.radius : B.radius;
      let target: Enemy | null = null, best = Infinity;
      for (const e of enemies) {
        if (!e.active) continue;
        const d = Math.hypot(e.x - b.img.x, e.y - b.img.y) - ENEMY_RADIUS[e.kind] - r;
        if (d > B.reach) continue;
        if (e.stunUntil <= this.now) b.hp -= e.contactDps * dt;
        if (d < best) { best = d; target = e; }
      }
      b.biteMs = Math.min(b.biteMs + dt * 1000, B.biteMs);
      if (!target || b.biteMs < B.biteMs || b.hp <= 0) continue;
      b.biteMs = 0;
      if (s.bugAcid > 0) { target.acidTaken = s.bugAcid; target.acidUntil = this.now + B.acidSec; }
      run.damageEnemy(target, (bugDps(s, run.gearDamage, this.raging, b.big) * B.biteMs) / 1000);
      if (run.over) return;
    }
  }

  private die(b: Bug) {
    const { x, y } = b.img;
    if (b.big) this.broodAt = this.now + B.brood.returnSec;
    b.img.destroy();
    const burst = this.run.add.particles(x, y, 'spark', { speed: { min: 50, max: 150 }, lifespan: 300, scale: { start: 0.8, end: 0 }, emitting: false, tint: 0x8dff6a });
    burst.explode(8);
    this.run.time.delayedCall(400, () => burst.destroy());
    if (this.stats.bugBlast > 0) this.run.explode(x, y, B.blastRadius, this.stats.bugBlast);
  }

  private drawBars() {
    const g = this.bars.clear();
    for (const b of this.bugs) {
      const f = b.hp / b.maxHp;
      if (f >= 0.99) continue;
      const w = b.big ? 44 : 24, y = b.img.y - (b.big ? 38 : 21);
      g.fillStyle(0x1b1230).fillRect(b.img.x - w / 2 - 1, y - 1, w + 2, 6);
      g.fillStyle(0x8dff6a).fillRect(b.img.x - w / 2, y, w * f, 4);
    }
  }
}
