# Rendu isométrique texturé d'une structure .nbt (diagnostic des plans décoratifs).
# usage: python3 iso.py fichier.nbt sortie.png [rot 0..3] [T]
import sys, os, json, math, functools
import numpy as np
from PIL import Image
sys.path.insert(0, "/home/user/sv/outils/lot30")
from lire_nbt import vers_json

MOD = "/home/user/airain-mod-create-integration/src/main/resources/assets/airain"
VAN = "/home/user/mc/assets/minecraft/textures/block"

def png(chemin):
    if not os.path.exists(chemin): return None
    im = Image.open(chemin).convert("RGBA")
    w = im.width
    return np.asarray(im.crop((0, 0, w, w)).resize((16, 16), Image.NEAREST)).astype(np.float32) / 255

def tex_ref(ref):
    ns, p = (ref.split(":") + [""])[:2] if ":" in ref else ("minecraft", ref)
    if ns == "minecraft": return png(os.path.join(VAN, p.split("/")[-1] + ".png"))
    base = MOD if ns == "airain" else None
    if base is None: return None
    return png(os.path.join(base, "textures", p + ".png"))

def modele(ref, prof=0):
    ns, p = ref.split(":") if ":" in ref else ("minecraft", ref)
    if ns != "airain" or prof > 5: return {}
    f = os.path.join(MOD, "models", p + ".json")
    if not os.path.exists(f): return {}
    m = json.load(open(f))
    t = {}
    if "parent" in m: t.update(modele(m["parent"], prof + 1))
    t.update(m.get("textures", {}))
    return t

def textures_modele(nom):
    f = os.path.join(MOD, "blockstates", nom + ".json")
    if not os.path.exists(f): return {}
    b = json.load(open(f))
    if "variants" in b:
        v = list(b["variants"].values())[0]
    else:
        v = b["multipart"][0]["apply"]
    if isinstance(v, list): v = v[0]
    t = modele(v["model"])
    for _ in range(4):
        t = {k: (t.get(v[1:], v) if isinstance(v, str) and v.startswith("#") else v) for k, v in t.items()}
    return t

TEINTE = {"grass_block_top": (0.55, 0.78, 0.35), "leaves": (0.45, 0.7, 0.3), "water": (0.25, 0.45, 0.85), "fern": (0.5, 0.75, 0.35),
          "short_grass": (0.5, 0.75, 0.35)}

def teinte(a, nom):
    for k, c in TEINTE.items():
        if k in nom and "azalea" not in nom:
            a = a.copy(); a[..., :3] *= np.array(c, np.float32); return a
    return a

BASES = [("_brick_stairs", "_bricks"), ("_brick_slab", "_bricks"), ("_tile_stairs", "_tiles"), ("_tile_slab", "_tiles"), ("_shingle_stairs", "_shingles"),
         ("_shingle_slab", "_shingles"), ("_stairs", ""), ("_slab", ""), ("_wall", "")]

