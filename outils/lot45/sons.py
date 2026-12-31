"""Lot 45 : les sons propres du mod (sounds.json). Pour l'instant, chacun reprend un son du jeu de base,
réglé (hauteur, volume). Pour mettre ses propres bruitages : déposer un .ogg dans assets/airain/sounds/
et remplacer le « name » de l'entrée par « airain:<fichier sans .ogg> ». Les sous-titres sont dans les fichiers de langue.
Lancer depuis la racine du dépôt : python3 outils/lot45/sons.py
"""
import json
A = 'src/main/resources/assets/airain/'
SONS = {
    # identifiant : (fichier du jeu de base, hauteur, volume, sous-titre fr, sous-titre en)
    'steam_hammer.mode_on':  ('tile/piston/out', 0.8, 0.6, 'Le marteau-pilon passe en 5 × 5', 'Steam hammer switches to 5 × 5'),
    'steam_hammer.mode_off': ('tile/piston/in', 1.1, 0.6, 'Le marteau-pilon repasse en 3 × 3', 'Steam hammer switches to 3 × 3'),
    'steam_hammer.hiss':     ('random/fizz', 0.7, 0.4, 'Jet de vapeur', 'Steam hisses'),
    'steam_hammer.heavy':    ('random/anvil_land', 0.5, 0.5, 'Coup lourd du marteau-pilon', 'Steam hammer slams'),
    'blast_furnace.pour':    ('mob/ghast/fireball4', 0.6, 0.35, 'Coulée du haut-fourneau', 'Blast furnace pours'),
    'weapon.judgement':      ('random/explode1', 1.7, 0.7, "Jugement : l'épée du ciel tombe", 'Judgement strikes'),
    'weapon.dawn':           ('item/trident/riptide1', 1.5, 0.8, "Ruée de l'Aube", 'Dawn dash'),
    'weapon.toll':           ('block/bell/bell_use01', 0.5, 0.8, 'Le Glas résonne', 'The Knell tolls'),
    'chalk_line.snap':       ('random/click', 0.7, 0.9, 'Le cordeau claque', 'Chalk line snaps'),
}
d = {}
for k, (f, p, v, fr, en) in SONS.items():
    d[k] = {'subtitle': 'subtitles.airain.' + k, 'sounds': [{'name': 'minecraft:' + f, 'pitch': p, 'volume': v}]}
json.dump(d, open(A + 'sounds.json', 'w'), indent=1, ensure_ascii=False)
for lang, i in (('fr_fr', 3), ('en_us', 4)):
    p = A + f'lang/{lang}.json'; l = json.load(open(p))
    for k, t in SONS.items(): l['subtitles.airain.' + k] = t[i]
    json.dump(l, open(p, 'w'), indent=1, ensure_ascii=False)
print('\n'.join(SONS))
