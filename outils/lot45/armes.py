"""Lot 45 : couches animées des armes, ajoutées par-dessus les textures de Liam (qui ne changent pas).
  Empire (impériales) : un reflet de lumière court en biais sur la lame toutes les 3 secondes environ ;
  Écho (arcaniques)   : un liseré cyan qui respire autour de l'arme, lumineux dans le noir.
Écrit <arme>_shine.png / <arme>_halo.png (+ .mcmeta) et passe le modèle de l'objet au chargeur neoforge:item_layers
en gardant ses réglages d'affichage. Lancer depuis la racine du dépôt : python3 outils/lot45/armes.py
"""
import json, math
from PIL import Image
T = 'src/main/resources/assets/airain/textures/item/'
M = 'src/main/resources/assets/airain/models/item/'
EMPIRE = ['imperial_sword', 'imperial_katana', 'imperial_greatsword', 'imperial_twinblade', 'imperial_pickaxe', 'imperial_scepter']
ECHO = ['arcane_sword', 'arcane_katana', 'arcane_greatsword', 'arcane_twinblade', 'arcane_pickaxe', 'arcane_scepter']


def bande(images, nom, meta):
    w, h = images[0].size
    out = Image.new('RGBA', (w, h * len(images)))
    for i, im in enumerate(images): out.paste(im, (0, h * i))
    out.save(T + nom + '.png')
    json.dump({'animation': meta}, open(T + nom + '.png.mcmeta', 'w'), indent=1)


def reflet(nom):
    src = Image.open(T + nom + '.png').convert('RGBA'); n = src.size[0]; s = src.load()
    images = [Image.new('RGBA', (n, n), (0, 0, 0, 0))]               # image 0 : rien (la pause)
    etapes = 12
    for i in range(etapes):
        im = Image.new('RGBA', (n, n), (0, 0, 0, 0)); px = im.load()
        p = -n * 0.3 + (n * 1.6) * i / (etapes - 1)                   # la bande parcourt la diagonale bas-gauche → haut-droit
        for y in range(n):
            for x in range(n):
                if s[x, y][3] == 0: continue
                d = abs((x + (n - 1 - y)) - p)                        # distance à la diagonale
                if d < n * 0.09:
                    k = 1 - d / (n * 0.09)
                    px[x, y] = (255, 250, 225, int(200 * k))
        images.append(im)
    frames = [{'index': 0, 'time': 60}] + [{'index': i, 'time': 1} for i in range(1, etapes + 1)]
    bande(images, nom + '_shine', {'frames': frames})
    return nom + '_shine'


def halo(nom):
    src = Image.open(T + nom + '.png').convert('RGBA'); n = src.size[0]; s = src.load()
    bord = [(x, y) for y in range(n) for x in range(n) if s[x, y][3] == 0 and any(
        0 <= x + dx < n and 0 <= y + dy < n and s[x + dx, y + dy][3] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    images = []
    for i in range(8):
        k = 0.5 - 0.5 * math.cos(i / 8 * 2 * math.pi)
        im = Image.new('RGBA', (n, n), (0, 0, 0, 0)); px = im.load()
        for x, y in bord: px[x, y] = (56, 225, 232, int(60 + 150 * k))
        images.append(im)
    bande(images, nom + '_halo', {'frametime': 5, 'interpolate': True})
    return nom + '_halo'


def modele(nom, couche):
    m = json.load(open(M + nom + '.json'))
    m['loader'] = 'neoforge:item_layers'
    m['textures']['layer1'] = 'airain:item/' + couche
    m['render_types'] = {'minecraft:cutout': [0], 'minecraft:translucent': [1]}
    m['neoforge_data'] = {'layers': {'1': {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}}}
    json.dump(m, open(M + nom + '.json', 'w'), indent=1)


for a in EMPIRE: modele(a, reflet(a))
for a in ECHO: modele(a, halo(a))
print('couches des armes écrites')
