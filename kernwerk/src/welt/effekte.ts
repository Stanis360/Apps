import { BufferAttribute, CanvasTexture, Color, CustomBlending, DynamicDrawUsage, InstancedBufferAttribute, InstancedBufferGeometry, Mesh, NormalBlending, OneFactor, OneMinusSrcAlphaFactor, Points, BufferGeometry, SRGBColorSpace, ShaderMaterial, Vector3 } from 'three';
import type { Object3D } from 'three';
import type { PlanetId } from '../daten';
import { wuerfel } from '../rauschen';
import { textur } from './texturen';
import { RADIUS } from '../karte';
import { KARTE_GLSL } from './stoff';
import type { Umwelt } from './stoff';

const farbe = new Color();
const quad = () => { const g = new InstancedBufferGeometry(); g.setAttribute('position', new BufferAttribute(new Float32Array([-1, -1, 0, 1, -1, 0, 1, 1, 0, -1, 1, 0]), 3)); g.setIndex([0, 1, 2, 0, 2, 3]); return g; };

/** Weiche Wölkchen und Funken, immer der Kamera zugewandt. */
export class Dunst {
  private readonly ort: InstancedBufferAttribute;
  private readonly ton: InstancedBufferAttribute;
  private readonly art: InstancedBufferAttribute;
  private readonly g = quad();
  readonly netz: Mesh;
  private n = 0;
  constructor(eltern: Object3D, w: Umwelt, private readonly platz = 4200) {
    this.ort = new InstancedBufferAttribute(new Float32Array(platz * 4), 4); this.ton = new InstancedBufferAttribute(new Float32Array(platz * 4), 4); this.art = new InstancedBufferAttribute(new Float32Array(platz * 2), 2);
    for (const [k, a] of [['aOrt', this.ort], ['aTon', this.ton], ['aArt', this.art]] as const) { a.setUsage(DynamicDrawUsage); this.g.setAttribute(k, a); }
    this.netz = new Mesh(this.g, new ShaderMaterial({
      transparent: true, depthWrite: false, blending: CustomBlending, blendSrc: OneFactor, blendDst: OneMinusSrcAlphaFactor, uniforms: { ...w.u, tR: { value: textur('rauschen') } },
      vertexShader: `attribute vec4 aOrt, aTon; attribute vec2 aArt; varying vec2 vUv; varying vec4 vTon; varying vec2 vArt; varying float vTag; varying vec3 vL, vGlut; varying float vHoch; uniform vec3 uSonne; uniform sampler2D tLicht; ${KARTE_GLSL}
        void main(){ vUv = position.xy; vTon = aTon; vArt = aArt; vTag = smoothstep(-.12, .22, dot(normalize(aOrt.xyz), uSonne)); vL = mat3(viewMatrix) * uSonne;
          float a = aArt.y * 6.28; vec2 p = mat2(cos(a), sin(a), -sin(a), cos(a)) * position.xy; vUv = p;
          float h = length(aOrt.xyz) - ${RADIUS.toFixed(4)}; vec2 weg = position.xy * aOrt.w; vec3 oben = mat3(viewMatrix) * normalize(aOrt.xyz); vHoch = h + weg.y * oben.y + .12;
          // Funken ziehen sich in Flugrichtung in die Länge, Rauch leuchtet nachts im Licht der Lampen darunter.
          if (aArt.x > .5 && aOrt.w < .2) { vec2 d = normalize(oben.xy + .001); weg = d * position.y * aOrt.w * 1.9 + vec2(-d.y, d.x) * position.x * aOrt.w * .55; vUv = position.xy; }
          vGlut = texture2D(tLicht, kartenort(aOrt.xyz)).rgb * (1. - vTag * .9) * exp(-max(h, 0.) * .42) * 1.5;
          gl_Position = projectionMatrix * (viewMatrix * vec4(aOrt.xyz, 1.) + vec4(weg, 0., 0.)); }`,
      fragmentShader: `varying vec2 vUv; varying vec4 vTon; varying vec2 vArt; varying float vTag; varying vec3 vL, vGlut; varying float vHoch; uniform sampler2D tR; uniform vec3 uNachtfarbe;
        void main(){ float r = length(vUv); if (r > 1.) discard;
          if (vArt.x > .5) { float k = pow(1. - r, 2.4); gl_FragColor = vec4(vTon.rgb * k * vTon.a * 3.2, 0.); return; }
          float n = texture2D(tR, vUv * .16 + vArt.y).r * .65 + texture2D(tR, vUv * .4 + vArt.y * 3.).g * .5, d = smoothstep(1., .15, r + (n - .55) * .9);
          vec3 q = normalize(vec3(vUv, sqrt(max(0., 1. - r * r)) + .35)); float l = .62 + .5 * max(0., dot(q, normalize(vL)));
          vec3 c = vTon.rgb * (mix(uNachtfarbe * .8 + .03, vec3(l), vTag) + vGlut); float a = d * vTon.a * smoothstep(-.02, .22, vHoch); gl_FragColor = vec4(c * a, a); }`,
    }));
    this.netz.frustumCulled = false; this.netz.renderOrder = 4;
    eltern.add(this.netz);
  }
  leere(): void { this.n = 0; }
  lege(o: Vector3, groesse: number, ton: Color, alpha: number, hell: boolean, wurf: number): void {
    const i = this.n;
    if (i >= this.platz || alpha <= 0.004) return;
    this.ort.setXYZW(i, o.x, o.y, o.z, groesse); this.ton.setXYZW(i, ton.r, ton.g, ton.b, alpha); this.art.setXY(i, hell ? 1 : 0, wurf);
    this.n++;
  }
  schliesse(): void {
    this.g.instanceCount = this.n;
    this.netz.visible = this.n > 0;
    for (const a of [this.ort, this.ton, this.art]) { a.clearUpdateRanges(); a.addUpdateRange(0, this.n * a.itemSize); a.needsUpdate = true; }
  }
  dispose(): void { this.netz.removeFromParent(); this.g.dispose(); (this.netz.material as ShaderMaterial).dispose(); }
}

