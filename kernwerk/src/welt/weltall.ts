import { AdditiveBlending, BackSide, BufferGeometry, Color, ConeGeometry, CylinderGeometry, DirectionalLight, DoubleSide, Group, HemisphereLight, InstancedMesh, LatheGeometry, Matrix4, Mesh, MeshBasicMaterial, MeshStandardMaterial, PerspectiveCamera, Plane, PlaneGeometry, PointLight, Quaternion, Scene, ShaderMaterial, SphereGeometry, TorusGeometry, Vector2, Vector3 } from 'three';
import type { Material, Texture } from 'three';
import { PLANETEN } from '../daten';
import type { PlanetId } from '../daten';
import type { Fabrik } from '../fabrik';
import { NORD, RADIUS, SUED, feld, ladeKarte } from '../karte';
import type { Buehne } from './buehne';
import { Former } from './former';
import { Gelaende } from './gelaende';
import { LUFT, spiegelwelt } from './himmel';
import { rakete } from './modelle';
import { Umwelt } from './stoff';
import { Sternenhuelle } from './sternenhuelle';
import { textur } from './texturen';

const TAU = Math.PI * 2, SONNE = new Vector3(-0.62, 0.5, 0.75).normalize();
/** Reihenfolge der zwölf Schächte rund um den Planeten, als Uhrzeiten. */
const UHRZEITEN = [0, 6, 3, 9, 1, 7, 4, 10, 2, 8, 5, 11];
/** Texturen der Schichten von außen nach innen, dazu ob sie glühen oder glänzen. */
const SCHICHTBILD: Record<PlanetId, [string, string, number, number][]> = {
  eis: [['eis', '#e8f6ff', 0.4, 0], ['wellen', '#2f86b4', 0.15, 0.12], ['fels', '#b39aa6', 0.9, 0]],
  lava: [['basalt', '#d8b4b0', 0.9, 0], ['lava', '#ffffff', 0.8, 1.5], ['fels', '#c0584a', 0.9, 0.06]],
  wueste: [['sand', '#ffffff', 0.9, 0], ['sandstein', '#e8b088', 0.9, 0], ['fels', '#a86a5a', 0.9, 0]],
  salz: [['salz', '#ffffff', 0.7, 0], ['rosa', '#e79ac0', 0.25, 0.08], ['fels', '#a67ba8', 0.9, 0]],
  pilz: [['moos', '#ffffff', 0.95, 0], ['myzel', '#8fd0b8', 0.8, 0.25], ['fels', '#8d6fa0', 0.9, 0]],
  kristall: [['amethyst', '#ffffff', 0.25, 0.05], ['geode', '#c9a8ff', 0.2, 0.3], ['amethyst', '#6a55a0', 0.3, 0.05]],
  sturm: [['schiefer', '#ffffff', 0.5, 0], ['wellen', '#a9b6c0', 0.12, 0.05], ['fels', '#8f6a62', 0.8, 0]],
  ruinen: [['truemmer', '#ffffff', 0.9, 0], ['platten', '#7fb0ac', 0.6, 0.1], ['fels', '#80768c', 0.7, 0]],
};
const RAND = 'varying vec3 vN, vW; void main(){ vN = normalize(mat3(modelMatrix) * normal); vec4 w = modelMatrix * vec4(position, 1.); vW = w.xyz; gl_Position = projectionMatrix * viewMatrix * w; }';
const uhr = { value: 0 };

