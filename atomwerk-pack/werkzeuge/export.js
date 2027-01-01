// Nur zum Prüfen: in kubejs/server_scripts/ eines Testservers legen und /reload ausführen.
// Läuft als letztes Skript, weil es mit z beginnt: vorher in z_export.js umbenennen.
// Schreibt kubejs/export_items.json und kubejs/export_recipes.json.
ServerEvents.loaded(e => {
  JsonIO.write('kubejs/export_items.json', {items: Ingredient.of('*').itemIds.toArray().map(x=>String(x))})
  const stapel = {}
  Ingredient.of('*').itemIds.toArray().forEach(x => { stapel[String(x)] = Item.of(String(x)).maxStackSize })
  JsonIO.write('kubejs/export_stapel.json', stapel)
})
ServerEvents.recipes(event => {
  const out = {}, tags = {}
  event.forEachRecipe({}, r => {
    const s = String(r.json)
    out[String(r.getId())] = s
    const m = s.match(/"tag":"[^"]+"/g)
    if (m) m.forEach(t => { tags[t.substring(7, t.length-1)] = 1 })
  })
  // Eigene Rezepte aus den Skripten stehen nicht in forEachRecipe. Diese Datei wird als letzte geladen.
  event.addedRecipes.forEach(r => {
    const s = String(r.serializeChanges().json)
    out[String(r.getOrCreateId())] = s
    const m = s.match(/"tag":"[^"]+"/g)
    if (m) m.forEach(t => { tags[t.substring(7, t.length-1)] = 1 })
  })
  const t2 = {}
  Object.keys(tags).forEach(t => { try { t2[t] = Ingredient.of('#'+t).itemIds.toArray().map(x=>String(x)) } catch (x) { t2[t]=[] } })
  JsonIO.write('kubejs/export_recipes.json', {recipes: out, tags: t2})
})