/** Zeichen über Gebäuden: 0 kein Strom, 1 voll oder gestört, 2 Fund. */
export class Zeichen {
  private readonly ort: InstancedBufferAttribute;
  private readonly g = quad();
  readonly netz: Mesh;
  private n = 0;
  constructor(eltern: Object3D, private readonly platz = 800) {
    const c = document.createElement('canvas'), x = c.getContext('2d')!;
    c.width = 384; c.height = 128;
    const kreis = (i: number, f: string, r: string) => { x.fillStyle = r; x.beginPath(); x.arc(i * 128 + 64, 64, 58, 0, 7); x.fill(); x.fillStyle = f; x.beginPath(); x.arc(i * 128 + 64, 64, 48, 0, 7); x.fill(); };
    kreis(0, '#2c2331', '#f2b134'); x.fillStyle = '#ffc94a'; x.beginPath(); for (const [a, b] of [[74, 22], [38, 72], [60, 72], [52, 108], [92, 54], [68, 54]]) x.lineTo(a, b); x.fill();
    kreis(1, '#d9421f', '#fff4e2'); x.fillStyle = '#fff'; x.beginPath(); x.roundRect(184, 28, 16, 46, 7); x.fill(); x.beginPath(); x.arc(192, 90, 9, 0, 7); x.fill();
    kreis(2, '#2f6d86', '#d6f7ff'); x.fillStyle = '#fff'; x.beginPath(); for (let k = 0; k < 10; k++) { const a = (k / 10) * Math.PI * 2 - Math.PI / 2, r = k % 2 ? 14 : 34; x.lineTo(320 + Math.cos(a) * r, 66 + Math.sin(a) * r); } x.fill();
    const t = new CanvasTexture(c);
    t.colorSpace = SRGBColorSpace;
    this.ort = new InstancedBufferAttribute(new Float32Array(platz * 4), 4);
    this.ort.setUsage(DynamicDrawUsage);
    this.g.setAttribute('aOrt', this.ort);
    this.netz = new Mesh(this.g, new ShaderMaterial({
      transparent: true, depthWrite: false, depthTest: false, blending: NormalBlending, uniforms: { t: { value: t } },
      vertexShader: 'attribute vec4 aOrt; varying vec2 vUv; void main(){ vUv = vec2((position.x * .5 + .5 + aOrt.w) / 3., position.y * .5 + .5); vec4 p = viewMatrix * vec4(aOrt.xyz, 1.); p.xy += position.xy * .26 * clamp(-p.z / 24., .7, 2.4); gl_Position = projectionMatrix * p; }',
      fragmentShader: 'varying vec2 vUv; uniform sampler2D t; void main(){ vec4 c = texture2D(t, vUv); if (c.a < .02) discard; gl_FragColor = c; }',
    }));
    this.netz.frustumCulled = false; this.netz.renderOrder = 9;
    eltern.add(this.netz);
  }
  leere(): void { this.n = 0; }
  lege(o: Vector3, art: number): void { if (this.n < this.platz) this.ort.setXYZW(this.n++, o.x, o.y, o.z, art); }
  schliesse(): void { this.g.instanceCount = this.n; this.netz.visible = this.n > 0; this.ort.needsUpdate = true; }
  dispose(): void { this.netz.removeFromParent(); this.g.dispose(); const m = this.netz.material as ShaderMaterial; m.uniforms.t.value.dispose(); m.dispose(); }
}

