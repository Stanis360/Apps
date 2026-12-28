// Beim Anlegen einer Welt öffnet "Anpassen" die Inselauswahl von Skyblock Builder, auch beim Welttyp "Standard".
if (Platform.isClientEnvironment()) {
  NativeEvents.onEvent('net.neoforged.neoforge.client.event.RegisterPresetEditorsEvent', event => {
    let Weltarten = Java.loadClass('net.minecraft.world.level.levelgen.presets.WorldPresets')
    let Inselauswahl = Java.loadClass('de.melanx.skyblockbuilder.client.screens.CustomizeSkyblockScreen')
    event.register(Weltarten.NORMAL, (bildschirm, einstellungen) => new Inselauswahl(bildschirm, einstellungen))
  })
}
