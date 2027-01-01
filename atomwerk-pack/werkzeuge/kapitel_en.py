"""Das Questbuch auf Englisch. Ein Eintrag je Quest aus kapitel.py: e(name, Titel, Text, Text der Haken und Fortschritte ...)."""
EN = {}


def e(name, title, text, *tasks):
    EN[name] = (title, text, list(tasks))


GRUPPEN_EN = {"Der Weg der Atome": "The Path of Atoms", "Freiwillig": "Optional"}
KAPITEL_EN = {}

# The Beginning
KAPITEL_EN['k1_anfang'] = ('The Beginning', 'From cobblestone to your first ring')
e('willkommen', 'Welcome', """You have a small island, a stone generator and the remains of an old lab. That is all you need.
&bCobblestone is made of atoms&r, and almost everything is in there: iron, copper, aluminium, carbon, osmium. You split it, let the atoms run in a circle and catch what you need.
None of this is luck. One stone &aalways gives the same atoms&r.""", 'Got it')
e('buch', 'How this book helps', """&6Click an item&r in a task and JEI shows its recipe. Over any item in your inventory, &bR&r shows the recipe and &bU&r shows what it is good for. This also works with the coloured &belements&r.
Below each quest you see &awhat comes next&r. &eSquares&r are the main path, hexagons are big goals, small circles are optional.
Look at a machine and the top of the screen tells you &bwhether it runs and what it is missing&r.""", 'Got it')
e('stein', 'Cobblestone', """Craft a wooden pickaxe and mine the cobblestone &bbetween water and lava&r. It grows back right away, as often as you like.
&6Tip:&r Stand next to your saplings and &bcrouch a few times&r. They grow much faster.""")
e('bett', 'Quiet nights', """There is a bed in the starter chest. Sleep every night and &cno phantoms&r will come. They only show up after three days without sleep.
If you need more wool: &bfour plants&r make one block at the crafting table. Saplings, seeds, flowers, wheat and sugar cane all work, mixed too.""")
e('hand', 'The Hand Splitter', """It is in your starter chest. Place it and click it with an &bempty hand&r to pick the element. Crouch to go backwards.
Then hold &bcobblestone and keep the right mouse button pressed&r. Each turn takes one stone, and four stones give you one ingot.
No power and no furnace needed.""")
e('metalle', 'First metals', """Set the hand splitter to &6Fe&r for iron, &6Cu&r for copper and &6C&r for coal.
&6Tip:&r Eight copper and one coal make the egg for the &dLiving Tool&r, a pickaxe that never breaks. It has its own chapter.""")
e('leicht', 'Aluminium, osmium and sand', """&6Al&r gives aluminium for tubes and catchers, &6Os&r gives osmium for Mekanism, and &6Si&r gives sand. Two stones make one sand, and a furnace turns it into glass.""")
e('strom', 'First power', """The &6heat generator&r burns anything a furnace burns. It also runs on lava. Make coal for it in the hand splitter, eight pieces are enough to start.
Later you put it &bright below a catcher for coal&r. Then it feeds itself, and cables carry the power on.""")
e('spalter', 'The Atom Splitter', """It takes cobblestone and pushes the atoms out on the side with the &3turquoise ring&r. That is the right side when you stand in front of it. They come back on the side with the &6orange ring&r.
Your hand splitter becomes its heart. Build a second one if you still need it, it only costs wood and stone.""")
e('ring', 'The Ring', """Start the tubes &bon the right of the splitter, go around once and back in on the left&r. A simple rectangle is fine.
Each tube holds 1000 atoms. &bEight parts&r are enough for cobblestone, 16 leave room for later.
&6Tip:&r Do two tubes touch that should not? &bCrouch and click with an empty hand&r to close or open the connection.""")
e('faenger', 'The first catcher', """A catcher sits &bin the line&r, just like a tube. Put a &bchest below it&r and pick &6Fe&r in its menu. From now on iron drops into the chest, ready as ingots.
It needs no power.""")
e('ruecklauf', 'Why nothing is lost', """When the ring is full, the splitter takes back on the left what &bnobody is catching right now&r and splits it again. The rest turns into iron, copper and everything else once more.
So you need no trash can, and the line never clogs as long as the circle is &bclosed&r. If it is open, the splitter tells you.
&6Tip:&r The splitter menu shows every atom in the ring. Those outlined in turquoise are being caught, the others return.""", 'Got it')
e('mehr', 'One ring for everything', """For each resource, set &bone more catcher into the same ring&r: copper, aluminium, osmium, tin and coal. You need no other machines for that.
Under &bStop at&r you set how much should be in the chest. Once there is enough, the catcher pauses and the others get more.""")
e('fuege', 'The Fusing Chamber', """Some things are not elements but &bcompounds&r. The fusing chamber sits in the ring like a catcher, takes several elements at once and builds redstone, quartz, clay, obsidian and much more.
It needs power and outputs downwards.""")
e('redstone', 'Redstone and quartz', """Two fusing chambers, one for &credstone&r and one for &fquartz&r. That completes your basic supply and opens all the big mods.
Carry on in the chapters &eBetter Stones&r, &ePower&r and &eThe Digital Storage&r.""")
e('stein_auto', 'Stones by themselves', """The splitter accepts rock from &bevery side&r, also from a hopper. Two easy ways:
&6Stone generator:&r The block from Cobblegen Galore needs water and lava on two opposite sides. It pushes the cobblestone upwards. &bPut the splitter right on top&r, that is all you need.
&6Nibbler offshoot:&r Your Living Tool gets offspring that mine for you.""", 'The splitter gets cobblestone without me')
e('schnell', 'Accelerators', """Splitter and fusing chamber take up to &beight accelerators&r. Each one adds one full base speed and uses as much more power.
&6Tip:&r Put them into the splitter first. Every catcher benefits.""")

