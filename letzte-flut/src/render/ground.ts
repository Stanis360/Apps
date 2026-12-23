import { MAP } from '../logic/balance';
import { sinks, type IslandDef } from '../logic/islands';
import type { Island } from '../logic/island';
import { FN, type FineHeights } from './terrain';

/**
 * Boden, Wasser und Lava als Shader: Jeder Bildpunkt wird aus der Höhenkarte berechnet,
 * deshalb bleiben Ufer, Stufen und Körnung auch groß gezeigt scharf.
 */
const VERTEX = `#version 300 es
in vec2 a; uniform vec4 view; out vec2 p;
void main() { p = mix(view.xy, view.zw, vec2(a.x * .5 + .5, .5 - a.y * .5)); gl_Position = vec4(a, 0., 1.); }`;

const FRAGMENT = `#version 300 es
precision highp float;
in vec2 p; out vec4 color;
uniform sampler2D heights, noise;
uniform float time, sea, nextSea, lava, calm;
uniform vec3 sun;
uniform float ledges[5];
uniform vec3 steps;            // Höhen: Sand bis, Wiese bis, Wald bis
uniform vec3 sandA, sandB, grassA, grassB, forestA, forestB, rockA, rockB, cliff, shallow, deep;
uniform float emit;            // 1: nur das, was im Dunkeln selbst leuchtet
uniform float ember;           // glühende Risse, nur auf dem Vulkan

float H(vec2 q) { return texture(heights, q / ${MAP}.).r; }
vec4 N(vec2 q) { return texture(noise, q); }
float band(float a, float b, float x) { return smoothstep(a, b, x); }

/** Farbe des trockenen Bodens und seine Neigung für das Licht. */
vec3 ground(vec2 q, float h, vec2 slope, out vec3 glow) {
  glow = vec3(0.);
  // Gedreht, damit man das Raster des Rauschens nicht sieht.
  vec2 r = mat2(.8, .6, -.6, .8) * q, s = mat2(.28, .96, -.96, .28) * q;
  vec4 big = N(r * .021), mid = N(s * .083 + .37), fine = N(r * .31), grain = N(s * 1.37 + .11);
  float ragged = (mid.r - .5) * .55 + (fine.g - .5) * .5;
  vec2 bump = vec2(0.);

  // Sand: zwei Töne, vom Wind geriffelt, mit Körnung.
  float ripple = sin((q.x * .55 + q.y * 1.25) * 9. + mid.r * 13. + big.g * 9.);
  vec3 sand = mix(sandA, sandB, band(.3, .7, big.r * .6 + mid.g * .4));
  sand *= 1. + ripple * .022 * band(.35, .6, mid.b) + (grain.b - .5) * .16;
  sand *= 1. - .22 * band(.8, .86, N(q * .9 + .5).b);

  // Wiese: Flecken, darüber senkrecht gestreckte Halme.
  float blade = N(vec2(q.x * 1.05, q.y * .3)).b * .6 + N(vec2(q.x * 1.9 + .3, q.y * .55 + .7)).b * .4;
  float tuft = N(q * .23 + .8).g;
  vec3 grass = mix(grassA, grassB, clamp(big.g * .9 + (mid.r - .5) * .9 + .05, 0., 1.));
  grass *= .86 + blade * .3 + (tuft - .5) * .26;

  // Wald: dunkler, mit Laub und Moos.
  vec3 forest = mix(forestA, forestB, clamp(mid.g * 1.3 - .15, 0., 1.));
  forest *= .84 + blade * .22 + (fine.r - .5) * .2 + (grain.g - .5) * .16;
  forest = mix(forest, forest * vec3(1.35, 1.16, .72), band(.66, .74, N(q * .57 + .2).g) * .5);

  // Fels: Platten mit Fugen, jede etwas anders hell.
  vec2 bent = q + (mid.rg - .5) * 1.1;
  float joint = N(bent * .085).a, small = N(bent * .23 + .4).a;
  vec3 rock = mix(rockA, rockB, big.b * .35 + mid.r * .65);
  rock *= .84 + band(.0, .22, joint) * .2 + (grain.b - .5) * .13 + (fine.r - .5) * .2;
  rock *= 1. - mix(.22, .34, ember) * (1. - band(.02, .09, joint)) - .14 * (1. - band(.02, .1, small));

  float a = band(steps.x - .05, steps.x + .07, h + ragged * .62);
  float b = band(steps.y - .12, steps.y + .16, h + ragged * 1.1);
  float d = band(steps.z - .06, steps.z + .1, h + ragged * 1.3);
  vec3 col = mix(sand, grass, a);
  col *= 1. - .2 * a * (1. - band(.05, .4, h + ragged * .62 - steps.x));
  col = mix(col, forest, b);
  col = mix(col, rock, d);

  if (ember > 0.) {
    float hot = band(4.6, 8.6, h) * ember, pulse = .72 + .28 * sin(time * 1.3 + big.r * 20.);
    float crack = (1. - band(.0, .045, joint)) * band(.42, .62, N(q * .037 + .6).r);
    glow += vec3(1., .36, .1) * crack * hot * pulse * 1.15 + vec3(.5, .1, .02) * (1. - band(.0, .2, joint)) * band(.42, .62, N(q * .037 + .6).r) * hot * pulse * .5;
  }

  // Stufen an jeder künftigen Flutlinie: nach Süden sieht man die Wand, sonst nur die Kante.
  float steep = max(length(slope), .06), south = clamp(-slope.y / steep, 0., 1.);
  for (int i = 0; i < 5; i++) {
    float off = (h + (fine.g - .5) * .05 - ledges[i]) / steep;
    float tall = .07 + .3 * south;
    float face = band(-tall - .03, -tall, off) * (1. - band(-.02, .02, off));
    vec3 wall = cliff * (.62 + .5 * N(vec2(q.x * .8, q.y * .12)).b) * mix(.72, 1.12, clamp((off + tall) / tall, 0., 1.));
    col = mix(col, wall, face * .94);
    col *= 1. - .26 * (1. - band(0., .32, -off - tall)) * step(off, -tall);
    col *= 1. + .2 * band(-.01, .04, off) * (1. - band(.05, .15, off));
  }
  return col;
}

void main() {
  float h = H(p), e = .16;
  vec2 slope = vec2(H(p + vec2(e, 0.)) - H(p - vec2(e, 0.)), H(p + vec2(0., e)) - H(p - vec2(0., e))) / (2. * e);
  vec4 w1 = N(p * .045 + vec2(time * .011, time * .007)), w2 = N(p * .1 - vec2(time * .013, -time * .009) + .3);
  float swell = (w1.r + w2.g - 1.) * .32 + sin(time * .9 + w1.g * 9.) * .035 * calm;
  float depth = sea - h + swell * .35;
  vec3 col, glow, shine = vec3(0.);

  if (depth < 0.) {
    col = ground(p, h, slope, glow);
    float light = clamp(1. - dot(slope, sun.xy) * 1.05, .62, 1.22);
    col *= mix(vec3(.8, .84, 1.), vec3(1.05, 1.02, .94), band(.8, 1.15, light)) * mix(1., light, .8);
    // Nasser Sand, wo eben noch eine Welle war.
    float wet = 1. - band(.0, .2, -depth);
    col *= 1. - .34 * wet;
    float gap = (h - nextSea) / max(length(slope), .06);
    float dash = band(.36, .46, .5 + .5 * sin((p.x + p.y) * 3.3 + N(p * .05).r * 4.));
    float mark = (1. - band(.035, .07, abs(gap - .02))) * dash;
    col = mix(col, vec3(.93, 1., 1.), mark * (.78 + .14 * sin(time * 2.)));
  } else {
    vec2 bend = (w2.rg - .5) * min(depth, .7) * .55;
    vec2 q = p + bend;
    float hq = min(H(q), sea);
    vec3 bed = ground(q, hq, slope, glow);
    glow *= .2;
    float clear = exp(-depth * 1.15);
    // Lichtnetz auf dem Grund: zwei wandernde Zellmuster, nur wo es flach ist.
    float net = min(N(p * .105 + bend * .3 + time * .012).a, N(p * .128 - time * .015 + .5).a);
    float caustic = pow(1. - band(.0, .2, net), 2.) * exp(-depth * 1.25) * band(.05, .35, depth);
    vec3 water = mix(shallow, deep, 1. - exp(-depth * .62));
    col = mix(water, bed * mix(vec3(1.), shallow * 1.5, .62), clear * .8) + caustic * vec3(.13, .16, .12);
    // Wellen: weiche Hell-Dunkel-Felder und einzelne Glanzlichter.
    float chop = N(vec2(p.x * .07 + time * .008, p.y * .19 - time * .017)).g + N(vec2(p.x * .13 - time * .012, p.y * .31 + time * .01) + .4).r - 1.;
    col *= 1. + chop * .3 * band(.1, 1.2, depth);
    float spark = N(vec2(p.x * .24 + time * .01, p.y * .8 - time * .02)).b;
    float glint = band(.1, .34, chop) * band(.7, .8, spark) * band(.35, 1.4, depth);
    col += glint * vec3(.34, .4, .38);
    // Brandung: Schaumkante am Ufer und zwei Wellen, die darauf zulaufen, von Rauschen zerfressen.
    float lace = N(p * .33 + vec2(time * .02, -time * .014)).r * .55 + N(p * .85 - time * .03).b * .45;
    float edge = 1. - band(.05, .17, depth + (lace - .5) * .16);
    float run = fract(depth * .95 + time * .16 * calm + w1.b * .25);
    float surf = band(.8, .97, run) * (1. - band(.985, 1., run)) * (1. - band(.35, 1.15, depth)) * band(.38, .58, lace + .06);
    float foam = clamp(edge + surf * .85 * band(.12, .3, depth), 0., 1.);
    col = mix(col, vec3(.95, .99, .97), foam * .93);
    // Meeresleuchten: Wo nachts Wellen brechen, glimmt das Wasser blau, mal stärker, mal gar nicht.
    float bloom = band(.4, .66, N(p * .021 + time * .002).g) * .8 + .2;
    shine = vec3(.02, .46, .66) * (foam * foam * .8 + surf * .5 + edge * .25 + glint * .5) * bloom * (.7 + lace * .6);
  }

  if (h > lava - .3 && depth < 0.) {
    // Lava: helle Glut zwischen treibenden Krustenschollen.
    vec2 flow = p + (N(p * .05 + time * .006).rg - .5) * 2.4;
    float plate = N(flow * .075 + vec2(time * .004, 0.)).a, stir = N(flow * .11 - time * .01).r;
    float heat = clamp(1.15 - band(.0, .34, plate) * .95 + (stir - .5) * .9, 0., 1.);
    float rim = band(-.04, .1, h - lava + (N(p * .4).g - .5) * .16);
    vec3 melt = mix(vec3(.26, .07, .06), vec3(.93, .27, .06), band(.05, .55, heat));
    melt = mix(melt, vec3(1., .79, .3), band(.55, 1., heat));
    col = mix(col, vec3(.16, .08, .08), band(-.3, .0, h - lava) * .8);
    glow += vec3(.8, .22, .04) * band(-.3, .05, h - lava) * (1. - rim) * .55;
    col = mix(col, melt, rim);
    glow *= 1. - rim;
    shine = melt * rim * .8;
  }

  if (emit > .5) { color = vec4(shine + glow * 1.05, 1.); return; }

  // Wolkenschatten ziehen über Insel und Meer.
  float cloud = N(p * .011 + vec2(time * .0021, time * .0012)).r * .7 + N(p * .027 + vec2(time * .003, 0.)).g * .3;
  col *= 1. - .17 * band(.52, .66, cloud);
  // Helles läuft weich aus, statt auszubrennen.
  float peak = max(col.r, max(col.g, col.b));
  if (peak > .74) col *= (.74 + .26 * (1. - exp(-(peak - .74) * 2.6))) / peak;
  color = vec4(col + glow, 1.);
}`;

