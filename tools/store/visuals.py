"""
Les visuels des fiches Google Play, mobile et TV, dans les cinq langues des apps.

Entrées : les captures brutes du mode démo (app/build/store-raw/ de chaque projet),
faites sur émulateur. Chaque visuel est une page HTML rendue par Chrome en mode headless
(polices de l'app, tracé exact de l'icône). Sorties, au format fastlane :

    <projet>/fastlane/metadata/android/<langue>/images/
        icon.png                      512x512
        featureGraphic.png            1024x500
        phoneScreenshots/N.png        1080x1920   (mobile)
        sevenInchScreenshots/N.png    1920x1080   (mobile)
        tenInchScreenshots/N.png      1920x1080   (mobile)
        tvScreenshots/N.png           1920x1080   (TV)
        tvBanner.png                  1280x720    (TV)

    python tools/store/visuals.py
"""
import shutil
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
MOBILE = ROOT / 'rustmusic-android'
TV = ROOT / 'rustmusic-android-tv'
FONTS = MOBILE / 'app/src/main/res/font'
WORK = MOBILE / 'app/build/store-html'
CHROME = Path('C:/Program Files/Google/Chrome/Application/chrome.exe')
LANGS = ['fr-FR', 'en-US', 'es-ES', 'de-DE', 'it-IT']

# Le casque de l'icône (ic_launcher_foreground.xml), viewport 256
HEADPHONES = ('M232,128v56a24,24 0,0 1,-24 24h-16a24,24 0,0 1,-24 -24v-40a24,24 0,0 1,24 -24h23.65'
              'A87.71,87.71 0,0 0,128.68 40H128a88,88 0,0 0,-87.64 80H64a24,24 0,0 1,24 24v40'
              'a24,24 0,0 1,-24 24H48a24,24 0,0 1,-24 -24v-56a104.11,104.11 0,0 1,177.89 -73.34'
              'A103.4,103.4 0,0 1,232 128')

# Légendes des captures : (blanc, vert)
CAPTIONS = {
    'fr-FR': [("Votre musique,", "en qualité studio"), ("Sans perte,", "jusqu'au Hi-Res"),
              ("Toute votre bibliothèque,", "bien rangée"), ("Formats et résolutions,", "affichés clairement"),
              ("Des mix pour vous,", "renouvelés chaque jour"), ("Explorez", "par genre")],
    'en-US': [("Your music,", "in studio quality"), ("Lossless,", "all the way to Hi-Res"),
              ("Your whole library,", "neatly organized"), ("Formats and resolutions,", "clearly shown"),
              ("Mixes made for you,", "refreshed every day"), ("Explore", "by genre")],
    'es-ES': [("Tu música,", "con calidad de estudio"), ("Sin pérdida,", "hasta Hi-Res"),
              ("Toda tu biblioteca,", "bien ordenada"), ("Formatos y resoluciones,", "a la vista"),
              ("Mixes para ti,", "renovados cada día"), ("Explora", "por género")],
    'de-DE': [("Ihre Musik,", "in Studioqualität"), ("Verlustfrei,", "bis Hi-Res"),
              ("Ihre ganze Bibliothek,", "gut sortiert"), ("Formate und Auflösungen,", "klar angezeigt"),
              ("Mixe für Sie,", "jeden Tag neu"), ("Entdecken Sie", "nach Genre")],
    'it-IT': [("La tua musica,", "in qualità da studio"), ("Senza perdita,", "fino all'Hi-Res"),
              ("Tutta la tua libreria,", "ben ordinata"), ("Formati e risoluzioni,", "in bella vista"),
              ("Mix per te,", "rinnovati ogni giorno"), ("Esplora", "per genere")],
}
# Le titre de l'image de présentation TV (l'app TV tutoie en allemand)
TV_HEADLINE = {
    'fr-FR': ("Votre musique,", "sur grand écran"), 'en-US': ("Your music,", "on the big screen"),
    'es-ES': ("Tu música,", "en la pantalla grande"), 'de-DE': ("Deine Musik,", "auf dem großen Bildschirm"),
    'it-IT': ("La tua musica,", "sul grande schermo"),
}

PHONE_SHOTS = ['1_home', '2_player', '3_library', '4_album', '5_mixes', '6_genres']
TABLET_SHOTS = ['1_home', '2_player', '3_library', '4_album', '5_mixes']   # légendes 0 à 4
TV_SHOTS = ['1_home', '2_player', '3_album', '4_library', '5_mixes', '6_ambient']


