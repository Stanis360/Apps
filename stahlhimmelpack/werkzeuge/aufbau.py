"""Die Aufbau-Bilder im Questbuch: wie die Maschinen der ersten Kapitel am besten stehen.

Jeder Aufbau steht hier einmal. Daraus entstehen die Szene zum Nachbauen im Testspiel (szene), die Kameraplätze
(fotos), die Bilder aus den Bildschirmfotos (bilder) und die Einträge fürs Questbuch (questbuch.py liest AUFBAUTEN).

Koordinaten: x nach rechts, y nach oben, z auf den Betrachter zu. Alle Maschinen schauen nach Süden, also zum Betrachter.
Rechts und unten holen Kabel heraus, überall sonst legen sie hinein. Deshalb läuft jede Kette von links nach rechts.
"""
import math
import sys
from pathlib import Path

S, M, AE = "stahlhimmel:", "minecraft:", "ae2:"
STROM, ITEMS, FLUESSIG = 2, 0, 1
ORT = (2000, 100, 2000)
ABSTAND = 64
AUFBAUTEN = {}


class Aufbau:
    def __init__(self, name, de, en, stufe=1):
        self.name, self.titel, self.stufe = name, (de, en), stufe
        self.bloecke, self.kabel, self.enden, self.teile, self.spaeter, self.hinweis = [], [], [], [], [], ("", "")
        self.nr = len(AUFBAUTEN)
        AUFBAUTEN[name] = self

    def block(self, x, z, was, y=0):
        self.bloecke.append((x, y, z, was))

    def m(self, x, z, art, inhalt=(), tanks="", wahl="", stufe=None, y=0):
        """Eine eigene Maschine mit Inhalt."""
        teile = ",".join('{Slot:%d,id:"%s",count:%d}' % (i, k, n) for i, (k, n) in enumerate(inhalt))
        self.block(x, z, f'{S}{art}[facing=south]{{tier:{stufe or self.stufe},items:{{Size:{PLATZ[art]},Items:[{teile}]}},'
                         f'progress:0,waiting:[],tanks:[{tanks}],choice:"{wahl}"}}', y)

    def kiste(self, x, z, inhalt=()):
        teile = ",".join('{Slot:%db,id:"%s",count:%d}' % (i, k, n) for i, (k, n) in enumerate(inhalt))
        self.block(x, z, f"{M}chest[facing=south]{{Items:[{teile}]}}")

    def leitung(self, sorte, *felder, stufe=None):
        self.kabel += [(x, z, sorte, stufe or self.stufe) for x, z in felder]

    def teil(self, orte, de, en):
        """Ein Eintrag der Liste. orte: Felder (x, z) oder (x, z, y), an denen die Nummer steht."""
        self.teile.append(([o if len(o) == 3 else (*o, 0) for o in (orte if isinstance(orte, list) else [orte])], de, en))

    def platz(self, *felder):
        self.spaeter += felder

    def ecke(self):
        return ORT[0] + self.nr * ABSTAND, ORT[1], ORT[2]


PLATZ = {"steam_turbine": 1, "well": 0, "crusher": 3, "washer": 3, "furnace": 4, "centrifuge": 4, "roller": 2, "wire_drawer": 4,
         "assembler": 7, "drill": 5, "scrapyard": 8, "brine_basin": 4, "acid_plant": 12, "acid_bath": 3}


def reihe(z, von, bis):
    return [(x, z) for x in range(von, bis + 1)]


KOHLE, STEIN = (M + "coal", 64), (M + "cobblestone", 64)


def kraftwerk(a, bis):
    """Turbine und Brunnen links hinten, die gelbe Leitung läuft hinter der Reihe. Das bleibt durch alle Bilder gleich."""
    a.m(-3, -1, "well")
    a.m(-2, -1, "steam_turbine", [KOHLE])
    if bis >= -1:
        a.leitung(STROM, *reihe(-1, -1, bis))


# ---------------------------------------------------------------- Dampf
a = Aufbau("turbine", "Dein erster Strom", "Your first power")
kraftwerk(a, -2)
a.teil((-3, -1), "Brunnen, direkt an der Turbine", "Well, right next to the turbine")
a.teil((-2, -1), "Dampfturbine mit Kohle", "Steam turbine with coal")
a.platz((0, 0), (2, 0), (4, 0), (6, 0), (8, 0))
a.hinweis = ("Lass rechts davor eine Reihe von zehn Feldern frei. Dort wächst deine Werkstatt, ohne dass du je umbauen musst.",
             "Keep a row of ten blocks free to the right. Your workshop grows there and you never have to move anything.")

a = Aufbau("brecher", "Strom zum Brecher", "Power for the crusher")
kraftwerk(a, 2)
a.m(2, 0, "crusher", [(M + "raw_iron", 32)])
a.teil((-3, -1), "Brunnen", "Well")
a.teil((-2, -1), "Dampfturbine", "Steam turbine")
a.teil((0, -1), "4 Stromkabel hinter der Reihe", "4 power cables behind the row")
a.teil((2, 0), "Brecher, Vorderseite zu dir", "Crusher, front facing you")
a.platz((0, 0), (4, 0), (6, 0), (8, 0))
a.hinweis = ("Lass zwischen zwei Maschinen immer ein Feld frei. Da kommt später ein oranges Kabel hinein.",
             "Always leave one block free between two machines. An orange cable goes there later.")