type Palette = Record<'sandA' | 'sandB' | 'grassA' | 'grassB' | 'forestA' | 'forestB' | 'rockA' | 'rockB' | 'cliff' | 'shallow' | 'deep', string> & { steps: [number, number, number]; ember: number };
const PALETTE: Record<IslandDef['look'], Palette> = {
  beach: {
    sandA: '#f1d9a2', sandB: '#e6c687', grassA: '#74ab4c', grassB: '#a3bf5a', forestA: '#4d8a48', forestB: '#6da24e', rockA: '#96958a', rockB: '#b9b4a0',
    cliff: '#a9804f', shallow: '#5fd0c0', deep: '#125d85', steps: [2, 4.55, 6.95], ember: 0,
  },
  jungle: {
    sandA: '#dcc08a', sandB: '#c9a870', grassA: '#4f8f45', grassB: '#7ba550', forestA: '#22603c', forestB: '#3b7a43', rockA: '#6d7a66', rockB: '#8f957c',
    cliff: '#7a5b3c', shallow: '#4fb89a', deep: '#0e5361', steps: [1.7, 3.95, 8.3], ember: 0,
  },
  glow: {
    sandA: '#cdbfd6', sandB: '#b3a3c4', grassA: '#2f7a78', grassB: '#58a08c', forestA: '#4d5a92', forestB: '#6877ad', rockA: '#5a5480', rockB: '#7d76a0',
    cliff: '#5b4a76', shallow: '#4fd6d0', deep: '#152f6a', steps: [1.8, 4.6, 8], ember: 0,
  },
  volcano: {
    sandA: '#6f6566', sandB: '#5a5154', grassA: '#6d6a48', grassB: '#8d8152', forestA: '#4e4145', forestB: '#5f5050', rockA: '#3f3239', rockB: '#55454a',
    cliff: '#4a383a', shallow: '#4c8f98', deep: '#16405e', steps: [2.05, 3.3, 4.7], ember: 1,
  },
};
const rgb = (hex: string) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255) as [number, number, number];

