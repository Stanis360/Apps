#!/bin/bash
# Testserver mit allen Mods des Packs unter /tmp/bw-test/server.
#
#   testserver.sh start [--neu] [--ohne-overrides] eigene.jar …   einrichten, starten und auf „Done“ warten
#   testserver.sh befehl 'time set day'                            Befehl an die Konsole, zeigt die Antwort
#   testserver.sh export ziel-ordner                               schreibt items.json und rezepte.json (für questbuch.py)
#   testserver.sh fehler                                           Warnungen aus Skripten, Rezepten und Datendateien
#   testserver.sh log [zeilen]
#   testserver.sh stop
#
# --neu löscht vorher die Welt. SPEICHER=3G, SEED=1 und WARTEN=600 (Sekunden) lassen sich als Umgebungsvariablen setzen.
. "$(dirname "$(readlink -f "$0")")/gemeinsam.sh"
ORT=$BW_TEST/server; PIDDATEI=$BW_TEST/server.pid; ROHR=$BW_TEST/server.rohr; LOG=$ORT/logs/latest.log
AUSGABE=$BW_TEST/server-ausgabe.log

case "$1" in
start)
  shift; neu=; rest=()
  for a in "$@"; do [ "$a" = --neu ] && neu=1 || rest+=("$a"); done
  laeuft "$PIDDATEI" && { echo "Server läuft schon (PID $(cat "$PIDDATEI"))"; exit 1; }
  python3 "$HIER/testumgebung.py" server "${rest[@]}" || exit 1
  platz_abwarten
  [ -n "$neu" ] && rm -rf "$ORT/world"
  [ -n "$SEED" ] && sed -i "s/^level-seed=.*/level-seed=$SEED/" "$ORT/server.properties"
  # In den Export-Modus geht es nur auf Wunsch, siehe unten. Das Skript selbst stört im Betrieb nicht.
  mkdir -p "$ORT/kubejs/server_scripts"; cp "$HIER/export/export.js" "$ORT/kubejs/server_scripts/zz_export.js"
  rm -f "$LOG" "$ROHR"; mkfifo "$ROHR"
  cd "$ORT" || exit 1
  # Das Rohr bleibt offen (3<>), sonst sähe der Server nach dem ersten Befehl ein Dateiende.
  setsid nohup java -Xms1G -Xmx"${SPEICHER:-3G}" -XX:+UseG1GC @libraries/net/neoforged/neoforge/21.1.265/unix_args.txt nogui \
    3<>"$ROHR" <"$ROHR" >"$AUSGABE" 2>&1 &
  echo $! > "$PIDDATEI"
  warte_auf "$LOG" 'Done (' "$PIDDATEI" "${WARTEN:-600}" || { tail -40 "$AUSGABE"; exit 1; }
  grep -m1 'Done (' "$LOG";;
befehl)
  laeuft "$PIDDATEI" || { echo "Server läuft nicht"; exit 1; }
  vorher=$(wc -l < "$LOG"); shift
  printf '%s\n' "$*" > "$ROHR"; sleep "${PAUSE:-1}"
  tail -n +$((vorher + 1)) "$LOG";;
export)
  laeuft "$PIDDATEI" || { echo "Server läuft nicht"; exit 1; }
  rm -f "$ORT"/kubejs/export_*.json
  printf 'bw_export\n' > "$ROHR"
  for _ in $(seq 60); do [ -s "$ORT/kubejs/export_fertig.json" ] && break; sleep 1; done
  [ -s "$ORT/kubejs/export_fertig.json" ] || { echo "Export kam nicht, siehe $LOG"; exit 1; }
  mkdir -p "$2" && cp "$ORT/kubejs/export_items.json" "$2/items.json" && cp "$ORT/kubejs/export_rezepte.json" "$2/rezepte.json"
  cat "$ORT/kubejs/export_fertig.json"; echo;;
fehler)
  grep -hE 'ERROR|Parsing error|Couldn.t (parse|load)|Failed to' "$LOG" "$ORT"/logs/kubejs/server.log | cut -c1-300 | sort | uniq -c | sort -rn | head -"${2:-60}";;
log) tail -n "${2:-40}" "$LOG";;
stop)
  laeuft "$PIDDATEI" || { echo "Server läuft nicht"; exit 0; }
  printf 'stop\n' > "$ROHR"; beende "$PIDDATEI" 60;;
*) sed -n '2,/^$/{/^#/s/^# \{0,1\}//p}' "$0";;
esac
