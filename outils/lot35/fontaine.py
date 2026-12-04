# Maquette : fontaine d'airain refaite (3 × 3 blocs). 1 cube = 1 pixel de bloc (1/16).
# Tout est octogonal : socle, margelle, fond et eau suivent la même forme ; plus de texture dorée manquante.
import math, sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lot28"))
from vue import vue
v = {}
def octo(x, z, r): return max(abs(x), abs(z), (abs(x) + abs(z)) / math.sqrt(2)) <= r
C = 23.5  # centre de la fontaine en pixels (3 blocs = 48 px)
for x in range(48):
    for z in range(48):
        X, Z = x - C, z - C
        # socle octogonal de marbre noir, 2 px
        if octo(X, Z, 24): v[(x, 0, z)] = v[(x, 1, z)] = "noir"
        # fond du bassin fermé (marbre en dalles) sous toute l'eau
        if octo(X, Z, 21): v[(x, 2, z)] = "dalles"
        # margelle : anneau de marbre blanc, couronné d'une bande d'airain
        if octo(X, Z, 23.5) and not octo(X, Z, 20.5):
            for y in range(2, 9): v[(x, y, z)] = "marbre"
            v[(x, 9, z)] = "airain_bande"
        # eau qui épouse l'octogone, à 1 px sous la margelle
        elif octo(X, Z, 20.5) and not octo(X, Z, 3.5): v[(x, 7, z)] = "eau"
        # colonne cannelée d'airain
        if octo(X, Z, 3.5):
            for y in range(3, 24): v[(x, y, z)] = "airain_cannele" if (x + z) % 3 else "airain"
        # vasque : coupe octogonale d'airain, évasée, avec son eau
        r = None
        for y, ri in ((22, 6), (23, 8), (24, 10), (25, 11)):
            if octo(X, Z, ri) and not octo(X, Z, ri - 1.5) or (y == 22 and octo(X, Z, ri)): v[(x, y, z)] = "airain"
        if octo(X, Z, 9.5) and not octo(X, Z, 2): v[(x, 25, z)] = "eau"
        # bouton du jet
        if octo(X, Z, 1.5):
            for y in range(24, 29): v[(x, y, z)] = "airain_bande"
# quatre filets d'eau de la vasque au bassin
for (dx, dz) in ((11.5, 0), (-11.5, 0), (0, 11.5), (0, -11.5)):
    x, z = round(C + dx * 1.02), round(C + dz * 1.02)
    for y in range(8, 25): v[(x, y, z)] = "jet"
PAL = {"noir": (40, 40, 46), "dalles": (210, 206, 198), "marbre": (236, 232, 224), "airain_bande": (196, 120, 70),
       "eau": (70, 120, 200), "airain_cannele": (170, 98, 58), "airain": (186, 110, 64), "jet": (150, 190, 235)}
ICI = "/mnt/project-files/modpack/maquettes/"
vue(v, PAL, ICI + "fontaine_v2_vue.png", lacet=30, tangage=35, T=9, titre="Fontaine v2")
# coupe : moitié retirée, pour montrer le fond fermé et l'eau dans la forme
coupe = {k: m for k, m in v.items() if k[2] <= 24}
vue(coupe, PAL, ICI + "fontaine_v2_coupe.png", lacet=0, tangage=12, T=9, titre="En coupe")
