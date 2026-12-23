import { boatOf, centerOf } from '../logic/actions';
import { MAP } from '../logic/balance';
import { clockAt, seaLevel } from '../logic/clock';
import { heightAt } from '../logic/island';
import { sinks } from '../logic/islands';
import type { Game, World } from '../logic/state';

const K = 4, SIZE = MAP * K;
const GROUND = {
  beach: [[1.9, '#ecd29a'], [5.4, '#7fae52'], [7.4, '#5c9650'], [99, '#a39a90']],
  jungle: [[1.8, '#d9c48e'], [5.4, '#3f8a4c'], [7.6, '#2f7345'], [99, '#5d7f5a']],
  glow: [[1.8, '#a99bb8'], [5.4, '#3b7d78'], [7.6, '#4a4f86'], [99, '#6a6390']],
  volcano: [[1.8, '#8d8180'], [5.4, '#6b5f63'], [8, '#544a52'], [99, '#463c46']],
} as const;

/** Karte der Insel (Taste K): Land, Wasser, die Linie der nächsten Flut und alles, was man schon kennt. */
export class IslandMap {
  private c: CanvasRenderingContext2D;
  private land = document.createElement('canvas');
  private drawnAt = NaN;
  private seed = NaN;
  constructor(private el: HTMLCanvasElement) {
    this.land.width = this.land.height = el.width = el.height = SIZE;
    this.c = el.getContext('2d')!;
  }
  get open() { return !this.el.hidden; }
  toggle(on = this.el.hidden) { this.el.hidden = !on; }

  private paint(w: World, sea: number, next: number) {
    const c = this.land.getContext('2d')!, img = c.createImageData(SIZE, SIZE), def = w.island.def;
    const rgb = (hex: string) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)), tones = GROUND[def.look].map(([h, col]) => [h, rgb(col)] as const);
    const h = new Float32Array(SIZE * SIZE);
    for (let y = 0; y < SIZE; y++) for (let x = 0; x < SIZE; x++) h[y * SIZE + x] = heightAt(w.island.heights, (x + 0.5) / K, (y + 0.5) / K);
    for (let i = 0; i < h.length; i++) {
      const v = h[i], x = i % SIZE, right = x < SIZE - 1 ? h[i + 1] : v, down = i + SIZE < h.length ? h[i + SIZE] : v;
      let col = v < sea ? rgb(v < sea - 1.6 ? '#155a72' : '#2c8c9c') : def.lava !== undefined && v >= def.lava ? rgb('#ff8a3c') : tones.find(([top]) => v < top)![1];
      // Leichtes Licht von links oben, dazu helle Linien am Ufer und an der nächsten Flut.
      if (v >= sea) { const l = 1 + Math.max(-0.16, Math.min(0.16, (v - right + v - down) * -0.9)); col = col.map((q) => q * l); }
      if ((v < sea) !== (right < sea) || (v < sea) !== (down < sea)) col = [234, 252, 244];
      else if (v > sea && ((v < next) !== (right < next) || (v < next) !== (down < next)) && (x + Math.floor(i / SIZE)) % 6 < 4) col = [255, 122, 92];
      img.data.set([col[0], col[1], col[2], 255], i * 4);
    }
    c.putImageData(img, 0, 0);
  }

  draw(g: Game, w: World) {
    if (this.el.hidden) return;
    const def = w.island.def, sea = seaLevel(def, g.time), day = clockAt(def, g.time).day, c = this.c;
    if (this.seed !== g.seed || !(Math.abs(sea - this.drawnAt) < 0.06)) {
      this.paint(w, sea, day < def.waves.length - 1 || !sinks(def) ? def.seaLevels[day + 1] : -99);
      this.drawnAt = sea;
      this.seed = g.seed;
    }
    c.drawImage(this.land, 0, 0);
    const dot = (x: number, y: number, r: number, col: string) => { c.beginPath(); c.arc(x * K, y * K, r, 0, 7); c.fillStyle = col; c.fill(); c.lineWidth = 2; c.strokeStyle = '#1d2630'; c.stroke(); };
    for (const o of g.objects) if (o.holds === 'parcel' || o.holds === 'treasure' || o.holds === 'luggage') dot(o.tx + 0.5, o.ty + 0.5, 4.5, '#ffd66e');
    for (const b of g.buildings) if (b.kind === 'fire' && !b.out) dot(b.tx + 0.5, b.ty + 0.5, 3.5, '#ff8a3c');
    for (const d of g.drops) if (d.item === 'wreck') dot(d.x, d.y, 4, '#ffe9a8');
    if (g.task && !g.task.done) g.task.spots.forEach((q, i) => { if (g.task!.kind !== 'race' || i >= g.task!.have) dot(q.x, q.y, 3.5, '#ff9db8'); });
    for (const s of g.shoals ?? []) if (s.left > 0) dot(s.x, s.y, 3.5, '#8ff0ff');
    for (const s of g.flotsam ?? []) dot(s.x, s.y, 3, '#d9a45c');
    if (g.taxi) dot(g.taxi.x, g.taxi.y, 5, '#ffc531');
    if (g.buoy) dot(g.buoy.x, g.buoy.y, 4, '#ff7a55');
    if (g.bottle) dot(g.bottle.x, g.bottle.y, 3.5, '#7fe0a0');
    if (g.treasure) {
      const x = g.treasure.x * K, y = g.treasure.y * K;
      for (const [w, col] of [[6, '#1d2630'], [3.4, '#ff5a3c']] as const) { c.lineWidth = w; c.strokeStyle = col; c.lineCap = 'round'; c.beginPath(); c.moveTo(x - 5, y - 5); c.lineTo(x + 5, y + 5); c.moveTo(x + 5, y - 5); c.lineTo(x - 5, y + 5); c.stroke(); }
    }
    for (const o of g.objects) if (o.sight && !o.shot) dot(o.tx + 0.5, o.ty + 0.5, 3, '#fff3d6');
    if (g.gull && !g.gull.tame) dot(g.gull.x, g.gull.y, 3.5, '#ffffff');
    if (g.trader && !g.trader.sold) dot(g.trader.x, g.trader.y, 5, '#2fa7a4');
    const tower = g.buildings.find((b) => b.kind === 'tower'), boat = boatOf(g);
    if (tower) dot(tower.tx + 1, tower.ty + 1, 6, '#e4573d');
    if (boat) {
      const m = centerOf(boat), x = m.x * K, y = m.y * K;
      c.beginPath(); c.moveTo(x - 9, y + 1); c.lineTo(x + 9, y + 1); c.lineTo(x + 5, y + 7); c.lineTo(x - 5, y + 7); c.closePath(); c.moveTo(x, y - 1); c.lineTo(x, y - 12); c.lineTo(x + 8, y - 1); c.closePath();
      c.lineWidth = 3; c.strokeStyle = '#1d2630'; c.stroke(); c.fillStyle = boat.leak ? '#ff7a55' : '#fff3d6'; c.fill();
    }
    const p = g.player, a = p.facing;
    c.beginPath(); c.moveTo((p.x + Math.cos(a) * 2.6) * K, (p.y + Math.sin(a) * 2.6) * K); c.lineTo((p.x + Math.cos(a + 0.8) * 1.4) * K, (p.y + Math.sin(a + 0.8) * 1.4) * K); c.lineTo((p.x + Math.cos(a - 0.8) * 1.4) * K, (p.y + Math.sin(a - 0.8) * 1.4) * K); c.closePath(); c.fillStyle = '#fff'; c.fill();
    dot(p.x, p.y, 5, '#ffffff');
  }
}
