import { AdditiveBlending, BackSide, BufferAttribute, BufferGeometry, Color, FrontSide, Mesh, PMREMGenerator, Points, Scene, ShaderMaterial, SphereGeometry, Vector3 } from 'three';
import type { Texture } from 'three';
import { PLANETEN } from '../daten';
import type { PlanetId } from '../daten';
import type { Buehne } from './buehne';
import { RADIUS } from '../karte';
import { wuerfel } from '../rauschen';
import { textur } from './texturen';

/** Farben der Luft: am Boden, weit oben, am Abend, dazu Sonnenlicht und Sturm. */
export const LUFT: Record<PlanetId, { tag: string; hoch: string; abend: string; sonne: string; sturm: string }> = {
  eis: { tag: '#a9d3ea', hoch: '#3d7fb4', abend: '#f0a27c', sonne: '#fff1dd', sturm: '#c49965' },
  lava: { tag: '#c9583a', hoch: '#5a1f2c', abend: '#ff7a30', sonne: '#ffd9b0', sturm: '#c49965' },
  wueste: { tag: '#f0c088', hoch: '#7fa0b8', abend: '#f07a3c', sonne: '#fff0cf', sturm: '#c49965' },
  salz: { tag: '#f2cbd6', hoch: '#8d7fc0', abend: '#f58ea0', sonne: '#fff2ee', sturm: '#c49965' },
  pilz: { tag: '#93c8b0', hoch: '#2b6470', abend: '#e68ac0', sonne: '#f6ffe4', sturm: '#5c8a78' },
  kristall: { tag: '#c8b2ee', hoch: '#5640a6', abend: '#ff9ad6', sonne: '#fff0ff', sturm: '#8d78c8' },
  sturm: { tag: '#8b9aa6', hoch: '#3f4d59', abend: '#c79a7a', sonne: '#e4edf5', sturm: '#3a4754' },
  ruinen: { tag: '#e3bf9c', hoch: '#667a94', abend: '#ff8f5a', sonne: '#ffeacb', sturm: '#c49965' },
};

/** Himmel, Sonne, Sterne und Lufthülle eines Planeten, von nah und fern. */
export class Himmel {
  readonly u: Record<string, { value: unknown }>;
  private readonly kuppel: Mesh;
  private readonly sterne: Points;
  private readonly wolken: Mesh;

