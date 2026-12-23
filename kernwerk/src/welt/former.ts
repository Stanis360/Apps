import { BufferAttribute, BufferGeometry, CatmullRomCurve3, Color, Euler, IcosahedronGeometry, Matrix4, Quaternion, TorusGeometry, TubeGeometry, Vector3 } from 'three';
import type { Gebaeude } from '../fabrik';

/** Farbe, Rauheit, Metall, Leuchten, Art (0 fest, 1 Förderband, 2 Lampe: leuchtet vor allem nachts). */
type Lack = readonly [string, number, number, number?, number?];
export const LACK = {
  hell: ['#efe4d0', 0.42, 0.05], hellS: ['#cdbfa6', 0.5, 0.05], rot: ['#d3401f', 0.38, 0.1], rotS: ['#96301a', 0.45, 0.1], dunkel: ['#463a4b', 0.5, 0.35], tief: ['#29202e', 0.6, 0.3],
  stahl: ['#b4aebb', 0.3, 0.9], stahlS: ['#78717f', 0.4, 0.85], gold: ['#eea827', 0.32, 0.45], kupfer: ['#cf7440', 0.3, 0.9], gummi: ['#3d3442', 0.92, 0], loch: ['#0d090f', 1, 0],
  glas: ['#1f3f52', 0.06, 0.4], solar: ['#1c3f78', 0.12, 0.6], spiegel: ['#dcecf5', 0.04, 1], beton: ['#a9a59c', 0.92, 0], holzS: ['#8a5c42', 0.8, 0], gruen: ['#2f5a46', 0.5, 0.1],
  glut: ['#ff6a1c', 0.6, 0, 3.4], glutH: ['#ffc452', 0.6, 0, 3.6], lampe: ['#ffd37a', 0.4, 0, 4, 2], fenster: ['#ffcf86', 0.25, 0, 1.7, 2], blau: ['#7fe4ff', 0.3, 0, 2.6], blauH: ['#d6f7ff', 0.3, 0, 3], gruenL: ['#7dff8a', 0.3, 0, 2.2], rotL: ['#ff4a2a', 0.3, 0, 3], lila: ['#d49bff', 0.3, 0, 1.2],
  band: ['#4c4152', 0.8, 0.05, 0, 1],
} as const satisfies Record<string, Lack>;
export type LackName = keyof typeof LACK;
export type Farbe = LackName | Lack;

/** Bewegt ein Teil. Liefert es false, ist das Teil gerade nicht da. t ist die Uhr der Maschine. */
export type Gelenk = (m: Matrix4, t: number, g?: Partial<Gebaeude>) => unknown;
export interface Teil { geo: BufferGeometry; gelenk?: Gelenk; /** Durchsichtiges Glas. */ glas?: boolean }

const farbe = new Color(), q = new Quaternion(), M = new Matrix4(), E = new Euler();
const V = (a: readonly number[]) => new Vector3(a[0], a[1], a[2]);

/** Setzt Formen aus einfachen Körpern zusammen und verschmilzt sie. fein: Zahl der Ecken und kleine Teile. */
export class Former {
  private p: number[] = [];
  private n: number[] = [];
  private c: number[] = [];
  private m: number[] = [];
  private u: number[] = [];
  readonly teile: Teil[] = [];
  /** Unter Glas: Hier setzt sich weder Schnee noch Asche ab. */
  drinnen = false;
  constructor(readonly fein: boolean) {}
  private get eck(): number { return this.fein ? 24 : 8; }

