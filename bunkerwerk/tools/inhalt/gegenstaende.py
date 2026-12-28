"""Alle eigenen Gegenstände, die kein Metall sind. Zeile: id | form | farbe | deutsch | englisch"""
from . import metalle
from .hallen import HALLEN

TEXT = """
# Pulver
staub_kohle | staub | #2B2B2E | Kohlenstaub | Coal Dust
staub_quarz | staub | #EDE6DC | Quarzstaub | Quartz Dust
staub_obsidian | staub | #3B2A55 | Obsidianstaub | Obsidian Dust
staub_diamant | staub | #7FE6DE | Diamantstaub | Diamond Dust
staub_schwefel | staub | #E8DC3A | Schwefel | Sulfur
staub_salz | staub | #F4F1EA | Salz | Salt
staub_holz | staub | #B98B55 | Holzmehl | Wood Flour
staub_stein | staub | #8D8D8D | Steinmehl | Stone Flour
erzsand | staub | #7A5F52 | Erzsand | Ore Sand
druse | bruch | #9A7BC8 | Kristalldruse | Crystal Geode
# Schmelzen
schlacke | bruch | #4A4038 | Schlacke | Slag
koks | bruch | #3C3C42 | Koks | Coke
elektrode | stab | #45454D | Graphitelektrode | Graphite Electrode
feuerfestziegel | ziegel | #D9B48A | Feuerfestziegel | Refractory Brick
tiegel | tiegel | #6E5A4C | Schmelztiegel | Crucible
gussform | form | #9A7C5C | Gussform | Casting Mould
# Mechanik
gehaeuse_1 | gehaeuse | #9AA0A4 | Eisengehäuse | Iron Casing
gehaeuse_2 | gehaeuse | #6C7780 | Stahlgehäuse | Steel Casing
gehaeuse_3 | gehaeuse | #585D7C | Titanstahlgehäuse | Titanium Steel Casing
motor | motor | #C06A3A | Motor | Motor
motor_stark | motor | #3E63C9 | Starkmotor | Heavy Motor
pumpe | pumpe | #4E82B4 | Pumpe | Pump
heizspule | spule | #E2602A | Heizspule | Heating Coil
spule | spule | #E0734D | Kupferspule | Copper Coil
magnet | magnet | #C23B3B | Magnet | Magnet
lager | ring | #AEB6BC | Kugellager | Ball Bearing
welle | stab | #A8ADB2 | Welle | Shaft
ventil | ventil | #B4552F | Ventil | Valve
duese | duese | #8C9298 | Düse | Nozzle
filter | filter | #C8C0A8 | Filtereinsatz | Filter Cartridge
leiterplatte | platine | #3F8F4F | Leere Leiterplatte | Blank Circuit Board
schaltkreis_1 | platine | #6BBF59 | Einfache Schaltung | Simple Circuit
schaltkreis_2 | platine | #3F9FD8 | Verbesserte Schaltung | Improved Circuit
greifarm | greifarm | #E0A030 | Greifarm | Gripper Arm
turbinenrad | rad | #9FB0BC | Turbinenrad | Turbine Wheel
bohrkopf | bohrkopf | #70767C | Bohrkopf | Drill Head
saegeblatt | rad | #C4CCD2 | Sägeblatt | Saw Blade
schleifscheibe | rad | #9C6B4A | Schleifscheibe | Grinding Wheel
fraeskopf | bohrkopf | #3A3F45 | Hartmetallfräser | Carbide Cutter
# Chemie
kunststoff | platte | #E6E6E0 | Kunststoff | Plastic
gummi | platte | #2E2E30 | Gummi | Rubber
epoxid | brocken | #D8A23A | Epoxidharz | Epoxy Resin
natron | staub | #EEF2F4 | Natron | Soda
katalysator | gitter | #C9B26A | Katalysator | Catalyst
aktivkohle | staub | #1E1E22 | Aktivkohle | Activated Carbon
graphit | barren | #55555E | Graphit | Graphite
siliziumkristall | kristall | #6F7C90 | Siliziumkristall | Silicon Boule
tiefenkristall | kristall | #38C6B4 | Tiefenkristall | Deep Crystal
dotierstoff | flasche | #C77BD8 | Dotierstoff | Dopant
kohlefaser | gewebe | #303036 | Kohlefaser | Carbon Fibre
# Leben
naehrsubstrat | brocken | #8A5A3A | Nährsubstrat | Nutrient Substrate
algen | blatt | #3E9A4A | Algen | Algae
biomasse | brocken | #6B8E3A | Biomasse | Biomass
zellkultur | schale | #E89AA8 | Zellkultur | Cell Culture
eiweiss | brocken | #E8C8A0 | Eiweißmasse | Protein Mass
koeder | flasche | #A03A50 | Beuteessenz | Loot Essence
# Baustoffe
zement | staub | #A9A79F | Zement | Cement
pressmasse | brocken | #5A3A28 | Pressmasse | Moulding Compound
isolator | isolator | #7A4A30 | Isolator | Insulator
glasfaser | gewebe | #D4ECEC | Glasfaser | Glass Fibre
fasermatte | gewebe | #A8D0B8 | Fasermatte | Fibre Mat
keramik | platte | #F0E8DC | Technische Keramik | Technical Ceramic
linse | linse | #B8E4F4 | Linse | Lens
# Recycling
schrott | schrott | #8A6A50 | Mischschrott | Mixed Scrap
blechschrott | schrott | #9AA2A8 | Blechschrott | Sheet Scrap
altelektronik | schrott | #4F7F58 | Altelektronik | E-Waste
altkabel | draht | #7A4038 | Altkabel | Old Cable
altbatterie | zelle | #6A7A40 | Altbatterie | Old Battery
altreifen | ring | #2A2A2C | Altreifen | Old Tyre
altglas | bruch | #A8D8C0 | Altglas | Glass Cullet
restmuell | schrott | #6E6455 | Restmüll | Residual Waste
altplatine | platine | #5F7A48 | Altplatine | Salvaged Board
altkupfer | barren | #A85A3C | Altkupfer | Salvaged Copper
metallkorn | bruch | #A0A098 | Metallkorn | Metal Granules
filterstaub | staub | #7C7468 | Filterstaub | Filter Dust
asche | staub | #B0ACA6 | Asche | Ash
schrottballen | ballen | #80705E | Schrottballen | Scrap Bale
# Elektronik
wafer | scheibe | #7C88A0 | Wafer | Wafer
wafer_belichtet | scheibe | #B07CC8 | Belichteter Wafer | Exposed Wafer
wafer_fertig | scheibe | #5AB0D8 | Geätzter Wafer | Etched Wafer
maske | platte | #8A3FA8 | Belichtungsmaske | Photomask
chip_logik | chip | #4F6FD8 | Logikchip | Logic Chip
chip_speicher | chip | #3FA86A | Speicherchip | Memory Chip
chip_leistung | chip | #D8783A | Leistungschip | Power Chip
kondensator | bauteil | #3A5AB8 | Kondensator | Capacitor
widerstand | bauteil | #C8A878 | Widerstand | Resistor
transistor | bauteil | #38383E | Transistor | Transistor
platine_fein | platine | #2F5FA8 | Feinleiterplatte | Fine Circuit Board
schaltkreis_3 | platine | #8A5AE0 | Präzisionsschaltkreis | Precision Circuit
schaltkreis_4 | platine | #E0A83A | Hochleistungsrechner | High Performance Computer
datenkabel | kabel | #4FD0D8 | Datenkabel | Data Cable
leistungskabel | kabel | #D85A3A | Leistungskabel | Power Cable
steuereinheit | geraet | #7A5CD6 | Steuereinheit | Control Unit
lasermodul | geraet | #E83A4A | Lasermodul | Laser Module
akkuzelle | zelle | #5AC85A | Akkuzelle | Battery Cell
# Hochtechnik
kristall_geladen | kristall | #6AF0FF | Geladener Tiefenkristall | Charged Deep Crystal
feldspule | spule | #5AD1E8 | Feldspule | Field Coil
nanofaser | gewebe | #6A8CA8 | Nanofaser | Nanofibre
vakuumkapsel | kapsel | #B8C8D8 | Vakuumkapsel | Vacuum Capsule
urmaterie | kugel | #A040E0 | Urmaterie | Primal Matter
schaltkreis_5 | platine | #4FF0D0 | Quantenrechner | Quantum Computer
plasmazelle | zelle | #F070F0 | Plasmazelle | Plasma Cell
"""

