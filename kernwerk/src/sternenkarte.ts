import { malePlanet } from './bilder';
import { kugel } from './gelaende';
import { PLANETEN, PLANET_IDS, ROHRE, TEILE, planetName, postenName, zahl } from './daten';
import type { PlanetId, Ware } from './daten';
import type { Fabrik } from './fabrik';
import { FARBEN as C, TAU, dot, mix, rr } from './figuren';
import type { Stift } from './figuren';
import { maleSchiff3d, maleTor3d } from './bilder3d';
import { malePosten } from './forschungsblick';
import { zufall } from './karte';
import { TORTEILE, TOR_ABSCHNITTE } from './reise';
import type { Reise } from './reise';

const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;
const LAGE: Record<PlanetId, [number, number]> = { eis: [0.2, 0.25], lava: [0.8, 0.25], wueste: [0.2, 0.75], salz: [0.8, 0.75] };
type Wahl = PlanetId | 'tor';

/** Vollbild mit allen Planeten, dem Sternentor, den neuen Teilen und den Boni. */
export class Sternenkarte {
  offen = false;
  private wahl: Wahl = 'eis';
  /** Welches Sonnensystem zu sehen ist. */
  private system = 1;
  private flug: { von: PlanetId | 'tor'; nach: PlanetId; t: number } | null = null;
  private bild = '';
  private readonly knoten = {} as Record<Wahl, HTMLButtonElement>;
  private planeten?: Record<PlanetId, HTMLCanvasElement>;
  private readonly sterne: [number, number, number][];
  private breite = 0;
  private hoehe = 0;
  private mass = 0;

  constructor(private readonly hole: () => Reise | null, private readonly wechsle: (f: Fabrik, neu: boolean) => void, private readonly gebaut: () => void, private readonly ruhig: boolean) {
    const rnd = zufall(7);
    this.sterne = Array.from({ length: 170 }, () => [rnd(), rnd(), rnd()]);
    for (const id of [...PLANET_IDS, 'tor'] as Wahl[]) {
      const b = document.createElement('button');
      b.dataset.ort = id;
      b.onclick = () => { if (!this.flug) { this.wahl = id; this.takt(); } };
      $('himmel').append(b);
      this.knoten[id] = b;
    }
  }

  zeige(offen: boolean) {
    const r = this.hole();
    // Wer mitten im Flug schließt, landet sofort.
    if (!offen && this.flug) { this.lande(); return; }
    this.offen = offen;
    $('sterne').hidden = !offen;
    this.bild = '';
    if (!offen || !r) return;
    this.planeten ??= Object.fromEntries(PLANET_IDS.map((id) => {
      const c = document.createElement('canvas');
      c.width = c.height = 840;
      malePlanet(c, id, false);
      return [id, c];
    })) as Record<PlanetId, HTMLCanvasElement>;
    this.system = r.angekommen ? r.system : r.aktiv.system;
    this.wahl = r.aktiv.system === this.system ? r.aktiv.id : 'eis';
    $('sseite').scrollTo(0, 0);
    this.groesse();
    this.takt();
  }

  groesse() {
    if (!this.offen) return;
    const c = $<HTMLCanvasElement>('himmelbild'), d = Math.min(2, devicePixelRatio || 1);
    this.breite = $('himmel').clientWidth;
    this.hoehe = $('himmel').clientHeight;
    this.mass = Math.min(this.breite * 0.32, this.hoehe * 0.36, 280);
    c.width = this.breite * d;
    c.height = this.hoehe * d;
    c.getContext('2d')!.setTransform(d, 0, 0, d, 0, 0);
    for (const [id, b] of Object.entries(this.knoten)) {
      const [x, y] = this.ort(id as Wahl);
      Object.assign(b.style, { left: `${x}px`, top: `${y}px`, width: `${this.mass * 0.84}px`, height: `${this.mass * 0.84}px` });
    }
  }
  private ort(id: Wahl): [number, number] {
    const [a, b] = id === 'tor' ? [0.5, 0.5] : LAGE[id];
    return [a * this.breite, b * this.hoehe];
  }

