import { Color, DataTexture, LinearFilter, Matrix3, MeshStandardMaterial, NearestFilter, RepeatWrapping, Vector3 } from 'three';
import type { Material, MeshStandardMaterialParameters, WebGLProgramParametersWithUniforms } from 'three';
import type { PlanetId } from '../daten';
import { BREITE, HOEHE, MITTE_X, MITTE_Y, NORD, RADIUS } from '../karte';
import { textur } from './texturen';

const leer = (f: 'linear' | 'hart') => {
  const t = new DataTexture(new Uint8Array(BREITE * HOEHE * 4), BREITE, HOEHE);
  t.wrapS = RepeatWrapping;
  t.minFilter = t.magFilter = f === 'linear' ? LinearFilter : NearestFilter;
  t.needsUpdate = true;
  return t;
};
/** Werte, die sich alle Stoffe eines Planeten teilen. */
export class Umwelt {
  readonly u = {
    uUhr: { value: 0 }, uSonne: { value: new Vector3(0, 1, 0) }, uNachtfarbe: { value: new Color() }, uNachtlicht: { value: 0.3 },
    /** Lampenlicht am Boden, eine Farbe je Feld. */
    tLicht: { value: leer('linear') }, uLampen: { value: 1 },
    /** Erz je Feld: Rot Erz, Grün roh, Blau eigen, Alpha Umkreis der Masten. */
    tErz: { value: leer('linear') }, uErz: { value: [new Color(), new Color(), new Color()] },
    /** Rot gesperrt, Grün Umbau. */
    tZellen: { value: leer('hart') }, uRaster: { value: 0 }, uNetz: { value: 0 },
    uSturm: { value: 0 },
    /** Stärke der Resonanzwelle auf dem Kristallplaneten. */
    uWelle: { value: 0 },
    /** Schatten der Wolken, die über das Land ziehen. */
    tWolk: { value: textur('rauschen') }, uWolk: { value: 0.5 },
    /** Drehung des Planeten im Raum. Im Spiel steht er still, auf der Sternenkarte nicht. */
    uLage: { value: new Matrix3() },
  };
  constructor(readonly id: PlanetId) {}
  dispose(): void { this.u.tLicht.value.dispose(); this.u.tErz.value.dispose(); this.u.tZellen.value.dispose(); }
}

const f = (n: number) => n.toFixed(5);
export const KARTE_GLSL = `
vec2 kartenort(vec3 p){ return vec2((atan(p.x, p.y) * ${f(RADIUS)} + ${f(MITTE_X)}) / ${f(BREITE)}, (asin(clamp(p.z / length(p), -1., 1.)) * ${f(RADIUS)} + ${f(MITTE_Y - NORD)}) / ${f(HOEHE)}); }`;
const KOPF = `
uniform float uUhr, uNachtlicht, uLampen, uSturm, uWolk; uniform sampler2D tWolk; uniform vec3 uSonne, uNachtfarbe; uniform mat3 uLage; uniform sampler2D tLicht;
varying vec3 vPlanet;
float tagBei(vec3 p){ return smoothstep(-.12, .22, dot(normalize(p), uSonne)); }
${KARTE_GLSL}`;

export interface Zusatz {
  uniforms?: Record<string, { value: unknown }>;
  /** Vor main in beiden Schattierern. */
  vertexKopf?: string;
  /** Nach begin_vertex: darf transformed ändern. */
  vertex?: string;
  fragmentKopf?: string;
  /** Setzt diffuseColor.rgb. */
  farbe?: string;
  /** Darf normal ändern, nach normal_fragment_maps. */
  neigung?: string;
  rauheit?: string;
  metall?: string;
  /** Addiert zu totalEmissiveRadiance. */
  leuchten?: string;
  /** Eigener Name für den Schattierer-Zwischenspeicher. */
  name: string;
}

