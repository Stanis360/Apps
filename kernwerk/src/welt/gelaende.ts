import { BufferAttribute, BufferGeometry, Color, DataTexture, FloatType, Group, LinearFilter, Mesh, RedFormat, RepeatWrapping, Sphere, Vector3 } from 'three';
import type { MeshStandardMaterial } from 'three';
import type { PlanetId } from '../daten';
import { BETON, PLANIERT } from '../fabrik';
import { BREITE, HOEHE, MITTE_Y, NORD, RADIUS, SUED, UFER, feld, richtungZu, um } from '../karte';
import type { Karte } from '../karte';
import { fbm, weich } from '../rauschen';
import { LUFT } from './himmel';
import { punkt } from './kugel';
import { Umwelt, stoff } from './stoff';
import { textur } from './texturen';

/** Texturen, Felsfarbe und Kuppenfarbe je Planet. */
const LOOK: Record<PlanetId, { a: string; b: string; fels: string; ton: string; kuppe: string; kuppeAb: number; ufer: string }> = {
  eis: { a: 'schnee', b: 'eis', fels: 'fels', ton: '#a9bccb', kuppe: '#f4fafd', kuppeAb: 1.6, ufer: '#7fb4c9' },
  lava: { a: 'asche', b: 'basalt', fels: 'fels', ton: '#8a6a68', kuppe: '#2a1d22', kuppeAb: 9, ufer: '#20141a' },
  wueste: { a: 'sand', b: 'geroell', fels: 'sandstein', ton: '#ffffff', kuppe: '#f0c684', kuppeAb: 9, ufer: '#a8703a' },
  salz: { a: 'salz', b: 'rosa', fels: 'fels', ton: '#e2aeb4', kuppe: '#f3e4e0', kuppeAb: 1.8, ufer: '#fbeeea' },
  pilz: { a: 'moos', b: 'myzel', fels: 'fels', ton: '#7d8a78', kuppe: '#7fa85a', kuppeAb: 2.2, ufer: '#2c2a30' },
  kristall: { a: 'amethyst', b: 'geode', fels: 'amethyst', ton: '#e6dcff', kuppe: '#efe4ff', kuppeAb: 3.4, ufer: '#dcc0ff' },
  sturm: { a: 'schiefer', b: 'nasskies', fels: 'schiefer', ton: '#b3c0c9', kuppe: '#3d4a53', kuppeAb: 9, ufer: '#c3d0d8' },
  ruinen: { a: 'truemmer', b: 'platten', fels: 'platten', ton: '#cdbba6', kuppe: '#8a7860', kuppeAb: 9, ufer: '#2f6d66' },
};
/** Höhe des Wassers oder der Lava. */
export const PEGEL = -0.3;
const POLREIHEN = 46;

/** Der Boden eines Planeten samt Wasser, Lava, Treibsand oder Sole. Mit Umbau ändert er sich weich. */
export class Gelaende {
  readonly gruppe = new Group();
  readonly boden: MeshStandardMaterial;
  readonly nass: MeshStandardMaterial;
  private readonly reihen: number[] = [];
  private readonly nx: number;
  private readonly ny: number;
  /** Erste Reihe des Baugebiets. */
  private readonly j0: number;
  private readonly roh: Float32Array;
  private readonly abstand: Float32Array;
  private readonly hoch: Float32Array;
  private readonly hin: Float32Array;
  private readonly lage: BufferAttribute;
  private readonly normale: BufferAttribute;
  private readonly kart: BufferAttribute;
  private readonly art: BufferAttribute;
  private readonly hoehenbild: DataTexture;
  private bewegt = new Set<number>();
  private breite = UFER;

