#!/usr/bin/env python3
"""Coup de neuf des structures avec les blocs du mod (décision de Liam, 3 déc. 2026 ; niveau validé sur la station n°2).
Passe finale sur les pièces .nbt du pack, après airain_sans_cuivre.py.
- Pièces générées par nos scripts : on remplace ce qui a un équivalent du mod (lanternes suspendues, garde-corps de bois,
  sièges de fortune) et on ajoute des détails.
- Pièces retouchées à la main par Liam : AJOUT SEULEMENT, dans des cases vides ; aucun de ses blocs n'est remplacé.
usage : python3 garnissage.py <dossier pack>"""
import os, sys
import nbtlib
from nbtlib import String, Compound, List, Int

RETOUCHES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "retouches_liam")
VIDE = ("minecraft:air", "minecraft:cave_air")
DIRS = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}


# ------------------------------------------------------------------ lecture / écriture d'une pièce
class Piece:
    def __init__(self, f):
        self.f = f; self.n = nbtlib.load(f)
        self.size = tuple(int(v) for v in self.n["size"])
        pal = []
        for e in self.n["palette"]:
            s = str(e["Name"])
            if "Properties" in e: s += "[" + ",".join("%s=%s" % (k, v) for k, v in e["Properties"].items()) + "]"
            pal.append(s)
        self.B = {}
        for b in self.n["blocks"]:
            p = tuple(int(v) for v in b["pos"]); self.B[p] = [pal[int(b["state"])], b.get("nbt")]
        base = os.path.basename(f)
        if base.endswith("_c.nbt"): base = base[:-6] + ".nbt"          # copie « cité » d'une pièce de Liam : même règle
        self.liam = os.path.exists(os.path.join(RETOUCHES, base))
        self.ajouts = 0; self.remplaces = 0

    def get(self, p): return self.B.get(tuple(p), [None])[0]
    def nom(self, p): s = self.get(p); return s.split("[")[0] if s else None
    def vide(self, p): return self.get(p) in VIDE
    def plein(self, p):
        s = self.nom(p)
        return bool(s) and s not in VIDE and not any(k in s for k in ("structure_void", "slab", "stairs", "fence", "pane", "bars", "chain",
                    "lantern", "torch", "carpet", "door", "trapdoor", "sign", "rail", "button", "lever", "ladder", "lamp", "railing", "jigsaw",
                    "pipe", "gauge", "valve", "shaft", "cogwheel", "glass_pane", "leaded_glass", "chair", "stool", "banner"))

    def ajouter(self, p, s, nbt=None):
        """Seulement dans une case vide (règle des pièces de Liam, appliquée partout pour les ajouts)."""
        if not self.vide(p): return False
        self.B[tuple(p)] = [s, nbt]; self.ajouts += 1; return True

    def remplacer(self, p, s, nbt=None):
        if self.liam: return False
        self.B[tuple(p)] = [s, nbt]; self.remplaces += 1; return True

    def ecrire(self):
        pal, idx, blocs = [], {}, []
        for p, (s, nbt) in sorted(self.B.items()):
            if s not in idx:
                idx[s] = len(pal); nom, _, pr = s.partition("[")
                e = Compound({"Name": String(nom)})
                if pr: e["Properties"] = Compound({k: String(v) for k, v in (kv.split("=") for kv in pr[:-1].split(","))})
                pal.append(e)
            b = Compound({"pos": List[Int]([Int(v) for v in p]), "state": Int(idx[s])})
            if nbt is not None: b["nbt"] = nbt
            blocs.append(b)
        self.n["palette"] = List[Compound](pal); self.n["blocks"] = List[Compound](blocs)
        self.n.save(self.f)


def props(s):
    _, _, pr = s.partition("[")
    return dict(kv.split("=") for kv in pr[:-1].split(",")) if pr else {}


# ------------------------------------------------------------------ règles communes
def suspensions(pc):
    """Lanterne suspendue -> suspension d'airain patiné (même place, la chaîne au-dessus reste)."""
    for p, (s, _) in list(pc.B.items()):
        if s.startswith("minecraft:lantern[") and props(s).get("hanging") == "true":
            pc.remplacer(p, "airain:weathered_airain_pendant_lamp")

