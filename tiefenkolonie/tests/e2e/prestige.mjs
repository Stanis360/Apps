// Rauchtest Prestige: Sternenbaum, Neugründung, Gefahr, Vierte Wahl, Zweite Chance.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4174;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
let browser;
try {
  for (let i = 0; i < 50; i++) { try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); } }
  browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  page.on('pageerror', (e) => errors.push(String(e)));
  const tk = (fn, arg) => page.evaluate(`(${fn})(${JSON.stringify(arg) ?? ''})`);
  const state = () => tk(() => window.__tk.state());
  const prestige = () => tk(() => window.__tk.prestige.state());
  const baseState = () => tk(() => window.__tk.base.state());
  const scene = (n) => page.waitForFunction((x) => window.__tk && window.__tk.state().scene === x, n, { timeout: 15000 });
  const shot = (n) => page.screenshot({ path: path.join(root, `tests/e2e/smoke-${n}.png`) });
  const open = async () => { await page.goto(`http://localhost:${PORT}/?test=1&schnell=1&seed=4242`); await scene('base'); await sleep(300); };
  const click = async (name) => { const p = await tk((n) => window.__tk.prestige.pos(n), name); await page.mouse.click(p.x, p.y); await sleep(150); };

  // 1) Knopf in der Basis, Neugründung gesperrt ohne Königin
  await open();
  await tk(() => window.__tk.prestige.set({ earned: 940 }));
  const b = await tk(() => window.__tk.base.button('stars'));
  await page.mouse.click(b.x, b.y);
  await scene('stars');
  await sleep(200);
  await click('found');
  await click('yes').catch(() => {});
  check((await prestige()).founded === 0, 'Ohne Königin keine Neugründung');
  await shot('sterne-gesperrt');
  await page.keyboard.press('Escape');
  await scene('base');

  // 2) Neu gründen: erst Abbrechen, dann Ja
  await tk(() => { window.__tk.unlockLayer(2); window.__tk.progress.give('soldat', 10); window.__tk.prestige.set({ queenBeaten: true }); window.__tk.base.give('leuchterz', 50); window.__tk.base.place('band', 5, 5, 0); });
  await page.keyboard.press('Enter');
  await scene('menu');
  await page.keyboard.press('Escape');
  await scene('base');
  await sleep(300);
  await shot('basis-bereit');
  await page.keyboard.press('p');
  await scene('stars');
  await sleep(200);
  await click('found');
  await shot('neugruendung');
  await click('no');
  check((await prestige()).founded === 0, 'Abbrechen löscht nichts');
  await click('found');
  await click('yes');
  let p = await prestige();
  let bs = await baseState();
  check(p.founded === 1 && p.stars === 9 && p.earned === 0, `Gegründet: ${p.stars} Sterne`);
  check(bs.stock.leuchterz === 0 && bs.belts === 0, 'Fabrik und Lager sind neu');
  check((await tk(() => window.__tk.progress.state())).xp.soldat === 10, 'Klassen-Erfahrung bleibt');

  // 3) Kaufen
  await click('vierteWahl');
  check((await prestige()).bought.length === 0, 'Reihe 2 ist ohne Reihe 1 gesperrt');
  for (const id of ['reicheAdern', 'vierteWahl', 'zweiteChance', 'startkapital']) await click(id);
  p = await prestige();
  check(p.bought.length === 4, `Vier Boni gekauft (${p.bought.join(', ')})`);
  check((await baseState()).stock.eisenbarren >= 100, 'Startkapital wirkt sofort');
  await shot('sterne');
  await tk(() => window.__tk.prestige.set({ stars: 30 }));
  await click('power');
  await click('power');
  check((await prestige()).power === 2, 'Sternenkraft Stufe 2');

  // 4) Nach dem Neuladen noch da
  await open();
  p = await prestige();
  check(p.founded === 1 && p.bought.length === 4 && p.power === 2, 'Prestige übersteht das Neuladen');
  await shot('basis-neu');

  // 5) Gefahr im Menü, Vierte Wahl, Zweite Chance, Beute
  await page.keyboard.press('Enter');
  await scene('menu');
  await page.keyboard.press('g');
  await sleep(150);
  check((await prestige()).danger === 1, 'G wählt Gefahr 1');
  await shot('menu-gefahr');
  await page.keyboard.press('1');
  await page.keyboard.press('Enter');
  await scene('run');
  await sleep(1500);
  let s = await state();
  check(s.maxHp === 110, `Sternenkraft gibt Startleben (${s.maxHp})`);
  await tk(() => window.__tk.grantXp(5));
  await scene('levelup');
  await sleep(500);
  await shot('vierte-wahl');
  // die Karten nehmen erst nach einer kurzen Sperre (Spielzeit) Tasten an
  for (let i = 0; i < 20 && (await state()).scene === 'levelup'; i++) { await page.keyboard.press('4'); await sleep(250); }
  s = await state();
  check(s.scene === 'run' && Object.keys(s.owned).length > 0, `Vierte Karte ist wählbar (${Object.keys(s.owned)})`);
  const boss = await tk(() => { window.__tk.spawn('spucker', 1); return window.__game.scene.getScene('run').activeEnemies().find((e) => e.kind === 'spucker').maxHp; });
  check(boss === 37.5, `Gefahr 1: Spucker mit 25 % mehr Leben (${boss})`);
  await tk(() => { window.__tk.giveOre(100); window.__tk.hurt(9999); });
  await sleep(300);
  s = await state();
  check(s.scene === 'run' && s.hp > 0 && s.hp <= s.maxHp / 2 + 1, `Zweite Chance: weiter mit ${s.hp} Leben`);
  await shot('zweite-chance');
  await tk(() => window.__tk.hurt(9999));
  await sleep(200);
  check((await state()).scene === 'run', '2 Sekunden Schutz danach');
  for (let i = 0; i < 40 && (await state()).scene !== 'result'; i++) { await tk(() => { if (window.__tk.state().scene === 'run') window.__tk.hurt(9999); }); await sleep(200); }
  s = await state();
  check(s.scene === 'result' && s.result.outcome === 'tod', 'Beim zweiten Mal ist Schluss');
  check(s.result.ore === 75 && s.result.bonusOre === 25, `Beute mit Gefahr und Reichen Adern, halbiert (${s.result.ore}, davon ${s.result.bonusOre})`);
  await sleep(300);
  await shot('ergebnis-bonus');
  check((await prestige()).earned === 75, 'Beute zählt für die nächsten Sterne');
} catch (e) {
  console.log('FEHLER', e.message);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
check(errors.length === 0, `keine Fehler in der Konsole ${errors.slice(0, 3).join(' | ')}`);
process.exit(failed ? 1 : 0);
