import { PLANETEN } from './daten';
import type { PlanetId, Typ, Ware } from './daten';
import { FARBEN as C, dot, hex, maleBand, rr, stroke, zeichneWare } from './figuren';
import type { Stift } from './figuren';
import { gebaeudebild, maleGebaeude } from './welt/fotos';

/** Zeichen der Forschungen, jeweils auf einer Fläche von 2 x 2 Feldern. */
export type Bild = (x: Stift, id: PlanetId) => void;
const kasten = (x: Stift, a: number, b: number, w: number, d: number, h: number, top: string, side: string) => {
  x.fillStyle = side; rr(x, a, b - h, w, d + h, 0.07); x.fill(); x.fillStyle = top; rr(x, a, b - h, w, d, 0.07); x.fill();
};
const figur = (typ: Exclude<Typ, 'band'>, _gross: boolean, dy = 0): Bild => (x, id) => { x.drawImage(gebaeudebild(typ, id), 0.08, 0.02 + dy, 1.84, 1.84); };
const plus = (b: Bild): Bild => (x, id) => { b(x, id); stroke(x, [[1.5, 1.72], [1.5, 1.28]], 0.17, C.red); stroke(x, [[1.28, 1.5], [1.72, 1.5]], 0.17, C.red); };
const bandstueck = (x: Stift, a: number, b: number, r: 0 | 1 | 2 | 3) => { x.save(); x.translate(a, b); x.scale(0.62, 0.62); maleBand(x, r, [((r + 2) % 4) as 0 | 1 | 2 | 3], 0.1); x.restore(); };
const tunnel: Bild = (x) => { for (let i = 0; i < 4; i++) bandstueck(x, 0.69, -0.2 + i * 0.62, 2); bandstueck(x, 0.05, 0.7, 1); bandstueck(x, 1.33, 0.7, 1); kasten(x, 0.42, 0.72, 0.26, 0.66, 0.2, C.ivory, C.ivoryS); kasten(x, 1.32, 0.72, 0.26, 0.66, 0.2, C.ivory, C.ivoryS); stroke(x, [[0.42, 0.62], [0.42, 1.1]], 0.09, C.red); stroke(x, [[1.58, 0.62], [1.58, 1.1]], 0.09, C.red); };
const verteiler: Bild = (x) => { bandstueck(x, 0.06, 0.69, 1); bandstueck(x, 1.3, 0.3, 1); bandstueck(x, 1.3, 1.06, 1); kasten(x, 0.66, 0.42, 0.66, 1.2, 0.18, C.ivory, C.ivoryS); stroke(x, [[0.8, 1], [1.0, 1], [1.18, 0.66]], 0.1, C.red); stroke(x, [[1.0, 1], [1.18, 1.3]], 0.1, C.red); };
const akku: Bild = (x) => { for (const [a, voll] of [[0.36, 1], [0.84, 1], [1.32, 0.5]] as const) { kasten(x, a, 0.62, 0.38, 0.95, 0.16, C.ivory, C.ivoryS); kasten(x, a + 0.11, 0.46, 0.16, 0.1, 0.06, C.gold, C.goldS); x.fillStyle = C.dark; x.fillRect(a + 0.08, 0.66, 0.22, 0.75); x.fillStyle = '#7fd06a'; x.fillRect(a + 0.08, 0.66 + 0.75 * (1 - voll), 0.22, 0.75 * voll); } };
const kuehlung: Bild = (x) => { stroke(x, [[0.35, 0.5], [1.6, 0.5], [1.6, 0.85], [0.4, 0.85], [0.4, 1.2], [1.6, 1.2], [1.6, 1.55], [0.35, 1.55]], 0.2, '#2f6d86'); stroke(x, [[0.35, 0.5], [1.6, 0.5], [1.6, 0.85], [0.4, 0.85], [0.4, 1.2], [1.6, 1.2], [1.6, 1.55], [0.35, 1.55]], 0.1, '#8fe3f2'); };
const schaechte: Bild = (x) => { dot(x, 1, 1, 0.72, '#8f2f22'); dot(x, 1, 1, 0.52, '#e2501b'); for (let k = 0; k < 6; k++) { const a = (k * Math.PI) / 3 - Math.PI / 2; stroke(x, [[1 + Math.cos(a) * 0.2, 1 + Math.sin(a) * 0.2], [1 + Math.cos(a) * 0.8, 1 + Math.sin(a) * 0.8]], 0.12, C.dark); stroke(x, [[1 + Math.cos(a) * 0.2, 1 + Math.sin(a) * 0.2], [1 + Math.cos(a) * 0.8, 1 + Math.sin(a) * 0.8]], 0.05, C.gold); } dot(x, 1, 1, 0.24, '#ffe08a'); };
/** Farbe des gesperrten Geländes und seiner Wellen. */
const GELAENDE: Record<PlanetId, [string, string]> = { eis: ['#3b86ab', '#8fc9e2'], lava: ['#e2501b', '#ffd35e'], wueste: ['#b9762f', '#f3cb86'], salz: ['#c65f86', '#ffd3df'], pilz: ['#22382c', '#8fb86a'], kristall: ['#2a1050', '#d9a8ff'], sturm: ['#9aa9b5', '#eef4f8'], ruinen: ['#12403f', '#6df5e0'] };
const ponton: Bild = (x, id) => { x.fillStyle = GELAENDE[id][0]; x.fillRect(0, 0, 2, 2); for (const y of [0.35, 1.5, 1.75]) stroke(x, [[0.2, y], [0.7, y - 0.07], [1.2, y], [1.8, y - 0.07]], 0.07, GELAENDE[id][1]); kasten(x, 0.35, 0.75, 1.3, 0.62, 0.16, C.steel, C.steelS); for (const a of [0.52, 0.92, 1.32]) { x.fillStyle = id === 'lava' ? C.dark : C.gold; x.fillRect(a, 0.64, 0.16, 0.54); } };
const pumpe: Bild = (x, id) => { x.fillStyle = GELAENDE[id][0]; x.fillRect(0, 1.15, 2, 0.85); stroke(x, [[0.2, 1.4], [0.8, 1.33], [1.8, 1.42]], 0.07, GELAENDE[id][1]); stroke(x, [[0.7, 0.7], [0.7, 1.75]], 0.2, C.steelS); stroke(x, [[0.7, 0.7], [1.55, 0.7]], 0.2, C.steel); kasten(x, 0.4, 0.62, 0.6, 0.4, 0.24, C.red, C.redS); hex(x, 1.62, 1.0, 0.16, id === 'eis' ? '#8fe3f2' : PLANETEN[id].farben[id === 'wueste' ? 'erz' : 'eigen'][0]); };
const lavaschmelze: Bild = (x, id) => { x.fillStyle = '#e2501b'; x.fillRect(0, 1.35, 2, 0.65); stroke(x, [[0.2, 1.65], [0.9, 1.58], [1.8, 1.66]], 0.09, '#ffd35e'); figur('schmelze', false, -0.12)(x, id); };

