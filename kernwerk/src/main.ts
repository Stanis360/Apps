import { Ansicht, Kamera } from './ansicht';
import type { Planteil, Vorschau } from './ansicht';
import { maleKern, malePlanet } from './bilder';
import { AB_TIEFE, GEBAEUDE, METALLE, METEOR, PLANETEN, PROBEN_IDS, ROHRE, STARTPLANETEN, TEILE, TEIL_IDS, WETTER, beschreibung, bodenschatz, kostenText, planetName, postenName, rezept, zahl } from './daten';
import type { Posten, TeilId, Typ, Ware, Zutat } from './daten';
import { DREHBAR, Fabrik, MASTEN, RICHTUNGEN } from './fabrik';
import type { Gebaeude, Meteor, Richtung, Rolle } from './fabrik';
import { finde, klar } from './forschung';
import { Forschungsblick, malePosten } from './forschungsblick';
import { maleBand } from './figuren';
import { FIGUREN } from './gebaeudebilder';
import { hatHaus, ladeBilder, maleBelag, maleSymbol } from './bilder3d';
import { Auftragsblick } from './auftragsblick';
import { BELAEGE, BELAG, istBelag } from './boden';
import type { Belag } from './boden';
import { paketText, pruefeMeilensteine } from './meilensteine';
import { dreheFeld, feld } from './karte';
import { Reise, liesOrt } from './reise';
import { lade, loescheAlles, speichere } from './speicher';
import { Sternenkarte } from './sternenkarte';
import { Statistikblick } from './statistikblick';
import { Ton } from './ton';
import { naechstesZiel } from './ziele';

const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;
const stift = (c: HTMLCanvasElement) => c.getContext('2d')!;
const ruhig = matchMedia('(prefers-reduced-motion:reduce)').matches;
/** ?tempo=20 beschleunigt das Spiel zum Testen. */
const TEMPO = Math.min(100, Math.max(1, Number(new URLSearchParams(location.search).get('tempo')) || 1));
const TAKT = 1 / 60;

type Werkzeug = Typ | Belag | 'abriss' | 'bauplan';
/** Bauleiste in Gruppen. Was noch nicht erforscht ist, fehlt. */
const GRUPPEN: [string, (Typ | Belag | 'bauplan')[]][] = [
  ['Rohstoffe', ['band', 'mine', 'schmelze', 'grossmine', 'grossschmelze', 'pumpe', 'lavapumpe', 'lavaschmelze', 'sandpumpe', 'sonnenofen', 'solepumpe', 'elektrolyse']],
  ['Werke', ['band', 'montage', 'bohrer', 'labor', 'teilewerk', 'taktgeber', 'laterne']],
  ['Strom', ['wind', 'mast', 'umspannwerk', 'solar', 'zelle', 'geo', 'turm', 'osmose', 'kraft', 'akku', 'methan', 'fusion', 'magma', 'solarteich']],
  ['Transport', ['band', 'tunnel', 'verteiler', 'filter', 'puffer', 'station', 'frachter', 'rampe', 'bauplan']],
  ['Boden', [...BELAEGE]],
];
const istTyp = (w: Werkzeug | null): w is Typ => !!w && w !== 'abriss' && w !== 'bauplan' && !istBelag(w);
const flaeche = $<HTMLCanvasElement>('c'), kernbild = $<HTMLCanvasElement>('kern'), bullauge = stift($<HTMLCanvasElement>('pc'));
const kamera = new Kamera();
let reise: Reise | null = null;
/** Der Planet, der gerade zu sehen ist. */
let f: Fabrik | null = null;
let ansicht: Ansicht;
let werkzeuge: Werkzeug[] = [];
let gruppe = 0, leistenStand = '';
/** Kopierter Fabrikteil und die Ecke, an der die Auswahl begann. */
let plan: Planteil[] | null = null, ecke: Ort | null = null;
let werkzeug: Werkzeug | null = null;
let richtung: Richtung = 1;
let gewaehlt: Gebaeude | null = null;
let maus: [number, number] | null = null;
const blick = new Forschungsblick(() => f, () => tafeln(f!));
const sterne = new Sternenkarte(() => reise, (neu, gelandet) => {
  sterne.zeige(false);
  if (neu !== f) betrete(neu);
  if (gelandet) melde(`Gelandet: ${neu.name}`, `Deine Ladung liegt im Lager. Die Forschung in Fabrik, Strom und Bohren gilt auch hier.`);
}, () => sichere(), ruhig);
const auftraege = new Auftragsblick(() => f, (a) => { melde('Auftrag geliefert', `Neu im Lager: ${paketText(a.lohn, f!.id)}.`); ton.spiele('meilenstein'); tafeln(f!); });
const statistik = new Statistikblick(() => f), ton = new Ton();
/** Vom Spieler gewähltes Tempo: 1, 2 oder 3. */
let schnell = 1;
let kernOffen = false, pause = false, uhr = 0, dpr = 1;
let hinweisBis = 0, speichernIn = 10, tafelIn = 0, bullaugeIn = 0;

// ---------- Start und Planetenwechsel ----------
/** Beginn einer neuen Reise: Auswahl des ersten Planeten. */
function zeigeAuswahl() {
  f = reise = null;
  $('pick').hidden = false;
  $('cards').replaceChildren(...STARTPLANETEN.map((id) => {
    const p = PLANETEN[id], karte = document.createElement('article');
    karte.innerHTML = `<canvas width="840" height="840" aria-hidden="true"></canvas><h2>${p.name}</h2><p>${p.text}</p><button class="los" data-planet="${id}">Hier landen</button>`;
    malePlanet(karte.querySelector('canvas')!, id);
    karte.querySelector('button')!.onclick = () => { reise = new Reise(new Fabrik(id)); betrete(reise.aktiv); };
    return karte;
  }));
}

/** Zeigt einen Planeten der Reise. Die anderen laufen im Hintergrund weiter. */
function betrete(neu: Fabrik) {
  reise!.aktiv = f = neu;
  const p = PLANETEN[f.id];
  ansicht = new Ansicht(f, kamera, ruhig);
  $('pname').textContent = f.name;
  $('inv').innerHTML = [[p.waren.barren, p.barrenFarbe], [p.waren.stoff, p.stoffFarbe]].map(([n, c]) => `<li><i class="s" style="background:${c}"></i>${n}<b></b></li>`).join('');
  $('extra').innerHTML = [...PROBEN_IDS, ...METALLE, ...TEIL_IDS].map((w) => `<li data-w="${w}" title="${postenName(w, neu.id)}"><canvas></canvas><b></b></li>`).join('');
  for (const li of $('extra').querySelectorAll('li')) malePosten(li.querySelector('canvas')!, li.dataset.w as Zutat, f.id);
  gruppe = 0;
  getan.length = 0;
  werkzeug = plan = null;
  leistenStand = '';
  kamera.zoom = Math.min(1.5, innerWidth / 30 / 48);
  // Der Anfang der Fabrik liegt vom Lager aus auf der Seite mit dem nächsten Erz.
  const [ex] = dreheFeld(f.id, 12, 17, 6, f.system);
  [kamera.x, kamera.y] = [f.karte.kapsel[0] + (ex < f.karte.kapsel[0] ? -3 : 4), f.karte.kapsel[1] + 2];
  kamera.begrenze();
  pause = false;
  $('pause').hidden = true;
  waehle(null);
  zeigeInfo(null);
  zeigeKern(false);
  $('pick').hidden = true;
  tafeln(f);
  sichere();
}

