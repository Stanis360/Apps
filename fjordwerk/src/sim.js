// Spielregeln ohne Darstellung. Läuft im Browser und in Node (Tests).
import {
  TICK, MAP, CORE, OFF, PARCEL, DX, DY, BELT_SPACING, BELT_SPEED, TREE_RADIUS, ITEMS, ITEM_IDS, PACKS, ORES,
  RECIPES, BUILDINGS, TIERS, TECHS, STAGES, PROJECTS, LEVELS, EXPEDITIONS, QUESTS, FEATS, SERVICE_NAMES } from './data.js';
import { City, CITY_SAVE } from './city.js';
import { makeWorld, goodSeed, rng, idx, inMap, parcelOf, WATER, GRASS, ROCK } from './world.js';

export const SAVE_VERSION = 1;
const PAR = MAP / PARCEL;
const LAB_T = 5;
const SECS = 60;
const zero = () => Object.fromEntries(ITEM_IDS.map((k) => [k, 0]));

export class Game {
  constructor(seed = 1, exact = false, gen = 2) {
    this.seed = exact ? seed : goodSeed(seed);
    this.world = makeWorld(this.seed, gen);
    this.tree = this.world.tree;
    this.rand = rng((this.seed ^ 0x5bd1e995) >>> 0);
    this.grid = new Int32Array(MAP * MAP); // 0 = frei, sonst Gebäude-Nummer
    this.ents = new Map();
    this.nextId = 1;
    this.time = 0; this.ticks = 0;
    this.taler = 450;
    this.stock = zero();
    Object.assign(this.stock, { bretter: 80, quader: 40, eisen: 10, fisch: 20 });
    this.made = zero(); this.madeTotal = 0;
    this.land = new Uint8Array(PAR * PAR);
    for (const [x, y] of [[2, 2], [3, 2], [2, 3], [3, 3]]) this.land[(y + OFF / PARCEL) * PAR + x + OFF / PARCEL] = 1;
    this.landBought = 0;
    this.techs = {}; this.research = null; this.queue = []; this.resProg = 0; // bezahlte Einheiten
    this.quest = 0; this.feats = {};
    this.pop = 0; this.jobs = 0; this.happy = 1; this.workF = 1; this.taxRate = 0;
    this.powerMade = 0; this.powerUse = 0; this.wind = 0.7; this.nets = [];
    this.trades = 0; this.fame = 0; this.orders = []; this.nextOrder = 1; this.ship = 0; this.sell = {}; this.shipLog = null;
    this.proj = {}; for (const p in PROJECTS) this.proj[p] = { s: 0, h: {}, p: false }; // Abschnitt, geliefert, angehalten
    this.exp = { ships: [], done: {}, posts: {} };
    this.flow = { t: 0, in: zero(), out: zero(), taler: 0, hist: [] };
    this.rates = { in: zero(), out: zero(), taler: 0 };
    this.series = [];
    this.needF = {}; this.wishF = {};
    this.listeners = new Set();
    this.topoDirty = true; this.netDirty = true; this.homeDirty = true;
    this.belts = []; this.machines = []; this.houses = [];
    this.undo = []; this.initCity();
    const k = this._add('kontor', this.world.start.x - 1, this.world.start.y - 1, 0);
    this.kontor = k.id;
  }

  on(f) { this.listeners.add(f); return () => this.listeners.delete(f); }
  emit(type, data) { for (const f of this.listeners) f(type, data); }

  // Kurzformen für das Nordlichtwerk, so heißen die Felder auch in alten Spielständen
  get stage() { return this.proj.nordlicht.s; } set stage(v) { this.proj.nordlicht.s = v; }
  get stageHave() { return this.proj.nordlicht.h; } set stageHave(v) { this.proj.nordlicht.h = v; }
  get monumentPaused() { return this.proj.nordlicht.p; } set monumentPaused(v) { this.proj.nordlicht.p = v; }
  projDone(p) { return this.proj[p].s >= PROJECTS[p].stages.length; }

  // ---------- Abfragen ----------
  at(x, y) { return inMap(x, y) ? this.ents.get(this.grid[idx(x, y)]) : undefined; }
  owned(x, y) { return inMap(x, y) && this.land[parcelOf(x, y)] === 1; }
  hasTech(t) { return !t || (this.techs[t] || 0) > 0; }
  unlocked(type) { const b = BUILDINGS[type]; return b.techs ? b.techs.some((t) => this.hasTech(t)) : this.hasTech(b.tech); }
  recipesFor(type) { return (BUILDINGS[type].recipes || []).filter((r) => this.hasTech(RECIPES[r].tech)); }
  bonus(k) {
    let s = 0;
    for (const t in this.techs) if (TECHS[t]?.e?.[k]) s += TECHS[t].e[k] * this.techs[t];
    for (const p in PROJECTS) if (PROJECTS[p].e?.[k] && this.projDone(p)) s += PROJECTS[p].e[k];
    for (const x in this.exp.done) if (EXPEDITIONS[x]?.e?.[k]) s += EXPEDITIONS[x].e[k];
    return s + this.cityBonus(k);
  }
  cap() { return this.capVal; }
  has(cost, times = 1) {
    for (const k in cost) if ((k === 'taler' ? this.taler : this.stock[k]) < cost[k] * times) return false;
    return true;
  }
  missing(cost, times = 1) {
    const m = {};
    for (const k in cost) { const h = k === 'taler' ? this.taler : this.stock[k]; if (h < cost[k] * times) m[k] = Math.ceil(cost[k] * times - h); }
    return m;
  }
  pay(cost, f = 1) {
    for (const k in cost) if (k === 'taler') this.taler -= cost[k] * f; else this.stock[k] -= cost[k] * f;
  }
  countBelts() { let n = 0; for (const e of this.ents.values()) if (e.def.belt) n++; return n; }
  countDeco() { let n = 0; for (const e of this.ents.values()) if (e.def.deco) n++; return n; }
  count(type) { let n = 0; for (const e of this.ents.values()) if (e.type === type) n++; return n; }
  costAt(type, x, y) {
    const b = BUILDINGS[type], c = b.cost, wet = b.water ? 0 : this.wetTiles(type, x, y);
    if (!wet) return c;
    if (b.belt || b.node) return b.belt ? { ...c, bretter: (c.bretter || 0) + 1 } : c;
    return { ...c, bretter: (c.bretter || 0) + wet * 3, beton: (c.beton || 0) + wet };
  }

  // Felder unter dem Gebäude, die im Wasser liegen: dort steht es auf Pfählen
  wetTiles(type, x, y) { const s = BUILDINGS[type].s; let n = 0; for (let j = 0; j < s; j++) for (let i = 0; i < s; i++) if (inMap(x + i, y + j) && this.world.ground[idx(x + i, y + j)] === WATER) n++; return n; }
  // Gibt null zurück, wenn der Platz passt, sonst den Grund.
  blocked(type, x, y, d = 0) {
    const b = BUILDINGS[type], g = this.world.ground;
    let ores = {}, water = 0;
    for (let j = 0; j < b.s; j++) for (let i = 0; i < b.s; i++) {
      const X = x + i, Y = y + j;
      if (!inMap(X, Y)) return 'Außerhalb der Karte';
      const q = idx(X, Y);
      if (!this.owned(X, Y)) return 'Dieses Gebiet gehört dir noch nicht';
      const e = this.ents.get(this.grid[q]);
      if (e) {
        const swap = (b.belt && (e.def.belt)) || (e.def.belt && b.node) || (type === 'kreuz' && e.def.belt);
        if (!swap) return 'Hier steht schon etwas';
      }
      if (g[q] === ROCK) return 'Zu felsig';
      if (b.water) { if (g[q] !== WATER) return 'Muss ganz im Wasser stehen'; continue; }
      if (g[q] === WATER) { if (!b.belt && !b.node) {
        if (b.shore || b.field || b.extract || b.vent) return 'Das ist Wasser';
        if (!this.techs.pfahlbau) return TECHS.beton && this.techs.beton ? 'Das ist Wasser. Die Forschung „Pfahlbau“ hilft' : 'Das ist Wasser';
      } }
      if (b.field && (g[q] !== GRASS || this.world.ore[q])) return 'Braucht freie Wiese';
      ores[this.world.ore[q]] = (ores[this.world.ore[q]] || 0) + 1;
    }
    if (b.shore) {
      for (let i = -1; i <= b.s; i++) for (const [X, Y] of [[x + i, y - 1], [x + i, y + b.s], [x - 1, y + i], [x + b.s, y + i]]) if (inMap(X, Y) && g[idx(X, Y)] === WATER) water++;
      if (water < 2) return 'Muss direkt am Ufer stehen';
    }
    if (b.vent && (ores[7] || 0) < 4) return 'Muss auf einer heißen Quelle stehen';
    if (b.extract === 'erz') {
      const o = this.oreUnder(type, x, y);
      if (!o.k) return ores[6] ? 'Polarkristall erreicht nur der Tiefbohrer' : 'Hier liegt kein Bodenschatz';
    }
    if (b.extract === 'wald' && this.treesNear(x, y) < 1) return 'Keine Bäume in der Nähe';
    if (type === 'kran' && !this.storeNear(x, y)) return 'Muss direkt an ein Kontor oder Lagerhaus';
    if (b.unique && this.count(type)) return 'Davon gibt es nur eines';
    return null;
  }
  oreUnder(type, x, y) {
    const b = BUILDINGS[type], c = {};
    for (let j = 0; j < b.s; j++) for (let i = 0; i < b.s; i++) {
      if (!inMap(x + i, y + j)) continue;
      const o = this.world.ore[idx(x + i, y + j)];
      if (o && o !== 7 && (o !== 6 || b.deep)) c[o] = (c[o] || 0) + 1;
    }
    let best = 0;
    for (const k in c) if (!best || c[k] > c[best]) best = +k;
    return { k: best ? ORES[best] : null, f: best ? c[best] / (b.s * b.s) : 0 };
  }
  treesNear(x, y) {
    let n = 0;
    for (let j = -TREE_RADIUS; j <= TREE_RADIUS + 1; j++) for (let i = -TREE_RADIUS; i <= TREE_RADIUS + 1; i++) {
      if (inMap(x + i, y + j) && this.tree[idx(x + i, y + j)]) n++;
    }
    return n;
  }
  storeNear(x, y) { for (let d = 0; d < 4; d++) if (this.at(x + DX[d], y + DY[d])?.def.store) return true; return false; }
  frontTiles(type, x, y, d) {
    const s = BUILDINGS[type].s, r = [];
    for (let i = 0; i < s; i++) r.push(d === 0 ? [x + s, y + i] : d === 1 ? [x + i, y + s] : d === 2 ? [x - 1, y + i] : [x + i, y - 1]);
    // Mitte zuerst
    r.sort((a, b) => Math.abs((d % 2 ? a[0] - x : a[1] - y) - (s - 1) / 2) - Math.abs((d % 2 ? b[0] - x : b[1] - y) - (s - 1) / 2));
    return r;
  }

