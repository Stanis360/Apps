import { Ansicht, Kamera } from './ansicht';
import type { Planteil, Vorschau } from './ansicht';
import { maleKern, malePlanet } from './bilder';
import { GEBAEUDE, PLANETEN, PROBEN_IDS, ROHRE, TEILE, TEIL_IDS, beschreibung, kostenText, postenName, zahl } from './daten';
import type { PlanetId, Posten, Probe, TeilId, Typ, Ware } from './daten';
import { DREHBAR, Fabrik, RICHTUNGEN } from './fabrik';
import type { Gebaeude, Richtung, Rolle } from './fabrik';
import { finde, klar } from './forschung';
import { Forschungsblick, malePosten } from './forschungsblick';
import { maleBand } from './figuren';
import { FIGUREN } from './gebaeudebilder';
import { paketText, pruefeMeilensteine } from './meilensteine';
import { empfange, lade, loesche, speichere, verschicke } from './speicher';
import { naechstesZiel } from './ziele';

const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;
const stift = (c: HTMLCanvasElement) => c.getContext('2d')!;
const ruhig = matchMedia('(prefers-reduced-motion:reduce)').matches;
/** ?tempo=20 beschleunigt das Spiel zum Testen. */
const TEMPO = Math.min(100, Math.max(1, Number(new URLSearchParams(location.search).get('tempo')) || 1));
const TAKT = 1 / 60;

type Werkzeug = Typ | 'abriss' | 'bauplan';
/** Bauleiste in Gruppen. Was noch nicht erforscht ist, fehlt. */
const GRUPPEN: [string, (Typ | 'bauplan')[]][] = [
  ['Rohstoffe', ['band', 'mine', 'schmelze', 'grossmine', 'grossschmelze', 'pumpe', 'lavapumpe', 'lavaschmelze']],
  ['Werke', ['band', 'montage', 'bohrer', 'labor', 'teilewerk']],
  ['Strom', ['wind', 'solar', 'zelle', 'geo', 'kraft', 'akku', 'methan', 'fusion', 'magma']],
  ['Transport', ['band', 'tunnel', 'verteiler', 'filter', 'puffer', 'station', 'frachter', 'bauplan']],
];
const istTyp = (w: Werkzeug | null): w is Typ => !!w && w !== 'abriss' && w !== 'bauplan';
const flaeche = $<HTMLCanvasElement>('c'), kernbild = $<HTMLCanvasElement>('kern'), bullauge = stift($<HTMLCanvasElement>('pc'));
const kamera = new Kamera();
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
let kernOffen = false, pause = false, uhr = 0, dpr = 1;
let hinweisBis = 0, speichernIn = 10, tafelIn = 0, bullaugeIn = 0;

// ---------- Start und Planetenwahl ----------
function zeigeAuswahl() {
  if (f) sichere();
  zeigeForschung(false);
  f = null;
  $('pick').hidden = false;
  $('cards').replaceChildren(...(Object.keys(PLANETEN) as PlanetId[]).map((id) => {
    const p = PLANETEN[id], stand = lade(id);
    const karte = document.createElement('article');
    karte.innerHTML = `<canvas width="840" height="840" aria-hidden="true"></canvas><h2>${p.name}</h2><p>${p.text}</p><button class="los" data-planet="${id}"></button>`;
    malePlanet(karte.querySelector('canvas')!, id);
    const los = karte.querySelector('button')!;
    los.textContent = stand ? `Weiterspielen (${stand.tiefe} von ${ROHRE} Rohren)` : 'Hier landen';
    los.onclick = () => starte(stand ?? new Fabrik(id));
    if (stand) {
      const neu = document.createElement('button');
      neu.className = 'neu';
      neu.textContent = 'Neu anfangen';
      neu.onclick = () => {
        if (neu.dataset.sicher) { loesche(id); starte(new Fabrik(id)); return; }
        neu.dataset.sicher = '1';
        neu.textContent = 'Wirklich? Der alte Stand wird gelöscht.';
      };
      karte.append(neu);
    }
    return karte;
  }));
}

