import { BONUS, type BonusId, type StampFor } from '../logic/bonus';

const percent = (v: number) => `${Math.round(v * 100)} %`;
/** Name und Wirkung je Stufe. */
export const BONUS_TEXT: Record<BonusId, { name: string; text: string }> = {
  shade: { name: 'Schattenplatz', text: `Treffer tun ${percent(BONUS.shade)} weniger weh.` },
  gym: { name: 'Muskelkater', text: `Deine Schläge machen ${percent(BONUS.gym)} mehr Schaden.` },
  sandals: { name: 'Eingelaufene Badelatschen', text: `Du läufst ${percent(BONUS.sandals)} schneller.` },
  siesta: { name: 'Mittagsschlaf', text: `Die Ausweichrolle ist ${percent(BONUS.siesta)} schneller wieder bereit.` },
  luggage: { name: 'Mehr Handgepäck', text: `Du beginnst jede Insel mit ${BONUS.luggage.wood} Holz, ${BONUS.luggage.stone} Stein und ${BONUS.luggage.fiber} Fasern mehr.` },
  harvest: { name: 'Mengenrabatt', text: `Beim Sammeln gibt es mit ${percent(BONUS.harvest)} Chance das Doppelte.` },
  kevin: { name: 'Kevins Telefonnummer', text: 'Kevin, die Möwe, ist von Anfang an dabei.' },
};
export const STAMP_TEXT: Record<StampFor, string> = { nights: 'Nächte', stars: 'Sterne', kills: 'Angreifer', tasks: 'Animationsprogramm', fish: 'Angeln', photos: 'Fotos', boss: 'Boss', escape: 'Flucht', mission: 'Mission' };
export const BOOK = {
  title: 'Bonusheft',
  button: (n: number) => `Bonusheft (${n} Stempel)`,
  intro: 'Ebbe & Flott belohnt treue Gäste. Für jede Insel gibt es Stempel, auch nach einem Untergang. Was du hier eintauschst, gilt für immer, nur nicht in Missionen.',
  have: (n: number) => (n === 1 ? '1 Stempel im Heft' : `${n} Stempel im Heft`),
  step: (have: number, all: number) => (all === 1 ? (have ? 'eingetauscht' : 'einmalig') : `Stufe ${have} von ${all}`),
  price: (n: number) => `${n} Stempel`,
  full: 'Voll',
  earned: (n: number, parts: string) => `${n} Stempel fürs Bonusheft: ${parts}.`,
};