  /** schritt: Eckpunkte je Feld (2 im Spiel, 1 oder weniger für Planeten aus der Ferne). */
  constructor(readonly karte: Karte, readonly w: Umwelt, private readonly dicht = 2, private readonly umbau: Uint8Array | null = null) {
    const look = LOOK[karte.id], pol = (RADIUS * Math.PI) / 2, m = Math.round((HOEHE * dicht));
    for (let i = 0; i < POLREIHEN; i++) this.reihen.push(MITTE_Y - pol + ((NORD - MITTE_Y + pol) * i) / POLREIHEN);
    this.j0 = this.reihen.length;
    for (let i = 0; i <= m; i++) this.reihen.push(NORD + i / dicht);
    for (let i = 1; i <= POLREIHEN; i++) this.reihen.push(SUED + ((MITTE_Y + pol - SUED) * i) / POLREIHEN);
    // Die letzte Spalte wiederholt die erste, damit die Texturen an der Naht weiterlaufen.
    this.nx = BREITE * dicht + 1;
    this.ny = this.reihen.length;
    const z = this.nx * this.ny;
    this.roh = new Float32Array(z); this.abstand = new Float32Array(z); this.hoch = new Float32Array(z); this.hin = new Float32Array(z);
    this.lage = new BufferAttribute(new Float32Array(z * 3), 3); this.normale = new BufferAttribute(new Float32Array(z * 3), 3);
    this.kart = new BufferAttribute(new Float32Array(z * 2), 2); this.art = new BufferAttribute(new Float32Array(z * 4), 4);
    this.hoehenbild = new DataTexture(new Float32Array(BREITE * dicht * (m + 1)), BREITE * dicht, m + 1, RedFormat, FloatType);
    this.hoehenbild.wrapS = RepeatWrapping;
    this.hoehenbild.minFilter = this.hoehenbild.magFilter = LinearFilter;

    for (let j = 0; j < this.ny; j++) for (let i = 0; i < this.nx; i++) {
      const n = j * this.nx + i, x = i / dicht, y = this.reihen[j];
      this.kart.setXY(n, x, y);
      if (i === this.nx - 1) { const v = n - i; this.roh[n] = this.roh[v]; this.abstand[n] = this.abstand[v]; this.art.setX(n, this.art.getX(v)); continue; }
      const ry = Math.min(SUED, Math.max(NORD, y)), rand = y !== ry;
      this.roh[n] = karte.hoeheBei(x, y);
      // An den Polkappen gibt es kein Wasser mehr.
      this.abstand[n] = karte.abstandBei(x, ry) + (rand ? Math.abs(y - ry) * 1.2 : 0);
      const [a, b, c] = richtungZu(x, y);
      this.art.setX(n, fbm(a * 15 + 4, b * 15, c * 15 + 9, dicht > 1 ? 4 : 3));
    }
    // Erst das Baugebiet, dann die Polkappen: Die schließen an seinen Rand an.
    const reihen = Array.from({ length: this.ny }, (_, j) => j), imGebiet = (j: number) => j >= this.j0 && j <= this.j0 + m;
    for (const j of [...reihen.filter(imGebiet), ...reihen.filter((j) => !imGebiet(j))]) for (let i = 0; i < this.nx; i++) this.ziel(i, j);
    this.hoch.set(this.hin);
    this.alles();

    this.boden = stoff(w, {
      name: `boden-${karte.id}`,
      uniforms: Object.fromEntries([['A', look.a], ['B', look.b], ['F', look.fels], ['K', 'kies']].flatMap(([k, t]) => [[`t${k}`, { value: textur(t) }], [`t${k}n`, { value: textur(`${t}-n`) }]])
        .concat([['tR', { value: textur('rauschen') }], ['uTon', { value: new Color(look.ton) }], ['uKuppe', { value: new Color(look.kuppe) }], ['uUfer', { value: new Color(look.ufer) }], ['uKuppeAb', { value: look.kuppeAb }], ['uGlut', this.glut], ['uSturmton', { value: new Color(LUFT[karte.id].sturm) }]] as never)),
      vertexKopf: 'attribute vec2 aKarte; attribute vec4 aArt; varying vec2 vKarte; varying vec4 vArt; varying vec3 vRichtung;',
      vertex: 'vKarte = aKarte; vArt = aArt; vRichtung = normal;',
      fragmentKopf: `varying vec2 vKarte; varying vec4 vArt; varying vec3 vRichtung;
        uniform sampler2D tA, tAn, tB, tBn, tF, tFn, tK, tKn, tR, tErz, tZellen; uniform vec3 uTon, uKuppe, uUfer, uSturmton, uErz[3]; uniform float uWelle, uKuppeAb, uRaster, uNetz, uGlut;
        vec3 bodenN, felsN; float felsig, rauh, glimm;
        #define GLANZ ${GLANZ[karte.id]}
        #define FUNKEL ${{ eis: '1.', salz: '.8', kristall: '1.', wueste: '.35', sturm: '0.', lava: '0.', pilz: '0.', ruinen: '0.' }[karte.id]}
        #define ABTON ${karte.id === 'salz' ? 'vec3(.76, .66, .69)' : karte.id === 'eis' ? 'vec3(.9, .93, .96)' : 'vec3(1.)'}
        float weit;`,
      farbe: BODENFARBE,
      rauheit: 'roughnessFactor = rauh;',
      neigung: `{ vec3 o = normalize(vPlanet), n = normalize(vRichtung);
        vec3 ost = normalize(vec3(o.y, -o.x, 0.)), sued = cross(ost, o);
        vec3 eben = normalize(n + ost * bodenN.x + sued * bodenN.y);
        normal = normalize((viewMatrix * vec4(uLage * normalize(mix(eben, normalize(n + felsN), felsig)), 0.)).xyz); }`,
      leuchten: karte.id === 'lava' ? `totalEmissiveRadiance += vec3(1., .28, .05) * uGlut * exp(-max(0., -vArt.w) * 2.1) * (.75 + .25 * texture2D(tR, vKarte * .03 + uUhr * .02).r) * smoothstep(-1.2, .1, -vArt.w + .2) * .9;` : `${BODENLICHT[karte.id] ?? ''}
        // Schnee, Salz und Glasstaub glitzern, wenn sich der Blick bewegt.
        if (FUNKEL > 0. && weit < .95 && tag > .02) { vec2 zz = vKarte * 9., zi = floor(zz); vec3 zufall = fract(sin(vec3(dot(zi, vec2(127.1, 311.7)), dot(zi, vec2(269.5, 183.3)), dot(zi, vec2(419.2, 371.9)))) * 43758.5);
          float blick = dot(normalize(cameraPosition - vPlanet), normalize(zufall - .5)); float an = smoothstep(.93, 1., sin(blick * 60. + zufall.x * 40.)) * step(.55, zufall.y);
          totalEmissiveRadiance += vec3(1., .98, .94) * an * smoothstep(.16, .0, length(fract(zz) - .5 - (zufall.xy - .5) * .6)) * 2.2 * FUNKEL * tag * (1. - weit) * (1. - felsig) * smoothstep(.25, .6, diffuseColor.g); }`,
    }, { roughness: 0.9 });
    this.nass = nassStoff(w, karte.id, this.hoehenbild, this.glut, dicht);
    this.baueNetze();
  }
  /** 1: Lava glüht, 0: erstarrt. */
  readonly glut = { value: 1 };

