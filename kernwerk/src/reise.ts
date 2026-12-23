import { HUELLWELTEN, PLANETEN, PLANET_IDS, TEILE, TORWELTEN, postenName, planetName } from './daten';
import type { PlanetId, Posten, TeilId, Ware } from './daten';
import { Fabrik } from './fabrik';
import { finde, forschungsKosten, giltUeberall } from './forschung';
import type { Boni, Stand } from './forschung';

/** Diese Teile brauchen Metalle von zwei Planeten. Das Sternentor verbaut sie in Vierergruppen. */
export const TORTEILE: { teil: TeilId; aus: [PlanetId, PlanetId]; wozu: string }[] = [
  { teil: 'formfeder', aus: ['eis', 'lava'], wozu: 'Für Fabrik und Kernbohrer' },
  { teil: 'kernrechner', aus: ['wueste', 'lava'], wozu: 'Für Labore und Teilewerke' },
  { teil: 'grosszelle', aus: ['salz', 'eis'], wozu: 'Für Akkus und Kraftwerke' },
];
export const TOR_ABSCHNITTE = 12;
/** Aus diesen Teilen besteht die Sternenhülle, je sechs Abschnitte lang. */
export const HUELLTEILE: typeof TORTEILE = [
  { teil: 'lichtsegel', aus: ['pilz', 'kristall'], wozu: 'Für die ersten Abschnitte der Sternenhülle' },
  { teil: 'blitzkern', aus: ['sturm', 'kristall'], wozu: 'Für die mittleren Abschnitte der Sternenhülle' },
  { teil: 'quantenkern', aus: ['ruinen', 'sturm'], wozu: 'Für die letzten Abschnitte der Sternenhülle' },
];
export const HUELL_ABSCHNITTE = 18;
/** Was das neueste Sonnensystem vom Spieler verlangt. */
export type Ziel = 'tor' | 'huelle';
/** Die anderen Planeten rechnen mit halb so vielen, doppelt so langen Schritten. */
const FERN = 2;

/** Alle Planeten eines Spielstands. Sie laufen gleichzeitig, einer davon ist zu sehen. */
export class Reise {
  fabriken: Fabrik[];
  aktiv: Fabrik;
  /** Neuestes Sonnensystem und fertige Abschnitte seines Sternentors oder seiner Sternenhülle. */
  system = 1;
  tor = 0;
  /** Teile, die im laufenden Abschnitt der Sternenhülle schon angekommen sind. */
  geladen = 0;
  private takte = 0;
  private boniText = '';

  constructor(erste: Fabrik, weitere: Fabrik[] = []) {
    this.aktiv = erste;
    this.fabriken = [erste, ...weitere];
    this.gleicheWissenAb();
    this.gleicheAb();
  }

  suche(ort: string): Fabrik | undefined { return this.fabriken.find((f) => f.ort === ort); }
  auf(id: PlanetId, system = this.system): Fabrik | undefined { return this.fabriken.find((f) => f.id === id && f.system === system); }
  hatKern(id: PlanetId, system = this.system): boolean { return (this.auf(id, system)?.kernZeit ?? null) !== null; }

  /** Tor- und Hüllsysteme wechseln sich ab. In älteren Spielständen kamen hinter dem Tor noch einmal dieselben Planeten. */
  zielVon(system: number): Ziel {
    const da = this.fabriken.find((f) => f.system === system);
    if (da) return TORWELTEN.includes(da.id) ? 'tor' : 'huelle';
    return system > 1 && this.zielVon(system - 1) === 'tor' ? 'huelle' : 'tor';
  }
  get ziel(): Ziel { return this.zielVon(this.system); }
  planeten(system = this.system): PlanetId[] { return this.zielVon(system) === 'tor' ? TORWELTEN : HUELLWELTEN; }
  get abschnitte(): number { return this.ziel === 'tor' ? TOR_ABSCHNITTE : HUELL_ABSCHNITTE; }

  schritt(dt: number): void {
    this.aktiv.schritt(dt);
    if (++this.takte % FERN) return;
    for (const f of this.fabriken) if (f !== this.aktiv) f.schritt(dt * FERN);
    this.gleicheAb();
  }

