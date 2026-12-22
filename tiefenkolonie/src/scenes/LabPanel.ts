import Phaser from 'phaser';
import type { Stock, StockItem } from '../logic/factory';
import { MODULE_IDS, moduleCost, slotCost, type ModuleId } from '../logic/modules';
import { T } from '../texts/de';
import type { BaseScene } from './BaseScene';
import { COLORS, tappable, textStyle } from './style';

const W = 960, ROW = 62, HEAD = 104;
type Text = Phaser.GameObjects.Text;

/** Auswahl im Labor: Module bauen, verbessern, einsetzen und Steckplätze kaufen. */
export class LabPanel {
  private box: Phaser.GameObjects.Container;
  private back: Phaser.GameObjects.Graphics;
  private have: Text;
  private rows: { id: ModuleId | 'slot'; name: Text; info: Text; buy: Text; fit: Text | null }[];
  private readonly x: number;
  private readonly top: number;

  constructor(scene: Phaser.Scene, private readonly base: BaseScene, register: (name: string, t: Text) => void, private readonly ask: (text: string, onYes: () => void) => void) {
    const { width: w, height: h } = scene.scale, L = T.base.lab;
    const ids = [...MODULE_IDS, 'slot'] as const;
    const height = HEAD + ids.length * ROW + 14;
    this.x = (w - W) / 2;
    this.top = (h - height) / 2;
    const { x, top } = this;
    const shade = scene.add.rectangle(0, 0, w, h, COLORS.ink, 0.6).setOrigin(0).setInteractive();
    const panel = scene.add.graphics();
    panel.fillStyle(COLORS.ink).fillRoundedRect(x - 5, top - 5, W + 10, height + 10, 22);
    panel.fillStyle(0x4a2f66).fillRoundedRect(x, top, W, height, 18);
    this.back = scene.add.graphics();
    const button = (name: string, right: number, y: number, label: string, onClick: () => void) => {
      const t = scene.add.text(right, y, label, { ...textStyle(18), backgroundColor: '#2e8b57', padding: { x: 12, y: 9 }, strokeThickness: 0 }).setOrigin(1, 0.5);
      t.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) onClick(); });
      register(name, t);
      return t;
    };
    this.have = scene.add.text(x + 24, top + 50, '', { ...textStyle(16), lineSpacing: 2 });
    const close = button('labClose', x + W - 24, top + 44, T.base.spend.close, () => this.show(false)).setBackgroundColor('#d6c8ff').setColor('#1b1230');
    tappable(close, 56);
    this.rows = ids.map((id, i) => {
      const y = this.rowY(i);
      return {
        id,
        name: scene.add.text(x + 40, y - 13, '', textStyle(19)).setOrigin(0, 0.5),
        info: scene.add.text(x + 40, y + 13, '', textStyle(15)).setOrigin(0, 0.5),
        buy: button(`lab-${id}`, x + W - 36, y, L.build, () => this.buy(id)),
        fit: id === 'slot' ? null : button(`fit-${id}`, x + W - 176, y, L.fit, () => this.base.toggleModule(id)),
      };
    });
    this.box = scene.add.container(0, 0, [shade, panel, this.back, scene.add.text(x + 24, top + 18, L.title, textStyle(26, '#ffe14d')), this.have, close,
      ...this.rows.flatMap((r) => [r.name, r.info, r.buy, ...(r.fit ? [r.fit] : [])])]).setDepth(15).setVisible(false);
  }

  get visible(): boolean {
    return this.box.visible;
  }

  show(on: boolean) {
    this.box.setVisible(on);
    this.base.inputLocked = on;
    if (on) this.base.setSelected(null);
    this.draw();
  }

  private rowY(i: number): number {
    return this.top + HEAD + i * ROW + ROW / 2;
  }

  private price(cost: Partial<Stock>, have?: Stock): string {
    return T.base.price((Object.entries(cost) as [StockItem, number][]).map(([k, n]) => [n - (have?.[k] ?? 0), T.base.items[k]]));
  }

  private buy(id: ModuleId | 'slot') {
    const f = this.base.factory, L = T.base.lab;
    if (id === 'slot') this.ask(L.ask(L.slot(f.slots + 1), this.price(slotCost(f.slots)!)), () => this.base.buySlot());
    else this.ask(L.ask(L.level(L.names[id], f.modules[id] + 1), this.price(moduleCost(f.modules[id])!)), () => this.base.buyModule(id));
  }

  draw() {
    if (!this.visible) return;
    const f = this.base.factory, s = f.stock, L = T.base.lab, I = T.base.items;
    const stock = (['schaltkreis', 'titanstahl', 'leuchterz', 'glutstein'] as const).map((k) => `${s[k]} ${I[k]}`).join(', ');
    this.have.setText(`${L.have(stock)}\n${L.fitted(f.fitted.length, f.slots, '')}. ${L.swap}`);
    this.back.clear();
    this.rows.forEach(({ id, name, info, buy, fit }, i) => {
      const on = id !== 'slot' && f.fitted.includes(id);
      const level = id === 'slot' ? f.slots : f.modules[id];
      const cost = id === 'slot' ? slotCost(level) : moduleCost(level);
      const effect = (n: number) => (id === 'slot' ? L.slotWhat : L.effect[id](n));
      const missing = cost ? this.price(cost, s) : '';
      this.back.fillStyle(on ? 0x2a4a4f : 0x2e1d42).fillRoundedRect(this.x + 20, this.rowY(i) - ROW / 2 + 3, W - 40, ROW - 6, 12);
      if (id === 'slot') name.setText(cost ? L.slot(level + 1) : L.slot(level));
      else name.setText(level > 0 ? `${L.level(L.names[id], level)}: ${effect(level)}` : L.names[id]);
      const next = id === 'slot' ? '' : level + 1;
      info.setColor(!cost || !missing ? '#8ff0b0' : '#ffb3a8');
      if (!cost) info.setText(L.max);
      else if (next === '') info.setText(missing ? `${effect(0)} · ${L.lack(missing)}` : `${effect(0)} · ${this.price(cost)}`);
      else info.setText((missing ? L.short : L.next)(next, effect(next), missing || this.price(cost)));
      tappable(buy.setText(id !== 'slot' && level > 0 ? L.upgrade : L.build).setVisible(!!cost && !missing), ROW - 6);
      if (fit) tappable(fit.setText(on ? L.unfit : L.fit).setBackgroundColor(on ? '#6b2a45' : '#2f6fb0').setVisible(level > 0), ROW - 6);
    });
  }
}