/** Baut die Leiste neu, sobald sich Gruppe, Forschung oder Preise ändern. */
function baueLeiste(f: Fabrik) {
  const stand = `${f.id} ${gruppe} ${Object.keys(f.forschung).length} ${f.w.kosten} ${GRUPPEN[gruppe][1].filter((w) => w !== 'bauplan' && !istBelag(w) && f.verfuegbar(w)).length}`;
  if (stand === leistenStand) return;
  leistenStand = stand;
  $('gruppen').replaceChildren(...GRUPPEN.map(([name], i) => {
    const k = document.createElement('button');
    k.textContent = name;
    k.setAttribute('aria-pressed', String(i === gruppe));
    k.onclick = () => waehleGruppe(i);
    return k;
  }));
  werkzeuge = [...GRUPPEN[gruppe][1].filter((w) => (w === 'bauplan' ? f.w.bauplan : istBelag(w) || f.verfuegbar(w))), 'abriss'];
  $('bar').replaceChildren(...werkzeuge.map((w, i) => {
    const knopf = document.createElement('button');
    knopf.onclick = () => waehle(w);
    knopf.dataset.typ = w;
    if (istBelag(w)) {
      knopf.title = `${BELAG[w].text} Kostet 1 Barren je Feld.`;
      knopf.innerHTML = `<kbd>${i + 1}</kbd><canvas width="116" height="104"></canvas><span>${BELAG[w].name}</span><small>1</small>`;
      const x = stift(knopf.querySelector('canvas')!);
      x.translate(14, 8); x.scale(44, 44);
      for (let k = 0; k < 4; k++) maleBelag(x, w, k % 2, k >> 1);
      return knopf;
    }
    if (!istTyp(w)) {
      const bild = w === 'abriss' ? 'M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5' : 'M8 8V4h12v12h-4M4 8h12v12H4zM8 12h4M8 16h4';
      knopf.className = 'zeichen';
      knopf.innerHTML = `<kbd>${w === 'abriss' ? 'X' : i + 1}</kbd><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${bild}"/></svg><span>${w === 'abriss' ? 'Abreißen' : 'Kopieren'}</span><small>gratis</small>`;
      return knopf;
    }
    const d = GEBAEUDE[w], k = f.kosten(w);
    knopf.title = `${beschreibung(w, f.id)} Kosten: ${kostenText(k, f.id)}`;
    knopf.innerHTML = `<kbd>${i + 1}</kbd><canvas width="116" height="104"></canvas><span>${d.name.replace(/(Umspann|Brennstoff|Erdwärme|Tiefen|Drohnen|Raum|Zwischen|Methan|Fusions|Magma|Groß|Lava|Elektrolyse|Osmose)(?=[a-zß]{4})/, '$1\u00ad')}</span><small>${k.stoff ? `${k.barren} + ${k.stoff}` : k.barren}</small>`;
    const x = stift(knopf.querySelector('canvas')!), hoch = w === 'umspannwerk' || w === 'bohrer' || w === 'frachter' || w === 'rampe' || w === 'turm', z = w === 'wind' || w === 'mast' || w === 'laterne' ? 42 : hoch ? 34 : d.groesse === 2 ? 38 : 58;
    if (hatHaus(w)) { maleSymbol(x, w, 4, 2, 108, 100, 0.6, 92); return knopf; }
    x.translate(58 - (z * d.groesse) / 2, w === 'wind' ? 54 : w === 'mast' ? 58 : w === 'laterne' ? 44 : hoch ? 32 : w === 'band' || w === 'tunnel' ? 26 : d.groesse === 2 ? 22 : 34);
    x.scale(z, z);
    if (w === 'band') maleBand(x, 1, [3], 0.1);
    else FIGUREN[w].male(x, 0.6, 0, f.id);
    return knopf;
  }));
  zeigeWerkzeug();
}
function waehleGruppe(i: number) {
  if (!f) return;
  gruppe = (i + GRUPPEN.length) % GRUPPEN.length;
  if (werkzeug) waehle(werkzeug);
  tafeln(f);
}
const zeigeWerkzeug = () => [...$('bar').children].forEach((k, i) => k.setAttribute('aria-pressed', String(werkzeuge[i] === werkzeug)));

// ---------- Hinweise und Tafeln ----------
function hinweis(text?: string) {
  if (text) hinweisBis = performance.now() + 3500;
  $('hint').textContent = text ?? (kernOffen ? `Ein Schacht bis zum Kern braucht ${ROHRE} Bohrrohre. Je tiefer, desto mehr Strom liefert das Tiefenkraftwerk.`
    : werkzeug === 'abriss' ? 'Klick auf ein Gebäude reißt es ab. Esc beendet.'
    : werkzeug === 'bauplan' ? (plan ? `Klick setzt ${plan.length} Gebäude (${kostenText(planKosten(plan), f!.id)}). Rechtsklick wählt neu aus.` : 'Zieh mit gedrückter Maus einen Rahmen um den Teil, den du kopieren willst.')
    : istBelag(werkzeug) ? 'Mit gedrückter Maus malen, Rechtsklick nimmt den Belag wieder auf. Maschinen und Bänder dürfen darauf stehen.'
    : werkzeug === 'tunnel' ? `Setzt den ${maus && f!.tunnelRolle(...feldBei(maus), richtung) === 'aus' ? 'Ausgang' : 'Eingang'}. R dreht, Rechtsklick reißt ab, Esc beendet.`
    : istTyp(werkzeug) && MASTEN.has(werkzeug) ? 'Im Kreis wird Strom aufgenommen und verteilt. Berührt er einen anderen Kreis, teilen sich beide ihren Strom.'
    : werkzeug === 'taktgeber' ? 'Setz ihn direkt neben Maschinen. Zwei an derselben Maschine verdoppeln ihr Tempo.'
    : werkzeug === 'filter' ? 'Die gewählte Ware geht in Pfeilrichtung. R dreht, Klick danach stellt die Ware ein.'
    : werkzeug === 'band' ? 'Mit gedrückter Maus ziehen. R dreht, Rechtsklick reißt ab, Esc beendet.'
    : werkzeug ? `${GEBAEUDE[werkzeug].name}: Linksklick baut, Rechtsklick reißt ab, Esc beendet.`
    : 'Ziehen verschiebt die Karte, Mausrad zoomt, Leertaste macht Pause. Klick auf ein Gebäude zeigt, was es tut.');
  // Der allgemeine Hinweis geht nach einer Weile weg, damit er nicht dauernd vor der Fabrik steht.
  $('hint').classList.toggle('ruhe', $('hint').textContent!.startsWith('Ziehen verschiebt'));
}

