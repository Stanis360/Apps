// Verbindet Spielregeln, Darstellung, Eingabe und Speichern.
import { Game } from './sim.js';
import { View } from './view.js';
import { Input } from './input.js';
import { UI, h, N } from './ui.js';
import { TICK, BUILDINGS, ITEM_IDS, ITEMS } from './data.js';
import { startAudio, setVolumes, suspend } from './audio.js';

const KEY = 'fjordwerk.';
const store = { get(k) { try { return localStorage.getItem(KEY + k); } catch { return null; } }, set(k, v) { try { localStorage.setItem(KEY + k, v); return true; } catch { return false; } } };
const parse = (s) => { try { return s ? JSON.parse(s) : null; } catch { return null; } };
const b64 = (u) => { let s = ''; for (let i = 0; i < u.length; i += 8192) s += String.fromCharCode(...u.subarray(i, i + 8192)); return btoa(s); };
async function pack(o) { const t = JSON.stringify(o); if (!self.CompressionStream) return 'J' + b64(new TextEncoder().encode(t)); const r = new Response(new Blob([t]).stream().pipeThrough(new CompressionStream('gzip'))); return 'Z' + b64(new Uint8Array(await r.arrayBuffer())); }
async function unpack(s) { const u = Uint8Array.from(atob(s.slice(1)), (c) => c.charCodeAt(0)); if (s[0] === 'J') return JSON.parse(new TextDecoder().decode(u)); if (s[0] !== 'Z') throw new Error('Unbekannter Code'); return JSON.parse(await new Response(new Blob([u]).stream().pipeThrough(new DecompressionStream('gzip'))).text()); }

class App {
  constructor() {
    this.canvas = document.getElementById('c'); this.speed = 1; this.acc = 0; this.playing = false; this.clip = null;
    const phone = matchMedia('(pointer: coarse)').matches; this.opts = { quality: phone ? 'mittel' : 'hoch', sfx: 0.7, music: 0.5, day: true, weather: true, signs: true, questMin: false, ...parse(store.get('opts')) };
  }
  opt(k, v) { this.opts[k] = v; store.set('opts', JSON.stringify(this.opts)); }
  boot() {
    this.view = new View(this.canvas, this.opts.quality); this.view.dayOn = this.opts.day; this.view.weatherOn = this.opts.weather; this.ui = new UI(this);
    this.view.onSlow = () => { const n = { hoch: 'mittel', mittel: 'niedrig' }[this.opts.quality]; if (!n || !this.playing) return; this.opt('quality', n); this.view.setQuality(n); this.ui.toast(`Es lief zu langsam. Die Grafik steht jetzt auf „${n === 'mittel' ? 'Normal' : 'Sparsam'}“`, 'Einstellungen', () => this.ui.open('menu')); };
    const keys = [...ITEM_IDS.map((k) => ['item', k]), ...Object.keys(BUILDINGS).map((k) => ['b', k]), ...[1, 2, 3, 4, 5, 6].map((i) => ['b', 'haus' + i])]; this.ui.atlas(keys, this.view.renderIcons(keys));
    const raw = store.get('auto'), hot = window.claude?.hot?.data?.save, s = hot || parse(raw); let g = null; if (s) { try { g = Game.load(s); this.saved = s; } catch (e) { console.warn(e); } } if (!g && raw) { store.set('kaputt', raw); this.broken = true; }
    this.setGame(g || new Game(1 + ((Math.random() * 1e6) | 0))); this.input = new Input(this); setVolumes(this.opts.sfx, this.opts.music);
    addEventListener('resize', () => this.view.resize()); new ResizeObserver(() => this.view.resize()).observe(this.canvas);
    document.addEventListener('visibilitychange', () => { if (document.hidden) { this.hiddenAt = Date.now(); this.save(true); suspend(true); } else { suspend(false); this.back(); } }); addEventListener('pagehide', () => this.save(true));
    try { window.claude?.hot?.snapshot?.(() => ({ save: this.playing ? this.g.save() : this.saved })); } catch { /* nur in der Vorschau */ }
    this.view.canvas.addEventListener('webglcontextlost', (e) => { e.preventDefault(); this.save(); this.dead = true; }); this.view.canvas.addEventListener('webglcontextrestored', () => { this.dead = false; this.view.setGame(this.g); });
    this.toStart(); this.last = performance.now(); requestAnimationFrame((t) => this.loop(t)); setInterval(() => { if (this.playing && !document.hidden) this.save(); }, 20000); this.cloud();
  }
  setGame(g) { this.g = g; this.off?.(); this.off = g.on((t, d) => this.event(t, d)); this.sel = null; this.view.setGame(g); this.view.clock = (g.time * 0.5 + 60) % this.view.dayLen; }
  event(t, d) { if (t === 'land') return; if (t === 'built') { d.born = this.view.t; return; } if (this.playing) this.ui.event(t, d); }
  select(e) { this.sel = e; this.ui.select(e); this.input?.redraw(); }
  setSpeed(s) { this.speed = s; this.ui.speed(); }
  wake() { startAudio(); }

