"""Rezepte der vier freien Hallen."""

FARBEN = "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()

CHEMIE = """
[mischreaktor] 120
2 staub_schwefel + 500mb water + 250mb sauerstoff > 1000mb schwefelsaeure
500mb chlor + 500mb wasserstoff > 1000mb salzsaeure
200mb naphtha + staub_salz + 800mb water > 1000mb flotationsmittel
500mb naphtha + 250mb chlor + natron > 1000mb kunstharz
250mb kunstharz + 250mb alkohol > 500mb fotolack
staub_kupfer + 500mb salzsaeure + 250mb water > 1000mb aetzmittel
staub_salz + 2 redstone + 100mb salzsaeure > 4 dotierstoff
platte_nickel + filter + 100mb salzsaeure > 2 katalysator
2 staub_schwefel + 2 staub_kohle + staub_salz > 6 gunpowder !
250mb natronlauge + staub_kohle > 2 natron
[trennsaeule] 120
1000mb rohoel > staub_schwefel@50 + 500mb diesel + 400mb naphtha
1000mb diesel + staub_kohle > 600mb schmierstoff + 300mb naphtha
1000mb stickstoff > 100mb argon + 100mb sauerstoff
1000mb biooel > 700mb diesel + 200mb alkohol !
2 staub_salz + 1000mb erdgas > natron + 700mb wasserstoff + 200mb stickstoff !
[elektrolysebad] 120
1000mb water > 1000mb wasserstoff + 500mb sauerstoff
2 staub_salz + 500mb water > 500mb chlor + 500mb natronlauge
4 clay_ball + 250mb natronlauge > 2 staub_aluminium !
2 erzsand + 250mb chlor > staub_titan + staub_eisen !
1000mb metallsole + natron > staub_kupfer + staub_nickel + staub_silber@50 + staub_kobalt@30 !
2 altkupfer + 50mb schwefelsaeure > 2 barren_kupfer + staub_gold@25 + staub_silber@25 !
[kristallzuechter] 240
4 ae2:silicon + quartz > siliziumkristall
2 amethyst_shard + 2 quartz + ae2:certus_quartz_crystal + 250mb natronlauge > 2 tiefenkristall
2 graphit + 250mb wasserstoff > diamond : 400 !
amethyst_shard + 4 staub_quarz + 250mb water > 4 amethyst_shard !
diamond + 2 staub_aluminium + dotierstoff > 2 emerald !
ae2:charged_certus_quartz_crystal + 2 staub_quarz + 250mb water > 4 ae2:certus_quartz_crystal : 160 !
ae2:charged_certus_quartz_crystal + redstone + quartz + 100mb water > 3 ae2:fluix_crystal : 120
ae2:certus_quartz_crystal + 2 redstone > ae2:charged_certus_quartz_crystal : 80
[gasverfluessiger] 120
100mb water > 800mb stickstoff + 200mb sauerstoff
1000mb stickstoff > 500mb fluessigstickstoff
1000mb water + 50mb fluessigstickstoff > 8 ice
4 ice + 100mb fluessigstickstoff > 4 packed_ice !
250mb fluessigstickstoff + staub_salz + 750mb water > 1000mb kuehlmittel
ice + 200mb stickstoff > 8 snowball !
[cracker] 120
1000mb naphtha > 1200mb ethen + 300mb wasserstoff
1000mb erdgas > 500mb ethen + 500mb wasserstoff !
1000mb diesel > staub_kohle + 700mb naphtha !
4 kunststoff > 400mb naphtha !
4 gummi > staub_schwefel + 300mb rohoel !
1000mb ammoniak > 300mb stickstoff + 900mb wasserstoff !
[druckreaktor] 120
katalysator + 1000mb ethen > 16 kunststoff : 200
500mb ethen > 4 kunststoff !
staub_schwefel + 500mb naphtha > 4 gummi
250mb stickstoff + 750mb wasserstoff > 500mb ammoniak
katalysator + 1000mb stickstoff + 3000mb wasserstoff > 4000mb ammoniak !
4 staub_kohle + 250mb naphtha > 2 kohlefaser
500mb kunstharz > 4 epoxid
2 staub_stein + 250mb ammoniak > 8 bone_meal !
natron + 250mb kunstharz > 4 slime_ball !
[filterpresse] 100
1000mb metallsole > 2 staub_salz + erzsand + 500mb water
1000mb abwasser > 2 clay_ball + staub_stein + 800mb water !
4 charcoal + 100mb salzsaeure > 4 aktivkohle : 160
aktivkohle + 4000mb water > 4000mb reinstwasser
8 algen > 800mb biooel !
4 metallkorn + 500mb metallsole > staub_zinn + staub_blei + staub_silber@50 + 500mb abwasser !
"""

