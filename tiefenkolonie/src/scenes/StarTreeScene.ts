import Phaser from 'phaser';
import { audio } from '../audio';
import { T } from '../texts/de';
import { POWER_COST, STAR_TREE, canBuyStar, canFound, classUnlockedBy, freeStars, isStarOpen, pendingStars, starCost, type StarColumn, type StarId } from '../logic/prestige';
import { COLORS, sheen, tappable, textStyle } from './style';
import { Backdrop } from './Backdrop';
import { host } from './host';

const CARD_W = 384, CARD_H = 100;
const COL_X = [228, 640, 1052];
const ROW_Y = [218, 334, 450];
const POWER_Y = 558, POWER_H = 76;

/** Sternenbaum mit dauerhaften Boni und der Neugründung der Kolonie. */
export class StarTreeScene extends Phaser.Scene {
  private view?: Phaser.GameObjects.Container;
  private hint!: Phaser.GameObjects.Text;
  private dialog?: Phaser.GameObjects.Container;
  /** Mitte aller anklickbaren Flächen (für den Rauchtest). */
  private spots = new Map<string, { x: number; y: number }>();

  constructor() { super('stars'); }

  create() {
    const { width: w, height: h } = this.scale;
    this.dialog = undefined;
    this.view = undefined;
    this.spots = new Map();
    new Backdrop(this, 2, 0.74);
    this.add.text(w / 2, 40, T.stars.title, textStyle(44, '#ffe14d')).setOrigin(0.5);
    this.add.text(w / 2, 118, T.stars.help, textStyle(16, '#9a8fb8')).setOrigin(0.5);
    (Object.keys(STAR_TREE) as StarColumn[]).forEach((c, i) => this.add.text(COL_X[i], 150, T.stars.columns[c], textStyle(20, '#3ce8d8')).setOrigin(0.5));
    this.hint = this.add.text(w / 2, 512, '', { ...textStyle(20, '#5fd068'), backgroundColor: '#1b1230', padding: { x: 12, y: 4 } }).setOrigin(0.5).setAlpha(0).setDepth(5);

    let left = false;
    const back = () => {
      if (this.dialog) { this.closeDialog(); return; }
      if (left) return;
      left = true;
      this.scene.start('base');
    };
    this.button('back', w / 2 + 180, 684, T.stars.back, '#3ce8d8', back);
    this.input.keyboard!.on('keydown-ESC', (e: KeyboardEvent) => { if (!e.repeat) back(); });
    this.render();
  }

