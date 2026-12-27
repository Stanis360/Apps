#!/bin/sh
# Macht aus sechs quadratischen Fotos (roh_0 bis roh_5, Sichtfeld 90 Grad) das Panorama im Hauptmenü.
# Reihenfolge: vorn, rechts, hinten, links, oben, unten.
# Am besten bei Tag fotografieren (time set 10200). Im Abendrot färbt sich der Himmel je nach Blickrichtung anders.
# In options.txt fov:0.5 und fovEffectScale:0.0 setzen, sonst weitet sich das Bild beim Fliegen und die Kanten passen nicht.
# Aufruf: werkzeuge/panorama.sh ordner
ziel="$(dirname "$0")/../overrides/kubejs/assets/minecraft/textures/gui/title/background"
mkdir -p "$ziel"
for i in 0 1 2 3 4 5; do
  convert "$1/roh_$i.png" -resize 768x768 -colors 256 "PNG8:$ziel/panorama_$i.png"
done
