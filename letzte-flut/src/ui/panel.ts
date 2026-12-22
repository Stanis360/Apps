import type { Game } from '../logic/state';
import type { Profile } from '../logic/save';
import { CAUSE } from '../texts/de';
import { $, clockText } from './hud';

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
function keys() {
  const dl = el('dl');
  for (const [k, v] of [
    ['W A S D', 'laufen'], ['Linksklick', 'schlagen: sammeln und kämpfen (auch Leertaste)'], ['1 bis 3', 'Werkzeug herstellen'],
    ['4 bis 9', 'Bauteil wählen, dann Linksklick'], ['E', 'Kiste öffnen, Boot beladen, reparieren'], ['F', 'essen'], ['Rechtsklick', 'abbrechen oder abreißen'],
  ]) dl.append(el('dt', k), el('dd', v));
  return dl;
}
function show(...parts: HTMLElement[]) {
  const box = el('div');
  box.append(...parts);
  $('tafel').replaceChildren(box);
  (box.querySelector('button.haupt') as HTMLButtonElement | null)?.focus();
}
export const hidePanel = () => $('tafel').replaceChildren();

export function showMenu(p: Profile, resume: (() => void) | null, start: () => void) {
  show(
    el('h1', 'Letzte Flut'),
    el('p', 'Du bist auf einer Insel gestrandet, und jede Nacht steigt das Meer. Bau ein Boot, bevor nach der dritten Nacht nichts mehr übrig ist.'),
    row(...(resume ? [['Weiterspielen', resume], ['Neue Insel', start]] : [['Spiel starten', start]]) as [string, () => void][]),
    keys(),
    el('p', p.escapes ? `Entkommen: ${p.escapes} Mal. Schnellste Flucht: ${clockText(p.bestSeconds ?? 0)}.` : 'Erste Version: eine Insel, drei Nächte, höchstens 13 Minuten.', 'klein'),
  );
}

export const showPause = (resume: () => void, menu: () => void) => show(el('h2', 'Pause'), row(['Weiter', resume], ['Zum Menü', menu]), keys(), el('p', 'Dein Spielstand wird automatisch gespeichert.', 'klein'));

export function showEnd(g: Game, p: Profile, again: () => void, menu: () => void) {
  const won = g.phase === 'won';
  const kills = `${g.kills} ${g.kills === 1 ? 'Krabbe' : 'Krabben'} besiegt`;
  show(
    el('h2', won ? 'Du bist entkommen!' : 'Untergegangen'),
    el('p', won ? `Dein Boot trägt dich hinaus aufs Meer. Du hast ${clockText(g.time)} gebraucht und ${kills}.` : `${CAUSE[g.cause ?? 'flood']} Du hast ${clockText(g.time)} durchgehalten und ${kills}.`),
    el('p', won ? 'Die zweite Insel, der Dschungel, wird noch gebaut. Bis dahin wartet jedes Mal eine neue Strandinsel auf dich.'
      : p.plans.length ? 'Deine gefundenen Baupläne behältst du.' : 'Tipp: In den Kisten auf der Insel liegen Baupläne, die du für immer behältst.'),
    row([won ? 'Zur nächsten Insel' : 'Noch einmal', again], ['Zum Menü', menu]),
  );
}
