/** Schattierer für Böden, Flüsse und Planetenkugeln. Ein Feld der Karte ist 1 lang. */

const RAUSCHEN = /* glsl */ `#version 300 es
precision highp float;
const int uPlanet = PLANET;
float zz(vec2 p){ p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
vec2 zz2(vec2 p){ float n = zz(p); return vec2(n, zz(p + n + 7.1)); }
float zz3(vec3 p){ p = fract(p * .3183099 + vec3(.71, .113, .419)); p *= 17.; return fract(p.x * p.y * p.z * (p.x + p.y + p.z)); }
float rau(vec2 p){
  vec2 i = floor(p), f = fract(p); f = f * f * f * (f * (f * 6. - 15.) + 10.);
  return mix(mix(zz(i), zz(i + vec2(1, 0)), f.x), mix(zz(i + vec2(0, 1)), zz(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p){ float s = 0., a = .5; for (int i = 0; i < 5; i++) { s += a * rau(p); p = mat2(1.6, 1.2, -1.2, 1.6) * p + 3.7; a *= .5; } return s / .97; }
float rau3(vec3 p){
  vec3 i = floor(p), f = fract(p); f = f * f * (3. - 2. * f);
  return mix(mix(mix(zz3(i), zz3(i + vec3(1,0,0)), f.x), mix(zz3(i + vec3(0,1,0)), zz3(i + vec3(1,1,0)), f.x), f.y),
             mix(mix(zz3(i + vec3(0,0,1)), zz3(i + vec3(1,0,1)), f.x), mix(zz3(i + vec3(0,1,1)), zz3(i + vec3(1,1,1)), f.x), f.y), f.z);
}
float fbm3(vec3 p){ float s = 0., a = .5; for (int i = 0; i < 6; i++) { s += a * rau3(p); p = p * 2.03 + 11.3; a *= .5; } return s / .98; }
/** Zellen: Abstand zum Rand, Zufallszahl der Zelle, Abstand zur Mitte. */
vec3 zellen(vec2 p){
  vec2 n = floor(p), f = fract(p), mg = vec2(0), mr = vec2(0); float md = 8.;
  for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
    vec2 g = vec2(i, j), r = g + .15 + .7 * zz2(n + g) - f; float d = dot(r, r);
    if (d < md) { md = d; mr = r; mg = g; }
  }
  float rand = 8.;
  for (int j = -2; j <= 2; j++) for (int i = -2; i <= 2; i++) {
    vec2 g = mg + vec2(i, j), r = g + .15 + .7 * zz2(n + g) - f;
    if (dot(mr - r, mr - r) > .00001) rand = min(rand, dot(.5 * (mr + r), normalize(r - mr)));
  }
  return vec3(rand, zz(n + mg + 3.3), sqrt(md));
}
vec3 hex(int c){ return vec3((c >> 16) & 255, (c >> 8) & 255, c & 255) / 255.; }
/** Glut von schwarzer Kruste bis Weißglut. */
vec3 glut(float t){
  vec3 c = mix(hex(0x24121a), hex(0x7d1c10), smoothstep(.05, .3, t));
  c = mix(c, hex(0xe2501b), smoothstep(.28, .5, t));
  c = mix(c, hex(0xff9a35), smoothstep(.48, .7, t));
  return mix(c, hex(0xffe9a0), smoothstep(.7, 1., t));
}
`;

export const FLAECHE = `#version 300 es
in vec2 a; void main(){ gl_Position = vec4(a, 0, 1); }`;

