# 1.77 : compteur de cadence, fontaine d'airain, bustes de l'Empereur et de la Grande Prêtresse, piédestal de marbre
import sys, json, os, copy
sys.path.insert(0, '/home/claude/travail/lot23')
import m23
from m23 import TX, B, UV, hx
from compteur import compteur
from fontaine import fontaine
import bustes4 as B4
import statue as ST
from PIL import Image
R = '/home/claude/airain-mod-create-integration/src/main/resources/'
AS = R + 'assets/airain/'; DA = R + 'data/airain/'
def ecrire(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1, ensure_ascii=False); open(p, 'a').write('\n')
# noms internes -> textures du jeu
TEX = {'noir': 'airain:block/industrial_dark', 'or': 'airain:block/bust_gold', 'or_s': 'airain:block/bust_gold_dark', 'statue': 'airain:block/statue_marble',
       'rouleaux': 'airain:block/cadence_meter_window', 'imperial': 'airain:models/armor/imperial', 'arcane': 'airain:models/armor/arcane',
       'echo': 'airain:models/armor/echo_headpieces', 't_emperor': 'airain:block/bust_emperor_head', 't_priestess': 'airain:block/bust_priestess_head',
       'eau': 'minecraft:block/water_still', 'jet': 'minecraft:block/water_flow'}
def nt(t): return TEX.get(t, 'airain:block/' + t)
os.makedirs(AS + 'textures/block', exist_ok=True)
TX['or'].save(AS + 'textures/block/bust_gold.png'); TX['or_s'].save(AS + 'textures/block/bust_gold_dark.png'); TX['statue'].save(AS + 'textures/block/statue_marble.png')
# fenêtre du compteur : verre sombre cerclé (l'entité y écrit le total et la cadence)
fen = Image.new('RGBA', (16, 16), hx('1b1a1c')); p = fen.load()
for i in range(16): p[i, 0] = p[i, 15] = p[0, i] = p[15, i] = (60, 58, 62, 255)
p[1, 1] = (80, 78, 84, 255)
fen.save(AS + 'textures/block/cadence_meter_window.png')
B4.TX['t_emperor'] = B4.tete('emperor'); B4.TX['t_emperor'].save(AS + 'textures/block/bust_emperor_head.png')
B4.TX['t_priestess'] = B4.tete('priestess'); B4.TX['t_priestess'].save(AS + 'textures/block/bust_priestess_head.png')
def modele(chemin, el, particule='airain:block/airain_band', rendu=None, teinte=()):
    el = copy.deepcopy(el); tx = {}
    for e in el:
        if 'rotation' in e:
            r = e['rotation']; assert r['angle'] in (-45, -22.5, 0, 22.5, 45), (chemin, r)
            r['origin'] = [round(v, 3) for v in r['origin']]
        for f in e['faces'].values():
            t = f['texture'].lstrip('#'); tx[t] = nt(t); f['uv'] = [round(v, 3) for v in f['uv']]
            if t in teinte: f['tintindex'] = 0
        e['from'] = [round(v, 3) for v in e['from']]; e['to'] = [round(v, 3) for v in e['to']]
        for k in ('from', 'to'): assert all(-16 <= v <= 32 for v in e[k]), (chemin, e[k])
    tx['particle'] = particule
    o = {'parent': 'block/block', 'textures': tx, 'elements': el}
    if rendu: o['render_type'] = rendu
    ecrire(AS + 'models/block/' + chemin + '.json', o)
    return len(el)
def facing4(mo, extra=''):
    return {('facing=%s%s' % (d, extra)).strip(','): (dict(model=mo, y=y) if y else dict(model=mo)) for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}
