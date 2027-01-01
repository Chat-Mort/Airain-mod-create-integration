"""Pose menu.glsl (fumée, braises, cristaux, rivière, dirigeable) par-dessus l'image d'accueil, dans la mise en page FancyMenu.
Usage : menu.py <dossier fancymenu> [variante]. Sans variante : celle du pack."""
import re, sys, os
ici = os.path.dirname(os.path.abspath(__file__))
def source():
    s = open(ici + '/menu.glsl', encoding='utf-8').read()
    return re.sub(r'\s*\n\s*', ' ', s).strip() + ' //fin'
def poser(d, v=0):
    p = d + '/customization/title_screen_layout.txt'; s = open(p, encoding='utf-8').read()
    i = s.index('background_type = glsl'); a = s.rindex('menu_background {', 0, i); b = s.index('\n}', i) + 2; g = s[a:b]
    def met(k, x):
        nonlocal g
        g, n = re.subn(r'(?m)^  ' + k + r' = .*$', lambda m: '  ' + k + ' = ' + x, g); assert n == 1, k
    met('show_background', 'true'); met('inline_shader_source', source()); met('show_compile_errors', 'true' if v else 'false')
    met('enable_blending', 'true'); met('force_shadertoy_compatibility', 'false' if v in (1, 3) else 'true')
    s = s[:a] + g + s[b:]
    open(p, 'w', encoding='utf-8').write(s)
if __name__ == '__main__': poser(sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 0)
