import Phaser from 'phaser';
import { T } from '../texts/de';
import { COLORS, textStyle } from './style';

export class MenuScene extends Phaser.Scene {
  constructor() { super('menu'); }

  create() {
    const { width: w, height: h } = this.scale;
    this.add.rectangle(0, 0, w, h, COLORS.ink).setOrigin(0);
    // ein paar Kristalle als Deko
    for (let i = 0; i < 26; i++) {
      this.add.image(Phaser.Math.Between(40, w - 40), Phaser.Math.Between(40, h - 40), i % 3 ? 'gem' : 'ore')
        .setAlpha(0.25).setScale(Phaser.Math.FloatBetween(0.8, 1.6)).setAngle(Phaser.Math.Between(-20, 20));
    }
    this.add.text(w / 2, 150, T.title, textStyle(84, '#ffe14d')).setOrigin(0.5);
    this.add.text(w / 2, 225, T.subtitle, textStyle(28, '#3ce8d8')).setOrigin(0.5);

    this.add.image(w / 2 - 190, 340, 'player').setScale(2.2);
    this.add.text(w / 2 - 140, 318, T.menu.classTitle, textStyle(30)).setOrigin(0, 0.5);
    this.add.text(w / 2 - 140, 358, T.menu.classDesc, textStyle(20, '#d6c8ff')).setOrigin(0, 0.5);

    const btn = this.add.text(w / 2, 470, T.menu.start, { ...textStyle(40, '#1b1230'), backgroundColor: '#5fd068', padding: { x: 28, y: 12 }, stroke: '#1b1230', strokeThickness: 0 })
      .setOrigin(0.5).setInteractive({ useHandCursor: true });
    this.tweens.add({ targets: btn, scale: 1.05, yoyo: true, repeat: -1, duration: 700, ease: 'Sine.easeInOut' });
    this.add.text(w / 2, 528, T.menu.startHint, textStyle(18, '#9a8fb8')).setOrigin(0.5);
    this.add.text(w / 2, 610, T.menu.goal, textStyle(20, '#d6c8ff')).setOrigin(0.5);
    this.add.text(w / 2, 650, T.menu.controls, textStyle(18, '#9a8fb8')).setOrigin(0.5);

    const start = () => this.scene.start('run');
    btn.on('pointerdown', start);
    this.input.keyboard!.once('keydown-ENTER', start);
  }
}
