import { Ansicht, Kamera } from './ansicht';
import { maleKern, malePlanet } from './bilder';
import { GEBAEUDE, PLANETEN, ROHRE, beschreibung, kostenText, zahl } from './daten';
import type { PlanetId, Typ } from './daten';
import { Fabrik, RICHTUNGEN } from './fabrik';
import type { Gebaeude, Richtung } from './fabrik';
import { FIGUREN, maleBand } from './figuren';
import { lade, loesche, speichere } from './speicher';
import { naechstesZiel } from './ziele';

const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;
const stift = (c: HTMLCanvasElement) => c.getContext('2d')!;
const ruhig = matchMedia('(prefers-reduced-motion:reduce)').matches;
/** ?tempo=20 beschleunigt das Spiel zum Testen. */
const TEMPO = Math.min(100, Math.max(1, Number(new URLSearchParams(location.search).get('tempo')) || 1));
const TAKT = 1 / 60;

type Werkzeug = Typ | 'abriss';
const flaeche = $<HTMLCanvasElement>('c'), kernbild = $<HTMLCanvasElement>('kern'), bullauge = stift($<HTMLCanvasElement>('pc'));
const kamera = new Kamera();
let f: Fabrik | null = null;
let ansicht: Ansicht;
let werkzeuge: Werkzeug[] = [];
let werkzeug: Werkzeug | null = null;
let richtung: Richtung = 1;
let gewaehlt: Gebaeude | null = null;
let maus: [number, number] | null = null;
let kernOffen = false, pause = false, uhr = 0, dpr = 1;
let hinweisBis = 0, speichernIn = 10, tafelIn = 0, bullaugeIn = 0;

// ---------- Start und Planetenwahl ----------
function zeigeAuswahl() {
  if (f) sichere();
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
  werkzeuge = ['band', 'mine', 'schmelze', 'montage', 'wind', 'solar', p.eigen, 'bohrer', 'kraft', 'abriss'];
  baueLeiste();
  kamera.zoom = Math.min(1.5, innerWidth / 30 / 48);
  [kamera.x, kamera.y] = [f.karte.kapsel[0] + (f.id === 'eis' ? -3 : 4), f.karte.kapsel[1] + 2];
  kamera.begrenze();
  pause = false;
  $('pause').hidden = true;
  waehle(null);
  zeigeKern(false);
  $('pick').hidden = true;
}

function baueLeiste() {
  $('bar').replaceChildren(...werkzeuge.map((w, i) => {
    const knopf = document.createElement('button');
    knopf.onclick = () => waehle(w);
    if (w === 'abriss') {
      knopf.id = 'abriss';
      knopf.innerHTML = '<kbd>X</kbd><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5"/></svg><span>Abreißen</span><small>gratis</small>';
      return knopf;
    }
    const d = GEBAEUDE[w];
    knopf.title = `${beschreibung(w, f!.id)} Kosten: ${kostenText(w, f!.id)}`;
    knopf.innerHTML = `<kbd>${i + 1}</kbd><canvas width="116" height="104"></canvas><span>${d.name.replace(/(Brennstoff|Erdwärme|Tiefen)/, '$1\u00ad')}</span><small>${d.stoff ? `${d.barren} + ${d.stoff}` : d.barren}</small>`;
    const x = stift(knopf.querySelector('canvas')!), z = w === 'wind' ? 42 : w === 'bohrer' ? 34 : d.groesse === 2 ? 38 : 58;
    x.translate(58 - (z * d.groesse) / 2, w === 'wind' ? 54 : w === 'bohrer' ? 32 : w === 'band' ? 26 : d.groesse === 2 ? 22 : 34);
    x.scale(z, z);
    if (w === 'band') maleBand(x, 1, [3], 0.1);
    else FIGUREN[w].male(x, 0.6, 0, f!.id);
    return knopf;
  }));
}

