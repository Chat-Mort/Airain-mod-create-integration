# Maquette : le dirigeable impérial échoué. Un cuirassé du ciel de 190 blocs, le nez planté dans une colline, l'enveloppe
# crevée sur la carcasse d'airain, la nacelle de commandement couchée, hélices tordues, empennage encore dressé.
import math
from commun import *
from commun import _h

RX, RY = 92, 22
loc = V()
# ---- enveloppe et carcasse : membrures tous les 12 blocs, 12 longerons ; toile arrachée par plaques
for x in range(-RX, RX + 1):
    k = 1 - (x / RX) ** 2
    if k <= 0: continue
    r = RY * math.sqrt(k) * (1 if x > -RX * .7 else 1)
    R = int(r) + 1
    for y in range(-R, R + 1):
        for z in range(-R, R + 1):
            d = math.hypot(y, z)
            if not (r - 1.3 < d <= r + .3): continue
            a = math.atan2(y, z)
            membrure = x % 12 == 0
            longeron = abs((a * 12 / (2 * math.pi)) % 1 - .5) > .44
            dechire = fbm(x, y, z, 14, 5) > .56 or (x > 40 and fbm(x, y, z, 9, 6) > .5)
            if membrure or longeron: loc[(x, y, z)] = "cut" if membrure else "bloc"
            elif not dechire: loc[(x, y, z)] = "toile" if (x // 6) % 2 else "toile2"
# ---- empennage en croix à l'arrière
for s in (-1, 1):
    for x in range(-RX + 2, -RX + 30):
        e = int((x + RX - 2) * .7)
        for t in range(0, max(0, int(17 - (x + RX - 2) * .55))):
            loc.mettre(x, s * (RY * .45 + t), 0, "bloc" if x % 4 else "cut")
            loc.mettre(x, 0, s * (RY * .45 + t), "bloc" if x % 4 else "cut")
# ---- nacelle de commandement sous la coque, et ses haubans
loc.boite(-20, 26, -RY - 12, -RY - 3, -6, 6, "bloc", creux=True)
loc.boite(-21, 27, -RY - 3, -RY - 2, -7, 7, "cut")
for x in range(-18, 26, 3):
    for y in (-RY - 8, -RY - 7): loc[(x, y, -6)] = "verre"; loc[(x, y, 6)] = "verre"
loc.boite(27, 32, -RY - 11, -RY - 4, -5, 5, "verre")
for x in (-16, 0, 16):
    for s in (-1, 1): loc.ligne((x, -RY - 2, s * 6), (x, -RY + 3, s * 9), .4, "fer")
# ---- quatre moteurs en nacelle sur bras, hélices à quatre pales (une tordue)
for (mx, s) in [(-30, 1), (-30, -1), (10, 1), (10, -1)]:
    zc = s * (RY + 10)
    loc.ligne((mx, -6, s * (RY - 2)), (mx, -6, zc), 1, "cut")
    loc.cylindre('x', (-6, zc), 3.5, mx - 6, mx + 6, "bloc")
    loc.cylindre('x', (-6, zc), 4, mx - 2, mx - 2, "cisele")
    for p in range(4):
        a = p * math.pi / 2 + (.7 if (mx, s) == (10, -1) else 0)
        tord = 4 if (mx, s) == (10, -1) and p == 1 else 0
        loc.ligne((mx - 8, -6, zc), (mx - 8 + tord, -6 + 9 * math.sin(a), zc + 9 * math.cos(a)), .5, "laiton")
# ---- pose : nez vers +x, plongé de 14° dans la colline, légèrement couché sur le flanc
v = V()
poser_tourne(v, loc, (0, 30, 0), tangage=math.radians(-14), lacet=0)
v = V({(x, y, z): m for (x, y, z), m in v.items()})
v = patiner(v, sol=0, haut=70, trous=.05)

sauver(v, "dirigeable", 70)
# ---- colline où le nez s'est enfoncé, sillon de terre arrachée derrière, débris
def h(x, z):
    return 26 * math.exp(-((x - 105) / 38) ** 2 - (z / 55) ** 2) + 1.5 * math.sin(z / 11) + 1.2 * math.sin(x / 17)
def mat(x, z):
    if abs(z) < 16 + 3 * math.sin(x / 6) and -40 < x < 90: return "terre" if _h(x, z, 1, 1) < .75 else "gravier"
    return "herbe"
# le nez est dans la colline : on retire ce qui dépasse sous le terrain
v = V({p: m for p, m in v.items() if p[1] > h(p[0], p[2]) - 2})
terrain(v, -125, 150, -70, 70, h, sol_mat=mat, arbres=[(-110, 50), (-100, -55), (130, 50), (140, -40), (60, 60), (-40, -60), (20, 62)],
        joueurs=[(-60, 40), (30, -30)])
for (dx, dz) in [(-50, 30), (-20, -34), (5, 40)]:
    v.ligne((dx, h(dx, dz) + 1, dz), (dx + 9, h(dx, dz) + 4, dz + 5), 1, "exposed:cut")
rendre(v, "dirigeable_1.png", "Le dirigeable impérial échoué", sous="190 blocs de long, 50 de haut : le nez planté dans une colline, la carcasse d'airain à nu (points bleus : joueurs)", lacet=35, tangage=14, T=3)
rendre(v, "dirigeable_2.png", "Le dirigeable, côté nacelle", sous="La nacelle de commandement et les moteurs ; l'empennage encore dressé à l'arrière", lacet=-145, tangage=8, T=3)
