// Finger, Maus und Tastatur: Kamera bewegen, bauen, abreißen, kopieren.
import { MAP, BUILDINGS, TREE_RADIUS, DX, DY } from './data.js';
import { Game } from './sim.js';
import { idx, inMap, parcelOf, WATER } from './world.js';

const DRAG = new Set(['band', 'band2', 'band3', 'band4', 'weg', 'blumen', 'baum']);

export class Input {
  constructor(app) {
    this.app = app; this.p = new Map(); this.tool = null; this.dir = 0; this.pos = null; this.keys = new Set(); this.touch = matchMedia('(pointer: coarse)').matches;
    const c = app.canvas; c.style.touchAction = 'none';
    c.addEventListener('pointerdown', (e) => this.down(e)); c.addEventListener('pointermove', (e) => this.move(e));
    for (const t of ['pointerup', 'pointercancel']) c.addEventListener(t, (e) => this.up(e, t === 'pointercancel'));
    c.addEventListener('pointerleave', () => { if (!this.touch && !this.p.size && this.tool) { this.hover = null; this.redraw(); } });
    c.addEventListener('contextmenu', (e) => e.preventDefault());
    c.addEventListener('wheel', (e) => { e.preventDefault(); this.zoom(Math.exp(Math.sign(e.deltaY) * Math.min(0.25, Math.abs(e.deltaY) * 0.0016)), e.clientX, e.clientY); }, { passive: false });
    addEventListener('keydown', (e) => this.key(e)); addEventListener('keyup', (e) => this.keys.delete(e.code)); addEventListener('blur', () => { this.keys.clear(); this.p.clear(); });
  }
  get g() { return this.app.g; } get v() { return this.app.view; }
  tile(e) { const r = this.v.pick(e.x, e.y); return r ? [Math.floor(r.x), Math.floor(r.y)] : null; }
  zoom(f, x, y) {
    const v = this.v, a = v.pick(x, y); const old = v.td; v.td = Math.max(9, Math.min(105, v.td * f)); if (!a) return; const k = 1 - v.td / old; v.tx += (a.x - v.tx) * k; v.tz += (a.y - v.tz) * k;
  }

