# Plans décoratifs (préparation de la 2.0) : quatre grands ensembles déjà entièrement décorés, à imprimer au canon à schémas.
#   place_imperiale (49 × 49), gare_imperiale (65 × 29), esplanade_fondation (25 × 57), jardin_hiver (33 × 33).
# Pas de cœur ni de machine : pas de copie dans data/airain/plans. 1.92.1 : copie dans le mod comme structure
# (data/airain/structure/decor/X.nbt), posée par /place template airain:decor/X ~ ~ ~
# Toutes les tailles sont impaires pour avoir une vraie case centrale. Couche y = 0 : fondation pleine ; y = 1 : le sol.
# Écrit : pack/schematics/airain_decor_X.nbt (client) et pack/schematics/uploaded/airain/ (serveur).
import sys, os, shutil, math
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from pieces import Piece, AIR

PACK = "/home/user/sv/pack/schematics"
SORTIE = "/mnt/project-files/modpack/schemas_decor"
MOD = "/home/user/airain-mod-create-integration/src/main/resources/data/airain/structure/decor"

# ---------------------------------------------------------------- matériaux (steampunk : marbre, ardoise, airain, fer)
FOND = "airain:slate_bricks"
DALLE = "airain:marble_tiles"
CHEVRON = "airain:herringbone_slate"
PETITES = "airain:small_slate_tiles"
NOIR = "airain:polished_black_marble"
BLANC = "airain:polished_white_marble"
BRIQUE_B = "airain:white_marble_bricks"
CISELE = "airain:chiseled_airain"
AIRAIN = "airain:cut_airain"
RIVET = "airain:riveted_airain"
GAZON = "minecraft:grass_block"
EAU = "minecraft:water"
FLEURS = ["minecraft:red_tulip", "minecraft:orange_tulip", "minecraft:white_tulip", "minecraft:allium", "minecraft:cornflower",
          "minecraft:oxeye_daisy", "minecraft:poppy", "minecraft:azure_bluet"]

DIRS = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
GAUCHE = {"north": "west", "south": "east", "east": "north", "west": "south"}   # Direction.getCounterClockWise()


class Ensemble:
    def __init__(self, nom, sx, sy, sz):
        self.nom, self.sx, self.sy, self.sz = nom, sx, sy, sz
        self.P = Piece("airain_decor_" + nom, sx, sy, sz)
        self.box(0, 0, 0, sx - 1, 0, sz - 1, FOND)
        self.box(0, 2, 0, sx - 1, sy - 1, sz - 1, AIR)       # dégage le terrain au-dessus du sol
    def put(self, x, y, z, s): self.P.put(x, y, z, s)
    def get(self, x, y, z): return self.P.get(x, y, z)
    def box(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): self.put(x, y, z, s)
    def sol(self, x0, z0, x1, z1, s): self.box(x0, 1, z0, x1, 1, z1, s)
    def ecrire(self):
        n = self.P.ecrire(PACK)
        f = PACK + "/airain_decor_%s.nbt" % self.nom
        for d in (PACK + "/uploaded/airain", SORTIE):
            os.makedirs(d, exist_ok=True)
            shutil.copy(f, d)
        os.makedirs(MOD, exist_ok=True)
        shutil.copy(f, MOD + "/%s.nbt" % self.nom)
        print(self.nom, n, "blocs")


# ---------------------------------------------------------------- mobilier
def lampadaire(e, x, z, y=2, h=4, axe="x"):
    """Réverbère à double lanterne : pied, fût, tête (la crosse suit `axe`)."""
    for k in range(h):
        bas, haut = k == 0, k == h - 1
        e.put(x, y + k, z, "airain:airain_lamppost[bottom=%s,top=%s,double=%s,axis=%s]" % (
            str(bas).lower(), str(haut).lower(), str(haut).lower(), axe))


def banc(e, x, z, n, face, y=2):
    """Rangée de n bancs tournés vers `face`, posée depuis (x, z) vers la droite ; raccords et pieds calculés comme en jeu."""
    gx, gz = DIRS[GAUCHE[face]]
    dx, dz = -gx, -gz       # vers la droite
    for i in range(n):
        g, d, rang = i > 0, i < n - 1, i % 3
        e.put(x + dx * i, y, z + dz * i, "airain:imperial_bench[facing=%s,left=%s,right=%s,legs=%s,rank=%d]" % (
            face, str(g).lower(), str(d).lower(), str(g and d and rang == 0).lower(), rang))


