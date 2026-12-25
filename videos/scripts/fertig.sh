#!/bin/sh
# Rendert ein Video und gleicht die Lautstärke für YouTube an: scripts/fertig.sh Reel ziel.mp4
set -e
mkdir -p out
npx remotion render "$1" "out/$1-roh.mp4" --crf=18 --concurrency=4 --log=error --browser-executable="${CHROME:-/opt/pw-browsers/chromium}"
ffmpeg -v error -y -i "out/$1-roh.mp4" -c:v copy -af loudnorm=I=-14:TP=-1.5:LRA=11 -ar 48000 -c:a aac -b:a 192k -movflags +faststart "$2"
