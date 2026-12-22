// Oberflächen: Holz, Putz, Stein, Ziegel, Schindeln, Metall und Boden entstehen beim Start als gemalte Texturen.
// Jede Ecke eines Modells trägt eine Materialnummer (Attribut mt), der Shader legt danach die passende Textur auf.
import * as THREE from '../vendor/three.module.min.js';

export const MAT = { glatt: 0, holz: 1, bretter: 2, stein: 3, ziegel: 4, schindel: 5, metall: 6, gras: 7, sand: 8, fels: 9, laub: 10, blatt: 11 };
const by = {
  holz: [0xa8764a, 0x5d4232, 0x7f5a37, 0x8a5a34, 0x6d4d34, 0xd3a165, 0xbf8d54, 0x4a4038, 0x6b5640],
  bretter: [0xa63d2d, 0xdba53f, 0xf4efe3, 0xb5813f, 0x2f6c8c, 0x4d7f94, 0x5d8ca3, 0x4a6f86, 0x6f9a86, 0x587f8f, 0xb8894a],
  stein: [0xa3abac, 0x858f92, 0xc4b9a0, 0xb9ad93, 0x7c7468, 0x8b979b, 0xc6cbca, 0xe9dcc0, 0xc98f5a, 0xd5dcda, 0x8d3344, 0xd8d2c0, 0xb0a48b, 0xa79c86, 0xc9bfa9, 0xc9c6b8, 0xb7bec1, 0xc7ccca],
  ziegel: [0x9c4a3a, 0x8a4c3a, 0x9a5a45, 0xb5653f],
  schindel: [0x4a5863, 0x7d3b31, 0xa3503a, 0x7d5140],
  metall: [0x5fa695, 0x5a646c, 0x8fa3b1, 0xc99a3c, 0x2c2f36, 0x33393f, 0xb9c4ca, 0x5c6b78, 0xe9edec, 0x3c4248, 0x4f7d78, 0x3f5468, 0x9c3a2c, 0x27457f, 0x9a854f],
  gras: [0x77994b, 0x8fae55, 0x84a64e, 0x7a5a38, 0x6d5236, 0x6d9a50],
  blatt: [0x4f8a4a, 0x5b8f48, 0x4f8242, 0x5f8f45, 0x8db04c, 0x7da142, 0x9fc05a],
  laub: [0xe0b23f, 0xd2a033],
};
const lookup = new Map(); for (const k in by) for (const c of by[k]) lookup.set(c, MAT[k]);
export const matOf = (c) => lookup.get(c) || 0;

