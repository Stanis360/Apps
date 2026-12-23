import type { Item } from '../logic/balance';
import { SAIL, type Voyage } from '../logic/voyage';
import { itemSprite } from '../render/sprites';
import { ITEM, SAIL_TEXT } from '../texts/de';
import { icon } from './hud';

const $ = (id: string) => document.getElementById(id)!;
let shown = '';

export function showSail(name: string, skip: () => void) {
  shown = '';
  $('fahrt').hidden = false;
  $('fahrt-ziel').textContent = SAIL_TEXT.to(name);
  $('fahrt-hilfe').textContent = SAIL_TEXT.keys;
  $('fahrt-weiter').textContent = SAIL_TEXT.skip;
  $('fahrt-weiter').onclick = skip;
}
export const hideSail = () => { $('fahrt').hidden = true; };

export function updateSail(v: Voyage) {
  $('fahrt-weg').style.width = `${Math.min(1, v.way / v.length) * 100}%`;
  $('fahrt-hilfe').style.opacity = v.time < 7 ? '1' : '0';
  const key = `${v.hull}|${JSON.stringify(v.loot)}`;
  if (key === shown) return;
  shown = key;
  $('fahrt-rumpf').replaceChildren(SAIL_TEXT.hull, ...Array.from({ length: SAIL.hull }, (_, i) => { const u = document.createElement('u'); if (i >= v.hull) u.className = 'weg'; return u; }));
  const items = Object.entries(v.loot) as [Item, number][];
  $('fahrt-beute').replaceChildren(...(items.length ? items.map(([i, n]) => { const li = document.createElement('li'); li.title = ITEM[i]; li.append(icon(itemSprite(i), 56), String(n)); return li; }) : [SAIL_TEXT.empty]));
}
