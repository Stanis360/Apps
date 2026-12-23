import { BAUMBILDER } from './baumbilder';
import type { Bild } from './baumbilder';
import { PLANETEN, STERNTEILE, TEILE, TEIL_IDS, heimat, istMetall, istProbe, postenName, rezept } from './daten';
import type { PlanetId, Posten, TeilId, Ware, Zutat, Typ } from './daten';
import type { Fabrik } from './fabrik';
import { AESTE, ENDLOS, MASCHINEN, MASCHINEN_IDS, PROZENT, REIHEN, ROEMISCH, RUBRIK, STERNAST, STUFEN, baum, fehlt, finde, forschungsKosten, klar, leistungsPreis, maschinenName, maschinenWirkung, minuten } from './forschung';
import type { Art, Maschine } from './forschung';
import { FARBEN as C, hex, maleBand, stroke, zeichneWare } from './figuren';
import { gebaeudebild } from './welt/fotos';
import { MEILENSTEINE, paketText } from './meilensteine';
import { TEILBILDER } from './teilebilder';

type Reiter = 'baum' | 'leistung' | 'ziele';
const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;
const TON = { eis: ['#5f93ad', '#1f5f80', '#5a4a56', '#c4581c'], lava: ['#5d464d', '#b43c14', '#7a281d', '#c4781a'], wueste: ['#9c6428', '#7a4527', '#55342f', '#b5561c'], salz: ['#8d5f74', '#6f4a78', '#4a3750', '#b0601f'], pilz: ['#3f6b4a', '#26565a', '#4f3d5e', '#2f8a5e'], kristall: ['#6d57ab', '#55379a', '#3b2f63', '#a8449c'], sturm: ['#4c5a66', '#5f707e', '#5a3f3c', '#2f6a9c'], ruinen: ['#7a6956', '#38585a', '#4b4454', '#1f7f78'] };
const KOPF: Record<Reiter, [string, string]> = {
  baum: ['Forschung', 'Neue Gebäude und Fähigkeiten aus dem Labor. Nur der Ast „Planet“ gilt allein hier, alle anderen gelten auf allen deinen Planeten.'],
  leistung: ['Leistung', 'Mehr Tempo und mehr Strom für deine Maschinen. Bezahlt wird mit Bauteilen, die du extra herstellst. Jede Stufe gilt auf allen deinen Planeten.'],
  ziele: ['Meilensteine', 'Alle freiwillig, ohne Reihenfolge. Jeder bringt einmalig ein Materialpaket für dein Lager.'],
};

/** Zeichnet eine Ware, Probe oder ein Bauteil auf eine quadratische Leinwand. */
export function malePosten(c: HTMLCanvasElement, w: Zutat | 'gestein', id: PlanetId) {
  c.width = c.height = 80;
  const x = c.getContext('2d')!;
  x.scale(40, 40);
  if (istProbe(w)) {
    hex(x, 1, 1.1, 0.72, C.dark, 0.3);
    hex(x, 1, 1, 0.68, PLANETEN[id].schichten[Number(w[5])][1], 0.3);
  } else if (w === 'gestein') for (const [a, b, r, c] of [[0.72, 1.2, 0.5, '#77707f'], [1.32, 1.26, 0.42, '#5e5862'], [1.02, 0.78, 0.46, '#a9a2b1']] as const) hex(x, a, b, r, c, a);
  else if (istMetall(w)) zeichneWare(x, 'barren', 1, 1, 0.4, heimat(w), 4);
  else if (w in TEILBILDER) TEILBILDER[w as TeilId](x);
  else zeichneWare(x, w, 1, 1, 0.4, id, w === 'rohr' ? 2.8 : 4);
}
const postenBild = (w: Posten | Zutat) => `<canvas data-posten="${w}"></canvas>`;

const haus = (typ: Exclude<Typ, 'band'>): Bild => (x, id) => { x.drawImage(gebaeudebild(typ, id), 0.08, 0.02, 1.84, 1.84); };
const maschinenBild = (m: Maschine, id: PlanetId): Bild => {
  if (m === 'band') return (x) => { for (let k = 0; k < 2; k++) { x.save(); x.translate(k, 0.5); maleBand(x, 1, [3], 0.1); x.restore(); } };
  if (m === 'labor') return (x) => {
    x.fillStyle = '#b9e2e6'; x.beginPath(); for (const [a, b] of [[0.82, 0.35], [0.82, 0.8], [0.35, 1.6], [1.65, 1.6], [1.18, 0.8], [1.18, 0.35]]) x.lineTo(a, b); x.fill();
    x.fillStyle = C.red; x.beginPath(); for (const [a, b] of [[0.62, 1.15], [0.35, 1.6], [1.65, 1.6], [1.38, 1.15]]) x.lineTo(a, b); x.fill();
    stroke(x, [[0.75, 0.35], [1.25, 0.35]], 0.1, C.dark);
  };
  return haus(m === 'eigen' ? PLANETEN[id].eigen : m);
};

