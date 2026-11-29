# Table du vitrier et grand vitrail : textures, modèles, états, objets, butin, recette, langues
import sys, json, os, copy
sys.path.insert(0, '/home/claude/travail/lot9'); sys.path.insert(0, '/home/claude/travail/lot17'); sys.path.insert(0, '/home/claude/travail/lot15')
import table3d as T3
from PIL import Image
R = '/home/claude/airain-mod-create-integration/src/main/resources/'
AS = R + 'assets/airain/'; DA = R + 'data/airain/'
def ecrire(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1, ensure_ascii=False)
# textures propres à la table (le reste : noyer et airain du pack)
for k, n in (('plateau', 'glaziers_table_top'), ('rouge', 'glaziers_table_glass_red'), ('bleu', 'glaziers_table_glass_blue'),
             ('jaune', 'glaziers_table_glass_yellow'), ('vert', 'glaziers_table_glass_green'), ('clair', 'glaziers_table_glass_clear')):
    T3.TX[k].save(AS + 'textures/block/' + n + '.png')
REF = dict(bois='furniture_wood', boisv='furniture_wood_vertical', air='airain_block', bande='airain_band', panneau='furniture_panel',
           plateau='glaziers_table_top', rouge='glaziers_table_glass_red', bleu='glaziers_table_glass_blue', jaune='glaziers_table_glass_yellow',
           vert='glaziers_table_glass_green', clair='glaziers_table_glass_clear')
el = copy.deepcopy(T3.modele()); tx = {}
for e in el:
    for f in e['faces'].values():
        t = f['texture'].lstrip('#'); tx[t] = 'airain:block/' + REF[t]; f['uv'] = [round(v, 3) for v in f['uv']]
    e['from'] = [round(v, 3) for v in e['from']]; e['to'] = [round(v, 3) for v in e['to']]
    if any(f['texture'] == '#plateau' for f in e['faces'].values()): e['neoforge_data'] = {'block_light': 12}   # plateau éclairé
