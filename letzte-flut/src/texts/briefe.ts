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
];

export const STORY = {
  intro: 'Du hast die billigste Kreuzfahrt der Welt gebucht. Jetzt sitzt du auf einer Insel, und jede Nacht steigt das Meer. Bau ein Boot, bevor dein Urlaub ganz ins Wasser fällt.',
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
