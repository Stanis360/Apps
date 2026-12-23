import Phaser from 'phaser';
import { T } from '../texts/de';
import type { ClassId } from '../logic/stats';
import { SKILLS, XP_PER_POINT, buy, canBuy, freePoints, refund, type SkillId } from '../logic/skills';
import { COLORS, sheen, tappable, textStyle } from './style';
import { Backdrop } from './Backdrop';
import { host } from './host';

const CARD_W = 360, CARD_H = 112;
const COL_X = [470, 860];
const ROW_Y = [270, 420, 570];

/** Skillbaum einer Klasse: 3 Reihen mit je 2 Fähigkeiten. */
export class SkillTreeScene extends Phaser.Scene {
  private classId: ClassId = 'soldat';
  private layer?: Phaser.GameObjects.Container;
  private hint?: Phaser.GameObjects.Text;

  constructor() { super('skills'); }

  create(data: { classId?: ClassId }) {
    this.classId = data.classId ?? 'soldat';
    const { width: w, height: h } = this.scale;
    new Backdrop(this, (this.registry.get('lastLayer') as number | undefined) ?? 1, 0.74);
    this.add.text(w / 2, 50, T.skillTree.title(T.classes[this.classId].name), textStyle(44, '#ffe14d')).setOrigin(0.5);
    this.add.text(w / 2, 160, T.skillTree.help, textStyle(16, '#9a8fb8')).setOrigin(0.5);
    ROW_Y.forEach((y, i) => this.add.text(150, y, T.skillTree.row(i + 1), textStyle(20, '#3ce8d8')).setOrigin(0.5));
    this.hint = this.add.text(w / 2, 642, '', textStyle(18, '#5fd068')).setOrigin(0.5);

    const refundBtn = this.button(w / 2 - 170, 686, T.skillTree.refund, '#ff8a3d');
    refundBtn.on('pointerdown', (p: Phaser.Input.Pointer) => {
      if (p.button !== 0) return;
      refund(host().progress, this.classId);
      host().save();
      this.flash(T.skillTree.refunded, '#ff8a3d');
      this.render();
    });
    const backBtn = this.button(w / 2 + 170, 686, T.skillTree.back, '#3ce8d8');
    let left = false;
    const back = () => {
      if (left) return;
      left = true;
      this.scene.start('menu');
    };
    backBtn.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) back(); });
    const kb = this.input.keyboard!;
    kb.on('keydown-ESC', back);
    kb.on('keydown-K', (e: KeyboardEvent) => { if (!e.repeat) back(); });
    this.render();
  }

  private button(x: number, y: number, label: string, bg: string) {
    return tappable(this.add.text(x, y, label, { ...textStyle(20, '#1b1230'), backgroundColor: bg, padding: { x: 14, y: 6 }, strokeThickness: 0 })
      .setOrigin(0.5), 64);
  }

  private flash(msg: string, color = '#5fd068') {
    this.hint?.setText(msg).setColor(color).setAlpha(1);
    this.tweens.killTweensOf(this.hint!);
    this.tweens.add({ targets: this.hint, alpha: 0, delay: 1400, duration: 400 });
  }

  /** Zeichnet Kopfzeile, Verbindungen und Karten neu. */
  private render() {
    this.layer?.destroy();
    const L = this.add.container(0, 0);
    this.layer = L;
    const p = host().progress, c = this.classId, w = this.scale.width;
    const xp = p.xp[c];
    L.add(this.add.text(w / 2, 100, T.skillTree.xp(xp, XP_PER_POINT - (xp % XP_PER_POINT)), textStyle(20, '#d6c8ff')).setOrigin(0.5));
    L.add(this.add.text(w / 2, 130, T.skillTree.free(freePoints(p, c)), textStyle(24, '#5fd068')).setOrigin(0.5));

    // Verbindungen zwischen den Reihen
    const lines = this.add.graphics();
    L.add(lines);
    for (let r = 0; r < 2; r++) {
      const unlocked = p.bought[c].some((id) => SKILLS[c].find((s) => s.id === id)?.row === r + 1);
      lines.lineStyle(4, unlocked ? COLORS.visor : 0x3a2a52);
      for (const x1 of COL_X) for (const x2 of COL_X) {
        lines.lineBetween(x1, ROW_Y[r] + CARD_H / 2, x2, ROW_Y[r + 1] - CARD_H / 2);
      }
    }

    SKILLS[c].forEach((sk, i) => {
      const x = COL_X[i % 2], y = ROW_Y[sk.row - 1];
      const owned = p.bought[c].includes(sk.id);
      const can = canBuy(p, c, sk.id);
      const prevRowOk = sk.row === 1 || p.bought[c].some((id) => SKILLS[c].find((s) => s.id === id)?.row === sk.row - 1);
      const g = this.add.graphics();
      g.fillStyle(owned ? COLORS.visor : can ? 0x5fd068 : COLORS.ink).fillRoundedRect(x - CARD_W / 2 - 4, y - CARD_H / 2 - 4, CARD_W + 8, CARD_H + 8, 20);
      g.fillStyle(owned ? 0x4a2f66 : 0x2e1d42).fillRoundedRect(x - CARD_W / 2, y - CARD_H / 2, CARD_W, CARD_H, 16);
      sheen(g, x - CARD_W / 2, y - CARD_H / 2, CARD_W, CARD_H, 16);
      const txt = T.skills[sk.id];
      const name = this.add.text(x - CARD_W / 2 + 18, y - 34, txt.name, textStyle(24, owned ? '#ffe14d' : '#ffffff')).setOrigin(0, 0.5);
      const desc = this.add.text(x - CARD_W / 2 + 18, y - 2, txt.desc, { ...textStyle(16, '#d6c8ff'), wordWrap: { width: CARD_W - 36 } }).setOrigin(0, 0.5);
      const status = owned ? T.skillTree.owned : !prevRowOk ? T.skillTree.locked : can ? T.skillTree.buy(sk.cost) : T.skillTree.tooExpensive;
      const st = this.add.text(x - CARD_W / 2 + 18, y + 34, status, textStyle(15, owned ? '#ffe14d' : can ? '#5fd068' : '#9a8fb8')).setOrigin(0, 0.5);
      const zone = this.add.zone(x, y, CARD_W, CARD_H).setInteractive({ useHandCursor: can });
      zone.setData('skill', sk.id);
      zone.on('pointerdown', (ptr: Phaser.Input.Pointer) => { if (ptr.button === 0) this.tryBuy(sk.id); });
      L.add([g, name, desc, st, zone]);
      if (!owned && !can) [g, name, desc, st].forEach((o) => o.setAlpha(0.6));
    });
  }

  tryBuy(id: SkillId): boolean {
    if (!buy(host().progress, this.classId, id)) return false;
    host().save();
    this.flash(T.skillTree.bought(T.skills[id].name));
    this.render();
    return true;
  }

  /** Seitenkoordinaten der Karte einer Fähigkeit (für den Rauchtest). */
  cardPos(id: SkillId): { x: number; y: number } | null {
    const i = SKILLS[this.classId].findIndex((s) => s.id === id);
    if (i < 0) return null;
    const r = this.game.canvas.getBoundingClientRect();
    const x = COL_X[i % 2], y = ROW_Y[SKILLS[this.classId][i].row - 1];
    return { x: r.left + (x * r.width) / this.scale.width, y: r.top + (y * r.height) / this.scale.height };
  }
}
