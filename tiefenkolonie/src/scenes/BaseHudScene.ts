import Phaser from 'phaser';
import { T } from '../texts/de';
import { BUILD, type Kind, type Stock, type StockItem } from '../logic/factory';
import { HUD_BOTTOM, HUD_TOP, KINDS, type BaseScene } from './BaseScene';
import { COLORS, textStyle } from './style';

const STOCK_SHOWN: StockItem[] = ['eisenbarren', 'kupferbarren', 'kristallerz'];
const CARD_W = 168, CARD_H = 84, CARD_GAP = 8;

/** Leisten über der Basis: Lagerbestand, Knöpfe, Bauleiste, Hinweise, Info und Abfrage. */
export class BaseHudScene extends Phaser.Scene {
  private base!: BaseScene;
  private gearText!: Phaser.GameObjects.Text;
  private stockTexts = new Map<StockItem, Phaser.GameObjects.Text>();
  private cards: { kind: Kind; g: Phaser.GameObjects.Graphics; c: Phaser.GameObjects.Container }[] = [];
  private buttons = new Map<string, Phaser.GameObjects.Text>();
  private hintText!: Phaser.GameObjects.Text;
  private hintTween?: Phaser.Tweens.Tween;
  private hoverText!: Phaser.GameObjects.Text;
  private confirm!: Phaser.GameObjects.Container;

  constructor() { super('basehud'); }