  // ---------- Bauen ----------
  _add(type, x, y, d, cfg = {}) {
    const def = BUILDINGS[type];
    const e = { id: this.nextId++, type, def, x, y, d: d | 0 };
    if (def.belt) { e.items = []; e.w = [-9, -9, -9, -9]; e.lf = -1; }
    if (def.node) { e.q = []; e.rr = 0; }
    if (def.filter) e.item = cfg.item || null;
    if (def.recipes) e.rec = cfg.rec && def.recipes.includes(cfg.rec) ? cfg.rec : (this.recipesFor(type).length === 1 ? this.recipesFor(type)[0] : null);
    if (def.recipes || def.fuel) e.inp = {};
    if (def.recipes || def.extract) e.out = {};
    if (def.recipes || def.extract || def.fuel || def.lab || def.kw || def.w) { e.prog = 0; e.st = 'ok'; e.eff = 0; e.pf = 1; }
    if (def.house) { e.tier = cfg.tier || 0; e.pop = cfg.pop || 0; e.sat = 0.5; }
    if (type === 'kran') { e.cool = 0; }
    if (def.recipes || def.extract) e.lvl = cfg.lvl || 0;
    if (cfg.paused) e.paused = true;
    this.ents.set(e.id, e);
    for (let j = 0; j < def.s; j++) for (let i = 0; i < def.s; i++) {
      const q = idx(x + i, y + j);
      this.grid[q] = e.id;
      if (this.tree[q]) { this.tree[q] = 0; this.treeDirty = true; }
    }
    this.topoDirty = this.netDirty = this.homeDirty = true;
    this.structure = (this.structure || 0) + 1;
    return e;
  }
  _remove(e) {
    // Inhalt geht zurück ins Lager
    const give = (k, n = 1) => { this.stock[k] = Math.min(Math.max(this.capVal || 200, this.stock[k]), this.stock[k] + n); };
    if (e.items) for (const i of e.items) give(i.k);
    if (e.q) for (const i of e.q) give(i.k);
    for (const b of [e.inp, e.out, this.inWork(e)]) if (b) for (const k in b) give(k, b[k]);
    this.ents.delete(e.id);
    for (let j = 0; j < e.def.s; j++) for (let i = 0; i < e.def.s; i++) {
      const q = idx(e.x + i, e.y + j);
      if (this.grid[q] === e.id) this.grid[q] = 0;
    }
    this.topoDirty = this.netDirty = this.homeDirty = true;
    this.structure++;
  }
  // Baukosten samt aller Aufwertungen
  fullCost(type, x, y, { tier = 0, lvl = 0 } = {}) {
    const c = { ...this.costAt(type, x, y) }, add = (o) => { for (const k in o) c[k] = (c[k] || 0) + o[k]; };
    for (let t = 1; t <= tier; t++) add(TIERS[t].cost);
    for (let l = 1; l <= lvl; l++) add(this.levelCost(type, l));
    return c;
  }
  // ---------- Ausbau der Betriebe ----------
  levelCost(type, l) { const n = BUILDINGS[type].s, c = {}; for (const k in LEVELS[l].c) c[k] = LEVELS[l].c[k] * n; return c; }
  levelInfo(e) {
    const l = (e.lvl || 0) + 1;
    if (e.lvl === undefined || l >= LEVELS.length) return { max: true };
    if (!this.hasTech(LEVELS[l].tech)) return { why: `Erforsche zuerst „${TECHS[LEVELS[l].tech].n}“`, l };
    const c = this.levelCost(e.type, l);
    return this.has(c) ? { ok: true, l, c } : { why: 'cost', missing: this.missing(c), l, c };
  }
  levelUp(e) {
    const i = this.levelInfo(e);
    if (!i.ok) return i;
    this.pay(i.c); e.lvl = i.l; this.structure++; this.emit('upgraded', e);
    return i;
  }
  workersOf(e) { return Math.ceil((e.def.w || 0) * LEVELS[e.lvl || 0].w); }
  kwOf(e) { return e.def.kw > 0 ? e.def.kw * LEVELS[e.lvl || 0].kw * (1 + this._b.kw) : e.def.kw || 0; }
  // Zutaten, die gerade verarbeitet werden
  inWork(e) { return !e.busy ? null : e.def.fuel ? null : RECIPES[e.rec]?.in || null; }
  refund(e) {
    const c = this.fullCost(e.type, e.x, e.y, e);
    for (const k in c) if (k === 'taler') this.taler += c[k]; else this.stock[k] += c[k];
  }
  // rec: Aktion für Rückgängig sammeln
  place(type, x, y, d = 0, cfg = {}, rec = null) {
    if (!this.unlocked(type)) return { ok: false, why: 'Noch nicht erforscht' };
    const why = this.blocked(type, x, y, d);
    if (why) return { ok: false, why };
    const cost = this.costAt(type, x, y), old = this.at(x, y);
    if (old && old.type === type && old.d === d) return { ok: true, same: true, e: old };
    if (old && old.type === type) {
      rec?.push({ op: 'turn', x, y, d: old.d }); old.d = d; this.topoDirty = true; this.structure++;
      return { ok: true, e: old };
    }
    if (old) {
      const had = this.costAt(old.type, x, y), diff = {};
      for (const k in cost) diff[k] = cost[k] - (had[k] || 0);
      if (!this.has(diff)) return { ok: false, why: 'cost', missing: this.missing(diff) };
      const keep = old.def.belt && BUILDINGS[type].belt ? old.items : null;
      if (keep) old.items = [];
      rec?.push({ op: 'del', type: old.type, x, y, d: old.d, cfg: this.cfgOf(old) });
      this.refund(old); this._remove(old); this.pay(cost);
      const e = this._add(type, x, y, d, cfg);
      if (keep) e.items = keep;
      rec?.push({ op: 'add', x, y });
      return { ok: true, e };
    }
    if (!this.has(cost)) return { ok: false, why: 'cost', missing: this.missing(cost) };
    this.pay(cost);
    const e = this._add(type, x, y, d, cfg);
    rec?.push({ op: 'add', x, y });
    this.emit('built', e);
    return { ok: true, e };
  }
  cfgOf(e) {
    const c = {};
    if (e.item) c.item = e.item;
    if (e.rec) c.rec = e.rec;
    if (e.tier) c.tier = e.tier;
    if (e.lvl) c.lvl = e.lvl;
    if (e.pop) c.pop = e.pop;
    if (e.paused) c.paused = true;
    return c;
  }
  demolish(x, y, rec = null) {
    const e = this.at(x, y);
    if (!e || e.def.fixed) return false;
    if (e.def.monument && this.proj[e.def.monument].s > 0) return false;
    rec?.push({ op: 'del', type: e.type, x: e.x, y: e.y, d: e.d, cfg: this.cfgOf(e) });
    this.refund(e); this._remove(e);
    if (e.def.monument) { const P = this.proj[e.def.monument]; for (const k in P.h) this.stock[k] += P.h[k]; P.h = {}; }
    // Kräne ohne Lager bleiben stehen und melden sich
    return true;
  }
  pushUndo(rec) { if (rec.length) { this.undo.push(rec); if (this.undo.length > 40) this.undo.shift(); } }
  // true: erledigt, false: nichts da, { missing }: Baustoffe reichen nicht, der Schritt bleibt erhalten
  doUndo() {
    const rec = this.undo[this.undo.length - 1];
    if (!rec) return false;
    const full = (a) => this.fullCost(a.type, a.x, a.y, a.cfg);
    const dels = rec.filter((a) => a.op === 'del').reverse(), need = {};
    for (const a of dels) { const c = full(a); for (const k in c) need[k] = (need[k] || 0) + c[k]; }
    for (const a of rec) if (a.op === 'add') { const e = this.at(a.x, a.y); if (e) { const c = this.costAt(e.type, e.x, e.y); for (const k in c) if (need[k]) need[k] -= c[k]; } }
    if (!this.has(need)) return { missing: this.missing(need) };
    this.undo.pop();
    for (let i = rec.length - 1; i >= 0; i--) {
      const a = rec[i];
      if (a.op === 'add') this.demolish(a.x, a.y);
      else if (a.op === 'turn') { const e = this.at(a.x, a.y); if (e) { e.d = a.d; this.topoDirty = true; this.structure++; } }
    }
    // Lager zuerst, damit Kräne andocken können
    dels.sort((a, b) => (BUILDINGS[b.type].store ? 1 : 0) - (BUILDINGS[a.type].store ? 1 : 0));
    for (const a of dels) { const c = full(a); if (!this.blocked(a.type, a.x, a.y, a.d) && this.has(c)) { this.pay(c); this._add(a.type, a.x, a.y, a.d, a.cfg); } }
    return true;
  }
  turn(e, d) { e.d = d & 3; this.topoDirty = true; this.structure++; }
  setRecipe(e, r) {
    if (e.rec === r) return;
    for (const b of [e.inp, e.out, this.inWork(e)]) for (const k in b) this.stock[k] = Math.min(Math.max(this.capVal, this.stock[k]), this.stock[k] + b[k]);
    e.inp = {}; e.out = {}; e.prog = 0; e.busy = false; e.rec = r; this.structure++;
  }
  upgradeInfo(e) {
    const t = e.tier + 1;
    if (t >= TIERS.length) return { max: true };
    const T = TIERS[t];
    if (!this.hasTech(T.tech)) return { why: `Erforsche zuerst „${TECHS[T.tech].n}“`, t };
    for (const s of T.services) if (!e.sv?.[s]) return { why: `${SERVICE_NAMES[s]} in der Nähe fehlt`, t };
    if (e.pop < TIERS[e.tier].cap - 0.5) return { why: 'Das Haus ist noch nicht voll bewohnt', t };
    if (!this.has(T.cost)) return { why: 'cost', missing: this.missing(T.cost), t };
    return { ok: true, t };
  }
  upgrade(e) {
    const i = this.upgradeInfo(e);
    if (!i.ok) return i;
    this.pay(TIERS[i.t].cost); e.tier = i.t; this.homeDirty = true; this.structure++;
    this.emit('upgraded', e);
    return i;
  }
  landPrice() { return Math.round((120 + 60 * this.landBought + 5 * this.landBought ** 2) / 10) * 10; }
  landFree(p) {
    if (this.land[p]) return false;
    const x = p % PAR, y = (p / PAR) | 0;
    return (x > 0 && this.land[p - 1]) || (x < PAR - 1 && this.land[p + 1]) || (y > 0 && this.land[p - PAR]) || (y < PAR - 1 && this.land[p + PAR]) || false;
  }
  buyLand(p) {
    if (!this.landFree(p) || this.taler < this.landPrice()) return false;
    this.taler -= this.landPrice(); this.land[p] = 1; this.landBought++;
    this.emit('land', p);
    return true;
  }

