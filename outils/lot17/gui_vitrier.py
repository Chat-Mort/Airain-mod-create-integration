# Fond de l'écran de la table du vitrier (264 x 290 sur une toile de 512), 3x pour le pack HD et 1x
import sys; sys.path.insert(0, '/home/claude/travail/lot13')
from ecran import Ecran, S
from PIL import Image
M = '/home/claude/airain-mod-create-integration/src/main/resources/'
e = Ecran(512, 512)
e.panneau(0, 0, 264, 290)
e.creux(8, 33, 106, 112)
e.creux(120, 18, 136, 128)
e.case(8, 181); e.case(70, 181); e.case(234, 179, 22)
e.inventaire(51, 206)
e.im.save(M + 'resourcepacks/interface_hd/assets/airain/textures/gui/glaziers_table.png')
e.im.resize((512, 512), Image.NEAREST).save(M + 'assets/airain/textures/gui/glaziers_table.png')
print('ok')
