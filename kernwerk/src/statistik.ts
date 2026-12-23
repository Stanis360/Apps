import type { Ware } from './daten';

/** Länge eines Abschnitts in Spielsekunden und Zahl der gemerkten Abschnitte: zusammen die letzten zehn Minuten. */
export const ABSCHNITT = 10;
export const ABSCHNITTE = 60;

type Zaehler = Partial<Record<Ware, number>>;
export interface Abschnitt { erzeugt: Zaehler; verbraucht: Zaehler; angebot: number; bedarf: number }

/** Was eine Fabrik in den letzten zehn Minuten hergestellt und verbraucht hat. Beginnt nach jedem Laden neu. */
export class Statistik {
  /** Fertige Abschnitte, der älteste zuerst. */
  readonly verlauf: Abschnitt[] = [];
  private jetzt: Abschnitt = { erzeugt: {}, verbraucht: {}, angebot: 0, bedarf: 0 };
  private zeit = 0;

  erzeuge(w: Ware, n = 1): void { this.jetzt.erzeugt[w] = (this.jetzt.erzeugt[w] ?? 0) + n; }
  verbrauche(w: Ware, n = 1): void { this.jetzt.verbraucht[w] = (this.jetzt.verbraucht[w] ?? 0) + n; }

  schritt(dt: number, angebot: number, bedarf: number): void {
    this.jetzt.angebot += angebot * dt;
    this.jetzt.bedarf += bedarf * dt;
    if ((this.zeit += dt) < ABSCHNITT) return;
    this.jetzt.angebot /= this.zeit;
    this.jetzt.bedarf /= this.zeit;
    this.verlauf.push(this.jetzt);
    if (this.verlauf.length > ABSCHNITTE) this.verlauf.shift();
    this.jetzt = { erzeugt: {}, verbraucht: {}, angebot: 0, bedarf: 0 };
    this.zeit = 0;
  }

  /** Durchschnitt je Minute über die letzten zwei Minuten. */
  jeMinute(w: Ware, art: 'erzeugt' | 'verbraucht'): number {
    const l = this.verlauf.slice(-12);
    return l.length ? (l.reduce((n, a) => n + (a[art][w] ?? 0), 0) / l.length) * (60 / ABSCHNITT) : 0;
  }
  /** Alle Waren, die in den letzten zehn Minuten vorkamen. */
  get waren(): Ware[] {
    return [...new Set(this.verlauf.flatMap((a) => [...Object.keys(a.erzeugt), ...Object.keys(a.verbraucht)]))] as Ware[];
  }
}