const LAYERS = 12;
// Malt alle Oberflächen. R: Helligkeit, G und B: Neigung (Relief), A: Glanz. Alle Kacheln setzen sich nahtlos fort.
// Als Generator, damit große Texturen nach und nach entstehen können, ohne das Spiel anzuhalten.
function* paint(S) {
  const D = new Uint8Array(S * S * 4 * LAYERS), perm = new Float32Array(4096), Z = 256 / S;
  let r = 12345; for (let i = 0; i < 4096; i++) { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; perm[i] = r / 0x7fffffff; }
  // Rauschen; px, py: Zellen je Kachel
  const no = (x, y, px, py, s = 0) => { const u = (x / 256) * px, v = (y / 256) * py, i = Math.floor(u), j = Math.floor(v); let a = u - i, b = v - j; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b); const i0 = (((i % px) + px) % px) * 37 + s * 577, i1 = ((((i + 1) % px) + px) % px) * 37 + s * 577, j0 = (((j % py) + py) % py) * 101, j1 = ((((j + 1) % py) + py) % py) * 101; return (perm[(i0 + j0) & 4095] * (1 - a) + perm[(i1 + j0) & 4095] * a) * (1 - b) + (perm[(i0 + j1) & 4095] * (1 - a) + perm[(i1 + j1) & 4095] * a) * b; };
  const fbm = (x, y, p, s) => no(x, y, p, p, s) * 0.5 + no(x, y, p * 2, p * 2, s + 1) * 0.27 + no(x, y, p * 4, p * 4, s + 2) * 0.15 + no(x, y, p * 8, p * 8, s + 3) * 0.08;
  // Zellen: Abstand zum nächsten Punkt und eine Zufallszahl je Zelle, für Blätter und Kiesel
  const wo = (x, y, p, s) => { const u = (x / 256) * p, v = (y / 256) * p, i = Math.floor(u), j = Math.floor(v); let d = 9, id = 0; for (let b = -1; b < 2; b++) for (let a = -1; a < 2; a++) { const q = ((((i + a) % p) + p) % p) * 53 + ((((j + b) % p) + p) % p) * 211 + s * 313, dx = i + a + perm[q & 4095] - u, dy = j + b + perm[(q + 1777) & 4095] - v, e = dx * dx + dy * dy; if (e < d) { d = e; id = perm[(q + 911) & 4095]; } } return [Math.sqrt(d), id]; };
  const cell = (n, s) => perm[(n * 73 + s * 191) & 4095], H = new Float32Array(S * S);
  const put = function* (l, deep, f) {
    const o0 = l * S * S * 4, b = (v) => Math.max(0, Math.min(255, v)); let o = o0;
    for (let y = 0, i = 0; y < S; y++) for (let x = 0; x < S; x++, i++, o += 4) { const [c, h, g] = f(x * Z, y * Z); H[i] = h; D[o] = b(c * 128); D[o + 3] = b(g * 255); if (x === S - 1 && y % 16 === 15) yield; }
    const k = (deep * S) / 256; o = o0;
    for (let y = 0; y < S; y++) { const u = ((y + S - 1) % S) * S, d = ((y + 1) % S) * S, m = y * S; for (let x = 0; x < S; x++, o += 4) { const nx = (H[m + ((x + S - 1) % S)] - H[m + ((x + 1) % S)]) * k, ny = (H[u + x] - H[d + x]) * k, n = 1 / Math.sqrt(nx * nx + ny * ny + 1); D[o + 1] = b(128 + nx * n * 127); D[o + 2] = b(128 + ny * n * 127); } }
  };
  const edge = (t, w) => { const q = Math.min(t, 1 - t); return q < w ? q / w : 1; };
  yield* put(MAT.glatt, 0.6, (x, y) => { const g = fbm(x, y, 12, 40); return [0.96 + g * 0.08, g * 0.5, 0.12]; });
  yield* put(MAT.holz, 2.4, (x, y) => { const b = Math.floor(x / 32), e = edge((x % 32) / 32, 0.06), w = no(x, y, 5, 3, 3) * 14, g = no(x + w, y, 64, 4, 1) * 0.6 + no(x + w, y, 128, 9, 2) * 0.4, k = wo(x + b * 40, y * 0.5, 5, 9)[0]; return [(0.74 + g * 0.36 + (cell(b, 3) - 0.5) * 0.2) * (0.5 + 0.5 * e) * (k < 0.09 ? 0.7 : 1), 0.4 * e + g * 0.28, 0.07]; });
  yield* put(MAT.bretter, 2.6, (x, y) => { const b = Math.min(8, Math.floor(x / 26)), W = b === 8 ? 48 : 26, t = (x - b * 26) / W, e = edge(t, 0.07), g = no(x, y, 90, 6, 4), w = fbm(x, y, 5, 5), dirt = Math.max(0, w - 0.56) * 0.55; return [(0.94 + g * 0.1 + (cell(b, 6) - 0.5) * 0.09 - dirt) * (0.56 + 0.44 * e), 0.4 * e + g * 0.1, 0.09]; });
  yield* put(MAT.stein, 2.6, (x, y) => { const R = Math.min(5, Math.floor(y / 42.7)), yy = (y - R * 42.667) / 42.667, off = (R % 2) * 32, X = (x + off) % 256, B = Math.floor(X / 64), e = Math.min(1, edge((X - B * 64) / 64, 0.05), edge(yy, 0.07)), g = fbm(x, y, 16, 7), m = fbm(x, y, 4, 60); return [(0.82 + g * 0.3 + (cell(R * 5 + B, 9) - 0.5) * 0.17 - Math.max(0, m - 0.55) * 0.5) * (0.66 + 0.34 * e), 0.5 * e + g * 0.4, 0.07]; });
  yield* put(MAT.ziegel, 2.2, (x, y) => { const R = Math.floor(y / 16), off = (R % 2) * 16, X = (x + off) % 256, B = Math.floor(X / 32), e = Math.min(edge((X % 32) / 32, 0.07), edge((y % 16) / 16, 0.14)), g = fbm(x, y, 20, 10), m = fbm(x, y, 4, 64); return e < 0.5 ? [1.18 + g * 0.2 - m * 0.2, 0.1, 0.03] : [0.72 + g * 0.3 + (cell(R * 9 + B, 11) - 0.5) * 0.4 - Math.max(0, m - 0.52) * 0.5, 0.45 + g * 0.2, 0.06]; });
  yield* put(MAT.schindel, 2.4, (x, y) => { const R = Math.floor(y / 32), off = (R % 2) * 16, X = (x + off) % 256, B = Math.floor(X / 32), id = cell(R * 9 + B, 13), t = ((y % 32) / 32), low = t > 0.88 + id * 0.08, e = edge((X % 32) / 32, 0.05), g = fbm(x, y, 18, 12), m = fbm(x, y, 5, 70); return [(0.8 + g * 0.26 + (id - 0.5) * 0.36 - Math.max(0, m - 0.55) * 0.35) * (0.72 + 0.28 * e) * (low ? 0.5 : 1.1 - (1 - t) * 0.2), (low ? 0 : 0.25 + t * 0.4) * e + g * 0.1, 0.16 + id * 0.12]; });
  yield* put(MAT.metall, 1.4, (x, y) => { const g = no(x, y, 6, 120, 14), w = fbm(x, y, 6, 15), p = y % 128 < 3 || x % 128 < 3, n = Math.hypot(((x + 8) % 32) - 16, ((y % 128) - 10)) < 2.2, rost = Math.max(0, w - 0.55) * 1.4; return [(0.95 + g * 0.09 - rost * 0.5) * (p ? 0.62 : 1), n ? 1 : p ? 0.2 : 0.6 + w * 0.15, Math.max(0.05, 0.62 - rost)]; });
  yield* put(MAT.gras, 2.4, (x, y) => { const a = fbm(x, y, 6, 16), q = no(x, y, 12, 12, 30) * 9, b = no(x + q, y, 88, 26, 17), c = no(x - q, y, 120, 34, 18), d = no(x + q * 2, y, 52, 18, 19), h = Math.max(b, c * 0.95, d); return [0.58 + a * 0.26 + h * 0.4, h * 0.9 + a * 0.2, 0.02]; });
  yield* put(MAT.sand, 1.5, (x, y) => { const a = fbm(x, y, 5, 19), b = no(x, y, 128, 128, 20), w = 0.5 + 0.5 * Math.sin((y / 256) * 62.83 + a * 9), [k, id] = wo(x, y, 22, 5), st = k < 0.2 + id * 0.12 && id > 0.72; return st ? [0.72 + id * 0.3, 0.8 - k * 2, 0.08] : [0.88 + a * 0.12 + b * 0.09 + w * 0.05, w * 0.35 + b * 0.18, 0.02]; });
  yield* put(MAT.fels, 3, (x, y) => { const q = fbm(x, y, 4, 21) * 60, a = fbm(x + q, y, 5, 22), rid = 1 - Math.abs(no(x + q, y + q, 9, 7, 24) * 2 - 1), r2 = 1 - Math.abs(no(x, y + q, 21, 17, 25) * 2 - 1), c = no(x, y, 110, 110, 23), cr = rid > 0.95 ? 0.62 : 1; return [(0.6 + a * 0.42 + r2 * 0.12 + c * 0.12) * cr, a * 0.9 + r2 * 0.22 + c * 0.08 - (cr < 1 ? 0.3 : 0), 0.05]; });
  const leaf = (n, s) => (x, y) => { const [k, id] = wo(x, y, n, s), [k2, id2] = wo(x + 9, y + 5, n * 2, s + 3), a = fbm(x, y, 6, 26 + s), h = Math.max(0, 1 - k * 1.25), h2 = Math.max(0, 1 - k2 * 1.3); return [0.44 + h * 0.4 + h2 * 0.2 + id * 0.16 + a * 0.16 + id2 * 0.06, h * 0.8 + h2 * 0.4, 0.05 + id * 0.06]; };
  yield* put(MAT.laub, 1.7, (x, y) => { const q = no(x, y, 10, 10, 31) * 12, g = no(x + q, y, 84, 20, 25), h = no(x - q, y, 46, 14, 27), a = fbm(x, y, 6, 29); return [0.5 + g * 0.36 + h * 0.3 + a * 0.14, g * 0.7 + h * 0.5, 0.03]; });
  yield* put(MAT.blatt, 1.7, leaf(15, 2));
  const t = new THREE.DataArrayTexture(D, S, S, LAYERS); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.magFilter = THREE.LinearFilter; t.minFilter = THREE.LinearMipmapLinearFilter; t.generateMipmaps = true; t.anisotropy = 4; t.needsUpdate = true;
  return t;
}
// Weiches Rauschen für Wolkenschatten, Schneeränder und Herbstfarben
function paintNoise() {
  const S = 128, D = new Uint8Array(S * S * 4); let r = 777; const P = Float32Array.from({ length: 1024 }, () => (r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff) / 0x7fffffff);
  const no = (x, y, p, s) => { const u = (x / S) * p, v = (y / S) * p, i = Math.floor(u), j = Math.floor(v), f = (t) => t * t * (3 - 2 * t), a = f(u - i), b = f(v - j), h = (m, n) => P[((m % p) * 31 + (n % p) * 97 + s * 211) & 1023]; return (h(i, j) * (1 - a) + h(i + 1, j) * a) * (1 - b) + (h(i, j + 1) * (1 - a) + h(i + 1, j + 1) * a) * b; };
  for (let y = 0, o = 0; y < S; y++) for (let x = 0; x < S; x++, o += 4) { D[o] = 255 * (no(x, y, 4, 1) * 0.55 + no(x, y, 9, 2) * 0.28 + no(x, y, 21, 3) * 0.17); D[o + 1] = 255 * (no(x, y, 16, 4) * 0.6 + no(x, y, 40, 5) * 0.4); D[o + 2] = 255 * no(x, y, 7, 6); D[o + 3] = 255; }
  const t = new THREE.DataTexture(D, S, S); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.magFilter = THREE.LinearFilter; t.minFilter = THREE.LinearMipmapLinearFilter; t.generateMipmaps = true; t.needsUpdate = true; return t;
}
const tex = {}, T = { value: null };

