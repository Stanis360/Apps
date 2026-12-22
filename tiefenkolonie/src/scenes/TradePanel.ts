import type Phaser from 'phaser';
import { ORDER_SLOTS, fame, orderGain, type Order } from '../logic/orders';
import { T } from '../texts/de';
import type { BaseScene } from './BaseScene';
import { ListPanel, PANEL_W, type Ask, type Register, type Text } from './ListPanel';

/** Aufträge am Handelsposten: ansehen, liefern, ablehnen. */
export class TradePanel extends ListPanel {
  private buttons: { deliver: Text; decline: Text }[];

  constructor(scene: Phaser.Scene, base: BaseScene, register: Register, ask: Ask) {
    super(scene, base, register, 'trade', T.base.trade.title, ORDER_SLOTS, 76);
    this.buttons = Array.from({ length: ORDER_SLOTS }, (_, i) => ({
      deliver: this.button(`deliver-${i}`, this.x + PANEL_W - 36, this.rowY(i), '', () => this.base.deliver(i)),
      decline: this.button(`decline-${i}`, this.x + PANEL_W - 156, this.rowY(i), '', () =>
        ask(T.base.trade.ask(this.label(this.base.factory.orders[i])), () => this.base.factory.declineOrder(i))).setBackgroundColor('#6b2a45'),
    }));
  }

  private label(o: Order): string {
    return T.base.trade.order(o.n, T.base.items[o.want], orderGain(o, this.base.factory.delivered), T.base.items[o.pay]);
  }

  protected drawRows() {
    const f = this.base.factory, H = T.base.trade;
    this.head.setText(`${H.when}\n${H.fame(f.delivered, fame(f.delivered))}`);
    this.lines.forEach(({ name, info }, i) => {
      const o = f.orders[i], { deliver, decline } = this.buttons[i];
      const missing = o ? Math.max(0, o.n - f.stock[o.want]) : 0;
      this.rowBack(i, 0x2e1d42);
      name.setText(o ? this.label(o) : H.free).setColor(o ? '#ffffff' : '#b3a8d0').setY(this.rowY(i) - (o ? 13 : 0));
      info.setText(!o ? '' : missing ? H.short(f.stock[o.want], missing) : H.ready(f.stock[o.want])).setColor(missing ? '#ffb3a8' : '#8ff0b0');
      this.setButton(deliver, H.deliver, !!o && !missing);
      this.setButton(decline, H.decline, !!o);
    });
  }
}