a = Aufbau("wasche", "Brecher und Waschtrommel", "Crusher and washing drum")
kraftwerk(a, 4)
a.m(2, 0, "crusher", [(M + "raw_iron", 32)])
a.m(4, 0, "washer", [(S + "crushed_iron", 32)])
a.m(4, 0, "well", y=1)
a.teil((-2, -1), "Turbine mit ihrem Brunnen", "Turbine with its well")
a.teil((1, -1), "Stromkabel, zwei Stück mehr", "Power cables, two more")
a.teil((2, 0), "Brecher", "Crusher")
a.teil((4, 0), "Waschtrommel, oben drauf ein zweiter Brunnen", "Washing drum with a second well on top")
a.platz((0, 0), (6, 0), (8, 0))
a.hinweis = ("Ein Brunnen füllt auch nach unten. Oben auf der Trommel steht er keinem Kabel im Weg.",
             "A well also fills downwards. On top of the drum it is never in the way of a cable.")

a = Aufbau("rohstoff", "Drei Quellen, eine genügt", "Three sources, one is enough")
a.leitung(STROM, *reihe(-1, -1, 10))
a.m(0, 0, "drill", [(S + "drill_head_1", 1), STEIN], wahl="stahlhimmel:drill/iron")
a.kiste(1, 0)
a.m(5, 0, "scrapyard", [STEIN], wahl="stahlhimmel:scrapyard/iron")
a.kiste(6, 0)
a.m(10, 0, "brine_basin", [(M + "gravel", 64)], wahl="stahlhimmel:brine_basin/iron")
a.m(9, 0, "well")
a.kiste(11, 0)
a.teil((0, 0), "Bohrturm mit Bohrkopf und Bruchstein", "Drill rig with drill head and cobblestone")
a.teil((5, 0), "Schrottplatz, braucht nur Strom", "Scrapyard, needs only power")
a.teil((10, 0), "Solebecken mit Kies, Brunnen links", "Brine basin with gravel, well on its left")
a.teil([(1, 0), (6, 0), (11, 0)], "Kiste direkt daneben, sie füllt sich von allein", "Chest right next to it, it fills by itself")
a.teil((3, -1), "Stromkabel dahinter", "Power cables behind")
a.hinweis = ("In deiner Werkstatt kommt die Quelle ganz links in die Reihe, vor den Brecher.",
             "In your workshop the source goes to the far left of the row, before the crusher.")


def werkstatt(a, zentrifuge):
    kraftwerk(a, 8)
    a.m(0, 0, "drill", [(S + "drill_head_1", 1), STEIN], wahl="stahlhimmel:drill/iron")
    a.m(2, 0, "crusher")
    a.m(4, 0, "washer")
    a.m(4, 0, "well", y=1)
    if zentrifuge:
        a.m(6, 0, "centrifuge")
    a.m(8, 0, "furnace")
    a.kiste(9, 0)


a = Aufbau("werkstatt1", "Deine fertige Werkstatt der Stufe 1", "Your finished tier 1 workshop")
werkstatt(a, False)
a.teil((-2, -1), "Turbine und Brunnen", "Turbine and well")
a.teil((0, 0), "Bohrturm oder eine andere Quelle", "Drill rig or another source")
a.teil((2, 0), "Brecher", "Crusher")
a.teil((4, 0), "Waschtrommel mit Brunnen oben drauf", "Washing drum with a well on top")
a.teil((8, 0), "Industrieofen", "Industrial furnace")
a.teil((9, 0), "Kiste für die Barren", "Chest for the ingots")
a.teil((6, -1), "10 Stromkabel dahinter", "10 power cables behind")
a.platz((6, 0))
a.hinweis = ("Das Feld vor dem Ofen bleibt frei für die Zentrifuge der Stufe 2. Bis dahin trägst du das Erz von Hand weiter.",
             "The spot before the furnace stays free for the tier 2 centrifuge. Until then you carry the ore by hand.")

# ---------------------------------------------------------------- Niederspannung
a = Aufbau("montage", "Die Bauecke", "The crafting corner", 2)
a.leitung(STROM, *reihe(-1, -1, 4))
a.m(0, 0, "roller", [(M + "iron_ingot", 64)])
a.kiste(1, 0)
a.m(2, 0, "wire_drawer", [(M + "copper_ingot", 64)])
a.kiste(3, 0)
a.m(4, 0, "assembler", [(S + "iron_plate", 32), (S + "copper_wire", 64), (M + "redstone", 32)])
a.teil((0, 0), "Walzwerk", "Rolling mill")
a.teil((2, 0), "Drahtzieher", "Wire drawer")
a.teil((4, 0), "Montagetisch", "Assembly table")
a.teil([(1, 0), (3, 0)], "Kisten für Platten, Drähte und Fertiges", "Chests for plates, wires and finished parts")
a.teil((-1, -1), "Stromkabel mit zwei Ringen", "Power cables with two rings")
a.hinweis = ("Maschinen legen Fertiges von selbst in eine Kiste daneben. So liegen alle Teile griffbereit neben dem Montagetisch.",
             "Machines put finished goods into a chest next to them. All parts end up right beside the assembly table.")