/** Einmal je Planet: Farbe, Neigung, Glitzern und Glut des Bodens. */
export const BACKEN = `${RAUSCHEN}
uniform vec2 uKarte, uRand, uGroesse; uniform float uSaat;
layout(location = 0) out vec4 oFarbe; layout(location = 1) out vec4 oForm;

void steine(vec2 p, float mass, float anteil, vec3 hell, vec3 dunkel, inout float h, inout vec3 c){
  vec2 q = p / mass, z = floor(q);
  for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
    vec2 n = z + vec2(i, j), w = zz2(n + uSaat + 31.);
    if (zz(n + uSaat + 5.) > anteil) continue;
    vec2 v = q - n - .2 - .6 * w; float r = .1 + .2 * w.x * w.y + .06 * w.x;
    v = mat2(cos(w.x * 6.), sin(w.x * 6.), -sin(w.x * 6.), cos(w.x * 6.)) * v; v.y *= 1.35;
    float d = length(v) + (rau(p * 5. / mass + w * 9.) - .5) * r * .55;
    c *= mix(.62, 1., smoothstep(r * .85, r * 1.45, d));
    float k = clamp(1. - d * d / (r * r), 0., 1.);
    if (k > 0.) {
      h += sqrt(k) * r * mass * 2.1;
      c = mix(c, mix(dunkel, hell, .35 + .65 * fbm(p * 6. / mass + w * 5.)), smoothstep(0., .12, k));
    }
  }
}

void boden(vec2 p, out float h, out vec3 c, out float glanz, out float heiss){
  vec2 s = p + uSaat * 13.7; glanz = 0.; heiss = 0.;
  float fein = fbm(s * 4.5);
  if (uPlanet == 0) {
    vec2 w = mat2(.96, .28, -.28, .96) * s;
    float wehe = fbm(s * .16), rippe = fbm(vec2(w.x * .3, w.y * 1.05) + fbm(s * .4) * 1.2);
    h = wehe * 1.6 + rippe * .55 + fein * .035;
    c = mix(hex(0x86b0c8), hex(0xcfe3ed), smoothstep(.25, .8, rippe * .65 + wehe * .45));
    c = mix(c, hex(0xeaf4f9), smoothstep(.58, .8, rippe) * .6);
    glanz = .55;
    float blank = smoothstep(.555, .63, fbm(s * .21 + 40.));
    vec3 z = zellen(s * .55 + fbm(s * .8) * .7), z2 = zellen(s * 1.7 + 9.);
    float riss = smoothstep(.035, .0, z.x) + .5 * smoothstep(.03, .0, z2.x) * step(.45, z2.y);
    vec3 eis = mix(hex(0x6ba6c3), hex(0x9ccadd), fbm(s * 1.1 + 5.) * .8 + z.y * .25);
    eis = mix(eis, hex(0xe6f7fc), riss * .5);
    c = mix(c, eis, blank * .75); h = mix(h, wehe * 1.2 + .1 - riss * .05, blank); glanz = mix(glanz, 1., blank);
    steine(p, 2.3, .2, hex(0xf2f8fb), hex(0x7d9fb3), h, c);
    steine(p, .8, .08, hex(0xc9d9e2), hex(0x6d8da1), h, c);
  } else if (uPlanet == 1) {
    vec2 q = s * .62 + (fbm(s * .7) - .5) * .9;
    vec3 z = zellen(q), z2 = zellen(s * 1.7 + (fbm(s * 2.) - .5) * .6);
    float platte = smoothstep(.0, .13, z.x), klein = smoothstep(.0, .09, z2.x);
    h = platte * .38 + z.y * .3 + klein * .1 * step(.4, z.y) + fein * .16 + fbm(s * 1.3) * .22;
    c = mix(hex(0x57404a), hex(0x86666b), z.y * .55 + fbm(s * .9) * .55);
    c = mix(c, hex(0x8d6a63), smoothstep(.6, .8, fbm(s * .3 + 8.)) * .5);
    c *= mix(.8, 1.08, fein); c *= mix(1., mix(.72, 1., klein), step(.4, z.y));
    c = mix(hex(0x2c1c22), c, platte);
    glanz = .12;
    heiss = (1. - smoothstep(.0, .05, z.x)) * smoothstep(.6, .74, fbm(s * .24 + 21.));
    steine(p, 1.9, .24, hex(0x83696c), hex(0x3a262d), h, c);
    steine(p, .7, .16, hex(0x6d5459), hex(0x2d1c23), h, c);
  } else if (uPlanet == 2) {
    vec2 w = s + vec2(fbm(s * .28), fbm(s * .28 + 9.)) * 4.;
    float lauf = w.y * .34 + w.x * .08, duene = pow(1. - abs(fract(lauf) * 2. - 1.), 1.6);
    float kamm = smoothstep(.72, 1., duene), rippel = sin(dot(w, vec2(.55, 2.)) * 7.5 + fbm(s * 1.4) * 7.);
    float flach = fbm(s * .2 + 4.);
    h = duene * .85 * smoothstep(.25, .6, flach) + rippel * .045 * smoothstep(.75, .3, abs(fein - .5) * 2.) + fein * .06;
    c = mix(hex(0xb87c3e), hex(0xe7b468), smoothstep(.1, .95, duene * .55 + flach * .6));
    c = mix(c, hex(0xf2cc88), kamm * .35); c += rippel * .018; c = mix(c, hex(0xb4653a), smoothstep(.6, .78, fbm(s * .33 + 60.)) * .35);
    c *= .93 + .14 * fein; glanz = .16;
    steine(p, 2.4, .17, hex(0xc98a5c), hex(0x7b4a30), h, c);
    steine(p, .7, .12, hex(0xb87a4c), hex(0x744628), h, c);
  } else {
    vec3 z = zellen(s * .52 + (fbm(s * .9) - .5) * .35), z2 = zellen(s * 1.55 + 4.);
    float grat = smoothstep(.075, .0, z.x) * .8, grat2 = smoothstep(.05, .0, z2.x) * .3 * step(.35, z2.y), wolke = fbm(s * .25);
    h = grat * .3 + grat2 * .12 + fein * .15 + z.y * .08;
    c = mix(hex(0xcdb3b8), hex(0xe4d3d3), fbm(s * .7) * .7 + z.y * .4);
    c = mix(c, hex(0xc7a9c9), smoothstep(.55, .75, wolke) * .5); c = mix(c, hex(0xe8b9a9), smoothstep(.5, .3, wolke) * .3);
    c *= .94 + .1 * fein; c = mix(c, hex(0xfbf2ef), clamp(grat * .7 + grat2, 0., 1.));
    glanz = .3 + .5 * grat;
    steine(p, 2.2, .2, hex(0xfffdfb), hex(0xc4a3b1), h, c);
    steine(p, .6, .12, hex(0xfdf3f1), hex(0xb291a2), h, c);
  }
}
void main(){
  float h, g, k; vec3 c;
  boden(gl_FragCoord.xy / uGroesse * uKarte - uRand, h, c, g, k);
  // Die Höhe braucht 16 Bit, sonst bekommen die Hänge Stufen.
  h = clamp(h * .25, 0., .9999) * 255.;
  oFarbe = vec4(c, 1); oForm = vec4(floor(h) / 255., fract(h), g, k);
}`;

