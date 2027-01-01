"""Pose menu.glsl (fumée, braises, cristaux, rivière, dirigeable) par-dessus l'image d'accueil, dans la mise en page FancyMenu.
Usage : menu.py <dossier fancymenu>."""
import re, sys, os
ici = os.path.dirname(os.path.abspath(__file__))
def source():
    """Sur une seule ligne. FancyMenu veut lire mainImage en tout premier, d'où le prototype."""
    s = open(ici + '/menu.glsl', encoding='utf-8').read()
    return 'void mainImage(out vec4 fragColor, in vec2 fragCoord); ' + re.sub(r'\s*\n\s*', ' ', s).strip()
def poser(d):
    p = d + '/customization/title_screen_layout.txt'; s = open(p, encoding='utf-8').read()
    i = s.index('background_type = glsl'); a = s.rindex('menu_background {', 0, i); b = s.index('\n}', i) + 2; g = s[a:b]
    def met(k, x):
        nonlocal g
        g, n = re.subn(r'(?m)^  ' + k + r' = .*$', lambda m: '  ' + k + ' = ' + x, g); assert n == 1, k
    met('show_background', 'true'); met('inline_shader_source', source()); met('show_compile_errors', 'false')
    met('enable_blending', 'true'); met('force_shadertoy_compatibility', 'true')
    s = s[:a] + g + s[b:]
    # le voile gris de Minecraft assombrissait l'image et les effets
    s = s.replace('show_screen_background_overlay_on_custom_background = true', 'show_screen_background_overlay_on_custom_background = false')
    open(p, 'w', encoding='utf-8').write(s)
if __name__ == '__main__': poser(sys.argv[1])
