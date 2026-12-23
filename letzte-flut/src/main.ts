import { BUILDS, MAP, type BuildId, type Item } from './logic/balance';
import { boatOf, centerOf, craft, demolish, eat, interact, place, placeProblem, upgrade } from './logic/actions';
import { applyBonus, MISSION_STAMPS, stampsFor, type StampFor, total } from './logic/bonus';
import { clockAt } from './logic/clock';
import { tileHeight } from './logic/island';
import { canRush, swingTarget, toggleRush, update, type Input } from './logic/sim';
import { clearGame, loadGame, loadProfile, recordEscape, recordMission, recordTrip, keepPlans, saveGame, saveProfile, slotOf, takeLetter, toolsFor, type Ending } from './logic/save';
import { nextTrip, startTrip } from './logic/endless';
import { LOOKS, SECRET, sinks, type IslandDef } from './logic/islands';
import { startMission, type Level, type MissionId } from './logic/missions';
import { MISSION, MISSIONS_TEXT } from './texts/missionen';
import { newGame, type Game, type GameEvent, type World } from './logic/state';
import { Renderer } from './render/renderer';
import { Sound } from './audio';
import { $, Hud, SLOTS, slotShown, type Slot } from './ui/hud';
import { award } from './logic/achievements';
import { addAwards, addStamps, awardText, hidePanel, showChoice, showEnd, showEnding, showMenu, showMissionEnd, showMissions, showOffer, showPause, showTrip, showTripEnd } from './ui/panel';
import { LETTERS, MOTTO } from './texts/briefe';
import { endScene, type EndScene } from './ui/ending';
import { eveningNow } from './logic/evening';
import { weatherNow, weatherStrength } from './logic/weather';
import { triedBy } from './logic/guide';
import { isFestive, season } from './logic/season';
import { GADGET } from './logic/gadgets';
import { choosePerk, has, type PerkId } from './logic/perks';
import { BOSS_HINT, BOSS_ROLE, BOSS_TEXT, PERK_TEXT } from './texts/souvenirs';
import { IslandMap } from './ui/map';
import { BALL_TEXT, BUILD, DIVE_TEXT, TAXI_TEXT, EVENING_TEXT, HONED_TOOL, ISLAND, ITEM, PEST_TEXT, SAIL_TEXT, TASKS, TASK_TEXT, TEXT } from './texts/de';
import { PHOTO_TEXT } from './texts/sights';
import { startVoyage, stepVoyage, unload, type Voyage } from './logic/voyage';
import { giveUp, startDive, stepDive, surfaced, type Dive } from './logic/dive';
import { sailNote, hideSail, showDive, showSail, updateDive, updateSail } from './ui/sail';

const store = (() => { try { return window.localStorage; } catch { return null; } })();
const params = new URLSearchParams(location.search);
season.festive = params.has('fest') || (!params.has('test') && isFestive(new Date()));
const profile = loadProfile(store);
const canvas = $<HTMLCanvasElement>('bild');
const renderer = new Renderer(canvas);
renderer.look = profile.look;
const sound = new Sound(profile.muted, profile.music);
const hud = new Hud(chooseSlot);

let game: Game, world: World;
const map = new IslandMap($('karte') as HTMLCanvasElement);
$('karte-knopf').onclick = () => { map.toggle(); $('karte-knopf').blur(); };
let mode: 'menu' | 'play' | 'pause' | 'end' | 'choice' | 'sail' | 'dive' = 'menu';
let building: BuildId | null = null;
let shoalHint = false, wummsHint = false, buoyHint = false, taxiHint = false, nutHint = false, dodgeHint = false;
let savedAt = 0, axeHintAt = -9;
const keys = new Set<string>();
const mouse = { x: innerWidth / 2, y: innerHeight / 2, down: false };

/** Schlussbild: das Meer sinkt oder steigt hinter dem Text. */
let scene: EndScene | null = null;

function use(g: Game, w: World) {
  scene = null;
  game = g;
  world = w;
  building = null;
  renderer.load(w, g);
  hud.load(w);
}
const freshSeed = () => Number(params.get('seed')) || Math.floor(Math.random() * 1e9);

