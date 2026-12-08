# Outils communs des maquettes du lavoir (8 déc. 2026) : pièce, escaliers, bâtiment à pignons, chaîne de lavage.
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from pieces import Piece, AIR

def esc(mat, face, haut=False): return "%s[facing=%s,half=%s,shape=straight,waterlogged=false]" % (mat, face, "top" if haut else "bottom")
def log(mat, axe="y"): return "%s[axis=%s]" % (mat, axe)
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}

class Maquette:
    def __init__(self, nom, sx, sy, sz):
        self.P = Piece(nom, sx, sy, sz); self.size = (sx, sy, sz)
        self.machine = set(); self.tapis = []; self.dx = 0
    def put(self, x, y, z, s, m=False):
        x += self.dx
        self.P.put(x, y, z, s)
        if m: self.machine.add((x, y, z))
        else: self.machine.discard((x, y, z))
    def box(self, x0, y0, z0, x1, y1, z1, s, m=False):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): self.put(x, y, z, s, m)
    def get(self, x, y, z): return self.P.get(x + self.dx, y, z)
    def ecrire(self, dossier, nom):
        """Deux fichiers : <nom>_vue.nbt (avec les tapis, pour les images) et <nom>.nbt (à imprimer : tapis à poser à la main)."""
        os.makedirs(dossier, exist_ok=True)
        self.P.nom = nom + "_vue"; self.P.ecrire(dossier)
        for (x, y, z) in self.tapis: self.P.put(x, y, z, AIR)
        self.P.nom = nom; n = self.P.ecrire(dossier)
        return n

def batiment(m, x0, x1, z0, z1, yf, h, mur, socle, poteau, toit, faitage, fenetre, sol, pas=4, debord=True):
    """Bâtiment à pignons sur x (faîtage le long de x, pentes au nord et au sud). yf = niveau du sol (plancher)."""
    m.box(x0 + 1, yf + 1, z0 + 1, x1 - 1, yf + h + 9, z1 - 1, AIR)
    m.box(x0, yf, z0, x1, yf, z1, sol)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                for y in range(yf + 1, yf + h + 1): m.put(x, y, z, socle if y <= yf + 2 else mur)
    for x in sorted(set(list(range(x0, x1 + 1, pas)) + [x1])):
        for z in (z0, z1):
            for y in range(yf + 1, yf + h + 1): m.put(x, y, z, poteau)
            if x not in (x0, x1) and x + 2 < x1:
                for y in range(yf + 3, yf + h - 1):
                    m.put(x + 2, y, z, fenetre)
    for z in sorted(set(list(range(z0, z1 + 1, pas)) + [z1])):
        for x in (x0, x1):
            for y in range(yf + 1, yf + h + 1): m.put(x, y, z, poteau)
    # sablière
    for x in range(x0, x1 + 1):
        for z in (z0, z1): m.put(x, yf + h, z, log(poteau.split("[")[0], "x"))
    for z in range(z0, z1 + 1):
        for x in (x0, x1): m.put(x, yf + h, z, log(poteau.split("[")[0], "z"))
    # toit
    w = z1 - z0 + 1; demi = w // 2
    a, b = (x0 - 1, x1 + 1) if debord else (x0, x1)
    for k in range(-1 if debord else 0, demi):
        y = yf + h + 1 + k
        for x in range(a, b + 1):
            m.put(x, y, z0 + k, esc(toit, "south")); m.put(x, y, z1 - k, esc(toit, "north"))
        for x in (x0, x1):
            for z in range(z0 + k + 1, z1 - k):
                if k >= 0: m.put(x, y, z, mur)
    if w % 2:
        for x in range(a, b + 1): m.put(x, yf + h + 1 + demi, z0 + demi, faitage)
    # oculus dans les pignons
    zc = z0 + demi
    for x in (x0, x1): m.put(x, yf + h + 2, zc, fenetre)
    return yf + h + 1 + demi

def lampes(m, x0, x1, z, y, pas=4):
    for x in range(x0, x1 + 1, pas): m.put(x, y, z, "airain:airain_pendant_lamp")

