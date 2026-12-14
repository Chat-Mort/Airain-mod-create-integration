"""Lot 45 : textures des particules du mod (8 × 8, plusieurs images par particule) et leurs définitions.
Lancer depuis la racine du dépôt : python3 outils/lot45/particules.py
"""
import json, math, os
from PIL import Image

A = 'src/main/resources/assets/airain/'
os.makedirs(A + 'textures/particle', exist_ok=True)
os.makedirs(A + 'particles', exist_ok=True)


def disque(n, r, coeur, bord, halo=None, bruit=0.0, graine=0):
    import random
    rnd = random.Random(graine)
    im = Image.new('RGBA', (n, n), (0, 0, 0, 0)); px = im.load(); c = (n - 1) / 2
    for y in range(n):
        for x in range(n):
            d = math.hypot(x - c, y - c) + (rnd.random() - 0.5) * bruit
            if d <= r * 0.55: px[x, y] = coeur
            elif d <= r: px[x, y] = bord
            elif halo and d <= r + 1: px[x, y] = halo
    return im


def ecrire(nom, images):
    noms = []
    for i, im in enumerate(images):
        im.save(A + f'textures/particle/{nom}_{i}.png'); noms.append(f'airain:{nom}_{i}')
    with open(A + f'particles/{nom}.json', 'w') as f: json.dump({'textures': noms}, f, indent=1)


# étincelle : étoile dorée à 4 branches qui se referme en point
etincelles = []
for k, (bras, c) in enumerate(((3, (255, 248, 200, 255)), (3, (255, 220, 120, 255)), (2, (255, 190, 70, 255)), (1, (240, 150, 40, 255)))):
    im = Image.new('RGBA', (8, 8), (0, 0, 0, 0)); px = im.load()
    for i in range(-bras, bras + 1):
        a = 255 if abs(i) < bras else 150
        px[3 + i, 3] = c[:3] + (a,); px[3, 3 + i] = c[:3] + (a,)
    px[3, 3] = (255, 255, 240, 255)
    if bras >= 2:
        for dx, dy in ((1, 1), (-1, -1), (1, -1), (-1, 1)): px[3 + dx, 3 + dy] = c[:3] + (120,)
    etincelles.append(im)
ecrire('spark', etincelles)

# vapeur : bouffée blanche qui s'effiloche
ecrire('steam', [disque(8, r, (250, 250, 250, 220), (225, 230, 235, a), bruit=b, graine=i)
                 for i, (r, a, b) in enumerate(((2.2, 200, 0.4), (3.0, 170, 0.8), (3.5, 130, 1.2), (3.8, 90, 1.6), (3.9, 55, 2.0), (4.0, 30, 2.4)))])

# goutte de métal en fusion : perle blanche-jaune au cœur, bord orange, halo rouge
ecrire('molten_drop', [disque(8, r, (255, 245, 190, 255), (255, 150, 40, 255), (200, 50, 20, 140))
                       for r in (2.0, 1.8, 1.6)])

# bulle : anneau d'eau claire, reflet en haut à gauche, éclate à la fin
bulles = []
for i, r in enumerate((1.6, 2.2, 2.8, 3.2)):
    im = Image.new('RGBA', (8, 8), (0, 0, 0, 0)); px = im.load(); c = 3.5
    for y in range(8):
        for x in range(8):
            d = math.hypot(x - c, y - c)
            if r - 1 < d <= r: px[x, y] = (170, 215, 255, 220 if i < 3 else 120)
            elif d <= r - 1: px[x, y] = (120, 180, 240, 60)
    if i < 3: px[int(c - r / 2), int(c - r / 2)] = (255, 255, 255, 255)
    bulles.append(im)
ecrire('bubble', bulles)
# paillette d'or : petit losange qui scintille (2 images)
p1 = Image.new('RGBA', (8, 8), (0, 0, 0, 0)); q = p1.load()
for x, y in ((3, 2), (2, 3), (3, 3), (4, 3), (3, 4)): q[x, y] = (255, 226, 130, 255)
q[3, 3] = (255, 252, 230, 255)
p2 = Image.new('RGBA', (8, 8), (0, 0, 0, 0)); q = p2.load(); q[3, 3] = (255, 236, 160, 255)
ecrire('gold_mote', [p1, p2])

# fumée de l'Écho : comme la vapeur, en blanc pur (la teinte cyan est donnée par le jeu)
ecrire('echo_wisp', [disque(8, r, (255, 255, 255, 230), (255, 255, 255, a), bruit=b, graine=10 + i)
                     for i, (r, a, b) in enumerate(((2.0, 210, 0.6), (2.8, 170, 1.0), (3.4, 120, 1.4), (3.8, 70, 2.0)))])

# pétale d'aube : petite goutte allongée en biais, blanche (teintée rose ou orangée par le jeu)
pet = []
for k in range(2):
    im = Image.new('RGBA', (8, 8), (0, 0, 0, 0)); q = im.load()
    pts = ((2, 5), (3, 4), (4, 3), (5, 2), (3, 5), (4, 4), (5, 3)) if k == 0 else ((3, 4), (4, 3), (4, 4))
    for x, y in pts: q[x, y] = (255, 255, 255, 255)
    q[4, 3] = (255, 255, 255, 255); pet.append(im)
ecrire('dawn_petal', pet)
print('particules écrites')
