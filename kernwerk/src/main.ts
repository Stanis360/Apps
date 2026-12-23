import { maleKern } from './bilder';
import { AB_TIEFE, GEBAEUDE, METALLE, STERNTEILE, WETTER, PLANETEN, PROBEN_IDS, ROHRE, STARTPLANETEN, TEILE, TEIL_IDS, beschreibung, kostenText, planetName, postenName, rezept, zahl } from './daten';
import type { PlanetId, Posten, TeilId, Typ, Ware, Zutat } from './daten';
import { DREHBAR, Fabrik, RICHTUNGEN, bautTeile, istMast } from './fabrik';
import type { Gebaeude, Richtung, Rolle } from './fabrik';
import { ladeEinstellungen, merkeEinstellungen } from './einstellungen';
import { finde, klar } from './forschung';
import { Forschungsblick, malePosten } from './forschungsblick';
import { paketText, pruefeMeilensteine } from './meilensteine';
import { BREITE, HOEHE, MITTE_X, NORD, RADIUS, dX, dreheFeld, um } from './karte';
import { Reise, liesOrt } from './reise';
import { Ansicht } from './welt/ansicht';
import type { Planteil, Vorschau } from './welt/ansicht';
import { Buehne, GUETEN, STILE } from './welt/buehne';
import type { Guete } from './welt/buehne';
import { FERN, Kamera } from './welt/kamera';
import { gebaeudebild, setzeFotostudio } from './welt/fotos';
import { texturenDa } from './welt/texturen';
import { Weltall } from './welt/weltall';
import { Statistikblick } from './statistikblick';
import { ERZARTEN, brocken, erklaere, naechstes } from './erzblick';
import { punkt } from './welt/kugel';
import { Vector3 } from 'three';
import { kunde } from './auftraege';
import { Auftragsblick } from './auftragsblick';
import { probeflug } from './probe';
import { lade, loescheAlles, speichere } from './speicher';
import { Sternenkarte } from './sternenkarte';
import { Ton } from './ton';
import type { Geraeusch } from './ton';
import { Uebersicht } from './uebersicht';
import { naechstesZiel } from './ziele';

const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;
const stift = (c: HTMLCanvasElement) => c.getContext('2d')!;
const ruhig = matchMedia('(prefers-reduced-motion:reduce)').matches;
/** ?tempo=20 beschleunigt das Spiel zum Testen. */
const TEMPO = Math.min(100, Math.max(1, Number(new URLSearchParams(location.search).get('tempo')) || 1));
const TAKT = 1 / 60;
/** ?halt hält die Schleife an. Prüfungen zeichnen dann Bild für Bild mit kernwerk.schritt(ms). */
const HALT = new URLSearchParams(location.search).has('halt');

/** Werkzeuge, die kein Gebäude bauen. */
type Zeichen = 'abriss' | 'bauplan' | 'graben' | 'beton';
type Werkzeug = Typ | Zeichen;
/** Bauleiste in Gruppen. Was noch nicht erforscht ist, fehlt. */
const GRUPPEN: [string, Exclude<Werkzeug, 'abriss'>[]][] = [
  ['Rohstoffe', ['band', 'mine', 'schmelze', 'grossmine', 'grossschmelze', 'pumpe', 'lavapumpe', 'lavaschmelze', 'sandpumpe', 'sonnenofen', 'solepumpe', 'elektrolyse', 'moorpumpe', 'brutkammer', 'kluftbagger', 'prismenschmelze', 'quecksilberpumpe', 'lichtbogen', 'nanopumpe', 'replikator']],
  ['Werke', ['band', 'montage', 'bohrer', 'labor', 'teilewerk', 'taktgeber', 'kuppel', 'laterne']],
  ['Strom', ['wind', 'mast', 'umspannwerk', 'solar', 'zelle', 'geo', 'turm', 'osmose', 'bio', 'resonator', 'blitz', 'plasma', 'kraft', 'akku', 'methan', 'fusion', 'magma', 'solarteich', 'pilzfarm', 'prismenturm', 'sturmturbine', 'nullpunkt']],
  ['Transport', ['band', 'tunnel', 'verteiler', 'filter', 'puffer', 'station', 'frachter', 'rampe', 'bauplan']],
  ['Gelände', ['graben', 'beton']],
  ['Sterne', ['grossmast', 'rohrfabrik', 'schmiede', 'katapult', 'empfaenger', 'antimaterie']],
];
const istTyp = (w: Werkzeug | null): w is Typ => !!w && !(w in ZEICHEN);
const istPinsel = (w: Werkzeug | null): w is 'graben' | 'beton' => w === 'graben' || w === 'beton';
/** Name, Preis und Bild der Werkzeuge ohne Gebäude. */
const ZEICHEN: Record<Zeichen, [string, string, string]> = {
  abriss: ['Abreißen', 'gratis', 'M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5'],
  bauplan: ['Kopieren', 'gratis', 'M8 8V4h12v12h-4M4 8h12v12H4zM8 12h4M8 16h4'],
  graben: ['Berg abtragen', '+1 Gestein', 'M3 20h18M5 16l5-8 3 4 2-3 4 7M14 3l4 4M12.5 6.5c2-3 5-4 8-2.5M18 7l-5.5 5.5'],
  beton: ['Beton legen', '1 Gestein', 'M3 8h18v8H3zM9 8v8M15 8v8M3 20c2-2 4-2 6 0s4 2 6 0 4-2 6 0'],
};
/** Ohne WebGL 2 gibt es kein Bild. Dann sagt die Seite, was zu tun ist. */
if (!document.createElement('canvas').getContext('webgl2')) { $('ohne3d').hidden = false; throw new Error('WebGL 2 fehlt'); }
const flaeche = $<HTMLCanvasElement>('c'), bullauge = stift($<HTMLCanvasElement>('pc'));
const buehne = new Buehne(flaeche), kamera = new Kamera(buehne.kamera), all = new Weltall(buehne);
setzeFotostudio(buehne);
const bildnisse = new Map<PlanetId, HTMLCanvasElement>();
const bildnis = (id: PlanetId) => { let c = bildnisse.get(id); if (!c) bildnisse.set(id, (c = all.bildnis(id))); return c; };
let reise: Reise | null = null;
/** Der Planet, der gerade zu sehen ist. */
let f: Fabrik | null = null;
let ansicht: Ansicht | null = null;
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
  if (neu !== f) betrete(neu, gelandet);
  if (gelandet) melde(`Gelandet: ${neu.name}`, `Deine Ladung liegt im Lager. Die Forschung in Fabrik, Strom und Bohren gilt auch hier.`);
}, () => sichere(), ruhig, bildnis);
const wunsch = ladeEinstellungen(), ton = new Ton(), karte = new Uebersicht($<HTMLCanvasElement>('karte'));
const statistik = new Statistikblick(() => f);
const auftraege = new Auftragsblick(() => f, (a) => {
  if (!f?.liefereAus(a)) return;
  ton.spiele('meilenstein');
  melde('Auftrag erfüllt', `${kunde(a)} holt die Ware ab. In deinem Lager liegt jetzt: ${paketText(a.lohn, f.id)}.`);
});
/** Vom Spieler gewähltes Tempo: 1, 2 oder 3. */
let schnell = 1;
let kernOffen = false, pause = false, uhr = 0;
let hinweisBis = 0, speichernIn = 10, tafelIn = 0, bullaugeIn = 0;