function waehle(w: Werkzeug | null) {
  werkzeug = werkzeug === w ? null : w;
  zug = plan = ecke = vorlage = null;
  if (werkzeug) zeigeInfo(null);
  flaeche.classList.toggle('build', !!werkzeug);
  zeigeWerkzeug();
  hinweis();
}

function zeigeInfo(g: Gebaeude | null) {
  gewaehlt = g;
  $('info').hidden = !g;
  if (!g || !f) return;
  $('it').textContent = GEBAEUDE[g.typ].name;
  $('iz').textContent = f.zustand(g);
  $('id').textContent = beschreibung(g.typ, f.id);
  $('iw').hidden = g.typ === 'kapsel';
  zeigeWahl(g, f);
}

/** Einstellungen der gewählten Maschine: Bauteil, Ware, Richtung der Station oder Probenschicht. */
function zeigeWahl(g: Gebaeude, f: Fabrik) {
  const waren: Ware[] = [...(Object.keys(PLANETEN[f.id].waren) as Ware[]), ...TEIL_IDS];
  const auswahl: Zutat[] = g.typ === 'teilewerk' ? TEIL_IDS : g.typ === 'filter' || (g.typ === 'station' && g.rolle === 'aus') ? waren : g.typ === 'bohrer' && f.schaechte[g.schacht!] >= ROHRE ? PROBEN_IDS : [];
  const jetzt = g.wahl ?? (g.typ === 'bohrer' ? 'probe3' : undefined);
  const rollen: [string, string, boolean][] = g.typ === 'station' ? [['ein', 'Verschickt', g.rolle === 'ein'], ['aus', 'Empfängt', g.rolle === 'aus']]
    : g.typ === 'kapsel' && f.w.gluthalten ? [['fest', 'Lava erstarrt', !f.glut], ['glut', 'Lava bleibt flüssig', f.glut]] : [];
  const titel = g.typ === 'teilewerk' ? `Stellt her: ${TEILE[g.wahl as TeilId].name}` : auswahl.length ? `${g.typ === 'filter' ? 'Lässt durch' : g.typ === 'station' ? 'Empfängt' : 'Holt'}: ${postenName(jetzt!, f.id)}` : '';
  $('iwahl').innerHTML = (rollen.length ? `<div class="gruppe">${rollen.map(([w, n, an]) => `<button data-rolle="${w}" aria-pressed="${an}">${n}</button>`).join('')}</div>` : '')
    + (titel ? `<p class="z">${titel}</p><div class="waren">${auswahl.map((w) => `<button data-ware="${w}" aria-pressed="${w === jetzt}" title="${postenName(w, f.id, 1)}" aria-label="${postenName(w, f.id, 1)}" class="${g.typ === 'teilewerk' && !f.teilFrei(w as TeilId) ? 'zu' : ''}"><canvas></canvas></button>`).join('')}</div>` : '')
    + (g.typ === 'teilewerk' ? `<p class="c">Je Stück: ${rezept(g.wahl as TeilId, f.id).map(([w, n]) => `${n} ${postenName(w, f.id, n)}`).join(', ')}</p>` : '');
  if (g.typ === 'frachter' && f.anderer.orte.length > 1) $('iwahl').innerHTML = `<p class="z">Fliegt zum</p><div class="ziele">${f.anderer.orte.map((o) => `<button data-ziel="${o}" aria-pressed="${o === f.frachtZiel(g)}">${planetName(...liesOrt(o)!)}</button>`).join('')}</div>`;
  if (g.typ === 'rampe') $('iwahl').innerHTML = '<button class="laden">Aus dem Lager beladen</button>';
  $('iwahl').querySelector<HTMLButtonElement>('.laden')?.addEventListener('click', () => { f.belade(g); zeigeInfo(g); tafeln(f); });
  for (const b of $('iwahl').querySelectorAll<HTMLButtonElement>('[data-ziel]')) b.onclick = () => { g.ziel = b.dataset.ziel; zeigeInfo(g); };
  for (const b of $('iwahl').querySelectorAll<HTMLButtonElement>('[data-ware]')) {
    malePosten(b.querySelector('canvas')!, b.dataset.ware as Ware, f.id);
    b.onclick = () => { f.stelleUm(g, b.dataset.ware as Ware); zeigeInfo(g); };
  }
  for (const b of $('iwahl').querySelectorAll<HTMLButtonElement>('[data-rolle]')) b.onclick = () => {
    if (g.typ === 'kapsel') f.glut = b.dataset.rolle === 'glut';
    else f.stelleUm(g, g.wahl, b.dataset.rolle as Rolle);
    zeigeInfo(g);
  };
}

function zeigeForschung(offen: boolean) {
  if (offen && sterne.offen) sterne.zeige(false);
  if (offen && kernOffen) zeigeKern(false);
  if (offen && werkzeug) waehle(werkzeug);
  if (offen) schliesseTafeln();
  blick.zeige(offen);
}

function zeigeSterne(offen: boolean) {
  if (offen) { zeigeForschung(false); if (kernOffen) zeigeKern(false); if (werkzeug) waehle(werkzeug); }
  delete $('neu').dataset.sicher;
  $('neu').textContent = 'Ganz neu anfangen';
  if (offen) schliesseTafeln();
  sterne.zeige(offen);
}

