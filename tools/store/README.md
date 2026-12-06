# Fiches Google Play

Textes et visuels des fiches de l'app mobile et de l'app TV, dans les cinq langues des apps
(fr-FR, en-US, es-ES, de-DE, it-IT), au format fastlane (`fastlane/metadata/android/<langue>/`
dans chaque projet ; lisible aussi par F-Droid).

| Fichier | Taille | Où dans la Play Console |
|---|---|---|
| `title.txt`, `short_description.txt`, `full_description.txt` | ≤ 30 / 80 / 4000 car. | Fiche Play Store › Éléments textuels |
| `images/icon.png` | 512×512 | Icône de l'application |
| `images/featureGraphic.png` | 1024×500 | Image de présentation |
| `images/phoneScreenshots/` | 1080×1920 | Captures d'écran pour téléphone (mobile) |
| `images/sevenInchScreenshots/`, `tenInchScreenshots/` | 1920×1080 | Tablettes 7 et 10 pouces (mobile) |
| `images/tvScreenshots/` | 1920×1080 | Captures d'écran Android TV (TV) |
| `images/tvBanner.png` | 1280×720 | Bannière Android TV (TV) |

## Régénérer

- Textes : `python tools/store/texts.py`
- Visuels : `python tools/store/visuals.py` (Chrome en mode headless). Il lit les captures brutes
  du **mode démo**, faites sur émulateur et rangées dans `app/build/store-raw/` de chaque projet :
  - téléphone (1280×2856) : accueil, lecteur, bibliothèque, album « Études pour un dimanche », mix, genres ;
  - tablette (2560×1600) : accueil, lecteur, bibliothèque, album, mix ;
  - TV (émulateur réglé avec `wm size 1920x1080` et `wm density 320`, soit 960×540 dp comme un
    téléviseur) : accueil, lecteur, album, bibliothèque, mix, veille musicale.

Les captures viennent toutes de la bibliothèque de démonstration : pochettes dessinées pour
l'app, aucune œuvre protégée.

## Dossier d'envoi

`python tools/store/play_upload.py` remplit le dossier `play-upload/` de chaque projet (ignoré par git) :

- `rustmusic-android/play-upload/` : app mobile, fiche par défaut en **français** ;
- `rustmusic-android-tv/play-upload/` : app TV, fiche par défaut en **anglais**.

Dans chacun, un sous-dossier par langue (celle par défaut est marquée), avec des noms explicites comme
`Mobile_de-DE_Téléphone_2_Lecteur.png` ou `TV_fr-FR_Bannière-TV_1280x720.png` et un `…_Textes.txt`, plus
`<App>_Traductions-IA.txt` : toutes les langues sauf celle par défaut, à envoyer dans « Importez des
traductions avec l'IA ».
