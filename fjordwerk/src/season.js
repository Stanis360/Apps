// Jahreszeiten und Wetter. Alles folgt allein aus der Spielzeit, damit jeder Spielstand sein Wetter behält.

export const SEASON_LEN = 1620; // Sekunden je Jahreszeit: drei Spieltage
export const SEASONS = [
  { id: 'fruehling', name: 'Frühling', text: 'Alles blüht: Die Menschen sind etwas zufriedener.' },
  { id: 'sommer', name: 'Sommer', text: 'Felder und Weiden tragen mehr, und mehr Gäste kommen.' },
  { id: 'herbst', name: 'Herbst', text: 'Zeit für den Wald: Holz wird schneller geschlagen.' },
  { id: 'winter', name: 'Winter', text: 'Lange Abende: Die Forschung geht schneller voran.' },
];
const sm = (a, b, v) => { const t = Math.max(0, Math.min(1, (v - a) / (b - a))); return t * t * (3 - 2 * t); };
export const rnd = (n) => { let h = Math.imul(n + 77, 374761393); h ^= h >>> 13; h = Math.imul(h, 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };
export const seasonAt = (t) => Math.floor(t / SEASON_LEN) & 3;
// Anteile 0 bis 1: Schnee am Boden, Herbstfarbe, trockenes Gras, Blüte
export function lookAt(t) {
  const y = (t / SEASON_LEN) % 4, snow = sm(3.03, 3.18, y) * (1 - sm(3.68, 3.86, y));
  return { snow, aut: sm(1.9, 2.25, y) * (1 - sm(3.85, 4, y)), dry: sm(1.2, 1.7, y) * (1 - sm(3, 3.2, y)) * 0.7, bloom: y < 1 ? sm(0, 0.2, y) : 1 - sm(1, 1.5, y) };
}
const BLOCK = 100, KIND = ['klar', 'heiter', 'bewölkt', 'regen', 'nebel'];
const kindOf = (b) => { const r = rnd(b), s = seasonAt(b * BLOCK), wet = [0.2, 0.12, 0.27, 0.34][s]; return b < 3 ? 1 : r < wet ? 3 : r < wet + 0.17 ? 2 : r < wet + 0.24 && s !== 1 ? 4 : r < 0.72 ? 1 : 0; };
export function weatherAt(t) {
  const b = Math.floor(t / BLOCK), f = sm(0.8, 1, (t / BLOCK) % 1), A = kindOf(b), B = kindOf(b + 1), m = (fn) => fn(A) * (1 - f) + fn(B) * f, snow = lookAt(t).snow > 0.05;
  return { name: A === 3 && snow ? 'schnee' : KIND[A], fall: m((k) => +(k === 3)), snow, cloud: m((k) => [0.12, 0.6, 1, 1, 0.5][k]), gloom: m((k) => [0, 0, 0.45, 0.75, 0.3][k]), fog: m((k) => +(k === 4)) };
}
