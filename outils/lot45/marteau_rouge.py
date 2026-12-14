"""Lot 45 : couche lumineuse de la tête rouge du marteau-pilon (mode 5 × 5).
Garde la texture de Liam intacte ; écrit à côté airain_steam_hammer_red_glow.png : seulement les pixels rouges de la tête,
qui respirent doucement entre leur teinte et un rouge plus chaud (8 images interpolées). Le modèle les rend en pleine lumière.
Lancer depuis la racine du dépôt : python3 outils/lot45/marteau_rouge.py
"""
import json, math
from PIL import Image
T = 'src/main/resources/assets/airain/textures/item/'
src = Image.open(T + 'airain_steam_hammer_red.png').convert('RGBA')
def rouge(c): r, g, b, a = c; return a and r > 70 and r > g * 1.6 and r > b * 1.4
frames = []
for i in range(8):
    k = 0.5 - 0.5 * math.cos(i / 8 * 2 * math.pi)
    im = Image.new('RGBA', src.size, (0, 0, 0, 0)); px = im.load(); s = src.load()
    for y in range(src.size[1]):
        for x in range(src.size[0]):
            if rouge(s[x, y]):
                r, g, b, a = s[x, y]
                px[x, y] = (min(255, int(r + (255 - r) * 0.35 * k)), min(255, int(g + 70 * k)), min(255, int(b + 25 * k)), 255)
    frames.append(im)
out = Image.new('RGBA', (src.size[0], src.size[1] * 8))
for i, f in enumerate(frames): out.paste(f, (0, src.size[1] * i))
out.save(T + 'airain_steam_hammer_red_glow.png')
json.dump({'animation': {'frametime': 4, 'interpolate': True}}, open(T + 'airain_steam_hammer_red_glow.png.mcmeta', 'w'), indent=1)
M = 'src/main/resources/assets/airain/models/item/airain_steam_hammer_red.json'
json.dump({'loader': 'neoforge:item_layers', 'parent': 'minecraft:item/handheld',
           'textures': {'layer0': 'airain:item/airain_steam_hammer_red', 'layer1': 'airain:item/airain_steam_hammer_red_glow'},
           'neoforge_data': {'layers': {'1': {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}}}},
          open(M, 'w'), indent=1)
print('tête rouge lumineuse écrite')
