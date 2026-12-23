import { MAP } from '../logic/balance';
import type { IslandDef } from '../logic/islands';
import type { Building } from '../logic/state';
import type { Ctx } from './sprites';

/** Wo man oft läuft, entstehen Trampelpfade, und rund um jedes Bauwerk ist der Boden abgetreten. Nur Bild, kein Spielstand. */
const FINE = 2, SIZE = MAP * FINE, PX = 24, STEPS = [0.2, 0.5, 0.95];
const EARTH: Record<IslandDef['look'], [string, string, string]> = { beach: ['#b99a63', '#cbb07c', '#93774a'], jungle: ['#967648', '#ab8c5c', '#755a36'], volcano: ['#5a4b4c', '#6d5c5b', '#403436'], glow: ['#8d7f97', '#a496ac', '#6c5f78'] };
/** Ab dieser Höhe wächst etwas, das man platt treten kann. */
const GREEN: Record<IslandDef['look'], number> = { beach: 2, jungle: 1.75, volcano: 99, glow: 1.85 };

export class Worn {
  private much = new Float32Array(SIZE * SIZE);
  private stage = new Uint8Array(SIZE * SIZE);
  private map = document.createElement('canvas');
  private known = new Set<number>();
  private seed = 11;
  private washed = -1;
  constructor(private look: IslandDef['look'], private heightOf: (x: number, y: number) => number) { this.map.width = this.map.height = MAP * PX; }

  private rnd() { return (this.seed = (this.seed * 16807) % 2147483647) / 2147483647; }

  /** Ein Fleck mit ausgefranstem Rand, darauf ein paar Krümel. */
  private stamp(x: number, y: number, rx: number, ry: number) {
    const c = this.map.getContext('2d')!, [base, light, dark] = EARTH[this.look], n = 26, turn = this.rnd() * 6.283;
    c.save(); c.translate(x * PX, y * PX); c.scale(PX, PX);
    c.fillStyle = base; c.beginPath();
    for (let i = 0; i < n; i++) { const a = (i / n) * 6.283, r = 0.86 + Math.sin(a * 3 + turn) * 0.08 + (i % 2 ? 0.1 : -0.06) * this.rnd(); c.lineTo(Math.cos(a) * rx * r, Math.sin(a) * ry * r); }
    c.closePath(); c.fill();
    for (let i = 0; i < Math.ceil(rx * ry * 9); i++) {
      const a = this.rnd() * 6.283, d = Math.sqrt(this.rnd()) * 0.75;
      c.fillStyle = this.rnd() < 0.55 ? light : dark; c.beginPath(); c.ellipse(Math.cos(a) * rx * d, Math.sin(a) * ry * d, 0.05 + this.rnd() * 0.1, 0.035 + this.rnd() * 0.05, 0, 0, 7); c.fill();
    }
    c.restore();
  }

  /** seconds: so lange lief gerade jemand hier. Am Strand und im Wasser bleibt nichts zurück. */
  tread(x: number, y: number, seconds: number, sea: number) {
    const height = this.heightOf(x, y);
    if (height < GREEN[this.look] || height < sea + 0.1) return;
    const i = Math.floor(y * FINE) * SIZE + Math.floor(x * FINE);
    if (!(i >= 0 && i < this.much.length)) return;
    this.much[i] += seconds;
    while (this.stage[i] < STEPS.length && this.much[i] > STEPS[this.stage[i]]) {
      const r = 0.24 + this.stage[i]++ * 0.13;
      this.stamp((Math.floor(x * FINE) + 0.3 + this.rnd() * 0.4) / FINE, (Math.floor(y * FINE) + 0.3 + this.rnd() * 0.4) / FINE + 0.2, r, r * 0.8);
    }
  }

  /** Das steigende Meer spült die Spuren fort. */
  private wash(sea: number) {
    if (Math.abs(sea - this.washed) < 0.08) return;
    this.washed = sea;
    const c = this.map.getContext('2d')!, cell = PX / FINE;
    for (let j = 0; j < SIZE; j++) for (let i = 0; i < SIZE; i++) if (this.heightOf((i + 0.5) / FINE, (j + 0.5) / FINE) < sea + 0.06) { c.clearRect(i * cell, j * cell, cell, cell); this.much[j * SIZE + i] = this.stage[j * SIZE + i] = 0; }
  }

  draw(c: Ctx, buildings: Building[], view: { x0: number; y0: number; x1: number; y1: number }, X: (x: number) => number, Y: (y: number) => number, u: number, sea: number) {
    this.wash(sea);
    for (const b of buildings) if (b.kind !== 'puppet' && !this.known.has(b.id)) {
      this.known.add(b.id);
      if (this.heightOf(b.tx + 0.5, b.ty + 0.8) < sea + 0.1) continue;
      if (b.kind === 'boat') this.stamp(b.tx + 1.5, b.ty + 1.35, 2.05, 1.05);
      else if (b.kind === 'fire') this.stamp(b.tx + 0.5, b.ty + 0.65, 1.05, 0.72);
      else this.stamp(b.tx + 0.5, b.ty + 0.82, 0.78, 0.42);
    }
    const x0 = Math.max(0, view.x0), y0 = Math.max(0, view.y0), w = Math.min(MAP, view.x1) - x0, h = Math.min(MAP, view.y1) - y0;
    if (w <= 0 || h <= 0) return;
    c.globalAlpha = 0.72; c.drawImage(this.map, x0 * PX, y0 * PX, w * PX, h * PX, X(x0), Y(y0), w * u, h * u); c.globalAlpha = 1;
  }
}
