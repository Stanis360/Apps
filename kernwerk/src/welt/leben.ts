import { BufferGeometry, Color, Matrix4, Vector3 } from 'three';
import type { PlanetId } from '../daten';
import type { Fabrik } from '../fabrik';
import { BREITE, NORD, SUED, dX } from '../karte';
import { wuerfel } from '../rauschen';
import type { Dunst } from './effekte';
import { Former } from './former';
import type { Farbe } from './former';
import { punkt, stelle } from './kugel';
import type { Schar } from './schar';

const TAU = Math.PI * 2, M = new Matrix4(), N = new Matrix4(), S = new Matrix4(), v = new Vector3();
type Bewegung = 'flattern' | 'gleiten' | 'pulsen' | 'kreiseln';
interface Art { leib: (b: Former) => void; fluegel?: (b: Former) => void; wie: Bewegung; zahl: number; hoch: number; tempo: number; gross: number }

/** Ein Flügel nach +z, zugespitzt, mit Knick. Der zweite wird gespiegelt. */
const schwinge = (b: Former, lang: number, tief: number, f: Farbe, spitze: Farbe) => {
  b.dreh(0, 0, 0, [[tief, 0], [tief * 0.75, lang * 0.55]], f, { ecken: 10, rund: true, m: new Matrix4().makeRotationX(Math.PI / 2).multiply(new Matrix4().makeScale(1, 1, 0.12)) });
  b.dreh(0, 0, 0, [[tief * 0.75, 0], [tief * 0.45, lang * 0.3], [0.004, lang * 0.6]], spitze, { ecken: 10, rund: true, m: new Matrix4().makeTranslation(0, 0, lang * 0.55).multiply(new Matrix4().makeRotationX(Math.PI / 2 - 0.25)).multiply(new Matrix4().makeRotationZ(0.25)).multiply(new Matrix4().makeScale(1, 1, 0.12)) });
};
const vogel = (rumpf: Farbe, bauch: Farbe, schnabel: Farbe, hals = 0): Art['leib'] => (b) => {
  b.dreh(0, 0, 0, [[0.004, -0.2], [0.05, -0.08], [0.062, 0.04], [0.035, 0.15], [0.004, 0.18]], rumpf, { rund: true, ecken: 8, m: new Matrix4().makeRotationZ(-Math.PI / 2) }).kugel(0.02, -0.02, 0, 0.05, bauch, 0.8);
  if (hals) b.stab([0.13, 0.01, 0], [0.13 + hals, 0.05, 0], 0.018, rumpf, 0.014).stab([-0.12, 0, 0.015], [-0.36, -0.02, 0.015], 0.008, schnabel).stab([-0.12, 0, -0.015], [-0.36, -0.02, -0.015], 0.008, schnabel);
  b.kugel(0.17 + hals, 0.03 + hals * 0.2, 0, 0.038, rumpf).stab([0.19 + hals, 0.028 + hals * 0.2, 0], [0.26 + hals, 0.012 + hals * 0.1, 0], 0.014, schnabel, 0.002);
  b.kasten(-0.21, 0, 0, 0.12, 0.012, 0.1, bauch, { k: 0 });
};
const TIERE: Record<PlanetId, Art> = {
  eis: { leib: vogel(['#f7fbff', 0.7, 0], ['#d3e2ee', 0.7, 0], ['#f2a33a', 0.6, 0]), fluegel: (b) => schwinge(b, 0.42, 0.09, ['#f7fbff', 0.7, 0], ['#5b7087', 0.7, 0]), wie: 'flattern', zahl: 9, hoch: 2.6, tempo: 1, gross: 1 },
  lava: { leib: (b) => { b.kugel(0, 0, 0, 0.045, ['#3a2020', 0.6, 0]).kugel(-0.07, 0, 0, 0.05, ['#ff7a22', 0.4, 0, 3.4]); }, fluegel: (b) => schwinge(b, 0.2, 0.09, ['#ff9a3c', 0.5, 0, 1.6], ['#ffd27a', 0.5, 0, 2.4]), wie: 'flattern', zahl: 12, hoch: 1.3, tempo: 0.8, gross: 0.8 },
  wueste: { leib: (b) => { b.dreh(0, 0, 0, [[0.004, -0.3], [0.05, -0.1], [0.08, 0.06], [0.05, 0.2], [0.004, 0.24]], ['#c98d55', 0.7, 0], { rund: true, ecken: 8, m: new Matrix4().makeRotationZ(-Math.PI / 2) }).stab([-0.25, 0, 0], [-0.75, 0.03, 0], 0.014, ['#8a5a36', 0.7, 0], 0.003); for (const s of [-1, 1]) b.kugel(0.17, 0.035, s * 0.05, 0.02, ['#5fe0d0', 0.2, 0, 1.4]); }, fluegel: (b) => schwinge(b, 0.46, 0.2, ['#c98d55', 0.7, 0], ['#8a5a36', 0.7, 0]), wie: 'gleiten', zahl: 5, hoch: 2.1, tempo: 0.7, gross: 1.15 },
  salz: { leib: vogel(['#ff9fb4', 0.7, 0], ['#ffc4d0', 0.7, 0], ['#6b3a4a', 0.6, 0], 0.17), fluegel: (b) => schwinge(b, 0.42, 0.1, ['#ff8ba6', 0.7, 0], ['#4b2a38', 0.7, 0]), wie: 'flattern', zahl: 11, hoch: 2.8, tempo: 1, gross: 1.05 },
  pilz: { leib: (b) => { b.kuppel(0, 0, 0, 0.2, ['#7dffd0', 0.2, 0, 0.35], 0.8).kuppel(0, 0.01, 0, 0.11, ['#e9fff6', 0.2, 0, 1.1], 0.9); for (let k = 0; k < 7; k++) { const a = (k / 7) * TAU, r = 0.13; b.rohr([[Math.cos(a) * r, 0, Math.sin(a) * r], [Math.cos(a + 0.4) * r * 1.2, -0.17, Math.sin(a + 0.4) * r * 1.2], [Math.cos(a) * r * 0.7, -0.36 - (k % 3) * 0.08, Math.sin(a) * r * 0.7]], 0.01, ['#a9ffe6', 0.3, 0, 0.6]); } }, wie: 'pulsen', zahl: 8, hoch: 1.6, tempo: 0.28, gross: 1.2 },
  kristall: { leib: (b) => { b.kristall([0, -0.2, 0], [0, 0.22, 0], 0.075, ['#e6b8ff', 0.08, 0.1, 0.5]).kristall([0.1, -0.08, 0.05], [0.13, 0.12, 0.07], 0.03, ['#8ff0ff', 0.08, 0.1, 0.9]).kristall([-0.09, -0.1, -0.06], [-0.13, 0.08, -0.08], 0.03, ['#ff9ae0', 0.08, 0.1, 0.9]); }, wie: 'kreiseln', zahl: 9, hoch: 1.8, tempo: 0.35, gross: 1.1 },
  sturm: { leib: (b) => { b.dreh(0, 0, 0, [[0.004, -0.34], [0.06, -0.1], [0.09, 0.08], [0.004, 0.27]], ['#2c3a46', 0.4, 0.2], { rund: true, ecken: 8, m: new Matrix4().makeRotationZ(-Math.PI / 2) }).stab([-0.28, 0, 0], [-0.8, 0.02, 0], 0.012, ['#7ad0ff', 0.3, 0, 2.6], 0.003); }, fluegel: (b) => { schwinge(b, 0.6, 0.18, ['#2c3a46', 0.4, 0.2], ['#1b242d', 0.4, 0.2]); b.stab([0.02, 0.02, 0.05], [-0.02, 0.02, 0.6], 0.009, ['#7ad0ff', 0.3, 0, 2.6], 0.003); }, wie: 'gleiten', zahl: 4, hoch: 3, tempo: 1.1, gross: 1.35 },
  ruinen: { leib: (b) => { b.kugel(0, 0, 0, 0.075, ['#6ff5df', 0.2, 0, 2.6]).ring(0, 0, 0, 0.16, 0.018, ['#b89a6a', 0.4, 0.7]).ring(0, 0, 0, 0.2, 0.014, ['#8f7750', 0.4, 0.7], { rx: 1.1 }); for (let k = 0; k < 4; k++) b.kasten(Math.cos(k * 1.571) * 0.24, -0.04, Math.sin(k * 1.571) * 0.24, 0.07, 0.08, 0.05, ['#d8c39a', 0.7, 0], { ry: -k * 1.571, k: 0.008 }); }, wie: 'kreiseln', zahl: 5, hoch: 2, tempo: 0.45, gross: 1 },
};