def tapis(m, chemin):
    """chemin : liste de (x, y, z, sens) ; sens = 'h' (plat) ou 'd' (descend) ; tapis vers l'est."""
    for i, (x, y, z, sens) in enumerate(chemin):
        part = "start" if i == 0 else ("end" if i == len(chemin) - 1 else "middle")
        pente = "horizontal" if sens == "h" else "downward"
        m.put(x, y, z, "create:belt[casing=false,facing=east,part=%s,slope=%s,waterlogged=false]" % (part, pente))
        m.tapis.append((x + m.dx, y, z))
        if sens == "d":
            for dy in (1, 2): m.put(x, y + dy, z, AIR)
        else:
            m.put(x, y + 1, z, AIR)
    for (x, y, z, s) in (chemin[0], chemin[-1]):
        pass

def broyeur(m, x, y, z, fond):
    """Deux roues de broyage (axe z) écartées d'un bloc ; trémie au-dessus de l'écart ; le concassé tombe en (x+1, y-1, z)."""
    m.put(x, y, z, "create:crushing_wheel[axis=z]"); m.put(x + 2, y, z, "create:crushing_wheel[axis=z]")
    m.put(x + 1, y, z, AIR)
    m.put(x + 1, y + 1, z, "minecraft:hopper[enabled=true,facing=down]")
    # arbres d'entraînement vers le mur du fond, roues dentées croisées
    for dz in range(1, 3):
        m.put(x, y, z + dz, "create:shaft[axis=z]"); m.put(x + 2, y, z + dz, "create:shaft[axis=z]")
    m.put(x, y, z + 3, "create:cogwheel[axis=z]"); m.put(x + 1, y, z + 3, "create:cogwheel[axis=z]"); m.put(x + 2, y, z + 3, "create:cogwheel[axis=z]")
    m.put(x + 1, y, z + 4, "create:shaft[axis=z]")
    for dx in (0, 2):
        m.put(x + dx, y - 1, z, fond); m.put(x + dx, y - 1, z + 1, fond); m.put(x + dx, y - 1, z + 2, fond)
    # bac de déversement autour de la trémie
    for (dx, dz) in ((0, -1), (1, -1), (2, -1), (0, 1), (2, 1), (1, 1)):
        m.put(x + dx, y + 1, z + dz, "minecraft:spruce_trapdoor[facing=north,half=bottom,open=true,powered=false,waterlogged=false]" if dz < 0 else "minecraft:spruce_trapdoor[facing=south,half=bottom,open=true,powered=false,waterlogged=false]")

def bassin_coeur(m, xc, y, zc, rebord):
    """Le cœur en (xc, y, zc), le bassin au sud (z+1 à z+5, x-3 à x+3), deux ventilateurs dans le rebord sud qui soufflent vers le nord.
    Entonnoir d'entrée à l'ouest du cœur, entonnoir de sortie à l'est. Renvoie (x entrée, x sortie)."""
    m.put(xc, y, zc, "airain:washery_core[facing=south]", True)
    m.box(xc - 3, y - 1, zc + 1, xc + 3, y - 1, zc + 6, rebord)
    for x in range(xc - 3, xc + 4):
        for z in range(zc + 1, zc + 7):
            bord = x in (xc - 3, xc + 3) or z == zc + 6
            m.put(x, y, z, rebord if bord else "minecraft:water", not bord)
    for x in (xc - 1, xc + 1): m.put(x, y, zc + 6, "create:encased_fan[facing=north]", True)
    m.put(xc, y, zc + 6, "airain:airain_wall_lamp[facing=north]") if False else None
    for x in (xc - 2, xc + 2): m.put(x, y, zc + 1, "airain:airain_grate")
    m.put(xc - 1, y, zc, "create:andesite_funnel[extracting=false,facing=west,powered=false]")
    m.put(xc + 1, y, zc, "create:andesite_funnel[extracting=true,facing=east,powered=false]")
    # hotte au-dessus du bassin
    m.box(xc - 3, y + 4, zc + 1, xc + 3, y + 4, zc + 6, "airain:airain_grate")
    for x in (xc - 3, xc + 3):
        for z in (zc + 1, zc + 6):
            for yy in range(y + 1, y + 4): m.put(x, yy, z, "airain:airain_support")
    # marquage au sol autour du bassin
    return xc - 2, xc + 2