  /** Bringt Knöpfe und Blatt auf den Stand des Spiels. */
  takt() {
    const r = this.hole();
    if (!r || !this.offen) return;
    const s = this.system, neuestes = s === r.system, tor = neuestes ? r.tor : TOR_ABSCHNITTE;
    const blatt = this.blatt(r);
    const bild = JSON.stringify([s, r.system, tor, this.wahl, blatt.name, blatt.text, blatt.zeilen, blatt.knopf, blatt.an, r.fabriken.map((f) => [f.ort, f.kernZeit !== null, f.fertigeSchaechte >= 12])]);
    if (bild === this.bild) return;
    this.bild = bild;
    $('systeme').hidden = r.system === 1;
    $('systeme').replaceChildren(...Array.from({ length: r.system }, (_, i) => {
      const k = document.createElement('button');
      k.textContent = `Sonnensystem ${i + 1}`;
      k.setAttribute('aria-pressed', String(i + 1 === s));
      k.onclick = () => { if (!this.flug) { this.system = i + 1; this.takt(); } };
      return k;
    }));
    for (const id of PLANET_IDS) {
      const f = r.auf(id, s);
      this.knoten[id].innerHTML = `<span>${planetName(id, s)}<small>${!f ? 'Unentdeckt' : f === r.aktiv ? 'Hier bist du' : f.kernZeit !== null ? 'Kern erreicht' : `${f.tiefe} von ${ROHRE} Rohren`}</small></span>`;
      this.knoten[id].className = f?.kernZeit != null ? 'kern' : '';
    }
    this.knoten.tor.innerHTML = `<span>Sternentor<small>${tor} von ${TOR_ABSCHNITTE}</small></span>`;
    for (const [id, b] of Object.entries(this.knoten)) b.setAttribute('aria-pressed', String(id === this.wahl));

    $('sn').textContent = blatt.name;
    $('st').textContent = blatt.text;
    $('sd').innerHTML = blatt.zeilen.map(([a, b]) => `<dt>${a}</dt><dd>${b}</dd>`).join('');
    const los = $<HTMLButtonElement>('slos');
    los.textContent = blatt.knopf;
    los.disabled = !blatt.an;
    los.onclick = () => { blatt.tu(); this.takt(); };

    $('neueteile').innerHTML = TORTEILE.map(({ teil, aus, wozu }) => {
      const da = aus.every((id) => r.fabriken.some((f) => f.id === id));
      return `<li class="${da ? 'an' : ''}"><canvas></canvas><div><h3>${TEILE[teil].name}</h3><p>${(Object.keys(TEILE[teil].aus) as (keyof typeof TEILE.formfeder.aus)[]).map((w) => postenName(w, 'eis')).join(' und ')}. ${wozu}, ab Stufe VI.</p><p><b>${da ? 'Herstellbar im Teilewerk' : `Braucht ${aus.map((id) => PLANETEN[id].name).join(' und ')}`}</b></p></div></li>`;
    }).join('');
    $('neueteile').querySelectorAll('canvas').forEach((c, i) => malePosten(c, TORTEILE[i].teil, 'eis'));
    $('boni').innerHTML = PLANET_IDS.map((id) => {
      const n = r.aktiv.boni[id] ?? 0;
      return `<li class="${n ? 'an' : ''}"><canvas width="120" height="120"></canvas><div><h3>${PLANETEN[id].bonus}</h3><p><b>${n ? `Aktiv${n > 1 ? `, ${n}-fach` : ''}` : `Kern vom ${PLANETEN[id].name}en`}</b></p></div></li>`;
    }).join('');
    $('boni').querySelectorAll('canvas').forEach((c, i) => c.getContext('2d')!.drawImage(this.planeten![PLANET_IDS[i]], 60, 60, 720, 720, 4, 4, 112, 112));
  }

