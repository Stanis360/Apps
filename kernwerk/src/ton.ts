import type { PlanetId } from './daten';

export type Klang = 'bau' | 'band' | 'abriss' | 'fehler' | 'klick' | 'fertig' | 'meilenstein' | 'kern' | 'einschlag' | 'fund';

const MERKER = 'kernwerk-ton';
/** Klangfarbe des Windes je Planet: Filterfrequenz und Lautstärke. */
const WIND: Record<PlanetId, [number, number]> = { eis: [620, 0.05], lava: [170, 0.09], wueste: [420, 0.05], salz: [820, 0.035] };

/** Alle Töne entstehen im Browser, ohne Klangdateien. Vor dem ersten Klick bleibt es still. */
export class Ton {
  an = true;
  private k: AudioContext | null = null;
  private laut!: GainNode;
  private rauschen!: AudioBuffer;
  private wind!: { filter: BiquadFilterNode; g: GainNode };
  private brummen!: GainNode;
  private zuletzt: Partial<Record<Klang, number>> = {};

  constructor() { try { this.an = localStorage.getItem(MERKER) !== 'aus'; } catch { /* ohne Speicher immer an */ } }

  /** Muss aus einem Klick oder Tastendruck kommen, sonst verbietet der Browser den Ton. */
  wecke() {
    if (this.k) { if (this.k.state === 'suspended' && this.an) void this.k.resume(); return; }
    if (!this.an || typeof AudioContext === 'undefined') return;
    const k = (this.k = new AudioContext());
    const bremse = k.createDynamicsCompressor();
    this.laut = k.createGain();
    this.laut.gain.value = 0.55;
    this.laut.connect(bremse).connect(k.destination);
    this.rauschen = k.createBuffer(1, k.sampleRate * 4, k.sampleRate);
    const d = this.rauschen.getChannelData(0);
    // Braunes Rauschen klingt weicher als weißes. Der Schluss blendet in den Anfang über, damit die Schleife nicht knackt.
    for (let i = 0, l = 0; i < d.length; i++) d[i] = (l = (l + 0.04 * (Math.random() * 2 - 1)) / 1.02) * 5;
    const rand = k.sampleRate / 4, sprung = d[d.length - 1] - d[0];
    for (let i = 0; i < rand; i++) d[d.length - 1 - i] -= sprung * (1 - i / rand);
    const quelle = k.createBufferSource(), filter = k.createBiquadFilter(), g = k.createGain();
    quelle.buffer = this.rauschen; quelle.loop = true;
    filter.type = 'bandpass'; filter.Q.value = 0.7;
    g.gain.value = 0;
    quelle.connect(filter).connect(g).connect(this.laut);
    quelle.start();
    this.wind = { filter, g };
    // Maschinenbrummen: zwei leicht verstimmte tiefe Töne
    this.brummen = k.createGain();
    this.brummen.gain.value = 0;
    const tief = k.createBiquadFilter();
    tief.type = 'lowpass'; tief.frequency.value = 210;
    for (const [hz, v] of [[55, 0.5], [55.7, 0.5], [110.4, 0.16]]) {
      const o = k.createOscillator(), h = k.createGain();
      o.type = 'sawtooth'; o.frequency.value = hz; h.gain.value = v;
      o.connect(h).connect(tief); o.start();
    }
    tief.connect(this.brummen).connect(this.laut);
  }

  schalte() {
    this.an = !this.an;
    try { localStorage.setItem(MERKER, this.an ? 'an' : 'aus'); } catch { /* gilt dann nur bis zum Schließen */ }
    this.wecke();
    if (this.k && !this.an) void this.k.suspend();
  }

  /** Passt den Hintergrund an: Planet, laufende Maschinen, Sturm von 0 bis 1. */
  umgebung(id: PlanetId, maschinen: number, sturm: number, still: boolean) {
    if (!this.k || !this.an) return;
    const t = this.k.currentTime, [hz, v] = WIND[id], boe = 0.75 + 0.25 * Math.sin(t * 0.5) * Math.sin(t * 0.23 + 1);
    this.wind.filter.frequency.setTargetAtTime(hz * boe * (1 + sturm * 0.8), t, 0.6);
    this.wind.g.gain.setTargetAtTime(still ? 0 : v * boe * (1 + sturm * 3), t, 0.5);
    this.brummen.gain.setTargetAtTime(still ? 0 : 0.028 * (1 - Math.exp(-maschinen / 14)), t, 0.5);
  }

  spiele(was: Klang) {
    if (!this.k || !this.an || this.k.state !== 'running') return;
    const t = this.k.currentTime;
    // Beim Ziehen eines Bands käme sonst ein Trommelwirbel heraus.
    if (t - (this.zuletzt[was] ?? -1) < 0.05) return;
    this.zuletzt[was] = t;
    const n = this.note, r = this.stoss;
    switch (was) {
      case 'bau': r(t, 0.09, 900, 0.3); n(t, 150, 0.14, 0.3, 'triangle', 70); n(t + 0.05, 660, 0.09, 0.05); break;
      case 'band': r(t, 0.04, 1700, 0.16); n(t, 300, 0.05, 0.07, 'triangle'); break;
      case 'abriss': r(t, 0.24, 420, 0.42); n(t, 190, 0.2, 0.16, 'triangle', 60); break;
      case 'fehler': n(t, 175, 0.1, 0.12, 'triangle'); n(t + 0.1, 138, 0.15, 0.12, 'triangle'); break;
      case 'klick': n(t, 760, 0.045, 0.05); break;
      case 'fertig': [523, 784].forEach((hz, i) => n(t + i * 0.12, hz, 0.5, 0.11)); break;
      case 'meilenstein': [523, 659, 784, 1047].forEach((hz, i) => n(t + i * 0.1, hz, 0.7, 0.1)); break;
      case 'kern': r(t, 1.8, 110, 0.9); [131, 196, 262, 330, 392, 523].forEach((hz, i) => n(t + i * 0.14, hz, 2.2, 0.1)); break;
      case 'einschlag': r(t, 1.1, 150, 1); n(t, 90, 0.7, 0.4, 'sine', 30); break;
      case 'fund': [880, 1175, 1568].forEach((hz, i) => n(t + i * 0.07, hz, 0.35, 0.07)); break;
    }
  }

  private readonly note = (t: number, hz: number, dauer: number, v: number, form: OscillatorType = 'sine', bis = hz) => {
    const k = this.k!, o = k.createOscillator(), g = k.createGain();
    o.type = form;
    o.frequency.setValueAtTime(hz, t);
    if (bis !== hz) o.frequency.exponentialRampToValueAtTime(bis, t + dauer);
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(v, t + 0.008);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dauer);
    o.connect(g).connect(this.laut);
    o.start(t); o.stop(t + dauer + 0.02);
  };
  private readonly stoss = (t: number, dauer: number, hz: number, v: number) => {
    const k = this.k!, q = k.createBufferSource(), f = k.createBiquadFilter(), g = k.createGain();
    q.buffer = this.rauschen;
    f.type = 'lowpass'; f.frequency.setValueAtTime(hz * 2, t); f.frequency.exponentialRampToValueAtTime(hz * 0.6, t + dauer);
    g.gain.setValueAtTime(v, t);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dauer);
    q.connect(f).connect(g).connect(this.laut);
    q.start(t, Math.random() * 2, dauer + 0.02);
  };
}
