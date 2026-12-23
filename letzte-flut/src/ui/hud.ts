import { BOAT_LEAK, BUILD_ORDER, BUILDS, DISH, HONED, TOOL_ORDER, TOOLS, type BuildId, type Cost, type Item, type ToolId } from '../logic/balance';
import { boatOf, canPay, edible, interaction, isHoned, known, missing, type PlaceProblem, upgradable } from '../logic/actions';
import { clockAt, seaLevel } from '../logic/clock';
import { canRush, dashWait } from '../logic/sim';
import { LOOKS, sinks, type IslandDef } from '../logic/islands';
import type { SightId } from '../logic/sights';
import type { Look } from '../logic/achievements';
import { sightSprite } from '../render/sights';
import { PHOTO_TEXT, SIGHT } from '../texts/sights';
import { progress } from '../logic/missions';
import { eveningOf } from '../logic/evening';
import { weatherOf } from '../logic/weather';
import { BOSS_TEXT, PERK_TEXT } from '../texts/souvenirs';
import { MISSION, MISSIONS_TEXT } from '../texts/missionen';
import { heightAt } from '../logic/island';
import { boatStages, type Game, type World } from '../logic/state';
import { barrelSprite, buildingSprite, itemSprite, perkSprite, toolSprite, type Sprite } from '../render/sprites';
import { drawFlame, drawPlayer } from '../render/figures';
import { tripSums } from '../logic/endless';
import { MOTTO, TRIP, type Letter } from '../texts/briefe';
import { BUILD, GOAL, HONED_TOOL, ITEM, PROBLEM, PROMPT, EVENING_TEXT, TASKS, STAGES, TEXT, TOOL } from '../texts/de';

export const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;
export const clockText = (s: number) => `${Math.floor(Math.ceil(s) / 60)}:${String(Math.ceil(s) % 60).padStart(2, '0')}`;

export function icon(s: Sprite, size = 80): HTMLCanvasElement {
  const c = document.createElement('canvas');
  c.width = c.height = size;
  const k = Math.min(size / s.w, size / s.h);
  c.getContext('2d')!.drawImage(s.image, (size - s.w * k) / 2, (size - s.h * k) / 2, s.w * k, s.h * k);
  return c;
}
/** Ein Brief als Papier, im Spiel und in der Sammlung gleich. */
export function letterParts(l: Letter): HTMLElement[] {
  return ([['h3', l.title], ['p', l.text], ['small', l.sign]] as const).map(([tag, text]) => {
    const e = document.createElement(tag);
    e.textContent = text;
    return e;
  });
}
const list = (c: Cost) => Object.entries(c) as [Item, number][];
const ITEMS: Item[] = ['wood', 'stone', 'fiber', 'hardwood', 'obsidian', 'wreck', 'nut', 'berry', 'meat'];

/** Himmel oben, Himmel unten und Boden auf dem Sofortbild. */
const PHOTO_SKY: Record<IslandDef['look'], [string, string, string]> = { beach: ['#5cb8e6', '#d8f3f5', '#e8c98c'], jungle: ['#5fae9c', '#cfe8b8', '#4f9445'], volcano: ['#4a2f45', '#e8754a', '#3a2c34'], glow: ['#231f56', '#8a5cb8', '#2c4a6e'] };

function toolIcon(tool: ToolId, fine: boolean) {
  const c = icon(toolSprite(tool, fine), 100);
  if (fine && (tool === 'spear' || tool === 'glass')) drawFlame(c.getContext('2d')!, 82, 24, 40, 0.4);
  return c;
}

export type Slot = { key: number | 'R' | 'G' | 'B'; tool: ToolId; build?: undefined } | { key: number | 'R' | 'G' | 'B'; build: BuildId; tool?: undefined };
export const SLOTS: Slot[] = [
  ...TOOL_ORDER.map((tool, i) => ({ key: i + 1, tool })),
  ...BUILD_ORDER.map((build, i) => ({ key: build === 'turret' ? ('R' as const) : build === 'puppet' ? ('G' as const) : i + 1 + TOOL_ORDER.length, build })),
  { key: 0, tool: 'sling' },
  { key: 'B', tool: 'board' },
  // Liegt auf derselben Taste wie der Speer und löst ihn ab, siehe slotShown.
  { key: 3, tool: 'glass' },
];

