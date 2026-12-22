// Oberflächen: Holz, Putz, Stein, Ziegel, Schindeln, Metall und Boden entstehen beim Start als gemalte Texturen.
// Jede Ecke eines Modells trägt eine Materialnummer (Attribut mt), der Shader legt danach die passende Textur auf.
import * as THREE from '../vendor/three.module.min.js';

export const MAT = { glatt: 0, holz: 1, bretter: 2, stein: 3, ziegel: 4, schindel: 5, metall: 6, gras: 7, sand: 8, fels: 9, laub: 10 };
const by = {
  holz: [0xa8764a, 0x5d4232, 0x7f5a37, 0x8a5a34, 0x6d4d34, 0xd3a165, 0xbf8d54, 0x4a4038, 0x6b5640],
  bretter: [0xa63d2d, 0xdba53f, 0xf4efe3, 0xb5813f, 0x2f6c8c, 0x4d7f94, 0x5d8ca3, 0x4a6f86, 0x6f9a86, 0x587f8f, 0xb8894a],
  stein: [0xa3abac, 0x858f92, 0xc4b9a0, 0xb9ad93, 0x7c7468, 0x8b979b, 0xc6cbca, 0xe9dcc0, 0xc98f5a, 0xd5dcda, 0x8d3344, 0xd8d2c0, 0xb0a48b, 0xa79c86, 0xc9bfa9, 0xc9c6b8, 0xb7bec1, 0xc7ccca],
  ziegel: [0x9c4a3a, 0x8a4c3a, 0x9a5a45, 0xb5653f],
  schindel: [0x4a5863, 0x7d3b31, 0xa3503a, 0x7d5140],
  metall: [0x5fa695, 0x5a646c, 0x8fa3b1, 0xc99a3c, 0x2c2f36, 0x33393f, 0xb9c4ca, 0x5c6b78, 0xe9edec, 0x3c4248, 0x4f7d78, 0x3f5468, 0x9c3a2c, 0x27457f, 0x9a854f],
  gras: [0x77994b, 0x8fae55, 0x84a64e, 0x7a5a38, 0x6d5236, 0x6d9a50],
  laub: [0x4f8a4a, 0x5b8f48, 0x4f8242, 0x5f8f45, 0x8db04c, 0x7da142, 0x9fc05a, 0xe0b23f, 0xd2a033],
};
const lookup = new Map(); for (const k in by) for (const c of by[k]) lookup.set(c, MAT[k]);
export const matOf = (c) => lookup.get(c) || 0;

