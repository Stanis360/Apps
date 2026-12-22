import type Phaser from 'phaser';
import { BALANCE } from '../logic/balance';
import { shotClear } from '../logic/flowfield';
import { nearest } from '../logic/targeting';
import type { RunScene } from './RunScene';

const B = BALANCE.roboter;

/** Grubenroboter: fliegt mit, baut Adern in der Nähe ab, ab Stufe 2 schießt er, ab Stufe 3 schützt er einmal. */
export class MineBot {
  readonly img: Phaser.GameObjects.Image;
  /** Zähler für den Rauchtest. */
  mined = 0;
  shots = 0;
  private digSec = 0;
  private target: { x: number; y: number } | null = null;
  private cooldown = 0;
  private g: Phaser.GameObjects.Graphics;

  constructor(private run: RunScene, readonly level: number) {
    this.img = run.add.image(run.player.x - 34, run.player.y - 30, 'roboter').setDepth(12);
    this.g = run.add.graphics().setDepth(12);
  }

  update(dt: number) {
    const run = this.run, p = run.player, img = this.img, g = this.g.clear();
    const vein = nearest(p, run.veins.map((v) => ({ x: v.img.x, y: v.img.y, v })), B.range);
    if (vein?.x !== this.target?.x || vein?.y !== this.target?.y) this.digSec = 0;
    this.target = vein;
    const to = vein ? { x: vein.x, y: vein.y - 22 } : { x: p.x - 34, y: p.y - 30 };
    const d = Math.hypot(to.x - img.x, to.y - img.y);
    if (d > 3) {
      // ist er weit weg, holt er auf
      const v = Math.min(d, Math.max(B.speed, d * 1.5) * dt);
      img.x += ((to.x - img.x) / d) * v;
      img.y += ((to.y - img.y) / d) * v;
      if (Math.abs(to.x - img.x) > 6) img.setFlipX(to.x < img.x);
    } else if (vein) {
      this.digSec += dt;
      const need = B.mineSec / run.state.stats.mineSpeedMult, k = Math.min(1, this.digSec / need);
      img.setRotation(Math.sin(run.state.timeSec * 40) * 0.08);
      g.lineStyle(7, 0x1b1230).beginPath().arc(vein.x, vein.y, 22, 0, Math.PI * 2).strokePath();
      g.lineStyle(4, 0xffb52e).beginPath().arc(vein.x, vein.y, 22, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * k).strokePath();
      if (k >= 1) {
        this.digSec = 0;
        this.mined++;
        run.harvest(vein.v);
        if (run.over) return;
      }
    }
    if (!vein || d > 3) img.setRotation(0);
    if (run.rescueLeft > 0) {
      const a = 0.5 + 0.3 * Math.sin(run.state.timeSec * 12);
      g.lineStyle(3, 0xffb52e, 0.8).lineBetween(img.x, img.y, p.x, p.y);
      g.fillStyle(0xffb52e, 0.18).fillCircle(p.x, p.y, 30).lineStyle(4, 0xffe9a8, a).strokeCircle(p.x, p.y, 30);
    }
    if (this.level >= 2) this.shoot(dt);
  }

  private shoot(dt: number) {
    this.cooldown -= dt;
    if (this.cooldown > 0) return;
    const run = this.run, img = this.img;
    const target = nearest(img, run.targets().filter((e) => Math.hypot(e.x - img.x, e.y - img.y) <= B.shotRange && shotClear(run.map, img, e, 4)), B.shotRange);
    if (!target) { this.cooldown = 0.1; return; }
    this.cooldown = B.shotEverySec;
    this.shots++;
    run.fireBullet(img.x, img.y, target, run.rifleDamage() * B.shotDamage);
  }
}
