import type { Game } from '../logic/state';
import { tripSums } from '../logic/endless';
import type { Ending, Profile } from '../logic/save';
import { ISLANDS } from '../logic/islands';
import { ENDINGS, LETTERS, MOTTO, STORY, TRIP, type Letter } from '../texts/briefe';
import { CAUSE, EXCUSE, ISLAND, TOOL } from '../texts/de';
import { $, clockText, letterParts } from './hud';

const el = (tag: string, text = '', cls = '') => { const e = document.createElement(tag); e.textContent = text; e.className = cls; return e; };
const row = (...buttons: [string, () => void][]) => {
  const r = el('div', '', 'reihe');
  buttons.forEach(([label, run], i) => {
    const b = el('button', label, i === 0 ? 'haupt' : '') as HTMLButtonElement;
    b.onclick = run;
    r.append(b);
  });
  return r;
};
/** Zweite Reihe ohne hervorgehobenen Knopf. */
const quiet = (...buttons: [string, () => void][]) => {
  const r = row(...buttons);
  r.querySelectorAll('button').forEach((b) => (b.className = ''));
  return r;
};
/** Das Souvenir: ein Gummistöpsel an seiner Kette. */
function plugPicture() {
  const box = el('div', '', 'stoepsel');
  box.innerHTML = `<svg viewBox="0 0 190 104" role="img" aria-label="Ein roter Stöpsel an einer Kette">
    <g fill="none" stroke="#dfe5e6" stroke-width="5"><ellipse cx="92" cy="17" rx="10" ry="7"/><ellipse cx="110" cy="21" rx="10" ry="7" transform="rotate(24 110 21)"/><ellipse cx="126" cy="31" rx="10" ry="7" transform="rotate(38 126 31)"/><ellipse cx="141" cy="43" rx="10" ry="7" transform="rotate(38 141 43)"/><ellipse cx="157" cy="53" rx="10" ry="7" transform="rotate(20 157 53)"/><ellipse cx="174" cy="56" rx="10" ry="7"/></g>
    <path d="M18 48 L30 88 Q68 104 106 88 L118 48 Z" fill="#b93c28"/><path d="M80 98 Q96 95 106 88 L118 48 L92 56 Z" fill="#96301f"/>
    <ellipse cx="68" cy="46" rx="56" ry="19" fill="#e4573d"/><ellipse cx="68" cy="42" rx="56" ry="19" fill="#ff7a5c"/><ellipse cx="68" cy="42" rx="38" ry="11" fill="#e4573d"/>
    <path d="M68 42 V24 Q70 15 84 17" fill="none" stroke="#dfe5e6" stroke-width="6" stroke-linecap="round"/><ellipse cx="68" cy="42" rx="8" ry="4" fill="#8b979b"/>
  </svg>`;
  return box;
}
function keys() {
  const dl = el('dl');
  for (const [k, v] of [
    ['W A S D', 'laufen'], ['Linksklick', 'schlagen: sammeln und kämpfen (auch Leertaste)'], ['1 bis 3', 'Werkzeug herstellen'],
    ['4 bis 9', 'Bauteil wählen, dann Linksklick'], ['E', 'Kiste öffnen, Boot beladen, reparieren'], ['F', 'essen'], ['L', 'letzten Brief zeigen oder weglegen'], ['Q', 'Stein schleudern (Schleuder mit Taste 0, ab dem Dschungel)'], ['Rechtsklick', 'abbrechen oder abreißen'],
  ]) dl.append(el('dt', k), el('dd', v));
  return dl;
}
function show(...parts: HTMLElement[]) {
  const box = el('div');
  box.append(...parts);
  $('tafel').replaceChildren(box);
  (box.querySelector('button.haupt') as HTMLButtonElement | null)?.focus();
}
const paper = (l: Letter) => {
  const e = el('article', '', `brief ${l.from}`);
  e.append(...letterParts(l));
  return e;
};
const lettersRead = (p: Profile) => LETTERS.flatMap((all, i) => all.slice(0, p.letters[i]));
const lettersButton = (p: Profile, back: () => void): [string, () => void] => [STORY.letters(lettersRead(p).length), () => showLetters(p, back)];

function showLetters(p: Profile, back: () => void) {
  const read = lettersRead(p), stack = el('div', '', 'post');
  stack.append(...read.map(paper));
  show(el('h2', 'Deine Post'), row(['Zurück', back]), el('p', read.length ? STORY.luggage : STORY.noLetters), stack);
}

export const hidePanel = () => $('tafel').replaceChildren();

export function showMenu(p: Profile, resume: (() => void) | null, start: (island: number) => void, finale: () => void, endless: () => void) {
  const again = () => showMenu(p, resume, start, finale, endless);
  const islands = ISLANDS.slice(0, p.reached + 1).map((d, i): [string, () => void] => [p.reached ? ISLAND[d.id].again : resume ? 'Neue Insel' : 'Spiel starten', () => start(i)]).reverse();
  const tools = p.tools.map((t) => TOOL[t].name).join(', ');
  show(
    el('h1', 'Letzte Flut'),
    el('p', STORY.intro),
    row(...(resume ? [['Weiterspielen', resume] as [string, () => void]] : []), ...(p.finished ? [[TRIP.name, endless] as [string, () => void]] : []), ...islands),
    quiet(lettersButton(p, again), ...(p.finished ? [[STORY.again, finale] as [string, () => void]] : []),
      ...(p.reached ? [['Steuerung', () => show(el('h2', 'Steuerung'), keys(), row(['Zurück', again]))] as [string, () => void]] : [])),
    ...(p.reached ? [] : [keys()]),
    el('p', p.reached ? `Entkommen: ${p.escapes} Mal.${p.bestSeconds ? ` Schnellste Flucht vom Strand: ${clockText(p.bestSeconds)}.` : ''}${tools ? ` Auf die späteren Inseln nimmst du mit: ${tools}.` : ''}${p.finished ? ` ${STORY.seen(p.endings.length)}` : ` ${TRIP.locked}`}`
      : 'Drei Inseln bis zum Festland: Strand, Dschungel und Vulkan.', 'klein'),
  );
}

