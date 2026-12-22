// Töne und Musik entstehen im Browser, ganz ohne Dateien.
let ctx, master, sfx, music, on = false, timer, bar = 0;
const vol = { sfx: 0.7, music: 0.5 };
const F = (n) => 440 * 2 ** ((n - 69) / 12);

export function startAudio() {
  if (ctx) { if (ctx.state === 'suspended') ctx.resume().catch(() => {}); return; }
  const AC = window.AudioContext || window.webkitAudioContext; if (!AC) return;
  try {
    ctx = new AC(); master = ctx.createDynamicsCompressor(); master.connect(ctx.destination);
    sfx = ctx.createGain(); music = ctx.createGain(); sfx.connect(master); music.connect(master); on = true; setVolumes();
    const d = ctx.createDelay(1), fb = ctx.createGain(), lp = ctx.createBiquadFilter(); d.delayTime.value = 0.42; fb.gain.value = 0.38; lp.frequency.value = 1800; music.wet = d; d.connect(lp); lp.connect(fb); fb.connect(d); lp.connect(music);
    sea(); loop();
  } catch { ctx = null; on = false; }
}
export function setVolumes(s = vol.sfx, m = vol.music) { vol.sfx = s; vol.music = m; if (on) { sfx.gain.setTargetAtTime(s * 0.6, ctx.currentTime, 0.05); music.gain.setTargetAtTime(m * 0.5, ctx.currentTime, 0.2); } }
export function suspend(v) { if (ctx) (v ? ctx.suspend() : ctx.resume()).catch(() => {}); }

function tone(f, t, len, type = 'sine', g = 0.2, out = sfx, f2 = 0, att = 0.005) {
  const o = ctx.createOscillator(), a = ctx.createGain(); o.type = type; o.frequency.setValueAtTime(f, t); if (f2) o.frequency.exponentialRampToValueAtTime(f2, t + len);
  a.gain.setValueAtTime(0.0001, t); a.gain.exponentialRampToValueAtTime(g, t + att); a.gain.exponentialRampToValueAtTime(0.0001, t + len); o.connect(a); a.connect(out); o.start(t); o.stop(t + len + 0.05); return a;
}
let nb;
function noise(t, len, freq, g, q = 1, out = sfx) {
  if (!nb) { nb = ctx.createBuffer(1, ctx.sampleRate * 2, ctx.sampleRate); const d = nb.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1; }
  const s = ctx.createBufferSource(), f = ctx.createBiquadFilter(), a = ctx.createGain(); s.buffer = nb; f.type = 'bandpass'; f.frequency.value = freq; f.Q.value = q; a.gain.setValueAtTime(g, t); a.gain.exponentialRampToValueAtTime(0.0001, t + len); s.connect(f); f.connect(a); a.connect(out); s.start(t, Math.random()); s.stop(t + len);
}
const last = {};
export function play(n) {
  if (!on || !vol.sfx) return; const t = ctx.currentTime; if (last[n] > t - 0.05) return; last[n] = t;
  if (n === 'tap') tone(620, t, 0.06, 'triangle', 0.12);
  else if (n === 'place') { noise(t, 0.12, 320, 0.7); tone(150, t, 0.14, 'triangle', 0.4, sfx, 80); noise(t + 0.09, 0.08, 1400, 0.2); }
  else if (n === 'belt') { noise(t, 0.05, 1900, 0.25, 2); tone(330, t, 0.06, 'triangle', 0.12); }
  else if (n === 'del') { noise(t, 0.22, 500, 0.5); tone(220, t, 0.2, 'sawtooth', 0.07, sfx, 90); }
  else if (n === 'err') { tone(190, t, 0.12, 'square', 0.06); tone(160, t + 0.11, 0.16, 'square', 0.06); }
  else if (n === 'coin') [83, 88].forEach((m, i) => tone(F(m), t + i * 0.07, 0.25, 'triangle', 0.14));
  else if (n === 'quest') [67, 71, 74, 79].forEach((m, i) => tone(F(m), t + i * 0.1, 0.5, 'triangle', 0.18));
  else if (n === 'tech') [62, 69, 74, 78, 81].forEach((m, i) => { tone(F(m), t + i * 0.09, 0.8, 'triangle', 0.16); tone(F(m) * 2, t + i * 0.09, 0.4, 'sine', 0.05); });
  else if (n === 'ship') { tone(F(45), t, 1.3, 'sawtooth', 0.06, sfx, 0, 0.12); tone(F(52), t, 1.3, 'triangle', 0.12, sfx, 0, 0.12); }
  else if (n === 'win') [55, 62, 67, 71, 74, 79, 83, 86].forEach((m, i) => tone(F(m), t + i * 0.16, 2.6, 'triangle', 0.15, sfx, 0, 0.03));
}
function sea() {
  noise(0, 0.01, 100, 0.001); const s = ctx.createBufferSource(), f = ctx.createBiquadFilter(), g = ctx.createGain(), l = ctx.createOscillator(), lg = ctx.createGain();
  s.buffer = nb; s.loop = true; f.type = 'lowpass'; f.frequency.value = 420; g.gain.value = 0.05; l.frequency.value = 0.09; lg.gain.value = 0.03; l.connect(lg); lg.connect(g.gain); s.connect(f); f.connect(g); g.connect(music); s.start(); l.start();
}
// Ruhige Zupfmusik in D-Dorisch mit langen Flächen
const CH = [[50, 57, 62, 65], [48, 55, 60, 64], [53, 60, 65, 69], [55, 59, 62, 67], [50, 57, 62, 69], [45, 57, 60, 64], [53, 57, 60, 65], [48, 55, 64, 67]], SC = [62, 64, 65, 67, 69, 71, 72, 74, 76, 77, 79, 81];
let pos = 4;
function loop() {
  const go = () => {
    if (ctx.state === 'running' && vol.music > 0) {
      const t = ctx.currentTime + 0.1, c = CH[bar % 8], L = 6, quiet = ((bar / 8) | 0) % 3 === 2;
      c.forEach((m, i) => { const a = tone(F(m), t, L + 1.5, i ? 'sine' : 'triangle', i ? 0.05 : 0.08, music, 0, 1.6); a.connect(music.wet); });
      if (!quiet) for (let i = 0; i < 8; i++) if (Math.random() < (i % 2 ? 0.35 : 0.7)) { pos = Math.max(0, Math.min(11, pos + ((Math.random() * 5) | 0) - 2)); const a = tone(F(SC[pos]), t + (i * L) / 8 + Math.random() * 0.02, 1.6, 'triangle', 0.09, music, 0, 0.004); a.connect(music.wet); }
      bar++;
    }
    timer = setTimeout(go, 6000);
  };
  clearTimeout(timer); go();
}
