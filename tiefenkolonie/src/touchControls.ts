import type Phaser from 'phaser';
import { isTouch, onTouchChange, readStick, setTouch, type Vec } from './logic/touch';
import type { RunScene } from './scenes/RunScene';
import { T } from './texts/de';

/**
 * Stick und Knöpfe für den Einsatz am Handy. Sie liegen als Seiten-Elemente über dem Spiel:
 * so sind sie auf jedem Bildschirm daumengroß und nutzen die Ränder neben dem Bild.
 */

/** Laufrichtung vom Stick, liest der Einsatz in jedem Bild. */
export const stick: Vec = { x: 0, y: 0 };

/** Wie weit der Knopf im Stick wandert (Seitenpixel). */
const REACH = 42;

const CSS = `
#touch { position: fixed; inset: 0; opacity: 0; pointer-events: none; user-select: none; -webkit-user-select: none; -webkit-touch-callout: none; font: 700 15px "Trebuchet MS", system-ui, sans-serif; color: #fff; }
#touch * { box-sizing: border-box; touch-action: none; }
#touch.an { opacity: 1; }
#touch.an .zone, #touch.an button { pointer-events: auto; }
#touch .zone { position: absolute; left: 0; bottom: 0; width: 45%; height: 72%; }
#touch .ring { position: absolute; left: calc(18px + env(safe-area-inset-left)); bottom: calc(18px + env(safe-area-inset-bottom)); width: 128px; height: 128px; border-radius: 50%; border: 3px solid #ffffff66; background: #1b123099; pointer-events: none; }
#touch .knopf { position: absolute; left: 50%; top: 50%; width: 54px; height: 54px; margin: -27px; border-radius: 50%; background: #3ce8d8cc; }
#touch button { position: absolute; padding: 0; border-radius: 50%; border: 3px solid #ffffff66; background: #1b1230b3; color: inherit; font: inherit; }
#touch button:active { background: #4a2f66e6; }
#touch button.wartet { opacity: 0.5; }
#touch .dash { right: calc(18px + env(safe-area-inset-right)); bottom: calc(24px + env(safe-area-inset-bottom)); width: 88px; height: 88px; border: 0; background: radial-gradient(closest-side, #2b1c48 84%, transparent 86%), conic-gradient(#ffe14d calc(var(--voll, 1) * 360deg), #ffffff40 0); }
#touch .faehigkeit { right: calc(116px + env(safe-area-inset-right)); bottom: calc(18px + env(safe-area-inset-bottom)); width: 72px; height: 72px; font-size: 14px; border-color: #ffb020; }
#touch .pause { right: calc(18px + env(safe-area-inset-right)); top: 28%; width: 48px; height: 48px; }
#touch .pause::before { content: ''; position: absolute; left: 50%; top: 50%; width: 6px; height: 18px; margin: -9px -8px; border: solid #fff; border-width: 0 5px; }
#dreh { display: none; position: fixed; left: 12px; right: 12px; top: 24px; text-align: center; color: #ffe14d; font: 700 18px "Trebuchet MS", system-ui, sans-serif; pointer-events: none; }
@media (orientation: portrait) { #dreh.an { display: block; } }
`;

/** Merkt sich, ob mit Finger oder mit Tastatur und Maus gespielt wird. Vor dem Spielstart aufrufen. */
export function watchInputMode() {
  setTouch(window.matchMedia('(pointer: coarse)').matches);
  window.addEventListener('pointerdown', (e) => setTouch(e.pointerType === 'touch'), true);
  window.addEventListener('keydown', () => setTouch(false), true);
}

function el<K extends keyof HTMLElementTagNameMap>(tag: K, cls: string, parent: HTMLElement): HTMLElementTagNameMap[K] {
  const e = document.createElement(tag);
  e.className = cls;
  parent.appendChild(e);
  return e;
}