const S = 256, LAYERS = 11;
function paint() {
  const D = new Uint8Array(S * S * 4 * LAYERS), perm = new Float32Array(4096);
  let r = 12345; for (let i = 0; i < 4096; i++) { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; perm[i] = r / 0x7fffffff; }
  // Rauschen, das sich nahtlos wiederholt; px, py: Zellen je Kachel
  const no = (x, y, px, py, s = 0) => { const u = (x / S) * px, v = (y / S) * py, i = Math.floor(u), j = Math.floor(v); let a = u - i, b = v - j; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b); const h = (p, q) => perm[((((p % px) + px) % px) * 37 + (((q % py) + py) % py) * 101 + s * 577) & 4095]; return (h(i, j) * (1 - a) + h(i + 1, j) * a) * (1 - b) + (h(i, j + 1) * (1 - a) + h(i + 1, j + 1) * a) * b; };
  const cell = (n, s) => perm[(n * 73 + s * 191) & 4095];
  const put = (l, f) => { let o = l * S * S * 4; for (let y = 0; y < S; y++) for (let x = 0; x < S; x++) { const [c, h, g] = f(x, y); D[o++] = Math.max(0, Math.min(255, c * 128)); D[o++] = Math.max(0, Math.min(255, h * 255)); D[o++] = Math.max(0, Math.min(255, g * 255)); D[o++] = 255; } };
  const edge = (t, w) => { const q = Math.min(t, 1 - t); return q < w ? q / w : 1; };
  put(MAT.glatt, () => [1, 0.5, 0.12]);
  put(MAT.holz, (x, y) => { const b = Math.floor(x / 32), e = edge((x % 32) / 32, 0.07), g = no(x, y, 64, 5, 1) * 0.6 + no(x, y, 128, 9, 2) * 0.4; return [(0.78 + g * 0.32 + (cell(b, 3) - 0.5) * 0.16) * (0.62 + 0.38 * e), 0.35 * e + g * 0.3, 0.06]; });
  put(MAT.bretter, (x, y) => { const b = Math.floor(x / 26), t = (x - b * 26) / 26, e = x > 233 ? edge((x - 234) / 22, 0.1) : edge(t, 0.09), g = no(x, y, 90, 6, 4), w = no(x, y, 5, 5, 5); return [(0.93 + g * 0.09 + (cell(b, 6) - 0.5) * 0.07 - Math.max(0, w - 0.62) * 0.3) * (0.66 + 0.34 * e), 0.35 * e + g * 0.1, 0.06]; });
  put(MAT.stein, (x, y) => { const R = Math.floor(y / 43), yy = (y - R * 43) / 43, off = (R % 2) * 32, X = (x + off) % S, B = Math.floor(X / 64), e = Math.min(1, edge((X - B * 64) / 64, 0.045), R > 5 ? 1 : edge(yy, 0.07)), g = no(x, y, 40, 40, 7) * 0.5 + no(x, y, 90, 90, 8) * 0.5; return [(0.87 + g * 0.2 + (cell(R * 5 + B, 9) - 0.5) * 0.13) * (0.76 + 0.24 * e), 0.45 * e + g * 0.25, 0.05]; });
  put(MAT.ziegel, (x, y) => { const R = Math.floor(y / 16), off = (R % 2) * 16, X = (x + off) % S, B = Math.floor(X / 32), e = Math.min(edge((X % 32) / 32, 0.08), edge((y % 16) / 16, 0.15)), g = no(x, y, 80, 80, 10); return e < 0.5 ? [1.25 + g * 0.12, 0.1, 0.03] : [0.8 + g * 0.18 + (cell(R * 9 + B, 11) - 0.5) * 0.3, 0.5 + g * 0.1, 0.05]; });
  put(MAT.schindel, (x, y) => { const R = Math.floor(y / 32), off = (R % 2) * 16, X = (x + off) % S, B = Math.floor(X / 32), t = (y % 32) / 32, e = edge((X % 32) / 32, 0.06), g = no(x, y, 60, 60, 12); return [(0.84 + g * 0.16 + (cell(R * 9 + B, 13) - 0.5) * 0.26) * (0.8 + 0.2 * e) * (t > 0.9 ? 0.62 : 1.06 - t * 0.1), (1 - t) * 0.3 * e + g * 0.06, 0.03]; });
  put(MAT.metall, (x, y) => { const g = no(x, y, 6, 120, 14), w = no(x, y, 7, 7, 15), p = y % 128 < 3 || x % 128 < 3; return [(0.94 + g * 0.09 - Math.max(0, w - 0.6) * 0.45) * (p ? 0.72 : 1), p ? 0.36 : 0.5, 0.6 - Math.max(0, w - 0.55) * 1.2]; });
  put(MAT.gras, (x, y) => { const a = no(x, y, 9, 9, 16), b = no(x, y, 44, 44, 17), c = no(x + a * 9, y, 84, 40, 18); return [0.76 + a * 0.16 + b * 0.18 + c * 0.14, b * 0.55 + c * 0.45, 0]; });
  put(MAT.sand, (x, y) => { const a = no(x, y, 8, 8, 19), b = no(x, y, 110, 110, 20), w = 0.5 + 0.5 * Math.sin((y / S) * 50.265 + a * 7); return [0.9 + a * 0.08 + b * 0.09 + w * 0.035, w * 0.35 + b * 0.25, 0]; });
  put(MAT.fels, (x, y) => { const a = no(x, y, 6, 14, 21), b = no(x, y, 26, 48, 22), c = no(x, y, 100, 100, 23), k = Math.abs(no(x, y, 9, 13, 24) - 0.5) < 0.025 ? 0.68 : 1; return [(0.72 + a * 0.24 + b * 0.18 + c * 0.14) * k, a * 0.5 + b * 0.4 + c * 0.1, 0.04]; });
  put(MAT.laub, (x, y) => { const b = no(x, y, 30, 30, 25), c = no(x, y, 80, 80, 26); return [0.66 + b * 0.34 + c * 0.32, b * 0.6 + c * 0.4, 0]; });
  const t = new THREE.DataArrayTexture(D, S, S, LAYERS); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.magFilter = THREE.LinearFilter; t.minFilter = THREE.LinearMipmapLinearFilter; t.generateMipmaps = true; t.anisotropy = 4; t.needsUpdate = true; return t;
}
let tex = null;

