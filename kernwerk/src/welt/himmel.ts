import { AdditiveBlending, BackSide, BufferAttribute, BufferGeometry, Color, FrontSide, Mesh, PMREMGenerator, Points, Scene, ShaderMaterial, SphereGeometry, Vector2, Vector3, Vector4 } from 'three';
import type { Texture } from 'three';
import { PLANETEN } from '../daten';
import type { PlanetId } from '../daten';
import type { Buehne } from './buehne';
import { MITTE_X, RADIUS } from '../karte';
import { wuerfel } from '../rauschen';
import { textur } from './texturen';

/** Farben der Luft: am Boden, weit oben, am Abend, dazu Sonnenlicht und Sturm. */
export const LUFT: Record<PlanetId, { tag: string; hoch: string; abend: string; sonne: string; sturm: string }> = {
  eis: { tag: '#a9d3ea', hoch: '#3d7fb4', abend: '#f0a27c', sonne: '#fff1dd', sturm: '#c3d6e4' },
  lava: { tag: '#c9583a', hoch: '#5a1f2c', abend: '#ff7a30', sonne: '#ffd9b0', sturm: '#5b3a38' },
  wueste: { tag: '#f0c088', hoch: '#7fa0b8', abend: '#f07a3c', sonne: '#fff0cf', sturm: '#c49965' },
  salz: { tag: '#f2cbd6', hoch: '#8d7fc0', abend: '#f58ea0', sonne: '#fff2ee', sturm: '#f0d9df' },
  pilz: { tag: '#93c8b0', hoch: '#2b6470', abend: '#e68ac0', sonne: '#f6ffe4', sturm: '#5c8a78' },
  kristall: { tag: '#c8b2ee', hoch: '#5640a6', abend: '#ff9ad6', sonne: '#fff0ff', sturm: '#8d78c8' },
  sturm: { tag: '#8b9aa6', hoch: '#3f4d59', abend: '#c79a7a', sonne: '#e4edf5', sturm: '#3a4754' },
  ruinen: { tag: '#e3bf9c', hoch: '#667a94', abend: '#ff8f5a', sonne: '#ffeacb', sturm: '#c49965' },
};

/** Nachbarn am Himmel: Längengrad (als Feld), Höhe über dem Horizont, Radius in Grad, zwei Farben, Ring. Stark bewölkte Planeten zeigen wenig davon. */
type Nachbar = [feld: number, hoch: number, grad: number, a: string, b: string, ring?: boolean];
const NACHBARN: Record<PlanetId, Nachbar[]> = {
  eis: [[43, 4.5, 8.5, '#d9a066', '#8a5a3c', true], [72, 6, 1.6, '#cfd4d8', '#8d949c'], [130, 2, 4, '#7fb0c8', '#3f6a86'], [220, 3, 6, '#c98a9a', '#6d4a68', true]],
  lava: [[40, 3, 6, '#4a3038', '#241820'], [70, 5, 2, '#d8a27a', '#8a5f48'], [150, 1, 9, '#c96a3a', '#5a2418', true], [235, 4, 3, '#a8a0a8', '#5f5862']],
  wueste: [[44, 4, 3.4, '#e9d9c0', '#a89478'], [72, 7, 1.5, '#d08a5a', '#8a5030'], [120, 1, 9, '#d6b48a', '#9a6c48', true], [215, 3, 5, '#7f9fb0', '#4a6478']],
  salz: [[43, 4.5, 9, '#e8b6cc', '#9a74b0', true], [76, 6, 2, '#f0e6e0', '#b0a0a8'], [140, 3, 4, '#a0b8e0', '#5f6fa8'], [230, 2, 6, '#e0a080', '#94586a']],
  pilz: [[43, 2, 7, '#8fd0b4', '#3a6f78'], [74, 6, 2, '#e8d8a0', '#a08a58'], [140, 1, 9, '#c88ac0', '#5f3f7a', true], [225, 4, 3, '#d0e0d8', '#7a968c']],
  kristall: [[43, 4.5, 9.5, '#b48af0', '#4a2f9a', true], [76, 6, 2.4, '#ffd0ec', '#b070b0'], [135, 3, 5, '#7fd0f0', '#3a6ab0'], [225, 4, 3.5, '#f0e0ff', '#9080c0']],
  sturm: [[43, 3, 7, '#8a98a6', '#46525e', true], [140, 3, 5, '#a89a8a', '#5a5048'], [225, 5, 3, '#c0ccd6', '#76828e'], [74, 6, 1.6, '#d8dde2', '#8a929a']],
  ruinen: [[43, 4.5, 8, '#8fa6b8', '#4a5c74', true], [74, 6, 2.2, '#e0b088', '#9a6a4a'], [135, 3, 5, '#c8745a', '#6a3630'], [225, 2, 7, '#d8c8a8', '#8a785c']],
};
/** Bewölkung von 0 bis 1 und Stärke der Polarlichter. */
const LUFTBILD: Record<PlanetId, [number, number]> = { eis: [0.62, 1], lava: [0.75, 0], wueste: [0.34, 0], salz: [0.58, 0.35], pilz: [0.66, 0.3], kristall: [0.5, 0.9], sturm: [0.95, 0.5], ruinen: [0.55, 0] };
const POLACHSE = new Vector3(0, 1, 0).applyAxisAngle(new Vector3(1, 0, 0.4).normalize(), 0.9);

