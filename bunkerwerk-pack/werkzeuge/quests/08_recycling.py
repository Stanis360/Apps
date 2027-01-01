from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("recycling", ("7 Recycling", "7 Recycling"), symbol=B + "bauplan_recycling", gruppe=("Die Hallen", "The Halls"),
            unter=("Alter Schrott wird zu neuem Metall", "Old scrap becomes new metal"))
q = k.neu

q("tuer_recycling", ("Tür zur Halle Recycling", "Door to the Recycling Hall"), [Fortschritt(B + "halle_recycling", ("Halle Recycling ist offen", "The Recycling hall is open"))],
  (f"""Diese Tür frisst {tuerpreis("recycling")[0]}.
Dahinter holst du aus Schrott jedes Metall, auch Titan, Wolfram und Iridium, lange bevor der Tunnelbohrer sie findet. Bau dafür den &6Schrottschacht&r aus dem Kapitel Rohstoffe und Strom.""",
   f"""This door eats {tuerpreis("recycling")[1]}.
Behind it you get every metal out of scrap, even titanium, tungsten and iridium, long before the tunnel borer finds them. For this, build the &6scrap shaft&r from the chapter Resources and Power."""),
  nach="vier_wege", art="halle", symbol=B + "bauplan_recycling", lohn=[Item(M + "cooked_beef", 16), Erfahrung(100)])

q("plan_recycling", ("Bauplan Recycling", "Recycling Blueprint"), [Item(B + "bauplan_recycling")],
  ("""Hol dir den Bauplan am Pult. Viele Rezepte in dieser Halle liefern Zufallsfunde. Das ME-Netz bestellt solche Rezepte nicht von selbst.
Leg den Schrott deshalb per Leitung oder Exportbus in die Maschinen, dann läuft alles durch.""",
   """Get the blueprint at the desk. Many recipes in this hall give random finds. The ME network does not order those on its own.
So feed the scrap into the machines with a conduit or an export bus, and everything keeps running."""),
  nach="tuer_recycling", lohn=[Item(B + "leitung", 16)])

q("m_sortierer", ("Sortierer", "Sorter"), [Item(B + "sortierer")],
  ("""Der Sortierer macht aus acht Mischschrott Blechschrott, Altkabel, Altelektronik und Restmüll. Jeder Haufen geht danach in eine andere Maschine.
Auch Restmüll und Altglas kannst du noch einmal sortieren. Darin stecken Knochen, Faden und Leder.""",
   """The sorter turns eight mixed scrap into sheet scrap, old cable, e-waste and residual waste. Each pile then goes into a different machine.
You can also sort residual waste and glass cullet again. They contain bones, string and leather."""),
  nach=["plan_recycling", "s_schrottschacht"], lohn=[Item(B + "schrott", 16)])

q("m_schredder", ("Schredder", "Shredder"), [Item(B + "schredder")],
  ("""Der Schredder zerreißt Blechschrott zu Metallkorn und Altelektronik zu Altplatinen. Aus zwei Altkabeln wird ein Altkupfer.
Metallkorn ist der Rohstoff für den Metallfilter.""",
   """The shredder tears sheet scrap into metal granules and e-waste into salvaged boards. Two old cables become one salvaged copper.
Metal granules are the raw material for the metal filter."""),
  nach="m_sortierer", lohn=[Item(B + "altkabel", 8)])

q("m_entloeter", ("Entlöter", "Desoldering Station"), [Item(B + "entloeter")],
  ("""Der Entlöter holt aus jeder Altplatine ein Altkupfer, dazu oft Lötzinndraht, Golddraht und manchmal eine ganze Schaltung.
Mit Salzsäure ist die Ausbeute höher. Die gibt es in der Halle Chemie.""",
   """The desoldering station gets one salvaged copper out of every board, often with solder wire, gold wire and sometimes a whole circuit.
With hydrochloric acid the yield is higher. You get that in the Chemistry hall."""),
  nach="m_schredder", lohn=[Item(B + "altplatine", 8)])

q("altkupfer", ("Altkupfer für die Elektronik", "Salvaged Copper for Electronics"), [Item(B + "altkupfer", 32)],
  ("""Die Tür zur Halle Elektronik will 128 Altkupfer. Es kommt aus Altkabeln und Altplatinen, also lass Schredder und Entlöter durchlaufen.
Schmilz es nicht ein. Es ist mehr wert als normales Kupfer, denn darin stecken Silber und Gold.""",
   """The door to the Electronics hall wants 128 salvaged copper. It comes from old cables and boards, so keep the shredder and the desoldering station running.
Do not melt it down. It is worth more than normal copper, because it contains silver and gold."""),
  nach="m_entloeter", lohn=[Item(M + "gold_ingot", 2), Erfahrung(80)])

