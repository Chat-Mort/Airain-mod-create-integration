# 1.74 : salle de contrôle et atelier — modèles, pièces animées, états, objets, butins, recettes, étiquettes, langues
import sys, json, os, copy
src = open('/home/claude/travail/lot19/v2.py').read().split("W = Image.new")[0]
G = {}; exec(src, G)
R = '/home/claude/airain-mod-create-integration/src/main/resources/'
AS = R + 'assets/airain/'; DA = R + 'data/airain/'
def ecrire(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1, ensure_ascii=False)
# textures propres (le reste vient du pack)
PROPRES = {'acier': 'industrial_steel', 'noir': 'industrial_dark', 'eteint': 'industrial_lamp_off'}
for k, n in PROPRES.items(): G['TX'][k].save(AS + 'textures/block/' + n + '.png')
def nom_tex(t): return 'airain:block/' + PROPRES.get(t, t)
def modele(chemin, el, particule='airain:block/airain_band', lumineux=('lamp_red_glass', 'lamp_warm'), rt=None):
    el = copy.deepcopy(el); tx = {}
    for e in el:
        for f in e['faces'].values():
            t = f['texture'].lstrip('#'); tx[t] = nom_tex(t); f['uv'] = [round(v, 3) for v in f['uv']]
        e['from'] = [round(v, 3) for v in e['from']]; e['to'] = [round(v, 3) for v in e['to']]
        if any(f['texture'].lstrip('#') in lumineux for f in e['faces'].values()): e['neoforge_data'] = {'block_light': 15}
        for k in ('from', 'to'):
            assert all(-16 <= v <= 32 for v in e[k]), (chemin, e[k])
    tx['particle'] = particule
    o = {'parent': 'block/block', 'textures': tx, 'elements': el}
    if rt: o['render_type'] = rt
    ecrire(AS + 'models/block/' + chemin + '.json', o)
def facing(m, extra=''):
    return {('facing=%s%s' % (d, extra)): (dict(model=m, y=y) if y else dict(model=m)) for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}