/** Aufgeschnittenes Inneres: Stufen nach innen, in der Mitte der glühende Kern. */
class Innenleben {
  readonly gruppe = new Group();
  private readonly weg: { dispose(): void }[] = [];
  constructor(id: PlanetId, halb: boolean) {
    const Ls = PLANETEN[id].schichten, tief = halb ? 0 : 0.055, bogen = halb ? Math.PI : TAU;
    SCHICHTBILD[id].forEach(([bild, ton, rauh, glut], k) => {
      const a = Ls[k + 1][2], b = k ? Ls[k][2] : 0.993, z = -k * tief, t = bild === 'wellen' ? null : textur(bild);
      const m = new MeshStandardMaterial({ map: t, color: ton, roughness: rauh, side: DoubleSide, emissive: glut ? '#ffffff' : '#000000', emissiveMap: glut ? t ?? textur('rauschen') : null, emissiveIntensity: glut });
      if (!t) m.emissive.set(ton);
      else { m.normalMap = textur(`${bild}-n`); m.normalScale.set(1.1, 1.1); }
      // Zum Kern hin glüht das Gestein, an den Stufen liegt Schatten.
      const kern = Ls[3][2];
      m.customProgramCacheKey = () => 'schicht';
      m.onBeforeCompile = (s) => {
        Object.assign(s.uniforms, { uUhr: uhr, uInnen: { value: a }, uAussen: { value: b }, uKern: { value: kern }, tRausch: { value: textur('rauschen') } });
        s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nvarying vec3 vSchnitt;').replace('#include <begin_vertex>', '#include <begin_vertex>\nvSchnitt = position;');
        s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nvarying vec3 vSchnitt; uniform float uUhr, uInnen, uAussen, uKern; uniform sampler2D tRausch;')
          .replace('#include <emissivemap_fragment>', `#include <emissivemap_fragment>
            { float r = length(vSchnitt.xy), w = atan(vSchnitt.y, vSchnitt.x); vec4 n = texture2D(tRausch, vSchnitt.xy * .55), fein = texture2D(tRausch, vSchnitt.xy * 2.1 + .3);
              float rand = smoothstep(0., .05 + n.r * .04, uAussen - r), lage = sin((r + (n.g - .5) * .09) * 120.) * .5 + .5;
              float ab = .42 + .58 * rand; ab *= .82 + .18 * lage; diffuseColor.rgb *= ab; totalEmissiveRadiance *= .35 + .65 * ab;
              float nah = exp(-(r - uKern) * 7.) * (.75 + .25 * sin(uUhr * 1.7 + n.b * 9.));
              float ader = pow(1. - abs(n.r - fein.g * .35 - .32) * 2., 14.) * smoothstep(uKern + .42, uKern + .02, r);
              totalEmissiveRadiance += vec3(1., .34, .07) * nah * (.35 + n.g * .7) * .9 + vec3(1., .5, .14) * ader * 1.5; }`);
      };
      this.weg.push(m);
      for (const p of [[[a, z], [b, z]], [[a, z - (k < 2 ? tief : halb ? 0 : 0.2)], [a, z]]]) {
        const g = new LatheGeometry(p.map(([r, y]) => new Vector2(r, y)), 96, 0, bogen).rotateX(Math.PI / 2), o = g.attributes.position, u = g.attributes.uv;
        for (let i = 0; i < o.count; i++) u.setXY(i, o.getX(i) * 2.4 + o.getZ(i) * 3, o.getY(i) * 2.4);
        g.computeVertexNormals();
        const netz = new Mesh(g, m);
        this.weg.push(g);
        this.gruppe.add(netz);
      }
    });
    const kr = Ls[3][2], kern = new Mesh(new SphereGeometry(kr * 0.97, 48, 32), kernstoff(Ls[3][1])), licht = new PointLight('#ff9a4a', 5, 0, 0);
    kern.position.z = -0.06;
    licht.position.z = 0.32;
    this.licht = licht;
    this.weg.push(kern.geometry, kern.material as Material);
    this.gruppe.add(kern, licht);
  }
  readonly licht: PointLight;
  /** Das Kernlicht reicht nur bis zum Rand des Planeten. */
  weite(r: number): void { this.licht.distance = r * 1.15; }
  dispose(): void { for (const w of this.weg) w.dispose(); }
}
const kernstoff = (ton: string) => new ShaderMaterial({
  uniforms: { tL: { value: textur('lava') }, uUhr: uhr, uTon: { value: new Color(ton) } },
  vertexShader: 'varying vec3 vP, vN; void main(){ vP = position; vN = normalize(normalMatrix * normal); gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.); }',
  fragmentShader: `varying vec3 vP, vN; uniform sampler2D tL; uniform float uUhr; uniform vec3 uTon;
    void main(){ vec3 q = normalize(vP), w = pow(abs(q), vec3(3.)); w /= w.x + w.y + w.z; float t = uUhr * .015;
      vec3 l = texture2D(tL, q.xy * .7 + t).rgb * w.z + texture2D(tL, q.zy * .7 - t).rgb * w.x + texture2D(tL, q.xz * .7 + t).rgb * w.y;
      float r = max(0., vN.z), p = .92 + .08 * sin(uUhr * 2.); gl_FragColor = vec4((uTon * (.5 + 1.1 * r * r) + l * 1.1 + vec3(1., .85, .5) * pow(r, 5.) * 1.3) * p, 1.); }`,
});