a = Aufbau("kette", "Die erste Kette, ganz von allein", "The first chain, all on its own", 2)
werkstatt(a, True)
a.leitung(ITEMS, (1, 0), (3, 0), (5, 0), (7, 0), stufe=1)
a.teil((0, 0), "Bohrturm, hier kommt das Erz her", "Drill rig, the ore comes from here")
a.teil((2, 0), "Brecher", "Crusher")
a.teil((4, 0), "Waschtrommel mit Brunnen", "Washing drum with well")
a.teil((6, 0), "Zentrifuge", "Centrifuge")
a.teil((8, 0), "Industrieofen", "Industrial furnace")
a.teil((9, 0), "Kiste für die Barren", "Chest for the ingots")
a.teil([(1, 0), (3, 0), (5, 0), (7, 0)], "Je ein Itemkabel dazwischen", "One item cable in each gap")
a.teil((-2, -1), "Turbine und Brunnen, wie gehabt", "Turbine and well, as before")
a.hinweis = ("Kabel holen rechts heraus und legen links hinein. Schauen alle Maschinen zu dir, musst du nichts einstellen. Bis zu vier Erze laufen zugleich durch.",
             "Cables take out on the right and put in on the left. If all machines face you, there is nothing to set. Up to four ores run through at once.")

a = Aufbau("stahl", "Ein Ofen nur für Stahl", "A furnace just for steel", 2)
a.leitung(STROM, *reihe(-1, -1, 2))
a.kiste(0, 0, [(M + "iron_ingot", 64), KOHLE, KOHLE])
a.leitung(ITEMS, (1, 0), stufe=1)
a.enden.append((1, 0, ITEMS, "WEST"))
a.m(2, 0, "furnace")
a.kiste(3, 0)
a.teil((0, 0), "Kiste mit Eisen und Kohle", "Chest with iron and coal")
a.teil((1, 0), "Itemkabel, an der Kiste auf Herausholen", "Item cable, set to take out at the chest")
a.teil((2, 0), "Industrieofen auf Stufe 2, im Menü Stahl gewählt", "Tier 2 industrial furnace, steel picked in its menu")
a.teil((3, 0), "Kiste für den Stahl", "Chest for the steel")
a.teil((-1, -1), "Stromkabel mit zwei Ringen", "Power cables with two rings")
a.hinweis = ("Klick mit dem Kabelschlüssel auf das Kabelende an der linken Kiste und stell es auf Herausholen.",
             "Click the cable end at the left chest with the cable wrench and set it to take out.")

# ---------------------------------------------------------------- Das digitale Lager
def gurt(*seiten, kabel="fluix_glass_cable"):
    """Ein ME-Kabel, wahlweise mit einer Konsole auf der Vorderseite."""
    return f'{AE}cable_bus{{cable:{{id:"{AE}{kabel}"}}' + "".join(f',{s}:{{id:"{AE}{t}"}}' for s, t in seiten) + "}"


LAUFWERK = AE + 'drive[facing=south]{inv:{item0:{id:"ae2:item_storage_cell_1k",count:1},item1:{id:"ae2:item_storage_cell_4k",count:1}}}'

a = Aufbau("fluix", "Ladegerät und Wasserloch", "Charger and water hole", 2)
a.leitung(STROM, (-1, 0), (-2, 0))
a.block(0, 0, AE + "charger[facing=south]")
a.block(3, 0, M + "water", y=-1)
a.teil((0, 0), "Ladegerät", "Charger")
a.teil((-1, 0), "Stromkabel", "Power cable")
a.teil((3, 0), "Loch im Boden mit einem Eimer Wasser", "Hole in the ground with one bucket of water")
a.hinweis = ("Quarz laden, dann mit Redstone und Netherquarz ins Loch werfen. Aus dem Loch schwimmt nichts weg.",
             "Charge the quartz, then drop it into the hole with redstone and nether quartz. Nothing floats away.")

a = Aufbau("gravierer", "Fünf Gravurmaschinen", "Five inscribers", 2)
a.leitung(STROM, *reihe(-1, -1, 5))
for i, druck in enumerate(("logic_processor_press", "calculation_processor_press", "engineering_processor_press", "silicon_press")):
    a.block(i, 0, AE + "inscriber[facing=south]{inv:{item0:{id:\"ae2:%s\",count:1}}}" % druck)
a.block(5, 0, AE + "inscriber[facing=south]")
a.teil([(0, 0), (1, 0), (2, 0)], "Logik, Rechnen, Technik: je ein Druck", "Logic, calculation, engineering: one press each")
a.teil((3, 0), "Siliziumdruck", "Silicon press")
a.teil((5, 0), "Ohne Druck, hier wird zusammengesetzt", "No press, parts are joined here")
a.teil((-1, -1), "Stromkabel dahinter", "Power cables behind")
a.hinweis = ("Links entstehen die Plättchen. Rechts kommt das Muster nach oben, Silizium nach unten und Redstone in die Mitte.",
             "The plates are made on the left. On the right the circuit goes on top, silicon below and redstone in the middle.")

a = Aufbau("me_netz", "Dein erstes Lager", "Your first storage", 2)
a.leitung(STROM, (-2, 0), (-1, 0))
a.block(0, 0, AE + "energy_acceptor")
a.block(1, 0, gurt())
a.block(2, 0, gurt(("south", "crafting_terminal")))
a.block(3, 0, gurt())
a.block(4, 0, LAUFWERK)
a.teil((-1, 0), "Dein Stromkabel", "Your power cable")
a.teil((0, 0), "Energieakzeptor", "Energy acceptor")
a.teil([(1, 0), (3, 0)], "3 Glasfaserkabel", "3 glass cables")
a.teil((2, 0), "Fertigungskonsole, vorn auf dem Kabel", "Crafting terminal, on the front of the cable")
a.teil((4, 0), "Laufwerk mit Speicherzellen", "Drive with storage cells")
a.hinweis = ("Mehr braucht es am Anfang nicht. Ohne Controller dürfen bis zu acht Geräte daran hängen.",
             "That is all you need at first. Without a controller up to eight devices may be connected.")