  /** Inhalt des Blatts rechts: Planet oder Tor. */
  private blatt(r: Reise): { name: string; text: string; zeilen: [string, string][]; knopf: string; an: boolean; tu: () => void } {
    const s = this.system, neuestes = s === r.system;
    if (this.wahl === 'tor') {
      const fertig = !neuestes || r.tor >= TOR_ABSCHNITTE, p = r.torPreis, grund = r.torHindernis();
      if (!neuestes) return { name: 'Sternentor', text: `Das Tor steht offen. Dahinter liegt Sonnensystem ${s + 1}.`, zeilen: [], knopf: 'Schon durchflogen', an: false, tu: () => {} };
      return {
        name: 'Sternentor',
        text: fertig ? 'Das Tor steht. Dahinter wartet ein neues Sonnensystem mit härteren Planeten: Die Kernbohrer brauchen dort mehr Strom und mehr Zeit. Deine alten Planeten und Boni bleiben.'
          : 'Ein Ring im All, gespeist aus der Kernenergie aller deiner Planeten. Zwölf Abschnitte, jeder teurer als der vorige. Bezahlt wird aus allen Lagern zusammen.',
        zeilen: fertig ? [] : [['Abschnitt', `${r.tor + 1} von ${TOR_ABSCHNITTE}`], [postenName(p.teil, 'eis'), `${r.vorrat(p.teil)} von ${p.menge}`], ['Kernenergie', `${Math.floor(r.kernStrom)} von ${p.mw} MW`]],
        knopf: fertig ? 'Durch das Tor fliegen' : grund ?? 'Abschnitt bauen',
        an: fertig || !grund,
        tu: () => {
          if (fertig) { r.durchsTor(); this.system = r.system; this.wahl = 'eis'; } else r.baueTor();
          this.gebaut();
        },
      };
    }
    const id = this.wahl, p = PLANETEN[id], f = r.auf(id, s), zeilen: [string, string][] = [['Nur hier', p.nurHier], ['Bonus', p.bonus]];
    if (f) {
      zeilen.push(['Schächte am Kern', `${f.fertigeSchaechte} von ${f.w.schaechte}`], ['Strom', `${zahl(f.strom.angebot)} MW`], ['Im Lager', `${f.lager.barren} ${p.waren.barren}`]);
      return { name: f.name, text: p.text, zeilen, knopf: f === r.aktiv ? 'Zurück zur Fabrik' : 'Hierher wechseln', an: true, tu: () => this.wechsle(f, false) };
    }
    const grund = r.flugHindernis(id), start = r.startort;
    zeilen.push(['Flug', r.angekommen ? 'Dein Schiff ist schon da' : (Object.entries(start.flugLadung) as [Ware, number][]).map(([w, n]) => `${n} ${postenName(w, start.id, n)}`).join(', ')]);
    return {
      name: planetName(id, s), text: p.text, zeilen, an: !grund && !this.flug,
      knopf: this.flug ? 'Das Schiff ist unterwegs' : grund ?? (r.angekommen ? 'Hier landen' : 'Hinfliegen'),
      tu: () => {
        this.flug = { von: r.angekommen ? 'tor' : start.id, nach: id, t: 0 };
        if (this.ruhig) this.lande();
      },
    };
  }

  private lande() {
    const ziel = this.flug!.nach, neu = this.hole()?.fliege(ziel);
    this.flug = null;
    if (neu) this.wechsle(neu, true);
    else this.takt();
  }

  // ---------- Bild ----------
  male(t: number, dt: number) {
    const r = this.hole();
    if (!r || !this.offen) return;
    const x = $<HTMLCanvasElement>('himmelbild').getContext('2d')!, { breite: B, hoehe: H, mass: D } = this;
    if (this.ruhig) t = 0;
    x.clearRect(0, 0, B, H);
    for (const [a, b, c] of this.sterne) dot(x, a * B, b * H, 0.5 + c, `rgba(255,240,225,${0.3 + 0.5 * Math.abs(Math.sin(t * 0.6 + c * 30))})`);
    const [mx, my] = this.ort('tor'), hier = PLANET_IDS.map((id) => r.auf(id, this.system)).filter((f) => !!f);
    for (const f of hier) {
      if (f.kernZeit === null) continue;
      const [a, b] = this.ort(f.id);
      x.strokeStyle = '#ffb04a'; x.lineWidth = 3; x.setLineDash([3, 11]); x.lineCap = 'round'; x.lineDashOffset = -t * 22;
      x.beginPath(); x.moveTo(a, b); x.lineTo(mx, my); x.stroke(); x.setLineDash([]);
    }
    this.frachter(x, r, hier, t);
    this.tor(x, mx, my, D * 0.36, this.system === r.system ? r.tor : TOR_ABSCHNITTE, t);
    for (const id of PLANET_IDS) {
      const [a, b] = this.ort(id), f = r.auf(id, this.system);
      x.drawImage(kugel(id, D * 1.04 * Math.min(2, devicePixelRatio || 1), t + 20, false, this.system) ?? this.planeten![id], a - D * 0.52, b - D * 0.52, D * 1.04, D * 1.04);
      if (!f) dot(x, a, b, D * 0.425, '#18111f8c');
      if (f?.kernZeit != null) { x.strokeStyle = C.gold; x.lineWidth = 4; x.beginPath(); x.arc(a, b, D * 0.445, 0, TAU); x.stroke(); }
    }
    if (!this.flug) return;
    this.flug.t += dt / 2.2;
    const [a, b] = this.ort(this.flug.von), [c, d] = this.ort(this.flug.nach), q = Math.min(1, this.flug.t), s = q * q * (3 - 2 * q);
    this.schiff(x, mix(a, c, s), mix(b, d, s) - Math.sin(q * Math.PI) * 30, Math.atan2(d - b, c - a));
    if (q >= 1) this.lande();
  }

