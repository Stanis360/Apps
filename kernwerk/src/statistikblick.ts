import { postenName, zahl } from './daten';
import type { Ware } from './daten';
import type { Fabrik } from './fabrik';
import { malePosten } from './forschungsblick';
import { ABSCHNITT, ABSCHNITTE } from './statistik';

const $ = (id: string) => document.getElementById(id)!;
const B = 560, H = 170, L = 46, U = 22, O = 8;
/** Glatte Obergrenze für die Achse: 1, 2 oder 5 mal eine Zehnerpotenz. */
const rund = (n: number) => { const z = 10 ** Math.floor(Math.log10(Math.max(n, 1))); return [1, 2, 5, 10].map((k) => k * z).find((k) => k >= n)!; };

/** Tafel mit Stromverlauf und Warenbilanz der letzten zehn Minuten. */
export class Statistikblick {
  offen = false;
  private stand = '';
  private zeiger: number | null = null;

  constructor(private readonly fabrik: () => Fabrik | null) {
    const bild = $('stbild');
    bild.addEventListener('pointermove', (e) => {
      const r = bild.getBoundingClientRect();
      this.zeiger = Math.round(((((e.clientX - r.left) / r.width) * B - L) / (B - L)) * (ABSCHNITTE - 1));
      this.zeichneStrom(this.fabrik()!);
    });
    bild.addEventListener('pointerleave', () => { this.zeiger = null; this.zeichneStrom(this.fabrik()!); });
  }

  zeige(offen: boolean) { this.offen = offen; this.stand = ''; $('statistik').hidden = !offen; this.takt(); }

  takt() {
    const f = this.fabrik();
    if (!this.offen || !f) return;
    const v = f.statistik.verlauf, stand = `${f.ort} ${v.length} ${v.length && v.indexOf(v[v.length - 1])} ${Math.floor(f.zeit / ABSCHNITT)}`;
    if (stand === this.stand) return;
    this.stand = stand;
    $('stleer').hidden = v.length > 0;
    $('stinhalt').hidden = !v.length;
    if (!v.length) return;
    this.zeichneStrom(f);
    this.zeichneWaren(f);
  }

  private zeichneStrom(f: Fabrik) {
    const v = f.statistik.verlauf;
    if (!v.length) return;
    const max = rund(Math.max(...v.map((a) => Math.max(a.angebot, a.bedarf)))), ab = ABSCHNITTE - v.length;
    const x = (i: number) => L + (i / (ABSCHNITTE - 1)) * (B - L - 6), y = (n: number) => O + (1 - n / max) * (H - U - O);
    const linie = (was: 'angebot' | 'bedarf') => v.map((a, i) => `${i ? 'L' : 'M'}${x(ab + i).toFixed(1)} ${y(a[was]).toFixed(1)}`).join('');
    const i = this.zeiger === null ? null : Math.min(ABSCHNITTE - 1, Math.max(ab, this.zeiger)), a = i === null ? v[v.length - 1] : v[i - ab];
    const s = ((ABSCHNITTE - 1 - (i ?? ABSCHNITTE - 1)) * ABSCHNITT) / 60;
    $('stbild').innerHTML = [0, max / 2, max].map((n) => `<path d="M${L} ${y(n)}H${B}" stroke="#d9ccb6"/><text x="${L - 8}" y="${y(n) + 4}" text-anchor="end">${zahl(n, n % 1 ? 1 : 0)}</text>`).join('')
      + [[0, 'vor 10 Minuten', 'start'], [(ABSCHNITTE - 1) / 2, 'vor 5 Minuten', 'middle'], [ABSCHNITTE - 1, 'jetzt', 'end']].map(([k, t, wo]) => `<text x="${x(k as number)}" y="${H - 4}" text-anchor="${wo}">${t}</text>`).join('')
      + (i === null ? '' : `<path d="M${x(i)} ${O}V${H - U}" stroke="#6b5d66"/>`)
      + (['bedarf', 'angebot'] as const).map((was) => `<path class="${was}" d="${linie(was)}"/><circle class="${was}" cx="${x(i ?? ABSCHNITTE - 1)}" cy="${y(a[was])}" r="4.5"/>`).join('');
    $('stlegende').innerHTML = `<span><i class="angebot"></i>Erzeugt <b>${zahl(a.angebot)} MW</b></span><span><i class="bedarf"></i>Gebraucht <b>${zahl(a.bedarf)} MW</b></span><small>${i === null || s < 0.1 ? 'jetzt' : `vor ${zahl(s)} Minuten`}</small>`;
  }

  private zeichneWaren(f: Fabrik) {
    const st = f.statistik, je = (w: Ware) => [st.jeMinute(w, 'erzeugt'), st.jeMinute(w, 'verbraucht')];
    const zeilen = st.waren.map((w) => ({ w, je: je(w) })).sort((a, b) => b.je[0] - a.je[0]), max = Math.max(1, ...zeilen.flatMap((z) => z.je));
    const n = (z: number) => zahl(z, z < 10 && z % 1 ? 1 : 0);
    $('stwaren').innerHTML = zeilen.map(({ w, je: [e, v] }) => `<tr><th scope="row"><canvas data-w="${w}"></canvas>${postenName(w, f.id)}</th><td class="b"><i class="angebot" style="width:${(e / max) * 100}%"></i><i class="bedarf" style="width:${(v / max) * 100}%"></i></td><td>${n(e)}</td><td>${n(v)}</td></tr>`).join('');
    for (const c of $('stwaren').querySelectorAll('canvas')) malePosten(c, c.dataset.w as Ware, f.id);
  }
}
