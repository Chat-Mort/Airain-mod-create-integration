# Aperçus de contrôle des ruines générées (lit ruines_pieces.json écrit par generer_ruines.py), posées sur de l'herbe.
import json, os, sys
ICI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(ICI, '../lot29')); sys.path.insert(0, os.path.join(ICI, '../lot28'))
os.chdir(os.path.join(ICI, '../lot29'))
from commun import V, PAL, rendre, _h
from PIL import Image
# couleur moyenne approximative de chaque bloc (le premier motif trouvé dans le nom gagne)
COUL = [("slate", (66, 70, 82)), ("oxidized_cut_copper", (75, 150, 125)), ("oxidized_copper", (85, 165, 140)), ("weathered_c", (100, 145, 110)), ("exposed_c", (165, 120, 95)),
 ("oxidized_", (143, 19, 35)), ("weathered_", (164, 58, 45)), ("exposed_", (180, 108, 65)), ("airain", (186, 143, 82)),
 ("tuff_bricks", (98, 102, 92)), ("polished_tuff", (120, 124, 115)), ("tuff", (110, 112, 104)), ("cut_sandstone", (222, 206, 150)),
 ("smooth_sandstone", (226, 212, 160)), ("sandstone", (214, 200, 145)), ("orange_terracotta", (162, 84, 38)), ("white_terracotta", (210, 178, 162)),
 ("terracotta", (152, 94, 68)), ("cracked_stone", (115, 115, 115)), ("stone_bricks", (122, 121, 122)), ("cobblestone", (118, 118, 118)),
 ("polished_andesite", (132, 135, 134)), ("mud_bricks", (137, 104, 79)), ("packed_mud", (142, 107, 80)), ("mud", (60, 57, 61)),
 ("bricks", (150, 74, 60)), ("mossy", (100, 115, 90)), ("deepslate", (70, 70, 74)), ("spruce", (115, 85, 52)), ("jungle", (160, 115, 80)),
 ("acacia", (170, 90, 50)), ("barrel", (120, 85, 50)), ("lootr", (230, 175, 40)), ("industrial_iron", (88, 90, 96)), ("brass", (222, 172, 72)),
 ("andesite_casing", (165, 160, 145)), ("cogwheel", (150, 115, 70)), ("shaft", (150, 150, 145)), ("calcite", (222, 222, 216)),
 ("soul", (80, 62, 50)), ("sculk", (20, 45, 55)), ("amethyst", (170, 110, 220)), ("vine", (60, 100, 40)), ("gravel", (125, 118, 112)),
 ("sand", (219, 207, 163)), ("snow", (245, 250, 252)), ("packed_ice", (140, 180, 250)), ("smooth_basalt", (72, 72, 78)), ("coal", (30, 30, 32)),
 ("coarse_dirt", (110, 80, 55)), ("glass", (170, 205, 215)), ("chain", (60, 64, 72)), ("ladder", (130, 100, 60)), ("lectern", (150, 108, 64)),
 ("rail", (120, 110, 100)), ("carpet", (235, 235, 235)), ("campfire", (90, 70, 50)), ("cobweb", (230, 230, 230)), ("lamp", (120, 70, 40)),
 ("bulb", (80, 140, 120)), ("lever", (120, 100, 80)), ("rod", (90, 150, 130)), ("sourcestone", (150, 120, 170)), ("crafting", (150, 100, 55)),
 ("trapdoor", (110, 80, 50)), ("sign", (160, 120, 70)), ("lantern", (235, 195, 95))]
def coul(n):
    for k, c in COUL:
        if k in n: return c
    return (255, 0, 255)
D = json.load(open(os.environ.get("APJ", os.path.join(ICI, "ruines_pieces.json"))))
def monde(nom, coupe=None):
    p = D[nom]; v = V()
    sx, sy, sz = p["size"]; prof = 6 if "atelier_grand" in nom else 0
    sol = {"desert": "sable", "froid": "neige"}.get(nom.split("_")[-1], "herbe")
    PAL["neige"] = (240, 245, 250)
    for x in range(-4, sx + 4):
        for z in range(-4, sz + 4):
            if not coupe: v[(x, prof, z)] = sol
    for k, s in p["blocks"].items():
        x, y, z = map(int, k.split(","))
        n = s.split("[")[0]
        if "structure_void" in n or n == "minecraft:air": 
            continue
        if coupe and not coupe(x, y, z): continue
        PAL[n] = coul(n); v[(x, y, z)] = n
    return v
S = sys.argv[1] if len(sys.argv) > 1 else "/tmp/ruines/"
os.makedirs(S, exist_ok=True)
import commun; commun.S = S
for nom, titre, l in (("atelier_grand_tempere", "Grand atelier (atelier 12), tempéré", 215), ("atelier_petit_tempere", "Petit atelier, tempéré", 200),
                      ("reservoir_tempere", "Réservoir de la voie ferrée, tempéré", -40), ("conduite_tempere", "Conduite rompue, tempérée", 35),
                      ("relais_brise", "Relais brisé n°9", 35)):
    rendre(monde(nom), nom + ".png", titre, lacet=l, tangage=26, T=12 if "petit" in nom else 8)
for base in ("atelier_petit", "atelier_grand", "reservoir"):
    ims = []
    for c in ("tempere", "desert", "froid", "savane"):
        rendre(monde(base + "_" + c), "_c.png", c, lacet=210, tangage=26, T=5 if "petit" not in base else 7); ims.append(Image.open(S + "_c.png").copy())
    W = sum(i.width for i in ims); Hh = max(i.height for i in ims)
    out = Image.new("RGB", (W, Hh), (178, 206, 232)); x = 0
    for i in ims: out.paste(i, (x, 0)); x += i.width
    out.save(S + base + "_climats.png")
rendre(monde("atelier_grand_tempere", coupe=lambda x, y, z: y <= 14 and z > 8 and not (y == 6 and 8 <= x <= 17 and 10 <= z <= 17) and not (y >= 0 and 3 <= x <= 39 and z == 28)), "atelier_grand_coupe.png", "Grand atelier : l'intérieur et la cave", sous="Toit et haut des murs ôtés, plancher ôté au-dessus de la cave", lacet=160, tangage=45, T=9)