// Gemeinsame Stellschrauben aller Oberflächen. Die Ansicht setzt sie mit Tageszeit, Wetter und Jahreszeit.
export const SKY = { value: new THREE.Color(0xbcd2d8) };
export const FX = { fwSky: SKY, fwN: { value: null }, fwTime: { value: 0 }, fwSnow: { value: 0 }, fwWet: { value: 0 }, fwCloud: { value: 0.5 }, fwAut: { value: 0 }, fwDry: { value: 0 }, fwNight: { value: 0 } };
const VERT = `
  attribute float mt; flat varying float vM; varying vec3 vP; varying vec3 vNo; varying vec3 vW; uniform float fwTime;`;
const VBEGIN = `
  vM = mt; vP = position; vNo = normal;
  { vec4 w = vec4(transformed, 1.);
  #ifdef USE_INSTANCING
    w = instanceMatrix * w;
  #endif
    w = modelMatrix * w; vW = w.xyz;
    if (mt > 9.5 && w.y > .05) { float k = min(w.y, 2.2) * .022; transformed.x += k * (sin(fwTime * 1.25 + w.x * .55 + w.z * .35) + .4 * sin(fwTime * 2.9 + w.x * 1.7 + w.y * 2.)); transformed.z += k * .7 * cos(fwTime * 1.05 + w.z * .6); }
  }`;
