// Regen und Schnee als Bild. Wann es regnet, steht in season.js.
import * as THREE from '../vendor/three.module.min.js';
import { rnd } from './season.js';

// Regen und Schnee: eine einzige Zeichnung, die Bewegung rechnet die Grafikkarte
export function makeFall(count) {
  const pos = new Float32Array(count * 2 * 3), end = new Float32Array(count * 2);
  for (let i = 0; i < count; i++) for (let k = 0; k < 2; k++) { const o = i * 2 + k; pos[o * 3] = rnd(i * 3); pos[o * 3 + 1] = rnd(i * 3 + 1); pos[o * 3 + 2] = rnd(i * 3 + 2); end[o] = k; }
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(pos, 3)); g.setAttribute('end', new THREE.BufferAttribute(end, 1));
  const uniforms = { t: { value: 0 }, c: { value: new THREE.Vector3() }, box: { value: 30 }, k: { value: 0 }, col: { value: new THREE.Color(0xffffff) } };
  const rain = new THREE.LineSegments(g, new THREE.ShaderMaterial({ transparent: true, depthWrite: false, uniforms, vertexShader: `attribute float end; uniform float t, box, k; uniform vec3 c; varying float a;
    void main() { vec3 p = position; float h = box * .8; p.y = fract(p.y - t * (.95 + p.x * .25)) * h; p.xz = (fract(p.xz - c.xz / box + vec2(.5)) - .5) * box + c.xz; p.x += p.y * .1; p.y += end * box * .028; p.x += end * box * .003; a = (end > .5 ? .05 : .5) * k; gl_Position = projectionMatrix * viewMatrix * vec4(p, 1.); }`, fragmentShader: 'uniform vec3 col; varying float a; void main() { gl_FragColor = vec4(col, a); }' }));
  const G2 = new THREE.BufferGeometry(); G2.setAttribute('position', new THREE.BufferAttribute(pos.filter((_, i) => ((i / 3) | 0) % 2 === 0), 3));
  const snow = new THREE.Points(G2, new THREE.ShaderMaterial({ transparent: true, depthWrite: false, uniforms: { ...uniforms, px: { value: 1 } }, vertexShader: `uniform float t, box, k, px; uniform vec3 c; varying float a;
    void main() { vec3 p = position; float s = p.x; p.y = fract(p.y - t * (.09 + s * .05)) * box * .8; p.xz += vec2(sin(t * .7 + s * 40.), cos(t * .6 + p.z * 40.)) * .012; p.xz = (fract(p.xz - c.xz / box + vec2(.5)) - .5) * box + c.xz; a = k * .9; gl_Position = projectionMatrix * viewMatrix * vec4(p, 1.); gl_PointSize = px * (2.2 + s * 2.6); }`, fragmentShader: 'uniform vec3 col; varying float a; void main() { float d = length(gl_PointCoord - .5); gl_FragColor = vec4(col, a * smoothstep(.5, .2, d)); }' }));
  for (const m of [rain, snow]) { m.frustumCulled = false; m.visible = false; m.renderOrder = 6; }
  return { rain, snow, uniforms };
}
