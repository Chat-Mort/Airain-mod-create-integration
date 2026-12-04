# Rendu de la Roue relevée telle que codée en 1.88 (posée en diagonale, tours alignées sur X/Z). 1 cube = 2 blocs.
import math, sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lot28"))
from vue import vue
S = 2
R_TETE, R_JANTE, R_JANTE_IN, R_MOYEU = 130/S, 112/S, 94/S, 26/S
ECART, H, CENTRE = 156/S, 320/S, 75/S
c = s = math.sqrt(.5)
def W(a, b): return a*c - b*s, a*s + b*c
v = {}
def put(x, y, z, m):
    if y >= 0: v[(round(x), round(y), round(z))] = m
# la roue : penchée 9°, tournée de 6° (côté +a soulevé)
pe, phi = math.radians(9), math.radians(6)
casses = {3, 9, 17, 22, 30}
k = 0.5
u = -R_TETE
while u <= R_TETE:
    w_ = -R_TETE
    while w_ <= R_TETE:
        r = math.hypot(u, w_); a = math.atan2(w_, u); m = None
        dent = int((a % (2*math.pi)) / (2*math.pi) * 36)
        if R_JANTE_IN <= r <= R_JANTE: m = "jante"
        elif R_JANTE < r <= R_TETE and ((a*36/(2*math.pi)) % 1) < .5 and dent not in casses: m = "dent"
        elif r <= R_MOYEU: m = "moyeu"
        elif r < R_JANTE_IN and min(abs(math.sin(a - i*math.pi/3))*r for i in range(6)) < 4.5/S and any(math.cos(a - i*math.pi/3) > 0 and abs(math.sin(a - i*math.pi/3))*r < 4.5/S for i in range(6)): m = "bras"
        if m:
            ep = 6 if m in ("jante", "dent") else (10 if m == "moyeu" else 4)
            U = u*math.cos(phi) - w_*math.sin(phi); V = u*math.sin(phi) + w_*math.cos(phi)
            for wv in range(-ep//2, ep//2 + 1):
                y = V*math.cos(pe) - wv*math.sin(pe) + CENTRE; b = V*math.sin(pe) + wv*math.cos(pe)
                x, z = W(U, b); put(x, y, z, "patine" if y < 8 else m)
        w_ += k
    u += k
# tours alignées sur X et Z
for t in (-1, 1):
    tx, tz = W(t*ECART, 0); tx, tz = round(tx), round(tz)
    for y in range(0, int(H) + 1):
        D = round((14 - 7*y/H)/S)
        for dx in range(-D, D + 1):
            for dz in range(-D, D + 1):
                fx, fz = abs(dx) == D, abs(dz) == D
                if not (fx or fz): continue
                m = None
                if abs(dx) >= D - .5 and abs(dz) >= D - .5: m = "airain"
                elif y % 8 == 0: m = "treillis"
                else:
                    q = dx if fz else dz; k0 = (y % 8)/8*2*D - D; k1 = (y % 8 + 1)/8*2*D - D
                    if round(k0) <= q <= round(k1) or round(k0) <= -q <= round(k1): m = "treillis"
                if m: put(tx + dx, y, tz + dz, m)
        if t == -1 and y < H: put(tx, y, tz, "cremaillere")
# poutre en diagonale (échantillonnée sur la grille du monde)
R = int(ECART + 12)
for x in range(-R, R + 1):
    for z in range(-R, R + 1):
        a = x*c + z*s; b = -x*s + z*c
        if abs(a) <= ECART + 5 and abs(b) <= 2.3:
            put(x, H + 3, z, "ardoise")
            if abs(b) >= 1: put(x, H, z, "airain"); put(x, H + 2, z, "airain")
        for ac in (34, -30):
            if abs(a - ac) <= 2 and abs(b) <= 2.3: put(x, H - 1, z, "chariot")
# câbles
for ac, bas in ((34, CENTRE + 50), (-30, H - 23)):
    x, z = W(ac, 0)
    for y in range(int(bas), int(H) - 1): put(x, y, z, "cable")
# cabine sur la tour +a
tx, tz = W(ECART, 0)
for dx in range(-2, 3):
    for dz in range(-2, 3):
        for y in range(int(H) + 3, int(H) + 6):
            if abs(dx) == 2 or abs(dz) == 2 or y == H + 5: put(tx + dx, y, tz + dz, "vitre" if y == H + 4 and abs(dx) + abs(dz) < 4 else "cabine")
# camp (côté opposé au sillon)
for (a, b, n) in ((-96, 42, 0), (-70, 62, 1), (84, 46, 0), (108, 30, 1), (-126, 26, 2), (126, 26, 2)):
    x, z = W(a/S, b/S)
    lx, lz = ((2, 1) if n == 0 else (1, 2)) if n < 2 else (2, 1)
    for dx in range(-lx, lx + 1):
        for dz in range(-lz, lz + 1):
            for y in range(0, 2): put(x + dx, y, z + dz, "planche" if n < 2 else "laiton")
            put(x + dx, 2, z + dz, "ardoise" if n < 2 else "laiton")
    if n == 2:
        for y in range(2, 6): put(x, y, z + 1, "chemine")
# sol
for x in range(-75, 76):
    for z in range(-75, 76):
        if (x, 0, z) not in v: v[(x, -1, z)] = "herbe" if (x*7 + z*13) % 11 else "terre"
PAL = {"jante": (176, 98, 58), "dent": (190, 112, 66), "moyeu": (150, 84, 50), "bras": (165, 92, 55), "patine": (70, 140, 120),
       "airain": (150, 92, 58), "treillis": (120, 74, 48), "ardoise": (60, 66, 78), "cabine": (110, 70, 45), "vitre": (170, 210, 230),
       "chariot": (90, 60, 40), "cable": (40, 40, 44), "cremaillere": (200, 170, 90), "planche": (120, 90, 60), "laiton": (205, 165, 70),
       "chemine": (80, 80, 84), "herbe": (96, 140, 70), "terre": (110, 84, 60)}
ICI = "/mnt/project-files/modpack/maquettes/"
vue(v, PAL, ICI + "roue_diagonale_vue.png", lacet=0, tangage=14, T=4, titre="La Roue relevée en diagonale (1 cube = 2 blocs)")
vue(v, PAL, ICI + "roue_diagonale_dessus.png", lacet=0, tangage=89, T=4, titre="Vue de dessus : la grille des chunks suit les bords de l'image")