const um = (b: Bild, dreh: (x: Stift) => void): Bild => (x, id) => { x.save(); dreh(x); b(x, id); x.restore(); };
const mond = (b: Bild): Bild => (x, id) => { b(x, id); dot(x, 1.48, 0.5, 0.24, C.gold); dot(x, 1.38, 0.43, 0.2, C.ivory); };
const minus = (b: Bild): Bild => (x, id) => { b(x, id); stroke(x, [[1.26, 1.5], [1.74, 1.5]], 0.2, '#2f7d4a'); };
const ware = (w: Ware, z: number, a = 1, b = 1): Bild => (x, id) => zeichneWare(x, w, a, b, 0.4, id, z);
const viel = (...b: Bild[]): Bild => (x, id) => b.forEach((f) => f(x, id));
const haufen = (w: Ware): Bild => viel(ware(w, 2.6, 0.62, 1.22), ware(w, 2.6, 1.38, 1.22), ware(w, 2.6, 1, 0.72));
const blitz: Bild = (x) => { x.fillStyle = C.gold; x.beginPath(); for (const [a, b] of [[1.15, 0.2], [0.5, 1.1], [0.95, 1.1], [0.8, 1.8], [1.5, 0.85], [1.05, 0.85]]) x.lineTo(a, b); x.closePath(); x.fill(); };
const kiste: Bild = (x) => { kasten(x, 0.35, 0.6, 1.3, 0.95, 0.24, C.ivory, C.ivoryS); x.fillStyle = C.red; x.fillRect(0.35, 0.72, 1.3, 0.16); kasten(x, 0.85, 0.66, 0.3, 0.3, 0.05, C.gold, C.goldS); };
const filter: Bild = (x, id) => { verteiler(x, id); ware('erz', 1.7, 1.62, 0.6)(x, id); ware('barren', 1.4, 1.62, 1.42)(x, id); };
const viererMine = viel(...[[0.1, 0.2], [0.98, 0.2], [0.1, 1.0], [0.98, 1.0]].map(([a, b]): Bild => (x, id) => { x.save(); x.translate(a, b); x.scale(0.9, 0.9); maleGebaeude(x, 'mine', id); x.restore(); }));
const zweiSchmelzen = viel(...[0, 0.86].map((a): Bild => (x, id) => { x.save(); x.translate(0.08 + a, 0.55); x.scale(1, 1.1); maleGebaeude(x, 'schmelze', id); x.restore(); }));
const drohne: Bild = (x, id) => { for (const [a, b] of [[0.4, 0.5], [1.6, 0.5], [0.4, 1.2], [1.6, 1.2]] as const) { stroke(x, [[1, 0.85], [a, b]], 0.12, C.dark); dot(x, a, b, 0.27, '#a9a2b199'); dot(x, a, b, 0.08, C.dark); } kasten(x, 0.7, 0.68, 0.6, 0.4, 0.1, C.red, C.redS); ware('barren', 1.8, 1, 1.45)(x, id); };
const bauplan: Bild = (x) => { x.fillStyle = '#2f5690'; rr(x, 0.3, 0.3, 1.4, 1.4, 0.1); x.fill(); x.strokeStyle = '#cfe0f5'; x.lineWidth = 0.06; x.strokeRect(0.5, 0.52, 0.4, 0.4); x.strokeRect(1.1, 0.52, 0.4, 0.4); x.strokeRect(0.8, 1.12, 0.4, 0.36); stroke(x, [[0.7, 0.92], [0.7, 1.3], [0.8, 1.3]], 0.06, '#cfe0f5'); stroke(x, [[1.3, 0.92], [1.3, 1.3], [1.2, 1.3]], 0.06, '#cfe0f5'); };
const laser: Bild = (x) => { kasten(x, 0.6, 0.35, 0.8, 0.45, 0.15, C.ivory, C.ivoryS); kasten(x, 0.82, 0.86, 0.36, 0.16, 0.05, C.steel, C.steelS); x.fillStyle = '#ff5a3a'; x.fillRect(0.93, 1, 0.14, 0.65); x.fillStyle = '#ffe0c0'; x.fillRect(0.97, 1, 0.06, 0.65); dot(x, 1, 1.68, 0.2, '#ffb04a'); };
const probe: Bild = (x, id) => { const s = PLANETEN[id].schichten; kasten(x, 0.68, 0.4, 0.64, 0.2, 0.08, C.dark, C.darkS); [0, 1, 2].forEach((k) => { x.fillStyle = s[k][1]; x.fillRect(0.74, 0.58 + k * 0.34, 0.52, 0.34); }); x.strokeStyle = C.steelS; x.lineWidth = 0.06; x.strokeRect(0.74, 0.58, 0.52, 1.02); kasten(x, 0.68, 1.62, 0.64, 0.12, 0.04, C.dark, C.darkS); };
const schacht = (n: number): Bild => (x, id) => { schaechte(x, id); x.font = '600 .62px Rubik,sans-serif'; x.textAlign = 'center'; x.textBaseline = 'middle'; dot(x, 1, 1, 0.42, C.ivory); x.fillStyle = C.dark; x.fillText(String(n), 1, 1.04); };
const frachter: Bild = (x) => { x.fillStyle = C.hot; x.beginPath(); x.moveTo(0.75, 1.4); x.lineTo(1, 1.85); x.lineTo(1.25, 1.4); x.fill(); x.fillStyle = C.red; x.beginPath(); x.moveTo(0.35, 1.5); x.lineTo(0.75, 0.9); x.lineTo(1.25, 0.9); x.lineTo(1.65, 1.5); x.fill(); x.fillStyle = C.ivory; x.beginPath(); x.moveTo(1, 0.15); x.quadraticCurveTo(1.45, 0.6, 1.3, 1.45); x.lineTo(0.7, 1.45); x.quadraticCurveTo(0.55, 0.6, 1, 0.15); x.fill(); dot(x, 1, 0.8, 0.16, '#2f6d86'); };
const reaktor = (a: string, b: string): Bild => (x) => { kasten(x, 0.2, 0.5, 1.6, 1.1, 0.2, C.ivory, C.ivoryS); dot(x, 1, 0.85, 0.46, C.dark); x.strokeStyle = a; x.lineWidth = 0.16; x.beginPath(); x.arc(1, 0.85, 0.3, 0, Math.PI * 2); x.stroke(); dot(x, 1, 0.85, 0.12, b); };
const schild = (b: Bild): Bild => (x, id) => { x.fillStyle = C.steel; x.beginPath(); x.moveTo(0.35, 0.4); x.lineTo(1, 0.2); x.lineTo(1.65, 0.4); x.quadraticCurveTo(1.65, 1.4, 1, 1.82); x.quadraticCurveTo(0.35, 1.4, 0.35, 0.4); x.fill(); um(b, (y) => { y.translate(0.45, 0.4); y.scale(0.55, 0.55); })(x, id); };
const labor: Bild = (x) => { kasten(x, 0.3, 1.45, 1.4, 0.24, 0.08, C.dark, C.darkS); x.fillStyle = '#d9f0f2'; x.beginPath(); x.moveTo(0.85, 0.4); x.lineTo(0.85, 0.8); x.lineTo(0.45, 1.4); x.lineTo(1.55, 1.4); x.lineTo(1.15, 0.8); x.lineTo(1.15, 0.4); x.fill(); x.fillStyle = C.red; x.beginPath(); x.moveTo(0.68, 1.05); x.lineTo(0.45, 1.4); x.lineTo(1.55, 1.4); x.lineTo(1.32, 1.05); x.fill(); stroke(x, [[0.78, 0.38], [1.22, 0.38]], 0.1, C.dark); };