/** Zweiter Schritt: aus der Höhe wird die Neigung. */
export const NEIGUNG = `#version 300 es
precision highp float;
uniform sampler2D uForm; uniform float uDichte; layout(location = 0) out vec4 o;
float hoehe(ivec2 p){ vec2 v = texelFetch(uForm, clamp(p, ivec2(0), textureSize(uForm, 0) - 1), 0).xy; return (v.x + v.y / 255.) * 4.; }
void main(){
  ivec2 p = ivec2(gl_FragCoord.xy); vec4 f = texelFetch(uForm, p, 0);
  vec2 n = vec2(hoehe(p - ivec2(1, 0)) - hoehe(p + ivec2(1, 0)), hoehe(p - ivec2(0, 1)) - hoehe(p + ivec2(0, 1))) * .225 * uDichte;
  o = vec4(clamp(n, -1., 1.) * .5 + .5, f.zw);
}`;

/** Dritter Schritt: Mulden und Fugen bekommen weniger Himmelslicht. Landet in der Deckkraft der Farbtextur. */
export const MULDEN = `#version 300 es
precision highp float;
uniform sampler2D uForm; layout(location = 0) out vec4 o;
float hoehe(ivec2 p){ vec2 v = texelFetch(uForm, clamp(p, ivec2(0), textureSize(uForm, 0) - 1), 0).xy; return (v.x + v.y / 255.) * 4.; }
void main(){
  ivec2 p = ivec2(gl_FragCoord.xy); float h = hoehe(p), zu = 0.;
  for (int r = 0; r < 3; r++) { float weit = r == 0 ? 3. : r == 1 ? 8. : 20.; for (int k = 0; k < 10; k++) {
    float a = float(k) * .6283 + float(r) * .21; zu += clamp((hoehe(p + ivec2(vec2(cos(a), sin(a)) * weit)) - h) * (r == 0 ? 11. : r == 1 ? 5.5 : 2.6) - .05, 0., 1.);
  } }
  o = vec4(0, 0, 0, 1. - clamp(zu / 30. * 1.7, 0., 1.));
}`;

