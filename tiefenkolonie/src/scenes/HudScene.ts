import Phaser from 'phaser';
import { T, formatTime } from '../texts/de';
import { xpForLevel } from '../logic/xp';
import type { RunScene, RunState } from './RunScene';
import { LAYERS } from '../logic/layers';
import { COLORS, textStyle } from './style';

/** Anzeige über dem Lauf: Leben, Erfahrung, Zeit, Erz, Geschütze, Hinweise, Boss-Leben. */
export class HudScene extends Phaser.Scene {
  private bars!: Phaser.GameObjects.Graphics;
  private levelText!: Phaser.GameObjects.Text;
  private hpText!: Phaser.GameObjects.Text;
  private timeText!: Phaser.GameObjects.Text;
  oreText!: Phaser.GameObjects.Text;
  private turretText!: Phaser.GameObjects.Text;
  private hintText!: Phaser.GameObjects.Text;
  private nestText!: Phaser.GameObjects.Text;
  private bossTexts: Phaser.GameObjects.Text[] = [];
  private hintTween?: Phaser.Tweens.Tween;

  constructor() { super('hud'); }

  create() {
    const w = this.scale.width;
    const run = this.scene.get('run') as RunScene;
    this.bars = this.add.graphics();
    this.levelText = this.add.text(20, 34, '', textStyle(22, '#3ce8d8'));
    this.hpText = this.add.text(30, 66, '', textStyle(18));
    this.timeText = this.add.text(w / 2, 40, '', textStyle(28, '#ffe14d')).setOrigin(0.5, 0);
    this.oreText = this.add.text(w - 20, 34, '', textStyle(24, '#4da6ff')).setOrigin(1, 0);
    this.turretText = this.add.text(w - 20, 66, '', textStyle(20, '#ffb020')).setOrigin(1, 0);
    this.hintText = this.add.text(w / 2, this.scale.height - 70, '', textStyle(26)).setOrigin(0.5).setAlpha(0);
    this.bossTexts = [0, 1].map(() => this.add.text(w / 2, 84, '', textStyle(20, '#ff4d6d')).setOrigin(0.5, 0).setVisible(false));
    // unter der Geschütz-Zeile (y 66, ~26 px hoch), damit sich beim Ingenieur nichts überlappt
    this.add.text(w - 20, 98, T.layers[run.layer].name + (run.depth > 0 ? ` · ${T.endless.depth(run.depth)}` : ''), textStyle(16, '#9a8fb8')).setOrigin(1, 0);
    this.nestText = this.add.text(w - 20, run.danger > 0 ? 146 : 122, '', textStyle(16, '#ffcf5e')).setOrigin(1, 0);
    const mode = [run.awake ? T.awake.name : '', run.danger > 0 ? T.danger.name(run.danger) : ''].filter(Boolean).join(' · ');
    if (mode) this.add.text(w - 20, 122, mode, textStyle(16, '#ff7d93')).setOrigin(1, 0);

    const onHud = (s: RunState) => this.draw(s, run);
    const onHint = (text: string, color?: string) => this.hint(text, color);
    run.events.on('hud', onHud);
    run.events.on('hint', onHint);
    this.events.once('shutdown', () => {
      run.events.off('hud', onHud);
      run.events.off('hint', onHint);
    });
  }

