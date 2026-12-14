"""Lot 45 (animations 2.0) : faces animées des cœurs des plans impériaux et du haut-fourneau en marche.

Lit les faces fixes (block/<id>_core_front.png) et écrit <id>_core_front_on.png (bande verticale d'images 16 × 16)
avec son .mcmeta. Seule la fenêtre du cœur (x 4-11, y 4-11) bouge ; le cadre d'airain reste celui de la face fixe.
Lancer depuis la racine du dépôt : python3 outils/lot45/coeurs_en_marche.py
"""
import json, math, os
from PIL import Image

T = 'src/main/resources/assets/airain/textures/block/'
X0, Y0, X1, Y1 = 4, 4, 11, 11          # intérieur de la fenêtre, bornes comprises


def bande(images, nom, frametime, interpoler=False):
    h = Image.new('RGBA', (16, 16 * len(images)))
    for i, im in enumerate(images): h.paste(im, (0, 16 * i))
    h.save(T + nom + '.png')
    meta = {'animation': {'frametime': frametime}}
    if interpoler: meta['animation']['interpolate'] = True
    with open(T + nom + '.png.mcmeta', 'w') as f: json.dump(meta, f, indent=1)


def melange(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)


def forge(base):
    """Barres de la coulée qui chauffent puis refroidissent, fond de fenêtre qui rougeoie."""
    out = []
    for i in range(8):
        t = 0.5 - 0.5 * math.cos(i / 8 * 2 * math.pi)
        im = base.copy(); px = im.load()
        for y in range(Y0, Y1 + 1):
            for x in range(X0, X1 + 1):
                c = px[x, y]
                if c[:3] == (60, 30, 20): px[x, y] = melange(c, (150, 45, 15), t * 0.8)          # fond
                elif c[:3] == (255, 150, 40): px[x, y] = melange(c, (255, 236, 160), t)          # barres
                elif c[:3] == (255, 220, 120): px[x, y] = melange(c, (255, 255, 230), t)         # cœur des barres
        out.append(im)
    bande(out, 'casting_hall_core_front_on', 3, True)


def lavoir(base):
    """La goutte se balance d'un pixel, des bulles montent dans la fenêtre."""
    fond = (160, 112, 52, 255)
    goutte = [(x, y, base.getpixel((x, y))) for y in range(Y0, Y1 + 1) for x in range(X0, X1 + 1)
              if base.getpixel((x, y))[:3] in ((48, 86, 170), (150, 190, 235))]
    bulles = [(5, 0), (10, 3), (7, 6)]
    out = []
    for i in range(12):
        im = base.copy(); px = im.load()
        for y in range(Y0, Y1 + 1):
            for x in range(X0, X1 + 1): px[x, y] = fond
        dy = [0, 0, -1, -1, 0, 0, 1, 1, 0, 0, -1, 0][i]
        for x, y, c in goutte:
            if Y0 <= y + dy <= Y1: px[x, y + dy] = c
        for bx, b0 in bulles:
            by = Y1 - ((i + b0) % 9)
            if Y0 <= by <= Y1 and px[bx, by] == fond: px[bx, by] = (190, 225, 255, 255)
        out.append(im)
    bande(out, 'washery_core_front_on', 3)


def presse(base):
    """La médaille d'or est frappée : elle s'écrase, s'illumine, puis revient."""
    or_, creux = (222, 178, 70), (120, 80, 30)
    out = []
    for i in range(10):
        im = base.copy(); px = im.load()
        if i == 6:                                         # coup : la médaille s'écrase d'un pixel vers le centre
            for y in range(Y0, Y1 + 1):
                for x in range(X0, X1 + 1):
                    c = base.getpixel((x, y))
                    if c[:3] == or_ and (y in (Y0, Y1) or x in (X0, X1)): px[x, y] = (160, 112, 52, 255)
        if i in (6, 7):                                    # éclat
            k = 1.0 if i == 6 else 0.5
            for y in range(Y0, Y1 + 1):
                for x in range(X0, X1 + 1):
                    c = px[x, y]
                    if c[:3] == or_: px[x, y] = melange(c, (255, 246, 200), k)
                    elif c[:3] == creux: px[x, y] = melange(c, (255, 210, 110), k * 0.6)
        out.append(im)
    bande(out, 'mint_core_front_on', 2)


