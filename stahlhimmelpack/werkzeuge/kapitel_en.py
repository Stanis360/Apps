"""Das Questbuch auf Englisch. Ein Eintrag je Quest aus kapitel.py: e(name, Titel, Text, Text der Haken und Fortschritte ...)."""
EN = {}


def e(name, title, text, *tasks):
    EN[name] = (title, text, list(tasks))


GRUPPEN_EN = {"Der Weg zur Weltmaschine": "The road to the World Machine", "Applied Energistics 2": "Applied Energistics 2", "Wege und Anlagen": "Paths and plants", "Freiwillig": "Optional"}
KAPITEL_EN = {
    "k1_dampf": ("Steam", "Tier 1: from the chisel to your first machine"),
    "k2_niederspannung": ("Low Voltage", "Tier 2: handwork becomes a workshop"),
    "k3_lager": ("Digital Storage", "AE2 from the very beginning, starting at tier 2"),
    "k3b_lager2": ("The Big Network", "AE2 with all its add-ons"),
    "k4_mittelspannung": ("Medium Voltage", "Tier 3: acid, gas and the first large plants"),
    "k5_hochspannung": ("High Voltage", "Tier 4: bulk goods run on their own"),
    "k6_hoechstspannung": ("Extreme Voltage", "Tier 5: eight cores for one goal"),
    "k7_danach": ("Beyond the World Machine", "World shards, world chips and a star of your own"),
    "w1_rohstoffe": ("Three Resource Paths", "Drill rig, scrapyard and brine basin: take one or all"),
    "w2_strom": ("Three Power Paths", "Steam, gas and waste heat"),
    "w3_erze": ("Ore by Ore", "Every chain, short and long"),
    "w4_anlagen": ("Large Plants", "Eleven machines that stand inside a frame"),
    "f0_werkzeug": ("The Living Tool", "A pickaxe that eats, learns and grows"),
    "f1_zuhause": ("Home", "Everything that makes life on the island nicer"),
}

