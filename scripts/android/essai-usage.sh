#!/bin/bash
# Se sert de l'app Android comme une personne, dans un téléphone virtuel : import, accueil, lecture, lecteur.
# Pour GitHub Actions uniquement.
set -uo pipefail
[ "${GITHUB_ACTIONS:-}" = true ] || { echo "Réservé à GitHub Actions"; exit 1; }
LIEN="${LIEN:-https://open.spotify.com/album/4m2880jivSbbyEGAKfITCa}"
APP=io.github.matthewhaas19.pouletmusic
SDK="$ANDROID_HOME/cmdline-tools/latest/bin"; IMG="system-images;android-34;google_apis;x86_64"
echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm.rules >/dev/null
sudo udevadm control --reload-rules; sudo udevadm trigger --name-match=kvm
yes | "$SDK/sdkmanager" --install emulator platform-tools "$IMG" >/dev/null 2>&1
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_AVD_HOME="$HOME/.android/avd"; mkdir -p "$ANDROID_AVD_HOME"
echo no | "$SDK/avdmanager" create avd -n tel -k "$IMG" -d pixel_6 --force >/dev/null
mkdir -p usage
emulator -avd tel -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 4096 > usage/emulateur.log 2>&1 &
sleep 5; kill -0 $! || { echo "::error::le téléphone virtuel n'a pas démarré"; cat usage/emulateur.log; exit 1; }
timeout 120 adb wait-for-device || { echo "::error::téléphone virtuel injoignable"; tail -20 usage/emulateur.log; exit 1; }
for i in $(seq 90); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; [ $i = 90 ] && { echo "::error::démarrage trop long"; exit 1; }; sleep 2; done; echo "téléphone prêt"
adb shell settings put global window_animation_scale 0; adb shell settings put secure immersive_mode_confirmations confirmed
adb install -r PouletMusic-foss-universal-release.apk || exit 1
adb shell pm grant $APP android.permission.POST_NOTIFICATIONS || true
adb shell cmd locale set-app-locales $APP --locales fr-FR
n=0; manque=0
vue() { n=$((n + 1)); adb exec-out screencap -p > "usage/$n-$1.png"; echo "vue $n $1"; }
# appuie <texte> : touche l'élément qui porte ce texte ou cette description
appuie() {
  for essai in 1 2 3 4 5; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb exec-out cat /sdcard/ui.xml > ui.xml
    c=$(python3 - "$1" <<'P'
import re, sys
for m in re.finditer(r'<node [^>]*>', open('ui.xml', encoding='utf-8', errors='ignore').read()):
    t = m.group(0); g = lambda k: (re.search(r' %s="([^"]*)"' % k, t) or [0, ''])[1]
    if sys.argv[1] in (g('text'), g('content-desc')):
        a, b, c, d = map(int, re.findall(r'\d+', g('bounds'))); print((a + c) // 2, (b + d) // 2); break
P
)
    [ -n "$c" ] && { echo "appuie $1 ($c)"; adb shell input tap $c; return 0; }
    sleep 2
  done
  echo "introuvable : $1"; manque=1; grep -oE ' text="[^"]+"' ui.xml | sort -u | head -30; return 1
}
adb logcat -c
adb shell monkey -p $APP -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 20; vue depart
appuie "Importer une playlist"; sleep 3; vue importer
# Le clavier virtuel perd parfois la fin d'un texte : on relit le champ avant de valider.
ecran() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb exec-out cat /sdcard/ui.xml; }
appuie "Lien"; sleep 2
for essai in 1 2 3; do
  for ((i = 0; i < ${#LIEN}; i += 12)); do adb shell input text "${LIEN:i:12}"; sleep 0.5; done; sleep 2
  ecran | grep -qF "text=\"$LIEN\"" && { echo "lien tapé en entier"; break; }
  adb shell input keyevent 123; adb shell input keyevent $(printf '67 %.0s' $(seq 80)); sleep 2
done
vue lien; appuie "Créer la playlist"
for i in $(seq 25); do sleep 3; ecran | grep -q 'Voir la playlist' && break; done
vue importe
appuie "Voir la playlist"; sleep 5; vue playlist
appuie "Accueil"; sleep 15; vue accueil
ecran | grep -oE 'text="(Parce que|Proche de)[^"]*"' || manque=1
adb shell input swipe 540 1700 540 700 300; sleep 2; vue accueil-bas
appuie "Get Lucky (feat. Pharrell Williams and Nile Rodgers)" || { adb shell input tap 400 1300; manque=0; }; sleep 15; vue lecture
T=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); adb shell input tap $((${T%x*} / 3)) $((${T#*x} * 86 / 100)); sleep 8; vue lecteur
adb shell input swipe 540 1900 540 700 300; sleep 3; vue lecteur-bas
adb shell input keyevent 4; sleep 3; appuie "Bibliothèque"; sleep 5; vue bibliotheque
adb logcat -d > usage/logcat.txt
echo "--- plantages"; grep -A 12 'FATAL EXCEPTION' usage/logcat.txt | head -40
adb shell pidof $APP >/dev/null || { echo "::error::l'app s'est arrêtée"; exit 1; }
! grep -q 'FATAL EXCEPTION' usage/logcat.txt && [ $manque = 0 ]
