import { fuelleAuftraege, lehneAb, liefere, stationMeldet, AUFTRAG_AB } from './auftraege';
import type { Auftrag } from './auftraege';
import { postenName } from './daten';
import type { Posten } from './daten';
import type { Fabrik } from './fabrik';
import { malePosten } from './forschungsblick';

const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;

/** Tafel mit den drei offenen Aufträgen der Raumstation. */
export class Auftragsblick {
  private stand = '';
  constructor(private readonly f: () => Fabrik | null, private readonly geliefert: (a: Auftrag) => void) {}
  get offen(): boolean { return !$('auftraege').hidden; }
  zeige(offen: boolean) { $('auftraege').hidden = !offen; this.stand = ''; if (offen) this.takt(); }

  takt() {
    const f = this.f();
    if (!f) return;
    fuelleAuftraege(f);
    const bereit = f.auftraege.filter((a) => f.lager[a.ware] >= a.menge).length;
    $('auftrag').hidden = !stationMeldet(f);
    $('azahl').textContent = bereit ? String(bereit) : '';
    if (!this.offen) return;
    const stand = `${f.ort}${f.auftraege.map((a) => a.nr)}`;
    if (stand !== this.stand) { this.stand = stand; this.baue(f); }
    for (const li of $('aliste').querySelectorAll<HTMLElement>('li')) {
      const a = f.auftraege.find((q) => q.nr === Number(li.dataset.nr));
      if (!a) continue;
      const da = Math.min(a.menge, f.lager[a.ware]);
      li.querySelector<HTMLElement>('em')!.style.width = `${(da / a.menge) * 100}%`;
      li.querySelector('.stand')!.textContent = `${da} von ${a.menge} im Lager`;
      li.querySelector<HTMLButtonElement>('.gib')!.disabled = da < a.menge;
    }
  }

  private baue(f: Fabrik) {
    $('atext').textContent = stationMeldet(f) ? `Bezahlt wird aus deinem Lager, ohne Frist. Bisher geliefert: ${f.erledigt}.` : `Die Raumstation meldet sich, sobald du ${AUFTRAG_AB} Barren in die Kapsel geliefert hast.`;
    $('aliste').innerHTML = f.auftraege.map((a) => `<li data-nr="${a.nr}"><canvas data-p="${a.ware}"></canvas><div><h3>${a.menge} ${postenName(a.ware, f.id, a.menge)}</h3><div class="spur"><em></em></div><p class="stand"></p></div>
      <div class="lohn"><p>Dafür bekommst du</p>${Object.entries(a.lohn).map(([p, n]) => `<span><canvas data-p="${p}"></canvas>${n} ${postenName(p as Posten, f.id, n)}</span>`).join('')}</div>
      <div class="tun"><button class="gib">Liefern</button><button class="nein">Anderer Auftrag</button></div></li>`).join('');
    for (const c of $('aliste').querySelectorAll<HTMLCanvasElement>('canvas')) malePosten(c, c.dataset.p as Posten, f.id);
    for (const li of $('aliste').querySelectorAll<HTMLElement>('li')) {
      const nr = Number(li.dataset.nr);
      li.querySelector<HTMLButtonElement>('.gib')!.onclick = () => { const a = liefere(f, nr); if (a) this.geliefert(a); this.takt(); };
      li.querySelector<HTMLButtonElement>('.nein')!.onclick = () => { lehneAb(f, nr); this.takt(); };
    }
  }
}
