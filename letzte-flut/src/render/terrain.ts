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
const JUNGLE: [number, RGB][] = [
  [-6, [58, 92, 82]], [0.2, [120, 128, 88]], [1, [202, 176, 124]], [1.55, [214, 190, 136]], [1.8, [116, 146, 72]],
  [2.4, [84, 138, 70]], [3.8, [58, 118, 66]], [4.1, [46, 104, 64]], [5.7, [40, 92, 60]], [6, [54, 98, 60]], [8, [82, 108, 74]], [8.6, [120, 124, 102]], [11, [150, 150, 128]],
];
const GLOW: [number, RGB][] = [
  [-6, [44, 66, 104]], [0.2, [112, 112, 146]], [1, [178, 164, 192]], [1.7, [204, 190, 214]], [1.95, [84, 136, 136]],
  [2.6, [62, 128, 122]], [4.4, [54, 116, 116]], [4.8, [86, 102, 156]], [7.8, [82, 94, 148]], [8.2, [96, 90, 132]], [11, [126, 118, 160]],
];
const VOLCANO: [number, RGB][] = [
  [-6, [48, 60, 70]], [0.2, [72, 70, 74]], [1, [96, 88, 88]], [1.8, [112, 102, 98]], [2.1, [104, 98, 78]],
  [3.1, [96, 94, 70]], [3.4, [92, 80, 74]], [4.5, [82, 70, 70]], [4.8, [74, 62, 66]], [6.1, [66, 54, 60]], [6.4, [60, 48, 54]], [8.4, [54, 40, 46]], [8.8, [92, 40, 34]], [9.2, [60, 26, 26]], [11, [60, 26, 26]],
];
function colorAt(BANDS: [number, RGB][], h: number): RGB {
  for (let i = 1; i < BANDS.length; i++) if (h < BANDS[i][0]) return mix(BANDS[i - 1][1], BANDS[i][1], Math.max(0, (h - BANDS[i - 1][0]) / (BANDS[i][0] - BANDS[i - 1][0])));
  return BANDS[BANDS.length - 1][1];
}

export type FineHeights = Float32Array<ArrayBuffer>;
export function fineHeights(island: Island): FineHeights {
  const fine = new Float32Array(FN * FN);
  for (let y = 0; y < FN; y++) for (let x = 0; x < FN; x++) {
    const h = heightAt(island.heights, (x + 0.5) / FINE, (y + 0.5) / FINE), edge = Math.min(x, y, FN - 1 - x, FN - 1 - y) / FINE;
    // Zum Kartenrand hin gleichmäßig tief, sonst sieht man dort eine Kante im Wasser.
    fine[y * FN + x] = h < 0 && edge < 9 ? h - (h + 6) * (1 - edge / 9) * Math.min(1, -h / 2.5) : h;
  }
  return fine;
}

