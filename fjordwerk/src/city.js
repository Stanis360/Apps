// Stadtleben: Gäste und Sehenswürdigkeiten, Stadtordnung, Ratsaufträge, Stadtrechte und Jahreszeiten.
import { ITEMS, ITEM_IDS, PROJECTS } from './data.js';
import { seasonAt } from './season.js';

// Wirkung: craft Fertigung, mine Förderung, farm Felder, holz Wald, lab Forschung, taler Steuern und Handel, sale Handelsschiffe,
// sat Zufriedenheit, need Bedarf der Bewohner, kw Stromverbrauch, lure Anziehung auf Gäste, gast Ausgaben je Gast
export const EFFECTS = { craft: 'Fertigung', mine: 'Förderung', farm: 'Felder und Weiden', holz: 'Holzfäller', lab: 'Forschung', taler: 'Steuern und Handel', sale: 'Erlös der Handelsschiffe', sat: 'Zufriedenheit', need: 'Bedarf der Bewohner', kw: 'Stromverbrauch', lure: 'Anziehung auf Gäste', gast: 'Ausgaben je Gast', slot: 'Beschluss', ship: 'Stück je Handelsschiff', kran: 'Tempo der Kräne' };
export const SEASON_FX = [{ sat: 0.04 }, { farm: 0.12, lure: 0.2 }, { holz: 0.25 }, { lab: 0.1 }];

export const POLICIES = {
  schicht: { n: 'Lange Schichten', d: 'Die Werkbänke stehen später still, die Leute murren.', e: { craft: 0.2, sat: -0.08 } },
  feierabend: { n: 'Feierabend um vier', d: 'Zeit für Familie und Angeln.', e: { sat: 0.1, craft: -0.1 } },
  steuerhoch: { n: 'Hoher Hebesatz', d: 'Die Stadtkasse freut sich, sonst niemand.', e: { taler: 0.2, sat: -0.1 } },
  steuertief: { n: 'Niedriger Hebesatz', d: 'Wer mehr behält, wohnt lieber hier.', e: { sat: 0.12, taler: -0.12 } },
  stipendien: { n: 'Stipendien', d: 'Kluge Köpfe lernen auf Kosten der Stadt.', e: { lab: 0.25, taler: -0.1 } },
  sparlicht: { n: 'Gedimmte Laternen', d: 'Weniger Strom, etwas dunklere Straßen.', e: { kw: -0.2, sat: -0.04 } },
  ernte: { n: 'Erntehilfe', d: 'Auch die Gelehrten packen auf dem Feld an.', e: { farm: 0.3, lab: -0.1 } },
  stollen: { n: 'Prämien im Stollen', d: 'Mehr Lohn für mehr Erz.', e: { mine: 0.2, taler: -0.08 } },
  kueche: { n: 'Sparsame Küche', d: 'Es gibt öfter Eintopf.', e: { need: -0.25, sat: -0.05 } },
  freihafen: { n: 'Freihafen', d: 'Keine Zölle am Kai, dafür weniger Einnahmen im Rathaus.', e: { sale: 0.3, taler: -0.06 } },
  offen: { n: 'Offene Stadttore', d: 'Musik und Märkte für Gäste. Abends ist es lauter.', e: { lure: 0.3, sat: -0.04 } },
  kurtaxe: { n: 'Kurtaxe', d: 'Wer hier Urlaub macht, zahlt ein wenig mehr.', e: { gast: 0.35, lure: -0.15 } },
};
// Dauerhafte Rechte gegen Siegel. e gilt je Stufe.
export const RIGHTS = {
  kurs: { n: 'Zweites Siegelbuch', e: { slot: 1 }, c: 6, max: 2 },
  zunft: { n: 'Zunftrecht', e: { craft: 0.05 }, c: 2, max: 6 },
  berg: { n: 'Bergrecht', e: { mine: 0.05, holz: 0.05 }, c: 2, max: 6 },
  allmende: { n: 'Allmende', e: { farm: 0.06 }, c: 2, max: 6 },
  schulrecht: { n: 'Schulrecht', e: { lab: 0.05 }, c: 2, max: 6 },
  marktrecht: { n: 'Marktrecht', e: { taler: 0.04 }, c: 3, max: 6 },
  stapelrecht: { n: 'Stapelrecht', e: { ship: 25 }, c: 1, max: 6 },
  gastrecht: { n: 'Gastrecht', e: { lure: 0.08, gast: 0.05 }, c: 2, max: 6 },
};
// Was Gäste gern mitnehmen: jede Ware bringt mehr Ausgaben, fehlt sie, stört es niemanden
export const GUEST_WISH = { fisch: 0.04, brot: 0.04, kaese: 0.03, marmelade: 0.03, stoff: 0.015, kaffee: 0.03, silber: 0.004 };
export const STARS = [0, 600, 4000, 20000, 80000, 250000]; // Übernachtungen für den nächsten Stern