def reserve(m, x, y, z0, z1, face="west"):
    """Mur de tonneaux (réserve vérifiée) sur deux rangs de haut."""
    for z in range(z0, z1 + 1):
        for yy in (y, y + 1): m.put(x, yy, z, "minecraft:barrel[facing=%s,open=false]" % face, True)

def appentis(m, x0, x1, z0, z1, yf, h, mur, socle, poteau, toit, dalle, fenetre, sol, pas=4, bas="east", chaine=None):
    """Bâtiment à toit en appentis : le toit descend vers l'est (bas='east'), d'un bloc tous les deux.
    h = hauteur du mur bas (côté est). Renvoie la fonction hauteur du toit r(x)."""
    L = x1 - x0
    def r(x): return yf + h + 1 + ((x1 - x) // 3) // 2
    m.box(x0 + 1, yf + 1, z0 + 1, x1 - 1, r(x0) + 1, z1 - 1, AIR)
    m.box(x0, yf, z0, x1, yf, z1, sol)
    chaine = chaine or poteau.split("[")[0]
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not (x in (x0, x1) or z in (z0, z1)): continue
            for y in range(yf + 1, r(x)):
                s = socle if y <= yf + 2 else mur
                m.put(x, y, z, s)
    poteaux_x = sorted(set(list(range(x0, x1 + 1, pas)) + [x1]))
    for x in poteaux_x:
        for z in (z0, z1):
            for y in range(yf + 1, r(x)): m.put(x, y, z, poteau)
    for z in sorted(set(list(range(z0, z1 + 1, pas)) + [z1])):
        for x in (x0, x1):
            for y in range(yf + 1, r(x)): m.put(x, y, z, poteau)
    # fenêtres hautes (deux rangs) entre les poteaux, sur les longs côtés
    for i in range(len(poteaux_x) - 1):
        xa, xb = poteaux_x[i], poteaux_x[i + 1]
        for x in range(xa + 1, xb):
            for z in (z0, z1):
                for y in range(yf + 3, r(x) - 1):
                    if y != yf + 3 + (r(xa) - yf - 3) // 2: m.put(x, y, z, fenetre)
    # bandeau en bois à mi-hauteur
    for x in range(x0, x1 + 1):
        for z in (z0, z1):
            m.put(x, yf + 3 + (r(x0) - yf - 3) // 2, z, log(chaine, "x")) if m.get(x, yf + 3 + (r(x0) - yf - 3) // 2, z) == fenetre else None
    # toit
    base = dalle.split("[")[0]
    for x in range(x0 - 1, x1 + 2):
        xx = min(max(x, x0), x1)
        h2 = (x1 - xx) // 3
        y = r(xx)
        s = base + "[type=%s,waterlogged=false]" % ("top" if h2 % 2 else "bottom")
        for z in range(z0 - 1, z1 + 2):
            m.put(x, y, z, s)
            if h2 % 2 == 0 and x0 <= x <= x1 and z0 < z < z1 and m.get(x, y - 1, z) == AIR: pass
    # pignon est : toute la hauteur vitrée au-dessus du socle
    for z in range(z0 + 1, z1):
        if (z - z0) % pas != 0:
            for y in range(yf + 3, r(x1) - 1): m.put(x1, y, z, fenetre)
    for z in range(z0 + 1, z1):
        if (z - z0) % pas != 0:
            for y in range(yf + 3, r(x0)): m.put(x0, y, z, mur)
    return r

def lanterneau(m, x, y, z0, z1, toit_dalle, bois="minecraft:spruce"):
    """Petit lanterneau d'aération à volets sur un toit."""
    for z in range(z0, z1 + 1):
        for (dx, f) in ((0, "west"), (1, "east")):
            m.put(x + dx, y, z, "%s_trapdoor[facing=%s,half=bottom,open=true,powered=false,waterlogged=false]" % (bois, f))
        m.put(x, y + 1, z, toit_dalle); m.put(x + 1, y + 1, z, toit_dalle)

def coupe(m, dossier, nom, garder):
    """Écrit une vue en coupe : ne garde que les blocs pour lesquels garder(x, y, z, bloc) est vrai."""
    P = Piece(nom, *m.size)
    for (x, y, z), (s, n) in m.P.B.items():
        if garder(x, y, z, s): P.put(x, y, z, s, n)
    P.ecrire(dossier)
