import Phaser from 'phaser';
import { audio } from '../audio';
import { T } from '../texts/de';
import { CLASSES, type ClassId } from '../logic/stats';
import { isTouch } from '../logic/touch';
import { COLORS, sheen, tappable, textStyle } from './style';
import { freePoints, isLayerUnlocked } from '../logic/skills';
import { AWAKE, isAwakeUnlocked, LAYER_IDS, type LayerId } from '../logic/layers';
import { CLASS_FOUNDED, dangerMult, isClassUnlocked } from '../logic/prestige';
import { isEndlessUnlocked } from '../logic/endless';
import { Backdrop } from './Backdrop';
import { host } from './host';
import { addVolumeSliders } from './volume';

/** Klassenkarten in zwei Reihen, vier pro Reihe. */
const CARD_W = 298, CARD_GAP = 14, CARD_COLS = 4;
/** Am Handy sind die Karten höher und die Schrift größer, dafür fehlen die Tasten-Hinweise. */
const cardH = () => (isTouch() ? 146 : 112);
const cardsY = () => (isTouch() ? 292 : 284);

export class MenuScene extends Phaser.Scene {
  private selected: ClassId = 'soldat';
  layer: LayerId = 1;
  /** Wache Höhle gewählt (nur Schicht 1). */
  awake = false;
  private backdrop!: Backdrop;
  private layerText!: Phaser.GameObjects.Text;
  private layerHint!: Phaser.GameObjects.Text;
  private dangerText!: Phaser.GameObjects.Text;
  private recordTexts: Phaser.GameObjects.Text[] = [];
  private cards: { g: Phaser.GameObjects.Graphics; c: Phaser.GameObjects.Container }[] = [];

  constructor() { super('menu'); }

