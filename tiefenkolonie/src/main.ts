import Phaser from 'phaser';

new Phaser.Game({
  type: Phaser.AUTO,
  parent: 'spiel',
  width: 1280,
  height: 720,
  backgroundColor: '#1b1230',
  pixelArt: false,
  scale: { mode: Phaser.Scale.FIT, autoCenter: Phaser.Scale.CENTER_BOTH },
  physics: { default: 'arcade', arcade: { debug: false } },
  scene: [],
});
