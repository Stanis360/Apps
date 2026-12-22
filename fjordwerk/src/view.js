// Darstellung: Gelände, Gebäude, Waren, Licht, Kamera.
import * as THREE from '../vendor/three.module.min.js';
import { MAP, CORE, OFF, PARCEL, DX, DY, BUILDINGS, ITEMS, ITEM_IDS, ORES, TICK } from './data.js';
import { WATER, GRASS, SAND, ROCK, idx, inMap, parcelOf } from './world.js';
import { surface, setRich, footTexture, WATER_GLSL, MAT, SKY, FX, glass, paintMore } from './look.js';
import { cornerHeights, heightAt, parcelGeometry, treeModels, tuftModels } from './terrain.js';
import { lookAt, weatherAt } from './season.js';
import { makeFall } from './weather.js';
import { setFine, model, modelKey, itemGeo, beltGeo, treeGeo, Geo, deckGeo, shipGeo, manGeo, gullGeo } from './models.js';

const PAR = MAP / PARCEL, HOME = OFF + CORE / 2, TAU = Math.PI * 2;
const hash = (x, y, s = 0) => { let h = Math.imul(x * 374761393 + y * 668265263 + s * 982451653, 1274126177); h ^= h >>> 13; h = Math.imul(h, 1103515245); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };
const mix = (a, b, t) => a + (b - a) * t;
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const smooth = (a, b, v) => { const t = clamp((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); };
const C = (h) => new THREE.Color(h);
const BT = { band: 0, band2: 1, band3: 2, band4: 3 };
const LOCK = C(0x8b9ea6);

const vnoise = (x, y) => { const i = Math.floor(x), j = Math.floor(y), f = (t) => t * t * (3 - 2 * t), a = f(x - i), b = f(y - j); return mix(mix(hash(i, j, 7), hash(i + 1, j, 7), a), mix(hash(i, j + 1, 7), hash(i + 1, j + 1, 7), a), b); };

export const QUALITY = {
  hoch: { rich: true, tex: 512, tufts: 5, mesh: 4, drops: 1300, px: 2, shadow: 2048, smoke: 240, people: 60 },
  mittel: { rich: true, tex: 256, tufts: 2, mesh: 3, drops: 700, px: 1.5, shadow: 1536, smoke: 120, people: 36 },
  niedrig: { px: 1, mesh: 2, drops: 260, shadow: 0, smoke: 40, people: 16 },
};

export class View {
  constructor(canvas, quality = 'mittel') {
    this.canvas = canvas;
    const R = (this.r = new THREE.WebGLRenderer({ canvas, antialias: true, powerPreference: 'high-performance' }));
    R.shadowMap.type = THREE.PCFSoftShadowMap;
    this.scene = new THREE.Scene();
    this.cam = new THREE.PerspectiveCamera(34, 1, 1, 600);
    this.cx = HOME; this.cz = HOME; this.dist = 34; this.yaw = -0.6; this.tx = this.cx; this.tz = this.cz; this.td = this.dist; this.tyaw = this.yaw;
    this.clock = 60; this.dayLen = 540; this.dayOn = true; this.night = 0; this.t = 0;
    this.sun = new THREE.DirectionalLight(0xffffff, 2);
    this.hemi = new THREE.HemisphereLight(0xffffff, 0x556644, 1);
    this.scene.add(this.sun, this.sun.target, this.hemi);
    this.scene.fog = new THREE.Fog(0xbcd2d8, 60, 200);
    this.matMain = surface({ side: THREE.DoubleSide });
    this.matLand = surface(); this.matItem = surface({ side: THREE.DoubleSide }, true); this.matNature = surface({ side: THREE.DoubleSide });
    this.matGlow = glass();
    this.world = new THREE.Group(); this.scene.add(this.world);
    this.build = new THREE.Group(); this.scene.add(this.build);
    this.groups = new Map(); this.itemMeshes = {};
    this.beltTex = [0, 1, 2, 3].map((i) => this.makeBeltTex(i));
    this.beltMat = this.beltTex.map((t) => new THREE.MeshLambertMaterial({ map: t }));
    this.initOverlays(); this.initFx();
    this.ray = new THREE.Raycaster(); this.ground = new THREE.Plane(new THREE.Vector3(0, 1, 0), 0);
    this.setQuality(quality);
  }
  setQuality(q) {
    this.q = QUALITY[q] || QUALITY.mittel; this.dr = 1; this.slow = 0;
    const s = this.q.shadow, rich = !!this.q.rich; for (const m of [this.matMain, this.matLand, this.matNature, this.matItem]) setRich(m, rich, this.q.tex); if (this.water) this.water.uniforms.rich.value = +rich;
    if (this.mesh !== this.q.mesh) { this.mesh = this.q.mesh; if (this.g && this.fine === rich) this.todo.push(...this.parcels.map((_, i) => i).filter((i) => this.parcels[i].land && !this.todo.includes(i))); }
    if (this.fine !== rich) { this.fine = rich; setFine(rich); for (const G of this.groups.values()) this.dropGroup(G); this.groups.clear(); this.structure = -1; if (this.g) { for (let p = 0; p < PAR * PAR; p++) if (this.parcels[p].land) this.todo.push(p); } }
    this.r.shadowMap.enabled = !!s; this.sun.castShadow = !!s;
    if (s) { this.sun.shadow.mapSize.set(s, s); this.sun.shadow.map?.dispose(); this.sun.shadow.map = null; this.sun.shadow.bias = -0.0006; this.sun.shadow.normalBias = 0.03; }
    if (this.fall) for (const m of [this.fall.rain, this.fall.snow]) { this.scene.remove(m); m.geometry.dispose(); m.material.dispose(); }
    this.fall = makeFall(this.q.drops); this.scene.add(this.fall.rain, this.fall.snow);
    this.scene.traverse((o) => { if (o.material) (Array.isArray(o.material) ? o.material : [o.material]).forEach((m) => { m.needsUpdate = true; }); });
    this.resize();
  }
  resize() {
    const w = this.canvas.clientWidth || innerWidth, h = this.canvas.clientHeight || innerHeight;
    this.w = w; this.h = h;
    this.r.setPixelRatio(Math.min(devicePixelRatio || 1, this.q.px) * (this.dr || 1)); this.r.setSize(w, h, false);
    this.cam.aspect = w / h; this.cam.updateProjectionMatrix();
  }
  // Ruckelt es länger, sinkt erst die Auflösung. Läuft es wieder glatt, steigt sie langsam.
  adapt(dt) {
    this.aN = (this.aN || 0) + 1; this.aT = (this.aT || 0) + dt; if (this.aT < 2) return;
    const ms = (this.aT / this.aN) * 1000, o = this.dr || 1; this.aN = this.aT = 0;
    if (ms > 30) { this.dr = Math.max(0.5, o * 0.85); this.good = 0; } else if (ms < 19 && o < 1 && (this.good = (this.good || 0) + 1) > 5) { this.dr = Math.min(1, o * 1.1); this.good = 0; }
    // Reicht auch die halbe Auflösung nicht, geht es eine Grafikstufe tiefer
    this.slow = ms > 42 && o <= 0.5 ? (this.slow || 0) + 1 : 0; if (this.slow >= 4) { this.slow = 0; this.onSlow?.(); return; }
    if ((this.dr || 1) !== o) this.resize();
  }
  makeBeltTex(i) {
    const c = document.createElement('canvas'); c.width = 64; c.height = 64; const g = c.getContext('2d');
    g.fillStyle = ['#575350', '#4b5359', '#544646', '#3f4a4a'][i]; g.fillRect(0, 0, 64, 64);
    g.fillStyle = 'rgba(0,0,0,.16)'; for (let x = 0; x < 64; x += 16) g.fillRect(x, 0, 2, 64);
    g.strokeStyle = ['#7d766b', '#7396a6', '#ad7a6d', '#b09a68'][i]; g.lineWidth = 5; g.beginPath(); g.moveTo(22, 16); g.lineTo(38, 32); g.lineTo(22, 48); g.stroke();
    if (i > 1) { g.beginPath(); g.moveTo(36, 16); g.lineTo(52, 32); g.lineTo(36, 48); g.stroke(); }
    const t = new THREE.CanvasTexture(c); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.colorSpace = THREE.SRGBColorSpace; t.anisotropy = 4; return t;
  }

  // ---------- Bilder für die Oberfläche ----------
  renderIcons(keys) {
    const S = 128, cols = 10, rows = Math.ceil(keys.length / cols), R = this.r;
    const sc = new THREE.Scene(), cam = new THREE.OrthographicCamera(-1, 1, 1, -1, 0.1, 50);
    const L = new THREE.DirectionalLight(0xffffff, 2.4); L.position.set(3, 5, 2.4); sc.add(L, new THREE.HemisphereLight(0xffffff, 0x9aa38c, 1.7));
    const glow = new THREE.MeshBasicMaterial({ vertexColors: true, color: 0x8fb9c9 });
    const sh = R.shadowMap.enabled; R.shadowMap.enabled = false;
    R.setPixelRatio(1); R.setSize(cols * S, rows * S, false); R.setClearColor(0, 0); R.setScissorTest(true);
    keys.forEach((k, n) => {
      const g = new THREE.Group();
      if (k[0] === 'item') g.add(new THREE.Mesh(itemGeo(k[1]), this.matMain));
      else if (k[1].startsWith('band')) { const t = BT[k[1]], b = beltGeo('I', t); for (const x of [-0.5, 0.5]) { const a = new THREE.Mesh(b.frame, this.matMain), c = new THREE.Mesh(b.top, this.beltMat[t]); a.position.x = c.position.x = x; g.add(a, c); } }
      else {
        const m = model(/^haus\d/.test(k[1]) ? k[1] : modelKey(k[1], null)); g.add(new THREE.Mesh(m.main, this.matMain)); if (m.glow) g.add(new THREE.Mesh(m.glow, glow));
        for (const p of m.parts) { const q = new THREE.Mesh(p.geo, this.matMain); q.position.set(p.x, p.y, p.z); if (p.axis === 'gx') q.rotation.z = Math.PI / 2; if (p.axis === 'gz') q.rotation.x = Math.PI / 2; g.add(q); }
      }
      const bb = new THREE.Box3().setFromObject(g), c = bb.getCenter(new THREE.Vector3()), s = bb.getSize(new THREE.Vector3());
      const r = Math.max((s.x + s.z) * 0.36, s.y * 0.42 + (s.x + s.z) * 0.17) * 1.06;
      cam.left = cam.bottom = -r; cam.right = cam.top = r; cam.position.set(c.x + 10, c.y + 8.5, c.z + 10); cam.lookAt(c); cam.updateProjectionMatrix();
      sc.add(g);
      const X = (n % cols) * S, Y = (rows - 1 - ((n / cols) | 0)) * S;
      R.setViewport(X, Y, S, S); R.setScissor(X, Y, S, S); R.clear(); R.render(sc, cam); sc.remove(g);
    });
    const out = document.createElement('canvas'); out.width = cols * S; out.height = rows * S; out.getContext('2d').drawImage(this.canvas, 0, 0);
    R.setScissorTest(false); R.setViewport(0, 0, this.w, this.h); R.setClearColor(0, 1); R.shadowMap.enabled = sh; this.resize();
    this.r.setViewport(0, 0, this.w, this.h);
    return { url: out.toDataURL('image/png'), cols, rows };
  }

  // ---------- Welt ----------
  setGame(g) {
    this.g = g; this.structure = -1; this.wiresRef = null;
    this.world.clear(); for (const G of this.groups.values()) this.dropGroup(G); this.groups.clear(); this.build.clear();
    for (const k in this.itemMeshes) { this.scene.remove(this.itemMeshes[k]); this.itemMeshes[k].dispose(); } this.itemMeshes = {};
    this.belts = null; this.parcels = []; this.treeSnap = g.tree.slice();
    const w = g.world; this.corner = cornerHeights(w);
    for (let p = 0; p < PAR * PAR; p++) this.parcels.push({ land: null, nature: null, vents: [] });
    // Erst die Umgebung des Kontors, der Rest entsteht nach und nach, damit der Start nicht stockt
    const far = (p) => Math.hypot((p % PAR) * PARCEL + 8 - w.start.x, ((p / PAR) | 0) * PARCEL + 8 - w.start.y);
    this.todo = [...this.parcels.keys()].sort((a, b) => far(b) - far(a)); for (let i = 0; i < 30; i++) this.buildParcel(this.todo.pop());
    this.makeWater(); this.borderLines();
    this.people = []; this.shipPath = null; this.shipFor = null;
    this.cx = this.tx = w.start.x + 0.5; this.cz = this.tz = w.start.y + 0.5;
  }
  tileColor(x, y, out) {
    const w = this.g.world, i = idx(x, y), t = w.ground[i], o = w.ore[i], n = hash(x, y, 3), big = 0.5 + 0.5 * Math.sin(x * 0.23 + Math.sin(y * 0.17) * 2) * Math.cos(y * 0.21);
    if (t === WATER) out.set(0x9b8f6d);
    else if (t === SAND) out.set(0xdcc794).offsetHSL(0, 0, (n - 0.5) * 0.03);
    else if (t === ROCK) out.set(0x8c9395);
    else out.set(0x86a052).lerp(C(0x9caf5c), big * 0.8).offsetHSL(0, 0, (n - 0.5) * 0.028);
    if (o && o !== 7) out.lerp(C([0, 0xa9acaa, 0xb0704f, 0x6fa58f, 0x55565a, 0xead29a, 0xa8dcd2][o]), 0.62 + n * 0.12);
    if (o === 7) out.set(0xb8a98a);
    return out;
  }
  // Farbe an einer Ecke: Mittel der angrenzenden Felder, damit der Boden ineinander übergeht
  cornerColor(x, y, out) {
    const w = this.g.world, c = this._cc || (this._cc = C(0)); let n = 0, r = 0, g = 0, b = 0;
    for (const [i, j] of [[x - 1, y - 1], [x, y - 1], [x - 1, y], [x, y]]) if (inMap(i, j) && w.ground[idx(i, j)] !== ROCK) { this.tileColor(i, j, c); r += c.r; g += c.g; b += c.b; n++; }
    return n ? out.setRGB(r / n, g / n, b / n) : this.tileColor(Math.min(x, MAP - 1), Math.min(y, MAP - 1), out);
  }
  buildParcel(p) {
    const g = this.g, w = g.world, P = this.parcels[p], px = (p % PAR) * PARCEL, py = ((p / PAR) | 0) * PARCEL, own = g.land[p];
    if (P.land) { this.world.remove(P.land); P.land.geometry.dispose(); }
    const tint = (k) => (own ? k : k.lerp(LOCK, 0.58).multiplyScalar(0.86));
    const geo = parcelGeometry(w, this.corner, px, py, (x, y, o) => this.cornerColor(x, y, o), (x, y, o) => this.tileColor(x, y, o), tint, this.q.mesh);
    P.land = new THREE.Mesh(geo, this.matLand); P.land.receiveShadow = P.land.castShadow = true; this.world.add(P.land);
    this.buildNature(p);
  }
  buildNature(p) {
    const g = this.g, w = g.world, P = this.parcels[p], px = (p % PAR) * PARCEL, py = ((p / PAR) | 0) * PARCEL, own = g.land[p];
    if (P.nature) { this.world.remove(P.nature); P.nature.geometry.dispose(); }
    const G = new Geo(), tint = { c: LOCK, f: own ? 0 : 0.5 }, tc = (h) => C(h).lerp(LOCK, tint.f).getHex();
    P.vents = [];
    for (let y = py; y < py + PARCEL; y++) for (let x = px; x < px + PARCEL; x++) {
      const i = idx(x, y), r = hash(x, y, 11), r2 = hash(x, y, 12), r3 = hash(x, y, 13), o = w.ore[i];
      if (g.tree[i]) continue;
      if (o === 6) { for (let k = 0; k < 3; k++) { const h = 0.25 + hash(x, y, 20 + k) * 0.35; G.add(new THREE.ConeGeometry(0.09, h, 5), x + hash(x, y, 30 + k), h / 2, y + hash(x, y, 40 + k), tc(0x7fe3d4), { rz: (r - 0.5) * 0.7, rx: (r2 - 0.5) * 0.7 }); } }
      else if (o === 5) { if (r < 0.6) G.add(new THREE.ConeGeometry(0.22, 0.09, 6), x + r2, 0.045, y + r3, tc(0xf0dcab)); }
      else if (o && o !== 7) { for (let k = 0; k < 2; k++) G.add(new THREE.IcosahedronGeometry(0.08 + hash(x, y, 20 + k) * 0.09, 0), x + 0.1 + hash(x, y, 30 + k) * 0.8, 0.04, y + 0.1 + hash(x, y, 40 + k) * 0.8, tc(ITEMS[ORES[o]].c), { ry: r * 6 }); }
      else if (o === 7 && w.ore[i - 1] !== 7 && w.ore[i - MAP] !== 7) { G.add(new THREE.CylinderGeometry(0.85, 0.95, 0.08, 12), x + 1, 0.03, y + 1, tc(0xd9cfb4)).add(new THREE.CylinderGeometry(0.68, 0.68, 0.03, 12), x + 1, 0.07, y + 1, tc(0x45bcc4)); P.vents.push([x + 1, y + 1]); }
      else if (w.ground[i] === GRASS && !g.grid[i]) {
        if (r > 0.98) G.add(new THREE.IcosahedronGeometry(0.12 + r2 * 0.12, 1), x + 0.5, 0.04, y + 0.5, tc(0x9aa1a1), { mt: MAT.fels }).add(new THREE.IcosahedronGeometry(0.07, 0), x + 0.66, 0.02, y + 0.58, tc(0x8b9294), { mt: MAT.fels });
      }
    }
    P.nature = new THREE.Mesh(G.p.length ? G.build(false) : new THREE.BufferGeometry(), this.matNature);
    P.nature.castShadow = P.nature.receiveShadow = true; this.world.add(P.nature);
  }
  // Bäume und Gras: nur in Sichtweite, aus der Nähe feiner
  syncPlants(R) {
    const g = this.g, w = g.world, near = this.fine && this.dist < (this.q.tex > 256 ? 48 : 27), key = near ? 'n' : 'f', O = this._o, X = this.cx, Z = this.cz, R2 = R * R;
    this.plants = this.plants || {}; const S = this.plants[key] || (this.plants[key] = treeModels(near)); const L = { 1: [[], []], 2: [[], []], 3: [[], []] }, c = C(0), y0 = Math.max(0, Math.floor(Z - R)), y1 = Math.min(MAP - 1, Math.ceil(Z + R)), x0 = Math.max(0, Math.floor(X - R)), x1 = Math.min(MAP - 1, Math.ceil(X + R));
    const put = (k, x, y, h, s) => L[k][hash(x, y, 21) < 0.5 ? 0 : 1].push(x, y, h, s);
    for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) { const i = idx(x, y), k = g.tree[i], a = x - X, b = y - Z; if (a * a + b * b > R2) continue; if (k) put(k, x, y, 0, 0.8 + hash(x, y, 13) * 0.5); else if (w.ground[i] === ROCK && hash(x, y, 11) < 0.3) { const h = heightAt(w, this.corner, x + 0.5, y + 0.5); if (h < 1.5) put(1, x, y, h - 0.05, 0.75 + hash(x, y, 13) * 0.4); } }
    this.treeM = this.treeM || {};
    for (const q of ['n', 'f']) for (const k of [1, 2, 3]) for (const v of [0, 1]) {
      const id = q + k + v; let m = this.treeM[id]; if (q !== key) { if (m) m.count = 0; continue; } const A = L[k][v], n = A.length / 4;
      if (!m || m.cap < n) { if (m) { this.scene.remove(m); m.dispose(); } const cap = Math.ceil(n * 1.4) + 40; m = this.treeM[id] = this.inst(S[k][v], this.matNature, cap); m.cap = cap; m.setColorAt(0, c); this.scene.add(m); }
      for (let i = 0; i < n; i++) { const x = A[i * 4], y = A[i * 4 + 1], s = A[i * 4 + 3], own = g.owned(x, y), rock = A[i * 4 + 2] > 0; O.position.set(x + (rock ? 0.5 : 0.3 + hash(x, y, 11) * 0.4), A[i * 4 + 2], y + (rock ? 0.5 : 0.3 + hash(x, y, 12) * 0.4)); O.rotation.set(0, hash(x, y, 14) * 6.28, 0); O.scale.set(s * (0.92 + hash(x, y, 15) * 0.16), s, s * (0.92 + hash(x, y, 15) * 0.16)); O.updateMatrix(); m.setMatrixAt(i, O.matrix); const t = 0.88 + hash(x, y, 16) * 0.24; m.setColorAt(i, own ? c.setRGB(t * (0.95 + hash(x, y, 17) * 0.12), t, t * 0.96) : c.setRGB(0.62, 0.68, 0.78)); }
      m.count = n; m.instanceMatrix.needsUpdate = m.instanceColor.needsUpdate = true;
    }
    this.syncTufts();
  }
  syncTufts() {
    const max = this.q.tufts || 0, g = this.g, w = g.world, on = max && this.dist < 34, O = this._o, c = C(0); if (!this.tuftM) { if (!on) return; const T = tuftModels(); this.tuftM = ['grass', 'flower'].map((k) => { const m = this.inst(T[k], this.matNature, k === 'grass' ? 5200 : 700, false); m.receiveShadow = true; m.setColorAt(0, c); this.scene.add(m); return m; }); }
    const [G, F] = this.tuftM; if (!on) { G.count = F.count = 0; return; } let n = 0, f = 0; const R = Math.min(26, this.dist * 1.05 + 3), X = this.cx, Z = this.cz, per = this.q.tufts;
    for (let y = Math.max(0, Math.floor(Z - R)); y <= Math.min(MAP - 1, Z + R); y++) for (let x = Math.max(0, Math.floor(X - R)); x <= Math.min(MAP - 1, X + R); x++) {
      const i = idx(x, y); if (w.ground[i] !== GRASS || g.grid[i] || w.ore[i] || (x - X) ** 2 + (y - Z) ** 2 > R * R) continue; const own = g.owned(x, y), d = vnoise(x * 0.17, y * 0.17), N = Math.round(per * (0.35 + d * 1.2));
      for (let k = 0; k < N && n < 5200; k++) { const s = 0.7 + hash(x, y, 60 + k) * 0.8; O.position.set(x + hash(x, y, 70 + k), 0, y + hash(x, y, 80 + k)); O.rotation.set(0, hash(x, y, 90 + k) * 6.28, 0); O.scale.set(s, s * (0.8 + d * 0.5), s); O.updateMatrix(); G.setMatrixAt(n, O.matrix); G.setColorAt(n++, own ? c.setRGB(0.86 + d * 0.3, 0.94 + d * 0.1, 0.8) : c.setRGB(0.6, 0.68, 0.74)); }
      if (own && f < 700 && hash(x, y, 55) > 0.8) { O.position.set(x + 0.5, 0, y + 0.5); O.rotation.set(0, hash(x, y, 56) * 6, 0); O.scale.setScalar(1 + hash(x, y, 57) * 0.4); O.updateMatrix(); F.setMatrixAt(f, O.matrix); F.setColorAt(f++, c.set([0xffffff, 0xffe06a, 0xd79ae0, 0xff9c8a, 0x9dbcff][(hash(x >> 2, y >> 2, 58) * 5) | 0])); }
    }
    G.count = n; F.count = f; for (const m of this.tuftM) m.instanceMatrix.needsUpdate = m.instanceColor.needsUpdate = true;
  }
  makeWater() {
    const w = this.g.world, D = new Float32Array(MAP * MAP).fill(99), q = [];
    for (let i = 0; i < D.length; i++) if (w.ground[i] !== WATER) { D[i] = 0; q.push(i); }
    for (let h = 0; h < q.length; h++) { const i = q[h], x = i % MAP, y = (i / MAP) | 0; for (let d = 0; d < 4; d++) { const X = x + DX[d], Y = y + DY[d]; if (inMap(X, Y) && D[idx(X, Y)] > D[i] + 1) { D[idx(X, Y)] = D[i] + 1; q.push(idx(X, Y)); } } }
    const data = new Uint8Array(MAP * MAP * 4); for (let i = 0; i < D.length; i++) { data[i * 4] = Math.min(255, D[i] * 32); data[i * 4 + 3] = 255; }
    const tex = new THREE.DataTexture(data, MAP, MAP); tex.magFilter = tex.minFilter = THREE.LinearFilter; tex.needsUpdate = true;
    const mat = new THREE.ShaderMaterial({
      fog: true, transparent: true,
      uniforms: THREE.UniformsUtils.merge([THREE.UniformsLib.fog, { t: { value: 0 }, lit: { value: C(0xffffff) }, aur: { value: 0 }, rich: { value: +!!this.q.rich }, sunD: { value: new THREE.Vector3(0, 1, 0) }, sunC: { value: C(0xffffff) }, sky: { value: C(0xbcd2d8) }, D: { value: null } }]),
      vertexShader: `varying vec2 q; varying vec3 vw;
        #include <fog_pars_vertex>
        void main(){ vec4 wp=modelMatrix*vec4(position,1.); q=wp.xz; vw=wp.xyz; vec4 mvPosition=viewMatrix*wp; gl_Position=projectionMatrix*mvPosition;
        #include <fog_vertex>
        }`,
      fragmentShader: WATER_GLSL(MAP),
    });
    mat.uniforms.D.value = tex; this.water = mat;
    const m = new THREE.Mesh(new THREE.PlaneGeometry(900, 900).rotateX(-Math.PI / 2), mat); m.position.set(MAP / 2, -0.2, MAP / 2); this.world.add(m);
    const deep = new THREE.Mesh(new THREE.PlaneGeometry(900, 900).rotateX(-Math.PI / 2), new THREE.MeshBasicMaterial({ color: 0x2c5663 })); deep.position.set(MAP / 2, -1.25, MAP / 2); this.world.add(deep); this.deep = deep.material;
  }
  borderLines() {
    if (this.border) { this.world.remove(this.border); this.border.geometry.dispose(); }
    const g = this.g, pos = [], y = 0.05, q = (x0, z0, x1, z1) => pos.push(x0, y, z0, x0, y, z1, x1, y, z1, x0, y, z0, x1, y, z1, x1, y, z0);
    const own = (x, z) => x >= 0 && z >= 0 && x < PAR && z < PAR && g.land[z * PAR + x];
    for (let z = 0; z < PAR; z++) for (let x = 0; x < PAR; x++) if (own(x, z)) for (let i = 0; i < PARCEL; i += 1) {
      const X = x * PARCEL, Z = z * PARCEL, a = 0.62, b = 0.05;
      if (!own(x, z - 1)) q(X + i, Z - b, X + i + a, Z + b); if (!own(x, z + 1)) q(X + i, Z + PARCEL - b, X + i + a, Z + PARCEL + b);
      if (!own(x - 1, z)) q(X - b, Z + i, X + b, Z + i + a); if (!own(x + 1, z)) q(X + PARCEL - b, Z + i, X + PARCEL + b, Z + i + a);
    }
    const geo = new THREE.BufferGeometry(); geo.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3));
    this.border = new THREE.Mesh(geo, new THREE.MeshBasicMaterial({ color: 0xf7efd8, transparent: true, opacity: 0.8, depthWrite: false })); this.world.add(this.border);
  }
  landBought(p) { this.buildParcel(p); this.fill(); this.borderLines(); }

  // ---------- Gebäude ----------
  inst(geo, mat, cap, shadow = true) {
    const m = new THREE.InstancedMesh(geo, mat, cap); m.frustumCulled = false; m.count = 0; m.castShadow = shadow; m.receiveShadow = shadow; m.instanceMatrix.setUsage(THREE.DynamicDrawUsage); return m;
  }
  dropGroup(G) { for (const m of [G.main, G.glow, ...(G.parts || [])]) if (m) { this.build.remove(m); m.dispose(); } }
  group(key, n) {
    let G = this.groups.get(key);
    if (G && G.cap >= n) return G;
    if (G) this.dropGroup(G);
    const cap = Math.max(4, Math.ceil(n * 1.6)), md = model(key);
    G = { key, cap, md, main: this.inst(md.main, this.matMain, cap), glow: md.glow && this.inst(md.glow, this.matGlow, cap, false), parts: md.parts.map((p) => this.inst(p.geo, this.matMain, cap)), list: [] };
    this.build.add(G.main); if (G.glow) this.build.add(G.glow); G.parts.forEach((p) => this.build.add(p));
    this.groups.set(key, G); return G;
  }
  beltGroup(tier, kind, n) {
    const k = 'belt' + tier + kind; let G = this.groups.get(k);
    if (G && G.cap >= n) return G;
    if (G) this.dropGroup(G);
    const cap = Math.max(32, Math.ceil(n * 1.6)), b = beltGeo(kind, tier);
    G = { key: k, cap, main: this.inst(b.frame, this.matMain, cap), glow: this.inst(b.top, this.beltMat[tier], cap), belt: true }; G.glow.castShadow = false;
    this.build.add(G.main, G.glow); this.groups.set(k, G); return G;
  }
  feeds(n, d) { // liefert n in Richtung d?
    if (!n) return false;
    if (n.def.belt) return n.d === d;
    if (n.type === 'kreuz') { const b = this.g.at(n.x - DX[d], n.y - DY[d]); return !!b && this.feeds(b, d); }
    if (n.def.node) return d !== ((n.d + 2) & 3);
    return !!(n.def.recipes || n.def.extract || n.type === 'kran') && n.d === d;
  }
  bend(b) {
    const g = this.g;
    if (this.feeds(g.at(b.x - DX[b.d], b.y - DY[b.d]), b.d)) return 'I';
    const r = (b.d + 3) & 3, l = (b.d + 1) & 3; // Zufluss fährt in Richtung r und biegt rechts ab
    const R = this.feeds(g.at(b.x - DX[r], b.y - DY[r]), r), L = this.feeds(g.at(b.x - DX[l], b.y - DY[l]), l);
    return R && !L ? 'R' : L && !R ? 'L' : 'I';
  }
  syncBuildings() {
    const g = this.g, by = new Map(), belts = new Map(), O = this._o || (this._o = new THREE.Object3D());
    this.structure = g.structure; this.status = []; this.homes = [];
    for (const e of g.ents.values()) {
      if (e.def.belt) { e.bd = this.bend(e); const k = BT[e.type] + e.bd; (belts.get(k) || belts.set(k, []).get(k)).push(e); continue; }
      const k = modelKey(e.type, e, e.def.monument && g.proj[e.def.monument].s); (by.get(k) || by.set(k, []).get(k)).push(e);
      if (e.st !== undefined) this.status.push(e);
      if (e.def.house) this.homes.push(e);
    }
    this._by = by; this._belts = belts; this.fill(); if (g.netDirty) g.rebuildNets();
    this.syncWires();
  }
  // Weitester sichtbarer Bodenpunkt, gemessen an den vier Bildschirmecken
  reach() {
    this.cam.updateMatrixWorld(); const v = this._rv || (this._rv = new THREE.Vector3()), P = this.cam.position; let far = 0;
    for (const x of [-1, 1]) for (const y of [-1, 1]) {
      v.set(x, y, 0.5).unproject(this.cam).sub(P); const t = v.y < -1e-4 ? -P.y / v.y : 1e9;
      far = Math.max(far, Math.min(140, Math.hypot(P.x + v.x * t - this.cx, P.z + v.z * t - this.cz)));
    }
    return far;
  }
  // Nur was in Sichtweite steht, geht an die Grafikkarte. Läuft neu, wenn sich die Karte merklich bewegt hat.
  fill() {
    const by = this._by, belts = this._belts, O = this._o; if (!by) return; this.smokers = []; const R = this.reach() + 9, R2 = R * R, X = this.fx0 = this.cx, Z = this.fz0 = this.cz; this.fd0 = this.dist; this.fa0 = this.w / this.h;
    const see = (e) => { const a = e.x - X, b = e.y - Z; return a * a + b * b < R2; };
    for (const [k, G] of this.groups) if (G.belt ? !belts.has(k.slice(4)) : !by.has(k)) { G.main.count = 0; if (G.glow) G.glow.count = 0; G.parts?.forEach((p) => (p.count = 0)); G.list = []; }
    for (const [k, A] of belts) {
      const G = this.beltGroup(+k[0], k[1], A.length), L = A.filter(see);
      L.forEach((e, i) => { O.position.set(e.x + 0.5, 0, e.y + 0.5); const f = e.bd === 'R' ? (e.d + 3) & 3 : e.bd === 'L' ? (e.d + 1) & 3 : e.d; O.rotation.set(0, (-f * Math.PI) / 2, 0); O.scale.set(1, 1, 1); O.updateMatrix(); G.main.setMatrixAt(i, O.matrix); G.glow.setMatrixAt(i, O.matrix); });
      G.main.count = G.glow.count = L.length; G.main.instanceMatrix.needsUpdate = G.glow.instanceMatrix.needsUpdate = true;
    }
    for (const [k, A] of by) {
      const G = this.group(k, A.length), L = A.filter(see); G.list = L;
      L.forEach((e, i) => {
        const s = e.def.s, pop = e.born && this.t - e.born < 0.4 ? this.t - e.born : 1;
        O.position.set(e.x + s / 2, 0, e.y + s / 2); O.rotation.set(0, (-(e.def.dir || e.def.house || e.def.pole ? (e.def.pole ? this.poleDir(e) : e.d) : 0) * Math.PI) / 2, 0); O.scale.set(1, 1, 1); O.updateMatrix();
        (e.m = e.m || new THREE.Matrix4()).copy(O.matrix); void pop;
        G.main.setMatrixAt(i, e.m); G.main.setColorAt(i, (this._tc || (this._tc = C(0))).setScalar(0.92 + hash(e.x, e.y, 77) * 0.14)); if (G.glow) G.glow.setMatrixAt(i, e.m);
        G.parts.forEach((p, j) => p.setMatrixAt(i, this.partM(e, G.md.parts[j], 0)));
        for (const sm of [G.md.smoke, G.md.smoke2]) if (sm) { const v = new THREE.Vector3(...sm).applyMatrix4(e.m); this.smokers.push({ e, v, t: hash(e.x, e.y) * 2 }); }
      });
      for (const m of [G.main, G.glow, ...G.parts]) if (m) { m.count = L.length; m.instanceMatrix.needsUpdate = true; if (m.instanceColor) m.instanceColor.needsUpdate = true; }
    }
    this.syncFeet(by, see); this.syncPlants(R);
  }
  syncFeet(by, see) {
    let n = 0; const F = this.feet, O = this._o; for (const L of by.values()) for (const e of L) { if (!see(e) || e.type === 'weg' || e.def.water || n >= 4000) continue; const s = e.def.s, k = s + (e.def.deco || s === 1 ? 0.35 : 0.9); O.position.set(e.x + s / 2, 0.03, e.y + s / 2); O.rotation.set(0, 0, 0); O.scale.set(k, 1, k); O.updateMatrix(); F.setMatrixAt(n++, O.matrix); }
    F.count = n; F.instanceMatrix.needsUpdate = true; this.syncDecks(by, see);
  }
  // Pfahlbauten: unter jedem Feld im Wasser liegt ein Steg
  syncDecks(by, see) {
    const w = this.g.world.ground, O = this._o, P = []; for (const L of by.values()) for (const e of L) if (!e.def.water && !e.def.node && !e.def.belt && see(e)) for (let j = 0; j < e.def.s; j++) for (let i = 0; i < e.def.s; i++) if (inMap(e.x + i, e.y + j) && w[idx(e.x + i, e.y + j)] === WATER) P.push(e.x + i, e.y + j);
    const n = P.length / 2; if (n > (this.decks?.cap || 0)) { if (this.decks) { this.build.remove(this.decks); this.decks.dispose(); } const cap = Math.ceil(n * 1.5) + 32; this.deckG = this.deckG || deckGeo(); this.decks = this.inst(this.deckG, this.matMain, cap); this.decks.cap = cap; this.build.add(this.decks); }
    if (!this.decks) return; O.rotation.set(0, 0, 0); O.scale.set(1, 1, 1); for (let i = 0; i < n; i++) { O.position.set(P[i * 2] + 0.5, 0, P[i * 2 + 1] + 0.5); O.updateMatrix(); this.decks.setMatrixAt(i, O.matrix); } this.decks.count = n; this.decks.instanceMatrix.needsUpdate = true;
  }
  poleDir(e) { const w = (this.g.wires || []).find((q) => q[0] === e || q[1] === e); if (!w) return 0; return Math.abs(w[0].x - w[1].x) > Math.abs(w[0].y - w[1].y) ? 0 : 1; }
  runOf(e) { return e.st === undefined ? 1 : e.eff > 0 ? Math.max(0.3, e.eff) : e.def.lab ? 0.2 : 0; }
  partM(e, p, dt) {
    const run = this.runOf(e), A = this._pm || (this._pm = new THREE.Matrix4()), O = this._po || (this._po = new THREE.Object3D());
    if (e.a === undefined) e.a = hash(e.x, e.y) * 6;
    const a = e.a * p.speed; O.position.set(p.x, p.y, p.z); O.rotation.set(0, 0, 0);
    switch (p.axis) {
      case 'x': O.rotation.x = a; break; case 'y': O.rotation.y = a; break; case 'z': O.rotation.z = -a; break;
      case 'gx': O.rotation.set(0, a, Math.PI / 2, 'ZYX'); break; case 'gz': O.rotation.set(Math.PI / 2, a, 0, 'XYZ'); break;
      case 'flag': O.rotation.y = Math.sin(this.t * 1.7) * 0.35 + 0.3; break;
      case 'hammer': O.rotation.z = run ? -Math.abs(Math.sin(a)) * 0.5 + 0.25 : 0.25; break;
      case 'sway': O.rotation.y = Math.sin(a) * 0.9; break;
      case 'crane': { const act = this.g.time - (e.moved ?? -9) < 0.8; e.cr = (e.cr || 0) + dt * (act ? 5 : 0); O.rotation.y = act ? Math.PI * (0.5 + 0.5 * Math.cos(e.cr)) : 0.5; break; }
    }
    O.updateMatrix(); return A.multiplyMatrices(e.m, O.matrix);
  }
  syncWires() {
    const W = this.g.wires || []; this.wiresRef = W;
    if (this.wire) { this.build.remove(this.wire); this.wire.geometry.dispose(); this.wire = null; }
    const pos = [], add = (x0, y0, z0, x1, y1, z1, sag) => { let p = [x0, y0, z0]; for (let i = 1; i <= 6; i++) { const t = i / 6, q = [mix(x0, x1, t), mix(y0, y1, t) - sag * 4 * t * (1 - t), mix(z0, z1, t)]; pos.push(...p, ...q); p = q; } };
    for (const [a, b] of W) { const da = this.poleDir(a), db = this.poleDir(b); for (const s of [-0.34, 0.34]) add(a.x + 0.5 + (da ? s : 0), 1.78, a.y + 0.5 + (da ? 0 : s), b.x + 0.5 + (db ? s : 0), 1.78, b.y + 0.5 + (db ? 0 : s), 0.28); }
    for (const e of this.g.ents.values()) if (e.def.kw && e.net && e.pole) add(e.pole.x + 0.5, 1.7, e.pole.y + 0.5, e.x + e.def.s / 2, 0.95, e.y + e.def.s / 2, 0.12);
    if (!pos.length) return;
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3));
    this.wire = new THREE.LineSegments(g, this.wireMat || (this.wireMat = new THREE.LineBasicMaterial({ color: 0x2c2f33 }))); this.build.add(this.wire);
  }

  // ---------- Einblendungen ----------
  initOverlays() {
    const flat = new THREE.PlaneGeometry(1, 1).rotateX(-Math.PI / 2);
    const quad = (color, op, cap, s = 1) => { const m = this.inst(flat, new THREE.MeshBasicMaterial({ color, transparent: true, opacity: op, depthWrite: false }), cap, false); m.renderOrder = 3; m.userData.s = s; this.scene.add(m); return m; };
    this.oOk = quad(0xffffff, 0.42, 1200, 0.94); this.oBad = quad(0xe0442e, 0.62, 1200, 0.94); this.oArea = quad(0xffd55e, 0.2, 9216, 1); this.oArea.renderOrder = 2;
    const sh = new THREE.Shape(); sh.moveTo(0.34, 0); sh.lineTo(-0.1, 0.3); sh.lineTo(-0.1, 0.12); sh.lineTo(-0.34, 0.12); sh.lineTo(-0.34, -0.12); sh.lineTo(-0.1, -0.12); sh.lineTo(-0.1, -0.3);
    this.oArrow = this.inst(new THREE.ShapeGeometry(sh).rotateX(-Math.PI / 2), new THREE.MeshBasicMaterial({ color: 0x1d4e63, transparent: true, opacity: 0.95, depthWrite: false, depthTest: false }), 1200, false); this.oArrow.renderOrder = 6; this.scene.add(this.oArrow);
    this.ghostOk = new THREE.MeshLambertMaterial({ vertexColors: true, transparent: true, opacity: 0.72, side: THREE.DoubleSide }); this.ghostBad = new THREE.MeshLambertMaterial({ vertexColors: true, transparent: true, opacity: 0.6, color: 0xff6a55, side: THREE.DoubleSide });
    this.feet = this.inst(flat, new THREE.MeshBasicMaterial({ map: footTexture(), color: 0x16201c, transparent: true, opacity: 0.4, depthWrite: false }), 4000, false); this.feet.renderOrder = 1; this.scene.add(this.feet);
    this.ghosts = new THREE.Group(); this.scene.add(this.ghosts);
    const gc = document.createElement('canvas'); gc.width = gc.height = 64; const x = gc.getContext('2d'); x.strokeStyle = 'rgba(255,255,255,.9)'; x.lineWidth = 2.5; x.strokeRect(0, 0, 64, 64);
    const gt = new THREE.CanvasTexture(gc); gt.wrapS = gt.wrapT = THREE.RepeatWrapping; gt.repeat.set(MAP, MAP); gt.anisotropy = 8;
    this.grid = new THREE.Mesh(new THREE.PlaneGeometry(MAP, MAP).rotateX(-Math.PI / 2), new THREE.MeshBasicMaterial({ map: gt, transparent: true, opacity: 0.2, depthWrite: false })); this.grid.position.set(MAP / 2, 0.025, MAP / 2); this.grid.visible = false; this.scene.add(this.grid);
    const eg = new THREE.BufferGeometry(); eg.setAttribute('position', new THREE.Float32BufferAttribute(new Array(72 * 3).fill(0), 3));
    this.sel = new THREE.Mesh(eg, new THREE.MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0.95, depthWrite: false, side: THREE.DoubleSide })); this.sel.visible = false; this.sel.renderOrder = 4; this.sel.frustumCulled = false; this.scene.add(this.sel);
    // Hinweiszeichen über Gebäuden
    const sign = (bg, draw) => { const c = document.createElement('canvas'); c.width = c.height = 64; const k = c.getContext('2d'); k.fillStyle = '#fff'; k.beginPath(); k.arc(32, 32, 31, 0, TAU); k.fill(); k.fillStyle = bg; k.beginPath(); k.arc(32, 32, 26, 0, TAU); k.fill(); k.fillStyle = k.strokeStyle = '#fff'; k.lineWidth = 6; k.lineCap = 'round'; draw(k); const t = new THREE.CanvasTexture(c); t.colorSpace = THREE.SRGBColorSpace; const m = this.inst(new THREE.PlaneGeometry(0.62, 0.62), new THREE.MeshBasicMaterial({ map: t, transparent: true, depthTest: false, depthWrite: false }), 300, false); m.renderOrder = 9; this.scene.add(m); return m; };
    const txt = (s) => (k) => { k.font = '700 40px sans-serif'; k.textAlign = 'center'; k.textBaseline = 'middle'; k.fillText(s, 32, 34); };
    const bolt = (k) => { k.beginPath(); k.moveTo(36, 12); k.lineTo(20, 36); k.lineTo(30, 36); k.lineTo(27, 53); k.lineTo(45, 27); k.lineTo(34, 27); k.closePath(); k.fill(); };
    const man = (k) => { k.beginPath(); k.arc(32, 23, 8, 0, TAU); k.fill(); k.beginPath(); k.arc(32, 50, 15, Math.PI, 0); k.fill(); };
    const pause = (k) => { k.fillRect(22, 20, 7, 24); k.fillRect(35, 20, 7, 24); };
    this.signs = { noinput: sign('#c4402f', txt('!')), power: sign('#d99a1c', bolt), norecipe: sign('#2f6c8c', txt('?')), noworkers: sign('#8d4a86', man), blocked: sign('#6b777d', pause) };
  }
  place(mesh, i, x, y, z, s, ry = 0) { const O = this._pl || (this._pl = new THREE.Object3D()); O.position.set(x, y, z); O.rotation.set(0, ry, 0); O.scale.setScalar(s); O.updateMatrix(); mesh.setMatrixAt(i, O.matrix); }
  // list: [{type,x,y,d,ok}]
  setGhost(list, outs = []) {
    this.ghosts.clear(); let a = 0, b = 0, r = 0;
    for (const o of list || []) {
      const B = BUILDINGS[o.type], s = B?.s || 1;
      for (let j = 0; j < s; j++) for (let i = 0; i < s; i++) { const m = o.ok ? this.oOk : this.oBad, n = o.ok ? a++ : b++; if (n < 1200) this.place(m, n, o.x + i + 0.5, 0.06, o.y + j + 0.5, 0.94); }
      if (!B) continue;
      if (B.belt) { if (r < 1200) this.place(this.oArrow, r++, o.x + 0.5, 0.28, o.y + 0.5, 0.9, (-o.d * Math.PI) / 2); continue; }
      const md = model(modelKey(o.type, o.cfg, 0)), g = new THREE.Group(), mat = o.ok ? this.ghostOk : this.ghostBad;
      g.add(new THREE.Mesh(md.main, mat)); for (const p of md.parts) { const q = new THREE.Mesh(p.geo, mat); q.position.set(p.x, p.y, p.z); if (p.axis === 'gx') q.rotation.z = Math.PI / 2; g.add(q); }
      g.position.set(o.x + s / 2, 0.02, o.y + s / 2); g.rotation.y = B.dir || B.house ? (-o.d * Math.PI) / 2 : 0; this.ghosts.add(g);
      if (B.dir && r < 1200) this.place(this.oArrow, r++, o.x + s / 2 + DX[o.d] * (s / 2 + 0.55), 0.12, o.y + s / 2 + DY[o.d] * (s / 2 + 0.55), 1.15, (-o.d * Math.PI) / 2);
    }
    for (const e of outs) if (r < 1200) this.place(this.oArrow, r++, e.x + e.def.s / 2 + DX[e.d] * (e.def.s / 2 + 0.5), 0.34, e.y + e.def.s / 2 + DY[e.d] * (e.def.s / 2 + 0.5), 1.1, (-e.d * Math.PI) / 2);
    this.oOk.count = Math.min(a, 1200); this.oBad.count = Math.min(b, 1200); this.oArrow.count = r;
    this.oOk.instanceMatrix.needsUpdate = this.oBad.instanceMatrix.needsUpdate = this.oArrow.instanceMatrix.needsUpdate = true;
  }
  setArea(tiles, color = 0xffd55e) {
    const n = tiles ? tiles.length : 0; this.oArea.count = n; if (!n) return;
    this.oArea.material.color.set(color); tiles.forEach((t, i) => this.place(this.oArea, i, (t % MAP) + 0.5, 0.045, ((t / MAP) | 0) + 0.5, 1)); this.oArea.instanceMatrix.needsUpdate = true;
  }
  setSelect(x, y, w, h, color = 0xffffff) {
    this.sel.visible = w > 0; if (!(w > 0)) return;
    const p = [], b = 0.09, L = Math.min(0.55, w / 2), q = (x0, z0, x1, z1) => p.push(x0, 0.08, z0, x0, 0.08, z1, x1, 0.08, z1, x0, 0.08, z0, x1, 0.08, z1, x1, 0.08, z0), X = x - 0.05, Y = y - 0.05, R = x + w + 0.05, B = y + h + 0.05;
    q(X, Y, X + L, Y + b); q(X, Y, X + b, Y + L); q(R - L, Y, R, Y + b); q(R - b, Y, R, Y + L); q(X, B - b, X + L, B); q(X, B - L, X + b, B); q(R - L, B - b, R, B); q(R - b, B - L, R, B);
    while (p.length < 216) p.push(0, 0, 0);
    this.sel.geometry.attributes.position.array.set(p.slice(0, 216)); this.sel.geometry.attributes.position.needsUpdate = true; this.sel.geometry.setDrawRange(0, 48); this.sel.material.color.set(color);
  }

  // ---------- Leben: Rauch, Leute, Schiff, Möwen, Nordlicht ----------
  initFx() {
    this.puffs = []; this.puffM = this.inst(new THREE.IcosahedronGeometry(1, 1), new THREE.MeshLambertMaterial({ color: 0xf1f2ee, transparent: true, opacity: 0.5, depthWrite: false }), 260, false); this.scene.add(this.puffM);
    this.folk = this.inst(manGeo(), new THREE.MeshLambertMaterial({ vertexColors: true }), 64); const fc = [0xb8433a, 0x2f6c8c, 0xdba53f, 0x5f8f45, 0x8d4a86, 0xf0e6d2, 0x5d4232]; for (let i = 0; i < 64; i++) this.folk.setColorAt(i, C(fc[i % 7])); this.scene.add(this.folk);
    const s = shipGeo(); this.shipM = new THREE.Group(); const a = new THREE.Mesh(s.main, this.matMain); a.castShadow = true; this.shipM.add(a, new THREE.Mesh(s.glow, this.matGlow)); this.shipM.visible = false; this.shipM.scale.setScalar(1.15); this.scene.add(this.shipM);
    this.gulls = this.inst(gullGeo(), new THREE.MeshLambertMaterial({ vertexColors: true, side: THREE.DoubleSide }), 7); this.gulls.count = 7; this.scene.add(this.gulls);
    this.auroraMat = new THREE.ShaderMaterial({
      transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: THREE.AdditiveBlending, uniforms: { t: { value: 0 }, k: { value: 0 } },
      vertexShader: 'varying vec2 u; uniform float t; void main(){u=uv; vec3 p=position; p.z+=sin(p.x*.13+t*.22)*3.4+sin(p.x*.31-t*.17)*1.3; gl_Position=projectionMatrix*modelViewMatrix*vec4(p,1.);}',
      fragmentShader: 'varying vec2 u; uniform float t,k; float h(float x){return fract(sin(x*91.7)*4371.5);} float n(float x){float i=floor(x),f=fract(x);f=f*f*(3.-2.*f);return mix(h(i),h(i+1.),f);} void main(){float s=.45+.55*n(u.x*34.+t*.5)*n(u.x*9.-t*.23+4.);float r=.75+.25*n(u.x*150.);float v=smoothstep(0.,.12,u.y)*pow(1.-u.y,1.6);float e=smoothstep(0.,.12,u.x)*smoothstep(1.,.88,u.x);vec3 c=mix(vec3(.25,1.,.62),vec3(.55,.3,.95),smoothstep(.15,.85,u.y));gl_FragColor=vec4(c*s*r*v*e*k,1.);}',
    });
    this.aurora = new THREE.Group();
    for (let i = 0; i < 5; i++) { const m = new THREE.Mesh(new THREE.PlaneGeometry(120, 13, 90, 1), this.auroraMat); m.position.set(HOME + (i - 2) * 7, 13 + (i % 2) * 2, OFF + 8 + i * 20); m.rotation.y = 0.12 * (i - 2); this.aurora.add(m); }
    this.aurora.visible = false; this.scene.add(this.aurora);
    this.beam = new THREE.Mesh(new THREE.CylinderGeometry(3.2, 0.3, 60, 16, 1, true), new THREE.ShaderMaterial({ transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: THREE.AdditiveBlending, uniforms: { k: { value: 1 } }, vertexShader: 'varying vec2 u;void main(){u=uv;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}', fragmentShader: 'varying vec2 u;uniform float k;void main(){gl_FragColor=vec4(vec3(.35,1.,.75)*pow(1.-u.y,2.)*smoothstep(0.,.06,u.y)*.42*k,1.);}' })); this.beam.visible = false; this.scene.add(this.beam);
  }
  fx(dt) {
    const g = this.g, R = this.dist * 1.1 + 8, near = (x, z) => Math.abs(x - this.cx) < R && Math.abs(z - this.cz) < R, O = this._f || (this._f = new THREE.Object3D());
    // Rauch und Dampf
    if (this.dist < 75) {
      const add = (v, s, life, up) => { if (this.puffs.length < this.q.smoke) this.puffs.push({ x: v.x + (Math.random() - 0.5) * 0.1, y: v.y, z: v.z + (Math.random() - 0.5) * 0.1, s, life, t: 0, up, r: Math.random() * 6 }); };
      for (const s of this.smokers) {
        const e = s.e, on = e.def.house ? e.pop > 1 : e.def.deco || e.def.service ? true : e.eff > 0;
        if (!on || !near(s.v.x, s.v.z)) continue;
        s.t -= dt; if (s.t > 0) continue;
        if (e.def.deco) { s.t = 0.16; add(s.v, 0.045, 0.7, 0.5); } else if (e.def.house) { s.t = 1.3 + Math.random(); add(s.v, 0.08, 3, 0.45); } else { s.t = 0.4 + Math.random() * 0.25; add(s.v, e.def.fuel ? 0.2 : 0.13, 3.2, 0.7); }
      }
      this.ventT = (this.ventT || 0) - dt; if (this.ventT < 0) { this.ventT = 0.35; for (const P of this.parcels) for (const v of P.vents || []) if (near(v[0], v[1]) && !g.at(v[0] | 0, v[1] | 0)) add({ x: v[0], y: 0.1, z: v[1] }, 0.18, 2.6, 0.6); }
    }
    let n = 0;
    for (let i = this.puffs.length - 1; i >= 0; i--) {
      const p = this.puffs[i]; p.t += dt; if (p.t > p.life) { this.puffs.splice(i, 1); continue; }
      const k = p.t / p.life; p.y += p.up * dt; p.x += dt * 0.28 * g.wind * k * 2; O.position.set(p.x, p.y, p.z); O.rotation.set(p.r, p.r, 0); O.scale.setScalar(p.s * (0.6 + k * 2.2) * (k > 0.7 ? (1 - k) / 0.3 : 1)); O.updateMatrix(); this.puffM.setMatrixAt(n++, O.matrix);
    }
    this.puffM.count = n; this.puffM.instanceMatrix.needsUpdate = true;
    // Bewohner auf den Wegen
    const want = this.homes.length && this.night < 0.8 ? Math.min(this.q.people, 2 + (g.pop / 5) | 0) : 0;
    if (this.people.length < want && Math.random() < 0.2) { const h = this.homes[(Math.random() * this.homes.length) | 0]; for (let d = 0; d < 4; d++) { const x = h.x + (d === 0 ? 2 : d === 2 ? -1 : 0), y = h.y + (d === 1 ? 2 : d === 3 ? -1 : 0); if (this.walk(x, y)) { this.people.push({ x, y, nx: x, ny: y, k: 1, d, life: 20 + Math.random() * 40, v: 0.6 + Math.random() * 0.4 }); break; } } }
    n = 0;
    for (let i = this.people.length - 1; i >= 0; i--) {
      const p = this.people[i]; p.life -= dt; p.k += dt * p.v;
      if (p.k >= 1) {
        p.x = p.nx; p.y = p.ny; p.k = 0;
        if (p.life < 0 || !this.walk(p.x, p.y)) { this.people.splice(i, 1); continue; }
        let best = -1, bs = 0; for (let d = 0; d < 4; d++) { const X = p.x + DX[d], Y = p.y + DY[d]; if (!this.walk(X, Y)) continue; const s = Math.random() + (d === p.d ? 0.9 : 0) + (d === ((p.d + 2) & 3) ? -0.6 : 0) + (g.at(X, Y)?.type === 'weg' ? 1.2 : 0) + 1; if (s > bs) { bs = s; best = d; } }
        if (best >= 0) { p.d = best; p.nx = p.x + DX[best]; p.ny = p.y + DY[best]; }
      }
      if (n < 64) { O.position.set(mix(p.x, p.nx, p.k) + 0.5 + DY[p.d] * 0.2, Math.abs(Math.sin(p.k * 9)) * 0.03, mix(p.y, p.ny, p.k) + 0.5 - DX[p.d] * 0.2); O.rotation.set(0, 0, 0); O.scale.setScalar(Math.min(1.25, 1.25 * Math.min(1, p.life + 1))); O.updateMatrix(); this.folk.setMatrixAt(n++, O.matrix); }
    }
    this.folk.count = n; this.folk.instanceMatrix.needsUpdate = true;
    // Möwen
    for (let i = 0; i < 7; i++) { const a = this.t * (0.16 + i * 0.012) + i * 1.7, r = 5 + i * 1.6, X = HOME - 11 + Math.cos(a) * r + Math.sin(this.t * 0.05) * 14, Z = HOME + Math.sin(a) * r * 1.4 + Math.sin(this.t * 0.031) * 26; O.position.set(X, 5 + Math.sin(this.t + i) * 0.4, Z); O.rotation.set(Math.sin(this.t * 7 + i) * 0.12, -a - Math.PI / 2, 0); O.scale.setScalar(1.1); O.updateMatrix(); this.gulls.setMatrixAt(i, O.matrix); } this.gulls.instanceMatrix.needsUpdate = true;
    this.moveShip();
    // Nordlicht: erst ein Hauch in der Nacht, nach dem großen Bau in voller Pracht
    const won = g.projDone('nordlicht'), k = this.night * (won ? 1 : 0.2) * smooth(18, 42, this.dist); this.aurora.visible = k > 0.01; this.auroraMat.uniforms.k.value = k * 0.75; this.auroraMat.uniforms.t.value = this.t; this.water.uniforms.aur.value = this.night * (won ? 1 : 0.12);
    const m = g.monE?.nordlicht; this.beam.visible = !!(won && m); if (this.beam.visible) { this.beam.position.set(m.x + 2.5, 36, m.y + 2.5); this.beam.material.uniforms.k.value = 0.25 + this.night * 0.75; }
  }
  walk(x, y) { if (!inMap(x, y)) return false; const i = idx(x, y), t = this.g.world.ground[i]; if (t !== GRASS && t !== SAND) return false; const e = this.g.at(x, y); return !e || e.type === 'weg'; }
  // Weg vom Kartenrand zum Hafen. Mit under fährt das Schiff notfalls unter Brücken hindurch.
  shipRoute(g, h, under) {
    const G = g.world.ground, from = new Map(), q = []; let start = -1;
    // Tiefes Wasser bevorzugen: erst mit Abstand zum Ufer suchen, sonst überall
    const wat = (x, y) => inMap(x, y) && G[idx(x, y)] === WATER && (under || !g.grid[idx(x, y)]);
    for (let r = 0; r < 4 && start < 0; r++) for (let j = -1 - r; j <= 3 + r && start < 0; j++) for (let i = -1 - r; i <= 3 + r; i++) { const X = h.x + i, Y = h.y + j; if (wat(X, Y) && wat(X + 1, Y) + wat(X - 1, Y) + wat(X, Y + 1) + wat(X, Y - 1) >= 3) { start = idx(X, Y); break; } }
    if (start < 0) return false; from.set(start, -1); q.push(start); let end = -1;
    for (let k = 0; k < q.length; k++) { const i = q[k], x = i % MAP, y = (i / MAP) | 0; if (x === 0 || y === 0 || x === MAP - 1 || y === MAP - 1) { end = i; if (y === MAP - 1) break; } for (let d = 0; d < 4; d++) { const X = x + DX[d], Y = y + DY[d]; if (wat(X, Y) && !from.has(idx(X, Y))) { from.set(idx(X, Y), i); q.push(idx(X, Y)); } } }
    if (end < 0) return false; const pts = []; for (let c = end; c !== -1; c = from.get(c)) pts.push(new THREE.Vector3((c % MAP) + 0.5, 0, ((c / MAP) | 0) + 0.5));
    const a = pts[0], ox = a.x < 1 ? -1 : a.x > MAP - 1 ? 1 : 0, oz = a.z < 1 ? -1 : a.z > MAP - 1 ? 1 : 0; pts.unshift(new THREE.Vector3(a.x + ox * 40, 0, a.z + oz * 40));
    let P = pts.filter((_, i) => i % 3 === 0 || i === pts.length - 1 || i === 0); if (P.length < 2) return false; this.shipPath = new THREE.CatmullRomCurve3(P, false, 'centripetal');
    return true;
  }
  moveShip() {
    const g = this.g, h = g.harborE;
    if (!h) { this.shipM.visible = false; return; }
    if (this.shipFor !== h.id) {
      this.shipFor = h.id; this.shipPath = null; this.shipRoute(g, h, false) || this.shipRoute(g, h, true);
    }
    if (!this.shipPath) return;
    const s = (g.ship + (g.ticks % 20) / 20) % 60; let u = -1, back = false; if (s >= 8 && s < 30) u = 1 - (1 - (s - 8) / 22) ** 2; else if (s >= 30 && s < 38) u = 1; else if (s >= 38) { u = 1 - ((s - 38) / 22) ** 1.6; back = true; }
    this.shipM.visible = u > 0; if (u <= 0) return;
    const p = this.shipPath.getPointAt(clamp(u, 0, 1)), t = this.shipPath.getTangentAt(clamp(u, 0.001, 0.999)); this.shipM.position.set(p.x, -0.06 + Math.sin(this.t * 1.3) * 0.03, p.z);
    let a = Math.atan2(-t.z, t.x) + (back ? Math.PI : 0); const cur = this.shipM.rotation.y; let da = ((a - cur + Math.PI) % TAU + TAU) % TAU - Math.PI; this.shipM.rotation.y = cur + clamp(da, -0.03, 0.03) * (Math.abs(da) > 2.8 && s < 9 ? 100 : 1); this.shipM.rotation.x = Math.sin(this.t * 1.1) * 0.03;
  }

  // ---------- Licht ----------
  light(dt) {
    if (this.dayOn) this.clock += dt; else this.clock = this.dayLen * 0.2;
    const f = (this.clock / this.dayLen) % 1; // 0 Morgen, 0,35 Mittag, 0,7 Abend, 0,85 Nacht
    const n = (this.night = smooth(0.68, 0.77, f) * (1 - smooth(0.94, 1, f))), dusk = smooth(0.56, 0.68, f) * (1 - smooth(0.7, 0.78, f)) + (1 - smooth(0, 0.07, f)) * 0.9;
    const sc = C(0xffefcf).lerp(C(0xffa561), dusk * 0.75).lerp(C(0x9db9e8), n), a = mix(-0.9, 0.9, clamp(f / 0.72, 0, 1));
    this.sun.color.copy(sc); this.sun.intensity = mix(3.05, 0.85, n) - dusk * 0.4;
    this.hemi.color.set(0xdcecf2).lerp(C(0x5f7fb4), n); this.hemi.groundColor.set(0x8d9468).lerp(C(0x2c3b52), n); this.hemi.intensity = mix(1.3, 1.12, n);
    const S = clamp(this.dist * 0.95, 16, 70); this.sun.target.position.set(this.cx, 0, this.cz); this.sun.position.set(this.cx + Math.sin(a) * S * 1.2 + S * 0.3, S * 1.35, this.cz + S * 0.55 + Math.cos(a) * S * 0.2);
    if (this.sun.castShadow) { const c = this.sun.shadow.camera; if (Math.abs((this._S || 0) - S) > 0.5) { this._S = S; c.left = c.bottom = -S; c.right = c.top = S; c.near = 1; c.far = S * 4; c.updateProjectionMatrix(); } }
    const fog = C(0xc3d8dc).lerp(C(0xf0c9a2), dusk * 0.55).lerp(C(0x1c2c44), n); this.scene.fog.color.copy(fog); this.r.setClearColor(fog, 1); this.scene.fog.near = this.dist * 1.35 + 14; this.scene.fog.far = this.dist * 3.4 + 95;
    FX.fwNight.value = Math.max(n, dusk * 0.6); FX.fwTime.value = this.t; FX.fwCloud.value = (1 - n) * 0.9;
    this.matGlow.color.set(0x35505f).lerp(C(0xffcf7a), Math.max(n, dusk * 0.6));
    this.water.uniforms.sunD.value.copy(this.sun.position).sub(this.sun.target.position).normalize(); this.water.uniforms.sunC.value.copy(sc).multiplyScalar(mix(1, 0.5, n)); this.water.uniforms.sky.value.copy(fog); SKY.value.copy(fog);
    this.water.uniforms.lit.value.set(0xffffff).lerp(C(0xffd9b8), dusk * 0.5).lerp(C(0x5b77a8), n); this.water.uniforms.t.value = this.t; this.deep.color.set(0x2c5663).lerp(C(0x14243a), n);
  }

  // Wetter und Jahreszeit legen sich über das Tageslicht
  weather() {
    const T = this.seasonT ?? this.g.year ?? 0, on = this.weatherOn !== false, L = on ? lookAt(T) : { snow: 0, aut: 0, dry: 0, bloom: 1 }, W = (this.wx = on ? weatherAt(T) : { fall: 0, cloud: 0.6, gloom: 0, fog: 0 }), n = this.night, g = W.gloom, F = this.fall;
    const wet = W.snow ? 0 : W.fall; this.wet = (this.wet ?? wet) + (wet - (this.wet ?? wet)) * 0.01; FX.fwWet.value = this.wet; FX.fwSnow.value = L.snow; FX.fwAut.value = L.aut; FX.fwDry.value = L.dry; FX.fwCloud.value = (1 - n) * W.cloud * (1 - g * 0.6);
    this.sun.intensity *= 1 - g * 0.5; this.sun.color.lerp(C(0xdfe6ea), g * 0.6 * (1 - n)); this.hemi.intensity *= 1 - g * 0.12 - L.snow * 0.1; if (L.snow) this.hemi.groundColor.lerp(C(0xaab8c6), L.snow * 0.6 * (1 - n * 0.6));
    const f = this.scene.fog, k = Math.max(W.fog, W.fall * 0.35); f.color.lerp(C(0xb4bec4).multiplyScalar(1 - n * 0.8), g * 0.6); this.r.setClearColor(f.color, 1); SKY.value.copy(f.color); f.near *= 1 - k * 0.45; f.far *= 1 - k * 0.42;
    this.water.uniforms.sky.value.copy(f.color); this.water.uniforms.sunC.value.multiplyScalar(1 - g * 0.8);
    F.rain.visible = W.fall > 0.02 && !W.snow; F.snow.visible = W.fall > 0.02 && !!W.snow; F.uniforms.k.value = W.fall; F.uniforms.t.value = this.t % 4000; F.uniforms.c.value.set(this.cx, 0, this.cz); F.uniforms.box.value = clamp(this.dist * 1.7, 18, 120); F.uniforms.col.value.set(W.snow ? 0xffffff : 0xcfe0ea).multiplyScalar(1 - n * 0.45); F.snow.material.uniforms.px.value = this.r.getPixelRatio();
    if (this.tuftM) for (const m of this.tuftM) m.visible = L.snow < 0.5; if (this.tuftM) this.tuftM[1].visible = L.bloom > 0.15 && L.snow < 0.2;
  }

  // ---------- Kamera ----------
  updateCam(dt) {
    const k = 1 - Math.exp(-dt * 14); this.tx = clamp(this.tx, 0, MAP); this.tz = clamp(this.tz, 0, MAP); this.td = clamp(this.td, 9, 105);
    this.cx += (this.tx - this.cx) * k; this.cz += (this.tz - this.cz) * k; this.dist += (this.td - this.dist) * k; this.yaw += (this.tyaw - this.yaw) * k; this.setCam();
  }
  setCam() {
    const p = mix(0.74, 1.12, smooth(9, 90, this.dist)), c = Math.cos(p) * this.dist;
    this.cam.position.set(this.cx + Math.sin(this.yaw) * c, Math.sin(p) * this.dist, this.cz + Math.cos(this.yaw) * c); this.cam.lookAt(this.cx, 0, this.cz); this.cam.near = Math.max(0.5, this.dist * 0.08); this.cam.far = this.dist * 5 + 160; this.cam.updateProjectionMatrix(); this.cam.updateMatrixWorld();
  }
  pick(px, py, y = 0) {
    const v = this._v || (this._v = new THREE.Vector2()), o = this._pk || (this._pk = new THREE.Vector3()); v.set((px / this.w) * 2 - 1, -(py / this.h) * 2 + 1); this.ray.setFromCamera(v, this.cam); this.ground.constant = -y; return this.ray.ray.intersectPlane(this.ground, o) ? { x: o.x, y: o.z } : null;
  }
  project(x, y, z) { const v = this._pr || (this._pr = new THREE.Vector3()); v.set(x, y, z).project(this.cam); return { x: ((v.x + 1) / 2) * this.w, y: ((1 - v.y) / 2) * this.h, ok: v.z < 1 }; }

  // ---------- Bild ----------
  items(alpha) {
    const g = this.g, R = this.dist * 1.05 + 5, cnt = this._cnt || (this._cnt = {}); for (const k in cnt) cnt[k] = 0;
    if (this.dist > 95) { for (const k in this.itemMeshes) this.itemMeshes[k].count = 0; return; }
    for (const b of g.belts) {
      const L = b.items; if (!L.length || Math.abs(b.x - this.cx) > R || Math.abs(b.y - this.cz) > R) continue;
      const cxx = b.x + 0.5, czz = b.y + 0.5, dx = DX[b.d], dz = DY[b.d];
      for (let i = 0; i < L.length; i++) {
        const o = L[i], p = o.q + (o.p - o.q) * alpha, f = o.f; let x, z, h;
        if (f === b.d) { x = cxx + dx * (p - 0.5); z = czz + dz * (p - 0.5); h = f; }
        else {
          const fx = DX[f], fz = DY[f], turn = ((b.d - f + 4) & 3) === 1 ? 1 : -1;
          if (p <= 0) { x = cxx + fx * (p - 0.5); z = czz + fz * (p - 0.5); h = f; }
          else if (b.bd === 'I') { if (p < 0.5) { x = cxx + fx * (p - 0.5); z = czz + fz * (p - 0.5); h = f; } else { x = cxx + dx * (p - 0.5); z = czz + dz * (p - 0.5); h = b.d; } }
          else { const a = p * 1.5708, c = Math.cos(a) * 0.5, s = Math.sin(a) * 0.5; x = cxx - fx * 0.5 + dx * 0.5 - dx * c + fx * s; z = czz - fz * 0.5 + dz * 0.5 - dz * c + fz * s; h = f + turn * p; }
        }
        let M = this.itemMeshes[o.k], n = cnt[o.k] || 0;
        if (!M || n >= M.instanceMatrix.count) { const cap = M ? M.instanceMatrix.count * 2 : 64, N = this.inst(itemGeo(o.k), this.matItem, cap); if (M) { N.instanceMatrix.array.set(M.instanceMatrix.array); this.scene.remove(M); M.dispose(); } this.scene.add(N); this.itemMeshes[o.k] = M = N; }
        const A = M.instanceMatrix.array, j = n * 16, an = (-h * Math.PI) / 2, ca = Math.cos(an) * 1.15, sa = Math.sin(an) * 1.15;
        A[j] = ca; A[j + 1] = 0; A[j + 2] = -sa; A[j + 3] = 0; A[j + 4] = 0; A[j + 5] = 1.15; A[j + 6] = 0; A[j + 7] = 0; A[j + 8] = sa; A[j + 9] = 0; A[j + 10] = ca; A[j + 11] = 0; A[j + 12] = x; A[j + 13] = 0.21; A[j + 14] = z; A[j + 15] = 1;
        cnt[o.k] = n + 1;
      }
    }
    for (const k in this.itemMeshes) { const M = this.itemMeshes[k]; M.count = cnt[k] || 0; if (M.count) M.instanceMatrix.needsUpdate = true; }
  }
  drawSigns() {
    const n = { noinput: 0, power: 0, norecipe: 0, noworkers: 0, blocked: 0 }, O = this._s || (this._s = new THREE.Object3D()), R = this.dist * 1.05 + 5, sc = clamp(this.dist / 26, 0.9, 2.4);
    if (this.dist < 80 && this.showSigns) for (const e of this.status) {
      const s = e.st; if (!s || s === 'ok') continue;
      const k = s === 'noinput' ? 'noinput' : s === 'nopole' || s === 'nopower' || s === 'lowpower' ? 'power' : s === 'norecipe' || s === 'nostore' || s === 'nofront' ? 'norecipe' : s === 'noworkers' ? 'noworkers' : 'blocked';
      if ((k === 'blocked' || (k === 'noinput' && e.type === 'kran')) && this.dist > 30) continue; if (k === 'noinput' && (e.quiet = e.quiet ?? this.t) && this.t - e.quiet < 0) continue;
      if (Math.abs(e.x - this.cx) > R || Math.abs(e.y - this.cz) > R || n[k] >= 300) continue;
      // Kurzes Warten auf Nachschub ist normal und bekommt kein Zeichen
      if (e.stL !== s) { e.stL = s; e.stT = this.t; } if (this.t - e.stT < 2.5) continue;
      O.position.set(e.x + e.def.s / 2, (e.def.s === 1 ? 1.35 : e.def.s === 2 ? 2 : 2.4) + Math.sin(this.t * 2.4 + e.id) * 0.06, e.y + e.def.s / 2); O.quaternion.copy(this.cam.quaternion); O.scale.setScalar(sc * (k === 'blocked' ? 0.7 : 1)); O.updateMatrix(); this.signs[k].setMatrixAt(n[k]++, O.matrix);
    }
    for (const k in this.signs) { this.signs[k].count = n[k]; this.signs[k].instanceMatrix.needsUpdate = true; }
  }
  frame(dt, alpha, speed = 1) {
    const g = this.g; if (!g) return; dt = Math.min(dt, 0.1); this.t += dt; paintMore();
    if (g.topoDirty) g.rebuild(); if (g.netDirty) g.rebuildNets(); if (this.todo?.length) this.buildParcel(this.todo.pop());
    if (g.treeDirty) { g.treeDirty = false; const hit = new Set(); for (let i = 0; i < g.tree.length; i++) if (g.tree[i] !== this.treeSnap[i]) { hit.add(parcelOf(i % MAP, (i / MAP) | 0)); this.treeSnap[i] = g.tree[i]; } hit.forEach((p) => this.buildNature(p)); this.fill(); }
    if (this.structure !== g.structure) this.syncBuildings();
    else if (Math.hypot(this.cx - this.fx0, this.cz - this.fz0) > 3 || this.dist > this.fd0 * 1.06 || this.dist < this.fd0 * 0.8 || this.w / this.h !== this.fa0) this.fill();
    this.updateCam(dt); this.light(dt); this.weather();
    [1, 2, 3.5].forEach((v, i) => { this.beltTex[i].offset.x = -((this.t2 = (this.t2 || 0) + (i ? 0 : dt * speed)) * v) % 1; });
    if (this.dist < 70 && speed) for (const G of this.groups.values()) if (G.parts?.length && G.list.length) { G.list.forEach((e, i) => { e.a = (e.a || 0) + dt * speed * this.runOf(e); G.parts.forEach((p, j) => p.setMatrixAt(i, this.partM(e, G.md.parts[j], dt * speed))); }); G.parts.forEach((p) => { p.instanceMatrix.needsUpdate = true; }); }
    this.items(alpha); this.fx(dt); this.drawSigns(); this.r.render(this.scene, this.cam);
  }
}
