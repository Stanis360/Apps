import { type SfxId, type SoundSettings, type TrackId, SoundGate, parseSoundSettings } from './logic/sound';

/**
 * Töne und Musik, im Browser erzeugt (Web Audio), ohne Dateien.
 * Klingt erst nach dem ersten Klick oder Tastendruck – so wollen es die Browser.
 */
const KEY = 'tiefenkolonie-ton';

type Ctx = AudioContext;
let ctx: Ctx | null = null;
let master: GainNode, sfxBus: GainNode, musBus: GainNode;
let noiseBuf: AudioBuffer | null = null;
const gate = new SoundGate();
const listeners = new Set<() => void>();

function load(): SoundSettings {
  try { return parseSoundSettings(localStorage.getItem(KEY)); } catch { return parseSoundSettings(null); }
}
const settings: SoundSettings = load();
function save() {
  try { localStorage.setItem(KEY, JSON.stringify(settings)); } catch { /* ohne Speicher */ }
  applyVolumes();
  listeners.forEach((f) => f());
}

function ac(): Ctx | null {
  if (!ctx) {
    const C = window.AudioContext ?? (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!C) return null;
    try { ctx = new C(); } catch { return null; }
    master = ctx.createGain(); master.connect(ctx.destination);
    sfxBus = ctx.createGain(); sfxBus.connect(master);
    musBus = ctx.createGain(); musBus.connect(master);
    applyVolumes();
  }
  if (ctx.state === 'suspended') ctx.resume().catch(() => {});
  return ctx;
}

function applyVolumes() {
  if (!ctx) return;
  master.gain.value = settings.muted ? 0 : 0.8;
  sfxBus.gain.value = settings.sfx;
  musBus.gain.value = settings.music * 0.6;
}

function tone(type: OscillatorType, f0: number, f1: number, dur: number, vol = 0.2, at = 0, out: AudioNode = sfxBus) {
  const c = ctx!, t = c.currentTime + at, o = c.createOscillator(), g = c.createGain();
  o.type = type;
  o.frequency.setValueAtTime(f0, t);
  if (f1 !== f0) o.frequency.exponentialRampToValueAtTime(f1, t + dur);
  g.gain.setValueAtTime(0.0001, t);
  g.gain.exponentialRampToValueAtTime(vol, t + 0.008);
  g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
  o.connect(g); g.connect(out);
  o.start(t); o.stop(t + dur + 0.02);
}

function noise(dur: number, vol: number, filt: BiquadFilterType, f0: number, f1 = f0, at = 0, out: AudioNode = sfxBus) {
  const c = ctx!, t = c.currentTime + at;
  if (!noiseBuf) {
    noiseBuf = c.createBuffer(1, c.sampleRate, c.sampleRate);
    const d = noiseBuf.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
  }
  const s = c.createBufferSource(), f = c.createBiquadFilter(), g = c.createGain();
  s.buffer = noiseBuf;
  f.type = filt; f.frequency.setValueAtTime(f0, t); f.frequency.exponentialRampToValueAtTime(f1, t + dur); f.Q.value = 1.2;
  g.gain.setValueAtTime(vol, t); g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
  s.connect(f); f.connect(g); g.connect(out);
  s.start(t); s.stop(t + dur);
}

const SOUNDS: Record<SfxId, () => void> = {
  schuss: () => { noise(0.05, 0.18, 'highpass', 3000); tone('square', 900, 420, 0.06, 0.05); },
  treffer: () => tone('triangle', 320, 150, 0.05, 0.14),
  platzt: () => { noise(0.12, 0.22, 'lowpass', 1800, 300); tone('sine', 220, 70, 0.12, 0.16); },
  kristall: () => { tone('sine', 1320, 1320, 0.08, 0.1); tone('sine', 1760, 1760, 0.12, 0.08, 0.06); },
  levelup: () => [523, 659, 784, 1047].forEach((f, i) => tone('square', f, f, 0.14, 0.08, i * 0.08)),
  dash: () => noise(0.22, 0.35, 'bandpass', 500, 2600),
  abbau: () => { tone('triangle', 200, 120, 0.07, 0.2); noise(0.04, 0.15, 'highpass', 2000); },
  erzFertig: () => { tone('triangle', 660, 660, 0.09, 0.14); tone('triangle', 990, 990, 0.16, 0.12, 0.08); },
  schaden: () => { tone('sawtooth', 180, 90, 0.16, 0.13); noise(0.1, 0.18, 'lowpass', 900, 200); },
  aufzug: () => { tone('sine', 220, 660, 0.9, 0.12); tone('triangle', 330, 990, 0.9, 0.05, 0.05); },
  bossWarnung: () => [0, 0.32, 0.64].forEach((a) => { tone('square', 440, 440, 0.15, 0.08, a); tone('square', 330, 330, 0.15, 0.08, a + 0.16); }),
  schwarm: () => tone('sawtooth', 300, 900, 0.5, 0.06),
  bauen: () => { tone('square', 600, 600, 0.03, 0.08); tone('square', 900, 900, 0.04, 0.07, 0.035); },
  abreissen: () => { tone('square', 500, 250, 0.08, 0.07); noise(0.06, 0.1, 'lowpass', 1200, 400); },
  kaufen: () => { tone('square', 988, 988, 0.08, 0.07); tone('square', 1319, 1319, 0.22, 0.07, 0.08); },
  flamme: () => noise(0.2, 0.09, 'bandpass', 700, 420),
  hitzestoss: () => { noise(0.4, 0.4, 'lowpass', 2600, 200); tone('sine', 160, 50, 0.35, 0.2); },
  blitz: () => { noise(0.14, 0.24, 'highpass', 3800, 900); tone('sawtooth', 1500, 180, 0.12, 0.06); },
  ruf: () => { tone('triangle', 520, 1040, 0.14, 0.13); tone('triangle', 700, 1400, 0.2, 0.12, 0.13); },
  schmiede: () => { noise(0.08, 0.25, 'bandpass', 2500); [392, 523, 659].forEach((f, i) => tone('triangle', f, f, 0.3, 0.1, 0.05 + i * 0.1)); },
};