# 1
e("willkommen", "Welcome", """You have a small island, a tree and a stone generator. That is all you need.
Everything here comes from cobblestone: first copper and iron, much later titanium and iridium. Every ore runs through several machines, and every extra step gives you more.
Your goal is the &6World Machine&r. It makes any material you have produced before.""", "Got it")
e("buch", "How this book helps you", """&6Click an item&r in a task and JEI shows its recipe. Over any item in your inventory, press &bR&r for the recipe and &bU&r for what it is used in.
Below every quest you see &awhat comes next&r. &eSquares&r are the main path, hexagons a big goal. Small round ones are optional.
Look at a machine: the top of your screen then says &bwhether it runs and what it is missing&r.
All chapters are on the left. Two of them are about the digital storage &bAE2&r, one about your &dliving pickaxe&r.""", "Got it")
e("stein", "Cobblestone", """There is a chisel in the emergency chest. You make a wooden pickaxe yourself.
Mine the cobblestone &bbetween the water and the lava&r. It grows back at once, as often as you like.""")
e("bett", "A bed for the night", """At the crafting table, &bfour plants&r turn into one block of wool. Saplings, seeds, flowers, wheat and sugar cane all work, even mixed. Three wool and three planks make a bed.
Phantoms only come if you &cdo not sleep for three days&r. With a bed you are rid of them.
&6Tip:&r Use bone meal on grass. Flowers and tall grass grow, and breaking them drops seeds.""")
e("meissel", "Knock the ore out", """Place cobblestone and right-click it with the &6chisel&r. Crumbs of iron, copper and tin fall out, along with coal, redstone, flint and clay.
A new chisel costs just one cobblestone and a stick.""")
e("ofen", "The first furnace", """Crushed ore smelts in any furnace. &cRaw ore does not&r, later on it has to go through the crusher first.
Charcoal from your trees is enough for heating.
&6Tip:&r Eight copper and one coal make the egg for the &dLiving Tool&r, a pickaxe that never breaks. It has its own chapter.""")
e("hammer", "Hammer and plates", """At the crafting table, the hammer turns &btwo ingots into one plate&r. It never wears out.
Later the rolling mill makes a whole plate from every ingot.""")
e("bauteile1", "Casing, motor, circuit", """Every machine is built from these three parts. They come in five tiers, and each tier has its own colour.
You will need several of them right away. Redstone comes from the chisel.""")
e("brunnen", "Well", """Endless water without power. It fills every machine that stands &bright next to it&r.""")
e("turbine", "First power", """The &6steam turbine&r burns anything a furnace burns and also needs water. Put a well next to it.
There are two other ways to make power, see the chapter &eThree Power Paths&r.""")
e("kabel1", "Power cables", """&eYellow is power&r, &6orange is items&r, &9blue is fluids&r. All three fit into one block together, and each only connects to its own colour.
Sneak and right-click hides a cable inside a wall.""")
e("brecher", "Crusher", """The start of every chain. It breaks raw ore and turns cobblestone into gravel and gravel into sand.
Right-click opens the menu. The top line always tells you &bwhat is missing right now&r.""")
e("wasche", "Washing drum", """It rinses crushed ore: &bone&r becomes &btwo&r. Put the well next to it and it always has water.""")
e("rohstoff", "Resources on their own", """Time to give the chisel a rest. Choose one of three paths:
&bDrill rig:&r drills exactly the ore you want out of cobblestone.
&6Scrapyard:&r needs no ingredients at all, but is slower.
&9Brine basin:&r needs gravel and water and skips the first steps.
You can read more in the chapter &eThree Resource Paths&r.""", "A drill rig, scrapyard or brine basin is running")
e("indofen", "Industrial furnace", """It smelts with power, up to &bfour ores side by side&r. As long as its menu is set to &6Smelt only&r, it mixes nothing.
For an &6alloy&r, click its button in the menu. Hover over a button to see the ingredients.""")
e("lava", "Lava from cobblestone", """The &6crusher&r turns cobblestone into gravel, and &bfour gravel&r melt into a quarter bucket of lava in the &6industrial furnace&r. A full bucket takes 16 cobblestone.
Click the furnace with an empty bucket once there is enough inside. A &9blue cable&r on the right of the furnace also collects the lava on its own.
&6Tip:&r Keep one bucket in reserve. It refills your stone generator in case its lava ever turns to obsidian.""")
e("bronze", "Bronze", """Open the industrial furnace and click the button with the &6bronze ingot&r. Put in three copper and one tin, four bronze come out.
&6Tip:&r Switch back to &bSmelt only&r afterwards, or build a second furnace just for bronze.
This is where tier 2 begins.""")
e("leitstand", "Control room", """It lists &ball your machines&r, the stopped ones first, and says what each one is missing. Click a row and that machine glows for 20 seconds with a beam of light above it.
At the bottom you see which parts you still need for the cores of the World Machine. It needs no power.
&6Tip:&r It sees everything in loaded areas, no matter where it stands.""")
e("stufe2", "Parts for tier 2", """Open a machine and click the &6golden bar&r. This casing, two motors and two circuits turn it into a tier 2 machine: twice as fast, and able to do more.
&cImportant:&r Tier 2 needs tier 2 power. Upgrade your turbine first, then use cables with two rings. Machines on a pedestal need twice as many parts.""")
# 2
e("strom2", "Tier 2 power", """A tier 2 turbine makes 320 FE per tick, five times as much as before.
If a machine stops because the power is too weak, its menu says so. Usually it is the cable.
How to upgrade: parts in your inventory, open the machine, click the &6golden bar&r.""", "A generator runs on tier 2")
e("kabel2", "Cables with two rings", """Click an old cable with a better one and that piece is upgraded. You get the old one back.""")
e("montage", "Assembly table", """It makes circuits, motors and casings with &bless material&r than the crafting table. Everything from tier 3 on is made only here.
&6Tip:&r Click the progress bar in the menu and JEI shows all its recipes.""")
e("walze", "Rolling mill", """One ingot, one plate. The hammer can go into the chest.
From tier 3 on, plates are only made here. Steel is too hard for the hammer.""")
e("draht", "Wire drawer", """One ingot becomes two wires. From wires and clay it also twists power cables, eight at a time.""")
e("zentrifuge", "Centrifuge", """The third step of the chain. &bTwo&r washed ores become &bthree dust&r. Together with the washing drum, one raw ore now gives three ingots.""")
e("z_schluessel", "Cable wrench", """Right-click the end of a cable to open its settings. While you hold the wrench, hidden cables glow through the wall.
Sneak and right-click removes the cable.""")
e("itemkabel", "The first chain", """Connect crusher, washing drum and centrifuge with &6item cables&r.
A cable takes items out at the &bright and bottom&r of a machine and puts them in everywhere else. The &6cable wrench&r changes that and sets filters.
How to do it: put all machines in one row with their front facing you, and one cable into each gap. The ore then travels from left to right without any settings.
&bOne row is enough for four ores.&r Click up to four in the menu of your resource machine and it fetches them in turn. Finished goods like redstone simply pass through.""", "Ore runs through three machines on its own")
e("stahl", "Steel", """Put iron and two coal into the industrial furnace and click &6steel&r in its menu. It has to be &6tier 2&r for this, so upgrade it first.
&6Tip:&r You will need steel until the very end. A furnace just for steel pays off right away.""")
e("gold", "Gold", """Gold is available from tier 2. The drill rig needs the &6bronze drill head&r for it, the scrapyard and brine basin only have to be upgraded.""")
e("silizium", "Silicon", """Put quartz and coal into the industrial furnace and click &6silicon&r in its menu. Your resource machine fetches quartz from tier 2 on.
Without silicon there are no better circuits and no AE2.""")
e("magnet", "Magnetic separator", "On tier 2 it has nothing to do yet. But nickel and titanium barely get anywhere without it, so put it in early.")
e("stufe3", "Parts for tier 3", """Steel for the casing, gold for the wires, silicon for the circuits. The assembly table builds it all.
&6Tip:&r Tier 3 is as fast as tier 2, but it can handle new ores and needs four times the power. So only upgrade what you need for them.
Next up is the chapter &eMedium Voltage&r. You can start &bDigital Storage&r alongside it right now, it saves you a lot of walking from here on.""")
# AE2
e("a_plan", "What is this for?", """&bApplied Energistics 2&r is a storage system that shows everything in one place and crafts for you at the push of a button. You need it as soon as your chests overflow.
Do it in this order:
&61.&r Get certus quartz, charge it and turn it into fluix.
&62.&r Make processors with four inscriber presses.
&63.&r Put cable, power, drive and terminal together. That is your storage.
&64.&r Connect machines and let the storage craft on its own.
&6Tip:&r Hold &bG&r over any AE2 item to open its own guide.""", "Got it")
e("certus", "Certus quartz", """Certus quartz is the base material of AE2. Set your drill rig, scrapyard or brine basin to &bcertus quartz&r, from &6tier 2&r on.
If you get a chunk, it still has to go through the crusher.
&6Tip:&r Put up a second resource machine now. You will need about 100 to begin with.""")
e("himmelstein", "Sky stone", """There are no meteorites here. Sky stone is simply part of your resource machine's list, from &6tier 2&r on.
You need it for the presses and later for the controller.""")
e("lader", "Charger", """Right-click the charger with a certus quartz and wait until it sparkles. It gets its power from your &eyellow cable&r.
&6Tip:&r An item cable can fill and empty it, then it charges whole stacks without you.""")
e("fluix", "Fluix crystals", """Throw &bcharged certus quartz, redstone and nether quartz&r into a block of water, one of each. After a moment two fluix crystals lie there.
&6Tip:&r You can throw in whole stacks. A hole with one block of water keeps everything from floating away.""")
e("pressen", "The four presses", """Each press is a mould that never breaks. Your &bassembly table&r makes them from an iron block, a sky stone and four of the matching material:
Logic: redstone. Calculation: certus quartz. Engineering: gold. Silicon: silicon.""")
e("diamant", "Diamonds", """The engineering processor needs them. Every resource path fetches them from &6tier 2&r on, but slowly.
&6Tip:&r Crush the chunk, wash it and put it in the centrifuge, then one becomes two. Hydrochloric acid later makes it three.""")
e("gravierer", "Inscriber", """It presses a pattern onto metal or silicon. The yellow cable powers it.
The sticky piston needs slime. Mix it from &bclay, kelp and bone meal&r, the scrapyard finds all of them.
&6Tip:&r Build five. Four of them keep one press each, the fifth joins the parts. You never have to swap.""")
e("prozessoren1", "Your first processors", """Every processor takes two steps:
&61.&r Press on top, material in the middle. Gold becomes logic, certus quartz calculation, diamond engineering, and silicon the silicon print.
&62.&r Print on top, silicon print at the bottom, redstone in the middle.
From tier 4 on the &6processor factory&r does both for you, up to 128 at once.""")
e("me_strom", "Cable and power", """The &bglass cable&r connects everything in your network, the &benergy acceptor&r feeds it with power. Put it on your yellow cable, with the glass cable next to it.
ME cables and your own three cables do not get in each other's way.""")
e("me_laufwerk", "Drive and storage cell", """The cell is the hard disk, and the drive holds up to ten of them. Place the drive on the cable, right-click it, put the cell in.
&6Good to know:&r A cell holds at most &b63 different&r kinds. Many kinds need several small cells, large amounts need one big cell.""")
e("me_netz", "Your storage is alive", """Put the &bcrafting terminal&r on a cable and open it. Search at the top, your storage in the middle, and below it a crafting grid that takes straight from it.
Now move everything from your chests in.
&6Tip:&r The &b+&r in JEI places any recipe in that grid for you.""")
e("me_schnittstelle", "Machines deliver to storage", """Put an &bME interface&r next to a machine. Everything it finishes moves into your storage on its own.
It works the other way too: when you upgrade a machine or place a frame with an interface next to it, the menu also counts what is in your storage and takes it from there.""")
e("me_controller", "Controller and channels", """Without a controller only &beight devices&r work. After that the game says "Device Missing Channel".
A controller gives each of its six sides 32 channels. A normal cable carries eight of them, a &bdense cable&r all 32.
&6Tip:&r Smart cables light up by used channels, so you can see right away where it gets tight.""")
e("me_mehr", "More space", """Each size holds four times as much as the one before. Old storage components are not lost, they are an ingredient of the next one.
&6Tip:&r In the &bcell workbench&r you choose what a cell accepts. One big cell just for cobblestone keeps the rest tidy.""")
e("me_speicherbus", "Chests belong to it", """A &bstorage bus&r on a chest or drawer controller makes its contents part of your storage without moving anything.
&6Tip:&r Give it a higher priority than the drive. Then cobblestone and ore go to the drawers first.""")
e("me_busse", "Fetch and bring", """The &bimport bus&r pulls everything from a block into storage. The &bexport bus&r puts in whatever you set in its menu.
One export bus with coal on the steam turbine, and your power never runs out again.""")
e("muster", "Writing recipes down", """For your storage to craft on its own, you have to teach it recipes. Put blank patterns into the &bpattern encoding terminal&r, click the &b+&r in JEI and then the arrow.
There are two kinds: &bcrafting&r for the crafting table and &bprocessing&r for machines. You switch between them at the top right.""")
e("cpu", "The brain", """Three parts craft for you:
The &bcrafting storage&r remembers the job. Place it on its own or build a solid box with others.
The &bpattern provider&r holds the patterns. The &bmolecular assembler&r next to it crafts them.""")
e("autocraft", "It crafts by itself", """Put a pattern into the provider, for example for iron gears. Find them in the terminal and click them with the &bmiddle mouse button&r. Enter an amount and start.
If something is missing, the list shows you exactly what. Anything it can craft itself, it crafts along the way.""", "Your storage crafted something for you")
e("muster_maschine", "Order from your machines", """Place a &bpattern provider&r directly against the assembly table. Write the pattern as &bprocessing&r, JEI fills it in.
The provider puts the ingredients in, and the machine hands the result back to it. You need no other cable.
&6Tip:&r Turn on &bblocking mode&r in the provider if several recipes share one machine. That way ingredients never mix.""", "The assembly table builds on order")
e("me_vorrat", "Always enough in stock", """The &bME requester&r watches your stock. Enter an item and an amount, for example 64 circuits. If your storage has fewer, it orders more.
Then motors, circuits and casings are always ready when the next tier calls.""")
# AE2 Teil 2
e("b_plan", "What suits you?", """Nothing here is required, but every piece saves you walking. A good order:
&6First&r the portable terminal and the large providers.
&6With tier 3&r fluids and power in the network.
&6With tier 4&r cells with millions of slots and the assembler matrix.
&6With tier 5&r the quantum computer.""", "Got it")
e("drahtlos", "A terminal for your pocket", """Place the &baccess point&r on your network and link the terminal in its menu. After that you hold storage, crafting and patterns in your hand.
&6Tip:&r Boosters in the access point raise the range. You can charge the terminal in the charger.""")
e("unendlich", "Signal everywhere", """This card goes into the access point and removes the range limit completely. You can place orders from the most distant island. It is expensive and only within reach at &6tier 5&r.""")
e("extended", "Larger providers", """36 patterns instead of 9 in one block. Add cards and it hands things out faster.
&6Tip:&r Click an old provider with the upgrade item and its patterns stay inside.""")
e("ex_laufwerk", "Larger drive", "Twenty cells instead of ten, and still only one channel.")
e("fluessig", "Acids in storage", """A fluid cell in the drive stores &bacids, brine, chlorine and gas&r next to your items. Blue cables on an ME interface fill and empty it.
Patterns can contain fluids as well. That lets you order circuits together with their hydrochloric acid.""")
e("ae_flux", "Power in storage", """With &bApplied Flux&r, power also lives in the drive. The flux accessor gives it to the machine next to it or takes it from a generator.
Wherever an ME cable runs anyway, you can skip the yellow one.""")
e("steinzelle", "Cobblestone forever", """This cell contains endless cobblestone. Put an export bus on your &bdrill rigs&r and the stone generator can retire.""")
e("p2p", "Tunnels for everything", """Two tunnels, linked with the &bmemory card&r, send something through a single ME cable to the other end. Click one with a bucket, a cable or redstone to change what it carries.""")
e("matrix", "Assembler matrix", """One large box replaces a whole wall of assemblers. Frame and glass on the outside, pattern, crafter and speed cores on the inside.
It counts as one device, needs one channel and works on many jobs at once.""")
e("mega", "Cells with millions", """When 256k is no longer enough, &bMEGA Cells&r carries on, up to 256 million. Its accumulation processor comes from the &6processor factory&r.
You will need this space for the cores of the World Machine.""")
e("mengenzelle", "One kind, no end", """This cell holds just &bone kind&r, but practically endless amounts of it. Great for cobblestone, iron and copper.""")
e("quanten", "Quantum processor", """The heart of &bAdvanced AE&r. The quantum alloy is made in the reaction chamber, JEI shows you how.
In the processor factory at &6tier 5&r the processor needs no press at all.""")
e("quantencomputer", "Quantum computer", """A crafting storage that takes any number of jobs &bat the same time&r. Build it as a solid box with the core inside.
Use it to order armor segments, great drives and mainframes in one go.""")
# 3
e("strom3", "Tier 3 power", """1,600 FE per tick. Upgrade the generator first, then the cables, then the assembly table.""", "A generator runs on tier 3")
e("rahmen", "Frame blocks", """Large plants stand inside a &6frame&r. The smallest is 5 x 5 blocks with four pillars, 28 blocks in total.
Every kind works: dark, light, brass and lamp, mixed as you like.""")
e("saeurewerk", "Acid plant", """Your first large plant. Place it in the middle of an open area. Floating cubes show where the frame goes.
Click &bbuild frame&r in the menu and the blocks place themselves from your inventory.
&6Cables&r may connect to any block of the lower edge. &6Finished goods&r come out of the brass blocks.""")
e("schwefel", "Sulfuric acid", """Sulfur and water go into the acid plant. Your resource machine fetches sulfur, tier 2 is enough.
You can scoop it from a tank with an empty bucket, normally it flows through &9blue cables&r.""")
e("saeurebad", "Acid bath", """It dissolves metal out of the ore and gives off a little &agas&r. The acid plant can do everything the acid bath does, just more at once.""")
e("elektrolyse", "Electrolyzer", """It splits salts with power. Water becomes gas, brine becomes chlorine and gas.""")
e("nickel", "Nickel", """The short way: crush, acid bath, furnace. The best way: crush, wash, &bmagnetic separator&r, acid bath, electrolyzer, furnace. It gives four times as much.
The chapter &eOre by Ore&r lists every chain step by step.""")
e("chrom", "Chromium", "Like nickel, but with the centrifuge instead of the magnet and without the electrolyzer.")
e("edelstahl", "Stainless steel", "Four steel, one chromium, one nickel. Click stainless steel in the industrial furnace, it has to be tier 3 for this.")
e("kunststoff", "Plastic", "Gas and coal go into the acid plant. The gas comes from the acid bath and the electrolyzer.")
e("salzsaeure", "Hydrochloric acid", """Three steps: the acid plant turns &bsalt and water&r into brine. The electrolyzer splits it into &bchlorine and gas&r. The acid plant combines both into hydrochloric acid.
You need it for tier 4 circuits and later for tungsten.""")
e("grossbrecher", "Grand crusher", """Eight ores at once, 32 and 128 with a larger frame. Your old crusher is one of its ingredients.
Connect it with a washing plant and a separation hall and you have your first big line.""")
e("waschanlage", "Washing plant", """The washing drum, but big. It needs a lot of water, so connect &bseveral wells&r to the lower edge with a blue cable.""")
e("trennhalle", "Separation hall", """Centrifuge and magnetic separator under one roof. It knows on its own what your ore needs. Tin and nickel may arrive through the same cable.""")
e("fluggurt", "Flight belt", """As long as it is in your inventory, &byou can fly&r like in creative mode. Double jump and off you go.
The assembly table makes it from tier 3 motors and circuits and eight stainless plates.""")
e("flux", "Power without cables", """From tier 3 on, the assembly table makes flux dust from redstone, obsidian and a circuit.
One plug on the generator, one point on each machine. Flux carries &bevery power tier&r.""")
e("stufe4", "Parts for tier 4", "Stainless steel, plastic, nickel wire and diamond. For the circuits, the assembly table needs hydrochloric acid in its tank.")
# 4
e("strom4", "Tier 4 power", "8,000 FE per tick. The wire drawer twists the cables for it from nickel, chromium and plastic.", "A generator runs on tier 4")
e("lichtbogen", "Arc furnace", "Titanium and tungsten do not melt in a normal furnace. On the side it does everything the industrial furnace does, many at once.")
e("prozessoren", "Processor factory", """No more inscribing. Gold, certus quartz or diamond plus silicon and redstone go in, the finished processor comes out.
It also makes fluix crystals and the processors of Extended AE and MEGA Cells.""")
e("schaltkreise", "Circuit factory", "It builds circuits straight from boards and ingots. Wires and the smaller circuits before them are no longer needed.")
e("platten", "Plate works", "Plates in bulk, from ingots or straight from dust. That saves you the furnace.")
e("drahtwerk", "Wire works", "The wire drawer, but big. Wires and all power cables, up to 128 recipes at once.")
e("montagehalle", "Assembly hall", """The assembly table, but big and with nine slots. It does everything the table does, just far more at once.
&cImportant:&r The large parts and cores of the World Machine &bonly fit in here&r. Build it before you reach tier 5.
&6Tip:&r Put a pattern provider on a brass block and you can order motors and casings straight from your storage.""")
e("titan", "Titanium", "Seven steps on the best way, four on the short one. The arc furnace finishes it.")
e("wolfram", "Tungsten", "This one takes hydrochloric instead of sulfuric acid. With eight steps you get six ingots out of one raw ore.")
e("hartmetall", "Hardmetal", "Tungsten, nickel and lots of coal go into the arc furnace. The best drill head is made of it.")
e("koenigswasser", "Aqua regia", "Three parts hydrochloric acid, one part sulfuric acid, in a tier 4 acid plant. It dissolves everything, even iridium.")
e("netherit", "Netherite", "From tier 4 on, ancient debris is on the list of your resource machine. You do not have to go to the Nether.")
e("rahmen7", "The frame grows", """The frame decides &bhow much at once&r, the tier decides &bhow fast&r.
One click in the menu places the 44 blocks. Until the new frame is complete, the plant keeps working in the old one.""", "A plant runs with the 7 x 7 frame")
e("stufe5", "Parts for tier 5", "Titanium, tungsten and hardmetal in one casing. This is the last tier.")
# 5
e("strom5", "Tier 5 power", "40,000 FE per tick from a single generator. You will still want several.", "A generator runs on tier 5")
e("iridium", "Iridium", "The rarest metal. Eight steps, aqua regia and a tier 5 arc furnace.")
e("plan", "The big plan", """The &6World Machine&r consists of the machine itself and &deight cores&r. Each core tests a different part of your factory.
All of them are made in the &bassembly hall at tier 5&r. Each contains the same three &6large parts&r: 16 armor segments, 8 great drives and 8 mainframes. On top come whole stacks of the material the core stands for.
&6How to tackle it:&r Have the large parts made in advance, ideally with an ME requester. Then start with the core whose material you already have in storage.
The &bcontrol room&r keeps count of what is still missing.""", "Got it")
e("panzer", "Armor segment", """A tier 5 casing wrapped in blocks of titanium, stainless steel and hardmetal, plus iridium plates. You need 128 of them for all eight cores.
&6Tip:&r Hardmetal is the bottleneck. Give it an arc furnace of its own.""")
e("antrieb", "Great drive", "Four tier 5 motors with titanium gears. Steel and copper go in by the block. You need 64 of them in total.")
e("rechner", "Mainframe", "Eight tier 5 circuits and sixteen of tier 4. Without a &bcircuit factory&r this takes forever, with one it runs on the side. You need 64 of them in total.")
for n, t, x in [
    ("furnace", "Ember core", "Plus 64 blocks each of steel, stainless steel, magma and coal. The industrial furnace melts magma from cobblestone and redstone once you pick it in the menu."),
    ("copper", "Conductor core", "Plus 64 blocks each of copper, tin, gold and bronze. All of it from tiers 1 and 2, just a lot of it. A good first core."),
    ("power", "Power core", "Plus 32 motors and 64 power cables of tier 5, and blocks of redstone and glowstone."),
    ("acid", "Acid core", "Plus 16 buckets of aqua regia, 64 plastic, 64 sulfur and 64 blocks each of chromium and nickel. Run a blue cable to the assembly hall."),
    ("circuit", "Logic core", "Plus 64 circuits each of tiers 4 and 5, silicon and quartz blocks. With the circuit factory this happens on the side."),
    ("titanium", "Titanium core", "Plus 64 titanium blocks, gears and wires each, and 64 blocks of stainless steel."),
    ("tungsten", "Tungsten core", "Plus 64 blocks each of tungsten and hardmetal, 64 tungsten wires and 16 diamond blocks."),
    ("iridium", "Iridium core", "The hardest one. Iridium as blocks, plates and wires, 64 each, plus 16 emerald blocks and 16 netherite.")]:
    e("kern_" + n, t, x)