function zeigeStatistik(offen: boolean) {
  if (offen) { schliesseTafeln(); if (kernOffen) zeigeKern(false); }
  statistik.zeige(offen);
  $('stat').setAttribute('aria-pressed', String(offen));
}
function zeigeAuftraege(offen: boolean) {
  if (offen) { schliesseTafeln(); if (kernOffen) zeigeKern(false); }
  auftraege.zeige(offen);
  $('auftrag').setAttribute('aria-pressed', String(offen));
}
/** Blendet alles außer der Landschaft aus. */
function schalteSicht(frei = !document.body.classList.contains('frei')) {
  document.body.classList.toggle('frei', frei);
  hinweis(frei ? 'Freie Sicht. U oder Esc holt die Bedienung zurück.' : undefined);
}
function zeigeTasten(offen: boolean) {
  if (offen) { schliesseTafeln(); if (kernOffen) zeigeKern(false); }
  $('tasten').hidden = !offen;
  $('hilfe').setAttribute('aria-pressed', String(offen));
}
/** Schließt Statistik und Tastenübersicht. Liefert, ob etwas offen war. */
function schliesseTafeln(): boolean {
  const offen = statistik.offen || auftraege.offen || !$('tasten').hidden;
  if (statistik.offen) zeigeStatistik(false);
  if (auftraege.offen) zeigeAuftraege(false);
  if (!$('tasten').hidden) zeigeTasten(false);
  return offen;
}
function schalteTempo() {
  schnell = (schnell % 3) + 1;
  $('tempo').textContent = `${schnell}×`;
  $('tempo').setAttribute('aria-pressed', String(schnell > 1));
}
function schalteTon() { ton.schalte(); $('ton').classList.toggle('aus', !ton.an); }

let meldungBis = 0;
const meldungen: [string, string][] = [];
/** Kurze Meldung oben in der Mitte. Mehrere kommen nacheinander. */
function melde(titel: string, text: string) { meldungen.push([titel, text]); }
function zeigeMeldung() {
  if (performance.now() < meldungBis) return;
  const m = meldungen.shift();
  $('meldung').hidden = !m;
  if (!m) return;
  meldungBis = performance.now() + 5000;
  $('mt').textContent = m[0];
  $('mx').textContent = m[1];
}

function zeigeKern(offen: boolean) {
  kernOffen = offen;
  if (offen) { werkzeug = null; waehle(null); zeigeInfo(null); schliesseTafeln(); }
  for (const id of ['store', 'port', 'goal', 'power', 'leiste', 'ziel', 'labor', 'knoepfe']) $(id).hidden = offen;
  $('kern').hidden = $('back').hidden = !offen;
  hinweis();
}

function tafeln(f: Fabrik) {
  const [barren, stoff] = $('inv').querySelectorAll('b');
  barren.textContent = String(f.lager.barren);
  stoff.textContent = String(f.lager.stoff);
  for (const li of $('extra').querySelectorAll<HTMLElement>('li')) {
    const n = f.lager[li.dataset.w as Posten];
    li.hidden = !n;
    li.querySelector('b')!.textContent = String(n);
  }
  const amKern = f.fertigeSchaechte, offen = Math.max(0, ...f.schaechte.filter((t) => t < ROHRE));
  const mehrere = amKern > 0 && f.w.schaechte > 1;
  $('gnum').textContent = mehrere ? `${amKern} / ${f.w.schaechte}` : `${f.tiefe} / ${ROHRE}`;
  $('gtext').textContent = mehrere ? 'Schächte am Kern' : 'Rohre bis zum Kern';
  $('ring').setAttribute('stroke-dasharray', `${((offen || f.tiefe) / ROHRE) * 100} 100`);
  baueLeiste(f);
  const lauf = f.forscht && finde(f.id, f.forscht.key);
  $('ltext').textContent = lauf ? `${klar(lauf.f.name)}: ${Math.floor(f.forscht!.t * 100)} %` : 'Forschung';
  $('lbalken').style.width = `${(f.forscht?.t ?? 0) * 100}%`;
  blick.takt();
  sterne.takt();
  statistik.takt();
  const meldeteSich = f.auftragNr > 0;
  auftraege.takt();
  if (!meldeteSich && f.auftragNr) melde('Die Raumstation meldet sich', 'Sie tauscht Waren aus deinem Lager gegen seltene Teile und fremde Metalle. Mit O siehst du ihre Aufträge.');
  $('zieltext').textContent = naechstesZiel(f);
  werkzeuge.forEach((w, i) => {
    if (istTyp(w)) $('bar').children[i].classList.toggle('arm', !f.reicht(f.kosten(w)));
  });
  const s = f.strom, p = PLANETEN[f.id], ohne = f.ohneNetz.length;
  const zeilen: [string, number | undefined][] = [['Windräder', s.je.wind], ['Solarfelder', s.je.solar], [p.eigenName, s.je[p.eigen]], ['Tiefenkraftwerke', s.je.kraft], ['Methankraftwerke', s.je.methan], ['Fusionsreaktoren', s.je.fusion], ['Magmakraftwerke', s.je.magma], ['Solarteiche', s.je.solarteich], ['Wärmerohre', s.je.waermerohr], ['Andere Planeten', s.je.funk]];
  $('power').innerHTML = `<h2>Strom</h2>${f.unwetter > 0 ? `<div>${WETTER[f.id].name}: ${WETTER[f.id].text}</div>` : ''}${zeilen.filter(([, n]) => n !== undefined).map(([n, w]) => `<div>${n} <b>${zahl(w!)} MW</b></div>`).join('')}
    <div class="sum">Erzeugt <b>${zahl(s.angebot)} MW</b></div><div class="${s.bedarf && s.anteil < 0.995 ? 'knapp' : ''}">Gebraucht <b>${zahl(s.bedarf)} MW</b></div>${f.ladungMax ? `<div>Akkus <b>${Math.round((f.ladung / f.ladungMax) * 100)} %</b></div>` : ''}${ohne ? `<div class="knapp">Ohne Strommast <b>${ohne}</b></div>` : ''}`;
  // Ist links kein Platz für beides, geht die gewählte Maschine vor.
  $('power').style.visibility = gewaehlt && $('info').getBoundingClientRect().bottom > $('power').getBoundingClientRect().top - 8 ? 'hidden' : '';
  if (gewaehlt) $('iz').textContent = f.zustand(gewaehlt);
  if (werkzeug === 'tunnel' && !hinweisBis) hinweis();
  if (hinweisBis && performance.now() > hinweisBis) { hinweisBis = 0; hinweis(); }
}

function sichere() {
  if (reise && !speichere(reise)) $('fuss').textContent = 'Dieser Browser erlaubt kein Speichern. Dein Stand geht beim Schließen verloren.';
}

// ---------- Maus ----------
type Ort = [number, number];
let druck: { x: number; y: number; knopf: number; weg: number } | null = null;
/** Letztes Feld und selbst gezogene Felder, solange ein Band gezogen wird. */
let zug: Ort | null = null;

const feldBei = (p: Ort): Ort => { const [x, y] = kamera.welt(...p); return [Math.floor(x), Math.floor(y)]; };
/** Große Gebäude sitzen mittig unter der Maus. */
const bauFeld = (p: Ort): Ort => {
  const [x, y] = kamera.welt(...p), s = istTyp(werkzeug) && GEBAEUDE[werkzeug].groesse === 2 ? 0.5 : 0;
  return [Math.floor(x - s), Math.floor(y - s)];
};