  // ---------- Abgleich ----------
  /** Verteilt Boni, Funkstrom, Fracht und neue Forschung auf alle Planeten. */
  gleicheAb(): void {
    const { fabriken } = this;
    for (const f of fabriken) if (f.geschossen) this.trifft(f.geschossen, f);
    const fertig = { tor: 0, huelle: 0 };
    for (let s = 1; s < this.system; s++) { const z = this.zielVon(s); fertig[z] += z === 'tor' ? TOR_ABSCHNITTE : HUELL_ABSCHNITTE; }
    fertig[this.ziel] += this.tor;
    const gelandet = fabriken.filter((f) => f.system === this.system).length, grund = this.huellHindernis();
    const boni: Boni = {};
    let kerne = 0, funk = 0;
    for (const f of fabriken) {
      funk += f.ueberschuss;
      if (f.kernZeit === null) continue;
      kerne++;
      boni[f.id] = (boni[f.id] ?? 0) + (f.fertigeSchaechte >= 12 ? 2 : 1);
    }
    const text = JSON.stringify(boni) + fabriken.length;
    for (const f of fabriken) {
      if (text !== this.boniText) {
        f.boni = boni;
        f.anderer.orte = fabriken.filter((o) => o !== f).map((o) => o.ort);
        f.neueWerte();
      }
      f.anderer.kerne = kerne - (f.kernZeit === null ? 0 : 1);
      Object.assign(f.anderer, fertig, { system: this.system, gelandet, stand: this.tor });
      f.anderer.grund = f.system === this.system ? grund ?? '' : 'Die Sternenhülle entsteht um eine andere Sonne. Bau das Katapult im neuesten Sonnensystem.';
      f.anderer.bedarf = f.anderer.grund ? null : this.huellPreis.teil;
      // Jeder gibt seinen Überschuss zu gleichen Teilen an alle anderen ab.
      f.anderer.funk = fabriken.length > 1 ? (funk - f.ueberschuss) / (fabriken.length - 1) : 0;
      for (const { ziel, ladung } of f.versandt.splice(0)) this.liefere(f, this.suche(ziel) ?? f, ladung);
    }
    this.boniText = text;
    if (fabriken.some((f) => f.neu)) this.gleicheWissenAb();
  }

  private liefere(von: Fabrik, nach: Fabrik, ladung: Partial<Record<Ware, number>>): void {
    for (const [w, n] of Object.entries(ladung)) nach.lager[w === 'barren' && nach.id !== von.id ? PLANETEN[von.id].metall : (w as Posten)] += n;
  }

  /** Die ersten drei Äste der Forschung und alle Leistungsstufen gelten überall. */
  private gleicheWissenAb(): void {
    const forschung: Stand = {}, leistung: Stand = {};
    for (const f of this.fabriken) {
      for (const [k, n] of Object.entries(f.forschung)) if (giltUeberall(k)) forschung[k] = Math.max(forschung[k] ?? 0, n);
      for (const [k, n] of Object.entries(f.leistung)) leistung[k] = Math.max(leistung[k] ?? 0, n);
    }
    for (const f of this.fabriken) {
      const lauf = f.forscht && finde(f.id, f.forscht.key);
      // Kam ein anderer Planet zuvor, gibt es das Material zurück. Endlose Stufen laufen weiter.
      if (lauf && giltUeberall(lauf.f.key) && lauf.r < 11 && forschung[lauf.f.key]) {
        for (const [p, n] of Object.entries(forschungsKosten(f.id, f.forschung, lauf.r, lauf.a))) f.lager[p as Posten] += n;
        f.forscht = null;
      }
      Object.assign(f.forschung, forschung);
      Object.assign(f.leistung, leistung);
      f.neu = false;
      f.neueWerte();
    }
  }

  // ---------- Flug ----------
  /** Im neuesten Sonnensystem steht noch keine Fabrik: Das Schiff kommt gerade durch das Tor. */
  get angekommen(): boolean { return !this.fabriken.some((f) => f.system === this.system); }
  private rampe(): { f: Fabrik; g: Fabrik['gebaeude'][number] } | null {
    for (const f of [this.aktiv, ...this.fabriken]) {
      const g = f.system === this.system && f.gebaeude.find((g) => f.startbereit(g));
      if (g) return { f, g };
    }
    return null;
  }
  flugHindernis(id: PlanetId): string | null {
    if (!this.planeten().includes(id)) return 'Dieser Planet liegt in einem anderen Sonnensystem';
    if (this.auf(id)) return 'Hier bist du schon gelandet';
    if (this.angekommen) return null;
    const offen = this.fabriken.find((f) => f.system === this.system && f.kernZeit === null);
    if (offen) return `Erreiche zuerst den Kern vom ${planetName(offen.id, offen.system, 'en')}`;
    if (this.rampe()) return null;
    return this.fabriken.some((f) => f.anzahl('rampe')) ? 'Belade zuerst deine Startrampe' : 'Bau zuerst eine Startrampe';
  }
  /** Von diesem Planeten startet das Schiff. */
  get startort(): Fabrik { return this.rampe()?.f ?? this.aktiv; }

