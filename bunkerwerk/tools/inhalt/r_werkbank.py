"""Werkbank, Ofen und Steinsägentisch."""
from . import bloecke, hallen, metalle
from .dsl import MOD, ergebnis, zutat

# Muster jeder Maschine:  A B A / C Bauplan D / A Gehäuse A
# maschine: A B C D Gehäuse
BAU = {
    "zerlegen": """
brecher barren_eisen flint piston piston gehaeuse_1
muehle barren_eisen smooth_stone flint redstone gehaeuse_1
hammerwerk barren_eisen piston stone redstone gehaeuse_1
ultraschallbad platte_kupfer glass draht_kupfer bucket gehaeuse_1
magnetabscheider platte_eisen motor magnet spule gehaeuse_2
saeurebad platte_blei pumpe glass rohr_kupfer gehaeuse_2
zentrifuge platte_stahl motor lager welle gehaeuse_2
flotationsbecken platte_zinn pumpe filter glass gehaeuse_2""",
    "schmelzen": """
lichtbogenofen barren_eisen redstone barren_kupfer coal furnace
walzwerk barren_eisen piston smooth_stone redstone gehaeuse_1
drahtzieher barren_eisen flint barren_kupfer redstone gehaeuse_1
legierungsofen platte_kupfer furnace brick redstone gehaeuse_1
giesserei platte_eisen bucket brick clay_ball gehaeuse_1
hochofen bricks furnace platte_eisen platte_kupfer gehaeuse_1
sinterofen platte_stahl heizspule bricks schaltkreis_1 gehaeuse_2
stranggussanlage platte_stahl pumpe heizspule rohr_kupfer gehaeuse_2""",
    "mechanik": """
montagearm platte_stahl piston draht_kupfer redstone gehaeuse_1
drehbank platte_eisen barren_stahl piston draht_kupfer gehaeuse_1
stanze platte_stahl piston piston redstone gehaeuse_1
schleifmaschine platte_eisen smooth_stone draht_kupfer flint gehaeuse_1
fraese platte_stahl motor stab_stahl zahnrad_eisen gehaeuse_1
biegemaschine platte_stahl motor stab_stahl zahnrad_bronze gehaeuse_1
gewindeschneider platte_stahl motor stab_stahl lager gehaeuse_1
schweissroboter platte_stahl greifarm schaltkreis_1 heizspule gehaeuse_1""",
    "chemie": """
mischreaktor platte_invar motor pumpe duese gehaeuse_2
trennsaeule rohr_stahl heizspule ventil filter gehaeuse_2
elektrolysebad platte_blei stab_kupfer pumpe elektrode gehaeuse_2
kristallzuechter platte_aluminium heizspule tiegel schaltkreis_2 gehaeuse_2
gasverfluessiger rohr_kupfer motor turbinenrad ventil gehaeuse_2
cracker feuerfestziegel heizspule rohr_stahl ventil gehaeuse_2
druckreaktor platte_stahl ventil pumpe schaltkreis_2 gehaeuse_2
filterpresse platte_invar piston filter pumpe gehaeuse_2""",
    "leben": """
pflanzenkammer glass heizspule pumpe dirt gehaeuse_2
baumkammer glass motor pumpe saegeblatt gehaeuse_2
naehrstoffmischer platte_aluminium motor duese hopper gehaeuse_2
zelltank glass pumpe heizspule schaltkreis_2 gehaeuse_2
beutesimulator platte_stahl schaltkreis_2 gitterrost magnet gehaeuse_2
algentank glass pumpe duese glowstone_dust gehaeuse_2
pilzkeller platte_kupfer pumpe dirt schaltkreis_1 gehaeuse_2
gaertank #minecraft:planks ventil heizspule rohr_kupfer gehaeuse_2""",
    "baustoffe": """
betonmischer platte_stahl motor hopper zahnrad_stahl gehaeuse_2
ziegelpresse feuerfestziegel piston gussform heizspule gehaeuse_2
glasblaeser feuerfestziegel duese rohr_kupfer heizspule gehaeuse_2
steinsaege platte_stahl motor saegeblatt saegeblatt gehaeuse_2
fliesenpresse platte_stahl piston gussform heizspule gehaeuse_2
faerbebad platte_zinn pumpe motor bucket gehaeuse_2
spritzguss platte_stahl duese gussform schaltkreis_1 gehaeuse_2
webmaschine #minecraft:planks motor feder_stahl greifarm gehaeuse_2""",
    "recycling": """
schredder platte_stahl motor saegeblatt zahnrad_stahl gehaeuse_2
sortierer platte_eisen greifarm hopper schaltkreis_2 gehaeuse_2
entloeter platte_kupfer heizspule greifarm schaltkreis_1 gehaeuse_2
ballenpresse platte_stahl piston motor gitterrost gehaeuse_2
metallfilter platte_invar tiegel filter heizspule gehaeuse_2
aschewaescher platte_zinn pumpe filter motor gehaeuse_2
batterieoeffner platte_blei saegeblatt greifarm motor gehaeuse_2
restofen feuerfestziegel heizspule gitterrost turbinenrad gehaeuse_2""",
    "elektronik": """
waferschneider kunststoff motor_stark saegeblatt schaltkreis_2 gehaeuse_2
lithograf reinraumglas linse draht_wolfram schaltkreis_2 gehaeuse_2
bestuecker kunststoff greifarm magnet schaltkreis_2 gehaeuse_2
chipfertigung reinraumglas greifarm katalysator schaltkreis_2 gehaeuse_2
pruefstand kunststoff linse draht_silber schaltkreis_2 gehaeuse_2
aetzbad kunststoff pumpe keramik rohr_titan gehaeuse_2
loetstrasse keramik heizspule greifarm draht_loetzinn gehaeuse_2
kabelwickler kunststoff motor_stark isolator feder_stahl gehaeuse_2""",
    "hochtechnik": """
laserschneider platte_titanstahl lasermodul linse steuereinheit gehaeuse_3
vakuumkammer platte_titanstahl pumpe reinraumglas steuereinheit gehaeuse_3
kaeltekammer platte_aluminium pumpe leistungskabel steuereinheit gehaeuse_3
magnetpresse platte_titanstahl magnet spule steuereinheit gehaeuse_3
teilchenring platte_wolfram feldspule vakuumkapsel schaltkreis_4 gehaeuse_3
materiedrucker platte_iridium lasermodul kristall_geladen schaltkreis_4 gehaeuse_3
plasmaschneider platte_wolfram feldspule stab_wolfram steuereinheit gehaeuse_3
nanodrucker platte_gold lasermodul kristall_geladen schaltkreis_4 gehaeuse_3""",
}

