/** Kleine Simulation einer Fülllinie: Splitter wechseln sich ab, volle Maschinen nehmen nichts mehr an. */
const TAKT = 30;
const TEMPO = 300; // Pixel pro Sekunde
const LUECKE = 46;
const HAUPT = 360; // Abstand zweier Splitter
const ZWEIG = 230;
const PUFFER = 5;
const VERBRAUCH = 0.6; // Teile pro Sekunde und Maschine
const ZUFUHR = 5.6;
export const ANZAHL = 4;

export type Stand = {haupt: number[][]; zweig: number[][]; voll: number[]; laeuft: boolean[]};

export const simuliere = (sekunden: number): Stand[] => {
  const haupt: number[][] = Array.from({length: ANZAHL}, () => []);
  const zweig: number[][] = Array.from({length: ANZAHL}, () => []);
  const voll = Array(ANZAHL).fill(0);
  const arbeit = Array(ANZAHL).fill(0);
  const seite = Array(ANZAHL).fill(0);
  let warten = 0;
  const bilder: Stand[] = [];
  const frei = (band: number[]) => band.length === 0 || band[band.length - 1] >= LUECKE;
  const schieben = (band: number[], ende: number) => {
    for (let i = 0; i < band.length; i++) band[i] = Math.min(band[i] + TEMPO / TAKT, i === 0 ? ende : band[i - 1] - LUECKE);
  };
  for (let n = 0; n < sekunden * TAKT; n++) {
    warten += ZUFUHR / TAKT;
    if (warten >= 1 && frei(haupt[0])) {
      haupt[0].push(0);
      warten = Math.min(warten - 1, 1);
    }
    for (let i = 0; i < ANZAHL; i++) {
      schieben(zweig[i], ZWEIG);
      if (zweig[i][0] >= ZWEIG && voll[i] < PUFFER) {
        zweig[i].shift();
        voll[i]++;
      }
      schieben(haupt[i], HAUPT);
      if (haupt[i][0] >= HAUPT) {
        const wege = i === ANZAHL - 1 ? [zweig[i]] : [zweig[i], haupt[i + 1]];
        for (let v = 0; v < wege.length; v++) {
          const k = (seite[i] + v) % wege.length;
          if (frei(wege[k])) {
            haupt[i].shift();
            wege[k].push(0);
            seite[i] = (k + 1) % wege.length;
            break;
          }
        }
      }
      if (arbeit[i] > 0) arbeit[i] -= VERBRAUCH / TAKT;
      if (arbeit[i] <= 0 && voll[i] >= 1) {
        voll[i]--;
        arbeit[i] = 1;
      }
    }
    bilder.push({haupt: haupt.map((b) => [...b]), zweig: zweig.map((b) => [...b]), voll: [...voll], laeuft: arbeit.map((a) => a > 0)});
  }
  return bilder;
};