/** Vollbild mit Forschungsbaum, Leistungsbaum und Meilensteinen. */
export class Forschungsblick {
  offen = false;
  private reiter: Reiter = 'baum';
  private wahl: [number, number] = [0, 0];
  private stufe: [Maschine, number] = ['band', 0];
  private bild = '';
  private blattBild = '';

  constructor(private readonly hole: () => Fabrik | null, private readonly geaendert: () => void) {
    for (const k of $('tab').querySelectorAll('button')) k.onclick = () => { this.reiter = k.dataset.w as Reiter; $('forschung').scrollTo(0, 0); this.takt(); };
    $('los').onclick = () => {
      const f = this.hole();
      if (!f) return;
      if (this.reiter === 'baum') f.erforsche(...this.wahl);
      else if (f.verbessere(this.stufe[0])) this.stufe = [this.stufe[0], Math.min(STUFEN - 1, f.leistung[this.stufe[0]])];
      this.geaendert();
      this.takt();
    };
  }

  zeige(offen: boolean) {
    this.offen = offen;
    $('forschung').hidden = !offen;
    this.bild = this.blattBild = '';
    const f = this.hole();
    if (!offen || !f) return;
    // Beim Öffnen steht die Auswahl auf der ersten Forschung, die möglich ist.
    const b = baum(f.id), laeuft = f.forscht && finde(f.id, f.forscht.key);
    if (laeuft) this.wahl = [laeuft.r, laeuft.a];
    else if (f.forschung[b[this.wahl[0]]?.[this.wahl[1]]?.key] && this.wahl[0] < ENDLOS) {
      const r = b.findIndex((reihe, i) => reihe.slice(0, this.breit(f)).some((v, a) => !f.forschung[v.key] && !fehlt(f.id, f.forschung, i, a).length));
      if (r >= 0) this.wahl = [r, b[r].slice(0, this.breit(f)).findIndex((v, a) => !f.forschung[v.key] && !fehlt(f.id, f.forschung, r, a).length)];
    }
    this.takt();
  }

  /** Bringt die Anzeige auf den Stand des Spiels. Baut nur neu auf, was sich geändert hat. */
  takt() {
    const f = this.hole();
    if (!f || !this.offen) return;
    const bild = JSON.stringify([this.reiter, f.id, f.hinterDemTor, f.forschung, f.leistung, f.meilen, f.forscht?.key, this.reiter === 'ziele' && MEILENSTEINE.map((m) => m.stand(f)[0])]);
    if (bild !== this.bild) {
      this.bild = bild;
      for (const k of $('tab').querySelectorAll('button')) k.setAttribute('aria-pressed', String(k.dataset.w === this.reiter));
      [$('titel').textContent, $('worum').textContent] = KOPF[this.reiter];
      for (const r of ['baum', 'leistung', 'ziele']) $(r).hidden = r !== this.reiter;
      $('blatt').hidden = this.reiter === 'ziele';
      $('blatt').parentElement!.classList.toggle('breit', this.reiter === 'ziele');
      if (this.reiter === 'baum') this.zeichneBaum(f);
      else if (this.reiter === 'leistung') this.zeichneLeistung(f);
      else this.zeichneZiele(f);
    }
    if (this.reiter !== 'ziele') this.blatt(f);
  }

