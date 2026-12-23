import Phaser from 'phaser';
import { hash } from '../gfx/paint';
import { Pool } from '../gfx/pool';
import { Terrain, THEMES } from '../gfx/terrain';
import { isBossKind } from '../logic/layers';
import type { Enemy, RunScene } from './RunScene';

/** Darunter gilt das Bild als ruckelig (Bilder pro Sekunde). */
const SLOW_FPS = 24;
/** Breite des Schattens je Gegner im Verhältnis zum Körper. */
const SHADE_W = 2.5 / 64;
/** Schwebeteilchen je Schicht: Farbe, Steigen (px/s), Anzahl. */
const MOTES: Record<number, { color: number; up: number; n: number; alpha: number }> = {
  1: { color: 0x9fe8dc, up: 7, n: 26, alpha: 0.4 },
  2: { color: 0xbff4ff, up: 5, n: 34, alpha: 0.55 },
  3: { color: 0xff9a3d, up: 38, n: 40, alpha: 0.75 },
  4: { color: 0xa8dcf0, up: 10, n: 26, alpha: 0.4 },
  5: { color: 0xffc86a, up: 9, n: 32, alpha: 0.5 },
};

/** Alles, was im Einsatz nur schön aussieht: Boden und Fels, Schatten, Licht, Schwebeteilchen, Laufbewegung. Keine Regeln. */
export class RunLook {
  private terrain: Terrain;
  private shades: Pool;
  private motes: { img: Phaser.GameObjects.Image; x: number; y: number; p: number }[] = [];
  private veil: Phaser.GameObjects.Image;
  private lamp: Phaser.GameObjects.Image;
  /** Sparbild: seit wie vielen ms es ruckelt, und ob die Zugaben schon aus sind. */
  private slowMs = 0;
  private plain = false;
  private gun: Phaser.GameObjects.Image | null = null;
  private veins = new Map<object, Phaser.GameObjects.Image>();
  private walk = 0;
  private dustMs = 0;
  private kick = 0;
  private gunAngle = 0;
  private aimedAt = -9;

  constructor(private run: RunScene, private radius: Record<string, number>) {
    const { map } = run, theme = THEMES[run.layer], add = run.add;
    const magnets = new Set((map.magnets ?? []).map((m) => m.y * map.width + m.x));
    const solid = (x: number, y: number) => map.tiles[y][x] === 'wall' && !magnets.has(y * map.width + x);
    const keep = [map.playerStart, map.elevator, ...map.oreVeins, ...(map.geysers ?? []), ...(map.magnets ?? []), ...(map.nests ?? [])];
    const bare = (x: number, y: number) => map.tiles[y][x] !== 'floor' || keep.some((k) => Math.abs(k.x - x) <= 1 && Math.abs(k.y - y) <= 1);
    this.terrain = new Terrain(run, { w: map.width, h: map.height, solid }, theme, { bare, seed: run.seed & 0xffff });
    this.shades = new Pool(run, 'schatten', 1.8);
    const e = run.tileCenter(map.elevator);
    const beacon = add.image(e.x, e.y, 'schein').setTint(0xffe9a0).setBlendMode(Phaser.BlendModes.ADD).setDepth(1.9).setScale(1.7).setAlpha(0.5);
    run.tweens.add({ targets: beacon, alpha: 0.28, scale: 1.45, yoyo: true, repeat: -1, duration: 1300, ease: 'Sine.easeInOut' });
    this.lamp = add.image(0, 0, 'schein').setBlendMode(Phaser.BlendModes.ADD).setDepth(0.4).setScale(3.4).setAlpha(0.2).setTint(0xffe6c0);
    this.veil = add.image(0, 0, 'dunkel').setDepth(0.3).setTint(theme.deep).setDisplaySize(2720, 1530).setAlpha(0.9);
    const M = MOTES[run.layer];
    for (let i = 0; i < M.n; i++) {
      this.motes.push({ img: add.image(0, 0, 'schein').setTint(M.color).setBlendMode(Phaser.BlendModes.ADD).setDepth(17).setScale(0.05 + hash(i, 3) * 0.08), x: hash(i, 1) * 1400, y: hash(i, 2) * 840, p: hash(i, 4) * 6.3 });
    }
    if (!run.state.stats.flame && !run.state.stats.lightning) this.gun = add.image(0, 0, 'gewehr').setOrigin(0.22, 0.5).setDepth(10.5);
    run.cameras.main.preRender();
    this.terrain.update(run.cameras.main.worldView);
  }

  /** Ein Schuss des Spielers: Waffe dreht zum Ziel, Mündungsfeuer. */
  shot(angle: number) {
    this.gunAngle = angle;
    this.aimedAt = this.run.state.timeSec;
    this.kick = 1;
    const p = this.run.player, f = this.run.add.image(p.x + Math.cos(angle) * 31, p.y + 5 + Math.sin(angle) * 31, 'feuer').setRotation(angle).setDepth(10.6).setBlendMode(Phaser.BlendModes.ADD);
    this.run.tweens.add({ targets: f, alpha: 0, scaleX: 1.5, scaleY: 0.5, duration: 70, onComplete: () => f.destroy() });
  }