function play() {
  mode = 'play';
  savedAt = game.time;
  mouse.down = false;
  keys.clear();
  $('hud').hidden = false;
  hidePanel();
  (document.activeElement as HTMLElement | null)?.blur();
  window.focus();
  sound.start();
  sound.setQuiet(false);
  if (game.offer && game.phase === 'playing') offer('morning');
}
/** Ein Souvenir aussuchen. Das Spiel wartet. */
let offeredAt = 0;
function offer(from: 'morning' | 'loot' | 'trade' | 'treasure' | 'photos') {
  mode = 'choice';
  offeredAt = performance.now();
  mouse.down = false;
  keys.clear();
  building = null;
  saveGame(store, game);
  showOffer(game, from, choose);
}
function choose(id: PerkId | undefined) {
  // Ein kurzer Riegel, damit ein Klick aus dem Kampf nichts auswählt.
  if (mode !== 'choice' || !id || performance.now() - offeredAt < 450 || !choosePerk(game, id)) return;
  $('wahl').hidden = true;
  mode = 'play';
  sound.award();
  hud.toast(`${PERK_TEXT[id].name}: ${PERK_TEXT[id].text}`);
  saveGame(store, game);
  (document.activeElement as HTMLElement | null)?.blur();
  if (game.offer) offer('loot');
}
const packed = <T extends { game: Game }>(n: T): T => { applyBonus(n.game, profile.bonus); return n; };
const fresh = (island: number) => packed(newGame(island, freshSeed(), profile.plans, toolsFor(profile, island)));
/** Überfahrt zur nächsten Insel. Was an Bord ist, liegt danach in den Taschen. */
let voyage: { v: Voyage; next: { game: Game; world: World }; then: () => void } | null = null;
function sail(next: { game: Game; world: World }, level: number, then: () => void) {
  const def = next.world.island.def;
  voyage = { v: startVoyage(next.game.islandIndex, def.look, next.game.seed, level), next, then };
  mode = 'sail';
  mouse.down = false;
  keys.clear();
  scene = null;
  $('hud').hidden = true;
  hidePanel();
  (document.activeElement as HTMLElement | null)?.blur();
  renderer.loadSea(def.look);
  showSail(ISLAND[def.id].name, landed);
  sound.start();
  sound.setQuiet(false);
  sound.setRain(0);
  sound.setSea(1);
}
function landed() {
  if (!voyage) return;
  const { v, next, then } = voyage;
  voyage = null;
  hideSail();
  sound.setSea(0);
  unload(v, next.game);
  then();
  const loot = (Object.entries(v.loot) as [Item, number][]).map(([i, n]) => `${n} ${ITEM[i]}`).join(', ');
  hud.toast(v.phase === 'wrecked' ? SAIL_TEXT.wrecked : SAIL_TEXT.done(loot));
}
/** Tauchgang an der Boje. Die Insel wartet so lange. */
let dive: { d: Dive; quit: boolean } | null = null;
function plunge() {
  dive = { d: startDive(world.island.def.look, game.seed + (game.buoyDay ?? 0) * 31, has(game, 'snorkel') ? GADGET.lungs : 1), quit: false };
  mode = 'dive';
  mouse.down = false;
  keys.clear();
  building = null;
  $('hud').hidden = true;
  renderer.startDive();
  showDive(dive.d.place, quitDive);
  sound.setRain(0);
  sound.setSea(1);
  (document.activeElement as HTMLElement | null)?.blur();
}
function quitDive() {
  if (!dive || dive.d.phase !== 'diving') return;
  dive.quit = true;
  sound.dive(giveUp(dive.d));
}
function emerge() {
  const { d, quit } = dive!;
  dive = null;
  hideSail();
  sound.setSea(0);
  surfaced(d, game, quit);
  mode = 'play';
  keys.clear();
  $('hud').hidden = false;
  const loot = (Object.entries(d.loot) as [Item, number][]).map(([i, n]) => `${n} ${ITEM[i]}`).join(', ');
  hud.toast(quit ? DIVE_TEXT.gaveUp(loot) : d.phase === 'done' ? DIVE_TEXT.done(loot) : DIVE_TEXT.faint(loot));
  saveGame(store, game);
}
/** Nach einer Flucht und zum Geheimtipp geht es übers Meer, sonst direkt auf die Insel. */
function setOut(island: number) {
  if (island !== SECRET && !(game.phase === 'won' && island > game.islandIndex)) { startNew(island); return; }
  const n = fresh(island);
  sail(n, island, () => startNew(island, n));
}
function startNew(island: number, n = fresh(island)) {
  axeHintAt = -9;
  use(n.game, n.world);
  play();
  if (TEXT.arrive[island]) hud.toast(TEXT.arrive[island]);
  if (profile.letters[island] === 0) post();
}
/** Endlos-Insel betreten. Der Brief zur Ankunft nennt ihr Motto. */
function enterTrip(n: { game: Game; world: World }) {
  axeHintAt = -9;
  use(n.game, n.world);
  saveGame(store, game);
  play();
  const hint = TEXT.arrive[game.islandIndex];
  if (hint) hud.toast(hint);
  hud.letter(MOTTO[game.trip!.motto].letter, game.time);
  sound.letter();
}
const newTrip = () => enterTrip(packed(startTrip(freshSeed(), profile.plans)));
function tripMenu() {
  const saved = loadGame(store, 'trip');
  showTrip(profile, saved?.game ?? null, () => { use(saved!.game, saved!.world); play(); }, newTrip, menu);
}
function enterMission(id: MissionId, level: Level) {
  const n = startMission(id, level);
  axeHintAt = -9;
  use(n.game, n.world);
  saveGame(store, game);
  play();
  hud.letter(MISSION[id].letter, game.time);
  sound.letter();
}
function missionMenu() {
  const saved = loadGame(store, 'mission');
  showMissions(profile, saved?.game ?? null, () => { use(saved!.game, saved!.world); play(); }, enterMission, menu);
}
function finishMission() {
  const { id, level } = game.mission!, fresh = game.phase === 'won' && recordMission(profile, id, level), won = award(profile, game);
  const stamps: [StampFor, number][] = fresh ? [['mission', MISSION_STAMPS]] : [];
  profile.stamps += total(stamps);
  saveProfile(store, profile);
  depart(() => { showMissionEnd(game, fresh, enterMission, missionMenu, menu); addAwards(won); addStamps(stamps); });
}
/** Bringt den nächsten Brief dieser Insel, falls noch einer fehlt. */
function post() {
  if (game.trip || game.mission) return;
  const l = takeLetter(profile, game.islandIndex, LETTERS[game.islandIndex]);
  if (!l) return;
  saveProfile(store, profile);
  hud.letter(l, game.time);
  sound.letter();
}
function toggleLetter() {
  const last = game.trip ? MOTTO[game.trip.motto].letter : game.mission ? MISSION[game.mission.id].letter : LETTERS[game.islandIndex][profile.letters[game.islandIndex] - 1];
  if (!hud.dropLetter() && last) hud.letter(last, game.time);
}
function menu() {
  mode = 'menu';
  $('hud').hidden = true;
  const saved = loadGame(store);
  if (saved) use(saved.game, saved.world);
  else { const n = fresh(profile.reached); use(n.game, n.world); }
  // Auch ältere Fluchten und Enden zählen.
  if (award(profile, game).length) saveProfile(store, profile);
  showMenu(profile, saved ? play : null, setOut, () => showChoice(ending), tripMenu, missionMenu, () => saveProfile(store, profile));
}
function pause() {
  if (mode !== 'play') return;
  mode = 'pause';
  building = null;
  saveGame(store, game);
  sound.setQuiet(true);
  showPause(profile, play, menu, () => { profile.music = sound.musicOn = !profile.music; saveProfile(store, profile); });
}
/** Das Boot fährt ab, erst danach kommt die Endtafel. Klick oder Taste kürzt ab. */
let leaving: (() => void) | null = null;
const DEPART_SECONDS = 3.4;
function depart(then: () => void) {
  const boat = game.phase === 'won' && boatOf(game);
  $('hud').hidden = true;
  if (!boat || renderer.calm) { then(); return; }
  const m = centerOf(boat), out = Math.atan2(m.y - MAP / 2, m.x - MAP / 2);
  // Lieber zur Seite als senkrecht, dann sieht man das Segel.
  renderer.depart = { t: 0, angle: Math.atan2(Math.sin(out) * 0.7, Math.cos(out) || 1) };
  leaving = then;
}
function arrived() {
  const then = leaving;
  leaving = null;
  then?.();
}