  /** Landet auf einem neuen Planeten. Die Ladung der Startrampe liegt dort im Lager. */
  fliege(id: PlanetId): Fabrik | null {
    if (this.flugHindernis(id)) return null;
    const neu = new Fabrik(id, this.system), start = this.angekommen ? null : this.rampe();
    const ladung = start ? start.g.eingang : neu.flugLadung;
    for (const [w, n] of Object.entries(ladung)) neu.lager[w as Posten] += n;
    if (start) start.g.eingang = {};
    this.fabriken.push(neu);
    this.aktiv = neu;
    this.gleicheWissenAb();
    this.gleicheAb();
    return neu;
  }

  // ---------- Sternentor ----------
  get torPreis(): { teil: TeilId; aus: [PlanetId, PlanetId]; menge: number; mw: number } {
    const n = Math.min(this.tor, TOR_ABSCHNITTE - 1), { teil, aus } = TORTEILE[Math.floor(n / 4)];
    return { teil, aus, menge: 50 * (n + 1) * this.system, mw: 100 * (n + 1) * this.system };
  }
  /** So viele Stück liegen in den Lagern aller Planeten zusammen. */
  vorrat(p: Posten): number { return this.fabriken.reduce((n, f) => n + f.lager[p], 0); }
  get kernStrom(): number { return this.fabriken.reduce((n, f) => n + f.kernStrom, 0); }
  torHindernis(): string | null {
    if (this.ziel !== 'tor') return 'Hier entsteht eine Sternenhülle';
    if (this.tor >= TOR_ABSCHNITTE) return 'Das Sternentor ist fertig';
    const p = this.torPreis, kern = p.aus.find((id) => !this.hatKern(id));
    if (kern) return `Erreiche zuerst den Kern vom ${planetName(kern, this.system, 'en')}`;
    const fehlt = p.menge - this.vorrat(p.teil);
    if (fehlt > 0) return `Dir fehlen ${fehlt} ${fehlt === 1 ? TEILE[p.teil].name : postenName(p.teil, 'eis')}`;
    const mw = Math.ceil(p.mw - this.kernStrom);
    return mw > 0 ? `Dir fehlen ${mw} MW Kernenergie` : null;
  }
  baueTor(): boolean {
    if (this.torHindernis()) return false;
    const { teil, menge } = this.torPreis;
    let rest = menge;
    for (const f of this.fabriken) {
      const n = Math.min(rest, f.lager[teil]);
      f.lager[teil] -= n;
      rest -= n;
    }
    this.tor++;
    this.gleicheAb();
    return true;
  }
  // ---------- Sternenhülle ----------
  get huellPreis(): { teil: TeilId; aus: [PlanetId, PlanetId]; menge: number } {
    const n = Math.min(this.tor, HUELL_ABSCHNITTE - 1), { teil, aus } = HUELLTEILE[Math.floor(n / 6)];
    return { teil, aus, menge: Math.round((20 + 10 * n) * Math.max(1, this.system / 2)) };
  }
  /** Grund, warum die Sternenhülle gerade keine Teile aufnimmt, oder null. */
  huellHindernis(): string | null {
    if (this.ziel !== 'huelle') return 'Eine Sternenhülle entsteht erst hinter dem Sternentor.';
    if (this.tor >= HUELL_ABSCHNITTE) return 'Die Sternenhülle ist fertig. Flieg auf der Sternenkarte zum nächsten Stern.';
    const kern = this.huellPreis.aus.find((id) => !this.hatKern(id));
    return kern ? `Erreiche zuerst den Kern vom ${planetName(kern, this.system, 'en')}.` : null;
  }
  /** Verbaut verschossene Teile. Was über einen Abschnitt hinausgeht, zählt für den nächsten mit demselben Teil. */
  private trifft(n: number, von: Fabrik): void {
    von.geschossen = 0;
    if (this.huellHindernis()) return;
    this.geladen += n;
    while (this.tor < HUELL_ABSCHNITTE && this.geladen >= this.huellPreis.menge) {
      const { teil, menge } = this.huellPreis;
      this.geladen -= menge;
      this.tor++;
      if (this.tor >= HUELL_ABSCHNITTE || this.huellPreis.teil !== teil) { von.lager[teil] += this.geladen; this.geladen = 0; }
    }
  }

  /** Fliegt durch das fertige Tor oder mit der Kraft der fertigen Hülle weiter. Alle alten Planeten und Boni bleiben. */
  durchsTor(): boolean {
    if (this.tor < this.abschnitte) return false;
    this.system++;
    this.tor = this.geladen = 0;
    this.gleicheAb();
    return true;
  }
}

/** Zerlegt „eis2“ in Planet und Sonnensystem. */
export function liesOrt(ort: unknown): [PlanetId, number] | null {
  const m = typeof ort === 'string' && /^([a-z]+?)(\d+)?$/.exec(ort);
  return m && PLANET_IDS.includes(m[1] as PlanetId) ? [m[1] as PlanetId, Number(m[2] ?? 1)] : null;
}