def uri(p: Path) -> str:
    return p.resolve().as_uri()


STYLE = f"""
@font-face {{ font-family: Sora; src: url('{uri(FONTS / 'sora.ttf')}'); font-weight: 100 800; }}
@font-face {{ font-family: Inter; src: url('{uri(FONTS / 'inter.ttf')}'); font-weight: 100 900; }}
* {{ margin: 0; padding: 0; box-sizing: border-box; }}
html, body {{ overflow: hidden; }}
body {{
  position: relative; color: #f4f4f0; font-family: Inter, sans-serif;
  background:
    radial-gradient(ellipse 60% 45% at 12% 6%, rgba(34,197,94,.30), transparent 70%),
    radial-gradient(ellipse 55% 40% at 92% 92%, rgba(139,92,246,.20), transparent 70%),
    radial-gradient(ellipse 50% 35% at 85% 20%, rgba(20,184,166,.10), transparent 70%),
    #0a0c0b;
}}
.title {{ font-family: Sora; font-weight: 800; letter-spacing: -0.02em; line-height: 1.06; }}
.green {{ background: linear-gradient(180deg, #4ade80, #22c55e); -webkit-background-clip: text; color: transparent; }}
.device {{ position: absolute; background: #161817; padding: var(--bezel);
  border-radius: var(--radius); box-shadow: 0 0 0 2px rgba(255,255,255,.07), 0 40px 120px rgba(0,0,0,.65); }}
.device img {{ display: block; width: 100%; height: 100%; object-fit: cover; object-position: top;
  border-radius: calc(var(--radius) - var(--bezel)); }}
.pill {{ display: inline-block; font-family: Sora; font-weight: 700; border-radius: 999px;
  border: 1.5px solid rgba(74,222,128,.35); background: rgba(34,197,94,.10); color: #86efac; }}
.word {{ font-family: Sora; font-weight: 800; letter-spacing: -0.03em; }}
"""


def icon_svg(size: int, glyph: float = 0.58, tile: bool = False) -> str:
    """Le casque vert sur fond noir ; [tile] : en tuile arrondie, comme dans l'app."""
    g = size * glyph
    radius = 'border-radius: 22%; box-shadow: 0 0 0 1.5px rgba(255,255,255,.10);' if tile else ''
    return f"""<div style="width:{size}px;height:{size}px;background:#000;{radius}display:flex;align-items:center;justify-content:center">
<svg width="{g}" height="{g}" viewBox="0 -12 256 256"><defs><linearGradient id="hp" x1="0" y1="24" x2="0" y2="208" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#4ADE80"/><stop offset="1" stop-color="#16A34A"/></linearGradient></defs>
<path d="{HEADPHONES}" fill="url(#hp)"/></svg></div>"""


def wordmark(px: int) -> str:
    return f'<span class="word" style="font-size:{px}px">Rust<span style="color:#22c55e">Music</span></span>'


def render(html: str, out: Path, w: int, h: int):
    out = out.resolve()
    out.parent.mkdir(parents=True, exist_ok=True)
    WORK.mkdir(parents=True, exist_ok=True)
    page = WORK / (out.parent.name + '_' + out.stem + '.html')
    page.write_text(f'<!DOCTYPE html><html><head><meta charset="utf-8"><style>{STYLE}</style></head>'
                    f'<body style="width:{w}px;height:{h}px">{html}</body></html>', encoding='utf-8')
    subprocess.run([str(CHROME), '--headless=new', '--disable-gpu', '--hide-scrollbars',
                    '--force-device-scale-factor=1', '--default-background-color=0a0c0bff',
                    f'--user-data-dir={WORK / "chrome-profile"}', f'--window-size={w},{h}',
                    f'--screenshot={out}', uri(page)], check=True, capture_output=True)


def phone_shot(img: Path, caption, out: Path):
    a, b = caption
    h = 1530; w = round((h - 32) * 1280 / 2856) + 32
    render(f"""
<div class="title" style="position:absolute;top:118px;width:100%;text-align:center;font-size:74px">{a}<br><span class="green">{b}</span></div>
<div class="device" style="--bezel:16px;--radius:74px;left:{(1080 - w) // 2}px;top:350px;width:{w}px;height:{h}px"><img src="{uri(img)}"></div>
""", out, 1080, 1920)


