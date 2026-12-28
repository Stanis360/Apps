// Dark Mode Everywhere nimmt AE2 und dessen Erweiterungen von sich aus aus, sie blieben sonst als einzige grellweiß.
// Unser Farbfilter kommt mit ihren Fenstern zurecht, also streichen wir sie von der Ausnahmeliste.
// Die Schriftfarbe in assets/ae2/screens/common/palette.json ist so gewählt, dass der Filter sie als dunkel erkennt und aufhellt.
ClientEvents.loggedIn(event => {
  const Filter = Java.loadClass('com.buuz135.darkmodeeverywhere.ClientProxy')
  const teile = ['appeng', 'ae2', 'extendedae', 'expandedae', 'advanced_ae', 'megacells', 'appflux', 'merequester']
  Filter.MODDED_BLACKLIST.removeIf(name => teile.some(teil => String(name).includes(teil)))
  Filter.BLACKLISTED_ELEMENTS.clear()
})