// ---------- Hinweise und Tafeln ----------
function hinweis(text?: string) {
  if (text) hinweisBis = performance.now() + 3500;
  $('hint').textContent = text ?? (kernOffen ? `Ein Schacht bis zum Kern braucht ${ROHRE} Bohrrohre. Je tiefer, desto mehr Strom liefert das Tiefenkraftwerk.`
    : werkzeug === 'abriss' ? 'Klick auf ein Gebäude reißt es ab. Esc beendet.'
    : werkzeug === 'band' ? 'Mit gedrückter Maus ziehen. R dreht, Rechtsklick reißt ab, Esc beendet.'
    : werkzeug ? `${GEBAEUDE[werkzeug].name}: Linksklick baut, Rechtsklick reißt ab, Esc beendet.`
    : 'Ziehen verschiebt die Karte, Mausrad zoomt, Leertaste macht Pause. Klick auf ein Gebäude zeigt, was es tut.');
}

function waehle(w: Werkzeug | null) {
  werkzeug = werkzeug === w ? null : w;
  zug = null;
  if (werkzeug) zeigeInfo(null);
  flaeche.classList.toggle('build', !!werkzeug);
  [...$('bar').children].forEach((k, i) => k.setAttribute('aria-pressed', String(werkzeuge[i] === werkzeug)));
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
}

function zeigeKern(offen: boolean) {
  kernOffen = offen;
  if (offen) { werkzeug = null; waehle(null); zeigeInfo(null); }
  for (const id of ['store', 'port', 'goal', 'power', 'bar', 'ziel']) $(id).hidden = offen;
  $('kern').hidden = $('back').hidden = !offen;
  hinweis();
}

function tafeln(f: Fabrik) {
  const [barren, stoff] = $('inv').querySelectorAll('b');
  barren.textContent = String(f.lager.barren);
  stoff.textContent = String(f.lager.stoff);
  $('gnum').textContent = `${f.tiefe} / ${ROHRE}`;
  $('ring').setAttribute('stroke-dasharray', `${f.anteilTiefe * 100} 100`);
  $('zieltext').textContent = naechstesZiel(f);
  werkzeuge.forEach((w, i) => {
    if (w !== 'abriss') $('bar').children[i].classList.toggle('arm', f.lager.barren < GEBAEUDE[w].barren || f.lager.stoff < GEBAEUDE[w].stoff);
  });
  const s = f.strom, p = PLANETEN[f.id];
  const zeilen: [string, number | undefined][] = [['Windräder', s.je.wind], ['Solarfelder', s.je.solar], [p.eigenName, s.je[p.eigen]], ['Tiefenkraftwerk', s.je.kraft]];
  $('power').innerHTML = `<h2>Strom</h2>${zeilen.filter(([, n]) => n !== undefined).map(([n, w]) => `<div>${n} <b>${zahl(w!)} MW</b></div>`).join('')}
    <div class="sum">Erzeugt <b>${zahl(s.angebot)} MW</b></div><div class="${s.anteil < 0.995 ? 'knapp' : ''}">Gebraucht <b>${zahl(s.bedarf)} MW</b></div>`;
  if (gewaehlt) $('iz').textContent = f.zustand(gewaehlt);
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
  const [x, y] = kamera.welt(...p), s = werkzeug && werkzeug !== 'abriss' && GEBAEUDE[werkzeug].groesse === 2 ? 0.5 : 0;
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
  kamera.x -= dx / 48 / kamera.zoom;
  kamera.y -= dy / 48 / kamera.zoom;
  kamera.begrenze();
});
flaeche.addEventListener('pointerup', (e) => {
  const d = druck;
  druck = zug = null;
  if (!d || !f || d.weg > 6) return;
  const hier = f.bei(...feldBei([e.clientX, e.clientY]));
  if (d.knopf === 2) { if (werkzeug) reisseAb(hier); }
  else if (d.knopf !== 0) return;
  else if (!werkzeug) zeigeInfo(hier ?? null);
  else if (werkzeug === 'abriss') reisseAb(hier);
  else if (werkzeug !== 'band') baue(werkzeug, bauFeld([e.clientX, e.clientY]));
});
flaeche.addEventListener('pointercancel', () => { druck = zug = null; });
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
  } else if (t === 'escape') {
    if (kernOffen) zeigeKern(false);
    else if (werkzeug) waehle(werkzeug);
    zeigeInfo(null);
  } else if (kernOffen) return;
  else if (t === 'x') waehle('abriss');
  else if (t >= '1' && t <= '9') waehle(werkzeuge[Number(t) - 1]);
  else if (t === 'r') {
    const g = maus && f.bei(...feldBei(maus));
    if (g && g.typ === 'band') g.richtung = ((g.richtung + 1) % 4) as Richtung;
    else richtung = ((richtung + 1) % 4) as Richtung;
  }
});
addEventListener('keyup', (e) => tasten.delete(e.key.toLowerCase()));
addEventListener('blur', () => tasten.clear());
// Knöpfe behalten sonst den Fokus, und die Leertaste würde sie noch einmal drücken.
addEventListener('click', (e) => { if (f && e.detail) (e.target as HTMLElement).closest('button')?.blur(); });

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
  const an = (...t: string[]) => t.some((k) => tasten.has(k));
  const x = +an('d', 'arrowright') - +an('a', 'arrowleft'), y = +an('s', 'arrowdown') - +an('w', 'arrowup');
  if (!x && !y) return;
  kamera.x += (x * dt * 13) / kamera.zoom;
  kamera.y += (y * dt * 13) / kamera.zoom;
  kamera.begrenze();
}