  // ---------- Titelbild ----------
  toStart() {
    this.playing = false; this.ui.closeAll(); this.input?.setTool(null); this.ui.el.classList.remove('on'); this.ui.labels.style.display = 'none'; this.view.td = this.view.dist = 46; const st = document.getElementById('start'), M = document.getElementById('menu'); st.classList.remove('off'); st.inert = false;
    const s = this.saved; M.replaceChildren(...[this.broken && h('p', {}, 'Der letzte Stand ließ sich nicht lesen. Eine Kopie bleibt in diesem Browser liegen.'), s && h('button.act.pri', { onclick: () => this.go() }, 'Weiterspielen', h('small', {}, `${N(this.g.pop)} Bewohner`)), h('button.act' + (s ? '' : '.pri'), { onclick: () => { if (s) this.confirmNew(M); else this.go(); } }, 'Neues Spiel'), this.cloudSave && h('button.act', { onclick: () => this.takeCloud() }, 'Stand vom anderen Gerät', h('small', {}, new Date(this.cloudSave.at).toLocaleString('de-DE', { dateStyle: 'short', timeStyle: 'short' })))].filter(Boolean));
  }
  confirmNew(M) { M.replaceChildren(h('p', {}, 'Ein neues Spiel ersetzt den laufenden Stand. Willst du ihn behalten, tippe auf Zurück und dann auf Weiterspielen. Im Spiel sicherst du ihn unter Menü, Spielstände.'), h('button.act.pri', { onclick: () => this.toStart() }, 'Zurück'), h('button.act', { onclick: () => { this.saved = null; this.setGame(new Game(1 + ((Math.random() * 1e6) | 0))); this.go(); } }, 'Neu anfangen')); }
  go() {
    this.wake(); const st = document.getElementById('start'); st.classList.add('off'); st.inert = true; this.playing = true; this.view.td = 30; this.ui.start(); this.setSpeed(1);
    if (this.saved) { const r = this.g.offline(this.saved), neu = this.saved.year === undefined; this.saved = null; if (r) this.offlineInfo(r); if (neu) { if (this.ui.panel === 'dialog') this.news = true; else this.ui.news(); } } this.save();
  }
  offlineInfo(r) { const L = Object.entries(r.got).sort((a, b) => b[1] * ITEMS[b[0]].p - a[1] * ITEMS[a[0]].p).slice(0, 8); if (!r.taler && !L.length) return; this.ui.dialog('Willkommen zurück', [h('p', {}, `Du warst ${this.ui.dur(r.min * 60)} weg. Deine Stadt hat mit halber Kraft weitergearbeitet:`), this.ui.cost({ taler: r.taler, ...Object.fromEntries(L) }, 1, false)], [['Weiter geht es', () => { if (this.news) { this.news = false; this.ui.news(); } }, 1]]); }
  back() { const t = Date.now() - (this.hiddenAt || Date.now()); this.last = performance.now(); if (this.playing && t > 120000) { const s = this.g.save(); s.at = this.hiddenAt; const r = this.g.offline(s); if (r) this.offlineInfo(r); } this.hiddenAt = null; if (t > 60000 && this.db) this.cloud(); }

