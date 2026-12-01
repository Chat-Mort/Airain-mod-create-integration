import sys; sys.path.insert(0, '/home/claude/travail/lot15')
import verif as V, copy
from PIL import Image
im = Image.new('RGBA', (1100, 330), (139, 139, 139, 255))
els = [('station_clock', {'facing': 'north'}), ('indicator_light', {'face': 'wall', 'facing': 'north'}), ('indicator_light', {'face': 'floor', 'facing': 'north'})]
for i, (n, et) in enumerate(els):
    el = V.bloc(n, et)
    if n == 'station_clock': el += V.modele('airain:block/station_clock/hour') + V.modele('airain:block/station_clock/minute')
    if n == 'indicator_light': el += V.modele('airain:block/indicator_light/glass_' + et['face'])
    im.alpha_composite(V.scene([(0, 0, 0, el)] if False else el, .8, (20, 200), 300) if False else V.rendre(el, {k: v for k, v in V.TX.items()}, {'vue': [20, 200], 'scale': [.8] * 3}, 300), (i * 360, 10))
im.alpha_composite(V.rendre(V.modele('airain:block/dedication_plaque_item'), V.TX, {'vue': [10, 200], 'scale': [.8] * 3}, 300), (800, 10)) if False else None
im.save('/tmp/verif22.png')