# Ergebnis | Muster | Belegung
GEFORMT = """
gehaeuse_1 | ICI/C C/ICI | I=barren_eisen C=cobblestone
gehaeuse_2 | PPP/PGP/PPP | P=platte_stahl G=gehaeuse_1
spule | DDD/DSD/DDD | D=draht_kupfer S=stab_eisen
tunnelbohrer | IPI/CFC/IRI | I=barren_eisen P=piston C=barren_kupfer F=furnace R=redstone
schwungrad | ISI/CFC/ISI | I=barren_eisen S=smooth_stone C=barren_kupfer F=furnace
akku | CRC/IRI/CRC | C=barren_kupfer R=redstone I=barren_eisen
2 akku | BZB/RGR/BZB | B=platte_blei Z=platte_zinn R=redstone G=gehaeuse_1
tank | IGI/G G/IGI | I=barren_eisen G=glass
16 leitung | CCC/GRG/CCC | C=barren_kupfer G=#c:glass_blocks/cheap R=redstone
schrottschacht | PMP/KGK/PBP | P=platte_stahl M=motor K=chain G=gehaeuse_2 B=bohrkopf
tiefbrunnen | RPR/RGR/SBS | R=rohr_stahl P=pumpe G=gehaeuse_2 S=platte_stahl B=bohrkopf
erdwaerme | SPS/TGT/RHR | S=platte_stahl P=pumpe T=turbinenrad G=gehaeuse_2 R=rohr_stahl H=spule
dieselblock | PVP/MGM/ZLZ | P=platte_stahl V=ventil M=motor G=gehaeuse_2 Z=piston L=lager
gasturbine | LSL/TGT/KSK | L=platte_titanstahl S=schaltkreis_3 T=turbinenrad G=gehaeuse_3 K=leistungskabel
plasmakraftwerk | UFU/PGP/UCU | U=platte_urstahl F=feldspule P=plasmazelle G=gehaeuse_3 C=schaltkreis_5
kommandopult | GGG/PCP/PFP | G=glass P=platte_eisen C=ae2:calculation_processor F=ae2:fluix_crystal
4 grossbildschirm | GGG/PSP/PRP | G=glass P=platte_eisen S=schaltkreis_1 R=redstone
8 werkbeton | CKC/K K/CKC | C=cobblestone K=gravel
8 werkbeton_dunkel | WWW/WKW/WWW | W=werkbeton K=#minecraft:coals
4 werkbeton_ziegel | WW/WW | W=werkbeton
6 warnstreifen | WKW/WGW/WKW | W=werkbeton K=#minecraft:coals G=barren_gold
6 warnstreifen_rot | WKW/WRW/WKW | W=werkbeton K=#minecraft:coals R=redstone
8 stahlboden | WWW/WPW/WWW | W=werkbeton P=barren_eisen
8 riffelblech | PWP/WPW/PWP | P=platte_eisen W=werkbeton
8 gitterrost | I I/ I /I I | I=barren_eisen
6 lueftungsgitter | III/BBB/III | I=platte_eisen B=iron_bars
6 stahltraeger | III/ I /III | I=platte_eisen
8 stahlwand | WPW/WWW/WPW | W=werkbeton P=platte_eisen
8 werkglas | GGG/GEG/GGG | G=glass E=barren_eisen
8 werkglas_gerahmt | EGE/GGG/EGE | G=glass E=platte_eisen
8 rohrwand | WWW/RRR/WWW | W=werkbeton R=rohr_kupfer
kristallblock | KKK/KKK/KKK | K=tiefenkristall
schrottballen | SSS/SSS/SSS | S=blechschrott
4 wellblech | PP | P=platte_eisen
4 stab_eisen | I/I | I=platte_eisen
"""
SCHNEIDEN = """werkbeton: werkbeton_glatt werkbeton_ziegel werkbeton_fliese werkbeton_saeule werkbeton_treppe 2werkbeton_stufe
werkbeton_ziegel: werkbeton_ziegel_treppe 2werkbeton_ziegel_stufe
werkbeton_dunkel: werkbeton_dunkel_treppe 2werkbeton_dunkel_stufe
stahlboden: stahlboden_treppe 2stahlboden_stufe"""


