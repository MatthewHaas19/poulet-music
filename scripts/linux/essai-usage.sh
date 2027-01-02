#!/bin/bash
# Se sert de l'app PC comme une personne : importe un album public, regarde l'accueil, lance la lecture.
# Pour GitHub Actions uniquement : efface ~/.poulet-music.
set -uo pipefail
[ "${GITHUB_ACTIONS:-}" = true ] || { echo "Réservé à GitHub Actions"; exit 1; }
LIEN="${LIEN:-https://open.spotify.com/album/4m2880jivSbbyEGAKfITCa}"
sudo apt-get update -qq
sudo apt-get install -y -qq xvfb imagemagick openbox xdotool sqlite3 pulseaudio libgl1-mesa-dri libasound2 dbus playerctl >/dev/null
mkdir -p usage app && tar -C app -xzf PouletMusic-linux-x64.tar.gz
rm -rf ~/.poulet-music
Xvfb :9 -screen 0 1500x980x24 & sleep 2
# Un bus dans un fichier, comme sur un vrai bureau : dbus-java ne sait pas parler aux bus « abstract » de dbus-launch.
export DISPLAY=:9; export DBUS_SESSION_BUS_ADDRESS=unix:path=/tmp/bus-poulet; dbus-daemon --session --address="$DBUS_SESSION_BUS_ADDRESS" --fork; openbox & pulseaudio --start --exit-idle-time=-1 || true
app/poulet-music/bin/poulet-music > usage/app.log 2>&1 & PID=$!
sleep 25
W=$(xdotool search --name '^Poulet Music$' | tail -1)
xdotool windowmove "$W" 10 10; sleep 1
eval "$(xdotool getwindowgeometry --shell "$W")"; echo "fenêtre ${WIDTH}x${HEIGHT}"
n=0
vue() { n=$((n + 1)); import -window "$W" "usage/$n-$1.png"; echo "vue $n $1"; }
clic() { xdotool mousemove --window "$W" "$1" "$2"; sleep 0.3; xdotool click 1; sleep "${3:-2}"; }
base() { sqlite3 -readonly "$HOME/.poulet-music/db/Music Database" "$1"; }
milieu=$((296 + (WIDTH - 304) / 2))

clic 148 146 3; vue importer
clic $((milieu - 200)) 158 1; xdotool type --delay 15 "$LIEN"; sleep 1; vue lien
xdotool key Return
for i in $(seq 30); do sleep 3; [ "$(base 'select count(*) from local_playlist' 2>/dev/null || echo 0)" -ge 1 ] && break; done
sleep 4; vue importe
echo "--- base"; base 'select id, title, json_array_length(tracks) from local_playlist'; base 'select count(*) from song'
clic 148 40 15; vue accueil
clic 577 229 20; vue lecture
clic $((WIDTH / 2 + 100)) $((HEIGHT - 60)) 6; vue lecteur
# Vue du système : titre, pause, morceau suivant. YouTube refuse le son aux serveurs de GitHub, mais le titre suit.
echo "--- lecteur système"
lecteur() { playerctl -p Poulet-Music "$@" 2>&1; }
echo "vu : $(playerctl -l 2>&1) | $(lecteur status) | $(lecteur metadata --format '{{artist}} - {{title}}')"
lecteur play-pause; sleep 3; echo "après play-pause : $(lecteur status)"
lecteur next; sleep 6; echo "après suivant : $(lecteur metadata --format '{{artist}} - {{title}}')"
[ -n "$(lecteur metadata title | grep -v 'No player')" ] || { echo "::error::le système ne voit pas le titre"; exit 1; }
# La playlist elle-même, puis la recherche.
clic 150 495 6; vue playlist
clic 148 90 3; vue recherche
kill -0 $PID || { echo "::error::l'app s'est arrêtée"; exit 1; }
kill $PID
echo "--- erreurs"; grep -iE 'exception|error' usage/app.log | sort | uniq -c | sort -rn | cut -c1-260 | head -25
