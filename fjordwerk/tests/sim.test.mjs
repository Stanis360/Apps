import test from 'node:test';
import assert from 'node:assert/strict';
import { Game } from '../src/sim.js';
import { BUILDINGS, RECIPES, TECHS, ITEMS, QUESTS, TIERS, STAGES, PROJECTS, LEVELS, EXPEDITIONS, MAP } from '../src/data.js';
import { idx } from '../src/world.js';

const run = (g, s) => { for (let i = 0; i < s * 20; i++) g.tick(); };
// Leere, ebene Wiese mit allem Geld der Welt
function flat() {
  const g = new Game(1);
  g.world.ground.fill(1); g.world.ore.fill(0); g.tree.fill(0); g.land.fill(1);
  g.taler = 1e6; for (const k in g.stock) g.stock[k] = 0;
  for (const t in TECHS) if (!TECHS[t].inf) g.techs[t] = 1;
  g.techs = Object.fromEntries(Object.entries(g.techs).filter(([t]) => !TECHS[t].e)); g.__b = null;
  g.goals = () => {};
  return g;
}
const rich = (g, n = 1e4) => { for (const k in g.stock) g.stock[k] = n; };

test('Daten sind in sich stimmig', () => {
  for (const [id, r] of Object.entries(RECIPES)) {
    for (const k of [...Object.keys(r.in), ...Object.keys(r.out)]) assert.ok(ITEMS[k], `${id}: ${k}`);
    if (r.tech) assert.ok(TECHS[r.tech], id);
    assert.ok(Object.values(BUILDINGS).some((b) => b.recipes?.includes(id)), `${id} hat kein Gebäude`);
  }
  for (const [id, b] of Object.entries(BUILDINGS)) {
    if (b.tech) assert.ok(TECHS[b.tech], id);
    for (const k in b.cost) assert.ok(k === 'taler' || ITEMS[k], `${id}: ${k}`);
  }
  for (const t of Object.values(TECHS)) for (const r of t.r || []) assert.ok(TECHS[r] && TECHS[r].a < t.a, t.n);
  for (const q of QUESTS) if (q.t === 'build') assert.ok(BUILDINGS[q.k]); else if (q.t === 'made') assert.ok(ITEMS[q.k]);
  for (const P of Object.values(PROJECTS)) for (const s of P.stages) for (const k in s.c) assert.ok(ITEMS[k], k);
  for (const L of LEVELS) for (const k in L.c || {}) assert.ok(k === 'taler' || ITEMS[k], k);
  for (const X of Object.values(EXPEDITIONS)) { assert.ok(TECHS[X.tech]); assert.ok(!X.need || EXPEDITIONS[X.need]); for (const c of [X.c, X.r, X.post?.up]) for (const k in c || {}) assert.ok(k === 'taler' || ITEMS[k], k); }
  for (const t of TIERS) for (const k in { ...t.needs, ...t.lux }) assert.ok(ITEMS[k]);
});

test('Jede Forschung ist nur mit bereits herstellbarem Wissen und Material bezahlbar', () => {
  // Fixpunkt: was lässt sich ohne Forschung herstellen, was kommt durch sie dazu
  const have = new Set(), done = new Set();
  const step = () => {
    let ch = false;
    const ok = (b) => (b.techs ? b.techs.some((t) => done.has(t)) : !b.tech || done.has(b.tech)) && Object.keys(b.cost).every((k) => k === 'taler' || have.has(k) || ['bretter', 'quader', 'eisen'].includes(k));
    for (const b of Object.values(BUILDINGS)) {
      if (!ok(b)) continue;
      const out = [];
      if (b.extract === 'erz') out.push('stein', 'eisenerz', 'kupfererz', 'kohle', 'sand', ...(b.deep ? ['kristall'] : []));
      else if (b.extract) out.push(b.extract === 'wald' ? 'holz' : b.extract);
      for (const r of b.recipes || []) if ((!RECIPES[r].tech || done.has(RECIPES[r].tech)) && Object.keys(RECIPES[r].in).every((k) => have.has(k))) out.push(...Object.keys(RECIPES[r].out));
      for (const k of out) if (!have.has(k)) { have.add(k); ch = true; }
    }
    const all = (c) => Object.keys(c).every((k) => k === 'taler' || have.has(k)), built = (p) => ok(BUILDINGS[p]) && PROJECTS[p].stages.every((q) => all(q.c));
    for (const X of Object.values(EXPEDITIONS)) if (X.post && done.has(X.tech) && all(X.c) && all(X.post.up) && !have.has(X.post.k)) { have.add(X.post.k); ch = true; }
    for (const [id, t] of Object.entries(TECHS)) if (!done.has(id) && (!t.proj || built(t.proj)) && (t.r || []).every((r) => done.has(r)) && Object.keys(t.c).every((k) => have.has(k))) { done.add(id); ch = true; }
    return ch;
  };
  while (step());
  assert.deepEqual(Object.keys(TECHS).filter((t) => !done.has(t)), []);
  assert.deepEqual(Object.keys(ITEMS).filter((k) => !have.has(k)), []);
});