ERNTE = """wheat_seeds: 4 wheat + 2 wheat_seeds
carrot: 6 carrot
potato: 6 potato
beetroot_seeds: 4 beetroot + 2 beetroot_seeds
melon_seeds: 2 melon + 12 melon_slice + 2 melon_seeds
pumpkin_seeds: 3 pumpkin + 2 pumpkin_seeds
sugar_cane: 6 sugar_cane
cactus: 5 cactus
bamboo: 16 bamboo
cocoa_beans: 6 cocoa_beans
sweet_berries: 6 sweet_berries"""
BAEUME = {"oak": "4 bone_meal", "spruce": "sweet_berries", "birch": "2 sugar", "jungle": "cocoa_beans", "acacia": "cactus", "dark_oak": "brown_mushroom",
          "mangrove": "mud", "cherry": "beetroot"}
BLUMEN = {"dandelion": "", "poppy": "", "cornflower": "", "allium": "amethyst_shard", "azure_bluet": "gravel", "oxeye_daisy": "sugar",
          "lily_of_the_valley": "bone_meal", "orange_tulip": "carrot", "pink_tulip": "beetroot", "blue_orchid": "clay_ball", "rose_bush": "sweet_berries",
          "sunflower": "pumpkin_seeds", "lilac": "sugar_cane", "peony": "melon_seeds"}
ZELLEN = """wheat: 3 beef
carrot: 3 porkchop
wheat_seeds: 3 chicken + 2 feather
beetroot: 3 mutton
sugar_cane: 3 leather
bone_meal: 3 egg
string: 3 white_wool
algen: 4 slime_ball
kelp: 3 cod + ink_sac
seagrass: 2 turtle_scute + salmon
2 sugar: 3 honeycomb
sweet_berries: 3 rabbit + rabbit_hide + rabbit_foot@20
glow_berries: 2 glow_ink_sac
bucket: milk_bucket
4 glass_bottle: 4 honey_bottle"""
BEUTE = """2 beef: 4 rotten_flesh + iron_nugget@50
4 bone_meal: 4 bone + 2 arrow
2 coal: 4 gunpowder
2 feather: 4 string + 2 spider_eye
2 obsidian: 2 ender_pearl
2 glowstone_dust: 2 blaze_rod
2 blaze_rod: 2 breeze_rod + 4 wind_charge
2 quartz: 2 ghast_tear
16 cobblestone: 16 netherrack
8 sand: 8 soul_sand
8 #c:sandstone/blocks: 16 end_stone
4 sugar: 4 chorus_fruit
2 clay_ball: 6 prismarine_shard + 3 prismarine_crystals
2 leather: 2 phantom_membrane
2 kelp: nautilus_shell + tropical_fish
2 bone + 4 soul_sand: wither_skeleton_skull
2 bone_block: skeleton_skull
4 prismarine_shard: trident
2 poppy: 2 wither_rose"""

