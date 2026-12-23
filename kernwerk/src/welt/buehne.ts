import { DepthTexture, HalfFloatType, LinearFilter, Mesh, NearestFilter, NoToneMapping, OrthographicCamera, PCFShadowMap, PerspectiveCamera, PlaneGeometry, Scene, ShaderMaterial, UnsignedIntType, Vector2, WebGLRenderTarget, WebGLRenderer } from 'three';

export type Stil = 'modell' | 'comic' | 'blaupause';
export const STILE: [Stil, string][] = [['modell', 'Modellbau'], ['comic', 'Comic'], ['blaupause', 'Blaupause']];
export type Guete = 'hoch' | 'mittel' | 'niedrig';
export const GUETEN: [Guete, string][] = [['hoch', 'Hoch'], ['mittel', 'Mittel'], ['niedrig', 'Niedrig']];

const VERTEX = 'varying vec2 vUv; void main(){ vUv = uv; gl_Position = vec4(position.xy, 0., 1.); }';
const schritt = (fragment: string, uniforms: Record<string, { value: unknown }>, defines = {}) =>
  new ShaderMaterial({ vertexShader: VERTEX, fragmentShader: fragment, uniforms, defines, depthTest: false, depthWrite: false, toneMapped: false });

const TIEFE = `uniform sampler2D tTiefe; uniform vec2 uNahFern;
float linear(float d){ float z = d * 2. - 1.; return 2. * uNahFern.x * uNahFern.y / (uNahFern.y + uNahFern.x - z * (uNahFern.y - uNahFern.x)); }
float tiefeBei(vec2 p){ return linear(texture2D(tTiefe, p).r); }`;

/** Umgebungsschatten: Wo Dinge eng beieinander stehen, kommt weniger Licht hin. */
const SCHATTEN = `varying vec2 vUv; ${TIEFE} uniform vec2 uTan, uPixel; uniform float uRadius;
vec3 ort(vec2 p){ float z = tiefeBei(p); return vec3((p * 2. - 1.) * uTan * z, -z); }
void main(){
  float roh = texture2D(tTiefe, vUv).r; vec3 p = ort(vUv);
  if (roh > .99999) { gl_FragColor = vec4(1.); return; }
  vec3 l = p - ort(vUv - vec2(uPixel.x, 0.)), r = ort(vUv + vec2(uPixel.x, 0.)) - p, u = p - ort(vUv - vec2(0., uPixel.y)), o = ort(vUv + vec2(0., uPixel.y)) - p;
  vec3 n = normalize(cross(abs(l.z) < abs(r.z) ? l : r, abs(u.z) < abs(o.z) ? u : o));
  float w = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(.06711056, .00583715)))) * 6.2832, s = 0.;
  vec2 q = uRadius / (uTan * -p.z) * .5; q = min(q, vec2(.12));
  for (int i = 0; i < PROBEN; i++) {
    float k = (float(i) + .5) / float(PROBEN), a = w + float(i) * 2.399963;
    vec3 d = ort(vUv + vec2(cos(a), sin(a)) * q * sqrt(k)) - p; float e = length(d);
    s += max(0., dot(n, d / (e + .0001)) - .12) * smoothstep(uRadius * 1.6, uRadius * .2, e);
  }
  gl_FragColor = vec4(vec3(clamp(1. - s / float(PROBEN) * 2.1, 0., 1.)), 1.);
}`;
const RUNTER = `varying vec2 vUv; uniform sampler2D tBild; uniform vec2 uPixel; uniform float uSchwelle;
vec3 hol(vec2 o){ vec3 c = min(texture2D(tBild, vUv + o * uPixel).rgb, vec3(24.)); if (uSchwelle > 0.) { float l = max(c.r, max(c.g, c.b)); c *= smoothstep(uSchwelle, uSchwelle * 1.9, l); } return c; }
void main(){ gl_FragColor = vec4((hol(vec2(0.)) * 4. + hol(vec2(-1.)) + hol(vec2(1.)) + hol(vec2(1., -1.)) + hol(vec2(-1., 1.))) / 8., 1.); }`;
const RAUF = `varying vec2 vUv; uniform sampler2D tBild, tDazu; uniform vec2 uPixel; uniform float uAnteil;
vec3 hol(vec2 o){ return texture2D(tBild, vUv + o * uPixel).rgb; }
void main(){ vec3 c = (hol(vec2(-2., 0.)) + hol(vec2(2., 0.)) + hol(vec2(0., 2.)) + hol(vec2(0., -2.)) + 2. * (hol(vec2(-1.)) + hol(vec2(1.)) + hol(vec2(1., -1.)) + hol(vec2(-1., 1.)))) / 12.;
  gl_FragColor = vec4(texture2D(tDazu, vUv).rgb + c * uAnteil, 1.); }`;
