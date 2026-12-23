import plan from './bilder.json';
import { PLANET_IDS } from './daten';
import type { PlanetId, Typ, Ware } from './daten';
import type { Belag } from './boden';
import type { Stift } from './figuren';

/** Vorgerenderte 3D-Bilder (siehe render/). Solange oder falls sie fehlen, zeichnet das Spiel seine einfachen Figuren. */

/** Lage im Bogen (x, y, breit, hoch), Ecke in Feldern relativ zum Gebäude, Bildpunkte je Feld. */
type Fleck = [number, number, number, number, number, number, number];
interface Hausplan { g: number; /** Tag, Nachtlicht, fünf Schatten, dann die Bewegung. */ r: Fleck[]; dauer?: number }
const HAUS = plan.haus as unknown as Record<string, Hausplan>, NATUR = plan.natur as unknown as Record<string, Record<string, Fleck>>;
const VORN = 7;

/** Bogen in voller, halber und viertel Größe: verkleinert flimmert sonst jedes Bild. */
const boegen = new Map<string, (HTMLImageElement | HTMLCanvasElement)[]>();
/** Zählt mit, wie viele Bögen da sind: von 0 bis 1. */
export let geladen = 0;

function lade(name: string): Promise<void> {
  return new Promise((fertig) => {
    const b = new Image();
    b.onload = () => {
      const stufen: (HTMLImageElement | HTMLCanvasElement)[] = [b];
      for (let k = 0; k < 2; k++) {
        const v = stufen[k], c = document.createElement('canvas');
        c.width = Math.ceil(b.naturalWidth / 2 ** (k + 1)); c.height = Math.ceil(b.naturalHeight / 2 ** (k + 1));
        const x = c.getContext('2d')!;
        x.imageSmoothingQuality = 'high';
        x.drawImage(v, 0, 0, b.naturalWidth / 2 ** (k + 1), b.naturalHeight / 2 ** (k + 1));
        stufen.push(c);
      }
      boegen.set(name, stufen);
      fertig();
    };
    b.onerror = () => fertig();
    b.src = `bilder/${name}.webp`;
  });
}

/** Lädt alle Bögen; Fehlendes wird später gezeichnet statt gezeigt. */
export async function ladeBilder(schritt: (anteil: number) => void): Promise<void> {
  const namen = [...Object.keys(HAUS), ...Object.keys(NATUR), 'tor', 'schiff', 'strudel', 'all', ...PLANET_IDS.map((id) => `planet_${id}`)];
  let n = 0;
  await Promise.all(namen.map((name) => lade(name).then(() => { geladen = ++n / namen.length; schritt(geladen); })));
}

/** Bildpunkte, die ein Feld auf dieser Leinwand gerade misst. */
const dichte = (x: Stift) => { const m = x.getTransform(); return Math.hypot(m.a, m.b); };

function male(x: Stift, name: string, f: Fleck, je: number, a = 0, b = 0, z = 1) {
  const s = boegen.get(name)!, n = f[6] / (je * z), k = n >= 3 ? 2 : n >= 1.5 ? 1 : 0, t = 2 ** k;
  x.drawImage(s[k], f[0] / t, f[1] / t, f[2] / t, f[3] / t, a + f[4] * z, b + f[5] * z, (f[2] / f[6]) * z, (f[3] / f[6]) * z);
}

const STICH = ['', '#eefaff', '#fff4ee', '#f1fff6'], kugeln = new Map<string, HTMLCanvasElement>();
/** Planet von außen mit Anschnitt, er füllt 81 % des Bilds. Jedes Sonnensystem hat seinen eigenen Farbstich. */
export function planetBild(id: PlanetId, system = 1): HTMLImageElement | HTMLCanvasElement | null {
  const b = boegen.get(`planet_${id}`)?.[0] as HTMLImageElement | undefined, n = (system - 1) % 4;
  if (!b || !n) return b ?? null;
  const da = kugeln.get(id + n);
  if (da) return da;
  const c = Object.assign(document.createElement('canvas'), { width: b.naturalWidth, height: b.naturalHeight }), x = c.getContext('2d')!;
  x.drawImage(b, 0, 0);
  x.globalCompositeOperation = 'multiply'; x.fillStyle = STICH[n]; x.fillRect(0, 0, c.width, c.height);
  x.globalCompositeOperation = 'destination-in'; x.drawImage(b, 0, 0);
  kugeln.set(id + n, c);
  return c;
}

export const hatHaus = (name: string): boolean => name in HAUS && boegen.has(name);

