import type Phaser from 'phaser';
import { AUSGABE, PICKS } from '../logic/dispenser';
import { T } from '../texts/de';
import type { BaseScene } from './BaseScene';
import { ListPanel, PANEL_W, type Register, type Text } from './ListPanel';

const ROWS = [...PICKS, null];

/** Ware für eine Ausgabe wählen. */
export class PickPanel extends ListPanel {
  private buttons: Text[];
  private at = { x: 0, y: 0 };

  constructor(scene: Phaser.Scene, base: BaseScene, register: Register) {
    super(scene, base, register, 'pick', T.base.pick.title, ROWS.length, 62);
    this.buttons = ROWS.map((item, i) => this.button(`pick-${item ?? 'aus'}`, this.x + PANEL_W - 36, this.rowY(i), '', () => {
      this.base.factory.setPick(this.at.x, this.at.y, item);
      this.show(false);
    }));
    PICKS.forEach((item, i) => this.addIcon(`i-${item}`, this.x + 56, this.rowY(i)));
    this.lines.slice(0, PICKS.length).forEach(({ name, info }) => { name.setX(this.x + 88); info.setX(this.x + 88); });
  }

  open(x: number, y: number) {
    this.at = { x, y };
    this.show(true);
  }

  protected drawRows() {
    const f = this.base.factory, P = T.base.pick, now = f.at(this.at.x, this.at.y)?.pick ?? null;
    this.head.setText(`${P.what}.\n${P.keep(AUSGABE.keep)}`);
    ROWS.forEach((item, i) => {
      this.rowBack(i, item === now ? 0x2a4a4f : 0x2e1d42);
      this.lines[i].name.setText(item ? T.base.items[item] : P.off).setY(this.rowY(i) - (item ? 13 : 0));
      this.lines[i].info.setText(item ? P.stock(f.stock[item]) : '').setColor('#d6c8ff');
      this.setButton(this.buttons[i], item === now ? P.chosen : P.choose, item !== now);
    });
  }
}