LEBEN = """
[naehrstoffmischer] 120
4 staub_stein + biomasse > 4 dirt
2 dirt + bone_meal + sugar + 250mb water > 4 naehrsubstrat
2 biomasse + bone_meal + 1000mb water > 1000mb naehrloesung
6 #minecraft:leaves + 100mb water > 4 biomasse
2 biomasse + gravel > 4 bone_meal
dirt + 100mb water > mud : 40
4 dirt + wheat_seeds > 4 grass_block
2 mud + staub_stein > 4 clay_ball !
2 zellkultur + redstone + glowstone_dust > 4 koeder
2 staub_stein + 100mb ammoniak + 500mb water > 1000mb naehrloesung !
[algentank] 120
naehrsubstrat + 500mb naehrloesung > 8 algen
2 algen + 250mb water > 4 kelp
algen + sand + 250mb water > 4 seagrass : 80
algen + moss_block + 250mb water > 2 lily_pad + sea_pickle
8 algen > 500mb biooel
4 algen + 200mb biooel + 800mb water > 1000mb flotationsmittel !
2 algen + glowstone_dust + 1000mb water > 1000mb sauerstoff !
2 algen + 2 bone_meal + 250mb water > 2 tube_coral_block + 2 brain_coral_block + 2 bubble_coral_block + 2 fire_coral_block
prismarine_crystals + 2 algen + 250mb water > 4 wet_sponge !
[pilzkeller] 120
dirt + 2 biomasse > 2 brown_mushroom + red_mushroom
brown_mushroom + 250mb water > 4 brown_mushroom : 80 !
red_mushroom + 250mb water > 4 red_mushroom : 80
soul_sand + 2 red_mushroom > 2 nether_wart
nether_wart + 100mb naehrloesung > 4 nether_wart : 80 !
2 biomasse + cobblestone > 4 moss_block
moss_block + sweet_berries > 4 glow_berries + glow_lichen
netherrack + red_mushroom + 100mb naehrloesung > 2 crimson_fungus
netherrack + brown_mushroom + 100mb naehrloesung > 2 warped_fungus
crimson_fungus + 250mb naehrloesung > 10 crimson_stem + crimson_fungus + 4 nether_wart_block + 2 shroomlight
warped_fungus + 250mb naehrloesung > 10 warped_stem + warped_fungus + 4 warped_wart_block + 2 shroomlight
bone + moss_block + 250mb naehrloesung > 4 sculk + sculk_vein
moss_block + 250mb water > 2 azalea + 4 vine + 2 hanging_roots + spore_blossom@25
sculk + 2 redstone + 100mb naehrloesung > sculk_sensor
sculk + 2 bone + 100mb naehrloesung > sculk_catalyst@50 + sculk_shrieker@50
dirt + red_mushroom + brown_mushroom > 4 mycelium
[gaertank] 160
4 #bunkerwerk:pflanzlich > 4 biomasse : 80
4 sugar + 500mb water > 500mb alkohol
4 biomasse + 250mb water > 1000mb biogas
spider_eye + sugar + brown_mushroom > 2 fermented_spider_eye !
4 biomasse + dirt > 4 podzol
4 rotten_flesh > 2 leather + bone_meal !
"""