function finish() {
  mode = 'end';
  clearGame(store, slotOf(game));
  if (game.trip) { finishTrip(); return; }
  if (game.mission) { finishMission(); return; }
  if (game.phase === 'won') recordEscape(profile, game);
  const stamps = stampsFor(game);
  profile.stamps += total(stamps);
  const won = award(profile, game);
  saveProfile(store, profile);
  depart(() => { showEnd(game, profile, setOut, menu, ending); addAwards(won); addStamps(stamps); });
}
function finishTrip() {
  const stamps = stampsFor(game);
  profile.stamps += total(stamps);
  const record = recordTrip(profile, game), won = award(profile, game);
  saveProfile(store, profile);
  const next = game.phase === 'won' ? packed(nextTrip(game, freshSeed())) : null;
  // Gleich speichern: Wer hier den Tab schließt, macht später auf der nächsten Insel weiter.
  if (next) saveGame(store, next.game);
  depart(() => { showTripEnd(game, profile, record, next?.game ?? null, next ? () => sail(next, next.game.trip!.level, () => enterTrip(next)) : newTrip, menu); addAwards(won); addStamps(stamps); });
}
function ending(e: Ending) {
  mode = 'end';
  if (!profile.endings.includes(e)) profile.endings.push(e);
  const won = award(profile, game);
  saveProfile(store, profile);
  const next = endScene(e);
  use(next.game, next.world);
  renderer.guests = next.guests;
  scene = next;
  sound.start();
  sound.setQuiet(false);
  sound.setSea(0);
  if (e === 'plug') sound.plop();
  showEnding(e, ending, menu);
  addAwards(won);
}