/** Standardstoff mit Tag und Nacht nach Ort auf der Kugel und dem Licht der Lampen. */
export function stoff(w: Umwelt, z: Zusatz, p: MeshStandardMaterialParameters = {}): MeshStandardMaterial {
  const m = new MeshStandardMaterial(p);
  m.onBeforeCompile = (s: WebGLProgramParametersWithUniforms) => {
    Object.assign(s.uniforms, w.u, z.uniforms);
    s.vertexShader = s.vertexShader
      .replace('#include <common>', `#include <common>\nvarying vec3 vPlanet;\nuniform float uUhr;\n${z.vertexKopf ?? ''}`)
      .replace('#include <begin_vertex>', `#include <begin_vertex>\n${z.vertex ?? ''}`)
      .replace('#include <project_vertex>', `#include <project_vertex>
        { vec4 q = vec4(transformed, 1.);
        #ifdef USE_INSTANCING
          q = instanceMatrix * q;
        #endif
        vPlanet = q.xyz; }`);
    s.fragmentShader = s.fragmentShader
      .replace('#include <common>', `#include <common>\n${KOPF}\n${z.fragmentKopf ?? ''}`)
      .replace('#include <color_fragment>', `#include <color_fragment>\n${z.farbe ?? ''}`)
      .replace('#include <roughnessmap_fragment>', `#include <roughnessmap_fragment>\n${z.rauheit ?? ''}`)
      .replace('#include <metalnessmap_fragment>', `#include <metalnessmap_fragment>\n${z.metall ?? ''}`)
      .replace('#include <normal_fragment_maps>', `#include <normal_fragment_maps>\n${z.neigung ?? ''}`)
      .replace('#include <emissivemap_fragment>', `#include <emissivemap_fragment>
        float tag = tagBei(vPlanet);
        totalEmissiveRadiance += diffuseColor.rgb * texture2D(tLicht, kartenort(vPlanet)).rgb * (1. - tag * .85) * uLampen * 2.6;
        ${z.leuchten ?? ''}`)
      .replace('#include <lights_fragment_end>', `#include <lights_fragment_end>
        vec3 umgebung = mix(uNachtfarbe * uNachtlicht, vec3(1.), tag);
        if (uWolk > .01) { vec2 wo = kartenort(vPlanet) * vec2(3., .68) + vec2(uUhr * .0016, uUhr * .0006); float wk = textureLod(tWolk, wo, 0.).r * .7 + textureLod(tWolk, wo * vec2(3., 3.1) + .4, 0.).g * .3;
          wk = 1. - smoothstep(.47, .6, wk) * uWolk; reflectedLight.directDiffuse *= wk; reflectedLight.directSpecular *= wk; }
        reflectedLight.indirectDiffuse *= umgebung; reflectedLight.indirectSpecular *= umgebung;`);
  };
  m.customProgramCacheKey = () => z.name;
  return m;
}

/** Was sich auf Dächern absetzt: Farbe und Menge. */
const BELAG: Record<PlanetId, [string, number]> = { eis: ['#f3f9ff', 0.95], lava: ['#33272a', 0.7], wueste: ['#dba968', 0.75], salz: ['#fff1ee', 0.6], pilz: ['#5f8a45', 0.62], kristall: ['#d9c8ff', 0.4], sturm: ['#3f4a52', 0.35], ruinen: ['#a58c68', 0.7] };