  private zelle(x: number, y: number): 'berg' | 'nass' | 'frei' | 'planiert' | 'beton' {
    const k = feld(x, y), u = this.umbau?.[k];
    if (u === BETON) return 'beton';
    if (u === PLANIERT) return 'planiert';
    return this.karte.berg(x, y) ? 'berg' : this.karte.abstand(x, y) < this.breite ? 'nass' : 'frei';
  }
  /** Zielhöhe und Aussehen eines Eckpunkts aus den Feldern, die ihn berühren. */
  private ziel(i: number, j: number): void {
    const n = j * this.nx + i, x = i / this.dicht, y = this.reihen[j];
    let h = Math.max(0, this.roh[n] - 0.3) * (this.dicht < 2 ? 0.62 : 1), kies = 0;
    const ufer = this.breite - this.abstand[n];
    if (y >= NORD && y <= SUED) {
      let frei = false, beton = 0, planiert = 0, anzahl = 0, berge = 0;
      const xs = x % 1 ? [Math.floor(x)] : [x - 1, x], ys = y % 1 ? [Math.floor(y)] : [y - 1, y];
      for (const b of ys) {
        if (b < NORD || b >= SUED) continue;
        for (const a of xs) {
          const z = this.zelle(a, b);
          anzahl++;
          if (z === 'beton') beton++; else if (z === 'planiert') planiert++;
          if (z === 'berg') berge++; else if (z !== 'nass') frei = true;
        }
      }
      if (frei || !berge) h = 0; else h = Math.max(h, 0.18);
      kies = (planiert + beton * 0.6) / Math.max(1, anzahl);
      if (!beton && !planiert && !berge) h = -1.1 * weich(-0.35, 0.6, ufer);
      else if (beton) h = -0.04;
    } else {
      const j1 = y < NORD ? this.j0 : this.j0 + HOEHE * this.dicht, t = weich(0, 3.6, y < NORD ? NORD - y : y - SUED);
      h = this.hin[j1 * this.nx + i] * (1 - t) + h * t * 0.5 * weich(0, 0.42, Math.PI / 2 - Math.abs(y - MITTE_Y) / RADIUS);
    }
    this.hin[n] = h;
    this.art.setZ(n, kies);
    this.art.setW(n, ufer);
  }
  private readonly v = new Vector3();
  private readonly e1 = new Vector3();
  private readonly e2 = new Vector3();
  private setzeLage(n: number): void {
    const i = n % this.nx, j = (n / this.nx) | 0;
    punkt(i / this.dicht, this.reihen[j], this.hoch[n], this.v).toArray(this.lage.array as Float32Array, n * 3);
    const q = j - this.j0;
    if (q >= 0 && q <= HOEHE * this.dicht && i < this.nx - 1) (this.hoehenbild.image.data as unknown as Float32Array)[q * (this.nx - 1) + i] = this.hoch[n];
  }
  private setzeNormale(n: number): void {
    const { nx, ny } = this, i = n % nx, j = (n / nx) | 0, p = this.lage.array as Float32Array, r = nx - 1;
    if (j === 0 || j === ny - 1) { this.normale.setXYZ(n, 0, 0, j ? 1 : -1); this.art.setY(n, 0); return; }
    const w = j * nx + ((i + r - 1) % r), o = j * nx + ((i + 1) % r), a = (j - 1) * nx + i, u = (j + 1) * nx + i;
    this.e1.fromArray(p, o * 3).sub(this.v.fromArray(p, w * 3)); this.e2.fromArray(p, u * 3).sub(this.v.fromArray(p, a * 3));
    this.e2.cross(this.e1).normalize().toArray(this.normale.array as Float32Array, n * 3);
    // Je steiler, desto felsiger.
    this.art.setY(n, 1 - this.e2.dot(this.v.fromArray(p, n * 3).normalize()));
  }
  private alles(): void {
    const z = this.nx * this.ny;
    for (let n = 0; n < z; n++) this.setzeLage(n);
    for (let n = 0; n < z; n++) this.setzeNormale(n);
    for (const a of [this.lage, this.normale, this.art]) { a.clearUpdateRanges(); a.needsUpdate = true; }
    this.hoehenbild.needsUpdate = true;
  }

