"""Das Endziel nach dem Sonnensystem: ein eigener Stern aus dem Besten aller Mods."""


def kapitel(Kapitel):
    k = Kapitel("himmelsherz", "Kapitel 7: Das Himmelsherz", "Alles, was du je gebaut hast, für einen einzigen Stern",
                "himmelsherz:himmelsherz", "Himmelszucht")
    q = k.quest

    q("herzsockel", "Ein leerer Sockel", 0, 0, ["himmelsherz:pedestal"], """
        Das Sonnensystem war erst der Anlauf. Jetzt ziehst du ein Himmelsherz groß, und dafür braucht es das Beste aus jeder Ecke deiner Insel.
        Stell den Sockel auf, wo darüber viel freier Himmel ist. Rechtsklick zeigt, was noch fehlt. Abbauen kannst du ihn jederzeit, er behält alles.
        """, "erster_umlauf", [("minecraft:firework_rocket", 16), 1000], "ziel", bild="himmelsherz")
    q("herz_netz", "Das Netz arbeitet mit", 2, 2, [("haken", "Mein ME-Netz füllt den Sockel")], """
        Setz einen ME-Speicherbus an den Sockel und gib ihm eine hohe Priorität. Der Sockel nimmt nur, was noch fehlt, und davon nie zu viel.
        Vorsicht: Er greift sofort zu. Heb dir auf, was du selbst noch brauchst.
        """, "herzsockel", [("ae2:blank_pattern", 32), 200], "info", "ae2:storage_bus")

    # --- Die sechs Strahlen -----------------------------------------------
    q("strahlen", "Sechs Strahlen", 3, -4, [("fort", "himmelsherz:first")], """
        Jeder Weg zu Rohstoffen und Strom wird ein Strahl. Zwei davon kennst du schon, die vier anderen gehst du jetzt auch noch.
        Mit deinem Sonnensystem im Rücken geht das viel schneller als beim ersten Mal. Wähl die Wege in Kapitel 1 und 2, dann erscheinen ihre Kapitel.
        """, "herzsockel", [("minecraft:diamond_block", 4), 500], "haupt", "minecraft:prismarine_crystals")
    q("strahl_planet", "Strahl des Planeten", 5, -6.5, [("miniplanet:star_remnant", 64)], """
        Jede Supernova bringt mehr Sternenreste als die davor. Nach sieben sind es genug.
        """, "strahlen", [("minecraft:nether_star", 2), 500], "haupt")
    q("strahl_tiefe", "Strahl der Tiefe", 5, -5.5, [("leviathan:elder_scale", 44), "leviathan:chain_tier_6"], """
        Urschuppen gibt es nur beim Häuten. Mehrere Tiere an mehreren Liegeplätzen häuten sich nebeneinander.
        """, "strahlen", [("minecraft:nether_star", 2), 500], "haupt")
    q("strahl_zeit", "Strahl der Zeit", 5, -4.5, [("zeitriss:eternal_moment", 32)], """
        Jede Zeitenwende bringt mindestens vier Ewige Augenblicke. Lass den Riss absichtlich zusammenbrechen.
        """, "strahlen", [("minecraft:nether_star", 2), 500], "haupt")
    q("strahl_klang", "Strahl des Klangs", 5, -3.5, ["klangkraftwerk:heart_tier_5", ("klangkraftwerk:crystal_5", 16)], """
        Ein zweites Orchester nur für den Himmel. Dazu 2.048 Klangsplitter, die von selbst von deinen Kristallen fallen.
        """, "strahlen", [("minecraft:nether_star", 2), 500], "haupt")
    q("strahl_sturm", "Strahl des Sturms", 5, -2.5, ["sturmzucht:heart_tier_5", ("sturmzucht:mast_mk4", 16)], """
        Dein eigener Sturm darf bleiben. Bau das Herz und die Masten ein zweites Mal.
        """, "strahlen", [("minecraft:nether_star", 2), 500], "haupt")
    q("strahl_feuer", "Strahl des Feuers", 5, -1.5, ["vulkanzucht:heart_tier_5", ("vulkanzucht:turbine_mk4", 8), ("vulkanzucht:glass", 64)], """
        Vulkanglas steckt selten in gefangenen Bomben, ab dem Schichtvulkan. Du brauchst 128 Stück, also bau viele Kelche.
        """, "strahlen", [("minecraft:nether_star", 2), 500], "haupt")
    q("alle_strahlen", "Alle sechs Wege", 7.5, -4, [("fort", "himmelsherz:ray")], """
        Sechs Farben laufen im Herz zusammen. So viel hat kaum jemand gesehen.
        """, ["strahl_planet", "strahl_tiefe", "strahl_zeit", "strahl_klang", "strahl_sturm", "strahl_feuer"],
      [("minecraft:netherite_block", 4), 3000], "probe", "minecraft:prismarine_crystals")

    # --- Die sieben Meisterstücke -----------------------------------------
    q("stueck_stadt", "Werk der Stadt", 2, 4, [("stadtimglas:masterpiece", 16)], """
        Sechzehn Meisterwerke. Ein Musterverteiler an der Kuppel bestellt sie im ME-Netz, eine Metropole mit Strom sitzt Stunden daran.
        """, "herzsockel", [("minecraft:cake", 16), 500], "haupt")
    q("stueck_loch", "Dunkelheit des Lochs", 3, 5, [("schwarzesloch:dark_matter", 64)], """
        2.048 Stück will das Herz haben, das sind gut fünf Millionen Masse. Komprimierter Bruchstein zählt vielfach.
        """, "herzsockel", [("minecraft:nether_star", 4), 500], "haupt")
    q("stueck_baum", "Krone des Weltenbaums", 4, 4, [(f"weltenbaum:crown_fruit_{f}", 4) for f in
                                                     ("heart", "wind", "reach", "bark", "might", "miner", "feather", "sky")], """
        Vier von jeder Kronenfrucht. Eine reift etwa 40 Minuten, also pflanz ruhig einen kleinen Wald.
        """, "herzsockel", [("minecraft:golden_apple", 16), 500], "haupt")
    q("stueck_weber", "Licht der Sternweber", 5, 5, [("sternweber:star_prism", 64)], """
        Jedes Prisma braucht Sternenstaub in allen sechs Farben. Häng für jede eine Krone in deinen Himmel.
        """, "herzsockel", [("minecraft:amethyst_block", 32), 500], "haupt")
    q("stueck_inseln", "Kern der fremden Inseln", 6, 4, [("inselfang:world_core", 64), ("inselfang:sky_crystal", 64)], """
        128 Weltkerne und 4.096 Himmelskristalle. Die Kristalle liefert nur die Himmelsinsel, Kerne presst du aus Splittern.
        """, "herzsockel", [("minecraft:experience_bottle", 64), 500], "haupt")
    q("stueck_spiegel", "Tiefe des Spiegels", 7, 5, [("spiegelinsel:deep_glass", 64)], """
        1.024 Tiefenglas entstehen nebenbei, wenn der Spiegel Schimmer macht. Blitzableiter unter der Insel beschleunigen das gewaltig.
        """, "herzsockel", [("minecraft:diamond_block", 8), 500], "haupt")
    q("stueck_traum", "Perlen der Nacht", 8, 4, [("albtraumfaenger:pearl", 64)], """
        Die nimmt dir keine Maschine ab. Ein tiefer Traum aus drei Ängsten bringt sieben Perlen, zehn gute Nächte reichen.
        """, "herzsockel", [("minecraft:white_bed", 1), 500], "haupt")
    q("alle_stuecke", "Sieben Meisterstücke", 10, 4.5, [("fort", "himmelsherz:gem")], """
        Um dein Herz kreist jetzt aus jeder Ecke deiner Insel das Schönste.
        """, ["stueck_stadt", "stueck_loch", "stueck_baum", "stueck_weber", "stueck_inseln", "stueck_spiegel", "stueck_traum"],
      [("minecraft:netherite_block", 4), 3000], "probe", "minecraft:amethyst_shard")

    # --- Schale und Strom -------------------------------------------------
    q("herz_schale", "Unter Glas", 5, 1, [("fort", "himmelsherz:shell")], """
        512 Singularitäten, 256 Quantenlegierungen, 512 Quantenprozessoren, je 4.096 Akkumulations- und Parallelprozessoren, je 64 Blöcke der drei Sternmetalle und 256 Netheritblöcke.
        Stell die Aufträge früh ein und lass sie laufen, während du die Strahlen sammelst.
        Erst hier, ganz am Ende, brauchst du AE2 wirklich: Singularitäten, Quantenlegierung und Prozessoren kommen aus dem Kapitel „AE2: Das digitale Lager“.
        """, "herzsockel", [("ae2:singularity", 16), 2000], "haupt", "advanced_ae:quantum_alloy_block")
    q("herz_strom", "Vierzig Billionen", 7.5, 1, [("fort", "himmelsherz:charged")], """
        So viel Strom trinkt das Herz, bevor es brennt. Mit einem voll ausgebauten Kraftwerk dauert das über einen Tag, mit allen dreien rund neun Stunden.
        Ein Flux-Punkt am Sockel überträgt 50 Millionen FE pro Tick. Stell ihn zuerst auf, dann läuft das nebenher.
        """, "herzsockel", [("ae2:dense_energy_cell", 4), 2000], "haupt", "minecraft:lightning_rod")

    # --- Das Ritual -------------------------------------------------------
    q("herz_saeulen", "Sechs Säulen", 10, -1, [("himmelsherz:pillar", 6)], """
        Stell sie im Kreis um den Sockel, höchstens zehn Blöcke entfernt. Ein schwacher Strahl zeigt, dass eine Säule zählt.
        """, "herzsockel", [500], "haupt")
    q("ritual_strom", "Alle drei Kraftwerke", 10, 1, [("haken", "Klang, Sturm und Vulkan laufen zugleich")], """
        Das Ritual braucht zehn Minuten lang 40 Millionen FE pro Tick. Ein Kraftwerk schafft 20 Millionen, plane also alle drei ein.
        Reißt der Strom ab, wird das Herz schwächer. Kommt er zurück, geht es weiter. Verlieren kannst du nichts.
        """, "herz_strom", [1000], "haupt", "minecraft:beacon")
    q("himmelsherz", "Himmelsherz", 13, 0, [("fort", "himmelsherz:ignited")], """
        Drück auf „Zünden“ und bleib in der Nähe. Flackert eine Säule, berühre sie schnell, sonst stolpert das Herz.
        Wenn du es geschafft hast, brennt über deiner Insel dein eigener Stern.
        """, ["alle_strahlen", "alle_stuecke", "herz_schale", "ritual_strom", "herz_saeulen"],
      [("minecraft:firework_rocket", 64), ("minecraft:dragon_egg", 1), 10000], "ziel", "himmelsherz:himmelsherz")
    q("herz_endlos", "Ohne Ende", 15, -1.5, [("haken", "Neun Rohstoffe fließen endlos")], """
        Wähl im Menü des Sockels neun Rohstoffe. Ein ME-Speicherbus sieht sie dann in unendlicher Menge, Strom gibt es ohne Ende dazu.
        """, "himmelsherz", [1000], "haupt", "ae2:storage_bus")
    q("herz_flug", "Dir gehört der Himmel", 15, 1.5, [("haken", "Ich fliege, wohin ich will")], """
        Alle in der Nähe des Rituals können jetzt für immer fliegen, in jeder Welt und auch nach dem Tod.
        War jemand nicht dabei? Das Herz kurz herausnehmen und mit Rechtsklick benutzen, dann gilt es auch für sie.
        """, "himmelsherz", [1000], "haupt", "minecraft:elytra")
    return k