const FRAG = `
  uniform sampler2D fwN; uniform vec3 fwSky; uniform float fwTime, fwSnow, fwWet, fwCloud, fwAut, fwDry, fwNight; flat varying float vM; varying vec3 vP; varying vec3 vNo; varying vec3 vW; float fwS; vec3 fwB; float fwSn;
  #ifdef TEX
    precision highp sampler2DArray; uniform sampler2DArray fwT;
  #endif`;
const COLOR = `
  { fwS = .1; fwB = vec3(0., 0., 1.); vec4 no = texture2D(fwN, vW.xz * .043);
  #ifdef TEX
    vec3 a = abs(vNo); float f = length(vNo.xz); vec2 q = a.y > .93 || vM > 6.5 && vM < 8.5 ? vP.xz : vec2(a.x > a.z ? vP.z : vP.x, -vP.y / max(f, .3)); vec4 t;
    if (vM > 8.5 && vM < 9.5) { // Fels: von drei Seiten gemischt, damit nichts verzerrt
      vec3 w = pow(a, vec3(4.)); w /= w.x + w.y + w.z; vec3 u = vW * .3; q = vW.xz * .3; t = texture(fwT, vec3(u.zy, 9.)) * w.x + texture(fwT, vec3(u.xz, 9.)) * w.y + texture(fwT, vec3(u.xy, 9.)) * w.z;
      t.r *= .55 + .9 * texture(fwT, vec3(vW.xz * .07 + vW.y * .05, 9.)).r;
    } else { q *= vM > 6.5 ? (vM > 9.5 ? 1.15 : .34) : 1.; t = texture(fwT, vec3(q, vM)); }
    float c = t.r * 1.992;
    if (vM > 6.5 && vM < 8.5) { float g = texture(fwT, vec3(q * .23 + .37, vM)).r * 1.992; c = mix(c, c * g, .6); diffuseColor.rgb *= mix(vec3(1.02, .94, .86), vec3(.8, .92, .98), smoothstep(.3, .7, no.b)); }
    diffuseColor.rgb *= c; fwS = t.a; fwB = vec3(t.gb * 2. - 1.004, 0.); fwB.z = sqrt(max(.05, 1. - dot(fwB.xy, fwB.xy)));
    vec2 d1 = dFdx(q), d2 = dFdy(q); vec3 p1 = dFdx(-vViewPosition), p2 = dFdy(-vViewPosition); fwQ1 = d1; fwQ2 = d2; fwP1 = p1; fwP2 = p2;
  #endif
    // Herbst: Laub färbt sich gruppenweise gelb, orange und rot, Wiesen werden strohig
    if (vM > 10.5 && vM < 11.5) { float l = dot(diffuseColor.rgb, vec3(.4, .5, .1)); vec3 h = mix(vec3(1.9, 1.15, .22), vec3(1.75, .55, .2), smoothstep(.35, .65, texture2D(fwN, vW.xz * .021 + .3).g)); diffuseColor.rgb = mix(diffuseColor.rgb, h * l * 1.15, fwAut * smoothstep(-.1, .5, fwAut * 1.3 - no.g * .8)); diffuseColor.rgb = mix(diffuseColor.rgb, vec3(.33, .27, .22) * (.5 + l), fwSnow * .65); }
    if (vM > 6.5 && vM < 7.5) diffuseColor.rgb = mix(diffuseColor.rgb, diffuseColor.rgb * vec3(1.22, 1.02, .72), fwDry);
    // Nässe macht dunkler und glatter, Schnee bleibt auf allem liegen, was nach oben zeigt
    diffuseColor.rgb *= 1. - fwWet * .2; fwS = mix(fwS, max(fwS, .42), fwWet * step(.4, vNo.y));
    float sn = fwSnow * (vM > 9.5 ? .74 : vM > 6.5 ? 1. : .86); fwSn = sn > .01 ? smoothstep(1.02 - sn * .78, 1.2 - sn * .72, clamp(vNo.y, 0., 1.) * .8 + no.g * .42) * step(-.12, vW.y) : 0.;
    diffuseColor.rgb = mix(diffuseColor.rgb, vec3(.8, .85, .92) * (.86 + .24 * no.r + .12 * no.g), fwSn * .94); fwS = mix(fwS, .12, fwSn); }`;
