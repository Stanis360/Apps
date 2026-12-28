"""Kapitel 5: Hartzone, Supraleiter, Teilchenring und die großen Schaltkreise."""


def kapitel(Kapitel):
    k = Kapitel("grossfabrik", "5. Großfabrik|5. Megafactory", "Laser, Kälte, Teilchenring und Stufe 4|Lasers, cold, the particle ring and tier 4",
                "leerenwerk:teilchenring", "Leerenwerk|Leerenwerk")
    q = k.quest

    q("tiefe_4", "Die Hartzone|The Hard Zone", 0, 3, [("leerenwerk:barren_titan", 16), ("leerenwerk:barren_wolfram", 8), ("leerenwerk:barren_niob", 8)], """
        Mit Stufe 3 und 96 Gestängen erreicht der Bohrer die Hartzone. Hier gibt es nur Titan, Wolfram und Niob.
        Titan macht leichte, feste Rahmen, Wolfram hält größte Hitze aus, und aus Niob werden Supraleiter.
        Alle drei sind zäh: Jede Maschine braucht für sie zwei- bis dreimal so lange. Rüste deine Erzkette deshalb als Nächstes auf Stufe 3 auf.
        """, """
        With tier 3 and 96 rods the drill reaches the hard zone. There is only titanium, tungsten and niobium here.
        Titanium makes light, strong frames, tungsten survives extreme heat, and niobium becomes superconductors.
        All three are tough: every machine takes two to three times as long for them. So upgrade your ore chain to tier 3 next.
        """, nach="ausbau_3", lohn=[("leerenwerk:roh_titan", 32), ("leerenwerk:bohrgestaenge", 32), 200], art="ziel")
    q("flotte", "Alles auf Stufe 3|Everything to Tier 3", 0, 0, [("leerenwerk:ausbau_3", 4)], """
        Bestell vier Ausbausätze 3 auf einmal. Gute Plätze sind Lichtbogenofen, Bestücker, Chipfertigung und dein Kraftwerk.
        Kopier danach mit der Datenkarte die Einstellungen von einer Maschine auf die nächste.
        """, """
        Order four upgrade kits 3 at once. Good places are the arc furnace, the assembler, the chip factory and your power plant.
        Then use the data card to copy settings from one machine to the next.
        """, nach="tiefe_4", lohn=[("leerenwerk:schaltkreis_3", 2)])

    # Rahmen 4
    q("hartmetall", "Hartmetall|Tungsten Carbide", 3, 1.5, [("leerenwerk:barren_hartmetall", 6)], """
        Zwei Wolfram, zwei Graphit, ein Kobalt und etwas Argon ergeben im Legierungsofen drei Hartmetall.
        Das Rezept braucht 240 FE je Tick, und auf höheren Stufen entsprechend mehr. Schau vorher, ob dein Kraftwerk mitkommt.
        """, """
        Two tungsten, two graphite, one cobalt and some argon make three tungsten carbide in the alloy furnace.
        The recipe needs 240 FE per tick, and more at higher tiers. Check first whether your power plant can keep up.
        """, nach="tiefe_4", lohn=[("leerenwerk:barren_kobalt", 4), 80], art="haupt")
    q("laserschneider", "Der Laserschneider|The Laser Cutter", 3, 4.5, ["leerenwerk:laserschneider", ("leerenwerk:kohlefaser", 6)], """
        Er schneidet, was für jedes Messer zu fein oder zu hart ist. Du brauchst dafür einen Diamantblock und zwei Sensoren.
        Aus zwei Graphit und einem Kunststoffgranulat werden hier drei Kohlefasern.
        """, """
        It cuts whatever is too fine or too hard for a blade. You need a block of diamond and two sensors.
        It turns two graphite and one plastic granulate into three carbon fibers.
        """, nach="tiefe_4", lohn=[("minecraft:diamond", 9), 80], art="haupt")
    q("rahmen_4", "Maschinenrahmen 4|Machine Frame 4", 6, 1.5, ["leerenwerk:rahmen_4"], """
        Sechs Hartmetallplatten, vier Kohlefasern und ein Rahmen 3. Die Gießerei braucht dafür 400 FE je Tick.
        """, """
        Six tungsten carbide plates, four carbon fibers and one frame 3. The foundry needs 400 FE per tick for this.
        """, nach=["hartmetall", "laserschneider"], lohn=[("leerenwerk:rahmen_3", 1), 80], art="haupt")
    q("laserdiode", "Laserdioden|Laser Diodes", 6, 4.5, [("leerenwerk:laserdiode", 2)], """
        Ein Chip 2, eine Linse, ein Golddraht und eine Amethystscherbe ergeben zwei Laserdioden.
        Amethyst züchtest du im Kristallzüchter aus zwei Quarzstaub, einem Eisenklumpen und Wasser.
        """, """
        One chip 2, one lens, one gold wire and one amethyst shard make two laser diodes.
        Grow amethyst in the crystal grower from two quartz dust, one iron nugget and water.
        """, nach="laserschneider", lohn=[("minecraft:amethyst_shard", 8), 60], art="haupt")

    # Schaltkreis 4
    q("gasverfluessiger", "Der Gasverflüssiger|The Gas Liquefier", 0, 9, ["leerenwerk:gasverfluessiger", "leerenwerk:eimer_fluessigstickstoff"], """
        Er kühlt Gase, bis sie flüssig werden. Aus zwei Teilen Stickstoff wird ein Teil Flüssigstickstoff.
        Für den Bau brauchst du eine Kühlspirale. Der Bestücker macht sie aus Aluminium, Kupfer und einer Pumpe. Den Stickstoff liefert der Leerennebel in der Trennsäule.
        """, """
        It cools gases until they turn liquid. Two parts of nitrogen become one part of liquid nitrogen.
        You need a cooling spiral to build it. The assembler makes it from aluminum, copper and a pump. The nitrogen comes from void mist in the separation column.
        """, nach="tiefe_4", lohn=[("leerenwerk:kuehlspirale", 2), 80], art="haupt")
    q("graphen", "Graphen|Graphene", 3, 9, [("leerenwerk:graphen", 4)], """
        Graphen ist eine Schicht Kohlenstoff, nur ein Atom dick. Das Walzwerk presst sie aus vier Graphit und etwas Argon.
        """, """
        Graphene is a layer of carbon only one atom thick. The rolling mill presses it from four graphite and some argon.
        """, nach="gasverfluessiger", lohn=[("leerenwerk:graphit", 16), 60], art="haupt")
    q("platine_3", "Die Graphenplatine|The Graphene Board", 6, 7.5, [("leerenwerk:platine_3", 1)], """
        Auf eine Glasfaserplatine kommen ein Graphen, eine Silberplatte und etwas Ätzmittel. Der Strom fließt darauf fast ohne Verlust.
        """, """
        A fiberglass board gets one graphene, one silver plate and some etchant. Power flows across it almost without loss.
        """, nach="graphen", lohn=[("leerenwerk:barren_silber", 8), 60], art="haupt")
    q("chip_4", "Chip 4|Chip 4", 6, 10.5, [("leerenwerk:chip_4", 4)], """
        Dieses Mal wird ein Wafer 3 ein zweites Mal belichtet, mit Elektrumdraht und Graphen. Ein Wafer ergibt nur noch drei Chips.
        Elektrum ist eine Mischung aus Gold und Silber.
        """, """
        This time a wafer 3 is exposed once more, with electrum wire and graphene. One wafer only gives three chips now.
        Electrum is a mix of gold and silver.
        """, nach="graphen", lohn=[("leerenwerk:barren_elektrum", 8), 80], art="haupt")
    q("schaltkreis_4", "Quantenschaltkreis|Quantum Circuit", 9.5, 9, [("leerenwerk:schaltkreis_4", 2)], """
        Die Chipfertigung liefert zuerst einen &lungeprüften&r Schaltkreis. Erst der Prüfstand macht daraus einen fertigen.
        Hak also beide Rezepte an, dann erledigt das Netz den zweiten Schritt von selbst.
        Der Bau zieht 1.000 FE je Tick und braucht Flüssigstickstoff zur Kühlung.
        """, """
        The chip factory first gives you an &luntested&r circuit. Only the test bench turns it into a finished one.
        So tick both recipes and the network takes care of the second step by itself.
        It draws 1,000 FE per tick and needs liquid nitrogen for cooling.
        """, nach=["platine_3", "chip_4"], lohn=[("leerenwerk:schaltkreis_4", 1), 200], art="ziel")
    q("ausbau_4", "Ausbausatz 4|Upgrade Kit 4", 10, 3, ["leerenwerk:ausbau_4"], """
        Stufe 4 bedeutet 64 Vorgänge gleichzeitig. Auch dieser erste Satz gehört in den Leerenbohrer, denn ganz unten wartet noch eine Schicht.
        Der Bohrer zieht dann rund 1.600 FE je Tick.
        """, """
        Tier 4 means 64 jobs at once. This first kit belongs in the void drill too, because one more layer is waiting at the very bottom.
        The drill then draws about 1,600 FE per tick.
        """, nach=["rahmen_4", "laserdiode", "schaltkreis_4"], lohn=[("leerenwerk:bohrgestaenge", 64), 300], art="ziel")
    q("tiefe_5", "Der Leerengrund|The Void Floor", 14, 3, [("leerenwerk:roh_iridium", 8), ("leerenwerk:leerenkristall", 4)], """
        192 Gestänge, dann ist der Bohrer am Grund der Leere. Hier liegen Iridium, antiker Schrott für Netherit und die seltenen &lLeerenkristalle&r.
        Leg einen Leerenkristall ins Suchmuster, sobald du den ersten hast. Du brauchst sehr viele davon.
        """, """
        192 rods, and the drill reaches the floor of the void. Here you find iridium, ancient debris for netherite and the rare &lvoid crystals&r.
        Put a void crystal into the search sample as soon as you have the first one. You will need a lot of them.
        """, nach="ausbau_4", lohn=[("leerenwerk:leerenkristall", 2), 300], art="ziel")
    q("netherit", "Netherit|Netherite", 14, 0, [("minecraft:netherite_ingot", 2)], """
        Der Lichtbogenofen macht aus einem antiken Schrott zwei Netheritplatten. Vier davon und vier Gold ergeben im Legierungsofen zwei Netheritbarren.
        Eine Schmiedevorlage baust du an der Werkbank. Damit wird aus Diamantwerkzeug Netheritwerkzeug.
        """, """
        The arc furnace turns one ancient debris into two netherite scrap. Four of them and four gold make two netherite ingots in the alloy furnace.
        You can craft the smithing template at a crafting table. It turns diamond tools into netherite tools.
        """, nach="tiefe_5", lohn=[("minecraft:gold_ingot", 16)])

    # Kälte
    q("helium", "Flüssighelium|Liquid Helium", 17.5, 9, ["leerenwerk:eimer_fluessighelium"], """
        Helium wird erst bei minus 269 Grad flüssig. Der Gasverflüssiger kühlt es deshalb mit Flüssigstickstoff vor.
        Helium ist knapp: Aus zehn Eimern Leerennebel wird nur einer. Stell mehrere Nebelfänger auf, oder bring einen auf Stufe 3.
        Vieles davon kommt später zurück, denn die Kältekammer gibt verdampftes Helium wieder ab.
        """, """
        Helium only turns liquid at minus 269 degrees. That is why the gas liquefier cools it with liquid nitrogen first.
        Helium is scarce: ten buckets of void mist give only one. Set up several mist catchers, or bring one to tier 3.
        Much of it comes back later, because the cryo chamber returns evaporated helium.
        """, nach="tiefe_5", lohn=[("minecraft:bucket", 2), 80], art="haupt")
    q("kaeltekammer", "Supraleiter|Superconductors", 17.5, 12, ["leerenwerk:kaeltekammer", ("leerenwerk:barren_supraleiter", 4)], """
        In der Kältekammer entstehen aus drei Niobdrähten, einem Silberdraht, einem Zinn und Flüssighelium zwei Supraleiter.
        Ein Supraleiter leitet Strom ganz ohne Verlust. Damit baust du Magnete, die stark genug für den Teilchenring sind.
        """, """
        In the cryo chamber three niobium wires, one silver wire, one tin and liquid helium become two superconductors.
        A superconductor carries power without any loss. With it you build magnets strong enough for the particle ring.
        """, nach="helium", lohn=[("leerenwerk:barren_niob", 16), 100], art="haupt")
    q("supraspule", "Supraleiterspulen|Superconducting Coils", 14.5, 12, [("leerenwerk:supraspule", 3)], """
        Vier Supraleiterdrähte, eine Magnetspule und eine Titanstahlplatte. Gekühlt wird mit Flüssigstickstoff.
        Drei Spulen stecken im Teilchenring, eine in jedem Quantenkern.
        """, """
        Four superconductor wires, one magnet coil and one titanium steel plate. Liquid nitrogen does the cooling.
        Three coils go into the particle ring, one into every quantum core.
        """, nach="kaeltekammer", lohn=[("leerenwerk:magnetspule", 2), 80], art="haupt")
    q("vakuumkammer", "Die Vakuumkammer|The Vacuum Chamber", 14.5, 15, ["leerenwerk:vakuumkammer", ("leerenwerk:strahlrohr", 2)], """
        Ohne Luft lassen sich Dinge bauen, die sonst sofort verbrennen. Zuerst machst du Vakuumröhren aus Glas, Wolframdraht und einer Titanplatte.
        Zwei Röhren, zwei Magnetspulen und zwei Titanstahlplatten ergeben ein Strahlrohr.
        """, """
        Without air you can build things that would otherwise burn at once. First make vacuum tubes from glass, tungsten wire and a titanium plate.
        Two tubes, two magnet coils and two titanium steel plates make one beam tube.
        """, nach="supraspule", lohn=[("leerenwerk:vakuumroehre", 2), 100], art="haupt")
    q("reinst", "Mehr Wafer aus weniger Silizium|More Wafers from Less Silicon", 17.5, 15, [("haken", "Gut zu wissen|Good to know")], """
        Mit Argon werden aus acht Silizium in der Vakuumkammer sechs Stäbe statt zwei. Und mit Diamantstaub schneidet der Waferschneider aus zwei Stäben 20 Wafer statt zwölf.
        Hak bei großen Aufträgen nur eines der Rezepte an, dann nimmt das Netz immer das gute.
        """, """
        With argon the vacuum chamber turns eight silicon into six rods instead of two. And with diamond dust the wafer cutter gets 20 wafers from two rods instead of twelve.
        For big orders tick only one of the recipes, then the network always uses the good one.
        """, nach="vakuumkammer", lohn=[("leerenwerk:diamantstaub", 8)], art="info", symbol="leerenwerk:siliziumstab")
    q("teilchenring", "Der Teilchenring|The Particle Ring", 11, 13.5, ["leerenwerk:teilchenring"], """
        Er jagt Teilchen fast auf Lichtgeschwindigkeit. Dabei entstehen Stoffe, die es sonst nirgends gibt.
        Der Ring braucht 2.000 FE je Tick, manche Rezepte bis zu 8.000. Ein Akku davor hilft, die Spitzen abzufangen.
        """, """
        It chases particles to almost the speed of light. That creates materials you cannot find anywhere else.
        The ring needs 2,000 FE per tick, some recipes up to 8,000. A battery in front of it helps with the peaks.
        """, nach=["supraspule", "vakuumkammer"], lohn=[("leerenwerk:strahlrohr", 1), 300], art="ziel")
    q("plasma", "Plasma|Plasma", 7.5, 15.5, ["leerenwerk:eimer_plasma"], """
        Gleiche Teile Wasserstoff und Argon werden im Ring so heiß, dass Plasma entsteht.
        Du kannst es im Plasmakraftwerk verbrennen, das 200.000 FE je Tick liefert. Mehr dazu im Kapitel „Strom“.
        """, """
        Equal parts of hydrogen and argon get so hot in the ring that they become plasma.
        You can burn it in the plasma reactor, which delivers 200,000 FE per tick. See the chapter “Power” for more.
        """, nach="teilchenring", lohn=[("leerenwerk:leerenkristall", 2), 150], art="haupt")
    q("materiedrucker", "Der Materiedrucker|The Matter Printer", 7.5, 18, ["leerenwerk:materiedrucker"], """
        Er druckt Rohstoffe aus Plasma. Leg als Probe zum Beispiel rohes Iridium oder einen Diamanten ein. Sie wird nicht verbraucht.
        So bekommst du genau den Rohstoff, der dir gerade fehlt.
        """, """
        It prints resources from plasma. Put in a sample, for example raw iridium or a diamond. It is not used up.
        That way you get exactly the resource you are missing.
        """, nach=["plasma", "quantenkern"], lohn=[("leerenwerk:quantenkern", 1), 200], art="probe")
    q("quantenkern", "Quantenkerne|Quantum Cores", 11, 17.5, [("leerenwerk:quantenkern", 1)], """
        Zwei Quantenschaltkreise, eine Supraleiterspule, ein Leerenkristall und Flüssighelium. Die Kältekammer braucht dafür 20 Sekunden.
        """, """
        Two quantum circuits, one superconducting coil, one void crystal and liquid helium. The cryo chamber needs 20 seconds for it.
        """, nach="teilchenring", lohn=[("leerenwerk:supraspule", 1), 150], art="haupt")

    # Nullstahl
    q("nullstahl", "Nullstahl|Void Steel", 4, 15.5, [("leerenwerk:barren_nullstahl", 8)], """
        Zuerst das Nullfluid: zwei Leerenkristalle, Flüssighelium und Leerennebel im Mischreaktor.
        Dann kommen Hartmetall, Iridium, Leerenstaub und Nullfluid in den Legierungsofen. Den Leerenstaub mahlst du aus Leerenkristallen.
        Das Rezept braucht 2.000 FE je Tick.
        """, """
        First the null fluid: two void crystals, liquid helium and void mist in the mixing reactor.
        Then tungsten carbide, iridium, void dust and null fluid go into the alloy furnace. Grind void crystals to get the void dust.
        The recipe needs 2,000 FE per tick.
        """, nach="plasma", lohn=[("leerenwerk:barren_iridium", 8), 200], art="haupt")
    q("kristalle_ring", "Leerenkristalle ohne Bohrer|Void Crystals Without a Drill", 4, 18, [("leerenwerk:leerenkristall", 16)], """
        Der Teilchenring presst aus zwei Leerenstaub wieder einen Leerenkristall. Das Strahlrohr bleibt dabei fast immer erhalten.
        Ein wenig Leerenstaub fällt auch in der Trennsäule an, wenn sie Leerennebel verarbeitet. Bei großen Mengen Nebel kommt so einiges zusammen.
        """, """
        The particle ring presses two void dust back into one void crystal. The beam tube almost always survives.
        The separation column also gives a little void dust when it processes void mist. With large amounts of mist that adds up.
        """, nach="nullstahl", lohn=[("leerenwerk:leerenstaub", 8)])
    q("rahmen_5", "Maschinenrahmen 5|Machine Frame 5", 1, 14, ["leerenwerk:rahmen_5"], """
        Acht Nullstahlplatten, vier Graphen und ein Rahmen 4. Das ist der letzte Rahmen, einer davon wird das Herz der Weltmaschine.
        """, """
        Eight void steel plates, four graphene and one frame 4. This is the last frame, and one of them becomes the heart of the World Machine.
        """, nach="nullstahl", lohn=[("leerenwerk:rahmen_4", 1), 200], art="haupt")
    q("chip_5", "Chip 5|Chip 5", 1, 17, [("leerenwerk:chip_5", 4)], """
        Ein Wafer 4 wird mit Nullfluid und Supraleiterdraht belichtet. Der Lithograf zieht dabei 3.000 FE je Tick.
        Ein Wafer ergibt nur zwei Chips. Lass die Chipkette also früh anlaufen.
        """, """
        A wafer 4 is exposed with null fluid and superconductor wire. The lithograph draws 3,000 FE per tick for it.
        One wafer gives only two chips. So start the chip chain early.
        """, nach="nullstahl", lohn=[("leerenwerk:chip_4", 4), 200], art="haupt")
    q("schaltkreis_5", "Nullschaltkreis|Null Circuit", -2.5, 15.5, [("leerenwerk:schaltkreis_5", 2)], """
        Zwei Graphenplatinen, vier Chips 5, ein Quantenkern, zwei Quantenschaltkreise, vier Supraleiterdrähte und Flüssighelium. Zum Schluss noch einmal der Prüfstand.
        Mehr Technik passt nicht auf eine Platine. Jetzt fehlt nur noch das letzte Kapitel.
        """, """
        Two graphene boards, four chips 5, one quantum core, two quantum circuits, four superconductor wires and liquid helium. The test bench has the last word again.
        No more technology fits on a board. Only the last chapter is left now.
        """, nach=["rahmen_5", "chip_5"], lohn=[("leerenwerk:schaltkreis_5", 1), 500], art="ziel")

    # Großes ME-Netz
    q("mega", "MEGA Cells|MEGA Cells", 14, 6.2, ["megacells:item_storage_cell_1m"], """
        Reichen dir 256k-Zellen nicht mehr? MEGA Cells geht weiter: 1M, 4M, 16M, 64M und 256M. Eine 256M-Zelle ersetzt mehr als tausend 256k-Zellen.
        Du brauchst dafür Himmelsstahl: Wirf geladenen Certusquarz, Eisen und Himmelsstein zusammen in Lava. Den Akkumulationsprozessor macht die Gravurmaschine von AE2.
        """, """
        Are 256k cells no longer enough? MEGA Cells goes further: 1M, 4M, 16M, 64M and 256M. One 256M cell replaces a thousand 256k cells.
        You need sky steel for it: throw charged certus quartz, iron and sky stone into lava together. The AE2 Inscriber makes the accumulation processor.
        """, nach="tiefe_5", lohn=[("megacells:sky_steel_ingot", 8), 150], art="probe")
    q("grosse_cpu", "Größere Rechner|Bigger CPUs", 17.5, 4.5, ["ae2:64k_crafting_storage", ("ae2:crafting_accelerator", 4)], """
        Große Aufträge brauchen viel Speicher im Rechner und viele Prozessoreinheiten. Jede Einheit lässt das Netz einen Schritt mehr zur gleichen Zeit verschicken.
        Bau einen Quader aus Fertigungsspeichern und Prozessoreinheiten. Für das letzte Kapitel sollte er groß sein.
        """, """
        Big orders need a lot of memory in the CPU and many co-processing units. Each unit lets the network send out one more step at the same time.
        Build a solid box of crafting storages and co-processing units. For the last chapter it should be a big one.
        """, nach="tiefe_5", lohn=[("ae2:engineering_processor", 8)])
    return k
