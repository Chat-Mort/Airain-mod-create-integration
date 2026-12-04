# Les schémas des cinq plans impériaux (machines à bâtir au canon à schémas).
# Chaque schéma contient le cœur de sa machine : le mod compare la construction au schéma, à partir du cœur.
# Les cases laissées en AIR autour du cœur sont libres : c'est là que les joueurs branchent leurs tuyaux et entonnoirs.
# Écrit : pack/schematics/airain_plan_X.nbt (client), pack/schematics/uploaded/airain/airain_plan_X.nbt (serveur),
#         et la copie lue par le mod : src/main/resources/data/airain/plans/X.nbt
import sys, shutil, os
sys.path.insert(0, '..')
from pieces import Piece, AIR

PACK = "/home/user/sv/pack/schematics"
MOD = "/home/user/airain-mod-create-integration/src/main/resources/data/airain/plans"

class Plan:
    def __init__(self, nom, sx, sy, sz):
        self.nom = nom
        self.P = Piece("airain_plan_" + nom, sx, sy, sz)
    def put(self, x, y, z, s): self.P.put(x, y, z, s)
    def box(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): self.put(x, y, z, s)
    def ecrire(self):
        n = self.P.ecrire(PACK)
        os.makedirs(PACK + "/uploaded/airain", exist_ok=True)
        os.makedirs(MOD, exist_ok=True)
        f = PACK + "/airain_plan_%s.nbt" % self.nom
        shutil.copy(f, PACK + "/uploaded/airain/airain_plan_%s.nbt" % self.nom)
        shutil.copy(f, MOD + "/%s.nbt" % self.nom)
        print(self.nom, n, "blocs")

def tuyau(*faces): return "airain:airain_pipe[%s]" % ",".join(f + "=true" for f in faces)
def vanne(axe): return "airain:airain_pipe_valve[axis=%s,open=true]" % axe