const NORM = `
  if (vM > 9.5) normal = normalize(vNormal); // Blätter und Halme sind von beiden Seiten gleich hell
  #ifdef TEX
  { vec3 a = cross(fwP2, normal), b = cross(normal, fwP1), U = a * fwQ1.x + b * fwQ2.x, W = a * fwQ1.y + b * fwQ2.y; float k = inversesqrt(max(max(dot(U, U), dot(W, W)), 1e-12)); vec2 m = fwB.xy * (1. - fwSn * .75) * fwNs; normal = normalize(U * k * m.x + W * k * m.y + normal * fwB.z); }
  #endif`;
const END = `
  { float e = 1. - abs(dot(normal, normalize(vViewPosition))); outgoingLight = mix(outgoingLight, fwSky, clamp((fwS - .08) * (.1 + .75 * e * e * e), 0., .5));
    // Wolkenschatten ziehen über das Land
    float w = smoothstep(.5, .66, texture2D(fwN, vW.xz * .0085 + vec2(fwTime * .0021, fwTime * .0009)).r); outgoingLight *= 1. - w * fwCloud * .34;
    float l = dot(outgoingLight, vec3(.3, .59, .11)); outgoingLight = max(vec3(0.), mix(vec3(l), outgoingLight, 1.05)); outgoingLight = mix(outgoingLight, outgoingLight * outgoingLight * (3. - 2. * outgoingLight), step(outgoingLight, vec3(1.)) * .22); }
  #include <opaque_fragment>`;

