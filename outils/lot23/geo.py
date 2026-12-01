# Lecture des géométries déjà en jeu (couronne d'airain, nimbe et halo de la Grande Prêtresse, lunettes de Create)
import re, json
J = '/home/claude/airain-mod-create-integration/src/main/java/fr/chatmort/airain/'
def cubes_methode(fichier, nom):
    s = open(J + fichier).read()
    i = s.index('static void ' + nom + '('); j = s.index('\n\t}', i)
    out = []
    for m in re.finditer(r'texOffs\((\d+), (\d+)\)\.addBox\(([-\d.f]+), ([-\d.f]+), ([-\d.f]+), ([-\d.f]+), ([-\d.f]+), ([-\d.f]+)', s[i:j]):
        u, v, *b = m.groups(); out.append((int(u), int(v)) + tuple(float(x.rstrip('f')) for x in b))
    return out
def couronne():
    s = open(J + 'gardien/CouronneGeo.java').read()
    i = s.index('SEULE = {'); j = s.index('};', i)
    seule = [tuple(float(x.rstrip('f')) for x in r.split(',')) for r in re.findall(r'\{([-\d.f, ]+)\}', s[i:j])]
    i = s.index('ROUAGE = {'); j = s.index('};', i)
    rouage = [tuple(int(x) for x in r.split(',')) for r in re.findall(r'\{([-\d, ]+)\}', s[i:j])]
    out = []
    for b in seule: m = int(b[6]); out.append(((m % 2) * 32, (m // 2) * 12) + b[:6])
    for cote in (-1, 1):
        for y, z, m in rouage: out.append(((m % 2) * 32, (m // 2) * 12, cote * 6 - .5, -3.5 + y - .5, -1 + z - .5, 1, 1, 1))
    return out
def vers_bloc(cubes, tex, TW, TH, base_y=8, dy=0):
    """Boîtes du repère de la tête (x -4..4, y -8..0 vers le haut négatif, avant en -z) -> éléments de bloc (tête en 4..12, y base_y..base_y+8)."""
    els = []
    for (u, v, x, y, z, w, h, d) in cubes:
        f = [8 + x, base_y - (y + h) + dy, 8 + z]; t = [8 + x + w, base_y - y + dy, 8 + z + d]
        U = lambda a: a * 16 / TW; V = lambda a: a * 16 / TH
        # dépliage du cube des modèles d'entité
        a, bb, c, dd = u, u + d, u + d + w, u + d + w + w
        e2, f2 = u + d + w + d, u + d + w + d + w
        v0, v1, v2 = v, v + d, v + d + h
        faces = {'up': (bb, v0, c, v1), 'down': (c, v0, dd, v1), 'north': (bb, v1, c, v2), 'south': (e2, v1, f2, v2),
                 'west': (a, v1, bb, v2), 'east': (c, v1, e2, v2)}
        els.append({'from': f, 'to': t, 'faces': {k: {'texture': '#' + tex, 'uv': (U(q[0]), V(q[1]), U(q[2]), V(q[3]))} for k, q in faces.items()}})
    return els
def lunettes_create(dy=8):
    j = json.load(open('/tmp/src5/create/src/main/resources/assets/create/models/block/goggles.json'))
    nom = {'#0': '#c_laiton', '#1': '#c_verre', '#2': '#c_sangle'}
    out = []
    for e in j['elements']:
        e = json.loads(json.dumps(e)); e['from'][1] += dy; e['to'][1] += dy
        e.pop('rotation', None)
        for f in e['faces'].values(): f['texture'] = nom[f['texture']]
        out.append(e)
    return out
def casque_imperial():
    """Couronne de l'Empereur (casque de l'armure impériale) : tête vanilla gonflée d'un pixel (UV en 0,0) + pièces de ImperialeGeo."""
    s = open(J + 'armure/ImperialeGeo.java').read()
    tu = [(int(a), int(b)) for a, b in re.findall(r'\{(\d+), (\d+)\}', s[s.index('TUILES'):s.index('};', s.index('TUILES'))])]
    i = s.index('"tete", new float[][] {'); j = s.index('}),', i) if '}),' in s[i:] else s.index('},\n\t\t"', i)
    bloc = s[i:j]
    out = []
    for r in re.findall(r'\{([-\d.f, ]+)\}', bloc):
        b = [float(x.rstrip('f')) for x in r.split(',')]
        if len(b) != 7: continue
        u, v = tu[int(b[6])]; out.append((u, v) + tuple(b[:6]))
    return out
def tete_gonflee(base_y, tex='imperial', TW=128, TH=128, g=1.0):
    """La tête vanilla de l'armure (8³, gonflée de g) : UV 0,0 comme les casques de Minecraft."""
    e = vers_bloc([(0, 0, -4, -8, -4, 8, 8, 8)], tex, TW, TH, base_y=base_y)[0]
    e['from'] = [e['from'][0] - g, e['from'][1] - g, e['from'][2] - g]; e['to'] = [e['to'][0] + g, e['to'][1] + g, e['to'][2] + g]
    return e
def pieces(fichier, partie):
    """Pièces d'une partie (tete, corps, bras_d, bras_g…) d'un fichier *Geo.java : (u, v, x, y, z, w, h, d)."""
    s = open(J + 'armure/' + fichier).read()
    tu = [(int(a), int(b)) for a, b in re.findall(r'\{(\d+), (\d+)\}', s[s.index('TUILES'):s.index('};', s.index('TUILES'))])]
    i = s.index('"%s", new float[][] {' % partie)
    j = s.find('\n\t\t"', i + 5); j = len(s) if j < 0 else j
    out = []
    for r in re.findall(r'\{([-\d.f, ]+)\}', s[i:j]):
        b = [float(x.rstrip('f')) for x in r.split(',')]
        if len(b) == 7: u, v = tu[int(b[6])]; out.append((u, v) + tuple(b[:6]))
    return out
def partie_bloc(cubes, tex, TW, TH, ox, oy, oz, bas=None, gonfle=0.0, uvdims=None):
    """Boîtes d'une partie du corps (origine de la partie en ox, oy, oz du bloc ; y vers le bas dans le modèle), coupées sous `bas`."""
    els = []
    for (u, v, x, y, z, w, h, d) in cubes:
        g = gonfle
        f = [ox + x - g, oy - (y + h) - g, oz + z - g]; t = [ox + x + w + g, oy - y + g, oz + z + d + g]
        if bas is not None:
            if t[1] <= bas: continue
            f[1] = max(f[1], bas)
        e = vers_bloc([(u, v, 0, -h, 0, w, h, d)], tex, TW, TH, base_y=0)[0]
        e['from'], e['to'] = f, t; els.append(e)
    return els