/** Letzter Schritt: alles zusammen, Farbton, und auf Wunsch als Comic oder Blaupause. */
const SCHLUSS = `varying vec2 vUv; ${TIEFE}
uniform sampler2D tBild, tSchatten, tSchein; uniform vec2 uPixel, uSPixel; uniform float uHell, uUhr, uSchein; uniform int uStil; uniform bool uMitSchatten;
vec3 rrt(vec3 v){ vec3 a = v * (v + .0245786) - .000090537, b = v * (.983729 * v + .4329510) + .238081; return a / b; }
vec3 film(vec3 c){ const mat3 A = mat3(.59719,.076,.0284,.35458,.90834,.13383,.04823,.01566,.83777), B = mat3(1.60475,-.10208,-.00327,-.53108,1.10813,-.07276,-.07367,-.00605,1.07602); return clamp(B * rrt(A * c * 1.1), 0., 1.); }
float kante(vec2 p, float w){ // Tiefensprünge und Knicke
  vec2 e = uPixel * w; float m = tiefeBei(p), a = tiefeBei(p + vec2(e.x, 0.)), b = tiefeBei(p - vec2(e.x, 0.)), c = tiefeBei(p + vec2(0., e.y)), d = tiefeBei(p - vec2(0., e.y));
  float z = abs(a + b - 2. * m) + abs(c + d - 2. * m); return smoothstep(.012, .04, z / (m * .22 + 1.)); }
void main(){
  vec3 c = texture2D(tBild, vUv).rgb; float s = 1.;
  if (uMitSchatten) { s = 0.; for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) s += texture2D(tSchatten, vUv + (vec2(float(i), float(j)) - 1.5) * uSPixel).r; s /= 16.; }
  c *= mix(vec3(.42, .38, .5), vec3(1.), s);
  float himmel = step(.99999, texture2D(tTiefe, vUv).r);
  if (uStil == 0) c += texture2D(tSchein, vUv).rgb * uSchein;
  c = film(c * uHell);
  c = pow(c, vec3(1. / 2.2));
  if (uStil == 0) { float l = dot(c, vec3(.3, .59, .11)); // Etwas mehr Tiefe: dunkler im Dunklen, kühle Schatten, warme Lichter.
    c = mix(c, c * c * (3. - 2. * c), .3 * smoothstep(.04, .3, l)); c = mix(vec3(l), c, 1.14); c *= mix(vec3(.965, .985, 1.045), vec3(1.02, 1.004, .975), smoothstep(.1, .8, l)); }
  if (uStil == 1) {
    c += texture2D(tSchein, vUv).rgb * uSchein * .5;
    float l = max(c.r, max(c.g, c.b)), st = floor(l * 5. + .5) / 5.; c *= mix(1., st / max(l, .001), .75 * smoothstep(.1, .3, l)); float g = dot(c, vec3(.3, .59, .11)); c = clamp(mix(vec3(g), c, 1.45), 0., 1.);
    c = mix(c, vec3(.09, .06, .11), kante(vUv, 1.05) * .8);
  }
  if (uStil == 2) {
    float l = dot(c, vec3(.3, .59, .11)), k = max(kante(vUv, 1.2), kante(vUv, .6) * .5); vec2 r = gl_FragCoord.xy / 28.; float papier = max(step(.965, fract(r.x)), step(.965, fract(r.y))) * .045;
    c = mix(vec3(.035, .13, .3), vec3(.13, .34, .6), l * .85) + papier; c = mix(c, vec3(.93, .97, 1.), k * .95 + himmel * smoothstep(.66, .86, l) * .4);
  }
  vec2 v = vUv - .5; c *= 1. - dot(v, v) * (uStil == 0 ? .3 : .22);
  c += (fract(52.98 * fract(dot(gl_FragCoord.xy, vec2(.0671, .00584)))) - .5) / 255.;
  gl_FragColor = vec4(c, 1.);
}`;

