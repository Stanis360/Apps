import { Color } from 'three';
import { PLANETEN, PLANET_IDS, ROHRE, TEILE, planetName, postenName, zahl } from './daten';
import type { PlanetId, Ware } from './daten';
import type { Fabrik } from './fabrik';
import { mix } from './figuren';
import { malePosten } from './forschungsblick';
import { TORTEILE, TOR_ABSCHNITTE } from './reise';
import type { Reise } from './reise';
import type { Weltall } from './welt/weltall';

const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;
const LAGE: Record<PlanetId, [number, number]> = { eis: [0.2, 0.25], lava: [0.8, 0.25], wueste: [0.2, 0.75], salz: [0.8, 0.75] };
type Wahl = PlanetId | 'tor';
const ENERGIE = new Color(3.4, 1.5, 0.35), SPUR = new Color(2.6, 1.2, 0.4), BAHN = new Color(0.35, 0.4, 0.55);

/** Vollbild mit allen Planeten, dem Sternentor, den neuen Teilen und den Boni. */
export class Sternenkarte {
  offen = false;
  private wahl: Wahl = 'eis';
  /** Welches Sonnensystem zu sehen ist. */
  private system = 1;
  private flug: { von: PlanetId | 'tor'; nach: PlanetId; t: number } | null = null;
  private bild = '';
  private readonly knoten = {} as Record<Wahl, HTMLButtonElement>;
  private breite = 0;
  private hoehe = 0;
  private mass = 0;

  constructor(private readonly hole: () => Reise | null, private readonly wechsle: (f: Fabrik, neu: boolean) => void, private readonly gebaut: () => void, private readonly ruhig: boolean, private readonly bildnis: (id: PlanetId) => HTMLCanvasElement) {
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
    this.system = r.angekommen ? r.system : r.aktiv.system;
    this.wahl = r.aktiv.system === this.system ? r.aktiv.id : 'eis';
    $('sseite').scrollTo(0, 0);
    this.groesse();
    this.takt();
  }

  groesse() {
    if (!this.offen) return;
    this.breite = $('himmel').clientWidth;
    this.hoehe = $('himmel').clientHeight;
    this.mass = Math.min(this.breite * 0.32, this.hoehe * 0.36, 280);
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
    $('boni').querySelectorAll('canvas').forEach((c, i) => c.getContext('2d')!.drawImage(this.bildnis(PLANET_IDS[i]), 0, 0, 120, 120));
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
  /** Zeichnet alles ins All. Eine Einheit ist ein Bildpunkt, so sitzen Planeten und Knöpfe übereinander. */
  male(all: Weltall, t: number, dt: number) {
    const r = this.hole();
    if (!r || !this.offen) return;
    const D = this.mass;
    all.beginne(this.ruhig ? 0 : t);
    const [mx, my] = this.ort('tor'), hier = PLANET_IDS.map((id) => r.auf(id, this.system)).filter((f) => !!f);
    for (const f of hier) {
      if (f.kernZeit === null) continue;
      // Energie fließt vom Kern zum Tor.
      const [a, b] = this.ort(f.id);
      for (let i = 0; i < 46; i++) { const q = (i / 46 + t * 0.09) % 1, w = Math.sin(q * 26 - t * 2) * 5 * Math.sin(q * Math.PI); all.licht(mix(a, mx, q), mix(b, my, q) + w, -20 + w, 1.4 + 1.6 * (i % 4 === 0 ? 1 : 0), ENERGIE); }
    }
    this.frachter(all, r, hier, t);
    all.sternentor(mx, my, D * 0.36, this.system === r.system ? r.tor : TOR_ABSCHNITTE);
    for (const id of PLANET_IDS) {
      const [a, b] = this.ort(id), f = r.auf(id, this.system);
      all.globus(id, this.system, a, b, D * 0.4, { f, dunkel: !f });
      if (f?.kernZeit != null) all.ring(a, b, D * 0.5);
    }
    if (this.flug) {
      this.flug.t += dt / 3;
      const [a, b] = this.ort(this.flug.von), [c, d] = this.ort(this.flug.nach), q = Math.min(1, this.flug.t), s = q * q * (3 - 2 * q), hoch = (u: number) => Math.sin(u * Math.PI) * D * 0.55;
      for (let i = 1; i < 26; i++) { const u = s - i * 0.012; if (u > 0) all.licht(mix(a, c, u), mix(b, d, u), hoch(u), 2.4 * (1 - i / 26), SPUR); }
      const e = Math.min(1, s + 0.01);
      all.schiff(mix(a, c, s), mix(b, d, s), hoch(s), mix(a, c, e) - mix(a, c, e - 0.02), mix(b, d, e) - mix(b, d, e - 0.02), 15 * (0.35 + Math.sin(q * Math.PI) * 0.9));
    }
    all.male();
    if (this.flug && this.flug.t >= 1) this.lande();
  }

  /** Kleine Frachtschiffe auf jeder Strecke, die ein Raumfrachter fliegt. */
  private frachter(all: Weltall, r: Reise, hier: Fabrik[], t: number) {
    hier.forEach((f, i) => {
      const ziele = new Set(f.gebaeude.filter((g) => g.typ === 'frachter').map((g) => r.suche(f.frachtZiel(g) ?? '')));
      for (const z of ziele) {
        if (!z || z.system !== this.system) continue;
        const [a, b] = this.ort(f.id), [c, d] = this.ort(z.id), cx = (a + c) / 2 + (d - b) * 0.12, cy = (b + d) / 2 - (c - a) * 0.14;
        const auf = (s: number): [number, number] => { const u = 1 - s; return [u * u * a + 2 * u * s * cx + s * s * c, u * u * b + 2 * u * s * cy + s * s * d]; };
        for (let k = 0; k < 34; k++) all.licht(...auf(k / 33), -30, 1.1, BAHN);
        const s = (t * 0.09 + i * 0.3) % 1, [x, y] = auf(s), [u, v] = auf(Math.min(1, s + 0.01));
        all.schiff(x, y, 20, u - x, v - y, 6.5);
      }
    });
  }
}
