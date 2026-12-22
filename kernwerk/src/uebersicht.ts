import { PLANETEN } from './daten';
import type { Fabrik } from './fabrik';
import { BETON, PLANIERT } from './fabrik';
import { BREITE, HOEHE, NORD, feld } from './karte';

const NASS = { eis: [38, 108, 148], lava: [255, 122, 30], wueste: [148, 92, 44], salz: [198, 84, 128], pilz: [30, 52, 38], kristall: [38, 14, 70], sturm: [196, 206, 214], ruinen: [30, 118, 112] }, BERG = { eis: [120, 128, 142], lava: [92, 66, 70], wueste: [150, 88, 50], salz: [160, 122, 132], pilz: [66, 96, 60], kristall: [168, 140, 224], sturm: [50, 60, 68], ruinen: [104, 92, 78] };
const rgb = (h: string) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16));

/** Kleine Karte des ganzen Planeten: Gelände, Vorkommen, Gebäude, Funde, Nacht und der eigene Blick. */
export class Uebersicht {
  private readonly grund = document.createElement('canvas');
  private stand = '';
  constructor(private readonly c: HTMLCanvasElement) { this.grund.width = c.width = BREITE; this.grund.height = c.height = HOEHE; }

  male(f: Fabrik, blick: { x: number; y: number; d: number }): void {
    const x = this.c.getContext('2d')!, stand = `${f.ort} ${f.umbauStand} ${f.wegBreite.toFixed(2)}`;
    if (stand !== this.stand) { this.stand = stand; this.maleGrund(f); }
    x.globalAlpha = 1;
    x.drawImage(this.grund, 0, 0);
    // Nacht
    for (let i = 0; i < BREITE; i += 2) { const n = 1 - f.lichtBei(i); if (n > 0.02) { x.fillStyle = `rgba(12,6,30,${n * 0.62})`; x.fillRect(i, 0, 2, HOEHE); } }
    for (const g of f.gebaeude) { const s = g.typ === 'band' ? 1 : 2; x.fillStyle = g.typ === 'kapsel' ? '#ffffff' : g.typ === 'band' ? '#d9ccb6' : '#ff5a36'; x.fillRect(g.x, g.y - NORD, s, s); }
    const ring = (a: number, b: number, c: string) => { x.strokeStyle = c; x.lineWidth = 1.5; x.beginPath(); x.arc(a, b - NORD, 3, 0, 7); x.stroke(); };
    f.karte.wracks.forEach(([a, b], i) => { if (!f.geborgen.includes(i)) ring(a + 1, b + 1, '#7fe4ff'); });
    for (const m of f.meteore) ring(m.x + 0.5, m.y + 0.5, '#ffd25a');
    // Der sichtbare Ausschnitt, an der Naht zweimal
    const b = Math.min(BREITE, blick.d * 1.1), h = Math.min(HOEHE, blick.d * 0.75), mx = ((blick.x % BREITE) + BREITE) % BREITE;
    x.strokeStyle = '#ffffff'; x.lineWidth = 2;
    for (const o of [-BREITE, 0, BREITE]) x.strokeRect(mx - b / 2 + o, blick.y - NORD - h / 2, b, h);
  }
  private maleGrund(f: Fabrik): void {
    const x = this.grund.getContext('2d')!, d = x.createImageData(BREITE, HOEHE), p = PLANETEN[f.id], boden = { eis: [196, 220, 232], lava: [66, 48, 54], wueste: [217, 162, 88], salz: [234, 216, 220], pilz: [92, 138, 80], kristall: [122, 100, 180], sturm: [92, 106, 116], ruinen: [150, 134, 112] }[f.id], erz = (['erz', 'roh', 'eigen'] as const).map((k) => rgb(p.farben[k][0]));
    for (let y = NORD; y < NORD + HOEHE; y++) for (let a = 0; a < BREITE; a++) {
      const n = feld(a, y), u = f.umbau[n], e = f.karte.erz(a, y);
      const c = u === BETON ? [176, 172, 164] : u === PLANIERT ? [150, 140, 134] : f.berg(a, y) ? BERG[f.id] : f.gesperrt(a, y) ? NASS[f.id] : e ? erz[['erz', 'roh', 'eigen'].indexOf(e)] : boden;
      d.data.set([c[0], c[1], c[2], 255], n * 4);
    }
    x.putImageData(d, 0, 0);
  }
}
