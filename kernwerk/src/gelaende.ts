import { PLANETEN, PLANET_IDS } from './daten';
import type { PlanetId } from './daten';
import { BACKEN, FLAECHE, KUGEL, NEIGUNG, MULDEN, SCHNITT, ZEIGEN } from './glsl';
import { BREITE, HOEHE, RAND_X, RAND_Y } from './karte';
import type { Karte } from './karte';

/** Bildpunkte je Feld im gebackenen Boden und Stützstellen je Feld für den Flusslauf. */
const FEINHEIT = 4;
/** Karte samt der Landschaft drumherum. */
const GANZ_X = BREITE + 2 * RAND_X, GANZ_Y = HOEHE + 2 * RAND_Y;

/** Ohne Grafikkarte wäre der bewegte Boden zu langsam; dann wird er nur einmal gemalt und steht still. ?gl=1 erzwingt die Bewegung zum Testen. */
const ERZWUNGEN = new URLSearchParams(location.search).has('gl');

type Werte = Record<string, number | number[]>;

/** Eine Leinwand mit WebGL 2 und die Handgriffe dafür. */
class Schattierer {
  readonly c = document.createElement('canvas');
  readonly gl: WebGL2RenderingContext;
  verloren = false;
  /** WebGL läuft, aber auf dem Prozessor. */
  readonly langsam: boolean;
  private readonly programme = new Map<string, WebGLProgram>();

  constructor(durchsichtig: boolean) {
    const gl = this.c.getContext('webgl2', { alpha: durchsichtig, premultipliedAlpha: true, antialias: false, depth: false });
    if (!gl) throw new Error('kein WebGL 2');
    // Manche Browser rechnen WebGL auf dem Prozessor, ohne es zu melden.
    const info = gl.getExtension('WEBGL_debug_renderer_info');
    this.langsam = !ERZWUNGEN && !!info && /swiftshader|llvmpipe|basic render|software/i.test(String(gl.getParameter(info.UNMASKED_RENDERER_WEBGL)));
    this.gl = gl;
    this.c.addEventListener('webglcontextlost', () => { this.verloren = true; verluste++; });
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
    gl.enableVertexAttribArray(0);
    gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
  }

  /** Je Planet ein eigenes Programm: So übersetzt der Browser nur, was gerade gebraucht wird. */
  programm(text: string, planet = 0): WebGLProgram {
    const da = this.programme.get(planet + text);
    if (da) return da;
    const { gl } = this, p = gl.createProgram();
    for (const [art, t] of [[gl.VERTEX_SHADER, FLAECHE], [gl.FRAGMENT_SHADER, text.replace('= PLANET;', `= ${planet};`)]] as const) {
      const s = gl.createShader(art)!;
      gl.shaderSource(s, t);
      gl.compileShader(s);
      if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s) ?? 'Schattierer');
      gl.attachShader(p, s);
    }
    gl.bindAttribLocation(p, 0, 'a');
    gl.linkProgram(p);
    if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(p) ?? 'Programm');
    this.programme.set(planet + text, p);
    return p;
  }

  male(p: WebGLProgram, werte: Werte, ganz: Record<string, number>, b: number, h: number, streifen = 1) {
    const { gl } = this;
    gl.useProgram(p);
    gl.viewport(0, 0, b, h);
    for (const [k, v] of Object.entries(werte)) {
      const wo = gl.getUniformLocation(p, k);
      if (typeof v === 'number') gl.uniform1f(wo, v);
      else if (v.length === 2) gl.uniform2fv(wo, v);
      else if (v.length === 4) gl.uniform4fv(wo, v);
      else gl.uniform3fv(wo, v);
    }
    for (const [k, v] of Object.entries(ganz)) gl.uniform1i(gl.getUniformLocation(p, k), v);
    if (streifen === 1) { gl.drawArrays(gl.TRIANGLES, 0, 3); return; }
    // Große Flächen in Streifen, sonst hält der Grafiktreiber die lange Rechnung für einen Absturz.
    gl.enable(gl.SCISSOR_TEST);
    for (let i = 0; i < streifen; i++) { const o = Math.floor((h * i) / streifen); gl.scissor(0, o, b, Math.floor((h * (i + 1)) / streifen) - o); gl.drawArrays(gl.TRIANGLES, 0, 3); gl.flush(); }
    gl.disable(gl.SCISSOR_TEST);
  }

  textur(platz: number, b: number, h: number, stufen: boolean): WebGLTexture {
    const { gl } = this, t = gl.createTexture();
    gl.activeTexture(gl.TEXTURE0 + platz);
    gl.bindTexture(gl.TEXTURE_2D, t);
    gl.texStorage2D(gl.TEXTURE_2D, stufen ? 5 : 1, stufen ? gl.RGBA8 : gl.RGBA16F, b, h);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, stufen ? gl.LINEAR_MIPMAP_LINEAR : gl.LINEAR);
    for (const k of [gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T]) gl.texParameteri(gl.TEXTURE_2D, k, gl.CLAMP_TO_EDGE);
    return t;
  }
}