  constructor(szene: Scene, id: PlanetId, sonne: { value: Vector3 }, uhr: { value: number }) {
    const l = LUFT[id];
    this.u = { uSonne: sonne, uUhr: uhr, uTag: { value: new Color(l.tag) }, uHoch: { value: new Color(l.hoch) }, uAbend: { value: new Color(l.abend) }, uLicht: { value: new Color(l.sonne) }, uSturm: { value: 0 }, uSturmton: { value: new Color(l.sturm) }, uBlitz: { value: 0 }, uNebel: { value: new Color() }, uWolken: { value: 0 }, tR: { value: textur('rauschen') } };
    const luft = new ShaderMaterial({
      side: BackSide, depthWrite: false, depthTest: true, uniforms: this.u,
      vertexShader: 'varying vec3 vR; void main(){ vR = position; vec4 p = projectionMatrix * vec4(mat3(viewMatrix) * position, 1.); gl_Position = p.xyww; }',
      fragmentShader: `varying vec3 vR; uniform vec3 uSonne, uTag, uHoch, uAbend, uLicht, uSturmton; uniform float uSturm, uBlitz;
        void main(){
          vec3 d = normalize(vR), o = cameraPosition; float b = dot(o, d), R = ${RADIUS.toFixed(3)};
          vec3 n = b < 0. ? o - d * b : o; float h = length(n) - R, tag = smoothstep(-.18, .3, dot(normalize(n), uSonne));
          float nah = 1. - smoothstep(30., 110., length(o) - R);
          float dunst = exp(-max(h, 0.) / mix(3.2, 15., nah)), s = max(0., dot(d, uSonne));
          vec3 c = mix(uHoch, uTag, smoothstep(.1, .75, dunst)); float abend = tag * (1. - smoothstep(.15, .6, dot(normalize(n), uSonne)));
          c = mix(c, uAbend, abend * .7 * (.4 + .6 * s)) * (tag * 1.25 + .015);
          vec3 raum = vec3(.0065, .004, .012);
          c = mix(raum, c, clamp(dunst * mix(1.1, 1.25, nah), 0., 1.) * (.25 + .75 * tag));
          c += uLicht * (pow(s, 1400.) * 60. + pow(s, 90.) * .5 + pow(s, 9.) * .09 * dunst);
          c = mix(c, uSturmton * (tag + .1), uSturm * .85 * nah);
          c += vec3(.55, .65, .95) * uBlitz * dunst * nah;
          gl_FragColor = vec4(c, 1.);
        }`,
    });
    this.kuppel = new Mesh(new SphereGeometry(1, 48, 32), luft);
    this.kuppel.frustumCulled = false; this.kuppel.renderOrder = -5;

    const N = 2600, p = new Float32Array(N * 3), a = new Float32Array(N);
    for (let i = 0; i < N; i++) {
      const z = wuerfel(i, 1, 1) * 2 - 1, w = wuerfel(i, 2, 1) * Math.PI * 2, r = Math.sqrt(1 - z * z);
      // Zwei von drei Sternen liegen in einem Band wie die Milchstraße.
      const flach = i % 3 ? 0.16 + wuerfel(i, 4, 1) * 0.2 : 1, v = new Vector3(r * Math.cos(w), z * flach, r * Math.sin(w)).normalize().applyAxisAngle(new Vector3(1, 0, 0.4).normalize(), 0.9);
      v.toArray(p, i * 3); a[i] = wuerfel(i, 3, 1);
    }
    const g = new BufferGeometry();
    g.setAttribute('position', new BufferAttribute(p, 3)); g.setAttribute('a', new BufferAttribute(a, 1));
    this.sterne = new Points(g, new ShaderMaterial({
      transparent: true, depthWrite: false, blending: AdditiveBlending, uniforms: this.u,
      vertexShader: `attribute float a; uniform vec3 uSonne; uniform float uUhr, uSturm; varying vec3 vF;
        void main(){ vec3 o = cameraPosition; float R = ${RADIUS.toFixed(3)}, b = dot(o, position); vec3 n = b < 0. ? o - position * b : o;
          float h = length(n) - R, tag = smoothstep(-.18, .3, dot(normalize(n), uSonne)), nah = 1. - smoothstep(30., 110., length(o) - R), hell = 1. - clamp(exp(-max(h, 0.) / mix(3.2, 15., nah)) * 1.3, 0., 1.) * tag;
          vF = mix(vec3(1., .8, .62), vec3(.75, .86, 1.), fract(a * 91.)) * hell * (.35 + 1.6 * pow(a, 6.)) * (.8 + .2 * sin(uUhr * 2. + a * 200.)) * (1. - uSturm * nah);
          vec4 p = projectionMatrix * vec4(mat3(viewMatrix) * position, 1.); gl_Position = p.xyww; gl_PointSize = 1.4 + pow(a, 9.) * 4.; }`,
      fragmentShader: 'varying vec3 vF; void main(){ vec2 p = gl_PointCoord - .5; gl_FragColor = vec4(vF * smoothstep(.5, .1, length(p)), 1.); }',
    }));
    this.sterne.frustumCulled = false; this.sterne.renderOrder = -4;

    // Wolken und Lufthülle, wenn man den ganzen Planeten sieht.
    this.wolken = new Mesh(new SphereGeometry(RADIUS + 5.2, 96, 64), new ShaderMaterial({
      transparent: true, depthWrite: false, side: FrontSide, uniforms: this.u,
      vertexShader: 'varying vec3 vP, vW; void main(){ vP = position; vec4 w = modelMatrix * vec4(position, 1.); vW = w.xyz; gl_Position = projectionMatrix * viewMatrix * w; }',
      fragmentShader: `varying vec3 vP, vW; uniform vec3 uSonne, uTag; uniform float uUhr, uWolken; uniform sampler2D tR;
        void main(){ vec3 n = normalize(vP), w = pow(abs(n), vec3(3.)); w /= w.x + w.y + w.z; vec3 q = n * 1.15; float t = uUhr * .0016;
          vec3 a = texture2D(tR, q.zy * .5 + t).rgb * w.x + texture2D(tR, q.xz * .5 + t).rgb * w.y + texture2D(tR, q.xy * .5 - t).rgb * w.z;
          vec3 b = texture2D(tR, q.zy * 1.6 - t * 2.).rgb * w.x + texture2D(tR, q.xz * 1.6 - t * 2.).rgb * w.y + texture2D(tR, q.xy * 1.6 + t).rgb * w.z;
          float d = smoothstep(.52, .8, a.r * .7 + b.g * .42 + a.b * .06), tag = smoothstep(-.15, .3, dot(n, uSonne)), rand = pow(1. - max(0., dot(n, normalize(cameraPosition - vW))), 3.);
          gl_FragColor = vec4(mix(vec3(1.), uTag, .25 + rand * .75) * (tag * 1.1 + .02), clamp(d * .75 + rand * .7 * tag, 0., .95) * uWolken); }`,
    }));
    this.wolken.renderOrder = 6;
    szene.add(this.kuppel, this.sterne, this.wolken);
  }
  /** fern: 0 am Boden, 1 mit dem ganzen Planeten im Bild. */
  stelleEin(fern: number, sturm: number, blitz = 0): void {
    this.u.uBlitz.value = blitz;
    this.u.uWolken.value = fern;
    this.u.uSturm.value = sturm;
    this.wolken.visible = fern > 0.01;
  }
  dispose(): void { for (const m of [this.kuppel, this.sterne, this.wolken]) { m.geometry.dispose(); (m.material as ShaderMaterial).dispose(); m.removeFromParent(); } }
}


/** Kleine Umgebung für Spiegelungen auf Metall und Wasser: Himmel oben, Boden unten, Sonne schräg. */
export function spiegelwelt(b: Buehne, id: PlanetId): Texture {
  const s = new Scene(), l = LUFT[id], m = new ShaderMaterial({
    side: BackSide, uniforms: { a: { value: new Color(l.tag) }, h: { value: new Color(l.hoch) }, g: { value: new Color(PLANETEN[id].boden) } },
    vertexShader: 'varying vec3 v; void main(){ v = position; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.); }',
    fragmentShader: 'varying vec3 v; uniform vec3 a, h, g; void main(){ vec3 d = normalize(v); vec3 c = d.y > 0. ? mix(a * 1.25, h * .9, pow(d.y, .6)) : g * .45; c += vec3(1., .95, .85) * (pow(max(0., dot(d, normalize(vec3(-.5, .6, .55)))), 60.) * 9. + smoothstep(.93, .97, dot(d, normalize(vec3(.7, .5, .2)))) * 1.4); gl_FragColor = vec4(c, 1.); }',
  }), k = new Mesh(new SphereGeometry(10, 32, 16), m), p = new PMREMGenerator(b.maler);
  s.add(k);
  const t = p.fromScene(s, 0.02).texture;
  p.dispose(); k.geometry.dispose(); m.dispose();
  return t;
}