@functools.lru_cache(None)
def textures(nom_complet):
    ns, nom = nom_complet.split(":")
    if nom == "airain_rack":
        f = png(f"{MOD}/textures/block/airain_beam_flange.png")
        a = np.zeros((16, 16, 4), np.float32); a[..., :3] = (0.16, 0.13, 0.11); a[..., 3] = 1
        a[0:2] = f[0:2]; a[14:16] = f[14:16]; a[:, 0:2] = f[:, 0:2]; a[:, 14:16] = f[:, 14:16]
        for (y0, x0) in ((4, 3), (4, 8), (9, 5), (9, 10)): a[y0:y0 + 3, x0:x0 + 3, :3] = (0.78, 0.6, 0.3)
        return f, a
    ALIAS = {"create:depot": "minecraft:smooth_stone", "create:mechanical_press": "minecraft:iron_block", "create:track": "minecraft:rail",
             "create:blaze_burner": "minecraft:blast_furnace", "create:encased_fan": "minecraft:iron_block", "create:fluid_tank": "minecraft:copper_block", "create:fluid_pipe": "minecraft:copper_block", "create:mechanical_pump": "minecraft:copper_block", "create:belt": "minecraft:black_concrete", "create:shaft": "minecraft:andesite", "create:cogwheel": "minecraft:spruce_planks", "create:large_cogwheel": "minecraft:spruce_planks", "create:steam_engine": "minecraft:iron_block", "create:brass_funnel": "minecraft:gold_block", "airain:molten_airain": "minecraft:lava", "create:andesite_casing": "minecraft:spruce_planks", "create:industrial_iron_block": "minecraft:iron_block", "create:framed_glass": "minecraft:glass", "create:gearbox": "minecraft:spruce_planks", "create:crushing_wheel": "minecraft:polished_andesite", "create:water_wheel": "minecraft:stripped_spruce_log", "create:chute": "minecraft:iron_block", "create:andesite_funnel": "minecraft:andesite", "create:mechanical_bearing": "minecraft:spruce_planks", "airain:airain_gutter": "minecraft:smooth_stone_slab", "create:gearshift": "minecraft:spruce_planks", "minecraft:stone_brick_wall": "minecraft:stone_bricks", "airain:tool_board": "minecraft:spruce_planks", "airain:imperial_chair": "minecraft:dark_oak_planks",
             "create:mechanical_mixer": "minecraft:iron_block", "create:basin": "minecraft:cauldron", "create:spout": "minecraft:copper_block", "create:windmill_bearing": "minecraft:spruce_planks",
             "create:white_sail": "minecraft:white_wool", "create:sail_frame": "minecraft:stripped_spruce_log", "create:large_water_wheel": "minecraft:stripped_spruce_log", "create:item_drain": "minecraft:iron_block",
             "create:hose_pulley": "minecraft:copper_block", "airain:refinery_core": "airain:chiseled_airain", "create:brass_casing": "minecraft:gold_block", "create:copper_casing": "minecraft:copper_block",
             "create:fluid_valve": "minecraft:copper_block", "create:smart_fluid_pipe": "minecraft:copper_block", "create:encased_chain_drive": "minecraft:spruce_planks", "minecraft:campfire": "minecraft:campfire_log_lit", "minecraft:brick_slab": "minecraft:bricks", "create:sail_frame": "minecraft:stripped_spruce_log",
             "create:track_station": "airain:chiseled_airain", "create:display_board": "minecraft:black_concrete", "create:small_bogey": "minecraft:iron_block",
             "create:railway_casing": "minecraft:deepslate_tiles", "create:track_signal": "minecraft:redstone_lamp", "create:portable_storage_interface": "minecraft:smooth_stone",
             "create:controls": "minecraft:lectern", "create:display_link": "minecraft:iron_block", "create:andesite_encased_shaft": "minecraft:spruce_planks",
             "airain:marshalling_yard_core": "airain:chiseled_airain", "airain:airain_lattice_girder": "airain:airain_beam"}
    if nom_complet in ALIAS: ns, nom = ALIAS[nom_complet].split(":")
    cands = [nom]
    for bois in ("spruce", "dark_oak", "oak", "birch", "jungle", "acacia", "mangrove", "cherry"):
        if nom.startswith(bois + "_") and any(nom.endswith(k) for k in ("_stairs", "_slab", "_fence", "_fence_gate")): cands.append(bois + "_planks")
    for a, b in BASES:
        if nom.endswith(a): cands.append(nom[: -len(a)] + b)
    haut = cote = None
    if ns == "airain":
        t = textures_modele(nom)
        for k in ("top", "end", "all", "texture", "front", "side", "particle"):
            if k in t and haut is None: haut = tex_ref(t[k])
        for k in ("side", "all", "texture", "front", "particle"):
            if k in t and cote is None: cote = tex_ref(t[k])
        if haut is None and t:
            for v in t.values():
                if isinstance(v, str) and not v.startswith("#"):
                    if haut is None: haut = tex_ref(v)
        for c in cands:
            haut = haut if haut is not None else png(f"{MOD}/textures/block/{c}.png")
            cote = cote if cote is not None else png(f"{MOD}/textures/block/{c}.png")
    else:
        if nom == "water": haut = cote = png(f"{VAN}/water_still.png")
        if nom == "lava": haut = cote = png(f"{MOD}/textures/block/molten_airain_still.png")
        for c in cands:
            for suf in ("_top", "", "_side"):
                if haut is None: haut = png(f"{VAN}/{c}{suf}.png")
            for suf in ("_side", "", "_top"):
                if cote is None: cote = png(f"{VAN}/{c}{suf}.png")
            if nom == "grass_block": cote = png(f"{VAN}/grass_block_side.png")
            if nom.startswith("large_fern"): haut = cote = png(f"{VAN}/large_fern_top.png")
    if haut is None: haut = cote
    if cote is None: cote = haut
    if haut is None:
        haut = cote = np.full((16, 16, 4), (1, 0, 1, 1), np.float32)
    return teinte(haut, nom + ("_top" if nom == "grass_block" else "")), teinte(cote, nom if nom != "grass_block" else "x")