  // ---------- Speichern ----------
  save(now) { if (!this.playing) return true; const s = this.g.save(); if (document.hidden && this.hiddenAt) s.at = this.hiddenAt; const ok = store.set('auto', JSON.stringify(s)); if (!ok && !this.warned) { this.warned = true; if (!this.db) this.ui.toast('Dieser Browser speichert hier nicht. Sichere deinen Stand mit dem Code im Menü.'); } if (this.db && (now || Date.now() - (this.cloudAt || 0) > 120000)) this.toCloud(s); return ok; }
  slotInfo(i) { const s = parse(store.get('info' + i)); return s; }
  saveSlot(i) { const s = this.g.save(); return store.set('slot' + i, JSON.stringify(s)) && store.set('info' + i, JSON.stringify({ at: s.at, pop: Math.floor(this.g.pop), time: s.time })); }
  loadSlot(i) { this.take(parse(store.get('slot' + i))); }
  take(s) { const g = Game.load(s); this.ui.closeAll(); this.setGame(g); this.saved = null; this.playing = false; this.go(); }
  async exportCode() { return pack(this.g.save()); }
  async importCode(c) { this.take(await unpack(c.replace(/\s+/g, ''))); }
  // Wer angemeldet ist, spielt auf jedem Gerät am selben Stand weiter. Nur die Person selbst kann ihn lesen.
  async cloud() {
    try {
      if (!window.claude?.use) return; const [db, user] = await Promise.all([window.claude.use('db'), window.claude.use('user')]); const id = user && (await user.id()); if (!db || !id) return; this.dev = store.get('dev') || Math.random().toString(36).slice(2, 10); store.set('dev', this.dev);
      this.doc = db.doc(`data/users/${id}/stand`); const s = await this.doc.get(); if (!s.exists && s.metadata?.fromCache) return; this.db = db; if (!s.exists) return; const d = s.data(), local = parse(store.get('auto')); if (d.dev !== this.dev && d.at > (local?.at || 0) + 5000) { this.cloudSave = d; if (!this.playing) this.toStart(); else this.ui.toast('Auf einem anderen Gerät gibt es einen neueren Stand', 'Laden', () => this.takeCloud(), { ms: 12000 }); }
    } catch (e) { console.warn('Kein Speicher in der Cloud', e); }
  }
  async takeCloud() { try { const s = await unpack(this.cloudSave.z); this.cloudSave = null; this.take(s); } catch (e) { console.warn(e); this.ui.toast('Der Stand ließ sich nicht laden'); } }
  async toCloud(s) { if (this.cloudSave) return; if (this.busy) { this.later = s; return; } this.busy = true; this.cloudAt = Date.now(); try { await this.doc.set({ z: await pack(s), at: s.at, dev: this.dev, pop: Math.floor(this.g.pop) }); this.cloudOk = Date.now(); } catch (e) { console.warn(e); this.cloudErr = true; } this.busy = false; const n = this.later; this.later = null; if (n) this.toCloud(n); }
  cloudText() { return this.cloudOk ? `Zuletzt für deine anderen Geräte gesichert um ${new Date(this.cloudOk).toLocaleTimeString('de-DE', { timeStyle: 'short' })}.` : 'Der Stand liegt in diesem Browser.'; }

  // ---------- Bild für Bild ----------
  loop(t) {
    requestAnimationFrame((n) => this.loop(n)); if (this.dead || document.hidden) return; const dt = Math.min(0.25, (t - this.last) / 1000); this.last = t; const sp = this.playing ? this.speed : 1;
    this.acc += dt * sp; let n = 0; const t0 = performance.now(); while (this.acc >= TICK) { this.g.tick(); this.acc -= TICK; if (++n > 14 || performance.now() - t0 > 40) { this.acc = 0; break; } }
    if (this.playing) this.input.tick(dt); else this.view.tyaw += dt * 0.025; this.step(dt, sp);
  }
  step(dt, sp) {
    this.view.adapt(dt);
    this.view.showSigns = this.opts.signs && this.playing; this.view.frame(dt, this.acc / TICK, sp);
    this.uiT = (this.uiT || 0) - dt; if (this.playing) { this.ui.landLabels(); if (this.uiT <= 0) { this.uiT = 0.4; this.ui.tick(); if (this.sel && !this.g.ents.has(this.sel.id)) this.select(null); if (this.input.tool && this.input.pos) this.input.redraw(); } }
  }
}
const app = new App();
try { app.boot(); } catch (e) { console.error(e); document.getElementById('menu').replaceChildren(h('p', {}, 'Dein Gerät oder Browser zeigt hier keine 3D-Grafik (WebGL). Probiere einen aktuellen Chrome, Firefox oder Safari.')); }
if (location.hash === '#test') window.app = app;