const num = (v, d) => (typeof v === 'number' && Number.isFinite(v) ? v : d), clamp = (v, a, b) => Math.max(a, Math.min(b, v)), obj = (o) => (o && typeof o === 'object' && !Array.isArray(o) ? o : {});
export const CITY_SAVE = ['year', 'policies', 'rights', 'siegel', 'tasks', 'tasksDone', 'nextTask', 'taskWait', 'guests', 'nights'];

export const City = {
  initCity() { this.year = 0; this.policies = []; this.rights = {}; this.siegel = 0; this.tasks = []; this.tasksDone = 0; this.nextTask = 1; this.taskWait = 0; this.guests = 0; this.nights = 0; this.guestRate = 0; this.beds = 0; this.lure = 0; this.sights = []; this.inns = []; this.hall = null; this.cityS = -1; },
  loadCity() {
    this.year = Math.max(0, num(this.year, 0)); this.policies = [...new Set(this.policies)].filter((p) => POLICIES[p]); this.siegel = Math.max(0, num(this.siegel, 0) | 0); this.nights = Math.max(0, num(this.nights, 0)); this.guests = Math.max(0, num(this.guests, 0));
    this.rights = Object.fromEntries(Object.entries(obj(this.rights)).filter(([k, v]) => RIGHTS[k] && num(v, 0) > 0).map(([k, v]) => [k, Math.min(RIGHTS[k].max, v | 0)]));
    this.tasks = this.tasks.filter((t) => t && TASKS[t.t] && num(t.v, 0) > 0 && (!t.k || ITEMS[t.k]) && ['a', 'id', 'taler', 'siegel'].every((k) => num(t[k], null) !== null)).slice(0, 3); this.cityS = -1; this.surroundings();
    this.policies = this.policies.slice(0, this.slots());
  },
  season() { return seasonAt(this.year); },
  cityBonus(k) {
    let s = SEASON_FX[this.season()][k] || 0;
    if (this.hall) for (const p of this.policies) s += POLICIES[p]?.e[k] || 0;
    for (const r in this.rights) s += (RIGHTS[r]?.e[k] || 0) * this.rights[r];
    return s;
  },
  stars() { let n = 0; while (n < STARS.length - 1 && this.nights >= STARS[n + 1]) n++; return n; },
  slots() { return 1 + +(this.pop >= 300) + +(this.pop >= 1200) + (this.rights.kurs || 0); },
  policyFee() { return Math.max(100, Math.round((this.pop * 2) / 10) * 10); },
  setPolicy(p) {
    const i = this.policies.indexOf(p); if (i >= 0) { this.policies.splice(i, 1); this.__b = null; return { ok: true }; }
    if (!this.hall) return { why: 'Dafür braucht die Stadt ein Rathaus' }; if (this.policies.length >= this.slots()) return { why: 'Hebe zuerst einen anderen Beschluss auf' };
    const f = this.policyFee(); if (this.taler < f) return { missing: { taler: f - this.taler } }; this.taler -= f; this.policies.push(p); this.__b = null; return { ok: true };
  },
  rightCost(r) { return RIGHTS[r].c * ((this.rights[r] || 0) + 1); },
  buyRight(r) { const l = this.rights[r] || 0, c = this.rightCost(r); if (l >= RIGHTS[r].max || this.siegel < c) return false; this.siegel -= c; this.rights[r] = l + 1; this.__b = null; return true; },

  // Was steht um Sehenswürdigkeiten und Unterkünfte? Zierde und Wasser gefallen, Betriebe stören.
  surroundings() {
    if (this.cityS === this.structure) return; this.cityS = this.structure; this.sights = []; this.inns = []; this.hall = null; const deco = [], bad = []; let D = 0;
    for (const e of this.ents.values()) { const d = e.def; if (d.sight) this.sights.push(e); else if (d.beds) this.inns.push(e); if (d.hall) this.hall = e; if (d.deco) { deco.push(e); D += d.deco; } else if (d.recipes || d.fuel || (d.extract && !d.field && d.extract !== 'fisch')) bad.push(e); }
    this.decoSum = D; const near = (e, L, r) => { let s = 0; const x = e.x + e.def.s / 2, y = e.y + e.def.s / 2; for (const q of L) if (Math.hypot(q.x + q.def.s / 2 - x, q.y + q.def.s / 2 - y) <= r) s += q.def.deco || 1; return s; };
    for (const e of [...this.sights, ...this.inns]) { e.good = Math.min(0.5, near(e, deco, 6.5) / 24); e.bad = Math.min(0.5, near(e, bad, 7.5) * 0.08); e.env = 1 + e.good - e.bad; }
    this.__b = null;
  },
  sightOn(e) { return e.paused || (e.def.monument && !this.projDone(e.def.monument)) ? 0 : e.def.kw > 0 ? e.net?.f || 0 : 1; },
  tourism() {
    this.surroundings(); const seen = {}; let A = 0;
    for (const e of this.sights.sort((a, b) => b.env - a.env || a.id - b.id)) { const n = (seen[e.type] = (seen[e.type] || 0) + 1), on = this.sightOn(e); e.rep = n < 4 ? 0.5 ** (n - 1) : 0; e.pull = e.def.sight * e.env * e.rep * on; A += e.pull; if (!e.def.monument) e.st = e.paused ? 'paused' : e.def.kw && !e.net ? 'nopole' : e.def.kw && on < 0.6 ? 'lowpower' : 'ok'; }
    let beds = 0, val = 0; for (const e of this.inns) { const on = this.sightOn(e); e.st = e.paused ? 'paused' : e.def.kw && !e.net ? 'nopole' : e.def.kw && on < 0.6 ? 'lowpower' : 'ok'; beds += e.def.beds * on; val += e.def.beds * on * e.def.price * (0.8 + e.env * 0.2); }
    this.beds = beds; if (A) { A += Math.min(60, this.decoSum * 0.25); for (const p in PROJECTS) if (p !== 'oper' && this.projDone(p)) A += 25; } this.lure = A * (1 + this._b.lure);
    this.demand = this.lure * 1.3 * (0.4 + 0.6 * this.happy); const goal = Math.min(beds, this.demand); this.guests += clamp(goal - this.guests, -1, Math.max(0.2, beds / 90)); if (this.guests < 0.05 && !goal) this.guests = 0;
    if (!this.guests) { this.guestRate = 0; return; }
    this.guestF = this.guestF || {}; this.guestDebt = this.guestDebt || {}; let w = 0;
    for (const k in GUEST_WISH) { if (!this.made[k]) continue; this.guestDebt[k] = Math.min(20, (this.guestDebt[k] || 0) + (GUEST_WISH[k] * this.guests) / 60); const n = Math.floor(this.guestDebt[k]), have = this.stock[k] > 20 + n; if (n) { if (have) this.spend(k, n); this.guestDebt[k] -= n; } this.guestF[k] = (this.guestF[k] || 0) + ((have ? 1 : 0) - (this.guestF[k] || 0)) * 0.06; w += this.guestF[k]; }
    this.guestX = 1 + 0.08 * w; this.nights += this.guests / 60;
    const s0 = this.starN ?? this.stars(), s1 = (this.starN = this.stars()); if (s1 > s0) this.emit('star', s1);
    this.guestRate = ((beds ? val / beds : 0) * this.guests * this.guestX * (1 + 0.1 * s1) * (1 + this._b.gast) * this.workF) / 60; this.earn(this.guestRate);
  },

  // ---------- Ratsaufträge ----------
  taskNow(t) { return TASKS[t.t].now(this, t); },
  taskProg(t) { return clamp(TASKS[t.t].abs ? this.taskNow(t) : this.taskNow(t) - t.a, 0, t.v); },
  makeTask() {
    const L = Object.keys(TASKS).filter((k) => !this.tasks.some((t) => t.t === k) || k === 'made'), r = this.rand, lv = 1 + Math.min(3, Math.floor(this.tasksDone / 8)); let t = null;
    for (let i = 0; i < 12 && !t; i++) { const k = L[(r() * L.length) | 0], o = TASKS[k].make(this, r); if (o && o.v > 0 && !this.tasks.some((q) => q.t === k && q.k === o.k)) t = { t: k, ...o }; } if (!t) return null;
    t.id = this.nextTask++; t.a = TASKS[t.t].abs ? 0 : this.taskNow(t); t.siegel = t.siegel || 1 + +(lv > 2); t.taler = Math.round((200 + (this.taxRate + this.guestRate) * 60 * (4 + r() * 4)) / 50) * 50; return t;
  },
  council() {
    if (!this.hall || this.hall.paused) return;
    for (const t of [...this.tasks]) if (!TASKS[t.t].give && this.taskProg(t) >= t.v) this.endTask(t);
    if (this.tasks.length < 3 && --this.taskWait <= 0) { const t = this.makeTask(); this.taskWait = this.tasksDone || this.tasks.length > 1 ? 45 : 2; if (t) { this.tasks.push(t); this.emit('task', t); } }
  },
  endTask(t) { this.tasks = this.tasks.filter((q) => q !== t); this.siegel += t.siegel; this.earn(t.taler); this.fame += t.siegel; this.tasksDone++; this.taskWait = 45; this.emit('taskdone', t); },
  giveTask(id) { const t = this.tasks.find((q) => q.id === id); if (!t || !TASKS[t.t].give || this.stock[t.k] < t.v) return false; this.spend(t.k, t.v); this.endTask(t); return true; },
  dropTask(id) { this.tasks = this.tasks.filter((q) => q.id !== id); this.taskWait = 90; },
  citySecond() {
    this.year += 1; const s = this.season(); if (this.seasonS !== s) { if (this.seasonS !== undefined) this.emit('season', s); this.seasonS = s; this.__b = null; }
    this.tourism(); this.council();
  },
};
const round = (v) => { const p = v > 1000 ? 100 : v > 200 ? 50 : v > 50 ? 10 : 5; return Math.max(5, Math.round(v / p) * p); };
const goods = (g) => ITEM_IDS.filter((k) => ITEMS[k].g !== 'Rohstoffe' && g.made[k] >= 20 && k !== 'kern' && k !== 'sternkern');
const nf = (v) => new Intl.NumberFormat('de-DE').format(v);
// abs: der Stand selbst zählt, sonst der Zuwachs seit dem Auftrag
export const TASKS = {
  made: { n: 'Volle Auftragsbücher', d: (t) => `Fertige ${nf(t.v)} ${ITEMS[t.k].n}.`, now: (g, t) => Math.floor(g.made[t.k]), make: (g, r) => { const L = goods(g), k = L[(r() * L.length) | 0]; return k && { k, v: round(Math.max(15, g.rates.in[k] * (8 + r() * 8))) }; } },
  give: { n: 'Spende für die Nachbarn', give: true, abs: true, d: (t) => `Gib ${nf(t.v)} ${ITEMS[t.k].n} aus dem Lager.`, now: (g, t) => Math.floor(g.stock[t.k]), make: (g, r) => { const L = goods(g), k = L[(r() * L.length) | 0]; return k && { k, v: Math.min(Math.floor(g.capVal * 0.8), round(Math.max(15, g.rates.in[k] * 6, g.capVal * 0.1))), siegel: 2 }; } },
  pop: { n: 'Mehr Nachbarn', abs: true, d: (t) => `Bring die Stadt auf ${nf(t.v)} Bewohner.`, now: (g) => Math.floor(g.pop), make: (g) => ({ v: Math.ceil((g.pop * 1.08 + 12) / 10) * 10, siegel: 2 }) },
  sat: { n: 'Gute Stimmung', abs: true, d: (t) => `Erreiche ${t.v} % Zufriedenheit in der ganzen Stadt.`, now: (g) => Math.floor(g.happy * 100), make: (g) => (g.happy < 0.9 && g.pop > 40 ? { v: Math.min(92, Math.ceil(g.happy * 100) + 5), siegel: 2 } : null) },
  zier: { n: 'Schönere Straßen', d: (t) => `Stelle ${t.v}-mal Zierde auf.`, now: (g) => g.countDeco(), make: (g, r) => ({ v: 10 + ((r() * 4) | 0) * 5 }) },
  gast: { n: 'Volle Häuser', abs: true, d: (t) => `Beherberge ${nf(t.v)} Gäste zugleich.`, now: (g) => Math.floor(g.guests), make: (g) => (g.beds >= 8 ? { v: Math.ceil(g.guests * 1.25 + 5), siegel: 2 } : null) },
  nacht: { n: 'Gern gesehen', d: (t) => `Zähle ${nf(t.v)} weitere Übernachtungen.`, now: (g) => Math.floor(g.nights), make: (g) => (g.guests >= 5 ? { v: round(g.guests * 10) } : null) },
  strom: { n: 'Mehr Licht', abs: true, d: (t) => `Erzeuge ${nf(t.v)} kW Strom.`, now: (g) => Math.floor(g.powerMade), make: (g) => (g.powerMade >= 100 ? { v: Math.ceil((g.powerMade * 1.15) / 50) * 50 } : null) },
  handel: { n: 'Guter Ruf im Hafen', d: (t) => `Erfülle ${t.v} Aufträge im Handel.`, now: (g) => g.trades, make: (g, r) => (g.hasHarbor() ? { v: 2 + ((r() * 2) | 0), siegel: 2 } : null) },
  forsch: { n: 'Neues Wissen', d: (t) => (t.v === 1 ? 'Schließe eine Forschung ab.' : `Schließe ${t.v} Forschungen ab.`), now: (g) => Object.values(g.techs).reduce((a, b) => a + b, 0), make: () => ({ v: 1 }) },
};
