import Phaser from 'phaser';
import { T } from '../texts/de';
import { COLORS, textStyle } from './style';

export class PauseScene extends Phaser.Scene {
  constructor() { super('pause'); }

  create() {
    const { width: w, height: h } = this.scale;
    this.add.rectangle(0, 0, w, h, COLORS.ink, 0.7).setOrigin(0);
    this.add.text(w / 2, h / 2 - 30, T.pause.title, textStyle(72, '#ffe14d')).setOrigin(0.5);
    this.add.text(w / 2, h / 2 + 40, T.pause.hint, textStyle(24, '#d6c8ff')).setOrigin(0.5);
    const resume = () => {
      this.scene.resume('run');
      this.scene.stop();
    };
    this.input.keyboard!.once('keydown-ESC', resume);
    this.input.once('pointerdown', resume);
  }
}
