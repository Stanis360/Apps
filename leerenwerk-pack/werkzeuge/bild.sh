#!/bin/sh
# Macht aus einem Bildschirmfoto ein Bild fürs Questbuch (384 x 216).
# Aufruf: werkzeuge/bild.sh foto.png BREITExHOEHE+X+Y name
mkdir -p "$(dirname "$0")/../overrides/kubejs/assets/leerenwerkpack/textures/bild"
convert "$1" -crop "$2" +repage -resize '384x216^' -gravity center -extent 384x216 +dither -colors 220 \
  "PNG8:$(dirname "$0")/../overrides/kubejs/assets/leerenwerkpack/textures/bild/$3.png"