  private ecke(p: Vector3, n: Vector3, u = 0, v = 0): void { this.p.push(p.x, p.y, p.z); this.n.push(n.x, n.y, n.z); this.u.push(u, v); }
  private faerbe(f: Farbe): void {
    const [c, r, m, g = 0, a = 0] = typeof f === 'string' ? LACK[f] as Lack : f;
    farbe.set(c);
    for (let i = this.c.length / 3; i < this.p.length / 3; i++) { this.c.push(farbe.r, farbe.g, farbe.b); this.m.push(r, m, g, a || (this.drinnen ? 2 : 0)); }
  }
  /** Fremde Geometrie übernehmen. */
  nimm(g: BufferGeometry, f: Farbe, m?: Matrix4): this {
    const h = g.index ? g.toNonIndexed() : g;
    if (m) h.applyMatrix4(m);
    const p = h.attributes.position, n = h.attributes.normal, u = h.attributes.uv;
    for (let i = 0; i < p.count; i++) { this.p.push(p.getX(i), p.getY(i), p.getZ(i)); this.n.push(n.getX(i), n.getY(i), n.getZ(i)); this.u.push(u ? u.getX(i) : 0, u ? u.getY(i) : 0); }
    const c = h.attributes.color, a = h.attributes.aMat;
    // Stücke aus einem anderen Former behalten ihre Farben.
    if (c && a) { this.c.push(...(c.array as Float32Array)); this.m.push(...(a.array as Float32Array)); }
    else this.faerbe(f);
    return this;
  }
  /** Quader mit gebrochenen Kanten: Mitte unten bei (x, y, z). */
  kasten(x: number, y: number, z: number, b: number, h: number, t: number, f: Farbe, o: { k?: number; rx?: number; ry?: number; rz?: number } = {}): this {
    const k = this.fein ? Math.min(o.k ?? 0.025, b / 3, h / 3, t / 3) : 0, g = [b / 2, h / 2, t / 2], dreh = o.rx || o.ry || o.rz;
    M.compose(new Vector3(x, y + h / 2, z), dreh ? q.setFromEuler(E.set(o.rx ?? 0, o.ry ?? 0, o.rz ?? 0)) : q.identity(), new Vector3(1, 1, 1));
    const flaeche = (pk: number[][], n: number[]) => {
      const N = V(n).normalize(), P = pk.map(V), w = P[1].clone().sub(P[0]).cross(P[2].clone().sub(P[0])).dot(N) < 0;
      for (let i = 1; i < P.length - 1; i++) for (const j of w ? [0, i + 1, i] : [0, i, i + 1]) this.ecke(P[j].clone().applyMatrix4(M), N.clone().transformDirection(M));
    };
    for (let a = 0; a < 3; a++) for (const s of [1, -1]) {
      const [i, j] = [(a + 1) % 3, (a + 2) % 3], n = [0, 0, 0], mach = (u: number, v: number) => { const r = [0, 0, 0]; r[a] = s * g[a]; r[i] = u * (g[i] - k); r[j] = v * (g[j] - k); return r; };
      n[a] = s;
      flaeche([mach(-1, -1), mach(1, -1), mach(1, 1), mach(-1, 1)], n);
      if (!k) continue;
      for (const w of [1, -1]) { // Kante zwischen Fläche a und Fläche i
        const e = (v: number, innen: boolean) => { const r = [0, 0, 0]; r[a] = s * (innen ? g[a] : g[a] - k); r[i] = w * (innen ? g[i] - k : g[i]); r[j] = v * (g[j] - k); return r; }, m = [0, 0, 0];
        m[a] = s; m[i] = w;
        flaeche([e(-1, true), e(1, true), e(1, false), e(-1, false)], m);
      }
    }
    if (k) for (const a of [1, -1]) for (const c of [1, -1]) for (const d of [1, -1]) flaeche([[a * g[0], c * (g[1] - k), d * (g[2] - k)], [a * (g[0] - k), c * g[1], d * (g[2] - k)], [a * (g[0] - k), c * (g[1] - k), d * g[2]]], [a, c, d]);
    this.faerbe(f);
    return this;
  }
  /** Drehkörper um die Hochachse. profil: [Radius, Höhe] von unten nach oben. */
  dreh(x: number, y: number, z: number, profil: [number, number][], f: Farbe, o: { rund?: boolean; ecken?: number; m?: Matrix4; start?: number } = {}): this {
    const s = o.ecken ?? this.eck, ns: Vector3[] = [];
    for (let i = 0; i < profil.length - 1; i++) { const [r0, h0] = profil[i], [r1, h1] = profil[i + 1]; ns.push(new Vector3(h1 - h0, r0 - r1, 0).normalize()); }
    const flach = o.ecken !== undefined && o.ecken <= 8;
    for (let i = 0; i < profil.length - 1; i++) {
      const [r0, h0] = profil[i], [r1, h1] = profil[i + 1], a = o.rund && i ? ns[i].clone().add(ns[i - 1]).normalize() : ns[i], b = o.rund && i < ns.length - 1 ? ns[i].clone().add(ns[i + 1]).normalize() : ns[i];
      for (let k = 0; k < s; k++) {
        const w = (o.start ?? 0) + (k / s) * Math.PI * 2, v = w + (Math.PI * 2) / s, m = (w + v) / 2;
        const p = (r: number, h: number, w: number) => { const q = new Vector3(x + r * Math.cos(w), y + h, z + r * Math.sin(w)); return o.m ? q.applyMatrix4(o.m) : q; };
        const n = (n: Vector3, w: number) => { const u = flach ? m : w, q = new Vector3(n.x * Math.cos(u), n.y, n.x * Math.sin(u)); return o.m ? q.transformDirection(o.m) : q; };
        const [A, B, C, D] = [p(r0, h0, w), p(r0, h0, v), p(r1, h1, v), p(r1, h1, w)], [nA, nB, nC, nD] = [n(a, w), n(a, v), n(b, v), n(b, w)];
        if (r0 > 1e-5) { this.ecke(A, nA); this.ecke(C, nC); this.ecke(B, nB); }
        if (r1 > 1e-5) { this.ecke(A, nA); this.ecke(D, nD); this.ecke(C, nC); }
      }
    }
    this.faerbe(f);
    return this;
  }
  /** Zylinder oder Kegelstumpf mit gebrochener Oberkante, unten bei y. */
  zyl(x: number, y: number, z: number, r0: number, r1: number, h: number, f: Farbe, o: { ecken?: number; k?: number } = {}): this {
    const k = this.fein ? Math.min(o.k ?? 0.02, r1 / 2, h / 3) : 0;
    return this.dreh(x, y, z, k ? [[0, 0], [r0, 0], [r1, h - k], [r1 - k, h], [0, h]] : [[r0, 0], [r1, h], [0, h]], f, o);
  }
  kugel(x: number, y: number, z: number, r: number, f: Farbe, hy = 1): this {
    const n = this.fein ? 10 : 5;
    return this.dreh(x, y, z, Array.from({ length: n + 1 }, (_, i) => { const a = (i / n - 0.5) * Math.PI; return [i % n ? r * Math.cos(a) : 0, r * hy * Math.sin(a)] as [number, number]; }), f, { rund: true, ecken: this.fein ? 18 : 8 });
  }
  /** Halbkugel, unten offen. */
  kuppel(x: number, y: number, z: number, r: number, f: Farbe, hy = 1, m?: Matrix4): this {
    const n = this.fein ? 7 : 3;
    return this.dreh(x, y, z, Array.from({ length: n + 1 }, (_, i) => [i === n ? 0 : r * Math.cos((i / n) * Math.PI / 2), r * hy * Math.sin((i / n) * Math.PI / 2)] as [number, number]), f, { rund: true, m });
  }
  ring(x: number, y: number, z: number, r: number, d: number, f: Farbe, o: { rx?: number; rz?: number; bogen?: number } = {}): this {
    const g = new TorusGeometry(r, d, this.fein ? 8 : 4, this.fein ? 32 : 10, o.bogen).rotateX(Math.PI / 2);
    if (o.rx) g.rotateX(o.rx);
    if (o.rz) g.rotateZ(o.rz);
    return this.nimm(g.translate(x, y, z), f);
  }
  /** Runder Stab von a nach b. */
  stab(a: readonly number[], b: readonly number[], r: number, f: Farbe, r2 = r, ecken?: number): this {
    const A = V(a), d = V(b).sub(A), l = d.length();
    const m = new Matrix4().compose(A, new Quaternion().setFromUnitVectors(new Vector3(0, 1, 0), d.normalize()), new Vector3(1, 1, 1));
    return this.dreh(0, 0, 0, [[0, 0], [r, 0], [r2, l], [0, l]], f, { m, ecken: ecken ?? (this.fein ? 9 : 4) });
  }
  /** Gebogenes Rohr durch mehrere Punkte. */
  rohr(p: number[][], r: number, f: Farbe): this {
    return this.nimm(new TubeGeometry(new CatmullRomCurve3(p.map(V), false, 'catmullrom', 0.15), this.fein ? p.length * 7 : p.length * 2, r, this.fein ? 9 : 4), f);
  }
  /** Fachwerk zwischen zwei Quadraten: Halbe Breite unten und oben. */
  fachwerk(y: number, h: number, u: number, o: number, stufen: number, d: number, f: Farbe, x = 0, z = 0): this {
    const br = (t: number) => u + (o - u) * t, E4 = [[-1, -1], [1, -1], [1, 1], [-1, 1]];
    for (const [a, c] of E4) this.stab([x + a * u, y, z + c * u], [x + a * o, y + h, z + c * o], d, f);
    if (this.fein || stufen < 3) for (let k = 0; k < stufen; k++) for (let e = 0; e < 4; e++) {
      const [a, c] = E4[e], [a2, c2] = E4[(e + 1) % 4], t = k / stufen, t2 = (k + 1) / stufen, i = (k + e) % 2;
      this.stab([x + (i ? a2 : a) * br(t), y + h * t, z + (i ? c2 : c) * br(t)], [x + (i ? a : a2) * br(t2), y + h * t2, z + (i ? c : c2) * br(t2)], d * 0.6, f);
      this.stab([x + a * br(t2), y + h * t2, z + c * br(t2)], [x + a2 * br(t2), y + h * t2, z + c2 * br(t2)], d * 0.6, f);
    }
    return this;
  }
  /** Zahnrad um die Hochachse. */
  zahnrad(x: number, y: number, z: number, r: number, h: number, f: Farbe, zaehne = 10): this {
    this.zyl(x, y, z, r, r, h, f, { ecken: this.fein ? 20 : 8 }).zyl(x, y + h * 0.5, z, r * 0.34, r * 0.34, h * 0.75, 'dunkel');
    for (let k = 0; k < zaehne; k++) { const a = (k / zaehne) * Math.PI * 2; this.kasten(x + Math.cos(a) * r * 1.06, y, z + Math.sin(a) * r * 1.06, r * 0.3, h, r * 0.26, f, { ry: -a, k: 0.008 }); }
    return this;
  }
  /** Grob behauener Stein. */
  stein(x: number, y: number, z: number, r: number, f: Farbe, start = 1, hy = 0.8, unruhe = 0.3, fein = this.fein ? 1 : 0): this {
    const g = new IcosahedronGeometry(r, fein), p = g.attributes.position;
    for (let i = 0; i < p.count; i++) {
      const a = p.getX(i), b = p.getY(i), c = p.getZ(i), s = 1 + (Math.abs(Math.sin(Math.round(a / r * 9) * 12.9 + Math.round(b / r * 9) * 78.2 + Math.round(c / r * 9) * 37.7 + start) * 43758.5) % 1 - 0.5) * unruhe * 2;
      p.setXYZ(i, a * s, b * s * hy, c * s);
    }
    g.computeVertexNormals();
    return this.nimm(g.translate(x, y, z), f);
  }
  /** Kristall: sechseckige Säule mit Spitze. */
  kristall(a: readonly number[], b: readonly number[], r: number, f: Farbe): this {
    const A = V(a), d = V(b).sub(A), l = d.length(), m = new Matrix4().compose(A, new Quaternion().setFromUnitVectors(new Vector3(0, 1, 0), d.normalize()), new Vector3(1, 1, 1));
    return this.dreh(0, 0, 0, [[r * 0.8, 0], [r, l * 0.68], [0, l]], f, { m, ecken: 6 });
  }

  /** Laufende Bandfläche: Punkte und (quer, längs) je Ecke. */
  band(p: number[], uv: number[]): this {
    for (let i = 0; i < p.length; i += 3) { this.p.push(p[i], p[i + 1], p[i + 2]); this.n.push(0, 1, 0); }
    this.u.push(...uv);
    this.faerbe('band');
    return this;
  }

  private hole(): BufferGeometry {
    const g = new BufferGeometry();
    g.setAttribute('position', new BufferAttribute(new Float32Array(this.p), 3)); g.setAttribute('normal', new BufferAttribute(new Float32Array(this.n), 3));
    g.setAttribute('color', new BufferAttribute(new Float32Array(this.c), 3)); g.setAttribute('aMat', new BufferAttribute(new Float32Array(this.m), 4)); g.setAttribute('uv', new BufferAttribute(new Float32Array(this.u), 2));
    this.p = []; this.n = []; this.c = []; this.m = []; this.u = [];
    return g;
  }
  /** Schließt alles ab, was seit dem letzten Aufruf dazukam. Mit Gelenk bewegt es sich. */
  fertig(gelenk?: Gelenk, glas = false): this { if (this.p.length) this.teile.push({ geo: this.hole(), gelenk, glas }); return this; }
}
