# Maquettes des indices visuels des giga-structures (fiches validées le 3 déc. 2026 : l'histoire passe seulement par ce qu'on voit).
# Quatre vignettes rapprochées : ce qu'on ajoute à chaque giga-structure déjà dans le mod.
import sys, os, math
ICI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(ICI, '../lot29')); sys.path.insert(0, os.path.join(ICI, '../lot28'))
os.chdir(os.path.join(ICI, '../lot29'))
import commun
from commun import V, PAL, patiner, rendre, terrain
commun.S = sys.argv[1] if len(sys.argv) > 1 else commun.S
PAL.update({"planche": (150, 115, 70), "sac": (175, 155, 110), "violet": (110, 50, 140), "chaine": (60, 62, 68), "paratonnerre": (200, 120, 70),
            "plaque": (215, 185, 95), "siege": (120, 40, 36), "pupitre": (95, 70, 45), "carte": (225, 215, 180), "caisse": (150, 110, 65),
            "tambour": (90, 70, 50)})

# ---------------------------------------------------------------- titan : paratonnerres de fortune et barricades réfractaires à ses pieds
def titan():
    v = V()
    v.boite(0, 16, 1, 8, -12, 12, "bloc"); v.boite(0, 16, 8, 10, -4, 12, "cisele")           # le pied du colosse
    for y in range(10, 34): v.cylindre('y', (8, 4), 7, y, y, "bloc")                         # le tibia
    for (x, z, h) in ((-14, -14, 26), (26, -18, 30), (-10, 22, 24)):                         # mâts de fortune : tuyaux et cornières
        for y in range(1, h): v[(x, y, z)] = "fer"
        v[(x, h, z)] = "paratonnerre"; v[(x, h + 1, z)] = "paratonnerre"
        for k in range(0, 3): v[(x + 1, 1 + k * 8, z)] = "planche"                           # haubans cloués
        v.ligne((x, h - 2, z), (8, 30, 4), .3, "chaine")                                      # câble tendu vers la jambe
    for x in range(-22, 30, 2):                                                               # barricade : planches, sacs, chevaux de frise
        z = -24 + int(3 * math.sin(x / 5))
        v[(x, 1, z)] = "sac" if x % 4 else "planche"; v[(x, 2, z)] = "sac" if x % 6 else "planche"
        if x % 8 == 0: v.ligne((x - 1, 1, z - 2), (x + 1, 4, z + 2), .3, "planche"); v.ligne((x + 1, 1, z - 2), (x - 1, 4, z + 2), .3, "planche")
    for (x, z) in ((-18, -23), (22, -22)):                                                    # fanions réfractaires
        for y in range(1, 7): v[(x, y, z)] = "planche"
        v[(x + 1, 6, z)] = "violet"; v[(x + 1, 5, z)] = "violet"; v[(x + 2, 6, z)] = "violet"
    v.boite(-6, -2, 1, 2, 2, 4, "caisse")                                                     # caisses de munitions vides
    return v

# ---------------------------------------------------------------- rouage : câbles de levage rompus au moyeu, matricule « Cœur »
def rouage():
    v = V()
    for x in range(-14, 15):
        for y in range(-14, 15):
            r = math.hypot(x, y)
            if r < 14.5: v[(x, y + 30, 0)] = "cut"; v[(x, y + 30, 1)] = "cut"
            if r < 9: v[(x, y + 30, -1)] = "bloc"
            if r < 3: v[(x, y + 30, -2)] = "fer"
    for x in range(-4, 5): v[(x, 23, -2)] = "plaque"                                          # plaque de matricule rivetée
    for x in range(-4, 5): v[(x, 22, -2)] = "plaque"
    for (x, y) in ((-10, 40), (10, 40)):                                                      # œillets de levage
        v.boite(x - 1, x + 1, y, y + 2, -2, -1, "cisele")
    for y in range(4, 40): v[(-10, y, -3)] = "chaine"                                         # un câble pend jusqu'au sol
    for y in range(31, 40): v[(10, y, -3)] = "chaine"                                         # l'autre, rompu net
    v.ligne((-10, 4, -3), (-22, 1, -8), .3, "chaine")
    for x in range(-24, 24):
        for z in range(-12, 8): v.setdefault((x, 0, z), "herbe")
    return v

