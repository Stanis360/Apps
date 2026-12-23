import Phaser from 'phaser';
import { T } from '../texts/de';
import { isClassCard, isMaster, rollChoices, UPGRADES, type UpgradeId } from '../logic/upgrades';
import { host } from './host';
import { UPGRADE_ART } from './upgradeArt';
import type { RunScene } from './RunScene';
import { COLORS, sheen, textStyle } from './style';

/** Auswahl nach einem Level-up. Arbeitet alle offenen Level nacheinander ab. */
export class LevelUpScene extends Phaser.Scene {
  private cards: Phaser.GameObjects.Container[] = [];
  private choices: UpgradeId[] = [];
  private busy = false;

  constructor() { super('levelup'); }

  create() {
    const { width: w, height: h } = this.scale;
    this.add.rectangle(0, 0, w, h, COLORS.ink, 0.72).setOrigin(0);
    this.add.text(w / 2, 130, this.run().state.xp.level === 1 ? T.levelUp.start : T.levelUp.title, textStyle(52, '#ffe14d')).setOrigin(0.5);
    this.add.text(w / 2, 190, T.levelUp.pick(this.count()), textStyle(22, '#d6c8ff')).setOrigin(0.5);
    const kb = this.input.keyboard!;
    // gehaltene Tasten (Wiederholung) zählen nicht als neue Wahl
    const onKey = (i: number) => (ev: KeyboardEvent) => { if (!ev.repeat) this.choose(i); };
    ['ONE', 'TWO', 'THREE', 'FOUR'].forEach((k, i) => kb.on(`keydown-${k}`, onKey(i)));
    ['NUMPAD_ONE', 'NUMPAD_TWO', 'NUMPAD_THREE', 'NUMPAD_FOUR'].forEach((k, i) => kb.on(`keydown-${k}`, onKey(i)));
    this.showChoices();
  }

  /** Vierte Wahl aus dem Sternenbaum: eine Karte mehr. */
  private count() {
    return host().prestige.bought.includes('vierteWahl') ? 4 : 3;
  }

  private run() {
    return this.scene.get('run') as RunScene;
  }

  private showChoices() {
    this.cards.forEach((c) => c.destroy());
    this.cards = [];
    const run = this.run();
    this.choices = rollChoices(run.rng, run.state.owned, this.count(), run.classId, run.state.stats, run.state.xp.level - run.pendingLevels + 1);
    if (this.choices.length === 0) { this.finish(); return; }
    const w = this.scale.width;
    const cw = this.count() > 3 ? 284 : 320, gap = this.count() > 3 ? 24 : 40;
    const x0 = w / 2 - ((this.choices.length - 1) * (cw + gap)) / 2;
    this.choices.forEach((id, i) => {
      const have = run.state.owned[id] ?? 0;
      const c = this.add.container(x0 + i * (cw + gap), 400);
      const bg = this.add.graphics();
      const master = isMaster(id);
      bg.fillStyle(master ? COLORS.visor : COLORS.ink).fillRoundedRect(-cw / 2 - 4, -154, cw + 8, 308, 22);
      bg.fillStyle(0x3d2552).fillRoundedRect(-cw / 2, -150, cw, 300, 18);
      sheen(bg, -cw / 2, -150, cw, 300, 18);
      const [pic, badge] = UPGRADE_ART[id];
      bg.fillStyle(COLORS.ink, 0.5).fillCircle(0, -112, 31).lineStyle(2, master ? COLORS.visor : 0x8a6fb0, 0.9).strokeCircle(0, -112, 31);
      const icon = this.add.image(0, -112, pic);
      icon.setScale(Math.min(46 / icon.width, 46 / icon.height, 1.6));
      const extra = badge ? this.add.image(21, -92, badge) : null;
      extra?.setScale(Math.min(26 / extra.width, 26 / extra.height));
      const key = this.add.text(-cw / 2 + 26, -124, `${i + 1}`, textStyle(28, '#ffe14d')).setOrigin(0.5);
      const name = this.add.text(0, -44, T.upgrades[id].name, { ...textStyle(28, master ? '#ffe14d' : '#ffffff'), align: 'center', wordWrap: { width: cw - 30 } }).setOrigin(0.5);
      const desc = this.add.text(0, 30, T.upgrades[id].desc, { ...textStyle(20, '#d6c8ff'), align: 'center', wordWrap: { width: cw - 40 } }).setOrigin(0.5);
      const kind = this.add.text(0, 96, master ? T.levelUp.master : isClassCard(id) ? T.classes[run.classId].name : T.levelUp.everyone, textStyle(16, master ? '#ffe14d' : '#b3a8d0')).setOrigin(0.5);
      const stack = this.add.text(0, 124, master ? T.levelUp.once : T.levelUp.stack(have, UPGRADES[id].maxStacks), textStyle(18, '#3ce8d8')).setOrigin(0.5);
      c.add([bg, icon, ...(extra ? [extra] : []), key, name, desc, kind, stack]);
      c.setSize(cw, 300).setInteractive({ useHandCursor: true });
      c.on('pointerover', () => c.setScale(1.04));
      c.on('pointerout', () => c.setScale(1));
      c.on('pointerdown', () => this.choose(i));
      c.setScale(0.6).setAlpha(0);
      this.tweens.add({ targets: c, scale: 1, alpha: 1, duration: 180, delay: i * 60, ease: 'Back.easeOut' });
      this.cards.push(c);
    });
    // kurze Sperre, damit ein Doppelklick nicht gleich die nächste, ungesehene Auswahl trifft
    this.busy = true;
    this.time.delayedCall(300, () => { this.busy = false; });
  }

  private choose(i: number) {
    if (this.busy || i >= this.choices.length) return;
    this.busy = true;
    const run = this.run();
    run.applyChoice(this.choices[i]);
    run.pendingLevels--;
    if (run.pendingLevels > 0) this.showChoices();
    else this.finish();
  }

  private finish() {
    const run = this.run();
    run.pendingLevels = 0;
    this.scene.resume('run');
    this.scene.stop();
  }
}
