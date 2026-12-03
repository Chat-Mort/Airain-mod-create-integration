#!/usr/bin/env python3
"""Décision de Liam (3 déc. 2026) : les structures du pack utilisent les matériaux du mod, pas le cuivre.
Le cuivre devient de l'airain (même étage de patine) ; les toitures de cuivre (escaliers, bardeaux) deviennent de l'ardoise du mod.
On garde ce qui fonctionne : ampoules, minerai, boîtiers et vannes de Create.
Passe finale sur toutes les pièces .nbt de kubejs/data/*/structure. usage : python3 airain_sans_cuivre.py <dossier pack>"""
import glob, os, re, sys, collections
import nbtlib
from nbtlib import String, Compound

ETAGES = ("exposed_", "weathered_", "oxidized_")
# base (sans espace de noms, ni « waxed_ », ni étage) -> (nouveau bloc, garde l'étage de patine ?)
TABLE = {
    "copper": ("airain_block", True), "copper_block": ("airain_block", True),
    "cut_copper": ("cut_airain", True), "chiseled_copper": ("chiseled_airain", True),
    "copper_grate": ("airain_grate", True), "copper_door": ("airain_door", True), "copper_trapdoor": ("airain_trapdoor", True),
    "copper_bars": ("airain_bars", True), "copper_ladder": ("airain_ladder", True),
    "copper_tiles": ("cut_airain", True), "copper_tile_slab": ("cut_airain_slab", True), "cut_copper_slab": ("cut_airain_slab", True),
    # toitures : ardoise
    "cut_copper_stairs": ("slate_shingle_stairs", False), "copper_shingle_stairs": ("slate_shingle_stairs", False),
    "copper_tile_stairs": ("slate_shingle_stairs", False), "copper_shingle_slab": ("slate_shingle_slab", False),
    "copper_shingles": ("slate_shingles", False),
}

def convertir(nom, props):
    """Renvoie (nom, props) convertis, ou None si le bloc reste tel quel."""
    ns, _, b = nom.partition(":")
    if ns not in ("minecraft", "create") or "copper" not in b: return None
    b = b.replace("waxed_", "", 1)
    etage = next((e for e in ETAGES if b.startswith(e)), "")
    base = b[len(etage):]
    if base not in TABLE: return None
    neuf, garde = TABLE[base]
    if neuf == "slate_shingle_slab" and props.get("type") == "double":
        return "airain:slate_shingles", {}
    return "airain:" + (etage if garde else "") + neuf, props

def passer(pack):
    total = collections.Counter(); fichiers = 0
    for f in glob.glob(os.path.join(pack, "kubejs/data/*/structure/**/*.nbt"), recursive=True):
        n = nbtlib.load(f)
        palettes = [n["palette"]] if "palette" in n else list(n["palettes"])
        change = False
        for pal in palettes:
            for e in pal:
                props = {k: str(v) for k, v in e.get("Properties", {}).items()}
                r = convertir(str(e["Name"]), props)
                if not r: continue
                total[str(e["Name"]) + " -> " + r[0]] += 1
                e["Name"] = String(r[0])
                if r[1]: e["Properties"] = Compound({k: String(v) for k, v in r[1].items()})
                elif "Properties" in e: del e["Properties"]
                change = True
        if change:
            n.save(f, gzipped=True); fichiers += 1
    return fichiers, total

if __name__ == "__main__":
    nf, t = passer(sys.argv[1])
    print(nf, "pièces converties,", sum(t.values()), "entrées de palette")