def _aus(text):
    n, name = text.split() if " " in text else (1, text)
    return {"id": ergebnis(name), "count": int(n)}


def geformt(aus, muster, belegung, gruppe="misc"):
    return {"type": "minecraft:crafting_shaped", "category": gruppe, "pattern": muster.split("/"),
            "key": {k: zutat(v) for k, v in belegung.items()}, "result": _aus(aus)}


def formlos(aus, zutaten, gruppe="misc"):
    return {"type": "minecraft:crafting_shapeless", "category": gruppe, "ingredients": [zutat(z) for z in zutaten], "result": _aus(aus)}


def alle():
    """name -> Rezept"""
    r = {}

    def neu(name, rez):
        i, n = 2, name
        while n in r:
            n, i = f"{name}_{i}", i + 1
        r[n] = rez

    for h, text in BAU.items():
        for z in text.strip().splitlines():
            m, a, b, c, d, g = z.split()
            # gleiche Zutat an zwei Stellen teilt sich nicht den Buchstaben, das ist erlaubt
            neu(f"maschine/{m}", geformt(m, "ABA/CXD/AGA", {"A": a, "B": b, "C": c, "D": d, "G": g, "X": f"bauplan_{h}"}))
    neu("maschine/brecher_ohne_bauplan", geformt("brecher", "IFI/PRP/IGI", {"I": "barren_eisen", "F": "flint", "P": "piston", "R": "redstone", "G": "gehaeuse_1"}))
    neu("maschine/lichtbogenofen_ohne_bauplan", geformt("lichtbogenofen", "IRI/CRK/IFI", {"I": "barren_eisen", "R": "redstone", "C": "barren_kupfer", "K": "coal", "F": "furnace"}))
    for z in GEFORMT.strip().splitlines():
        aus, muster, bel = [t.strip(" ") if i != 1 else t[1:-1] for i, t in enumerate(z.split("|"))]
        neu("werkbank/" + aus.split()[-1].replace(":", "_"), geformt(aus, muster, dict(b.split("=") for b in bel.split())))
    for h in hallen.HALLEN:
        neu(f"werkbank/leuchte_{h}", formlos(f"8 leuchte_{h}", [f"bauplan_{h}", "torch", "glass", "glass", "redstone"]))
    neu("werkbank/kies", formlos("gravel", ["cobblestone"]))
    neu("werkbank/sand", formlos("sand", ["gravel"]))
    for m in metalle.ALLE:
        if m not in metalle.VANILLA:
            neu(f"werkbank/block_{m}", geformt(f"block_{m}", "BBB/BBB/BBB", {"B": f"barren_{m}"}))
            neu(f"werkbank/barren_{m}", formlos(f"9 barren_{m}", [f"block_{m}"]))
    for i, _, art, _, _, von, _, _ in bloecke.alle():
        if art == "treppe":
            neu(f"werkbank/{i}", geformt(f"4 {i}", "W  /WW /WWW", {"W": von}, "building"))
        if art == "stufe":
            neu(f"werkbank/{i}", geformt(f"6 {i}", "WWW", {"W": von}, "building"))
    for z in SCHNEIDEN.splitlines():
        a, bs = z.split(": ")
        for b in bs.split():
            n, b = (2, b[1:]) if b[0] == "2" else (1, b)
            neu(f"steinsaege/{b}", {"type": "minecraft:stonecutting", "ingredient": zutat(a), "result": {"id": ergebnis(b), "count": n}})
    for m, w in metalle.METALLE.items():
        ein = [{"tag": metalle.tag(f, m)} for f in ("roh", "bruch", "rein", "konzentrat", "staub")]
        for art, zeit in (("smelting", 200), ("blasting", 100)):
            neu(f"ofen/{m}_{art}", {"type": f"minecraft:{art}", "category": "misc", "ingredient": ein,
                                     "result": {"id": metalle.ding("barren", m)}, "experience": 0.7, "cookingtime": zeit})
    for art, zeit in (("smelting", 200), ("blasting", 100)):
        neu(f"ofen/notrezept_{art}", {"type": f"minecraft:{art}", "category": "misc", "ingredient": {"item": "minecraft:gravel"},
                                       "result": {"id": "minecraft:iron_nugget"}, "experience": 0.1, "cookingtime": zeit})
    return r
