"""Rassemble textes et visuels des fiches dans le dossier play-upload/ de chaque projet, avec des
noms explicites (app, langue, type, écran), pour les déposer à la main dans la Play Console.

    rustmusic-android/play-upload/      app mobile, langue par défaut : français
    rustmusic-android-tv/play-upload/   app TV, langue par défaut : anglais

    play-upload/<langue Nom>/<App>_<langue>_<Type>_<N>_<Écran>.png
    play-upload/<App>_Traductions-IA.txt   toutes les langues sauf celle par défaut,
                                           pour « Importez des traductions avec l'IA »

À relancer après texts.py et visuals.py. Les deux dossiers sont ignorés par git.
"""
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
LANGS = {'fr-FR': 'Français', 'en-US': 'Anglais', 'es-ES': 'Espagnol',
         'de-DE': 'Allemand', 'it-IT': 'Italien'}
# Ordre des captures, identique à visuals.py
PHONE = ['Accueil', 'Lecteur', 'Bibliothèque', 'Album', 'Mix', 'Genres']
TABLET = ['Accueil', 'Lecteur', 'Bibliothèque', 'Album', 'Mix']
TV = ['Accueil', 'Lecteur', 'Album', 'Bibliothèque', 'Mix', 'Veille']
# app : (projet, langue par défaut de la fiche dans la Play Console, captures)
APPS = {
    'Mobile': (ROOT, 'fr-FR', [('phoneScreenshots', 'Téléphone', PHONE),
                               ('sevenInchScreenshots', 'Tablette-7-pouces', TABLET),
                               ('tenInchScreenshots', 'Tablette-10-pouces', TABLET)]),
    'TV': (ROOT.parent / 'rustmusic-android-tv', 'en-US', [('tvScreenshots', 'TV', TV)]),
}
# Noms anglais des langues pour le fichier d'import : l'IA de la Console les détecte mieux
ENGLISH = {'fr-FR': 'French (France)', 'en-US': 'English (United States)', 'es-ES': 'Spanish (Spain)',
           'de-DE': 'German (Germany)', 'it-IT': 'Italian (Italy)'}
SINGLES = [('icon.png', 'Icône_512x512'), ('featureGraphic.png', 'Image-de-présentation_1024x500'),
           ('tvBanner.png', 'Bannière-TV_1280x720')]


def main():
    for app, (proj, default, shots) in APPS.items():
        out = proj / 'play-upload'
        shutil.rmtree(out, ignore_errors=True)
        n = 0
        for lang, name in LANGS.items():
            src = proj / 'fastlane/metadata/android' / lang
            dst = out / (f'{lang} {name} (par défaut)' if lang == default else f'{lang} {name}')
            dst.mkdir(parents=True)
            p = f'{app}_{lang}_'
            for f, label in SINGLES:
                if (src / 'images' / f).exists():
                    shutil.copy(src / 'images' / f, dst / f'{p}{label}.png'); n += 1
            for folder, kind, screens in shots:
                for i, screen in enumerate(screens, 1):
                    shutil.copy(src / 'images' / folder / f'{i}.png', dst / f'{p}{kind}_{i}_{screen}.png'); n += 1
            t = lambda f: (src / f).read_text(encoding='utf-8').strip()
            (dst / f'{p}Textes.txt').write_text(
                f"Nom de l'application :\n{t('title.txt')}\n\nDescription courte :\n{t('short_description.txt')}\n\n"
                f"Description complète :\n{t('full_description.txt')}\n", encoding='utf-8')
        # Un seul fichier avec toutes les langues sauf celle par défaut, déjà saisie à la main
        parts = []
        for lang in LANGS:
            if lang == default:
                continue
            src = proj / 'fastlane/metadata/android' / lang
            t = lambda f: (src / f).read_text(encoding='utf-8').strip()
            parts.append(f"=== Language: {ENGLISH[lang]} – {lang} ===\n\nApp name:\n{t('title.txt')}\n\n"
                         f"Short description:\n{t('short_description.txt')}\n\n"
                         f"Full description:\n{t('full_description.txt')}\n")
        (out / f'{app}_Traductions-IA.txt').write_text('\n\n'.join(parts), encoding='utf-8')
        print(f'{app} : {n} images dans {out}')


if __name__ == '__main__':
    main()