/** Was auf einem Planeten von selbst geschieht: Farbe, Größe, wie viele Orte. */
const SCHAUSPIEL: Record<PlanetId, { art: 'geysir' | 'fontaene' | 'wirbel' | 'lichter' | 'schwaden'; ton: string; anteil: number }> = {
  eis: { art: 'geysir', ton: '#f2f8ff', anteil: 0.004 }, lava: { art: 'fontaene', ton: '#ff7a22', anteil: 0.03 }, wueste: { art: 'wirbel', ton: '#f6dcb0', anteil: 0.0016 }, salz: { art: 'wirbel', ton: '#fff0ec', anteil: 0.0012 },
  pilz: { art: 'lichter', ton: '#8dffc0', anteil: 0.007 }, kristall: { art: 'lichter', ton: '#d9a0ff', anteil: 0.006 }, sturm: { art: 'schwaden', ton: '#93a6b4', anteil: 0.007 }, ruinen: { art: 'lichter', ton: '#6ff5df', anteil: 0.005 },
};
const HEISS = new Color('#ffc766');

/** Tiere, Geysire, Staubteufel und Lichter: alles, was lebt, ohne dass man etwas baut. */
export class Leben {
  private readonly orte: { x: number; y: number; w: number }[] = [];
  private readonly schwaerme: { x: number; y: number; w: number; h: Float32Array }[] = [];
  private readonly ton: Color;
  private readonly formen: BufferGeometry[];
  constructor(private readonly f: Fabrik, private readonly boden: (x: number, y: number) => number, private readonly schar: (name: string, form: () => BufferGeometry) => Schar) {
    const s = SCHAUSPIEL[f.id], k = f.karte, a = TIERE[f.id];
    this.ton = new Color(s.ton);
    for (let y = NORD + 2; y < SUED - 2; y++) for (let x = 0; x < BREITE; x++) {
      if (wuerfel(x, y, 91) >= s.anteil || k.berg(x, y)) continue;
      const d = k.abstand(x, y);
      if (s.art === 'fontaene' ? d < 0.45 : d > 1.5 && !k.erz(x, y)) this.orte.push({ x: x + 0.5, y: y + 0.5, w: wuerfel(x, y, 92) });
    }
    for (let i = 0; i < 22; i++) this.schwaerme.push({ x: (i + wuerfel(i, 3, 93) * 0.8) * (BREITE / 22), y: NORD + 10 + wuerfel(i, 5, 93) * (SUED - NORD - 20), w: wuerfel(i, 7, 93), h: new Float32Array(a.zahl).fill(-1) });
    const bau = (n: (b: Former) => void) => { const b = new Former(true); n(b); return b.fertig().teile[0].geo; };
    this.formen = [bau(a.leib), ...(a.fluegel ? [bau(a.fluegel)] : [])];
  }

