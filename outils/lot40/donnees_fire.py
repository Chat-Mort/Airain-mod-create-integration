"""Lot 40 (1.94.0) : modèles, états, recettes, butins, étiquettes et noms des déclinaisons de la brique réfractaire,
et modèles raccordés des colonnes d'airain (8 blocs : 4 stades × cire). Idempotent.
Usage : python3 outils/lot40/donnees_fire.py <src/main/resources>"""
import json, os, sys

R = sys.argv[1].rstrip('/') + '/'
A = R + 'assets/airain/'
DA = R + 'data/airain/'

def ecrire(chemin, obj):
    os.makedirs(os.path.dirname(chemin), exist_ok=True)
    with open(chemin, 'w') as f: json.dump(obj, f, indent=1, ensure_ascii=False); f.write('\n')

def lire(chemin):
    with open(chemin) as f: return json.load(f)

def copier_modele(modele, ancien, nouveau, remplace):
    """Recopie un modèle/état existant en remplaçant des chaînes (noms de modèles et de textures)."""
    t = open(modele).read()
    for a, b in remplace: t = t.replace(a, b)
    return json.loads(t)

# ---- familles : (bloc plein, racine, texture, escaliers/dalle/muret, modèle du bloc double)
FAMILLES = [
    ('fire_bricks', 'fire_brick', 'fire_bricks', (1, 1, 1), 'airain:block/fire_bricks_none'),
    ('polished_fire_bricks', 'polished_fire_brick', 'polished_fire_bricks', (1, 1, 0), None),
    ('fire_brick_tiles', 'fire_brick_tile', 'fire_brick_tiles', (1, 1, 1), None),
]
PLEINS = ['polished_fire_bricks', 'fire_brick_tiles', 'cracked_fire_bricks', 'chiseled_fire_bricks']
nouveaux = []  # tous les nouveaux blocs (pioche, butin, objet)