// ---------- Start und Planetenwechsel ----------
/** Läuft gerade ein Probeflug? Das eigene Spiel wartet so lange unverändert. */
let probe = false, eigene: Reise | null = null;
function starteProbe() {
  sichere();
  zeigeEinstellungen(false);
  eigene = reise;
  probe = true;
  reise = probeflug();
  betrete(reise.aktiv, true);
  melde('Probeflug hinter das Sternentor', 'Alles ist erforscht, die Lager sind voll. Mit M wechselst du den Planeten. Zurück zu deinem Spiel geht es in den Einstellungen.');
}
function beendeProbe() {
  probe = false;
  zeigeEinstellungen(false);
  reise = eigene;
  eigene = null;
  all.raeume();
  if (reise) betrete(reise.aktiv); else zeigeAuswahl();
}
/** Beginn einer neuen Reise: Auswahl des ersten Planeten. */
function zeigeAuswahl() {
  f = reise = null;
  $('pick').hidden = false;
  $('cards').replaceChildren(...STARTPLANETEN.map((id) => {
    const p = PLANETEN[id], karte = document.createElement('article');
    karte.innerHTML = `<div class="globus" data-globus="${id}"></div><h2>${p.name}</h2><p>${p.text}</p><button class="los" data-planet="${id}">Hier landen</button>`;
    karte.querySelector('button')!.onclick = () => { reise = new Reise(new Fabrik(id)); betrete(reise.aktiv, true); };
    return karte;
  }));
}

/** Blickpunkt zu Beginn, dorthin führt auch Taste H. */
let heim: Ort = [MITTE_X, 14];
/** Zeigt einen Planeten der Reise. Die anderen laufen im Hintergrund weiter. */
function betrete(neu: Fabrik, landung = false) {
  reise!.aktiv = f = neu;
  const p = PLANETEN[f.id];
  ansicht?.dispose();
  ansicht = new Ansicht(f, kamera, buehne, ruhig);
  ansicht.bebe = (n) => { if (!ruhig) kamera.bebe(n); };
  ansicht.klang = (n, x, y) => ton.spiele(n as Geraeusch, Math.min(1, Math.hypot(dX(x, kamera.x), y - kamera.y) / (kamera.d + 25)));
  ton.betrete(f.id);
  traege = -3;
  $('pname').textContent = f.name;
  $('inv').innerHTML = [[p.waren.barren, p.barrenFarbe], [p.waren.stoff, p.stoffFarbe]].map(([n, c]) => `<li><i class="s" style="background:${c}"></i>${n}<b></b></li>`).join('');
  $('extra').innerHTML = ['gestein' as const, ...PROBEN_IDS, ...METALLE, ...TEIL_IDS].map((w) => `<li data-w="${w}" title="${postenName(w, neu.id)}"><canvas></canvas><b></b></li>`).join('');
  for (const li of $('extra').querySelectorAll('li')) malePosten(li.querySelector('canvas')!, li.dataset.w as Zutat, f.id);
  gruppe = 0;
  getan.length = 0;
  werkzeug = plan = null;
  leistenStand = '';
  // Der Anfang der Fabrik liegt vom Lager aus auf der Seite mit dem nächsten Erz.
  const [ex] = dreheFeld(f.id, 12, 17, 6, f.system);
  heim = [f.karte.kapsel[0] + (ex < f.karte.kapsel[0] ? -2.5 : 4), f.karte.kapsel[1] + 1.5];
  kamera.springe({ x: heim[0], y: heim[1], d: 24, gier: 0.32, neig: 0.92 });
  if (landung && !ruhig) {
    // Aus der Umlaufbahn hinunter, während die Kapsel aufsetzt.
    ansicht.landung = 4.6;
    kamera.springe({ x: heim[0] - 16, y: heim[1] + 6, d: 88, gier: -0.9, neig: 0.34 });
    Object.assign(kamera.ziel, { x: heim[0], y: heim[1], d: 24, gier: 0.32, neig: 0.92 });
    ton.spiele('start');
  }
  pause = false;
  $('pause').hidden = true;
  waehle(null);
  zeigeInfo(null);
  zeigeKern(false);
  $('pick').hidden = true;
  baueLegende(f);
  tafeln(f);
  sichere();
}

/** Baut die Leiste neu, sobald sich Gruppe, Forschung oder Preise ändern. */
function baueLeiste(f: Fabrik) {
  const stand = `${f.id} ${gruppe} ${Object.keys(f.forschung).length} ${f.w.kosten} ${GRUPPEN[gruppe][1].filter((w) => istTyp(w) && f.verfuegbar(w)).length}`;
  if (stand === leistenStand) return;
  leistenStand = stand;
  $('gruppen').replaceChildren(...GRUPPEN.flatMap(([name], i) => {
    if (!gruppeDa(f, i)) return [];
    const k = document.createElement('button');
    k.textContent = name;
    k.setAttribute('aria-pressed', String(i === gruppe));
    k.onclick = () => waehleGruppe(i);
    return [k];
  }));
  werkzeuge = [...GRUPPEN[gruppe][1].filter((w) => (w === 'bauplan' ? f.w.bauplan : istPinsel(w) || f.verfuegbar(w))), 'abriss'];
  $('bar').replaceChildren(...werkzeuge.map((w, i) => {
    const knopf = document.createElement('button');
    knopf.onclick = () => waehle(w);
    knopf.dataset.typ = w;
    if (!istTyp(w)) {
      const [name, preis, bild] = ZEICHEN[w];
      knopf.className = 'zeichen';
      knopf.innerHTML = `<kbd>${w === 'abriss' ? 'X' : i + 1}</kbd><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${bild}"/></svg><span>${name}</span><small>${preis}</small>`;
      return knopf;
    }
    const d = GEBAEUDE[w], k = f.kosten(w);
    knopf.title = `${beschreibung(w, f.id)} Kosten: ${kostenText(k, f.id)}`;
    knopf.innerHTML = `<kbd>${i + 1}</kbd><canvas width="152" height="136"></canvas><span>${d.name.replace(/(Umspann|Brennstoff|Erdwärme|Tiefen|Drohnen|Raum|Zwischen|Methan|Fusions|Magma|Groß|Lava|Elektrolyse|Osmose|Resona|Moor|Brut|Leuchtpilz|Kluft|Prismen|Quecksilber|Lichtbogen|Sturm|Plasma|Nano|Repli|Nullpunkt|Rohr|Sternen|Sonnen|Antimaterie|Bio|Blitz)(?=[a-zß]{4})/, '$1\u00ad')}</span><small>${k.stoff ? `${k.barren} + ${k.stoff}` : k.barren}</small>`;
    stift(knopf.querySelector('canvas')!).drawImage(gebaeudebild(w, f.id), 8, 0, 136, 136);
    return knopf;
  }));
  zeigeWerkzeug();
}
/** Eine Gruppe erscheint, sobald es etwas darin zu bauen gibt. */
const gruppeDa = (f: Fabrik, i: number) => GRUPPEN[i][1].some((w) => !istTyp(w) || f.verfuegbar(w));
function waehleGruppe(i: number) {
  if (!f) return;
  const schritt = i < gruppe ? -1 : 1;
  gruppe = (i + GRUPPEN.length) % GRUPPEN.length;
  while (!gruppeDa(f, gruppe)) gruppe = (gruppe + schritt + GRUPPEN.length) % GRUPPEN.length;
  if (werkzeug) waehle(werkzeug);
  tafeln(f);
}
const zeigeWerkzeug = () => [...$('bar').children].forEach((k, i) => k.setAttribute('aria-pressed', String(werkzeuge[i] === werkzeug)));

