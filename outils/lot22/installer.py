# 1.76 : horloge de gare, voyant d'alerte, plaque de dédicace — textures, modèles, états, objets, butins, recettes
import sys, json, os, copy, math
sys.path.insert(0, '/home/claude/travail/lot21')
import m as M
import scene as SC
from PIL import Image
R = '/home/claude/airain-mod-create-integration/src/main/resources/'
AS = R + 'assets/airain/'; DA = R + 'data/airain/'
def ecrire(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1, ensure_ascii=False); open(p, 'a').write('\n')
# ---- textures propres
TEX = {'cadran16': 'station_clock_dial', 'acier': 'station_clock_hand', 'air_c': 'indicator_bar', 'air_s': 'indicator_rivet'}
M.TX['cadran16'].save(AS + 'textures/block/station_clock_dial.png')
M.TX['acier'].save(AS + 'textures/block/station_clock_hand.png')
M.TX['air_c'].save(AS + 'textures/block/indicator_bar.png'); M.TX['air_s'].save(AS + 'textures/block/indicator_rivet.png')
# verre du voyant en gris, teinté par l'entité selon la couleur de l'état
M.verre('f4f4f4', True).save(AS + 'textures/block/indicator_glass.png')
def nom_tex(t): return 'airain:block/' + TEX.get(t, t)
def modele(chemin, el, particule='airain:block/airain_band'):
    el = copy.deepcopy(el); tx = {}
    for e in el:
        e.pop('rotation', None)
        for f in e['faces'].values():
            t = f['texture'].lstrip('#'); tx[t] = nom_tex(t); f['uv'] = [round(v, 3) for v in f['uv']]
        e['from'] = [round(v, 3) for v in e['from']]; e['to'] = [round(v, 3) for v in e['to']]
        for k in ('from', 'to'): assert all(-16 <= v <= 32 for v in e[k]), (chemin, e[k])
    tx['particle'] = particule
    ecrire(AS + 'models/block/' + chemin + '.json', {'parent': 'block/block', 'textures': tx, 'elements': el})
def facing(mo, extra=''):
    return {('facing=%s%s' % (d, extra)): (dict(model=mo, y=y) if y else dict(model=mo)) for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}
