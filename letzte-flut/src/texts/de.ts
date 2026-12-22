import type { BuildId, Item, ToolId } from '../logic/balance';
import type { PlaceProblem } from '../logic/actions';
import type { LossCause } from '../logic/state';

export const ITEM: Record<Item, string> = { wood: 'Holz', stone: 'Stein', fiber: 'Fasern', berry: 'Beeren', meat: 'Fleisch', wreck: 'Wrackteile', hardwood: 'Hartholz' };
export const TOOL: Record<ToolId, { name: string; info: string }> = {
  axe: { name: 'Steinaxt', info: 'Bäume fallen doppelt so schnell.' },
  pick: { name: 'Spitzhacke', info: 'Felsen brechen doppelt so schnell.' },
  sling: { name: 'Schleuder', info: 'Q schießt einen Stein zur Maus. Trifft Frösche auf Abstand.' },
  spear: { name: 'Speer', info: 'Mehr Schaden und mehr Reichweite gegen Krabben.' },
};
export const BUILD: Record<BuildId, { name: string; info: string }> = {
  palisade: { name: 'Palisade', info: 'Hält Krabben auf.' },
  gate: { name: 'Tor', info: 'Du kommst durch, Krabben nicht.' },
  fire: { name: 'Lagerfeuer', info: 'Licht, heilt dich, bremst Krabben. Fleisch isst man nur hier.' },
  boat: { name: 'Bootsgerüst', info: 'Dein Weg von der Insel. Krabben greifen es an.' },
  wall: { name: 'Steinmauer', info: 'Hält dreimal so viel aus wie eine Palisade.' },
  trap: { name: 'Stachelfalle', info: 'Verletzt Krabben, die darüberlaufen. Hält 8 Treffer.' },
};
export const PROBLEM: Record<Exclude<PlaceProblem, null>, string> = {
  plan: 'Dafür fehlt dir der Bauplan. Such die Kisten auf der Insel.',
  cost: 'Dafür fehlt Material.',
  far: 'Zu weit weg. Geh näher heran.',
  water: 'Hier steht Wasser.',
  blocked: 'Hier ist kein Platz.',
  second: 'Dein Boot liegt schon bereit.',
};
export const STAGES = ['Rumpf', 'Mast', 'Segel'];
export const CAUSE: Record<LossCause, string> = {
  flood: 'Die letzte Flut hat die Insel verschluckt.',
  swim: 'Die Strömung hat dich mitgerissen.',
  crab: 'Die Kreaturen aus dem Meer waren stärker.',
  hunger: 'Du bist verhungert.',
};
export const TEXT = {
  day: (n: number) => `Tag ${n}`,
  night: (n: number) => `Nacht ${n}`,
  floodIn: (t: string) => `Flut in ${t}`,
  lastFloodIn: (t: string) => `Letzte Flut in ${t}`,
  nightLeft: (t: string) => `Morgen in ${t}`,
  sinking: (t: string) => `Untergang in ${t}`,
  nightToast: (n: number, last: boolean, frogs: boolean) =>
    last ? 'Die letzte Flut. Diesmal geht die ganze Insel unter!'
      : n > 0 ? 'Die nächste Flut kommt höher, mit mehr Angreifern.'
        : frogs ? 'Das Meer steigt. Achtung, Spuckfrösche! Mauern fangen ihre Spucke ab.' : 'Das Meer steigt. Flutkrabben kommen an Land.',
  dayToast: 'Geschafft, die Angreifer ziehen ab. Das Wasser bleibt.',
  arrive: 'Ein Riff hat dein Boot zerschlagen. Für das neue brauchst du Hartholz von den Urwaldriesen.',
  needAxe: 'Für den Urwaldriesen brauchst du eine Steinaxt.',
  wreck: (n: number) => `${n} Wrackteile sind am Ufer angespült. Du brauchst sie fürs Boot.`,
  plan: (name: string) => `Bauplan gefunden: ${name}. Den behältst du für immer.`,
  planKnown: 'Diesen Bauplan kennst du schon. In der Kiste lag Material.',
  supplies: 'Eine Kiste voller Vorräte.',
  stage: (n: number) => (n >= 3 ? 'Das Boot ist fertig! Geh hin und drück E zum Ablegen.' : `${STAGES[n - 1]} fertig. Als Nächstes: ${STAGES[n]}.`),
  leak: 'Dein Boot hat ein Leck! Flicke es mit 10 Holz.',
  fireOut: 'Das Wasser hat ein Lagerfeuer gelöscht.',
  boatLow: (n: number) => `Achtung: Dieser Platz steht nach Nacht ${n} unter Wasser.`,
};
export const PROMPT = {
  chest: 'Kiste öffnen', deliver: 'Material einbauen', sail: 'Ablegen', leak: 'Leck flicken', relight: 'Feuer neu entzünden', repair: 'Reparieren',
  deliverNone: 'Fürs Boot fehlt noch Material',
};
export const ISLAND: Record<string, { name: string; again: string }> = {
  strand: { name: 'Strandinsel', again: 'Neue Strandinsel' },
  dschungel: { name: 'Dschungelinsel', again: 'Neue Dschungelinsel' },
};
export const GOAL = {
  wood: 'Schlag einen Baum: Linksklick gedrückt halten.',
  tool: 'Sammle 3 Holz und 2 Steine und mach eine Steinaxt (Taste 1).',
  boat: 'Bau ein Bootsgerüst weit oben (Taste 7).',
  hullHard: 'Fäll Urwaldriesen für Hartholz und bring es mit Holz zum Boot.',
  axe: 'Mach eine Steinaxt (Taste 1). Ohne sie fällst du keinen Urwaldriesen.',
  hull: 'Bring Holz und Stein zum Boot und drück E.',
  protect: 'Schütze das Boot mit Palisaden und Feuer. Morgen früh liegen Wrackteile am Ufer.',
  wreck: 'Such die Wrackteile am Ufer. Sie blinken.',
  finish: 'Bring das fehlende Material zum Boot.',
  leak: 'Flicke das Leck im Boot: 10 Holz.',
  sail: 'Das Boot ist fertig. Leg ab!',
  night: 'Verteidige dich und das Boot, bis es hell wird.',
};