  private button(name: string, x: number, y: number, label: string, bg: string, onClick: () => void, color = '#1b1230') {
    const t = tappable(this.add.text(x, y, label, { ...textStyle(20, color), backgroundColor: bg, padding: { x: 14, y: 8 }, strokeThickness: 0 })
      .setOrigin(0.5), 64);
    t.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) onClick(); });
    this.spots.set(name, { x, y });
    return t;
  }

  private flash(msg: string) {
    this.tweens.killTweensOf(this.hint);
    this.hint.setText(msg).setAlpha(1);
    this.tweens.add({ targets: this.hint, alpha: 0, delay: 1800, duration: 400 });
  }

  private card(name: string, x: number, y: number, cw: number, ch: number, title: string, desc: string, status: string, owned: boolean, can: boolean, onClick: () => void) {
    const g = this.add.graphics();
    g.fillStyle(owned ? COLORS.visor : can ? 0x5fd068 : 0x3a2a52).fillRoundedRect(x - cw / 2 - 4, y - ch / 2 - 4, cw + 8, ch + 8, 18);
    g.fillStyle(owned ? 0x4a2f66 : 0x2e1d42).fillRoundedRect(x - cw / 2, y - ch / 2, cw, ch, 14);
    sheen(g, x - cw / 2, y - ch / 2, cw, ch, 14);
    const lx = x - cw / 2 + 16, top = y - ch / 2;
    const t = this.add.text(lx, top + 20, title, textStyle(22, owned ? '#ffe14d' : '#ffffff')).setOrigin(0, 0.5);
    const d = this.add.text(lx, top + 47, desc, textStyle(15, '#d6c8ff')).setOrigin(0, 0.5);
    // breite Karte: Status rechts, sonst darunter
    const wide = cw > CARD_W;
    const s = this.add.text(wide ? x + cw / 2 - 16 : lx, wide ? y : top + 76, status, textStyle(wide ? 18 : 15, owned ? '#ffe14d' : can ? '#5fd068' : '#a89dc6')).setOrigin(wide ? 1 : 0, 0.5);
    const zone = this.add.zone(x, y, cw, ch).setInteractive({ useHandCursor: can });
    zone.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) onClick(); });
    this.spots.set(name, { x, y });
    this.view!.add([g, t, d, s, zone]);
  }

  private render() {
    this.view?.destroy();
    this.view = this.add.container(0, 0);
    const p = host().prestige, w = this.scale.width, free = freeStars(p);
    this.view.add(this.add.text(w / 2, 86, T.stars.free(free), textStyle(26, '#5fd068')).setOrigin(0.5));

    const lines = this.add.graphics();
    this.view.add(lines);
    Object.values(STAR_TREE).forEach((ids, c) => ids.forEach((id, r) => {
      if (r > 0) lines.lineStyle(4, isStarOpen(p, id) ? COLORS.visor : 0x3a2a52).lineBetween(COL_X[c], ROW_Y[r - 1] + CARD_H / 2, COL_X[c], ROW_Y[r] - CARD_H / 2);
      const owned = p.bought.includes(id), can = canBuyStar(p, id), cost = starCost(id);
      const status = owned ? T.stars.owned : !isStarOpen(p, id) ? T.stars.locked(cost) : can ? T.stars.buy(cost) : T.stars.tooExpensive(cost);
      this.card(id, COL_X[c], ROW_Y[r], CARD_W, CARD_H, T.stars.items[id].name, T.stars.items[id].desc, status, owned, can, () => this.tryBuy(id));
    }));
    const can = free >= POWER_COST;
    this.card('power', w / 2, POWER_Y, COL_X[2] - COL_X[0] + CARD_W, POWER_H, T.stars.power(p.power), T.stars.powerDesc(p.power), can ? T.stars.buy(POWER_COST) : T.stars.tooExpensive(POWER_COST), false, can, () => this.tryPower());

    const ready = canFound(p), stars = pendingStars(p);
    const why = ready ? T.stars.ready : p.queenBeaten ? T.stars.needCrystal : T.stars.needQueen;
    this.view.add(this.add.text(w / 2, 634, `${T.stars.earned(p.earned, stars)}\n${why}`, { ...textStyle(16, ready ? '#ffe14d' : '#d6c8ff'), align: 'center' }).setOrigin(0.5));
    this.view.add(this.button('found', w / 2 - 120, 684, T.stars.found(stars), ready ? '#ffe14d' : '#4a2f66', () => this.askFound(), ready ? '#1b1230' : '#9a8fb8'));
  }

  private tryBuy(id: StarId) {
    if (!host().buyStar(id)) return;
    audio.play('kaufen');
    this.render();
    this.flash(T.stars.bought(T.stars.items[id].name));
  }

  private tryPower() {
    if (!host().buyPower()) return;
    audio.play('kaufen');
    this.render();
    this.flash(T.stars.bought(T.stars.power(host().prestige.power)));
  }

  private closeDialog() {
    this.dialog?.destroy();
    this.dialog = undefined;
  }

  /** Name der Klasse, die die n-te Neugründung freischaltet. */
  private newClass(n: number) {
    const c = classUnlockedBy(n);
    return c && T.classes[c].name;
  }

  private askFound() {
    const p = host().prestige;
    if (this.dialog || !canFound(p)) return;
    const { width: w, height: h } = this.scale;
    const shade = this.add.rectangle(0, 0, w, h, COLORS.ink, 0.75).setOrigin(0).setInteractive();
    const g = this.add.graphics();
    g.fillStyle(COLORS.visor).fillRoundedRect(w / 2 - 345, h / 2 - 135, 690, 270, 22);
    g.fillStyle(0x2e1d42).fillRoundedRect(w / 2 - 340, h / 2 - 130, 680, 260, 18);
    const text = this.add.text(w / 2, h / 2 - 40, T.stars.ask(pendingStars(p), p.founded + 1, this.newClass(p.founded + 1)), { ...textStyle(22), align: 'center', lineSpacing: 6, wordWrap: { width: 630 } }).setOrigin(0.5);
    const yes = this.button('yes', w / 2 - 120, h / 2 + 85, T.stars.yes, '#5fd068', () => {
      this.closeDialog();
      const n = host().found();
      if (!n) return;
      audio.play('levelup');
      this.render();
      this.flash(T.stars.founded(n, host().prestige.founded, this.newClass(host().prestige.founded)));
    });
    const no = this.button('no', w / 2 + 130, h / 2 + 85, T.stars.no, '#d6c8ff', () => this.closeDialog());
    this.dialog = this.add.container(0, 0, [shade, g, text, yes, no]).setDepth(20);
  }

  /** Seitenkoordinaten einer Karte oder eines Knopfes (für den Rauchtest). */
  pos(name: string): { x: number; y: number } | null {
    const s = this.spots.get(name);
    if (!s) return null;
    const r = this.game.canvas.getBoundingClientRect();
    return { x: r.left + (s.x * r.width) / this.scale.width, y: r.top + (s.y * r.height) / this.scale.height };
  }
}
