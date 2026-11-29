# Maquette : écran de la table du vitrier, mode Couches et mode Scènes (grille de 2 px, marges de 8)
import sys; sys.path.insert(0, '/home/claude/travail/lot13'); sys.path.insert(0, '/home/claude/travail/lot17')
from ecran import Ecran, S, OR, OR_S, BLANC, ROUGE
from PIL import Image
import grands2
from grands2 import C
GRIS = (190, 190, 190); SEL = (70, 60, 40)
PAL = ['f9fffe', 'f9801d', 'c74ebd', '3ab3da', 'fed83d', '80c71f', 'f38baa', '474f52', '9d9d97', '169c9c', '8932b8', '3c44aa', '835432', '5e7c16', 'b02e26', '1d1d21']
def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def pastille(e, x, y, w, h, c, choisi=False):
    e.R(x, y, w, h, OR if choisi else OR_S); e.R(x + 1, y + 1, w - 2, h - 2, rgb(c))
def ecran(mode):
    e = Ecran(264, 290)
    e.panneau(0, 0, 264, 290)
    e.texte("Glazier's Table", 8, 5, OR, True)
    e.bouton('Layers', 8, 18, 52, 12, actif=(mode == 'layers')); e.bouton('Scenes', 62, 18, 52, 12, actif=(mode == 'scenes'))
    e.creux(8, 33, 106, 112)
    if mode == 'layers':
        couches = [(C['red'], 'Background'), (C['yellow'], 'Border'), (C['white'], 'Medallion'), (C['orange'], 'Gear')]
        for i, (c, n) in enumerate(couches):
            y = 34 + i * 16; sel = i == 3
            if sel: e.R(9, y, 104, 16, SEL)
            pastille(e, 11, y + 2, 12, 12, c)
            e.texte(n, 27, y + 4, OR if sel else BLANC)
            e.texte('<', 83, y + 4, GRIS); e.texte('>', 92, y + 4, GRIS); e.texte('×', 104, y + 4, (210, 95, 85))
        e.texte('+ Add layer  (4/6)', 11, 34 + 4 * 16 + 4, GRIS)
    else:
        for i, n in enumerate(['Imperial gear', 'Crown', 'Furnace flame', 'Engineer', 'Eight-point star', 'Twin gears', 'Airship']):
            y = 34 + i * 14; sel = i == 0
            if sel: e.R(9, y, 104, 14, SEL)
            e.texte(n, 12, y + 3, OR if sel else BLANC)
        e.texte('Colours', 11, 134, GRIS)
        for i, c in enumerate(['red', 'yellow', 'white', 'orange']): pastille(e, 50 + i * 16, 132, 14, 11, C[c], choisi=(i == 3))
    # palette des 16 couleurs (pour la couche ou la couleur de scène choisie)
    for i, h in enumerate(PAL): pastille(e, 9 + (i % 8) * 13, 149 + (i // 8) * 9, 12, 8, h, choisi=(h == 'f9801d'))
    # aperçu, taille
    e.creux(120, 18, 136, 128)
    e.texte('Width', 120, 152, BLANC); e.bouton('-', 150, 150, 12, 12); e.texte('3', 165, 152, OR); e.bouton('+', 174, 150, 12, 12)
    e.texte('Height', 190, 152, BLANC); e.bouton('-', 220, 150, 12, 12); e.texte('4', 235, 152, OR); e.bouton('+', 244, 150, 12, 12)
    # matériaux et sortie
    e.texte('Glass panes', 8, 172, GRIS); e.case(8, 181); e.texte('×12', 28, 186, BLANC)
    e.texte('Airain nuggets', 70, 172, GRIS); e.case(70, 181); e.texte('×6', 90, 186, BLANC)
    e.texte('→', 212, 184, OR, True); e.case(234, 179, 22)
    e.inventaire(51, 206)
    im = e.im
    v = grands2.v_rouage(); k = 2
    vv = v.resize((v.width * k * S, v.height * k * S), Image.NEAREST)
    ciel = Image.new('RGBA', vv.size, (150, 190, 225, 255)); ciel.alpha_composite(vv)
    im.alpha_composite(ciel, ((120 + (136 - v.width * k) // 2) * S, (18 + (128 - v.height * k) // 2) * S))
    fond = Image.new('RGBA', im.size, (139, 139, 139, 255)); fond.alpha_composite(im)
    return fond
a, b = ecran('layers'), ecran('scenes')
W = Image.new('RGBA', (a.width * 2 + 30, a.height), (139, 139, 139, 255)); W.paste(a, (0, 0)); W.paste(b, (a.width + 30, 0))
W.save('/tmp/mob/glazier_table_gui.png'); print(W.size)