  male(zeit: number, dt: number, mitte: { x: number; y: number; d: number }, dunst: Dunst, glut: number): void {
    // Ganz nah am Boden flögen die Tiere sonst mitten durchs Bild.
    if (mitte.d < 75 && mitte.d > 8.5) this.fliegt(zeit, dt, mitte);
    if (mitte.d < 80) this.geschieht(zeit, mitte, dunst, glut);
  }

  private fliegt(zeit: number, dt: number, mitte: { x: number; d: number }): void {
    const a = TIERE[this.f.id], leib = this.schar('tier-leib', () => this.formen[0]), fl = a.fluegel && this.schar('tier-fluegel', () => this.formen[1]);
    for (const s of this.schwaerme) {
      const richtung = s.w > 0.5 ? 1 : -1, zug = richtung * a.tempo * 0.35, X = s.x + zug * zeit;
      if (Math.abs(dX(X, mitte.x)) > 24 + mitte.d) continue;
      for (let i = 0; i < a.zahl; i++) {
        const z = wuerfel(i, Math.floor(s.w * 999), 94), r = 2.2 + z * 3.4 + Math.sin(zeit * 0.13 + i) * 0.8, w = (richtung * a.tempo) / (r * 0.8), q = zeit * w + (i / a.zahl) * (a.wie === 'flattern' ? 2.6 : TAU) + s.w * 9;
        const x = X + Math.cos(q) * r, y = Math.min(SUED - 2, Math.max(NORD + 2, s.y + Math.sin(zeit * 0.05 + s.w * 20) * 6 + Math.sin(q) * r * 0.75));
        const ziel = Math.max(0, this.boden(x, y)) + a.hoch * (0.8 + z * 0.5);
        s.h[i] = s.h[i] < 0 ? ziel : s.h[i] + (ziel - s.h[i]) * Math.min(1, dt * 1.4);
        stelle(x, y, s.h[i] + Math.sin(zeit * 1.1 + i * 2) * 0.12, M);
        const g = a.gross * (0.8 + z * 0.4);
        if (a.wie === 'pulsen') { const p = Math.sin(zeit * 2.2 + i * 1.7); M.multiply(S.makeRotationY(i)).multiply(S.makeRotationZ(0.16 * Math.sin(zeit * 0.7 + i))).multiply(S.makeScale(g * (1 + p * 0.12), g * (1 - p * 0.14), g * (1 + p * 0.12))); leib.lege(M); continue; }
        if (a.wie === 'kreiseln') { M.multiply(S.makeRotationY(zeit * (0.6 + z) + i)).multiply(S.makeRotationZ(0.25 * Math.sin(zeit * 0.9 + i * 2))).multiply(S.makeScale(g, g, g)); leib.lege(M); continue; }
        M.multiply(S.makeRotationY(-Math.atan2(Math.cos(q) * r * w * 0.75, zug - Math.sin(q) * r * w))).multiply(S.makeRotationX(richtung * 0.3)).multiply(S.makeScale(g, g, g));
        leib.lege(M);
        // Vögel schlagen ein paar Mal und gleiten dann.
        const takt = a.wie === 'gleiten' ? 1.7 : 7, kraft = a.wie === 'gleiten' ? 0.32 : 0.12 + 0.55 * Math.min(1, Math.max(0, Math.sin(zeit * 0.8 + i * 1.3) * 2 + 0.9)), schlag = 0.12 + Math.sin(zeit * takt + i * 1.9) * kraft;
        fl!.lege(N.copy(M).multiply(S.makeRotationX(-schlag)));
        fl!.lege(N.copy(M).multiply(S.makeRotationX(schlag)).multiply(S.makeRotationZ(Math.PI)).multiply(S.makeRotationY(Math.PI)));
      }
    }
  }

