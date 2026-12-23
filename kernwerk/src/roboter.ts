import { hatRoboter, maleRoboter } from './bilder3d';
import { GEBAEUDE } from './daten';
import type { Fabrik, Gebaeude } from './fabrik';
import { TAU } from './figuren';
import type { Stift } from './figuren';
import { BREITE, HOEHE, drin, feld } from './karte';

/** Kleine Wartungsroboter, die zwischen den Maschinen pendeln. Reine Zierde: Sie ändern nichts an der Fabrik und werden nicht gespeichert. */
interface Roboter { x: number; y: number; winkel: number; weg: [number, number][]; pause: number; spur: [number, number][]; arbeit: boolean }

const HOECHSTENS = 6, JE_MASCHINEN = 7, TEMPO = 0.9, SPUR = 90;
const NACHBARN = [[1, 0], [0, 1], [-1, 0], [0, -1]] as const;

export class Trupp {
  readonly alle: Roboter[] = [];
  private uhr = 0;
  constructor(private readonly f: Fabrik, private readonly felsen: ReadonlySet<number>, private readonly zufall: () => number = Math.random) {}

  /** Bänder dürfen überquert werden, kosten aber Umweg. */
  private preis(x: number, y: number): number {
    if (!drin(x, y) || this.f.gesperrt(x, y) || (this.felsen.has(feld(x, y)) && !this.f.belag.has(feld(x, y)))) return 0;
    const g = this.f.bei(x, y);
    return !g ? (this.f.karte.erz(x, y) ? 3 : 1) : g.typ === 'band' ? 8 : 0;
  }

  /** Kürzester Weg zu einem Feld neben der Maschine, höchstens 14 Felder weit. */
  private suche(sx: number, sy: number, ziel: Gebaeude): [number, number][] {
    const kosten = new Map([[feld(sx, sy), 0]]), her = new Map<number, number>(), s = GEBAEUDE[ziel.typ].groesse;
    const offen: [number, number][] = [[sx, sy]];
    const amZiel = (x: number, y: number) => !this.f.bei(x, y) && x >= ziel.x - 1 && x <= ziel.x + s && y >= ziel.y - 1 && y <= ziel.y + s && (x >= ziel.x && x < ziel.x + s || y >= ziel.y && y < ziel.y + s);
    let ende = -1, best = Infinity;
    for (let i = 0; i < offen.length && i < 4000; i++) {
      const [x, y] = offen[i], k = kosten.get(feld(x, y))!;
      if (k >= best) continue;
      if (amZiel(x, y)) { ende = feld(x, y); best = k; continue; }
      for (const [dx, dy] of NACHBARN) {
        const a = x + dx, b = y + dy, p = this.preis(a, b);
        if (!p || Math.abs(a - sx) > 14 || Math.abs(b - sy) > 14 || k + p >= (kosten.get(feld(a, b)) ?? Infinity)) continue;
        kosten.set(feld(a, b), k + p);
        her.set(feld(a, b), feld(x, y));
        offen.push([a, b]);
      }
    }
    const weg: [number, number][] = [];
    for (let n = ende; n >= 0 && n !== feld(sx, sy); n = her.get(n) ?? -1) weg.unshift([(n % BREITE) + 0.5, Math.floor(n / BREITE) + 0.55]);
    return weg;
  }

  private neu(): Roboter | null {
    const start = this.f.gebaeude.find((g) => g.typ === 'kapsel');
    if (!start) return null;
    const s = GEBAEUDE.kapsel.groesse;
    for (let r = 0; r < 4; r++) for (let x = start.x - 1 - r; x <= start.x + s + r; x++) for (let y = start.y + s + r; y >= start.y - 1 - r; y--)
      if (this.preis(x, y) === 1 && !this.alle.some((o) => Math.hypot(o.x - x - 0.5, o.y - y - 0.5) < 1)) return { x: x + 0.5, y: y + 0.55, winkel: 0, weg: [], pause: 1 + this.zufall() * 3, spur: [], arbeit: false };
    return null;
  }

  takt(uhr: number) {
    const dt = Math.min(0.1, Math.max(0, uhr - this.uhr));
    this.uhr = uhr;
    const maschinen = this.f.gebaeude.filter((g) => g.typ !== 'band' && g.typ !== 'tunnel'), soll = Math.min(HOECHSTENS, Math.floor(maschinen.length / JE_MASCHINEN));
    if (this.alle.length < soll) { const r = this.neu(); if (r) this.alle.push(r); } else if (this.alle.length > soll) this.alle.length = soll;
    for (const r of this.alle) {
      const a = Math.floor(r.x), b = Math.floor(r.y);
      // Wer plötzlich unter einer Maschine steht, fährt neu an der Kapsel los.
      if (!this.preis(a, b)) { const n = this.neu(); if (n) Object.assign(r, n); continue; }
      if (r.pause > 0) { r.pause -= dt; continue; }
      if (!r.weg.length) {
        const nah = maschinen.filter((g) => Math.hypot(g.x - r.x, g.y - r.y) < 13);
        if (nah.length) r.weg = this.suche(a, b, nah[Math.floor(this.zufall() * nah.length)]);
        r.arbeit = false;
        if (!r.weg.length) { r.pause = 2 + this.zufall() * 3; continue; }
      }
      const [zx, zy] = r.weg[0];
      if (!this.preis(Math.floor(zx), Math.floor(zy))) { r.weg = []; continue; }
      const w = Math.atan2(zy - r.y, zx - r.x);
      let d = ((w - r.winkel + Math.PI * 3) % TAU) - Math.PI;
      if (d < -Math.PI) d += TAU;
      r.winkel += Math.sign(d) * Math.min(Math.abs(d), dt * 4.5);
      if (Math.abs(d) > 0.5) continue;
      const l = Math.hypot(zx - r.x, zy - r.y), v = Math.min(l, TEMPO * dt);
      if (l > 0.001) { r.x += ((zx - r.x) / l) * v; r.y += ((zy - r.y) / l) * v; }
      const letzte = r.spur[r.spur.length - 1];
      if (!letzte || Math.hypot(letzte[0] - r.x, letzte[1] - r.y) > 0.12) { r.spur.push([r.x, r.y]); if (r.spur.length > SPUR) r.spur.shift(); }
      if (l - v < 0.02) { r.weg.shift(); if (!r.weg.length) { r.pause = 3 + this.zufall() * 5; r.arbeit = true; } }
    }
  }

  male(x: Stift) {
    if (!hatRoboter()) return;
    x.lineWidth = 0.035;
    for (const r of this.alle) for (let i = 1; i < r.spur.length; i++) {
      const [a, b] = r.spur[i - 1], [c, d] = r.spur[i], l = Math.hypot(c - a, d - b) || 1, nx = (-(d - b) / l) * 0.075, ny = ((c - a) / l) * 0.075;
      if (this.f.bei(Math.floor(c), Math.floor(d))) continue;
      x.strokeStyle = `rgba(30,16,40,${(0.2 * i) / r.spur.length})`;
      x.beginPath(); x.moveTo(a + nx, b + ny + 0.05); x.lineTo(c + nx, d + ny + 0.05); x.moveTo(a - nx, b - ny + 0.05); x.lineTo(c - nx, d - ny + 0.05); x.stroke();
    }
    for (const r of this.alle) maleRoboter(x, r.winkel, r.x, r.y);
  }

  /** Mitte und Radius der Lichtkegel für die Nacht. */
  lichter(): [number, number, number][] { return this.alle.map((r) => [r.x + Math.cos(r.winkel) * 0.55, r.y + Math.sin(r.winkel) * 0.5, 0.95]); }
}