def garde_corps(pc, bois):
    """Barrière de bois -> garde-corps d'airain, reliés à leurs voisins (garde-corps ou bloc plein)."""
    cases = [p for p, (s, _) in pc.B.items() if s.split("[")[0] in bois]
    if pc.liam or not cases: return
    for p in cases: pc.B[p][0] = "#garde"
    for p in cases:
        c = {}
        for d, (dx, dy, dz) in DIRS.items():
            v = (p[0] + dx, p[1] + dy, p[2] + dz)
            c[d] = "true" if (pc.get(v) == "#garde" or pc.plein(v)) else "false"
        pc.B[p][0] = "airain:weathered_airain_railing[north=%s,south=%s,east=%s,west=%s]" % (c["north"], c["south"], c["east"], c["west"])
        pc.remplaces += 1
    for p in cases:
        if pc.B[p][0] == "#garde": pc.B[p][0] = "airain:weathered_airain_railing"

def chaise_au_pupitre(pc):
    """Une chaise impériale devant chaque pupitre (côté lecture), si la case est libre et a un sol."""
    for p, (s, _) in list(pc.B.items()):
        if not s.startswith("minecraft:lectern"): continue
        f = props(s).get("facing", "north")
        dx, _, dz = DIRS[f]
        q = (p[0] + dx, p[1], p[2] + dz)
        if pc.vide(q) and pc.plein((q[0], q[1] - 1, q[2])):
            pc.ajouter(q, "airain:imperial_chair[facing=%s]" % OPP[f])

def siege_de_fortune(pc):
    """Marche d'escalier isolée posée au sol (siège improvisé) -> chaise impériale."""
    for p, (s, _) in list(pc.B.items()):
        if not s.split("[")[0].endswith("_stairs") or "slate" in s or "airain" in s: continue
        pr = props(s)
        if pr.get("half") != "bottom": continue
        voisins = [pc.nom((p[0] + dx, p[1], p[2] + dz)) for dx, _, dz in DIRS.values()]
        if any(v and v.endswith("_stairs") for v in voisins): continue        # un vrai escalier ou un toit
        if not pc.vide((p[0], p[1] + 1, p[2])) or not pc.plein((p[0], p[1] - 1, p[2])): continue
        pc.remplacer(p, "airain:imperial_chair[facing=%s]" % OPP.get(pr.get("facing", "north"), "south"))

def vitraux(pc, couleur="orange_diamond_leaded_glass", quoi=("minecraft:glass", "minecraft:glass_pane")):
    """Vitres d'un mur -> vitraux au plomb du mod, dans le plan du mur, reliés entre eux."""
    cases = [p for p, (s, _) in pc.B.items() if s.split("[")[0] in quoi]
    if pc.liam or not cases: return
    ok = set(cases); axe = {}
    for p in cases:
        x, y, z = p
        ew = sum(1 for v in ((x + 1, y, z), (x - 1, y, z)) if v in ok or pc.plein(v))
        ns = sum(1 for v in ((x, y, z + 1), (x, y, z - 1)) if v in ok or pc.plein(v))
        if ew == ns: continue                    # vitre isolée ou dans un angle : on la laisse
        axe[p] = "z" if ew > ns else "x"         # le mur court en x : le vitrail regarde selon z
    for p, a in axe.items():
        x, y, z = p
        g, d = ((x - 1, y, z), (x + 1, y, z)) if a == "z" else ((x, y, z - 1), (x, y, z + 1))
        m = lambda v: "true" if axe.get(v) == a else "false"
        pc.B[p] = ["airain:%s[axis=%s,up=%s,down=%s,left=%s,right=%s]" % (couleur, a, m((x, y + 1, z)), m((x, y - 1, z)), m(g), m(d)), None]
        pc.remplaces += 1

def manometres(pc, nombre=3):
    """Un manomètre au mur à côté des conduites (tuyaux Create ou d'airain), quelques-uns par pièce."""
    poses = sum(1 for s, _ in pc.B.values() if "airain_gauge" in s)          # déjà garnie : on ne recommence pas
    for p, (s, _) in sorted(pc.B.items()):
        if poses >= nombre: break
        if "fluid_pipe" not in s and "airain_pipe" not in s: continue
        for d, (dx, dy, dz) in DIRS.items():
            q = (p[0] + dx, p[1], p[2] + dz)
            mur = (q[0] + dx, q[1], q[2] + dz)
            cotes = [(q[0] + dz, q[1], q[2] + dx), (q[0] - dz, q[1], q[2] - dx)]
            if pc.vide(q) and pc.plein(mur) and not all(pc.plein(c) for c in cotes):     # pas dans une ouverture du mur
                if pc.ajouter(q, "airain:weathered_airain_gauge[face=wall,facing=%s]" % OPP[d]): poses += 1
                break