a = Aufbau("me_schnittstelle", "Barren direkt ins Lager", "Ingots straight into storage", 2)
a.leitung(STROM, *reihe(-1, -2, 2))
a.leitung(ITEMS, (-1, 0), stufe=1)
a.m(-2, 0, "centrifuge", [(S + "washed_iron", 64)])
a.m(0, 0, "furnace")
a.block(1, 0, AE + "interface")
a.block(2, 0, gurt())
a.block(3, 0, gurt(("south", "crafting_terminal")))
a.block(3, -1, AE + "energy_acceptor")
a.block(4, 0, LAUFWERK)
a.teil((0, 0), "Der Ofen am Ende deiner Kette", "The furnace at the end of your chain")
a.teil((1, 0), "ME-Schnittstelle statt der Kiste", "ME interface instead of the chest")
a.teil((2, 0), "ME-Kabel zu deinem Netz", "ME cable to your network")
a.teil((3, -1), "Energieakzeptor am Stromkabel", "Energy acceptor on the power cable")
a.teil((4, 0), "Laufwerk", "Drive")
a.hinweis = ("Tausch die Kiste gegen die Schnittstelle, sonst bleibt alles, wie es ist.",
             "Swap the chest for the interface, everything else stays as it is.")


def zentrale(a):
    a.leitung(STROM, (-3, 0), (-2, 0))
    a.block(-1, 0, AE + "energy_acceptor")
    a.block(0, 0, AE + "controller")
    a.block(1, 0, gurt(kabel="fluix_smart_cable"))


a = Aufbau("me_controller", "Das Netz mit Controller", "The network with a controller", 2)
zentrale(a)
a.block(2, 0, gurt(("south", "crafting_terminal"), kabel="fluix_smart_cable"))
a.block(3, 0, gurt(kabel="fluix_smart_cable"))
a.block(4, 0, LAUFWERK)
for x, z in ((0, -1), (0, -2), (1, -2), (2, -2), (3, -2)):
    a.block(x, z, gurt(kabel="fluix_smart_cable"))
a.block(4, -2, AE + "interface")
a.teil((-1, 0), "Energieakzeptor", "Energy acceptor")
a.teil((0, 0), "Controller", "Controller")
a.teil((2, 0), "Kabel für Konsole und Laufwerk", "Cable for terminal and drive")
a.teil((4, 0), "Laufwerk", "Drive")
a.teil((2, -2), "Zweites Kabel nur für Maschinen", "Second cable just for machines")
a.teil((4, -2), "Schnittstelle an einer Maschine", "Interface at a machine")
a.hinweis = ("Nimm für jeden Bereich eine eigene Seite des Controllers. So trägt jedes Kabel seine eigenen acht Geräte.",
             "Use a separate side of the controller for each area. Every cable then carries its own eight devices.")

a = Aufbau("cpu", "Das Lager baut selbst", "Storage that crafts", 2)
zentrale(a)
a.block(2, 0, gurt(("south", "pattern_encoding_terminal"), kabel="fluix_smart_cable"))
a.block(3, 0, gurt(("south", "crafting_terminal"), kabel="fluix_smart_cable"))
a.block(4, 0, AE + "pattern_provider")
a.block(5, 0, AE + "molecular_assembler")
a.block(1, -1, LAUFWERK)
a.block(3, -1, AE + "1k_crafting_storage")
a.teil((0, 0), "Controller mit Energieakzeptor", "Controller with energy acceptor")
a.teil((1, -1), "Laufwerk", "Drive")
a.teil((2, 0), "Schablonenkonsole", "Pattern encoding terminal")
a.teil((3, 0), "Fertigungskonsole", "Crafting terminal")
a.teil((3, -1, 0.75), "Fertigungsspeicher, am Kabel dahinter", "Crafting storage, on the cable behind")
a.teil((4, 0), "Schablonen-Provider", "Pattern provider")
a.teil((5, 0), "Molekularer Assembler direkt daran", "Molecular assembler right next to it")
a.hinweis = ("Provider und Assembler müssen sich berühren. Um einen Provider passen bis zu fünf Assembler.",
             "Provider and assembler have to touch. Up to five assemblers fit around one provider.")

a = Aufbau("muster_maschine", "Bestellen beim Montagetisch", "Ordering from the assembly table", 2)
a.leitung(STROM, *reihe(-1, -1, 3))
a.m(0, 0, "assembler")
a.block(1, 0, AE + "pattern_provider")
a.block(2, 0, gurt(kabel="fluix_smart_cable"))
a.block(3, 0, gurt(kabel="fluix_smart_cable"))
a.block(4, 0, AE + "controller")
a.block(4, -1, AE + "energy_acceptor")
a.teil((0, 0), "Montagetisch", "Assembly table")
a.teil((1, 0), "Schablonen-Provider, direkt daneben", "Pattern provider, right next to it")
a.teil((2, 0), "ME-Kabel zu deinem Netz", "ME cable to your network")
a.teil((4, 0), "Dein Controller", "Your controller")
a.teil((-1, -1), "Stromkabel dahinter", "Power cables behind")
a.hinweis = ("Genauso geht es mit jeder anderen Maschine: Provider daneben, fertig. Kisten und Itemkabel kommen weg.",
             "It works the same with any other machine: provider next to it, done. No chests or item cables there.")