  // Bandstrecke planen. Liefert Felder mit Richtung und Typ.
  planBelt(type, x0, y0, x1, y1, horizFirst) {
    const pts = [[x0, y0]];
    let x = x0, y = y0;
    const mx = () => { while (x !== x1) { x += Math.sign(x1 - x); pts.push([x, y]); } };
    const my = () => { while (y !== y1) { y += Math.sign(y1 - y); pts.push([x, y]); } };
    if (horizFirst) { mx(); my(); } else { my(); mx(); }
    return this.planPath(type, pts);
  }
  planPath(type, pts) {
    const solid = (e) => e && !e.def.belt && e.type !== 'kreuz';
    let a = 0, b = pts.length - 1;
    // Start oder Ende auf einem Gebäude: dort andocken
    while (a < b && solid(this.at(...pts[a]))) a++;
    let intoEnd = false;
    if (b > a && solid(this.at(...pts[b]))) { while (b > a && solid(this.at(...pts[b]))) b--; intoEnd = true; }
    const out = [];
    const dirOf = (p, q) => (q[0] > p[0] ? 0 : q[1] > p[1] ? 1 : q[0] < p[0] ? 2 : 3);
    let last = -1;
    for (let i = a; i <= b; i++) {
      const p = pts[i], old = this.at(...p);
      let d;
      if (i < b || intoEnd) d = dirOf(p, pts[i + 1]);
      else if (i > 0) d = dirOf(pts[i - 1], p);
      else d = old?.def.belt ? old.d : (this.lastDir ?? 0);
      const din = i > a ? dirOf(pts[i - 1], p) : (i > 0 ? dirOf(pts[i - 1], p) : d);
      let t = type, skip = false, bend = false;
      if (old?.type === 'kreuz') { skip = true; }
      else if (old?.def.belt) {
        if (i === b && i > a && !intoEnd) { skip = true; } // Einmünden
        else if (i > a && din === d && (old.d & 1) !== (d & 1)) { t = 'kreuz'; bend = !this.isStraight(old); }
        else if (i === a && a < b && old.d !== d && this.beltTarget(old)) skip = true; // von einem laufenden Band abzweigen geht nicht
      }
      out.push({ x: p[0], y: p[1], d, type: t, skip, why: skip ? null : bend ? 'Kurven und Einmündungen lassen sich nicht kreuzen' : this.blocked(t, p[0], p[1], d) });
      last = d;
    }
    return out;
  }
  // Gerades Bandstück ohne Zufluss von der Seite?
  isStraight(e) {
    for (const s of [(e.d + 1) & 3, (e.d + 3) & 3]) {
      const n = this.at(e.x - DX[s], e.y - DY[s]);
      if (!n) continue;
      if (n.def.belt && n.d === s) return false;
      if ((n.type === 'verteiler' || n.type === 'sortierer') && n.d !== ((s + 2) & 3)) return false;
      if (n.type === 'kreuz' || ((n.front || n.type === 'kran') && n.d === s)) return n.type === 'kreuz' && !this.at(n.x - DX[s], n.y - DY[s])?.def.belt;
    }
    return true;
  }
  beltTarget(e) { const n = this.at(e.x + DX[e.d], e.y + DY[e.d]); return n && this.canTake(n, e.d) ? n : null; }
  canTake(n, d) {
    if (n.def.belt) return n.d !== ((d + 2) & 3);
    return !!(n.def.node || n.def.store || n.inp);
  }

  // ---------- Verknüpfungen ----------
  rebuild() {
    this.topoDirty = false;
    this.belts = []; this.machines = []; this.houses = []; this.nodes = []; this.cranes = []; this.labs = [];
    const all = [];
    let store = 0;
    for (const e of this.ents.values()) if (e.def.belt || e.def.node) e.prev = [];
    for (const e of this.ents.values()) {
      if (e.def.store) store += e.def.store;
      if (e.def.belt) { e.next = this.at(e.x + DX[e.d], e.y + DY[e.d]); if (e.next && !this.canTake(e.next, e.d)) e.next = null; all.push(e); }
      else if (e.def.node) this.nodes.push(e);
      else if (e.type === 'kran') { this.cranes.push(e); e.ok = this.storeNear(e.x, e.y); }
      else if (e.def.house) this.houses.push(e);
      if (e.def.lab) this.labs.push(e);
      if (e.def.recipes || e.def.extract || e.def.fuel) { this.machines.push(e); if (e.def.dir) e.front = this.frontTiles(e.type, e.x, e.y, e.d); }
      if (e.def.extract === 'erz') { const o = this.oreUnder(e.type, e.x, e.y); e.ore = o.k; e.f = o.f; }
      else if (e.def.extract) e.f = 1;
    }
    for (const e of all) if (e.next?.prev) e.next.prev.push(e);
    for (const e of this.nodes) for (let d = 0; d < 4; d++) { const t = this.at(e.x + DX[d], e.y + DY[d]); if (t?.def.belt && t.d === d) (t.prev = t.prev || []).push(e); }
    const nL = [...this.ents.values()].filter((e) => e.def.store).length;
    this.capVal = store + nL * this.bonus('cap');
    // Flussabwärts zuerst, damit volle Bänder gleichmäßig nachrücken
    const seen = new Set();
    for (const s of all) {
      const stack = [];
      let e = s;
      while (e && e.def.belt && !seen.has(e.id)) { seen.add(e.id); stack.push(e); e = e.next; }
      while (stack.length) this.belts.push(stack.pop());
    }
    this.loops = [];
    const mark = new Map();
    for (const s of all) {
      const L = [];
      let e = s;
      while (e && e.def.belt && !mark.has(e.id)) { mark.set(e.id, s.id); L.push(e); e = e.next; }
      if (e && e.def.belt && mark.get(e.id) === s.id) this.loops.push(L.slice(L.indexOf(e)));
    }
    // Das ist nur je Kette sortiert. Seitliche Zuflüsse kommen danach und das genügt.
    this.woodDirty = true;
  }
  updateWood() {
    this.woodDirty = false;
    for (const e of this.machines) if (e.def.extract === 'wald') e.f = Math.min(1, this.treesNear(e.x, e.y) / 14);
  }
  rebuildNets() {
    this.netDirty = false;
    const poles = [], users = [];
    for (const e of this.ents.values()) { if (e.def.pole) poles.push(e); else if (e.def.kw) users.push(e); }
    const par = poles.map((_, i) => i);
    const find = (i) => { while (par[i] !== i) i = par[i] = par[par[i]]; return i; };
    this.wires = [];
    for (let i = 0; i < poles.length; i++) {
      const near = [];
      for (let j = 0; j < poles.length; j++) if (j !== i) { const D = Math.hypot(poles[i].x - poles[j].x, poles[i].y - poles[j].y); if (D <= 9) near.push([D, j]); }
      near.sort((a, b) => a[0] - b[0]);
      for (const [, j] of near) if (find(i) !== find(j)) { par[find(i)] = find(j); this.wires.push([poles[i], poles[j]]); }
    }
    const nets = new Map();
    const get = (i) => { const r = find(i); if (!nets.has(r)) nets.set(r, { gen: [], use: [], poles: 0, made: 0, need: 0, f: 0 }); return nets.get(r); };
    poles.forEach((p, i) => { const n = get(i); n.poles++; p.net = n; });
    for (const u of users) {
      u.net = null; let best = 1e9;
      poles.forEach((p, i) => {
        const cx = Math.max(u.x, Math.min(p.x, u.x + u.def.s - 1)), cy = Math.max(u.y, Math.min(p.y, u.y + u.def.s - 1));
        if (Math.max(Math.abs(cx - p.x), Math.abs(cy - p.y)) > 4) return;
        const D = Math.hypot(u.x + u.def.s / 2 - p.x - 0.5, u.y + u.def.s / 2 - p.y - 0.5);
        if (D < best) { best = D; u.net = get(i); u.pole = p; }
      });
      if (u.net) (u.def.kw < 0 ? u.net.gen : u.net.use).push(u);
    }
    this.nets = [...nets.values()];
  }
  rebuildHomes() {
    this.homeDirty = false;
    const sv = [], deco = [];
    for (const e of this.ents.values()) { if (e.def.service) sv.push(e); if (e.def.deco) deco.push(e); }
    for (const h of this.ents.values()) {
      if (!h.def.house) continue;
      h.sv = {}; h.deco = 0;
      for (const s of sv) if (Math.hypot(s.x + s.def.s / 2 - h.x - 1, s.y + s.def.s / 2 - h.y - 1) <= s.def.r) (h.sv[s.def.service] = h.sv[s.def.service] || []).push(s);
      for (const d of deco) if (Math.hypot(d.x + d.def.s / 2 - h.x - 1, d.y + d.def.s / 2 - h.y - 1) <= 5.5) h.deco += d.def.deco;
      h.deco = Math.min(1, h.deco / 8);
    }
  }

