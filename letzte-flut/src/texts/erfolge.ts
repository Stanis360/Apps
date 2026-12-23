import { SAILOR_CRATES } from '../logic/voyage';
import { GOALS, type Slot, type Tier } from '../logic/achievements';

export const TIER: Record<Tier, string> = { leicht: 'Leicht', mittel: 'Mittel', schwer: 'Schwer', extrem: 'Sehr schwer' };

export const ACHIEVEMENT: Record<string, { name: string; text: string }> = {
  escape: { name: 'Abgereist', text: 'Entkomme von einer Insel.' },
  meat: { name: 'Grillmeister', text: `Iss auf einer Insel ${GOALS.meat} Mal Fleisch am Feuer.` },
  chests: { name: 'Alles ausgepackt', text: 'Öffne alle Kisten einer Insel, bevor die Flut sie holt.' },
  mission: { name: 'Aushilfskraft', text: 'Schaffe eine Mission.' },
  allmissions: { name: 'Mitarbeiter des Monats', text: 'Schaffe jede Mission mindestens in der Nebensaison.' },
  hardmissions: { name: 'Überstunden', text: 'Schaffe alle Missionen in den Schulferien.' },
  story: { name: 'Festland in Sicht', text: 'Entkomme vom Vulkan und erreiche das Festland.' },
  endings: { name: 'Kritiker und Klempner', text: 'Sieh dir beide Enden an.' },
  sling: { name: 'Steinschlag', text: `Besiege auf einer Insel ${GOALS.sling} Angreifer mit der Schleuder.` },
  traps: { name: 'Bitte nicht drauftreten', text: `Besiege auf einer Insel ${GOALS.traps} Angreifer mit Stachelfallen.` },
  bombs: { name: 'Hot-Stone-Massage', text: `Lass den Vulkan auf einer Insel ${GOALS.bombs} Angreifer erschlagen.` },
  kevin: { name: 'Vogel im Dienst', text: 'Zähme Kevin, die Möwe.' },
  program: { name: 'Mustergast', text: `Schaffe auf einer Insel ${GOALS.tasks} Aufgaben aus dem Animationsprogramm.` },
  sailor: { name: 'Seemannsgarn', text: `Segle ohne Kratzer zur nächsten Insel und sammle dabei mindestens ${SAILOR_CRATES} Kisten ein.` },
  angler: { name: 'Petri Heil', text: `Angle auf einer Insel ${GOALS.fish} Fische.` },
  splash: { name: 'Vom Beckenrand', text: 'Triff mit einer Arschbombe sechs Angreifer auf einmal.' },
  pests: { name: 'Beschwerde stattgegeben', text: 'Werde auf einer Insel drei Nervensägen los.' },
  diver: { name: 'Besenrein', text: 'Bring bei einem Tauchgang jede Kiste und den Tresor nach oben.' },
  guide: { name: 'Alles mitgenommen', text: 'Hak im Reiseführer jeden Punkt ab.' },
  taxi: { name: 'Freie Fahrt', text: 'Renne auf einer einzigen Fahrt mit dem Krabbentaxi zwölfmal jemanden um.' },
  klaus: { name: 'Trinkgeld von Klaus', text: 'Entkomme auf der Überfahrt dem Kraken, ohne dass er dein Boot trifft.' },
  xmas: { name: 'Frohe Bescherung', text: 'Besiege zwischen dem 20. und 27. Dezember einen Angreifer.' },
  puffer: { name: 'Strandvolleyball', text: 'Schlag einen Kugelfisch zurück und erwische damit drei Angreifer auf einmal.' },
  photos: { name: 'Urlaubsalbum', text: 'Fotografiere alle fünf Sehenswürdigkeiten einer Insel.' },
  treasure: { name: 'Schatzsucher', text: 'Finde eine Flaschenpost, grab den Schatz aus und öffne ihn.' },
  dodge: { name: 'Daneben!', text: `Weiche auf einer Insel ${GOALS.dodges} Mal im letzten Moment aus.` },
  bignut: { name: 'Nussknacker', text: `Triff mit einer einzigen Knallnuss ${GOALS.nut} Angreifer.` },
  express: { name: 'Expressabreise', text: `Entkomme vom Strand in höchstens ${Math.floor(GOALS.express / 60)}:${String(GOALS.express % 60).padStart(2, '0')} Minuten.` },
  nights: { name: 'Stammgast', text: `Überstehe ${GOALS.nights} Nächte in einem Endlos-Urlaub.` },
  boss: { name: 'Beschwerde beim Chef', text: 'Besiege einen Boss.' },
  allbosses: { name: 'Feindliche Übernahme', text: 'Besiege den Boss auf jeder der drei Inseln.' },
  regular: { name: 'Goldstatus', text: 'Tausche im Bonusheft alles ein, was es gibt.' },
  secret: { name: 'Nicht im Katalog', text: 'Entkomme von der Pilzinsel.' },
  noleak: { name: 'Wasserdicht', text: 'Entkomme aus dem Dschungel, ohne dass dein Boot ein Leck bekommt.' },
  nowalls: { name: 'Freiluftcamping', text: 'Entkomme vom Vulkan, ohne Palisade, Tor, Mauer oder Falle zu bauen.' },
  nofire: { name: 'Kalte Küche', text: `Überstehe die ersten ${GOALS.noFireNights} Nächte eines Endlos-Urlaubs, ohne ein Feuer zu bauen.` },
  barehands: { name: 'Mit bloßen Händen', text: 'Entkomme vom Strand, ohne ein Werkzeug herzustellen.' },
  peace: { name: 'Ich bin nur im Urlaub', text: 'Entkomme vom Strand, ohne einen einzigen Angreifer zu besiegen.' },
  untouched: { name: 'Bitte nicht berühren', text: 'Entkomme aus dem Dschungel, ohne ein einziges Mal getroffen zu werden.' },
  manynights: { name: 'Dauergast', text: `Überstehe ${GOALS.manyNights} Nächte in einem Endlos-Urlaub.` },
};

export const SLOT: Record<Slot, string> = { hat: 'Hut', wear: 'Kleidung', sail: 'Segel', fire: 'Feuer' };
export const SKIN: Record<Slot, Record<string, string>> = {
  hat: { straw: 'Strohhut', captain: 'Kapitänsmütze', frog: 'Froschmütze', plug: 'Stöpselhut', light: 'Leuchtturmhut', crown: 'Krone', shroom: 'Leuchtpilzhut', angler: 'Anglerhut', santa: 'Weihnachts­mütze', taxi: 'Taxischild' },
  wear: { stripes: 'Ringelshirt', hawaii: 'Hawaiihemd', vest: 'Rettungsweste', trunks: 'Badehose', page: 'Hoteluniform', robe: 'Bademantel' },
  sail: { plain: 'Rotes Band', towel: 'Badetuch', star: 'Ein Stern', pirate: 'Krabbenpirat', gold: 'Goldsegel', wave: 'Welle' },
  fire: { warm: 'Klassisch', green: 'Grün', violet: 'Lila', blue: 'Blau', rainbow: 'Regenbogen' },
};

export const AWARD = {
  button: (n: number, all: number) => `Erfolge (${n} von ${all})`,
  title: 'Erfolge',
  look: 'Aussehen',
  lookText: 'Neue Sachen bekommst du für Erfolge. Sie ändern nur, wie etwas aussieht.',
  won: (name: string, skin?: string) => `Erfolg: ${name}!${skin ? ` Neu bei Aussehen: ${skin}.` : ''}`,
  gives: (skin: string) => `Belohnung: ${skin}`,
  locked: (name: string) => `Für „${name}“`,
};
