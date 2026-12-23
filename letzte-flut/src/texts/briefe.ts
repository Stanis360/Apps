import type { Motto } from '../logic/endless';
import type { Ending } from '../logic/save';

/** Absender bestimmt das Papier: Reisebüro, Zettel eines Gastes, Tagebuch des Chefs, Kassenbeleg. */
export interface Letter { from: 'buero' | 'gast' | 'chef' | 'beleg'; title: string; text: string; sign: string }

const TEAM = 'Ihr Team von Ebbe & Flott Reisen';

/** Je Insel: der erste Brief kommt bei der Ankunft, jede Kiste bringt den nächsten. */
export const LETTERS: Letter[][] = [
  [
    { from: 'buero', title: 'Willkommen im Paradies!', text: 'Ihr Schiff ist planmäßig gesunken. Ihr Zimmer hat Meerblick, ab heute Nacht auch von innen. Ihr Souvenir, das runde Ding mit Kette, liegt im Gepäck. Umtausch ausgeschlossen.', sign: TEAM },
    { from: 'buero', title: 'Unser Animationsteam', text: 'Die Krabben kommen jeden Abend und machen alles mit. Bitte nicht füttern. Vor allem nicht mit sich selbst.', sign: TEAM },
    { from: 'buero', title: 'Kleine Programmänderung', text: 'Der Strand wird jede Nacht etwas kürzer. Dafür wird das Meer länger. Unterm Strich bekommen Sie mehr Meer fürs Geld.', sign: TEAM },
    { from: 'buero', title: 'Ihre Rückreise', text: 'Die Rückreise ist leider ausgebucht. Dafür ist der Bastelkurs inklusive. Wir empfehlen als Motiv: ein Boot.', sign: TEAM },
  ],
  [
    { from: 'buero', title: 'Glückwunsch zum Upgrade!', text: 'Sie haben die Insel gewechselt. Das berechnen wir als Ausflug. Neu für Sie: der Wellnessbereich mit Spuckfröschen. Die Gesichtsmaske ist gratis.', sign: TEAM },
    { from: 'gast', title: 'An alle, die das finden', text: 'Ich warte seit drei Jahren auf den Shuttlebus. Gestern hat es gehupt. Es war aber nur ein Frosch.', sign: 'Der Gast aus Zimmer 12' },
    { from: 'buero', title: 'Intern! Nicht für Gäste!', text: 'Auf den Inseln sitzen laut Liste noch 214 Urlauber. Bitte nicht mehr „vergessen“ sagen. Das heißt ab sofort „Langzeitgäste“.', sign: 'Die Geschäftsleitung' },
    { from: 'buero', title: 'Suchmeldung', text: 'Vermisst wird ein rundes Ding mit Kette, aus Gummi, etwa so groß wie eine Torte. Es ist SEHR wichtig. Finderlohn: zehn Prozent auf Ihre nächste Reise.', sign: TEAM },
    { from: 'gast', title: 'Der Chef war hier', text: 'Er hat geweint und gesagt, das Meer hört nicht mehr auf. Dann hat er mir einen Kurs in Wassergymnastik verkauft.', sign: 'Der Gast aus Zimmer 12' },
  ],
  [
    { from: 'buero', title: 'Ihr beheizter Pool ist bereit', text: 'Wassertemperatur: 1100 Grad. Bitte vorher duschen. Herabfallende Brocken gehören zur Hot-Stone-Massage.', sign: TEAM },
    { from: 'buero', title: 'Zu Ihrer Sicherheit', text: 'Die Panzerkrabben sind unser Sicherheitsdienst. Sie schützen Sie zuverlässig vor der Abreise.', sign: TEAM },
    { from: 'chef', title: 'Tagebuch vom Chef, Montag', text: 'Mein Privatstrand ist zu schmal. Ganz unten im Meer steckt ein Stöpsel. Wenn ich den ziehe, läuft etwas Wasser ab, und ich habe mehr Strand. Was soll schon passieren?', sign: 'Streng geheim' },
    { from: 'chef', title: 'Tagebuch vom Chef, Dienstag', text: 'Unter dem Meer ist noch ein Meer. Es kommt jetzt hoch. Der Stöpsel muss zurück! Ich hatte ihn nur kurz im Souvenirladen auf den Tresen gelegt.', sign: 'Noch strenger geheim' },
    { from: 'beleg', title: 'Souvenirladen an Bord', text: '1 x rundes Ding mit Kette: 4,99. Verkauft an: Gast mit Strohhut. Vielen Dank für Ihren Einkauf!', sign: 'Umtausch ausgeschlossen' },
    { from: 'buero', title: 'Eine kleine Bitte', text: 'Falls Sie der Gast mit dem Strohhut sind: Schauen Sie bitte in Ihr Gepäck. Und erzählen Sie es niemandem. Es ist uns wirklich peinlich.', sign: TEAM },
  ],
  [
    { from: 'buero', title: 'Unser Geheimtipp', text: 'Diese Insel steht in keinem Katalog, weil niemand zurückkam, um sie zu bewerten. Die Pilze leuchten im Dunkeln. Bitte trotzdem nicht als Nachttisch verwenden.', sign: TEAM },
    { from: 'buero', title: 'Der Fahrstuhl', text: 'Sie haben nach einem Aufzug gefragt. Bitte laufen Sie auf den Pilz mit den Punkten. Die Landung ist im Preis nicht enthalten.', sign: TEAM },
    { from: 'gast', title: 'Endlich!', text: 'Der Shuttlebus war da! Er leuchtete, schwebte und hat mir einen Stromschlag verpasst. Ich gebe trotzdem fünf Sterne.', sign: 'Der Gast aus Zimmer 12' },
    { from: 'buero', title: 'Ihr Nachtportier', text: 'Herr Wabbel arbeitet seit 1987 ohne Pause bei uns. Er hat kein Gehirn und ist trotzdem unser bester Mitarbeiter.', sign: TEAM },
    { from: 'chef', title: 'Tagebuch vom Chef, Sonntag', text: 'Hier findet mich keiner. Es ist so schön dunkel. Nur die Pilze schauen mich an. Einer hat eben „Gute Nacht“ gesagt.', sign: 'Am geheimsten' },
  ],
];