  // ---------- Ablauf ----------
  put(k, n = 1) { // ins Lager
    if (this.stock[k] >= this.capVal) return false;
    this.stock[k] += n;
    return true;
  }
  note(k, n) { this.flow.in[k] += n; this.made[k] += n; }
  give(n, k, d, over = 0) { // Ware k in Richtung d an n übergeben
    if (n.def.belt) {
      const L = n.items.length;
      const wait = () => { n.w[d] = this.ticks; return false; };
      if (L && n.items[L - 1].p < BELT_SPACING) return wait();
      if (n.lf === d) for (let g = 0; g < 4; g++) if (g !== d && n.w[g] >= this.ticks - 2) return wait();
      n.lf = d;
      n.items.push({ k, p: over, q: over - 0.05, f: d });
      return true;
    }
    if (n.type === 'kreuz') {
      let c = 0;
      for (const i of n.q) if (i.f === d) c++;
      if (c >= 2) return false;
      n.q.push({ k, f: d, t: 0 }); return true;
    }
    if (n.def.node) {
      if (d === ((n.d + 2) & 3)) return false;
      if (n.q.length >= 2) return false;
      n.q.push({ k, f: d, t: 0 }); return true;
    }
    if (n.def.store) { if (this.put(k)) { return true; } n.full = this.time; n.fullK = k; return false; }
    if (n.inp) {
      const max = this.inMax(n, k);
      if (!max || (n.inp[k] || 0) >= max) return false;
      n.inp[k] = (n.inp[k] || 0) + 1; return true;
    }
    return false;
  }
  // Ohne Vorwahl holt ein Kran, was der Maschine davor am meisten fehlt.
  craneWant(t) {
    const need = t.def.fuel ? { [t.def.fuel]: 1 } : RECIPES[t.rec]?.in;
    let best = null, low = 1;
    this.cw = null;
    for (const k in need) {
      const f = (t.inp[k] || 0) / this.inMax(t, k);
      if (f >= low) continue;
      if (this.stock[k] >= 1) { low = f; best = k; } else if (f < 0.34) this.cw = k;
    }
    return best;
  }
  // Kommt hinter Ware k noch etwas anderes? An Kreuzungen zählt nur die eigene Spur.
  mixedBehind(b, k) {
    if (b.mixT > this.time) return b.mix;
    b.mixT = this.time + 1; b.mix = false;
    const seen = new Set([b.id * 4]);
    let row = [[b, 0]];
    for (let n = 0; n < 50 && row.length; n++) {
      const nx = [];
      for (const [e, lane] of row) {
        const cross = e.type === 'kreuz';
        for (const i of e.items || e.q) if (i.k !== k && (!cross || i.f === lane)) return (b.mix = true);
        for (const p of e.prev || []) {
          if (cross && (p.x !== e.x - DX[lane] || p.y !== e.y - DY[lane])) continue;
          const d = p.type === 'kreuz' ? DX.findIndex((_, i) => p.x + DX[i] === e.x && p.y + DY[i] === e.y) : 0, id = p.id * 4 + d;
          if (!seen.has(id)) { seen.add(id); nx.push([p, d]); }
        }
      }
      row = nx;
    }
    return false;
  }
  // Maschine wartet auf eine Zutat, während eine andere überläuft
  starved(n, k) {
    const r = !n.busy && RECIPES[n.rec]?.in;
    if (!r || !r[k] || (n.inp[k] || 0) < this.inMax(n, k)) return false;
    return Object.keys(r).some((i) => (n.inp[i] || 0) < r[i]);
  }
  inMax(e, k) {
    if (e.def.fuel) return k === e.def.fuel ? 10 : 0;
    const r = e.rec && RECIPES[e.rec];
    return r && r.in[k] ? Math.max(4, r.in[k] * (e.lvl > 1 ? 5 : 3)) : 0;
  }

  tick() {
    if (this.topoDirty) this.rebuild();
    if (this.woodDirty) this.updateWood();
    if (this.netDirty) this.rebuildNets();
    if (this.homeDirty) this.rebuildHomes();
    const dt = TICK;
    this.ticks++; this.time += dt;
    // Bänder
    for (const b of this.belts) {
      const it = b.items, v = BELT_SPEED[b.type] * dt;
      for (let i = 0; i < it.length; i++) {
        const o = it[i]; o.q = o.p;
        let np = o.p + v;
        if (i === 0) {
          if (np >= 1) {
            if (b.next && this.give(b.next, o.k, b.d, Math.min(np - 1, 0.2))) {
              if (b.next.def.belt) { const l = b.next.items[b.next.items.length - 1]; l.q = l.p - v; }
              it.shift(); i--; continue;
            }
            // Gemischtes Band vor vollem Lager oder hungriger Maschine: Überschuss weicht, damit der Rest durchkommt.
            if (b.next && (b.next.def.store || (b.next.inp && this.starved(b.next, o.k))) && this.mixedBehind(b, o.k)) { it.shift(); i--; this.dropped = (this.dropped || 0) + 1; continue; }
            np = 1;
          }
        } else np = Math.max(o.p, Math.min(np, it[i - 1].p - BELT_SPACING));
        o.p = np;
      }
    }
    // Ein ganz voller Ring dreht sich weiter
    for (const L of this.loops) {
      if (!L.every((b) => b.items.length && b.items[0].p >= 1)) continue;
      const heads = L.map((b) => b.items.shift());
      L.forEach((b, i) => b.next.items.push({ k: heads[i].k, p: 0, q: 0, f: b.d }));
    }
    // Kreuzung, Verteiler, Sortierer
    for (const n of this.nodes) {
      for (const o of n.q) o.t += dt;
      if (n.type === 'kreuz') {
        for (let d = 0; d < 4; d++) {
          const i = n.q.findIndex((o) => o.f === d);
          if (i < 0 || n.q[i].t < 0.25) continue;
          const t = this.at(n.x + DX[d], n.y + DY[d]);
          if (t && this.canTake(t, d) && this.give(t, n.q[i].k, d)) n.q.splice(i, 1);
        }
      } else if (n.q.length && n.q[0].t >= 0.15) {
        const o = n.q[0];
        let dirs;
        if (n.type === 'sortierer') dirs = !n.item || o.k === n.item ? [n.d] : [(n.d + 1) & 3, (n.d + 3) & 3];
        else dirs = [n.d, (n.d + 1) & 3, (n.d + 3) & 3];
        for (let i = 0; i < dirs.length; i++) {
          const d = dirs[(n.rr + i) % dirs.length], t = this.at(n.x + DX[d], n.y + DY[d]);
          if (d === ((o.f + 2) & 3)) continue;
          if (t && this.canTake(t, d) && this.give(t, o.k, d)) { n.q.shift(); n.rr = (n.rr + i + 1) % dirs.length; break; }
        }
      }
    }
    // Kräne
    const kr = 2 * (1 + this.kranB);
    for (const c of this.cranes) {
      c.cool -= dt;
      if (c.cool > 0) continue;
      const t = this.at(c.x + DX[c.d], c.y + DY[c.d]);
      const auto = !c.item && t?.inp;
      const k = c.item || (auto ? this.craneWant(t) : null);
      c.wantMiss = auto ? this.cw : null;
      c.st = c.paused ? 'paused' : !c.ok ? 'nostore' : !t || t.def.store || !this.canTake(t, c.d) ? 'nofront'
        : !k ? (auto ? (t.def.recipes && !t.rec ? 'norecipe' : c.wantMiss ? 'noinput' : 'ok') : 'norecipe') : this.stock[k] < 1 ? 'noinput' : 'ok';
      if (c.st === 'noinput') c.miss = k || c.wantMiss;
      if (c.st !== 'ok' || !k) { c.cool = 0.2; continue; }
      if (this.give(t, k, c.d)) { this.stock[k]--; c.cool = Math.max(0, c.cool + 1 / kr); c.moved = this.time; } else { c.cool = 0.1; c.st = 'blocked'; }
    }
    for (const m of this.machines) this.runMachine(m, dt);
    if (this.ticks % 20 === 0) this.second();
  }

