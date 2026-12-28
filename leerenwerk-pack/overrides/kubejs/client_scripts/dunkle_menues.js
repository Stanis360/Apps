// AE2 und seine Erweiterungen sind bei Dark Mode Everywhere ab Werk ausgenommen und blieben sonst grellweiß.
// Unser eigener Farbfilter (assets/darkmodeeverywhere/shaders) kommt mit ihren bläulichen Menüs zurecht.
ClientEvents.loggedIn(event => {
  if (!Platform.isLoaded('darkmodeeverywhere')) return
  const $Dunkel = Java.loadClass('com.buuz135.darkmodeeverywhere.ClientProxy')
  $Dunkel.MODDED_BLACKLIST.removeIf(name => ['appeng', 'ae2', 'extendedae', 'expandedae', 'advanced_ae'].some(teil => String(name).includes(teil)))
  $Dunkel.BLACKLISTED_ELEMENTS.clear()
})