def halle(p, sx, sz, h, mur, pilier, toit, toit_dalle, fenetre, sol, bord, pas=6):
    """Halle rectangulaire : sol, murs, piliers d'angle et intermédiaires, corniche ciselée, toit à deux pans (pente sur z)."""
    p.box(1, 1, 1, sx - 2, h + 7, sz - 2, AIR)
    p.box(0, 0, 0, sx - 1, 0, sz - 1, bord)
    p.box(1, 0, 1, sx - 2, 0, sz - 2, sol)
    for x in range(sx):
        for z in range(sz):
            if x in (0, sx - 1) or z in (0, sz - 1):
                for y in range(1, h + 1): p.put(x, y, z, mur)
    for x in list(range(0, sx, pas)) + [sx - 1]:
        for z in (0, sz - 1):
            for y in range(1, h + 1): p.put(x, y, z, pilier)
    for z in (0, sz // 2, sz - 1):
        for x in (0, sx - 1):
            for y in range(1, h + 1): p.put(x, y, z, pilier)
    for x in range(sx):
        for z in (0, sz - 1): p.put(x, h + 1, z, "airain:chiseled_airain")
    for z in range(sz):
        for x in (0, sx - 1): p.put(x, h + 1, z, "airain:chiseled_airain")
    m = sz // 2
    for k in range(m):
        for x in range(sx):
            p.put(x, h + 2 + k, k, toit + "[facing=south]")
            p.put(x, h + 2 + k, sz - 1 - k, toit + "[facing=north]")
    if sz % 2:
        for x in range(sx): p.put(x, h + 2 + m, m, toit_dalle)
    for x in (0, sx - 1):
        for k in range(m):
            for z in range(k + 1, sz - 1 - k): p.put(x, h + 2 + k, z, mur)
    for x in range(3, sx - 2, pas):
        for y in range(3, h - 1):
            p.put(x, y, 0, fenetre); p.put(x, y, sz - 1, fenetre)

def suspensions(p, xs, zs, h, axe_z=True, sz=11):
    for x in xs:
        for z in range(1, sz - 1): p.put(x, h + 1, z, "airain:airain_beam[axis=z]")
        for z in zs: p.put(x, h, z, "airain:airain_pendant_lamp")

ROUGE, JAUNE, BLEU = "minecraft:red_concrete", "minecraft:yellow_concrete", "minecraft:light_blue_concrete"

# =====================================================================================================================
# FORGE À VAPEUR (Auguste Ferrand) : la coulée entre dans le répartiteur, qui la verse vers trois sorties à vanne.
# Une pastille de couleur dans le sol sous chaque vanne, et sous chaque tonneau de sortie, dit à quoi elle sert.
# =====================================================================================================================
f = Plan("casting_hall", 21, 15, 11)
O = 1
def fp(x, y, z, s): f.put(x + O, y, z, s)
def fb(x0, y0, z0, x1, y1, z1, s): f.box(x0 + O, y0, z0, x1 + O, y1, z1, s)
f.P.size = (21, 15, 11)
# la halle (décalée d'un bloc : la conduite d'arrivée entre par l'ouest)
class _Dec:
    def put(self, x, y, z, s): fp(x, y, z, s)
    def box(self, *a): fb(*a)
halle(_Dec(), 19, 11, 7, "airain:fire_bricks", "airain:airain_pillar[axis=y]", "airain:slate_shingle_stairs",
      "airain:slate_shingle_slab[type=bottom]", "airain:white_square_leaded_glass", "airain:herringbone_slate", "airain:cut_airain")
suspensions(_Dec(), (6, 12), (3, 7), 7)
for z in (4, 5, 6):
    for y in (1, 2, 3): fp(18, y, z, AIR)                  # grande porte à l'est
# arrivée de la coulée : passage libre dans le mur ouest, pour le tuyau venu du trou de coulée
fp(0, 1, 5, AIR); fp(1, 1, 5, AIR); fp(2, 1, 5, AIR)
# le répartiteur : le cœur au sol, le corps riveté au-dessus, une colonne libre au centre pour soutirer la réserve
fp(3, 1, 5, "airain:casting_core[facing=east]")
for (x, z) in ((2, 4), (4, 4), (2, 6), (4, 6)): fp(x, 1, z, "airain:riveted_airain")
fb(2, 2, 4, 4, 3, 6, "airain:riveted_airain")
fb(2, 4, 4, 4, 4, 6, "airain:chiseled_airain")
fp(3, 2, 5, AIR); fp(3, 3, 5, AIR); fp(3, 4, 5, AIR)
fp(2, 5, 4, "airain:airain_gauge[face=floor,facing=east]")
# sortie rouge : lingotières le long du mur nord
fp(3, 1, 4, tuyau("north", "south")); fp(3, 1, 3, vanne("z")); fp(3, 0, 3, ROUGE)
fp(3, 1, 2, tuyau("south", "up")); fp(3, 2, 2, tuyau("down", "up")); fp(3, 3, 2, tuyau("down", "east"))
fp(4, 3, 2, tuyau("west", "down"))
for x in range(4, 17):
    fp(x, 1, 2, "airain:riveted_airain"); fp(x, 2, 2, "create:depot")
fp(17, 1, 2, "minecraft:barrel[facing=up]"); fp(17, 0, 2, ROUGE)
# sortie jaune : presse à vapeur et moule à blocs
fp(4, 1, 5, tuyau("east", "west")); fp(5, 1, 5, vanne("x")); fp(5, 0, 5, JAUNE); fp(6, 1, 5, tuyau("east", "west"))
fb(7, 1, 4, 9, 1, 6, "airain:riveted_airain")
fp(8, 2, 5, "create:depot")
for x in (7, 9):
    for z in (4, 6):
        for y in range(2, 6): fp(x, y, z, "airain:airain_pillar[axis=y]")
fb(7, 6, 4, 9, 6, 6, "airain:chiseled_airain")
fp(8, 4, 5, "create:mechanical_press[facing=north]")
for x in range(10, 17): fp(x, 1, 5, "airain:airain_chute[facing=east,flat=true]")
fp(17, 1, 5, "minecraft:barrel[facing=up]"); fp(17, 0, 5, JAUNE)
# sortie bleue : la réserve ronde, son voyant et sa jauge
fp(3, 1, 6, tuyau("north", "south")); fp(3, 1, 7, vanne("z")); fp(3, 0, 7, BLEU)
fp(3, 1, 8, tuyau("north", "east"))
for x in (4, 5, 6): fp(x, 1, 8, tuyau("east", "west"))
for y in range(1, 7):
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if abs(dx) + abs(dz) < 2 or y in (1, 6):
                fp(8 + dx, y, 8 + dz, "airain:airain_block" if y in (1, 6) else "airain:cut_airain")
for y in (2, 3, 4, 5): fp(8, y, 7, "airain:orange_square_leaded_glass")
fp(7, 4, 7, "airain:airain_gauge[face=wall,facing=west]")
# la chaudière de la presse et sa cheminée
fb(13, 1, 7, 16, 3, 9, "airain:riveted_airain")
fp(13, 1, 8, "airain:airain_grate"); fp(13, 2, 8, "minecraft:blast_furnace[facing=west]")
for y in range(4, 15): fp(15, y, 8, "airain:fire_bricks")
for x in range(9, 13): fp(x, 5, 6, tuyau("east", "west"))
fp(13, 5, 6, tuyau("west", "down")); fp(13, 4, 6, tuyau("up", "south")); fp(13, 4, 7, tuyau("north", "down"))
fp(14, 1, 6, "minecraft:coal_block")
f.ecrire()

# =====================================================================================================================
# LAVOIR N°3 (Bureau des mines) : deux ventilateurs soufflent à travers le bassin ; le cœur lave ce qu'on lui verse.
# Les ventilateurs sont pris dans le mur ouest : on les entraîne par l'extérieur.
# =====================================================================================================================
l = Plan("washery", 17, 14, 11)
halle(l, 17, 11, 6, "airain:slate_bricks", "airain:airain_pillar[axis=y]", "airain:slate_shingle_stairs",
      "airain:slate_shingle_slab[type=bottom]", "airain:white_square_leaded_glass", "airain:herringbone_slate", "airain:cut_airain", pas=8)
suspensions(l, (5, 11), (2, 8), 6)
# le bassin : rebord d'airain, eau, grilles d'écoulement
l.box(3, 0, 3, 13, 1, 7, "airain:cut_airain")
l.box(4, 1, 4, 12, 1, 6, "minecraft:water")
# deux ventilateurs pris dans le mur ouest, qui soufflent dans le bassin
for z in (4, 6): l.put(0, 1, z, "create:encased_fan[facing=east]")
for z in (4, 6): l.put(1, 1, z, "airain:airain_grate"); l.put(2, 1, z, "airain:airain_grate")
l.put(1, 1, 5, "airain:riveted_airain"); l.put(2, 1, 5, "airain:riveted_airain")
# hotte au-dessus du bassin
l.box(4, 5, 4, 12, 5, 6, "airain:airain_grate")
for x in (4, 12):
    for z in (4, 6):
        for y in (2, 3, 4): l.put(x, y, z, "airain:airain_support")
# le cœur au bout du bassin : on le charge par le dessus (entonnoir), le tonneau à côté reçoit les lingots
l.put(14, 1, 5, "airain:washery_core[facing=west]")
l.put(14, 2, 5, AIR); l.put(14, 3, 5, AIR)
l.put(14, 1, 4, "minecraft:barrel[facing=up]"); l.put(14, 1, 6, "airain:riveted_airain")
l.put(15, 1, 5, AIR)
# rigole de retour et caisses de minerai
for x in range(4, 13): l.put(x, 1, 8, "airain:airain_chute[facing=east,flat=true]")
for (x, z) in ((2, 8), (2, 9), (3, 9)): l.put(x, 1, z, "minecraft:barrel[facing=up]")
for (x, z) in ((10, 2), (11, 2)): l.put(x, 1, z, "minecraft:coal_block")
l.put(16, 2, 5, "airain:airain_wall_lamp[facing=east]")
l.ecrire()

# =====================================================================================================================
# PRESSE DE LA MONNAIE (le Conseil) : la Monnaie impériale. Deux balanciers (presses de Create) entourent le coin ;
# le tonneau du coffre-fort reçoit les engrenages frappés.
# =====================================================================================================================
m = Plan("mint", 15, 13, 11)
halle(m, 15, 11, 6, "airain:white_marble_bricks", "airain:black_marble_pillar", "airain:slate_shingle_stairs",
      "airain:slate_shingle_slab[type=bottom]", "airain:yellow_square_leaded_glass", "airain:marble_tiles", "airain:polished_black_marble", pas=7)
suspensions(m, (4, 10), (3, 7), 6)
for z in (4, 5, 6):
    for y in (1, 2, 3): m.put(0, y, z, AIR)                  # porte à l'ouest
# le cœur (le coin de frappe) au centre, sur un socle de marbre noir ; deux balanciers de part et d'autre
m.box(5, 1, 3, 9, 1, 7, "airain:polished_black_marble")
m.put(7, 2, 5, "airain:mint_core[facing=west]")
m.put(7, 3, 5, AIR)
for z in (3, 7):
    m.put(7, 2, z, "create:depot")
    m.put(7, 4, z, "create:mechanical_press[facing=east]")
    for x in (6, 8):
        for y in (2, 3, 4, 5): m.put(x, y, z, "airain:airain_pillar[axis=y]")
    m.put(7, 5, z, "airain:chiseled_airain")
    m.put(6, 6, z, "airain:chiseled_airain"); m.put(7, 6, z, "airain:chiseled_airain"); m.put(8, 6, z, "airain:chiseled_airain")
# le coffre-fort du trésorier : tonneau de sortie dans une niche d'airain riveté
m.box(12, 1, 3, 13, 3, 7, "airain:riveted_airain")
m.put(12, 1, 5, "minecraft:barrel[facing=west]")
m.put(12, 2, 5, "airain:airain_gauge[face=wall,facing=west]")
# comptoirs de pesée
for z in (2, 8):
    m.put(3, 1, z, "airain:airain_workbench"); m.put(4, 1, z, "airain:airain_workbench")
m.put(14, 3, 5, "airain:airain_wall_lamp[facing=east]")
m.ecrire()

# =====================================================================================================================
# RAFFINERIE (atelier du ciel) : la colonne de distillation. Le brûleur à blaze (surchauffé) chauffe le cœur par dessous ;
# l'eau entre et l'huile sort par les côtés du cœur ; le charbon tombe par la goulotte.
# =====================================================================================================================
r = Plan("refinery", 13, 20, 11)
halle(r, 13, 11, 6, "airain:fire_bricks", "airain:airain_pillar[axis=y]", "airain:slate_shingle_stairs",
      "airain:slate_shingle_slab[type=bottom]", "airain:white_square_leaded_glass", "airain:herringbone_slate", "airain:cut_airain", pas=6)
for z in (4, 5, 6):
    for y in (1, 2, 3): r.put(12, y, z, AIR)                 # porte à l'est
# le foyer : brûleur sous le cœur, dans une niche de briques
r.put(4, 1, 5, "create:blaze_burner")
r.put(4, 2, 5, "airain:refinery_core[facing=east]")
r.put(5, 2, 5, AIR); r.put(4, 2, 4, AIR); r.put(4, 2, 6, AIR)
for (x, z) in ((3, 4), (3, 5), (3, 6), (5, 4), (5, 6)): r.put(x, 1, z, "airain:fire_bricks")
r.put(5, 1, 5, AIR)
# la colonne de distillation, qui traverse le toit (anneaux ciselés, plateaux à vanne)
for y in range(3, 20):
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if (dx, dz) == (0, 0) and y > 3: r.put(4 + dx, y, 5 + dz, "airain:cut_airain"); continue
            if abs(dx) + abs(dz) < 2 or y % 4 == 3:
                r.put(4 + dx, y, 5 + dz, "airain:chiseled_airain" if y % 4 == 3 else "airain:airain_block")
r.put(4, 3, 5, "airain:riveted_airain")
for y in (7, 11): r.put(5, y, 5, vanne("x"))
r.put(4, 19, 5, "airain:airain_bars")
# passerelle autour de la colonne, avec son échelle
for x in range(2, 7):
    for z in range(3, 8):
        if r.P.get(x, 9, z) in (AIR, None): r.put(x, 9, z, "airain:airain_catwalk")
for y in range(1, 9): r.put(7, y, 3, "airain:airain_ladder[facing=east]")
r.put(6, 1, 3, "airain:riveted_airain")
for y in range(2, 9): r.put(6, y, 3, "airain:riveted_airain")
# condenseur et cuves d'huile le long du mur nord
for x in (8, 10):
    for y in range(1, 5): r.put(x, y, 8, "airain:airain_block" if y in (1, 4) else "airain:cut_airain")
    r.put(x, 2, 7, "airain:orange_square_leaded_glass")
for x in range(5, 11): r.put(x, 5, 8, tuyau("east", "west"))
r.put(4, 5, 7, tuyau("south", "east")) if False else None
for (x, z) in ((9, 2), (10, 2)): r.put(x, 1, z, "minecraft:coal_block")
r.put(8, 1, 2, "minecraft:barrel[facing=up]")
r.ecrire()

# =====================================================================================================================
# GARE DE TRIAGE (le chef de gare) : le poste d'aiguillage, cabine vitrée sur pilotis, à poser près d'une gare de Create.
# Le cœur (le tableau d'aiguillage) lit les trains arrêtés aux gares voisines.
# =====================================================================================================================
t = Plan("marshalling_yard", 9, 13, 7)
t.box(0, 0, 0, 8, 12, 6, AIR)
# pilotis et escalier
for (x, z) in ((0, 0), (8, 0), (0, 6), (8, 6)):
    for y in range(0, 5): t.put(x, y, z, "airain:airain_pillar[axis=y]")
t.box(0, 5, 0, 8, 5, 6, "airain:cut_airain")
for y in range(1, 5): t.put(4, y, 0, "airain:airain_ladder[facing=north]") if False else None
for k in range(5): t.put(1 + k, 1 + k - 1, 7 - 1, "airain:airain_catwalk_stairs[facing=east]") if False else None
for y in range(0, 5): t.put(1, y, 1, "airain:airain_ladder[facing=south]")
t.put(1, 0, 0, "airain:riveted_airain")
for y in range(0, 5): t.put(1, y, 0, "airain:riveted_airain")
# la cabine : soubassement d'ardoise, grandes vitres, toit d'ardoise
for x in range(9):
    for z in range(7):
        if x in (0, 8) or z in (0, 6):
            t.put(x, 6, z, "airain:slate_bricks")
            for y in (7, 8): t.put(x, y, z, "airain:white_square_leaded_glass")
            t.put(x, 9, z, "airain:chiseled_airain")
for (x, z) in ((0, 0), (8, 0), (0, 6), (8, 6)):
    for y in range(6, 10): t.put(x, y, z, "airain:airain_pillar[axis=y]")
t.put(1, 6, 0, AIR); t.put(1, 7, 0, AIR)                    # porte, au-dessus de l'échelle
t.put(1, 5, 1, AIR)
for k in range(4):
    for x in range(-1 + 0, 9):
        t.put(x, 10 + k, k, "airain:slate_shingle_stairs[facing=south]") if 0 <= x else None
        t.put(x, 10 + k, 6 - k, "airain:slate_shingle_stairs[facing=north]") if 0 <= x else None
for x in range(9): t.put(x, 13 - 1, 3, "airain:slate_shingle_slab[type=bottom]")
# le tableau d'aiguillage (le cœur), la rangée de leviers, l'horloge de gare, le pupitre du chef
t.put(4, 6, 5, "airain:marshalling_yard_core[facing=north]")
for x in (2, 3, 5, 6): t.put(x, 6, 5, "airain:riveted_airain"); t.put(x, 7, 4, "minecraft:lever[face=floor,facing=north]") if False else None
for x in (2, 3, 5, 6): t.put(x, 6, 4, "minecraft:lever[face=floor,facing=north]")
t.put(4, 8, 5, "airain:station_clock[facing=north]")
t.put(6, 6, 1, "airain:imperial_desk[facing=west,part=single]") ; t.put(6, 6, 2, "airain:imperial_chair[facing=north]")
t.put(4, 9, 3, "airain:airain_pendant_lamp") if False else None
t.ecrire()