/** Ein Planet im All: das echte Gelände des Spiels, Wolken und Lufthülle. Auf Wunsch aufgeschnitten. */
class Globus {
  readonly gruppe = new Group();
  readonly gelaende: Gelaende;
  private readonly w: Umwelt;
  private readonly drehbar = new Group();
  private readonly wolken: Mesh<SphereGeometry, ShaderMaterial>;
  private readonly luft: Mesh<SphereGeometry, ShaderMaterial>;
  private readonly schleier: Mesh<SphereGeometry, MeshBasicMaterial>;
  private readonly innen: Innenleben[] = [];
  private readonly ebenen: Plane[] = [];
  private staedte = -1;
  /** Auf der Nachtseite leuchten die Fabriken wie Städte. */
  private zeigeStaedte(f: Fabrik): void {
    if (this.staedte === f.gebaeude.length) return;
    this.staedte = f.gebaeude.length;
    const t = this.w.u.tLicht.value, d = t.image.data as Uint8Array;
    d.fill(0);
    for (const g of f.gebaeude) if (g.typ !== 'band') for (let j = -1; j < 3; j++) for (let i = -1; i < 3; i++) {
      const y = g.y + j, n = y < NORD || y >= SUED ? -1 : feld(g.x + i, y) * 4, k = i < 0 || j < 0 || i > 1 || j > 1 ? 0.35 : 1;
      if (n >= 0) { d[n] = Math.min(255, d[n] + 230 * k); d[n + 1] = Math.min(255, d[n + 1] + 150 * k); d[n + 2] = Math.min(255, d[n + 2] + 70 * k); }
    }
    t.needsUpdate = true;
    this.w.u.uLampen.value = 5;
  }
  constructor(readonly id: PlanetId, system: number, f: Fabrik | undefined, readonly schnitt: '' | 'keil' | 'scheibe') {
    const p = PLANETEN[id], w = (this.w = new Umwelt(id));
    w.u.uErz.value = (['erz', 'roh', 'eigen'] as const).map((r) => new Color(p.farben[r][0]));
    w.u.uNachtfarbe.value.setRGB(p.nacht[0] / 255, p.nacht[1] / 255, p.nacht[2] / 255, 'srgb').multiplyScalar(5);
    const g = (this.gelaende = new Gelaende(f?.karte ?? ladeKarte(id, system), w, 1, f?.umbau ?? null));
    this.drehbar.add(g.gruppe);
    g.gruppe.scale.setScalar(1 / RADIUS);
    g.gruppe.traverse((o) => { o.frustumCulled = false; });
    this.wolken = new Mesh(new SphereGeometry(1.075, 64, 48), new ShaderMaterial({
      transparent: true, depthWrite: false, clipping: true, uniforms: { tR: { value: textur('rauschen') }, uUhr: uhr, uSonne: { value: SONNE }, uTon: { value: new Color(LUFT[id].tag) }, uDichte: { value: { eis: 0.95, lava: 0.7, wueste: 0.45, salz: 0.7, pilz: 0.6, kristall: 0.4, sturm: 1.25, ruinen: 0.5 }[id] } },
      vertexShader: `#include <clipping_planes_pars_vertex>\nvarying vec3 vP, vN, vW; void main(){ vP = position; vN = normalize(mat3(modelMatrix) * normal); vec4 mvPosition = modelViewMatrix * vec4(position, 1.); vW = (modelMatrix * vec4(position, 1.)).xyz; gl_Position = projectionMatrix * mvPosition;\n#include <clipping_planes_vertex>\n}`,
      fragmentShader: `#include <clipping_planes_pars_fragment>\nvarying vec3 vP, vN, vW; uniform sampler2D tR; uniform float uUhr, uDichte; uniform vec3 uSonne, uTon;
        void main(){
          #include <clipping_planes_fragment>
          vec3 n = normalize(vP), w = pow(abs(n), vec3(3.)), q = n * 1.15; w /= w.x + w.y + w.z; float t = uUhr * .002;
          float zug = texture2D(tR, q.xy * .3 + q.z * .21).b - .5; q += (vec3(texture2D(tR, q.zy * .8).b, texture2D(tR, q.xz * .8).b, texture2D(tR, q.xy * .8).b) - .5) * .34 + vec3(q.y, -q.x, 0.) * zug * .5;
          float a = dot(vec3(texture2D(tR, q.zy * .5 + t).r, texture2D(tR, q.xz * .5 + t).r, texture2D(tR, q.xy * .5 - t).r), w), b = dot(vec3(texture2D(tR, q.zy * 1.6 - t * 2.).g, texture2D(tR, q.xz * 1.6 - t).g, texture2D(tR, q.xy * 1.6 + t).g), w);
          float d = smoothstep(.54, .84, a * .75 + b * .42), tag = smoothstep(-.12, .35, dot(vN, uSonne)), rand = max(0., dot(vN, normalize(cameraPosition - vW)));
          float dicke = smoothstep(.6, 1., a * .75 + b * .42), saum = pow(1. - rand, 2.6);
          vec4 wolke = vec4(mix(vec3(1.02), uTon, .12) * (.72 + .5 * dicke) * (tag * 1.25 + .012), d * uDichte * smoothstep(.02, .35, rand));
          float da = saum * tag * .8; gl_FragColor = vec4(mix(wolke.rgb, uTon * 1.15 * tag, da / max(da + wolke.a, .001) * .9), clamp(wolke.a + da, 0., 1.)); }`,
    }));
    this.drehbar.add(this.wolken);
    this.luft = new Mesh(new SphereGeometry(1.16, 64, 48), new ShaderMaterial({
      transparent: true, depthWrite: false, side: BackSide, blending: AdditiveBlending, uniforms: { uTon: { value: new Color(p.schein) }, uSonne: { value: SONNE } }, vertexShader: RAND,
      fragmentShader: `varying vec3 vN, vW; uniform vec3 uTon, uSonne; void main(){ float c = clamp(-dot(normalize(vN), normalize(cameraPosition - vW)) / .507, 0., 1.), tag = smoothstep(-.55, .7, dot(normalize(vN), uSonne)); gl_FragColor = vec4(uTon * pow(c, 3.2) * (.05 + tag * .95) * .85, 1.); }`,
    }));
    this.luft.renderOrder = -1;
    this.schleier = new Mesh(new SphereGeometry(1.12, 48, 32), new MeshBasicMaterial({ color: '#120c1a', transparent: true, opacity: 0.62, depthWrite: false }));
    this.schleier.renderOrder = 5;
    this.gruppe.add(this.drehbar, this.luft, this.schleier);
    if (schnitt) {
      // Keil: Ein Viertel fehlt, zwei halbe Scheiben liegen frei. Scheibe: Die vordere Hälfte fehlt.
      const winkel = schnitt === 'keil' ? [0.36, -0.7] : [-0.3];
      for (const [i, a] of winkel.entries()) {
        const n = new Innenleben(id, schnitt === 'keil');
        n.gruppe.rotation.set(schnitt === 'keil' ? 0 : -0.16, a, 0);
        if (schnitt === 'keil') n.gruppe.scale.x = i ? 1 : -1;
        if (i) n.licht.visible = false;
        this.innen.push(n);
        this.gruppe.add(n.gruppe);
        this.ebenen.push(new Plane());
      }
      for (const m of [g.boden, g.nass, this.wolken.material]) { m.clippingPlanes = this.ebenen; m.clipIntersection = schnitt === 'keil'; }
      g.boden.side = DoubleSide;
    }
  }
  stelle(x: number, y: number, r: number, dreh: number, dunkel: boolean, f?: Fabrik): void {
    const { gruppe: G, drehbar: D } = this;
    G.visible = true;
    G.position.set(x, y, 0); G.scale.setScalar(r);
    // Norden zeigt nach oben, leicht zum Betrachter geneigt.
    D.quaternion.setFromAxisAngle(X, 0.3).multiply(q.setFromAxisAngle(Y, dreh)).multiply(q.setFromAxisAngle(X, -Math.PI / 2));
    this.w.u.uLage.value.setFromMatrix4(M.makeRotationFromQuaternion(D.quaternion));
    this.w.u.uSonne.value.copy(SONNE).applyQuaternion(q.copy(D.quaternion).invert());
    this.w.u.uUhr.value = uhr.value;
    this.schleier.visible = dunkel;
    if (f) { this.zeigeStaedte(f); this.gelaende.setzeBreite(f.wegBreite); this.gelaende.schritt(9); this.gelaende.glut.value = this.id === 'lava' ? (f.glut ? 1 : Math.max(0, 1 - f.anteilTiefe * 1.05)) : 1; }
    G.updateMatrixWorld(true);
    this.innen.forEach((n, i) => {
      n.weite(r);
      this.ebenen[i].normal.set(0, 0, -1).applyQuaternion(n.gruppe.quaternion);
      this.ebenen[i].setFromNormalAndCoplanarPoint(this.ebenen[i].normal, G.position);
    });
  }
  get lageInnen(): Group { return this.innen[0].gruppe; }
  dispose(): void { this.gruppe.removeFromParent(); this.gelaende.dispose(); this.w.dispose(); for (const n of this.innen) n.dispose(); for (const m of [this.wolken, this.luft, this.schleier]) { m.geometry.dispose(); (m.material as Material).dispose(); } }
}
const X = new Vector3(1, 0, 0), Y = new Vector3(0, 1, 0), q = new Quaternion(), M = new Matrix4(), v = new Vector3(), eins = new Vector3();