/** Welche Plätze es auf dieser Insel gibt. */
export function slotShown(g: Game, s: Slot): boolean {
  const glass = g.tools.includes('glass') || (g.tools.includes('spear') && g.islandIndex === 2);
  // Ganz am Anfang zählt nur das Nötigste, der Rest kommt mit dem ersten Werkzeug.
  if ((s.build === 'puppet' || s.tool === 'board') && !g.tools.length && !g.islandIndex && g.time < 90) return false;
  if (s.build === 'turret') return known(g, 'turret');
  if (s.build === 'boat' && g.mission && g.mission.id !== 'rush') return false;
  if (s.tool === 'sling') return g.islandIndex > 0 || g.tools.includes('sling');
  if (s.tool === 'board') return !g.mission || g.tools.includes('board');
  if (s.tool === 'glass') return glass;
  return s.tool !== 'spear' || !glass;
}

export class Hud {
  private slots: { slot: Slot; el: HTMLElement; costs: [Item, number, HTMLElement][]; better?: { costs: [Item, number, HTMLElement][]; honed: boolean } }[] = [];
  private stock = new Map<Item, { box: HTMLElement; value: Text }>();
  private marks: { el: HTMLElement; level: number; night: number }[] = [];
  private you = document.createElement('p');
  private boatKey = '';
  private top = 1;
  private letterUntil = 0;
  private photoUntil = 0;

  constructor(onSlot: (s: Slot) => void) {
    for (const slot of SLOTS) {
      const el = document.createElement('button');
      const cost = slot.tool ? TOOLS[slot.tool] : BUILDS[slot.build!].cost;
      const text = slot.tool ? TOOL[slot.tool] : BUILD[slot.build!];
      el.className = 'platz' + (slot.build === BUILD_ORDER[0] ? ' bau-anfang' : slot.tool === 'sling' ? ' bau-anfang' : '');
      el.setAttribute('aria-label', text.name);
      const key = document.createElement('kbd');
      key.textContent = String(slot.key);
      const priced = (c: Cost) => {
        const row = document.createElement('small'), marks: [Item, number, HTMLElement][] = [];
        for (const [i, n] of list(c)) {
          const s = document.createElement('span');
          s.append(String(n), icon(itemSprite(i), 36));
          row.append(s);
          marks.push([i, n, s]);
        }
        return { row, marks };
      };
      const { row: costs, marks } = priced(cost);
      const tip = document.createElement('em'), name = document.createElement('b');
      name.textContent = text.name;
      tip.append(name, text.info);
      const picture = icon(slot.tool ? toolSprite(slot.tool) : buildingSprite(slot.build!, 1, slot.build === 'boat' ? 3 : 0), 100);
      if (slot.build === 'turret') { const b = barrelSprite(); picture.getContext('2d')!.drawImage(b.image, 24, 28, 64, 40); }
      if (slot.build === 'fire') drawFlame(picture.getContext('2d')!, 48, 66, 66, 0.4);
      el.append(key, picture, costs, tip);
      el.onmousedown = (e) => e.preventDefault();
      el.onclick = () => onSlot(slot);
      if (slot.tool === 'glass') $('leiste').children[TOOL_ORDER.length - 1].after(el);
      else $('leiste').append(el);
      let better: { costs: [Item, number, HTMLElement][]; honed: boolean } | undefined;
      if (slot.tool) {
        const p = priced(HONED[slot.tool]);
        p.row.className = 'besser';
        el.append(p.row);
        better = { costs: p.marks, honed: false };
      }
      this.slots.push({ slot, el, costs: marks, better });
    }
    for (const i of ITEMS) {
      const box = document.createElement('span'), value = document.createTextNode('0');
      box.title = ITEM[i];
      box.append(icon(itemSprite(i), 64), value);
      $('vorrat').append(box);
      this.stock.set(i, { box, value });
    }
    this.you.className = 'du';
    this.you.textContent = 'Du';
  }