/** Himmel, Sonne, Sterne und Lufthülle eines Planeten, von nah und fern. */
export class Himmel {
  readonly u: Record<string, { value: unknown }>;
  private readonly kuppel: Mesh;
  private readonly sterne: Points;
  private readonly wolken: Mesh;

  constructor(szene: Scene, id: PlanetId, sonne: { value: Vector3 }, uhr: { value: number }) {
    const l = LUFT[id];
    this.u = { uSonne: sonne, uUhr: uhr, uTag: { value: new Color(l.tag) }, uHoch: { value: new Color(l.hoch) }, uAbend: { value: new Color(l.abend) }, uLicht: { value: new Color(l.sonne) }, uSturm: { value: 0 }, uSturmton: { value: new Color(l.sturm) }, uBlitz: { value: 0 }, uNebel: { value: new Color() }, uWolken: { value: 0 }, tR: { value: textur('rauschen') }, uWetter: { value: new Vector2(...LUFTBILD[id]) }, uBand: { value: POLACHSE },
      ...nachbarn(id) };
    const luft = new ShaderMaterial({
      side: BackSide, depthWrite: false, depthTest: true, uniforms: this.u,
      vertexShader: 'varying vec3 vR; void main(){ vR = position; vec4 p = projectionMatrix * vec4(mat3(viewMatrix) * position, 1.); gl_Position = p.xyww; }',
      fragmentShader: `varying vec3 vR; uniform vec3 uSonne, uTag, uHoch, uAbend, uLicht, uSturmton, uBand, uOrte[4], uAchsen[4], uFarbA[4], uFarbB[4]; uniform vec4 uGroessen[4]; uniform vec2 uWetter; uniform float uSturm, uBlitz, uUhr; uniform sampler2D tR;
        vec3 rund(vec3 p, vec3 r){ vec3 w = pow(abs(r), vec3(5.)); w /= w.x + w.y + w.z; return texture2D(tR, p.zy).rgb * w.x + texture2D(tR, p.xz + .37).rgb * w.y + texture2D(tR, p.xy + .71).rgb * w.z; }
        vec3 rund(vec3 p){ return rund(p, p); }
        // Nachbarplanet, wie ihn die Sonne gerade beleuchtet. w: wie viel er verdeckt.
        vec4 nachbar(vec3 d, vec3 ort, vec3 achse, vec3 a, vec3 b, vec4 g){
          float c = dot(d, ort); if (c < g.y) return vec4(0.);
          vec3 p = (d / c - ort) / g.x; float l = length(p); vec4 z = vec4(0.);
          if (l < 1.02) {
            vec3 N = normalize(p - ort * sqrt(max(0., 1. - l * l))); float br = dot(N, achse), n = texture2D(tR, vec2(br * .7 + g.w, atan(dot(N, cross(achse, ort)), -dot(N, ort)) * .06 + g.w)).r, m = texture2D(tR, vec2(br * 2.6, .3 + g.w) + n * .08).g;
            float licht = smoothstep(-.12, .55, dot(N, uSonne)); vec3 f = mix(b, a, smoothstep(.3, .7, g.z > .5 ? m * .8 + n * .25 : n)) * (.75 + .5 * n);
            z = vec4(f * (licht * 1.03 + .14) + a * pow(1. - max(0., dot(N, -ort)), 3.) * licht * .5, 1. - smoothstep(.985, 1.015, l));
          }
          if (g.z > .5) {
            float s = -dot(p, achse) / dot(ort, achse); vec3 q = p + ort * s; float r = length(q);
            if (r > 1.3 && r < 2.35 && (s < 0. || l > 1.)) { float dicht = texture2D(tR, vec2(r * .9 + g.w, .5)).r * smoothstep(1.3, 1.4, r) * smoothstep(2.35, 2.2, r) * (1. - .85 * smoothstep(.03, .0, abs(r - 1.93)));
              float hell = .95 * smoothstep(-.15, .3, abs(dot(uSonne, achse)) + .2); vec3 zu = q - uSonne * dot(q, uSonne); if (dot(q, uSonne) < 0.) hell *= mix(.35, 1., smoothstep(.6, 1.25, length(zu)));
              float al = clamp(dicht * 1.35, 0., .92); z = vec4(mix(z.rgb * z.a, mix(a, vec3(1., .95, .88), .5) * hell, al), max(z.a, al)); return z; }
          }
          z.rgb *= z.a; return z;
        }
        void main(){
          vec3 d = normalize(vR), o = cameraPosition; float b = dot(o, d), R = ${RADIUS.toFixed(3)};
          vec3 n = b < 0. ? o - d * b : o; float h = length(n) - R, tag = smoothstep(-.3, .3, dot(normalize(n), uSonne));
          float nah = 1. - smoothstep(30., 110., length(o) - R);
          float dunst = exp(-max(h, 0.) / mix(3.2, 9.5, nah)), s = max(0., dot(d, uSonne)); vec3 auf = normalize(o); float steil = dot(d, auf);
          vec3 c = mix(uHoch, uTag, smoothstep(.1, .75, dunst)); float abend = tag * (1. - smoothstep(.15, .6, dot(normalize(n), uSonne)));
          c = mix(c, uAbend, abend * .7 * (.4 + .6 * s)) * (tag * 1.25 + .015);
          vec3 raum = vec3(.0065, .004, .012);
          float band = dot(d, uBand); vec3 nb = rund(d * .55 + uBand * .2), nc = rund(d * 1.7);
          float arm = exp(-band * band * 14.); raum += (mix(uHoch, uAbend, smoothstep(.4, .7, nb.g)) * .15 + .02) * arm * smoothstep(.36, .75, nb.r * .75 + nc.g * .3) * (1. - .75 * smoothstep(.5, .68, nc.b * .5 + nb.g * .5) * smoothstep(.2, .0, abs(band)));
          float deckt = 0.; for (int i = 0; i < 4; i++) { vec4 z = nachbar(d, uOrte[i], uAchsen[i], uFarbA[i], uFarbB[i], uGroessen[i]); raum = mix(raum, z.rgb / max(z.a, .001), z.a); deckt = max(deckt, z.a); }
          float luft = clamp(dunst * mix(1.1, 1.25, nah), 0., 1.) * (.3 + .7 * tag);
          c += uHoch * dunst * nah * .17 * (1. - tag);
          // Tagsüber schimmern die Nachbarn blass durch die Luft.
          c = mix(raum, c, luft) + raum * deckt * luft * tag * .34 * smoothstep(.5, 3.5, h);
          if (nah > .01) {
            // Wolkenbänke: flach am Horizont, zur Sonne hin heller.
            vec3 e = normalize(d - auf * steil), q = e + auf * asin(clamp(steil, -1., 1.)) * 3.4; vec2 zug = vec2(uUhr * .0012, 0.);
            vec3 g = rund(q * .5 + zug.xyx, e), k = rund(q * 1.6 - zug.yxx * 1.7, e), l = rund((q + (uSonne + auf) * .06) * .5 + zug.xyx, e);
            float form = g.r * .62 + k.g * .3 + k.r * .14, voll = mix(uWetter.x, 1., uSturm), wolke = smoothstep(.78 - voll * .42, .96 - voll * .3, form + smoothstep(14., 0., h) * .1) * smoothstep(0., 1.6, h) * exp(-max(0., h - 6.) * .035);
            float hell = clamp(.55 + (g.r - l.r) * 5.5 + (k.g - .5) * .35, 0., 1.);
            vec3 schatten = mix(uHoch * .55 + uTag * .28, uSturmton * .5, uSturm), licht = mix(uTag, vec3(1.), .4) * uLicht * 1.3 + uAbend * abend * .8;
            c = mix(c, mix(schatten, licht, hell) * (tag * 1.05 + .035) + uLicht * pow(s, 24.) * .7 * tag, wolke * nah * .86);
            c += uLicht * pow(s, 60.) * wolke * .8 * tag;
            // Polarlicht bei Nacht
            if (uWetter.y > .01 && tag < .9) { float falte = rund(e * .5 + auf * steil * .12 + uUhr * .0021, e).r, fein = rund(e * 2.6 + falte * .5 + uUhr * .004, e).g, zug2 = exp(-pow((falte - .5 - .02 * sin(uUhr * .11)) * 19., 2.)) + .6 * exp(-pow((falte - .6) * 24., 2.));
              c += mix(vec3(.12, .95, .5), vec3(.55, .2, .95), smoothstep(4., 13., h + fein * 4.)) * zug2 * (.45 + fein) * smoothstep(1.5, 6., h) * exp(-h * .075) * (1. - tag) * uWetter.y * nah * (1. - uSturm) * .55; }
          }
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
      vertexShader: `attribute float a; uniform vec3 uSonne, uOrte[4]; uniform vec4 uGroessen[4]; uniform float uUhr, uSturm; varying vec3 vF;
        void main(){ vec3 o = cameraPosition; float R = ${RADIUS.toFixed(3)}, b = dot(o, position); vec3 n = b < 0. ? o - position * b : o;
          float h = length(n) - R, tag = smoothstep(-.18, .3, dot(normalize(n), uSonne)), nah = 1. - smoothstep(30., 110., length(o) - R), hell = 1. - clamp(exp(-max(h, 0.) / mix(3.2, 9.5, nah)) * 1.3, 0., 1.) * tag;
          for (int i = 0; i < 4; i++) if (dot(position, uOrte[i]) > cos(atan(uGroessen[i].x))) hell = 0.;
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
          float m = max(0., dot(n, normalize(cameraPosition - vW))), tag = smoothstep(-.15, .3, dot(n, uSonne)), form = a.r * .7 + b.g * .42 + a.b * .06, d = smoothstep(.54, .82, form) * smoothstep(.04, .4, m);
          // Zur Sonne hin dünnere Wolken sind hell, dahinter liegt Schatten. Der Dunst läuft zum Rand hin weich ins All aus.
          vec3 v = q + uSonne * .05; float vorn = texture2D(tR, v.zy * .5 + t).r * w.x + texture2D(tR, v.xz * .5 + t).r * w.y + texture2D(tR, v.xy * .5 - t).r * w.z, hell = clamp(.86 + (a.r - vorn) * 2.6 + (b.g - .5) * .3, .5, 1.25);
          float dunst = pow(1. - m, 2.4) * smoothstep(.02, .5, m) * 1.5 * tag, deckt = d * .88;
          vec3 wolke = mix(vec3(1.), uTag, .1) * hell * (tag * 1.22 + .015), luft = uTag * (tag * 1.05 + .01); float al = clamp(deckt + dunst * (1. - deckt), 0., .96);
          gl_FragColor = vec4(mix(luft, wolke, deckt / max(deckt + dunst * (1. - deckt), .001)), al * uWolken); }`,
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

/** Ort und Farbe der Nachbarn als Werte für den Schattierer. Der Blick geht im Spiel nach Norden knapp über den Horizont, dort stehen sie. */
function nachbarn(id: PlanetId): Record<string, { value: unknown }> {
  const l = NACHBARN[id], orte = l.map(([x, hoch]) => { const a = (x - MITTE_X) / RADIUS, t = ((37 - hoch * 1.7) * Math.PI) / 180; return new Vector3(-Math.sin(a) * Math.sin(t), -Math.cos(a) * Math.sin(t), -Math.cos(t)); });
  return {
    uOrte: { value: orte }, uFarbA: { value: l.map((n) => new Color(n[3])) }, uFarbB: { value: l.map((n) => new Color(n[4])) },
    uAchsen: { value: l.map((n, i) => new Vector3(wuerfel(i, 1, 77) - 0.5, wuerfel(i, 2, 77) - 0.5, wuerfel(i, 3, 77) - 0.5).multiplyScalar(0.7).addScaledVector(orte[i], -0.32).add(new Vector3(-orte[i].x * 0.5, -orte[i].y * 0.5, -0.6)).normalize()) },
    // Tangens des Radius, Kosinus der Hülle samt Ring, Ring ja oder nein, Zufall
    uGroessen: { value: l.map((n, i) => { const t = (n[2] * Math.PI) / 180; return new Vector4(Math.tan(t), Math.cos(Math.min(1.4, t * (n[5] ? 2.5 : 1.1))), n[5] ? 1 : 0, wuerfel(i, 5, 77)); }) },
  };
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
