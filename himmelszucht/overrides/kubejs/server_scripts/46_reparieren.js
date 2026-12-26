// Der Reparatur-Talisman soll Werkzeug flicken. Was seine Haltbarkeit als Inhalt oder Vorrat benutzt, füllt er nicht auf.
ServerEvents.tags('item', event => {
  event.add('flickwerk:not_repaired', [
    /^ars_nouveau:potion_flask/,
    /^herbsandharvest:pitcher/,
    'ars_nouveau:runic_chalk',
    'sophisticatedstorage:packing_tape',
    'sophisticatedstorage:super_packing_tape',
    'extendedae:me_packing_tape',
    'ironfurnaces:rainbow_coal'
  ])
})
