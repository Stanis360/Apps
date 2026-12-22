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
  const click = async (x, y, button = 'left') => { const q = await at(x, y); await page.mouse.click(q.x, q.y, { button }); };

  await page.goto('http://localhost:4199/?test=1&seed=42');
  await page.click('text=Spiel starten');
  await page.waitForTimeout(300);
  await shot('1-start');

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

  await page.keyboard.press('Escape');
  check((await S(() => window.spiel.mode)) === 'pause', 'Pause mit Esc');
  const time = await S(() => window.spiel.game.time);
  await page.waitForTimeout(300);
  check((await S(() => window.spiel.game.time)) === time, 'In der Pause steht die Zeit');
  await page.reload();
  await page.click('text=Weiterspielen');
  check((await S(() => window.spiel.game.buildings.length)) === 6, 'Weiterspielen nach dem Neuladen');

  await S(() => { window.spiel.game.time = 178; window.spiel.skip(6); });
  await page.waitForTimeout(700);
  check((await page.textContent('#uhr-tag')) === 'Nacht 1', 'Die Nacht beginnt');
  await S(() => { window.spiel.game.time = 268; window.spiel.game.items.wreck = 0; window.spiel.skip(3); });
  check((await S(() => window.spiel.game.drops.filter((d) => d.item === 'wreck').length)) === 4, 'Morgens liegen Wrackteile am Ufer');
  await S(() => { const p = window.spiel.game.drops.find((d) => d.item === 'wreck'); window.spiel.game.player.x = p.x + 1.4; window.spiel.game.player.y = p.y; });
  await page.waitForTimeout(1200);
  await shot('3-ufer');

  await S(() => { const g = window.spiel.game, b = g.buildings.find((q) => q.kind === 'boat'); b.leak = false; g.player.x = b.tx + 1.5; g.player.y = b.ty + 2.5; Object.assign(g.items, { wood: 99, stone: 99, fiber: 99, wreck: 7 }); });
  await page.keyboard.press('e'); await page.keyboard.press('e');
  await page.waitForTimeout(1200);
  await shot('4-boot');
  await page.keyboard.press('e');
  check(await page.isVisible('text=Du bist entkommen!'), 'Ablegen und gewinnen');
  await shot('5-ende');
  await page.click('text=Zur nächsten Insel');
  check(await S(() => window.spiel.mode === 'play' && window.spiel.game.islandIndex === 1), 'Weiter zur Dschungelinsel');
  check(await S(() => window.spiel.game.tools.join() === 'axe,pick,spear' && window.spiel.game.items.wood === 0), 'Werkzeug kommt mit, Material nicht');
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
    g.time = 215; g.spawned = 99;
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
  check(errors.length === 0, `Keine Fehler im Browser ${errors.join('; ')}`);
  console.log(`${checks} Prüfungen bestanden`);
} finally {
  await browser.close();
  await server.close();
}
