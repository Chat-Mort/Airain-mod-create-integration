# Giga-structure « le rouage géant » : génération des voxels (maquette) et vue isométrique.
# Repère local du rouage : u (dans le plan, horizontal), v (dans le plan, vertical), w (épaisseur).
import math, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont

R_PIED, R_JANTE_IN, R_JANTE, R_TETE = 80, 84, 100, 118       # fond de denture, intérieur et extérieur de la jante, tête des dents
DENTS = 28
R_MOYEU, R_ALESAGE = 24, 9
EP_JANTE, EP_MOYEU, EP_BRAS = 10, 18, 7                       # épaisseurs
BRAS = 6
INCLINAISON = math.radians(13)                                # penché, comme tombé du ciel
ENFOUI = 0.30                                                 # part du diamètre sous terre
rng = random.Random(7)

# ---- bruit de valeur 3D (pour l'usure, la patine et les trous)
def bruit_grille(n, seed):
    r = np.random.default_rng(seed); return r.random((n, n, n))
G1, G2 = bruit_grille(64, 1), bruit_grille(64, 2)
def bruit(G, x, y, z, ech):
    x, y, z = x / ech, y / ech, z / ech
    xi, yi, zi = np.floor(x).astype(int), np.floor(y).astype(int), np.floor(z).astype(int)
    xf, yf, zf = x - xi, y - yi, z - zi
    xf, yf, zf = xf * xf * (3 - 2 * xf), yf * yf * (3 - 2 * yf), zf * zf * (3 - 2 * zf)
    n = G.shape[0]
    def g(a, b, c): return G[(xi + a) % n, (yi + b) % n, (zi + c) % n]
    l = lambda a, b, t: a + (b - a) * t
    return l(l(l(g(0,0,0), g(1,0,0), xf), l(g(0,1,0), g(1,1,0), xf), yf), l(l(g(0,0,1), g(1,0,1), xf), l(g(0,1,1), g(1,1,1), xf), yf), zf)
def fbm(x, y, z, ech, G=G1):
    return (bruit(G, x, y, z, ech) * .55 + bruit(G, x, y, z, ech / 2.3) * .3 + bruit(G, x, y, z, ech / 5) * .15)

# ---- forme du rouage dans son plan : épaisseur demandée en (u, v), 0 = vide
def epaisseur(u, v):
    r = np.hypot(u, v); a = np.arctan2(v, u)
    e = np.zeros_like(r)
    # dents : profil trapézoïdal arrondi (largeur à la base 60 % du pas, au sommet 34 %)
    pas = 2 * np.pi / DENTS
    phase = np.abs(((a / pas) % 1) - .5) * 2           # 0 au milieu d'une dent, 1 au milieu d'un creux
    t = np.clip((r - R_JANTE) / (R_TETE - R_JANTE), 0, 1)
    demi = .60 - (.60 - .34) * t                         # demi-largeur relative de la dent à ce rayon
    dent = (r >= R_JANTE) & (r <= R_TETE) & (1 - phase <= demi)
    e = np.where(dent, EP_JANTE - 2 * (t > .85), e)    # pointe un peu chanfreinée
    # jante, avec deux nervures en relief (cordons) sur chaque face
    jante = (r >= R_JANTE_IN) & (r < R_JANTE)
    e = np.where(jante, EP_JANTE + 2 * ((np.abs(r - (R_JANTE - 3)) < 1.3) | (np.abs(r - (R_JANTE_IN + 2)) < 1.3)), e)
    # bras : six rayons qui s'élargissent vers le moyeu, avec une rainure au milieu
    pasb = 2 * np.pi / BRAS
    db = np.abs(((a / pasb + .5) % 1) - .5) * pasb * r    # distance (en blocs) à l'axe du bras le plus proche
    largeur = 9 - 3.5 * np.clip((r - R_MOYEU) / (R_JANTE_IN - R_MOYEU), 0, 1)
    bras = (r >= R_MOYEU - 2) & (r < R_JANTE_IN + 1) & (db <= largeur)
    e = np.where(bras & (e == 0), EP_BRAS + 2 * (db > largeur - 2.2), e)
    # moyeu bombé, alésage carré clavelé
    moyeu = (r < R_MOYEU)
    e = np.where(moyeu, EP_MOYEU - 3 * (r > R_MOYEU - 4) + 2 * (np.abs(r - 15) < 1.5), e)
    alesage = (np.maximum(np.abs(u), np.abs(v)) <= R_ALESAGE) | ((np.abs(u) <= 2.5) & (v > 0) & (v <= R_ALESAGE + 3))
    e = np.where(alesage, 0, e)
    return e

