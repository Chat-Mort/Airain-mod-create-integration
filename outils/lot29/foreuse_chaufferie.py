# Avant/après : la salle des chaudières de la foreuse, meublée. Toit et mur sud retirés pour voir dedans.
# Chauffe arrêtée le jour 412 : foyers éteints, charbon encore en tas, la feuille de quart sur le pupitre du chauffeur.
import math
from commun import *

def batiment(meuble):
    v = V()
    v.boite(26, 48, 0, 0, -12, 12, "cut")
    v.boite(26, 48, 1, 16, -12, 12, "bloc", creux=True)
    for x in range(28, 47, 4):
        for y in (6, 7, 8, 11, 12, 13): v[(x, y, -12)] = "verre"
    for x in range(36, 39):
        for y in range(1, 5): v.pop((x, y, 12), None)
    v[(30, 1, 8)] = "coffre"
    if meuble:
        for cx in (32, 42):
            # chaudière couchée (corps d'airain, frettes ciselées), foyer en fonte à l'avant, fumée vers la cheminée
            v.cylindre('z', (cx, 6), 4.5, -7, 7, "bloc")
            for z in (-5, 0, 5): v.cylindre('z', (cx, 6), 5, z, z, "cisele")
            v.boite(cx - 3, cx + 3, 1, 5, -9, -8, "fer")
            for x in range(cx - 2, cx + 3):
                for y in (2, 3): v[(x, y, -10)] = "charbon" if (x + y) % 2 else "fer"
            v.cylindre('y', (cx, 0), 2, 11, 16, "bloc")
            v.boite(cx - 3, cx + 3, 0, 0, -8, 8, "cisele")
            # manomètre et soupape sur le dôme
            v[(cx, 11, -3)] = "laiton"; v[(cx, 12, -3)] = "manometre"
        # passerelle entre les deux dômes, échelle
        v.boite(35, 39, 9, 9, -6, 6, "cut")
        for y in range(1, 9): v[(37, y, 7)] = "echelle"
        # soute à charbon contre le mur nord, pelles
        for x in range(27, 47):
            for y in range(1, 4 - (abs(x - 37) // 7)):
                v[(x, y, 10)] = v[(x, y, 11)] = "charbon"
        # conduite de vapeur vers le derrick, le long du plafond
        v.ligne((27, 14, 0), (46, 14, 0), 1, "laiton")
        for cx in (32, 42): v.ligne((cx, 11, 0), (cx, 14, 0), .8, "laiton")
        # poste du chauffeur : pupitre, chaise, tableau des quarts ; tonneaux et caisses
        v[(28, 1, -6)] = "bois"; v[(28, 2, -6)] = "carte"; v[(29, 1, -6)] = "siege"
        for z in (-9, -8, -7): v[(27, 4, z)] = "tableau"
        for (x, z) in ((46, -10), (46, -9), (45, -10), (46, 9)): v[(x, 1, z)] = "caisse"
        v[(46, 2, -10)] = "caisse"
        # suspensions
        for x in (30, 37, 44): v[(x, 15, -4)] = "chaine"; v[(x, 14, -4)] = "lampe"
    v = patiner(v, sol=-30, haut=40)
    return {p: m for p, m in v.items() if p[2] > -12 and p[1] < 16}

PAL2 = dict(PAL); PAL2.update({"coffre": (150, 100, 40), "echelle": (160, 110, 60), "chaine": (60, 60, 66), "caisse": (120, 85, 50), "manometre": (230, 226, 210), "tableau": (40, 60, 50), "lampe": (250, 220, 140), "siege": (110, 50, 40), "carte": (235, 230, 215)})
import vue as VU
from PIL import Image
for nom, m in (("avant", False), ("apres", True)):
    VU.vue(batiment(m), PAL2, S + "chaufferie_%s.png" % nom, lacet=165, tangage=48, T=12, titre="")
a, b = Image.open(S + "chaufferie_avant.png"), Image.open(S + "chaufferie_apres.png")
w = Image.new("RGB", (a.width + b.width + 20, max(a.height, b.height)), (178, 206, 232)); w.paste(a, (0, 0)); w.paste(b, (a.width + 20, 0))
from PIL import ImageDraw, ImageFont
d = ImageDraw.Draw(w); f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 26)
d.text((20, 14), "Avant : vide", font=f, fill=(30, 30, 40)); d.text((a.width + 40, 14), "Après : meublée", font=f, fill=(30, 30, 40))
w.save("/mnt/project-files/modpack/maquettes/foreuse_chaufferie_avant_apres.png")