function baue(typ: Typ, [x, y]: Ort) {
  const grund = f!.hindernis(typ, x, y);
  if (grund) { hinweis(grund); ton.spiele('fehler'); return false; }
  const vorher = f!.gesammelt, m = f!.meteor, g = f!.baue(typ, x, y, richtung)!;
  if (f!.gesammelt > vorher && m) meldeFund(m);
  if (vorlage?.typ === typ) stelleEin(g, vorlage);
  gebaut([g]);
  return true;
}
const stelleEin = (g: Gebaeude, t: Pick<Gebaeude, 'wahl' | 'rolle' | 'ziel'>) => { if (t.wahl) g.wahl = t.wahl; if (t.rolle && g.typ !== 'tunnel') g.rolle = t.rolle; if (t.ziel) g.ziel = t.ziel; };
function gebaut(neu: Gebaeude[]) {
  for (const g of neu) ansicht.staube(g.x, g.y, GEBAEUDE[g.typ].groesse, g.typ === 'band' ? undefined : g);
  ton.spiele(neu.every((g) => g.typ === 'band') ? 'band' : 'bau');
  // Ein in einem Zug gezogenes Band ist ein einziger Schritt.
  if (zug && getan.length && zugNeu.size) getan[getan.length - 1].teile.push(...neu);
  else merke({ bau: true, teile: neu });
}
function meldeFund(m: Meteor) { melde('Meteorit eingesammelt', `Neu im Lager: ${m.menge} ${postenName(m.posten, f!.id, m.menge)}.`); ton.spiele('fund'); }

// ---------- Rückgängig und Pipette ----------
interface Schritt { bau: boolean; teile: Gebaeude[]; /** Übermalte Bodenfelder und was vorher dort lag. */ boden?: [number, number, Belag | undefined][] }
/** Die letzten Bau- und Abrissschritte auf diesem Planeten. */
const getan: Schritt[] = [];
function merke(s: Schritt) { getan.push(s); if (getan.length > 60) getan.shift(); }
function macheRueckgaengig() {
  const s = getan.pop();
  if (!s || !f) { hinweis('Es gibt nichts rückgängig zu machen.'); return; }
  if (s.boden) {
    for (const [x, y, alt] of s.boden.reverse()) if (alt) f.belege(x, y, alt); else f.raeumeBelag(x, y);
    ton.spiele('abriss');
    return;
  }
  if (s.bau) {
    for (const g of s.teile) if (f.reisseAb(g)) { ansicht.staube(g.x, g.y, GEBAEUDE[g.typ].groesse); if (g === gewaehlt) zeigeInfo(null); }
    ton.spiele('abriss');
    return;
  }
  for (const alt of s.teile) {
    const grund = f.hindernis(alt.typ, alt.x, alt.y);
    if (grund) { hinweis(grund); ton.spiele('fehler'); continue; }
    const g = f.baue(alt.typ, alt.x, alt.y, alt.richtung)!;
    stelleEin(g, alt);
    if (alt.typ === 'tunnel') g.rolle = alt.rolle;
    // Ein älterer Schritt kann noch auf das abgerissene Gebäude zeigen.
    for (const t of getan) t.teile = t.teile.map((q) => (q === alt ? g : q));
    ansicht.staube(g.x, g.y, GEBAEUDE[g.typ].groesse, g);
  }
  ton.spiele('bau');
}
/** Einstellungen, die das nächste Gebäude desselben Typs übernimmt. */
let vorlage: Gebaeude | null = null;
function nimmAuf(g: Gebaeude | undefined) {
  if (!g || !f || !f.verfuegbar(g.typ)) return;
  const i = GRUPPEN.findIndex(([, w], k) => k === gruppe && w.includes(g.typ));
  if (i < 0) waehleGruppe(GRUPPEN.findIndex(([, w]) => w.includes(g.typ)));
  if (werkzeug !== g.typ) waehle(g.typ);
  vorlage = g;
  richtung = g.richtung;
  ton.spiele('klick');
}

function reisseAb(g: Gebaeude | undefined) {
  if (!g || !f) return;
  if (g.typ === 'kapsel') hinweis('Die Landekapsel bleibt stehen.');
  else {
    f.reisseAb(g);
    ansicht.staube(g.x, g.y, GEBAEUDE[g.typ].groesse);
    ton.spiele('abriss');
    merke({ bau: false, teile: [g] });
    if (g === gewaehlt) zeigeInfo(null);
  }
}

// ---------- Baupläne ----------
const rahmen = ([a, b]: Ort, [c, d]: Ort): [number, number, number, number] => [Math.min(a, c), Math.min(b, d), Math.abs(a - c) + 1, Math.abs(b - d) + 1];
/** Kopiert alles, was ganz im Rahmen steht. Kapsel und Kernbohrer bleiben, wo sie sind. */
function kopiere(f: Fabrik, [x, y, b, h]: [number, number, number, number]): Planteil[] {
  return f.gebaeude.filter((g) => {
    const s = GEBAEUDE[g.typ].groesse;
    return g.typ !== 'kapsel' && g.typ !== 'bohrer' && g.x >= x && g.y >= y && g.x + s <= x + b && g.y + s <= y + h;
  }).map((g) => ({ typ: g.typ, x: g.x - x, y: g.y - y, richtung: g.richtung, wahl: g.wahl, rolle: g.rolle, ziel: g.ziel }));
}
const planKosten = (teile: Planteil[]) => teile.reduce((k, t) => { const e = f!.kosten(t.typ); return { barren: k.barren + e.barren, stoff: k.stoff + e.stoff }; }, { barren: 0, stoff: 0 });
/** Stellt den kopierten Teil ganz auf oder gar nicht. */
function setzePlan(f: Fabrik, teile: Planteil[], [x, y]: Ort) {
  const fehlend = f.fehlendes(planKosten(teile));
  const grund = fehlend ? `${fehlend}.` : teile.map((t) => f.hindernis(t.typ, x + t.x, y + t.y)).find(Boolean);
  if (grund) { hinweis(grund); ton.spiele('fehler'); return; }
  const neu: Gebaeude[] = [];
  for (const t of teile) {
    const g = f.baue(t.typ, x + t.x, y + t.y, t.richtung);
    if (g) { g.wahl = t.wahl; g.rolle = t.rolle; g.ziel = t.ziel; neu.push(g); }
  }
  gebaut(neu);
}