function zeichne(f: Fabrik, dt: number) {
  // Der laufende Rohrabschnitt zählt anteilig mit, damit der Bohrer sichtbar vorankommt.
  const bohrer = f.gebaeude.find((g) => g.typ === 'bohrer');
  const tiefe = Math.min(1, (f.tiefe + (bohrer?.laeuft ? bohrer.fortschritt : 0)) / ROHRE);
  if (kernOffen) {
    const x = stift(kernbild);
    x.setTransform(dpr, 0, 0, dpr, 0, 0);
    x.fillStyle = '#1b1524';
    x.fillRect(0, 0, innerWidth, innerHeight);
    maleKern(x, f.id, innerWidth / 2, innerHeight * 0.47, Math.min(innerWidth * 0.42, innerHeight * 0.35), tiefe, uhr, true);
    return;
  }
  const v = maus && !druck && werkzeug && werkzeug !== 'abriss' ? bauFeld(maus) : null;
  ansicht.male(stift(flaeche), dpr, {
    uhr, gewaehlt, raster: !!werkzeug && werkzeug !== 'abriss',
    abriss: (maus && werkzeug === 'abriss' && f.bei(...feldBei(maus))) || null,
    vorschau: v && { typ: werkzeug as Typ, x: v[0], y: v[1], richtung, frei: f.kannBauen(werkzeug as Typ, v[0], v[1]) },
  });
  if ((bullaugeIn -= dt) < 0) {
    bullaugeIn = 0.1;
    bullauge.fillStyle = '#1b1524';
    bullauge.fillRect(0, 0, 400, 400);
    maleKern(bullauge, f.id, 200, 200, 150, tiefe, uhr);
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
      for (rest += dt * TEMPO; rest >= TAKT; rest -= TAKT) f.schritt(TAKT);
      if (!warSchonDa && f.kernZeit !== null) {
        $('siegtext').textContent = `Dein Schacht reicht bis in den Kern des ${PLANETEN[f.id].name}en. Gebraucht hast du ${Math.round(f.kernZeit / 60)} Minuten. Jedes Tiefenkraftwerk liefert jetzt 6 MW.`;
        $('sieg').hidden = false;
        sichere();
      }
      if ((speichernIn -= dt) < 0) { speichernIn = 10; sichere(); }
    }
    if ((tafelIn -= dt) < 0) { tafelIn = 0.15; tafeln(f); }
    zeichne(f, dt);
  }
  requestAnimationFrame(schleife);
}

groesse();
zeigeAuswahl();
requestAnimationFrame(schleife);
/** Zugriff für die Prüfungen im Browser. */
Object.assign(window, { kernwerk: { get fabrik() { return f; }, kamera } });
