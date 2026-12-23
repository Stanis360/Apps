import type { GuideId } from '../logic/guide';

export const GUIDE_TEXT = {
  title: 'Reiseführer', button: (n: number, of: number) => `Reiseführer (${n} von ${of})`,
  intro: 'Was man im Urlaub alles machen kann. Ein Haken heißt: schon ausprobiert.',
};
/** Taste, Name und in einem Satz, wie es geht. */
export const GUIDE_ENTRY: Record<GuideId, { key: string; name: string; text: string }> = {
  photo: { key: '', name: 'Fotosafari', text: 'Lauf zu den Sehenswürdigkeiten mit der Kamera darüber. Das Foto entsteht von selbst.' },
  fish: { key: 'E', name: 'Angeln', text: 'Am Ufer vor einem Fischschwarm auswerfen und ziehen, sobald es beißt.' },
  dive: { key: 'E', name: 'Tauchgang', text: 'Ab dem zweiten Tag wippt eine rote Boje im flachen Wasser. Darunter liegt etwas Versunkenes mit Tresor.' },
  taxi: { key: 'E', name: 'Krabbentaxi', text: 'Wartet ab dem zweiten Tag irgendwo auf der Insel. Kostet drei Beeren und rennt jeden um.' },
  ball: { key: '', name: 'Strandball', text: 'Liegt nahe beim Start. Ein Schlag schießt ihn von Angreifer zu Angreifer, danach kommt er zurück.' },
  surf: { key: 'B', name: 'Surfen', text: 'Bau ein Surfbrett und sammle tagsüber Treibgut ein. Vorsicht, Hai.' },
  task: { key: '', name: 'Animationsprogramm', text: 'Jeden Tag eine kleine Aufgabe oben rechts, zum Beispiel ein Strandlauf.' },
  treasure: { key: '', name: 'Schatzsuche', text: 'In mancher Flaschenpost steckt eine Karte. Grab am roten Kreuz.' },
  gull: { key: 'E', name: 'Kevin zähmen', text: 'Die Möwe mag Beeren. Gefüttert kämpft sie nachts auf deiner Seite.' },
  dish: { key: 'F', name: 'Grillteller', text: 'Am Lagerfeuer aus Fleisch und zwei Beeren. Macht eine Weile stärker und schneller.' },
  honed: { key: '1 bis 3', name: 'Werkzeug verbessern', text: 'Dieselbe Taste noch einmal drücken, wenn genug Material da ist.' },
  strong: { key: 'V', name: 'Verstärken', text: 'Neben einem Bauwerk drücken. Es hält dann fast doppelt so viel aus.' },
  dodge: { key: 'Umschalt', name: 'Knapp ausweichen', text: 'Im letzten Moment rollen. Der nächste Schlag trifft doppelt.' },
  splash: { key: 'C', name: 'Arschbombe', text: 'Kämpfen füllt den Wumms. Ist er voll, spring mitten in die Menge.' },
  nut: { key: 'T', name: 'Knallnuss werfen', text: 'Manche Palmen lassen eine fallen. Die Maus zeigt das Ziel.' },
  streak: { key: '', name: 'Serie', text: 'Besiege drei Angreifer kurz hintereinander.' },
  pest: { key: '', name: 'Nervensäge loswerden', text: 'Ab der zweiten Nacht kommen besondere Gäste mit eigener Macke und guter Beute.' },
  boss: { key: '', name: 'Den Boss besiegen', text: 'In der letzten Nacht kommt der Chef persönlich. Er lässt einen Bauplan da.' },
};