def leben():
    z = ["[pflanzenkammer] 160"]
    for e in ERNTE.splitlines():
        a, b = e.split(": ")
        z.append(f"{a} + 250mb water > {b}")
        z.append(f"{a} + bone_meal + 100mb naehrloesung > " + " + ".join(f"{int(t.split()[0]) * 2} {t.split()[1]}" for t in b.split(" + ")) + " : 100 !")
    z += ["dirt + 2 bone_meal + 250mb water > 2 wheat_seeds + beetroot_seeds@50 + melon_seeds@30 + pumpkin_seeds@30 !",
          "dirt + 4 bone_meal + 100mb naehrloesung > carrot + potato + sweet_berries@50 + cocoa_beans@50 !",
          "grass_block + 2 bone_meal + 250mb water > dandelion + poppy + cornflower@50 + short_grass@50 !",
          "sand + 2 bone_meal + 250mb water > cactus + bamboo@50 + sugar_cane@50 !"]
    for b, zusatz in BLUMEN.items():
        z.append(f"{b} + 100mb water > 4 {b} : 80" + ("" if not zusatz else " !"))
        if zusatz:
            z.append(f"poppy + {zusatz} + 50mb naehrloesung > 2 {b} : 80")
    for b, zusatz in list(BAEUME.items())[1:]:
        s = b + ("_propagule" if b == "mangrove" else "_sapling")
        z.append(f"oak_sapling + {zusatz} + 100mb water > {s} : 80 !")
    z.append("[baumkammer] 200")
    for b, zusatz in BAEUME.items():
        s = b + ("_propagule" if b == "mangrove" else "_sapling")
        extra = " + 2 apple" if b == "oak" else " + 4 mangrove_roots" if b == "mangrove" else " + 4 pink_petals" if b == "cherry" else ""
        z.append(f"{s} + 500mb water > 12 {b}_log + 2 {s} + 8 {b}_leaves{extra}")
        z.append(f"{s} + 100mb naehrloesung > 24 {b}_log + 2 {s} + 16 {b}_leaves : 120 !")
    z.append("[zelltank] 200")
    z.append("naehrsubstrat + sugar + 250mb water > 4 zellkultur")
    z.append("2 zellkultur + naehrsubstrat + 250mb naehrloesung > 6 zellkultur !")
    z.append("2 zellkultur + biomasse + 250mb naehrloesung > 6 eiweiss")
    for e in ZELLEN.splitlines():
        a, b = e.split(": ")
        z.append(f"zellkultur + {a} + 250mb naehrloesung > {b}" + (" !" if "slime" in b else ""))
    z.append("[beutesimulator] 200")
    for e in BEUTE.splitlines():
        a, b = e.split(": ")
        z.append(f"koeder + {a} > {b}" + (" !" if a.startswith("2 bone") else ""))
    z += ["4 koeder + 2 ender_pearl + 4 obsidian > 2 shulker_shell : 400",
          "8 koeder + 3 wither_skeleton_skull + 4 soul_sand > nether_star : 800",
          "2 koeder + 2 ender_pearl + soul_sand > 2 echo_shard : 300",
          "4 koeder + 2 chorus_fruit + 4 glass_bottle > 4 dragon_breath : 400"]
    return "\n".join(z) + LEBEN


STEINE = {"andesite": "staub_kohle", "diorite": "staub_quarz", "granite": "staub_eisen", "calcite": "bone_meal", "tuff": "erzsand",
          "deepslate": "coal", "blackstone": "schlacke", "basalt": "staub_obsidian", "dripstone_block": "clay_ball"}
FARBSTOFF = {"white": "staub_quarz", "black": "staub_kohle", "red": "redstone", "blue": "lapis_lazuli", "yellow": "staub_schwefel",
             "brown": "2 staub_holz", "green": "staub_kupfer", "gray": "4 staub_stein", "light_gray": "staub_zinn", "orange": "clay_ball",
             "cyan": "staub_kobalt", "purple": "amethyst_shard", "light_blue": "staub_aluminium", "lime": "glowstone_dust",
             "pink": "red_dye + white_dye", "magenta": "purple_dye + white_dye"}
SAEGE = ["stone", "cobblestone", "smooth_stone", "stone_bricks", "andesite", "diorite", "granite", "blackstone", "bricks", "quartz_block"]