def fontaine(e, cx, y, cz, coule=True):
    """Fontaine d'airain 3 × 3 (parties 0..8) et sa vasque haute (partie 9) au-dessus du centre."""
    for part in range(9):
        e.put(cx + part % 3 - 1, y, cz + part // 3 - 1, "airain:airain_fountain[part=%d,flowing=%s]" % (part, str(coule).lower()))
    e.put(cx, y + 1, cz, "airain:airain_fountain[part=9,flowing=%s]" % str(coule).lower())


def arbre(e, x, z, y=2, tronc=3, r=2, feuille="minecraft:azalea_leaves"):
    """Arbre taillé en boule (tronc de bouleau écorcé, houppier rond)."""
    for k in range(tronc): e.put(x, y + k, z, "minecraft:stripped_dark_oak_log[axis=y]")
    cy = y + tronc + r - 1
    for dx in range(-r, r + 1):
        for dy in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if dx * dx + dy * dy + dz * dz <= r * r + 1 and e.get(x + dx, cy + dy, z + dz) in (AIR, None):
                    e.put(x + dx, cy + dy, z + dz, feuille + "[persistent=true,distance=1,waterlogged=false]")


def parterre(e, x0, z0, x1, z1, graine=0, bord=NOIR):
    """Massif fleuri : bordure de marbre noir, terre, fleurs en bandes de couleur."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1): e.put(x, 1, z, bord)
            else:
                e.put(x, 1, z, GAZON)
                e.put(x, 2, z, FLEURS[(graine + (x - x0 + z - z0) // 2) % len(FLEURS)])


def bassin(e, x0, z0, x1, z1, margelle="airain:polished_white_marble_slab[type=bottom,waterlogged=false]", coin=BLANC):
    """Bassin rectangulaire au ras du sol : eau en y = 1, margelle basse en y = 2."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            bordure = x in (x0, x1) or z in (z0, z1)
            e.put(x, 1, z, BLANC if bordure else EAU)
            if bordure: e.put(x, 2, z, coin if (x in (x0, x1) and z in (z0, z1)) else margelle)


def toit_pyramide(e, x0, z0, x1, z1, y, mat="airain:slate_shingle_stairs", faite=CISELE):
    """Toit en pyramide d'ardoise sur le rectangle (x0..x1, z0..z1), à partir de y ; renvoie le y du faîte."""
    k = 0
    while x0 + k <= x1 - k and z0 + k <= z1 - k:
        a, b, c, d = x0 + k, x1 - k, z0 + k, z1 - k
        if a == b or c == d:
            e.box(a, y + k, c, b, y + k, d, faite); return y + k
        for x in range(a, b + 1):
            e.put(x, y + k, c, mat + "[facing=south,half=bottom,shape=straight,waterlogged=false]")
            e.put(x, y + k, d, mat + "[facing=north,half=bottom,shape=straight,waterlogged=false]")
        for z in range(c + 1, d):
            e.put(a, y + k, z, mat + "[facing=east,half=bottom,shape=straight,waterlogged=false]")
            e.put(b, y + k, z, mat + "[facing=west,half=bottom,shape=straight,waterlogged=false]")
        for (x, z, s) in ((a, c, "outer_left"), (b, c, "outer_right"), (a, d, "outer_right"), (b, d, "outer_left")):
            f = "south" if z == c else "north"
            e.put(x, y + k, z, mat + "[facing=%s,half=bottom,shape=%s,waterlogged=false]" % (f, s))
        k += 1
    return y + k - 1


def horloge(e, x, y, z, axe_ns=True):
    """Horloge de gare suspendue : accrochée sous le bloc (x, y + 1, z), cadrans vers le nord et le sud (ou est/ouest)."""
    e.put(x, y, z, "airain:station_clock[facing=%s]" % ("north" if axe_ns else "east"))


def suspension(e, x, y, z):
    e.put(x, y, z, "airain:airain_pendant_lamp")


# =====================================================================================================================
# PLACE IMPÉRIALE (49 × 49) : fontaine à trois vasques au centre d'un rond-point, quatre allées en croix,
# jardins fleuris et arbres taillés dans les quarts, kiosque à musique au sud-est, tour de l'horloge au nord.
# =====================================================================================================================
def place_imperiale():
    N, C = 49, 24
    e = Ensemble("place_imperiale", N, 30, N)
    e.sol(0, 0, N - 1, N - 1, GAZON)
    # trottoir tout autour, liseré de marbre noir
    for x in range(N):
        for z in range(N):
            b = min(x, z, N - 1 - x, N - 1 - z)
            if b == 0: e.put(x, 1, z, NOIR)
            elif b <= 2: e.put(x, 1, z, PETITES)
    # allées en croix (7 de large), bordées de marbre noir
    for a in range(3, N - 3):
        for w in range(-3, 4):
            s = NOIR if abs(w) == 3 else (DALLE if abs(w) <= 1 else CHEVRON)
            e.put(C + w, 1, a, s); e.put(a, 1, C + w, s)
    # rond-point (rayon 11) : dallage en anneaux, cerclé de noir
    for x in range(N):
        for z in range(N):
            d = math.hypot(x - C, z - C)
            if d <= 11.5:
                e.put(x, 1, z, NOIR if d > 10.5 else (DALLE if int(d) % 3 else CHEVRON))
    # fontaine : grand bassin (rayon 6), vasque de marbre sur un fût, fontaine d'airain au sommet
    for x in range(C - 7, C + 8):
        for z in range(C - 7, C + 8):
            d = math.hypot(x - C, z - C)
            if d <= 5.6: e.put(x, 1, z, EAU)
            elif d <= 6.6:
                e.put(x, 1, z, BLANC)
                e.put(x, 2, z, "airain:white_marble_brick_slab[type=bottom,waterlogged=false]")
    e.box(C - 1, 1, C - 1, C + 1, 3, C + 1, BRIQUE_B)
    for x in range(C - 3, C + 4):
        for z in range(C - 3, C + 4):
            e.put(x, 4, z, BLANC)
            if max(abs(x - C), abs(z - C)) == 3: e.put(x, 5, z, "airain:polished_white_marble_slab[type=bottom,waterlogged=false]")
            elif max(abs(x - C), abs(z - C)) == 2: e.put(x, 5, z, EAU)
    for (x, z) in ((C - 3, C - 3), (C + 3, C - 3), (C - 3, C + 3), (C + 3, C + 3)):
        e.put(x, 5, z, CISELE); e.put(x, 6, z, "airain:airain_lantern[hanging=false]")
    fontaine(e, C, 5, C)
    # bancs autour du rond-point, face à la fontaine, entre les allées
    for ang in (45, 135, 225, 315):
        r = math.radians(ang)
        bx, bz = C + round(math.cos(r) * 9.5), C + round(math.sin(r) * 9.5)
        face = ("west" if math.cos(r) > 0 else "east")
        banc(e, bx, bz - 1 if face == "west" else bz + 1, 3, face)
    # réverbères : un anneau autour du rond-point, puis le long des allées tous les 6 blocs
    for ang in range(0, 360, 30):
        if ang % 90 == 0: continue
        r = math.radians(ang)
        lampadaire(e, C + round(math.cos(r) * 12), C + round(math.sin(r) * 12))
    for a in list(range(4, C - 12, 6)) + list(range(C + 14, N - 3, 6)):
        for w in (-4, 4):
            lampadaire(e, C + w, a, axe="z"); lampadaire(e, a, C + w, axe="x")
    # bancs le long des allées, entre les réverbères
    for a in list(range(7, C - 12, 6)) + list(range(C + 17, N - 3, 6)):
        banc(e, C - 4, a - 1, 3, "east"); banc(e, C + 4, a + 1, 3, "west")
        banc(e, a + 1, C - 4, 3, "south"); banc(e, a - 1, C + 4, 3, "north")
    # les quatre jardins : massifs fleuris, arbres taillés, haies basses de buis (feuilles d'azalée en fleurs)
    for (qx, qz, g) in ((1, 1, 0), (1, 0, 2), (0, 1, 4), (0, 0, 6)):
        x0 = 4 if qx else C + 5
        z0 = 4 if qz else C + 5
        x1, z1 = x0 + 14, z0 + 14
        if not qx and not qz: continue          # le quart sud-est reçoit le kiosque
        parterre(e, x0 + 3, z0 + 3, x0 + 7, z0 + 7, g)
        parterre(e, x1 - 7, z1 - 7, x1 - 3, z1 - 3, g + 3)
        arbre(e, x1 - 4, z0 + 4); arbre(e, x0 + 4, z1 - 4)
        # au milieu : massif rond, vasque d'airain sur socle de marbre, quatre bancs autour
        mx, mz = x0 + 7, z0 + 7
        for x in range(mx - 2, mx + 3):
            for z in range(mz - 2, mz + 3):
                if abs(x - mx) + abs(z - mz) <= 3: e.put(x, 1, z, GAZON); e.put(x, 2, z, FLEURS[(g + abs(x - mx) + abs(z - mz)) % 8])
        e.put(mx, 2, mz, BLANC); e.put(mx, 3, mz, "airain:white_marble_pillar[axis=y,negative_end=true,positive_end=true]")
        e.put(mx, 4, mz, "minecraft:decorated_pot[facing=north,cracked=false,waterlogged=false]")
        for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):          # chemins de gravier jusqu'aux coins des massifs
            for k in range(3, 6): e.put(mx + dx * k, 1, mz + dz * k, "minecraft:gravel") if e.get(mx + dx * k, 2, mz + dz * k) == AIR else None
        banc(e, mx - 1, mz - 4, 3, "south"); banc(e, mx + 1, mz + 4, 3, "north")
        # rangée d'arbres le long du trottoir extérieur
        for k in range(1, 15, 4):
            arbre(e, x0 + k, z0 + 1 if qz else z1 - 1, r=1, tronc=3)
            arbre(e, x0 + 1 if qx else x1 - 1, z0 + k, r=1, tronc=3)
        for k in range(15):
            for (x, z) in ((x0 + k, z0 if qz else z1), (x0 if qx else x1, z0 + k)):
                if e.get(x, 1, z) == GAZON and e.get(x, 2, z) == AIR:
                    e.put(x, 2, z, "minecraft:flowering_azalea_leaves[persistent=true,distance=1,waterlogged=false]")
    # kiosque à musique (quart sud-est) : estrade octogonale, huit colonnes d'airain, toit d'ardoise en pointe
    kx, kz = C + 12, C + 12
    for x in range(kx - 6, kx + 7):
        for z in range(kz - 6, kz + 7):
            d = abs(x - kx) + abs(z - kz)
            if max(abs(x - kx), abs(z - kz)) <= 5 and d <= 8:
                e.put(x, 1, z, BLANC); e.put(x, 2, z, "airain:herringbone_slate")
                if max(abs(x - kx), abs(z - kz)) == 5 or d == 8:
                    e.put(x, 2, z, AIRAIN)
                    e.put(x, 3, z, "airain:airain_railing[north=false,east=false,south=false,west=false]")
    for (dx, dz) in ((-5, -3), (-5, 3), (5, -3), (5, 3), (-3, -5), (3, -5), (-3, 5), (3, 5)):
        for y in range(3, 7): e.put(kx + dx, y, kz + dz, "airain:airain_pillar[axis=y]")
    for (dx, dz) in ((-5, 0), (0, -5)):               # deux entrées face aux allées
        e.put(kx + dx, 3, kz + dz, AIR)
        e.put(kx + dx + (dx < 0) * -1, 1, kz + dz + (dz < 0) * -1,
              "airain:white_marble_brick_stairs[facing=%s,half=bottom,shape=straight,waterlogged=false]" % ("east" if dx else "south"))
    for x in range(kx - 5, kx + 6):
        for z in range(kz - 5, kz + 6):
            if abs(x - kx) + abs(z - kz) <= 8: e.put(x, 7, z, RIVET)
    toit_pyramide(e, kx - 5, kz - 5, kx + 5, kz + 5, 8)
    e.put(kx, 14, kz, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    suspension(e, kx, 6, kz)
    for (dx, dz) in ((-2, 0), (2, 0), (0, -2), (0, 2)): e.put(kx + dx, 3, kz + dz, "airain:workshop_stool")
    e.put(kx, 3, kz, "minecraft:note_block[instrument=harp,note=0,powered=false]")
    # tour de l'horloge (au nord, au bout de l'allée) : passage voûté, horloges sur les quatre faces, flèche d'ardoise
    tx0, tx1, tz0, tz1 = C - 4, C + 4, 3, 11
    for y in range(2, 22):
        for x in range(tx0, tx1 + 1):
            for z in range(tz0, tz1 + 1):
                if x in (tx0, tx1) or z in (tz0, tz1):
                    coin = x in (tx0, tx1) and z in (tz0, tz1)
                    e.put(x, y, z, "airain:airain_pillar[axis=y]" if coin else ("airain:slate_bricks" if y % 6 else AIRAIN))
    for z in range(tz0, tz1 + 1):                    # passage voûté sur l'axe de l'allée
        for x in range(C - 2, C + 3):
            for y in range(2, 7 if abs(x - C) < 2 else 6): e.put(x, y, z, AIR)
        e.put(C - 2, 6, z, "airain:slate_brick_stairs[facing=east,half=top,shape=straight,waterlogged=false]")
        e.put(C + 2, 6, z, "airain:slate_brick_stairs[facing=west,half=top,shape=straight,waterlogged=false]")
    for x in range(tx0, tx1 + 1):
        for z in range(tz0, tz1 + 1): e.put(x, 1, z, DALLE)
    for z in (tz0 + 2, tz1 - 2): suspension(e, C, 6, z)
    for y in (9, 15):                                  # vitraux sur les quatre faces
        for k in (-2, 0, 2):
            e.put(C + k, y, tz0, "airain:stained_glass_window[facing=north]"); e.put(C + k, y, tz1, "airain:stained_glass_window[facing=south]")
            e.put(tx0, y, 7 + k, "airain:stained_glass_window[facing=west]"); e.put(tx1, y, 7 + k, "airain:stained_glass_window[facing=east]")
    e.box(tx0 - 1, 22, tz0 - 1, tx1 + 1, 22, tz1 + 1, CISELE)
    # horloges : sous une console d'airain en saillie sur chaque face
    for (x, z, ns) in ((C, tz0 - 1, True), (C, tz1 + 1, True), (tx0 - 1, 7, False), (tx1 + 1, 7, False)):
        e.put(x, 20, z, CISELE); horloge(e, x, 19, z, ns)
    h = toit_pyramide(e, tx0 - 1, tz0 - 1, tx1 + 1, tz1 + 1, 23)
    e.put(C, h + 1, 7, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    for y in range(2, 6):                              # escalier intérieur jusqu'au premier niveau (échelle d'airain)
        e.put(tx0 + 1, y + 5, tz0 + 1, "airain:airain_ladder[facing=east,waterlogged=false]")
    e.ecrire()


# =====================================================================================================================
# GARE IMPÉRIALE (65 × 29) : parvis au sud, salle des pas perdus (guichets, vitraux), grande halle de verre avec deux quais
# et deux voies Create, horloge suspendue au milieu de la halle.
#   z 22..28 : parvis   z 15..21 : salle des pas perdus   z 0..14 : halle (quai, voie, quai central, voie, quai)
# =====================================================================================================================
def gare_imperiale():
    LX, LZ = 65, 29
    e = Ensemble("gare_imperiale", LX, 22, LZ)
    C = LX // 2
    # ---- parvis
    e.sol(0, 22, LX - 1, LZ - 1, PETITES)
    for x in range(LX):
        e.put(x, 1, LZ - 1, NOIR)
        for z in range(22, LZ - 1):
            if abs(x - C) <= 4: e.put(x, 1, z, DALLE if abs(x - C) < 4 else NOIR)
    bassin(e, C - 17, 23, C - 9, 27); bassin(e, C + 9, 23, C + 17, 27)
    fontaine(e, C - 13, 1, 25); fontaine(e, C + 13, 1, 25)
    for x in list(range(2, C - 18, 6)) + list(range(C + 20, LX - 1, 6)):
        lampadaire(e, x, 23, axe="x"); lampadaire(e, x, 27, axe="x")
        banc(e, x + 2, 26, 3, "north") if x + 4 < LX - 1 else None
    for x in (C - 5, C + 5): lampadaire(e, x, 27, axe="x")
    # ---- salle des pas perdus : murs de marbre blanc, sol de dalles, guichets et vitraux
    x0, x1, z0, z1 = 10, LX - 11, 15, 21
    e.sol(x0, z0, x1, z1, DALLE)
    for x in range(x0, x1 + 1):
        for y in range(2, 9):
            for z in (z0, z1):
                e.put(x, y, z, "airain:white_marble_pillar[axis=y,negative_end=false,positive_end=false]" if (x - x0) % 6 == 0 else BRIQUE_B)
    for z in range(z0, z1 + 1):
        for y in range(2, 9):
            for x in (x0, x1): e.put(x, y, z, BRIQUE_B)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1): e.put(x, 9, z, CISELE if x in (x0, x1) or z in (z0, z1) else RIVET)
    toit_pyramide(e, x0, z0, x1, z1, 10)              # long toit d'ardoise sur la salle
    for x in range(x0 + 3, x1 - 2, 6):                # vitraux côté parvis et côté halle
        for y in (4, 5, 6):
            e.put(x, y, z1, "airain:stained_glass_window[facing=south]")
            e.put(x + 1, y, z1, "airain:stained_glass_window[facing=south]")
    for x in range(C - 2, C + 3):                     # grande porte côté parvis, passage côté halle
        for y in range(2, 6): e.put(x, y, z1, AIR); e.put(x, y, z0, AIR)
    for dx in (-14, 14):                              # deux portes latérales vers les quais
        for y in range(2, 5):
            for k in (0, 1): e.put(C + dx + k, y, z0, AIR)
    for x in range(C - 2, C + 3): e.put(x, 6, z1, CISELE)
    horloge(e, C, 5, z1 + 1); e.put(C, 6, z1 + 1, CISELE)
    # guichets : comptoirs d'airain avec grilles, le long du mur ouest
    for k, z in enumerate(range(z0 + 1, z1)):
        e.put(x0 + 1, 2, z, "airain:imperial_desk[facing=east]" if k % 2 == 0 else AIRAIN)
        e.put(x0 + 1, 3, z, "airain:airain_bars")
        e.put(x0 + 2, 2, z, AIR)
    for z in range(z0 + 1, z1): e.put(x1 - 1, 4, z, "airain:duty_board[facing=west]") if (z - z0) % 2 else None
    banc(e, C - 8, z0 + 3, 4, "south"); banc(e, C + 5, z0 + 3, 4, "south")
    banc(e, C - 5, z1 - 3, 4, "north"); banc(e, C + 8, z1 - 3, 4, "north")
    for x in range(x0 + 4, x1, 8): suspension(e, x, 8, 18)
    # ---- halle : quais, voies, piliers d'airain, verrière à deux pans sur des fermes en treillis
    e.sol(0, 0, LX - 1, 14, CHEVRON)
    for x in range(LX):
        for z in (2, 3, 4, 9, 10, 11): e.put(x, 1, z, "minecraft:gravel")          # ballast
        for z in (3, 10): e.put(x, 2, z, "create:track[shape=xo,turn=false,waterlogged=false]")
    for x in range(LX):                               # bords de quai : bande d'avertissement
        for z in (1, 5, 8, 12): e.put(x, 1, z, "airain:yellow_hazard_stripes")
    for x in range(LX):
        e.put(x, 1, 0, PETITES); e.put(x, 1, 13, PETITES); e.put(x, 1, 14, PETITES)
        for z in (6, 7): e.put(x, 1, z, DALLE)       # quai central
    H = 9
    for x in range(0, LX, 8):                         # piliers et fermes
        for z in (0, 14):
            for y in range(2, H + 1): e.put(x, y, z, "airain:airain_pillar[axis=y]")
        for y in range(2, H + 1): e.put(x, y, 7, "airain:airain_pillar[axis=y]") if 0 < x < LX - 1 else None
        for z in range(0, 15): e.put(x, H + 1, z, "airain:airain_lattice_girder[alt=false,axis=z]")
    for x in range(LX):                               # pans de verre de z = 0 à 7 et de 14 à 7
        for k in range(7):
            e.put(x, H + 2 + k, k, "airain:airain_glass_roof[facing=south]")
            e.put(x, H + 2 + k, 14 - k, "airain:airain_glass_roof[facing=north]")
        e.put(x, H + 9, 7, "airain:airain_skylight")
        e.put(x, H + 1, 0, CISELE); e.put(x, H + 1, 14, CISELE)
        if x % 8: e.put(x, H + 1, 7, "airain:airain_beam[axis=x,turned=false]")
    for x in range(LX):                               # mur du fond (nord) vitré, ouvert sous la verrière
        for y in range(2, H + 1):
            if x % 8: e.put(x, y, 0, "airain:airain_mesh_fence") if y < 4 else e.put(x, y, 0, "minecraft:glass_pane")
    for x in range(4, LX, 8):                         # suspensions et bancs sur les quais
        suspension(e, x, H, 7)
        if 8 < x < LX - 8:
            banc(e, x + 1, 6, 3, "north"); banc(e, x - 1, 7, 3, "south")
            e.put(x, 2, 13, "airain:airain_signpost")
    horloge(e, C, H, 7, axe_ns=True)                  # la grande horloge sous la poutre faîtière, au milieu de la halle
    e.put(C, H + 1, 7, "airain:airain_lattice_girder[alt=false,axis=z]")
    for z in range(15):
        e.put(0, H + 1, z, CISELE); e.put(LX - 1, H + 1, z, CISELE)
    e.ecrire()


# =====================================================================================================================
# ESPLANADE DE LA FONDATION (25 × 57) : porte monumentale au sud, allée de réverbères et de bannières, deux bassins,
# place des trophées au nord autour du grand étendard.
# =====================================================================================================================
def esplanade_fondation():
    LX, LZ = 25, 57
    C = LX // 2
    e = Ensemble("esplanade_fondation", LX, 20, LZ)
    e.sol(0, 0, LX - 1, LZ - 1, GAZON)
    for x in range(LX):
        for z in range(LZ):
            if abs(x - C) <= 5: e.put(x, 1, z, NOIR if abs(x - C) == 5 else (DALLE if abs(x - C) <= 1 else CHEVRON))
            elif x in (0, LX - 1): e.put(x, 1, z, NOIR)
    # porte monumentale (z 51..55) : deux pylônes de marbre noir, arche d'airain ciselé, fronton
    for px in (C - 7, C + 7):
        e.box(px - 1, 1, 50, px + 1, 12, 54, "airain:black_marble_bricks")
        for y in range(2, 12):
            for (dx, dz) in ((-1, 50), (1, 50), (-1, 54), (1, 54)):
                e.put(px + dx, y, dz, "airain:black_marble_pillar[axis=y,negative_end=%s,positive_end=%s]" % (
                    str(y == 2).lower(), str(y == 11).lower()))
        e.box(px - 1, 12, 50, px + 1, 12, 54, CISELE)
        e.put(px, 13, 52, "airain:airain_lantern[hanging=false]")
        e.put(px, 7, 49, "airain:foundation_wall_banner[facing=north]"); e.put(px, 7, 55, "airain:foundation_wall_banner[facing=south]")
    for x in range(C - 6, C + 7):
        for z in range(50, 55): e.put(x, 10, z, CISELE if z in (50, 54) else RIVET)
        e.put(x, 9, 50, "airain:slate_brick_stairs[facing=south,half=top,shape=straight,waterlogged=false]") if abs(x - C) >= 5 else None
        e.put(x, 9, 54, "airain:slate_brick_stairs[facing=north,half=top,shape=straight,waterlogged=false]") if abs(x - C) >= 5 else None
    for x in range(C - 4, C + 5): e.put(x, 11, 52, AIRAIN)
    for x in range(C - 2, C + 3): e.put(x, 12, 52, AIRAIN)
    e.put(C, 13, 52, CISELE); e.put(C, 14, 52, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    e.put(C, 9, 49, "airain:dedication_plaque"); e.put(C, 10, 49, CISELE)
    suspension(e, C, 9, 52)
    # avenue : réverbères et bannières en alternance tous les 4 blocs, bancs entre deux
    for i, z in enumerate(range(8, 48, 4)):
        for x in (C - 6, C + 6):
            if i % 2 == 0: lampadaire(e, x, z, axe="z")
            else:
                for y in range(2, 6): e.put(x, y, z, "airain:white_marble_pillar[axis=y,negative_end=%s,positive_end=%s]" % (str(y == 2).lower(), str(y == 5).lower()))
                e.put(x, 6, z, CISELE)
                e.put(x + (1 if x > C else -1), 4, z, "airain:foundation_wall_banner[facing=%s]" % ("east" if x > C else "west"))
                e.put(x - (1 if x > C else -1), 4, z, "airain:foundation_wall_banner[facing=%s]" % ("west" if x > C else "east"))
    # bassins (de part et d'autre de l'avenue) avec fontaine d'airain au milieu
    for (bx0, bx1) in ((1, C - 7), (C + 7, LX - 2)):
        bassin(e, bx0, 22, bx1, 36)
        fontaine(e, (bx0 + bx1) // 2, 1, 29)
        for z in (22, 36):
            for x in (bx0, bx1): lampadaire(e, x, z - 2 if z == 22 else z + 2, axe="x")
    # bancs sur l'avenue, face à face
    for z in (15, 41):
        banc(e, C - 4, z, 3, "east"); banc(e, C + 4, z + 2, 3, "west")
    # jardins latéraux : massifs et arbres taillés
    for z0 in (5, 40):
        parterre(e, 1, z0, C - 7, z0 + 6, z0); parterre(e, C + 7, z0, LX - 2, z0 + 6, z0 + 2)
    for z in (18, 46):
        arbre(e, 3, z); arbre(e, LX - 4, z)
    # place des trophées (z 0..12) : dallage rond, socles en couronne autour du grand étendard
    cz = 6
    for x in range(LX):
        for z in range(0, 14):
            d = math.hypot(x - C, z - cz)
            if d <= 8.5: e.put(x, 1, z, NOIR if d > 7.5 else (DALLE if int(d) % 2 else CHEVRON))
    for ang in range(0, 360, 45):
        r = math.radians(ang)
        x, z = C + round(math.cos(r) * 5), cz + round(math.sin(r) * 5)
        e.put(x, 2, z, "airain:trophy_pedestal")
    for ang in range(22, 360, 45):
        r = math.radians(ang + 0.5)
        lampadaire(e, C + round(math.cos(r) * 8), cz + round(math.sin(r) * 8), axe="x")
    e.box(C - 1, 1, cz - 1, C + 1, 1, cz + 1, CISELE)
    e.put(C, 2, cz, "airain:great_standard[facing=south,partie=0,sommet=false,consacre=0]")
    for k in range(1, 7):
        e.put(C, 2 + k, cz, "airain:great_standard[facing=south,partie=%d,sommet=%s,consacre=0]" % (k, str(k == 6).lower()))
    e.put(C, 2, cz + 2, "airain:dedication_plaque")
    e.ecrire()


# =====================================================================================================================
# JARDIN D'HIVER (33 × 33) : serre à dôme de verre et d'airain, bassin et fontaine au centre, allées en croix,
# massifs, fougères et azalées, bancs et suspensions.
# =====================================================================================================================
def jardin_hiver():
    N, C, R = 33, 16, 15
    e = Ensemble("jardin_hiver", N, 22, N)
    e.sol(0, 0, N - 1, N - 1, CHEVRON)
    # base : soubassement de marbre noir (2 de haut) sur le cercle, dôme de verre au-dessus, nervures d'airain
    for x in range(N):
        for z in range(N):
            d = math.hypot(x - C, z - C)
            if d > R + 0.5: e.put(x, 1, z, PETITES); continue
            if d > R - 0.5:
                e.put(x, 1, z, NOIR); e.put(x, 2, z, NOIR); e.put(x, 3, z, CISELE)
            elif d <= R - 0.5 and abs(x - C) > 2 and abs(z - C) > 2: e.put(x, 1, z, GAZON)
    for x in range(N):
        for z in range(N):
            for y in range(4, 22):
                # coque : case dans le dôme dont une voisine est dehors (pas de trous près du sommet)
                dedans = lambda x, y, z: math.sqrt((x - C) ** 2 + (z - C) ** 2 + ((y - 4) * 1.15) ** 2) <= R + 0.5
                if dedans(x, y, z) and not all(dedans(x + a, y + b, z + c) for a, b, c in
                                               ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, 0, 1), (0, 0, -1))):
                    a = math.degrees(math.atan2(z - C, x - C)) % 45
                    nervure = a < 4 or a > 41 or (y - 4) % 5 == 0
                    e.put(x, y, z, "airain:airain_block" if nervure else "minecraft:glass")
    e.put(C, 4 + int(R / 1.15) + 1, C, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    # entrées sur les quatre faces
    for (dx, dz, f) in ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north")):
        for t in range(R - 1, R + 2):
            for w in (-1, 0, 1):
                x, z = C + dx * t + dz * w, C + dz * t + dx * w
                e.put(x, 1, z, DALLE)
                for y in range(2, 6): e.put(x, y, z, AIR)
        for w in (-2, 2):
            x, z = C + dx * R + dz * w, C + dz * R + dx * w
            for y in range(2, 6): e.put(x, y, z, "airain:airain_pillar[axis=y]")
        for w in (-1, 0, 1): e.put(C + dx * R + dz * w, 6, C + dz * R + dx * w, CISELE)
    # allées en croix
    for a in range(1, N - 1):
        for w in (-2, -1, 0, 1, 2):
            if math.hypot(a - C, w) <= R - 0.5:
                e.put(C + w, 1, a, NOIR if abs(w) == 2 else DALLE); e.put(a, 1, C + w, NOIR if abs(w) == 2 else DALLE)
    # bassin rond et fontaine au centre
    for x in range(C - 5, C + 6):
        for z in range(C - 5, C + 6):
            d = math.hypot(x - C, z - C)
            if d <= 3.6: e.put(x, 1, z, EAU)
            elif d <= 4.6:
                e.put(x, 1, z, BLANC); e.put(x, 2, z, "airain:polished_white_marble_slab[type=bottom,waterlogged=false]")
    e.box(C - 1, 1, C - 1, C + 1, 1, C + 1, BRIQUE_B)
    fontaine(e, C, 2, C)
    for x in range(C - 4, C + 5):
        for z in range(C - 4, C + 5):
            if math.hypot(x - C, z - C) <= 1.6 and e.get(x, 1, z) == EAU: e.put(x, 1, z, BRIQUE_B)
    # plantes : massifs, fougères, azalées, buis taillés, petits arbres
    VERT = ["minecraft:fern", "minecraft:azalea", "minecraft:flowering_azalea", "minecraft:large_fern[half=lower]",
            "minecraft:lily_of_the_valley", "minecraft:blue_orchid", "minecraft:allium"]
    for x in range(N):
        for z in range(N):
            if e.get(x, 1, z) != GAZON: continue
            d = math.hypot(x - C, z - C)
            if d > R - 2.5:
                e.put(x, 2, z, "minecraft:flowering_azalea_leaves[persistent=true,distance=1,waterlogged=false]")
            elif (x * 7 + z * 3) % 5 == 0:
                s = VERT[(x + 2 * z) % len(VERT)]
                e.put(x, 2, z, s)
                if s.startswith("minecraft:large_fern"): e.put(x, 3, z, "minecraft:large_fern[half=upper]")
    for (x, z) in ((C - 8, C - 8), (C + 8, C - 8), (C - 8, C + 8), (C + 8, C + 8)):
        arbre(e, x, z, tronc=4, r=2, feuille="minecraft:flowering_azalea_leaves")
    # bancs face au bassin, au bout de chaque allée intérieure
    banc(e, C + 2, C - 7, 5, "south"); banc(e, C - 2, C + 7, 5, "north")
    banc(e, C - 7, C - 2, 5, "east"); banc(e, C + 7, C + 2, 5, "west")
    for (x, z) in ((C - 5, C - 5), (C + 5, C - 5), (C - 5, C + 5), (C + 5, C + 5)):
        e.put(x, 1, z, BLANC); lampadaire(e, x, z, axe="x")
    # suspensions sous les nervures du dôme
    for (x, z) in ((C, C - 9), (C, C + 9), (C - 9, C), (C + 9, C)):
        for y in range(21, 3, -1):
            if e.get(x, y, z) not in (AIR, None):
                for k in range(1, 4): e.put(x, y - k, z, "airain:airain_chain[axis=y]")
                suspension(e, x, y - 4, z); break
    e.ecrire()


if __name__ == "__main__":
    place_imperiale()
    gare_imperiale()
    esplanade_fondation()
    jardin_hiver()