function starte(neu: Fabrik) {
  f = neu;
  const p = PLANETEN[f.id];
  ansicht = new Ansicht(f, kamera, ruhig);
  $('pname').textContent = p.name;
  $('inv').innerHTML = [[p.waren.barren, p.barrenFarbe], [p.waren.stoff, p.stoffFarbe]].map(([n, c]) => `<li><i class="s" style="background:${c}"></i>${n}<b></b></li>`).join('');
  $('extra').innerHTML = [...PROBEN_IDS, ...TEIL_IDS].map((w) => `<li data-w="${w}" title="${postenName(w, neu.id)}"><canvas></canvas><b></b></li>`).join('');
  for (const li of $('extra').querySelectorAll('li')) malePosten(li.querySelector('canvas')!, li.dataset.w as Ware, f.id);
  const anderer = lade(anderePlanet(f.id));
  f.anderer = { kern: !!anderer && anderer.kernZeit !== null, ueberschuss: anderer?.ueberschuss ?? 0 };
  gruppe = 0;
  werkzeug = plan = null;
  leistenStand = '';
  kamera.zoom = Math.min(1.5, innerWidth / 30 / 48);
  [kamera.x, kamera.y] = [f.karte.kapsel[0] + (f.id === 'eis' ? -3 : 4), f.karte.kapsel[1] + 2];
  kamera.begrenze();
  pause = false;
  $('pause').hidden = true;
  waehle(null);
  zeigeKern(false);
  $('pick').hidden = true;
  tafeln(f);
  const fracht = empfange(f);
  if (fracht.barren || fracht.stoff) melde('Fracht ist da', `Dein ${PLANETEN[anderePlanet(f.id)].name} schickt ${fracht.barren} Barren und ${fracht.stoff} ${PLANETEN[anderePlanet(f.id)].waren.stoff}.`);
}
const anderePlanet = (id: PlanetId): PlanetId => (id === 'eis' ? 'lava' : 'eis');