/** Neue Angreifer vorstellen, wenn sie auf dieser Insel zum ersten Mal kommen. */
function newcomers(night: number) {
  const { runners, hermits } = world.island.def, first = (list?: number[]) => list?.findIndex((n) => n > 0) === night;
  if (first(world.island.def.jellies)) hud.toast(TEXT.jellies);
  if (first(runners)) hud.toast(TEXT.runners);
  if (first(world.island.def.puffers)) hud.toast(TEXT.puffers);
  if (first(hermits)) hud.toast(TEXT.hermits);
}

function weatherToast() {
  const text = TEXT.weatherToast[weatherNow(game)];
  if (text) hud.toast(text);
}

function eveningToast() {
  const kind = eveningNow(game);
  if (kind) hud.toast(EVENING_TEXT[kind].toast);
}

function handle(events: GameEvent[]) {
  if (!events.length) return;
  renderer.react(events, game);
  sound.play(events);
  for (const e of events) {
    const tried = triedBy(e);
    if (tried && !profile.tried.includes(tried)) { profile.tried.push(tried); saveProfile(store, profile); }
    switch (e.type) {
      case 'night': hud.toast(TEXT.nightToast(e.index, e.index === world.island.def.waves.length - 1 && sinks(world.island.def), world.island.def.frogs[e.index] > 0, world.island.def.brutes[e.index] > 0), true); sound.setSea(1); newcomers(e.index); weatherToast(); eveningToast(); break;
      case 'cleared': hud.toast(TEXT.allBeaten); break;
      case 'task': {
        const name = game.task ? TASKS[game.task.kind].name : '';
        if (e.what === 'new') hud.toast(TASK_TEXT.fresh(name));
        else if (e.what === 'done') hud.toast(TASK_TEXT.done(name));
        else if (e.what === 'late') hud.toast(TASK_TEXT.late);
        break;
      }
      case 'fish': shoalHint = true; break;
      case 'dodge': if (game.dodges === 1 && !dodgeHint) { dodgeHint = true; hud.toast(TEXT.dodge); } break;
      case 'gull': if (e.what !== 'peck') hud.toast(TEXT.gull[e.what]); break;
      case 'gain': if (e.items.nut && game.items.nut === 1 && !nutHint) { nutHint = true; hud.toast(TEXT.nut); } break;
      case 'day': hud.toast(TEXT.dayToast); sound.setSea(0); weatherToast(); break;
      case 'wreck': hud.toast(TEXT.wreck(e.count)); break;
      case 'plan':
        hud.toast(e.known ? TEXT.planKnown : TEXT.plan(BUILD[e.plan].name));
        profile.plans = keepPlans(game.plans);
        saveProfile(store, profile);
        post();
        break;
      case 'needTool': if (game.time - axeHintAt > 6) { axeHintAt = game.time; hud.toast(TEXT.needTool(e.tool)); } break;
      case 'boss': enter(LOOKS.indexOf(e.look)); hud.toast(`${BOSS_TEXT[LOOKS.indexOf(e.look)]} kommt an Land! ${BOSS_HINT[LOOKS.indexOf(e.look)]}`, true); break;
      case 'bossDead':
        hud.toast(TEXT.bossDead);
        if (e.plan) hud.toast(TEXT.bossPlan);
        if (!game.mission) profile.plans = keepPlans(game.plans);
        if (!game.mission && !profile.bosses.includes(game.islandIndex)) profile.bosses.push(game.islandIndex);
        saveProfile(store, profile);
        break;
      case 'visit': hud.toast(TEXT.visit[e.kind]); break;
      case 'treasure': if (e.what !== 'dig') hud.toast(TEXT.treasure[e.what]); break;
      case 'photo': hud.photo(e.sight, e.count, profile.look, world.island.def.look); if (e.all) hud.toast(PHOTO_TEXT.all, false, true); else if (e.count === 1) hud.toast(PHOTO_TEXT.first); break;
      case 'shark': if (e.what === 'comes') hud.toast(TEXT.shark, true); break;
      case 'eat': if (e.dish) hud.toast(TEXT.dish, false, true); break;
      case 'pest': if (e.what === 'comes') hud.toast(`${PEST_TEXT[e.pest].name}: ${PEST_TEXT[e.pest].hint}`, true); break;
      case 'insured': hud.toast(TEXT.insured, true); break;
      case 'service': hud.toast(TEXT.service); break;
      case 'dive': plunge(); break;
      case 'ball': if (e.what === 'near') hud.toast(BALL_TEXT.near); break;
      case 'taxi': if (e.what === 'here') { if (!taxiHint) { taxiHint = true; hud.toast(TAXI_TEXT.here); } } else if (e.what !== 'ram') hud.toast(TAXI_TEXT[e.what]); break;
      case 'buoy': if (!buoyHint) { buoyHint = true; hud.toast(DIVE_TEXT.buoy); } break;
      case 'splash': if (e.hits >= 5) hud.toast(TEXT.splash(e.hits), false, true); break;
      case 'honed': hud.toast(TEXT.honed(HONED_TOOL[e.tool].name), false, true); break;
      case 'rage': hud.toast(TEXT.rage, true); break;
      case 'goldGone': hud.toast(TEXT.goldGone); break;
      case 'goldCaught': hud.toast(TEXT.goldCaught); break;
      case 'parcel': hud.toast(TEXT.parcel); break;
      case 'supplies': hud.toast(TEXT.supplies); post(); break;
      case 'luggage': hud.toast(MISSIONS_TEXT.luggage(e.found, game.mission!.need)); break;
      case 'boatStage': hud.toast(TEXT.stage(e.stage)); break;
      case 'boatDamaged': hud.toast(TEXT.leak, true); break;
      case 'fireOut': hud.toast(TEXT.fireOut, true); break;
      case 'end': finish(); break;
    }
  }
  if (mode !== 'play') return;
  const won = award(profile, game);
  if (won.length) {
    saveProfile(store, profile);
    for (const a of won) hud.toast(awardText(a), false, true);
    sound.award();
  }
  if (game.offer && game.phase === 'playing') offer(events.some((e) => e.type === 'bossDead') ? 'loot' : events.some((e) => e.type === 'photo') ? 'photos' : events.some((e) => e.type === 'treasure') ? 'treasure' : events.some((e) => e.type === 'traded') ? 'trade' : 'morning');
}

