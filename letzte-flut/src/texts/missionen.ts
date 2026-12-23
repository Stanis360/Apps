import type { Level, MissionId } from '../logic/missions';
import type { Letter } from './briefe';

const TEAM = 'Ihr Team von Ebbe & Flott Reisen';

/** goal steht auf der Auswahlkarte, hud(n, need) während der Mission oben rechts, tip darunter als Hilfe. */
export const MISSION: Record<MissionId, { name: string; goal: (need: number, nights: number) => string; hud: (n: number, need: number) => string; tip: string; won: string; letter: Letter }> = {
  light: {
    name: 'Nachtschicht im Leuchtturm',
    goal: (_, nights) => `Halte den Leuchtturm ${nights} Nächte lang, bis das Rettungsschiff kommt.`,
    hud: () => 'Halte den Leuchtturm, bis das Schiff kommt.',
    tip: 'Mauern und Fallen halten Angreifer ab. Mit E flickst du den Turm.',
    won: 'Das Rettungsschiff hat dein Licht gesehen. Es fährt vorbei und winkt, aber immerhin.',
    letter: { from: 'buero', title: 'Sie wurden befördert!', text: 'Unser Leuchtturmwärter ist im Urlaub. Bei der Konkurrenz. Bitte passen Sie so lange auf den Turm auf. Die Krabben mögen ihn auch sehr, vor allem den Geschmack.', sign: TEAM },
  },
  rush: {
    name: 'Sofortabreise',
    goal: () => 'Fang mit nichts an, bau ein Boot und leg ab, bevor die erste Flut alles verschluckt.',
    hud: () => 'Bau das Boot und leg ab, bevor die Flut alles holt.',
    tip: 'Wrackteile brauchst du diesmal nicht. Eine Steinaxt lohnt sich zuerst.',
    won: 'Du bist weg, und die Insel auch. Das nennt man pünktlich.',
    letter: { from: 'buero', title: 'Check-out war um zehn', text: 'Diese Insel wird heute Abend geschlossen. Für immer. Bitte räumen Sie Ihr Zimmer und hinterlassen Sie den Strand so, wie Sie ihn vorgefunden haben: über Wasser.', sign: TEAM },
  },
  truce: {
    name: 'Bitte nicht hauen',
    goal: (_, nights) => `Überstehe ${nights} Nächte, ohne einen einzigen Angreifer zu besiegen.`,
    hud: () => 'Überlebe, ohne einen Angreifer zu besiegen.',
    tip: 'Du bist schneller als Krabben. Lauf weg oder bau dir eine Festung aus Palisaden.',
    won: 'Keiner Krabbe wurde ein Haar gekrümmt. Dir schon, aber du stehst nicht unter Schutz.',
    letter: { from: 'buero', title: 'Willkommen im Naturschutzgebiet', text: 'Flutkrabben stehen hier unter Schutz. Sie leider nicht. Wer eine Krabbe verletzt, zahlt den Eintritt doppelt. Weglaufen ist kostenlos.', sign: TEAM },
  },
  luggage: {
    name: 'Verlorenes Gepäck',
    goal: (need) => `Finde ${need} von 14 Koffern, bevor das Meer sie holt.`,
    hud: (n, need) => `Koffer gefunden: ${n} von ${need}`,
    tip: 'Der Pfeil zeigt zum nächsten Koffer. Die am Ufer gehen zuerst unter.',
    won: 'Alle Koffer sind da. In fast allen waren nur Handtücher zum Liegenreservieren.',
    letter: { from: 'buero', title: 'Ihr Gepäck ist angekommen', text: 'Nur nicht an einem Stück und nicht bei Ihnen. Es liegt im Umkreis von zwei Kilometern verteilt. Unsere Gepäckausgabe ist sehr naturnah.', sign: TEAM },
  },
  frogs: {
    name: 'Froschkonzert',
    goal: (need, nights) => `Besiege ${need} Angreifer in ${nights} Nächten.`,
    hud: (n, need) => `Angreifer besiegt: ${Math.min(n, need)} von ${need}`,
    tip: 'Mit Q schleuderst du Steine. Fallen zählen auch. Iss rechtzeitig (F).',
    won: 'Ruhe im Dschungel. Der Gast aus Zimmer 12 kann endlich schlafen.',
    letter: { from: 'gast', title: 'Beschwerde wegen Lärm', text: 'Jede Nacht quaken sie, und immer dasselbe Lied. Ich habe an die Wand geklopft, aber es gibt keine Wand. Bitte tun Sie etwas!', sign: 'Der Gast aus Zimmer 12' },
  },
  gems: {
    name: 'Souvenirs vom Vulkan',
    goal: (need) => `Sammle ${need} Obsidian, während der Vulkan nach dir wirft.`,
    hud: (n, need) => `Obsidian: ${n} von ${need}`,
    tip: 'Behalte es in der Tasche. Ein Obsidianspeer kostet dich 4 Stück.',
    won: 'Der Souvenirladen ist wieder voll. Jeder Stein kostet dort 4,99.',
    letter: { from: 'chef', title: 'Kleiner Gefallen', text: 'Der Souvenirladen braucht Nachschub, und Obsidian ist gerade im Angebot. Es fällt quasi vom Himmel. Bitte nicht mit dem Kopf fangen.', sign: 'Der Chef, streng vertraulich' },
  },
  cab: {
    name: 'Berufsverkehr',
    goal: (need, nights) => `Renne mit dem Krabbentaxi in ${nights} Nächten ${need} Mal Angreifer um.`,
    hud: (n, need) => `Umgerannt: ${Math.min(n, need)} von ${need}`,
    tip: 'Du sitzt die ganze Zeit im Taxi. Fahr mitten durch, wende und fahr gleich noch einmal durch.',
    won: 'Schicht vorbei. Beschwerden gab es keine, zumindest keine verständlichen.',
    letter: { from: 'buero', title: 'Aushilfe gesucht: Taxifahrer', text: 'Unser Fahrer hat sich krankgemeldet, das Taxi nicht. Bitte übernehmen Sie die Nachtschicht. Die Vorfahrt ist einfach geregelt: Sie haben sie.', sign: TEAM },
  },
  bounce: {
    name: 'Trampolinpark',
    goal: (need, nights) => `Lass Angreifer in ${nights} Nächten ${need} Mal von Springpilzen fliegen.`,
    hud: (n, need) => `Freiflüge: ${Math.min(n, need)} von ${need}`,
    tip: 'Stell dich hinter einen gepunkteten Springpilz. Wer zu dir will, muss darüber.',
    won: 'Alle Gäste sind geflogen. Der Trampolinpark bekommt fünf Sterne, vor allem beim Aufprall.',
    letter: { from: 'buero', title: 'Neu: unser Trampolinpark', text: 'Bitte testen Sie die Anlage mit einigen Freiwilligen. Freiwillige sind nachts am Ufer zu finden. Haftung übernehmen wir nur für die Hinreise.', sign: TEAM },
  },
  bangs: {
    name: 'Feuerwerk',
    goal: (need, nights) => `Besiege ${need} Angreifer mit Knallnüssen. Du hast ${nights} Nächte.`,
    hud: (n, need) => `Mit Knallnüssen besiegt: ${Math.min(n, need)} von ${need}`,
    tip: 'T wirft eine Nuss zur Maus. Warte, bis mehrere zusammenstehen. Nachschub gibt es an Palmen und bei Besiegten.',
    won: 'Das schönste Feuerwerk der Saison. Leider hat niemand der Zuschauer überlebt.',
    letter: { from: 'chef', title: 'Silvester fällt nicht aus', text: 'Das bestellte Feuerwerk ist im Meer gelandet, aber hier wachsen Nüsse, die knallen. Machen Sie etwas Schönes daraus. Die Krabben kommen von allein in die erste Reihe.', sign: 'Der Chef, streng vertraulich' },
  },
  chiefs: {
    name: 'Beschwerdestelle',
    goal: () => 'Besiege drei Bosse in drei Nächten. Jede Nacht kommt ein anderer.',
    hud: (n, need) => `Bosse besiegt: ${n} von ${need}`,
    tip: 'Weich mit Umschalt aus. Kokoskanonen (R) schießen mit. Bis zum Morgen muss er besiegt sein.',
    won: 'Alle drei Chefs haben sich deine Beschwerde angehört. Nachdrücklich.',
    letter: { from: 'gast', title: 'Ich möchte den Chef sprechen', text: 'Seit drei Wochen verlange ich den Geschäftsführer. Jetzt kommen angeblich gleich drei, nachts, und keiner davon trägt Schuhe. Gehen Sie bitte für mich hin?', sign: 'Der Gast aus Zimmer 12' },
  },
};

