import type { DiveEvent } from './logic/dive';
import type { VoyageEvent } from './logic/voyage';
import type { GameEvent } from './logic/state';
import { Music, type Mood } from './music';

/** Alle Töne werden im Browser erzeugt, es gibt keine Klangdateien. */
export class Sound {
  private ctx: AudioContext | null = null;
  private out!: GainNode;
  private sea!: GainNode;
  private rain!: GainNode;
  private noise!: AudioBuffer;
  private last = new Map<string, number>();
  private music: Music | null = null;
  constructor(public muted: boolean, public musicOn = true) {}

  /** Erst nach einem Klick erlaubt. */
  start() {
    if (this.ctx) { void this.ctx.resume(); return; }
    try {
      const a = (this.ctx = new AudioContext());
      this.out = a.createGain();
      this.out.gain.value = this.muted ? 0 : 0.5;
      this.out.connect(a.destination);
      this.noise = a.createBuffer(1, a.sampleRate * 4, a.sampleRate);
      const d = this.noise.getChannelData(0);
      for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
      const src = a.createBufferSource(), low = a.createBiquadFilter(), swell = a.createOscillator(), depth = a.createGain();
      src.buffer = this.noise; src.loop = true;
      low.type = 'lowpass'; low.frequency.value = 520;
      this.sea = a.createGain(); this.sea.gain.value = 0.07;
      swell.frequency.value = 0.13; depth.gain.value = 0.035;
      swell.connect(depth).connect(this.sea.gain);
      src.connect(low).connect(this.sea).connect(this.out);
      const drops = a.createBufferSource(), high = a.createBiquadFilter();
      drops.buffer = this.noise; drops.loop = true;
      high.type = 'highpass'; high.frequency.value = 1400;
      this.rain = a.createGain(); this.rain.gain.value = 0;
      drops.connect(high).connect(this.rain).connect(this.out);
      drops.start(0, 1.3);
      src.start(); swell.start();
      this.music = new Music(a, this.noise, this.out);
    } catch { this.ctx = null; }
  }

  /** In jedem Bild aufrufen: welche Musik gerade passt, null für Stille. */
  setMood(mood: Mood | null) {
    if (!this.music || this.ctx!.state !== 'running') return;
    this.music.play(this.musicOn && !this.muted ? mood : null);
    this.music.tick();
  }
  setMuted(m: boolean) { this.muted = m; if (this.ctx) this.out.gain.setTargetAtTime(m ? 0 : 0.5, this.ctx.currentTime, 0.03); }
  setQuiet(q: boolean) { if (this.ctx) void (q ? this.ctx.suspend() : this.ctx.resume()); }
  setSea(strength: number) { if (this.ctx) this.sea.gain.setTargetAtTime(0.06 + strength * 0.12, this.ctx.currentTime, 1.5); }

  /** Regen von 0 bis 1. */
  setRain(strength: number) { if (this.ctx) this.rain.gain.setTargetAtTime(strength * 0.075, this.ctx.currentTime, 0.8); }

  private tone(freq: number, to: number, len: number, type: OscillatorType, vol: number, delay = 0) {
    const a = this.ctx!, t = a.currentTime + delay, o = a.createOscillator(), g = a.createGain();
    o.type = type;
    o.frequency.setValueAtTime(freq, t);
    o.frequency.exponentialRampToValueAtTime(to, t + len);
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(vol, t + 0.008);
    g.gain.exponentialRampToValueAtTime(0.0001, t + len);
    o.connect(g).connect(this.out);
    o.start(t);
    o.stop(t + len + 0.02);
  }
  private puff(freq: number, len: number, vol: number, q = 1) {
    const a = this.ctx!, t = a.currentTime, s = a.createBufferSource(), f = a.createBiquadFilter(), g = a.createGain();
    s.buffer = this.noise;
    f.type = 'bandpass'; f.frequency.value = freq * (0.9 + Math.random() * 0.2); f.Q.value = q;
    g.gain.setValueAtTime(vol, t);
    g.gain.exponentialRampToValueAtTime(0.0001, t + len);
    s.connect(f).connect(g).connect(this.out);
    s.start(t, Math.random() * 3, len + 0.02);
  }