/** Jedes Bild: Boden im Sonnenlicht, dazu der bewegte Fluss. */
export const ZEIGEN = `${RAUSCHEN}
uniform sampler2D uFarbe, uForm, uFeld; uniform vec2 uKarte, uRand, uKamera, uSchirm; uniform vec3 uSonne; uniform vec3 uTon;
uniform float uJeFeld, uZeit, uWeite, uLicht, uFest;
out vec4 o;
/** Neigung einer rauen Fläche. */
vec2 rauheit(vec2 u){ const float e = .09; return vec2(fbm(u - vec2(e, 0)) - fbm(u + vec2(e, 0)), fbm(u - vec2(0, e)) - fbm(u + vec2(0, e))) / e; }
void main(){
  vec2 p = uKamera + (vec2(gl_FragCoord.x, uSchirm.y - gl_FragCoord.y) - uSchirm * .5) / uJeFeld;
  vec4 form = texture(uForm, (p + uRand) / uKarte), feld = texture(uFeld, (p + uRand) / uKarte);
  vec4 grund = texture(uFarbe, (p + uRand) / uKarte); float offen = mix(1., grund.a, .75); vec3 c = grund.rgb * uTon * mix(vec3(.62, .58, .72), vec3(1.03), offen); vec2 n = (form.xy * 2. - 1.) * (uPlanet == 0 ? .4 : uPlanet == 3 ? .38 : .58); float glanz = form.z, heiss = form.w;
  float korn = rau(p * 26.) * .6 + rau(p * 61.) * .4; c *= .955 + .09 * korn; n += (vec2(rau(p * 19.), rau(p * 19. + 7.)) - .5) * .16;
  float w = uWeite, d = feld.x; if (d < w + 1.6) d += (fbm(p * 1.1) - .5) * .42 + (rau(p * 5.) - .5) * .07;
  float selbst = 0., spiegel = 0.;
  vec2 lauf = vec2(feld.y, feld.z);
  if (d < w + 1.1) {
  // Welche Uferseite: aus der Steigung des Abstands wird eine Böschung.
  float e = .12; vec2 hang = vec2(texture(uFeld, (p + vec2(e, 0) + uRand) / uKarte).x - texture(uFeld, (p - vec2(e, 0) + uRand) / uKarte).x, texture(uFeld, (p + vec2(0, e) + uRand) / uKarte).x - texture(uFeld, (p - vec2(0, e) + uRand) / uKarte).x) / (2. * e);
    if (uPlanet == 0) {
      float ufer = smoothstep(w + .5, w, d);
      c = mix(c, hex(0xeaf6fb), ufer * .75); n = mix(n, -hang * .5, ufer * .6);
      if (d < w) {
        float t = w - d, stroem = fbm(vec2(lauf.x * .55 - uZeit * .16, lauf.y * 2.1) + fbm(p * .9 + uZeit * .06));
        vec3 wasser = mix(hex(0x4b9dbf), hex(0x0f3a57), smoothstep(.0, 1.25, t));
        wasser = mix(wasser, hex(0x6fc3da), smoothstep(.56, .74, stroem) * .45);
        float netz = zellen(p * 1.5 + vec2(sin(uZeit * .4 + p.y), cos(uZeit * .35 + p.x)) * .22).x;
        wasser += vec3(.35, .55, .6) * smoothstep(.05, .0, netz) * .3 * smoothstep(1.3, .1, t);
        vec3 scholle = zellen(vec2(lauf.x - uZeit * .1, lauf.y) * .8 + 3.);
        float eis = step(.66, scholle.y) * smoothstep(.13, .17, scholle.x) * smoothstep(.12, .3, t);
        float kante = step(.66, scholle.y) * smoothstep(.07, .12, scholle.x) * smoothstep(.1, .25, t);
        wasser = mix(wasser, hex(0x2d6f8e), (kante - eis) * .7);
        wasser = mix(wasser, mix(hex(0xb9dcea), hex(0xf3fafd), fbm(p * 4.)), eis * .95);
        float wand = smoothstep(.24, .0, t); vec3 klippe = mix(hex(0x2e7fa2), hex(0xa8dcec), .5 - .5 * hang.y);
        c = mix(wasser, klippe, wand * .9); n = mix(vec2(0), -hang * .9, wand); spiegel = (1. - eis) * (1. - wand); glanz = eis * .6;
      }
    } else if (uPlanet == 1) {
      float alt = smoothstep(1.55, 1.05, d);
      vec3 kruste = zellen(p * 1.35 + 2.); vec3 fest = mix(hex(0x33222a), hex(0x57424a), kruste.y * .7 + fbm(p * 3.) * .4) * mix(.55, 1., smoothstep(.0, .08, kruste.x));
      c = mix(c, fest, alt); n = mix(n, rauheit(p * 2.6) * .3 - hang * .35, alt);
      float naehe = smoothstep(w + .9, w, d);
      heiss = max(heiss, smoothstep(.06, .0, kruste.x) * naehe * alt * step(.02, w));
      if (d < w) {
        float t = (w - d) / max(w, .05);
        vec2 u = vec2(lauf.x * .7 - uZeit * .11, lauf.y * 1.5); vec2 v = u + vec2(fbm(u * 1.3 + uZeit * .05), fbm(u * 1.3 + 4. - uZeit * .04)) * 1.1;
        float hitze = fbm(v * 1.25), haut = zellen(v * 1.05).x;
        float temp = .34 + t * .42 + (hitze - .5) * .85; temp = mix(temp, temp + .34, smoothstep(.09, .0, haut)); temp -= smoothstep(.08, .3, haut) * .13 * (1.4 - t);
        vec3 l = glut(clamp(temp, 0., 1.)); heiss = 0.;
        float rand = smoothstep(.0, .16, w - d);
        c = mix(hex(0xffb347), l, rand); c = mix(hex(0x3a1713), c, smoothstep(.0, .05, w - d)); selbst = 1.; n = vec2(0); glanz = 0.;
      }
    } else if (uPlanet == 2) {
      float ufer = smoothstep(w + .45, w - .05, d);
      n = mix(n, -hang * .75, ufer);
      if (d < w + .1) {
        float t = clamp((w - d) / w, 0., 1.), wirbel = fbm(vec2(lauf.x * .5 - uZeit * .035, lauf.y * 1.1) + fbm(p * .8 + uZeit * .03) * 1.6);
        float ring = sin((d * 9. + wirbel * 13.) - uZeit * .5);
        vec3 sand = mix(hex(0xa8672f), hex(0x6f3f1f), smoothstep(.0, .9, t)); sand += ring * .035; sand = mix(sand, hex(0xd39a57), smoothstep(.55, .8, wirbel) * .5);
        float tiefe = smoothstep(w + .1, w - .12, d); c = mix(c, sand, tiefe);
        n = mix(n, -hang * .8 * (1. - t) + vec2(0, cos(d * 9. + wirbel * 13. - uZeit * .5)) * .14, tiefe); glanz *= .5;
      }
    } else {
      float bett = smoothstep(1.4, 1.1, d);
      vec3 z = zellen(p * 1.25 + (fbm(p) - .5) * .5); float grat = smoothstep(.09, .02, z.x);
      vec3 lila = mix(mix(hex(0xa583c6), hex(0xd3b9e6), fbm(p * 1.8) * .8 + z.y * .3), hex(0xf8eefb), grat);
      c = mix(c, lila, bett); c = mix(c, hex(0xfffaf8), smoothstep(.2, .0, abs(d - 1.28)) * .85); n = mix(n, -hang * .4 + rauheit(p * 3.) * .2, bett);
      if (d < w + .16) {
        float t = w - d, welle = fbm(p * vec2(1.3, 2.3) + vec2(uZeit * .1, -uZeit * .06) + fbm(p * 1.1 - uZeit * .05));
        vec3 wasser = mix(hex(0xf2a3b4), hex(0x9c3f6e), smoothstep(-.05, 1.1, t)); wasser = mix(wasser, hex(0xffc9d2), smoothstep(.56, .75, welle) * .5);
        float netz = zellen(p * 1.4 + vec2(sin(uZeit * .35 + p.y * 1.3), cos(uZeit * .3 + p.x)) * .25).x; wasser += vec3(.4, .3, .32) * smoothstep(.05, .0, netz) * .35 * smoothstep(1.1, .0, t);
        float nass = smoothstep(.0, .06, t), saum = smoothstep(-.16, -.02, t);
        c = mix(c, hex(0xfffdfb), saum); c = mix(c, wasser, nass); n = mix(n, vec2(0), nass); spiegel = nass; glanz *= 1. - nass;
      }
    }
  }
  vec3 N = normalize(vec3(n, 1.)), S = normalize(uSonne);
  float schraeg = dot(N, S) / max(S.z, .3), kraft = mix(.35, 1., uLicht);
  c *= mix(1., mix(1., clamp(schraeg, .42, 1.65), kraft), 1. - selbst);
  c = mix(c, c * vec3(1.06, 1.01, .93), clamp(schraeg - 1., 0., .5) * kraft * (1. - selbst));
  if (spiegel > 0.) {
    vec2 q = p * vec2(1.1, 2.6) + vec2(uZeit * .16, uZeit * .1); float schimmer = fbm(q + fbm(q * .7 - uZeit * .05) * 1.5);
    c += spiegel * smoothstep(.6, .82, schimmer) * vec3(.34, .36, .38) * (.25 + uLicht);
  }
  float funke = zz(floor(p * 24.)), blink = pow(max(0., sin(uZeit * 1.3 + funke * 90. + p.x * .6 + p.y * .4)), 24.);
  c += glanz * step(.985, funke) * blink * smoothstep(.35, .1, length(fract(p * 24.) - .5)) * .8;
  // Boden unter Erz: aufgewühlt und dunkler.
  c *= 1. - feld.w * .05;
  if (heiss > 0.) c = mix(c, glut(.55 + .2 * sin(uZeit * .9 + p.x * 2.) + .2 * rau(p * 3. + uZeit * .3)), clamp(heiss, 0., 1.));
  o = vec4(c, 1);
}`;