# Better Stones
KAPITEL_EN['k2_steine'] = ('Better Stones', 'With Mekanism every stone holds more')
e('m_plan', 'One line for every resource', """If you prepare the rock, &beach piece yields more atoms&r, and more of everything at once:
&7Cobblestone&r 1000, &7gravel&r 1600, &6rock concentrate&r 2600, &9pure concentrate&r 4200, &3crystal concentrate&r 7000.
Each step also brings &anew elements&r. So you build just one line in front of the splitter, not one per resource.""", 'Got it')
e('infuser', 'The Metallurgic Infuser', """The &6metallurgic infuser&r combines metal with redstone or coal. It only needs iron, furnaces, redstone and osmium.
In its menu the additive goes into the slot on the far left, the metal into the middle.""")
e('stahl', 'Steel and circuits', """&6Steel:&r Run iron through the infuser with coal twice, then smelt the dust.
&6Circuit:&r Osmium with redstone.
&6Alloy:&r Copper with redstone.
Almost every Mekanism machine is made of these three parts.""")
e('lava', 'Lava from cobblestone', """&bSix cobblestone, two coal and an empty bucket&r make a bucket of lava at the crafting table. The crusher needs two, and you get the empty buckets back.
&6By itself:&r The fusing chamber also builds full lava buckets straight from the ring, including the iron for the bucket.
&7Lava is no good as fuel: a bucket heats only as much as two coal.&r""")
e('kies', 'Crusher and gravel', """The &6crusher&r turns cobblestone into gravel. Put the gravel into the splitter for 60 percent more atoms and your first &esulfur&r and &6phosphorus&r.
&6Tip:&r In the side settings you choose where items go in and out, and you can turn on auto eject. Then the machines hand everything on by themselves.""")
e('konzentrat', 'Rock concentrate', """A second crusher turns gravel into sand, and the &6enrichment chamber&r turns sand into &6rock concentrate&r.
It contains &egold&r and lead. Add a gold catcher to the ring right away.""")
e('rein', 'Pure concentrate', """The &9purification chamber&r washes the concentrate with oxygen. To begin with, put &bflint&r into its extra slot and it makes the oxygen itself. One flint lasts for two pieces, and the enrichment chamber makes it from gravel. Later an electrolytic separator supplies it from water.
New inside: &auranium&r and &eyellorium&r, the fuel for your reactor.""")
e('diamant', 'Diamonds from coal', """A diamond is nothing but carbon, just a lot of it. The fusing chamber presses &b2500 C atoms&r into one gem. That equals ten coal.""")
e('luft', 'Air Collector', """Stone holds no nitrogen and no hydrogen. The air collector takes both &bfrom the air&r.
Place it anywhere on the ring. It only adds something when a fusing chamber needs it.""")
e('sole', 'Brine Pump', """It stands &bdirectly on a water block&r and takes out sodium, chlorine, lithium, fluorine and hydrogen. The water never runs out.""")
e('kristall', 'Crystal concentrate', """The last step. The &3chemical injection chamber&r treats the pure concentrate with hydrogen chloride. Put &bsalt&r into its extra slot, one per piece. The fusing chamber makes salt from sodium and chlorine, both supplied by the brine pump.
&b7000 atoms from each piece&r, seven times as many as at the start. Build enough tubes, the ring needs at least seven parts.""")
e('stoffe', 'Without a single fight', """String, leather, bones, gunpowder, slime: living things are made of the same atoms as everything else. The fusing chamber builds &bwhat others have to fight for&r.""")
e('enden', 'Ender pearls and blaze rods', """These come from the ring too. The pearl needs chlorine from the brine pump and phosphorus from gravel, the rod needs sulfur.
Together they become eyes of ender, which you need for &dFlux Networks&r.""")

