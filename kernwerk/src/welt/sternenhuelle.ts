import { AdditiveBlending, BufferAttribute, BufferGeometry, Color, DoubleSide, Group, Mesh, PlaneGeometry, ShaderMaterial, SphereGeometry, Vector3 } from 'three';
import { textur } from './texturen';

const TAU = Math.PI * 2, RINGE = 3, SPALTEN = 6;
/** Drei Bänder von Süd nach Nord. Gebaut wird zuerst das mittlere, dann unten, dann oben. */
const BAND: [number, number][] = [[-0.32, 0.32], [-1.0, -0.36], [0.36, 1.0]];

/** Eine Sonne, um die Stück für Stück eine Hülle aus 18 Segeln entsteht. */
export class Sternenhuelle {
  readonly gruppe = new Group();
  private readonly drehbar = new Group();
  private readonly segel: Mesh<BufferGeometry, ShaderMaterial>[] = [];
  private readonly sonne: Mesh<SphereGeometry, ShaderMaterial>;
  private readonly schein: Mesh<PlaneGeometry, ShaderMaterial>;
  constructor(private readonly uhr: { value: number }) {
    this.sonne = new Mesh(new SphereGeometry(0.62, 64, 48), new ShaderMaterial({
      uniforms: { tL: { value: textur('lava') }, tR: { value: textur('rauschen') }, uUhr: uhr },
      vertexShader: 'varying vec3 vP, vN; void main(){ vP = position; vN = normalize(normalMatrix * normal); gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.); }',
      fragmentShader: `varying vec3 vP, vN; uniform sampler2D tL, tR; uniform float uUhr;
        void main(){ vec3 q = normalize(vP), w = pow(abs(q), vec3(4.)); w /= w.x + w.y + w.z; float t = uUhr * .01; vec2 z = (texture2D(tR, q.xy * .4 + t).rg - .5) * .16;
          vec3 l = texture2D(tL, q.xy * .8 + z + t).rgb * w.z + texture2D(tL, q.zy * .8 + z - t).rgb * w.x + texture2D(tL, q.xz * .8 + z + t).rgb * w.y;
          float r = max(0., vN.z), k = dot(l, vec3(.4)); vec3 c = mix(vec3(1.9, .55, .12), vec3(3., 1.9, .9), pow(r, 1.4)) * (.55 + k * .9); gl_FragColor = vec4(c, 1.); }`,
    }));
    this.schein = new Mesh(new PlaneGeometry(4.4, 4.4), new ShaderMaterial({
      transparent: true, depthWrite: false, blending: AdditiveBlending, uniforms: { tR: { value: textur('rauschen') }, uUhr: uhr, uOffen: { value: 1 } },
      vertexShader: 'varying vec2 vUv; void main(){ vUv = (uv * 2. - 1.) * 2.2; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.); }',
      fragmentShader: `varying vec2 vUv; uniform sampler2D tR; uniform float uUhr, uOffen; void main(){ float r = length(vUv), a = atan(vUv.y, vUv.x); if (r < .5) discard;
        float s = texture2D(tR, vec2(cos(a), sin(a)) * .5 + r * .05 - uUhr * .006).r; float k = pow(max(0., 1. - (r - .6) / 1.55), 3.2) * (.45 + s * .9);
        gl_FragColor = vec4(vec3(1., .52, .16) * k * uOffen * .95, 1.); }`,
    }));
    this.schein.position.z = -0.7;
    for (let n = 0; n < RINGE * SPALTEN; n++) this.segel.push(this.neuesSegel(n));
    this.gruppe.add(this.schein, this.sonne, this.drehbar);
    this.drehbar.add(...this.segel);
  }
  private neuesSegel(n: number): Mesh<BufferGeometry, ShaderMaterial> {
    const [u, o] = BAND[Math.floor(n / SPALTEN)], s = n % SPALTEN, NU = 20, NV = 10, w0 = (s / SPALTEN) * TAU, breit = TAU / SPALTEN;
    const p: number[] = [], uv: number[] = [], idx: number[] = [];
    for (let j = 0; j <= NV; j++) for (let i = 0; i <= NU; i++) {
      const a = w0 + breit * (0.03 + (i / NU) * 0.94), h = u + (o - u) * (j / NV);
      p.push(Math.cos(h) * Math.cos(a), Math.sin(h), Math.cos(h) * Math.sin(a)); uv.push(i / NU, j / NV);
      if (i < NU && j < NV) { const k = j * (NU + 1) + i; idx.push(k, k + NU + 1, k + 1, k + 1, k + NU + 1, k + NU + 2); }
    }
    const g = new BufferGeometry();
    g.setAttribute('position', new BufferAttribute(new Float32Array(p), 3)); g.setAttribute('uv', new BufferAttribute(new Float32Array(uv), 2)); g.setIndex(idx);
    const m = new Mesh(g, new ShaderMaterial({
      transparent: true, side: DoubleSide, uniforms: { uUhr: this.uhr, uDa: { value: 0 }, uTon: { value: new Color(['#e9b64a', '#7fc4ff', '#5ff5e0'][Math.floor(n / SPALTEN)]) }, uLicht: { value: new Vector3(-0.62, 0.5, 0.75).normalize() } },
      vertexShader: 'varying vec2 vUv; varying vec3 vN, vW; void main(){ vUv = uv; vN = normalize(mat3(modelMatrix) * position); vec4 w = modelMatrix * vec4(position, 1.); vW = w.xyz; gl_Position = projectionMatrix * viewMatrix * w; }',
      // uDa: 0 nur ein Umriss, 1 fertig. Dazwischen wachsen die Waben von unten nach oben.
      fragmentShader: `varying vec2 vUv; varying vec3 vN, vW; uniform float uUhr, uDa; uniform vec3 uTon, uLicht;
        void main(){ vec2 r = min(vUv, 1. - vUv) * vec2(1., .62); float rand = min(r.x, r.y), fw = fwidth(rand); float umriss = 1. - smoothstep(.012, .012 + fw * 1.5, rand);
          vec2 q = vUv * vec2(9., 5.6); q.x += .5 * mod(floor(q.y), 2.); vec2 z = abs(fract(q) - .5); float fuge = smoothstep(.41, .47, max(z.x, z.y)), wert = fract(sin(dot(floor(q), vec2(12.99, 78.2))) * 43758.5);
          float da = uDa >= 1. ? 1. : step(vUv.y * .85 + wert * .15, uDa) * step(.001, uDa);
          vec3 s = normalize(cameraPosition - vW); float innen = step(0., -dot(vN, s)), l = max(0., dot(vN, uLicht)), glanz = pow(max(0., dot(reflect(-uLicht, vN), s)), 24.);
          vec3 aussen = mix(vec3(.035, .045, .09), uTon * .34, .35 + .4 * wert) * (.35 + 1.5 * l) + uTon * glanz * 1.4 + uTon * fuge * (.35 + .3 * sin(uUhr * 1.6 + wert * 6. + vUv.x * 5.));
          vec3 glut = vec3(2.1, .95, .3) * (.45 + .35 * wert) * (1. - fuge * .7);
          vec3 c = mix(aussen, glut, innen); c = mix(c, uTon * 1.3, umriss * .8);
          float a = max(da * mix(1., .9, innen), umriss * (innen > .5 ? .12 : .34)); if (a < .01) discard; gl_FragColor = vec4(mix(uTon * .8, c, da), a); }`,
    }));
    m.renderOrder = 2;
    return m;
  }
  /** n: fertige Abschnitte, teil: Fortschritt des laufenden. */
  stelle(ort: [number, number, number], r: number, n: number, teil: number): void {
    const t = this.uhr.value;
    this.gruppe.visible = true;
    this.gruppe.position.set(...ort); this.gruppe.scale.setScalar(r);
    this.drehbar.rotation.set(0.3 + Math.sin(t * 0.17) * 0.05, t * 0.07, 0.12);
    this.sonne.rotation.y = t * 0.03;
    this.segel.forEach((s, i) => { s.material.uniforms.uDa.value = i < n ? 1 : i === n ? teil * 0.98 : 0; });
    this.schein.material.uniforms.uOffen.value = 1.15 - (n / 18) * 0.7;
  }
}
