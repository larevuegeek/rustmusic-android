"""Rassemble textes et visuels des fiches dans play-upload/, avec des noms explicites
(app, langue, type, écran), pour les déposer à la main dans la Play Console.

    play-upload/<App>/<langue Nom>/<App>_<langue>_<Type>_<N>_<Écran>.png

À relancer après texts.py et visuals.py. Le dossier est ignoré par git.
"""
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCES = {'Mobile': ROOT, 'TV': ROOT.parent / 'rustmusic-android-tv'}
OUT = ROOT / 'play-upload'
LANGS = {'fr-FR': 'Français', 'en-US': 'Anglais', 'es-ES': 'Espagnol',
         'de-DE': 'Allemand', 'it-IT': 'Italien'}
# Ordre des captures, identique à visuals.py
PHONE = ['Accueil', 'Lecteur', 'Bibliothèque', 'Album', 'Mix', 'Genres']
TABLET = ['Accueil', 'Lecteur', 'Bibliothèque', 'Album', 'Mix']
TV = ['Accueil', 'Lecteur', 'Album', 'Bibliothèque', 'Mix', 'Veille']
SHOTS = {'Mobile': [('phoneScreenshots', 'Téléphone', PHONE),
                    ('sevenInchScreenshots', 'Tablette-7-pouces', TABLET),
                    ('tenInchScreenshots', 'Tablette-10-pouces', TABLET)],
         'TV': [('tvScreenshots', 'TV', TV)]}
SINGLES = [('icon.png', 'Icône_512x512'), ('featureGraphic.png', 'Image-de-présentation_1024x500'),
           ('tvBanner.png', 'Bannière-TV_1280x720')]


def main():
    shutil.rmtree(OUT, ignore_errors=True)
    n = 0
    for app, proj in SOURCES.items():
        for lang, name in LANGS.items():
            src = proj / 'fastlane/metadata/android' / lang
            dst = OUT / app / f'{lang} {name}'
            dst.mkdir(parents=True)
            p = f'{app}_{lang}_'
            for f, label in SINGLES:
                if (src / 'images' / f).exists():
                    shutil.copy(src / 'images' / f, dst / f'{p}{label}.png'); n += 1
            for folder, kind, screens in SHOTS[app]:
                for i, screen in enumerate(screens, 1):
                    shutil.copy(src / 'images' / folder / f'{i}.png', dst / f'{p}{kind}_{i}_{screen}.png'); n += 1
            t = lambda f: (src / f).read_text(encoding='utf-8').strip()
            (dst / f'{p}Textes.txt').write_text(
                f"Nom de l'application :\n{t('title.txt')}\n\nDescription courte :\n{t('short_description.txt')}\n\n"
                f"Description complète :\n{t('full_description.txt')}\n", encoding='utf-8')
    print(f'{n} images dans {OUT}')


if __name__ == '__main__':
    main()
