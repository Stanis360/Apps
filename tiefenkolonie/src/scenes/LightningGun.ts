import Phaser from 'phaser';
import { audio } from '../audio';
import { BALANCE } from '../logic/balance';
import { boltDamage, boltInterval, hopRange, isSurge, jumpCount, strikesTwice, traceChain, type Point } from '../logic/lightning';
import { shotClear } from '../logic/flowfield';
import { isBossKind } from '../logic/layers';
import { weaponDamageMult } from '../logic/stats';
import { T } from '../texts/de';
import { ENEMY_RADIUS, type Enemy, type RunScene } from './RunScene';

const L = BALANCE.lightning;
const BOLT_SEC = 0.2;

interface Bolt { path: Point[]; t: number; surge: boolean }

/** Waffe des Blitzwerfers: Kettenblitz, Blitzableiter, Elektrozaun und Gewitter. */
export class LightningGun {
  rod: { x: number; y: number; until: number; img: Phaser.GameObjects.Image; ring: Phaser.GameObjects.Arc } | null = null;
  private readyAt = 0;
  private wait = 0;
  private fenceSec = 0;
  private stormSec = 0;
  private shots = 0;
  private bolts: Bolt[] = [];
  private gun: Phaser.GameObjects.Image;
  private gfx: Phaser.GameObjects.Graphics;

  constructor(private run: RunScene) {
    this.gun = run.add.image(run.player.x, run.player.y, 'blitzrohr').setOrigin(0.15, 0.5).setDepth(10.5);
    this.gfx = run.add.graphics().setDepth(11);
  }

  private get now() { return this.run.state.timeSec; }
  private get stats() { return this.run.state.stats; }
  /** Sekunden, bis der Ableiter wieder geht. */
  get rodIn() { return Math.max(0, this.readyAt - this.now); }
  /** Sekunden, die der Ableiter noch steht. */
  get rodLeft() { return this.rod ? Math.max(0, this.rod.until - this.now) : 0; }

  private sees = (a: Point, b: Point) => shotClear(this.run.map, a, b, 2);

  /** Blitzableiter (Taste T) an der eigenen Stelle aufstellen. */
  placeRod() {
    const run = this.run, p = run.player;
    if (this.rodIn > 0) {
      run.events.emit('hint', T.hud.rodWait(Math.ceil(this.rodIn)), '#7cc7ff');
      return;
    }
    this.removeRod();
    this.readyAt = this.now + L.rod.cooldownSec;
    audio.play('bauen');
    const ring = run.add.circle(p.x, p.y, hopRange(this.stats)).setStrokeStyle(2, 0x7cc7ff, 0.5).setDepth(2);
    const img = run.add.image(p.x, p.y, 'ableiter').setOrigin(0.5, 0.8).setDepth(7).setScale(1, 0.2);
    run.tweens.add({ targets: img, scaleY: 1, duration: 160, ease: 'Back.easeOut' });
    this.rod = { x: p.x, y: p.y, until: this.now + this.stats.rodSec, img, ring };
  }

  private removeRod() {
    this.rod?.img.destroy();
    this.rod?.ring.destroy();
    this.rod = null;
  }

  update(dt: number) {
    const run = this.run, s = this.stats;
    if (this.rod && this.rod.until <= this.now) {
      const { x, y } = this.rod;
      this.removeRod();
      if (s.rodBlast > 0) run.explode(x, y, L.rod.blastRadius, s.rodBlast * weaponDamageMult(s) * run.gearDamage);
      if (run.over) return;
    }
    this.wait -= dt;
    if (this.wait <= 0) {
      if (this.fire(this.shots + 1)) {
        this.shots++;
        // Rest mitnehmen, damit die Bildrate den Takt nicht bremst
        this.wait = Math.max(0, this.wait + boltInterval(s));
        if (!run.over && strikesTwice(s, this.shots)) this.fire(this.shots);
      } else this.wait = 0;
      if (run.over) return;
    }
    if (s.fence > 0) this.fence(dt);
    if (run.over) return;
    if (s.storm) this.storm(dt);
    if (run.over) return;
    this.draw(dt);
  }