/** Alle Gebäude und Waren: Farbe je Eckpunkt, dazu Rauheit, Metall, Leuchten und Art aus aMat, Blech aus der Textur. */
export function teilestoff(w: Umwelt, geist = false, natur = false, glatt = false): MeshStandardMaterial {
  return stoff(w, {
    name: geist ? 'geist' : natur ? (glatt ? 'rund' : 'natur') : 'teil',
    uniforms: { tBlech: { value: textur(natur ? 'fels' : 'metall') }, tBlechN: { value: textur(natur ? 'fels-n' : 'metall-n') }, uBelag: { value: new Color(BELAG[w.id][0]) }, uBelegt: { value: BELAG[w.id][1] } },
    vertexKopf: 'attribute vec4 aMat; attribute vec4 iDaten; varying vec4 vMat; varying vec4 vDaten; varying vec3 vObj, vObjN; varying vec2 vBand; varying mat3 vDreh;',
    vertex: `vMat = aMat; vDaten = iDaten; vObj = position; vObjN = normal; vBand = uv;
      ${natur ? '// Halme wiegen sich im Wind.\n#ifdef USE_INSTANCING\n if (aMat.w > 2.5) { vec3 wo = instanceMatrix[3].xyz; float hh = max(0., position.y); transformed.xz += vec2(sin(uUhr * 1.9 + wo.x * .9 + wo.z * .7), cos(uUhr * 1.4 + wo.y * .8)) * hh * hh * .55; }\n#endif' : ''}
      #ifdef USE_INSTANCING
        vDreh = normalMatrix * mat3(instanceMatrix);
      #else
        vDreh = normalMatrix;
      #endif`,
    fragmentKopf: 'varying vec4 vMat, vDaten; varying vec3 vObj, vObjN; varying vec2 vBand; varying mat3 vDreh; uniform sampler2D tBlech, tBlechN; uniform vec3 uBelag; uniform float uBelegt; float belag = 0.; vec2 blechOrt; int blechAchse; float bandDunkel;',
    farbe: `{
      vec3 b = abs(vObjN), dx = dFdx(vObj), dy = dFdy(vObj); vec2 gx, gy; const float Q = .62;
      blechAchse = b.y > b.x && b.y > b.z ? 1 : b.x > b.z ? 0 : 2;
      if (blechAchse == 1) { blechOrt = vObj.xz; gx = dx.xz; gy = dy.xz; } else if (blechAchse == 0) { blechOrt = vObj.zy; gx = dx.zy; gy = dy.zy; } else { blechOrt = vObj.xy; gx = dx.xy; gy = dy.xy; }
      blechOrt = blechOrt * Q + .13; gx *= Q; gy *= Q; bandDunkel = 0.;
      if (vMat.w > .5 && vMat.w < 1.5) { // Gummiband mit Winkeln, die mitlaufen
        float v = vBand.y - vDaten.x, k = abs(vBand.x - .5);
        float w = abs(fract(v * 2. + k * .9) - .5), fein = abs(fract(v * 16.) - .5);
        diffuseColor.rgb *= .82 + .22 * smoothstep(.12, .3, fein);
        diffuseColor.rgb = mix(diffuseColor.rgb, vec3(.62, .55, .66), (1. - smoothstep(.07, .1, w)) * (1. - smoothstep(.27, .3, k)) * .75);
        bandDunkel = 1.;
      } else if (vMat.z < .05) diffuseColor.rgb *= ${natur ? (glatt ? '.88 + textureGrad(tBlech, blechOrt * .5, gx * .5, gy * .5).g * .35' : '.66 + textureGrad(tBlech, blechOrt, gx, gy).g * 1.05') : 'textureGrad(tBlech, blechOrt, gx, gy).rgb * 1.08'};
      ${geist || natur ? '' : `// Unten staubig, auf Dächern liegt, was vom Himmel fällt.
        if (vMat.z < .05 && bandDunkel < .5) {
          vec3 hoch = normalize(vPlanet); float auf = dot(normalize(vDreh * vObjN), normalize((viewMatrix * vec4(uLage * hoch, 0.)).xyz)), h0 = length(vPlanet) - ${f(RADIUS)};
          vec2 q = vObj.xz + vec2(.37, .81); float n = texture2D(tWolk, q * .23).r * .6 + texture2D(tWolk, q * 1.1).g * .45, weich = min(.22, .05 + length(fwidth(q)) * 1.6);
          diffuseColor.rgb *= mix(vec3(1.), mix(uBelag * .8, vec3(.62), .5), (1. - smoothstep(.02, .42, h0 + n * .16)) * .5);
          belag = smoothstep(.55, .9, auf) * smoothstep(.79 - uBelegt * .3 - weich, .79 - uBelegt * .3 + weich, n) * smoothstep(.13, .2, vMat.x) * (1. - .55 * vMat.y) * step(vMat.w, 1.5) * uBelegt * smoothstep(.16, .3, h0) * mix(.3, 1., smoothstep(.02, .2, dot(diffuseColor.rgb, vec3(.33))));
          diffuseColor.rgb = mix(diffuseColor.rgb, uBelag, belag * .85);
        }`}
      ${geist ? 'diffuseColor.rgb = mix(diffuseColor.rgb, vDaten.y > .5 ? vec3(.25, 1., .5) : vec3(1., .18, .1), .62); diffuseColor.a = .62;' : ''}
    }`,
    rauheit: 'roughnessFactor = mix(vMat.x, .92, belag);', metall: 'metalnessFactor = vMat.y * (1. - belag);',
    neigung: `if (vMat.z < .05 && bandDunkel < .5) {
      vec2 n = texture2D(tBlechN, blechOrt).rg * 2. - 1.; n *= ${glatt ? '.12' : '.55'};
      vec3 o = blechAchse == 1 ? vec3(n.x, 0., n.y) : blechAchse == 0 ? vec3(0., n.y, n.x) : vec3(n.x, n.y, 0.);
      normal = normalize(normal + vDreh * o); }`,
    leuchten: `{ float an = vMat.w > 1.5 ? vDaten.y * mix(1., .35, tag) : max(vDaten.y, .12); totalEmissiveRadiance += vColor.rgb * vMat.z * an; ${natur ? '// Kristalle: Licht fängt sich an den Kanten.\n if (vMat.x < .2) { float f = 1. - abs(dot(normalize(vViewPosition), normal)); totalEmissiveRadiance += diffuseColor.rgb * (f * f * .85 + .05) * (.18 + tag * .82); }' : ''} ${geist ? 'totalEmissiveRadiance += diffuseColor.rgb * .35;' : 'totalEmissiveRadiance += vec3(1., .9, .75) * vDaten.z;'} }`,
  }, { vertexColors: true, transparent: geist, depthWrite: !geist });
}
/** Klares Glas: von vorn durchsichtig, am Rand und im Glanzlicht hell. */
export function glasstoff(w: Umwelt): MeshStandardMaterial {
  return stoff(w, {
    name: 'glas', uniforms: {},
    leuchten: `{ vec3 V = normalize(vViewPosition); float fr = pow(1. - max(0., dot(V, normal)), 2.6);
      diffuseColor.a = clamp(.07 + fr * .75, 0., .82); totalEmissiveRadiance += diffuseColor.rgb * fr * mix(.12, .5, tag); }`,
  }, { vertexColors: true, transparent: true, depthWrite: false, roughness: 0.04, metalness: 0.1, envMapIntensity: 1.6 });
}
export const weg = (...m: Material[]): void => m.forEach((n) => n.dispose());