/** Letztes gemaltes Bodenfeld, solange die Maus gedrückt ist. */
let pinsel: { ort: Ort; weg: boolean; schritt: Schritt } | null = null;
function maleBoden(ziel: Ort) {
  if (!pinsel || !f || !istBelag(werkzeug)) return;
  const [ax, ay] = pinsel.ort, n = Math.max(Math.abs(ziel[0] - ax), Math.abs(ziel[1] - ay), 1);
  let neu = 0;
  for (let k = 0; k <= n; k++) {
    const x = Math.round(ax + ((ziel[0] - ax) * k) / n), y = Math.round(ay + ((ziel[1] - ay) * k) / n), alt = f.belag.get(feld(x, y));
    if (pinsel.weg ? !alt : alt === werkzeug) continue;
    const grund = pinsel.weg ? (f.raeumeBelag(x, y) ? null : '') : f.belege(x, y, werkzeug);
    if (grund !== null) { if (grund) hinweis(grund); continue; }
    pinsel.schritt.boden!.push([x, y, alt]);
    neu++;
  }
  pinsel.ort = ziel;
  if (neu) { ton.spiele('band'); if (pinsel.schritt.boden!.length === neu) merke(pinsel.schritt); }
}

/** Zieht das Band Feld für Feld weiter. Bestehende Bänder am Weg bleiben, wie sie sind. */
function zieheBand(ziel: Ort) {
  let anfang = true;
  while (zug && (zug[0] !== ziel[0] || zug[1] !== ziel[1])) {
    const dx = ziel[0] - zug[0], dy = ziel[1] - zug[1];
    richtung = Math.abs(dx) >= Math.abs(dy) ? (dx > 0 ? 1 : 3) : dy > 0 ? 2 : 0;
    const hier = f!.bei(...zug);
    if (hier?.typ === 'band' && (zugNeu.has(hier) || (anfang && zugNeu.size === 0 && !f!.vor(hier)))) hier.richtung = richtung;
    anfang = false;
    const n: Ort = [zug[0] + RICHTUNGEN[richtung][0], zug[1] + RICHTUNGEN[richtung][1]];
    const dort = f!.bei(...n);
    if (dort && dort === hier) { zug = n; continue; } // noch auf der Maschine, von der das Band startet
    if (dort) { zug = null; return; } // angekommen: Band oder Maschine
    if (!baue('band', n)) { zug = null; return; }
    zugNeu.add(f!.bei(...n)!);
    zug = n;
  }
}
let zugNeu = new Set<Gebaeude>();

flaeche.addEventListener('pointerdown', (e) => {
  if (!f) return;
  flaeche.setPointerCapture(e.pointerId);
  maus = [e.clientX, e.clientY];
  druck = { x: e.clientX, y: e.clientY, knopf: e.button, weg: 0 };
  if (werkzeug === 'bauplan' && !plan && e.button === 0) ecke = feldBei(maus);
  if (istBelag(werkzeug) && e.button !== 1) { pinsel = { ort: feldBei(maus), weg: e.button === 2, schritt: { bau: true, teile: [], boden: [] } }; maleBoden(feldBei(maus)); return; }
  if (werkzeug === 'band' && e.button === 0) {
    const ort = feldBei(maus), da = f.bei(...ort);
    zugNeu = new Set();
    // Auf einer Maschine angefangen, beginnt das Band direkt neben ihr.
    if (!da && baue('band', ort)) zugNeu.add(f.bei(...ort)!);
    zug = f.bei(...ort) ? ort : null;
  }
});
flaeche.addEventListener('pointermove', (e) => {
  maus = [e.clientX, e.clientY];
  if (!druck || !f) return;
  const dx = e.clientX - druck.x, dy = e.clientY - druck.y;
  druck.x = e.clientX; druck.y = e.clientY; druck.weg += Math.abs(dx) + Math.abs(dy);
  if (pinsel) { maleBoden(feldBei(maus)); return; }
  if (werkzeug === 'band' && druck.knopf === 0) { if (zug) zieheBand(feldBei(maus)); return; }
  if (ecke) return;
  kamera.x -= dx / 48 / kamera.zoom;
  kamera.y -= dy / 48 / kamera.zoom;
  kamera.begrenze();
});
flaeche.addEventListener('pointerup', (e) => {
  const d = druck;
  druck = zug = null;
  if (pinsel) { pinsel = null; return; }
  if (ecke && f) {
    const teile = kopiere(f, rahmen(ecke, feldBei([e.clientX, e.clientY])));
    ecke = null;
    if (teile.length) plan = teile;
    hinweis(teile.length ? undefined : 'In diesem Rahmen steht nichts zum Kopieren.');
    return;
  }
  if (!d || !f || d.weg > 6) return;
  const hier = f.bei(...feldBei([e.clientX, e.clientY]));
  if (werkzeug === 'bauplan') {
    if (d.knopf === 2) { plan = null; hinweis(); }
    else if (d.knopf === 0 && plan) setzePlan(f, plan, feldBei([e.clientX, e.clientY]));
    return;
  }
  if (d.knopf === 2) { if (werkzeug) reisseAb(hier); }
  else if (d.knopf === 1) nimmAuf(hier);
  else if (d.knopf !== 0) return;
  else if (!werkzeug) {
    const fund = hier ? null : f.sammle(...feldBei([e.clientX, e.clientY]));
    if (fund) meldeFund(fund);
    zeigeInfo(hier ?? null);
  }
  else if (werkzeug === 'abriss') reisseAb(hier);
  else if (werkzeug !== 'band' && istTyp(werkzeug)) baue(werkzeug, bauFeld([e.clientX, e.clientY]));
});
flaeche.addEventListener('pointercancel', () => { druck = zug = ecke = pinsel = null; });
flaeche.addEventListener('pointerleave', () => { maus = null; });
flaeche.addEventListener('contextmenu', (e) => e.preventDefault());
flaeche.addEventListener('wheel', (e) => { e.preventDefault(); kamera.zoomeUm(Math.exp(-e.deltaY * 0.0012), e.clientX, e.clientY); }, { passive: false });

