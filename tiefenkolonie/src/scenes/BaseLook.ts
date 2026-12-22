import Phaser from 'phaser';
import type { BaseMap, OreKind } from '../logic/baseMap';
import { isBuildable, oreAt } from '../logic/baseMap';
import type { Building, Factory } from '../logic/factory';
import { TILE } from '../logic/cave';
import { BELT_FRAMES, oreLump } from '../gfx/machines';
import { css, hash } from '../gfx/paint';
import { contour, Terrain, THEMES } from '../gfx/terrain';

/** Schornstein je Maschine: Stelle im Bild, von der Rauch aufsteigt. */
const SMOKE: Record<string, [number, number, number]> = {
  schmelze: [47, 4, 0xb8b0c4], hochofen: [48, 3, 0x9a94a8], kessel: [13, 4, 0xe8e8f0], glutofen: [32, 12, 0xffa060], legierungsofen: [51, 4, 0xa8b8d0],
};
/** So lange gilt eine Maschine nach dem letzten Fortschritt als laufend (ms). */
const BUSY_MS = 700;

/** Alles, was in der Basis nur schön aussieht: Gelände, laufende Maschinen und Bänder, Rauch. */
export class BaseLook {
  private terrain: Terrain;
  private seen = new Map<number, { progress: number; at: number; smoke: number }>();
  private belt = 0;

  constructor(private scene: Phaser.Scene, map: BaseMap) {
    const { w, h, x0, y0 } = map;
    const grid = (kind: OreKind) => ({ w, h, x0, y0, solid: (x: number, y: number) => oreAt(map, x + x0, y + y0) === kind });
    const fields = (['eisen', 'kupfer', 'kohle', 'titan', 'quarz'] as const).map((kind) => ({ kind, path: contour(grid(kind), 5, true) }));
    this.terrain = new Terrain(scene, { w, h, x0, y0, solid: (x, y) => !isBuildable(map, x + x0, y + y0) }, THEMES.basis, {
      seed: 11,
      density: 0.035,
      bare: (x, y) => { const X = x + x0, Y = y + y0; return oreAt(map, X, Y) !== null || (Math.abs(X - 32) < 4 && Math.abs(Y - 20) < 4); },
      ground: (g, box) => {
        // zarte Feldecken als Hilfe beim Bauen
        g.fillStyle = css(0xe8fff0, 0.13);
        for (let y = box.y0; y <= box.y1; y++) for (let x = box.x0; x <= box.x1; x++) g.fillRect(x * TILE - 1, y * TILE - 1, 2, 2);
        for (const { path } of fields) {
          for (const [lw, a] of [[26, 0.12], [14, 0.2], [5, 0.3]]) { g.strokeStyle = css(0x2c2030, a); g.lineWidth = lw; g.stroke(path); }
          g.fillStyle = css(0x4a3a44, 0.88);
          g.fill(path);
        }
        for (let y = box.y0; y < box.y1; y++) for (let x = box.x0; x < box.x1; x++) {
          const o = oreAt(map, x, y);
          if (o) oreLump(g, (x + 0.5) * TILE, (y + 0.5) * TILE, o, [0, 1, 2, 3, 4].map((k) => hash(x, y, k + 40)));
        }
      },
    });
    scene.cameras.main.preRender();
    this.terrain.update(scene.cameras.main.worldView);
  }

  /** Nach dem Zurücksetzen der Fabrik. */
  reset() { this.seen.clear(); }

  update(delta: number, f: Factory, images: Map<number, Phaser.GameObjects.Image>) {
    const v = this.scene.cameras.main.worldView, now = this.scene.time.now;
    this.terrain.update(v);
    // Pfeile laufen so schnell wie die Teile darauf
    this.belt = (this.belt + ((delta / 100) * 2) / f.beltTicks) % 1;
    const beltFrame = Math.floor(this.belt * BELT_FRAMES), turn = Math.floor(now / 110) % 4;
    for (const b of f.all()) {
      const img = images.get(b.id);
      if (!img || img.x < v.x - 40 || img.x > v.right + 40 || img.y < v.y - 40 || img.y > v.bottom + 40) continue;
      if (b.kind === 'band') { img.setFrame(beltFrame, false, false); continue; }
      if (img.texture.frameTotal <= 2) continue;
      const on = this.busy(b, f, now);
      if (on) img.setFrame(turn, false, false);
      const s = SMOKE[b.kind], o = this.seen.get(b.id)!;
      if (!s || !on || (o.smoke -= delta) > 0) continue;
      o.smoke = 260 + hash(now, b.id) * 180;
      const p = this.scene.add.image(b.x * TILE + s[0], b.y * TILE + s[1], 'staub').setTint(s[2]).setDepth(4.5).setScale(0.3).setAlpha(0.6);
      this.scene.tweens.add({ targets: p, y: p.y - 34, x: p.x + 7 + hash(now, 3) * 9, scale: 1.15, alpha: 0, duration: 1500, ease: 'Sine.easeOut', onComplete: () => p.destroy() });
    }
  }

  /** Läuft die Maschine gerade? Erkennbar am Fortschritt; Kraftwerke am Dampf und am Brennstoff. */
  private busy(b: Building, f: Factory, now: number): boolean {
    let o = this.seen.get(b.id);
    if (!o) this.seen.set(b.id, (o = { progress: b.progress, at: -1e9, smoke: 0 }));
    if (b.progress !== o.progress) { o.progress = b.progress; o.at = now; }
    if (b.kind === 'generator') return f.steam.has(b);
    if (b.kind === 'kessel') return b.inBuf.length > 0;
    if (b.kind === 'glutofen') return b.fuel > 0;
    return now - o.at < BUSY_MS;
  }
}
