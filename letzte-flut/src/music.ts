/** Begleitmusik, im Browser erzeugt: Steeldrum am Tag, Marimba in der Nacht, Bassdrum in der Krabben-Disco, Trommeln beim Boss. */
export type Mood = 'day' | 'night' | 'disco' | 'boss';

/** Ein Takt hat acht Schritte. Zahlen sind MIDI-Töne, 0 ist eine Pause. */
interface Bar { chord: number[]; bass: number; tune: number[] }
interface Song { bpm: number; bars: Bar[] }
const C = [60, 64, 67], F = [60, 65, 69], G = [59, 62, 67], Am = [57, 60, 64], Dm = [57, 62, 65], E = [56, 59, 64], Fl = [57, 60, 65];

export const SONGS: Record<Mood, Song> = {
  day: { bpm: 104, bars: [
    { chord: C, bass: 36, tune: [76, 0, 79, 0, 84, 0, 79, 76] }, { chord: F, bass: 41, tune: [77, 0, 81, 0, 84, 0, 81, 0] },
    { chord: G, bass: 43, tune: [74, 0, 79, 0, 83, 0, 81, 79] }, { chord: C, bass: 36, tune: [76, 0, 0, 72, 76, 0, 0, 0] },
    { chord: C, bass: 36, tune: [76, 0, 79, 0, 84, 0, 86, 84] }, { chord: F, bass: 41, tune: [81, 0, 84, 0, 81, 77, 0, 0] },
    { chord: G, bass: 43, tune: [79, 0, 77, 76, 0, 74, 0, 71] }, { chord: C, bass: 36, tune: [72, 0, 0, 0, 0, 0, 0, 0] },
    { chord: Am, bass: 45, tune: [84, 0, 83, 81, 0, 76, 0, 0] }, { chord: F, bass: 41, tune: [81, 0, 79, 77, 0, 72, 0, 0] },
    { chord: Dm, bass: 38, tune: [74, 77, 81, 0, 77, 0, 74, 0] }, { chord: G, bass: 43, tune: [79, 0, 0, 74, 79, 0, 83, 0] },
    { chord: C, bass: 36, tune: [0, 0, 0, 0, 0, 0, 67, 72] }, { chord: F, bass: 41, tune: [0, 0, 0, 0, 0, 0, 0, 0] },
    { chord: G, bass: 43, tune: [0, 0, 0, 0, 0, 0, 74, 71] }, { chord: C, bass: 36, tune: [72, 0, 0, 0, 0, 0, 0, 0] },
  ] },
  night: { bpm: 84, bars: [
    { chord: Am, bass: 33, tune: [0, 0, 0, 0, 0, 0, 0, 0] }, { chord: Fl, bass: 29, tune: [0, 0, 0, 0, 72, 0, 0, 69] },
    { chord: Dm, bass: 38, tune: [74, 0, 0, 0, 0, 0, 0, 0] }, { chord: E, bass: 28, tune: [0, 0, 71, 0, 0, 0, 68, 0] },
    { chord: Am, bass: 33, tune: [69, 0, 0, 0, 0, 0, 0, 0] }, { chord: Fl, bass: 29, tune: [0, 0, 0, 0, 77, 0, 76, 0] },
    { chord: Dm, bass: 38, tune: [74, 0, 0, 72, 0, 0, 0, 0] }, { chord: E, bass: 28, tune: [71, 0, 0, 0, 0, 0, 0, 0] },
  ] },
  disco: { bpm: 118, bars: [
    { chord: Am, bass: 33, tune: [81, 0, 0, 81, 0, 79, 0, 76] }, { chord: Fl, bass: 29, tune: [77, 0, 0, 77, 0, 76, 0, 72] },
    { chord: C, bass: 36, tune: [79, 0, 0, 79, 0, 76, 0, 72] }, { chord: G, bass: 31, tune: [74, 0, 76, 0, 79, 0, 0, 0] },
    { chord: Am, bass: 33, tune: [81, 0, 84, 0, 81, 0, 79, 76] }, { chord: Fl, bass: 29, tune: [77, 0, 81, 0, 77, 0, 76, 72] },
    { chord: C, bass: 36, tune: [76, 0, 79, 0, 84, 0, 83, 79] }, { chord: G, bass: 31, tune: [86, 0, 83, 0, 79, 0, 0, 0] },
  ] },
  boss: { bpm: 138, bars: [
    { chord: Am, bass: 33, tune: [69, 0, 69, 72, 0, 69, 0, 0] }, { chord: Am, bass: 33, tune: [69, 0, 69, 74, 0, 72, 0, 0] },
    { chord: Fl, bass: 29, tune: [69, 0, 69, 72, 0, 77, 0, 76] }, { chord: E, bass: 28, tune: [71, 0, 68, 0, 71, 0, 76, 0] },
    { chord: Am, bass: 33, tune: [81, 0, 0, 80, 0, 0, 76, 0] }, { chord: Dm, bass: 38, tune: [77, 0, 0, 76, 0, 0, 74, 0] },
    { chord: Fl, bass: 29, tune: [72, 0, 74, 0, 77, 0, 74, 0] }, { chord: E, bass: 28, tune: [76, 0, 74, 0, 71, 0, 68, 0] },
  ] },
};
const hz = (midi: number) => 440 * 2 ** ((midi - 69) / 12);

export class Music {
  readonly out: GainNode;
  private mood: Mood | null = null;
  private next: Mood | null = null;
  private step = 0;
  private at = 0;
  constructor(private a: BaseAudioContext, private noise: AudioBuffer, to: AudioNode, readonly volume = 0.34) {
    this.out = a.createGain();
    this.out.gain.value = 0;
    this.out.connect(to);
  }