test('Band trägt Waren ins Kontor, nichts geht verloren', () => {
  const g = flat(); g.stock.bretter = 1000;
  const k = g.ents.get(g.kontor), y = k.y + 1;
  for (let x = k.x - 10; x < k.x; x++) assert.ok(g.place('band', x, y, 0).ok);
  g.tick();
  const b = g.at(k.x - 10, y);
  let n = 0; g.stock.holz = 0;
  for (let i = 0; i < 400; i++) { if (n < 20 && g.give(b, 'holz', 0)) n++; g.tick(); }
  run(g, 20);
  assert.equal(n, 20); assert.equal(g.stock.holz, 20);
});

test('Durchsatz der Bänder stimmt', () => {
  for (const [type, soll] of [['band', 2.5], ['band2', 5], ['band3', 6.7]]) {
    const g = flat(); g.techs.schnellband = g.techs.expressband = 1; rich(g); const k = g.ents.get(g.kontor), y = k.y + 1;
    for (let x = k.x - 12; x < k.x; x++) assert.ok(g.place(type, x, y, 0).ok);
    rich(g, 0); g.tick(); g.put = function (i) { this.stock[i]++; return true; };
    const b = g.at(k.x - 12, y);
    for (let i = 0; i < 300; i++) { g.give(b, 'holz', 0); g.tick(); }
    const a = g.stock.holz;
    for (let i = 0; i < 400; i++) { g.give(b, 'holz', 0); g.tick(); }
    const r = (g.stock.holz - a) / 20;
    assert.ok(Math.abs(r - soll) / soll < 0.2, `${type}: ${r}`);
  }
});

test('Volles Lager hält das Band an', () => {
  const g = flat(); rich(g, 100); const k = g.ents.get(g.kontor);
  g.place('band', k.x - 1, k.y + 1, 0); g.tick(); g.stock.holz = g.capVal;
  const b = g.at(k.x - 1, k.y + 1);
  g.give(b, 'holz', 0); run(g, 5);
  assert.equal(b.items.length, 1); assert.equal(g.stock.holz, g.capVal);
});

test('Gemischtes Band verstopft nicht vor vollem Lager', () => {
  const g = flat(); rich(g, 100); const k = g.ents.get(g.kontor), y = k.y + 1;
  for (let x = k.x - 8; x < k.x; x++) g.place('band', x, y, 0);
  g.tick(); g.stock.holz = g.capVal; const b = g.at(k.x - 8, y);
  for (let i = 0; i < 1200; i++) { g.give(b, i % 200 < 170 ? 'holz' : 'stein', 0); g.tick(); }
  assert.ok(g.stock.stein > 105, `${g.stock.stein}`); assert.equal(g.stock.holz, g.capVal);
});

test('Zwei Zuflüsse teilen sich ein Band gerecht', () => {
  const g = flat(); rich(g); const k = g.ents.get(g.kontor), y = k.y + 1, x = k.x - 3;
  for (let i = 0; i < 3; i++) g.place('band', x + i, y, 0);
  g.place('band', x - 1, y, 0); g.place('band', x, y - 1, 1);
  rich(g, 0); g.tick(); g.put = function (i) { this.stock[i]++; return true; };
  for (let i = 0; i < 1200; i++) { g.give(g.at(x - 1, y), 'holz', 0); g.give(g.at(x, y - 1), 'stein', 1); g.tick(); }
  const q = g.stock.holz / (g.stock.holz + g.stock.stein);
  assert.ok(q > 0.4 && q < 0.6, `${q}`);
});

test('Kreuzung mischt nicht, Verteiler teilt, Sortierer sortiert', () => {
  const g = flat(); rich(g);
  g.place('band', 10, 10, 0); g.place('kreuz', 11, 10, 0); g.place('band', 12, 10, 0); g.place('band', 11, 9, 1); g.place('band', 11, 11, 1);
  g.tick(); g.give(g.at(10, 10), 'holz', 0); g.give(g.at(11, 9), 'stein', 1); run(g, 5);
  assert.deepEqual(g.at(12, 10).items.map((i) => i.k), ['holz']); assert.deepEqual(g.at(11, 11).items.map((i) => i.k), ['stein']);
  g.place('band', 20, 20, 0); g.place('verteiler', 21, 20, 0);
  for (const [x, y, d] of [[22, 20, 0], [21, 21, 1], [21, 19, 3]]) for (let i = 0; i < 3; i++) g.place('band', x + (d === 0 ? i : 0), y + (d === 1 ? i : d === 3 ? -i : 0), d);
  g.tick(); let n = 0;
  for (let i = 0; i < 200; i++) { if (n < 9 && g.give(g.at(20, 20), 'holz', 0)) n++; g.tick(); }
  run(g, 10);
  const c = (l) => l.reduce((s, [x, y]) => s + g.at(x, y).items.length, 0);
  assert.deepEqual([c([[22, 20], [23, 20], [24, 20]]), c([[21, 21], [21, 22], [21, 23]]), c([[21, 19], [21, 18], [21, 17]])], [3, 3, 3]);
  g.place('band', 30, 20, 0); g.place('sortierer', 31, 20, 0, { item: 'eisen' }); g.place('band', 32, 20, 0); g.place('band', 31, 21, 1);
  g.tick(); g.give(g.at(30, 20), 'eisen', 0); run(g, 1); g.give(g.at(30, 20), 'holz', 0); run(g, 5);
  assert.deepEqual(g.at(32, 20).items.map((i) => i.k), ['eisen']); assert.deepEqual(g.at(31, 21).items.map((i) => i.k), ['holz']);
});