# Power
KAPITEL_EN['k3_strom'] = ('Power', 'Flux Networks and your own reactor')
e('s_plan', 'How much power?', """The splitter uses 30 FE per tick, a fusing chamber 20, more with accelerators. Catchers and anything switched off use nothing.
&aOne heat generator below a catcher for coal&r powers everything at first: one coal gives about 27,000 FE.
Then come &bwind generators&r, and your goal is the &eExtreme Reactor&r. Mekanism's reactors exist too, but nothing requires them.""", 'Got it')
e('s_kabel', 'Cables to start with', """Steel, redstone, steel makes eight &6universal cables&r. They carry the power until Flux Networks takes over.""")
e('s_wind', 'Wind generators', """The higher they stand, the more power they make, and they never need fuel. Ideal on an island in the sky.""")
e('s_staub', 'Flux dust', """Seven redstone, one obsidian and an &6advanced control circuit&r make 16 flux dust. The fusing chamber builds obsidian.""")
e('s_flux', 'Power without cables', """&6Controller:&r right-click it, then create a network and select it.
&aPlug:&r goes on your generators and feeds in.
&cPoint:&r goes on your machines and gives out.
Select the same network in each. From now on power is everywhere, without cables.""")
e('r_brennstoff', 'Yellorium and graphite', """You catch &eyellorium&r from the ring as soon as &9pure concentrate&r goes in. &7Graphite&r is simply coal from a furnace.""")
e('r_klein', 'The smallest reactor', """A cube, &bthree by three by three&r. One fuel rod goes in the centre, the control rod right above it in the ceiling.
All edges are casing, and so is the middle of the floor. In the middles of the four sides place the controller, power tap, access port and one redstone port.
Right-click the controller to switch it on. Fuel goes into the access port.""")
e('r_an', 'Does it have to run all the time?', """No. &bSwitched off it uses nothing.&r You can stop it at the controller at any time, and it cannot explode.
To automate that, use two &credstone ports&r: one reports how full the energy buffer is, the other switches the reactor on and off with it. Put the second one into the floor instead of the casing.""", 'Got it')
e('r_cyanit', 'The leftovers are fuel too', """Spent yellorium becomes &bcyanite&r. The &6reprocessor&r turns two cyanite and some water into one &9blutonium&r ingot, which is fuel again.
The fusing chamber supplies emerald and prismarine for the build.""")

# The Digital Storage
KAPITEL_EN['k4_lager'] = ('The Digital Storage', 'AE2 as soon as redstone runs')
e('a_plan', 'What is it for?', """&bApplied Energistics 2&r shows everything you own in one place and crafts at the push of a button. Your ring works with it: if a catcher stands on an &bME interface&r, everything goes straight into storage.
&6Tip:&r Hold &bG&r over an AE2 item to open its own guide.""", 'Got it')
e('a_certus', 'Certus, silicon and sky stone', """&bSilicon&r comes from a catcher, the fusing chamber builds the rest. No need to search for meteorites.""")
e('a_fluix', 'Fluix crystals', """Charge certus quartz in the &6charger&r. Then throw &bcharged certus, redstone and nether quartz&r into water together, one of each. Whole stacks work too.""")
e('a_pressen', 'Four presses', """At the crafting table: iron in the corners, sky stone between them, and in the middle what the press works with. &6Gold&r for logic, &bcertus quartz&r for calculation, &3diamond&r for engineering, &7silicon&r for silicon.""")
e('a_proz', 'Processors', """&61.&r In the inscriber: press on top, material in the middle. That makes a plate.
&62.&r Plate on top, silicon plate at the bottom, redstone in the middle.
&6Tip:&r Build five. Four keep one press each, the fifth puts everything together.""")
e('a_netz', 'Your storage is alive', """Connect everything with &bglass cable&r. The energy acceptor gets power, the cell goes into the drive, and the crafting terminal shows your storage.
&6Tip:&r The &b+&r in JEI places any recipe into the terminal for you.""")
e('a_ring', 'The ring fills your storage', """Replace the chests below the catchers with &bME interfaces&r. &bStop at&r then counts what is in the whole storage.
Set 4096 everywhere, for example. The ring then always makes what is missing and rests once everything is there.""")
e('a_controller', 'Controller and channels', """Without a controller only &beight devices&r work. With it, each of its six sides carries 32 channels, a normal cable eight of them and a dense one all 32.""")
e('a_bauen', 'It builds itself', """Write recipes at the &bpattern terminal&r and put them into the &bpattern provider&r. The assembler next to it crafts them, the crafting storage remembers the job.
Find the item in the terminal and click it with the &bmiddle mouse button&r.""")
e('a_gase', 'Gases in storage', """With &6Applied Mekanistics&r oxygen, hydrogen chloride and all other Mekanism chemicals live in your ME network too.""")
e('a_requester', 'Always enough', """The &bME Requester&r keeps your stock of crafted items. Enter an item and an amount, and it orders more when there is less.""")
e('weiter', 'On to the core', """Ring, reactor and storage are running. From here on it is all about &dthe big goal&r: collect every element and use them to ignite &dyour own Big Bang&r.
The next chapter is called &bThe Core&r.""", 'Got it')

