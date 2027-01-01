"""Pose menu.glsl (fumée, braises, cristaux, rivière, dirigeable) par-dessus l'image d'accueil, dans la mise en page FancyMenu.
Usage : menu.py <dossier fancymenu> [variante]. Sans variante : celle du pack."""
import re, sys, os
ici = os.path.dirname(os.path.abspath(__file__))
def source(v=0):
    s = open(ici + '/menu.glsl', encoding='utf-8').read()
    fin = 'void mainImage(out vec4 fragColor, in vec2 fragCoord){fragColor=vec4(0.,1.,0.,.3);}'
    if v == 1: return 'float z(float n){return n;} ' + fin
    if v == 2: return 'float z; ' + fin
    if v == 3: return 'void mainImage(out vec4 fragColor, in vec2 fragCoord); float z(float n){return n;} ' + fin
    return 'void mainImage(out vec4 fragColor, in vec2 fragCoord); ' + re.sub(r'\s*\n\s*', ' ', s).strip()
def poser(d, v=0):
    p = d + '/customization/title_screen_layout.txt'; s = open(p, encoding='utf-8').read()
    i = s.index('background_type = glsl'); a = s.rindex('menu_background {', 0, i); b = s.index('\n}', i) + 2; g = s[a:b]
    def met(k, x):
        nonlocal g
        g, n = re.subn(r'(?m)^  ' + k + r' = .*$', lambda m: '  ' + k + ' = ' + x, g); assert n == 1, k
    met('show_background', 'true'); met('inline_shader_source', source(v)); met('show_compile_errors', 'true')
    met('enable_blending', 'true'); met('force_shadertoy_compatibility', 'true')
    s = s[:a] + g + s[b:]
    open(p, 'w', encoding='utf-8').write(s)
if __name__ == '__main__': poser(sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 0)