export function installTouch(game: Phaser.Game) {
  document.head.appendChild(document.createElement('style')).textContent = CSS;
  const box = el('div', '', document.body);
  box.id = 'touch';
  const zone = el('div', 'zone', box);
  const ring = el('div', 'ring', box);
  const knob = el('div', 'knopf', ring);
  const button = (cls: string, label: string, press: (r: RunScene) => void) => {
    const b = el('button', cls, box);
    b.type = 'button';
    b.tabIndex = -1;
    b.addEventListener('pointerdown', (e) => {
      e.preventDefault();
      if (game.scene.isActive('run')) press(game.scene.getScene('run') as RunScene);
    });
    b.setAttribute('aria-label', label);
    return b;
  };
  const dash = button('dash', T.hud.touch.dash, (r) => r.startDash());
  dash.textContent = T.hud.touch.dash;
  const ability = button('faehigkeit', '', (r) => r.useAbility());
  button('pause', T.hud.touch.pause, (r) => r.pauseRun());
  const turn = el('div', '', document.body);
  turn.id = 'dreh';
  turn.textContent = T.hud.touch.turn;

  // Der Stick springt unter den Daumen, egal wo links unten man tippt.
  let finger: number | null = null;
  let mid: Vec = { x: 0, y: 0 };
  const aim = (dx: number, dy: number) => {
    const s = readStick(dx, dy, REACH);
    stick.x = s.dir.x;
    stick.y = s.dir.y;
    knob.style.transform = `translate(${s.knob.x}px, ${s.knob.y}px)`;
  };
  const release = () => {
    finger = null;
    ring.style.transform = '';
    aim(0, 0);
  };
  zone.addEventListener('pointerdown', (e) => {
    if (finger !== null) return;
    e.preventDefault();
    finger = e.pointerId;
    zone.setPointerCapture(finger);
    const r = ring.getBoundingClientRect();
    const home = { x: r.left + r.width / 2, y: r.top + r.height / 2 };
    // im Ring getippt: gleich in diese Richtung laufen, sonst den Ring holen
    if (Math.hypot(e.clientX - home.x, e.clientY - home.y) <= r.width / 2) mid = home;
    else {
      mid = { x: e.clientX, y: e.clientY };
      ring.style.transform = `translate(${mid.x - home.x}px, ${mid.y - home.y}px)`;
    }
    aim(e.clientX - mid.x, e.clientY - mid.y);
  });
  zone.addEventListener('pointermove', (e) => { if (e.pointerId === finger) aim(e.clientX - mid.x, e.clientY - mid.y); });
  for (const ev of ['pointerup', 'pointercancel', 'lostpointercapture'] as const) {
    zone.addEventListener(ev, (e) => { if (e.pointerId === finger) release(); });
  }
  box.addEventListener('contextmenu', (e) => e.preventDefault());

  // Nur im laufenden Einsatz zeigen. Bei Level-up und Pause bleibt der Daumen auf dem Stick gültig.
  let shown = '';
  game.events.on('step', () => {
    const on = isTouch() && game.scene.isActive('run');
    const run = on ? (game.scene.getScene('run') as RunScene) : null;
    const label = (run && T.hud.touch.ability[run.classId]) ?? '';
    const full = run ? run.dash.readyFrac.toFixed(2) : '1';
    const key = `${on}|${label}|${run?.abilityReady}|${full}|${isTouch()}`;
    if (key === shown) return;
    shown = key;
    box.classList.toggle('an', on);
    turn.classList.toggle('an', isTouch());
    if (!run) return;
    ability.hidden = !label;
    ability.textContent = label;
    ability.setAttribute('aria-label', label);
    ability.classList.toggle('wartet', !run.abilityReady);
    dash.style.setProperty('--voll', full);
    dash.classList.toggle('wartet', full !== '1.00');
  });
  // wer zur Tastatur greift, soll nicht am Stick weiterlaufen
  onTouchChange(() => {
    if (!isTouch()) release();
    if (game.scene.isActive('basehud')) game.scene.getScene('basehud').scene.restart();
  });
}