test('Kran, Schmelzofen und Rückgabe ins Lager als Kette', () => {
  const g = flat(); rich(g, 100); const k = g.ents.get(g.kontor);
  assert.ok(g.place('kran', k.x + 3, k.y, 0, { item: 'eisenerz' }).ok);
  assert.ok(g.place('schmelze', k.x + 4, k.y, 3, { rec: 'eisen' }).ok);
  assert.equal(g.place('kran', 5, 5, 0).ok, false);
  assert.ok(g.place('kran', k.x + 3, k.y + 1, 0, { item: 'kohle' }).ok);
  run(g, 60);
  assert.ok(g.made.eisen >= 4); assert.equal(g.at(k.x + 4, k.y).st, 'blocked');
});

test('Kran ohne Vorwahl bedient eine Maschine mit drei Zutaten', () => {
  const g = flat(); rich(g, 100); const k = g.ents.get(g.kontor);
  g.techs.messtechnik = 1; g.place('kran', k.x + 3, k.y, 0); g.place('werkstatt', k.x + 4, k.y, 3, { rec: 'messgeraet' });
  run(g, 40); assert.ok(g.made.messgeraet >= 4); assert.ok(g.at(k.x + 4, k.y).inp.glas > 0);
});

test('Abreißen gibt alles zurück, auch aufgewertete Häuser', () => {
  const g = flat(); rich(g, 500); const t = g.taler, s = { ...g.stock };
  const e = g.place('haus', 10, 10, 0).e; g.pay(TIERS[1].cost); e.tier = 1;
  g.demolish(10, 10); assert.equal(g.taler, t); assert.deepEqual(g.stock, s);
  assert.equal(g.demolish(g.ents.get(g.kontor).x, g.ents.get(g.kontor).y), false);
});

test('Rückgängig stellt Bauen und Abreißen wieder her', () => {
  const g = flat(); rich(g, 500); const t = g.taler;
  let r = []; g.place('band', 5, 5, 0, {}, r); g.place('band', 6, 5, 0, {}, r); g.pushUndo(r);
  r = []; g.demolish(5, 5, r); g.pushUndo(r);
  g.doUndo(); assert.equal(g.at(5, 5)?.type, 'band');
  g.doUndo(); assert.equal(g.at(5, 5), undefined); assert.equal(g.taler, t); assert.equal(g.doUndo(), false);
});

test('Bandplanung: Andocken, Kreuzen, Einmünden', () => {
  const g = flat(); rich(g, 500); const k = g.ents.get(g.kontor);
  let p = g.planBelt('band', k.x - 4, k.y + 1, k.x + 1, k.y + 1, true);
  assert.equal(p.length, 4); assert.ok(p.every((o) => o.d === 0 && !o.why));
  for (let y = 5; y < 12; y++) g.place('band', 10, y, 1);
  p = g.planBelt('band', 7, 8, 13, 8, true);
  assert.equal(p[3].type, 'kreuz'); assert.equal(p.filter((o) => o.type === 'kreuz').length, 1);
  p = g.planBelt('band', 7, 8, 10, 8, true);
  assert.ok(p[3].skip); assert.equal(p[2].d, 0);
});

test('Strom: ohne Mast steht die Fabrik, mit Wasserrad läuft sie anteilig', () => {
  const g = flat(); rich(g, 500);
  const f = g.place('fabrik', 20, 20, 0, { rec: 'getriebe' }).e; f.inp = { stahl: 3, zahnrad: 6 };
  run(g, 3); assert.equal(f.st, 'nopole');
  g.world.ground[idx(24, 24)] = 0; g.world.ground[idx(24, 25)] = 0;
  assert.ok(g.place('mast', 23, 22, 0).ok); assert.ok(g.place('wasserrad', 22, 24, 0).ok);
  run(g, 3); assert.ok(f.eff > 0.7 && f.eff < 1, `${f.eff}`);
});