e("weltmaschine", "The World Machine", """It is more than 20 blocks wide. Find a free spot next to your island and build a floor there first.
&6Tip:&r Lay the thickest power cables right away and put a large flux storage in between.""")
e("offen", "It is running", """Put in all eight cores, connect power and watch.
Then choose a material in the menu that you have made in a machine before. It creates it from power, 2,000 FE each and up to 64 per tick. &6You did it!&r""", "Start the World Machine")
e("rahmen9", "Full size", "128 recipes at once. It takes 60 frame blocks and a storage that can keep up.", "A plant runs on tier 5 with the 9 x 9 frame")
# danach
e("d_plan", "What now?", """Your World Machine makes any material. From now on you do not build because you have to, but because you can.
Its menu has a new entry right at the front: the &dworld shard&r. It costs &c100 million FE&r and goes into everything that follows here.
&6Tip:&r The World Machine stores two billion FE. Always keep it connected.""", "Got it")
e("d_splitter", "World shards", "Choose it in the menu of the World Machine. An item cable at the output brings it into your storage.")
e("d_chip", "World chip", """Click &ba machine or generator&r with the chip. Machines then work four times as fast, generators make four times as much power.
Each takes one chip. If you pick the machine up, the chip stays inside.
&6Tip:&r Start with your generators, then the next shards come sooner.""")
e("d_stern", "Star core", """A small star in its own case. It makes &6one million FE per tick&r and needs nothing for it, no water and no fuel.
The assembly hall builds it from 32 world shards.""")
e("d_stern2", "The brightest star", "A star takes a chip as well. Four million FE per tick from a single block.", "A star core runs with a world chip")
e("d_fabrik", "Everything at full throttle", "Eleven plants, eleven frames, eleven chips. It does not get more factory than this. Take a picture, you have earned it.", "Every large plant runs on tier 5 with 9 x 9 and a chip")
# Rohstoffe
e("r_wahl", "Which path suits you?", """&bDrill rig:&r the fastest, and exactly what you want. Needs cobblestone and a drill head per tier.
&6Scrapyard:&r needs only power. What comes out is already crushed. Throw surplus in and it runs twice as fast.
&9Brine basin:&r needs gravel and water. It takes longer, but skips several steps of the chain at once.
All three last until the end. In the menu you choose what they fetch, &bup to four things at once&r.""", "Got it")
e("r_bohr", "Drill rig", "Insert the drill head, add cobblestone, click up to four ores. It drills them in turn. The head does not wear out, and a better one also fetches everything the old one could.")
e("r_stein", "Endless cobblestone", "The stone generator feeds the drill rig. The crusher also turns it into gravel for the brine basin.")
e("r_kopf2", "Bronze drill head", "Unlocks gold, quartz, lapis, certus quartz, glowstone, diamond, sulfur and salt.")
e("r_kopf3", "Steel drill head", "Unlocks nickel, chromium, emerald and obsidian.")
e("r_kopf4", "Stainless drill head", "Unlocks titanium, tungsten and ancient debris.")
e("r_kopf5", "Hardmetal drill head", "The last one. It reaches all the way to iridium.")
e("r_schrott", "Scrapyard", "Put a chest with surplus next to it and connect it with an item cable. Cobblestone is all it takes.")
e("r_garten", "Plants from scrap", "The scrapyard also finds dirt, bone meal, sugar cane, kelp and cactus.", "Fetched sugar cane, kelp or cactus")
e("r_sole", "Brine basin", "With a well next to it and gravel from the crusher it runs on its own. Iron, copper and tin are already washed when they come out.")
e("r_viele", "Several at once", "Each resource machine fetches up to four things in turn. If you need a lot of one, give it a machine of its own.", "Three resource machines run side by side")
# Strom
e("s_wahl", "Where does your power come from?", """&6Steam turbine:&r burns wood, coal and anything that burns in a furnace. Needs water. Better turbines get more out of every piece.
&aGas engine:&r makes gas from plants. Later it also takes the gas that the acid bath and electrolyzer give off.
&cHeat recovery:&r needs nothing at all except running furnaces within two blocks.
On every tier all three make the same amount. You can mix them.""", "Got it")
e("s_holz", "Turbine with a tree farm", "Crouch next to saplings and they grow much faster.", "The turbine runs on wood or charcoal")
e("s_gas", "Gas engine", "Saplings, wheat, pumpkins, kelp: whatever goes into a composter goes in here.")
e("s_gas2", "Gas from the factory", "Connect an acid bath to the engine with a blue cable. What would be left over becomes power.", "The engine runs on gas from a machine")
e("s_waerme", "Heat recovery", "The more furnaces work around it, the more power it makes. It gives back more than the industrial furnaces use. Without work for the furnaces it stops.")
e("s_waerme2", "Hot as an arc", "An arc furnace in a large frame fully heats a tier 5 heat recovery unit.", "A heat recovery unit stands next to an arc furnace")
e("s_speicher", "Big storage", "The World Machine wants 20 billion FE. A large storage starts collecting early.")
# Erze
e("e_regel", "How chains work", """Every metal has a &7short way&r and a &6best way&r. The short one is enough to get started. The best one needs more machines and gives much more.
You can switch at any time, the first machines stay the same.""", "Got it")
W = {"brechen": "crush", "Ofen": "furnace", "waschen": "wash", "Zentrifuge": "centrifuge", "Säurebad": "acid bath", "Magnet": "magnet", "Elektrolyse": "electrolyzer", "Lichtbogenofen": "arc furnace"}