  private geschieht(zeit: number, mitte: { x: number; y: number; d: number }, dunst: Dunst, glut: number): void {
    const { art } = SCHAUSPIEL[this.f.id], weit = 16 + mitte.d * 0.8, { ton, f } = this;
    for (const o of this.orte) {
      if (Math.abs(dX(o.x, mitte.x)) > weit) continue;
      if (art !== 'wirbel' && f.bei(Math.floor(o.x), Math.floor(o.y))) continue;
      const t = zeit + o.w * 60;
      if (art === 'geysir') {
        const lang = 9 + o.w * 7, q = t % lang;
        this.schar('geysir', () => { const b = new Former(true); b.dreh(0, -0.05, 0, [[0.42, 0], [0.24, 0.13], [0.15, 0.2], [0.1, 0.2], [0.08, 0.05]], ['#dff0fb', 0.4, 0], { ecken: 11 }).zyl(0, 0.09, 0, 0.09, 0.09, 0.01, ['#4fb6e6', 0.1, 0, 0.6]); return b.fertig().teile[0].geo; }).lege(stelle(o.x, o.y, 0, M));
        if (q > 4.6) { for (let i = 0; i < 2; i++) { const p = (t * 0.5 + i / 2) % 1; punkt(o.x + p * 0.2, o.y, 0.2 + p * 0.7, v); dunst.lege(v, 0.1 + p * 0.2, ton, 0.16 * (1 - p), false, i * 0.4 + o.w); } continue; }
        for (let i = 0; i < 38; i++) {
          const los = i * 0.07, p = (q - los) / 2.1;
          if (p < 0 || p > 1) continue;
          const w = wuerfel(i, Math.floor(t / lang), 95) * TAU, h = 4.6 * (p * 1.9 - p * p * 1.15) * Math.min(1, 1.4 - los * 0.3), r = p * p * 0.75;
          punkt(o.x + Math.cos(w) * r + p * p * 0.5, o.y + Math.sin(w) * r, 0.15 + h, v);
          dunst.lege(v, 0.24 + p * 0.85, ton, 0.85 * (1 - p) ** 0.9 * Math.min(1, p * 12), false, i * 0.13);
        }
      } else if (art === 'fontaene') {
        if (glut < 0.3) continue;
        const lang = 4 + o.w * 8, q = t % lang, wurf = Math.floor(t / lang);
        if (q > 2) continue;
        for (let i = 0; i < 40; i++) {
          const los = wuerfel(i, wurf, 96) * 0.7, a = q - los;
          if (a < 0 || a > 1.6) continue;
          const w = wuerfel(i, wurf, 97) * TAU, s = 0.25 + wuerfel(i, wurf, 98) * 0.6, h = a * (3.6 + s * 3.2) - a * a * 3.4;
          if (h < -0.1) continue;
          punkt(o.x + Math.cos(w) * s * a, o.y + Math.sin(w) * s * a, h, v);
          dunst.lege(v, 0.09 + (i % 4) * 0.035, i % 3 ? ton : HEISS, (1 - a / 1.7) * glut * 1.6, true, i * 0.1);
        }
        if (q > 0.3) for (let i = 0; i < 4; i++) { const p = (q - 0.3) / 1.7; punkt(o.x + (i - 1.5) * 0.12 + p * 0.4, o.y, 0.5 + p * (1.6 + i * 0.3), v); dunst.lege(v, 0.4 + p * 0.9, RUSS, 0.55 * (1 - p), false, i * 0.3 + o.w); }
      } else if (art === 'wirbel') {
        // Staubteufel ziehen Schleifen über das Land und tanzen dabei.
        const x = o.x + Math.sin(t * 0.11) * 7, y = Math.min(SUED - 2, Math.max(NORD + 2, o.y + Math.cos(t * 0.083) * 5)), kraft = Math.min(1, Math.max(0, Math.sin(t * 0.16) * 2.2 + 0.5)), h0 = this.boden(x, y);
        if (kraft <= 0 || f.karte.abstandBei(x, y) < 1.2) continue;
        for (let i = 0; i < 34; i++) { const p = (t * 0.33 + i / 34) % 1, w = t * 5 + i * 2.4 + p * 7, r = 0.1 + p ** 1.4 * 1.05; punkt(x + Math.cos(w) * r + Math.sin(t * 0.9 + p * 3) * p * 0.4, y + Math.sin(w) * r, h0 + 0.05 + p * 4.2, v); dunst.lege(v, 0.24 + p * 0.5, ton, 0.5 * kraft * (1 - p) * Math.min(1, p * 8 + 0.3), false, i * 0.21); }
      } else if (art === 'lichter') {
        for (let i = 0; i < 7; i++) { const p = (t * 0.13 + i / 7) % 1, w = t * 0.7 + i * 2.1; punkt(o.x + Math.cos(w) * (0.35 + p * 0.5), o.y + Math.sin(w) * (0.35 + p * 0.5), 0.1 + p * 2.1, v); dunst.lege(v, 0.13 + 0.05 * Math.sin(t * 3 + i * 2), ton, Math.sin(p * Math.PI) * 0.85, true, i * 0.1); }
      } else for (let i = 0; i < 4; i++) { const p = (t * 0.045 + i / 4) % 1; punkt(o.x + (p - 0.5) * 9, o.y + Math.sin(i * 2 + o.w * 9) * 2.2 + p * 1.6, 0.35 + Math.sin(p * 5 + i) * 0.12, v); dunst.lege(v, 1.1 + (i % 2) * 0.5, ton, Math.sin(p * Math.PI) * 0.15, false, i * 0.27 + o.w); }
    }
  }
  dispose(): void { for (const g of this.formen) g.dispose(); }
}
const RUSS = new Color('#4a3a3c');