// Hauptmaterial. rich: mit Textur, Relief und Glanz; sonst nur Farben, Wetter und Jahreszeit.
// indoor: Waren und Fahrzeuge schneien nicht ein, damit man sie auf dem Band erkennt.
export function surface(opt = {}, indoor = false) {
  const m = new THREE.MeshPhongMaterial({ vertexColors: true, shininess: 34, specular: 0x000000, ...opt }); if (!FX.fwN.value) FX.fwN.value = paintNoise();
  m.onBeforeCompile = (s) => {
    s.uniforms.fwT = T; Object.assign(s.uniforms, FX); if (indoor) s.uniforms.fwSnow = { value: 0 };
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>' + VERT).replace('#include <begin_vertex>', '#include <begin_vertex>' + VBEGIN);
    s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>' + FRAG + '\nvec2 fwQ1, fwQ2; vec3 fwP1, fwP2; const float fwNs = 1.;')
      .replace('#include <color_fragment>', '#include <color_fragment>' + COLOR)
      .replace('#include <normal_fragment_maps>', '#include <normal_fragment_maps>' + NORM)
      .replace('#include <specularmap_fragment>', 'float specularStrength = fwS;').replace('#include <opaque_fragment>', END);
  };
  m.customProgramCacheKey = () => (m.defines?.TEX ? 'fw3t' : 'fw3');
  return m;
}
let job = null, want = 256;
// Malt höchstens ms Millisekunden an der feinen Textur weiter und tauscht sie ein, wenn sie fertig ist
export function paintMore(ms = 5) {
  if (!job) return; const t = performance.now(); let r; do r = job.next(); while (!r.done && performance.now() - t < ms);
  if (r.done) { tex[r.value.image.width] = r.value; job = null; if (want === r.value.image.width) T.value = r.value; }
}
export function setRich(m, on, size = 256) {
  if (on) { if (!tex[256]) { const g = paint(256); let r; do r = g.next(); while (!r.done); tex[256] = r.value; } T.value = tex[size] || tex[256]; want = size; if (!tex[size] && !job) job = paint(size); }
  m.defines = m.defines || {}; if (on) m.defines.TEX = 1; else delete m.defines.TEX; m.specular.set(on ? 0x9aa4aa : 0x20262a); m.needsUpdate = true;
}
// Fensterglas: spiegelt am Tag den Himmel und leuchtet nachts
export function glass() {
  const m = new THREE.MeshBasicMaterial({ vertexColors: true });
  m.onBeforeCompile = (s) => {
    s.uniforms.fwSky = SKY; s.uniforms.fwNight = FX.fwNight;
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nvarying vec3 gN; varying vec3 gV; varying float gY;').replace('#include <project_vertex>', `#include <project_vertex>
      { vec3 n = normal;
      #ifdef USE_INSTANCING
        n = mat3(instanceMatrix) * n;
      #endif
        gN = normalMatrix * n; gV = -mvPosition.xyz; gY = position.y; }`);
    s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nvarying vec3 gN; varying vec3 gV; varying float gY; uniform vec3 fwSky; uniform float fwNight;')
      .replace('#include <opaque_fragment>', '{ float e = 1. - abs(dot(normalize(gN), normalize(gV))); float b = .16 + .5 * e * e + .16 * smoothstep(.2, .8, fract(gY * 1.7 + e)); outgoingLight = mix(mix(outgoingLight, fwSky, b), outgoingLight, fwNight); }\n#include <opaque_fragment>');
  };
  return m;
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