def butin(n, copie=False):
    e = {'type': 'minecraft:item', 'name': 'airain:' + n}
    if copie: e['functions'] = [{'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['minecraft:custom_data']}]
    ecrire(DA + 'loot_table/blocks/' + n + '.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [e],
           'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
def objet(n, parent): ecrire(AS + 'models/item/' + n + '.json', {'parent': parent})
def recette(n, motif, cles, nb=1):
    ecrire(DA + 'recipe/' + n + '.json', {'type': 'minecraft:crafting_shaped', 'category': 'redstone', 'pattern': motif,
           'key': {k: {'item': v} for k, v in cles.items()}, 'result': {'id': 'airain:' + n, 'count': nb}})
# ---- horloge de gare : corps fixe (deux cadrans), aiguilles en pièces animées (face nord ; l'entité fait l'autre face)
corps = SC.horloge_c()
fixe = [e for e in corps if 'acier' not in {f['texture'].lstrip('#') for f in e['faces'].values()} and 'rotation' not in e]
# second cadran au sud
fixe.append(M.el((1.6, .6, 10), (14.4, 13.4, 10.2), 'cadran16', {'south': (0, 0, 16, 16)}, faces=['south']))
modele('station_clock', fixe)
ecrire(AS + 'blockstates/station_clock.json', {'variants': facing('airain:block/station_clock')})
objet('station_clock', 'airain:block/station_clock')
# aiguilles verticales (midi), pivot (8, 7) ; z de la face nord
UVp = {k: (0, 0, 16, 16) for k in ('north', 'south', 'east', 'west', 'up', 'down')}
w = .7; cx, cy, z = 8, 7, 5.4
modele('station_clock/hour', [M.el((cx - w / 2, cy - .64, z), (cx + w / 2, cy + 3.2, z + .25), 'acier', UVp),
                              M.el((cx - w, cy + 1.98, z), (cx + w, cy + 2.56, z + .25), 'acier', UVp)])
modele('station_clock/minute', [M.el((cx - w * .4, cy - 1.0, z - .25), (cx + w * .4, cy + 4.6, z), 'acier', UVp),
                                M.el((cx - w * .75, cy - 1.0, z - .25), (cx + w * .75, cy - .46, z), 'air_c', UVp),
                                M.el((cx - w * .8, cy - w * .8, z - .6), (cx + w * .8, cy + w * .8, z + .3), 'air_c', UVp)])
butin('station_clock')
recette('station_clock', [' C ', 'SDS', ' W '], {'C': 'airain:airain_chain', 'S': 'airain:airain_sheet', 'D': 'minecraft:clock', 'W': 'airain:airain_wire'})
# ---- voyant : socle, lunette, cage, rivets (fixe) ; globe en pièce teintée
v = SC.voyant('red', True)
glob = [e for e in v if any(f['texture'].lstrip('#').startswith('v_') for f in e['faces'].values())]
fixe = [e for e in v if e not in glob]
def au_sol(l):
    out = copy.deepcopy(l)
    for e in out:
        f, t_ = e['from'], e['to']; e['from'] = [f[0], 16 - t_[2], f[1]]; e['to'] = [t_[0], 16 - f[2], t_[1]]
        fs = e['faces']; n = {'up': fs.get('north'), 'down': fs.get('south'), 'north': fs.get('down'), 'south': fs.get('up'), 'east': fs.get('east'), 'west': fs.get('west')}
        e['faces'] = {k: x for k, x in n.items() if x}
        # uv : on reprend la face entière (textures unies ou petites pièces)
        for x in e['faces'].values(): x['uv'] = (0, 0, 16, 16)
    return out
for e in glob:
    for f in e['faces'].values(): f['texture'] = '#indicator_glass'
TEX['indicator_glass'] = 'indicator_glass'
modele('indicator_light_wall', fixe); modele('indicator_light_floor', au_sol(fixe))
modele('indicator_light/glass_wall', glob); modele('indicator_light/glass_floor', au_sol(glob))
vv = {}
for face in ('floor', 'wall'): vv.update(facing('airain:block/indicator_light_' + face, ',face=' + face))
ecrire(AS + 'blockstates/indicator_light.json', {'variants': vv})
# objet : le voyant mural avec un globe rouge allumé
it = copy.deepcopy(fixe) + copy.deepcopy(glob)
for e in it:
    for f in e['faces'].values():
        if f['texture'] == '#indicator_glass': f['texture'] = '#indicator_glass_red'
M.verre('e0402e', True).save(AS + 'textures/block/indicator_glass_red.png'); TEX['indicator_glass_red'] = 'indicator_glass_red'
modele('indicator_light_item', it); objet('indicator_light', 'airain:block/indicator_light_item')
butin('indicator_light', copie=True)
recette('indicator_light', [' G ', 'WRW', ' S '], {'G': 'minecraft:glass_pane', 'W': 'airain:airain_wire', 'R': 'minecraft:redstone_lamp', 'S': 'airain:airain_sheet'}, 2)
# ---- plaque de dédicace : dessinée par l'entité ; bloc sans modèle (particule), objet = plaque d'un bloc sans texte
P = M.plaque(1, [' '], 64, 32)
P.save(AS + 'textures/block/dedication_plaque.png')
TEX['dedication_plaque'] = 'dedication_plaque'
ecrire(AS + 'models/block/dedication_plaque.json', {'textures': {'particle': 'airain:block/airain_band'}})
ecrire(AS + 'blockstates/dedication_plaque.json', {'variants': {'': {'model': 'airain:block/dedication_plaque'}}})
modele('dedication_plaque_item', [M.el((0, 4, 15), (16, 12, 16), {'*': 'airain_band', 'north': 'dedication_plaque'}, UVp)])
ecrire(AS + 'models/item/dedication_plaque.json', {'parent': 'airain:block/dedication_plaque_item',
       'display': {'gui': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]}, 'fixed': {'rotation': [0, 180, 0], 'scale': [1, 1, 1]}}})
butin('dedication_plaque')
ecrire(DA + 'recipe/dedication_plaque.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building',
       'ingredients': [{'item': 'airain:airain_sheet'}, {'item': 'airain:airain_sheet'}, {'item': 'airain:airain_nugget'}, {'item': 'minecraft:ink_sac'}],
       'result': {'id': 'airain:dedication_plaque', 'count': 2}})
print('ok')