const farbe = (h: string): number[] => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16) / 255);
/** Hinter jedem Sternentor hat das Licht einen anderen Stich. */
const ton = (system: number): number[] => [[1, 1, 1], [0.93, 0.98, 1.08], [1.08, 0.97, 0.94], [0.95, 1.06, 0.97]][(system - 1) % 4];

/** Je Stützstelle: Abstand zum Fluss, Weg entlang des Flusses, Lage quer dazu, Erz. */
function flussfeld(k: Karte): Float32Array {
  const b = GANZ_X * FEINHEIT, h = GANZ_Y * FEINHEIT, a = new Float32Array(b * h * 4);
  for (let j = 0; j < h; j++) for (let i = 0; i < b; i++) {
    const x = (i + 0.5) / FEINHEIT - RAND_X, y = (j + 0.5) / FEINHEIT - RAND_Y, o = (j * b + i) * 4;
    let d = Infinity;
    for (const w of k.lauf) {
      let s = 0;
      for (let n = 0; n < w.length - 1; n++) {
        const [ax, ay] = w[n], dx = w[n + 1][0] - ax, dy = w[n + 1][1] - ay, l = Math.hypot(dx, dy) || 1;
        const t = Math.min(1, Math.max(0, ((x - ax) * dx + (y - ay) * dy) / (l * l))), q = Math.hypot(x - ax - t * dx, y - ay - t * dy);
        if (q < d) { d = q; a[o] = q; a[o + 1] = s + t * l; a[o + 2] = q * Math.sign((x - ax) * dy - (y - ay) * dx || 1); }
        s += l;
      }
    }
    a[o + 3] = k.erz(Math.floor(x), Math.floor(y)) ? 1 : 0;
  }
  return a;
}

export interface Blickfeld { x: number; y: number; jeFeld: number; breite: number; hoehe: number }

/** Der Boden eines Planeten: einmal gebacken, danach jedes Bild mit Sonne und Fluss neu beleuchtet. */
export class Gelaende {
  private static s: Schattierer | null | undefined;
  private static geladen: { karte: Karte; texturen: WebGLTexture[] } | null = null;

  private static zuLangsam = false;
  /** Für diese Sitzung nur noch ein Standbild, weil der Rechner nicht mitkommt. */
  static halteAn() { if (!ERZWUNGEN) Gelaende.zuLangsam = true; }
  static get still(): boolean { return Gelaende.zuLangsam || !!Gelaende.s?.langsam; }
  /** Bildpunkte je Feld. Langsame Rechner bekommen weniger, damit der Planet zügig lädt. */
  private static get dichte(): number { return Gelaende.still ? 40 : 56; }
  /** null, wenn der Browser kein WebGL 2 kann. Dann malt bilder.ts den Boden einfacher. */
  static lade(k: Karte): Gelaende | null {
    if (Gelaende.s === undefined || Gelaende.s?.verloren) {
      Gelaende.geladen = null;
      try {
        Gelaende.s = verluste > 1 ? null : new Schattierer(false);
      } catch (e) { console.warn(e); Gelaende.s = null; }
    }
    try { return Gelaende.s && new Gelaende(k); } catch (e) { console.warn(e); return (Gelaende.s = null); }
  }

  private readonly planet: number;
  private constructor(private readonly k: Karte) { this.planet = PLANET_IDS.indexOf(k.id); this.backe(); }
  get ok(): boolean { return !!Gelaende.s && !Gelaende.s.verloren; }

