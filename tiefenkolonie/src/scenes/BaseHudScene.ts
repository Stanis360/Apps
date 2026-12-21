import Phaser from 'phaser';
import { T } from '../texts/de';
import { textStyle } from './style';

/** Leisten und Knöpfe über der Basis. */
export class BaseHudScene extends Phaser.Scene {
  constructor() { super('basehud'); }

  create() {
    const w = this.scale.width;
    const back = this.add.text(w - 16, 14, T.base.back, { ...textStyle(22, '#1b1230'), backgroundColor: '#ffe14d', padding: { x: 14, y: 6 }, strokeThickness: 0 })
      .setOrigin(1, 0).setInteractive({ useHandCursor: true });
    back.on('pointerdown', () => {
      this.scene.stop('base');
      this.scene.start('menu');
    });
  }
}