# ---------------------------------------------------------------- Mittelspannung
a = Aufbau("saeurewerk", "Dein erstes Säurewerk", "Your first acid plant", 3)
for p in range(-2, 3):
    for r in range(-2, 3):
        if max(abs(p), abs(r)) == 2:
            a.block(p, r, S + "frame_" + ("brass" if p == 1 and r == 2 else "dark" if (p + r) % 2 else "light"))
for y in range(1, 4):
    for p in (-2, 2):
        for r in (-2, 2):
            a.block(p, r, S + "frame_" + ("lamp" if y == 3 else "dark"), y)
a.m(0, 0, "acid_plant", [(S + "sulfur", 64)])
a.kiste(-4, 1, [(S + "sulfur", 64)] * 4)
a.leitung(ITEMS, (-3, 1), stufe=1)
a.enden.append((-3, 1, ITEMS, "WEST"))
a.m(-3, 0, "well", stufe=1)
a.leitung(STROM, *reihe(4, -5, 0), (-1, 3))
a.leitung(FLUESSIG, (1, 3), stufe=1)
a.m(1, 4, "acid_bath", [(S + "crushed_nickel", 32)])
a.teil((0, 0), "Säurewerk in der Mitte, Rahmen 5 x 5", "Acid plant in the centre, 5 x 5 frame")
a.teil((-4, 1), "Kiste mit Schwefel, Kabel auf Herausholen", "Chest with sulfur, cable set to take out")
a.teil((-3, 0), "Brunnen direkt am Rahmen", "Well right at the frame")
a.teil((1, 2), "Messingblock, hier kommt die Säure heraus", "Brass block, the acid comes out here")
a.teil((1, 3), "Flüssigkeitskabel", "Fluid cable")
a.teil((1, 4), "Säurebad", "Acid bath")
a.teil((-4, 4), "Stromkabel mit drei Ringen", "Power cables with three rings")
a.hinweis = ("Nimm Messing nur dort, wo etwas herauskommen soll. An allen anderen Blöcken der unteren Kante geht es hinein.",
             "Use brass only where something should come out. All other blocks of the bottom edge take things in.")

# Welche Quest welches Bild bekommt und welches Kapitel eine große Übersicht unter dem Baum
QUESTBILDER = {"turbine": "turbine", "brecher": "brecher", "wasche": "wasche", "rohstoff": "rohstoff", "indofen": "werkstatt1", "r_wahl": "rohstoff",
               "montage": "montage", "itemkabel": "kette", "stahl": "stahl", "fluix": "fluix", "gravierer": "gravierer", "me_netz": "me_netz",
               "me_schnittstelle": "me_schnittstelle", "me_controller": "me_controller", "cpu": "cpu", "muster_maschine": "muster_maschine",
               "saeurewerk": "saeurewerk"}
KAPITELBILDER = {"k1_dampf": ("werkstatt1", "indofen"), "k2_niederspannung": ("kette", "itemkabel"), "k3_lager": ("cpu", "cpu"), "k4_mittelspannung": ("saeurewerk", "saeurewerk")}


# ---------------------------------------------------------------- Szene
def szene(probe=False):
    """Befehle, die alle Aufbauten nebeneinander auf einen gekachelten Boden stellen. probe: mit Strom, auch wo das Bild nur die Leitung zeigt."""
    out = []
    for a in AUFBAUTEN.values():
        X, Y, Z = a.ecke()
        out.append(f"forceload add {X - 31} {Z - 40} {X + 31} {Z + 20}")
        out.append(f"fill {X - 30} {Y} {Z - 40} {X + 30} {Y + 6} {Z + 14} air")
        out.append(f"fill {X - 30} {Y - 1} {Z - 40} {X + 30} {Y - 1} {Z + 14} {M}cyan_terracotta")
        for z in range(-40, 15):
            for x in range(-30, 31):
                if (x + z) % 2:
                    out.append(f"setblock {X + x} {Y - 1} {Z + z} {M}gray_concrete")
        for x, y, z, was in a.bloecke:
            out.append(f"setblock {X + x} {Y + y} {Z + z} {was}")
        if probe and not any("steam_turbine" in b[3] for b in a.bloecke):
            strom = [k for k in a.kabel if k[2] == STROM]
            x, z = min(k[0] for k in strom), strom[0][1]
            out.append(f"setblock {X + x - 1} {Y} {Z + z} {S}steam_turbine[facing=south]{{tier:{a.stufe},items:{{Size:1,Items:[{{Slot:0,id:\"{M}coal\",count:64}}]}},"
                       f"progress:0,waiting:[],tanks:[],choice:\"\"}}")
            out.append(f"setblock {X + x - 2} {Y} {Z + z} {S}well")
        out += [f"K {X + x} {Y} {Z + z} {sorte} {stufe}" for x, z, sorte, stufe in a.kabel]
        out += [f"E {X + x} {Y} {Z + z} {sorte} {seite}" for x, z, sorte, seite in a.enden]
    return out


# ---------------------------------------------------------------- Kamera
BILD = (1920, 1080)
SICHT, DREHUNG, NEIGUNG = 30.0, 197.0, 37.0