export const STORY = {
  intro: 'Du hast die billigste Kreuzfahrt der Welt gebucht. Jetzt sitzt du auf einer Insel, und jede Nacht steigt das Meer. Bau ein Boot, bevor dein Urlaub ganz ins Wasser fällt.',
  xmas: 'Weihnachten ist übrigens im Preis inbegriffen, Schnee kostet extra.',
  secret: 'Neu im Menü: der Endlos-Urlaub und ein Geheimtipp, der in keinem Katalog steht.',
  secretWon: (score: string) => `Du bist der erste Gast, der von der Pilzinsel zurückkommt. Du hast ${score}. Hinter dir leuchtet das Meer noch lange nach.`,
  luggage: 'In deinem Gepäck: ein rundes Ding mit Kette (Souvenir, 4,99).',
  noLetters: 'Noch keine Post. Der erste Brief kommt mit der Ankunft, die nächsten liegen in den Kisten.',
  letters: (n: number) => `Post (${n} von ${LETTERS.flat().length})`,
  choice: 'Beim Auspacken fällt dir dein Souvenir auf den Fuß: ein Stöpsel an einer Kette. Auf der Unterseite steht „Eigentum des Meeres. Nicht ziehen!“. Der Chef von Ebbe & Flott hat ihn gezogen und aus Versehen dir verkauft. Deshalb steigt das Meer.',
  ask: 'Was machst du damit?',
  other: 'Das andere Ende ansehen',
  again: 'Das Ende noch einmal',
  seen: (n: number) => `Enden gesehen: ${n} von 2.`,
};

export const ENDINGS: Record<Ending, { button: string; title: string; text: string; letter: Letter }> = {
  plug: {
    button: 'Stöpsel zurückstecken',
    title: 'Plopp!',
    text: 'Du tauchst hinab und drückst den Stöpsel fest. Das Meer gluckert, seufzt und sinkt. 214 Langzeitgäste winken dir zu. Der Gast aus Zimmer 12 wartet trotzdem weiter auf den Bus.',
    letter: { from: 'buero', title: 'Ihre Rechnung', text: 'Meer ohne Genehmigung repariert: 4,99. Strand nachträglich verlängert: 12,50. Ihren nächsten Urlaub haben wir schon gebucht. Er hat kein Ende.', sign: TEAM },
  },
  review: {
    button: 'Heimfahren und bewerten',
    title: 'Ein Stern!',
    text: 'Du schreibst: „Meerblick stimmt. Er ist inzwischen überall.“ Der Stöpsel steht jetzt schön im Regal. Nur der Keller ist seit gestern etwas feucht.',
    letter: { from: 'buero', title: 'Danke für Ihre fünf Sterne!', text: 'Wir haben aufgerundet. Als Dank verlängern wir Ihren nächsten Urlaub kostenlos. Er hat kein Ende.', sign: TEAM },
  },
};