# The Core
KAPITEL_EN['k5_kern'] = ('The Core', 'Control centre, periodic table and your own Big Bang')
e('c_leitstand', 'The control centre', """A desk that knows &ball your atom machines&r, without any cables. Whatever has stopped moves to the top, with the reason next to it.
Switch machines on and off or set their stock limit without walking there. Click a row and &bthe machine glows through every wall&r.""")
e('c_wand', 'The big status wall', """Seven blocks wide, four high, from a single item. It shows what is in the ring and who needs something right now.
Right-click it to open the same menu as the desk.""")
e('t_tafel', 'The periodic table', """Another whole wall, &b18 wide and 10 high&r. Its heart sits at the bottom centre: connect an &batom tube&r from your ring there, from behind or below.
The table takes 1000 atoms of every element once, then the field glows &aforever&r. You may break and move it, nothing is lost.""")
e('t_erstes', 'It glows', """Every element gives you and your machines a &asmall permanent bonus&r: more hearts, faster machines, less power, longer reach.
Right-click the table to see what each field does and where the element comes from.""", 'Light up the first element')
e('t_zehn', 'Ten elements', """Cobblestone alone gives you nine. &bGravel&r adds sulfur and phosphorus, the &bair collector&r adds nitrogen and hydrogen.""", 'Light up ten elements')
e('t_ring', 'Everything in the ring', """&6Gold&r and &8lead&r come with the concentrate, &auranium&r and &eyellorium&r with the pure concentrate. The &bbrine pump&r takes chlorine, sodium, lithium and fluorine from water.
The dark fields that remain are found in no rock in the world. You have to &dmake them yourself&r.""", 'Light up all 21 elements from the ring')
e('k_schmiede', 'The Core Forge', """It fuses atomic nuclei. The rule is simple: &batomic numbers add up.&r Aluminium is 13, fluorine is 9, together that is 22, and that is titanium.
It sits on the ring like a fusing chamber and outputs downwards. It needs &c400 FE per tick&r, more with accelerators.""")
e('k_leicht', 'The light ones', """Helium is hydrogen twice, neon is fluorine and hydrogen, magnesium is carbon twice.
Use the &bsample on the table&r and its field lights up. A hopper or an ME export bus on the heart of the table does it for you.""")
e('k_metalle', 'The metals', """Nickel, zinc, silver, tungsten. JEI lists the formulas under &dFusing Nuclei&r.
&6Tip:&r &bStop at 1&r in the core forge is enough for the table.""")
e('k_schwer', 'The heavy ones', """Osmium and one hydrogen make iridium, two make platinum. Uranium and two hydrogen make &aplutonium&r.
Do not worry: nothing here is radioactive.""")
e('t_voll', 'All 41', """The whole wall glows. Your machines now run &a40 percent faster&r and need a quarter less power.
And you know what the world is made of. Time to build a new one.""", 'Light up the whole periodic table')
e('u_magnet', 'Forty supermagnets', """&bNeodymium&r is tin, fluorine and hydrogen. Add steel, refined obsidian and elite circuits from Mekanism. One recipe gives four magnets.""")
e('u_kern', 'The Big Bang Core', """Find a free spot, &b13 by 13 blocks&r, and put the core in the middle. Small lights show where the magnets belong.
Use the magnets on the core and they &bplace themselves&r. Mind this: tube and cable have to pass below or above the circle.""")
e('u_laden', 'Everything there is', """The core needs &b10,000 atoms of each of the 21 ring elements&r, &done sample of each of the other 20&r and &cone billion FE&r (1G in the menu).
It draws the atoms through an atom tube. A flux point is the best way to power it. Right-click the core to see what is missing.""", 'Core is connected to ring and power')
e('u_knall', 'Let there be light', """All green? Then press &eIgnite&r and take a few steps back. Nothing will break.""", 'Ignite the Big Bang')
e('u_danach', 'What now?', """Your universe gives you &aevery element your ring needs, without end&r, and &cup to 2 million FE per tick&r on each side.
Connect a second ring and build whatever you like: a city, the biggest reactor, a bottomless storage. Thanks for playing.""", 'Got it')