  create() {
    const { width: w, height: h } = this.scale;
    this.base = this.scene.get('base') as BaseScene;
    this.stockTexts = new Map();
    this.cards = [];
    this.buttons = new Map();

    // Leiste oben: Bestand und Knöpfe
    this.add.rectangle(0, 0, w, HUD_TOP, COLORS.ink, 0.88).setOrigin(0);
    STOCK_SHOWN.forEach((item, i) => {
      const x = 24 + i * 190;
      this.add.image(x, HUD_TOP / 2, `i-${item}`).setScale(1.5);
      this.stockTexts.set(item, this.add.text(x + 20, HUD_TOP / 2, '', textStyle(20)).setOrigin(0, 0.5));
    });
    this.gearText = this.add.text(24 + STOCK_SHOWN.length * 190, HUD_TOP / 2, '', textStyle(19, '#ffe14d')).setOrigin(0, 0.5);
    const button = (name: string, label: string, x: number, bg: string, color: string, onClick: () => void) => {
      const t = this.add.text(x, HUD_TOP / 2, label, { ...textStyle(19, color), backgroundColor: bg, padding: { x: 12, y: 6 }, strokeThickness: 0 })
        .setOrigin(1, 0.5).setInteractive({ useHandCursor: true });
      t.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) onClick(); });
      this.buttons.set(name, t);
      return t;
    };
    const back = button('back', T.base.back, w - 14, '#ffe14d', '#1b1230', () => {
      this.scene.stop('base');
      this.scene.start('menu');
    });
    button('reset', T.base.reset, back.x - back.width - 12, '#6b2a45', '#ffd6e0', () => this.showConfirm(true));

    // Bauleiste unten
    this.add.rectangle(0, h - HUD_BOTTOM, w, HUD_BOTTOM, COLORS.ink, 0.88).setOrigin(0);
    this.add.text(w / 2, h - HUD_BOTTOM + 8, T.base.controls, textStyle(14, '#9a8fb8')).setOrigin(0.5, 0);
    const total = KINDS.length * CARD_W + (KINDS.length - 1) * CARD_GAP;
    KINDS.forEach((kind, i) => {
      const x = w / 2 - total / 2 + CARD_W / 2 + i * (CARD_W + CARD_GAP);
      const c = this.add.container(x, h - CARD_H / 2 - 10);
      const g = this.add.graphics();
      const icon = this.add.image(-CARD_W / 2 + 32, 4, `b-${kind}`).setScale(BUILD[kind].size === 2 ? 0.66 : 1.2);
      const key = this.add.text(-CARD_W / 2 + 8, -CARD_H / 2 + 4, `${i + 1}`, textStyle(16, '#ffe14d'));
      const two = T.base.cardNames[kind];
      const name = this.add.text(-CARD_W / 2 + 62, two ? -10 : -12, two ?? T.base.names[kind], { ...textStyle(15), lineSpacing: -2 }).setOrigin(0, 0.5);
      const cost = this.add.text(-CARD_W / 2 + 62, two ? 26 : 18, T.base.cost(BUILD[kind].cost.eisenbarren ?? 0, BUILD[kind].cost.kupferbarren ?? 0), textStyle(12, '#d6c8ff')).setOrigin(0, 0.5);
      c.add([g, icon, key, name, cost]);
      c.setSize(CARD_W, CARD_H).setInteractive({ useHandCursor: true });
      c.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) this.base.toggleSelect(kind); });
      this.cards.push({ kind, g, c });
    });

    this.hintText = this.add.text(w / 2, h - HUD_BOTTOM - 40, '', textStyle(24)).setOrigin(0.5).setAlpha(0);
    this.hoverText = this.add.text(0, 0, '', { ...textStyle(16), backgroundColor: '#1b1230e6', padding: { x: 10, y: 8 }, lineSpacing: 4, strokeThickness: 0 })
      .setVisible(false).setDepth(10);
    this.buildConfirm(w, h);

    const onStock = (s: Stock) => this.drawStock(s);
    const onSelect = () => this.drawCards();
    const onHint = (text: string) => this.hint(text);
    const onHover = (text: string | null, x: number, y: number) => this.hover(text, x, y);
    const ev = this.base.events;
    ev.on('stock', onStock);
    ev.on('select', onSelect);
    ev.on('hint', onHint);
    ev.on('hover', onHover);
    this.events.once('shutdown', () => {
      ev.off('stock', onStock);
      ev.off('select', onSelect);
      ev.off('hint', onHint);
      ev.off('hover', onHover);
    });
    this.drawStock(this.base.factory.stock);
  }

  /** Mitte eines Knopfes in Seitenkoordinaten (für den Rauchtest). */
  buttonPos(name: string) {
    const t = this.buttons.get(name)!;
    const b = t.getBounds();
    const r = this.game.canvas.getBoundingClientRect();
    return { x: r.left + (b.centerX * r.width) / this.scale.width, y: r.top + (b.centerY * r.height) / this.scale.height };
  }

  private drawStock(s: Stock) {
    for (const [item, t] of this.stockTexts) t.setText(`${s[item]} ${T.base.items[item]}`);
    const tiers = this.base.factory.tiers;
    this.gearText.setText(`${T.base.tier(T.base.gear.waffe, tiers.waffe)} · ${T.base.tier(T.base.gear.ruestung, tiers.ruestung)}`);
    this.drawCards();
  }

  private drawCards() {
    const stock = this.base.factory.stock;
    for (const { kind, g, c } of this.cards) {
      const on = this.base.selected === kind;
      const affordable = Object.entries(BUILD[kind].cost).every(([k, n]) => stock[k as StockItem] >= (n ?? 0));
      g.clear();
      g.fillStyle(on ? COLORS.visor : COLORS.ink).fillRoundedRect(-CARD_W / 2 - 3, -CARD_H / 2 - 3, CARD_W + 6, CARD_H + 6, 16);
      g.fillStyle(on ? 0x4a2f66 : 0x2e1d42).fillRoundedRect(-CARD_W / 2, -CARD_H / 2, CARD_W, CARD_H, 14);
      c.setAlpha(affordable ? 1 : 0.45);
    }
  }

  private hint(text: string) {
    this.hintTween?.stop();
    this.hintText.setText(text).setAlpha(1);
    this.hintTween = this.tweens.add({ targets: this.hintText, alpha: 0, delay: 1400, duration: 500 });
  }

  private hover(text: string | null, x: number, y: number) {
    if (!text) {
      this.hoverText.setVisible(false);
      return;
    }
    const { width: w, height: h } = this.scale;
    this.hoverText.setText(text).setVisible(true);
    const px = Math.min(x + 18, w - this.hoverText.width - 8);
    const py = Math.min(y + 18, h - HUD_BOTTOM - this.hoverText.height - 8);
    this.hoverText.setPosition(px, Math.max(HUD_TOP + 4, py));
  }

  private buildConfirm(w: number, h: number) {
    const shade = this.add.rectangle(0, 0, w, h, COLORS.ink, 0.6).setOrigin(0).setInteractive();
    const panel = this.add.graphics();
    panel.fillStyle(COLORS.ink).fillRoundedRect(w / 2 - 245, h / 2 - 95, 490, 190, 22);
    panel.fillStyle(0x4a2f66).fillRoundedRect(w / 2 - 240, h / 2 - 90, 480, 180, 18);
    const ask = this.add.text(w / 2, h / 2 - 40, T.base.resetAsk, textStyle(28)).setOrigin(0.5);
    const yes = this.add.text(w / 2 - 20, h / 2 + 40, T.base.yes, { ...textStyle(22, '#ffffff'), backgroundColor: '#c0392b', padding: { x: 16, y: 8 }, strokeThickness: 0 })
      .setOrigin(1, 0.5).setInteractive({ useHandCursor: true });
    const no = this.add.text(w / 2 + 20, h / 2 + 40, T.base.no, { ...textStyle(22, '#1b1230'), backgroundColor: '#d6c8ff', padding: { x: 16, y: 8 }, strokeThickness: 0 })
      .setOrigin(0, 0.5).setInteractive({ useHandCursor: true });
    yes.on('pointerdown', (p: Phaser.Input.Pointer) => {
      if (p.button !== 0) return;
      this.base.resetGame();
      this.showConfirm(false);
    });
    no.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) this.showConfirm(false); });
    this.buttons.set('yes', yes);
    this.buttons.set('no', no);
    this.confirm = this.add.container(0, 0, [shade, panel, ask, yes, no]).setDepth(20).setVisible(false);
  }

  private showConfirm(on: boolean) {
    this.confirm.setVisible(on);
    this.base.inputLocked = on;
    if (on) this.base.setSelected(null);
  }
}