  runMachine(m, dt) {
    const def = m.def;
    // Ausgabe
    if (m.out) {
      m.oc = (m.oc || 0) - dt;
      if (m.oc <= 0) for (const k in m.out) {
        if (m.out[k] < 1) { delete m.out[k]; continue; }
        for (let i = 0; i < m.front.length; i++) {
          const f = m.front[(i + (m.rr || 0)) % m.front.length], t = this.at(f[0], f[1]);
          if (t && t !== m && this.canTake(t, m.d) && this.give(t, k, m.d)) { m.out[k]--; m.oc = 0.12 / LEVELS[m.lvl || 0].f; m.rr = (m.rr || 0) + i; break; }
        }
        break;
      }
    }
    if (m.paused) { m.st = 'paused'; m.eff = 0; return; }
    let sp = this.workF;
    if (def.kw > 0) { if (!m.net) { m.st = 'nopole'; m.eff = 0; return; } sp *= m.net.f; if (m.net.f < 0.02) { m.st = 'nopower'; m.eff = 0; return; } }
    if (this.stage >= STAGES.length) sp *= 1.25;
    const lf = LEVELS[m.lvl || 0].f;
    if (def.extract) {
      const kind = def.extract === 'erz' ? m.ore : def.extract === 'wald' ? 'holz' : def.extract;
      if (!kind || !m.f) { m.st = 'noinput'; m.miss = 'baum'; m.eff = 0; return; }
      const held = m.out[kind] || 0;
      if (held >= 5 + 3 * (m.lvl || 0)) { m.st = 'blocked'; m.eff = 0; return; }
      const b = def.extract === 'erz' || def.extract === 'wald' ? this.mineB + (def.extract === 'wald' ? this._b.holz : 0) : this.farmB;
      m.eff = sp * m.f; m.st = sp < 0.5 ? (this.workF < 0.5 ? 'noworkers' : 'lowpower') : 'ok';
      m.prog += (dt * sp * lf * m.f * (1 + b)) / def.t;
      if (m.prog >= 1) { m.prog -= 1; m.out[kind] = held + 1; this.note(kind, 1); m.count = (m.count || 0) + 1; }
      return;
    }
    if (def.fuel) { // Kraftwerk
      if (m.busy) {
        m.prog += (dt * (0.1 + 0.9 * (m.load || 0))) / def.t;
        if (m.prog >= 1) { m.prog = 0; m.busy = false; }
      }
      if (!m.busy) { if ((m.inp[def.fuel] || 0) >= 1) { m.inp[def.fuel]--; this.flow.out[def.fuel]++; m.busy = true; m.st = 'ok'; } else { m.st = 'noinput'; m.miss = def.fuel; } }
      m.eff = m.busy ? Math.max(0.15, m.load || 0) : 0;
      if (!m.net) m.st = 'nopole';
      return;
    }
    const r = m.rec && RECIPES[m.rec];
    if (!r) { m.st = 'norecipe'; m.eff = 0; return; }
    if (!m.busy) {
      for (const k in r.out) if ((m.out[k] || 0) >= Math.max(4, r.out[k] * 2)) { m.st = 'blocked'; m.eff = 0; return; }
      for (const k in r.in) if ((m.inp[k] || 0) < r.in[k]) { m.st = 'noinput'; m.miss = k; m.eff = 0; return; }
      for (const k in r.in) { m.inp[k] -= r.in[k]; this.flow.out[k] += r.in[k]; }
      m.busy = true;
    }
    m.eff = sp; m.st = sp < 0.5 ? (this.workF < 0.5 ? 'noworkers' : 'lowpower') : 'ok';
    m.prog += (dt * sp * lf * (1 + this.craftB)) / r.t;
    if (m.prog >= 1) {
      m.prog = Math.min(m.prog - 1, 0.5); m.busy = false;
      for (const k in r.out) { m.out[k] = (m.out[k] || 0) + r.out[k]; this.note(k, r.out[k]); this.madeTotal += r.out[k]; }
      m.count = (m.count || 0) + 1;
    }
  }

  get mineB() { return this._b.mine; } get farmB() { return this._b.farm; } get craftB() { return this._b.craft; } get kranB() { return this._b.kran; }
  get _b() { return this.__b || (this.__b = { mine: this.bonus('mine'), farm: this.bonus('farm'), craft: this.bonus('craft'), kran: this.bonus('kran'), taler: this.bonus('taler'), lab: this.bonus('lab'), post: this.bonus('post'), ship: this.bonus('ship'), holz: this.bonus('holz'), sale: this.bonus('sale'), sat: this.bonus('sat'), need: Math.max(-0.6, this.bonus('need')), kw: Math.max(-0.6, this.bonus('kw')), lure: this.bonus('lure'), gast: this.bonus('gast') }); }

  second() {
    this.wind = 0.62 + 0.25 * Math.sin(this.time / 47) + 0.13 * Math.sin(this.time / 19 + 2);
    // Strom
    this.powerMade = 0; this.powerUse = 0; this.powerCap = 0;
    const aurora = this.stage >= STAGES.length;
    for (const n of this.nets) {
      let made = 0, need = 0, burn = 0;
      for (const g of n.gen) {
        const kw = -g.def.kw;
        if (g.paused) { g.now = 0; continue; }
        if (g.def.fuel) { g.now = g.busy || (g.inp[g.def.fuel] || 0) > 0 ? kw * Math.min(1, 0.4 + this.workF) : 0; burn += g.now; }
        else { g.now = kw * (g.def.wind ? this.wind : 1); made += g.now; g.eff = g.def.wind ? this.wind : 1; g.st = 'ok'; }
      }
      for (const u of n.use) if (!u.paused && (u.def.service || u.st !== 'norecipe')) need += this.kwOf(u) * (u.def.service || u.st === 'ok' || u.st === 'lowpower' || u.st === 'nopower' || u.st === 'noworkers' || u.busy ? 1 : 0.1);
      if (aurora) made += 5000;
      const load = burn ? Math.max(0, Math.min(1, (need - made) / burn)) : 0;
      for (const g of n.gen) if (g.def.fuel) g.load = load;
      n.made = made + burn; n.need = need; n.f = need > 0 ? Math.min(1, n.made / need) : n.made > 0 ? 1 : 0;
      this.powerMade += n.made; this.powerUse += Math.min(need, n.made); this.powerCap += need;
    }
    // Arbeitskräfte
    let jobs = 0;
    for (const e of this.ents.values()) if (e.def.w && !e.paused && !(e.def.recipes && !e.rec)) jobs += this.workersOf(e);
    this.jobs = jobs;
    // Die ersten 25 Kräfte stellt das Kontor.
    this.workers = 25 + Math.floor(this.pop);
    this.workF = jobs ? Math.min(1, this.workers / jobs) : 1;
    this.settle();
    this.lab();
    this.harbor();
    this.voyages();
    this.monument();
    this.citySecond();
    this.goals();
    this.stats();
  }
  spend(k, n) { const u = Math.min(this.stock[k], n); this.stock[k] -= u; this.flow.out[k] += u; return u; }
  settle() {
    const need = {}, tierPop = TIERS.map(() => 0), wish = {};
    this.pop = 0;
    for (const h of this.houses) {
      tierPop[h.tier] += h.pop; this.pop += h.pop;
      if (h.sv?.markt) for (const k in TIERS[h.tier].needs) need[k] = (need[k] || 0) + (TIERS[h.tier].needs[k] * h.pop * (1 + this._b.need)) / 60;
      if (h.sv?.markt) for (const k in TIERS[h.tier].lux) wish[k] = (wish[k] || 0) + (TIERS[h.tier].lux[k] * h.pop) / 60;
    }
    this.tierPop = tierPop;
    this.need = need;
    for (const k in need) {
      // Bruchteile sammeln, damit nur ganze Waren das Lager verlassen
      this.debt = this.debt || {};
      this.debt[k] = Math.min(3, (this.debt[k] || 0) + need[k]);
      const whole = Math.floor(this.debt[k]);
      let ok = this.stock[k] >= 1;
      if (whole) { const u = this.spend(k, whole); this.debt[k] -= u; ok = u >= whole; }
      const f = this.needF[k] ?? 0.5;
      this.needF[k] = f + ((ok ? 1 : 0) - f) * 0.06;
    }
    // Extrawünsche nehmen nur, was über dem Bedarf da ist
    this.wish = wish; this.wishF = this.wishF || {}; this.wishDebt = this.wishDebt || {};
    for (const k in wish) {
      this.wishDebt[k] = Math.min(3, (this.wishDebt[k] || 0) + wish[k]);
      const whole = Math.floor(this.wishDebt[k]), have = this.stock[k] > 20;
      if (whole) { if (have) this.spend(k, whole); this.wishDebt[k] -= whole; }
      this.wishF[k] = (this.wishF[k] || 0) + ((have ? 1 : 0) - (this.wishF[k] || 0)) * 0.06;
    }
    let tax = 0, sum = 0, w = 0;
    for (const h of this.houses) {
      const T = TIERS[h.tier];
      let s = 0, n = 0;
      for (const k in T.needs) { n++; if (h.sv?.markt) s += this.needF[k] ?? 0; }
      for (const v of T.services) { n++; const l = h.sv?.[v]; if (l) s += Math.max(...l.map((q) => (q.paused ? 0 : q.def.kw ? (q.net ? q.net.f : 0) : 1))); }
      const target = Math.max(0, Math.min(1, (s / n) * 0.9 + (h.deco || 0) * 0.15 + this._b.sat));
      h.sat += (target - h.sat) * 0.1;
      const goal = T.cap * Math.min(1, 0.35 + 0.75 * h.sat);
      h.pop += Math.max(-0.1, Math.min(0.25, goal - h.pop));
      let lx = 1; if (h.sv?.markt) for (const k in T.lux) lx += 0.1 * (this.wishF[k] || 0);
      h.lx = lx; tax += (h.pop * T.tax * lx * (0.4 + 0.6 * h.sat)) / 60;
      sum += h.sat * h.pop; w += h.pop;
    }
    this.happy = w ? sum / w : 1;
    this.taxRate = (0.4 + tax) * (1 + this._b.taler + this.fameBonus());
    this.earn(this.taxRate);
  }
  earn(n) { this.taler += n; this.flow.taler += n; }
  fameLevel() { return Math.floor(Math.sqrt(this.fame / 10)); }
  fameBonus() { return this.fameLevel() * 0.03; }

