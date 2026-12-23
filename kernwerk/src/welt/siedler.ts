import { Matrix4 } from 'three';
import type { BufferGeometry } from 'three';
import type { Fabrik, Gebaeude } from '../fabrik';
import { NORD, SUED, dX } from '../karte';
import { wuerfel } from '../rauschen';
import { Former } from './former';
import type { Farbe } from './former';
import { stelle } from './kugel';
import type { Schar } from './schar';

type Hol = (name: string, form: () => BufferGeometry) => Schar;
const M = new Matrix4(), N = new Matrix4(), S = new Matrix4();
const ANZUG: Farbe = ['#f3efe6', 0.6, 0], STREIFEN: Farbe[] = [['#e0542c', 0.5, 0], ['#2f8fc4', 0.5, 0], ['#eba52a', 0.5, 0], ['#4d9a58', 0.5, 0]];
const bau = (form: (b: Former) => void) => () => { const b = new Former(true); form(b); return b.fertig().teile[0].geo; };
/** Rumpf mit Rucksack und Helm, Blick nach +x. Eine Einheit hoch, die Füße bei 0. */
const rumpf = (k: number) => bau((b) => {
  b.kasten(0, 0.42, 0, 0.2, 0.32, 0.28, ANZUG, { k: 0.05 }).kasten(0, 0.5, 0, 0.215, 0.07, 0.295, STREIFEN[k], { k: 0.01 }).kasten(-0.15, 0.44, 0, 0.13, 0.3, 0.24, STREIFEN[k], { k: 0.03 }).kugel(-0.15, 0.78, 0.08, 0.02, 'rotL');
  b.kugel(0, 0.87, 0, 0.145, ANZUG).kugel(0.05, 0.875, 0, 0.122, ['#e8a63a', 0.05, 0.9, 0.15], 0.85).kasten(0.02, 0.98, 0.1, 0.05, 0.035, 0.035, 'lampe', { k: 0 });
});
const glied = (l: number, r: number, k: number) => bau((b) => b.stab([0, 0, 0], [0, -l, 0], r, ANZUG, r * 0.85, 8).kasten(r * 0.35, -l - 0.05, 0, r * 2.8, 0.07, r * 2.1, k < 0 ? 'dunkel' : STREIFEN[k], { k: 0.015 }));

/** Ein Spaziergang: vom Eingang zu einem Ziel und zurück. */
interface Weg { runde: number; x: number; y: number }
/** Menschen aus den Wohnkuppeln, die draußen herumlaufen. */
export class Siedler {
  private readonly wege = new WeakMap<Gebaeude, Weg[]>();
  constructor(private readonly f: Fabrik, private readonly boden: (x: number, y: number) => number, private readonly schar: Hol) {}

  private frei(x: number, y: number): boolean {
    const a = Math.floor(x), b = Math.floor(y), f = this.f;
    return b >= NORD && b < SUED && !f.bei(a, b) && !f.gesperrt(a, b) && !f.berg(a, b) && !f.meteorBei(a, b);
  }
  /** Sucht ein Ziel, zu dem der Weg über freie Felder führt. */
  private suche(x: number, y: number, i: number, runde: number, z: number): Weg {
    for (let n = 0; n < 9; n++) {
      const w = (0.12 + wuerfel(i * 17 + n, runde, 141 + z) * 0.76) * Math.PI, l = 1.6 + wuerfel(i * 13 + n, runde, 142 + z) * 5.5, X = x + Math.cos(w) * l, Y = y + Math.sin(w) * l;
      let gut = true;
      for (let q = 0.25; q <= l && gut; q += 0.3) gut = this.frei(x + Math.cos(w) * q, y + Math.sin(w) * q);
      if (gut) return { runde, x: X, y: Y };
    }
    return { runde, x, y };
  }