/** Ein Schacht: Rohr von der Oberfläche nach innen, oben der Bohrturm, unten die Krone. */
class Schacht {
  readonly gruppe = new Group();
  private readonly rohr: Mesh<CylinderGeometry, MeshStandardMaterial>;
  private readonly krone: Mesh;
  private readonly ringe: InstancedMesh;
  constructor(i: number, geteilt: { rohr: CylinderGeometry; krone: ConeGeometry; ring: TorusGeometry; turm: BufferGeometry; lack: Material; gold: Material; rot: Material }) {
    this.rohr = new Mesh(geteilt.rohr, new MeshStandardMaterial({ color: '#a9a3b2', roughness: 0.35, metalness: 0.6, emissive: '#ff7a24', emissiveIntensity: 0 }));
    this.krone = new Mesh(geteilt.krone, geteilt.rot);
    this.ringe = new InstancedMesh(geteilt.ring, geteilt.gold, 16);
    const turm = new Mesh(geteilt.turm, geteilt.lack);
    turm.position.y = 1.0; turm.scale.setScalar(0.062);
    this.gruppe.add(this.rohr, this.krone, this.ringe, turm);
    this.gruppe.rotation.z = -(UHRZEITEN[i] * TAU) / 12;
    this.gruppe.position.z = 0.012;
  }
  stelle(d: number, kr: number, dreht: number): void {
    this.gruppe.visible = d > 0;
    if (d <= 0) return;
    const ende = 1 + (kr * 0.86 - 1) * d, l = 1.01 - ende, fertig = d >= 1;
    this.rohr.scale.set(1, l, 1); this.rohr.position.y = ende + l / 2;
    this.rohr.material.emissiveIntensity = fertig ? 1.6 + 0.5 * Math.sin(uhr.value * 3) : 0;
    this.krone.visible = !fertig;
    this.krone.position.y = ende - 0.02; this.krone.rotation.set(Math.PI, dreht, 0);
    let n = 0;
    for (let k = ende + 0.05; k < 1 && n < 16; k += 0.055) {
      // Fertige Schächte pumpen Energie nach oben, sichtbar als wandernde Ringe.
      const y = fertig ? ende + ((k - ende + uhr.value * 0.12) % Math.max(0.05, 1 - ende)) : k;
      this.ringe.setMatrixAt(n++, M.makeRotationX(Math.PI / 2).setPosition(0, y, 0));
    }
    this.ringe.count = n; this.ringe.instanceMatrix.needsUpdate = true;
  }
}