# The Living Tool
KAPITEL_EN['f1_werkzeug'] = ('The Living Tool', 'A pickaxe that eats, learns and grows')
e('l_ei', 'A copper egg', """Eight copper ingots around one piece of coal. Put the egg &bright next to something hot&r: a campfire, lava or a running furnace. Your tool hatches after 90 seconds.
It is a pickaxe, axe, shovel, hoe and sword in one and never breaks.""", 'Hatch the egg')
e('l_fressen', 'The food pouch', """&bCrouch and right-click into the air&r to open its menu. Click a metal at the bottom to move it into the pouch. It eats from there by itself, the cheapest first.
&6Tip:&r Copper and tin from the ring are plenty.""", 'Feed your tool')
e('l_lernen', 'It watches you', """What you do often, it soon does better. After 150 stones it digs three by three, after 60 logs it fells whole trees. While crouching it stays with one block.""", 'It learned something')
e('l_stufe2', 'Nipper', """When the bar is full, click &bGrow&r. It eats &6bronze&r for that. The infuser makes it from copper and tin dust.
From now on an &boffshoot&r grows on its handle: little helpers that mine, place or click without power.""", 'Let it grow to stage 2')
e('l_stufe3', 'Glutton', """This time it wants &7steel&r. The ability &6Way Home&r sends everything you mine straight into a chest or your ME network.""", 'Let it grow to stage 3')

# Your Island
KAPITEL_EN['f2_insel'] = ('Your Island', 'Buildings, wings and everything that makes life easier')
e('z_start', 'Make it nice', """Nothing here is required. Pick what you like.""", 'Got it')
e('z_schloss', 'Ready-made buildings', """The &bblueprint&r puts up whole buildings for you: factory halls, clean rooms, bridges, islands. Right-click opens the list, you see the building as a preview first and then place it.""")
e('z_fluegel', 'Sky Wings', """Iron, copper, redstone and a piece of cloth. Put them on and jump off the island.
Upgrade them with iron, osmium, refined obsidian and finally netherite.""")
e('z_fackel', 'No more monsters', """The &6mega torch&r keeps monsters away from a large area. You need gold, diamonds, wood and torches.""")
e('z_laser', 'Laser IO', """Instead of pipes you connect small nodes with &claser beams&r. Click two nodes one after the other with the laser wrench.
Each node takes cards: one pulls out (extract), the other puts in (insert). Good for the way from crusher to splitter until AE2 takes over.""")
e('z_kisten', 'Better chests', """Can be upgraded without emptying them. They work below a catcher too.""")
e('z_rucksack', 'Backpack', """Sits on your back and grows with you.""")
e('z_pylon', 'Pylons', """The harvester pylon harvests and replants a large area. Other pylons give you lasting potion effects or keep visitors away.""")
e('z_pflanzen', 'Other trees', """An oak sapling plus one ingredient becomes another kind: bone meal makes birch, coal spruce, sand acacia, redstone cherry. JEI shows them all.""", 'Bred a new sapling')
e('z_tiere', 'Calling animals', """One bronze ingot in the middle, food eight times around it: wheat calls a cow, seeds a chicken, a carrot a pig.""", 'Called an animal')
e('z_waystone', 'Waystones', """Jump back and forth between your islands.""")
e('z_raum', 'A room in a room', """A small cube with a large room inside. Five sizes, good for noisy factories.""")
e('z_zeit', 'Time in a bottle', """It collects time while you carry it. Click a machine and it runs faster.""")
