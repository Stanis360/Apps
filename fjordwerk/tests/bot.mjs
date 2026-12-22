// Spielt das ganze Spiel automatisch durch. Prüft, dass jede Stufe erreichbar ist, und misst Zeiten.
// Aufruf: node tests/bot.mjs [seed] [stunden]
import { Game } from '../src/sim.js';
import { BUILDINGS, RECIPES, TECHS, ITEMS, TIERS, PROJECTS, EXPEDITIONS, QUESTS, MAP, DX, DY, ORES } from '../src/data.js';
import { idx } from '../src/world.js';

export function play(seed = 1, hours = 12, log = () => {}) {
  const g = new Game(seed);
  const T = () => `${Math.floor(g.time / 60)}m`;
  g.on((t, d) => { if (t === 'tech') log(T(), 'Forschung', TECHS[d].n, `Bew ${g.pop | 0} Taler ${g.taler | 0}`); if (t === 'quest') log(T(), 'Aufgabe', d.n); if (t === 'stage') log(T(), 'BAUABSCHNITT', d.id, d.s); if (t === 'exp') log(T(), 'Fahrt', EXPEDITIONS[d].n); });
  // Zehn Speicherhallen bleiben den großen Betrieben der späten Kapitel vorbehalten
  const reserve = new Set(), SPAET = new Set(['raffinerie', 'lichtbogen', 'reinraum', 'montage', 'gasturbine', 'sternreaktor']);
  const can = (type, n = 1) => g.unlocked(type) && g.has(BUILDINGS[type].cost, n);
  const spots = function* (r0, r1) { const { x, y } = g.world.start; for (let r = r0; r <= r1; r++) for (let j = -r; j <= r; j++) for (let i = -r; i <= r; i++) if (Math.max(Math.abs(i), Math.abs(j)) === r) yield [x + i, y + j]; };
  const oreFree = (x, y, s) => { for (let j = 0; j < s; j++) for (let i = 0; i < s; i++) if (g.world.ore[idx(x + i, y + j)]) return false; return true; };
  // Weg für ein Band von einem Gebäude zum nächsten Lager oder Band (Breitensuche)
  function route(e) {
    const from = new Map(), q = [], far = []; let merge = null;
    for (const [x, y] of g.frontTiles(e.type, e.x, e.y, e.d)) if (!g.blocked('band', x, y) && !g.at(x, y)) { from.set(idx(x, y), -1); q.push([x, y]); }
    for (let h = 0; h < 6000; h++) {
      if (h >= q.length) { if (!far.length) break; q.push(...far.splice(0)); }
      const [x, y] = q[h];
      for (let d = 0; d < 4; d++) {
        const X = x + DX[d], Y = y + DY[d], n = g.at(X, Y);
        if (n?.def.store) {
          const path = [[X, Y]]; let c = idx(x, y);
          while (c !== -1) { path.unshift([c % MAP, (c / MAP) | 0]); c = from.get(c); }
          return path;
        }
        if (!merge && n?.def.belt && n.d !== ((d + 2) & 3) && !from.has(idx(X, Y)) && leads(n)) merge = [x, y, X, Y];
        if (n?.def.belt && (n.d & 1) !== (d & 1) && y !== undefined) { // vorhandenes Band überqueren
          let a = X, b = Y, m = n; const over = [];
          while (m?.def.belt && (m.d & 1) !== (d & 1) && g.isStraight(m)) { over.push(idx(a, b)); a += DX[d]; b += DY[d]; m = g.at(a, b); }
          if (over.length && !m && !g.blocked('band', a, b) && !from.has(idx(a, b)) && !over.some((o) => from.has(o))) {
            let c = idx(x, y); for (const o of over) { from.set(o, c); c = o; }
            from.set(idx(a, b), c); far.push([a, b]);
          }
          continue;
        }
        if (n || g.blocked('band', X, Y) || from.has(idx(X, Y))) continue;
        from.set(idx(X, Y), idx(x, y)); q.push([X, Y]);
      }
    }
    if (merge) { const path = [[merge[2], merge[3]]]; let c = idx(merge[0], merge[1]); while (c !== -1) { path.unshift([c % MAP, (c / MAP) | 0]); c = from.get(c); } return path; }
    return null;
  }
  function leads(b) { if (g.topoDirty) g.rebuild(); for (let i = 0; b && i < 150; i++) { if (b.def.store) return true; if (b.type === 'kreuz' || !b.def.belt) return false; b = b.next; } return false; }
  function connect(e) {
    const p = route(e);
    if (!p || g.taler < p.length + 5 || p.length > 60) return false;
    const L = g.planPath('band', p).filter((o) => !o.skip);
    if (L.some((o) => o.why)) return false;
    const c = { taler: 20 };
    for (const o of L) { const k = g.costAt(o.type, o.x, o.y); for (const i in k) c[i] = (c[i] || 0) + k[i]; }
    if (!g.has(c)) return false;
    for (const o of L) if (!g.place(o.type, o.x, o.y, o.d).ok) throw new Error('Band');
    return true;
  }
  function source(type, want) {
    if (!can(type) || g.taler < BUILDINGS[type].cost.taler + 25) return false;
    let best = null, bs = -1e9;
    const s = BUILDINGS[type].s;
    for (const [x, y] of spots(3, 46)) {
      if (g.blocked(type, x, y)) continue;
      let v = -Math.hypot(x - g.world.start.x, y - g.world.start.y) * 0.04;
      if (BUILDINGS[type].extract === 'erz') { const o = g.oreUnder(type, x, y); if (o.k !== want) continue; v += o.f * 3; } else if (!oreFree(x, y, s)) continue;
      if (type === 'holzfaeller') { v += Math.min(14, g.treesNear(x, y)) / 6; for (const e of g.ents.values()) if (e.type === type && Math.hypot(e.x - x, e.y - y) < 5) v -= 1.5; }
      if (BUILDINGS[type].field) v += 0.5;
      if (v > bs && !bad.has(type + [x, y])) { bs = v; best = [x, y]; }
    }
    if (!best) return 'full';
    const [dx, dy] = [g.world.start.x - best[0], g.world.start.y - best[1]];
    const first = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? 0 : 2) : dy > 0 ? 1 : 3;
    for (let i = 0; i < 4; i++) {
      const r = g.place(type, best[0], best[1], (first + i) & 3);
      if (!r.ok) return false;
      if (connect(r.e)) { if (BUILDINGS[type].kw) power(r.e); return true; }
      g.demolish(best[0], best[1]);
      if (g.taler < 200 && route({ type, x: best[0], y: best[1], d: (first + i) & 3 })) return false; // nur kein Geld
    }
    bad.add(type + best); return false;
  }
  const bad = new Set();
  // Maschine am Lager: Kräne für die Zutaten, Ausgabe direkt oder über ein kurzes Band zurück
  function module(type, rec) {
    const b = BUILDINGS[type], ins = [null], s = b.s;
    if (!can(type) || g.taler < b.cost.taler + 100 || g.stock.bretter < (b.cost.bretter || 0) + 4 * ins.length + 2) return false;
    for (const L of g.ents.values()) {
      if (!L.def.store || (reserve.has(L.id ?? L) && !SPAET.has(type))) continue;
      const LS = L.def.s;
      for (let side = 0; side < 4; side++) for (let off = -s + 1; off < LS; off++) {
        // Kranreihe direkt am Lager, Maschine dahinter
        const horiz = side % 2 === 0;
        const line = side === 0 ? L.x + LS : side === 2 ? L.x - 1 : side === 1 ? L.y + LS : L.y - 1;
        const mx = horiz ? (side === 0 ? L.x + LS + 1 : L.x - 1 - s) : L.x + off, my = horiz ? L.y + off : side === 1 ? L.y + LS + 1 : L.y - 1 - s;
        const slots = [];
        for (let i = 0; i < s; i++) { const p = horiz ? [line, my + i] : [mx + i, line]; const r = horiz ? p[1] - L.y : p[0] - L.x; if (r >= 0 && r < LS && !g.at(...p) && !g.blocked('kran', ...p)) slots.push(p); }
        if (slots.length < ins.length || g.blocked(type, mx, my)) continue;
        if (!b.fuel && slots.length === ins.length) { // Ausgang seitlich, kurzes Band zurück
          for (const d of [(side + 1) & 3, (side + 3) & 3, side]) {
            const m = g.place(type, mx, my, d, { rec });
            if (!m.ok) return false;
            slots.forEach((p, i) => g.place('kran', p[0], p[1], side, { item: ins[i] }));
            const w = route(m.e);
            if (w && w.length < 14 && connect(m.e)) { if (b.kw) power(m.e); return true; }
            slots.forEach((p) => g.demolish(p[0], p[1])); g.demolish(mx, my);
          }
          continue;
        }
        const cr = slots.slice(0, ins.length), back = slots[ins.length];
        const m = g.place(type, mx, my, (side + 2) & 3, { rec });
        if (!m.ok) return false;
        cr.forEach((p, i) => g.place('kran', p[0], p[1], side, { item: ins[i] }));
        if (back) g.place('band', back[0], back[1], (side + 2) & 3);
        if (b.kw) power(m.e);
        return true;
      }
    }
    return 'full';
  }
  function power(e) {
    if (!g.unlocked('mast')) return;
    // Kette von Masten bis zum ersten bestehenden Mast
    const pole = (cx, cy, R, near) => { let best = null, bd = 1e9; for (let y = cy - R; y <= cy + R; y++) for (let x = cx - R; x <= cx + R; x++) if (!g.blocked('mast', x, y) && !g.at(x, y) && oreFree(x, y, 1)) { const d = near(x, y); if (d < bd) { bd = d; best = [x, y]; } } return best; };
    const poles = () => [...g.ents.values()].filter((p) => p.def.pole);
    const all = poles(), c = [e.x + 1, e.y + 1];
    const dist = (p) => Math.hypot(p.x - c[0], p.y - c[1]);
    const near = all.sort((a, b) => dist(a) - dist(b))[0];
    if (near && Math.max(Math.abs(near.x - c[0]), Math.abs(near.y - c[1])) <= 4) return;
    let cur = pole(c[0], c[1], 4, (x, y) => (near ? Math.hypot(x - near.x, y - near.y) : Math.hypot(x - c[0], y - c[1])));
    for (let i = 0; cur && i < 24; i++) {
      if (!g.place('mast', cur[0], cur[1]).ok) return;
      if (!near || Math.hypot(cur[0] - near.x, cur[1] - near.y) <= 9) return;
      const [x0, y0] = cur;
      cur = pole(x0, y0, 8, (x, y) => (Math.hypot(x - x0, y - y0) > 9 ? 1e8 : Math.hypot(x - near.x, y - near.y)));
    }
  }
  function simple(type, rmin = 4, rmax = 30, score) {
    if (!can(type)) return false;
    let best = null, bs = -1e9;
    for (const [x, y] of spots(rmin, rmax)) {
      if (g.blocked(type, x, y) || (!(BUILDINGS[type].store && g.techs.nordlicht) && !oreFree(x, y, BUILDINGS[type].s))) continue;
      // Platz um Lager frei halten
      let ok = true;
      if (!BUILDINGS[type].service) for (const L of g.ents.values()) if (L.def.store && !BUILDINGS[type].store && x + BUILDINGS[type].s > L.x - 5 && x < L.x + 8 && y + BUILDINGS[type].s > L.y - 5 && y < L.y + 8) { ok = false; break; }
      if (!ok) continue;
      const v = score ? score(x, y) : -Math.hypot(x - g.world.start.x, y - g.world.start.y);
      if (v > bs) { bs = v; best = [x, y]; }
    }
    if (!best) return 'full';
    const r = g.place(type, best[0], best[1], 0);
    if (r.ok && BUILDINGS[type].kw) { g.tick(); power(r.e); }
    return r.ok;
  }
  const n = (t, rec) => { let c = 0; for (const e of g.ents.values()) if (e.type === t && (!rec || e.rec === rec || e.ore === rec)) c++; return c; };
  const kontorDist = (x, y, near) => near ? Math.hypot(x - near.x, y - near.y) : 0;
  const store = () => simple(can('grosslager') ? 'grosslager' : 'lager', 7, 48, (x, y) => { let m = 1e9; for (const L of g.ents.values()) if (L.def.store) m = Math.min(m, Math.hypot(L.x - x, L.y - y)); let occ = 0; for (let j = -4; j < 7; j++) for (let i = -4; i < 7; i++) if (g.at(x + i, y + j) || g.blocked('band', x + i, y + j)) occ++; return m < 9 ? -1e8 : -occ - m * 0.3; });
  let lastStore = -99;
  const full = (r) => { if (r === 'full') { if (g.time - lastStore < 30 || g.stock.bretter < 40) return false; lastStore = g.time; if (store() === 'full' || !g.has(BUILDINGS.lager.cost)) want('land'); return false; } return r; };
  let landWish = 0; const want = () => { landWish++; };
  // Wunschliste: [Produkt, Anzahl] wächst mit dem Fortschritt
  const maker = { holz: ['holzfaeller'], fisch: ['fischerei'], getreide: ['farm'], wolle: ['schaeferei'] };
  for (const o of ORES.slice(1, 6)) maker[o] = ['mine', o];
  maker.kristall = ['tiefbohrer', 'kristall']; maker.oel = ['bohrinsel']; maker.milch = ['kuhweide']; maker.beeren = ['beerengarten'];
  const POST = {}; for (const x in EXPEDITIONS) if (EXPEDITIONS[x].post && x !== 'grotte') POST[EXPEDITIONS[x].post.k] = x;
  const machineOf = (rec) => Object.keys(BUILDINGS).find((b) => BUILDINGS[b].recipes?.includes(rec));
  function build(item) {
    const m = maker[item];
    if (['kunststoff', 'gummi', 'treibstoff', 'rezeptur'].includes(item) && n('raffinerie') >= 7) return false;
    if (m && ORES.includes(item) && g.techs.nordlicht && can('tiefbohrer') && source('tiefbohrer', item) === true) return true;
    if (m) return source(m[0], m[1]);
    return full(module(machineOf(item), item));
  }
  const cnt = (item) => (maker[item]?.[0] === 'mine' ? n('mine', item) + n('tiefbohrer', item) : maker[item] ? n(maker[item][0], maker[item][1]) : n(machineOf(item), item));
  function plan() {
    const t = g.techs, P = [];
    const add = (i, c) => P.push([i, c]);
    add('holz', 1); add('fisch', 1); add('HAUS', 4); add('MARKT', 1); add('bretter', 1); add('holz', 2); add('stein', 1); add('quader', 1); add('HAUS', 6);
    add('kohle', 1); add('kupfererz', 1); add('kupfer', 1); add('skizze', 1); add('AKADEMIE', 1); add('eisenerz', 1); add('eisen', 1); add('HAUS', 9); add('zahnrad', 1); add('skizze', 2);
    if (t.landwirtschaft) { add('getreide', 2); add('mehl', 1); add('brot', 1); }
    if (t.schafzucht) { add('wolle', 1); add('stoff', 1); }
    if (t.glas) { add('sand', 1); add('glas', 1); }
    if (t.handwerker) add('SCHULE', 1);
    if (t.wasserkraft) add('WASSERRAD', 1);
    if (t.draht) add('draht', 1);
    if (t.messtechnik) { add('messgeraet', 2); add('kohle', 2); add('AKADEMIE', 2); add('HAUS', 14); add('holz', 3); add('bretter', 2); add('eisenerz', 2); }
    if (t.handel) add('HAFEN', 1);
    if (t.stahl) { add('stahl', 2); add('kohle', 3); add('eisen', 2); }
    if (t.lampen) add('lampe', 1);
    if (t.fabrik) { add('WASSERRAD', 3); add('HAUS', 18); add('getriebe', 1); add('zahnrad', 2); add('fisch', 2); add('skizze', 3); add('messgeraet', 3); }
    if (t.dampfkraft) add('KRAFTWERK', 1);
    if (t.konserven) add('konserve', 1);
    if (t.ingenieure) add('BAD', 1);
    if (t.beton) { add('stein', 2); add('beton', 1); }
    if (t.motoren) { add('draht', 2); add('motor', 1); }
    if (t.schaltkreise) add('schaltkreis', 1);
    if (t.prototypen) { add('kupfererz', 2); add('kupfer', 2); add('HAUS', 24); add('prototyp', 2); add('KRAFTWERK', 2); add('kohle', 5); }
    if (t.radio) add('radio', 1);
    if (t.visionaere) add('THEATER', 1);
    if (t.tiefbau) add('kristall', 1);
    if (t.akkus) add('akku', 1);
    if (t.optik) { add('linse', 1); add('probe', 1); add('KRAFTWERK', 3); add('linse', 2); add('akku', 2); }
    if (t.nordlicht) { add('NORDLICHT', 1); add('kern', 2); }
    if (t.viehzucht) { add('milch', 1); add('kaese', 1); }
    if (t.beeren) { add('beeren', 1); add('marmelade', 1); }
    if (t.tischlerei) add('moebel', 1);
    if (t.leuchtturm) add('LEUCHTTURM', 1);
    if (t.oel) { add('oel', 1); add('treibstoff', 1); }
    if (t.kunststoff) add('kunststoff', 1);
    if (t.gummi) add('gummi', 1);
    if (t.gasturbine) add('GASTURBINE', 1);
    if (t.chemie) { add('rezeptur', 2); add('oel', 2); }
    if (t.fahrrad) add('fahrrad', 1);
    if (t.telefon) add('telefon', 1);
    if (t.forscher) add('KLINIK', 1);
    if (t.universitaet) add('UNIVERSITAET', 1);
    if (t.titan) add('titan', 2);
    if (t.turbine) add('turbine', 1);
    if (t.silizium) add('silizium', 2);
    if (t.prozessor) add('prozessor', 1);
    if (t.solar) add('solarzelle', 1);
    if (t.rumpf) add('rumpf', 1);
    if (t.flugschule) add('flugbuch', 2);
    if (t.computer) add('computer', 1);
    if (t.luftfahrer) add('BIBLIOTHEK', 1);
    if (t.luftwerft) add('LUFTWERFT', 1);
    if (t.supraleiter) add('supraleiter', 2);
    if (t.laser) add('laser', 1);
    if (t.sternkarte) add('sternkarte', 2);
    if (t.sternkundige) add('PLANETARIUM', 1);
    if (t.sternreaktor) add('STERNREAKTOR', 1);
    if (t.sternkern) add('sternkern', 1);
    if (t.sternwarte) add('STERNWARTE', 1);
    return P;
  }
  const order = ['landwirtschaft', 'schafzucht', 'glas', 'wasserkraft', 'handwerker', 'draht', 'messtechnik', 'verteiler', 'lagerkunde', 'werkzeug', 'zierde', 'handel', 'stahl', 'lampen', 'fabrik', 'dampfkraft', 'konserven', 'ingenieure', 'beton', 'motoren', 'schaltkreise', 'prototypen', 'radio', 'tiefbau', 'fliessband', 'akkus', 'visionaere', 'optik', 'nordlicht'];
  order.push(...Object.keys(TECHS).filter((t) => !order.includes(t) && !TECHS[t].inf).sort((a, b) => TECHS[a].a - TECHS[b].a));
  // Seitenzweige der ersten Hälfte laufen nebenher mit
  for (const [t, nach] of [['ausbau1', 'fabrik'], ['leuchtturm', 'handel'], ['seefahrt', 'fabrik'], ['tischlerei', 'ingenieure'], ['viehzucht', 'ingenieure'], ['beeren', 'handwerker'], ['grosslager', 'beton']]) { order.splice(order.indexOf(t), 1); order.splice(order.indexOf(nach) + 1, 0, t); }
  const homes = () => [...g.ents.values()].filter((e) => e.def.house);
  const mk = () => [...g.ents.values()].find((e) => e.type === 'markt');
  const SV = () => [...g.ents.values()].filter((e) => e.def.service);
  // Kein freier Platz für ein großes Bauwerk: ein paar Häuser weichen
  function raum(type) {
    const S = BUILDINGS[type].s; let best = null, bs = 1e9; if (!can(type)) return false;
    for (const [x, y] of spots(6, 46)) { const H = new Set(); let ok = true; for (let j = 0; j < S && ok; j++) for (let i = 0; i < S; i++) { const e = g.at(x + i, y + j); if (e) { if (e.def.house || e.def.pole || e.def.service || e.def.deco) H.add(e); else { ok = false; break; } } else if (g.blocked('band', x + i, y + j) || g.world.ground[idx(x + i, y + j)] === 0) { ok = false; break; } } if (ok && H.size < bs) { bs = H.size; best = [x, y, H]; } }
    if (!best) return false; for (const e of best[2]) g.demolish(e.x, e.y); const r = g.place(type, best[0], best[1], 0); return r.ok;
  }
  const act = {
    HAUS: () => { const m = mk(); return simple('haus', 6, 44, (x, y) => { let d = 0; const near = {}; for (const s of SV()) { const w = Math.max(0, Math.hypot(s.x - x, s.y - y) - s.def.r + 3); near[s.type] = Math.min(near[s.type] ?? 99, w); } for (const k in near) d -= near[k] * 5; const h = homes()[0]; return d - (m ? Math.hypot(m.x - x, m.y - y) : h ? Math.hypot(h.x - x, h.y - y) : Math.hypot(g.world.start.x - x, g.world.start.y - y)); }); },
    MARKT: () => { const h = homes(); const cx = h.reduce((s, e) => s + e.x, 0) / h.length, cy = h.reduce((s, e) => s + e.y, 0) / h.length; return simple('markt', 4, 34, (x, y) => -Math.hypot(x - cx, y - cy)); },
    WASSERRAD: () => simple('wasserrad', 5, 40), HAFEN: () => simple('hafen', 5, 40), NORDLICHT: () => simple('nordlicht', 6, 44), AKADEMIE: () => simple('akademie', 8, 40),
    KRAFTWERK: () => full(module('kraftwerk')), GASTURBINE: () => full(module('gasturbine')), STERNREAKTOR: () => full(module('sternreaktor')),
    LEUCHTTURM: () => simple('leuchtturm', 5, 44), LUFTWERFT: () => simple('luftwerft', 6, 46) === true || raum('luftwerft'), STERNWARTE: () => simple('sternwarte', 6, 46) === true || raum('sternwarte'), UNIVERSITAET: () => simple('universitaet', 8, 44),
  };
  for (const s of ['SCHULE', 'BAD', 'THEATER', 'KLINIK', 'BIBLIOTHEK', 'PLANETARIUM']) act[s] = () => { const m = mk(); return simple(s.toLowerCase(), 5, 40, (x, y) => -Math.hypot(x - m.x, y - m.y)); };
  // Fehlt vielen Häusern eine Einrichtung, entsteht dort eine weitere
  function serve() {
    for (const s of ['markt', 'schule', 'bad', 'theater', 'klinik', 'bibliothek', 'planetarium']) {
      if (!g.unlocked(s) || !n(s) || n(s) >= (s === 'markt' ? 16 : 11)) continue; const L = homes().filter((e) => !e.sv?.[s]), B = BUILDINGS[s]; if (L.length < 6 || !can(s) || g.workF < 0.75 && s !== 'markt' && L.length < 12) continue;
      const r = simple(s, 4, 44, (x, y) => { let c = 0; for (const e of L) if (Math.hypot(e.x - x, e.y - y) < B.r - 1) c++; return c; }); return r === true;
    }
    return false;
  }
  const num = (k) => (act[k] ? n(k.toLowerCase()) : cnt(k));
  let win = 0; const wait = {}, typeOf = (k) => (act[k] ? k.toLowerCase() : maker[k]?.[0] || machineOf(k));
  // Baustellen brauchen große Vorräte, sonst reichen 200 Stück
  const bedarf = (k) => { let m = 0; for (const id in PROJECTS) if (!g.projDone(id) && (id === 'nordlicht' ? g.techs.optik : id === 'leuchtturm' ? 0 : id === 'luftwerft' ? g.techs.titan : g.techs.sternkarte)) { for (const q of PROJECTS[id].stages) m = Math.max(m, q.c[k] || 0); m = Math.max(m, BUILDINGS[id].cost[k] || 0); } return m; };
  const keep = (k) => Math.min(g.capVal * 0.95, bedarf(k) + 250, 3300) > 300 ? Math.min(g.capVal * 0.95, bedarf(k) + 250, 3300) : ( { konserve: 650, stoff: 400, fahrrad: 80, telefon: 80, lampe: 150, stahl: 700, beton: 600, kunststoff: 500, titan: 400, bretter: 500, motor: 250 }[k] || 200);
  const lvlUp = (f) => { let b = null;  for (const e of g.machines) if (!e.paused && f(e)) { const i = g.levelInfo(e); if (i.ok && (g.stock.stahl > 150 || !i.c.stahl || (e.rec && /stahl|eisen/.test(e.rec)) || e.ore === 'eisenerz') && (!b || (e.lvl || 0) < (b.lvl || 0))) b = e; } return b ? g.levelUp(b).ok : false; };
  const lackT = {}, tryT = {};
  let lastT = 0, lastN = 0;
  for (let step = 0; step < (hours * 3600) / 5; step++) {
    for (let i = 0; i < 100; i++) g.tick();
    if (!g.research) for (const t of order) if (!g.techs[t] && (TECHS[t].r || []).every((r) => g.techs[r]) && !g.techGate(t)) { g.startResearch(t); break; }
    const fort = Object.keys(g.techs).length + Object.values(g.proj).reduce((a, p) => a + p.s, 0); if (fort !== lastN) { lastN = fort; lastT = g.time; } else if (g.time - lastT > 4 * 3600) { log('Stillstand'); break; }
    if (step % 8 === 0) serve();
    // Umrüsten: wer genug von seiner Ware hat oder keine Zutaten bekommt, stellt auf die knappste machbare Ware um
    if (step % 6 === 3 && g.techs.nordlicht) {
      const fill = (r) => Math.max(...Object.keys(RECIPES[r].out).map((k) => g.stock[k] / keep(k))), da = (r) => Object.entries(RECIPES[r].in).every(([k, v]) => g.stock[k] >= v * 8); let done = 0;
      for (const m of g.machines) {
        if (!m.rec || done > 1 || g.time - (m.umT ?? -999) < 240) continue; const f = fill(m.rec); if (f < 0.9 && (da(m.rec) || m.st === 'ok')) continue;
        if (f < 0.9 && cnt(Object.keys(RECIPES[m.rec].out)[0]) < 2) continue; // die letzte Anlage bleibt
        const L = g.recipesFor(m.type).filter((r) => r !== m.rec && fill(r) < 0.35 && da(r)).sort((a, b) => fill(a) - fill(b)); if (!L.length) continue;
        g.setRecipe(m, L[0]); m.paused = false; m.umT = g.time; done++;
      }
    }
    // Bänder erneuern, sobald genug da ist
    if (step % 30 === 0) for (const b of ['band4', 'band3', 'band2']) {
      if (!g.unlocked(b)) continue; let k = 0; const rang = (t) => +(t[4] || 1), c = BUILDINGS[b].cost;
      for (const e of [...g.ents.values()]) if (e.def.belt && rang(e.type) < rang(b) && k < 60) { if (Object.keys(c).some((i) => i !== 'taler' && g.stock[i] < 250) || g.taler < 5000) break; if (g.place(b, e.x, e.y, e.d).ok) k++; }
    }
    if (step % 6 === 0 && g.unlocked('grosslager') && reserve.size < 15 && can('grosslager')) { const alt = new Set(g.ents.values()); if (simple('grosslager', 7, 48, (x, y) => { let m = 1e9, occ = 0; for (const L of alt) if (L.def.store) m = Math.min(m, Math.hypot(L.x - x, L.y - y)); for (let j = -5; j < 9; j++) for (let i = -5; i < 9; i++) if (g.at(x + i, y + j) || g.blocked('band', x + i, y + j)) occ++; return m < 11 ? -1e8 : -occ; }) === true) for (const e of g.ents.values()) if (e.type === 'grosslager' && !alt.has(e)) reserve.add(e.id ?? e); }
    if (step % 24 === 0 && g.techs.beton && n('lager') + n('grosslager') < (g.techs.chemie ? 32 : g.techs.grosslager ? 24 : 9) && g.taler > 3000) store();
    // Immer genug Arbeitskräfte
    let next = null;
    if (g.workF < 0.97 && !(wait.HAUS > g.time) && n('haus') < (g.techs.nordlicht ? 100 : 60)) next = ['HAUS', 99];
    if (g.jobs + 12 > g.workers && n('markt') && n('haus') > 5) for (const h of homes()) if (g.upgradeInfo(h).ok) { g.upgrade(h); break; }
    if (!next || g.workF > 0.8) for (const p of plan()) if (num(p[0]) < p[1] && !(wait[p[0]] > g.time)) { next = p; break; }
    // Was reichlich da ist, macht Pause und gibt seine Leute frei
    if (step % 12 === 0) for (const m of g.machines) {
      const L = m.def.extract ? [m.def.extract === 'erz' ? m.ore : m.def.extract === 'wald' ? 'holz' : m.def.extract] : Object.keys(RECIPES[m.rec]?.out || {}); if (!L.length) continue;
      const lim = (k) => (maker[k] ? Math.max(500, keep(k)) : keep(k) + 60); if (L.some((k) => g.stock[k] > Math.min(g.capVal * 0.97, lim(k)))) m.paused = true; else if (m.paused && L.every((k) => g.stock[k] < lim(k) * 0.7)) m.paused = false;
    }
    for (const c of g.cranes || []) {
      const t = g.at(c.x + DX[c.d], c.y + DY[c.d]), r = RECIPES[t?.rec];
      if (r) c.paused = Object.keys(r.out).some((k) => g.stock[k] > keep(k)) || (t.rec === 'skizze' && g.stock.bretter < 45);
    }
    if (step % 60 === 0) for (const e of g.machines) if (e.st === 'nopole') { power(e); break; }
    // Engpässe: fehlt eine Ware dauerhaft, kommt ein weiterer Betrieb dazu
    if ((!next || step % 3 === 0) && step % 6 === 0) {
      const lack = {};
      for (const c of g.cranes || []) if (c.st === 'noinput' && !c.paused) lack[c.miss] = (lack[c.miss] || 0) + 1;
      if (g.labState === 'noinput') lack[g.labMiss] = 9;
      if (g.stock.bretter < 30) { lack.bretter = 5; if (g.stock.holz < 8) lack.holz = 12; }
      if (g.stock.kohle < 8) lack.kohle = 11;
      for (const k in g.need) if (g.stock[k] < 5) lack[k] = 6;
      // Fehlt etwas für den nächsten Bau, wird davon mehr hergestellt
      if (next) { const c = BUILDINGS[typeOf(next[0])]?.cost || {}; for (const k in c) if (k !== 'taler' && g.stock[k] < c[k]) lack[k] = 10; }
      if (g.techs.ausbau1 && g.stock.stahl < 60) lack.stahl = (lack.stahl || 0) + 5;
      for (const k of Object.keys(lack)) { const r = Object.values(RECIPES).find((r) => r.out[k] && !r.tech?.x); if (r && !maker[k]) for (const i in r.in) if (g.stock[i] < 8 && lack[k]) { lack[i] = lack[k] + 1; delete lack[k]; } }
      for (const id in PROJECTS) if (g.monE[id] && !g.projDone(id)) for (const q of [PROJECTS[id].stages[g.proj[id].s]]) for (const k in q.c) if ((g.proj[id].h[k] || 0) < q.c[k] && g.stock[k] < 60) lack[k] = (lack[k] || 0) + 4;
      const knapp = g.workF < 0.9; if (knapp) for (const k in lack) if (!(k === 'kohle' && g.stock.kohle < 50) && !(g.need[k] && g.stock[k] < 5) && !(['getreide', 'mehl', 'eisen', 'eisenerz', 'wolle', 'fisch', 'draht', 'kupfer', 'schaltkreis', 'glas'].includes(k) && lack[k] > 6)) delete lack[k];
      for (const k in lack) if (POST[k]) { if (g.exp.posts[POST[k]]) g.postUp(POST[k]); delete lack[k]; }
      for (const k in lack) if (lvlUp((e) => (maker[k] ? e.type === maker[k][0] && (!maker[k][1] || e.ore === maker[k][1]) || e.type === 'tiefbohrer' && e.ore === k : e.rec && RECIPES[e.rec].out[k]))) { lackT[k] = g.time; delete lack[k]; }
      const k = Object.keys(lack).sort((a, b) => lack[b] - lack[a])[0];
      if (k && cnt(k) >= 1 && cnt(k) < (['eisen', 'eisenerz', 'kohle', 'stahl'].includes(k) ? 20 : ['linse', 'probe', 'prototyp', 'rezeptur', 'kern'].includes(k) ? 5 : 12) && (lackT[k] || -999) < g.time - 90) { if (g.time - (tryT[k] || -999) > 20) { tryT[k] = g.time; next = [k, 9]; }  }
    }
    if (next) {
      const r = act[next[0]] ? act[next[0]]() : build(next[0]);
      g.lastWish = next[0]; if (process.env.V && step % 60 === 0) log(T(), '  bau', next[0], r, 'Lager', n('lager'));
      if (r !== true && can(typeOf(next[0]), 1.3)) wait[next[0]] = g.time + 120; // bezahlbar, aber kein Platz: später noch einmal
      if (r === true && next[1] === 9) lackT[next[0]] = g.time;
      if (r === 'full') want();
    }
    if (step % 12 === 0 && g.hasHarbor()) for (const x in EXPEDITIONS) if (x !== 'grotte' && g.expInfo(x).st === 'frei' && g.sail(x).ok) break;
    if (step % 24 === 0 && g.techs.dampfkraft && g.powerMade > g.powerCap * 0.85) { const k = g.techs.sternreaktor && n('sternreaktor') < 2 && g.stock.supraleiter > 200 ? 'STERNREAKTOR' : g.techs.gasturbine ? 'GASTURBINE' : 'KRAFTWERK'; if (n(k.toLowerCase()) < (k === 'KRAFTWERK' ? 8 : 4) && g.stock[BUILDINGS[k.toLowerCase()].fuel] > 100) act[k](); }
    if (step % 6 === 0) for (const h of homes()) if (g.upgradeInfo(h).ok && g.taler > 400) { g.upgrade(h); break; }
    for (const o of [...g.orders]) if (g.stock[o.k] > o.n + 30) g.deliver(o.id);
    for (const k of ['zahnrad', 'stoff', 'brot', 'glas', 'quader', 'bretter', 'eisen']) g.sell[k] = 250;
    if ((g.taler > g.landPrice() * 1.8 + 150 && step % 24 === 0) || (landWish > 3 && g.taler > g.landPrice())) {
      landWish = 0; let b = -1, bd = 1e9;
      for (let p = 0; p < 100; p++) if (g.landFree(p)) { const D = Math.hypot((p % 10) * 16 + 8 - g.world.start.x, ((p / 10) | 0) * 16 + 8 - g.world.start.y) - (g.techs.tiefbau && !n('tiefbohrer') && hasOre(p, 6) ? 40 : 0) - (!n('mine', 'sand') && hasOre(p, 5) ? 30 : 0); if (D < bd) { bd = D; b = p; } }
      if (b >= 0) g.buyLand(b);
    }
    if (step % 360 === 0) log(T(), '---', `Bew ${g.pop | 0} Kräfte ${g.workers}/${g.jobs} Taler ${g.taler | 0} (+${(g.taxRate * 60).toFixed(0)}/min) zufr ${(g.happy * 100) | 0}% Strom ${g.powerMade | 0}/${g.powerCap | 0} Wunsch ${next?.[0]} Forscht ${g.research} ${g.resProg} ${g.labState} ${g.labMiss || ''} Land ${g.landBought}`);
    if (g.projDone('sternwarte')) { win = g.time; break; }
  }
  function hasOre(p, o) { const x0 = (p % 10) * 16, y0 = ((p / 10) | 0) * 16; let c = 0; for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) if (g.world.ore[idx(x0 + x, y0 + y)] === o) c++; return c > 6; }
  return { g, win, module, store, simple, wait };
}
if (process.argv[1]?.endsWith('bot.mjs')) {
  const t = Date.now(), { g, win } = play(+process.argv[2] || 1, +process.argv[3] || 12, console.log);
  if (process.env.SAVE) (await import('node:fs')).writeFileSync(process.env.SAVE, JSON.stringify(g.save()));
  console.log(win ? `Gewonnen nach ${(win / 3600).toFixed(1)} h` : 'Nicht gewonnen', `Aufgabe ${g.quest}/${QUESTS.length}`, `${Date.now() - t} ms`);
  if (!win) { console.log("Betriebe", JSON.stringify([...g.ents.values()].reduce((a,e)=>((a[e.type]=(a[e.type]||0)+1),a),{})));console.log(Object.entries(g.stock).filter((a) => a[1]).map(([k, v]) => `${k}:${v | 0}`).join(' ')); const st = {}; for (const e of g.machines) { const k = `${e.type} ${e.rec || e.ore || ''} ${e.st} ${e.st === 'noinput' ? e.miss : ''}`; st[k] = (st[k] || 0) + 1; } console.log(st); }
}
