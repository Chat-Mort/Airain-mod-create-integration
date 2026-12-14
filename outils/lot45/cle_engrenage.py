"""Lot 45 : la clé à molette d'airain en deux pièces, pour faire tourner son engrenage en main.
Lit le modèle de Liam (models/item/airain_wrench.json, gardé en airain_wrench_source.json la première fois) et écrit :
  airain_wrench_base.json : tout sauf l'engrenage (« Cog ») ;
  airain_wrench_cog.json  : l'engrenage seul ;
  airain_wrench.json      : rendu par le code (builtin/entity), avec les réglages d'affichage du modèle d'origine.
Lancer depuis la racine du dépôt : python3 outils/lot45/cle_engrenage.py
"""
import json, os
M = 'src/main/resources/assets/airain/models/item/'
src = M + 'airain_wrench_source.json'
if not os.path.exists(src): os.rename(M + 'airain_wrench.json', src)
m = json.load(open(src))
base = {k: v for k, v in m.items() if k not in ('elements', 'display')}
base['elements'] = [e for e in m['elements'] if e.get('name') != 'Cog']
cog = {k: v for k, v in m.items() if k not in ('elements', 'display')}
cog['elements'] = [e for e in m['elements'] if e.get('name') == 'Cog']
json.dump(base, open(M + 'airain_wrench_base.json', 'w'), indent=1)
json.dump(cog, open(M + 'airain_wrench_cog.json', 'w'), indent=1)
json.dump({'parent': 'minecraft:builtin/entity', 'gui_light': 'side', 'textures': {'particle': m['textures'].get('particle', m['textures'].get('5'))},
           'display': m['display']}, open(M + 'airain_wrench.json', 'w'), indent=1)
print('clé en deux pièces')