  /** Kleine Frachtschiffe auf jeder Strecke, die ein Raumfrachter fliegt. */
  private frachter(x: Stift, r: Reise, hier: Fabrik[], t: number) {
    hier.forEach((f, i) => {
      const ziele = new Set(f.gebaeude.filter((g) => g.typ === 'frachter').map((g) => r.suche(f.frachtZiel(g) ?? '')));
      for (const z of ziele) {
        if (!z || z.system !== this.system) continue;
        const [a, b] = this.ort(f.id), [c, d] = this.ort(z.id), cx = (a + c) / 2 + (d - b) * 0.12, cy = (b + d) / 2 - (c - a) * 0.14;
        x.strokeStyle = '#fff5'; x.lineWidth = 2; x.setLineDash([7, 7]); x.beginPath(); x.moveTo(a, b); x.quadraticCurveTo(cx, cy, c, d); x.stroke(); x.setLineDash([]);
        const s = (t * 0.12 + i * 0.3) % 1, u = 1 - s;
        x.save(); x.translate(u * u * a + 2 * u * s * cx + s * s * c, u * u * b + 2 * u * s * cy + s * s * d);
        const s2 = Math.min(1, s + 0.01), u2 = 1 - s2, px = u * u * a + 2 * u * s * cx + s * s * c, py = u * u * b + 2 * u * s * cy + s * s * d;
        x.rotate(Math.atan2(u2 * u2 * b + 2 * u2 * s2 * cy + s2 * s2 * d - py, u2 * u2 * a + 2 * u2 * s2 * cx + s2 * s2 * c - px) + Math.PI / 2);
        if (maleSchiff3d(x, 30)) { x.restore(); continue; }
        x.fillStyle = C.ivory; rr(x, -8, -5, 16, 10, 3); x.fill(); x.fillStyle = C.red; x.fillRect(-3, -5, 6, 10); x.restore();
      }
    });
  }

  private tor(x: Stift, mx: number, my: number, R: number, n: number, t: number) {
    if (n) {
      const g = x.createRadialGradient(mx, my, 0, mx, my, R * 1.7);
      g.addColorStop(0, `rgba(255,190,90,${0.1 + n * 0.05})`);
      g.addColorStop(1, '#ff8a3400');
      x.fillStyle = g; x.fillRect(mx - R * 2, my - R * 2, R * 4, R * 4);
    }
    x.save(); x.translate(mx, my);
    const gemalt = maleTor3d(x, R, n, TOR_ABSCHNITTE, t);
    x.restore();
    if (gemalt) return;
    if (n >= TOR_ABSCHNITTE) for (let k = 5; k > 0; k--) dot(x, mx, my, R * 0.17 * k * (1 + 0.03 * Math.sin(t * 3 + k)), ['#fff7d8', '#ffe08a', '#ffb04a', '#e2501b', '#8f2a13'][k - 1]);
    for (let k = 0; k < TOR_ABSCHNITTE; k++) {
      const a = (k * TAU) / 12 - TAU / 4 + 0.04, e = a + TAU / 12 - 0.08, da = k < n;
      x.lineCap = 'butt';
      x.strokeStyle = da ? C.steelS : '#4a3d54'; x.lineWidth = R * 0.3; x.beginPath(); x.arc(mx, my, R, a, e); x.stroke();
      if (!da) continue;
      x.strokeStyle = C.ivory; x.lineWidth = R * 0.18; x.beginPath(); x.arc(mx, my, R * 1.03, a, e); x.stroke();
      dot(x, mx + Math.cos((a + e) / 2) * R, my + Math.sin((a + e) / 2) * R, R * 0.065, C.red);
    }
  }

  private schiff(x: Stift, a: number, b: number, w: number) {
    x.save(); x.translate(a, b); x.rotate(w + Math.PI / 2); x.scale(20, 20);
    x.fillStyle = C.hot; x.beginPath(); x.moveTo(-0.35, 1); x.lineTo(0, 2.1); x.lineTo(0.35, 1); x.fill();
    if (maleSchiff3d(x, 3.2)) { x.restore(); return; }
    x.fillStyle = C.red; x.beginPath(); x.moveTo(-0.95, 1.15); x.lineTo(-0.3, 0); x.lineTo(0.3, 0); x.lineTo(0.95, 1.15); x.fill();
    x.fillStyle = C.ivory; x.beginPath(); x.moveTo(0, -1.5); x.quadraticCurveTo(0.75, -0.5, 0.45, 1.05); x.lineTo(-0.45, 1.05); x.quadraticCurveTo(-0.75, -0.5, 0, -1.5); x.fill();
    dot(x, 0, -0.35, 0.24, '#2f6d86'); x.restore();
  }
}
