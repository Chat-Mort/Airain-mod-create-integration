# Maquette : grand vitrail avec un vrai cadre d'airain (épaisseur visible de profil). 1 cube = 1/16 de bloc.
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lot28"))
from vue import vue
L, H = 48, 64          # 3 × 4 blocs
v = {}
for x in range(L):
    for y in range(H):
        bord = min(x, L - 1 - x, y, H - 1 - y)
        if bord < 3:
            # cadre d'airain de 3 px, 4 px d'épaisseur, avec une moulure (le bord extérieur dépasse de 1 px)
            for z in range(-2, 2 if bord else 3): v[(x, y, z)] = "cadre" if bord else "moulure"
        else:
            # le verre au milieu (1 px) et les plombs en saillie d'un pixel de chaque côté
            plomb = (x - 3) % 9 == 0 or (y - 3) % 10 == 0 or (x + y) % 15 == 0
            if plomb:
                for z in (-1, 0, 1): v[(x, y, z)] = "plomb"
            else:
                v[(x, y, 0)] = ("rouge", "or", "bleu", "vert")[((x // 9) + (y // 10)) % 4]
        # rivets sur la face du cadre
        if bord == 1 and (x + y) % 6 == 0: v[(x, y, -3)] = "rivet"; v[(x, y, 2)] = "rivet"
PAL = {"cadre": (186, 110, 64), "moulure": (150, 86, 50), "plomb": (60, 60, 66), "rivet": (210, 150, 90),
       "rouge": (190, 60, 50), "or": (225, 170, 60), "bleu": (60, 100, 190), "vert": (70, 150, 90)}
ICI = "/mnt/project-files/modpack/maquettes/"
vue(v, PAL, ICI + "vitrail_v2_face.png", lacet=25, tangage=10, T=7, titre="Vitrail : de face")
vue(v, PAL, ICI + "vitrail_v2_profil.png", lacet=82, tangage=10, T=7, titre="De profil")
