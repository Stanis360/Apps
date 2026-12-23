import type { Dive, DivePlace } from '../logic/dive';
import type { Cost, Item } from '../logic/balance';
import { SAIL, type Voyage } from '../logic/voyage';
import { itemSprite } from '../render/sprites';
import { DIVE_TEXT, ITEM, SAIL_TEXT } from '../texts/de';
import { icon } from './hud';

const $ = (id: string) => document.getElementById(id)!;
let shown = '', noteUntil = 0;
/** Kurze Nachricht unterwegs, an der Stelle der Hilfe. */
export function sailNote(text: string) { $('fahrt-hilfe').textContent = text; noteUntil = performance.now() + 5000; }

export function showSail(name: string, skip: () => void) {
  shown = '';
  $('fahrt').hidden = false;
  $('fahrt').classList.remove('tauchen', 'knapp');
  $('fahrt-ziel').textContent = SAIL_TEXT.to(name);
  $('fahrt-hilfe').textContent = SAIL_TEXT.keys;
  $('fahrt-weiter').textContent = SAIL_TEXT.skip;
  $('fahrt-weiter').onclick = skip;
}
export const hideSail = () => { $('fahrt').hidden = true; };

/** Dieselbe Anzeige beim Tauchen: Der Balken ist die Luft. */
export function showDive(place: DivePlace, stop: () => void) {
  shown = '';
  $('fahrt').hidden = false;
  $('fahrt').classList.add('tauchen');
  $('fahrt-ziel').textContent = DIVE_TEXT.title[place];
  $('fahrt-hilfe').textContent = DIVE_TEXT.keys;
  $('fahrt-weiter').textContent = DIVE_TEXT.stop;
  $('fahrt-weiter').onclick = stop;
}
export function updateDive(d: Dive) {
  $('fahrt-weg').style.width = `${d.air * 100}%`;
  $('fahrt').classList.toggle('knapp', d.air < 0.3);
  $('fahrt-hilfe').style.opacity = d.time < 7 ? '1' : '0';
  const key = `${d.crates}|${JSON.stringify(d.loot)}`;
  if (key === shown) return;
  shown = key;
  $('fahrt-rumpf').replaceChildren(DIVE_TEXT.count(d.crates, d.total));
  cargo(d.loot, DIVE_TEXT.empty);
}
function cargo(loot: Cost, empty: string) {
  const items = Object.entries(loot) as [Item, number][];
  $('fahrt-beute').replaceChildren(...(items.length ? items.map(([i, n]) => { const li = document.createElement('li'); li.title = ITEM[i]; li.append(icon(itemSprite(i), 56), String(n)); return li; }) : [empty]));
}

export function updateSail(v: Voyage) {
  $('fahrt-weg').style.width = `${Math.min(1, v.way / v.length) * 100}%`;
  $('fahrt-hilfe').style.opacity = v.time < 7 || performance.now() < noteUntil ? '1' : '0';
  const key = `${v.hull}|${JSON.stringify(v.loot)}`;
  if (key === shown) return;
  shown = key;
  $('fahrt-rumpf').replaceChildren(SAIL_TEXT.hull, ...Array.from({ length: SAIL.hull }, (_, i) => { const u = document.createElement('u'); if (i >= v.hull) u.className = 'weg'; return u; }));
  cargo(v.loot, SAIL_TEXT.empty);
}
