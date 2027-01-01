#!/bin/bash
# Testclient mit allen Mods des Packs unter /tmp/bw-test/client, unsichtbar auf Xvfb (:77), offline als Spieler „Dev“.
#
#   testclient.sh start [--frisch] [--ohne-overrides] eigene.jar …   einrichten, starten, auf das Hauptmenü warten
#   testclient.sh welt NAME [kreativ|ueberleben] [SEED]     neue Welt anlegen (oder öffnen) und warten, bis man drin steht
#   testclient.sh foto datei.png [ohne]                     Bildschirmfoto, mit „ohne“ ohne Anzeigen
#   testclient.sh befehl 'give @s minecraft:stone'          Chatbefehl, zeigt die Antwort
#   testclient.sh stand                                     offenes Bild, Ort, Blick, angezielter Block, Bilder je Sekunde
#   testclient.sh liste                                     alle Knöpfe und belegten Plätze des offenen Menüs mit Koordinaten
#   testclient.sh fehler | log [zeilen] | stop
#
# Alles Weitere geht genauso, je Aufruf ein Befehl:
#   knopf TEXT            Knopf mit diesem Text drücken     klick X Y [rechts]    in GUI-Koordinaten klicken
#   platz NR [klick|rechts|alles]   Maus auf Inventarplatz  maus X Y, rad ±N, text ABC
#   taste e|escape|f3|key.inventory                         halte key.forward [aus]
#   blick GIER NEIGUNG    benutze (Rechtsklick)  schlage    warte TICKS (20 = 1 s)
#   hud an|aus  sicht 0-2  fov N  gui 1-4  fenster B H      sprache de_de|en_us  neuladen (Ressourcen)
#   zu (Menü schließen)   hauptmenue   chat               tasten (Belegung mit Konflikten)
#
# --frisch löscht Einstellungen und Welten des Testclients, wie beim ersten Start eines Spielers.
# Umgebungsvariablen: SPEICHER=4G, GROESSE=1280x720, WARTEN=600 (Sekunden),
# WIE_SPIELER=1 (keine Testvorgaben in options.txt, Ton und Begrüßungsbildschirm wie bei einem neuen Spieler).
. "$(dirname "$(readlink -f "$0")")/gemeinsam.sh"
ORT=$BW_TEST/client; PIDDATEI=$BW_TEST/client.pid; XPID=$BW_TEST/xvfb.pid; LOG=$ORT/logs/latest.log
AUSGABE=$BW_TEST/client-ausgabe.log; ANZEIGE=:77

sende() {
  python3 - "$*" <<'P'
import socket, sys
try:
    s = socket.create_connection(("127.0.0.1", 25590), 5)
except OSError:
    sys.exit("FEHLER: Client antwortet nicht (noch nicht gestartet?)")
s.settimeout(130)
s.sendall((sys.argv[1] + "\n").encode())
antwort = s.makefile(encoding="utf-8").read().rstrip("\n")
print(antwort)
sys.exit(antwort.startswith("FEHLER"))
P
}

case "$1" in
start)
  shift; rest=()
  laeuft "$PIDDATEI" && { echo "Client läuft schon (PID $(cat "$PIDDATEI"))"; exit 1; }
  for a in "$@"; do
    if [ "$a" = --frisch ]; then rm -rf "${ORT:?}"/{options.txt,saves,config,kubejs,local}; else rest+=("$a"); fi
  done
  python3 "$HIER/testumgebung.py" client "${rest[@]}" || exit 1
  platz_abwarten
  if ! laeuft "$XPID"; then
    setsid Xvfb $ANZEIGE -screen 0 1920x1080x24 +extension GLX >/dev/null 2>&1 & echo $! > "$XPID"; sleep 1
  fi
  g=${GROESSE:-1280x720}; rm -f "$LOG"; cd "$ORT" || exit 1
  DISPLAY=$ANZEIGE LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe LP_NUM_THREADS=3 ALSOFT_DRIVERS=null setsid nohup \
    java -Xms1G -Xmx"${SPEICHER:-4G}" -XX:+UseG1GC @start.args --width "${g%x*}" --height "${g#*x}" >"$AUSGABE" 2>&1 &
  echo $! > "$PIDDATEI"
  for i in $(seq "${WARTEN:-600}"); do
    laeuft "$PIDDATEI" || { echo "Client hat sich beendet"; tail -40 "$AUSGABE"; exit 1; }
    s=$(sende stand 2>/dev/null) && [[ $s == *laden=false* && $s != "bild=- "* ]] && { echo "Nach $i s: $s"; exit 0; }
    sleep 1
  done
  echo "Kein Hauptmenü nach ${WARTEN:-600} s"; tail -20 "$LOG"; exit 1;;
welt)
  sende "$@" || exit 1
  for i in $(seq "${WARTEN:-300}"); do
    s=$(sende stand)
    [[ $s == "bild=- "*welt=* ]] && { sende warte 40 >/dev/null; sende stand; exit 0; }
    [[ $s == *Confirm* ]] && { echo "Rückfrage, mit „knopf“ beantworten:"; sende liste; exit 1; }
    laeuft "$PIDDATEI" || { echo "Client hat sich beendet"; tail -40 "$AUSGABE"; exit 1; }
    sleep 1
  done
  echo "Welt kam nicht: $s"; exit 1;;
foto)
  shift; ziel=$(readlink -m "$1"); shift; sende foto "$ziel" "$@";;
stop|ende)
  if laeuft "$PIDDATEI"; then sende ende >/dev/null 2>&1; beende "$PIDDATEI" 40; else echo "Client läuft nicht"; fi
  laeuft "$XPID" && kill "$(cat "$XPID")"; rm -f "$XPID";;
fehler) grep -hE 'ERROR|FATAL' "$LOG" | cut -c1-260 | sort | uniq -c | sort -rn | head -"${2:-60}";;
log) tail -n "${2:-40}" "$LOG";;
""|hilfe) hilfe "$0";;
*) sende "$@";;
esac