/** Baut die Leiste neu, sobald sich Gruppe, Forschung oder Preise ändern. */
function baueLeiste(f: Fabrik) {
  const stand = `${f.id} ${gruppe} ${Object.keys(f.forschung).length} ${f.w.kosten}`;
  if (stand === leistenStand) return;
  leistenStand = stand;
  $('gruppen').replaceChildren(...GRUPPEN.map(([name], i) => {
    const k = document.createElement('button');
    k.textContent = name;
    k.setAttribute('aria-pressed', String(i === gruppe));
    k.onclick = () => waehleGruppe(i);
    return k;
  }));
  werkzeuge = [...GRUPPEN[gruppe][1].filter((w) => (w === 'bauplan' ? f.w.bauplan : f.verfuegbar(w))), 'abriss'];
  $('bar').replaceChildren(...werkzeuge.map((w, i) => {
    const knopf = document.createElement('button');
    knopf.onclick = () => waehle(w);
    knopf.dataset.typ = w;
    if (!istTyp(w)) {
      const bild = w === 'abriss' ? 'M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5' : 'M8 8V4h12v12h-4M4 8h12v12H4zM8 12h4M8 16h4';
      knopf.className = 'zeichen';
      knopf.innerHTML = `<kbd>${w === 'abriss' ? 'X' : i + 1}</kbd><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${bild}"/></svg><span>${w === 'abriss' ? 'Abreißen' : 'Kopieren'}</span><small>gratis</small>`;
      return knopf;
    }
    const d = GEBAEUDE[w], k = f.kosten(w);
    knopf.title = `${beschreibung(w, f.id)} Kosten: ${kostenText(k, f.id)}`;
    knopf.innerHTML = `<kbd>${i + 1}</kbd><canvas width="116" height="104"></canvas><span>${d.name.replace(/(Brennstoff|Erdwärme|Tiefen|Drohnen|Raum|Zwischen|Methan|Fusions|Magma|Groß|Lava)(?=[a-zß]{5})/, '$1\u00ad')}</span><small>${k.stoff ? `${k.barren} + ${k.stoff}` : k.barren}</small>`;
    const x = stift(knopf.querySelector('canvas')!), hoch = w === 'bohrer' || w === 'frachter', z = w === 'wind' ? 42 : hoch ? 34 : d.groesse === 2 ? 38 : 58;
    x.translate(58 - (z * d.groesse) / 2, w === 'wind' ? 54 : hoch ? 32 : w === 'band' || w === 'tunnel' ? 26 : d.groesse === 2 ? 22 : 34);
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
    : werkzeug === 'tunnel' ? `Setzt den ${maus && f!.tunnelRolle(...feldBei(maus), richtung) === 'aus' ? 'Ausgang' : 'Eingang'}. R dreht, Rechtsklick reißt ab, Esc beendet.`
    : werkzeug === 'filter' ? 'Die gewählte Ware geht in Pfeilrichtung. R dreht, Klick danach stellt die Ware ein.'
    : werkzeug === 'band' ? 'Mit gedrückter Maus ziehen. R dreht, Rechtsklick reißt ab, Esc beendet.'
    : werkzeug ? `${GEBAEUDE[werkzeug].name}: Linksklick baut, Rechtsklick reißt ab, Esc beendet.`
    : 'Ziehen verschiebt die Karte, Mausrad zoomt, Leertaste macht Pause. Klick auf ein Gebäude zeigt, was es tut.');
}

function waehle(w: Werkzeug | null) {
  werkzeug = werkzeug === w ? null : w;
  zug = plan = ecke = null;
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
  const auswahl: (Ware | Probe)[] = g.typ === 'teilewerk' ? TEIL_IDS : g.typ === 'filter' || (g.typ === 'station' && g.rolle === 'aus') ? waren : g.typ === 'bohrer' && f.schaechte[g.schacht!] >= ROHRE ? PROBEN_IDS : [];
  const jetzt = g.wahl ?? (g.typ === 'bohrer' ? 'probe3' : undefined);
  const rollen: [string, string, boolean][] = g.typ === 'station' ? [['ein', 'Verschickt', g.rolle === 'ein'], ['aus', 'Empfängt', g.rolle === 'aus']]
    : g.typ === 'kapsel' && f.w.gluthalten ? [['fest', 'Lava erstarrt', !f.glut], ['glut', 'Lava bleibt flüssig', f.glut]] : [];
  const titel = g.typ === 'teilewerk' ? `Stellt her: ${TEILE[g.wahl as TeilId].name}` : auswahl.length ? `${g.typ === 'filter' ? 'Lässt durch' : g.typ === 'station' ? 'Empfängt' : 'Holt'}: ${postenName(jetzt!, f.id)}` : '';
  $('iwahl').innerHTML = (rollen.length ? `<div class="gruppe">${rollen.map(([w, n, an]) => `<button data-rolle="${w}" aria-pressed="${an}">${n}</button>`).join('')}</div>` : '')
    + (titel ? `<p class="z">${titel}</p><div class="waren">${auswahl.map((w) => `<button data-ware="${w}" aria-pressed="${w === jetzt}" title="${postenName(w, f.id, 1)}" aria-label="${postenName(w, f.id, 1)}" class="${g.typ === 'teilewerk' && !f.teilFrei(w as TeilId) ? 'zu' : ''}"><canvas></canvas></button>`).join('')}</div>` : '')
    + (g.typ === 'teilewerk' ? `<p class="c">Je Stück: ${Object.entries(TEILE[g.wahl as TeilId].aus).map(([w, n]) => `${n} ${postenName(w as Ware, f.id, n)}`).join(', ')}</p>` : '');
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
  if (offen && kernOffen) zeigeKern(false);
  if (offen && werkzeug) waehle(werkzeug);
  blick.zeige(offen);
}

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
  if (offen) { werkzeug = null; waehle(null); zeigeInfo(null); }
  for (const id of ['store', 'port', 'goal', 'power', 'leiste', 'ziel', 'labor']) $(id).hidden = offen;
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
  $('zieltext').textContent = naechstesZiel(f);
  werkzeuge.forEach((w, i) => {
    if (istTyp(w)) $('bar').children[i].classList.toggle('arm', !f.reicht(f.kosten(w)));
  });
  const s = f.strom, p = PLANETEN[f.id];
  const zeilen: [string, number | undefined][] = [['Windräder', s.je.wind], ['Solarfelder', s.je.solar], [p.eigenName, s.je[p.eigen]], ['Tiefenkraftwerke', s.je.kraft], ['Methankraftwerke', s.je.methan], ['Fusionsreaktoren', s.je.fusion], ['Magmakraftwerke', s.je.magma], ['Wärmerohre', s.je.waermerohr], [`Vom ${PLANETEN[anderePlanet(f.id)].name}en`, s.je.funk]];
  $('power').innerHTML = `<h2>Strom</h2>${zeilen.filter(([, n]) => n !== undefined).map(([n, w]) => `<div>${n} <b>${zahl(w!)} MW</b></div>`).join('')}
    <div class="sum">Erzeugt <b>${zahl(s.angebot)} MW</b></div><div class="${s.anteil < 0.995 ? 'knapp' : ''}">Gebraucht <b>${zahl(s.bedarf)} MW</b></div>${f.ladungMax ? `<div>Akkus <b>${Math.round((f.ladung / f.ladungMax) * 100)} %</b></div>` : ''}`;
  // Ist links kein Platz für beides, geht die gewählte Maschine vor.
  $('power').style.visibility = gewaehlt && $('info').getBoundingClientRect().bottom > $('power').getBoundingClientRect().top - 8 ? 'hidden' : '';
  if (gewaehlt) $('iz').textContent = f.zustand(gewaehlt);
  if (werkzeug === 'tunnel' && !hinweisBis) hinweis();
  if (hinweisBis && performance.now() > hinweisBis) { hinweisBis = 0; hinweis(); }
}

function sichere() {
  if (f && !speichere(f)) $('fuss').textContent = 'Dieser Browser erlaubt kein Speichern. Dein Stand geht beim Schließen verloren.';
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
  if (grund) hinweis(grund);
  else f!.baue(typ, x, y, richtung);
  return !grund;
}

function reisseAb(g: Gebaeude | undefined) {
  if (!g || !f) return;
  if (g.typ === 'kapsel') hinweis('Die Landekapsel bleibt stehen.');
  else { f.reisseAb(g); if (g === gewaehlt) zeigeInfo(null); }
}

// ---------- Baupläne ----------
const rahmen = ([a, b]: Ort, [c, d]: Ort): [number, number, number, number] => [Math.min(a, c), Math.min(b, d), Math.abs(a - c) + 1, Math.abs(b - d) + 1];
/** Kopiert alles, was ganz im Rahmen steht. Kapsel und Kernbohrer bleiben, wo sie sind. */
function kopiere(f: Fabrik, [x, y, b, h]: [number, number, number, number]): Planteil[] {
  return f.gebaeude.filter((g) => {
    const s = GEBAEUDE[g.typ].groesse;
    return g.typ !== 'kapsel' && g.typ !== 'bohrer' && g.x >= x && g.y >= y && g.x + s <= x + b && g.y + s <= y + h;
  }).map((g) => ({ typ: g.typ, x: g.x - x, y: g.y - y, richtung: g.richtung, wahl: g.wahl, rolle: g.rolle }));
}
const planKosten = (teile: Planteil[]) => teile.reduce((k, t) => { const e = f!.kosten(t.typ); return { barren: k.barren + e.barren, stoff: k.stoff + e.stoff }; }, { barren: 0, stoff: 0 });
/** Stellt den kopierten Teil ganz auf oder gar nicht. */
function setzePlan(f: Fabrik, teile: Planteil[], [x, y]: Ort) {
  const fehlend = f.fehlendes(planKosten(teile));
  const grund = fehlend ? `${fehlend}.` : teile.map((t) => f.hindernis(t.typ, x + t.x, y + t.y)).find(Boolean);
  if (grund) { hinweis(grund); return; }
  for (const t of teile) {
    const g = f.baue(t.typ, x + t.x, y + t.y, t.richtung);
    if (g) { g.wahl = t.wahl; g.rolle = t.rolle; }
  }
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
  if (werkzeug === 'band' && druck.knopf === 0) { if (zug) zieheBand(feldBei(maus)); return; }
  if (ecke) return;
  kamera.x -= dx / 48 / kamera.zoom;
  kamera.y -= dy / 48 / kamera.zoom;
  kamera.begrenze();
});
flaeche.addEventListener('pointerup', (e) => {
  const d = druck;
  druck = zug = null;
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
  else if (d.knopf !== 0) return;
  else if (!werkzeug) zeigeInfo(hier ?? null);
  else if (werkzeug === 'abriss') reisseAb(hier);
  else if (werkzeug !== 'band' && istTyp(werkzeug)) baue(werkzeug, bauFeld([e.clientX, e.clientY]));
});
flaeche.addEventListener('pointercancel', () => { druck = zug = ecke = null; });
flaeche.addEventListener('pointerleave', () => { maus = null; });
flaeche.addEventListener('contextmenu', (e) => e.preventDefault());
flaeche.addEventListener('wheel', (e) => { e.preventDefault(); kamera.zoomeUm(Math.exp(-e.deltaY * 0.0012), e.clientX, e.clientY); }, { passive: false });

