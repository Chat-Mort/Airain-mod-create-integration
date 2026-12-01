# 1.74.3 : récepteur analogique discret — dalle au sol (A), plaque murale (B), selon la pose ; aiguilles des deux cadrans
import sys, json, os, copy
src = open('/home/claude/travail/lot19/recepteur2.py').read().split("F = ImageFont")[0]
G = {}; exec(src, G)
I = {}; exec(open('/home/claude/travail/lot19/installer.py').read().split("# ---- pupitre")[0], I)
modele, facing, ecrire, AS = I['modele'], I['facing'], I['ecrire'], I['AS']
b = G['b']
def sans_filament(el, rempl):
    out = [e for e in el if 'lamp_warm' not in {f['texture'].lstrip('#') for f in e['faces'].values()}]
    return out + [rempl]
d = G['dalle'](); p = G['plaque']()
modele('analog_receiver_floor_on', d); modele('analog_receiver_floor', sans_filament(d, b([5.3, 3.5, 11.8], [6.7, 5, 13.2], 'eteint', plein=True)))
modele('analog_receiver_wall_on', p); modele('analog_receiver_wall', sans_filament(p, b([7.3, 14.5, 14.3], [8.7, 15.8, 15.5], 'eteint', plein=True)))
# aiguilles : au sol, couchée sur le cadran (centre 6,5 ; 5,5), vers l'avant ; au mur, debout (centre 8 ; 10)
modele('analog_receiver/needle_floor', [b([6.25, 2.72, 3.4], [6.75, 2.8, 5.5], 'noir')])
modele('analog_receiver/needle_wall', [b([7.75, 10, 12.6], [8.25, 12.4, 12.7], 'noir')])
v = {}
for face in ('floor', 'wall'):
    for pw in range(16):
        v.update(facing('airain:block/analog_receiver_%s%s' % (face, '_on' if pw else ''), ',face=%s,power=%d' % (face, pw)))
ecrire(AS + 'blockstates/analog_receiver.json', {'variants': v})
I['objet']('analog_receiver', 'airain:block/analog_receiver_floor_on')
for n in ('analog_receiver.json', 'analog_receiver_on.json', 'analog_receiver/needle.json'):
    q = AS + 'models/block/' + n
    if os.path.exists(q): os.remove(q)
print('ok')