def ketten(liste):
    namen = {"iron": "Iron, copper and tin", "gold": "Gold", "nickel": "Nickel", "chromium": "Chromium", "titanium": "Titanium", "tungsten": "Tungsten", "iridium": "Iridium"}
    saeure = {"tungsten": "hydrochloric acid", "iridium": "aqua regia", "nickel": "sulfuric acid", "titanium": "sulfuric acid", "chromium": "sulfuric acid"}
    for name, _, _, kurz, lang, k, l, _ in liste:
        ende = f"\nThe acid bath takes &b{saeure[name]}&r." if name in saeure else ""
        e("e_" + name, namen[name], f"&7Short, {len(kurz)} steps:&r {', '.join(W[x] for x in kurz)}. 1 becomes {k}.\n&6Best way, {len(lang)} steps:&r {', '.join(W[x] for x in lang)}. 1 becomes {l}.{ende}",
          f"The best way is running, {len(lang)} steps")


# Anlagen
e("g_plan", "How a plant grows", """Every large plant stands in the middle of its frame. &b5 x 5&r does 8 at once, &b7 x 7&r does 32, &b9 x 9&r does 128. Power use grows with it.
Leave space all around. The pillars get 3, 5 and 7 blocks high.""", "Got it")
e("g_kabel", "Cables on a plant", """All three cables may connect to &bany block of the lower edge&r. Ingredients go in anywhere, finished goods come out at the &6brass blocks&r.
One shared item cable is enough for all ingredients.""", "A plant is supplied automatically")
e("g_halle", "Electrolysis hall", "Salts and brine in large amounts. Chlorine and gas end up in two separate tanks.")
e("g_linie", "A whole line", "It turns a chest of raw nickel into a chest of dust within minutes.", "Grand crusher, acid plant and electrolysis hall work together")
e("g_ae", "Order instead of build", """A &bpattern provider&r on the lower edge sends the ingredients in, and if it stands on a &6brass block&r it takes the finished goods back too.
That is how you order 1,000 processors and go to sleep.""", "AE2 places orders with a plant")
e("g_kabel5", "Thick lines", "Four rings. At 9 x 9 blocks the cable would otherwise become the bottleneck.")
# Werkzeug
e("l_ei", "A copper egg", """This egg hatches the only tool you will ever need: pickaxe, axe, shovel, hoe and sword in one. It never breaks.
Put &beight copper ingots&r around a piece of coal or charcoal.
&6Tip:&r It pays off at the very start, right after your first furnace.""")
e("l_schlupf", "It looked at me", """Place the egg &bright next to something hot&r: a burning campfire, lava or a furnace that is running. After 90 seconds your tool hatches.
If it does not wobble, it is too cold.""", "Hatch the egg")
e("l_fressen", "The food pouch", """Every block costs one food. &bSneak and right-click the air&r to open its menu. Click a metal at the bottom and it moves into the &6food pouch&r. The tool eats from it on its own, the cheapest first.
When hungry it only works slowly, but it never breaks.
&6Tip:&r Copper and tin are plenty to begin with. The better the metal, the longer it lasts.""", "Feed your tool")
e("l_wahl", "A mind of its own", """On every stage you choose one of three abilities in the menu. To begin with:
&6Glowing Heart&r places lights. &6Long Tongue&r puts what you mine into your inventory, so nothing falls off the island. &6Fidgety&r digs faster.
You can relearn at any time for just four ingots.""", "Choose the first ability")
e("l_lernen", "It watches you", """What you do often, it soon does better. After 150 stones it digs three by three, after 60 logs it fells whole trees.
While you &bsneak&r it always takes just one block. You can turn off every talent in the menu.""", "It has learned something")
e("l_erz", "Good nose", """There is no ore on a sky island, but your tool smells it in &bcobblestone&r. While mining, crumbs sometimes fall out, just like with the chisel.
Every find trains the talent. At first it finds something in 8 of 100 stones, fully trained in 35 of 100.""", "Learn the ore talent")
e("l_stufe2", "Youngling", """When the bar is full, click &bGrow&r. It eats &632 bronze&r for that.
Now it may have a second ability: &6Ember Belly&r smelts while mining, ore crumbs too. &6Gentle Bite&r takes blocks out whole. &6Lucky Bite&r brings more loot.""", "Let it grow to stage 2")
e("l_ableger", "Offspring", """From stage 2 on, an &boffshoot&r grows on the handle. Pick it in the menu and decide what it becomes:
&6Nibbling Offshoot:&r mines what is in front of it. &6Placing Offshoot:&r places blocks. &6Tapping Offshoot:&r clicks with any item.
They need neither power nor food.""", "Pick an offshoot")
e("l_knabber", "Cobblestone on its own", """Place it with its back to a chest and its face to the spot where &bwater and lava&r meet. It mines and puts everything into the chest.
In front of a field it harvests ripe plants and replants them.""", "Set up a Nibbling Offshoot")
e("l_tipp", "A third finger", """It left- or right-clicks with whatever is in the chest behind it. With the &bchisel&r, facing a Placing Offshoot full of cobblestone, it knocks out ore crumbs for you without any power.""", "Set up a Tapping Offshoot")
e("l_stufe3", "Glutton", """This time it wants &616 steel&r. Good abilities for this stage:
&6Way Home&r sends everything you mine straight to a chest or your ME network. &6Great Leap&r throws you forward and removes fall damage.
&7Ore Sight shows ore veins, and the island has none.&r""", "Let it grow to stage 3")
e("l_heimweg", "Straight home", """Choose the ability &6Way Home&r. Then sneak and right-click a &bchest or ME interface&r. Everything you mine lands there at once.""", "Send what you mine to your storage")
e("l_stufe4", "Bigmouth", """&616 stainless steel&r, and its areas and speed get really big. &6Blink&r takes you up to 24 blocks to where you are looking. On an island in the sky that is worth gold.""", "Let it grow to stage 4")
e("l_stufe5", "Star Eater", """&616 hardmetal&r for the last stage. With the &6Star Heart&r it never gets hungry again. &6Double Helping&r also doubles the crumbs from cobblestone.""", "Let it grow all the way")
e("l_meister", "Master of its trade", "The third level of a talent takes a lot of practice and a tool of stage 4 or higher. For stone it is 8,000 blocks, with large areas that goes faster than it sounds.", "Fully learn one talent")
# Zuhause
e("z_start", "Make it cosy", "Nothing here is required. Pick what you like.", "Got it")
e("z_pflanzen", "Other trees", """An oak sapling and one ingredient make another kind: bone meal gives birch, coal spruce, sand acacia, redstone cherry.
It works with seeds too: an apple gives carrots, dirt gives potatoes. JEI shows them all.""", "Bred a new sapling")
e("z_tiere", "Calling animals", "A bronze gear in the middle, eight pieces of food around it: wheat calls a cow, seeds a chicken, a carrot a pig. JEI shows all ten.", "Called an animal")
e("z_rucksack", "Backpack", "Fits on your back and grows with you.")
e("z_kisten", "Better chests", "You can upgrade them without emptying them.")
e("z_schublade", "Drawers", "Good for things you have very many of. AE2 can read the controller directly.")
e("z_gadgets", "Build faster", "Builds whole walls with one click.")
e("z_verstecken", "Tidied up", "Sneak and right-click a block to put the cable inside it. With the cable wrench in hand you see it again.", "Hid a cable in a wall")
e("z_deko", "A factory with style", """Conveyor belts, smoking chimneys, hall windows, gratings, hazard stripes and steel girders. All of it just for looks and cheap in large amounts.
&6Tip:&r Stacked chimneys only smoke at the top.""")
e("z_kochen", "Cooking", "Good food keeps you full longer than bread.")
e("z_raum", "Room in a room", "A small cube with a big room inside. Five sizes, great for noisy factories.")
e("z_waystone", "Waystones", "Jump back and forth between your islands.")
e("z_meissel", "Carving patterns", "The copper chisel turns any stone into many patterns. Only the other chisel knocks out ore.")
e("z_zeit", "Time in a bottle", "It collects time while you carry it. Click a machine and it runs faster.")