  /** Lava zieht sich zurück, Eis taut auf: Die Ufer wandern. */
  setzeBreite(b: number): void {
    if (Math.abs(b - this.breite) < 0.004) return;
    this.breite = b;
    for (let n = 0; n < this.hin.length; n++) if (this.abstand[n] < 6) { this.ziel(n % this.nx, (n / this.nx) | 0); this.bewegt.add(n); }
    this.art.clearUpdateRanges();
    this.art.needsUpdate = true;
  }
  /** Zieht das Gelände rund um geänderte Felder nach. */
  forme(felder: [number, number][]): void {
    const { nx, dicht: d } = this;
    for (const [x, y] of felder) for (let j = -1; j <= d + 1; j++) for (let i = -1; i <= d + 1; i++) {
      const b = this.j0 + (y - NORD) * d + j;
      if (b < 1 || b >= this.ny - 1) continue;
      const a = (um(x) * d + i + nx - 1) % (nx - 1);
      for (const s of a === 0 ? [0, nx - 1] : [a]) { this.ziel(s, b); this.bewegt.add(b * nx + s); }
    }
  }
  schritt(dt: number): void {
    if (!this.bewegt.size) return;
    const nah = new Set<number>(), { nx, ny } = this;
    for (const n of this.bewegt) {
      const ab = this.hin[n] - this.hoch[n];
      this.hoch[n] = Math.abs(ab) < 0.008 ? this.hin[n] : this.hoch[n] + ab * (1 - Math.exp(-dt * 6));
      this.setzeLage(n);
      const i = n % nx, j = (n / nx) | 0;
      for (const [a, b] of [[0, 0], [1, 0], [-1, 0], [0, 1], [0, -1]]) if (j + b >= 0 && j + b < ny && i + a >= 0 && i + a < nx) nah.add((j + b) * nx + i + a);
    }
    for (const n of nah) this.setzeNormale(n);
    // Nur die berührten Reihen zur Grafikkarte schicken.
    const js = [...nah].map((n) => (n / nx) | 0), von = Math.min(...js) * nx, menge = (Math.max(...js) + 1) * nx - von;
    for (const a of [this.lage, this.normale, this.art]) { a.clearUpdateRanges(); a.addUpdateRange(von * a.itemSize, menge * a.itemSize); a.needsUpdate = true; }
    this.hoehenbild.needsUpdate = true;
    for (const n of this.bewegt) if (this.hoch[n] === this.hin[n]) this.bewegt.delete(n);
  }
  /** Höhe des Geländes an einem Punkt, unter Wasser der Wasserspiegel. */
  hoehe = (x: number, y: number): number => {
    if (y < NORD || y > SUED) return 0;
    const i = um(x) * this.dicht, j = (y - NORD) * this.dicht, a = Math.floor(i), b = Math.min(HOEHE * this.dicht - 1, Math.floor(j)), p = i - a, q = j - b, h = this.hoch, n = (this.j0 + b) * this.nx + a;
    return Math.max(PEGEL, (h[n] * (1 - p) + h[n + 1] * p) * (1 - q) + (h[n + this.nx] * (1 - p) + h[n + this.nx + 1] * p) * q);
  };

  /** Ein Satz Eckpunkte, viele Kacheln: So zeichnet die Grafikkarte nur, was zu sehen ist. */
  private baueNetze(): void {
    const { nx, ny } = this, teile = this.dicht >= 2 ? 20 : 6, sb = (nx - 1) / teile;
    const grenzen = this.dicht >= 2 ? [0, this.j0, ...[1, 2, 3, 4].map((k) => this.j0 + Math.round((HOEHE * this.dicht * k) / 4)), ny - 1] : [0, ny - 1];
    for (let r = 0; r < grenzen.length - 1; r++) for (let t = 0; t < teile; t++) {
      const g = new BufferGeometry(), idx: number[] = [], [ja, jb] = [grenzen[r], grenzen[r + 1]], ia = Math.round(t * sb), ib = Math.round((t + 1) * sb);
      for (let j = ja; j < jb; j++) for (let i = ia; i < ib; i++) { const a = j * nx + i; idx.push(a, a + nx, a + 1, a + 1, a + nx, a + nx + 1); }
      g.setIndex(idx);
      g.setAttribute('position', this.lage); g.setAttribute('normal', this.normale); g.setAttribute('aKarte', this.kart); g.setAttribute('aArt', this.art);
      const mitte = punkt(((ia + ib) / 2) / this.dicht, (this.reihen[ja] + this.reihen[jb]) / 2, 1, new Vector3());
      let radius = 0;
      for (const j of [ja, jb]) for (const i of [ia, ib]) radius = Math.max(radius, punkt(i / this.dicht, this.reihen[j], 6, this.v).distanceTo(mitte));
      g.boundingSphere = new Sphere(mitte, radius + 2);
      const m = new Mesh(g, this.boden);
      m.castShadow = m.receiveShadow = true;
      this.gruppe.add(m);
    }
    // Eine glatte Schale auf Pegelhöhe. Wo der Boden höher liegt, verdeckt er sie.
    const g = new BufferGeometry(), S = this.dicht >= 2 ? 1 : 2, bx = BREITE / S, hy = HOEHE / S + 8 / S, p = new Float32Array((bx + 1) * (hy + 1) * 3), k = new Float32Array((bx + 1) * (hy + 1) * 2), idx: number[] = [];
    for (let j = 0; j <= hy; j++) for (let i = 0; i <= bx; i++) {
      const n = j * (bx + 1) + i, x = i * S, y = NORD - 4 + j * S;
      // Die Sehne zwischen zwei Eckpunkten liegt etwas tiefer als der Kreis.
      punkt(x, y, PEGEL + (S * S) / RADIUS / 8, this.v).toArray(p, n * 3);
      k.set([x, y], n * 2);
      if (i < bx && j < hy) idx.push(n, n + bx + 1, n + 1, n + 1, n + bx + 1, n + bx + 2);
    }
    g.setIndex(idx);
    g.setAttribute('position', new BufferAttribute(p, 3)); g.setAttribute('normal', new BufferAttribute(p.map((_, i, a) => { const o = i - (i % 3); return a[i] / Math.hypot(a[o], a[o + 1], a[o + 2]); }), 3)); g.setAttribute('aKarte', new BufferAttribute(k, 2));
    const m = new Mesh(g, this.nass);
    m.receiveShadow = true; m.frustumCulled = false; m.renderOrder = 1;
    this.gruppe.add(m);
  }
  dispose(): void {
    this.gruppe.traverse((o) => { if (o instanceof Mesh) o.geometry.dispose(); });
    this.boden.dispose(); this.nass.dispose(); this.hoehenbild.dispose();
  }
}

