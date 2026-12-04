# Maquette : la forge à vapeur (plan impérial d'Auguste Ferrand), à côté du haut-fourneau.
# La coulée entre par la conduite, le répartiteur l'envoie vers trois sorties à manette :
# moule à lingots (chaîne de lingotières), moule à blocs (presse à vapeur), réserve d'airain liquide.
import sys; sys.path.insert(0, '../lot29')
from commun import *

def forge(interieur):
    v = V()
    # sol de la halle, dallé d'airain taillé
    v.boite(0, 18, 0, 0, 0, 10, "cut")
    # murs en briques réfractaires, ossature d'airain ciselé tous les 4 blocs
    v.boite(0, 18, 1, 7, 0, 10, "brique", creux=True)
    for x in range(1, 18):
        for z in range(1, 10): v.pop((x, 7, z), None)        # pas de plafond : la charpente porte le toit
    for x in (0, 6, 12, 18):
        for z in (0, 10):
            for y in range(1, 8): v[(x, y, z)] = "cisele"
    for z in (0, 5, 10):
        for y in range(1, 8): v[(0, y, z)] = v[(18, y, z)] = "cisele"
    # corniche et toit en ardoise à deux pans
    if not interieur:
        v.boite(-1, 19, 8, 8, -1, 11, "cisele")
        for k in range(0, 6):
            v.boite(-1, 19, 9 + k, 9 + k, k - 1, k - 1, "ardoise")
            v.boite(-1, 19, 9 + k, 9 + k, 11 - k, 11 - k, "ardoise")
        v.boite(-1, 19, 14, 14, 5, 5, "ardoise")
    # hautes fenêtres sur la façade (verre)
    for x in (3, 9, 15):
        for y in (3, 4, 5): v[(x, y, 0)] = v[(x, y, 10)] = "verre"
    # grande porte côté sortie
    for z in (4, 5, 6):
        for y in (1, 2, 3): v.pop((18, y, z), None)
    # la conduite qui arrive du haut-fourneau
    v.ligne((-5, 1, 5), (1, 1, 5), .6, "laiton")
    # ---- le répartiteur (cœur de la machine) : corps d'airain, dôme de laiton, trois vannes
    v.boite(2, 4, 1, 3, 4, 6, "bloc")
    v.boite(2, 4, 4, 4, 4, 6, "cisele")
    v[(3, 5, 5)] = "laiton"; v[(3, 6, 5)] = "manometre"
    # les trois manettes sur la façade du répartiteur, chacune avec sa pastille de couleur
    for z, c in ((4, "rouge"), (5, "jaune"), (6, "bleu")):
        v[(5, 2, z)] = "manette"; v[(5, 3, z)] = c
    # ---- sortie 1 (rouge) : chaîne de lingotières le long du mur nord
    v.ligne((3, 3, 4), (3, 3, 2), .4, "laiton")
    for x in range(4, 17):
        v[(x, 1, 2)] = "courroie"
        v[(x, 2, 2)] = "moule" if x % 2 else ("lingot" if x > 7 else "feu")
    v[(4, 3, 2)] = "laiton"; v[(3, 3, 3)] = "laiton"                                    # bec de coulée au-dessus de la première lingotière
    # ---- sortie 2 (jaune) : presse à vapeur au centre, moule à blocs dessous
    v.ligne((5, 1, 5), (7, 1, 5), .4, "laiton")
    v.boite(7, 9, 1, 1, 4, 6, "fer")                          # le moule
    v[(8, 2, 5)] = "feu"
    for x in (7, 9):
        for z in (4, 6):
            for y in range(2, 6): v[(x, y, z)] = "fer"        # colonnes de la presse
    v.boite(7, 9, 6, 6, 4, 6, "cisele")                       # chapeau
    v[(8, 5, 5)] = "fer"; v[(8, 4, 5)] = "fer"                 # le piston
    for x in range(10, 17): v[(x, 1, 5)] = "courroie"
    for x in (11, 14): v[(x, 2, 5)] = "bloc_airain"
    # ---- sortie 3 (bleu) : la réserve d'airain liquide, avec sa jauge
    v.ligne((3, 3, 6), (3, 3, 8), .4, "laiton")
    v.ligne((3, 3, 8), (6, 3, 8), .4, "laiton")
    v.cylindre('y', (8, 8), 1.6, 1, 6, "bloc")
    for y in range(2, 6): v[(8, y, 6)] = "verre" if y > 3 else "feu"   # le voyant de niveau
    v[(8, 7, 8)] = "cisele"; v[(7, 5, 7)] = "manometre"
    v.ligne((10, 2, 8), (12, 2, 8), .4, "laiton")              # départ vers les ateliers d'engrenages
    # ---- la chaudière qui donne la vapeur de la presse, et sa cheminée
    v.cylindre('x', (3, 8), 1.4, 13, 16, "bloc")
    v.boite(13, 13, 1, 2, 7, 9, "fer"); v[(13, 1, 8)] = "charbon"
    v.cylindre('y', (15, 8), .8, 4, 13 if not interieur else 7, "brique")
    v.ligne((14, 4, 8), (9, 4, 5), .3, "laiton")              # vapeur vers la presse
    # caisses de sortie et joueur pour l'échelle
    for z in (2, 5): v[(17, 1, z)] = "caisse"
    v[(17, 1, 8)] = "coffre"
    v[(1, 1, 7)] = v[(1, 2, 7)] = "joueur"
    # le haut-fourneau existant, simplifié, à gauche (creuset 5 × 5, cuve 3 × 3)
    v.boite(-10, -6, 0, 1, 3, 7, "brique")
    v.boite(-9, -7, 2, 4, 4, 6, "brique")
    v[(-6, 1, 5)] = "feu"
    v = patiner(v, sol=-80, haut=60)
    if interieur:
        return {p: m for p, m in v.items() if p[2] > 0 or p[1] == 0}
    return v

PAL2 = dict(PAL); PAL2.update({"brique": (118, 62, 48), "manometre": (230, 226, 210), "manette": (60, 60, 66), "rouge": (214, 60, 50),
    "jaune": (230, 170, 40), "bleu": (60, 140, 220), "courroie": (45, 45, 50), "moule": (80, 80, 88), "lingot": (215, 170, 70),
    "bloc_airain": (200, 150, 75), "caisse": (120, 85, 50), "coffre": (150, 100, 40)})
import vue as VU
from PIL import Image, ImageDraw, ImageFont
VU.vue(forge(False), PAL2, S + "forge_ext.png", lacet=210, tangage=28, T=22, titre="")
VU.vue(forge(True), PAL2, S + "forge_int.png", lacet=200, tangage=42, T=22, titre="")
a, b = Image.open(S + "forge_ext.png"), Image.open(S + "forge_int.png")
w = Image.new("RGB", (a.width + b.width + 20, max(a.height, b.height) + 40), (178, 206, 232)); w.paste(a, (0, 40)); w.paste(b, (a.width + 20, 40))
d = ImageDraw.Draw(w); f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 26)
d.text((20, 10), "Dehors", font=f, fill=(30, 30, 40))
d.text((a.width + 40, 10), "Dedans (toit et façade retirés)", font=f, fill=(30, 30, 40))
w.save(S + "forge_planche.png"); print(w.size)