function chooseSlot(s: Slot | undefined) {
  if (mode !== 'play' || !s) return;
  if (s.tool) {
    building = null;
    const made = craft(game, s.tool);
    handle(made);
    if (s.tool === 'board' && made.some((e) => e.type === 'crafted')) hud.toast(TEXT.board);
    return;
  }
  building = building === s.build ? null : s.build!;
}
/** Feld unter der Maus. Größere Bauteile sitzen mittig darauf. */
function ghost() {
  if (!building) return null;
  const at = renderer.toWorld(mouse.x, mouse.y), d = BUILDS[building];
  return { kind: building, tx: Math.floor(at.x - (d.w - 1) / 2), ty: Math.floor(at.y - (d.h - 1) / 2) };
}
function build() {
  const spot = ghost()!;
  const events = place(game, world, spot.kind, spot.tx, spot.ty);
  handle(events);
  if (!events.length) return;
  if (spot.kind === 'boat') {
    building = null;
    const def = world.island.def, h = tileHeight(world.island.heights, spot.tx + 1, spot.ty + 1);
    const night = def.seaLevels.findIndex((l, i) => i > clockAt(def, game.time).day && l > h);
    if (night > 0 && night < def.waves.length) hud.toast(TEXT.boatLow(night), true);
  }
}