q("m_metallfilter", ("Metallfilter", "Metal Filter"), [Item(B + "metallfilter")],
  ("""Der Metallfilter schmilzt Metallkorn und trennt daraus reine Metalle. Der Zusatz bestimmt, welche.
Quarzstaub gibt Kupfer, Aluminium und Zinn. Kohlenstaub gibt Nickel, Titan und Kobalt. Salz gibt Blei, Silber, Gold und Wolfram.""",
   """The metal filter melts metal granules and separates the pure metals. The additive decides which ones.
Quartz dust gives copper, aluminium and tin. Coal dust gives nickel, titanium and cobalt. Salt gives lead, silver, gold and tungsten."""),
  nach="m_schredder", art="neben", lohn=[Item(B + "metallkorn", 16)])

q("titan_frueh", ("Titan aus Schrott", "Titanium from Scrap"), [Item(B + "barren_titan", 4)],
  ("""Metallkorn mit Kohlenstaub gibt in jedem zweiten Durchgang Titanstaub. Der Lichtbogenofen macht Barren daraus.
Mit Stahl zusammen wird es Titanstahl. Davon will die Tür zur Hochtechnik eine Menge.""",
   """Metal granules with coal dust give titanium dust every second run. The arc furnace turns it into ingots.
Together with steel it becomes titanium steel. The door to High Tech wants plenty of that."""),
  nach="m_metallfilter", art="neben", lohn=[Erfahrung(50)])

q("m_ballenpresse", ("Ballenpresse", "Baler"), [Item(B + "ballenpresse")],
  ("""Die Ballenpresse presst acht Blechschrott zu einem Ballen. Im Lichtbogenofen werden daraus Eisen und Kupfer.
Aus Restmüll und Holzmehl presst sie Kohle. Schrottwände und Rostblech gibt es für deinen Bunker dazu. Heb 32 Ballen für das Meisterstück auf.""",
   """The baler presses eight sheet scrap into a bale. The arc furnace turns it into iron and copper.
It presses residual waste and wood flour into coal. For your bunker it also makes scrap walls and rusty sheet metal. Keep 32 bales for the masterpiece."""),
  nach="m_sortierer", art="neben", lohn=[Item(B + "rostblech", 16)])

q("m_restofen", ("Restofen", "Incinerator"), [Item(B + "restofen")],
  ("""Der Restofen verbrennt Restmüll. Zurück bleiben Asche, Filterstaub und Schlacke, und in allen dreien steckt noch Metall.
Wirf also nichts davon weg.""",
   """The incinerator burns residual waste. Ash, filter dust and slag remain, and there is still metal in all three.
So do not throw any of it away."""),
  nach="m_sortierer", lohn=[Item(B + "restmuell", 16)])

q("m_aschewaescher", ("Aschewäscher", "Ash Washer"), [Item(B + "aschewaescher")],
  ("""Der Aschewäscher wäscht aus Asche Salz, Titan, Wolfram und ganz selten Iridium. Mit Schwefelsäure findet er doppelt so viel.
Das Schlammwasser gibst du in den Metallfilter, dann wird daraus wieder Wasser und Filterstaub.""",
   """The ash washer washes salt, titanium, tungsten and very rarely iridium out of ash. With sulfuric acid it finds twice as much.
Feed the sludge water into the metal filter, which turns it back into water and filter dust."""),
  nach="m_restofen", art="neben", lohn=[Item(B + "asche", 16)])

q("m_batterieoeffner", ("Batterieöffner", "Battery Opener"), [Item(B + "batterieoeffner")],
  ("""Der Batterieöffner holt aus Altbatterien Blei, Lithium, Nickel und sogar Schwefelsäure.
Damit läuft das Säurebad, auch wenn du die Halle Chemie noch gar nicht hast.""",
   """The battery opener gets lead, lithium, nickel and even sulfuric acid out of old batteries.
That runs the acid bath even if you do not have the Chemistry hall yet."""),
  nach=["plan_recycling"], art="neben", lohn=[Item(B + "altbatterie", 4)])
