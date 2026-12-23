import Phaser from 'phaser';
import { hash } from '../gfx/paint';
import { Terrain, THEMES } from '../gfx/terrain';
import { COLORS } from './style';

const W = 40, H = 23;

/** Hintergrund der Menüs: eine Höhle der gewählten Schicht, abgedunkelt, damit die Schrift gut lesbar bleibt. */
export class Backdrop {
  private objs: Phaser.GameObjects.GameObject[] = [];

  constructor(private scene: Phaser.Scene, layer: number, private dim = 0.5) { this.show(layer); }

  show(layer: number) {
    for (const o of this.objs) o.destroy();
    const { scene } = this, { width: w, height: h } = scene.scale, theme = THEMES[layer];
    const before = new Set(scene.children.list);
    // Fels am Rand, unten und oben dicker, mit unruhiger Kante
    const rim = (i: number, s: number, base: number) => base + Math.round((hash(Math.floor(i / 3), s, layer) + hash(Math.floor(i / 7), s, layer + 9)) * 1.9);
    const solid = (x: number, y: number) => y < rim(x, 1, 1) || y >= H - rim(x, 2, 1) || x < rim(y, 3, 1) || x >= W - rim(y, 4, 1);
    new Terrain(scene, { w: W, h: H, solid }, theme, { seed: layer * 7, density: 0.13 }).update({ x: 0, y: 0, right: w, bottom: h });
    for (const [x, y, s] of [[0.14, 0.8, 5], [0.88, 0.7, 6], [0.5, 0.2, 9]]) {
      const g = scene.add.image(x * w, y * h, 'schein').setTint(theme.shine).setBlendMode(Phaser.BlendModes.ADD).setScale(s).setAlpha(0.16);
      scene.tweens.add({ targets: g, alpha: 0.28, yoyo: true, repeat: -1, duration: 2600 + s * 200, ease: 'Sine.easeInOut' });
    }
    scene.add.rectangle(0, 0, w, h, COLORS.ink, this.dim).setOrigin(0);
    for (let i = 0; i < 22; i++) {
      const m = scene.add.image(hash(i, 1) * w, hash(i, 2) * h, 'schein').setTint(theme.shine).setBlendMode(Phaser.BlendModes.ADD).setScale(0.06 + hash(i, 3) * 0.1).setAlpha(0);
      scene.tweens.add({ targets: m, y: m.y - 60 - hash(i, 4) * 60, alpha: 0.7, yoyo: true, repeat: -1, delay: hash(i, 5) * 3000, duration: 3500 + hash(i, 6) * 2500, ease: 'Sine.easeInOut' });
    }
    this.objs = scene.children.list.filter((o) => !before.has(o));
    // hinter alles andere, in der gemalten Reihenfolge
    this.objs.forEach((o, i) => (o as Phaser.GameObjects.Image).setDepth(-100 + i));
  }
}
