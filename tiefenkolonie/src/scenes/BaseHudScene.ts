import Phaser from 'phaser';
import { T } from '../texts/de';
import { BUILD, UNCAPPED, coreCost, isUnique, MAX_STORAGE_TIER, FORGES, storageCap, storageSteelCost, storageUpgradeCost, type GearKind, type Kind, type Stock, type StockItem } from '../logic/factory';
import { HUD_BOTTOM, HUD_TOP, PAGES, type BaseScene } from './BaseScene';
import { COLORS, sheen, tappable, textStyle } from './style';
import { isTouch } from '../logic/touch';
import { LabPanel } from './LabPanel';
import { TradePanel } from './TradePanel';
import { PickPanel } from './PickPanel';
import { host } from './host';
import { canFound, pendingStars } from '../logic/prestige';
import { ZONES, type ZoneId } from '../logic/baseMap';
import { DRILL_KINDS, isDrill, isDrillUnlocked, type DrillKind } from '../logic/drills';
import { GLUTOFEN, isGlutofenUnlocked } from '../logic/glutofen';
import { bootsCost, isMontagewerkUnlocked } from '../logic/montagewerk';
import { isRoboterwerkUnlocked, robotCost } from '../logic/roboterwerk';

const STOCK_SHOWN: StockItem[] = ['eisenbarren', 'kupferbarren', 'stahl', 'kristallerz', 'leuchterz', 'glutstein', 'magneterz', 'bauteil', 'bernstein'];
/** Erst sichtbar, sobald es sie gibt (Gebiet West frei oder schon welche im Lager). */
const LATER: StockItem[] = ['stahl', 'glutstein', 'magneterz', 'bauteil', 'bernstein'];
/** Gebäude, die ein Boss freischaltet und die es nur einmal gibt: Knöpfe rechts oben statt in der Bauleiste. */
export type BossKind = DrillKind | 'glutofen' | 'montagewerk' | 'roboterwerk';
const BOSS_KINDS: BossKind[] = ['glutofen', 'montagewerk', 'roboterwerk', ...DRILL_KINDS];
const isUnlocked = (kind: BossKind) => {
  const p = host().progress;
  return kind === 'glutofen' ? isGlutofenUnlocked(p) : kind === 'montagewerk' ? isMontagewerkUnlocked(p) : kind === 'roboterwerk' ? isRoboterwerkUnlocked(p) : isDrillUnlocked(p, kind);
};
const DRILL_W = 380, DRILL_H = 56;
/** Werkzeug-Knöpfe am Handy, links über der Bauleiste. */
const TOOL_W = 150, TOOL_H = 68;
/** Auswahl „Kristallerz verteilen“. */
const SPEND_W = 860, SPEND_ROW = 66, SPEND_HEAD = 104;
const SPEND_ZONES = ZONES.filter((z) => z.cost.item === 'kristallerz');
const CARD_W = 118, CARD_H = 84, CARD_GAP = 6;

/** Eine Möglichkeit, Kristallerz auszugeben. */
interface SpendRow {
  id: string;
  /** Gibt es gerade nichts zu kaufen, fällt die Zeile weg. */
  shown: () => boolean;
  name: () => string;
  /** Was fehlt; leer, wenn es geht. */
  problem: () => string;
  cost: () => string;
  ask: () => void;
}

/** Leisten über der Basis: Lagerbestand, Knöpfe, Bauleiste, Hinweise, Info und Abfrage. */
export class BaseHudScene extends Phaser.Scene {
  private base!: BaseScene;
  private gearText!: Phaser.GameObjects.Text;
  /** Oben ist kein Platz mehr: die Ausrüstung steht unter der Leiste neben dem Strom. */
  private gearBelow = false;
  private stockTexts = new Map<StockItem, Phaser.GameObjects.Text>();
  private stockIcons = new Map<StockItem, Phaser.GameObjects.Image>();
  private cards: { kind: Kind; g: Phaser.GameObjects.Graphics; c: Phaser.GameObjects.Container }[] = [];
  private drills: { kind: BossKind; g: Phaser.GameObjects.Graphics; c: Phaser.GameObjects.Container }[] = [];
  private tools: { name: 'done' | 'remove' | 'rotate'; g: Phaser.GameObjects.Graphics; t: Phaser.GameObjects.Text; c: Phaser.GameObjects.Container }[] = [];
  private buttons = new Map<string, Phaser.GameObjects.Text>();
  private pageButton!: Phaser.GameObjects.Text;
  private lab!: LabPanel;
  private trade!: TradePanel;
  private pick!: PickPanel;
  private powerText!: Phaser.GameObjects.Text;
  private hintText!: Phaser.GameObjects.Text;
  private hintTween?: Phaser.Tweens.Tween;
  private hoverText!: Phaser.GameObjects.Text;
  private confirm!: Phaser.GameObjects.Container;
  private confirmAsk!: Phaser.GameObjects.Text;
  private confirmYes!: Phaser.GameObjects.Text;
  private onYes: () => void = () => {};
  private spendButton!: Phaser.GameObjects.Text;
  private spend!: Phaser.GameObjects.Container;
  private spendBack!: Phaser.GameObjects.Graphics;
  private spendTitle!: Phaser.GameObjects.Text;
  private spendHave!: Phaser.GameObjects.Text;
  private spendClose!: Phaser.GameObjects.Text;
  private spendRows: { row: SpendRow; name: Phaser.GameObjects.Text; info: Phaser.GameObjects.Text; use: Phaser.GameObjects.Text }[] = [];

