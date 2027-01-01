// Für jede Kombination aus Rohstoff- und Strom-Weg eine Trophäe. Modelle und Bilder baut werkzeuge/trophaeen.py.
StartupEvents.registry('block', event => {
  const wege = global.himmelszuchtWege
  wege.filter(weg => weg.art == 'rohstoff').forEach(roh => wege.filter(weg => weg.art == 'strom').forEach(strom => {
    event.create(`himmelszucht:trophaee_${roh.name}_${strom.name}`, 'cardinal')
      .soundType('amethyst').hardness(1).resistance(1200).requiresTool(false).lightLevel(9)
      .notSolid().box(2, 0, 2, 14, 18, 14)
      .item(item => item.rarity('epic').maxStackSize(1).tooltip(
        Text.translatable('tooltip.himmelszucht.trophaee', Text.translatable(`weg.himmelszucht.${roh.name}`), Text.translatable(`weg.himmelszucht.${strom.name}`))))
  }))
})