// Himmelsfarbe, die sich in Metall spiegelt. Die Ansicht setzt sie mit der Tageszeit.
export const SKY = { value: new THREE.Color(0xbcd2d8) };
// Hauptmaterial. rich: mit Textur, Relief und Glanz; sonst nur Farben wie bisher.
export function surface(opt = {}) {
  const m = new THREE.MeshPhongMaterial({ vertexColors: true, shininess: 28, specular: 0x000000, ...opt });
  m.onBeforeCompile = (s) => {
    if (!m.defines?.TEX) return;
    s.uniforms.fwT = { value: tex }; s.uniforms.fwSky = SKY;
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nattribute float mt; flat varying float vM; varying vec3 vP; varying vec3 vNo;').replace('#include <begin_vertex>', '#include <begin_vertex>\nvM = mt; vP = position; vNo = normal;');
    s.fragmentShader = s.fragmentShader.replace('#include <common>', `#include <common>
      precision highp sampler2DArray; uniform sampler2DArray fwT; uniform vec3 fwSky; flat varying float vM; varying vec3 vP; varying vec3 vNo; float fwH, fwS;`)
      .replace('#include <color_fragment>', `#include <color_fragment>
      { vec3 a = abs(vNo); float f = length(vNo.xz); vec2 q = a.y > .93 || vM > 6.5 && vM < 8.5 ? vP.xz : vec2(a.x > a.z ? vP.z : vP.x, -vP.y / max(f, .3));
        float k = vM > 6.5 ? (vM > 9.5 ? 1.3 : .31) : 1.; vec4 t = texture(fwT, vec3(q * k, vM)); float c = t.r * 1.992;
        if (vM > 6.5 && vM < 9.5) c = mix(c, c * texture(fwT, vec3(q * .071 + .37, vM)).r * 1.992, .75);
        diffuseColor.rgb *= c; fwH = t.g * (vM > 6.5 ? .085 : .03); fwS = t.b; }`)
      .replace('#include <normal_fragment_maps>', `#include <normal_fragment_maps>
      { vec3 X = dFdx(-vViewPosition), Y = dFdy(-vViewPosition); vec3 r1 = cross(Y, normal), r2 = cross(normal, X); float d = dot(X, r1); vec3 g = sign(d) * (dFdx(fwH) * r1 + dFdy(fwH) * r2); normal = normalize(abs(d) * normal - g); }`)
      .replace('#include <specularmap_fragment>', 'float specularStrength = fwS;')
      .replace('#include <opaque_fragment>', '{ float e = 1. - abs(dot(normal, normalize(vViewPosition))); outgoingLight = mix(outgoingLight, fwSky, clamp(fwS * (.12 + .75 * e * e * e), 0., .5)); }\n#include <opaque_fragment>');
  };
  m.customProgramCacheKey = () => (m.defines?.TEX ? 'fw2' : 'fw0');
  return m;
}
export function setRich(m, on) {
  if (on && !tex) tex = paint();
  m.dispose(); m.defines = m.defines || {}; if (on) m.defines.TEX = 1; else delete m.defines.TEX; m.specular.set(on ? 0x9aa4aa : 0); m.needsUpdate = true;
}
// Weicher Schatten rund um den Fuß eines Gebäudes
export function footTexture() {
  const n = 64, c = document.createElement('canvas'); c.width = c.height = n; const g = c.getContext('2d'), I = g.createImageData(n, n);
  for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) { const e = (v) => { const t = Math.min(v, n - 1 - v) / (n * 0.24); return t >= 1 ? 1 : t * t * (3 - 2 * t); }; I.data[(y * n + x) * 4 + 3] = 255 * e(x) * e(y); }
  g.putImageData(I, 0, 0); return new THREE.CanvasTexture(c);
}

// Wasser: Tiefe färbt, Wellen kippen das Licht, am Ufer läuft Schaum
export const WATER_GLSL = (MAP) => `uniform sampler2D D; uniform float t,aur,rich; uniform vec3 lit,sunD,sunC,sky; varying vec2 q; varying vec3 vw;
  #include <fog_pars_fragment>
  float h(vec2 p){p=fract(p*vec2(123.34,345.45));p+=dot(p,p+34.3);return fract(p.x*p.y);}
  float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+1.),f.x),f.y);}
  float wv(vec2 p){return n(p*.9+vec2(t*.32,t*.14))*.5+n(p*2.1-vec2(t*.3,t*.42))*.3+n(p*6.3+vec2(t*.7,-t*.5))*.16;}
  void main(){ vec2 u=q/${MAP}.; float d=texture2D(D,u).r*8.; if(u.x<0.||u.y<0.||u.x>1.||u.y>1.)d=mix(d,7.,.85);
    float w=n(q*.55+vec2(t*.25,t*.12))*.6+n(q*1.3-vec2(t*.2,t*.3))*.4;
    vec3 c=mix(vec3(.27,.56,.56),vec3(.05,.21,.29),smoothstep(.3,4.8,d+w*.7)); float al=mix(.7,.96,smoothstep(.2,2.5,d));
    if(rich>.5){ float dist=distance(cameraPosition,vw), a=.24/(1.+dist*.012), H=wv(q), e=.07; vec3 N=normalize(vec3((H-wv(q+vec2(e,0.)))/e*a,1.,(H-wv(q+vec2(0.,e)))/e*a)), V=normalize(cameraPosition-vw);
      float F=.04+.6*pow(1.-max(dot(N,V),0.),4.); c*=.84+.5*N.x+.3*H; c=mix(c,sky,F); al=max(al,F);
      float g=pow(max(dot(N,normalize(V+sunD)),0.),420.); c+=sunC*g*.6;
    } else c+=smoothstep(.66,.8,w)*.055;
    float f=d-.62-w*.45+sin(t*.9+q.x*.6+q.y*.4)*.09; float foam=smoothstep(.16,.0,abs(f))*.5+smoothstep(.14,.0,abs(f-.55))*.16*step(.4,w);
    c=mix(c,vec3(.93,.97,.96),foam*(rich>.5?.55+.65*n(q*7.):1.));
    c*=lit; c+=aur*vec3(.05,.35,.24)*(.35+w*.65);
    gl_FragColor=vec4(c,al);
    #include <colorspace_fragment>
    #include <fog_fragment>
  }`;