  // ---------- Forschung ----------
  techCost(t) { const f = TECHS[t].inf ? 1 + (this.techs[t] || 0) * 0.5 : 1; const c = {}; for (const k in TECHS[t].c) c[k] = Math.round(TECHS[t].c[k] * f); return c; }
  techUnits(t) { return Math.max(...Object.values(this.techCost(t))); }
  techOpen(t) { return (TECHS[t].inf || !this.techs[t]) && (!TECHS[t].proj || this.projDone(TECHS[t].proj)) && (TECHS[t].r || []).every((r) => this.techs[r]); }
  startResearch(t) {
    if (this.techGate(t)) return false;
    if (!this.techOpen(t)) {
      // Voraussetzungen mit einreihen
      const add = (x) => { if (this.techs[x] || this.queue.includes(x) || this.research === x) return; (TECHS[x].r || []).forEach(add); this.queue.push(x); };
      add(t);
    } else if (this.research === t || this.queue.includes(t)) return;
    else this.queue.push(t);
    if (!this.research) this.nextResearch();
  }
  // Fehlt für t oder eine Vorstufe noch ein großes Bauwerk? Liefert dessen Kennung.
  techGate(t) { if (this.techs[t] && !TECHS[t].inf) return null; const T = TECHS[t]; if (T.proj && !this.projDone(T.proj)) return T.proj; for (const r of T.r || []) { const p = this.techGate(r); if (p) return p; } return null; }
  cancelResearch(t) {
    if (this.research === t) { this.resSaved = { ...(this.resSaved || {}), [t]: this.resProg }; this.research = null; this.nextResearch(); } else this.queue = this.queue.filter((q) => q !== t);
    // Was auf dem Abgebrochenen aufbaut, fällt mit heraus
    const keep = [];
    for (const q of this.queue) if ((TECHS[q].r || []).every((r) => this.techs[r] || this.research === r || keep.includes(r))) keep.push(q);
    this.queue = keep;
  }
  nextResearch() {
    const i = this.queue.findIndex((t) => this.techOpen(t));
    if (i < 0) return;
    this.research = this.queue.splice(i, 1)[0];
    this.resProg = this.resSaved?.[this.research] || 0;
    if (this.resSaved) delete this.resSaved[this.research];
  }
  lab() {
    let labs = 0;
    for (const l of this.labs) { l.st = l.paused ? 'paused' : 'ok'; l.eff = 0; if (!l.paused) labs += l.def.lab * (l.def.kw ? l.net?.f || 0 : 1); if (l.def.kw && !l.net && !l.paused) l.st = 'nopole'; }
    this.labN = labs;
    this.labState = !labs ? 'none' : !this.research ? 'idle' : 'ok';
    if (!labs || !this.research) return;
    const t = this.research, c = this.techCost(t), U = this.techUnits(t);
    this.labAcc = (this.labAcc || 0) + (labs * this.workF * (1 + this._b.lab) * (this.stage >= STAGES.length ? 1.25 : 1)) / LAB_T;
    while (this.labAcc >= 1 && this.research === t) {
      const u = this.resProg, use = {};
      for (const k in c) { const n = Math.floor(((u + 1) * c[k]) / U) - Math.floor((u * c[k]) / U); if (n) use[k] = n; }
      const miss = Object.keys(use).find((k) => this.stock[k] < use[k]);
      if (miss) { this.labAcc = 1; this.labState = 'noinput'; this.labMiss = miss; for (const l of this.labs) if (!l.paused) { l.st = 'noinput'; l.miss = miss; } return; }
      for (const k in use) this.spend(k, use[k]);
      this.labAcc -= 1; this.resProg++;
      if (this.resProg >= U) {
        this.techs[t] = (this.techs[t] || 0) + 1; this.__b = null;
        this.research = null; this.resProg = 0; this.topoDirty = true;
        this.emit('tech', t);
        this.nextResearch();
      }
    }
    for (const l of this.labs) if (!l.paused) l.eff = this.workF;
  }
  labSpeed() { return ((this.labN || 0) * this.workF * (1 + this._b.lab) * (this.stage >= STAGES.length ? 1.25 : 1)) / LAB_T; }

  // ---------- Handel ----------
  hasHarbor() { let h = null; for (const e of this.ents.values()) if (e.def.harbor) { if (!e.paused) return e; h = h || e; } return h; }
  makeOrder() {
    const can = ITEM_IDS.filter((k) => ITEMS[k].g !== 'Rohstoffe' && this.made[k] >= 10 && k !== 'kern');
    if (!can.length) return null;
    const lv = this.fameLevel();
    const k = can[(this.rand() * can.length) | 0];
    const worth = (110 + lv * 60 + this.pop * 0.5) * (0.7 + this.rand() * 0.8);
    const n = Math.max(5, Math.min(Math.round(worth / ITEMS[k].p / 5) * 5, Math.floor(this.capVal * 0.8 / 5) * 5));
    const port = ['Skarhavn', 'Lilleøy', 'Nordvik', 'Tindesund', 'Askvåg', 'Brimnes', 'Holmfjord', 'Svartnes'][(this.rand() * 8) | 0];
    const o = { id: this.nextOrder++, k, n, port, taler: Math.round((n * ITEMS[k].p * (1.4 + this.rand() * 0.5)) / 10) * 10, fame: Math.max(1, Math.round(n * ITEMS[k].p / 90)) };
    const packs = PACKS.filter((p) => this.made[p] > 0);
    if (this.rand() < 0.35 && packs.length) { const p = packs[packs.length - 1]; o.extra = { [p]: Math.max(2, Math.round((o.taler * 0.35) / ITEMS[p].p)) }; }
    return o;
  }
  shipRoom() { return 40 + this.fameLevel() * 10 + this._b.ship; }