test('Siedlung wächst mit Fisch und Markt und schrumpft nie auf null', () => {
  const g = flat(); rich(g, 400);
  g.place('markt', 20, 20, 0); for (let i = 0; i < 4; i++) g.place('haus', 14 + i * 2, 17, 0);
  run(g, 200); assert.ok(g.pop > 29, `${g.pop}`); assert.ok(g.stock.fisch < 395);
  g.stock.fisch = 0; for (let i = 0; i < 600; i++) { g.stock.fisch = 0; run(g, 1); }
  assert.ok(g.pop > 10 && g.pop < 28, `${g.pop}`); assert.ok(g.taxRate > 0);
});

test('Forschung verbraucht Wissen und schaltet frei', () => {
  const g = new Game(1); rich(g, 200); g.taler = 1e5; g.goals = () => {};
  for (let i = 0; i < 400 && !g.count('akademie'); i++) g.place('akademie', g.world.start.x - 10 + (i % 20), g.world.start.y - 10 + ((i / 20) | 0), 0);
  assert.ok(g.count('akademie')); assert.equal(g.unlocked('farm'), false);
  const s = g.stock.skizze; g.startResearch('handwerker');
  assert.deepEqual([g.research, ...g.queue], ['landwirtschaft', 'schafzucht', 'handwerker']);
  run(g, 600); assert.ok(g.unlocked('schule')); assert.equal(s - g.stock.skizze, 60);
});

test('Speichern und Laden ergibt denselben Verlauf', () => {
  const g = flat(); rich(g, 100); const k = g.ents.get(g.kontor);
  g.place('kran', k.x + 3, k.y, 0, { item: 'holz' }); g.place('saegewerk', k.x + 4, k.y, 1);
  for (let y = k.y + 2; y < k.y + 6; y++) g.place('band', k.x + 4, y, 1);
  g.place('haus', 20, 20, 0); run(g, 30);
  const h = Game.load(JSON.parse(JSON.stringify(g.save())));
  assert.equal(h.ents.size, g.ents.size); assert.equal(Math.round(h.taler), Math.round(g.taler)); assert.deepEqual(h.stock.holz, g.stock.holz);
  assert.throws(() => Game.load({ v: 99 })); assert.throws(() => Game.load(null));
});

test('Abwesenheit bringt höchstens 8 Stunden und nie mehr als ins Lager passt', () => {
  const g = flat(); g.tick(); const s = { at: 1, rates: { net: { holz: 10, eisen: -5 }, taler: 60 } };
  const r = g.offline(s, 1000 * 3600 * 100);
  assert.equal(r.min, 480); assert.equal(g.stock.holz, g.capVal); assert.equal(g.stock.eisen, 0); assert.equal(r.taler, 14400);
  assert.equal(g.offline(s, 1001), null);
});

test('Bauplan lässt sich drehen und einfügen', () => {
  const g = flat(); rich(g, 500);
  g.place('schmelze', 10, 10, 0, { rec: 'kupfer' }); g.place('band', 12, 10, 0); g.place('band', 13, 10, 1);
  let p = g.copyArea(10, 10, 13, 11); assert.equal(p.list.length, 3);
  for (let i = 0; i < 4; i++) p = Game.rotatePlan(p);
  assert.deepEqual(p, g.copyArea(10, 10, 13, 11));
  p = Game.rotatePlan(p); const r = g.pastePlan(p, 30, 30);
  assert.equal(r.bad, 0); assert.equal(g.at(30, 30).rec, 'kupfer'); assert.equal(g.at(30, 30).d, 1); assert.equal(g.at(31, 32).type, 'band');
});

test('1.500 Bänder und 200 Maschinen rechnen schnell genug', () => {
  const g = flat(); rich(g, 1e6); g.capVal = 1e9;
  for (let y = 2; y < 40; y += 2) for (let x = 2; x < 80; x++) g.place('band', x, y, 0);
  for (let i = 0; i < 200; i++) g.place('saegewerk', 2 + (i % 40) * 2, 60 + ((i / 40) | 0) * 3, 0);
  g.tick();
  const t = performance.now();
  for (let i = 0; i < 400; i++) { for (const b of g.belts) if (!b.items.length && i < 5) g.give(b, 'holz', 0); g.tick(); }
  const ms = (performance.now() - t) / 400;
  assert.ok(ms < 8, `${ms} ms je Takt`);
});

test('Gemischtes Band in eine Maschine verstopft nicht', () => {
  const g = flat(); rich(g, 500);
  for (let x = 5; x < 12; x++) g.place('band', x, 5, 0);
  const o = g.place('schmelze', 12, 5, 0, { rec: 'kupfer' }).e;
  let n = 0; const feed = ['kohle', 'kohle', 'kohle', 'kupfererz'];
  for (let i = 0; i < 20 * 300; i++) { const b = g.at(5, 5); if (!b.items.length || b.items[b.items.length - 1].p > 0.5) b.items.push({ k: feed[n++ % 4], p: 0, q: 0, f: 0 }); o.out = {}; g.tick(); }
  assert.ok(o.count > 30, `${o.count} Schmelzen`);
});