// ---------- Hinweise und Tafeln ----------
function hinweis(text?: string) {
  if (text) { hinweisBis = performance.now() + 3500; ton.spiele('fehler'); }
  // Wer schon baut, braucht den Hinweis zur Steuerung nicht mehr.
  $('hint').hidden = !text && !werkzeug && !kernOffen && (f?.gebaeude.length ?? 0) > 14;
  $('hint').textContent = text ?? (kernOffen ? `Ein Schacht bis zum Kern braucht ${ROHRE} Bohrrohre. Je tiefer, desto mehr Strom liefert das Tiefenkraftwerk.`
    : werkzeug === 'abriss' ? 'Klick auf ein Gebäude reißt es ab. Esc beendet.'
    : werkzeug === 'bauplan' ? (plan ? `Klick setzt ${plan.length} Gebäude (${kostenText(planKosten(plan), f!.id)}). Rechtsklick wählt neu aus.` : 'Zieh mit gedrückter Maus einen Rahmen um den Teil, den du kopieren willst.')
    : werkzeug === 'graben' ? 'Zieh über einen Berg, um ihn abzutragen. Jedes Feld bringt 1 Gestein.'
    : werkzeug === 'beton' ? `Zieh über ${PLANETEN[f!.id].weg}, um festen Boden zu schaffen. Jedes Feld kostet 1 Gestein.`
    : werkzeug === 'tunnel' ? `Setzt den ${maus && f!.tunnelRolle(...(feldBei(maus) ?? [0, 0]), richtung) === 'aus' ? 'Ausgang' : 'Eingang'}. R dreht, Rechtsklick reißt ab, Esc beendet.`
    : istTyp(werkzeug) && istMast({ typ: werkzeug }) ? 'Der Kreis zeigt, wie weit der Mast Strom aufnimmt und verteilt. Berührt er einen anderen Kreis, teilen sich beide ihren Strom.'
    : werkzeug === 'mine' || werkzeug === 'grossmine' ? `Setz die ${GEBAEUDE[werkzeug].name} auf ein Vorkommen. Die Schilder zeigen dir, was wo liegt.`
    : werkzeug === 'taktgeber' ? 'Setz ihn direkt neben Maschinen. Zwei an derselben Maschine verdoppeln ihr Tempo.'
    : werkzeug === 'filter' ? 'Die gewählte Ware geht in Pfeilrichtung. R dreht, Klick danach stellt die Ware ein.'
    : werkzeug === 'band' ? 'Mit gedrückter Maus ziehen. R dreht, Rechtsklick reißt ab, Esc beendet.'
    : werkzeug ? `${GEBAEUDE[werkzeug].name}: Linksklick baut, Rechtsklick reißt ab, Esc beendet.`
    : 'Ziehen verschiebt, rechte Maustaste dreht, Mausrad zoomt bis zum ganzen Planeten. Klick auf ein Gebäude zeigt, was es tut.');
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
  // Die Teile der Sternenhülle tauchen erst hinter dem Sternentor auf.
  const teile = f.hinterDemTor ? TEIL_IDS : TEIL_IDS.filter((t) => !STERNTEILE.includes(t));
  const waren: Ware[] = [...(Object.keys(PLANETEN[f.id].waren) as Ware[]), ...teile];
  const auswahl: Zutat[] = bautTeile(g.typ) ? teile : g.typ === 'filter' || (g.typ === 'station' && g.rolle === 'aus') ? waren : g.typ === 'bohrer' && f.schaechte[g.schacht!] >= ROHRE ? PROBEN_IDS : [];
  const jetzt = g.wahl ?? (g.typ === 'bohrer' ? 'probe3' : undefined);
  const rollen: [string, string, boolean][] = g.typ === 'station' ? [['ein', 'Verschickt', g.rolle === 'ein'], ['aus', 'Empfängt', g.rolle === 'aus']]
    : g.typ === 'kapsel' && f.w.gluthalten ? [['fest', 'Lava erstarrt', !f.glut], ['glut', 'Lava bleibt flüssig', f.glut]] : [];
  const titel = bautTeile(g.typ) ? `Stellt her: ${TEILE[g.wahl as TeilId].name}` : auswahl.length ? `${g.typ === 'filter' ? 'Lässt durch' : g.typ === 'station' ? 'Empfängt' : 'Holt'}: ${postenName(jetzt!, f.id)}` : '';
  $('iwahl').innerHTML = (rollen.length ? `<div class="gruppe">${rollen.map(([w, n, an]) => `<button data-rolle="${w}" aria-pressed="${an}">${n}</button>`).join('')}</div>` : '')
    + (titel ? `<p class="z">${titel}</p><div class="waren">${auswahl.map((w) => `<button data-ware="${w}" aria-pressed="${w === jetzt}" title="${postenName(w, f.id, 1)}" aria-label="${postenName(w, f.id, 1)}" class="${bautTeile(g.typ) && !f.teilFrei(w as TeilId) ? 'zu' : ''}"><canvas></canvas></button>`).join('')}</div>` : '')
    + (bautTeile(g.typ) ? `<p class="c">Je Stück: ${rezept(g.wahl as TeilId, f.id).map(([w, n]) => `${n} ${postenName(w, f.id, n)}`).join(', ')}</p>` : '');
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
  $('neu').textContent = probe ? 'Probeflug beenden' : 'Ganz neu anfangen';
  if (offen) schliesseTafeln();
  sterne.zeige(offen);
}

function zeigeStatistik(offen: boolean) {
  if (offen) { schliesseTafeln(); if (kernOffen) zeigeKern(false); }
  statistik.zeige(offen);
}
function zeigeAuftraege(offen: boolean) {
  if (offen) { schliesseTafeln(); if (kernOffen) zeigeKern(false); }
  auftraege.zeige(offen);
}
function zeigeTasten(offen: boolean) {
  if (offen) { schliesseTafeln(); if (kernOffen) zeigeKern(false); }
  $('tasten').hidden = !offen;
}
/** Schließt Statistik, Tastenübersicht und Einstellungen. Liefert, ob etwas offen war. */
function schliesseTafeln(): boolean {
  const offen = statistik.offen || auftraege.offen || !$('tasten').hidden || !$('wahl').hidden;
  if (statistik.offen) statistik.zeige(false);
  if (auftraege.offen) auftraege.zeige(false);
  $('tasten').hidden = $('wahl').hidden = true;
  return offen;
}
function schalteTempo() {
  schnell = (schnell % 3) + 1;
  $('kt').firstChild!.textContent = `Tempo ${schnell}× `;
  $('kt').setAttribute('aria-pressed', String(schnell > 1));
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
  if (offen && f) $('kern').innerHTML = PLANETEN[f.id].schichten.map(([n]) => `<span>${n}</span>`).join('');
  if (offen) { werkzeug = null; waehle(null); zeigeInfo(null); schliesseTafeln(); }
  for (const id of ['store', 'port', 'goal', 'karte', 'erze', 'erznamen', 'power', 'leiste', 'ziel', 'labor']) $(id).hidden = offen;
  $('kern').hidden = $('back').hidden = !offen;
  hinweis();
}

/** Große Mengen kurz: 12.300 wird zu 12,3 Tsd. */
const menge = (n: number) => (n < 1e4 ? String(n) : n < 1e6 ? `${zahl(Math.floor(n / 100) / 10)} Tsd` : `${zahl(Math.floor(n / 1e5) / 10)} Mio`);