  // ---------- Werkzeuge ----------
  setTool(t) {
    this.tool = t; this.turned = false; this.path = null; this.rect = null; this.app.select(null); this.hover = null;
    if (t && (t.k === 'build' && !DRAG.has(t.type) || t.k === 'paste') && this.touch) { const s = t.k === 'paste' ? [t.plan.w, t.plan.h] : [BUILDINGS[t.type].s, BUILDINGS[t.type].s]; this.pos = [Math.round(this.v.tx - s[0] / 2), Math.round(this.v.tz - s[1] / 2)]; } else this.pos = null;
    this.v.grid.visible = !!t; this.redraw(); this.app.ui.toolChanged();
  }
  isDrag() { return this.tool?.k === 'build' && DRAG.has(this.tool.type); }
  rotate(s = 1) {
    if (this.tool?.k === 'paste') { this.tool.plan = Game.rotatePlan(this.tool.plan); if (s < 0) { this.tool.plan = Game.rotatePlan(Game.rotatePlan(this.tool.plan)); } } else if (this.tool) { this.dir = (this.dir + s + 4) & 3; this.turned = true; } else if (this.app.sel?.def.dir || this.app.sel?.def.belt || this.app.sel?.def.house) { this.g.turn(this.app.sel, this.app.sel.d + s); this.app.ui.play('tap'); }
    this.redraw();
  }
  size() { const t = this.tool; return t.k === 'paste' ? [t.plan.w, t.plan.h] : [BUILDINGS[t.type].s, BUILDINGS[t.type].s]; }
  area(type, x, y) {
    const b = BUILDINGS[type], s = b.s, T = []; const g = this.g;
    if (b.pole || b.kw) { const S = new Set(); const add = (px, py) => { for (let j = -4; j <= 4; j++) for (let i = -4; i <= 4; i++) if (inMap(px + i, py + j)) S.add(idx(px + i, py + j)); }; for (const e of g.ents.values()) if (e.def.pole) add(e.x, e.y); if (b.pole && x !== undefined) add(x, y); return [[...S], 0xffd55e]; }
    if (x === undefined) return [null];
    const r = b.service ? b.r : b.deco && b.deco >= 1 ? 5.5 : 0;
    if (r) { const cx = x + s / 2, cy = y + s / 2; for (let j = -15; j <= 18; j++) for (let i = -15; i <= 18; i++) if (inMap(x + i, y + j) && Math.hypot(x + i + 0.5 - cx, y + j + 0.5 - cy) <= r) T.push(idx(x + i, y + j)); return [T, 0x9fe0ff]; }
    if (b.extract === 'wald') { for (let j = -TREE_RADIUS; j <= TREE_RADIUS + 1; j++) for (let i = -TREE_RADIUS; i <= TREE_RADIUS + 1; i++) if (inMap(x + i, y + j)) T.push(idx(x + i, y + j)); return [T, 0xb7f08a]; }
    return [null];
  }
  redraw() {
    const g = this.g, v = this.v, t = this.tool; let list = null, area = [null]; this.info = null;
    if (t?.k === 'build') {
      if (this.isDrag()) {
        const L = this.path || (this.hover && !this.touch ? this.plan(this.hover, this.hover) : null);
        if (L) { const c = {}; list = L.map((o) => { if (!o.skip && !o.why) { const old = g.at(o.x, o.y), k = g.costAt(o.type, o.x, o.y), h = old ? g.costAt(old.type, o.x, o.y) : {}; for (const i in k) c[i] = (c[i] || 0) + k[i] - (h[i] || 0); } return { ...o, ok: !o.why }; }); this.info = { cost: c, why: L.find((o) => o.why)?.why, n: L.length }; }
        area = BUILDINGS[t.type].deco && this.hover ? this.area(t.type, this.hover[0], this.hover[1]) : [null];
      } else {
        const p = this.pos; if (p && !this.turned) { if (t.type === 'kran') this.faceAway(p); else if (t.type === 'fischerei' || t.type === 'badesteg') this.faceLand(p); } area = this.area(t.type, p?.[0], p?.[1]);
        if (p) { const why = g.blocked(t.type, p[0], p[1], this.dir); this.info = { why, cost: g.costAt(t.type, p[0], p[1]), hint: why ? null : this.hint(t.type, p[0], p[1]) }; list = [{ type: t.type, x: p[0], y: p[1], d: this.dir, ok: !why && g.has(BUILDINGS[t.type].cost) }]; }
      }
    } else if (t?.k === 'paste' && this.pos) {
      const [x, y] = this.pos, store = t.plan.list.some((o) => BUILDINGS[o.type].store);
      list = t.plan.list.map((o) => { const w = g.blocked(o.type, x + o.x, y + o.y, o.d); return { ...o, x: x + o.x, y: y + o.y, ok: !w || (o.type === 'kran' && store && w.startsWith('Muss')) }; });
      const bad = list.filter((o) => !o.ok).length; this.info = { cost: g.planCost(t.plan, x, y), why: bad ? `${bad} Teile passen hier nicht` : null };
    } else if (this.rect) { const [a, b, c, d] = this.norm(this.rect); list = []; for (let y = b; y <= d; y++) for (let x = a; x <= c; x++) if (list.length < 1100) list.push({ x, y, ok: t?.k !== 'del' }); }
    v.setGhost(list, this.outs()); v.setArea(area[0], area[1]);
    const s = this.app.sel; if (!t && s) { v.setSelect(s.x, s.y, s.def.s, s.def.s); const a = this.area(s.type, s.x, s.y); v.setArea(a[0], a[1]); } else v.setSelect(0, 0, 0, 0);
    this.app.ui.toolInfo(this.info);
  }
  // Ein Kran zeigt von selbst vom Lager weg, solange ihn niemand dreht
  faceAway([x, y]) { for (let d = 0; d < 4; d++) if (this.g.at(x - DX[d], y - DY[d])?.def.store && !this.g.at(x + DX[d], y + DY[d])?.def.store) { this.dir = d; return; } }
  // Die Fischerei schaut zum Wasser und gibt zum Land hin aus, solange sie niemand dreht
  faceLand([x, y]) {
    // Wasser direkt davor zählt am meisten, dahinter und daneben etwas weniger
    const g = this.g, w = (a, b) => (inMap(a, b) && g.world.ground[idx(a, b)] === WATER ? 1 : 0);
    const wet = (d) => { let n = 0; for (const [a, b] of g.frontTiles('fischerei', x, y, d)) for (let k = 0; k < 3; k++) for (let q = -1; q < 2; q++) n += w(a + DX[d] * k + DY[d] * q, b + DY[d] * k + DX[d] * q) * (k || q ? 1 : 6); return n; }; let best = -1, bs = 0;
    for (let d = 0; d < 4; d++) { const v = wet((d + 2) & 3) - wet(d); if (v > bs || (v === bs && v > 0 && d === this.dir)) { bs = v; best = d; } }
    if (best >= 0) this.dir = best;
  }
  // Pfeile an Ausgängen: beim gewählten Gebäude, beim Bandziehen an allen
  outs() { const L = [], s = this.app.sel, add = (e) => { if (e.def.dir && !e.def.sight) L.push(e); }; if (this.tool?.k === 'build' && BUILDINGS[this.tool.type].belt) for (const e of this.g.ents.values()) add(e); else if (!this.tool && s) add(s); return L; }
  hint(type, x, y) {
    const b = BUILDINGS[type], g = this.g;
    if (b.extract === 'erz') { const o = g.oreUnder(type, x, y); return { ore: o.k, f: o.f }; }
    if (b.extract === 'wald') return { text: `Wald: ${Math.min(100, Math.round((g.treesNear(x, y) / 14) * 100))} %` };
    if (b.kw && !b.pole) { let ok = false; for (const e of g.ents.values()) if (e.def.pole) { const cx = Math.max(x, Math.min(e.x, x + b.s - 1)), cy = Math.max(y, Math.min(e.y, y + b.s - 1)); if (Math.max(Math.abs(cx - e.x), Math.abs(cy - e.y)) <= 4) ok = true; } if (!ok) return { text: 'Mast fehlt noch' }; }
    return null;
  }
  norm([a, b, c, d]) { return [Math.max(0, Math.min(a, c)), Math.max(0, Math.min(b, d)), Math.min(MAP - 1, Math.max(a, c)), Math.min(MAP - 1, Math.max(b, d))]; }
  plan(a, b) {
    const type = this.tool.type;
    if (BUILDINGS[type].belt) { this.g.lastDir = this.dir; if (a[0] === b[0] && a[1] === b[1]) { const why = this.g.blocked(type, a[0], a[1]); return [{ x: a[0], y: a[1], d: this.dir, type, why, skip: false }]; } return this.g.planBelt(type, a[0], a[1], b[0], b[1], this.hf); }
    const L = this.g.planBelt('band', a[0], a[1], b[0], b[1], this.hf); return L.map((o) => { const e = this.g.at(o.x, o.y); return { x: o.x, y: o.y, d: 0, type, skip: e?.type === type, why: e?.type === type ? null : this.g.blocked(type, o.x, o.y) }; });
  }
  commit() {
    const t = this.tool, g = this.g, ui = this.app.ui; if (!t) return;
    if (t.k === 'paste') { if (!this.pos) return; const r = g.pastePlan(t.plan, ...this.pos); if (r.built) { ui.play('place'); if (this.touch) this.pos = null; } if (r.short) ui.miss(r.short); else if (!r.built) { ui.play('err'); ui.toast('Hier passt der Bauplan nicht hin'); } this.redraw(); return; }
    if (t.k !== 'build') return;
    if (this.isDrag()) {
      const L = this.path; if (!L) return; const rec = []; let n = 0, short = null, why = null;
      const belt = BUILDINGS[t.type].belt;
      if (belt && L.length && this.from) this.dock(L);
      for (const o of L) { if (o.skip) continue; const r = g.place(o.type, o.x, o.y, o.d, {}, rec); if (r.ok) { if (!r.same) n++; } else if (r.why === 'cost') { short = r.missing; break; } else why = r.why; }
      g.pushUndo(rec); if (n) ui.play('belt'); if (short) ui.miss(short); else if (why) { ui.toast(why); if (!n) ui.play('err'); }
      if (belt && L.length > 1) this.dir = L[L.length - 1].d; return;
    }
    if (!this.pos) return; const rec = [], [x, y] = this.pos, r = g.place(t.type, x, y, this.dir, t.cfg || {}, rec);
    if (!r.ok) { ui.play('err'); if (r.why === 'cost') ui.miss(r.missing); else ui.toast(r.why); return; }
    g.pushUndo(rec); ui.play('place');
    if (r.e.def.recipes && !r.e.rec || (r.e.type === 'sortierer' && !r.e.item)) { this.setTool(null); this.app.select(r.e); return; }
    if (BUILDINGS[t.type].unique) { this.setTool(null); this.app.select(r.e); return; }
    // Am Handy verschwindet die Vorschau, sonst sähe das neue Haus wie ein Fehler aus
    if (this.touch) this.pos = null;
    this.redraw();
  }
  // Wer ein Band aus einer Maschine zieht, meint ihren Ausgang: sie dreht sich passend, wenn vorn nichts hängt.
  dock(L) {
    const g = this.g, e = g.at(...this.from), o = L[0]; if (!e || !e.def.dir || !(e.def.extract || e.def.recipes || e.type === 'kran') || !o || g.at(o.x, o.y) === e) return;
    const s = e.def.s, d = o.x >= e.x + s ? 0 : o.y >= e.y + s ? 1 : o.x < e.x ? 2 : 3; if (e.d === d) return;
    const used = g.frontTiles(e.type, e.x, e.y, e.d).some(([x, y]) => { const n = g.at(x, y); return n && g.canTake(n, e.d); }); if (!used) { g.turn(e, d); this.app.ui.toast('Ausgang zum Band gedreht'); }
  }