  award() { if (this.ctx && !this.muted) [523, 659, 784, 1047].forEach((f, i) => this.tone(f, f, 0.3, 'triangle', 0.24, 0.1 + i * 0.11)); }
  /** Papier raschelt. */
  letter() { if (this.ctx && !this.muted) { this.puff(3800, 0.12, 0.2); this.puff(2600, 0.3, 0.12); } }
  /** Der Stöpsel sitzt, das Meer gluckert ab. */
  plop() {
    if (!this.ctx || this.muted) return;
    this.tone(130, 620, 0.12, 'sine', 0.6);
    for (let i = 0; i < 9; i++) this.tone(190 - i * 9, 300 - i * 14, 0.13, 'sine', 0.25, 0.7 + i * 0.32);
  }

  /** Geräusche der Überfahrt. */
  sail(events: VoyageEvent[]) {
    if (!this.ctx || this.muted) return;
    for (const e of events) {
      if (e.type === 'loot') (e.big ? [523, 659, 784, 1047] : [587, 880]).forEach((f, i) => this.tone(f, f, 0.14, 'triangle', 0.2, i * 0.07));
      else if (e.type === 'bump') { this.tone(140, 50, 0.4, 'sawtooth', 0.3); this.puff(420, 0.35, 0.8); }
      else if (e.type === 'jump') { this.tone(220, 520, 0.25, 'sine', 0.3); this.puff(1600, 0.2, 0.3); }
      else if (e.type === 'land' || e.type === 'splash') { this.puff(900, 0.35, 0.7); this.puff(2600, 0.2, 0.25); }
      else if (e.type === 'mend') { [330, 330, 495].forEach((f, i) => this.tone(f, f * 0.8, 0.07, 'square', 0.12, i * 0.13)); }
      else if (e.type === 'slam') { this.tone(110, 40, 0.35, 'sine', 0.5); this.puff(700, 0.45, 0.9); this.puff(2400, 0.25, 0.3); }
      else if (e.type === 'kraken') { if (e.what === 'rise') { this.tone(70, 130, 0.9, 'sawtooth', 0.22); this.tone(98, 65, 1.1, 'triangle', 0.35, 0.25); this.puff(300, 1, 0.7); } else [392, 494, 587, 784].forEach((f, i) => this.tone(f, f, 0.18, 'triangle', 0.18, i * 0.09)); }
      else if (e.ok) [392, 523, 659, 784].forEach((f, i) => this.tone(f, f, 0.3, 'triangle', 0.2, i * 0.12));
      else [330, 262, 196].forEach((f, i) => this.tone(f, f * 0.97, 0.4, 'triangle', 0.24, i * 0.18));
    }
  }

  dive(events: DiveEvent[]) {
    if (!this.ctx || this.muted) return;
    for (const e of events) {
      if (e.type === 'loot') (e.big ? [523, 659, 784, 1047, 1319] : [587, 880]).forEach((f, i) => this.tone(f, f, 0.16, 'triangle', 0.2, i * 0.07));
      else if (e.type === 'air') [300, 420, 560, 720].forEach((f, i) => this.tone(f, f * 1.5, 0.1, 'sine', 0.24, i * 0.06));
      else if (e.type === 'warn') { this.tone(660, 640, 0.09, 'square', 0.12); this.tone(660, 640, 0.09, 'square', 0.12, 0.14); }
      else if (e.type === 'bump') { this.tone(200, 60, 0.35, 'sine', 0.4); this.puff(320, 0.3, 0.7); }
      else if (e.type === 'burst') this.puff(520, 0.25, 0.4);
      else if (e.type === 'crack') this.tone(1200, 900, 0.04, 'square', 0.12);
      else if (e.ok) { this.puff(1500, 0.4, 0.5); [392, 523, 659].forEach((f, i) => this.tone(f, f, 0.26, 'triangle', 0.2, i * 0.1)); }
      else [330, 262, 196].forEach((f, i) => this.tone(f, f * 0.95, 0.4, 'sine', 0.26, i * 0.18));
    }
  }

