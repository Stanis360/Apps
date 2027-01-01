"""Rezepte der Hallen 1 bis 3."""
from .metalle import METALLE, FORMEN

HART = {"titan": 2, "wolfram": 3, "iridium": 3}  # so viel mal länger dauert das Metall


def text():
    z = []
    p = z.append
    # ---- 1 Zerlegen ----
    p("[brecher] 50")
    for m in METALLE:
        p(f"roh_{m} > 2 bruch_{m} : {50 * HART.get(m, 1)}")
    p("""
cobblestone > gravel : 20
gravel > sand + flint@10 + erzsand@10 : 20
stone > cobblestone : 40 !
#c:sandstone/blocks > 4 sand !
deepslate > cobbled_deepslate : 40
netherrack > gravel : 40 !
raw_iron_block > 18 bruch_eisen : 500 !
raw_copper_block > 18 bruch_kupfer : 500 !
raw_gold_block > 18 bruch_gold : 500 !
schlacke > gravel + erzsand@15 : 60 !
[muehle] 80""")
    for m in METALLE:
        p(f"barren_{m} > staub_{m} : {80 * HART.get(m, 1)}")
    p("""
coal > staub_kohle : 40
charcoal > staub_kohle : 40 !
quartz > staub_quarz : 40
ae2:certus_quartz_crystal > ae2:certus_quartz_dust : 40
ae2:fluix_crystal > ae2:fluix_dust : 40
ender_pearl > ae2:ender_dust : 60
diamond > staub_diamant : 120
cobblestone > staub_stein : 40
#minecraft:logs > 4 staub_holz : 60
#minecraft:planks > staub_holz : 20 !
bone > 6 bone_meal : 60
blaze_rod > 4 blaze_powder : 60
sugar_cane > 2 sugar : 40
[magnetabscheider] 120
16 sand > 3 erzsand + 12 sand
4 erzsand > 2 staub_eisen + staub_nickel@50 + staub_kobalt@15 !
8 schlacke > 2 staub_eisen + 4 staub_stein + staub_nickel@25 !
16 staub_stein > staub_eisen + 12 sand !
4 filterstaub > staub_eisen + staub_nickel@40 + 2 asche !
4 metallkorn > 2 staub_eisen + staub_nickel@35 + staub_kobalt@20 !
[saeurebad] 160""")
    for m in METALLE:
        p(f"2 bruch_{m} + 100mb schwefelsaeure > 5 konzentrat_{m} : {160 * HART.get(m, 1)}")
    p("[ultraschallbad] 120")
    for m in METALLE:
        p(f"2 bruch_{m} + 200mb water > 3 rein_{m} + staub_stein@25 : {120 * HART.get(m, 1)}")
    p("4 gravel + 200mb water > 2 flint + erzsand + sand !")
    p("[flotationsbecken] 140")
    for m in METALLE:
        p(f"3 rein_{m} + 50mb flotationsmittel + 200mb water > 4 konzentrat_{m} : {140 * HART.get(m, 1)} !")
    p("""
[zentrifuge] 160
1000mb metallsole > staub_lithium + 2 staub_salz + 500mb water !
8 schlacke > staub_blei + staub_zinn + staub_silber@40 + 4 staub_stein !
4 erzsand > staub_kupfer + staub_titan@25 + staub_gold@15 + 2 sand !
1000mb lava > staub_wolfram@25 + staub_kobalt@25 + obsidian@50 + 2 staub_stein !
magma_cream > slime_ball + blaze_powder@50 !
4 filterstaub > staub_zinn + staub_silber@30 + staub_kohle + asche !
[hammerwerk] 100
druse > 2 quartz + amethyst_shard + ae2:certus_quartz_crystal@50 + diamond@15 !
2 druse + staub_stein > 2 lapis_lazuli + 2 quartz + emerald@25 + glowstone_dust@50 !
obsidian > 4 staub_obsidian : 160
glowstone > 4 glowstone_dust !
quartz_block > 4 quartz !
amethyst_block > 4 amethyst_shard
ae2:quartz_block > 4 ae2:certus_quartz_crystal !
ae2:sky_stone_block > ae2:sky_dust
ancient_debris > 2 netherite_scrap : 400 !
clay > 4 clay_ball
bone_block > 9 bone_meal !
bricks > 4 brick !
prismarine > 4 prismarine_shard !
kristallblock > 9 tiefenkristall !
""")
    # ---- 2 Schmelzen ----
    p("[lichtbogenofen] 100")
    for form, t in (("bruch", 50), ("roh", 100), ("rein", 50), ("konzentrat", 50), ("staub", 50)):
        for m in METALLE:
            p(f"{form}_{m} > barren_{m} : {t * HART.get(m, 1)}")
    p("""
2 staub_quarz + staub_kohle > 2 ae2:silicon
4 cobblestone > 1000mb lava : 200
schrottballen > 4 barren_eisen + 2 barren_kupfer + 2 schlacke : 300 !
#c:sands/colorless > glass : 30
clay_ball > brick : 40 !
[legierungsofen] 160
3 schmelzgut_kupfer + schmelzgut_zinn > 4 barren_bronze
schmelzgut_zinn + schmelzgut_blei > 2 barren_loetzinn : 120
schmelzgut_gold + schmelzgut_silber > 2 barren_elektrum
2 schmelzgut_eisen + schmelzgut_nickel > 3 barren_invar
schmelzgut_kupfer + schmelzgut_nickel > 2 barren_konstantan
2 barren_stahl + schmelzgut_titan > 3 barren_titanstahl : 240
2 netherite_scrap + 2 schmelzgut_gold > netherite_ingot : 300
4 glass + ae2:certus_quartz_dust > 4 ae2:quartz_glass
[giesserei] 160
4 #c:sands/colorless + 2 clay_ball > 2 gussform
4 barren_eisen + clay_ball > 2 gehaeuse_1
gussform + 4 barren_eisen + 2 ae2:silicon > ae2:silicon_press : 300
gussform + 4 barren_eisen + 2 barren_gold > ae2:logic_processor_press : 300
gussform + 4 barren_eisen + 2 ae2:certus_quartz_crystal > ae2:calculation_processor_press : 300
gussform + 4 barren_eisen + 2 barren_bronze > ae2:engineering_processor_press : 300
gussform + 4 barren_eisen + brick > cauldron
gussform + 2 iron_block > anvil : 400
gussform + 3 barren_gold + stick > bell
1000mb lava + 1000mb water > obsidian
gussform + 4 diamond + 4 netherrack > netherite_upgrade_smithing_template : 400
[walzwerk] 80""")
    for m in FORMEN["platte"][3]:
        if m not in ("hartmetall", "urstahl"):
            p(f"barren_{m} > platte_{m} : {50 * HART.get(m, 2 if m == 'titanstahl' else 1)}")
    for m in FORMEN["folie"][3]:
        p(f"platte_{m} > 2 folie_{m} : 60")
    p("[drahtzieher] 80")
    for m in FORMEN["draht"][3]:
        p(f"barren_{m} > 3 draht_{m} : {50 * HART.get(m, 4 if m == 'supraleiter' else 1)}")
    p("""
2 barren_eisen + clay_ball > 3 chain
[hochofen] 160
coal > koks : 100
#minecraft:logs > charcoal + staub_kohle@25 : 80
barren_eisen + koks > barren_stahl + schlacke@50 : 80
4 barren_eisen + koks + 200mb sauerstoff > 4 barren_stahl + schlacke : 200 !
8 erzsand + koks > 2 barren_eisen + 2 schlacke !
3 koks + staub_quarz > 2 graphit : 200
8 cobblestone + koks > 6 schlacke
[sinterofen] 200
2 clay_ball + staub_quarz > 2 feuerfestziegel : 120
4 clay_ball + graphit > 2 tiegel
3 staub_wolfram + staub_kobalt + 2 staub_kohle > 4 barren_hartmetall : 400
barren_hartmetall > platte_hartmetall : 300
2 staub_eisen + staub_nickel + staub_kobalt > 3 magnet
2 staub_eisen + 4 redstone > magnet !
2 graphit + staub_kohle > 2 elektrode
2 staub_kupfer + staub_zinn > 2 filter : 160
4 staub_quarz + 2 staub_stein > schleifscheibe
2 staub_obsidian + clay_ball > 2 schleifscheibe !
[stranggussanlage] 200""")
    for m in FORMEN["stab"][3]:
        p(f"4 barren_{m} + 250mb water > 12 stab_{m} : {160 * HART.get(m, 1)} !")
    for m in FORMEN["rohr"][3]:
        p(f"4 barren_{m} + gussform + 250mb water > 10 rohr_{m} : {160 * HART.get(m, 1)} !")
    p("""
6 barren_eisen + #minecraft:planks + 250mb water > 24 rail
6 barren_eisen + gussform + 250mb water > 32 iron_bars
2 barren_stahl + 2 barren_eisen + 250mb water > 16 stahltraeger
""")
    # ---- 3 Mechanik ----
    p("[stanze] 60")
    for m in FORMEN["zahnrad"][3]:
        p(f"platte_{m} > zahnrad_{m}")
    p("""
platte_eisen + schraube_eisen > 6 riffelblech
platte_eisen + draht_stahl > 6 lueftungsgitter
2 platte_stahl + stab_stahl > 12 gitterrost
platte_gold > light_weighted_pressure_plate !
4 platte_eisen + stab_eisen > 2 iron_trapdoor !
[drehbank] 80""")
    for m in FORMEN["stab"][3]:
        p(f"barren_{m} > 2 stab_{m} : {60 * HART.get(m, 1)}")
    p("""
2 stab_stahl > 2 welle
barren_bronze > 2 duese
#minecraft:logs > 12 stick : 40 !
[fraese] 120
3 barren_stahl + schraube_eisen > bohrkopf : 200
barren_bronze + schraube_eisen > 2 ventil
2 folie_kupfer + #minecraft:planks > 2 leiterplatte
barren_hartmetall + stab_stahl > fraeskopf : 240
3 barren_stahl + 100mb schmierstoff > 2 bohrkopf !
[biegemaschine] 60""")
    for m in FORMEN["rohr"][3]:
        p(f"2 platte_{m} > 3 rohr_{m} : {60 * HART.get(m, 1)}")
    p("""
draht_stahl > 2 feder_stahl
2 platte_eisen + draht_stahl > bucket !
4 platte_eisen + stab_eisen > minecart !
4 platte_eisen + chest > hopper
platte_eisen > 4 wellblech
2 platte_kupfer + platte_eisen > 6 rohrwand
[gewindeschneider] 60""")
    for m in FORMEN["schraube"][3]:
        p(f"stab_{m} > 4 schraube_{m} : {40 * HART.get(m, 1)}")
    p("""
2 rohr_kupfer + 2 schraube_eisen > 8 leitung
platte_eisen + stick > 4 tripwire_hook !
[schleifmaschine] 100
barren_stahl > 2 lager
2 barren_stahl + 200mb schmierstoff > 5 lager !
2 glass > linse : 120
2 platte_stahl > saegeblatt
gravel > flint : 40 !
ae2:sky_stone_block > ae2:smooth_sky_stone_block : 60 !
stone > polished_andesite : 40 !
quartz_block > smooth_quartz : 60 !
obsidian + schleifscheibe > 6 staub_obsidian : 120 !
[schweissroboter] 160
5 platte_stahl + 2 schraube_stahl > gehaeuse_2
5 platte_titanstahl + 4 schraube_titan > gehaeuse_3 : 240
4 platte_stahl + welle > turbinenrad
platte_stahl + 4 cobblestone > 4 stahlwand : 80
4 platte_stahl + 2 stab_stahl > 16 stahlboden : 80
2 platte_blei + 4 cobblestone > 4 bleiwand : 80
5 platte_eisen > 3 iron_door !
[montagearm] 160
4 draht_kupfer + stab_eisen > spule : 60
2 spule + welle + lager + 2 platte_eisen > motor
motor + 2 rohr_kupfer + ventil > pumpe
4 draht_kupfer + stab_eisen + quartz > heizspule : 120
4 draht_konstantan + feuerfestziegel > 4 heizspule : 120 !
leiterplatte + 2 redstone + draht_loetzinn + 2 draht_kupfer > schaltkreis_1 : 120
schaltkreis_1 + 2 ae2:silicon + 2 draht_gold + draht_loetzinn > schaltkreis_2
motor + 2 magnet + 2 platte_stahl + schaltkreis_2 > motor_stark : 240
motor + 2 stab_stahl + schaltkreis_1 + 2 feder_stahl > greifarm : 200
2 schaltkreis_2 + motor + 4 platte_stahl + 4 schraube_stahl > ausbau_2 : 240
4 schaltkreis_2 + motor_stark + 4 kunststoff + 4 isolator + 4 altkupfer + 2 platte_aluminium + 250mb biooel > ausbau_3 : 300
barren_eisen + 4 cobblestone + 2 #minecraft:planks + redstone > 2 piston : 80 !
""")
    return "\n".join(z)
