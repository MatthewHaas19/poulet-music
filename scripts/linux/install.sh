#!/bin/bash
# Installe Poulet Music pour l'utilisateur courant, sans droits administrateur.
set -euo pipefail
SRC="$(cd "$(dirname "$(readlink -f "$0")")" && pwd)"
DEST="$HOME/.local/opt/poulet-music"
APPS="$HOME/.local/share/applications"
ICONS="$HOME/.local/share/icons/hicolor/512x512/apps"
mkdir -p "$(dirname "$DEST")" "$APPS" "$ICONS"
if [ "$SRC" != "$DEST" ]; then
    rm -rf "$DEST.nouveau"
    cp -a "$SRC" "$DEST.nouveau"
    rm -rf "$DEST"
    mv "$DEST.nouveau" "$DEST"
fi
cp "$DEST/poulet-music.png" "$ICONS/poulet-music.png"
cat > "$APPS/poulet-music.desktop" <<D
[Desktop Entry]
Type=Application
Name=Poulet Music
Comment=Lecteur de musique, basé sur SimpMusic
Exec="$DEST/bin/poulet-music" %u
Icon=poulet-music
Terminal=false
Categories=AudioVideo;Audio;Player;
StartupWMClass=Poulet Music
D
update-desktop-database "$APPS" 2>/dev/null || true
echo "Poulet Music est installé dans $DEST et apparaît dans le menu des applications."
