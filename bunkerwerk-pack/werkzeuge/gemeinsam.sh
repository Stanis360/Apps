# Gemeinsames für testserver.sh und testclient.sh, wird nur eingebunden.
HIER="$(cd "$(dirname "$(readlink -f "${BASH_SOURCE[0]}")")" && pwd)"
export BW_TEST="${BW_TEST:-/tmp/bw-test}"
mkdir -p "$BW_TEST"

laeuft() { [ -s "$1" ] && kill -0 "$(cat "$1")" 2>/dev/null; }

# Auf dem Rechner soll nur ein Minecraft zur selben Zeit laufen, auch keins von den anderen (Gradle-Testläufe).
platz_abwarten() {
  local muster='[c]pw.mods.bootstraplauncher|[n]eoforge/21.1.265/unix_args.txt|[n]et.neoforged.devlaunch' i
  for i in $(seq 60); do
    pgrep -f "$muster" >/dev/null || return 0
    [ "$i" = 1 ] && echo "Es läuft schon ein Minecraft, ich warte (PID $(pgrep -f "$muster" | tr '\n' ' '))"
    sleep 10
  done
  echo "Nach zehn Minuten läuft das andere Minecraft immer noch"; exit 1
}

# warte_auf datei text piddatei sekunden
warte_auf() {
  local i
  for i in $(seq "$4"); do
    grep -qF "$2" "$1" 2>/dev/null && return 0
    laeuft "$3" || { echo "Minecraft hat sich nach $i Sekunden beendet"; return 1; }
    sleep 1
  done
  echo "Nach $4 Sekunden noch nicht fertig"; return 1
}

# beende piddatei sekunden: wartet auf das Ende und hilft dann nach, nur bei der eigenen PID
beende() {
  local pid i; pid=$(cat "$1")
  for i in $(seq "$2"); do kill -0 "$pid" 2>/dev/null || break; sleep 1; done
  kill -0 "$pid" 2>/dev/null && { kill "$pid"; sleep 5; kill -9 "$pid" 2>/dev/null; }
  rm -f "$1"; echo "Beendet"
}

# Zeigt die Kommentare am Anfang eines Skripts.
hilfe() { awk 'NR > 1 { if (!/^#/) exit; sub(/^# ?/, ""); print }' "$1"; }
