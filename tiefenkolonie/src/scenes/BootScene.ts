import Phaser from 'phaser';
import { TILE } from '../logic/cave';
import { paintMachines } from '../gfx/machines';
import { css, paintTex } from '../gfx/paint';
import { paintSprites } from '../gfx/sprites';

/** Malt beim Start alle Bilder, siehe src/gfx/. */
export class BootScene extends Phaser.Scene {
  constructor() { super('boot'); }

  create() {
    paintSprites(this.textures);
    paintMachines(this.textures);
    // Gesperrtes Gebiet der Basis: abgedunkelt, schräg gestreift (kachelbar)
    paintTex(this.textures, 'sperre', 64, 64, (g) => {
      g.fillStyle = css(0x140a22, 0.68);
      g.fillRect(0, 0, 64, 64);
      g.fillStyle = css(0xffe14d, 0.1);
      for (let c = 0; c <= 128; c += 32) { g.beginPath(); g.moveTo(c, 0); g.lineTo(c + 12, 0); g.lineTo(c - 52, 64); g.lineTo(c - 64, 64); g.fill(); }
    });
    // Unsichtbare Kacheln der Höhle: 0 und 1 Boden, 2 Wand, 3 Lava, 4 Magnetfelsen
    paintTex(this.textures, 'tiles', TILE * 5, TILE, () => {});
    this.scene.start('base');
  }
}
