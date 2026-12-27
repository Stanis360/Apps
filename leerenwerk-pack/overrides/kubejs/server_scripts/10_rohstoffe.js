// Rohstoffe, die es auf einer Insel im Nichts sonst nicht gäbe.
// Leitlinie: Aus Bruchstein, einem Baum und einem Beet lässt sich in den ersten zwei Stunden alles
// für Beton, Glas und Essen machen. Was danach kommt, liefern die Maschinen aus Leerenwerk.
const FARBEN = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
  'purple', 'blue', 'brown', 'green', 'red', 'black']

ServerEvents.recipes(event => {
  const mische = (name, ergebnis, zutaten) => event.shapeless(ergebnis, zutaten).id('leerenwerkpack:' + name)

  // Bruchstein -> Kies -> Sand, an der Werkbank oder der Steinsäge und ohne Verlust.
  event.shaped('4x minecraft:gravel', ['CC', 'CC'], { C: 'minecraft:cobblestone' }).id('leerenwerkpack:kies')
  event.shaped('4x minecraft:sand', ['CC', 'CC'], { C: 'minecraft:gravel' }).id('leerenwerkpack:sand')
  event.stonecutting('minecraft:gravel', 'minecraft:cobblestone').id('leerenwerkpack:kies_steinsaege')
  event.stonecutting('minecraft:sand', 'minecraft:gravel').id('leerenwerkpack:sand_steinsaege')
  mische('feuerstein', 'minecraft:flint', ['minecraft:gravel', 'minecraft:gravel', 'minecraft:gravel'])

  // Lehm und Erde. Der Wassereimer bleibt übrig.
  event.shaped('8x minecraft:clay', ['SES', 'EWE', 'SES'], { S: 'minecraft:sand', E: 'minecraft:dirt', W: 'minecraft:water_bucket' })
    .id('leerenwerkpack:lehm')
  event.shaped('4x minecraft:dirt', ['KBK', 'BBB', 'KBK'], { K: 'minecraft:gravel', B: '#minecraft:leaves' }).id('leerenwerkpack:erde')
  mische('gras', 'minecraft:grass_block', ['minecraft:dirt', 'minecraft:short_grass', 'minecraft:bone_meal'])
  mische('tropfstein', '2x minecraft:pointed_dripstone', ['minecraft:cobblestone', 'minecraft:clay_ball', 'minecraft:bone_meal'])

  // Beton härtet auch in der Werkbank aus, sonst müsste jeder Block einzeln ins Wasser.
  FARBEN.forEach(farbe => {
    event.shaped(`8x minecraft:${farbe}_concrete`, ['PPP', 'PWP', 'PPP'], {
      P: `minecraft:${farbe}_concrete_powder`, W: 'minecraft:water_bucket'
    }).id('leerenwerkpack:beton_' + farbe)
  })

  // Leder ohne Kühe, für Rucksäcke und Bücher.
  event.smoking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 200).id('leerenwerkpack:leder_raeuchern')
  event.campfireCooking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 600).id('leerenwerkpack:leder_lagerfeuer')

  // Rettungsanker: Wer sein Starteisen verbaut hat, schmilzt es Krümel für Krümel aus Kies.
  event.smelting('minecraft:iron_nugget', 'minecraft:gravel', 0.05, 200).id('leerenwerkpack:eisenkruemel')

  // Flux-Staub ohne Bedrock.
  event.shaped('8x fluxnetworks:flux_dust', ['RRR', 'ROR', 'RRR'], {
    R: '#c:dusts/redstone',
    O: 'minecraft:obsidian'
  }).id('leerenwerkpack:flux_staub')
})