# ---------------------------------------------------------------- dirigeable : nacelle rangée en ordre, aucun combat
def nacelle():
    v = V()
    v.boite(0, 30, 0, 0, -6, 6, "cut")                                                        # plancher (toit ôté pour la vue)
    for x in range(0, 31):
        for z in (-6, 6):
            for y in (1, 2, 3): v[(x, y, z)] = "verre" if y == 2 and x % 3 else "bloc"
    for z in range(-6, 7):
        for y in (1, 2, 3): v[(0, y, z)] = "bloc"; v[(30, y, z)] = "verre"
    for z in (-3, 0, 3): v[(27, 1, z)] = "pupitre"; v[(26, 1, z)] = "siege"                  # postes de pilotage, sièges rangés
    v.boite(12, 16, 1, 1, -1, 1, "pupitre"); v.boite(12, 16, 2, 2, -1, 1, "carte")            # table des cartes, cartes étalées
    for x in (10, 18): v[(x, 1, 0)] = "siege"
    for x in range(2, 8): v[(x, 1, -5)] = "caisse"; v[(x, 1, 5)] = "caisse"                   # caisses arrimées en rangs
    for x in range(2, 8, 2): v[(x, 2, -5)] = "caisse"
    v[(4, 1, 0)] = "chaine"; v[(4, 2, 0)] = "chaine"                                          # parachutes encore pendus
    return v

# ---------------------------------------------------------------- foreuse : les câbles du puits filent vers le bas
def foreuse():
    v = V()
    for y in range(-40, 0):
        for x in range(-9, 10):
            for z in range(-9, 10):
                r = math.hypot(x, z)
                if 7.5 < r < 9.5 and (z > -2): v[(x, y, z)] = "pierre" if y % 16 else "cisele"
    for x in range(-9, 10):
        for z in range(-9, 10):
            if 7.5 < math.hypot(x, z) < 11: v[(x, 0, z)] = "cisele"
    for (x, z) in ((-3, 2), (3, 2), (0, -3)):                                                 # trois câbles qui disparaissent dans le noir
        for y in range(-40, 18): v[(x, y, z)] = "chaine"
    v.cylindre('z', (16, 4), 4, 10, 14, "tambour"); v.cylindre('z', (16, 4), 4.4, 9, 9, "cisele")   # tambour de treuil
    v.ligne((16, 8, 12), (0, 18, 2), .3, "chaine"); v.boite(-1, 1, 18, 19, -1, 3, "fer")      # renvoi vers la poulie
    for x in range(-14, 24):
        for z in range(-14, 16):
            if math.hypot(x, z) >= 9.5: v.setdefault((x, 0, z), "herbe")
    return v

S = commun.S
for nom, f, titre, sous, l, T in (
        ("indice_titan.png", titan, "Titan : abattu par la révolte",
         "Trois paratonnerres de fortune reliés à sa jambe par des câbles, barricade réfractaire en arc (planches, sacs, chevaux de frise), fanions violets", 210, 9),
        ("indice_rouage.png", rouage, "Rouage géant : lâché par le convoi aérien",
         "Œillets de levage au moyeu, un câble pend jusqu'au sol, l'autre rompu net ; plaque de matricule rivetée « CŒUR · ROUE 7 »", 200, 9),
        ("indice_nacelle.png", nacelle, "Dirigeable : un départ en ordre",
         "Nacelle vue de dessus : sièges rangés aux postes, cartes étalées sur la table, caisses arrimées en rangs, rien de brisé", 210, 14),
        ("indice_foreuse.png", foreuse, "Foreuse : les câbles filent vers le bas",
         "Trois câbles descendent dans le noir du puits depuis la poulie ; tambour de treuil au bord, comme aux stations de capsules", 210, 9)):
    v = V(patiner(f(), sol=0, haut=40, trous=0))
    rendre(v, nom, titre, sous=sous, lacet=l, tangage=24, T=T)