// ---------- Tastatur ----------
const tasten = new Set<string>();
addEventListener('keydown', (e) => {
  ton.wecke();
  if (f && (e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'z' && !kernOffen && !blick.offen && !sterne.offen) { e.preventDefault(); macheRueckgaengig(); return; }
  if (!f || e.ctrlKey || e.metaKey || e.altKey) return;
  const t = e.key.toLowerCase();
  tasten.add(t);
  if (t === ' ') {
    e.preventDefault();
    if (e.repeat || !$('sieg').hidden) return;
    pause = !pause;
    $('pause').hidden = !pause;
  } else if (t === 'f') zeigeForschung(!blick.offen);
  else if (t === 'm') zeigeSterne(!sterne.offen);
  else if (t === 'g') schalteTempo();
  else if (t === 't') schalteTon();
  else if (t === 'u') schalteSicht();
  else if (t === 'escape') {
    if (document.body.classList.contains('frei')) { schalteSicht(false); return; }
    if (schliesseTafeln()) return;
    if (blick.offen) { zeigeForschung(false); return; }
    if (sterne.offen) { zeigeSterne(false); return; }
    if (kernOffen) zeigeKern(false);
    else if (werkzeug) waehle(werkzeug);
    zeigeInfo(null);
  } else if (kernOffen || blick.offen || sterne.offen) return;
  else if (t === 'p') zeigeStatistik(!statistik.offen);
  else if (t === 'o') zeigeAuftraege(!auftraege.offen);
  else if (t === 'h') zeigeTasten(!!$('tasten').hidden);
  else if (t === 'c') nimmAuf(maus ? f.bei(...feldBei(maus)) : undefined);
  else if (t === 'q' || t === 'e') waehleGruppe(gruppe + (t === 'e' ? 1 : -1));
  else if (t === 'x') waehle('abriss');
  else if (t >= '1' && t <= '9') { const w = werkzeuge[Number(t) - 1]; if (w && w !== 'abriss') waehle(w); }
  else if (t === 'r') {
    const g = maus && f.bei(...feldBei(maus));
    if (g && DREHBAR.has(g.typ)) g.richtung = ((g.richtung + 1) % 4) as Richtung;
    else richtung = ((richtung + 1) % 4) as Richtung;
  }
});
addEventListener('keyup', (e) => tasten.delete(e.key.toLowerCase()));
addEventListener('blur', () => tasten.clear());
// Knöpfe behalten sonst den Fokus, und die Leertaste würde sie noch einmal drücken.
addEventListener('click', (e) => {
  const knopf = (e.target as HTMLElement).closest('button');
  if (knopf) ton.spiele('klick');
  if (f && e.detail) knopf?.blur();
});
addEventListener('pointerdown', () => ton.wecke(), true);

$('labor').onclick = () => zeigeForschung(true);
$('tempo').onclick = schalteTempo;
$('ton').onclick = schalteTon;
$('ton').classList.toggle('aus', !ton.an);
$('stat').onclick = () => zeigeStatistik(!statistik.offen);
$('stzu').onclick = () => zeigeStatistik(false);
$('auftrag').onclick = () => zeigeAuftraege(!auftraege.offen);
$('azu').onclick = () => zeigeAuftraege(false);
$('hilfe').onclick = () => zeigeTasten(!!$('tasten').hidden);
$('tzu').onclick = () => zeigeTasten(false);
$('fzu').onclick = () => zeigeForschung(false);
$('port').onclick = () => zeigeKern(true);
$('back').onclick = () => zeigeKern(false);
$('ix').onclick = () => zeigeInfo(null);
$('iw').onclick = () => { if (gewaehlt) reisseAb(gewaehlt); };
$('sw').onclick = () => zeigeSterne(true);
$('szu').onclick = () => zeigeSterne(false);
$('neu').onclick = () => {
  const k = $('neu');
  if (!k.dataset.sicher) { k.dataset.sicher = '1'; k.textContent = 'Wirklich? Alle Planeten werden gelöscht.'; return; }
  zeigeSterne(false);
  loescheAlles();
  zeigeAuswahl();
};
$('zusternen').onclick = () => { $('sieg').hidden = true; zeigeSterne(true); };
$('weiter').onclick = () => { $('sieg').hidden = true; };
addEventListener('pagehide', sichere);
document.addEventListener('visibilitychange', () => { if (document.hidden) sichere(); });

function groesse() {
  dpr = Math.min(devicePixelRatio || 1, 2);
  for (const c of [flaeche, kernbild]) { c.width = innerWidth * dpr; c.height = innerHeight * dpr; }
  kamera.begrenze();
  sterne.groesse();
}
addEventListener('resize', groesse);

// ---------- Schleife ----------
function schwenke(dt: number) {
  if (blick.offen || sterne.offen) return;
  const an = (...t: string[]) => t.some((k) => tasten.has(k));
  const x = +an('d', 'arrowright') - +an('a', 'arrowleft'), y = +an('s', 'arrowdown') - +an('w', 'arrowup');
  if (!x && !y) return;
  kamera.x += (x * dt * 13) / kamera.zoom;
  kamera.y += (y * dt * 13) / kamera.zoom;
  kamera.begrenze();
}

/** Steht die Maus auf einem freien Vorkommen, sagt ein kleines Schild, was es ist. */
let tippStand = '';
function zeigeTipp() {
  const t = $('tipp'), [x, y] = maus && f ? feldBei(maus) : [-1, -1], frei = f && maus && !druck && !blick.offen && !sterne.offen && !kernOffen && (!werkzeug || werkzeug === 'mine' || werkzeug === 'grossmine') && !f.bei(x, y);
  const art = frei ? f!.karte.erz(x, y) ?? (f!.seebett(x, y) ? 'erz' : undefined) : undefined;
  t.hidden = !art;
  if (!art || !maus) return;
  if (tippStand !== f!.id + art) {
    tippStand = f!.id + art;
    const b = bodenschatz(f!.id, art);
    t.firstElementChild!.textContent = b.name;
    t.lastElementChild!.textContent = b.text;
  }
  t.style.transform = `translate(${Math.min(maus[0] + 18, innerWidth - 270)}px,${Math.min(maus[1] + 18, innerHeight - 110)}px)`;
}

function zeichne(f: Fabrik, dt: number) {
  // Der laufende Rohrabschnitt zählt anteilig mit, damit der Bohrer sichtbar vorankommt.
  const tiefen = f.schaechte.map((t, i) => {
    const b = f.gebaeude.find((g) => g.schacht === i);
    return Math.min(1, (t + (b?.laeuft ? b.fortschritt * (b.menge ?? 1) : 0)) / ROHRE);
  });
  if (kernOffen) {
    const x = stift(kernbild);
    x.setTransform(dpr, 0, 0, dpr, 0, 0);
    x.clearRect(0, 0, innerWidth, innerHeight);
    maleKern(x, f.id, innerWidth / 2, innerHeight * 0.47, Math.min(innerWidth * 0.42, innerHeight * 0.35), tiefen, uhr, true);
    return;
  }
  const vorschau: Vorschau[] = [];
  if (maus && !druck && istTyp(werkzeug)) {
    const [x, y] = bauFeld(maus);
    vorschau.push({ typ: werkzeug, x, y, richtung, wahl: vorlage?.wahl, frei: f.kannBauen(werkzeug, x, y) });
  } else if (maus && !druck && plan) {
    const [x, y] = feldBei(maus);
    for (const t of plan) vorschau.push({ ...t, x: x + t.x, y: y + t.y, frei: f.kannBauen(t.typ, x + t.x, y + t.y) });
  }
  ansicht.male(stift(flaeche), dpr, {
    uhr, gewaehlt, netz: istTyp(werkzeug) ? MASTEN.has(werkzeug) || f.brauchtNetz(werkzeug) : (!!gewaehlt && MASTEN.has(gewaehlt.typ)) || !!plan, raster: !!werkzeug && werkzeug !== 'abriss', namen: werkzeug === 'mine' || werkzeug === 'grossmine' || (!werkzeug && f.anzahl('mine') < 3), pinsel: istBelag(werkzeug) && maus ? feldBei(maus) : null,
    abriss: (maus && werkzeug === 'abriss' && f.bei(...feldBei(maus))) || null,
    vorschau, auswahl: ecke && maus ? rahmen(ecke, feldBei(maus)) : null,
  });
  if ((bullaugeIn -= dt) < 0) {
    bullaugeIn = 0.1;
    bullauge.fillStyle = '#1b1524';
    bullauge.fillRect(0, 0, 400, 400);
    maleKern(bullauge, f.id, 200, 200, 150, tiefen, uhr);
  }
}

/** Meldet, was auf einem Planeten seit dem letzten Bild fertig wurde. */
function berichte(p: Fabrik, hatteKern: boolean, forschte: string | undefined, tiefe: number) {
  const hier = p === f, wo = hier ? '' : `${p.name}: `;
  const v = forschte && !p.forscht && p.forschung[forschte] ? finde(p.id, forschte)?.f : null;
  if (v) {
    melde(`${wo}Erforscht: ${klar(v.name)}`, v.text.replace('{stoff}', PLANETEN[p.id].waren.stoff));
    ton.spiele('fertig');
    if (hier && gewaehlt) zeigeInfo(gewaehlt);
  }
  if (!p.anderer.kerne) for (const [typ, ab] of Object.entries(AB_TIEFE) as [Typ, number][]) if (tiefe < ab && p.tiefe >= ab) melde(`${wo}Neu: ${GEBAEUDE[typ].name}`, beschreibung(typ, p.id));
  const geschafft = pruefeMeilensteine(p);
  if (geschafft.length) ton.spiele('meilenstein');
  for (const m of geschafft) melde(`${wo}Meilenstein: ${m.name(p.id)}`, `${hier ? 'Neu im Lager' : 'Neu im Lager dort'}: ${paketText(m.paket, p.id)}.`);
  if (hatteKern || p.kernZeit === null) return;
  ton.spiele('kern');
  const bonus = PLANETEN[p.id].bonus;
  if (!hier) { melde(`${wo}Am Kern!`, `Neuer Bonus: ${bonus}.`); return; }
  $('siegtext').textContent = `Dein Schacht reicht bis in den Kern des ${planetName(p.id, p.system, 'en')}. Gebraucht hast du ${Math.round(p.kernZeit / 60)} Minuten. Ab jetzt gilt auf allen Planeten: ${bonus}.${p.anderer.orte.length < 3 ? ' Mit einer Startrampe, unter Transport, fliegst du zum nächsten Planeten.' : ''}`;
  $('sieg').hidden = false;
  zeigeForschung(false);
  if (sterne.offen) zeigeSterne(false);
  sichere();
}

const laufende = (p: Fabrik) => p.gebaeude.reduce((n, g) => n + (g.arbeitet && g.typ !== 'laterne' && g.typ !== 'mast' ? 1 : 0), 0);
let vorher = performance.now(), rest = 0, gemeldet = '';
/** Ein Fehler in einem Bild darf nie das ganze Spiel anhalten. */
function schleife(jetzt: number) {
  requestAnimationFrame(schleife);
  try { takt(jetzt); } catch (e) {
    const text = String((e as Error)?.message ?? e);
    if (text === gemeldet) return;
    gemeldet = text;
    console.error(e);
    if (sterne.offen) zeigeSterne(false);
    melde('Da ging etwas schief', `Das Spiel läuft weiter. Fehler: ${text.slice(0, 120)}`);
  }
}
function takt(jetzt: number) {
  // Nach einer Pause im Hintergrund springt die Zeit nicht.
  const dt = Math.min(0.1, (jetzt - vorher) / 1000);
  vorher = jetzt;
  if (f) {
    schwenke(dt);
    if (!pause) {
      uhr += dt;
      const stand = reise!.fabriken.map((p) => ({ p, kern: p.kernZeit !== null, forscht: p.forscht?.key, tiefe: p.tiefe })), meteor = f.meteor?.t ?? 0;
      for (rest += dt * TEMPO * schnell; rest >= TAKT; rest -= TAKT) reise!.schritt(TAKT);
      for (const v of stand) berichte(v.p, v.kern, v.forscht, v.tiefe);
      if (f.meteor && f.meteor.t >= METEOR.flug && meteor < METEOR.flug && f.meteor.t < METEOR.flug + 1) {
        ton.spiele('einschlag');
        if (!f.gesammelt) melde('Ein Meteorit!', 'Er ist in deiner Nähe eingeschlagen. Klick ihn an, bevor er zerfällt.');
      }
      if ((speichernIn -= dt) < 0) { speichernIn = 10; sichere(); }
    }
    if ((tafelIn -= dt) < 0) { tafelIn = 0.15; tafeln(f); zeigeMeldung(); ton.umgebung(f.id, laufende(f), f.unwetter, pause || document.hidden); }
    sterne.male(uhr, dt);
    if (f && !blick.offen && !sterne.offen) zeichne(f, dt);
    zeigeTipp();
  }
}

groesse();
reise = lade();
// Erst die Bilder, dann das Spiel: sonst müssten Knöpfe, Erze und Karten zweimal gezeichnet werden.
// Als absolute Adresse, weil eine Variable sonst je nach Browser anders aufgelöst wird.
for (const n of ['all', 'schicht0', 'schicht1', 'schicht2', 'schicht3']) document.documentElement.style.setProperty(`--${n}`, `url("${new URL(`bilder/${n}.webp`, document.baseURI).href}")`);
void ladeBilder((q) => { $('ladebalken').style.width = `${q * 100}%`; }).then(() => {
  $('laden').remove();
  if (reise) betrete(reise.aktiv);
  else zeigeAuswahl();
  requestAnimationFrame(schleife);
});
/** Zugriff für die Prüfungen im Browser. */
Object.assign(window, { kernwerk: { get fabrik() { return f; }, get reise() { return reise; }, kamera } });