for plein in PLEINS:
    ecrire(A + f'models/block/{plein}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'airain:block/{plein}'}})
    ecrire(A + f'blockstates/{plein}.json', {'variants': {'': {'model': f'airain:block/{plein}'}}})
    ecrire(A + f'models/item/{plein}.json', {'parent': f'airain:block/{plein}'})
    nouveaux.append(plein)

M = A + 'models/block/'
for plein, racine, tex, (esc, dal, mur), double in FAMILLES:
    rep = [('white_marble_bricks', '@@'), ('white_marble_brick', racine), ('@@', plein)]
    rep_tex = [('airain:block/' + plein, 'airain:block/' + tex)]
    pieces = []
    if esc: pieces += [('stairs', ['', '_inner', '_outer'])]
    if dal: pieces += [('slab', ['', '_top'])]
    if mur: pieces += [('wall', ['_post', '_side', '_side_tall', '_inventory'])]
    for piece, suff in pieces:
        for s in suff:
            m = copier_modele(M + f'white_marble_brick_{piece}{s}.json', None, None, rep + rep_tex)
            ecrire(M + f'{racine}_{piece}{s}.json', m)
        e = copier_modele(A + f'blockstates/white_marble_brick_{piece}.json', None, None, rep)
        if piece == 'slab':
            e['variants']['type=double']['model'] = double or f'airain:block/{plein}'
        ecrire(A + f'blockstates/{racine}_{piece}.json', e)
        item = f'airain:block/{racine}_wall_inventory' if piece == 'wall' else f'airain:block/{racine}_{piece}'
        ecrire(A + f'models/item/{racine}_{piece}.json', {'parent': item})
        nouveaux.append(f'{racine}_{piece}')

# ---- colonnes raccordées : gabarit = colonne de marbre blanc (12 modèles, états axis × bouts)
COMBIS = [('', '', ''), ('_top', '_top', '_upper'), ('_middle', '_middle', '_middle'), ('_bottom', '_bottom', '_lower')]
def colonne(nom, flanc, bout, suffixes):
    """flanc(s) -> nom de texture de flanc pour le suffixe d'état s ; bout = texture des extrémités."""
    for s_modele, _, s_tex in suffixes:
        for ax in 'xyz':
            m = lire(M + f'white_marble_pillar{s_modele}_{ax}.json')
            m['textures'] = {'particle': flanc(s_tex), 's': flanc(s_tex), 'h': flanc(s_tex) + '_horizontal', 'e': bout}
            ecrire(M + f'{nom}{s_modele}_{ax}.json', m)

def etats_colonne(bloc, modeles):
    e = lire(A + 'blockstates/white_marble_pillar.json')
    for v in e['variants'].values(): v['model'] = v['model'].replace('white_marble_pillar', modeles)
    ecrire(A + f'blockstates/{bloc}.json', e)
    ecrire(A + f'models/item/{bloc}.json', {'parent': f'airain:block/{modeles}_y'})

fp = [(a, b, b) for a, b, _ in COMBIS]
colonne('fire_brick_pillar', lambda s: 'airain:block/fire_brick_pillar' + s, 'airain:block/fire_brick_pillar_end', fp)
etats_colonne('fire_brick_pillar', 'fire_brick_pillar')
nouveaux.append('fire_brick_pillar')
for st in ('', 'exposed_', 'weathered_', 'oxidized_'):
    n = st + 'airain_pillar'
    colonne(n + '_c', lambda s, n=n: 'airain:block/' + n + s, 'airain:block/' + n + '_top', COMBIS)
    for cire in ('', 'waxed_'):
        etats_colonne(cire + n, n + '_c')

# ---- butins
for b in nouveaux:
    entree = {'type': 'minecraft:item', 'name': f'airain:{b}'}
    if b.endswith('_slab'):
        entree['functions'] = [{'function': 'minecraft:set_count', 'count': 2, 'conditions': [
            {'condition': 'minecraft:block_state_property', 'block': f'airain:{b}', 'properties': {'type': 'double'}}]}]
    ecrire(DA + f'loot_table/blocks/{b}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0,
        'entries': [entree], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

# ---- recettes : tailleur de pierre, établi pour la famille de base, four pour la brique fendue
RC = DA + 'recipe/materiaux/'
def taille(source, sortie, n=1):
    ecrire(RC + f'{sortie}_from_{source}_stonecutting.json', {'type': 'minecraft:stonecutting',
        'ingredient': {'item': f'airain:{source}'}, 'result': {'id': f'airain:{sortie}', 'count': n}})
def depuis(source, racine, esc, dal, mur):
    if esc: taille(source, racine + '_stairs')
    if dal: taille(source, racine + '_slab', 2)
    if mur: taille(source, racine + '_wall')
for plein, racine, _, (esc, dal, mur), _ in FAMILLES:
    depuis('fire_bricks', racine, esc, dal, mur)
    if plein != 'fire_bricks':
        taille('fire_bricks', plein); depuis(plein, racine, esc, dal, mur)
for p in ('chiseled_fire_bricks', 'fire_brick_pillar'): taille('fire_bricks', p)
def etabli(nom, motif, n):
    ecrire(RC + f'{nom}.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': motif,
        'key': {'B': {'item': 'airain:fire_bricks'}}, 'result': {'id': f'airain:{nom}', 'count': n}})
etabli('fire_brick_stairs', ['B  ', 'BB ', 'BBB'], 4)
etabli('fire_brick_slab', ['BBB'], 6)
etabli('fire_brick_wall', ['BBB', 'BBB'], 6)
ecrire(RC + 'cracked_fire_bricks_smelting.json', {'type': 'minecraft:smelting', 'category': 'blocks',
    'ingredient': {'item': 'airain:fire_bricks'}, 'result': {'id': 'airain:cracked_fire_bricks'}, 'experience': 0.1, 'cookingtime': 200})

# ---- étiquettes
def etiquette(chemin, valeurs):
    d = lire(chemin) if os.path.exists(chemin) else {'replace': False, 'values': []}
    for v in valeurs:
        if v not in d['values']: d['values'].append(v)
    ecrire(chemin, d)
T = R + 'data/minecraft/tags/'
etiquette(T + 'block/mineable/pickaxe.json', [f'airain:{b}' for b in nouveaux])
for k in ('stairs', 'slabs', 'walls'):
    v = [f'airain:{b}' for b in nouveaux if b.endswith('_' + k[:-1] if k != 'stairs' else '_stairs')]
    etiquette(T + f'block/{k}.json', v); etiquette(T + f'item/{k}.json', v)

# ---- noms
NOMS = {
    'fire_brick_stairs': ('Escalier en briques réfractaires', 'Fire Brick Stairs'),
    'fire_brick_slab': ('Dalle en briques réfractaires', 'Fire Brick Slab'),
    'fire_brick_wall': ('Muret en briques réfractaires', 'Fire Brick Wall'),
    'polished_fire_bricks': ('Réfractaire poli', 'Polished Fire Bricks'),
    'polished_fire_brick_stairs': ('Escalier en réfractaire poli', 'Polished Fire Brick Stairs'),
    'polished_fire_brick_slab': ('Dalle en réfractaire poli', 'Polished Fire Brick Slab'),
    'fire_brick_tiles': ('Carreaux réfractaires', 'Fire Brick Tiles'),
    'fire_brick_tile_stairs': ('Escalier en carreaux réfractaires', 'Fire Brick Tile Stairs'),
    'fire_brick_tile_slab': ('Dalle en carreaux réfractaires', 'Fire Brick Tile Slab'),
    'fire_brick_tile_wall': ('Muret en carreaux réfractaires', 'Fire Brick Tile Wall'),
    'cracked_fire_bricks': ('Briques réfractaires fendues', 'Cracked Fire Bricks'),
    'chiseled_fire_bricks': ('Réfractaire ciselé', 'Chiseled Fire Bricks'),
    'fire_brick_pillar': ('Colonne réfractaire', 'Fire Brick Pillar'),
}
assert set(NOMS) == set(nouveaux), set(nouveaux) ^ set(NOMS)
for i, lg in enumerate(('fr_fr', 'en_us')):
    p = A + f'lang/{lg}.json'
    d = lire(p)
    for b, n in NOMS.items(): d[f'block.airain.{b}'] = n[i]
    ecrire(p, d)
print(len(nouveaux), 'blocs :', ' '.join(nouveaux))
