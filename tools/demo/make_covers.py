"""Pochettes et portraits du mode démo, dessinés ici (aucune image extérieure).

    python -X utf8 tools/demo/make_covers.py

Écrit des JPEG de 600 × 600 dans app/src/main/assets/demo/ (covers/ et artists/).
Le même dossier sert aux autres apps RustMusic (TV, Apple) : ne pas changer les noms.
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

S = 600
ROOT = os.path.join(os.path.dirname(__file__), '..', '..', 'app', 'src', 'main', 'assets', 'demo')


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def vgradient(top, bottom, size=S):
    img = Image.new('RGB', (size, size))
    d = ImageDraw.Draw(img)
    for y in range(size):
        d.line([(0, y), (size, y)], fill=lerp(top, bottom, y / (size - 1)))
    return img


def grain(img, amount=10, seed=1):
    rnd = random.Random(seed)
    noise = Image.new('L', img.size)
    noise.putdata([128 + rnd.randint(-amount, amount) for _ in range(img.size[0] * img.size[1])])
    return Image.composite(img, Image.blend(img, Image.merge('RGB', (noise,) * 3), 0.5), Image.new('L', img.size, 235))


def glow(img, xy, r, color, blur, alpha=255):
    layer = Image.new('RGBA', img.size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).ellipse([xy[0] - r, xy[1] - r, xy[0] + r, xy[1] + r], fill=color + (alpha,))
    layer = layer.filter(ImageFilter.GaussianBlur(blur))
    img.paste(layer, (0, 0), layer)


def save(img, folder, name):
    os.makedirs(os.path.join(ROOT, folder), exist_ok=True)
    img.convert('RGB').save(os.path.join(ROOT, folder, name), 'JPEG', quality=86, optimize=True, progressive=True)


# ─── Albums ───

def marees():
    img = vgradient((12, 52, 70), (6, 16, 32))
    glow(img, (420, 170), 70, (230, 240, 225), 6)
    glow(img, (420, 170), 140, (120, 190, 200), 60, 90)
    d = ImageDraw.Draw(img, 'RGBA')
    for i in range(14):
        y0 = 330 + i * 20
        pts = [(x, y0 + 10 * math.sin(x / 55 + i * 0.9) + 4 * math.sin(x / 17 + i)) for x in range(0, S + 10, 10)]
        d.line(pts, fill=(170, 225, 230, 40 + i * 9), width=2)
    return grain(img, seed=11)


def aurores():
    img = vgradient((8, 12, 30), (18, 20, 48))
    layer = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for i, color in enumerate([(60, 230, 160), (120, 90, 230), (40, 200, 220)]):
        for x in range(0, S, 3):
            h = 180 + 90 * math.sin(x / 70 + i * 2.1) + 40 * math.sin(x / 23 + i)
            top = 90 + 50 * math.sin(x / 110 + i)
            d.line([(x, top), (x, top + h)], fill=color + (120,), width=3)
    layer = layer.filter(ImageFilter.GaussianBlur(12))
    # Deux passes : un voile plus franc
    img.paste(layer, (0, 0), layer)
    img.paste(layer, (0, 0), layer)
    d = ImageDraw.Draw(img)
    rnd = random.Random(4)
    for _ in range(90):
        x, y = rnd.randint(0, S), rnd.randint(0, S)
        d.point((x, y), fill=(255, 255, 255))
    d.polygon([(0, 600), (0, 470), (120, 430), (210, 470), (330, 410), (450, 480), (600, 440), (600, 600)], fill=(6, 8, 18))
    return grain(img, seed=12)


def cafe():
    img = vgradient((242, 196, 140), (214, 120, 76))
    glow(img, (150, 130), 160, (255, 236, 190), 70, 160)
    d = ImageDraw.Draw(img, 'RGBA')
    d.ellipse([140, 400, 460, 470], fill=(250, 240, 225, 255))
    d.rounded_rectangle([200, 270, 400, 440], 40, fill=(245, 236, 222, 255))
    d.ellipse([380, 310, 460, 390], outline=(245, 236, 222, 255), width=18)
    d.ellipse([214, 262, 386, 300], fill=(92, 52, 30, 255))
    for k in range(3):
        x0 = 250 + k * 50
        pts = [(x0 + 14 * math.sin(t / 14 + k), 240 - t) for t in range(0, 120, 4)]
        d.line(pts, fill=(255, 255, 255, 120), width=6)
    return grain(img, 14, seed=13)


def pluie():
    img = vgradient((16, 24, 46), (30, 18, 50))
    rnd = random.Random(7)
    for _ in range(26):
        color = rnd.choice([(255, 90, 160), (60, 200, 255), (255, 200, 80), (140, 110, 255)])
        glow(img, (rnd.randint(0, S), rnd.randint(250, S)), rnd.randint(14, 40), color, rnd.randint(8, 18), 150)
    d = ImageDraw.Draw(img, 'RGBA')
    for _ in range(170):
        x, y = rnd.randint(-50, S), rnd.randint(-50, S)
        n = rnd.randint(20, 60)
        d.line([(x, y), (x + n * 0.25, y + n)], fill=(200, 220, 255, rnd.randint(40, 110)), width=1)
    return grain(img, seed=14)


def neons():
    img = vgradient((24, 6, 48), (90, 16, 90))
    sun = vgradient((255, 214, 90), (255, 60, 140), 260)
    mask = Image.new('L', (260, 260), 0)
    md = ImageDraw.Draw(mask)
    md.ellipse([0, 0, 259, 259], fill=255)
    for i in range(6):
        y = 150 + i * 20
        md.rectangle([0, y, 260, y + 4 + i * 2], fill=0)
    glow(img, (300, 250), 160, (255, 80, 160), 50, 120)
    img.paste(sun, (170, 120), mask)
    d = ImageDraw.Draw(img, 'RGBA')
    d.rectangle([0, 380, S, S], fill=(12, 4, 28, 255))
    for i in range(12):
        y = 380 + (i / 11) ** 2 * 220
        d.line([(0, y), (S, y)], fill=(255, 60, 200, 200), width=2)
    for k in range(-12, 13):
        d.line([(300 + k * 18, 380), (300 + k * 90, 620)], fill=(255, 60, 200, 200), width=2)
    return grain(img, 8, seed=15)


def orbite():
    img = vgradient((4, 6, 14), (14, 10, 30))
    d = ImageDraw.Draw(img)
    rnd = random.Random(9)
    for _ in range(160):
        v = rnd.randint(120, 255)
        d.point((rnd.randint(0, S), rnd.randint(0, S)), fill=(v, v, v))
    glow(img, (300, 320), 200, (80, 120, 255), 70, 110)
    planet = vgradient((120, 200, 255), (40, 30, 120), 300)
    mask = Image.new('L', (300, 300), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, 299, 299], fill=255)
    shade = Image.new('L', (300, 300), 0)
    ImageDraw.Draw(shade).ellipse([60, -40, 360, 260], fill=255)
    shade = shade.filter(ImageFilter.GaussianBlur(40))
    planet = Image.composite(planet, Image.new('RGB', (300, 300), (10, 10, 30)), shade)
    img.paste(planet, (150, 170), mask)
    ring = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(ring).ellipse([60, 270, 540, 370], outline=(230, 220, 255, 200), width=6)
    ImageDraw.Draw(ring).rectangle([150, 270, 450, 318], fill=(0, 0, 0, 0))
    img.paste(ring, (0, 0), ring)
    return grain(img, 8, seed=16)


def etudes():
    img = vgradient((246, 240, 228), (232, 222, 204))
    d = ImageDraw.Draw(img, 'RGBA')
    for i in range(9):
        r = 60 + i * 34
        d.arc([300 - r, 360 - r, 300 + r, 360 + r], 200, 340, fill=(40, 36, 30, 60 + i * 15), width=3)
    keys_top = 430
    for i in range(15):
        x = 30 + i * 36
        d.rectangle([x, keys_top, x + 33, 570], fill=(252, 250, 244, 255), outline=(60, 54, 44, 255))
    for i in [0, 1, 3, 4, 5, 7, 8, 10, 11, 12]:
        x = 30 + i * 36 + 24
        d.rectangle([x, keys_top, x + 20, 515], fill=(28, 26, 24, 255))
    glow(img, (300, 200), 46, (200, 160, 80), 2)
    return grain(img, 6, seed=17)


# ─── Artistes (portraits abstraits) ───

def bokeh(seed, colors, bg):
    img = vgradient(bg[0], bg[1])
    rnd = random.Random(seed)
    for _ in range(16):
        glow(img, (rnd.randint(40, 560), rnd.randint(40, 560)), rnd.randint(30, 110), rnd.choice(colors), rnd.randint(25, 55), rnd.randint(80, 150))
    return img


def neon_layer(draw):
    """Un tracé lumineux : le trait net par-dessus son halo flou."""
    halo = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    draw(ImageDraw.Draw(halo), 16)
    halo = halo.filter(ImageFilter.GaussianBlur(12))
    sharp = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    draw(ImageDraw.Draw(sharp), 5)
    return halo, sharp


def nebuleuse():
    img = bokeh(21, [(60, 200, 210), (120, 90, 230), (40, 120, 200)], ((10, 30, 50), (8, 12, 30)))
    d = ImageDraw.Draw(img, 'RGBA')
    for i in range(160):
        a = i * 0.32
        r = 8 + i * 1.6
        x, y = 300 + r * math.cos(a), 300 + r * math.sin(a) * 0.8
        s = 2 + i / 50
        d.ellipse([x - s, y - s, x + s, y + s], fill=(220, 240, 255, 200 - i))
    return grain(img, seed=21)


def lampions():
    img = bokeh(22, [(255, 180, 90), (240, 110, 80), (255, 220, 150)], ((70, 40, 36), (30, 18, 24)))
    d = ImageDraw.Draw(img, 'RGBA')
    pts = [(x, 150 + 60 * math.sin(x / 190)) for x in range(-10, S + 20, 10)]
    d.line(pts, fill=(30, 20, 20, 255), width=3)
    for k, x in enumerate([90, 210, 330, 450, 560]):
        y = 150 + 60 * math.sin(x / 190)
        color = [(255, 170, 70), (255, 110, 80), (255, 210, 110)][k % 3]
        glow(img, (x, int(y) + 80), 90, color, 40, 150)
        d.line([(x, y), (x, y + 30)], fill=(30, 20, 20, 255), width=3)
        d.ellipse([x - 46, y + 30, x + 46, y + 140], fill=color + (255,))
        for dx in (-24, 0, 24):
            d.arc([x - 46 + abs(dx) // 2, y + 30, x + 46 - abs(dx) // 2, y + 140], 270 if dx < 0 else (90 if dx > 0 else 0), 90 if dx < 0 else (270 if dx > 0 else 360), fill=(200, 90, 40, 140), width=2)
    return grain(img, seed=22)


def orbitale():
    img = bokeh(23, [(255, 60, 160), (90, 80, 255), (255, 200, 80)], ((30, 8, 50), (10, 4, 24)))
    tri = [(300, 130), (470, 430), (130, 430), (300, 130)]
    halo, sharp = neon_layer(lambda d, w: d.line(tri, fill=(255, 80, 200, 255), width=w, joint='curve'))
    img.paste(halo, (0, 0), halo)
    img.paste(sharp, (0, 0), sharp)
    return grain(img, 8, seed=23)


def clara():
    img = bokeh(24, [(230, 200, 150), (200, 170, 220), (250, 240, 220)], ((96, 88, 82), (40, 36, 38)))
    d = ImageDraw.Draw(img, 'RGBA')
    for i in range(7):
        pts = [(x, 220 + i * 28 + 40 * math.sin(x / 95 + i * 0.5)) for x in range(-10, S + 20, 8)]
        d.line(pts, fill=(255, 250, 240, 90 + i * 20), width=3)
    return grain(img, 6, seed=24)


ALBUMS = {
    'marees-lentes.jpg': marees,
    'aurores.jpg': aurores,
    'cafe-du-matin.jpg': cafe,
    'pluie-sur-la-ville.jpg': pluie,
    'neons.jpg': neons,
    'orbite-basse.jpg': orbite,
    'etudes-pour-un-dimanche.jpg': etudes,
}

ARTISTS = {
    'nebuleuse-douce.jpg': nebuleuse,
    'les-lampions.jpg': lampions,
    'orbitale-84.jpg': orbitale,
    'clara-vent.jpg': clara,
}

if __name__ == '__main__':
    for name, draw in ALBUMS.items():
        save(draw(), 'covers', name)
    for name, draw in ARTISTS.items():
        save(draw(), 'artists', name)
    print('ok')