// ---------- Tastatur ----------
const tasten = new Set<string>();
addEventListener('keydown', (e) => {
  if (!f || e.ctrlKey || e.metaKey || e.altKey) return;
  const t = e.key.toLowerCase();
  tasten.add(t);
  if (t === ' ') {
    e.preventDefault();
    if (e.repeat || !$('sieg').hidden) return;
    pause = !pause;
    $('pause').hidden = !pause;
  } else if (t === 'f') zeigeForschung(!blick.offen);
  else if (t === 'escape') {
    if (blick.offen) { zeigeForschung(false); return; }
    if (kernOffen) zeigeKern(false);
    else if (werkzeug) waehle(werkzeug);
    zeigeInfo(null);
  } else if (kernOffen || blick.offen) return;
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
addEventListener('click', (e) => { if (f && e.detail) (e.target as HTMLElement).closest('button')?.blur(); });

$('labor').onclick = () => zeigeForschung(true);
$('fzu').onclick = () => zeigeForschung(false);
$('port').onclick = () => zeigeKern(true);
$('back').onclick = () => zeigeKern(false);
$('ix').onclick = () => zeigeInfo(null);
$('iw').onclick = () => { if (gewaehlt) reisseAb(gewaehlt); };
$('sw').onclick = zeigeAuswahl;
$('weiter').onclick = () => { $('sieg').hidden = true; };
addEventListener('pagehide', sichere);
document.addEventListener('visibilitychange', () => { if (document.hidden) sichere(); });

function groesse() {
  dpr = Math.min(devicePixelRatio || 1, 2);
  for (const c of [flaeche, kernbild]) { c.width = innerWidth * dpr; c.height = innerHeight * dpr; }
  kamera.begrenze();
}
addEventListener('resize', groesse);

// ---------- Schleife ----------
function schwenke(dt: number) {
  if (blick.offen) return;
  const an = (...t: string[]) => t.some((k) => tasten.has(k));
  const x = +an('d', 'arrowright') - +an('a', 'arrowleft'), y = +an('s', 'arrowdown') - +an('w', 'arrowup');
  if (!x && !y) return;
  kamera.x += (x * dt * 13) / kamera.zoom;
  kamera.y += (y * dt * 13) / kamera.zoom;
  kamera.begrenze();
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
    x.fillStyle = '#1b1524';
    x.fillRect(0, 0, innerWidth, innerHeight);
    maleKern(x, f.id, innerWidth / 2, innerHeight * 0.47, Math.min(innerWidth * 0.42, innerHeight * 0.35), tiefen, uhr, true);
    return;
  }
  const vorschau: Vorschau[] = [];
  if (maus && !druck && istTyp(werkzeug)) {
    const [x, y] = bauFeld(maus);
    vorschau.push({ typ: werkzeug, x, y, richtung, frei: f.kannBauen(werkzeug, x, y) });
  } else if (maus && !druck && plan) {
    const [x, y] = feldBei(maus);
    for (const t of plan) vorschau.push({ ...t, x: x + t.x, y: y + t.y, frei: f.kannBauen(t.typ, x + t.x, y + t.y) });
  }
  ansicht.male(stift(flaeche), dpr, {
    uhr, gewaehlt, raster: !!werkzeug && werkzeug !== 'abriss',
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

let vorher = performance.now(), rest = 0;
function schleife(jetzt: number) {
  // Nach einer Pause im Hintergrund springt die Zeit nicht.
  const dt = Math.min(0.1, (jetzt - vorher) / 1000);
  vorher = jetzt;
  if (f) {
    schwenke(dt);
    if (!pause) {
      uhr += dt;
      const warSchonDa = f.kernZeit !== null;
      const forschte = f.forscht?.key;
      for (rest += dt * TEMPO; rest >= TAKT; rest -= TAKT) f.schritt(TAKT);
      if (forschte && !f.forscht) {
        const v = finde(f.id, forschte)!.f;
        melde(`Erforscht: ${klar(v.name)}`, v.text.replace('{stoff}', PLANETEN[f.id].waren.stoff));
        if (gewaehlt) zeigeInfo(gewaehlt);
      }
      for (const m of pruefeMeilensteine(f)) melde(`Meilenstein: ${m.name(f.id)}`, `In deinem Lager liegt jetzt: ${paketText(m.paket, f.id)}.`);
      verschicke(f, anderePlanet(f.id));
      if (!warSchonDa && f.kernZeit !== null) {
        $('siegtext').textContent = `Dein Schacht reicht bis in den Kern des ${PLANETEN[f.id].name}en. Gebraucht hast du ${Math.round(f.kernZeit / 60)} Minuten. Jedes Tiefenkraftwerk liefert jetzt ${zahl(f.w.strom.kraft)} MW. Mit weiteren Rohren holt der Bohrer Kernproben für die endlosen Forschungen.`;
        $('sieg').hidden = false;
        zeigeForschung(false);
        sichere();
      }
      if ((speichernIn -= dt) < 0) { speichernIn = 10; sichere(); }
    }
    if ((tafelIn -= dt) < 0) { tafelIn = 0.15; tafeln(f); zeigeMeldung(); }
    if (!blick.offen) zeichne(f, dt);
  }
  requestAnimationFrame(schleife);
}

groesse();
zeigeAuswahl();
requestAnimationFrame(schleife);
/** Zugriff für die Prüfungen im Browser. */
Object.assign(window, { kernwerk: { get fabrik() { return f; }, kamera } });
