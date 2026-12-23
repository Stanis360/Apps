// Die tieferen Spiegel wachsen mit dem Hauptweg mit.
if (Platform.isLoaded('spiegelinsel')) {
  ServerEvents.recipes(event => {
    event.replaceInput({ id: 'spiegelinsel:frame_tier_3' }, '#c:gems/diamond', 'stadtimglas:lens')
    event.replaceInput({ id: 'spiegelinsel:frame_tier_4' }, '#c:ingots/netherite', 'schwarzesloch:dark_matter')
  })
}