MEISTER = {
    "zerlegen": ("Ewiger Mahlstein", "Everlasting Millstone"), "schmelzen": ("Flammenherz", "Heart of Flame"),
    "mechanik": ("Großes Uhrwerk", "Grand Clockwork"), "chemie": ("Stein der Weisen", "Philosopher's Stone"),
    "leben": ("Samen der Welt", "Seed of the World"), "baustoffe": ("Schlussstein", "Keystone"),
    "recycling": ("Kreislaufring", "Ring of Renewal"), "elektronik": ("Denkendes Auge", "Thinking Eye"),
    "hochtechnik": ("Gebändigter Stern", "Tamed Star"),
}
AUSBAU = {2: ("#4FC3F7", "4 Aufträge gleichzeitig", "4 jobs at once"), 3: ("#66BB6A", "16 Aufträge gleichzeitig", "16 jobs at once"),
          4: ("#FFB300", "64 Aufträge gleichzeitig", "64 jobs at once"), 5: ("#E040FB", "256 Aufträge gleichzeitig", "256 jobs at once")}


def alle():
    """Liste von (id, form, farbe, de, en, zusatz)."""
    out = [(*g, {}) for g in metalle.gegenstaende()]
    for z in TEXT.strip().splitlines():
        if z.strip() and not z.startswith("# "):
            out.append((*[t.strip() for t in z.split("|")], {}))
    for n, (f, _, _) in AUSBAU.items():
        out.append((f"ausbau_{n}", "ausbau", f, f"Ausbausatz Stufe {n}", f"Upgrade Kit Tier {n}", {"art": "ausbau", "stufe": n}))
    for h, (_, farbe, de, en) in HALLEN.items():
        out.append((f"bauplan_{h}", "bauplan", farbe, f"Bauplan {de}", f"Blueprint: {en}", {"art": "bauplan", "halle": h}))
    for h, (de, en) in MEISTER.items():
        out.append((f"meister_{h}", "meister", HALLEN[h][1], de, en, {"halle": h}))
    return out