  /** Sofortbild mit Selfie, fällt nach ein paar Sekunden von selbst weg. */
  photo(sight: SightId, count: number, look: Look, land: IslandDef['look']) {
    const c = document.createElement('canvas'), q = c.getContext('2d')!, s = sightSprite(sight), [sky, far, ground] = PHOTO_SKY[land];
    c.width = 480; c.height = 340;
    const air = q.createLinearGradient(0, 0, 0, 210);
    air.addColorStop(0, sky); air.addColorStop(1, far);
    q.fillStyle = air; q.fillRect(0, 0, 480, 210);
    q.fillStyle = ground; q.beginPath(); q.moveTo(0, 215); q.quadraticCurveTo(240, 180, 480, 222); q.lineTo(480, 340); q.lineTo(0, 340); q.fill();
    q.drawImage(s.image, 170 - s.ax * 3, 300 - s.ay * 3, s.w * 3, s.h * 3);
    drawPlayer(q, 382, 352, 142, { facing: Math.PI / 2, walk: 0.3, moving: false, swing: -1, tool: null, hurt: false, depth: 0, wave: true, hat: look.hat, wear: look.wear });
    const text = document.createElement('figcaption'), name = document.createElement('b'), n = document.createElement('small');
    name.textContent = SIGHT[sight].name; n.textContent = PHOTO_TEXT.count(count);
    text.append(name, SIGHT[sight].note, n);
    $('foto').replaceChildren(c, text);
    $('foto').hidden = true; void $('foto').offsetWidth; $('foto').hidden = false;
    this.photoUntil = performance.now() + 6500;
  }

  load(w: World) {
    $('foto').hidden = true;
    const def = w.island.def;
    this.top = def.peak + 1;
    for (const m of this.marks) m.el.remove();
    this.marks = def.seaLevels.slice(1, sinks(def) ? -1 : undefined).map((level, i) => {
      const el = document.createElement('p');
      el.textContent = `Nach Nacht ${i + 1}`;
      $('pegel').append(el);
      return { el, level, night: i };
    });
    const last = document.createElement('p');
    last.textContent = `Nacht ${def.waves.length}: alles`;
    $('pegel').append(...(sinks(def) ? [last] : []), this.you);
    if (sinks(def)) this.marks.push({ el: last, level: def.peak + 0.4, night: def.waves.length - 1 });
    this.boatKey = 'neu';
    $('meldungen').textContent = ''; this.waiting = [];
    $('brief').hidden = true;
  }

  private waiting: HTMLElement[] = [];
  /** Höchstens zwei Meldungen auf einmal, damit das Bild frei bleibt. Weitere kommen danach. */
  toast(text: string, danger = false, award = false) {
    const p = document.createElement('p');
    p.textContent = text;
    if (danger) p.className = 'gefahr';
    if (award) p.className = 'erfolg';
    if (danger || award) this.waiting.unshift(p); else this.waiting.push(p);
    // Staut es sich, ist das Älteste nicht mehr aktuell.
    if (this.waiting.length > 4) this.waiting.splice(1, 1);
    this.nextToast();
  }
  private nextToast() {
    const box = $('meldungen');
    while (box.children.length < 2 && this.waiting.length) {
      const p = this.waiting.shift()!;
      box.append(p);
      setTimeout(() => { p.remove(); this.nextToast(); }, p.className === 'erfolg' ? 7000 : this.waiting.length ? 3800 : 5000);
    }
  }

  /** Zeigt den Brief am Rand, ohne das Spiel anzuhalten. Er verschwindet nach der Lesezeit von selbst. */
  letter(l: Letter, time: number) {
    const el = $('brief'), key = document.createElement('i');
    key.textContent = 'L: weglegen';
    el.className = `brief ${l.from}`;
    el.replaceChildren(...letterParts(l), key);
    el.hidden = false;
    this.letterUntil = time + 8 + l.text.split(' ').length * 0.4;
  }
  /** Legt den offenen Brief weg. false, wenn keiner offen war. */
  dropLetter(): boolean {
    const open = !$('brief').hidden;
    $('brief').hidden = true;
    return open;
  }

