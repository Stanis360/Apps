import Phaser from 'phaser';
import { isTestMode } from './logic/balance';
import { BootScene } from './scenes/BootScene';
import { MenuScene } from './scenes/MenuScene';
import { RunScene } from './scenes/RunScene';
import { ResultScene } from './scenes/ResultScene';
import { HudScene } from './scenes/HudScene';
import { LevelUpScene } from './scenes/LevelUpScene';
import { DescendScene } from './scenes/DescendScene';
import { PauseScene } from './scenes/PauseScene';
import { BaseScene } from './scenes/BaseScene';
import { BaseHudScene } from './scenes/BaseHudScene';
import { SkillTreeScene } from './scenes/SkillTreeScene';
import { StarTreeScene } from './scenes/StarTreeScene';
import { installTestHook } from './debug';
import { host } from './scenes/host';
import { audio } from './audio';
import { installTouch, watchInputMode } from './touchControls';

watchInputMode();

const game = new Phaser.Game({
  type: Phaser.AUTO,
  parent: 'spiel',
  width: 1280,
  height: 720,
  backgroundColor: '#1b1230',
  pixelArt: false,
  scale: { mode: Phaser.Scale.FIT, autoCenter: Phaser.Scale.CENTER_BOTH },
  // Sonst zählt Phaser nach Start und Tab-Wechsel 120 Bilder lang höchstens 17 ms je Bild: Zeitlupe auf langsamen Handys
  fps: { panicMax: 0 },
  physics: { default: 'arcade', arcade: { debug: false } },
  // Töne macht das Spiel selbst (audio.ts)
  audio: { noAudio: true },
  // Stick, Dash und ein Finger auf dem Spielfeld gleichzeitig
  input: { activePointers: 3 },
  scene: [BootScene, MenuScene, RunScene, HudScene, LevelUpScene, DescendScene, PauseScene, ResultScene, BaseScene, BaseHudScene, SkillTreeScene, StarTreeScene],
});

// Die Fabrik läuft in jeder Szene weiter, solange das Spiel sichtbar ist.
game.events.on('step', (_time: number, delta: number) => host().update(delta));
window.addEventListener('pagehide', () => host().save());

audio.install();
installTouch(game);
if (isTestMode(window.location.search)) installTestHook(game);