  update(dt: number) {
    const run = this.run, p = run.player, t = run.state.timeSec, v = run.cameras.main.worldView;
    this.terrain.update(v);

    // Held: Schritte, Staub, Waffe
    const v0 = p.body!.velocity, speed = Math.hypot(v0.x, v0.y);
    this.walk += speed * dt * 0.05;
    if (p.texture.frameTotal > 2) p.setFrame(run.moving && speed > 5 ? 1 + (Math.floor(this.walk) % 4) : 0, false, false);
    this.dustMs += speed > 60 ? dt * 1000 : 0;
    if (this.dustMs > (run.dash.active ? 24 : 190)) {
      this.dustMs = 0;
      const d = run.add.image(p.x + (hash(t * 1000, 1) - 0.5) * 12, p.y + 16, 'staub').setTint(THEMES[run.layer].edge).setDepth(4.5).setAlpha(0.5).setScale(0.35);
      run.tweens.add({ targets: d, scale: 0.9, alpha: 0, y: d.y - 7, duration: 420, onComplete: () => d.destroy() });
    }
    if (this.gun) {
      this.kick = Math.max(0, this.kick - dt * 9);
      // ohne Ziel zeigt die Waffe nach vorn
      if (t - this.aimedAt > 1.2) this.gunAngle = Phaser.Math.Angle.RotateTo(this.gunAngle, p.flipX ? Math.PI : 0, dt * 8);
      const a = this.gunAngle, back = this.kick * 4;
      this.gun.setPosition(p.x - Math.cos(a) * back, p.y + 6 - Math.sin(a) * back).setRotation(a).setFlipY(Math.cos(a) < 0).setAlpha(p.alpha);
      if (t - this.aimedAt < 0.5 && !run.moving) p.setFlipX(Math.cos(a) < 0);
    }

    // Licht um den Helden, zum Bildrand hin dunkel
    this.veil.setPosition(p.x, p.y);
    this.lamp.setPosition(p.x, p.y);

    this.watchSpeed();

    // Gegner: Laufbilder und Schatten (nur was man sieht)
    this.shades.begin();
    const shade = (x: number, y: number, w: number, a = 0.42) => { if (!this.plain) this.shades.put(x, y).setScale(w, w * 0.62).setAlpha(a); };
    shade(p.x, p.y + 17, 0.6);
    for (const o of run.enemies.getChildren()) {
      const e = o as Enemy;
      if (!e.active || !e.visible || e.x < v.x - 90 || e.x > v.right + 90 || e.y < v.y - 90 || e.y > v.bottom + 90) continue;
      const total = e.texture.frameTotal - 1;
      if (total > 1) {
        const b = e.body!.velocity, m = Math.hypot(b.x, b.y);
        // schneller laufen = schnellere Beine; stehend atmen sie langsam
        e.look += dt * (isBossKind(e.kind) ? 3 + m * 0.05 : 3 + m * 0.12);
        e.setFrame(Math.floor(e.look) % total, false, false);
      }
      const r = this.radius[e.kind], flies = e.kind === 'splitterflieger';
      if (e.kind !== 'brutnest') shade(e.x, e.y + r * (flies ? 1.9 : 0.55), r * SHADE_W * e.scale, flies ? 0.25 : 0.42);
    }
    for (const d of run.companions()) shade(d.x, d.y + 26, 0.3, 0.25);
    this.shades.end();

    // Erzadern leuchten
    for (const o of run.veins) {
      if (this.veins.has(o)) continue;
      const g = run.add.image(o.img.x, o.img.y - 2, 'schein').setTint(0x4da6ff).setBlendMode(Phaser.BlendModes.ADD).setDepth(2.9).setAlpha(0.5);
      this.veins.set(o, g);
    }
    for (const [o, g] of this.veins) {
      if (run.veins.includes(o as (typeof run.veins)[number])) g.setAlpha(0.42 + 0.14 * Math.sin(t * 2 + g.x));
      else { g.destroy(); this.veins.delete(o); }
    }

    // Schwebeteilchen wandern mit dem Bild und kommen auf der anderen Seite wieder herein
    if (this.plain) return;
    const M = MOTES[run.layer], w = v.width + 60, h = v.height + 60;
    for (const o of this.motes) {
      o.y -= M.up * dt * (0.6 + o.p * 0.12);
      o.x += Math.sin(t * 0.7 + o.p) * 9 * dt;
      const x = ((((o.x - v.x) % w) + w) % w) - 30, y = ((((o.y - v.y) % h) + h) % h) - 30;
      o.img.setPosition(v.x + x, v.y + y).setAlpha(M.alpha * (0.55 + 0.45 * Math.sin(t * 1.7 + o.p * 3)));
    }
  }

  /** Ruckelt es länger als 3 s, fallen Schatten, Lichtkegel und Schwebeteilchen für diesen Einsatz weg. */
  private watchSpeed() {
    if (this.plain) return;
    this.slowMs = this.run.game.loop.actualFps < SLOW_FPS ? this.slowMs + this.run.game.loop.rawDelta : 0;
    if (this.slowMs < 3000) return;
    this.plain = true;
    for (const o of this.motes) o.img.destroy();
    this.motes = [];
    this.run.tweens.add({ targets: [this.veil, this.lamp], alpha: 0, duration: 600, onComplete: () => { this.veil.setVisible(false); this.lamp.setVisible(false); } });
  }
}
