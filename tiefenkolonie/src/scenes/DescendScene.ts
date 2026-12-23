import Phaser from 'phaser';
import { audio } from '../audio';
import { T } from '../texts/de';
import { depthMult, ENDLESS } from '../logic/endless';
import { LAYERS } from '../logic/layers';
import type { RunScene } from './RunScene';
import { COLORS, sheen, textStyle } from './style';

const CARD_W = 400, CARD_H = 230;

/** Nach dem Boss: Beute sichern oder mit dem Aufzug in die nächste Tiefe. */
export class DescendScene extends Phaser.Scene {
  private busy = true;

  constructor() { super('descend'); }

  create() {
    const run = this.scene.get('run') as RunScene;
    const { width: w, height: h } = this.scale;
    audio.play('levelup');
    this.add.rectangle(0, 0, w, h, COLORS.ink, 0.78).setOrigin(0);
    this.add.text(w / 2, 120, T.endless.done(run.depth), textStyle(52, '#ffe14d')).setOrigin(0.5);
    this.add.text(w / 2, 186, T.endless.ask, textStyle(28)).setOrigin(0.5);
    const next = run.depth + 1, m = depthMult(next);
    const num = (x: number) => x.toLocaleString('de-DE', { maximumFractionDigits: 1 });
    this.card('up', 1, COLORS.player, T.endless.up, T.endless.upDesc(run.securedOre, run.state.glow, T.base.items[LAYERS[run.layer].rare ?? 'leuchterz']), () => run.endRun('sieg'));
    this.card('down', 2, 0xff8a3d, T.endless.down, T.endless.downDesc(next, num(m.hp), num(m.dmg), next >= ENDLESS.twoBossesFrom), () => run.descend());
    this.add.text(w / 2, 545, T.endless.risk, textStyle(20, '#d6c8ff')).setOrigin(0.5);
    this.add.text(w / 2, 585, T.endless.keys, textStyle(18, '#9a8fb8')).setOrigin(0.5);
    // kurze Sperre: wer im Kampf noch klickt, soll nicht aus Versehen wählen
    this.busy = true;
    this.time.delayedCall(500, () => { this.busy = false; });
  }

  /** Mitte einer Karte (Rauchtest). */
  pos(name: 'up' | 'down') {
    return { x: this.scale.width / 2 + (name === 'up' ? -1 : 1) * (CARD_W / 2 + 20), y: 370 };
  }

  private card(name: 'up' | 'down', key: number, color: number, title: string, desc: string, go: () => void) {
    const { x, y } = this.pos(name);
    const g = this.add.graphics();
    g.fillStyle(COLORS.ink).fillRoundedRect(-CARD_W / 2 - 4, -CARD_H / 2 - 4, CARD_W + 8, CARD_H + 8, 22);
    g.fillStyle(0x3d2552).fillRoundedRect(-CARD_W / 2, -CARD_H / 2, CARD_W, CARD_H, 18);
    g.fillStyle(color).fillRoundedRect(-CARD_W / 2, -CARD_H / 2, CARD_W, 72, { tl: 18, tr: 18, bl: 0, br: 0 });
    sheen(g, -CARD_W / 2, -CARD_H / 2, CARD_W, CARD_H, 18);
    const head = this.add.text(0, -CARD_H / 2 + 36, `${key} · ${title}`, { ...textStyle(30, '#1b1230'), strokeThickness: 0 }).setOrigin(0.5);
    const body = this.add.text(0, 36, desc, { ...textStyle(22, '#ffffff'), align: 'center', lineSpacing: 4 }).setOrigin(0.5);
    const c = this.add.container(x, y, [g, head, body]).setSize(CARD_W, CARD_H).setInteractive({ useHandCursor: true });
    const pick = () => {
      if (this.busy) return;
      this.busy = true;
      this.scene.stop();
      go();
    };
    c.on('pointerover', () => c.setScale(1.03));
    c.on('pointerout', () => c.setScale(1));
    c.on('pointerdown', pick);
    for (const k of [key === 1 ? 'ONE' : 'TWO', key === 1 ? 'NUMPAD_ONE' : 'NUMPAD_TWO']) {
      this.input.keyboard!.on(`keydown-${k}`, (e: KeyboardEvent) => { if (!e.repeat) pick(); });
    }
  }
}
