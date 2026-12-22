import Phaser from 'phaser';
import { audio } from '../audio';
import { T } from '../texts/de';
import { textStyle } from './style';

const TRACK_W = 150;

/** Zwei Regler (Musik, Töne) und der Hinweis „Ton aus“. Ziehen oder klicken setzt die Lautstärke. */
export function addVolumeSliders(scene: Phaser.Scene, x: number, y: number) {
  const rows: { label: string; get: () => number; set: (v: number) => void }[] = [
    { label: T.sound.music, get: () => audio.settings.music, set: (v) => audio.setMusic(v) },
    { label: T.sound.sfx, get: () => audio.settings.sfx, set: (v) => audio.setSfx(v) },
  ];
  const g = scene.add.graphics();
  const tx = x + 74;
  const pcts = rows.map((r, i) => {
    scene.add.text(x, y + i * 34, r.label, textStyle(17, '#d6c8ff')).setOrigin(0, 0.5);
    const zone = scene.add.zone(tx - 8, y + i * 34 - 14, TRACK_W + 16, 28).setOrigin(0).setInteractive({ useHandCursor: true });
    const setFrom = (p: Phaser.Input.Pointer) => r.set(Math.round(Phaser.Math.Clamp((p.x - tx) / TRACK_W, 0, 1) * 20) / 20);
    zone.on('pointerdown', (p: Phaser.Input.Pointer) => { if (p.button === 0) setFrom(p); });
    zone.on('pointermove', (p: Phaser.Input.Pointer) => { if (p.leftButtonDown()) setFrom(p); });
    return scene.add.text(tx + TRACK_W + 14, y + i * 34, '', textStyle(16, '#9a8fb8')).setOrigin(0, 0.5);
  });
  const muted = scene.add.text(x, y + 2 * 34 - 4, T.sound.muted, textStyle(15, '#ff6b6b')).setOrigin(0, 0.5);
  const draw = () => {
    g.clear();
    rows.forEach((r, i) => {
      const cy = y + i * 34, v = r.get();
      g.fillStyle(0x120a1f).fillRoundedRect(tx - 3, cy - 7, TRACK_W + 6, 14, 7);
      g.fillStyle(0xffe14d).fillRoundedRect(tx, cy - 4, Math.max(8, TRACK_W * v), 8, 4);
      g.fillStyle(0x120a1f).fillCircle(tx + TRACK_W * v, cy, 11);
      g.fillStyle(0xffffff).fillCircle(tx + TRACK_W * v, cy, 8);
      pcts[i].setText(`${Math.round(v * 100)} %`);
    });
    muted.setVisible(audio.settings.muted);
  };
  draw();
  const off = audio.onChange(draw);
  scene.events.once(Phaser.Scenes.Events.SHUTDOWN, off);
}