export const LEVEL: Record<Level, { name: string; hard: string }> = {
  0: { name: 'Nebensaison', hard: 'leicht' }, 1: { name: 'Hauptsaison', hard: 'mittel' }, 2: { name: 'Schulferien', hard: 'schwer' },
};

export const MISSIONS_TEXT = {
  name: 'Missionen',
  button: (n: number, all: number) => `Missionen (${n} von ${all})`,
  intro: 'Kurze Aufträge mit fester Ausrüstung und eigenem Ziel. Jeden gibt es in drei Schwierigkeiten.',
  locked: (island: string) => `Frei, sobald du die ${island} erreichst.`,
  lockedSecret: 'Frei, sobald du die Geschichte einmal beendet hast.',
  resume: (name: string) => `Weiter: ${name}`,
  hud: (level: Level) => `Mission · ${LEVEL[level].name}`,
  won: 'Auftrag erledigt!',
  lost: 'Auftrag gescheitert',
  first: (level: Level) => `${LEVEL[level].name} geschafft!`,
  score: (time: string, kills: number) => `Zeit: ${time}. Besiegte Angreifer: ${kills}.`,
  harder: (level: Level) => (level === 1 ? 'Weiter in der Hauptsaison' : 'Weiter in den Schulferien'),
  again: 'Noch einmal',
  other: 'Andere Mission',
  luggage: (n: number, need: number) => (n >= need ? 'Das war der letzte Koffer!' : `Koffer ${n} von ${need} gefunden.`),
  rescue: (t: string) => `Geschafft in ${t}`,
};