# ---------------------------------------------------------------- formes (boîtes en fraction de bloc) et types
def forme(s):
    n = s.split("[")[0].split(":")[1]
    p = s[s.find("[") + 1:-1] if "[" in s else ""
    if n.endswith("_slab"): return ("boite", (0, 0.5, 0, 1, 1, 1) if "type=top" in p else ((0, 0, 0, 1, 1, 1) if "double" in p else (0, 0, 0, 1, 0.5, 1)))
    if n in ("water", "molten_airain"): return ("boite", (0, 0, 0, 1, 0.88, 1))
    if n in ("fluid_pipe", "shaft", "smart_fluid_pipe"): return ("boite", (0.3, 0.3, 0.3, 0.7, 0.7, 0.7)) if n == "shaft" and "axis=y" not in p else ("boite", (0.3, 0, 0.3, 0.7, 1, 0.7))
    if n == "belt": return ("boite", (0, 0, 0.1, 1, 0.3, 0.9))
    if n in ("cogwheel", "large_cogwheel"): return ("boite", (0.05, 0.35, 0.05, 0.95, 0.65, 0.95)) if "axis=y" in p else ("boite", (0.05, 0.05, 0.35, 0.95, 0.95, 0.65))
    if any(k in n for k in ("hazard_stripes", "floor_line", "floor_arrow", "carpet")): return ("boite", (0, 0, 0, 1, 0.06, 1))
    if any(k in n for k in ("tulip", "allium", "cornflower", "daisy", "poppy", "bluet", "fern", "orchid", "lily_of", "short_grass")) or n in ("azalea", "flowering_azalea"):
        return ("croix", None)
    if n == "airain_lamppost":
        return ("boite", (0.25, 0, 0.25, 0.75, 1, 0.75)) if "top=true" in p else ("boite", (0.4, 0, 0.4, 0.6, 1, 0.6))
    if any(k in n for k in ("lantern", "pendant_lamp")): return ("boite", (0.3, 0.1, 0.3, 0.7, 0.7, 0.7))
    if any(k in n for k in ("chain", "lightning_rod", "signpost")): return ("boite", (0.44, 0, 0.44, 0.56, 1, 0.56))
    if any(k in n for k in ("railing", "fence", "_bars", "glass_pane")): return ("boite", (0.4, 0, 0.4, 0.6, 1, 0.6))
    if n == "airain_gutter": return ("boite", (0, 0.55, 0.25, 1, 0.95, 0.75)) if "axis=x" in p else ("boite", (0.25, 0.55, 0, 0.75, 0.95, 1))
    if n in ("airain_downpipe",): return ("boite", (0.35, 0, 0.35, 0.65, 1, 0.65))
    if n in ("airain_air_vent", "airain_wall_lamp", "indicator_light", "knife_switch", "cadence_meter", "airain_gauge", "airain_sign_plate", "enamel_board", "tool_board"): return ("boite", (0.2, 0.2, 0.2, 0.8, 0.8, 0.8))
    if n in ("airain_pipe", "airain_pipe_valve", "airain_air_duct"): return ("boite", (0.25, 0.25, 0.25, 0.75, 0.75, 0.75))
    if n == "airain_support": return ("boite", (0.35, 0, 0.35, 0.65, 1, 0.65))
    if n.endswith("catwalk"): return ("boite", (0, 0.8, 0, 1, 1, 1))
    if "bench" in n: return ("boite", (0.1, 0, 0.1, 0.9, 0.55, 0.9))
    if "stool" in n: return ("boite", (0.3, 0, 0.3, 0.7, 0.5, 0.7))
    if "decorated_pot" in n: return ("boite", (0.15, 0, 0.15, 0.85, 0.9, 0.85))
    if "station_clock" in n: return ("boite", (0.2, 0.1, 0.2, 0.8, 0.9, 0.8))
    if any(k in n for k in ("banner", "plaque", "window", "ladder", "duty_board")): return ("boite", (0.1, 0.05, 0.1, 0.9, 0.95, 0.9))
    if n == "small_bogey": return ("boite", (0.1, 0, 0.1, 0.9, 0.55, 0.9))
    if n == "airain_lattice_girder": return ("boite", (0.2, 0, 0.2, 0.8, 1, 0.8)) if "axis=y" in p else (("boite", (0, 0.2, 0.2, 1, 0.8, 0.8)) if "axis=x" in p else ("boite", (0.2, 0.2, 0, 0.8, 0.8, 1)))
    if n == "track_signal": return ("boite", (0.3, 0, 0.3, 0.7, 1, 0.7))
    if n == "display_board": return ("boite", (0, 0, 0.35, 1, 1, 0.65)) if ("facing=north" in p or "facing=south" in p) else ("boite", (0.35, 0, 0, 0.65, 1, 1))
    if "track" in n: return ("boite", (0, 0, 0, 1, 0.12, 1))
    if "glass_roof" in n: return ("boite", (0, 0, 0, 1, 0.2, 1))
    if "pedestal" in n: return ("boite", (0.15, 0, 0.15, 0.85, 1, 0.85))
    if n == "airain_pillar": return ("boite", (0.2, 0, 0.2, 0.8, 1, 0.8))
    return ("boite", (0, 0, 0, 1, 1, 1))

