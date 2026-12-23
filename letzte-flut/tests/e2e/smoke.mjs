// Spielt das Spiel im echten Browser mit Maus und Tastatur an. Vorher: npm run build
import { createRequire } from 'node:module';
import { preview } from 'vite';
const { chromium } = createRequire(import.meta.url)('playwright');

const server = await preview({ preview: { port: 4199, strictPort: true } });
const errors = [];
let checks = 0;
const check = (ok, what) => { checks++; if (!ok) throw new Error(`Fehlgeschlagen: ${what}`); console.log(`ok  ${what}`); };
const browser = await chromium.launch();
try {
  const page = await browser.newPage({ viewport: { width: 1440, height: 810 } });
  page.on('pageerror', (e) => errors.push(e.message));
  const S = (fn, arg) => page.evaluate(fn, arg);
  const shot = (name) => page.screenshot({ path: new URL(`./${name}.png`, import.meta.url).pathname });
  const at = async (x, y) => { const q = await S(([a, b]) => window.spiel.screen(a, b), [x, y]); await page.mouse.move(q.x, q.y); return q; };
  /** Eine offene Souvenirwahl erledigen. */
  const pick = async () => { await page.waitForTimeout(550); while (await page.isVisible('#wahl')) { await page.keyboard.press('1'); await page.waitForTimeout(550); } };
  const click = async (x, y, button = 'left') => { const q = await at(x, y); await page.mouse.click(q.x, q.y, { button }); };

  await page.goto('http://localhost:4199/?test=1&seed=42');
  await page.click('text=Spiel starten');
  await page.waitForTimeout(300);
  await shot('1-start');
  check(await page.isVisible('#brief >> text=Willkommen im Paradies!'), 'Der erste Brief kommt bei der Ankunft');
  check((await S(() => window.spiel.mode)) === 'play', 'Der Brief hält das Spiel nicht an');
  await page.keyboard.press('l');
  check(!(await page.isVisible('#brief')), 'L legt den Brief weg');
  await S(() => { const g = window.spiel.game, o = g.objects.find((q) => q.kind === 'chest'); window.home = [g.player.x, g.player.y]; g.player.x = o.tx + 0.5; g.player.y = o.ty + 1.5; });
  await page.keyboard.press('e');
  check(await page.isVisible('#brief >> text=Unser Animationsteam'), 'In der Kiste liegt der nächste Brief');
  await S(() => { const g = window.spiel.game; [g.player.x, g.player.y] = window.home; Object.assign(g.items, { wood: 0, stone: 0, fiber: 0 }); });
  await page.waitForTimeout(700);

  await S(() => { const g = window.spiel.game, o = g.objects.find((q) => q.sight === 'sign'); g.player.x = o.tx + 0.5; g.player.y = o.ty + 1.8; });
  await page.waitForSelector('#foto:not([hidden])');
  check((await page.textContent('#foto')).includes('Foto 1 von 5'), 'Ein Foto vom Wegweiser');
  await S(() => { const g = window.spiel.game; [g.player.x, g.player.y] = window.home; Object.assign(g.items, { wood: 0, stone: 0, fiber: 0 }); });
  await page.waitForTimeout(300);

  const x0 = await S(() => window.spiel.game.player.x);
  await page.keyboard.down('a'); await page.waitForTimeout(500); await page.keyboard.up('a');
  check((await S(() => window.spiel.game.player.x)) < x0 - 0.8, 'Laufen mit A');

  // Zu einem Baum stellen und ihn mit gehaltener Maus fällen.
  const tree = await S(() => {
    const g = window.spiel.game, o = g.objects.find((q) => q.kind === 'tree');
    g.player.x = o.tx + 0.5; g.player.y = o.ty + 1.7;
    return { id: o.id, x: o.tx + 0.5, y: o.ty + 0.5 };
  });
  await page.waitForTimeout(900);
  await at(tree.x, tree.y); await page.mouse.down(); await page.waitForTimeout(3500); await page.mouse.up();
  check(await S((id) => window.spiel.game.items.wood === 6 && !window.spiel.game.objects.some((o) => o.id === id), tree.id), 'Baum fällen mit der Maus');

  await S(() => { Object.assign(window.spiel.game.items, { wood: 200, stone: 90, fiber: 90, berry: 4, wreck: 7 }); });
  for (const k of ['1', '2', '3']) await page.keyboard.press(k);
  check((await S(() => window.spiel.game.tools.join())) === 'axe,pick,spear', 'Werkzeuge mit 1 bis 3');

  // Freien Platz suchen und dort ein kleines Lager bauen.
  const spot = await S(() => {
    const { game: g } = window.spiel, busy = (x, y) => g.objects.some((o) => o.tx === x && o.ty === y);
    for (let r = 0; r < 14; r++) for (let y = 40 - r; y <= 40 + r; y++) for (let x = 40 - r; x <= 40 + r; x++) {
      let ok = true;
      for (let a = -1; a < 6 && ok; a++) for (let b = 0; b < 6 && ok; b++) ok = !busy(x + a, y + b);
      if (ok) { g.player.x = x + 2.5; g.player.y = y + 3.5; return { x, y }; }
    }
    // Sonst einen Platz freiräumen: Hier geht es nur um die Bedienung.
    g.objects = g.objects.filter((o) => Math.abs(o.tx - 40) > 7 || Math.abs(o.ty - 44) > 7);
    window.spiel.world.tiles = undefined;
    g.player.x = 40.5; g.player.y = 43.5;
    return { x: 38, y: 40 };
  });
  await page.waitForTimeout(1100);
  await page.keyboard.press('7'); await click(spot.x + 2.5, spot.y + 1.4);
  check(await S(() => window.spiel.game.buildings.some((b) => b.kind === 'boat')), 'Bootsgerüst setzen');
  await page.keyboard.press('6'); await click(spot.x + 0.5, spot.y + 3.5);
  await page.keyboard.press('4');
  for (const i of [0, 1, 3, 4]) await click(spot.x + i + 0.5, spot.y + 5.5);
  await page.keyboard.press('5'); await click(spot.x + 2.5, spot.y + 5.5); await click(spot.x + 2.5, spot.y + 4.5, 'right');
  check((await S(() => window.spiel.game.buildings.length)) === 7, 'Feuer, Palisaden und Tor setzen');
  await shot('2-lager');
  await click(spot.x + 0.5, spot.y + 5.5, 'right');
  check((await S(() => window.spiel.game.buildings.length)) === 6, 'Rechtsklick reißt ab');

  await page.keyboard.down('w'); await page.waitForTimeout(400); await page.keyboard.up('w');
  await page.keyboard.press('e');
  check((await S(() => window.spiel.game.buildings.find((b) => b.kind === 'boat').stage)) === 1, 'Boot beladen mit E');

  const hunger = await S(() => (window.spiel.game.player.hunger = 40));
  await page.keyboard.press('f');
  check((await S(() => window.spiel.game.player.hunger)) > hunger, 'Essen mit F');

  await S(() => {
    const g = window.spiel.game, b = g.buildings.find((o) => o.kind === 'palisade');
    Object.assign(g.items, { wood: 9, fiber: 9, stone: 9 });
    g.player.x = b.tx + 0.5; g.player.y = b.ty + 1.4;
  });
  await page.keyboard.press('v');
  check(await S(() => window.spiel.game.buildings.some((b) => b.strong)), 'V verstärkt ein Bauwerk');
  await S(() => { const g = window.spiel.game; g.items.berry = 4; g.gull = { x: g.player.x + 0.8, y: g.player.y, tame: false, peckAt: 0, left: true, day: 0 }; });
  await page.waitForSelector('text=Kevin füttern');
  await page.keyboard.press('e');
  check(await S(() => window.spiel.game.gull.tame), 'Kevin mit Beeren zähmen');
  // Angeln: einen Schwarm vor die Füße setzen, auswerfen, den Biss abpassen.
  await S(() => { const g = window.spiel.game; g.shoals = [{ x: g.player.x + 1.5, y: g.player.y + 1.5, left: 1 }]; });
  await page.waitForSelector('text=Angel auswerfen');
  await page.keyboard.press('e');
  await page.waitForFunction(() => window.spiel.game.line?.bit);
  await page.keyboard.press('e');
  await page.waitForTimeout(100);
  if (!(await S(() => window.spiel.game.fished))) { await S(() => { const g = window.spiel.game; if (g.line) { g.line.bit = true; g.line.biteAt = g.time; g.line.castAt = 0; } }); await page.keyboard.press('e'); }
  check(await S(() => window.spiel.game.fished === 1), 'Ein Fisch an der Angel');
  await page.keyboard.press('k');
  check(await page.isVisible('#karte'), 'K zeigt die Karte');
  await page.keyboard.press('k');
  check(!(await page.isVisible('#karte')), 'K schließt die Karte');

  await page.keyboard.press('Escape');
  check((await S(() => window.spiel.mode)) === 'pause', 'Pause mit Esc');
  await page.click('text=Musik aus');
  check(await page.isVisible('text=Musik an'), 'Musik lässt sich in der Pause abschalten');
  await page.click('text=Post (2 von 20)');
  check((await page.locator('#tafel .brief').count()) === 2, 'Gelesene Briefe stehen in der Post');
  await shot('13-post');
  await page.click('text=Zurück');
  const time = await S(() => window.spiel.game.time);
  await page.waitForTimeout(300);
  check((await S(() => window.spiel.game.time)) === time, 'In der Pause steht die Zeit');
  await page.reload();
  await page.click('text=Weiterspielen');
  check((await S(() => window.spiel.game.buildings.length)) === 6, 'Weiterspielen nach dem Neuladen');

  check(await page.isVisible('text=N: Flut jetzt rufen'), 'Der Knopf für die Flut');
  await page.keyboard.press('n');
  check(await page.isVisible('text=N: Doch noch warten'), 'N ruft die Flut');
  await page.waitForTimeout(500);
  await shot('27-flut-gerufen');
  await page.waitForFunction(() => window.spiel.game.time > 131, null, { timeout: 15000 });
  await page.waitForTimeout(700);
  check((await page.textContent('#uhr-tag')) === 'Nacht 1', 'Die Nacht beginnt');
  await S(() => { window.spiel.game.time = 188; window.spiel.game.spawned = 99; window.spiel.game.items.wreck = 0; window.spiel.skip(3); });
  check((await S(() => window.spiel.game.drops.filter((d) => d.item === 'wreck').length)) === 4, 'Morgens liegen Wrackteile am Ufer');
  await pick();
  await S(() => { const p = window.spiel.game.drops.find((d) => d.item === 'wreck'); window.spiel.game.player.x = p.x + 1.4; window.spiel.game.player.y = p.y; });
  await page.waitForTimeout(1200);
  await shot('3-ufer');

  await S(() => { const g = window.spiel.game, b = g.buildings.find((q) => q.kind === 'boat'); b.leak = false; g.player.x = b.tx + 1.5; g.player.y = b.ty + 2.5; Object.assign(g.items, { wood: 99, stone: 99, fiber: 99, wreck: 7 }); });
  await page.keyboard.press('e'); await page.keyboard.press('e');
  await page.waitForTimeout(1200);
  await shot('4-boot');
  await page.keyboard.press('e');
  await page.waitForFunction(() => window.spiel.mode !== 'end' || document.querySelector('#tafel h2'));
  check(await page.isVisible('text=Du bist entkommen!'), 'Ablegen und gewinnen');
  check(await page.isVisible('text=Erfolg: Abgereist!'), 'Der erste Erfolg steht auf der Endtafel');
  await shot('5-ende');
  await page.click('text=Zur nächsten Insel');
  check(await S(() => window.spiel.mode === 'sail') && await page.isVisible('text=Kurs: Dschungelinsel'), 'Die Überfahrt beginnt');
  await page.keyboard.down('w');
  await page.waitForFunction(() => window.spiel.voyage.y < -1);
  await page.keyboard.up('w');
  await page.keyboard.press('Space');
  await S(() => { window.spiel.voyage.things = []; window.spiel.voyage.loot = { wood: 7 }; });
  await page.waitForTimeout(300);
  await shot('5b-ueberfahrt');
  check((await page.textContent('#fahrt-beute')).trim() === '7', 'Beute wird angezeigt');
  await S(() => { window.spiel.voyage.way = window.spiel.voyage.length; });
  await page.waitForFunction(() => window.spiel.mode === 'play');
  check(await S(() => window.spiel.mode === 'play' && window.spiel.game.islandIndex === 1), 'Weiter zur Dschungelinsel');
  check(await S(() => window.spiel.game.tools.join() === 'axe,pick,spear' && window.spiel.game.items.wood === 7 && window.spiel.game.items.stone === 0), 'Werkzeug und Beute kommen mit, altes Material nicht');
  await page.waitForTimeout(600);
  check((await page.locator('#boot li').count()) === 0, 'Die Bootsliste der alten Insel ist weg');
  await shot('6-dschungel');
  await S(() => { Object.assign(window.spiel.game.items, { wood: 60, stone: 40, fiber: 60, hardwood: 14 }); });
  await page.keyboard.press('0');
  check(await S(() => window.spiel.game.tools.includes('sling')), 'Schleuder mit Taste 0');
  // Lager auf dem Berg neben einem Urwaldriesen, nachts mit Fröschen.
  await S(() => {
    const { game: g, world: w } = window.spiel, o = g.objects.filter((q) => q.kind === 'giant').sort((a, b) => Math.hypot(a.tx - 40, a.ty - 40) - Math.hypot(b.tx - 40, b.ty - 40))[0];
    g.objects = g.objects.filter((q) => q === o || Math.abs(q.tx - o.tx - 4) > 3 || Math.abs(q.ty - o.ty) > 2);
    w.tiles = undefined; w.field = undefined;
    g.player.x = o.tx + 3.5; g.player.y = o.ty + 0.5;
    g.buildings.push({ id: 5, kind: 'fire', tx: o.tx + 2, ty: o.ty + 1, hp: 60 }, { id: 6, kind: 'boat', tx: o.tx + 3, ty: o.ty - 3, hp: 220, stage: 1, stock: {} });
    g.time = 175; g.spawned = 99;
    g.crabs = [0, 1, 2].map((i) => ({ id: 70 + i, kind: i === 1 ? 'crab' : 'frog', x: g.player.x + 4 + i * 0.4, y: g.player.y - 1 + i, hp: 26, biteAt: 0, angle: 3, hurtAt: -9, leaving: false }));
  });
  await page.waitForTimeout(1050);
  await shot('7-froesche');
  const frog = await S(() => { const c = window.spiel.game.crabs.find((q) => q.kind === 'frog'); return { x: c.x, y: c.y, n: window.spiel.game.kills }; });
  for (let i = 0; i < 6 && (await S(() => window.spiel.game.kills)) === frog.n; i++) {
    const c = await S(() => window.spiel.game.crabs.find((q) => q.kind === 'frog'));
    if (!c) break;
    await at(c.x, c.y); await page.keyboard.down('q'); await page.waitForTimeout(700); await page.keyboard.up('q');
  }
  check((await S(() => window.spiel.game.kills)) > frog.n, 'Mit Q einen Angreifer treffen und besiegen');
  await S(() => { const g = window.spiel.game; g.crabs = []; g.shots = []; g.player.health = 1; g.player.hunger = 0; });
  await page.waitForTimeout(1200);
  check(await page.isVisible('text=Untergegangen'), 'Verlieren im Dschungel');
  await page.click('text=Noch einmal');
  check(await S(() => window.spiel.game.islandIndex === 1 && window.spiel.game.tools.join() === 'axe,pick,spear'), 'Neustart im Dschungel mit dem mitgebrachten Werkzeug');
  await page.keyboard.press('Escape');
  await page.click('text=Zum Menü');
  check(await page.isVisible('text=Neue Strandinsel') && await page.isVisible('text=Neue Dschungelinsel'), 'Im Menü sind beide Inseln wählbar');
  await shot('8-menue');

  // Ausweichrolle, Souvenirwahl und Boss.
  await page.click('text=Neue Strandinsel');
  await page.waitForTimeout(300);
  await page.keyboard.down('d'); await page.keyboard.press('Shift'); await page.waitForTimeout(80);
  check(await S(() => window.spiel.game.player.dashAt > 0), 'Umschalt rollt zur Seite');
  await page.keyboard.up('d');
  await S(() => { window.spiel.game.player.wumms = 1; });
  await page.waitForSelector('text=Taste C!');
  await page.keyboard.down('c'); await page.waitForTimeout(150); await page.keyboard.up('c');
  await page.waitForFunction(() => window.spiel.game.bestSplash !== undefined && window.spiel.game.player.wumms === 0, null, { timeout: 8000 });
  check(true, 'C springt mit vollem Wumms zur Arschbombe');
  await S(() => { const g = window.spiel.game, d = window.spiel.world.island.def; g.time = d.daySeconds + d.nightSeconds - 0.2; g.spawned = 99; g.bossCame = true; });
  await page.waitForSelector('#wahl:not([hidden])');
  check((await page.locator('.karten button').count()) === 3 && (await S(() => window.spiel.mode)) === 'choice', 'Am Morgen stehen drei Souvenirs zur Wahl, und das Spiel wartet');
  await page.waitForTimeout(500);
  await shot('21-souvenirs');
  await page.keyboard.press('2');
  check(await S(() => window.spiel.game.perks.length === 1 && window.spiel.mode === 'play') && (await page.locator('#souvenirs span').count()) === 1, 'Taste 2 nimmt das zweite Souvenir, und es geht weiter');
  await S(() => {
    const g = window.spiel.game, d = window.spiel.world.island.def, p = g.player;
    g.time = d.daySeconds + d.nightSeconds + d.daySeconds + 15; g.spawned = 99; p.health = 100; g.tools = ['axe', 'pick', 'spear'];
    g.crabs = [{ id: 900, kind: 'boss', x: p.x + 1.6, y: p.y, hp: 20, max: 340, biteAt: 0, angle: 3, hurtAt: -9, leaving: false, castAt: g.time + 9 }];
  });
  await page.waitForTimeout(300);
  check(await page.isVisible('#boss >> text=Direktor Kneifzange'), 'Der Boss hat Namen und Lebensbalken');
  for (let i = 0; i < 8 && (await S(() => window.spiel.mode)) !== 'choice'; i++) {
    const c = await S(() => window.spiel.game.crabs.find((q) => q.kind === 'boss'));
    if (!c) break;
    await at(c.x, c.y); await page.mouse.down(); await page.waitForTimeout(450); await page.mouse.up();
  }
  await page.waitForSelector('#wahl:not([hidden])');
  check(await S(() => window.spiel.game.plans.includes('turret')), 'Der besiegte Boss lässt den Bauplan der Kokoskanone da');
  await pick();
  check(await S(() => [...document.querySelectorAll('#leiste .platz')].some((q) => !q.hidden && q.textContent.trim().startsWith('R'))), 'Die Kokoskanone steht in der Leiste');
  await page.keyboard.press('Escape');
  await page.click('text=Zum Menü');

  // Vulkan: aus dem Dschungel hinüberfahren.
  await page.click('text=Neue Dschungelinsel');
  await S(() => {
    const { game: g, world: w } = window.spiel;
    g.buildings.push({ id: 6, kind: 'boat', tx: Math.floor(g.player.x) - 1, ty: Math.floor(g.player.y) - 3, hp: 220, stage: 3, stock: {} });
    g.objects = []; w.tiles = undefined;
    g.player.y = Math.floor(g.player.y) + 0.0;
  });
  await page.keyboard.press('e');
  await page.waitForFunction(() => window.spiel.mode !== 'end' || document.querySelector('#tafel h2'));
  await page.click('text=Zur nächsten Insel');
  await page.keyboard.press('Escape');
  check(await S(() => window.spiel.game.islandIndex === 2 && window.spiel.game.tools.includes('spear')), 'Weiter zur Vulkaninsel');
  await page.waitForTimeout(600);
  await shot('9-vulkan');
  await S(() => { Object.assign(window.spiel.game.items, { wood: 60, stone: 40, fiber: 60, obsidian: 14 }); });
  await page.keyboard.press('3');
  check(await S(() => window.spiel.game.tools.includes('glass')), 'Obsidianspeer mit Taste 3');
  await S(() => {
    const { game: g, world: w } = window.spiel;
    let y = 40;
    while (w.island.heights[Math.round(y) * 81 + 40] >= 8.7) y++;
    g.player.x = 40.5; g.player.y = y + 3.5;
    g.objects = g.objects.filter((o) => Math.abs(o.tx - 40) > 3 || Math.abs(o.ty - y - 3) > 3);
    g.objects.push({ id: 901, kind: 'obsidian', tx: 37, ty: y + 2, hits: 0, readyAt: 0, look: 0.1 }, { id: 902, kind: 'obsidian', tx: 38, ty: y + 5, hits: 0, readyAt: 0, look: 0.9 });
    w.tiles = undefined; w.field = undefined;
    g.nextBombAt = 1e9;
    g.bombs = [{ id: 1, x: 42.5, y: y + 5.4, at: g.time + 1.9 }, { id: 2, x: 37.6, y: y + 3.6, at: g.time + 1.35 }];
  });
  await page.waitForTimeout(950);
  await shot('10-ausbruch');
  await page.waitForTimeout(1300);
  check(await S(() => window.spiel.game.bombs.length === 0 && window.spiel.game.player.health === 100), 'Lavabrocken landen daneben und verletzen nicht');
  await S(() => { const g = window.spiel.game; g.time = 415; g.spawned = 99; g.nextBombAt = 1e9; g.crabs = [['brute', 2.6, 0.4], ['frog', 4, -1.5], ['crab', 1.5, 2]].map(([kind, x, y], i) => ({ id: 80 + i, kind, x: g.player.x + x, y: g.player.y + y, hp: kind === 'brute' ? 90 : 26, biteAt: 0, angle: 3, hurtAt: -9, leaving: false })); });
  await page.waitForTimeout(700);
  await shot('11-panzerkrabbe');
  await S(() => { const { game: g, world: w } = window.spiel; g.crabs = []; g.shots = []; g.time = 600; g.buildings = [{ id: 7, kind: 'boat', tx: 39, ty: Math.floor(g.player.y) - 2, hp: 220, stage: 3, stock: {} }]; g.player.y = Math.floor(g.player.y) + 0.5; w.tiles = undefined; });
  await page.waitForTimeout(200);
  await page.keyboard.press('e');
  await page.waitForFunction(() => window.spiel.mode !== 'end' || document.querySelector('#tafel h2'));
  check(await page.isVisible('text=Festland in Sicht!'), 'Das Ende am Festland');
  await shot('12-festland');
  await page.click('text=Stöpsel zurückstecken');
  check(await page.isVisible('text=Plopp!'), 'Ende mit dem Stöpsel');
  await page.waitForTimeout(1200);
  await shot('14-stoepsel-anfang');
  await page.waitForTimeout(8500);
  await shot('15-stoepsel-ende');
  await page.click('text=Das andere Ende ansehen');
  check(await page.isVisible('text=Ein Stern!'), 'Ende mit der Bewertung');
  await page.waitForTimeout(4500);
  await shot('16-bewertung');
  await page.click('text=Zum Menü');
  check(await page.isVisible('text=Enden gesehen: 2 von 2'), 'Beide Enden sind gemerkt');
  await shot('17-menue');
  // Missionen: Auswahl, Leuchtturm bis zum Morgen halten, Koffer suchen, neu laden.
  await page.click('text=/^Missionen/');
  check(await page.isVisible('text=Nachtschicht im Leuchtturm') && (await page.locator('.missionen .stufen').count()) === 10, 'Zehn Missionen stehen zur Wahl');
  await shot('28-missionen');
  const mission = (name, level) => page.locator('.missionen section', { hasText: name }).locator('button').nth(level).click();
  await mission('Nachtschicht im Leuchtturm', 0);
  await page.waitForTimeout(500);
  check(await S(() => window.spiel.game.mission.id === 'light' && window.spiel.game.buildings[0].kind === 'tower'), 'Mission am Leuchtturm startet');
  check(!(await page.isVisible('.platz[aria-label="Bootsgerüst"]')), 'Am Leuchtturm gibt es kein Boot zu bauen');
  await shot('29-leuchtturm');
  await S(() => { const g = window.spiel.game, d = window.spiel.world.island.def; g.time = d.daySeconds + 25; g.spawned = 99; g.crabs = []; g.crabs.push({ id: 81, kind: 'crab', x: g.player.x + 4, y: g.player.y + 1, hp: 32, biteAt: 0, angle: 3, hurtAt: -9, leaving: false }); });
  await page.waitForTimeout(500);
  await shot('30-leuchtturm-nacht');
  await S(() => { const g = window.spiel.game, d = window.spiel.world.island.def; g.time = d.waves.length * (d.daySeconds + d.nightSeconds) - 0.3; g.spawned = 99; g.crabs = []; });
  await page.waitForSelector('text=Auftrag erledigt!');
  check(await page.isVisible('text=Nebensaison geschafft!'), 'Leuchtturm gehalten');
  check(await page.isVisible('text=/Aushilfskraft/'), 'Erste Mission gibt einen Erfolg');
  await shot('31-mission-geschafft');
  await page.click('text=Andere Mission');
  await mission('Verlorenes Gepäck', 2);
  await page.waitForTimeout(300);
  await S(() => { const g = window.spiel.game, o = g.objects.find((q) => q.holds === 'luggage'); g.player.x = o.tx + 0.5; g.player.y = o.ty + 1.4; });
  await page.waitForTimeout(300);
  await shot('32-koffer');
  await page.keyboard.press('e');
  await page.waitForFunction(() => window.spiel.mode !== 'end' || document.querySelector('#tafel h2'));
  await page.waitForTimeout(200);
  check(await page.isVisible('text=Koffer gefunden: 1 von 14'), 'Koffer zählt');
  await page.keyboard.press('Escape');
  await page.reload();
  await page.click('text=/^Missionen/');
  await page.click('text=Weiter: Verlorenes Gepäck');
  check(await S(() => window.spiel.game.mission.found === 1), 'Mission nach dem Neuladen fortgesetzt');
  await S(() => { const g = window.spiel.game; g.objects = g.objects.filter((o) => o.holds !== 'luggage'); });
  await page.waitForSelector('text=Auftrag gescheitert');
  check(await page.isVisible('text=Das Meer hat zu viele Koffer geholt.'), 'Zu viele Koffer verloren');
  await page.click('text=Zum Menü');
  // Endlos-Urlaub: starten, entkommen, neu laden, untergehen.
  await page.click('text=Endlos-Urlaub');
  check(await page.isVisible('text=Noch kein Rekord.'), 'Endlos-Urlaub ist nach dem Ende frei');
  await shot('18-endlos');
  await page.click('text=Neuer Endlos-Urlaub');
  await page.waitForTimeout(600);
  check(await S(() => window.spiel.game.trip.level === 0 && window.spiel.game.tools.length === 0), 'Der Endlos-Urlaub beginnt mit leeren Händen');
  check((await page.textContent('#uhr-reise')) === 'Insel 1 · 0 Nächte' && await page.isVisible('#brief >> text=Ihr Urlaub ohne Ende'), 'Anzeige und Brief im Endlos-Urlaub');
  await shot('19-endlos-insel');
  await S(() => {
    const { game: g, world: w } = window.spiel;
    g.objects = []; g.crabs = []; w.tiles = undefined; g.tools = ['axe', 'pick']; g.time = 215; g.spawned = 99;
    g.player.x = 40.5; g.player.y = 40.5;
    g.buildings = [{ id: 7, kind: 'boat', tx: 39, ty: 38, hp: 220, stage: 3, stock: {} }];
  });
  await page.waitForTimeout(200);
  await page.keyboard.press('e');
  await page.waitForFunction(() => window.spiel.mode !== 'end' || document.querySelector('#tafel h2'));
  check(await page.isVisible('text=Urlaub verlängert!') && await page.isVisible('text=Bisher hast du 1 Nacht überstanden und 1 Insel geschafft.'), 'Nach der Flucht geht der Urlaub weiter');
  await shot('20-verlaengert');
  await page.reload();
  await page.click('text=Endlos-Urlaub');
  await page.click('text=Weiter auf Insel 2');
  await page.waitForTimeout(600);
  check(await S(() => window.spiel.game.trip.level === 1 && window.spiel.game.tools.join() === 'axe,pick'), 'Nach dem Neuladen weiter auf der zweiten Insel');
  await page.keyboard.press('l');
  await page.waitForTimeout(300);
  await shot('21-zweite-insel');
  await S(() => { const g = window.spiel.game; g.time = g.trip.def.daySeconds + g.trip.def.nightSeconds + 1; g.crabs = []; g.player.health = 0.5; g.player.hunger = 0; });
  await page.waitForTimeout(1200);
  check(await page.isVisible('text=Urlaub vorbei') && await page.isVisible('text=Neuer Rekord!'), 'Der Untergang beendet den Urlaub mit Rekord');
  await shot('22-urlaub-vorbei');
  await page.click('text=Zum Menü');
  // Bonusheft: Der Urlaub hat Stempel gebracht, einen Vorteil eintauschen.
  await page.click('text=/^Bonusheft \\(/');
  await S(() => {});
  const stamps = () => page.evaluate(() => JSON.parse(localStorage.getItem('letzte-flut/profil/1')).stamps);
  const before = await stamps();
  if (before < 8) throw new Error(`Zu wenige Stempel: ${before}`);
  await page.click('.heft button:not(:disabled)');
  check((await stamps()) < before && (await page.locator('.punkte .an').count()) === 1, 'Im Bonusheft eintauschen');
  await shot('29-bonusheft');
  await page.click('text=Zurück');
  // Erfolge und Aussehen.
  await page.click('text=/^Erfolge \\(/');
  check((await page.locator('.erfolge li').count()) === 40 && (await page.locator('.erfolge li.fertig').count()) >= 3, 'Die Liste der Erfolge');
  await shot('23-erfolge');
  await page.click('text=Zurück');
  await page.click('text=Aussehen');
  check(await page.locator('.sachen button', { hasText: 'Goldsegel' }).isDisabled(), 'Unverdientes Aussehen ist gesperrt');
  await page.click('.sachen button:has-text("Badetuch")');
  await page.click('.sachen button:has-text("Kapitänsmütze")');
  check((await page.locator('.sachen button.an').allTextContents()).join() === 'Kapitänsmütze,Ringelshirt,Badetuch,Klassisch', 'Aussehen auswählen');
  await shot('24-aussehen');
  await page.reload();
  await page.click('text=Aussehen');
  check((await page.locator('.sachen button.an').allTextContents()).join() === 'Kapitänsmütze,Ringelshirt,Badetuch,Klassisch', 'Das Aussehen bleibt nach dem Neuladen');
  // Alles freischalten und im Spiel ansehen.
  await S(() => { const k = 'letzte-flut/profil/1', p = JSON.parse(localStorage.getItem(k)); p.achievements = ['escape', 'story', 'endings', 'nights', 'sling', 'traps', 'noleak', 'nowalls', 'nofire', 'peace', 'barehands', 'untouched', 'manynights']; p.look = { hat: 'plug', wear: 'trunks', sail: 'gold', fire: 'violet' }; localStorage.setItem(k, JSON.stringify(p)); });
  await page.reload();
  await page.click('text=Aussehen');
  await page.setViewportSize({ width: 1440, height: 1150 });
  await page.waitForTimeout(300);
  await shot('25-alles');
  await page.setViewportSize({ width: 1440, height: 810 });
  await page.click('text=Zurück');
  await page.click('text=Neue Strandinsel');
  await S(() => {
    const { game: g, world: w } = window.spiel;
    g.objects = []; w.tiles = undefined; g.player.x = 42.5; g.player.y = 42.5; g.player.facing = 1.5; g.time = 150; g.spawned = 0;
    g.buildings = [{ id: 7, kind: 'boat', tx: 44, ty: 40, hp: 220, stage: 3, stock: {} }, { id: 8, kind: 'fire', tx: 40, ty: 42, hp: 60 }];
    g.items.meat = 5; g.log.meat = 4; g.player.hunger = 20;
  });
  await page.waitForTimeout(700);
  await page.keyboard.press('f');
  await page.waitForTimeout(300);
  check(await page.isVisible('#meldungen >> text=Erfolg: Grillmeister!'), 'Ein Erfolg mitten im Spiel');
  await shot('26-im-spiel');
  await page.keyboard.press('Escape');
  await page.click('text=Zum Menü');
  await page.click('text=Das Ende noch einmal');
  check(await page.isVisible('text=Festland in Sicht!'), 'Das Ende lässt sich noch einmal ansehen');
  // Der Boden als Shader läuft auch ohne Grafikkarte, nur langsam. Hier zählt, dass er sich übersetzen lässt.
  await page.setViewportSize({ width: 640, height: 360 });
  await page.goto('http://localhost:4199/?test=1&seed=42&boden=shader');
  await page.waitForTimeout(500);
  check(await S(() => window.spiel.shader), 'Der Boden wird als Shader gezeichnet');
  await shot('33-shader');
  check(errors.length === 0, `Keine Fehler im Browser ${errors.join('; ')}`);
  console.log(`${checks} Prüfungen bestanden`);
} finally {
  await browser.close();
  await server.close();
}
