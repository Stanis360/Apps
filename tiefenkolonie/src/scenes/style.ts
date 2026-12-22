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
} as const;

export const FONT = '"Trebuchet MS", "Segoe UI", system-ui, sans-serif';

export function textStyle(size: number, color = '#ffffff'): Phaser.Types.GameObjects.Text.TextStyle {
  return { fontFamily: FONT, fontSize: `${size}px`, color, fontStyle: 'bold', stroke: '#1b1230', strokeThickness: Math.max(3, Math.round(size / 6)) };
}
