import { AUFTRAG_AB, AUFTRAG_FRIST, kunde } from './auftraege';
import type { Auftrag } from './auftraege';
import { postenName } from './daten';
import type { Posten } from './daten';
import type { Fabrik } from './fabrik';
import { malePosten } from './forschungsblick';

const $ = (id: string) => document.getElementById(id)!;

/** Tafel mit den Bestellungen aus dem All. */
export class Auftragsblick {
  offen = false;
  private stand = '';
  constructor(private readonly fabrik: () => Fabrik | null, private readonly liefere: (a: Auftrag) => void) {}
  zeige(offen: boolean) { this.offen = offen; this.stand = ''; $('auftraege').hidden = !offen; this.takt(); }
  takt() {
    const f = this.fabrik();
    if (!f) return;
    const bereit = f.auftraege.filter((a) => f.lager[a.was] >= a.menge).length, zeichen = $('kazahl');
    zeichen.hidden = !f.auftraege.length;
    zeichen.textContent = String(f.auftraege.length);
    zeichen.classList.toggle('bereit', bereit > 0);
    if (!this.offen) return;
    const stand = f.ort + f.auftraege.map((a) => `${a.nr} ${Math.min(a.menge, f.lager[a.was])} ${Math.ceil((a.bis - f.zeit) / 5)}`).join() + f.erledigt + (f.geliefert.barren >= AUFTRAG_AB);
    if (stand === this.stand) return;
    this.stand = stand;
    $('auleer').hidden = f.auftraege.length > 0;
    $('auleer').textContent = f.geliefert.barren < AUFTRAG_AB ? `Bring erst ${AUFTRAG_AB} Barren per Band in die Kapsel. Dann wird man auf dich aufmerksam.` : 'Gerade wartet niemand auf Ware. Der nächste Funkspruch kommt bald.';
    $('auzahl').textContent = f.erledigt ? `Bisher ausgeliefert: ${f.erledigt}` : '';
    const posten = (p: Posten, n: number) => `<span class="posten"><canvas data-w="${p}"></canvas>${n} ${postenName(p, f.id, n)}</span>`;
    $('auliste').innerHTML = f.auftraege.map((a) => {
      const da = Math.min(a.menge, f.lager[a.was]), rest = Math.max(0, a.bis - f.zeit);
      return `<li><h3>${kunde(a)}</h3><small>noch ${Math.floor(rest / 60)}:${String(Math.floor(rest % 60)).padStart(2, '0')} Minuten</small>
        <p>Braucht ${posten(a.was, a.menge)}</p><p>Zahlt ${(Object.entries(a.lohn) as [Posten, number][]).map(([p, n]) => posten(p, n)).join(' ')}</p>
        <div class="fuell"><i style="width:${(da / a.menge) * 100}%"></i></div><button data-nr="${a.nr}" ${da < a.menge ? 'disabled' : ''}>${da < a.menge ? `${da} von ${a.menge} im Lager` : 'Ausliefern'}</button><i class="frist" style="width:${(rest / AUFTRAG_FRIST) * 100}%"></i></li>`;
    }).join('');
    for (const c of $('auliste').querySelectorAll('canvas')) malePosten(c, c.dataset.w as Posten, f.id);
    for (const b of $('auliste').querySelectorAll<HTMLButtonElement>('[data-nr]')) b.onclick = () => { const a = f.auftraege.find((x) => x.nr === Number(b.dataset.nr)); if (a) this.liefere(a); this.takt(); };
  }
}
