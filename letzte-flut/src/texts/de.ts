import type { BuildId, Item, ToolId } from '../logic/balance';
import type { PlaceProblem } from '../logic/actions';
import type { EveningKind } from '../logic/evening';
import type { TaskKind } from '../logic/tasks';
import type { LossCause, PestKind } from '../logic/state';

export const ITEM: Record<Item, string> = { wood: 'Holz', stone: 'Stein', fiber: 'Fasern', berry: 'Beeren', meat: 'Fleisch', wreck: 'Wrackteile', hardwood: 'Hartholz', obsidian: 'Obsidian', nut: 'Knallnuss' };
export const TOOL: Record<ToolId, { name: string; info: string }> = {
  axe: { name: 'Steinaxt', info: 'Bäume fallen doppelt so schnell.' },
  pick: { name: 'Spitzhacke', info: 'Felsen brechen doppelt so schnell.' },
  glass: { name: 'Obsidianspeer', info: 'Fast doppelt so viel Schaden wie der Speer. Gut gegen Panzerkrabben.' },
  sling: { name: 'Schleuder', info: 'Q schießt einen Stein zur Maus. Trifft Frösche auf Abstand.' },
  board: { name: 'Surfbrett', info: 'Lauf ins tiefe Wasser, und du surfst. Draußen schwimmt Treibgut. Nur am Tag, nachts ist Baden verboten.' },
  spear: { name: 'Speer', info: 'Mehr Schaden und mehr Reichweite gegen Krabben.' },
};
/** Verbesserte Werkzeuge: noch einmal dieselbe Taste. */
/** Zuruf bei einer Serie, von drei Siegen an aufwärts. */
export const STREAK_TEXT = ['Dreierpack!', 'Fünf Sterne!', 'Acht auf einen Streich!', 'Das Dutzend ist voll!', 'Legendär!', 'Mitarbeiter des Monats!'];
/** Nervensägen: Name über dem Kopf und beim Auftauchen ein Hinweis auf die Macke. */
export const PEST_TEXT: Record<PestKind, { name: string; hint: string }> = {
  guide: { name: 'Reiseleiter', hint: 'Solange er sein Fähnchen schwenkt, läuft die ganze Gruppe schneller.' },
  towel: { name: 'Liegenreservierer', hint: 'Neben seinem Handtuch tut den anderen alles nur halb so weh.' },
  lotion: { name: 'Sonnenanbeter', hint: 'Cremt sich ständig ein und erholt sich, wenn du ihn in Ruhe lässt.' },
  twin: { name: 'Doppelbucher', hint: 'Hat drei Mitreisende im Gepäck. Sie steigen aus, wenn er fällt.' },
};
export const HONED_TOOL: Record<ToolId, { name: string; info: string }> = {
  axe: { name: 'Rettungsaxt', info: 'Bäume fallen noch schneller und geben anderthalbmal so viel Holz.' },
  pick: { name: 'Goldene Spitzhacke', info: 'Felsen brechen noch schneller und geben anderthalbmal so viel Stein.' },
  spear: { name: 'Grillspieß', info: 'Die Spitze brennt und setzt Angreifer in Brand. Im Wasser geht das Feuer aus.' },
  glass: { name: 'Grillspieß deluxe', info: 'Die Spitze brennt und setzt Angreifer in Brand. Im Wasser geht das Feuer aus.' },
  board: { name: 'Raketenbrett', info: 'Zwei Knallnüsse am Heck. Noch schneller, noch weniger Garantie.' },
  sling: { name: 'Drillingsschleuder', info: 'Ein Stein wird zu dreien, die auffächern.' },
};
export const BUILD: Record<BuildId, { name: string; info: string }> = {
  palisade: { name: 'Palisade', info: 'Hält Krabben auf.' },
  gate: { name: 'Tor', info: 'Du kommst durch, Krabben nicht.' },
  fire: { name: 'Lagerfeuer', info: 'Licht, heilt dich, bremst Krabben. Fleisch isst man nur hier.' },
  boat: { name: 'Bootsgerüst', info: 'Dein Weg von der Insel. Krabben greifen es an.' },
  wall: { name: 'Steinmauer', info: 'Hält dreimal so viel aus wie eine Palisade.' },
  trap: { name: 'Stachelfalle', info: 'Verletzt Krabben, die darüberlaufen. Hält 8 Treffer.' },
  turret: { name: 'Kokoskanone', info: 'Schießt von selbst auf Angreifer in der Nähe. Höchstens 4 Stück. Den Bauplan hat der erste Boss.' },
  puppet: { name: 'Gummi-Urlauber', info: 'Lockt Angreifer zu sich. Wenn er platzt, schleudert er alle ringsum weg. Höchstens 2 Stück.' },
  tower: { name: 'Leuchtturm', info: 'Halte ihn, bis das Rettungsschiff kommt.' },
};
export const PROBLEM: Record<Exclude<PlaceProblem, null>, string> = {
  plan: 'Dafür fehlt dir der Bauplan. Such die Kisten auf der Insel.',
  cost: 'Dafür fehlt Material.',
  far: 'Zu weit weg. Geh näher heran.',
  water: 'Hier steht Wasser.',
  blocked: 'Hier ist kein Platz.',
  second: 'Dein Boot liegt schon bereit.',
  dolls: 'Mehr als zwei Gummi-Urlauber hast du nicht im Gepäck.',
  many: 'Mehr als vier Kokoskanonen darfst du nicht aufstellen.',
};
export const STAGES = ['Rumpf', 'Mast', 'Segel'];
export const CAUSE: Record<LossCause, string> = {
  flood: 'Die letzte Flut hat die Insel verschluckt.',
  swim: 'Die Strömung hat dich mitgerissen.',
  crab: 'Die Kreaturen aus dem Meer waren stärker.',
  shark: 'Der Hai war schneller.',
  chief: 'Der Boss hat Feierabend gemacht, bevor du ihn besiegt hast.',
  bolt: 'Der Blitz hat dich getroffen.',
  jelly: 'Eine Leuchtqualle hat dir das Licht ausgeknipst.',
  lava: 'Ein Lavabrocken hat dich erwischt.',
  hunger: 'Du bist verhungert.',
  tower: 'Der Leuchtturm ist eingestürzt.',
  truce: 'Du hast ein geschütztes Tier besiegt.',
  luggage: 'Das Meer hat zu viele Koffer geholt.',
  time: 'Die Zeit ist um, und es hat nicht gereicht.',
};
/** Was der Reiseveranstalter dazu sagt. */
export const EXCUSE: Record<LossCause, string> = {
  flood: '„Der Pool ist jetzt überall. Ohne Aufpreis!“',
  swim: '„Schwimmen ist im Preis enthalten. Zurückschwimmen nicht.“',
  crab: '„Unser Animationsteam meint es manchmal zu gut.“',
  shark: '„Schwimmen mit Haien kostet normalerweise extra.“',
  chief: '„Beschwerden bitte nur innerhalb der Öffnungszeiten.“',
  bolt: '„Für Wetter haften wir nur bei Sonnenschein.“',
  jelly: '„Strom war im Zimmerpreis enthalten.“',
  lava: '„Die Hot-Stone-Massage ist vom Umtausch ausgeschlossen.“',
  hunger: '„Sie hatten ohne Frühstück gebucht.“',
  tower: '„Wir nennen es jetzt Leuchtruine. Eintritt: 6 Euro.“',
  truce: '„Die Krabbe hat eine Ein-Stern-Bewertung über Sie geschrieben.“',
  luggage: '„Ihr Gepäck macht jetzt einen eigenen Urlaub.“',
  time: '„Verlängerung ist möglich, gegen Aufpreis.“',
};
export const TEXT = {
  day: (n: number) => `Tag ${n}`,
  night: (n: number) => `Nacht ${n}`,
  floodIn: (t: string) => `Flut in ${t}`,
  lastFloodIn: (t: string) => `Letzte Flut in ${t}`,
  nightLeft: (t: string) => `Morgen in ${t}`,
  sinking: (t: string) => `Untergang in ${t}`,
  nightToast: (n: number, last: boolean, frogs: boolean, brutes: boolean) =>
    last ? 'Die letzte Flut. Diesmal geht die ganze Insel unter!'
      : brutes && n === 1 ? 'Jetzt kommen Panzerkrabben. Sie reißen Mauern ein, und Feuer bremst sie nicht.'
      : n > 0 ? 'Die nächste Flut kommt höher, mit mehr Angreifern.'
        : frogs ? 'Das Meer steigt. Achtung, Spuckfrösche! Mauern fangen ihre Spucke ab.' : 'Das Meer steigt. Flutkrabben kommen an Land.',
  weather: { clear: '', rain: 'Regen', fog: 'Nebel', storm: 'Gewitter', ash: 'Ascheregen' },
  forecast: (name: string) => `Nachts: ${name}`,
  weatherToast: {
    clear: '', rain: 'Es regnet. Beeren wachsen schneller nach, aber Feuer hält Angreifer schlechter fern.',
    fog: 'Nebel zieht auf. Du siehst weniger, dafür kommen die Angreifer langsamer voran.',
    storm: 'Gewitter! Blaue Kreise zeigen, wo der Blitz einschlägt. Er trifft auch Angreifer.',
    ash: 'Ascheregen. Du siehst weniger, dafür kommen die Angreifer langsamer voran.',
  },
  visit: {
    gold: 'Eine Goldkrabbe! Fang sie, bevor sie sich vergräbt. Sie muss oft verschnaufen.',
    parcel: 'Ebbe & Flott wirft ein Hilfspaket ab. Leider haben es auch die Krabben gesehen.',
    bottle: 'Am Ufer liegt eine Flasche mit einem Zettel darin. Der Pfeil zeigt dir, wo.',
    trader: 'Schildkröte Herta öffnet ihren Souvenirstand am Ufer. Sie bleibt bis zur Flut.',
  },
  treasure: { map: 'Flaschenpost mit Schatzkarte! Folge dem Pfeil zum roten Kreuz und grab mit Linksklick.', found: 'Der Schatz! Aber erst musst du an den Krabben vorbei.', open: 'Schatz gehoben! Material, drei Knallnüsse und ein Souvenir.' },
  honed: (name: string) => `${name}! Gilt, bis du die Insel verlässt.`,
  shark: 'Eine Flosse! Schlag Haken oder spring mit Umschalt über den Hai.',
  board: 'Surfbrett fertig! Lauf ins tiefe Wasser. Draußen schwimmt Treibgut.',
  dish: 'Grillteller! Eine Weile schlägst du härter und läufst schneller.',
  splash: (n: number) => `Arschbombe des Tages! ${n} auf einen Streich.`,
  insured: 'Versicherungsfall! Du stehst wieder, aber gezahlt wird nur einmal.',
  service: 'Der Zimmerservice war da: Alles ist repariert, und die Feuer brennen.',
  wumms: 'Wumms ist voll! Drück C für eine Arschbombe mitten in die Menge.',
  rage: 'Jetzt ist er wütend und ruft Helfer!',
  goldGone: 'Die Goldkrabbe hat sich vergraben.', goldCaught: 'Goldkrabbe gefangen! Sie hatte die Taschen voll.',
  parcel: 'Im Paket: Holz, Steine, Fasern und Fleisch. Die Rechnung kommt per Post.',
  puffers: 'Neu dabei: Kugelfische. Sie blasen sich an deinen Mauern auf und platzen. Schlag sie vorher in die Menge zurück!',
  hermits: 'Neu dabei: Einsiedlerkrebse. Ihr Haus fängt Schläge von vorn ab. Der dritte Treffer in Folge knackt es.',
  runners: 'Neu dabei: Flitzkrabben. Sie sind schnell und kommen zu zweit, halten aber wenig aus.',
  dayToast: 'Geschafft, die Angreifer ziehen ab. Das Wasser bleibt.',
  arrive: ['', 'Ein Riff hat dein Boot zerschlagen. Für das neue brauchst du Hartholz von den Urwaldriesen.', 'Der Vulkan hat dein Boot in Brand gesetzt. Weich den Lavabrocken aus: Ein gelber Kreis warnt dich.',
    'Lauf auf einen gepunkteten Springpilz, und du fliegst über alles hinweg. Für das Boot brauchst du Hartholz von den Riesenpilzen.'],
  jellies: 'Leuchtquallen schweben über Mauern. Feuer lockt sie an, und wenn sie hell blinken: Abstand halten!',
  needTool: (tool: string) => (tool === 'pick' ? 'Für Obsidian brauchst du eine Spitzhacke.' : 'Für so dicke Stämme brauchst du eine Steinaxt.'),
  wreck: (n: number) => `${n} Wrackteile sind am Ufer angespült. Du brauchst sie fürs Boot.`,
  plan: (name: string) => `Bauplan gefunden: ${name}. Den behältst du für immer.`,
  planKnown: 'Diesen Bauplan kennst du schon. In der Kiste lag Material.',
  supplies: 'Eine Kiste voller Vorräte.',
  stage: (n: number) => (n >= 3 ? 'Das Boot ist fertig! Geh hin und drück E zum Ablegen.' : `${STAGES[n - 1]} fertig. Als Nächstes: ${STAGES[n]}.`),
  leak: 'Dein Boot hat ein Leck! Flicke es mit 10 Holz.',
  rush: 'N: Flut jetzt rufen',
  rushStop: 'N: Doch noch warten',
  rushOn: 'Du rufst die Flut. Noch einmal N hält sie auf.',
  allBeaten: 'Alle besiegt! Der Morgen kommt früher.',
  gull: { seen: 'Eine Möwe namens Kevin beobachtet dich. Er mag Beeren.', tame: 'Kevin gehört jetzt zu dir! Er holt Beute und hilft im Kampf.' },
  shoal: 'Im Wasser springen Fische. Stell dich ans Ufer und drück E zum Angeln.',
  nut: 'Eine Knallnuss! Mit T wirfst du sie zur Maus. Sie erwischt alle Angreifer im Umkreis.',
  dodge: 'Im letzten Moment ausgewichen! Dein nächster Schlag trifft doppelt so stark.',
  bossDead: 'Boss besiegt! Er hat Material und Fleisch dagelassen.',
  bossPlan: 'Neuer Bauplan: Kokoskanone (Taste\u00a0R). Den behältst du für immer.',
  fireOut: 'Das Wasser hat ein Lagerfeuer gelöscht.',
  boatLow: (n: number) => `Achtung: Dieser Platz steht nach Nacht ${n} unter Wasser.`,
};
/** Animationsprogramm: Überschrift und Stand für die Anzeige. */
export const TASKS: Record<TaskKind, { name: string; text: (have: number, need: number) => string }> = {
  shells: { name: 'Muschelsuche', text: (n, all) => `Sammle Perlmuscheln am Ufer: ${n} von ${all}` },
  climb: { name: 'Gipfelyoga', text: () => 'Lauf zur Fahne auf dem Gipfel.' },
  race: { name: 'Strandlauf', text: (n, all) => (n ? `Schnell zur nächsten Fahne: ${n} von ${all}` : `Lauf ${all} Fahnen ab. Ab der ersten läuft die Zeit.`) },
  fell: { name: 'Holzhacken für Anfänger', text: (n, all) => `Fälle Bäume: ${n} von ${all}` },
  build: { name: 'Basteln mit Holz', text: (n, all) => `Bau Palisaden, Tore, Mauern oder Fallen: ${n} von ${all}` },
};
/** Abendprogramm: Name für die Uhr und Ansage am Abend. */
export const EVENING_TEXT: Record<EveningKind, { name: string; toast: string }> = {
  happy: { name: 'Happy Hour', toast: 'Happy Hour! Es kommen viel mehr Angreifer, aber sie halten nur halb so viel aus.' },
  disco: { name: 'Krabben-Disco', toast: 'Krabben-Disco! Wenn die Musik sie packt, tanzen alle und beißen nicht. Dann zuschlagen!' },
  buffet: { name: 'Fleischbuffet', toast: 'Fleischbuffet! Es kommen ein paar mehr, dafür lassen fast alle Fleisch da.' },
  vip: { name: 'VIP-Nacht', toast: 'VIP-Nacht! Es kommen wenige, aber zähe Stammgäste mit Sonnenbrille. Jeder lässt Holz und Steine da.' },
  moon: { name: 'Vollmondparty', toast: 'Vollmondparty! Es ist fast taghell, und alle sind schneller als sonst. Du auch.' },
};
/** Angeln: kurze Rufe über dem Schwimmer. */
export const FISH_TEXT = { bite: 'Beißt!', gone: 'Entwischt!', early: 'Zu früh!', fish: 'Fisch!', big: 'Dicker Fang!', junk: 'Treibgut!', quick: 'Blitzschnell! Doppelt!' };
export const TASK_TEXT = {
  fresh: (name: string) => `Animationsprogramm heute: ${name}. Mitmachen ist freiwillig, lohnt sich aber.`,
  late: 'Zu langsam! Fang noch einmal bei der ersten Fahne an.',
  done: (name: string) => `${name} geschafft! Dafür gibt es Material, zwei Knallnüsse und etwas Leben.`,
  over: 'Das Animationsprogramm ist für heute vorbei.',
};
export const BALL_TEXT = {
  near: 'Ein Strandball! Schlag ihn in die Angreifer, er prallt von einem zum nächsten und kommt zu dir zurück.',
  hits: (n: number) => ['Doppelpass!', 'Dreierpack!', 'Viererkette!', 'Fünfsatz!'][n - 2] ?? `Ballzauber ×${n}!`,
};
export const TAXI_TEXT = {
  here: 'Ein Krabbentaxi wartet auf Fahrgäste. Drei Beeren, und es rennt jeden um, der im Weg steht. Tipp: Es bleibt auch nachts.',
  board: 'Bitte anschnallen! 40 Sekunden freie Fahrt.', end: 'Endstation. Das Taxi gräbt sich ein und macht Feierabend.',
};
/** Tauchgang zum Wrack. */
export const DIVE_TEXT = {
  title: { ship: 'Tauchgang: das Wrack', hotel: 'Tauchgang: Hotel Meerblick', cave: 'Tauchgang: Kristallhöhle' }, air: 'Luft', count: (n: number, of: number) => `Geborgen: ${n} von ${of}`, stop: 'Aufgeben (Esc)', empty: 'Netz ist leer',
  keys: 'WASD: schwimmen. Umschalt: kräftiger Zug. Luftblasen füllen die Lunge. Bring die Beute zurück an die Oberfläche, bevor dir die Luft ausgeht.',
  buoy: 'Am Ufer wippt eine rote Boje. Darunter liegt etwas Versunkenes. Wate hin und drück E zum Tauchen.',
  done: (loot: string) => (loot ? `Aufgetaucht! Im Netz: ${loot}.` : 'Aufgetaucht. Das Netz ist leer.'),
  faint: (loot: string) => `Kevin hat dich herausgezogen. ${loot ? `Gerettet: ${loot}.` : 'Die Beute ist weg.'}`,
  gaveUp: (loot: string) => `Abgebrochen. ${loot ? `Gerettet: ${loot}.` : 'Das Netz ist leer.'}`,
};
/** Überfahrt zwischen den Inseln. */
export const SAIL_TEXT = {
  to: (name: string) => `Kurs: ${name}`,
  keys: 'W und S oder Pfeiltasten: steuern. A und D: bremsen und Gas geben. Leertaste: über Hindernisse springen, außer Felsen.',
  skip: 'Überspringen (Esc)', empty: 'Keine Beute an Bord', hull: 'Rumpf',
  done: (loot: string) => (loot ? `Angekommen! An Bord waren: ${loot}.` : 'Angekommen, aber mit leeren Händen.'),
  wrecked: 'Das Boot ist zerschellt und die Beute versunken. Du wirst an Land gespült.',
  kraken: { rise: 'Klaus, der Krake, wartet noch auf sein Trinkgeld. Weich den Armen aus oder spring darüber!', tip: 'Klaus ist beeindruckt und gibt dir Trinkgeld.', bye: 'Klaus winkt und taucht ab.' },
  offer: 'Unterwegs treibt Ladung vom Kreuzfahrtschiff. Was du einsammelst, hast du auf der nächsten Insel.',
};
export const PROMPT = {
  chest: 'Kiste öffnen', luggage: 'Koffer mitnehmen', deliver: 'Material einbauen', sail: 'Ablegen', parcel: 'Hilfspaket öffnen', treasure: 'Schatz öffnen', trade: 'Souvenir eintauschen', feed: 'Kevin füttern', taxi: 'Ins Krabbentaxi steigen', fish: 'Angel auswerfen', dive: 'Abtauchen', reel: 'Ziehen, sobald etwas beißt', leak: 'Leck flicken', relight: 'Feuer neu entzünden', repair: 'Reparieren', upgrade: 'Verstärken',
  deliverNone: 'Fürs Boot fehlt noch Material',
};
export const ISLAND: Record<string, { name: string; again: string }> = {
  strand: { name: 'Strandinsel', again: 'Neue Strandinsel' },
  dschungel: { name: 'Dschungelinsel', again: 'Neue Dschungelinsel' },
  vulkan: { name: 'Vulkaninsel', again: 'Neue Vulkaninsel' },
  pilz: { name: 'Pilzinsel', again: 'Geheimtipp: Pilzinsel' },
};
export const GOAL = {
  wood: 'Schlag einen Baum: Linksklick gedrückt halten.',
  tool: 'Sammle 3 Holz und 2 Steine und mach eine Steinaxt (Taste\u00a01).',
  boat: 'Bau ein Bootsgerüst weit oben (Taste\u00a07).',
  hullHard: 'Fäll Urwaldriesen für Hartholz und bring es mit Holz zum Boot.',
  hullShroom: 'Fäll Riesenpilze für Hartholz und bring es mit Holz zum Boot.',
  hullGlass: 'Hol Obsidian vom Krater und bring es mit Holz zum Boot.',
  pick: 'Mach eine Spitzhacke (Taste\u00a02). Ohne sie bekommst du kein Obsidian.',
  axe: 'Mach eine Steinaxt (Taste\u00a01). Ohne sie fällst du keinen Urwaldriesen.',
  hull: 'Bring Holz und Stein zum Boot und drück E.',
  protect: 'Morgen früh liegen Wrackteile am Ufer. Schütze das Boot und ruf mit N die Flut, wenn du bereit bist.',
  wreck: 'Such die Wrackteile am Ufer. Sie blinken.',
  finish: 'Bring das fehlende Material zum Boot.',
  leak: 'Flicke das Leck im Boot: 10 Holz.',
  sail: 'Das Boot ist fertig. Leg ab!',
  night: 'Verteidige dich und das Boot, bis es hell wird.',
};
