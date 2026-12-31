"""Télécharge dans run/mods les mods requis (et leurs dépendances) depuis Modrinth, pour les captures en jeu de la CI."""
import json, os, sys, urllib.parse, urllib.request
UA = {'User-Agent': 'modpack-ci'}
vus = set()
def lire(u): return json.load(urllib.request.urlopen(urllib.request.Request(u, headers=UA)))
def prendre(p):
    p, _, debut = p.partition('@')   # curios@9.5. = dernière version commençant par 9.5.
    if p in vus: return
    vus.add(p)
    q = urllib.parse.urlencode({'loaders': '["neoforge"]', 'game_versions': '["1.21.1"]'})
    v = lire(f'https://api.modrinth.com/v2/project/{p}/version?{q}')
    v = [x for x in v if x['version_number'].startswith(debut)]
    if not v: print('aucune version', p); return
    v = v[0]; vus.add(v['project_id'])
    f = next((f for f in v['files'] if f['primary']), v['files'][0])
    print(p, v['version_number'], f['filename'])
    open(os.path.join('run/mods', f['filename']), 'wb').write(urllib.request.urlopen(urllib.request.Request(f['url'], headers=UA)).read())
    for d in v['dependencies']:
        if d['dependency_type'] == 'required' and d['project_id']: prendre(d['project_id'])
os.makedirs('run/mods', exist_ok=True)
for p in sys.argv[1:]: prendre(p)
open('run/options.txt', 'w').write('onboardAccessibility:false\ntutorialStep:none\npauseOnLostFocus:false\nrenderDistance:6\nsimulationDistance:5\nskipMultiplayerWarning:true\nguiScale:2\nmaxFps:60\nenableVsync:false\nsoundCategory_master:0.0\n')