  // ---------- Expeditionen und Außenposten ----------
  expSlots() { return 1 + this.bonus('exp'); }
  expInfo(x) {
    const X = EXPEDITIONS[x], s = this.exp.ships.find((q) => q.id === x);
    if (s) return { st: 'fahrt', left: X.min * 60 - s.t, f: s.t / (X.min * 60) };
    if (this.exp.done[x]) return { st: 'da' };
    if (!this.hasTech(X.tech)) return { st: 'zu', why: `Erforsche zuerst „${TECHS[X.tech].n}“` };
    if (X.need && !this.exp.done[X.need]) return { st: 'zu', why: `Zuerst: ${EXPEDITIONS[X.need].n}` };
    return { st: 'frei' };
  }
  sail(x) {
    if (this.expInfo(x).st !== 'frei' || !this.hasHarbor()) return { ok: false, why: 'Gerade nicht möglich' };
    if (this.exp.ships.length >= this.expSlots()) return { ok: false, why: 'Alle Expeditionsschiffe sind unterwegs' };
    const c = EXPEDITIONS[x].c;
    if (!this.has(c)) return { ok: false, why: 'cost', missing: this.missing(c) };
    this.pay(c); this.exp.ships.push({ id: x, t: 0 });
    return { ok: true };
  }
  postCost(x) { const l = this.exp.posts[x] || 1, c = EXPEDITIONS[x].c, o = {}; for (const k in c) o[k] = Math.round(c[k] * (0.6 + 0.4 * l)); return o; }
  postUp(x) {
    const l = this.exp.posts[x];
    if (!l || l >= 10) return { ok: false, why: 'Größer geht es nicht' };
    const c = this.postCost(x);
    if (!this.has(c)) return { ok: false, why: 'cost', missing: this.missing(c) };
    this.pay(c); this.exp.posts[x]++;
    return { ok: true };
  }
  postRate(x) { return EXPEDITIONS[x].post.rate * (this.exp.posts[x] || 0) * (1 + this._b.post); }
  voyages() {
    for (const s of [...this.exp.ships]) {
      const X = EXPEDITIONS[s.id];
      if (++s.t < X.min * 60) continue;
      this.exp.ships.splice(this.exp.ships.indexOf(s), 1);
      this.exp.done[s.id] = 1; this.__b = null; this.topoDirty = true;
      if (X.post) this.exp.posts[s.id] = 1;
      for (const k in X.r) if (k === 'taler') this.taler += X.r[k]; else this.stock[k] += X.r[k];
      this.emit('exp', s.id);
    }
    // Außenposten liefern über den Hafen. Ohne Versorgung kommt nur ein Viertel.
    this.postAcc = this.postAcc || {}; this.postF = this.postF || {};
    const open = this.harborE && !this.harborE.paused;
    for (const x in this.exp.posts) {
      const P = EXPEDITIONS[x].post, l = this.exp.posts[x], A = this.postAcc[x] = this.postAcc[x] || {};
      if (!open || this.stock[P.k] >= this.capVal) { this.postF[x] = 0; continue; }
      let ok = 1;
      for (const k in P.up) {
        A[k] = Math.min(20, (A[k] || 0) + (P.up[k] * l) / 60);
        const n = Math.floor(A[k]);
        if (n) { const u = this.spend(k, Math.min(n, Math.floor(this.stock[k]))); A[k] -= u; }
        if (A[k] >= 1) { ok = 0.25; this.postMiss = { ...this.postMiss, [x]: k }; }
      }
      this.postF[x] = ok;
      A.out = (A.out || 0) + (this.postRate(x) * ok) / 60;
      const n = Math.min(Math.floor(A.out), Math.ceil(this.capVal - this.stock[P.k]));
      if (n > 0) { A.out -= n; this.stock[P.k] += n; this.note(P.k, n); }
    }
  }
  deliver(id) {
    const i = this.orders.findIndex((o) => o.id === id), o = this.orders[i];
    if (!o || this.stock[o.k] < o.n) return false;
    this.spend(o.k, o.n);
    this.earn(Math.round(o.taler * (1 + this._b.taler)));
    if (o.extra) for (const k in o.extra) this.stock[k] += o.extra[k];
    this.fame += o.fame; this.trades++;
    this.orders.splice(i, 1);
    this.orderWait = 40;
    this.emit('trade', o);
    return true;
  }
  dropOrder(id) { this.orders = this.orders.filter((o) => o.id !== id); this.orderWait = 30; }
  buy(k, n) {
    const price = Math.ceil(ITEMS[k].p * 3 * n);
    if (this.taler < price || this.stock[k] + n > this.capVal) return false;
    this.taler -= price; this.flow.taler -= price; this.stock[k] += n; return true;
  }
  harbor() {
    const h = this.hasHarbor();
    this.harborE = h;
    if (!h) return;
    h.st = 'ok';
    if (h.paused) { h.st = 'paused'; return; }
    this.orderWait = (this.orderWait ?? 3) - 1;
    if (this.orders.length < 3 && this.orderWait <= 0) { const o = this.makeOrder(); if (o) { this.orders.push(o); this.orderWait = 45; this.emit('order', o); } else this.orderWait = 5; }
    // Alle 60 Sekunden legt ein Schiff an und kauft, was über dem gewählten Bestand liegt.
    this.ship = (this.ship + 1) % 60;
    if (this.ship === 30) {
      let sum = 0; const log = {};
      let room = this.shipRoom();
      for (const k in this.sell) {
        const n = Math.min(room, Math.floor(this.stock[k] - this.sell[k]));
        if (n > 0) { this.spend(k, n); const v = n * ITEMS[k].p * (1 + this._b.taler + this._b.sale); sum += v; log[k] = n; room -= n; }
      }
      if (sum) { this.earn(sum); this.shipLog = { t: this.time, sum, log }; this.emit('sold', this.shipLog); }
    }
  }
  monument() {
    this.monumentE = null; this.monE = {};
    for (const e of this.ents.values()) {
      const id = e.def.monument;
      if (!id) continue;
      const P = this.proj[id], S = PROJECTS[id].stages;
      this.monE[id] = e; if (id === 'nordlicht') this.monumentE = e;
      e.st = 'ok'; e.eff = 1;
      if (P.s >= S.length || P.p) continue;
      const c = S[P.s].c;
      let done = true;
      for (const k in c) {
        const h = P.h[k] || 0;
        if (h < c[k]) { const u = this.spend(k, Math.min(Math.max(3, Math.ceil(c[k] / 150)), c[k] - h, Math.floor(this.stock[k]))); P.h[k] = h + u; if (h + u < c[k]) done = false; }
      }
      if (done) { P.s++; P.h = {}; this.__b = null; this.topoDirty = true; this.structure++; this.emit('stage', { id, s: P.s }); }
    }
  }

  // ---------- Ziele ----------
  questProg(q = QUESTS[this.quest]) {
    if (!q) return [0, 1];
    if (q.t === 'build') return [this.count(q.k), q.v];
    if (q.t === 'made') return [Math.floor(this.made[q.k]), q.v];
    if (q.t === 'pop') return [Math.floor(this.pop), q.v];
    if (q.t === 'land') return [this.landBought, q.v];
    if (q.t === 'tier') return [this.houses.filter((h) => h.tier >= q.k).length, q.v];
    if (q.t === 'power') return [Math.floor(this.powerMade), q.v];
    if (q.t === 'trade') return [this.trades, q.v];
    if (q.t === 'stage') return [this.proj[q.p].s, q.v];
    if (q.t === 'level') return [this.machines.filter((e) => e.lvl >= q.k).length, q.v];
    if (q.t === 'exp') return [Object.keys(this.exp.done).length, q.v];
    if (q.t === 'post') return [this.exp.posts[q.k] || 0, q.v];
    return [0, 1];
  }
  goals() {
    const q = QUESTS[this.quest];
    if (q) {
      const [a, b] = this.questProg(q);
      if (a >= b) {
        for (const k in q.r) if (k === 'taler') this.taler += q.r[k]; else this.stock[k] += q.r[k];
        this.quest++; this.emit('quest', q);
      }
    }
    if (this.ticks % 100 === 0) for (const f of FEATS) if (!this.feats[f.id] && f.f(this)) { this.feats[f.id] = 1; this.taler += f.v; this.emit('feat', f); }
  }
  stats() {
    const F = this.flow;
    if (++F.t % 5) return;
    F.hist.push({ in: F.in, out: F.out, taler: F.taler });
    F.in = zero(); F.out = zero(); F.taler = 0;
    if (F.hist.length > SECS / 5) F.hist.shift();
    const f = 60 / (F.hist.length * 5), R = { in: zero(), out: zero(), taler: 0 };
    for (const h of F.hist) { for (const k of ITEM_IDS) { R.in[k] += h.in[k] * f; R.out[k] += h.out[k] * f; } R.taler += h.taler * f; }
    // Kurz nach dem Laden zählen noch die gespeicherten Werte
    const old = this.rates0, w = F.hist.length / (SECS / 5);
    if (old && w < 1) for (const k of ITEM_IDS) for (const io of ['in', 'out']) R[io][k] = R[io][k] * w + old[io][k] * (1 - w);
    else this.rates0 = null;
    this.rates = R;
    if (F.t % 15 === 0) { this.series.push({ t: Math.round(this.time), s: ITEM_IDS.map((k) => Math.floor(this.stock[k])), taler: Math.floor(this.taler), pop: Math.floor(this.pop) }); if (this.series.length > 80) this.series.shift(); }
  }

  // ---------- Baupläne ----------
  copyArea(x0, y0, x1, y1) {
    const L = Math.min(x0, x1), T = Math.min(y0, y1), R = Math.max(x0, x1), B = Math.max(y0, y1), list = [], seen = new Set();
    for (let y = T; y <= B; y++) for (let x = L; x <= R; x++) {
      const e = this.at(x, y);
      if (!e || seen.has(e.id) || e.def.fixed || e.def.unique) continue;
      seen.add(e.id);
      if (e.x < L || e.y < T || e.x + e.def.s - 1 > R || e.y + e.def.s - 1 > B) continue;
      const c = this.cfgOf(e); delete c.tier; delete c.pop; delete c.lvl;
      list.push({ type: e.type, x: e.x - L, y: e.y - T, d: e.d, cfg: c });
    }
    return { w: R - L + 1, h: B - T + 1, list };
  }
  static rotatePlan(p) {
    return { w: p.h, h: p.w, list: p.list.map((o) => ({ ...o, x: p.h - o.y - BUILDINGS[o.type].s, y: o.x, d: (o.d + 1) & 3 })) };
  }
  planCost(p, x = -1, y = -1) {
    const c = {};
    for (const o of p.list) { const k = this.costAt(o.type, x + o.x, y + o.y); for (const i in k) c[i] = (c[i] || 0) + k[i]; }
    return c;
  }
  pastePlan(p, x, y) {
    const rec = []; let bad = 0, short = null;
    // Lager zuerst, damit Kräne andocken können
    const order = [...p.list].sort((a, b) => (BUILDINGS[b.type].store ? 1 : 0) - (BUILDINGS[a.type].store ? 1 : 0));
    for (const o of order) { const r = this.place(o.type, x + o.x, y + o.y, o.d, o.cfg, rec); if (!r.ok) { bad++; if (r.why === 'cost') short = r.missing; } }
    this.pushUndo(rec);
    return { built: rec.length, bad, short };
  }

