// Tafeln für Gäste, Rathaus und Jahreszeiten. Wird in die Oberfläche eingehängt.
import { ITEMS, BUILDINGS } from './data.js';
import { POLICIES, RIGHTS, EFFECTS, SEASON_FX, GUEST_WISH, STARS, TASKS } from './city.js';
import { SEASONS, SEASON_LEN } from './season.js';
import { play } from './audio.js';

const pct = (v) => `${v > 0 ? '+' : '−'}${Math.round(Math.abs(v) * 100)} %`, num = (v) => new Intl.NumberFormat('de-DE').format(Math.floor(v));
const GOOD = (k, v) => (k === 'kw' || k === 'need' ? v < 0 : v > 0);
const val = (k, v) => (k === 'ship' ? `+${v}` : k === 'slot' ? `+${v}` : pct(v));

export const cityUI = (h) => ({
  // Wirkungen als kleine Zeilen, Vorteile grün, Nachteile rot
  fx(e, times = 1) { return h('div.fx', {}, Object.entries(e).map(([k, v]) => h('span.' + (GOOD(k, v) ? 'good' : 'bad'), {}, `${val(k, v * times)} ${EFFECTS[k]}`))); },
  starRow(n) { return h('span.stars', { role: 'img', 'aria-label': `${n} von 5 Sternen` }, '★'.repeat(n), h('i', {}, '★'.repeat(5 - n))); },
  seasonBox() {
    const G = this.g, s = G.season(), S = SEASONS[s]; return h('div.box', {}, h('h3', {}, S.name), h('p', {}, S.text), this.fx(SEASON_FX[s]), this.bar(() => (G.year % SEASON_LEN) / SEASON_LEN), this.text(() => `Noch ${Math.max(1, Math.ceil((SEASON_LEN - (G.year % SEASON_LEN)) / 60))} Min., dann kommt der ${SEASONS[(s + 1) & 3].name}.`, 'p', 'soft'));
  },

  // Lager und Stadt, Reiter „Gäste“
  guestTab() {
    const G = this.g, st = G.stars(), go = (t) => h('button.act.pri', { onclick: () => { this.closePanel(); this.app.input.setTool({ k: 'build', type: t }); } }, `${BUILDINGS[t].n} bauen`);
    if (!G.unlocked('gasthof')) return h('div.body', {}, h('p', {}, 'Gäste bringen Taler, ganz ohne Fabrik. Sie wollen übernachten und etwas erleben.'), h('button.act.pri', { onclick: () => this.open('forschung', 'gasthaus') }, 'Zur Forschung „Gastlichkeit“'), this.seasonBox());
    const why = () => { if (!G.sights.length) return 'Es gibt noch nichts zu sehen. Baue einen Aussichtsturm oder einen Badesteg.'; if (!G.inns.length) return 'Es fehlen Betten. Baue einen Gasthof.'; return G.demand > G.beds + 2 ? `${num(G.demand - G.beds)} weitere Gäste würden kommen, wenn es Betten gäbe.` : G.beds > G.demand + 4 ? 'Es sind Betten frei. Mehr Sehenswürdigkeiten und Zierde locken mehr Gäste an.' : 'Betten und Sehenswürdigkeiten passen gut zusammen.'; };
    const L = Object.values(G.sights.concat(G.inns).reduce((o, e) => { const q = (o[e.type] = o[e.type] || { t: e.type, n: 0, L: [] }); q.n++; q.L.push(e); return o; }, {}));
    return h('div.body', {},
      h('div.boxes', {},
        h('div.box', {}, h('h3', {}, 'Gäste'), this.text(() => `${num(G.guests)} Gäste in ${num(G.beds)} Betten`, 'p'), this.bar(() => (G.beds ? G.guests / G.beds : 0), '.g'), this.text(() => `${num(G.guestRate * 60)} Taler je Minute`, 'p'), this.text(why, 'p', 'soft'), h('div.row', {}, !G.sights.length ? go('aussicht') : !G.inns.length ? go('gasthof') : null)),
        h('div.box', {}, h('h3', {}, 'Reiseführer'), h('p', {}, this.starRow(st)), st < STARS.length - 1 ? this.bar(() => (G.nights - STARS[st]) / (STARS[st + 1] - STARS[st])) : null, this.text(() => (st < STARS.length - 1 ? `${num(G.nights)} von ${num(STARS[st + 1])} Übernachtungen bis zum nächsten Stern` : `${num(G.nights)} Übernachtungen`), 'p', 'soft'), h('p.soft', {}, 'Jeder Stern bringt 10 % mehr Ausgaben je Gast.')), this.seasonBox()),
      L.length ? [h('h3', {}, 'Häuser und Sehenswürdigkeiten'), h('div.grid2', {}, L.map((q) => h('div.res', { style: 'grid-template-columns:36px minmax(0,1fr) auto' }, this.bld(q.t), h('div', {}, `${q.n} × ${BUILDINGS[q.t].n}`, h('div.soft', { style: 'font-size:.86rem' }, this.text(() => `Umgebung ${pct(q.L.reduce((a, e) => a + (e.env || 1) - 1, 0) / q.n || 0.0001)}`))), this.text(() => (BUILDINGS[q.t].beds ? `${num(q.L.reduce((a, e) => a + BUILDINGS[q.t].beds * G.sightOn(e), 0))} Betten` : `lockt ${num(q.L.reduce((a, e) => a + (e.pull || 0), 0) * (1 + G._b.lure) * 1.3)}`)))))] : null,
      h('h3', {}, 'Das nehmen Gäste gern mit'), h('div.grid2', {}, Object.keys(GUEST_WISH).filter((k) => G.made[k] > 0 || ['fisch', 'brot', 'kaese'].includes(k)).map((k) => h('div.res', { style: 'grid-template-columns:36px minmax(0,1fr) auto' }, this.item(k), h('span', {}, ITEMS[k].n), this.text(() => (G.guests < 1 ? '' : (G.guestF?.[k] || 0) > 0.5 ? '+8 % Ausgaben' : 'gerade zu wenig da'))))),
      h('p.soft', {}, 'Gäste nehmen nur, was über 20 Stück im Lager liegt. Ringsum gefällt Zierde, Fabriken und Minen stören. Das zweite Bauwerk derselben Art lockt halb so viele, das dritte ein Viertel.'));
  },

  // Ziele, Reiter „Stadtrat“
  needHall() {
    const G = this.g, ok = G.unlocked('rathaus'); return h('div.body', {}, h('p', {}, ok ? 'Baue ein Rathaus. Dort vergibt der Rat Aufträge, und du bestimmst die Stadtordnung.' : 'Ein Rathaus bringt Aufträge, Siegel und eine eigene Stadtordnung. Erforsche dafür „Stadtrecht“.'), h('button.act.pri', { onclick: () => { if (ok) { this.closePanel(); this.app.input.setTool({ k: 'build', type: 'rathaus' }); } else this.open('forschung', 'rathaus'); } }, ok ? 'Rathaus bauen' : 'Zur Forschung'));
  },
  councilTab() {
    const G = this.g; if (!G.hall) return this.needHall(); const sig = () => G.tasks.map((t) => t.id).join() + ':' + G.siegel, s0 = sig(); this.on(() => { if (sig() !== s0) setTimeout(() => this.panel === 'ziele' && this.renderPanel()); });
    const box = (t) => { const T = TASKS[t.t], give = T.give && h('button.act.pri', { onclick: () => { if (G.giveTask(t.id)) { play('quest'); this.renderPanel(); } else play('err'); } }, 'Spenden'); if (give) this.on(() => { give.disabled = G.taskProg(t) < t.v; });
      return h('div.box', {}, h('h3', {}, T.n), h('div.need', {}, t.k ? this.item(t.k, 40) : null, h('span', {}, T.d(t))), this.bar(() => G.taskProg(t) / t.v), this.text(() => `${num(G.taskProg(t))} von ${num(t.v)}`, 'p', 'soft'), h('div.row', {}, this.cost({ taler: t.taler }, 1, false), h('span.seal', {}, `${t.siegel} Siegel`)), h('div.row', {}, give, h('button.act', { onclick: () => { G.dropTask(t.id); play('tap'); this.renderPanel(); } }, 'Tauschen'))); };
    return h('div.body', {}, h('p.soft', {}, `${num(G.tasksDone)} Aufträge erfüllt. Der Rat zahlt in Talern und Siegeln, und es gibt keine Frist.`), G.tasks.length ? h('div.boxes', {}, G.tasks.map(box)) : h('p', {}, 'Der Rat berät noch. Gleich kommt ein neuer Auftrag.'),
      h('h3', {}, `Stadtrechte, ${G.siegel} Siegel übrig`), h('p.soft', {}, 'Stadtrechte gelten für immer.'), h('div.grid2', {}, Object.entries(RIGHTS).map(([r, R]) => { const l = G.rights[r] || 0, c = G.rightCost(r), full = l >= R.max; return h('div.res', { style: 'grid-template-columns:minmax(0,1fr) auto' }, h('div', {}, h('b', {}, R.n + (l ? `, Stufe ${l}` : '')), this.fx(R.e, l || 1)), full ? h('span.good', {}, 'Vollständig') : h('button.act' + (G.siegel >= c ? '.pri' : ''), { disabled: G.siegel < c, onclick: () => { if (G.buyRight(r)) { play('quest'); this.renderPanel(); } } }, `${c} Siegel`)); })));
  },
  policyTab() {
    const G = this.g; if (!G.hall) return this.needHall(); const n = G.slots(), next = G.pop < 300 ? 300 : G.pop < 1200 ? 1200 : 0;
    return h('div.body', {}, h('p', {}, `${G.policies.length} von ${n} ${n === 1 ? 'Beschluss' : 'Beschlüssen'} gefasst. Ein neuer kostet ${num(G.policyFee())} Taler, aufheben ist kostenlos.`), next ? h('p.soft', {}, `Ab ${num(next)} Bewohnern gilt ein weiterer zugleich.`) : null,
      h('div.boxes', {}, Object.entries(POLICIES).map(([p, P]) => { const on = G.policies.includes(p); return h('div.box' + (on ? '.on' : ''), {}, h('h3', {}, P.n), h('p.soft', {}, P.d), this.fx(P.e), h('button.act' + (on ? '' : '.pri'), { style: 'margin-top:auto', onclick: () => { const r = G.setPolicy(p); if (r.ok) { play(on ? 'tap' : 'quest'); this.renderPanel(); } else if (r.missing) this.miss(r.missing); else { play('err'); this.toast(r.why); } } }, on ? 'Aufheben' : 'Beschließen')); })));
  },

  // Angaben beim angetippten Gebäude
  citySheet(e, B) {
    const G = this.g, d = e.def; if (d.hall) B.push(this.text(() => `${G.tasks.length} Aufträge offen, ${G.siegel} Siegel übrig`, 'p'), h('button.act.pri.wide', { onclick: () => this.open('ziele', 'rat') }, 'Aufträge und Stadtrechte'), h('button.act.wide', { onclick: () => this.open('ziele', 'ordnung') }, 'Stadtordnung'));
    if (!d.sight && !d.beds) return; if (d.monument && !G.projDone(d.monument)) return;
    B.push(d.beds ? this.text(() => `${num(d.beds * (G.beds ? G.guests / G.beds : 0) * G.sightOn(e))} von ${d.beds} Betten belegt`, 'p') : this.text(() => (e.rep === 0 ? 'Davon gibt es schon drei. Dieses lockt niemanden mehr an.' : `Lockt etwa ${num((e.pull || 0) * (1 + G._b.lure) * 1.3)} Gäste an${e.rep < 1 ? `, weil es mehrere davon gibt nur mit ${Math.round(e.rep * 100)} %` : ''}`), 'p'));
    B.push(h('div', {}, h('div.need', {}, this.bld('blumen'), h('span', {}, 'Zierde ringsum'), this.text(() => `+${Math.round((e.good || 0) * 100)} %`, 'span', 'good')), h('div.need', {}, this.bld('mine'), h('span', {}, 'Lärm von Betrieben'), this.text(() => (e.bad ? `−${Math.round(e.bad * 100)} %` : 'keiner'), 'span', e.bad ? 'bad' : 'good'))), h('button.act.wide', { onclick: () => this.open('lager', 'gaeste') }, 'Alles über Gäste'));
  },
  cityEvent(t, d) {
    if (t === 'task') this.toast(`Neuer Ratsauftrag: ${TASKS[d.t].n}`, 'Ansehen', () => this.open('ziele', 'rat')); else if (t === 'taskdone') { play('quest'); this.toast(`Ratsauftrag erfüllt: +${num(d.taler)} Taler, +${d.siegel} Siegel`, 'Ansehen', () => this.open('ziele', 'rat'), { gold: true }); }
    else if (t === 'star') { play('tech'); this.toast(d === 1 ? 'Der erste Stern im Reiseführer' : `${d} Sterne im Reiseführer`, 'Ansehen', () => this.open('lager', 'gaeste'), { gold: true }); } else if (t === 'season') { this.toast(`${SEASONS[d].name}. ${SEASONS[d].text}`, null, null, { ms: 5500 }); if (this.panel === 'lager') this.renderPanel(); }
  },
  news() {
    this.dialog('Neu am Fjord', [h('dl.help', {}, [['Jahreszeiten', 'Frühling, Sommer, Herbst und Winter wechseln sich ab, mit Regen, Nebel und Schnee. Jede hat einen kleinen Vorteil.'], ['Gäste', 'Mit der Forschung „Gastlichkeit“ baust du Gasthöfe, Hotels und Sehenswürdigkeiten bis hin zur Fjordoper.'], ['Rathaus', 'Mit „Stadtrecht“ fasst du Beschlüsse und erfüllst Ratsaufträge. Siegel kaufen bleibende Stadtrechte.'], ['Grafik', 'Land, Berge, Bäume und Häuser sehen neu aus. Läuft es zu langsam, stelle im Menü die Grafik auf „Sparsam“.']].map(([a, c]) => [h('dt', {}, a), h('dd', {}, c)]))], [['Weiter geht es', () => {}, 1]]);
  },
});