def appliques(pc, pas=6):
    """Appliques murales d'airain le long des murs intérieurs sombres (sous un plafond), espacées de « pas » blocs."""
    sx, sy, sz = pc.size
    posees = [p for p, (s, _) in pc.B.items() if "wall_lamp" in s]           # déjà garnie : on garde l'espacement
    for (x, y, z), (s, _) in sorted(pc.B.items()):
        if s not in VIDE or y < 1: continue
        if not (pc.vide((x, y - 1, z)) and pc.plein((x, y - 2, z))): continue      # à hauteur d'homme, un bloc au-dessus du sol
        if not any(pc.plein((x, yy, z)) for yy in range(y + 1, min(sy, y + 5))): continue   # sous un plafond
        for d, (dx, _, dz) in DIRS.items():
            mur = [(x - dx, yy, z - dz) for yy in range(y - 1, y + 2)]           # un vrai mur : plein du sol jusqu'au-dessus de la lampe
            if all(pc.plein(m) and "lamp" not in pc.nom(m) and "shelf" not in pc.nom(m) and "lectern" not in pc.nom(m) for m in mur) \
               and pc.vide((x + dx, y, z + dz)) and pc.vide((x + dx, y - 1, z + dz)) \
               and not (pc.plein((x + dz, y, z + dx)) and pc.plein((x - dz, y, z - dx))):         # pas dans une ouverture du mur
                if all(abs(x - a) + abs(y - b) + abs(z - c) >= pas for a, b, c in posees):
                    if pc.ajouter((x, y, z), "airain:weathered_airain_wall_lamp[facing=%s]" % d): posees.append((x, y, z))
                break


# ------------------------------------------------------------------ ce qu'on fait à chaque structure
REGLES = {
    # Octave Lanfrey y a préparé les deux capsules : poste de travail, conduites, lumière
    "station/station_capsules.nbt": lambda pc: (vitraux(pc), suspensions(pc), siege_de_fortune(pc), chaise_au_pupitre(pc), manometres(pc), appliques(pc, 7)),
    # retouché par Liam : ajouts seulement
    "laboratoire.nbt": lambda pc: (chaise_au_pupitre(pc), manometres(pc, 2), appliques(pc, 9)),
    # le dirigeable : rambardes du pont et de la nacelle en airain, suspensions, siège au livre de bord
    "dirigeable/dirigeable.nbt": lambda pc: (vitraux(pc, "light_blue_square_leaded_glass"), garde_corps(pc, ("minecraft:dark_oak_fence",)), suspensions(pc), chaise_au_pupitre(pc)),
    # retouché par Liam : ajouts seulement
    "ruines/grand_relais.nbt": lambda pc: (manometres(pc, 2), chaise_au_pupitre(pc)),
    # lot 2 : le relais brisé (Incident), les fronts, et les pièces de Liam dans les avant-postes et les cités (ajouts seulement)
    "ruines/relais_brise.nbt": lambda pc: (suspensions(pc), chaise_au_pupitre(pc), manometres(pc, 3), appliques(pc, 8)),
    "fronts/champ_bataille.nbt": lambda pc: (garde_corps(pc, ("minecraft:spruce_fence",)), suspensions(pc), manometres(pc, 2)),
    "fronts/abri_nether.nbt": lambda pc: (garde_corps(pc, ("minecraft:warped_fence",)), suspensions(pc), chaise_au_pupitre(pc), appliques(pc, 6)),
    "avant_poste/*/laboratoire_c.nbt": lambda pc: (chaise_au_pupitre(pc), manometres(pc, 2), appliques(pc, 9)),
    "avant_poste/*/entrepot.nbt": lambda pc: (manometres(pc, 1), appliques(pc, 6)),
    "avant_poste/*/entrepot_c.nbt": lambda pc: (manometres(pc, 1), appliques(pc, 6)),
}


def main(pack):
    base = os.path.join(pack, "kubejs/data/kubejs/structure")
    import glob
    for motif, regle in REGLES.items():
      fichiers = sorted(glob.glob(os.path.join(base, motif)))
      if not fichiers: print("absente :", motif)
      for f in fichiers:
        rel = os.path.relpath(f, base)
        pc = Piece(f); regle(pc); pc.ecrire()
        print("garnissage %-28s %s : %d ajouts, %d remplacements" % (rel, "(Liam, ajouts seuls)" if pc.liam else "", pc.ajouts, pc.remplaces))

if __name__ == "__main__":
    main(sys.argv[1])