  /** Wechselt zum nächsten Taktanfang. null blendet aus. */
  play(mood: Mood | null) {
    if (mood === this.next) return;
    this.next = mood;
    const t = this.a.currentTime;
    this.out.gain.cancelScheduledValues(t);
    this.out.gain.setTargetAtTime(mood ? this.volume : 0, t, mood ? 0.6 : 0.5);
    if (!this.mood && mood) { this.mood = mood; this.step = 0; this.at = t + 0.12; }
  }

  /** Regelmäßig aufrufen: legt die Töne der nächsten Augenblicke an. */
  tick(ahead = 0.35) {
    const now = this.a.currentTime;
    if (!this.mood) return;
    // Nach einer Pause nicht alles nachholen.
    if (this.at < now - 0.2) this.at = now + 0.05;
    while (this.at < now + ahead) {
      if (this.step % 8 === 0 && this.next !== this.mood) {
        this.mood = this.next;
        this.step = 0;
        if (!this.mood) return;
      }
      const song = SONGS[this.mood], bar = song.bars[Math.floor(this.step / 8) % song.bars.length], i = this.step % 8, len = 30 / song.bpm;
      // Leichter Swing am Tag.
      this.notes(this.mood, bar, i, this.at + (this.mood === 'day' && i % 2 ? len * 0.12 : 0), len);
      this.at += len;
      this.step++;
    }
  }

  private notes(mood: Mood, bar: Bar, i: number, t: number, len: number) {
    const n = bar.tune[i];
    if (mood === 'day') {
      if (n) this.pan(n, t, 0.34);
      if (i === 0 || i === 3 || i === 6) this.tone(hz(bar.bass + (i === 6 ? 7 : 0)), t, len * 2.2, 0.42, 'triangle');
      if (i === 2 || i === 5 || i === 7) bar.chord.forEach((q, k) => this.tone(hz(q), t + k * 0.012, 0.16, 0.085, 'triangle'));
      this.brush(t, i % 2 ? 0.05 : 0.025, 7000, 0.05);
    } else if (mood === 'night') {
      const arp = [0, 1, 2, 1, 0, 2, 1, 2][i];
      this.tone(hz(bar.chord[arp] + (i === 4 ? 12 : 0)), t, 0.42, i % 4 ? 0.1 : 0.16, 'sine');
      if (n) this.pan(n, t, 0.2, 1.4);
      if (i === 0) this.tone(hz(bar.bass + 12), t, len * 7, 0.3, 'triangle');
      if (i === 0 || i === 1) this.thump(t, i ? 0.2 : 0.3);
    } else if (mood === 'disco') {
      // Bassdrum auf jedem Schlag, der Bass springt in Oktaven dazwischen.
      if (i % 2 === 0) this.thump(t, 0.55);
      this.tone(hz(bar.bass + (i % 2 ? 24 : 12)), t, len * 0.75, 0.3, 'triangle');
      if (i % 2) { this.brush(t, 0.09, 8000, 0.07); bar.chord.forEach((q) => this.tone(hz(q + 12), t, 0.13, 0.045, 'sawtooth')); }
      if (i % 4 === 2) this.brush(t, 0.2, 1900, 0.12);
      if (n) this.pan(n, t, 0.24, 0.45);
    } else {
      this.tone(hz(bar.bass + 12 + (i % 4 === 3 ? 12 : 0)), t, len * 0.8, 0.36, 'triangle');
      if (n) { this.pan(n, t, 0.3, 0.5); this.tone(hz(n - 12), t, len * 1.2, 0.07, 'sawtooth'); }
      if (i % 4 === 0 || i === 3) this.thump(t, 0.6);
      if (i % 4 === 2) this.brush(t, 0.26, 1700, 0.13);
      this.brush(t, 0.05, 7500, 0.04);
      if (i === 0) bar.chord.forEach((q) => this.tone(hz(q), t, len * 3, 0.05, 'sawtooth'));
    }
  }

  private tone(freq: number, t: number, len: number, vol: number, type: OscillatorType) {
    const o = this.a.createOscillator(), g = this.a.createGain();
    o.type = type;
    o.frequency.value = freq;
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(vol, t + 0.012);
    g.gain.exponentialRampToValueAtTime(0.0001, t + len);
    o.connect(g).connect(this.out);
    o.start(t);
    o.stop(t + len + 0.03);
  }
  /** Steeldrum: Grundton mit Oktave und einem kurzen, leicht verstimmten Oberton. */
  private pan(midi: number, t: number, vol: number, len = 0.75) {
    const f = hz(midi);
    this.tone(f, t, len, vol, 'sine');
    this.tone(f * 2.003, t, len * 0.6, vol * 0.42, 'sine');
    this.tone(f * 3.01, t, len * 0.22, vol * 0.2, 'sine');
  }
  private thump(t: number, vol: number) {
    const o = this.a.createOscillator(), g = this.a.createGain();
    o.frequency.setValueAtTime(120, t);
    o.frequency.exponentialRampToValueAtTime(42, t + 0.14);
    g.gain.setValueAtTime(vol, t);
    g.gain.exponentialRampToValueAtTime(0.0001, t + 0.2);
    o.connect(g).connect(this.out);
    o.start(t);
    o.stop(t + 0.22);
  }
  private brush(t: number, vol: number, freq: number, len: number) {
    const s = this.a.createBufferSource(), f = this.a.createBiquadFilter(), g = this.a.createGain();
    s.buffer = this.noise;
    f.type = 'bandpass'; f.frequency.value = freq; f.Q.value = 0.8;
    g.gain.setValueAtTime(vol, t);
    g.gain.exponentialRampToValueAtTime(0.0001, t + len);
    s.connect(f).connect(g).connect(this.out);
    s.start(t, (t * 7.3) % 3, len + 0.02);
  }
}