addEventListener('resize', () => renderer.resize());
addEventListener('keydown', (e) => {
  if (e.ctrlKey || e.metaKey || e.altKey) return;
  if (e.code === 'KeyM' && !e.repeat) { toggleSound(); return; }
  if (leaving) { if (!e.repeat && renderer.depart!.t > 0.6) arrived(); return; }
  if (mode === 'sail') {
    if (e.code === 'Escape' && !e.repeat) landed();
    else { if (e.code.startsWith('Arrow') || e.code === 'Space' || e.code === 'Tab') e.preventDefault(); keys.add(e.code); }
    return;
  }
  if (mode === 'dive') {
    if (e.code === 'Escape' && !e.repeat) quitDive();
    else { if (e.code.startsWith('Arrow') || e.code === 'Space' || e.code === 'Tab') e.preventDefault(); keys.add(e.code); }
    return;
  }
  if (mode === 'choice') { const n = /^(?:Digit|Numpad)([1-3])$/.exec(e.code); if (n && !e.repeat) choose(game.offer?.[Number(n[1]) - 1]); return; }
  if (e.code === 'Escape' && !e.repeat) {
    if (mode === 'pause') play();
    else if (building) building = null;
    else pause();
    return;
  }
  if (mode !== 'play') return;
  if (e.code.startsWith('Arrow') || e.code === 'Space' || e.code === 'Tab') e.preventDefault();
  keys.add(e.code);
  if (e.repeat) return;
  if (entrance !== null) { if (entrance > 0.5) entered(); return; }
  const slot = /^(Digit|Numpad)([0-9])$/.exec(e.code);
  if (slot) chooseSlot(SLOTS.find((s) => s.key === Number(slot[2]) && slotShown(game, s)));
  else if (e.code === 'KeyR' || e.code === 'KeyG' || e.code === 'KeyB') chooseSlot(SLOTS.find((s) => s.key === e.code.slice(3) && slotShown(game, s)));
  else if (e.code === 'KeyK' && !e.repeat) map.toggle();
  else if (e.code === 'KeyE') handle(interact(game, world));
  else if (e.code === 'KeyV') handle(upgrade(game));
  else if (e.code === 'KeyN') callFlood();
  else if (e.code === 'KeyL') toggleLetter();
  else if (e.code === 'KeyF') handle(eat(game));
});
addEventListener('keyup', (e) => keys.delete(e.code));
addEventListener('blur', () => { keys.clear(); mouse.down = false; pause(); });
document.addEventListener('visibilitychange', () => document.hidden && pause());
addEventListener('mousemove', (e) => { mouse.x = e.clientX; mouse.y = e.clientY; });
canvas.addEventListener('mousedown', (e) => {
  if (mode !== 'play') return;
  if (entrance !== null) { if (entrance > 0.5) entered(); return; }
  if (e.button === 0) { mouse.down = true; if (building) build(); }
  if (e.button === 2) {
    if (building) building = null;
    else { const at = renderer.toWorld(e.clientX, e.clientY); handle(demolish(game, world, Math.floor(at.x), Math.floor(at.y))); }
  }
});
addEventListener('mouseup', () => (mouse.down = false));
addEventListener('contextmenu', (e) => e.preventDefault());