/** Bühnenbild im All für Startbildschirm, Sternenkarte und Kernansicht. Eine Einheit ist ein Bildpunkt, so passt es zu den Knöpfen der Seite. */
export class Weltall {
  readonly szene = new Scene();
  private readonly kam = new PerspectiveCamera(24, 1, 1, 10000);
  private readonly globen = new Map<string, Globus>();
  private readonly sonne = new DirectionalLight('#fff3e2', 5.4);
  private readonly fuell = new HemisphereLight('#8f9fff', '#6a3a4c', 0.7);
  private readonly schaechte: Schacht[] = [];
  private readonly lichter: InstancedMesh;
  private zahlLichter = 0;
  private readonly tor = new Group();
  private readonly segmente: Mesh[] = [];
  private readonly wirbel: Mesh<PlaneGeometry, ShaderMaterial>;
  private readonly schiffe: Mesh[] = [];
  private zahlSchiffe = 0;
  private readonly ringe: Mesh[] = [];
  private zahlRinge = 0;
  private readonly schiffform: BufferGeometry;
  private readonly lack = new MeshStandardMaterial({ vertexColors: true, roughness: 0.45, metalness: 0.25 });
  private readonly matt = new MeshStandardMaterial({ color: '#3b3046', roughness: 0.9 });
  private readonly gold = new MeshStandardMaterial({ color: '#f2b134', roughness: 0.3, metalness: 0.5, emissive: '#f2b134', emissiveIntensity: 0.5 });
  private umgebung: Texture | null = null;