class Kamera:
    """Dieselbe Rechnung wie im Spiel: Damit sitzen die Nummern genau auf den Maschinen."""

    def __init__(self, a):
        g, n = math.radians(DREHUNG), math.radians(NEIGUNG)
        self.vor = (-math.sin(g) * math.cos(n), -math.sin(n), math.cos(g) * math.cos(n))
        self.rechts = (-math.cos(g), 0.0, -math.sin(g))
        v, r = self.vor, self.rechts
        self.oben = (r[1] * v[2] - r[2] * v[1], r[2] * v[0] - r[0] * v[2], r[0] * v[1] - r[1] * v[0])
        self.brenn = BILD[1] / 2 / math.tan(math.radians(SICHT / 2))
        dicke = {1: 0.5, 2: 0.8, 3: 1.1}[a.stufe]
        ecken = []
        for x, y, z, was in a.bloecke + [(x, 0, z, "") for x, z, *_ in a.kabel]:
            gross = any(k in was for k in ("turbine", "drill", "scrapyard", "brine"))
            b, h = (dicke, 2.2 * dicke + 0.6) if gross else (0.5, 1)
            ecken += [(x + 0.5 + i * b, y + j * h, z + 0.5 + k * b) for i in (-1, 1) for j in (0, 1) for k in (-1, 1)]
        self.ecken = ecken
        mitte = [(min(e[i] for e in ecken) + max(e[i] for e in ecken)) / 2 for i in range(3)]
        self.weg = 60.0
        for _ in range(60):  # Näher heran, bis es passt, und dabei auf die Mitte des Bildes rücken
            self.ort = [mitte[i] - self.vor[i] * self.weg for i in range(3)]
            p = [self.punkt(*e) for e in ecken]
            l, r_, o, u = min(q[0] for q in p), max(q[0] for q in p), min(q[1] for q in p), max(q[1] for q in p)
            mx, my = (l + r_ - BILD[0]) / 2 * self.weg / self.brenn, (o + u - BILD[1]) / 2 * self.weg / self.brenn
            mitte = [mitte[i] + self.rechts[i] * mx - self.oben[i] * my for i in range(3)]
            self.weg = max(9.0, self.weg * max((r_ - l) / (BILD[0] * 0.86), (u - o) / (BILD[1] * 0.80)))
        self.rand = (o, u)

    def punkt(self, x, y, z):
        d = [x - self.ort[0], y - self.ort[1], z - self.ort[2]]
        t = sum(a * b for a, b in zip(d, self.vor))
        return BILD[0] / 2 + self.brenn * sum(a * b for a, b in zip(d, self.rechts)) / t, BILD[1] / 2 - self.brenn * sum(a * b for a, b in zip(d, self.oben)) / t


def fotos():
    """Befehle, die den Spieler an jeden Kameraplatz stellen."""
    for a in AUFBAUTEN.values():
        k, e = Kamera(a), a.ecke()
        yield a.name, "tp @s %.3f %.3f %.3f %g %g" % (e[0] + k.ort[0], e[1] + k.ort[1] - 1.62, e[2] + k.ort[2], DREHUNG, NEIGUNG)


# ---------------------------------------------------------------- Bilder
BREITE = 320  # Breite im Questbuch, in Punkten der Oberfläche
MAL = 4  # So viel feiner ist das Foto. Damit bleibt es auch bei großer Oberfläche scharf.
RAND, GRUND, HELL, MESSING, GRAU = "#47416b", "#2b2745", "#efe5d2", "#e0b44c", "#9a92bd"
FARBE = {STROM: "#ffd23f", ITEMS: "#f0883a", FLUESSIG: "#3fa9f0", "me": "#a77be0"}


class Schrift:
    """Die Schrift aus Minecraft selbst, damit die Liste aussieht wie der Text darüber. ordner: assets aus der Minecraft-Jar."""

    def __init__(self, ordner):
        import json
        from PIL import Image
        self.zeichen = {" ": (None, 4, 0)}
        for p in json.loads((Path(ordner) / "minecraft/font/include/default.json").read_text())["providers"]:
            if p["type"] != "bitmap":
                continue
            blatt = Image.open(Path(ordner) / "minecraft/textures" / p["file"].split(":")[1]).convert("RGBA").getchannel("A")
            h, b = blatt.height // len(p["chars"]), blatt.width // len(p["chars"][0])
            for r, zeile in enumerate(p["chars"]):
                for c, z in enumerate(zeile):
                    if z == "\0" or z in self.zeichen or z == " ":
                        continue
                    bild = blatt.crop((c * b, r * h, (c + 1) * b, (r + 1) * h))
                    kasten = bild.getbbox()
                    if kasten:
                        self.zeichen[z] = (bild, kasten[2] + 1, 7 - p["ascent"])

    def breite(self, text):
        return sum(self.zeichen[z][1] for z in text)

    def schreib(self, bild, x, y, text, farbe):
        from PIL import Image
        for z in text:
            maske, weiter, runter = self.zeichen[z]
            if maske:
                bild.paste(Image.new("RGB", maske.size, farbe), (x, y + runter), maske.point(lambda v: 255 if v > 100 else 0))
            x += weiter

    def zeilen(self, text, platz):
        out = [""]
        for wort in text.split(" "):
            probe = f"{out[-1]} {wort}".strip()
            if out[-1] and self.breite(probe) > platz:
                out.append(wort)
            else:
                out[-1] = probe
        return out