/** Rauheit der beiden Bodentexturen. */
const GLANZ: Record<PlanetId, string> = { eis: 'vec2(.9, .28)', lava: 'vec2(.93, .8)', wueste: 'vec2(.93, .8)', salz: 'vec2(.93, .8)', pilz: 'vec2(.95, .7)', kristall: 'vec2(.3, .22)', sturm: 'vec2(.5, .34)', ruinen: 'vec2(.92, .62)' };
/** Leuchtender Boden: Pilzfäden bei Nacht, Glaskanten in der Resonanzwelle, Restlicht der alten Stadt. */
const BODENLICHT: Partial<Record<PlanetId, string>> = {
  pilz: 'totalEmissiveRadiance += vec3(.1, .95, .62) * glimm * (1. - felsig) * (1. - tag) * (.3 + .3 * sin(uUhr * .7 + vKarte.x * .35 + vKarte.y * .2));',
  kristall: `{ float w = pow(.5 + .5 * sin(vKarte.x * .16 + vKarte.y * .09 - uUhr * 3.), 6.) * uWelle; totalEmissiveRadiance += vec3(.62, .3, 1.) * glimm * ((1. - tag) * .16 + w * 1.5) + vec3(1., .55, .95) * w * .1; }`,
  ruinen: `{ float r = texture2D(tR, vKarte * .021 + .3).g; totalEmissiveRadiance += vec3(.1, .9, .78) * (1. - glimm) * smoothstep(.56, .7, r) * (1. - felsig) * (1. - tag) * .16 * (.7 + .3 * sin(uUhr * 1.7 + r * 80.)); }`,
};

const BODENFARBE = `{
  vec2 k = vKarte; vec3 o = normalize(vPlanet), n = normalize(vRichtung);
  vec4 gross = texture2D(tR, k / 50.);
  vec4 an = texture2D(tAn, k / 5.), bn = texture2D(tBn, k / 6.);
  vec3 a = mix(texture2D(tA, k / 5.).rgb, texture2D(tA, k.yx / 17. + .37).rgb, .22), b = texture2D(tB, k / 6.).rgb;
  // Zu den Polen hin laufen die Felder zusammen. Dort liegt die Textur von oben auf.
  float pol = smoothstep(.63, .76, abs(o.z));
  if (pol > .01) {
    vec2 q = vPlanet.xy; an = mix(an, texture2D(tAn, q / 5.), pol); bn = mix(bn, texture2D(tBn, q / 6.), pol);
    a = mix(a, mix(texture2D(tA, q / 5.).rgb, texture2D(tA, q.yx / 17. + .37).rgb, .22), pol); b = mix(b, texture2D(tB, q / 6.).rgb, pol); gross = mix(gross, texture2D(tR, q / 50.), pol);
  }
  // Aus der Ferne wird die Textur ruhiger, sonst fällt auf, dass sie sich wiederholt.
  weit = smoothstep(.018, .11, max(fwidth(k.x), fwidth(k.y)));
  if (weit > .01) { vec2 q = pol > .5 ? vPlanet.xy : k; a = mix(a, texture2D(tA, q / 5., 4.5).rgb, weit * .6); b = mix(b, texture2D(tB, q / 6., 4.5).rgb, weit * .5); }
  a *= ABTON; b *= mix(vec3(1.), ABTON, .5);
  float mb = smoothstep(-.09, .09, vArt.x - .52 + (gross.g - .5) * .22 + (bn.b - an.b) * .13);
  vec3 c = mix(a, b, mb); bodenN = vec3(mix(an.rg, bn.rg, mb) * 2. - 1., 0.) * .8 * (1. - weit * .65); 
  // Eis glänzt, Schnee nicht. Glas und nasser Schiefer glänzen überall.
  { vec2 g = GLANZ; rauh = mix(g.x, g.y, mb); }
  glimm = smoothstep(.42, .72, mix(a.g, b.g, mb));
  c *= .8 + gross.b * .42;
  // Fels an steilen Hängen, von drei Seiten aufgelegt, damit nichts verzerrt.
  float hoch = length(vPlanet) - ${RADIUS.toFixed(4)};
  felsig = smoothstep(.05, .2, vArt.y + (gross.g - .5) * .12) * smoothstep(.02, .3, hoch);
  if (felsig > .01) {
    vec3 p = vPlanet / 4.4, w = pow(abs(n), vec3(4.)); w /= w.x + w.y + w.z;
    vec3 f = texture2D(tF, p.zy).rgb * w.x + texture2D(tF, p.xz).rgb * w.y + texture2D(tF, p.xy).rgb * w.z;
    vec2 fx = texture2D(tFn, p.zy).rg * 2. - 1., fy = texture2D(tFn, p.xz).rg * 2. - 1., fz = texture2D(tFn, p.xy).rg * 2. - 1.;
    felsN = (vec3(0., fx.y, fx.x) * w.x + vec3(fy.x, 0., fy.y) * w.y + vec3(fz.x, fz.y, 0.) * w.z) * .85;
    f *= uTon * (.75 + gross.g * .5);
    c = mix(c, f, felsig);
    rauh = mix(rauh, .85, felsig);
  }
  float kuppe = smoothstep(uKuppeAb, uKuppeAb + 1.3, hoch + (gross.g - .5) * 1.4) * (1. - smoothstep(.12, .42, vArt.y));
  c = mix(c, uKuppe, kuppe * .9); felsig *= 1. - kuppe * .7;
  // Abgetragene Berge hinterlassen Schotter.
  float kies = smoothstep(.2, .7, vArt.z + (an.b - .5) * .3);
  if (kies > .01) { vec4 kn = texture2D(tKn, k / 4.); c = mix(c, texture2D(tK, k / 4.).rgb * mix(vec3(1.), uTon, .5), kies); bodenN = mix(bodenN, vec3(kn.rg * 2. - 1., 0.) * .8, kies); rauh = mix(rauh, .95, kies); }
  // Boden über Vorkommen in der Farbe des Erzes.
  vec2 z = vec2(k.x / ${BREITE}., (k.y - ${NORD}.) / ${HOEHE}.); vec4 e = texture2D(tErz, z) * step(abs(z.y - .5), .5);
  float lum = dot(c, vec3(.33)), menge = e.r + e.g + e.b;
  vec3 ef = (uErz[0] * e.r + uErz[1] * e.g + uErz[2] * e.b) / max(menge, .001);
  c = mix(c, ef * (.35 + lum * .9), smoothstep(.15, .75, menge + (an.b - .5) * .5) * .62);
  // Ufer
  float u = vArt.w; c = mix(c, uUfer * (.7 + lum * .4), smoothstep(-.62, -.12, u + (gross.r - .5) * .35) * .85);
  rauh = mix(rauh, .35, smoothstep(-.5, 0., u) * .6);
  // Rund um Gebautes ist der Boden festgetreten und schmutzig.
  float tritt = smoothstep(.12, .5, texture2D(tLicht, z).a + (an.b - .5) * .4 + (gross.b - .5) * .25);
  if (tritt > .01) { c = mix(c, (c * .55 + dot(c, vec3(.33)) * .12) * vec3(1., .95, .9), tritt * .85); bodenN *= 1. - tritt * .5; rauh = mix(rauh, .8, tritt); }
  // Raster und Umkreis der Masten beim Bauen
  if (uRaster > .01 || uNetz > .01) {
    vec4 q = texture2D(tZellen, z); vec2 r = abs(fract(k) - .5), fw = fwidth(k);
    float linie = max(smoothstep(.5 - fw.x * 1.6 - .012, .5 - .008, r.x), smoothstep(.5 - fw.y * 1.6 - .012, .5 - .008, r.y)) * (1. - smoothstep(.25, .6, max(fw.x, fw.y)));
    c = mix(c, vec3(1., .22, .12), q.r * uRaster * .34);
    c = mix(c, vec3(1., .8, .22), smoothstep(.35, .65, e.a) * uNetz * .3);
    c = mix(c, vec3(1., .92, .6), (smoothstep(.38, .5, e.a) - smoothstep(.5, .62, e.a)) * uNetz * .9);
    c = mix(c, lum > .45 ? c * .45 : c * 1.7 + .08, linie * uRaster * .55);
  }
  c = mix(c, uSturmton * 1.5, uSturm * .38);
  if (uSturm > .02) { // Schleier aus Schnee, Sand oder Sporen fegen dicht über den Boden.
    float zug = texture2D(tR, vKarte * vec2(.022, .15) - vec2(uUhr * .11, uUhr * .02)).r * .65 + texture2D(tR, vKarte * vec2(.05, .42) - vec2(uUhr * .21, uUhr * .015)).g * .45;
    c = mix(c, uSturmton * 2., smoothstep(.52, .72, zug) * uSturm * .7);
  }
  diffuseColor.rgb = c;
}`;