  male(zeit: number, mitte: { x: number; d: number }): void {
    for (const g of this.f.gebaeude) {
      if (g.typ !== 'kuppel' || !g.menge || Math.abs(dX(g.x, mitte.x)) > 14 + mitte.d) continue;
      const wege = this.wege.get(g) ?? [], X = g.x + 1.5, Y = g.y + 3.08, z = g.x * 3 + g.y;
      this.wege.set(g, wege);
      for (let i = 0; i < Math.min(7, Math.floor(g.menge)); i++) {
        const dauer = 26 + i * 3.7, t = zeit + i * 11.3 + z, runde = Math.floor(t / dauer), a = t % dauer;
        if (wege[i]?.runde !== runde) wege[i] = this.suche(X, Y, i, runde, z);
        const w = wege[i], l = Math.hypot(w.x - X, w.y - Y), geht = l / 0.55, rast = dauer - 2 * geht - 2;
        if (l < 0.5 || a > dauer - 2) continue;
        const hin = a < geht, zurueck = a > geht + rast, q = hin ? a / geht : zurueck ? 1 - (a - geht - rast) / geht : 1, x = X + (w.x - X) * q, y = Y + (w.y - Y) * q;
        if (!this.frei(x, y)) continue;
        const laeuft = hin || zurueck, schritt = laeuft ? Math.sin(t * 7) : 0, winkt = !laeuft && Math.sin(t * 0.9 + i) > 0.3, richtung = Math.atan2(w.y - Y, w.x - X) + (zurueck ? Math.PI : laeuft ? 0 : Math.sin(t * 0.35) * 1.4), k = i % 4, s = 0.36;
        stelle(x, y, Math.max(0, this.boden(x, y)) + (laeuft ? Math.abs(Math.cos(t * 7)) * 0.018 : 0), M).multiply(S.makeRotationY(-richtung)).multiply(S.makeScale(s, s, s));
        this.schar(`siedler-${k}`, rumpf(k)).lege(M);
        const bein = this.schar('siedler-bein', glied(0.36, 0.062, -1)), arm = this.schar(`siedler-arm-${k}`, glied(0.26, 0.048, k));
        for (const e of [-1, 1]) {
          bein.lege(N.copy(M).multiply(S.makeTranslation(0, 0.44, e * 0.075)).multiply(S.makeRotationZ(schritt * e * 0.6)));
          arm.lege(N.copy(M).multiply(S.makeTranslation(0, 0.7, e * 0.18)).multiply(winkt && e > 0 ? S.makeRotationX(-2.5 + Math.sin(t * 8) * 0.35) : S.makeRotationX(-e * 0.18)).multiply(S.makeRotationZ(-schritt * e * 0.5)));
        }
      }
    }
  }
}

/** Frachtfähre, die Aufträge abholt. Bug nach +x, Mitte bei 0. */
export const faehre = (schar: Hol): Schar => schar('faehre', bau((b) => {
  b.kasten(0, -0.06, 0, 2, 0.5, 0.84, 'hell', { k: 0.14 }).kasten(-0.1, 0.02, 0, 1.5, 0.12, 0.88, 'rot', { k: 0.02 }).kasten(-0.2, 0.42, 0, 1.3, 0.16, 0.6, 'hellS', { k: 0.05 }).kasten(-0.05, -0.12, 0, 1.1, 0.1, 0.6, 'dunkel');
  b.dreh(0, 0, 0, [[0.36, 0], [0.32, 0.26], [0.2, 0.46], [0, 0.54]], 'hell', { rund: true, m: new Matrix4().makeTranslation(0.95, 0.16, 0).multiply(new Matrix4().makeRotationZ(-Math.PI / 2)) }).kugel(1.02, 0.32, 0, 0.24, 'glas', 0.7);
  for (const s of [-1, 1]) {
    b.kasten(-0.05, 0.12, s * 0.58, 1.7, 0.07, 0.34, 'stahlS', { k: 0.02 });
    for (const x of [-0.75, 0.65]) b.zyl(x, -0.16, s * 0.72, 0.15, 0.2, 0.44, 'hell').ring(x, 0.2, s * 0.72, 0.2, 0.03, 'rot').zyl(x, -0.18, s * 0.72, 0.12, 0.12, 0.03, 'blauH', { k: 0 });
    b.kasten(-0.88, 0.4, s * 0.3, 0.34, 0.5, 0.05, 'rot', { rz: 0.35, k: 0.015 }).kasten(-0.98, 0.88, s * 0.3, 0.1, 0.05, 0.06, 'rotL', { k: 0 });
    b.stab([-0.98, 0.18, s * 0.2], [-1.24, 0.18, s * 0.2], 0.12, 'dunkel', 0.16, 14).stab([-1.2, 0.18, s * 0.2], [-1.25, 0.18, s * 0.2], 0.12, 'blauH', 0.12, 14);
    for (let k = 0; k < 4; k++) b.kasten(-0.5 + k * 0.3, 0.26, s * 0.425, 0.12, 0.09, 0.02, 'fenster', { k: 0 });
  }
  b.kasten(0.1, -0.16, 0, 0.5, 0.05, 0.4, 'lampe', { k: 0 }).stab([-0.4, 0.55, 0], [-0.4, 0.95, 0], 0.014, 'stahl', 0.006, 5).kugel(-0.4, 0.95, 0, 0.022, 'rotL');
}));