test('Kreuzende Linie zählt nicht als gemischtes Band', () => {
  const g = flat(); const k = g.ents.get(g.kontor), y = k.y + 1; g.stock.bretter = 1000;
  for (let x = k.x - 8; x < k.x; x++) g.place(x === k.x - 4 ? 'kreuz' : 'band', x, y, 0);
  for (let j = y - 4; j < y + 5; j++) if (j !== y) g.place('band', k.x - 4, j, 1);
  g.stock.stein = g.cap() + 1e4; g.tick(); g.stock.stein = g.cap();
  for (let i = 0; i < 20 * 60; i++) { for (const [x, Y, w] of [[k.x - 8, y, 'stein'], [k.x - 4, y - 4, 'kohle']]) { const b = g.at(x, Y); if (!b.items.length || b.items[b.items.length - 1].p > 0.5) b.items.push({ k: w, p: 0, q: 0, f: b.d }); } g.tick(); }
  assert.equal(g.dropped || 0, 0);
});

test('Ein voller Ring läuft weiter', () => {
  const g = flat(); rich(g, 500);
  const P = [[5, 5, 0], [6, 5, 0], [7, 5, 1], [7, 6, 1], [7, 7, 2], [6, 7, 2], [5, 7, 3], [5, 6, 3]]; for (const p of P) g.place('band', ...p);
  for (const [x, y, d] of P) g.at(x, y).items = [1, 0.6, 0.2].map((p) => ({ k: 'holz', p, q: p, f: d }));
  g.at(5, 5).items[0].k = 'stein'; const wo = () => P.findIndex(([x, y]) => g.at(x, y).items.some((i) => i.k === 'stein'));
  const seen = new Set(); for (let i = 0; i < 400; i++) { g.tick(); seen.add(wo()); }
  assert.equal(seen.size, 8); assert.equal(P.reduce((n, [x, y]) => n + g.at(x, y).items.length, 0), 24);
});

test('Rückgängig: Lager samt Kränen, Geldmangel, keine Gratisbretter', () => {
  const g = flat(); rich(g, 500);
  g.place('lager', 10, 10, 0); const s = BUILDINGS.lager.s; for (const [x, y, d] of [[9, 10, 2], [10 + s, 10, 0], [10, 9, 3], [10, 10 + s, 1]]) assert.ok(g.place('kran', x, y, d).ok);
  let r = []; for (let y = 8; y < 15; y++) for (let x = 8; x < 15; x++) g.demolish(x, y, r); g.pushUndo(r);
  assert.equal(g.doUndo(), true); assert.equal(g.count('kran'), 4);
  r = []; g.demolish(10, 10, r); g.pushUndo(r); const t = g.taler; g.taler = 0;
  assert.ok(g.doUndo().missing); g.taler = t; assert.equal(g.doUndo(), true); assert.equal(g.count('lager'), 1);
  g.world.ground[idx(30, 30)] = 0; const water = g.world.ground.indexOf(0); assert.ok(water >= 0);
  g.place('band', 30, 30, 0); const b = g.stock.bretter;
  for (let i = 0; i < 5; i++) { r = []; g.demolish(30, 30, r); g.pushUndo(r); g.doUndo(); }
  assert.equal(g.stock.bretter, b);
});

test('Laufende Maschine gibt ihre Zutaten zurück', () => {
  const g = flat(); g.stock.quader = 50; const o = g.place('schmelze', 12, 5, 0, { rec: 'kupfer' }).e; g.stock.kupfererz = g.stock.kohle = 0;
  assert.ok(o); o.inp = { ...RECIPES.kupfer.in }; run(g, 0.5); assert.ok(o.busy); g.demolish(12, 5);
  for (const k in RECIPES.kupfer.in) assert.equal(g.stock[k], RECIPES.kupfer.in[k]);
});

test('Abgebrochene Forschung lässt keine Waisen zurück', () => {
  const g = new Game(1); const t = Object.keys(TECHS).find((k) => TECHS[k].a >= 4 && TECHS[k].r?.length); g.startResearch(t);
  g.cancelResearch(g.research); const known = [g.research];
  for (const q of g.queue) { for (const r of TECHS[q].r || []) assert.ok(g.techs[r] || known.includes(r), q); known.push(q); }
});

