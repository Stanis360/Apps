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

    // Gesperrtes Gebiet der Basis: abgedunkelt, schräg gestreift (kachelbar)
    tex('sperre', 64, 64, (g) => {
      g.fillStyle(0x140a22, 0.68).fillRect(0, 0, 64, 64);
      g.fillStyle(0xffe14d, 0.1);
      for (let c = 0; c <= 128; c += 32) {
        g.fillTriangle(c, 0, c + 12, 0, c - 64, 64).fillTriangle(c + 12, 0, c + 12 - 64, 64, c - 64, 64);
      }
    });
    tex('schloss', 44, 50, (g) => {
      g.lineStyle(10, ink).beginPath().arc(22, 20, 11, Math.PI, 0).strokePath();
      g.lineStyle(5, 0xffe14d).beginPath().arc(22, 20, 11, Math.PI, 0).strokePath();
      g.fillStyle(ink).fillRoundedRect(3, 18, 38, 30, 7);
      g.fillStyle(0xffe14d).fillRoundedRect(6, 21, 32, 24, 5);
      g.fillStyle(ink).fillCircle(22, 31, 4).fillRect(20, 31, 4, 8);
    });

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

    tex('tank', 36, 36, (g) => {
      g.fillStyle(ink).fillRoundedRect(1, 1, 34, 34, 10);
      g.fillStyle(COLORS.tank).fillRoundedRect(4, 4, 28, 28, 8);
      g.fillStyle(ink).fillRoundedRect(8, 9, 20, 9, 4);
      g.fillStyle(COLORS.visor).fillRoundedRect(10, 11, 16, 5, 2);
      g.fillStyle(0xd9d9e8).fillRect(4, 22, 28, 4);
    });

    // Käferzähmer mit Fühlern am Helm
    tex('zaehmer', 36, 36, (g) => {
      g.lineStyle(3, ink).lineBetween(12, 8, 6, 1).lineBetween(24, 8, 30, 1);
      g.fillStyle(ink).fillCircle(6, 3, 3).fillCircle(30, 3, 3).fillCircle(18, 19, 16);
      g.fillStyle(0x2fae8c).fillCircle(18, 19, 13);
      g.fillStyle(ink).fillRoundedRect(9, 11, 18, 9, 4);
      g.fillStyle(COLORS.visor).fillRoundedRect(11, 13, 14, 5, 2);
    });
    // Brenner: oranger Anzug, Gastank auf dem Rücken
    tex('brenner', 36, 36, (g) => {
      g.fillStyle(ink).fillRoundedRect(0, 8, 14, 22, 6).fillCircle(19, 18, 16);
      g.fillStyle(0xe8432e).fillRoundedRect(3, 11, 9, 16, 4);
      g.fillStyle(0xff7a2e).fillCircle(19, 18, 13);
      g.fillStyle(ink).fillRoundedRect(10, 10, 18, 9, 4);
      g.fillStyle(COLORS.visor).fillRoundedRect(12, 12, 14, 5, 2);
    });
    tex('duese', 32, 14, (g) => {
      g.fillStyle(ink).fillRect(0, 1, 32, 12);
      g.fillStyle(0xb9b3c9).fillRect(3, 4, 22, 6);
      g.fillStyle(0xffb02e).fillRect(25, 4, 4, 6);
    });

    // Blitzwerfer: blauer Anzug mit gelbem Blitz auf dem Helm
    tex('blitzwerfer', 36, 38, (g) => {
      g.fillStyle(ink).fillCircle(18, 21, 16).fillRect(14, 0, 8, 12);
      g.fillStyle(0x3a86e0).fillCircle(18, 21, 13);
      g.fillStyle(COLORS.visor).fillTriangle(16, 2, 21, 2, 17, 9);
      g.fillStyle(ink).fillRoundedRect(9, 14, 18, 9, 4);
      g.fillStyle(COLORS.visor).fillRoundedRect(11, 16, 14, 5, 2);
    });
    tex('blitzrohr', 32, 16, (g) => {
      g.fillStyle(ink).fillRect(0, 2, 24, 12).fillCircle(25, 8, 7);
      g.fillStyle(0xb9b3c9).fillRect(3, 5, 18, 6);
      g.fillStyle(0x7cc7ff).fillCircle(25, 8, 4);
    });
    tex('ableiter', 32, 56, (g) => {
      g.fillStyle(ink).fillRoundedRect(3, 42, 26, 13, 4).fillRect(11, 10, 10, 36).fillCircle(16, 10, 10);
      g.fillStyle(0xb9b3c9).fillRect(6, 46, 20, 5).fillRect(14, 14, 4, 32);
      g.fillStyle(COLORS.visor).fillCircle(16, 10, 6);
    });

    // Zahme Käfer schauen nach rechts (Drehung = Laufrichtung); weiß eingefärbt = grün, beim Ruf gelblich
    const bug = (key: string, s: number) => tex(key, 32 * s, 30 * s, (g) => {
      g.lineStyle(3 * s, ink);
      for (const x of [9, 15, 21]) g.lineBetween((x - 2) * s, 2 * s, (x + 2) * s, 28 * s);
      g.fillStyle(ink).fillEllipse(15 * s, 15 * s, 28 * s, 23 * s);
      g.fillStyle(0x8dff6a).fillEllipse(14 * s, 15 * s, 22 * s, 17 * s);
      g.lineStyle(2 * s, ink).lineBetween(4 * s, 15 * s, 18 * s, 15 * s);
      g.fillStyle(COLORS.white).fillCircle(23 * s, 11 * s, 3 * s).fillCircle(23 * s, 19 * s, 3 * s);
      g.fillStyle(ink).fillCircle(24 * s, 11 * s, 1.5 * s).fillCircle(24 * s, 19 * s, 1.5 * s);
    });
    bug('zahm', 1);
    bug('zahmGross', 2);
    tex('ei', 24, 28, (g) => {
      g.fillStyle(ink).fillEllipse(12, 14, 22, 27);
      g.fillStyle(0xd9ffc9).fillEllipse(12, 14, 16, 21);
      g.fillStyle(0x5fbf45).fillCircle(9, 17, 2.5).fillCircle(15, 10, 2).fillCircle(15, 19, 1.5);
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

    // Panzerkäfer schaut nach rechts (Drehung = Laufrichtung), Panzerplatte vorne
    tex('panzerkaefer', 40, 36, (g) => {
      g.lineStyle(3, ink);
      for (const x of [12, 19, 26]) g.lineBetween(x - 3, 3, x + 3, 33);
      g.fillStyle(ink).fillEllipse(19, 18, 34, 30);
      g.fillStyle(COLORS.panzerkaefer).fillEllipse(18, 18, 28, 24);
      g.lineStyle(2, ink).lineBetween(6, 18, 26, 18);
      g.fillStyle(ink).fillEllipse(31, 18, 16, 28);
      g.fillStyle(COLORS.panzerPlate).fillEllipse(31, 18, 11, 23);
      g.fillStyle(COLORS.white).fillCircle(36, 12, 2.5).fillCircle(36, 24, 2.5);
    });

    tex('splitterflieger', 26, 22, (g) => {
      g.fillStyle(ink).fillTriangle(2, 2, 14, 11, 2, 20);
      g.fillStyle(0xd8fbff).fillTriangle(4, 5, 12, 11, 4, 17);
      g.fillStyle(ink).fillTriangle(8, 11, 18, 3, 25, 11).fillTriangle(8, 11, 18, 19, 25, 11);
      g.fillStyle(COLORS.splitterflieger).fillTriangle(11, 11, 18, 6, 22, 11).fillTriangle(11, 11, 18, 16, 22, 11);
    });

    // Schicht 3: 0 Boden, 1 Boden mit Flecken, 2 Wand, 3 unter der Lava
    tex('tilesGlut', TILE * 4, TILE, (g) => {
      g.fillStyle(0x57393a).fillRect(0, 0, TILE * 4, TILE);
      g.fillStyle(0x674541).fillEllipse(TILE + 9, 10, 11, 7).fillEllipse(TILE + 22, 23, 9, 6);
      g.fillStyle(0x452b2f).fillEllipse(TILE + 24, 8, 7, 4);
      g.fillStyle(0x1a0d10).fillRect(TILE * 2, 0, TILE, TILE);
      g.fillStyle(0x3a2024).fillRect(TILE * 2 + 3, 3, TILE - 6, 10);
    });
    tex('geysir', 52, 52, (g) => {
      g.fillStyle(ink).fillCircle(26, 26, 24);
      g.fillStyle(0x7d5a52).fillCircle(26, 26, 21);
      g.fillStyle(0x94706a).fillEllipse(20, 15, 14, 7);
      g.fillStyle(ink).fillCircle(26, 26, 14);
      g.fillStyle(0xd93a10).fillCircle(26, 26, 11);
      g.fillStyle(0xffb03a).fillCircle(27, 27, 5);
    });
    // Glutkäfer, Springer und Wurm schauen nach rechts
    tex('glutkaefer', 48, 44, (g) => {
      g.lineStyle(4, ink);
      for (const x of [13, 21, 29]) g.lineBetween(x - 4, 2, x + 2, 42).lineBetween(x + 2, 2, x - 4, 42);
      g.fillStyle(ink).fillCircle(35, 22, 12).fillEllipse(20, 22, 38, 34);
      g.fillStyle(0x7a3a2a).fillCircle(35, 22, 9);
      g.fillStyle(0x4a2a2c).fillEllipse(20, 22, 31, 27);
      g.lineStyle(3, 0xff8a2b).lineBetween(6, 22, 32, 22);
      for (const x of [13, 24]) g.lineBetween(x, 22, x - 6, 12).lineBetween(x, 22, x - 6, 32);
      g.fillStyle(0xffd24a).fillCircle(39, 17, 3).fillCircle(39, 27, 3);
    });
    tex('springer', 48, 52, (g) => {
      g.lineStyle(5, ink);
      for (const s of [-1, 1]) g.lineBetween(20, 26 + s * 6, 8, 26 + s * 20).lineBetween(8, 26 + s * 20, 31, 26 + s * 23).lineBetween(28, 26 + s * 6, 39, 26 + s * 15);
      g.fillStyle(ink).fillEllipse(24, 26, 36, 24);
      g.fillStyle(0xe8431f).fillEllipse(24, 26, 30, 18);
      g.fillStyle(0xffb03a).fillEllipse(18, 26, 14, 7);
      g.fillStyle(ink).fillCircle(33, 20, 6).fillCircle(33, 32, 6);
      g.fillStyle(0xffe9a8).fillCircle(33, 20, 3.5).fillCircle(33, 32, 3.5);
    });
    tex('wurmloch', 124, 116, (g) => {
      for (let i = 0; i < 11; i++) {
        const a = (i / 11) * Math.PI * 2, x = 62 + Math.cos(a) * 48, y = 58 + Math.sin(a) * 43, r = 9 + (i % 3) * 2;
        g.fillStyle(ink).fillCircle(x, y, r + 3).fillStyle(0x7d5a52).fillCircle(x, y, r);
      }
      g.fillStyle(ink).fillEllipse(62, 58, 92, 84);
      g.fillStyle(0xd93a10, 0.35).fillEllipse(62, 62, 70, 60);
    });
    tex('glutwurm', 124, 124, (g) => {
      for (let i = 4; i >= 0; i--) {
        const r = 26 + (4 - i) * 1.8, x = 62 - i * 9;
        g.fillStyle(ink).fillCircle(x, 62, r + 3).fillStyle(i % 2 ? 0xff7a2b : 0xb8330f).fillCircle(x, 62, r);
      }
      for (const s of [-1, 1]) g.fillStyle(ink).fillTriangle(80, 62 + s * 34, 120, 62 + s * 20, 92, 62 + s * 12);
      g.fillStyle(ink).fillCircle(74, 62, 37).fillStyle(0xd8451a).fillCircle(74, 62, 33);
      g.fillStyle(0xff7a2b).fillEllipse(60, 46, 16, 9);
      g.fillStyle(ink).fillCircle(83, 62, 23).fillStyle(0x3a0f10).fillCircle(83, 62, 20);
      g.fillStyle(0xffe9c8);
      for (let i = 0; i < 9; i++) {
        const a = (i / 9) * Math.PI * 2, p = (r: number, d: number) => [83 + Math.cos(a + d) * r, 62 + Math.sin(a + d) * r] as const;
        g.fillTriangle(...p(20, -0.27), ...p(20, 0.27), ...p(10, 0));
      }
      g.fillStyle(0xffb03a).fillCircle(83, 62, 6);
      for (const s of [-1, 1]) g.fillStyle(ink).fillCircle(58, 62 + s * 21, 8).fillStyle(0xffd24a).fillCircle(58, 62 + s * 21, 5);
    });

    // Schicht 4: 0 Boden, 1 Boden mit Flecken, 2 Wand, 4 unter einem Magnetfelsen
    tex('tilesMagnet', TILE * 5, TILE, (g) => {
      g.fillStyle(0x3d5560).fillRect(0, 0, TILE * 5, TILE);
      g.fillStyle(0x4a6672).fillEllipse(TILE + 9, 10, 11, 7).fillEllipse(TILE + 22, 23, 9, 6);
      g.fillStyle(0x31454f).fillEllipse(TILE + 24, 8, 7, 4);
      g.fillStyle(0x101a20).fillRect(TILE * 2, 0, TILE, TILE);
      g.fillStyle(0x263a45).fillRect(TILE * 2 + 3, 3, TILE - 6, 10);
    });
    // Punkte x, y nacheinander, um die Mitte cx, cy
    const poly = (g: Phaser.GameObjects.Graphics, cx: number, cy: number, fill: number, q: number[]) => {
      const pts = Array.from({ length: q.length / 2 }, (_, i) => new Phaser.Math.Vector2(cx + q[i * 2], cy + q[i * 2 + 1]));
      g.fillStyle(fill).fillPoints(pts, true).lineStyle(4, ink).strokePoints(pts, true, true);
    };
    // Magnetfelsen: roter und blauer Pol, beim Ziehen leuchtet der blaue
    for (const [key, blue] of [['magnetfels', 0x3f86c9], ['magnetfelsAn', 0x6fd6ff]] as const) {
      tex(key, 72, 72, (g) => {
        g.fillStyle(0x0a1418, 0.45).fillEllipse(40, 58, 66, 26);
        poly(g, 36, 38, 0xe8443a, [-28, 14, -22, -16, -6, -30, 0, -26, 0, 20, -14, 24]);
        poly(g, 36, 38, blue, [28, 14, 24, -14, 10, -28, 0, -26, 0, 20, 16, 24]);
        g.fillStyle(0xff8a7a).fillTriangle(19, 28, 28, 17, 28, 32);
        g.fillStyle(0xc6efff).fillTriangle(44, 19, 53, 28, 44, 33);
      });
    }
    // Rollassel, Kugelfänger und Koloss schauen nach rechts
    tex('rollassel', 60, 48, (g) => {
      g.lineStyle(4, ink);
      for (const x of [20, 27, 34, 41]) g.lineBetween(x - 3, 4, x, 24).lineBetween(x, 24, x - 3, 44);
      for (let i = 0; i < 4; i++) {
        const h = 28 - Math.abs(i - 1.5) * 4;
        g.fillStyle(ink).fillEllipse(14 + i * 9, 24, 21, h + 6).fillStyle(i % 2 ? 0xa3b1c0 : 0x7c8a9a).fillEllipse(14 + i * 9, 24, 15, h);
      }
      g.fillStyle(ink).fillCircle(49, 24, 9.5).fillStyle(0xc56a4a).fillCircle(49, 24, 6.5);
      g.fillStyle(ink).fillCircle(52, 21, 1.8).fillCircle(52, 27, 1.8);
    });
    tex('rollasselKugel', 60, 48, (g) => {
      g.fillStyle(ink).fillCircle(30, 24, 20).fillStyle(0x8593a3).fillCircle(30, 24, 17);
      g.lineStyle(3, ink);
      for (const x of [22, 30, 38]) g.lineBetween(x, 10, x, 38);
      g.fillStyle(0xc6d2dc).fillEllipse(26, 14, 9, 4);
    });
    tex('rollasselRuecken', 60, 48, (g) => {
      g.fillStyle(ink).fillEllipse(30, 24, 46, 38).fillStyle(0xd8c3a8).fillEllipse(30, 24, 40, 32);
      g.lineStyle(3, ink);
      for (const x of [18, 26, 34, 42]) g.lineBetween(x, 14, x - 4, 5).lineBetween(x, 34, x + 4, 43).lineBetween(x, 12, x, 36);
    });
    tex('kugelfaenger', 52, 44, (g) => {
      g.lineStyle(4, ink);
      for (const x of [18, 26, 33]) g.lineBetween(x - 3, 2, x, 22).lineBetween(x, 22, x - 3, 42);
      g.fillStyle(ink).fillCircle(22, 22, 18).fillStyle(0x3f5a8c).fillCircle(22, 22, 15);
      // Hufeisenmagnet auf dem Rücken, offen nach vorn
      for (const [w, c] of [[13, ink], [8, 0xe8443a]] as const) {
        g.lineStyle(w, c).beginPath().arc(30, 22, 10, Math.PI / 2, Math.PI * 1.5).strokePath().lineBetween(29, 12, 43, 12).lineBetween(29, 32, 43, 32);
      }
      g.fillStyle(ink).fillRect(37, 5, 10, 13).fillRect(37, 26, 10, 13);
      g.fillStyle(COLORS.white).fillRect(39, 8, 6, 8).fillRect(39, 28, 6, 8);
    });
    // Eisenkoloss mit und ohne Platten
    for (const plated of [true, false]) {
      tex(plated ? 'eisenkoloss' : 'eisenkolossNackt', 140, 140, (g) => {
        for (const s of [-1, 1]) for (const x of [-22, 2, 24]) {
          for (const [w, c] of [[13, ink], [7, 0x6b4a3c]] as const) g.lineStyle(w, c).lineBetween(70 + x, 70 + s * 22, 76 + x, 70 + s * 50).lineBetween(76 + x, 70 + s * 50, 68 + x, 70 + s * 62);
        }
        g.fillStyle(ink).fillCircle(66, 70, 41).fillStyle(0xa5523a).fillCircle(66, 70, 37);
        if (plated) {
          for (let i = 0; i < 7; i++) {
            const a = (i + 1) * Math.PI / 4, c = Math.cos(a), s = Math.sin(a);
            const at = (x: number, y: number) => [x * c - y * s, x * s + y * c];
            poly(g, 66, 70, i % 2 ? 0x9fb3bf : 0x7f95a2, [[24, -17], [45, -15], [49, 0], [45, 15], [24, 17], [19, 0]].flatMap(([x, y]) => at(x, y)));
            for (const y of [-8, 8]) { const [px, py] = at(36, y); g.fillStyle(0xdfeaf0).fillCircle(66 + px, 70 + py, 2.5); }
          }
        } else {
          g.lineStyle(4, 0xffb08c).lineBetween(42, 58, 58, 68).lineBetween(58, 68, 52, 84).lineBetween(72, 48, 78, 64);
        }
        g.fillStyle(ink).fillCircle(100, 70, 22).fillStyle(0xc56a4a).fillCircle(100, 70, 18);
        for (const s of [-1, 1]) {
          poly(g, 70, 70, 0xe8dcc8, [40, s * 8, 62, s * 16, 58, s * 2]);
          g.fillStyle(ink).fillCircle(107, 70 + s * 8, 6).fillStyle(0xffe14d).fillCircle(107, 70 + s * 8, 3.5);
        }
      });
    }
    tex('platte', 38, 38, (g) => poly(g, 19, 19, 0xc3d3dc, [-15, -9, 0, -15, 15, -9, 15, 9, 0, 15, -15, 9]));

    // Schicht 5: 0 Boden, 1 Boden mit Flecken, 2 Wand
    tex('tilesUrnest', TILE * 3, TILE, (g) => {
      g.fillStyle(0x5f2c4e).fillRect(0, 0, TILE * 3, TILE);
      g.fillStyle(0x6f3860).fillEllipse(TILE + 10, 11, 13, 8).fillEllipse(TILE + 23, 23, 9, 6);
      g.fillStyle(0x4e2340).fillEllipse(TILE + 24, 8, 8, 5);
      g.fillStyle(0x2a0f26).fillRect(TILE * 2, 0, TILE, TILE);
      g.fillStyle(0x47203f).fillRect(TILE * 2 + 3, 3, TILE - 6, 10);
    });
    tex('schleim', 220, 220, (g) => {
      const blob = (r: number) => Array.from({ length: 49 }, (_, i) => {
        const a = (i / 48) * Math.PI * 2, k = r * (1 + 0.06 * Math.sin(a * 4 + 1) + 0.04 * Math.sin(a * 7));
        return new Phaser.Math.Vector2(110 + Math.cos(a) * k, 110 + Math.sin(a) * k);
      });
      g.fillStyle(0xb4469a, 0.6).fillPoints(blob(95), true).lineStyle(4, 0xff96dc, 0.6).strokePoints(blob(95), true, true);
      for (let i = 0; i < 9; i++) g.fillStyle(0xffaae1, 0.45).fillCircle(110 + Math.cos(i * 2.4) * (42 + i * 5), 110 + Math.sin(i * 2.4) * (42 + i * 5), 4 + (i % 3) * 2);
    });
    const ball = (g: Phaser.GameObjects.Graphics, x: number, y: number, r: number, c: number, line = 3) => g.fillStyle(ink).fillCircle(x, y, r + line).fillStyle(c).fillCircle(x, y, r);
    const oval = (g: Phaser.GameObjects.Graphics, x: number, y: number, w: number, h: number, c: number) => g.fillStyle(ink).fillEllipse(x, y, w + 7, h + 7).fillStyle(c).fillEllipse(x, y, w, h);
    tex('brutnest', 88, 80, (g) => {
      ball(g, 24, 50, 19, 0x8c2f6f);
      ball(g, 64, 51, 18, 0x8c2f6f);
      ball(g, 44, 36, 26, 0xb3448d);
      for (const [x, y, r] of [[44, 34, 11], [23, 50, 8], [65, 51, 8], [33, 60, 6], [56, 17, 6]]) {
        ball(g, x, y, r, 0xffb52e, 2);
        g.fillStyle(0xfff0c2).fillCircle(x - r * 0.3, y - r * 0.35, r * 0.3);
      }
    });
    // Teiler, Amme und Urmutter schauen nach rechts
    const legs = (g: Phaser.GameObjects.Graphics, xs: number[], cy: number, r: number) => {
      g.lineStyle(4, ink);
      for (const x of xs) g.lineBetween(x - 3, cy - r, x, cy).lineBetween(x, cy, x - 3, cy + r);
    };
    tex('teiler', 56, 52, (g) => {
      legs(g, [18, 27, 36], 26, 23);
      ball(g, 19, 26, 14, 0xd46a9f);
      ball(g, 36, 18, 11, 0xe98abb);
      ball(g, 36, 34, 11, 0xe98abb);
      g.fillStyle(ink).fillCircle(42, 18, 2.6).fillCircle(42, 34, 2.6);
    });
    tex('teilerling', 26, 26, (g) => {
      legs(g, [9, 14, 19], 13, 11);
      ball(g, 13, 13, 7, 0xf3a3cb);
      g.fillStyle(ink).fillCircle(17, 10, 1.7).fillCircle(17, 16, 1.7);
    });
    tex('amme', 52, 44, (g) => {
      legs(g, [18, 25, 31], 22, 19);
      oval(g, 19, 22, 30, 24, 0x8be0a4);
      ball(g, 36, 22, 8, 0xe8fff0);
      g.fillStyle(ink).fillCircle(39, 18.5, 2).fillCircle(39, 25.5, 2);
      g.fillStyle(0x1f7a46).fillRect(12, 19.5, 13, 5).fillRect(16, 15.5, 5, 13);
    });
    tex('urmutter', 180, 130, (g) => {
      const cx = 98, cy = 65;
      for (const s of [-1, 1]) for (const x of [-6, 12, 26]) for (const [w, c] of [[9, ink], [4, 0x6f2458]] as const) {
        g.lineStyle(w, c).lineBetween(cx + x, cy + s * 16, cx + x + 8, cy + s * 42).lineBetween(cx + x + 8, cy + s * 42, cx + x + 18, cy + s * 55);
      }
      oval(g, cx - 46, cy, 76, 68, 0xc9408f);
      for (const [x, y, r] of [[-60, -12, 8], [-42, -19, 9], [-34, 1, 10], [-56, 9, 9], [-40, 18, 7]]) ball(g, cx + x, cy + y, r, 0xffb52e, 2);
      oval(g, cx + 2, cy, 50, 46, 0x8c2f6f);
      oval(g, cx + 31, cy, 38, 40, 0xe275b5);
      for (const s of [-1, 1]) {
        poly(g, cx, cy, 0xffd98a, [18, s * 12, 2, s * 40, 30, s * 19]);
        poly(g, cx, cy, 0xffd98a, [26, s * 4, 8, s * 14, 30, s * 12]);
        poly(g, cx, cy, 0xfff0c2, [44, s * 7, 64, s * 15, 58, s]);
        g.fillStyle(COLORS.white).fillCircle(cx + 38, cy + s * 9, 4.5).fillStyle(ink).fillCircle(cx + 40, cy + s * 9, 2);
      }
    });
    // Grubenroboter: Kiste mit Bildschirm und Bohrer vorn
    const robot = (g: Phaser.GameObjects.Graphics, cx: number, cy: number) => {
      for (const s of [-1, 1]) poly(g, cx, cy, 0x4a5560, [s * 5, 9, s * 15, 9, s * 15, 16, s * 5, 16]);
      poly(g, cx, cy, 0xffb52e, [-14, -10, 14, -10, 16, 9, -16, 9]);
      g.fillStyle(ink).fillRect(cx - 11, cy - 7, 21, 11).fillStyle(0xdfeaf0).fillRect(cx - 9, cy - 5, 17, 7);
      g.fillStyle(0x2f7fd1).fillCircle(cx - 4, cy - 1.5, 2).fillCircle(cx + 4, cy - 1.5, 2);
      g.lineStyle(3, ink).lineBetween(cx, cy - 11, cx, cy - 17);
      ball(g, cx, cy - 18, 2.5, 0xff5a4a, 2);
      poly(g, cx, cy, 0xe8f2f7, [16, -6, 28, 0, 16, 6]);
    };
    tex('roboter', 64, 46, (g) => robot(g, 29, 26));

    tex('warnung', 44, 40, (g) => {
      g.fillStyle(ink).fillTriangle(22, 0, 44, 40, 0, 40);
      g.fillStyle(COLORS.warning).fillTriangle(22, 6, 39, 36, 5, 36);
      g.fillStyle(ink).fillRect(20, 14, 4, 12).fillCircle(22, 31, 2.5);
    });

    tex('koenigin', 120, 120, (g) => {
      // Krone aus Kristallzacken
      g.fillStyle(ink);
      for (let i = 0; i < 7; i++) {
        const x = 24 + i * 12;
        g.fillTriangle(x - 8, 40, x + 8, 40, x, 6 + (i % 2) * 10);
      }
      g.fillStyle(0xd8fbff);
      for (let i = 0; i < 7; i++) {
        const x = 24 + i * 12;
        g.fillTriangle(x - 5, 38, x + 5, 38, x, 12 + (i % 2) * 10);
      }
      g.fillStyle(ink).fillEllipse(60, 72, 100, 86);
      g.fillStyle(COLORS.splitterflieger).fillEllipse(60, 72, 92, 78);
      g.fillStyle(0x4fc4d6).fillTriangle(30, 100, 46, 80, 52, 108).fillTriangle(90, 100, 74, 80, 68, 108);
      g.fillStyle(COLORS.white).fillCircle(44, 64, 11).fillCircle(76, 64, 11);
      g.fillStyle(0xff4d6d).fillCircle(46, 66, 5.5).fillCircle(74, 66, 5.5);
      g.fillStyle(ink).fillRoundedRect(48, 86, 24, 6, 3);
    });

    tex('saeule', 32, 40, (g) => {
      g.fillStyle(ink).fillTriangle(2, 40, 16, 0, 30, 40);
      g.fillStyle(COLORS.splitterflieger).fillTriangle(6, 38, 16, 5, 26, 38);
      g.fillStyle(0xd8fbff).fillTriangle(11, 36, 16, 12, 19, 36);
    });

    tex('riss', 32, 32, (g) => {
      g.lineStyle(3, COLORS.splitterflieger);
      g.lineBetween(4, 16, 12, 12).lineBetween(12, 12, 18, 20).lineBetween(18, 20, 28, 14);
      g.lineBetween(12, 12, 14, 4).lineBetween(18, 20, 16, 28);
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

    // ---- Basis an der Oberfläche ----
    // Kacheln: 0 Boden, 1 Fels, 2 Eisenerz, 3 Kupfererz, 4 Kohle, 5 Titanerz, 6 Quarz
    tex('basetiles', TILE * 7, TILE, (g) => {
      g.fillStyle(COLORS.ground).fillRect(0, 0, TILE, TILE);
      g.fillStyle(COLORS.groundSpot).fillCircle(8, 9, 2).fillCircle(23, 20, 2.5).fillCircle(14, 26, 1.5);
      g.fillStyle(COLORS.wall).fillRect(TILE, 0, TILE, TILE);
      g.fillStyle(COLORS.wallTop).fillRect(TILE + 3, 3, TILE - 6, 10);
      for (const [o, c, hi] of [[2, COLORS.ironOre, 0xd8d0e6], [3, COLORS.copperOre, 0x9cf0c0], [4, COLORS.coal, 0x8a8aa0], [5, COLORS.titanOre, 0xd8f6ff], [6, COLORS.quartz, 0xffffff]] as const) {
        const x0 = TILE * o;
        g.fillStyle(COLORS.ground).fillRect(x0, 0, TILE, TILE);
        g.fillStyle(ink).fillCircle(x0 + 10, 11, 7).fillCircle(x0 + 23, 21, 6).fillCircle(x0 + 9, 25, 4);
        g.fillStyle(c).fillCircle(x0 + 10, 11, 5).fillCircle(x0 + 23, 21, 4).fillCircle(x0 + 9, 25, 2.5);
        g.fillStyle(hi).fillCircle(x0 + 8, 9, 1.5).fillCircle(x0 + 22, 19, 1.2);
      }
    });

    tex('b-band', TILE, TILE, (g) => {
      g.fillStyle(ink).fillRect(0, 2, TILE, TILE - 4);
      g.fillStyle(COLORS.belt).fillRect(0, 5, TILE, TILE - 10);
      g.fillStyle(COLORS.beltArrow).fillTriangle(10, 10, 10, 22, 22, 16);
    });

    const machine = (key: string, body: number, draw: (g: Phaser.GameObjects.Graphics) => void) =>
      tex(key, TILE * 2, TILE * 2, (g) => {
        g.fillStyle(ink).fillRoundedRect(1, 1, TILE * 2 - 2, TILE * 2 - 2, 10);
        g.fillStyle(body).fillRoundedRect(4, 4, TILE * 2 - 8, TILE * 2 - 8, 8);
        draw(g);
      });
    machine('b-mine', COLORS.mine, (g) => {
      g.fillStyle(ink).fillCircle(32, 32, 17);
      g.fillStyle(0xd9d9e8).fillCircle(32, 32, 13);
      g.fillStyle(ink).fillTriangle(32, 20, 26, 40, 38, 40);
    });
    machine('b-schmelze', COLORS.smelter, (g) => {
      g.fillStyle(ink).fillRoundedRect(14, 18, 36, 30, 6);
      g.fillStyle(0xffb020).fillRoundedRect(18, 30, 28, 14, 4);
      g.fillStyle(0xfff0a0).fillRect(22, 34, 20, 4);
      g.fillStyle(ink).fillRect(40, 6, 8, 14);
    });
    machine('b-lager', COLORS.storage, (g) => {
      g.fillStyle(ink).fillRoundedRect(12, 14, 40, 36, 4);
      g.fillStyle(0xc98d4f).fillRoundedRect(15, 17, 34, 30, 3);
      g.lineStyle(3, ink).lineBetween(15, 32, 49, 32).lineBetween(32, 17, 32, 47);
    });
    machine('b-aufzug', COLORS.elevator, (g) => {
      g.fillStyle(ink).fillRect(14, 10, 36, 44);
      g.fillStyle(0x3a2a55).fillRect(18, 14, 28, 36);
      g.fillStyle(COLORS.visor).fillTriangle(32, 18, 24, 30, 40, 30).fillTriangle(32, 46, 24, 34, 40, 34);
    });

    machine('b-werkbank', COLORS.workbench, (g) => {
      g.fillStyle(ink).fillRoundedRect(10, 26, 44, 12, 3);
      g.fillStyle(0xc98d4f).fillRoundedRect(12, 28, 40, 8, 2);
      g.fillStyle(ink).fillRect(16, 38, 6, 14).fillRect(42, 38, 6, 14);
      g.fillStyle(0xd9d9e8).fillCircle(24, 18, 6);
      g.fillStyle(ink).fillCircle(24, 18, 2.5);
      g.lineStyle(4, ink).lineBetween(36, 10, 46, 22);
    });
    machine('b-waffenschmiede', COLORS.weaponForge, (g) => {
      g.fillStyle(ink).fillTriangle(10, 34, 54, 34, 32, 50);
      g.fillStyle(ink).fillRoundedRect(14, 24, 36, 12, 3);
      g.fillStyle(0xd9d9e8).fillRoundedRect(16, 26, 32, 8, 2);
      g.lineStyle(4, ink).lineBetween(22, 8, 40, 26);
      g.fillStyle(COLORS.visor).fillCircle(22, 8, 5);
    });
    machine('b-ruestungsschmiede', COLORS.armorForge, (g) => {
      g.fillStyle(ink).fillRoundedRect(16, 10, 32, 40, 12);
      g.fillStyle(0xd9d9e8).fillRoundedRect(20, 14, 24, 32, 9);
      g.fillStyle(ink).fillRect(30, 16, 4, 28);
    });

    machine('b-hochofen', COLORS.furnace, (g) => {
      g.fillStyle(ink).fillRect(40, 4, 12, 18);
      g.fillStyle(0x5a5370).fillRect(43, 7, 6, 14);
      g.fillStyle(ink).fillRoundedRect(14, 22, 36, 30, 6);
      g.fillStyle(0xff8a3d).fillRoundedRect(18, 28, 28, 20, 5);
      g.fillStyle(0xffe14d).fillTriangle(25, 48, 32, 32, 39, 48);
    });

    machine('b-kessel', COLORS.boiler, (g) => {
      g.fillStyle(ink).fillRoundedRect(12, 12, 40, 42, 12);
      g.fillStyle(0xd9d9e8).fillRoundedRect(16, 16, 32, 14, 7);
      g.fillStyle(0xff8a3d).fillTriangle(18, 50, 25, 34, 33, 50).fillTriangle(28, 50, 38, 32, 46, 50);
      g.fillStyle(COLORS.visor).fillTriangle(26, 50, 32, 39, 38, 50);
    });
    const cog = (g: Phaser.GameObjects.Graphics, x: number, y: number, r: number, color: number) => {
      for (const [c, o] of [[ink, 0], [color, 2.5]] as const) {
        g.fillStyle(c).fillCircle(x, y, r * 0.8 - o + 1);
        g.lineStyle(r * 0.5 - o * 0.6 + 1, c);
        for (let i = 0; i < 4; i++) {
          const a = (i * Math.PI) / 4, k = r - o + 1;
          g.lineBetween(x - Math.cos(a) * k, y - Math.sin(a) * k, x + Math.cos(a) * k, y + Math.sin(a) * k);
        }
      }
      g.fillStyle(ink).fillCircle(x, y, r * 0.3);
    };
    const bolt = (g: Phaser.GameObjects.Graphics, x: number, y: number, s: number) =>
      g.fillTriangle(x + 9 * s, y, x, y + 14 * s, x + 9 * s, y + 14 * s).fillTriangle(x + 6 * s, y + 10 * s, x + 15 * s, y + 10 * s, x + 6 * s, y + 24 * s);
    machine('b-generator', COLORS.generator, (g) => {
      g.fillStyle(ink).fillCircle(32, 32, 23);
      g.fillStyle(0x4a2f66).fillCircle(32, 32, 19);
      g.fillStyle(COLORS.visor);
      bolt(g, 22, 16, 1.3);
    });
    // Glutofen: Basaltblock mit glühenden Rissen, Feuerraum und Blitz
    machine('b-glutofen', 0x6b4a4e, (g) => {
      g.fillStyle(0x523539).fillRoundedRect(4, 48, 56, 12, { tl: 0, tr: 0, bl: 8, br: 8 });
      g.lineStyle(2, 0xff7a2b).lineBetween(5, 20, 10, 24).lineBetween(10, 24, 8, 31).lineBetween(59, 26, 55, 32).lineBetween(55, 32, 58, 38).lineBetween(7, 54, 13, 51);
      g.fillStyle(ink).fillRoundedRect(13, 13, 38, 40, { tl: 19, tr: 19, bl: 2, br: 2 });
      g.fillStyle(0x3a1a18).fillRoundedRect(17, 17, 30, 33, { tl: 15, tr: 15, bl: 0, br: 0 });
      g.fillStyle(0xd93a10).fillTriangle(17, 50, 22, 30, 34, 50).fillTriangle(22, 50, 32, 20, 42, 50).fillTriangle(30, 50, 42, 29, 47, 50);
      g.fillStyle(0xff8a3d).fillTriangle(20, 50, 26, 35, 34, 50).fillTriangle(25, 50, 33, 27, 40, 50).fillTriangle(32, 50, 40, 36, 45, 50);
      g.fillStyle(COLORS.visor).fillTriangle(25, 50, 32, 35, 39, 50);
      g.fillStyle(ink).fillCircle(52, 13, 10);
      g.fillStyle(COLORS.visor);
      bolt(g, 47, 5, 0.68);
    });
    // Montagewerk: Greifarm setzt ein Zahnrad auf das Band
    machine('b-montagewerk', 0x4f7f96, (g) => {
      g.fillStyle(ink).fillRect(8, 44, 48, 12).fillStyle(0x263a45).fillRect(10, 46, 44, 8);
      g.fillStyle(0x6fd6ff);
      for (const x of [14, 26, 38]) g.fillTriangle(x, 47, x, 53, x + 6, 50);
      g.lineStyle(11, ink).lineBetween(14, 16, 32, 13).lineBetween(32, 13, 40, 25).lineStyle(5, COLORS.visor).lineBetween(14, 16, 32, 13).lineBetween(32, 13, 40, 25);
      g.fillStyle(ink).fillCircle(14, 17, 8).fillStyle(0xe8443a).fillCircle(14, 17, 5);
      cog(g, 40, 36, 11, 0xdfeaf0);
    });
    // Roboterwerk: der Grubenroboter auf seiner Rampe
    machine('b-roboterwerk', 0x8a5a86, (g) => {
      g.fillStyle(ink).fillRoundedRect(8, 8, 48, 48, 6).fillStyle(0x3a1c38).fillRoundedRect(11, 11, 42, 42, 4);
      g.fillStyle(0xffb52e).fillRect(13, 48, 38, 3);
      robot(g, 28, 33);
    });
    // Bohrer für alte Schichten: dunkler Schacht, Bohrkopf mit Rillen, Kristall in der Farbe des Fundes
    for (const [key, find] of [['b-bohrer1', COLORS.ore], ['b-bohrer2', COLORS.glow], ['b-bohrer3', 0xff5a2b]] as const) {
      machine(key, COLORS.drill, (g) => {
        g.fillStyle(ink).fillCircle(32, 34, 23);
        g.fillStyle(0x3a2a55).fillCircle(32, 34, 19);
        g.fillStyle(ink).fillRect(20, 8, 24, 13).fillTriangle(17, 20, 47, 20, 32, 53);
        g.fillStyle(0xd9d9e8).fillRect(23, 11, 18, 8).fillTriangle(22, 23, 42, 23, 32, 46);
        g.lineStyle(3, ink).lineBetween(24, 31, 41, 26).lineBetween(28, 38, 38, 34);
        g.fillStyle(ink).fillTriangle(48, 36, 39, 48, 57, 48).fillTriangle(39, 47, 57, 47, 48, 58);
        g.fillStyle(find).fillTriangle(48, 40, 43, 47, 53, 47).fillTriangle(43, 47, 53, 47, 48, 54);
      });
    }
    // Teiler: Raute mit drei Pfeilen. Kreuzung: zwei Bänder übereinander
    tex('b-teiler', TILE, TILE, (g) => {
      g.fillStyle(ink).fillRect(0, 2, TILE, TILE - 4).fillRect(2, 0, TILE - 4, TILE);
      g.fillStyle(COLORS.belt).fillRect(0, 5, TILE, TILE - 10).fillRect(5, 0, TILE - 10, TILE);
      g.fillStyle(0x6fd6ff).fillTriangle(24, 11, 24, 21, 30, 16).fillTriangle(11, 8, 21, 8, 16, 2).fillTriangle(11, 24, 21, 24, 16, 30).fillTriangle(8, 11, 8, 21, 2, 16);
    });
    tex('b-kreuzung', TILE, TILE, (g) => {
      g.fillStyle(ink).fillRect(2, 0, TILE - 4, TILE).fillStyle(COLORS.belt).fillRect(5, 0, TILE - 10, TILE);
      g.fillStyle(ink).fillRect(0, 3, TILE, TILE - 6).fillStyle(0x7a7096).fillRect(0, 7, TILE, TILE - 14);
      g.fillStyle(COLORS.beltArrow).fillRect(6, 15, 20, 2).fillRect(15, 0, 2, 4).fillRect(15, 28, 2, 4);
    });
    // Elektronikwerk: Chip mit Beinchen
    machine('b-elektronikwerk', 0x2f8f7a, (g) => {
      g.fillStyle(0xffe14d);
      for (const k of [20, 30, 40]) g.fillRect(k, 9, 4, 46).fillRect(9, k, 46, 4);
      g.fillStyle(ink).fillRoundedRect(15, 15, 34, 34, 4);
      g.fillStyle(0x7dffc8).fillRoundedRect(23, 23, 18, 18, 3);
    });
    // Legierungsofen: Tiegel gießt in eine Form
    machine('b-legierungsofen', 0x4a6fa5, (g) => {
      g.fillStyle(ink).fillTriangle(10, 12, 54, 12, 32, 48).fillRect(14, 8, 36, 10);
      g.fillStyle(0xffb020).fillRect(17, 11, 30, 6).fillTriangle(18, 18, 46, 18, 32, 38).fillRect(30, 34, 4, 14);
      g.fillStyle(ink).fillRoundedRect(12, 46, 40, 11, 3).fillStyle(0x9fdcf2).fillRoundedRect(15, 49, 34, 5, 2);
    });
    // Labor: Kolben mit Flüssigkeit
    machine('b-labor', 0xe8e2f4, (g) => {
      g.fillStyle(ink).fillRect(24, 8, 16, 20).fillTriangle(32, 14, 8, 55, 56, 55);
      g.fillStyle(0xffffff).fillRect(28, 11, 8, 18).fillTriangle(32, 23, 15, 51, 49, 51);
      g.fillStyle(0xb45cff).fillTriangle(32, 33, 20, 51, 44, 51).fillCircle(32, 26, 2.5);
    });
    // Handelsposten: Funkmast mit Wellen über einer Kiste
    machine('b-handelsposten', 0x3f8fb0, (g) => {
      g.fillStyle(ink).fillTriangle(32, 10, 20, 44, 44, 44).fillStyle(0xd9d9e8).fillTriangle(32, 18, 25, 41, 39, 41);
      g.fillStyle(ink).fillCircle(32, 14, 6).fillStyle(COLORS.visor).fillCircle(32, 14, 3.5);
      for (const [w, c] of [[6, ink], [3, 0xffffff]] as const) for (const r of [12, 19]) g.lineStyle(w, c).beginPath().arc(32, 14, r, -0.6, 0.6).strokePath().beginPath().arc(32, 14, r, Math.PI - 0.6, Math.PI + 0.6).strokePath();
      g.fillStyle(ink).fillRoundedRect(14, 40, 36, 17, 3).fillStyle(0xc98d4f).fillRoundedRect(17, 43, 30, 11, 2);
    });
    // Ausgabe: Lagerkiste mit Pfeil nach draußen
    machine('b-ausgabe', COLORS.storage, (g) => {
      g.fillStyle(ink).fillRoundedRect(10, 12, 44, 26, 4).fillStyle(0xc98d4f).fillRoundedRect(13, 15, 38, 20, 3);
      g.fillStyle(ink).fillRect(25, 26, 14, 18).fillTriangle(16, 40, 48, 40, 32, 59);
      g.fillStyle(COLORS.visor).fillRect(28, 29, 8, 14).fillTriangle(22, 43, 42, 43, 32, 54);
    });
    // Strom: gelbes Glühen unter der Maschine und kleiner Blitz
    tex('stromglow', 120, 120, (g) => {
      for (let r = 60; r > 28; r -= 4) g.fillStyle(COLORS.visor, 0.05 + (60 - r) * 0.006).fillCircle(60, 60, r);
    });
    tex('blitz', 20, 24, (g) => {
      g.fillStyle(ink).fillCircle(10, 12, 10);
      g.fillStyle(COLORS.visor);
      bolt(g, 5, 4, 0.68);
    });

    // Leuchtkern: weiches Glühen und kleiner Kristall
    tex('kernglow', 120, 120, (g) => {
      for (let r = 60; r > 28; r -= 4) g.fillStyle(0x7ff0ff, 0.05 + (60 - r) * 0.006).fillCircle(60, 60, r);
    });
    tex('kern', 16, 20, (g) => {
      g.fillStyle(ink).fillTriangle(8, 0, 0, 10, 16, 10).fillTriangle(0, 10, 16, 10, 8, 20);
      g.fillStyle(0x7ff0ff).fillTriangle(8, 3, 3, 10, 13, 10).fillTriangle(3, 10, 13, 10, 8, 17);
      g.fillStyle(0xffffff).fillRect(6, 7, 2, 3);
    });

    tex('glutkern', 18, 20, (g) => {
      g.fillStyle(ink).fillTriangle(9, 0, 0, 10, 18, 10).fillTriangle(0, 10, 18, 10, 9, 20);
      g.fillStyle(0xff7a2b).fillTriangle(9, 3, 3, 10, 15, 10).fillTriangle(3, 10, 15, 10, 9, 17);
      g.fillStyle(0xffe14d).fillRect(7, 7, 3, 4);
    });

    const item = (key: string, draw: (g: Phaser.GameObjects.Graphics) => void) => tex(key, 18, 18, draw);
    item('i-kohle', (g) => { g.fillStyle(ink).fillCircle(9, 9, 8.5); g.fillStyle(COLORS.coal).fillCircle(9, 9, 6.5); g.fillStyle(0x8a8aa0).fillCircle(7, 7, 1.5); });
    item('i-stahl', (g) => { g.fillStyle(ink).fillRoundedRect(1, 4, 16, 10, 3); g.fillStyle(COLORS.steel).fillRoundedRect(3, 6, 12, 6, 2); g.fillStyle(0xffffff).fillRect(4, 7, 6, 1.5); });
    item('i-eisenerz', (g) => { g.fillStyle(ink).fillCircle(9, 9, 8); g.fillStyle(COLORS.ironOre).fillCircle(9, 9, 6); });
    item('i-kupfererz', (g) => { g.fillStyle(ink).fillCircle(9, 9, 8); g.fillStyle(COLORS.copperOre).fillCircle(9, 9, 6); });
    item('i-eisenbarren', (g) => { g.fillStyle(ink).fillRoundedRect(1, 4, 16, 10, 3); g.fillStyle(0xd8d0e6).fillRoundedRect(3, 6, 12, 6, 2); });
    item('i-kupferbarren', (g) => { g.fillStyle(ink).fillRoundedRect(1, 4, 16, 10, 3); g.fillStyle(0xff9a4d).fillRoundedRect(3, 6, 12, 6, 2); });
    item('i-waffenteil', (g) => { g.fillStyle(ink).fillCircle(9, 9, 8.5); g.fillStyle(0xd9d9e8).fillCircle(9, 9, 6.5); g.fillStyle(ink).fillCircle(9, 9, 2.5); g.fillRect(8, 0, 2, 5).fillRect(8, 13, 2, 5).fillRect(0, 8, 5, 2).fillRect(13, 8, 5, 2); });
    item('i-leuchterz', (g) => { g.fillStyle(ink).fillTriangle(9, 0, 1, 12, 17, 12).fillTriangle(1, 10, 17, 10, 9, 18); g.fillStyle(0x7ff0ff).fillTriangle(9, 3, 4, 11, 14, 11).fillTriangle(4, 10, 14, 10, 9, 15); });
    item('i-glutstein', (g) => { g.fillStyle(ink).fillCircle(9, 9, 9); g.fillStyle(0xd93a10).fillCircle(9, 9, 6.5); g.fillStyle(0xffb03a).fillTriangle(5, 12, 10, 4, 13, 12); });
    // Hufeisenmagnet und Zahnrad
    item('i-magneterz', (g) => {
      for (const [w, c] of [[8, ink], [4, 0xe8443a]] as const) g.lineStyle(w, c).beginPath().arc(9, 8, 5, Math.PI, 0).strokePath().lineBetween(4, 7, 4, 15).lineBetween(14, 7, 14, 15);
      g.fillStyle(0xdfeaf0).fillRect(2, 12, 4, 4).fillRect(12, 12, 4, 4);
    });
    item('i-bauteil', (g) => cog(g, 9, 9, 8, 0x6fd6ff));
    // Bernsteintropfen
    item('i-bernstein', (g) => {
      g.fillStyle(ink).fillTriangle(9, 0, 2, 10, 16, 10).fillCircle(9, 11, 7);
      g.fillStyle(0xffb52e).fillTriangle(9, 4, 5, 10, 13, 10).fillCircle(9, 11, 4.8);
      g.fillStyle(0xfff0c2).fillCircle(7, 10, 1.6);
    });
    item('i-kristallerz', (g) => { g.fillStyle(ink).fillTriangle(9, 0, 1, 12, 17, 12).fillTriangle(1, 10, 17, 10, 9, 18); g.fillStyle(COLORS.ore).fillTriangle(9, 3, 4, 11, 14, 11); });

    const bar = (g: Phaser.GameObjects.Graphics, color: number) => { g.fillStyle(ink).fillRoundedRect(1, 4, 16, 10, 3); g.fillStyle(color).fillRoundedRect(3, 6, 12, 6, 2); };
    item('i-titanerz', (g) => { g.fillStyle(ink).fillCircle(9, 9, 8); g.fillStyle(COLORS.titanOre).fillCircle(9, 9, 6); });
    item('i-quarz', (g) => { g.fillStyle(ink).fillCircle(9, 9, 8); g.fillStyle(COLORS.quartz).fillCircle(9, 9, 6); });
    item('i-titanbarren', (g) => bar(g, 0x7fd6f0));
    item('i-glas', (g) => { g.fillStyle(ink).fillRect(2, 2, 14, 14); g.fillStyle(0xd8fbff).fillRect(4, 4, 10, 10); g.lineStyle(1.5, 0x6fb8cc).lineBetween(5, 11, 11, 5); });
    item('i-schaltkreis', (g) => { g.fillStyle(0xffe14d).fillRect(4, 0, 2, 18).fillRect(12, 0, 2, 18).fillRect(0, 4, 18, 2).fillRect(0, 12, 18, 2); g.fillStyle(ink).fillRect(2, 2, 14, 14); g.fillStyle(0x3fbf8f).fillRect(4, 4, 10, 10); });
    item('i-titanstahl', (g) => { bar(g, 0x4a7fc0); g.fillStyle(0xffffff).fillRect(4, 7, 7, 1.5); });

    this.scene.start('base');
  }
}
