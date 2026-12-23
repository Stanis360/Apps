import type { IslandDef } from '../logic/islands';
import { FINE, FN } from './terrain';

/** Wasser über den sichtbaren Feldern. Wird klein gerechnet und weich vergrößert. */
export class Water {
  private canvas = document.createElement('canvas');
  private c = this.canvas.getContext('2d')!;
  private data: ImageData | null = null;

  draw(target: CanvasRenderingContext2D, fine: Float32Array, sea: number, nextSea: number, time: number,
    view: { x0: number; y0: number; x1: number; y1: number }, toX: (x: number) => number, toY: (y: number) => number, unit: number, look: IslandDef['look'], lava: number, loop = false) {
    const jungle = look === 'jungle', volcano = look === 'volcano';
    const cx = Math.floor(view.x0 * FINE) - 1, cy = Math.floor(view.y0 * FINE) - 1;
    const w = Math.ceil(view.x1 * FINE) + 2 - cx, h = Math.ceil(view.y1 * FINE) + 2 - cy;
    if (!this.data || this.data.width !== w || this.data.height !== h) {
      this.canvas.width = w;
      this.canvas.height = h;
      this.data = this.c.createImageData(w, h);
    }
    const px = this.data.data;
    for (let y = 0, i = 0; y < h; y++) {
      const wy = y + cy, sy = Math.sin(wy * 0.11 + time * 0.8), row = wy < 0 || wy >= FN ? -1 : wy * FN;
      for (let x = 0; x < w; x++, i += 4) {
        const wx = x + cx, col = loop ? ((wx % FN) + FN) % FN : wx;
        const ground = row < 0 || col < 0 || col >= FN ? -6 : fine[row + col];
        const wave = Math.sin(wx * 0.13 + time * 1.1 + sy * 1.6) * 0.5 + Math.sin(wx * 0.05 - wy * 0.09 - time * 0.7) * 0.5;
        const depth = sea - ground + wave * 0.055;
        const foam = Math.max(0, 1 - Math.abs(depth - 0.05) / 0.075);
        if (ground > lava - 0.12 && depth <= 0) {
          // Lava: träge fließende helle Adern, zum Rand hin dunkle Kruste.
          const vein = Math.sin(wx * 0.17 + Math.sin(wy * 0.13 + time * 0.35) * 2 + time * 0.25) * Math.sin(wy * 0.19 + Math.sin(wx * 0.11 - time * 0.3) * 2);
          const heat = Math.min(1, (ground - lava + 0.12) / 0.3) * (0.62 + 0.38 * Math.abs(vein));
          px[i] = 120 + 135 * heat; px[i + 1] = 24 + 175 * heat * heat; px[i + 2] = 22 + 62 * heat ** 4; px[i + 3] = 255 * Math.min(1, (ground - lava + 0.12) / 0.08);
          continue;
        }
        if (depth <= 0) {
          // Nasser Saum am Ufer und die gestrichelte Linie der nächsten Flut.
          const gap = nextSea - ground;
          if (foam > 0) { px[i] = 240; px[i + 1] = 253; px[i + 2] = 246; px[i + 3] = 235 * foam; }
          else if (depth > -0.12) { px[i] = 66; px[i + 1] = 74; px[i + 2] = 66; px[i + 3] = 70 * (1 + depth / 0.12); }
          else if (gap > -0.07 && gap < 0.07) { px[i] = 236; px[i + 1] = 252; px[i + 2] = 255; px[i + 3] = 215 * (1 - Math.abs(gap) / 0.07) * Math.max(0.12, Math.min(1, 0.7 + Math.sin((wx + wy) * 0.42) * 1.2)); }
          else px[i + 3] = 0;
          continue;
        }
        const t = Math.min(1, depth / 3.2), s = Math.sqrt(t);
        let r = 104 - 92 * s, g = 208 - 128 * s, b = 196 - 82 * s, a = 118 + 132 * Math.min(1, depth / 1.5);
        // Um die Dschungelinsel ist das Meer grüner und trüber.
        if (jungle) { r += 6 * (1 - s); g -= 14 - 20 * s; b -= 48 - 14 * s; }
        if (volcano) { r += 14; g -= 30 - 10 * s; b -= 8; }
        // Lange, weiche Wellenkämme, dazu Brandung, die aufs Ufer zuläuft.
        const crest = Math.sin(wy * 0.36 + Math.sin(wx * 0.09 + time * 0.5) * 1.8 - time * 0.9) * Math.sin(wx * 0.075 + wy * 0.045 + time * 0.35);
        const shine = Math.max(0, crest - 0.72) * 130;
        r += shine; g += shine; b += shine;
        const surf = depth < 0.8 ? Math.max(0, Math.sin(depth * 9 - time * 1.7 + wave) - 0.6) * 2.2 * (1 - depth / 0.8) : 0;
        const white = Math.min(1, foam + surf);
        r += (240 - r) * white; g += (253 - g) * white; b += (246 - b) * white; a += (235 - a) * white;
        px[i] = r; px[i + 1] = g; px[i + 2] = b; px[i + 3] = a;
      }
    }
    this.c.putImageData(this.data, 0, 0);
    target.imageSmoothingEnabled = true;
    target.drawImage(this.canvas, toX(cx / FINE), toY(cy / FINE), (w / FINE) * unit, (h / FINE) * unit);
  }
}
