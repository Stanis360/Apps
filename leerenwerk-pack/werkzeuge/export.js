// Nur zum Prüfen: PRUEFSKRIPTE=.../werkzeuge/export.js server.sh start
// Schreibt nach dem Start kubejs/export_items.json und kubejs/export_recipes.json, samt der Rezepte aus unseren Skripten.
ServerEvents.loaded(e => {
  const Rezept = Java.loadClass('net.minecraft.world.item.crafting.Recipe')
  const JsonOps = Java.loadClass('com.mojang.serialization.JsonOps')
  const ops = e.server.registryAccess().createSerializationContext(JsonOps.INSTANCE)
  const itemIds = tag => Ingredient.of(tag).itemIds.toArray().map(x => String(x))
  JsonIO.write('kubejs/export_items.json', { items: itemIds('*') })

  const rezepte = {}, tags = {}
  let kaputt = 0
  for (let halter of e.server.recipeManager.getRecipes()) {
    try {
      let s = String(Rezept.CODEC.encodeStart(ops, halter.value()).getOrThrow())
      rezepte[String(halter.id())] = s
      let treffer = s.match(/"tag":"[^"]+"/g)
      if (treffer) treffer.forEach(t => { tags[t.substring(7, t.length - 1)] = 1 })
    } catch (fehler) { kaputt++ }
  }
  const inhalt = {}
  Object.keys(tags).forEach(t => { try { inhalt[t] = itemIds('#' + t) } catch (x) { inhalt[t] = [] } })
  JsonIO.write('kubejs/export_recipes.json', { recipes: rezepte, tags: inhalt })
  console.info(`Export: ${Object.keys(rezepte).length} Rezepte, ${kaputt} nicht lesbar`)
})