  private backe() {
    const s = Gelaende.s!, { gl } = s, D = Gelaende.dichte, B = GANZ_X * D, H = GANZ_Y * D, { k } = this;
    for (const t of Gelaende.geladen?.texturen ?? []) gl.deleteTexture(t);
    const t = [s.textur(0, B, H, true), s.textur(1, B, H, true), s.textur(3, B, H, true)], ziel = gl.createFramebuffer();
    gl.bindFramebuffer(gl.FRAMEBUFFER, ziel);
    [t[0], t[2]].forEach((x, i) => gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0 + i, gl.TEXTURE_2D, x, 0));
    gl.drawBuffers([gl.COLOR_ATTACHMENT0, gl.COLOR_ATTACHMENT1]);
    s.male(s.programm(BACKEN, this.planet), { uKarte: [GANZ_X, GANZ_Y], uRand: [RAND_X, RAND_Y], uGroesse: [B, H], uSaat: this.planet + k.system * 5 }, {}, B, H, 8);
    gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, t[1], 0);
    gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT1, gl.TEXTURE_2D, null, 0);
    gl.drawBuffers([gl.COLOR_ATTACHMENT0]);
    s.male(s.programm(NEIGUNG), { uDichte: D }, { uForm: 3 }, B, H, 8);
    gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, t[0], 0);
    gl.colorMask(false, false, false, true);
    s.male(s.programm(MULDEN), {}, { uForm: 3 }, B, H, 8);
    gl.colorMask(true, true, true, true);
    gl.bindFramebuffer(gl.FRAMEBUFFER, null);
    gl.deleteFramebuffer(ziel);
    gl.deleteTexture(t.pop()!);
    t.forEach((_, i) => { gl.activeTexture(gl.TEXTURE0 + i); gl.generateMipmap(gl.TEXTURE_2D); });
    t.push(s.textur(2, GANZ_X * FEINHEIT, GANZ_Y * FEINHEIT, false));
    gl.texSubImage2D(gl.TEXTURE_2D, 0, 0, 0, GANZ_X * FEINHEIT, GANZ_Y * FEINHEIT, gl.RGBA, gl.FLOAT, flussfeld(k));
    Gelaende.geladen = { karte: k, texturen: t };
  }

  /** Die ganze Landschaft als stehendes Bild. */
  standbild(weite: number): HTMLCanvasElement {
    const D = Gelaende.dichte, breite = GANZ_X * D, hoehe = GANZ_Y * D, c = Object.assign(document.createElement('canvas'), { width: breite, height: hoehe });
    c.getContext('2d')!.drawImage(this.male({ x: BREITE / 2, y: HOEHE / 2, jeFeld: D, breite, hoehe }, 20, weite, 1, [-0.75, -0.62, 1.05]), 0, 0);
    return c;
  }

  /** Malt den sichtbaren Ausschnitt und gibt die Leinwand zurück. sonne zeigt vom Boden zur Sonne. */
  male(b: Blickfeld, zeit: number, weite: number, licht: number, sonne: [number, number, number]): HTMLCanvasElement {
    const s = Gelaende.s!;
    if (Gelaende.geladen?.karte !== this.k) this.backe();
    if (s.c.width !== b.breite || s.c.height !== b.hoehe) { s.c.width = b.breite; s.c.height = b.hoehe; }
    s.male(s.programm(ZEIGEN, this.planet), { uKarte: [GANZ_X, GANZ_Y], uRand: [RAND_X, RAND_Y], uKamera: [b.x, b.y], uSchirm: [b.breite, b.hoehe], uJeFeld: b.jeFeld, uZeit: zeit, uWeite: weite, uLicht: licht, uSonne: sonne, uTon: ton(this.k.system) },
      { uFarbe: 0, uForm: 1, uFeld: 2 }, b.breite, b.hoehe);
    return s.c;
  }
}

let kugeln: Schattierer | null | undefined;
/** So oft hat der Grafiktreiber aufgegeben. Beim zweiten Mal wird ohne WebGL gemalt, statt ihn immer wieder zu überlasten. */
let verluste = 0;

/** Der ganze Querschnitt oder (nur zum Vorabrendern) die Kugel mit Anschnitt. Der Planet füllt 81 % der Leinwand. null ohne WebGL 2. */
export function kugel(id: PlanetId, groesse: number, zeit: number, schnitt = false, system = 1): HTMLCanvasElement | null {
  if (kugeln === undefined || kugeln?.verloren) {
    try { kugeln = verluste > 1 ? null : new Schattierer(true); } catch (e) { console.warn(e); kugeln = null; }
  }
  // Ohne Grafikkarte nur Standbilder, keine Drehung.
  if (!kugeln || (zeit && (kugeln.langsam || Gelaende.still))) return null;
  try {
    const s = kugeln, planet = PLANET_IDS.indexOf(id), p = s.programm(schnitt ? SCHNITT : KUGEL, planet), d = PLANETEN[id], g = Math.round(groesse);
    if (s.c.width !== g) s.c.width = s.c.height = g;
    s.gl.clearColor(0, 0, 0, 0);
    s.gl.clear(s.gl.COLOR_BUFFER_BIT);
    s.gl.useProgram(p);
    s.gl.uniform3fv(s.gl.getUniformLocation(p, 'uSchicht'), d.schichten.flatMap(([, c]) => farbe(c)));
    s.male(p, { uSchirm: [g, g], uZeit: zeit, uDreh: zeit * 0.05, uSaat: planet + system, uSchnitt: schnitt ? 1 : 0, uRand: d.schichten.map(([, , r]) => r), uSchein: farbe(d.schein), uTon: ton(system) }, {}, g, g);
    return s.c;
  } catch (e) { console.warn(e); return (kugeln = null); }
}