BAU = """
[ziegelpresse] 100
2 clay_ball + sand > 3 brick
2 clay + sand > 3 bricks
2 clay_ball + staub_quarz + staub_stein > 4 feuerfestziegel !
4 stone > 4 stone_bricks : 60 !
2 mud + staub_holz > 4 mud_bricks : 60
4 netherrack + clay_ball > 4 nether_bricks : 80
4 cobblestone + zement > 8 werkbeton_ziegel
clay + staub_stein > 2 terracotta
2 staub_quarz + clay_ball > 4 quartz_bricks : 80
[glasblaeser] 100
4 #c:sands/colorless + staub_salz > 6 glass !
4 glass + 2 staub_quarz + staub_blei > 4 reinraumglas : 120
4 #c:sands/colorless + staub_quarz > 8 glasfaser : 120
2 glass > 4 glass_bottle : 60
8 #c:sands/colorless + stab_eisen > 8 werkglas
8 #c:sands/colorless + 2 platte_eisen > 8 werkglas_gerahmt
8 #c:sands/colorless + amethyst_shard > 8 tinted_glass
8 #c:sands/colorless + ae2:certus_quartz_dust > 8 ae2:quartz_glass !
reinraumglas + staub_blei > 3 linse : 160 !
[fliesenpresse] 100
2 clay_ball + 2 staub_quarz + staub_aluminium > 4 keramik : 160
2 clay_ball + bone_meal > 8 fliese_weiss
2 clay_ball + staub_kohle > 8 fliese_schwarz
4 fliese_weiss + 4 fliese_schwarz > 8 fliese_schach : 60
2 keramik + platte_aluminium > 8 reinraumwand
4 werkbeton + clay_ball > 8 werkbeton_fliese : 60 !
[spritzguss] 100
pressmasse + staub_stein > 3 isolator
kunststoff + staub_stein > 3 isolator !
epoxid + staub_stein > 4 isolator !
pressmasse > 4 wandpaneel
pressmasse + 2 staub_holz > 8 akustikpaneel
gummi > 6 gummiboden
pressmasse + 2 staub_kohle > 8 gummiboden !
pressmasse + 2 draht_kupfer > 8 kabelschacht
2 kunststoff + 2 draht_kupfer > 16 kabelschacht !
4 kunststoff + stab_eisen > 3 chest !
[webmaschine] 100
2 glasfaser > fasermatte
4 fasermatte + staub_kohle > 4 filter !
3 sugar_cane > 2 string !
3 string > white_wool !
2 white_wool > 6 white_carpet !
2 fasermatte + pressmasse > 2 leather !
3 leather + 2 barren_eisen + string > saddle
string + paper + iron_nugget > 2 name_tag
kunststoff > 6 string !
4 string + slime_ball > 2 cobweb
"""


def bau():
    z = ["[betonmischer] 100", "4 staub_stein + 2 clay_ball > 4 zement", "zement + 4 gravel + 4 sand + 250mb water > 16 werkbeton",
         "zement + 4 gravel + 4 staub_kohle + 250mb water > 16 werkbeton_dunkel",
         "4 staub_holz + 250mb rohoel > 4 pressmasse : 160"]
    z += [f"8 cobblestone + {b} + 250mb water > 8 {a} : 80 !" for a, b in STEINE.items()]
    z += [f"zement + 8 sand + {f}_dye + 250mb water > 16 {f}_concrete" for f in FARBEN]
    z.append("[faerbebad] 80")
    z += [f"{q} + 100mb water > {3 if 'dye' in q else 2} {f}_dye !" for f, q in FARBSTOFF.items()]
    z += [f"8 white_wool + {f}_dye + 250mb water > 8 {f}_wool" for f in FARBEN[1:]]
    z += [f"16 glass + {f}_dye + 250mb water > 16 {f}_stained_glass" for f in FARBEN]
    z += ["8 sand + orange_dye + 250mb water > 8 red_sand", "4 obsidian + purple_dye + 250mb water > 4 crying_obsidian"]
    z.append("[steinsaege] 40")
    for s in SAEGE:
        n = {"stone_bricks": "stone_brick", "bricks": "brick", "quartz_block": "quartz"}.get(s, s)
        z.append(f"2 {s} > 5 {n}_slab !")
    z += ["werkbeton > werkbeton_glatt", "werkbeton_glatt > werkbeton_saeule", "2 werkbeton_ziegel > 3 werkbeton_ziegel_treppe !",
          "2 deepslate > 2 polished_deepslate !", "2 basalt > 2 smooth_basalt !"]
    return "\n".join(z) + BAU


