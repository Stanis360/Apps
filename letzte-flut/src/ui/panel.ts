import { season } from '../logic/season';
import { GUIDE } from '../logic/guide';
import { GUIDE_ENTRY, GUIDE_TEXT } from '../texts/guide';
import { BONUSES, buy, priceOf, stepsOf, total, type BonusId, type StampFor } from '../logic/bonus';
import { ACHIEVEMENTS, owns, SKINS, SLOTS_LOOK, unlockedBy, type Achievement, type Look, type Slot, type Tier } from '../logic/achievements';
import { playedSeconds, type Game } from '../logic/state';
import { drawFlame, drawGull, drawPlayer } from '../render/figures';
import { buildingSprite, draw, objectSprite, perkSprite } from '../render/sprites';
import { BONUS_TEXT, BOOK, STAMP_TEXT } from '../texts/bonusheft';
import { ACHIEVEMENT, AWARD, SKIN, SLOT, TIER } from '../texts/erfolge';
import { tripSums } from '../logic/endless';
import type { Ending, Profile } from '../logic/save';
import { ISLANDS, SECRET, STORY_ISLANDS } from '../logic/islands';
import { missionOpen } from '../logic/save';
import { LEVELS, MISSIONS, planOf, type Level, type MissionId } from '../logic/missions';
import { LEVEL, MISSION, MISSIONS_TEXT } from '../texts/missionen';
import { ENDINGS, LETTERS, MOTTO, STORY, TRIP, type Letter } from '../texts/briefe';
import { CAUSE, EXCUSE, ISLAND, SAIL_TEXT, TOOL } from '../texts/de';
import type { PerkId } from '../logic/perks';
import { NIGHT_GRADE, NIGHT_STARS, OFFER, PERK_TEXT } from '../texts/souvenirs';
import { STARS, type StarId } from '../logic/rating';
import { $, clockText, icon, letterParts } from './hud';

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
  r.classList.add('leise');
  r.querySelectorAll('button').forEach((b) => (b.className = ''));
  return r;
};
/** Reihe in voller Größe ohne hervorgehobenen Knopf. */
const plain = (...buttons: [string, () => void][]) => {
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
/** short zeigt nur, was man für die ersten Minuten braucht. */
function keys(short = false) {
  const dl = el('dl');
  for (const [k, v] of [
    ['W A S D', 'laufen'], ['Linksklick', 'schlagen: sammeln und kämpfen (auch Leertaste)'], ['1 bis 3', 'Werkzeug herstellen, noch einmal drücken: verbessern'],
    ['4 bis 9', 'Bauteil wählen, dann Linksklick'], ['E', 'Kiste öffnen, Boot beladen, reparieren, am Ufer angeln'], ['F', 'essen, am Feuer mit Fleisch und zwei Beeren: Grillteller'], ['N', 'Flut sofort rufen, wenn du fertig bist'], ['L', 'letzten Brief zeigen oder weglegen'], ['Q', 'Stein schleudern (Schleuder mit Taste 0, ab dem Dschungel)'], ['Rechtsklick', 'abbrechen oder abreißen'],
    ['K', 'Karte zeigen oder schließen'], ['Umschalt', 'ausweichen: kurz unverwundbar, der Schlag danach ist ein harter Stoß'], ['T', 'Knallnuss zur Maus werfen (aus Palmen)'], ['C', 'Arschbombe, wenn der Wumms-Balken voll ist'], ['V', 'Bauwerk verstärken: hält mehr aus'], ['R', 'Kokoskanone bauen (Bauplan vom ersten Boss)'], ['G', 'Gummi-Urlauber aufstellen: lockt Angreifer weg'], ['B', 'Surfbrett bauen, danach einfach ins tiefe Wasser laufen'],
  ].filter(([k]) => !short || ['W A S D', 'Linksklick', '1 bis 3', '4 bis 9', 'E', 'Umschalt'].includes(k))) dl.append(el('dt', k), el('dd', v));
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

const skinName = (a: Achievement) => a.skin && `${SKIN[a.skin[0]][a.skin[1]]} (${SLOT[a.skin[0]]})`;
export const awardText = (a: Achievement) => AWARD.won(ACHIEVEMENT[a.id].name, skinName(a));

/** Setzt neu erreichte Erfolge in die gerade gezeigte Tafel, direkt über die Knöpfe. */
export function addAwards(list: Achievement[]) {
  const buttons = [...document.querySelectorAll('#tafel .reihe')].pop();
  for (const a of list) buttons?.before(el('p', awardText(a), 'erfolg'));
}

/** Verdiente Stempel auf der Endtafel. */
export function addStamps(list: [StampFor, number][]) {
  if (!list.length) return;
  const buttons = [...document.querySelectorAll('#tafel .reihe')].pop();
  buttons?.before(el('p', BOOK.earned(total(list), list.map(([k, n]) => `${STAMP_TEXT[k]} ${n}`).join(', ')), 'stempel'));
}
const BONUS_ICON: Partial<Record<BonusId, PerkId>> = { shade: 'sunscreen', gym: 'gym', sandals: 'flipflops', siesta: 'energy', harvest: 'craft' };
function bonusIcon(id: BonusId): HTMLCanvasElement {
  const perk = BONUS_ICON[id];
  if (perk) return icon(perkSprite(perk), 120);
  if (id === 'luggage') return icon(objectSprite('chest', 0.5, 0, true, undefined, true), 120);
  const c = document.createElement('canvas');
  c.width = c.height = 120;
  drawGull(c.getContext('2d')!, 60, 92, 84, { left: false, tame: true, fly: 0, flap: 0, look: 1 });
  return c;
}
/** Bonusheft: Stempel gegen dauerhafte kleine Vorteile tauschen. */
function showBook(p: Profile, save: () => void, back: () => void) {
  const list = el('div', '', 'heft');
  for (const id of BONUSES) {
    const have = p.bonus[id] ?? 0, all = stepsOf(id), price = priceOf(p.bonus, id), card = el('section', '', price === null ? 'voll' : '');
    const dots = el('i', '', 'punkte'), words = el('div');
    for (let i = 0; i < all; i++) dots.append(el('b', '', i < have ? 'an' : ''));
    dots.setAttribute('aria-label', BOOK.step(have, all));
    words.append(el('h3', BONUS_TEXT[id].name), el('p', BONUS_TEXT[id].text), dots);
    const b = el('button', price === null ? BOOK.full : BOOK.price(price)) as HTMLButtonElement;
    b.disabled = price === null || p.stamps < price;
    b.setAttribute('aria-label', `${BONUS_TEXT[id].name}: ${b.textContent}`);
    b.onclick = () => {
      if (!buy(p, id)) return;
      save();
      const top = $('tafel').scrollTop;
      showBook(p, save, back);
      $('tafel').scrollTop = top;
    };
    card.append(bonusIcon(id), words, b);
    list.append(card);
  }
  show(el('h2', BOOK.title), row(['Zurück', back]), el('p', BOOK.intro), el('p', BOOK.have(p.stamps), 'rekord'), list);
}

function showAchievements(p: Profile, back: () => void) {
  const groups = (Object.keys(TIER) as Tier[]).map((tier) => {
    const ul = el('ul', '', 'erfolge');
    for (const a of ACHIEVEMENTS.filter((q) => q.tier === tier)) {
      const li = el('li', '', p.achievements.includes(a.id) ? 'fertig' : ''), gives = skinName(a);
      li.append(el('b', ACHIEVEMENT[a.id].name), el('span', ACHIEVEMENT[a.id].text), ...(gives ? [el('small', AWARD.gives(gives))] : []));
      ul.append(li);
    }
    return [el('h3', TIER[tier]), ul];
  });
  show(el('h2', AWARD.title), row(['Zurück', back]), ...groups.flat());
}

/** Vorschaubild für ein Aussehen, auf derselben Grundlage gezeichnet wie im Spiel. */
function preview(slot: Slot, look: Look): HTMLCanvasElement {
  const c = document.createElement('canvas'), k = c.getContext('2d')!;
  c.width = c.height = 176;
  if (slot === 'sail') draw(k, buildingSprite('boat', 1, 3, look.sail), 82, 126, 45);
  else if (slot === 'fire') { draw(k, buildingSprite('fire', 1), 88, 122, 100); drawFlame(k, 88, 128, 100, 0.4, look.fire); }
  else drawPlayer(k, 88, slot === 'hat' ? 188 : 160, slot === 'hat' ? 118 : 104, { facing: Math.PI / 2, walk: 0, moving: false, swing: -1, tool: null, hurt: false, depth: 0, wave: true, hat: look.hat, wear: look.wear });
  return c;
}
function showLook(p: Profile, save: () => void, back: () => void) {
  const parts = SLOTS_LOOK.flatMap((slot) => {
    const tiles = el('div', '', 'sachen');
    for (const skin of SKINS[slot]) {
      const mine = owns(p, slot, skin), b = el('button', '', p.look[slot] === skin ? 'an' : '') as HTMLButtonElement;
      b.append(preview(slot, { ...p.look, [slot]: skin }), el('b', SKIN[slot][skin]));
      if (!mine) b.append(el('small', AWARD.locked(ACHIEVEMENT[unlockedBy(slot, skin)!.id].name)));
      b.disabled = !mine;
      b.setAttribute('aria-pressed', String(p.look[slot] === skin));
      b.onclick = () => {
        Object.assign(p.look, { [slot]: skin });
        save();
        const top = $('tafel').scrollTop;
        showLook(p, save, back);
        $('tafel').scrollTop = top;
      };
      tiles.append(b);
    }
    return [el('h3', SLOT[slot]), tiles];
  });
  show(el('h2', AWARD.look), row(['Zurück', back]), el('p', AWARD.lookText), ...parts);
}

/** Nachtbewertung über den Souvenirs: drei Sterne, je einer mit seinem Grund. */
function stars(got: StarId[]) {
  const list = el('ul');
  for (const id of STARS) {
    const li = el('li', NIGHT_STARS[id], got.includes(id) ? 'da' : '');
    li.setAttribute('aria-label', `${NIGHT_STARS[id]}: ${got.includes(id) ? 'geschafft' : 'verpasst'}`);
    list.append(li);
  }
  const box = el('div', '', 'sterne');
  box.append(list, el('p', NIGHT_GRADE[got.length]));
  return box;
}

/** Drei Souvenirs zur Wahl. Das Spiel steht so lange still. Auch mit den Tasten 1 bis 3, siehe main.ts. */
export function showOffer(g: Game, from: 'morning' | 'loot' | 'trade' | 'treasure' | 'photos', choose: (id: PerkId) => void) {
  const cards = el('div', '', 'karten');
  g.offer!.forEach((id, i) => {
    const t = PERK_TEXT[id], b = el('button') as HTMLButtonElement;
    b.append(el('kbd', String(i + 1)), icon(perkSprite(id), 160), el('b', t.name), el('span', t.text), el('small', `„${t.joke}“`));
    b.onclick = () => choose(id);
    cards.append(b);
  });
  const got = from === 'morning' ? g.rating : undefined;
  $('wahl').replaceChildren(...(got ? [stars(got)] : []), el('h2', OFFER.title), el('p', `${OFFER[from]} ${g.trip ? OFFER.keepTrip : OFFER.keep}`), cards);
  $('wahl').hidden = false;
}

export const hidePanel = () => $('tafel').replaceChildren();

export function showMenu(p: Profile, resume: (() => void) | null, start: (island: number) => void, finale: () => void, endless: () => void, missions: () => void, save: () => void) {
  const again = () => showMenu(p, resume, start, finale, endless, missions, save);
  const islands = ISLANDS.filter((_, i) => i <= p.reached || (i === SECRET && p.finished > 0)).map((d): [string, () => void] => [p.reached ? ISLAND[d.id].again : resume ? 'Neue Insel' : 'Spiel starten', () => start(ISLANDS.indexOf(d))]).reverse();
  const tools = p.tools.map((t) => TOOL[t].name).join(', ');
  show(
    el('h1', 'Letzte Flut'),
    el('p', season.festive ? `${STORY.intro} ${STORY.xmas}` : STORY.intro),
    row(...(resume ? [['Weiterspielen', resume] as [string, () => void]] : []), ...(p.finished ? [[TRIP.name, endless] as [string, () => void]] : []), ...islands),
    plain([MISSIONS_TEXT.button(starsOf(p), MISSIONS.length * LEVELS.length), missions], [BOOK.button(p.stamps), () => showBook(p, save, again)]),
    quiet([AWARD.button(p.achievements.length, ACHIEVEMENTS.length), () => showAchievements(p, again)], [AWARD.look, () => showLook(p, save, again)],
      lettersButton(p, again), ...(p.finished ? [[STORY.again, finale] as [string, () => void]] : []),
      guideButton(p, again), ...[['Steuerung', () => show(el('h2', 'Steuerung'), keys(), row(['Zurück', again]))] as [string, () => void]]),
    ...(p.reached ? [] : [keys(true)]),
    el('p', p.reached ? `Entkommen: ${p.escapes} Mal.${p.bestSeconds ? ` Schnellste Flucht vom Strand: ${clockText(p.bestSeconds)}.` : ''}${tools ? ` Auf die späteren Inseln nimmst du mit: ${tools}.` : ''}${p.finished ? ` ${STORY.seen(p.endings.length)}` : ` ${TRIP.locked}`}`
      : 'Drei Inseln bis zum Festland: Strand, Dschungel und Vulkan.', 'klein'),
  );
}

/** Reiseführer: alles, was man tun kann, mit Taste und Haken. */
function showGuide(p: Profile, back: () => void) {
  const cards = el('div', '', 'fuehrer');
  for (const id of GUIDE) {
    const t = GUIDE_ENTRY[id], done = p.tried.includes(id), card = el('section', '', done ? 'fertig' : ''), head = el('h3', t.name);
    if (t.key) { const k = document.createElement('kbd'); k.textContent = t.key; head.prepend(k); }
    if (done) { const ok = el('i', '✓'); ok.title = 'Schon ausprobiert'; head.append(ok); }
    card.append(head, el('p', t.text));
    cards.append(card);
  }
  show(el('h2', GUIDE_TEXT.title), row(['Zurück', back]), el('p', GUIDE_TEXT.intro), cards);
}
const guideButton = (p: Profile, back: () => void): [string, () => void] => [GUIDE_TEXT.button(p.tried.length, GUIDE.length), () => showGuide(p, back)];

const starsOf = (p: Profile) => MISSIONS.reduce((n, m) => n + (p.missions[m.id] ?? 0), 0);

/** Auswahl der Missionen: je Karte ein Ziel und drei Schwierigkeiten. */
export function showMissions(p: Profile, saved: Game | null, resume: () => void, start: (id: MissionId, level: Level) => void, back: () => void) {
  const cards = el('div', '', 'missionen');
  for (const m of MISSIONS) {
    const open = missionOpen(p, m.island), done = p.missions[m.id] ?? 0, card = el('section', '', open ? '' : 'zu');
    card.append(el('h3', MISSION[m.id].name), el('p', MISSION[m.id].goal(m.need?.[0] ?? 0, m.def(0).waves!.length)));
    if (!open) { card.append(el('small', m.island === SECRET ? MISSIONS_TEXT.lockedSecret : MISSIONS_TEXT.locked(ISLAND[ISLANDS[m.island].id].name))); cards.append(card); continue; }
    const levels = el('div', '', 'stufen');
    for (const l of LEVELS) {
      const b = el('button', '', l < done ? 'fertig' : '') as HTMLButtonElement;
      b.append(el('b', LEVEL[l].name), el('small', l < done ? 'geschafft' : LEVEL[l].hard));
      b.title = MISSION[m.id].goal(m.need?.[l] ?? 0, m.def(l).waves!.length);
      b.onclick = () => start(m.id, l);
      levels.append(b);
    }
    card.append(levels);
    cards.append(card);
  }
  show(el('h2', MISSIONS_TEXT.name), row(...(saved ? [[MISSIONS_TEXT.resume(MISSION[saved.mission!.id].name), resume] as [string, () => void]] : []), ['Zurück', back]), el('p', MISSIONS_TEXT.intro), cards);
}

export function showMissionEnd(g: Game, fresh: boolean, start: (id: MissionId, level: Level) => void, other: () => void, menu: () => void) {
  const { id, level } = g.mission!, won = g.phase === 'won', harder = won && level < 2 ? ((level + 1) as Level) : null, plan = planOf(id);
  show(
    el('h2', won ? MISSIONS_TEXT.won : MISSIONS_TEXT.lost),
    el('p', `${won ? MISSION[id].won : CAUSE[g.cause ?? 'time']} ${MISSIONS_TEXT.score(clockText(playedSeconds(g)), g.kills)}`),
    ...(won ? (fresh ? [el('p', MISSIONS_TEXT.first(level), 'rekord')] : []) : [el('p', `Ebbe & Flott Reisen dazu: ${EXCUSE[g.cause ?? 'time']}`, 'klein')]),
    ...(harder ? [el('p', `${LEVEL[harder].name} (${LEVEL[harder].hard}): ${MISSION[id].goal(plan.need?.[harder] ?? 0, plan.def(harder).waves!.length)}`)] : []),
    row(harder ? [MISSIONS_TEXT.harder(harder), () => start(id, harder)] : won ? [MISSIONS_TEXT.other, other] : [MISSIONS_TEXT.again, () => start(id, level)], ...(harder || !won ? [[MISSIONS_TEXT.other, other] as [string, () => void]] : []), ['Zum Menü', menu]),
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

export function showPause(p: Profile, resume: () => void, menu: () => void, music: () => void) {
  const again = () => showPause(p, resume, menu, music);
  show(el('h2', 'Pause'),
    row(['Weiter', resume], ['Zum Menü', menu], [p.music ? 'Musik aus' : 'Musik an', () => { music(); again(); }], lettersButton(p, again), guideButton(p, again)),
    keys(), el('p', 'Dein Spielstand wird automatisch gespeichert.', 'klein'));
}

export function showEnd(g: Game, p: Profile, start: (island: number) => void, menu: () => void, end: (e: Ending) => void) {
  const won = g.phase === 'won', next = g.islandIndex + 1, more = next < STORY_ISLANDS;
  const score = `${clockText(playedSeconds(g))} ${won ? 'gebraucht' : 'durchgehalten'} und ${g.kills} Angreifer besiegt`;
  if (won && g.islandIndex === SECRET) {
    show(el('h2', 'Zurück aus dem Dunkeln!'), el('p', STORY.secretWon(score)), row(['Noch einmal', () => start(SECRET)], ['Zum Menü', menu]));
    return;
  }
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
    ...(won ? [el('p', SAIL_TEXT.offer, 'klein')] : []),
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
  show(el('h2', title), el('p', text), paper(letter), el('p', STORY.secret, 'klein'), row(['Zum Menü', menu], [STORY.other, () => end(e === 'plug' ? 'review' : 'plug')]));
}
