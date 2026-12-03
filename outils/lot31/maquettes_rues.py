# Maquettes des rues et des abords des avant-postes et des cités (3 déc. 2026).
# Mêmes contrats d'accroche qu'avant (largeur 5, façades à z=3/8 ou 4/14), on ajoute seulement de la hauteur pour les réverbères.
# Histoire : le monde s'est vidé d'un coup au Transfert ; la rue est restée en l'état (travaux interrompus, wagonnets à l'arrêt).
import sys, os
ICI = os.path.dirname(os.path.abspath(__file__))
# aides et palette des premières maquettes, sans relancer leurs rendus
_src = open(os.path.join(ICI, "maquettes_avant_poste.py"), encoding="utf-8").read().split("# ================================================================= LA GARE")[0]
exec(_src)
PAL.update({"grille": (52, 54, 58), "rayure2": (35, 35, 38), "plaque": (215, 185, 95), "tole": (95, 98, 104), "jauge": (235, 225, 190),
            "etabli": (120, 90, 60), "outil": (150, 150, 155), "sac": (175, 155, 110), "bac": (110, 70, 40), "sapin_f": (40, 82, 52),
            "palette": (160, 125, 80), "phare": (200, 60, 40)})

# ---------------------------------------------------------------- éléments de rue
def chaussee(v, x0, z0, L, rails=False):
    """Pavés au milieu, bordure d'airain ciselé, grilles d'égout tous les 6 blocs ; rails de wagonnet au centre."""
    for x in range(5):
        for z in range(L):
            m = "cisele" if x in (0, 4) else ("pavé" if (x + z) % 2 else "pavé2")
            if x == 1 and z % 6 == 3: m = "grille"
            v[(x0 + x, 0, z0 + z)] = m
    if rails:
        for z in range(1, L - 1): v[(x0 + 2, 0, z0 + z)] = "rail" if z % 2 else "traverse"

def reverbere(v, x, z, cote):
    """Fût d'airain, bras vers la chaussée, suspension patinée."""
    for y in range(1, 5): v[(x, y, z)] = "lampadaire"
    v[(x, 5, z)] = "cut"; v[(x + cote, 5, z)] = "fer"; v[(x + cote, 4, z)] = "lanterne"

