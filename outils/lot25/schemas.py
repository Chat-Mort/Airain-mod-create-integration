# 1.78 : schémas des nouvelles scènes Ponder (même format que outils/airain/ponder_schemas.py)
import os
from nbtlib import File, Compound, List, Int, String, Long, Byte, Double
from nbtlib.tag import IntArray
D = '/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/ponder/'
BASE = 'minecraft:smooth_stone'
class Schema:
    def __init__(s, nom, tx, ty, tz, base=BASE):
        s.nom = nom; s.t = (tx, ty, tz); s.blocs = {}
        for x in range(tx):
            for z in range(tz): s.mettre(x, 0, z, base)
    def mettre(s, x, y, z, bloc, props=None, nbt=None): s.blocs[(x, y, z)] = (bloc, props or {}, nbt)
    def ecrire(s):
        pal = []; idx = {}; blocs = []
        for (x, y, z), (b, p, n) in sorted(s.blocs.items(), key=lambda k: (k[0][1], k[0][2], k[0][0])):
            cle = (b, tuple(sorted(p.items())))
            if cle not in idx:
                idx[cle] = len(pal); e = Compound({'Name': String(b)})
                if p: e['Properties'] = Compound({k: String(str(v).lower()) for k, v in p.items()})
                pal.append(e)
            e = Compound({'state': Int(idx[cle]), 'pos': List[Int]([Int(x), Int(y), Int(z)])})
            if n is not None: e['nbt'] = n
            blocs.append(e)
        File({'DataVersion': Int(3955), 'size': List[Int]([Int(v) for v in s.t]), 'palette': List[Compound](pal), 'blocks': List[Compound](blocs),
              'entities': List[Compound]([])}, gzipped=True).save(D + s.nom + '.nbt')
def be(i, **kw):
    c = Compound({'id': String(i)}); c.update(kw); return c
def reglages_voyant(couleurs=(13, 1, 14), effets=(1, 1, 3), source=0):
    return Compound({'source': Int(source), 'haut': Byte(0), 'attention': Double(96), 'alarme': Double(64), 'couleur': IntArray([Int(v) for v in couleurs]),
                     'effet': IntArray([Int(v) for v in effets]), 'fige': Int(10), 'son': Byte(0)})
MUR = 'airain:cut_slate'

# ---------------------------------------------------------------- 1. salle de contrôle : pupitre (face au nord), récepteur au sol, voyant sur un pilier
s = Schema('salle_controle', 7, 4, 6)
for k, x in enumerate((2, 3, 4)):
    n = be('airain:control_desk', valeurs=IntArray([Int(v) for v in (12, 4, 0, 9, 15, 6)])) if k == 0 else None
    s.mettre(x, 1, 3, 'airain:control_desk', {'facing': 'north', 'part': k}, n)
s.mettre(1, 1, 1, 'airain:analog_receiver', {'facing': 'north', 'face': 'floor', 'power': 12})
s.mettre(5, 1, 2, MUR); s.mettre(5, 2, 2, MUR)
s.mettre(5, 2, 1, 'airain:indicator_light', {'facing': 'north', 'face': 'wall', 'light': 10},
         be('airain:indicator_light', reglages=reglages_voyant(), etat=Int(0), texte=String('112 RPM'), a=Byte(1), v=Double(112), test=Int(0)))
s.ecrire()

# ---------------------------------------------------------------- 2. compteur de cadence : goulotte -> compteur (sortie en bas) -> coffre ; voyant à côté
s = Schema('compteur', 5, 5, 5)
s.mettre(2, 1, 2, 'minecraft:chest', {'facing': 'north'})
s.mettre(2, 2, 2, 'airain:cadence_meter', {'facing': 'down'}, be('airain:cadence_meter', objets=Long(1280), fluide=Long(0), co=Int(42), cf=Int(0)))
s.mettre(2, 3, 2, 'create:chute', {'facing': 'down', 'shape': 'normal'})
s.mettre(2, 4, 2, 'create:chute', {'facing': 'down', 'shape': 'normal'})
s.mettre(4, 1, 3, MUR); s.mettre(4, 2, 3, MUR)
s.mettre(4, 2, 2, 'airain:indicator_light', {'facing': 'north', 'face': 'wall', 'light': 10},
         be('airain:indicator_light', reglages=reglages_voyant(), etat=Int(0), texte=String('42/min'), a=Byte(1), v=Double(42), test=Int(0)))
