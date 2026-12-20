/** Farben und Schrift für den bunten Comic-Look. */
export const COLORS = {
  ink: 0x1b1230,
  floor: 0x5b3f63,
  floorSpot: 0x664872,
  wall: 0x2a1838,
  wallTop: 0x3d2552,
  player: 0x5fd068,
  visor: 0xffe14d,
  schwaermer: 0xff8a3d,
  spucker: 0xb45cff,
  boss: 0xff4d6d,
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
} as const;

export const FONT = '"Trebuchet MS", "Segoe UI", system-ui, sans-serif';

export function textStyle(size: number, color = '#ffffff'): Phaser.Types.GameObjects.Text.TextStyle {
  return { fontFamily: FONT, fontSize: `${size}px`, color, fontStyle: 'bold', stroke: '#1b1230', strokeThickness: Math.max(3, Math.round(size / 6)) };
}