def materiau_de(u, v, w, r):
    """Rôle du bloc : 'dent', 'jante', 'cordon', 'bras', 'moyeu', 'boulon'."""
    return None

def construire():
    N = R_TETE + 2
    u, v = np.meshgrid(np.arange(-N, N + 1), np.arange(-N, N + 1), indexing="ij")
    e = epaisseur(u.astype(float), v.astype(float))
    r = np.hypot(u, v)
    blocs = {}
    # têtes de boulons 3 × 3 en relief : couronne de 12 sur le moyeu, une par dent sur la jante
    boulons = []
    for k in range(12):
        a = k * 2 * math.pi / 12; boulons.append((round(math.cos(a) * 19), round(math.sin(a) * 19)))
    for k in range(DENTS):
        a = (k + .5) * 2 * math.pi / DENTS; boulons.append((round(math.cos(a) * (R_JANTE - 8)), round(math.sin(a) * (R_JANTE - 8))))
    # grande fracture : un secteur de jante arraché en haut à droite, bords déchiquetés
    a_frac, l_frac = math.radians(38), math.radians(15)
    dents_cassees = {3, 11, 12, 20}
    def casse(uu, vv, rr):
        a = math.atan2(vv, uu)
        if rr > R_JANTE_IN - 6:
            d = (a - a_frac + math.pi) % (2 * math.pi) - math.pi
            bord = l_frac * (1 + .35 * math.sin(rr * .37) + .25 * math.sin(rr * 1.3))
            if abs(d) < bord * (0.6 + 0.4 * min(1, (rr - (R_JANTE_IN - 6)) / 20)): return True
        if rr >= R_JANTE:
            k = int(((a % (2 * math.pi)) / (2 * math.pi / DENTS)))
            if k in dents_cassees and rr > R_JANTE + 3 + 4 * math.sin(uu * .7 + vv): return True
        return False
    for i in range(u.shape[0]):
        for j in range(u.shape[1]):
            ep = int(e[i, j])
            if ep <= 0: continue
            uu, vv, rr = int(u[i, j]), int(v[i, j]), r[i, j]
            if casse(uu, vv, rr): continue
            role = "dent" if rr >= R_JANTE else "jante" if rr >= R_JANTE_IN else "moyeu" if rr < R_MOYEU else "bras"
            if role == "jante" and ep > EP_JANTE: role = "cordon"
            for w in range(-(ep // 2), ep - ep // 2):
                blocs[(uu, vv, w)] = role
    # boulons : 3 × 3, deux blocs de saillie, sur les deux faces
    for (bu, bv) in boulons:
        if casse(bu, bv, math.hypot(bu, bv)): continue
        for side in (-1, 1):
            # face du support à cet endroit
            ws = [w for (uu, vv, w) in [(bu, bv, w) for w in range(-12, 12)] if (bu, bv, w) in blocs]
            if not ws: continue
            w0 = max(ws) if side > 0 else min(ws)
            for du in (-1, 0, 1):
                for dv in (-1, 0, 1):
                    blocs[(bu + du, bv + dv, w0 + side)] = "boulon"
                    if du == 0 and dv == 0: blocs[(bu, bv, w0 + 2 * side)] = "boulon"
    # l'axe : arbre carré 17 × 17, qui dépasse de 34 blocs d'un côté (cassé net, en biseau) et de 6 de l'autre
    for uu in range(-8, 9):
        for vv in range(-8, 9):
            for w in range(-16, 46):
                if w > 40 + (uu + vv) * .6: continue                     # cassure en biseau
                if w < -14 + abs(uu) * .3: continue
                bord = max(abs(uu), abs(vv)) == 8
                if (uu, vv, w) not in blocs: blocs[(uu, vv, w)] = "axe" if not bord or (w % 6) else "boulon"   # frettes tous les 6 blocs
    return blocs

def debris(monde, sol, rng):
    """Morceaux tombés : quelques dents et un pan de jante, à moitié enterrés, inclinés."""
    morceaux = [(-150, 32, 25, 18), (138, -40, -40, 22), (95, 52, 70, 16), (-80, -66, 15, 30)]
    for (cx, cz, angle, taille) in morceaux:
        a = math.radians(angle); ca, sa = math.cos(a), math.sin(a)
        h0 = int(round(float(sol(np.array(cx), np.array(cz)))))
        for i in range(-taille // 2, taille // 2 + 1):
            larg = int(7 - abs(i) * 7 / (taille / 2 + 1)) + 2       # une dent : large à la base, étroite au bout
            for j in range(-larg, larg + 1):
                for k in range(0, 8):
                    x = cx + round(i * ca - j * sa); z = cz + round(i * sa + j * ca)
                    y = h0 - 3 + k + round(i * .45)                    # posée de travers, la pointe en l'air
                    if rng.random() < .07: continue
                    monde.setdefault((x, y, z), "exposed:cut" if (k + i) % 9 else "weathered:cut")

def poser(blocs):
    """Incline, enfonce dans le sol, use et patine. Renvoie {(x, y, z): matériau} et la hauteur du sol."""
    ca, sa = math.cos(INCLINAISON), math.sin(INCLINAISON)
    cy = -int((R_TETE * 2) * ENFOUI) + R_TETE              # centre au-dessus du sol (sol en y = 0)
    monde = {}
    pts = np.array(list(blocs.keys()), dtype=float)
    roles = list(blocs.values())
    x = pts[:, 0]; y = pts[:, 1] * ca - pts[:, 2] * sa + cy; z = pts[:, 1] * sa + pts[:, 2] * ca
    sol = lambda xx, zz: 2.5 * np.sin(xx / 23) + 2 * np.cos(zz / 17) + 1.5 * np.sin((xx + zz) / 11)
    hs = sol(x, z)
    usure = fbm(x + 300, y + 300, z + 300, 9)
    patine = fbm(x * 1.8 + 100, y * .35 + 100, z * 1.8 + 100, 10, G2) * .6 + fbm(x + 50, y + 50, z + 50, 22, G2) * .4   # coulures verticales
    for (xx, yy, zz), h, us, pa, rl in zip(np.round(np.c_[x, y, z]).astype(int), hs, usure, patine, roles):
        if yy < h - 1: continue                            # sous terre
        hauteur = (yy - h) / (R_TETE * 2 * (1 - ENFOUI))    # 0 au sol, 1 au sommet
        seuil = .74 if rl in ("dent", "jante") else .86 if rl in ("moyeu", "axe", "boulon") else .80
        if us > seuil + .1 * hauteur: continue
        p = pa * .55 + (1 - hauteur) * .55
        if rl in ("moyeu", "boulon", "axe"): p -= .12
        etage = "oxidized" if p > .74 else "weathered" if p > .57 else "exposed" if p > .40 else "neuf"
        mat = {"dent": "cut", "jante": "bloc", "cordon": "cut", "bras": "bloc", "moyeu": "bloc", "boulon": "cisele", "axe": "cut"}[rl]
        monde[(xx, yy, zz)] = etage + ":" + mat
    # mousse sur ce qui est près du sol, lierre qui pend des bras et de la jante
    for (xx, yy, zz), m in list(monde.items()):
        if (xx, yy + 1, zz) not in monde and yy < 30 and rng.random() < .6 - yy / 55: monde[(xx, yy, zz)] = "mousse"
    for (xx, yy, zz), m in list(monde.items()):
        if (xx, yy - 1, zz) not in monde and m != "mousse" and rng.random() < .012:
            for k in range(1, rng.randint(3, 10)):
                if (xx, yy - k, zz) in monde or yy - k < 0: break
                monde[(xx, yy - k, zz)] = "lierre"
    # un arbuste a poussé sur le moyeu, de la terre accumulée sur le haut de la jante
    hm = max(yy for (xx, yy, zz) in monde if abs(xx) < 4 and abs(zz) < 20 and yy < cy + 30)
    for k in range(1, 6): monde[(0, hm + k, 2)] = "tronc"
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            for dy in range(4, 9):
                if dx * dx + dz * dz + (dy - 6) ** 2 < 10: monde.setdefault((dx, hm + dy, 2 + dz), "arbre")
    debris(monde, sol, rng)
    return monde, sol

PAL = {"neuf:bloc": (186, 141, 79), "neuf:cut": (187, 145, 85), "neuf:cisele": (141, 93, 50),
       "exposed:bloc": (179, 106, 63), "exposed:cut": (183, 112, 68), "exposed:cisele": (135, 63, 38),
       "weathered:bloc": (164, 55, 42), "weathered:cut": (165, 63, 49), "weathered:cisele": (120, 40, 32),
       "oxidized:bloc": (143, 13, 32), "oxidized:cut": (144, 19, 35), "oxidized:cisele": (105, 10, 26),
       "mousse": (88, 118, 48), "lierre": (52, 96, 36), "herbe": (110, 150, 70), "herbe_cote": (120, 92, 62), "terre": (120, 85, 60),
       "gravier": (125, 118, 112), "pierre": (125, 125, 125), "arbre": (60, 100, 45), "tronc": (95, 70, 45), "joueur": (40, 160, 220)}

def rendu(monde, sol, sortie, T=3, angle=0, titre=""):
    # sol autour (terrain), cratère : terre et gravier dans un rayon autour de l'entrée
    xs = [p[0] for p in monde]; zs = [p[2] for p in monde]
    x0, x1, z0, z1 = min(xs) - 40, max(xs) + 40, min(zs) - 60, max(zs) + 60
    tout = dict(monde)
    for x in range(x0, x1):
        for z in range(z0, z1):
            h = int(round(float(sol(np.array(x), np.array(z)))))
            d = min(abs(z) / 1.0, 999) if abs(x) < R_TETE else 999
            m = "herbe"
            if abs(x) < R_TETE * .85 and abs(z) < 14 + 6 * math.sin(x / 7): m = "terre" if (x * 7 + z * 3) % 5 else "gravier"
            if (x, h, z) not in tout: tout[(x, h, z)] = m
    # quelques arbres et un joueur pour l'échelle
    for (tx, tz) in [(-150, 30), (-160, -25), (140, 40), (155, -20), (-60, 55), (70, -58)]:
        h = int(round(float(sol(np.array(tx), np.array(tz)))))
        for k in range(1, 7): tout[(tx, h + k, tz)] = "tronc"
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for dy in range(5, 9):
                    if abs(dx) + abs(dz) + abs(dy - 7) < 4: tout.setdefault((tx + dx, h + dy, tz + dz), "arbre")
    h = int(round(float(sol(np.array(-20), np.array(22)))))
    tout[(-20, h + 1, 22)] = "joueur"; tout[(-20, h + 2, 22)] = "joueur"
    # projection isométrique : x à droite-bas, z à gauche-bas
    def proj(x, y, z):
        if angle: x, z = z, -x
        return ((x - z) * T, (x + z) * T / 2 - y * T)
    items = sorted(tout.items(), key=lambda kv: ((kv[0][0] + kv[0][2]) if not angle else (kv[0][2] - kv[0][0]), kv[0][1]))
    ps = [proj(*p) for p in tout]
    mx, Mx = min(p[0] for p in ps) - 20, max(p[0] for p in ps) + 20
    my, My = min(p[1] for p in ps) - 40, max(p[1] for p in ps) + 20
    img = Image.new("RGB", (int(Mx - mx), int(My - my)), (178, 206, 232))
    dr = ImageDraw.Draw(img)
    for (x, y, z), m in items:
        if angle:
            vis_g, vis_d = (x + 1, y, z) not in tout, (x, y, z + 1) not in tout
            vis_d = (x + 1, y, z) not in tout; vis_g = (x, y, z + 1) not in tout
            vis_d, vis_g = (x, y, z + 1) not in tout, (x - 1, y, z) not in tout
        else:
            vis_g, vis_d = (x, y, z + 1) not in tout, (x + 1, y, z) not in tout
        vis_h = (x, y + 1, z) not in tout
        if not (vis_g or vis_d or vis_h): continue
        c = PAL[m]
        if m == "herbe" or m == "mousse": cote = PAL["herbe_cote"] if m == "herbe" else (78, 96, 44)
        else: cote = c
        j = ((x * 73856093) ^ (y * 19349663) ^ (z * 83492791)) % 17 - 8
        c = tuple(max(0, min(255, k + j)) for k in c); cote = tuple(max(0, min(255, k + j)) for k in cote)
        sx, sy = proj(x, y, z); sx -= mx; sy -= my
        haut = [(sx, sy - T), (sx + T, sy - T / 2), (sx, sy), (sx - T, sy - T / 2)]
        g = [(sx - T, sy - T / 2), (sx, sy), (sx, sy + T), (sx - T, sy + T / 2)]
        d = [(sx, sy), (sx + T, sy - T / 2), (sx + T, sy + T / 2), (sx, sy + T)]
        if vis_h: dr.polygon(haut, fill=c)
        if vis_g: dr.polygon(g, fill=tuple(int(k * .72) for k in cote))
        if vis_d: dr.polygon(d, fill=tuple(int(k * .86) for k in cote))
    if titre:
        f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 28)
        dr.text((24, 20), titre, fill=(30, 30, 40), font=f)
    img.save(sortie)
    return img

if __name__ == "__main__":
    b = construire()
    m, sol = poser(b)
    ys = [p[1] for p in m]
    print("blocs", len(m), "hauteur max au-dessus du sol", max(ys))
    rendu(m, sol, sys.argv[1], T=3, angle=0, titre="Le rouage géant — vue de trois quarts")
    rendu(m, sol, sys.argv[2], T=3, angle=1, titre="Le rouage géant — autre côté")
