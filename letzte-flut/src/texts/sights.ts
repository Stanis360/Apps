import type { SightId } from '../logic/sights';

/** Unter dem Foto: Name und was auf der Rückseite steht. */
export const SIGHT: Record<SightId, { name: string; note: string }> = {
  chair: { name: 'Strandkorb Nummer 7', note: 'Reserviert. Seit wann, weiß keiner mehr.' },
  parasol: { name: 'Die Liege mit dem Handtuch', note: 'Das Handtuch ist festgewachsen.' },
  bar: { name: 'Tiki-Bar „Zum letzten Schluck“', note: 'Happy Hour täglich, geöffnet nie.' },
  flamingo: { name: 'Der Riesenflamingo', note: 'Laut Prospekt unser Wellnessbereich.' },
  sign: { name: 'Der Wegweiser', note: 'Stimmt an genau einem Tag im Jahr.' },
  head: { name: 'Das Steingesicht', note: 'Guckt wie der Kellner, wenn man Leitungswasser bestellt.' },
  arch: { name: 'Ruine des Hotels', note: 'Drei Sterne. Alle von der Decke gefallen.' },
  hammock: { name: 'Der entspannte Gast', note: 'Wollte nur kurz die Augen zumachen.' },
  phone: { name: 'Telefonzelle', note: 'Kein Netz, aber dafür auch kein Hörer.' },
  totem: { name: 'Die drei Chefs', note: 'Ganz oben sitzt der mit den wenigsten Überstunden.' },
  ribs: { name: 'Der alte Drache', note: 'Laut Reiseleitung „nur ein großes Huhn“.' },
  tub: { name: 'Whirlpool mit Lavablick', note: '42 Grad. Steigend.' },
  piano: { name: 'Das Konzertklavier', note: 'Der Pianist hatte wohl feurige Finger.' },
  vent: { name: 'Naturbelassene Sauna', note: 'Aufguss alle neun Minuten, Teilnahme unfreiwillig.' },
  snowman: { name: 'Schneemann aus Asche', note: 'Das Winterprogramm wurde nie abgesagt.' },
  gnome: { name: 'Der große Gartenzwerg', note: 'Er war zuerst da.' },
  teacup: { name: 'Die Teetasse', note: 'Für Gäste mit sehr viel Durst.' },
  ball: { name: 'Verlorene Discokugel', note: 'Vom Oberdeck gerollt. Nachts wippt sie noch.' },
  loo: { name: 'Stilles Örtchen', note: 'Seit elf Jahren besetzt.' },
  stop: { name: 'Bushaltestelle', note: 'Der nächste Bus kommt nach der Flut.' },
};
export const PHOTO_TEXT = {
  count: (n: number) => `Foto ${n} von 5`,
  first: 'Schönes Foto! Fünf Sehenswürdigkeiten stehen auf der Insel. Fotografier alle, bevor die Flut sie holt.',
  all: 'Alle fünf im Album! Dafür gibt es ein Souvenir.',
};