TRANSP = ("glass", "skylight", "glass_roof")

def projeter(x, y, z, T):
    return (x - z) * T, (x + z) * T / 2 - y * T

@functools.lru_cache(None)
def sprite(s, T):
    """Image RGBA du bloc posé en (0,0,0) et décalage (ox, oy) de son origine écran."""
    kind, b = forme(s)
    haut, cote = textures(s.split("[")[0])
    if "create:track[" in s and "shape=xo" in s: haut = np.rot90(haut).copy()
    if s.startswith("create:display_board"):
        cote = cote.copy(); cote[5:7, 2:14, :3] = (0.95, 0.8, 0.3); cote[10:12, 2:12, :3] = (0.95, 0.8, 0.3)
    W, H = 2 * T + 2, 2 * T + 2
    ox, oy = T + 1, T + 1      # le coin (0,0,0) projeté (u=0, v=0) se place en (ox, oy + T) -> on décale pour couvrir y ∈ [0,1]
    img = np.zeros((H, W, 4), np.float32)
    ys, xs = np.mgrid[0:H, 0:W].astype(np.float32) + 0.5
    u = (xs - ox) / T; v = (ys - oy) / T   # v = (x+z)/2 - y
    if kind == "croix":
        # billboard vertical : plan x = z (diagonale)
        # sur le plan x=z : u = 0 ... trop fin ; on fait le plan perpendiculaire à l'écran : x + z = 1
        X = (u + 1) / 2; Z = 1 - X; Y = 0.5 - v
        ok = (X >= 0) & (X <= 1) & (Y >= 0) & (Y <= 1)
        tx = np.clip((X * 16).astype(int), 0, 15); ty = np.clip(((1 - Y) * 16).astype(int), 0, 15)
        c = cote[ty, tx]; m = ok & (c[..., 3] > 0.3)
        img[m] = c[m]
        return Image.fromarray((img * 255).astype(np.uint8)), ox, oy
    x0, y0, z0, x1, y1, z1 = b
    alpha = 0.5 if any(k in s for k in TRANSP) else 1.0
    # face sud (z = z1)
    X = u + z1; Y = (X + z1) / 2 - v
    ok = (X >= x0) & (X <= x1) & (Y >= y0) & (Y <= y1)
    tx = np.clip((X * 16).astype(int), 0, 15); ty = np.clip(((1 - Y) * 16).astype(int), 0, 15)
    c = cote[ty, tx].copy(); c[..., :3] *= 0.78; m = ok & (c[..., 3] > 0.3)
    img[m] = c[m]
    # face est (x = x1)
    Z = x1 - u; Y = (x1 + Z) / 2 - v
    ok = (Z >= z0) & (Z <= z1) & (Y >= y0) & (Y <= y1)
    tx = np.clip(((1 - Z) * 16).astype(int), 0, 15); ty = np.clip(((1 - Y) * 16).astype(int), 0, 15)
    c = cote[ty, tx].copy(); c[..., :3] *= 0.62; m = ok & (c[..., 3] > 0.3)
    img[m] = c[m]
    # dessus (y = y1)
    S = 2 * (v + y1); X = (S + u) / 2; Z = (S - u) / 2
    ok = (X >= x0) & (X <= x1) & (Z >= z0) & (Z <= z1)
    tx = np.clip((X * 16).astype(int), 0, 15); tz = np.clip((Z * 16).astype(int), 0, 15)
    c = haut[tz, tx].copy(); m = ok & (c[..., 3] > 0.3)
    img[m] = c[m]
    img[..., 3] = np.where(img[..., 3] > 0, alpha, 0)
    return Image.fromarray((img * 255).astype(np.uint8)), ox, oy