  private fire(n: number): boolean {
    const run = this.run, p = run.player, s = this.stats;
    const surge = isSurge(s, n);
    const bodies = run.activeEnemies().map((e) => ({ e, x: e.x, y: e.y, r: ENEMY_RADIUS[e.kind] }));
    const path = traceChain(p, bodies, { range: L.range + s.boltRange, hop: hopRange(s), jumps: jumpCount(s), rod: this.rod, sees: this.sees }, ({ e }, i) => {
      if (run.over) return false;
      if (s.shock > 0 && !isBossKind(e.kind)) e.stunUntil = Math.max(e.stunUntil, this.now + s.shock);
      run.damageEnemy(e, boltDamage(s, run.gearDamage, i) * (surge ? 2 : 1));
      return e.active;
    });
    if (!path.length) return false;
    audio.play('blitz');
    this.gun.setRotation(Math.atan2(path[1].y - p.y, path[1].x - p.x));
    this.bolts.push({ path, t: BOLT_SEC, surge });
    return true;
  }

  /** Elektrozaun: jede Sekunde ein Schlag für alle, die den Spieler berühren. */
  private fence(dt: number) {
    this.fenceSec += dt;
    if (this.fenceSec < L.fenceSec) return;
    const run = this.run, p = run.player, s = this.stats;
    const touching = run.activeEnemies().filter((e) => Math.hypot(e.x - p.x, e.y - p.y) < ENEMY_RADIUS[e.kind] + 15);
    if (!touching.length) return; // bleibt geladen, bis jemand kommt
    this.fenceSec = 0;
    for (const e of touching) {
      this.bolts.push({ path: [{ x: p.x, y: p.y }, { x: e.x, y: e.y }], t: BOLT_SEC, surge: false });
      run.damageEnemy(e, s.fence * weaponDamageMult(s) * run.gearDamage);
      if (run.over) return;
    }
  }

  /** Gewitter: alle 4 s Einschläge in zufällige Gegner ringsum. */
  private storm(dt: number) {
    const S = L.storm;
    this.stormSec += dt;
    if (this.stormSec < S.everySec) return;
    const run = this.run, p = run.player, s = this.stats;
    const near = run.activeEnemies().filter((e) => Math.hypot(e.x - p.x, e.y - p.y) <= S.radius);
    if (!near.length) return;
    this.stormSec = 0;
    audio.play('blitz');
    const picked: Enemy[] = [];
    while (picked.length < S.targets && near.length) picked.push(near.splice(Math.floor(run.rng() * near.length), 1)[0]);
    for (const e of picked) {
      this.bolts.push({ path: [{ x: e.x + 30, y: e.y - 260 }, { x: e.x, y: e.y }], t: BOLT_SEC * 1.4, surge: true });
      run.damageEnemy(e, S.damage * weaponDamageMult(s) * run.gearDamage);
      if (run.over) return;
    }
  }

  private draw(dt: number) {
    const g = this.gfx.clear(), p = this.run.player;
    this.gun.setPosition(p.x, p.y + 5);
    if (this.rod) {
      this.rod.ring.setRadius(hopRange(this.stats));
      this.rod.img.setAlpha(this.rodLeft < 1.5 && this.rodLeft % 0.3 < 0.12 ? 0.45 : 1);
    }
    for (const b of this.bolts) b.t -= dt;
    this.bolts = this.bolts.filter((b) => b.t > 0);
    for (const b of this.bolts) {
      const pts = this.zigzag(b);
      const a = Math.min(1, b.t / 0.12);
      for (const [color, w, k] of [[b.surge ? 0xffb03a : 0x3a7cff, 15, 0.22], [0x1b1230, 9, 0.3], [b.surge ? 0xffe14d : 0x7cc7ff, 6, 1], [0xffffff, 2.5, 1]] as const) {
        g.lineStyle(w, color, a * k).beginPath();
        pts.forEach((q, i) => (i ? g.lineTo(q.x, q.y) : g.moveTo(q.x, q.y)));
        g.strokePath();
      }
    }
  }

  /** Zackenlinie durch die Punkte, flackert mit der Zeit. */
  private zigzag(b: Bolt): Point[] {
    const out = [b.path[0]], flick = Math.floor(b.t * 30) * 13;
    for (let i = 1; i < b.path.length; i++) {
      const a = b.path[i - 1], q = b.path[i], d = Math.hypot(q.x - a.x, q.y - a.y) || 1, m = Math.max(2, Math.floor(d / 22));
      for (let j = 1; j < m; j++) {
        const o = Math.sin(i * 31 + j * 47 + flick) * 11;
        out.push({ x: a.x + ((q.x - a.x) * j) / m - ((q.y - a.y) / d) * o, y: a.y + ((q.y - a.y) * j) / m + ((q.x - a.x) / d) * o });
      }
      out.push(q);
    }
    return out;
  }
}