  play(events: GameEvent[]) {
    if (!this.ctx || this.muted) return;
    for (const e of events) {
      const key = e.type === 'hit' ? e.what : e.type, now = this.ctx.currentTime;
      if (now - (this.last.get(key) ?? -1) < 0.06) continue;
      this.last.set(key, now);
      switch (e.type) {
        case 'swing': if (e.finisher) { this.puff(900, 0.18, 0.4); this.tone(180, 520, 0.14, 'triangle', 0.25); } else this.puff(1500, 0.08, 0.07); break;
        case 'dash': this.puff(1900, 0.2, 0.28); break;
        case 'shoot': this.tone(260, 90, 0.12, 'triangle', 0.35); this.puff(700, 0.09, 0.3); break;
        case 'ball': if (e.what !== 'near') { const f = e.what === 'wall' ? 210 : 300 + Math.min(8, e.hits) * 45; this.tone(f, f * 1.7, 0.1, 'sine', 0.38); this.puff(520, 0.05, 0.3); } break;
        case 'taxi': if (e.what === 'ram') { this.tone(392, 392, 0.09, 'square', 0.12); this.tone(311, 311, 0.14, 'square', 0.12, 0.1); this.tone(130, 60, 0.18, 'sine', 0.4); } else if (e.what !== 'here') (e.what === 'board' ? [392, 494, 392, 494] : [494, 392]).forEach((f, i) => this.tone(f, f, 0.12, 'square', 0.12, i * 0.13)); break;
        case 'boss': [98, 93, 87, 65].forEach((f, i) => this.tone(f, f * 0.96, 0.9, 'sawtooth', 0.2, i * 0.34)); break;
        case 'dodge': this.tone(660, 1320, 0.22, 'sine', 0.3); this.tone(990, 1980, 0.3, 'sine', 0.14, 0.05); break;
        case 'riposte': this.tone(880, 220, 0.18, 'square', 0.16); this.puff(1500, 0.14, 0.6, 2); break;
        case 'cast': this.tone(120, 420, 0.95, 'sawtooth', 0.12); break;
        case 'task': if (e.what === 'step') this.tone(880, 1180, 0.1, 'triangle', 0.25); else if (e.what === 'late') this.tone(300, 180, 0.3, 'triangle', 0.25); else if (e.what !== 'over') (e.what === 'done' ? [659, 784, 988, 1319] : [587, 784]).forEach((f, i) => this.tone(f, f, 0.18, 'triangle', 0.22, i * 0.1)); break;
        case 'toss': this.puff(1200, 0.12, 0.25); this.tone(300, 520, 0.12, 'sine', 0.2); break;
        case 'bang': this.tone(190, 38, 0.42, 'triangle', 0.9); this.puff(380, 0.4, 0.9); this.puff(2600, 0.14, 0.4); break;
        case 'treasure':
          if (e.what === 'dig') { this.puff(480, 0.16, 0.6, 1.5); this.tone(120, 70, 0.1, 'triangle', 0.3); }
          else (e.what === 'map' ? [587, 698, 880] : e.what === 'found' ? [196, 233, 277, 392] : [523, 659, 784, 1047, 1319]).forEach((f, i) => this.tone(f, f, 0.22, 'triangle', 0.22, i * 0.1));
          break;
        case 'puff':
          if (e.what === 'swell') this.tone(140, 520, 1.1, 'sawtooth', 0.09);
          else if (e.what === 'back') { this.tone(520, 180, 0.16, 'sine', 0.4); this.puff(900, 0.08, 0.5); }
          else { this.puff(700, 0.3, 1); this.tone(300, 50, 0.3, 'square', 0.22); }
          break;
        case 'flotsam': this.puff(1200, 0.2, 0.5); [440, 660].forEach((f, i) => this.tone(f, f, 0.12, 'triangle', 0.2, i * 0.07)); break;
        case 'shark': if (e.what === 'comes') [82, 87, 82, 87].forEach((f, i) => this.tone(f, f, 0.22, 'sawtooth', 0.24, i * 0.26)); else this.puff(500, 0.25, 0.8); break;
        case 'pest': if (e.what === 'comes') [440, 554, 440].forEach((f, i) => this.tone(f, f * 0.97, 0.16, 'square', 0.13, i * 0.13)); else [523, 784].forEach((f, i) => this.tone(f, f, 0.22, 'triangle', 0.22, i * 0.1)); break;
        case 'streak': [0, 1, 2].forEach((i) => this.tone(392 * 2 ** ((e.step * 2 + i * 4) / 12), 392 * 2 ** ((e.step * 2 + i * 4) / 12), 0.16, 'triangle', 0.24, i * 0.06)); break;
        case 'dazzle': this.puff(6000, 0.18, 0.6); this.tone(2400, 900, 0.2, 'sine', 0.16); break;
        case 'insured': [262, 392, 523, 784].forEach((f, i) => this.tone(f, f, 0.35, 'triangle', 0.24, i * 0.08)); break;
        case 'service': [1047, 1047].forEach((f, i) => this.tone(f, f, 0.5, 'sine', 0.22, i * 0.25)); break;
        case 'leap': this.tone(220, 900, 0.5, 'sine', 0.3); break;
        case 'splash': this.tone(110, 28, 0.6, 'triangle', 1); this.puff(260, 0.5, 1); this.puff(e.wet ? 1600 : 800, 0.5, 0.7); break;
        case 'photo': this.puff(4200, 0.05, 0.5); this.tone(1900, 900, 0.05, 'square', 0.12, 0.04); this.puff(2600, 0.07, 0.4); break;
        case 'honed': [392, 523, 659, 784].forEach((f, i) => this.tone(f, f * 1.01, 0.2, 'triangle', 0.22, i * 0.09)); this.puff(3200, 0.25, 0.25); break;
        case 'burn': this.puff(1400, 0.35, 0.4); break;
        case 'rage': this.tone(90, 260, 0.5, 'sawtooth', 0.28); this.tone(135, 320, 0.6, 'square', 0.1, 0.1); this.puff(500, 0.6, 0.6); break;
        case 'pop': this.puff(3000, 0.12, 0.9); this.tone(900, 90, 0.3, 'square', 0.16); this.puff(700, 0.5, 0.5); break;
        case 'bounce': this.tone(170, 620, 0.22, 'sine', e.who === 'player' ? 0.5 : 0.25); break;
        case 'zap': this.tone(1400, 180, 0.16, 'sawtooth', 0.14); this.puff(5200, 0.16, 0.3); break;
        case 'slam': this.tone(80, 30, 0.6, 'triangle', 0.9); this.puff(200, 0.5, 0.9); break;
        case 'bossDead': [392, 523, 659, 784, 1047].forEach((f, i) => this.tone(f, f, 0.45, 'triangle', 0.24, 0.15 + i * 0.12)); break;
        case 'hit':
          if (e.what === 'wood') { this.puff(700, 0.09, 0.5, 2); this.tone(170, 90, 0.1, 'triangle', 0.35); }
          else if (e.what === 'stone') { this.puff(2600, 0.07, 0.35, 4); this.tone(520, 310, 0.06, 'square', 0.07); }
          else if (e.what === 'plant') this.puff(3200, 0.12, 0.22);
          else { this.puff(1100, 0.1, 0.45, 3); this.tone(260, 120, 0.12, 'sawtooth', 0.1); }
          break;
        case 'gain': this.tone(520, 780, 0.09, 'triangle', 0.13); break;
        case 'felled': this.puff(300, 0.5, 0.6); this.tone(110, 45, 0.4, 'triangle', 0.4); break;
        case 'visit': (e.kind === 'gold' ? [784, 988, 1175, 1568] : e.kind === 'parcel' ? [523, 392, 523, 659] : [440, 554, 659, 554]).forEach((f, i) => this.tone(f, f, 0.2, 'triangle', 0.18, i * 0.1)); break;
        case 'goldCaught': for (let i = 0; i < 8; i++) this.tone(1180 + (i % 3) * 260, 1700 + (i % 3) * 260, 0.08, 'triangle', 0.17, i * 0.055); break;
        case 'parcelDown': this.tone(110, 50, 0.3, 'triangle', 0.6); this.puff(380, 0.3, 0.6); break;
        case 'parcel': case 'traded': [392, 523, 659].forEach((f, i) => this.tone(f, f, 0.16, 'triangle', 0.2, i * 0.08)); break;
        case 'crack': this.puff(2400, 0.16, 0.7, 3); this.tone(700, 180, 0.14, 'square', 0.12); break;
        case 'broken': this.puff(420, 0.35, 0.7); break;
        case 'gull': for (const [i, f] of (e.what === 'tame' ? [1150, 1300, 1450] : [1250, 1100]).entries()) this.tone(f, f * 0.68, 0.16, 'sawtooth', e.what === 'peck' ? 0.05 : 0.09, i * 0.17); break;
        case 'fish':
          if (e.what === 'cast') { this.puff(2600, 0.16, 0.18); this.puff(1100, 0.14, 0.4, 2); }
          else if (e.what === 'bite') { this.tone(880, 1320, 0.09, 'square', 0.12); this.tone(880, 1320, 0.09, 'square', 0.12, 0.12); this.puff(1300, 0.2, 0.5); }
          else if (e.what === 'gone' || e.what === 'early') this.tone(320, 190, 0.22, 'triangle', 0.22);
          else { this.puff(1000, 0.3, 0.6); (e.what === 'big' ? [523, 659, 784, 1047] : e.what === 'junk' ? [392, 440] : [523, 784]).forEach((f, i) => this.tone(f, f, 0.16, 'triangle', 0.2, i * 0.08)); }
          break;
        case 'stronger': this.tone(520, 500, 0.07, 'square', 0.12); this.tone(780, 760, 0.16, 'triangle', 0.35, 0.09); this.puff(3200, 0.08, 0.25); break;
        case 'built': this.tone(210, 140, 0.09, 'triangle', 0.4); this.tone(240, 150, 0.09, 'triangle', 0.35, 0.11); break;
        case 'crafted': case 'supplies': case 'luggage': [392, 523, 659].forEach((f, i) => this.tone(f, f, 0.16, 'triangle', 0.2, i * 0.08)); break;
        case 'plan': case 'boatStage': [392, 494, 587, 784].forEach((f, i) => this.tone(f, f, 0.24, 'triangle', 0.22, i * 0.1)); break;
        case 'hurt': this.tone(190, 80, 0.2, 'sawtooth', 0.22); break;
        case 'eat': this.puff(1800, 0.06, 0.2); this.tone(330, 440, 0.12, 'sine', 0.2, 0.06); break;
        case 'crabDead': this.puff(900, 0.16, 0.5, 2); this.tone(420, 110, 0.22, 'square', 0.08); break;
        case 'boatDamaged': this.tone(140, 50, 0.6, 'sawtooth', 0.35); this.puff(300, 0.5, 0.6); break;
        case 'night': [220, 208, 165].forEach((f, i) => this.tone(f, f * 0.98, 0.7, 'triangle', 0.24, i * 0.3)); break;
        case 'day': [330, 415, 494, 659].forEach((f, i) => this.tone(f, f, 0.4, 'sine', 0.2, i * 0.14)); break;
        case 'sling': this.puff(2200, 0.1, 0.25); this.tone(300, 620, 0.08, 'triangle', 0.18); break;
        case 'spit': this.tone(150, 330, 0.16, 'sine', 0.35); this.puff(800, 0.1, 0.2); break;
        case 'rumble': this.tone(62, 38, 1.4, 'triangle', 0.5); this.puff(90, 1.3, 0.9); break;
        case 'impact': if (e.bolt) { this.puff(3000, 0.14, 0.9); this.puff(260, 1.5, 1); this.tone(70, 28, 1.3, 'triangle', 0.7); break; }
          this.puff(e.wet ? 1600 : 240, 0.45, 0.8); this.tone(95, 35, 0.4, 'triangle', 0.5); break;
        case 'splat': this.puff(600, 0.14, 0.35, 2); break;
        case 'needTool': this.tone(150, 130, 0.12, 'square', 0.08); break;
        case 'fireOut': this.puff(4200, 0.7, 0.35); break;
      }
    }
  }
}