  private goal(g: Game, night: boolean): string {
    const boat = boatOf(g), m = g.mission;
    if (m && m.id !== 'rush') return MISSION[m.id].hud(progress(g), m.need);
    if (boat?.leak) return GOAL.leak;
    if (boat && boat.stage! >= boatStages(g).length) return GOAL.sail;
    if (night) return GOAL.night;
    if (!g.tools.length && !boat) return g.items.wood < 3 ? GOAL.wood : GOAL.tool;
    const jungle = g.islandIndex === 1, volcano = g.islandIndex === 2, shroom = g.islandIndex === 3;
    if (volcano && !g.tools.includes('pick')) return GOAL.pick;
    if ((jungle || shroom) && !g.tools.includes('axe')) return GOAL.axe;
    if (!boat) return GOAL.boat;
    if (boat.stage === 0) return jungle ? GOAL.hullHard : shroom ? GOAL.hullShroom : volcano ? GOAL.hullGlass : GOAL.hull;
    const parts = missing(g, boat).wreck ?? 0;
    if (parts > g.items.wreck) return g.drops.some((d) => d.item === 'wreck') ? GOAL.wreck : GOAL.protect;
    return GOAL.finish;
  }

  update(g: Game, w: World, building: BuildId | null, problem: PlaceProblem) {
    const def = w.island.def, c = clockAt(def, g.time), last = c.day === def.waves.length - 1, lastNight = last && sinks(def), t = clockText(c.secondsLeft);
    $('uhr-tag').textContent = c.night ? TEXT.night(c.day + 1) : TEXT.day(c.day + 1);
    $('uhr-rest').textContent = c.night ? (lastNight ? TEXT.sinking(t) : last && !g.mission?.need ? MISSIONS_TEXT.rescue(t) : TEXT.nightLeft(t)) : lastNight ? TEXT.lastFloodIn(t) : TEXT.floodIn(t);
    $('uhr-balken').style.width = `${(1 - c.progress) * 100}%`;
    $('uhr').className = (c.night ? 'nacht' : '') + (!c.night && c.secondsLeft < 30 ? ' eilig' : '');

    const sky = weatherOf(g, c.day, true), here = c.night ? sky : weatherOf(g, c.day, false), text = c.night || here !== 'clear' ? TEXT.weather[here] : '';
    const evening = eveningOf(g, c.day), motto = evening ? EVENING_TEXT[evening].name : '';
    const ahead = c.night ? motto : sky !== 'clear' || motto ? TEXT.forecast([motto, sky === 'clear' ? '' : TEXT.weather[sky]].filter(Boolean).join(', ')) : '';
    $('uhr-wetter').textContent = [text, ahead].filter(Boolean).join(' · ');
    $('uhr-wetter').hidden = !text && !ahead;
    const trip = $('uhr-reise');
    trip.hidden = !g.trip && !g.mission;
    if (g.mission) {
      const text = MISSIONS_TEXT.hud(g.mission.level);
      if (trip.textContent !== text) trip.textContent = text;
      trip.title = MISSION[g.mission.id].name;
    }
    if (g.trip) {
      const text = TRIP.hud(g.trip.level, tripSums(g).nights);
      if (trip.textContent !== text) trip.textContent = text;
      trip.title = TRIP.hudTitle(MOTTO[g.trip.motto].name);
    }

    const at = (h: number) => 100 - Math.max(0, Math.min(1, h / this.top)) * 100;
    const sea = seaLevel(def, g.time);
    $('pegel-wasser').style.height = `${100 - at(sea)}%`;
    for (const m of this.marks) {
      m.el.style.top = `${at(m.level)}%`;
      m.el.className = m.night === c.day ? 'naechste' : '';
      m.el.hidden = m.night < c.day;
    }
    const ground = Math.max(sea, heightAt(w.island.heights, g.player.x, g.player.y));
    this.you.style.top = `${at(ground)}%`;
    // „Du“ rückt nach rechts, wenn es sonst eine Flutmarke verdecken würde.
    this.you.style.left = this.marks.some((m) => !m.el.hidden && Math.abs(at(m.level) - at(ground)) < 9) ? '150px' : '38px';

    for (const [id, v] of [['leben', g.player.health], ['hunger', g.player.hunger]] as const) {
      $(id).style.width = `${v}%`;
      $(id).parentElement!.parentElement!.classList.toggle('knapp', v < 30);
    }
    const wait = Math.min(1, (g.time - g.player.dashAt) / dashWait(g));
    $('rolle').style.width = `${Math.max(0, wait) * 100}%`;
    const boss = g.crabs.find((q) => q.kind === 'boss');
    $('boss').hidden = !boss;
    $('boss').className = boss?.rage ? 'wut' : '';
    if (boss) { $('boss-name').textContent = BOSS_TEXT[LOOKS.indexOf(boss.look ?? w.island.def.look)]; $('boss-leben').style.width = `${(boss.hp / boss.max!) * 100}%`; }
    const perks = g.perks.join();
    if ($('souvenirs').dataset.now !== perks) {
      $('souvenirs').dataset.now = perks;
      $('souvenirs').replaceChildren(...g.perks.map((id) => { const s = document.createElement('span'); s.title = `${PERK_TEXT[id].name}: ${PERK_TEXT[id].text}`; s.append(icon(perkSprite(id), 72)); return s; }));
    }
    const wumms = g.player.wumms ?? 0, full = wumms >= 1;
    $('wumms').style.width = `${wumms * 100}%`;
    $('wumms-zeile').classList.toggle('voll', full);
    const wummsName = $('wumms-zeile').firstElementChild!, wummsText = full ? 'Taste C!' : 'Wumms';
    if (wummsName.textContent !== wummsText) wummsName.textContent = wummsText;
    const power = Math.max(0, (g.player.fed ?? -1) - g.time) / DISH.seconds;
    $('kraft-zeile').hidden = power <= 0;
    $('kraft').style.width = `${power * 100}%`;
    const food = edible(g), eat = $<HTMLButtonElement>('essen');
    eat.disabled = !food;
    eat.textContent = food === 'dish' ? 'F: Grillteller essen' : food ? `F: ${ITEM[food]} essen` : g.items.meat > 0 ? 'Fleisch nur am Feuer' : 'Nichts zu essen';
    for (const [i, s] of this.stock) {
      const v = String(g.items[i]);
      if (s.value.data !== v) s.value.data = v;
    }
    this.stock.get('wreck')!.box.hidden = g.items.wreck === 0;
    this.stock.get('hardwood')!.box.hidden = g.items.hardwood === 0 && g.islandIndex !== 1 && g.islandIndex !== 3;
    this.stock.get('obsidian')!.box.hidden = g.items.obsidian === 0 && g.islandIndex !== 2;
    this.stock.get('nut')!.box.hidden = !g.items.nut;
    this.stock.get('meat')!.box.hidden = g.items.meat === 0;

    for (const { slot, el, costs, better } of this.slots) {
      el.hidden = !slotShown(g, slot);
      const have = slot.tool ? g.tools.includes(slot.tool) : slot.build === 'boat' && !!boatOf(g);
      const locked = !!slot.build && !known(g, slot.build);
      const poor = !have && costs.some(([i, n]) => g.items[i] < n);
      el.classList.toggle('hat', have);
      el.classList.toggle('zu', locked);
      el.classList.toggle('arm', poor && !locked);
      el.classList.toggle('gewaehlt', !!slot.build && slot.build === building);
      for (const [i, n, s] of costs) s.className = !have && g.items[i] < n ? 'fehlt' : '';
      if (!better || !slot.tool) { (el.querySelector('small') as HTMLElement).style.visibility = have ? 'hidden' : ''; continue; }
      // Vorhandenes Werkzeug zeigt, was die Verbesserung kostet.
      const fine = have && isHoned(g, slot.tool);
      for (const [i, n, s] of better.costs) s.className = g.items[i] < n ? 'fehlt' : '';
      el.classList.toggle('verbessern', have && !fine && better.costs.every(([i, n]) => g.items[i] >= n));
      el.classList.toggle('edel', fine);
      if (fine !== better.honed || el.dataset.have !== String(have)) {
        better.honed = fine;
        el.dataset.have = String(have);
        const old = el.querySelector(':scope > canvas')!, text = have ? HONED_TOOL[slot.tool] : TOOL[slot.tool];
        old.replaceWith(toolIcon(slot.tool, fine));
        el.querySelector('em')!.replaceChildren(Object.assign(document.createElement('b'), { textContent: have && !fine ? `Verbessern: ${text.name}` : text.name }), text.info);
        el.setAttribute('aria-label', text.name);
      }
    }

    if (g.time > this.letterUntil) $('brief').hidden = true;
    if (performance.now() > this.photoUntil) $('foto').hidden = true;
    const goal = this.goal(g, c.night), flut = $('flut');
    flut.hidden = !canRush(g, w);
    const label = g.rush ? TEXT.rushStop : TEXT.rush;
    if (flut.textContent !== label) flut.textContent = label;
    // Leuchtet, wenn bis zur Nacht nichts Nötiges mehr zu tun ist.
    flut.className = goal === GOAL.protect ? 'bereit' : '';
    const job = g.task, tip = g.mission ? MISSION[g.mission.id].tip : job && !job.done ? `${TASKS[job.kind].name}: ${TASKS[job.kind].text(job.have, job.need)}` : '';
    $('ziel-tipp').className = job && !g.mission ? 'programm' : '';
    if ($('ziel-tipp').textContent !== tip) $('ziel-tipp').textContent = tip;
    if ($('ziel-text').textContent !== goal) $('ziel-text').textContent = goal;
    this.boat(g);
    this.prompt(g, w, building, problem);
  }