  // ---------- Zeiger ----------
  down(e) {
    this.app.wake(); this.touch = e.pointerType !== 'mouse'; try { this.app.canvas.setPointerCapture(e.pointerId); } catch { /* egal */ }
    const q = { x: e.clientX, y: e.clientY, sx: e.clientX, sy: e.clientY, b: e.button, t: performance.now(), moved: false }; this.p.set(e.pointerId, q);
    document.activeElement?.blur?.();
    if (this.p.size === 2) { this.mode = 'pinch'; this.path = this.rect = null; this.redraw(); this.pinch = null; return; }
    if (this.p.size > 2) return;
    const T = this.tile(q); this.mode = 'pan';
    if (q.b === 0 && this.tool && T) {
      if (this.isDrag()) { this.mode = 'draw'; this.from = T; this.hover = T; this.hf = null; this.path = this.plan(T, T); this.redraw(); }
      else if (this.tool.k === 'del' || this.tool.k === 'copy') { this.mode = 'rect'; this.rect = [...T, ...T]; this.redraw(); }
      else if (this.touch && this.pos) { const [w, h] = this.size(); if (T[0] >= this.pos[0] - 1 && T[1] >= this.pos[1] - 1 && T[0] <= this.pos[0] + w && T[1] <= this.pos[1] + h) { this.mode = 'ghost'; this.grab = [T[0] - this.pos[0], T[1] - this.pos[1]]; } }
    }
  }
  move(e) {
    const q = this.p.get(e.pointerId);
    if (!q) { if (e.pointerType === 'mouse' && this.tool) { this.hoverAt({ x: e.clientX, y: e.clientY }); } else if (e.pointerType === 'mouse') this.lastXY = { x: e.clientX, y: e.clientY }; return; }
    const px = q.x, py = q.y; q.x = e.clientX; q.y = e.clientY; if (Math.hypot(q.x - q.sx, q.y - q.sy) > (this.touch ? 9 : 5)) q.moved = true;
    if (this.mode === 'pinch' && this.p.size >= 2) {
      const [a, b] = [...this.p.values()], n = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2, d: Math.hypot(a.x - b.x, a.y - b.y), r: Math.atan2(a.y - b.y, a.x - b.x) }, o = this.pinch;
      if (o) { this.pan(o.x, o.y, n.x, n.y); if (o.d > 10) this.zoom(o.d / n.d, n.x, n.y); let r = n.r - o.r; if (r > Math.PI) r -= 2 * Math.PI; if (r < -Math.PI) r += 2 * Math.PI; this.turnSum = (this.turnSum || 0) + r; if (Math.abs(this.turnSum) > 0.22) this.v.tyaw += r; }
      else this.turnSum = 0; this.pinch = n; return;
    }
    if (!q.moved && this.mode !== 'draw') return;
    if (this.mode === 'pan') { if (q.b === 1 || (q.b === 2 && e.shiftKey)) this.v.tyaw -= (q.x - px) * 0.006; else this.pan(px, py, q.x, q.y); return; }
    const T = this.tile(q); if (!T) return;
    if (this.mode === 'draw') this.drawTo(T); else if (this.mode === 'rect') { this.rect[2] = T[0]; this.rect[3] = T[1]; this.redraw(); } else if (this.mode === 'ghost') { this.pos = [T[0] - this.grab[0], T[1] - this.grab[1]]; this.redraw(); }
  }
  drawTo(T) { if (this.hover && T[0] === this.hover[0] && T[1] === this.hover[1]) return; this.hover = T; const dx = Math.abs(T[0] - this.from[0]), dy = Math.abs(T[1] - this.from[1]); if (dx + dy === 0) this.hf = null; else if (this.hf === null || dx === 0 || dy === 0) this.hf = dx >= dy; this.path = this.plan(this.from, T); this.redraw(); }
  hoverAt(q) { const T = this.tile(q); if (!T) return; if (this.isDrag()) { if (!this.hover || T[0] !== this.hover[0] || T[1] !== this.hover[1]) { this.hover = T; this.redraw(); } } else if (this.tool.k === 'build' || this.tool.k === 'paste') { const [w, h] = this.size(), r = this.v.pick(q.x, q.y), n = [Math.round(r.x - w / 2), Math.round(r.y - h / 2)]; if (!this.pos || n[0] !== this.pos[0] || n[1] !== this.pos[1]) { this.pos = n; this.redraw(); } } }
  pan(x0, y0, x1, y1) { const a = this.v.pick(x0, y0), b = this.v.pick(x1, y1); if (!a || !b) return; const m = this.v.dist * 0.5; let dx = a.x - b.x, dy = a.y - b.y; const l = Math.hypot(dx, dy); if (l > m) { dx *= m / l; dy *= m / l; } this.v.tx += dx; this.v.tz += dy; this.v.cx += dx; this.v.cz += dy; this.v.setCam(); }
  up(e, cancel) {
    const q = this.p.get(e.pointerId); if (!q) return; this.p.delete(e.pointerId); const mode = this.mode;
    if (mode === 'pinch') { this.pinch = null; if (!this.p.size) this.mode = null; return; } this.mode = null;
    if (cancel) { this.path = this.rect = null; this.redraw(); return; }
    if (mode === 'draw') { this.commit(); this.path = null; if (this.touch) this.hover = null; this.redraw(); return; }
    if (mode === 'rect') { const R = this.norm(this.rect); this.rect = null; this.finishRect(R, q.moved); return; }
    if (q.moved) return;
    if (q.b === 2) { if (this.tool) this.setTool(null); else this.app.select(null); return; }
    if (q.b !== 0) return; const T = this.tile(q); if (!T) return;
    if (this.tool) { // Tippen: Vorschau setzen, zweites Tippen baut. Maus: Klick baut.
      if (!this.touch) { this.hoverAt(q); this.commit(); return; }
      const [w, h] = this.size(); if (mode === 'ghost' && this.pos && T[0] >= this.pos[0] && T[1] >= this.pos[1] && T[0] < this.pos[0] + w && T[1] < this.pos[1] + h) this.commit(); else { this.pos = [T[0] - ((w - 1) >> 1), T[1] - ((h - 1) >> 1)]; this.app.ui.play('tap'); this.redraw(); } return;
    }
    const hit = this.hitEntity(q) || this.g.at(...T); if (hit) { this.app.select(hit); this.app.ui.play('tap'); return; }
    this.app.select(null); if (inMap(...T)) { const p = parcelOf(...T); if (!this.g.land[p]) this.app.ui.askLand(p); }
  }
  // Hohe Gebäude auch an Wand und Dach treffen
  hitEntity(q) { for (const y of [1.3, 0.7]) { const r = this.v.pick(q.x, q.y, y); if (!r) continue; const e = this.g.at(Math.floor(r.x), Math.floor(r.y)); if (e && e.def.s > 1) return e; } return null; }
  finishRect(R, moved) {
    const g = this.g, ui = this.app.ui;
    if (this.tool.k === 'del') {
      const rec = []; let n = 0; const seen = new Set(); for (let y = R[1]; y <= R[3]; y++) for (let x = R[0]; x <= R[2]; x++) { const e = g.at(x, y); if (e && !seen.has(e.id)) { seen.add(e.id); if (g.demolish(x, y, rec)) n++; else ui.toast(e.def.fixed ? 'Das Kontor bleibt stehen' : 'Das lässt sich nicht mehr abreißen'); } }
      g.pushUndo(rec); if (n) { ui.play('del'); if (n > 3) ui.toast(`${n} Teile abgerissen, alles zurück im Lager`, 'Rückgängig', () => this.undo()); } this.redraw();
    } else { const p = g.copyArea(...R); if (!p.list.length) { ui.toast(moved ? 'In der Auswahl steht nichts' : 'Ziehe ein Rechteck über deine Anlage'); this.redraw(); return; } this.app.clip = p; this.setTool({ k: 'paste', plan: p }); }
  }
  undo() { const r = this.g.doUndo(); if (r?.missing) { this.app.ui.miss(r.missing); return; } if (r) { this.app.ui.play('del'); this.redraw(); } else this.app.ui.toast('Nichts zum Rückgängigmachen'); }

  // ---------- Tasten ----------
  key(e) {
    if (e.target.closest?.('input,textarea,select')) return; const ui = this.app.ui; this.app.wake();
    if ((e.ctrlKey || e.metaKey) && e.code === 'KeyZ') { e.preventDefault(); this.undo(); return; } if (e.ctrlKey || e.metaKey || e.altKey) return;
    this.keys.add(e.code); if (e.repeat) return;
    const k = e.code;
    if (k === 'Escape') { if (this.tool) this.setTool(null); else if (!ui.closeAll()) this.app.select(null); }
    else if (k === 'KeyR') this.rotate(e.shiftKey ? -1 : 1); else if (k === 'KeyX') this.setTool(this.tool?.k === 'del' ? null : { k: 'del' }); else if (k === 'KeyC') ui.copyTool(); else if (k === 'KeyZ') this.undo();
    else if (k === 'KeyB') this.setTool({ k: 'build', type: this.bestBelt() }); else if (k === 'KeyF') this.pipette(); else if (k === 'KeyT') ui.open('forschung'); else if (k === 'KeyL') ui.open('lager');
    else if (k === 'Space') { e.preventDefault(); this.app.setSpeed(this.app.speed ? 0 : 1); } else if (k === 'Enter' && e.target === document.body) this.commit(); else if (/^Digit[1-7]$/.test(k)) ui.openBuild(+k[5] - 1);
  }
  bestBelt() { return ['band4', 'band3', 'band2', 'band'].find((b) => this.g.unlocked(b)); }
  pipette() { const e = this.app.sel || (this.lastXY && this.g.at(...(this.tile(this.lastXY) || [-1, -1]))); if (e && e.def.cat) { const cfg = this.g.cfgOf(e); delete cfg.tier; delete cfg.pop; delete cfg.lvl; this.dir = e.d; this.setTool({ k: 'build', type: e.type, cfg }); } }
  tick(dt) {
    const v = this.v, K = this.keys, s = v.dist * 0.9 * dt; let x = 0, y = 0; if (K.has('KeyW') || K.has('ArrowUp')) y--; if (K.has('KeyS') || K.has('ArrowDown')) y++; if (K.has('KeyA') || K.has('ArrowLeft')) x--; if (K.has('KeyD') || K.has('ArrowRight')) x++;
    if (this.mode === 'draw' || this.mode === 'rect' || this.mode === 'ghost') { const q = [...this.p.values()][0], m = 46; if (q?.moved) { if (q.x < m) x -= 0.6; if (q.x > v.w - m) x += 0.6; if (q.y < m + 40) y -= 0.6; if (q.y > v.h - m - 70) y += 0.6; if (x || y) { const T = this.tile(q); if (T) { if (this.mode === 'draw') this.drawTo(T); else if (this.mode === 'rect') { this.rect[2] = T[0]; this.rect[3] = T[1]; this.redraw(); } } } } }
    if (x || y) { const c = Math.cos(v.yaw), n = Math.sin(v.yaw); v.tx += (x * c + y * n) * s; v.tz += (-x * n + y * c) * s; }
    if (K.has('KeyQ')) v.tyaw -= dt * 1.6; if (K.has('KeyE')) v.tyaw += dt * 1.6; if (K.has('NumpadAdd') || K.has('BracketRight')) v.td *= 1 - dt * 1.2; if (K.has('NumpadSubtract') || K.has('Slash')) v.td *= 1 + dt * 1.2;
  }
}
