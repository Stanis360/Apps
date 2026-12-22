import Phaser from 'phaser';
import { audio } from '../audio';
import { T } from '../texts/de';
import { CLASSES, type ClassId } from '../logic/stats';
import { COLORS, textStyle } from './style';
import { freePoints, isLayerUnlocked } from '../logic/skills';
import { LAYER_IDS, type LayerId } from '../logic/layers';
import { CLASS_FOUNDED, dangerMult, isClassUnlocked } from '../logic/prestige';
import { isEndlessUnlocked } from '../logic/endless';
import { host } from './host';
import { addVolumeSliders } from './volume';

const CLASS_TEX: Record<ClassId, string> = { soldat: 'player', ingenieur: 'turret', geologe: 'ore', tank: 'tank', zaehmer: 'zaehmer', brenner: 'brenner' };
/** Sechs Klassenkarten nebeneinander. */
const CARD_W = 200, CARD_H = 196, CARD_GAP = 10;

export class MenuScene extends Phaser.Scene {
  private selected: ClassId = 'soldat';
  layer: LayerId = 1;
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
    this.add.rectangle(0, 0, w, h, COLORS.ink).setOrigin(0);
    for (let i = 0; i < 26; i++) {
      this.add.image(Phaser.Math.Between(40, w - 40), Phaser.Math.Between(40, h - 40), i % 3 ? 'gem' : 'ore')
        .setAlpha(0.25).setScale(Phaser.Math.FloatBetween(0.8, 1.6)).setAngle(Phaser.Math.Between(-20, 20));
    }
    this.add.text(w / 2, 100, T.title, textStyle(76, '#ffe14d')).setOrigin(0.5);
    // Schicht: gesperrte gemerkte Wahl fällt auf Schicht 1 zurück
    const remembered = (this.registry.get('lastLayer') as LayerId | undefined) ?? 1;
    this.layer = isLayerUnlocked(host().progress, remembered) ? remembered : 1;
    this.registry.set('lastLayer', this.layer);
    this.layerText = this.add.text(w / 2, 166, '', textStyle(26, '#3ce8d8')).setOrigin(0.5).setInteractive({ useHandCursor: true });
    this.layerHint = this.add.text(w / 2, 200, '', textStyle(16, '#9a8fb8')).setOrigin(0.5);
    this.layerText.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) this.switchLayer(); });
    this.drawLayer();
    // Gefahrenstufe: links auf den Text tippen = niedriger, rechts = höher
    this.dangerText = this.add.text(w / 2, 204, '', textStyle(19, '#ff7d93')).setOrigin(0.5).setInteractive({ useHandCursor: true });
    this.dangerText.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) this.switchDanger(p.x < w / 2 ? -1 : 1); });
    this.drawDanger();

    // Klassenkarten
    this.cards = [];
    this.recordTexts = [];
    const cw = CARD_W, ch = CARD_H, gap = CARD_GAP;
    CLASSES.forEach((id, i) => {
      const x = w / 2 + (i - (CLASSES.length - 1) / 2) * (cw + gap);
      const c = this.add.container(x, 330);
      const g = this.add.graphics();
      const open = isClassUnlocked(host().prestige, id);
      const icon = this.add.image(-cw / 2 + 34, -58, open ? CLASS_TEX[id] : 'schloss').setScale(open ? 1.3 : 0.8);
      const key = this.add.text(cw / 2 - 10, -ch / 2 + 6, `${i + 1}`, textStyle(17, '#ffe14d')).setOrigin(1, 0);
      const name = this.add.text(-cw / 2 + 62, -58, T.classes[id].name, textStyle(id === 'zaehmer' ? 19 : 22)).setOrigin(0, 0.5);
      const desc = this.add.text(-cw / 2 + 14, -30, T.classes[id].desc, { ...textStyle(15, '#d6c8ff'), lineSpacing: 1, wordWrap: { width: cw - 24 } }).setOrigin(0, 0);
      const pts = this.add.text(cw / 2 - 14, ch / 2 - 10, open ? T.menu.freePoints(freePoints(host().progress, id)) : T.menu.classLocked(CLASS_FOUNDED[id]!), textStyle(open ? 15 : 13, open ? '#5fd068' : '#ffe14d')).setOrigin(1, 1);
      // über dem Namen: neben den Skillpunkten ist auf der schmalen Karte kein Platz
      const rec = this.add.text(-cw / 2 + 62, -ch / 2 + 7, '', textStyle(13, '#ff8a3d')).setOrigin(0, 0);
      this.recordTexts.push(rec);
      c.add([g, icon, key, name, desc, pts, rec]);
      c.setSize(cw, ch).setInteractive({ useHandCursor: true });
      c.on('pointerdown', () => { this.select(id); });
      this.cards.push({ g, c });
    });
    this.drawRecords();
    this.add.text(w / 2, 448, T.menu.pickClass, textStyle(18, '#9a8fb8')).setOrigin(0.5);
    this.select(this.selected);

    const btn = this.add.text(w / 2, 530, T.menu.start, { ...textStyle(40, '#1b1230'), backgroundColor: '#5fd068', padding: { x: 28, y: 12 }, strokeThickness: 0 })
      .setOrigin(0.5).setInteractive({ useHandCursor: true });
    this.tweens.add({ targets: btn, scale: 1.05, yoyo: true, repeat: -1, duration: 700, ease: 'Sine.easeInOut' });
    this.add.text(w / 2, 585, T.menu.startHint, textStyle(18, '#9a8fb8')).setOrigin(0.5);
    this.add.text(w / 2, 640, T.menu.goal, textStyle(20, '#d6c8ff')).setOrigin(0.5);
    this.add.text(w / 2, 680, T.menu.controls, textStyle(18, '#9a8fb8')).setOrigin(0.5);

    const baseBtn = this.add.text(w - 16, 14, T.menu.base, { ...textStyle(20, '#1b1230'), backgroundColor: '#3ce8d8', padding: { x: 14, y: 6 }, strokeThickness: 0 })
      .setOrigin(1, 0).setInteractive({ useHandCursor: true });

    const skillBtn = this.add.text(16, 14, T.menu.skills, { ...textStyle(20, '#1b1230'), backgroundColor: '#ffe14d', padding: { x: 14, y: 6 }, strokeThickness: 0 })
      .setOrigin(0, 0).setInteractive({ useHandCursor: true });
    addVolumeSliders(this, 18, 84);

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
      this.scene.start('run', { classId: this.selected, layer: this.layer });
    };
    btn.on('pointerdown', start);
    const kb = this.input.keyboard!;
    // gehaltene Enter-Taste (Wiederholung) startet keinen Einsatz
    kb.on('keydown-ENTER', (e: KeyboardEvent) => { if (!e.repeat) start(); });
    kb.on('keydown-K', (e: KeyboardEvent) => { if (!e.repeat) toSkills(); });
    kb.on('keydown-S', (e: KeyboardEvent) => { if (!e.repeat) this.switchLayer(); });
    kb.on('keydown-G', (e: KeyboardEvent) => { if (!e.repeat) this.switchDanger(1); });
    kb.on('keydown-B', (e: KeyboardEvent) => { if (!e.repeat) toBase(); });
    ['ONE', 'TWO', 'THREE', 'FOUR', 'FIVE', 'SIX'].forEach((k, i) => kb.on(`keydown-${k}`, () => this.select(CLASSES[i])));
    const step = (d: number) => {
      const open = CLASSES.filter((c) => isClassUnlocked(host().prestige, c));
      this.select(open[(open.indexOf(this.selected) + d + open.length) % open.length]);
    };
    kb.on('keydown-LEFT', () => step(-1));
    kb.on('keydown-RIGHT', () => step(1));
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
  }

  /** Wechselt zur nächsten freien Schicht. */
  private switchLayer() {
    const free = LAYER_IDS.filter((l) => isLayerUnlocked(host().progress, l));
    this.layer = free[(free.indexOf(this.layer) + 1) % free.length];
    this.registry.set('lastLayer', this.layer);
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
    this.layerText.setText(multi ? `◀  ${T.layers[this.layer].name}  ▶` : T.layers[this.layer].name);
    this.layerHint.setText(T.menu.layerLocked[free] ?? '');
  }

  private select(id: ClassId) {
    if (!isClassUnlocked(host().prestige, id)) return;
    this.selected = id;
    const cw = CARD_W, ch = CARD_H;
    CLASSES.forEach((cid, i) => {
      const { g, c } = this.cards[i];
      const on = cid === id;
      g.clear();
      g.fillStyle(on ? COLORS.visor : COLORS.ink).fillRoundedRect(-cw / 2 - 5, -ch / 2 - 5, cw + 10, ch + 10, 24);
      g.fillStyle(on ? 0x4a2f66 : 0x2e1d42).fillRoundedRect(-cw / 2, -ch / 2, cw, ch, 20);
      c.setAlpha(on ? 1 : 0.65).setScale(on ? 1.03 : 1);
    });
  }
}
