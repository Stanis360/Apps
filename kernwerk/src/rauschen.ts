/** Weiches 3D-Rauschen für Gelände, Farben und Seen. Ohne Zufall: gleiche Stelle, gleicher Wert. */
export const weich = (a: number, b: number, n: number): number => { const t = Math.min(1, Math.max(0, (n - a) / (b - a))); return t * t * (3 - 2 * t); };

const streu = (x: number, y: number, z: number): number => {
  let h = Math.imul(x, 374761393) ^ Math.imul(y, 668265263) ^ Math.imul(z, 1274126177);
  h = Math.imul(h ^ (h >>> 13), 1103515245);
  return ((h ^ (h >>> 16)) >>> 0) / 4294967295;
};
/** Fester Zufallswert zwischen 0 und 1 für drei ganze Zahlen. */
export const wuerfel = streu;

export function rauschen(x: number, y: number, z: number): number {
  const i = Math.floor(x), j = Math.floor(y), k = Math.floor(z);
  let u = x - i, v = y - j, w = z - k;
  u = u * u * u * (u * (u * 6 - 15) + 10); v = v * v * v * (v * (v * 6 - 15) + 10); w = w * w * w * (w * (w * 6 - 15) + 10);
  const m = (a: number, b: number, t: number) => a + (b - a) * t;
  return m(m(m(streu(i, j, k), streu(i + 1, j, k), u), m(streu(i, j + 1, k), streu(i + 1, j + 1, k), u), v),
    m(m(streu(i, j, k + 1), streu(i + 1, j, k + 1), u), m(streu(i, j + 1, k + 1), streu(i + 1, j + 1, k + 1), u), v), w);
}

/** Mehrere Lagen Rauschen übereinander, 0 bis 1. */
export function fbm(x: number, y: number, z: number, lagen = 4): number {
  let s = 0, a = 0.5, summe = 0;
  for (let i = 0; i < lagen; i++) { s += rauschen(x, y, z) * a; summe += a; a *= 0.5; x = x * 2.03 + 11.3; y = y * 2.03 + 5.7; z = z * 2.03 + 3.1; }
  return s / summe;
}
/** Wie fbm, aber mit scharfen Graten. */
export function grate(x: number, y: number, z: number, lagen = 4): number {
  let s = 0, a = 0.5, summe = 0;
  for (let i = 0; i < lagen; i++) { const n = 1 - Math.abs(rauschen(x, y, z) * 2 - 1); s += n * n * a; summe += a; a *= 0.5; x = x * 2.07 + 7.1; y = y * 2.07 + 1.7; z = z * 2.07 + 9.2; }
  return s / summe;
}