  constructor(private readonly buehne: Buehne) {
    buehne.maler.localClippingEnabled = true;
    this.sonne.position.copy(SONNE).multiplyScalar(1000);
    const grund = new Mesh(new PlaneGeometry(2, 2), new ShaderMaterial({
      depthWrite: false, depthTest: false, uniforms: { tR: { value: textur('rauschen') }, uUhr: uhr, uSeite: { value: 1 } },
      vertexShader: 'varying vec2 vUv; void main(){ vUv = uv; gl_Position = vec4(position.xy, 1., 1.); }',
      fragmentShader: `varying vec2 vUv; uniform sampler2D tR; uniform float uUhr, uSeite;
        float wurf(vec2 p){ return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
        float sterne(vec2 p, float dichte){ vec2 z = floor(p), o = fract(p) - .5; float w = wurf(z); vec2 v = vec2(wurf(z + 3.1), wurf(z + 7.7)) * .7 - .35; return w > dichte ? smoothstep(.09 * (w - dichte) / (1. - dichte) + .03, 0., length(o - v)) * (.4 + .6 * abs(sin(uUhr * (.3 + w) + w * 90.))) : 0.; }
        void main(){ vec2 p = vec2(vUv.x * uSeite, vUv.y); vec2 z = p + (texture2D(tR, p * .13 + uUhr * .0004).rg - .5) * .5;
          float a = texture2D(tR, z * .22 + .1).r, b = texture2D(tR, z * .5 - .2).g, c = texture2D(tR, z * .11 + .55).b, band = exp(-pow((p.y - .5 - (p.x - uSeite * .5) * .34) * 2.1, 2.));
          float n = smoothstep(.42, .95, a * .7 + b * .4) * (.25 + band);
          vec3 f = vec3(.0075, .0048, .0125) + mix(vec3(.105, .03, .12), vec3(.018, .075, .14), smoothstep(.35, .65, c)) * n + vec3(.13, .042, .02) * pow(n, 3.) * .8;
          f += vec3(.9, .93, 1.) * (sterne(p * 46., .86) * .7 + sterne(p * 24. + 9., .93) * 1.6 + sterne(p * 110., .8) * .22 * (.4 + band)); gl_FragColor = vec4(f, 1.); }`,
    }));
    grund.frustumCulled = false; grund.renderOrder = -10;
    this.grund = grund;
    this.szene.add(grund, this.sonne, this.fuell);

    const form = new Former(true);
    rakete(form, 2.4, 0.5);
    this.schiffform = form.fertig().teile[0].geo.translate(0, -1.2, 0);
    const turm = new Former(true);
    turm.kasten(0, 0, 0, 1.6, 0.35, 1.2, 'dunkel').kasten(0, 0.35, 0, 1.2, 0.5, 0.9, 'hell');
    for (const [a, b] of [[-0.5, -0.4], [0.5, -0.4], [-0.5, 0.4], [0.5, 0.4]]) turm.stab([a, 0.8, b], [a * 0.2, 2.8, b * 0.2], 0.09, 'rot');
    turm.kasten(0, 2.7, 0, 0.5, 0.4, 0.5, 'rot');
    const geteilt = { rohr: new CylinderGeometry(0.015, 0.015, 1, 12), krone: new ConeGeometry(0.03, 0.07, 10), ring: new TorusGeometry(0.0165, 0.0042, 6, 16), turm: turm.fertig().teile[0].geo, lack: this.lack, gold: this.gold, rot: new MeshStandardMaterial({ color: '#d3401f', roughness: 0.4 }) };
    for (let i = 0; i < 12; i++) this.schaechte.push(new Schacht(i, geteilt));

    this.lichter = new InstancedMesh(new SphereGeometry(1, 8, 6), new MeshBasicMaterial({ color: '#ffffff' }), 700);
    for (let i = 0; i < 700; i++) this.lichter.setColorAt(i, new Color(1, 1, 1));
    this.lichter.frustumCulled = false;
    this.szene.add(this.lichter);

    for (let k = 0; k < 12; k++) {
      const b = new Former(true), w = TAU / 12 - 0.07;
      b.nimm(new TorusGeometry(1, 0.1, 10, 14, w), 'stahlS').nimm(new TorusGeometry(1.03, 0.115, 4, 14, w * 0.86).rotateZ(w * 0.07), 'hell').nimm(new TorusGeometry(0.9, 0.03, 8, 14, w), 'glut');
      const a = w / 2;
      b.kugel(Math.cos(a) * 1.14, Math.sin(a) * 1.14, 0, 0.06, 'rot').kasten(Math.cos(a) * 1.03, Math.sin(a) * 1.03 - 0.03, 0.1, 0.16, 0.06, 0.06, 'dunkel', { rz: a });
      const m = new Mesh(b.fertig().teile[0].geo, this.lack);
      m.rotation.z = Math.PI / 2 - (k + 1) * (TAU / 12) + 0.035;
      this.segmente.push(m);
      this.tor.add(m);
    }
    this.wirbel = new Mesh(new PlaneGeometry(1.9, 1.9), new ShaderMaterial({
      transparent: true, depthWrite: false, side: DoubleSide, uniforms: { tR: { value: textur('rauschen') }, uUhr: uhr, uAnteil: { value: 0 } },
      vertexShader: 'varying vec2 vUv; void main(){ vUv = uv * 2. - 1.; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.); }',
      fragmentShader: `varying vec2 vUv; uniform sampler2D tR; uniform float uUhr, uAnteil; void main(){ float r = length(vUv), a = atan(vUv.y, vUv.x) + 2.2 / (r + .25) - uUhr * .7; if (r > .96) discard;
        vec2 p = vec2(cos(a), sin(a)) * r; float n = texture2D(tR, p * .32 + uUhr * .02).r * .7 + texture2D(tR, p * .8 - uUhr * .03).g * .5, k = smoothstep(1., .1, r);
        vec3 c = mix(vec3(.9, .16, .03), vec3(1., .62, .18), smoothstep(.35, .75, n)) * (.25 + n * 1.1) + vec3(1., .9, .6) * pow(k, 3.) * 2.4; gl_FragColor = vec4(c * uAnteil, clamp(uAnteil * (.25 + n * .75 + k), 0., 1.)); }`,
    }));
    this.tor.add(this.wirbel);
    this.szene.add(this.tor);
  }
  private readonly grund: Mesh<PlaneGeometry, ShaderMaterial>;