  private zeichneBaum(f: Fabrik) {
    const s = PLANETEN[f.id].schichten, w = PLANETEN[f.id].waren, alle = baum(f.id);
    // Der Ast „Sterne“ erscheint, sobald das Sternentor durchflogen ist.
    $('baum').style.setProperty('--aeste', String(this.breit(f)));
    $('baum').innerHTML = `<div class="aeste">${AESTE.slice(0, this.breit(f)).map((a) => `<div>${a}</div>`).join('')}</div>` + REIHEN.map((anzahl, k) => {
      const ab = REIHEN.slice(0, k).reduce((x, y) => x + y, 0);
      const text = k === 0 ? `Kostet nur ${w.barren} und ${w.stoff}.` : k === 3 ? 'Jede Stufe kostet das 1,5-Fache der vorigen. Es gibt kein Ende.' : 'Kostet dazu Gesteinsproben, die dein Kernbohrer aus dieser Schicht holt.';
      return `<section class="schicht" style="--ton:${TON[f.id][k]}"><div class="mitte"><div class="kopf"><h2>${s[k][0]}${k === 3 ? ': endlos' : ''}</h2><p>${text}</p></div>${alle.slice(ab, ab + anzahl).map((_, i) => this.reihe(f, ab + i)).join('')}</div></section>`;
    }).join('');
    for (const b of $('baum').querySelectorAll<HTMLButtonElement>('.f')) {
      const r = +b.dataset.r!, a = +b.dataset.a!, x = b.querySelector('canvas')!.getContext('2d')!;
      x.translate(10, 10);
      x.scale(70, 70);
      BAUMBILDER[alle[r][a].key](x, f.id);
      b.onclick = () => { this.wahl = [r, a]; this.markiere('.f', b); };
    }
  }

  private breit(f: Fabrik): number { return f.hinterDemTor ? AESTE.length : STERNAST; }
  private reihe(f: Fabrik, r: number) {
    return `<div class="reihe${r ? '' : ' erste'}">${baum(f.id)[r].slice(0, this.breit(f)).map((v, a) => {
      const n = f.forschung[v.key] ?? 0, laeuft = f.forscht?.key === v.key;
      const k = r >= ENDLOS && n ? 'stufe offen' : n ? 'fertig' : fehlt(f.id, f.forschung, r, a).length ? 'zu' : 'offen';
      const weg = r && f.forschung[baum(f.id)[r - 1][a].key] ? ' weg' : '';
      return `<button class="f ${k}${weg}${laeuft ? ' laeuft' : ''}${this.wahl[0] === r && this.wahl[1] === a ? ' aktiv' : ''}" data-r="${r}" data-a="${a}" data-key="${v.key}"><i><canvas width="160" height="160"></canvas></i><u>${r >= ENDLOS ? n : '✓'}</u><span>${v.name}</span></button>`;
    }).join('')}</div>`;
  }

  private markiere(alle: string, b: HTMLElement) {
    document.querySelectorAll(alle).forEach((o) => o.classList.toggle('aktiv', o === b));
    this.takt();
  }

  private zeichneLeistung(f: Fabrik) {
    const id = f.id;
    $('leistung').innerHTML = (['fabrik', 'strom', 'bohren'] as Art[]).map((art) => `<section class="feld ${art}"><div class="mitte"><h2>${RUBRIK[art]}</h2>${MASCHINEN_IDS.filter((m) => MASCHINEN[m].art === art).map((m) => {
      const n = f.leistung[m] ?? 0;
      return `<div class="zeile"><h3><canvas data-m="${m}" width="112" height="112"></canvas>${maschinenName(m, id)}<b>${n ? `+${PROZENT[n - 1]} %` : ''}</b></h3>${[0, 5].map((ab) => `<div class="stufen">${ROEMISCH.slice(ab, ab + 5).map((r, i) => {
        const s = ab + i;
        const k = s < n ? 'fertig' : s === n ? 'offen' : 'zu', p = leistungsPreis(m, s);
        return `<button class="s ${k}${this.stufe[0] === m && this.stufe[1] === s ? ' aktiv' : ''}" data-m="${m}" data-s="${s}" aria-label="${maschinenName(m, id)} Stufe ${r}"><i>${postenBild(p[p.length - 1][0])}</i><span>${k === 'fertig' ? '✓' : r}</span></button>`;
      }).join('')}</div>`).join('')}</div>`;
    }).join('')}</div></section>`).join('') + `<section class="teile"><div class="mitte"><h2>Bauteile</h2><p>Du baust sie im Teilewerk. Klick es an, um einzustellen, welches Teil es herstellt, und bring die Teile per Band in die Kapsel. Barren anderer Planeten holt es selbst aus dem Lager.</p><ul>${TEIL_IDS.filter((t) => f.hinterDemTor || !STERNTEILE.includes(t)).map((t) =>
      `<li>${postenBild(t)}<div><h3>${TEILE[t].name}</h3><p>${TEILE[t].ab}</p></div><div class="rezept">${rezept(t, id).map(([w, n]) => `<span>${postenBild(w)}${n} ${postenName(w, id, n)}</span>`).join('')}</div></li>`).join('')}</ul></div></section>`;
    for (const c of $('leistung').querySelectorAll<HTMLCanvasElement>('canvas[data-m]')) { const x = c.getContext('2d')!; x.scale(56, 56); maschinenBild(c.dataset.m as Maschine, id)(x, id); }
    for (const b of $('leistung').querySelectorAll<HTMLButtonElement>('.s')) b.onclick = () => { this.stufe = [b.dataset.m as Maschine, +b.dataset.s!]; this.markiere('.s', b); };
    this.male($('leistung'), id);
  }