  create() {
    audio.music('basis');
    const { width: w, height: h } = this.scale;
    // gesperrte gemerkte Klasse (nach Zurücksetzen) fällt auf Soldat zurück
    const last = (this.registry.get('lastClass') as ClassId | undefined) ?? 'soldat';
    this.selected = isClassUnlocked(host().prestige, last) ? last : 'soldat';
    const touch = isTouch();
    // Schicht: gesperrte gemerkte Wahl fällt auf Schicht 1 zurück
    const remembered = (this.registry.get('lastLayer') as LayerId | undefined) ?? 1;
    this.layer = isLayerUnlocked(host().progress, remembered) ? remembered : 1;
    this.awake = this.layer === AWAKE.layer && this.registry.get('lastAwake') === true && isAwakeUnlocked(host().progress.bossesBeaten);
    this.backdrop = new Backdrop(this, this.layer);
    this.add.text(w / 2, touch ? 52 : 100, T.title, textStyle(touch ? 60 : 76, '#ffe14d')).setOrigin(0.5);
    this.registry.set('lastLayer', this.layer);
    this.registry.set('lastAwake', this.awake);
    this.layerText = this.add.text(w / 2, touch ? 120 : 166, '', textStyle(touch ? 30 : 26, '#3ce8d8')).setOrigin(0.5).setInteractive({ useHandCursor: true });
    this.layerHint = this.add.text(w / 2, touch ? 152 : 190, '', textStyle(16, '#9a8fb8')).setOrigin(0.5);
    this.layerText.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) this.switchLayer(); });
    this.drawLayer();
    // Gefahrenstufe: links auf den Text tippen = niedriger, rechts = höher
    this.dangerText = this.add.text(w / 2, touch ? 178 : 212, '', textStyle(touch ? 22 : 19, '#ff7d93')).setOrigin(0.5).setInteractive({ useHandCursor: true });
    this.dangerText.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) this.switchDanger(p.x < w / 2 ? -1 : 1); });
    this.drawDanger();

    // Klassenkarten
    this.cards = [];
    this.recordTexts = [];
    const cw = CARD_W, ch = cardH(), gap = CARD_GAP;
    CLASSES.forEach((id, i) => {
      const row = Math.floor(i / CARD_COLS), inRow = Math.min(CARD_COLS, CLASSES.length - row * CARD_COLS);
      const x = w / 2 + (i % CARD_COLS - (inRow - 1) / 2) * (cw + gap);
      const c = this.add.container(x, cardsY() + row * (ch + gap));
      const g = this.add.graphics();
      const open = isClassUnlocked(host().prestige, id);
      const icon = this.add.image(-cw / 2 + 36, -4, open ? `held-${id}` : 'schloss').setScale(open ? 1.4 : 0.9);
      const key = this.add.text(cw / 2 - 10, -ch / 2 + 6, `${i + 1}`, textStyle(17, '#ffe14d')).setOrigin(1, 0).setVisible(!touch);
      const name = this.add.text(-cw / 2 + 72, -ch / 2 + 18, T.classes[id].name, textStyle(22)).setOrigin(0, 0.5);
      const desc = this.add.text(-cw / 2 + 72, -ch / 2 + 30, T.classes[id].desc, { ...textStyle(touch ? 17 : 14, '#d6c8ff'), lineSpacing: -3, wordWrap: { width: cw - 82 } }).setOrigin(0, 0);
      const pts = this.add.text(cw / 2 - 12, ch / 2 - 3, open ? T.menu.freePoints(freePoints(host().progress, id)) : T.menu.classLocked(CLASS_FOUNDED[id]!), textStyle(14, open ? '#5fd068' : '#ffe14d')).setOrigin(1, 1);
      // unten links, gegenüber den Skillpunkten
      const rec = this.add.text(-cw / 2 + 72, ch / 2 - 4, '', textStyle(13, '#ff8a3d')).setOrigin(0, 1);
      this.recordTexts.push(rec);
      c.add([g, icon, key, name, desc, pts, rec]);
      c.setSize(cw, ch).setInteractive({ useHandCursor: true });
      c.on('pointerdown', () => { this.select(id); });
      this.cards.push({ g, c });
    });
    this.drawRecords();
    this.add.text(w / 2, touch ? 542 : 482, T.menu.pickClass, textStyle(18, '#9a8fb8')).setOrigin(0.5);
    this.select(this.selected);

    const btn = this.add.text(w / 2, touch ? 596 : 540, T.menu.start, { ...textStyle(40, '#1b1230'), backgroundColor: '#5fd068', padding: { x: 28, y: 12 }, strokeThickness: 0 })
      .setOrigin(0.5).setInteractive({ useHandCursor: true });
    this.tweens.add({ targets: btn, scale: 1.05, yoyo: true, repeat: -1, duration: 700, ease: 'Sine.easeInOut' });
    this.add.text(w / 2, 592, T.menu.startHint, textStyle(18, '#9a8fb8')).setOrigin(0.5);
    this.add.text(w / 2, touch ? 656 : 640, T.menu.goal, textStyle(20, '#d6c8ff')).setOrigin(0.5);
    this.add.text(w / 2, touch ? 690 : 680, T.menu.controls, textStyle(18, '#9a8fb8')).setOrigin(0.5);

    const baseBtn = this.add.text(w - 16, 14, T.menu.base, { ...textStyle(20, '#1b1230'), backgroundColor: '#3ce8d8', padding: { x: 14, y: 6 }, strokeThickness: 0 })
      .setOrigin(1, 0);
    tappable(baseBtn);

    const skillBtn = this.add.text(16, 14, T.menu.skills, { ...textStyle(20, '#1b1230'), backgroundColor: '#ffe14d', padding: { x: 14, y: 6 }, strokeThickness: 0 })
      .setOrigin(0, 0);
    tappable(skillBtn);
    addVolumeSliders(this, 18, touch ? 92 : 84);

    let started = false;
    const toSkills = () => {
      if (started) return;
      started = true;
      this.registry.set('lastClass', this.selected);
      this.scene.start('skills', { classId: this.selected });
    };
    skillBtn.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) toSkills(); });
    const toBase = () => {
      if (started) return;
      started = true;
      this.scene.start('base');
    };
    this.input.keyboard!.on('keydown-ESC', (e: KeyboardEvent) => { if (!e.repeat) toBase(); });
    baseBtn.on('pointerdown', toBase);
    const start = () => {
      if (started) return;
      started = true;
      this.registry.set('lastClass', this.selected);
      this.scene.start('run', { classId: this.selected, layer: this.layer, awake: this.awake });
    };
    btn.on('pointerdown', start);
    const kb = this.input.keyboard!;
    // gehaltene Enter-Taste (Wiederholung) startet keinen Einsatz
    kb.on('keydown-ENTER', (e: KeyboardEvent) => { if (!e.repeat) start(); });
    kb.on('keydown-K', (e: KeyboardEvent) => { if (!e.repeat) toSkills(); });
    kb.on('keydown-S', (e: KeyboardEvent) => { if (!e.repeat) this.switchLayer(); });
    kb.on('keydown-G', (e: KeyboardEvent) => { if (!e.repeat) this.switchDanger(1); });
    kb.on('keydown-B', (e: KeyboardEvent) => { if (!e.repeat) toBase(); });
    ['ONE', 'TWO', 'THREE', 'FOUR', 'FIVE', 'SIX', 'SEVEN'].forEach((k, i) => kb.on(`keydown-${k}`, () => this.select(CLASSES[i])));
    const step = (d: number) => {
      const open = CLASSES.filter((c) => isClassUnlocked(host().prestige, c));
      this.select(open[(open.indexOf(this.selected) + d + open.length) % open.length]);
    };
    kb.on('keydown-LEFT', () => step(-1));
    kb.on('keydown-RIGHT', () => step(1));
    // hoch und runter: andere Reihe, nächste freie Klasse dort
    const jump = (d: number) => {
      const i = CLASSES.indexOf(this.selected), row = Math.floor(i / CARD_COLS) + d;
      const free = CLASSES.filter((c, k) => Math.floor(k / CARD_COLS) === row && isClassUnlocked(host().prestige, c));
      if (free.length) this.select(free[Math.min(i % CARD_COLS, free.length - 1)]);
    };
    kb.on('keydown-UP', () => jump(-1));
    kb.on('keydown-DOWN', () => jump(1));
  }

  /** Nächste oder vorige freie Gefahrenstufe, am Ende von vorn. */
  private switchDanger(d: number) {
    const p = host().prestige, n = p.founded + 1;
    p.danger = (p.danger + d + n) % n;
    host().save();
    this.drawDanger();
  }

  private drawDanger() {
    const p = host().prestige, m = dangerMult(p.danger), pct = (x: number) => Math.round((x - 1) * 100);
    this.dangerText.setVisible(p.founded > 0).setText(`◀  ${T.danger.menu(p.danger, pct(m.hp), pct(m.dmg), pct(m.ore))}  ▶`);
    tappable(this.dangerText, 48);
  }

  /** Wechselt zur nächsten freien Schicht; nach Schicht 1 kommt ihre wache Fassung. */
  private switchLayer() {
    const free = LAYER_IDS.filter((l) => isLayerUnlocked(host().progress, l));
    if (this.layer === AWAKE.layer && !this.awake && isAwakeUnlocked(host().progress.bossesBeaten)) this.awake = true;
    else {
      this.awake = false;
      this.layer = free[(free.indexOf(this.layer) + 1) % free.length];
    }
    this.registry.set('lastLayer', this.layer);
    this.registry.set('lastAwake', this.awake);
    this.backdrop.show(this.layer);
    this.drawLayer();
    this.drawRecords();
  }

  /** Tiefster Lauf je Klasse in der gewählten Schicht. */
  private drawRecords() {
    const open = isEndlessUnlocked(host().progress);
    this.recordTexts.forEach((t, i) => t.setText(open ? T.endless.record(host().records[CLASSES[i]][this.layer]) : ''));
  }

  private drawLayer() {
    const free = LAYER_IDS.filter((l) => isLayerUnlocked(host().progress, l)).length, multi = free > 1;
    const name = this.awake ? T.awake.menu : T.layers[this.layer].name;
    this.layerText.setText(multi ? `◀  ${name}  ▶` : name).setColor(this.awake ? '#ff7d93' : '#3ce8d8');
    tappable(this.layerText, 60);
    this.layerHint.setText(this.awake ? T.awake.hint : T.menu.layerLocked[free] ?? '').setColor(this.awake ? '#d6c8ff' : '#9a8fb8');
  }

  private select(id: ClassId) {
    if (!isClassUnlocked(host().prestige, id)) return;
    this.selected = id;
    const cw = CARD_W, ch = cardH();
    CLASSES.forEach((cid, i) => {
      const { g, c } = this.cards[i];
      const on = cid === id;
      g.clear();
      g.fillStyle(on ? COLORS.visor : COLORS.ink).fillRoundedRect(-cw / 2 - 5, -ch / 2 - 5, cw + 10, ch + 10, 24);
      g.fillStyle(on ? 0x4a2f66 : 0x2e1d42).fillRoundedRect(-cw / 2, -ch / 2, cw, ch, 20);
      sheen(g, -cw / 2, -ch / 2, cw, ch, 20);
      c.setAlpha(on ? 1 : 0.8).setScale(on ? 1.03 : 1);
    });
  }
}