s.mettre(3, 2, 2, 'create:display_link', {'facing': 'east'})
s.ecrire()

# ---------------------------------------------------------------- 3. relais cinétique : moteur -> émetteur ... récepteur -> ventilateur
s = Schema('relais', 10, 3, 5)
s.mettre(1, 1, 2, 'create:creative_motor', {'facing': 'east'}); s.mettre(2, 1, 2, 'create:shaft', {'axis': 'x'})
s.mettre(3, 1, 2, 'airain:kinetic_relay', {'facing': 'east', 'receiver': 'false', 'open': 'true'})
s.mettre(6, 1, 2, 'airain:kinetic_relay', {'facing': 'west', 'receiver': 'true', 'open': 'true'})
s.mettre(7, 1, 2, 'create:shaft', {'axis': 'x'}); s.mettre(8, 1, 2, 'create:encased_fan', {'facing': 'east'})
s.ecrire()

# ---------------------------------------------------------------- 4. allégeur et surcompresseur
s = Schema('mecanique', 10, 3, 5)
s.mettre(1, 1, 2, 'create:creative_motor', {'facing': 'east'})
s.mettre(1, 1, 3, 'airain:airain_supercharger', {'facing': 'north'})
for x in range(2, 8): s.mettre(x, 1, 2, 'airain:airain_load_reliever' if x == 4 else 'create:shaft', {'axis': 'x'})
s.mettre(8, 1, 2, 'create:encased_fan', {'facing': 'east'})
s.ecrire()

# ---------------------------------------------------------------- 5. banc d'entretien : moteur sous la plaque, arbre, banc ; réservoir d'huile à côté
s = Schema('banc', 5, 4, 5)
s.mettre(2, 0, 2, 'create:creative_motor', {'facing': 'up'})
s.mettre(2, 1, 2, 'create:shaft', {'axis': 'y'})
s.mettre(2, 2, 2, 'airain:maintenance_bench', {'facing': 'north'})
s.mettre(4, 1, 2, 'create:fluid_tank', {'bottom': 'true', 'top': 'false', 'shape': 'window'}); s.mettre(4, 2, 2, 'create:fluid_tank', {'bottom': 'false', 'top': 'true', 'shape': 'window'})
s.ecrire()

# ---------------------------------------------------------------- 6. projecteur de chantier
s = Schema('projecteur', 5, 4, 5)
s.mettre(2, 0, 2, 'create:creative_motor', {'facing': 'up'})
s.mettre(2, 1, 2, 'create:shaft', {'axis': 'y'})
s.mettre(2, 2, 2, 'airain:worksite_projector', {'facing': 'north', 'lit': 'true'})
s.ecrire()

# ---------------------------------------------------------------- 7. machines de l'Écho : sourcelink -> tuyau -> turbine ; condenseur et bocaux ; diffuseur devant un ventilateur
s = Schema('echo', 10, 3, 8)
s.mettre(1, 1, 2, 'create:creative_motor', {'facing': 'east'}); s.mettre(2, 1, 2, 'create:shaft', {'axis': 'x'})
s.mettre(3, 1, 2, 'airain:mechanical_sourcelink', {'facing': 'west'})
for x in (4, 5): s.mettre(x, 1, 2, 'create:fluid_pipe', {'east': 'true', 'west': 'true'})
s.mettre(6, 1, 2, 'airain:echo_turbine', {'facing': 'east'}); s.mettre(7, 1, 2, 'create:shaft', {'axis': 'x'}); s.mettre(8, 1, 2, 'create:cogwheel', {'axis': 'x'})
s.mettre(2, 1, 5, 'ars_nouveau:source_jar'); s.mettre(3, 1, 5, 'airain:echo_condenser', {'evapore': 'true'}); s.mettre(4, 1, 5, 'ars_nouveau:source_jar')
s.mettre(8, 1, 5, 'create:creative_motor', {'facing': 'west'}); s.mettre(7, 1, 5, 'create:encased_fan', {'facing': 'west'})
s.mettre(6, 1, 5, 'airain:echo_diffuser', {'allume': 'true'}); s.mettre(6, 1, 6, 'ars_nouveau:source_jar')
s.ecrire()
print('ok', sorted(os.listdir(D)))