def butin(n):
    ecrire(DA + 'loot_table/blocks/' + n + '.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0,
           'entries': [{'type': 'minecraft:item', 'name': 'airain:' + n}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
def recette(n, motif, cles, nb=1, cat='building'):
    ecrire(DA + 'recipe/' + n + '.json', {'type': 'minecraft:crafting_shaped', 'category': cat, 'pattern': motif,
           'key': {k: {'item': v} for k, v in cles.items()}, 'result': {'id': 'airain:' + n, 'count': nb}})
# ---------------- compteur de cadence (avant = sortie, au nord ; entrée au sud)
c = compteur()
for e in c:
    for k, f in e['faces'].items():
        if f['texture'] == '#gauge_face': f['uv'] = (0, 0, 16, 16)
        if f['texture'] == '#rouleaux': f['uv'] = (0, 0, 16, 16)
n1 = modele('cadence_meter', c)
modele('cadence_meter/needle', [B((1.2, 8, 7.85), (1.3, 10.6, 8.15), 'noir')])
ecrire(AS + 'blockstates/cadence_meter.json', {'variants': {**facing4('airain:block/cadence_meter'),
       'facing=up': {'model': 'airain:block/cadence_meter', 'x': 270}, 'facing=down': {'model': 'airain:block/cadence_meter', 'x': 90}}})
ecrire(AS + 'models/item/cadence_meter.json', {'parent': 'airain:block/cadence_meter'})
butin('cadence_meter')
recette('cadence_meter', ['SCS', 'WGW', 'SCS'], {'S': 'airain:airain_sheet', 'C': 'create:copper_casing', 'W': 'airain:airain_wire', 'G': 'create:speedometer'}, 1, 'redstone')
# ---------------- fontaine : tout le modèle sur le bloc central (-16..32), les autres morceaux sont vides
f = fontaine()
for e in f:
    e['from'] = [e['from'][0] - 16, e['from'][1], e['from'][2] - 16]; e['to'] = [e['to'][0] - 16, e['to'][1], e['to'][2] - 16]
    if 'rotation' in e: o = e['rotation']['origin']; e['rotation']['origin'] = [o[0] - 16, o[1], o[2] - 16]
    for fa in e['faces'].values():
        if fa['texture'] in ('#eau', '#jet'): fa['uv'] = (0, 0, 16, 16)
coule = [e for e in f if any(fa['texture'] == '#jet' for fa in e['faces'].values())]
n2 = modele('airain_fountain', f, 'airain:block/polished_white_marble', 'minecraft:translucent', teinte=('eau', 'jet'))
modele('airain_fountain_off', [e for e in f if e not in coule], 'airain:block/polished_white_marble', 'minecraft:translucent', teinte=('eau', 'jet'))
ecrire(AS + 'models/block/airain_fountain_part.json', {'textures': {'particle': 'airain:block/polished_white_marble'}})
vf = {}
for part in range(10):
    for on in ('true', 'false'):
        mo = ('airain:block/airain_fountain' + ('' if on == 'true' else '_off')) if part == 4 else 'airain:block/airain_fountain_part'
        vf['flowing=%s,part=%d' % (on, part)] = {'model': mo}
ecrire(AS + 'blockstates/airain_fountain.json', {'variants': vf})
ecrire(AS + 'models/item/airain_fountain.json', {'parent': 'airain:block/airain_fountain_off', 'display': {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -1.5, 0], 'scale': [0.28, 0.28, 0.28]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.12, 0.12, 0.12]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.3, 0.3, 0.3]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.12, 0.12, 0.12]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.15, 0.15, 0.15]}}})
butin('airain_fountain')
# seul le centre rend l'objet
_p = DA + 'loot_table/blocks/airain_fountain.json'; _j = json.load(open(_p))
_j['pools'][0]['conditions'].append({'condition': 'minecraft:block_state_property', 'block': 'airain:airain_fountain', 'properties': {'part': '4'}}); ecrire(_p, _j)
recette('airain_fountain', ['MBM', 'PCP', 'MMM'], {'M': 'airain:polished_white_marble', 'B': 'minecraft:water_bucket', 'P': 'create:fluid_pipe', 'C': 'airain:white_marble_pillar'})
# ---------------- bustes et piédestal
for n, fn, mat in (('emperor_bust', B4.empereur4, 'minecraft:gold_ingot'), ('priestess_bust', B4.pretresse4, 'minecraft:amethyst_shard')):
    k = modele(n, fn(), 'airain:block/polished_white_marble')
    ecrire(AS + 'blockstates/' + n + '.json', {'variants': facing4('airain:block/' + n)})
    ecrire(AS + 'models/item/' + n + '.json', {'parent': 'airain:block/' + n})
    butin(n); recette(n, [' M ', 'MGM', 'BBB'], {'M': 'airain:polished_white_marble', 'G': mat, 'B': 'airain:polished_black_marble'})
    print(n, k, 'éléments')
ped = ST.statue_empereur()[:5]
modele('marble_pedestal', ped, 'airain:block/polished_white_marble')
ecrire(AS + 'blockstates/marble_pedestal.json', {'variants': facing4('airain:block/marble_pedestal')})
ecrire(AS + 'models/item/marble_pedestal.json', {'parent': 'airain:block/marble_pedestal'})
butin('marble_pedestal')
recette('marble_pedestal', ['CCC', ' P ', 'BBB'], {'C': 'airain:chiseled_white_marble', 'P': 'airain:white_marble_pillar', 'B': 'airain:polished_black_marble'})
# les textures d'armure servent aussi aux bustes : on les ajoute à l'atlas des blocs
ecrire(R + 'assets/minecraft/atlases/blocks.json', {'sources': [{'type': 'single', 'resource': 'airain:models/armor/' + t} for t in ('imperial', 'arcane', 'echo_headpieces')]})
print('compteur', n1, 'fontaine', n2)
