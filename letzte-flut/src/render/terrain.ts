import { MAP } from '../logic/balance';
import { heightAt, type Island } from '../logic/island';
import { makeRng } from '../logic/rng';

/** Höhenwerte je Achtelfeld, damit Wasser und Boden weiche Ränder haben. */
export const FINE = 8;
export const FN = MAP * FINE;
const PX = 40;

type RGB = [number, number, number];
const mix = (a: RGB, b: RGB, t: number): RGB => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t];
const BANDS: [number, RGB][] = [
  [-6, [86, 122, 112]], [0.2, [176, 170, 124]], [1, [238, 212, 156]], [1.9, [244, 222, 168]], [2.15, [168, 186, 92]],
  [2.7, [132, 172, 78]], [4.4, [104, 156, 74]], [4.7, [84, 142, 74]], [6.6, [72, 126, 72]], [7, [122, 132, 98]], [7.6, [150, 146, 128]], [11, [184, 178, 160]],
];
function colorAt(h: number): RGB {
  for (let i = 1; i < BANDS.length; i++) if (h < BANDS[i][0]) return mix(BANDS[i - 1][1], BANDS[i][1], Math.max(0, (h - BANDS[i - 1][0]) / (BANDS[i][0] - BANDS[i - 1][0])));
  return BANDS[BANDS.length - 1][1];
}

export interface Terrain { fine: Float32Array; image: HTMLCanvasElement }

export function makeTerrain(island: Island): Terrain {
  const fine = new Float32Array(FN * FN);
  for (let y = 0; y < FN; y++) for (let x = 0; x < FN; x++) fine[y * FN + x] = heightAt(island.heights, (x + 0.5) / FINE, (y + 0.5) / FINE);

  const small = document.createElement('canvas');
  small.width = small.height = FN;
  const sc = small.getContext('2d')!;
  const data = sc.createImageData(FN, FN), rng = makeRng(island.seed + 7);
  const ledges = island.def.seaLevels.slice(1, -1);
  const get = (x: number, y: number) => fine[Math.max(0, Math.min(FN - 1, y)) * FN + Math.max(0, Math.min(FN - 1, x))];
  for (let y = 0; y < FN; y++) {
    for (let x = 0; x < FN; x++) {
      const h = get(x, y), wobble = (Math.sin(x * 0.37) + Math.sin(y * 0.41 + x * 0.13)) * 0.06;
      let c = colorAt(h + wobble);
      const light = (get(x + 2, y + 2) - get(x - 2, y - 2)) * -0.16 + (rng() - 0.5) * 0.035;
      // An jeder künftigen Flutlinie ist eine kleine Stufe im Boden: So hoch kommt das Wasser.
      let edge = 0;
      for (const l of ledges) {
        const d = h - l;
        edge += -0.22 * Math.max(0, 1 - Math.abs(d + 0.1) / 0.12) + 0.13 * Math.max(0, 1 - Math.abs(d - 0.07) / 0.09);
      }
      const f = 1 + Math.max(-0.22, Math.min(0.2, light)) + edge;
      c = [c[0] * f, c[1] * f, c[2] * f];
      const i = (y * FN + x) * 4;
      data.data[i] = c[0]; data.data[i + 1] = c[1]; data.data[i + 2] = c[2]; data.data[i + 3] = 255;
    }
  }
  sc.putImageData(data, 0, 0);

  const image = document.createElement('canvas');
  image.width = image.height = MAP * PX;
  const c = image.getContext('2d')!;
  c.imageSmoothingQuality = 'high';
  c.drawImage(small, 0, 0, image.width, image.height);
  c.lineCap = 'round';
  // Kleinkram am Boden: Halme, Blüten, Muscheln, Kiesel.
  for (let n = 0; n < 6200; n++) {
    const x = rng() * MAP, y = rng() * MAP, h = heightAt(island.heights, x, y), px = x * PX, py = y * PX, r = rng();
    if (h < 0.6) continue;
    if (h < 2) {
      if (r > 0.3) continue;
      c.fillStyle = r < 0.05 ? '#f6b9a4' : r < 0.1 ? '#fff7e6' : 'rgba(170,132,84,.5)';
      c.beginPath();
      c.ellipse(px, py, 1.5 + r * 6, 1.2 + r * 4, r * 20, 0, 7);
      c.fill();
    } else if (h < 6.9) {
      c.strokeStyle = r < 0.5 ? 'rgba(52,104,58,.55)' : 'rgba(186,212,110,.6)';
      c.lineWidth = 1.8;
      c.beginPath();
      for (const s of [-1, 0, 1]) { c.moveTo(px + s * 2, py); c.lineTo(px + s * 4.5, py - 6 - r * 5 + Math.abs(s) * 2); }
      c.stroke();
      if (r > 0.93) for (const [dx, dy] of [[0, -11], [6, -7]]) {
        c.fillStyle = r > 0.965 ? '#fff3c9' : '#ff9c7d';
        c.beginPath(); c.arc(px + dx, py + dy, 2.5, 0, 7); c.fill();
      }
    } else {
      c.fillStyle = r < 0.5 ? 'rgba(92,96,92,.5)' : 'rgba(214,210,194,.6)';
      c.beginPath();
      c.ellipse(px, py, 2 + r * 5, 1.5 + r * 3, r * 9, 0, 7);
      c.fill();
    }
  }
  return { fine, image };
}