  // ---------- Speichern ----------
  save() {
    const w0 = makeWorldTrees(this.seed, this.world.gen), cut = [];
    for (let i = 0; i < w0.length; i++) if (w0[i] && !this.tree[i]) cut.push(i);
    const ents = [];
    for (const e of this.ents.values()) {
      const o = { t: e.type, x: e.x, y: e.y };
      if (e.d) o.d = e.d;
      if (e.items?.length) o.i = e.items.map((i) => [ITEM_IDS.indexOf(i.k), +i.p.toFixed(2), i.f]);
      if (e.q?.length) o.q = e.q.map((i) => [ITEM_IDS.indexOf(i.k), i.f]);
      for (const k of ['item', 'rec', 'lvl', 'tier', 'paused', 'busy', 'count']) if (e[k]) o[k] = e[k];
      if (e.pop) o.pop = +e.pop.toFixed(1);
      if (e.def.house) o.sat = +e.sat.toFixed(2);
      if (e.prog) o.p = +e.prog.toFixed(2);
      if (e.inp && Object.keys(e.inp).length) o.inp = e.inp;
      if (e.out && Object.keys(e.out).length) o.out = e.out;
      ents.push(o);
    }
    const s = { v: SAVE_VERSION, map: MAP, gen: this.world.gen, qv: 2, at: Date.now(), seed: this.seed, cut, ents, land: [...this.land] };
    for (const k of PLAIN) s[k] = this[k];
    s.stock = nonzero(this.stock); s.made = nonzero(this.made);
    s.rates = { net: Object.fromEntries(ITEM_IDS.map((k) => [k, +(this.rates.in[k] - this.rates.out[k]).toFixed(2)]).filter((a) => a[1])), taler: (this.taxRate + this.guestRate) * 60 };
    return s;
  }
  static load(s) {
    if (!s || typeof s !== 'object' || s.v !== SAVE_VERSION || !Array.isArray(s.ents)) throw new Error('Spielstand unlesbar');
    if (s.map === undefined) s = grow(s);
    if (!Array.isArray(s.land) || s.land.length !== PAR * PAR || !Array.isArray(s.cut)) throw new Error('Spielstand unvollständig');
    const g = new Game(s.seed | 0, true, s.gen === 2 ? 2 : 1);
    g.ents.clear(); g.grid.fill(0);
    for (const i of s.cut) g.tree[i] = 0;
    g.land = Uint8Array.from(s.land);
    // Nur übernehmen, was dieselbe Art hat wie im frischen Spiel
    for (const k of PLAIN) if (kind(s[k]) === kind(g[k])) g[k] = s[k];
    g.research = TECHS[s.research] ? s.research : null;
    g.resSaved = kind(s.resSaved) === 'object' ? s.resSaved : undefined;
    g.techs = Object.fromEntries(Object.entries(g.techs).filter(([k, v]) => TECHS[k] && num(v, 0) > 0));
    g.queue = g.queue.filter((k) => TECHS[k]);
    g.series = g.series.filter((o) => Array.isArray(o?.s));
    for (const o of g.series) while (o.s.length < ITEM_IDS.length) o.s.push(0); // Waren, die es damals noch nicht gab
    g.orders = g.orders.filter((o) => o && ITEMS[o.k] && num(o.n, 0) > 0 && num(o.taler, -1) >= 0);
    for (const o of ['sell', 'needF', 'stageHave', 'wishF']) g[o] = items(g[o]);
    g.stage = Math.max(0, Math.min(STAGES.length, g.stage | 0)); g.quest = Math.max(0, g.quest | 0);
    // Vor dem großen Ausbau gab es weniger Aufgaben: weiter bei derselben, nicht bei derselben Nummer
    if (s.qv !== 2) { let n = g.quest; g.quest = 0; while (g.quest < QUESTS.length && n > 0) { if (!QUESTS[g.quest].neu) n--; g.quest++; } }
    for (const p in PROJECTS) { const q = g.proj[p] || {}; g.proj[p] = { s: Math.max(0, Math.min(PROJECTS[p].stages.length, q.s | 0)), h: items(q.h), p: !!q.p }; }
    const X = s.exp || {}, own = (o) => Object.fromEntries(Object.entries(kind(o) === 'object' ? o : {}).filter(([k, v]) => EXPEDITIONS[k] && num(v, 0) > 0));
    g.exp = { ships: (Array.isArray(X.ships) ? X.ships : []).filter((q) => EXPEDITIONS[q?.id]).map((q) => ({ id: q.id, t: num(q.t, 0) })), done: own(X.done), posts: Object.fromEntries(Object.entries(own(X.posts)).filter(([k]) => EXPEDITIONS[k].post).map(([k, v]) => [k, Math.min(10, v | 0)])) };
    g.stock = { ...zero(), ...items(s.stock) }; g.made = { ...zero(), ...items(s.made) };
    for (const o of s.ents) {
      const B = o && BUILDINGS[o.t];
      if (!B || !inMap(o.x, o.y) || !inMap(o.x + B.s - 1, o.y + B.s - 1) || g.overlaps(o.x | 0, o.y | 0, B.s)) continue;
      o.tier = Math.max(0, Math.min(TIERS.length - 1, o.tier | 0)); o.pop = num(o.pop, 0); o.d = (o.d | 0) & 3;
      if (!ITEMS[o.item]) o.item = null;
      const e = g._add(o.t, o.x, o.y, o.d || 0, { item: o.item, rec: o.rec, tier: o.tier, lvl: Math.max(0, Math.min(LEVELS.length - 1, o.lvl | 0)), pop: o.pop, paused: o.paused });
      if (o.i && e.items) e.items = o.i.filter((i) => ITEM_IDS[i[0]]).map((i) => ({ k: ITEM_IDS[i[0]], p: i[1], q: i[1], f: i[2] }));
      if (o.q && e.q) e.q = o.q.filter((i) => ITEM_IDS[i[0]]).map((i) => ({ k: ITEM_IDS[i[0]], f: i[1], t: 0 }));
      if (o.sat !== undefined) e.sat = num(o.sat, 0.5);
      if (o.p) e.prog = num(o.p, 0);
      if (o.busy) e.busy = true;
      if (o.count) e.count = o.count;
      if (o.inp && e.inp) e.inp = items(o.inp);
      if (o.out && e.out) e.out = items(o.out);
      if (o.t === 'kontor') g.kontor = e.id;
    }
    if (g.count('kontor') !== 1) throw new Error('Spielstand ohne Kontor');
    g.__b = null; g.rebuild();
    // Anzeige stimmt schon vor dem ersten Takt
    g.pop = g.houses.reduce((n, h) => n + h.pop, 0);
    g.workers = 25 + Math.floor(g.pop);
    if (g.pop) g.happy = g.houses.reduce((n, h) => n + h.sat * h.pop, 0) / g.pop;
    g.loadCity();
    if (s.rates) {
      g.taxRate = num(s.rates.taler, 0) / 60;
      g.rates0 = { in: zero(), out: zero() };
      for (const k of ITEM_IDS) { const v = num(s.rates.net?.[k], 0); g.rates0[v > 0 ? 'in' : 'out'][k] = Math.abs(v); }
      g.rates = { ...g.rates0, taler: 0 };
    }
    return g;
  }
  overlaps(x, y, s) { for (let j = 0; j < s; j++) for (let i = 0; i < s; i++) if (this.grid[idx(x + i, y + j)]) return true; return false; }
  // Zeit seit dem letzten Speichern gutschreiben: halbe Leistung, höchstens 8 Stunden.
  offline(s, now = Date.now()) {
    const min = Math.min(480, (now - (s.at || now)) / 60000);
    if (!(min >= 2) || !s.rates) return null;
    const got = {};
    for (const k in s.rates.net) if (this.stock[k] !== undefined && s.rates.net[k] > 0) {
      const n = Math.floor(Math.min(s.rates.net[k] * min * 0.5, this.capVal - this.stock[k]));
      if (n > 0) { this.stock[k] += n; got[k] = n; }
    }
    const t = Math.floor((s.rates.taler || 0) * min * 0.5);
    this.taler += t;
    return { min: Math.round(min), taler: t, got };
  }
}
Object.assign(Game.prototype, City);
const PLAIN = [...CITY_SAVE, 'proj', 'exp', 'wishF', 'time', 'taler', 'madeTotal', 'landBought', 'techs', 'research', 'queue', 'resProg', 'resSaved', 'quest', 'feats', 'trades', 'fame', 'orders', 'nextOrder', 'ship', 'sell', 'stage', 'stageHave', 'monumentPaused', 'series', 'needF'];
const num = (v, d) => (typeof v === 'number' && Number.isFinite(v) ? v : d);
const kind = (v) => (v === null || v === undefined ? 'leer' : Array.isArray(v) ? 'liste' : typeof v === 'number' && !Number.isFinite(v) ? 'leer' : typeof v);
const items = (o) => Object.fromEntries(Object.entries(kind(o) === 'object' ? o : {}).filter(([k, v]) => ITEMS[k] && num(v, -1) >= 0));
const nonzero = (o) => Object.fromEntries(Object.entries(o).filter((a) => a[1]).map(([k, v]) => [k, +(+v).toFixed(2)]));
let treeCache = null;
// Stände von der kleinen Karte: alles rückt an seinen Platz auf der großen
function grow(s) {
  const P0 = CORE / PARCEL, o = OFF / PARCEL, land = new Array(PAR * PAR).fill(0); if (!Array.isArray(s.land) || s.land.length !== P0 * P0 || !Array.isArray(s.cut)) return s;
  s.land.forEach((v, i) => { land[(((i / P0) | 0) + o) * PAR + (i % P0) + o] = v; });
  return { ...s, map: MAP, gen: 1, land, cut: s.cut.map((i) => idx((i % CORE) + OFF, ((i / CORE) | 0) + OFF)), ents: s.ents.map((e) => ({ ...e, x: e.x + OFF, y: e.y + OFF })) };
}
function makeWorldTrees(seed, gen) { if (treeCache?.seed !== seed || treeCache.gen !== gen) treeCache = { seed, gen, t: makeWorld(seed, gen).tree.slice() }; return treeCache.t; }