  private boat(g: Game) {
    const boat = boatOf(g);
    const key = boat ? JSON.stringify([boat.stage, boat.stock, g.items]) : '';
    if (key === this.boatKey) return;
    this.boatKey = key;
    $('boot').replaceChildren(...(boat ? STAGES : []).map((name, n) => {
      const li = document.createElement('li'), b = document.createElement('b');
      b.textContent = name;
      li.append(b);
      if (n < boat!.stage!) { li.className = 'fertig'; li.append('fertig'); return li; }
      for (const [i, need] of list(boatStages(g)[n])) {
        const s = document.createElement('span'), have = n === boat!.stage ? (boat!.stock![i] ?? 0) + g.items[i] : 0;
        s.append(icon(itemSprite(i), 44), n === boat!.stage ? `${Math.min(have, need)}/${need}` : String(need));
        if (have >= need) s.className = 'da';
        s.title = ITEM[i];
        li.append(s);
      }
      return li;
    }));
  }

  private prompt(g: Game, w: World, building: BuildId | null, problem: PlaceProblem) {
    const el = $('hinweis');
    let key = '', text = '', bad = false;
    if (building) {
      if (problem) { text = PROBLEM[problem]; bad = true; }
      else {
        text = `${BUILD[building].name} setzen: Linksklick. Fertig: Rechtsklick.`;
      }
    } else {
      const act = interaction(g, w);
      if (act) {
        bad = 'ready' in act && !act.ready;
        if (act.kind === 'deliver' && !act.ready) text = PROMPT.deliverNone;
        else {
          key = 'E';
          const cost = act.kind === 'leak' ? BOAT_LEAK : 'cost' in act ? act.cost : null;
          const holds = act.kind === 'chest' ? g.objects.find((o) => o.id === act.id)?.holds : undefined;
          text = (holds === 'luggage' || holds === 'parcel' || holds === 'treasure' ? PROMPT[holds] : PROMPT[act.kind]) + (cost ? ` (${list(cost).map(([i, n]) => `${n} ${ITEM[i]}`).join(', ')})` : '');
          if (cost) bad = !canPay(g, cost);
        }
      }
    }
    // Verstärken steht dort, wo E nichts Dringenderes zu tun hat.
    const up = text ? null : upgradable(g);
    if (up?.ready) { key = 'V'; text = `${PROMPT.upgrade} (${list(up.cost).map(([i, n]) => `${n} ${ITEM[i]}`).join(', ')})`; }
    el.hidden = !text;
    const now = key + text + bad;
    if (el.dataset.now === now) return;
    el.dataset.now = now;
    el.className = bad ? 'schlecht' : '';
    el.replaceChildren(text);
    if (key) { const k = document.createElement('kbd'); k.textContent = key; el.prepend(k); }
  }
}
