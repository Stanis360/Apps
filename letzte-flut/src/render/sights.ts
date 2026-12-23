import type { SightId } from '../logic/sights';
import { line, oval, poly, shadow, sprite, type Sprite } from './sprites';

type Ctx = CanvasRenderingContext2D;
const box = (c: Ctx, x: number, y: number, w: number, h: number, r: number, fill: string) => { c.beginPath(); c.roundRect(x, y, w, h, r); c.fillStyle = fill; c.fill(); };
const word = (c: Ctx, text: string, x: number, y: number, size: number, fill: string) => { c.font = `900 ${size}px Figtree, sans-serif`; c.textAlign = 'center'; c.fillStyle = fill; c.fillText(text, x, y); };
const curve = (c: Ctx, p: [number, number, number, number, number, number], color: string, width: number) => { c.beginPath(); c.moveTo(p[0], p[1]); c.quadraticCurveTo(p[2], p[3], p[4], p[5]); c.strokeStyle = color; c.lineWidth = width; c.stroke(); };
/** Viele Tupfer in einem Rechteck, für Moos, Rost und Körnung. Fester Ablauf, damit das Bild immer gleich ist. */
const specks = (c: Ctx, x: number, y: number, w: number, h: number, n: number, r: number, fill: string) => { for (let i = 0; i < n; i++) oval(c, x + ((i * 0.618) % 1) * w, y + ((i * 0.377 + 0.13) % 1) * h, r * (0.6 + (i % 3) * 0.3), r * (0.4 + (i % 2) * 0.3), fill); };