def tablet_shot(img: Path, caption, out: Path):
    a, b = caption
    # La capture sans la barre d'état ni la barre de gestes (48 px chacune à 320 dpi)
    cropped = WORK / f'tab_{img.parent.name}_{img.stem}.png'
    WORK.mkdir(parents=True, exist_ok=True)
    from PIL import Image
    Image.open(img).crop((0, 48, 2560, 1600 - 48)).save(cropped)
    h = 846; w = round((h - 36) * 2560 / 1504) + 36
    render(f"""
<div class="title" style="position:absolute;top:62px;width:100%;text-align:center;font-size:62px">{a} <span class="green">{b}</span></div>
<div class="device" style="--bezel:18px;--radius:46px;left:{(1920 - w) // 2}px;top:196px;width:{w}px;height:{h}px"><img src="{uri(cropped)}"></div>
""", out, 1920, 1080)


def pills(px: int, items=('Hi-Res', 'FLAC', 'DSD', 'Open source')) -> str:
    return ''.join(f'<span class="pill" style="font-size:{px}px;padding:{px * .45:.0f}px {px * .95:.0f}px;margin-right:{px * .5:.0f}px">{t}</span>' for t in items)


def feature_graphic(headline, device_html: str, out: Path):
    a, b = headline
    render(f"""
<div style="position:absolute;left:56px;top:64px;width:460px">
  <div style="display:flex;align-items:center;gap:14px">{icon_svg(52, .62, tile=True)}{wordmark(34)}</div>
  <div class="title" style="margin-top:30px;font-size:50px">{a}<br><span class="green">{b}</span></div>
  <div style="margin-top:28px;white-space:nowrap">{pills(17)}</div>
</div>
{device_html}
""", out, 1024, 500)


def main():
    for lang in LANGS:
        caps = CAPTIONS[lang]
        m = MOBILE / 'fastlane/metadata/android' / lang / 'images'
        t = TV / 'fastlane/metadata/android' / lang / 'images'
        for d in (m, t):
            if d.exists():
                shutil.rmtree(d)

        raw = MOBILE / 'app/build/store-raw/phone' / lang
        for i, name in enumerate(PHONE_SHOTS):
            phone_shot(raw / f'{name}.png', caps[i], m / 'phoneScreenshots' / f'{i + 1}.png')
        raw = MOBILE / 'app/build/store-raw/tablet' / lang
        for i, name in enumerate(TABLET_SHOTS):
            tablet_shot(raw / f'{name}.png', caps[i], m / 'tenInchScreenshots' / f'{i + 1}.png')
        shutil.copytree(m / 'tenInchScreenshots', m / 'sevenInchScreenshots')

        # Présentation mobile : le lecteur, dans un téléphone qui sort du cadre en bas
        player = MOBILE / 'app/build/store-raw/phone' / lang / '2_player.png'
        pw = 300; ph = round((pw - 20) * 2856 / 1280) + 20
        feature_graphic(caps[0], f"""<div class="device" style="--bezel:10px;--radius:44px;left:640px;top:48px;width:{pw}px;height:{ph}px;transform:rotate(-4deg)"><img src="{uri(player)}"></div>""",
                        m / 'featureGraphic.png')
        render(f'<div style="position:absolute;inset:0;background:#000">{icon_svg(512)}</div>', m / 'icon.png', 512, 512)
        # La Play Console demande une icône PNG 32 bits (avec canal alpha)
        from PIL import Image
        Image.open(m / 'icon.png').convert('RGBA').save(m / 'icon.png')

        # TV : captures telles quelles (plein écran 1920x1080), présentation, bannière, icône
        raw = TV / 'app/build/store-raw/tv' / lang
        for i, name in enumerate(TV_SHOTS):
            out = t / 'tvScreenshots' / f'{i + 1}.png'
            out.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy(raw / f'{name}.png', out)
        home = raw / '1_home.png'
        feature_graphic(TV_HEADLINE[lang], f"""<div class="device" style="--bezel:10px;--radius:18px;left:560px;top:96px;width:620px;height:{round(600 * 9 / 16) + 20}px"><img src="{uri(home)}"></div>""",
                        t / 'featureGraphic.png')
        render(f"""<div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;gap:56px">
{icon_svg(232, .62, tile=True)}{wordmark(150)}</div>""", t / 'tvBanner.png', 1280, 720)
        shutil.copy(m / 'icon.png', t / 'icon.png')
        print(lang, 'ok')


if __name__ == '__main__':
    main()
