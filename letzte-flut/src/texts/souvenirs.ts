import type { StarId } from '../logic/rating';
import type { PerkId } from '../logic/perks';

/** Name, Wirkung und der Kommentar des Reiseveranstalters. */
export const PERK_TEXT: Record<PerkId, { name: string; text: string; joke: string }> = {
  flipflops: { name: 'Flipflops', text: 'Du läufst 15 % schneller.', joke: 'Nur echt mit dem Geräusch.' },
  sunscreen: { name: 'Sonnencreme LSF 500', text: 'Treffer tun dir ein Viertel weniger weh.', joke: 'Schützt auch gegen Scheren.' },
  buffet: { name: 'All-inclusive-Bändchen', text: 'Du wirst fast halb so schnell hungrig.', joke: 'Das Buffet war leider schon leer.' },
  gym: { name: 'Fitnessraum-Karte', text: 'Deine Schläge machen 30 % mehr Schaden.', joke: 'Der Fitnessraum ist ein Stein.' },
  lounger: { name: 'Handtuch für die Liege', text: 'Du heilst von selbst dreimal so schnell.', joke: 'Reserviert seit 1987.' },
  magnet: { name: 'Kühlschrankmagnet', text: 'Beute in der Nähe kommt zu dir.', joke: 'Ein Kühlschrank ist nicht enthalten.' },
  craft: { name: 'Bastelkurs-Urkunde', text: 'Bäume, Steine und Pflanzen geben ein Drittel mehr.', joke: 'Kursziel: ein Boot. Kursdauer: jetzt.' },
  tape: { name: 'Klebeband', text: 'Reparieren wirkt mehr als doppelt so gut.', joke: 'Hält auch unser Flugzeug zusammen.' },
  urchin: { name: 'Seeigel-Deko', text: 'Wer in deine Mauern beißt, verletzt sich.', joke: 'Bitte nicht auf die Liege legen.' },
  floaties: { name: 'Schwimmflügel', text: 'Du schwimmst schneller, und die Strömung schadet dir kaum.', joke: 'Bis 30 Kilo. Also nur für den linken Arm.' },
  energy: { name: 'Energydrink', text: 'Du kannst doppelt so oft ausweichen.', joke: 'Geschmack: gelb.' },
  fan: { name: 'Souvenirpaddel', text: 'Du triffst breiter und stößt Angreifer weiter weg.', joke: 'Das Boot dazu kostet extra.' },
  lighter: { name: 'Grillanzünder', text: 'Dein Feuer verbrennt Angreifer in der Nähe.', joke: 'Riecht nach Sommer und Krabbe.' },
  frisbee: { name: 'Frisbee', text: 'Sie kreist um dich und trifft Angreifer von selbst.', joke: 'Kommt immer zurück. Leider.' },
  flash: { name: 'Blitzlicht', text: 'Weichst du knapp aus, sind alle ringsum kurz geblendet.', joke: 'Rote Augen inklusive.' },
  chili: { name: 'Chilisoße', text: 'Jeder dritte Schlag in Folge setzt Angreifer in Brand.', joke: 'Schärfegrad: Kündigung.' },
  pool: { name: 'Zehnerkarte Freibad', text: 'Dein Wumms füllt sich viel schneller, und die Arschbombe reicht weiter.', joke: 'Springen vom Beckenrand ausdrücklich erlaubt.' },
  stopwatch: { name: 'Stoppuhr', text: 'Serien halten länger, und jede Stufe heilt dich etwas.', joke: 'Vom Bademeister. Er sucht sie noch.' },
  insurance: { name: 'Reiserücktritt', text: 'Einmal je Insel stehst du wieder auf, statt unterzugehen.', joke: 'Selbstbeteiligung: ein Bein.' },
  service: { name: 'Zimmerservice', text: 'Jeden Morgen sind alle Bauwerke wie neu, und die Feuer brennen.', joke: 'Bitte nicht stören.' },
  snorkel: { name: 'Schnorchelset', text: 'Beim Tauchen reicht die Luft doppelt so lang, und Waten bremst dich nicht.', joke: 'Vorbesitzer unbekannt.' },
  shell: { name: 'Glücksmuschel', text: 'Besiegte Angreifer lassen öfter Essen fallen.', joke: 'Man hört darin die Kasse rauschen.' },
};
/** Nachtbewertung am Morgen. */
export const NIGHT_STARS: Record<StarId, string> = { calm: 'Höchstens 2 Treffer kassiert', tidy: 'Kein Bauwerk verloren', empty: 'Alle Angreifer heimgeschickt' };
export const NIGHT_GRADE = ['Null Sterne. Das Kissen lag wohl falsch.', 'Ein Stern. Sauber, aber laut.', 'Zwei Sterne. Gern wieder, mit Helm.', 'Drei Sterne! Das Hotel hat selbst nur einen.'];
export const OFFER = {
  title: 'Wähle ein Souvenir',
  morning: 'Eine Nacht geschafft! Ebbe & Flott schenkt dir eine Kleinigkeit.',
  trade: 'Herta breitet ihre Ware aus: „Umtausch nur mit Kassenzettel.“',
  treasure: 'Ganz unten in der Schatzkiste liegt noch etwas.',
  photos: 'Dein Album ist voll. Die Reiseleitung ist gerührt.',
  loot: 'Der Boss hat das hier fallen lassen.',
  keep: 'Es gilt, bis du die Insel verlässt.',
  keepTrip: 'Es gilt für den ganzen Endlos-Urlaub.',
};
export const BOSS_TEXT = ['Direktor Kneifzange', 'Kapellmeister Quaak', 'Sicherheitschef Glut', 'Nachtportier Wabbel'];
/** Unterzeile beim Auftritt. */
export const BOSS_ROLE = ['leitet das Resort mit harter Schere', 'dirigiert das Abendkonzert, Eintritt: dein Boot', 'kontrolliert Taschen, Koffer und Vulkane', 'hat den Generalschlüssel, aber keine Knochen'];
export const BOSS_HINT = [
  'Hebt er die Scheren, lauf aus dem roten Kreis oder weich mit Umschalt aus!',
  'Bläht er sich auf, spuckt er in alle Richtungen. Such Deckung oder weich aus!',
  'Er ruft Lavabrocken auf dich herab. Bleib in Bewegung!',
  'Leuchtet der Ring, lauf ganz nah an ihn heran! Dort trifft er dich nicht.',
];
