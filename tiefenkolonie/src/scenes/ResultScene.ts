import Phaser from 'phaser';
import { T, formatTime } from '../texts/de';
import { COLORS, textStyle } from './style';

export interface RunResult {
  outcome: 'flucht' | 'tod' | 'sieg';
  ore: number;
  timeSec: number;
  kills: number;
  level: number;
}

export class ResultScene extends Phaser.Scene {
  constructor() { super('result'); }

  create(data: RunResult) {
    const { width: w } = this.scale;
    this.add.rectangle(0, 0, w, this.scale.height, COLORS.ink).setOrigin(0);
    const color = data.outcome === 'tod' ? '#ff4d6d' : data.outcome === 'sieg' ? '#ffe14d' : '#5fd068';
    this.add.text(w / 2, 150, T.result[data.outcome], textStyle(data.outcome === 'tod' ? 40 : 64, color)).setOrigin(0.5);
    const lines = [T.result.ore(data.ore), T.result.time(formatTime(data.timeSec)), T.result.kills(data.kills), T.result.level(data.level)];
    lines.forEach((l, i) => this.add.text(w / 2, 270 + i * 50, l, textStyle(30)).setOrigin(0.5));
    this.add.image(w / 2 - 110, 270, 'ore').setScale(1.2);

    const btn = this.add.text(w / 2, 530, T.result.again, { ...textStyle(36, '#1b1230'), backgroundColor: '#5fd068', padding: { x: 24, y: 10 }, strokeThickness: 0 })
      .setOrigin(0.5).setInteractive({ useHandCursor: true });
    this.add.text(w / 2, 585, T.result.againHint, textStyle(18, '#9a8fb8')).setOrigin(0.5);
    const again = () => this.scene.start('menu');
    btn.on('pointerdown', again);
    this.time.delayedCall(400, () => this.input.keyboard!.once('keydown-ENTER', again));
  }
}