/** Musik: einfache erzeugte Schleifen (Akkorde, Bass, Arpeggio, im Einsatz mit Schlagzeug). */
const TRACKS: Record<TrackId, { bpm: number; chords: number[][]; drums: boolean }> = {
  basis: { bpm: 76, chords: [[57, 60, 64], [53, 57, 60], [48, 52, 55], [55, 59, 62]], drums: false },
  einsatz: { bpm: 118, chords: [[45, 48, 52], [45, 48, 52], [41, 45, 48], [43, 47, 50]], drums: true },
  boss: { bpm: 140, chords: [[40, 43, 47], [41, 44, 48], [40, 43, 47], [38, 42, 45]], drums: true },
};
const hz = (m: number) => 440 * 2 ** ((m - 69) / 12);
let track: TrackId | null = null;
let timer: number | null = null;
let step = 0, nextT = 0;

function tick() {
  const c = ctx;
  if (!c || !track) return;
  const tr = TRACKS[track], spb = 60 / tr.bpm / 2;
  // nach langer Pause (Tab im Hintergrund) nicht alles nachholen
  if (nextT < c.currentTime - 0.5) nextT = c.currentTime + 0.05;
  while (nextT < c.currentTime + 0.2) {
    const at = Math.max(0, nextT - c.currentTime), ch = tr.chords[Math.floor(step / 8) % 4];
    if (step % 8 === 0) {
      ch.forEach((m) => tone('sine', hz(m), hz(m), spb * 8, 0.05, at, musBus));
      tone('triangle', hz(ch[0] - 12), hz(ch[0] - 12), spb * 3, 0.12, at, musBus);
    }
    if (tr.drums && step % 4 === 2) tone('triangle', hz(ch[0] - 12), hz(ch[0] - 12), spb * 1.5, 0.1, at, musBus);
    const m = ch[[0, 1, 2, 1][step % 4]] + 12;
    tone('triangle', hz(m), hz(m), spb * 0.9, tr.drums ? 0.05 : 0.035, at, musBus);
    if (tr.drums) {
      noise(0.03, step % 2 ? 0.05 : 0.08, 'highpass', 6000, 6000, at, musBus);
      if (step % 4 === 0) tone('sine', 120, 45, 0.18, 0.3, at, musBus);
    }
    nextT += spb;
    step++;
  }
}

/** Für den Rauchtest: was wurde gespielt? */
const played: Partial<Record<SfxId, number>> = {};

export const audio = {
  play(id: SfxId) {
    if (!gate.allow(id, performance.now())) return;
    played[id] = (played[id] ?? 0) + 1;
    if (settings.muted || settings.sfx <= 0 || !ac()) return;
    try { SOUNDS[id](); } catch { /* Ton ist nicht wichtig */ }
  },

  /** Musikstück wechseln (null: Stille). Dasselbe Stück läuft einfach weiter. */
  music(id: TrackId | null) {
    if (id === track) return;
    track = id;
    if (timer !== null) { clearInterval(timer); timer = null; }
    if (!id || !ac()) return;
    step = 0;
    nextT = ctx!.currentTime + 0.1;
    timer = window.setInterval(() => { try { tick(); } catch { /* Ton ist nicht wichtig */ } }, 50);
  },

  get settings(): Readonly<SoundSettings> { return settings; },
  setMusic(v: number) { settings.music = Math.min(1, Math.max(0, v)); save(); },
  setSfx(v: number) { settings.sfx = Math.min(1, Math.max(0, v)); save(); },
  toggleMute() { settings.muted = !settings.muted; save(); },
  onChange(f: () => void) { listeners.add(f); return () => listeners.delete(f); },

  debug() {
    return { played: { ...played }, track, muted: settings.muted, music: settings.music, sfx: settings.sfx, running: ctx?.state ?? 'none' };
  },

  /** Einmal beim Start: Taste M schaltet den Ton, die erste Eingabe weckt den Ton im Browser. */
  install() {
    const wake = () => { if (ctx && ctx.state === 'suspended') ctx.resume().catch(() => {}); else ac(); };
    window.addEventListener('pointerdown', wake);
    // am Handy erlaubt der Browser Töne erst beim Loslassen
    window.addEventListener('pointerup', wake);
    window.addEventListener('keydown', (e) => {
      wake();
      if ((e.key === 'm' || e.key === 'M') && !e.repeat && !e.ctrlKey && !e.metaKey && !e.altKey) audio.toggleMute();
    });
  },
};