/** Kachelbares Rauschen: drei verschieden feine Wolkenmuster und im Alphakanal Zellfugen. */
function noiseTexture(): Uint8Array {
  const S = 512, out = new Uint8Array(S * S * 4);
  let s = 12345;
  const rnd = () => ((s = (Math.imul(s, 1664525) + 1013904223) | 0) >>> 0) / 4294967296;
  const layer = (cells: number, octaves: number) => {
    const sum = new Float32Array(S * S);
    let amp = 1, total = 0;
    for (let o = 0; o < octaves; o++, cells *= 2, amp *= 0.55) {
      const grid = Float32Array.from({ length: cells * cells }, rnd), k = cells / S;
      total += amp;
      for (let y = 0; y < S; y++) {
        const gy = y * k, iy = Math.floor(gy), ty = gy - iy, fy = ty * ty * (3 - 2 * ty), r0 = iy * cells, r1 = ((iy + 1) % cells) * cells;
        for (let x = 0; x < S; x++) {
          const gx = x * k, ix = Math.floor(gx), tx = gx - ix, fx = tx * tx * (3 - 2 * tx), jx = (ix + 1) % cells;
          sum[y * S + x] += amp * ((grid[r0 + ix] * (1 - fx) + grid[r0 + jx] * fx) * (1 - fy) + (grid[r1 + ix] * (1 - fx) + grid[r1 + jx] * fx) * fy);
        }
      }
    }
    let lo = Infinity, hi = -Infinity;
    for (const v of sum) { lo = Math.min(lo, v / total); hi = Math.max(hi, v / total); }
    return sum.map((v) => (v / total - lo) / (hi - lo));
  };
  const r = layer(5, 5), g = layer(7, 5), b = layer(64, 3);
  const C = 9, points = Array.from({ length: C * C }, () => [rnd(), rnd()]);
  for (let y = 0, i = 0; y < S; y++) for (let x = 0; x < S; x++, i++) {
    const gx = (x / S) * C, gy = (y / S) * C, ix = Math.floor(gx), iy = Math.floor(gy);
    let d1 = 9, d2 = 9;
    for (let oy = -1; oy <= 1; oy++) for (let ox = -1; ox <= 1; ox++) {
      const q = points[((iy + oy + C) % C) * C + ((ix + ox + C) % C)], d = Math.hypot(ix + ox + q[0] - gx, iy + oy + q[1] - gy);
      if (d < d1) { d2 = d1; d1 = d; } else if (d < d2) d2 = d;
    }
    out[i * 4] = r[i] * 255; out[i * 4 + 1] = g[i] * 255; out[i * 4 + 2] = b[i] * 255; out[i * 4 + 3] = Math.min(1, d2 - d1) * 255;
  }
  return out;
}