/** Zeichnet alle 3D-Szenen in eine Leinwand, mit Nachbearbeitung. */
export class Buehne {
  readonly maler: WebGLRenderer;
  readonly kamera = new PerspectiveCamera(38, 1, 0.5, 1200);
  stil: Stil = 'modell';
  hell = 1;
  private stufe: Guete = 'hoch';
  private readonly flach = new Scene();
  private readonly quad = new Mesh(new PlaneGeometry(2, 2));
  private readonly ortho = new OrthographicCamera(-1, 1, 1, -1, 0, 1);
  private bild!: WebGLRenderTarget;
  private schatten!: WebGLRenderTarget;
  private schein: WebGLRenderTarget[] = [];
  private rauf: WebGLRenderTarget[] = [];
  private readonly mSchatten = schritt(SCHATTEN, { tTiefe: { value: null }, uNahFern: { value: new Vector2() }, uTan: { value: new Vector2() }, uPixel: { value: new Vector2() }, uRadius: { value: 0.7 } }, { PROBEN: 14 });
  private readonly mRunter = schritt(RUNTER, { tBild: { value: null }, uPixel: { value: new Vector2() }, uSchwelle: { value: 0 } });
  private readonly mRauf = schritt(RAUF, { tBild: { value: null }, tDazu: { value: null }, uPixel: { value: new Vector2() }, uAnteil: { value: 0.75 } });
  private readonly mSchluss = schritt(SCHLUSS, { tBild: { value: null }, tTiefe: { value: null }, tSchatten: { value: null }, tSchein: { value: null }, uPixel: { value: new Vector2() }, uSPixel: { value: new Vector2() }, uNahFern: { value: new Vector2() }, uHell: { value: 1 }, uUhr: { value: 0 }, uSchein: { value: 0.5 }, uStil: { value: 0 }, uMitSchatten: { value: true } });

  constructor(leinwand: HTMLCanvasElement) {
    this.maler = new WebGLRenderer({ canvas: leinwand, antialias: false, powerPreference: 'high-performance' });
    this.maler.toneMapping = NoToneMapping;
    this.maler.shadowMap.enabled = true;
    this.maler.shadowMap.type = PCFShadowMap;
    this.maler.info.autoReset = false;
    this.quad.frustumCulled = false;
    this.flach.add(this.quad);
  }
  get guete(): Guete { return this.stufe; }
  set guete(g: Guete) { this.stufe = g; this.groesse(); }

  groesse(): void {
    const d = Math.min(devicePixelRatio || 1, { hoch: 2, mittel: 1.25, niedrig: 1 }[this.stufe]) * (this.stufe === 'niedrig' ? 0.8 : 1);
    this.maler.setPixelRatio(d);
    this.maler.setSize(innerWidth, innerHeight, false);
    const b = Math.max(2, Math.floor(innerWidth * d)), h = Math.max(2, Math.floor(innerHeight * d));
    for (const z of [this.bild, this.schatten, ...this.schein, ...this.rauf]) { z?.depthTexture?.dispose(); z?.dispose(); }
    const tiefe = new DepthTexture(b, h, UnsignedIntType);
    tiefe.minFilter = tiefe.magFilter = NearestFilter;
    this.bild = new WebGLRenderTarget(b, h, { type: HalfFloatType, samples: this.stufe === 'niedrig' ? 0 : 4, depthTexture: tiefe });
    this.schatten = new WebGLRenderTarget(b >> 1, h >> 1, { depthBuffer: false });
    const ziel = (n: number) => new WebGLRenderTarget(Math.max(1, b >> n), Math.max(1, h >> n), { type: HalfFloatType, depthBuffer: false, minFilter: LinearFilter, magFilter: LinearFilter });
    this.schein = [1, 2, 3, 4, 5].map(ziel);
    this.rauf = [1, 2, 3, 4].map(ziel);
    this.kamera.aspect = innerWidth / innerHeight;
    this.kamera.updateProjectionMatrix();
  }
  private mal(m: ShaderMaterial, ziel: WebGLRenderTarget | null): void {
    this.quad.material = m;
    this.maler.setRenderTarget(ziel);
    this.maler.render(this.flach, this.ortho);
  }

