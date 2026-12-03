# Planche comparative : les cinq giga-structures de face, à la même échelle, avec les repères de hauteur du monde.
import sys, pickle, math
sys.argv = sys.argv[:1]
sys.path.insert(0, '../lot28')
from commun import *
import rouage
b = rouage.construire(); m, _ = rouage.poser(b)
face = {}
for (x, y, z), mm in m.items():
    k = (x, y + 70)
    if k not in face or z < face[k][0]: face[k] = (z, mm)
elev = {"rouage": {k: v for k, (z, v) in face.items()}}
for n in ("viaduc", "foreuse", "titan", "dirigeable"): elev[n] = pickle.load(open(S + n + ".elev", "rb"))
noms = {"rouage": "Rouage géant (fait)", "viaduc": "Viaduc brisé", "foreuse": "Foreuse abyssale", "titan": "Automate titan", "dirigeable": "Dirigeable échoué"}
ordre = ["rouage", "viaduc", "titan", "dirigeable", "foreuse"]
P = 2                                   # pixels par bloc
YB, YH = -64, 320
GAP, MARGE_G = 30, 150
larg = sum(max(x for x, y in elev[n]) - min(x for x, y in elev[n]) + 1 for n in ordre) + GAP * (len(ordre) - 1)
W, H = MARGE_G + larg * P + 160, (YH - YB) * P + 150
img = Image.new("RGB", (W, H), (178, 206, 232)); d = ImageDraw.Draw(img)
f1 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 28)
f2 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 17)
f3 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 18)
Y = lambda y: 100 + (YH - y) * P
# sous-sol
d.rectangle([0, Y(66), W, Y(YB)], fill=(118, 116, 112)); d.rectangle([0, Y(0), W, Y(YB)], fill=(74, 74, 80))
d.rectangle([0, Y(70), W, Y(66)], fill=(110, 150, 70))
# repères
for y, t, c in [(YH, "Limite de construction (Y 320)", (170, 30, 30)), (192, "Nuages (Y 192)", (255, 255, 255)), (70, "Sol (Y 70 environ)", (40, 90, 30)),
                (0, "Ardoise des profondeurs (Y 0)", (40, 40, 40)), (-64, "Fond du monde (Y -64)", (20, 20, 20))]:
    for x in range(0, W, 14): d.line([x, Y(y), x + 8, Y(y)], fill=c, width=2)
    d.text((8, Y(y) - 22), t, fill=c if y != 192 else (90, 110, 140), font=f2)
for y in range(-50, 321, 50):
    d.line([MARGE_G - 12, Y(y), MARGE_G - 4, Y(y)], fill=(40, 40, 50), width=2)
x0 = MARGE_G
for n in ordre:
    e = elev[n]; xs = [x for x, y in e]; mnx, mxx = min(xs), max(xs)
    for (x, y), mm in e.items():
        c = PAL.get(mm, (150, 150, 150))
        if mm == "joueur": continue
        px = x0 + (x - mnx) * P; py = Y(y + 1)
        d.rectangle([px, py, px + P - 1, py + P - 1], fill=c)
    top = max(y for x, y in e); bot = min(y for x, y in e)
    cx = x0 + (mxx - mnx) * P // 2
    t = noms[n]; d.text((cx - f3.getlength(t) / 2, Y(top) - 52), t, fill=(30, 30, 40), font=f3)
    lx = [x for x, y in e if y > 72]; largeur = max(lx) - min(lx) + 1 if n != "rouage" else 236
    t2 = {"viaduc": f"{largeur} de long, tablier à 48 au-dessus de la rivière", "foreuse": f"{top - 70} au-dessus du sol, puits de {70 - bot} sous terre",
          "rouage": f"{largeur} de diamètre, {top - 70} au-dessus du sol"}.get(n, f"{largeur} de large, {top - 70} au-dessus du sol")
    d.text((cx - f2.getlength(t2) / 2, Y(top) - 30), t2, fill=(50, 50, 60), font=f2)
    x0 += (mxx - mnx + 1 + GAP) * P
# un joueur (2 blocs) et un chêne (7 blocs) à la même échelle, au pied de la planche
px = MARGE_G - 40
d.rectangle([px, Y(72), px + P - 1, Y(70)], fill=PAL["joueur"])
d.text((px - 30, Y(70) + 8), "un joueur", fill=(255, 255, 255), font=f2)
d.text((24, 16), "Les giga-structures à la même échelle", fill=(30, 30, 40), font=f1)
d.text((24, 52), "Vue de face, 1 bloc = 2 pixels. Une structure ne peut pas dépasser environ 250 blocs de large ; la hauteur, elle, n'est limitée que par le monde.", fill=(50, 50, 60), font=f2)
img.save(S + "giga_tailles.png"); print(img.size)