export interface GroundView { x0: number; y0: number; x1: number; y1: number }

export class Ground {
  readonly canvas = document.createElement('canvas');
  private at = new Map<string, WebGLUniformLocation | null>();
  private heights: WebGLTexture;
  private lava = 1e6;
  /** Anteil der vollen Auflösung. Sinkt auf langsamen Rechnern von selbst. */
  private scale = 1;
  private slow = 0;
  /** Selbst mit kleinster Auflösung zu langsam. */
  tooSlow = false;

  /** null, wenn es keine Grafikkarte gibt: Dann malt terrain.ts den Boden. force erzwingt den Shader für Tests. */
  static create(force: boolean): Ground | null {
    try {
      const canvas = document.createElement('canvas'), gl = canvas.getContext('webgl2', { alpha: false, antialias: false, powerPreference: 'high-performance', failIfMajorPerformanceCaveat: !force });
      if (!gl) return null;
      // Manche Browser melden eine nachgeahmte Grafikkarte nicht als langsam.
      const info = gl.getExtension('WEBGL_debug_renderer_info'), card = String(gl.getParameter(info ? info.UNMASKED_RENDERER_WEBGL : gl.RENDERER));
      if (!force && /swiftshader|llvmpipe|software|basic render/i.test(card)) return null;
      return new Ground(canvas, gl);
    } catch { return null; }
  }

