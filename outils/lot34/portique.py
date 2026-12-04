# Maquette : « la Roue relevée », nouvelle giga-structure (fiche validée par Liam le 4 déc. 2026).
# Une roue du Cœur de ~260 blocs, tombée en transport, à moitié relevée sous un portique de deux tours de ~320 blocs ;
# chantier arrêté au jour 412. Échelle de la maquette : 1 voxel = 2 blocs.
import math, random, sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lot28"))
from vue import vue
from PIL import Image, ImageDraw, ImageFont
S = 2                                        # blocs par voxel
R_TETE, R_PIED, R_JANTE_IN, R_MOYEU = 130 // S, 112 // S, 92 // S, 26 // S
EP = 14 // S                                 # épaisseur de la jante
H_TOUR, ECART = 320 // S, 160 // S           # hauteur des tours, demi-écart entre elles
SOL = 0
R = random.Random(412)
v = {}
def mettre(p, m):
    if p[1] >= SOL: v[p] = m

# ---- la roue : penchée de 9°, centre à 58 % du rayon au-dessus du sol (un côté déjà soulevé par les câbles)
cy = int(R_TETE * .58); pench = math.radians(9); leve = math.radians(6)
casses = {R.randrange(36) for _ in range(5)}
for x in range(-R_TETE, R_TETE + 1):
    for y in range(-R_TETE, R_TETE + 1):
        r = math.hypot(x, y); a = math.atan2(y, x)
        dent = int((a % (2 * math.pi)) / (2 * math.pi) * 36)
        in_dent = (a * 36 / (2 * math.pi)) % 1 < .5
        m = None
        if R_JANTE_IN <= r <= R_PIED: m = "jante"
        elif R_PIED < r <= R_TETE and in_dent and dent not in casses: m = "dent"
        elif r <= R_MOYEU: m = "moyeu"
        elif r < R_JANTE_IN and any(abs(math.sin(a - k * math.pi / 3)) * r < 4 for k in range(6)) and math.cos(a - (round(a / (math.pi / 3)) * math.pi / 3)) > 0: m = "bras"
        if not m: continue
        ep = EP if m in ("jante", "dent") else (EP + 6 if m == "moyeu" else EP - 2)
        # rotation dans le plan (côté gauche soulevé), puis penché hors du plan
        xr = x * math.cos(leve) - y * math.sin(leve); yr = x * math.sin(leve) + y * math.cos(leve)
        for w in range(-ep // 2, ep // 2 + 1):
            X = xr; Y = yr * math.cos(pench) + cy; Z = w + yr * math.sin(pench)
            mettre((round(X), round(Y), round(Z)), "patine" if Y < 8 + R.random() * 6 else m)
# œillets et plaque sur le haut de la jante
OE = [(-34, 0), (30, 0)]
# ---- les deux tours en treillis
def tour(xc, zc, h):
    """Tour en treillis évasée (comme un pylône) : 18 blocs de côté en bas, 9 en haut ; croix de Saint-André à chaque étage."""
    for y in range(0, h):
        demi = 9 - 4.5 * y / h
        for sx in (-1, 1):
            for sz in (-1, 1): mettre((round(xc + sx * demi), y, round(zc + sz * demi)), "airain")
        n = int(2 * demi)
        if y % 8 == 0:                                                       # ceinture
            for i in range(n + 1):
                for (a, b) in ((i - demi, -demi), (i - demi, demi), (-demi, i - demi), (demi, i - demi)):
                    mettre((round(xc + a), y, round(zc + b)), "airain")
        k = (y % 8) / 8 * 2 * demi                                          # diagonales croisées sur les quatre faces
        for (a, b) in ((k - demi, -demi), (demi - k, -demi), (k - demi, demi), (demi - k, demi),
                       (-demi, k - demi), (-demi, demi - k), (demi, k - demi), (demi, demi - k)):
            mettre((round(xc + a), y, round(zc + b)), "treillis")
    for dx in range(-12, 13):                                                # semelles
        for dz in range(-12, 13):
            if max(abs(dx), abs(dz)) >= 7:
                for y in range(0, 2): mettre((xc + dx, y, zc + dz), "socle") if (abs(dx) > 9 or abs(dz) > 9) and (abs(dx) + abs(dz)) % 3 else None
tour(-ECART, 0, H_TOUR); tour(ECART, 0, H_TOUR)
# ---- la poutre de levage en haut (deux poutres-caissons) et les chariots
for x in range(-ECART - 6, ECART + 7):
    for dz in (-3, 3):
        mettre((x, H_TOUR, dz), "airain"); mettre((x, H_TOUR + 4, dz), "airain")
        if x % 4 == 0:
            for y in range(H_TOUR, H_TOUR + 5): mettre((x, y, dz), "treillis")
    for dz in range(-3, 4): mettre((x, H_TOUR + 5, dz), "ardoise") if x % 2 == 0 else None
# cabine de grutier au sommet de la tour est
for dx in range(-1, 8):
    for dz in range(-4, 4):
        for y in range(H_TOUR + 6, H_TOUR + 11):
            bord = dx in (-1, 7) or dz in (-4, 3) or y in (H_TOUR + 6, H_TOUR + 10)
            if bord: mettre((ECART - 3 + dx, y, dz), "vitre" if (y in (H_TOUR + 8, H_TOUR + 9) and dx not in (-1, 7)) or (y in (H_TOUR + 8, H_TOUR + 9) and dz not in (-4, 3)) else "cabine")
# chariots et câbles jusqu'aux œillets : un tendu, un rompu qui pend
for k, (ox, _) in enumerate(OE):
    for dz in range(-3, 4):
        for dx in range(-2, 3): mettre((ox + dx, H_TOUR - 1, dz), "chariot")
    haut_roue = cy + int(math.sqrt(R_PIED ** 2 - ox ** 2) * math.cos(pench)) - 2 + (3 if ox < 0 else -3)   # jante sous le chariot
    bas = haut_roue if k == 0 else H_TOUR - 45
    for y in range(bas, H_TOUR - 1): mettre((ox, y, 0), "cable"); mettre((ox, y, 1), "cable")
# l'ascenseur à crémaillère dans la tour ouest
for y in range(0, H_TOUR): mettre((-ECART, y, 0), "cremaillere"); mettre((-ECART + 1, y, 0), "cremaillere")
# ---- camp de chantier au pied
def baraque(x0, z0, l, p):
    for x in range(l):
        for z in range(p):
            for y in range(0, 4):
                if x in (0, l - 1) or z in (0, p - 1): mettre((x0 + x, y, z0 + z), "planche")
            mettre((x0 + x, 4, z0 + z), "ardoise")
for (x0, z0) in ((-ECART - 30, 16), (-ECART - 20, 24), (ECART + 12, 18), (ECART + 22, -26)): baraque(x0, z0, 8, 5)
for (x0, z0) in ((-ECART + 10, 14), (ECART - 16, 14)):                  # treuils à vapeur et tambours de câble
    for dx in range(5):
        for dy in range(4): mettre((x0 + dx, dy, z0), "laiton"); mettre((x0 + dx, dy, z0 + 3), "laiton")
    for y in range(4, 12): mettre((x0 + 2, y, z0 + 1), "chemine")
# sol (pour le rendu)
for x in range(-ECART - 40, ECART + 40, 1):
    for z in range(-60, 40):
        if (x, 0, z) not in v: v[(x, -1, z)] = "herbe" if (x * 7 + z * 13) % 11 else "terre"

PAL = {"jante": (176, 98, 58), "dent": (190, 112, 66), "moyeu": (150, 84, 50), "bras": (165, 92, 55), "patine": (70, 140, 120),
       "airain": (150, 92, 58), "treillis": (120, 74, 48), "socle": (128, 126, 120), "ardoise": (60, 66, 78), "cabine": (110, 70, 45),
       "vitre": (170, 210, 230), "chariot": (90, 60, 40), "cable": (40, 40, 44), "cremaillere": (200, 170, 90), "planche": (120, 90, 60),
       "laiton": (205, 165, 70), "chemine": (80, 80, 84), "herbe": (96, 140, 70), "terre": (110, 84, 60)}
ICI = "/mnt/project-files/modpack/maquettes/"
vue(v, PAL, ICI + "roue_relevee_vue.png", lacet=28, tangage=14, T=4, titre="La Roue relevée (1 cube = 2 blocs)")
vue(v, PAL, ICI + "roue_relevee_profil.png", lacet=90, tangage=8, T=4, titre="De profil")

# ---- planche des tailles
im = Image.new("RGB", (1000, 760), (230, 236, 242)); d = ImageDraw.Draw(im)
f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22); g = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 17)
d.text((24, 16), "Hauteurs au-dessus du sol (blocs)", fill=(30, 30, 40), font=f)
base = 700; k = 1.9
for i, (nom, h, l, c) in enumerate((("Rouage géant (gardé)", 165, 236, (176, 98, 58)), ("Palais du désert (autre mod)", 200, 120, (220, 200, 140)),
                                    ("Titan", 120, 60, (120, 120, 130)), ("La Roue relevée", 330, 260, (150, 92, 58)))):
    x0 = 40 + i * 240; w = int(l * .7)
    d.rectangle((x0, base - h * k, x0 + w, base), fill=c, outline=(40, 40, 40))
    d.text((x0, base + 10), nom, fill=(30, 30, 40), font=g); d.text((x0, base - h * k - 24), "%d" % h, fill=(30, 30, 40), font=f)
d.line((20, base, 980, base), fill=(60, 60, 60), width=2)
im.save(ICI + "roue_relevee_tailles.png")
print(len(v), "voxels")