def butin(n, copie=False):
    e = {'type': 'minecraft:item', 'name': 'airain:' + n}
    if copie: e['functions'] = [{'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['minecraft:custom_data']}]
    ecrire(DA + 'loot_table/blocks/' + n + '.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [e],
           'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
def objet(n, parent, display=None):
    o = {'parent': parent}
    if display: o['display'] = display
    ecrire(AS + 'models/item/' + n + '.json', o)

# ---- pupitre : modèle fixe découpé en trois blocs (sans manettes ni voyants allumés : dessinés par l'entité)
def pupitre_fixe():
    el = G['pupitre'](curs=(0,) * 6)
    garde = []
    for e in el:
        tex = {f['texture'].lstrip('#') for f in e['faces'].values()}
        if 'sign_plain' in tex: continue                                   # poignées
        if e['from'][1] >= 11.5 and e['to'][1] >= 13 and 'airain_block' in tex and (e['to'][0] - e['from'][0]) < 1: continue   # tiges
        garde.append(e)
    return garde
el = pupitre_fixe()
for p in range(3):
    part = []
    for e in el:
        x0 = e['from'][0]
        if p * 16 <= x0 < p * 16 + 16 or (p == 0 and x0 < 0):
            e2 = copy.deepcopy(e); e2['from'][0] -= p * 16; e2['to'][0] -= p * 16
            if 'rotation' in e2: e2['rotation'] = dict(e2['rotation'], origin=[e2['rotation']['origin'][0] - p * 16] + e2['rotation']['origin'][1:])
            part.append(e2)
    modele('control_desk_%d' % p, part)
v = {}
for p in range(3): v.update(facing('airain:block/control_desk_%d' % p, ',part=%d' % p))
ecrire(AS + 'blockstates/control_desk.json', {'variants': v})
# pièces animées : manette (glissière 0, valeur 0, hors pente) et voyant allumé
x = 2.5; z = 11.5
modele('control_desk/handle', [G['b']([x + 2.2, 11.5, z - .5], [x + 2.8, 13.5, z + .5], 'airain_block'), G['b']([x + .8, 13.5, z - 1], [x + 4.2, 15, z + 1], 'sign_plain', plein=True)])
modele('control_desk/lamp', [G['b']([x + 1.7, 11.95, 1.0], [x + 3.3, 13.05, 2.2], 'lamp_red_glass', plein=True)])
# objet : le pupitre entier, réduit
tout = copy.deepcopy(G['pupitre']())
for e in tout:
    e['from'][0] = e['from'][0] / 3; e['to'][0] = e['to'][0] / 3
    e['from'][2] = e['from'][2]; e['to'][2] = e['to'][2]
    if 'rotation' in e: e['rotation'] = dict(e['rotation'], origin=[8, 10, .5])
modele('control_desk_item', tout)
objet('control_desk', 'airain:block/control_desk_item', {'gui': {'rotation': [30, 225, 0], 'translation': [0, -2, 0], 'scale': [0.55] * 3}})
butin('control_desk')
# ---- récepteur analogique : éteint / allumé (filament), aiguille animée
r = G['recepteur']()
modele('analog_receiver', [e for e in r if 'lamp_warm' not in {f['texture'].lstrip('#') for f in e['faces'].values()}] + [G['b']([7.3, 14.8, 7.3], [8.7, 16, 8.7], 'eteint', plein=True)])
modele('analog_receiver_on', r)
modele('analog_receiver/needle', [G['b']([7.75, 7, 1.45], [8.25, 9.6, 1.55], 'noir')])
v = {}
for pw in range(16): v.update(facing('airain:block/analog_receiver' + ('_on' if pw else ''), ',power=%d' % pw))
ecrire(AS + 'blockstates/analog_receiver.json', {'variants': v}); objet('analog_receiver', 'airain:block/analog_receiver'); butin('analog_receiver', True)
# ---- interrupteur à couteau : ouvert / fermé
modele('knife_switch', G['couteau'](False)); modele('knife_switch_on', G['couteau'](True))
v = {}; v.update(facing('airain:block/knife_switch', ',powered=false')); v.update(facing('airain:block/knife_switch_on', ',powered=true'))
ecrire(AS + 'blockstates/knife_switch.json', {'variants': v}); objet('knife_switch', 'airain:block/knife_switch'); butin('knife_switch')
# ---- panneau à outils : le panneau seul (outils et silhouettes par l'entité) ; côtés du cadre selon les raccords
pan = [e for e in G['panneau']() if e['from'][2] >= 14.5 and not (e['from'][2] == 14.92)]
corps = [e for e in pan if not (e['from'][1] == 1 and e['to'][1] == 15)]            # sans les montants gauche/droite
modele('tool_board', corps, particule='airain:block/furniture_wood')
modele('tool_board_left', [G['b']([0, 1, 14.5], [1, 15, 16], 'airain_band')]); modele('tool_board_right', [G['b']([15, 1, 14.5], [16, 15, 16], 'airain_band')])
parts = []
for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
    def a(m):
        o = {'model': m}
        if y: o['y'] = y
        return o
    parts.append({'when': {'facing': d}, 'apply': a('airain:block/tool_board')})
    parts.append({'when': {'facing': d, 'left': 'false'}, 'apply': a('airain:block/tool_board_left')})
    parts.append({'when': {'facing': d, 'right': 'false'}, 'apply': a('airain:block/tool_board_right')})
ecrire(AS + 'blockstates/tool_board.json', {'multipart': parts})
modele('tool_board_full', corps + [G['b']([0, 1, 14.5], [1, 15, 16], 'airain_band'), G['b']([15, 1, 14.5], [16, 15, 16], 'airain_band')], particule='airain:block/furniture_wood')
objet('tool_board', 'airain:block/tool_board_full'); butin('tool_board')
# ---- tabouret
modele('workshop_stool', G['tabouret'](), particule='airain:block/furniture_wood')
ecrire(AS + 'blockstates/workshop_stool.json', {'variants': facing('airain:block/workshop_stool')}); objet('workshop_stool', 'airain:block/workshop_stool'); butin('workshop_stool')
# ---- recettes
def recette(n, motif, cles, k=1):
    ecrire(DA + 'recipe/' + n + '.json', {'type': 'minecraft:crafting_shaped', 'category': 'redstone' if n in ('control_desk', 'analog_receiver', 'knife_switch') else 'building',
           'pattern': motif, 'key': {a: {'item': b} for a, b in cles.items()}, 'result': {'id': 'airain:' + n, 'count': k}})
recette('control_desk', ['LLL', 'SRS', 'BBB'], {'L': 'minecraft:lever', 'S': 'airain:airain_sheet', 'R': 'minecraft:comparator', 'B': 'airain:cut_slate'})
recette('analog_receiver', [' C ', 'SRS', ' B '], {'C': 'minecraft:copper_ingot', 'S': 'airain:airain_sheet', 'R': 'minecraft:redstone_torch', 'B': 'airain:cut_slate'})
recette('knife_switch', ['CNC', 'SLS'], {'C': 'minecraft:copper_ingot', 'N': 'airain:airain_nugget', 'S': 'airain:slate', 'L': 'minecraft:lever'})
recette('tool_board', ['NNN', 'PPP'], {'N': 'airain:airain_nugget', 'P': 'minecraft:dark_oak_planks'}, 2)
recette('workshop_stool', ['W', 'I', 'N'], {'W': 'minecraft:red_wool', 'I': 'minecraft:iron_ingot', 'N': 'airain:airain_nugget'}, 2)
for tag, noms in (('axe', ('tool_board', 'workshop_stool')), ('pickaxe', ('control_desk', 'analog_receiver', 'knife_switch'))):
    t = json.load(open(R + 'data/minecraft/tags/block/mineable/%s.json' % tag))
    for n in noms:
        if 'airain:' + n not in t['values']: t['values'].append('airain:' + n)
    ecrire(R + 'data/minecraft/tags/block/mineable/%s.json' % tag, t)
# ---- langues
FR = {"block.airain.control_desk": "Pupitre de commande", "block.airain.analog_receiver": "Récepteur analogique", "block.airain.knife_switch": "Interrupteur à couteau",
 "block.airain.tool_board": "Panneau à outils", "block.airain.workshop_stool": "Tabouret d'atelier",
 "airain.pupitre.curseur": "Curseur %s%s : %s", "airain.pupitre.appaire": "Récepteur appairé au curseur %s", "airain.pupitre.plein": "Les 6 curseurs ont déjà un récepteur",
 "airain.recepteur.lien": "Curseur %s d'un pupitre", "airain.recepteur.libre": "Clic droit sur un pupitre pour l'appairer", "airain.recepteur.loin": "Pupitre hors de portée (128 blocs)",
 "airain.ingenieur.controle.titre": "La salle de contrôle", "airain.ingenieur.controle.court": "Contrôle",
 "airain.ingenieur.controle.histoire": "Les leviers, les cadrans et les outils des ateliers de l'Empire.",
 "airain.ingenieur.controle.usage": "@airain:control_desk Pupitre : 6 curseurs de 0 à 15\n- Clic sur la glissière, ou molette\n@airain:analog_receiver Récepteur : clic sur un curseur\n- Rend sa puissance, 128 blocs\n@airain:knife_switch Couteau : levier mural, 15\n@airain:tool_board Panneau : 3 outils, silhouettes\n@airain:workshop_stool Tabouret : on s'y assoit"}
EN = {"block.airain.control_desk": "Control Desk", "block.airain.analog_receiver": "Analog Receiver", "block.airain.knife_switch": "Knife Switch",
 "block.airain.tool_board": "Tool Board", "block.airain.workshop_stool": "Workshop Stool",
 "airain.pupitre.curseur": "Slider %s%s: %s", "airain.pupitre.appaire": "Receiver paired with slider %s", "airain.pupitre.plein": "All 6 sliders already have a receiver",
 "airain.recepteur.lien": "Slider %s of a control desk", "airain.recepteur.libre": "Right-click a control desk to pair it", "airain.recepteur.loin": "Control desk out of range (128 blocks)",
 "airain.ingenieur.controle.titre": "The control room", "airain.ingenieur.controle.court": "Control",
 "airain.ingenieur.controle.histoire": "The levers, dials and tools of the Empire's workshops.",
 "airain.ingenieur.controle.usage": "@airain:control_desk Desk: 6 sliders, 0 to 15\n- Click the track, or scroll\n@airain:analog_receiver Receiver: click a slider\n- Outputs its power, 128 blocks\n@airain:knife_switch Knife switch: wall lever, 15\n@airain:tool_board Board: 3 tools, silhouettes\n@airain:workshop_stool Stool: sit on it"}
for f, d in (('assets/airain/lang/fr_fr.json', FR), ('assets/airain/lang/en_us.json', EN)):
    t = open(R + f, encoding='utf-8').read(); j = json.loads(t)
    add = ''.join(',\n %s: %s' % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in d.items() if k not in j)
    t = t.rstrip()[:-1].rstrip() + add + '\n}\n'; json.loads(t); open(R + f, 'w', encoding='utf-8').write(t)
print('ok')
