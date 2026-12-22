import Phaser from 'phaser';
import { isTouch } from '../logic/touch';

/** Farben und Schrift für den bunten Comic-Look. */
export const COLORS = {
  ink: 0x1b1230,
  floor: 0x6a4f6e,
  floorSpot: 0x76597a,
  wall: 0x1e1030,
  wallTop: 0x302048,
  player: 0x5fd068,
  tank: 0x3f8f5a,
  visor: 0xffe14d,
  schwaermer: 0xff8a3d,
  spucker: 0xb45cff,
  boss: 0xff4d6d,
  panzerkaefer: 0x7f8cff,
  panzerPlate: 0xc8cdd8,
  splitterflieger: 0x7ff0ff,
  warning: 0xffe14d,
  bullet: 0xffe14d,
  acid: 0x9cff3a,
  gem: 0x3ce8d8,
  ore: 0x4da6ff,
  elevator: 0x9aa3b5,
  turret: 0xffb020,
  drone: 0x7fd6ff,
  laser: 0xff5ce1,
  hp: 0xff4d6d,
  xp: 0x3ce8d8,
  white: 0xffffff,
  ground: 0x4f7a6a,
  groundSpot: 0x5d8a78,
  ironOre: 0x8f86a8,
  copperOre: 0x3fbf7f,
  belt: 0x5a5370,
  beltArrow: 0xffe14d,
  mine: 0x4da6ff,
  smelter: 0xff6b3d,
  storage: 0x8c6a3d,
  workbench: 0x5fd068,
  weaponForge: 0xff4d6d,
  armorForge: 0x7f8cff,
  coal: 0x4a4a5c,
  furnace: 0x7d8796,
  steel: 0xa9b8c9,
  boiler: 0xe0523a,
  generator: 0xb45cff,
  drill: 0xffb020,
  glow: 0x7ff0ff,
  titanOre: 0x5fb8d8,
  quartz: 0xf2d6ea,
} as const;

export const FONT = '"Trebuchet MS", "Segoe UI", system-ui, sans-serif';

export function textStyle(size: number, color = '#ffffff'): Phaser.Types.GameObjects.Text.TextStyle {
  return { fontFamily: FONT, fontSize: `${size}px`, color, fontStyle: 'bold', stroke: '#1b1230', strokeThickness: Math.max(3, Math.round(size / 6)) };
}

/** Macht einen Text anklickbar; nach setText nochmal aufrufen. Am Handy ist die Fläche größer als der Text (mindestens minH hoch). */
export function tappable(t: Phaser.GameObjects.Text, minH = 76): Phaser.GameObjects.Text {
  if (!isTouch()) return t.input ? t : t.setInteractive({ useHandCursor: true });
  const py = Math.max(0, (minH - t.height) / 2), px = 10;
  const area = new Phaser.Geom.Rectangle(-px, -py, t.width + 2 * px, t.height + 2 * py);
  if (t.input) {
    t.input.hitArea = area;
    t.input.customHitArea = true;
    return t;
  }
  return t.setInteractive({ hitArea: area, hitAreaCallback: Phaser.Geom.Rectangle.Contains, useHandCursor: true });
}

/** Glanz oben und dunkle Kante unten auf eine Karte oder Tafel, nach dem Füllen aufrufen. */
export function sheen(g: Phaser.GameObjects.Graphics, x: number, y: number, w: number, h: number, r: number): Phaser.GameObjects.Graphics {
  // Verlauf statt Kante, damit hinter der Schrift kein Streifen steht; die runden Ecken bleiben einfarbig
  const up = Math.max(0, h * 0.6 - r), down = Math.max(0, h * 0.4 - r);
  g.fillStyle(0xffffff, 0.1).fillRoundedRect(x, y, w, r, { tl: r, tr: r, bl: 0, br: 0 });
  g.fillGradientStyle(0xffffff, 0xffffff, 0xffffff, 0xffffff, 0.1, 0.1, 0, 0).fillRect(x, y + r, w, up);
  g.fillGradientStyle(0, 0, 0, 0, 0, 0, 0.2, 0.2).fillRect(x, y + h - r - down, w, down);
  g.fillStyle(0x000000, 0.2).fillRoundedRect(x, y + h - r, w, r, { tl: 0, tr: 0, bl: r, br: r });
  return g.lineStyle(1.5, 0xffffff, 0.2).strokeRoundedRect(x + 1.5, y + 1.5, w - 3, h - 3, Math.max(2, r - 1));
}
