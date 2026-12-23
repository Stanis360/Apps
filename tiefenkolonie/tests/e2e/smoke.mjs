// Rauchtest: baut das Spiel, startet die Vorschau und spielt automatisch an.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const shots = path.join(root, 'tests/e2e');
const PORT = 4173;

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
function check(cond, msg) {
  console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`);
  if (!cond) failed = true;
}

execSync('npx vite build', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });

let browser;
try {
  for (let i = 0; i < 50; i++) {
    try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); }
  }
  browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const state = () => page.evaluate(() => window.__tk.state());
  // feste Höhle, damit Wege und Abstände in den Prüfungen gleich bleiben; '' = zufällig
  const open = async (extra = '&seed=4242') => {
    await page.goto(`http://localhost:${PORT}/?test=1&schnell=1${extra}`);
    await page.waitForFunction(() => window.__tk && window.__tk.state().scene === 'base', null, { timeout: 15000 });
    await page.keyboard.press('Enter'); // Aufzug → Klassenwahl
    await page.waitForFunction(() => window.__tk.state().scene === 'menu', null, { timeout: 5000 });
  };
  const startRun = async (classKey = '1') => {
    await page.keyboard.press(classKey);
    await page.keyboard.press('Enter');
    await page.waitForFunction(() => window.__tk.state().scene === 'run', null, { timeout: 5000 });
  };

  // 1) Lauf startet, Zeit läuft, Gegner erscheinen
  await open();
  await startRun('2'); // Ingenieur
  await sleep(6000); // die erste Sekunde braucht der Browser zum Aufwärmen
  let s = await state();
  check(s.scene === 'run', `Szene ist run (${s.scene})`);
  check(s.timeSec >= 3, `Zeit läuft (${s.timeSec.toFixed(1)} s)`);
  check(s.enemies > 0, `Gegner sind da (${s.enemies})`);
  await page.screenshot({ path: path.join(shots, 'smoke-run.png') });
  const au = () => page.evaluate(() => window.__tk.audio());
  let a = await au();
  check(a.track === 'einsatz', `Einsatz-Musik läuft (${a.track})`);
  check(a.running === 'running', `Ton ist nach der ersten Taste wach (${a.running})`);

  // 2) Level-ups: mehrere auf einmal, keins geht verloren
  await page.evaluate(() => window.__tk.grantXp(40));
  await page.waitForFunction(() => window.__tk.state().scene === 'levelup', null, { timeout: 3000 });
  check(true, 'Level-up-Auswahl erscheint');
  await page.screenshot({ path: path.join(shots, 'smoke-levelup.png') });
  // Doppelklick-Schutz: zwei schnelle Tastendrücke dürfen nur EIN Level verbrauchen
  const before = await page.evaluate(() => window.__tk.pendingLevels());
  await page.keyboard.press('1');
  await sleep(60);
  await page.keyboard.press('1');
  await sleep(100);
  const after = await page.evaluate(() => window.__tk.pendingLevels());
  check(before - after === 1, `schneller Doppeldruck verbraucht nur ein Level (${before} → ${after})`);
  for (let i = 0; i < 8 && (await state()).scene === 'levelup'; i++) {
    await page.keyboard.press('1');
    await sleep(300);
  }
  s = await state();
  check(s.scene === 'run', `zurück im Lauf (${s.scene})`);
  check(s.level >= 4, `Level nach 40 XP (${s.level})`);

  // 3) Geschütz aufstellen
  await page.keyboard.press('t');
  await sleep(300);
  s = await state();
  check(s.turrets === 1, `ein Geschütz steht (${s.turrets})`);
  await page.keyboard.press('t');
  await sleep(300);
  s = await state();
  check(s.turrets === 1, `zweites Geschütz auf demselben Feld abgelehnt (${s.turrets})`);
  // volles Limit: das älteste Geschütz wird versetzt
  const start = (await page.evaluate(() => window.__tk.mapInfo())).playerStart;
  const maxT = s.turretMax;
  // Gegner dürfen die Test-Geschütze nicht zerstören, sonst stimmt die Zählung nicht
  const armorTurrets = () => page.evaluate(() => { for (const t of window.__game.scene.getScene("run").turrets) t.hp = 1e9; });
  await armorTurrets();
  for (let dx = -2; dx >= -2 * maxT; dx -= 2) {
    // Ist das Feld belegt (z. B. eine nachgewachsene Erzader) oder schluckt eine Level-up-Auswahl die Taste T: Nachbarfeld probieren
    for (const dy of [0, 1, -1, 2, -2]) {
      const before = (await page.evaluate(() => window.__game.scene.getScene('run').turrets.map((t) => `${t.tile.x},${t.tile.y}`))).join(' ');
      await page.evaluate((v) => window.__tk.teleport(v.x, v.y), { x: start.x + dx, y: start.y + dy });
      await sleep(100);
      if ((await state()).scene === 'levelup') { await page.keyboard.press('1'); await sleep(150); }
      await page.keyboard.press('t');
      await sleep(150);
      await armorTurrets();
      const after = (await page.evaluate(() => window.__game.scene.getScene('run').turrets.map((t) => `${t.tile.x},${t.tile.y}`))).join(' ');
      if (after !== before) break;
    }
  }
  s = await state();
  check(s.turrets === maxT, `ein Geschütz über dem Limit ersetzt das älteste (${s.turrets}/${maxT})`);
  await sleep(1500);
  await page.screenshot({ path: path.join(shots, 'smoke-hud.png') });

  // 4) Pause mit Esc – Geschosse in der Luft bleiben erhalten
  // ein Geschoss kann genau vor dem Pausieren treffen: dann weiterspielen und erneut versuchen
  let agesBefore = {};
  for (let tries = 0; tries < 5; tries++) {
    for (let i = 0; i < 200 && (await state()).shots === 0; i++) {
      await sleep(50);
      if (i % 20 === 19) await page.evaluate(() => window.__tk.goToEnemy());
    }
    await page.keyboard.press('Escape');
    await sleep(300);
    agesBefore = await page.evaluate(() => window.__tk.shotAges());
    if (Object.keys(agesBefore).length > 0) break;
    await page.keyboard.press('Escape');
    await sleep(100);
  }
  s = await state();
  check(s.paused === true, 'Esc pausiert');
  await sleep(1500);
  const agesAfter = await page.evaluate(() => window.__tk.shotAges()); // noch in der Pause messen: nach dem Weiterspielen treffen Geschosse sofort
  await page.keyboard.press('Escape');
  await sleep(60);
  const kept = Object.keys(agesBefore).filter((id) => id in agesAfter);
  const aged = kept.map((id) => agesAfter[id] - agesBefore[id]);
  check(kept.length > 0 && aged.every((d) => d < 400), `Geschosse altern in der Pause nicht (${kept.length} erhalten, +${aged.map((d) => Math.round(d)).join('/')} ms)`);
  s = await state();
  check(s.paused === false, 'Esc setzt fort');

  // 5) Erz abbauen: still auf einer Erzader stehen
  await page.evaluate(() => window.__tk.setInvincible(true));
  const info = await page.evaluate(() => window.__tk.mapInfo());
  await page.evaluate((v) => window.__tk.teleport(v.x, v.y), info.oreVeins[0]);
  await sleep(2800);
  s = await state();
  check(s.ore >= 5, `Erz abgebaut (${s.ore})`);
  check(!(await page.evaluate(() => window.__tk.hudOreText())).includes('Leuchterz'), 'HUD zeigt in Schicht 1 kein Leuchterz');
  // Säulen der Königin meiden die lebenden Adern, nicht die schon abgebauten Startplätze
  const pa = await page.evaluate(() => window.__tk.pillarAvoid());
  const has = (list, t) => list.some((a) => a.x === t.x && a.y === t.y);
  check(pa.veins.every((v) => has(pa.avoid, v)) && !has(pa.veins, info.oreVeins[0]) && !has(pa.avoid, info.oreVeins[0]),
    'Säulen-Sperrfelder folgen den lebenden Erzadern');

  // 6) Boss erscheint nach 60 s (schnell-Modus)
  // echte Level-ups unterwegs einfach mit Taste 1 wählen
  const pickIfLevelUp = async () => { if ((await state()).scene === 'levelup') await page.keyboard.press('1'); };
  for (let i = 0; i < 140 && (await state()).bossHp <= 0; i++) {
    await sleep(500);
    await pickIfLevelUp();
  }
  check((await state()).bossHp > 0, 'Boss ist da');
  a = await au();
  check(a.track === 'boss' && (a.played.bossWarnung ?? 0) >= 1, `Boss-Warnung und Boss-Musik (${a.track}, ${a.played.bossWarnung})`);
  check((a.played.schuss ?? 0) > 0 && (a.played.treffer ?? 0) + (a.played.platzt ?? 0) > 0, `Schuss- und Treffertöne (${a.played.schuss} Schüsse, ${a.played.treffer} Treffer, ${a.played.platzt} geplatzt)`);
  { const t = (await state()).timeSec; check((a.played.schuss ?? 0) <= t * 1000 / 70 + 5, `gleiche Töne werden gebündelt (${a.played.schuss} Schusstöne in ${t.toFixed(0)} s)`); }
  check(true, 'Boss erscheint');
  for (let i = 0; i < 5; i++) { await sleep(500); await pickIfLevelUp(); }
  await page.screenshot({ path: path.join(shots, 'smoke-boss.png') });
  for (let i = 0; i < 6; i++) { await pickIfLevelUp(); await sleep(200); }

  // 7) Flucht mit dem Aufzug
  await page.evaluate((v) => window.__tk.teleport(v.x, v.y), info.elevator);
  for (let i = 0; i < 24 && (await state()).scene !== 'result'; i++) { await pickIfLevelUp(); await sleep(250); }
  check((await state()).scene === 'result', 'Aufzug bringt zum Ergebnis');
  a = await au();
  check((a.played.aufzug ?? 0) >= 1 && a.track === 'basis', `Aufzug-Ton, danach ruhige Musik (${a.played.aufzug}, ${a.track})`);
  await sleep(500);
  await page.screenshot({ path: path.join(shots, 'smoke-result.png') });

  // 8) Neuer Einsatz aus dem Ergebnis heraus (über die Basis)
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'base', null, { timeout: 3000 });
  await sleep(200);
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'menu', null, { timeout: 3000 });
  await startRun();
  await sleep(1500);
  s = await state();
  check(s.scene === 'run' && s.ore === 0 && s.turrets === 0, 'zweiter Lauf startet frisch');
  await page.keyboard.press('t');
  await sleep(200);
  s = await state();
  check(s.turrets === 0, `Soldat kann keine Geschütze bauen (${s.turrets})`);

  // 9) Geologe wirft Granaten
  await open();
  await startRun('3');
  for (let i = 0; i < 20 && (await state()).grenades === 0; i++) {
    await sleep(500);
    if ((await state()).scene === 'levelup') await page.keyboard.press('1');
    else if (i % 4 === 3) await page.evaluate(() => window.__tk.goToEnemy());
  }
  s = await state();
  check(s.grenades > 0, `Geologe wirft Granaten (${s.grenades})`);
  await page.screenshot({ path: path.join(shots, 'smoke-geologe.png') });

  // 10) Basis: erreichbar über Taste B, Takt läuft, Spielstand bleibt nach Neuladen
  const baseState = () => page.evaluate(() => window.__tk.base.state());
  const openBase = async () => {
    await page.goto(`http://localhost:${PORT}/?test=1`);
    await page.waitForFunction(() => window.__tk && window.__tk.state().scene === 'base', null, { timeout: 15000 });
  };
  await openBase();
  await page.evaluate(() => window.__tk.base.clear());
  await openBase();
  let b = await baseState();
  check(b.buildings === 2, `Basis startet mit Aufzug und Lager (${b.buildings})`);
  check(b.stock.eisenbarren === 60, `Startbestand 60 Eisenbarren (${b.stock.eisenbarren})`);
  await sleep(3000); // Aufwärmen des Browsers
  const tick0 = (await baseState()).tick;
  await sleep(3000);
  b = await baseState();
  check(b.tick - tick0 >= 15, `Fabrik-Takt läuft (${b.tick - tick0} Takte in 3 s)`);
  check((await au()).track === 'basis', 'Basis-Musik läuft');
  await page.screenshot({ path: path.join(shots, 'smoke-base.png') });
  const placed = await page.evaluate(() => window.__tk.base.place('mine', 22, 9, 0));
  check(placed.ok, 'Bohrmine über den Testzugang gesetzt');
  await page.evaluate(() => window.__tk.base.save());
  await openBase();
  b = await baseState();
  check(b.buildings === 3 && b.stock.eisenbarren === 52, `Spielstand nach Neuladen erhalten (${b.buildings} Gebäude, ${b.stock.eisenbarren} Eisenbarren)`);

  // 10b) Ton: Taste M und die Regler im Menü, Einstellung bleibt nach Neuladen
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'menu', null, { timeout: 5000 });
  await page.keyboard.press('m');
  check((await au()).muted === true, 'Taste M schaltet den Ton aus');
  await page.screenshot({ path: path.join(shots, 'smoke-menu-ton.png') });
  await page.keyboard.press('m');
  check((await au()).muted === false, 'Taste M schaltet den Ton wieder an');
  await page.mouse.click(92 + 30, 84); // Musik-Regler bei 20 %
  await page.mouse.click(92 + 150, 118); // Töne-Regler ganz rechts
  a = await au();
  check(Math.abs(a.music - 0.2) < 0.01 && a.sfx === 1, `Regler setzen Musik und Töne (${a.music}, ${a.sfx})`);
  await openBase();
  a = await au();
  check(Math.abs(a.music - 0.2) < 0.01 && a.sfx === 1, `Ton-Einstellung bleibt nach Neuladen (${a.music}, ${a.sfx})`);
  await page.evaluate(() => localStorage.removeItem('tiefenkolonie-ton'));

  // 11) Bauen, Abreißen und Zurücksetzen mit echter Maus und Tastatur
  await page.evaluate(() => window.__tk.base.clear());
  await openBase();
  const at = (x, y) => page.evaluate(([x, y]) => window.__tk.base.tileToScreen(x, y), [x, y]);
  const kindAt = (x, y) => page.evaluate(([x, y]) => window.__tk.base.kindAt(x, y), [x, y]);
  const clickTile = async (x, y, button = 'left') => { const p = await at(x, y); await page.mouse.click(p.x, p.y, { button }); await sleep(120); };
  const dragTiles = async (x0, y0, x1, y1) => {
    const a = await at(x0, y0), c = await at(x1, y1);
    await page.mouse.move(a.x, a.y); await page.mouse.down();
    await page.mouse.move(c.x, c.y, { steps: 8 }); await page.mouse.up(); await sleep(120);
  };
  const hold = async (key, ms) => { await page.keyboard.down(key); await sleep(ms); await page.keyboard.up(key); await sleep(100); };
  await hold('w', 700); // Kamera nach oben, damit die Erzfelder frei von den Leisten liegen
  await page.keyboard.press('2'); await clickTile(22, 9);
  b = await baseState();
  check((await kindAt(22, 9)) === 'mine' && b.stock.eisenbarren === 52, `Bohrmine per Maus gesetzt (${b.stock.eisenbarren} Eisenbarren)`);
  check(((await au()).played.bauen ?? 0) >= 1, 'Bau-Ton');
  await page.keyboard.press('1'); await dragTiles(24, 9, 28, 9);
  b = await baseState();
  check(b.belts === 5, `5 Bänder per Ziehen gelegt (${b.belts})`);
  await page.keyboard.press('3'); await clickTile(29, 9);
  await page.keyboard.press('1'); await dragTiles(31, 9, 32, 9);
  await page.keyboard.press('4'); await clickTile(33, 9);
  b = await baseState();
  check((await kindAt(29, 9)) === 'schmelze' && (await kindAt(33, 9)) === 'lager' && b.stock.eisenbarren === 25, `Kette gebaut (${b.stock.eisenbarren} Eisenbarren)`);
  await page.evaluate(() => window.__tk.base.ticks(600));
  await sleep(300);
  b = await baseState();
  check(b.stock.eisenbarren > 25, `Kette liefert Eisenbarren ins Lager (${b.stock.eisenbarren})`);
  await page.screenshot({ path: path.join(shots, 'smoke-base-kette.png') });
  await page.keyboard.press('Escape');
  const beforeRemove = b.stock.eisenbarren;
  await clickTile(29, 9, 'right');
  b = await baseState();
  check((await kindAt(29, 9)) === null && b.stock.eisenbarren >= beforeRemove + 10, `Schmelze per Rechtsklick abgerissen (${beforeRemove} → ${b.stock.eisenbarren})`);
  check(((await au()).played.abreissen ?? 0) >= 1, 'Abriss-Ton');
  const countBefore = b.buildings;
  await page.keyboard.press('2'); await clickTile(14, 15);
  b = await baseState();
  check(b.buildings === countBefore, `Mine ohne Erz abgelehnt (${b.buildings})`);
  await page.keyboard.press('Escape');
  await hold('s', 400);
  await clickTile(31, 19, 'right');
  b = await baseState();
  check(b.buildings === countBefore && (await kindAt(31, 19)) === 'aufzug', 'Aufzug lässt sich nicht abreißen');
  // Band-Ziehen, das über der Bauleiste losgelassen wird, legt nichts
  const beltsBefore = (await baseState()).belts;
  await page.keyboard.press('1');
  { const a = await at(16, 15); await page.mouse.move(a.x, a.y); await page.mouse.down(); await page.mouse.move(a.x, 700, { steps: 8 }); await page.mouse.up(); await sleep(150); }
  await page.keyboard.press('Escape');
  b = await baseState();
  check(b.belts === beltsBefore, `Ziehen bis in die Bauleiste legt keine versteckten Bänder (${beltsBefore} → ${b.belts})`);
  // Rechtsklick auf „Menü“ verlässt die Basis nicht
  { const m = await page.evaluate(() => window.__tk.base.button('back')); await page.mouse.click(m.x, m.y, { button: 'right' }); await sleep(250); }
  check((await state()).scene === 'base', 'Rechtsklick auf Menü bleibt in der Basis');
  const btn = async (name) => { const p = await page.evaluate((n) => window.__tk.base.button(n), name); await page.mouse.click(p.x, p.y); await sleep(200); };
  await btn('reset');
  await btn('yes');
  b = await baseState();
  check(b.buildings === 2 && b.stock.eisenbarren === 60, `Zurücksetzen baut die Startbasis neu (${b.buildings} Gebäude, ${b.stock.eisenbarren} Eisenbarren)`);
  await sleep(300); // Abfrage-Fenster schließt sich, bevor Tasten wieder zählen

  // 11b) Gebiete freikaufen: Sperre, Info, Abfrage, Kauf, Bauen, Zurücksetzen sperrt wieder
  const look = (x, y) => page.evaluate(([x, y]) => { const c = window.__game.scene.getScene('base').cameras.main; c.centerOn(x * 32, y * 32); }, [x, y]);
  const camBefore = await page.evaluate(() => { const c = window.__game.scene.getScene('base').cameras.main; return { x: c.scrollX, y: c.scrollY }; });
  await look(32, 2); await sleep(150);
  let zs = await page.evaluate(() => window.__tk.base.zones());
  check(zs.unlocked.length === 0 && zs.views === 8, `8 Gebiete gesperrt angezeigt (${zs.views})`);
  { const p = await at(20, -3); await page.mouse.move(p.x, p.y); await sleep(150); }
  const zoneHover = await page.evaluate(() => window.__tk.base.hoverText());
  check(/Gebiet Nord/.test(zoneHover ?? '') && /Es fehlen 60 Kristallerz/.test(zoneHover ?? ''), `Info über gesperrtem Gebiet (${(zoneHover ?? '').split('\n')[0]})`);
  await page.keyboard.press('1'); await clickTile(20, -3); await page.keyboard.press('Escape');
  check((await kindAt(20, -3)) === null, 'im gesperrten Gebiet wird nicht gebaut');
  await clickTile(20, -3);
  zs = await page.evaluate(() => window.__tk.base.zones());
  check(zs.unlocked.length === 0, 'ohne Kristallerz kein Kauf');
  await page.evaluate(() => window.__tk.base.give('kristallerz', 70));
  await clickTile(20, -3); await sleep(150);
  await btn('yes'); await sleep(200);
  zs = await page.evaluate(() => window.__tk.base.zones());
  b = await baseState();
  check(zs.unlocked.join() === 'nord' && zs.views === 7 && b.stock.kristallerz === 10, `Nord per Klick und Abfrage freigekauft (${zs.unlocked.join()}, ${b.stock.kristallerz} Kristallerz übrig)`);
  await page.keyboard.press('1'); await clickTile(20, -3); await page.keyboard.press('Escape');
  check((await kindAt(20, -3)) === 'band', 'im freien Gebiet wird gebaut');
  await btn('reset'); await btn('yes'); await sleep(300);
  zs = await page.evaluate(() => window.__tk.base.zones());
  b = await baseState();
  check(zs.unlocked.length === 0 && zs.views === 8 && b.buildings === 2, `Zurücksetzen sperrt die Gebiete wieder (${zs.views})`);
  await page.evaluate(({ x, y }) => { const c = window.__game.scene.getScene('base').cameras.main; c.setScroll(x, y); }, camBefore);
  await sleep(150);

  // 11c) Lager-Grenze und Lager-Stufe
  await page.evaluate(() => window.__tk.base.give('kupferbarren', 80));
  await sleep(150);
  let st = await page.evaluate(() => window.__tk.base.storage());
  check(st.tier === 1 && st.topText.text.startsWith('100 / 100') && st.topText.color === '#ff6b6b', `volle Sorte steht rot in der Leiste (${st.topText.text})`);
  { const p = await at(28, 19); await page.mouse.move(p.x + 8, p.y + 8); await sleep(150); }
  const storeHover = await page.evaluate(() => window.__tk.base.hoverText());
  check(/Lager Stufe 1/.test(storeHover ?? '') && /Kupferbarren 100 \/ 100 \(voll\)/.test(storeHover ?? ''), 'Info am Lager zeigt Stufe und volle Sorte');
  await page.evaluate(() => window.__tk.base.give('kristallerz', 25));
  await clickTile(28, 19); await sleep(150);
  await btn('yes'); await sleep(200);
  st = await page.evaluate(() => window.__tk.base.storage());
  b = await baseState();
  check(st.tier === 2 && st.cap === 200 && b.stock.kristallerz === 5 && st.topText.color === '#ffffff', `Lager per Klick auf Stufe 2 verbessert (${st.cap} je Sorte, ${b.stock.kristallerz} Kristallerz übrig)`);
  await btn('reset'); await btn('yes'); await sleep(300);
  st = await page.evaluate(() => window.__tk.base.storage());
  check(st.tier === 1, 'Zurücksetzen setzt die Lager-Stufe auf 1');

  // 12) Werkbank und Waffenschmiede: Waffenteile heben die Waffen-Stufe
  // Kamera fest ausrichten: wie weit sie vorher per Taste wanderte, hängt vom Tempo des Rechners ab
  await page.evaluate(() => window.__game.scene.getScene('base').cameras.main.centerOn(18 * 32, 14 * 32));
  await sleep(150);
  await page.keyboard.press('5'); await clickTile(16, 14);
  await page.keyboard.press('6'); await clickTile(20, 14);
  await page.keyboard.press('Escape');
  b = await baseState();
  check((await kindAt(16, 14)) === 'werkbank' && (await kindAt(20, 14)) === 'waffenschmiede', 'Werkbank und Waffenschmiede per Taste 5 und 6 gesetzt');
  check(b.stock.eisenbarren === 30 && b.stock.kupferbarren === 5, `Kosten abgebucht (${b.stock.eisenbarren} Eisenbarren, ${b.stock.kupferbarren} Kupferbarren)`);
  await page.evaluate(() => {
    const t = window.__tk.base;
    t.place('band', 18, 14, 0); t.place('band', 19, 14, 0);
    t.give('kristallerz', 10);
    t.feed(16, 14, 'eisenbarren', 10); t.feed(16, 14, 'kupferbarren', 5);
    t.ticks(170);
    t.feed(16, 14, 'eisenbarren', 10); t.feed(16, 14, 'kupferbarren', 5);
    t.ticks(200);
  });
  await sleep(300);
  b = await baseState();
  check(b.tiers.waffe === 1 && b.stock.kristallerz === 10, `Kristallerz bleibt liegen, bis der Spieler es verteilt (${b.stock.kristallerz})`);
  await btn('spend'); await btn('spend-waffe'); await btn('yes'); await btn('spendClose'); await sleep(200);
  b = await baseState();
  check(b.tiers.waffe === 2 && b.stock.kristallerz === 0, `Waffen-Stufe 2 geschmiedet (Stufe ${b.tiers.waffe}, ${b.stock.kristallerz} Kristallerz übrig)`);
  await clickTile(20, 14); // ohne Auswahl: Hinweis, was bis zur nächsten Stufe fehlt
  await sleep(200);
  await page.screenshot({ path: path.join(shots, 'smoke-base-schmiede.png') });

  // 12b) Kohle und Stahl: Gebiet West, Kohle-Mine, Hochofen per Taste 8, Stahl im Lager
  await page.evaluate(() => window.__tk.base.clear());
  await openBase();
  await page.evaluate(() => {
    const t = window.__tk.base, sc = window.__game.scene.getScene('base');
    t.give('kristallerz', 100); t.give('eisenbarren', 100); t.give('kupferbarren', 40);
    sc.buyZone('west');
    sc.cameras.main.centerOn(-5 * 32, 18 * 32);
  });
  await sleep(200);
  b = await baseState();
  await page.keyboard.press('8'); await clickTile(-3, 17); await page.keyboard.press('Escape');
  let b2 = await baseState();
  check((await kindAt(-3, 17)) === 'hochofen' && b.stock.eisenbarren - b2.stock.eisenbarren === 30 && b.stock.kupferbarren - b2.stock.kupferbarren === 10, `Hochofen per Taste 8 gesetzt (−${b.stock.eisenbarren - b2.stock.eisenbarren} Eisenbarren, −${b.stock.kupferbarren - b2.stock.kupferbarren} Kupferbarren)`);
  { const p = await at(-3, 17); await page.mouse.move(p.x + 8, p.y + 8); await sleep(150); }
  check(/Hochofen\n1 Eisenbarren \+ 1 Kohle → Stahl in 4 s/.test((await page.evaluate(() => window.__tk.base.hoverText())) ?? ''), 'Info am Hochofen zeigt das Rezept');
  await page.evaluate(() => {
    const t = window.__tk.base;
    t.place('mine', -15, 17, 0);
    for (let x = -13; x <= -4; x++) t.place('band', x, 17, 0);
    t.place('band', -1, 17, 0); t.place('band', 0, 17, 0);
    t.place('lager', 1, 17, 0);
    t.feed(-3, 17, 'eisenbarren', 5);
    t.ticks(500);
  });
  await sleep(300);
  b2 = await baseState();
  check(b2.stock.stahl >= 3, `Kohle-Mine und Hochofen liefern Stahl ins Lager (${b2.stock.stahl})`);
  const steelLabel = await page.evaluate(() => window.__tk.base.storage().stahl);
  // Bei voller Leiste fallen die Namen weg, die Symbole bleiben
  check(/^\d+ \/ 100( Stahl)?$/.test(steelLabel?.text ?? ''), `Stahl steht in der Leiste oben (${steelLabel?.text})`);
  await page.screenshot({ path: path.join(shots, 'smoke-stahl.png') });

  // 12c) Leuchtkerne: Klick auf die Mine fragt, Kern I und II, Glühen, Abriss gibt alles zurück
  await page.evaluate(() => window.__game.scene.getScene('base').cameras.main.centerOn(-10 * 32, 18 * 32));
  await sleep(200);
  await clickTile(-15, 17); await sleep(150);
  check((await page.evaluate(() => window.__game.scene.getScene('base').inputLocked)) === false, 'ohne Leuchterz keine Abfrage, nur ein Hinweis');
  await page.evaluate(() => window.__tk.base.give('leuchterz', 40));
  await clickTile(-15, 17); await sleep(150);
  await btn('yes'); await sleep(200);
  b2 = await baseState();
  check(b2.stock.leuchterz === 30 && (await page.evaluate(() => window.__tk.base.coreViews())) === 1, `Leuchtkern I per Klick und Abfrage eingesetzt (${b2.stock.leuchterz} Leuchterz übrig)`);
  { const p = await at(-15, 17); await page.mouse.move(p.x + 8, p.y + 8); await sleep(150); }
  const coreHover = (await page.evaluate(() => window.__tk.base.hoverText())) ?? '';
  check(/Bohrmine · Leuchtkern I\n/.test(coreHover) && /1 alle 1,3 s/.test(coreHover) && /Leuchtkern II für 25 Leuchterz/.test(coreHover), 'Info zeigt Kern, kürzere Zeit und das Angebot für Kern II');
  await clickTile(-15, 17); await sleep(150);
  await btn('yes'); await sleep(200);
  check((await baseState()).stock.leuchterz === 5 && (await page.evaluate(() => window.__tk.base.coreViews())) === 2, 'Leuchtkern II eingesetzt');
  await page.screenshot({ path: path.join(shots, 'smoke-kern.png') });
  await clickTile(-15, 17, 'right');
  check((await baseState()).stock.leuchterz === 40 && (await page.evaluate(() => window.__tk.base.coreViews())) === 0, 'Abriss gibt das Leuchterz zurück');

  // 13) Ablauf Basis ↔ Einsatz: Ausrüstung wirkt, Fabrik läuft weiter, Kristallerz kommt genau einmal an
  await page.evaluate(() => { window.__tk.base.clear(); window.__tk.base.setTiers(3, 2); window.__tk.base.save(); });
  await page.goto(`http://localhost:${PORT}/?test=1&schnell=1`);
  await page.waitForFunction(() => window.__tk && window.__tk.state().scene === 'base', null, { timeout: 15000 });
  check(true, 'Spiel startet in der Basis');
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'menu', null, { timeout: 3000 });
  await page.keyboard.press('Escape');
  await page.waitForFunction(() => window.__tk.state().scene === 'base', null, { timeout: 3000 });
  check(true, 'Esc in der Klassenwahl führt zurück in die Basis');
  { const e = await at(31, 19); await page.mouse.click(e.x, e.y); }
  await page.waitForFunction(() => window.__tk.state().scene === 'menu', null, { timeout: 3000 });
  check(true, 'Klick auf den Aufzug führt zur Klassenwahl');
  await startRun('1');
  s = await state();
  check(s.maxHp === 120 && Math.abs(s.gearDamage - 1.4) < 1e-9, `Ausrüstung wirkt im Einsatz (${s.maxHp} Leben, Schaden ×${s.gearDamage})`);
  const ft0 = (await baseState()).tick;
  await sleep(2500);
  await pickIfLevelUp();
  const ft1 = (await baseState()).tick;
  check(ft1 - ft0 >= 10, `Fabrik läuft während des Einsatzes weiter (+${ft1 - ft0} Takte)`);
  await page.evaluate(() => { window.__tk.setInvincible(true); window.__tk.giveOre(7); });
  const info2 = await page.evaluate(() => window.__tk.mapInfo());
  await page.evaluate((v) => window.__tk.teleport(v.x, v.y), info2.elevator);
  for (let i = 0; i < 30 && (await state()).scene !== 'result'; i++) { await pickIfLevelUp(); await sleep(250); }
  check((await state()).scene === 'result', 'Flucht zum Ergebnis');
  await sleep(500);
  await page.screenshot({ path: path.join(shots, 'smoke-result-basis.png') });
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'base', null, { timeout: 3000 });
  b = await baseState();
  check(b.stock.kristallerz === 7, `Beute als Kristallerz im Lager (${b.stock.kristallerz})`);
  await openBase();
  b = await baseState();
  check(b.stock.kristallerz === 7, `Kristallerz nach Neuladen gespeichert, nicht doppelt (${b.stock.kristallerz})`);

  // 14) Tank und Dash
  await open();
  await page.screenshot({ path: path.join(shots, 'smoke-menu.png') });
  await startRun('4');
  s = await state();
  const rTier = await page.evaluate(() => window.__tk.base.state().tiers.ruestung);
  check(s.maxHp === 180 + 20 * (rTier - 1), `Tank startet mit 180 Leben + Rüstung (${s.maxHp}, Stufe ${rTier})`);
  await page.evaluate(() => window.__tk.setInvincible(true));
  // Heilung: 2 Leben pro Sekunde, nie über das Maximum
  // an der Spielzeit gemessen: bei wenigen Bildern pro Sekunde läuft das Spiel langsamer als die Uhr
  const t0 = await page.evaluate(() => { const r = window.__game.scene.getScene('run'); r.state.hp = 100; return r.state.timeSec; });
  await sleep(1500);
  const h1 = await page.evaluate(() => { const r = window.__game.scene.getScene('run'); return { hp: r.state.hp, t: r.state.timeSec }; });
  const rate = (h1.hp - 100) / (h1.t - t0);
  check(rate > 1.7 && rate < 2.3, `Tank heilt von selbst (${rate.toFixed(2)} Leben pro Spielsekunde)`);
  await page.evaluate(() => { const r = window.__game.scene.getScene('run'); r.state.hp = r.state.stats.maxHp - 0.5; });
  await sleep(600);
  s = await state();
  check(s.hp === s.maxHp, `Heilung bleibt beim Maximum stehen (${s.hp} / ${s.maxHp})`);
  await sleep(400);
  const p0 = await state();
  await page.keyboard.press('Space');
  await sleep(350);
  const p1 = await state();
  check(Math.hypot(p1.px - p0.px, p1.py - p0.py) >= 100, `Dash springt weg (${Math.round(Math.hypot(p1.px - p0.px, p1.py - p0.py))} px)`);
  check(p1.dashReady === false, 'Dash danach gesperrt');
  // Spielzeit läuft nur ohne Levelauswahl: bis zu 12 s warten, Levelups wegklicken
  let ready = false;
  const tReady = Date.now();
  while (!ready && Date.now() - tReady < 12000) {
    await sleep(500);
    await pickIfLevelUp();
    ready = (await state()).dashReady === true;
  }
  check(ready && Date.now() - tReady >= 5000, `Dash nach ~6 s wieder bereit (${Date.now() - tReady} ms)`);
  const spot = await page.evaluate(() => window.__tk.wallSpot());
  await page.evaluate((v) => window.__tk.teleport(v.x, v.y), spot);
  await sleep(100);
  await page.keyboard.press('Space');
  await sleep(400);
  const p2 = await state();
  check(await page.evaluate((v) => window.__tk.floorAt(v.px, v.py), p2), `Dash gegen die Wand bleibt auf dem Boden (${Math.round(p2.px)}/${Math.round(p2.py)})`);
  await page.screenshot({ path: path.join(shots, 'smoke-tank.png') });
  await page.evaluate(() => window.__tk.setInvincible(false));
  const acid = await page.evaluate(() => window.__tk.acidDashTest());
  check(acid.kept && acid.hpLost === 0, `Säure fliegt beim Dash durch (bleibt: ${acid.kept}, Schaden: ${acid.hpLost})`);
  await page.evaluate(() => window.__tk.setInvincible(true));
  // Dornen: Gegner, die den Tank berühren, nehmen Schaden
  await page.evaluate(() => window.__tk.upgrade('dornenpanzer', 3));
  const thorn0 = (await state()).thornHits;
  const tThorn = Date.now();
  while ((await state()).thornHits === thorn0 && Date.now() - tThorn < 25000) { await sleep(500); await pickIfLevelUp(); }
  check((await state()).thornHits > thorn0, `Dornen treffen berührende Gegner (${(await state()).thornHits})`);

  // 15) Klassen-Boni ohne Obergrenze
  await open();
  await startRun('1');
  await page.evaluate(() => window.__tk.upgrade('kugelhagel', 30));
  await page.evaluate(() => window.__tk.upgrade('durchschlag', 5));
  const tK = Date.now();
  while ((await state()).shots < 10 && Date.now() - tK < 20000) { await sleep(200); await pickIfLevelUp(); }
  s = await state();
  check(s.owned.kugelhagel === 30 && s.shots >= 10, `Kugelhagel 30× feuert Fächer (${s.shots} Kugeln aktiv)`);
  await page.screenshot({ path: path.join(shots, 'smoke-kugelhagel.png') });
  await open();
  await startRun('2');
  await page.evaluate(() => window.__tk.upgrade('schwarm', 30));
  s = await state();
  check(s.drones === 12, `Schwarm 30× ergibt höchstens 12 Drohnen (${s.drones})`);
  await open();
  await startRun('3');
  await page.evaluate(() => window.__tk.upgrade('splittergranate', 3));
  const g0 = (await state()).grenades;
  const tG = Date.now();
  await page.evaluate(() => window.__tk.setInvincible(true));
  while ((await state()).grenades === g0 && Date.now() - tG < 15000) {
    await sleep(300);
    await pickIfLevelUp();
    if ((await state()).scene === 'run') await page.evaluate(() => window.__tk.goToEnemy());
  }
  s = await state();
  check((s.grenades - g0) % 4 === 0 && s.grenades > g0, `Splittergranate 3× wirft 4 Granaten (${s.grenades - g0})`);
  const hp0 = s.maxHp;
  await page.evaluate(() => window.__tk.upgrade('koloss', 1));
  check((await state()).maxHp === hp0 + 25, `Koloss gibt +25 Leben (${(await state()).maxHp})`);

  // 16) Skillbaum
  await page.evaluate(() => window.__tk.base.clear());
  await open();
  await page.evaluate(() => window.__tk.progress.give('ingenieur', 5));
  await page.keyboard.press('2');
  await page.keyboard.press('k');
  await page.waitForFunction(() => window.__tk.state().scene === 'skills', null, { timeout: 5000 });
  { const p = await page.evaluate(() => window.__tk.progress.cardPos('vierterTurm')); await page.mouse.click(p.x, p.y); await sleep(200); }
  check((await page.evaluate(() => window.__tk.progress.state())).bought.ingenieur.length === 0, 'Reihe 2 ohne Reihe 1 nicht kaufbar');
  { const p = await page.evaluate(() => window.__tk.progress.cardPos('startdrohne')); await page.mouse.click(p.x, p.y); await sleep(200); }
  let pr = await page.evaluate(() => window.__tk.progress.state());
  check(pr.bought.ingenieur.includes('startdrohne'), 'Startdrohne per Klick gekauft');
  await page.screenshot({ path: path.join(shots, 'smoke-skilltree.png') });
  await page.keyboard.press('Escape');
  await page.waitForFunction(() => window.__tk.state().scene === 'menu', null, { timeout: 5000 });
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'run', null, { timeout: 5000 });
  await sleep(300);
  s = await state();
  check(s.drones === 1, `Ingenieur startet mit Drohne aus dem Skillbaum (${s.drones})`);
  await page.evaluate(() => window.__tk.grantXp(40));
  for (let i = 0; i < 12; i++) { await sleep(250); await pickIfLevelUp(); }
  const lvl = (await state()).level;
  await page.evaluate(() => window.__tk.setInvincible(true));
  { const info = await page.evaluate(() => window.__tk.mapInfo()); await page.evaluate((v) => window.__tk.teleport(v.x, v.y), info.elevator); }
  let lvlEnd = lvl;
  for (let i = 0; i < 30 && (await state()).scene !== 'result'; i++) { lvlEnd = Math.max(lvlEnd, (await state()).level); await pickIfLevelUp(); await sleep(250); }
  pr = await page.evaluate(() => window.__tk.progress.state());
  check(pr.xp.ingenieur === 5 + (lvlEnd - 1) && lvlEnd > 1, `Klassen-Erfahrung nach dem Einsatz (${pr.xp.ingenieur}, Level ${lvlEnd})`);
  await page.screenshot({ path: path.join(shots, 'smoke-result-klasse.png') });
  await openBase();
  check((await page.evaluate(() => window.__tk.progress.state())).bought.ingenieur.includes('startdrohne'), 'Skillbaum nach Neuladen gespeichert');

  // 17) Zufällige Höhlen und Schicht-Wahl
  await page.evaluate(() => window.__tk.base.clear());
  await open('');
  check((await state()).menuLayer === 1, 'Menü startet in Schicht 1');
  await page.keyboard.press('s');
  await sleep(150);
  check((await state()).menuLayer === 1, 'Schicht 2 gesperrt: S wechselt nicht');
  await startRun('1');
  const caveA = await page.evaluate(() => window.__tk.caveInfo());
  check(caveA.layer === 1 && caveA.width === 64 && caveA.check === null, `Schicht 1: zufällige Höhle erfüllt alle Regeln (${caveA.width}×${caveA.height}, ${caveA.check})`);
  await open('');
  await startRun('1');
  const caveB = await page.evaluate(() => window.__tk.caveInfo());
  check(caveA.seed !== caveB.seed, `Zwei Einsätze, zwei Höhlen (Seed ${caveA.seed} / ${caveB.seed})`);
  await page.screenshot({ path: path.join(shots, 'smoke-hoehle-zufall.png') });
  await open('&seed=7');
  await startRun('1');
  const c7a = await page.evaluate(() => JSON.stringify(window.__tk.mapInfo()));
  await open('&seed=7');
  await startRun('1');
  const c7b = await page.evaluate(() => JSON.stringify(window.__tk.mapInfo()));
  check(c7a === c7b, 'Gleicher Seed, gleiche Höhle');
  await page.evaluate(() => window.__tk.unlockLayer(2));
  await open('');
  await page.keyboard.press('s'); // erst die Wache Höhle
  await page.keyboard.press('s');
  await sleep(150);
  check((await state()).menuLayer === 2, 'Nach Freischalten: S wechselt auf Schicht 2');
  await page.screenshot({ path: path.join(shots, 'smoke-menu-schicht.png') });
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'run', null, { timeout: 5000 });
  const cave2 = await page.evaluate(() => window.__tk.caveInfo());
  check(cave2.layer === 2 && cave2.width === 84 && cave2.check === null, `Schicht 2: größere Höhle (${cave2.width}×${cave2.height}, ${cave2.check})`);
  await page.screenshot({ path: path.join(shots, 'smoke-schicht2-start.png') });
  // gemerkte Schicht 2, aber gesperrt (Spielstand zurückgesetzt) → Schicht 1
  await page.evaluate(() => window.__tk.base.clear());
  await page.goto(`http://localhost:${PORT}/?test=1&schnell=1`);
  await page.waitForFunction(() => window.__tk && window.__tk.state().scene === 'base', null, { timeout: 15000 });
  await page.evaluate(() => window.__tk.setRegistry('lastLayer', 2));
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'menu', null, { timeout: 5000 });
  check((await state()).menuLayer === 1, 'Gesperrte gemerkte Schicht fällt auf Schicht 1 zurück');
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'run', null, { timeout: 5000 });
  check((await page.evaluate(() => window.__tk.caveInfo())).layer === 1, 'Einsatz läuft dann in Schicht 1');

  // 18) Schicht 2: Panzerkäfer und Splitterflieger
  await open('&seed=4242&schicht=2');
  await startRun('1');
  await page.evaluate(() => window.__tk.setInvincible(true));
  await sleep(300);
  const hudOre = await page.evaluate(() => window.__tk.hudOreText());
  check(hudOre.includes('Leuchterz'), `HUD zeigt Leuchterz in Schicht 2 (${hudOre})`);
  const armor = await page.evaluate(() => window.__tk.armorTest());
  check(armor[0] === 5 && armor[1] === 10, `Panzerkäfer: vorne halber Schaden, hinten voller (${armor.join('/')})`);
  await page.evaluate(() => window.__tk.spawn('splitterflieger', 6));
  let overWall = false;
  for (let i = 0; i < 30 && !overWall; i++) { await sleep(100); overWall = (await state()).fliersOverWall > 0; }
  check(overWall, 'Splitterflieger fliegen über Wände');
  const tW = Date.now();
  while ((await state()).warnings < 1 && Date.now() - tW < 30000) { await sleep(500); await pickIfLevelUp(); }
  check((await state()).warnings >= 1, `Schwarm-Warnung erscheint (${(await state()).warnings})`);
  await page.screenshot({ path: path.join(shots, 'smoke-schicht2-warnung.png') });
  // Spielzeit steht während der Level-up-Auswahl; Flieger sterben schnell, daher den Zähler prüfen
  const tS = Date.now();
  while ((await state()).swarmFliers === 0 && Date.now() - tS < 8000) { await sleep(250); await pickIfLevelUp(); }
  s = await state();
  check(s.swarmFliers >= 5, `Nach der Warnung kommt der Schwarm (${s.swarmFliers} Flieger)`);
  await page.evaluate(() => window.__tk.spawn('panzerkaefer', 3));
  await sleep(600);
  await page.screenshot({ path: path.join(shots, 'smoke-schicht2.png') });
  s = await state();
  check(s.kinds.panzerkaefer >= 3, `Panzerkäfer erscheinen (${s.kinds.panzerkaefer})`);
  const gemsOk = await page.evaluate(() => window.__tk.gemsOnFloor());
  check(gemsOk, 'Erfahrungs-Kristalle liegen nur auf Boden');
  // Leistung: viele Gegner
  await page.evaluate(() => window.__tk.spawn('schwaermer', 600));
  await sleep(1500);
  const fps = [];
  for (let i = 0; i < 6; i++) { await sleep(500); fps.push(await page.evaluate(() => window.__tk.fps())); }
  console.log(`INFO fps bei ~600 Gegnern: ${fps.map((f) => Math.round(f)).join('/')}`);

  // 18b) Brutmutter-Sieg schaltet Schicht 2 frei
  await page.evaluate(() => window.__tk.base.clear());
  await open();
  await startRun('1');
  await page.evaluate(() => window.__tk.setInvincible(true));
  for (let i = 0; i < 160 && (await state()).bossHp <= 0; i++) { await sleep(500); await pickIfLevelUp(); }
  await page.evaluate(() => window.__tk.killBoss());
  await page.waitForFunction(() => window.__tk.state().scene === 'result', null, { timeout: 5000 });
  check((await state()).result.outcome === 'sieg', 'Brutmutter besiegt');
  check((await page.evaluate(() => window.__tk.progress.state())).bossesBeaten.includes(1), 'Sieg über die Brutmutter gespeichert');
  await sleep(700); // Ergebnis nimmt Tasten erst nach kurzer Zeit an
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'base', null, { timeout: 3000 });
  await sleep(200);
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => window.__tk.state().scene === 'menu', null, { timeout: 3000 });
  await page.keyboard.press('s'); // erst die Wache Höhle
  await page.keyboard.press('s');
  await sleep(150);
  check((await state()).menuLayer === 2, 'Danach wechselt S auf Schicht 2');

  // 19) Kristallkönigin: Säulen, Strahl, Sieg bringt Leuchterz und den Endlosmodus
  await page.evaluate(() => window.__tk.base.clear());
  await open('&seed=4242&schicht=2');
  await startRun('1');
  await page.evaluate(() => window.__tk.setInvincible(true));
  for (let i = 0; i < 160 && !((await state()).kinds.koenigin === 1); i++) { await sleep(500); await pickIfLevelUp(); }
  check((await state()).kinds.koenigin === 1, 'Kristallkönigin erscheint');
  const tQ = Date.now();
  while (Date.now() - tQ < 12000) {
    s = await state();
    if (s.pillars > 0 && s.beams > 0) break;
    await sleep(300);
    await pickIfLevelUp();
  }
  s = await state();
  check(s.pillars > 0 && s.beams > 0, `Säulen wachsen und Strahl feuert (${s.pillars} Säulen, ${s.beams} Strahlen)`);
  await page.screenshot({ path: path.join(shots, 'smoke-koenigin.png') });
  const tGone = Date.now();
  // Spielzeit steht während der Level-up-Auswahl still, daher großzügig in Echtzeit warten
  while ((await state()).pillarsGone === 0 && Date.now() - tGone < 30000) { await sleep(300); await pickIfLevelUp(); }
  check((await state()).pillarsGone > 0, `Säulen zerfallen wieder (${(await state()).pillarsGone})`);
  check(await page.evaluate(() => window.__tk.caveConnected()), 'Höhle bleibt mit Säulen verbunden');
  await page.evaluate(() => window.__tk.killBoss());
  // ab der Königin ist der Endlosmodus frei: erst kommt die Frage, 1 = Beute sichern
  for (let i = 0; i < 60 && (await state()).scene !== 'descend'; i++) { await pickIfLevelUp(); await sleep(150); }
  check((await state()).scene === 'descend', 'Nach der Königin kommt „Hoch oder tiefer?“');
  await sleep(900);
  await page.keyboard.press('1');
  await page.waitForFunction(() => window.__tk.state().scene === 'result', null, { timeout: 5000 });
  s = await state();
  check(s.result.outcome === 'sieg' && s.result.layer === 2 && s.result.glow > 0, `Sieg über die Königin bringt Leuchterz (${s.result.glow})`);
  await sleep(400);
  await page.screenshot({ path: path.join(shots, 'smoke-koenigin-sieg.png') });
  const glow = (await page.evaluate(() => window.__tk.base.state())).stock.leuchterz;
  check(glow > 0, `Leuchterz liegt im Lager (${glow})`);
  check((await page.evaluate(() => window.__tk.progress.state())).bossesBeaten.includes(2), 'Königin als besiegt gespeichert');
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole${errors.length ? ': ' + errors.slice(0, 3).join(' | ') : ''}`);
process.exit(failed ? 1 : 0);