def tourner(B, SX, SZ, rot):
    if rot == 0: return B, SX, SZ
    R = {}
    for (x, y, z), s in B.items():
        if rot == 1: R[(SZ - 1 - z, y, x)] = s
        elif rot == 2: R[(SX - 1 - x, y, SZ - 1 - z)] = s
        else: R[(z, y, SX - 1 - x)] = s
    return (R, SZ, SX) if rot in (1, 3) else (R, SX, SZ)

def _bbox(can):
    a = np.asarray(can.convert("RGB")).astype(int); fond = np.array([196, 214, 232])
    m = (np.abs(a - fond).sum(-1) > 6) & (a.sum(-1) > 0); ys, xs = np.where(m)
    return (max(xs.min() - 10, 0), max(ys.min() - 10, 0), min(xs.max() + 10, a.shape[1]), min(ys.max() + 10, a.shape[0]))

def rendre(nbt, sortie, rot=0, T=12, coupe=None, zmax=None, notes=()):
    d = vers_json(nbt)
    SX, SY, SZ = d["size"]
    B = {tuple(map(int, k.split(","))): v for k, v in d["blocks"].items()}
    B = {p: s for p, s in B.items() if s.split("[")[0] not in ("minecraft:air", "minecraft:structure_void", "minecraft:cave_air")}
    B, SX, SZ = tourner(B, SX, SZ, rot)
    if coupe is not None: B = {p: s for p, s in B.items() if (p[1] < coupe and (zmax is None or p[2] < zmax)) or p[1] == 0}
    plein = {p for p, s in B.items() if forme(s) == ("boite", (0, 0, 0, 1, 1, 1)) and not any(k in s for k in TRANSP)}
    # terrain autour
    M = 4
    for x in range(-M, SX + M):
        for z in range(-M, SZ + M):
            if not (0 <= x < SX and 0 <= z < SZ): B[(x, 0, z)] = "minecraft:grass_block"; plein.add((x, 0, z))
    W = int((SX + SZ + 2 * M) * T + 4 * T)
    Hh = int(((SX + SZ + 2 * M) / 2 + SY) * T + 4 * T)
    can = Image.new("RGBA", (W, Hh), (196, 214, 232, 255))
    ox0 = (SZ + M) * T + 2 * T; oy0 = SY * T + 2 * T + M * T
    for (x, y, z) in sorted(B, key=lambda p: (p[0] + p[1] + p[2], p[1])):
        if all(q in plein for q in ((x + 1, y, z), (x, y + 1, z), (x, y, z + 1))): continue
        im, ox, oy = sprite(B[(x, y, z)], T)
        u, v = projeter(x, y, z, T)
        can.alpha_composite(im, (int(ox0 + u - ox), int(oy0 + v - oy)))
    from PIL import ImageDraw, ImageFont
    dr = ImageDraw.Draw(can); fo = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 15)
    for (x, y, z, t) in notes:
        u, v = projeter(x + 0.5, y + 1, z + 0.5, T); px, py = ox0 + u, oy0 + v
        tw = dr.textlength(t, font=fo); bx, by = px - tw / 2, py - 60
        dr.line((px, py, px, by + 20), fill=(30, 20, 10), width=2)
        dr.rectangle((bx - 6, by - 2, bx + tw + 6, by + 20), fill=(255, 250, 235), outline=(30, 20, 10), width=2)
        dr.text((bx, by), t, fill=(30, 20, 10), font=fo)
    can = can.crop(_bbox(can))
    can.convert("RGB").save(sortie)
    return sortie

if __name__ == "__main__":
    rendre(sys.argv[1], sys.argv[2], int(sys.argv[3]) if len(sys.argv) > 3 else 0, int(sys.argv[4]) if len(sys.argv) > 4 else 12, int(sys.argv[5]) if len(sys.argv) > 5 else None)
