# Maquettes de la gare de triage en usine (8 déc. 2026), sans code du mod : trois silhouettes autour du même procédé.
#   A  la rotonde (halle en croissant, une baie par quai, poste d'aiguillage en tour au pivot du faisceau)
#   B  le portique (grand portique de signaux en treillis au-dessus du faisceau, cabine suspendue, quais couverts)
#   C  la butte (voie d'arrivée montée sur une butte maçonnée, tour de contrôle élancée, faisceau qui descend vers les quais)
# Procédé commun : voie d'arrivée -> gare d'arrivée Create (le train s'y arrête) -> le cœur lit son chargement, affiche le départ
#   sur le tableau à palettes (vrai tableau d'affichage Create, entraîné par un arbre) et l'envoie par le faisceau au quai de sa cargaison
#   (gares Create « Minerai », « Bois », « Pierre », « Vivres », « Divers ») ; au quai, une interface de stockage Create
#   vide le wagon dans les tonneaux du quai (stockage local), puis le train reprend son horaire.
# Vérifiés (proposition) : le cœur et le tableau collé au cœur. Voies, gares, signaux et trains : à poser à la main (absents du .nbt à imprimer).
# usage : python3 gare.py <dossier de sortie> [abc]
import sys, os, math
ICI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(ICI, '..', 'lot41')); sys.path.insert(0, os.path.join(ICI, '..', 'lot42')); sys.path.insert(0, ICI)
from commun import *
from pieces import VOID, Piece
import raffinerie as R
from raffinerie import tonneau, arbre, CATWALK, sol, vide

SORTIE = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gare"
R.SORTIE = SORTIE
TRACK = "create:track[has_be=false,shape=%s,turn=false,waterlogged=false]"
BALLAST = "minecraft:gravel"
GRASS = "minecraft:grass_block[snowy=false]"
QUAIS = ("Minerai", "Bois", "Pierre", "Vivres", "Divers")
CARGO = {"Minerai": "minecraft:coal_block", "Bois": "minecraft:spruce_log[axis=x]", "Pierre": "minecraft:cobblestone",
         "Vivres": "minecraft:hay_block[axis=x]", "Divers": "minecraft:barrel[facing=up,open=false]"}

def a_poser(m, x, y, z, s):
    """Bloc posé à la main en jeu (voie, gare, signal, train) : dans les images, absent du .nbt à imprimer."""
    m.put(x, y, z, s); m.tapis.append((x + m.dx, y, z))

def rail(m, x, y, z, shape="xo", large=1):
    for dz in range(-large, large + 1):
        for dx in range(-large, large + 1):
            if shape in ("xo",) and dx: continue
            if shape in ("zo",) and dz: continue
            v = m.get(x + dx, y - 1, z + dz)
            if v in (GRASS, None) or (v or "").startswith("minecraft:grass"): m.put(x + dx, y - 1, z + dz, BALLAST)
    a_poser(m, x, y, z, TRACK % shape)

def ligne(m, pts, y, large=1):
    """Voie le long d'une ligne brisée (x, z) ou (x, y, z) ; pentes rendues en marches d'un bloc."""
    pts = [(p[0], y, p[1]) if len(p) == 2 else p for p in pts]
    for (x0, y0, z0), (x1, y1, z1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(z1 - z0), 1)
        dx, dz = x1 - x0, z1 - z0
        shape = "xo" if abs(dz) < 0.45 * abs(dx) else ("zo" if abs(dx) < 0.45 * abs(dz) else ("pd" if dx * dz > 0 else "nd"))
        for i in range(n + 1):
            x = round(x0 + dx * i / n); z = round(z0 + dz * i / n); yy = round(y0 + (y1 - y0) * i / n)
            rail(m, x, yy, z, shape, large)

def wagon(m, x, y, z, cargo, long=5):
    """Wagon plat de 3 de large le long de x, de x à x+long-1, voie au niveau y."""
    for dx in (1, long - 2): a_poser(m, x + dx, y + 1, z, "create:small_bogey[axis=x,waterlogged=false]")
    for dx in range(long):
        for dz in (-1, 0, 1): a_poser(m, x + dx, y + 2, z + dz, "minecraft:spruce_slab[type=top,waterlogged=false]" if dz else "create:railway_casing")
    for dx in range(1, long - 1):
        for dz in (-1, 0, 1): a_poser(m, x + dx, y + 3, z + dz, cargo)
    for dz in (-1, 1): a_poser(m, x, y + 3, z + dz, "minecraft:spruce_fence"); a_poser(m, x + long - 1, y + 3, z + dz, "minecraft:spruce_fence")