/** Schnee, Funkenflug, Staub, Sporen, Regen oder glitzerndes Salz rund um den Blickpunkt. */
export class Wetter {
  readonly netz: Points;
  readonly u: Record<string, { value: unknown }>;
  constructor(eltern: Object3D, id: PlanetId, uhr: { value: number }) {
    const N = 900, p = new Float32Array(N * 3);
    for (let i = 0; i < N * 3; i++) p[i] = wuerfel(i, 77, 3);
    const g = new BufferGeometry();
    g.setAttribute('position', new BufferAttribute(p, 3));
    const [ton, hell, vx, vy, vh, groesse] = ({
      pilz: ['#8dffc8', 2.4, 0.3, 0.12, 0.2, 0.06], kristall: ['#ecc9ff', 2.2, 0.25, 0.1, 0.16, 0.05], sturm: ['#b9cbd9', 0.8, 2.4, 0.6, -11, 0.36], ruinen: ['#e0bd92', 0.9, 1.1, 0.3, 0.12, 0.045],
      eis: ['#ffffff', 1, 0.7, 0.4, -1.1, 0.075], lava: ['#ff8a34', 3.4, 0.3, 0.1, 0.7, 0.05], wueste: ['#f7d79c', 0.9, 3.2, 0.5, 0.1, 0.045], salz: ['#ffffff', 1.6, 0.35, 0.1, 0.12, 0.05] } as const)[id];
    const regen = id === 'sturm', glueht = id === 'lava' || id === 'pilz';
    this.u = { uUhr: uhr, uMitte: { value: new Vector3() }, uOst: { value: new Vector3() }, uAuf: { value: new Vector3() }, uSued: { value: new Vector3() }, uWeg: { value: [0, 0] }, uWeite: { value: 20 }, uTon: { value: farbe.set(ton).multiplyScalar(hell).clone() }, uTempo: { value: new Vector3(vx, vh, vy) }, uGroesse: { value: groesse }, uSicht: { value: 1 }, uSturm: { value: 0 }, /** Zurückgelegte Zeit des Windes: läuft im Unwetter schneller. */ uLauf: { value: 0 }, uTag: { value: 1 }, uHoch: { value: 1000 } };
    this.netz = new Points(g, new ShaderMaterial({
      transparent: true, depthWrite: false, uniforms: this.u,
      vertexShader: `uniform float uUhr, uLauf, uWeite, uGroesse, uSicht, uSturm, uHoch; uniform vec3 uMitte, uOst, uAuf, uSued, uTempo; uniform vec2 uWeg; varying float vA; varying vec3 vZug;
        void main(){ vec3 q = position, v = uTempo; vec3 b = vec3(uWeite, uWeite * .55, uWeite);
          vec3 s = fract(q + (v * uLauf * (.6 + q.yzx * .8) + vec3(sin(uUhr + q.y * 40.) * .3, 0., cos(uUhr * .8 + q.x * 40.) * .3) - vec3(uWeg.x, 0., uWeg.y)) / b);
          vec3 r = (s - vec3(.5, .02, .5)) * b; vec3 w = uMitte + uOst * r.x + uAuf * (r.y - (r.x * r.x + r.z * r.z) / 95.) + uSued * r.z;
          vec4 p = viewMatrix * vec4(w, 1.); gl_Position = projectionMatrix * p; gl_PointSize = clamp(uGroesse * (.6 + q.x) * (1. + uSturm) * uHoch / -p.z, 1., ${regen ? '46.' : '10.'});
          ${regen ? 'vZug = vec3(1., 0., 0.);' : `// Im Sturm ziehen sich die Flocken in Windrichtung lang.
          vec4 p2 = projectionMatrix * viewMatrix * vec4(w + normalize(uOst * (uTempo.x + .6) + uSued * uTempo.z + uAuf * uTempo.y * .3) * .2, 1.); vec2 zug = (p2.xy / p2.w - gl_Position.xy / gl_Position.w) * vec2(projectionMatrix[1][1] / projectionMatrix[0][0], 1.);
          float lang = uSturm * step(.35, q.z) * (2. + q.x * 5.); vZug = vec3(normalize(zug + 1e-6), 1. + lang); gl_PointSize = min(gl_PointSize * .8 * (1. + lang), 90.);`}
          vec3 e = smoothstep(0., .12, s) * smoothstep(1., .88, s); vA = e.x * e.y * e.z * uSicht * (${id === 'salz' || id === 'kristall' ? '.25 + .75 * abs(sin(uUhr * 2. + q.y * 60.))' : glueht ? '.5 + .5 * sin(uUhr * 5. + q.y * 60.)' : '.85'}); }`,
      fragmentShader: `uniform vec3 uTon; uniform float uTag; varying float vA; varying vec3 vZug; void main(){ vec2 c = vec2(gl_PointCoord.x - .5, .5 - gl_PointCoord.y); c = vec2(dot(c, vZug.xy), dot(c, vec2(-vZug.y, vZug.x)) * (vZug.z > 1. ? vZug.z * 1.9 : 1.)); float r = length(c); gl_FragColor = vec4(uTon * ${id === 'lava' ? '1.' : glueht ? '(1. - .75 * uTag)' : '(.42 + .58 * uTag)'}, vA * ${regen ? 'smoothstep(.035, .0, abs(gl_PointCoord.x - .5 - (gl_PointCoord.y - .5) * -.16)) * smoothstep(.5, .1, abs(gl_PointCoord.y - .5)) * .55' : 'smoothstep(.5, .15, r)'}); }`,
    }));
    this.netz.frustumCulled = false; this.netz.renderOrder = 5;
    eltern.add(this.netz);
  }
  dispose(): void { this.netz.removeFromParent(); this.netz.geometry.dispose(); (this.netz.material as ShaderMaterial).dispose(); }
}