/** Einfacher gemalter Boden für Rechner ohne WebGL. Sonst zeichnet ground.ts. */
export function paintTerrain(island: Island, fine: FineHeights): HTMLCanvasElement {

  const small = document.createElement('canvas');
  small.width = small.height = FN;
  const sc = small.getContext('2d')!;
  const data = sc.createImageData(FN, FN), rng = makeRng(island.seed + 7);
  const jungle = island.def.look === 'jungle', volcano = island.def.look === 'volcano', bands = jungle ? JUNGLE : island.def.look === 'glow' ? GLOW : volcano ? VOLCANO : BANDS;
  const ledges = island.def.seaLevels.slice(1, -1);
  const get = (x: number, y: number) => fine[Math.max(0, Math.min(FN - 1, y)) * FN + Math.max(0, Math.min(FN - 1, x))];
  for (let y = 0; y < FN; y++) {
    for (let x = 0; x < FN; x++) {
      const h = get(x, y), wobble = (Math.sin(x * 0.37) + Math.sin(y * 0.41 + x * 0.13)) * 0.06;
      let c = colorAt(bands, h + wobble);
      const light = (get(x + 2, y + 2) - get(x - 2, y - 2)) * -0.16 + (rng() - 0.5) * 0.035;
      // An jeder künftigen Flutlinie ist eine kleine Stufe im Boden: So hoch kommt das Wasser.
      let edge = 0;
      for (const l of ledges) {
        const d = h - l;
        edge += -0.22 * Math.max(0, 1 - Math.abs(d + 0.1) / 0.12) + 0.13 * Math.max(0, 1 - Math.abs(d - 0.07) / 0.09);
      }
      // Moosige und erdige Flecken unter dem Blätterdach.
      if (jungle && h > 1.9) edge += 0.075 * Math.sin(x * 0.055 + Math.sin(y * 0.047) * 2.2) * Math.sin(y * 0.071 + Math.sin(x * 0.033) * 1.7);
      // Erstarrte Lavaströme laufen vom Krater nach außen.
      if (volcano && h > 2.4) {
        const a = Math.atan2(y - FN / 2, x - FN / 2), r = Math.hypot(x - FN / 2, y - FN / 2);
        edge -= 0.2 * Math.max(0, Math.sin(a * 7 + Math.sin(r * 0.035) * 1.3) - 0.62) / 0.38;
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
  if (volcano) for (let n = 0; n < 520; n++) {
    // Glühende Risse, je näher am Krater, desto mehr.
    const x = rng() * MAP, y = rng() * MAP, h = heightAt(island.heights, x, y);
    if (h < 4.5 || rng() > (h - 4) / 5) continue;
    let px = x * PX, py = y * PX, a = rng() * 6.283;
    c.beginPath(); c.moveTo(px, py);
    for (let i = 0; i < 4; i++) { a += (rng() - 0.5) * 1.6; px += Math.cos(a) * (7 + rng() * 9); py += Math.sin(a) * (5 + rng() * 6); c.lineTo(px, py); }
    c.strokeStyle = 'rgba(38,20,26,.8)'; c.lineWidth = 6; c.stroke();
    c.strokeStyle = '#f0662e'; c.lineWidth = 2.6; c.stroke();
    c.strokeStyle = '#ffc75a'; c.lineWidth = 0.9; c.stroke();
  }
  // Kleinkram am Boden: Halme, Blüten, Muscheln, Kiesel.
  for (let n = 0; n < 6200; n++) {
    const x = rng() * MAP, y = rng() * MAP, h = heightAt(island.heights, x, y), px = x * PX, py = y * PX, r = rng();
    if (h < 0.6 || (volcano && h > 8.4)) continue;
    if (h < (jungle ? 1.7 : 2)) {
      if (r > 0.3 || (volcano && r < 0.1)) continue;
      c.fillStyle = r < 0.05 ? '#f6b9a4' : r < 0.1 ? '#fff7e6' : volcano ? 'rgba(52,46,50,.6)' : 'rgba(170,132,84,.5)';
      c.beginPath();
      c.ellipse(px, py, 1.5 + r * 6, 1.2 + r * 4, r * 20, 0, 7);
      c.fill();
    } else if (h < (jungle ? 8.4 : volcano ? 3.3 : 6.9)) {
      c.strokeStyle = volcano ? (r < 0.5 ? 'rgba(58,60,48,.7)' : 'rgba(168,158,96,.6)') : jungle ? (r < 0.5 ? 'rgba(18,66,50,.7)' : 'rgba(120,184,84,.6)') : r < 0.5 ? 'rgba(52,104,58,.55)' : 'rgba(186,212,110,.6)';
      c.lineWidth = 1.8;
      c.beginPath();
      for (const s of [-1, 0, 1]) { c.moveTo(px + s * 2, py); c.lineTo(px + s * 4.5, py - 6 - r * 5 + Math.abs(s) * 2); }
      c.stroke();
      if (r > 0.93 && !volcano) for (const [dx, dy] of [[0, -11], [6, -7]]) {
        c.fillStyle = jungle ? (r > 0.965 ? '#f07fa0' : '#c99bf0') : r > 0.965 ? '#fff3c9' : '#ff9c7d';
        c.beginPath(); c.arc(px + dx, py + dy, 2.5, 0, 7); c.fill();
      }
    } else {
      c.fillStyle = volcano ? (r < 0.5 ? 'rgba(34,26,32,.55)' : 'rgba(128,112,114,.45)') : r < 0.5 ? 'rgba(92,96,92,.5)' : 'rgba(214,210,194,.6)';
      c.beginPath();
      c.ellipse(px, py, 2 + r * 5, 1.5 + r * 3, r * 9, 0, 7);
      c.fill();
    }
  }
  return image;
}