function toggleSound() {
  profile.muted = !profile.muted;
  sound.setMuted(profile.muted);
  saveProfile(store, profile);
  $('ton').textContent = profile.muted ? 'Ton an' : 'Ton aus';
}
$('ton').textContent = profile.muted ? 'Ton an' : 'Ton aus';
$('ton').onclick = () => { toggleSound(); $('ton').blur(); };
$('pause-knopf').onclick = pause;
$('flut').onclick = () => { callFlood(); $('flut').blur(); };
function callFlood() {
  if (mode === 'play' && canRush(game, world) && toggleRush(game, world)) hud.toast(TEXT.rushOn);
}
$('essen').onclick = () => { if (mode === 'play') handle(eat(game)); $('essen').blur(); };

function input(): Input {
  const on = (...codes: string[]) => (codes.some((c) => keys.has(c)) ? 1 : 0);
  const i: Input = {
    dx: on('KeyD', 'ArrowRight') - on('KeyA', 'ArrowLeft'), dy: on('KeyS', 'ArrowDown') - on('KeyW', 'ArrowUp'),
    swing: false, aim: null, dash: !!on('ShiftLeft', 'ShiftRight'),
  };
  const p = game.player;
  if (on('KeyQ')) {
    const at = renderer.toWorld(mouse.x, mouse.y);
    i.sling = Math.atan2(at.y - p.y, at.x - p.x);
    i.aim = i.sling;
  }
  if (on('KeyC')) i.splash = true;
  if (on('KeyT')) i.toss = renderer.toWorld(mouse.x, mouse.y);
  if (mouse.down && !building) {
    const at = renderer.toWorld(mouse.x, mouse.y);
    i.swing = true;
    i.aim = Math.atan2(at.y - p.y, at.x - p.x);
  } else if (on('Space')) {
    // Ohne Maus zielt der Schlag selbst auf das Nächstliegende.
    i.swing = true;
    const facing = p.facing;
    let best = Infinity;
    for (let a = 0; a < 8; a++) {
      p.facing = facing + (a * Math.PI) / 4;
      const t = swingTarget(game);
      const spots = t.crabs.length ? t.crabs : t.object ? [{ x: t.object.tx + 0.5, y: t.object.ty + 0.5 }] : [];
      for (const s of spots) {
        const d = Math.hypot(s.x - p.x, s.y - p.y) + (t.crabs.length ? 0 : 5);
        if (d < best) { best = d; i.aim = Math.atan2(s.y - p.y, s.x - p.x); }
      }
    }
    p.facing = facing;
  }
  return i;
}

/** Tag, Nacht oder Boss. Nach einer Niederlage und im Menü bleibt nur das Meer. */
function mood() {
  if (mode === 'sail') return voyage!.v.look === 'glow' ? 'night' : 'day';
  if (mode === 'menu' || mode === 'pause' || (mode === 'end' && game.phase === 'lost')) return null;
  if (game.phase === 'playing' && game.crabs.some((c) => c.kind === 'boss')) return 'boss';
  if (game.phase === 'playing' && eveningNow(game) === 'disco') return 'disco';
  return game.phase === 'playing' && clockAt(world.island.def, game.time).night ? 'night' : 'day';
}

/** Auftritt eines Bosses: Das Spiel hält kurz an, die Kamera fährt hin. Jede Taste überspringt. */
const ENTRANCE = 2.9;
let entrance: number | null = null;
function enter(look: number) {
  const boss = game.crabs.find((c) => c.kind === 'boss');
  if (!boss || mode !== 'play') return;
  entrance = 0;
  building = null;
  renderer.focus = boss;
  const box = $('auftritt');
  box.querySelector('strong')!.textContent = BOSS_TEXT[look];
  box.querySelector('span')!.textContent = BOSS_ROLE[look];
  box.hidden = false;
}
function entered() {
  entrance = null;
  renderer.focus = null;
  $('auftritt').hidden = true;
}