def loco(m, x, y, z, vers=1):
    """Locomotive de 6 le long de x (cabine à l'arrière si vers=1, tournée vers l'est)."""
    for dx in (1, 4): a_poser(m, x + dx, y + 1, z, "create:small_bogey[axis=x,waterlogged=false]")
    for dx in range(6):
        for dz in (-1, 0, 1):
            a_poser(m, x + dx, y + 2, z + dz, "create:railway_casing")
            cab = (dx <= 1) if vers == 1 else (dx >= 4)
            a_poser(m, x + dx, y + 3, z + dz, ("create:framed_glass" if dz else "create:controls[facing=east,virtual=false]") if cab else "airain:riveted_airain")
            if cab: a_poser(m, x + dx, y + 4, z + dz, "airain:cut_airain_slab[type=bottom,waterlogged=false]")
    ch = x + (4 if vers == 1 else 1)
    a_poser(m, ch, y + 4, z, "airain:airain_pipe"); a_poser(m, ch, y + 5, z, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")

def train(m, x, y, z, cargo, n=2):
    loco(m, x, y, z)
    for i in range(n): wagon(m, x - 5 * (i + 1), y, z, cargo)

def tableau(m, x, y, z, face, larg=4, coeur_derriere=True):
    """Le poste vérifié : tableau des départs à palettes (vrai tableau d'affichage Create, larg x 2) et le cœur collé derrière son milieu.
    Le tableau court le long de x (face north/south) ou de z (face east/west). Arbre d'entraînement derrière, à côté du cœur."""
    ax = face in ("north", "south")
    dd = {"north": (0, 1), "south": (0, -1), "east": (-1, 0), "west": (1, 0)}[face]
    for i in range(larg):
        for dy in (0, 1):
            px, pz = (x + i, z) if ax else (x, z + i)
            m.put(px, y + dy, pz, "create:display_board[facing=%s,waterlogged=false]" % face, True)
    mx, mz = (x + larg // 2, z) if ax else (x, z + larg // 2)
    m.put(mx + dd[0], y, mz + dd[1], "airain:marshalling_yard_core[facing=%s]" % face, True)
    sx, sz = (x + larg // 2 - 1, z) if ax else (x, z + larg // 2 - 1)
    m.put(sx + dd[0], y + 1, sz + dd[1], arbre("z" if ax else "x"))
    return (mx + dd[0], y, mz + dd[1])

def gare(m, x, y, z, face):
    """Bloc de gare Create, collé à la voie (posé à la main)."""
    a_poser(m, x, y, z, "create:track_station[assembling=false,facing=%s]" % face)

def signal(m, x, y, z):
    a_poser(m, x, y, z, "create:track_signal[power=false,type=entry_signal]")

def quai(m, xs, y, zr, cote, nom, cargo=None, prof=2):
    """Stockage du quai : rangée de tonneaux (deux de haut) le long de la voie (z = zr), côté `cote` (-1 nord, +1 sud),
    interfaces de stockage Create collées à la voie, entonnoirs vers les tonneaux. xs = abscisses du quai."""
    zi = zr + cote * 2; zt = zr + cote * 3
    for x in xs:
        m.put(x, y - 1, zr + cote, "minecraft:smooth_stone"); m.put(x, y - 1, zi, "minecraft:smooth_stone")
        for k in range(prof):
            for dy in (0, 1): m.put(x, y + dy, zt + cote * k, tonneau("north" if cote > 0 else "south"))
    for x in xs[1::3]:
        m.put(x, y, zr + cote, "create:portable_storage_interface[facing=%s,waterlogged=false]" % ("north" if cote > 0 else "south"))
        m.put(x, y, zi, "create:andesite_funnel[extracting=false,facing=%s,powered=false]" % ("south" if cote > 0 else "north"))
    m.put(xs[0], y + 2, zt, "airain:airain_sign_plate[facing=%s]" % ("north" if cote > 0 else "south"))
    if cargo is None: cargo = CARGO[nom]
    return cargo

def heurtoir(m, x, y, z, vers="east"):
    m.put(x, y, z, "airain:fire_brick_wall"); m.put(x, y + 1, z, "airain:yellow_hazard_stripes") if False else m.put(x, y + 1, z, "minecraft:red_concrete")
    m.put(x, y + 2, z, "minecraft:redstone_lamp[lit=true]")

def lampadaire(m, x, y, z, h=4):
    for k in range(h): m.put(x, y + k, z, "airain:airain_lamppost[bottom=%s,top=%s,double=false]" % (str(k == 0).lower(), str(k == h - 1).lower()))
    m.put(x, y + h, z, "airain:airain_lantern")

def treillis(m, x, y0, y1, z, axe="y"):
    for y in range(y0, y1 + 1): m.put(x, y, z, "airain:airain_lattice_girder[alt=%s,axis=%s]" % (str(y % 2 == 0).lower(), axe))

# =====================================================================================================================
def maquette_a():
    """A. La rotonde : halle en croissant (rayons 22 à 38) ouverte sur le pivot du faisceau ; une baie par quai,
    porte cintrée, cheminées d'évacuation ; tour du poste d'aiguillage au pivot, tableau des départs face à la voie d'arrivée."""
    SX, SY, SZ = 62, 30, 72
    m = Maquette("gare_a", SX, SY, SZ); sol(m, SX, SZ)
    PX, PZ, R0, R1, AMAX = 16, 36, 22, 38, 62
    ANG = (-50, -25, 0, 25, 50)
    def polaire(x, z): return math.hypot(x - PX, z - PZ), math.degrees(math.atan2(z - PZ, x - PX))
    # la halle : dalle, murs, piliers, toit à lanterneau circulaire
    H = 10
    for x in range(PX, SX):
        for z in range(SZ):
            r, a = polaire(x, z)
            if not (R0 - 0.5 <= r <= R1 + 0.5 and abs(a) <= AMAX + 1): continue
            m.put(x, 0, z, "minecraft:polished_andesite")
            exterieur = r >= R1 - 0.5; interieur = r <= R0 + 0.5; bout = abs(a) >= AMAX - 0.6
            if exterieur or bout:
                for y in range(1, H + 1): m.put(x, y, z, "minecraft:bricks" if y > 2 else "minecraft:polished_blackstone_bricks")
                if exterieur and 4 <= 1 + 0 and False: pass
            elif interieur:
                for y in range(1, H + 1): m.put(x, y, z, "minecraft:bricks" if y > 2 else "minecraft:polished_blackstone_bricks")
            # toit : plat à 11, lanterneau vitré en anneau entre r 28 et 31 (monte à 14)
            m.put(x, H + 1, z, "airain:slate_shingles")
            if 28 <= r <= 31:
                for y in (H + 1, H + 2, H + 3): m.put(x, y, z, "airain:white_square_leaded_glass" if r in (28, 31) or round(r) in (28, 31) else AIR)
                m.put(x, H + 4, z, "airain:slate_shingle_slab[type=bottom,waterlogged=false]")
            elif r < 28: m.put(x, H + 1, z, "airain:slate_shingle_slab[type=top,waterlogged=false]")
            if exterieur and 4 <= 0: pass
    # fenêtres hautes sur le mur extérieur, chaînage d'airain
    for x in range(PX, SX):
        for z in range(SZ):
            r, a = polaire(x, z)
            if R1 - 0.5 <= r <= R1 + 0.5 and abs(a) < AMAX - 1:
                m.put(x, H, z, "airain:riveted_airain")
                if round(a) % 6 in (1, 2, 3):
                    for y in (5, 6, 7, 8): m.put(x, y, z, "airain:yellow_square_leaded_glass")
    # chaque baie : porte cintrée sur le mur intérieur, voie, heurtoir, quai et tonneaux, cheminée
    for i, (ang, nom) in enumerate(zip(ANG, QUAIS)):
        c, s = math.cos(math.radians(ang)), math.sin(math.radians(ang))
        for t in range(-3, 4):                                         # baie de porte de 7, cintrée
            for rr in (R0 - 0.5, R0, R0 + 0.5):
                x = round(PX + rr * c - t * s); z = round(PZ + rr * s + t * c)
                for y in range(1, 9 - (1 if abs(t) == 3 else 0) - (1 if abs(t) >= 2 else 0)): m.put(x, y, z, AIR)
                m.put(x, 9 - (1 if abs(t) == 3 else 0) - (1 if abs(t) >= 2 else 0), z, "airain:riveted_airain")
        for t in (-4, 4):
            for y in range(1, H + 1):
                x = round(PX + R0 * c - t * s); z = round(PZ + R0 * s + t * c); m.put(x, y, z, "minecraft:stone_bricks")
        bout = R1 - 3
        pts = [(PX + 2 * c, PZ + 2 * s), (PX + bout * c, PZ + bout * s)]
        ligne(m, [(round(p[0]), round(p[1])) for p in pts], 1)
        hx, hz = round(PX + (bout + 1) * c), round(PZ + (bout + 1) * s)
        heurtoir(m, hx, 1, hz)
        # quai : tonneaux sur deux rangs de chaque côté au fond de la baie, interfaces collées à la voie
        for rr in range(R0 + 5, bout):
            for t in (-2, 2):
                x = round(PX + rr * c - t * s); z = round(PZ + rr * s + t * c)
                if rr % 4 == 1: m.put(x, 1, z, "create:portable_storage_interface[facing=%s,waterlogged=false]" % ("south" if t < 0 else "north"))
                else: m.put(x, 0, z, "minecraft:smooth_stone")
            for t in (-3, -4, 3, 4):
                x = round(PX + rr * c - t * s); z = round(PZ + rr * s + t * c)
                if vide(m.get(x, 1, z)) or m.get(x, 1, z) == "minecraft:polished_andesite":
                    m.put(x, 1, z, tonneau("up")); m.put(x, 2, z, tonneau("up"))
        gx, gz = round(PX + (R0 + 3) * c - 2 * s), round(PZ + (R0 + 3) * s + 2 * c); gare(m, gx, 1, gz, "east")
        m.put(round(PX + (R0 + 1) * c - 3 * s), 4, round(PZ + (R0 + 1) * s + 3 * c), "airain:airain_sign_plate[facing=west]")
        # cheminée d'évacuation au-dessus du fond de la voie
        cx, cz = round(PX + 34 * c), round(PZ + 34 * s)
        for y in range(H + 1, H + 7): m.put(cx, y, cz, "airain:airain_pipe" if y < H + 6 else "airain:riveted_airain")
        m.put(cx, H + 7, cz, "minecraft:campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)): m.put(cx + dx, H + 6, cz + dz, "airain:cut_airain_slab[type=bottom,waterlogged=false]")
        for k in range(1, 4): m.put(round(PX + (R0 + 4 * k) * c), H - 1, round(PZ + (R0 + 4 * k) * s), "airain:airain_pendant_lamp")
    # nervures du toit entre les baies
    for ang in (-62, -37.5, -12.5, 12.5, 37.5, 62):
        c, s = math.cos(math.radians(ang)), math.sin(math.radians(ang))
        for rr in range(R0, R1 + 1):
            x, z = round(PX + rr * c), round(PZ + rr * s)
            m.put(x, H + 2 if not 28 <= rr <= 31 else H + 4, z, "airain:cut_airain")
            if 28 <= rr <= 31:
                for y in (H + 1, H + 2, H + 3): m.put(x, y, z, "airain:riveted_airain")
    # le pivot : plaque d'airain, voie d'arrivée depuis l'ouest
    for x in range(PX - 5, PX + 6):
        for z in range(PZ - 5, PZ + 6):
            d = math.hypot(x - PX, z - PZ)
            if d <= 4.5: m.put(x, 0, z, "airain:riveted_airain" if d > 3.5 else "airain:cut_airain")
    ligne(m, [(0, PZ), (PX + 2, PZ)], 1)
    # cour : ballast entre les voies, lampadaires
    for x in range(PX, PX + R0):
        for z in range(SZ):
            r, a = polaire(x, z)
            if 5 < r < R0 - 0.5 and abs(a) <= AMAX and m.get(x, 0, z) == GRASS: m.put(x, 0, z, "minecraft:coarse_dirt")
    for ang in (-37.5, -12.5, 12.5, 37.5):
        c, s = math.cos(math.radians(ang)), math.sin(math.radians(ang)); lampadaire(m, round(PX + 14 * c), 1, round(PZ + 14 * s), 5)
    # la tour du poste d'aiguillage, au nord-ouest du pivot : brique, cabine vitrée en encorbellement, horloge
    TX0, TX1, TZ0, TZ1 = 3, 9, 24, 30
    m.box(TX0, 0, TZ0, TX1, 0, TZ1, "minecraft:polished_blackstone_bricks")
    for x in range(TX0, TX1 + 1):
        for z in range(TZ0, TZ1 + 1):
            if x in (TX0, TX1) or z in (TZ0, TZ1):
                for y in range(1, 15): m.put(x, y, z, "minecraft:bricks" if (x + z) % 7 else "minecraft:bricks")
            else:
                for y in range(1, 15): m.put(x, y, z, AIR)
    for (x, z) in ((TX0, TZ0), (TX1, TZ0), (TX0, TZ1), (TX1, TZ1)):
        for y in range(1, 15): m.put(x, y, z, "minecraft:stone_bricks")
    for y in (5, 10): m.box(TX0, y, TZ0, TX1, y, TZ1, "airain:riveted_airain"); m.box(TX0 + 1, y, TZ0 + 1, TX1 - 1, y, TZ1 - 1, "minecraft:spruce_planks")
    for y in (7, 8, 12, 13):
        for x in range(TX0 + 2, TX1 - 1): m.put(x, y, TZ0, "airain:yellow_square_leaded_glass"); m.put(x, y, TZ1, "airain:yellow_square_leaded_glass")
    # cabine : 9 x 9 en encorbellement, grandes vitres, toit en pavillon
    CX0, CX1, CZ0, CZ1 = TX0 - 1, TX1 + 1, TZ0 - 1, TZ1 + 1
    m.box(CX0, 15, CZ0, CX1, 15, CZ1, "airain:cut_airain")
    for x in range(CX0, CX1 + 1):
        for z in range(CZ0, CZ1 + 1):
            if x in (CX0, CX1) or z in (CZ0, CZ1):
                m.put(x, 16, z, "airain:slate_bricks")
                for y in (17, 18): m.put(x, y, z, "airain:white_square_leaded_glass")
                m.put(x, 19, z, "airain:riveted_airain")
            else:
                for y in range(16, 20): m.put(x, y, z, AIR)
    for (x, z) in ((CX0, CZ0), (CX1, CZ0), (CX0, CZ1), (CX1, CZ1)):
        for y in range(16, 20): m.put(x, y, z, "airain:airain_pillar[axis=y,negative_end=false,positive_end=false]")
        m.put(x, 14, z, "airain:airain_knee_brace[facing=%s]" % ("north" if z == CZ0 else "south"))
    for k in range(5):
        for x in range(CX0 - 1 + k, CX1 + 2 - k):
            for z in range(CZ0 - 1 + k, CZ1 + 2 - k):
                if x in (CX0 - 1 + k, CX1 + 1 - k) or z in (CZ0 - 1 + k, CZ1 + 1 - k): m.put(x, 20 + k, z, "airain:slate_shingles")
    m.put(TX0 + 3, 25, TZ0 + 3, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    m.put(TX0 + 3, 17, CZ1, "airain:station_clock[facing=south]")
    m.put(TX0 + 3, 16, TZ0 + 3, "airain:control_desk[facing=south]") if False else m.put(TX0 + 3, 16, TZ0 + 4, "airain:imperial_desk[facing=south,part=single]")
    # le poste vérifié : tableau des départs dans la face sud de la tour, face à la voie d'arrivée ; cœur derrière
    coeur = tableau(m, TX0 + 1, 2, TZ1 + 1, "south")
    for y in (2, 3): m.put(TX0 + 1, y, TZ1, AIR) if False else None
    m.put(TX0 + 2, 3, TZ1, arbre("x")); m.put(TX0 + 1, 3, TZ1, "create:andesite_encased_shaft[axis=x]")
    m.put(TX1, 1, TZ0 + 3, AIR); m.put(TX1, 2, TZ0 + 3, AIR)                                   # porte est
    for y in range(1, 15): m.put(TX0 + 1, y, TZ0 + 1, "minecraft:ladder[facing=south,waterlogged=false]")
    # gare d'arrivée sur la voie, signaux, train qui arrive et train à quai
    gare(m, 12, 1, PZ - 2, "east") ; m.put(12, 0, PZ - 2, "minecraft:smooth_stone")
    for (x, z) in ((11, PZ - 1),): signal(m, x, 1, PZ + 2)
    train(m, 10, 1, PZ, CARGO["Minerai"], 1)
    c, s = math.cos(math.radians(-25)), math.sin(math.radians(-25))
    def garder(x, y, z, s_): return y <= 1 or (z <= PZ and y <= H) or (x <= 12 and z <= TZ1 + 1 and y < 15 and z < TZ0 + 4)
    R.rendus(m, "gare_a", garder, "A. La rotonde",
             ("Vue d'ensemble : la halle en croissant, une baie par quai", "Côté cour : portes des baies, tour du poste", "Coupe : tour du poste, pivot, quais et tonneaux"),
             notes_coupe=((coeur[0], 3, coeur[2], "cœur + tableau des départs"), (12, 2, PZ - 2, "gare d'arrivée"),
                          (round(PX + 30 * math.cos(math.radians(-50))) - 3, 3, round(PZ + 30 * math.sin(math.radians(-50))), "quai : tonneaux")))
    if "--mod" in sys.argv: R.fichiers_mod(m, "marshalling_yard", "airain_plan_marshalling_yard", "gare_usine")
    return m

# =====================================================================================================================
def maquette_b():
    """B. Le portique : faisceau de cinq voies sous un grand portique de signaux en treillis (24 de haut, 36 de portée),
    cabine du chef de gare suspendue au milieu, tableau des départs face aux trains qui arrivent ; quais couverts en parapluie."""
    SX, SY, SZ = 76, 34, 46
    m = Maquette("gare_b", SX, SY, SZ); sol(m, SX, SZ)
    ZM = 23; ZS = (11, 17, 23, 29, 35)
    # faisceau : voie d'arrivée, branchements en diagonale, voies parallèles jusqu'aux heurtoirs
    ligne(m, [(0, ZM), (16, ZM)], 1)
    for z in ZS:
        if z == ZM: ligne(m, [(16, ZM), (70, ZM)], 1)
        else:
            d = abs(z - ZM); sgn = 1 if z > ZM else -1
            ligne(m, [(16, ZM), (16 + d, z)], 1); ligne(m, [(16 + d, z), (70, z)], 1)
        heurtoir(m, 71, 1, z)
    gare(m, 10, 1, ZM - 2, "east"); signal(m, 14, 1, ZM + 2)
    for z in ZS: signal(m, 30, 1, z + 2) if z != ZS[-1] else signal(m, 30, 1, z - 2)
    # le portique : deux pylônes en treillis (4 x 4) sur socles de pierre, poutre en treillis à 20-24, cabine suspendue
    PX0, PX1 = 33, 36
    for (z0, z1) in ((2, 5), (41, 44)):
        m.box(PX0 - 1, 0, z0 - 1, PX1 + 1, 2, z1 + 1, "minecraft:stone_bricks"); m.box(PX0 - 1, 2, z0 - 1, PX1 + 1, 2, z1 + 1, "minecraft:polished_blackstone_bricks")
        m.box(PX0 - 1, 3, z0 - 1, PX1 + 1, 3, z1 + 1, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]") if False else None
        for (x, z) in ((PX0, z0), (PX1, z0), (PX0, z1), (PX1, z1)): treillis(m, x, 3, 24, z)
        for y in range(4, 24, 4):
            for x in range(PX0, PX1 + 1):
                for z in (z0, z1): m.put(x, y, z, "airain:airain_beam[axis=x,turned=false]") if x not in (PX0, PX1) else None
            for z in range(z0 + 1, z1):
                for x in (PX0, PX1): m.put(x, y, z, "airain:airain_beam[axis=z,turned=false]")
        for y in range(3, 20): m.put(PX0 + 1, y, z0 + 1 if z0 < 10 else z1 - 1, "airain:airain_ladder[facing=east]")
    # poutre : membrures hautes et basses, montants en treillis
    for z in range(2, 45):
        for x in (PX0, PX1):
            m.put(x, 20, z, "create:industrial_iron_block"); m.put(x, 25, z, "create:industrial_iron_block")
            if z % 3 == 0:
                for y in range(21, 25): m.put(x, y, z, "airain:airain_lattice_girder[alt=false,axis=y]")
            else:
                yy = 21 + (z % 3) * 2 - 1
                m.put(x, min(yy, 24), z, "airain:airain_lattice_girder[alt=true,axis=z]")
        for x in range(PX0 + 1, PX1): m.put(x, 20, z, CATWALK); m.put(x, 25, z, "airain:airain_grate")
    m.box(PX0, 26, 2, PX1, 26, 5, "airain:riveted_airain"); m.box(PX0, 26, 41, PX1, 26, 44, "airain:riveted_airain")
    # fronton central au-dessus de la poutre : horloge des deux côtés, drapeau
    m.box(PX0, 26, 19, PX1, 30, 27, "airain:riveted_airain"); m.box(PX0 + 1, 27, 20, PX1 - 1, 29, 26, "airain:cut_airain")
    for z in range(20, 27):
        h = 31 + (3 - abs(z - 23)) // 1 if abs(z - 23) <= 3 else 30
        for y in range(31, h): m.put(PX0, y, z, "airain:riveted_airain"); m.put(PX1, y, z, "airain:riveted_airain")
        for y in range(31, h): m.put(PX0 + 1, y, z, "airain:cut_airain"); m.put(PX0 + 2, y, z, "airain:cut_airain")
    m.put(PX0 - 1, 28, 23, "airain:station_clock[facing=west]"); m.put(PX1 + 1, 28, 23, "airain:station_clock[facing=east]")
    for y in range(34, 38): m.put(PX0 + 1, y, 23, "airain:airain_pillar[axis=y,negative_end=false,positive_end=false]")
    m.put(PX0 + 1, 37, 24, "minecraft:red_wool"); m.put(PX0 + 1, 36, 24, "minecraft:red_wool"); m.put(PX0 + 1, 37, 25, "minecraft:red_wool")
    # feux suspendus au-dessus de chaque voie
    for z in ZS:
        m.put(PX0 - 1, 19, z, "airain:airain_chain"); m.put(PX0 - 1, 18, z, "airain:indicator_light[facing=west]") if False else m.put(PX0 - 1, 18, z, "minecraft:redstone_lamp[lit=true]")
    # cabine suspendue (x 31-38, z 19-27, y 13-19) sous la poutre
    CX0, CX1, CZ0, CZ1 = PX0 - 2, PX1 + 2, 19, 27
    m.box(CX0, 13, CZ0, CX1, 13, CZ1, "airain:cut_airain")
    for x in range(CX0, CX1 + 1):
        for z in range(CZ0, CZ1 + 1):
            if x in (CX0, CX1) or z in (CZ0, CZ1):
                m.put(x, 14, z, "airain:slate_bricks")
                for y in (15, 16, 17): m.put(x, y, z, "airain:white_square_leaded_glass")
                m.put(x, 18, z, "airain:riveted_airain")
            else:
                for y in range(14, 19): m.put(x, y, z, AIR)
            m.put(x, 19, z, "airain:slate_shingle_slab[type=bottom,waterlogged=false]")
    for (x, z) in ((CX0, CZ0), (CX1, CZ0), (CX0, CZ1), (CX1, CZ1)):
        for y in range(12, 20): m.put(x, y, z, "airain:airain_hanger") if y < 13 else m.put(x, y, z, "airain:airain_pillar[axis=y,negative_end=false,positive_end=false]")
    for x in range(CX0 + 1, CX1): m.put(x, 12, CZ0 + 4, "airain:cut_airain_slab[type=top,waterlogged=false]")
    # le poste vérifié : tableau dans la face ouest de la cabine, face aux trains qui arrivent ; cœur derrière
    coeur = tableau(m, CX0 - 1, 15, 21, "west")
    m.put(CX0, 15, 23, AIR) if False else None
    m.put(CX0 + 2, 14, 23, "airain:imperial_desk[facing=west,part=single]"); m.put(CX0 + 3, 14, 23, "airain:imperial_chair[facing=west]")
    m.put(CX1 - 1, 14, 25, "minecraft:lectern[facing=west,has_book=false,powered=false]")
    m.put(CX0 + 3, 18, 23, "airain:airain_pendant_lamp")
    # quais couverts en parapluie entre les voies (x 42 à 68), tonneaux par quai
    for i, (z, nom) in enumerate(zip(ZS, QUAIS)):
        cote = -1 if i < 2 else 1
        zq = z + 3 * cote if i != 2 else z + 3
        cargo = quai(m, [x for x in range(44, 66) if (x - 44) % 7 != 6], 1, z, cote, nom, prof=1)
        gare(m, 42, 1, z + cote, "east") if vide(m.get(42, 1, z + cote)) or True else None
    for zc in (14, 20, 26, 32):
        for x in range(44, 67):
            m.put(x, 7, zc, "airain:cut_airain")
            for dz in (-2, -1, 1, 2): m.put(x, 7 if abs(dz) == 1 else 6, zc + dz, "airain:slate_shingle_slab[type=%s,waterlogged=false]" % ("bottom" if abs(dz) == 1 else "top"))
        for x in range(45, 67, 6):
            for y in range(1, 7): m.put(x, y, zc, "airain:airain_pillar[axis=y,negative_end=false,positive_end=false]") if vide(m.get(x, y, zc)) or True else None
            m.put(x, 6, zc - 1, "airain:airain_knee_brace[facing=south]"); m.put(x, 6, zc + 1, "airain:airain_knee_brace[facing=north]")
            m.put(x + 3, 6, zc, "airain:airain_pendant_lamp")
    # trains : un qui passe le portique, un à quai
    train(m, 24, 1, ZM, CARGO["Minerai"], 2)
    loco(m, 58, 1, ZS[1]); wagon(m, 53, 1, ZS[1], CARGO["Bois"]); wagon(m, 48, 1, ZS[1], CARGO["Bois"])
    lampadaire(m, 8, 1, ZM + 4, 5); lampadaire(m, 8, 1, ZM - 4, 5)
    def garder(x, y, z, s_): return y <= 1 or not (z > 23 and y >= 2) or (x > 40 and y < 6 and z > 23)
    R.rendus(m, "gare_b", garder, "B. Le portique",
             ("Vue d'ensemble : le portique au-dessus du faisceau", "Côté est : quais couverts et heurtoirs", "Coupe : cabine suspendue, tableau, quais et tonneaux"),
             notes_coupe=((coeur[0] - 1, 16, coeur[2], "cœur + tableau des départs"), (10, 2, ZM - 2, "gare d'arrivée"), (55, 3, ZS[1] - 3, "quai : tonneaux")))
    if "--mod" in sys.argv: R.fichiers_mod(m, "marshalling_yard", "airain_plan_marshalling_yard", "gare_usine")
    return m

# =====================================================================================================================
def maquette_c():
    """C. La butte : la voie d'arrivée monte sur une butte maçonnée à arches (7 de haut) où le train s'arrête ;
    tour de contrôle élancée (32 de haut, cabine octogonale en encorbellement) collée à la butte ; le faisceau redescend vers les quais."""
    SX, SY, SZ = 80, 40, 44
    m = Maquette("gare_c", SX, SY, SZ); sol(m, SX, SZ)
    ZM = 24; YB = 8
    ZS = (8, 16, 24, 32, 40)
    # butte : talus maçonné sous la voie, montée x 2 -> 20, crête x 20 -> 32, descente x 32 -> 44
    def hauteur(x):
        if x < 2: return 1
        if x < 20: return 1 + (x - 2) * (YB - 1) // 18
        if x <= 32: return YB
        if x < 44: return YB - (x - 32) * (YB - 1) // 12
        return 1
    for x in range(0, 46):
        h = hauteur(x)
        for z in range(ZM - 3, ZM + 4):
            bord = z in (ZM - 3, ZM + 3)
            for y in range(1, h):
                arche = 22 <= x <= 30 and bord is False and False
                s = "minecraft:stone_bricks" if bord else "minecraft:packed_mud"
                if bord and y < h - 1 and (x % 6 in (2, 3, 4)) and y <= h - 3 and h > 4: s = "minecraft:mossy_stone_bricks" if y == 1 else "minecraft:stone_bricks"
                m.put(x, y, z, s)
            if h > 1:
                m.put(x, h - 1, ZM - 3, "minecraft:polished_blackstone_bricks"); m.put(x, h - 1, ZM + 3, "minecraft:polished_blackstone_bricks")
                m.put(x, h, ZM - 3, "airain:airain_railing[facing=north]") if False else None
    # arches sous la crête (passage sous la butte)
    for x0 in (22, 27):
        for z in range(ZM - 3, ZM + 4):
            for x in range(x0, x0 + 3):
                for y in range(1, 5 if x == x0 + 1 else 4): m.put(x, y, z, AIR)
            m.put(x0 + 1, 5, z, "minecraft:stone_bricks"); m.put(x0, 4, z, "minecraft:stone_brick_stairs[facing=east,half=top,shape=straight,waterlogged=false]"); m.put(x0 + 2, 4, z, "minecraft:stone_brick_stairs[facing=west,half=top,shape=straight,waterlogged=false]")
    # voie sur la butte
    pts = [(0, 1, ZM)] + [(x, hauteur(x), ZM) for x in range(2, 46, 1)]
    for x in range(0, 46): rail(m, x, hauteur(x), ZM, "xo")
    for x in range(0, 46):
        h = hauteur(x)
        if h > 1:
            for z in (ZM - 1, ZM + 1): m.put(x, h - 1, z, BALLAST)
    # freins de voie au pied de la descente, puis faisceau
    for z in ZS:
        if z == ZM: ligne(m, [(46, ZM), (72, ZM)], 1)
        else:
            d = abs(z - ZM); ligne(m, [(46, ZM), (46 + d, z)], 1); ligne(m, [(46 + d, z), (72, z)], 1)
        heurtoir(m, 73, 1, z)
    for x in range(38, 45):
        for z in (ZM - 1, ZM + 1): m.put(x, hauteur(x), z, "airain:cut_airain_slab[type=bottom,waterlogged=false]")
    # quais : tonneaux le long de chaque voie (x 58 à 70), interfaces collées, gares de quai
    for i, (z, nom) in enumerate(zip(ZS, QUAIS)):
        cote = 1 if i < 4 else -1
        quai(m, list(range(58, 71)), 1, z, cote, nom)
        gare(m, 56, 1, z + cote, "east")
    # petites halles de quai : toit en sheds au-dessus des tonneaux
    for zc in (11, 19, 27, 35):
        for x in range(57, 72):
            for dz in (-1, 0, 1): m.put(x, 5, zc + dz, "airain:slate_shingle_slab[type=bottom,waterlogged=false]")
        for x in range(58, 71, 4):
            for y in range(3, 5): m.put(x, y, zc, "airain:airain_support")
    # la tour de contrôle au nord de la crête : fût de brique 5 x 5, bandes réfractaires, cabine octogonale, toit en flèche
    TX, TZ, HT = 26, 13, 30
    for x in range(TX - 3, TX + 4):
        for z in range(TZ - 3, TZ + 4):
            if max(abs(x - TX), abs(z - TZ)) <= 3: m.put(x, 0, z, "minecraft:polished_blackstone_bricks")
    for y in range(1, HT):
        for x in range(TX - 2, TX + 3):
            for z in range(TZ - 2, TZ + 3):
                bord = max(abs(x - TX), abs(z - TZ)) == 2
                if not bord: m.put(x, y, z, AIR); continue
                coin = abs(x - TX) == 2 and abs(z - TZ) == 2
                s = "minecraft:stone_bricks" if coin else ("airain:fire_bricks" if y % 6 in (0, 1) else "minecraft:bricks")
                if not coin and (x == TX or z == TZ) and y % 6 in (3, 4): s = "airain:yellow_square_leaded_glass"
                m.put(x, y, z, s)
    for y in range(1, HT): m.put(TX - 1, y, TZ - 1, "minecraft:ladder[facing=south,waterlogged=false]")
    m.put(TX, 1, TZ - 2, AIR); m.put(TX, 2, TZ - 2, AIR)
    # empattement en contreforts
    for (dx, dz) in ((-3, 0), (3, 0), (0, -3), (0, 3)):
        for y in range(1, 6 - (abs(dx) + abs(dz)) // 3): m.put(TX + dx, y, TZ + dz, "minecraft:stone_bricks") if (dx, dz) != (0, 3) else None
    # cabine octogonale (rayon 5) en encorbellement
    YC = HT
    for x in range(TX - 6, TX + 7):
        for z in range(TZ - 6, TZ + 7):
            dx, dz = abs(x - TX), abs(z - TZ)
            oct = max(dx, dz) <= 5 and dx + dz <= 7
            bord = oct and (max(dx, dz) == 5 or dx + dz == 7)
            if max(dx, dz) <= 4 and dx + dz <= 6: m.put(x, YC - 1, z, "airain:cut_airain_slab[type=top,waterlogged=false]") if max(dx, dz) > 2 else None
            if not oct: continue
            m.put(x, YC, z, "airain:cut_airain")
            if bord:
                m.put(x, YC + 1, z, "airain:slate_bricks")
                for y in (YC + 2, YC + 3, YC + 4): m.put(x, y, z, "airain:white_square_leaded_glass")
                m.put(x, YC + 5, z, "airain:riveted_airain")
            else:
                for y in range(YC + 1, YC + 6): m.put(x, y, z, AIR)
    for k in range(7):
        for x in range(TX - 6, TX + 7):
            for z in range(TZ - 6, TZ + 7):
                dx, dz = abs(x - TX), abs(z - TZ)
                r = 6 - k
                if max(dx, dz) <= r and dx + dz <= r + 2: m.put(x, YC + 6 + k, z, "airain:slate_shingles")
    for y in range(YC + 13, YC + 17): m.put(TX, y, TZ, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]" if y == YC + 16 else "airain:airain_pillar[axis=y,negative_end=false,positive_end=false]")
    for (dx, dz, f) in ((0, 5, "south"), (5, 0, "east"), (-5, 0, "west")): m.put(TX + dx, YC + 6, TZ + dz, "airain:station_clock[facing=%s]" % f) if False else None
    m.put(TX, YC + 1, TZ + 2, "airain:imperial_desk[facing=south,part=single]"); m.put(TX, YC + 1, TZ + 3, "airain:imperial_chair[facing=north]")
    # liaison tour - crête : passerelle à mi-hauteur de la butte, et le poste vérifié dans la face sud de la tour
    for z in range(TZ + 3, ZM - 3): m.put(TX + 2, YB - 1, z, CATWALK)
    coeur = tableau(m, TX - 2, YB, TZ + 3, "south")
    for x in range(TX - 2, TX + 2): m.put(x, YB - 1, TZ + 3, "airain:cut_airain")
    m.put(TX + 2, YB, TZ + 2, AIR); m.put(TX + 2, YB + 1, TZ + 2, AIR)
    gare(m, 30, YB, ZM - 2, "east"); m.put(30, YB - 1, ZM - 2, "minecraft:smooth_stone")
    signal(m, 34, hauteur(34), ZM + 2)
    # train qui monte, train qui descend vers les quais, train à quai
    train(m, 14, hauteur(14), ZM, CARGO["Pierre"], 0) if False else None
    loco(m, 24, YB, ZM); wagon(m, 19, hauteur(19), ZM, CARGO["Vivres"])
    loco(m, 64, 1, ZS[0]); wagon(m, 59, 1, ZS[0], CARGO["Minerai"])
    lampadaire(m, 21, YB, ZM + 2, 3); lampadaire(m, 31, YB, ZM + 2, 3)
    def garder(x, y, z, s_):
        if abs(x - TX) <= 6 and abs(z - TZ) <= 6 and z <= TZ + 2 and y > 0: return x <= TX
        return not (y == 5 and 9 <= z <= 21)
    R.rendus(m, "gare_c", garder, "C. La butte",
             ("Vue d'ensemble : la butte, la tour, le faisceau qui descend", "Côté est : quais et heurtoirs", "Coupe : tour de contrôle, cœur et tableau, quais"),
             notes_coupe=((coeur[0], YB + 1, coeur[2], "cœur + tableau des départs"), (30, YB + 1, ZM - 2, "gare d'arrivée (crête)"), (64, 3, ZS[1] + 3, "quai : tonneaux")))
    if "--mod" in sys.argv: R.fichiers_mod(m, "marshalling_yard", "airain_plan_marshalling_yard", "gare_usine")
    return m

if __name__ == "__main__":
    os.makedirs(SORTIE, exist_ok=True)
    for f in (maquette_a, maquette_b, maquette_c):
        if len(sys.argv) < 3 or f.__name__[-1] in sys.argv[2]: f()