function tafeln(f: Fabrik) {
  const [barren, stoff] = $('inv').querySelectorAll('b');
  barren.textContent = menge(f.lager.barren);
  stoff.textContent = menge(f.lager.stoff);
  for (const li of $('extra').querySelectorAll<HTMLElement>('li')) {
    const n = f.lager[li.dataset.w as Posten];
    li.hidden = !n;
    li.querySelector('b')!.textContent = menge(n);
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
  auftraege.takt();
  $('zieltext').textContent = naechstesZiel(f);
  karte.male(f, kamera);
  ton.takt(Math.min(1, f.gebaeude.length / 120), f.sturm);
  werkzeuge.forEach((w, i) => {
    if (istTyp(w)) $('bar').children[i].classList.toggle('arm', !f.reicht(f.kosten(w)));
  });
  const s = f.strom, p = PLANETEN[f.id], ohne = f.ohneNetz.length;
  const zeilen: [string, number | undefined][] = [['Windräder', s.je.wind], ['Solarfelder', s.je.solar], [p.eigenName, s.je[p.eigen]], ['Tiefenkraftwerke', s.je.kraft], ['Methankraftwerke', s.je.methan], ['Fusionsreaktoren', s.je.fusion], ['Magmakraftwerke', s.je.magma], ['Solarteiche', s.je.solarteich], ['Leuchtpilzfarmen', s.je.pilzfarm], ['Prismentürme', s.je.prismenturm], ['Sturmturbinen', s.je.sturmturbine], ['Nullpunktreaktoren', s.je.nullpunkt], ['Sternenempfänger', s.je.empfaenger], ['Antimateriereaktoren', s.je.antimaterie], ['Wärmerohre', s.je.waermerohr], ['Andere Planeten', s.je.funk]];
  $('power').innerHTML = `<h2>Strom</h2>${f.sturm > 0 ? (f.id === 'sturm' ? '<div class="gut">Gewitter: Blitze liefern Strom</div>' : f.id === 'wueste' ? '<div class="knapp">Sandsturm: weniger Sonne</div>' : `<div class="gut">${WETTER[f.id]!.name}: ${WETTER[f.id]!.text}</div>`) : ''}${f.resonanz > 0.5 ? '<div class="gut">Resonanzwelle: alles läuft schneller</div>' : ''}${zeilen.filter(([, n]) => n !== undefined).map(([n, w]) => `<div>${n} <b>${zahl(w!)} MW</b></div>`).join('')}
    <div class="sum">Erzeugt <b>${zahl(s.angebot)} MW</b></div><div class="${s.bedarf && s.anteil < 0.995 ? 'knapp' : ''}">Gebraucht <b>${zahl(s.bedarf)} MW</b></div>${f.ladungMax ? `<div>Akkus <b>${Math.round((f.ladung / f.ladungMax) * 100)} %</b></div>` : ''}${ohne ? `<div class="knapp">Ohne Strommast <b>${ohne}</b></div>` : ''}`;
  // Ist links kein Platz für beides, geht die gewählte Maschine vor.
  $('power').style.visibility = gewaehlt && $('info').getBoundingClientRect().bottom > $('power').getBoundingClientRect().top - 8 ? 'hidden' : '';
  if (gewaehlt) $('iz').textContent = f.zustand(gewaehlt);
  if (werkzeug === 'tunnel' && !hinweisBis) hinweis();
  if (hinweisBis && performance.now() > hinweisBis) { hinweisBis = 0; hinweis(); }
}

function sichere() {
  // Der Probeflug wird nie gespeichert, sonst überschriebe er das eigene Spiel.
  if (reise && !probe && !speichere(reise)) $('fuss').textContent = 'Dieser Browser erlaubt kein Speichern. Dein Stand geht beim Schließen verloren.';
}

// ---------- Maus ----------
type Ort = [number, number];
let druck: { x: number; y: number; knopf: number; weg: number } | null = null;
/** Letztes Feld und selbst gezogene Felder, solange ein Band gezogen wird. */
let zug: Ort | null = null;

/** Feld unter der Maus oder null, wenn sie ins All zeigt. dach: Auch ein getroffenes Dach zählt zum Haus. */
const feldBei = (p: Ort, dach = false): Ort | null => { const w = kamera.welt(...p, dach); return w && [um(Math.floor(w[0])), Math.floor(w[1])]; };
const beiMaus = (p: Ort): Gebaeude | undefined => { const o = feldBei(p, true); return o ? f!.bei(...o) : undefined; };
/** Große Gebäude sitzen mittig unter der Maus. */
const bauFeld = (p: Ort): Ort | null => {
  const w = kamera.welt(...p), s = istTyp(werkzeug) ? (GEBAEUDE[werkzeug].groesse - 1) / 2 : 0;
  return w && [um(Math.floor(w[0] - s)), Math.floor(w[1] - s)];
};

function baue(typ: Typ, [x, y]: Ort) {
  const grund = f!.hindernis(typ, x, y);
  if (grund) { hinweis(grund); return false; }
  const g = f!.baue(typ, x, y, richtung)!;
  if (vorlage?.typ === typ) stelleEin(g, vorlage);
  gebaut([g]);
  return true;
}
const stelleEin = (g: Gebaeude, t: Pick<Gebaeude, 'wahl' | 'rolle' | 'ziel'>) => { if (t.wahl) g.wahl = t.wahl; if (t.rolle && g.typ !== 'tunnel') g.rolle = t.rolle; if (t.ziel) g.ziel = t.ziel; };
/** Ein in einem Zug gezogenes Band ist ein einziger Schritt. */
function gebaut(neu: Gebaeude[]) { if (zug && getan.length && zugNeu.size) getan[getan.length - 1].teile.push(...neu); else merke({ bau: true, teile: neu }); }

// ---------- Rückgängig und Pipette ----------
interface Schritt { bau: boolean; teile: Gebaeude[] }
/** Die letzten Bau- und Abrissschritte auf diesem Planeten. */
const getan: Schritt[] = [];
function merke(s: Schritt) { getan.push(s); if (getan.length > 60) getan.shift(); }
function macheRueckgaengig() {
  const s = getan.pop();
  if (!s || !f) { hinweis('Es gibt nichts rückgängig zu machen.'); return; }
  if (s.bau) { for (const g of s.teile) if (f.gebaeude.includes(g)) { f.reisseAb(g); if (g === gewaehlt) zeigeInfo(null); } return; }
  for (const alt of s.teile) {
    const grund = f.hindernis(alt.typ, alt.x, alt.y);
    if (grund) { hinweis(grund); continue; }
    const g = f.baue(alt.typ, alt.x, alt.y, alt.richtung)!;
    stelleEin(g, alt);
    if (alt.typ === 'tunnel') g.rolle = alt.rolle;
    // Ein älterer Schritt kann noch auf das abgerissene Gebäude zeigen.
    for (const t of getan) t.teile = t.teile.map((q) => (q === alt ? g : q));
  }
}
/** Einstellungen, die das nächste Gebäude desselben Typs übernimmt. */
let vorlage: Gebaeude | null = null;
function nimmAuf(g: Gebaeude | undefined) {
  if (!g || !f || !f.verfuegbar(g.typ)) return;
  if (!GRUPPEN[gruppe][1].includes(g.typ)) waehleGruppe(GRUPPEN.findIndex(([, w]) => w.includes(g.typ)));
  if (werkzeug !== g.typ) waehle(g.typ);
  vorlage = g;
  richtung = g.richtung;
  ton.spiele('klick');
}

function reisseAb(g: Gebaeude | undefined) {
  if (!g || !f) return;
  if (g.typ === 'kapsel') hinweis('Die Landekapsel bleibt stehen.');
  else { f.reisseAb(g); merke({ bau: false, teile: [g] }); if (g === gewaehlt) zeigeInfo(null); }
}

// ---------- Baupläne ----------
const rahmen = ([a, b]: Ort, [c, d]: Ort): [number, number, number, number] => { const w = dX(c, a); return [um(Math.min(a, a + w)), Math.min(b, d), Math.abs(w) + 1, Math.abs(b - d) + 1]; };
/** Kopiert alles, was ganz im Rahmen steht. Kapsel und Kernbohrer bleiben, wo sie sind. */
function kopiere(f: Fabrik, [x, y, b, h]: [number, number, number, number]): Planteil[] {
  return f.gebaeude.filter((g) => {
    const s = GEBAEUDE[g.typ].groesse;
    return g.typ !== 'kapsel' && g.typ !== 'bohrer' && um(g.x - x) + s <= b && g.y >= y && g.y + s <= y + h;
  }).map((g) => ({ typ: g.typ, x: um(g.x - x), y: g.y - y, richtung: g.richtung, wahl: g.wahl, rolle: g.rolle, ziel: g.ziel }));
}
const planKosten = (teile: Planteil[]) => teile.reduce((k, t) => { const e = f!.kosten(t.typ); return { barren: k.barren + e.barren, stoff: k.stoff + e.stoff }; }, { barren: 0, stoff: 0 });
/** Stellt den kopierten Teil ganz auf oder gar nicht. */
function setzePlan(f: Fabrik, teile: Planteil[], [x, y]: Ort) {
  const fehlend = f.fehlendes(planKosten(teile));
  const grund = fehlend ? `${fehlend}.` : teile.map((t) => f.hindernis(t.typ, x + t.x, y + t.y)).find(Boolean);
  if (grund) { hinweis(grund); return; }
  const neu: Gebaeude[] = [];
  for (const t of teile) {
    const g = f.baue(t.typ, x + t.x, y + t.y, t.richtung);
    if (g) { g.wahl = t.wahl; g.rolle = t.rolle; g.ziel = t.ziel; neu.push(g); }
  }
  gebaut(neu);
}

/** Zieht das Band Feld für Feld weiter. Bestehende Bänder am Weg bleiben, wie sie sind. */
function zieheBand(ziel: Ort | null) {
  if (!ziel) return;
  let anfang = true;
  while (zug && (zug[0] !== ziel[0] || zug[1] !== ziel[1])) {
    const dx = dX(ziel[0], zug[0]), dy = ziel[1] - zug[1];
    richtung = Math.abs(dx) >= Math.abs(dy) ? (dx > 0 ? 1 : 3) : dy > 0 ? 2 : 0;
    const hier = f!.bei(...zug);
    if (hier?.typ === 'band' && (zugNeu.has(hier) || (anfang && zugNeu.size === 0 && !f!.vor(hier)))) hier.richtung = richtung;
    anfang = false;
    const n: Ort = [um(zug[0] + RICHTUNGEN[richtung][0]), zug[1] + RICHTUNGEN[richtung][1]];
    const dort = f!.bei(...n);
    if (dort && dort === hier) { zug = n; continue; } // noch auf der Maschine, von der das Band startet
    if (dort) { zug = null; return; } // angekommen: Band oder Maschine
    if (!baue('band', n)) { zug = null; return; }
    zugNeu.add(f!.bei(...n)!);
    zug = n;
  }
}
let zugNeu = new Set<Gebaeude>();

/** Trägt ab oder betoniert unter der Maus, 3 x 3 Felder auf einmal. */
function pinsle(p: Ort) {
  const o = feldBei(p);
  if (!o || !f || !istPinsel(werkzeug)) return;
  const { felder, grund } = f.baueUm(werkzeug, ...o);
  if (felder.length) { ansicht!.umgebaut(felder, werkzeug); tafelIn = 0; }
  else if (grund && druck && druck.weg < 2) hinweis(grund);
}
/** Klick ohne Werkzeug: erst Funde, dann Gebäude. */
function schaueAn(p: Ort) {
  const o = feldBei(p);
  if (!o || !f) { zeigeInfo(null); return; }
  const nah = (a: number, b: number, r: number) => Math.hypot(dX(o[0] + 0.5, a), o[1] + 0.5 - b) < r;
  const m = f.meteore.find((m) => nah(m.x + 0.5, m.y + 0.5, 1.3)), nr = f.karte.wracks.findIndex(([a, b], i) => !f!.geborgen.includes(i) && nah(a + 1, b + 1, 1.9));
  const fund = beiMaus(p) ? null : m ? f.sammleMeteor(m) : nr >= 0 ? f.birgWrack(nr) : null;
  if (!fund) { zeigeInfo(beiMaus(p) ?? null); return; }
  const [x, y] = m ? [m.x + 0.5, m.y + 0.5] : [f.karte.wracks[nr][0] + 1, f.karte.wracks[nr][1] + 1];
  ansicht!.gefunden(x, y);
  melde(m ? 'Meteorit eingesammelt' : `Wrack geborgen: ${f.geborgen.length} von ${f.karte.wracks.length}`, `In deinem Lager liegt jetzt: ${paketText(fund, f.id)}.`);
  tafelIn = 0;
}

/** Finger auf dem Bildschirm: Zwei zoomen, drehen und neigen. */
const finger = new Map<number, Ort>();
let zwei: { d: number; w: number; y: number } | null = null;
flaeche.addEventListener('pointerdown', (e) => {
  if (!f) return;
  flaeche.setPointerCapture(e.pointerId);
  finger.set(e.pointerId, [e.clientX, e.clientY]);
  if (finger.size > 1) { druck = zug = ecke = zwei = null; return; }
  maus = [e.clientX, e.clientY];
  druck = { x: e.clientX, y: e.clientY, knopf: e.button, weg: 0 };
  if (e.button !== 0) return;
  if (istPinsel(werkzeug)) pinsle(maus);
  if (werkzeug === 'bauplan' && !plan) ecke = feldBei(maus);
  if (werkzeug === 'band') {
    const ort = feldBei(maus);
    zugNeu = new Set();
    if (!ort) return;
    // Auf einer Maschine angefangen, beginnt das Band direkt neben ihr.
    if (!f.bei(...ort) && baue('band', ort)) zugNeu.add(f.bei(...ort)!);
    zug = f.bei(...ort) ? ort : null;
  }
});
flaeche.addEventListener('pointermove', (e) => {
  if (finger.has(e.pointerId)) finger.set(e.pointerId, [e.clientX, e.clientY]);
  if (finger.size === 2) {
    const [p, q] = [...finger.values()], n = { d: Math.hypot(p[0] - q[0], p[1] - q[1]), w: Math.atan2(q[1] - p[1], q[0] - p[0]), y: (p[1] + q[1]) / 2 };
    if (zwei) { kamera.ziel.d *= zwei.d / n.d; kamera.drehe(Math.atan2(Math.sin(n.w - zwei.w), Math.cos(n.w - zwei.w)), (n.y - zwei.y) * 0.004); }
    zwei = n;
    return;
  }
  maus = [e.clientX, e.clientY];
  if (!druck || !f) return;
  const dx = e.clientX - druck.x, dy = e.clientY - druck.y;
  druck.x = e.clientX; druck.y = e.clientY; druck.weg += Math.abs(dx) + Math.abs(dy);
  if (druck.knopf !== 0) { if (druck.weg > 6) kamera.drehe(-dx * 0.006, dy * 0.005); return; }
  if (werkzeug === 'band') { if (zug) zieheBand(feldBei(maus)); return; }
  if (istPinsel(werkzeug)) { pinsle(maus); return; }
  if (!ecke) kamera.schiebe(dx, dy);
});
flaeche.addEventListener('pointerup', (e) => {
  const d = druck, hierher: Ort = [e.clientX, e.clientY];
  finger.delete(e.pointerId);
  druck = zug = zwei = null;
  if (e.pointerType === 'touch') maus = null;
  if (ecke && f) {
    const ende = feldBei(hierher), teile = ende ? kopiere(f, rahmen(ecke, ende)) : [];
    ecke = null;
    if (teile.length) plan = teile;
    hinweis(teile.length ? undefined : 'In diesem Rahmen steht nichts zum Kopieren.');
    return;
  }
  if (!d || !f || d.weg > 6) return;
  const ort = feldBei(hierher);
  if (werkzeug === 'bauplan') {
    if (d.knopf === 2) { plan = null; hinweis(); }
    else if (d.knopf === 0 && plan && ort) setzePlan(f, plan, ort);
    return;
  }
  if (d.knopf === 2) {
    if (werkzeug === 'beton' && ort) { if (f.brichBetonAuf(...ort)) ansicht!.umgebaut([ort]); }
    else if (werkzeug) reisseAb(beiMaus(hierher));
  } else if (d.knopf === 1) nimmAuf(beiMaus(hierher));
  else if (d.knopf !== 0) return;
  else if (!werkzeug) schaueAn(hierher);
  else if (werkzeug === 'abriss') { const g = beiMaus(hierher); if (g) reisseAb(g); else if (ort && f.brichBetonAuf(...ort)) ansicht!.umgebaut([ort]); }
  else if (werkzeug !== 'band' && istTyp(werkzeug)) { const b = bauFeld(hierher); if (b) baue(werkzeug, b); }
});
flaeche.addEventListener('pointercancel', (e) => { finger.delete(e.pointerId); druck = zug = ecke = zwei = null; });
flaeche.addEventListener('pointerleave', () => { maus = null; });
flaeche.addEventListener('contextmenu', (e) => e.preventDefault());
flaeche.addEventListener('wheel', (e) => { e.preventDefault(); kamera.zoomeUm(Math.exp(-e.deltaY * 0.0012), e.clientX, e.clientY); }, { passive: false });

// ---------- Tastatur ----------
const tasten = new Set<string>();
addEventListener('keydown', (e) => {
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
  else if (t === 't') { wunsch.ton = wunsch.musik = !(wunsch.ton || wunsch.musik); wendeAn(); melde(wunsch.ton ? 'Ton an' : 'Ton aus', 'Taste T schaltet Geräusche und Musik um.'); }
  else if (t === 'o') zeigeEinstellungen(!!$('wahl').hidden);
  else if (t === 'u' && !blick.offen && !sterne.offen) zeigeFoto(!document.body.classList.contains('foto'));
  else if (t === 'escape') {
    if (document.body.classList.contains('foto')) { zeigeFoto(false); return; }
    if (schliesseTafeln()) return;
    if (blick.offen) { zeigeForschung(false); return; }
    if (sterne.offen) { zeigeSterne(false); return; }
    if (kernOffen) zeigeKern(false);
    else if (werkzeug) waehle(werkzeug);
    zeigeInfo(null);
  } else if (kernOffen || blick.offen || sterne.offen) return;
  else if (t === 'q' || t === 'e') waehleGruppe(gruppe + (t === 'e' ? 1 : -1));
  else if (t === 'l') { namenAn = !namenAn; melde(namenAn ? 'Namen der Erze an' : 'Namen der Erze aus', 'Taste L zeigt oder versteckt sie. Beim Setzen einer Bohrmine siehst du sie immer.'); }
  else if (t === 'p') zeigeStatistik(!statistik.offen);
  else if (t === 'j') zeigeAuftraege(!auftraege.offen);
  else if (t === '?') zeigeTasten(!!$('tasten').hidden);
  else if (t === 'c') nimmAuf(maus ? beiMaus(maus) : undefined);
  else if (t === 'x') waehle('abriss');
  else if (t >= '1' && t <= '9') { const w = werkzeuge[Number(t) - 1]; if (w && w !== 'abriss') waehle(w); }
  else if (t === 'r') {
    const g = maus && beiMaus(maus);
    if (g && DREHBAR.has(g.typ)) g.richtung = ((g.richtung + 1) % 4) as Richtung;
    else richtung = ((richtung + 1) % 4) as Richtung;
  } else if (t === 'h') kamera.fliege(...heim, 24);
  else if (t === 'n') zeigePlanet();
});
/** Wechselt zwischen dem ganzen Planeten und der Fabrik. */
function zeigePlanet() { if (kamera.ziel.d > 100) kamera.fliege(kamera.ziel.x, Math.min(40, Math.max(-12, kamera.ziel.y)), 26); else kamera.ziel.d = FERN; }
addEventListener('keyup', (e) => tasten.delete(e.key.toLowerCase()));
addEventListener('blur', () => tasten.clear());
// Knöpfe behalten sonst den Fokus, und die Leertaste würde sie noch einmal drücken.
addEventListener('click', (e) => { if (f && e.detail) (e.target as HTMLElement).closest('button')?.blur(); });

// ---------- Einstellungen, Ton und Foto ----------
function wendeAn() {
  buehne.stil = wunsch.stil;
  const g = wunsch.guete === 'auto' ? autoGuete : wunsch.guete;
  if (buehne.guete !== g) { buehne.guete = g; ansicht?.schatten(); }
  ton.stelle(wunsch.ton, wunsch.musik);
  merkeEinstellungen(wunsch);
}
function zeigeEinstellungen(offen: boolean) {
  if (offen) schliesseTafeln();
  $('wahl').hidden = !offen;
  if (!offen) return;
  const reihe = (name: string, feld: keyof typeof wunsch, werte: [string, string][]) => `<h3>${name}</h3><div class="gruppe">${werte.map(([w, n]) => `<button data-feld="${feld}" data-wert="${w}" aria-pressed="${String(wunsch[feld]) === w}">${n}</button>`).join('')}</div>`;
  $('wahlinhalt').innerHTML = reihe('Stil', 'stil', STILE) + reihe('Qualität', 'guete', [['auto', 'Automatisch'], ...GUETEN]) + reihe('Geräusche', 'ton', [['true', 'An'], ['false', 'Aus']]) + reihe('Musik', 'musik', [['true', 'An'], ['false', 'Aus']])
    + `<h3>Probeflug</h3><p>${probe ? 'Du schaust dich gerade um. Dein eigenes Spiel ist unverändert.' : 'Sieh dir die vier Planeten hinter dem Sternentor sofort an, mit allem erforscht. Dein eigenes Spiel bleibt unverändert.'}</p><button id="probe">${probe ? 'Zurück zu meinem Spiel' : 'Probeflug starten'}</button>`;
  $('probe').onclick = () => { if (probe) beendeProbe(); else starteProbe(); };
  for (const k of $('wahlinhalt').querySelectorAll<HTMLButtonElement>('[data-feld]')) k.onclick = () => {
    const w = k.dataset.wert!;
    Object.assign(wunsch, { [k.dataset.feld!]: w === 'true' ? true : w === 'false' ? false : w });
    if (k.dataset.feld === 'guete') { autoGuete = 'hoch'; traege = -2; }
    wendeAn();
    ton.spiele('klick');
    zeigeEinstellungen(true);
  };
}
/** Blendet alle Tafeln aus, für schöne Bilder. */
function zeigeFoto(an: boolean) {
  if (an) { if (werkzeug) waehle(werkzeug); zeigeInfo(null); schliesseTafeln(); }
  document.body.classList.toggle('foto', an);
}
/** Stufe, wenn die Qualität auf Automatisch steht. Ruckelt das Bild, geht es eine Stufe hinunter. */
let autoGuete: Guete = 'hoch', traege = -3, bilder = 0;
function passeGueteAn(s: number) {
  if (wunsch.guete !== 'auto' || autoGuete === 'niedrig' || HALT || document.hidden || s > 1) return;
  traege += s;
  if (traege < 0) { bilder = 0; return; }
  bilder++;
  if (traege < 2.5) return;
  if (bilder / traege < 34) { autoGuete = autoGuete === 'hoch' ? 'mittel' : 'niedrig'; wendeAn(); traege = -1.5; } else traege = 0;
  bilder = 0;
}
addEventListener('pointerdown', () => ton.wecke());
addEventListener('keydown', () => ton.wecke());
$('probestart').onclick = starteProbe;
$('ko').onclick = () => zeigeEinstellungen(!!$('wahl').hidden);
$('kp').onclick = () => zeigeStatistik(!statistik.offen);
$('stzu').onclick = () => zeigeStatistik(false);
$('ka').onclick = () => zeigeAuftraege(!auftraege.offen);
$('auzu').onclick = () => zeigeAuftraege(false);
$('kh').onclick = () => zeigeTasten(!!$('tasten').hidden);
$('tzu').onclick = () => zeigeTasten(false);
$('kt').onclick = schalteTempo;
$('kr').onclick = macheRueckgaengig;
$('kn').onclick = () => zeigePlanet();
$('ku').onclick = () => zeigeFoto(true);
$('wzu').onclick = () => zeigeEinstellungen(false);
$('karte').onpointerdown = (e) => {
  const reise = (e: PointerEvent) => { const r = $('karte').getBoundingClientRect(); kamera.fliege(((e.clientX - r.left) / r.width) * BREITE, NORD + ((e.clientY - r.top) / r.height) * HOEHE, Math.min(kamera.ziel.d, 60)); };
  $('karte').setPointerCapture(e.pointerId);
  reise(e);
  $('karte').onpointermove = reise;
  $('karte').onpointerup = () => { $('karte').onpointermove = null; };
};

$('labor').onclick = () => zeigeForschung(true);
$('fzu').onclick = () => zeigeForschung(false);
$('port').onclick = () => zeigeKern(true);
$('back').onclick = () => zeigeKern(false);
$('ix').onclick = () => zeigeInfo(null);
$('iw').onclick = () => { if (gewaehlt) reisseAb(gewaehlt); };
$('sw').onclick = () => zeigeSterne(true);
$('szu').onclick = () => zeigeSterne(false);
$('neu').onclick = () => {
  if (probe) { zeigeSterne(false); beendeProbe(); return; }
  const k = $('neu');
  if (!k.dataset.sicher) { k.dataset.sicher = '1'; k.textContent = 'Wirklich? Alle Planeten werden gelöscht.'; return; }
  zeigeSterne(false);
  loescheAlles();
  all.raeume();
  zeigeAuswahl();
};
$('zusternen').onclick = () => { $('sieg').hidden = true; zeigeSterne(true); };
$('weiter').onclick = () => { $('sieg').hidden = true; };
addEventListener('pagehide', sichere);
document.addEventListener('visibilitychange', () => { ton.ruhe(document.hidden); if (document.hidden) sichere(); });

function groesse() {
  buehne.groesse();
  sterne.groesse();
}
addEventListener('resize', groesse);

// ---------- Schleife ----------
function schwenke(dt: number) {
  if (blick.offen || sterne.offen) return;
  const an = (...t: string[]) => t.some((k) => tasten.has(k));
  const x = +an('d', 'arrowright') - +an('a', 'arrowleft'), y = +an('s', 'arrowdown') - +an('w', 'arrowup');
  if (!x && !y) return;
  kamera.schiebe(-x * dt * 640, -y * dt * 640);
}

/** Startbildschirm: Die Planeten schweben hinter der Seite, genau dort, wo die Karten Platz lassen. */
function zeichneAuswahl(t: number) {
  all.beginne(ruhig ? 4 : t);
  for (const p of $('cards').querySelectorAll<HTMLElement>('[data-globus]')) {
    const r = p.getBoundingClientRect();
    all.globus(p.dataset.globus as PlanetId, 1, r.left + r.width / 2, r.top + r.height / 2, Math.min(r.width, r.height) * 0.41, { schnitt: 'keil' });
  }
  all.male();
}
// ---------- Welches Erz ist was? ----------
let namenAn = false, tippText = '';
const besucht = new Set<number>(), schilder = new Map<number, HTMLElement>(), schildOrt = new Vector3();
/** Legende unter der Karte. Ein Klick fliegt zum nächsten Vorkommen dieser Art. */
function baueLegende(f: Fabrik) {
  besucht.clear(); schilder.clear(); $('erznamen').replaceChildren();
  $('erze').replaceChildren(...ERZARTEN.map((art) => {
    const k = document.createElement('button'), { name, zweck } = erklaere(f.id, art);
    k.title = `Zum nächsten Vorkommen fliegen: ${name}`;
    k.innerHTML = `${brocken(f.id, art)}<span><b>${name}</b><small>${zweck}</small></span>`;
    k.onclick = () => {
      let i = naechstes(f, art, kamera.ziel.x, kamera.ziel.y, besucht);
      if (i < 0) { f.karte.vorkommen.forEach((v, n) => { if (v.art === art) besucht.delete(n); }); i = naechstes(f, art, kamera.ziel.x, kamera.ziel.y, besucht); }
      const v = f.karte.vorkommen[i];
      if (!v) return;
      besucht.add(i);
      kamera.fliege(v.x, v.y, Math.min(kamera.ziel.d, 22));
    };
    return k;
  }));
}
/** Schilder über den Vorkommen und der Name unter der Maus. */
function zeigeErz(f: Fabrik, ort: Ort | null) {
  const sichtbar = (namenAn || werkzeug === 'mine' || werkzeug === 'grossmine' || !f.gebaeude.some((g) => g.typ === 'mine')) && kamera.d < 60, kam = kamera.kam;
  f.karte.vorkommen.forEach((v, i) => {
    let s = schilder.get(i), da = false;
    if (sichtbar && Math.abs(dX(v.x, kamera.x)) < 60) {
      punkt(v.x, v.y, 1.3, schildOrt);
      // Nur was diesseits des Horizonts liegt
      da = schildOrt.dot(kam.position) > schildOrt.length() * RADIUS * 1.02;
      if (da) { schildOrt.project(kam); da = Math.abs(schildOrt.x) < 1 && Math.abs(schildOrt.y) < 1 && schildOrt.z < 1; }
    }
    if (!da) { if (s) s.hidden = true; return; }
    if (!s) { s = document.createElement('span'); s.innerHTML = `${brocken(f.id, v.art)}${erklaere(f.id, v.art).name}`; schilder.set(i, s); $('erznamen').append(s); }
    s.hidden = false;
    s.style.transform = `translate(${((schildOrt.x + 1) * innerWidth / 2).toFixed(1)}px, ${((1 - schildOrt.y) * innerHeight / 2).toFixed(1)}px) translate(-50%, -100%)`;
  });
  const zeigt = !druck && (!werkzeug || werkzeug === 'mine' || werkzeug === 'grossmine'), art = zeigt && ort && !f.bei(...ort) && f.erzBei(...ort);
  $('erztipp').hidden = !art;
  if (!art || !ort || !maus) return;
  const { name, zweck } = erklaere(f.id, art), text = `${brocken(f.id, art)}<span><b>${name}</b><small>${zweck}${f.karte.reich(...ort) ? ', doppelt ergiebig' : ''}</small></span>`;
  if (text !== tippText) $('erztipp').innerHTML = tippText = text;
  const rechts = maus[0] > innerWidth - 260;
  $('erztipp').style.transform = `translate(${maus[0] + (rechts ? -16 : 18)}px, ${maus[1] + 20}px)${rechts ? ' translateX(-100%)' : ''}`;
}

function zeichne(f: Fabrik, dt: number) {
  // Der laufende Rohrabschnitt zählt anteilig mit, damit der Bohrer sichtbar vorankommt.
  const tiefen = f.schaechte.map((t, i) => {
    const b = f.gebaeude.find((g) => g.schacht === i);
    return Math.min(1, (t + (b?.laeuft ? b.fortschritt * (b.menge ?? 1) : 0)) / ROHRE);
  });
  if (kernOffen) {
    all.beginne(uhr);
    const orte = all.kern(f, innerWidth / 2, innerHeight * 0.47, Math.min(innerWidth * 0.4, innerHeight * 0.36), tiefen);
    all.male();
    [...$('kern').children].forEach((n, i) => { (n as HTMLElement).style.transform = `translate(${orte[i][0].toFixed(1)}px, ${orte[i][1].toFixed(1)}px) translate(-50%, -50%)`; });
    return;
  }
  const vorschau: Vorschau[] = [];
  if (maus && !druck && istTyp(werkzeug)) {
    const o = bauFeld(maus);
    if (o) vorschau.push({ wahl: vorlage?.wahl, typ: werkzeug, x: o[0], y: o[1], richtung, frei: f.kannBauen(werkzeug, ...o) });
  } else if (maus && !druck && plan) {
    const o = feldBei(maus);
    if (o) for (const t of plan) vorschau.push({ ...t, x: o[0] + t.x, y: o[1] + t.y, frei: f.kannBauen(t.typ, o[0] + t.x, o[1] + t.y) });
  }
  const ziel = maus && feldBei(maus);
  ansicht!.male(dt, {
    uhr, gewaehlt, netz: istTyp(werkzeug) ? istMast({ typ: werkzeug }) || f.brauchtNetz(werkzeug) : (gewaehlt && istMast(gewaehlt)) || !!plan, raster: !!werkzeug && werkzeug !== 'abriss',
    abriss: (maus && werkzeug === 'abriss' && beiMaus(maus)) || null,
    vorschau, auswahl: ecke && ziel ? rahmen(ecke, ziel) : null,
    pinsel: istPinsel(werkzeug) && ziel ? { x: ziel[0], y: ziel[1], frei: [-1, 0, 1].some((i) => [-1, 0, 1].some((j) => !f.umbauHindernis(werkzeug as 'graben' | 'beton', ziel[0] + i, ziel[1] + j))) } : null,
  });
  buehne.male(ansicht!.szene, uhr);
  zeigeErz(f, ziel);
  if ((bullaugeIn -= dt) < 0) {
    bullaugeIn = 0.1;
    bullauge.fillStyle = '#1b1524';
    bullauge.fillRect(0, 0, 400, 400);
    maleKern(bullauge, f.id, 200, 200, 150, tiefen, uhr);
  }
}

/** Meldet, was auf einem Planeten seit dem letzten Bild fertig wurde. */
function berichte(p: Fabrik, hatteKern: boolean, forschte: string | undefined, tiefe: number, auftrag: number) {
  const hier = p === f, wo = hier ? '' : `${p.name}: `;
  const v = forschte && !p.forscht && p.forschung[forschte] ? finde(p.id, forschte)?.f : null;
  if (v) {
    ton.spiele('forschung');
    melde(`${wo}Erforscht: ${klar(v.name)}`, v.text.replace('{stoff}', PLANETEN[p.id].waren.stoff));
    if (hier && gewaehlt) zeigeInfo(gewaehlt);
  }
  if (!p.anderer.kerne) for (const [typ, ab] of Object.entries(AB_TIEFE) as [Typ, number][]) if (tiefe < ab && p.tiefe >= ab) melde(`${wo}Neu: ${GEBAEUDE[typ].name}`, beschreibung(typ, p.id));
  const neu = p.auftraege.at(-1);
  if (hier && neu && neu.nr > auftrag) { ton.spiele('klick'); melde(`Funkspruch: ${kunde(neu)}`, `Braucht ${neu.menge} ${postenName(neu.was, p.id, neu.menge)} und zahlt gut. Alle Aufträge zeigt Taste J.`); }
  for (const m of pruefeMeilensteine(p)) { ton.spiele('meilenstein'); melde(`${wo}Meilenstein: ${m.name(p.id)}`, `${hier ? 'In deinem Lager liegt jetzt' : 'Im Lager dort liegt jetzt'}: ${paketText(m.paket, p.id)}.`); }
  if (hatteKern || p.kernZeit === null) return;
  ton.spiele('kern');
  if (hier) kamera.bebe(1.2);
  const bonus = PLANETEN[p.id].bonus;
  if (!hier) { melde(`${wo}Am Kern!`, `Neuer Bonus: ${bonus}.`); return; }
  $('siegtext').textContent = `Dein Schacht reicht bis in den Kern des ${planetName(p.id, p.system, 'en')}. Gebraucht hast du ${Math.round(p.kernZeit / 60)} Minuten. Ab jetzt gilt auf allen Planeten: ${bonus}.${p.anderer.gelandet < 4 ? ' Mit einer Startrampe, unter Transport, fliegst du zum nächsten Planeten.' : ''}`;
  $('sieg').hidden = false;
  zeigeForschung(false);
  if (sterne.offen) zeigeSterne(false);
  sichere();
}

let vorher = performance.now(), rest = 0;
function schleife(jetzt: number) {
  // Nach einer Pause im Hintergrund springt die Zeit nicht.
  const dt = Math.min(0.1, (jetzt - vorher) / 1000);
  passeGueteAn((jetzt - vorher) / 1000);
  vorher = jetzt;
  if (f) {
    schwenke(dt);
    kamera.schritt(dt, ansicht!.landung > 0 ? 1.15 : 11);
    if (!pause) {
      uhr += dt;
      const stand = reise!.fabriken.map((p) => ({ p, kern: p.kernZeit !== null, forscht: p.forscht?.key, tiefe: p.tiefe, auftrag: p.auftraege.at(-1)?.nr ?? 0 }));
      for (rest += dt * TEMPO * schnell; rest >= TAKT; rest -= TAKT) reise!.schritt(TAKT);
      for (const v of stand) berichte(v.p, v.kern, v.forscht, v.tiefe, v.auftrag);
      if ((speichernIn -= dt) < 0) { speichernIn = 10; sichere(); }
    }
    if ((tafelIn -= dt) < 0) { tafelIn = 0.15; tafeln(f); zeigeMeldung(); }
    if (sterne.offen) sterne.male(all, uhr, dt);
    else if (!blick.offen) zeichne(f, dt);
  } else if (!$('pick').hidden) zeichneAuswahl(jetzt / 1000);
  if (!HALT) requestAnimationFrame(schleife);
}

groesse();
reise = lade();
void texturenDa().then(() => {
  $('laedt').hidden = true;
  wendeAn();
  if (reise) betrete(reise.aktiv);
  else zeigeAuswahl();
  if (!HALT) requestAnimationFrame(schleife);
});
/** Zugriff für die Prüfungen im Browser. */
Object.assign(window, { kernwerk: { get fabrik() { return f; }, get reise() { return reise; }, get ansicht() { return ansicht; }, buehne, kamera, betrete, Fabrik, schritt: (ms: number) => schleife(vorher + ms) } });
