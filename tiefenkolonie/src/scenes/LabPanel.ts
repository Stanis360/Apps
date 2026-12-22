import type Phaser from 'phaser';
import type { Stock, StockItem } from '../logic/factory';
import { MODULE_IDS, moduleCost, slotCost, type ModuleId } from '../logic/modules';
import { T } from '../texts/de';
import type { BaseScene } from './BaseScene';
import { ListPanel, PANEL_W, type Ask, type Register, type Text } from './ListPanel';

const IDS = [...MODULE_IDS, 'slot'] as const;
type RowId = (typeof IDS)[number];

/** Auswahl im Labor: Module bauen, verbessern, einsetzen und Steckplätze kaufen. */
export class LabPanel extends ListPanel {
  private buttons: { buy: Text; fit: Text | null }[];

  constructor(scene: Phaser.Scene, base: BaseScene, register: Register, private readonly ask: Ask) {
    super(scene, base, register, 'lab', T.base.lab.title, IDS.length, 62);
    this.buttons = IDS.map((id, i) => ({
      buy: this.button(`lab-${id}`, this.x + PANEL_W - 36, this.rowY(i), '', () => this.buy(id)),
      fit: id === 'slot' ? null : this.button(`fit-${id}`, this.x + PANEL_W - 176, this.rowY(i), '', () => this.base.toggleModule(id)),
    }));
  }

  private price(cost: Partial<Stock>, have?: Stock): string {
    return T.base.price((Object.entries(cost) as [StockItem, number][]).map(([k, n]) => [n - (have?.[k] ?? 0), T.base.items[k]]));
  }

  private buy(id: RowId) {
    const f = this.base.factory, L = T.base.lab;
    if (id === 'slot') this.ask(L.ask(L.slot(f.slots + 1), this.price(slotCost(f.slots)!)), () => this.base.buySlot());
    else this.ask(L.ask(L.level(L.names[id], f.modules[id] + 1), this.price(moduleCost(f.modules[id])!)), () => this.base.buyModule(id));
  }

  protected drawRows() {
    const f = this.base.factory, s = f.stock, L = T.base.lab, I = T.base.items;
    const stock = (['schaltkreis', 'titanstahl', 'leuchterz', 'glutstein'] as const).map((k) => `${s[k]} ${I[k]}`).join(', ');
    this.head.setText(`${L.have(stock)}\n${L.fitted(f.fitted.length, f.slots, '')}. ${L.swap}`);
    IDS.forEach((id, i) => {
      const { name, info } = this.lines[i], { buy, fit } = this.buttons[i];
      const cost = id === 'slot' ? slotCost(f.slots) : moduleCost(f.modules[id]);
      const missing = cost ? this.price(cost, s) : '';
      const on = id !== 'slot' && f.fitted.includes(id), level = id === 'slot' ? 0 : f.modules[id];
      this.rowBack(i, on ? 0x2a4a4f : 0x2e1d42);
      info.setColor(missing ? '#ffb3a8' : '#8ff0b0');
      if (id === 'slot') {
        name.setText(L.slot(cost ? f.slots + 1 : f.slots));
        info.setText(cost ? `${L.slotWhat} · ${missing ? L.lack(missing) : this.price(cost)}` : L.max);
      } else {
        name.setText(level > 0 ? `${L.level(L.names[id], level)}: ${L.effect[id](level)}` : L.names[id]);
        info.setText(cost ? (missing ? L.short : L.next)(level + 1, L.effect[id](level + 1), missing || this.price(cost)) : L.max);
      }
      this.setButton(buy, level > 0 ? L.upgrade : L.build, !!cost && !missing);
      if (fit) this.setButton(fit.setBackgroundColor(on ? '#6b2a45' : '#2f6fb0'), on ? L.unfit : L.fit, level > 0);
    });
  }
}