def marke(schrift, nr):
    """Das kleine Schild mit der Nummer."""
    from PIL import Image, ImageDraw
    b = Image.new("RGBA", (11, 11), (0, 0, 0, 0))
    z = ImageDraw.Draw(b)
    z.rounded_rectangle((0, 0, 10, 10), 2, "#1b1830")
    z.rounded_rectangle((1, 1, 9, 9), 1, MESSING)
    t = str(nr)
    schrift.schreib(b, 6 - (schrift.breite(t) - 1) // 2 - 1, 2, t, "#1b1830")
    return b


def foto(a, quelle, schrift, nummern=True):
    """Bildschirmfoto zuschneiden, Nummern auf die Teile, gestrichelte Felder für später."""
    from PIL import Image, ImageDraw
    k = Kamera(a)
    bild = Image.open(quelle).convert("RGB")
    z = ImageDraw.Draw(bild)
    for x, zz in a.spaeter:
        e = [k.punkt(x + i, 0.02, zz + j) for i, j in ((0.06, 0.06), (0.94, 0.06), (0.94, 0.94), (0.06, 0.94))]
        for (x0, y0), (x1, y1) in zip(e, e[1:] + e[:1]):
            for t in range(0, 10, 2):
                z.line([(x0 + (x1 - x0) * t / 9, y0 + (y1 - y0) * t / 9), (x0 + (x1 - x0) * (t + 1) / 9, y0 + (y1 - y0) * (t + 1) / 9)], HELL, 4)
    faktor = BREITE * MAL / BILD[0]
    oben, unten = k.rand
    hoehe = min(max(unten - oben + 150, 100 * MAL / faktor), BILD[1])
    y0 = int(min(max((oben + unten - hoehe) / 2 - 15, 0), BILD[1] - hoehe))
    punkte = round(hoehe * faktor / MAL)
    bild = bild.crop((0, y0, BILD[0], y0 + round(punkte * MAL / faktor))).resize((BREITE * MAL, punkte * MAL), Image.LANCZOS)
    kabelfelder = {(x, zz) for x, zz, *_ in a.kabel}
    for nr, (orte, *_), in enumerate(a.teile, 1) if nummern else ():
        for x, zz, y in orte:
            kabel = (x, zz) in kabelfelder or any(b[0] == x and b[2] == zz and "cable_bus" in b[3] and "terminal" not in b[3] for b in a.bloecke)
            boden = any(b[:3] == (x, -1, zz) for b in a.bloecke)
            if kabel or boden:
                px, py = k.punkt(x + 0.5, 0 if boden else 0.1 if (x, zz) in kabelfelder else 0.5, zz + 0.5)
            else:  # vorn auf die untere Kante, da verdeckt das Schild am wenigsten
                px, py = k.punkt(x + 0.5, y + 0.1, zz + 1)
            m = marke(schrift, nr).resize((11 * MAL, 11 * MAL), Image.NEAREST)
            bild.paste(m, (round(px * faktor) - 22, round((py - y0) * faktor) - 22), m)
    ImageDraw.Draw(bild).rectangle((0, 0, bild.width - 1, bild.height - 1), outline=RAND, width=MAL)
    return bild.quantize(200, dither=Image.Dither.NONE)


def plan(a, schrift, zelle=15):
    """Der Grundriss: jedes Kästchen ist ein Block."""
    from PIL import Image, ImageDraw
    felder = [(x, z) for x, y, z, _ in a.bloecke] + [(x, z) for x, z, *_ in a.kabel] + list(a.spaeter)
    x0, x1, z0, z1 = min(f[0] for f in felder), max(f[0] for f in felder), min(f[1] for f in felder), max(f[1] for f in felder)
    bild = Image.new("RGB", ((x1 - x0 + 1) * zelle + 1, (z1 - z0 + 1) * zelle + 1), "#201d36")
    d = ImageDraw.Draw(bild)
    for i in range(x1 - x0 + 2):
        d.line((i * zelle, 0, i * zelle, bild.height), "#3a3560")
    for i in range(z1 - z0 + 2):
        d.line((0, i * zelle, bild.width, i * zelle), "#3a3560")
    ecke = lambda x, z: ((x - x0) * zelle, (z - z0) * zelle)  # noqa: E731
    da = {(x, z): was for x, y, z, was in a.bloecke if y < 1}
    will = {STROM: ("stahlhimmel", "charger", "inscriber", "acceptor"), ITEMS: ("stahlhimmel", "chest"), FLUESSIG: ("acid_bath", "frame_brass")}

    def leitung(x, z, farbe, passt):
        px, pz = ecke(x, z)
        m = zelle // 2
        d.rectangle((px + m - 1, pz + m - 1, px + m + 2, pz + m + 2), farbe)
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if passt(x + dx, z + dz):
                d.rectangle((px + (m - 1 if dx <= 0 and dx != -1 else 0 if dx < 0 else m), pz + (m - 1 if dz == 0 else 0 if dz < 0 else m),
                             px + (m + 2 if dx <= 0 else zelle), pz + (m + 2 if dz <= 0 else zelle)), farbe)

    for x, z, sorte, _ in a.kabel:
        eigene = {(k[0], k[1]) for k in a.kabel if k[2] == sorte}
        leitung(x, z, FARBE[sorte], lambda p, q: (p, q) in eigene or any(w in da.get((p, q), "").split("[")[0].split("{")[0] for w in will[sorte])
                and "well" not in da[(p, q)])
    for (x, z), was in da.items():
        if "cable_bus" in was:
            leitung(x, z, FARBE["me"], lambda p, q: "ae2:" in da.get((p, q), "").split("{")[0] and not any(w in da[(p, q)] for w in ("charger", "ae2:inscriber")))
    for (x, z), was in da.items():
        if "cable_bus" in was:
            if "terminal" in was:  # die Konsole sitzt vorn auf dem Kabel
                px, pz = ecke(x, z)
                d.rectangle((px + 3, pz + zelle - 4, px + zelle - 3, pz + zelle - 1), HELL)
            continue
        px, pz = ecke(x, z)
        fuell, kante = next(v for k, v in (("water", ("#2f6fc4", "#5b9be8")), ("well", ("#2f7fb8", "#7cc6f2")), ("chest", ("#7a5426", "#b98a4a")), ("frame_brass", (MESSING, "#f6dc93")),
                                           ("frame", ("#5a5388", "#7d75ad")), ("ae2", ("#c9c4d8", "#f4f1fa")), ("stahl", (RAND, HELL))) if k in was)
        d.rectangle((px + 1, pz + 1, px + zelle - 1, pz + zelle - 1), fuell, kante)
        if "facing=south" in was and "chest" not in was and "well" not in was:  # Vorderseite
            d.rectangle((px + 4, pz + zelle - 2, px + zelle - 4, pz + zelle - 1), MESSING if "ae2" not in was else "#7a4fc0")
    for x, z in a.spaeter:
        px, pz = ecke(x, z)
        for i in range(2, zelle - 1, 4):
            for p in ((px + i, pz + 2), (px + i, pz + zelle - 2), (px + 2, pz + i), (px + zelle - 2, pz + i)):
                d.rectangle((p[0], p[1], p[0] + (1 if p[1] in (pz + 2, pz + zelle - 2) else 0), p[1] + (0 if p[1] in (pz + 2, pz + zelle - 2) else 1)), GRAU)
    for nr, (orte, *_) in enumerate(a.teile, 1):
        for x, z, y in orte:
            px, pz = ecke(x, z)
            m = marke(schrift, nr)
            bild.paste(m, (px + 2, pz + 2), m)
    return bild


def liste(a, schrift, en):
    """Grundriss, Teile und Tipp in einem Bild, Punkt für Punkt so groß wie die Oberfläche."""
    from PIL import Image, ImageDraw
    p = plan(a, schrift)
    neben = p.width <= 130
    spalte = BREITE - p.width - 26 if neben else (BREITE - 24) // 2
    eintraege = [(nr, schrift.zeilen(t[2 if en else 1], spalte - 16)) for nr, t in enumerate(a.teile, 1)]
    hoehen = [max(13, 10 * len(z) + 3) for _, z in eintraege]
    if neben:
        spalten = [list(zip(eintraege, hoehen))]
    else:
        halb = (len(eintraege) + 1) // 2
        spalten = [list(zip(eintraege, hoehen))[:halb], list(zip(eintraege, hoehen))[halb:]]
    tipp = schrift.zeilen(a.hinweis[en], BREITE - 20)
    kopf = ("Seen from above, front at the bottom" if en else "Von oben gesehen, vorn ist unten") + (
        (". Dashed: for later" if en else ". Gestrichelt: für später") if a.spaeter else "")
    hoch = max(sum(h for _, h in s) for s in spalten)
    mitte = max(p.height, hoch) if neben else p.height + 7 + hoch
    bild = Image.new("RGB", (BREITE, 8 + 13 + mitte + 6 + 10 * len(tipp) + 6), GRUND)
    d = ImageDraw.Draw(bild)
    d.rectangle((0, 0, bild.width - 1, bild.height - 1), outline=RAND)
    schrift.schreib(bild, 9, 7, kopf, GRAU)
    y = 20
    bild.paste(p, (9, y) if neben else ((BREITE - p.width) // 2, y))
    for i, s in enumerate(spalten):
        x, yy = (p.width + 18, y) if neben else (9 + i * (spalte + 6), y + p.height + 7)
        for (nr, zeilen), h in s:
            m = marke(schrift, nr)
            bild.paste(m, (x, yy), m)
            for n, t in enumerate(zeilen):
                schrift.schreib(bild, x + 15, yy + 2 + 10 * n, t, HELL)
            yy += h
    y += mitte + 5
    d.line((9, y - 2, BREITE - 10, y - 2), RAND)
    for n, t in enumerate(tipp):
        schrift.schreib(bild, 9, y + 3 + 10 * n, t, MESSING)
    return bild


TEXTUREN = Path(__file__).parent.parent / "overrides/kubejs/assets/stahlhimmelpack/textures/aufbau"


def bilder(fotos_ordner, assets):
    schrift = Schrift(assets)
    TEXTUREN.mkdir(parents=True, exist_ok=True)
    for name in {n for n, _ in KAPITELBILDER.values()}:
        bild = foto(AUFBAUTEN[name], Path(fotos_ordner) / f"{name}.png", schrift, False)
        bild.convert("RGB").resize((bild.width // 2, bild.height // 2)).quantize(128).save(TEXTUREN / f"{name}_frei.png", optimize=True)
    for a in AUFBAUTEN.values():
        foto(a, Path(fotos_ordner) / f"{a.name}.png", schrift).save(TEXTUREN / f"{a.name}.png", optimize=True)
        for en in (False, True):
            liste(a, schrift, en).quantize(64).save(TEXTUREN / f"{a.name}_{'en' if en else 'de'}.png", optimize=True)


if __name__ == "__main__":
    if sys.argv[1] == "szene":
        Path(sys.argv[2]).write_text("\n".join(szene("probe" in sys.argv)) + "\n")
    elif sys.argv[1] == "fotos":
        for name, befehl in fotos():
            print(name, befehl)
    elif sys.argv[1] == "bilder":
        bilder(sys.argv[2], sys.argv[3])
