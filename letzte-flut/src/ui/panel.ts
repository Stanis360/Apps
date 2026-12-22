import type { Game } from '../logic/state';
import type { Profile } from '../logic/save';
import { ISLANDS } from '../logic/islands';
import { CAUSE, ISLAND, TOOL } from '../texts/de';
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
    ['4 bis 9', 'Bauteil wählen, dann Linksklick'], ['E', 'Kiste öffnen, Boot beladen, reparieren'], ['F', 'essen'], ['Q', 'Stein schleudern (Schleuder mit Taste 0, ab dem Dschungel)'], ['Rechtsklick', 'abbrechen oder abreißen'],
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

export function showMenu(p: Profile, resume: (() => void) | null, start: (island: number) => void) {
  const islands = ISLANDS.slice(0, p.reached + 1).map((d, i): [string, () => void] => [p.reached ? ISLAND[d.id].again : resume ? 'Neue Insel' : 'Spiel starten', () => start(i)]).reverse();
  const tools = p.tools.map((t) => TOOL[t].name).join(', ');
  show(
    el('h1', 'Letzte Flut'),
    el('p', 'Du bist auf einer Insel gestrandet, und jede Nacht steigt das Meer. Bau ein Boot, bevor nichts mehr übrig ist.'),
    row(...(resume ? [['Weiterspielen', resume] as [string, () => void]] : []), ...islands),
    keys(),
    el('p', p.reached ? `Entkommen: ${p.escapes} Mal.${p.bestSeconds ? ` Schnellste Flucht vom Strand: ${clockText(p.bestSeconds)}.` : ''}${tools ? ` Auf die späteren Inseln nimmst du mit: ${tools}.` : ''}`
      : 'Drei Inseln bis zum Festland: Strand, Dschungel und Vulkan.', 'klein'),
  );
}

export const showPause = (resume: () => void, menu: () => void) => show(el('h2', 'Pause'), row(['Weiter', resume], ['Zum Menü', menu]), keys(), el('p', 'Dein Spielstand wird automatisch gespeichert.', 'klein'));

export function showEnd(g: Game, p: Profile, start: (island: number) => void, menu: () => void) {
  const won = g.phase === 'won', next = g.islandIndex + 1, more = next < ISLANDS.length;
  const score = `${clockText(g.time)} ${won ? 'gebraucht' : 'durchgehalten'} und ${g.kills} Angreifer besiegt`;
  const tools = p.tools.map((t) => TOOL[t].name).join(', ');
  let outlook: string;
  if (won && more) outlook = `Am Horizont liegt die ${ISLAND[ISLANDS[next].id].name}. ${tools ? `Du nimmst mit: ${tools}. ` : ''}Das Material bleibt zurück.`;
  else if (won) outlook = 'Hinter dir versinkt der Vulkan, vor dir liegt festes Land. Du hast alle drei Inseln geschafft!';
  else if (g.islandIndex > 0) outlook = 'Du beginnst diese Insel neu, mit dem mitgebrachten Werkzeug und deinen Bauplänen.';
  else outlook = p.plans.length ? 'Deine gefundenen Baupläne behältst du.' : 'Tipp: In den Kisten auf der Insel liegen Baupläne, die du für immer behältst.';
  show(
    el('h2', won ? (more ? 'Du bist entkommen!' : 'Festland in Sicht!') : 'Untergegangen'),
    el('p', won ? `Dein Boot trägt dich hinaus aufs Meer. Du hast ${score}.` : `${CAUSE[g.cause ?? 'flood']} Du hast ${score}.`),
    el('p', outlook),
    row([won && more ? 'Zur nächsten Insel' : won ? 'Neue Vulkaninsel' : 'Noch einmal', () => start(won && more ? next : g.islandIndex)], ['Zum Menü', menu]),
  );
}
