import Phaser from 'phaser';
import { T } from '../texts/de';
import type { BaseScene } from './BaseScene';
import { COLORS, sheen, tappable, textStyle } from './style';

export const PANEL_W = 960;
const HEAD = 104;
export type Text = Phaser.GameObjects.Text;
export type Register = (name: string, t: Text) => void;
export type Ask = (text: string, onYes: () => void) => void;
export interface PanelRow { name: Text; info: Text }

/** Fenster über der Basis mit Titel, Schließen und Zeilen. Solange es offen ist, ist die Karte gesperrt. */
export abstract class ListPanel {
  protected readonly head: Text;
  protected readonly lines: PanelRow[];
  protected readonly x: number;
  private readonly top: number;
  private readonly back: Phaser.GameObjects.Graphics;
  private readonly box: Phaser.GameObjects.Container;

  /** name: Vorsilbe des Schließen-Knopfs für den Rauchtest. */
  constructor(protected readonly scene: Phaser.Scene, protected readonly base: BaseScene, private readonly register: Register, name: string, title: string, rows: number, private readonly rowH: number) {
    const { width: w, height: h } = scene.scale;
    const height = HEAD + rows * rowH + 14;
    const x = (this.x = (w - PANEL_W) / 2), top = (this.top = (h - height) / 2);
    const panel = scene.add.graphics();
    panel.fillStyle(COLORS.ink).fillRoundedRect(x - 5, top - 5, PANEL_W + 10, height + 10, 22);
    panel.fillStyle(0x4a2f66).fillRoundedRect(x, top, PANEL_W, height, 18);
    sheen(panel, x, top, PANEL_W, height, 18);
    this.back = scene.add.graphics();
    this.head = scene.add.text(x + 24, top + 50, '', { ...textStyle(16), lineSpacing: 2 });
    this.box = scene.add.container(0, 0, [
      scene.add.rectangle(0, 0, w, h, COLORS.ink, 0.6).setOrigin(0).setInteractive(), panel, this.back,
      scene.add.text(x + 24, top + 18, title, textStyle(26, '#ffe14d')), this.head,
    ]).setDepth(15).setVisible(false);
    tappable(this.button(`${name}Close`, x + PANEL_W - 24, top + 44, T.base.spend.close, () => this.show(false)).setBackgroundColor('#d6c8ff').setColor('#1b1230'), 56);
    this.lines = Array.from({ length: rows }, (_, i) => {
      const line = {
        name: scene.add.text(x + 40, this.rowY(i) - 13, '', textStyle(19)).setOrigin(0, 0.5),
        info: scene.add.text(x + 40, this.rowY(i) + 13, '', textStyle(15)).setOrigin(0, 0.5),
      };
      this.box.add([line.name, line.info]);
      return line;
    });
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

  /** Neu zeichnen, falls offen. */
  draw() {
    if (!this.visible) return;
    this.back.clear();
    this.drawRows();
  }

  protected abstract drawRows(): void;

  protected rowY(i: number): number {
    return this.top + HEAD + i * this.rowH + this.rowH / 2;
  }

  protected rowBack(i: number, color: number) {
    this.back.fillStyle(color).fillRoundedRect(this.x + 20, this.rowY(i) - this.rowH / 2 + 3, PANEL_W - 40, this.rowH - 6, 12);
  }

  protected button(name: string, right: number, y: number, label: string, onClick: () => void): Text {
    const t = this.scene.add.text(right, y, label, { ...textStyle(18), backgroundColor: '#2e8b57', padding: { x: 12, y: 9 }, strokeThickness: 0 }).setOrigin(1, 0.5);
    t.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) onClick(); });
    this.register(name, t);
    this.box.add(t);
    return t;
  }

  protected addIcon(key: string, x: number, y: number) {
    this.box.add(this.scene.add.image(x, y, key).setScale(1.6));
  }

  /** Text und Klickfläche eines Zeilen-Knopfs anpassen. */
  protected setButton(t: Text, label: string, shown: boolean) {
    tappable(t.setText(label).setVisible(shown), this.rowH - 6);
  }
}