/** Planetenkugel mit Anschnitt oder ganzer Querschnitt. */
/** Planetenkugel von außen samt Querschnitt. Nur für render/planeten.cjs: Unter Windows übersetzt der Browser das viel zu lange. */
export const KUGEL = `${RAUSCHEN}
uniform vec2 uSchirm; uniform float uZeit, uDreh, uSaat, uSchnitt; uniform vec3 uSchicht[4]; uniform vec4 uRand; uniform vec3 uSchein, uTon;
out vec4 o;
vec3 innen(vec2 q, float r){
  float a = atan(q.y, q.x), n = fbm(q * 5. + uSaat), fein = fbm(q * 17.);
  float rr = r + (n - .5) * .035; int k = rr > uRand.y ? 0 : rr > uRand.z ? 1 : rr > uRand.w ? 2 : 3;
  vec3 c = uSchicht[k];
  vec2 u = vec2(cos(a), sin(a)) * 3.;
  float band = fbm(vec2(r * 26., 0.) + u * 1.6 + n * 2.); c *= .72 + .5 * band; c *= .9 + .2 * fein;
  float grenze = min(abs(rr - uRand.y), min(abs(rr - uRand.z), abs(rr - uRand.w))); c *= mix(.55, 1., smoothstep(.0, .022, grenze));
  if (k == 0) c = mix(c, c * 1.25, smoothstep(.0, .05, r - .95));
  if (k == 1 && uPlanet == 1) c = mix(c, glut(.35 + .5 * fbm(q * 7. + vec2(uZeit * .05, 0.))), .7);
  if (k == 1 && uPlanet != 1) c += vec3(.14) * smoothstep(.55, .75, fbm(q * vec2(9.) + vec2(uZeit * .04, n * 3.)));
  float w = smoothstep(uRand.z * 1.12, uRand.w, r), ader = fbm(q * 6. + fbm(q * 3. - uZeit * .03) * 1.7 - normalize(q + .0001) * uZeit * .035);
  c = mix(c, glut(clamp(.18 + w * .62 + (ader - .5) * .9, 0., 1.)), w * .9);
  if (k == 3) { float t = 1. - r / uRand.w; c = mix(hex(0xff9a35), hex(0xfffbe6), smoothstep(-.1, .75, t + (fbm(q * 14. + uZeit * .12) - .5) * .55)); }
  c += hex(0xff8a34) * .5 * smoothstep(uRand.w * 1.7, uRand.w * .9, r) * step(uRand.w, r);
  return c;
}
void aussen(vec3 n, out vec3 c, out float h, out float selbst){
  selbst = 0.; vec3 s = n * 2.1 + uSaat * 3.; float f = fbm3(s * 1.4), g = fbm3(s * 4.5 + 7.);
  if (uPlanet == 0) {
    float riss = 1. - smoothstep(.0, .035, abs(fbm3(s * 1.1 + 20.) - .5)), klein = 1. - smoothstep(.0, .02, abs(fbm3(s * 2.6 + 3.) - .5));
    h = f * .8 + g * .25; c = mix(hex(0x86b2ca), hex(0xeaf5fa), smoothstep(.35, .65, f * .6 + g * .4));
    c = mix(c, hex(0x5fa6c6), smoothstep(.56, .66, fbm3(s * .9 + 9.)) * .7);
    float tau = max(riss, klein * .6) * (1. - smoothstep(.55, .75, abs(n.y))); c = mix(c, hex(0x1d5578), tau); h -= tau * .22;
    c = mix(c, hex(0xf8fcfe), smoothstep(.62, .78, abs(n.y) + (f - .5) * .4));
  } else if (uPlanet == 1) {
    float ader = 1. - smoothstep(.0, .05, abs(fbm3(s * 1.0 + 4.) - .5)), klein = 1. - smoothstep(.0, .022, abs(fbm3(s * 2.8) - .5));
    h = f + g * .5; c = mix(hex(0x33232a), hex(0x7c5b5d), smoothstep(.3, .7, f * .5 + g * .5));
    float t = max(ader * (.55 + .5 * g), klein * .55 * smoothstep(.45, .6, f)); selbst = smoothstep(.3, .55, t); c = mix(c, glut(t * .95 + .08 * sin(uZeit + n.x * 9.)), smoothstep(.2, .42, t)); h -= t * .2;
  } else if (uPlanet == 2) {
    vec3 q = s + vec3(0, fbm3(s * .8) * 1.2, 0); float band = sin(q.y * 9. + g * 3.), dune = fbm3(q * vec3(2., 9., 2.));
    h = dune * .55 + f * .6; c = mix(hex(0xb06f35), hex(0xf0c37e), smoothstep(.3, .7, dune * .7 + band * .06 + f * .3));
    float fels = smoothstep(.57, .66, fbm3(s * 1.3 + 30.)); c = mix(c, mix(hex(0x73402b), hex(0xa8623e), g), fels); h += fels * .25;
    c = mix(c, hex(0xf7dcae), smoothstep(.62, .7, fbm3(vec3(s.x * .8 + uZeit * .02, s.y * 2.6, s.z * .8))) * .5);
  } else {
    float netz = 1. - smoothstep(.0, .045, abs(fbm3(s * 3.1 + 2.) - .5)), see = smoothstep(.57, .61, fbm3(s * 1.15 + 14.));
    h = f * .5 + g * .3 + netz * .12; c = mix(hex(0xd2b2ba), hex(0xf6ebe7), f * .5 + g * .6); c = mix(c, hex(0xc9a9d2), smoothstep(.5, .7, fbm3(s * .7 + 5.)) * .55); c = mix(c, hex(0xfffaf7), netz * .7);
    float saum = smoothstep(.55, .57, fbm3(s * 1.15 + 14.)); c = mix(c, hex(0xfffdfb), saum * .9); c = mix(c, mix(hex(0xe58aa4), hex(0x9c3f6e), smoothstep(.6, .72, fbm3(s * 1.15 + 14.))), see); h = mix(h, .4, see);
  }
}
void main(){
  vec2 q = (gl_FragCoord.xy / uSchirm - .5) * 2.; q.y = -q.y; q /= .81; float r = length(q), px = 2. / (uSchirm.x * .81);
  float schein = exp(-max(r - 1., 0.) * 11.) * smoothstep(1.23, 1.02, r); vec4 luft = vec4(uSchein, 1.) * schein * .55 * step(1., r);
  vec3 c = vec3(0); float rand = smoothstep(1., 1. - px * 2., r);
  if (r < 1.) {
    float a = atan(q.y, q.x);
    if (uSchnitt > .5 || (a > .1 && a < 1.42)) {
      c = innen(q, r);
      if (uSchnitt < .5) c *= mix(.45, 1., smoothstep(.0, .09, min(a - .1, 1.42 - a) * max(r, .1)));
      else c *= mix(1., .62, smoothstep(.55, 1., r) * smoothstep(-.6, 1., q.x * .5 + q.y * .7));
    } else {
      vec3 n = vec3(q, sqrt(1. - r * r)); float cd = cos(uDreh), sd = sin(uDreh); vec3 m = vec3(n.x * cd + n.z * sd, n.y, n.z * cd - n.x * sd), b, d; float h, h2, h3, t, t2;
      aussen(m, b, h, t); vec3 tx = normalize(cross(vec3(0, 1, 0), m)), ty = cross(m, tx); aussen(normalize(m + tx * .012), d, h2, t2); aussen(normalize(m + ty * .012), d, h3, t2);
      vec2 g = vec2(h2 - h, h3 - h) * 6.5; vec3 N = normalize(n - vec3(g.x, g.y, 0) * .55), S = normalize(vec3(-.55, -.62, .62));
      float l = clamp(dot(N, S), 0., 1.), tag = smoothstep(-.12, .35, dot(n, S));
      c = b * uTon * mix(vec3(.1, .07, .2), vec3(1.22, 1.16, 1.08) * (.2 + l), tag); c = mix(c, b, t);
      float saum = pow(1. - n.z, 3.); c += uSchein * saum * (.18 + .75 * tag); if (uPlanet == 0) c += pow(max(dot(reflect(-S, N), vec3(0, 0, 1)), 0.), 22.) * .3;
      float naht = min(abs(a - .1), abs(a - 1.42)) * r; if (r > .02) c *= mix(.6, 1., smoothstep(.0, .012, naht));
    }
  }
  o = vec4(c * rand, rand) + luft * (1. - rand);
}`;

/** Nur der Querschnitt für das Bullauge, ohne den teuren Teil von außen. */
export const SCHNITT = KUGEL.replace(/void aussen\([\s\S]*?(?=void main)/, '').replace(/ else \{\n\s*vec3 n = vec3\(q[\s\S]*?\n    \}(?=\n  \}\n  o =)/, '');