/** Sechseckige Waben: Abstand zur Kante, Zufallszahl der Wabe, Abstand zur Mitte. */
const WABEN = `
vec3 waben(vec2 p){ const vec2 s = vec2(1., 1.7320508); vec4 c = floor(vec4(p, p - vec2(.5, 1.)) / s.xyxy) + .5, h = vec4(p - c.xy * s, p - (c.zw + .5) * s);
  vec4 b = dot(h.xy, h.xy) < dot(h.zw, h.zw) ? vec4(h.xy, c.xy) : vec4(h.zw, c.zw + .5); vec2 q = abs(b.xy);
  return vec3(.5 - max(dot(q, s * .5), q.x), fract(sin(dot(b.zw, vec2(127.1, 311.7))) * 43758.5), length(b.xy)); }`;
/** Wasser, Lava, Treibsand, Sole, Moor, Klüfte, Quecksilber und Nanoschlamm: eine Schale, deren Farbe von der Tiefe darunter abhängt. */
function nassStoff(w: Umwelt, id: PlanetId, hoehenbild: DataTexture, glut: { value: number }, dicht: number): MeshStandardMaterial {
  const [flach, tief, saum] = ({ eis: ['#4fbcd2', '#0f4a6e', '#e9f7fc'], lava: ['#ff6a14', '#3a0f08', '#ffd35e'], wueste: ['#c98d49', '#8d5a28', '#e9bd7c'], salz: ['#f0a0b4', '#8a3566', '#ffeeea'],
    pilz: ['#4b6b38', '#10201c', '#9ec46e'], kristall: ['#6a3cc0', '#07030f', '#e6c4ff'], sturm: ['#c9d2da', '#8d99a4', '#f2f7fa'], ruinen: ['#1f6b66', '#06191c', '#7dffe6'] } as const)[id].map((c) => new Color(c));
  const spiegelt = !['lava', 'wueste', 'kristall'].includes(id);
  const lava = id === 'lava', sand = id === 'wueste', kluft = id === 'kristall', nano = id === 'ruinen', metall = id === 'sturm', moor = id === 'pilz', hell = lava || kluft || nano || moor, dicht2 = lava || sand || kluft || nano || metall;
  return stoff(w, {
    name: `nass-${id}-${dicht}`,
    uniforms: { tH: { value: hoehenbild }, tW: { value: textur('wellen-n') }, tG: { value: textur(lava ? 'lava' : sand ? 'sand' : 'rauschen') }, tR: { value: textur('rauschen') }, uFlach: { value: flach }, uTief: { value: tief }, uSaum: { value: saum }, uGlut: glut, uLuft: { value: new Color(LUFT[id].tag) }, uOben: { value: new Color(LUFT[id].hoch) } },
    vertexKopf: 'attribute vec2 aKarte; varying vec2 vKarte;', vertex: 'vKarte = aKarte;',
    fragmentKopf: `const float REIHEN = ${dicht.toFixed(1)}; ` + 'varying vec2 vKarte; uniform sampler2D tH, tW, tG, tR; uniform vec3 uFlach, uTief, uSaum, uLuft, uOben; uniform float uGlut, uWelle; float tiefe, scholle = 0.; vec3 leucht = vec3(0.);' + (nano ? WABEN : ''),
    farbe: `{
      vec2 k = vKarte; tiefe = ${PEGEL.toFixed(2)} - texture2D(tH, vec2((k.x * REIHEN + .5) / (${BREITE}. * REIHEN), ((k.y - ${NORD}.) * REIHEN + .5) / (${HOEHE}. * REIHEN + 1.))).r - max(0., max(${NORD}. - k.y, k.y - ${SUED}.)) * .22;
      // Ein unruhiger Rand verdeckt, dass das Ufer aus Feldern besteht.
      tiefe -= max(0., (texture2D(tR, k * .11).r - .36) * .42 + (texture2D(tR, k * .43).g - .5) * .16) * ${lava ? '.6' : '1.'};
      if (tiefe < -.03) discard;
      float r = texture2D(tR, k * .05 + vec2(uUhr * .004, 0.)).g, t = clamp(tiefe / .75, 0., 1.);
      ${lava ? `vec2 q = k / 10. + (texture2D(tR, k * .02 + uUhr * .0025).rg - .5) * .22; vec3 g = texture2D(tG, q + vec2(uUhr * .006, uUhr * .003)).rgb, g2 = texture2D(tG, q * 1.7 + vec2(-uUhr * .004, uUhr * .007) + .4).rgb;
        // Große dunkle Schollen treiben auf der Glut, am Ufer bleibt sie offen.
        float kruste = smoothstep(.46, .56, texture2D(tR, k * .045 + vec2(uUhr * .0022, -uUhr * .0016)).r * .75 + texture2D(tR, k * .16 + uUhr * .002).g * .3) * smoothstep(.12, .5, tiefe);
        leucht = max(g, g2 * .8) * (1. + .3 * sin(uUhr * 1.3 + r * 14.)) * (1. - kruste * .82) + vec3(1., .3, .04) * (1. - smoothstep(0., .22, tiefe)) * .9;
        leucht *= uGlut; diffuseColor.rgb = mix(vec3(.05, .03, .035), vec3(.12, .07, .07), r);`
    : sand ? `vec2 q = k / 6. + (texture2D(tR, k * .03 + uUhr * .003).rg - .5) * .5; diffuseColor.rgb = mix(uFlach, uTief, t * .8 + r * .2) * (.55 + texture2D(tG, q).g * .85);
        // Der Sand zieht in langsamen Ringen zur Mitte, dort liegt er dunkel und feucht. Einzelne Strudel saugen sichtbar.
        { float ring = sin(tiefe * 46. - uUhr * .8 + r * 16.); diffuseColor.rgb *= 1. + ring * .1 * smoothstep(.02, .12, tiefe) * (1. - t * .4) - t * t * .34;
          vec2 zf = floor(k / 7.), ort = (zf + .5 + (fract(sin(vec2(dot(zf, vec2(127.1, 311.7)), dot(zf, vec2(269.5, 183.3)))) * 43758.5) - .5) * .4) * 7., v = k - ort; float l = length(v), sog = smoothstep(2.4, .2, l) * smoothstep(.3, .6, tiefe);
          diffuseColor.rgb *= 1. - sog * (.38 + .3 * sin(atan(v.y, v.x) * 3. + l * 5. + uUhr * 1.6)); }
        diffuseColor.rgb = mix(diffuseColor.rgb, uSaum, (1. - smoothstep(.0, .12, tiefe)) * .5);`
    : kluft ? `// Tief unten glimmt es: zwei Lagen Dunst, die sich beim Kippen des Blicks verschieben.
        vec3 o = normalize(vPlanet), ost = normalize(vec3(o.y, -o.x, 0.)); vec3 s = normalize(cameraPosition - vPlanet); vec2 kipp = vec2(dot(s, ost), dot(s, cross(ost, o)));
        float n1 = texture2D(tR, k * .055 - kipp * .12 + vec2(uUhr * .006, 0.)).r, n2 = texture2D(tR, k * .1 - kipp * .3 - vec2(0., uUhr * .009)).g;
        float glut = smoothstep(.45, .85, n1 * .7 + n2 * .5), rand = 1. - smoothstep(.0, .16, tiefe);
        diffuseColor.rgb = mix(mix(uFlach * .5, uTief, smoothstep(.0, .5, t)), uSaum, rand * .8);
        leucht = vec3(.42, .12, .95) * glut * glut * (.5 + uWelle * 1.6) * smoothstep(.05, .5, t) + vec3(1., .45, .9) * pow(glut, 5.) * .55 + uSaum * rand * .12;`
    : nano ? `vec2 q = k * 1.7 + (texture2D(tR, k * .03 + uUhr * .004).rg - .5) * 1.6; vec3 w = waben(q); float takt = sin(uUhr * 1.6 + w.y * 40. + r * 9.);
        float kante = 1. - smoothstep(.02, .09, w.x), rand = 1. - smoothstep(.0, .14, tiefe);
        diffuseColor.rgb = mix(uFlach, uTief, clamp(t + .25 - w.z * .2, 0., 1.)) * (.75 + .35 * step(0., takt));
        leucht = uSaum * (kante * (.1 + .28 * smoothstep(.2, 1., takt)) + rand * .3 + smoothstep(.93, 1., takt) * .22);`
    : metall ? `// Flüssiges Metall: helle und dunkle Schlieren, die langsam umeinander fließen wie ein verzerrtes Spiegelbild.
        float rand = 1. - smoothstep(.0, .1, tiefe); vec2 q = k * .055 + (texture2D(tR, k * .035 + vec2(uUhr * .006, -uUhr * .004)).rg - .5) * .42;
        float s = texture2D(tR, q * vec2(1., 1.9) + uUhr * .003).r * .75 + texture2D(tR, q * 2.6 - uUhr * .005).g * .4, hell = smoothstep(.5, .62, s) * (1. - smoothstep(.68, .8, s));
        diffuseColor.rgb = mix(mix(uTief * .42, uTief * .85, smoothstep(.35, .55, s)), uSaum, max(hell * .9, rand * .5));`
      : `diffuseColor.rgb = mix(uFlach, uTief, smoothstep(0., 1., t + (r - .5) * .25));
        float schaum = 1. - smoothstep(.03, .1 + .06 * r, tiefe + .03 * sin(uUhr * .9 + r * 22.));
        float eisig = ${id === 'eis' ? 'smoothstep(.6, .66, texture2D(tR, k * .034 + .2).r + (1. - t) * .12)' : id === 'salz' ? 'smoothstep(.6, .65, texture2D(tR, k * .05 + .6).r * .8 + texture2D(tR, k * .21).g * .25 + (1. - t) * .1)' : '0.'}; scholle = eisig;
        // Lichtnetz am Grund, wo es flach ist
        { vec2 w1 = texture2D(tW, k * .11 + uUhr * .006).rg, w2 = texture2D(tW, k * .13 - uUhr * .007 + .5).rg; float netz = pow(clamp(1. - abs(w1.x - w2.y) * 5.5, 0., 1.), 5.); diffuseColor.rgb += uFlach * netz * (1. - t) * ${moor ? '.15' : '.7'}; }
        ${id === 'salz' ? '// Terrassen aus Salz, wo der See früher höher stand\n        { float ring = smoothstep(.55, 1., sin(tiefe * 34. + r * 7.)) * (1. - smoothstep(.1, .62, tiefe)); diffuseColor.rgb = mix(diffuseColor.rgb, uSaum * .92, ring * .55); }' : ''}
        diffuseColor.rgb = mix(diffuseColor.rgb, uSaum, max(schaum * .9, eisig * .8));
        ${moor ? `float blase = smoothstep(.8, .9, texture2D(tR, k * .3 + vec2(0., uUhr * .01)).r); leucht = vec3(.35, 1., .5) * (blase * .5 + schaum * .12);` : ''}
        diffuseColor.a = clamp(max(${moor ? '.86 + t * .13' : '.62 + t * .36'}, max(schaum, eisig)), 0., 1.) * smoothstep(-.03, .02, tiefe);`}
    }`,
    rauheit: lava ? 'roughnessFactor = .8;' : sand ? 'roughnessFactor = .75;' : nano ? 'roughnessFactor = .32;' : kluft ? 'roughnessFactor = .6;' : moor ? 'roughnessFactor = .16;' : metall ? 'roughnessFactor = .13;' : 'roughnessFactor = mix(.07, .8, scholle);',
    metall: metall ? 'metalnessFactor = .7;' : '',
    neigung: `{ vec3 o = normalize(vPlanet), ost = normalize(vec3(o.y, -o.x, 0.)), sued = cross(ost, o);
      vec2 a = texture2D(tW, vKarte / 6. + vec2(uUhr * .012, uUhr * .007)).rg + texture2D(tW, vKarte / 10. - vec2(uUhr * .008, -uUhr * .011)).rg - 1.;
      normal = normalize((viewMatrix * vec4(uLage * normalize(o + (ost * a.x + sued * a.y) * ${lava ? '.9' : sand ? '.35' : kluft ? '0.' : metall ? '.16 * (1. + uSturm * 2.)' : '.5 * (1. - scholle * .7)'}), 0.)).xyz); }`,
    leuchten: (spiegelt ? `{ // Himmel im Wasser und Sonnenglitzern
        vec3 V = normalize(vViewPosition); float fr = (.05 + .95 * pow(1. - max(0., dot(V, normal)), 3.)) * (1. - scholle * .85); float wk = texture2D(tR, vKarte * .018 + normal.xy * .16 + uUhr * .0015).r * .7 + texture2D(tR, vKarte * .05 + normal.xy * .3).g * .3; vec3 H = normalize(V + normalize((viewMatrix * vec4(uSonne, 0.)).xyz));
        totalEmissiveRadiance += ((mix(uOben, uLuft, fr) + smoothstep(.46, .62, wk) * uLuft * .9) * fr * ${id === 'salz' ? '1.7' : '1.1'} + (1. - scholle) * vec3(1., .95, .85) * pow(max(0., dot(H, normal)), 420.) * 5.) * tag * (1. - uSturm * .5); }\n` : '') + (lava ? 'totalEmissiveRadiance += leucht * leucht * vec3(1.1, .95, .8) + leucht * .22;' : moor ? 'totalEmissiveRadiance += leucht * (1. - tag * .8);' : hell ? 'totalEmissiveRadiance += leucht * (1. - tag * .45);' : ''),
  }, { transparent: !dicht2, roughness: 0.1, metalness: 0 });
}