const STEP = 1 / 60;
let before = performance.now(), rest = 0;
function frame(now: number) {
  const dt = Math.min(0.1, (now - before) / 1000);
  before = now;
  if (entrance !== null) {
    if (mode === 'play') { entrance += dt; renderer.stage = entrance; }
    if (entrance > ENTRANCE || (mode !== 'play' && mode !== 'pause')) entered();
  } else if (mode === 'play') {
    // Ein kurzer Stillstand macht starke Treffer spürbar.
    const hold = renderer.calm ? 0 : Math.min(dt, renderer.freeze);
    renderer.freeze -= hold;
    const slow = !renderer.calm && renderer.slowmo > 0;
    renderer.slowmo = Math.max(0, renderer.slowmo - dt);
    rest += (dt - hold) * (slow ? 0.35 : 1);
    const sky = weatherNow(game);
    sound.setRain(sky === 'rain' ? weatherStrength(game) * 0.7 : sky === 'storm' ? weatherStrength(game) : 0);
    while (rest >= STEP && mode === 'play') { rest -= STEP; handle(update(game, world, input(), STEP)); }
    if (!shoalHint && game.time > 18 && game.shoals?.some((q) => q.left > 0 && Math.hypot(q.x - game.player.x, q.y - game.player.y) < 5)) { shoalHint = true; hud.toast(TEXT.shoal); }
    if (!wummsHint && (game.player.wumms ?? 0) >= 1) { wummsHint = true; hud.toast(TEXT.wumms, false, true); }
    if (game.time - savedAt > 10) { savedAt = game.time; saveGame(store, game); }
  }
  sound.setMood(mood());
  if (voyage) {
    const { v } = voyage, i = input();
    // Im Hintergrund wartet das Boot.
    if (document.hasFocus() || params.has('test')) {
      const hold = Math.min(dt, renderer.freeze);
      renderer.freeze -= hold;
      rest += dt - hold;
      while (rest >= STEP) { rest -= STEP; const e = stepVoyage(v, { dx: i.dx, dy: i.dy, jump: keys.has('Space') || !!i.dash }, STEP); if (e.length) { renderer.reactSail(e); sound.sail(e); for (const q of e) if (q.type === 'kraken') sailNote(SAIL_TEXT.kraken[q.what]); } }
    }
    updateSail(v);
    renderer.renderVoyage(v, dt);
    if (v.endAt !== undefined && v.time >= v.endAt) landed();
    requestAnimationFrame(frame);
    return;
  }
  if (dive) {
    const { d } = dive, i = input();
    if (document.hasFocus() || params.has('test')) {
      const hold = renderer.calm ? 0 : Math.min(dt, renderer.freeze);
      renderer.freeze -= hold;
      rest += dt - hold;
      while (rest >= STEP) { rest -= STEP; const e = stepDive(d, { dx: i.dx, dy: i.dy, burst: !!i.dash || keys.has('Space') }, STEP); if (e.length) { renderer.reactDive(e); sound.dive(e); } }
    }
    updateDive(d);
    renderer.renderDive(d, dt);
    if (d.endAt !== undefined && d.time >= d.endAt) emerge();
    requestAnimationFrame(frame);
    return;
  }
  scene?.step(dt);
  if (leaving && renderer.depart && (renderer.depart.t += dt) > DEPART_SECONDS) arrived();
  const g = mode === 'play' ? ghost() : null;
  renderer.title = mode === 'menu';
  renderer.render(game, world, dt, g);
  if (mode === 'play') map.draw(game, world);
  if (mode === 'play') hud.update(game, world, building, g ? placeProblem(game, world, g.kind, g.tx, g.ty) : null);
  requestAnimationFrame(frame);
}

renderer.resize();
menu();
requestAnimationFrame(frame);

// Nur für den automatischen Durchlauf im Browser.
if (params.has('test')) {
  Object.assign(window, {
    spiel: {
      get game() { return game; }, get world() { return world; }, get mode() { return mode; }, get voyage() { return voyage?.v; }, get dive() { return dive?.d; }, sail(look: IslandDef['look'], level = 1) { const n = fresh(LOOKS.indexOf(look)); sail(n, level, () => startNew(LOOKS.indexOf(look), n)); }, get shader() { return renderer.shader; },
      skip(seconds: number) { for (let t = 0; t < seconds && mode === 'play'; t += STEP) handle(update(game, world, { dx: 0, dy: 0, swing: false, aim: null }, STEP)); },
      screen(x: number, y: number) { const o = renderer.toWorld(0, 0), k = innerWidth / canvas.width * renderer.unit; return { x: (x - o.x) * k, y: (y - o.y) * k }; },
    },
  });
}