  private draw(s: RunState, run: RunScene) {
    const w = this.scale.width;
    const g = this.bars.clear();
    // Erfahrung ganz oben über die volle Breite
    g.fillStyle(COLORS.ink).fillRect(0, 0, w, 24);
    g.fillStyle(COLORS.xp).fillRect(3, 3, (w - 6) * Math.min(1, s.xp.xp / xpForLevel(s.xp.level)), 18);
    g.fillStyle(0xffffff, 0.3).fillRect(3, 4, (w - 6) * Math.min(1, s.xp.xp / xpForLevel(s.xp.level)), 6);
    // Leben
    g.fillStyle(COLORS.ink).fillRoundedRect(20, 64, 240, 26, 8);
    g.fillStyle(COLORS.hp).fillRoundedRect(23, 67, 234 * Math.max(0, s.hp / s.stats.maxHp), 20, 6);
    g.fillStyle(0xffffff, 0.28).fillRoundedRect(25, 68, Math.max(0, 230 * (s.hp / s.stats.maxHp)), 6, 3);
    // beim Heilen schimmert die Leiste grün
    if (s.stats.regen > 0 && s.hp > 0 && s.hp < s.stats.maxHp) {
      g.fillStyle(0x6dff9d, 0.3 + 0.2 * Math.sin(this.time.now / 180)).fillRoundedRect(23, 67, 234 * (s.hp / s.stats.maxHp), 9, 5);
    }
    // Schild (Steinhaut) als blauer Streifen unter der Leiste
    if (run.shield > 0) g.fillStyle(0xbfe3ff).fillRoundedRect(23, 92, 234 * Math.min(1, run.shield / s.stats.maxHp), 5, 2);
    this.levelText.setText(T.hud.level(s.xp.level));
    this.hpText.setText(`${Math.ceil(s.hp)} / ${s.stats.maxHp}${run.shield > 0 ? T.hud.shield(Math.ceil(run.shield)) : ''}`).setPosition(30, 66);
    // Leuchterz nur in Schichten, die es geben
    this.oreText.setText(LAYERS[run.layer].glowPerVein > 0 ? T.hud.oreAndGlow(s.ore, s.glow, T.base.items[LAYERS[run.layer].rare!]) : T.hud.ore(s.ore));
    if (run.urnest) this.nestText.setText(T.hud.nests(run.urnest.alive, run.urnest.total) + (run.urnest.slowed ? ` · ${T.hud.slime}` : ''));
    // Dash-Ring: füllt sich während der Abklingzeit
    const fr = run.dash.readyFrac;
    g.fillStyle(COLORS.ink).fillCircle(282, 77, 15);
    g.fillStyle(fr >= 1 ? COLORS.visor : 0x6b5a8a);
    g.slice(282, 77, 12, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * fr, false).fillPath();
    this.turretText.setText(T.hud.turrets(run.turretCount(), s.stats.turretMax)).setVisible(s.stats.turretMax > 0);
    if (run.pack) this.turretText.setText(T.hud.bugs(run.pack.count, run.pack.cap, Math.ceil(run.pack.callIn))).setColor('#8dff6a').setVisible(true);

    const flame = run.flame;
    if (flame) this.turretText.setText(flame.heat.jammed ? T.hud.jammed : T.hud.heat(Math.round(flame.heat.value * 100), flame.heat.canVent)).setColor('#ff9a2e').setVisible(true);
    if (run.lightning) this.turretText.setText(T.hud.rod(Math.ceil(run.lightning.rodLeft), Math.ceil(run.lightning.rodIn))).setColor('#7cc7ff').setVisible(true);

    // ein Boss: ein breiter Balken, zwei Bosse: zwei halbe nebeneinander
    const bosses = run.bosses.filter((b) => b.active).slice(0, 2);
    const bw = bosses.length > 1 ? 280 : 500;
    this.bossTexts.forEach((t, i) => {
      const boss = bosses[i];
      t.setVisible(!!boss);
      if (!boss) return;
      const plated = boss.kind === 'eisenkoloss' && !!run.magnet?.koloss?.cycle.plated;
      const mutter = boss.kind === 'urmutter' ? run.urnest?.mutter?.cycle : undefined;
      const cx = w / 2 + (bosses.length > 1 ? (i - 0.5) * (bw + 16) : 0);
      t.setText(T.hud.bosses[boss.kind as keyof typeof T.hud.bosses] + (boss.kind === 'eisenkoloss' ? ` · ${plated ? T.hud.platesOn : T.hud.platesGone}` : '') + (mutter ? ` · ${T.hud.mutter(mutter.mode, mutter.stage + 1)}` : '') + (boss.rage > 0 ? ` · ${T.hud.rage(boss.rage)}` : '')).setX(cx);
      g.fillStyle(COLORS.ink).fillRoundedRect(cx - bw / 2, 40, bw, 34, 10);
      g.fillStyle(plated ? COLORS.steel : COLORS.boss).fillRoundedRect(cx - bw / 2 + 4, 44, (bw - 8) * Math.max(0, boss.hp / boss.maxHp), 26, 8);
      g.fillStyle(0xffffff, 0.25).fillRoundedRect(cx - bw / 2 + 7, 46, (bw - 14) * Math.max(0, boss.hp / boss.maxHp), 8, 4);
      if (mutter) for (const k of [1 / 3, 2 / 3]) g.fillStyle(COLORS.ink).fillRect(cx - bw / 2 + 4 + (bw - 8) * k - 2, 44, 4, 26);
    });
    if (bosses.length > 0) this.timeText.setText('');
    else {
      const left = run.runSec - run.depthTime;
      this.timeText.setText(left > 0 ? T.hud.bossIn(formatTime(left)) : formatTime(s.timeSec));
    }
  }

  private hint(text: string, color = '#ffffff') {
    this.hintTween?.stop();
    this.hintText.setText(text).setColor(color).setAlpha(1);
    this.hintTween = this.tweens.add({ targets: this.hintText, alpha: 0, delay: 1200, duration: 500 });
  }
}
