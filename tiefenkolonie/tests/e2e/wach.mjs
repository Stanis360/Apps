// Rauchtest Wache Höhle: Freischaltung, Wahl im Menü (Tastatur und Finger), stärkere Gegner, Kristallerz-Bonus.
import { spawn, execSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const { chromium, devices } = createRequire(import.meta.url)('playwright');
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const PORT = 4192;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const errors = [];
let failed = false;
const check = (cond, msg) => { console.log(`${cond ? 'OK  ' : 'FEHLER'} ${msg}`); if (!cond) failed = true; };

execSync('npx vite build --outDir dist-wach', { cwd: root, stdio: 'ignore' });
const server = spawn(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--outDir', 'dist-wach', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' });
let browser;
try {
  for (let i = 0; i < 50; i++) { try { await fetch(`http://localhost:${PORT}/`); break; } catch { await sleep(200); } }
  browser = await chromium.launch();
  for (const touch of [false, true]) {
    const who = touch ? 'Handy' : 'Tastatur';
    const ctx = await browser.newContext(touch ? { ...devices['Pixel 7 landscape'] } : { viewport: { width: 1280, height: 720 } });
    const page = await ctx.newPage();
    page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
    page.on('pageerror', (e) => errors.push(String(e)));
    const run = (fn, a) => page.evaluate(fn, a);
    const state = () => run(() => window.__tk.state());
    const scene = (n) => page.waitForFunction((x) => window.__tk && window.__tk.state().scene === x, n, { timeout: 15000 });
    const menu = () => run(() => { const m = window.__game.scene.getScene('menu'); return { layer: m.layer, awake: m.awake, name: m.layerText.text, hint: m.layerHint.text }; });
    const next = async () => {
      if (touch) {
        const p = await run(() => { const t = window.__game.scene.getScene('menu').layerText, r = window.__game.canvas.getBoundingClientRect(); return { x: r.left + (t.x * r.width) / 1280, y: r.top + (t.y * r.height) / 720 }; });
        await page.touchscreen.tap(p.x, p.y);
      } else await page.keyboard.press('s');
      await sleep(200);
    };

    await page.goto(`http://localhost:${PORT}/?test=1&seed=4242`);
    await scene('base');
    await run(() => window.__game.scene.getScene('base').scene.start('menu'));
    await scene('menu');
    await sleep(300);
    await next();
    check(!(await menu()).awake, `${who}: ohne Sieg über die Brutmutter gesperrt`);
    await run(() => { window.__tk.unlockLayer(2); window.__tk.prestige.set({ founded: 2, danger: 2 }); window.__game.scene.getScene('menu').scene.restart(); });
    await sleep(400);
    await next();
    let m = await menu();
    check(m.layer === 1 && m.awake && m.name.includes('Wache Höhle') && m.hint.includes('+50 %'), `${who}: nach dem Sieg wählbar (${m.name})`);
    const gap = await run(() => {
      const s = window.__game.scene.getScene('menu'), b = (t) => t.getBounds();
      return [b(s.layerHint).top - b(s.layerText).bottom, b(s.dangerText).top - b(s.layerHint).bottom, s.cards[0].c.getBounds().top - b(s.dangerText).bottom].map(Math.round);
    });
    console.log(`     Abstände Name, Hinweis, Gefahr, Karten: ${gap}`);
    await page.screenshot({ path: path.join(root, `tests/e2e/smoke-wach-menu-${touch ? 'handy' : 'pc'}.png`) });
    await next();
    m = await menu();
    check(m.layer === 2 && !m.awake, `${who}: danach kommt Schicht 2`);
    await next();
    await next();
    check((await menu()).awake, `${who}: einmal rundherum`);

    const start = async () => { await run(() => { const s = window.__game.scene.getScene('menu'); s.scene.start('run', { classId: 'ingenieur', layer: s.layer, awake: s.awake }); }); await scene('run'); await sleep(500); };
    if (touch) await start(); else { await page.keyboard.press('Enter'); await scene('run'); await sleep(500); }
    await run(() => window.__tk.setInvincible(true));
    const stats = () => run(() => { const r = window.__game.scene.getScene('run'); r.state.ore = 100; const e = r.spawnEnemyAt('schwaermer', r.player.x + 200, r.player.y); const o = { awake: r.awake, hp: e.maxHp, dmg: r.enemyDmg, ore: r.securedOre }; e.destroy(); return o; });
    let s = await stats();
    check(s.awake && Math.abs(s.hp - 22.5) < 1e-6 && Math.abs(s.dmg - 1.95) < 1e-6 && s.ore === 225, `${who}: Gegner und Beute mit Gefahr 2 (${JSON.stringify(s)})`);
    await page.screenshot({ path: path.join(root, `tests/e2e/smoke-wach-einsatz-${touch ? 'handy' : 'pc'}.png`) });

    if (!touch) {
      // Endlosmodus: bleibt in der nächsten Tiefe wach
      await run(() => { window.__tk.unlockLayer(3); window.__tk.spawn('boss', 1); window.__tk.killBoss(); });
      for (let i = 0; i < 60 && (await state()).scene !== 'descend'; i++) { if ((await state()).scene === 'levelup') await page.keyboard.press('1'); await sleep(200); }
      await run(() => { const r = window.__game.scene.getScene('run'); window.__game.scene.stop('descend'); r.descend(); });
      await page.waitForFunction(() => window.__tk.state().scene === 'run' && window.__tk.state().depth === 1, null, { timeout: 15000 });
      await sleep(400);
      s = await stats();
      check(s.awake && Math.abs(s.hp - 33.75) < 1e-6, `Tiefe 1 bleibt wach (${JSON.stringify(s)})`);
      await run(() => { window.__game.scene.getScene('run').endRun('flucht'); });
      await scene('result');
      const res = (await state()).result;
      check(res.ore === 225 && res.bonusOre === 125, `Ergebnis: ${res.ore} Kristallerz, davon ${res.bonusOre} Bonus`);
      await run(() => window.__game.scene.getScene('result').scene.start('menu'));
      await scene('menu');
      await sleep(300);
      check((await menu()).awake, 'Das Menü merkt sich die Wahl');
      await next();
      await next();
      check((await menu()).layer === 3, 'Schicht 3 erreichbar');
    }
    await ctx.close();
  }
  check(errors.length === 0, `Keine Fehler in der Konsole ${errors.slice(0, 3)}`);
} catch (e) {
  console.error(e);
  failed = true;
} finally {
  await browser?.close();
  server.kill();
}
process.exit(failed ? 1 : 0);