  private male(wurzel: HTMLElement, id: PlanetId) {
    for (const c of wurzel.querySelectorAll<HTMLCanvasElement>('canvas[data-posten]')) malePosten(c, c.dataset.posten as Ware, id);
  }

  /** Rechts: Wirkung, Kosten und Knopf zur Auswahl. */
  private blatt(f: Fabrik) {
    const id = f.id, los = $<HTMLButtonElement>('los');
    let name: string, text: string, kosten: [Posten, number][], zeit = '', knopf: string, frei: boolean, lauf = 0, erledigt = false;
    if (this.reiter === 'baum') {
      const [r, a] = this.wahl, v = baum(id)[r][a], n = f.forschung[v.key] ?? 0, grund = f.forschungsHindernis(r, a);
      name = klar(v.name) + (r >= ENDLOS ? `, Stufe ${n + 1}` : '');
      text = v.text.replace('{stoff}', PLANETEN[id].waren.stoff);
      kosten = Object.entries(forschungsKosten(id, f.forschung, r, a)) as [Posten, number][];
      zeit = `${minuten(r) === 1 ? '1 Minute' : `${String(minuten(r)).replace('.', ',')} Minuten`} in einem Labor`;
      erledigt = r < ENDLOS && n > 0;
      frei = !erledigt && !grund;
      if (f.forscht?.key === v.key) lauf = f.forscht.t;
      knopf = erledigt ? 'Erforscht' : lauf ? `Wird erforscht: ${Math.floor(lauf * 100)} %` : grund ?? 'Erforschen';
    } else {
      const [m, s] = this.stufe, n = f.leistung[m] ?? 0;
      name = `${maschinenName(m, id)}, Stufe ${ROEMISCH[s]}`;
      text = maschinenWirkung(m, id, s);
      kosten = leistungsPreis(m, s);
      const grund = f.fehlendes(Object.fromEntries(kosten));
      erledigt = s < n;
      frei = s === n && !grund;
      knopf = erledigt ? 'Eingebaut' : s > n ? `Braucht zuerst Stufe ${ROEMISCH[s - 1]}` : grund ?? 'Einbauen';
    }
    const bild = JSON.stringify([name, text, knopf, frei, erledigt || kosten.map(([p]) => f.lager[p])]);
    los.querySelector('em')!.style.width = `${lauf * 100}%`;
    if (bild === this.blattBild) return;
    this.blattBild = bild;
    $('bn').textContent = name;
    $('bt').textContent = text;
    $('bk').innerHTML = (erledigt ? [] : [...kosten.map(([p, n]) => `<span class="${f.lager[p] < n ? 'knapp' : ''}">${postenBild(p)}${n} ${postenName(p, id, n)}<small>du hast ${f.lager[p]}</small></span>`), zeit && `<span>${zeit}</span>`]).join('');
    this.male($('bk'), id);
    los.disabled = !frei;
    los.classList.toggle('laeuft', lauf > 0);
    los.querySelector('b')!.textContent = knopf;
  }

  private zeichneZiele(f: Fabrik) {
    $('ziele').innerHTML = `<ul>${MEILENSTEINE.map((m) => {
      const ja = f.meilen[m.key], [ist, soll] = m.stand(f);
      return `<li class="${ja ? 'ja' : ''}"><i>${ja ? '✓' : ''}</i><div><h3>${m.name(f.id)}</h3><p>${m.text(f.id)}</p><p class="paket">Paket: ${paketText(m.paket, f.id)}</p></div><b>${ja ? 'Geschafft' : m.zahl ? `${Math.min(ist, soll)} von ${soll}` : ''}</b></li>`;
    }).join('')}</ul>`;
  }
}