/** Endlos-Urlaub: Jede Insel hat ein Motto, der Brief zur Ankunft kündigt es an. */
export const MOTTO: Record<Motto, { name: string; letter: Letter }> = {
  start: { name: 'Anreise', letter: { from: 'buero', title: 'Ihr Urlaub ohne Ende', text: 'Schön, dass Sie wieder da sind! Sie bleiben diesmal für immer. Ihr Werkzeug hat leider der Zoll behalten.', sign: TEAM } },
  group: { name: 'Reisegruppe', letter: { from: 'buero', title: 'Heute mit Reisegruppe', text: 'Es kommen viel mehr Krabben als sonst. Als Entschuldigung haben wir zwei Kisten extra aufgestellt.', sign: TEAM } },
  wellness: { name: 'Wellnesswoche', letter: { from: 'buero', title: 'Wellnesswoche!', text: 'Mehr als die Hälfte Ihrer Besucher sind Spuckfrösche. Wer keine Gesichtsmaske möchte, stellt sich bitte hinter eine Mauer.', sign: TEAM } },
  guards: { name: 'Sicherheitswoche', letter: { from: 'buero', title: 'Mehr Sicherheit für Sie', text: 'Es kommen weniger Gäste, dafür mehr Panzerkrabben. Holzzäune halten sie leider für Knäckebrot.', sign: TEAM } },
  seaview: { name: 'Meerblick Plus', letter: { from: 'buero', title: 'Upgrade: Meerblick Plus', text: 'Das Meer kommt hier höher als sonst. Bauen Sie Ihr Boot weit oben, oder nennen Sie es Hausboot.', sign: TEAM } },
  short: { name: 'Kurztrip', letter: { from: 'buero', title: 'Nur ein Kurztrip', text: 'Aus Kostengründen haben wir die Tage gekürzt. Ihr Boot braucht dafür weniger Material. Beeilen Sie sich gemütlich.', sign: TEAM } },
  bare: { name: 'Naturbelassen', letter: { from: 'buero', title: 'Naturbelassene Insel', text: 'Hier wächst weniger als sonst. Andere nennen es kahl, wir nennen es Aussicht. Dafür gibt es zwei Kisten extra.', sign: TEAM } },
  quiet: { name: 'Nachtruhe', letter: { from: 'buero', title: 'Bitte Nachtruhe einhalten', text: 'Heute kommen weniger Besucher. Die anderen haben sich über Ihren Lärm beim Bäumefällen beschwert.', sign: TEAM } },
  stones: { name: 'Hot-Stone-Angebot', letter: { from: 'buero', title: 'Hot Stone zum halben Preis', text: 'Der Vulkan wirft heute fast doppelt so oft. Dafür liegt viel mehr Obsidian herum. Trinkgeld bitte an den Krater.', sign: TEAM } },
};

const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`;
export const nightsText = (n: number) => plural(n, 'Nacht', 'Nächte');
const islandsText = (n: number) => plural(n, 'Insel', 'Inseln');
export const TRIP = {
  name: 'Endlos-Urlaub',
  locked: 'Nach dem Ende der Geschichte wird der Endlos-Urlaub freigeschaltet.',
  intro: 'Immer neue Inseln, jede etwas schwerer als die davor. Dein Werkzeug kommt mit, das Material nicht. Du startest mit leeren Händen, und wenn du untergehst, ist der Urlaub vorbei.',
  goal: 'Es zählt, wie viele Nächte du überstehst.',
  best: (n: number, i: number) => `Dein Rekord: ${nightsText(n)}, dabei ${islandsText(i)} geschafft.`,
  noBest: 'Noch kein Rekord.',
  resume: (n: number) => `Weiter auf Insel ${n}`,
  fresh: 'Neuer Endlos-Urlaub',
  hud: (level: number, nights: number) => `Insel ${level + 1} · ${nightsText(nights)}`,
  hudTitle: (motto: string) => `Motto: ${motto}`,
  extended: 'Urlaub verlängert!',
  sums: (n: number, i: number) => `Bisher hast du ${nightsText(n)} überstanden und ${islandsText(i)} geschafft.`,
  next: (island: string, motto: string) => `Als Nächstes: ${island}, Motto „${motto}“.`,
  over: 'Urlaub vorbei',
  total: (n: number, i: number, time: string, kills: number) => `Du hast ${nightsText(n)} überstanden und ${islandsText(i)} geschafft, in ${time} und mit ${kills} besiegten Angreifern.`,
  record: 'Neuer Rekord!',
};