tx['particle'] = 'airain:block/furniture_wood'
ecrire(AS + 'models/block/glaziers_table.json', {'parent': 'block/block', 'textures': tx, 'elements': el})
ecrire(AS + 'blockstates/glaziers_table.json', {'variants': {('facing=' + d): (dict(model='airain:block/glaziers_table', y=y) if y else dict(model='airain:block/glaziers_table'))
       for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
ecrire(AS + 'models/item/glaziers_table.json', {'parent': 'airain:block/glaziers_table'})
ecrire(DA + 'loot_table/blocks/glaziers_table.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0,
       'entries': [{'type': 'minecraft:item', 'name': 'airain:glaziers_table'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
ecrire(DA + 'recipe/glaziers_table.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['GGG', 'SLS', 'P P'],
       'key': {'G': {'item': 'minecraft:glass_pane'}, 'S': {'item': 'airain:airain_sheet'}, 'L': {'item': 'minecraft:redstone_lamp'}, 'P': {'item': 'minecraft:dark_oak_planks'}},
       'result': {'id': 'airain:glaziers_table', 'count': 1}})
t = json.load(open(R + 'data/minecraft/tags/block/mineable/axe.json'))
if 'airain:glaziers_table' not in t['values']: t['values'].append('airain:glaziers_table')
ecrire(R + 'data/minecraft/tags/block/mineable/axe.json', t)
# grand vitrail : bloc sans géométrie (dessiné par son entité), icône d'objet : petite baie cintrée
ecrire(AS + 'models/block/stained_glass_window.json', {'textures': {'particle': 'airain:block/leaded_glass/red_diamond'}})
ecrire(AS + 'blockstates/stained_glass_window.json', {'variants': {('facing=' + d): {'model': 'airain:block/stained_glass_window'} for d in ('north', 'east', 'south', 'west')}})
from PIL import Image as I
ic = I.new('RGBA', (16, 16)); p = ic.load()
G = [(0xff, 0xf0, 0xc4), (0xe1, 0xba, 0x6e), (0xa8, 0x76, 0x3c), (0x5a, 0x3a, 0x1e)]
cols = {'r': (0xb0, 0x2e, 0x26, 230), 'b': (0x3c, 0x44, 0xaa, 230), 'y': (0xfe, 0xd8, 0x3d, 230), 'w': (0xea, 0xf2, 0xf4, 220), 'o': (0xf0, 0x8a, 0x1c, 230)}
dessin = ["....LLLLLLLL....",
          "..LLwwwwwwwwLL..",
          ".LwwwyyyyyywwwL.",
          ".LwwyyooooyywwL.",
          "LwwyoorrroooyywL",
          "LbbyorrrrrroybbL",
          "LbbyorrrrrroybbL",
          "LbbyoorrrroeybbL",
          "LbbbyyoooooybbbL",
          "LbbbbyyyyyybbbbL",
          "LrrrbbbbbbbbrrrL",
          "LrrrrbbbbbbrrrrL",
          "LrrrrrbbbbrrrrrL",
          "LrrrrrrbbrrrrrrL",
          "LrrrrrrrrrrrrrrL",
          "LLLLLLLLLLLLLLLL"]
for y, l in enumerate(dessin):
    for x, c in enumerate(l):
        if c == 'L': p[x, y] = G[1] + (255,) if (x + y) % 5 else G[2] + (255,)
        elif c == 'e': p[x, y] = cols['o']
        elif c != '.': p[x, y] = cols[c]
for x in range(16):
    if p[x, 15][3]: p[x, 15] = G[3] + (255,)
ic.save(AS + 'textures/item/stained_glass_window.png')
ecrire(AS + 'models/item/stained_glass_window.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'airain:item/stained_glass_window'}})
# langues
FR = {"block.airain.glaziers_table": "Table du vitrier", "item.airain.stained_glass_window": "Grand vitrail", "block.airain.stained_glass_window": "Grand vitrail",
 "airain.vitrier.couches": "Couches", "airain.vitrier.scenes": "Scènes", "airain.vitrier.ajouter": "+ Ajouter une couche  (%s/%s)",
 "airain.vitrier.couleurs": "Couleurs", "airain.vitrier.largeur": "Largeur", "airain.vitrier.hauteur": "Hauteur",
 "airain.vitrier.vitres": "Vitres", "airain.vitrier.pepites": "Pépites d'airain",
 "airain.vitrail.taille": "Baie de %s × %s blocs", "airain.vitrail.couches": "%s couches", "airain.vitrail.vierge": "À composer à la table du vitrier",
 "airain.vitrail.place": "Il faut une baie libre de %s × %s blocs, à droite et au-dessus de la case visée"}
EN = {"block.airain.glaziers_table": "Glazier's Table", "item.airain.stained_glass_window": "Stained Glass Window", "block.airain.stained_glass_window": "Stained Glass Window",
 "airain.vitrier.couches": "Layers", "airain.vitrier.scenes": "Scenes", "airain.vitrier.ajouter": "+ Add layer  (%s/%s)",
 "airain.vitrier.couleurs": "Colours", "airain.vitrier.largeur": "Width", "airain.vitrier.hauteur": "Height",
 "airain.vitrier.vitres": "Glass panes", "airain.vitrier.pepites": "Airain nuggets",
 "airain.vitrail.taille": "%s × %s block window", "airain.vitrail.couches": "%s layers", "airain.vitrail.vierge": "Design it at the glazier's table",
 "airain.vitrail.place": "Needs a free %s × %s area, to the right of and above the targeted spot"}
MOT = {"field": ("Fond", "Field"), "border": ("Bordure", "Border"), "cross": ("Croix", "Cross"), "saltire": ("Sautoir", "Saltire"),
 "rhombus": ("Losange", "Lozenge"), "roundel": ("Disque", "Roundel"), "medallion": ("Médaillon", "Medallion"), "chevron": ("Chevron", "Chevron"),
 "pales": ("Pals", "Pales"), "chief": ("Chef", "Chief"), "base": ("Base", "Base"), "per_pale": ("Parti", "Per pale"), "per_fess": ("Coupé", "Per fess"),
 "bend": ("Bande", "Bend"), "gear": ("Rouage", "Gear"), "crown": ("Couronne", "Crown"), "flame": ("Flamme", "Flame"), "hammers": ("Marteaux", "Hammers"),
 "star": ("Étoile", "Star"), "twin_gears": ("Double rouage", "Twin gears"), "airship": ("Dirigeable", "Airship")}
SC = {"gear": ("Rouage impérial", "Imperial gear"), "crown": ("Couronne", "Crown"), "flame": ("Flamme du fourneau", "Furnace flame"),
 "engineer": ("Ingénieur", "Engineer"), "star": ("Étoile à huit branches", "Eight-point star"), "twin_gears": ("Double rouage", "Twin gears"), "airship": ("Dirigeable", "Airship")}
for k, (f, e) in MOT.items(): FR['airain.vitrail.motif.' + k] = f; EN['airain.vitrail.motif.' + k] = e
for k, (f, e) in SC.items(): FR['airain.vitrail.scene.' + k] = f; EN['airain.vitrail.scene.' + k] = e
for f, d in (('assets/airain/lang/fr_fr.json', FR), ('assets/airain/lang/en_us.json', EN)):
    t = open(R + f, encoding='utf-8').read(); j = json.loads(t)
    add = ''.join(',\n %s: %s' % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in d.items() if k not in j)
    t = t.rstrip()[:-1].rstrip() + add + '\n}\n'
    # livre de l'ingénieur : la table dans le chapitre des vitraux
    a, b = (('@airain:red_square_leaded_glass Losanges ↔ carreaux', '@airain:red_square_leaded_glass Losanges ↔ carreaux\\n@airain:glaziers_table Table du vitrier : grands vitraux')
            if 'fr_fr' in f else ('@airain:red_square_leaded_glass Diamond ↔ square', '@airain:red_square_leaded_glass Diamond ↔ square\\n@airain:glaziers_table Glazier\'s table: large windows'))
    if 'glaziers_table Table' not in t and "glaziers_table Glazier" not in t: t = t.replace(a, b, 1)
    json.loads(t); open(R + f, 'w', encoding='utf-8').write(t)
print('ok')
