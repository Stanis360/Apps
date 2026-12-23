import type { PlanetId } from './daten';

/** Tonleiter und Grundton der Musik je Planet, Farbe des Winds. */
const KLANG: Record<PlanetId, { grund: number; leiter: number[]; wind: number; laut: number }> = {
  eis: { grund: 146.8, leiter: [0, 2, 4, 7, 9, 12, 14], wind: 520, laut: 0.05 },
  lava: { grund: 110, leiter: [0, 3, 5, 7, 10, 12, 15], wind: 150, laut: 0.09 },
  wueste: { grund: 130.8, leiter: [0, 1, 5, 7, 8, 12, 13], wind: 380, laut: 0.06 },
  salz: { grund: 164.8, leiter: [0, 2, 6, 7, 11, 12, 14], wind: 640, laut: 0.04 },
  pilz: { grund: 138.6, leiter: [0, 2, 3, 7, 9, 12, 14], wind: 300, laut: 0.04 },
  kristall: { grund: 185, leiter: [0, 4, 6, 7, 11, 12, 16], wind: 900, laut: 0.03 },
  sturm: { grund: 98, leiter: [0, 2, 3, 7, 8, 12, 14], wind: 240, laut: 0.12 },
  ruinen: { grund: 123.5, leiter: [0, 3, 5, 6, 10, 12, 15], wind: 340, laut: 0.06 },
};
export type Geraeusch = 'bau' | 'gross' | 'band' | 'abriss' | 'fehler' | 'klick' | 'forschung' | 'meilenstein' | 'graben' | 'beton' | 'fund' | 'meteor' | 'einschlag' | 'landung' | 'kern' | 'start' | 'donner' | 'schuss' | 'welle';

/** Alle Töne entstehen im Browser, es gibt keine Klangdateien. */
export class Ton {
  private ctx: AudioContext | null = null;
  private haupt!: GainNode;
  private weite!: GainNode;
  private musikweg!: GainNode;
  private rausch!: AudioBuffer;
  private wind: { f: BiquadFilterNode; g: GainNode } | null = null;
  private bett: { o: OscillatorNode[]; g: GainNode } | null = null;
  private planet: PlanetId | null = null;
  private naechste = 0;
  private schlag = 0;
  private zuletzt: Partial<Record<Geraeusch, number>> = {};
  private an = true;
  private musik = true;

