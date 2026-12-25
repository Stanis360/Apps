#!/bin/sh
# Prüfbilder: scripts/bilder.sh Reel 30,90,150 [Spalten]  ->  out/bogen.jpg
set -e
rm -rf out/bilder && npx remotion render "$1" out/bilder --frames="$2" --image-format=jpeg --scale=0.5 --log=error --browser-executable="${CHROME:-/opt/pw-browsers/chromium}"
n=$(ls out/bilder | wc -l); s=${3:-5}
ffmpeg -v error -y -pattern_type glob -i 'out/bilder/*.jpeg' -vf "tile=${s}x$(( (n + s - 1) / s ))" -frames:v 1 out/bogen.jpg
