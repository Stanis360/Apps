import Phaser from 'phaser';
import { COLORS } from './style';
import { TILE } from '../logic/cave';

/** Erzeugt alle Platzhalter-Grafiken als bunte Formen mit dunklem Comic-Rand. */
export class BootScene extends Phaser.Scene {
  constructor() { super('boot'); }

  create() {
    const ink = COLORS.ink;
    const tex = (key: string, w: number, h: number, draw: (g: Phaser.GameObjects.Graphics) => void) => {
      const g = this.make.graphics({ x: 0, y: 0 }, false);
      draw(g);
      g.generateTexture(key, w, h);
      g.destroy();
    };

    // Kacheln: 0 Boden, 1 Boden mit Flecken, 2 Wand
    tex('tiles', TILE * 3, TILE, (g) => {
      g.fillStyle(COLORS.floor).fillRect(0, 0, TILE, TILE);
      g.fillStyle(COLORS.floor).fillRect(TILE, 0, TILE, TILE);
      g.fillStyle(COLORS.floorSpot).fillCircle(TILE + 9, 10, 4).fillCircle(TILE + 22, 22, 3).fillCircle(TILE + 24, 7, 2);
      g.fillStyle(COLORS.wall).fillRect(TILE * 2, 0, TILE, TILE);
      g.fillStyle(COLORS.wallTop).fillRect(TILE * 2 + 3, 3, TILE - 6, 10);
    });

    tex('player', 36, 36, (g) => {
      g.fillStyle(ink).fillCircle(18, 18, 17);
      g.fillStyle(COLORS.player).fillCircle(18, 18, 14);
      g.fillStyle(ink).fillRoundedRect(9, 9, 18, 9, 4);
      g.fillStyle(COLORS.visor).fillRoundedRect(11, 11, 14, 5, 2);
    });

    tex('schwaermer', 32, 30, (g) => {
      // Beinchen
      g.lineStyle(3, ink);
      for (const y of [12, 18, 24]) g.lineBetween(4, y - 3, 28, y + 3).lineBetween(28, y - 3, 4, y + 3);
      g.fillStyle(ink).fillEllipse(16, 16, 24, 26);
      g.fillStyle(COLORS.schwaermer).fillEllipse(16, 16, 18, 20);
      g.fillStyle(0xffc27a).fillEllipse(16, 21, 10, 8);
      g.fillStyle(COLORS.white).fillCircle(12, 11, 3.5).fillCircle(20, 11, 3.5);
      g.fillStyle(ink).fillCircle(12, 11, 1.8).fillCircle(20, 11, 1.8);
    });

    tex('spucker', 34, 34, (g) => {
      g.fillStyle(ink).fillCircle(17, 17, 16);
      g.fillStyle(COLORS.spucker).fillCircle(17, 17, 13);
      g.fillStyle(COLORS.white).fillCircle(17, 15, 7);
      g.fillStyle(ink).fillCircle(18, 15, 3.5);
      g.fillStyle(COLORS.acid).fillCircle(17, 26, 3);
    });

    tex('boss', 112, 112, (g) => {
      g.fillStyle(ink);
      for (let i = 0; i < 10; i++) {
        const a = (i / 10) * Math.PI * 2;
        g.fillTriangle(56 + Math.cos(a - 0.2) * 44, 56 + Math.sin(a - 0.2) * 44, 56 + Math.cos(a + 0.2) * 44, 56 + Math.sin(a + 0.2) * 44, 56 + Math.cos(a) * 56, 56 + Math.sin(a) * 56);
      }
      g.fillCircle(56, 56, 46);
      g.fillStyle(COLORS.boss).fillCircle(56, 56, 42);
      g.fillStyle(0xd93356).fillCircle(40, 70, 8).fillCircle(74, 74, 6).fillCircle(70, 38, 5);
      g.fillStyle(COLORS.white).fillCircle(44, 46, 10).fillCircle(70, 46, 10);
      g.fillStyle(ink).fillCircle(46, 48, 5).fillCircle(68, 48, 5);
    });

    tex('bullet', 12, 12, (g) => {
      g.fillStyle(ink).fillCircle(6, 6, 6);
      g.fillStyle(COLORS.bullet).fillCircle(6, 6, 4);
    });

    tex('acid', 16, 16, (g) => {
      g.fillStyle(ink).fillCircle(8, 8, 8);
      g.fillStyle(COLORS.acid).fillCircle(8, 8, 5.5);
      g.fillStyle(COLORS.white).fillCircle(6, 6, 1.5);
    });

    tex('gem', 14, 18, (g) => {
      g.fillStyle(ink).fillTriangle(7, 0, 14, 9, 0, 9).fillTriangle(0, 9, 14, 9, 7, 18);
      g.fillStyle(COLORS.gem).fillTriangle(7, 3, 11, 9, 3, 9).fillTriangle(3, 9, 11, 9, 7, 15);
    });

    tex('ore', TILE, TILE, (g) => {
      g.fillStyle(ink).fillTriangle(4, 30, 12, 4, 20, 30).fillTriangle(14, 30, 22, 10, 30, 30);
      g.fillStyle(COLORS.ore).fillTriangle(7, 28, 12, 9, 17, 28).fillTriangle(17, 28, 22, 14, 27, 28);
      g.fillStyle(COLORS.white).fillTriangle(10, 22, 12, 12, 13, 22);
    });

    tex('elevator', TILE * 2, TILE * 2, (g) => {
      g.fillStyle(ink).fillRoundedRect(0, 0, 64, 64, 10);
      g.fillStyle(COLORS.elevator).fillRoundedRect(4, 4, 56, 56, 8);
      g.fillStyle(ink).fillTriangle(32, 12, 50, 32, 14, 32).fillRect(25, 30, 14, 20);
      g.fillStyle(COLORS.visor).fillTriangle(32, 16, 45, 30, 19, 30).fillRect(28, 30, 8, 17);
    });

    tex('turret', 34, 34, (g) => {
      g.fillStyle(ink).fillRoundedRect(3, 3, 28, 28, 8);
      g.fillStyle(COLORS.turret).fillRoundedRect(6, 6, 22, 22, 6);
      g.fillStyle(ink).fillCircle(17, 17, 7);
    });
    tex('turretGun', 34, 12, (g) => {
      g.fillStyle(ink).fillRoundedRect(14, 0, 20, 12, 4);
      g.fillStyle(0xd9d9e8).fillRoundedRect(16, 3, 16, 6, 2);
    });

    tex('drone', 24, 24, (g) => {
      g.fillStyle(ink).fillCircle(12, 12, 9).fillCircle(4, 4, 4).fillCircle(20, 4, 4).fillCircle(4, 20, 4).fillCircle(20, 20, 4);
      g.fillStyle(COLORS.drone).fillCircle(12, 12, 6.5);
      g.fillStyle(COLORS.white).fillCircle(4, 4, 2).fillCircle(20, 4, 2).fillCircle(4, 20, 2).fillCircle(20, 20, 2);
    });

    tex('laser', 24, 24, (g) => {
      g.fillStyle(COLORS.laser, 0.35).fillCircle(12, 12, 12);
      g.fillStyle(ink).fillCircle(12, 12, 8);
      g.fillStyle(COLORS.laser).fillCircle(12, 12, 6);
      g.fillStyle(COLORS.white).fillCircle(10, 10, 2);
    });

    tex('grenade', 18, 18, (g) => {
      g.fillStyle(ink).fillCircle(9, 9, 9);
      g.fillStyle(0x4f7d3a).fillCircle(9, 9, 6.5);
      g.fillStyle(COLORS.visor).fillRect(3, 8, 12, 3);
      g.fillStyle(ink).fillRect(7, 0, 4, 4);
    });

    tex('spark', 8, 8, (g) => { g.fillStyle(COLORS.white).fillCircle(4, 4, 4); });

    this.scene.start('menu');
  }
}