test('Kaputte Spielstände laden sauber oder gar nicht', () => {
  const g = new Game(1); g.place('haus', g.world.start.x + 4, g.world.start.y + 3, 0); run(g, 10); const S = () => JSON.parse(JSON.stringify(g.save()));
  for (const bad of [{ research: 'foo' }, { stage: -1 }, { stage: 99 }, { orders: null }, { orders: [null, { k: 'x' }] }, { feats: null }, { series: null }, { series: [null] }, { taler: 'abc' }, { queue: ['nix'] }, { techs: { nix: 1 } }, { stock: { holz: 'viel', nix: 3 } }, { stock: null }, { rates: { net: null, taler: 'x' } }, { ship: null }]) {
    const n = Game.load({ ...S(), ...bad }); run(n, 5); assert.ok(Number.isFinite(n.taler), JSON.stringify(bad)); for (const k in n.stock) assert.ok(Number.isFinite(n.stock[k]));
  }
  const s = S(); s.ents.push(null, { t: 'haus', x: -3, y: 2 }, { t: 'haus', x: 40, y: 40, tier: 9 }, { ...s.ents[0], t: 'band' }); run(Game.load(s), 3);
  assert.throws(() => Game.load({ ...S(), ents: [] })); assert.throws(() => Game.load({ ...S(), land: undefined }));
});

test('Kurze Sitzung löscht die Vorräte für die nächste Pause nicht', () => {
  const g = new Game(1); const s = g.save(); s.rates.net = { stein: 30 };
  const n = Game.load(s); run(n, 11); assert.ok(n.save().rates.net.stein > 20);
});

test('Bewohner jeder Stufe wohnen am Ende zufrieden', () => {
  // Bedarf einer Stufe muss herstellbar sein, bevor sie freigeschaltet wird
  const before = (t, S = new Set()) => { if (!S.has(t)) { S.add(t); for (const r of TECHS[t].r || []) before(r, S); } return S; };
  for (const T of TIERS) for (const k in T.needs) {
    if (!T.tech) continue; const S = before(T.tech), R = Object.values(RECIPES).filter((r) => r.out[k]), P = Object.values(EXPEDITIONS).filter((x) => x.post?.k === k);
    assert.ok(k === 'fisch' || R.some((r) => !r.tech || S.has(r.tech)) || P.some((x) => S.has(x.tech)), `${T.n}: ${k}`);
  }
});

test('Betriebsausbau: Tempo, Kosten, Rückgabe', () => {
  const g = flat(); rich(g, 5000); const m = g.place('saegewerk', 12, 5, 0).e, t = g.taler, s = { ...g.stock };
  assert.ok(!g.levelInfo(m).ok || g.techs.ausbau1); g.techs.ausbau1 = 1; assert.ok(g.levelUp(m).ok); assert.equal(m.lvl, 1);
  const o = Game.load(JSON.parse(JSON.stringify(g.save()))); assert.equal(o.at(12, 5).lvl, 1);
  const rec = []; g.demolish(12, 5, rec); g.pushUndo(rec); assert.equal(g.taler, t + BUILDINGS.saegewerk.cost.taler);
  assert.equal(g.doUndo(), true); assert.equal(g.at(12, 5).lvl, 1);
  const a = g.at(12, 5), b = g.place('saegewerk', 20, 5, 0).e; for (let i = 0; i < 1200; i++) { for (const q of [a, b]) { q.inp.holz = 4; q.out = {}; } g.tick(); }
  assert.ok(Math.abs(a.count / b.count - 1.5) < 0.1, `${a.count} ${b.count}`); void s;
});

test('Expedition gründet Außenposten, der versorgt liefert', () => {
  const g = flat(); rich(g, 5000); g.capVal = 5000; for (const t in TECHS) if (!TECHS[t].inf) g.techs[t] = 1; g.__b = null;
  g.world.ground.fill(0, 0, MAP * 4); let P; for (let x = 5; x < 80 && !P; x++) if (!g.blocked('hafen', x, 4)) P = g.place('hafen', x, 4, 0);
  assert.ok(P.ok); assert.ok(g.sail('silber').ok); assert.equal(g.sail('titankap').ok, false);
  run(g, EXPEDITIONS.silber.min * 60 + 2); assert.equal(g.exp.posts.silber, 1); assert.ok(g.postUp('silber').ok);
  g.stock.silber = 0; g.stock.konserve = g.stock.kohle = 150; run(g, 120); const n = g.stock.silber; assert.ok(n > 50, `${n}`);
  g.stock.silber = 0; g.stock.konserve = 0; run(g, 240); assert.ok(g.stock.silber < n, `${g.stock.silber}`);
  const o = Game.load(JSON.parse(JSON.stringify(g.save()))); assert.equal(o.exp.posts.silber, 2);
});

test('Neues Kapitel öffnet sich erst mit dem fertigen Bauwerk', () => {
  const g = flat(); for (const t in TECHS) if (TECHS[t].a <= 10 && !TECHS[t].inf) g.techs[t] = 1; for (const t in TECHS) if (TECHS[t].a > 10) delete g.techs[t];
  assert.equal(g.techOpen('oel'), false); assert.equal(g.techGate('chemie'), 'nordlicht'); g.startResearch('chemie'); assert.equal(g.research, null);
  g.stage = STAGES.length; assert.equal(g.techOpen('oel'), true); g.startResearch('chemie'); assert.equal(g.research, 'oel');
});

