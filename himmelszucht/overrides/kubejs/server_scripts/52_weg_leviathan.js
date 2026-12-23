// Rohstoff-Weg Leviathan-Angeln
if (Platform.isLoaded('leviathan')) {
  ServerEvents.recipes(event => {
    // Der dritte Harpunenturm braucht eine Linse, die nur die Stadt schleifen kann.
    event.remove({ id: 'leviathan:harpoon_tower_mk3' })
    event.shaped('leviathan:harpoon_tower_mk3', ['SDS', 'DTD', 'OLO'], {
      S: 'leviathan:glow_scale',
      D: '#c:gems/diamond',
      T: 'leviathan:harpoon_tower_mk2',
      O: 'minecraft:obsidian',
      L: 'stadtimglas:lens'
    }).id('himmelszucht:harpoon_tower_mk3')
  })
}