  /** Neues Bild beginnen: Alles, was danach nicht verlangt wird, bleibt unsichtbar. */
  beginne(zeit: number): void {
    uhr.value = zeit;
    for (const g of this.globen.values()) g.gruppe.visible = false;
    this.tor.visible = false;
    if (this.huelle) this.huelle.gruppe.visible = false;
    for (const m of [...this.schiffe, ...this.ringe]) m.visible = false;
    for (const s of this.schaechte) s.gruppe.visible = false;
    this.zahlLichter = this.zahlSchiffe = this.zahlRinge = 0;
  }
  private ort(x: number, y: number, z = 0): [number, number, number] { return [x - innerWidth / 2, innerHeight / 2 - y, z]; }

  private hole(id: PlanetId, system: number, schnitt: Globus['schnitt'], f?: Fabrik): Globus {
    const name = `${id}-${system}-${schnitt}`;
    let g = this.globen.get(name);
    if (!g) {
      this.globen.set(name, (g = new Globus(id, system, f, schnitt)));
      this.szene.add(g.gruppe);
      if (!this.umgebung) { this.umgebung = spiegelwelt(this.buehne, 'eis'); this.szene.environment = this.umgebung; this.szene.environmentIntensity = 0.12; }
    }
    return g;
  }
  /** Planet mit Mittelpunkt (x, y) und Halbmesser r in Bildpunkten. */
  globus(id: PlanetId, system: number, x: number, y: number, r: number, o: { schnitt?: 'keil'; dunkel?: boolean; f?: Fabrik; dreh?: number } = {}): void {
    const [a, b] = this.ort(x, y);
    this.hole(id, system, o.schnitt ?? '', o.f).stelle(a, b, r, o.dreh ?? uhr.value * 0.05, !!o.dunkel, o.f);
  }
  /** Aufgeschnittener Planet mit seinen Schächten. tiefen: je Schacht 0 bis 1. Liefert die Orte der Schichtnamen. */
  kern(f: Fabrik, x: number, y: number, r: number, tiefen: number[]): [number, number][] {
    const [a, b] = this.ort(x, y), g = this.hole(f.id, f.system, 'scheibe', f), innen = g.lageInnen, Ls = PLANETEN[f.id].schichten;
    innen.rotation.set(-0.16 + Math.sin(uhr.value * 0.23) * 0.05, -0.3 + Math.sin(uhr.value * 0.31) * 0.09, 0);
    g.stelle(a, b, r, uhr.value * 0.03, false, f);
    this.schaechte.forEach((s, i) => {
      if (s.gruppe.parent !== innen) innen.add(s.gruppe);
      s.stelle(tiefen[i] ?? 0, Ls[3][2], uhr.value * 5);
    });
    innen.updateMatrixWorld(true);
    this.stelleKamera();
    return Ls.map(([, , q], k) => {
      const m = k === 3 ? 0 : (q + Ls[k + 1][2]) / 2, w = ((k % 2 ? 45 : 15) * TAU) / 360;
      v.set(Math.cos(w) * m, -Math.sin(w) * m, k === 3 ? 0.2 : 0.02).applyMatrix4(innen.matrixWorld).project(this.kam);
      return [((v.x + 1) / 2) * innerWidth, ((1 - v.y) / 2) * innerHeight];
    });
  }
  /** Goldener Ring um einen Planeten, dessen Kern erreicht ist. */
  ring(x: number, y: number, r: number): void {
    const m = this.ringe[this.zahlRinge] ??= this.neu(new TorusGeometry(1, 0.012, 8, 96), this.gold);
    this.zahlRinge++;
    m.visible = true;
    m.position.set(...this.ort(x, y)); m.scale.setScalar(r); m.rotation.set(1.22, 0.24, 0);
  }
  /** Leuchtender Punkt. */
  licht(x: number, y: number, z: number, r: number, c: Color): void {
    if (this.zahlLichter >= 700) return;
    this.lichter.setMatrixAt(this.zahlLichter, M.makeScale(r, r, r).setPosition(...this.ort(x, y, z)));
    this.lichter.setColorAt(this.zahlLichter++, c);
  }
  sternentor(x: number, y: number, r: number, n: number): void {
    const t = this.tor;
    t.visible = true;
    t.position.set(...this.ort(x, y)); t.scale.setScalar(r); t.rotation.set(-0.35 + Math.sin(uhr.value * 0.4) * 0.05, 0.4 + Math.sin(uhr.value * 0.3) * 0.12, 0);
    this.segmente.forEach((m, k) => { m.material = k < n ? this.lack : this.matt; });
    this.wirbel.visible = n > 0;
    this.wirbel.material.uniforms.uAnteil.value = n >= 12 ? 1 : (n / 12) * 0.28;
  }
  private huelle: Sternenhuelle | null = null;
  /** Sonne mit Hülle. n: fertige Abschnitte, teil: Anteil des laufenden. */
  sternenhuelle(x: number, y: number, r: number, n: number, teil: number): void {
    if (!this.huelle) this.szene.add((this.huelle = new Sternenhuelle(uhr)).gruppe);
    this.huelle.stelle(this.ort(x, y), r, n, teil);
  }
  /** Rakete, die in Bildrichtung (dx, dy) fliegt. */
  schiff(x: number, y: number, z: number, dx: number, dy: number, groesse: number, feuer = true): void {
    const m = this.schiffe[this.zahlSchiffe] ??= this.neu(this.schiffform, this.lack);
    this.zahlSchiffe++;
    m.visible = true;
    m.position.set(...this.ort(x, y, z)); m.scale.setScalar(groesse);
    const l = Math.hypot(dx, dy) || 1;
    m.quaternion.setFromUnitVectors(Y, eins.set(dx / l, -dy / l, 0.25).normalize()).multiply(q.setFromAxisAngle(Y, uhr.value * 0.8));
    if (feuer) for (let i = 0; i < 7; i++) { const k = (uhr.value * 3 + i / 7) % 1; this.licht(x - (dx / l) * groesse * (1.3 + k * 2.4), y - (dy / l) * groesse * (1.3 + k * 2.4), z, groesse * 0.34 * (1 - k * 0.8), FEUER.setRGB(3.4, 1.5 - k, 0.45 - k * 0.4)); }
  }
  private neu(g: BufferGeometry, m: Material): Mesh { const n = new Mesh(g, m); n.frustumCulled = false; this.szene.add(n); return n; }