const mineB = figur('mine', false), schmelzeB = figur('schmelze', false, 0.08), montageB = figur('montage', true), solarB = figur('solar', false), kraftB = figur('kraft', true), bohrerB = figur('bohrer', true, 0.18), zelleB = figur('zelle', true), geoB = figur('geo', true);
const windB: Bild = (x, id) => { x.save(); x.translate(0.62, 1.1); x.scale(0.78, 0.78); maleGebaeude(x, 'wind', id); x.restore(); };
const turmB: Bild = (x, id) => { x.save(); x.translate(0.36, 0.72); x.scale(0.62, 0.62); maleGebaeude(x, 'turm', id); x.restore(); };
const sturm: Bild = (x) => { for (const [y, a, b] of [[0.35, 0.2, 1.3], [0.75, 0.6, 1.8], [1.62, 0.3, 1.5]]) stroke(x, [[a, y], [(a + b) / 2, y - 0.08], [b, y]], 0.13, '#c27f3a'); };
const gebogen: Bild = (x) => { for (const y of [0.1, 0.69, 1.28]) for (let k = 0; k < 4; k++) bandstueck(x, -0.2 + k * 0.62, y, 1); };


export const BAUMBILDER: Record<string, Bild> = {
  tunnel: tunnel,
  rotoren: plus(windB),
  bohrkoepfe: plus(bohrerB),
  verteiler: verteiler,
  solarplus: plus(solarB),
  rohrvorrat: haufen('rohr'),
  baender: gebogen,
  akku: akku,
  leichterohre: minus(ware('rohr', 2.8)),
  filter: filter,
  sparmotoren: minus(mineB),
  probenkammer: plus(probe),
  puffer: kiste,
  nachtwind: mond(windB),
  kuehlung: kuehlung,
  oefen: plus(schmelzeB),
  grossakku: plus(akku),
  schacht2: schacht(2),
  grossmine: viererMine,
  abwaerme: plus(kraftB),
  doppelgreifer: viel(ware('rohr', 2.5, 1, 0.7), ware('rohr', 2.5, 1, 1.35)),
  montageplus: plus(montageB),
  turbinen: reaktor('#e9dcd0', C.red),
  schacht5: schacht(5),
  grossschmelze: zweiSchmelzen,
  supraleiter: minus(blitz),
  laser: laser,
  bauplan: bauplan,
  ueberladung: plus(blitz),
  waermerohre: viel(kuehlung, (x) => dot(x, 1, 1.02, 0.3, C.hot)),
  station: drohne,
  funkstrom: viel(blitz, (x) => { x.strokeStyle = C.red; x.lineWidth = 0.09; for (const r of [0.72, 0.9]) { x.beginPath(); x.arc(1, 1, r, -0.6, 0.6); x.stroke(); x.beginPath(); x.arc(1, 1, r, 2.54, 3.74); x.stroke(); } }),
  schacht12: schacht(12),
  tempo: schmelzeB,
  ertrag: blitz,
  bohrkraft: bohrerB,
  geist: labor,
  sparsamkeit: minus(blitz),
  ernte: probe,
  drucktanks: plus(zelleB),
  eisfraesen: haufen('eis'),
  kalteleitung: minus(kuehlung),
  ponton: ponton,
  pumpe: pumpe,
  methan: reaktor('#b98fd0', '#e6cdf0'),
  dickefolie: haufen('stoff'),
  tiefsee: viel(ponton, ware('erz', 2.6, 1, 0.95)),
  eisschild: schild(haufen('eis')),
  fusion: reaktor('#8fe3f2', '#fff'),
  frachter: frachter,
  adern: mineB,
  baukunst: bauplan,
  sonden: plus(geoB),
  basaltbrecher: haufen('roh'),
  heisserboden: minus(schmelzeB),
  lavapumpe: viel(lavaschmelze, ware('erz', 1.8, 1.65, 0.5)),
  lavaschmelze: lavaschmelze,
  magma: reaktor('#ff7a1f', '#ffd25a'),
  gluthalten: schild(lavaschmelze),
  leichtbau: minus(haufen('barren')),
  spiegelplus: plus(turmB),
  siebe: haufen('roh'),
  abdeckung: viel(gebogen, sturm),
  sandpumpe: pumpe,
  wischer: viel(solarB, sturm),
  sonnenofen: figur('sonnenofen', false, 0.1),
  sturmkraft: viel(sturm, windB),
  salzspeicher: mond(turmB),
  membranen: plus(figur('osmose', true)),
  salzfraesen: haufen('eis'),
  klareluft: viel((x) => { dot(x, 1.5, 0.48, 0.32, C.gold); }, solarB),
  solepumpe: pumpe,
  elektrolyse: figur('elektrolyse', false, 0.12),
  solarteich: figur('solarteich', true),
  naehrloesung: plus(figur('bio', true)),
  myzelfraesen: haufen('eis'),
  nachtleuchten: mond(solarB),
  moorpumpe: pumpe,
  brutkammer: figur('brutkammer', false, 0.1),
  pilzfarm: figur('pilzfarm', true),
  trockenlegung: (x, id) => { x.fillStyle = PLANETEN[id].boden; x.fillRect(0, 0, 2, 2); x.fillStyle = GELAENDE.pilz[0]; x.beginPath(); x.ellipse(1, 1.3, 0.5, 0.28, 0, 0, Math.PI * 2); x.fill(); for (const [a, b, c, d] of [[0.15, 1.3, 0.42, 1.3], [1.85, 1.3, 1.58, 1.3], [1, 0.5, 1, 0.9]] as const) { stroke(x, [[a, b], [c, d]], 0.13, C.red); dot(x, c, d, 0.12, C.red); } },
  symbiose: viel(mineB, um((x) => { dot(x, 1, 0.75, 0.62, '#d8453a'); x.fillStyle = C.ivory; x.fillRect(0.82, 0.8, 0.36, 0.9); for (const [a, b] of [[0.7, 0.6], [1.2, 0.5], [1.35, 0.85]]) dot(x, a, b, 0.12, '#fff0d8'); }, (x) => { x.translate(1.05, 0.95); x.scale(0.48, 0.48); })),
  feinstimmung: plus(figur('resonator', true)),
  kristallsaege: haufen('roh'),
  lichtleiter: minus(blitz),
  kluftbagger: figur('kluftbagger', false, 0.1),
  prismenschmelze: figur('prismenschmelze', false, 0.1),
  prismenturm: figur('prismenturm', true),
  verstaerker: (x) => { x.lineWidth = 0.13; ['#8a4fd0', '#b98cff', '#e6c4ff'].forEach((c, k) => { x.strokeStyle = c; x.beginPath(); x.arc(1, 1.5, 1.15 - k * 0.36, Math.PI, 0); x.stroke(); }); dot(x, 1, 1.5, 0.16, C.gold); },
  kristallakku: plus(akku),
  fangspitzen: plus(figur('blitz', true)),
  graphitfraesen: haufen('roh'),
  quecksilberpumpe: pumpe,
  lichtbogen: figur('lichtbogen', false, 0.1),
  sturmturbine: figur('sturmturbine', true),
  sturmrufer: viel((x) => { for (const [a, b, r] of [[0.62, 0.72, 0.36], [1.05, 0.55, 0.44], [1.45, 0.74, 0.34]]) dot(x, a, b, r, '#5c6a77'); x.fillStyle = '#5c6a77'; x.fillRect(0.5, 0.7, 1.05, 0.38); }, um(blitz, (x) => { x.translate(0.5, 0.95); x.scale(0.5, 0.5); })),
  blitzspeicher: plus(akku),
  eindaemmung: plus(figur('plasma', true)),
  nanofraesen: haufen('roh'),
  altekarten: (x) => { x.fillStyle = '#e8d3a4'; rr(x, 0.28, 0.4, 1.44, 1.2, 0.06); x.fill(); x.fillStyle = '#c9ac74'; for (const a of [0.74, 1.22]) x.fillRect(a, 0.4, 0.04, 1.2); stroke(x, [[0.45, 1.35], [0.8, 1.05], [1.1, 1.2], [1.4, 0.8]], 0.07, C.dark); stroke(x, [[1.32, 0.66], [1.56, 0.9]], 0.1, C.red); stroke(x, [[1.56, 0.66], [1.32, 0.9]], 0.1, C.red); },
  nanopumpe: pumpe,
  archiv: plus(labor),
  replikator: figur('replikator', true),
  nullpunkt: figur('nullpunkt', true),
  grossmast: figur('grossmast', false),
  rohrfabrik: figur('rohrfabrik', true),
  speicherkristall: viel(akku, (x) => { x.fillStyle = '#c79bffcc'; x.beginPath(); for (const [a, b] of [[1, 0.25], [1.5, 0.85], [1, 1.75], [0.5, 0.85]]) x.lineTo(a, b); x.fill(); x.fillStyle = '#f0dcff'; x.beginPath(); for (const [a, b] of [[1, 0.25], [1.12, 0.85], [1, 1.75], [0.5, 0.85]]) x.lineTo(a, b); x.fill(); }),
  katapult: figur('katapult', true),
  empfaenger: figur('empfaenger', true),
  schmiede: figur('schmiede', true),
  zielsteuerung: (x) => { x.lineWidth = 0.1; x.strokeStyle = C.red; for (const r of [0.72, 0.42]) { x.beginPath(); x.arc(1, 1, r, 0, Math.PI * 2); x.stroke(); } for (const [a, b] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) stroke(x, [[1 + a * 0.55, 1 + b * 0.55], [1 + a * 0.92, 1 + b * 0.92]], 0.1, C.dark); dot(x, 1, 1, 0.16, C.gold); },
  warpantrieb: viel((x) => { for (const [y, a, b] of [[0.45, 0.1, 0.6], [0.8, 0, 0.5], [1.15, 0.05, 0.45], [1.5, 0.15, 0.6]]) stroke(x, [[a, y], [b, y]], 0.08, '#6ab4ff'); }, um(frachter, (x) => { x.translate(2.05, 0.1); x.rotate(Math.PI / 2 - 0.5); x.translate(0.05, 0.25); x.scale(0.85, 0.85); })),
  quantenbohrer: plus(bohrerB),
  spiegelschliff: plus(figur('empfaenger', true)),
  antimaterie: figur('antimaterie', true),
  sternenlicht: (x) => { for (let k = 0; k < 8; k++) { const a = (k * Math.PI) / 4; stroke(x, [[1 + Math.cos(a) * 0.62, 1 + Math.sin(a) * 0.62], [1 + Math.cos(a) * 0.86, 1 + Math.sin(a) * 0.86]], 0.12, C.gold); } dot(x, 1, 1, 0.5, '#ff9a3c'); dot(x, 1, 1, 0.36, '#ffd35e'); },
  wurfkraft: figur('katapult', true),
  verdunstung: (x, id) => { x.fillStyle = PLANETEN[id].boden; x.fillRect(0, 0, 2, 2); for (const [r, c] of [[0.78, '#fff'], [0.62, '#e58aa4'], [0.4, '#c65f86']] as const) { x.fillStyle = c; x.beginPath(); x.ellipse(1, 1.35, r, r * 0.5, 0, 0, Math.PI * 2); x.fill(); } for (const a of [0.6, 1, 1.4]) stroke(x, [[a, 0.85], [a + 0.1, 0.65], [a - 0.05, 0.45], [a + 0.05, 0.25]], 0.09, C.red); },
  salzakku: plus(akku),
};