  stelle(an: boolean, musik: boolean): void {
    this.an = an; this.musik = musik;
    if (!this.ctx) return;
    this.haupt.gain.setTargetAtTime(an ? 0.8 : 0, this.ctx.currentTime, 0.05);
    this.musikweg.gain.setTargetAtTime(musik ? 1 : 0, this.ctx.currentTime, 0.4);
  }
  /** Browser erlauben Ton erst nach einem Klick. */
  wecke(): void {
    if (this.ctx) { if (this.ctx.state === 'suspended' && !document.hidden) void this.ctx.resume(); return; }
    let c: AudioContext;
    try { c = this.ctx = new AudioContext(); } catch { return; }
    const presse = c.createDynamicsCompressor(), hall = c.createConvolver(), n = c.sampleRate;
    this.haupt = c.createGain(); this.weite = c.createGain(); this.musikweg = c.createGain();
    this.haupt.gain.value = 0; this.weite.gain.value = 0.5; this.musikweg.gain.value = 0;
    this.rausch = c.createBuffer(1, n * 2, n);
    const r = this.rausch.getChannelData(0);
    for (let i = 0; i < r.length; i++) r[i] = Math.random() * 2 - 1;
    const h = c.createBuffer(2, n * 2.4, n);
    for (let k = 0; k < 2; k++) { const d = h.getChannelData(k); for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / d.length) ** 3; }
    hall.buffer = h;
    this.weite.connect(hall).connect(this.haupt);
    this.musikweg.connect(this.haupt); this.musikweg.connect(this.weite);
    this.haupt.connect(presse).connect(c.destination);
    this.stelle(this.an, this.musik);
    if (this.planet) { const p = this.planet; this.planet = null; this.betrete(p); }
  }
  ruhe(still: boolean): void { if (this.ctx) void (still ? this.ctx.suspend() : this.ctx.resume()); }

  /** Wind und Klangbett des Planeten. */
  betrete(p: PlanetId): void {
    if (this.planet === p) return;
    this.planet = p;
    const c = this.ctx, k = KLANG[p];
    if (!c) return;
    const t = c.currentTime;
    if (!this.wind) {
      const q = c.createBufferSource(), f = c.createBiquadFilter(), g = c.createGain();
      q.buffer = this.rausch; q.loop = true; f.type = 'bandpass'; f.Q.value = 0.7; g.gain.value = 0;
      q.connect(f).connect(g).connect(this.haupt); q.start();
      this.wind = { f, g };
    }
    this.wind.f.frequency.setTargetAtTime(k.wind, t, 1); this.wind.g.gain.setTargetAtTime(k.laut, t, 2);
    if (this.bett) { const { o, g } = this.bett; g.gain.setTargetAtTime(0, t, 0.8); for (const x of o) x.stop(t + 5); }
    const g = c.createGain(), f = c.createBiquadFilter();
    f.type = 'lowpass'; f.frequency.value = 420; g.gain.value = 0;
    f.connect(g).connect(this.musikweg);
    const o = [[0.5, -5], [0.5, 6], [0.75, 0], [1, 4]].map(([m, d], i) => { const x = c.createOscillator(); x.type = i === 3 ? 'triangle' : 'sawtooth'; x.frequency.value = k.grund * m; x.detune.value = d; x.connect(f); x.start(); return x; });
    g.gain.setTargetAtTime(0.028, t + 1, 3);
    this.bett = { o, g };
    this.naechste = t + 3;
  }
  /** Spielt ab und zu ein paar Töne aus der Leiter des Planeten. anteil: wie viel in der Fabrik läuft. */
  takt(anteil: number, sturm: number): void {
    const c = this.ctx;
    if (!c || !this.planet || !this.an || c.state !== 'running') return;
    const k = KLANG[this.planet], t = c.currentTime;
    this.wind?.g.gain.setTargetAtTime(k.laut * (1 + 0.35 * Math.sin(t * 0.21)) + sturm * 0.22, t, 0.6);
    if (!this.musik || t < this.naechste) return;
    const m = [0, 2, 1, 3, 4, 2, 5, 3][this.schlag++ % 8], stufe = k.leiter[(m + Math.floor(Math.random() * 3)) % k.leiter.length];
    this.glocke(k.grund * 2 * 2 ** (stufe / 12), 0.045, 3.2);
    if (Math.random() < 0.3) this.glocke(k.grund * 2 ** (stufe / 12), 0.05, 4, 0.25);
    this.naechste = t + (Math.random() < 0.22 ? 5 : 1.1 + Math.floor(Math.random() * 3) * 0.55) * (1.25 - anteil * 0.45);
  }
  private glocke(hz: number, laut: number, dauer: number, warte = 0): void {
    const c = this.ctx!, t = c.currentTime + warte, g = c.createGain(), o = c.createOscillator(), p = c.createOscillator(), pg = c.createGain();
    o.type = 'sine'; o.frequency.value = hz; p.frequency.value = hz * 3.01; pg.gain.value = 0.16;
    o.connect(g); p.connect(pg).connect(g); g.connect(this.musikweg);
    g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(laut, t + 0.02); g.gain.exponentialRampToValueAtTime(0.0001, t + dauer);
    o.start(t); p.start(t); o.stop(t + dauer); p.stop(t + dauer);
  }
  private ton(art: OscillatorType, von: number, bis: number, dauer: number, laut: number, warte = 0): void {
    const c = this.ctx!, t = c.currentTime + warte, o = c.createOscillator(), g = c.createGain();
    o.type = art; o.frequency.setValueAtTime(von, t); o.frequency.exponentialRampToValueAtTime(Math.max(20, bis), t + dauer);
    g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(laut, t + 0.006); g.gain.exponentialRampToValueAtTime(0.0001, t + dauer);
    o.connect(g).connect(this.haupt); g.connect(this.weite); o.start(t); o.stop(t + dauer + 0.02);
  }
  private zisch(von: number, bis: number, dauer: number, laut: number, warte = 0, art: BiquadFilterType = 'lowpass', an = 0.005): void {
    const c = this.ctx!, t = c.currentTime + warte, q = c.createBufferSource(), f = c.createBiquadFilter(), g = c.createGain();
    q.buffer = this.rausch; q.loop = true; f.type = art; f.Q.value = 0.9; f.frequency.setValueAtTime(von, t); f.frequency.exponentialRampToValueAtTime(bis, t + dauer);
    g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(laut, t + an); g.gain.exponentialRampToValueAtTime(0.0001, t + dauer);
    q.connect(f).connect(g).connect(this.haupt); g.connect(this.weite); q.start(t, Math.random()); q.stop(t + dauer + 0.02);
  }
  /** weg: 0 im Bild, 1 weit weg und kaum noch zu hören. */
  spiele(art: Geraeusch, weg = 0): void {
    const c = this.ctx, v = (1 - weg) ** 2;
    if (!c || !this.an || v < 0.02 || c.state !== 'running') return;
    // Viele gleiche Geräusche auf einmal wären nur laut.
    if (c.currentTime - (this.zuletzt[art] ?? -1) < 0.045) return;
    this.zuletzt[art] = c.currentTime;
    const z = 0.94 + Math.random() * 0.12;
    if (art === 'band') { this.ton('square', 420 * z, 300, 0.05, 0.035 * v); this.zisch(2600, 1200, 0.05, 0.05 * v); }
    else if (art === 'bau') { this.zisch(900, 200, 0.14, 0.28 * v); this.ton('triangle', 190 * z, 95, 0.16, 0.22 * v); this.ton('sine', 720 * z, 700, 0.18, 0.05 * v, 0.07); }
    else if (art === 'gross') { this.zisch(600, 90, 0.32, 0.4 * v); this.ton('sine', 110 * z, 46, 0.34, 0.4 * v); this.ton('triangle', 520 * z, 515, 0.26, 0.06 * v, 0.12); this.ton('triangle', 780 * z, 770, 0.3, 0.05 * v, 0.19); }
    else if (art === 'abriss') { this.zisch(3000, 160, 0.34, 0.3 * v); this.ton('sawtooth', 170 * z, 50, 0.22, 0.09 * v); }
    else if (art === 'graben') { this.zisch(420, 110, 0.26, 0.5 * v); this.zisch(1800 * z, 700, 0.16, 0.16 * v, 0.05, 'bandpass'); }
    else if (art === 'beton') { this.zisch(700, 180, 0.3, 0.3 * v); this.ton('sine', 130 * z, 62, 0.2, 0.26 * v); }
    else if (art === 'fehler') { this.ton('square', 170, 150, 0.09, 0.05); this.ton('square', 128, 118, 0.14, 0.05, 0.09); }
    else if (art === 'klick') this.ton('sine', 880, 660, 0.05, 0.05);
    else if (art === 'forschung') [0, 4, 7, 12].forEach((n, i) => this.ton('triangle', 440 * 2 ** (n / 12), 440 * 2 ** (n / 12), 0.5, 0.09, i * 0.08));
    else if (art === 'meilenstein') [0, 7, 12, 16, 19].forEach((n, i) => this.ton('triangle', 330 * 2 ** (n / 12), 330 * 2 ** (n / 12), 0.7, 0.08, i * 0.07));
    else if (art === 'fund') [7, 12, 19].forEach((n, i) => this.ton('sine', 392 * 2 ** (n / 12), 392 * 2 ** (n / 12), 0.55, 0.11, i * 0.07));
    else if (art === 'meteor') { this.zisch(300, 2400, 1.6, 0.3 * v, 0, 'bandpass', 1.2); this.ton('sine', 900, 160, 1.6, 0.05 * v); }
    else if (art === 'einschlag') { this.zisch(900, 40, 1.5, 0.95 * v); this.ton('sine', 82, 26, 1.2, 0.7 * v); }
    else if (art === 'donner') { this.zisch(5200, 300, 0.16, 0.5 * v); this.zisch(420, 46, 2.6, 0.85 * v, 0.12 + weg * 0.8); this.ton('sine', 64, 27, 1.8, 0.4 * v, 0.14 + weg * 0.8); }
    else if (art === 'schuss') { this.ton('sawtooth', 90, 1500, 0.22, 0.07 * v); this.zisch(400, 5200, 0.5, 0.3 * v, 0.16, 'bandpass'); this.ton('sine', 120, 38, 0.6, 0.5 * v, 0.18); }
    else if (art === 'welle') [0, 7, 12, 19].forEach((n, i) => this.ton('sine', 185 * 2 ** (n / 12), 187 * 2 ** (n / 12), 3.4, 0.06 * v, i * 0.22));
    else if (art === 'landung') { this.zisch(1400, 60, 1.3, 0.7); this.ton('sine', 70, 34, 0.6, 0.6); }
    else if (art === 'start') this.zisch(160, 900, 3.6, 0.5, 0, 'lowpass', 0.8);
    else if (art === 'kern') { this.ton('sine', 55, 28, 2.6, 0.7); this.zisch(200, 60, 2.4, 0.5); [0, 4, 7, 12, 16, 19, 24].forEach((n, i) => this.ton('triangle', 262 * 2 ** (n / 12), 262 * 2 ** (n / 12), 1.6, 0.08, 0.3 + i * 0.11)); }
  }
}