  male(szene: Scene, uhr: number, kamera = this.kamera, ecken = true): void {
    const { maler, bild } = this, { width: b, height: h } = bild;
    maler.info.reset();
    maler.setRenderTarget(bild);
    maler.clear();
    maler.render(szene, kamera);
    const nf = [kamera.near, kamera.far] as const, tan = Math.tan((kamera.fov * Math.PI) / 360), eng = ecken && this.stufe !== 'niedrig';
    if (eng) {
      const u = this.mSchatten.uniforms;
      u.tTiefe.value = bild.depthTexture; u.uNahFern.value.set(...nf); u.uTan.value.set(tan * kamera.aspect, tan); u.uPixel.value.set(1 / b, 1 / h);
      this.mal(this.mSchatten, this.schatten);
    }
    let von = bild;
    this.schein.forEach((z, i) => {
      const u = this.mRunter.uniforms;
      u.tBild.value = von.texture; u.uPixel.value.set(0.5 / z.width, 0.5 / z.height); u.uSchwelle.value = i ? 0 : 1.55; // Schnee in der Sonne soll nicht milchig strahlen, nur Glut und Lampen.
      this.mal(this.mRunter, z);
      von = z;
    });
    for (let i = 3; i >= 0; i--) {
      const u = this.mRauf.uniforms, z = this.rauf[i];
      u.tBild.value = von.texture; u.tDazu.value = this.schein[i].texture; u.uPixel.value.set(0.5 / von.width, 0.5 / von.height);
      this.mal(this.mRauf, z);
      von = z;
    }
    const u = this.mSchluss.uniforms;
    u.tBild.value = bild.texture; u.tTiefe.value = bild.depthTexture; u.tSchatten.value = this.schatten.texture; u.tSchein.value = von.texture;
    u.uPixel.value.set(1 / b, 1 / h); u.uSPixel.value.set(1 / this.schatten.width, 1 / this.schatten.height); u.uNahFern.value.set(...nf);
    u.uHell.value = this.hell; u.uUhr.value = uhr; u.uStil.value = STILE.findIndex(([s]) => s === this.stil); u.uMitSchatten.value = eng;
    this.mal(this.mSchluss, null);
  }

  /** Kleines Bild einer Szene mit durchsichtigem Grund, zum Beispiel für die Bauleiste. */
  foto(szene: Scene, kamera: PerspectiveCamera, b: number, h: number): HTMLCanvasElement {
    const z = new WebGLRenderTarget(b * 2, h * 2, { samples: 4 }), daten = new Uint8Array(b * h * 16), { maler } = this;
    const alt = maler.getClearAlpha();
    maler.setClearColor(0, 0);
    maler.setRenderTarget(z);
    maler.clear();
    maler.render(szene, kamera);
    maler.readRenderTargetPixels(z, 0, 0, b * 2, h * 2, daten);
    maler.setRenderTarget(null);
    maler.setClearColor(0, alt);
    z.dispose();
    const c = document.createElement('canvas'), x = c.getContext('2d')!, bild = x.createImageData(b * 2, h * 2);
    c.width = b * 2; c.height = h * 2;
    for (let j = 0; j < h * 2; j++) for (let i = 0; i < b * 2; i++) {
      const n = (j * b * 2 + i) * 4, m = ((h * 2 - 1 - j) * b * 2 + i) * 4, a = daten[n + 3] / 255 || 1;
      for (let k = 0; k < 3; k++) bild.data[m + k] = Math.pow(Math.min(1, daten[n + k] / 255 / a), 1 / 2.2) * 255;
      bild.data[m + 3] = daten[n + 3];
    }
    x.putImageData(bild, 0, 0);
    return c;
  }
}
