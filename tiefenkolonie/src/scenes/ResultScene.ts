import Phaser from 'phaser';
import { audio } from '../audio';
import { T, formatTime } from '../texts/de';
import { COLORS, textStyle } from './style';
import { Backdrop } from './Backdrop';
import { host } from './host';
import type { ClassId } from '../logic/stats';
import { LAYERS, type LayerId } from '../logic/layers';
import { canFound, pendingStars } from '../logic/prestige';
import { ORDER_RUN_SEC } from '../logic/orders';
import { freePoints, runClassXp } from '../logic/skills';

export interface RunResult {
  outcome: 'flucht' | 'tod' | 'sieg';
  ore: number;
  /** Davon durch Gefahr, Reiche Adern und Wache Höhle. */
  bonusOre: number;
  timeSec: number;
  kills: number;
  level: number;
  runId: number;
  classId: ClassId;
  layer: LayerId;
  glow: number;
  /** Tiefste geschaffte Tiefe, 0 = keine. */
  depth: number;
  newRecord: boolean;
}

export class ResultScene extends Phaser.Scene {
  constructor() { super('result'); }
  /** Letztes Ergebnis (Rauchtest). */
  last: RunResult | null = null;

  create(data: RunResult) {
    audio.music('basis');
    this.last = data;
    const { width: w } = this.scale;
    new Backdrop(this, data.layer, 0.6);
    const color = data.outcome === 'tod' ? '#ff4d6d' : data.outcome === 'sieg' ? '#ffe14d' : '#5fd068';
    this.add.text(w / 2, 150, T.result[data.outcome], textStyle(data.outcome === 'tod' ? 40 : 64, color)).setOrigin(0.5);
    const classXp = runClassXp(data.level, data.outcome);
    // genau einmal je Einsatz
    host().creditRun(data.runId, data.ore, { classId: data.classId, xp: classXp }, { glow: data.glow, rare: LAYERS[data.layer].rare, newOrders: data.outcome === 'sieg' || data.timeSec >= ORDER_RUN_SEC });
    if (data.depth > 0) this.add.text(w / 2, 205, T.endless.result(data.depth, data.newRecord), textStyle(26, '#ff8a3d')).setOrigin(0.5);
    const lines = [T.result.ore(data.ore, data.bonusOre), T.result.time(formatTime(data.timeSec)), T.result.kills(data.kills), T.result.level(data.level)];
    lines.forEach((l, i) => this.add.text(w / 2, 250 + i * 46, l, textStyle(30)).setOrigin(0.5));
    const credited = data.glow > 0 ? `${T.result.credited(data.ore)} · ${T.result.glow(data.glow, T.base.items[LAYERS[data.layer].rare!])}` : T.result.credited(data.ore);
    this.add.text(w / 2, 432, credited, textStyle(24, '#4da6ff')).setOrigin(0.5);
    const p = host().progress;
    this.add.text(w / 2, 470, T.result.classXp(classXp, T.classes[data.classId].name, freePoints(p, data.classId)), textStyle(22, '#ffe14d')).setOrigin(0.5);

    const btn = this.add.text(w / 2, 530, T.result.again, { ...textStyle(36, '#1b1230'), backgroundColor: '#5fd068', padding: { x: 24, y: 10 }, strokeThickness: 0 })
      .setOrigin(0.5).setInteractive({ useHandCursor: true });
    this.add.text(w / 2, 585, T.result.againHint, textStyle(18, '#9a8fb8')).setOrigin(0.5);
    if (canFound(host().prestige)) this.add.text(w / 2, 640, T.stars.resultReady(pendingStars(host().prestige)), textStyle(22, '#ffe14d')).setOrigin(0.5);
    const again = () => this.scene.start('base');
    btn.on('pointerdown', () => go());
    let gone = false;
    const go = (e?: KeyboardEvent) => { if (gone || e?.repeat) return; gone = true; again(); };
    this.time.delayedCall(400, () => this.input.keyboard!.on('keydown-ENTER', go));
  }
}