/** Gebäude bei Tag, mit Bewegung zum Zeitpunkt t. */
export function maleHaus(x: Stift, name: string, t: number, je = dichte(x)) {
  const h = HAUS[name], n = h.r.length - VORN, takt = Math.floor(((t || 0) / h.dauer!) * n);
  male(x, name, h.r[0], je);
  if (n > 0) male(x, name, h.r[VORN + (((takt % n) + n) % n)], je);
}
/** Nur das, was bei Nacht leuchtet; gedacht für die Mischart „lighter“. */
export const maleNachtlicht = (x: Stift, name: string, je = dichte(x)) => male(x, name, HAUS[name].r[1], je);

/** Schattenwurf, überblendet zwischen den fünf gerenderten Sonnenständen von -1.4 bis 1.4. */
export function maleSchatten(x: Stift, name: string, sonne: number, je = dichte(x)) {
  const h = HAUS[name], q = Math.min(3.999, Math.max(0, (sonne + 1.4) / 0.7)), k = Math.floor(q), rest = q - k, a = x.globalAlpha;
  x.globalAlpha = a * (1 - rest); if (rest < 0.98) male(x, name, h.r[2 + k], je);
  x.globalAlpha = a * rest; if (rest > 0.02) male(x, name, h.r[3 + k], je);
  x.globalAlpha = a;
}

const hatNatur = (art: string, name: string) => boegen.has(art) && name in (NATUR[art] ?? {});
export const hatErze = (): boolean => boegen.has('erze');
export function maleErz(x: Stift, id: PlanetId, art: 'erz' | 'roh' | 'eigen', form: number, a: number, b: number, je = dichte(x), z = 1) {
  male(x, 'erze', NATUR.erze[`erz_${id}_${art}_${form}`] ?? NATUR.erze[`erz_${id}_${art}_0`], je, a, b, z);
}

export const DEKO_ARTEN = 6, DEKO_FORMEN = 3;
export const hatDeko = (): boolean => boegen.has('deko');
export function maleDeko(x: Stift, id: PlanetId, art: number, form: number, a: number, b: number, z: number, je = dichte(x)) {
  male(x, 'deko', NATUR.deko[`deko_${id}_${art}_${form}`] ?? NATUR.deko['deko_eis_0_0'], je, a, b, z);
}

/** Zeichnet eine Ware mittig auf (a, b); falsch, wenn es kein Bild gibt. */
export function maleWare3d(x: Stift, ware: Ware | 'probe1' | 'probe2' | 'probe3', a: number, b: number, form: number, id: PlanetId, z: number, je = dichte(x)): boolean {
  const roh = ware === 'eis' ? 'eigen' : ware === 'erz' || ware === 'roh' ? ware : '';
  const n = `w_${roh ? `${roh}_${id}_${form}` : ware === 'barren' || ware === 'stoff' ? `${ware}_${id}` : ware}`;
  if (!hatNatur('waren', n)) return false;
  male(x, 'waren', NATUR.waren[n], je, a - 0.5 * z, b - 0.43 * z, z);
  return true;
}

export const hatBand = (): boolean => boegen.has('baender');
/** maske: Bit i steht für einen Zulauf von Seite (r + 1 + i). */
export function maleBand3d(x: Stift, r: number, maske: number, bild: number, je = dichte(x)) {
  const n = 128 / je, k = n >= 3 ? 2 : n >= 1.5 ? 1 : 0, t = 2 ** k;
  x.drawImage(boegen.get('baender')![k], (bild * 136 + 4) / t, ((r * 7 + maske - 1) * 136 + 4) / t, 128 / t, 128 / t, 0, 0, 1, 1);
}
export function maleTunnel3d(x: Stift, r: number, aus: boolean): boolean {
  const n = `tunnel_${r}_${aus ? 1 : 0}`;
  if (!hatNatur('tunnel', n)) return false;
  male(x, 'tunnel', NATUR.tunnel[n], dichte(x));
  return true;
}
/** Nimmt aus einem Einzelbild die Größe, die zur Zielbreite in Bildpunkten passt. */
const einzeln = (x: Stift, name: string, breit: number, w: number) => { const n = w / (breit * dichte(x)); return boegen.get(name)![n >= 3 ? 2 : n >= 1.5 ? 1 : 0]; };
/** Sternentor um (0, 0) mit Radius R: die ersten n Abschnitte fertig, der Rest als Gerüst. */
export function maleTor3d(x: Stift, R: number, n: number, abschnitte: number, t: number): boolean {
  if (!boegen.has('tor')) return false;
  if (n >= abschnitte && boegen.has('strudel')) {
    const v = 1.86 * R;
    for (const [dreh, kraft] of [[t * 0.5, 1], [t * 0.23 + 2, 0.5]]) { x.save(); x.rotate(dreh); x.globalAlpha = kraft; x.drawImage(einzeln(x, 'strudel', v, 512), -v / 2, -v / 2, v, v); x.restore(); }
  }
  const g = 2.6 * R, b = einzeln(x, 'tor', g, 832), h = b.height;
  for (const da of [false, true]) {
    if (da ? !n : n >= abschnitte) continue;
    const a = -Math.PI / 2 + (n / abschnitte) * Math.PI * 2, s = -Math.PI / 2;
    x.save(); x.beginPath(); x.moveTo(0, 0);
    if (da) x.arc(0, 0, g, s, a); else x.arc(0, 0, g, a, s + Math.PI * 2);
    x.clip();
    x.drawImage(b, da ? h : 0, 0, h, h, -g / 2, -g / 2, g, g);
    x.restore();
  }
  return true;
}
/** Raumschiff von oben, Nase nach -y, Länge etwa l. */
export function maleSchiff3d(x: Stift, l: number): boolean {
  if (!boegen.has('schiff')) return false;
  const g = l * 1.3;
  x.drawImage(einzeln(x, 'schiff', g, 256), -g / 2, -g / 2, g, g);
  return true;
}
export type Hausname = Exclude<Typ, 'band'> | 'station_aus' | 'frachter_schiff' | 'rampe_schiff' | 'drohne';