test('Alter Spielstand behält seine Aufgabe', () => {
  const g = new Game(1), s = g.save(); delete s.qv; delete s.proj; delete s.exp; const alt = QUESTS.filter((q) => !q.neu);
  for (const n of [0, 18, 19, 22, 28]) assert.equal(QUESTS[Game.load({ ...s, quest: n }).quest - (n === 0 ? 0 : 0)].neu ? 'neu' : QUESTS[Game.load({ ...s, quest: n }).quest].n, QUESTS[Game.load({ ...s, quest: n }).quest].neu ? 'neu' : alt[n].n);
});

test('Verlauf alter Spielstände bekommt Werte für neue Waren', () => {
  const g = new Game(1), s = g.save(); s.series = [{ t: 1, s: [5, 6], taler: 1, pop: 1 }];
  assert.equal(Game.load(s).series[0].s.every(Number.isFinite), true); assert.equal(Game.load(s).series[0].s.length, Object.keys(ITEMS).length);
});

test('Pfahlbau: Gebäude stehen auf dem Wasser, kosten mehr und geben alles zurück', () => {
  const g = flat(); rich(g, 100); for (let y = 20; y < 26; y++) for (let x = 20; x < 26; x++) g.world.ground[idx(x, y)] = 0;
  delete g.techs.pfahlbau; assert.match(g.blocked('lager', 21, 21), /Pfahlbau/);
  g.techs.pfahlbau = 1; const s = BUILDINGS.lager.s, bretter = g.stock.bretter, beton = g.stock.beton, taler = g.taler;
  assert.equal(g.blocked('lager', 21, 21), null); assert.ok(g.place('lager', 21, 21).ok);
  assert.equal(beton - g.stock.beton, s * s + (BUILDINGS.lager.cost.beton || 0));
  assert.equal(bretter - g.stock.bretter, 3 * s * s + (BUILDINGS.lager.cost.bretter || 0));
  assert.ok(Game.load(JSON.parse(JSON.stringify(g.save()))).ents.size >= 1);
  assert.ok(g.demolish(21, 21)); assert.deepEqual([g.stock.bretter, g.stock.beton, g.taler], [bretter, beton, taler]);
  assert.ok(g.blocked('farm', 21, 21)); assert.ok(g.blocked('mine', 21, 21));
});

test('Alte Stände wachsen auf die große Karte mit', () => {
  const g = new Game(1, true, 1); rich(g, 500); g.taler = 1e5; const X = g.world.start.x, Y = g.world.start.y; g.place('haus', X + 4, Y + 3, 0); run(g, 5);
  const s = JSON.parse(JSON.stringify(g.save())), P = MAP / 16, land = []; delete s.map; delete s.gen;
  for (let y = 4; y < 10; y++) for (let x = 4; x < 10; x++) land.push(s.land[y * P + x]);
  s.land = land; s.cut = s.cut.map((i) => ((i / MAP) | 0) * 96 - 64 * 96 + (i % MAP) - 64); for (const e of s.ents) { e.x -= 64; e.y -= 64; }
  const h = Game.load(s); assert.equal(h.ents.size, g.ents.size); assert.equal(h.at(X + 4, Y + 3).type, 'haus'); assert.deepEqual([...h.land], [...g.land]); assert.deepEqual([...h.tree], [...g.tree]);
  run(g, 60); run(h, 60); assert.ok(Math.abs(h.taler - g.taler) < 1); assert.equal(Game.load(JSON.parse(JSON.stringify(h.save()))).world.gen, 1);
  assert.equal(new Game(1).world.gen, 2);
});