/** Vorraum des Endlos-Urlaubs: Regeln, Rekord, weiterspielen oder neu anfangen. */
export function showTrip(p: Profile, saved: Game | null, resume: () => void, fresh: () => void, back: () => void) {
  show(
    el('h2', TRIP.name),
    el('p', TRIP.intro),
    el('p', `${TRIP.goal} ${p.best ? TRIP.best(p.best.nights, p.best.islands) : TRIP.noBest}`),
    row(...(saved ? [[TRIP.resume(saved.trip!.level + 1), resume] as [string, () => void]] : []), [TRIP.fresh, fresh], ['Zurück', back]),
  );
}

/** Nach jeder Endlos-Insel: next ist die schon gewürfelte nächste Insel, nach dem Untergang null. */
export function showTripEnd(g: Game, p: Profile, record: boolean, next: Game | null, go: () => void, menu: () => void) {
  const s = tripSums(g), best = record ? TRIP.record : p.best ? TRIP.best(p.best.nights, p.best.islands) : '';
  const tools = g.tools.map((t) => TOOL[t].name).join(', ');
  if (next) {
    show(
      el('h2', TRIP.extended),
      el('p', TRIP.sums(s.nights, s.level) + (record && s.level > 1 ? ` ${TRIP.record}` : '')),
      el('p', `${TRIP.next(ISLAND[next.trip!.def.id].name, MOTTO[next.trip!.motto].name)}${tools ? ` Du nimmst mit: ${tools}.` : ''}`),
      row(['Zur nächsten Insel', go], ['Zum Menü', menu]),
    );
    return;
  }
  show(
    el('h2', TRIP.over),
    el('p', `${CAUSE[g.cause ?? 'flood']} ${TRIP.total(s.nights, s.level, clockText(s.seconds), s.kills)}`),
    ...(best ? [el('p', best, record ? 'rekord' : '')] : []),
    el('p', `Ebbe & Flott Reisen dazu: ${EXCUSE[g.cause ?? 'flood']}`, 'klein'),
    row([TRIP.fresh, go], ['Zum Menü', menu]),
  );
}

export const showPause = (p: Profile, resume: () => void, menu: () => void): void => show(el('h2', 'Pause'), row(['Weiter', resume], ['Zum Menü', menu], lettersButton(p, () => showPause(p, resume, menu))), keys(), el('p', 'Dein Spielstand wird automatisch gespeichert.', 'klein'));

export function showEnd(g: Game, p: Profile, start: (island: number) => void, menu: () => void, end: (e: Ending) => void) {
  const won = g.phase === 'won', next = g.islandIndex + 1, more = next < ISLANDS.length;
  const score = `${clockText(g.time)} ${won ? 'gebraucht' : 'durchgehalten'} und ${g.kills} Angreifer besiegt`;
  if (won && !more) { showChoice(end, `Hinter dir versinkt der Vulkan, vor dir liegt festes Land. Du hast ${score}.`); return; }
  const tools = p.tools.map((t) => TOOL[t].name).join(', ');
  let outlook: string;
  if (won) outlook = `Am Horizont liegt die ${ISLAND[ISLANDS[next].id].name}. ${tools ? `Du nimmst mit: ${tools}. ` : ''}Das Material bleibt zurück.`;
  else if (g.islandIndex > 0) outlook = 'Du beginnst diese Insel neu, mit dem mitgebrachten Werkzeug und deinen Bauplänen.';
  else outlook = p.plans.length ? 'Deine gefundenen Baupläne behältst du.' : 'Tipp: In den Kisten auf der Insel liegen Baupläne, die du für immer behältst.';
  show(
    el('h2', won ? 'Du bist entkommen!' : 'Untergegangen'),
    el('p', won ? `Dein Boot trägt dich hinaus aufs Meer. Du hast ${score}.` : `${CAUSE[g.cause ?? 'flood']} Du hast ${score}.`),
    el('p', outlook),
    ...(won ? [] : [el('p', `Ebbe & Flott Reisen dazu: ${EXCUSE[g.cause ?? 'flood']}`, 'klein')]),
    row([won ? 'Zur nächsten Insel' : 'Noch einmal', () => start(won ? next : g.islandIndex)], ['Zum Menü', menu]),
  );
}

/** Nach dem Vulkan: Was wird aus dem Stöpsel? */
export function showChoice(end: (e: Ending) => void, before = '') {
  show(
    el('h2', 'Festland in Sicht!'),
    ...(before ? [el('p', before)] : []),
    plugPicture(),
    el('p', STORY.choice),
    el('p', STORY.ask),
    row([ENDINGS.plug.button, () => end('plug')], [ENDINGS.review.button, () => end('review')]),
  );
}

export function showEnding(e: Ending, end: (e: Ending) => void, menu: () => void) {
  const { title, text, letter } = ENDINGS[e];
  show(el('h2', title), el('p', text), paper(letter), row(['Zum Menü', menu], [STORY.other, () => end(e === 'plug' ? 'review' : 'plug')]));
}