/** Passt ein Gebäude mittig in ein Rechteck ein, etwa für Knöpfe. */
export function maleSymbol(x: Stift, name: string, a: number, b: number, breit: number, hoch: number, t = 0.6, hoechstens = Infinity) {
  // Drehende Teile ragen oft über den Sockel hinaus und müssen mit ins Bild.
  const r = HAUS[name].r, f = r.length > VORN ? [r[0], ...r.slice(VORN)] : [r[0]];
  const l = Math.min(...f.map((q) => q[4])), o = Math.min(...f.map((q) => q[5]));
  const w = Math.max(...f.map((q) => q[4] + q[2] / q[6])) - l, h = Math.max(...f.map((q) => q[5] + q[3] / q[6])) - o;
  const z = Math.min(breit / w, hoch / h, hoechstens);
  x.save();
  x.translate(a + (breit - w * z) / 2 - l * z, b + (hoch - h * z) / 2 - o * z);
  x.scale(z, z);
  maleHaus(x, name, t);
  x.restore();
}

const BELAG_ERSATZ: Record<Belag, [string, string]> = { stahl: ['#6d6674', '#4c4552'], beton: ['#b9b0ad', '#948a89'], warnung: ['#eda523', '#2a2130'] };
/** Ein Feld Bodenbelag auf (a, b). Vier Formen wechseln sich ab, damit nichts kachelt. */
export function maleBelag(x: Stift, art: Belag, a: number, b: number) {
  const n = `boden_${art}_${(a * 7 + b * 5 + ((a * b) % 3)) & 3}`;
  if (hatNatur('boden', n)) { male(x, 'boden', NATUR.boden[n], dichte(x), a, b); return; }
  const [hell, dunkel] = BELAG_ERSATZ[art];
  x.fillStyle = dunkel; x.fillRect(a, b, 1, 1);
  x.fillStyle = hell; x.fillRect(a + 0.03, b + 0.03, 0.94, 0.94);
}

/** Nur die Glut des Kraters, nach der Nacht gezeichnet, damit sie im Dunkeln leuchtet. */
export function maleKraterglut(x: Stift, a: number, b: number, heiss: number) {
  if (heiss < 0.01 || !hatNatur('meteor', 'meteor_1')) return;
  x.save();
  x.globalCompositeOperation = 'lighter';
  x.globalAlpha *= heiss;
  male(x, 'meteor', NATUR.meteor.meteor_1, dichte(x), a - 1.2, b - 1.2, 0.8);
  x.restore();
}

/** Einschlagkrater, Mitte bei (a, b); heiss von 0 bis 1 blendet die Glut ein. */
export function maleKrater(x: Stift, a: number, b: number, heiss: number): boolean {
  if (!hatNatur('meteor', 'meteor_1')) return false;
  const z = 0.8, alt = x.globalAlpha;
  male(x, 'meteor', NATUR.meteor.meteor_0, dichte(x), a - 1.5 * z, b - 1.5 * z, z);
  x.globalAlpha = alt * heiss;
  if (heiss > 0.01) male(x, 'meteor', NATUR.meteor.meteor_1, dichte(x), a - 1.5 * z, b - 1.5 * z, z);
  x.globalAlpha = alt;
  return true;
}

export const hatRoboter = (): boolean => boegen.has('rover') && 'rover_00' in (NATUR.rover ?? {});
/** Wartungsroboter mittig auf (a, b), in 16 Richtungen gerendert. */
export function maleRoboter(x: Stift, winkel: number, a: number, b: number) {
  const n = ((Math.round((winkel / (Math.PI * 2)) * 16) % 16) + 16) % 16;
  male(x, 'rover', NATUR.rover[`rover_${String(n).padStart(2, '0')}`], dichte(x), a - 0.5, b - 0.5);
}