  private stelleKamera(): void {
    const k = this.kam, d = innerHeight / 2 / Math.tan((k.fov * Math.PI) / 360);
    k.aspect = innerWidth / innerHeight; k.position.set(0, 0, d); k.near = d * 0.35; k.far = d * 2.2;
    k.updateProjectionMatrix(); k.updateMatrixWorld();
  }
  male(): void {
    this.stelleKamera();
    this.grund.material.uniforms.uSeite.value = innerWidth / innerHeight;
    this.lichter.count = this.zahlLichter; this.lichter.visible = this.zahlLichter > 0;
    this.lichter.instanceMatrix.needsUpdate = true; if (this.lichter.instanceColor) this.lichter.instanceColor.needsUpdate = true;
    this.buehne.male(this.szene, uhr.value, this.kam, false);
  }
  /** Kleines Bild eines Planeten für Listen. */
  bildnis(id: PlanetId): HTMLCanvasElement {
    const kam = new PerspectiveCamera(20, 1, 1, 20), sicht = this.grund.visible;
    this.beginne(uhr.value);
    this.grund.visible = this.lichter.visible = false;
    this.hole(id, 1, '').stelle(0, 0, 1, 0.6, false);
    kam.position.z = 6.6; kam.updateMatrixWorld();
    const c = this.buehne.foto(this.szene, kam, 60, 60);
    this.grund.visible = sicht;
    return c;
  }
  /** Gibt alle Planeten frei, zum Beispiel vor einem neuen Spiel. */
  raeume(): void { for (const s of this.schaechte) s.gruppe.removeFromParent(); for (const g of this.globen.values()) g.dispose(); this.globen.clear(); }
}
const FEUER = new Color();