def raffinerie(base):
    """L'huile monte dans le regard de l'alambic, puis redescend."""
    huile, reflet = (200, 125, 30), (245, 190, 80)
    niveaux = [0, 1, 2, 3, 4, 5, 6, 7, 8, 7, 6, 5, 4, 3, 2, 1]
    out = []
    for n in niveaux:
        im = base.copy(); px = im.load()
        for k in range(n):
            y = Y1 - k
            for x in range(X0, X1 + 1):
                c = px[x, y]
                px[x, y] = melange(c, reflet if k == n - 1 else huile, 0.85)
        out.append(im)
    bande(out, 'refinery_core_front_on', 3, True)


def gare(base):
    """L'aiguille du cadran fait le tour, le moyeu clignote en rouge."""
    blanc, encre = (236, 226, 200, 255), (40, 28, 22, 255)
    cx, cy = 7.5, 7.5
    out = []
    for i in range(16):
        im = base.copy(); px = im.load()
        for y in range(Y0 + 1, Y1):                        # efface l'ancienne aiguille (pixels sombres du centre)
            for x in range(X0 + 1, X1):
                if px[x, y][:3] == (60, 40, 30) and abs(x - cx) < 2.6 and abs(y - cy) < 2.6: px[x, y] = blanc
        a = i / 16 * 2 * math.pi - math.pi / 2
        for r in (0.5, 1.5, 2.5, 3.2):
            x, y = int(round(cx + math.cos(a) * r)), int(round(cy + math.sin(a) * r))
            if X0 <= x <= X1 and Y0 <= y <= Y1: px[x, y] = encre
        rouge = (200, 50, 58, 255) if i % 4 < 2 else (140, 30, 36, 255)
        for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)): px[x, y] = rouge
        out.append(im)
    bande(out, 'marshalling_yard_core_front_on', 4)


def fourneau():
    """Trou de coulée allumé qui respire, gueulard en fusion qui ondule."""
    for nom, ampl in (('blast_furnace_taphole_lit', 0.35), ('blast_furnace_hopper_top_lit', 0.25)):
        src = T + nom + '.png'
        base = Image.open(src).convert('RGBA')
        if base.size[1] > 16: continue          # déjà animée : ne pas relancer sur sa propre sortie (git checkout pour refaire)
        out = []
        for i in range(10):
            t = math.sin(i / 10 * 2 * math.pi)
            im = base.copy(); px = im.load()
            for y in range(16):
                for x in range(16):
                    r, g, b, a = px[x, y]
                    if r > 200 and g > 90 and b < 140:                # pixels chauds seulement
                        k = ampl * (t + 0.5 * math.sin((x + y + i) * 1.3)) / 1.5
                        tgt = (255, 250, 210) if k > 0 else (170, 40, 10)
                        px[x, y] = melange((r, g, b), tgt, abs(k))
            out.append(im)
        bande(out, nom, 3, True)


if __name__ == '__main__':
    for fn, nom in ((forge, 'casting_hall'), (lavoir, 'washery'), (presse, 'mint'), (raffinerie, 'refinery'), (gare, 'marshalling_yard')):
        fn(Image.open(T + nom + '_core_front.png').convert('RGBA'))
    fourneau()
    print('faces animées écrites')


# ---------------------------------------------------------------- modèles et états des cœurs (lit = en marche)
A = 'src/main/resources/assets/airain/'


def modeles_coeurs():
    for nom in ('washery', 'casting_hall', 'mint', 'refinery', 'marshalling_yard'):
        tex = {'front': f'airain:block/{nom}_core_front_on', 'side': 'airain:block/riveted_airain',
               'top': 'airain:block/chiseled_airain', 'particle': 'airain:block/riveted_airain'}
        faces = {d: {'texture': '#side', 'cullface': d} for d in ('east', 'south', 'west')}
        faces['up'] = {'texture': '#top', 'cullface': 'up'}
        faces['down'] = {'texture': '#top', 'cullface': 'down'}
        # la fenêtre du cœur en marche luit dans le noir
        faces['north'] = {'texture': '#front', 'cullface': 'north', 'neoforge_data': {'block_light': 15, 'sky_light': 15}}
        m = {'parent': 'minecraft:block/block', 'textures': tex,
             'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': faces}]}
        with open(A + f'models/block/{nom}_core_on.json', 'w') as f: json.dump(m, f, indent=1)
        v = {}
        for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for lit, suf in (('false', ''), ('true', '_on')):
                e = {'model': f'airain:block/{nom}_core{suf}'}
                if y: e['y'] = y
                v[f'facing={d},lit={lit}'] = e
        with open(A + f'blockstates/{nom}_core.json', 'w') as f: json.dump({'variants': v}, f, indent=1)


modeles_coeurs()