// ---------- Gäste, Rathaus, Jahreszeiten ----------
const wiese = (techs) => { const g = new Game(1); g.land.fill(1); g.tree.fill(0); g.world.ground.fill(1); g.world.ore.fill(0); g.taler = 1e6; for (const t of techs) g.techs[t] = 1; g.__b = null; return g; };
const lauf = (g, s) => { for (let i = 0; i < s * 20; i++) g.tick(); };
test('Gäste: ohne Betten oder Sehenswertes keine, Zierde hilft, Lärm stört', () => {
  const g = wiese(['gasthaus']), { x, y } = g.world.start, inn = g._add('gasthof', x + 6, y, 0); lauf(g, 60); assert.equal(Math.round(g.guests), 0);
  const a = g._add('aussicht', x + 9, y, 0); lauf(g, 120); assert.ok(g.guests > 8 && g.guests <= 10, `Gäste ${g.guests}`); assert.ok(g.guestRate > 0); const p = a.pull;
  for (let i = 0; i < 6; i++) g._add('blumen', x + 6 + i, y + 3, 0); lauf(g, 2); assert.ok(a.pull > p); const q = a.pull; g._add('saegewerk', x + 9, y - 3, 0); lauf(g, 2); assert.ok(a.pull < q);
  const b = g._add('aussicht', x + 30, y, 0); lauf(g, 2); assert.equal(Math.min(a.rep, b.rep), 0.5); g.demolish(inn.x, inn.y); lauf(g, 60); assert.equal(g.guests, 0);
});
test('Stadtordnung und Stadtrechte wirken nur mit Rathaus und Siegeln', () => {
  const g = wiese(['rathaus']), { x, y } = g.world.start; g.tick(); assert.ok(g.setPolicy('schicht').why); const r = g._add('rathaus', x + 6, y, 0); lauf(g, 2); const c = g.craftB; assert.ok(g.setPolicy('schicht').ok); assert.ok(Math.abs(g.craftB - c - 0.2) < 1e-9);
  assert.ok(g.setPolicy('ernte').why, 'nur ein Beschluss am Anfang'); assert.equal(g.buyRight('zunft'), false); g.siegel = 2; assert.ok(g.buyRight('zunft')); assert.equal(g.siegel, 0); assert.ok(Math.abs(g.craftB - c - 0.25) < 1e-9);
  g.demolish(r.x, r.y); lauf(g, 2); assert.ok(Math.abs(g.craftB - c - 0.05) < 1e-9);
});
test('Ratsaufträge: kommen, zählen und zahlen', () => {
  const g = wiese(['rathaus']), { x, y } = g.world.start; g._add('rathaus', x + 6, y, 0); lauf(g, 200); assert.equal(g.tasks.length, 3); assert.equal(new Set(g.tasks.map((t) => t.id)).size, 3);
  g.tasks = [{ t: 'zier', v: 3, id: 90, a: g.countDeco(), taler: 100, siegel: 2 }, { t: 'give', k: 'bretter', v: 50, id: 91, a: 0, taler: 50, siegel: 1 }]; for (let i = 0; i < 3; i++) g._add('blumen', x + i, y + 6, 0); lauf(g, 2); assert.equal(g.siegel, 2); assert.equal(g.tasksDone, 1);
  g.stock.bretter = 49; assert.equal(g.giveTask(91), false); g.stock.bretter = 60; assert.ok(g.giveTask(91)); assert.equal(Math.round(g.stock.bretter), 10); assert.equal(g.siegel, 3);
});
test('Stadtleben überlebt Speichern, alte und kaputte Stände laden', () => {
  const g = wiese(['rathaus', 'gasthaus']), { x, y } = g.world.start; g._add('rathaus', x + 6, y, 0); g._add('gasthof', x + 6, y + 4, 0); g._add('aussicht', x + 9, y + 4, 0); lauf(g, 90); g.setPolicy('offen'); g.siegel = 5; g.buyRight('gastrecht');
  const s = JSON.parse(JSON.stringify(g.save())), k = Game.load(s); for (const f of ['policies', 'rights', 'siegel', 'tasks', 'year', 'nights']) assert.deepEqual(k[f], JSON.parse(JSON.stringify(g[f])), f);
  const alt = { ...s }; for (const f of ['policies', 'rights', 'siegel', 'tasks', 'year', 'nights', 'guests', 'tasksDone', 'nextTask', 'taskWait']) delete alt[f]; alt.proj = { nordlicht: alt.proj.nordlicht }; const a = Game.load(alt); lauf(a, 5); assert.equal(a.season(), 0); assert.equal(a.siegel, 0); assert.equal(a.proj.oper.s, 0);
  const b = Game.load({ ...s, policies: ['quatsch', 'offen', 'offen'], rights: { nix: 3, zunft: 99 }, tasks: [null, { t: 'weg' }, { t: 'made', k: 'xx', v: 3 }], siegel: -4, year: 'a' }); lauf(b, 5); assert.deepEqual(b.policies, ['offen']); assert.deepEqual(b.rights, { zunft: 6 }); assert.equal(b.siegel, 0); assert.ok(Number.isFinite(b.taler));
});
test('Jahreszeiten wechseln und wirken', () => {
  const g = wiese([]); g.tick(); const f = g.farmB; g.year = 1620; lauf(g, 2); assert.equal(g.season(), 1); assert.ok(g.farmB > f); g.year = 1620 * 3; lauf(g, 2); assert.equal(g.season(), 3); assert.ok(g._b.lab > 0);
});
test('Fjordoper lässt sich vollenden', () => {
  const g = wiese(['oper']), { x, y } = g.world.start; g._add('oper', x + 6, y, 0); g.capVal = 1e5; for (let i = 0; i < 1400 && !g.projDone('oper'); i++) { for (const k in g.stock) g.stock[k] = 5000; lauf(g, 1); } assert.ok(g.projDone('oper')); lauf(g, 2); assert.ok(g.lure > 150);
});