RECYCLING = """
[schredder] 100
blechschrott > 3 metallkorn
altreifen > gummi + 2 draht_stahl + staub_schwefel@25 !
2 altkabel > altkupfer + gummi@30 : 80
2 altelektronik > 2 altplatine + blechschrott + altkabel + gummi@50
8 rail > metallkorn !
minecart > 3 metallkorn !
iron_pickaxe > 2 metallkorn !
iron_sword > metallkorn !
[sortierer] 160
8 schrott > 4 blechschrott + 2 altkabel + altelektronik + 2 restmuell
4 restmuell > altglas + bone@40 + string@40 + leather@25 !
8 altglas > 6 glass + glowstone_dust@30 + staub_quarz !
8 metallkorn > 3 staub_kupfer + 3 staub_eisen + staub_zinn + staub_aluminium !
[entloeter] 120
altplatine > altkupfer + draht_loetzinn@60 + draht_gold@30 + schaltkreis_1@15
4 altplatine + 100mb salzsaeure > 6 altkupfer + staub_gold + staub_silber + ae2:silicon : 200 !
comparator > 2 redstone + quartz !
repeater > 2 redstone !
4 schaltkreis_1 > 2 altkupfer + 4 redstone@75 + 2 draht_loetzinn !
[ballenpresse] 100
8 blechschrott > schrottballen
4 schrott + platte_eisen > 8 schrottwand
4 blechschrott + staub_stein > 16 rostblech
4 restmuell > coal !
4 staub_holz > charcoal !
2 staub_kohle > coal !
9 #minecraft:leaves > 2 biomasse !
[metallfilter] 160
4 metallkorn + staub_quarz > 2 staub_eisen + staub_kupfer + staub_aluminium@50 + staub_zinn@50 !
4 metallkorn + staub_kohle > 2 staub_eisen + staub_nickel + staub_titan@50 + staub_kobalt@30 !
4 metallkorn + staub_salz > staub_blei + staub_silber@60 + staub_gold@30 + staub_wolfram@40 !
4 altkupfer > 4 barren_kupfer + staub_silber@25 + staub_gold@20 + staub_nickel@20 !
500mb abwasser > filterstaub + 400mb water
[aschewaescher] 140
4 asche + 500mb water > staub_salz + staub_titan@25 + staub_wolfram@20 + staub_iridium@4 + 500mb abwasser !
4 asche + 100mb schwefelsaeure > 2 staub_salz + staub_titan@50 + staub_wolfram@40 + staub_iridium@10 !
4 asche + 2 gravel + 250mb abwasser > 2 dirt + 2 staub_salz !
4 filterstaub + 500mb water > staub_zinn + staub_blei + staub_kobalt@25 + staub_iridium@3 + 500mb abwasser !
4 schlacke + 250mb water > 2 staub_stein + staub_eisen + staub_lithium@20 + 250mb abwasser !
[batterieoeffner] 120
altbatterie + 100mb water > 2 staub_blei + staub_lithium@50 + staub_nickel@50 + 250mb schwefelsaeure !
altbatterie + staub_salz > 2 staub_lithium + staub_kobalt@50 + staub_blei !
2 altbatterie + koks > 3 barren_blei + graphit@50 + blechschrott !
12 akkuzelle > staub_lithium + staub_kobalt@50 !
redstone_block > 9 redstone !
[restofen] 160
4 restmuell > 2 asche + filterstaub + schlacke@50
altreifen > 2 staub_kohle + filterstaub + staub_schwefel@50 !
4 #minecraft:logs > 3 asche + 2 charcoal !
4 biomasse > 2 asche !
4 kunststoff > filterstaub + staub_kohle !
4 altkabel > 3 altkupfer + filterstaub !
"""


def text():
    return "\n".join((CHEMIE, leben(), bau(), RECYCLING))
