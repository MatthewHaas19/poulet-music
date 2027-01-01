<p align="center"><img src="composeApp/icon/circle_app_icon.png" width="140" alt=""></p>

# Poulet Music

Lecteur de musique personnel pour PC (Linux) et Android.

**Based on [SimpMusic](https://github.com/maxrave-dev/SimpMusic) by maxrave-dev.** This is a modified version, made from SimpMusic 2.9.0 on 2027-01-01. It is not affiliated with SimpMusic or endorsed by its author: please don't report problems with this app to them.

## Ce qui change par rapport à SimpMusic

- Nom, icône, identifiant et dossier de données séparés : les deux applications peuvent être installées en même temps.
- Le code de [`core`](https://github.com/maxrave-dev/core) est intégré au dépôt (commit `1670c8c`) au lieu d'être un sous-module.
- Import d'une playlist, d'un album ou d'un mix directement depuis un lien Spotify ou YouTube (Réglages, Sauvegarde).
- Une seule recette de build, pour Linux et Android, sans clé privée de SimpMusic ni suivi d'erreurs.

## Compiler

Chaque envoi sur la branche `poulet` lance [le build](.github/workflows/build.yml). Les fichiers se récupèrent en bas de la page du build, dans l'onglet Actions.

Sous Linux, décompresser `PouletMusic-linux-x64.tar.gz` puis lancer `poulet-music/install.sh`.

## Licence

GPL-3.0, comme SimpMusic, avec ses conditions supplémentaires : voir [LICENSE](LICENSE) et [le README d'origine](docs/README-SimpMusic.md). Les mentions de copyright d'origine sont conservées.