const DRAW: Record<SightId, (c: Ctx) => void> = {
  chair(c) {
    // Strandkorb
    shadow(c, 2, 3, 26, 8);
    poly(c, [-24, 2, -24, -34, -18, -50, 18, -50, 24, -34, 24, 2], '#c99a58');
    for (let y = -46; y < 0; y += 5) line(c, [-23, y, 23, y], '#a8793c', 1);
    poly(c, [-19, -6, -19, -34, -14, -45, 14, -45, 19, -34, 19, -6], '#3f7f9c');
    for (let x = -16; x < 18; x += 9) poly(c, [x, -6, x, -44, x + 4.5, -44, x + 4.5, -6], '#f3ead2');
    poly(c, [-21, -52, 21, -52, 26, -36, -26, -36], '#e4573d'); for (const x of [-15, -1, 13]) poly(c, [x * 0.86, -52, x * 0.86 + 6, -52, x + 7, -36, x, -36], '#fff3d6');
    box(c, -21, -11, 42, 9, 3, '#e9dcbc'); box(c, -24, -2, 48, 6, 2, '#9b6a3c');
    word(c, '7', 0, 3, 6, '#fff3d6');
  },
  parasol(c) {
    // Liege mit Schirm und fest verknotetem Handtuch
    shadow(c, 4, 3, 28, 8);
    line(c, [-6, 0, 3, -58], '#dfe5e6', 3);
    c.beginPath(); c.moveTo(-32, -44); c.quadraticCurveTo(2, -92, 36, -50); c.closePath(); c.fillStyle = '#ffd66e'; c.fill();
    for (const [a, b] of [[-21, -9], [4, 17]]) { c.beginPath(); c.moveTo(a, -46); c.quadraticCurveTo((a + 3) / 2, -68, 3, -70); c.quadraticCurveTo((b + 3) / 2, -68, b, -47); c.closePath(); c.fillStyle = '#ff7a55'; c.fill(); }
    oval(c, 3, -70, 2.4, 2.4, '#fff3d6');
    poly(c, [-28, -8, 12, -8, 26, -24, 30, -21, 16, -3, -28, -3], '#f3ead2'); poly(c, [-14, -10, 12, -10, 24, -25, 28, -22, 15, -5, -14, -5], '#5fc4d8'); poly(c, [-6, -10, 0, -10, 0, -5, -6, -5], '#fff3d6');
    for (const x of [-24, 12]) line(c, [x, -3, x, 4], '#b6bdbb', 3);
  },
  bar(c) {
    shadow(c, 2, 4, 32, 9);
    for (const x of [-26, 26]) line(c, [x, 2, x, -48], '#8a5a34', 4.5);
    box(c, -30, -21, 60, 24, 2, '#b98548'); for (let x = -26; x < 30; x += 7) line(c, [x, -19, x, 2], '#8a5a34', 1.4);
    box(c, -33, -25, 66, 6, 3, '#e2b678');
    box(c, -10, -33, 6, 9, 2, '#5fc4d8'); box(c, -1, -36, 5, 12, 2, '#5fae54'); oval(c, 13, -29, 5, 4, '#ff9a3c'); line(c, [14, -32, 18, -40], '#fff3d6', 1.5); poly(c, [14, -42, 22, -42, 18, -36], '#e4573d');
    poly(c, [-38, -44, -24, -64, 24, -64, 38, -44], '#d9b45c');
    for (let i = 0; i < 26; i++) line(c, [-34 + i * 2.7, -46 + (i % 2) * 4, -24 + i * 1.9, -63], i % 3 ? '#c19440' : '#ecd08a', 2);
    box(c, -17, -57, 34, 11, 2, '#6b4528'); word(c, 'ZU', 0, -48.5, 9, '#ffe58a');
  },
  flamingo(c) {
    // Aufblastier, viel zu groß
    shadow(c, 2, 2, 27, 8);
    oval(c, 1, -10, 27, 13, '#ff7fa6'); oval(c, -2, -14, 23, 8, '#ff9dbb'); oval(c, 3, -11, 11, 4.4, '#d9587f');
    curve(c, [-15, -14, -38, -48, -16, -58], '#ff7fa6', 11); curve(c, [-17, -16, -38, -48, -18, -59], '#ffb3ca', 3);
    oval(c, -14, -60, 9, 8, '#ff7fa6'); poly(c, [-8, -64, 6, -57, 1, -50, -7, -55], '#fff3d6'); poly(c, [2, -59, 6, -57, 1, -50, -2, -53], '#1d2630');
    oval(c, -12, -62, 2.6, 2.8, '#fff'); oval(c, -11.4, -62, 1.4, 1.6, '#1d2630');
    curve(c, [22, -14, 34, -26, 24, -32], '#ff9dbb', 7);
    oval(c, 9, -5, 4, 2.4, '#ffd9e5');
  },
  sign(c) {
    shadow(c, 2, 2, 12, 4);
    line(c, [0, 2, 0, -68], '#8a5a34', 5); line(c, [-1.4, 2, -1.4, -68], '#b98548', 1.4);
    const plank = (y: number, left: boolean, col: string, text: string) => { const s = left ? -1 : 1; poly(c, [-22 * s, y - 7, 24 * s, y - 7, 33 * s, y, 24 * s, y + 7, -22 * s, y + 7], col); word(c, text, s * 2, y + 3.4, 9.4, '#2b3238'); };
    plank(-59, false, '#ffd66e', 'BUFFET'); plank(-42, true, '#8fd3c8', 'POOL'); plank(-25, false, '#ff9d85', 'FLUT');
  },
  head(c) {
    shadow(c, 3, 3, 26, 9);
    poly(c, [-22, 3, -25, -30, -20, -58, -8, -68, 10, -68, 21, -58, 25, -28, 22, 3], '#8a938c');
    poly(c, [8, -68, 21, -58, 25, -28, 22, 3, 10, 3, 14, -32], '#666f70');
    poly(c, [-21, -44, 21, -44, 19, -36, -19, -36], '#59625f');
    poly(c, [-5, -43, 5, -43, 9, -20, -9, -20], '#a3aca2'); oval(c, -11, -36, 5.5, 3, '#2c3536'); oval(c, 11, -36, 5.5, 3, '#2c3536'); oval(c, -10, -36, 1.6, 1.6, '#ffd66e'); oval(c, 12, -36, 1.6, 1.6, '#ffd66e');
    box(c, -12, -14, 24, 7, 3, '#3a4444'); for (const x of [-8, -2, 4]) box(c, x, -14, 4, 3.4, 1, '#c8cfc4');
    specks(c, -20, -66, 38, 12, 26, 3, '#5a8f3d'); specks(c, -24, -10, 46, 14, 22, 2.6, '#4b7d36');
    curve(c, [18, -60, 32, -44, 23, -24], '#4b7d36', 2.4); for (const [x, y] of [[25, -50], [27, -42], [25, -31]]) oval(c, x, y, 3.4, 2, '#77b04e', 0.6);
  },
  arch(c) {
    shadow(c, 2, 3, 32, 9);
    for (const x of [-30, 16]) { box(c, x, -48, 14, 51, 2, '#a59c84'); box(c, x + 9, -48, 5, 51, 1, '#7f785f'); for (const y of [-34, -20, -7]) line(c, [x, y, x + 14, y + 1], '#6b654f', 1.3); box(c, x - 2, -2, 18, 6, 2, '#8d8570'); }
    poly(c, [-36, -48, -33, -62, 10, -62, 14, -54, 20, -61, 33, -60, 36, -48], '#b5ac92'); poly(c, [-36, -48, 36, -48, 35, -52, -35, -52], '#7f785f');
    word(c, 'HOTEL', -11, -52.4, 8.6, '#6b654f');
    specks(c, -34, -64, 34, 6, 18, 2.8, '#5a8f3d'); curve(c, [-24, -60, -22, -44, -27, -32], '#4b7d36', 2.2); curve(c, [-12, -58, -9, -48, -13, -38], '#5a8f3d', 2); for (const [x, y] of [[-26, -34], [-13, -38], [-23, -46]]) oval(c, x, y, 3, 1.9, '#77b04e', 0.9);
  },
  hammock(c) {
    shadow(c, 0, 3, 34, 7);
    for (const x of [-32, 32]) { line(c, [x, 3, x * 0.94, -44], '#7a4c2c', 6); line(c, [x - 1.4, 2, x * 0.94 - 1.4, -44], '#a8733f', 1.6); }
    c.beginPath(); c.moveTo(-30, -36); c.quadraticCurveTo(0, 14, 30, -36); c.quadraticCurveTo(0, -8, -30, -36); c.fillStyle = '#f3ead2'; c.fill();
    c.save(); c.clip(); for (let x = -28; x < 30; x += 10) poly(c, [x, -40, x + 5, -40, x + 5, 0, x, 0], '#e4573d'); c.restore();
    // Jemand hat sein Skelett hier vergessen.
    oval(c, -14, -25, 6, 5.6, '#f7f1df'); oval(c, -16, -25, 1.5, 1.8, '#1d2630'); oval(c, -11.6, -25, 1.5, 1.8, '#1d2630'); poly(c, [-22, -29, -6, -29, -9, -34, -19, -34], '#ffd66e');
    line(c, [12, -20, 24, -34], '#f7f1df', 3); oval(c, 25, -35, 3, 2.4, '#f7f1df');
  },
  phone(c) {
    shadow(c, 2, 3, 18, 6);
    box(c, -16, -64, 32, 67, 2, '#c2352b'); box(c, -18, -68, 36, 8, 3, '#8f231d'); box(c, -14, -71, 28, 5, 3, '#c2352b');
    box(c, -12, -56, 24, 50, 1, '#8fc4c8'); for (const y of [-46, -36, -26, -16]) line(c, [-12, y, 12, y], '#c2352b', 1.8); line(c, [0, -56, 0, -6], '#c2352b', 1.8);
    poly(c, [-11, -55, -4, -55, -11, -40], 'rgba(255,255,255,.55)'); box(c, -13, -67, 26, 6, 1, '#fff3d6'); word(c, 'KEIN NETZ', 0, -62.2, 5, '#8f231d');
    curve(c, [14, 2, 24, -20, 12, -40], '#4b7d36', 2.4); curve(c, [12, -40, -6, -48, -14, -34], '#5a8f3d', 2.2);
    for (const [x, y] of [[19, -10], [19, -24], [12, -38], [2, -45], [-9, -43], [-14, -34]]) oval(c, x, y, 3.8, 2.3, '#77b04e', x * 0.2);
    specks(c, -16, -3, 32, 6, 14, 2.6, '#4b7d36');
  },
  totem(c) {
    shadow(c, 2, 3, 17, 6);
    for (const [y, col, dark, eye] of [[-4, '#c9713a', '#8f4a22', '#fff3d6'], [-27, '#2f9a92', '#1c6a68', '#ffe58a'], [-50, '#d8a13a', '#9a6a1c', '#fff3d6']] as const) {
      box(c, -14, y - 18, 28, 22, 4, col); box(c, 6, y - 18, 8, 22, 3, dark);
      oval(c, -6, y - 10, 4, 3.6, eye); oval(c, 6, y - 10, 4, 3.6, eye); oval(c, -5.4, y - 9.6, 1.8, 2, '#1d2630'); oval(c, 6.6, y - 9.6, 1.8, 2, '#1d2630');
      box(c, -8, y - 4, 16, 5, 2, '#2c1a12'); for (const x of [-6, -1, 4]) poly(c, [x, y - 4, x + 3, y - 4, x + 1.5, y - 1], '#fff3d6');
    }
    poly(c, [-14, -46, -36, -62, -30, -48, -14, -38], '#e4573d'); poly(c, [14, -46, 36, -62, 30, -48, 14, -38], '#b8402b');
    for (const [x, col] of [[-9, '#e4573d'], [0, '#5fc4d8'], [9, '#e4573d']] as const) poly(c, [x - 4, -67, x + 4, -67, x * 1.4, -77], col);
  },
  ribs(c) {
    shadow(c, 0, 4, 36, 9);
    for (let i = 0; i < 5; i++) { const x = -24 + i * 12, h = 46 - Math.abs(i - 1.8) * 8; curve(c, [x, 2, x - 13, -h * 0.75, x + 7, -h], '#b8ab8c', 5); curve(c, [x - 1, 2, x - 14, -h * 0.75, x + 6, -h], '#f2ead2', 3); }
    curve(c, [-22, -44, 6, -56, 32, -28], '#d9cdae', 5);
    oval(c, 30, -8, 11, 9, '#e8dfc4'); poly(c, [32, -14, 44, -5, 42, 2, 28, 1], '#d9cdae'); oval(c, 28, -11, 3, 3.4, '#2a1d1d'); for (const x of [33, 37, 41]) poly(c, [x - 1.6, 0, x + 1.6, 0, x, 5], '#fff8e6'); poly(c, [22, -15, 18, -26, 28, -17], '#f2ead2');
    box(c, -10, -9, 21, 9, 1, '#6b4528'); line(c, [0, 0, 0, 6], '#6b4528', 2.4); word(c, 'ALT', 0.5, -2, 7, '#ffe58a');
  },
  tub(c) {
    // Whirlpool mit Lavablick
    shadow(c, 2, 4, 34, 10);
    oval(c, 0, -5, 34, 14, '#6b4528'); c.fillStyle = '#6b4528'; c.fillRect(-34, -20, 68, 15); for (let i = 0; i < 12; i++) { const x = -31 + i * 5.7; line(c, [x, -17, x, 3 + 5 * Math.sqrt(Math.max(0, 1 - (x / 34) ** 2))], i % 2 ? '#4c2f1b' : '#8a5a34', 2); }
    oval(c, 0, -20, 34, 14, '#a8733f'); oval(c, 0, -20, 29, 11, '#2fa7b4'); oval(c, -2, -22, 24, 7.5, '#6fdbe0');
    for (const [x, y, r] of [[-16, -23, 3], [-7, -17, 2.4], [6, -24, 3.4], [15, -18, 2.6], [0, -21, 1.8], [20, -23, 1.8]]) { oval(c, x, y, r, r * 0.8, '#eafcf4'); oval(c, x - r * 0.3, y - r * 0.3, r * 0.35, r * 0.3, '#fff'); }
    oval(c, 11, -31, 6, 5.4, '#ffd66e'); oval(c, 8, -25, 9, 5, '#ffd66e'); poly(c, [16, -32, 23, -30, 16, -28], '#ff8a3c'); oval(c, 13, -32.4, 1.2, 1.4, '#1d2630');
    for (const x of [-20, -4]) curve(c, [x, -34, x + 8, -46, x, -58], 'rgba(255,255,255,.75)', 3);
  },
  piano(c) {
    shadow(c, 2, 4, 33, 9);
    for (const x of [-24, 0, 24]) line(c, [x, -12, x, 4], '#17171f', 4);
    poly(c, [-30, -14, -30, -26, 32, -26, 32, -14], '#23232e'); poly(c, [-28, -26, -26, -34, 14, -36, 32, -30, 32, -26], '#34343f');
    poly(c, [-24, -34, -14, -66, 24, -58, 30, -31], '#17171f'); poly(c, [-20, -36, -12, -61, 20, -55, 26, -34], '#3a3a48'); line(c, [18, -32, 10, -52], '#8d8f9a', 1.6);
    box(c, -29, -19, 60, 6, 1, '#fff8e6'); for (let x = -26; x < 30; x += 5) if ((x + 26) % 15 !== 10) box(c, x, -19, 2.6, 3.6, 0.4, '#1d2630');
    line(c, [6, -26, 12, -20, 10, -14], '#ff8a3c', 1.8); line(c, [-22, -30, -17, -26], '#ff8a3c', 1.6);
    oval(c, -8, -39, 3, 4.6, '#ff9a3c'); oval(c, -8, -37.8, 1.6, 2.6, '#ffe58a'); box(c, -9.6, -35, 3.2, 5, 1, '#fff3d6');
  },
  vent(c) {
    // Geysir mit Absperrung
    shadow(c, 0, 4, 32, 9);
    poly(c, [-26, 4, -14, -16, 14, -16, 27, 4], '#5b4a52'); poly(c, [4, -16, 14, -16, 27, 4, 8, 4], '#3f323c'); oval(c, 0, -16, 14, 4.6, '#241a24'); oval(c, 0, -15.4, 9, 2.6, '#6fdbe0');
    for (const [x, y, r, a] of [[0, -26, 9, 0.95], [-5, -40, 11, 0.9], [7, -46, 10, 0.85], [-1, -58, 13, 0.8], [-11, -64, 8, 0.65], [12, -65, 8, 0.65]]) oval(c, x, y, r, r * 0.86, `rgba(236,248,250,${a})`);
    for (const x of [-32, 32]) { line(c, [x, 5, x, -12], '#d8a13a', 3.4); oval(c, x, -13, 3, 3, '#ffe58a'); } curve(c, [-32, -10, 0, 8, 32, -10], '#c2352b', 3);
    box(c, -14, -4, 28, 9, 1.5, '#fff3d6'); word(c, 'SAUNA', 0, 3.2, 7.2, '#c2352b');
  },
  snowman(c) {
    // Aus Asche, hält sich deshalb auch hier
    shadow(c, 2, 3, 20, 7);
    oval(c, 0, -11, 19, 15, '#8b858c'); oval(c, -4, -15, 12, 8, '#a8a2a6'); oval(c, 0, -34, 14, 12, '#918b92'); oval(c, -3, -37, 9, 6, '#b0aaae'); oval(c, 0, -52, 10.5, 10, '#9a949a'); oval(c, -3, -55, 6, 4.6, '#b9b3b6');
    oval(c, -4, -54, 1.6, 1.8, '#ff8a3c'); oval(c, 4, -54, 1.6, 1.8, '#ff8a3c'); poly(c, [-1, -52, 12, -49, -1, -48], '#ff9a3c');
    for (const y of [-40, -34, -28]) oval(c, 0, y, 1.6, 1.6, '#1d2630');
    box(c, -11, -46, 22, 5, 2.5, '#e4573d'); box(c, 5, -44, 5, 14, 2, '#c2352b');
    line(c, [-12, -36, -28, -48], '#4c2f1b', 2.6); line(c, [-23, -44, -28, -40], '#4c2f1b', 2); line(c, [12, -36, 27, -30], '#4c2f1b', 2.6);
    box(c, -12, -64, 24, 4, 2, '#23232e'); box(c, -8, -76, 16, 13, 2, '#23232e'); box(c, -8, -67, 16, 3, 0, '#e4573d');
  },
  gnome(c) {
    shadow(c, 2, 3, 20, 7);
    box(c, -13, -5, 11, 8, 3, '#4c2f1b'); box(c, 2, -5, 11, 8, 3, '#4c2f1b');
    poly(c, [-15, -4, -17, -26, -10, -34, 10, -34, 17, -26, 15, -4], '#3c6fc4'); poly(c, [6, -34, 10, -34, 17, -26, 15, -4, 8, -4], '#2a4f94'); box(c, -16, -15, 32, 5, 1, '#6b4528'); box(c, -4, -16, 8, 7, 1.5, '#ffd66e');
    oval(c, 0, -42, 11, 10, '#f0b98c'); poly(c, [-12, -42, 12, -42, 8, -24, 0, -16, -8, -24], '#fff8ee'); oval(c, 0, -41, 3.6, 3, '#e58a72'); oval(c, -5, -45, 1.5, 1.8, '#1d2630'); oval(c, 5, -45, 1.5, 1.8, '#1d2630');
    poly(c, [-14, -47, 14, -47, 5, -77, -1, -78], '#d63b30'); poly(c, [4, -47, 14, -47, 5, -77, 2, -77], '#a32820');
    line(c, [18, -10, 24, -44], '#8a5a34', 3); c.beginPath(); c.arc(25, -50, 7, 0, 7); c.strokeStyle = '#b6bdbb'; c.lineWidth = 2; c.stroke(); for (let i = -4; i < 6; i += 4) { line(c, [21 + i * 0.4, -54 + i * 0.6, 30, -47], '#e4e9e6', 0.9); } oval(c, 17, -24, 4, 4, '#f0b98c');
  },
  teacup(c) {
    shadow(c, 0, 4, 34, 10);
    oval(c, 0, -1, 35, 9, '#e8e3f2'); oval(c, 0, -3, 30, 6.6, '#c9bfe0');
    c.beginPath(); c.arc(28, -24, 10, 0, 7); c.strokeStyle = '#f7f3ff'; c.lineWidth = 5; c.stroke();
    c.beginPath(); c.moveTo(-28, -38); c.quadraticCurveTo(-26, -4, -10, -3); c.lineTo(10, -3); c.quadraticCurveTo(26, -4, 28, -38); c.closePath(); c.fillStyle = '#f7f3ff'; c.fill();
    oval(c, 0, -38, 28, 9, '#ddd4ee'); oval(c, 0, -37, 25, 7, '#b5652e'); oval(c, -5, -38.6, 14, 3, '#d98a4a');
    for (const [x, y] of [[-15, -20], [0, -16], [15, -20]]) { for (let a = 0; a < 5; a++) oval(c, x + Math.cos(a * 1.257) * 3.4, y + Math.sin(a * 1.257) * 3.4, 2.4, 2.4, '#ff8fc0'); oval(c, x, y, 2, 2, '#ffe58a'); }
    line(c, [12, -38, 22, -58], '#d5d9d6', 3.4); oval(c, 23, -60, 4, 5.4, '#e9edea', 0.4); curve(c, [-10, -44, -4, -56, -10, -68], 'rgba(255,255,255,.75)', 3); curve(c, [-1, -46, 5, -58, 0, -70], 'rgba(255,255,255,.6)', 2.6);
  },
  ball(c) {
    // Discokugel, vom Dampfer gefallen
    shadow(c, 0, 4, 30, 9);
    oval(c, 0, -27, 30, 30, '#8b93c9'); c.save(); c.beginPath(); c.arc(0, -27, 30, 0, 7); c.clip();
    const tones = ['#c8d2ff', '#8df5e6', '#ffb3ea', '#7b83c0', '#eef2ff', '#5d64a4'];
    for (let r = 0; r < 9; r++) { const y = -57 + r * 7, half = Math.sqrt(Math.max(0, 900 - (y + 3 + 27) ** 2)), n = 8; for (let i = 0; i < n; i++) { const a = -Math.PI / 2 + (i / n) * Math.PI, b = a + Math.PI / n; box(c, Math.sin(a) * half + 0.5, y, Math.max(0.5, (Math.sin(b) - Math.sin(a)) * half - 1), 6, 0.6, tones[(i * 5 + r * 3 + (i * r) % 4) % 6]); } }
    c.restore();
    box(c, -5, -61, 10, 6, 2, '#b6bdbb'); c.beginPath(); c.arc(0, -64, 4, 0, 7); c.strokeStyle = '#dfe5e6'; c.lineWidth = 2; c.stroke();
    for (const [x, y, s] of [[-13, -44, 7], [14, -34, 5]]) { line(c, [x - s, y, x + s, y], '#fff', 1.6); line(c, [x, y - s, x, y + s], '#fff', 1.6); }
  },
  loo(c) {
    shadow(c, 2, 3, 22, 7);
    box(c, -19, -54, 38, 57, 1, '#b57ad0'); for (let x = -12; x < 19; x += 7.6) line(c, [x, -54, x, 3], '#8d55a8', 1.4); box(c, 11, -54, 8, 57, 1, '#8d55a8');
    poly(c, [-26, -52, 0, -74, 26, -52], '#4f3a78'); poly(c, [0, -74, 26, -52, 14, -52], '#382858');
    box(c, -12, -46, 24, 48, 1.5, '#d9b0ea'); c.beginPath(); c.moveTo(0, -31); c.bezierCurveTo(-9, -37, -6, -43, 0, -39); c.bezierCurveTo(6, -43, 9, -37, 0, -31); c.fillStyle = '#2b1c40'; c.fill();
    oval(c, 8, -20, 1.8, 1.8, '#ffd66e'); box(c, -9, -26, 14, 6, 1, '#fff3d6'); word(c, 'BESETZT', -2, -21.6, 3.4, '#c2352b');
  },
  stop(c) {
    // Bushaltestelle
    shadow(c, 2, 3, 30, 8);
    for (const x of [-28, 14]) line(c, [x, 3, x, -48], '#8d97a5', 3); poly(c, [-28, -44, 14, -44, 14, -10, -28, -10], 'rgba(170,226,240,.65)'); poly(c, [-22, -44, -10, -44, -22, -16], 'rgba(255,255,255,.6)');
    box(c, -33, -53, 52, 7, 2.5, '#4c5f8a'); box(c, -24, -13, 34, 5, 2, '#d9a45c'); for (const x of [-20, 6]) line(c, [x, -8, x, 3], '#6b4528', 2.6);
    line(c, [28, 3, 28, -64], '#b6bdbb', 3); oval(c, 28, -66, 10, 10, '#ffd66e'); oval(c, 28, -66, 8, 8, '#2f9a5a'); word(c, 'H', 28, -61.6, 12, '#ffd66e');
    box(c, 22, -48, 12, 15, 1, '#fff3d6'); word(c, 'NIE', 28, -38, 6, '#c2352b');
  },
};
export const sightSprite = (id: SightId): Sprite => sprite(`sight-${id}`, 100, 100, 50, 86, DRAW[id], true);

/** Kleine Kamera über allem, was noch nicht fotografiert ist. */
export const cameraSprite = (): Sprite => sprite('camera', 32, 28, 16, 14, (c) => {
  box(c, -12, -7, 24, 16, 3.5, '#fff3d6'); box(c, -5, -11, 10, 6, 2, '#fff3d6'); box(c, -12, -2, 24, 3, 0, '#e4573d');
  oval(c, 0, 1.4, 6, 6, '#2b3238'); oval(c, 0, 1.4, 4, 4, '#5fc4d8'); oval(c, -1.4, 0, 1.4, 1.4, '#fff'); oval(c, 8.6, -4.4, 1.4, 1.2, '#e4573d');
});