def conduite(v, x, z0, L):
    """Conduite d'airain sur consoles, le long du trottoir, avec une vanne et un manomètre."""
    for z in range(1, L - 1): v[(x, 2, z0 + z)] = "laiton"
    for z in range(1, L - 1, 4): v[(x, 1, z0 + z)] = "fer"
    v[(x, 3, z0 + L // 2)] = "phare"; v[(x - 1, 2, z0 + L // 2 + 1)] = "jauge"

def rue(v, x0, z0, L, rails, tuyau, facades, lampes):
    chaussee(v, x0, z0, L, rails)
    if tuyau: conduite(v, x0 + 4, z0, L)
    for k, z in enumerate(lampes):            # réverbères en quinconce (côté conduite laissé libre)
        if k % 2 and not tuyau: reverbere(v, x0 + 4, z0 + z, -1)
        else: reverbere(v, x0, z0 + z, 1)
    for z in facades:                         # repères des façades (rien n'est posé là en jeu)
        v[(x0 - 1, 0, z0 + z)] = "tuf"; v[(x0 + 5, 0, z0 + z)] = "tuf"

def carrefour(v, x0, z0):
    for x in range(5):
        for z in range(5):
            d = max(abs(x - 2), abs(z - 2))
            v[(x0 + x, 0, z0 + z)] = "pavé" if d % 2 else "pavé2"
    v[(x0 + 2, 0, z0 + 2)] = "grille"
    for y in range(1, 5): v[(x0, y, z0)] = "lampadaire"                          # poteau indicateur, angle nord-ouest
    v[(x0 + 1, 3, z0)] = "plaque"; v[(x0, 3, z0 + 1)] = "plaque"; v[(x0, 4, z0 + 1)] = "plaque"
    v[(x0, 5, z0)] = "cut"
    reverbere(v, x0 + 4, z0 + 4, -1)

def barricade(v, x0, z0):
    """Rue barrée : travaux de la conduite interrompus au Transfert. Barrière rayée, wagonnet couché, tuyaux en attente."""
    for x in range(5):
        for z in range(3): v[(x0 + x, 0, z0 + z)] = "pavé" if (x + z) % 2 else "pavé2"
    for x in range(5): v[(x0 + x, 1, z0 + 1)] = "rayure" if x % 2 else "rayure2"
    for x in (0, 4):
        v[(x0 + x, 2, z0 + 1)] = "fer"; v[(x0 + x, 3, z0 + 1)] = "plaque"
    v[(x0 + 2, 2, z0 + 1)] = "phare"                                            # feu de chantier éteint
    v[(x0 + 0, 1, z0 + 2)] = "fer"; v[(x0 + 1, 1, z0 + 2)] = "caisse"; v[(x0 + 1, 2, z0 + 2)] = "laiton"  # wagonnet couché
    v[(x0 + 3, 1, z0 + 2)] = "laiton"; v[(x0 + 4, 1, z0 + 2)] = "laiton"; v[(x0 + 4, 2, z0 + 2)] = "laiton"  # tuyaux empilés

# ---------------------------------------------------------------- abords adossés à la muraille (dos au sud)
def muraille(v, x0, z0):
    for x in range(-1, 8):
        for y in range(0, 7): v[(x0 + x, y, z0 + 5)] = "cut" if x in (-1, 3, 7) or y == 6 else "tuf"

def depot(v, x0, z0):
    """Dépôt de caisses : palettes, barils, grue de chargement à volant, une caisse encore au crochet."""
    for x in range(7):
        for z in range(5): v[(x0 + x, 0, z0 + z)] = "pavé" if (x + z) % 2 else "pavé2"
    for x in range(1, 6): v[(x0 + x, 0, z0)] = "rayure" if x % 2 else "rayure2"   # marquage de quai
    for (x, z, h, m) in ((0, 4, 2, "tonneau"), (1, 4, 1, "tonneau"), (0, 3, 1, "caisse"), (2, 4, 3, "caisse"), (3, 4, 2, "caisse"),
                         (4, 4, 1, "caisse"), (1, 2, 1, "tonneau"), (3, 3, 1, "caisse")):
        v[(x0 + x, 1, z0 + z)] = "palette"
        for y in range(2, h + 2): v[(x0 + x, y, z0 + z)] = m
    for y in range(1, 6): v[(x0 + 6, y, z0 + 4)] = "fer"
    for z in range(1, 5): v[(x0 + 6, 6, z0 + z)] = "cut"
    v[(x0 + 5, 5, z0 + 4)] = "laiton"                                         # volant
    v[(x0 + 6, 5, z0 + 1)] = "fer"; v[(x0 + 6, 4, z0 + 1)] = "fer"; v[(x0 + 6, 3, z0 + 1)] = "caisse"
    v[(x0 + 5, 2, z0 + 4)] = "plaque"

def ferraille(v, x0, z0):
    """Ferraille : automates démontés en attente de refonte (torse, bras, têtes éteintes), engrenages et tuyaux."""
    import random
    R = random.Random(5)
    for x in range(7):
        for z in range(5):
            v[(x0 + x, 0, z0 + z)] = R.choice(("gravier", "terre", "tuf"))
            h = max(0, 3 - abs(x - 3) - (4 - z) // 2 + R.randint(-1, 0))
            for y in range(1, h + 1): v[(x0 + x, y, z0 + z)] = R.choice(("fer", "tole", "cut", "charbon", "grille", "bloc"))
    v[(x0 + 1, 1, z0 + 1)] = "laiton"; v[(x0 + 2, 1, z0 + 1)] = "laiton"                # grand engrenage
    v[(x0 + 5, 1, z0 + 1)] = "laiton"; v[(x0 + 6, 1, z0 + 1)] = "laiton"
    v[(x0 + 2, 1, z0)] = "jauge"; v[(x0 + 4, 1, z0)] = "jauge"                           # deux têtes d'automate éteintes
    v[(x0 + 3, 4, z0 + 4)] = "tole"; v[(x0 + 3, 5, z0 + 4)] = "jauge"                    # un torse dressé
    v[(x0 + 5, 1, z0 + 3)] = "plaque"

def abri(v, x0, z0):
    """Appentis de réparation : toit de tôle, établi d'airain, panneau à outils, enclume, meule, étau, suspension."""
    for x in range(7):
        for z in range(5):
            v[(x0 + x, 0, z0 + z)] = "sapin" if x % 2 else "sapin2"
            if z == 4:
                for y in range(1, 5): v[(x0 + x, y, z0 + z)] = "cisele" if y == 1 else "tole"
            if x in (0, 6) and z == 0:
                for y in range(1, 4): v[(x0 + x, y, z0 + z)] = "cut"
            v[(x0 + x, 4, z0 + z)] = "tole" if z < 4 else "cut"
    for x in (1, 2): v[(x0 + x, 1, z0 + 3)] = "etabli"
    v[(x0 + 1, 2, z0 + 4)] = "outil"; v[(x0 + 2, 2, z0 + 4)] = "outil"
    v[(x0 + 3, 1, z0 + 3)] = "fer"; v[(x0 + 4, 1, z0 + 3)] = "pierre"; v[(x0 + 5, 1, z0 + 3)] = "tonneau"
    v[(x0 + 3, 1, z0 + 1)] = "laiton"                                                   # dépôt Create
    v[(x0 + 3, 3, z0 + 2)] = "lanterne"; v[(x0 + 4, 2, z0 + 3)] = "jauge"

def planche(nom, titre, sous, poser, l=215, T=20, joueur=(0, 0)):
    v = V(); poser(v)
    v = V(patiner(v, sol=0, haut=9, trous=0))
    xs = [p[0] for p in v]; zs = [p[2] for p in v]
    terrain(v, min(xs) - 2, max(xs) + 2, min(zs) - 2, max(zs) + 2, lambda x, z: 0, joueurs=[joueur])
    rendre(v, nom, titre, sous=sous + " (point bleu : un joueur)", lacet=l, tangage=30, T=T)

def rues(v):
    rue(v, 0, 0, 13, True, False, (3, 8), (5, 11))                  # rue des rails
    rue(v, 9, 0, 13, False, True, (3, 8), (5, 11))                  # rue pavée à conduite
    rue(v, 18, 0, 8, True, False, (3,), (6,))                       # rue courte
    carrefour(v, 27, 0); barricade(v, 36, 0)

def avenues(v):
    rue(v, 0, 0, 19, True, False, (4, 14), (1, 9, 17))             # avenue
    for x in (0, 4): v[(x, 1, 6)] = "fer"; v[(x, 1, 12)] = "fer"     # bornes
    rue(v, 9, 0, 19, False, True, (4, 14), (1, 9, 17))              # avenue pavée à conduite
    v[(9, 1, 7)] = "sapin"; v[(9, 1, 11)] = "bac"; v[(9, 2, 11)] = "sapin_f"; v[(9, 3, 11)] = "sapin_f"
    carrefour(v, 18, 0)

def abords(v):
    for k, f in enumerate((depot, ferraille, abri)):
        x0 = k * 11; muraille(v, x0, 0); f(v, x0, 0)

planche("rues_avant_poste.png", "Rues des avant-postes",
        "Rails, pavée à conduite, rue courte, carrefour, rue barrée : bordure d'airain, grilles d'égout, réverbères, poteau indicateur",
        rues, T=30, joueur=(2, 6))
planche("rues_cite.png", "Avenues de la cité",
        "Avenue à rails et avenue à conduite : réverbères en quinconce, bornes, bac à sapin ; carrefour de la cité",
        avenues, T=28, joueur=(2, 9))
planche("abords_avant_poste.png", "Abords contre la muraille",
        "Dépôt de caisses (palettes, grue à volant), ferraille d'automates démontés, appentis de réparation (établi d'airain, panneau à outils)",
        abords, l=200, T=26, joueur=(3, -2))
