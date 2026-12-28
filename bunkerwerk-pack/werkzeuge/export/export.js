// Nur für den Testserver: der Konsolenbefehl „bw_export“ schreibt alle Item-Ids und alle Rezepte,
// so wie sie nach unseren Skripten wirklich im Spiel sind. testserver.sh legt die Datei dort hin, ins Pack kommt sie nicht.
ServerEvents.commandRegistry(event => {
  event.register(event.commands.literal('bw_export').executes(ablauf => {
    const server = ablauf.source.server
    const Rezept = Java.loadClass('net.minecraft.world.item.crafting.Recipe')
    const JsonOps = Java.loadClass('com.mojang.serialization.JsonOps')
    const Register = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
    const ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE)

    const items = []
    Register.ITEM.keySet().forEach(id => items.push(String(id)))
    items.sort()

    const rezepte = {}, tags = {}
    let unlesbar = 0
    server.recipeManager.getRecipes().forEach(halter => {
      try {
        let text = String(Rezept.CODEC.encodeStart(ops, halter.value()).getOrThrow())
        rezepte[String(halter.id())] = text
        let treffer = text.match(/"tag":"[^"]+"/g)
        if (treffer) treffer.forEach(t => { tags[t.substring(7, t.length - 1)] = true })
      } catch (fehler) { unlesbar++ }
    })
    const inhalt = {}
    Object.keys(tags).forEach(tag => {
      let liste = []
      try { Ingredient.of('#' + tag).itemIds.forEach(id => liste.push(String(id))) } catch (fehler) { }
      inhalt[tag] = liste
    })
    JsonIO.write('kubejs/export_items.json', { items: items })
    JsonIO.write('kubejs/export_rezepte.json', { rezepte: rezepte, tags: inhalt })
    JsonIO.write('kubejs/export_fertig.json', { items: items.length, rezepte: Object.keys(rezepte).length, unlesbar: unlesbar })
    return 1
  }))
})
