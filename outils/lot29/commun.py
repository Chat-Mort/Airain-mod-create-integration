# Outils communs des maquettes de giga-structures (lot29) : voxels, primitives, patine, terrain, échelle, rendu.
import math, sys
sys.path.insert(0, '../lot28')
import vue
from PIL import Image, ImageDraw, ImageFont

S = '/tmp/claude-0/-home-user/8d4535d7-e30b-5a19-b538-b49e36a021d9/scratchpad/giga/'
SOL_MONDE = 70          # hauteur du sol supposée dans le monde (pour les repères)
LIMITE = 320            # limite de construction
NUAGES = 192

PAL = {"neuf:bloc": (186, 141, 79), "neuf:cut": (187, 145, 85), "neuf:cisele": (141, 93, 50),
       "exposed:bloc": (179, 106, 63), "exposed:cut": (183, 112, 68), "exposed:cisele": (135, 63, 38),
       "weathered:bloc": (164, 55, 42), "weathered:cut": (165, 63, 49), "weathered:cisele": (120, 40, 32),
       "oxidized:bloc": (143, 13, 32), "oxidized:cut": (144, 19, 35), "oxidized:cisele": (105, 10, 26),
       "mousse": (88, 118, 48), "lierre": (52, 96, 36), "herbe": (110, 150, 70), "herbe_cote": (120, 92, 62), "terre": (120, 85, 60),
       "gravier": (125, 118, 112), "pierre": (125, 125, 125), "ardoise": (72, 72, 78), "arbre": (60, 100, 45), "tronc": (95, 70, 45),
       "joueur": (40, 160, 220), "fer": (70, 70, 76), "rail": (110, 105, 100), "bois": (130, 95, 60), "verre": (170, 205, 215),
       "toile": (196, 178, 140), "toile2": (170, 150, 112), "charbon": (40, 38, 40), "eau": (60, 100, 190), "laiton": (205, 160, 60),
       "feu": (240, 170, 60), "oeil": (255, 120, 40), "sable": (214, 200, 150)}
CP = {"herbe": PAL["herbe_cote"]}

# ---- bruit de valeur haché (usure et patine)
def _h(x, y, z, s):
    n = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (s * 2654435761)
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535
def bruit(x, y, z, e, s=1):
    x, y, z = x / e, y / e, z / e
    xi, yi, zi = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = x - xi, y - yi, z - zi
    fx, fy, fz = fx*fx*(3-2*fx), fy*fy*(3-2*fy), fz*fz*(3-2*fz)
    l = lambda a, b, t: a + (b - a) * t
    g = lambda a, b, c: _h(xi + a, yi + b, zi + c, s)
    return l(l(l(g(0,0,0), g(1,0,0), fx), l(g(0,1,0), g(1,1,0), fx), fy), l(l(g(0,0,1), g(1,0,1), fx), l(g(0,1,1), g(1,1,1), fx), fy), fz)
def fbm(x, y, z, e, s=1): return bruit(x, y, z, e, s) * .6 + bruit(x, y, z, e / 2.3, s + 7) * .4

class V(dict):
    """Monde de voxels : (x, y, z) -> matériau. Les rôles d'airain ('bloc', 'cut', 'cisele') prennent leur patine à la fin."""
    def mettre(self, x, y, z, m): self[(int(round(x)), int(round(y)), int(round(z)))] = m
    def boite(self, x0, x1, y0, y1, z0, z1, m, creux=False):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    if creux and x0 < x < x1 and y0 < y < y1 and z0 < z < z1: continue
                    self[(x, y, z)] = m
    def cylindre(self, axe, c, r, a0, a1, m, r_in=-1):
        """Cylindre le long de l'axe 'x', 'y' ou 'z' ; c = centre dans les deux autres axes."""
        R = int(r + 1)
        for t in range(a0, a1 + 1):
            for i in range(-R, R + 1):
                for j in range(-R, R + 1):
                    d = math.hypot(i, j)
                    if d <= r + .5 and d > r_in + .5:
                        p = {'x': (t, c[0] + i, c[1] + j), 'y': (c[0] + i, t, c[1] + j), 'z': (c[0] + i, c[1] + j, t)}[axe]
                        self[p] = m
    def ligne(self, p0, p1, r, m):
        L = max(1, int(math.dist(p0, p1) * 1.5))
        R = int(r + 1)
        for k in range(L + 1):
            t = k / L
            cx, cy, cz = (p0[i] + (p1[i] - p0[i]) * t for i in range(3))
            for i in range(-R, R + 1):
                for j in range(-R, R + 1):
                    for l in range(-R, R + 1):
                        if i*i + j*j + l*l <= r * r + .3: self.mettre(cx + i, cy + j, cz + l, m)
    def ellipsoide(self, c, rx, ry, rz, m, coque=0):
        for x in range(-int(rx) - 1, int(rx) + 2):
            for y in range(-int(ry) - 1, int(ry) + 2):
                for z in range(-int(rz) - 1, int(rz) + 2):
                    d = (x / rx) ** 2 + (y / ry) ** 2 + (z / rz) ** 2
                    if d <= 1 and (not coque or d > (1 - coque) ** 2): self[(c[0] + x, c[1] + y, c[2] + z)] = m