  constructor() { super('basehud'); }

  create() {
    const { width: w, height: h } = this.scale;
    this.base = this.scene.get('base') as BaseScene;
    this.stockTexts = new Map();
    this.stockIcons = new Map();
    this.cards = [];
    this.drills = [];
    this.tools = [];
    this.base.inputLocked = false;
    this.buttons = new Map();

    // Leiste oben: Bestand und Knöpfe
    this.add.rectangle(0, 0, w, HUD_TOP, COLORS.ink, 0.88).setOrigin(0);
    for (const item of STOCK_SHOWN) {
      this.stockIcons.set(item, this.add.image(0, HUD_TOP / 2, `i-${item}`).setScale(1.5));
      this.stockTexts.set(item, this.add.text(0, HUD_TOP / 2, '', textStyle(18)).setOrigin(0, 0.5));
    }
    this.gearText = this.add.text(0, HUD_TOP / 2, '', textStyle(18, '#ffe14d')).setOrigin(0, 0.5);
    const button = (name: string, label: string, x: number, bg: string, color: string, onClick: () => void) => {
      const t = this.add.text(x, HUD_TOP / 2, label, { ...textStyle(19, color), backgroundColor: bg, padding: { x: 12, y: 6 }, strokeThickness: 0 })
        .setOrigin(1, 0.5);
      tappable(t, HUD_TOP);
      t.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) onClick(); });
      this.buttons.set(name, t);
      return t;
    };
    const back = button('back', T.base.back, w - 14, '#ffe14d', '#1b1230', () => {
      this.scene.stop('base');
      this.scene.start('menu');
    });
    const reset = button('reset', T.base.reset, back.x - back.width - 12, '#6b2a45', '#ffd6e0', () =>
      this.ask(T.base.resetAsk, T.base.yes, '#c0392b', () => this.base.resetGame()));
    const ready = canFound(host().prestige);
    button('stars', T.stars.button(pendingStars(host().prestige)), reset.x - reset.width - 12, ready ? '#ffe14d' : '#4a2f66', ready ? '#1b1230' : '#ffe14d', () => this.base.goStars());

    // Bauleiste unten
    this.add.rectangle(0, h - HUD_BOTTOM, w, HUD_BOTTOM, COLORS.ink, 0.88).setOrigin(0);
    this.add.text(w / 2, h - HUD_BOTTOM + (isTouch() ? 3 : 8), T.base.controls, textStyle(isTouch() ? 17 : 14, '#9a8fb8')).setOrigin(0.5, 0);
    PAGES.forEach((kinds) => kinds.forEach((kind, i) => {
      const total = kinds.length * CARD_W + (kinds.length - 1) * CARD_GAP;
      const x = w / 2 - total / 2 + CARD_W / 2 + i * (CARD_W + CARD_GAP);
      const c = this.add.container(x, h - CARD_H / 2 - 10);
      const g = this.add.graphics();
      const icon = this.add.image(-10, -12, `b-${kind}`).setScale(BUILD[kind].size === 2 ? 0.66 : 1.2);
      const key = this.add.text(-CARD_W / 2 + 7, -CARD_H / 2 + 4, `${(i + 1) % 10}`, textStyle(16, '#ffe14d')).setVisible(!isTouch());
      const name = this.add.text(0, 27, T.base.names[kind], textStyle(12)).setOrigin(0.5);
      c.add([g, icon, key, name]);
      // Kosten rechts neben dem Bild: Symbol und Zahl je Sorte
      const cost = Object.entries(BUILD[kind].cost) as [StockItem, number][];
      cost.forEach(([item, n], k) => {
        const y = -12 + (k - (cost.length - 1) / 2) * 20;
        c.add([this.add.image(24, y, `i-${item}`).setScale(0.9), this.add.text(34, y, `${n}`, textStyle(13, '#d6c8ff')).setOrigin(0, 0.5)]);
      });
      c.setSize(CARD_W, CARD_H).setInteractive({ useHandCursor: true });
      c.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) this.base.toggleSelect(kind); });
      this.cards.push({ kind, g, c });
    }));
    this.pageButton = this.add.text(w - 14, h - HUD_BOTTOM - 12, '', { ...textStyle(isTouch() ? 22 : 18), backgroundColor: '#4a2f66', padding: { x: 14, y: isTouch() ? 18 : 8 }, strokeThickness: 0 }).setOrigin(1);
    this.pageButton.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0 && !this.base.inputLocked) this.base.flipPage(); });
    this.buttons.set('page', this.pageButton);

    // Glutofen, Montagewerk und Bohrer: Knöpfe rechts oben, nur solange einer frei und noch nicht gebaut ist
    for (const kind of BOSS_KINDS) {
      const c = this.add.container(w - 14 - DRILL_W / 2, 0).setVisible(false);
      const g = this.add.graphics();
      const cost = Object.entries(BUILD[kind].cost).map(([k, n]) => `${n} ${T.base.items[k as StockItem]}`).join(', ');
      c.add([
        g, this.add.image(-DRILL_W / 2 + 30, 0, `b-${kind}`).setScale(0.6),
        this.add.text(-DRILL_W / 2 + 60, -12, T.base.drill.build(T.base.names[kind]), textStyle(16)).setOrigin(0, 0.5),
        this.add.text(-DRILL_W / 2 + 60, 11, isDrill(kind) ? `${cost} · ${T.base.drill.onlyEast}` : cost, textStyle(12, '#d6c8ff')).setOrigin(0, 0.5),
      ]);
      c.setSize(DRILL_W, DRILL_H).setInteractive({ useHandCursor: true });
      c.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0 && !this.base.inputLocked) isDrill(kind) ? this.base.pickDrill(kind) : this.base.toggleSelect(kind); });
      this.drills.push({ kind, g, c });
    }

    if (isTouch()) this.buildTools(h);

    this.powerText = this.add.text(14, HUD_TOP + 10, '', { ...textStyle(18, '#ffe14d'), backgroundColor: '#1b1230e6', padding: { x: 10, y: 6 }, strokeThickness: 0 }).setVisible(false);
    this.hintText = this.add.text(w / 2, h - HUD_BOTTOM - 22, '', { ...textStyle(24), align: 'center', wordWrap: { width: w - 320 } }).setOrigin(0.5, 1).setAlpha(0);
    this.hoverText = this.add.text(0, 0, '', { ...textStyle(isTouch() ? 20 : 16), backgroundColor: '#1b1230e6', padding: { x: 10, y: 8 }, lineSpacing: 4, strokeThickness: 0, wordWrap: { width: 480 } })
      .setVisible(false).setDepth(10);
    this.spendButton = this.add.text(14, 0, '', { ...textStyle(18), backgroundColor: '#4a2f66', padding: { x: 12, y: 8 }, strokeThickness: 0 });
    this.spendButton.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0 && !this.base.inputLocked) this.showSpend(true); });
    this.buttons.set('spend', this.spendButton);
    this.buildSpend(w, h);
    this.lab = new LabPanel(this, this.base, (name, t) => this.buttons.set(name, t), (text, onYes) => this.ask(text, T.base.lab.yes, '#2e8b57', onYes));
    this.trade = new TradePanel(this, this.base, (name, t) => this.buttons.set(name, t), (text, onYes) => this.ask(text, T.base.trade.yes, '#c0392b', onYes));
    this.pick = new PickPanel(this, this.base, (name, t) => this.buttons.set(name, t));
    this.buildConfirm(w, h);

    const onStock = (s: Stock) => this.drawStock(s);
    const onSelect = () => {
      this.drawCards();
      if (!isTouch()) return;
      const k = this.base.selected;
      if (k) this.hint((k === 'band' ? T.base.tools.line : T.base.tools.place)(T.base.names[k]));
      else if (this.base.removing) this.hint(T.base.tools.removing);
    };
    const onHint = (text: string) => this.hint(text);
    const onHover = (text: string | null, x: number, y: number) => this.hover(text, x, y);
    const onAskZone = (id: ZoneId) => {
      const z = ZONES.find((q) => q.id === id)!;
      this.ask(T.base.zone.ask(T.base.zone.names[id], z.cost.n, T.base.items[z.cost.item]), T.base.zone.yes, '#2e8b57', () => this.base.buyZone(id));
    };
    const ev = this.base.events;
    ev.on('stock', onStock);
    ev.on('select', onSelect);
    ev.on('hint', onHint);
    ev.on('hover', onHover);
    ev.on('askZone', onAskZone);
    const onAskStorage = () => {
      const f = this.base.factory;
      this.ask(T.base.store.ask(f.storageTier + 1, storageUpgradeCost(f.storageTier)!, storageSteelCost(f.storageTier)), T.base.store.yes, '#2e8b57', () => this.base.upgradeStorage());
    };
    ev.on('askStorage', onAskStorage);
    const onAskCore = (x: number, y: number) => {
      const b = this.base.factory.at(x, y);
      if (!b) return;
      const c = T.base.core, lvl = c.roman[b.core + 1], effect = c.effect[b.core + 1];
      this.ask(c.ask(lvl, c.into[b.kind], coreCost(b.core)!.n, T.base.items[coreCost(b.core)!.item], effect), c.yes, '#2e8b57', () => this.base.addCore(x, y));
    };
    ev.on('askCore', onAskCore);
    const onAskFuel = (x: number, y: number) => {
      const f = this.base.factory, b = f.at(x, y);
      if (b) this.ask(T.base.oven.ask(GLUTOFEN.load, f.stock.glutstein, b.fuel, GLUTOFEN.max), T.base.oven.yes, '#2e8b57', () => this.base.addFuel(x, y));
    };
    ev.on('askFuel', onAskFuel);
    const onAskBoots = () => {
      const n = this.base.factory.boots;
      this.ask(T.base.boots.ask(n + 1, bootsCost(n)!), T.base.boots.yes, '#2e8b57', () => this.base.buyBoots());
    };
    ev.on('askBoots', onAskBoots);
    const onAskRobot = () => {
      const n = this.base.factory.robot, c = robotCost(n)!;
      this.ask(T.base.robot.ask(n + 1, c.bauteil, c.bernstein, T.base.robot.skill[n + 1]), T.base.robot.yes, '#2e8b57', () => this.base.buyRobot());
    };
    ev.on('askRobot', onAskRobot);
    const onAskTier = (g: GearKind) => {
      this.ask(T.base.buyTier.ask(T.base.gear[g], this.base.factory.tiers[g] + 1, this.base.forgePrice(g)!.cost), T.base.buyTier.yes, '#2e8b57', () => this.base.buyTier(g));
    };
    ev.on('askTier', onAskTier);
    const onOpenLab = () => this.lab.show(true);
    ev.on('openLab', onOpenLab);
    const onOpenTrade = () => this.trade.show(true);
    ev.on('openTrade', onOpenTrade);
    const onOpenPick = (x: number, y: number) => this.pick.open(x, y);
    ev.on('openPick', onOpenPick);
    this.events.once('shutdown', () => {
      ev.off('stock', onStock);
      ev.off('select', onSelect);
      ev.off('hint', onHint);
      ev.off('hover', onHover);
      ev.off('askZone', onAskZone);
      ev.off('askStorage', onAskStorage);
      ev.off('askCore', onAskCore);
      ev.off('askFuel', onAskFuel);
      ev.off('askBoots', onAskBoots);
      ev.off('askRobot', onAskRobot);
      ev.off('askTier', onAskTier);
      ev.off('openLab', onOpenLab);
      ev.off('openTrade', onOpenTrade);
      ev.off('openPick', onOpenPick);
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
    const f = this.base.factory;
    const tiers = f.tiers;
    const left = this.buttons.get('stars');
    const limit = left ? left.x - left.width - 12 : this.scale.width;
    // erst lang, dann Ausrüstung kurz, dann Bestand ohne Namen (die Symbole bleiben), Ausrüstung unter die Leiste, zuletzt ohne Grenze: nichts darf in die Knöpfe laufen
    const gearLong = `${T.base.tier(T.base.gear.waffe, tiers.waffe)} · ${T.base.tier(T.base.gear.ruestung, tiers.ruestung)}`;
    const gearShort = `${T.base.gear.waffe} ${tiers.waffe} · ${T.base.gear.ruestung} ${tiers.ruestung}`;
    const steps: { names?: boolean; gear: string; below?: boolean; short?: boolean }[] = [{ names: true, gear: gearLong }, { names: true, gear: gearShort }, { gear: gearShort }, { gear: gearLong, below: true }, { gear: gearLong, below: true, short: true }];
    for (const { names, gear, below, short } of steps) {
      let x = 24;
      for (const item of STOCK_SHOWN) {
        const t = this.stockTexts.get(item)!;
        // Seltenes erst zeigen, wenn es welches gibt: der Platz oben ist knapp
        const shown = !LATER.includes(item) || s[item] > 0 || (item === 'stahl' && f.isUnlocked('west'));
        t.setVisible(shown);
        this.stockIcons.get(item)!.setVisible(shown);
        if (!shown) continue;
        const capped = !UNCAPPED.includes(item);
        const num = capped && !short ? `${s[item]} / ${f.capacity()}` : `${s[item]}`;
        this.stockIcons.get(item)!.setX(x);
        t.setText(names ? `${num} ${T.base.items[item]}` : num).setX(x + 18).setColor(capped && f.isFull(item) ? '#ff6b6b' : '#ffffff');
        x += 18 + t.width + 20;
      }
      this.gearText.setText(gear);
      if (below) {
        this.gearBelow = true;
        if (x - 20 <= limit) break;
      } else {
        this.gearBelow = false;
        this.gearText.setX(x);
        if (x + this.gearText.width <= limit) break;
      }
    }
    // Strom: verfügbar / gebraucht, rot bei Mangel
    this.powerText.setVisible(f.hasPowerPlant()).setText(T.base.power.hud(f.powerCap, f.powerNeed)).setColor(f.powerCap < f.powerNeed ? '#ff6b6b' : '#ffe14d');
    this.gearText.setY(this.gearBelow ? HUD_TOP + 10 : HUD_TOP / 2).setOrigin(0, this.gearBelow ? 0 : 0.5).setBackgroundColor(this.gearBelow ? '#1b1230e6' : '').setPadding(this.gearBelow ? { x: 10, y: 6 } : { x: 0, y: 0 });
    if (this.gearBelow) this.gearText.setX(this.powerText.visible ? this.powerText.x + this.powerText.width + 10 : 14);
    this.drawSpend();
    this.lab.draw();
    this.trade.draw();
    this.pick.draw();
    if (left) tappable(left.setText(T.stars.button(pendingStars(host().prestige))), HUD_TOP);
    this.drawCards();
  }

  private drawCards() {
    const stock = this.base.factory.stock;
    const page = this.base.page;
    for (const { kind, g, c } of this.cards) {
      const shown = PAGES[page].includes(kind);
      c.setVisible(shown);
      if (!shown) continue;
      const on = this.base.selected === kind;
      const affordable = Object.entries(BUILD[kind].cost).every(([k, n]) => stock[k as StockItem] >= (n ?? 0));
      g.clear();
      g.fillStyle(on ? COLORS.visor : COLORS.ink).fillRoundedRect(-CARD_W / 2 - 3, -CARD_H / 2 - 3, CARD_W + 6, CARD_H + 6, 16);
      g.fillStyle(on ? 0x4a2f66 : 0x2e1d42).fillRoundedRect(-CARD_W / 2, -CARD_H / 2, CARD_W, CARD_H, 14);
      sheen(g, -CARD_W / 2, -CARD_H / 2, CARD_W, CARD_H, 14);
      c.setAlpha(affordable && !(isUnique(kind) && this.base.factory.has(kind)) ? 1 : 0.45);
    }
    this.drawDrills();
    this.drawTools();
    tappable(this.pageButton.setText(T.base.page[page] + (isTouch() ? '' : T.base.pageKey)));
    for (const b of [this.spendButton, this.pageButton]) this.base.hudAreas.push(b.getBounds());
  }

  /** Abreißen, Drehen und Fertig für den Finger (sonst Rechtsklick, R und Esc). */
  private buildTools(h: number) {
    const add = (name: 'done' | 'remove' | 'rotate', slot: number, onClick: () => void) => {
      const c = this.add.container(14 + TOOL_W / 2, h - HUD_BOTTOM - 14 - TOOL_H / 2 - slot * (TOOL_H + 10));
      const g = this.add.graphics();
      const t = this.add.text(0, 0, T.base.tools[name], textStyle(22)).setOrigin(0.5);
      c.add([g, t]).setSize(TOOL_W, TOOL_H).setInteractive({ useHandCursor: true });
      c.on('pointerdown', () => { if (!this.base.inputLocked) onClick(); });
      this.tools.push({ name, g, t, c });
    };
    add('done', 0, () => this.base.setSelected(null));
    add('remove', 0, () => this.base.setRemoving(true));
    add('rotate', 1, () => { this.base.rotate(); this.drawCards(); });
  }

  /** Nichts gewählt: Abreißen. Etwas gewählt: Fertig, beim Band dazu Drehen. */
  private drawTools() {
    const { selected, removing, rotation } = this.base;
    for (const { name, g, t, c } of this.tools) {
      const busy = selected !== null || removing;
      const shown = name === 'remove' ? !busy : name === 'done' ? busy : selected === 'band';
      c.setVisible(shown);
      if (!shown) continue;
      if (name === 'rotate') t.setText(`${T.base.tools.rotate} ${'▶▼◀▲'[rotation]}`);
      g.clear();
      g.fillStyle(COLORS.ink).fillRoundedRect(-TOOL_W / 2 - 3, -TOOL_H / 2 - 3, TOOL_W + 6, TOOL_H + 6, 18);
      g.fillStyle(name === 'done' ? 0x2e8b57 : name === 'remove' ? 0x6b2a45 : 0x4a2f66).fillRoundedRect(-TOOL_W / 2, -TOOL_H / 2, TOOL_W, TOOL_H, 16);
      sheen(g, -TOOL_W / 2, -TOOL_H / 2, TOOL_W, TOOL_H, 16);
      this.base.hudAreas.push(new Phaser.Geom.Rectangle(c.x - TOOL_W / 2, c.y - TOOL_H / 2, TOOL_W, TOOL_H));
    }
  }

  /** Mitte eines sichtbaren Werkzeug-Knopfs in Seitenkoordinaten, sonst null (für den Rauchtest). */
  toolPos(name: string) {
    const c = this.tools.find((q) => q.name === name)?.c;
    if (!c?.visible) return null;
    const r = this.game.canvas.getBoundingClientRect();
    return { x: r.left + (c.x * r.width) / this.scale.width, y: r.top + (c.y * r.height) / this.scale.height };
  }

  private drawDrills() {
    const f = this.base.factory;
    const areas: Phaser.Geom.Rectangle[] = [];
    for (const { kind, g, c } of this.drills) {
      const shown = isUnlocked(kind) && !f.has(kind);
      c.setVisible(shown);
      if (!shown) continue;
      const y = HUD_TOP + 12 + DRILL_H / 2 + areas.length * (DRILL_H + 10), on = this.base.selected === kind;
      const affordable = Object.entries(BUILD[kind].cost).every(([k, n]) => f.stock[k as StockItem] >= (n ?? 0));
      c.setY(y).setAlpha(affordable ? 1 : 0.6);
      g.clear();
      g.fillStyle(on ? COLORS.visor : COLORS.ink).fillRoundedRect(-DRILL_W / 2 - 3, -DRILL_H / 2 - 3, DRILL_W + 6, DRILL_H + 6, 16);
      g.fillStyle(on ? 0x4a2f66 : 0x2e1d42).fillRoundedRect(-DRILL_W / 2, -DRILL_H / 2, DRILL_W, DRILL_H, 14);
      sheen(g, -DRILL_W / 2, -DRILL_H / 2, DRILL_W, DRILL_H, 14);
      areas.push(new Phaser.Geom.Rectangle(c.x - DRILL_W / 2, y - DRILL_H / 2, DRILL_W, DRILL_H));
    }
    this.base.hudAreas = areas;
  }

  /** Mitte eines sichtbaren Knopfs für Glutofen, Montagewerk oder Bohrer in Seitenkoordinaten, sonst null (für den Rauchtest). */
  drillPos(kind: BossKind) {
    const c = this.drills.find((d) => d.kind === kind)!.c;
    if (!c.visible) return null;
    const r = this.game.canvas.getBoundingClientRect();
    return { x: r.left + (c.x * r.width) / this.scale.width, y: r.top + (c.y * r.height) / this.scale.height };
  }

  private hint(text: string) {
    this.hintTween?.stop();
    this.hintText.setText(text).setAlpha(1);
    this.hintTween = this.tweens.add({ targets: this.hintText, alpha: 0, delay: 1400, duration: 500 });
  }

  /** Text und Farbe eines Bestands in der Leiste oben (für den Rauchtest). */
  stockLabel(item: StockItem) {
    const t = this.stockTexts.get(item);
    return t ? { text: t.text, color: t.style.color } : null;
  }

  /** Text und Farbe der Strom-Anzeige, falls sichtbar (für den Rauchtest). */
  powerLabel() {
    return this.powerText.visible ? { text: this.powerText.text, color: this.powerText.style.color } : null;
  }

  /** Text der Info beim Darüberfahren, falls sichtbar (für den Rauchtest). */
  hoverShown(): string | null {
    return this.hoverText.visible ? this.hoverText.text : null;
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

  /** Alles, wofür man Kristallerz ausgeben kann. */
  private spendList(): SpendRow[] {
    const base = this.base, S = T.base.spend, ev = base.events, fac = () => base.factory;
    const gear = (['waffe', 'ruestung'] as GearKind[]).map((g): SpendRow => ({
      id: g,
      shown: () => base.forgePrice(g) !== null,
      name: () => `${S.next(T.base.gear[g], fac().tiers[g] + 1)} · ${T.base.gearStep[g]}`,
      problem: () => (fac().has(FORGES[g].kind) ? (base.forgePrice(g)!.missing && S.short(base.forgePrice(g)!.missing)) : S.needForge(T.base.names[FORGES[g].kind])),
      cost: () => base.forgePrice(g)!.cost,
      ask: () => ev.emit('askTier', g),
    }));
    const store: SpendRow = {
      id: 'lager',
      shown: () => fac().storageTier < MAX_STORAGE_TIER,
      name: () => `${S.next(T.base.names.lager, fac().storageTier + 1)} · ${S.storage(storageCap(fac().storageTier + 1))}`,
      problem: () => {
        const f = fac(), p = T.base.price([[storageUpgradeCost(f.storageTier)! - f.stock.kristallerz, T.base.items.kristallerz], [storageSteelCost(f.storageTier) - f.stock.stahl, T.base.items.stahl]]);
        return p && S.short(p);
      },
      cost: () => T.base.price([[storageUpgradeCost(fac().storageTier)!, T.base.items.kristallerz], [storageSteelCost(fac().storageTier), T.base.items.stahl]]),
      ask: () => ev.emit('askStorage'),
    };
    const zones = SPEND_ZONES.map((z): SpendRow => ({
      id: z.id,
      shown: () => !fac().isUnlocked(z.id),
      name: () => `${S.zone(T.base.zone.names[z.id])} · ${T.base.zone.label[z.content ?? 'leer'].replace('+ ', '')}`,
      problem: () => { const n = z.cost.n - fac().stock.kristallerz; return n > 0 ? S.short(T.base.price([[n, T.base.items.kristallerz]])) : ''; },
      cost: () => T.base.price([[z.cost.n, T.base.items.kristallerz]]),
      ask: () => ev.emit('askZone', z.id),
    }));
    return [...gear, store, ...zones];
  }

  private buildSpend(w: number, h: number) {
    const shade = this.add.rectangle(0, 0, w, h, COLORS.ink, 0.6).setOrigin(0).setInteractive();
    this.spendBack = this.add.graphics();
    this.spendTitle = this.add.text(w / 2 - SPEND_W / 2 + 24, 0, T.base.spend.title, textStyle(26, '#ffe14d'));
    this.spendHave = this.add.text(w / 2 - SPEND_W / 2 + 24, 0, '', textStyle(18));
    this.spendClose = this.add.text(w / 2 + SPEND_W / 2 - 24, 0, T.base.spend.close, { ...textStyle(20, '#1b1230'), backgroundColor: '#d6c8ff', padding: { x: 14, y: 9 }, strokeThickness: 0 }).setOrigin(1, 0);
    tappable(this.spendClose, 56);
    this.spendClose.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) this.showSpend(false); });
    this.buttons.set('spendClose', this.spendClose);
    this.spend = this.add.container(0, 0, [shade, this.spendBack, this.spendTitle, this.spendHave, this.spendClose]).setDepth(15).setVisible(false);
    this.spendRows = this.spendList().map((row) => {
      const name = this.add.text(w / 2 - SPEND_W / 2 + 40, 0, '', textStyle(19)).setOrigin(0, 0.5);
      const info = this.add.text(w / 2 - SPEND_W / 2 + 40, 0, '', textStyle(16)).setOrigin(0, 0.5);
      const use = this.add.text(w / 2 + SPEND_W / 2 - 40, 0, T.base.spend.use, { ...textStyle(19), backgroundColor: '#2e8b57', padding: { x: 14, y: 9 }, strokeThickness: 0 }).setOrigin(1, 0.5);
      tappable(use, SPEND_ROW - 6);
      use.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) row.ask(); });
      this.buttons.set(`spend-${row.id}`, use);
      this.spend.add([name, info, use]);
      return { row, name, info, use };
    });
    const esc = () => { if (this.confirm.visible) this.showConfirm(false); else if (this.lab.visible) this.lab.show(false); else if (this.trade.visible) this.trade.show(false); else if (this.pick.visible) this.pick.show(false); else if (this.spend.visible) this.showSpend(false); };
    this.input.keyboard?.on('keydown-ESC', esc);
  }

  private showSpend(on: boolean) {
    this.spend.setVisible(on);
    this.base.inputLocked = on;
    if (on) this.base.setSelected(null);
    this.drawSpend();
  }

  /** Knopf links oben (gelb, sobald etwas bezahlbar ist) und die offene Auswahl. */
  private drawSpend() {
    const S = T.base.spend, n = this.base.factory.stock.kristallerz;
    const rows = this.spendRows.filter(({ row }) => row.shown());
    const ready = rows.some(({ row }) => !row.problem());
    this.spendButton.setVisible(rows.length > 0).setText(S.button(n)).setColor(ready ? '#1b1230' : '#ffffff').setBackgroundColor(ready ? '#ffe14d' : '#4a2f66');
    // eine Zeile tiefer, wenn dort schon Strom oder Ausrüstung steht
    this.spendButton.setY(HUD_TOP + (this.powerText.visible || this.gearBelow ? 54 : 10));
    tappable(this.spendButton, 56);
    if (!this.spend.visible) return;
    const { width: w, height: h } = this.scale;
    const x = w / 2 - SPEND_W / 2, height = SPEND_HEAD + rows.length * SPEND_ROW + 14, top = (h - height) / 2;
    this.spendBack.clear();
    this.spendBack.fillStyle(COLORS.ink).fillRoundedRect(x - 5, top - 5, SPEND_W + 10, height + 10, 22);
    this.spendBack.fillStyle(0x4a2f66).fillRoundedRect(x, top, SPEND_W, height, 18);
    sheen(this.spendBack, x, top, SPEND_W, height, 18);
    this.spendTitle.setY(top + 18);
    this.spendHave.setText(S.have(n)).setY(top + 58);
    this.spendClose.setY(top + 22);
    for (const { name, info, use } of this.spendRows) for (const t of [name, info, use]) t.setVisible(false);
    rows.forEach(({ row, name, info, use }, i) => {
      const y = top + SPEND_HEAD + i * SPEND_ROW + SPEND_ROW / 2, problem = row.problem();
      this.spendBack.fillStyle(0x2e1d42).fillRoundedRect(x + 20, y - SPEND_ROW / 2 + 3, SPEND_W - 40, SPEND_ROW - 6, 12);
      name.setVisible(true).setText(row.name()).setY(y - 13);
      info.setVisible(true).setText(problem || S.costs(row.cost())).setColor(problem ? '#ffb3a8' : '#8ff0b0').setY(y + 13);
      use.setVisible(!problem).setY(y);
    });
  }

  private buildConfirm(w: number, h: number) {
    const shade = this.add.rectangle(0, 0, w, h, COLORS.ink, 0.6).setOrigin(0).setInteractive();
    const panel = this.add.graphics();
    panel.fillStyle(COLORS.ink).fillRoundedRect(w / 2 - 325, h / 2 - 95, 650, 190, 22);
    panel.fillStyle(0x4a2f66).fillRoundedRect(w / 2 - 320, h / 2 - 90, 640, 180, 18);
    sheen(panel, w / 2 - 320, h / 2 - 90, 640, 180, 18);
    const ask = this.add.text(w / 2, h / 2 - 40, '', { ...textStyle(24), align: 'center', wordWrap: { width: 610 } }).setOrigin(0.5);
    const yes = this.add.text(w / 2 - 20, h / 2 + 40, T.base.yes, { ...textStyle(22, '#ffffff'), backgroundColor: '#c0392b', padding: { x: 16, y: 8 }, strokeThickness: 0 })
      .setOrigin(1, 0.5).setInteractive({ useHandCursor: true });
    const no = this.add.text(w / 2 + 20, h / 2 + 40, T.base.no, { ...textStyle(22, '#1b1230'), backgroundColor: '#d6c8ff', padding: { x: 16, y: 8 }, strokeThickness: 0 })
      .setOrigin(0, 0.5).setInteractive({ useHandCursor: true });
    yes.on('pointerdown', (p: Phaser.Input.Pointer) => {
      if (p.button !== 0) return;
      this.showConfirm(false);
      this.onYes();
    });
    no.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) this.showConfirm(false); });
    this.buttons.set('yes', yes);
    this.buttons.set('no', no);
    this.confirm = this.add.container(0, 0, [shade, panel, ask, yes, no]).setDepth(20).setVisible(false);
    this.confirmAsk = ask;
    this.confirmYes = yes;
  }

  /** Abfrage mit Ja und Abbrechen. */
  private ask(text: string, yes: string, bg: string, onYes: () => void) {
    this.confirmAsk.setText(text);
    tappable(this.confirmYes.setText(yes).setBackgroundColor(bg));
    tappable(this.buttons.get('no')!);
    this.onYes = onYes;
    this.showConfirm(true);
  }

  private showConfirm(on: boolean) {
    this.confirm.setVisible(on);
    this.base.inputLocked = on || this.spend.visible || this.lab.visible || this.trade.visible || this.pick.visible;
    if (on) this.base.setSelected(null);
  }
}