  private constructor(canvas: HTMLCanvasElement, private gl: WebGL2RenderingContext) {
    this.canvas = canvas;
    const program = gl.createProgram()!;
    for (const [type, text] of [[gl.VERTEX_SHADER, VERTEX], [gl.FRAGMENT_SHADER, FRAGMENT]] as const) {
      const s = gl.createShader(type)!;
      gl.shaderSource(s, text);
      gl.compileShader(s);
      if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s) ?? 'Shader');
      gl.attachShader(program, s);
    }
    gl.linkProgram(program);
    if (!gl.getProgramParameter(program, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(program) ?? 'Programm');
    gl.useProgram(program);
    for (let i = 0; i < gl.getProgramParameter(program, gl.ACTIVE_UNIFORMS); i++) {
      const { name } = gl.getActiveUniform(program, i)!;
      this.at.set(name.replace('[0]', ''), gl.getUniformLocation(program, name));
    }
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
    const a = gl.getAttribLocation(program, 'a');
    gl.enableVertexAttribArray(a);
    gl.vertexAttribPointer(a, 2, gl.FLOAT, false, 0, 0);

    gl.activeTexture(gl.TEXTURE1);
    gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, 512, 512, 0, gl.RGBA, gl.UNSIGNED_BYTE, noiseTexture());
    gl.generateMipmap(gl.TEXTURE_2D);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
    this.heights = gl.createTexture();
    gl.activeTexture(gl.TEXTURE0);
    gl.bindTexture(gl.TEXTURE_2D, this.heights);
    for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
    gl.uniform1i(this.at.get('heights')!, 0);
    gl.uniform1i(this.at.get('noise')!, 1);
  }

  /** loop wiederholt die Karte nach rechts, für die Überfahrt. */
  load(island: Island, fine: FineHeights, loop = false) {
    const { gl } = this, p = PALETTE[island.def.look];
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, loop ? gl.REPEAT : gl.CLAMP_TO_EDGE);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.R16F, FN, FN, 0, gl.RED, gl.FLOAT, fine);
    for (const k of ['sandA', 'sandB', 'grassA', 'grassB', 'forestA', 'forestB', 'rockA', 'rockB', 'cliff', 'shallow', 'deep'] as const) gl.uniform3f(this.at.get(k) ?? null, ...rgb(p[k]));
    gl.uniform3f(this.at.get('steps') ?? null, ...p.steps);
    gl.uniform1f(this.at.get('ember') ?? null, p.ember);
    const ledges = island.def.seaLevels.slice(1, sinks(island.def) ? -1 : undefined);
    gl.uniform1fv(this.at.get('ledges') ?? null, Float32Array.from({ length: 5 }, (_, i) => ledges[i] ?? 99));
    this.lava = island.def.lava ?? 1e6;
  }

  /** Legt nach der Dunkelheit das Licht von Glut, Lava und Meeresleuchten darüber. Klein gerechnet, dadurch weich und billig. */
  shine(target: CanvasRenderingContext2D, power: number) {
    const { gl } = this, W = this.canvas.width, H = this.canvas.height, part = Math.min(1, Math.max(1 / 3, target.canvas.width / 4 / W)), w = Math.ceil(W * part), h = Math.ceil(H * part), emit = this.at.get('emit') ?? null;
    gl.viewport(0, 0, w, h);
    gl.uniform1f(emit, 1);
    gl.drawArrays(gl.TRIANGLES, 0, 3);
    gl.uniform1f(emit, 0);
    target.save();
    target.globalCompositeOperation = 'lighter';
    target.globalAlpha = power;
    target.drawImage(this.canvas, 0, H - h, w, h, 0, 0, target.canvas.width, target.canvas.height);
    target.restore();
  }

  /** dt ist die Zeit seit dem letzten Bild, sun die Richtung, aus der das Licht kommt. */
  draw(target: CanvasRenderingContext2D, view: GroundView, o: { sea: number; nextSea: number; time: number; sun: [number, number]; calm: boolean; dt: number }) {
    const { gl } = this, W = target.canvas.width, H = target.canvas.height;
    this.slow = o.dt > 0.03 ? this.slow + 1 : Math.max(0, this.slow - 2);
    if (this.slow > 45) {
      if (this.scale > 0.45) this.scale *= 0.75; else this.tooSlow = true;
      this.slow = 0;
    }
    const w = Math.max(1, Math.round(W * this.scale)), h = Math.max(1, Math.round(H * this.scale));
    if (this.canvas.width !== w || this.canvas.height !== h) { this.canvas.width = w; this.canvas.height = h; }
    gl.viewport(0, 0, w, h);
    const set = (k: string, v: number) => gl.uniform1f(this.at.get(k) ?? null, v);
    gl.uniform4f(this.at.get('view') ?? null, view.x0, view.y0, view.x1, view.y1);
    gl.uniform3f(this.at.get('sun') ?? null, o.sun[0], o.sun[1], 1);
    // Nach einer Stunde würden die Muster grob, deshalb läuft die Zeit im Kreis.
    set('time', o.time % 3600); set('sea', o.sea); set('nextSea', o.nextSea); set('lava', this.lava); set('calm', o.calm ? 0 : 1);
    gl.drawArrays(gl.TRIANGLES, 0, 3);
    target.imageSmoothingEnabled = true;
    target.drawImage(this.canvas, 0, 0, W, H);
  }
}