def patiner(v, sol=0, haut=150, trous=.0, graine=3):
    """Airain : étage de patine selon la hauteur (le pied rougit) et des coulures ; trous d'usure optionnels."""
    out = {}
    for (x, y, z), m in v.items():
        if m in ("bloc", "cut", "cisele"):
            if trous and y > sol and fbm(x + 300, y + 300, z + 300, 7, graine) > 1 - trous: continue
            pa = fbm(x * 1.8, y * .35, z * 1.8, 10, graine) * .6 + fbm(x + 50, y + 50, z + 50, 22, graine + 1) * .4
            h = (y - sol) / haut
            p = pa * .55 + (1 - max(-1, min(1, h))) * .55
            e = "oxidized" if p > .74 else "weathered" if p > .57 else "exposed" if p > .40 else "neuf"
            out[(x, y, z)] = e + ":" + m
        else: out[(x, y, z)] = m
    return V(out)

def terrain(v, x0, x1, z0, z1, h=lambda x, z: 0, arbres=(), joueurs=(), sol_mat=lambda x, z: "herbe"):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            y = int(round(h(x, z)))
            v.setdefault((x, y, z), sol_mat(x, z))
    for (tx, tz) in arbres:
        y = int(round(h(tx, tz)))
        for k in range(1, 7): v[(tx, y + k, tz)] = "tronc"
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for dy in range(5, 9):
                    if abs(dx) + abs(dz) + abs(dy - 7) < 4: v.setdefault((tx + dx, y + dy, tz + dz), "arbre")
    for (jx, jz) in joueurs:
        y = int(round(h(jx, jz)))
        v[(jx, y + 1, jz)] = "joueur"; v[(jx, y + 2, jz)] = "joueur"

def rendre(v, nom, titre, sous="", **k):
    """Rendu, puis un bandeau de titre (et une ligne d'explication) au-dessus, aussi large qu'il le faut."""
    import os; os.makedirs(S, exist_ok=True)
    vue.vue(v, PAL, S + nom, cote_pal=CP, **k)
    im = Image.open(S + nom)
    f1 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 26)
    f2 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 18)
    w = max(im.width, int(f1.getlength(titre)) + 48, int(f2.getlength(sous)) + 48)
    out = Image.new("RGB", (w, im.height + 30), im.getpixel((2, 2)))
    out.paste(im, ((w - im.width) // 2, 30))
    d = ImageDraw.Draw(out)
    d.text((24, 14), titre, fill=(30, 30, 40), font=f1)
    if sous: d.text((24, 48), sous, fill=(50, 50, 60), font=f2)
    out.save(S + nom)
    print(nom, len(v), "blocs")

def poser_tourne(dest, local, pivot, tangage=0.0, lacet=0.0):
    """Pose un objet local (repère : x long, y haut, z large) tourné de 'tangage' (autour de z) puis 'lacet' (autour de y), à 'pivot'.
    Échantillonnage inverse : pas de trous dans les pièces penchées."""
    if not local: return
    ct, st, cl, sl = math.cos(tangage), math.sin(tangage), math.cos(lacet), math.sin(lacet)
    R = max(max(abs(a) for a in p) for p in local) + 2
    for x in range(-R, R + 1):
        for y in range(-R, R + 1):
            for z in range(-R, R + 1):
                # inverse du lacet puis du tangage
                x1, z1 = x * cl - z * sl, x * sl + z * cl
                xl, yl = x1 * ct + y * st, -x1 * st + y * ct
                m = local.get((int(round(xl)), int(round(yl)), int(round(z1))))
                if m: dest[(pivot[0] + x, pivot[1] + y, pivot[2] + z)] = m

def sauver(v, nom, dy):
    """Garde l'élévation (vue de face, x-y) de la structure seule pour la planche comparative ; dy = décalage vers le Y du monde."""
    import pickle, os; os.makedirs(S, exist_ok=True)
    face = {}
    for (x, y, z), m in v.items():
        k = (x, y + dy)
        if k not in face or z < face[k][0]: face[k] = (z, m)
    pickle.dump({k: m for k, (z, m) in face.items()}, open(S + nom + ".elev", "wb"))
