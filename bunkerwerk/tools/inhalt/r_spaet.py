"""Rezepte für Elektronik, Hochtechnik und die neun Meisterstücke."""

TEXT = """
[waferschneider] 160
siliziumkristall + 100mb kuehlmittel > 8 wafer
siliziumkristall + saegeblatt > 6 wafer !
2 ae2:silicon > 4 ae2:printed_silicon : 80
reinraumglas + 50mb kuehlmittel > 6 linse
diamond + 100mb kuehlmittel > 3 staub_diamant !
[lithograf] 160
4 wafer + maske + 200mb fotolack > 4 wafer_belichtet : 200
reinraumglas + folie_gold + 100mb fotolack > 4 maske
barren_gold + 50mb fotolack > 4 ae2:printed_logic_processor : 100
ae2:certus_quartz_crystal + 50mb fotolack > 4 ae2:printed_calculation_processor : 100
diamond + 50mb fotolack > 6 ae2:printed_engineering_processor : 100
[aetzbad] 120
4 wafer_belichtet + 200mb aetzmittel + 200mb reinstwasser > 4 wafer_fertig
2 fasermatte + 2 folie_kupfer + epoxid + 100mb aetzmittel > 4 platine_fein
fasermatte + folie_kupfer + 100mb aetzmittel > 6 leiterplatte !
4 altplatine + 200mb aetzmittel > 5 altkupfer + staub_gold + staub_silber !
4 folie_aluminium + 100mb aetzmittel > 16 iron_nugget !
[chipfertigung] 160
wafer_fertig + dotierstoff + draht_gold > 6 chip_logik
wafer_fertig + dotierstoff + 2 redstone > 6 chip_speicher
wafer_fertig + dotierstoff + platte_silber > 6 chip_leistung
wafer_fertig + 2 draht_kupfer > 12 transistor
2 chip_speicher + 2 redstone + ae2:certus_quartz_crystal > 2 ae2:cell_component_1k
[bestuecker] 120
2 folie_aluminium + keramik + 2 draht_kupfer > 8 kondensator
staub_kohle + keramik + 2 draht_konstantan > 8 widerstand
2 ae2:printed_logic_processor + 2 ae2:printed_silicon + redstone > 2 ae2:logic_processor : 80
2 ae2:printed_calculation_processor + 2 ae2:printed_silicon + redstone > 2 ae2:calculation_processor : 80
2 ae2:printed_engineering_processor + 2 ae2:printed_silicon + redstone > 2 ae2:engineering_processor : 80
transistor + stone + 2 redstone > 2 repeater !
transistor + stone + redstone + quartz > 2 comparator !
[kabelwickler] 100
2 glasfaser + kunststoff + draht_silber > 6 datenkabel
4 draht_elektrum + gummi > 4 leistungskabel
8 draht_kupfer + stab_eisen > 4 spule !
folie_kupfer + folie_aluminium + staub_lithium + staub_kobalt > 4 akkuzelle : 160
glasfaser + 2 ae2:fluix_crystal > 8 ae2:fluix_glass_cable
[pruefstand] 160
schaltkreis_3 + 2 datenkabel + glass + gehaeuse_1 > 2 steuereinheit : 200
2 linse + tiefenkristall + 2 chip_leistung + gehaeuse_1 > lasermodul : 200
schaltkreis_1 + 2 quartz + glass > 2 daylight_detector !
schaltkreis_1 + 4 cobblestone + 2 redstone > 2 observer !
2 linse + platte_kupfer > spyglass
schaltkreis_2 + ae2:fluix_crystal + ender_pearl > 2 ae2:wireless_receiver !
[loetstrasse] 200
platine_fein + 2 chip_logik + 2 kondensator + 2 widerstand + 2 transistor + 2 draht_loetzinn > 2 schaltkreis_3
2 schaltkreis_3 + 4 chip_speicher + 2 chip_leistung + 4 kondensator + 2 datenkabel + 2 draht_loetzinn > schaltkreis_4 : 300
leiterplatte + chip_logik + 2 draht_loetzinn > 4 schaltkreis_2 : 120 !
2 leiterplatte + 2 transistor + 2 draht_loetzinn > 4 schaltkreis_1 : 100 !
2 schaltkreis_3 + steuereinheit + 2 motor_stark + 4 leistungskabel + 4 platte_titanstahl + 500mb schmierstoff > ausbau_4 : 400
[laserschneider] 160
siliziumkristall + 50mb argon > 16 wafer !
4 platte_titanstahl > 8 zahnrad_titanstahl !
barren_hartmetall + 50mb argon > 2 fraeskopf !
2 reinraumglas + 50mb argon > 16 linse !
druse + 50mb argon > 4 quartz + 2 amethyst_shard + diamond@50 + emerald@25 !
2 platte_titan + 50mb argon > 16 schraube_titan !
[vakuumkammer] 240
4 schmelzgut_titan + 2 schmelzgut_wolfram + schmelzgut_iridium + 4 barren_stahl + netherite_scrap + urmaterie > 8 barren_urstahl : 400
2 reinraumglas + platte_titanstahl + 100mb argon > 2 vakuumkapsel
8 ae2:silicon + tiegel > 4 siliziumkristall : 300 !
3 staub_wolfram + staub_kobalt + 2 staub_kohle + 50mb argon > 6 barren_hartmetall : 200 !
wet_sponge > sponge + 1000mb water : 60 !
[kaeltekammer] 240
2 barren_elektrum + staub_kobalt + tiefenkristall + 500mb fluessigstickstoff > 4 barren_supraleiter : 300
4 packed_ice + 100mb fluessigstickstoff > 4 blue_ice
1000mb stickstoff + 200mb kuehlmittel > 1000mb fluessigstickstoff + 200mb water : 80 !
wafer_fertig + dotierstoff + draht_gold + 100mb fluessigstickstoff > 10 chip_logik : 160 !
wafer_fertig + dotierstoff + platte_silber + 100mb fluessigstickstoff > 10 chip_leistung : 160 !
[teilchenring] 300
kristall_geladen + vakuumkapsel > 2 urmaterie : 400
1000mb wasserstoff > 500mb plasma : 100
tiefenkristall + 250mb plasma > kristall_geladen : 160
8 schmelzgut_blei + 100mb plasma > 2 barren_gold !
urmaterie + 4 ae2:sky_dust > ae2:singularity
[materiedrucker] 300
urmaterie + 4 obsidian > 4 ancient_debris
urmaterie + 4 glowstone_dust > nether_star : 600 !
urmaterie + 4 ender_pearl > 4 shulker_shell !
urmaterie + 4 ae2:sky_stone_block > 4 end_portal_frame
urmaterie + 2 phantom_membrane + 2 string > elytra : 600
urmaterie + 2 prismarine_crystals > heart_of_the_sea
urmaterie + 4 barren_gold > totem_of_undying
urmaterie + 4 ae2:quartz_block > 2 ae2:flawless_budding_quartz
urmaterie + golden_apple > 2 enchanted_golden_apple
urmaterie + 4 glass_bottle > 16 experience_bottle
urmaterie + 4 platte_blei > 2 barren_iridium !
[plasmaschneider] 200
vakuumkapsel + elektrode + 500mb plasma > 2 plasmazelle
ancient_debris + 50mb plasma > 3 netherite_scrap
16 erzsand + 100mb plasma > 2 staub_titan + staub_wolfram + staub_iridium@40 + 4 staub_eisen !
schrottballen + 50mb plasma > 6 barren_eisen + 4 barren_kupfer + 2 barren_aluminium + barren_titan !
obsidian + 20mb plasma > 8 staub_obsidian : 80 !
[magnetpresse] 200
8 draht_supraleiter + 2 magnet + platte_titanstahl > 2 feldspule
barren_urstahl > platte_urstahl : 240
2 barren_hartmetall > 2 platte_hartmetall : 160 !
4 graphit > 2 diamond !
4 staub_eisen + 2 staub_nickel + staub_kobalt > 8 magnet !
netherite_scrap + barren_gold > netherite_ingot !
[nanodrucker] 300
2 kohlefaser + graphit + 100mb plasma > 4 nanofaser
2 schaltkreis_4 + kristall_geladen + 2 nanofaser + 2 draht_supraleiter + lasermodul > schaltkreis_5 : 400
platine_fein + 2 wafer_fertig + 2 nanofaser + 2 draht_loetzinn > 6 schaltkreis_3 !
schaltkreis_5 + 2 feldspule + 4 platte_urstahl + 2 plasmazelle + 4 nanofaser > ausbau_5 : 600
nanofaser + staub_lithium + staub_kobalt > 12 akkuzelle !

// Meisterstücke: viel Ware der eigenen Halle, dazu ein Kern aus Hochtechnik
[hammerwerk]
64 platte_hartmetall + 256 staub_obsidian + 128 staub_diamant + 64 fraeskopf + 32 motor_stark + 8 platte_urstahl > meister_zerlegen : 400
[lichtbogenofen]
128 elektrode + 64 tiegel + 256 barren_invar + 128 barren_titanstahl + 64 heizspule + 8 barren_urstahl > meister_schmelzen : 400
[montagearm]
128 zahnrad_titanstahl + 128 zahnrad_bronze + 64 motor_stark + 64 greifarm + 128 lager + 8 platte_urstahl > meister_mechanik : 400
[druckreaktor]
256 kunststoff + 64 kohlefaser + 64 epoxid + 32 tiefenkristall + 32 katalysator + 4 urmaterie + 4000mb kuehlmittel > meister_chemie : 400
[zelltank]
128 eiweiss + 256 naehrsubstrat + 64 koeder + nether_star + 32 #minecraft:saplings + 4 urmaterie + 4000mb naehrloesung > meister_leben : 400
[ziegelpresse]
512 werkbeton + 256 reinraumglas + 128 keramik + 256 feuerfestziegel + 128 isolator + 8 platte_urstahl > meister_baustoffe : 400
[schredder]
512 altkupfer + 32 schrottballen + 128 filterstaub + 256 asche + 16 platte_iridium + 4 urmaterie > meister_recycling : 400
[pruefstand]
8 schaltkreis_4 + 32 steuereinheit + 16 lasermodul + 64 akkuzelle + 128 datenkabel + 2 schaltkreis_5 > meister_elektronik : 400
[teilchenring]
8 schaltkreis_5 + 16 feldspule + 16 plasmazelle + 32 platte_urstahl + 16 urmaterie + 64 nanofaser > meister_hochtechnik : 1200
"""


def text():
    return TEXT
