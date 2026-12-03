# Scène de la maquette : terrain, cratère et bourrelets de terre, arbres, joueur pour l'échelle ; trois vues
import sys, math, numpy as np
sys.argv = sys.argv[:1]
import rouage, vue
b = rouage.construire(); m, sol = rouage.poser(b)
print("blocs", len(m), "sommet", max(p[1] for p in m))
tout = dict(m)
for x in range(-175, 176):
    for z in range(-95, 96):
        h = int(round(float(sol(np.array(x), np.array(z)))))
        # cratère : sillon de terre et de gravier le long du rouage, bourrelets rejetés de part et d'autre
        dz = abs(z - x * math.tan(rouage.INCLINAISON) * 0)
        mm = "herbe"
        if abs(x) < 112:
            if dz < 13 + 4 * math.sin(x / 7): mm = "terre" if (x * 7 + z * 3) % 5 else "gravier"
            elif dz < 22 + 3 * math.sin(x / 5):
                bour = int(3 * math.sin((dz - 13) / 9 * math.pi) * (1 - abs(x) / 112))
                for k in range(1, bour + 1): tout.setdefault((x, h + k, z), "terre")
                h += bour; mm = "terre" if (x + z) % 3 else "herbe"
        tout.setdefault((x, h, z), mm)
for (tx, tz) in [(-150, 50), (-165, -45), (145, 60), (160, -50), (-60, 75), (70, -78), (-120, 85), (125, 85), (20, 88), (-30, -85)]:
    h = int(round(float(sol(np.array(tx), np.array(tz)))))
    for k in range(1, 7): tout[(tx, h + k, tz)] = "tronc"
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for dy in range(5, 9):
                if abs(dx) + abs(dz) + abs(dy - 7) < 4: tout.setdefault((tx + dx, h + dy, tz + dz), "arbre")
h = int(round(float(sol(np.array(-30), np.array(34)))))
tout[(-30, h + 1, 34)] = "joueur"; tout[(-30, h + 2, 34)] = "joueur"
S = '/tmp/claude-0/-home-user/8d4535d7-e30b-5a19-b538-b49e36a021d9/scratchpad/'
cp = {"herbe": rouage.PAL["herbe_cote"]}
vue.vue(tout, rouage.PAL, S + 'rouage_1.png', lacet=28, tangage=10, T=3, titre="Le rouage géant — vue d'ensemble (point bleu : un joueur)", cote_pal=cp)
vue.vue(tout, rouage.PAL, S + 'rouage_2.png', lacet=-140, tangage=22, T=3, titre="Le rouage géant — l'autre face, l'axe brisé", cote_pal=cp)
proche = {p: v for p, v in tout.items() if -60 < p[0] < 60 and -40 < p[2] < 60 and p[1] < 110}
vue.vue(proche, rouage.PAL, S + 'rouage_3.png', lacet=35, tangage=14, T=7, titre="Le moyeu de près", cote_pal=cp)
